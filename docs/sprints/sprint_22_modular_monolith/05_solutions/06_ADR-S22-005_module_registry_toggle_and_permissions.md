# ADR-S22-005 — ModuleRegistry, Bật/Tắt Module Theo Tenant, Permission & Audit

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S22-005 / Architecture Decision Record / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Proposed — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate; người dùng xác nhận A-S22-04/Q-S22-05/Q-S22-12 (Pending) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md); [ADR-S22-003](./04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md); source: 10 `plugins/*/plugin.json`, `PluginPermissionSeeder`, `PluginUiManifestService`, `SecurityContextService`, `TenantGucFilter`, `PermissionEnforcementFilter`, `PluginInProcessGateFilter`, `TenantRequestPolicy`, `PlatformRoleRequiredFilter` |
| Đọc trước / đọc tiếp | [ADR-S22-004](./05_ADR-S22-004_single_web_app_and_module_ui.md) / [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) → [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) §3 → [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) §6 |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Ban hành theo HANDOFF-S22-002 1.0; trích đúng 10 module/permissions/dependencies/UI manifest từ `plugin.json` |

## 1. Bối cảnh

- Hiện trạng bật/tắt nghiệp vụ là **vòng đời plugin**: `plugin_catalog` + `plugin_versions` + `tenant_plugins` (trạng thái `NOT_INSTALLED/INSTALLING/ACTIVE/INACTIVE/UPGRADING/…`), API `/api/v1/tenant/plugins/**`, `/api/v1/platform/plugins/**`; quyền được seed bởi `PluginPermissionSeeder.seed` từ `plugin_versions.permissions` và gán `TENANT_OWNER`/`TENANT_ADMIN` + role defaults; UI manifest lọc `tenant_plugins` ACTIVE + catalog visibility + permission (`PluginUiManifestService`).
- Core có `TenantGucFilter` (AUTHENTICATION+5) xác thực Bearer, mở transaction, set GUC + `SET LOCAL ROLE openerp_app`; `SecurityContextService.getContext(tenantId,userId)` trả `UserSecurityContext` (roleCodes, roleIds, functionalPermissions, dataPolicies, branchIds/departmentIds, cache Redis `sec:ctx:{tenantId}:{userId}` TTL 900s, invalidation qua `PermissionInvalidationService`).
- Module resources hiện mount trực tiếp `/api/v1/<path>` nhưng không có gate cho path trực tiếp (chỉ có gate cho `/api/v1/plugins/runtime/{key}/...`): `PluginInProcessGateFilter` xác thực + set request properties, SDK `InProcessTenantContextFilter` đọc properties để điền `TenantContext`, SDK `PermissionEnforcementFilter` kiểm `@RequirePermission` trên module resource.
- Yêu cầu: `ModuleRegistry` trong code + `tenant_modules`; API quản lý bật/tắt theo tenant (và platform), permission module seed + kiểm backend, audit; module tắt chặn API (mã chuẩn hóa, không lộ dữ liệu) và ẩn/khóa UI, giữ dữ liệu; thay vòng đời plugin.

## 2. Quyết định

