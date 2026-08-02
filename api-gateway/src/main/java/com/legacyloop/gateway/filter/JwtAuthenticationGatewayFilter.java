package com.legacyloop.gateway.filter;

import com.legacyloop.common.constant.SecurityConstants;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.gateway.exception.GatewayErrorWriter;
import com.legacyloop.gateway.security.JwtValidator;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * The security boundary of the whole platform.
 *
 * <ol>
 *   <li>public paths pass through untouched</li>
 *   <li>/internal/** from outside is rejected outright - those endpoints are service-to-service only</li>
 *   <li>otherwise a valid, non-blocklisted access token is required</li>
 *   <li>client-supplied X-User-* headers are stripped, then replaced with values taken from
 *       the verified token - this is what makes JwtHeaderAuthFilter safe downstream</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationGatewayFilter implements GlobalFilter, Ordered {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    /** Anything a logged-out browser must be able to reach. */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/verify-otp",
            "/api/v1/auth/resend-otp",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/api/v1/payments/webhook/**",
            "/api/v1/public/**",
            "/api/v1/institution/public-config",
            "/api/v1/institution/academic-structure",
            "/fallback/**",
            "/actuator/health/**",
            "/actuator/info",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/*/v3/api-docs/**"
    );

    private final JwtValidator jwtValidator;
    private final ReactiveStringRedisTemplate redisTemplate;
    private final GatewayErrorWriter errorWriter;

    @Value("${legacyloop.security.internal-api-key}")
    private String internalApiKey;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isPublic(path)) {
            return chain.filter(exchange.mutate().request(stripIdentityHeaders(request)).build());
        }

        // /internal/** is reachable only inside the network, and only with the shared key.
        if (path.startsWith("/internal/")) {
            String presented = request.getHeaders().getFirst(SecurityConstants.HEADER_INTERNAL_API_KEY);
            if (presented == null || !presented.equals(internalApiKey)) {
                log.warn("Blocked external call to internal endpoint {}", path);
                return errorWriter.write(exchange, ErrorCode.ACCESS_DENIED);
            }
            return chain.filter(exchange);
        }

        String token = extractToken(request);
        if (token == null) {
            return errorWriter.write(exchange, ErrorCode.UNAUTHENTICATED);
        }

        Claims claims = jwtValidator.parse(token);
        if (claims == null) {
            return errorWriter.write(exchange, ErrorCode.TOKEN_INVALID);
        }

        String jti = claims.getId();
        if (jti == null) {
            return errorWriter.write(exchange, ErrorCode.TOKEN_INVALID);
        }

        // Logout adds the jti to Redis until the token would have expired anyway.
        return redisTemplate.hasKey(SecurityConstants.JWT_BLOCKLIST_PREFIX + jti)
                .defaultIfEmpty(false)
                .onErrorResume(ex -> {
                    // Redis down: fail open on the blocklist rather than locking every user out.
                    // The token signature and expiry have already been verified.
                    log.error("Blocklist lookup failed, allowing request on signature alone", ex);
                    return Mono.just(false);
                })
                .flatMap(blocked -> {
                    if (Boolean.TRUE.equals(blocked)) {
                        return errorWriter.write(exchange, ErrorCode.TOKEN_EXPIRED);
                    }
                    return chain.filter(exchange.mutate()
                            .request(withIdentityHeaders(request, claims))
                            .build());
                });
    }

    private boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(pattern -> MATCHER.match(pattern, path));
    }

    private String extractToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst(SecurityConstants.AUTH_HEADER);
        if (header != null && header.startsWith(SecurityConstants.BEARER_PREFIX)) {
            String token = header.substring(SecurityConstants.BEARER_PREFIX.length()).trim();
            return token.isEmpty() ? null : token;
        }
        // WebSocket handshakes cannot set headers from the browser, so the SPA passes the
        // token as a query parameter on /ws.
        String queryToken = request.getQueryParams().getFirst("token");
        return (queryToken == null || queryToken.isBlank()) ? null : queryToken;
    }

    /** A client must never be able to forge an identity by sending these itself. */
    private ServerHttpRequest stripIdentityHeaders(ServerHttpRequest request) {
        return request.mutate()
                .headers(headers -> {
                    headers.remove(SecurityConstants.HEADER_USER_ID);
                    headers.remove(SecurityConstants.HEADER_USER_EMAIL);
                    headers.remove(SecurityConstants.HEADER_USER_ROLES);
                    headers.remove(SecurityConstants.HEADER_USER_PREMIUM);
                    headers.remove(SecurityConstants.HEADER_INTERNAL_API_KEY);
                })
                .build();
    }

    private ServerHttpRequest withIdentityHeaders(ServerHttpRequest request, Claims claims) {
        Object rolesClaim = claims.get(SecurityConstants.CLAIM_ROLES);
        String roles = switch (rolesClaim) {
            case null -> "";
            case List<?> list -> String.join(SecurityConstants.ROLE_DELIMITER,
                    list.stream().map(String::valueOf).toList());
            default -> String.valueOf(rolesClaim);
        };

        return stripIdentityHeaders(request).mutate()
                .header(SecurityConstants.HEADER_USER_ID, claims.getSubject())
                .header(SecurityConstants.HEADER_USER_EMAIL,
                        String.valueOf(claims.get(SecurityConstants.CLAIM_EMAIL, String.class)))
                .header(SecurityConstants.HEADER_USER_ROLES, roles)
                .header(SecurityConstants.HEADER_USER_PREMIUM,
                        String.valueOf(Boolean.TRUE.equals(claims.get(SecurityConstants.CLAIM_PREMIUM, Boolean.class))))
                .build();
    }

    @Override
    public int getOrder() {
        return CorrelationIdGatewayFilter.ORDER + 10;
    }
}
