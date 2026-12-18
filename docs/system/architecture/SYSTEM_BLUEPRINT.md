# Bản Thiết Kế Kiến Trúc Hệ Thống (System Architecture Blueprint) — Modular Monolith Cho SME

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ARCH-BLUEPRINT-001 / System Architecture Blueprint / Toàn dự án (kiến trúc đích) |
| Trạng thái / phiên bản / cập nhật | Kiến trúc đích — cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17; **Sprint 22 đang triển khai code (chưa QA Pass)** / 2.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-ba` cập nhật tài liệu / `sdlc-architect` (thiết kế ADR/DES-S22), `sdlc-pm` đối soát; Self-reviewed, chưa có reviewer độc lập |
| Đầu vào | [RAW-S22-001](../../sprints/sprint_22_modular_monolith/01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) §1; [CONF-S22-001](../../sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [ADR-S22-001](../../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DES-ARCH](../../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB](../../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API](../../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI](../../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) 1.0; [DELIVERY-S22-001](../../sprints/sprint_22_modular_monolith/05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0 |
| Đọc trước / đọc tiếp | [AGENTS.md](../../../AGENTS.md) · [sdlc_process.md](../../../.agents/rules/sdlc_process.md) / [create_new_module_guide.md](../../08_developer_guides/create_new_module_guide.md) → [local_setup_guide.md](../../07_deployment_guides/local_setup_guide.md) → [onpremise_deployment_guide.md](../../07_deployment_guides/onpremise_deployment_guide.md) |

> **Phân biệt loại nội dung (theo [documentation_standards.md](../../../.agents/rules/documentation_standards.md) Mục 5):**
> - **Quy định / kiến trúc đích đã được duyệt theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17:** các mục 1–10 của tài liệu này (một backend artifact, một web dist, một PostgreSQL schema `public` + RLS, một Redis, 4 container mặc định, `ModuleRegistry`/`tenant_modules`, cross-module in-process + outbox).
> - **Đã triển khai (baseline trước Sprint 22):** Core Quarkus + 10 module nghiệp vụ trong `plugins/` ở dạng plugin runtime/schema `tenant_<id8>_<plugin>`, gRPC/Kafka cross-plugin, web nhiều project plugin. Không còn là kiến trúc đích.
> - **Đang triển khai (Sprint 22, W1–W10):** code chuyển đổi monolith đang được Developer thực hiện song song; xem [TASK-698](../../sprints/sprint_22_modular_monolith/07_items/TASK-698_W_DOC_rules_blueprint_guides_update.md) và item `FEAT-77…84`. **Chưa có kết quả test/QA cho kiến trúc monolith** — mọi trạng thái triển khai thực tế phải lấy từ `TR-S22-001` canonical, không từ tài liệu này.
> - Các giả định A-S22-01…10 và câu hỏi Q-S22-01…13 trong CONF vẫn **Pending** chờ người dùng xác nhận; tài liệu dùng mặc định thiết kế đã chốt trong DES/DELIVERY.

# Kiến trúc Modular Monolith SME cho Open-ERP

## 1. Mục tiêu và sơ đồ tổng thể

Open-ERP chuyển từ kiến trúc microservice/plugin sang **Modular Monolith phù hợp doanh nghiệp vừa và nhỏ (SME)**: một sản phẩm dễ cài, dễ chạy, dễ vận hành với **4 container mặc định** (`postgres-primary`, `redis`, `backend`, `web`) và một lệnh khởi chạy `npm run sme:up` (alias `make up`). Các giá trị cốt lõi vẫn giữ: multi-tenant `tenant_id` + RLS fail-closed, RBAC, audit, 10 module nghiệp vụ, Entity Registry, 100% i18n, shared UI, stable element ID, table/data-view standards, test PostgreSQL + Redis thật (không H2, không `.spec.ts`).

```mermaid
flowchart TB
    subgraph Client["Client — same-origin"]
        W["Web Angular 22<br/>web dist + 10 module UI tĩnh /modules/&lt;key&gt;/main.js"]
        M["Mobile Ionic 8<br/>API /api/v1/** + module UI tĩnh"]
        PUB["Public form / kiosk / verify<br/>Public surface Bearer"]
    end
    subgraph WEB["web container (nginx)"]
        NG["serve dist tĩnh<br/>/healthz · /api/ proxy · /modules/ static"]
    end
    subgraph BE["Một backend Quarkus (1 artifact fast-jar, HTTP 8088 dev / 8080 prod)"]
        F1["TenantGucFilter (AUTHENTICATION+5)<br/>GUC tenant + SET LOCAL ROLE openerp_app"]
        F2["PublicSurfaceAuthFilter / Session Resource"]
        F3["ModuleAccessFilter (AUTHENTICATION+10)<br/>package→module · tenant_modules · TenantContext"]
        F4["SDK PermissionEnforcementFilter (@RequirePermission)"]
        C["Core: IAM / Onboarding / Platform / Deployment<br/>+ ModuleRegistry · TenantModuleService · Audit"]
        MOD["10 module in-process<br/>catalog, org-structure, employee, form, workflow,<br/>attendance, document-template, in-app-notification,<br/>office-webapp, inventory"]
        EV["ModuleEventDispatcher + ModuleEventRelayJob<br/>module_outbox_events (in-process)"]
        PU["10 PU pu-* @PersistenceUnit<br/>UnifiedTenantConnectionProvider<br/>public + GUC + ROLE openerp_app"]
    end
    W --> NG
    M --> NG
    NG -->|"/api/ + Bearer"| F1
    PUB -->|"/api/v1/public/**"| F2
    F2 --> F1
    F1 --> F3 --> F4 --> MOD
    F3 --> C
    MOD --> PU
    C --> PU
    EV --> MOD
    PU --> PG[("PostgreSQL 16 — 1 schema public<br/>tenant_id + RLS ENABLE/FORCE<br/>Flyway V1…V12")]
    BE --> RD[("Redis 7<br/>session/cache/lock/pub-sub")]
    MOD --> ST[("LocalObjectStorage volume<br/>object storage / uploads")]
    BE -. "tùy chọn — docker-compose.extras.yml" .-> EXT["Kafka · MongoDB · MinIO · Mailpit<br/>Vault · ClamAV · replica · PgBouncer · registry · TLS proxy"]
