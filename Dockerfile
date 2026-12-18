# --- Stage 1: Build the application ---
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Copy pom.xml and download dependencies first (caches layer for faster builds)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and package the JAR
COPY src ./src
RUN mvn clean package -DskipTests

# --- Stage 2: Create lightweight runtime image ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Run as a non-root user for EKS security best practices
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copy the built JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

# Expose port (informational; Kubernetes Deployment controls actual port)
EXPOSE 8080

# Run the JAR (container-aware JVM memory settings)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
