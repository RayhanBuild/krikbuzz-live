
# Build stage
FROM maven:3.9.11-eclipse-temurin-21 AS builder

WORKDIR /app

COPY settings.xml .
COPY pom.xml .
COPY src ./src

# Build using Google Maven Central mirror
RUN mvn -s settings.xml -B clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
