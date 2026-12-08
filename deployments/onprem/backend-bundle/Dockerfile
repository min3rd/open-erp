# Sprint 20 / FEAT-68 (TASK-590): production on-premise backend bundle.
# Build context: repository root. The build must run first:
#   node scripts/onprem/build-backend-bundle.mjs
#   docker build -f deployments/onprem/backend-bundle/Dockerfile -t openerp-backend-onprem:1.0.0 .
#
# BUG-314: glibc runtime. argon2-jvm ships libargon2.so built against glibc; the
# previous musl (alpine) base loaded the JNA native library incorrectly and the
# JVM SIGSEGV'd on the first password hash. The jammy JRE is the supported base.
#
# No plugin containers, no image builder, no registry and no Docker socket:
# all nine plugins are indexed into this single Quarkus application.
FROM eclipse-temurin:21-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -g 10001 openerp \
    && useradd -u 10001 -g openerp -M -s /usr/sbin/nologin openerp

WORKDIR /app
COPY --chown=openerp:openerp deployments/onprem/backend-bundle/target/quarkus-app/ /app/
COPY --chmod=0755 deployments/onprem/backend-bundle/docker-entrypoint.sh /usr/local/bin/openerp-entrypoint

# Plugin migrations are read from the filesystem by PluginMigrationExecutor.
COPY --chown=openerp:openerp plugins/catalog/migrations/ /opt/openerp/plugin-migrations/catalog/
COPY --chown=openerp:openerp plugins/organization/migrations/ /opt/openerp/plugin-migrations/org-structure/
COPY --chown=openerp:openerp plugins/employee/migrations/ /opt/openerp/plugin-migrations/employee/
COPY --chown=openerp:openerp plugins/form/migrations/ /opt/openerp/plugin-migrations/form/
COPY --chown=openerp:openerp plugins/workflow/migrations/ /opt/openerp/plugin-migrations/workflow/
COPY --chown=openerp:openerp plugins/attendance/migrations/ /opt/openerp/plugin-migrations/attendance/
COPY --chown=openerp:openerp plugins/document-template/migrations/ /opt/openerp/plugin-migrations/document-template/
COPY --chown=openerp:openerp plugins/in-app-notification/migrations/ /opt/openerp/plugin-migrations/in-app-notification/
COPY --chown=openerp:openerp plugins/office-webapp/migrations/ /opt/openerp/plugin-migrations/office-webapp/

# Verified bundle manifest + plugin.json copies (sha256 pinned in the manifest).
COPY --chown=openerp:openerp deployments/onprem/backend-bundle/target/onprem-bundle.json /opt/openerp/onprem-bundle.json
COPY --chown=openerp:openerp deployments/onprem/backend-bundle/target/plugin-manifests/ /opt/openerp/plugin-manifests/

RUN mkdir -p /var/lib/openerp/object-storage /run/openerp \
    && chown -R openerp:openerp /var/lib/openerp
# The entrypoint starts as root only to read 0600 secret mounts, then drops to
# UID 10001 before exec'ing Java. No long-running process stays as root.
USER root

ENV JAVA_OPTS="-Xms256m -Xmx2048m -XX:MaxRAMPercentage=75 -Dquarkus.http.host=0.0.0.0" \
    QUARKUS_HTTP_PORT=8080 \
    QUARKUS_GRPC_SERVER_PORT=9090 \
    OPENERP_BUNDLE_MANIFEST=/opt/openerp/onprem-bundle.json \
    OPENERP_PLUGIN_MANIFESTS_DIR=/opt/openerp/plugin-manifests \
    OPENERP_PLUGIN_MIGRATIONS_DIR=/opt/openerp/plugin-migrations \
    OPENERP_STORAGE_LOCAL_DIR=/var/lib/openerp/object-storage

EXPOSE 8080 9090

HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=6 \
  CMD curl -fsS http://127.0.0.1:8080/q/health/ready >/dev/null || exit 1

ENTRYPOINT ["/usr/local/bin/openerp-entrypoint"]
