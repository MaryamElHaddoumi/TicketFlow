# Requirements Document

## Introduction

This feature adds Docker containerisation support for the TicketFlow Payment Service. The Payment Service is a Spring Boot 3 / Java 21 microservice running on port 8085. It connects to a PostgreSQL database, a Config Server, a Eureka Discovery Server, a Kafka broker, and an OAuth2/JWT issuer.

The deliverables are:
- A multi-stage `Dockerfile` located at `services/payment-service/Dockerfile` (consistent with the existing `customer-service` pattern).
- A `.dockerignore` located at `services/payment-service/.dockerignore` to minimise the build context.
- An updated `infra/docker-compose.yml` that adds a `payment-service` entry.
- Developer documentation covering build, run, and configuration steps.

## Glossary

- **Payment_Service**: The Spring Boot microservice with `artifactId: payment-service`, running on port 8085.
- **Dockerfile**: The multi-stage Docker build file for the Payment_Service.
- **Dockerignore**: The `.dockerignore` file that excludes unnecessary files from the Docker build context.
- **Compose_File**: The file `infra/docker-compose.yml` that orchestrates all TicketFlow services.
- **Build_Stage**: The first stage of the multi-stage Dockerfile, using `maven:3.9-eclipse-temurin-21`, that compiles and packages the JAR.
- **Runtime_Stage**: The second stage of the multi-stage Dockerfile, using `eclipse-temurin:21-jre`, that runs the packaged JAR.
- **Build_Context**: The Docker build context, set to the repository root (`..` relative to `infra/`), consistent with the existing `customer-service` setup.
- **ENV_VAR**: A runtime environment variable injected into the container.
- **Config_Server**: The Spring Cloud Config Server reachable via `CONFIG_SERVER_URL`.
- **Eureka_Server**: The Netflix Eureka discovery server reachable via `EUREKA_URL`.
- **Kafka_Broker**: The Apache Kafka broker reachable via `KAFKA_BOOTSTRAP_SERVERS`.
- **JWT_Provider**: The OAuth2/JWT issuer reachable via `JWT_ISSUER_URI`, with audience `JWT_AUDIENCE`.

---

## Requirements

### Requirement 1: Multi-Stage Dockerfile

**User Story:** As a DevOps engineer, I want a multi-stage Dockerfile for the Payment Service, so that I can produce a lean, reproducible production image without shipping build tools.

#### Acceptance Criteria

1. THE Dockerfile SHALL use `maven:3.9-eclipse-temurin-21` as the Build_Stage base image, labelled `AS build`.
2. THE Dockerfile SHALL use `eclipse-temurin:21-jre` as the Runtime_Stage base image.
3. WHEN the Build_Stage executes, THE Dockerfile SHALL set the working directory to `/workspace`, copy the entire Build_Context into `/workspace`, and run `mvn -B -ntp -pl services/payment-service -am package -DskipTests` to produce the fat JAR. The Docker build command MUST be issued from the repository root so that the `services/payment-service` module path resolves correctly.
4. WHEN the Runtime_Stage executes, THE Dockerfile SHALL copy exactly the file `/workspace/services/payment-service/target/payment-service-*.jar` (excluding any `*-plain.jar` artifact) from the Build_Stage into `/app/app.jar`. If the Spring Boot repackage plugin produces both a fat JAR and a plain JAR, the `COPY` instruction SHALL reference the fat JAR by its exact name pattern to avoid ambiguity.
5. THE Dockerfile SHALL set the working directory to `/app` in the Runtime_Stage.
6. THE Dockerfile SHALL expose port `8085`.
7. THE Dockerfile SHALL define the container entry point as `["java", "-jar", "app.jar"]`.
8. THE Dockerfile SHALL be located at `services/payment-service/Dockerfile` relative to the repository root.

---

### Requirement 2: Build Context Optimisation via .dockerignore

**User Story:** As a DevOps engineer, I want a `.dockerignore` file for the Payment Service, so that irrelevant files are excluded from the Docker build context, reducing build time and image size.

#### Acceptance Criteria

