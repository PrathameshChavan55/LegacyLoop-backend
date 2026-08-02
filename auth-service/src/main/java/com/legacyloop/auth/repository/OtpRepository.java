package com.legacyloop.auth.repository;

import com.legacyloop.auth.entity.Otp;
import com.legacyloop.auth.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface OtpRepository extends JpaRepository<Otp, Long> {

    @Query("""
            select o from Otp o
            where lower(o.email) = lower(:email) and o.purpose = :purpose and o.consumedAt is null
            order by o.createdAt desc
            limit 1
            """)
    Optional<Otp> findLatestActive(@Param("email") String email, @Param("purpose") OtpPurpose purpose);

    @Modifying
    @Query("""
            update Otp o set o.consumedAt = :now
            where lower(o.email) = lower(:email) and o.purpose = :purpose and o.consumedAt is null
            """)
    int consumeAllFor(@Param("email") String email,
                      @Param("purpose") OtpPurpose purpose,
                      @Param("now") Instant now);

    @Modifying
    @Query("delete from Otp o where o.expiresAt < :cutoff")
    int deleteExpired(@Param("cutoff") Instant cutoff);

    @Query("""
            select count(o) from Otp o
            where lower(o.email) = lower(:email) and o.createdAt > :since
            """)
    long countRecent(@Param("email") String email, @Param("since") Instant since);
}
