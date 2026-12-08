# Thiết Kế Kiến Trúc — Plugin In-Process Runtime cho `SINGLE_COMPANY`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S20-002 / Design (Architecture) / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập và PM: **Pending** |
| Đầu vào | [ADR-S20-002](../../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) 1.1 (D-01…D-07); [SOL-S20-001](../../05_solutions/01_SOL-S20-001_onpremise_one_click_solution.md) mục 4.5; [CONF-S20-001](../../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) mục 4.2; [DES-ARCH-S20-001](./01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) 1.1; [TASK-576](../../07_items/TASK-576_spike_s1_s7_inprocess_feasibility.md) 0.2 và evidence `logs/sprint20-spike/`; baseline `8281238e` |
| Đọc trước / đọc tiếp | [ADR-S20-002](../../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) · [DES-ARCH-S20-001](./01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) / [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) · [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md) · [DES-UI-S20-001](../ui/01_DES-UI-S20-001_first_run_single_company.md) |

> [!IMPORTANT]
> **Chưa phải Design ready.** Đây là thiết kế mục tiêu cho Q3; spike S1–S7 đã có evidence trong `logs/sprint20-spike/` (Self-reviewed tại ADR-002 §2.12) nhưng nhiều hạng mục production vẫn **Chưa kiểm chứng** tại §10. Reviewer kỹ thuật độc lập và PM chốt Design ready: **Pending**.

## 1. Mục đích

Chốt chi tiết kỹ thuật để Developer triển khai plugin in-process:

1. Module build/distribution, dependency graph, cách Core xuất bản JAR thư viện.
2. Plugin JAR/Jandex/UI asset/migration đóng gói.
3. Context filter + data transport in-process.
4. Gate filter, path rewrite, asset serving.
5. Lifecycle install/enable/disable/upgrade/uninstall và provisioning.
6. Entity Registry, tenant isolation, permission.
7. Health, circuit breaker, failure isolation.
8. `SAAS` path giữ nguyên và regression.
9. Test/verification.

## 2. Thành phần và trách nhiệm

| Thành phần | Module | Trách nhiệm |
| :--- | :--- | :--- |
| `openerp-backend` (Core) | `src/backend` | Auth/Account/RBAC/Data Scoping/Plugin Manager; xuất bản JAR thư viện + app SaaS; không dependency plugin |
| `plugin-sdk` | `plugins/sdk` | Contract chung: `PluginDataClient`/transport, `TenantContext`, filter, permission, cache, event; in-process + gRPC transport |
| `plugin-*` | `plugins/<key>` | Nghiệp vụ plugin; JAX-RS resource, UI, migrations, `plugin.json`; build JAR + UI |
| `openerp-backend-onprem` | `deployments/onprem/backend-bundle` | Distribution Quarkus app: Core JAR + plugin JAR + SDK; index; config; asset/migration packaging |
| Installer/bundle | `deployments/onprem` | Build/ship image + plugin manifest; verify; seed plugin catalog |

## 3. Build và đóng gói

### 3.1. Core xuất bản JAR thư viện

Đề xuất sửa `src/backend/pom.xml`:

- Thêm `maven-jar-plugin` execution tạo `target/openerp-backend-<version>.jar` (classes + resources, không phải `quarkus-run.jar`).
- Thêm `jandex-maven-plugin` để tạo `META-INF/jandex.idx` (cho `@RegisterEntity`, CDI, JAX-RS).
- Giữ nguyên `quarkus-maven-plugin` build app SaaS; không đổi packaging/entrypoint.
- `openerp-backend` JAR không chứa plugin; POM **không** khai báo `plugin-*`.

**Rủi ro:** Quarkus app JAR có thể trùng tên với library JAR; dùng classifier `lib` hoặc `maven-jar-plugin` `finalName` riêng. Spike S1 xác nhận.

### 3.2. Plugin JAR

Mỗi plugin:

- Giữ `quarkus-maven-plugin` để build app container SaaS.
- Thêm `maven-jar-plugin` tạo JAR thư viện (classes + `META-INF/jandex.idx` + resources); hoặc dùng output `target/classes` + Jandex.
- Thêm `jandex-maven-plugin` nếu chưa có.
- **D-02:** JAR thư viện plugin **không** chứa `application.properties` ở root và **không** chứa `META-INF/microprofile-config.properties`. Default config riêng plugin chỉ đặt tại `META-INF/openerp/plugin-config/<pluginKey>.properties`; distribution merge vào config runtime dưới prefix allowlist `openerp.plugin.<pluginKey>.*` và `<pluginKey>.*`.
- **D-02:** cấm key `quarkus.*`, `plugin.key`, `plugin.scope`, `plugin.tenant-id` trong artifact plugin; attendance bỏ `quarkus.rest.path` và khai báo `@Path("/api/v1/attendance/...")` tường minh (URL ngoài không đổi).
- **D-02 build guard:** `node scripts/onprem/check-plugin-jar.mjs <jar...>` fail exit khác 0 và liệt kê file/key vi phạm; CI build distribution chạy trước `docker save`.
- Không đóng `quarkus-run.jar` vào distribution; chỉ JAR thư viện.
- `plugin.json` giữ nguyên; build script copy sang bundle.

**Dependency convergence:**

- Distribution POM import Quarkus BOM + Core BOM; plugin JAR dependency phải dùng cùng version.
- Maven Enforcer `dependencyConvergence` + `banDuplicateClasses`; fail build nếu plugin kéo Jackson/POI/Netty lệch.
- Plugin lib xung đột (ví dụ POI) phải shade/relocate trong plugin JAR hoặc nâng Core BOM; không để runtime tự chọn.

### 3.3. Distribution module

Đề xuất `deployments/onprem/backend-bundle/pom.xml`:

