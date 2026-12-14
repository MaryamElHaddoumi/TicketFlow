# Design Document: payment-service-docker

## Overview

This design covers the Docker containerisation of the TicketFlow Payment Service — a Spring Boot 3 / Java 21 microservice (`artifactId: payment-service`) running on port 8085.

The goal is to follow the established `customer-service` containerisation pattern exactly, extending it to accommodate the payment service's additional runtime dependencies: PostgreSQL, Kafka, Eureka, Spring Cloud Config, and an OAuth2/JWT resource server.

### Deliverables

| Deliverable | Path |
|---|---|
| Multi-stage Dockerfile | `services/payment-service/Dockerfile` |
| Build-context filter | `.dockerignore` (repository root) |
| Updated compose file | `infra/docker-compose.yml` |
| Developer documentation | `services/payment-service/DOCKER.md` |

### Design Decisions

**Follow existing pattern exactly.** The `customer-service` Dockerfile is already established and working. Deviating from it without cause would create inconsistency. The only differences for `payment-service` are the module path (`services/payment-service`), the port (`8085`), and the need to filter the plain JAR produced by the Spring Boot Maven Plugin.

**Exclude the plain JAR explicitly.** Spring Boot's repackage goal produces two artifacts: `payment-service-<version>.jar` (the fat/executable JAR) and `payment-service-<version>-plain.jar`. The `customer-service` Dockerfile uses a glob `*.jar` which would be ambiguous if both files were present. For payment-service the COPY instruction must reference `payment-service-*.jar` while explicitly excluding `*-plain.jar` to avoid a "matched more than one file" build failure.

**Single `.dockerignore` at repository root.** The Docker build context is always the repository root (`..` relative to `infra/`). A single root-level `.dockerignore` applies to all builds from that context. Per-service `.dockerignore` files in subdirectories are not effective when the build context is the root; only the root file is read by the Docker daemon.

**Empty strings for JWT defaults rather than fake values.** `JWT_ISSUER_URI` and `JWT_AUDIENCE` have no safe default because they are security-critical. Setting them to `""` causes the application to fail at startup with a clear error message, which is preferable to a container that starts silently with wrong security configuration.

---

## Architecture

The containerisation fits into the existing TicketFlow microservice topology without structural changes. The payment service container sits alongside other services on a shared Docker network, communicating with its dependencies by their container hostnames.

```mermaid
graph TD
    subgraph Docker Network: ticketflow-network
        CS[config-server:8888]
        DS[discovery-server:8761]
        KF[kafka:9092]
        PS[payment-service:8085]
        PG[(postgres)]
    end

    PS -->|CONFIG_SERVER_URL| CS
    PS -->|EUREKA_URL| DS
    PS -->|KAFKA_BOOTSTRAP_SERVERS| KF
    PS -->|JPA datasource| PG
    EXT[External JWT Issuer] -.->|JWT_ISSUER_URI| PS
```

### Build Pipeline

```mermaid
sequenceDiagram
    participant Dev as Developer
    participant Docker as Docker Daemon
    participant Build as Build Stage (maven:3.9-eclipse-temurin-21)
    participant Runtime as Runtime Stage (eclipse-temurin:21-jre)

    Dev->>Docker: docker build (context = repo root)
    Docker->>Build: COPY build context into /workspace
    Build->>Build: mvn -pl services/payment-service -am package -DskipTests
    Build-->>Runtime: COPY fat JAR only → /app/app.jar
    Runtime-->>Docker: EXPOSE 8085, ENTRYPOINT java -jar app.jar
    Docker-->>Dev: Image: ticketflow/payment-service:latest
```

---

## Components and Interfaces

### 1. `services/payment-service/Dockerfile`

A two-stage Dockerfile.

