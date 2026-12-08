# ADR-S20-001 — Deployment Mode `SAAS` / `SINGLE_COMPANY`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S20-001 / Architecture Decision Record / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Proposed / 1.0 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập: **Pending** |
| Đầu vào | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.0 (Q2, Q3, Q11, Q14; AC-S20-04/05/12); [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) mục 6; [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) mục 4.4 |
| Đọc trước / đọc tiếp | [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) · [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) / [ADR-S20-002](./03_ADR-S20-002_plugin_inprocess_vs_container.md) · [ADR-S20-003](./04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) · [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) · [DES-API-S20-001](../06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md) · [DES-UI-S20-001](../06_designs/ui/01_DES-UI-S20-001_first_run_single_company.md) |

> [!NOTE]
> **Trạng thái Proposed, chưa Approved.** Quyết định này cần reviewer kỹ thuật + PM đối soát trước khi chuyển Design ready. Không dùng để mở code khi gate còn Pending.

## 1. Bối cảnh

Hiện trạng tại baseline `8281238e`:

- `AuthService.registerBusiness` tạo tenant BUSINESS cho bất kỳ email mới; `registerPersonal` và `verifyEmail` tự tạo tenant `PERSONAL`; `resolveTenantAndIssueToken` tự tạo tenant cá nhân nếu user chưa có tenant ([AuthService.java](../../../../src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java)).
- Không có cờ deployment mode; platform portal, tenant switcher và đăng ký công khai luôn tồn tại.
- `PlatformBootstrapService` chỉ tạo platform SUPER_ADMIN, không tạo tenant công ty.
- Tenant switcher đã tự ẩn khi user có đúng một tenant, nhưng platform portal và route `/platform/*` vẫn tồn tại; tenant user vào `/platform/*` bị guard chặn, nhưng chưa có khái niệm "single company" ở backend.
- Tenant lifecycle job có thể chuyển TRIAL → EXPIRED, PENDING_DELETION → DELETED; một công ty duy nhất không được bị xóa ngoài ý muốn.
- Q2/Q14 yêu cầu support mặc định tắt, bật bằng CLI có TTL + audit, không dùng mật khẩu master dùng chung.
- AC-S20-04/05 yêu cầu first-run tạo đúng 1 tenant BUSINESS + 1 TENANT_ADMIN, chặn tenant thứ hai, ẩn tenant switcher/platform portal, giữ `tenant_id`/RLS, audit support.

## 2. Quyết định

### 2.1. Cờ triển khai và trạng thái lưu bền

- Thêm cấu hình `openerp.deployment.mode` với hai giá trị `SAAS` (mặc định) và `SINGLE_COMPANY`; env `OPENERP_DEPLOYMENT_MODE`.
- Đây là **cấu hình triển khai**, không phải thuộc tính tenant, không đổi `TenantType`, không tạo schema riêng.
- Trạng thái enforce lưu trong bảng singleton `deployment_settings` (`id=1`), gồm `mode`, `first_run_completed_at`, `company_slug`, `admin_email`, `schema_version`, `bundle_version`, `bundle_digest`, `setup_token_hash`.
- Config là ý định của operator; DB là trạng thái đã enforce. Khi startup:
  - Nếu config `SINGLE_COMPANY` và DB trống/`SAAS` → cập nhật DB `SINGLE_COMPANY` nếu chưa có first-run; nếu đã có first-run và dữ liệu không thỏa (nhiều tenant) → fail `DEPLOYMENT_MODE_CONFIG_MISMATCH`.
  - Nếu config `SAAS` và DB `SINGLE_COMPANY` → fail `DEPLOYMENT_MODE_CONFIG_MISMATCH`, trừ lệnh `openerp-onprem mode set SAAS --confirm`.
- Không cho phép đổi mode bằng cách sửa env đơn thuần khi đã first-run; phải qua CLI `mode set` có backup + audit.

### 2.2. Hành vi `SINGLE_COMPANY`

