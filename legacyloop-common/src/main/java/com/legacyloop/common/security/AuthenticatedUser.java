package com.legacyloop.common.security;

import com.legacyloop.common.enums.Role;

import java.io.Serializable;
import java.util.Set;

/** The principal placed in the SecurityContext of every downstream service. */
public record AuthenticatedUser(
        Long userId,
        String email,
        Set<Role> roles,
        boolean premium) implements Serializable {

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public boolean isPlatformAdmin() {
        return hasRole(Role.ROLE_PLATFORM_ADMIN);
    }

    /** Staff or platform admin — the institution-side authority most guards actually mean. */
    public boolean isStaff() {
        return hasRole(Role.ROLE_INSTITUTION_STAFF) || isPlatformAdmin();
    }

    /**
     * @deprecated ambiguous once "admin" could mean institution staff or the platform
     * operator. Use {@link #isPlatformAdmin()} or {@link #isStaff()}.
     */
    @Deprecated(since = "1.1.0")
    public boolean isAdmin() {
        return isPlatformAdmin();
    }

    public boolean isOwner(Long ownerUserId) {
        return ownerUserId != null && ownerUserId.equals(userId);
    }
}
