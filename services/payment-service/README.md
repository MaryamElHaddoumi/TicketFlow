# Payment Service

Microservice de gestion des paiements pour la plateforme **TicketFlow**.  
Il simule des paiements, gère les remboursements, protège contre les doubles paiements par idempotence et publie des événements Kafka à chaque changement de statut.

---

## Sommaire

- [Vue d'ensemble](#vue-densemble)
- [Stack technique](#stack-technique)
- [Architecture](#architecture)
- [API REST](#api-rest)
- [Modèle de données](#modèle-de-données)
- [Simulation des paiements](#simulation-des-paiements)
- [Idempotence](#idempotence)
- [Gestion des erreurs](#gestion-des-erreurs)
- [Kafka](#kafka)
- [Sécurité](#sécurité)
- [Lancer le service](#lancer-le-service)
- [Tests](#tests)
- [Docker](#docker)
- [Variables d'environnement](#variables-denvironnement)

---

## Vue d'ensemble

| Propriété       | Valeur                        |
|-----------------|-------------------------------|
| Port            | `8085`                        |
| Base URL        | `/api/payments`               |
| Base de données | PostgreSQL (`payments` table) |
| Découverte      | Eureka                        |
| Config          | Spring Cloud Config Server    |
| Routage         | API Gateway (port `8080`)     |
| Swagger UI      | `http://localhost:8085/swagger-ui.html` |
| OpenAPI JSON    | `http://localhost:8085/v3/api-docs`     |

---

## Stack technique

- **Java 21** / Spring Boot 4
- **Spring Data JPA** + **PostgreSQL**
- **Spring Cloud** : Eureka Client, Config Client, OpenFeign, Resilience4J
- **Apache Kafka** (producteur d'événements)
- **Spring Security** + OAuth2 Resource Server (JWT)
- **Lombok** / **Springdoc OpenAPI 3**

---

## Architecture

```
Client / Frontend
       │
       ▼
  API Gateway :8080
       │
       ▼
Payment Service :8085
  ├── PaymentController      ← REST endpoints
  ├── PaymentService         ← logique métier, idempotence
  ├── BookingValidationService ← validation via OpenFeign → Booking Service
  ├── PaymentRepository      ← JPA / PostgreSQL
  ├── PaymentProducer        ← publication d'événements Kafka
  └── PaymentEventListener   ← consommation d'événements internes
```

**Resilience4J** protège l'appel vers Booking Service avec un circuit breaker.  
En cas d'indisponibilité, `BookingClientFallbackFactory` prend le relai.

---

## API REST

Tous les endpoints sont préfixés par `/api/payments`.

### `POST /api/payments` — Initier un paiement

**Corps de la requête :**

```json
{
  "bookingId": 42,
  "amount": 59.90,
  "currency": "EUR",
  "idempotencyKey": "pay-booking-42-attempt-1",
  "simulationResult": "SUCCESS"
}
```

| Champ             | Type           | Obligatoire | Description                                      |
|-------------------|----------------|-------------|--------------------------------------------------|
| `bookingId`       | `Long`         | ✅           | ID de la réservation                             |
| `amount`          | `BigDecimal`   | ✅           | Montant positif (max 17 entiers, 2 décimales)    |
| `currency`        | `String`       | ✅           | Code ISO 4217 en majuscules (`EUR`, `USD`, `GBP`) |
| `idempotencyKey`  | `String`       | ✅           | Clé unique pour éviter les doubles paiements     |
| `simulationResult`| `SimulationResult` | ✅       | `SUCCESS`, `FAILED`, `PENDING`, `UNAVAILABLE`   |

**Réponses :**

| Code | Signification                          |
|------|----------------------------------------|
| `200`| Paiement traité                        |
| `400`| Champ manquant ou invalide             |
| `409`| Double paiement (clé déjà utilisée)    |
| `503`| Simulateur indisponible (`UNAVAILABLE`)|

---

### `GET /api/payments/{id}` — Consulter un paiement

| Code | Signification         |
|------|-----------------------|
| `200`| Paiement trouvé       |
| `404`| Paiement introuvable  |

---

### `GET /api/payments` — Lister tous les paiements

Retourne la liste complète triée par date décroissante.  
Rôle requis : **ADMIN** (après intégration JWT).

---

### `GET /api/payments/booking/{bookingId}` — Paiements d'une réservation

Retourne tous les paiements liés à une réservation donnée.

---

### `POST /api/payments/{id}/refund` — Rembourser un paiement

Seuls les paiements au statut `SUCCESS` peuvent être remboursés.  
Un remboursement déjà effectué retourne le paiement existant (idempotent).

| Code | Signification                         |
|------|---------------------------------------|
| `200`| Remboursement effectué                |
| `400`| Statut incompatible (non `SUCCESS`)   |
| `404`| Paiement introuvable                  |

---

### Exemple de réponse

```json
{
  "id": 1,
  "bookingId": 42,
  "amount": 59.90,
  "currency": "EUR",
  "transactionReference": "a3f1c2d4-...",
  "status": "SUCCESS",
  "createdAt": "2025-01-15T14:32:00",
  "updatedAt": "2025-01-15T14:32:00"
}
```

---

## Modèle de données

Table `payments` (PostgreSQL) :

| Colonne                | Type           | Contraintes                    |
|------------------------|----------------|--------------------------------|
| `id`                   | `BIGINT`       | PK, auto-increment             |
| `booking_id`           | `BIGINT`       | NOT NULL                       |
| `amount`               | `NUMERIC(19,2)`| NOT NULL                       |
| `currency`             | `VARCHAR(3)`   | NOT NULL                       |
| `transaction_reference`| `VARCHAR(255)` | NOT NULL, UNIQUE               |
| `status`               | `VARCHAR(20)`  | NOT NULL (`PENDING/SUCCESS/FAILED/REFUNDED`) |
| `idempotency_key`      | `VARCHAR(255)` | NOT NULL, UNIQUE               |
| `created_at`           | `TIMESTAMP`    | NOT NULL, non modifiable       |
| `updated_at`           | `TIMESTAMP`    | NOT NULL                       |

---

## Simulation des paiements

Le service ne se connecte pas à un vrai prestataire de paiement. Le résultat est contrôlé par le champ `simulationResult` de la requête :

| Valeur        | Comportement                                              |
|---------------|-----------------------------------------------------------|
| `SUCCESS`     | Paiement accepté, statut `SUCCESS`                        |
| `FAILED`      | Paiement refusé, statut `FAILED`                          |
| `PENDING`     | Paiement en attente de confirmation, statut `PENDING`     |
| `UNAVAILABLE` | Lève une `PaymentUnavailableException` → HTTP `503`       |

---

## Idempotence

Chaque requête doit porter une `idempotencyKey` unique.

- Si la clé est déjà connue **avec les mêmes paramètres** → retourne le paiement existant sans créer de doublon.
- Si la clé est déjà connue **avec des paramètres différents** → `409 Conflict`.
- Si une réservation a déjà un paiement `SUCCESS` → `409 Conflict`.
- Si une réservation a déjà un paiement `PENDING` → `409 Conflict`.

---

## Gestion des erreurs

Format standard de toutes les réponses d'erreur :

```json
{
  "timestamp": "2025-01-15T14:32:00",
  "status": 404,
  "error": "Not Found",
  "message": "Payment not found: 99",
  "path": "/api/payments/99",
  "details": null
}
```

Les erreurs de validation Bean Validation renseignent le champ `details` avec un objet `{ "champ": "message" }`.

| Exception                    | HTTP  |
|------------------------------|-------|
| `PaymentNotFoundException`   | `404` |
| `DuplicatePaymentException`  | `409` |
| `PaymentUnavailableException`| `503` |
| `InvalidPaymentException`    | `400` |
| Violation Bean Validation    | `400` |

---

## Kafka

Le service publie un événement sur le topic `payment-events` après chaque changement de statut.

**Structure de l'événement :**

```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_SUCCEEDED",
  "paymentId": 1,
  "bookingId": 42,
  "amount": 59.90,
  "currency": "EUR",
  "transactionReference": "a3f1c2d4-...",
  "status": "SUCCESS",
  "timestamp": "2025-01-15T14:32:00Z"
}
```

| `eventType`         | Déclencheur              |
|---------------------|--------------------------|
| `PAYMENT_SUCCEEDED` | Paiement `SUCCESS`       |
| `PAYMENT_FAILED`    | Paiement `FAILED`        |
| `PAYMENT_PENDING`   | Paiement `PENDING`       |
| `PAYMENT_REFUNDED`  | Remboursement `REFUNDED` |

> Kafka est désactivé par défaut (`payment.kafka.enabled: false`). Activer via la variable d'environnement ou le Config Server.

---

## Sécurité

Le service est configuré comme **OAuth2 Resource Server**. Il valide les JWT émis par l'issuer configuré via `JWT_ISSUER_URI`.

> La vérification JWT et les règles de rôles (`USER` / `ADMIN`) sont en cours de finalisation avec le groupe. En attendant, `SecurityConfig` peut être configurée en mode permissif pour les tests locaux.

---

## Lancer le service

### Prérequis

- Java 21
- Maven 3.9+
- PostgreSQL (ou H2 pour les tests)
- Variables d'environnement configurées (voir section dédiée)

### Depuis la racine du projet

```bash
./mvnw -pl services/payment-service -am spring-boot:run
```

### Depuis IntelliJ / Eclipse

Lancer la classe `PaymentServiceApplication`.

---

## Tests

```bash
# Depuis la racine du projet
./mvnw -pl services/payment-service -am test
```

Le projet contient **12 tests JUnit + Mockito** couvrant :

- `PaymentService` : processus de paiement, idempotence, remboursement, cas d'erreur
- `PaymentController` : endpoints REST via MockMvc

---

## Docker

Voir [`DOCKER.md`](./DOCKER.md) pour les commandes complètes.

```bash
# Construire l'image depuis la racine du projet
docker build -f services/payment-service/Dockerfile -t ticketflow/payment-service:latest .

# Lancer le service seul
docker run -p 8085:8085 \
  -e CONFIG_SERVER_URL=http://config-server:8888 \
  -e EUREKA_URL=http://discovery-server:8761/eureka/ \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  -e JWT_ISSUER_URI=<issuer> \
  -e JWT_AUDIENCE=<audience> \
  ticketflow/payment-service:latest

# Lancer la stack complète
cd infra && docker compose up --build
```

---

## Variables d'environnement

| Variable                 | Valeur par défaut                        | Description                                        |
|--------------------------|------------------------------------------|----------------------------------------------------|
| `CONFIG_SERVER_URL`      | `http://localhost:8888`                  | URL du Spring Cloud Config Server                  |
| `EUREKA_URL`             | `http://localhost:8761/eureka/`          | URL du serveur Eureka                              |
| `KAFKA_BOOTSTRAP_SERVERS`| `localhost:9092`                         | Adresse du broker Kafka                            |
| `JWT_ISSUER_URI`         | —                                        | URI de l'émetteur OAuth2/JWT (**obligatoire**)     |
| `JWT_AUDIENCE`           | —                                        | Audience attendue dans les tokens JWT (**obligatoire**) |
