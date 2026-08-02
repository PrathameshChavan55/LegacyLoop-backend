package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.Batch;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Long> {

    @EntityGraph(attributePaths = {"program", "branch"})
    List<Batch> findByInstitutionIdAndActiveTrueOrderByStartYearDescLabelAsc(Long institutionId);

    /**
     * Everything, open batches first. Two reasons this exists: a closed batch is invisible
     * to the open-only query, so it could never be reopened; and the admin screen needs to
     * show what it is about to close.
     */
    @EntityGraph(attributePaths = {"program", "branch"})
    List<Batch> findByInstitutionIdOrderByActiveDescStartYearDescLabelAsc(Long institutionId);

    /** Registration resolves the code the student picked to the row it names. */
    Optional<Batch> findByInstitutionIdAndCodeIgnoreCase(Long institutionId, String code);

    boolean existsByInstitutionIdAndCodeIgnoreCase(Long institutionId, String code);
}