```

**Tóm tắt quyết định (ADR-S22-001 1.0):**

| Mã | Quyết định |
| :--- | :--- |
| D-001 | Một backend Quarkus duy nhất (`src/backend` fast-jar) chứa Core + 10 module in-process dạng Maven library (`plugins/*` classifier `lib`); xóa `src/plugin-gateway`, plugin container/deployer/OCI/mTLS plugin cert. |
| D-002 | Bỏ vòng đời plugin (install/enable/disable/upgrade/uninstall/rollback, artifact upload, `plugin.json` runtime, `plugin_schema_history`); thay bằng `ModuleRegistry` trong code + bảng `tenant_modules` + Flyway thống nhất. |
| D-003 | Bỏ gRPC data plane và Kafka bắt buộc; cross-module bằng CDI `api` in-process + outbox `module_outbox_events` + dispatcher in-process. |
| D-004 | Một schema PostgreSQL `public` + `tenant_id` + RLS fail-closed; role runtime `openerp_app`; PU `pu-*` giữ tên nhưng trỏ schema `public` + GUC; công cụ migrate dữ liệu legacy `LegacySchemaMigrator`. |
| D-005 | Một web dist same-origin + 10 module bundle `/modules/<key>/main.js`; manifest `GET /api/v1/modules/ui-manifest`; bỏ `plugin_token`/`/api/v1/plugins/runtime/*`; public surface Bearer. |
| D-006 | Bật/tắt module theo tenant qua `tenant_modules` + API có permission/audit/dependency; module tắt chặn API (`403 MODULE_DISABLED_FOR_TENANT`), ẩn/khóa UI, giữ dữ liệu. |
| D-007 | Hạ tầng SME tối giản 4 container, 1 lệnh; dịch vụ nặng chỉ ở `docker-compose.extras.yml`. |
| D-008 | Giữ nguyên bất biến nền tảng: multi-tenant/RLS, RBAC, Entity Registry (`module_key`), i18n 100%, shared UI, Zero-Emoji, stable ID, audit, backup, test PostgreSQL + Redis thật, không H2, không `.spec.ts`. |

## 2. Tech Stack và hạ tầng

| Thành phần | Lựa chọn mặc định SME | Ghi chú |
| :--- | :--- | :--- |
| Backend | **Quarkus 3.15.x**, Java 21, RESTEasy Reactive, Hibernate ORM Panache, JDBC PostgreSQL, Flyway, Redis client, Mailer (mock mặc định), SmallRye JWT, Health/Metrics | Một artifact fast-jar; không `quarkus-grpc`, không `quarkus-kafka-client` trong classpath mặc định. |
| Web / Desktop | **Angular >= 22** + Tailwind CSS v4 | Một web dist + 10 module UI tĩnh same-origin; `@shared` component library. |
| Mobile | **Ionic 8 + Angular** | Gọi cùng API `/api/v1/...`; tải bundle module tĩnh qua `moduleAssetsBaseUrl`. |
| CSDL chính | **PostgreSQL 16** — một schema `public`, `tenant_id` + RLS fail-closed | Flyway V1…V11 (Core) + V12.x (10 module, RLS, `tenant_modules`, `module_outbox_events`, views). |
| Cache / Session / Lock | **Redis 7** | Session, security context cache, distributed lock, pub-sub invalidation (không cần Kafka). |
| Object storage | `LocalObjectStorage` + volume `/var/lib/openerp/object-storage` (mặc định) | MinIO/S3 chỉ khi override `openerp.storage.provider=minio` + extras profile. |
| Dịch vụ tùy chọn (extras) | Kafka, Kafka UI, MongoDB, MinIO, Mailpit, Vault, ClamAV, registry, `postgres-replica` (5433), PgBouncer, `proxy`/TLS | Chỉ có trong `docker-compose.extras.yml` theo profile; không bắt buộc cho luồng mặc định. |

- **Cấu hình một nguồn:** `src/backend/src/main/resources/application.properties` gom cấu hình Core + 10 module (key có tiền tố module); không còn `application.properties` runtime riêng của từng plugin, `quarkus.grpc.*`, `quarkus.kafka.*`, `openerp.plugin.*` runtime/deployer/credential.
- **Test:** JUnit 5 + RestAssured chạy trên PostgreSQL `openerp_test` + Redis thật; cấm H2/in-memory mock DB cho luồng chính. Frontend không `.spec.ts`.

## 3. Ranh giới Core vs. Business Modules

### 3.1. Core (bắt buộc, không thể tắt)

1. **Authentication & Onboarding:** đăng ký tenant, hồ sơ công ty, đăng nhập, OAuth2/JWT, phiên, 2FA, onboarding.
2. **Account & Organization Management:** user, liên kết user–tenant, vai trò, cơ cấu tổ chức Core (đối tượng nghiệp vụ chi tiết thuộc module `org-structure`), mời người dùng.
3. **Functional RBAC:** roles, permissions, `@RequirePermission`; permission module seed bởi `ModulePermissionSeeder` (94 permission module + 2 Core `core:module:read`/`core:module:manage` = 96).
4. **Data Scoping & Tenant Isolation:** `tenant_id` từ token đã xác thực, GUC transaction-local, RLS fail-closed, `TenantGucFilter`, `TenantGucTransaction`, `SecurityContextService`, data policies.
5. **Module Registry & Tenant Module Toggle:** `ModuleRegistry` tĩnh (10 module, key, tên/mô tả i18n, version, dependency, permission, platforms, screens/slots, default enabled), `tenant_modules` (`ACTIVE`/`INACTIVE`, giữ dữ liệu), API tenant/platform, `ModuleAccessFilter`, audit.
6. **Platform & Operations:** quản trị platform, deployment/first-run bootstrap, audit, health (`/q/health/ready`), backup/restore/doctor, Entity Registry (`module_key`), public surface session (`/api/v1/public/session/{form,kiosk}`, `/api/v1/public/document-verify/{token}`).

Không đưa nghiệp vụ bán hàng/kho/kế toán/nhân sự vào Core.

### 3.2. 10 Business Modules in-process

Thư mục `plugins/` và package `com.vn9melody.openerp.plugins.*` là **tên legacy được giữ trong Sprint 22** (đổi tên `modules/` là refactor cơ học sau — ADR-S22-002 D-010). Mỗi module là một Maven library (`classifier=lib`) được `src/backend/pom.xml` phụ thuộc.

| # | Module key (`ModuleKey`) | Package entity / PU | Dependencies (`ModuleRegistry`) | Platforms |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `catalog` | `com.vn9melody.openerp.plugins.catalog.entity` / `pu-catalog` | — | desktop + mobile |
| 2 | `org-structure` | `...plugins.organization.entity` / `pu-org-structure` | — | desktop + mobile |
| 3 | `employee` | `...plugins.employee.entity` / `pu-employee` | `catalog`, `org-structure`, `workflow` | desktop + mobile |
| 4 | `form` | `...plugins.form.entity` / `pu-form` | `catalog` | desktop + mobile (public fill) |
| 5 | `workflow` | `...plugins.workflow.entity` / `pu-workflow` | `org-structure` | desktop + mobile |
| 6 | `attendance` | `...plugins.attendance.entity` / `pu-attendance` | `catalog`, `org-structure`, `employee`, `form`, `workflow` | desktop + mobile |
| 7 | `document-template` | `...plugins.doctpl.entity` / `pu-document-template` | `org-structure`, `catalog`, `form`, `workflow` | desktop + mobile |
| 8 | `in-app-notification` | `...plugins.inappnotification.entity` / `pu-in-app-notification` | — | desktop + mobile |
| 9 | `office-webapp` | `...plugins.office.entity` / `pu-office-webapp` | — | desktop + mobile |
| 10 | `inventory` | `...plugins.inventory.entity` / `pu-inventory` | — (theo manifest hiện tại; Q-S22-06 chờ xác nhận) | desktop + mobile |

Cấu trúc chuẩn một module: `api/` (hợp đồng công bố: interface CDI, DTO record, enum lỗi), `entity/` (`@Entity` + `@RegisterEntity(moduleKey=...)`), `repository/` (`PanacheRepositoryBase` + `@PersistenceUnit("pu-<key>")`), `service/`, `resource/` (`@Path("/api/v1/...")`, `@RequirePermission`, 4 khuôn mẫu), `tenancy/` (`*PuSchema*Resolver` trỏ schema `public` + GUC/role), `data/` (typed local; bỏ nhánh gọi gateway). **Module khác chỉ được import package `api/`** (và SDK/SPI/Core public API được duyệt); cấm import `entity`/`repository`/`service`/`resource` nội bộ của module khác — bảo vệ bằng test kiến trúc Jandex `ModuleBoundaryArchitectureTest` (không thêm ArchUnit). Tất cả module dùng chung một backend, một DB, một role runtime `openerp_app` (residual risk được chấp nhận đổi lấy monolith SME — ADR-S22-001 §3.2).

### 3.3. Module Registry, bật/tắt module và permission

- **`ModuleRegistry`** (`com.vn9melody.openerp.core.module`): nguồn sự thật tĩnh duy nhất (10 module, 96 permission, dependency, screens/contributions tĩnh, `defaultEnabled=true`); **không** đọc `plugin.json`/`plugin_versions`/`tenant_plugins` lúc runtime.
- **`tenant_modules`**: `UNIQUE (tenant_id, module_key)`, `status CHECK IN ('ACTIVE','INACTIVE')`, `source IN ('DEFAULT','TENANT_ADMIN','PLATFORM')`, `row_version`, RLS fail-closed. Backfill V12.12 từ `tenant_plugins` (không có row legacy → `ACTIVE`; legacy khác `ACTIVE` → `INACTIVE`). Tắt module **giữ dữ liệu**, không xóa bảng/row.
- **API:** `GET /api/v1/modules`, `GET /api/v1/modules/ui-manifest`; `GET /api/v1/tenant/modules`, `PUT /api/v1/tenant/modules/{moduleKey}` (`core:module:read`/`core:module:manage`); `GET /api/v1/platform/modules`, `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]` (platform token). `PUT` idempotent, kiểm dependency (409 `MODULE_DEPENDENCY_NOT_ENABLED`/`MODULE_DEPENDENCY_CONFLICT`), `expected_version` (409 `MODULE_STATUS_CONFLICT`), audit `MODULE_ENABLE`/`MODULE_DISABLE`/`PLATFORM_MODULE_*`.
- **Enforcement:** `TenantGucFilter` (AUTHENTICATION+5) → `ModuleAccessFilter` (AUTHENTICATION+10) map resource package `plugins.<x>.` → `ModuleKey`, đọc `tenant_modules`, nạp SDK `TenantContext` từ `SecurityContextService`; module tắt/thiếu row → 403 `MODULE_DISABLED_FOR_TENANT` (`params.module`), không lộ dữ liệu, không chạy service. SDK `PermissionEnforcementFilter` giữ `@RequirePermission`. Platform token trên `/api/v1/catalog/system/**` dùng GUC system tenant; public surface token kiểm `@PublicModuleEndpoint` + module key + `tenant_modules` ACTIVE.
- **UI:** `/api/v1/modules/ui-manifest` lọc module ACTIVE + permission caller; màn hình quản trị `/settings/modules` (tenant) và `/platform/modules` (platform, read-only) + danh sách bật/tắt module trong tenant detail; module tắt ẩn menu/route, route đang mở hiển thị empty `MODULE_SCREEN_DISABLED`; `ModuleHostService.refreshManifest(true)` sau toggle.

## 4. Giao tiếp liên module in-process & sự kiện

| Hình thức | Cơ chế | Quy tắc |
| :--- | :--- | :--- |
| Đọc/ghi đồng bộ | Inject CDI interface trong package `api/` của module sản xuất (DTO record, cùng JTA transaction, cùng GUC tenant) | Trả `PageRequest`/`PageResult` rõ ràng; không trả `@Entity`; module đích tắt → fail-closed `MODULE_DISABLED_FOR_TENANT`; ghi chéo idempotent qua inbox typed của module đích. |
| Bất đồng bộ / sự kiện | `ModuleEventPublisher.publish(ModuleDomainEvent)` ghi `module_outbox_events` trong cùng transaction → `ModuleEventDispatcher` after-commit (best-effort) + `ModuleEventRelayJob` retry PENDING/backoff → `ModuleEventHandler` CDI in-process | Unique `(tenant_id, event_id)`; idempotent theo `event_id` (workflow dùng `deliveryId=event_id`); max attempts/backoff cấu hình `openerp.module-events.*`; module đích tắt → bỏ qua/ghi log; không Kafka, không proto `EventDeliveryEnvelope`. |
| Core → module | Port `com.vn9melody.openerp.core.api.port.*`: `OnboardingNotificationPort`, `DocumentVerifyPort`, `IamDirectoryApi`; module đích implement bean CDI; Core inject `Instance<Port>`, module tắt → fail-closed/no-op theo nghiệp vụ | Không HTTP/gRPC nội bộ. |
| Module → Core | Core public API: `IamDirectoryApi`, `ScopeProjectionService`, `TenantContext`, `AuditRecorder`, `TenantModuleService.isEnabled(...)` | Không import nội bộ Core ngoài API đã định kiểu; không REST `/api/v1/internal/**` dữ liệu. |
| Cache | Redis session/cache/lock/pub-sub; cache key chứa `tenant_id` | Invalidation khi toggle `tenant_modules`; không dùng Kafka cho cache. |

Các luồng thay thế chi tiết X1–X15 nằm tại [ADR-S22-002 §2.5.2](../../sprints/sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md). **Cấm** REST/gRPC/Kafka nội bộ giữa module/Core, cấm import chéo entity/repository/service, cấm khai báo bảng/cột bằng chuỗi cho data access, cấm DDL runtime, cấm đọc bảng platform-admin/tenant khác.

## 5. Dữ liệu, RLS, migration và Entity Registry

### 5.1. Schema thống nhất & RLS fail-closed

- **Một schema `public`** chứa dữ liệu tenant của Core + 10 module (108 bảng module: attendance 21, document-template 16, employee 17, form 5, in-app-notification 2, organization 5, workflow 6, office-webapp 3, catalog 8, inventory 25; 100% có `tenant_id`).
- Mọi bảng tenant bật `ENABLE ROW LEVEL SECURITY` + `FORCE ROW LEVEL SECURITY`, policy fail-closed `tenant_id = public.op_current_tenant()`; `public.op_current_tenant()` đọc GUC `app.current_tenant_id` (ưu tiên)/`app.tenant_id` (tương thích), trả `NULL` khi rỗng/sai → 0 dòng/không ghi được. Bổ sung `public.op_is_system_tenant()` cho ghi dòng hệ thống catalog (`tenant_id NULL`); 4 bảng catalog nullable (`catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_audit`) có policy riêng cho dòng hệ thống.
- **Một role runtime `openerp_app`** (`NOSUPERUSER`, `NOBYPASSRLS`, `NOCREATEDB`, `NOCREATEROLE`, không sở hữu bảng/public schema); migration/owner chạy bằng role riêng (`openerp`/provisioner).
- **PU `pu-*` giữ 10 tên** (`pu-catalog` … `pu-inventory`) trỏ `datasource=<default>`, `multitenant=DATABASE`, resolver SPI trả schema `public`; connection provider yêu cầu JTA transaction ACTIVE + tenant đã xác thực, đặt GUC transaction-local + `SET LOCAL ROLE openerp_app`; thiếu tenant/tx → fail-closed (`SUPPORTS_AGGRESSIVE_RELEASE=false`). Không có fallback schema `tenant_*`.
- **Flyway một nguồn:** không sửa V1…V11; thêm chuỗi `V12.0.0` (nền: `tenant_modules`, `module_outbox_events`, `legacy_migration_runs`, `public_surface_sessions`, `sys_entity_registry.module_key`) → `V12.1.0…V12.10.0` (schema 10 module gộp từ `plugins/*/migrations`, giữ index/constraint/trigger/seed) → `V12.11.0` (RLS + invariant DO block fail nếu thiếu RLS + grant `openerp_app` + view `api_*_v` + revoke `legacy_migration_runs`) → `V12.12.0` (backfill `tenant_modules`). Bảng `plugin_*`/`tenant_plugins`/`core_meta`/`core_read` giữ lịch sử, không runtime dùng, không drop trong Sprint 22.
- **Entity Registry:** `sys_entity_registry` thêm `module_key` (backfill từ `plugin_id`, unique `(module_key, entity_name)`, `plugin_id` đồng bộ deprecated); `@RegisterEntity(moduleKey=..., schema="public", table=..., fields=..., publicFields=..., relations=..., repositorySignature=...)`; `EntityRegistryService` upsert khi startup, bỏ `schema_pattern`/`TenantSchemaRegistryValidator`; lookup alias `module:<key>.<Entity>`, `core.<Entity>`, giữ `plugin:<key>.<Entity>` tương thích. Mọi `@Entity` phải có `@RegisterEntity`.
- **View `api_*_v`:** tạo trong V12.11 với `security_barrier=true, security_invoker=true`, predicate `tenant_id = public.op_current_tenant()`, `GRANT SELECT ... TO openerp_app`; chỉ là tiện ích báo cáo/tương thích, module không bắt buộc dùng (giao tiếp chuẩn là `api` in-process).

### 5.2. Migration dữ liệu legacy

- **Công cụ:** `com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator` (Java/JDBC CLI chạy từ fast-jar classpath) + wrapper `scripts/sme/migrate-legacy-schema.mjs` (`npm run sme:migrate-legacy`).
- **Mode:** `--mode dry-run|apply|verify|rollback` (`--tenant`, `--module`, `--jdbc-url`, `--user`, `--password`/env `OPENERP_MIGRATION_DB_PASSWORD`, `--backup-confirmed`, `--report-out`, `--run <run_id>`); mặc định `dry-run`; `apply` bắt buộc backup đã xác nhận (wrapper tự backup trước), idempotent (`ON CONFLICT DO NOTHING` + verify count/checksum/FK), giữ nguyên UUID/PK/timestamps/`tenant_id`; rollback chỉ xóa row do run đã copy, không drop schema legacy. Mapping theo ledger `tenant_plugins.storage_schema` (không đoán theo `id8`); fail-closed trùng schema/orphan schema/unknown table/column mismatch/tenant mismatch. Report chỉ metadata/count/checksum, không PII.
- **Không drop schema `tenant_*` trong Sprint 22** (Q-S22-13); kế hoạch dọn sau cửa sổ rollback ghi tại deployment guide.

### 5.3. Backup / restore / doctor / rollback

- `npm run sme:backup` — `pg_dump -Fc` từ container `postgres-primary`, lưu `backups/openerp-<timestamp>.dump` + `.sha256`, verify `pg_restore --list`.
- `npm run sme:restore` — restore vào DB sạch/đích, chặn nếu đích còn kết nối/không rỗng trừ `--force`, chạy `doctor` sau.
- `npm run sme:doctor` — kiểm 4 container healthy, `/q/health/ready`, web `/healthz`, kết nối DB/Redis, không in secret/PII.
- Rollback triển khai: backup pre-migration + `LegacySchemaMigrator --mode rollback --run` hoặc deploy lại artifact trước Sprint 22 (V12 chỉ thêm bảng/policy, bảng `plugin_*` còn nguyên). Không tuyên bố HA/scale-out trong Sprint 22.
- *(Các lệnh `sme:*` đang triển khai theo W9 — kiểm chứng thực tế tại `TR-S22-001`; tài liệu chưa tuyên bố đã chạy Pass.)*

## 6. Kiến trúc Frontend: một Web App, Shared UI & Module UI tĩnh

### 6.1. Một web dist same-origin

- `scripts/build-web-sme.mjs` (`npm run web:build`) build app web + 10 project module UI (Angular 22) rồi gom thành một dist: `dist/web/browser/index.html`, `i18n/{vi,en}.json` và `modules/<key>/main.js` + chunk/css/i18n cho 10 key: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`. Project `*-plugin` trong `angular.json` xuất ra `dist/modules/<key>` — **không** ghi vào `plugins/*/src/main/resources/META-INF/resources`.
- Nginx (`web` container): serve tĩnh, `/healthz`, `location /api/` proxy tới `backend:8080`, `location /modules/` static (no-cache cho `main.js`), SPA fallback; **không** có location `/plugins-runtime/`; không log query string.
- `@shared/module-host` thay `@shared/plugin-host`: `ModuleHostService.loadManifest()` gọi `GET /api/v1/modules/ui-manifest`, `entryUrl()` trả path tĩnh `/modules/<key>/main.js`, loader cache theo URL không token; `ModuleContext` (`module_key`, apiBaseUrl, language, theme, permissions, navigate/notify, token cho public), route/theme/i18n shared runtime giữ nguyên; bỏ `PluginModuleFederationLoaderComponent`/session-token/gateway.
- Route giữ `/apps/:moduleKey` (+ deep link), `/settings/apps/:moduleKey`, `/platform/apps/:moduleKey`, `/public/forms/:tenantSlug/:formSlug`, `/public/kiosk/:tenantSlug/:deviceCode`, `/public/verify/:token`; thêm `/settings/modules`, `/platform/modules`; redirect `/settings/plugins`, `/settings/plugin-credentials`, `/platform/plugins`, `/platform/plugin-credentials`, `/platform/tenant-private-plugins` → `/settings/modules`/`/platform/modules`; bỏ component plugin marketplace/credentials.
- Module UI gọi API trực tiếp `/api/v1/<module-path>` (catalog `/api/v1/catalog`, org `/api/v1/org`, employee `/api/v1/employee`, form `/api/v1/form` + `/api/v1/form/public`, workflow `/api/v1/workflow`, notification `/api/v1/in-app-notification`, attendance `/api/v1/attendance`, doctpl `/api/v1/doctpl`, office `/api/v1/office/documents`, inventory `/api/v1/inventory`); `auth-header.interceptor` chỉ gắn Bearer access token (không `plugin_token`); bỏ `PLUGIN_RUNTIME_PATTERN` trong trace-context; `@shared/services/catalog.service` dùng `/api/v1/catalog/*`.
- Public form/kiosk: `POST /api/v1/public/session/form` và `/api/v1/public/session/kiosk` cấp Public surface Bearer (15 phút, `type=PUBLIC_SURFACE`, `module_key`, `scope_ref`); HTML `/public/forms/...` nạp `/modules/form/main.js` + `/modules/form/styles.css`, truyền token qua attribute `public-token` (không đưa token vào URL); kiosk gọi session rồi truyền token cho element; verify giữ `GET /api/v1/public/document-verify/{token}` anonymous + rate limit.
- Mobile Ionic: gọi cùng API, tải module bundle tĩnh qua `moduleAssetsBaseUrl` (`OPENERP_MODULE_ASSETS_URL`; prod same-origin web), bỏ `plugin_token`/session-token/runtime; module tắt không hiện trong menu/danh sách.

