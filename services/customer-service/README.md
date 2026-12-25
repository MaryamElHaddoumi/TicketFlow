# Customer Service

Microservice de gestion des comptes clients, profils et préférences pour **TicketFlow** (FR-005, FR-006, FR-021, §7.1–§7.2).

| Propriété | Valeur |
|-----------|--------|
| Port | `8081` |
| Base URL | `/api/v1/customers` (alias `/api/customers`) |
| Base de données | PostgreSQL (`ticketflow_customers`, H2 en test) |
| Découverte | Eureka (`discovery-server:8761`) |
| Sécurité | OAuth2 Resource Server JWT (Keycloak) |
| Swagger UI | `http://localhost:8081/swagger-ui.html` (`ROLE_ADMIN`) |

## Endpoints REST

| Méthode | Endpoint | Rôles | Description |
|---------|----------|-------|-------------|
| `POST` | `/` | Public | Création de compte client |
| `GET` | `/me` | `USER`, `CUSTOMER`, `ADMIN` | Profil courant (auto-provisionnement depuis JWT OIDC) |
| `PUT` | `/me` | `USER`, `CUSTOMER`, `ADMIN` | Modifier les champs autorisés (`firstName`, `lastName`, `phone`, `locale`, `newsletterOptIn`) |
| `POST` | `/me/close` | `USER`, `CUSTOMER`, `ADMIN` | Clôture logique du compte (conservation conforme FR-005) |
| `GET` | `/{id}` | Propriétaire ou `ADMIN` | Consulter un client |
| `PUT` | `/{id}` | Propriétaire ou `ADMIN` | Modifier un client |
| `GET` | `/` | `ADMIN` | Lister tous les clients |
| `POST` | `/{id}/close` | `ADMIN` | Clôturer un compte |
| `DELETE` | `/{id}` | `ADMIN` | Supprimer un compte |
| `GET` | `/actuator/health` | Public | Santé du service |
