package com.legacyloop.auth.institution.service;

import com.legacyloop.common.constant.InstitutionConstants;
import com.legacyloop.common.dto.InstitutionConfigDto;
import com.legacyloop.common.validation.IdentifierPatternProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Feeds the institution's configured identifier rules to the bean-validation layer.
 *
 * <p>{@code @Lazy} on the service breaks the cycle that would otherwise form: the validator
 * factory is built during context startup, before the service is ready.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SettingsIdentifierPatternProvider implements IdentifierPatternProvider {

    private final @Lazy InstitutionService institutionService;

    private InstitutionConfigDto config() {
        try {
            return institutionService.publicConfig();
        } catch (Exception ex) {
            // During first boot no institution exists yet. Registration must still validate
            // against something sane rather than failing with a 500.
            log.debug("No institution configured yet, using default identifier rules");
            return null;
        }
    }

    @Override
    public String regex() {
        InstitutionConfigDto config = config();
        return config == null ? InstitutionConstants.DEFAULT_IDENTIFIER_REGEX : config.identifierRegex();
    }

    @Override
    public String label() {
        InstitutionConfigDto config = config();
        return config == null ? InstitutionConstants.DEFAULT_IDENTIFIER_LABEL : config.identifierLabel();
    }

    @Override
    public String hint() {
        InstitutionConfigDto config = config();
        return config == null ? InstitutionConstants.DEFAULT_IDENTIFIER_HINT : config.identifierHint();
    }

    @Override
    public boolean required() {
        InstitutionConfigDto config = config();
        return config == null || config.identifierRequired();
    }
}
