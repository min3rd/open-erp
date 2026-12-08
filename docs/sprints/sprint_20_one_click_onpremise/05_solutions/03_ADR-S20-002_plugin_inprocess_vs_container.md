# ADR-S20-002 — Plugin Runtime: In-Process cho `SINGLE_COMPANY`, Container cho `SAAS`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S20-002 / Architecture Decision Record / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Proposed (Design remediation, D-01…D-07 folded) / 1.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / **Self-reviewed** (đối soát evidence `logs/sprint20-spike/**` theo work order W1); reviewer kỹ thuật độc lập và PM chốt Design ready: **Pending** |
| Đầu vào | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.1 mục 4.2 (Q3, 8 ràng buộc); [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) mục 7; [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) mục 4.5; [TASK-576](../07_items/TASK-576_spike_s1_s7_inprocess_feasibility.md) 0.2 và evidence `logs/sprint20-spike/`; baseline `8281238e` |
| Đọc trước / đọc tiếp | [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) · [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) / [ADR-S20-001](./02_ADR-S20-001_deployment_mode_single_company.md) · [ADR-S20-003](./04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) · [DES-ARCH-S20-002](../06_designs/architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) · [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) |

> [!IMPORTANT]
> **Đây là thay đổi kiến trúc lớn (Q3).** ADR này chỉ có hiệu lực nếu chứng minh được 8 ràng buộc tại CONF mục 4.2. Các mục "Chưa kiểm chứng" là điều kiện tiên quyết của Design ready; nếu spike fail, Architect trả blocker cho PM, không tự hạ guardrail.

## 1. Bối cảnh

### 1.1. Hiện trạng plugin

- Mỗi plugin là một **Quarkus application** độc lập: có `@Path("/api/v1/<plugin>/<resource>")`, `plugin.json`, migrations, permission, entity, `ui_manifest`, build ra container image ([plugins/catalog](../../../../plugins/catalog/plugin.json), [plugins/form](../../../../plugins/form/plugin.json)).
- Plugin **không giữ datasource**; đọc/ghi qua `PluginDataClient` → gRPC `PluginDataServiceGrpc` → Core `PluginDataExecutor`/Gateway. Core kiểm tra service token, tenant, quyền, schema đích, chỉ cho READ chéo plugin.
- Runtime mặc định: `ProcessPluginRuntimeDeployer` chạy 1 container/plugin/version/scope bằng `docker run`, cần Docker socket; image builder mặc định `docker`, push registry; `application.properties` đặt `openerp.plugin.image-builder=docker`, `builder.push=true`.
- `PluginLifecycleService.install` gồm: preflight → ledger → datasource/schema (`TenantDatasourceService`) → migrate (`PluginMigrationExecutor`) → deploy container (`ProcessPluginRuntimeDeployer`) → health → tenant bootstrap → permission/entity → ACTIVE.
- `PluginProvisioningService` tự cài default plugin (`default_install=true`, `locked=true`) khi tenant mới.
- `EntityRegistryService` đăng ký entity bằng Jandex `@RegisterEntity` và `PluginEntityRegistrar` từ manifest.
- SDK có filter `TenantContextFilter` (đọc header `X-Tenant-Id`, `X-User-Id`, permission…) và `PermissionEnforcementFilter`.

### 1.2. Ràng buộc Q3 (CONF mục 4.2)

1. Chỉ `SINGLE_COMPANY` in-process; `SAAS` giữ plugin-container/gRPC/mTLS.
2. Plugin vẫn là module/bundle độc lập có manifest, version, permission, entity, migration, UI manifest; Core không copy business code, không compile-time phụ thuộc plugin.
3. Entity Registry đầy đủ; schema/migration tenant do Core quản lý.
4. Cô lập tenant: tenant context/RLS đã xác thực; không static/global state; test cross-tenant.
5. Failure isolation/classloading: xung đột thư viện, plugin lỗi/không tương thích/khởi động lỗi không làm sập Core.
6. Data gateway: in-process adapter thay gRPC khi cùng tiến trình; vẫn giữ contract cho `SAAS`; không bỏ quyền/tenant.
7. Đóng gói: bundle version pin, kiểm tra toàn vẹn, đường nâng cấp; không registry/image builder trên máy khách.
8. Không chứng minh được → blocker PM + phương án, không hạ guardrail/giả lập.

## 2. Quyết định

### 2.1. Mô hình đã chọn: build-time composition, không dynamic classloader

`SINGLE_COMPANY` dùng một **Quarkus distribution application** tên `openerp-backend-onprem`, được build tại thời điểm phát hành bundle, gồm:

- Core backend JAR (`openerp-backend`) + `plugin-sdk` JAR.
- Các plugin JAR đã pin version trong `onprem-bundle.json` (`plugin-catalog`, `plugin-organization`, `plugin-employee`, `plugin-form`, `plugin-workflow`, `plugin-in-app-notification`, tùy chọn `plugin-document-template`/`plugin-attendance`).
- Tài nguyên plugin: migrations (`/deploy/plugin-migrations/<plugin>/`), UI assets (`META-INF/plugin-ui/<pluginKey>/`), manifest.

Quarkus index JAX-RS resource, CDI bean, filter, Jandex của Core + plugin **ở build time**. Khi chạy, tất cả nằm trong **một JVM, một classpath**, một HTTP server. Không có `docker build`, `docker push`, registry, Docker socket hoặc container plugin trên máy khách.

**Không chọn dynamic classloader** vì:

- Quarkus augmentation là build-time; resource/CDI/entity phải được index trước khi app khởi động.
- Load JAR lúc runtime dễ xung đột CDI/classloader, leak classloader, không đảm bảo JAX-RS resource được đăng ký, khó rollback.
- Không đáp ứng yêu cầu "không làm sập Core" nếu plugin lỗi classloading.

**Hệ quả:** thêm plugin ngoài bundle phải phát hành **bundle/version mới** và restart; không hot-add. Đây là trade-off được chấp nhận cho gói on-prem nhỏ (CONF Q3, AC-S20-06).

### 2.2. Ranh giới Core/Plugin

| Quy tắc | Cách thực hiện |
| :--- | :--- |
| Core không compile-time phụ thuộc plugin | `src/backend/pom.xml` **không** thêm dependency `plugin-*`; chỉ `deployments/onprem/backend-bundle/pom.xml` (distribution) khai báo Core JAR + plugin JAR |
| Plugin vẫn độc lập | Mỗi plugin giữ `pom.xml`, `plugin.json`, migrations, UI build, test riêng; build SaaS image và JAR in-process từ cùng source |
| Giao tiếp qua contract | Core → plugin qua HTTP nội bộ `/api/v1/<plugin>/**` hoặc canonical `/internal/plugins/{pluginKey}/tenant/bootstrap` (D-01); plugin → Core qua `PluginDataClient`/`EventPublisher`/internal proxy; không gọi class trực tiếp |
| Không copy business code | Không chuyển service/model plugin vào `src/backend`; distribution chỉ đóng gói |
| Build guard | Maven Enforcer `dependencyConvergence`; plugin JAR phải có Jandex; CI build distribution fail nếu plugin lệch Core BOM; `scripts/onprem/check-plugin-jar.mjs` chặn config toàn cục trong JAR plugin (D-02) |

**Sơ đồ dependency:**