```xml
<!-- Ví dụ minh họa, không phải file cuối cùng -->
<project>
  <artifactId>openerp-backend-onprem</artifactId>
  <dependencies>
    <dependency>
      <groupId>com.vn9melody.openerp</groupId>
      <artifactId>openerp-backend</artifactId>
      <version>${project.version}</version>
      <classifier>lib</classifier>
    </dependency>
    <dependency>
      <groupId>com.vn9melody.openerp.plugins</groupId>
      <artifactId>plugin-catalog</artifactId>
      <version>${plugin.catalog.version}</version>
    </dependency>
    <!-- organization, employee, form, workflow, in-app-notification -->
  </dependencies>
  <build>
    <plugins>
      <plugin>
        <groupId>io.quarkus.platform</groupId>
        <artifactId>quarkus-maven-plugin</artifactId>
        <executions><execution><goals><goal>build</goal></goals></execution></executions>
      </plugin>
    </plugins>
  </build>
</project>
```

- `quarkus.index-dependency` cho `openerp-backend`, `plugin-sdk`, từng plugin JAR (nếu Jandex không tự động).
- `application.properties` của distribution là **nguồn config runtime duy nhất**:
  - Import/duplicate các key Core cần (datasource, flyway, jwt, redis, storage, plugin, deployment mode).
  - Plugin-specific key (catalog cache, form rate limit, doctpl storage) đặt trong `META-INF/openerp/plugin-config/<pluginKey>.properties` của plugin và được build merge vào distribution dưới prefix `openerp.plugin.<pluginKey>.*`/`<pluginKey>.*`; **không** đọc `application.properties`/`META-INF/microprofile-config.properties` từ JAR plugin (D-02).
  - `openerp.plugin.runtime.mode=inprocess`.
  - `openerp.storage.provider=local`, `openerp.storage.local.dir=/var/lib/openerp/object-storage`.
  - `quarkus.flyway.locations=classpath:db/migration` (Core).
  - `openerp.plugin.migrations.dir=/opt/openerp/plugin-migrations`.
  - `openerp.plugin.fanout.token` và alias `plugin.fanout.token` map từ secret `plugin_fanout_token`; khai báo `Optional<String>` không default (D-07).
- Build steps:
  1. `mvn -f src/backend/pom.xml package` (Core app + lib JAR).
  2. `mvn -f plugins/pom.xml -pl catalog,organization,employee,form,workflow,in-app-notification -am package` (plugin JAR + UI).
  3. `mvn -f deployments/onprem/backend-bundle/pom.xml package -Dquarkus.package.type=fast-jar`.
  4. Copy `plugin-migrations/<key>/*.sql`, `META-INF/plugin-ui/<key>/*`, `plugin.json` vào image/bundle.
  5. Build image; `docker save`.
- **Không** đưa `quarkus-run.jar` Core SaaS vào distribution; chỉ dùng classes/resources.

### 3.4. UI asset đóng gói

- Plugin web build output (Angular elements) copy vào `META-INF/plugin-ui/<pluginKey>/` trong distribution JAR/image:
  ```
  META-INF/plugin-ui/catalog/main.js
  META-INF/plugin-ui/catalog/chunk-*.js
  META-INF/plugin-ui/catalog/3rdpartylicenses.txt
  ```
- `PluginInProcessAssetResource` đọc classpath prefix; content-type:
  - `.js` → `text/javascript`, `.css` → `text/css`, `.json` → `application/json`, `.svg`/`.png`/`.woff2` theo đuôi.
