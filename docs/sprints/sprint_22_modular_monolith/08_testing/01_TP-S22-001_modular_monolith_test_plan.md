# [TP-S22-001] Kế hoạch kiểm thử Modular Monolith — Sprint 22

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S22-001 / Test Plan (Bước 08) / Sprint 22 — `sprint_22_modular_monolith` |
| Trạng thái / phiên bản / cập nhật | **Active — kết quả thực hiện ghi tại [TR-S22-001](./02_TR-S22-001_modular_monolith_acceptance.md) 1.3 (PASS, retest vòng 3 `sme:up` thật trên volume sạch + xác nhận BUG-708…713, 2026-12-18)** / 1.3 / 2026-12-18 |
| Owner / reviewer | `sdlc-qa` / PM (`REV-S22-001`, nhận kết quả); khách hàng chưa ký |
| Đầu vào | [00_READING_GUIDE.md](../00_READING_GUIDE.md) 1.4 · [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0 (AC-S22-01…10, Desktop/Mobile, NFR-S22-01…11) · [TASK-697](../07_items/TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) 0.2 §4.8–§4.10 · TASK-688…TASK-696, TASK-698 · [TASK-699](../07_items/TASK-699_QA_test_plan_tr_canonical_evidence.md) 0.1 |
| Đọc trước / đọc tiếp | AGENTS.md · `.agents/rules/agent_qa.md` · `core_sdlc.md` · `documentation_standards.md` · W10 evidence logs / TR-S22-001 (một TR canonical duy nhất), REV-S22-001 |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2/3 `BUG-689…713` + script QA `scripts/qa/s22-retest3-*.mjs` (không commit/push; QA không sửa code/frontend/config/migration) |

## 1. Mục tiêu và phạm vi

Kiểm chứng độc lập trên sản phẩm thật (backend Quarkus modular monolith + web dist same-origin + PostgreSQL 16 + Redis thật) rằng Sprint 22 đáp ứng AC-S22-01…10: một backend artifact duy nhất không còn plugin runtime/gRPC/Kafka, một web app tích hợp 10 module UI tĩnh, module registry + bật/tắt theo tenant, schema thống nhất + RLS, hạ tầng SME 4 container, tài liệu/quy chuẩn đồng bộ và chất lượng kiểm thử theo Dual-Mode Desktop/Mobile.

**Trong phạm vi QA bước 08:**
- Xác nhận artifact build hiện hành (`quarkus-run.jar`, web dist `dist/web/browser` + `dist/modules/<key>`) boot sạch trên DB QA mới `openerp_qa_s22`.
- Kiểm tra API surface mới và các endpoint plugin legacy đã bị loại bỏ.
- Kiểm thử browser end-to-end bằng Playwright Chromium: Desktop `1440×1000` và Mobile emulation `390×844` (isMobile, hasTouch, deviceScaleFactor 3), selector `#id` ổn định, 0 `console.error`, overflow ngang = 0, touch target ≥ 40px, route state/F5/Back/Forward, i18n `vi/en`.
- Luồng nghiệp vụ ưu tiên tích hợp monolith: module admin + toggle/409/403/audit; 10 module UI entry; public form; workflow/outbox in-process; attendance + org directory + kiosk public; inventory; document-template + public verify; catalog/org/employee/notification/office.
- Kiểm chứng bổ trợ: static scan/runtime network, compose/K8s config, docs check, đối chiếu log W10 (backend 298 PASS, plugin 195 PASS, architecture 5/5), kiểm tra DB read-only `tenant_modules`/`module_outbox_events`/audit.

**Ngoài phạm vi (ghi nhận, không tự mở rộng):** không sửa code/frontend/config/migration/docs ngoài `08_testing/**` và bug files; không chạy lại toàn bộ `mvn test` nếu không cần (dùng log W10 + test bổ sung nếu phát hiện nghi vấn); không chạy `npm run sme:up` khi container nền `openerp-postgres-primary`/`openerp-redis` đang chạy (ghi Blocked/Not Run kèm lý do); không kiểm scale-out/HA/K8s production hardening; không ký thay khách hàng.

## 2. Môi trường, dữ liệu và công cụ

| Hạng mục | Giá trị |
| :--- | :--- |
| OS / shell | Windows 10 Pro, Git Bash; Node v24.15.0; JDK 21 Temurin |
| Backend | `java -Dquarkus.profile=dev -jar src/backend/target/quarkus-app/quarkus-run.jar`, port `8090`, DB `openerp_qa_s22` (DROP/CREATE sạch, owner `openerp`), Flyway V1→V12.12.0 |
| Hạ tầng thật | PostgreSQL 16 container `openerp-postgres-primary` (5432), Redis container `openerp-redis` (6379) — **không H2/mock DB**; không Kafka/Mongo/MinIO |
| Web | nginx:1.27-alpine `openerp-qa-s22-web`, host `4200:8080`, mount `src/frontend/web/dist/web/browser`, conf tạm `.tmp/nginx-s22-qa.conf` (upstream `host.docker.internal:8090`) |
| Tenant / tài khoản | `QA S22 Demo` (slug `qa-s22-demo`), admin `qa-admin@example.com` (TENANT_ADMIN), tạo bằng `POST /api/v1/setup/first-run` (SINGLE_COMPANY); mật khẩu/bootstrap secret local tạm, không ghi vào docs/log/ảnh |
| Dữ liệu seed | Chỉ qua API/UI chính thức (form, workflow, org/employee, attendance device, inventory, doctpl); SQL chỉ `SELECT` read-only để đối chứng `tenant_modules`, `module_outbox_events`, audit |
| Browser | Playwright Chromium headless (`e2e/node_modules/playwright`); Desktop `1440×1000`; Mobile `390×844` (isMobile/hasTouch/deviceScaleFactor 3); ghi `console.error`, `pageerror`, network request |
| Ảnh nghiệm thu | `08_testing/evidence/s22-qa-2026-12-17/` (1.0, 54 ảnh) + `evidence/s22-qa-2026-12-17/retest/` (retest 1.1, 39 ảnh, container web tạm `openerp-qa-s22-web-retest` cùng conf `.tmp/nginx-s22-qa.conf`), full viewport, nhúng toàn bộ trong TR-S22-001 |

> **Ghi chú retest 1.1 (2026-12-17):** DB `openerp_qa_s22` được reset sạch rồi seed lại **chỉ qua API chính thức** (`scripts/qa/s22-api-seed.mjs`); backend `:8090` dùng jar build lại sau fix round; web dist same-origin `:4200` phục vụ bởi container tạm `openerp-qa-s22-web-retest`; `openerp-postgres-primary`/`openerp-redis` không bị dừng/xóa. Script retest: `scripts/qa/s22-retest-boot.mjs`, `s22-retest-api.mjs`, `s22-retest-browser.mjs`, `s22-retest-extra.mjs`, `s22-retest-bug706-ids.mjs`. Kết quả và evidence tại TR-S22-001 1.1 §11.

> **Ghi chú retest 1.2 (2026-12-18):** chạy thật `npm run sme:up` trên môi trường sạch (sinh `.env` 12 key gồm `OPENERP_BOOTSTRAP_SECRET` 48-hex, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_FRONTEND_URL=http://localhost:8080`, JWT key local gitignored) → **Fail** tại build web image (`BUG-708`); first boot DB sạch fail Flyway V11.0.0 thiếu role control-plane (`BUG-709`); sau workaround role, compose backend `/q/health/ready` 503 DOWN do read datasource (`BUG-710`). Retest nghiệp vụ chạy trên QA fallback harness khai báo minh bạch: DB mới `openerp` (volume `openerp-pgdata`), `openerp-postgres-primary` + `openerp-redis` từ compose mới, container `openerp-qa-backend-s22` từ đúng image `openerp/openerp-backend:sme-local` cổng `:8088` (env compose + workaround role/read datasource của QA), nginx tạm `openerp-qa-s22-web-retest2` cổng `:8080` phục vụ web dist build lại sau fix vòng 2; Playwright Chromium Desktop `1440×1000` + Mobile `390×844`; first-run thật qua API/UI, seed chỉ qua API chính thức, backup→restore drill thật trên PostgreSQL container sang DB sạch `openerp_restore_qa_s22` rồi drop; F-05 platform admin thực hiện bằng tài khoản platform tạm (`admin-cli` + support session) và dọn sạch sau test; **không** SQL business write, **không** xóa volume cũ. Script QA vòng 2: `scripts/qa/s22-retest2-lib.mjs`, `s22-retest2-setup-onboarding.mjs`, `s22-retest2-smoke.mjs`, `s22-retest2-seed.mjs`, `s22-retest2-api.mjs`, `s22-retest2-browser.mjs`, `s22-retest2-f05-platform.mjs`. Ảnh/log mới tại `evidence/s22-qa-2026-12-18/` (21 ảnh + 17 log), giữ nguyên `evidence/s22-qa-2026-12-17/`. Kết quả, bug mới `BUG-708…713` (5 High + 1 Low Open), cập nhật `BUG-704…707` Verified/Done và verdict **FAIL** tại TR-S22-001 1.2 §12.

> **Ghi chú retest 1.3 (2026-12-18):** chạy thật `npm run sme:up` trên volume Postgres sạch (volume `openerp-pgdata` của QA 1.2 được backup sang volume mới `openerp-pgdata-qa12-bak` với `diff -r` khớp 3140 file rồi mới xoá; không đụng volume `open-erp_*`) → exit 0, 4/4 container healthy, `sme:status` `all 4 services healthy: yes`, `sme:doctor` 13/13 PASS, fresh Flyway 79 → `v12.12.0` + 5 role control-plane, `/q/health/ready` 200 UP (DB `read` + `<default>` + Redis), web `/healthz` 200; first-run trên DB sạch 16/16 (sai secret 401 → first-run 200 → READY 10/10 → login/dashboard Desktop+Mobile); smoke 7/7; backup→restore drill Pass (dump 817.586 B, restore DB sạch `openerp_restore_qa_s22` 155 bảng/818 dòng counts khớp, negative `TARGET_NOT_EMPTY`, drop DB); seed chỉ qua API chính thức trên tenant mới `qa-s22-demo`; retest Dual-Mode browser Desktop `1440×1000` + Mobile `390×844` trên cụm compose thật cho BUG-704/705/706/712; F-05 platform admin tạm (`admin-cli bootstrap` + support session, dọn sạch sau test) 25/25; F-13 permission-negative `core:module:manage` bằng backend SAAS tạm cô lập `openerp-s22-qa-saas` `:8089` + DB `openerp_qa_saas` 17/17 (đã xoá container + drop DB); F-09/TC-S22-013 vẫn Blocked baseline BUG-186 (`plg_attendance_employee_refs=0`); QR `dtv1` valid vẫn Not Run browser (invalid 404 Pass, W10 bổ trợ). Script QA vòng 3: `scripts/qa/s22-retest3-lib.mjs`, `s22-retest3-setup-onboarding.mjs`, `s22-retest3-smoke.mjs`, `s22-retest3-seed.mjs`, `s22-retest3-api.mjs`, `s22-retest3-browser.mjs`, `s22-retest3-bug712-audit.mjs`, `s22-retest3-f05-platform.mjs`, `s22-retest3-f13-permission.mjs`. Ảnh/log mới tại `evidence/s22-qa-2026-12-18-r3/` (32 ảnh + 24 log, nhúng inline trong TR §13), giữ nguyên `evidence/s22-qa-2026-12-17/` và `evidence/s22-qa-2026-12-18/`. Kết quả: BUG-708/709/710/711/713 **Verified/Done**, BUG-712 **Reopened (Low)** residual `workflow-screen-icon-13`, BUG-704…707 không hồi quy; AC-S22-01…10 10 Pass; Flow 15 Pass / 0 Fail / 1 Blocked; TC 20 Pass / 0 Fail / 1 Blocked; verdict QA **PASS** tại TR-S22-001 1.3 §13. Hạ tầng cuối: 4 container compose SME để running healthy, volume `openerp-pgdata` (mới, dữ liệu QA 1.3) + `openerp-pgdata-qa12-bak` + `open-erp_*` giữ nguyên, backup 1.2/1.3 trong `backups/` (gitignored), không commit/push, HEAD `453e9017`.

## 3. Ma trận Test Case — AC → luồng → TC → tiêu chí

| TC | Business flow | AC liên quan | Mô tả / tiêu chí Pass | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- |
| TC-S22-001 | F-01 Khởi động monolith & health | AC-S22-01, AC-S22-02, AC-S22-07 | Boot jar trên DB sạch, ghi thời gian start→ready; `/q/health/ready` 200 UP gồm DB + Redis; ghi nhận log D-S22-PM-02 nếu có | N/A (backend) |
| TC-S22-002 | F-01 API surface mới & loại bỏ plugin runtime | AC-S22-01, AC-S22-02, AC-S22-04 | `/api/v1/modules` no-auth 401; endpoint legacy `/api/v1/plugins/runtime/*`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/public-session` trả 404/401/405 (không 200); với token: `/api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/modules/ui-manifest` 200 và 10 module ACTIVE | N/A (API) |
| TC-S22-003 | F-02 First-run → Login UI → dashboard → menu Modules | AC-S22-04, AC-S22-05 | `/api/v1/setup/status` READY 10/10 ACTIVE; UI `/login` đăng nhập được, dashboard render, menu Settings có mục Modules; 0 `console.error`; ảnh Desktop | Desktop (Mobile ghi trong F-02 nếu chạy) |
| TC-S22-004 | F-03 Module admin list/i18n/Data View/URL state | AC-S22-04, AC-S22-05, AC-S22-09 | 10 module hiển thị tên/mô tả i18n; search `q`, filter `status`/`platform`, sort, page size, ẩn/hiện cột `cols`, thứ tự cột `colOrder` đồng bộ URL; F5 và Back/Forward khôi phục đúng state; sticky header/footer; 0 raw key/emoji/console.error; overflow=0 | Desktop + Mobile |
| TC-S22-005 | F-03 Context menu + drawer detail/toggle | AC-S22-04, AC-S22-05 | Context menu chuột phải Desktop đủ item (Bật/Tắt, Chi tiết, Sao chép mã, Tải lại) dùng `#module-admin-context-menu-*`; Mobile bottom-sheet item ≥40px; drawer detail `?drawer=detail&module=...`; drawer toggle `?drawer=toggle&module=...`; Escape/close đóng, URL back về list; stacked drawer nếu mở chi tiết từ drawer xác nhận | Desktop + Mobile |
| TC-S22-006 | F-03 Toggle dependency 409 | AC-S22-04 | Chọn `org-structure` (có dependents workflow/employee/attendance/document-template) → xác nhận tắt → API `409 MODULE_DEPENDENCY_CONFLICT` (hoặc mã chuẩnized tương ứng) + thông báo i18n có params; trạng thái module không đổi; DB `tenant_modules` giữ ACTIVE | Desktop (Mobile nếu kịp) |
| TC-S22-007 | F-03 Toggle thành công leaf `inventory` → chặn API/UI → bật lại | AC-S22-04, AC-S22-06 | Chọn `inventory` (không dependents) → xác nhận → `PUT /api/v1/tenant/modules/inventory` 200 → `tenant_modules` INACTIVE, audit row; API `/api/v1/inventory/...` trả 403 `MODULE_DISABLED_FOR_TENANT` (params.module); UI route `/apps/inventory` disabled state/menu ẩn; toast i18n; bật lại → API 200, menu/route phục hồi; 0 console.error | Desktop + Mobile |
| TC-S22-008 | F-04 Module admin Mobile | AC-S22-04, AC-S22-05 | Viewport 390×844: `scrollWidth <= innerWidth`, nút/menu/tab touch ≥40px, filters drawer `?drawer=filters` mở được, bottom-sheet context menu, list/drawer không tràn ngang; ảnh | Mobile |
| TC-S22-009 | F-05 Platform module admin & tenant module switch | AC-S22-01, AC-S22-04 | Kiểm tra có tài khoản platform không (SINGLE_COMPANY); nếu không: gọi `/api/v1/platform/modules` bằng token tenant → 403 `PLATFORM_ACCESS_DENIED` (negative Pass); UI `/platform/modules` và `/platform/tenants/:id` module switch ghi Not Run/Blocked kèm lý do, nếu có tài khoản platform thì chạy list read-only + detail + toggle tenant trong drawer và chụp ảnh | Desktop |
| TC-S22-010 | F-06 10 module UI entry `/apps/<key>` & bundle tĩnh | AC-S22-01, AC-S22-05 | Mở đủ 10 module (`catalog`, `org-structure`→`/apps/organization`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`→`/apps/office`, `inventory`); `/modules/<key>/main.js` 200; màn hình render không trắng/lỗi; 0 `console.error`; network 0 request `/api/v1/plugins/runtime` hoặc `plugin_token`; ảnh Desktop + Mobile mỗi module | Desktop + Mobile |
| TC-S22-011 | F-07 Public form end-to-end | AC-S22-05, AC-S22-06, AC-S22-09 | Tạo form + publish (API/UI), mở `/public/forms/qa-s22-demo/<slug>` Desktop + Mobile; form render từ `/modules/form/main.js`; `POST /api/v1/public/session/form` 200; HTML không có `plugin_token`/runtime URL; điền + submit thành công; response lưu trong DB/API; token không nằm trên URL; 0 console.error; overflow=0 | Desktop + Mobile |
| TC-S22-012 | F-08 Workflow + outbox in-process | AC-S22-06, AC-S22-09 | Tạo workflow definition + publish + trigger `form.response.submitted` (entity `FormResponse`, source `*`/`form`); submit form lần nữa; chờ relay (≤10s); workflow instance được tạo đúng tenant; `module_outbox_events` có event `form.response.submitted` status DELIVERED (hoặc ghi rõ nếu PENDING/FAILED); UI workflow instances hiển thị; ảnh | Desktop (API runner + UI ảnh) |
| TC-S22-013 | F-09 Attendance + org directory + kiosk public | AC-S22-06, AC-S22-09 | Tạo branch/department (org API) + employee/assignment (employee API) → attendance screen/OrgDirectory hiển thị đúng tên phòng ban/nhân viên (port in-process); tạo device kiosk → `POST /api/v1/public/session/kiosk` lấy Bearer token scope device → gọi API kiosk employees/punch hợp lệ; token sai scope/thiếu quyền bị chặn; ảnh | Desktop + Mobile (module) |
| TC-S22-014 | F-10 Inventory end-to-end | AC-S22-06, AC-S22-05 | Mở `/apps/inventory`, tạo warehouse + SKU (UI/API), danh sách hiển thị; network gọi trực tiếp `/api/v1/inventory/...` (không plugin runtime); nếu làm được receipt đơn giản thì ghi kết quả; ảnh Desktop + Mobile; 0 console.error | Desktop + Mobile |
| TC-S22-015 | F-11 Document-template + public verify | AC-S22-06 | Mở `/apps/document-template`, UI render template list/studio; nếu tạo được template/version + output/signed document token qua API/UI thì gọi `/api/v1/public/document-verify/<token>` (200 valid hoặc mã lỗi chuẩn hóa) và signed download nếu có; ghi rõ phần đã làm/Not Run | Desktop (Mobile entry ở F-06) |
| TC-S22-016 | F-12 Catalog/Organization/Employee/Notification/Office basic | AC-S22-06 | Mỗi module: màn hình render + một thao tác list/create cơ bản qua UI/API; org/employee dùng cho F-09; không lỗi console; ảnh đã có ở F-06/flow chi tiết | Desktop + Mobile |
| TC-S22-017 | F-13 Module disabled state + quyền `core:module:manage` | AC-S22-04, AC-S22-09 | Sau khi tắt `inventory` (TC-S22-007): UI route `/apps/inventory` hiển thị disabled state (`MODULE_SCREEN_DISABLED` i18n/empty state), menu module ẩn/khóa; API 403; sau bật lại menu/route phục hồi (ghi rõ có cần reload hay không). Tạo user không có `core:module:manage` qua API IAM (nếu khả thi) và kiểm 403/nút disabled; nếu không khả thi ghi Not Run lý do | Desktop + Mobile |
| TC-S22-018 | F-14 Hạ tầng/NFR SME | AC-S22-01, AC-S22-02, AC-S22-07, AC-S22-10 | `docker compose config -q` + đúng 4 service; `docker compose -f docker-compose.extras.yml config --services`; `kubectl kustomize deployments/k8s/base` + overlays; `node scripts/sme/*.mjs --help`; ghi thời gian start backend thật; không chạy `sme:up` nếu xung đột container/port (ghi Blocked); `docker compose build` nếu thời gian (ghi thật, không fake); RAM chỉ ghi nếu đo thật | N/A (infra) |
| TC-S22-019 | F-15 Kiểm tra tĩnh/đối chứng | AC-S22-02, AC-S22-08, AC-S22-09, AC-S22-10 | Không `.spec.ts` mới; W10 logs tồn tại (backend 298 PASS/4 skipped, plugin 195 PASS, arch 5/5); static grep runtime 0 match (+3 ngoại lệ đã ghi); `check-docs` sprint 22 PASS; không secret/token thật trong docs/evidence | N/A |
| TC-S22-020 | F-16 Tenant isolation/RLS đối chứng | AC-S22-03, AC-S22-09 | Đối chiếu log `UnifiedSchemaRlsTest`/`LegacySchemaMigratorTest` W10 + kiểm tra read-only schema `public`/RLS/policy và dữ liệu tenant QA; ghi rõ phần QA không tự chạy lại full suite | N/A (DB/API) |
| TC-S22-021 | Cross-cutting i18n/theme/Escape/tooltip/zero-emoji | AC-S22-05, AC-S22-09 | Trong các flow UI: chuyển `vi/en` (nếu có switcher) hoặc kiểm key i18n hiển thị đúng tiếng Việt/Anh theo locale đang dùng; theme sáng/tối không vỡ layout (nếu có control); Escape đóng drawer; tooltip icon help; không emoji/raw key | Desktop + Mobile |

## 4. Tiêu chí chất lượng chung (mọi flow UI)

1. Selector chính `#id` ổn định theo `ui_ux_standards` Mục 8; không dùng text/class làm selector chính. Thiếu `#id` chặn luồng AC → BUG `High`; phần tử phụ → Medium/Low.
2. `0 console.error`, `0 pageerror` trong luồng (lỗi mạng 4xx dự kiến của case negative phải được app xử lý và không sinh console.error ngoài mong đợi — nếu sinh ghi rõ).
3. Network: 0 request tới `/api/v1/plugins/runtime`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/public-session`; không `plugin_token` trên URL/request.
4. Mobile `390×844`: `document.documentElement.scrollWidth <= window.innerWidth` (overflow = 0); phần tử tương tác chính ≥ 40px; safe-area padding hiện diện nếu component hỗ trợ.
5. Ảnh full viewport chụp đúng baseline, lưu trong thư mục evidence của lần chạy (`evidence/s22-qa-2026-12-17/` cho 1.0/1.1; `evidence/s22-qa-2026-12-18/` cho 1.2) và nhúng trong TR; không ảnh giả/chỉnh sửa.
6. Không ghi mật khẩu/token/bootstrap secret thật vào docs/evidence/log được copy; che token trong log trích dẫn.

## 5. Luồng thực hiện dự kiến

1. Chuẩn bị: reset DB `openerp_qa_s22`; boot jar `:8090`; chờ `/q/health/ready`; ghi thời gian boot.
2. First-run + login + xác nhận `/api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/modules/ui-manifest`; negative platform API; probe legacy endpoints.
3. Serve web dist qua nginx `:4200`; xác nhận `/modules/inventory/main.js` 200, `/api` proxy.
4. Browser QA Playwright: F-01…F-06 (Desktop + Mobile), chụp ảnh từng trạng thái chính.
5. Seed nghiệp vụ qua API chính thức (form, workflow, org/employee, attendance device, inventory, doctpl) và chạy các flow E2E F-07…F-13; đối chứng DB read-only.
6. Kiểm tra tĩnh/hạ tầng F-14…F-16; dọn process/container tạm (giữ nguyên `openerp-postgres-primary`, `openerp-redis`); chạy `check-docs`; hoàn thiện TR canonical + bug files (nếu có).

## 6. Truy vết AC → TC

| AC | TC chính | Ghi chú |
| :--- | :--- | :--- |
| AC-S22-01 | TC-S22-001, 002, 009, 010, 018 | 1 artifact, 10 module in-process, không plugin container |
| AC-S22-02 | TC-S22-001, 002, 010, 018, 019 | Bỏ gRPC/Kafka/plugin lifecycle/runtime API |
| AC-S22-03 | TC-S22-020 | RLS/schema thống nhất/migration (log W10 + DB inspection) |
| AC-S22-04 | TC-S22-002, 003, 004, 005, 006, 007, 008, 009, 017 | ModuleRegistry/tenant_modules/toggle/permission/audit |
| AC-S22-05 | TC-S22-003, 004, 005, 008, 010, 011, 014, 021 | Một web app, 10 module UI, no plugin_token/runtime, i18n, dual-mode |
| AC-S22-06 | TC-S22-007, 010…016, 021 | Giữ nghiệp vụ 10 module, không hồi quy luồng chính |
| AC-S22-07 | TC-S22-001, 018 | Hạ tầng 4 container, health, startup, backup/restore |
| AC-S22-08 | TC-S22-019 (và đối chiếu tài liệu W-DOC ngoài write scope QA) | Tài liệu/quy chuẩn đồng bộ, check-docs |
| AC-S22-09 | TC-S22-004, 007, 008, 010…017, 019, 020 | Chất lượng, bảo mật, 0 Critical/High, ảnh trong 1 TR |
| AC-S22-10 | TC-S22-018, 019 | Không commit/push, giữ working tree Sprint 13, check-docs |

## 7. Điều kiện vào/ra và xử lý lỗi

- **Entry:** artifact backend/web build hiện hữu; PostgreSQL/Redis thật sẵn sàng; TASK-697 đã bàn giao; DB QA sạch.
- **Exit:** mọi TC có kết quả Pass/Fail/Blocked/Not Run kèm evidence; mọi defect có file `BUG-<n>` trong `07_items/` (dải `BUG-689…730`) với severity/owner/evidence; TR canonical duy nhất `TR-S22-001` cập nhật; `check-docs` PASS; 0 Critical/High mở mới được QA sign-off.
- **Xử lý lỗi:** không sửa code/design/confirmation; ghi bug file, đánh Blocked/Fail cho luồng bị chặn và tiếp tục luồng khác; không báo Pass khống.

## 8. Rủi ro / giới hạn dự kiến

- `SINGLE_COMPANY` mode có thể không có tài khoản platform admin → TC-S22-009 UI có thể Not Run/Blocked; vẫn kiểm negative API 403 bằng token tenant.
- Không được dừng container nền `openerp-postgres-primary`/`openerp-redis` nên `npm run sme:up` (4 container cùng tên/port) có thể Blocked; ghi rõ lệnh chưa chạy thay vì báo Pass.
- W10 đã ghi nhận: log ERROR Hibernate metadata D-S22-PM-02, META-INF legacy, dirty-tracking còn ở catalog/employee/form, QR verify expiry chưa kiểm — QA kiểm luồng thực tế và ghi rủi ro, không tự sửa.
- Không tự tuyên bố đóng sprint/approved thay PM/khách hàng; QA chỉ ký vai trò QA theo kết quả thật.

## 9. Lịch sử phiên bản

| Version | Ngày | Tester | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-qa` | Lập TP-S22-001 từ CONF-S22-001 + TASK-697 + TASK-699; chưa có kết quả chạy | Active — kết quả tại TR-S22-001 |
| 1.1 | 2026-12-17 | `sdlc-qa` | Cập nhật lịch sử retest sau fix round `BUG-689…703`: giữ nguyên ma trận TC/tiêu chí; bổ sung lưu ý môi trường retest (DB `openerp_qa_s22` reset sạch + seed lại qua API, backend `:8090` jar build lại sau fix, nginx tạm `openerp-qa-s22-web-retest` `:4200`, ảnh retest trong `evidence/s22-qa-2026-12-17/retest/`); kết quả chi tiết tại TR-S22-001 1.1 §11 (PASS; 15 bug cũ Verified/Done; BUG-704/705 Medium + BUG-706 Low mở; 4 TC Blocked giữ nguyên) | PASS — TR-S22-001 1.1 |
| 1.2 | 2026-12-18 | `sdlc-qa` | Giữ nguyên 21 TC/tiêu chí; bổ sung lưu ý retest 1.2: chạy thật `npm run sme:up` trên môi trường sạch (Fail: BUG-708 build web, BUG-709 role DB sạch, BUG-710 read datasource readiness), QA fallback harness cho retest nghiệp vụ (image backend SME + web dist fix + nginx tạm `:8080`, DB mới `openerp`), first-run/onboarding thật, backup→restore drill thật, F-05 platform admin lần đầu (BUG-713 404 tenant modules), cập nhật TC-S22-009/015/018 Fail, BUG-704…707 Verified/Done, BUG-708…713 mới (5 High + 1 Low Open), 21 ảnh + 17 log mới tại `evidence/s22-qa-2026-12-18/`; kết quả chi tiết TR-S22-001 1.2 §12 | FAIL — TR-S22-001 1.2 (0 Critical / 5 High + 1 Low Open; AC-S22-07 Fail; Flow 11 Pass/3 Fail/2 Blocked; TC 16 Pass/3 Fail/2 Blocked) |
| 1.3 | 2026-12-18 | `sdlc-qa` | Giữ nguyên 21 TC/tiêu chí; bổ sung lưu ý retest 1.3: chạy thật `npm run sme:up` trên volume Postgres sạch (volume QA 1.2 backup sang `openerp-pgdata-qa12-bak`), cụm compose 4 container thật (hết QA fallback harness), `sme:doctor` 13/13, fresh Flyway 79 → `v12.12.0`, first-run/onboarding 16/16, smoke 7/7, seed 42/42, API 61/61, browser 12/13, bug712 audit 2/4, F-05 25/25 (BUG-713 Verified), F-13 17/17 permission-negative (SAAS tạm cô lập đã dọn), backup→restore 155 bảng/818 dòng counts khớp + negative `TARGET_NOT_EMPTY`, NFR thực đo (RAM limit 3,375 GiB / RSS steady ~581,4 MiB; cold boot 134.280s advisory, warm 9.874s), BUG-708/709/710/711/713 Verified/Done, BUG-712 Reopened (Low) residual `workflow-screen-icon-13`, BUG-704…707 không hồi quy, F-09/TC-S22-013 vẫn Blocked baseline BUG-186, QR valid Not Run browser, 32 ảnh + 24 log mới tại `evidence/s22-qa-2026-12-18-r3/`; kết quả chi tiết TR-S22-001 1.3 §13 | **PASS** — TR-S22-001 1.3 (AC 10 Pass; Flow 15 Pass / 0 Fail / 1 Blocked; TC 20 Pass / 0 Fail / 1 Blocked; 0 Critical/High mở, 1 Low Reopened) |
