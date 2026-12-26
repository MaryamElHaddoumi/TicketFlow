CREATE TABLE IF NOT EXISTS customers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(255) DEFAULT NULL,
    locale VARCHAR(10) NOT NULL,
    newsletter_opt_in BIT(1) NOT NULL,
    telegram_linked BIT(1) NOT NULL,
    keycloak_subject VARCHAR(255) DEFAULT NULL,
    status ENUM('ACTIVE', 'CLOSED') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    closed_at DATETIME(6) DEFAULT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_customers_email
        UNIQUE (email),

    CONSTRAINT uk_customers_keycloak_subject
        UNIQUE (keycloak_subject),

    INDEX idx_customers_email (email),
    INDEX idx_customers_keycloak_subject (keycloak_subject),
    INDEX idx_customers_status (status)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;