package com.legacyloop.auth.scheduler;

import com.legacyloop.auth.constant.AuthConstants;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.repository.OtpRepository;
import com.legacyloop.auth.repository.ProcessedEventRepository;
import com.legacyloop.auth.repository.RefreshTokenRepository;
import com.legacyloop.auth.repository.UserRepository;
import com.legacyloop.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CleanupScheduler {

    private final RefreshTokenRepository refreshTokenRepository;
    private final OtpRepository otpRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    /** Hourly: drop tokens and OTPs that can no longer be used. */
    @Transactional
    @Scheduled(cron = "0 0 * * * *")
    public void purgeExpiredCredentials() {
        int tokens = refreshTokenRepository.deleteExpiredAndRevoked(Instant.now());
        int otps = otpRepository.deleteExpired(Instant.now());
        if (tokens > 0 || otps > 0) {
            log.info("Cleanup removed {} refresh tokens and {} OTPs", tokens, otps);
        }
    }

    /** Daily: trim the idempotency ledger. */
    @Transactional
    @Scheduled(cron = "0 30 3 * * *")
    public void purgeProcessedEvents() {
        int removed = processedEventRepository.deleteOlderThan(
                Instant.now().minus(AuthConstants.PROCESSED_EVENT_RETENTION));
        log.info("Cleanup removed {} processed-event records", removed);
    }

    /**
     * Hourly: revoke premium whose window has closed. Payment-service also emits an expiry
     * event; this is the belt-and-braces path for a missed message.
     */
    @Scheduled(cron = "0 15 * * * *")
    public void expirePremium() {
        List<User> expired = userRepository.findExpiredPremiumUsers(Instant.now());
        for (User user : expired) {
            try {
                userService.applyPremium(user.getId(), false, null);
            } catch (Exception ex) {
                log.error("Could not expire premium for user {}", user.getId(), ex);
            }
        }
        if (!expired.isEmpty()) {
            log.info("Expired premium for {} users", expired.size());
        }
    }
}
