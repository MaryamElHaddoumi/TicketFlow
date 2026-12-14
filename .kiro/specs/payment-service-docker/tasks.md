# Implementation Tasks: payment-service-docker

## Task List

- [x] 1. Create the multi-stage Dockerfile
  - Create `services/payment-service/Dockerfile` with two stages.
  - **Build stage** (`AS build`): base image `maven:3.9-eclipse-temurin-21`, working directory `/workspace`, copy the entire build context into `/workspace`, run `mvn -B -ntp -pl services/payment-service -am package -DskipTests`.
  - **Runtime stage**: base image `eclipse-temurin:21-jre`, working directory `/app`, copy the fat JAR using the glob `payment-service-*[0-9].jar` from the build stage as `/app/app.jar` (the `[0-9]` suffix excludes the `-plain.jar` artifact), expose port `8085`, entry point `["java", "-jar", "app.jar"]`.
  - _Requires_: Req 1.1 – 1.8

- [x] 2. Update the root `.dockerignore`
  - The file at `.dockerignore` already excludes `**/target`, `.git`, and `.idea`. Extend it with the patterns that are still missing:
    - `.vscode`
    - `*.iml`, `*.iws`, `*.ipr`
    - `frontend/`, `frontend/node_modules`
    - `frontend_backup/`, `frontend_backup/node_modules`
    - `documentation/`
  - Do **not** create a per-service `.dockerignore`; only the root file is effective when the build context is the repository root.
  - _Requires_: Req 2.1 – 2.6

- [x] 3. Add the `payment-service` entry to `infra/docker-compose.yml`
  - Append the `payment-service` service block to `infra/docker-compose.yml`.
  - Set `build.context` to `..` and `build.dockerfile` to `services/payment-service/Dockerfile`.
  - Set `container_name: payment-service`.
  - Map host port `8085` to container port `8085`.
  - Declare all five environment variables with their defaults:
    - `CONFIG_SERVER_URL: http://config-server:8888`
    - `EUREKA_URL: http://discovery-server:8761/eureka/`
    - `KAFKA_BOOTSTRAP_SERVERS: kafka:9092`
    - `JWT_ISSUER_URI: ""`
    - `JWT_AUDIENCE: ""`
  - Add `depends_on: [config-server, discovery-server, kafka]`.
  - Add `networks: [ticketflow-network]`.
  - Declare the top-level `networks` block with `ticketflow-network: driver: bridge` if it is not already present. Also add `networks: [ticketflow-network]` to the existing `customer-service` entry so it shares the same network.
  - _Requires_: Req 3.1 – 3.8

- [x] 4. Create developer documentation at `services/payment-service/DOCKER.md`
  - Write a Markdown file that covers:
    - Prerequisites (Docker, Java 21, Maven).
    - The exact `docker build` command run from the repository root: `docker build -f services/payment-service/Dockerfile -t ticketflow/payment-service:latest .`
    - The exact `docker run` command with all five env vars (`-e CONFIG_SERVER_URL=...`, `-e EUREKA_URL=...`, `-e KAFKA_BOOTSTRAP_SERVERS=...`, `-e JWT_ISSUER_URI=...`, `-e JWT_AUDIENCE=...`) and port mapping `-p 8085:8085`.
    - The `docker compose up --build` command issued from the `infra/` directory.
    - A table or list describing the purpose of each of the five ENV_VARs.
  - _Requires_: Req 4.1 – 4.5