| Khu vực | Hành vi |
| :--- | :--- |
| First-run | Tạo đúng 1 tenant `BUSINESS` `ACTIVE` + 1 user `TENANT_ADMIN` `ACTIVE`; không tạo `PERSONAL`; set `first_run_completed_at`; provision default plugin; idempotent |
| Đăng ký công khai | `POST /api/v1/auth/register/business` → 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; `register/personal` và `verify-email` tạo tenant cá nhân → 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED` |
| Resolve tenant | User không có tenant → 403 `DEPLOYMENT_NO_TENANT_MEMBERSHIP`, không tự tạo `PERSONAL` |
| Switch tenant | Chỉ một tenant; `POST /api/v1/auth/switch-tenant` khác tenant hiện tại → 403 `DEPLOYMENT_TENANT_SWITCH_DISABLED` |
| `me/tenants` | Trả đúng tenant hiện tại; UI không hiện switcher |
| Platform portal | Tenant user → 403 theo permission; platform token chỉ được vào khi **support session** đang active; platform login bị chặn khi support tắt |
| Support mode | Mặc định tắt; `openerp-onprem support enable --ttl 24h --reason "ticket-1234"` tạo `support_sessions` + audit; hết hạn/revoke tự động chặn; mọi hành động platform ghi audit kèm `support_session_id`; không dùng mật khẩu master |
| Tenant lifecycle | Job bỏ qua tenant BUSINESS duy nhất khi mode `SINGLE_COMPANY`; không auto-expire/delete; muốn xóa phải `uninstall --purge` có xác nhận + backup |
| RLS/tenant | Không đổi; mọi bảng tenant vẫn có `tenant_id`/RLS/GUC; schema/Flyway giống `SAAS` |
| Plugin | In-process (ADR-S20-002); `tenant_plugins` vẫn là nguồn quyền; không container plugin |

### 2.3. Luồng first-run

```mermaid
sequenceDiagram
    participant I as Installer
    participant B as Backend
    participant DB as PostgreSQL
    participant P as PluginProvisioning
    I->>B: POST /api/v1/setup/first-run (bootstrap secret)
    B->>DB: kiểm deployment_settings + đếm tenant
    alt đã first-run
        B-->>I: 200 SETUP_ALREADY_COMPLETED (tenant/admin ids)
    else chưa
        B->>DB: tạo Tenant BUSINESS + User + UserTenant TENANT_ADMIN + role defaults
        B->>DB: set first_run_completed_at
        B->>P: provisionDefaults(tenantId)
        P-->>B: plugin status
        B-->>I: 200 SETUP_FIRST_RUN_SUCCESS (plugins_pending?)
    end
    I->>B: GET /api/v1/setup/status (poll)
    B-->>I: READY khi default plugin ACTIVE
