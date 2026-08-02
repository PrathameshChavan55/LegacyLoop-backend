package com.legacyloop.auth.institution.service;

import com.legacyloop.auth.institution.dto.InstitutionDtos.*;
import com.legacyloop.common.dto.InstitutionConfigDto;

/**
 * The institution's own record and everything it defines: branding, vocabulary, and the
 * academic structure that registration and reporting hang off.
 *
 * <p>All four master entities now have the same lifecycle - create, update, close, reopen.
 * Before this, only batches could be closed and nothing could be edited at all, so a typo
 * in a label was permanent and a department created by mistake stayed in the dropdown
 * forever.</p>
 */
public interface InstitutionService {

    /** Unauthenticated: the login screen brands itself from this. */
    InstitutionConfigDto publicConfig();

    /** The id of the institution this deployment serves. */
    Long currentInstitutionId();

    InstitutionConfigDto updateBranding(UpdateBrandingRequest request);

    InstitutionConfigDto updateSettings(UpdateSettingsRequest request);

    /** Open rows only - this is what the registration dropdowns render. */
    AcademicStructureResponse academicStructure();

    /**
     * Everything, closed rows included, with student counts on each batch. Admin only:
     * a closed batch has to be visible somewhere or it can never be reopened.
     */
    AcademicStructureResponse fullAcademicStructure();

    // ---- departments ----
    DepartmentResponse createDepartment(DepartmentRequest request);

    DepartmentResponse updateDepartment(Long departmentId, UpdateDepartmentRequest request);

    DepartmentResponse setDepartmentActive(Long departmentId, boolean active);

    // ---- programs ----
    ProgramResponse createProgram(ProgramRequest request);

    ProgramResponse updateProgram(Long programId, UpdateProgramRequest request);

    ProgramResponse setProgramActive(Long programId, boolean active);

    // ---- branches ----
    BranchResponse createBranch(BranchRequest request);

    BranchResponse updateBranch(Long branchId, UpdateBranchRequest request);

    BranchResponse setBranchActive(Long branchId, boolean active);

    // ---- batches ----
    BatchResponse createBatch(BatchRequest request);

    BatchResponse updateBatch(Long batchId, UpdateBatchRequest request);

    BatchResponse setBatchActive(Long batchId, boolean active);

    /** @deprecated use {@link #setBatchActive(Long, boolean)}. Kept so 1.0 clients keep working. */
    @Deprecated(since = "1.1.0", forRemoval = true)
    void deactivateBatch(Long batchId);
}