| Mã | Quyết định |
| :--- | :--- |
| D-040 | **`ModuleRegistry` tĩnh trong Core** là nguồn sự thật duy nhất cho 10 module (key enum `ModuleKey`, tên/i18n key, mô tả, version, dependency, permissions, platforms desktop/mobile, screens/contributions UI tĩnh, order menu, default enabled, event subscriptions). Không đọc `plugin_versions`/`plugin.json` lúc runtime. |
| D-041 | **Trạng thái bật/tắt theo tenant ở bảng `tenant_modules`** (`ACTIVE`/`INACTIVE`, `(tenant_id, module_key)` unique, RLS fail-closed); tắt module **giữ dữ liệu**, không xóa bảng/row; bật lại phục hồi. Không có install/uninstall/upgrade/rollback. |
| D-042 | **API toggle có permission + audit + kiểm dependency:** tenant admin `GET /api/v1/tenant/modules`, `PUT /api/v1/tenant/modules/{moduleKey}` (permission `core:module:manage`); platform admin `GET /api/v1/platform/modules`, `GET/PUT /api/v1/platform/tenants/{tenantId}/modules/{moduleKey}`; user thường `GET /api/v1/modules`, `GET /api/v1/modules/ui-manifest`. |
| D-043 | **Enforcement ở backend:** sau `TenantGucFilter`, `ModuleAccessFilter` (priority `AUTHENTICATION+10`) resolve module sở hữu resource theo package (`ResourceInfo`) → kiểm `tenant_modules.status='ACTIVE'` → 403 `MODULE_DISABLED_FOR_TENANT` (params `module`); đồng thời nạp SDK `TenantContext` từ `SecurityContextService.getContext` (không tin header client); SDK `PermissionEnforcementFilter` kiểm `@RequirePermission` trên mọi module resource (giữ nguyên). Module tắt: chặn mọi API của module (trừ kiểm tra nội bộ/đường công khai vẫn fail-closed theo token). |
| D-044 | **Permission module seed bởi app startup** (`ModulePermissionSeeder`, idempotent) từ `ModuleRegistry`: upsert vào bảng `permissions` (domain/resource/action/descriptionKey) + gán role hệ thống (`TENANT_OWNER`, `TENANT_ADMIN` được toàn bộ permission module; giữ role defaults hiện có cho `GENERAL_MANAGER`/`STAFF`/`VIEWER`: employee/form/workflow/notification như `PluginPermissionSeeder.seedPluginRoleDefaults`); thêm 2 permission Core mới `core:module:read`, `core:module:manage` (gán owner/admin). Không xóa permission cũ; không đổi code permission của 10 module (giữ đúng `domain:resource:action` từ `plugin.json`). |
| D-045 | **UI ẩn/khóa module tắt:** `/api/v1/modules/ui-manifest` chỉ trả module ACTIVE; menu/route module tắt hiển thị trạng thái khóa/empty `MODULE_SCREEN_DISABLED`; màn hình admin cho phép bật/tắt (DES-UI §5). |
| D-046 | **Default cho tenant mới/backfill:** mọi module `defaultEnabled = true` (SME dùng trọn bộ, tắt bớt nếu muốn); onboarding/backfill tạo 10 row ACTIVE (trừ row legacy `tenant_plugins` tồn tại và khác ACTIVE → INACTIVE theo DES-DB §6). Đây là quyết định thiết kế theo Q-S22-05 (DES chốt), ghi rõ trong DELIVERY để người dùng xác nhận. |
| D-047 | **Dependency:** dependency giữ đúng `plugin.json` hiện tại (bảng §3.1). Bật module yêu cầu toàn bộ dependency ACTIVE → thiếu trả 409 `MODULE_DEPENDENCY_NOT_ENABLED` (`params.missing` là danh sách key); tắt module bị module ACTIVE khác phụ thuộc → từ chối 409 `MODULE_DEPENDENCY_CONFLICT` (`params.dependents`); không tự động bật/tắt kéo theo (fail-closed, UI gợi ý thao tác theo thứ tự). |
| D-048 | **Bỏ plugin lifecycle:** xóa toàn bộ API/service/bảng runtime plugin lifecycle (DES-ARCH/ADR-002); bảng `plugin_*`/`tenant_plugins` giữ read-only lịch sử; `tenant_plugins` không còn được ghi/đọc runtime. |

## 3. ModuleRegistry — nội dung bắt buộc

### 3.1. 10 module (nguồn: `plugins/*/plugin.json` baseline)

