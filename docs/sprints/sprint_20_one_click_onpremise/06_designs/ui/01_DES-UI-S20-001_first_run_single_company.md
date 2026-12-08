# Thiết Kế UI — First-Run và Chế Độ Single-Company

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S20-001 / Design (UI) / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.0 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập: **Pending** |
| Đầu vào | [ADR-S20-001](../../05_solutions/02_ADR-S20-001_deployment_mode_single_company.md); [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md); [CONF-S20-001](../../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) AC-S20-04/05/06/12; [.agents/rules/ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) |
| Đọc trước / đọc tiếp | [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md) · [DES-ARCH-S20-001](../architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) / [DES-ARCH-S20-002](../architecture/02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) · [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) |

> [!IMPORTANT]
> **Chưa phải Design ready.** UI dưới đây tuân thủ [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md): 100% i18n, Zero-Emoji, high-density/sharp, anti-modal, route-driven state, stable `#id`, table invariant (N/A có lý do), Desktop ≥1280px và Mobile 390×844.

## 1. Mục đích và phạm vi

Thiết kế UI cho:

1. First-run: installer CLI bắt buộc; wizard web 3 bước là **tùy chọn** (Q11), có `#id` ổn định.
2. Chế độ `SINGLE_COMPANY`: ẩn tenant switcher/quản trị đa tenant với người dùng thường; route/API platform trả 403; support mode không hiển thị cho tenant.
3. Login/dashboard empty state/forbidden page; không lỗi, không `console.error`.
4. Desktop và Mobile.

**Ngoài phạm vi UI:** màn hình backup/upgrade/doctor (CLI; operator runbook), platform health table (existing, chỉ thêm object `deployment`), plugin inventory table (API-only; không tạo data table mới), mobile app trong bundle (Q4 profile tùy chọn).

## 2. Nguyên tắc UI áp dụng

| Mã | Quy định | Cách áp dụng |
| :--- | :--- | :--- |
| U1 | 100% i18n | Mọi label/placeholder/tooltip/aria/notice/error/enum dùng `TranslatePipe`/`TranslateDirective`; không text thô |
| U2 | Zero-Emoji | Không emoji trong label/badge; icon SVG `app-icon` (`info`, `check`, `alert-triangle`, `x`, `arrow-left`, `refresh-cw`, `copy`) |
| U3 | High-density/sharp | `text-sm`/`text-xs`, `p-2`, `gap-1.5`, `rounded-none`/`rounded-sm`, viền `border-neutral-200 dark:border-neutral-800` |
| U4 | Anti-modal | Setup dùng route + query step; forbidden là route; không modal; không drawer cho first-run |
| U5 | Route-driven | `?step=1` / `?step=2` / `?step=3`, `?notice=setup_complete` hoặc `?notice=registration_disabled`, `?reason=platform_disabled`; F5/Back/Forward khôi phục |
| U6 | Stable ID | Mọi root/interactive/data dùng `#id` theo `<core|module>-<screen>-<element>[-<key>]`; component shared dùng `inputId`/`buttonId`/`panelId`/`hostId` |
| U7 | No long banner | Không subtitle/banner mô tả dài; hint dùng icon `info` + tooltip i18n |
| U8 | Responsive | Desktop ≥1280px; Mobile 390×844, overflow 0, touch ≥44px, safe-area |
| U9 | Enums | `ColorVariant`, `SizeVariant`, `ShapeVariant` từ `@shared/enums`; không variant riêng |
| U10 | No `console.error` | HTTP lỗi → error signal + inline/toast; log debug tối thiểu; QA đếm 0 |

## 3. Kiến trúc frontend

### 3.1. Service/guard mới

