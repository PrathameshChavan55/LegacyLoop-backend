package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.Branch;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByProgramIdAndActiveTrueOrderByDisplayOrderAscNameAsc(Long programId);

    @EntityGraph(attributePaths = "program")
    List<Branch> findByInstitutionIdAndActiveTrue(Long institutionId);

    /** Closed rows included, for the master-data screen. */
    @EntityGraph(attributePaths = "program")
    List<Branch> findByInstitutionIdOrderByDisplayOrderAscNameAsc(Long institutionId);

    boolean existsByInstitutionIdAndCodeIgnoreCase(Long institutionId, String code);
}