| # | Module key (`ModuleKey`) | Tên hiển thị (i18n key mới; thay key `PLUGIN_*` cũ) | Version manifest | Dependencies (key) | Platforms | Order menu (min screen order) | Default enabled |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `catalog` | `MODULE_CATALOG_NAME` / `MODULE_CATALOG_DESCRIPTION` | 1.0.12 | — | desktop + mobile (`catalog_browse`, `catalog_picker`) | 150 (platform system screen 200) | true |
| 2 | `org-structure` | `MODULE_ORG_STRUCTURE_NAME` / `..._DESCRIPTION` | 1.1.3 | — | desktop + mobile | 130 | true |
| 3 | `employee` | `MODULE_EMPLOYEE_NAME` / `..._DESCRIPTION` | 1.2.4 | `catalog`, `org-structure`, `workflow` | desktop + mobile | 140 | true |
| 4 | `form` | `MODULE_FORM_NAME` / `..._DESCRIPTION` | 1.0.9 | `catalog` | desktop (builder), mobile (`form_public_fill`) | 130 | true |
| 5 | `workflow` | `MODULE_WORKFLOW_NAME` / `..._DESCRIPTION` | 1.0.13 | `org-structure` | desktop + mobile | 131 | true |
| 6 | `attendance` | `MODULE_ATTENDANCE_NAME` / `..._DESCRIPTION` | 1.0.2 | `catalog`, `org-structure`, `employee`, `form`, `workflow` | desktop + mobile | 140 | true |
| 7 | `document-template` | `MODULE_DOCUMENT_TEMPLATE_NAME` / `..._DESCRIPTION` | 1.0.0 | `org-structure`, `catalog`, `form`, `workflow` | desktop + mobile | 145 | true |
| 8 | `in-app-notification` | `MODULE_IN_APP_NOTIFICATION_NAME` / `..._DESCRIPTION` | 1.0.10 | — | desktop + mobile | 120 | true |
| 9 | `office-webapp` | `MODULE_OFFICE_WEBAPP_NAME` / `..._DESCRIPTION` | 1.0.0 | — | desktop + mobile | 130 | true |
| 10 | `inventory` | `MODULE_INVENTORY_NAME` / `..._DESCRIPTION` | 1.0.0 | — (theo manifest hiện tại; xem ghi chú) | desktop + mobile | 160 (mobile screen 161) | true |

> Ghi chú dependency `inventory`: `plugin.json` hiện khai báo `dependencies: []` dù code đọc org/catalog/employee/workflow/form (qua contract view/API). Trong monolith, các đọc chéo dùng module API; nếu dependency không bật, API trả dữ liệu rỗng/không tìm thấy theo hành vi service (không lỗi sập). Để an toàn nghiệp vụ, Developer/QA xác nhận giữ `[]` (đúng manifest) hay khai báo `[organization, catalog, employee, form, workflow]` (thay đổi hành vi toggle); **đề xuất giữ đúng manifest `[]`** trong Sprint 22 và ghi câu hỏi xác nhận trong DELIVERY.

### 3.2. Permissions đầy đủ (seed từ ModuleRegistry; đúng danh sách `plugin.json`)

- `catalog` (5): `catalog:type:manage`, `catalog:item:read`, `catalog:item:manage`, `catalog:item:inline-create`, `catalog:system:manage`.
- `org-structure` (10): `organization:org:manage`, `organization:branch:read`, `organization:branch:manage`, `organization:department:read`, `organization:department:manage`, `organization:membership:read`, `organization:membership:manage`, `organization:branch-access:read`, `organization:branch-access:manage`, `organization:org-chart:read`.
- `employee` (23): `employee:profile:read`, `employee:profile:create`, `employee:profile:update`, `employee:profile:archive`, `employee:profile:import`, `employee:profile:export`, `employee:assignment:manage`, `employee:reporting:manage`, `employee:contract:manage`, `employee:document:read`, `employee:document:manage`, `employee:sensitive:read`, `employee:change-request:read`, `employee:change-request:approve`, `employee:self:read`, `employee:self:update`, `employee:field-config:manage`, `employee:approval-config:manage`, `employee:onboarding:manage`, `employee:campaign:manage`, `employee:privacy:manage`, `employee:directory:read`, `employee:org-chart:read`.
- `form` (3): `form:definition:manage`, `form:response:read`, `form:response:export`.
- `workflow` (4): `workflow:definition:manage`, `workflow:instance:read`, `workflow:task:action`, `workflow:report:read`.
- `attendance` (14): `attendance:checkin:self`, `attendance:log:manage`, `attendance:kiosk:operate`, `attendance:shift:manage`, `attendance:record:read`, `attendance:record:override`, `attendance:request:submit`, `attendance:request:approve`, `attendance:leave:manage`, `attendance:timesheet:manage`, `attendance:timesheet:lock`, `attendance:timesheet:confirm`, `attendance:report:read`, `attendance:settings:manage`.
- `document-template` (13): `doctpl:template:read`, `doctpl:template:manage`, `doctpl:template:approve`, `doctpl:output:preview`, `doctpl:output:export`, `doctpl:output:print`, `doctpl:reprint:override`, `doctpl:email:send`, `doctpl:email:resend`, `doctpl:batch:run`, `doctpl:audit:read`, `doctpl:settings:manage`, `doctpl:sod:configure`.
- `in-app-notification` (3): `in-app-notification:notification:read`, `in-app-notification:notification:manage`, `in-app-notification:settings:manage`.
- `office-webapp` (3): `office:document:read`, `office:document:write`, `office:document:delete`.
- `inventory` (16): `inventory:warehouse:read`, `inventory:warehouse:manage`, `inventory:sku:read`, `inventory:sku:manage`, `inventory:stock:read`, `inventory:stock:write`, `inventory:reservation:manage`, `inventory:voucher:read`, `inventory:voucher:manage`, `inventory:voucher:post`, `inventory:voucher:approve`, `inventory:stocktake:manage`, `inventory:period:manage`, `inventory:cost:view`, `inventory:audit:read`, `inventory:config:manage`.
- Core module-admin (2): `core:module:read`, `core:module:manage` (domain `core`, resource `module`, action `read`/`manage`; gán `TENANT_OWNER`, `TENANT_ADMIN`; descriptionKey `PERM_CORE_MODULE_READ`/`PERM_CORE_MODULE_MANAGE`).

