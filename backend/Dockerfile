# Build stage
FROM maven:3.9.11-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .
COPY src ./src

# Retry Maven downloads if Maven Central is temporarily rate-limited
RUN for attempt in 1 2 3 4 5; do \
      mvn -B -U clean package -DskipTests && break; \
      if [ "$attempt" -eq 5 ]; then exit 1; fi; \
      echo "Maven download failed. Retrying in $((attempt * 15)) seconds..."; \
      sleep $((attempt * 15)); \
    done

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]