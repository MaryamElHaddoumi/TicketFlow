-- One-time upgrade of documentation/TicketFlow_Booking.sql only.
-- Run on a verified copy before explicitly baselining Flyway at version 1.
-- Keep existing created_at values and never infer expiry for historical bookings.
ALTER TABLE bookings
    MODIFY id BIGINT NOT NULL AUTO_INCREMENT,
    MODIFY customer_id BIGINT NOT NULL,
    MODIFY event_id BIGINT NOT NULL,
    ADD COLUMN expires_at TIMESTAMP(6) NULL DEFAULT NULL,
    ADD COLUMN idempotency_key VARCHAR(64) UNIQUE,
    ADD CONSTRAINT chk_bookings_quantity CHECK (quantity > 0),
    ADD CONSTRAINT chk_bookings_total_price CHECK (total_price >= 0),
    ADD INDEX idx_bookings_customer_id (customer_id),
    ADD INDEX idx_bookings_event_id (event_id),
    ADD INDEX idx_bookings_status (status),
    ADD INDEX idx_bookings_expires_at (status, expires_at);