| Thành phần | Vị trí đề xuất | Trách nhiệm |
| :--- | :--- | :--- |
| `DeploymentService` | `src/frontend/shared/services/deployment.service.ts` | Gọi `/api/v1/deployment/context`; signal `mode`, flags, `companyName`; retry 1; fallback an toàn |
| `DeploymentMode` enum | `src/frontend/shared/enums/deployment-mode.enum.ts` | `SAAS`, `SINGLE_COMPANY` |
| `SetupState` enum | `src/frontend/shared/enums/setup-state.enum.ts` | `NOT_INSTALLED`, `TENANT_READY`, `READY`, `FAILED` (dùng `plugins_pending` boolean) |
| `PluginInProcessHealth` enum | `src/frontend/shared/enums/plugin-inprocess-health.enum.ts` | `UP`, `DEGRADED`, `DOWN`, `DISABLED`, `CIRCUIT_OPEN` |
| `SupportSessionState` enum | `src/frontend/shared/enums/support-session-state.enum.ts` | `ACTIVE`, `EXPIRED`, `REVOKED`, `NONE` |
| `registrationEnabledGuard` | `src/frontend/web/src/app/core/guards/registration-enabled.guard.ts` | Chặn `/register/*` khi `registration_enabled=false`; redirect `/login?notice=registration_disabled` |
| `singleCompanyGuard` | `src/frontend/web/src/app/core/guards/single-company.guard.ts` | Chặn `/select-tenant`/switch khi single company; redirect dashboard/forbidden |
| `supportModeGuard` | `src/frontend/web/src/app/core/guards/support-mode.guard.ts` | Chặn `/platform/*` khi support off; redirect `/forbidden?reason=platform_disabled` |
| `setupGuard` | `src/frontend/web/src/app/core/guards/setup.guard.ts` | Nếu first-run xong → `/login`; nếu SAAS → `/login`; nếu wizard disabled → hiển thị CLI instructions |
| `APP_INITIALIZER`/resolver | `app.config.ts` | Load deployment context trước shell; tránh nháy switcher/platform |

### 3.2. Bootstrap context

- `APP_INITIALIZER` gọi `DeploymentService.load()` một lần; timeout 5s; lỗi → `mode=SAAS`, `contextLoaded=false`, retry 1; không `console.error`.
- `TopbarComponent` nhận `tenantName` = company name; `pluginContext.tenants` vẫn có 1 tenant nhưng `showTenantSwitcher=false`.
- `UserMenuComponent`/`MobileNavDrawerComponent` nhận `showTenantSwitcher` (input mới) hoặc `tenants=[]` khi single company; không hiển thị danh sách tenant.
- `platformPath` chỉ set khi `support_mode_enabled && isPlatformAdmin()`; tenant user luôn null.

### 3.3. Route map

| Route | Guard | Nội dung | Query/state |
| :--- | :--- | :--- | :--- |
| `/setup` | `setupGuard` | Setup shell; redirect `/setup?step=1` | `?step=1`, `?step=2`, `?step=3` |
| `/login` | — | Login; company name; notice | `?notice=setup_required|registration_disabled|setup_complete|support_expired` |
| `/register/business` | `registrationEnabledGuard` | Existing; bị chặn single company | — |
| `/register/personal` | `registrationEnabledGuard` | Existing; bị chặn single company | — |
| `/select-tenant` | `singleCompanyGuard` | Existing; bị chặn single company | — |
| `/forbidden` | `authGuard` | 403 page theo reason | `?reason=platform_disabled|tenant_switch_disabled|second_tenant|support_expired|permission_denied` |
| `/dashboard` | `authGuard` | Dashboard + empty state | `?notice=setup_complete` |
| `/platform/*` | `authGuard`, `platformRoleGuard`, `supportModeGuard` | Existing platform; chỉ support active | giữ nguyên |
| `/apps/:pluginKey` | `authGuard` | Plugin host; single company vẫn dùng | giữ nguyên |

- `/setup` không dùng modal; step là query param, cập nhật bằng `router.navigate([], { queryParams: { step }, queryParamsHandling: 'merge' })`.
- Deep link `/setup?step=3` khi chưa có dữ liệu step 1 → redirect `?step=1` và giữ input đã nhập (nếu có) trong service/sessionStorage? Không lưu password; chỉ lưu company/admin không nhạy cảm trong signal + `sessionStorage` (không password). Nếu reload, step 2/3 có thể mất; chấp nhận redirect step 1; ghi rõ.
- `/forbidden` reason map sang i18n; không hiển thị raw code.

## 4. Màn hình Setup (wizard tùy chọn)

### 4.1. Điều kiện hiển thị

- Wizard chỉ bật khi:
  - mode `SINGLE_COMPANY`;
  - `first_run_completed=false`;
  - `wizard_enabled=true` (installer `--defer-first-run` + setup token);
  - không có bootstrap secret trong browser.
- Nếu wizard disabled: `/setup` hiển thị `SetupCliInstructionsComponent` (command copy) + trạng thái; không form.
- Nếu `first_run_completed=true`: `/setup` redirect `/login?notice=setup_complete`.
- Nếu mode `SAAS`: `/setup` redirect `/login` (N/A).

