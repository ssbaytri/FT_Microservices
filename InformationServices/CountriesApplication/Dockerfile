# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
# Cache dependencies first so rebuilds are fast
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# ---- Runtime stage ----
FROM ghcr.io/graalvm/jdk-community:25i6
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Port is assigned at runtime (server.port=0); discovery is done via Eureka
ENTRYPOINT ["java", "-jar", "app.jar"]
