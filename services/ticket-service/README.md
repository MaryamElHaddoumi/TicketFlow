# Ticket Service

Microservice d'émission, consultation, vérification et annulation des billets pour **TicketFlow** (FR-006, FR-011, FR-012, FR-013, FR-021, §3.5, §7.1–§7.3).

| Propriété | Valeur |
|-----------|--------|
| Port | `8086` |
| Base URL | `/api/v1/tickets` (alias `/api/tickets`) |
| Base de données | PostgreSQL (`ticketflow_tickets`) |
| Découverte | Eureka (`discovery-server:8761`) |
| Sécurité | OAuth2 Resource Server JWT (Keycloak) |
| Kafka (entrée) | `payment-events` (`PAYMENT_SUCCEEDED` → émission, `PAYMENT_REFUNDED` → annulation) |
| Kafka (sortie) | `ticket-events` (`TICKET_ISSUED`, `TICKET_USED`, `TICKET_CANCELLED`) |
| Swagger UI | `http://localhost:8086/swagger-ui.html` (`ROLE_ADMIN`) |

## Endpoints REST

| Méthode | Endpoint | Rôles | Description |
|---------|----------|-------|-------------|
| `GET` | `/me` | `USER`, `CUSTOMER`, `ORGANIZER`, `ADMIN` | Mes billets (claim JWT `customerId`/`userId`) |
| `GET` | `/code/{code}/verify` | Public | Vérification de validité sans exposer de PII |
| `GET` | `/code/{code}` | Propriétaire ou `ADMIN`/`ORGANIZER` | Consulter un billet par code |
| `GET` | `/{id}` | Propriétaire ou `ADMIN`/`ORGANIZER` | Consulter un billet par ID |
| `GET` | `/customer/{customerId}` | Propriétaire ou `ADMIN`/`ORGANIZER` | Billets d'un client |
| `GET` | `/booking/{bookingId}` | Propriétaire ou `ADMIN`/`ORGANIZER` | Billets d'une réservation |
| `GET` | `/` | `ADMIN`, `ORGANIZER` | Lister tous les billets |
| `POST` | `/{id}/use` | `ADMIN`, `ORGANIZER` | Valider l'entrée (marque `USED`) |
| `POST` | `/{id}/cancel` | Propriétaire ou `ADMIN`/`ORGANIZER` | Annuler un billet |
| `GET` | `/actuator/health` | Public | Santé du service |
