package com.legacyloop.auth.institution.controller;

import com.legacyloop.auth.institution.dto.InstitutionDtos.*;
import com.legacyloop.auth.institution.service.InstitutionService;
import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.InstitutionConfigDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Branding, settings and the academic structure - the master data everything else hangs off.
 *
 * <p>Two endpoints are public because the sign-in and registration screens render before
 * anyone has a token. Everything that writes is staff or admin.</p>
 */
@RestController
@RequestMapping("/api/v1/institution")
@RequiredArgsConstructor
@Tag(name = "Institution", description = "Branding, settings and the academic structure")
public class InstitutionController {

    /** One place to change if the authority rule for master data ever moves. */
    private static final String MANAGES_MASTER_DATA =
            "hasAnyRole('INSTITUTION_STAFF','PLATFORM_ADMIN')";

    private final InstitutionService institutionService;

    // ---------------- public ----------------

    @GetMapping("/public-config")
    @Operation(summary = "Branding and vocabulary for this deployment",
            description = "Unauthenticated so the sign-in screen can brand itself. Also carries the "
                    + "student identifier label and pattern, which is what keeps client-side and "
                    + "server-side validation from drifting apart.")
    public ResponseEntity<ApiResponse<InstitutionConfigDto>> publicConfig() {
        return ResponseEntity.ok(ApiResponse.success(institutionService.publicConfig()));
    }

    @GetMapping("/academic-structure")
    @Operation(summary = "Open departments, programs, branches and batches",
            description = "Feeds the registration and profile dropdowns. Open rows only.")
    public ResponseEntity<ApiResponse<AcademicStructureResponse>> academicStructure() {
        return ResponseEntity.ok(ApiResponse.success(institutionService.academicStructure()));
    }

    // ---------------- administration ----------------

    @GetMapping("/academic-structure/all")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Everything, closed rows included",
            description = "Batches carry a student count so closing one is an informed decision.")
    public ResponseEntity<ApiResponse<AcademicStructureResponse>> fullAcademicStructure() {
        return ResponseEntity.ok(ApiResponse.success(institutionService.fullAcademicStructure()));
    }

    @PutMapping("/branding")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Update name, logo, contact details and theme")
    public ResponseEntity<ApiResponse<InstitutionConfigDto>> updateBranding(
            @Valid @RequestBody UpdateBrandingRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateBranding(request), "Branding updated"));
    }

    @PutMapping("/settings")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Update the identifier rules, vocabulary and feature switches")
    public ResponseEntity<ApiResponse<InstitutionConfigDto>> updateSettings(
            @Valid @RequestBody UpdateSettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateSettings(request), "Settings updated"));
    }

    // ---------------- departments ----------------

    @PostMapping("/departments")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Add a department")
    public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(
            @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(institutionService.createDepartment(request), "Department added"));
    }

    @PutMapping("/departments/{departmentId}")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Rename a department", description = "The code is fixed once created.")
    public ResponseEntity<ApiResponse<DepartmentResponse>> updateDepartment(
            @PathVariable Long departmentId, @Valid @RequestBody UpdateDepartmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateDepartment(departmentId, request), "Department updated"));
    }

    @PatchMapping("/departments/{departmentId}/status")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Close or reopen a department")
    public ResponseEntity<ApiResponse<DepartmentResponse>> setDepartmentActive(
            @PathVariable Long departmentId, @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.setDepartmentActive(departmentId, active),
                active ? "Department reopened" : "Department closed"));
    }

    // ---------------- programs ----------------

    @PostMapping("/programs")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Add a program")
    public ResponseEntity<ApiResponse<ProgramResponse>> createProgram(
            @Valid @RequestBody ProgramRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(institutionService.createProgram(request), "Program added"));
    }

    @PutMapping("/programs/{programId}")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Update a program")
    public ResponseEntity<ApiResponse<ProgramResponse>> updateProgram(
            @PathVariable Long programId, @Valid @RequestBody UpdateProgramRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateProgram(programId, request), "Program updated"));
    }

    @PatchMapping("/programs/{programId}/status")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Close or reopen a program")
    public ResponseEntity<ApiResponse<ProgramResponse>> setProgramActive(
            @PathVariable Long programId, @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.setProgramActive(programId, active),
                active ? "Program reopened" : "Program closed"));
    }

    // ---------------- branches ----------------

    @PostMapping("/branches")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Add a branch or specialisation")
    public ResponseEntity<ApiResponse<BranchResponse>> createBranch(
            @Valid @RequestBody BranchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(institutionService.createBranch(request), "Branch added"));
    }

    @PutMapping("/branches/{branchId}")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Update a branch")
    public ResponseEntity<ApiResponse<BranchResponse>> updateBranch(
            @PathVariable Long branchId, @Valid @RequestBody UpdateBranchRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateBranch(branchId, request), "Branch updated"));
    }

    @PatchMapping("/branches/{branchId}/status")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Close or reopen a branch")
    public ResponseEntity<ApiResponse<BranchResponse>> setBranchActive(
            @PathVariable Long branchId, @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.setBranchActive(branchId, active),
                active ? "Branch reopened" : "Branch closed"));
    }

    // ---------------- batches ----------------

    @PostMapping("/batches")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Add a batch or cohort", description = "Any label format the institution uses")
    public ResponseEntity<ApiResponse<BatchResponse>> createBatch(
            @Valid @RequestBody BatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(institutionService.createBatch(request), "Batch added"));
    }

    @PutMapping("/batches/{batchId}")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Update a batch", description = "The code is fixed - student records use it.")
    public ResponseEntity<ApiResponse<BatchResponse>> updateBatch(
            @PathVariable Long batchId, @Valid @RequestBody UpdateBatchRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.updateBatch(batchId, request), "Batch updated"));
    }

    @PatchMapping("/batches/{batchId}/status")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Close or reopen a batch",
            description = "Closed batches drop out of registration but keep their student records.")
    public ResponseEntity<ApiResponse<BatchResponse>> setBatchActive(
            @PathVariable Long batchId, @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.success(
                institutionService.setBatchActive(batchId, active),
                active ? "Batch reopened" : "Batch closed"));
    }

    @DeleteMapping("/batches/{batchId}")
    @PreAuthorize(MANAGES_MASTER_DATA)
    @Operation(summary = "Close a batch",
            description = "Deprecated. Use PATCH /batches/{id}/status?active=false.",
            deprecated = true)
    public ResponseEntity<ApiResponse<Void>> deactivateBatch(@PathVariable Long batchId) {
        institutionService.setBatchActive(batchId, false);
        return ResponseEntity.ok(ApiResponse.message("Batch closed"));
    }
}
