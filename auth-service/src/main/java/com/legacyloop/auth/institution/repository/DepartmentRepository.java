package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    List<Department> findByInstitutionIdAndActiveTrueOrderByDisplayOrderAscNameAsc(Long institutionId);

    /** Closed rows included - the master-data screen has to be able to reopen one. */
    List<Department> findByInstitutionIdOrderByDisplayOrderAscNameAsc(Long institutionId);

    boolean existsByInstitutionIdAndCodeIgnoreCase(Long institutionId, String code);
}
