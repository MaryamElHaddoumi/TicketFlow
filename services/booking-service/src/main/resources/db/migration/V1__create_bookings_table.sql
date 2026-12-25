-- ============================================================
-- V1 - Creation de la table bookings (MySQL)
-- ============================================================

CREATE TABLE IF NOT EXISTS bookings (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id      BIGINT         NOT NULL,
    event_id         BIGINT         NOT NULL,
    quantity         INT            NOT NULL,
    total_price      DECIMAL(10, 2) NOT NULL,
    status           VARCHAR(30)    NOT NULL,
    created_at       TIMESTAMP(6)   NOT NULL,
    expires_at       TIMESTAMP(6)   NULL DEFAULT NULL,
    idempotency_key  VARCHAR(64)    UNIQUE,

    -- Contraintes metier
    CONSTRAINT chk_bookings_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_bookings_total_price
        CHECK (total_price >= 0),

    -- Index pour les recherches frequentes
    INDEX idx_bookings_customer_id (customer_id),
    INDEX idx_bookings_event_id (event_id),
    INDEX idx_bookings_status (status),
    INDEX idx_bookings_expires_at (status, expires_at)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;