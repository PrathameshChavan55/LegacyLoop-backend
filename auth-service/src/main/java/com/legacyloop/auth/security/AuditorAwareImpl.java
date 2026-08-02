package com.legacyloop.auth.security;

import com.legacyloop.common.security.SecurityContextUtil;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Fills created_by / updated_by from the authenticated principal. */
@Component("auditorAware")
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        return SecurityContextUtil.currentUser()
                .map(user -> String.valueOf(user.userId()))
                .or(() -> Optional.of("system"));
    }
}
