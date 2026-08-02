package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Top of the academic hierarchy: Department → Program → Branch → Batch.
 *
 * <p>Replaces the free-text education strings. A bootcamp creates one department and three
 * programs; a university creates forty. Neither needs a code change, and both can now be
 * queried — "every student in Computer Science, 2026 intake" was impossible when this was a
 * VARCHAR.</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "departments",
        uniqueConstraints = @UniqueConstraint(name = "uk_department_code",
                columnNames = {"institution_id", "code"}))
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean active;
}
