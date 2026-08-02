package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.Program;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProgramRepository extends JpaRepository<Program, Long> {

    @EntityGraph(attributePaths = "department")
    List<Program> findByInstitutionIdAndActiveTrueOrderByDisplayOrderAscNameAsc(Long institutionId);

    /**
     * Closed rows included. The entity graph matters here: the response carries the
     * department name, and without it this is one extra query per program.
     */
    @EntityGraph(attributePaths = "department")
    List<Program> findByInstitutionIdOrderByDisplayOrderAscNameAsc(Long institutionId);

    List<Program> findByDepartmentIdAndActiveTrue(Long departmentId);

    boolean existsByInstitutionIdAndCodeIgnoreCase(Long institutionId, String code);
}
