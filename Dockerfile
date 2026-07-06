# ── Stage 1: Build ──────────────────────────────────────────
# Use full JDK to compile and package the app
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# Copy Maven wrapper and pom.xml first (Docker layer caching)
# If pom.xml hasn't changed, this layer is reused — faster builds
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Download dependencies (cached layer if pom.xml unchanged)
RUN ./mvnw dependency:go-offline -q

# Copy source code and build the JAR
COPY src src
RUN ./mvnw package -DskipTests -q

# ── Stage 2: Run ────────────────────────────────────────────
# Use smaller JRE-only image — no compiler needed at runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy only the final JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

# Create storage directories inside the container
RUN mkdir -p storage/templates storage/generated

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
