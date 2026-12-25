FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

# 1. Copier les POMs uniquement → couche cache Maven séparée
COPY pom.xml                                   /workspace/pom.xml
COPY services/booking-service/pom.xml          /workspace/services/booking-service/pom.xml

COPY services/booking-service/src /workspace/services/booking-service/src

# 4. Compiler et packager (sans tests — les tests tournent en CI)
RUN mvn -f /workspace/services/booking-service/pom.xml \
        package -DskipTests -B -q

# ══════════════════════════════════════════════════════════════════════════════
# Étape 2 — Image finale
# ══════════════════════════════════════════════════════════════════════════════
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Utilisateur non-root
RUN addgroup -S booking && adduser -S booking -G booking
USER booking

# Copier le JAR depuis le builder
COPY --from=builder \
     /workspace/services/booking-service/target/booking-service-*.jar \
     app.jar

EXPOSE 8084

# Healthcheck via Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8084/actuator/health || exit 1

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]

# Variables d'environnement avec valeurs par défaut documentées
ENV SPRING_PROFILES_ACTIVE=secure,postgres \
    DB_HOST=postgres-bookings \
    DB_PORT=5432 \
    DB_NAME=ticketflow_bookings \
    DB_USER=ticketflow \
    EUREKA_URL=http://discovery-server:8761/eureka/ \
    KEYCLOAK_ISSUER=http://localhost:8190/realms/ticketflow \
    SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWKSETURI=http://keycloak:8080/realms/ticketflow/protocol/openid-connect/certs \
    KAFKA_ENABLED=true \
    KAFKA_BOOTSTRAP_SERVERS=kafka:9092
