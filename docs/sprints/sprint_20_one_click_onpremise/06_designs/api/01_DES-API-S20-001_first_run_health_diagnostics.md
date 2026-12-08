# Thiết Kế API — First-Run, Setup, Deployment Context, Health và Diagnostics

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S20-001 / Design (API) / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.0 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập: **Pending** |
| Đầu vào | [ADR-S20-001](../../05_solutions/02_ADR-S20-001_deployment_mode_single_company.md); [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md); [DES-ARCH-S20-001](../architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md); [CONF-S20-001](../../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) AC-S20-01/04/05/07/12; [.agents/rules/api_standards.md](../../../../../.agents/rules/api_standards.md) |
| Đọc trước / đọc tiếp | [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) · [DES-ARCH-S20-001](../architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) / [DES-UI-S20-001](../ui/01_DES-UI-S20-001_first_run_single_company.md) |

> [!IMPORTANT]
> **Chưa phải Design ready.** Contract dưới đây tuân thủ 100% 4 khuôn mẫu tại [api_standards.md](../../../../../.agents/rules/api_standards.md). Không tự tạo envelope/biến thể khác. Mọi `code` là `UPPER_SNAKE_CASE`; `message` tiếng Anh kỹ thuật; frontend i18n theo `code` + `params`.

## 1. Nguyên tắc contract

1. **4 khuôn mẫu duy nhất:**
   - Single: `{ success, code, message, params, data }`
   - Paginated: `data: { items, page, size, total_items, total_pages }`
   - List: `data: { items }`
   - Error: `{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }`
2. `code` UPPER_SNAKE_CASE; không hardcode tiếng Việt trong `errors`/`message`.
3. DTO định kiểu mạnh (`record`/class), không `Map<String,Object>`; key dùng `ResponseKey`.
4. Tenant/user lấy từ token đã xác thực; setup/support dùng bootstrap secret hoặc setup token; không tin tenant ID client.
5. Mọi endpoint ghi (first-run/support) có audit; mọi endpoint public có rate limit + `Cache-Control: no-store`.
6. Health probe `/q/health/*` là infrastructure contract, **không** thuộc 4 khuôn mẫu; ghi N/A có lý do.

## 2. Bảng endpoint

| # | Method | Path | Auth | Tenant context | Permission | Envelope |
| ---: | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | GET | `/api/v1/setup/status` | Public (rate limit) | Không | — | Single |
| 2 | POST | `/api/v1/setup/first-run` | Bootstrap secret hoặc setup token | Không (tạo tenant) | — | Single |
| 3 | POST | `/api/v1/setup/plugins/retry` | Bootstrap secret | Không | — | Single |
| 4 | GET | `/api/v1/deployment/context` | Public (rate limit) | Không | — | Single |
| 5 | GET | `/api/v1/plugins/inprocess/inventory` | Bearer tenant token | Có | `core:plugin:read` | List |
| 6 | POST | `/api/v1/internal/support/sessions` | Bootstrap secret | Không | — | Single |
| 7 | DELETE | `/api/v1/internal/support/sessions/current` | Bootstrap secret | Không | — | Single |
| 8 | GET | `/api/v1/internal/support/sessions/current` | Bootstrap secret | Không | — | Single |
| 9 | GET | `/api/v1/internal/diagnostics/snapshot` | Bootstrap secret | Không | — | Single |
| 10 | POST | `/api/v1/internal/ops/runs` | Bootstrap secret | Không | — | Single |
| 11 | GET | `/api/v1/internal/ops/runs/latest` | Bootstrap secret | Không | — | Single |
| 12 | GET | `/q/health/ready` | Internal | Không | — | Health probe (N/A) |
| 13 | GET | `/q/health/live` | Internal | Không | — | Health probe (N/A) |

**Allowlist:** các path `api/v1/setup`, `api/v1/deployment`, `api/v1/internal` phải được thêm vào `TenantRequestPolicy` allowlist (không mở tenant transaction/GUC). `api/v1/plugins/inprocess` **không** allowlist; chạy dưới tenant token + GUC.

**Proxy:** Caddy chặn `/api/v1/internal/*` từ Internet; chỉ loopback/container network gọi. Backend publish `127.0.0.1:8080` cho installer/doctor.