### 6.2. Shared UI & quy chuẩn UI/UX giữ nguyên

- **Shared UI** `src/frontend/shared/` (`@shared/*`) dùng chung Web/Mobile: components (Data View/Table, Drawer, Context Menu, Button, Input, Icon, Tabs, FilterStrip…), enums (`ColorVariant`, `SizeVariant`, `ShapeVariant`, `ButtonType`, `IconName`), models, i18n, theme, `module-host`. Component mới thêm vào shared trước; không cài thư viện UI/table bên thứ 3; 100% component tách file `.html` riêng; không viết `.spec.ts`.
- **High Density & Sharp:** `text-xs`/`text-sm`, `p-1`/`p-2`, `gap-1`, `rounded-none`/`rounded-sm`, `border-neutral-200 dark:border-neutral-800`; theme khác dùng `ShapeVariant`, cấm bo tròn lớn.
- **Anti-Modal & Route-Driven State:** cấm lạm dụng modal; dùng Nested Routes, Drawer (hỗ trợ stacked), Split-Screen; mọi tab/filter/sort/page/drawer/stepper/master-detail đồng bộ 2 chiều lên URL (F5/Back/Forward giữ trạng thái), cấm giữ thuần `signal()` cục bộ.
- **Data View & Sticky Scroll Table:** filter, sort, ẩn/hiện & đổi thứ tự cột, số hàng/trang, context menu chuột phải đầy đủ chức năng (fallback mobile ≥40px), header/footer cố định chỉ scroll body, khôi phục mặc định cột.
- **100% i18n, Zero-Emoji, tooltip thay banner/subtitle dài.**
- **Stable Element ID:** `<module>-<screen>-<element>[-<key>]`; màn hình quản trị module `module-admin-*` (`/settings/modules`), `platform-modules-*`, `platform-tenant-modules-*`; module host `module-screen-*`; component dùng chung nhận `inputId`/`buttonId`/`panelId`/`tableId` (cấm input tên `id`) và forward đúng một native element; QA chọn `#id`.
- **Màn hình quản trị module:** `/settings/modules` (tenant admin, permission `core:module:read`/`core:module:manage`, Data View shared, filter status/platform, cột dependency/dependents/platforms/order/updated, drawer xác nhận route `?drawer=toggle&module=<key>` + stacked `?drawer=detail`, context menu enable/disable/detail/copy/refresh, URL state `q,status,platform,sort,page,size,cols,colOrder,drawer,module`); `/platform/modules` read-only; `module-switch-list` thay `plugin-switch-list` trong tenant detail. Chi tiết ID/i18n/Desktop-Mobile tại [DES-UI-S22-001](../../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md).