### 4.2. Step 1 — Company

**Route:** `/setup?step=1`

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root | `core-setup-screen` | `main`/section |
| Wizard root | `core-setup-wizard` | container |
| Step indicator | `core-setup-step-indicator` | 3 bước; active/complete |
| Step 1 panel | `core-setup-step-company` | visible khi step=1 |
| Company name input | `core-setup-input-company-name` | `sharp-input` `[inputId]`; required 2–200 |
| Company slug input | `core-setup-input-company-slug` | auto-slug từ name; editable; regex |
| Slug hint icon | `core-setup-icon-slug-info` | tooltip i18n |
| Next button | `core-setup-btn-next-company` | disabled nếu invalid |
| CLI fallback link | `core-setup-btn-cli-instructions` | mở route/expand, không modal |

**Hành vi:**

- Auto-slug: lowercase, bỏ dấu, thay khoảng trắng bằng `-`, bỏ ký tự không hợp lệ; chỉ auto khi user chưa sửa slug.
- Validate on blur + submit; error inline dưới field (`core-setup-error-company-name`, `core-setup-error-company-slug`).
- Next → `?step=2`; lưu company name/slug vào service signal (không password).
- Nếu API `setup/status` báo `NOT_INSTALLED` nhưng không có setup token → disable submit, hiển thị CLI.

### 4.3. Step 2 — Admin

**Route:** `/setup?step=2`

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Step 2 panel | `core-setup-step-admin` | |
| Admin email | `core-setup-input-admin-email` | email; required |
| Admin full name | `core-setup-input-admin-full-name` | 2–200 |
| Password | `core-setup-input-admin-password` | `type=password`; autocomplete new-password; min 12 |
| Confirm password | `core-setup-input-admin-password-confirm` | khớp |
| Show/hide password | `core-setup-btn-toggle-password` | icon eye; `aria-pressed` |
| Password strength | `core-setup-password-strength` | 4 mức; i18n; không emoji |
| Back | `core-setup-btn-back-admin` | `?step=1` |
| Next | `core-setup-btn-next-admin` | `?step=3` |
| Error email | `core-setup-error-admin-email` | |
| Error password | `core-setup-error-admin-password` | |

**Hành vi:**

- Không log/không gửi password lên URL; chỉ giữ trong signal (memory), xóa sau submit/route leave.
- Strength: `WEAK|FAIR|GOOD|STRONG` enum; label i18n `setup.password.strength.weak`, `setup.password.strength.fair`, `setup.password.strength.good`, `setup.password.strength.strong`.
- Submit step 3 mới gọi API; step 2 chỉ validate local.
- Mobile: input `text-base`? UI standards `text-sm`; touch 44px; password toggle 44px.

### 4.4. Step 3 — Review & submit

**Route:** `/setup?step=3`

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Step 3 panel | `core-setup-step-review` | |
| Summary company | `core-setup-review-company` | name/slug |
| Summary admin | `core-setup-review-admin` | email/full name; không password |
| Setup token input | `core-setup-input-setup-token` | chỉ khi không có bootstrap secret; type=password; một lần |
| Submit | `core-setup-btn-submit` | disabled khi loading/invalid |
| Back | `core-setup-btn-back-review` | `?step=2` |
| Loading | `core-setup-loading` | skeleton/spinner; button loading |
| Error | `core-setup-error` | inline; code → i18n |
| Success | `core-setup-success` | thông báo + link login |
| Already completed | `core-setup-already-complete` | nếu API `already_completed=true` |
| Plugin pending | `core-setup-plugins-pending` | list trạng thái plugin |

**Hành vi submit:**

- `POST /api/v1/setup/first-run` với body; không gửi bootstrap secret từ browser (không có); dùng `setup_token` nếu được cấp.
- Loading: disable form/button; không double submit; `aria-busy`.
- 200 `already_completed=true` → hiển thị `core-setup-already-complete` + login.
- 200 `plugins_pending=true` → hiển thị list trạng thái + nút retry `core-setup-btn-retry-plugins`; poll `setup/status` 3s (cleanup on destroy).
- 4xx/5xx → map `code` sang i18n; field errors hiển thị cạnh field; không `console.error`.
- Success → `router.navigate(['/login'], { queryParams: { notice: 'setup_complete' } })`; không auto-login (password không lưu).

