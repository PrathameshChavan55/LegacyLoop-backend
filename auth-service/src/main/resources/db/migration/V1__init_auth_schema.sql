-- LegacyLoop auth-service schema.
-- Hibernate runs with ddl-auto=validate: this file is the single source of truth.

CREATE TABLE roles (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(40)  NOT NULL UNIQUE,
    description VARCHAR(200)
) ENGINE = InnoDB;

CREATE TABLE permissions (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60)  NOT NULL UNIQUE,
    description VARCHAR(200)
) ENGINE = InnoDB;

CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role       FOREIGN KEY (role_id)       REFERENCES roles (id)       ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE users (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    email                 VARCHAR(150) NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    full_name             VARCHAR(120) NOT NULL,
    contact_number        VARCHAR(20),
    status                VARCHAR(30)  NOT NULL,
    email_verified        BOOLEAN      NOT NULL DEFAULT FALSE,
    is_premium            BOOLEAN      NOT NULL DEFAULT FALSE,
    premium_until         TIMESTAMP    NULL,
    prn                   VARCHAR(12),
    batch_id              VARCHAR(40),
    graduation_year       INT,
    company_name          VARCHAR(120),
    designation           VARCHAR(120),
    avatar_url            VARCHAR(500),
    headline              VARCHAR(200),
    last_login_at         TIMESTAMP    NULL,
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          TIMESTAMP    NULL,
    version               BIGINT,
    created_at            TIMESTAMP    NOT NULL,
    updated_at            TIMESTAMP    NULL,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE INDEX idx_users_prn    ON users (prn);
CREATE INDEX idx_users_status ON users (status);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE refresh_tokens (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    family_id   VARCHAR(36) NOT NULL,
    expires_at  TIMESTAMP   NOT NULL,
    consumed_at TIMESTAMP   NULL,
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    user_agent  VARCHAR(300),
    ip_address  VARCHAR(60),
    created_at  TIMESTAMP   NOT NULL,
    CONSTRAINT uk_refresh_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE INDEX idx_refresh_user   ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_family ON refresh_tokens (family_id);

CREATE TABLE otp (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    email       VARCHAR(150) NOT NULL,
    code_hash   VARCHAR(64)  NOT NULL,
    purpose     VARCHAR(30)  NOT NULL,
    expires_at  TIMESTAMP    NOT NULL,
    consumed_at TIMESTAMP    NULL,
    attempts    INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL
) ENGINE = InnoDB;

CREATE INDEX idx_otp_email_purpose ON otp (email, purpose);
CREATE INDEX idx_otp_expires       ON otp (expires_at);

CREATE TABLE login_history (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT,
    email          VARCHAR(150) NOT NULL,
    successful     BOOLEAN      NOT NULL,
    failure_reason VARCHAR(100),
    ip_address     VARCHAR(60),
    user_agent     VARCHAR(300),
    logged_in_at   TIMESTAMP    NOT NULL
) ENGINE = InnoDB;

CREATE INDEX idx_login_user ON login_history (user_id);
CREATE INDEX idx_login_time ON login_history (logged_in_at);

CREATE TABLE audit_logs (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id  BIGINT,
    action         VARCHAR(80) NOT NULL,
    target_type    VARCHAR(60),
    target_id      VARCHAR(60),
    details        TEXT,
    correlation_id VARCHAR(60),
    ip_address     VARCHAR(60),
    occurred_at    TIMESTAMP   NOT NULL
) ENGINE = InnoDB;

CREATE INDEX idx_audit_actor  ON audit_logs (actor_user_id);
CREATE INDEX idx_audit_action ON audit_logs (action);
CREATE INDEX idx_audit_time   ON audit_logs (occurred_at);

-- Idempotency ledger: a redelivered RabbitMQ message must be a no-op.
CREATE TABLE processed_events (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id     VARCHAR(60) NOT NULL,
    event_type   VARCHAR(80) NOT NULL,
    processed_at TIMESTAMP   NOT NULL,
    CONSTRAINT uk_processed_event UNIQUE (event_id)
) ENGINE = InnoDB;