## 3. Endpoint chi tiết

### 3.1. `GET /api/v1/setup/status`

**Mục đích:** installer/UI biết trạng thái cài, mode, tenant/admin đã tạo, plugin default, TLS/support; không lộ secret.

**Auth:** public; rate limit 60/phút/IP; `Cache-Control: no-store`.

**Response 200 (Single):**

```json
{
  "success": true,
  "code": "SETUP_STATUS_SUCCESS",
  "message": "Setup status retrieved.",
  "params": {},
  "data": {
    "mode": "SINGLE_COMPANY",
    "state": "TENANT_READY",
    "installed": true,
    "first_run_completed": true,
    "company_name": "Acme",
    "company_slug": "acme",
    "admin_email_masked": "a***@example.com",
    "app_version": "1.0.0",
    "bundle_version": "1.0.0",
    "bundle_digest": "sha256:<64-hex-digest>",
    "schema_version": "10.3.2",
    "plugins": {
      "total": 6,
      "active": 5,
      "pending": 1,
      "failed": 0
    },
    "tls": {
      "mode": "LETSENCRYPT",
      "domain": "erp.example.com",
      "expires_at": "2027-03-07T00:00:00Z"
    },
    "support_mode": {
      "enabled": false,
      "expires_at": null
    }
  }
}
```

**Quy tắc:**

- `state`: `NOT_INSTALLED` (chưa tenant/first-run), `TENANT_READY` (first-run xong, plugin chưa đủ), `READY` (default plugin ACTIVE), `FAILED` (lỗi provisioning không retry được).
- `admin_email_masked`: che local part; public không trả full email.
- Không trả password/token/secret/path host.
- Nếu DB chưa migrate/không đọc được → 503 `SETUP_STATUS_UNAVAILABLE`.
- `plugins.total` = default bundle; `active/pending/failed` đếm `tenant_plugins`.

### 3.2. `POST /api/v1/setup/first-run`

**Mục đích:** tạo đúng 1 tenant BUSINESS + 1 TENANT_ADMIN; idempotent.

**Auth:**

- `X-OPENERP-BOOTSTRAP-SECRET: <bootstrap_secret>` (installer/CLI), hoặc
- body `setup_token` khớp SHA-256 trong `deployment_settings.setup_token_hash` (wizard), token một lần, hết hạn 60 phút.
- Không nhận Basic/Bearer tenant token. Rate limit 5/phút/IP.

**Request DTO `FirstRunRequest`:**

| Field | Kiểu | Bắt buộc | Validate |
| :--- | :--- | :--- | :--- |
| `company_name` | string | Có | 2–200 ký tự, trim |
| `company_slug` | string | Có | 2–80, `^[a-z0-9][a-z0-9-]{1,78}[a-z0-9]$` |
| `admin_email` | string | Có | email ≤320, lowercase/trim |
| `admin_full_name` | string | Có | 2–200 |
| `admin_password` | string | Có | ≥12, có hoa/thường/số/ký tự đặc biệt; không log |
| `setup_token` | string | Không | bắt buộc nếu không có bootstrap secret |

**Response 200 (Single):**

```json
{
  "success": true,
  "code": "SETUP_FIRST_RUN_SUCCESS",
  "message": "First run completed.",
  "params": {},
  "data": {
    "tenant_id": "b2c9a101-0000-4000-a000-000000000001",
    "tenant_slug": "acme",
    "admin_user_id": "b2c9a101-0000-4000-a000-000000000002",
    "admin_email": "admin@example.com",
    "state": "TENANT_READY",
    "plugins_pending": true,
    "already_completed": false,
    "next_action": "POLL_SETUP_STATUS"
  }
}
```

**Idempotency:**

- Row lock `deployment_settings` + `first_run_completed_at`.
- Nếu đã first-run và payload khớp `company_slug`/`admin_email` → 200 cùng code, `already_completed=true`, không tạo/không đổi password.
- Nếu đã first-run và payload khác → 409 `SETUP_CONFLICT` với `params: { company_slug, admin_email_masked }`, `errors: []`.
- `Idempotency-Key` header optional; state-based idempotency là nguồn chuẩn.

**Lỗi:**

