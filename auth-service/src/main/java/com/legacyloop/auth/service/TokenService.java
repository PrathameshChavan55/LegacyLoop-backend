package com.legacyloop.auth.service;

import com.legacyloop.auth.entity.User;

public interface TokenService {

    /**
     * The raw refresh token plus the user it belongs to. The raw value exists only in this
     * object and in the HTTP response - the database holds a SHA-256 hash.
     */
    record RotatedToken(String rawToken, User user) {
    }

    /** Issues a brand-new refresh token family (a fresh login). */
    String issueRefreshToken(User user, String ipAddress, String userAgent);

    /** Rotates within the existing family; revokes the whole family if a used token reappears. */
    RotatedToken consumeAndRotate(String rawToken, String ipAddress, String userAgent);

    void revokeByRawToken(String rawToken);

    void revokeAllForUser(Long userId);

    void blocklistAccessToken(String accessToken);
}
