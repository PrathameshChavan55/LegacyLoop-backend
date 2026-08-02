package com.legacyloop.auth.service;

public interface AuditService {

    void record(Long actorUserId, String action, String targetType, String targetId, String details);

    void recordLogin(Long userId, String email, boolean successful, String failureReason,
                     String ipAddress, String userAgent);
}