### 4.5. CLI instructions state

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root | `core-setup-cli-instructions` | khi wizard disabled |
| Command block | `core-setup-cli-command` | `./openerp-onprem install --domain erp.example.com --admin-email admin@example.com --company-name Acme`; không secret |
| Copy button | `core-setup-btn-copy-cli` | copy; toast i18n |
| Status | `core-setup-status-mode` | mode/state |
| Retry status | `core-setup-btn-refresh-status` | reload status |

- Không hiển thị password/token; command chỉ placeholder.
- Tooltip `info` giải thích cần chạy trên máy chủ; không banner dài.

## 5. Màn hình Login

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root | `core-login-screen` | |
| Company name | `core-login-company-name` | từ deployment context |
| Email | `core-login-input-email` | `sharp-input` |
| Password | `core-login-input-password` | `sharp-input`; toggle `core-login-btn-toggle-password` |
| Submit | `core-login-btn-submit` | loading |
| Forgot password | `core-login-link-forgot` | existing |
| Register business | `core-login-link-register-business` | ẩn khi `registration_enabled=false` |
| Register personal | `core-login-link-register-personal` | ẩn khi `registration_enabled=false` |
| Notice | `core-login-notice` | `setup_complete`, `registration_disabled`, `support_expired` |
| Error | `core-login-error` | code → i18n |
| Setup link | `core-login-link-setup` | chỉ khi `NOT_INSTALLED` + wizard enabled |

**Hành vi:**

- `registration_enabled=false` → không render link đăng ký; deep link `/register/*` bị guard redirect.
- `single_company` + first-run chưa xong → login page hiển thị notice setup + link `/setup` (nếu wizard) hoặc CLI.
- Sai mật khẩu: envelope chuẩn; `AUTH_INVALID_CREDENTIALS` i18n; không lộ email tồn tại.
- Platform admin login khi support off → `AUTH_PLATFORM_LOGIN_DISABLED`; hiển thị notice `support_disabled` (không tiết lộ chi tiết).
- Mobile: form full width, p-2, touch 44px, safe-area bottom.

## 6. Màn hình Forbidden

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root | `core-forbidden-screen` | |
| Icon | `core-forbidden-icon` | `shield`/`lock` SVG |
| Title | `core-forbidden-title` | i18n theo reason |
| Message | `core-forbidden-message` | i18n + tooltip nếu cần |
| Back | `core-forbidden-btn-back` | `history.back()` hoặc `/dashboard` |
| Logout | `core-forbidden-btn-logout` | existing logout |
| Reason code | `core-forbidden-reason` | `data-reason` attribute, không hiển thị raw |

**Reason map:**

| `?reason=` | i18n title/message |
| :--- | :--- |
| `platform_disabled` | `DEPLOYMENT_PLATFORM_DISABLED_TITLE/MESSAGE` |
| `tenant_switch_disabled` | `DEPLOYMENT_TENANT_SWITCH_DISABLED_TITLE/MESSAGE` |
| `second_tenant` | `DEPLOYMENT_SECOND_TENANT_FORBIDDEN_TITLE/MESSAGE` |
| `support_expired` | `SUPPORT_SESSION_EXPIRED_TITLE/MESSAGE` |
| `permission_denied` | `IAM_PERMISSION_DENIED_TITLE/MESSAGE` |

- Không hiển thị stacktrace/tenant data.
- Route `/forbidden` không modal; deep link F5 giữ reason.

## 7. Shell single-company

### 7.1. Topbar/user menu/mobile nav

| Thành phần | ID | Hành vi |
| :--- | :--- | :--- |
| Topbar root | `core-topbar-root` | `hostId` |
| Company name | `core-topbar-company-name` | `tenantName` |
| Tenant switcher | `core-tenant-switcher` | **không render** khi `single_company` hoặc `tenants.length<=1` |
| User menu button | `core-user-menu-btn` | existing; nhận `showTenantSwitcher=false` |
| User menu tenant list | `core-user-menu-tenant-list` | không render khi single company |
| Platform link | `core-user-menu-platform-link` | chỉ khi support active + platform admin |
| Mobile nav root | `core-mobile-nav` | existing |
| Mobile tenant list | `core-mobile-nav-tenant-list` | không render khi single company |
| Mobile company name | `core-mobile-nav-company-name` | company name |

