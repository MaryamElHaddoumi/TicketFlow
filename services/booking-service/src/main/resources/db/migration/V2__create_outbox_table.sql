-- ============================================================
-- V2 - Transactional Outbox (MySQL)
-- Saga Pattern / Compensation
-- ============================================================

CREATE TABLE IF NOT EXISTS booking_outbox (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    aggregate_id    BIGINT       NOT NULL,
    aggregate_type  VARCHAR(50)  NOT NULL DEFAULT 'Booking',
    event_type      VARCHAR(100) NOT NULL,
    payload         TEXT         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP(6) NOT NULL,
    sent_at         TIMESTAMP(6) NULL DEFAULT NULL,
    retry_count     INT          NOT NULL DEFAULT 0,

    INDEX idx_outbox_status (status),
    INDEX idx_outbox_created_at (created_at)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;