1. THE Dockerignore SHALL exclude all `target/` directories using the pattern `**/target`.
2. THE Dockerignore SHALL exclude the `.git` directory.
3. THE Dockerignore SHALL exclude IDE configuration directories and artifact files (`.idea`, `.vscode`, `*.iml`, `*.iws`, `*.ipr`).
4. THE Dockerignore SHALL exclude frontend source directories (`frontend/`, `frontend_backup/`) and their `node_modules/` subdirectories (`frontend/node_modules`, `frontend_backup/node_modules`).
5. THE Dockerignore SHALL exclude documentation files (`documentation/`).
6. THE Dockerignore SHALL be located at the repository root (`.dockerignore`) so it is effective when the Docker build context is the repository root, consistent with the existing project pattern.

---

### Requirement 3: Docker Compose Integration

**User Story:** As a developer, I want the Payment Service declared in `infra/docker-compose.yml`, so that I can start the entire TicketFlow stack with a single `docker compose up` command.

#### Acceptance Criteria

1. THE Compose_File SHALL declare a `payment-service` service entry.
2. THE Compose_File `payment-service` entry SHALL set the build `context` to `..` (repository root) and `dockerfile` to `services/payment-service/Dockerfile`, consistent with the `customer-service` entry.
3. THE Compose_File `payment-service` entry SHALL set `container_name` to `payment-service`.
4. THE Compose_File `payment-service` entry SHALL map host port `8085` to container port `8085`.
5. THE Compose_File `payment-service` entry SHALL declare the five required ENV_VAR keys: `CONFIG_SERVER_URL`, `EUREKA_URL`, `KAFKA_BOOTSTRAP_SERVERS`, `JWT_ISSUER_URI`, and `JWT_AUDIENCE`.
6. IF an ENV_VAR value is not supplied by the operator, THEN THE Compose_File SHALL provide a Docker-network-correct default value that overrides the `localhost`-based defaults in `application.yaml`: `http://config-server:8888` for `CONFIG_SERVER_URL`, `http://discovery-server:8761/eureka/` for `EUREKA_URL`, and `kafka:9092` for `KAFKA_BOOTSTRAP_SERVERS`.
7. IF `JWT_ISSUER_URI` or `JWT_AUDIENCE` have no safe default, THEN THE Compose_File SHALL set those variables to `""` so the container starts and fails with a clear startup error rather than a silent misconfiguration.
8. THE Compose_File `payment-service` entry SHALL declare `depends_on` on the `config-server`, `discovery-server`, and `kafka` services, and SHALL be a member of the shared Docker network, so that the Docker-network hostnames in criterion 6 resolve correctly.

---

### Requirement 4: Developer Documentation

**User Story:** As a developer, I want written instructions for building and running the Payment Service container, so that I can get started without prior Docker knowledge of this project.

#### Acceptance Criteria

1. THE documentation SHALL provide the exact `docker build` command issued from the repository root, specifying `-f services/payment-service/Dockerfile` and the required image tag `ticketflow/payment-service:latest`.
2. THE documentation SHALL provide the exact `docker run` command to start the container, including all five ENV_VARs (`CONFIG_SERVER_URL`, `KAFKA_BOOTSTRAP_SERVERS`, `JWT_ISSUER_URI`, `JWT_AUDIENCE`, `EUREKA_URL`) and the port mapping `-p 8085:8085`.
3. THE documentation SHALL provide the `docker compose up --build` command to start all services defined in `infra/docker-compose.yml` from the `infra/` directory.
4. THE documentation SHALL describe the purpose of each of the five ENV_VARs: `CONFIG_SERVER_URL` (Spring Cloud Config Server URL), `EUREKA_URL` (Eureka discovery server URL), `KAFKA_BOOTSTRAP_SERVERS` (Kafka broker address), `JWT_ISSUER_URI` (OAuth2/JWT token issuer), and `JWT_AUDIENCE` (expected JWT audience claim).
5. THE documentation SHALL be located at `services/payment-service/DOCKER.md` relative to the repository root.
