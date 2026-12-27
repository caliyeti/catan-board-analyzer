# Stage 1: Build the Spring Boot fat JAR with JDK 21
FROM eclipse-temurin:25-jdk-alpine AS builder

WORKDIR /workspace

# Copy Gradle wrapper and build definitions first for better layer caching
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle

RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew --version --no-daemon

# Copy application source and build runnable app.jar
COPY src ./src

RUN ./gradlew bootJar --no-daemon -x test

# Stage 2: Slim non-root JRE 21 runtime image (optimized for Cloud Run)
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

COPY --from=builder /workspace/build/libs/app.jar /app/app.jar

USER appuser

ENV SPRING_PROFILES_ACTIVE=prod \
    PORT=8080 \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC"

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