| HTTP | code | Khi nào | params/errors |
| ---: | :--- | :--- | :--- |
| 400 | `VALIDATION_FAILED` | DTO invalid | `errors[]` field/code/params |
| 401 | `SETUP_BOOTSTRAP_SECRET_INVALID` | secret sai/thiếu | `{}` |
| 401 | `SETUP_SETUP_TOKEN_INVALID` | token sai/hết hạn/đã dùng | `{}` |
| 403 | `SETUP_MODE_NOT_SINGLE_COMPANY` | mode `SAAS` | `{ "mode": "SAAS" }` |
| 409 | `SETUP_CONFLICT` | đã first-run payload khác | `{ company_slug, admin_email_masked }` |
| 422 | `VALIDATION_PASSWORD_TOO_WEAK` | password yếu | `errors[{field:"admin_password", code:"VALIDATION_PASSWORD_TOO_WEAK", params:{min:12}}]` |
| 500 | `SETUP_TENANT_CREATION_FAILED` | lỗi DB/transaction | `{}` |
| 503 | `SETUP_PLUGIN_PROVISIONING_FAILED` | tenant OK, plugin default fail | `{ failed_plugins: ["plugin-key"] }` |

**Side effects:**

- Tạo tenant/user/credential/profile/UserTenant/role defaults trong transaction.
- Set `first_run_completed_at`, `company_*`, `admin_email`, `setup_token_hash=null`.
- Audit `DEPLOYMENT_FIRST_RUN_COMPLETED` (actor CLI/SYSTEM).
- Trigger provision default plugin sau commit; `plugins_pending=true` nếu chưa xong.
- Không trả password; không log body.

### 3.3. `POST /api/v1/setup/plugins/retry`

**Mục đích:** retry provision default plugin khi first-run đã tạo tenant nhưng plugin pending/fail.

**Auth:** bootstrap secret. **Body:** `{}`. **Response 200 (Single):**

```json
{
  "success": true,
  "code": "SETUP_PLUGIN_RETRY_STARTED",
  "message": "Plugin provisioning retry started.",
  "params": {},
  "data": {
    "state": "TENANT_READY",
    "plugins_pending": true,
    "retry_after_seconds": 5
  }
}
```

- Idempotent; nếu đang chạy → 200 `retry_after_seconds`.
- Nếu mode `SAAS` → 403 `SETUP_MODE_NOT_SINGLE_COMPANY`.
- Nếu không có tenant → 409 `SETUP_NOT_INSTALLED` (error envelope, `errors: []`).

### 3.4. `GET /api/v1/deployment/context`

**Mục đích:** frontend bootstrap biết mode/flags trước khi render shell; tránh nháy tenant switcher/platform menu.

**Auth:** public; rate limit 120/phút/IP; `Cache-Control: no-store`.

**Response 200 (Single):**

```json
{
  "success": true,
  "code": "DEPLOYMENT_CONTEXT_SUCCESS",
  "message": "Deployment context retrieved.",
  "params": {},
  "data": {
    "mode": "SINGLE_COMPANY",
    "single_company": true,
    "registration_enabled": false,
    "show_tenant_switcher": false,
    "platform_portal_enabled": false,
    "support_mode_enabled": false,
    "first_run_completed": true,
    "company_name": "Acme",
    "product_name": "Open-ERP"
  }
}
```

**Quy tắc:**

- `registration_enabled=false` khi `SINGLE_COMPANY`; frontend ẩn link đăng ký.
- `show_tenant_switcher=false` khi `SINGLE_COMPANY` hoặc user có ≤1 tenant; frontend vẫn có thể quyết định theo `tenants.length`.
- `platform_portal_enabled` = có support session active; frontend vẫn kiểm tra platform token; tenant user 403.
- Không trả admin email/full tenant list.

### 3.5. `GET /api/v1/plugins/inprocess/inventory`

**Mục đích:** QA/operator xem plugin in-process, version, health, entity/migration.

**Auth:** Bearer tenant token; permission `core:plugin:read`; tenant GUC bắt buộc; chỉ `SINGLE_COMPANY` (nếu `SAAS` → 404 `PLUGIN_INPROCESS_NOT_BUNDLED`).

**Response 200 (List):**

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

