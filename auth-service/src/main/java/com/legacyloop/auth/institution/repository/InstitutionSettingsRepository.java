package com.legacyloop.auth.institution.repository;

import com.legacyloop.auth.institution.entity.InstitutionSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InstitutionSettingsRepository extends JpaRepository<InstitutionSettings, Long> {
    Optional<InstitutionSettings> findByInstitutionId(Long institutionId);
}
