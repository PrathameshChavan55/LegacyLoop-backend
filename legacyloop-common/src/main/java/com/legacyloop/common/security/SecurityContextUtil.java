package com.legacyloop.common.security;

import com.legacyloop.common.enums.Role;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ForbiddenException;
import com.legacyloop.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Read the current principal without injecting HttpServletRequest into the service layer. */
public final class SecurityContextUtil {

    private SecurityContextUtil() {
    }

    public static Optional<AuthenticatedUser> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public static AuthenticatedUser requireUser() {
        return currentUser()
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.UNAUTHENTICATED));
    }

    public static Long requireUserId() {
        return requireUser().userId();
    }

    /** Ownership guard used by services and by the {@code @ownership} SpEL bean. */
    public static void requireOwnerOrAdmin(Long ownerUserId) {
        AuthenticatedUser user = requireUser();
        if (!user.isOwner(ownerUserId) && !user.isPlatformAdmin()) {
            throw new ForbiddenException(ErrorCode.NOT_RESOURCE_OWNER);
        }
    }

    public static void requirePremium() {
        if (!requireUser().premium()) {
            throw new ForbiddenException(ErrorCode.PREMIUM_REQUIRED);
        }
    }

    public static boolean hasRole(Role role) {
        return currentUser().map(u -> u.hasRole(role)).orElse(false);
    }
}
