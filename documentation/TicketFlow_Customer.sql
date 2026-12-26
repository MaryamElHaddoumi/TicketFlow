-- TicketFlow - Customer Service
-- MySQL 8.0

CREATE DATABASE IF NOT EXISTS customer_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE customer_db;

-- La table customers est creee automatiquement par Flyway.
-- V1 : creation de la table, contraintes et index.
-- Demarrer customer-service avec le profil mysql.
