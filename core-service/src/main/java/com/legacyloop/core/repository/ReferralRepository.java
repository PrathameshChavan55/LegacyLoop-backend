package com.legacyloop.core.repository;

import com.legacyloop.core.entity.Referral;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReferralRepository extends JpaRepository<Referral, Long> {

    boolean existsByApplicationId(Long applicationId);

    Page<Referral> findByAlumniUserIdOrderByGrantedAtDesc(Long alumniUserId, Pageable pageable);

    Page<Referral> findByStudentUserIdOrderByGrantedAtDesc(Long studentUserId, Pageable pageable);

    long count();
}
