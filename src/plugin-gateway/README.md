# Open-ERP Plugin Data Gateway (Sprint 19 / G3)

Stateless Quarkus service implementing the existing `PluginDataServiceGrpc`
contract (`Ping`, `Execute`, `ExecuteBatch`). It resolves the plugin service
token/mTLS identity, loads the published manifest from PostgreSQL, executes the
validated query descriptor in the tenant plugin schema, and publishes cache
invalidation events after a committed write.

## Runtime contract

| Item | Value |
| :--- | :--- |
| gRPC | `:9091` (`QUARKUS_GRPC_SERVER_PORT`) |
| HTTP/health | `:8089` (`/q/health/ready`, `/q/health/live`) |
| Identity | `x-service-token` (JWT `type=PLUGIN_SERVICE`, `aud=plugin-data`) or mTLS CN role agreement |
| Tenant | From the service token only; query payload tenant ids are rejected by the compiler |
| Database | Shared PostgreSQL catalog + tenant plugin schema (`storage_schema`) |
| Cache invalidation | Redis Pub/Sub `openerp:cache-invalidate` |

## Core cutover / rollback

Core proxies to this service when `openerp.plugin.data.gateway-url` is set
(for example `http://plugin-gateway:9091`). Unset the property to return to the
legacy in-process executor; that is the one-step rollback. Plugin containers can
also be pointed directly at the gateway via
`openerp.plugin.runtime.gateway-url` / `PLUGIN_DATA_GATEWAY_URL`.

## Local build and test

```bash
mvn -f src/plugin-gateway/pom.xml -DskipTests package
mvn -f src/plugin-gateway/pom.xml test
```

Tests require real PostgreSQL (`localhost:5432/openerp_test`) and Redis
(`localhost:6379`). Flyway reuses the Core migrations so the schema is the same
as production; the gateway itself never owns migrations.

## Known limitations

- The descriptor parser/compiler is a copy of Core's validated implementation.
  Extract it into a shared module when the build graph allows the backend to
  depend on it (tracked as follow-up in the Sprint 19 handoff).
- OTel is a Quarkus build-time flag: build the image with
  `--build-arg QUARKUS_OTEL_ENABLED=true` to bake tracing in.