**Build Stage** (`AS build`)
- Base image: `maven:3.9-eclipse-temurin-21`
- Working directory: `/workspace`
- Copies the entire repository root into `/workspace` (build context = repo root)
- Runs: `mvn -B -ntp -pl services/payment-service -am package -DskipTests`
  - `-am` builds all modules that `payment-service` depends on (parent pom, shared libs)
  - `-DskipTests` keeps build times short in CI/CD

**Runtime Stage**
- Base image: `eclipse-temurin:21-jre` (JRE only — no build tools)
- Working directory: `/app`
- Copies only the executable fat JAR, excluding the plain JAR artifact:
  ```
  COPY --from=build /workspace/services/payment-service/target/payment-service-*.jar app.jar
  ```
  The Spring Boot Maven Plugin names the fat JAR `payment-service-<version>.jar` and the plain JAR `payment-service-<version>-plain.jar`. The glob `payment-service-*.jar` matches both. To exclude the plain JAR, the COPY source must be made unambiguous — the recommended approach is to configure the Spring Boot Maven Plugin to output the fat JAR to a predictable name, or to use a shell-form RUN+mv in the runtime stage. The simplest compatible approach (matching the existing pattern) is to rename during the build stage copy:
  ```dockerfile
  RUN mv /workspace/services/payment-service/target/payment-service-*.jar \
         /workspace/services/payment-service/target/app.jar 2>/dev/null || true
  ```
  then copy `/workspace/services/payment-service/target/app.jar` — but this requires a shell in the build image. A cleaner alternative that stays closer to the existing pattern:
  ```dockerfile
  COPY --from=build /workspace/services/payment-service/target/payment-service-*[0-9].jar app.jar
  ```
  The `[0-9]` suffix anchors the glob to end with a digit (the version number), excluding `-plain.jar`. This is the approach used in the implementation.
- Exposes port `8085`
- Entry point: `["java", "-jar", "app.jar"]`

### 2. `.dockerignore` (repository root)

Controls what Docker sends to the daemon as the build context. The existing file already excludes `**/target` and `.git`/`.idea`. It needs to be extended with the additional exclusions specified in Requirement 2.

| Pattern | Excludes |
|---|---|
| `**/target` | All Maven build output directories |
| `.git` | Git history |
| `.idea` | IntelliJ IDEA project files |
| `.vscode` | VS Code workspace files |
| `*.iml` | IntelliJ module files |
| `*.iws` | IntelliJ workspace files |
| `*.ipr` | IntelliJ project files |
| `frontend/` | React frontend source |
| `frontend/node_modules` | Frontend npm packages |
| `frontend_backup/` | Backup frontend source |
| `frontend_backup/node_modules` | Backup frontend npm packages |
| `documentation/` | Database model files |

### 3. `infra/docker-compose.yml` — payment-service entry

The new service entry added alongside the existing `customer-service`:

```yaml
payment-service:
  build:
    context: ..
    dockerfile: services/payment-service/Dockerfile
  container_name: payment-service
  ports:
    - "8085:8085"
  environment:
    CONFIG_SERVER_URL: http://config-server:8888
    EUREKA_URL: http://discovery-server:8761/eureka/
    KAFKA_BOOTSTRAP_SERVERS: kafka:9092
    JWT_ISSUER_URI: ""
    JWT_AUDIENCE: ""
  depends_on:
    - config-server
    - discovery-server
    - kafka
  networks:
    - ticketflow-network
```

**ENV_VAR defaults rationale:**

| Variable | Default | Rationale |
|---|---|---|
| `CONFIG_SERVER_URL` | `http://config-server:8888` | Docker container hostname for config-server |
| `EUREKA_URL` | `http://discovery-server:8761/eureka/` | Docker container hostname for discovery-server |
| `KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` | Docker container hostname for Kafka broker |
| `JWT_ISSUER_URI` | `""` | No safe default; empty string causes clear startup error |
| `JWT_AUDIENCE` | `""` | No safe default; empty string causes clear startup error |