- `health`: `UP`, `DEGRADED`, `DOWN`, `DISABLED`, `CIRCUIT_OPEN`.
- `last_error_code` UPPER_SNAKE_CASE hoặc null.
- Không trả path host/secret.
- Nếu thiếu permission → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`.

### 3.6. Support sessions (internal)

#### `POST /api/v1/internal/support/sessions`

**Auth:** bootstrap secret. **Body:**

```json
{ "ttl_seconds": 86400, "reason": "ticket-1234", "operator": "operator@vendor.example" }
```

- `ttl_seconds` clamp 300–86400 (mặc định 86400); `reason` 3–500; `operator` optional, email/ID ≤320, mặc định `cli` nếu thiếu.
- Nếu đã có active session → 409 `SUPPORT_SESSION_ALREADY_ACTIVE` với `params: { expires_at }`.
- Không dùng mật khẩu master; `enabled_by` = `operator` (self-asserted, audit) hoặc `cli`.

**Response 200 (Single):**

```json
{
  "success": true,
  "code": "SUPPORT_SESSION_ENABLED",
  "message": "Support session enabled.",
  "params": {},
  "data": {
    "session_id": "2c1f0d8e-0000-4000-a000-000000000001",
    "enabled_by": "operator@vendor.example",
    "reason": "ticket-1234",
    "expires_at": "2026-12-08T02:00:00Z",
    "state": "ACTIVE"
  }
}
```

#### `DELETE /api/v1/internal/support/sessions/current`

- Revoke active session; response `SUPPORT_SESSION_DISABLED`, `data: null`; idempotent (không có active → 200).
- Audit `PLATFORM_SUPPORT_SESSION_DISABLED`.

#### `GET /api/v1/internal/support/sessions/current`

- Response `SUPPORT_SESSION_STATUS_SUCCESS`, data `{ session_id, enabled_by, reason, expires_at, state }` hoặc `null`.
- `state`: `ACTIVE`, `EXPIRED`, `REVOKED`, `NONE`.

**Enforcement:**

- `AuthService.login`: platform admin + mode `SINGLE_COMPANY` + no active session → 403 `AUTH_PLATFORM_LOGIN_DISABLED`.
- `PlatformRoleRequiredFilter`: mode `SINGLE_COMPANY` + platform token + no active session → 403 `SUPPORT_SESSION_REQUIRED`; session hết hạn → 403 `SUPPORT_SESSION_EXPIRED`.
- Mọi audit platform trong support mode có `support_session_id`.
- Tenant user không gọi được các endpoint internal (proxy chặn + bootstrap secret).

### 3.7. `GET /api/v1/internal/diagnostics/snapshot`

**Mục đích:** backend cung cấp snapshot metadata cho `openerp-onprem doctor --bundle`; CLI bổ sung log/container/stats host.

**Auth:** bootstrap secret.

**Response 200 (Single):**

```json
{
  "success": true,
  "code": "DIAGNOSTICS_SNAPSHOT_SUCCESS",
  "message": "Diagnostics snapshot retrieved.",
  "params": {},
  "data": {
    "snapshot_id": "b7e1c2d3-0000-4000-a000-000000000001",
    "generated_at": "2026-12-07T02:00:00Z",
    "app": {
      "app_version": "1.0.0",
      "bundle_version": "1.0.0",
      "bundle_digest": "sha256:<64-hex-digest>",
      "deployment_mode": "SINGLE_COMPANY",
      "schema_version": "10.3.2"
    },
    "migrations": {
      "flyway_max_version": "10.3.2",
      "pending": 0
    },
    "plugins": {
      "total": 6,
      "active": 6,
      "failed": 0,
      "items": [
        { "plugin_key": "catalog", "version": "1.0.10", "status": "ACTIVE", "health": "UP" }
      ]
    },
    "support_mode": {
      "enabled": false,
      "expires_at": null
    },
    "backups": {
      "last_success_at": "2026-12-07T01:00:00Z",
      "last_kind": "DAILY",
      "last_size_bytes": 123456
    },
    "tls": {
      "mode": "LETSENCRYPT",
      "domain": "erp.example.com",
      "expires_at": "2027-03-07T00:00:00Z"
    }
  }
}
```

- Không chứa secret/PII/path host; email/tenant name không có.
- Nếu payload > 10 MB → 413 `DIAGNOSTICS_TOO_LARGE` (không xảy ra với metadata; CLI tự cắt log).
- Nếu không đọc được DB/health → 503 `DIAGNOSTICS_COLLECTION_FAILED` với `params: { failed_section }`.

### 3.8. Ops run metadata (internal)

**Mục đích:** CLI `backup`/`restore`/`upgrade` ghi `backup_runs`/`upgrade_runs` qua backend thay vì SQL trực tiếp; `doctor` đọc run gần nhất.

#### `POST /api/v1/internal/ops/runs`

**Auth:** bootstrap secret. **Body:**

```json
{
  "run_type": "BACKUP",
  "kind": "DAILY",
  "status": "VERIFIED",
  "started_at": "2026-12-07T01:00:00Z",
  "finished_at": "2026-12-07T01:04:00Z",
  "archive_path": "/var/backups/openerp/openerp-backup-1.0.0-20261207T010000Z.tar.gz.enc",
  "archive_sha256": "<64-hex>",
  "archive_size_bytes": 123456,
  "app_version": "1.0.0",
  "flyway_max_version": "10.3.2",
  "encrypted": true,
  "error_code": null
}
```

- `run_type`: `BACKUP` hoặc `UPGRADE`; `kind`/`status` theo enum DB; `archive_path` chỉ nhận path tuyệt đối trong `OPENERP_BACKUP_DIR` (reject path khác).
- `UPGRADE` dùng `from_version`, `to_version`, `backup_run_id`, `incident_path` thay `archive_*`; validate.
- Response 200 (Single): `OPS_RUN_RECORDED`, data `{ run_id, run_type, status }`.
- Lỗi: 400 `VALIDATION_FAILED`, 401 `SETUP_BOOTSTRAP_SECRET_INVALID`, 409 `OPS_RUN_CONFLICT` (idempotency theo `run_id`/`archive_sha256`).

#### `GET /api/v1/internal/ops/runs/latest?run_type=BACKUP`

- Response 200 (Single): `OPS_RUN_LIST_SUCCESS`, `data: { run_id, run_type, kind, status, started_at, finished_at, archive_size_bytes, app_version, flyway_max_version, error_code }`; nếu chưa có run → `data: null`.
- Không trả `archive_path`/incident path đầy đủ; chỉ basename.
- Dùng cho `doctor`/diagnostics; không expose public.

### 3.9. Health probe `/q/health/ready`, `/q/health/live`

**N/A 4 khuôn mẫu** vì đây là infrastructure probe (SmallRye Health), không phải API nghiệp vụ; installer/QA đọc `status` + `checks`.

**Response 200 (ví dụ):**

```json
{
  "status": "UP",
  "checks": [
    { "name": "db", "status": "UP" },
    { "name": "redis", "status": "UP" },
    { "name": "flyway", "status": "UP" },
    { "name": "plugin-inprocess", "status": "UP",
      "data": { "catalog": "UP", "form": "UP", "workflow": "UP" } },
    { "name": "disk", "status": "UP", "data": { "free_bytes": 120000000000 } }
  ]
}
```

- `ready` 503 nếu DB/Redis/Flyway/default plugin fail; `live` 200 nếu process sống.
- `plugin-inprocess` DOWN không làm `live` DOWN; Core vẫn phục vụ tenant khác.
- Không trả secret; `disk` chỉ số byte.

## 4. Thay đổi API hiện có (deployment mode)

| Endpoint | Hành vi `SINGLE_COMPANY` | Error code |
| :--- | :--- | :--- |
| `POST /api/v1/auth/register/business` | Từ chối mọi đăng ký công khai | 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN` |
| `POST /api/v1/auth/register/personal` | Từ chối | 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED` |
| `POST /api/v1/auth/verify-email` | Từ chối tạo tenant PERSONAL | 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED` |
| `POST /api/v1/auth/switch-tenant` | Từ chối chuyển tenant khác | 403 `DEPLOYMENT_TENANT_SWITCH_DISABLED` |
| `GET /api/v1/auth/me/tenants` | Trả 1 tenant; không đổi shape | — |
| `POST /api/v1/auth/login` (platform admin) | Không support session → từ chối | 403 `AUTH_PLATFORM_LOGIN_DISABLED` |
| `/api/v1/platform/**` (platform token) | Không support session → từ chối | 403 `SUPPORT_SESSION_REQUIRED` / `SUPPORT_SESSION_EXPIRED` |
| `GET /api/v1/platform/health` | Thêm object `deployment` (additive) | — |

