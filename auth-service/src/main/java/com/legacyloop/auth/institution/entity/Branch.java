package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/** Specialisation within a program: Computer Science, Mechanical, Data Engineering. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "branches",
        uniqueConstraints = @UniqueConstraint(name = "uk_branch_code",
                columnNames = {"institution_id", "code"}))
public class Branch extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean active;
}
