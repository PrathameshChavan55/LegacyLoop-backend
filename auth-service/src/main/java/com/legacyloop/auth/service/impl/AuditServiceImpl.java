package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.entity.AuditLog;
import com.legacyloop.auth.entity.LoginHistory;
import com.legacyloop.auth.repository.AuditLogRepository;
import com.legacyloop.auth.repository.LoginHistoryRepository;
import com.legacyloop.auth.service.AuditService;
import com.legacyloop.common.constant.SecurityConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * REQUIRES_NEW on purpose: an audit row must survive even when the business transaction
 * rolls back. A failed login is exactly the case you most want recorded.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final LoginHistoryRepository loginHistoryRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long actorUserId, String action, String targetType, String targetId, String details) {
        try {
            auditLogRepository.save(AuditLog.builder()
                    .actorUserId(actorUserId)
                    .action(action)
                    .targetType(targetType)
                    .targetId(targetId)
                    .details(details)
                    .correlationId(MDC.get(SecurityConstants.MDC_CORRELATION_ID))
                    .occurredAt(Instant.now())
                    .build());
        } catch (Exception ex) {
            // Auditing must never break the request it is auditing.
            log.error("Failed to write audit log for action {}", action, ex);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLogin(Long userId, String email, boolean successful, String failureReason,
                            String ipAddress, String userAgent) {
        try {
            loginHistoryRepository.save(LoginHistory.builder()
                    .userId(userId)
                    .email(email)
                    .successful(successful)
                    .failureReason(failureReason)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .loggedInAt(Instant.now())
                    .build());
        } catch (Exception ex) {
            log.error("Failed to write login history for {}", email, ex);
        }
    }
}
