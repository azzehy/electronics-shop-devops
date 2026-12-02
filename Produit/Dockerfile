# syntax=docker/dockerfile:1
# Same Dockerfile for every Spring Boot service of the shop.

# ---------- Stage 1: build the jar ----------
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app

# Copy only the pom first: dependencies are re-downloaded only when pom.xml changes
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

# Now copy the source code and build
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests \
 && cp target/*.jar app.jar

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Never run as root inside the container
RUN addgroup -S app && adduser -S app -G app
USER app

COPY --from=build /app/app.jar app.jar

# Let the JVM size its memory from the container limit
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