- Không copy markup; sửa `TopbarComponent`/`UserMenuComponent`/`MobileNavDrawerComponent` nhận input `showTenantSwitcher`/`tenants`.
- `topbar` không hiển thị subtitle dài; role badge giữ nguyên.
- `platformPath=null` khi support off; tenant user không thấy.

### 7.2. Platform portal

- Chỉ platform token + support active mới vào; tenant user → `/forbidden?reason=platform_disabled`.
- Platform layout hiển thị badge support:
  - `core-support-banner` (chỉ platform portal, không tenant shell);
  - `core-support-banner-expires` (thời hạn);
  - `core-support-banner-reason` (lý do);
  - `core-support-banner-btn-end` (nếu có quyền).
- Banner high-density, không emoji; `ColorVariant.WARNING`; tooltip.
- Khi session hết hạn, API trả 403 `SUPPORT_SESSION_EXPIRED`; interceptor redirect `/forbidden?reason=support_expired`.
- Không hiển thị banner support trong tenant UI (Q2).

## 8. Dashboard empty state

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root | `core-dashboard-screen` | |
| Empty container | `core-dashboard-empty` | khi không có dữ liệu |
| Empty icon | `core-dashboard-empty-icon` | SVG |
| Empty title | `core-dashboard-empty-title` | `DASHBOARD_EMPTY_TITLE` |
| Empty message | `core-dashboard-empty-message` | ngắn; tooltip nếu cần |
| Empty action | `core-dashboard-empty-action` | mở plugin mặc định/catalog; `buttonId` |
| Skeleton | `core-dashboard-skeleton` | loading |
| Error | `core-dashboard-error` | code → i18n; retry `core-dashboard-btn-retry` |

- Empty state rõ ràng, không lỗi, không `console.error`.
- Mobile: empty state full width, touch 44px.

## 9. i18n

### 9.1. Key bắt buộc

| Nhóm | Key |
| :--- | :--- |
| Setup | `SETUP_TITLE`, `SETUP_STEP_COMPANY`, `SETUP_STEP_ADMIN`, `SETUP_STEP_REVIEW`, `SETUP_FIELD_COMPANY_NAME`, `SETUP_FIELD_COMPANY_SLUG`, `SETUP_FIELD_ADMIN_EMAIL`, `SETUP_FIELD_ADMIN_FULL_NAME`, `SETUP_FIELD_PASSWORD`, `SETUP_FIELD_PASSWORD_CONFIRM`, `SETUP_FIELD_SETUP_TOKEN`, `SETUP_BTN_NEXT`, `SETUP_BTN_BACK`, `SETUP_BTN_SUBMIT`, `SETUP_BTN_COPY_CLI`, `SETUP_BTN_RETRY_PLUGINS`, `SETUP_STATUS_NOT_INSTALLED`, `SETUP_STATUS_TENANT_READY`, `SETUP_STATUS_READY`, `SETUP_STATUS_FAILED`, `SETUP_ALREADY_COMPLETE`, `SETUP_CLI_REQUIRED`, `SETUP_CLI_COMMAND_HINT`, `SETUP_PASSWORD_STRENGTH_WEAK/FAIR/GOOD/STRONG`, `SETUP_ERROR_BOOTSTRAP_SECRET_INVALID`, `SETUP_ERROR_SETUP_TOKEN_INVALID`, `SETUP_ERROR_MODE_NOT_SINGLE_COMPANY`, `SETUP_ERROR_CONFLICT`, `SETUP_ERROR_PLUGIN_PROVISIONING_FAILED`, `SETUP_ERROR_VALIDATION` |
| Deployment | `DEPLOYMENT_MODE_SAAS`, `DEPLOYMENT_MODE_SINGLE_COMPANY`, `DEPLOYMENT_REGISTRATION_DISABLED`, `DEPLOYMENT_PLATFORM_DISABLED_TITLE`, `DEPLOYMENT_PLATFORM_DISABLED_MESSAGE`, `DEPLOYMENT_TENANT_SWITCH_DISABLED_TITLE`, `DEPLOYMENT_TENANT_SWITCH_DISABLED_MESSAGE`, `DEPLOYMENT_SECOND_TENANT_FORBIDDEN_TITLE`, `DEPLOYMENT_SECOND_TENANT_FORBIDDEN_MESSAGE` |
| Support | `SUPPORT_BANNER_TITLE`, `SUPPORT_BANNER_EXPIRES`, `SUPPORT_BANNER_REASON`, `SUPPORT_SESSION_EXPIRED_TITLE`, `SUPPORT_SESSION_EXPIRED_MESSAGE`, `SUPPORT_LOGIN_DISABLED` |
| Plugin | `PLUGIN_INPROCESS_STATUS_UP/DEGRADED/DOWN/DISABLED/CIRCUIT_OPEN`, `PLUGIN_INPROCESS_SECTION_TITLE` |
| Login/dashboard | `AUTH_LOGIN_TITLE`, `AUTH_LOGIN_EMAIL`, `AUTH_LOGIN_PASSWORD`, `AUTH_LOGIN_BUTTON`, `AUTH_LOGIN_FORGOT`, `AUTH_LOGIN_REGISTER_BUSINESS`, `AUTH_LOGIN_REGISTER_PERSONAL`, `DASHBOARD_EMPTY_TITLE`, `DASHBOARD_EMPTY_MESSAGE`, `DASHBOARD_EMPTY_ACTION` |
| Common | `COMMON_BACK`, `COMMON_RETRY`, `COMMON_COPY`, `COMMON_COPIED`, `COMMON_LOADING`, `COMMON_LOGOUT`, `COMMON_CLOSE` |
| Enum | `enum.deployment_mode.saas`, `enum.deployment_mode.single_company`, `enum.setup_state.*`, `enum.plugin_inprocess_health.*`, `enum.support_session_state.*` |

