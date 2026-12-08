# SaaS plugin-container image: office-webapp (plugin key `office-webapp`).
# Multi-stage: Angular UI -> Quarkus fast-jar -> JRE 21 runtime, non-root.
FROM node:22-alpine AS ui
WORKDIR /app
COPY src/frontend/web/package.json src/frontend/web/package-lock.json ./src/frontend/web/
RUN cd src/frontend/web && npm ci
COPY src/frontend/web ./src/frontend/web
COPY src/frontend/shared ./src/frontend/shared
COPY plugins/office-webapp/web ./plugins/office-webapp/web
RUN ln -s /app/src/frontend/web/node_modules /app/node_modules \
    && ln -s /app/src/frontend/web/node_modules /app/plugins/office-webapp/web/node_modules
RUN cd src/frontend/web && npx ng build office-webapp-plugin

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY plugins/pom.xml .
COPY plugins/sdk/pom.xml sdk/pom.xml
COPY plugins/catalog/pom.xml catalog/pom.xml
COPY plugins/in-app-notification/pom.xml in-app-notification/pom.xml
COPY plugins/organization/pom.xml organization/pom.xml
COPY plugins/employee/pom.xml employee/pom.xml
COPY plugins/form/pom.xml form/pom.xml
COPY plugins/workflow/pom.xml workflow/pom.xml
COPY plugins/attendance/pom.xml attendance/pom.xml
COPY plugins/office-webapp/pom.xml office-webapp/pom.xml
COPY plugins/document-template/pom.xml document-template/pom.xml
RUN mvn -q -B -pl office-webapp -am dependency:go-offline || true
COPY plugins/sdk/src/ sdk/src/
COPY plugins/office-webapp/src/ office-webapp/src/
COPY --from=ui /app/plugins/office-webapp/src/main/resources/META-INF/resources/ office-webapp/src/main/resources/META-INF/resources/
RUN mvn -q -B -pl office-webapp -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache fontconfig ttf-dejavu \
    && addgroup -S openerp && adduser -S openerp -G openerp
COPY --from=build --chown=openerp:openerp /build/office-webapp/target/quarkus-app/ /app/
USER openerp
# Runtime injection (compose/runtime gateway): PLUGIN_DATA_GATEWAY_URL,
# PLUGIN_DATA_TLS_CA, PLUGIN_DATA_TLS_CERT, PLUGIN_DATA_TLS_KEY,
# QUARKUS_REDIS_HOSTS, PLUGIN_FANOUT_TOKEN. No secrets or URLs are baked in.
ENV PLUGIN_KEY=office-webapp \
    PLUGIN_SCOPE=tenant \
    QUARKUS_HTTP_PORT=8080 \
    JAVA_OPTS="-Dquarkus.http.host=0.0.0.0"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/q/health/ready >/dev/null || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/quarkus-run.jar"]
