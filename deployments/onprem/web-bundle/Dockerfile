# Sprint 20 / FEAT-68 (TASK-590): on-premise web shell. The shell loads plugin
# UIs by key from /api/v1/plugins/runtime/<key>/...; the backend bundle serves
# the static assets under META-INF/plugin-ui/<key>/.
# Build context: repository root, after `npm --prefix src/frontend/web run build`.
FROM nginxinc/nginx-unprivileged:1.27-alpine

COPY deployments/onprem/web-bundle/nginx.conf /etc/nginx/conf.d/default.conf
COPY src/frontend/web/dist/web/browser/ /usr/share/nginx/html/

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=15s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/healthz >/dev/null || exit 1