```mermaid
flowchart LR
    CORE["openerp-backend<br/>(Core JAR + Quarkus app riêng)"] --> SDK["plugin-sdk"]
    BUNDLE["openerp-backend-onprem<br/>(distribution Quarkus app)"] --> CORE
    BUNDLE --> P1["plugin-catalog"]
    BUNDLE --> P2["plugin-organization"]
    BUNDLE --> P3["plugin-employee"]
    BUNDLE --> P4["plugin-form"]
    BUNDLE --> P5["plugin-workflow"]
    BUNDLE --> P6["plugin-in-app-notification"]
    P1 --> SDK
    P2 --> SDK
    P3 --> SDK
    P4 --> SDK
    P5 --> SDK
    P6 --> SDK
```

- `openerp-backend` vẫn là ứng dụng SaaS độc lập (image SaaS); đồng thời xuất bản JAR thư viện (classes + resources + `META-INF/jandex.idx`) để distribution dùng.
- Distribution là nơi duy nhất "biết" danh sách plugin; Core không biết.

### 2.3. Luồng request in-process

```mermaid
sequenceDiagram
    participant UI as Plugin UI (browser)
    participant CORE as Core HTTP/JAX-RS
    participant GATE as PluginInProcessGateFilter
    participant PLG as Plugin JAX-RS resource
    participant CTX as InProcessContextFilter (SDK)
    participant DATA as PluginDataExecutor
    UI->>CORE: GET /api/v1/plugins/runtime/catalog/api/v1/catalog/items
    CORE->>GATE: pre-matching (pluginKey, plugin_token, tenant)
    GATE->>GATE: verify plugin_token + tenant_plugins ACTIVE
    GATE->>CORE: rewrite URI -> /api/v1/catalog/items
    CORE->>PLG: match resource
    PLG->>CTX: filter populate TenantContext from Core TenantRequestContext
    PLG->>DATA: PluginDataClient (in-process transport)
    DATA-->>PLG: rows (tenant GUC + search_path)
    PLG-->>UI: ApiResponse 4-template
```

**Các thành phần mới (đề xuất):**

1. **`PluginInProcessGateFilter`** (`@PreMatching` ContainerRequestFilter):
   - Match prefix `/api/v1/plugins/runtime/{pluginKey}/`.
   - Xác thực `plugin_token` (tái dùng `PluginRuntimeGatewayService.verifyPluginToken`) hoặc session token; lấy tenant/user/permission từ token đã xác thực, không tin header client.
   - Kiểm tra `tenant_plugins` của `(tenantId, pluginKey)` phải `ACTIVE`; nếu không → 403 `PLUGIN_DISABLED_FOR_TENANT`/`PLUGIN_INPROCESS_DISABLED`.
   - Rewrite URI: bỏ `/api/v1/plugins/runtime/{pluginKey}`; giữ query; set property `openerp.plugin.inprocess.key`.
   - Với asset `/main.js`, `/remoteEntry.js`, `/chunk-*.js`, route sang `PluginInProcessAssetResource` thay vì rewrite API.
2. **`InProcessTenantContextFilter`** (SDK, `@Priority(AUTHENTICATION)`):
   - Trong `SINGLE_COMPANY`, đọc `InProcessRequestContext` (interface do Core cung cấp, CDI bean) thay vì header.
   - Populate `TenantContext` (tenantId, userId, roles, roleIds, permissions, branchIds, platform, serviceToken).
   - Trong `SAAS`, filter cũ `TenantContextFilter` giữ nguyên; filter mới không active.
3. **`InProcessPluginDataTransport`** (SDK `PluginDataClient` transport SPI):
   - `PluginDataClient` gọi `PluginDataTransport.execute/executeBatch`.
   - SaaS: `GrpcPluginDataTransport` (hiện tại).
   - Single-company: `InProcessPluginDataTransport` inject Core `PluginDataExecutor`, tạo `PluginServiceIdentity` từ `TenantContext` + pluginKey, gọi trực tiếp; `PluginDataExecutor` vẫn set tenant GUC/search_path, kiểm tra cross-plugin WRITE, idempotency.
   - Không bypass authorization: identity lấy từ token/filter, không từ tham số plugin.
4. **`PluginInProcessAssetResource`**:
   - `GET /api/v1/plugins/runtime/{pluginKey}/{path}` cho asset; đọc classpath `META-INF/plugin-ui/{pluginKey}/{path}`; content-type theo đuôi; cache immutable; chặn `..`.
5. **`PluginInProcessHealthCheck`**:
   - `@Readiness`; kiểm tra default plugin `tenant_plugins` ACTIVE + circuit state; trả `DOWN` nếu plugin default fail nhưng **không** làm Core liveness DOWN.
6. **`PluginInProcessGuard`**:
   - Bao quanh dispatch plugin resource (filter/exception mapper); bắt `Throwable`; map lỗi plugin → 503 `PLUGIN_INPROCESS_UNAVAILABLE`; circuit breaker per plugin (5 lỗi/60s → open 60s); health ghi nhận.
7. **`PluginInProcessInventoryResource`**:
   - `GET /api/v1/plugins/inprocess/inventory` (tenant token + `core:plugin:read`); trả plugin key/version/status/health/entities/migrations/last error.

### 2.4. Lifecycle in-process

| Thao tác | Hành vi |
| :--- | :--- |
| Install | `PluginLifecycleService.install` dùng `PluginRuntimeStrategy`; in-process strategy: provision schema + migrate + **không deploy container** + health = local inventory/DB + tenant bootstrap qua HTTP nội bộ + permission/entity + ACTIVE. `deployRef` lưu `{"runtime":"inprocess","pluginKey":"catalog","version":"1.0.10"}`. |
| Enable/Disable | Chỉ đổi `tenant_plugins.status`; gate filter chặn/cho request; không start/stop process. |
| Upgrade | Bundle mới + restart; `tenant_plugins` giữ; migration tenant chạy qua `PluginMigrationExecutor`; rollback = restore backup + image cũ (ADR-003). |
| Uninstall | Ledger `UNINSTALLED`; gate chặn; schema giữ (không drop) để tránh mất dữ liệu; audit. |
| Provision default | `PluginProvisioningService` giữ nguyên; strategy in-process bỏ bước deploy container; vẫn permission/entity/migration. |
| Health | `tenant_plugins.status=ACTIVE` + plugin endpoint local; default plugin fail → readiness `DOWN` (plugin), Core `UP`. |

**Không hot-unload class:** disable chỉ ngừng route; upgrade cần restart; memory leak được giới hạn bởi restart. Ghi rõ trong operator runbook.

### 2.5. Entity Registry và migration

- `plugin.json` vẫn là nguồn entity/migration/permission/UI manifest.
- `PluginEntityRegistrar` đăng ký entity vào `sys_entity_registry` như SaaS; `EntityRegistryService` vẫn quét `@RegisterEntity` Core.
- `PluginMigrationExecutor` vẫn chạy migration vào schema `tenant_<id8>_<plugin>` bằng Core datasource; không thay đổi.
- `plugin.json` migrations có checksum; bundle `plugin-migrations/` chứa file; installer/bundle verify checksum trước khi load; migration mismatch fail `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`.
- Không fork schema; Flyway Core vẫn 55 migration + migration mới của Sprint 20; plugin schema vẫn tách theo tenant/plugin.

### 2.6. Cô lập tenant

