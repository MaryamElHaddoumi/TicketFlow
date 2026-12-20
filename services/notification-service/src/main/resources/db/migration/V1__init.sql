-- TicketFlow Notification Service — PostgreSQL Schema Migration V1

CREATE TABLE IF NOT EXISTS notification_records (
    id                BIGSERIAL PRIMARY KEY,
    deduplication_key VARCHAR(255) NOT NULL UNIQUE,
    event_id          VARCHAR(255),
    event_type        VARCHAR(100) NOT NULL,
    aggregate_id      VARCHAR(255),
    correlation_id    VARCHAR(100),
    user_id           BIGINT,
    recipient         VARCHAR(255) NOT NULL,
    channel           VARCHAR(30)  NOT NULL,
    category          VARCHAR(30)  NOT NULL,
    subject           VARCHAR(255) NOT NULL,
    body              TEXT         NOT NULL,
    status            VARCHAR(30)  NOT NULL,
    attempt_count     INT          NOT NULL DEFAULT 0,
    max_attempts      INT          NOT NULL DEFAULT 3,
    last_error        VARCHAR(1000),
    sent_at           TIMESTAMP,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_id    ON notification_records (user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_status     ON notification_records (status);
CREATE INDEX IF NOT EXISTS idx_notifications_event_type ON notification_records (event_type);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON notification_records (created_at);

CREATE TABLE IF NOT EXISTS notification_preferences (
    id                    BIGSERIAL PRIMARY KEY,
    user_id               BIGINT       NOT NULL UNIQUE,
    email                 VARCHAR(255),
    telegram_chat_id      VARCHAR(100),
    email_enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    telegram_enabled      BOOLEAN      NOT NULL DEFAULT FALSE,
    transactional_enabled BOOLEAN      NOT NULL DEFAULT TRUE,
    informative_enabled   BOOLEAN      NOT NULL DEFAULT TRUE,
    marketing_enabled     BOOLEAN      NOT NULL DEFAULT FALSE,
    unsubscribed          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