- Tất cả lỗi dùng envelope 4-template; `errors` rỗng hoặc field cụ thể; không hardcode tiếng Việt.
- `registerBusiness` không được tạo tenant trước khi trả 403; audit `DEPLOYMENT_REGISTRATION_BLOCKED`.
- `me/tenants` vẫn trả `data.items`; frontend xử lý 1 tenant.

## 5. Mã `code` mới

Thêm vào `ErrorCode` enum (Core) và TS parity `src/frontend/shared/enums/error-code.enum.ts`:

| Nhóm | Code |
| :--- | :--- |
| Setup success | `SETUP_STATUS_SUCCESS`, `SETUP_FIRST_RUN_SUCCESS`, `SETUP_PLUGIN_RETRY_STARTED` |
| Setup error | `SETUP_STATUS_UNAVAILABLE`, `SETUP_BOOTSTRAP_SECRET_INVALID`, `SETUP_SETUP_TOKEN_INVALID`, `SETUP_MODE_NOT_SINGLE_COMPANY`, `SETUP_NOT_INSTALLED`, `SETUP_CONFLICT`, `SETUP_TENANT_CREATION_FAILED`, `SETUP_PLUGIN_PROVISIONING_FAILED` |
| Rate limit | `TOO_MANY_REQUESTS` |
| Deployment success | `DEPLOYMENT_CONTEXT_SUCCESS` |
| Deployment error | `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`, `DEPLOYMENT_PERSONAL_TENANT_DISABLED`, `DEPLOYMENT_NO_TENANT_MEMBERSHIP`, `DEPLOYMENT_TENANT_SWITCH_DISABLED`, `DEPLOYMENT_MODE_CONFIG_MISMATCH`, `DEPLOYMENT_MODE_SWITCH_REJECTED`, `DEPLOYMENT_REGISTRATION_BLOCKED` |
| Support | `SUPPORT_SESSION_ENABLED`, `SUPPORT_SESSION_DISABLED`, `SUPPORT_SESSION_STATUS_SUCCESS`, `SUPPORT_SESSION_REQUIRED`, `SUPPORT_SESSION_EXPIRED`, `SUPPORT_SESSION_ALREADY_ACTIVE`, `AUTH_PLATFORM_LOGIN_DISABLED` |
| Plugin in-process | `PLUGIN_INPROCESS_INVENTORY_SUCCESS`, `PLUGIN_INPROCESS_NOT_BUNDLED`, `PLUGIN_INPROCESS_DISABLED`, `PLUGIN_INPROCESS_UNAVAILABLE`, `PLUGIN_INPROCESS_TIMEOUT`, `PLUGIN_INPROCESS_CIRCUIT_OPEN`, `PLUGIN_INPROCESS_ASSET_NOT_FOUND`, `PLUGIN_INPROCESS_ROLLBACK_UNSUPPORTED` |
| Diagnostics | `DIAGNOSTICS_SNAPSHOT_SUCCESS`, `DIAGNOSTICS_TOO_LARGE`, `DIAGNOSTICS_COLLECTION_FAILED` |
| Ops runs | `OPS_RUN_RECORDED`, `OPS_RUN_LIST_SUCCESS`, `OPS_RUN_CONFLICT` |
| Migration | `MIGRATION_REQUIRED`, `MIGRATION_DB_AHEAD_OF_APP`, `MIGRATION_BASELINE_UNTRUSTED`, `MIGRATION_FAILED` |

