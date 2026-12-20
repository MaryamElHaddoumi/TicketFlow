# Notification Service

Microservice de notifications asynchrones multi-canaux pour **TicketFlow** (conforme au cahier des charges FR-014, FR-021, §3.8, §7.3).  
Consomme les événements métier Kafka de manière **idempotente**, respecte les préférences et désabonnements utilisateurs, gère les reprises bornées et route les messages irrécupérables vers des Dead Letter Topics (`.DLT`).

---

## Vue d'ensemble

| Propriété       | Valeur                                         |
|-----------------|------------------------------------------------|
| Port            | `8087`                                         |
| Base URL        | `/api/v1/notifications` (alias `/api/notifications`) |
| Base de données | PostgreSQL (`ticketflow_notifications`)        |
| Découverte      | Eureka (`discovery-server:8761`)               |
| Routage         | API Gateway (port `8080`)                      |
| Swagger UI      | `http://localhost:8087/swagger-ui.html`        |

---

## Canaux (adaptateurs)

| Canal | Comportement |
|-------|--------------|
| `CONSOLE` | Défaut local / CI (aucun secret requis) |
| `EMAIL` | Adaptateur webhook HTTP générique (`NOTIFICATION_EMAIL_WEBHOOK_URL`) ; simulé si désactivé |
| `TELEGRAM` | Adaptateur Bot API Telegram (`TELEGRAM_BOT_TOKEN`) ; simulé si désactivé |

---

## Topics Kafka consommés

| Topic | Factory typée | Événements gérés |
|-------|---------------|------------------|
| `payment-events` | `paymentKafkaListenerContainerFactory` | `PAYMENT_SUCCEEDED`, `PAYMENT_FAILED`, `PAYMENT_PENDING`, `PAYMENT_CANCELLED`, `PAYMENT_REFUNDED` |
| `booking-events` | `domainKafkaListenerContainerFactory` | `BOOKING_CREATED`, `BOOKING_CONFIRMED`, `BOOKING_EXPIRED`, `BOOKING_CANCELLED` |
| `ticket-events` | `domainKafkaListenerContainerFactory` | `TICKET_ISSUED` |
| `event-events` | `domainKafkaListenerContainerFactory` | `EVENT_PUBLISHED`, `EVENT_CLOSED` |
| `notification-requests` | `domainKafkaListenerContainerFactory` | `NOTIFICATION_REQUESTED` |

Les consommateurs utilisent `ErrorHandlingDeserializer` + `JacksonJsonDeserializer` typé (sans exiger de type headers), avec routage `.DLT` via `DefaultErrorHandler` et `DeadLetterPublishingRecoverer`.

---

## Endpoints REST

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| `POST` | `/` | Envoyer une notification (idempotente via `deduplicationKey`/`eventId`) |
| `GET` | `/` | Lister les notifications (filtres `userId`, `status`, `eventType`) |
| `GET` | `/stats` | Compteurs opérationnels (`total`, `sent`, `failed`, `skippedPreference`, `deadLetter`, `pending`) |
| `GET` | `/{id}` | Détail d'une notification |
| `POST` | `/{id}/retry` | Relancer une notification `FAILED` ou `DEAD_LETTER` |
| `GET` | `/preferences/{userId}` | Consulter les préférences d'un utilisateur |
| `PUT` | `/preferences/{userId}` | Créer/mettre à jour les préférences |
| `POST` | `/preferences/{userId}/unsubscribe` | Désabonner des notifications informatives et marketing |
| `GET` | `/actuator/health` | Santé du service |

---

## Tests

```bash
./mvnw -pl services/notification-service test
```

Suite actuelle : **14 tests unitaires** (`NotificationServiceTest`, `NotificationPreferenceServiceTest`, `PaymentEventListenerTest`, `DomainEventListenerTest`).