Tổng 94 permission module + 2 Core module = **96**. Test `ModuleRegistryTest` phải khẳng định số lượng + danh sách không trùng và khớp hằng số registry (không đọc file `plugin.json` runtime; có thể giữ một test so khớp tuỳ chọn trong test classpath nếu còn file manifest, nhưng nguồn chạy là registry).

### 3.3. UI manifest tĩnh (screens & contributions) trong ModuleRegistry

| Module | Screens (route, titleKey, permission, tag, order, platforms) | Contributions (slot, id, titleKey, tag, permission, order) |
| :--- | :--- | :--- |
| `catalog` | `/apps/catalog` (`CATALOG_SECTION_TITLE`, `catalog:item:read`, `op-catalog-app`, 150, desktop+mobile); `/platform/apps/catalog` (`CATALOG_SECTION_TITLE`, `catalog:system:manage`, `op-catalog-app`, 200, desktop) | — |
| `org-structure` | `/apps/organization` (`ORGANIZATION_STRUCTURE`, `organization:branch:read`, `op-org-structure-app`, 130, desktop+mobile) | — |
| `employee` | `/apps/employee` (`PLUGIN_EMPLOYEE_TITLE`, `op-employee-app`, 140, desktop+mobile, isolation `shadow`, entry `/modules/employee/main.js?isolation=shadow`) | `core.layout.user-menu.items`: `employee-menu-item` (`PLUGIN_EMPLOYEE_MY`, `op-employee-menu-item`, `employee:self:read`, 10, desktop+mobile) |
| `form` | `/apps/form` (`PLUGIN_FORM_TITLE`, `op-form-app`, 130, desktop) | — |
| `workflow` | `/apps/workflow` (`PLUGIN_WORKFLOW_TITLE`, `op-workflow-app`, 131, desktop+mobile) | `core.layout.user-menu.items`: `workflow-my-tasks-item` (`PLUGIN_WORKFLOW_MY_TASKS`, `op-workflow-menu-item`, `workflow:task:action`, 20, desktop+mobile, icon `bell`) |
| `attendance` | `/apps/attendance` (`PLUGIN_ATTENDANCE_TITLE`, `op-attendance-app`, 140, desktop+mobile) | `core.layout.user-menu.items`: `attendance-my-status-item` (`PLUGIN_ATTENDANCE_MY_ATTENDANCE`, `op-attendance-menu-item`, `attendance:checkin:self`, 25, desktop+mobile) |
| `document-template` | `/apps/document-template` (`PLUGIN_DOCTPL_TITLE`, `doctpl:template:read`, `op-document-template-app`, 145, desktop+mobile) | `core.document.print-actions`: `doctpl-output-drawer` (`PLUGIN_DOCTPL_OUTPUT_DRAWER`, `op-doctpl-output-drawer`, desktop+mobile) |
| `in-app-notification` | `/apps/in-app-notification` (`PLUGIN_IN_APP_NOTIFICATION_MENU`, `in-app-notification:notification:read`, `op-in-app-notification-app`, 120, desktop+mobile) | `core.layout.header.actions`: `notification-bell` (`PLUGIN_IN_APP_NOTIFICATION_HEADER`, `op-in-app-notification-bell`, `in-app-notification:notification:read`, 10, desktop+mobile, icon `bell`); `core.settings.system.tabs`: `notification-settings` (`PLUGIN_IN_APP_NOTIFICATION_SETTINGS`, `op-in-app-notification-settings`, `in-app-notification:settings:manage`, 20, desktop, icon `settings`) |
| `office-webapp` | `/apps/office` (`PLUGIN_OFFICE_WEBAPP_MENU`, `office:document:read`, `op-office-webapp-app`, 130, desktop+mobile) | — |
| `inventory` | `/apps/inventory` (`PLUGIN_INVENTORY_TITLE`, `inventory:stock:read`, `op-inventory-app`, 160, desktop+mobile); `/apps/inventory/m` (`PLUGIN_INVENTORY_TITLE`, `inventory:stock:read`, `op-inventory-app`, 161, mobile) | — |

