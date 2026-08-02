package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/** A qualification offered by a department: BTech, MCA, MBA, a 6-month bootcamp track. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "programs",
        uniqueConstraints = @UniqueConstraint(name = "uk_program_code",
                columnNames = {"institution_id", "code"}))
public class Program extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    /** UNDERGRADUATE, POSTGRADUATE, DIPLOMA, CERTIFICATE, DOCTORATE — free text on purpose. */
    @Column(length = 40)
    private String level;

    /** In months, so a 6-month bootcamp and a 4-year degree use the same field. */
    @Column(name = "duration_months")
    private Integer durationMonths;

    /** Null where the institution does not run semesters. */
    @Column(name = "total_semesters")
    private Integer totalSemesters;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean active;
}