## 7. Bảo mật & vận hành

- **Auth:** JWT Bearer cho tenant/platform; public surface Bearer ngắn hạn cho form/kiosk; platform token chỉ qua `PlatformRoleRequiredFilter` + allowlist; platform thao tác dữ liệu tenant chạy trong `TenantGucTransaction`/`TenantJpaContext` + audit, không dùng `BYPASSRLS`.
- **Tenant isolation:** tenant luôn từ token đã xác thực (`TenantRequestContext`), không nhận `tenant_id` từ body/query/header; GUC + RLS 2 lớp; thiếu context fail-closed; cache/file/log/export gắn tenant.
- **RBAC & audit:** `@RequirePermission` kiểm ở backend; `AuditRecorder` ghi thao tác quan trọng (toggle module, platform, impersonation, support session, migration); log không chứa token/secret/PII.
- **Secrets:** không lưu secret thật trong repo/docs/ảnh; JWT key, DB/Redis password, migration password truyền qua env/secret file (`*_FILE`/secret manager); không hardcode URL frontend (`@ConfigProperty("openerp.frontend.url")`).
- **Health:** `/q/health/ready` kiểm PostgreSQL + Redis (+ storage local), `/q/health/live`, `/q/metrics` Prometheus; `web` `/healthz`.
- **Failure isolation (monolith):** lỗi một module trả envelope 500 chuẩn, rollback transaction, không sập JVM; lỗi handler outbox được dispatcher bắt + retry/backoff; residual risk một module lỗi/OOM ảnh hưởng toàn tiến trình — được chấp nhận khi chọn monolith SME (ADR-S22-001 §3.2), bù bằng test kiến trúc + review + regression QA.

