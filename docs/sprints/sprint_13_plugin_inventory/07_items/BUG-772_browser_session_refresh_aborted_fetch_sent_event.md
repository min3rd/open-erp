# [BUG-772] Browser session refresh hỏng với Angular 22 FetchBackend (`HttpEventType.Sent`) — 401 xóa phiên và chuyển login, không refresh/retry

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-772 / Bug auth/session shared (Core web + module plugin) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **High** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F10`) / đề xuất `sdlc-developer` (`src/frontend/shared/services/session-refresh.service.ts` — `performRefresh`/`firstValueFrom(this.httpBackend.handle(...))`) |
| AC / flow / mức | AC-S13-005-10(a)(c)(e), AC-S13-005-10(b) · flow `R5-F10` (s1–s4) · **High** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit (`session-refresh.service.ts` là file mới); `openerp-web` :8080 (inventory md5 `a12284b5039699c5fe4dea0bd17ecb3f`, core web bundle); backend :8088; tenant `qa-s22-demo`; Angular 22.1.8 (FetchBackend mặc định). · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-10(a)(c)(e) + điều kiện 0 High mở · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [BUG-765](./BUG-765_session_expires_15_minutes.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Người dùng tiếp tục thao tác khi access token hết hạn (15 phút) phải được refresh tự động 1 lần (single-flight) và retry request gốc thành công, không chuyển `/login?expired=true` (AC-S13-005-10(a)). Trên trình duyệt thực tế, khi bất kỳ request nào trả 401: browser gửi `POST /api/v1/auth/refresh` nhưng **hủy ngay lập tức** (không có HTTP response), xóa sạch 4 key phiên và điều hướng về `/login?expired=true&returnUrl=...`; không có retry. Nguyên nhân đã xác định trong `SessionRefreshService.performRefresh`:

```ts
const event = await firstValueFrom(this.httpBackend.handle(request));
const response = event as HttpResponse<RefreshEnvelope>;
const body = response.body;
```

Angular 22.1.8 `FetchBackend` (backend mặc định của `provideHttpClient()` v22) phát event `{ type: HttpEventType.Sent }` (type 0) **trước khi** `await fetch(...)` (`@angular/common` `_module-chunk.mjs` — `FetchBackend.doRequest` dòng ~836–838). `firstValueFrom(HttpBackend.handle(...))` nhận ngay event `Sent` có `body` undefined → throw `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` → catch gọi `expireSession()` (clear 4 key + `window.location.href = '/login?expired=true&returnUrl=...'`) → page unload làm fetch bị `AbortError` (`net::ERR_ABORTED`). `HttpClient` lọc event nên dùng `HttpBackend.handle` trực tiếp bị lỗi này; token backend/API vẫn hoạt động bình thường (10/10 AC10-API Pass).

## 2. Kỳ vọng (Expected)

- Khi request bị 401 (access token hết hạn/bị thay): exactly 1 `POST /api/v1/auth/refresh` nhận 200 `AUTH_TOKEN_REFRESH_SUCCESS`; token mới + refresh token xoay vòng + session id được lưu; request gốc retry đúng 1 lần nhận 200; ở lại màn hiện tại, dữ liệu đang nhập giữ nguyên; nhiều request đồng thời chỉ 1 refresh (single-flight/lock).
- Refresh token sai/hết hạn/thu hồi/reuse: refresh nhận 401 → xóa 4 key (`openerp_token`, `openerp_refresh_token`, `openerp_session_id`, `openerp_user`) → chuyển `/login?expired=true&returnUrl=...` đúng 1 lần, không vòng lặp, hiển thị thông báo i18n `AUTH_SESSION_EXPIRED` tiếng Việt.
- Áp dụng cả Core web và module plugin (shared `SessionRefreshService`); 0 `console.error` do app.

## 3. Thực tế (Actual)

- **Plugin inventory home** (`R5-F10` s1, desktop): thay `openerp_token` bằng token sai (mô phỏng hết hạn) → bấm `#inventory-home-btn-refresh`: `overviewResp=[401]`; `refreshReqs=1` (`POST /api/v1/auth/refresh`) `refreshResp=[]`; `failed=["POST /api/v1/auth/refresh net::ERR_ABORTED"]`; `tokenChanged=false; rtRotated=false; storageCleared=true`; URL `/login?expired=true&returnUrl=%2Fsettings%2Fapps%2Finventory%2Fhome`; `homeContent=false`; `expiredNotice=true`.
- **Core web** (`R5-F10` s2, `/settings/sample-records`): bấm trang kế tiếp (`#settings-sample-records-sample-record-list-pag-1-next`): `sampleRecordResp=[401]`; `refreshReqs=1; refreshResp=[]; failed=["POST /api/v1/auth/refresh net::ERR_ABORTED"]; storageCleared=true`; URL `/login?expired=true&returnUrl=%2Fsettings%2Fsample-records%2Fall%2F-%2F100%2F2%2F-%2Flist`.
- **Nhiều request đồng thời** (`R5-F10` s3): 2 lần click refresh liên tiếp: `refreshReqs=1` nhưng `refreshResp=[]`, `resp401=[overview 401]`, `retried200Inventory=[]`, `tokenChanged=false`, `storageCleared=true`, chuyển login — single-flight không đi tới đích vì refresh bị abort.
- **Refresh token sai** (`R5-F10` s4): đặt `openerp_refresh_token='invalid-refresh-token-qa'` + access sai → `refreshReqs=1; refreshResp=[]; failed=[... net::ERR_ABORTED]` (không có HTTP 401 từ server); `storageCleared=true`, `loginNavEvents=2` (2 frame event cùng URL login, `uniqueLoginUrls=1`), `stillSameAfter~2s=true`, `hasExpiredMsg=true`. Quan sát: xóa phiên + redirect 1 lần + thông báo i18n đạt, nhưng request refresh không thực sự gửi/không nhận 401 do lỗi abort ở trên.
- **Đối chiếu backend/API** (`R5-F10` s5): 10/10 `AC10-API-01..10` Pass (TTL 900s, sliding 8h, absolute 7d, rotation gen 1→2→3, grace 15s replay, reuse revoke, logout revoke session) — lỗi nằm ở client.

