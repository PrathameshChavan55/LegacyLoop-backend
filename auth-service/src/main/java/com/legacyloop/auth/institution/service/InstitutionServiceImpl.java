package com.legacyloop.auth.institution.service;

import com.legacyloop.auth.institution.dto.InstitutionDtos.*;
import com.legacyloop.auth.institution.entity.*;
import com.legacyloop.auth.institution.repository.*;
import com.legacyloop.auth.repository.UserRepository;
import com.legacyloop.common.constant.InstitutionConstants;
import com.legacyloop.common.dto.InstitutionConfigDto;
import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ConflictException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstitutionServiceImpl implements InstitutionService {

    private final InstitutionRepository institutionRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final BranchRepository branchRepository;
    private final BatchRepository batchRepository;
    private final UserRepository userRepository;

    /**
     * Phase 1 is single-tenant: resolve the one active institution. Phase 2 replaces this
     * body with a TenantContext lookup and nothing above it changes - which is exactly why
     * every caller goes through this method rather than querying directly.
     */
    @Transactional(readOnly = true)
    public Institution current() {
        return institutionRepository.findByActiveTrue().stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INSTITUTION_NOT_FOUND,
                        "No active institution is configured. Run the bootstrap or create one."));
    }

    @Override
    @Transactional(readOnly = true)
    public Long currentInstitutionId() {
        return current().getId();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(InstitutionConstants.CACHE_INSTITUTION_CONFIG)
    public InstitutionConfigDto publicConfig() {
        Institution institution = current();
        InstitutionSettings settings = institution.getSettings();

        return new InstitutionConfigDto(
                institution.getId(),
                institution.getCode(),
                institution.getName(),
                institution.getShortName(),
                institution.getLogoUrl(),
                institution.getFaviconUrl(),
                institution.getAddress(),
                institution.getContactEmail(),
                institution.getContactPhone(),
                institution.getWebsite(),
                fallback(institution.getThemeColor(), InstitutionConstants.DEFAULT_THEME_COLOR),
                institution.getAcademicYear(),

                fallback(settings == null ? null : settings.getIdentifierLabel(),
                        InstitutionConstants.DEFAULT_IDENTIFIER_LABEL),
                fallback(settings == null ? null : settings.getIdentifierRegex(),
                        InstitutionConstants.DEFAULT_IDENTIFIER_REGEX),
                fallback(settings == null ? null : settings.getIdentifierHint(),
                        InstitutionConstants.DEFAULT_IDENTIFIER_HINT),
                settings == null || settings.isIdentifierRequired(),

                fallback(settings == null ? null : settings.getStaffRoleLabel(),
                        InstitutionConstants.DEFAULT_STAFF_ROLE_LABEL),
                fallback(settings == null ? null : settings.getStudentRoleLabel(), "Student"),
                fallback(settings == null ? null : settings.getAlumniRoleLabel(), "Alumni"),
                fallback(settings == null ? null : settings.getDepartmentLabel(),
                        InstitutionConstants.DEFAULT_DEPARTMENT_LABEL),
                fallback(settings == null ? null : settings.getProgramLabel(),
                        InstitutionConstants.DEFAULT_PROGRAM_LABEL),
                fallback(settings == null ? null : settings.getBatchLabel(),
                        InstitutionConstants.DEFAULT_BATCH_LABEL),

                settings == null || settings.isReferralsEnabled(),
                settings == null || settings.isPremiumEnabled(),
                settings == null || settings.isAiAnalysisEnabled(),
                settings == null || settings.isAlumniSelfRegistration(),
                settings == null || settings.isAlumniRequiresApproval());
    }

    private String fallback(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    @Override
    @Transactional
    @CacheEvict(value = InstitutionConstants.CACHE_INSTITUTION_CONFIG, allEntries = true)
    public InstitutionConfigDto updateBranding(UpdateBrandingRequest request) {
        Institution institution = current();

        institution.setName(request.name().trim());
        institution.setShortName(request.shortName());
        institution.setLogoUrl(request.logoUrl());
        institution.setFaviconUrl(request.faviconUrl());
        institution.setAddress(request.address());
        institution.setContactEmail(request.contactEmail());
        institution.setContactPhone(request.contactPhone());
        institution.setWebsite(request.website());
        if (StringUtils.hasText(request.themeColor())) {
            institution.setThemeColor(request.themeColor());
        }
        institution.setAcademicYear(request.academicYear());

        institutionRepository.save(institution);
        log.info("Branding updated for institution {}", institution.getCode());
        return publicConfig();
    }

    @Override
    @Transactional
    @CacheEvict(value = InstitutionConstants.CACHE_INSTITUTION_CONFIG, allEntries = true)
    public InstitutionConfigDto updateSettings(UpdateSettingsRequest request) {
        Institution institution = current();
        InstitutionSettings settings = institution.getSettings();
        if (settings == null) {
            throw new ResourceNotFoundException("Institution settings", "institutionId", institution.getId());
        }

        // A pattern that does not compile would reject every future registration, so it is
        // rejected here rather than discovered at the next sign-up.
        assertCompiles(request.identifierRegex());

        settings.setIdentifierLabel(request.identifierLabel().trim());
        settings.setIdentifierRegex(request.identifierRegex().trim());
        settings.setIdentifierHint(request.identifierHint());
        if (request.identifierRequired() != null) {
            settings.setIdentifierRequired(request.identifierRequired());
        }

        applyIfPresent(request.staffRoleLabel(), settings::setStaffRoleLabel);
        applyIfPresent(request.studentRoleLabel(), settings::setStudentRoleLabel);
        applyIfPresent(request.alumniRoleLabel(), settings::setAlumniRoleLabel);
        applyIfPresent(request.departmentLabel(), settings::setDepartmentLabel);
        applyIfPresent(request.programLabel(), settings::setProgramLabel);
        applyIfPresent(request.batchLabel(), settings::setBatchLabel);

        if (request.referralsEnabled() != null) settings.setReferralsEnabled(request.referralsEnabled());
        if (request.premiumEnabled() != null) settings.setPremiumEnabled(request.premiumEnabled());
        if (request.aiAnalysisEnabled() != null) settings.setAiAnalysisEnabled(request.aiAnalysisEnabled());
        if (request.alumniSelfRegistration() != null) settings.setAlumniSelfRegistration(request.alumniSelfRegistration());
        if (request.alumniRequiresApproval() != null) settings.setAlumniRequiresApproval(request.alumniRequiresApproval());

        institutionRepository.save(institution);
        log.info("Settings updated for institution {} (identifier now '{}')",
                institution.getCode(), settings.getIdentifierLabel());
        return publicConfig();
    }

    private void applyIfPresent(String value, Consumer<String> setter) {
        if (StringUtils.hasText(value)) {
            setter.accept(value.trim());
        }
    }

    private void assertCompiles(String regex) {
        try {
            Pattern.compile(regex);
        } catch (PatternSyntaxException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "That identifier format is not a valid pattern: " + ex.getDescription());
        }
    }

    // ---------------- academic structure ----------------

    @Override
    @Transactional(readOnly = true)
    public AcademicStructureResponse academicStructure() {
        Long institutionId = currentInstitutionId();

        return new AcademicStructureResponse(
                departmentRepository
                        .findByInstitutionIdAndActiveTrueOrderByDisplayOrderAscNameAsc(institutionId)
                        .stream().map(this::toResponse).toList(),
                programRepository
                        .findByInstitutionIdAndActiveTrueOrderByDisplayOrderAscNameAsc(institutionId)
                        .stream().map(this::toResponse).toList(),
                branchRepository.findByInstitutionIdAndActiveTrue(institutionId)
                        .stream().map(this::toResponse).toList(),
                batchRepository
                        .findByInstitutionIdAndActiveTrueOrderByStartYearDescLabelAsc(institutionId)
                        .stream().map(batch -> toResponse(batch, null)).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicStructureResponse fullAcademicStructure() {
        Long institutionId = currentInstitutionId();

        List<Batch> batches = batchRepository
                .findByInstitutionIdOrderByActiveDescStartYearDescLabelAsc(institutionId);

        return new AcademicStructureResponse(
                departmentRepository.findByInstitutionIdOrderByDisplayOrderAscNameAsc(institutionId)
                        .stream().map(this::toResponse).toList(),
                programRepository.findByInstitutionIdOrderByDisplayOrderAscNameAsc(institutionId)
                        .stream().map(this::toResponse).toList(),
                branchRepository.findByInstitutionIdOrderByDisplayOrderAscNameAsc(institutionId)
                        .stream().map(this::toResponse).toList(),
                // One count per batch. The alternative is a group-by, which is the right call
                // at a few hundred batches; at institution scale this list is tens of rows.
                batches.stream()
                        .map(batch -> toResponse(batch, userRepository.countByBatchRefId(batch.getId())))
                        .toList());
    }

    // ---------------- departments ----------------

    @Override
    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        Institution institution = current();
        String code = request.code().trim();
        if (departmentRepository.existsByInstitutionIdAndCodeIgnoreCase(institution.getId(), code)) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "A department already uses the code " + code);
        }
        Department saved = departmentRepository.save(Department.builder()
                .institution(institution)
                .code(code)
                .name(request.name().trim())
                .description(request.description())
                .displayOrder(order(request.displayOrder()))
                .active(true)
                .build());
        log.info("Department {} created", saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(Long departmentId, UpdateDepartmentRequest request) {
        Department department = department(departmentId);
        department.setName(request.name().trim());
        department.setDescription(request.description());
        if (request.displayOrder() != null) {
            department.setDisplayOrder(request.displayOrder());
        }
        return toResponse(departmentRepository.save(department));
    }

    @Override
    @Transactional
    public DepartmentResponse setDepartmentActive(Long departmentId, boolean active) {
        Department department = department(departmentId);

        // Closing a department that still has open programs would leave those programs
        // reachable through a parent nobody can see. Close them first, deliberately.
        if (!active && !programRepository.findByDepartmentIdAndActiveTrue(departmentId).isEmpty()) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "Close the programs under this department first.");
        }

        department.setActive(active);
        log.info("Department {} {}", department.getCode(), active ? "reopened" : "closed");
        return toResponse(departmentRepository.save(department));
    }

    // ---------------- programs ----------------

    @Override
    @Transactional
    public ProgramResponse createProgram(ProgramRequest request) {
        Institution institution = current();
        String code = request.code().trim();
        if (programRepository.existsByInstitutionIdAndCodeIgnoreCase(institution.getId(), code)) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "A program already uses the code " + code);
        }

        Program saved = programRepository.save(Program.builder()
                .institution(institution)
                .department(department(request.departmentId()))
                .code(code)
                .name(request.name().trim())
                .level(request.level())
                .durationMonths(request.durationMonths())
                .totalSemesters(request.totalSemesters())
                .displayOrder(order(request.displayOrder()))
                .active(true)
                .build());
        log.info("Program {} created", saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProgramResponse updateProgram(Long programId, UpdateProgramRequest request) {
        Program program = program(programId);
        program.setName(request.name().trim());
        program.setLevel(request.level());
        program.setDurationMonths(request.durationMonths());
        program.setTotalSemesters(request.totalSemesters());
        if (request.departmentId() != null) {
            program.setDepartment(department(request.departmentId()));
        }
        if (request.displayOrder() != null) {
            program.setDisplayOrder(request.displayOrder());
        }
        return toResponse(programRepository.save(program));
    }

    @Override
    @Transactional
    public ProgramResponse setProgramActive(Long programId, boolean active) {
        Program program = program(programId);
        if (!active && !branchRepository.findByProgramIdAndActiveTrueOrderByDisplayOrderAscNameAsc(programId).isEmpty()) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "Close the branches under this program first.");
        }
        program.setActive(active);
        log.info("Program {} {}", program.getCode(), active ? "reopened" : "closed");
        return toResponse(programRepository.save(program));
    }

    // ---------------- branches ----------------

    @Override
    @Transactional
    public BranchResponse createBranch(BranchRequest request) {
        Institution institution = current();
        String code = request.code().trim();
        if (branchRepository.existsByInstitutionIdAndCodeIgnoreCase(institution.getId(), code)) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "A branch already uses the code " + code);
        }

        Branch saved = branchRepository.save(Branch.builder()
                .institution(institution)
                .program(program(request.programId()))
                .code(code)
                .name(request.name().trim())
                .displayOrder(order(request.displayOrder()))
                .active(true)
                .build());
        log.info("Branch {} created", saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public BranchResponse updateBranch(Long branchId, UpdateBranchRequest request) {
        Branch branch = branch(branchId);
        branch.setName(request.name().trim());
        if (request.programId() != null) {
            branch.setProgram(program(request.programId()));
        }
        if (request.displayOrder() != null) {
            branch.setDisplayOrder(request.displayOrder());
        }
        return toResponse(branchRepository.save(branch));
    }

    @Override
    @Transactional
    public BranchResponse setBranchActive(Long branchId, boolean active) {
        Branch branch = branch(branchId);
        branch.setActive(active);
        log.info("Branch {} {}", branch.getCode(), active ? "reopened" : "closed");
        return toResponse(branchRepository.save(branch));
    }

    // ---------------- batches ----------------

    @Override
    @Transactional
    public BatchResponse createBatch(BatchRequest request) {
        Institution institution = current();
        String code = request.code().trim();
        if (batchRepository.existsByInstitutionIdAndCodeIgnoreCase(institution.getId(), code)) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "A batch already uses the code " + code);
        }
        assertYearsMakeSense(request.startYear(), request.endYear());

        // Previously this used findById(...).orElse(null), so a bad program id produced a
        // silently unlinked batch. Every other create in this class throws; now so does this.
        Batch saved = batchRepository.save(Batch.builder()
                .institution(institution)
                .program(request.programId() == null ? null : program(request.programId()))
                .branch(request.branchId() == null ? null : branch(request.branchId()))
                .code(code)
                .label(request.label().trim())
                .startYear(request.startYear())
                .endYear(request.endYear())
                .active(true)
                .build());

        log.info("Batch {} ({}) created", saved.getCode(), saved.getLabel());
        return toResponse(saved, 0L);
    }

    @Override
    @Transactional
    public BatchResponse updateBatch(Long batchId, UpdateBatchRequest request) {
        Batch batch = batch(batchId);
        assertYearsMakeSense(request.startYear(), request.endYear());

        batch.setLabel(request.label().trim());
        batch.setStartYear(request.startYear());
        batch.setEndYear(request.endYear());
        batch.setProgram(request.programId() == null ? null : program(request.programId()));
        batch.setBranch(request.branchId() == null ? null : branch(request.branchId()));

        Batch saved = batchRepository.save(batch);
        return toResponse(saved, userRepository.countByBatchRefId(saved.getId()));
    }

    @Override
    @Transactional
    public BatchResponse setBatchActive(Long batchId, boolean active) {
        Batch batch = batch(batchId);
        // Closed, never deleted: student records reference it and history must survive.
        batch.setActive(active);
        Batch saved = batchRepository.save(batch);
        log.info("Batch {} {}", saved.getCode(), active ? "reopened" : "closed");
        return toResponse(saved, userRepository.countByBatchRefId(saved.getId()));
    }

    @Override
    @Deprecated(since = "1.1.0", forRemoval = true)
    @Transactional
    public void deactivateBatch(Long batchId) {
        setBatchActive(batchId, false);
    }

    private void assertYearsMakeSense(Integer startYear, Integer endYear) {
        if (startYear != null && endYear != null && endYear < startYear) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "The end year cannot be before the start year.");
        }
    }

    private int order(Integer displayOrder) {
        return displayOrder == null ? 0 : displayOrder;
    }

    // ---------------- lookups ----------------

    private Department department(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));
    }

    private Program program(Long id) {
        return programRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", id));
    }

    private Branch branch(Long id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", id));
    }

    private Batch batch(Long id) {
        return batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch", "id", id));
    }

    // ---------------- mapping ----------------

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getCode(), department.getName(),
                department.getDescription(), department.getDisplayOrder(), department.isActive());
    }

    private ProgramResponse toResponse(Program program) {
        Department department = program.getDepartment();
        return new ProgramResponse(program.getId(), program.getCode(), program.getName(),
                department == null ? null : department.getId(),
                department == null ? null : department.getName(),
                program.getLevel(), program.getDurationMonths(), program.getTotalSemesters(),
                program.getDisplayOrder(), program.isActive());
    }

    private BranchResponse toResponse(Branch branch) {
        Program program = branch.getProgram();
        return new BranchResponse(branch.getId(), branch.getCode(), branch.getName(),
                program == null ? null : program.getId(),
                program == null ? null : program.getName(),
                branch.getDisplayOrder(), branch.isActive());
    }

    private BatchResponse toResponse(Batch batch, Long enrolledCount) {
        Program program = batch.getProgram();
        Branch branch = batch.getBranch();
        return new BatchResponse(batch.getId(), batch.getCode(), batch.getLabel(),
                program == null ? null : program.getId(),
                program == null ? null : program.getName(),
                branch == null ? null : branch.getId(),
                branch == null ? null : branch.getName(),
                batch.getStartYear(), batch.getEndYear(), batch.isActive(), enrolledCount);
    }
}