## 8. Triển khai & vận hành SME

- **Mặc định 4 container** (`docker-compose.yml`): `postgres-primary` (PostgreSQL 16, port 5432, volume), `redis` (Redis 7.2, 6379), `backend` (image multi-stage `deployments/docker/Dockerfile.backend`, HTTP 8080 nội bộ, healthcheck `/q/health/ready`, non-root), `web` (image `deployments/docker/Dockerfile.web`, nginx serve dist + proxy `/api/` tới `backend:8080`, `/healthz`, `${OPENERP_HTTP_PORT:-8080}:8080`). Volumes `openerp-pgdata`, `openerp-redisdata`, `openerp-storage`; network `openerp-net`.
- **Một lệnh:** `npm run sme:up` (`node scripts/sme/up.mjs`; alias `make up`) — sinh `.env`/secret dev nếu thiếu, `docker compose up -d --build`, chờ 4 container healthy, in URL/trạng thái; idempotent. Lệnh vận hành: `sme:down`, `sme:status`, `sme:logs`, `sme:backup`, `sme:restore`, `sme:doctor`, `sme:migrate-legacy`. Dev hằng ngày: `npm run infra` chỉ dậy PostgreSQL + Redis và tạo DB test/read.
- **Extras tùy chọn** (`docker-compose.extras.yml` theo profile): `kafka`, `kafka-ui`, `mongodb`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `postgres-replica`, `pgbouncer`, `proxy`/TLS — không service nào nằm trong default.
- **K8s base (`deployments/k8s/base`)**: backend monolith 8080 + web nginx; bỏ port/env gRPC/mTLS/plugin-gateway và `deployments/k8s/plugin-gateway/**`; PgBouncer chuyển optional overlay. K8s/HA/scale-out ngoài phạm vi Sprint 22 — **không tuyên bố production hardening/HA đã kiểm chứng**.
- **SMTP/Storage mặc định:** `quarkus.mailer.mock=true` (không bắt buộc SMTP) và `openerp.storage.provider=local` + volume (MinIO chỉ khi override + extras).
- **NFR chưa đo:** RAM mục tiêu ≤4 GB, backend ready ≤60s, stack healthy ≤120s trên 4 vCPU/8 GB là mục tiêu đề xuất; số liệu thực tế chỉ ghi từ `TR-S22-001` sau khi QA đo. Không bịa số liệu.
- Hướng dẫn chi tiết: [local_setup_guide.md](../../07_deployment_guides/local_setup_guide.md), [docker_deployment_guide.md](../../07_deployment_guides/docker_deployment_guide.md), [onpremise_deployment_guide.md](../../07_deployment_guides/onpremise_deployment_guide.md), [onpremise_operator_runbook.md](../../07_deployment_guides/onpremise_operator_runbook.md), [k8s_production_guide.md](../../07_deployment_guides/k8s_production_guide.md).

