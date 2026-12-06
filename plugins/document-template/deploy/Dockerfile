# UI bundle is built inside the image so local/CI output matches the deployed
# plugin container instead of relying on a host `ng build`.
FROM node:22-alpine AS ui
WORKDIR /app
COPY src/frontend/web/package.json src/frontend/web/package-lock.json ./src/frontend/web/
RUN cd src/frontend/web && npm ci
COPY src/frontend/web ./src/frontend/web
COPY src/frontend/shared ./src/frontend/shared
COPY plugins/document-template/web ./plugins/document-template/web
RUN ln -s /app/src/frontend/web/node_modules /app/node_modules
RUN ln -s /app/src/frontend/web/node_modules /app/plugins/document-template/web/node_modules
RUN cd src/frontend/web && npx ng build document-template-plugin

# Shared plugin SDK + document-template plugin backend.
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
RUN mvn -q -B -pl document-template -am dependency:go-offline || true
COPY plugins/sdk/src/ sdk/src/
COPY plugins/document-template/src/ document-template/src/
COPY --from=ui /app/plugins/document-template/src/main/resources/META-INF/resources/ document-template/src/main/resources/META-INF/resources/
RUN mvn -q -B -pl document-template -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache fontconfig ttf-dejavu && addgroup -S openerp && adduser -S openerp -G openerp
COPY --from=build --chown=openerp:openerp /build/document-template/target/quarkus-app/lib/ /app/lib/
COPY --from=build --chown=openerp:openerp /build/document-template/target/quarkus-app/*.jar /app/
COPY --from=build --chown=openerp:openerp /build/document-template/target/quarkus-app/app/ /app/app/
COPY --from=build --chown=openerp:openerp /build/document-template/target/quarkus-app/quarkus/ /app/quarkus/
RUN mkdir -p /app/data/document-template-files && chown -R openerp:openerp /app/data
USER openerp
EXPOSE 8080
ENV JAVA_OPTS="-Dquarkus.http.host=0.0.0.0" \
    DOCTPL_STORAGE_DIR=/app/data/document-template-files \
    DOCTPL_PDF_FALLBACK_FONT_PATH=/usr/share/fonts/dejavu/DejaVuSans.ttf
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/quarkus-run.jar"]
