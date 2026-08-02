package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * A cohort. The label is whatever the institution writes — "2025-A", "Spring 2026",
 * "Batch Alpha", "2026-CS" — because format is presentation. The structure the platform
 * queries on is the program link plus the start and end years.
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "batches",
        uniqueConstraints = @UniqueConstraint(name = "uk_batch_code",
                columnNames = {"institution_id", "code"}))
public class Batch extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id")
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    /** Stable key stored on the student record. */
    @Column(nullable = false, length = 60)
    private String code;

    /** What people actually see. Any format. */
    @Column(nullable = false, length = 100)
    private String label;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

    /** Closed batches stay for history but drop out of registration dropdowns. */
    @Column(nullable = false)
    private boolean active;
}