## 9. Trạng thái triển khai và giới hạn chưa kiểm chứng

| Hạng mục | Trạng thái tại 2026-12-17 | Bằng chứng / ghi chú |
| :--- | :--- | :--- |
| Tài liệu kiến trúc/quy tắc/blueprint/guides | Đã cập nhật theo ADR-S22-001 1.0 + chỉ thị người dùng 2026-12-17 | `TASK-698` W-DOC (đang In Review/Testing); `check-docs` do PM/QA chạy sau |
| Code monolith (1 artifact, V12/RLS, ModuleRegistry/toggle, in-process, 1 web dist, SME compose) | **Đang triển khai** theo W1–W10 (Developer, song song) | Chưa có kết quả build/test/QA; theo dõi `TASK-688…699`, `FEAT-77…84` |
| QA kiến trúc monolith (AC-S22-01…10) | **Chưa có** | `TP-S22-001`/`TR-S22-001` chưa tạo; không tuyên bố Pass |
| Giả định A-S22-01…10 / câu hỏi Q-S22-01…13 | **Pending** chờ người dùng xác nhận | [CONF-S22-001](../../sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) §6–§7 |
| Scale-out/HA/K8s production hardening | **Ngoài phạm vi** Sprint 22 | Giới hạn ghi tại CONF §2.2 §5 (NFR-S22-11) |
| Dữ liệu legacy `tenant_<id8>_<plugin>` | Chưa migrate/drop | `LegacySchemaMigrator` đang triển khai; không drop schema cũ |
| Residual risk cô lập module | Chấp nhận (tin cậy chung JVM, chung role `openerp_app`) | Bù bằng interface `api`, test kiến trúc, RLS fail-closed, review, regression QA |

## 10. Liên kết

- [AGENTS.md](../../../AGENTS.md) · [sdlc_process.md](../../../.agents/rules/sdlc_process.md) · [agent_architect.md](../../../.agents/rules/agent_architect.md) · [agent_developer.md](../../../.agents/rules/agent_developer.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md)
- [Sprint 22 Reading Guide](../../sprints/sprint_22_modular_monolith/00_READING_GUIDE.md) · [CONF-S22-001](../../sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) · [ADR-S22-001](../../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) · [DELIVERY-S22-001](../../sprints/sprint_22_modular_monolith/05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
- [DES-ARCH](../../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB](../../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API](../../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI](../../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md)
- [Developer guides](../../08_developer_guides/00_READING_GUIDE.md) · [Deployment guides](../../07_deployment_guides/local_setup_guide.md) · [User guides](../../06_user_guides/README.md) · [Docs index](../../README.md)
