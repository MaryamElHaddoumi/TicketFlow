# ── Étape 1 : Build ──────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

# Copier le pom parent et le pom du module
COPY pom.xml /workspace/pom.xml
COPY services/booking-service/pom.xml /workspace/services/booking-service/pom.xml

# Résoudre les dépendances en cache
RUN mvn -f /workspace/services/booking-service/pom.xml \
    dependency:go-offline -B 2>/dev/null || true

# Copier les sources
COPY services/booking-service/src /workspace/services/booking-service/src

# Build sans tests (les tests tournent en CI séparément)
RUN mvn -f /workspace/services/booking-service/pom.xml \
    package -DskipTests -B

# ── Étape 2 : Image finale ────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Utilisateur non-root pour la sécurité
RUN addgroup -S booking && adduser -S booking -G booking
USER booking

COPY --from=builder \
    /workspace/services/booking-service/target/booking-service-*.jar \
    app.jar

EXPOSE 8084

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
    CMD wget -qO- http://localhost:8084/actuator/health || exit 1

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-jar", "app.jar"]
