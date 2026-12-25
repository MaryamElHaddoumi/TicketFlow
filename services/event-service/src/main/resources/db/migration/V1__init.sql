-- TicketFlow — event-service — V1__init.sql

CREATE TABLE IF NOT EXISTS events (
    id                 BIGSERIAL    PRIMARY KEY,
    name               VARCHAR(150) NOT NULL,
    description        TEXT,
    location           VARCHAR(255) NOT NULL,
    event_date         TIMESTAMPTZ  NOT NULL,
    price              NUMERIC(10,2) NOT NULL,
    total_tickets      INTEGER      NOT NULL CHECK (total_tickets > 0),
    available_tickets  INTEGER      NOT NULL CHECK (available_tickets >= 0),
    status             VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_available_lte_total CHECK (available_tickets <= total_tickets)
);

CREATE TABLE IF NOT EXISTS event_holds (
    id              BIGSERIAL    PRIMARY KEY,
    event_id        BIGINT       NOT NULL REFERENCES events(id),
    reservation_id  UUID         NOT NULL UNIQUE,
    quantity        INTEGER      NOT NULL CHECK (quantity > 0),
    status          VARCHAR(20)  NOT NULL DEFAULT 'HELD',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_events_status         ON events(status);
CREATE INDEX IF NOT EXISTS idx_events_event_date     ON events(event_date);
CREATE INDEX IF NOT EXISTS idx_event_holds_event_id  ON event_holds(event_id);
CREATE INDEX IF NOT EXISTS idx_event_holds_expires   ON event_holds(expires_at) WHERE status = 'HELD';
