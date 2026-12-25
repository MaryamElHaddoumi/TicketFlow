-- TicketFlow - Event Service - MySQL

CREATE DATABASE IF NOT EXISTS event_db
DEFAULT CHARACTER SET utf8mb4;

USE event_db;

-- Les tables sont gerees automatiquement par Flyway.
-- Migration : db/mysql/V1__init.sql
-- Tables : events et event_holds.

-- Demarrer event-service pour appliquer la migration.

-- Verification :
-- SHOW TABLES FROM event_db;
-- SELECT version, description, success
-- FROM flyway_schema_history;