| Rủi ro | Kiểm soát |
| :--- | :--- |
| Plugin in-process dùng static/global state | SDK governance: cấm static mutable; review; `TenantScopedCache` cho cache; test cross-tenant |
| Plugin tự mở datasource | SDK không cấp `DataSource`; plugin chỉ có `PluginDataClient`; build guard cấm `javax.sql.DataSource`/`quarkus-jdbc-*` trong plugin JAR (trừ SDK) |
| Tenant context giả | `InProcessContextFilter` lấy từ Core `TenantRequestContext` đã xác thực; không đọc header client |
| Cache/key thiếu tenant | `TenantScopedCache` prefix tenant; test hai tenant cùng key |
| Cross-plugin write | `PluginDataExecutor` giữ kiểm tra mode READ/WRITE và `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` |
| RLS/GUC | `PluginDataExecutor.configureSession` set `search_path`, `app.current_tenant_id`, `app.tenant_id`, statement timeout; test cross-tenant 0 dòng |

### 2.7. Data gateway in-process

- Interface giữ nguyên: `execute(identity, queryId, requestId, params, idempotencyKey)`, `executeBatch(identity, statements, idempotencyKey)`, error code `PluginDataException`.
- `PluginServiceIdentity` lấy từ `TenantContext` (tenantId, pluginKey, scope, permissions) do Core xác thực; không nhận từ body/query.
- `timeout`, `maxRows`, idempotency, cross-plugin read-only, cache invalidation giữ nguyên.
- `SAAS`: `PluginDataClient` dùng gRPC + mTLS + service token như hiện tại; `PluginDataGatewayClient` và `PluginDataGrpcService` không đổi.
- Không có "đường tắt" gọi thẳng bảng plugin khác; mọi cross-plugin vẫn qua `PluginDataExecutor`/gateway contract.

### 2.8. Failure isolation và classloading

| Tình huống | Hành vi |
| :--- | :--- |
| Xung đột thư viện | Build distribution fail (Maven Enforcer dependencyConvergence; plugin shaded/relocated; Core BOM thắng); không phát hành bundle lỗi |
| Plugin không tương thích Core | `plugin.json.core_version_compatibility` kiểm tra lúc build/install; fail `PLUGIN_CORE_VERSION_INCOMPATIBLE`; bundle manifest pin |
| Plugin lỗi khởi động/seed | Bọc trong `PluginInProcessLifecycle` try/catch; set `tenant_plugins.last_error_code`; health plugin DOWN; Core vẫn UP; không rollback toàn app |
| Plugin lỗi request | `PluginInProcessGuard` map 503; circuit breaker; log có pluginKey/tenant; không lộ stacktrace |
| Memory leak | Không hot-unload; restart định kỳ theo runbook; theo dõi `memory.peak`; nếu plugin gây leak, disable + restart |
| Plugin treo | Timeout HTTP/JAX-RS; circuit breaker; health DOWN; không block toàn bộ event loop (blocking resource) |
| Asset lỗi | 404/503 `PLUGIN_INPROCESS_ASSET_NOT_FOUND`; không ảnh hưởng Core |

**Giới hạn đã biết:** một plugin có thể tiêu tốn CPU/heap của Core; không cô lập process. Vì vậy default bundle phải được chọn theo ngân sách RAM (SOL mục 4.2) và QA đo. Nếu plugin không ổn định, fallback là sidecar process trong cùng container (xem mục 5) hoặc loại khỏi bundle.

### 2.9. Đóng gói, version pin, toàn vẹn

- `onprem-bundle.json` (trong bundle) chứa:
  - `bundle_version`, `app_version`, `core_version`, `flyway_max_version`, `created_at`.
  - `plugins[]`: `key`, `version`, `jar_sha256`, `manifest_sha256`, `migrations_sha256`, `ui_sha256`, `core_version_compatibility`, `default` (bool), `distribution.type` (`IN_PROCESS`).
  - `images[]`: `backend`, `web`, `proxy`, `postgres`, `redis` với digest.
- Build bundle:
  1. Build Core JAR + plugin JAR + plugin UI.
  2. Build `openerp-backend-onprem` Quarkus app; chạy test khói in-process.
  3. Copy migrations vào `/opt/openerp/plugin-migrations/<key>/`; UI vào `META-INF/plugin-ui/<key>/`.
  4. Build image `openerp-backend-onprem:<version>@sha256:<64-hex-digest>`.
  5. `docker save` 5 image; tạo `manifest.json`, `SHA256SUMS`; nén ≤8 GiB.
- Installer verify `SHA256SUMS` + manifest trước `docker load`; sau load kiểm tra image ID/digest; thiếu image fail trước khi tạo container.
- Không có registry/image builder trên máy khách; `pull_policy: never`; không outbound.

### 2.10. `SAAS` path không bị ảnh hưởng

| Hạng mục | `SAAS` |
| :--- | :--- |
| Runtime | Plugin container như hiện tại; `ProcessPluginRuntimeDeployer` docker/kubernetes |
| Gateway | gRPC `PluginDataServiceGrpc` + mTLS + service token; `PluginDataGatewayClient` |
| Image | Plugin image prebuilt/pin; backend SaaS image giữ storage provider hiện hành |
| Schema | Cùng Flyway Core + plugin migration tenant; không fork |
| UI | Plugin UI container asset qua runtime gateway; không đổi contract |
| Feature flag | `openerp.plugin.runtime.mode=container` (mặc định `SAAS`); `inprocess` chỉ on-prem |
| Regression | AC-S20-12: 2 tenant BUSINESS, tenant selection, RLS, platform admin, plugin-container Pass |

- `SINGLE_COMPANY` và `SAAS` dùng cùng `PluginLifecycleService`/`PluginProvisioningService`; chỉ strategy deploy/transport/filter khác.
- Không đổi `PluginDataServiceGrpc` proto; `SAAS` không cần build lại contract.

### 2.11. Bảng chứng minh 8 ràng buộc Q3 (CONF mục 4.2)

| # | Ràng buộc | Cách đáp ứng | Trạng thái |
| ---: | :--- | :--- | :--- |
| 1 | Chỉ `SINGLE_COMPANY` in-process; `SAAS` giữ container/gRPC/mTLS | `openerp.plugin.runtime.mode` + image riêng; `ProcessPluginRuntimeDeployer`/gateway giữ nguyên cho SaaS | Đã chứng minh một phần: S6 9/9 container healthy + catalog gRPC/mTLS 200; token enforcement chưa chạy |
| 2 | Plugin là module độc lập; Core không compile-time phụ thuộc | Core POM không dependency plugin; distribution module compose; plugin giữ manifest/migration/UI | Đã chứng minh: S1/S5 build Core JAR + 6 plugin JAR, app start |
| 3 | Entity Registry đầy đủ; schema/migration do Core | `PluginEntityRegistrar`, `PluginMigrationExecutor`, `sys_entity_registry`, `plugin_schema_history` giữ nguyên | Đã chứng minh: S5 install 6 plugin, registrar ghi entity từng plugin |
| 4 | Cô lập tenant/RLS; không static/global | `PluginDataExecutor` GUC/search_path + role tenant; `TenantScopedCache`; test cross-tenant | Đã chứng minh một phần: S2 cross-tenant A/B và cross-plugin write deny; transport production chưa |
| 5 | Failure isolation/classloading | Build-time composition, Enforcer, circuit breaker, health, plugin seed try/catch; không hot-unload | Đã chứng minh một phần: S1/S4/S7; `InProcessPluginRuntimeStrategy` thật và guard production chưa |
| 6 | Data gateway in-process adapter, giữ contract/quyền | `PluginDataTransport` + `InProcessPluginDataTransport`; identity từ context; cross-plugin WRITE deny | Đã chứng minh một phần: S2 dùng spike client; production transport chưa |
| 7 | Bundle version pin, toàn vẹn, nâng cấp; không registry/builder | `onprem-bundle.json`, SHA-256, digest, `docker save/load`, no build/push | Đã chứng minh một phần: 6/6 image build, no registry; `docker save/load` offline chưa |
| 8 | Không chứng minh được → blocker PM | Mục 5 spike/blocker; không hạ guardrail | Quy định |