- Cache-Control `public, max-age=31536000, immutable` cho file có hash; `no-cache` cho `main.js`/`remoteEntry.js` nếu không hash.
- Chặn path traversal (`..`, `\`, absolute).
- Nếu asset thiếu → 404 `PLUGIN_INPROCESS_ASSET_NOT_FOUND`; UI hiển thị lỗi plugin, không trắng trang.

### 3.5. Migration đóng gói

- Copy `plugins/<key>/migrations/*.sql` → `plugin-migrations/<key>/`.
- `plugin.json.migrations[]` giữ `version/file/checksum`; bundle build verify checksum; installer/bundle fail nếu lệch.
- `onprem-bundle.json.plugins[]` pin `key`, `version`, `jar_sha256`, `manifest_sha256`, `migrations_sha256`; `OnpremPluginCatalogSeeder` verify trước upsert (D-05); sai → `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`, thiếu manifest → `PLUGIN_CATALOG_SEED_FAILED`.
- `PluginMigrationExecutor` đọc `openerp.plugin.migrations.dir`; không đổi code.
- Migration chạy trong schema tenant; `plugin_schema_history` ghi version/checksum; upgrade plugin chỉ qua bundle mới.
- **Ràng buộc B-04 (CONF-S20-001 1.1):** plugin ngoài bundle không được upload/nạp động; muốn thêm phải phát hành bundle/version mới, build lại image và chạy upgrade có backup/migration guard. Không dùng registry/image builder trên máy khách on-prem.

### 3.6. Fanout token và auth nội bộ

| Hạng mục | Contract (D-07) |
| :--- | :--- |
| Kiểu cấu hình | `plugin.fanout-token`/`openerp.plugin.fanout.token` là `Optional<String>` **không default** |
| Thiếu key | App vẫn start; event publishing tắt (best-effort, log debug); internal auth **deny** (fail closed) |
| Installer | Sinh `plugin_fanout_token` ≥ 32 ký tự, file `0600`, mount read-only; không nằm trong image/log |
| Mapping | Distribution map cùng secret cho `openerp.plugin.fanout.token` và alias `plugin.fanout.token` |
| In-process | Ưu tiên gọi Core service trực tiếp; nếu vẫn dùng HTTP nội bộ thì dùng token sinh tại chỗ hoặc service JWT ngắn hạn |
| Kiểm chứng | Start khi key vắng; publish skip không lỗi; internal endpoint reject token rỗng; grep config/log/`docker inspect` không có `dev-fanout-token`; AC-S20-07 Pass |

## 4. Runtime in-process

### 4.1. Gate filter

**Class:** `com.vn9melody.openerp.modules.plugin.runtime.PluginInProcessGateFilter` (Core, `@PreMatching`).

**Trách nhiệm:**

1. Chỉ active khi `openerp.plugin.runtime.mode=inprocess` (config/build).
2. Match `^/api/v1/plugins/runtime/(?<pluginKey>[a-z0-9-]+)(?<rest>/.*)?$`.
3. Xác thực caller (**một điểm duy nhất, D-03**):
   - Core tenant JWT (Bearer) hoặc plugin service token do Core cấp; lấy tenant/user/permission từ token đã xác thực.
   - **Không đọc** `X-Tenant-Id`, `X-User-Id`, `X-Permission` từ client; không tin `plugin_token` do client tự gửi.
   - Public plugin surface (form public, catalog lookup public) chỉ theo allowlist hiện có + rate limit; nếu bật, ghi rõ path trong allowlist.
4. Kiểm tra `tenant_plugins(tenantId, pluginKey).status == ACTIVE`; nếu không:
   - 403 `PLUGIN_DISABLED_FOR_TENANT` (tenant đã tắt/chưa cài);
   - 404 `PLUGIN_INPROCESS_NOT_BUNDLED` (plugin không có trong bundle);
   - 403 `PLUGIN_INPROCESS_CIRCUIT_OPEN` (circuit open).
   - Ngoại lệ bootstrap nội bộ (D-01): chỉ path canonical `/internal/plugins/{pluginKey}/tenant/bootstrap` (ngoài in-process là `/api/v1/plugins/runtime/{pluginKey}/internal/tenant/bootstrap`), có service token hợp lệ; cho phép trạng thái `INSTALLING`/`UPGRADING` của chính plugin đó; chỉ chấp nhận từ loopback/container network, proxy chặn external. Token sai/thiếu → 401 `UNAUTHORIZED` với `params: { plugin_key }`.
5. Nếu `rest` bắt đầu bằng asset (`.js`, `.css`, `.json`, `.svg`, `.png`, `.woff2`, `.map`, `3rdpartylicenses.txt`) → route `PluginInProcessAssetResource`; asset là mã tĩnh, **không chứa dữ liệu tenant**, cho phép GET anonymous (rate limit) để chunk/module-federation load được mà không cần `plugin_token`; vẫn kiểm tra plugin có trong bundle. API path mới yêu cầu token/tenant.
6. Nếu `rest` bắt đầu `/api/` hoặc `/internal/`:
   - Set property bất biến `openerp.plugin.inprocess.dispatch=true`, `openerp.plugin.inprocess.key=pluginKey` và identity đã xác thực (`openerp.plugin.inprocess.identity`);
   - `requestContext.setRequestUri(uriInfo.getBaseUriBuilder().path(rest.substring(1)).build())` hoặc `UriBuilder` tương đương;
   - **D-01 bootstrap:** nếu `rest` = `/internal/tenant/bootstrap`, rewrite thành `/internal/plugins/{pluginKey}/tenant/bootstrap` (path canonical); không strip thành `/internal/tenant/bootstrap`.
   - Giữ query string.
7. Không rewrite nếu path chứa `..`, encoded slash, hoặc không khớp prefix.

**Thứ tự filter (đề xuất, phải spike S3):**

- `PluginInProcessGateFilter` là `@PreMatching`, chạy **trước resource matching**; verify Core tenant JWT hoặc service token, set `TenantRequestContext` + identity, set request property `openerp.plugin.inprocess.dispatch=true`, rồi `setRequestUri` sang `/api/v1/<pluginPath>` (asset đi nhánh asset resource).
- `TenantGucFilter` là non-prematching, chạy **sau matching** trên URI đã rewrite. Nó phải kiểm tra property `openerp.plugin.inprocess.dispatch=true` và **return sớm** (không đòi Bearer, không mở transaction/GUC), vì tenant GUC cho dữ liệu plugin do `PluginDataExecutor` quản lý theo connection.
- `InProcessTenantContextFilter` (SDK) populate `TenantContext` từ `InProcessRequestContext` (Core set từ gate) trước `PermissionEnforcementFilter`.
- Nếu `TenantGucFilter` không thể return sớm theo property (do thứ tự/implementation), fallback: `PluginInProcessDispatcher` gọi plugin resource qua local loopback HTTP với service token + header tenant đã ký, hoặc dùng `ResourceContext`; ghi rõ trong spike. Không dùng fallback làm mặc định nếu chưa test.
- Với Core JWT tenant token gọi trực tiếp `/api/v1/<plugin>` (không qua gateway), `TenantGucFilter` mở transaction/GUC; plugin resource dùng data executor (session riêng) — chấp nhận; không double GUC ảnh hưởng.
- **Điểm này là Chưa kiểm chứng ở production:** S3 mới chứng minh HTTP path/rewrite với Bearer hợp lệ; nhánh property early-return của `TenantGucFilter` chưa chạy. Nếu S3/production fail, trả blocker/fallback theo ADR-002 mục 5.

### 4.2. Context filter (SDK)

**Class:** `com.vn9melody.openerp.plugin.sdk.runtime.InProcessTenantContextFilter` (SDK).

- `@Provider`, `@Priority(Priorities.AUTHENTICATION)`, active khi `openerp.plugin.runtime.mode=inprocess` (`@IfBuildProperty`).
- `TenantContextFilter` hiện tại thêm `@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="container", enableIfMissing=true)` để hai filter không cùng active; SaaS mặc định `container`, on-prem distribution set `inprocess`.
- **D-03:** `InProcessTenantContextFilter` không xác thực lại; chỉ đọc identity do `PluginInProcessGateFilter` set. Core `TenantGucFilter` kiểm property `openerp.plugin.inprocess.dispatch=true` và **return sớm** (không mở transaction/GUC/role); property có mà identity thiếu → 401 `UNAUTHORIZED` (fail closed).
- Inject `InProcessRequestContext` (interface trong SDK):
  ```java
  public interface InProcessRequestContext {
      UUID tenantId();
      UUID userId();
      Set<String> roles();
      Set<UUID> roleIds();
      Set<String> permissions();
      Set<UUID> branchIds();
      boolean platform();
      String pluginKey();
      String serviceToken();
  }
  ```
- Core cung cấp implementation `CoreInProcessRequestContext` (request-scoped) đọc `TenantRequestContext` + `SecurityContextService`; SDK không phụ thuộc Core.
- Filter populate `TenantContext` (existing SDK class), gọi `tenantContext.set(tenantId, userId, roles, roleIds, permissions, branchIds, platform)`.
- `SAAS`: `TenantContextFilter` cũ vẫn active; `InProcessTenantContextFilter` không active (build/runtime flag).
- Không đọc header client trong in-process; header chỉ dùng SaaS.

### 4.3. Data transport (SDK)

**Interface:** `com.vn9melody.openerp.plugin.sdk.data.PluginDataTransport`:

```java
public interface PluginDataTransport {
    PluginQueryResult query(PluginCallContext context, String queryId,
                            Map<String, ?> params, boolean primary, String idempotencyKey);
    List<PluginQueryResult> executeBatch(PluginCallContext context,
                                         List<PluginDataClient.BatchStatement> statements,
                                         String idempotencyKey);
}
```

- `PluginCallContext` gồm `tenantId`, `userId`, `pluginKey`, `scope`, `permissions`, `requestId`.
- `PluginDataClient` inject `PluginDataTransport`; chọn bean theo config:
  - `GrpcPluginDataTransport` (SaaS) — code hiện tại chuyển vào; `@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="container", enableIfMissing=true)`.
  - `InProcessPluginDataTransport` (single-company) — inject Core `PluginDataExecutor`, build `PluginServiceIdentity` từ context, gọi `query/executeBatch`; `@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="inprocess")`.
- `InProcessPluginDataTransport` không nhận `tenantId` từ query/body; context do filter tạo.
- **D-04:** `PluginDataExecutor` dùng connection riêng không join request transaction (`TransactionRequirement.OFF` hoặc connection mới), `configureSession` (`search_path`, tenant GUC, `statement_timeout`), rồi `SET LOCAL ROLE tenant_<id8>_<plugin>_app`; reset/close cuối transaction. Không grant `openerp_app` trên schema tenant.
- `PluginDataExecutor` vẫn giữ cross-plugin WRITE deny, idempotency, cache invalidation; lifecycle install/migrate dùng connection provisioning/owner.
- Error mapping giữ `PluginDataException.Code` → `PLUGIN_DATA_*`.

**Cross-plugin read:** `PluginDataExecutor` đã kiểm tra `resolved.targetPlugin()` và mode; in-process giữ nguyên. Không cho plugin gọi thẳng bảng plugin khác.

**Event/cache:** `PluginEventPublisher`/`CacheInvalidationService` giữ nguyên; in-process có thể gọi trực tiếp Core service hoặc qua HTTP nội bộ; không đổi contract.

### 4.4. Asset resource

**Class:** `com.vn9melody.openerp.modules.plugin.runtime.PluginInProcessAssetResource`.

- `@Path("/api/v1/plugins/runtime/{pluginKey}/{path:.*}")`, `@GET`.
- Chỉ active in-process (`@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="inprocess")`); SaaS dùng `PluginRuntimeGatewayResource`.
- `PluginRuntimeGatewayResource`/`PluginRuntimeGatewayService` thêm `@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="container", enableIfMissing=true)` để không tranh path với asset resource; token verification tách sang `PluginSessionTokenService` dùng chung hai mode.
- Đọc `META-INF/plugin-ui/{pluginKey}/{path}` từ classpath; `ClassLoader.getResourceAsStream`.
- Content-Type theo đuôi; `Content-Length`; `ETag`/`Last-Modified` nếu có; `Cache-Control`.
- `path` normalize; reject `..`, `\`, leading `/`.
- Nếu không tìm thấy: 404 JSON error (4-template) `PLUGIN_INPROCESS_ASSET_NOT_FOUND`.
- Không cho directory listing.

### 4.5. Inventory/health

**`GET /api/v1/plugins/inprocess/inventory`** (tenant token + `core:plugin:read`):

```json
{
  "success": true,
  "code": "PLUGIN_INPROCESS_INVENTORY_SUCCESS",
  "message": "In-process plugin inventory retrieved.",
  "params": {},
  "data": {
    "items": [
      {
        "plugin_key": "catalog",
        "version": "1.0.10",
        "status": "ACTIVE",
        "health": "UP",
        "scope": "TENANT",
        "entities_count": 5,
        "migrations_applied": 3,
        "last_error_code": null,
        "installed_at": "2026-12-07T02:10:00Z"
      }
    ]
  }
}
```

- Dữ liệu từ `tenant_plugins`, `plugin_catalog`, `plugin_versions`, `sys_entity_registry`, `plugin_schema_history`, circuit state.
- Không trả secret/path host.
- `health`: `UP`, `DEGRADED`, `DOWN`, `DISABLED`, `CIRCUIT_OPEN`.

**Readiness check:** `PluginInProcessHealthCheck` (`@Readiness`, `@ApplicationScoped`):
- Đọc default plugin từ `onprem-bundle.json`/`plugin_catalog.default_install`.
- Xác định tenant BUSINESS duy nhất (SINGLE_COMPANY) và đặt tenant GUC/`openerp_job`/native query có kiểm soát khi đọc `tenant_plugins`; không bypass RLS toàn cục, không đọc dữ liệu tenant khác.
- Nếu bất kỳ default plugin `tenant_plugins.status != ACTIVE` hoặc circuit open → `HealthCheckResponse.down("plugin:<key>")`.
- Không làm liveness DOWN; Core vẫn `/q/health/live` UP.
- Trả metadata: plugin key/version/health.
- Nếu không xác định được tenant (chưa first-run) → readiness DOWN với `plugin:not-installed`; installer health-gate chờ first-run.

### 4.6. Circuit breaker

**Class:** `PluginInProcessCircuitBreaker` (application-scoped, map theo pluginKey).

- Cửa sổ 60s; ngưỡng 5 lỗi 5xx/timeout; open 60s; half-open 1 request.
- `PluginInProcessGuard` (filter/exception mapper) ghi nhận:
  - `Throwable` không phải `ApiException` → 503 `PLUGIN_INPROCESS_UNAVAILABLE`, log stacktrace (server), không lộ client.
  - `ApiException` giữ status/code (không tính là circuit failure nếu 4xx).
  - Timeout → 504 `PLUGIN_INPROCESS_TIMEOUT`.
- Khi open: gate trả 503 `PLUGIN_INPROCESS_CIRCUIT_OPEN` + `Retry-After`; health `CIRCUIT_OPEN`.
- Sau half-open success: reset; failure: open lại.
- Không dùng circuit breaker cho Core endpoint ngoài plugin.

### 4.7. Lifecycle strategy

**Interface:** `PluginRuntimeStrategy` (Core):

```java
public interface PluginRuntimeStrategy {
    RuntimeMode mode();
    DeployedRuntime install(InstallContext ctx);   // provision datasource/migrate/health/bootstrap
    void undeploy(DeployedRuntime ref);
    RuntimeHealth health(DeployedRuntime ref);
    void rollback(DeployedRuntime current, DeployedRuntime previous);
}
```

- `ContainerPluginRuntimeStrategy` bọc `ProcessPluginRuntimeDeployer` (SaaS).
- `InProcessPluginRuntimeStrategy`:
  - `install`: `TenantDatasourceService.ensureDatasource` (tạo role `tenant_<id8>_<plugin>_app`, grant schema, grant role cho owner), `PluginMigrationExecutor.migrate` bằng connection provisioning/owner, **không deploy**; health = local inventory/DB; `PluginTenantBootstrapService.bootstrap` gọi canonical `POST /internal/plugins/{pluginKey}/tenant/bootstrap` qua path ngoài `/api/v1/plugins/runtime/{key}/internal/tenant/bootstrap` (qua gate hoặc local dispatcher); permission/entity; return `DeployedRuntime("inprocess", key, version)`. `PluginRoleBackfillJob` chạy idempotent khi `SINGLE_COMPANY` để cấp lại grant cho installation cũ (D-04).
  - `undeploy`: ledger `UNINSTALLED`; gate chặn; không xóa schema.
  - `health`: `tenant_plugins` ACTIVE + plugin `/q/health/ready` local + circuit.
  - `rollback`: chỉ hỗ trợ app-level restore; plugin-level rollback = bundle cũ + backup (ADR-003); trả `PLUGIN_INPROCESS_ROLLBACK_UNSUPPORTED` nếu gọi per-plugin snapshot.
- `PluginLifecycleService` chọn strategy theo `openerp.plugin.runtime.mode`; không duplicate toàn bộ install code; các bước chung (preflight/ledger/dependency/migrate/permission/entity) giữ nguyên, chỉ thay deploy/health/bootstrap.
- `tenant_plugins.deployRef` JSON: `{"runtime":"inprocess","plugin_key":"catalog","version":"1.0.10"}`.
- `PluginProvisioningService` giữ nguyên; strategy in-process bỏ container.

### 4.8. Seed plugin catalog on-prem

**Vấn đề:** `PluginProvisioningService` chỉ cài default khi `plugin_catalog`/`plugin_versions` có row `default_install=true`. Trên máy khách không có upload/registry, installer không nên ghi DB trực tiếp.

**Giải pháp:** `OnpremPluginCatalogSeeder` (Core, `@StartupEvent`, chỉ `SINGLE_COMPANY`):

1. Đọc `OPENERP_BUNDLE_MANIFEST` (mặc định `/opt/openerp/onprem-bundle.json`) chứa `plugins[]` (`key`, `version`, `manifest_path`, `jar_sha256`, `manifest_sha256`, `migrations_sha256`, `default`, `locked`, `distribution.type`).
2. Với mỗi plugin: đọc `plugin.json` từ classpath/`/opt/openerp/plugin-manifests/<key>.json`; verify `manifest_sha256` và `migrations_sha256` khớp bundle; sai → fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`; thiếu manifest → fail `PLUGIN_CATALOG_SEED_FAILED`. Upsert `plugin_catalog` + `plugin_versions` qua repository/service hiện có; set `distribution={\"artifact_ref\":\"\",\"image_ref\":\"\",\"type\":\"IN_PROCESS\"}`; `catalog_status=ACTIVE`; `default_install`/`locked` theo manifest. Phải phủ employee `1.2.2` và attendance `1.0.2` (D-05).
3. Verify `core_version_compatibility` với `openerp.core.version`; fail rõ `PLUGIN_CORE_VERSION_INCOMPATIBLE`.
4. Idempotent: `ON CONFLICT`/find-by-key; không tạo version trùng; không đổi catalog bị block.
5. Chạy **trước** `PluginProvisioningService.reconcileTenantDefaults`; dùng một `OnpremBootstrapService` orchestrate hoặc `@Priority` thấp hơn. Nếu seeder fail, startup fail `PLUGIN_CATALOG_SEED_FAILED` (không để tenant không có plugin).
6. Không đọc registry/mạng; không build image; chỉ đọc bundle local; installer không ghi DB.

- `plugin_versions.manifest` phải chứa `entities`, `migrations`, `ui_manifest`, `permissions`, `queries`; `PluginEntityRegistrar`/`PluginMigrationExecutor`/`PluginUiManifestService` dùng lại.
- Installer chỉ copy manifest/migrations/UI vào image; không ghi DB.

### 4.9. Bootstrap nội bộ

- **D-01 canonical:** `PluginTenantBootstrapService` (Core) gọi `POST /internal/plugins/{pluginKey}/tenant/bootstrap` của plugin. Trong in-process, service gọi `http://127.0.0.1:8080/api/v1/plugins/runtime/{key}/internal/tenant/bootstrap` với service token nội bộ (không qua proxy), hoặc `PluginInProcessLocalDispatcher` nếu HTTP loopback không khả thi; gate rewrite sang path canonical và set pluginKey/identity.
- **Alias legacy:** `POST /internal/tenant` và `POST /internal/tenant/bootstrap` chỉ active ở container (`@IfBuildProperty` `stringValue="container"`, `enableIfMissing=true`), deprecated, bỏ ở major kế tiếp. `plugin.json` thêm `bootstrap_path` tùy chọn; thiếu key → fallback legacy cho plugin N-1.
- **Sở hữu:** Core sở hữu route, service token, tenant context và ledger; plugin chỉ sở hữu payload/seed. Service token sai/thiếu → 401 `UNAUTHORIZED` với `params: { plugin_key }`; tenant/plugin sai → 403 `PLUGIN_DISABLED_FOR_TENANT`.
- **Trạng thái:** gate cho phép `INSTALLING`/`UPGRADING` của chính plugin trong lúc bootstrap; sau bootstrap → `ACTIVE`.
- **Proxy:** chặn `/api/v1/internal/*` và `/api/v1/plugins/runtime/*/internal/*` từ ngoài; chỉ loopback/container network được gọi.
- Nếu plugin bootstrap fail: ledger `INSTALL_FAILED`, `last_error_code`, không ACTIVE; installer/QA thấy lỗi.

## 5. Entity Registry, permission, migration

| Hạng mục | Cách làm | Kiểm chứng |
| :--- | :--- | :--- |
| Entity | `plugin.json.entities` → `PluginEntityRegistrar.register`; `sys_entity_registry` upsert; `@RegisterEntity` Core vẫn Jandex | `GET /api/v1/plugins/entity-registry` (existing) có đủ entity; cross-plugin lookup |
| Permission | `PluginPermissionSeeder.seed(tenantId, version.permissions)`; `PermissionEnforcementFilter` SDK | Thiếu permission 403; đủ 200; role matrix |
| Migration | `PluginMigrationExecutor` đọc `plugin-migrations/<key>`; checksum; `plugin_schema_history` | Migration đủ; checksum mismatch fail; upgrade idempotent |
| UI manifest | `PluginUiManifestService` đọc `plugin.json.ui_manifest`; entry `/plugins-runtime/<key>/main.js` | UI manifest có screen; asset load |
| Plugin catalog | `OnpremPluginCatalogSeeder` (Core) seed `plugin_catalog`/`plugin_versions` từ `plugin.json` + bundle manifest, verify checksum; installer **không** ghi DB; `default_install`/`locked` | Tenant provisioning cài default; restart idempotent |

**Không fork schema:** Core Flyway giữ nguyên; plugin schema vẫn `tenant_<id8>_<key>`; `plugin_schema_history` theo schema.

## 6. Tenant isolation

### 6.1. Luồng dữ liệu

```mermaid
sequenceDiagram
    participant R as Plugin resource
    participant T as InProcessPluginDataTransport
    participant E as PluginDataExecutor
    participant PG as PostgreSQL
    R->>T: execute(context, queryId, params)
    T->>E: execute(identity, queryId, requestId, params, idempotencyKey)
    E->>E: resolve tenant_plugins + manifest
    E->>PG: connection riêng (không join request tx) + set_config search_path/app.tenant_id + statement_timeout
    E->>PG: SET LOCAL ROLE tenant_<id8>_<plugin>_app
    PG-->>E: rows (RLS/schema)
    E-->>T: Result
    T-->>R: PluginQueryResult
```

### 6.2. Quy tắc

- `PluginServiceIdentity` lấy từ `PluginCallContext` do filter tạo; `tenantId`/`pluginKey` không lấy từ body/query.
- `PluginQueryCompiler` tiếp tục chặn `tenant_id` client; `PluginDataExecutor` set `search_path` schema + `app.current_tenant_id`/`app.tenant_id` transaction-local.
- **D-04:** `PluginDataExecutor` dùng connection riêng, `SET LOCAL ROLE tenant_<id8>_<plugin>_app` (role `NOLOGIN`, được grant cho provisioning/owner); `openerp_app` **không** có quyền trên schema tenant. Lifecycle install/migrate dùng connection provisioning/owner.
- `PluginRoleBackfillJob` chạy idempotent khi `SINGLE_COMPANY`, đọc `tenant_plugins.storage_schema`, cấp lại grant cho installation cũ; không tạo role trùng.
- Plugin không nhận `DataSource`; build guard cấm `javax.sql.DataSource`/`quarkus-jdbc-*` trong plugin JAR (trừ SDK).
- Static/global mutable state cấm; cache dùng `TenantScopedCache` prefix tenant; event/cache invalidation có tenant.
- Test cross-tenant: tenant A token đọc/ghi query của tenant B → 0 dòng/403; in-process và SaaS cùng kết quả.
- RLS policy hiện có (Sprint 19) vẫn áp dụng; `current_user` trong query plugin phải là `tenant_..._app`, không phải `openerp_app`.

## 7. Failure isolation

| Tình huống | Cơ chế | Kết quả |
| :--- | :--- | :--- |
| Plugin JAR lệch dependency | Build Enforcer + dependencyConvergence; Jandex; CI build distribution | Build fail; không phát hành bundle |
| Plugin không tương thích Core | `core_version_compatibility` + bundle manifest; install check | `PLUGIN_CORE_VERSION_INCOMPATIBLE`; không ACTIVE |
| Plugin seed/bootstrap lỗi | `PluginInProcessLifecycle` try/catch; ledger `INSTALL_FAILED`; health DOWN | Core UP; plugin không route |
| Plugin request lỗi | `PluginInProcessGuard`; circuit breaker; 503/504 | Core UP; plugin health DOWN/circuit |
| Plugin treo | JAX-RS timeout + circuit; blocking resource | Không treo toàn bộ; health DOWN |
| Plugin memory leak | Không hot-unload; restart runbook; `memory.peak` alert | Giới hạn bởi restart |
| Asset lỗi | 404/503; UI error | Core UP; plugin UI lỗi rõ |
| Plugin disable | Gate 403; không unload class | Core UP; dữ liệu giữ |

**Không có process isolation:** ghi rõ trade-off; default bundle phải đo RAM; plugin không ổn định bị loại/disable.

## 8. `SAAS` path

| Hạng mục | `SAAS` | Thay đổi |
| :--- | :--- | :--- |
| Build | Core app + plugin app riêng; plugin image | Không đổi |
| Deployer | `ProcessPluginRuntimeDeployer` docker/kubernetes | Không đổi |
| Gateway | `PluginDataGrpcService` + `PluginDataGatewayClient` + mTLS | Không đổi |
| SDK transport | `GrpcPluginDataTransport` | Code chuyển từ `PluginDataClient` hiện tại; contract giữ |
| SDK filter | `TenantContextFilter` header | Không đổi; filter in-process không active |
| UI | Plugin UI từ container qua runtime gateway | Không đổi |
| Schema | Cùng Core Flyway + plugin migration | Không đổi |
| Regression | 2 tenant, selection, RLS, platform admin, plugin-container | QA AC-S20-12 |

- Feature flag: `openerp.plugin.runtime.mode=container|inprocess`; default `container` cho SaaS, `inprocess` cho on-prem.
- Không đổi proto `PluginDataServiceGrpc`; không đổi `plugin.json` schema (chỉ thêm metadata bundle nếu cần).
- `PluginRuntimeGatewayResource` chỉ active `container`; on-prem gate/asset thay thế, SaaS forward HTTP.
- `PluginSessionTokenService` (verify plugin token) dùng chung; `PluginRuntimeGatewayService` chỉ giữ phần forward HTTP container.

## 9. Test và kiểm chứng

### 9.1. Spike/build

| Mã | Test | Pass |
| :--- | :--- | :--- |
| S1 | Build Core lib JAR + distribution + catalog plugin | App start; catalog resource match; không duplicate bean |
| S2 | In-process context + transport | Tenant/permission đúng; cross-tenant 0 dòng; cross-plugin write deny |
| S3 | Asset + path rewrite | Browser load plugin UI; API đúng; 0 console.error |
| S4 | Install/provision in-process | Không container; migration/entity/permission ACTIVE; rerun idempotent |
| S5 | RAM/CPU 6 plugin | **Feasibility only**: host spike 8 vCPU/7,31 GiB, load catalog+inventory; AC-S20-03 Not Run, QA phải đo trên 8 vCPU/16 GiB với E2E 25 phiên |
| S6 | SaaS regression | Plugin-container + gRPC + mTLS Pass; token enforcement và full 2-tenant/RLS/UI E2E còn Pending |
| S7 | Migration guard ordering | `MIGRATION_GUARD_START`/`OK ordering=before-flyway-migrate` trước `MIGRATION_GUARD_MIGRATE_DONE`; từ chối DB > app và baseline thiếu history; production strategy chưa implement |

### 9.2. Backend tests (PostgreSQL/Redis thật, không H2)

- Build distribution; start Quarkus test profile `%test` với PostgreSQL/Redis thật; seed tenant A/B.
- Test `PluginInProcessGateFilter`: Core JWT/service token, tenant_plugins status, rewrite, property dispatch/identity, 401/403/404/503; không header client.
- Test `TenantGucFilter` early-return: property dispatch → không mở transaction/GUC/role; property có mà identity thiếu → 401.
- Test `InProcessTenantContextFilter`: context từ Core; không header; permission.
- Test `InProcessPluginDataTransport`: identity, tenant GUC, `SET LOCAL ROLE tenant_<id8>_<plugin>_app`, cross-tenant, cross-plugin write.
- Test `PluginInProcessAssetResource`: file, content-type, traversal, 404.
- Test `PluginInProcessHealthCheck`: default plugin missing → DOWN; Core live UP.
- Test circuit breaker: 5 lỗi → open → 503; half-open.
- Test lifecycle: install/enable/disable/uninstall; `deployRef` inprocess; no container; bootstrap canonical path.
- Test D-01 alias: legacy `/internal/tenant` chỉ active container; manifest `bootstrap_path` fallback N-1.
- Test D-02 build guard: JAR chứa `application.properties`/`META-INF/microprofile-config.properties` hoặc key `quarkus.*` → `check-plugin-jar.mjs` exit khác 0.
- Test D-04: `current_user` = `tenant_..._app`; `openerp_app` bị `permission denied` trên schema tenant; backfill idempotent.
- Test D-05: seeder đủ employee 1.2.2/attendance 1.0.2 trước provisioning; checksum sai fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`.
- Test D-07: app start khi fanout token vắng; publish skip; internal endpoint reject token rỗng.
- Test Entity Registry/permission/migration sau install.

### 9.3. Browser/QA

- Desktop ≥1280px: mở plugin catalog/org/employee/form/workflow; CRUD; form submit; workflow approve; 0 console.error.
- Mobile 390×844: plugin default nếu Q4; touch target ≥40px; overflow 0.
- Asset load qua `#id`; plugin host `id=<plugin>-root`.
- SaaS regression: plugin-container UI + API.

## 10. Đã kiểm chứng / Chưa kiểm chứng

### 10.1. Đã kiểm chứng bằng source baseline `8281238e`

- Plugin Quarkus app/JAX-RS; plugin dùng `PluginDataClient`, không giữ datasource; `plugin.json` entities/migrations/ui_manifest/distribution.
- Lifecycle install hiện tại; SDK `TenantContextFilter`/`PermissionEnforcementFilter`; Entity Registry; Tenant GUC/RLS; `PluginMigrationExecutor` đọc `openerp.plugin.migrations.dir`.

### 10.2. Đã kiểm chứng bằng spike S1–S7 (evidence `logs/sprint20-spike/`)

| Nội dung | Evidence | Ghi chú |
| :--- | :--- | :--- |
| Build distribution Core JAR + SDK + catalog | `s1-build-catalog-java.log` (BUILD SUCCESS, Jandex Core 610 classes); `s1-serve6.log` (app start, 55 migration, Entity Registry) | Còn warning split-package `com.vn9melody.openerp.plugin.data.v1` giữa Core/SDK |
| Build 6 plugin trong một distribution | `s5-build-six3.log` (BUILD SUCCESS); `s5-run-local3.log` (employee 1.2.2, attendance 1.0.2 ACTIVE) | Spike loại tay bootstrap resource/`application.properties` khỏi JAR; production phải qua D-01/D-02 |
| Endpoint qua gateway path | `s1-catalog-gateway.json` (HTTP 200); `s1-catalog-direct.json` | 5 type catalog |
| Permission/tenant/cross-plugin | `s2-permission-denied.json` (403 `IAM_PERMISSION_DENIED_FUNCTIONAL`); `s2-no-tenant.json` (401); `s2-cross-tenant-A.json`/`s2-cross-tenant-B.json` (A có `SPIKE_ONLY_A`, B 0); `s2-cross-plugin-write.json` (403 `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED`) | Dùng `SpikeInProcessDataClient`, chưa phải transport production |
| Asset HTTP | `s3-main.js` (791.448 byte); `s1-serve6.log` (`INPROCESS_ASSET plugin=catalog path=main.js`) | Chưa đo browser `console.error` |
| Install lifecycle in-process | `s4-install-1.json` (đủ 9 bước); `s4-install-2.json` (409 `PLUGIN_ALREADY_INSTALLED`); `s4-inventory.json` (ACTIVE, schema `tenant_11111111_catalog`) | Deployer `noop`, chưa phải `InProcessPluginRuntimeStrategy` thật |
| 6 plugin install + Entity Registry | `s5-install-employee-5.json`, `s5-install-attendance-5.json`, `s5-run-local3.log` | `s5-inventory2.json` chỉ có 4 plugin (snapshot cũ), không dùng làm inventory 6 plugin |
| RAM/swap/OOM trên host nhỏ | `s5-idle-stats.csv` (400 MiB), `s5-peak-stats.csv` (447,6 MiB), `s5-cgroup.txt` (peak 553,8 MiB, swap 0, `oom_kill=0`, host 7,31 GiB), `s5-load-summary.txt` (815/815 HTTP 200) | Chỉ feasibility; AC-S20-03 Not Run |
| SaaS container/gRPC/mTLS | `s6-containers.txt` (9/9 healthy), `s6-catalog-container.json` (HTTP 200, 5.818 byte) | `require-token=false`; chưa full 2-tenant/RLS/UI E2E |
| 6/6 image build | `task577-583-build-all.log`, `plugin-images/manifest.json` (`built=6 failed=0`) | Chỉ local content digest, chưa có `RepoDigest` để pin offline |
| Migration guard ordering | `s1-serve6.log` (`MIGRATION_GUARD_START` → `OK ordering=before-flyway-migrate` → `MIGRATE_DONE`); `s7-negative-db-ahead.log` (`MIGRATION_GUARD_DB_AHEAD_OF_APP`); `s7-negative-baseline.log` (`MIGRATION_GUARD_BASELINE_FORBIDDEN`) | Dùng `SpikeMigrationGuard`, chỉ chứng minh ordering |

### 10.3. Chưa kiểm chứng (production/QA)

- **D-01:** canonical bootstrap path + legacy alias + `bootstrap_path` fallback chưa implement.
- **D-02:** plugin library JAR production không còn config toàn cục; `check-plugin-jar.mjs`; attendance bỏ `quarkus.rest.path`.
- **D-03:** gate single-auth + `TenantGucFilter` early-return theo property; S3 chỉ chứng minh HTTP path với Bearer hợp lệ.
- **D-04:** role `tenant_<id8>_<plugin>_app`, `SET LOCAL ROLE`, connection riêng, `PluginRoleBackfillJob`.
- **D-05:** `OnpremPluginCatalogSeeder` phủ employee/attendance, `manifest_sha256`/`migrations_sha256`, checksum fail-closed.
- **D-06:** RAM trên VM 8 vCPU/16 GiB với E2E 25 phiên; bundle ≤ 8 GiB; disk sau cài; AC-S20-03 **Not Run**.
- **D-07:** fanout token `Optional<String>` không default, fail-closed, secret installer.
- `GuardedFlywayMigrationStrategy`/`MigrationRunner` production (spike chỉ có `SpikeMigrationGuard`).
- `InProcessPluginRuntimeStrategy` thật (không `noop`), `deployRef` `{"runtime":"inprocess"}`.
- `InProcessPluginDataTransport` production dưới tải/transaction thật (S2 dùng spike client).
- Token-enforced gRPC (`require-token`), full 2-tenant/RLS/UI SaaS E2E, `RepoDigest`/offline bundle.
- Browser `0 console.error` và asset/API cho đủ 6 plugin; circuit breaker production.
- Local HTTP bootstrap production.

### 10.4. Blocker

- S1/S2/S3 fail → PM blocker; S5 vượt ngưỡng → giảm bundle/nâng Q1; Architect không tự hạ AC.
- Không được tuyên bố "in-process production hoạt động" từ spike; chỉ "feasibility Pass có điều kiện" cho đến khi 10.3 Pass trong code/QA.

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Thiết kế distribution build, gate/asset/context/data transport in-process, lifecycle strategy, Entity Registry, tenant isolation, failure isolation, SaaS path, test/spike | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
| 1.1 | 2026-12-07 | Đồng bộ ADR-S20-002 1.1: D-01 bootstrap canonical/alias, D-02 cô lập config + build guard, D-03 gate single-auth/early-return, D-04 role `SET LOCAL ROLE`/backfill, D-05 seeder/checksum, D-06 AC-S20-03 Not Run, D-07 fanout token; cập nhật §10 theo evidence S1–S7 | `sdlc-architect`, Self-reviewed; reviewer kỹ thuật độc lập/PM Pending; chưa Approved |
