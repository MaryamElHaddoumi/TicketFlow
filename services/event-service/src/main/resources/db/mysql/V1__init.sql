-- TicketFlow - Event Service - MySQL

CREATE TABLE events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    location VARCHAR(255) NOT NULL,
    event_date DATETIME(6) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    total_tickets INT NOT NULL,
    available_tickets INT NOT NULL,
    status ENUM('CLOSED', 'DRAFT', 'PUBLISHED')
        NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT chk_total_tickets
        CHECK (total_tickets > 0),

    CONSTRAINT chk_available_tickets
        CHECK (available_tickets >= 0),

    CONSTRAINT chk_available_lte_total
        CHECK (available_tickets <= total_tickets),

    INDEX idx_events_status (status),
    INDEX idx_events_event_date (event_date)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE event_holds (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    reservation_id BINARY(16) NOT NULL UNIQUE,
    quantity INT NOT NULL,
    status ENUM('CONFIRMED', 'EXPIRED', 'HELD', 'RELEASED')
        NOT NULL DEFAULT 'HELD',
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    expires_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT chk_hold_quantity
        CHECK (quantity > 0),

    CONSTRAINT fk_event_holds_event
        FOREIGN KEY (event_id) REFERENCES events(id),

    INDEX idx_event_holds_event_id (event_id),
    INDEX idx_event_holds_expires (status, expires_at)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;