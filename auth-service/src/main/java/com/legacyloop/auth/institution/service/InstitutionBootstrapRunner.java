package com.legacyloop.auth.institution.service;

import com.legacyloop.auth.institution.entity.Institution;
import com.legacyloop.auth.institution.entity.InstitutionSettings;
import com.legacyloop.auth.institution.repository.InstitutionRepository;
import com.legacyloop.common.constant.InstitutionConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Creates the institution row on first start, from environment values.
 *
 * <p>Runs before {@code AdminBootstrapRunner} because the administrator belongs to an
 * institution. Idempotent — a restart with an institution already present does nothing, and
 * it never overwrites values an administrator has since edited in the UI.</p>
 *
 * <p>The defaults are deliberately neutral. A deployment that sets nothing gets
 * "Your Institution" and a permissive identifier rule, which is a visible prompt to
 * configure rather than a silent wrong answer.</p>
 */
@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class InstitutionBootstrapRunner implements ApplicationRunner {

    private final InstitutionRepository institutionRepository;

    @Value("${legacyloop.institution.code:}")
    private String code;

    @Value("${legacyloop.institution.name:}")
    private String name;

    @Value("${legacyloop.institution.short-name:}")
    private String shortName;

    @Value("${legacyloop.institution.logo-url:}")
    private String logoUrl;

    @Value("${legacyloop.institution.address:}")
    private String address;

    @Value("${legacyloop.institution.contact-email:}")
    private String contactEmail;

    @Value("${legacyloop.institution.contact-phone:}")
    private String contactPhone;

    @Value("${legacyloop.institution.website:}")
    private String website;

    @Value("${legacyloop.institution.theme-color:}")
    private String themeColor;

    @Value("${legacyloop.institution.academic-year:}")
    private String academicYear;

    @Value("${legacyloop.institution.identifier-label:}")
    private String identifierLabel;

    @Value("${legacyloop.institution.identifier-regex:}")
    private String identifierRegex;

    @Value("${legacyloop.institution.identifier-hint:}")
    private String identifierHint;

    @Value("${legacyloop.institution.staff-role-label:}")
    private String staffRoleLabel;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!institutionRepository.findByActiveTrue().isEmpty()) {
            log.debug("An active institution already exists - bootstrap skipped");
            return;
        }

        String resolvedCode = value(code, InstitutionConstants.DEFAULT_INSTITUTION_CODE);
        if (institutionRepository.existsByCodeIgnoreCase(resolvedCode)) {
            log.debug("Institution {} exists but is inactive - leaving it alone", resolvedCode);
            return;
        }

        Institution institution = Institution.builder()
                .code(resolvedCode)
                .name(value(name, InstitutionConstants.DEFAULT_INSTITUTION_NAME))
                .shortName(nullable(shortName))
                .logoUrl(nullable(logoUrl))
                .address(nullable(address))
                .contactEmail(nullable(contactEmail))
                .contactPhone(nullable(contactPhone))
                .website(nullable(website))
                .themeColor(value(themeColor, InstitutionConstants.DEFAULT_THEME_COLOR))
                .academicYear(nullable(academicYear))
                .active(true)
                .build();

        InstitutionSettings settings = InstitutionSettings.builder()
                .institution(institution)
                .identifierLabel(value(identifierLabel, InstitutionConstants.DEFAULT_IDENTIFIER_LABEL))
                .identifierRegex(value(identifierRegex, InstitutionConstants.DEFAULT_IDENTIFIER_REGEX))
                .identifierHint(value(identifierHint, InstitutionConstants.DEFAULT_IDENTIFIER_HINT))
                .identifierRequired(true)
                .staffRoleLabel(value(staffRoleLabel, InstitutionConstants.DEFAULT_STAFF_ROLE_LABEL))
                .studentRoleLabel("Student")
                .alumniRoleLabel("Alumni")
                .departmentLabel(InstitutionConstants.DEFAULT_DEPARTMENT_LABEL)
                .programLabel(InstitutionConstants.DEFAULT_PROGRAM_LABEL)
                .batchLabel(InstitutionConstants.DEFAULT_BATCH_LABEL)
                .referralsEnabled(true)
                .premiumEnabled(true)
                .aiAnalysisEnabled(true)
                .alumniSelfRegistration(true)
                .alumniRequiresApproval(true)
                .build();

        institution.setSettings(settings);
        institutionRepository.save(institution);

        log.info("Bootstrapped institution '{}' ({}), identifier label '{}'",
                institution.getName(), institution.getCode(), settings.getIdentifierLabel());

        if (!StringUtils.hasText(name)) {
            log.warn("INSTITUTION_NAME is not set - the platform will show '{}' until an "
                    + "administrator updates branding.", InstitutionConstants.DEFAULT_INSTITUTION_NAME);
        }
    }

    private String value(String configured, String fallback) {
        return StringUtils.hasText(configured) ? configured.trim() : fallback;
    }

    private String nullable(String configured) {
        return StringUtils.hasText(configured) ? configured.trim() : null;
    }
}
