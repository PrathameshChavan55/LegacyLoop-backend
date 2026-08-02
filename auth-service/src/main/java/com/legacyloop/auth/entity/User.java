package com.legacyloop.auth.entity;

import com.legacyloop.common.enums.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email", unique = true),
        @Index(name = "idx_users_student_identifier_ci", columnList = "student_identifier"),
        @Index(name = "idx_users_status", columnList = "status")
})
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "contact_number", length = 20)
    private String contactNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UserStatus status;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    // ---- premium: owned here because it is minted into the JWT ----
    @Column(name = "is_premium", nullable = false)
    private boolean premium;

    @Column(name = "premium_until")
    private Instant premiumUntil;

    // ---- student fields ----

    /**
     * Whatever this institution calls its student identifier - PRN, roll number, enrolment
     * number, admission number. 64 characters because the configurable rule allows up to 32
     * and an institution may widen it; the old {@code prn VARCHAR(12)} column could not hold
     * a value the validator had already accepted, which failed the insert with a 500.
     */
    @Column(name = "student_identifier", length = 64)
    private String studentIdentifier;

    /** Which institution this account belongs to. Written at registration. */
    @Column(name = "institution_id")
    private Long institutionId;

    /**
     * The batch <em>code</em>, denormalised so a listing does not need a join. It is the
     * stable key, not the display label - the label is editable.
     */
    @Column(name = "batch_id", length = 60)
    private String batchId;

    /**
     * The batch row this code resolved to. Kept alongside the code rather than replacing it:
     * reports join on this, and the code survives if a batch row is ever re-keyed.
     */
    @Column(name = "batch_ref_id")
    private Long batchRefId;

    // ---- alumni fields ----
    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "company_name", length = 120)
    private String companyName;

    @Column(length = 120)
    private String designation;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(length = 200)
    private String headline;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Version
    private Long version;

    /**
     * EAGER on purpose and only here: roles are needed on every single token mint, and the
     * set is at most four rows. Everything else in this codebase is LAZY.
     */
    @Builder.Default
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<RoleEntity> roles = new HashSet<>();

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }

    public boolean isPremiumActive() {
        return premium && (premiumUntil == null || premiumUntil.isAfter(Instant.now()));
    }

    public void addRole(RoleEntity role) {
        this.roles.add(role);
    }

    /**
     * Reads the same value as {@link #getStudentIdentifier()}.
     *
     * <p>Kept so {@code AuthEventPublisher} and the generated MapStruct mapper - both of
     * which still speak "prn" - continue to compile and to populate the legacy field in
     * outbound events. Remove it once every consumer has moved to the new name.</p>
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    public String getPrn() {
        return studentIdentifier;
    }
}
