# [ADR-S13-009] Quyết Định Vòng Đời Phiên Đăng Nhập: Refresh Sliding, Xoay Vòng Token, Reuse Detection & Shared Refresh Coordinator

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | ADR-S13-009 / Quyết định kiến trúc (Bước 05) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); Core auth/session (`JwtTokenService`, `SessionManager`, `AuthService`, `AuthResource`, `RefreshTokenResponse`), shared `@shared` services, core web interceptor/AuthService, mobile interceptor/AuthService |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed (In Review)** (`Self-reviewed`; policy mặc định Owner-directed `Q-R5-15` 2026-12-19; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 §4.1/§8 · [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 §2 `Q-R5-15` · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 §7 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [BUG-765](../07_items/BUG-765_session_expires_15_minutes.md) · [SOL-S13-003](./10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) 0.1 · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [AGENTS.md](../../../../AGENTS.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [BUG-765](../07_items/BUG-765_session_expires_15_minutes.md), [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) §7, [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §4.1, `JwtTokenService.java`, `SessionManager.java`, `AuthService.java`, `AuthResource.java`, `RefreshTokenResponse.java`, `auth-header.interceptor.ts`, `api.service.ts`, `auth.interceptor.ts` (web/mobile), `auth.service.ts` (web/mobile). Đọc tiếp: [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md), [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md), [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) |

> **Trạng thái quyết định:** Tham số mặc định (access 15 phút, sliding idle 8 giờ, absolute 7 ngày, xoay vòng refresh + reuse detection, giữ localStorage, sửa shared interceptor/ApiService, gồm mobile) do Chủ dự án chỉ đạo 2026-12-19 (`Q-R5-15`, Owner-directed); khách hàng có thể chỉnh sau qua cấu hình (ngoại lệ cần xác nhận người quyết định). ADR này **không** tự ký `Approved`/nghiệm thu khách hàng.

---

## 1. Bối cảnh & nguyên nhân gốc (đã kiểm chứng code baseline `486e18f5`)

Người dùng phản hồi: “Lỗi phiên đăng nhập ngắn thế, cứ 15 phút bị thoát ra rồi????”. Nguyên nhân gốc đã xác nhận ở mức code (chưa chạy browser trong bước Architect):

| Lớp | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Access token (BE) | Thời hạn **15 phút** cố định (`Duration.ofMinutes(15)`; `smallrye.jwt.new-token.lifespan=900`); `AuthService` trả `expires_in=900` | `src/backend/src/main/java/com/vn9melody/openerp/core/security/JwtTokenService.java`:54; `src/backend/src/main/resources/application.properties`:87; `AuthService.java`:41 |
| Refresh token (BE) | JWT 7 ngày cố định (`Duration.ofDays(7)`), `jti` ngẫu nhiên, không lưu trạng thái xoay vòng; endpoint refresh trả **chỉ** `access_token` + `expires_in`, không trả refresh token mới | `JwtTokenService.java`:62-72; `AuthService.java`:449-486; `RefreshTokenResponse.java` (2 field) |
| Redis session | TTL cố định 7 ngày (`SESSION_TTL_SECONDS`), chỉ `SETEX` lúc tạo; `lastActiveAt` chỉ gán ở constructor; không cập nhật khi hoạt động/refresh; không có `absoluteExpiresAt`/rotation state | `src/backend/src/main/java/com/vn9melody/openerp/core/security/SessionManager.java`:15,32,56-63 |
| Core web | Có interceptor riêng refresh khi 401 qua `HttpBackend`, single-flight `refreshInFlight$`; nhưng chỉ lưu `access_token`, **không** lưu refresh token mới; lỗi refresh không nêu rõ trạng thái; `AuthService.tokenSignal` không cập nhật khi interceptor ghi localStorage trực tiếp | `src/frontend/web/src/app/core/interceptors/auth.interceptor.ts`:42-70,104-138; `src/frontend/web/src/app/core/services/auth.service.ts`:196-200,267-279 |
| Shared/module web | 10 module UI (gồm inventory) đăng ký shared `authHeaderInterceptor`. Interceptor gắn token rồi khi bất kỳ 401 nào trên đường protected **xóa `openerp_token`, `openerp_refresh_token`, `openerp_session_id`, `openerp_user`**, bắn `openerp:session-expired` và `window.location.href='/login?expired=true&returnUrl=...'` — **không thử refresh**. Shared `ApiService.handleError` cũng lặp lại logic xóa phiên + redirect khi 401. Vì access token sống 15 phút, mở module UI sau 15 phút → request đầu 401 → bị đăng xuất ngay dù refresh token còn hạn | `src/frontend/shared/services/auth-header.interceptor.ts`:57-72; `src/frontend/shared/services/api.service.ts`:71-88; `plugins/*/web/src/plugin-main.ts` đăng ký `authHeaderInterceptor` (inventory `plugin-main.ts`:86) |
| Mobile | Interceptor có refresh khi 401 và ghi `openerp_token` (cùng key `STORAGE_KEY_TENANT_TOKEN='openerp_token'`), nhưng không lưu refresh token mới và `AuthService.tokenSignal`/`sessionIdSignal` không cập nhật sau refresh; `clearSessionAndRedirect` điều hướng `/login` không kèm thông báo hết hạn | `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts`:50-79,107-134; `src/frontend/mobile/src/app/core/auth.service.ts`:201-210; `src/frontend/mobile/src/app/core/storage-keys.ts` |
| Hiện trạng audit/session | `TenantPrincipalResolver`/`AccountResource`/`PlatformRoleRequiredFilter` kiểm `SessionManager.isSessionActive`; module API `@RequirePermission` dùng `PermissionEnforcementFilter` + JWT claim, không touch session theo request | `TenantPrincipalResolver.java`:31-38; `PermissionEnforcementFilter.java`:55-90 |

**Kết luận:** “cứ 15 phút bị thoát” không phải do policy access token ngắn (đó là thiết kế có chủ ý) mà do **module UI dùng shared interceptor/ApiService không refresh khi 401**, cộng thêm phiên server cố định 7 ngày không trượt và refresh không xoay vòng. Sửa gốc phải đồng bộ backend session + shared refresh coordinator cho core web/module UI + mobile.

---

## 2. Quyết định & chính sách phiên (mặc định Owner-directed)

### 2.1. Tham số

| Tham số | Mặc định | Property / env | Ghi chú |
| :--- | :---: | :--- | :--- |
| Access token TTL | **15 phút (900s)** | `openerp.auth.access-token-ttl-seconds` / `AUTH_ACCESS_TOKEN_TTL_SECONDS` | Giữ access ngắn hạn; không tăng để che lỗi refresh; QA có thể đặt giá trị test ngắn (ví dụ 60s) qua env/profile **không** hardcode |
| Refresh/session sliding idle | **8 giờ (28800s)** | `openerp.auth.refresh-idle-ttl-seconds` / `AUTH_REFRESH_IDLE_TTL_SECONDS` | TTL Redis session = `min(idle 8h, absoluteRemaining)`; trượt trên mỗi lần refresh thành công (hoạt động người dùng sinh refresh tối đa mỗi 15 phút) |
| Absolute max | **7 ngày (604800s)** | `openerp.auth.refresh-absolute-ttl-seconds` / `AUTH_REFRESH_ABSOLUTE_TTL_SECONDS` | Tính từ `createdAt` lúc login; không gia hạn; refresh token `exp` = absolute deadline (không vượt quá) |
| Xoay vòng refresh token | **Có (bật)** | (hằng thiết kế; không cần cờ trong R5) | Mỗi refresh thành công cấp refresh token mới (`jti` mới); response additive trả `refresh_token` |
| Reuse detection | **Có** | `openerp.auth.refresh-rotation-grace-seconds` / `AUTH_REFRESH_ROTATION_GRACE_SECONDS`, default `15` | Trình bày `previous_refresh_jti` trong grace → replay idempotent (trả token hiện hành); ngoài grace → thu hồi phiên + 401 |
| Lưu token phía client | **localStorage** (giữ hiện hành) | — | `openerp_token`, `openerp_refresh_token`, `openerp_session_id`, `openerp_user`; ghi rõ rủi ro XSS, cookie HttpOnly ngoài scope |
| Phạm vi client | Core web + **shared module UI** (`authHeaderInterceptor`, shared `ApiService`) + **mobile** | — | Mobile cập nhật `tokenSignal`/`sessionIdSignal` sau refresh |
| Đơn vị lưu phiên | **Redis** | — | Không thêm bảng DB; key `session:<sessionId>`, `user:<userId>:sessions`; audit/log không chứa token |

### 2.2. Quyết định chi tiết

- **D1 — Access token:** giữ cấu trúc JWT hiện tại (`jti`, `email`, `tenant_id`, `role`, `session_id`, `permissions`); TTL lấy từ `@ConfigProperty`, không hardcode; `AuthService` trả `expires_in` theo cùng cấu hình; `JwtTokenService.generateAccessToken` dùng TTL cấu hình. Không thêm tenant/PII.
- **D2 — Refresh token:** giữ JWT ký HMAC cùng issuer; claim `type=REFRESH`, `session_id`, `tenant_id`, `role`, `jti`, thêm `gen` (số vòng xoay, bắt đầu 1) optional; `expiresIn` = thời gian còn lại tới `absoluteExpiresAt` (lần đầu = absolute TTL). Không chứa refresh token trong URL/log.
- **D3 — Redis session model (`SessionInfo` mở rộng additive JSON):**
  - Trường hiện có: `sessionId`, `userId`, `device`, `ipAddress`, `lastActiveAt`, `createdAt`.
  - Thêm: `absoluteExpiresAt` (ISO Instant; fallback khi đọc session cũ: `createdAt + absolute TTL`), `currentRefreshJti` (String), `currentRefreshToken` (String — JWT hiện hành để replay trong grace; không log), `previousRefreshJti` (String nullable), `rotatedAt` (Instant nullable), `generation` (int).
  - TTL của `session:<id>`: lúc `createSession` = `min(idle, absolute)` (mặc định 8h); sau mỗi refresh thành công = `min(idle, absoluteRemaining)`; user set `user:<userId>:sessions` giữ TTL đủ dài (`absolute` hoặc `max(remaining)`; cập nhật `EXPIRE` khi tạo/refresh/thu hồi; dọn sessionId hết hạn khi đọc).
  - `isSessionActive`/`revoke`/`getUserSessions` giữ tương thích; thêm `isSessionActive` không tự trượt (tránh ghi Redis mỗi request module API); sliding cập nhật ở `refresh` + `login` (mặc định). Ghi rõ: lastActive = lần login/refresh gần nhất (sai lệch tối đa ≤ access TTL 15 phút so với hoạt động cuối; đáp ứng “phiên hoạt động không bị thoát” vì người dùng đang thao tác sẽ refresh mỗi 15 phút).
- **D4 — Luồng refresh server (`AuthService.refresh` + `SessionManager`):**
  1. Parse/verify chữ ký JWT refresh (`type=REFRESH`, `sub=userId`, `session_id`, `jti`); lỗi → 401 `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` (message tiếng Anh kỹ thuật, không lộ chi tiết).
  2. Đọc session Redis; không có → 401. Kiểm `userId` khớp, user `ACTIVE` (như hiện tại).
  3. Nếu `now >= absoluteExpiresAt` (hoặc JWT `exp` hết) → xóa session + 401.
  4. So `jti` với `session.currentRefreshJti`:
     - **Khớp:** xoay vòng atomic (Lua script hoặc `WATCH`/`MULTI` trên key session): tạo refresh JWT mới (`jti` mới, `generation+1`, `exp` = `absoluteExpiresAt`); cập nhật `currentRefreshJti/currentRefreshToken=new`, `previousRefreshJti=old`, `rotatedAt=now`, `lastActiveAt=now`; `EXPIRE sessionKey = min(idle, absoluteRemaining)`; `EXPIRE userSessionsKey` tương ứng; trả `RefreshTokenResponse` gồm access token mới, `refresh_token` mới, `expires_in`, `refresh_expires_in` (giây còn lại tới absolute), `session_id`.
     - **Không khớp, bằng `previousRefreshJti` và `now - rotatedAt <= grace`:** trả lại cặp token hiện hành (`currentRefreshToken` đã lưu + access token mới); cập nhật `lastActiveAt`/TTL (không xoay thêm, không đổi `currentRefreshJti`). Mục đích: nhiều tab/2 app Angular cùng gửi refresh token cũ đồng thời → không đăng xuất oan.
     - **Không khớp còn lại (token cũ ngoài grace/không tồn tại trong session):** **reuse detected** → `revokeSession(userId, sessionId)` (xóa key + `srem`), log cảnh báo không chứa token, trả 401 `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED`. Không revoke toàn bộ session khác của user trong R5 (chỉ phiên bị tấn công); ghi rõ cân nhắc OWASP token family.
  5. `logout` hiện tại (`revokeSession` + blacklist access `jti`) giữ nguyên; `revokeAllSessions` (đổi mật khẩu/khóa tài khoản nơi đang gọi) giữ nguyên.
- **D5 — `RefreshTokenResponse` additive:**
  ```json
  {
    "access_token": "<jwt>",
    "expires_in": 900,
    "refresh_token": "<jwt xoay vòng mới>",
    "refresh_expires_in": 604800,
    "session_id": "<sessionId>"
  }
  ```
  Field cũ `access_token`, `expires_in` giữ nguyên tên/kiểu; client cũ bỏ qua field lạ; response code `AUTH_TOKEN_REFRESH_SUCCESS` giữ nguyên; lỗi 401 `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` giữ nguyên. Không đổi request `{refresh_token}`.
- **D6 — Shared refresh coordinator (`@shared`):**
  - Tạo `src/frontend/shared/services/session-refresh.service.ts` (tên do Dev chốt, export trong `shared/services/index.ts` + `shared/index.ts`), injectable `providedIn: 'root'`, dùng `HttpBackend` (bypass interceptors) + `API_BASE_URL` (mặc định `''` same-origin) gọi `POST /api/v1/auth/refresh`.
  - **Single-flight 2 lớp:** biến module `refreshInFlight$` (trong 1 app) + `navigator.locks.request('openerp-session-refresh', ...)` nếu trình duyệt hỗ trợ để tuần tự hóa giữa core web và module UI (2 Angular app cùng origin); bên trong lock đọc lại `openerp_refresh_token` mới nhất từ localStorage trước khi gọi (tránh gửi token cũ nếu app khác vừa refresh; kết hợp grace server nếu vẫn race).
  - Lưu kết quả: `openerp_token` = `access_token`; nếu response có `refresh_token` → ghi `openerp_refresh_token`; nếu có `session_id` → ghi `openerp_session_id`; dispatch `CustomEvent('openerp:session-refresh', {detail:{access_token, refresh_token?, session_id?}})` để `AuthService`/permission service cập nhật signal (inventory permission service đã lắng nghe sự kiện này).
  - Thất bại (401/không có access_token/mạng): **xóa sạch** 4 key localStorage (`openerp_token`, `openerp_refresh_token`, `openerp_session_id`, `openerp_user`), dispatch `openerp:session-expired`, redirect **một lần** tới `/login?expired=true&returnUrl=<encoded current path+query>` (dùng cờ module `redirecting` + kiểm `window.location.pathname` không bắt đầu `/login`/`/public`); ném lỗi `{code:'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED'}`.
  - Không gửi refresh cho request public (`/api/v1/public/`, `/api/v1/form/public/`, `/api/v1/attendance/kiosks/`, `/api/v1/doctpl/signed-documents/`) hoặc auth endpoint (`/api/v1/auth/*`, trừ không bao giờ refresh chính endpoint refresh; `/api/v1/auth/login`, `/refresh`, ... đều bỏ qua); không gửi khi Authorization do consumer tự set (public surface Bearer token).
  - Retry **đúng 1 lần**: đánh dấu request đã retry bằng `HttpContextToken<boolean>('OPENERP_AUTH_RETRIED', () => false)` (hoặc cờ tương đương); nếu retry cũng 401 → không refresh lần 2 → coordinator clear/redirect một lần.
- **D7 — Tích hợp shared `authHeaderInterceptor`:**
  - Giữ nguyên gắn `Authorization`, `X-Session-Id`, trace headers; public/auth paths như hiện tại.
  - Khi 401: nếu là public/auth/đã-retry → ném lỗi (không refresh); nếu không → `sessionRefresh.refresh()` → retry original request 1 lần với `Authorization: Bearer <newToken>` (và `X-Session-Id` mới nếu có) + đánh dấu retried; `catchError` của refresh → coordinator đã clear/redirect, ném 401 chuẩn (không tự clear/redirect lần nữa trong interceptor).
- **D8 — Shared `ApiService`:** giữ toàn bộ method/trace; **xóa** khối 401 xóa localStorage + redirect trong `handleError` (`api.service.ts`:71-88); `handleError` chỉ map `ApiErrorResponse`/status → code (`UNAUTHORIZED`...). Trách nhiệm refresh/clear/redirect thuộc duy nhất interceptor + coordinator (một nguồn, tránh double redirect/clear).
- **D9 — Core web:**
  - `src/frontend/web/src/app/core/interceptors/auth.interceptor.ts`: giữ nhánh impersonation (`IMPERSONATION_TOKEN_KEY`/`clearImpersonationAndRedirect`); bỏ `requestRefresh`/`refreshInFlight$` riêng, dùng shared coordinator (hoặc module dùng chung cùng code) để refresh; retry 1 lần; cập nhật `AuthService` qua sự kiện `openerp:session-refresh` (AuthService lắng nghe trong constructor để `tokenSignal`/`sessionIdSignal` đồng bộ khi coordinator ghi localStorage). `AuthService.setSession`/`refreshAccessToken` giữ công khai nhưng dùng cùng logic (nếu còn gọi).
  - `AuthService.clearSession`/`logout` giữ; đảm bảo không gọi redirect kép khi coordinator đã điều hướng (dùng cờ/kiểm URL).
- **D10 — Mobile:**
  - `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts`: dùng chung logic refresh (có thể tách helper shared thuần TS `session-refresh.core.ts` nhận storage keys/adapter + callback cập nhật signal, hoặc sửa trực tiếp tương đương): gửi `{refresh_token}`, đọc `refresh_token`/`session_id` mới, ghi `openerp_token`/`openerp_refresh_token`/`openerp_session_id`, cập nhật `AuthService.tokenSignal`/`sessionIdSignal` qua method mới `applyRefreshedSession(accessToken, refreshToken?, sessionId?)`; retry 1 lần với token mới; refresh thất bại clear phiên + `navigateRoot('/login', {queryParams:{expired:'true'}})` một lần (thông báo i18n hết hạn trang login mobile nếu có key; nếu chưa có thêm key parity vi/en).
  - `AuthService.setSession`/`applySessionIfReady` giữ lưu `refresh_token`; `logout`/`clearSession` giữ xóa key + revoke API.
- **D11 — Giới hạn lưu token localStorage (ghi rõ):** token/refresh lưu localStorage chịu rủi ro XSS (script độc trong same-origin đọc được); các biện pháp giảm thiểu hiện có: CSP chưa bật (ghi nhận), không chèn HTML động từ người dùng trong module, i18n qua key; refresh token xoay vòng + reuse detection giảm thiệt hại token bị lộ; chuyển sang cookie `HttpOnly; Secure; SameSite` + CSRF token là hạng mục kiến trúc sau (cần đổi `RefreshTokenResponse`, luồng CSRF, QA), không thực hiện trong Rework 5. Không đưa token vào URL/query/log (interceptor/coordinator/server log không ghi token; access log nginx hiện chỉ log `$uri`).

---

## 3. Thay đổi file dự kiến

| Lớp | File | Thay đổi |
| :--- | :--- | :--- |
| BE config | `src/backend/src/main/resources/application.properties` | Thêm `openerp.auth.*` (access/idle/absolute/grace) với env fallback; giữ `smallrye.jwt.new-token.lifespan=900` đồng bộ |
| BE security | `src/backend/src/main/java/com/vn9melody/openerp/core/security/JwtTokenService.java` | Access TTL từ `@ConfigProperty`; `generateRefreshToken(..., Instant absoluteExpiresAt, int generation)` dùng `expiresIn(remaining)`; giữ overload cũ nếu caller khác dùng |
| BE security | `src/backend/src/main/java/com/vn9melody/openerp/core/security/SessionManager.java` | `SessionInfo` thêm trường rotation/absolute; `createSession` nhận `absoluteExpiresAt`/idle TTL; `rotateRefreshToken(...)` atomic (Lua/WATCH) trả kết quả enum `ROTATED/REPLAY_CURRENT/REUSE_REVOKED/EXPIRED`; `touchAndExtend(...)`; TTL `min(idle, remaining)`; không log token |
| BE iam | `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/service/AuthService.java` | Login/select-tenant/2FA tạo session với absolute + refresh jti; `refresh` implement flow D4 (rotation/reuse/grace/sliding); trả `RefreshTokenResponse` mở rộng; `logout` giữ |
| BE iam | `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/dto/response/RefreshTokenResponse.java` | Additive `refresh_token`, `refresh_expires_in`, `session_id` (`@JsonProperty` snake_case; `@JsonInclude(NON_NULL)` nếu muốn; giữ field cũ) |
| BE iam | `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/resource/AuthResource.java` | Không đổi path/request; `expires_in` lấy từ config thay hằng `ACCESS_TOKEN_TTL_SECONDS=900` cục bộ (đồng bộ `AuthService`) |
| Shared | `src/frontend/shared/services/session-refresh.service.ts` (mới) + `services/index.ts`/`shared/index.ts` | Coordinator single-flight/Web Locks/HttpBackend/lưu token/dispatch/redirect một lần; hằng storage keys dùng chung |
| Shared | `src/frontend/shared/services/auth-header.interceptor.ts` | 401 → refresh → retry 1 lần; bỏ clear/redirect trực tiếp |
| Shared | `src/frontend/shared/services/api.service.ts` | Bỏ khối clear/redirect 401; chỉ map lỗi |
| Core web | `src/frontend/web/src/app/core/interceptors/auth.interceptor.ts` | Dùng shared coordinator; giữ impersonation; bỏ `requestRefresh` riêng |
| Core web | `src/frontend/web/src/app/core/services/auth.service.ts` | Lắng nghe `openerp:session-refresh` cập nhật `tokenSignal`/`sessionIdSignal`; `refreshAccessToken` dùng coordinator nếu còn dùng; `clearSession` tránh redirect kép |
| Mobile | `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts`, `src/frontend/mobile/src/app/core/auth.service.ts` | Lưu refresh token xoay vòng, cập nhật signal, retry 1 lần, clear/redirect `/login?expired=true` một lần; thêm method `applyRefreshedSession` |
| I18n | `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json` (nếu thêm key thông báo hết hạn) | Key i18n parity; không hardcode text |
| Tests BE | `src/backend/src/test/java/com/vn9melody/openerp/modules/iam/...` (hoặc `plugins/inventory`? Auth nằm Core nên đặt test Core) | Test PG/Redis thật (xem §5); cấu hình test TTL ngắn qua profile/property; không H2/mock DB |

Không thêm thư viện ngoài; không dùng cookie HttpOnly trong R5; không sửa API khác.

---

## 4. Hợp đồng API & mã lỗi (tham chiếu)

- Endpoint `POST /api/v1/auth/refresh` công khai như hiện tại (không gắn access token cũ; response mẫu §2.2 D5); HTTP 200 `AUTH_TOKEN_REFRESH_SUCCESS`; 401 `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` cho mọi trường hợp token sai/hết hạn/session mất/reuse (không phân biệt chi tiết ra client để tránh dò); `message` tiếng Anh kỹ thuật; `params` `{}`.
- Endpoint login/select-tenant/2fa-verify giữ nguyên request/response (refresh token JWT bên trong có `jti/gen/exp` mới; client đã lưu `refresh_token` từ trước không đổi).
- `logout` giữ nguyên; phản hồi thành công `data:null`.
- Chi tiết envelope/DTO/ResponseKey tại [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) §7; không phát sinh error code mới cho auth (dùng code hiện có).

---

## 5. Kiểm chứng

### 5.1. Backend JUnit 5 + RestAssured trên PostgreSQL + Redis thật (không H2/mock DB)

Test class dự kiến `AuthSessionRotationTest` (Core IAM; dùng Redis thật, database PostgreSQL thật đã migrate Flyway; có thể dùng property test TTL ngắn qua `%test.openerp.auth.*` hoặc override bằng `QuarkusTestProfile` — ghi rõ trong test):
1. **TTL cấu hình:** login tạo session Redis có TTL ≤ idle (8h) và `absoluteExpiresAt ≈ createdAt + 7d`; `expires_in` access = 900; đổi property test (access 2s, idle 5s, absolute 8s) áp dụng đúng.
2. **Rotation:** login → refresh trước khi access hết hạn/hoặc access token bị coi không còn dùng (refresh dùng refresh token) → trả `access_token` mới + `refresh_token` mới khác `jti`; refresh lần 2 bằng refresh token mới thành công.
3. **Sliding:** sau refresh, TTL Redis session ≈ min(idle, remaining absolute) tăng lại; `lastActiveAt` cập nhật.
4. **Absolute:** cấu hình absolute ngắn (ví dụ 3s), refresh trong hạn thành công, chờ quá absolute → refresh bằng token mới nhất trả 401 dù idle còn; session bị xóa.
5. **Reuse detection:** cấu hình grace 0 hoặc chờ > grace; refresh bằng token cũ sau khi đã xoay (token mới đã dùng) → 401, session bị xóa (refresh token mới cũng không dùng được); trong grace (grace > 0) gửi token cũ → 200 idempotent trả cùng refresh token hiện hành (không xoay thêm).
6. **Logout:** logout → revoke session; refresh token cũ/mới trả 401.
7. **Tenant/user:** session gắn user/tenant; user bị khóa/inactive → refresh 401; không rò session giữa 2 tenant (RLS/DB thật).
8. **Không log token:** (kiểm tra code/log tùy chọn) không có chuỗi JWT trong log ở mức INFO; không trả token trong `message`/URL.

### 5.2. Browser Dual-Mode (không `.spec.ts`)

- Backend test config access TTL ngắn (ví dụ `AUTH_ACCESS_TOKEN_TTL_SECONDS=30` hoặc chờ 15 phút nếu QA muốn kiểm thật; ghi cách cấu hình trong TP/TR, **không** hardcode bypass trong code).
- Core web: đăng nhập → chuyển sang module inventory (bundle same-origin dùng shared interceptor) → chờ access token hết hạn → thực hiện thao tác (mở danh sách/lọc/mở drawer) → request 401 tự refresh 1 lần, retry thành công, không bị đá về `/login?expired=true`, không mất filter/drawer đang thao tác; nhiều request đồng thời chỉ 1 lần gọi `/auth/refresh` (kiểm network log/ảnh TR); refresh token được lưu mới; chờ thêm 1 chu kỳ refresh lần 2 vẫn thành công; xóa/giả mạo refresh token trong localStorage → request 401 → về `/login?expired=true` **một lần**, không vòng lặp, 0 `console.error`.
- Mobile: đăng nhập, access hết hạn, thao tác → refresh cập nhật `tokenSignal`, không bị logout; refresh thất bại → về login với thông báo i18n một lần.
- Ảnh/screenshot luồng E2E nhúng trong một `TR-S13-001` canonical (theo `TASK-781`).

---

## 6. Tương thích, triển khai & rollback

- **Đồng bộ deploy:** backend + web dist phát hành cùng một artifact/pipeline; module bundles `main.js` có `Cache-Control: no-cache` (nginx hiện tại) nên interceptor shared mới được tải ngay; mobile build cập nhật cùng đợt. Nếu client cũ (không lưu `refresh_token` mới) gọi tới backend mới: sau lần refresh đầu tiên, client cũ vẫn dùng token cũ → sau grace bị reuse detection thu hồi → đăng nhập lại. Đây là hành vi bảo mật mong đợi; giảm thiểu bằng deploy đồng bộ + ghi chú vận hành trong deployment guide/user guide (PM `TASK-782`). Không kéo dài grace để hỗ trợ client cũ.
- **Rollback ứng dụng (không đổi schema DB):** rollback backend về bản cũ → client mới gọi refresh nhận response chỉ có `access_token` (không `refresh_token`); coordinator giữ `openerp_refresh_token` hiện tại → vẫn refresh được tới khi refresh token hết hạn; không lỗi. Rollback web/mobile về bản cũ + backend mới → như trên (client cũ bị logout sau 15 phút khi gặp reuse); khuyến nghị rollback cả cụm hoặc chấp nhận login lại. Không có migration DB cho session (Redis key TTL tự nhiên; nếu rollback có thể xóa key `session:*` nếu cần).
- **Redis:** session hiện có (JSON chưa có `absoluteExpiresAt`/`currentRefreshJti`) khi gặp code mới: `deserialize` fallback `absoluteExpiresAt = createdAt + absolute TTL`; nếu `currentRefreshJti` null → coi như **chưa có rotation state** → chấp nhận token refresh hợp lệ hiện tại làm vòng xoay đầu tiên? Quyết định an toàn: nếu session cũ thiếu `currentRefreshJti`, `refresh()` chấp nhận JWT refresh nếu `session` active + user active (chuyển tiếp), sau đó khởi tạo `currentRefreshJti=this jti` và xoay vòng từ lần kế tiếp; tránh đá toàn bộ người dùng đang đăng nhập khi nâng cấp. Ghi rõ trong code/comment và test migration session cũ.
- **Cấu hình mới có default** nên không cần sửa docker-compose mặc định; deployment guide ghi env tùy chọn và cách test TTL ngắn; cảnh báo tăng access TTL không được dùng để che lỗi.

---

## 7. Phương án bị loại

| Phương án | Lý do loại |
| :--- | :--- |
| Tăng access token TTL (ví dụ 8h/7d) | Kéo dài cửa sổ token bị lộ, trái yêu cầu “giữ access ngắn hạn”, chỉ che lỗi refresh; PM `Q-R5-15` bác |
| Chỉ sửa shared interceptor, giữ Redis cố định 7d không sliding/rotation | Không đáp ứng AC sliding/rotation/reuse; phiên tĩnh hoạt động 8h+ có thể vẫn bị cắt sau 7 ngày giữa ca/kỳ; thiếu kiểm soát token bị đánh cắp |
| Strict reuse detection không grace | Nhiều tab/2 app Angular cùng gửi refresh đồng thời → 1 thành công, 1 bị thu hồi → người dùng bị đăng xuất oan; grace 15s + single-flight giảm rủi ro này |
| Sliding trên mọi request (cập nhật Redis mỗi API call) | Ghi Redis mỗi request ảnh hưởng hiệu năng module; refresh mỗi 15 phút đủ trượt idle trong ca |
| Chuyển refresh token sang cookie HttpOnly ngay R5 | Đổi contract response/CSRF/QA/mobile storage, ngoài scope PM; ghi rủi ro và hẹn hạng mục sau |
| Lưu refresh token/rotation trong DB | Thêm bảng/entity/RLS/migration không cần; Redis là session store mặc định SME; mất Redis = phải đăng nhập lại (chấp nhận được, không mất dữ liệu nghiệp vụ) |
| Chỉ sửa core web interceptor | Module UI (inventory + 9 module) vẫn logout sau 15 phút — đúng lỗi người dùng gặp; bắt buộc sửa shared |
| Mobile dùng riêng lệch logic | Dễ lệch rotation/reuse; dùng chung helper/nguyên tắc, cập nhật `tokenSignal` |

---

## 8. Điểm cần khách hàng xác nhận sau

| Mã | Nội dung | Mặc định Owner-directed | Cách chỉnh |
| :--- | :--- | :--- | :--- |
| `OPEN-SES-01` | Idle timeout 8h hay 12h (theo ca làm việc) | 8 giờ | `AUTH_REFRESH_IDLE_TTL_SECONDS` |
| `OPEN-SES-02` | Absolute max 7 ngày hay 30 ngày / có “ghi nhớ đăng nhập” | 7 ngày, không có remember-me | `AUTH_REFRESH_ABSOLUTE_TTL_SECONDS`; remember-me cần thiết kế thêm (ngoài scope) |
| `OPEN-SES-03` | Chính sách theo tenant (mỗi tenant TTL riêng) | Cố định theo hệ thống (global config) | Hạng mục sau (policy store per tenant) |
| `OPEN-SES-04` | Cookie HttpOnly thay localStorage | Giữ localStorage đợt này | Hạng mục kiến trúc sau |
| `OPEN-SES-05` | Mobile có thuộc phạm vi nghiệm thu đợt này | Có (cập nhật tokenSignal + kiểm chứng) | Nếu bỏ mobile, vẫn sửa shared/core web; ghi rõ trong TR |

---

## 9. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Chốt policy phiên (15m/8h/7d), Redis sliding + absolute, rotation + reuse detection + grace, additive `RefreshTokenResponse`, shared refresh coordinator single-flight/Web Locks/retry 1 lần, sửa gốc `authHeaderInterceptor`/`ApiService`/core web/mobile, lưu localStorage + rủi ro, test PG/Redis thật, tương thích/rollback | Draft — Proposed (In Review, `Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
