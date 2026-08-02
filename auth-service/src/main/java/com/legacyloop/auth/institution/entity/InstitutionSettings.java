package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * The behavioural configuration: what this institution calls things, and what it accepts as
 * a student identifier.
 *
 * <p>Typed columns rather than a key-value bag, because the backend enforces these — a regex
 * the validator must compile is not the same kind of setting as a cosmetic preference.</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "institution_settings")
public class InstitutionSettings extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false, unique = true)
    private Institution institution;

    // ---------- student identifier ----------

    /** What this institution calls it: "Roll Number", "Enrollment Number", "PRN". */
    @Column(name = "identifier_label", nullable = false, length = 60)
    private String identifierLabel;

    /** The format it must match. Applied identically by the API and the client. */
    @Column(name = "identifier_regex", nullable = false, length = 300)
    private String identifierRegex;

    /** Shown when validation fails: "8 digits", "2 letters then 6 digits". */
    @Column(name = "identifier_hint", length = 150)
    private String identifierHint;

    /** Not every institution issues one — a bootcamp may not. */
    @Column(name = "identifier_required", nullable = false)
    private boolean identifierRequired;

    // ---------- vocabulary ----------

    /** "Placement Head", "Career Officer", "Training Coordinator", "Student Success Lead". */
    @Column(name = "staff_role_label", nullable = false, length = 60)
    private String staffRoleLabel;

    @Column(name = "student_role_label", nullable = false, length = 60)
    private String studentRoleLabel;

    @Column(name = "alumni_role_label", nullable = false, length = 60)
    private String alumniRoleLabel;

    /** "Department", "School", "Faculty", "Track". */
    @Column(name = "department_label", nullable = false, length = 60)
    private String departmentLabel;

    /** "Program", "Course", "Degree". */
    @Column(name = "program_label", nullable = false, length = 60)
    private String programLabel;

    /** "Batch", "Cohort", "Intake", "Class of". */
    @Column(name = "batch_label", nullable = false, length = 60)
    private String batchLabel;

    // ---------- feature switches ----------

    @Column(name = "referrals_enabled", nullable = false)
    private boolean referralsEnabled;

    @Column(name = "premium_enabled", nullable = false)
    private boolean premiumEnabled;

    @Column(name = "ai_analysis_enabled", nullable = false)
    private boolean aiAnalysisEnabled;

    @Column(name = "alumni_self_registration", nullable = false)
    private boolean alumniSelfRegistration;

    /** Some institutions verify alumni manually; others trust the email domain. */
    @Column(name = "alumni_requires_approval", nullable = false)
    private boolean alumniRequiresApproval;
}
