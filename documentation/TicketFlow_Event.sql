-- TicketFlow - Event Service
-- Schema MySQL

CREATE DATABASE IF NOT EXISTS event_db
DEFAULT CHARACTER SET utf8mb4;

USE event_db;

-- Table des evenements

CREATE TABLE IF NOT EXISTS events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    location VARCHAR(255) NOT NULL,
    event_date DATETIME(6) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    total_tickets INT NOT NULL,
    available_tickets INT NOT NULL,
    status ENUM('CLOSED','DRAFT','PUBLISHED') NOT NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id)
) ENGINE=InnoDB;


-- Table des reservations temporaires

CREATE TABLE IF NOT EXISTS event_holds (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    reservation_id BINARY(16) NOT NULL,
    quantity INT NOT NULL,
    status ENUM('CONFIRMED','EXPIRED','HELD','RELEASED') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_event_holds_reservation
        UNIQUE (reservation_id),

    CONSTRAINT fk_event_holds_event
        FOREIGN KEY (event_id)
        REFERENCES events(id)
) ENGINE=InnoDB;