**Quy định:**

- `ErrorCode` enum là nguồn; chạy `node scripts/generate-error-code-ts.mjs` để đồng bộ TS; `npm run error-code:check` phải Pass.
- Code plugin-defined vẫn có thể là String (legacy) nhưng code mới của Core phải enum.
- Không trùng code với enum hiện có; kiểm tra trước khi thêm.

## 6. `ResponseKey` mới

Thêm vào `com.vn9melody.openerp.core.enums.ResponseKey` + `ResponseKey.Json`:

| Nhóm | Key |
| :--- | :--- |
| Deployment/setup | `MODE`, `STATE`, `INSTALLED`, `FIRST_RUN_COMPLETED`, `COMPANY_NAME`, `COMPANY_SLUG`, `ADMIN_EMAIL`, `ADMIN_EMAIL_MASKED`, `ADMIN_USER_ID`, `TENANT_ID`, `TENANT_SLUG`, `NEXT_ACTION`, `ALREADY_COMPLETED`, `PLUGINS_PENDING`, `MIN`, `MAX` |
| Plugin | `PLUGIN_KEY`, `PLUGIN_VERSION`, `PLUGIN_STATUS`, `PLUGIN_HEALTH`, `PLUGIN_SCOPE`, `ENTITIES_COUNT`, `MIGRATIONS_APPLIED`, `LAST_ERROR_CODE`, `INSTALLED_AT`, `FAILED_PLUGINS` |
| Support | `SUPPORT_MODE_ENABLED`, `SUPPORT_SESSION_ID`, `SUPPORT_SESSION_STATE`, `ENABLED_BY`, `REASON`, `EXPIRES_AT` |
| Deployment context | `SINGLE_COMPANY`, `REGISTRATION_ENABLED`, `SHOW_TENANT_SWITCHER`, `PLATFORM_PORTAL_ENABLED`, `PRODUCT_NAME` |
| TLS/diagnostics | `TLS_MODE`, `TLS_DOMAIN`, `TLS_EXPIRES_AT`, `APP_VERSION`, `BUNDLE_VERSION`, `BUNDLE_DIGEST`, `SCHEMA_VERSION`, `FLYWAY_MAX_VERSION`, `RETRY_AFTER_SECONDS`, `SNAPSHOT_ID`, `GENERATED_AT`, `FAILED_SECTION`, `LAST_SUCCESS_AT`, `LAST_KIND`, `LAST_SIZE_BYTES` |
| Ops runs | `RUN_ID`, `RUN_TYPE`, `RUN_KIND`, `RUN_STATUS`, `ARCHIVE_PATH`, `ARCHIVE_SHA256`, `ARCHIVE_SIZE_BYTES`, `FROM_VERSION`, `TO_VERSION`, `BACKUP_RUN_ID`, `INCIDENT_PATH`, `ERROR_CODE` |

