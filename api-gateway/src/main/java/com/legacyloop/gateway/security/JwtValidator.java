package com.legacyloop.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Verifies the access token signature and expiry. Nothing else in the gateway parses JWTs.
 */
@Slf4j
@Component
public class JwtValidator {

    private final SecretKey key;
    private final String issuer;

    public JwtValidator(@Value("${legacyloop.jwt.secret}") String secret,
                        @Value("${legacyloop.jwt.issuer:legacyloop}") String issuer) {
        this.key = buildKey(secret);
        this.issuer = issuer;
    }

    private SecretKey buildKey(String secret) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 64) {
            // HS512 needs a 512-bit key. Failing loudly at startup beats failing per request.
            throw new IllegalStateException(
                    "JWT_SECRET must decode to at least 64 bytes. Generate one with: openssl rand -base64 64");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /**
     * @return the claims when the token is valid, otherwise {@code null} (the caller turns
     *         that into a 401 - no exception crosses into the reactive chain).
     */
    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            log.debug("Rejected expired token for subject {}", ex.getClaims().getSubject());
            return null;
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejected invalid token: {}", ex.getMessage());
            return null;
        }
    }
}
