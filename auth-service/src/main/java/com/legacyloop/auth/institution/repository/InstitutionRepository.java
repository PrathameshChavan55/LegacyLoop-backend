package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.Institution;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InstitutionRepository extends JpaRepository<Institution, Long> {

    @EntityGraph(attributePaths = "settings")
    Optional<Institution> findByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = "settings")
    Optional<Institution> findWithSettingsById(Long id);

    /** Single-tenant deployments have exactly one active institution. */
    @EntityGraph(attributePaths = "settings")
    List<Institution> findByActiveTrue();

    boolean existsByCodeIgnoreCase(String code);
}