- Entry của mọi screen/contribution đổi thành đường dẫn tĩnh `/modules/<key>/main.js` (giữ query `?isolation=shadow` cho employee nếu cần; Desktop/Mobile giữ field `platforms`).
- Title key giữ nguyên key hiện có trong manifest để không phá i18n hiện hữu; tên/mô tả module ở §3.1 dùng key `MODULE_*_NAME/DESCRIPTION` mới (hoặc tái dùng `PLUGIN_*_NAME` nếu đã có trong i18n web - kiểm tra khi code; bắt buộc 100% i18n, không raw text).
- Core slots: giữ danh sách `core.layout.header.actions`, `core.layout.user-menu.items`, `core.document.print-actions`, `core.settings.system.tabs`, `core.settings.sections`, `core.dashboard.widgets` khai báo tĩnh trong `ModuleRegistry` (thay bảng `plugin_ui_slots`).

### 3.4. Cấu trúc code đề xuất (Core)

| Class mới (package `com.vn9melody.openerp.core.module`) | Trách nhiệm |
| :--- | :--- |
| `ModuleKey` (enum) | 10 giá trị + `value()` = key string + `fromString`; đồng bộ 1-1 `src/frontend/shared/enums/module-key.enum.ts` |
| `ModuleDescriptor` (record) | `ModuleKey key`, `String nameKey`, `String descriptionKey`, `String version`, `List<ModuleKey> dependencies`, `List<String> permissions`, `PlatformSupport platforms`, `boolean defaultEnabled`, `int order`, `List<ModuleScreenDefinition> screens`, `List<ModuleContributionDefinition> contributions`, `List<String> eventSubscriptions` |
| `ModuleRegistry` (`@ApplicationScoped`) | `List<ModuleDescriptor> all()`, `Optional<ModuleDescriptor> find(ModuleKey|String)`, `List<ModuleDescriptor> dependentsOf(ModuleKey)`, `Set<String> allPermissions()`, `Optional<ModuleKey> moduleForPackage(String className)` (map package `...plugins.<x>.` → key), `Optional<ModuleKey> moduleForPath(String path)` (nếu cần fallback), `List<ModuleDescriptor> defaults()` |
| `TenantModule` (JPA entity `tenant_modules`) + `TenantModuleRepository` | Panache entity default PU; đọc/ghi trong tenant GUC transaction |
| `TenantModuleStatus` (enum `ACTIVE`, `INACTIVE`) / `ModuleSource` (`DEFAULT`, `TENANT_ADMIN`, `PLATFORM`) | Enum domain; TS enum nếu API trả (FE cần `ModuleStatus` enum 1-1) |
| `TenantModuleService` (`@ApplicationScoped`) | `listForTenant(tenantId)`, `isEnabled(tenantId, key)`, `setStatus(tenantId, key, status, actorUserId, source)`, `enableDefaults(tenantId)`; kiểm dependency; audit; invalidate cache; ném `ApiException` code chuẩn |
| `ModulePermissionSeeder` (`@ApplicationScoped`, `@Observes StartupEvent`) | Upsert permissions + role defaults idempotent (`permissions`, `role_permissions`); gọi `PermissionInvalidationService` khi thêm mới; khác `PluginPermissionSeeder` (xóa) |
| `ModuleAccessFilter` (`@Provider @Blocking @Priority(AUTHENTICATION+10)`, implements `ContainerRequestFilter`) | Mô tả §2 D-043 + DES-ARCH §3; đồng thời populate SDK `TenantContext` |
| `TenantModuleResource` (`/api/v1/tenant/modules`) / `ModuleQueryResource` (`/api/v1/modules`) / `PlatformModuleResource` (`/api/v1/platform/modules`, `/api/v1/platform/tenants/{tenantId}/modules`) | API §4 DES-API |

