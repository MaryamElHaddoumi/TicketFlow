CREATE TABLE IF NOT EXISTS notification_records (
                                                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                    deduplication_key VARCHAR(255) NOT NULL UNIQUE,
    event_id VARCHAR(255),
    event_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(255),
    correlation_id VARCHAR(100),
    user_id BIGINT,
    recipient VARCHAR(255) NOT NULL,

    channel ENUM(
                    'CONSOLE',
                    'EMAIL',
                    'TELEGRAM'
                ) NOT NULL,

    category ENUM(
                     'TRANSACTIONAL',
                     'INFORMATIVE',
                     'MARKETING'
                 ) NOT NULL,

    subject VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,

    status ENUM(
                   'PENDING',
                   'SENT',
                   'FAILED',
                   'SKIPPED_PREFERENCE',
                   'DEAD_LETTER'
               ) NOT NULL,

    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    last_error VARCHAR(1000),
    sent_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    INDEX idx_notifications_user_id (user_id),
    INDEX idx_notifications_status (status),
    INDEX idx_notifications_event_type (event_type),
    INDEX idx_notifications_created_at (created_at)

    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS notification_preferences (
                                                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                        user_id BIGINT NOT NULL UNIQUE,
                                                        email VARCHAR(255),
    telegram_chat_id VARCHAR(100),

    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    telegram_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    transactional_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    informative_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    marketing_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    unsubscribed BOOLEAN NOT NULL DEFAULT FALSE,

    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)

    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;