package com.legacyloop.auth.service;

import com.legacyloop.auth.dto.request.AdminCreateUserRequest;
import com.legacyloop.auth.dto.response.UserResponse;

/**
 * Account provisioning done by an administrator, as opposed to self-registration.
 *
 * <p>Kept out of {@link UserService} on purpose. UserService is what every signed-in user
 * touches; this is a privileged surface with a different authority rule, and mixing the two
 * makes the {@code @PreAuthorize} story harder to read at review time.</p>
 */
public interface AdminAccountService {

    /**
     * Creates an already-verified, already-active account of any role.
     *
     * @param actingUserId the administrator making the change, for the audit trail
     */
    UserResponse create(AdminCreateUserRequest request, Long actingUserId);

    /** Sets a new password and revokes every session the account currently holds. */
    void resetPassword(Long userId, String newPassword, Long actingUserId);
}