- Không dùng string literal trong DTO; `@JsonProperty(ResponseKey.Json.X)` cho hằng compile-time.
- Test parity enum/JSON name.

## 7. Enum Java ↔ TypeScript

| Enum Java | Enum TS | Giá trị |
| :--- | :--- | :--- |
| `DeploymentMode` | `DeploymentMode` | `SAAS`, `SINGLE_COMPANY` |
| `SetupState` | `SetupState` | `NOT_INSTALLED`, `TENANT_READY`, `READY`, `FAILED` (dùng `plugins_pending` boolean cho tiến độ plugin) |
| `PluginInProcessHealth` | `PluginInProcessHealth` | `UP`, `DEGRADED`, `DOWN`, `DISABLED`, `CIRCUIT_OPEN` |
| `SupportSessionState` | `SupportSessionState` | `ACTIVE`, `EXPIRED`, `REVOKED`, `NONE` |
| `BackupKind` (internal/DB) | `BackupKind` (nếu UI) | `MANUAL`, `DAILY`, `WEEKLY`, `PRE_UPGRADE`, `PRE_RESTORE`, `PRE_MODE_SWITCH` |
| `UpgradeStatus` (internal/DB) | `UpgradeStatus` (nếu UI) | `PREFLIGHT`, `BACKUP`, `MAINTENANCE`, `MIGRATE`, `HEALTH`, `SMOKE`, `SUCCESS`, `ROLLED_BACK`, `FAILED` |

- Enum Java/TS 1-1; label i18n `enum.<enum>.<value>`; không hiển thị raw.
- `@JsonValue` cho Java enum hoặc Jackson naming; test serialization.

## 8. Idempotency, rate limit, audit

