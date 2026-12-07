# Multi-stage build for the stateless Plugin Data Gateway (Sprint 19 / G3).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
# OTel is a build-time Quarkus flag; pass --build-arg QUARKUS_OTEL_ENABLED=true
# to bake tracing into the image (runtime env alone cannot enable it).
ARG QUARKUS_OTEL_ENABLED=false
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests -Dquarkus.otel.enabled=${QUARKUS_OTEL_ENABLED} package

FROM eclipse-temurin:21-jre
RUN groupadd -r openerp && useradd -r -g openerp openerp
WORKDIR /app
COPY --from=build --chown=999:999 /workspace/target/quarkus-app /app
# Numeric UID is required for Kubernetes runAsNonRoot verification; a named
# user such as "openerp" makes kubelet reject the container.
USER 999:999
EXPOSE 8089 9091
ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
