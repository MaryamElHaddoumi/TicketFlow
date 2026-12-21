-- TicketFlow - Customer Service

CREATE DATABASE IF NOT EXISTS customer_db
DEFAULT CHARACTER SET utf8mb4;

USE customer_db;

CREATE TABLE IF NOT EXISTS customers (
                                         id BIGINT NOT NULL AUTO_INCREMENT,
                                         first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT email_UNIQUE UNIQUE (email)
    ) ENGINE=InnoDB;