package com.legacyloop.auth.security;

import com.legacyloop.auth.entity.Permission;
import com.legacyloop.auth.entity.RoleEntity;
import com.legacyloop.auth.entity.User;
import com.legacyloop.common.constant.SecurityConstants;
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
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Mints and reads access tokens. This is the ONLY place a token is created.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final String issuer;
    private final long accessTtlMillis;

    public JwtTokenProvider(@Value("${legacyloop.jwt.secret}") String secret,
                            @Value("${legacyloop.jwt.issuer:legacyloop}") String issuer,
                            @Value("${legacyloop.jwt.access-expiration-ms:900000}") long accessTtlMillis) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 64) {
            throw new IllegalStateException(
                    "JWT_SECRET must decode to at least 64 bytes. Generate one with: openssl rand -base64 64");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.issuer = issuer;
        this.accessTtlMillis = accessTtlMillis;
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        Set<String> permissions = user.getRoles().stream()
                .map(RoleEntity::getPermissions)
                .flatMap(Set::stream)
                .map(Permission::getName)
                .collect(Collectors.toSet());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(user.getId()))
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(accessTtlMillis)))
                .claims(Map.of(
                        SecurityConstants.CLAIM_EMAIL, user.getEmail(),
                        SecurityConstants.CLAIM_ROLES, List.copyOf(roles),
                        SecurityConstants.CLAIM_PERMISSIONS, List.copyOf(permissions),
                        SecurityConstants.CLAIM_PREMIUM, user.isPremiumActive(),
                        SecurityConstants.CLAIM_TOKEN_TYPE, "access"))
                .signWith(key)
                .compact();
    }

    /** Used by logout to find the jti that must go on the blocklist. */
    public Claims parseIgnoringExpiry(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (ExpiredJwtException ex) {
            return ex.getClaims();     // already expired: nothing to blocklist, but harmless
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Could not parse token on logout: {}", ex.getMessage());
            return null;
        }
    }

    public long getAccessTtlSeconds() {
        return accessTtlMillis / 1000;
    }
}