| Endpoint | Idempotency | Rate limit | Audit |
| :--- | :--- | :--- | :--- |
| `setup/status` | GET | 60/phút/IP | Không |
| `setup/first-run` | Row lock + `first_run_completed_at`; `Idempotency-Key` optional | 5/phút/IP | `DEPLOYMENT_FIRST_RUN_COMPLETED` |
| `setup/plugins/retry` | Idempotent; nếu đang chạy trả retry_after | 5/phút/IP | `DEPLOYMENT_PLUGIN_RETRY` |
| `deployment/context` | GET | 120/phút/IP | Không |
| `plugins/inprocess/inventory` | GET | Theo tenant | Không |
| `support/sessions` POST/DELETE | DELETE idempotent | 3/phút/IP | `PLATFORM_SUPPORT_SESSION_ENABLED/DISABLED` |
| `diagnostics/snapshot` | GET | 5/phút/IP | `DIAGNOSTICS_SNAPSHOT_EXPORTED` |

- Rate limiter dùng Redis/Core hiện có; trả 429 `TOO_MANY_REQUESTS` với `params: { retry_after }`.
- Audit actor: CLI/SYSTEM/platform admin; không ghi password/token.
- Log không chứa body first-run/support secret.

## 9. Ví dụ lỗi (4-template)

```json
{
  "success": false,
  "code": "DEPLOYMENT_SECOND_TENANT_FORBIDDEN",
  "message": "A second business tenant cannot be registered in SINGLE_COMPANY mode.",
  "params": {
    "mode": "SINGLE_COMPANY"
  },
  "errors": [],
  "timestamp": "2026-12-07T02:00:00Z"
}
```

```json
{
  "success": false,
  "code": "VALIDATION_FAILED",
  "message": "Validation failed.",
  "params": {},
  "errors": [
    {
      "field": "admin_password",
      "code": "VALIDATION_PASSWORD_TOO_WEAK",
      "params": {
        "min": 12
      }
    }
  ],
  "timestamp": "2026-12-07T02:00:00Z"
}
```

## 10. Kiểm chứng API

| Mã | Test | Kỳ vọng |
| :--- | :--- | :--- |
| A-01 | `setup/status` trước/sau first-run | `NOT_INSTALLED` → `TENANT_READY` → `READY`; email masked |
| A-02 | first-run 2 lần cùng payload | 200 `already_completed=true`; không trùng |
| A-03 | first-run payload khác sau completed | 409 `SETUP_CONFLICT`; không đổi dữ liệu |
| A-04 | first-run thiếu/sai bootstrap secret | 401 `SETUP_BOOTSTRAP_SECRET_INVALID` |
| A-05 | first-run mode SAAS | 403 `SETUP_MODE_NOT_SINGLE_COMPANY` |
| A-06 | register business/personal sau first-run | 403 code tương ứng; không tenant mới |
| A-07 | platform login/API khi support off | 403 `AUTH_PLATFORM_LOGIN_DISABLED`/`SUPPORT_SESSION_REQUIRED` |
| A-08 | support enable TTL → login → hết hạn | Login sau expiry bị chặn; audit |
| A-09 | inventory thiếu permission | 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` |
| A-10 | plugin inventory SaaS | 404 `PLUGIN_INPROCESS_NOT_BUNDLED` |
| A-11 | `/q/health/ready` plugin fail | `plugin-inprocess` DOWN; `live` UP |
| A-12 | diagnostics snapshot | Không secret/PII; code/đúng envelope |
| A-13 | error envelope mọi 4xx/5xx | Đúng `success:false`, `errors[]`, `timestamp` |
| A-14 | enum/code parity | `npm run error-code:check` Pass |

## 11. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** `ApiResponse`/`ApiErrorResponse` 4-template; `ErrorCode` enum + TS generator; `TenantRequestPolicy` allowlist; `AuthService`/`PlatformRoleRequiredFilter`; health `/q/health`; rate limiter hiện có; `PluginRuntimeGatewayService.verifyPluginToken`.
- **Chưa kiểm chứng:** first-run row lock/idempotency; setup token hash/expiry; support session filter; diagnostics snapshot; plugin inventory; health check plugin in-process; rate limit cho endpoint mới; `ResponseKey` compile-time JSON.
- **Phụ thuộc:** DES-DB (bảng), DES-ARCH-002 (plugin health/inventory), DES-UI (frontend gọi context/first-run).

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Thiết kế setup/deployment/support/plugin inventory/diagnostics API; 4-template; code/enum/ResponseKey; auth/tenant/errors/idempotency/audit; health N/A; test | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
