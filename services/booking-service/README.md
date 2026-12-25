# Booking Service — TicketFlow

Microservice de gestion des réservations de billets pour la plateforme TicketFlow.

---

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Architecture](#architecture)
- [Statuts de réservation](#statuts-de-réservation)
- [API REST](#api-rest)
- [Configuration](#configuration)
- [Démarrage](#démarrage)
- [Tests](#tests)
- [Docker](#docker)
- [Dépendances externes](#dépendances-externes)

---

## Fonctionnalités

| Fonctionnalité | Statut |
|---|---|
| Persistance PostgreSQL avec Spring Data JPA | ✅ |
| CRUD réservations (créer, lire, modifier, annuler, supprimer) | ✅ |
| Validation des données (`@Valid`, `@NotNull`, `@Positive`) | ✅ |
| Vérification client via OpenFeign (customer-service) | ✅ |
| Vérification événement via OpenFeign (event-service) | ✅ |
| Vérification disponibilité des places (comptage local) | ✅ |
| Prévention de la surréservation (verrou pessimiste JPA) | ✅ |
| Calcul automatique du prix total | ✅ |
| Gestion des 5 statuts (PENDING_PAYMENT, CONFIRMED, PAYMENT_FAILED, EXPIRED, CANCELLED) | ✅ |
| Intégration payment-service (PaymentClient Feign + fallback) | ✅ |
| Confirmation uniquement après paiement réussi | ✅ |
| Expiration automatique des réservations non payées (scheduler) | ✅ |
| Libération des places après annulation/expiration (compensation) | ✅ (log) |
| Gestion de l'idempotence (clé unique) | ✅ |
| Circuit Breaker Resilience4J (event, customer, payment) | ✅ |
| Swagger / OpenAPI 3 | ✅ |
| Gestion des exceptions centralisée | ✅ |
| Tests unitaires (BookingService, 14 cas) | ✅ |
| Tests d'intégration contrôleur (MockMvc, 12 cas) | ✅ |
| Tests d'intégration repository (H2, 5 cas) | ✅ |
| Dockerfile multi-stage | ✅ |
| README | ✅ |

---

## Architecture

```
booking-service/
├── client/
│   ├── CustomerClient.java       # Feign → customer-service
│   ├── EventClient.java          # Feign → event-service
│   ├── PaymentClient.java        # Feign → payment-service
│   └── PaymentClientFallback.java
├── config/
│   ├── BookingProperties.java
│   ├── EventServiceCircuitBreakerConfig.java
│   ├── EventServiceResilienceProperties.java
│   └── OpenApiConfig.java
├── controller/
│   └── BookingController.java
├── dto/
│   ├── BookingRequest.java
│   ├── BookingResponse.java
│   ├── CustomerResponse.java
│   ├── EventResponse.java
│   ├── PaymentRequest.java
│   └── PaymentResponse.java
├── entity/
│   ├── Booking.java              # Entité JPA
│   └── BookingStatus.java        # Enum 5 statuts
├── exception/
│   ├── BookingNotFoundException.java
│   ├── BookingNotModifiableException.java
│   ├── DuplicateBookingException.java
│   └── InsufficientSeatsException.java
├── repository/
│   └── BookingRepository.java    # JpaRepository + requêtes custom
├── scheduler/
│   └── BookingExpirationScheduler.java
├── service/
│   └── BookingService.java
├── BookingServiceApplication.java
└── GlobalExceptionHandler.java
```

---

## Statuts de réservation

```
createBooking()
     │
     ▼
PENDING_PAYMENT ──[initiatePayment SUCCESS]──► CONFIRMED
     │
     ├──[initiatePayment FAILED]──────────────► PAYMENT_FAILED
     │
     ├──[scheduler / délai dépassé]───────────► EXPIRED
     │
     └──[cancelBooking]────────────────────────► CANCELLED
```

- Les places sont libérées à la transition vers CANCELLED, EXPIRED ou PAYMENT_FAILED.
- Une réservation CONFIRMED ne peut plus être modifiée ni annulée via ce service.

---

## API REST

| Méthode | Endpoint | Description |
|---|---|---|
| `POST` | `/api/bookings` | Créer une réservation |
| `GET` | `/api/bookings` | Lister toutes les réservations |
| `GET` | `/api/bookings/{id}` | Obtenir une réservation |
| `GET` | `/api/bookings/customer/{customerId}` | Réservations d'un client |
| `PUT` | `/api/bookings/{id}` | Modifier (PENDING_PAYMENT seulement) |
| `PATCH` | `/api/bookings/{id}/pay?paymentMethod=CARD` | Initier le paiement |
| `PATCH` | `/api/bookings/{id}/confirm` | Confirmer manuellement |
| `PATCH` | `/api/bookings/{id}/cancel` | Annuler |
| `DELETE` | `/api/bookings/{id}` | Supprimer |

Swagger UI : [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html)

### Exemple — Créer une réservation

```bash
curl -X POST http://localhost:8084/api/bookings \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": 1,
    "eventId": 1,
    "quantity": 2,
    "idempotencyKey": "uuid-optionnel-123"
  }'
```

### Exemple — Payer

```bash
curl -X PATCH "http://localhost:8084/api/bookings/1/pay?paymentMethod=CARD"
```

---

## Configuration

Variables d'environnement :

| Variable | Défaut | Description |
|---|---|---|
| `DB_HOST` | `localhost` | Hôte PostgreSQL |
| `DB_PORT` | `5432` | Port PostgreSQL |
| `DB_NAME` | `booking_db` | Nom de la base |
| `DB_USER` | `postgres` | Utilisateur |
| `DB_PASSWORD` | `postgres` | Mot de passe |
| `EUREKA_HOST` | `localhost` | Hôte Eureka |

Paramètre métier :

```yaml
booking:
  expiration-minutes: 15        # délai avant expiration (défaut: 15 min)
  expiration-check-delay: 60000 # fréquence scheduler en ms (défaut: 60s)
```

---

## Démarrage

### Prérequis

- Java 21
- Maven 3.9+
- PostgreSQL (ou Docker)

### Base de données

```sql
CREATE DATABASE booking_db;
```

### Lancer le service

```bash
cd services/booking-service

# Avec Maven
mvn spring-boot:run

# Avec variables d'environnement
DB_HOST=localhost DB_PASSWORD=secret mvn spring-boot:run
```

---

## Tests

```bash
cd services/booking-service

# Tous les tests
mvn test

# Tests unitaires uniquement
mvn test -Dtest="BookingServiceTest"

# Tests contrôleur
mvn test -Dtest="BookingControllerTest"

# Tests repository
mvn test -Dtest="BookingRepositoryTest"
```

Les tests utilisent H2 en mémoire (profil `test`) — aucune base PostgreSQL nécessaire.

---

## Docker

```bash
# Depuis la racine du projet
docker build -f services/booking-service/Dockerfile -t booking-service:latest .

docker run -p 8084:8084 \
  -e DB_HOST=host.docker.internal \
  -e DB_PASSWORD=postgres \
  -e EUREKA_HOST=host.docker.internal \
  booking-service:latest
```

---

## Dépendances externes

### ⚠️ event-service — champs manquants

Le `EventResponse` retourné par event-service expose actuellement uniquement `{ "id": Long }`.

Le booking-service attend aussi : `price`, `availableTickets`, `totalTickets`.

**Impact** :
- Si `price` est null → le prix total calculé sera `0.00` (comportement dégradé signalé dans les logs).
- Si `availableTickets` est null → la vérification de disponibilité est désactivée (aucun blocage).

**Action requise** : l'équipe event-service doit enrichir son `EventResponse` et exposer ces champs.

---

### ⚠️ event-service — libération des places

Le booking-service appelle `releaseSeatsCompensation()` lors d'une annulation, expiration ou échec de paiement. Actuellement, cet appel est **loggé uniquement** car event-service n'expose pas encore d'endpoint de libération.

**Action requise** : event-service doit exposer `PUT /api/events/{id}/release-seats?quantity={n}` ou équivalent.

---

### ⚠️ payment-service — non implémenté

Le `PaymentClient` est prêt et respecte le contrat déduit du schéma SQL :

```
POST /api/payments
Request  : { bookingId, amount, paymentMethod }
Response : { id, bookingId, amount, paymentMethod, status, createdAt }
status   : "SUCCESS" | "FAILED" | "PENDING"
```

Tant que payment-service n'est pas déployé dans Eureka, le circuit-breaker active le fallback : la réservation reste `PENDING_PAYMENT`.

**Action requise** : l'équipe payment-service doit implémenter ce contrat et s'enregistrer sous le nom Eureka `payment-service`.
