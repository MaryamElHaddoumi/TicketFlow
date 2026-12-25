ALTER TABLE bookings ADD COLUMN idempotency_key VARCHAR(64) UNIQUE,
                     ADD COLUMN event_hold_id VARCHAR(36);
ALTER TABLE bookings ALTER COLUMN status SET DEFAULT 'PENDING_PAYMENT';
UPDATE bookings SET status = 'PENDING_PAYMENT' WHERE status = 'PENDING';
CREATE INDEX idx_booking_pending ON bookings(expires_at) WHERE status = 'PENDING_PAYMENT';
CREATE TABLE booking_outbox (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id BIGINT NOT NULL,
    aggregate_type VARCHAR(50) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    sent_at TIMESTAMP,
    retry_count INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_outbox_pending ON booking_outbox(status, created_at);
