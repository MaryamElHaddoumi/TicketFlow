# Payment Service — Docker Guide

## Prerequisites

- [Docker](https://docs.docker.com/get-docker/) (Docker Engine 20.10+ or Docker Desktop)
- Java 21 (required only if building outside Docker)
- Maven 3.9+ (required only if building outside Docker)

---

## Build the Image

Run the following command from the **repository root**:

```bash
docker build -f services/payment-service/Dockerfile -t ticketflow/payment-service:latest .
```

---

## Run the Container

```bash
docker run -p 8085:8085 \
  -e CONFIG_SERVER_URL=http://config-server:8888 \
  -e EUREKA_URL=http://discovery-server:8761/eureka/ \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  -e JWT_ISSUER_URI=<your-issuer-uri> \
  -e JWT_AUDIENCE=<your-audience> \
  ticketflow/payment-service:latest
```

Replace `<your-issuer-uri>` and `<your-audience>` with the values from your OAuth2/JWT provider. All five environment variables are required — the container will fail at startup with a clear error if the JWT variables are missing.

---

## Run the Full Stack with Docker Compose

Navigate to the `infra/` directory and run:

```bash
docker compose up --build
```

This starts the Payment Service alongside all TicketFlow services (Config Server, Discovery Server, Kafka, etc.).

---

## Environment Variables

| Variable | Purpose |
|---|---|
| `CONFIG_SERVER_URL` | URL of the Spring Cloud Config Server. The service fetches its externalized configuration from this endpoint at startup. |
| `EUREKA_URL` | URL of the Eureka service discovery server. The service registers itself here and uses it to locate other services. |
| `KAFKA_BOOTSTRAP_SERVERS` | Address of the Kafka broker (host:port). Used for publishing and consuming payment-related events. |
| `JWT_ISSUER_URI` | OAuth2/JWT token issuer URI. Spring Security validates incoming JWTs against this issuer. Must match the `iss` claim in tokens. |
| `JWT_AUDIENCE` | Expected audience claim in incoming JWTs. Spring Security rejects tokens whose `aud` claim does not match this value. |
