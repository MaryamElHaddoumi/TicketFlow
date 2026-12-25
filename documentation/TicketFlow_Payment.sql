-- TicketFlow - Payment Service
-- MySQL : initialisation d'une nouvelle base

CREATE DATABASE IF NOT EXISTS payment_db;

USE payment_db;

CREATE TABLE IF NOT EXISTS payments (
                                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        booking_id BIGINT NOT NULL,
                                        user_id BIGINT,
                                        amount DECIMAL(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    transaction_reference VARCHAR(255) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    provider VARCHAR(50) NOT NULL DEFAULT 'SIMULATED',
    payment_method VARCHAR(50),
    external_reference VARCHAR(255),
    failure_reason VARCHAR(500),
    refund_reason VARCHAR(500),
    refund_reference VARCHAR(255),
    refunded_at DATETIME(6),
    correlation_id VARCHAR(100),
    created_at DATETIME(6) NOT NULL
    DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL
    DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT chk_payments_amount CHECK (amount > 0),

    INDEX idx_payments_booking_id (booking_id),
    INDEX idx_payments_user_id (user_id),
    INDEX idx_payments_status (status),
    INDEX idx_payments_external_ref (external_reference)
    ) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS payment_attempts (
                                                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                payment_id BIGINT NOT NULL,
                                                attempt_type VARCHAR(30) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    provider_event_id VARCHAR(255) UNIQUE,
    resulting_status VARCHAR(30) NOT NULL,
    external_reference VARCHAR(255),
    message VARCHAR(500),
    actor VARCHAR(100),
    correlation_id VARCHAR(100),
    created_at DATETIME(6) NOT NULL
    DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_attempt_payment
    FOREIGN KEY (payment_id)
    REFERENCES payments(id)
    ON DELETE CASCADE,

    INDEX idx_payment_attempts_payment_id (payment_id)
    ) ENGINE=InnoDB;