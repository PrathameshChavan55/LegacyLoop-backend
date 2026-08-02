package com.legacyloop.auth.config;

import com.legacyloop.common.constant.SecurityConstants;
import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.ErrorDetail;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.filter.CorrelationIdFilter;
import com.legacyloop.common.security.JwtHeaderAuthFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless. CSRF disabled (no cookies carry authority). CORS is NOT configured here -
 * the gateway owns it; doing it twice produces duplicate headers and the browser blocks
 * the response.
 *
 * <p>Authentication comes from the X-User-* headers the gateway injected after it verified
 * the JWT, via the shared {@link JwtHeaderAuthFilter}.</p>
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /*
     * NOT declared as @Bean on purpose. Boot auto-registers any Filter bean in the servlet
     * chain as well, so a @Bean filter would run twice - once outside the security chain and
     * once inside it. Instantiating them here keeps each one in exactly one place.
     */

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/verify-otp",
                                "/api/v1/auth/resend-otp",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/institution/public-config",
                                "/api/v1/institution/academic-structure",
                                "/actuator/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html").permitAll()
                        // guarded by the gateway's internal-api-key check, not by a JWT
                        .requestMatchers("/internal/**").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasAnyRole("PLATFORM_ADMIN", "INSTITUTION_STAFF")
                        .anyRequest().authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                writeError(response, ErrorCode.UNAUTHENTICATED, request.getRequestURI()))
                        .accessDeniedHandler((request, response, ex) ->
                                writeError(response, ErrorCode.ACCESS_DENIED, request.getRequestURI())))
                .addFilterBefore(new CorrelationIdFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new JwtHeaderAuthFilter(), CorrelationIdFilter.class);

        return http.build();
    }

    private void writeError(HttpServletResponse response, ErrorCode code, String path) throws java.io.IOException {
        response.setStatus(code.getHttpStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorDetail detail = new ErrorDetail(code.getCode(), code.getDefaultMessage(), path);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.failure(detail)));
    }

    /** Referenced from @PreAuthorize as {@code @sec}. */
    @Bean("sec")
    public SecurityExpressions securityExpressions() {
        return new SecurityExpressions();
    }

    /** Ownership checks kept out of the service body. */
    public static class SecurityExpressions {

        public boolean isSelf(Long userId) {
            return com.legacyloop.common.security.SecurityContextUtil.currentUser()
                    .map(user -> user.isOwner(userId) || user.isPlatformAdmin())
                    .orElse(false);
        }

        public boolean headerPresent(jakarta.servlet.http.HttpServletRequest request) {
            return request.getHeader(SecurityConstants.HEADER_USER_ID) != null;
        }
    }
}