### 9.2. Quy định

- `vi.json` và `en.json` đủ key; `npm run i18n:check` Pass.
- Không nối chuỗi trong template; dùng param `{name}`, `{count}`, `{expires_at}`.
- `aria-label`/`title`/tooltip/placeholder đều i18n.
- Enum label không raw; badge dùng key.
- Error code → key map; fallback `COMMON_ERROR_UNKNOWN` (i18n), không hiển thị code raw.

## 10. Design tokens và shared components

| Nhu cầu | Dùng |
| :--- | :--- |
| Input | `app-sharp-input` `[inputId]`; không input `id` |
| Button | `app-sharp-button` `[buttonId]` |
| Icon | `app-icon` (SVG, decorative/aria) |
| Badge | `app-badge` với `ColorVariant.SUCCESS`, `.WARNING`, `.DANGER`, `.DEFAULT`; mapping `READY/UP` → `SUCCESS`, `TENANT_READY/DEGRADED` → `WARNING`, `FAILED/DOWN/CIRCUIT_OPEN` → `DANGER`, `NOT_INSTALLED/DISABLED` → `DEFAULT` |
| Skeleton | `app-skeleton` |
| Toast | shared toast service/component hiện có (nếu có); không modal |
| Drawer | N/A cho first-run; nếu cần chi tiết plugin, dùng stacked drawer `panelId` (không dùng trong v1) |
| Table | N/A: không tạo data table mới; plugin inventory là API-only; platform health existing giữ nguyên. Nếu sau này thêm bảng, phải filter/sort/column/context menu theo Mục 7 UI standards. |
| Enum | `ColorVariant`, `SizeVariant`, `ShapeVariant` |

- Không tạo component ad-hoc ngoài `@shared` cho input/button/badge/table; page component đặt trong `features/setup` chỉ compose shared.
- Không dùng `rounded-xl`/`rounded-full`; mặc định `rounded-none`/`rounded-sm`.
- Không emoji; icon SVG.

## 11. Inventory `#id` ổn định

### 11.1. Setup

