package com.legacyloop.payment.repository;

import com.legacyloop.common.enums.SubscriptionStatus;
import com.legacyloop.payment.entity.Subscription;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    @EntityGraph(attributePaths = "plan")
    Optional<Subscription> findFirstByUserIdAndStatusOrderByEndsAtDesc(Long userId,
                                                                      SubscriptionStatus status);

    @EntityGraph(attributePaths = "plan")
    List<Subscription> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("""
            select s from Subscription s
            where s.status = :active and s.endsAt < :now
            """)
    List<Subscription> findExpired(@Param("active") SubscriptionStatus active,
                                   @Param("now") Instant now);
}
