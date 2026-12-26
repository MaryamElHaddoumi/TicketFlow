-- TicketFlow Ticket Service - MySQL Migration V1

CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    cancelled_at DATETIME(6) DEFAULT NULL,
    correlation_id VARCHAR(100) DEFAULT NULL,
    customer_id BIGINT DEFAULT NULL,
    event_id BIGINT DEFAULT NULL,
    issued_at DATETIME(6) NOT NULL,
    payment_id BIGINT NOT NULL,
    status ENUM('CANCELLED','USED','VALID') NOT NULL,
    ticket_code VARCHAR(100) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    used_at DATETIME(6) DEFAULT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_tickets_payment_id UNIQUE (payment_id),
    CONSTRAINT uk_tickets_code UNIQUE (ticket_code),

    INDEX idx_tickets_booking_id (booking_id),
    INDEX idx_tickets_customer_id (customer_id),
    INDEX idx_tickets_event_id (event_id),
    INDEX idx_tickets_status (status)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;