| Nhóm | ID |
| :--- | :--- |
| Root | `core-setup-screen` |
| Container | `core-setup-wizard`, `core-setup-step-indicator` |
| Step indicator items | `core-setup-step-company-indicator`, `core-setup-step-admin-indicator`, `core-setup-step-review-indicator` |
| Step panels | `core-setup-step-company`, `core-setup-step-admin`, `core-setup-step-review` |
| Company | `core-setup-input-company-name`, `core-setup-input-company-slug`, `core-setup-icon-slug-info`, `core-setup-btn-next-company`, `core-setup-error-company-name`, `core-setup-error-company-slug` |
| Admin | `core-setup-input-admin-email`, `core-setup-input-admin-full-name`, `core-setup-input-admin-password`, `core-setup-input-admin-password-confirm`, `core-setup-btn-toggle-password`, `core-setup-password-strength`, `core-setup-btn-back-admin`, `core-setup-btn-next-admin`, `core-setup-error-admin-email`, `core-setup-error-admin-password` |
| Review | `core-setup-step-review`, `core-setup-review-company`, `core-setup-review-admin`, `core-setup-input-setup-token`, `core-setup-btn-submit`, `core-setup-btn-back-review`, `core-setup-loading`, `core-setup-error`, `core-setup-success`, `core-setup-already-complete`, `core-setup-plugins-pending`, `core-setup-btn-retry-plugins` |
| CLI | `core-setup-cli-instructions`, `core-setup-cli-command`, `core-setup-btn-copy-cli`, `core-setup-status-mode`, `core-setup-btn-refresh-status` |
| Plugin status | `core-setup-plugin-<pluginKey>-status` (dynamic key ASCII) |

### 11.2. Login/dashboard/forbidden

| Nhóm | ID |
| :--- | :--- |
| Login | `core-login-screen`, `core-login-company-name`, `core-login-input-email`, `core-login-input-password`, `core-login-btn-toggle-password`, `core-login-btn-submit`, `core-login-link-forgot`, `core-login-link-register-business`, `core-login-link-register-personal`, `core-login-link-setup`, `core-login-notice`, `core-login-error` |
| Dashboard | `core-dashboard-screen`, `core-dashboard-empty`, `core-dashboard-empty-icon`, `core-dashboard-empty-title`, `core-dashboard-empty-message`, `core-dashboard-empty-action`, `core-dashboard-skeleton`, `core-dashboard-error`, `core-dashboard-btn-retry` |
| Forbidden | `core-forbidden-screen`, `core-forbidden-icon`, `core-forbidden-title`, `core-forbidden-message`, `core-forbidden-btn-back`, `core-forbidden-btn-logout`, `core-forbidden-reason` |
| Shell | `core-topbar-root`, `core-topbar-company-name`, `core-user-menu-btn`, `core-user-menu-tenant-list`, `core-user-menu-platform-link`, `core-mobile-nav`, `core-mobile-nav-company-name`, `core-mobile-nav-tenant-list` |
| Support (platform only) | `core-support-banner`, `core-support-banner-expires`, `core-support-banner-reason`, `core-support-banner-btn-end` |

**Quy tắc ID:**

- `kebab-case`, ASCII, không dấu, không emoji; prefix `core-` cho Core, `<pluginKey>-` cho plugin.
- Không ID theo index (`row-0`); plugin key dùng key nghiệp vụ.
- Shared component dùng `inputId`/`buttonId`/`panelId`/`hostId`; không input tên `id`.
- ID giữ nguyên khi đổi ngôn ngữ/theme/filter/step; F5/Back không đổi.
- `#id` chỉ dùng selector/a11y; không CSS/Tailwind target `#id`.

## 12. Desktop và Mobile

### 12.1. Desktop ≥1280px

- Setup: container max-width 640px, `p-4`, `space-y-3`; review 2 cột label/value; step indicator ngang.
- Login: card max-width 420px; company name; no long subtitle.
- Dashboard: empty state centered; topbar 48px; no tenant switcher.
- Forbidden: centered, icon + title + message + actions.
- Không tràn ngang; bảng N/A.

### 12.2. Mobile 390×844 (Ionic emulation)

- Setup: full width, `p-2`, input/button min-height 44px; step indicator compact; review stack; safe-area `pb-[env(safe-area-inset-bottom)]`.
- Password toggle 44×44; input `text-sm` (13px) hoặc `text-base` nếu iOS zoom? UI standards `text-sm`; dùng `font-size: 16px` cho input mobile nếu tránh zoom, ghi rõ; không làm mất high-density desktop.
- Login: full width; button 44px; error inline.
- Dashboard: empty state full width; action 44px.
- Forbidden: full width; actions stack.
- `overflow-x: 0`; không tràn; touch target ≥44px (AC dùng ≥40px; thiết kế 44px).
- Mobile nav: ẩn tenant list; company name; logout 44px.
- Support banner không hiển thị tenant; platform portal mobile nếu support active: banner compact, không tràn.

### 12.3. Loading/empty/error

