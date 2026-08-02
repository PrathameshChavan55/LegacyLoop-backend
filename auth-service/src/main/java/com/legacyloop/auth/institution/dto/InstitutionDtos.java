package com.legacyloop.auth.institution.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class InstitutionDtos {

    private InstitutionDtos() {
    }

    /** Branding, editable by institution staff. */
    public record UpdateBrandingRequest(
            @NotBlank(message = "Institution name is required") @Size(max = 200) String name,
            @Size(max = 60) String shortName,
            @Size(max = 500) String logoUrl,
            @Size(max = 500) String faviconUrl,
            @Size(max = 500) String address,
            @Email(message = "Enter a valid email address") @Size(max = 150) String contactEmail,
            @Size(max = 30) String contactPhone,
            @Size(max = 300) String website,
            @Pattern(regexp = "^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})$",
                    message = "Use a hex colour such as #1F3BB3") String themeColor,
            @Size(max = 20) String academicYear) {
    }

    /**
     * Behaviour and vocabulary. The regex is validated for compilability before it is saved -
     * an uncompilable pattern here would reject every registration.
     */
    public record UpdateSettingsRequest(
            @NotBlank(message = "Give the identifier a name") @Size(max = 60) String identifierLabel,
            @NotBlank(message = "An identifier format is required") @Size(max = 300) String identifierRegex,
            @Size(max = 150) String identifierHint,
            Boolean identifierRequired,

            @Size(max = 60) String staffRoleLabel,
            @Size(max = 60) String studentRoleLabel,
            @Size(max = 60) String alumniRoleLabel,
            @Size(max = 60) String departmentLabel,
            @Size(max = 60) String programLabel,
            @Size(max = 60) String batchLabel,

            Boolean referralsEnabled,
            Boolean premiumEnabled,
            Boolean aiAnalysisEnabled,
            Boolean alumniSelfRegistration,
            Boolean alumniRequiresApproval) {
    }

    // ---------- create ----------

    public record DepartmentRequest(
            @NotBlank(message = "A short code is required") @Size(max = 40) String code,
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            @Size(max = 500) String description,
            Integer displayOrder) {
    }

    public record ProgramRequest(
            @NotBlank(message = "A short code is required") @Size(max = 40) String code,
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            @jakarta.validation.constraints.NotNull(message = "Choose a department") Long departmentId,
            @Size(max = 40) String level,
            @Min(1) @Max(120) Integer durationMonths,
            @Min(1) @Max(20) Integer totalSemesters,
            Integer displayOrder) {
    }

    public record BranchRequest(
            @NotBlank(message = "A short code is required") @Size(max = 40) String code,
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            @jakarta.validation.constraints.NotNull(message = "Choose a program") Long programId,
            Integer displayOrder) {
    }

    public record BatchRequest(
            @NotBlank(message = "A short code is required") @Size(max = 60) String code,
            @NotBlank(message = "A label is required") @Size(max = 100) String label,
            Long programId,
            Long branchId,
            @Min(1950) @Max(2100) Integer startYear,
            @Min(1950) @Max(2100) Integer endYear) {
    }

    // ---------- update ----------
    //
    // The code is not editable on any of these. It is the key a student record was written
    // with, so changing it would silently orphan every row that already points at it.
    // Everything a human actually mistypes - the label, the name - is editable.

    public record UpdateDepartmentRequest(
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            @Size(max = 500) String description,
            Integer displayOrder) {
    }

    public record UpdateProgramRequest(
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            Long departmentId,
            @Size(max = 40) String level,
            @Min(1) @Max(120) Integer durationMonths,
            @Min(1) @Max(20) Integer totalSemesters,
            Integer displayOrder) {
    }

    public record UpdateBranchRequest(
            @NotBlank(message = "A name is required") @Size(max = 150) String name,
            Long programId,
            Integer displayOrder) {
    }

    public record UpdateBatchRequest(
            @NotBlank(message = "A label is required") @Size(max = 100) String label,
            Long programId,
            Long branchId,
            @Min(1950) @Max(2100) Integer startYear,
            @Min(1950) @Max(2100) Integer endYear) {
    }

    // ---------- responses ----------

    public record DepartmentResponse(Long id, String code, String name, String description,
                                     int displayOrder, boolean active) {
    }

    public record ProgramResponse(Long id, String code, String name, Long departmentId,
                                  String departmentName, String level, Integer durationMonths,
                                  Integer totalSemesters, int displayOrder, boolean active) {
    }

    public record BranchResponse(Long id, String code, String name, Long programId,
                                 String programName, int displayOrder, boolean active) {
    }

    /**
     * {@code enrolledCount} is only populated on the admin listing. It is what makes
     * "close this batch" a decision rather than a guess - closing one with 40 students in it
     * is different from closing an empty one.
     */
    public record BatchResponse(Long id, String code, String label, Long programId,
                                String programName, Long branchId, String branchName,
                                Integer startYear, Integer endYear, boolean active,
                                Long enrolledCount) {
    }

    /** One call for everything a registration form needs to render. */
    public record AcademicStructureResponse(
            List<DepartmentResponse> departments,
            List<ProgramResponse> programs,
            List<BranchResponse> branches,
            List<BatchResponse> batches) {
    }
}