### 2.12. Kết quả spike S1–S7 và remediation (2026-12-07)

Mục này là **Self-reviewed** theo work order W1: `sdlc-architect` tự đối soát file thật trong `logs/sprint20-spike/`. Đây không phải review kỹ thuật độc lập, không phải QA sign-off và không thay PM chốt Design ready.

#### 2.12.1. Bảng verdict S1–S7

| Mã | Verdict | Bằng chứng đã đối soát | Điều kiện/caveat còn lại |
| :--- | :--- | :--- | :--- |
| S1 | **Pass** | `s1-build-catalog-java.log` BUILD SUCCESS, Jandex Core 610 classes; `s1-serve6.log` app start, 55 migration, Entity Registry; `s1-catalog-gateway.json` HTTP 200, 5 type; `s1-catalog-direct.json` | Còn warning split-package `com.vn9melody.openerp.plugin.data.v1` giữa Core và SDK; JAR Core được cài tay vào Maven local, production phải qua reactor/publish |
| S2 | **Pass** | `s2-permission-denied.json` 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `s2-no-tenant.json` 401; `s2-cross-tenant-A.json` có `SPIKE_ONLY_A`, `s2-cross-tenant-B.json` 5 type hệ thống và không có `SPIKE_ONLY_A`; `s2-cross-plugin-write.json` 403 `PLUGIN_DATA_CROSS_PLUGIN_WRITE_DENIED` | Probe dùng `SpikeInProcessDataClient`, chưa chứng minh transport production `InProcessPluginDataTransport` dưới tải/transaction thật |
| S3 | **Pass HTTP, Partial tổng thể** | `s3-main.js` 791.448 byte, `application/javascript`; gateway API 200; `s1-serve6.log` có `INPROCESS_ASSET plugin=catalog path=main.js` | **0 `console.error` chưa đo bằng browser**; bundle có 2 chuỗi `console.error` tĩnh (Angular runtime), QA phải đo console thực khi chạy luồng, không đếm chuỗi trong file |
| S4 | **Pass (spike noop)** | `s4-install-1.json` đủ 9 bước `PRE_FLIGHT…ACTIVATE`; `s4-install-2.json` 409 `PLUGIN_ALREADY_INSTALLED`; `s4-inventory.json` `ACTIVE`, schema `tenant_11111111_catalog` | `runtime":"noop"` là deployer spike; **chưa chứng minh `InProcessPluginRuntimeStrategy` thật** và `deployRef` `{"runtime":"inprocess"}` |
| S5 | **Pass có điều kiện môi trường, Partial cho AC-S20-03** | `s5-idle-stats.csv` 400 MiB; `s5-cgroup.txt` idle peak 509,2 MiB, peak 553,8 MiB, swap 0, `oom_kill=0`; `s5-load-summary.txt` 815/815 HTTP 200; `s5-run-local3.log` employee/attendance ACTIVE, `s5-install-employee-5.json`, `s5-install-attendance-5.json` | Host đo **8 vCPU/7,31 GiB**, không phải 16 GiB; load chỉ catalog read + inventory, không phải E2E form submit/workflow approve/document/backup; `s5-inventory2.json` chỉ có 4 plugin (snapshot cũ), không có ảnh inventory 6 plugin tại thời điểm load |
| S6 | **Pass smoke, Partial cho AC-S20-12** | `s6-containers.txt` 9/9 plugin container healthy; `s6-catalog-container.json` 200, 5.818 byte qua gRPC+mTLS; `task577-583-build-all.log` 6/6 image build; `plugin-images/manifest.json` `built=6 failed=0` | `openerp.plugin.data.require-token=false` (metadata fallback như dev); chưa chạy full 2-tenant/RLS/UI E2E; image chỉ có local content digest, chưa push registry nên chưa có `RepoDigest` để pin offline bundle |
| S7 | **Pass** | `s1-serve6.log` `MIGRATION_GUARD_START` → `MIGRATION_GUARD_OK ... ordering=before-flyway-migrate` → `MIGRATION_GUARD_MIGRATE_DONE`; `s7-negative-db-ahead.log` fail `MIGRATION_GUARD_DB_AHEAD_OF_APP`; `s7-negative-baseline.log` fail `MIGRATION_GUARD_BASELINE_FORBIDDEN` | Spike dùng `SpikeMigrationGuard @StartupEvent` + `migrate-at-start=false`; production `GuardedFlywayMigrationStrategy`/`MigrationRunner` tương đương **chưa implement**, chỉ chứng minh cơ chế ordering |

#### 2.12.2. Đánh giá B-01 và B-02

| Blocker | Kết luận review | Căn cứ |
| :--- | :--- | :--- |
| B-01 build-time composition | **Không còn blocker kiến trúc.** Đã chứng minh compose Core JAR + plugin JAR + Quarkus index, app start, endpoint trả response, install in-process, 6 plugin build sau khi xử lý xung đột composition | S1, S4, S5; caveat: spike loại `application.properties`/bootstrap resource bằng thao tác tay, production phải có build guard D-01/D-02 |
| B-02 RAM | **Chưa đủ để chốt AC-S20-03; AC-S20-03 = Not Run.** Số đo rất thấp so với ngưỡng nhưng sai cấu hình host và chưa E2E; **không đổi ngưỡng 4/10 GiB**, QA phải đo lại trên 8 vCPU/16 GiB | S5; `s5-cgroup.txt` ghi rõ host 7,31 GiB; `s5-load-summary.txt` chỉ catalog read + inventory |

#### 2.12.3. Quyết định remediation D-01…D-07

