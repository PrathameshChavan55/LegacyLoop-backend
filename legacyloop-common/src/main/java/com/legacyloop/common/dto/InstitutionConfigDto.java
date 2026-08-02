package com.legacyloop.common.dto;

import java.io.Serializable;

/**
 * Everything a client needs to render the product for one institution: branding, the label
 * and format of the student identifier, and the vocabulary for the staff role.
 *
 * <p>Served unauthenticated from {@code GET /api/v1/institution/public-config} so the login
 * screen can brand itself, and consumed by the SPA to build its validation schema. That is
 * what stops the identifier regex from being duplicated — and drifting — between the
 * backend validator and the frontend form.</p>
 */
public record InstitutionConfigDto(
        Long institutionId,
        String code,
        String name,
        String shortName,
        String logoUrl,
        String faviconUrl,
        String address,
        String contactEmail,
        String contactPhone,
        String website,
        String themeColor,
        String academicYear,

        // ---- student identifier ----
        String identifierLabel,
        String identifierRegex,
        String identifierHint,
        boolean identifierRequired,

        // ---- vocabulary ----
        String staffRoleLabel,
        String studentRoleLabel,
        String alumniRoleLabel,
        String departmentLabel,
        String programLabel,
        String batchLabel,

        // ---- feature switches ----
        boolean referralsEnabled,
        boolean premiumEnabled,
        boolean aiAnalysisEnabled,
        boolean alumniSelfRegistration,
        boolean alumniRequiresApproval) implements Serializable {
}
