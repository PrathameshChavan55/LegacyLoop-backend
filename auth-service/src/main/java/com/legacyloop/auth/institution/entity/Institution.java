package com.legacyloop.auth.institution.entity;

import com.legacyloop.auth.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * The tenant. One row in a single-institution deployment; many rows once multi-tenancy is
 * switched on. Everything that used to be a hardcoded string about "the institute" lives
 * here or in {@link InstitutionSettings}.
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "institutions", indexes = @Index(name = "idx_institution_code", columnList = "code", unique = true))
public class Institution extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Stable machine key, e.g. "riverside-tech". Never shown to end users. */
    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    /** Used where the full name will not fit, e.g. a navigation bar. */
    @Column(name = "short_name", length = 60)
    private String shortName;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "favicon_url", length = 500)
    private String faviconUrl;

    @Column(length = 500)
    private String address;

    @Column(name = "contact_email", length = 150)
    private String contactEmail;

    @Column(name = "contact_phone", length = 30)
    private String contactPhone;

    @Column(length = 300)
    private String website;

    /** Hex colour driving the client's accent. Validated as #RRGGBB on the way in. */
    @Column(name = "theme_color", length = 9)
    private String themeColor;

    /** Free-form because academic years are written differently everywhere: "2025-26", "AY2026". */
    @Column(name = "academic_year", length = 20)
    private String academicYear;

    @Column(nullable = false)
    private boolean active;

    @OneToOne(mappedBy = "institution", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private InstitutionSettings settings;

    @Version
    private Long version;
}
