-- LegacyLoop core-service schema. Owned by Flyway; ddl-auto is validate.
-- User ids are plain BIGINTs with NO foreign key: users live in another service's database.

CREATE TABLE companies (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    industry    VARCHAR(100),
    website     VARCHAR(300),
    logo_url    VARCHAR(500),
    description TEXT,
    location    VARCHAR(120),
    verified    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NULL,
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    CONSTRAINT uk_company_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE INDEX idx_company_name ON companies (name);

CREATE TABLE students (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL,
    full_name         VARCHAR(120) NOT NULL,
    prn               VARCHAR(12),
    batch_id          VARCHAR(40),
    skills            VARCHAR(1000),
    github_url        VARCHAR(300),
    linkedin_url      VARCHAR(300),
    education         TEXT,
    projects          TEXT,
    primary_resume_id BIGINT,
    profile_complete  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL,
    updated_at        TIMESTAMP    NULL,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    CONSTRAINT uk_student_user UNIQUE (user_id)
) ENGINE = InnoDB;

CREATE TABLE alumni (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id              BIGINT       NOT NULL,
    full_name            VARCHAR(120) NOT NULL,
    graduation_year      INT,
    company_name         VARCHAR(120),
    designation          VARCHAR(120),
    expertise            VARCHAR(1000),
    mentorship_available BOOLEAN      NOT NULL DEFAULT FALSE,
    linkedin_url         VARCHAR(300),
    created_at           TIMESTAMP    NOT NULL,
    updated_at           TIMESTAMP    NULL,
    created_by           VARCHAR(100),
    updated_by           VARCHAR(100),
    CONSTRAINT uk_alumni_user UNIQUE (user_id)
) ENGINE = InnoDB;

CREATE TABLE resume_metadata (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    file_name      VARCHAR(260) NOT NULL,
    s3_key         VARCHAR(500) NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    extracted_text LONGTEXT,
    is_primary     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NULL,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100)
) ENGINE = InnoDB;

CREATE INDEX idx_resume_user ON resume_metadata (user_id);

CREATE TABLE jobs (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    title                VARCHAR(150) NOT NULL,
    company_id           BIGINT       NOT NULL,
    posted_by_user_id    BIGINT       NOT NULL,
    description          TEXT         NOT NULL,
    required_skills      VARCHAR(500) NOT NULL,
    location             VARCHAR(120),
    employment_type      VARCHAR(40),
    salary_min           DECIMAL(12, 2),
    salary_max           DECIMAL(12, 2),
    experience_years     INT,
    referral_slots       INT          NOT NULL DEFAULT 0,
    referral_slots_used  INT          NOT NULL DEFAULT 0,
    status               VARCHAR(20)  NOT NULL,
    application_deadline DATE,
    application_count    INT          NOT NULL DEFAULT 0,
    version              BIGINT,
    created_at           TIMESTAMP    NOT NULL,
    updated_at           TIMESTAMP    NULL,
    created_by           VARCHAR(100),
    updated_by           VARCHAR(100),
    CONSTRAINT fk_job_company FOREIGN KEY (company_id) REFERENCES companies (id)
) ENGINE = InnoDB;

CREATE INDEX idx_job_status    ON jobs (status);
CREATE INDEX idx_job_posted_by ON jobs (posted_by_user_id);
CREATE INDEX idx_job_deadline  ON jobs (application_deadline);

CREATE TABLE applications (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id            BIGINT      NOT NULL,
    student_user_id   BIGINT      NOT NULL,
    resume_id         BIGINT,
    status            VARCHAR(30) NOT NULL,
    cover_note        TEXT,
    applied_at        TIMESTAMP   NOT NULL,
    status_changed_at TIMESTAMP   NULL,
    status_changed_by BIGINT,
    version           BIGINT,
    created_at        TIMESTAMP   NOT NULL,
    updated_at        TIMESTAMP   NULL,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    -- one application per student per job, enforced by the database not just the service
    CONSTRAINT uk_application_job_student UNIQUE (job_id, student_user_id),
    CONSTRAINT fk_app_job    FOREIGN KEY (job_id)    REFERENCES jobs (id),
    CONSTRAINT fk_app_resume FOREIGN KEY (resume_id) REFERENCES resume_metadata (id)
) ENGINE = InnoDB;

CREATE INDEX idx_app_student ON applications (student_user_id);
CREATE INDEX idx_app_status  ON applications (status);

CREATE TABLE resume_analysis (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id  BIGINT,
    student_user_id BIGINT      NOT NULL,
    ats_score       INT,
    matched_skills  VARCHAR(1000),
    missing_skills  VARCHAR(1000),
    suggestions     TEXT,
    ai_provider     VARCHAR(20),
    status          VARCHAR(20) NOT NULL,
    failure_reason  VARCHAR(300),
    completed_at    TIMESTAMP   NULL,
    created_at      TIMESTAMP   NOT NULL,
    updated_at      TIMESTAMP   NULL,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT uk_analysis_application UNIQUE (application_id),
    CONSTRAINT fk_analysis_app FOREIGN KEY (application_id) REFERENCES applications (id)
) ENGINE = InnoDB;

CREATE INDEX idx_analysis_student ON resume_analysis (student_user_id);

CREATE TABLE referrals (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id  BIGINT    NOT NULL,
    alumni_user_id  BIGINT    NOT NULL,
    student_user_id BIGINT    NOT NULL,
    referral_code   VARCHAR(40),
    note            VARCHAR(500),
    granted_at      TIMESTAMP NOT NULL,
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP NULL,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT uk_referral_app UNIQUE (application_id),
    CONSTRAINT fk_referral_app FOREIGN KEY (application_id) REFERENCES applications (id)
) ENGINE = InnoDB;

CREATE INDEX idx_referral_alumni ON referrals (alumni_user_id);

CREATE TABLE processed_events (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id     VARCHAR(60) NOT NULL,
    event_type   VARCHAR(80) NOT NULL,
    processed_at TIMESTAMP   NOT NULL,
    CONSTRAINT uk_core_processed_event UNIQUE (event_id)
) ENGINE = InnoDB;
