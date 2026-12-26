CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    user_id BIGINT DEFAULT NULL,
    amount DECIMAL(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    transaction_reference VARCHAR(255) NOT NULL,
    status ENUM(
        'CANCELLED',
        'FAILED',
        'PENDING',
        'REFUNDED',
        'SUCCESS'
    ) NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    payment_method VARCHAR(50) DEFAULT NULL,
    external_reference VARCHAR(255) DEFAULT NULL,
    failure_reason VARCHAR(500) DEFAULT NULL,
    refund_reason VARCHAR(500) DEFAULT NULL,
    refund_reference VARCHAR(255) DEFAULT NULL,
    refunded_at DATETIME(6) DEFAULT NULL,
    correlation_id VARCHAR(100) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_payments_idempotency
        UNIQUE (idempotency_key),

    CONSTRAINT uk_payments_transaction
        UNIQUE (transaction_reference),

    INDEX idx_payments_booking_id (booking_id),
    INDEX idx_payments_user_id (user_id),
    INDEX idx_payments_status (status),
    INDEX idx_payments_external_ref (external_reference)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


CREATE TABLE payment_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payment_id BIGINT NOT NULL,
    attempt_type ENUM(
        'CANCELLATION',
        'INITIATION',
        'REFUND',
        'SIMULATION',
        'WEBHOOK_CALLBACK'
    ) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    provider_event_id VARCHAR(255) DEFAULT NULL,
    resulting_status ENUM(
        'CANCELLED',
        'FAILED',
        'PENDING',
        'REFUNDED',
        'SUCCESS'
    ) NOT NULL,
    external_reference VARCHAR(255) DEFAULT NULL,
    message VARCHAR(500) DEFAULT NULL,
    actor VARCHAR(100) DEFAULT NULL,
    correlation_id VARCHAR(100) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_payment_attempts_event
        UNIQUE (provider_event_id),

    INDEX idx_payment_attempts_payment_id (payment_id),
    INDEX idx_payment_attempts_event_id (provider_event_id)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;