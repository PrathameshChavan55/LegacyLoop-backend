package com.legacyloop.auth.repository;

import com.legacyloop.auth.entity.User;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findWithRolesById(Long id);

    boolean existsByEmailIgnoreCase(String email);

    /**
     * Case-insensitive on purpose. The previous {@code existsByPrn} was exact-match, so
     * 21CS001 and 21cs001 were two different students as far as the uniqueness check was
     * concerned - and one identifier could be registered twice.
     */
    boolean existsByStudentIdentifierIgnoreCase(String studentIdentifier);

    /**
     * Bulk hydrate for the /internal/v1/users/bulk endpoint. One query for a whole page of
     * applicants instead of one call per row - this is the N+1 fix at the service boundary.
     */
    @EntityGraph(attributePaths = {"roles"})
    List<User> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = {"roles"})
    Page<User> findByStatus(UserStatus status, Pageable pageable);

    @Query("""
            select u from User u join u.roles r
            where r.name = :role and u.status = :status
            """)
    @EntityGraph(attributePaths = {"roles"})
    Page<User> findByRoleAndStatus(@Param("role") Role role,
                                   @Param("status") UserStatus status,
                                   Pageable pageable);

    @Query("""
            select u from User u
            where u.premium = true and u.premiumUntil is not null and u.premiumUntil < :now
            """)
    List<User> findExpiredPremiumUsers(@Param("now") java.time.Instant now);

    /** Used by the master-data screen to say how many students a batch still holds. */
    long countByBatchRefId(Long batchRefId);

    long countByStatus(UserStatus status);

    /**
     * The people directory. Administrators are excluded outright - an admin account is
     * infrastructure, not somebody you network with, which is the same rule the .NET
     * ConnectionRepository applied when listing connections.
     *
     * <p>Both filters are optional: a null q or role means "no filter on that", which keeps
     * this to one query instead of four overloads.</p>
     */
    @Query("""
            select distinct u from User u join u.roles r
            where u.status = :status
              and u.id <> :excludeUserId
              and r.name <> com.legacyloop.common.enums.Role.ROLE_PLATFORM_ADMIN
              and (:role is null or r.name = :role)
              and (:q is null
                   or lower(u.fullName) like concat('%', :q, '%')
                   or lower(coalesce(u.companyName, '')) like concat('%', :q, '%')
                   or lower(coalesce(u.headline, '')) like concat('%', :q, '%'))
            """)
    @EntityGraph(attributePaths = {"roles"})
    Page<User> searchDirectory(@Param("q") String q,
                               @Param("role") Role role,
                               @Param("excludeUserId") Long excludeUserId,
                               @Param("status") UserStatus status,
                               Pageable pageable);
}