## 4. Luồng request & enforcement (tóm tắt; chi tiết DES-ARCH)

1. `TenantGucFilter` (AUTHENTICATION+5): xác thực Bearer (tenant token), mở JTA transaction, set GUC `app.current_tenant_id`/`app.tenant_id` + `SET LOCAL ROLE openerp_app`; set `TenantRequestContext` (tenantId, userId); platform token chỉ qua allowlist platform; public surface token xử lý ở `PublicSurfaceAuthFilter`/nhánh riêng (DES-ARCH §3.2).
2. `ModuleAccessFilter` (AUTHENTICATION+10, `@Blocking`):
   - bỏ qua OPTIONS; bỏ qua path không thuộc module (resource class package không khớp `plugins.<x>.`).
   - nếu public surface token: yêu cầu resource có annotation `@PublicModuleEndpoint` và module key token khớp module sở hữu resource → kiểm `tenant_modules` ACTIVE → populate `TenantContext` (tenantId, userId null, roles/permissions rỗng, public=true) → cho qua; nếu không annotation → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`.
   - nếu platform token + path `/api/v1/catalog/system/**`: TenantGucFilter đã đặt GUC = system tenant, platform=true; ModuleAccessFilter bỏ qua module gate (kiểm `PlatformRoleRequiredFilter` đã chạy trước? thứ tự: `PlatformRoleRequiredFilter` priority AUTHENTICATION=1000; `TenantGucFilter`=1005; `ModuleAccessFilter`=1010; `PermissionEnforcementFilter` Core/SDK=2000 — platform filter chạy trước, gọi lại đảm bảo `PlatformRoleRequiredFilter` không bị bỏ qua) → populate `TenantContext` platform=true.
   - tenant token thường: moduleKey từ `ResourceInfo.getResourceClass().getPackageName()`; tra `tenant_modules` trong transaction hiện tại (`SELECT status FROM tenant_modules WHERE tenant_id = :tenantId AND module_key = :key`; RLS + predicate tường minh) → nếu không ACTIVE/không có row → abort 403 với `ApiErrorResponse` `code="MODULE_DISABLED_FOR_TENANT"`, `message="Module is disabled for this tenant"`, `params={"module": key}`, `timestamp` theo mapper chuẩn; nếu ACTIVE: lấy `UserSecurityContext ctx = securityContextService.getContext(tenantId, userId)` → `tenantContext.set(tenantId, userId, ctx.roleCodes(), ctx.roleIds(), ctx.functionalPermissions(), ctx.branchIds()?, false)` (dùng các accessor hiện có của `UserSecurityContext`; nếu chưa có `memberBranchIds`/`managedBranchIds` getter công khai phù hợp, map từ context hiện có); set `TenantRequestContext.pluginKey = moduleKey` (trường đã tồn tại) để trace.
   - lỗi DB khi kiểm module → fail-closed 500/403 (không cho qua).
3. `PermissionEnforcementFilter` (SDK, priority `AUTHORIZATION`): kiểm `@RequirePermission` bằng `TenantContext` (đã populate) — giữ nguyên logic; bỏ phụ thuộc `InProcessTenantContextFilter`/build property; `TenantContextFilter` container-mode xóa. Core `PermissionEnforcementFilter` giữ cho Core endpoints; bỏ nhánh skip `openerp.plugin.inprocess.dispatch` (không còn property này).
4. `@PublicModuleEndpoint` annotation (SDK `runtime` hoặc Core `core.security`; dùng chung): đặt trên `FormPublicResource`, `KioskResource`, `SignedDocumentResource` (và endpoint public khác nếu có); `ModuleAccessFilter` dùng để chặn public token gọi endpoint không public.
5. Cache trạng thái module: đọc DB mỗi request (index `(tenant_id, module_key)` nhỏ, 1 row) là mặc định để chính xác (không stale); nếu cần cache Redis `mod:{tenantId}:{moduleKey}` TTL ngắn ≤ 30s + xóa ngay khi toggle; thiết kế chọn **đọc DB trực tiếp** (đơn giản, đúng tức thời; `tenant_modules` rows rất nhỏ) và chỉ cache UI manifest phía client có `refreshManifest` sau toggle. Ghi rõ trong DES-ARCH.

## 5. API contract (chi tiết đầy đủ tại DES-API)

| Method/path | Auth/permission | Request | Response (khuôn mẫu) | Code chính | Audit |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/modules` | Tenant Bearer; bất kỳ authenticated user (RLS tenant) | — | Single `data: { module_key, name_key, description_key, version, enabled, status, dependencies[], platforms, order }`? Danh sách → Non-paginated list `data: { items: [...] }` | `MODULE_LIST_SUCCESS` | Không |
| `GET /api/v1/modules/ui-manifest` | Tenant Bearer; user thường | Query `platform=desktop\|mobile` (tùy chọn) | Single `data: { contract_version, modules[], screens[], slots[] }` | `MODULE_UI_MANIFEST_SUCCESS` | Không |
| `GET /api/v1/tenant/modules` | Tenant Bearer; `@RequirePermission("core:module:read")` | — | Non-paginated list `data: { items: [{ module_key, name_key, description_key, status, enabled, default_enabled, dependencies, dependents, platforms, can_enable, can_disable, updated_at }] }` | `TENANT_MODULE_LIST_SUCCESS` | Không |
| `PUT /api/v1/tenant/modules/{moduleKey}` | Tenant Bearer; `@RequirePermission("core:module:manage")` | `{ "status": "ACTIVE" \| "INACTIVE" }` (dùng `ResponseKey.STATUS`) | Single `data: { module_key, status, previous_status, updated_at }` | `MODULE_ENABLED_SUCCESS` / `MODULE_DISABLED_SUCCESS` (lỗi: `MODULE_NOT_FOUND` 404, `MODULE_STATUS_INVALID` 400, `MODULE_DEPENDENCY_NOT_ENABLED` 409 params `module`,`missing`, `MODULE_DEPENDENCY_CONFLICT` 409 params `module`,`dependents`) | Có: `AuditRecorder` action `MODULE_ENABLE`/`MODULE_DISABLE`, resourceType `TENANT_MODULE`, details `{ module_key, previous_status, new_status }` |
| `GET /api/v1/platform/modules` | Platform token (PlatformRoleRequiredFilter) | — | Non-paginated list `data: { items: [ModuleDescriptorSummary] }` | `PLATFORM_MODULE_LIST_SUCCESS` | Không |
| `GET /api/v1/platform/tenants/{tenantId}/modules` | Platform token | — | Non-paginated list `data: { items: [...] }` | `PLATFORM_TENANT_MODULE_LIST_SUCCESS` | Có thể audit `PLATFORM_VIEW_TENANT_MODULES` (không bắt buộc) |
| `PUT /api/v1/platform/tenants/{tenantId}/modules/{moduleKey}` | Platform token | `{ "status": "ACTIVE" \| "INACTIVE" }` | Single `data: { module_key, status, previous_status, updated_at }` | `PLATFORM_MODULE_UPDATED_SUCCESS` (+ lỗi như trên) | Có: action `PLATFORM_MODULE_ENABLE`/`PLATFORM_MODULE_DISABLE`, actor platform admin, tenantId target |

- **Quy tắc lỗi:** mọi lỗi dùng khuôn mẫu Error `{success:false, code, message (English), params, errors:[...], timestamp}`; `errors` không chứa tiếng Việt; frontend tra i18n theo `code` + `params`. Module tắt khi gọi API module: `403 MODULE_DISABLED_FOR_TENANT` (`params:{module}`); module không tồn tại: 404 `MODULE_NOT_FOUND`; thiếu quyền: `403 IAM_PERMISSION_DENIED_FUNCTIONAL` (SDK filter hiện có).
- **Idempotency:** `PUT` với trạng thái hiện tại → trả 200 cùng code tương ứng (ví dụ gửi ACTIVE khi đang ACTIVE → `MODULE_ENABLED_SUCCESS` với `previous_status=ACTIVE`), không ghi audit trùng nếu không đổi (hoặc ghi kết quả SUCCESS idempotent; chốt: không ghi audit khi không thay đổi).
- **Tenant:** tenant luôn lấy từ token đã xác thực (`TenantRequestContext`), không nhận `tenant_id` từ body/query/header. Platform tenant endpoint nhận `{tenantId}` path nhưng chỉ platform token hợp lệ; mọi thao tác chạy trong `TenantJpaContext.withTenant(tenantId)` + transaction GUC + audit; không dùng `BYPASSRLS`.
- **Cache invalidation:** sau toggle thành công xóa `mod:*` (nếu có) và publish `PermissionInvalidationService` không cần (permission không đổi); FE gọi `refreshManifest`.

## 6. Permission seed & onboarding

- `ModulePermissionSeeder` chạy `StartupEvent` (idempotent): `INSERT INTO permissions (code, domain, resource, action, description_key, is_system) VALUES (...) ON CONFLICT (code) DO NOTHING` (hoặc update description_key nếu có); sau đó insert `role_permissions` cho `TENANT_OWNER`/`TENANT_ADMIN` (tenant_id IS NULL global roles) tất cả permission module + `core:module:read/manage`; role defaults `GENERAL_MANAGER`/`STAFF`/`VIEWER` giữ đúng SQL hiện có trong `PluginPermissionSeeder.seedPluginRoleDefaults` (employee/form/workflow/notification).
- Khi tenant mới được tạo (`TenantOnboardingService`/`FirstRunBootstrap`): gọi `TenantModuleService.enableDefaults(tenantId)` sau commit (transaction riêng, chạy dưới tenant GUC) tạo 10 row ACTIVE `source=DEFAULT`; nếu tenant tạo bởi platform (`PlatformTenantResource` nếu có) cũng gọi tương tự.
- Không cần gán permission theo từng lần bật module (permission seed toàn cục 1 lần); việc bật/tắt chỉ kiểm `tenant_modules` ở `ModuleAccessFilter` → không cần invalidate `sec:ctx:*` khi toggle (giảm phức tạp), nhưng UI phải refresh manifest + menu; nếu muốn ẩn quyền theo module ở UI, manifest đã lọc module ACTIVE trước khi kiểm permission.
- Audit toggle dùng `AuditRecorder` (bảng audit hiện có) với `AuditResult.SUCCESS`/`DENIED`; không ghi PII; `details` dùng `ResponseKey` constants (cần thêm `ResponseKey.MODULE_KEY`, `ResponseKey.PREVIOUS_STATUS`, `ResponseKey.NEW_STATUS`, `ResponseKey.MISSING_MODULES`, `ResponseKey.DEPENDENTS` — thêm vào enum Core và SDK nếu module dùng).

## 7. Hệ quả

- **Tích cực:** bỏ hoàn toàn vòng đời plugin; bật/tắt module rõ ràng, có kiểm dependency/permission/audit; tenant mới có trọn bộ SME; UI/API/DB đồng bộ; test dễ trên PostgreSQL+Redis thật.
- **Tiêu cực / lưu ý:** bảng `tenant_modules` phải backfill đúng (DES-DB); mọi module resource phụ thuộc package naming đúng `plugins.<key>.` để map module — nếu resource nằm package khác phải khai báo mapping trong `ModuleRegistry.moduleForPackage`; `inventory` dependency để ngỏ theo manifest; `core:module:*` permission mới cần thêm i18n `PERM_CORE_MODULE_*`; màn hình admin mới phải tuân thủ Data View/stable ID/i18n (DES-UI).
- **Nguồn/ngày:** chỉ thị người dùng 2026-12-17; CONF-S22-001 1.0; các quyết định mặc định (default all ACTIVE, dependency, platform UI) ghi câu hỏi xác nhận trong DELIVERY (Q-S22-05/Q-S22-12).

## 8. Liên kết

- [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) — contract đầy đủ, mã lỗi, ví dụ payload, danh sách endpoint plugin bị xóa.
- [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) §3 — filter chain, TenantContext.
- [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) §6 — DDL `tenant_modules`, backfill.
- [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) §5 — màn hình quản trị module.
- [DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) W4.