| Mã | Phát hiện | Quyết định thiết kế | Trách nhiệm | Điều kiện kiểm chứng khi code |
| :--- | :--- | :--- | :--- | :--- |
| D-01 | 5 plugin trùng `POST /internal/tenant` | Canonical bootstrap: `POST /internal/plugins/{pluginKey}/tenant/bootstrap` cho cả container và in-process. Đường ngoài in-process: `POST /api/v1/plugins/runtime/{pluginKey}/internal/tenant/bootstrap`; gate rewrite sang path canonical của plugin. Core sở hữu route, service token, tenant và trạng thái ledger; plugin chỉ sở hữu payload/seed nghiệp vụ. Hai path cũ `/internal/tenant` và `/internal/tenant/bootstrap` thành alias deprecated chỉ active ở container (`@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="container", enableIfMissing=true)`), bỏ ở major kế tiếp. `plugin.json` thêm `bootstrap_path` tùy chọn; Core đọc manifest, thiếu key thì fallback legacy cho plugin N-1 | Core: `PluginTenantBootstrapService`; Plugin: 5 bootstrap resource | Build distribution 6 plugin không còn duplicate endpoint; mỗi plugin bootstrap đúng 1 lần; alias legacy chỉ có trong container; Core gọi path mới; service token sai bị 401; proxy chặn `/internal/*` từ ngoài |
| D-02 | `application.properties` plugin rò `quarkus.rest.path` | Plugin library JAR (`classifier=lib`) **không chứa** `application.properties` root và `META-INF/microprofile-config.properties`; distribution là nguồn config runtime duy nhất. Default riêng plugin đặt tại `META-INF/openerp/plugin-config/<pluginKey>.properties`, được build merge vào config distribution dưới prefix đã kiểm (`<pluginKey>.*`, `openerp.plugin.<pluginKey>.*`). Cấm mọi key `quarkus.*` và các key dùng chung `plugin.key`/`plugin.scope`/`plugin.tenant-id` trong artifact plugin. Attendance bỏ `quarkus.rest.path` và khai báo `@Path` tường minh `/api/v1/attendance/...` (URL ngoài không đổi) | Distribution build; từng plugin POM; attendance | Build guard `scripts/onprem/check-plugin-jar.mjs` fail nếu JAR lib chứa config bị cấm; boot 6 plugin không bị prefix toàn cục; `/api/v1/catalog/types` và `/api/v1/attendance/admin/...` đúng; không có `quarkus.*` trong JAR plugin |
| D-03 | Gate `@PreMatching` chạy trước `TenantGucFilter`/auth | Gate là **một điểm xác thực duy nhất** cho request plugin in-process: verify Core tenant JWT hoặc service token, kiểm `tenant_plugins` `ACTIVE`, set request property bất biến `openerp.plugin.inprocess.dispatch=true` + identity, rồi rewrite URI. `TenantGucFilter` kiểm property này và **return sớm** (không đòi Bearer, không mở transaction/GUC/role); nếu property có mà identity không hợp lệ thì fail closed 401/403. Không đọc header client. `TenantRequestPolicy` giữ nguyên allowlist `api/v1/plugins/runtime`; nhánh property là bổ sung, không hạ guardrail. Proxy chỉ phơi `/plugins-runtime/*`; `/api/v1/<plugin>` trực tiếp chỉ từ loopback/container network hoặc service token | Core gate/filter | Không token → 401; token sai → 401; tenant sai/plugin tắt → 403; circuit open → 503; bootstrap token sai → 401; request rewrite không tạo GUC/role `openerp_app`; permission filter vẫn 403; cross-tenant 0 dòng; asset anonymous nhưng API plugin vẫn cần token |
| D-04 | `TenantDatasourceService` cấp schema cho role `tenant_<id8>_<plugin>_app` nhưng executor chạy qua connection `openerp_app` | Không cấp quyền `openerp_app` trên schema tenant. `TenantDatasourceService` tạo role `tenant_<id8>_<plugin>_app` (khuyến nghị `NOLOGIN` cho in-process), grant quyền schema như hiện tại và **grant role này cho user provisioning/owner** để được `SET LOCAL ROLE`. `PluginDataExecutor` dùng connection riêng không join request transaction (`TransactionRequirement.OFF`/connection mới), set `search_path` + tenant GUC, rồi `SET LOCAL ROLE <tenant>_<id8>_<plugin>_app`; kết thúc transaction/reset role. Lifecycle install/migrate dùng connection provisioning/owner, không dùng `openerp_app`. Backfill `PluginRoleBackfillJob` chạy idempotent khi `SINGLE_COMPANY`, đọc `tenant_plugins.storage_schema` để cấp lại grant cho installation cũ | Core datasource + executor; provisioning | `current_user` trong query plugin = `tenant_..._app`; `openerp_app` bị `permission denied` trên schema tenant; cross-tenant/cross-plugin deny; install/upgrade vẫn Pass; RLS bảng public giữ nguyên; job backfill không tạo role trùng |
| D-05 | Thiếu `plugin_versions` cho employee/attendance | `OnpremPluginCatalogSeeder` chạy **trước** `PluginProvisioningService`, upsert `plugin_catalog` + `plugin_versions` cho mọi plugin bundle, gồm employee 1.2.2 và attendance 1.0.2, với `manifest` đầy đủ entity/migration/ui/permission/query và `distribution.type=IN_PROCESS`, `catalog_status=ACTIVE`, `default_install`/`locked` theo bundle. `onprem-bundle.json` pin `key`, `version`, `jar_sha256`, `manifest_sha256`, `migrations_sha256`; seeder verify checksum manifest/plugin.json. Không seed tay, installer không ghi DB | Core seeder; bundle build | DB trống + bundle: có đủ row version trước provisioning; install employee/attendance Pass; restart idempotent không nhân đôi; checksum sai fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`; thiếu `plugin.json` fail `PLUGIN_CATALOG_SEED_FAILED` |
| D-06 | S5 đo trên host 7,31 GiB, load chưa E2E | Giữ nguyên ngưỡng AC-S20-03 (idle ≤4 GiB, peak ≤10 GiB, swap ≤1 GiB). S5 chỉ là feasibility; AC-S20-03 **Not Run** đến khi QA đo trên VM 8 vCPU/16 GiB với E2E 25 phiên/60 s gồm đăng nhập, catalog CRUD, form submit, workflow approve, mở/xuất tài liệu, backup; lấy `docker stats` ×10, `memory.peak`, swap, `oom_kill`, đếm 5xx; ghi min/max/median. Không tự giảm AC; nếu vượt, PM/khách quyết giảm bundle hoặc nâng Q1/Q10 | QA + PM | TR-S20-001 có số đo target hardware; nếu vượt ngưỡng phải ghi rõ và có quyết định, không bỏ qua |
| D-07 | `plugin.fanout-token` rỗng làm app không start | Đổi mọi khai báo fanout token sang `Optional<String>` **không default**; thiếu key = event publishing tắt (best-effort, log debug) và internal auth **deny** (fail closed). On-prem installer sinh `plugin_fanout_token` ≥32 ký tự, file 0600, mount read-only; distribution map cùng secret cho `openerp.plugin.fanout.token` và alias `plugin.fanout.token`; không hardcode default/dev secret, không đưa vào ảnh. In-process ưu tiên gọi Core service trực tiếp; nếu vẫn dùng HTTP nội bộ thì dùng token sinh tại chỗ hoặc service JWT ngắn hạn | Core config; installer; SDK | App start khi key vắng mặt; publish skip không lỗi; internal endpoint reject token rỗng; token sinh tại chỗ được chấp nhận; grep config/log/`docker inspect` không có `dev-fanout-token`; AC-S20-07 Pass |

#### 2.12.4. Điều kiện chuyển sang code

1. D-01…D-05, D-07 phải nằm trong item code trước khi Developer bắt đầu: `TASK-591` (D-01, D-03, D-04, D-05, D-07), `TASK-592` (D-02, D-05), `TASK-584` (D-07 secret installer), `TASK-586`/FEAT-66 (D-07 mount, D-06 measurement); không coi spike là code production.
2. D-06 chỉ chặn AC-S20-03, không chặn Design ready; QA phải ghi `Not Run` nếu chưa có VM đúng cấu hình.
3. Không dùng lại thao tác tay của spike (cắt `application.properties`/bootstrap resource khỏi JAR, grant tạm `openerp_app`, seed fixture tay, `runtime=noop`); mọi thứ phải qua build guard/seeder/role strategy ở trên.
4. Reviewer kỹ thuật xác nhận thiết kế đủ để code; **không tuyên bố Design ready, không đánh Pass QA**.

### 2.13. Contract triển khai bắt buộc D-01…D-07

Mục này chuẩn hóa các quyết định remediation thành contract để Developer code trực tiếp; §2.12 giữ vai trò log bằng chứng. Mọi mục dưới đây là **đề xuất bắt buộc** cho bundle on-prem, không phải hiện trạng đã kiểm chứng.

#### 2.13.1. D-01 — Bootstrap tenant canonical

| Hạng mục | Contract |
| :--- | :--- |
| Path canonical trong plugin | `POST /internal/plugins/{pluginKey}/tenant/bootstrap` |
| Path ngoài in-process | `POST /api/v1/plugins/runtime/{pluginKey}/internal/tenant/bootstrap`; gate rewrite sang path canonical của plugin, giữ body/query |
| Mapping gate | `rest=/internal/tenant/bootstrap` → `/internal/plugins/{pluginKey}/tenant/bootstrap`; các path `/api/...` giữ nguyên sau khi strip prefix runtime; path `/internal/*` khác không map thì 404 |
| Alias legacy | `POST /internal/tenant` và `POST /internal/tenant/bootstrap` chỉ active ở container bằng `@IfBuildProperty(name="openerp.plugin.runtime.mode", stringValue="container", enableIfMissing=true)`; đánh dấu deprecated, bỏ ở major kế tiếp |
| Manifest | `plugin.json` thêm `bootstrap_path` tùy chọn; Core đọc manifest; thiếu key thì fallback legacy cho plugin N-1 |
| Sở hữu | Core sở hữu route, service token, tenant context và trạng thái ledger; plugin chỉ sở hữu payload/seed nghiệp vụ |
| Auth | Plugin service token do Core cấp; sai hoặc thiếu → 401 `UNAUTHORIZED` với `params: { plugin_key }`; tenant/plugin không hợp lệ → 403 `PLUGIN_DISABLED_FOR_TENANT`; proxy chặn `/internal/*` từ ngoài |
| Trạng thái cho phép | `tenant_plugins.status` của chính plugin được phép `INSTALLING`/`UPGRADING`; bootstrap xong mới chuyển `ACTIVE` |

#### 2.13.2. D-02 — Cô lập config plugin và build guard

| Hạng mục | Contract |
| :--- | :--- |
| Plugin library JAR | Artifact `classifier=lib` **không chứa** `application.properties` ở root và **không chứa** `META-INF/microprofile-config.properties` |
| Default config riêng plugin | Chỉ đặt tại `META-INF/openerp/plugin-config/<pluginKey>.properties`; distribution merge vào config runtime dưới prefix allowlist `openerp.plugin.<pluginKey>.*` và `<pluginKey>.*` |
| Key cấm trong artifact plugin | Mọi key `quarkus.*`; các key dùng chung `plugin.key`, `plugin.scope`, `plugin.tenant-id`; key toàn cục không có prefix plugin |
| Attendance | Bỏ `quarkus.rest.path`; khai báo `@Path("/api/v1/attendance/...")` tường minh; URL ngoài không đổi |
| Build guard | `node scripts/onprem/check-plugin-jar.mjs <jar...>` fail exit khác 0 và liệt kê file/key vi phạm; CI build distribution chạy trước khi tạo bundle/`docker save` |
| Nguồn config runtime | Chỉ `deployments/onprem/backend-bundle/src/main/resources/application.properties` (distribution); plugin JAR không được ghi đè |

#### 2.13.3. D-03 — Một điểm xác thực cho request plugin in-process

| Bước | Contract |
| :--- | :--- |
| 1 | `PluginInProcessGateFilter` (`@PreMatching`) là điểm xác thực duy nhất: chấp nhận Core tenant JWT hoặc plugin service token do Core cấp; **không đọc** `X-Tenant-Id`, `X-User-Id`, `X-Permission` từ client |
| 2 | Kiểm `tenant_plugins(tenantId, pluginKey).status=ACTIVE`; sai → 403 `PLUGIN_DISABLED_FOR_TENANT`; plugin không có trong bundle → 404 `PLUGIN_INPROCESS_NOT_BUNDLED`; circuit open → 503 `PLUGIN_INPROCESS_CIRCUIT_OPEN` |
| 3 | Set request property bất biến `openerp.plugin.inprocess.dispatch=true`, `openerp.plugin.inprocess.key` và `openerp.plugin.inprocess.identity` đã xác thực; filter sau không được ghi đè |
| 4 | Rewrite URI sang `/api/v1/<pluginPath>`; giữ query; asset đi nhánh `PluginInProcessAssetResource` |
| 5 | `TenantGucFilter` kiểm property dispatch; nếu `true` thì **return sớm**, không đòi Bearer, không mở transaction/GUC/role; nếu property có mà identity thiếu/không hợp lệ → 401 `UNAUTHORIZED` (fail closed) |
| 6 | `TenantRequestPolicy` giữ allowlist `api/v1/plugins/runtime`; nhánh property là bổ sung, không thay allowlist và không hạ guardrail |
| 7 | Proxy chỉ phơi `/plugins-runtime/*`; `/api/v1/<plugin>` trực tiếp chỉ từ loopback/container network hoặc service token |
| 8 | Asset tĩnh GET anonymous (rate limit); API/internal luôn cần token; bootstrap theo D-01 |

#### 2.13.4. D-04 — Role/schema cho data executor in-process

| Hạng mục | Contract |
| :--- | :--- |
| Role tenant plugin | `tenant_<id8>_<plugin>_app`; khuyến nghị `NOLOGIN` cho in-process |
| Grant | `TenantDatasourceService` grant quyền schema cho role như hiện tại và grant role này cho user provisioning/owner để được `SET LOCAL ROLE`; **không** grant `openerp_app` trên schema tenant |
| Executor | `PluginDataExecutor` dùng connection riêng không join request transaction (`TransactionRequirement.OFF` hoặc connection mới), set `search_path`, tenant GUC, rồi `SET LOCAL ROLE <tenant>_<id8>_<plugin>_app`; reset/close cuối transaction |
| Lifecycle | Install/migrate dùng connection provisioning/owner; không dùng `openerp_app` |
| Backfill | `PluginRoleBackfillJob` idempotent chạy khi `SINGLE_COMPANY`, đọc `tenant_plugins.storage_schema` và cấp lại grant cho installation cũ; không tạo role trùng |
| Kiểm chứng | `current_user` trong query plugin = `tenant_..._app`; `openerp_app` bị `permission denied` trên schema tenant; cross-tenant/cross-plugin deny; RLS bảng public giữ nguyên |

#### 2.13.5. D-05 — Seeder catalog và checksum bundle

| Hạng mục | Contract |
| :--- | :--- |
| Thời điểm | `OnpremPluginCatalogSeeder` chạy **trước** `PluginProvisioningService` trong `OnpremBootstrapService` hoặc qua `@Priority` thấp hơn |
| Nguồn | `OPENERP_BUNDLE_MANIFEST` (mặc định `/opt/openerp/onprem-bundle.json`) + `plugin.json` trong bundle |
| Row | Upsert `plugin_catalog` + `plugin_versions` cho mọi plugin bundle, gồm employee `1.2.2` và attendance `1.0.2`; `manifest` đầy đủ entities/migrations/ui_manifest/permissions/queries; `distribution.type=IN_PROCESS`; `catalog_status=ACTIVE`; `default_install`/`locked` theo bundle |
| Checksum | `onprem-bundle.json` pin `key`, `version`, `jar_sha256`, `manifest_sha256`, `migrations_sha256`; seeder verify manifest/plugin.json; sai → fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`; thiếu `plugin.json` → fail `PLUGIN_CATALOG_SEED_FAILED` |
| Idempotent | `ON CONFLICT`/find-by-key; restart không nhân đôi; không sửa catalog bị block |
| Cấm | Không seed tay, installer không ghi DB, không đọc registry/mạng |

#### 2.13.6. D-06 — Đo RAM và trạng thái AC-S20-03

| Hạng mục | Contract |
| :--- | :--- |
| Ngưỡng | Giữ AC-S20-03: idle ≤ 4 GiB, peak ≤ 10 GiB, swap ≤ 1 GiB, không OOM kill, không lỗi 5xx |
| Trạng thái | AC-S20-03 **Not Run**; S5 chỉ là feasibility trên host 8 vCPU/7,31 GiB với load catalog read + inventory |
| Điều kiện QA | VM 8 vCPU/16 GiB/160 GiB; E2E 25 phiên/60 giây gồm đăng nhập, catalog CRUD, form submit, workflow approve, mở/xuất tài liệu, backup; lấy `docker stats --no-stream` ×10, `memory.peak`, swap, `oom_kill`, đếm 5xx; ghi min/max/median |
| Quyết định | Nếu vượt ngưỡng, PM/khách quyết giảm bundle hoặc nâng Q1/Q10; Architect không tự hạ AC |

#### 2.13.7. D-07 — Fanout token fail-closed

| Hạng mục | Contract |
| :--- | :--- |
| Kiểu cấu hình | Mọi khai báo `plugin.fanout-token`/`openerp.plugin.fanout.token` dùng `Optional<String>` **không default** |
| Thiếu key | App vẫn start; event publishing tắt (best-effort, log debug); internal auth **deny** (fail closed) |
| Installer | Sinh `plugin_fanout_token` ≥ 32 ký tự, file 0600, mount read-only; không nằm trong image/log |
| Mapping | Distribution map cùng secret cho `openerp.plugin.fanout.token` và alias `plugin.fanout.token` |
| In-process | Ưu tiên gọi Core service trực tiếp; nếu vẫn dùng HTTP nội bộ thì dùng token sinh tại chỗ hoặc service JWT ngắn hạn |
| Kiểm chứng | Start khi key vắng; publish skip không lỗi; internal endpoint reject token rỗng; grep config/log/`docker inspect` không có `dev-fanout-token`; AC-S20-07 Pass |

### 2.14. Design readiness

| Hạng mục | Trạng thái |
| :--- | :--- |
| Sẵn sàng để code | D-01 bootstrap canonical/alias; D-02 cô lập config + `check-plugin-jar.mjs`; D-03 gate single-auth + early-return; D-04 role `SET LOCAL ROLE` + backfill; D-05 seeder/checksum; D-07 `Optional` fanout token; contract distribution build, asset serving, lifecycle strategy tại DES-ARCH-S20-002 1.1. Item nhận: `TASK-591`, `TASK-592`, `TASK-584`, `TASK-586` (FEAT-65/66/68) |
| Chỉ là đo lường QA | D-06/AC-S20-03 RAM/swap/OOM trên 8 vCPU/16 GiB; bundle ≤ 8 GiB; E2E 25 phiên. Item nhận: FEAT-66/AC-S20-03, QA `TP-S20-001`/`TR-S20-001` |
| Chưa chứng minh production | `GuardedFlywayMigrationStrategy`/`MigrationRunner`; `InProcessPluginRuntimeStrategy` thật (không `noop`); `InProcessPluginDataTransport` dưới tải/transaction; gRPC token enforcement; browser 0 `console.error`; full SaaS 2-tenant/RLS/UI E2E |
| Reviewer | Chưa có reviewer kỹ thuật độc lập; §2.12 là **Self-reviewed**; PM/QA chốt Design ready: **Pending** |
| QA | Chưa có TP/TR; **không có QA sign-off** |

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Đánh giá |
| :--- | :--- | :--- |
| A. Plugin container prebuilt | Mỗi plugin 1 container, image pin | Không đạt AC-S20-02 (6+ container) và Q3; cần 5+ image |
| B. Một plugin-host container | 1 container chạy nhiều plugin | Vẫn 6 container; process chung; lifecycle khó; không đạt AC-02 |
| C. Build-time in-process composition | Core + plugin trong 1 Quarkus app | **Chọn**; đạt 4–5 container; giữ module; không socket/registry |
| D. Dynamic JAR classloader | Drop JAR vào Core lúc chạy | Quarkus build-time; classloader/CDI conflict; memory leak; loại |
| E. Copy business code vào Core | Compile trực tiếp | Phá ranh giới; loại |
| F. Sidecar process trong cùng container | Chạy plugin fast-jar như process con trong container backend | Fallback nếu C fail; vẫn 4–5 container; nhưng +RAM, supervisor, health phức tạp; **chưa chọn** |

## 4. Hệ quả

### 4.1. Tích cực

- Đạt topology 4–5 container, không Docker socket/registry/image builder.
- Plugin vẫn là module độc lập; Core không compile-time phụ thuộc plugin.
- Tận dụng `PluginDataExecutor`/migration/entity/permission hiện có; ít thay đổi nghiệp vụ.
- Offline bundle đơn giản: 5 image, không image plugin.
- SaaS giữ nguyên container/gateway/mTLS; một mã nguồn.

### 4.2. Tiêu cực

- Cần refactor build: Core xuất bản JAR thư viện + distribution module; plugin JAR phải Jandex/index; `application.properties`/config phải compose.
- Plugin dependency phải tương thích Core BOM; xung đột thư viện là rủi ro build.
- Không hot-add plugin; thêm plugin = bundle mới + restart.
- Không cô lập process; plugin lỗi/leak ảnh hưởng Core; cần circuit breaker/health/restart.
- UI asset phải đóng gói lại vào Core image; path rewrite/gate filter phải kiểm thử kỹ.
- SDK phải thêm transport/filter in-process; đây là thay đổi contract nội bộ, cần regression SaaS.

### 4.3. Trung tính

- `plugin.json`/manifest không đổi schema; chỉ thêm metadata bundle (có thể dùng file riêng).
- `tenant_plugins.deployRef` thêm runtime `inprocess`; không phá dữ liệu cũ.
- `PluginRuntimeGatewayResource` vẫn tồn tại; ở `SINGLE_COMPANY` nó chuyển sang gate/asset, không gọi HTTP container.

## 5. Điều kiện chuyển / blocker

### 5.1. Spike bắt buộc trước khi code

| Spike | Nội dung | Pass khi | Trạng thái 2026-12-07 |
| :--- | :--- | :--- | :--- |
| S1 | Core xuất JAR + distribution Quarkus app chứa 1 plugin (catalog) | App start; `/api/v1/catalog/types` trả response; không duplicate bean; Jandex/index OK | **Pass**; còn split-package warning Core/SDK cần xử lý trước bundle |
| S2 | In-process context + data transport | Tenant context/permission đúng; `PluginDataExecutor` nhận identity; cross-tenant 0 dòng; cross-plugin write deny | **Pass**; transport production chưa thay thế spike client |
| S3 | Plugin UI asset + path rewrite | Browser load `/plugins-runtime/catalog/main.js`; API qua gateway path; 0 console.error | **Pass HTTP; Partial** vì 0 console.error chưa đo browser |
| S4 | Install/provision in-process | `PluginLifecycleService.install` không deploy container; migration/entity/permission ACTIVE; rerun idempotent | **Pass với deployer noop spike**; `InProcessPluginRuntimeStrategy` thật chưa chứng minh |
| S5 | Đo tài nguyên 6 plugin | Idle ≤4 GiB, peak ≤10 GiB trên 8 vCPU/16 GiB; không OOM | **Pass có điều kiện môi trường**; host 7,31 GiB, AC-S20-03 vẫn Not Run |
| S6 | SaaS regression | Plugin-container + gRPC + mTLS vẫn Pass; schema/Flyway giống | **Pass smoke**; token enforcement và full 2-tenant E2E chưa chạy |
| S7 | Migration guard ordering | Guard chạy trước Flyway; từ chối DB > app; không auto-baseline | **Pass**; production strategy tương đương chưa implement |

### 5.2. Blocker

- B-01 (build-time composition): **không còn blocker kiến trúc** sau S1/S4/S5; điều kiện còn lại là D-01…D-05, D-07 phải vào build/code có kiểm chứng, không dùng thao tác tay của spike. Nếu Developer không reproduce được distribution build sạch trong item code, PM mở lại B-01 với dữ liệu build thật.
- B-02 (RAM): **AC-S20-03 = Not Run**, chưa đủ dữ liệu để chốt, nhưng không chặn Design ready; QA phải đo trên 8 vCPU/16 GiB với E2E 25 phiên. Nếu vượt ngưỡng, PM/khách quyết giảm bundle hoặc nâng Q1/Q10; Architect không tự hạ.
- B-03 (S2/S3 fail): S2 Pass; S3 mới Pass HTTP, còn rủi ro filter/rewrite và console browser. Nếu QA browser fail, xử lý theo D-03/D-02 trong item code; không đổi AC-02/05/06.
- Nếu plugin JAR không tương thích (POI/Jackson/Redis) → loại plugin khỏi default bundle hoặc shade/relocate; ghi rõ.

## 6. Kiểm chứng

| Mã | Cách kiểm | Kỳ vọng |
| :--- | :--- | :--- |
| V-01 | `docker ps` trên máy on-prem | Không container plugin; 4–5 container |
| V-02 | Log/build trong installer | Không `docker build/push`, không registry, không socket |
| V-03 | Plugin end-to-end: catalog CRUD, org-structure, employee, form submit, workflow approve | Tất cả Pass trên browser/API |
| V-04 | Entity Registry | Mọi entity plugin có trong `sys_entity_registry`; cross-plugin lookup |
| V-05 | Cross-tenant plugin in-process | Tenant A không đọc/ghi dữ liệu tenant B; 0 dòng/403 |
| V-06 | Permission | Thiếu permission → 403; permission đúng → 200 |
| V-07 | Plugin disable | Gate 403 `PLUGIN_DISABLED_FOR_TENANT`; Core vẫn UP |
| V-08 | Plugin lỗi cố ý | 503 `PLUGIN_INPROCESS_UNAVAILABLE`; circuit open; Core health UP; plugin health DOWN |
| V-09 | SaaS regression | 2 tenant, tenant selection, RLS, plugin-container Pass; không H2 |
| V-10 | Schema/Flyway | `SINGLE_COMPANY` vs `SAAS` giống; không fork |

## 7. Đã kiểm chứng / Chưa kiểm chứng

### 7.1. Đã kiểm chứng bằng spike (evidence thật)

- Build-time composition Core JAR + SDK + 1 plugin và 6 plugin; app start; Jandex/Entity Registry; gateway endpoint 200 (`s1-*`, `s5-build-six3.log`).
- In-process identity/permission/tenant (spike client); cross-tenant A/B; cross-plugin write deny (`s2-*`).
- Asset serving HTTP và gateway path rewrite (`s3-main.js`, `s1-serve6.log`).
- Lifecycle install in-process với deployer `noop`, idempotent 409 (`s4-*`).
- 6 plugin build và ACTIVE sau khi seed fixture; RAM/swap/OOM trên host nhỏ (`s5-*`, `s5-run-local3.log`).
- 9/9 plugin container healthy, catalog qua gRPC+mTLS 200; 6/6 image build (`s6-*`, `task577-583-build-all.log`).
- Migration guard ordering và 2 negative case (`s1-serve6.log`, `s7-*`).

### 7.2. Chưa kiểm chứng / phải làm trong code và QA

- Plugin library JAR production không còn config toàn cục; build guard `check-plugin-jar.mjs` (D-02); attendance bỏ `quarkus.rest.path` và khai báo `@Path` tường minh.
- `InProcessPluginRuntimeStrategy` thật (không `noop`), `deployRef` `inprocess`, install/upgrade/uninstall.
- Gate single-auth + `TenantGucFilter` early-return theo property (D-03); 0 `console.error` trên browser; asset/API cho đủ 6 plugin.
- Data executor role `tenant_<id8>_<plugin>_app` (không grant `openerp_app`), `SET LOCAL ROLE`, connection riêng và `PluginRoleBackfillJob` (D-04).
- `OnpremPluginCatalogSeeder` phủ employee/attendance versions, `manifest_sha256`/`migrations_sha256` và checksum fail-closed (D-05).
- Fanout token `Optional<String>` không default; thiếu key = publish tắt + internal auth deny (D-07).
- SaaS token enforcement + full 2-tenant/RLS/UI E2E; image digest/`RepoDigest` cho offline bundle.
- RAM trên VM 8 vCPU/16 GiB với E2E 25 phiên (D-06, AC-S20-03 Not Run); bundle ≤8 GiB; disk sau cài.

- **Không được tuyên bố "in-process production hoạt động"** từ spike; chỉ được nói "feasibility Pass có điều kiện" cho đến khi các mục 7.2 Pass trong QA.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Đề xuất build-time in-process composition; chứng minh ranh giới Core/Plugin, Entity Registry, tenant isolation, data gateway, failure isolation, SaaS path; liệt kê spike/blocker | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
| 1.1 | 2026-12-07 | Design remediation sau spike S1–S7; **hợp nhất D-01…D-07 thành contract bắt buộc tại §2.13**; thêm §2.14 Design readiness; cập nhật B-01 (không còn blocker kiến trúc), B-02 (AC-S20-03 Not Run, giữ ngưỡng 4/10 GiB); cập nhật bảng 8 ràng buộc Q3 theo evidence S1–S7; ghi rõ Self-reviewed và reviewer/PM Pending | `sdlc-architect`, Self-reviewed theo work order W1; reviewer kỹ thuật độc lập/PM/QA chưa chốt Design ready |
