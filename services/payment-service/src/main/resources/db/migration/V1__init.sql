-- TicketFlow Payment Service — PostgreSQL Schema Migration V1
-- No card numbers or sensitive provider secrets are stored (Cahier des charges §2.2).

CREATE TABLE IF NOT EXISTS payments (
    id                    BIGSERIAL PRIMARY KEY,
    booking_id            BIGINT         NOT NULL,
    user_id               BIGINT,
    amount                NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency              VARCHAR(3)     NOT NULL,
    transaction_reference VARCHAR(255)   NOT NULL UNIQUE,
    status                VARCHAR(30)    NOT NULL,
    idempotency_key       VARCHAR(255)   NOT NULL UNIQUE,
    provider              VARCHAR(50)    NOT NULL DEFAULT 'SIMULATED',
    payment_method        VARCHAR(50),
    external_reference    VARCHAR(255),
    failure_reason        VARCHAR(500),
    refund_reason         VARCHAR(500),
    refund_reference      VARCHAR(255),
    refunded_at           TIMESTAMP,
    correlation_id        VARCHAR(100),
    created_at            TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payments_booking_id   ON payments (booking_id);
CREATE INDEX IF NOT EXISTS idx_payments_user_id      ON payments (user_id);
CREATE INDEX IF NOT EXISTS idx_payments_status       ON payments (status);
CREATE INDEX IF NOT EXISTS idx_payments_external_ref ON payments (external_reference);

CREATE TABLE IF NOT EXISTS payment_attempts (
    id                 BIGSERIAL PRIMARY KEY,
    payment_id         BIGINT       NOT NULL REFERENCES payments (id) ON DELETE CASCADE,
    attempt_type       VARCHAR(30)  NOT NULL,
    provider           VARCHAR(50)  NOT NULL,
    provider_event_id  VARCHAR(255) UNIQUE,
    resulting_status   VARCHAR(30)  NOT NULL,
    external_reference VARCHAR(255),
    message            VARCHAR(500),
    actor              VARCHAR(100),
    correlation_id     VARCHAR(100),
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payment_attempts_payment_id ON payment_attempts (payment_id);
CREATE INDEX IF NOT EXISTS idx_payment_attempts_event_id   ON payment_attempts (provider_event_id);