The `customer-service` entry and any other existing services must also be attached to `ticketflow-network`. The network must be declared at the top level:

```yaml
networks:
  ticketflow-network:
    driver: bridge
```

### 4. `services/payment-service/DOCKER.md`

Developer-facing documentation containing:
- Prerequisites (Docker, Java 21, Maven)
- Exact `docker build` command from the repository root
- Exact `docker run` command with all five env vars and port mapping
- Exact `docker compose up --build` command from the `infra/` directory
- Description of each of the five ENV_VARs

---

## Data Models

This feature introduces no application-level data models. The only structured data is the Docker Compose service definition (YAML) and Dockerfile instructions, both described in Components and Interfaces above.

The Spring Boot Maven Plugin produces two JAR artifacts whose naming matters for the COPY instruction:

| Artifact | Name pattern | Copied |
|---|---|---|
| Executable fat JAR | `payment-service-<version>.jar` | ✅ Yes |
| Plain JAR (no repackage) | `payment-service-<version>-plain.jar` | ❌ No |

The glob `payment-service-*[0-9].jar` matches only the fat JAR because the version string ends in a digit, while `-plain.jar` ends in a letter.

---

## Error Handling

### JAR ambiguity during COPY

**Problem:** `COPY *.jar app.jar` fails at build time if more than one `.jar` is present in the target directory.  
**Solution:** Use `payment-service-*[0-9].jar` as the glob pattern so only the fat JAR matches.

### Missing JWT configuration

**Problem:** If `JWT_ISSUER_URI` is blank, Spring Security's OAuth2 resource server will refuse to start. The failure should be obvious.  
**Solution:** Default `JWT_ISSUER_URI` and `JWT_AUDIENCE` to `""`. Spring Boot will throw a startup exception with a message referencing the missing issuer, which is clearer than a silent misconfiguration or a fake URL that accepts all tokens.

### Dependency startup ordering

**Problem:** `payment-service` will fail on startup if `config-server`, `discovery-server`, or `kafka` are not yet reachable.  
**Solution:** `depends_on` in Compose ensures those containers start before `payment-service`. For production or stricter ordering, a health-check-based `depends_on: condition: service_healthy` can be added to individual service entries — that is out of scope for this feature but noted for future hardening.

### Build context size

**Problem:** Sending `node_modules/`, `target/`, `.git/`, and documentation to the Docker daemon wastes time and can cause context-size errors.  
**Solution:** `.dockerignore` excludes all of these (see Component 2).

---

## Testing Strategy

This feature is pure Docker infrastructure (Dockerfile, .dockerignore, docker-compose.yml, documentation). There is no application logic with varying inputs — every deliverable is declarative configuration or static text.

Property-based testing does not apply to this feature. The correct testing approach is:

### Smoke Tests (manual or CI script)

Verify static file content:

| Check | How |
|---|---|
| Dockerfile base images, working dirs, EXPOSE, ENTRYPOINT are correct | `grep` / file inspection |
| `.dockerignore` contains all required exclusion patterns | `grep` / file inspection |
| `docker-compose.yml` contains the `payment-service` entry with correct values | YAML parse + field assertions |
| `DOCKER.md` contains all required commands and env var descriptions | String search |

### Integration Tests (manual)

| Check | How |
|---|---|
| `docker build` completes without error from the repository root | Run `docker build -f services/payment-service/Dockerfile -t ticketflow/payment-service:latest .` |
| Built image contains exactly one JAR at `/app/app.jar` | `docker run --rm ticketflow/payment-service:latest ls /app` |
| `docker compose up --build` starts `payment-service` alongside its dependencies | Run from `infra/` directory, check container logs |
| Container exposes port 8085 and actuator responds | `curl http://localhost:8085/actuator/health` after compose up |

These integration tests are run once per change (not 100 iterations) because Docker build and container startup are deterministic operations against fixed configuration — additional iterations yield no additional assurance.
