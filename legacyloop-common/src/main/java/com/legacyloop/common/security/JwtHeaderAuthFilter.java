package com.legacyloop.common.security;

import com.legacyloop.common.enums.Role;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.legacyloop.common.constant.SecurityConstants.HEADER_USER_EMAIL;
import static com.legacyloop.common.constant.SecurityConstants.HEADER_USER_ID;
import static com.legacyloop.common.constant.SecurityConstants.HEADER_USER_PREMIUM;
import static com.legacyloop.common.constant.SecurityConstants.HEADER_USER_ROLES;
import static com.legacyloop.common.constant.SecurityConstants.MDC_USER_ID;
import static com.legacyloop.common.constant.SecurityConstants.ROLE_DELIMITER;

/**
 * Builds the SecurityContext in core/feed/payment services from the headers the gateway
 * injected after it validated the JWT.
 *
 * <p>Safe only because these services are not reachable from outside the compose/VPC network
 * and the gateway strips any client-supplied X-User-* header. Auth-service does NOT use this
 * filter - it parses and verifies the token itself.</p>
 */
public class JwtHeaderAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtHeaderAuthFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String userIdHeader = request.getHeader(HEADER_USER_ID);
            if (StringUtils.hasText(userIdHeader)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {

                Long userId = Long.valueOf(userIdHeader.trim());
                String email = request.getHeader(HEADER_USER_EMAIL);
                boolean premium = Boolean.parseBoolean(request.getHeader(HEADER_USER_PREMIUM));
                Set<Role> roles = parseRoles(request.getHeader(HEADER_USER_ROLES));

                AuthenticatedUser principal = new AuthenticatedUser(userId, email, roles, premium);
                List<SimpleGrantedAuthority> authorities = roles.stream()
                        .map(role -> new SimpleGrantedAuthority(role.name()))
                        .toList();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(principal, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                org.slf4j.MDC.put(MDC_USER_ID, String.valueOf(userId));
            }
            filterChain.doFilter(request, response);
        } catch (NumberFormatException ex) {
            log.warn("Rejecting request with unparseable {} header", HEADER_USER_ID);
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        } finally {
            org.slf4j.MDC.remove(MDC_USER_ID);
        }
    }

    private Set<Role> parseRoles(String header) {
        Set<Role> roles = new LinkedHashSet<>();
        if (!StringUtils.hasText(header)) {
            return roles;
        }
        for (String raw : header.split(ROLE_DELIMITER)) {
            Role role = Role.from(raw);
            if (role != null) {
                roles.add(role);
            } else {
                log.debug("Ignoring unknown role in header: {}", raw);
            }
        }
        return roles;
    }
}
