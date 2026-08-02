-- Phase 1 of the institution-agnostic refactor.
--
-- Additive only: no column is dropped and no existing row is invalidated, so a running
-- deployment upgrades without downtime or data loss.

CREATE TABLE institutions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(60)  NOT NULL,
    name          VARCHAR(200) NOT NULL,
    short_name    VARCHAR(60),
    logo_url      VARCHAR(500),
    favicon_url   VARCHAR(500),
    address       VARCHAR(500),
    contact_email VARCHAR(150),
    contact_phone VARCHAR(30),
    website       VARCHAR(300),
    theme_color   VARCHAR(9),
    academic_year VARCHAR(20),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    version       BIGINT,
    created_at    TIMESTAMP    NOT NULL,
    updated_at    TIMESTAMP    NULL,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    CONSTRAINT uk_institution_code UNIQUE (code)
) ENGINE = InnoDB;

CREATE TABLE institution_settings (
    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id           BIGINT       NOT NULL,

    -- what this institution calls its student identifier, and the format it accepts
    identifier_label         VARCHAR(60)  NOT NULL,
    identifier_regex         VARCHAR(300) NOT NULL,
    identifier_hint          VARCHAR(150),
    identifier_required      BOOLEAN      NOT NULL DEFAULT TRUE,

    -- vocabulary: display labels only, never authorities
    staff_role_label         VARCHAR(60)  NOT NULL,
    student_role_label       VARCHAR(60)  NOT NULL,
    alumni_role_label        VARCHAR(60)  NOT NULL,
    department_label         VARCHAR(60)  NOT NULL,
    program_label            VARCHAR(60)  NOT NULL,
    batch_label              VARCHAR(60)  NOT NULL,

    referrals_enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    premium_enabled          BOOLEAN      NOT NULL DEFAULT TRUE,
    ai_analysis_enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
    alumni_self_registration BOOLEAN      NOT NULL DEFAULT TRUE,
    alumni_requires_approval BOOLEAN      NOT NULL DEFAULT TRUE,

    created_at               TIMESTAMP    NOT NULL,
    updated_at               TIMESTAMP    NULL,
    created_by               VARCHAR(100),
    updated_by               VARCHAR(100),
    CONSTRAINT uk_settings_institution UNIQUE (institution_id),
    CONSTRAINT fk_settings_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
) ENGINE = InnoDB;

-- ---------------- academic hierarchy ----------------
-- Replaces free-text "education" and "batch_id" strings with queryable structure.

CREATE TABLE departments (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT       NOT NULL,
    code           VARCHAR(40)  NOT NULL,
    name           VARCHAR(150) NOT NULL,
    description    VARCHAR(500),
    display_order  INT          NOT NULL DEFAULT 0,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NULL,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100),
    CONSTRAINT uk_department_code UNIQUE (institution_id, code),
    CONSTRAINT fk_department_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
) ENGINE = InnoDB;

CREATE TABLE programs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id  BIGINT       NOT NULL,
    department_id   BIGINT       NOT NULL,
    code            VARCHAR(40)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    level           VARCHAR(40),
    -- months, so a 6-month bootcamp and a 4-year degree share one column
    duration_months INT,
    total_semesters INT,
    display_order   INT          NOT NULL DEFAULT 0,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP    NULL,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT uk_program_code UNIQUE (institution_id, code),
    CONSTRAINT fk_program_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_program_department  FOREIGN KEY (department_id)  REFERENCES departments (id)
) ENGINE = InnoDB;

CREATE TABLE branches (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT       NOT NULL,
    program_id     BIGINT       NOT NULL,
    code           VARCHAR(40)  NOT NULL,
    name           VARCHAR(150) NOT NULL,
    display_order  INT          NOT NULL DEFAULT 0,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NULL,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100),
    CONSTRAINT uk_branch_code UNIQUE (institution_id, code),
    CONSTRAINT fk_branch_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_branch_program     FOREIGN KEY (program_id)     REFERENCES programs (id)
) ENGINE = InnoDB;

CREATE TABLE batches (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT       NOT NULL,
    program_id     BIGINT,
    branch_id      BIGINT,
    code           VARCHAR(60)  NOT NULL,
    -- any format: "2025-A", "Spring 2026", "Batch Alpha", "2026-CS"
    label          VARCHAR(100) NOT NULL,
    start_year     INT,
    end_year       INT,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NULL,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100),
    CONSTRAINT uk_batch_code UNIQUE (institution_id, code),
    CONSTRAINT fk_batch_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_batch_program     FOREIGN KEY (program_id)     REFERENCES programs (id),
    CONSTRAINT fk_batch_branch      FOREIGN KEY (branch_id)      REFERENCES branches (id)
) ENGINE = InnoDB;

-- ---------------- role rename, without breaking existing rows ----------------
-- UPDATE rather than DELETE+INSERT: user_roles rows keep pointing at the same role ids, so
-- every existing account keeps its authority.

UPDATE roles
   SET name        = 'ROLE_INSTITUTION_STAFF',
       description = 'Institution staff: verifies accounts, runs drives, sees analytics. '
                     'Display name is configurable per institution.'
 WHERE name = 'ROLE_PLACEMENT_HEAD';

UPDATE roles
   SET name        = 'ROLE_PLATFORM_ADMIN',
       description = 'Platform operator: full control across institutions.'
 WHERE name = 'ROLE_ADMIN';

-- ---------------- student identifier ----------------
-- The column is added and backfilled; `prn` is left in place for this release so anything
-- still reading it keeps working. It is dropped in a later migration.

ALTER TABLE users ADD COLUMN student_identifier VARCHAR(64) NULL AFTER contact_number;
UPDATE users SET student_identifier = prn WHERE prn IS NOT NULL;
CREATE INDEX idx_users_student_identifier ON users (student_identifier);

ALTER TABLE users ADD COLUMN institution_id BIGINT NULL;
ALTER TABLE users ADD COLUMN batch_ref_id   BIGINT NULL;
ALTER TABLE users ADD CONSTRAINT fk_user_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE users ADD CONSTRAINT fk_user_batch       FOREIGN KEY (batch_ref_id)   REFERENCES batches (id);
CREATE INDEX idx_users_institution ON users (institution_id);