## 4. Bước tái hiện

1. Đăng nhập V2 trên desktop 1440×1000, mở `/settings/apps/inventory/home`, đợi tải xong.
2. Trong DevTools/Console: `localStorage.setItem('openerp_token','eyJhbGciOiJIUzI1NiJ9.eyJleHAiOjF9.qa-invalid-signature')` (mô phỏng access hết hạn; giữ nguyên refresh token thật).
3. Bấm `#inventory-home-btn-refresh` → quan sát Network: `GET /api/v1/inventory/workspace/overview` 401, `POST /api/v1/auth/refresh` bị `net::ERR_ABORTED` (không có status/response), trình duyệt chuyển `/login?expired=true&returnUrl=...`, localStorage mất 4 key `openerp_token/openerp_refresh_token/openerp_session_id/openerp_user`.
4. Lặp lại với Core web `/settings/sample-records` (bấm trang kế tiếp sau khi thay token) → hành vi tương tự.
5. Kiểm tra mã nguồn: `SessionRefreshService.performRefresh` dùng `firstValueFrom(this.httpBackend.handle(request))`; Angular 22 FetchBackend phát `HttpEventType.Sent` trước response.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F10` s1–s4 (`refreshReqs`, `refreshResp`, `failed`, `storageCleared`, URL).
- Ảnh màn hình sau khi bị chuyển login do refresh abort:
  - [`01-plugin-401-refresh-aborted-redirect-login.png`](../08_testing/evidence/rework5-2026-12-19/R5-F10/desktop/01-plugin-401-refresh-aborted-redirect-login.png) — R5-F10/desktop/1440×1000 — plugin inventory 401 → login expired, mất dữ liệu home.
  - [`02-core-web-401-refresh-aborted-redirect-login.png`](../08_testing/evidence/rework5-2026-12-19/R5-F10/desktop/02-core-web-401-refresh-aborted-redirect-login.png) — R5-F10/desktop/1440×1000 — core web 401 → login expired.
  - [`03-concurrent-refresh-single-flight-broken.png`](../08_testing/evidence/rework5-2026-12-19/R5-F10/desktop/03-concurrent-refresh-single-flight-broken.png) — R5-F10/desktop/1440×1000 — nhiều request đồng thời vẫn về login.
  - [`04-invalid-refresh-token-login-once.png`](../08_testing/evidence/rework5-2026-12-19/R5-F10/desktop/04-invalid-refresh-token-login-once.png) — R5-F10/desktop/1440×1000 — refresh token sai: login 1 lần + thông báo expired (nhưng refresh request bị abort).

![BUG-772 — R5-F10/desktop/1440×1000 — 401 với refresh token hợp lệ vẫn bị đẩy về login do refresh bị abort](../08_testing/evidence/rework5-2026-12-19/R5-F10/desktop/01-plugin-401-refresh-aborted-redirect-login.png)

Hình — BUG-772 — R5-F10/desktop/1440×1000 — sau khi click refresh với access token hết hạn (refresh token còn hợp lệ), ứng dụng chuyển `/login?expired=true` thay vì refresh/retry.

## 6. Đề xuất xử lý & tiêu chí retest

- Sửa `SessionRefreshService.performRefresh`: lấy đúng `HttpResponse` từ `HttpBackend.handle` (ví dụ `firstValueFrom(this.httpBackend.handle(request).pipe(filter((e): e is HttpResponse<RefreshEnvelope> => e instanceof HttpResponse)))` hoặc dùng `HttpClient` nội bộ có interceptor bỏ qua auth; đảm bảo không resolve `HttpEventType.Sent`/DownloadProgress).
- Kiểm thêm nhánh `refresh()` single-flight + `navigator.locks` + persist token/new refresh/session + dispatch `openerp:session-refresh`; invalid token catch chỉ clear/redirect khi thực sự nhận 401/không có token.
- Retest bắt buộc (Desktop core web + plugin inventory): s1 refresh 200 + retry 200 ở lại màn; s2 core web tương tự; s3 hai request đồng thời chỉ 1 POST refresh 200 + retry đủ 200; s4 refresh token sai → POST refresh nhận 401 → xóa 4 key + login 1 lần + thông báo `AUTH_SESSION_EXPIRED`; mobile app giữ Not Run/Blocked nếu không có môi trường.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** Angular 22 `FetchBackend` phát `HttpEventType.Sent` (type 0) trước response; `firstValueFrom(httpBackend.handle(request))` resolve sớm với `Sent` (`body` undefined) → throw `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` → `expireSession()` xóa 4 key + redirect login làm fetch refresh bị abort, không retry.
- **Sửa:** `src/frontend/shared/services/session-refresh.service.ts` `performRefresh` lọc `filter((e): e is HttpResponse<RefreshEnvelope> => e instanceof HttpResponse)` trước khi đọc `body`; giữ single-flight `shareReplay` + `navigator.locks('openerp-session-refresh')` + rotation refresh/session + persist + dispatch `openerp:session-refresh` + redirect 1 lần; catch chỉ `expireSession()` khi lỗi 400/401/403 hoặc payload thiếu `access_token`, lỗi mạng/5xx rethrow không xóa phiên. `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts` áp cùng filter `HttpResponse` cho `performRefresh` (mobile trước đây cũng dùng `HttpBackend.handle` trực tiếp). Core web/plugin dùng chung `SessionRefreshService`; `auth.interceptor`/`auth-header.interceptor`/`ApiService` giữ nguyên luồng retry 1 lần + không tự clear/redirect 401.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** plugin inventory `/settings/apps/inventory/home` (V2, thay `openerp_token` bằng token sai giữ refresh token thật, bấm `#inventory-home-btn-refresh`): `overview` 401 → **1** `POST /api/v1/auth/refresh` **200** → retry `overview` **200**; `failed=[]`; token mới + refresh token xoay vòng + session id được lưu; ở lại `/settings/apps/inventory/home`, `#inventory-home-content` còn. Core web `/settings/sample-records` (admin, bấm trang kế tiếp): sample-records 401 → 1 refresh 200 → retry 200; token xoay vòng; URL giữ `…/2/-/list`, bảng còn. Refresh token sai: `POST /api/v1/auth/refresh` nhận **401 thật** (không abort), xóa đủ 4 key, chuyển `/login?expired=true&returnUrl=…` đúng 1 URL duy nhất, URL ổn định sau ~2s, hiển thị thông báo i18n `AUTH_SESSION_EXPIRED` tiếng Việt.
- **Chưa chạy trong smoke:** nhiều request đồng thời (single-flight 2 click liên tiếp — logic `refreshInFlight$`/Web Locks giữ nguyên, QA retest lại s3), refresh lần 2 sau rotation, mobile Ionic app (không có server trong cụm 4 container; mobile build EXIT 0 + đã sửa cùng lỗi filter). QA retest s1–s4 AC-10.
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-772); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 lọc `HttpResponse` trong `SessionRefreshService` + mobile interceptor — 401 → 1 refresh 200 → retry 200; `R5-F10` s1–s4 (desktop 1440×1000), `R5-F10` s5 (API 10/10), `R5-F10` s6 (mobile Ionic Not Run) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F10` s1–s4 (desktop 1440×1000), `R5-F10` s5 (API 10/10), `R5-F10` s6 (mobile Ionic Not Run).
- **Kết quả đo (actual):** s1 plugin inventory home: overview 401 → **1** `POST /api/v1/auth/refresh` 200 → retry overview 200; `failed=[]`, `tokenChanged=true`, `rtRotated=true`, `storageCleared=false`, ở lại `/settings/apps/inventory/home`, `homeContent=true`. s2 core `/settings/sample-records`: 401 → 1 refresh 200 → retry 200, giữ URL `…/2/-/list`, không xóa 4 key. s3 nhiều request đồng thời (2 click liên tiếp): vẫn **1** refresh 200, 401 → retry 200, `failed=[]`, `tokenChanged=true`, ở lại home. s4 refresh token sai: `POST /auth/refresh` nhận **401 thật** (không abort), xóa đủ 4 key (`storageCleared=true`), chuyển `/login?expired=true&returnUrl=…` 1 URL duy nhất (`uniqueLoginUrls=1`, ổn định sau ~2s), có thông báo `AUTH_SESSION_EXPIRED`. s5 API AC10-API-01..10 10/10 Pass. s6 mobile Ionic app **Not Run** (không có server trong cụm 4 container).
- **Kiểm chứng mở rộng trong đợt:** API AC10-API-01..10 10/10 Pass; backend surefire auth 4 classes/36 tests 0 failure/error/skip; mobile Ionic app Not Run ghi rõ.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-772 — R5-F10/desktop/1440×1000 — plugin 401 → refresh 200 → retry 200, ở lại màn](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F10/desktop/01-plugin-401-refresh-retry-stays-home.png)

Hình 772.1 — BUG-772 — R5-F10/desktop/1440×1000 — plugin 401 → refresh 200 → retry 200, ở lại màn.

![BUG-772 — R5-F10/desktop/1440×1000 — core web 401 → refresh 200 → retry 200](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F10/desktop/02-core-web-401-refresh-retry-stays-home.png)

Hình 772.2 — BUG-772 — R5-F10/desktop/1440×1000 — core web 401 → refresh 200 → retry 200.

![BUG-772 — R5-F10/desktop/1440×1000 — 2 request đồng thời chỉ 1 refresh 200](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F10/desktop/03-concurrent-refresh-single-flight.png)

Hình 772.3 — BUG-772 — R5-F10/desktop/1440×1000 — 2 request đồng thời chỉ 1 refresh 200.

![BUG-772 — R5-F10/desktop/1440×1000 — refresh token sai: 401 thật, xóa 4 key, login 1 lần](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F10/desktop/04-invalid-refresh-token-login-once.png)

Hình 772.4 — BUG-772 — R5-F10/desktop/1440×1000 — refresh token sai: 401 thật, xóa 4 key, login 1 lần.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
