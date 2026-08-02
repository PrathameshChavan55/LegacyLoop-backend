package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.constant.AuthConstants;
import com.legacyloop.auth.entity.RefreshToken;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.repository.RefreshTokenRepository;
import com.legacyloop.auth.security.JwtTokenProvider;
import com.legacyloop.auth.service.AuditService;
import com.legacyloop.auth.service.TokenService;
import com.legacyloop.auth.util.HashUtil;
import com.legacyloop.common.constant.SecurityConstants;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Rotating refresh tokens with theft detection.
 *
 * <p>Every refresh consumes the presented token and issues a replacement in the same family.
 * If a token that was already consumed shows up again, either the user replayed it or someone
 * stole it - we cannot tell which, so the safe move is to revoke the whole family and force
 * a fresh login. This is the OAuth 2.1 recommended behaviour.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate redisTemplate;
    private final AuditService auditService;

    @Value("${legacyloop.jwt.refresh-expiration-ms:604800000}")
    private long refreshTtlMillis;

    @Override
    @Transactional
    public String issueRefreshToken(User user, String ipAddress, String userAgent) {
        return createToken(user, UUID.randomUUID().toString(), ipAddress, userAgent);
    }

    private String createToken(User user, String familyId, String ipAddress, String userAgent) {
        String raw = HashUtil.randomToken();
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .tokenHash(HashUtil.sha256(raw))
                .familyId(familyId)
                .expiresAt(Instant.now().plusMillis(refreshTtlMillis))
                .revoked(false)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .createdAt(Instant.now())
                .build();
        refreshTokenRepository.save(token);
        return raw;
    }

    @Override
    @Transactional
    public RotatedToken consumeAndRotate(String rawToken, String ipAddress, String userAgent) {
        String hash = HashUtil.sha256(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.TOKEN_INVALID));

        if (existing.getConsumedAt() != null || existing.isRevoked()) {
            // Replay: kill every descendant of this login.
            int revoked = refreshTokenRepository.revokeFamily(existing.getFamilyId());
            log.error("Refresh token reuse detected for user {} - revoked {} tokens in family {}",
                    existing.getUser().getId(), revoked, existing.getFamilyId());
            auditService.record(existing.getUser().getId(), AuthConstants.ACTION_TOKEN_REUSE_DETECTED,
                    "RefreshToken", existing.getFamilyId(), "ip=" + ipAddress);
            throw new UnauthorizedException(ErrorCode.REFRESH_TOKEN_REUSED);
        }

        if (existing.isExpired()) {
            throw new UnauthorizedException(ErrorCode.TOKEN_EXPIRED);
        }

        existing.setConsumedAt(Instant.now());
        refreshTokenRepository.save(existing);

        User user = existing.getUser();
        String replacement = createToken(user, existing.getFamilyId(), ipAddress, userAgent);
        return new RotatedToken(replacement, user);
    }

    @Override
    @Transactional
    public void revokeByRawToken(String rawToken) {
        refreshTokenRepository.findByTokenHash(HashUtil.sha256(rawToken))
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    @Override
    @Transactional
    public void revokeAllForUser(Long userId) {
        int revoked = refreshTokenRepository.revokeAllForUser(userId);
        log.info("Revoked {} refresh tokens for user {}", revoked, userId);
    }

    @Override
    public void blocklistAccessToken(String accessToken) {
        Claims claims = jwtTokenProvider.parseIgnoringExpiry(accessToken);
        if (claims == null || claims.getId() == null || claims.getExpiration() == null) {
            return;
        }
        long remainingMillis = claims.getExpiration().getTime() - System.currentTimeMillis();
        if (remainingMillis <= 0) {
            return;     // already expired, nothing to block
        }
        try {
            redisTemplate.opsForValue().set(
                    SecurityConstants.JWT_BLOCKLIST_PREFIX + claims.getId(),
                    "1",
                    Duration.ofMillis(remainingMillis));
        } catch (Exception ex) {
            // Not fatal: the token still expires on its own within 15 minutes.
            log.error("Could not blocklist token {} - Redis unavailable", claims.getId(), ex);
        }
    }
}
