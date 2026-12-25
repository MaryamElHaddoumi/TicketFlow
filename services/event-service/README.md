# TicketFlow - Event Service

## 1. Présentation

Event-Service est un microservice de gestion des événements et des disponibilités des billets de la plateforme TicketFlow.

## 2. Technologies utilisées

- Java 21
- Spring Boot
- Spring Data JPA
- PostgreSQL
- Spring Cloud Eureka
- Spring Cloud Gateway
- Swagger / OpenAPI
- Maven
- JUnit 5 et Mockito
- Docker

## 3. Fonctionnalités

- Création et modification des événements.
- Publication et clôture des événements.
- Consultation des événements disponibles.
- Recherche des événements.
- Gestion du stock de billets.
- Réservation temporaire des billets.
- Confirmation après paiement.
- Libération des réservations.
- Expiration automatique.
- Gestion de la concurrence et prévention de la survente.
- Idempotence des réservations.
- Gestion centralisée des exceptions.

## 4. Configuration

| Composant | Port |
|---|---|
| Event-Service | 8083 |
| Eureka Server | 8761 |
| API Gateway | 8080 |
| PostgreSQL | 5432 |

## 5. Base de données

Base PostgreSQL : event_db

Tables principales :

- events
- event_holds

Script de création du schéma :

database/V1__event_schema.sql

Variables d'environnement nécessaires :

- EVENT_DB_URL
- EVENT_DB_USERNAME
- EVENT_DB_PASSWORD

## 6. Démarrage

Depuis la racine du projet, après configuration de PostgreSQL et démarrage d'Eureka :

```powershell
.\mvnw.cmd -pl services/event-service spring-boot:run
```

## 7. Documentation API

- Swagger UI : http://localhost:8083/swagger-ui/index.html
- OpenAPI : http://localhost:8083/v3/api-docs
- Health : http://localhost:8083/actuator/health
- Eureka : http://localhost:8761
- Gateway : http://localhost:8080/api/events

## 8. Tests

23 tests unitaires couvrent la gestion des événements et des réservations.

```powershell
.\mvnw.cmd -pl services/event-service test
```

Le test de chargement du contexte Spring nécessite une base PostgreSQL configurée.

## 9. Compilation

```powershell
.\mvnw.cmd -pl services/event-service clean package
```

## 10. Docker

Après génération du fichier JAR :

```powershell
docker build -t ticketflow-event-service ./services/event-service
```

Configurer les variables PostgreSQL et Eureka selon le réseau Docker utilisé.

## 11. États des réservations

| Statut | Description |
|---|---|
| HELD | Réservation temporaire |
| CONFIRMED | Réservation confirmée |
| RELEASED | Réservation libérée |
| EXPIRED | Réservation expirée |

## 12. Architecture

Event-Service utilise Eureka pour la découverte de services et API Gateway pour le routage des requêtes.
