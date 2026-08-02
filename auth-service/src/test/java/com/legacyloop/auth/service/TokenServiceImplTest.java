package com.legacyloop.auth.service;

import com.legacyloop.auth.entity.RefreshToken;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.repository.RefreshTokenRepository;
import com.legacyloop.auth.security.JwtTokenProvider;
import com.legacyloop.auth.service.impl.TokenServiceImpl;
import com.legacyloop.auth.util.HashUtil;
import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TokenServiceImplTest {

    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private AuditService auditService;

    @InjectMocks private TokenServiceImpl tokenService;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(tokenService, "refreshTtlMillis", 604800000L);
        user = User.builder().id(7L).email("s@example.org").build();
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("the raw token is never what gets stored")
    void storesOnlyTheHash() {
        String raw = tokenService.issueRefreshToken(user, "127.0.0.1", "junit");

        verify(refreshTokenRepository).save(org.mockito.ArgumentMatchers.argThat(token ->
                token.getTokenHash().equals(HashUtil.sha256(raw))
                        && !token.getTokenHash().equals(raw)));
    }

    @Test
    @DisplayName("rotating consumes the old token and returns a different one")
    void rotatesToken() {
        String raw = "original-token";
        RefreshToken stored = usableToken(raw);
        when(refreshTokenRepository.findByTokenHash(HashUtil.sha256(raw))).thenReturn(Optional.of(stored));

        TokenService.RotatedToken rotated = tokenService.consumeAndRotate(raw, "127.0.0.1", "junit");

        assertThat(stored.getConsumedAt()).isNotNull();
        assertThat(rotated.rawToken()).isNotEqualTo(raw);
        assertThat(rotated.user().getId()).isEqualTo(7L);
    }

    @Test
    @DisplayName("replaying a consumed token revokes the entire family")
    void detectsReuse() {
        String raw = "stolen-token";
        RefreshToken stored = usableToken(raw);
        stored.setConsumedAt(Instant.now().minusSeconds(60));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> tokenService.consumeAndRotate(raw, "10.0.0.9", "attacker"))
                .isInstanceOf(UnauthorizedException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.REFRESH_TOKEN_REUSED);

        verify(refreshTokenRepository).revokeFamily(stored.getFamilyId());
    }

    @Test
    @DisplayName("an expired refresh token is rejected")
    void rejectsExpired() {
        String raw = "old-token";
        RefreshToken stored = usableToken(raw);
        stored.setExpiresAt(Instant.now().minusSeconds(1));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> tokenService.consumeAndRotate(raw, "127.0.0.1", "junit"))
                .isInstanceOf(UnauthorizedException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.TOKEN_EXPIRED);
    }

    @Test
    @DisplayName("an unknown token is rejected rather than silently ignored")
    void rejectsUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tokenService.consumeAndRotate("nonsense", "127.0.0.1", "junit"))
                .isInstanceOf(UnauthorizedException.class);
    }

    private RefreshToken usableToken(String raw) {
        return RefreshToken.builder()
                .id(1L)
                .user(user)
                .tokenHash(HashUtil.sha256(raw))
                .familyId("family-1")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .createdAt(Instant.now())
                .build();
    }
}
