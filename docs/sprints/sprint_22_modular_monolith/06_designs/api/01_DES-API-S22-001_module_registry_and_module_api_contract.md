# DES-API-S22-001 — Contract API: Module Registry, Bật/Tắt Module, UI Manifest, Public Session & Bản Đồ API Module

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S22-001 / Thiết kế API Contract / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate |
| Đầu vào | [ADR-S22-005](../../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [ADR-S22-004](../../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [CONF-S22-001](../../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; `.agents/rules/api_standards.md`; source `core/api/ApiResponse.java`, `core/security/{TenantGucFilter,TenantRequestPolicy}.java`, `modules/eventhub/resource/{PluginPublicSessionResource,PublicDocumentVerifyResource,PublicFormPageResource}.java`, `plugins/form/.../FormPublicResource.java` (`/api/v1/form/public`), `plugins/attendance/.../KioskResource.java` (`/api/v1/attendance/kiosks`), `plugins/document-template/.../SignedDocumentResource.java` (`/api/v1/doctpl/signed-documents`), 10 module resource `@Path` |
| Đọc trước / đọc tiếp | [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) → [DES-DB-S22-001](../db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) → DES-API-S22-001 → [DES-UI-S22-001](../ui/01_DES-UI-S22-001_single_web_app_module_integration.md) → [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Chốt contract 8 endpoint mới + public session, enum/DTO/ResponseKey, danh sách route module/public và route xóa |

## 1. Chuẩn chung (bất biến)

1. **4 khuôn mẫu phản hồi** theo [api_standards.md](../../../../../.agents/rules/api_standards.md):
   - Single: `{ "success": true, "code", "message", "params", "data": {...} }`.
   - Paginated: `data: { "items": [...], "page", "size", "total_items", "total_pages" }` (chỉ khi endpoint có phân trang; các endpoint mới Sprint 22 là List hoặc Single).
   - List: `data: { "items": [...] }`.
   - Error: `{ "success": false, "code", "message", "params", "errors": [{ "field", "code", "params" }], "timestamp" }`.
2. `code` `UPPER_SNAKE_CASE`, `message` tiếng Anh kỹ thuật, `params` object (mặc định `{}`), `errors[].code` `UPPER_SNAKE_CASE`; **không** tiếng Việt/PII trong response/log.
3. **DTO record định kiểu mạnh** (`@JsonProperty` snake_case); cấm `Map<String, Object>`; mọi key payload dùng `ResponseKey` enum (không string literal).
4. **Tenant:** tenant lấy từ token đã xác thực (`TenantRequestContext`) — không nhận `tenant_id` từ body/query/header; platform tenant endpoint nhận `{tenantId}` từ path nhưng chỉ platform token + `PlatformRoleRequiredFilter` hợp lệ.
5. **Auth:** Tenant endpoint: Bearer access token (tenant token) + permission (`@RequirePermission` hoặc Core `@RequirePermission`); Platform endpoint: Bearer platform token qua `PlatformRoleRequiredFilter`; Public session: anonymous + rate limit.
6. **i18n:** mọi `code` mới phải có key tương ứng trong `src/frontend/shared/i18n/{vi,en}.json` và plugin web i18n nơi hiển thị (DES-UI §8). `params` chỉ dùng placeholder `{module}`, `{missing}`, `{dependents}`, `{tenant}`…
7. **Cache:** response module toggle/manifest không cache HTTP (`Cache-Control: no-store`); UI tự refresh manifest sau toggle. Permission context không cần invalidate khi toggle (permission seed toàn cục).
8. **Idempotency:** `PUT` cùng trạng thái hiện tại → 200 cùng code thành công, `previous_status == status`, không ghi audit mới.
9. **Trace/audit:** request có trace header hiện hành; audit toggle dùng `AuditRecorder` hiện có; log không chứa token/public token/form payload.

## 2. Bản đồ route & quyền sở hữu module

### 2.1. Module key ↔ package ↔ prefix API (dùng cho `ModuleAccessFilter`)

| Module key | Resource package gốc | Prefix API chính (giữ nguyên baseline) |
| :--- | :--- | :--- |
| `catalog` | `com.vn9melody.openerp.plugins.catalog.resource` | `/api/v1/catalog/**` (gồm `/api/v1/catalog/system/**` — platform token), `/api/v1/catalog-entities/**` (giữ đúng resource hiện có) |
| `org-structure` | `...plugins.organization.resource` | `/api/v1/organization/**` |
| `employee` | `...plugins.employee.resource` | `/api/v1/employees/**`, `/api/v1/employee/**` |
| `form` | `...plugins.form.resource` | `/api/v1/form/**`, `/api/v1/form/public/**` (public surface) |
| `workflow` | `...plugins.workflow.resource` | `/api/v1/workflow/**` |
| `attendance` | `...plugins.attendance.resource` | `/api/v1/attendance/**`, `/api/v1/attendance/kiosks/**` (public surface), `/api/v1/attendance-ingest/**` (nếu thuộc package attendance — kiểm tra mapping, nếu nằm package khác khai báo `moduleForPackage` ngoại lệ) |
| `document-template` | `...plugins.doctpl.resource` | `/api/v1/doctpl/**`, `/api/v1/doctpl/signed-documents/**` (public surface) |
| `in-app-notification` | `...plugins.inappnotification.resource` | `/api/v1/notifications/**` (kiểm tra path resource thực tế) |
| `office-webapp` | `...plugins.office.resource` | `/api/v1/office/**` |
| `inventory` | `...plugins.inventory.resource` | `/api/v1/inventory/**` |

> Developer xác nhận danh sách prefix đúng theo `@Path` thực tế của từng resource (grep `@Path` trong `plugins/*/src/main/java`); bảng trên là mapping tối thiểu đã đối chiếu. `ModuleAccessFilter` map theo **package**, không theo URL, nên route nào thuộc package module đều được bảo vệ.

### 2.2. Route Core mới

| Method | Path | Quyền |
| :--- | :--- | :--- |
| GET | `/api/v1/modules` | Tenant Bearer, user đã xác thực (không cần permission đặc biệt) |
| GET | `/api/v1/modules/ui-manifest` | Tenant Bearer, user đã xác thực |
| GET | `/api/v1/tenant/modules` | Tenant Bearer + `core:module:read` |
| PUT | `/api/v1/tenant/modules/{moduleKey}` | Tenant Bearer + `core:module:manage` |
| GET | `/api/v1/platform/modules` | Platform Bearer (PlatformRoleRequiredFilter) |
| GET | `/api/v1/platform/tenants/{tenantId}/modules` | Platform Bearer |
| PUT | `/api/v1/platform/tenants/{tenantId}/modules/{moduleKey}` | Platform Bearer |
| POST | `/api/v1/public/session/form` | Anonymous + rate limit |
| POST | `/api/v1/public/session/kiosk` | Anonymous + rate limit |

### 2.3. Route bị xóa (không còn trong monolith)

| Route cũ | Thay thế |
| :--- | :--- |
| `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/**`, `/plugins-runtime/**` | `GET /api/v1/modules/ui-manifest` + asset tĩnh `/modules/<key>/main.js` |
| `/api/v1/plugins/public-session/{pluginKey}`, `/api/v1/plugins/public-session/{pluginKey}/kiosk` | `POST /api/v1/public/session/form`, `POST /api/v1/public/session/kiosk` |
| `/api/v1/tenant/plugins/**`, `/api/v1/platform/plugins/**`, `/api/v1/platform/plugin-credentials/**`, `/api/v1/platform/tenant-private-plugins/**`, `/api/v1/platform/tenants/{tenantId}/plugins/**` | `/api/v1/tenant/modules/**`, `/api/v1/platform/modules/**`, `/api/v1/platform/tenants/{tenantId}/modules/**` |
| `/api/v1/plugins/entity-registry/**`, `/api/v1/plugins/ui-slots*`, `/api/v1/public/document-verify-tenant` (nếu có) | Entity Registry nội bộ/tra cứu Core; giữ `/api/v1/public/document-verify/{token}` |
| `/api/v1/internal/entity-write`, `/api/v1/internal/cross-plugin-writes/**`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/plugins/internal-command/**` | Không có — thay bằng in-process port (DES-ARCH §4) |
| `/api/v1/plugins/*` khác (liệt kê đầy đủ khi xóa `modules/plugin/runtime` & `modules/eventhub/resource`) | Không còn |

## 3. `GET /api/v1/modules` — Discovery module cho tenant

- **Auth:** Tenant Bearer (sau `TenantGucFilter`); *không* thuộc package module nên `ModuleAccessFilter` bỏ qua; handler tự đọc tenant từ `TenantRequestContext`.
- **Mục đích:** trả thông tin các module hiện có cho tenant hiện tại (đã hoặc chưa bật) cho UI chọn/gợi ý; list nhỏ (10 phần tử).
- **Query:** không (có thể bỏ qua query lạ).
- **Response:** List archetype `code = MODULE_LIST_SUCCESS`.

```json
{
  "success": true,
  "code": "MODULE_LIST_SUCCESS",
  "message": "Modules retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "module_key": "inventory",
        "name_key": "MODULE_INVENTORY_NAME",
        "description_key": "MODULE_INVENTORY_DESCRIPTION",
        "version": "1.0.0",
        "status": "ACTIVE",
        "enabled": true,
        "default_enabled": true,
        "dependencies": [],
        "platforms": ["desktop", "mobile"],
        "order": 160
      }
    ]
  }
}
```

- DTO `ModuleSummaryDto` (`@JsonProperty`): `module_key` (String), `name_key`, `description_key`, `version` (String), `status` (`ACTIVE|INACTIVE`, `TenantModuleStatus.name()`), `enabled` (boolean = status == ACTIVE), `default_enabled` (boolean), `dependencies` (`List<String>`), `platforms` (`List<String>`: `"desktop"`, `"mobile"`), `order` (int).
- **Lỗi:** 401 `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED` khi thiếu token; 500 `INTERNAL_SERVER_ERROR`. `tenant_modules` thiếu row (tenant mới trước backfill/onboarding) → coi `status = INACTIVE`? **Quyết định:** `TenantModuleService.listForTenant` bảo đảm mọi tenant có đủ 10 row (onboarding gọi `enableDefaults(tenantId)`; nếu row thiếu khi đọc → trả `INACTIVE`/`default_enabled` và ghi log warn; `ModuleAccessFilter` fail-closed 403 như trạng thái không ACTIVE; không tự chèn row trong GET).
- **Audit:** không.
- **ResponseKey cần:** `MODULE_KEY`, `NAME_KEY`, `DESCRIPTION_KEY`, `VERSION`, `STATUS`, `ENABLED`, `DEFAULT_ENABLED`, `DEPENDENCIES`, `PLATFORMS`, `ORDER`, `MODULES`? (trường `items` đã có `ITEMS`).

## 4. `GET /api/v1/modules/ui-manifest` — Manifest UI tĩnh cho web/mobile

### 4.1. Request

- **Auth:** Tenant Bearer (user thường); `TenantGucFilter` set GUC; `ModuleAccessFilter` bỏ qua (Core route).
- **Query:** `platform` tùy chọn `desktop|mobile`; nếu thiếu → trả tất cả screen/contribution phù hợp cả 2 (FE tự lọc hoặc backend lọc theo tham số). Giá trị khác → 400 `VALIDATION_FAILED` errors `[{field:"platform", code:"VALIDATION_INVALID_ENUM", params:{allowed:["desktop","mobile"]}}]`.
- **Nguồn dữ liệu:** `ModuleRegistry` + `TenantModuleService.listStatuses(tenantId)` + `SecurityContextService.getContext(tenantId, userId)` (permission caller). Chỉ gồm module có `tenant_modules.status = 'ACTIVE'` **và** (screen/contribution) thỏa permission của caller (`UserSecurityContext.hasPermission(perm)`; screen không khai báo permission → hiển thị cho user đã đăng nhập; nếu user context thiếu → 401 `UNAUTHORIZED`).
- Không đọc `plugin_versions`, `plugin_ui_slots`, `tenant_plugins`.

### 4.2. Response schema (Single, `code = MODULE_UI_MANIFEST_SUCCESS`)

```json
{
  "success": true,
  "code": "MODULE_UI_MANIFEST_SUCCESS",
  "message": "Module UI manifest retrieved successfully.",
  "params": {},
  "data": {
    "contract_version": "1.0",
    "modules": [
      {
        "module_key": "employee",
        "name_key": "MODULE_EMPLOYEE_NAME",
        "description_key": "MODULE_EMPLOYEE_DESCRIPTION",
        "version": "1.2.4",
        "entry": "/modules/employee/main.js",
        "platforms": ["desktop", "mobile"],
        "order": 140
      }
    ],
    "screens": [
      {
        "module_key": "employee",
        "route": "/apps/employee",
        "title_key": "EMPLOYEE_SCREEN_TITLE",
        "permission": "employee:employee:read",
        "order": 140,
        "render_mode": "WEB_COMPONENT",
        "entry": "/modules/employee/main.js",
        "tag_name": "op-employee-app",
        "platforms": ["desktop"],
        "read_only": false,
        "isolation": null
      }
    ],
    "slots": [
      {
        "slot_code": "core.layout.header.actions",
        "host": "topbar",
        "contributions": [
          {
            "contribution_id": "notification-bell",
            "module_key": "in-app-notification",
            "entry": "/modules/in-app-notification/main.js",
            "tag_name": "op-notification-bell",
            "title_key": "NOTIFICATION_BELL_TITLE",
            "permission": "notification:in-app:read",
            "order": 10,
            "platforms": ["desktop", "mobile"]
          }
        ]
      }
    ]
  }
}
```

- **`modules[]`:** chỉ module ACTIVE của tenant (và nếu `platform` query có thì lọc `platforms` chứa platform), sắp theo `order`; mỗi phần tử `{ module_key, name_key, description_key, version, entry, platforms, order }`.
- **`screens[]`:** mọi screen thuộc module ACTIVE, thỏa `platform` filter + permission; field: `module_key`, `route` (giữ route baseline: `/apps/<key>`, `/platform/apps/catalog`, `/apps/inventory/m`, `/apps/attendance/kiosk` nếu có…), `title_key` (giữ nguyên key manifest hiện có để không phá i18n; ví dụ key thật lấy từ `plugin.json` baseline khi implement — không bịa key mới nếu đã có), `permission` (nullable), `order` (int), `render_mode` (`WEB_COMPONENT`; giữ enum hiện có của manifest), `entry` (`"/modules/<key>/main.js"` — **không** query token), `tag_name` (custom element `op-*` baseline), `platforms` (`["desktop"]|["mobile"]|["desktop","mobile"]`), `read_only` (boolean, baseline), `isolation` (nullable String, ví dụ `"shadow"` cho employee nếu baseline có).
- **`slots[]`:** giữ shape hiện tại `{ slot_code, host, contributions[] }`; contribution `{ contribution_id, module_key, entry, tag_name, title_key, permission, order, platforms }`; id contribution giữ nguyên: `employee-menu-item`, `workflow-my-tasks-item`, `attendance-my-status-item`, `doctpl-output-drawer`, `notification-bell`, `notification-settings`; `entry` đổi `/modules/<key>/main.js`. Core slots: `core.layout.header.actions`, `core.layout.user-menu.items`, `core.document.print-actions`, `core.settings.system.tabs`, `core.settings.sections`, `core.dashboard.widgets`.
- **Module tắt:** không xuất hiện trong `modules/screens/slots`; UI xóa menu; nếu route đang mở → gọi API module → 403 `MODULE_DISABLED_FOR_TENANT`, UI hiển thị empty state `MODULE_SCREEN_DISABLED` (theo code lỗi, có key i18n).
- **Lỗi:** 400 `VALIDATION_FAILED`; 401 `UNAUTHORIZED`; 500 `INTERNAL_SERVER_ERROR`.
- **Audit:** không.
- **Cache:** `Cache-Control: no-store`; client giữ signal và gọi lại sau toggle.
- **DTO:** `ModuleUiManifestDto(contractVersion, modules, screens, slots)`; `ModuleUiModuleDto`; `ModuleUiScreenDto`; `ModuleUiSlotDto`; `ModuleUiContributionDto`; `Platform` enum Java `Desktop|Mobile` map sang chữ thường `"desktop"|"mobile"` qua `@JsonValue` (enum TS `ModulePlatform = 'desktop' | 'mobile'`).

## 5. API quản trị module (tenant admin & platform admin)

### 5.1. `GET /api/v1/tenant/modules`

- **Auth:** Tenant Bearer + `@RequirePermission("core:module:read")`; tenant từ token; `TenantGucFilter` GUC + role; chạy trong transaction request (RLS áp `tenant_modules`).
- **Response:** List archetype `code = TENANT_MODULE_LIST_SUCCESS`; 10 phần tử sắp theo `ModuleRegistry.order`.

```json
{
  "success": true,
  "code": "TENANT_MODULE_LIST_SUCCESS",
  "message": "Tenant modules retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "module_key": "attendance",
        "name_key": "MODULE_ATTENDANCE_NAME",
        "description_key": "MODULE_ATTENDANCE_DESCRIPTION",
        "version": "1.0.2",
        "status": "INACTIVE",
        "enabled": false,
        "default_enabled": true,
        "dependencies": ["catalog", "org-structure", "employee", "form", "workflow"],
        "dependents": [],
        "platforms": ["desktop", "mobile"],
        "can_enable": false,
        "can_disable": false,
        "updated_at": "2026-12-17T08:00:00Z",
        "row_version": 2
      }
    ]
  }
}
```

- **DTO `TenantModuleAdminDto`:** `module_key`, `name_key`, `description_key`, `version`, `status` (`ACTIVE|INACTIVE`), `enabled` (boolean), `default_enabled`, `dependencies` (`List<String>`), `dependents` (`List<String>` — các module ACTIVE khác đang phụ thuộc module này), `platforms`, `can_enable` (boolean — mọi dependency ACTIVE & module đang INACTIVE), `can_disable` (boolean — module đang ACTIVE & không có dependent ACTIVE), `updated_at` (ISO 8601 UTC; null nếu row chưa có), `row_version` (int; 0 nếu row chưa có).
- **Lỗi:** 401 `UNAUTHORIZED`; 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (params `permission: "core:module:read"`); 500.
- **Audit:** không.

### 5.2. `PUT /api/v1/tenant/modules/{moduleKey}`

- **Auth:** Tenant Bearer + `@RequirePermission("core:module:manage")`; `@Transactional`; actor = `tenantContext.userId()`.
- **Path:** `moduleKey` thuộc 10 key; không hợp lệ/không tồn tại → 404 `MODULE_NOT_FOUND` (`params: {module: moduleKey}`).
- **Request DTO `UpdateModuleStatusRequest`:**

```json
{
  "status": "ACTIVE",
  "expected_version": 2
}
```

  - `status`: bắt buộc, một trong `"ACTIVE"`, `"INACTIVE"` (dùng `ResponseKey.STATUS`; enum Java `TenantModuleStatus` ↔ TS `TenantModuleStatus`). Thiếu/sai → 400 `VALIDATION_FAILED` `errors: [{field:"status", code:"VALIDATION_REQUIRED"|"VALIDATION_INVALID_ENUM", params:{allowed:["ACTIVE","INACTIVE"]}}]`.
  - `expected_version`: tùy chọn int; nếu gửi và lệch `row_version` hiện tại → 409 `MODULE_STATUS_CONFLICT` (`params: {module, expected_version, current_version}`) — kiểm tra sau khi có row (row chưa có coi version 0).
- **Quy tắc nghiệp vụ:**
  1. Module `target`: kiểm trong `ModuleRegistry`; không có → 404 `MODULE_NOT_FOUND`.
  2. Trạng thái hiện tại đọc từ `tenant_modules` (nếu thiếu row → tạo row `INACTIVE` source `DEFAULT`? **Quyết định:** row thiếu được coi là `INACTIVE` và `update` sẽ upsert row khi bật; để đơn giản, `enableDefaults` bảo đảm row luôn tồn tại; nếu thiếu, `setStatus` tạo row với status mục tiêu).
  3. Nếu `status == ACTIVE`: kiểm mọi `dependency` ACTIVE trong `tenant_modules`; thiếu → 409 `MODULE_DEPENDENCY_NOT_ENABLED`, `params: {module: key, missing: ["org-structure","workflow"]}` (mảng key thiếu, sắp theo thứ tự registry). Không tự bật kéo theo.
  4. Nếu `status == INACTIVE`: tìm các module khác trong registry có `dependencies` chứa module này và đang ACTIVE → 409 `MODULE_DEPENDENCY_CONFLICT`, `params: {module: key, dependents: ["employee","attendance"]}`. Không tự tắt kéo theo.
  5. Không đổi trạng thái: `status == current` → trả 200 code `MODULE_ENABLED_SUCCESS`/`MODULE_DISABLED_SUCCESS` theo trạng thái, `previous_status == status`, không ghi audit, không tăng `row_version`.
  6. Đổi trạng thái: cập nhật `status`, `enabled_at`/`disabled_at` = now() tương ứng, `enabled_by`/`disabled_by` = actor (hoặc null khi hiển nhiên; chọn actor), `source = 'TENANT_ADMIN'`, `updated_at = now()`, `row_version = row_version + 1`; ghi audit; commit; không cần invalidate permission cache.
- **Response:** Single archetype; `code = MODULE_ENABLED_SUCCESS` nếu status mới ACTIVE, `MODULE_DISABLED_SUCCESS` nếu INACTIVE.

```json
{
  "success": true,
  "code": "MODULE_ENABLED_SUCCESS",
  "message": "Module enabled successfully.",
  "params": {},
  "data": {
    "module_key": "attendance",
    "status": "ACTIVE",
    "previous_status": "INACTIVE",
    "row_version": 3,
    "updated_at": "2026-12-17T08:10:00Z"
  }
}
```

- **DTO `TenantModuleStatusDto`:** `module_key`, `status`, `previous_status`, `row_version` (int), `updated_at` (ISO 8601 UTC).
- **Audit:** `AuditRecorder` (bảng audit hiện có): `action = MODULE_ENABLE` hoặc `MODULE_DISABLE`; `resourceType = TENANT_MODULE`; `resourceId = moduleKey`; `tenantId` từ token; `actorUserId`; `result = SUCCESS`; `details` map key bằng `ResponseKey` (`MODULE_KEY`, `PREVIOUS_STATUS`, `NEW_STATUS`, `REQUIRED_PERMISSION`? không cần) → `{ "module_key": "attendance", "previous_status": "INACTIVE", "new_status": "ACTIVE" }`. Khi bị từ chối dependency (409) có thể ghi audit `DENIED` (khuyến nghị ghi `DENIED` với `details.error_code`; không bắt buộc cho PASS AC nhưng nên có). Không ghi PII.
- **Lỗi:**

| HTTP | code | params | Khi nào |
| :--- | :--- | :--- | :--- |
| 400 | `VALIDATION_FAILED` | `{}` + `errors[]` | Body thiếu/sai enum, JSON lỗi |
| 401 | `UNAUTHORIZED` | `{}` | Thiếu/sai token |
| 403 | `IAM_PERMISSION_DENIED_FUNCTIONAL` | `{permission}` | Thiếu `core:module:manage` |
| 404 | `MODULE_NOT_FOUND` | `{module}` | moduleKey lạ |
| 409 | `MODULE_DEPENDENCY_NOT_ENABLED` | `{module, missing}` | Bật thiếu dependency ACTIVE |
| 409 | `MODULE_DEPENDENCY_CONFLICT` | `{module, dependents}` | Tắt khi còn dependent ACTIVE |
| 409 | `MODULE_STATUS_CONFLICT` | `{module, expected_version, current_version}` | `expected_version` lệch |
| 500 | `INTERNAL_SERVER_ERROR` | `{}` | Lỗi hệ thống |

- **Transaction/RLS:** handler trong request transaction đã set GUC tenant + role `openerp_app`; `TenantModuleService` truy vấn qua `TenantModuleRepository` (Panache, entity Core) — RLS chặn ghi chéo tenant kể cả khi bug predicate.
- **Ví dụ lỗi dependency (409):**

```json
{
  "success": false,
  "code": "MODULE_DEPENDENCY_NOT_ENABLED",
  "message": "Required module dependencies are not enabled for this tenant.",
  "params": {
    "module": "attendance",
    "missing": ["org-structure", "employee"]
  },
  "errors": [
    {
      "field": "dependencies",
      "code": "MODULE_DEPENDENCY_NOT_ENABLED",
      "params": { "missing": ["org-structure", "employee"] }
    }
  ],
  "timestamp": "2026-12-17T08:12:00Z"
}
```

### 5.3. Platform module endpoints

| Method + Path | Auth | Request | Response code | Audit | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/platform/modules` | Platform Bearer | — | List `PLATFORM_MODULE_LIST_SUCCESS` | Không | `items`: `ModuleRegistry` summary gồm `module_key, name_key, description_key, version, dependencies, platforms, order, default_enabled, permissions[]`? Chọn **không trả toàn bộ permissions** để gọn: `{module_key, name_key, description_key, version, dependencies, dependents? không (phụ thuộc tenant), platforms, order, default_enabled}` — thêm `permissions_count` (int, 94/…) nếu cần; không PII |
| `GET /api/v1/platform/tenants/{tenantId}/modules` | Platform Bearer | — | List `PLATFORM_TENANT_MODULE_LIST_SUCCESS` | Tùy chọn `PLATFORM_VIEW_TENANT_MODULES` | Không có tenant context từ token → chạy `TenantModuleService.listForTenant(tenantId)` trong `TenantGucTransaction.execute(tenantId, ...)`; tenant không tồn tại → 404 `TENANT_NOT_FOUND` (dùng code Core hiện có nếu đã có, nếu chưa dùng `PLATFORM_TENANT_NOT_FOUND`); response `items` như `TenantModuleAdminDto` |
| `PUT /api/v1/platform/tenants/{tenantId}/modules/{moduleKey}` | Platform Bearer | `UpdateModuleStatusRequest` (§5.2) | Single `PLATFORM_MODULE_UPDATED_SUCCESS`; `data` như `TenantModuleStatusDto` | Có: `PLATFORM_MODULE_ENABLE`/`PLATFORM_MODULE_DISABLE`, `resourceType=TENANT_MODULE`, actor = platform user id, tenantId target, details `{module_key, previous_status, new_status}` | Chạy trong `TenantGucTransaction.execute(tenantId, ...)` + `TenantJpaContext.withTenant`; `source='PLATFORM'`; cùng quy tắc dependency/idempotency/409/404 như tenant |

- Platform GET/PUT trên tenant không tồn tại → 404 `TENANT_NOT_FOUND` (hoặc code tương đương đang dùng ở `PlatformTenantResource`; Developer dùng lại đúng code hiện có để FE i18n không lệch).
- Platform token gọi `/api/v1/tenant/modules` → `PlatformRoleRequiredFilter` không chặn path này vì path không nằm platform; `TenantGucFilter` xử lý platform token? Platform token không có tenant_id → `TenantRequestPolicy` không cho qua → 401/403 (đúng hành vi hiện có). Không hỗ trợ platform token gọi API tenant.

### 5.4. Quy ước mã lỗi khi gọi API module đang tắt

- Mọi request tới resource package module mà `tenant_modules.status != ACTIVE` (hoặc thiếu row): HTTP 403, `code = MODULE_DISABLED_FOR_TENANT`, `message = "Module is disabled for this tenant."`, `params = { "module": "<module_key>" }`, `errors = [{ "field": null, "code": "MODULE_DISABLED_FOR_TENANT", "params": { "module": "<module_key>" } }]`, `timestamp`. Không lộ dữ liệu/không chạy service.
- Public resource (form public/kiosk/signed-documents): token public của module bị tắt → 403 `MODULE_DISABLED_FOR_TENANT` (cùng code) hoặc khi cấp session mới → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` (DES-ARCH §3.2).
- Resource thuộc package lạ chưa map module → 403 `MODULE_NOT_FOUND` (fail-closed, params `{module: "<package>"}` hoặc rỗng; log error cho dev).

## 6. API module & contract nội bộ

### 6.1. API 10 module giữ nguyên contract

- **Không đổi method/path/request/response** của các resource module; chỉ thay đổi backend runtime (package ở `public`, RLS, in-process) và nguồn auth/public token. FE module cập nhật prefix base URL nếu có dùng `/api/v1/plugins/runtime/...`: chuyển sang `/api/v1/<module path>` (DES-UI §4).
- Kiểm chứng: test regression RestAssured gọi ít nhất mỗi module 1 endpoint bảo vệ bằng permission (AC-S22-06/09) chạy trên PostgreSQL+Redis thật; danh sách endpoint cụ thể lấy từ resource class hiện có, không tự đặt path mới.
- **Query list module** tiếp tục dùng khuôn mẫu Paginated chuẩn (không đổi `items/page/size/total_items/total_pages`).

### 6.2. Port in-process cross-module (không phải REST)

| Port (`core.api.port` hoặc `plugins.<x>.api`) | Phương thức | Caller → Impl | Ghi chú contract |
| :--- | :--- | :--- | :--- |
| `CatalogEntityWriteApi` (`plugins.catalog.api`) | `CatalogWriteOutcome apply(CatalogWriteCommand cmd)` | form, workflow… → catalog | `CatalogWriteCommand`: `tenantId` (lấy từ `TenantContext`, không từ body), `sourceModule`, `sourceEntityType`, `sourceEntityId`, `operation` (UPSERT/DELETE), `payload` (record định kiểu), `idempotencyKey`; `CatalogWriteOutcome`: `entityId`, `status` (`APPLIED|DUPLICATE|REJECTED`), `errorCode`; cùng JTA transaction; catalog impl kiểm inbox idempotency theo `idempotencyKey`; nếu catalog INACTIVE → ném `ApiException(409, "MODULE_DEPENDENCY_NOT_ENABLED", params {module:"catalog", missing:["catalog"]})` |
| `CatalogReadApi` | `Optional<CatalogItemView> findItem(UUID itemId)`; `List<CatalogItemView> listItems(...)` | form, employee… → catalog | Record view chỉ field public; tenant từ `TenantContext`; trả rỗng nếu catalog tắt (không ném) trừ khi caller yêu cầu |
| `IamDirectoryApi` (`core.api.port`) | `Optional<UserDirectoryEntry> findUser(UUID userId)`; `List<UserDirectoryEntry> findByIds(Collection<UUID>)`; `List<UUID> usersWithPermission(String permission, UUID branchId)` (nếu caller cần) | module → Core IAM | `UserDirectoryEntry`: `userId, email, fullName, status, employeeId?`; không trả secret/password hash; Core impl đọc bảng Core (không tenant-scoped hoặc theo `TenantContext`) |
| `ScopeProjectionService` (Core, giữ) | methods hiện có | workflow/attendance → Core | Giữ nguyên signature; bỏ REST internal |
| `OnboardingNotificationPort` (`core.api.port`) | `void sendOnboardingNotification(OnboardingNotificationCommand cmd)` | Core deployment → in-app-notification/notification | Impl gửi in-app notification in-process; nếu module tắt → no-op + log debug |
| `DocumentVerifyPort` (`core.api.port`) | `DocumentVerifyResult verify(UUID tenantId, String token)` | Core public verify → document-template | `DocumentVerifyResult`: `valid`, `templateName`, `documentNumber`, `signedAt`, `signers`, `verificationCode`; lỗi hạ tầng → `DocumentVerifyException` → resource map 503 `DOCTPL_VERIFY_UNAVAILABLE` |
| `WorkflowTriggerPort` (`plugins.workflow.api`) | `void handleEvent(WorkflowTriggerCommand cmd)`; `void cancelForEntity(WorkflowCancelCommand cmd)` | form/attendance/employee → workflow | `WorkflowTriggerCommand`: `tenantId`, `deliveryId` (=eventId), `eventType`, `sourceModule`, `entityType`, `entityId`, `payload` (JSON string); idempotent theo `deliveryId`; không ném khi workflow tắt (caller bỏ qua) |
| `EmployeeDirectoryApi` (`plugins.employee.api`) | `List<EmployeeBrief> listActiveByBranch(UUID branchId)`; `Optional<EmployeeBrief> findByUserId(UUID userId)` | attendance, workflow, doctpl → employee | `EmployeeBrief`: `employeeId, userId, fullName, employeeCode, departmentId, branchId, status` |

- Tất cả port gọi trực tiếp bean CDI trong cùng transaction; **không** gọi HTTP; method tenant-scoped đọc `TenantContext.tenantId()` và PHẢI assert `tenantId` trong command bằng `TenantContext.tenantId()` (nếu lệch → `IllegalArgumentException`/500, fail-closed). Không nhận tenant từ client.
- Các giao tiếp còn lại (workflow → form, attendance → org/catalog…) tương tự; Developer rà X1–X15 ở ADR-002 §2.5.2, với mỗi luồng tạo interface trong `plugins.<impl>.api` (public package) và ghi vào bảng port của PR.

### 6.3. API công khai (public surface) — route & token

| Method + Path (giữ baseline) | Module | Token | Ghi chú |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/form/public/forms/{slug}` | form | Public surface Bearer (module `form`) **hoặc** tenant Bearer | Đọc form PUBLISHED; trước đây anonymous + `plugin_token` query → nay Bearer |
| `POST /api/v1/form/public/forms/{slug}/responses` | form | Public surface Bearer (`form`), scope_ref = slug kiểm bởi service | Ghi response + file; idempotency giữ baseline |
| `POST /api/v1/form/public/forms/{slug}/files` | form | Public surface Bearer (`form`) | Upload file công khai theo form; giới hạn size/type baseline |
| `GET /api/v1/form/public/catalog/options/{type}` | form | Public surface Bearer (`form`) | Đọc catalog option phục vụ form public (chỉ field public) |
| `GET /api/v1/form/public/signed-documents/{fileId}` | form | Public surface Bearer (`form`) | Tải file đã ký theo token? Giữ hành vi baseline (public token scope_ref kiểm quyền file nếu service hiện có; nếu baseline dùng chữ ký riêng thì giữ) |
| `GET /api/v1/attendance/kiosks/{deviceCode}/employees` | attendance | Public surface Bearer (`attendance`, scope_ref=deviceCode) | Kiosk |
| `POST /api/v1/attendance/kiosks/{deviceCode}/authenticate` | attendance | Public surface Bearer (`attendance`) | Kiosk PIN/face theo baseline |
| `POST /api/v1/attendance/kiosks/{deviceCode}/punch` | attendance | Public surface Bearer (`attendance`) | Kiosk punch |
| `GET /api/v1/doctpl/signed-documents/{token}` | document-template | Public surface Bearer (`document-template`, scope_ref = token? hoặc anonymous giữ baseline) | **Quyết định:** giữ yêu cầu Public surface Bearer (`POST /api/v1/public/session/...` không có loại cho signed-document; thêm `POST /api/v1/public/session/signed-document` body `{token}` trả token module `document-template` scope_ref=token? Hoặc cho phép path này anonymous với token chữ ký trong URL như baseline). **Chọn:** giữ anonymous cho `GET /api/v1/doctpl/signed-documents/{token}` (token chữ ký là capability trong URL, server verify chữ ký + tra tenant + RLS) để không phá QR code đã phát hành; `TenantGucFilter` resolve tenant từ `DocumentVerifyPort`/token? Cần tenant trước khi mở transaction → không được: xử lý tại resource/service bằng `TenantGucTransaction` sau khi `DocumentVerifyPort.resolveTenant(token)`? Đơn giản hơn: `GET /api/v1/public/document-verify/{token}` (Core, anonymous) trả JSON xác thực; `SignedDocumentResource` `/api/v1/doctpl/signed-documents/{token}` giữ anonymous và `TenantGucFilter` allowlist path này nhưng resource tự `TenantGucTransaction` — rủi ro cần tenant resolution; **quyết định cuối:** thêm `POST /api/v1/public/session/document` body `{"tenant_slug","token"}` trả Public surface Bearer module `document-template` scope_ref=`token`; `SignedDocumentResource` yêu cầu Public surface Bearer; QR/landing page `/public/verify/{token}` (web) gọi resolve tenant từ `/api/v1/public/document-verify/{token}` trả kèm `tenant_slug`? Không trả tenant_slug (dữ liệu khác tenant không được lộ trước xác thực); thay vào đó `POST /api/v1/public/session/document` body `{ "token": "<signed token>" }` **không cần tenant_slug**: server decode token chữ ký (đã ký HMAC/RSA) để lấy tenantId, verify signature, resolve module document-template + tenant_modules ACTIVE, cấp Public surface Bearer scope_ref=token. Đây là hợp nhất an toàn. Cập nhật `PublicDocumentVerifyResource` giữ anonymous cho `/api/v1/public/document-verify/{token}` (giữ hợp đồng cũ), dùng cùng logic resolve. |
| `GET /api/v1/public/document-verify/{token}` | Core (gọi `DocumentVerifyPort`) | Anonymous + rate limit | Giữ path/response baseline; nội bộ kiểm `tenant_modules` document-template ACTIVE (nếu tắt → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`); gọi port trong `TenantGucTransaction` |
| `GET /public/forms/{tenantSlug}/{formSlug}` (HTML) | Core | Anonymous | Trang HTML nạp `/modules/form/main.js` + CSS; JS gọi `/api/v1/public/session/form` |
| `POST /api/v1/public/session/form` | Core | Anonymous + rate limit | Cấp Public surface token module `form` |
| `POST /api/v1/public/session/kiosk` | Core | Anonymous + rate limit | Cấp Public surface token module `attendance` |
| `POST /api/v1/public/session/document` | Core | Anonymous + rate limit | Cấp Public surface token module `document-template` (bổ sung để `SignedDocumentResource` có token; nếu baseline `SignedDocumentResource` đã anonymous bằng chữ ký token trong path thì có thể giữ anonymous — chọn một và ghi rõ trong commit/PR; mặc định thiết kế dùng session endpoint này cho nhất quán Bearer) |

> **Ghi chú quyết định SignedDocument:** Để giảm phạm vi và giữ tương thích QR cũ, chọn **giữ `GET /api/v1/doctpl/signed-documents/{token}` anonymous** (token chữ ký là capability), `ModuleAccessFilter` cho phép anonymous path này **chỉ khi** resource method có `@PublicModuleEndpoint` và `SignedDocumentResource` tự resolve tenant từ chữ ký qua `DocumentVerifyPort.resolveTenant(token)` rồi chạy trong `TenantGucTransaction`; không cần `/api/v1/public/session/document`. `TenantGucFilter` xử lý path này bằng nhánh riêng: không yêu cầu Bearer, mở transaction tenant sau khi resource resolve (không thể tại filter) ⇒ **đặt endpoint verify dưới `/api/v1/public/document-verify/{token}` (Core) là con đường chính**; `SignedDocumentResource` cũ nếu còn giữ thì yêu cầu tenant Bearer (người dùng nội bộ tải bản ký) và không nhận anonymous. Chốt trong bảng §7.1.

### 6.4. Public session API chi tiết (bảng §7)

## 7. Public session API & public module endpoints

### 7.1. Danh sách endpoint public & cách xác thực (chốt)

| Endpoint | Auth | Tenant resolution |
| :--- | :--- | :--- |
| `POST /api/v1/public/session/form` | Anonymous, rate limit theo IP | `tenant_slug` trong body → `Tenant` Core |
| `POST /api/v1/public/session/kiosk` | Anonymous, rate limit theo IP | `tenant_slug` + `device_code` trong body |
| `GET/POST /api/v1/form/public/**` | `Authorization: Bearer <PUBLIC_SURFACE token module=form>` | `tenant_id` claim trong token |
| `/api/v1/attendance/kiosks/**` | `Authorization: Bearer <PUBLIC_SURFACE token module=attendance>` | `tenant_id` + `module_key` claim trong token |
| `GET /api/v1/public/document-verify/{token}` | Anonymous, rate limit | `token` là chữ ký do document-template phát hành; Core giữ logic `tenantFromToken` baseline (hoặc `DocumentVerifyPort.resolveTenant`) rồi `TenantGucTransaction` + kiểm `tenant_modules` ACTIVE |
| `GET /api/v1/doctpl/signed-documents/{token}` | Tenant Bearer (nội bộ) — **hoặc** nếu baseline đang anonymous cho QR thì chuyển tương thích qua `/api/v1/public/document-verify/{token}` và trả HTML/file kèm (QC xác nhận) | tenant token; không còn anonymous |
| `GET /public/forms/{tenantSlug}/{formSlug}` | Anonymous (HTML) | slug trong path |

### 7.2. `POST /api/v1/public/session/form`

- **Auth:** anonymous, thuộc allowlist `/api/v1/public`; `PublicSurfaceRateLimiter` (Redis) theo IP + `(tenant_slug, form_slug)`; vượt → 429 `PUBLIC_RATE_LIMITED` (`params: {retry_after}`).
- **Request DTO `PublicFormSessionRequest`:**

```json
{
  "tenant_slug": "acme-corp",
  "form_slug": "leave-request"
}
```

  - `tenant_slug` bắt buộc (trim, lowercase, 1–100 ký tự `[a-z0-9-]`); `form_slug` bắt buộc (1–150 ký tự `[a-z0-9-]`). Thiếu/sai → 400 `VALIDATION_FAILED` với `errors`.
- **Xử lý:** resolve tenant theo slug (tenant không tồn tại/không ACTIVE → 404 `PUBLIC_TENANT_NOT_FOUND`, params `{}`); đọc `tenant_modules` (module `form`) trong `TenantGucTransaction.execute(tenantId, ...)`: không ACTIVE → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` (`params: {module:"form"}`); (không gọi module để kiểm slug tồn tại — tránh lộ; form service sẽ trả lỗi khi dùng token nếu slug sai; hoặc kiểm nhẹ qua metadata? **Chọn không kiểm slug ở đây**, tránh bộ lọc tồn tại lộ dữ liệu; token scope_ref = form_slug, form service enforce); mint JWT `type=PUBLIC_SURFACE`, `tenant_id`, `module_key="form"`, `scope_ref=form_slug`, `jti`, `iat`, `exp=iat+900`, `iss` hiện có; lưu row `public_surface_sessions` (id, tenant_id, module_key, scope_ref, expires_at, ip_hash SHA-256(IP + salt cấu hình), created_at) qua `TenantGucTransaction`; không log token.
- **Response:** Single `code = PUBLIC_SESSION_ISSUED`, `params: {"expires_in": 900}` (hoặc `{}`; chọn `params` chứa `expires_in_seconds`? Dùng key `EXPIRES_IN_SECONDS`; giữ `{}` + data là đủ, nhưng code i18n có thể dùng params; chọn `params: {"expires_in_seconds": 900}`).

```json
{
  "success": true,
  "code": "PUBLIC_SESSION_ISSUED",
  "message": "Public session issued successfully.",
  "params": { "expires_in_seconds": 900 },
  "data": {
    "token": "<jwt>",
    "token_type": "Bearer",
    "expires_in_seconds": 900,
    "module_key": "form",
    "scope_ref": "leave-request"
  }
}
```

- **Lỗi:** 400 `VALIDATION_FAILED`; 404 `PUBLIC_TENANT_NOT_FOUND`; 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`; 429 `PUBLIC_RATE_LIMITED`; 500 `INTERNAL_SERVER_ERROR`.

### 7.3. `POST /api/v1/public/session/kiosk`

- **Request DTO `PublicKioskSessionRequest`:**

```json
{
  "tenant_slug": "acme-corp",
  "device_code": "KIOSK-01",
  "device_token": "<kiosk device token>"
}
```

  - `tenant_slug`, `device_code` bắt buộc; `device_token` bắt buộc (không rỗng; việc đối chiếu device token/PIN do attendance service thực hiện khi gọi punch/authenticate giữ baseline; session endpoint chỉ mint token scope_ref=device_code; nếu muốn từ chối sớm device_token rỗng → 400).
- **Xử lý:** như §7.2 với module `attendance`; `scope_ref = device_code`; cấp JWT `PUBLIC_SURFACE`, `module_key="attendance"`; lưu `public_surface_sessions`.
- **Response:** như §7.2 với `module_key: "attendance"`, `scope_ref: "KIOSK-01"`, `code = PUBLIC_SESSION_ISSUED`.
- **Lỗi:** 400; 404 `PUBLIC_TENANT_NOT_FOUND`; 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`; 429; 500.

### 7.4. Quy tắc dùng Public surface Bearer

- Client gửi `Authorization: Bearer <token>` (không query `plugin_token`, không `?token=` cho plugin token; `SignedDocument` token chữ ký trong path là ngoại lệ capability).
- `TenantGucFilter` (nhánh public surface §3.1 DES-ARCH): verify chữ ký + `type == "PUBLIC_SURFACE"` + `exp` + có `tenant_id`, `module_key`; path phải thuộc module public route (§7.1) — nếu token module `form` gọi path `attendance` → `ModuleAccessFilter` 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` (`params: {module}`); nếu gọi path không phải `@PublicModuleEndpoint` → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`.
- `TenantContext` public: `tenantId`, `userId = null`, `permissions = {}`, `platform = false`, `publicSurface = true`; `PermissionEnforcementFilter` SDK: resource public không có `@RequirePermission` → cho qua; nếu có → 401 `UNAUTHORIZED`.
- Module service đọc `TenantContext.tenantId()`; kiểm `scope_ref` (form slug/device code) từ property request `openerp.public.scope-ref` (lấy từ claim) khi cần (kiosk deviceCode path khớp claim scope_ref; form slug khớp). Không tin tham số client khác.
- Token hết hạn → 401 `UNAUTHORIZED` (message English; FE public gọi lại session endpoint).

## 8. Mã lỗi, ResponseKey, enum & DTO

### 8.1. Mã kết quả / lỗi mới (Core `ErrorCode` enum + i18n)

| Code | HTTP | Nhóm | params |
| :--- | :--- | :--- | :--- |
| `MODULE_LIST_SUCCESS` | 200 | Core module | — |
| `MODULE_UI_MANIFEST_SUCCESS` | 200 | Core module | — |
| `TENANT_MODULE_LIST_SUCCESS` | 200 | Core module | — |
| `MODULE_ENABLED_SUCCESS` | 200 | Core module | — |
| `MODULE_DISABLED_SUCCESS` | 200 | Core module | — |
| `PLATFORM_MODULE_LIST_SUCCESS` | 200 | Core module | — |
| `PLATFORM_TENANT_MODULE_LIST_SUCCESS` | 200 | Core module | — |
| `PLATFORM_MODULE_UPDATED_SUCCESS` | 200 | Core module | — |
| `PUBLIC_SESSION_ISSUED` | 200 | Public | `expires_in_seconds` |
| `MODULE_DISABLED_FOR_TENANT` | 403 | Error | `module` |
| `MODULE_NOT_FOUND` | 404 (hoặc 403 khi package lạ) | Error | `module` |
| `MODULE_DEPENDENCY_NOT_ENABLED` | 409 | Error | `module`, `missing` |
| `MODULE_DEPENDENCY_CONFLICT` | 409 | Error | `module`, `dependents` |
| `MODULE_STATUS_CONFLICT` | 409 | Error | `module`, `expected_version`, `current_version` |
| `MODULE_STATUS_INVALID` | 400 | Error | `status` |
| `TENANT_CONTEXT_REQUIRED` | 401 | Error | — |
| `PUBLIC_TENANT_NOT_FOUND` | 404 | Error | — |
| `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` | 404 | Error | `module` |
| `PUBLIC_SURFACE_SCOPE_FORBIDDEN` | 403 | Error | `module` |
| `PUBLIC_RATE_LIMITED` | 429 | Error | `retry_after` |
| `DOCTPL_VERIFY_UNAVAILABLE` | 503 | Error | — |

- `MODULE_STATUS_INVALID` dùng khi body `status` không thuộc enum (hoặc gộp vào `VALIDATION_FAILED` + `errors[].code = VALIDATION_INVALID_ENUM` — chọn **dùng `VALIDATION_FAILED` + errors chi tiết** cho validation body; vẫn giữ `MODULE_STATUS_INVALID` trong enum cho service nội bộ/legacy mapping nếu cần). Nhất quán: body lỗi → `VALIDATION_FAILED`; service ném `MODULE_STATUS_INVALID` chỉ khi trạng thái đích không hợp lệ ngoài 2 giá trị.
- Không xóa code cũ; giữ `IAM_PERMISSION_DENIED_FUNCTIONAL`, `UNAUTHORIZED`, `VALIDATION_FAILED`, `VALIDATION_REQUIRED`, `VALIDATION_INVALID_ENUM`, `INTERNAL_SERVER_ERROR`, code tenant/doctpl hiện có.
- Tên code trong Java: enum `ErrorCode` Core (thêm hằng), SDK `ErrorCode` (nếu module cần `MODULE_DISABLED_FOR_TENANT`/`PUBLIC_SURFACE_SCOPE_FORBIDDEN` thì thêm bản sao đồng bộ — test so khớp tên code giữa 2 enum; `ModuleAccessFilter` Core ném `ApiException` Core trước khi vào module nên SDK chỉ cần nếu service module ném; khuyến nghị **thêm cả hai** cho parity). Không hardcode string literal trong code mới — dùng `ErrorCode.X.getCode()`/hằng.

### 8.2. `ResponseKey` bổ sung (Core + SDK nếu dùng)

`MODULE_KEY`, `MODULES`, `MODULE_NAME_KEY`? (dùng `NAME_KEY`, `DESCRIPTION_KEY` đã có? kiểm tra enum hiện có; nếu thiếu thêm), `VERSION`, `ENABLED`, `DEFAULT_ENABLED`, `DEPENDENCIES`, `DEPENDENTS`, `PLATFORMS`, `ORDER`, `CAN_ENABLE`, `CAN_DISABLE`, `ROW_VERSION`, `EXPECTED_VERSION`, `CURRENT_VERSION`, `PREVIOUS_STATUS`, `NEW_STATUS`, `MISSING`, `CONTRACT_VERSION`, `SCREENS`, `SLOTS`, `SLOT_CODE`, `HOST`, `CONTRIBUTIONS`, `CONTRIBUTION_ID`, `ENTRY`, `TAG_NAME`, `TITLE_KEY`, `RENDER_MODE`, `READ_ONLY`, `ISOLATION`, `PERMISSION`, `TOKEN`, `TOKEN_TYPE`, `EXPIRES_IN_SECONDS`, `SCOPE_REF`, `UPDATED_AT`, `STATUS` (nếu chưa có), `PLATFORM_FILTER`? (không cần — query param string hằng trong resource). Developer rà `ResponseKey` hiện có, chỉ thêm key thiếu, không trùng; enum value trùng `getKey()` fail test.

### 8.3. Enum Java ↔ TypeScript (1-1)

| Java | TypeScript (`@shared` hoặc module host) | Giá trị |
| :--- | :--- | :--- |
| `com.vn9melody.openerp.core.module.ModuleKey` | `ModuleKey` union/const (`src/frontend/shared/module-host/module-key.ts`) | `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory` |
| `TenantModuleStatus` | `TenantModuleStatus` | `ACTIVE`, `INACTIVE` |
| `ModuleSource` | `ModuleSource` (nếu FE dùng) | `DEFAULT`, `TENANT_ADMIN`, `PLATFORM` |
| `ModulePlatform` (`@JsonValue` lowercase) | `ModulePlatform = 'desktop' \| 'mobile'` | `desktop`, `mobile` |
| `ModuleErrorCode`? — dùng `ErrorCode` Core/SDK chung | hằng code trong i18n keys | như §8.1 |
| `ResponseKey` | `ResponseKey` TS (`@shared/enums` hoặc nơi hiện có) | thêm key mới tương ứng §8.2 |

- Enum TS phải khớp tên + giá trị với Java; test grep/parity (nếu có script hiện hữu) hoặc QA kiểm qua UI; không tự tạo enum variant mới ngoài 3 enum variant chuẩn (`ColorVariant`, `SizeVariant`, `ShapeVariant` dùng cho UI, không liên quan API).

### 8.4. DTO Java mới (Core `core/module/dto` hoặc `modules/platform/dto`)

| DTO | Record fields (Java) | JSON key |
| :--- | :--- | :--- |
| `ModuleSummaryDto` | `String moduleKey, nameKey, descriptionKey, version, TenantModuleStatus status, boolean enabled, boolean defaultEnabled, List<String> dependencies, List<String> platforms, int order` | snake_case tương ứng |
| `ModuleUiManifestDto` | `String contractVersion, List<ModuleUiModuleDto> modules, List<ModuleUiScreenDto> screens, List<ModuleUiSlotDto> slots` | |
| `ModuleUiModuleDto` | `moduleKey, nameKey, descriptionKey, version, entry, List<String> platforms, int order` | |
| `ModuleUiScreenDto` | `moduleKey, route, titleKey, String permission, int order, String renderMode, entry, tagName, List<String> platforms, boolean readOnly, String isolation` | |
| `ModuleUiSlotDto` | `slotCode, host, List<ModuleUiContributionDto> contributions` | |
| `ModuleUiContributionDto` | `contributionId, moduleKey, entry, tagName, titleKey, String permission, int order, List<String> platforms` | |
| `TenantModuleAdminDto` | `moduleKey, nameKey, descriptionKey, version, TenantModuleStatus status, boolean enabled, boolean defaultEnabled, List<String> dependencies, List<String> dependents, List<String> platforms, boolean canEnable, boolean canDisable, Instant updatedAt, int rowVersion` | `updated_at` ISO-8601 UTC (`Instant` + Jackson JavaTime) |
| `UpdateModuleStatusRequest` | `@NotNull TenantModuleStatus status, Integer expectedVersion` | `expected_version` |
| `TenantModuleStatusDto` | `moduleKey, TenantModuleStatus status, previousStatus, int rowVersion, Instant updatedAt` | |
| `PlatformModuleSummaryDto` | `moduleKey, nameKey, descriptionKey, version, List<String> dependencies, List<String> platforms, int order, boolean defaultEnabled` | |
| `PublicFormSessionRequest` | `@NotBlank String tenantSlug, @NotBlank String formSlug` | |
| `PublicKioskSessionRequest` | `@NotBlank tenantSlug, @NotBlank deviceCode, @NotBlank deviceToken` (handle JsonProperty) | |
| `PublicSessionDto` | `String token, String tokenType, long expiresInSeconds, String moduleKey, String scopeRef` | |

- Response được bọc bằng helper hiện có `ApiResponse.single(code, message, params, data)` / `list(code, message, params, items)` / `ApiErrorResponse` (Core) để bảo đảm envelope; module SDK dùng helper hiện có.
- `@JsonProperty` snake_case tường minh trên record component; không dùng `Map`.

## 9. Kiểm chứng & QA

| Hạng mục | Cách QA kiểm |
| :--- | :--- |
| Contract 4 khuôn mẫu | RestAssured/JUnit `ModuleRegistryApiTest`: gọi từng endpoint mới, assert `success/code/message/params/data` (hoặc lỗi `errors/timestamp`); test trên PostgreSQL `openerp_test` + Redis thật (không H2) |
| Toggle + dependency + audit | Test bật `attendance` khi thiếu dep → 409 `MODULE_DEPENDENCY_NOT_ENABLED` params `missing`; bật lần lượt; tắt dep còn dependent → 409 `MODULE_DEPENDENCY_CONFLICT`; tắt `attendance` khi không dependent → 200 + audit row; idempotent PUT không audit mới; permission thiếu → 403; sai `expected_version` → 409 |
| Module tắt chặn API | Bật `inventory` → gọi API inventory 200; tắt → 403 `MODULE_DISABLED_FOR_TENANT` params `module`; bật lại → 200; dữ liệu còn nguyên |
| Tenant isolation | Tenant B gửi PUT module của mình chỉ ảnh hưởng B (GUC/RLS); platform token gọi `/api/v1/tenant/modules` bị từ chối; không endpoint nào nhận `tenant_id` từ body |
| UI manifest | Gọi với user thiếu permission screen → screen bị lọc; module tắt → không có trong manifest; `entry` là `/modules/<key>/main.js`; contract_version `1.0` |
| Public session | `POST /api/v1/public/session/form` → 200 token; dùng Bearer gọi `/api/v1/form/public/forms/{slug}` → 200; token form gọi kiosk → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; tenant/module tắt → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`; quá rate → 429; token hết hạn → 401 |
| Route cũ đã xóa | RestAssured gọi `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/runtime/...` → 404; grep code/dist không còn chuỗi `plugin_token`, `/api/v1/plugins/runtime` |
| Enum/DTO parity | Test đọc enum TS (hoặc QA grep) đối chiếu ModuleKey/TenantModuleStatus; DTO không dùng `Map`; `ResponseKey` không trùng value |

## 10. Truy vết AC → DES-API

| AC | Phần |
| :--- | :--- |
| AC-S22-04 | §2.2, §3–§5 (discovery, tenant/platform toggle, dependency, permission, audit), §5.4 enforcement 403 |
| AC-S22-05 | §2.3, §4, §7 (manifest, public session, bỏ plugin_token) |
| AC-S22-06 | §6 (API module giữ contract; port in-process) |
| AC-S22-09 | §1, §5.2, §8 (tenant từ token, RLS, i18n code, không secret/PII), §9 tests |

## 11. Liên kết

- [ADR-S22-005](../../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) · [ADR-S22-004](../../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) · [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-UI-S22-001](../ui/01_DES-UI-S22-001_single_web_app_module_integration.md) · [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
