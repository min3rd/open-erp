# DES-ARCH-S22-001 — Kiến Trúc Runtime Modular Monolith: Boot, Luồng Request, Cross-Module, Public & Hạ Tầng SME

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S22-001 / Thiết kế kiến trúc / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate; người dùng xác nhận giả định Pending |
| Đầu vào | [SOL-S22-001](../../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md); [CONF-S22-001](../../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; source `src/backend` (511 file), `plugins/*` (10 module, 108 bảng), `src/plugin-gateway`, `src/frontend/*`, `deployments/*`, `docker-compose.yml`, `scripts/*` |
| Đọc trước / đọc tiếp | [ADR-S22-002](../../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) · [ADR-S22-003](../../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) / [DES-DB-S22-001](../db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) → [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) → [DES-UI-S22-001](../ui/01_DES-UI-S22-001_single_web_app_module_integration.md) → [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Soạn theo HANDOFF-S22-002 1.0; đối chiếu source thật các filter, PU resolver, gRPC/Kafka call-site, compose/deploy |

> Tài liệu này là **thiết kế**; chưa có file code nào được sửa trong bước 06. Mọi dẫn chứng source là **Đã kiểm tra** tại baseline; hành vi sau chuyển đổi là **Chỉ định cho Developer** (W1–W7 trong DELIVERY).

## 1. Sơ đồ tổng thể

```mermaid
flowchart TB
    subgraph Client["Client — same-origin"]
        W["Web Angular 22<br/>web + 10 module UI tĩnh /modules/&lt;key&gt;/main.js"]
        M["Mobile Ionic 8<br/>(API + module UI tĩnh)"]
    end
    subgraph BE["Một backend Quarkus (1 artifact fast-jar, HTTP 8088/8080)"]
        F1["TenantGucFilter<br/>AUTHENTICATION+5"]
        F2["PublicSurfaceAuthFilter<br/>(chỉ path public module)"]
        F3["ModuleAccessFilter<br/>AUTHENTICATION+10"]
        F4["SDK PermissionEnforcementFilter<br/>AUTHORIZATION"]
        C["Core: IAM / Platform / Deployment / Notification<br/>+ ModuleRegistry / TenantModuleService"]
        MOD["10 module in-process<br/>catalog, org-structure, employee, form, workflow,<br/>attendance, document-template, in-app-notification,<br/>office-webapp, inventory"]
        EV["ModuleEventDispatcher<br/>+ ModuleEventRelayJob"]
        PU["10 PU pu-* @PersistenceUnit<br/>UnifiedTenantConnectionProvider<br/>public + GUC + SET LOCAL ROLE openerp_app"]
    end
    W -->|"/api/v1/** + Bearer"| F1
    M -->|"/api/v1/** + Bearer"| F1
    W -->|"asset tĩnh /modules/**"| WEB["web container nginx<br/>dist + proxy /api/"]
    WEB -->|"/api/"| F1
    F1 --> F3
    F2 --> F3
    F3 --> F4 --> MOD
    MOD --> PU
    C --> PU
    EV --> MOD
    PU --> PG[("PostgreSQL 16<br/>schema public<br/>tenant_id + RLS FORCE")]
    BE --> RD[("Redis 7<br/>session/cache/lock/pub-sub")]
    MOD --> ST[("LocalObjectStorage volume<br/>/var/lib/openerp/object-storage")]
```

## 2. Boot & thành phần nạp

### 2.1. Thứ tự khởi động một JVM

1. Quarkus augmentation đọc `application.properties` của `src/backend` (nguồn duy nhất) và index các dependency jar (Core + 10 `plugin-*-lib` + `plugin-sdk` + `plugin-persistence-spi`).
2. **Flyway** chạy `classpath:db/migration` V1…V11 (Core) + V12.x (10 module + RLS + `tenant_modules` + Entity Registry). `quarkus.flyway.migrate-at-start=true`, `schemas=public`. Nếu V12.11 phát hiện bảng tenant thiếu RLS → migration fail (app không boot — fail-closed).
3. **Hibernate ORM** khởi tạo 11 PU: default (Core) + 10 PU `pu-*` (`datasource=<default>`, `multitenant=DATABASE`, `packages=com.vn9melody.openerp.plugins.<x>.entity`). Mỗi PU có tenant resolver (`*PuSchemaTenantResolver`) và connection resolver (`*PuSchemaConnectionResolver`) qua SPI mới (DES-DB §4).
4. **EntityRegistryService** (`StartupEvent`) quét `@RegisterEntity` (Jandex index toàn bộ jar), upsert `sys_entity_registry` (`module_key`, `plugin_id`, `table_or_collection`, `schema_definition`). Nếu thiếu entity annotation/trùng `(module_key, entity_name)` → log cảnh báo/test fail.
5. **ModulePermissionSeeder** (`StartupEvent`) upsert 96 permission (`permissions`) + gán role defaults (`TENANT_OWNER`, `TENANT_ADMIN`, `GENERAL_MANAGER`, `STAFF`, `VIEWER`) idempotent; nếu thêm mới → `PermissionInvalidationService.publish` cho các tenant hiện hữu (hoặc xóa cache toàn cục theo cơ chế hiện có).
6. **ModuleEventRelayJob** (`@Scheduled`, `openerp.module-events.relay.enabled=true` mặc định; `%test` tắt, test gọi tay) xử lý `module_outbox_events` PENDING.
7. **Các job nội bộ khác:** giữ job Core hợp lệ (platform audit retention, lifecycle, impersonation, support session, SLA scan chuyển vào workflow module service/job in-process); xóa `PluginOperationRecoveryJob`, `PluginRoleBackfillJob`, `PluginDbCredentialExpirationJob`, `PluginDbSettingsJob`, `CrossPluginWriteAckTimeoutJob`, `CrossPluginWriteRetryJob`, outbox Kafka relay.
8. **Health:** `/q/health/ready` kiểm datasource PostgreSQL + Redis + (nếu có) storage local dir; `/q/health/live`; `/q/metrics` Prometheus giữ nguyên. Không còn `/q/health` component gRPC.
9. **Không cần Kafka/Mongo/MinIO:** không có `quarkus-kafka-client`/`quarkus-mongodb` trong classpath; Mailer chạy `mock=true` mặc định nếu không cấu hình SMTP; Storage mặc định `openerp.storage.provider=local` + thư mục `openerp.storage.local.dir=${OPENERP_STORAGE_LOCAL_DIR:/var/lib/openerp/object-storage}`.

### 2.2. Danh sách entity/module & PU

| Module key | Package entity | PU name | Test classpath package |
| :--- | :--- | :--- | :--- |
| `catalog` | `com.vn9melody.openerp.plugins.catalog.entity` | `pu-catalog` | `plugins/catalog` |
| `org-structure` | `com.vn9melody.openerp.plugins.organization.entity` | `pu-org-structure` | `plugins/organization` |
| `employee` | `com.vn9melody.openerp.plugins.employee.entity` | `pu-employee` | `plugins/employee` |
| `form` | `com.vn9melody.openerp.plugins.form.entity` | `pu-form` | `plugins/form` |
| `workflow` | `com.vn9melody.openerp.plugins.workflow.entity` | `pu-workflow` | `plugins/workflow` |
| `attendance` | `com.vn9melody.openerp.plugins.attendance.entity` | `pu-attendance` | `plugins/attendance` |
| `document-template` | `com.vn9melody.openerp.plugins.doctpl.entity` | `pu-document-template` | `plugins/document-template` |
| `in-app-notification` | `com.vn9melody.openerp.plugins.inappnotification.entity` | `pu-in-app-notification` | `plugins/in-app-notification` |
| `office-webapp` | `com.vn9melody.openerp.plugins.office.entity` | `pu-office-webapp` | `plugins/office-webapp` |
| `inventory` | `com.vn9melody.openerp.plugins.inventory.entity` | `pu-inventory` | `plugins/inventory` |

## 3. Luồng request

### 3.1. Luồng request module có xác thực (tenant token)

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (Web/Mobile)
    participant G as TenantGucFilter (AUTH+5)
    participant M as ModuleAccessFilter (AUTH+10)
    participant P as SDK PermissionEnforcementFilter (AUTHORIZATION)
    participant R as Module Resource
    participant S as Module Service
    participant PU as PU pu-<key> / UnifiedConnectionProvider
    participant DB as PostgreSQL (public, RLS)

    C->>G: GET /api/v1/inventory/warehouses?page=0&size=20 (Authorization: Bearer tenant JWT)
    G->>G: verifyBearer (AccessTokenVerifier) -> tenantId,userId
    G->>G: begin JTA tx; set_config app.current_tenant_id/app.tenant_id (local); SET LOCAL ROLE openerp_app
    G->>M: continue request
    M->>M: ResourceInfo.resourceClass.package -> moduleKey=inventory (ModuleRegistry)
    M->>DB: SELECT status FROM tenant_modules WHERE tenant_id=? AND module_key='inventory'
    alt module INACTIVE/missing
        M-->>C: 403 {"success":false,"code":"MODULE_DISABLED_FOR_TENANT","params":{"module":"inventory"}}
    else ACTIVE
        M->>M: SecurityContextService.getContext(tenantId,userId) -> set SDK TenantContext
        M->>P: continue
        P->>P: @RequirePermission("inventory:warehouse:read") check TenantContext.permissions
        P->>R: continue
        R->>S: typed DTO call
        S->>PU: EntityManager(pu-inventory) getConnection()
        PU->>PU: require active JTA tx + authenticated tenantId (fail-closed)
        PU->>DB: set_config(tenant) (local) + SET LOCAL ROLE openerp_app
        PU->>DB: JPQL/Panache query (RLS policy tenant_id = op_current_tenant())
        DB-->>PU: rows only tenant A
        PU-->>S: entities
        S-->>R: DTO
        R-->>C: 200 ApiResponse (4 khuôn mẫu) code UPPER_SNAKE_CASE
    end
    G->>G: response filter: commit (2xx) / rollback (>=400); clear tx-local GUC
```

**Quy tắc chi tiết:**

1. **`TenantGucFilter`** (`core/security/TenantGucFilter.java`, giữ priority `AUTHENTICATION+5`, `@Blocking`) sửa:
   - Bỏ nhánh `openerp.plugin.inprocess.dispatch` (không còn plugin runtime).
   - Bỏ các mục `api/v1/plugins/runtime`, `plugins-runtime`, `api/v1/plugins/public-session`, `api/v1/plugins/entity-registry`, `api/v1/plugins/ui-slots` khỏi `TenantRequestPolicy.ALLOWLIST`; giữ `api/v1/auth`, `api/v1/platform`, `api/v1/public`, `api/v1/setup`, `api/v1/deployment`, `api/v1/attendance-ingest`, `q`, `api/v1/account/avatar` GET; giữ `api/v1/internal` nếu còn endpoint internal hợp lệ (`SupportSessionResource` `/api/v1/internal/support/sessions`) — rà soát, không mở rộng.
   - **Public surface token:** thêm nhánh trước `verifyBearer`: nếu path là public module path (`/api/v1/form/public/**`, `/api/v1/attendance/kiosks/**`, `/api/v1/doctpl/signed-documents/**`) và `Authorization: Bearer` token có claim `type=PUBLIC_SURFACE`: gọi `accessTokenVerifier.verifyPublicSurface(token)` (hàm mới: verify chữ ký/issuer/exp, `type == PUBLIC_SURFACE`, có `tenant_id`, `module_key`; không chấp nhận token `type` khác); nếu hợp lệ → `tenantRequestContext.setTenantId(tenantId)`, `userId=null`, `platformToken=false`, `publicSurface=true` (thêm field vào `TenantRequestContext`), set request property `openerp.public.module-key`, mở JTA tx + GUC + role như nhánh tenant (transaction dùng cho public endpoint đọc/ghi dữ liệu công khai), set property `TX_TENANT_PROPERTY` để response filter commit/rollback; nếu token sai/hết hạn → 401 `UNAUTHORIZED`; nếu path public nhưng token là access token thường → xử lý như tenant token bình thường (user đã đăng nhập tải form public vẫn được? form public endpoints không yêu cầu permission; nếu user token gọi → tenant GUC + ModuleAccessFilter thấy tenant token + module ACTIVE; `FormPublicResource` không có `@RequirePermission` nên qua; chấp nhận).
   - **Platform token trên `/api/v1/catalog/system/**`:** `TenantRequestPolicy` thêm `PLATFORM_MODULE_PATHS = ["api/v1/catalog/system"]`; nếu `token.isPlatformToken()` và path thuộc `PLATFORM_MODULE_PATHS`: đặt `tenantRequestContext.setTenantId(systemTenantId)` (property `openerp.platform.system-tenant-id` mặc định `00000000-0000-0000-0000-000000000001`), `userId=token.userId()`, `platformToken=true`, mở transaction + GUC = system tenant + `SET LOCAL ROLE openerp_app`, set request property `openerp.platform.module-admin=true`, cho qua (không abort 403 như nhánh platform/tenant). `PlatformRoleRequiredFilter` (priority `AUTHENTICATION=1000`, chạy trước TenantGucFilter) tiếp tục xác thực platform token + role/session cho prefix này (đã có `SYSTEM_CATALOG_PREFIX`). Các path platform khác giữ nguyên nhánh allowlist cũ (không mở transaction/GUC).
   - `applyRuntimeRole()` giữ nguyên (`SET LOCAL ROLE openerp_app` nếu member/superuser và role tồn tại).
   - Response filter commit/rollback giữ nguyên; thêm `TenantRequestContext.setPublicSurface(false)` cleanup.
2. **`ModuleAccessFilter`** (mới `core/module/ModuleAccessFilter.java`, `@Provider @ApplicationScoped @Blocking @Priority(Priorities.AUTHENTICATION + 10)`):
   - `OPTIONS` return; lấy `ResourceInfo` resource class; nếu null hoặc package không thuộc `plugins.<x>.` → return (Core route).
   - `ModuleKey module = moduleRegistry.moduleForPackage(resourceClass.getPackageName())`; nếu không xác định (package lạ) → fail-closed 403 `MODULE_NOT_FOUND` (cấu hình module registry thiếu map).
   - Nếu request property `openerp.public.module-key` tồn tại (public surface token): yêu cầu `@PublicModuleEndpoint` trên class/method; yêu cầu `moduleKey` token == module sở hữu resource; kiểm `tenant_modules` ACTIVE (query DB trong transaction đã mở với tenantId từ token); set `TenantContext.set(tenantId, null, Set.of(), Set.of(), Set.of(), Set.of(), false)` + `setPublic(true)`; nếu không thỏa → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`.
   - Nếu request property `openerp.platform.module-admin=true` (platform token trên path catalog system): bỏ qua tenant_modules gate (system scope), set `TenantContext.set(systemTenantId, tokenUserId, Set.of(), Set.of(), Set.of(), Set.of(), true)`; `PermissionEnforcementFilter` SDK thấy `platform=true` → bỏ qua permission (đúng hành vi platform hiện có; `PlatformRoleRequiredFilter` đã xác thực platform role).
   - Còn lại (tenant token): nếu `TenantRequestContext.tenantId` null → abort 401 `TENANT_CONTEXT_REQUIRED` (TenantGucFilter đã chặn trước với path không allowlist; nhánh này bảo vệ path chưa bị bỏ sót); tra `tenant_modules`:
     ```java
     // default EntityManager trong transaction request; RLS + predicate tường minh
     Object status = entityManager.createNativeQuery(
         "SELECT status FROM public.tenant_modules WHERE tenant_id = ?1 AND module_key = ?2")
         .setParameter(1, tenantId).setParameter(2, module.key().value())
         .getResultStream().findFirst().orElse(null);
     if (!"ACTIVE".equals(status)) -> abort 403 MODULE_DISABLED_FOR_TENANT {module: key}
     ```
     (dùng JPA entity `TenantModule`/repository thay native? `tenant_modules` có entity Core; dùng `TenantModuleRepository.find("tenantId = ?1 and moduleKey = ?2", ...)` — typed, không SQL string nếu áp quy tắc cấm SQL string cho data access; **chọn** typed Panache repository `TenantModuleRepository` trong Core.)
   - Nạp `UserSecurityContext` qua `SecurityContextService.getContext(tenantId, userId)` (Redis cache sẵn; `userId` phải khác null; nếu null → 401 `UNAUTHORIZED`); set SDK `TenantContext` (`tenantContext.set(tenantId, userId, ctx.roleCodes(), ctx.roleIds(), ctx.functionalPermissions(), branchIds, false)` — dùng getter hiện có của `UserSecurityContext`; nếu `UserSecurityContext` chưa expose branchIds dạng `Set<UUID>` phù hợp, dùng `memberBranchIds()`/`managedBranchIds()` union hoặc field tương đương hiện có; ghi chú Developer giữ semantics như `PluginInProcessGateFilter` cũ vốn lấy `branchIds` từ token? Gate cũ dùng `token.branchIds()` không có trong access token thực tế (`VerifyAccessToken` không có branchIds) → branchIds rỗng là chấp nhận; ưu tiên `ctx`).
   - Set `TenantRequestContext.setPluginKey(moduleKey)` (trường hiện có; giữ tên để tránh sửa trace) và request property `openerp.module.key`.
   - Không cache DB (đọc 1 row index) — đúng tức thời; nếu lỗi truy vấn → abort 500 `INTERNAL_SERVER_ERROR` (fail-closed, không cho qua).
   - Mọi lỗi trả `ApiErrorResponse` chuẩn qua `Response.status(...).type(APPLICATION_JSON).entity(new ApiErrorResponse(code, englishMessage, params))`; mapper `WebApplicationExceptionMapper`/`GlobalExceptionMapper` giữ envelope 4 khuôn mẫu với `timestamp`.
3. **`TenantContext` SDK** (`plugins/sdk/.../runtime/TenantContext.java`):
   - Giữ `@RequestScoped` + getter `tenantId/user/roles/roleIds/permissions/branchIds/platform/serviceToken`; thêm `publicSurface` boolean + `setPublic(boolean)` (hoặc field mới).
   - **Xóa** `InProcessTenantContextFilter` và `TenantContextFilter` (container mode) — `ModuleAccessFilter` là nơi duy nhất populate.
   - SDK `PermissionEnforcementFilter`: giữ logic; bỏ giả định “gateway context”; thông báo lỗi 401 dùng `UNAUTHORIZED`; nếu `context.platform()` → return; nếu `context.userId()==null` và annotation tồn tại → 401; giữ params `permission`, `required_permission`. Không cần build property.
4. **Core `PermissionEnforcementFilter`**: giữ cho endpoint Core; xóa nhánh `openerp.plugin.inprocess.dispatch`; `BlockDuringImpersonation` giữ nguyên. Không xử lý annotation SDK (khác class) nên module resource không bị kiểm 2 lần.
5. **Clear context:** `TenantContext` request-scoped tự hủy cuối request; `TenantRequestContext` request-scoped; `TenantGucFilter` commit/rollback đảm bảo GUC transaction-local hết; không lưu tenant trong static/ThreadLocal (giữ `TenantJpaContext` chỉ test fallback no-CDI).
6. **Lỗi & mã chuẩn mới** (thêm vào `core/api/ErrorCode.java` và/hoặc SDK `ErrorCode` nếu module dùng — khuyến nghị thêm đồng bộ 2 enum hoặc để module dùng `ApiException(String code)` với hằng `ModuleErrorCode` trong Core; chốt: thêm vào **Core `ErrorCode`** các mã `MODULE_DISABLED_FOR_TENANT`, `MODULE_NOT_FOUND`, `MODULE_DEPENDENCY_NOT_ENABLED`, `MODULE_DEPENDENCY_CONFLICT`, `MODULE_STATUS_INVALID`, `MODULE_LIST_SUCCESS`, `MODULE_UI_MANIFEST_SUCCESS`, `TENANT_MODULE_LIST_SUCCESS`, `MODULE_ENABLED_SUCCESS`, `MODULE_DISABLED_SUCCESS`, `PLATFORM_MODULE_LIST_SUCCESS`, `PLATFORM_TENANT_MODULE_LIST_SUCCESS`, `PLATFORM_MODULE_UPDATED_SUCCESS`, `PUBLIC_SESSION_ISSUED`, `PUBLIC_SURFACE_SCOPE_FORBIDDEN`, `LOGIN_FAILED`… (không xóa code cũ); SDK `ErrorCode` giữ nguyên cho module internal codes; nếu cần module tham chiếu mã mới thì thêm hằng tương ứng vào SDK enum).

### 3.2. Luồng public surface (form public, kiosk, signed document)

1. **Cấp session:** `POST /api/v1/public/session/form` body `{tenant_slug, form_slug}`; `POST /api/v1/public/session/kiosk` body `{tenant_slug, device_code, device_token}` (auth: allowlist `/api/v1/public`; rate limit IP `PublicRateLimiter` giữ logic từ `PluginPublicRateLimiter`). Xử lý:
   - validate body; resolve `Tenant` theo slug (Core `Tenant`); nếu không có → 404 `PUBLIC_TENANT_NOT_FOUND`.
   - xác định module key: `form` hoặc `attendance`; đọc `tenant_modules` trong `TenantJpaContext.withTenant(tenantId, ...)`/transaction (hoặc query qua `TenantGucTransaction.execute`) → nếu không ACTIVE → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`.
   - kiosk: kiểm `device_code`/`device_token` không rỗng (giữ hành vi cũ; plugin kiểm thiết bị khi dùng token); form: kiểm `form_slug` không rỗng (plugin kiểm form PUBLISHED khi dùng).
   - mint `JwtTokenService.generatePublicSurfaceToken(tenantId, moduleKey, scopeRef, 15 phút)`: claims `type=PUBLIC_SURFACE`, `iss=expectedIssuer`, `sub=public-session:<jti>`, `tenant_id`, `module_key`, `scope_ref` (form slug/device code), `jti`, `exp`, `iat`; ký cùng JWT key (không cần role/permission).
   - ghi `public_surface_sessions`? **Quyết định:** dùng lại bảng `plugin_public_sessions` (đã có) hoặc bảng mới `public_surface_sessions` để lưu `token_hash/tenant_id/module_key/expires_at/ip_hash` — chọn **bảng mới `public_surface_sessions`** (V12.0.0) vì `plugin_public_sessions` legacy; insert row (transaction tenant-scoped? bảng mới tenant_id NOT NULL + RLS? session issuance chạy chưa có GUC: dùng `TenantGucTransaction.execute(tenantId, ...)` hoặc đặt bảng vào allowlist platform/auth? RLS cần tenant; dùng `TenantJpaContext.withTenant` + GUC transaction để insert). Không bắt buộc verify session row khi dùng token (JWT exp 15 phút + signature); lưu để audit/rate-limit theo IP; có thể đối chiếu `jti` revoke nếu cần (không bắt buộc Sprint 22).
   - trả Single response code `PUBLIC_SESSION_ISSUED`, data `{ token, expires_in_seconds: 900, module_key }`; không log token.
2. **Gọi API public:** client gửi `Authorization: Bearer <public token>` tới `/api/v1/form/public/**`, `/api/v1/attendance/kiosks/**`, `/api/v1/doctpl/signed-documents/**` (các path này nằm ngoài `/api/v1/public`, không nằm trong allowlist `TenantRequestPolicy`; `TenantGucFilter` nhánh public surface xử lý token `type=PUBLIC_SURFACE`). `ModuleAccessFilter` kiểm `@PublicModuleEndpoint` + module key + `tenant_modules` ACTIVE; set `TenantContext` public. SDK `PermissionEnforcementFilter`: public resource không có `@RequirePermission` → qua; nếu có annotation → 401 (không có userId). Service đọc/ghi bảng module dưới RLS tenant từ token (form response insert, kiosk log lookup, signed doc verify).
3. **Form public page:** `PublicFormPageResource` (Core `/public/forms/{tenantSlug}/{formSlug}`) trả HTML tối giản: load CSS `/modules/form/styles.css` + script `/modules/form/main.js` (static, không token), gọi `fetch('/api/v1/public/session/form', {method:'POST', body:{tenant_slug, form_slug}})` lấy token, tạo `<op-form-fill tenant-slug form-slug ...>` và truyền token qua thuộc tính `public-token` hoặc `ModuleContext`/service (`FormService.setPublicToken(token)`); `form.service.ts` gửi `Authorization: Bearer token` cho `/api/v1/form/public/...` (bỏ query `plugin_token`); xóa chuỗi `plugin_token` khỏi HTML.
4. **Kiosk page:** `public-kiosk.component.ts` gọi `POST /api/v1/public/session/kiosk` lấy token Bearer; load `/modules/attendance/main.js` tĩnh; truyền token cho custom element (`token` property/context), attendance service gửi Header Bearer + giữ query `token` (device token) cho `/api/v1/attendance/kiosks/{deviceCode}/...`; bỏ `?plugin_token`.
5. **Signed document:** `PublicDocumentVerifyResource` giữ `GET /api/v1/public/document-verify/{token}` (anonymous, rate limit, resolve tenantId từ signed token hiện có - giữ logic `tenantFromToken` đọc payload/base64 hoặc kiểm qua `DocumentVerifyPort` trả tenant? Kiểm tra hàm `tenantFromToken` hiện tại: token chứa tenant id hoặc tra snapshot; giữ nguyên logic), kiểm `tenant_modules` document-template ACTIVE (via `TenantGucTransaction`/typed repo), gọi `DocumentVerifyPort.verify(tenantId, token)` in-process trong transaction có GUC+role (dùng `TenantJpaContext.withTenant(tenantId, () -> TenantGucTransaction.execute(tenantId, ...))`); trả JSON view như hiện tại; lỗi port → 503 `DOCTPL_VERIFY_UNAVAILABLE`.

### 3.3. Luồng platform admin

- `/api/v1/platform/**` tiếp tục qua `PlatformRoleRequiredFilter` (AUTHENTICATION, priority 1000) → `TenantGucFilter` allowlist `api/v1/platform` (không GUC) → resource Core; platform admin không có tenant context. Các endpoint platform cần thao tác dữ liệu tenant (`GET/PUT /api/v1/platform/tenants/{tenantId}/modules/*`) gọi `TenantModuleService` với tham số tenantId từ path sau khi xác thực platform token; service chạy trong transaction tenant-scoped:
  ```java
  TenantJpaContext.withTenant(tenantId, () ->
      TenantGucTransaction.execute(tenantId, () -> tenantModuleService.setStatusInternal(...)))
  ```
  (hoặc một helper `TenantScopedRunner` mới bọc cả hai; Dev chọn một cách thống nhất; bắt buộc set GUC+role để RLS áp dụng và không dùng BYPASSRLS). Audit ghi actor platform admin + tenantId target.
- `/api/v1/catalog/system/**` (platform token) xử lý như §3.1 (GUC = system tenant + `openerp.platform.module-admin`), `ModuleAccessFilter` set `TenantContext.platform=true`; catalog service giữ logic tạo/sửa dòng `tenant_id NULL`; RLS policy write cho phép vì `op_current_tenant() = system tenant` (DES-DB §3).
- `GET /api/v1/platform/modules`: đọc `ModuleRegistry` tĩnh (không DB tenant); trả list metadata.
- Không còn các route `/api/v1/platform/plugins/**`, `/api/v1/platform/plugin-credentials/**`, `/api/v1/platform/tenant-private-plugins/**`, `/api/v1/platform/tenants/{tenantId}/plugins/**`.

### 3.4. Luồng health/khởi động & failure isolation

- **Một module lỗi exception trong request:** JAX-RS `GlobalExceptionMapper`/`WebApplicationExceptionMapper` Core + SDK `GenericExceptionMapper` trả Error envelope 500 `INTERNAL_SERVER_ERROR` / `ApiException` code; `TenantGucFilter` response filter rollback transaction; lỗi không làm sập JVM. Lỗi trong `ModuleEventHandler` (outbox) được bắt trong dispatcher, tăng attempts, log code (không PII), không ném ra job thread ngoài.
- **Module tắt:** API 403 `MODULE_DISABLED_FOR_TENANT`; handler/event cho module tắt bỏ qua (log debug) — không ghi dữ liệu; UI ẩn.
- **DB/Redis down:** `/q/health/ready` DOWN; request DB lỗi → 500 envelope; Redis lỗi: session/cache fail-closed theo hành vi hiện có (SecurityContextService fallback DB nếu cache lỗi; SessionManager cần Redis → 401/503 theo code hiện có).
- **Residual risk:** module tin cậy chung JVM; lỗi OOM/memory leak một module ảnh hưởng toàn bộ; ghi nhận trong blueprint/ADR-S22-001 (chấp nhận đổi lấy monolith SME).
- **Log/trace:** `RequestTraceFilter` giữ; log không in payload/PII/secret; `openerp.module.key` đưa vào MDC/response header trace nếu có (tùy chọn); OTel tắt mặc định.

## 4. Luồng cross-module in-process

```mermaid
sequenceDiagram
    autonumber
    participant FR as Form Module Resource/Service
    participant PE as ModuleEventPublisher (SDK)
    participant OB as module_outbox_events (Core table)
    participant DIS as ModuleEventDispatcher
    participant WF as Workflow Module (ModuleEventHandler)
    participant CAT as Catalog Module (api.CatalogEntityWriteApi)
    participant DB as PostgreSQL public (RLS)

    Note over FR,CAT: Ghi chéo đồng bộ: form response submit
    FR->>CAT: CatalogEntityWriteApi.apply(command) (cùng JTA tx, cùng GUC tenant)
    CAT->>DB: kiểm inbox idempotency + insert catalog_items
    CAT-->>FR: Outcome(aggregateId, duplicate)
    FR->>PE: publish(ModuleDomainEvent: form.response.submitted, eventId)
    PE->>OB: INSERT status=PENDING (cùng tx)
    G->>DIS: after-commit callback (best effort)
    FR-->>Client: 200 FormResponse (entity_write_status=OK)

    Note over DIS,WF: Giao sự kiện in-process
    DIS->>OB: SELECT PENDING WHERE available_at <= now()
    DIS->>DIS: TenantJpaContext.withTenant(row.tenantId) + tx GUC/role
    DIS->>WF: handler.onEvent(event) (WorkflowTriggerService.handle deliveryId=eventId)
    WF->>DB: mở workflow instance idempotent theo deliveryId
    DIS->>OB: UPDATE status=DELIVERED / FAILED+backoff
```

- **Đồng bộ:** module impl interface `api` cùng transaction; không có hop mạng; nếu module đích tắt → `ModuleAccessFilter` không áp cho call nội bộ nên impl phải tự kiểm `tenant_modules` status (dùng `TenantModuleService.isEnabled(tenantId, targetKey)`) và ném `ApiException(403, "MODULE_DISABLED_FOR_TENANT", ..., params {module})` hoặc mã nghiệp vụ; form bắt và trả lỗi chuẩn.
- **Bất đồng bộ:** `module_outbox_events` (DES-DB §7) + `ModuleEventDispatcher`/`ModuleEventRelayJob`; idempotency `(tenant_id, event_id)` unique; backoff; max attempts cấu hình `openerp.module-events.max-attempts=8`, `base-backoff-seconds=5`, `max-backoff-seconds=300`, `batch-size=50`, `relay-interval-seconds=5`; test profile tắt job và gọi `dispatcher.drainOnce()` trực tiếp.
- Workflow trigger giữ `WorkflowTriggerService.handle(deliveryId, eventType, sourceModule, entity, aggregateId, payload)`; `deliveryId = event_id`; `WorkflowEventSubscriber` implement `ModuleEventHandler` khớp mọi event (theo `event_subscriptions` `*/*`), trigger filter trong DB vẫn như cũ.
- Các luồng cụ thể (X1–X15) nằm ở [ADR-S22-002 §2.5.2](../../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md#252-thay-thế-cụ-thể-từng-luồng-cross-module-hiện-có); Developer triển khai đúng từng dòng.

## 5. Loại bỏ gRPC/Kafka/gateway & bản đồ file

- Danh sách xóa/sửa cụ thể ở [ADR-S22-002 §2.6–§2.7](../../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md#26-xóa-plugin-runtimedeployergatewaygrpckafka--danh-sách-filepackage) và [ADR-S22-002 §2.5.2](../../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md#252-thay-thế-cụ-thể-từng-luồng-cross-module-hiện-có). Tóm tắt ở đây:

| Hạng mục | Quyết định cuối | Kiểm chứng |
| :--- | :--- | :--- |
| `src/plugin-gateway/**` | Xóa thư mục + compose file + k8s | `Test-Path`/grep 0 kết quả |
| `quarkus-grpc`, `cross_plugin_v1.proto`, `@GrpcService`, `ManagedChannel` | Xóa dependency + proto + toàn bộ adapter/server trong backend/plugins | `mvn dependency:tree` (hoặc grep pom) 0; grep `@GrpcService` 0 |
| `quarkus-kafka-client`, Kafka producer/consumer/relay | Xóa dependency + class; service Kafka chỉ ở extras | grep 0; boot không cần `KAFKA_BOOTSTRAP_SERVERS` |
| `modules/plugin/**` (trừ logic chuyển Core module) | Xóa package; `TenantModuleService`/`ModuleRegistry` thay thế | grep `modules.plugin` 0 trong main |
| `modules/eventhub/**` | Chuyển cache/rate-limit sang `core.*`; xóa còn lại | grep 0 |
| Plugin UI runtime backend (`PluginInProcess*`, `PluginRuntimeGatewayResource`, `PluginUiManifestResource`, session) | Xóa | grep route `/api/v1/plugins/runtime` 0 |
| SDK/SPI rút gọn | Xóa proto/generated, `PluginDb*`, `PluginData*`, `PluginEventPublisher`; giữ API/runtime/cache tối thiểu | Compile 10 module PASS |
| Test cũ | Xóa/viết lại theo W9 | `mvn -f src/backend/pom.xml test` PASS |

**Bản đồ file chính cần thêm/sửa (ngoài danh sách xóa):**

- Thêm: `src/backend/src/main/java/com/vn9melody/openerp/core/module/{ModuleKey,ModuleDescriptor,ModuleRegistry,TenantModuleStatus,ModuleSource,TenantModule,TenantModuleRepository,TenantModuleService,ModulePermissionSeeder,ModuleAccessFilter,TenantModuleResource,ModuleQueryResource,PlatformModuleResource,ModuleErrorCode}.java`; `core/security/{PublicSurfaceAuthFilter,PublicSurfaceSessionResource,PublicSurfaceRateLimiter}.java`; `core/api/port/{OnboardingNotificationPort,DocumentVerifyPort,IamDirectoryApi}.java` + impl trong module; `core/event/{ModuleDomainEvent,ModuleEventPublisher,ModuleEventDispatcher,ModuleEventRelayJob,ModuleEventHandler}.java`; `plugins/sdk/.../runtime/PublicModuleEndpoint.java`; `plugins/sdk/.../event/ModuleEventPublisher.java` (facade); `plugins/<module>/api/*` interface cross-module; `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/{LegacySchemaMigrator,LegacySchemaMigrationReport,LegacySchemaMigrationException}.java`; `src/backend/src/main/resources/db/migration/V12.*.sql`; tests mới.
- Sửa: `src/backend/pom.xml`, `plugins/pom.xml` (nếu cần bỏ grpc/kafka deps của module — kiểm tra: plugin poms không khai báo `quarkus-grpc` trực tiếp? `document-template`/`in-app-notification`/`workflow` dùng generated `crossplugin` từ `plugin-sdk` nên chỉ cần sửa `plugins/sdk/pom.xml` bỏ `quarkus-grpc` + proto; rà toàn bộ plugin pom); `plugins/sdk/pom.xml`, `plugins/persistence-spi/**`; `src/backend/src/main/resources/application.properties`; `core/security/{TenantGucFilter,TenantRequestPolicy,AccessTokenVerifier,JwtTokenService}.java`; `core/context/{TenantRequestContext,SecurityContextService}.java`; `core/registry/EntityRegistryService.java`; `plugins/persistence-spi/.../{TenantSchemaResolver,TenantSchemaTenantResolver,TenantSchemaConnectionProvider,TenantSchemaConnectionResolver,AbstractPuSchema*}.java`; `plugins/sdk/.../runtime/{TenantContext,PermissionEnforcementFilter,RequirePermission}.java`; 10 module `application.properties` (bỏ cấu hình datasource/plugin runtime — lib jar đã loại file này nhưng cần dọn source/test); ~108 entity `@RegisterEntity`; các module call-site X1–X15; `modules/{iam,deployment,platform,notification,eventhub,workflow,attendance}/**` theo bảng ADR-002 §2.7; `deployments/**`, `docker-compose.yml`, `scripts/**`, `package.json`, `Makefile` (W7).

## 6. Cấu hình (`src/backend/src/main/resources/application.properties`)

| Key | Giá trị mặc định SME | Ghi chú |
| :--- | :--- | :--- |
| `quarkus.http.port` | `8088` dev; prod env `QUARKUS_HTTP_PORT=8080` | giữ |
| `quarkus.grpc.server.*` | **xóa** | không còn gRPC |
| `quarkus.datasource.*` | giữ PostgreSQL default; bỏ read datasource? **Giữ** `quarkus.datasource.read.*` tùy chọn? Handoff: đọc replica không bắt buộc; giữ cấu hình read trỏ primary + `openerp.datasource.read.enabled=${...:false}` để không phá test cũ nếu còn; hoặc xóa hẳn để đơn giản? **Quyết định:** giữ nguyên cấu hình read/dedicated nhưng mặc định tắt (`openerp.datasource.read.enabled=false`, `openerp.datasource.dedicated.enabled=false`, `openerp.datasource.replica.probe.enabled=false`); không bắt buộc replica/PgBouncer; docs ghi là tùy chọn ngoài SME mặc định | không phá Core hiện có; không cần container replica |
| `quarkus.hibernate-orm."pu-<key>".datasource` | `<default>` | 10 PU |
| `quarkus.hibernate-orm."pu-<key>".multitenant` | `DATABASE` | giữ cơ chế resolver |
| `quarkus.hibernate-orm."pu-<key>".packages` | package entity tương ứng | bảng §2.2 |
| `quarkus.flyway.*` | giữ (`migrate-at-start=true`, `baseline-on-migrate=true`, `schemas=public`) | V12 chạy chung |
| `openerp.module-events.*` | `enabled=true`, `relay-interval-seconds=5`, `max-attempts=8`, `base-backoff-seconds=5`, `max-backoff-seconds=300`, `batch-size=50`; `%test.openerp.module-events.relay.enabled=false` | job in-process |
| `openerp.public.rate-limit.per-minute` | giữ `60` (test `10000`) | public session/form/kiosk/verify |
| `openerp.storage.provider` | `local`; `openerp.storage.local.dir=${OPENERP_STORAGE_LOCAL_DIR:openerp-object-storage}` (prod `/var/lib/openerp/object-storage`) | MinIO chỉ khi override provider=minio + extras profile |
| `quarkus.mailer.*` | host/port có thể trống; `quarkus.mailer.mock=${OPENERP_MAIL_MOCK:true}` cho SME mặc định? Giữ cấu hình cũ dev localhost:1025; đặt `%prod.quarkus.mailer.mock=${OPENERP_MAIL_MOCK:true}` để không bắt buộc SMTP | không phụ thuộc dịch vụ ngoài |
| `openerp.platform.system-tenant-id` | giữ mặc định `00000000-0000-0000-0000-000000000001` | dùng cho platform catalog system GUC |
| `openerp.frontend.url` | giữ `@ConfigProperty`/property + `%prod` | không hardcode |
| Module config | gom từ plugin configs (ADR-002 §2.2) | giữ key có tiền tố module |
| Bỏ | `quarkus.kafka.*`, `openerp.outbox.*` Kafka, `openerp.plugin.*` (deployer/image/oci/schema/runtime/recovery/provisioning/credentials/fanout), `openerp.crossplugin.*`, `openerp.cross-plugin-write.*`, `openerp.plugin.db.*`, `openerp.plugin.data.*`, `openerp.eventhub.relay.*` (thay bằng `openerp.module-events.*`), `openerp.plugin.runtime.*` | xóa khỏi file và code `@ConfigProperty` tương ứng |
| `%test` | giữ Redis index `/1`, PostgreSQL `openerp_test`, `openerp_read` (nếu giữ test read routing), `quarkus.mailer.mock=true`, OTel off, events relay off | test PostgreSQL + Redis thật |

## 7. Hạ tầng SME & vận hành

### 7.1. `docker-compose.yml` mặc định (đúng 4 service)

| Service | Image/build | Container | Port | Healthcheck | Resources limit |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `postgres-primary` | `postgres:16-alpine` (giữ init scripts `docker/postgres/init/*`; bỏ script plugin role? giữ roles `openerp_app`/`openerp_job`/`openerp_platform`; có thể bỏ `04-create-plugin-db-roles.sql`/`06/07 pgbouncer` khỏi mount mặc định hoặc giữ vô hại — khuyến nghị giữ `03-create-runtime-roles.sql` + 01/02 test/read DB; gom init mới `03` theo monolith) | `openerp-postgres-primary` | 5432 | `pg_isready` | 1g (NFR mục tiêu; thực đo trong TR) |
| `redis` | `redis:7.2-alpine`, password file/env giữ | `openerp-redis` | 6379 | `redis-cli ping` | 256m |
| `backend` | build `deployments/docker/Dockerfile.backend` (context root) hoặc image `openerp-backend:sme` | `openerp-backend` | 8080 (internal; map 8088? chọn `OPENERP_BACKEND_PORT:-8088:8080` hoặc không map ra host, web proxy) | `curl -fsS http://127.0.0.1:8080/q/health/ready` | 2g |
| `web` | build `deployments/docker/Dockerfile.web` | `openerp-web` | `${OPENERP_HTTP_PORT:-8080}:8080` | `wget /healthz` | 128m |

- `depends_on` health conditions; network `openerp-net`; volumes `openerp-pgdata`, `openerp-redisdata`, `openerp-storage`; secrets qua env/file (không plaintext trong compose; dùng env interpolate có default dev như hiện tại, prod qua `.env`/secret file); `OPENERP_DEPLOYMENT_MODE` giữ nếu code còn (SINGLE_COMPANY không còn bắt buộc bundle/manifest; mặc định `MULTI_TENANT`? Giữ giá trị mặc định code hiện có, bỏ các biến `OPENERP_BUNDLE_MANIFEST`, `OPENERP_PLUGIN_FANOUT_TOKEN_FILE`, `OPENERP_PLUGIN_MASTER_KEY_FILE`, `OPENERP_PLUGIN_DEPLOYER_*`, `OPENERP_PLUGIN_RUNTIME_*`).
- **`docker-compose.extras.yml`** (profile tùy chọn): `kafka`, `kafka-ui`, `mongodb`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `postgres-replica`, `pgbouncer`, `proxy`/`tls` (nginx TLS); không service nào mặc định; compose default không cần `--profile`. Giữ `docker-compose.s13-qa.override.yml`? Đây là file QA Sprint 13; **không xóa/không sửa** nếu thuộc working tree/baseline QA; rà xem có được track không — nếu có, ghi chú để QA cập nhật ở bước 08 (không xóa bởi Developer).
- **Một lệnh:** `npm run sme:up` → `node scripts/sme/up.mjs` (sinh `.env` dev/secret file nếu thiếu, `docker compose up -d --build`, chờ 4 service healthy, in URL + trạng thái, exit 0; idempotent chạy lại); `make up` alias. `npm run sme:down`, `sme:status`, `sme:logs`, `sme:backup`, `sme:restore`, `sme:doctor`, `sme:install` (first-run wizard token/admin bootstrap). `npm run infra` giữ nghĩa cũ cho dev: `docker compose up -d postgres-primary redis` + tạo DB test (scripts/run.mjs sửa để dùng service name mới thay vì profile dev).
- **Dockerfiles:**
  - `deployments/docker/Dockerfile.backend`: stage builder `eclipse-temurin:21-jdk` (có Maven hoặc copy `mvnw`? repo không có `.mvn`/mvnw ở root? kiểm tra: `src/backend` có `mvnw`? trước đó Dockerfile cũ copy `.mvn`, `mvnw`, `pom.xml`; chọn dùng image `maven:3.9-eclipse-temurin-21` stage 1: copy `plugins`, `src/backend`; chạy `mvn -f plugins/pom.xml -DskipTests install` rồi `mvn -f src/backend/pom.xml -DskipTests package`; stage 2 `eclipse-temurin:21-jre-jammy` (glibc cho argon2), có `curl`, non-root user, copy `src/backend/target/quarkus-app/`, EXPOSE 8080, ENV `QUARKUS_HTTP_PORT=8080`, `JAVA_OPTS` cấu hình heap (theo NFR ≤2G: `-Xms128m -Xmx1536m -XX:MaxRAMPercentage=75`), HEALTHCHECK `/q/health/ready`, ENTRYPOINT java fast-jar. Không expose 9090, không copy plugin manifests/migrations, không entrypoint đọc secret file phức tạp (nếu giữ `_FILE` env support thì giữ entrypoint tối giản hoặc để Quarkus đọc env trực tiếp; prod secrets mount file `.pem`/env; ghi rõ).
  - `deployments/docker/Dockerfile.web`: stage `node:22-alpine`: copy root `package.json`, `scripts/`, `src/frontend/web`, `src/frontend/shared`, `packages/`, `plugins/*/web`; `npm ci`/`npm install` theo lockfile trong `src/frontend/web`; chạy `node scripts/build-web-sme.mjs`; stage `nginx:1.27-alpine` copy `dist/web/browser` + nginx conf (`/api/` proxy tới `backend:8080`, `/modules/` static, `/healthz`, SPA fallback). Không cần nginx proxy `/plugins-runtime/`.
- **Backup/restore/doctor (`scripts/sme/`):** `backup.mjs` (pg_dump -Fc qua `docker compose exec -T postgres-primary`, lưu `backups/openerp-*.dump` + sha256, verify format), `restore.mjs` (restore vào postgres sạch/DB đích, chặn nếu đích không rỗng trừ `--force`, kiểm bảng/row count), `doctor.mjs` (kiểm 4 container healthy, `/q/health/ready`, web `/healthz`, kết nối DB/Redis, không in secret), `migrate-legacy-schema.mjs` (gọi CLI migrator + backup trước), `up.mjs`/`down.mjs`/`status.mjs`. Xóa `scripts/onprem/*` legacy (trừ script cần giữ cho `scripts/qa` nếu tham chiếu — rà trước khi xóa; ghi trong W7).
- **K8s base (`deployments/k8s/base`):** bỏ port/env gRPC/mTLS secret/`plugin-gateway-tls`; backend image monolith 8080; web image nginx; giữ ingress/postgres/redis? Hiện base k8s chỉ có backend/web + pgbouncer manifests; cập nhật `kustomization.yaml` bỏ pgbouncer khỏi base mặc định (đưa optional) hoặc giữ nếu không gây phụ thuộc default? Handoff: "cập nhật deployments/k8s/base (backend/web images, không cần plugin)"; giữ pgbouncer là optional overlay. Xóa `deployments/k8s/plugin-gateway/`; cập nhật `docs/07_deployment_guides/k8s_production_guide.md` (không tuyên bố production hardening/HA — ngoài phạm vi A-S22-10).
- **NFR đo đạc:** không ghi số đo giả; QA đo `docker compose ps`/`docker stats`/timestamp khởi động trong TR (mục tiêu đề xuất RAM ≤4 GB, backend ready ≤60s, stack healthy ≤120s trên 4 vCPU/8 GB; nếu không đạt ghi số thực + owner theo CONF §3 AC-S22-07).

## 8. Rollback & compatibility

- **App-level:** không còn dual-mode gRPC; rollback triển khai = deploy lại commit trước Sprint 22 (vì V12 chỉ thêm bảng/policy, không phá V11 schema cũ? Lưu ý V12.11 bật RLS cho bảng module trong `public`; app cũ đọc schema `tenant_*` riêng nên không bị ảnh hưởng; bảng `plugin_*`/`tenant_plugins` còn nguyên; V12.11 không đụng schema `tenant_*`). Vì vậy rollback app khả thi trong cửa sổ QA nếu chưa drop gì.
- **DB-level:** backup pre-migration + `legacy_migration_runs` rollback (`--mode rollback --run`); không drop schema cũ.
- **Dữ liệu:** migrate idempotent; legacy schema giữ đến khi nghiệm thu; DB mới chỉ chạy V1..V12.
- **Ghi rõ cho người đọc:** mọi số liệu/đường dẫn CHƯA kiểm chứng sau thay đổi được đánh dấu trong TR/REV; tài liệu này là thiết kế mục tiêu.

## 9. Truy vết AC → DES-ARCH

| AC | Phần thiết kế |
| :--- | :--- |
| AC-S22-01 | §2 boot 1 JVM + §2.2 10 PU; ADR-002 §2.2 |
| AC-S22-02 | §5 bản đồ xóa gRPC/Kafka/gateway/lifecycle; ADR-002 §2.6 |
| AC-S22-03 | §3.1 GUC/RLS + DES-DB; migrator DES-DB §9 |
| AC-S22-04 | §3.1 ModuleAccessFilter; ADR-005; DES-API §3–§5 |
| AC-S22-05 | §3.2 public surface; DES-UI; ADR-004 |
| AC-S22-06 | §4 cross-module + ADR-002 §2.5.2; DES-API §6 |
| AC-S22-07 | §7 hạ tầng SME |
| AC-S22-08 | DELIVERY §5 danh sách docs sửa |
| AC-S22-09 | §3.1–§3.4 bảo mật/audit; DES-DB §3 RLS; test PostgreSQL+Redis |
| AC-S22-10 | DELIVERY §6–§7 ràng buộc working tree/check-docs |

## 10. Liên kết

- [DES-DB-S22-001](../db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI-S22-001](../ui/01_DES-UI-S22-001_single_web_app_module_integration.md) · [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
- [ADR-S22-001](../../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md)
