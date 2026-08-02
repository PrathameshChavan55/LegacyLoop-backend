CREATE TABLE plans (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(60)    NOT NULL,
    name          VARCHAR(100)   NOT NULL,
    description   VARCHAR(500),
    price         DECIMAL(10, 2) NOT NULL,
    currency      VARCHAR(3)     NOT NULL,
    duration_days INT            NOT NULL,
    active        BOOLEAN        NOT NULL DEFAULT TRUE,
    features      VARCHAR(1000),
    created_at    TIMESTAMP      NOT NULL,
    updated_at    TIMESTAMP      NULL,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    CONSTRAINT uk_plan_code UNIQUE (code)
) ENGINE = InnoDB;

CREATE TABLE payments (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id            BIGINT         NOT NULL,
    plan_id            BIGINT         NOT NULL,
    amount             DECIMAL(10, 2) NOT NULL,
    currency           VARCHAR(3)     NOT NULL,
    status             VARCHAR(20)    NOT NULL,
    gateway            VARCHAR(20)    NOT NULL,
    gateway_order_id   VARCHAR(100)   NOT NULL,
    gateway_payment_id VARCHAR(100),
    gateway_signature  VARCHAR(300),
    failure_reason     VARCHAR(300),
    captured_at        TIMESTAMP      NULL,
    refunded_at        TIMESTAMP      NULL,
    invoice_number     VARCHAR(40),
    version            BIGINT,
    created_at         TIMESTAMP      NOT NULL,
    updated_at         TIMESTAMP      NULL,
    created_by         VARCHAR(100),
    updated_by         VARCHAR(100),
    CONSTRAINT uk_payment_order UNIQUE (gateway_order_id),
    CONSTRAINT fk_payment_plan FOREIGN KEY (plan_id) REFERENCES plans (id)
) ENGINE = InnoDB;

CREATE INDEX idx_payment_user ON payments (user_id);

CREATE TABLE subscriptions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    plan_id         BIGINT      NOT NULL,
    payment_id      BIGINT,
    status          VARCHAR(20) NOT NULL,
    starts_at       TIMESTAMP   NOT NULL,
    ends_at         TIMESTAMP   NOT NULL,
    expiry_notified BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP   NOT NULL,
    updated_at      TIMESTAMP   NULL,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_subscription_plan    FOREIGN KEY (plan_id)    REFERENCES plans (id),
    CONSTRAINT fk_subscription_payment FOREIGN KEY (payment_id) REFERENCES payments (id)
) ENGINE = InnoDB;

CREATE INDEX idx_subscription_user   ON subscriptions (user_id);
CREATE INDEX idx_subscription_status ON subscriptions (status);

-- Razorpay retries webhooks; the unique event id is what stops a retry granting premium twice.
CREATE TABLE webhook_events (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    gateway_event_id VARCHAR(100) NOT NULL,
    event_type       VARCHAR(60)  NOT NULL,
    raw_payload      TEXT,
    processed        BOOLEAN      NOT NULL DEFAULT FALSE,
    processing_error VARCHAR(500),
    received_at      TIMESTAMP    NOT NULL,
    CONSTRAINT uk_webhook_event UNIQUE (gateway_event_id)
) ENGINE = InnoDB;
