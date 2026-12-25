-- TicketFlow Customer Service — PostgreSQL Schema Migration V1

CREATE TABLE IF NOT EXISTS customers (
    id               BIGSERIAL PRIMARY KEY,
    first_name       VARCHAR(100) NOT NULL,
    last_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(255) NOT NULL UNIQUE,
    phone            VARCHAR(40),
    locale           VARCHAR(10)  NOT NULL DEFAULT 'fr',
    newsletter_opt_in BOOLEAN     NOT NULL DEFAULT FALSE,
    telegram_linked  BOOLEAN      NOT NULL DEFAULT FALSE,
    keycloak_subject VARCHAR(255) UNIQUE,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at        TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_customers_email            ON customers (email);
CREATE INDEX IF NOT EXISTS idx_customers_keycloak_subject ON customers (keycloak_subject);
CREATE INDEX IF NOT EXISTS idx_customers_status           ON customers (status);