| Trạng thái | Setup | Login | Dashboard |
| :--- | :--- | :--- | :--- |
| Loading | `core-setup-loading` skeleton | button loading + disable | `core-dashboard-skeleton` |
| Empty | CLI instructions nếu chưa cài | — | `core-dashboard-empty` |
| Error | `core-setup-error` + retry | `core-login-error` | `core-dashboard-error` + retry |
| Success | `core-setup-success` | redirect | data/empty |

- Không toast cho lỗi field; inline. Toast cho copy/retry.
- Không `console.error`; interceptor log debug (nếu cần) và set error signal.

## 13. Truy vết AC → UI

| AC | UI | Desktop | Mobile | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| AC-S20-01 | `/setup` CLI instructions/status; login notice | Có (trạng thái cài) | Có | Chủ yếu CLI; UI chỉ hiển thị trạng thái |
| AC-S20-02 | Không UI (hạ tầng) | N/A | N/A | `docker ps`/health |
| AC-S20-03 | Không UI (hạ tầng) | N/A | N/A | Đo CLI |
| AC-S20-04 | Setup wizard/login/dashboard empty | Có | Có | Đăng nhập + empty state |
| AC-S20-05 | Ẩn switcher/platform; `/forbidden` | Có | Có | Deep link 403; support không hiển thị tenant |
| AC-S20-06 | Plugin smoke qua host; inventory API | Có | N/A (trừ Q4) | Desktop plugin UI; Mobile chỉ khi bật |
| AC-S20-07 | Không hiển thị secret; password file | Có (không lộ) | Có | Không in secret ở UI |
| AC-S20-08 | Login qua HTTPS; redirect/cert | Có (browser) | N/A | Mobile N/A cert; kiểm tra Desktop |
| AC-S20-09 | Không UI (CLI) | N/A | N/A | Backup/restore CLI |
| AC-S20-10 | Không UI (CLI) | N/A | N/A | Upgrade/rollback CLI |
| AC-S20-11 | Không UI (CLI) | N/A | N/A | Offline bundle |
| AC-S20-12 | Login/dashboard/plugin default; docs | Có | Có | Diagnostics CLI; UI kiểm tra login/plugin |

## 14. Kiểm chứng UI

| Mã | Test | Kỳ vọng |
| :--- | :--- | :--- |
| UI-01 | Desktop 1280×800 setup 3 bước | Route/query step; validation; submit; không modal; 0 console.error |
| UI-02 | Mobile 390×844 setup | Không tràn ngang; touch ≥44px; safe-area; 0 console.error |
| UI-03 | First-run xong → `/setup` | Redirect `/login?notice=setup_complete` |
| UI-04 | Login single-company | Không link đăng ký; company name; sai mật khẩu không lộ |
| UI-05 | Dashboard empty | `core-dashboard-empty` hiển thị; không lỗi |
| UI-06 | Deep link `/platform/tenants` tenant user | `/forbidden?reason=platform_disabled`; 403 API |
| UI-07 | Tenant switcher/user menu/mobile nav | Không render tenant list; company name |
| UI-08 | Support active platform portal | Banner hiển thị expiry/reason; tenant không thấy |
| UI-09 | Support hết hạn | API 403 → `/forbidden?reason=support_expired` |
| UI-10 | Đổi ngôn ngữ/theme/F5/Back | ID/state giữ; label i18n; không raw enum |
| UI-11 | `npm run i18n:check`, `npm run audit:shared-ids` | Pass; không ID trùng |
| UI-12 | 0 `console.error` | Toàn luồng setup/login/dashboard/forbidden |

## 15. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** route hiện tại `/login`, `/register/*`, `/select-tenant`, `/platform/*`, `/dashboard`; `TopbarComponent`/`UserMenuComponent`/`MobileNavDrawerComponent` có tenant list; guard hiện tại; shared component `sharp-input`/`sharp-button`/`badge`/`icon`/`skeleton`; i18n pipe; UI standards.
- **Chưa kiểm chứng:** `DeploymentService` bootstrap/APP_INITIALIZER; `showTenantSwitcher` input; setup wizard route/query; setup token flow; support banner; forbidden reason mapping; mobile overflow/touch; 0 console.error; ID audit.
- **Phụ thuộc:** DES-API (setup/context/support), DES-ARCH-002 (plugin host/health), DES-DB (status).

## 16. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Thiết kế setup wizard 3 bước (tùy chọn), login/dashboard empty/forbidden, shell single-company, support banner, i18n/enums, inventory ID, Desktop/Mobile, AC mapping/test | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
