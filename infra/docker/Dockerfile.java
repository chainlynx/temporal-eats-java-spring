# Multi-stage build. Accepts MODULE as build arg so one Dockerfile serves
# all three Spring Boot modules (order-api, order-worker, payment-service).
#
# Usage (from repo root):
#   docker build --build-arg MODULE=order-api -f infra/docker/Dockerfile.java -t temporal-eats/order-api .
#
# In docker-compose.yml we set this automatically.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src

# Cache dependencies layer — copy POMs first
COPY pom.xml ./
COPY common/pom.xml common/
COPY order-api/pom.xml order-api/
COPY order-worker/pom.xml order-worker/
COPY payment-service/pom.xml payment-service/

# Prime the dependency cache (best-effort; some modules will be missing sources
# at this point and that's fine)
RUN mvn -q -B -pl common -am dependency:go-offline -DskipTests || true

# Now copy sources
COPY common/src common/src
COPY order-api/src order-api/src
COPY order-worker/src order-worker/src
COPY payment-service/src payment-service/src

ARG MODULE
RUN test -n "$MODULE" || (echo "MODULE build arg is required" && exit 1)

# Build only the requested module and its deps
RUN mvn -q -B -pl ${MODULE} -am package -DskipTests

# Collect the output jar into a known path so the runtime stage can find it
RUN cp ${MODULE}/target/${MODULE}.jar /app.jar

# ---- runtime ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app.jar /app/app.jar

# JVM tuning for small containers
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
