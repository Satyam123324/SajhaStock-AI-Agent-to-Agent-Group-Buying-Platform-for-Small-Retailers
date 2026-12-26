# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Cache dependencies first
COPY pom.xml .
RUN mvn -q -e -B dependency:go-offline
# Build the application
COPY src ./src
RUN mvn -q -B clean package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
# Non-root user
RUN useradd -r -u 1001 sajha
COPY --from=build /app/target/sajhastock-backend.jar app.jar
EXPOSE 8080
USER sajha
ENTRYPOINT ["java", "-jar", "app.jar"]