```

- First-run dùng chung nghiệp vụ `TenantOnboardingService` tách từ `AuthService.registerBusiness`; không copy code.
- Nếu provision plugin fail: tenant/admin vẫn tồn tại (idempotent), `setup_status.state=TENANT_READY` + `plugins_pending=true`, API trả `plugins_pending=true`; installer poll/retry; không in "success" khi plugin chưa ACTIVE.
- Admin password do installer sinh, truyền một lần; không lưu plaintext/không log; first-run không đổi mật khẩu khi chạy lại.

### 2.4. Support mode (Q2/Q14)

- Bảng `support_sessions` (global, không tenant) gồm `id`, `enabled_by`, `reason`, `expires_at`, `revoked_at`, `created_at`, `last_seen_at`, `audit_ref`.
- `openerp-onprem support enable --ttl 24h --reason "ticket-id"` gọi internal endpoint bằng bootstrap secret; backend tạo session, audit `PLATFORM_SUPPORT_SESSION_ENABLED`; trả `session_id`, `expires_at`.
- `support disable` revoke ngay; job expiry mỗi 5 phút set `revoked_at` nếu hết hạn.
- `AuthService.login`: nếu user là platform admin và mode `SINGLE_COMPANY`:
  - không có support session active → 403 `AUTH_PLATFORM_LOGIN_DISABLED`;
  - có session → cho login, token có claim `support_session_id`; `PlatformRoleRequiredFilter` kiểm tra session còn active mỗi request.
- Tenant user không bao giờ thấy support session; UI tenant không hiển thị banner.
- Platform portal (nếu support active) hiển thị badge thời hạn + lý do; mọi mutation vẫn qua permission/audit.
- Không dùng mật khẩu master dùng chung; platform admin xác thực bằng tài khoản + 2FA hiện có.

### 2.5. Chuyển mode

| Chuyển | Điều kiện | Hành vi |
| :--- | :--- | :--- |
| `SAAS → SINGLE_COMPANY` | Đúng 1 tenant `BUSINESS`, 0 tenant `PERSONAL`, không có tenant `TRIAL/PENDING_DELETION`; backup thành công | CLI `mode set SINGLE_COMPANY --confirm`; update DB; audit; restart; giữ nguyên dữ liệu |
| `SINGLE_COMPANY → SAAS` | Backup thành công; xác nhận rõ; không tự mở đăng ký nếu operator chưa xác nhận | CLI `mode set SAAS --confirm`; update DB; audit; restart; đăng ký vẫn cần operator bật |
| Config/DB mismatch | Không có `mode set` hợp lệ | Startup fail `DEPLOYMENT_MODE_CONFIG_MISMATCH`; doctor hướng dẫn |

- Không có "auto switch" theo số tenant; mọi chuyển mode là hành động có chủ đích, có backup + audit.
- `deployment_settings` là singleton; mọi update chỉ qua `DeploymentStateService`/first-run/mode CLI (không qua tenant request); `openerp_app` chỉ có quyền trên bảng global theo DES-DB-S20-001, không có quyền trên dữ liệu tenant ngoài RLS.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| A. Chỉ seed một tenant, giữ nguyên platform | Không thêm mode; first-run tạo tenant; UI vẫn có platform | Ít code | Người dùng thấy tenant switcher/platform; đăng ký công khai vẫn mở; không đạt AC-S20-05 | Loại |
| B. Fork schema/code cho single-company | Bản riêng, bỏ tenant_id/RLS | "Đơn giản" | Trái AGENTS.md; hỏng SaaS regression; không đạt AC-S20-12 | Loại |
| C. Mode config + DB state + guards | `SAAS`/`SINGLE_COMPANY`; giữ schema; guard API/UI/lifecycle | Đạt AC; một mã nguồn; rollback được | Cần sửa `AuthService`, lifecycle, platform login, UI bootstrap | **Chọn** |
| D. Ẩn UI only | Chỉ ẩn frontend | Ít code | Deep link/API vẫn lộ; không audit; không đạt AC | Loại |

## 4. Hệ quả

### 4.1. Tích cực

- Một công ty dùng đúng một tenant, không thấy khái niệm đa tenant; vẫn giữ RLS/tenant_id và schema chung.
- `SAAS` không bị fork; regression dùng cùng migration/business code.
- Support có thời hạn, audit, không mật khẩu master; đáp ứng Q2/Q14.
- First-run idempotent, có thể resume; installer không cần sửa file tay.

### 4.2. Tiêu cực / ràng buộc

- Thêm trạng thái DB (`deployment_settings`, `support_sessions`) và startup validation; lệch config/DB phải fail-fast, có thể gây downtime nếu operator sửa env sai.
- `AuthService` phải tách `TenantOnboardingService`; rủi ro regression nếu không giữ nguyên hành vi SaaS.
- Platform admin không login được khi support tắt; hỗ trợ khẩn cấp phụ thuộc CLI/bootstrap secret.
- UI phải load deployment context trước khi render shell để tránh nháy tenant switcher; cần bootstrap resolver.
- Tenant lifecycle phải có ngoại lệ cho tenant duy nhất; nếu bỏ sót, có thể auto-expire công ty.

### 4.3. Trung tính

- `TenantType` không đổi; `PERSONAL` vẫn tồn tại trong enum/schema cho SaaS, nhưng không được tạo ở `SINGLE_COMPANY`.
- `deployment_settings` là bảng global, không RLS; chỉ đọc qua API được kiểm soát, không chứa secret.

## 5. Điểm thực thi (enforcement points)

| Lớp | Điểm | Hành vi |
| :--- | :--- | :--- |
| Config | `DeploymentModeService` startup | Đọc `openerp.deployment.mode`, so DB, fail mismatch, set mode |
| API auth | `AuthService.registerBusiness` | 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN` |
| API auth | `AuthService.registerPersonal` / `verifyEmail` | 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED` |
| API auth | `AuthService.resolveTenantAndIssueToken` | Không tạo PERSONAL; 403 `DEPLOYMENT_NO_TENANT_MEMBERSHIP` |
| API auth | `AuthService.switchTenant` | 403 `DEPLOYMENT_TENANT_SWITCH_DISABLED` |
| API platform | `PlatformLoginService` / `PlatformRoleRequiredFilter` | 403 `AUTH_PLATFORM_LOGIN_DISABLED` / `SUPPORT_SESSION_REQUIRED` |
| API setup | `SetupResource` | first-run/status/context; bootstrap secret/setup token; idempotent |
| Lifecycle | `TenantLifecycleJob` | Bỏ qua tenant BUSINESS duy nhất |
| UI | `DeploymentService` + guards | Ẩn switcher/platform; chặn `/register/*`, `/select-tenant`; 403 page |
| CLI | `openerp-onprem mode/support` | Backup, audit, TTL; không sửa DB tay |

## 6. Contract liên quan

- DB: [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) — `deployment_settings`, `support_sessions`, first-run transaction, migration guard.
- API: [DES-API-S20-001](../06_designs/api/01_DES-API-S20-001_first_run_health_diagnostics.md) — `/api/v1/setup/status`, `/api/v1/setup/first-run`, `/api/v1/deployment/context`, support internal endpoints; mã lỗi UPPER_SNAKE_CASE.
- UI: [DES-UI-S20-001](../06_designs/ui/01_DES-UI-S20-001_first_run_single_company.md) — route `/setup`, ẩn switcher/platform, 403, ID ổn định, Desktop/Mobile.
- ADR-002: plugin in-process không thay đổi `tenant_plugins`/Entity Registry; ADR-003: mode switch bắt buộc backup.

## 7. Kiểm chứng

| Mã | Cách kiểm | Kỳ vọng |
| :--- | :--- | :--- |
| V-01 | Cài `SINGLE_COMPANY` trên VM sạch, gọi first-run 2 lần | Lần 1 tạo 1 tenant/1 admin; lần 2 không tạo trùng, không đổi mật khẩu |
| V-02 | Gọi `POST /api/v1/auth/register/business` sau first-run | 403 `DEPLOYMENT_SECOND_TENANT_FORBIDDEN`; audit |
| V-03 | Gọi `register/personal`, `verify-email` | 403 `DEPLOYMENT_PERSONAL_TENANT_DISABLED`; không tạo tenant |
| V-04 | User thường mở `/platform/tenants`, gọi API platform | 403; UI không thấy menu; không lộ dữ liệu |
| V-05 | `support enable --ttl 1m`, login platform, chờ hết hạn | Login bị chặn sau expiry; audit đủ; không session vĩnh viễn |
| V-06 | So sánh `flyway_schema_history` và schema `SINGLE_COMPANY` vs `SAAS` | Giống nhau; không fork |
| V-07 | RLS cross-tenant test trên PostgreSQL thật | 0 dòng/deny; plugin in-process cũng vậy |
| V-08 | `mode set SINGLE_COMPANY` khi có 2 tenant BUSINESS | Từ chối `DEPLOYMENT_MODE_SWITCH_REJECTED`; không đổi mode |
| V-09 | Sửa env mode khác DB, restart | Fail `DEPLOYMENT_MODE_CONFIG_MISMATCH`; doctor hướng dẫn |
| V-10 | Tenant lifecycle job với tenant duy nhất | Không expire/delete; log skip |

## 8. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** hành vi hiện trạng `AuthService`, `PlatformBootstrapService`, route/guard frontend, tenant lifecycle job, tenant switcher ẩn khi 1 tenant.
- **Chưa kiểm chứng:** first-run transaction + plugin provisioning idempotent; support session enforcement xuyên request; UI bootstrap không nháy; mode switch với dữ liệu thật; tenant lifecycle skip; `deployment_settings` startup validation.
- **Phụ thuộc:** ADR-002 (plugin in-process) phải chứng minh trước khi AC-S20-05 phần plugin in-process Pass; ADR-003 (backup) cho mode switch.

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Đề xuất deployment mode, first-run, chặn đăng ký, support mode CLI TTL + audit, chuyển mode có điều kiện; giữ schema/RLS | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
