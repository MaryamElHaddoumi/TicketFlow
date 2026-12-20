-- TicketFlow Ticket Service — PostgreSQL Schema Migration V1

CREATE TABLE IF NOT EXISTS tickets (
    id             BIGSERIAL PRIMARY KEY,
    booking_id     BIGINT       NOT NULL,
    payment_id     BIGINT       NOT NULL UNIQUE,
    customer_id    BIGINT,
    event_id       BIGINT,
    ticket_code    VARCHAR(100) NOT NULL UNIQUE,
    status         VARCHAR(20)  NOT NULL DEFAULT 'VALID',
    correlation_id VARCHAR(100),
    used_at        TIMESTAMP,
    cancelled_at   TIMESTAMP,
    issued_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_tickets_booking_id  ON tickets (booking_id);
CREATE INDEX IF NOT EXISTS idx_tickets_customer_id ON tickets (customer_id);
CREATE INDEX IF NOT EXISTS idx_tickets_event_id    ON tickets (event_id);
CREATE INDEX IF NOT EXISTS idx_tickets_status      ON tickets (status);
