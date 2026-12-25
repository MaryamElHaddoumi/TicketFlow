-- TicketFlow - Booking Service

CREATE DATABASE IF NOT EXISTS booking_db
DEFAULT CHARACTER SET utf8mb4;

USE booking_db;

-- Les tables sont creees automatiquement par Flyway.
-- V1 : bookings
-- V2 : booking_outbox
-- V3 : booking_event_lock
-- V4 : event_hold

-- Demarrer booking-service pour appliquer les migrations.