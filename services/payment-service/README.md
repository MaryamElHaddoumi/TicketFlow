# Payment Service

Microservice de gestion des paiements pour la plateforme **TicketFlow** (conforme au cahier des charges FR-006, FR-009, FR-010, FR-012, FR-020, FR-021, §7.1–§7.3).  
Il fournit une architecture par adaptateur (`PaymentProvider`), un mode simulé pour les environnements de développement/démo, un endpoint webhook signé HMAC-SHA256 avec anti-rejeu, la protection d'idempotence, une piste d'audit complète (`payment_attempts`), et la publication d'événements Kafka versionnés (`schemaVersion: "1.0"`).

---

## Vue d'ensemble

| Propriété       | Valeur                                     |
|-----------------|--------------------------------------------|
| Port            | `8085`                                     |
| Base URL        | `/api/v1/payments` (alias `/api/payments`) |
| Base de données | PostgreSQL (`ticketflow_payments`)         |
| Découverte      | Eureka (`discovery-server:8761`)           |
| Config          | Spring Cloud Config Server (optionnel)     |
| Routage         | API Gateway (port `8080`)                  |
| Sécurité        | OAuth2 Resource Server JWT (Keycloak)      |
| Swagger UI      | `http://localhost:8085/swagger-ui.html` (`ROLE_ADMIN`) |
| OpenAPI JSON    | `http://localhost:8085/v3/api-docs` (`ROLE_ADMIN`)     |

> Aucun numéro de carte bancaire ni secret fournisseur n'est stocké par TicketFlow (§2.2).

---

## Endpoints REST

Tous les endpoints sont exposés sur `/api/v1/payments` et `/api/payments` (rétrocompatibilité).

| Méthode | Endpoint | Rôles | Description |
|---------|----------|-------|-------------|
| `POST` | `/` | `USER`, `CUSTOMER`, `ADMIN` | Initier un paiement avec idempotence (`idempotencyKey`) |
| `POST` | `/{id}/simulate` | `USER`, `CUSTOMER`, `ADMIN` | Simuler l'issue d'un paiement `PENDING` (`403` si `payment.simulation.enabled=false`) |
| `POST` | `/{id}/cancel` | `USER`, `CUSTOMER`, `ADMIN` | Annuler un paiement `PENDING` (`CANCELLED`) |
| `POST` | `/webhooks/{provider}` | Public signé HMAC | Callback fournisseur vérifié (`X-Webhook-Timestamp`, `X-Webhook-Signature`), anti-rejeu et idempotent (`eventId`) |
| `GET` | `/me` | `USER`, `CUSTOMER`, `ADMIN` | Paiements de l'utilisateur authentifié (claim JWT `customerId`/`userId`) |
| `GET` | `/{id}` | `USER`, `CUSTOMER`, `ADMIN` | Consulter un paiement (vérification de propriété) |
| `GET` | `/booking/{bookingId}` | `USER`, `CUSTOMER`, `ADMIN` | Paiements d'une réservation |
| `GET` | `/` | `ADMIN` | Lister tous les paiements |
| `GET` | `/{id}/attempts` | `ADMIN` | Piste d'audit des tentatives, simulations et webhooks |
| `POST` | `/{id}/refund` | `ADMIN` | Rembourser un paiement `SUCCESS` (idempotent) |
| `GET` | `/actuator/health` | Public | Santé du service |

---

## Simulation & Webhooks

- `simulationResult` accepte : `SUCCESS`, `FAILED`, `PENDING`, `CANCELLED`, `UNAVAILABLE` (`503`).
- En profil `prod` (`application-prod.yaml`), `payment.simulation.enabled` est forcé à `false` et `spring.jpa.hibernate.ddl-auto` est à `validate`.
- Signature webhook attendue :
  - `X-Webhook-Timestamp`: epoch seconds UTC (fenêtre anti-rejeu : `payment.webhook.max-skew-seconds`, défaut `300s`).
  - `X-Webhook-Signature`: `sha256=<hex(HMAC-SHA256(secret, timestamp + "." + rawBody))>`.

---

## Kafka

Topic par défaut : `payment-events` (`PAYMENT_KAFKA_ENABLED=true` dans Docker Compose).

Événements émis (`schemaVersion: "1.0"`, données personnelles minimisées) :
- `PAYMENT_SUCCEEDED`
- `PAYMENT_FAILED`
- `PAYMENT_PENDING`
- `PAYMENT_CANCELLED`
- `PAYMENT_REFUNDED`

Champs : `eventId`, `eventType`, `schemaVersion`, `aggregateId`, `correlationId`, `paymentId`, `bookingId`, `userId`, `amount`, `currency`, `provider`, `transactionReference`, `externalReference`, `status`, `reason`, `timestamp`.

---

## Modèle de données

Migration SQL versionnée : `src/main/resources/db/migration/V1__init.sql`
- `payments` : transaction principale, références, `provider`, `payment_method`, `external_reference`, `failure_reason`, `refund_reason`, `refund_reference`, `refunded_at`, `correlation_id`.
- `payment_attempts` : journal des tentatives (`INITIATION`, `SIMULATION`, `WEBHOOK_CALLBACK`, `CANCELLATION`, `REFUND`), `provider_event_id` unique pour l'idempotence des callbacks.

---

## Variables d'environnement principales

| Variable | Défaut | Description |
|----------|--------|-------------|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5435` / `ticketflow_payments` | Connexion PostgreSQL |
| `DB_USER` / `DB_PASSWORD` | `ticketflow` / `ticketflow` | Identifiants PostgreSQL |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | URL Eureka |
| `CONFIG_SERVER_URL` / `CONFIG_ENABLED` | `http://localhost:8888` / `false` | Config Server |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Broker Kafka |
| `PAYMENT_KAFKA_ENABLED` | `false` (`true` sous Docker) | Active la publication Kafka |
| `PAYMENT_SIMULATION_ENABLED` | `true` (`false` en `prod`) | Active `POST /{id}/simulate` |
| `PAYMENT_BOOKING_VALIDATION_ENABLED` | `false` (`true` en `prod`) | Validation OpenFeign vers `booking-service` |
| `PAYMENT_WEBHOOK_SECRET` | `dev-webhook-secret-change-me` | Secret HMAC-SHA256 (à surcharger hors dev) |
| `JWT_ISSUER_URI` | `http://localhost:8190/realms/ticketflow` | Issuer OIDC principal |
| `JWT_JWK_SET_URI` | — | URI JWK interne (ex: `http://keycloak:8080/.../certs` sous Docker) |
| `JWT_ACCEPTED_ISSUERS` | — | Issuers additionnels séparés par `,` (utile en dev Docker) |
| `JWT_AUDIENCE` | — | Audience / `azp` exigée |

---

## Tests

```bash
./mvnw -pl services/payment-service test
```

Suite actuelle : **22 tests unitaires** (`PaymentServiceTest`, `WebhookSignatureVerifierTest`, `PaymentServiceApplicationTests`).
