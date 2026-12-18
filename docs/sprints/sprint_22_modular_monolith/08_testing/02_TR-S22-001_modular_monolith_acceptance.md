# [TR-S22-001] Báo cáo kiểm thử Sprint 22 — Modular Monolith

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S22-001 / Test Report / Sprint 22 — `sprint_22_modular_monolith` |
| Trạng thái / phiên bản / cập nhật | **PASS — QA verdict 1.3 sau retest vòng 3: `npm run sme:up` thật trên volume Postgres sạch (4/4 healthy, `sme:doctor` 13/13, Flyway 79 → `v12.12.0`, first-run READY 10/10) + xác nhận fix BUG-708/709/710/711/713 Verified/Done, BUG-704…707 không hồi quy; còn 1 Low Reopened (BUG-712 residual `workflow-screen-icon-13`), F-09/TC-S22-013 Blocked baseline BUG-186, QR valid Not Run browser; 0 Critical/High mở; AC-S22-01…10 10 Pass; QA không ký thay PM/khách hàng)** / 1.3 / 2026-12-18 (lịch sử 1.0 FAIL, 1.1 PASS, 1.2 FAIL giữ nguyên) |
| Owner / tester / reviewer | `sdlc-qa` (owner, tester) / `sdlc-qa` (chạy thật 2026-12-17: 1.0 + retest 1.1; 2026-12-18: retest vòng 2, thử nghiệm cụm SME 1.2 và retest vòng 3 trên volume sạch 1.3) / `sdlc-pm` (`REV-S22-001`) chưa review 1.3; khách hàng chưa ký |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2/3 (BUG-689…713) + script QA `scripts/qa/s22-retest2-*.mjs`, `scripts/qa/s22-retest3-*.mjs` (uncommitted; QA không commit/push); artifact kiểm vòng 3: cụm compose thật từ `npm run sme:up` (image `openerp/openerp-backend:sme-local` + `openerp/openerp-web:*` build từ working tree fix vòng 2/3, layer build web CACHED từ lần build clean trước), volume Postgres mới `openerp-pgdata` (volume QA 1.2 backup sang `openerp-pgdata-qa12-bak` trước khi xoá); QA không sửa code/frontend/config/migration |
| Môi trường | Windows 10 Pro, Git Bash, Node v24.15.0, Docker Desktop Engine 29.6.2, JDK 21; **cụm SME thật `docker compose` từ `npm run sme:up` (4 service `postgres-primary`, `redis`, `backend`, `web`) trên volume Postgres sạch — không còn QA fallback harness**: backend `openerp-backend` cổng `:8088`, web `openerp-web` cổng `:8080` (nginx same-origin proxy `/api/` → `backend:8080`), PostgreSQL 16 + Redis 7 thật; Playwright Chromium Desktop `1440×1000` + Mobile `390×844` (isMobile/hasTouch/DSF 3); F-13 permission-negative kiểm thêm trên backend SAAS tạm cô lập `openerp-s22-qa-saas` `:8089` + DB `openerp_qa_saas` (đã xoá/drop sau test) |
| Tenant / tài khoản / role | Tenant `QA S22 Demo` (`qa-s22-demo`, tenant id `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) tạo bằng first-run thật trên volume sạch (`POST /api/v1/setup/first-run` kèm header bootstrap secret), admin `qa-admin@example.com` role `TENANT_ADMIN` (mật khẩu local tạm chỉ ở `.tmp/`, không ghi docs/evidence); platform admin tạm nâng qua `admin-cli bootstrap` trong container + support session audited để thử F-05, đã dọn sạch (support session `REVOKED`, logout, `platform_super_admins=0`); user SaaS hạn chế role `QA_MODULE_VIEWER` chỉ `core:module:read` trong DB tạm đã drop; 10/10 module ACTIVE |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 22** — mọi retest/sửa UI cập nhật cùng file và tăng version, giữ lịch sử |
| Đọc trước / đọc tiếp | [TP-S22-001](./01_TP-S22-001_modular_monolith_test_plan.md), [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md), [TASK-697](../07_items/TASK-697_W10_monolith_tests_arch_static_qa_handoff.md), [TASK-699](../07_items/TASK-699_QA_test_plan_tr_canonical_evidence.md) / `REV-S22-001`, backlog bug `BUG-689…713`; **retest 1.1 xem §11; retest vòng 2 & cụm SME thật xem §12; retest vòng 3 (`sme:up` thật trên volume sạch, xác nhận BUG-708…713) xem §13 (hiện hành — verdict QA 1.3 PASS)** |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai.

> **Đọc nhanh bản 1.2 (lịch sử):** toàn bộ nội dung §1–§9 là **bản 1.0 (verdict FAIL)** được giữ nguyên làm lịch sử; §11 là **retest 1.1 (verdict PASS sau fix BUG-689…703)** cũng được giữ nguyên; kết quả **retest vòng 2 + chạy thật cụm SME (2026-12-18)** nằm tại **§12** (cuối file) — verdict QA 1.2: **FAIL** (0 Critical / 5 High Open: BUG-708, 709, 710, 711, 713; 1 Low Open: BUG-712; BUG-704/705/706/707 Verified/Done; AC-S22-07 Fail; Flow 11 Pass / 3 Fail / 2 Blocked; TC 16 Pass / 3 Fail / 2 Blocked). Thứ tự đọc §12: 12.1 Tóm tắt/verdict · 12.2 Baseline/môi trường/lệnh · 12.3 `npm run sme:up` thật & bug build/DB/readiness · 12.4 First-run/onboarding thật + 6 ảnh · 12.5 Smoke web/API same-origin · 12.6 NFR/backup-restore/doctor · 12.7 Retest BUG-704…707 + 10 ảnh · 12.8 F-05/F-13/F-09/QR + 5 ảnh · 12.9 Bug mới/cập nhật · 12.10 AC · 12.11 Flow · 12.12 TC · 12.13 Evidence index · 12.14 Giới hạn/rủi ro · 12.15 Sign-off 1.2.
> **Đọc nhanh bản 1.3 (hiện hành):** toàn bộ §1–§9 là **bản 1.0 (FAIL)** giữ nguyên lịch sử, §11 là **retest 1.1 (PASS)**, §12 là **retest vòng 2 & cụm SME (1.2, FAIL)** cũng giữ nguyên; kết quả **retest vòng 3 (2026-12-18)** nằm tại **§13** (cuối file) — verdict QA 1.3: **PASS** (0 Critical/High mở; BUG-708/709/710/711/713 Verified/Done; BUG-712 Reopened Low residual `workflow-screen-icon-13`; BUG-704…707 không hồi quy; F-05 Pass; F-13 permission-negative Pass; F-09 Blocked baseline BUG-186; AC-S22-01…10 10 Pass; Flow 15 Pass / 0 Fail / 1 Blocked; TC 20 Pass / 0 Fail / 1 Blocked; `npm run sme:up` thật trên volume sạch exit 0, 4/4 healthy, `sme:doctor` 13/13 PASS). Thứ tự đọc §13: 13.1 Tóm tắt & verdict · 13.2 Baseline/môi trường/lệnh · 13.3 Phase A (`sme:up` thật, first-run, smoke) · 13.4 NFR thực đo/cold-warm boot/backup→restore/DB snapshot · 13.5 Phase B (seed/API/browser, BUG-704…713) · 13.6 Phase C (F-05/BUG-713, F-13 permission-negative, F-09, QR) · 13.7 Bug cập nhật · 13.8 AC · 13.9 Flow · 13.10 TC · 13.11 Evidence index · 13.12 Giới hạn/rủi ro/hạ tầng cuối · 13.13 Kết luận & sign-off 1.3.

## 1. Tóm tắt và verdict

> **Ghi chú lịch sử:** mục này ghi verdict **1.0 — FAIL** (lần chạy đầu trên baseline W1–W10 trước fix round). Verdict 1.1 — PASS sau fix round BUG-689…703 ghi tại §11.1 (lịch sử). **Verdict hiện hành 1.2 — FAIL** sau retest vòng 2 & chạy thật cụm SME ghi tại **§12.1**; các bảng AC/TC/Flow cập nhật tại §12.10–§12.12 (giữ nguyên bảng 1.0/1.1 làm lịch sử).

**Verdict: FAIL.** QA đã chạy kiểm thử thật trên backend Quarkus modular monolith + web dist same-origin + PostgreSQL 16/Redis thật (không H2/mock DB), đủ flow Desktop `1440×1000` và Mobile `390×844`. Các mảng nền tảng monolith đạt: một artifact backend duy nhất boot sạch và phục vụ API của 10 module in-process, API plugin runtime cũ đã bị loại bỏ (404), một web dist tích hợp 10 bundle tĩnh same-origin, module registry + bật/tắt `tenant_modules` + audit hoạt động, RLS/schema thống nhất có bằng chứng test/DB, hạ tầng compose tối giản 4 service cấu hình hợp lệ.

Tuy nhiên **09 bug High đang Open** (BUG-689…697) làm hỏng các luồng nghiệp vụ chính: trang public form trắng trang do TypeError, form publish và workflow publish không lưu DB, cập nhật nhân viên báo thành công nhưng mất dữ liệu, cập nhật catalog item trả 500, 4 endpoint danh sách/cấu hình của Employee trả 500. Ngoài ra còn 05 Medium (params module_key + raw `{module}`, deep link manifest route not-found, URL inventory nhân đôi, touch target mobile <40px, thiếu stable ID ở org-structure/in-app-notification) và 01 Low (thiếu stable ID control theme/ngôn ngữ user menu). Còn **Medium/High mở** nên QA **không ký Pass/không đề xuất đóng Sprint**; chuyển PM giao owner fix và QA retest trong cùng TR này.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow / TC | 16 flow (F-01…F-16) / 21 TC (TC-S22-001…021) |
| Flow Pass / Fail / Blocked / Not Run | 6 / 6 / 4 / 0 |
| TC Pass / Fail / Blocked / Not Run | 10 / 7 / 4 / 0 |
| Critical / High mở | 0 / **9** (BUG-689…697) |
| Medium / Low mở | **5** / **1** (BUG-698…702 / BUG-703) |
| Baseline/build đã kiểm | HEAD `453e9017` + working tree W1–W10; backend jar + web dist W10; 79 migration → `v12.12.0`; boot 71.475s |
| Bằng chứng | 54 ảnh full-viewport nhúng trong TR + log sanitized `evidence/s22-qa-2026-12-17/` + log W10 `evidence/w10-*.log` |

Kết quả script thật: API surface/seed flow 47 Pass / 2 Fail / 7 Info; module admin Desktop+Mobile 26 Pass / 2 Fail (28 bước); module UI + public form + i18n/theme 30 Pass / 6 Fail (36 bước). Không có PASS khống: mọi Fail/Blocked đều có log/ảnh/DB đối chứng và bug file tương ứng.

## 2. Phạm vi và truy vết AC

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng chính |
| :--- | :--- | :--- | :--- | :--- |
| AC-S22-01 | F-01 Monolith boot + API 10 module cùng JVM + compose 4 service | TC-S22-001, 002, 010, 018 | **Pass** | `qa-api-surface-and-flows.log` A-01/A-05/A-07/A-14; `qa-static-and-infra.log`; F-06 10 bundle 200; BUG-689…697 là lỗi nghiệp vụ module không phải lỗi 1 artifact |
| AC-S22-02 | F-01/F-15 Bỏ gRPC/Kafka/plugin runtime/lifecycle cũ | TC-S22-002, 010, 018, 019 | **Pass** | Legacy 4 endpoint 404; static scan còn 1 comment nginx; W10 arch 5/5 + static log; compose default đúng 4 service |
| AC-S22-03 | F-15/F-16 Schema thống nhất `public` + `tenant_id` + RLS + migration | TC-S22-020 | **Pass** | DB read-only: 121/154 bảng public RLS enabled+forced, `openerp_app` NOSUPERUSER/NOBYPASSRLS; W10 logs UnifiedSchemaRlsTest 11/11, RlsTenantIsolationTest 5/5, TenantRlsCoverageTest 5/5, LegacySchemaMigratorTest 19/19 (QA không rerun full suite) |
| AC-S22-04 | F-02/F-03/F-05/F-13 ModuleRegistry, toggle tenant, dependency, permission, audit, UI admin | TC-S22-002…009, 017 | **Fail** | Core registry 10 module, toggle inventory persisted, audit DB, 409 chặn đúng, 403 đúng mã; **nhưng** params API dùng `module_key` thay `module` + UI 409 hiện raw `{module}` (BUG-698); phần permission user âm tính chưa chạy được (Blocked) |
| AC-S22-05 | F-02…F-07/F-10/F-11/F-16 Một web app 10 module UI, bundle tĩnh, deep link, i18n, stable ID, data-view, Desktop+Mobile, overflow=0, touch≥40, 0 console.error | TC-S22-003…011, 014, 017, 021 | **Fail** | 10 bundle Desktop 200, 9/10 mobile (form desktop-only theo CONF §4), 0 request plugin runtime, app console 0 ở module admin/modules (trừ public form); **Fail do** BUG-689 (public form trắng), BUG-698 (placeholder), BUG-699 (deep link 2 module), BUG-700 (URL inventory nhân đôi), BUG-701 (touch <40px), BUG-702/BUG-703 (thiếu stable ID) |
| AC-S22-06 | F-03, F-06…F-12, F-16 Giữ đủ nghiệp vụ 10 module, không hồi quy | TC-S22-007, 010…016, 021 | **Fail** | Pass: inventory warehouse/SKU UI+API, doctpl template/render/signed download/verify-invalid, org branch/department, catalog create/list, notification, office document metadata; **Fail**: BUG-689/690 (form), BUG-691 (workflow), BUG-692 (employee update mất dữ liệu), BUG-693 (catalog update 500), BUG-694…697 (employee API 500); attendance punch Blocked do baseline BUG-186 |
| AC-S22-07 | F-14 Hạ tầng SME tối giản 4 container, health, startup, backup/restore, RAM | TC-S22-001, 018 | **Blocked** | `docker compose config` 4 service, limits tổng 3.375 GB static, extras profiles/kustomize/sme help pass; **chưa chạy** `sme:up`, healthy 4/4, backup/restore, đo RAM do xung đột container nền; boot 71.475s > mục tiêu đề xuất ≤60s |
| AC-S22-08 | F-15 Tài liệu/quy chuẩn đồng bộ, check-docs | TC-S22-019 (và W-DOC ngoài write scope QA) | **Pass** | `check-docs` Sprint 22 PASS `errors: []`; docs/rules/guides W-DOC hiện diện; QA chỉ kiểm tra tính hợp lệ/liên kết, không review thay PM/Architect |
| AC-S22-09 | F-15/F-16 An toàn & chất lượng, backend test thật, không `.spec.ts`, E2E Desktop/Mobile, 0 Critical/High mở | TC-S22-004…021 | **Fail** | W10 backend 298 PASS/4 skipped, plugin 195 PASS; 0 `.spec.ts`; 1 TR canonical; **nhưng 9 High mở** + touch target/stable ID fail → chưa đạt 0 Critical/High mở |
| AC-S22-10 | F-15 Ràng buộc thực hiện: không revert Sprint 13, không commit/push, check-docs Pass, đúng write scope | TC-S22-019 | **Pass** | HEAD vẫn `453e9017`, không commit/push/merge/tag/PR; QA chỉ ghi `08_testing/**`, bug files `07_items/BUG-689…703`, scripts QA; không sửa `V12*.sql`/code/frontend/config |

### Ma trận TC → kết quả

| TC | Flow | AC | Kết quả | Ghi chú / bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| TC-S22-001 | F-01 | AC-S22-01, 02, 07 | **Pass** | Boot jar DB sạch 79 migration, 71.475s; `/q/health/ready` 200 UP (DB default/read + Redis PONG); log `qa-api-surface-and-flows.log` A-01/A-02; ghi nhận D-S22-PM-02 (log Hibernate metadata ERROR) không chặn readiness |
| TC-S22-002 | F-01 | AC-S22-01, 02, 04 | **Pass** | No-auth `/api/v1/modules` 401; 4 legacy endpoint 404; token admin `/api/v1/modules`, `/tenant/modules`, `/modules/ui-manifest` 200, 10 module ACTIVE, manifest 1.0; token tenant gọi `/platform/modules` 403 `PLATFORM_ACCESS_DENIED` |
| TC-S22-003 | F-02 | AC-S22-04, 05 | **Pass** | UI `/login` đăng nhập TENANT_ADMIN, dashboard, menu Modules điều hướng `/settings/modules`; 2 ảnh F-02 |
| TC-S22-004 | F-03 | AC-S22-04, 05, 09 | **Pass** | 10 module rows i18n; search `q`, filter status/platform, sort, page size, ẩn/hiện cột `cols`, thứ tự cột `colOrder`, F5/Back/Forward; help tooltip; 0 raw key; ảnh f03-* |
| TC-S22-005 | F-03/F-04 | AC-S22-04, 05 | **Pass** | Context menu Right-click đủ 5 item + copy/refresh; drawer detail `?drawer=detail&module=...`; drawer toggle `?drawer=toggle&module=...`; Escape đóng drawer và xóa query; Mobile bottom-sheet/detail/toggle drawer; ảnh f03/f04 |
| TC-S22-006 | F-03 | AC-S22-04 | **Fail** | 409 `MODULE_DEPENDENCY_CONFLICT` chặn đúng, trạng thái org-structure không đổi, API 409 + DB ACTIVE; **nhưng** UI hiện raw placeholder `{module}` và API trả `params.module_key` thay vì `params.module` — **BUG-698** (2/28 bước Fail) |
| TC-S22-007 | F-03/F-13 | AC-S22-04, 05, 06 | **Fail** | Tắt inventory 200 → DB INACTIVE source TENANT_ADMIN row_version 5, audit MODULE_DISABLE tăng, UI badge TẠM DỪNG, menu ẩn, route disabled i18n, API 403 `MODULE_DISABLED_FOR_TENANT`; bật lại 200, audit MODULE_ENABLE tăng, menu trở lại không reload. **Fail tiêu chí params.module** vì thực tế `params.module_key` (**BUG-698**; phần chức năng Pass) |
| TC-S22-008 | F-04 | AC-S22-04, 05 | **Pass** | Mobile module admin `scrollWidth ≤ innerWidth` (overflow 0), control chính ≥40px, filters drawer, bottom-sheet item 40px sau animation, drawer không tràn; ảnh f04-* |
| TC-S22-009 | F-05 | AC-S22-01, 04 | **Blocked** | Negative API 403 `PLATFORM_ACCESS_DENIED` Pass; DB `platform_super_admins=0` (SINGLE_COMPANY); UI `/platform/modules` redirect `/dashboard` (ảnh f05); không có tài khoản platform để chạy UI list/detail/tenant switch → UI Not Run, ghi Blocked |
| TC-S22-010 | F-06 | AC-S22-01, 02, 05 | **Fail** | 10/10 module screen Desktop render, bundle 200, 0 app console, 0 plugin runtime; Mobile 9/10 render (form desktop-only theo CONF §4), overflow 0; **Fail**: Employee screen 5 lỗi HTTP (BUG-694…697), deep link manifest BUG-699, URL inventory nhân đôi BUG-700, touch <40px BUG-701, thiếu stable ID BUG-702 |
| TC-S22-011 | F-07 | AC-S22-05, 06, 09 | **Fail** | Public HTML 200 có `/modules/form/main.js` + `/api/v1/public/session/form`, không `plugin_token`; session 200 scope form slug; scope mismatch 403; **Fail**: form publish không persisted (BUG-690) + trang public form trắng TypeError (BUG-689), không submit được Desktop/Mobile |
| TC-S22-012 | F-08 | AC-S22-06, 09 | **Fail** | Tạo workflow definition + trigger pass; **Fail**: publish 200 nhưng `status=DRAFT` (BUG-691), form publish không lưu (BUG-690) nên không submit form/không trigger; `module_outbox_events=0`; W10 unit/integration outbox tests pass là bằng chứng bổ trợ, không thay E2E |
| TC-S22-013 | F-09 | AC-S22-06, 09 | **Blocked** | Org branch/department, employee assignment, kiosk device tạo qua API; org screen hiển thị QA-S22-BR/QA-S22-DEPT; kiosk public session 200 (scope device, TTL 900), employees 200 nhưng `items=0` do `plg_attendance_employee_refs` 0 dòng (baseline BUG-186, không có sync job trong scope); token sai scope 403, sai device token 401; admin attendance endpoints 200. Không thể chạy punch E2E → Blocked |
| TC-S22-014 | F-10 | AC-S22-05, 06 | **Pass** | Seed warehouse QA-S22-WH + SKU QA-S22-SKU qua API 201; UI Desktop/Mobile hiển thị đúng; network gọi trực tiếp `/api/v1/inventory/...`, 0 plugin runtime, app console 0; ghi nhận URL nhân đôi **BUG-700** (theo dõi riêng ở F-06); receipt đơn giản không chạy (ngoài phần bắt buộc) |
| TC-S22-015 | F-11 | AC-S22-06 | **Pass** | Tạo template QA_S22_TEMPLATE + version, publish (relax SoD qua API chính thức rồi restore ENFORCED), render snapshot 201 `DOCTPL_OUTPUT_RENDERED`, signed download 200 2493 bytes `Cache-Control: private, no-store` + `X-Content-Type-Options: nosniff`; public verify token sai 404 `DOCTPL_QR_TOKEN_INVALID`; UI outputs tab render. Giới hạn: token QR `dtv1` hợp lệ không được API/HTML phơi ra (G-06); path valid-token chỉ có test W10 `PublicSurfaceGapIntegrationTest` |
| TC-S22-016 | F-12 | AC-S22-06 | **Fail** | Catalog type/item create+list API pass, UI hiển thị; org branch/dept pass; notification tạo/list pass (3 chưa đọc); office doc metadata tạo/list pass, editor mở; employee list pass; **Fail**: catalog update 500 (BUG-693), employee update không persisted (BUG-692), employee screen 5 API lỗi (BUG-694…697), thiếu stable ID/touch targets (BUG-701/702) |
| TC-S22-017 | F-13 | AC-S22-04, 09 | **Blocked** | Phần disabled state Pass (route `#module-screen-disabled` i18n, menu ẩn, API 403, audit DB; bật lại phục hồi không reload); phần tạo user không có `core:module:manage` Not Run: trong scope QA không có API mời/tạo user tenant khả dụng và SINGLE_COMPANY chỉ có admin; không tự SQL write đổi role; W10 permission seed 96 + backend permission tests là bằng chứng bổ trợ → Blocked |
| TC-S22-018 | F-14 | AC-S22-01, 02, 07, 10 | **Blocked** | `docker compose config -q` exit 0, `--services` đúng 4 (`postgres-primary`, `redis`, `backend`, `web`), limits tổng 3.375 GB; extras profiles/services hợp lệ; `kubectl kustomize` base + 3 overlay exit 0; 8 script `scripts/sme/*.mjs --help` exit 0. **Not Run**: `sme:up`/healthy 4/4, backup/restore drill, đo RAM do không được dừng/đụng `openerp-postgres-primary`/`openerp-redis`; boot thật 71.475s > mục tiêu ≤60s |
| TC-S22-019 | F-15 | AC-S22-02, 08, 09, 10 | **Pass** | 0 `.spec.ts`; static scan 1 match comment nginx (W10 log 3 ngoại lệ); W10 logs đủ 298/195/5/5 web-build; `check-docs` PASS `errors: []`; không secret/token thật trong docs/evidence; HEAD không đổi |
| TC-S22-020 | F-15/F-16 | AC-S22-03, 09 | **Pass** | DB read-only: 121/154 bảng public RLS enabled+forced, `openerp_app` NOSUPERUSER NOBYPASSRLS, TenantRegistry/126 entity/13 module, legacy schema chỉ còn `tenant_00000000_catalog` (V5 lịch sử, không runtime); đối chiếu W10 logs RLS/migrator; QA không rerun full suite |
| TC-S22-021 | F-16 | AC-S22-05, 09 | **Fail** | EN i18n qua `#auth-login-language` hiển thị “Module management” (ảnh f16-login-en/f16-module-admin-en); theme tối áp dụng `html.dark ion-palette-dark` (ảnh f16-module-admin-dark); Escape đóng drawer xóa query; zero-emoji không thấy vi phạm trong màn hình kiểm. **Fail**: UI 409 còn raw `{module}` (BUG-698), control theme/ngôn ngữ user menu thiếu stable ID (BUG-703), module UI thiếu stable ID (BUG-702) |

## 3. Môi trường, baseline và dữ liệu

- **Baseline:** Branch `feat/sprint-13-plugin-inventory`, HEAD `453e90176b66d566a49a81dc422701544fd0111a`, working tree có 1070 mục thay đổi chưa commit (Sprint 13 + Sprint 22 W1–W10). QA không commit/push/merge/tag/PR; không sửa code sản phẩm, frontend, config, migration (`V12*.sql`), tài liệu ngoài `08_testing/**` và bug files; giữ nguyên thay đổi Sprint 13.
- **Artifact:** `src/backend/target/quarkus-app/quarkus-run.jar` (một artifact chứa Core + 10 module, W10/dev build — QA không build lại backend); web dist `src/frontend/web/dist/web/browser` + 10 bundle `dist/modules/<key>/main.js` (W10 `build-web-sme` log `w10-web-build.log`, EXIT=0, 10 module bundle 271.9 kB–2.73 MB).
- **Hạ tầng thật:** PostgreSQL 16 container `openerp-postgres-primary` (5432) DB sạch `openerp_qa_s22` owner `openerp`, Flyway 79 migration → `v12.12.0`; Redis container `openerp-redis` (6379); backend chạy local `java -Dquarkus.profile=dev -jar src/backend/target/quarkus-app/quarkus-run.jar` port `8090` với env trỏ DB/Redis thật; web serve same-origin bằng container tạm `nginx:1.27-alpine` (`openerp-qa-s22-web`, `4200:8080`, mount web dist, proxy `/api` → `host.docker.internal:8090`). Không dùng H2/in-memory mock DB; không bật Kafka/MongoDB/MinIO/read-replica.
- **Tenant / tài khoản:** `QA S22 Demo` (slug `qa-s22-demo`, tenant id `01f004bb-7347-4244-bb34-0b2e96beca07`) tạo bằng `POST /api/v1/setup/first-run` (SINGLE_COMPANY); admin `qa-admin@example.com` role `TENANT_ADMIN`; mật khẩu/bootstrap secret local tạm lưu ngoài repo docs/evidence (`.tmp/qa-s22-creds.json`, không copy). `platform_super_admins=0`.
- **Dữ liệu seed (chỉ qua API chính thức, không SQL business write):**
  - Org: branch `QA-S22-BR`, department `QA-S22-DEPT`; Employee `S22EMP001` (`Nguyễn Văn QA S22`, email `qa-s22-emp@example.com`, phone `0911111111`), assignment chính branch/department job title `Chuyên viên QA S22`.
  - Attendance: kiosk device `KIOSK-S22-01` (token xoay vòng), public kiosk session lấy qua `POST /api/v1/public/session/kiosk`.
  - Inventory: warehouse `QA-S22-WH` (Kho QA S22), SKU `QA-S22-SKU`.
  - Catalog: type `QA_S22_TYPE`, item `QA-S22-ITEM-01` (id `684e6d23-2906-4b9e-91cf-7504235a5750`).
  - Form: `qa-s22-form` (id `360af3c3-87e9-4eea-accc-d4f57b76a813`, slug `qa-s22-form`), public session scope `form`/slug.
  - Workflow: definition `qa-s22-form-flow` (id `adbb1b0e-b3ec-4394-8a93-0f0a2209a0b2`), trigger `form.response.submitted`.
  - Document-template: template `QA_S22_TEMPLATE` (version `cf75c00a-a932-463f-852e-3b5bd7785a55`, publish qua submit/approve với SoD relax rồi restore `ENFORCED`), render output snapshot `4f7abba2-e6e3-4e10-a507-ae5f04f984d4`, signed download 2493 bytes, doctpl record `428d5fa9-437a-4e21-b5c5-6d79092dee5a`.
  - Notification: thông báo `Thông báo QA S22` cho admin (3 chưa đọc); Office: document metadata `qa-s22.docx` (WORD) tạo qua API.
- **Công cụ / script QA:** Playwright Chromium headless (`e2e/node_modules/playwright`); script `scripts/qa/s22-api-seed.mjs`, `s22-browser-moduleadmin.mjs`, `s22-browser-modules.mjs`, `s22-bug-evidence.mjs`, `s22-qa-lib.mjs` (không chứa secret; đọc credential local từ `.tmp/qa-s22-creds.json`). Selector chính dùng `#id` theo UI/UX Standards §8; phần thiếu `#id` được ghi bug (BUG-702/703). Ảnh full-viewport lưu `evidence/s22-qa-2026-12-17/` và nhúng toàn bộ trong TR này.
- **Theo dõi console/network:** `console.error` của ứng dụng, `pageerror`, `requestfailed`, request `/api/v1/plugins/*`/`plugin_token` và bundle `/modules/<key>/main.js` được ghi theo từng flow; log mạng Chrome dạng “Failed to load resource: <4xx>” cho negative path dự kiến (409 dependency, 401/403 public, 404 form/doctpl) được tách riêng `consoleNetworkLogs` theo tiền lệ TR-S13-001; các HTTP 500 của Employee/Catalog là lỗi thật và được ghi bug.
- **Giới hạn môi trường:** không có tài khoản platform super admin (SINGLE_COMPANY) → UI platform Not Run; không có API mời/tạo user tenant trong scope QA → permission-negative user Not Run; `plg_attendance_employee_refs` có 0 dòng và không có sync job (baseline BUG-186) → punch E2E Blocked; token QR `dtv1` hợp lệ không được API/HTML phơi ra; Form builder screen desktop-only theo `plugin.json`/CONF §4 (Mobile chỉ public fill); không chạy `sme:up` để tránh xung đột container nền; không đo RAM thật.

### Lệnh đã chạy / chưa chạy

| Hạng mục | Lệnh / cách làm | Trạng thái | Kết quả thật |
| :--- | :--- | :--- | :--- |
| Reset DB QA | `DROP/CREATE DATABASE openerp_qa_s22 OWNER openerp` (docker psql, chỉ 1 lần trước seed) | Đã chạy | DB sạch, Flyway 79 migration → v12.12.0 |
| Boot backend | `java -Dquarkus.profile=dev -jar src/backend/target/quarkus-app/quarkus-run.jar` (port 8090, env DB/Redis QA) | Đã chạy | Boot 71.475s; `/q/health/ready` 200 UP; log `.tmp/qa-s22-backend.log` |
| Web same-origin | nginx tạm `openerp-qa-s22-web` `:4200` → dist + proxy `/api` | Đã chạy | `GET /` 200; `/modules/inventory/main.js` 200; `/api` proxy 200 |
| API surface + seed + flow API | `node scripts/qa/s22-api-seed.mjs` | Đã chạy | 47 Pass / 2 Fail / 7 Info; log `evidence/s22-qa-2026-12-17/qa-api-surface-and-flows.log` |
| Browser module admin Desktop+Mobile | `node scripts/qa/s22-browser-moduleadmin.mjs` | Đã chạy | 26 Pass / 2 Fail (28 bước); 22 ảnh f02/f03/f04 |
| Browser module UIs + public form + i18n/theme | `node scripts/qa/s22-browser-modules.mjs` | Đã chạy | 30 Pass / 6 Fail (36 bước); ảnh f05/f06/f07/f10/f11/f16 |
| Reproduce bug + log đối chứng | `node scripts/qa/s22-bug-evidence.mjs` | Đã chạy | 15 bug repro + DB snapshot sanitized (không token/mật khẩu) |
| Compose / Kustomize / SME help | `docker compose config -q`, `docker compose config --services`, `docker compose -f docker-compose.extras.yml config --profiles`, `kubectl kustomize deployments/k8s/{base,overlays/*}`, `node scripts/sme/*.mjs --help` | Đã chạy | Tất cả exit 0; default đúng 4 service; base 187 dòng, staging 192, production 192, scale21r 300 |
| Full backend tests | `mvn -o -f src/backend/pom.xml test` trên DB sạch | **Không rerun** bởi QA | Dùng log W10 `w10-backend-tests.log` (298 PASS/4 skipped, BUILD SUCCESS, 17:36) |
| Full plugin tests | `mvn -o -f plugins/pom.xml test` | **Không rerun** bởi QA | Dùng log W10 `w10-plugins-tests.log` (195 PASS, BUILD SUCCESS) |
| Build web | `node scripts/build-web-sme.mjs` | **Không rerun** bởi QA | Dùng log W10 `w10-web-build.log` (EXIT=0, 10 bundle) |
| SME 1 lệnh / healthy 4/4 | `npm run sme:up`, `sme:doctor`, `sme:status` (thực stack) | **Không chạy** | Xung đột container/port `openerp-postgres-primary`, `openerp-redis` đang chạy và lệnh cấm dừng chúng → Blocked; chỉ chạy `--help` cho 8 script SME |
| Backup/restore drill | `node scripts/sme/backup.mjs` / `restore.mjs` | **Không chạy** | Nằm trong hạng mục 1 lệnh/stack SME chưa chạy; ghi Blocked, không báo Pass |
| Đo RAM | `docker stats` trên stack `sme:up` | **Không chạy** | Chỉ ghi static limit compose tổng 3.375 GB; không đo RSS thật |
| Platform UI / tenant module switch | `/platform/modules`, `/platform/tenants/:id` | **Không chạy UI** | Không có platform super admin; chỉ chạy negative API 403 + redirect dashboard |
| Tạo user không có `core:module:manage` | API IAM tạo user/invite | **Không chạy** | Không có API mời/tạo user tenant trong scope; không tự SQL write |
| `check-docs` | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | Đã chạy | PASS, `errors: []` (xem §6) |

## 4. Kiểm thử theo luồng sử dụng

### F-01 — Khởi động monolith, API surface mới và loại bỏ plugin runtime

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Hệ thống/vận hành + TENANT_ADMIN / xác nhận một backend artifact phục vụ 10 module, API mới hoạt động, API/plugin runtime cũ đã bị loại bỏ |
| Tiền điều kiện | DB sạch `openerp_qa_s22`, PostgreSQL + Redis thật chạy; jar backend và web dist đã build từ W10 |
| AC liên quan | AC-S22-01, AC-S22-02, AC-S22-07 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Boot `quarkus-run.jar` trên DB sạch, chờ `/q/health/ready` | Ready 200, DB + Redis UP, ghi thời gian boot | Boot 71.475s; Flyway 79 migration → v12.12.0; health 200 `UP` (Database default/read UP, Redis PONG); log có D-S22-PM-02 (Hibernate metadata ERROR) không chặn readiness | Pass |
| 2 | `GET /api/v1/modules` không token | 401 `UNAUTHORIZED` | 401 `UNAUTHORIZED` | Pass |
| 3 | Gọi 4 endpoint legacy: `/api/v1/plugins/runtime/inventory/api/v1/inventory/warehouses`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/public-session` | Không còn 200 (404/401/405) | Cả 4 trả 404 `NOT_FOUND` | Pass |
| 4 | Token TENANT_ADMIN gọi `/api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/modules/ui-manifest` | 200; 10 module ACTIVE; manifest contract 1.0; entry `/modules/<key>/main.js` không token | 200; 10 module ACTIVE + dependents/can_disable; manifest 1.0 12 screens (10 module, inventory có `/m`, catalog platform path), không `plugin_token`; employee `?isolation=shadow` | Pass |
| 5 | Token tenant gọi `/api/v1/platform/modules` | 403 `PLATFORM_ACCESS_DENIED` | 403 `PLATFORM_ACCESS_DENIED`; DB `platform_super_admins=0` | Pass |
| 6 | Kiểm DB metadata read-only: schema public/legacy, RLS, role app, Entity Registry, `tenant_modules`; đối chiếu W10 logs | Không còn schema tenant runtime; bảng tenant RLS enabled+forced; app role không bypass; 10 module ACTIVE; test W10 Pass | 154 bảng public base, 121 RLS enabled + 121 forced; `openerp_app` NOSUPERUSER/NOBYPASSRLS; legacy chỉ còn `tenant_00000000_catalog` (V5 lịch sử, không runtime); Entity Registry 126 dòng/13 module_key; `tenant_modules` 10 ACTIVE; W10 backend 298 PASS/4 skipped (RLS/migrator/arch tests Pass) | Pass |

**Bằng chứng:** log `qa-api-surface-and-flows.log` (A-01…A-14), `qa-db-readonly-snapshot.log`, `qa-static-and-infra.log`, W10 logs (`w10-backend-tests.log`, `w10-plugins-tests.log`, `w10-web-build.log`, `w10-boot-smoke.log`). Ghi chú NFR: boot 71.475s cao hơn mục tiêu đề xuất ≤60s (W10 91.862s) — ghi rủi ro, không tự sửa.

### F-02 — First-run/đăng nhập UI → dashboard → menu Modules

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / đăng nhập web app và vào màn hình quản trị phân hệ |
| Tiền điều kiện | Tenant QA đã setup, admin `qa-admin@example.com`, web dist `:4200` |
| AC liên quan | AC-S22-04, AC-S22-05 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/login` Desktop `1440×1000` | Form đăng nhập render, có `#auth-login-email`/`#auth-login-password`/`#auth-login-submit`, 0 app console error | Render đúng, đăng nhập thành công | Pass |
| 2 | Sau đăng nhập | Chuyển `/dashboard`, hiển thị tenant/role/user, menu Settings có mục “Quản lý phân hệ” | `/dashboard`, badge TENANT_ADMIN, tenant QA S22 Demo; menu item mở `/settings/modules` | Pass |

**Bằng chứng**

![Hình 1 — F-02 — Trang đăng nhập Desktop](evidence/s22-qa-2026-12-17/f02-login-page-desktop.png)

*Hình 1 — F-02 — Trang đăng nhập Desktop (i18n tiếng Việt, selector `#id` ổn định).*

![Hình 2 — F-02 — Dashboard sau đăng nhập Desktop](evidence/s22-qa-2026-12-17/f02-dashboard-desktop.png)

*Hình 2 — F-02 — Dashboard sau đăng nhập TENANT_ADMIN Desktop.*

### F-03 — Module admin Desktop: danh sách 10 module, Data View, URL state, context menu, drawer, 409 dependency, toggle inventory

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / quản trị vòng đời 10 phân hệ: xem/lọc/sắp xếp/tùy chỉnh cột, xem chi tiết, tắt an toàn theo phụ thuộc, tắt/bật leaf module và kiểm audit/API/UI |
| Tiền điều kiện | 10 module ACTIVE; inventory không có dependents; org-structure có dependents workflow/employee/attendance/document-template |
| AC liên quan | AC-S22-04, AC-S22-05, AC-S22-09 |
| Kết quả | **Fail** — 26/28 bước Pass; 2 bước Fail do **BUG-698** (raw placeholder `{module}` + `params.module_key`). Các chức năng chính (list/filter/sort/columns/URL/F5/context menu/drawer/toggle/audit/menu) Pass |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/modules` | 10 dòng module, tên/mô tả i18n, không raw key; help tooltip | 10 dòng (in-app-notification, form, office-webapp, org-structure, workflow, attendance, employee, document-template, catalog, inventory); tooltip help đúng | Pass |
| 2 | Search `q`, filter status/platform, sort, page size | State đồng bộ URL; lọc/sort đúng; empty state i18n | `q=inventory`, status INACTIVE rỗng, platform=mobile, sort module asc/desc, size=10; URL sync | Pass |
| 3 | Ẩn/hiện cột, đổi thứ tự cột `colOrder`, F5, Back/Forward | Cột và state khôi phục đúng; F5/Back/Forward giữ filter/sort/cols/colOrder/page | `colOrder=status,module,...`, header đổi đúng; sau F5 và Back/Forward state khôi phục | Pass |
| 4 | Chuột phải dòng module | Context menu đủ 5 item (Bật/Tắt/Chi tiết/Sao chép/Tải lại), copy key, refresh, mở drawer detail | Đủ 5 item `#module-admin-context-menu-*`; copy toast “Đã sao chép mã phân hệ inventory.”; refresh OK; drawer detail hiển thị | Pass |
| 5 | Drawer detail `?drawer=detail&module=...`, Escape/close | Drawer route-driven, Escape đóng, URL về list | Mở đúng, Escape đóng drawer và xóa query (kiểm thêm ở F-16) | Pass |
| 6 | Tắt org-structure qua drawer toggle | 409 `MODULE_DEPENDENCY_CONFLICT`; UI thông báo i18n đầy đủ tên module; trạng thái không đổi | API 409 đúng mã, `params.module_key="org-structure"`, `dependents=[workflow,employee,attendance,document-template]`; module vẫn ACTIVE. **UI hiện raw placeholder**: “Không thể tắt phân hệ {module}: đang được phân hệ Quy trình, Nhân sự, Chấm công, Mẫu tài liệu sử dụng.”; API không có `params.module` | **Fail** (BUG-698) |
| 7 | Tắt inventory qua drawer xác nhận | Toast i18n, badge TẠM DỪNG; DB `tenant_modules` INACTIVE source TENANT_ADMIN + audit; API inventory 403 `MODULE_DISABLED_FOR_TENANT`; menu ẩn; route disabled i18n | Tắt thành công; DB INACTIVE row_version 5 source TENANT_ADMIN, audit MODULE_DISABLE tăng; badge TẠM DỪNG; menu ẩn; route `/settings/apps/inventory` hiển thị “Phân hệ này đang tắt cho doanh nghiệp của bạn...”; API 403 `MODULE_DISABLED_FOR_TENANT` nhưng `params={"module_key":"inventory"}` + `errors[0].params.module_key` (thiếu `params.module`) | **Fail** (BUG-698; phần chức năng Pass) |
| 8 | Bật lại inventory | API 200, DB ACTIVE, audit MODULE_ENABLE, menu trở lại, route phục hồi | API 200; DB ACTIVE row_version 6; audit MODULE_ENABLE tăng; badge ĐANG HOẠT ĐỘNG; menu trở lại không cần reload; API list 200 | Pass |
| 9 | Console/network Desktop F-02/F-03 | 0 app console.error/pageerror/plugin runtime | 0 app console.error/pageerror; 1 Chrome network log 409 dự kiến (negative); 0 plugin runtime | Pass |

**Bằng chứng**

![Hình 3 — F-03 — Danh sách 10 phân hệ ACTIVE Desktop](evidence/s22-qa-2026-12-17/f03-module-admin-list-desktop.png)

*Hình 3 — F-03 — Danh sách 10 phân hệ ACTIVE trên Desktop (Data View, i18n tiếng Việt).*

![Hình 4 — F-03 — Lọc tìm kiếm phân hệ Desktop](evidence/s22-qa-2026-12-17/f03-search-filter-desktop.png)

*Hình 4 — F-03 — Lọc/tìm kiếm phân hệ inventory, trạng thái đồng bộ URL.*

![Hình 5 — F-03 — Bộ lọc INACTIVE rỗng Desktop](evidence/s22-qa-2026-12-17/f03-filter-inactive-empty-desktop.png)

*Hình 5 — F-03 — Bộ lọc trạng thái INACTIVE cho kết quả rỗng (empty state).*

![Hình 6 — F-03 — Sắp xếp giảm dần Desktop](evidence/s22-qa-2026-12-17/f03-sort-desc-desktop.png)

*Hình 6 — F-03 — Sắp xếp danh sách phân hệ giảm dần.*

![Hình 7 — F-03 — Panel cột Desktop](evidence/s22-qa-2026-12-17/f03-columns-panel-desktop.png)

*Hình 7 — F-03 — Panel tùy chỉnh ẩn/hiện và thứ tự cột.*

![Hình 8 — F-03 — URL state sau F5 Desktop](evidence/s22-qa-2026-12-17/f03-url-state-f5-desktop.png)

*Hình 8 — F-03 — URL state (filter/sort/cols/colOrder/page) giữ nguyên sau F5.*

![Hình 9 — F-03 — Context menu Desktop](evidence/s22-qa-2026-12-17/f03-context-menu-desktop.png)

*Hình 9 — F-03 — Context menu chuột phải trên dòng phân hệ (Bật/Tắt/Chi tiết/Sao chép/Tải lại).*

![Hình 10 — F-03 — Drawer chi tiết Desktop](evidence/s22-qa-2026-12-17/f03-detail-drawer-desktop.png)

*Hình 10 — F-03 — Drawer chi tiết phân hệ Desktop mở bằng route `?drawer=detail`.*

![Hình 11 — F-03 — Lỗi 409 dependency Desktop](evidence/s22-qa-2026-12-17/f03-dependency-409-desktop.png)

*Hình 11 — F-03 — Lỗi 409 phụ thuộc khi tắt org-structure — thông báo còn placeholder `{module}` (BUG-698).*

![Hình 12 — F-03 — Drawer xác nhận tắt inventory Desktop](evidence/s22-qa-2026-12-17/f03-toggle-drawer-desktop.png)

*Hình 12 — F-03 — Drawer xác nhận tắt phân hệ inventory.*

![Hình 13 — F-03 — Inventory đã tắt trên danh sách Desktop](evidence/s22-qa-2026-12-17/f03-inventory-disabled-list-desktop.png)

*Hình 13 — F-03 — Danh sách sau khi tắt inventory (badge TẠM DỪNG).*

![Hình 14 — F-03 — Menu inventory ẩn Desktop](evidence/s22-qa-2026-12-17/f03-menu-inventory-hidden-desktop.png)

*Hình 14 — F-03 — Menu phân hệ inventory ẩn sau khi tắt.*

![Hình 15 — F-03 — Route module disabled Desktop](evidence/s22-qa-2026-12-17/f03-module-disabled-route-desktop.png)

*Hình 15 — F-03 — Route module inventory bị tắt hiển thị trạng thái disabled i18n.*

![Hình 16 — F-03 — Inventory bật lại Desktop](evidence/s22-qa-2026-12-17/f03-inventory-reenabled-list-desktop.png)

*Hình 16 — F-03 — Danh sách sau khi bật lại inventory (ĐANG HOẠT ĐỘNG).*

![Hình 17 — F-03 — Menu inventory trở lại Desktop](evidence/s22-qa-2026-12-17/f03-menu-inventory-restored-desktop.png)

*Hình 17 — F-03 — Menu inventory trở lại sau khi bật lại (không cần reload).*

### F-04 — Module admin Mobile 390×844

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN trên Mobile / quản trị module với overflow ngang 0, touch target ≥40px, drawer/bottom-sheet route-driven |
| Tiền điều kiện | Viewport Mobile `390×844` (isMobile/hasTouch/DSF 3); cùng dữ liệu F-03 |
| AC liên quan | AC-S22-04, AC-S22-05 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/modules` Mobile | 10 dòng, `scrollWidth ≤ innerWidth` | 10 dòng; overflowPx=0 (innerWidth/doc/body 390) | Pass |
| 2 | Đo touch target control chính (toolbar, refresh, toggle, row menu, pagination) | Tất cả ≥40px | toolbar 82×40, refresh 61×40, toggle 40×40, row menu 40×40, prev 45×40, next 40×40 | Pass |
| 3 | Mở filters drawer route state, áp bộ lọc | Drawer mở, URL state giữ, overflow 0 | Đạt; overflow 0 | Pass |
| 4 | Mở bottom-sheet context menu từ row action | Item ≥40px; mở/đóng đúng | Sau animation 500ms các item 40px (382–386×40); app console 0 | Pass |
| 5 | Mở detail drawer + toggle confirm drawer Mobile | Route state, touch ≥40, đóng được, overflow 0 | Detail drawer document-template + toggle drawer catalog; confirm 76×40, cancel 48×40, close 40×40; overflow 0; 0 console.error/pageerror; 0 plugin runtime | Pass |

**Bằng chứng**

![Hình 18 — F-04 — Danh sách module admin Mobile](evidence/s22-qa-2026-12-17/f04-module-admin-list-mobile.png)

*Hình 18 — F-04 — Danh sách module admin trên Mobile `390×844`, overflow ngang 0.*

![Hình 19 — F-04 — Filters drawer Mobile](evidence/s22-qa-2026-12-17/f04-filters-drawer-mobile.png)

*Hình 19 — F-04 — Drawer bộ lọc Mobile mở bằng route state.*

![Hình 20 — F-04 — Bottom-sheet context menu Mobile](evidence/s22-qa-2026-12-17/f04-bottom-sheet-context-mobile.png)

*Hình 20 — F-04 — Context menu dạng bottom-sheet Mobile; item đạt 40px sau animation.*

![Hình 21 — F-04 — Detail drawer Mobile](evidence/s22-qa-2026-12-17/f04-detail-drawer-mobile.png)

*Hình 21 — F-04 — Drawer chi tiết module document-template trên Mobile.*

![Hình 22 — F-04 — Toggle drawer Mobile](evidence/s22-qa-2026-12-17/f04-toggle-drawer-mobile.png)

*Hình 22 — F-04 — Drawer xác nhận tắt module catalog trên Mobile.*

### F-05 — Platform module admin & tenant module switch

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN cố truy cập platform / xác nhận phân quyền platform bị chặn; ghi nhận UI platform chưa thể chạy do không có tài khoản platform |
| Tiền điều kiện | Chế độ `SINGLE_COMPANY`, DB `platform_super_admins=0` |
| AC liên quan | AC-S22-01, AC-S22-04 |
| Kết quả | **Blocked** — negative API/UI redirect Pass; UI list/detail/tenant switch Not Run |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Token tenant gọi `/api/v1/platform/modules` | 403 `PLATFORM_ACCESS_DENIED` | 403 `PLATFORM_ACCESS_DENIED` | Pass |
| 2 | Kiểm tài khoản platform trong DB QA | Nếu không có → UI Not Run/Blocked | `platform_super_admins=0` | Blocked (Not Run UI) |
| 3 | TENANT_ADMIN mở `/platform/modules` Desktop | Không vào được màn hình platform; chuyển hướng an toàn | Chuyển `/dashboard`, không có `app-platform-layout` | Pass (negative) |
| 4 | Chạy UI platform list/detail/tenant module toggle | Cần platform super admin | Không có tài khoản → Not Run, ghi Blocked | Blocked |

**Bằng chứng**

![Hình 23 — F-05 — /platform/modules chuyển về dashboard Desktop](evidence/s22-qa-2026-12-17/f05-platform-modules-tenant-redirect-desktop.png)

*Hình 23 — F-05 — TENANT_ADMIN mở `/platform/modules` bị chuyển về `/dashboard` (không có platform super admin).*

### F-06 — 10 module UI entry, bundle tĩnh same-origin và deep link

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / mở đủ 10 màn hình module từ một web app, xác nhận bundle tĩnh 200, không plugin runtime/plugin_token, không lỗi console, deep link/F5/URL đúng, Desktop + Mobile đạt chuẩn |
| Tiền điều kiện | 10 module ACTIVE; đã seed dữ liệu F-09/F-10/F-11/F-12; web dist chứa 10 bundle `/modules/<key>/main.js` |
| AC liên quan | AC-S22-01, AC-S22-02, AC-S22-05 |
| Kết quả | **Fail** — Desktop 10/10 render, Mobile 9/10 (form builder desktop-only theo CONF §4), bundle 200, 0 app console (module screens), 0 plugin runtime; Fail do BUG-699 (deep link manifest), BUG-700 (URL inventory), BUG-701 (touch <40px), BUG-702 (thiếu stable ID), BUG-694…697 (Employee API 500/404) |

**Các bước**

| # | Module / thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Desktop `/settings/apps/<key>` cho 10 module: catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory | Root render, bundle `/modules/<key>/main.js` 200, 0 app console, 0 plugin runtime | 10/10 render; bundle 200 (employee `main.js?isolation=shadow`); app console 0; plugin runtime 0; Employee có 5 HTTP lỗi (404 `/employee/me` do admin chưa link employee + 500 campaigns/onboarding-invites/config/fields/privacy — **BUG-694…697**) | **Fail** (Employee) |
| 2 | Mobile `390×844` cho 10 module | Render, overflow 0, touch ≥40px, 0 console.error | 9/10 render, overflow 0 mọi màn hình; form builder bị manifest lọc theo platform (desktop-only) → hiện trạng thái forbidden, đúng CONF §4/plugin.json; catalog/org/in-app-notification có touch target <40px (**BUG-701**); thiếu stable ID ở org/notification (**BUG-702**) | **Fail** |
| 3 | Deep link manifest: `/apps/organization`, `/apps/office` vs module key `/apps/org-structure`, `/apps/office-webapp` | Mọi route manifest công bố mở được màn hình | `/apps/organization` → `/settings/apps/organization` và `/apps/office` → `/settings/apps/office` hiển thị `#module-screen-not-found` (“Không tìm thấy phân hệ.”); route theo module key hoạt động | **Fail** (BUG-699) |
| 4 | Route inventory `/settings/apps/inventory`, `/warehouses`, `/skus` | URL sạch, không nhân đôi segment | URL thành `/settings/apps/inventory/apps/inventory/stock|warehouses|skus` nhưng màn hình/dữ liệu vẫn tải đúng | **Fail** (BUG-700) |
| 5 | Bundle/network toàn flow | `/modules/<key>/main.js` 200; 0 request `/api/v1/plugins/runtime*`, `ui-manifest` cũ, `session-token`, `plugin_token` | Tất cả bundle 200; 0 plugin runtime/plugin_token request trên mọi page; 0 pageerror/app console.error ở module screens | Pass |
| 6 | Mobile touch audit | Mọi nút/tab/chọn hiển thị trong `main` ≥40px | catalog 9 phần tử <40px (nút primary 25px, row action 16×20); org-structure 19 phần tử <40px (tab 36px, view 17-19px, Sửa/Xóa 19px, +/− 20×20); in-app-notification 6 phần tử <40px (title 16px, mark-read 32px); các module khác 0 phần tử <40px trong light DOM | **Fail** (BUG-701) |

**Danh sách module Desktop/Mobile**

| Module | Desktop URL/root | Bundle | Mobile | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| catalog | `/settings/apps/catalog/all/-/20/1/-/list` (`#catalog-admin-screen`) | 200 | Render, overflow 0; touch 9 <40px | BUG-701 |
| org-structure | `/settings/apps/org-structure` (`app-org-structure`) | 200 | Render, overflow 0; touch 19 <40px; 19 button id=null | BUG-701, BUG-702; manifest route BUG-699 |
| employee | `/settings/apps/employee` (`#employee-screen-root` trong shadow root) | 200 `main.js?isolation=shadow` | Render, overflow 0; cùng 5 HTTP lỗi | BUG-694…697 |
| form | `/settings/apps/form` (`op-form-app`) | 200 | Forbidden (desktop-only theo CONF §4/plugin.json; public fill tách F-07) | Không phải bug UI |
| workflow | `/settings/apps/workflow` (`op-workflow-app`) | 200 | Render, overflow 0 | BUG-691 publish |
| attendance | `/settings/apps/attendance?tab=self&page=0&size=100` (`op-attendance-app`) | 200 | Render, overflow 0 | F-09 Blocked baseline BUG-186 |
| document-template | `/settings/apps/document-template` (`#doctpl-app-root`) | 200 | Render, overflow 0 | F-11 Pass |
| in-app-notification | `/settings/apps/in-app-notification` (`op-in-app-notification-app`) | 200 | Render, overflow 0; touch 6 <40px; 6 control id=null | BUG-701, BUG-702 |
| office-webapp | `/settings/apps/office-webapp` (`op-office-webapp-app`) | 200 | Render, overflow 0 | Manifest route `/apps/office` BUG-699 |
| inventory | `/settings/apps/inventory/apps/inventory/stock` (`op-inventory-app`) | 200 | Render, overflow 0 | URL nhân đôi BUG-700 |

**Bằng chứng (Desktop 10 module + Mobile 10 module + 2 deep link lỗi manifest)**

![Hình 24 — F-06 — Catalog Desktop](evidence/s22-qa-2026-12-17/f06-catalog-desktop.png)

*Hình 24 — F-06 — Màn hình Catalog Desktop, bundle `/modules/catalog/main.js` 200.*

![Hình 25 — F-06 — Org-structure Desktop](evidence/s22-qa-2026-12-17/f06-org-structure-desktop.png)

*Hình 25 — F-06 — Màn hình Cơ cấu tổ chức Desktop (branch QA-S22-BR, department QA-S22-DEPT); control thiếu `#id` (BUG-702).*

![Hình 26 — F-06 — Employee Desktop](evidence/s22-qa-2026-12-17/f06-employee-desktop.png)

*Hình 26 — F-06 — Màn hình Nhân sự Desktop hiển thị S22EMP001; khi mở gọi 4 API 500 + 1 API 404 `/employee/me` (BUG-694…697).*

![Hình 27 — F-06 — Form Desktop](evidence/s22-qa-2026-12-17/f06-form-desktop.png)

*Hình 27 — F-06 — Màn hình Form Builder Desktop (form qa-s22-form ở trạng thái Nháp do publish không persisted — BUG-690).*

![Hình 28 — F-06 — Workflow Desktop](evidence/s22-qa-2026-12-17/f06-workflow-desktop.png)

*Hình 28 — F-06 — Màn hình Quy trình phê duyệt Desktop (definition qa-s22-form-flow vẫn DRAFT — BUG-691).*

![Hình 29 — F-06 — Attendance Desktop](evidence/s22-qa-2026-12-17/f06-attendance-desktop.png)

*Hình 29 — F-06 — Màn hình Chấm công & Bảng công Desktop.*

![Hình 30 — F-06 — Document-template Desktop](evidence/s22-qa-2026-12-17/f06-document-template-desktop.png)

*Hình 30 — F-06 — Màn hình Thiết kế & Kết xuất Tài liệu Desktop.*

![Hình 31 — F-06 — In-app notification Desktop](evidence/s22-qa-2026-12-17/f06-in-app-notification-desktop.png)

*Hình 31 — F-06 — Màn hình Thông báo Desktop (3 chưa đọc, có “Thông báo QA S22”); nút tiêu đề/đánh dấu thiếu `#id` (BUG-702).*

![Hình 32 — F-06 — Office WebApp Desktop](evidence/s22-qa-2026-12-17/f06-office-webapp-desktop.png)

*Hình 32 — F-06 — Màn hình Office WebApp Desktop.*

![Hình 33 — F-06 — Inventory Desktop](evidence/s22-qa-2026-12-17/f06-inventory-desktop.png)

*Hình 33 — F-06 — Màn hình Tồn kho inventory Desktop; URL bị nhân đôi `/settings/apps/inventory/apps/inventory/stock` (BUG-700).*

![Hình 34 — F-06 — Catalog Mobile](evidence/s22-qa-2026-12-17/f06-catalog-mobile.png)

*Hình 34 — F-06 — Catalog Mobile `390×844`, overflow 0; nút primary/row action <40px (BUG-701).*

![Hình 35 — F-06 — Org-structure Mobile](evidence/s22-qa-2026-12-17/f06-org-structure-mobile.png)

*Hình 35 — F-06 — Cơ cấu tổ chức Mobile, overflow 0; 19 control <40px và thiếu `#id` (BUG-701, BUG-702).*

![Hình 36 — F-06 — Employee Mobile](evidence/s22-qa-2026-12-17/f06-employee-mobile.png)

*Hình 36 — F-06 — Nhân sự Mobile, overflow 0; cùng 5 HTTP lỗi API như Desktop (BUG-694…697).*

![Hình 37 — F-06 — Form Mobile](evidence/s22-qa-2026-12-17/f06-form-mobile.png)

*Hình 37 — F-06 — Form builder Mobile hiển thị trạng thái forbidden do manifest lọc screen desktop-only theo CONF §4/plugin.json (không phải bug; public fill kiểm ở F-07).*

![Hình 38 — F-06 — Workflow Mobile](evidence/s22-qa-2026-12-17/f06-workflow-mobile.png)

*Hình 38 — F-06 — Quy trình phê duyệt Mobile, overflow 0.*

![Hình 39 — F-06 — Attendance Mobile](evidence/s22-qa-2026-12-17/f06-attendance-mobile.png)

*Hình 39 — F-06 — Chấm công Mobile, overflow 0.*

![Hình 40 — F-06 — Document-template Mobile](evidence/s22-qa-2026-12-17/f06-document-template-mobile.png)

*Hình 40 — F-06 — Document-template Mobile, overflow 0.*

![Hình 41 — F-06 — In-app notification Mobile](evidence/s22-qa-2026-12-17/f06-in-app-notification-mobile.png)

*Hình 41 — F-06 — Thông báo Mobile, overflow 0; control trong bảng <40px và thiếu `#id` (BUG-701, BUG-702).*

![Hình 42 — F-06 — Office WebApp Mobile](evidence/s22-qa-2026-12-17/f06-office-webapp-mobile.png)

*Hình 42 — F-06 — Office WebApp Mobile, overflow 0.*

![Hình 43 — F-06 — Inventory Mobile](evidence/s22-qa-2026-12-17/f06-inventory-mobile.png)

*Hình 43 — F-06 — Inventory Mobile, overflow 0; URL nhân đôi (BUG-700).*

![Hình 44 — F-06 — Deep link /apps/organization not-found Desktop](evidence/s22-qa-2026-12-17/f06-org-manifest-route-not-found-desktop.png)

*Hình 44 — F-06 — Deep link `/apps/organization` theo ui-manifest hiển thị `#module-screen-not-found` (BUG-699).*

![Hình 45 — F-06 — Deep link /apps/office not-found Desktop](evidence/s22-qa-2026-12-17/f06-office-manifest-route-not-found-desktop.png)

*Hình 45 — F-06 — Deep link `/apps/office` theo ui-manifest hiển thị `#module-screen-not-found` (BUG-699).*

### F-07 — Public form end-to-end Desktop + Mobile

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Người điền công khai (không đăng nhập) / mở link public form, điền và submit thành công, response lưu DB |
| Tiền điều kiện | Form `qa-s22-form` đã publish; public HTML route `/public/forms/qa-s22-demo/qa-s22-form` |
| AC liên quan | AC-S22-05, AC-S22-06, AC-S22-09 |
| Kết quả | **Fail** — public HTML/session/scope negative Pass; form publish không persisted (**BUG-690**) và trang public form trắng TypeError (**BUG-689**), không thể điền/submit Desktop hay Mobile |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /public/forms/qa-s22-demo/qa-s22-form` (HTML bootstrap) | 200, chỉ tham chiếu `/modules/form/main.js` + `/api/v1/public/session/form`, không `plugin_token`/plugin runtime | 200, 2717 bytes, có 2 tham chiếu đúng, không `plugin_token` | Pass |
| 2 | `POST /api/v1/public/session/form` slug đúng; Bearer token gọi form view | 200 `PUBLIC_SESSION_ISSUED` (scope form/slug, TTL 900); view 200 document nếu form publish | Session 200 (module_key=form, scope_ref=qa-s22-form, expires 900); view 404 `FORM_NOT_PUBLISHED`; token sai scope 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` | **Fail** (BUG-690) |
| 3 | Đăng nhập admin, publish form rồi kiểm DB/GET | 200 `FORM_PUBLISHED`, DB `PUBLISHED`, public view 200 | Publish 200 response `PUBLISHED` nhưng DB vẫn `DRAFT`; GET list vẫn `DRAFT` (BUG-690) | **Fail** (BUG-690) |
| 4 | Mở trang public form Desktop `1440×1000` | Render form từ `/modules/form/main.js`, điền + submit, success reference, 0 console.error | Trang trắng; `#public-form-error` rỗng; không mount `op-form-fill`; console `ERROR TypeError: t.includes is not a function`; không gọi `GET /api/v1/form/public/forms/...` (BUG-689) | **Fail** (BUG-689) |
| 5 | Mở trang public form Mobile `390×844` | Render form, overflow 0, submit | Cùng lỗi trắng trang + console.error; overflow 0 | **Fail** (BUG-689) |

**Bằng chứng**

![Hình 46 — F-07 — Public form Desktop trắng trang](evidence/s22-qa-2026-12-17/f07-public-form-blocked-desktop.png)

*Hình 46 — F-07 — Trang public form Desktop trắng, khung lỗi rỗng, console TypeError `t.includes is not a function` (BUG-689).*

![Hình 47 — F-07 — Public form Mobile trắng trang](evidence/s22-qa-2026-12-17/f07-public-form-blocked-mobile.png)

*Hình 47 — F-07 — Trang public form Mobile `390×844` trắng trang, cùng lỗi TypeError (BUG-689).*

Log chi tiết: `bug-689-public-form-page-blank.log`, `bug-690-form-publish-not-persisted.log`, `qa-api-surface-and-flows.log` (E-01…E-06).

### F-08 — Workflow + outbox in-process

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / tạo workflow definition, publish, nhận trigger `form.response.submitted` từ form public submit, tạo instance và outbox event in-process |
| Tiền điều kiện | Form public submit hoạt động; trigger `form.response.submitted` đã tạo |
| AC liên quan | AC-S22-06, AC-S22-09 |
| Kết quả | **Fail** — tạo definition/trigger Pass; publish definition no-op (**BUG-691**), form publish không persisted (**BUG-690**) nên không có submit/trigger; `module_outbox_events=0` |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tạo workflow definition `qa-s22-form-flow` + trigger `form.response.submitted` | 200/201, trigger gắn definition | Tạo thành công (id `adbb1b0e-…`), trigger tạo thành công (`bcfb985e-…`) | Pass |
| 2 | `POST /api/v1/workflow/definitions/{id}/publish` | 200 `WORKFLOW_PUBLISHED`, response/DB `PUBLISHED` | 200 `WORKFLOW_PUBLISHED` nhưng `data.status=DRAFT`; DB `plg_workflow_definitions.status` vẫn `DRAFT`; GET lại vẫn `DRAFT` (BUG-691) | **Fail** (BUG-691) |
| 3 | Submit form public để phát event `form.response.submitted` | Response lưu DB, outbox event `form.response.submitted` được relay ≤10s, workflow instance tạo đúng tenant, UI runs hiển thị | Không thực hiện được: form public submit bị chặn bởi BUG-689/BUG-690; `SELECT count(*) FROM module_outbox_events` = 0 | **Fail** (Blocked bởi BUG-689/690) |
| 4 | Đối chứng test tích hợp in-process của W10 | Outbox/event/idempotency/cross-module port pass trên PostgreSQL/Redis thật | W10 `ModuleOutboxDispatcherTest` 2/2, `ModuleEventFlowIntegrationTest` 2/2, `ModuleEventIdempotencyTest` 1/1, `InventoryOutboxPublisherIntegrationTest` 1/1, `CrossModulePortIntegrationTest` 3/3, `ModuleTypedUpdateDirtyTrackingTest` 2/2 — PASS (bằng chứng bổ trợ, không thay E2E) | Info |

**Bằng chứng:** `bug-691-workflow-publish-not-persisted.log`, `bug-690-form-publish-not-persisted.log`, `qa-api-surface-and-flows.log` (F-01…F-03), `qa-db-readonly-snapshot.log` (`module_outbox_events=0`), `evidence/w10-backend-tests.log`; ảnh màn hình workflow ở Hình 28 và Hình 38 (F-06).

### F-09 — Attendance + org directory + kiosk public

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN + thiết bị kiosk công khai / tạo org/employee/assignment/device, xác nhận Attendance dùng OrgDirectory in-process và API kiosk công khai có scope đúng |
| Tiền điều kiện | Branch QA-S22-BR, department QA-S22-DEPT, employee S22EMP001 + primary assignment đã seed qua API; device KIOSK-S22-01 |
| AC liên quan | AC-S22-06, AC-S22-09 |
| Kết quả | **Blocked** — phần org/device/kiosk session/scope/negative Pass; punch E2E không chạy được vì `plg_attendance_employee_refs` 0 dòng (baseline BUG-186, không có sync job trong scope; QA không SQL business write) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tạo branch/department qua API org, employee + assignment qua API employee | 200/201; org screen hiển thị tên branch/department; employee screen list hiển thị S22EMP001 | Branch QA-S22-BR + dept QA-S22-DEPT tạo/lấy được; employee S22EMP001 + assignment tạo được; org screen hiển thị “Chi nhánh QA S22 Chi Nhánh • QA-S22-BR”, “Phòng Nhân sự QA S22 QA-S22-DEPT” (Hình 25/Hình 35); employee screen hiển thị S22EMP001 (Hình 26) nhưng có 5 HTTP lỗi API (BUG-694…697) | Pass (org/seed) / Fail API employee (ghi bug riêng) |
| 2 | Tạo kiosk device `KIOSK-S22-01`, xoay token; `POST /api/v1/public/session/kiosk` | 200; token PUBLIC_SURFACE scope device TTL 900 | Device tạo; session 200 `PUBLIC_SESSION_ISSUED`, `module_key=attendance`, `scope_ref=deviceCode`, `expires_in=900` | Pass |
| 3 | Kiosk gọi public employees endpoint với Bearer + device token | 200 danh sách nhân viên kiosk; token sai scope 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; device token sai 401 `KIOSK_DEVICE_TOKEN_INVALID` | Employees 200 `KIOSK_EMPLOYEES_LIST_SUCCESS` nhưng `items=0` do `plg_attendance_employee_refs` 0 rows; token sai scope 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` params.module=attendance; device token sai 401 `KIOSK_DEVICE_TOKEN_INVALID` | Blocked (punch E2E) / Pass negative |
| 4 | Gọi API admin attendance (employees/shifts/settings) | 200 | 200 | Pass |
| 5 | Punch in/out qua kiosk công khai | Tạo record/log đúng tenant | Không chạy được do danh sách nhân viên kiosk rỗng (baseline BUG-186); không tự thêm dữ liệu bằng SQL | Blocked |

**Bằng chứng:** `qa-api-surface-and-flows.log` (B-01…B-12, ghi chú B-09-note), `qa-db-readonly-snapshot.log` (`plg_attendance_employee_refs count: 0`), ảnh Hình 25/Hình 29/Hình 35/Hình 39 (F-06).

### F-10 — Inventory end-to-end (warehouse + SKU + danh sách UI)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / quản lý kho master data: tạo warehouse/SKU, xem danh sách trên UI Desktop/Mobile, gọi API trực tiếp monolith |
| Tiền điều kiện | Module inventory ACTIVE; branch QA-S22-BR |
| AC liên quan | AC-S22-05, AC-S22-06 |
| Kết quả | **Pass** — seed/tạo và hiển thị dữ liệu Pass; ghi nhận BUG-700 URL nhân đôi (Medium, theo dõi ở F-06) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /api/v1/inventory/warehouses` (QA-S22-WH) và `POST /api/v1/inventory/skus` (QA-S22-SKU) | 200/201; list API trả đúng bản ghi | 201; warehouse id `876906b6-…`, SKU id `af33be7f-…`; list endpoints 200 có dữ liệu | Pass |
| 2 | Mở `/settings/apps/inventory/warehouses` Desktop | UI hiển thị QA-S22-WH; network gọi trực tiếp `/api/v1/inventory/...`; 0 plugin runtime/app console | Hiển thị QA-S22-WH; bundle `/modules/inventory/main.js` 200; plugin runtime 0; app console 0; URL bị nhân đôi `/settings/apps/inventory/apps/inventory/warehouses` (BUG-700) | Pass (có BUG-700) |
| 3 | Mở `/settings/apps/inventory/skus` Desktop | UI hiển thị QA-S22-SKU | Hiển thị QA-S22-SKU; URL nhân đôi (BUG-700) | Pass (có BUG-700) |
| 4 | Mở danh sách kho trên Mobile `390×844` | Hiển thị QA-S22-WH, overflow 0 | Hiển thị QA-S22-WH; overflowPx=0; 0 app console | Pass |
| 5 | Nhập/xuất kho đơn giản (receipt) | Nếu làm được thì ghi kết quả | Không chạy trong phạm vi QA lần này (ngoài phần bắt buộc TC-S22-014) | Not Run (ghi chú) |

**Bằng chứng**

![Hình 48 — F-10 — Inventory warehouses Desktop](evidence/s22-qa-2026-12-17/f10-inventory-warehouses-desktop.png)

*Hình 48 — F-10 — Danh sách kho inventory Desktop hiển thị QA-S22-WH; URL nhân đôi `/apps/inventory/apps/inventory/warehouses` (BUG-700).*

![Hình 49 — F-10 — Inventory SKUs Desktop](evidence/s22-qa-2026-12-17/f10-inventory-skus-desktop.png)

*Hình 49 — F-10 — Danh sách SKU inventory Desktop hiển thị QA-S22-SKU; URL nhân đôi (BUG-700).*

![Hình 50 — F-10 — Inventory warehouses Mobile](evidence/s22-qa-2026-12-17/f10-inventory-warehouses-mobile.png)

*Hình 50 — F-10 — Danh sách kho inventory Mobile `390×844` hiển thị QA-S22-WH, overflow 0.*

Log: `qa-api-surface-and-flows.log` (C-01…C-03), `bug-700-inventory-url-duplicated.log`.

### F-11 — Document-template + render + signed download + public verify

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / quản lý mẫu tài liệu, kết xuất output, tải signed document, xác nhận public verify token invalid bị chặn |
| Tiền điều kiện | Template QA_S22_TEMPLATE + version; quyền doctpl:template:manage / doctpl:render; SoD policy |
| AC liên quan | AC-S22-06 |
| Kết quả | **Pass** — template/version/publish, render snapshot, signed download headers, invalid verify token Pass; valid QR token chưa phơi ra (ghi giới hạn) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tạo template `QA_S22_TEMPLATE` + version; submit/approve/publish | Template + version tạo được; publish theo SoD | Template id `ef0107ba-…`; version `cf75c00a-…`; submit + approve với SoD `RELAXED_SINGLE_APPROVER` qua API chính thức → `PUBLISHED`; sau đó restore policy `ENFORCED` (G-04b) | Pass |
| 2 | `POST /api/v1/doctpl/outputs/render` entityType `custom_record`, recordId QA, templateId, lang vi, format HTML, actionMode EXPORT | 201, snapshot + signedDownloadUrl + sha256 | 201 `DOCTPL_OUTPUT_RENDERED`, snapshot `4f7abba2-…`, signedDownloadUrl, sha256; doctpl record `428d5fa9-…` | Pass |
| 3 | Tải URL signed download | 200 bytes, headers an toàn | 200, 2493 bytes HTML, `Cache-Control: private, no-store`, `X-Content-Type-Options: nosniff` | Pass |
| 4 | `GET /api/v1/public/document-verify/{invalid-token}` | 404 `DOCTPL_QR_TOKEN_INVALID` (endpoint wired) | 404 `DOCTPL_QR_TOKEN_INVALID` | Pass |
| 5 | Kiểm token QR `dtv1` hợp lệ từ output/HTML | Nếu sản phẩm phơi token thì verify 200; nếu không ghi rõ Not Run | Output API và rendered HTML 2493 bytes không chứa token `dtv1`; valid-token path chỉ có bằng chứng W10 `PublicSurfaceGapIntegrationTest` 2/2 (không tự tạo token giả) | Not Run (ghi giới hạn G-06) |
| 6 | Mở UI `/settings/apps/document-template`, tab Lịch sử xuất | Màn hình render, tab outputs hoạt động | Render đúng, click `#doctpl-app-tab-outputs` hiển thị tab xuất; 0 app console, 0 plugin runtime | Pass |

**Bằng chứng**

![Hình 51 — F-11 — Document-template tab outputs Desktop](evidence/s22-qa-2026-12-17/f11-doctpl-outputs-desktop.png)

*Hình 51 — F-11 — Tab Lịch sử xuất (outputs) của document-template trên Desktop.*

Log: `qa-api-surface-and-flows.log` (G-01…G-06), ảnh Hình 30/Hình 40 (F-06).

### F-12 — Catalog / Organization / Employee / Notification / Office basic

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / xác nhận 5 module còn lại giữ nghiệp vụ cơ bản trên monolith: list/create/update cơ bản |
| Tiền điều kiện | Tenant QA, 10 module ACTIVE, dữ liệu seed tương ứng |
| AC liên quan | AC-S22-06 |
| Kết quả | **Fail** — catalog create/list, org branch/dept, notification, office metadata Pass; catalog update 500 (**BUG-693**), employee update không persisted (**BUG-692**), employee screen 5 API lỗi (**BUG-694…697**), thiếu stable ID/touch target (**BUG-701/702**) |

**Các bước**

| # | Module / thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Catalog: tạo type `QA_S22_TYPE` + item `QA-S22-ITEM-01`; mở UI catalog; cập nhật item | Tạo/list/update thành công | Tạo type/item API 200/201; UI catalog hiển thị dữ liệu (Hình 24/Hình 34); **PUT `/api/v1/catalog/items/{id}` trả 500 `INTERNAL_SERVER_ERROR` do `ex_catalog_item_window`** (BUG-693), DB không đổi | **Fail** (BUG-693) |
| 2 | Organization: tạo branch/department; mở UI org-structure Desktop/Mobile | Dữ liệu hiển thị; thao tác cơ bản dùng được | Branch QA-S22-BR, department QA-S22-DEPT hiển thị trên UI; nút tab/cây/Sửa/Xóa thiếu `#id` và <40px (BUG-701/702) | Pass (dữ liệu) / Fail UI standard |
| 3 | Employee: tạo employee S22EMP001 + assignment; mở UI; cập nhật profile tên mới | Tạo/list/update thành công; API screen không 500 | Tạo/list + assignment Pass; PUT update trả 200 `EMPLOYEE_UPDATED` với `full_name` mới nhưng GET/DB vẫn tên cũ (BUG-692); mở UI gọi 4 API 500 (`campaigns`, `onboarding-invites`, `config/fields`, `privacy/requests`) + 404 `/employee/me` (BUG-694…697) | **Fail** |
| 4 | In-app notification: tạo notification cho admin, list; mở UI | Tạo/list 200; UI hiển thị thông báo | Tạo 201 + list 200 (3 chưa đọc); UI hiển thị “Thông báo QA S22” (Hình 31/Hình 41); control trong bảng thiếu `#id` + <40px (BUG-701/702) | Pass (nghiệp vụ) |
| 5 | Office WebApp: tạo document metadata `qa-s22.docx` (WORD), list; mở UI | Tạo/list 200; UI editor render | Tạo 201, list 200; UI Office mở editor “Chưa mở tệp” (Hình 32/Hình 42); chưa kiểm sâu edit/save/version/PDF | Pass (basic) / Not Run sâu |

**Bằng chứng:** ảnh Hình 24, 25, 26, 31, 32 (Desktop) và Hình 34, 35, 36, 41, 42 (Mobile) ở F-06; log `qa-api-surface-and-flows.log` (B-03, B-05, B-06, D-01…D-06), `bug-692-employee-update-not-persisted.log`, `bug-693-catalog-item-update-500.log`, `bug-694…697` logs, `qa-browser-flows.log`.

### F-13 — Module disabled state (UI/API/permission)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / sau khi tắt inventory, xác nhận UI route bị khóa đúng i18n, menu ẩn, API 403, dữ liệu giữ; bật lại phục hồi; kiểm quyền `core:module:manage` nếu khả thi |
| Tiền điều kiện | Inventory ACTIVE trước khi tắt; admin TENANT_ADMIN |
| AC liên quan | AC-S22-04, AC-S22-09 |
| Kết quả | **Blocked** — partial: disabled state/API 403/menu/restore Pass; permission-negative test Not Run (không có API tạo user tenant trong scope, SINGLE_COMPANY chỉ có admin; không SQL write) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tắt inventory qua UI; mở `/settings/apps/inventory` | Route hiển thị `MODULE_SCREEN_DISABLED` i18n, không trắng/lỗi; menu ẩn | Text “Phân hệ này đang tắt cho doanh nghiệp của bạn. Liên hệ quản trị viên để bật lại.”; menu ẩn (Hình 13–15) | Pass |
| 2 | Gọi API inventory khi module tắt | 403 `MODULE_DISABLED_FOR_TENANT`, params chuẩn `module` | 403 `MODULE_DISABLED_FOR_TENANT` nhưng `params.module_key` / `errors[0].params.module_key` (BUG-698) | Pass chức năng / Fail contract (BUG-698) |
| 3 | Bật lại inventory | API 200, menu/route phục hồi; audit | 200; menu trở lại không reload; audit MODULE_ENABLE; DB ACTIVE (Hình 16–17) | Pass |
| 4 | Tạo user tenant không có `core:module:manage`, kiểm 403/nút disabled | 403/UI ẩn/khóa theo permission | Không có API mời/tạo user tenant khả dụng trong scope QA; chỉ có admin trong SINGLE_COMPANY; QA không tự SQL write/không đổi role admin để tránh khóa; W10 permission seed 96 + backend permission tests là bằng chứng bổ trợ | Blocked (Not Run) |

**Bằng chứng:** ảnh Hình 13–17 (F-03), log `qa-api-surface-and-flows.log` (A-11, A-13, B-12), `bug-698-module-error-params-module-key.log`; ghi chú `evidence/w10-backend-tests.log` (`ModuleFoundationIntegrationTest` 4/4, `PermissionsClaimApiTest` 1/1…).

### F-14 — Hạ tầng / NFR SME tối giản

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Vận hành / xác nhận compose mặc định 4 service, không dịch vụ nặng bắt buộc, Kustomize/tooling SME hợp lệ, đo startup/RAM/backup-restore |
| Tiền điều kiện | `docker-compose.yml`, `docker-compose.extras.yml`, `deployments/k8s/*`, `scripts/sme/*` |
| AC liên quan | AC-S22-01, AC-S22-02, AC-S22-07, AC-S22-10 |
| Kết quả | **Blocked** — cấu hình/tooling Pass; `sme:up`/healthy 4/4/backup-restore/RAM Not Run do xung đột container nền đang chạy; boot thật 71.475s vượt mục tiêu đề xuất ≤60s |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `docker compose config -q` + `--services` | Exit 0; default đúng 4 service không Kafka/Mongo/MinIO | Exit 0; services: `postgres-primary`, `redis`, `backend`, `web`; memory limits 1g/256m/2g/128m (tổng 3.375 GB static) | Pass |
| 2 | `docker compose -f docker-compose.extras.yml config --profiles` + `--profile kafka config --services` | Extras tách profile tùy chọn, không bật mặc định | Exit 0; profiles: kafka, mail, mongo, pgbouncer, registry, replica, storage, tls, full; profile kafka: kafka + kafka-ui; 11 extras service | Pass |
| 3 | `kubectl kustomize` base + staging/production/scale21r | Exit 0, render YAML hợp lệ | Base 187 dòng exit 0; staging 192 exit 0; production 192 exit 0; scale21r 300 exit 0 | Pass |
| 4 | `node scripts/sme/{up,down,status,logs,backup,restore,doctor,migrate-legacy-schema}.mjs --help` | Tất cả có help exit 0 | 8/8 exit 0 | Pass |
| 5 | Chạy `npm run sme:up`/`sme:doctor`/`sme:status` thật, backup/restore drill, đo RAM | 1 lệnh từ môi trường sạch, 4/4 healthy, backup/restore toàn vẹn, RAM ≤4GB | Không chạy: lệnh cấm dừng/đụng `openerp-postgres-primary`/`openerp-redis` đang chạy; không có môi trường sạch thay thế; chưa có số đo RAM thật | Blocked |
| 6 | Ghi nhận thời gian boot backend thật | Mục tiêu đề xuất ≤60s (tham chiếu 4vCPU/8GB) | 71.475s trên host QA (DB mới, 79 migration); W10 91.862s; host reference chưa chuẩn hóa → ghi rủi ro | Info (vượt mục tiêu) |

**Bằng chứng:** `qa-static-and-infra.log`, `qa-api-surface-and-flows.log` (A-02), `w10-boot-smoke.log`, `w10-web-build.log`.

### F-15 — Kiểm tra tĩnh / đối chứng

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA/PM / xác nhận không `.spec.ts`, không còn runtime/plugin_token trong mã nguồn, log W10 đủ, `check-docs` Pass, không secret trong docs/evidence, baseline không bị commit |
| Tiền điều kiện | Working tree hiện hành; script check-docs; evidence logs |
| AC liên quan | AC-S22-02, AC-S22-08, AC-S22-09, AC-S22-10 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đếm `.spec.ts` trong `src/frontend/web`, `src/frontend/mobile` (trừ node_modules) | 0 | 0 | Pass |
| 2 | Static scan chuỗi legacy (`plugins/runtime`, `plugins/ui-manifest`, `plugins/session-token`, `plugin_token`, `plugin-gateway`, `plugins-runtime`) trên backend Java, plugin Java/web, frontend src/shared, scripts/sme, run.mjs, docker-compose, deployments | 0 match trong code/runtime; comment/ngoại lệ ghi rõ | 1 match: `deployments/docker/web/nginx.conf:5` comment “There is no /plugins-runtime/ ... plugin_token...” (W10 log ghi 3 raw lines gồm 2 chuỗi CLI setup); không có call-site runtime | Pass |
| 3 | Đối chiếu log W10 | Đủ 5 log; backend 298 PASS/4 skipped, plugin 195 PASS, architecture 5/5, web build EXIT 0 | Có đủ `w10-backend-tests.log`, `w10-plugins-tests.log`, `w10-boot-smoke.log`, `w10-static-scan.log`, `w10-web-build.log`; các số liệu khớp | Pass |
| 4 | Secret scan docs/evidence | Không JWT/mật khẩu/bootstrap secret/sig trong docs/evidence | 0 match ngoài `<redacted>`; `.tmp/qa-s22-creds.json` không nằm trong docs/evidence; script QA không chứa mật khẩu | Pass |
| 5 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | Exit 0, `errors: []` | PASS `errors: []` (chạy sau khi tạo TR/bug files; xem §6) | Pass |
| 6 | Kiểm git baseline | HEAD `453e9017`, không commit/push, chỉ thay đổi trong write scope QA | HEAD không đổi; branch `feat/sprint-13-plugin-inventory`; QA chỉ thêm `08_testing/**`, bug files `07_items/BUG-689…703`, `scripts/qa/s22-*.mjs`; không sửa code/frontend/config/migration/docs ngoài scope | Pass |

**Bằng chứng:** `qa-static-and-infra.log`, `evidence/w10-*.log`; TR này §6.

### F-16 — Cross-cutting i18n vi/en, theme sáng/tối, Escape, stable ID

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | TENANT_ADMIN / chuyển ngôn ngữ EN, chuyển theme tối, đóng drawer bằng Escape, xác nhận i18n/theme/selector ổn định |
| Tiền điều kiện | Tài khoản admin; trang `/login` có `#auth-login-language`; user menu `#core-user-menu-btn`/`#core-user-menu-panel` |
| AC liên quan | AC-S22-05, AC-S22-09 |
| Kết quả | **Fail** — EN/dark/Escape hoạt động; Fail do control theme/ngôn ngữ user menu thiếu `#id` (**BUG-703**) và 409 còn raw `{module}` (**BUG-698**) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `/login` chọn `#auth-login-language` = `en`, đăng nhập, mở `/settings/modules` | Toàn bộ nhãn tiếng Anh, không raw key | Trang login EN; `/settings/modules` hiển thị “Module management”, cột/filter/nút tiếng Anh (Hình 52–53); 0 app console | Pass |
| 2 | Mở user menu `#core-user-menu-btn`, bấm nút title="Dark" | Theme tối áp dụng, lưu preference; 0 lỗi layout | `document.documentElement.className = "dark ion-palette-dark"` (Hình 54); giao diện tối render đúng | Pass |
| 3 | Kiểm `id` control theme/ngôn ngữ trong user menu và module UI chính | Mọi control tương tác có `#id` ổn định | User menu: 3 nút mode + 4 select id=null (BUG-703); org-structure 19 button id=null, notification 6 control id=null (BUG-702) | **Fail** (BUG-702/703) |
| 4 | Mở `/settings/modules?drawer=detail&module=inventory`, nhấn Escape | Drawer đóng, query drawer bị xóa khỏi URL | Trước khi Escape drawer hiển thị; sau Escape drawer ẩn, URL `/settings/modules` | Pass |
| 5 | Kiểm raw placeholder/zero-emoji trên màn hình đã xem | Không placeholder, không emoji | 409 dependency hiện `{module}` (BUG-698, Hình 11); không thấy emoji trong nhãn/nút các màn hình kiểm | **Fail** (BUG-698) |

**Bằng chứng**

![Hình 52 — F-16 — Login EN Desktop](evidence/s22-qa-2026-12-17/f16-login-en-desktop.png)

*Hình 52 — F-16 — Trang đăng nhập Desktop sau khi chuyển ngôn ngữ EN.*

![Hình 53 — F-16 — Module management EN Desktop](evidence/s22-qa-2026-12-17/f16-module-admin-en-desktop.png)

*Hình 53 — F-16 — Màn hình Module management hiển thị tiếng Anh trên Desktop.*

![Hình 54 — F-16 — Module management dark theme Desktop](evidence/s22-qa-2026-12-17/f16-module-admin-dark-desktop.png)

*Hình 54 — F-16 — Module management ở theme tối (`html.dark ion-palette-dark`).*

Log: `qa-browser-flows.log` (F16-i18n-en-ui, F16-theme-dark-applied, F16-escape-drawer), `bug-703-user-menu-switchers-missing-stable-ids.log`, `bug-702-module-ui-missing-stable-ids.log`.

## 5. Defect phát hiện

> **Ghi chú lịch sử (1.0):** bảng dưới là trạng thái 15 bug tại lần chạy 1.0 (đều Open). Sau retest 1.1: BUG-689…703 chuyển **Verified/Done**; bug mới **BUG-704** (Medium), **BUG-705** (Medium), **BUG-706** (Low) đang Open — xem §11.3.

Tất cả defect đều có file riêng trong `07_items/` (dải `BUG-689…703` — PM cấp/reserve) với bước tái hiện, expected/actual, môi trường, evidence và trạng thái **Open**; QA không tự sửa code/không tự đóng bug.

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-689](../07_items/BUG-689_public_form_page_blank_typeerror.md) | **High** | Trang public form trắng trang, `TypeError: t.includes is not a function`; không mount `op-form-fill` | Mở `/public/forms/qa-s22-demo/qa-s22-form` Desktop/Mobile | Hiện form hoặc lỗi i18n rõ ràng, gọi public view API / Thực tế trắng trang, khung lỗi rỗng, console TypeError, không gọi API public form | Open | — |
| [BUG-690](../07_items/BUG-690_form_publish_not_persisted.md) | **High** | Publish form 200 `FORM_PUBLISHED` nhưng DB vẫn `DRAFT`; public view 404 `FORM_NOT_PUBLISHED` | `POST /api/v1/form/forms/{id}/publish`, đọc DB/GET/public view | DB `PUBLISHED` + public view 200 / DB `DRAFT` + 404 | Open | — |
| [BUG-691](../07_items/BUG-691_workflow_publish_noop.md) | **High** | Publish workflow definition 200 `WORKFLOW_PUBLISHED` nhưng no-op, `status=DRAFT` | `POST /api/v1/workflow/definitions/{id}/publish` rồi GET/DB | `PUBLISHED` / vẫn `DRAFT` | Open | — |
| [BUG-692](../07_items/BUG-692_employee_update_not_persisted.md) | **High** | PUT employee trả 200 `EMPLOYEE_UPDATED` nhưng không lưu DB (mất cập nhật) | `PUT /api/v1/employee/employees/{id}` đổi `full_name`, GET/DB lại | Lưu giá trị mới / GET+DB vẫn tên cũ dù response báo mới | Open | — |
| [BUG-693](../07_items/BUG-693_catalog_item_update_500.md) | **High** | PUT catalog item trả 500 do exclusion constraint `ex_catalog_item_window` | `PUT /api/v1/catalog/items/{id}` (QA-S22-ITEM-01) | 200 cập nhật/version mới / 500 `INTERNAL_SERVER_ERROR`, DB không đổi | Open | — |
| [BUG-694](../07_items/BUG-694_employee_campaigns_list_500.md) | **High** | `GET /api/v1/employee/campaigns` trả 500 do `ORDER BY e.createdAt` không tồn tại | Gọi endpoint hoặc mở màn hình Employee | 200 danh sách / 500 `UnknownPathException createdAt` | Open | — |
| [BUG-695](../07_items/BUG-695_employee_onboarding_invites_500.md) | **High** | `GET /api/v1/employee/onboarding-invites` trả 500 do `ORDER BY e.createdAt` | Gọi endpoint | 200 danh sách / 500 `UnknownPathException createdAt` | Open | — |
| [BUG-696](../07_items/BUG-696_employee_privacy_requests_500.md) | **High** | `GET /api/v1/employee/privacy/requests` trả 500 do `ORDER BY e.createdAt` | Gọi endpoint | 200 danh sách / 500 `UnknownPathException createdAt` | Open | — |
| [BUG-697](../07_items/BUG-697_employee_config_fields_500.md) | **High** | `GET /api/v1/employee/config/fields` trả 500 `column efce1_0.id does not exist` (entity 2 `@Id`, bảng không có `id`) | Gọi endpoint | 200 cấu hình trường / 500 SQLGrammarException | Open | — |
| [BUG-698](../07_items/BUG-698_module_error_params_module_key_and_raw_placeholder.md) | **Medium** | API module trả `params.module_key` thay vì `params.module`; UI 409 hiện raw `{module}` | 409 org-structure + tắt inventory gọi API 403 + mở drawer toggle org | `module` contract + i18n đầy đủ / `module_key`, raw `{module}` | Open | — |
| [BUG-699](../07_items/BUG-699_manifest_routes_deeplink_not_found.md) | **Medium** | Deep link theo manifest route `/apps/organization`, `/apps/office` not-found | Mở 2 URL trên Desktop | Mở đúng màn hình / `#module-screen-not-found` “Không tìm thấy phân hệ.” | Open | — |
| [BUG-700](../07_items/BUG-700_inventory_url_duplicated_apps_inventory.md) | **Medium** | URL inventory bị nhân đôi `/apps/inventory` | Mở `/settings/apps/inventory`, `/warehouses`, `/skus` | URL sạch `/settings/apps/inventory/warehouses` / `/settings/apps/inventory/apps/inventory/warehouses` | Open | — |
| [BUG-701](../07_items/BUG-701_mobile_touch_targets_below_40px.md) | **Medium** | Mobile 390×844 có touch target <40px ở catalog (9), org-structure (19), in-app-notification (6) | Chạy browser Mobile các màn hình module, đo boundingBox | Mọi control ≥40px / nhiều nút 16-36px (có nút 16×20, 20×20, 26×19) | Open | — |
| [BUG-702](../07_items/BUG-702_module_ui_missing_stable_ids.md) | **Medium** | Control tương tác org-structure và in-app-notification thiếu `id` ổn định | Probe DOM 2 màn hình | Mọi control có `#id` ổn định / 19 button org + 6 control notification id=null | Open | — |
| [BUG-703](../07_items/BUG-703_user_menu_switchers_missing_stable_ids.md) | **Low** | Control theme/ngôn ngữ trong user menu (và mobile nav drawer) thiếu `#id` | Mở `#core-user-menu-btn`, audit DOM panel | Có `#id` ổn định / 3 nút mode + 4 select id=null | Open | — |

**Tổng hợp:** 0 Critical, **9 High Open** (BUG-689…697), **5 Medium Open** (BUG-698…702), **1 Low Open** (BUG-703). Không bug nào được đánh Resolved/Fixed; mọi retest sau fix phải cập nhật cùng TR này (tăng version, giữ lịch sử Fail).

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Build web + module bundles | W10 `node scripts/build-web-sme.mjs` — log `evidence/w10-web-build.log` | **PASS** (EXIT=0, 10 module bundle 271.9 kB–2.73 MB) | QA không rebuild lại; dùng dist W10 để QA browser |
| Backend tests PostgreSQL/Redis thật | W10 `mvn -o -f src/backend/pom.xml test` DB `openerp_test_s22_w10` — `evidence/w10-backend-tests.log` | **PASS** — Tests run 298, Failures 0, Errors 0, Skipped 4, BUILD SUCCESS | Gồm ModuleBoundaryArchitectureTest 5/5; UnifiedSchemaRlsTest 11/11; LegacySchemaMigratorTest 19/19; RlsTenantIsolationTest 5/5; TenantRlsCoverageTest 5/5; ModuleFoundationIntegrationTest 4/4; PublicSurfaceFlowIntegrationTest 4/4; PublicSurfaceGapIntegrationTest 2/2; ModuleOutboxDispatcherTest 2/2; ModuleEventFlowIntegrationTest 2/2; ModuleEventIdempotencyTest 1/1; InventoryOutboxPublisherIntegrationTest 1/1; CrossModulePortIntegrationTest 3/3; ModuleTypedUpdateDirtyTrackingTest 2/2 |
| Plugin tests | W10 `mvn -o -f plugins/pom.xml test` — `evidence/w10-plugins-tests.log` | **PASS** — Tests run 195, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS (41 test class) | Bao gồm test các module in-process; QA không rerun full suite |
| Static scan | QA §F-15 + W10 `evidence/w10-static-scan.log` | **PASS (có ngoại lệ đã ghi)** — QA scan còn 1 comment `deployments/docker/web/nginx.conf:5`; W10 3 raw lines (2 chuỗi CLI setup + comment nginx) | 0 call-site Java/plugin/scripts/compose |
| API smoke | `node scripts/qa/s22-api-seed.mjs` — `evidence/s22-qa-2026-12-17/qa-api-surface-and-flows.log` | 47 Pass / 2 Fail / 7 Info | Fail là BUG-690 (E-05) và BUG-691 (F-02) |
| Browser Desktop/Mobile | `node scripts/qa/s22-browser-moduleadmin.mjs`, `s22-browser-modules.mjs` — `qa-browser-flows.log` | Module admin 26/28; module UI/public form/i18n 30/36 | 6 Fail: Employee ×2 (BUG-694…697), public form ×2 (BUG-689), touch (BUG-701), stable ID (BUG-703) |
| DB read-only snapshot | `SELECT` qua `docker exec openerp-postgres-primary psql` — `evidence/s22-qa-2026-12-17/qa-db-readonly-snapshot.log` | 10 module ACTIVE; audit MODULE_DISABLE/ENABLE; form/workflow DRAFT; employee tên cũ; outbox 0; employee_refs 0; RLS 121/154 | Không SQL business write |
| Stable ID coverage | Script chọn bằng `#id`; audit DOM thiếu ID | **Fail** — module admin/module host đủ ID; org-structure 19 button, notification 6 control, user-menu 3 mode + 4 select thiếu ID | Bug BUG-702 (Medium), BUG-703 (Low) |
| i18n / theme / Escape | Browser EN + dark + Escape | EN/dark/Escape Pass; raw `{module}` ở 409 (BUG-698) | Bug BUG-698 |
| `check-docs` Sprint 22 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | **PASS** — `errors: []` | Chạy sau khi tạo TP, TR, bug files và ảnh; log lưu tại `.tmp` QA (không cần đưa secret) |
| Secret scan docs/evidence | `grep -rnE` JWT/password/bootstrap secret/sig trên `08_testing/evidence/**` | **PASS** — 0 match ngoài `<redacted>` | Mật khẩu local chỉ ở `.tmp/qa-s22-creds.json` (không thuộc docs/evidence) |
| Frontend `.spec.ts` | `find src/frontend/{web,mobile} -name '*.spec.ts'` (trừ node_modules) | **PASS** — 0 file | Đúng AGENTS cấm unit test frontend |

## 7. Evidence index

### 7.1. Ảnh nghiệm thu (54 ảnh, tất cả nhúng trong §4)

| Hình | File (trong `evidence/s22-qa-2026-12-17/`) | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `f02-login-page-desktop.png` | F-02 | 1440×1000 | 2026-12-17 / 1.0 |
| 2 | `f02-dashboard-desktop.png` | F-02 | 1440×1000 | 2026-12-17 / 1.0 |
| 3 | `f03-module-admin-list-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 4 | `f03-search-filter-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 5 | `f03-filter-inactive-empty-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 6 | `f03-sort-desc-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 7 | `f03-columns-panel-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 8 | `f03-url-state-f5-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 9 | `f03-context-menu-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 10 | `f03-detail-drawer-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 11 | `f03-dependency-409-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 12 | `f03-toggle-drawer-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 13 | `f03-inventory-disabled-list-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 14 | `f03-menu-inventory-hidden-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 15 | `f03-module-disabled-route-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 16 | `f03-inventory-reenabled-list-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 17 | `f03-menu-inventory-restored-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.0 |
| 18 | `f04-module-admin-list-mobile.png` | F-04 | 390×844 | 2026-12-17 / 1.0 |
| 19 | `f04-filters-drawer-mobile.png` | F-04 | 390×844 | 2026-12-17 / 1.0 |
| 20 | `f04-bottom-sheet-context-mobile.png` | F-04 | 390×844 | 2026-12-17 / 1.0 |
| 21 | `f04-detail-drawer-mobile.png` | F-04 | 390×844 | 2026-12-17 / 1.0 |
| 22 | `f04-toggle-drawer-mobile.png` | F-04 | 390×844 | 2026-12-17 / 1.0 |
| 23 | `f05-platform-modules-tenant-redirect-desktop.png` | F-05 | 1440×1000 | 2026-12-17 / 1.0 |
| 24 | `f06-catalog-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 25 | `f06-org-structure-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 26 | `f06-employee-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 27 | `f06-form-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 28 | `f06-workflow-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 29 | `f06-attendance-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 30 | `f06-document-template-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 31 | `f06-in-app-notification-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 32 | `f06-office-webapp-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 33 | `f06-inventory-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 34 | `f06-catalog-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 35 | `f06-org-structure-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 36 | `f06-employee-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 37 | `f06-form-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 38 | `f06-workflow-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 39 | `f06-attendance-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 40 | `f06-document-template-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 41 | `f06-in-app-notification-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 42 | `f06-office-webapp-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 43 | `f06-inventory-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.0 |
| 44 | `f06-org-manifest-route-not-found-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 45 | `f06-office-manifest-route-not-found-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.0 |
| 46 | `f07-public-form-blocked-desktop.png` | F-07 | 1440×1000 | 2026-12-17 / 1.0 |
| 47 | `f07-public-form-blocked-mobile.png` | F-07 | 390×844 | 2026-12-17 / 1.0 |
| 48 | `f10-inventory-warehouses-desktop.png` | F-10 | 1440×1000 | 2026-12-17 / 1.0 |
| 49 | `f10-inventory-skus-desktop.png` | F-10 | 1440×1000 | 2026-12-17 / 1.0 |
| 50 | `f10-inventory-warehouses-mobile.png` | F-10 | 390×844 | 2026-12-17 / 1.0 |
| 51 | `f11-doctpl-outputs-desktop.png` | F-11 | 1440×1000 | 2026-12-17 / 1.0 |
| 52 | `f16-login-en-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.0 |
| 53 | `f16-module-admin-en-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.0 |
| 54 | `f16-module-admin-dark-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.0 |

### 7.2. Log đối chứng (sanitized, không token/mật khẩu)

- [qa-api-surface-and-flows.log](evidence/s22-qa-2026-12-17/qa-api-surface-and-flows.log) — 56 bước API surface/seed/flow (47 Pass/2 Fail/7 Info).
- [qa-browser-flows.log](evidence/s22-qa-2026-12-17/qa-browser-flows.log) — tổng hợp module admin + module UI/public form/i18n/theme.
- [qa-db-readonly-snapshot.log](evidence/s22-qa-2026-12-17/qa-db-readonly-snapshot.log) — snapshot PostgreSQL read-only sau chạy.
- [qa-static-and-infra.log](evidence/s22-qa-2026-12-17/qa-static-and-infra.log) — static scan, baseline, compose/kustomize/SME help.
- [bug-689-public-form-page-blank.log](evidence/s22-qa-2026-12-17/bug-689-public-form-page-blank.log), [bug-690-form-publish-not-persisted.log](evidence/s22-qa-2026-12-17/bug-690-form-publish-not-persisted.log), [bug-691-workflow-publish-not-persisted.log](evidence/s22-qa-2026-12-17/bug-691-workflow-publish-not-persisted.log), [bug-692-employee-update-not-persisted.log](evidence/s22-qa-2026-12-17/bug-692-employee-update-not-persisted.log), [bug-693-catalog-item-update-500.log](evidence/s22-qa-2026-12-17/bug-693-catalog-item-update-500.log) + [backend-tail](evidence/s22-qa-2026-12-17/bug-693-catalog-item-update-500-backend-tail.log), [bug-694](evidence/s22-qa-2026-12-17/bug-694-employee-campaigns-500.log), [bug-695](evidence/s22-qa-2026-12-17/bug-695-employee-onboarding-invites-500.log), [bug-696](evidence/s22-qa-2026-12-17/bug-696-employee-privacy-requests-500.log), [bug-697](evidence/s22-qa-2026-12-17/bug-697-employee-config-fields-500.log), [bug-698](evidence/s22-qa-2026-12-17/bug-698-module-error-params-module-key.log), [bug-699](evidence/s22-qa-2026-12-17/bug-699-manifest-route-deeplink-mismatch.log), [bug-700](evidence/s22-qa-2026-12-17/bug-700-inventory-url-duplicated.log), [bug-701](evidence/s22-qa-2026-12-17/bug-701-mobile-touch-targets-below-40.log), [bug-702](evidence/s22-qa-2026-12-17/bug-702-module-ui-missing-stable-ids.log), [bug-703](evidence/s22-qa-2026-12-17/bug-703-user-menu-switchers-missing-stable-ids.log).
- [qa-employee-me-observation.log](evidence/s22-qa-2026-12-17/qa-employee-me-observation.log) — 404 `/api/v1/employee/me` với admin chưa link employee, ghi nhận là negative dự kiến (không phải defect).
- W10 logs: [w10-backend-tests.log](evidence/w10-backend-tests.log), [w10-plugins-tests.log](evidence/w10-plugins-tests.log), [w10-boot-smoke.log](evidence/w10-boot-smoke.log), [w10-static-scan.log](evidence/w10-static-scan.log), [w10-web-build.log](evidence/w10-web-build.log).

## 8. Rủi ro tồn đọng và giới hạn

> **Ghi chú lịch sử (1.0):** rủi ro dưới đây là của lần chạy 1.0. Rủi ro/giới hạn/mục Blocked còn lại sau retest 1.1 nằm tại §11.6.

- **9 High đang mở** (BUG-689…697) thuộc các module form/workflow/employee/catalog: phải fix và QA retest trước khi xem xét DoD; không đóng Sprint khi còn Critical/High.
- **Medium/Low đang mở**: BUG-698 (params + raw placeholder), BUG-699 (deep link manifest), BUG-700 (URL inventory), BUG-701 (touch target), BUG-702 (stable ID module UI), BUG-703 (stable ID theme/language); đề xuất PM giao owner theo nhóm Core/module UI/shared.
- **Dirty-tracking còn lại (W10 §4.10 mục 5):** QA xác nhận thực tế BUG-690 (form), BUG-692 (employee), BUG-693 (catalog) đúng như rủi ro W10 đã ghi; cần rà soát toàn bộ đường reflection update/bulk còn lại (FormRepository, EmployeeRepository, CatalogPanacheExecutor) trước khi retest.
- **D-S22-PM-02 (đã biết):** log boot backend còn ERROR/WARN Hibernate metadata `Tenant-scoped connection requires an active JTA transaction` cho 10 PU; không chặn readiness nhưng làm log nhiễu; cần owner xử lý/ghi nhận chấp nhận.
- **Legacy:** `plugins/*/src/main/resources/META-INF/**` chưa sửa (W10 ghi rõ); schema `tenant_00000000_catalog` còn từ lịch sử V5, không dùng runtime; deploy/onprem legacy có thể còn tham chiếu, cần rà khi dọn sau cửa sổ rollback.
- **Attendance kiosk:** `plg_attendance_employee_refs` có 0 dòng và không có sync job (baseline BUG-186) → không kiểm được punch E2E; QA không tự SQL business insert; cần owner/baseline xử lý hoặc chấp nhận phạm vi.
- **Document-template verify:** token QR `dtv1` hợp lệ không được output API/rendered HTML phơi ra; QA chỉ kiểm invalid-token 404 + signed download; path valid-token dựa vào W10 `PublicSurfaceGapIntegrationTest` 2/2, chưa có bằng chứng browser thật.
- **Chưa chạy / Blocked:** `mvn test` full suite (QA dùng log W10), `npm run sme:up`/healthy 4/4/`sme:doctor` thực stack, backup/restore drill, đo RAM thật, UI platform admin/tenant module switch (không có super admin), tạo user không có `core:module:manage` (không có API tạo/mời user tenant trong scope), receipt inventory, luồng sâu office (edit/save/version/PDF), catalog import/export/relations, notification settings, regression đầy đủ mọi tính năng 10 module (QA tập trung tích hợp Sprint 22 + các luồng chính/seed thật).
- **NFR:** boot backend 71.475s > mục tiêu đề xuất ≤60s (W10 91.862s); RAM mới chỉ có static compose limit 3.375 GB, chưa đo RSS thật trên stack 4 container; host reference 4vCPU/8GB chưa chuẩn hóa.
- **Theme/console:** Chrome có log mạng “Failed to load resource” cho negative path dự kiến (409 dependency, 401/403 public, 404 form/doctpl); app console.error/pageerror = 0 ở module admin/module UIs; public form có console.error thật (BUG-689). Các ảnh Desktop trong lần chạy lại module UI được chụp khi preference theme tối của QA admin còn lưu (một số ảnh module có theme theo preference) — nội dung/flow không đổi; ảnh F-16 thể hiện rõ light/dark.
- **Phạm vi bằng chứng:** không có secret/token thật trong docs/evidence; credential local chỉ ở `.tmp/qa-s22-creds.json` ngoài repo docs; TR là canonical duy nhất, mọi retest cập nhật file này.

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **FAIL — QA không ký Pass** (9 High mở, 5 Medium, 1 Low; AC-S22-04/05/06/09 Fail, AC-S22-07 Blocked) — bản 1.0 (lịch sử) | `sdlc-qa` / 2026-12-17 | TR-S22-001 1.0; HEAD `453e9017` + working tree W1–W10 |
| QA sign-off (retest) | **PASS — QA verdict 1.1** (0 Critical/High mở; 2 Medium + 1 Low mở; xem caveat §11.1; 4 TC Blocked giữ nguyên) | `sdlc-qa` / 2026-12-17 | TR-S22-001 1.1 §11; HEAD `453e9017` + working tree fix round BUG-689…703 |
| QA sign-off (retest vòng 2) | **FAIL — QA verdict 1.2** (0 Critical / **5 High + 1 Low mới Open**: BUG-708/709/710/711/713 High, BUG-712 Low; AC-S22-07 Fail; Flow 11 Pass / 3 Fail / 2 Blocked; TC 16 Pass / 3 Fail / 2 Blocked; BUG-704…707 Verified/Done) — xem §12 | `sdlc-qa` / 2026-12-18 | TR-S22-001 1.2 §12; HEAD `453e9017` + working tree fix round 1/2; `npm run sme:up` thật Fail (BUG-708/709/710) |
| PM DoD | **Pending** — chờ PM review `REV-S22-001` và quyết định gate DoD trên verdict QA 1.1 | `sdlc-pm` / — | `REV-S22-001` chưa review |
| PM DoD (sau 1.2) | **Pending** — PM quyết định gate DoD trên verdict QA 1.2 (đề nghị QA: chưa đạt DoD do còn High mở + AC-S22-07 Fail, cần dev fix rồi retest 1.3) | `sdlc-pm` / — | `REV-S22-001` chưa cập nhật sau 1.2 |
| Customer acceptance | **Pending** — chưa ký | Khách hàng / — | Chưa có nguồn xác nhận |

QA chỉ ký vai trò QA theo kết quả thực tế; không ký thay PM/khách hàng, không tuyên bố Sprint Done/Approved.

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-qa` | HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted) | Lần chạy đầu: tạo TP-S22-001, chạy backend/browser/API thật Desktop+Mobile, 54 ảnh nhúng trong TR, 15 bug files BUG-689…703, log sanitized, `check-docs` PASS | **FAIL** — 0 Critical / 9 High / 5 Medium / 1 Low mở; TC 10 Pass / 7 Fail / 4 Blocked / 0 Not Run |
| 1.1 | 2026-12-17 | `sdlc-qa` | HEAD `453e9017` + working tree fix round `BUG-689…703` (uncommitted); artifact build lại sau fix (jar `23:00:37`, web dist `22:57`); DB `openerp_qa_s22` reset sạch + seed lại qua API | Retest trên baseline fix: xác nhận 15/15 bug cũ **Verified/Done**, chạy lại API 56 bước + Browser 31 bước Desktop/Mobile + E2E public form → outbox → workflow + DB read-only snapshot; tạo 3 bug mới BUG-704/705/706; 39 ảnh retest nhúng inline §11.5 (giữ nguyên 54 ảnh 1.0); cập nhật TP-S22-001 lên 1.1; `check-docs` PASS `errors: []` | **PASS** — 0 Critical / 0 High mở; 2 Medium (BUG-704, BUG-705) + 1 Low (BUG-706) Open; Flow 12 Pass / 0 Fail / 4 Blocked / 0 Not Run; TC 17 Pass / 0 Fail / 4 Blocked / 0 Not Run |
| 1.2 | 2026-12-18 | `sdlc-qa` | HEAD `453e9017` + working tree fix round 1/2 `BUG-689…707` (uncommitted); chạy thật `npm run sme:up` trên môi trường sạch (FAIL tại build web BUG-708); image `openerp/openerp-backend:sme-local` + DB mới `openerp` (volume `openerp-pgdata`) + Redis compose; QA fallback harness cho retest nghiệp vụ (khai báo minh bạch §12.2); web dist fix vòng 2 | Retest vòng 2: `npm run sme:up` thật (Fail), first-run/onboarding thật 16/16, smoke web/API 7/7 + Info, seed API 35 Pass/1 Fail (BUG-711)/2 Info, API 61/61/3 Info, browser 12/12 Desktop+Mobile, backup→restore drill thật + negative `TARGET_NOT_EMPTY`, cold boot đo 69s healthy, docker stats, F-05 platform admin 7 Pass/1 Fail (BUG-713)/2 Info, cập nhật BUG-704…707 Verified/Done, tạo mới BUG-708…713, 21 ảnh mới nhúng inline §12 (giữ nguyên 54 ảnh 1.0 + 39 ảnh 1.1), cập nhật TP-S22-001 1.2, `check-docs` Sprint 22 PASS `errors: []` (lệnh gộp thêm `docs/06_user_guides` exit 1 do 3 anchor lỗi có sẵn trong `sprint_13_inventory_user_guide.md` baseline, ngoài write scope QA — xem §12.10/§12.14) | **FAIL** — 0 Critical / **5 High Open (BUG-708, 709, 710, 711, 713)** + 1 Low Open (BUG-712); AC-S22-07 Fail; AC 6 Pass (05 caveat Low; 08 caveat anchor user guide Sprint 13 có sẵn) / 4 Fail (04, 06, 07, 09); Flow 11 Pass / 3 Fail / 2 Blocked / 0 Not Run; TC 16 Pass / 3 Fail / 2 Blocked / 0 Not Run |
| 1.3 | 2026-12-18 | `sdlc-qa` | HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2/3 `BUG-689…713` (uncommitted, QA không commit/push); chạy thật `npm run sme:up` trên volume Postgres sạch (volume QA 1.2 backup sang `openerp-pgdata-qa12-bak` rồi mới xoá), cụm compose 4 container thật, first-run trên DB sạch, backup→restore drill, F-05/F-13/F-09/QR; 32 ảnh nhúng inline + 24 log tại `evidence/s22-qa-2026-12-18-r3/` (giữ nguyên evidence 1.0/1.1/1.2) | Retest vòng 3: `npm run sme:up` exit 0 (4/4 healthy, `sme:status` yes, `sme:doctor` 13/13 PASS, fresh Flyway 79 → `v12.12.0` + 5 role control-plane, `/q/health/ready` 200 UP read+default+Redis); first-run 16/16, smoke 7/7, seed 42/42, API 61/61, browser 12/13, bug712 audit 2/4, F-05 25/25, F-13 17/17; **BUG-708, 709, 710, 711, 713 Verified/Done**; **BUG-712 Reopened (Low)** residual `workflow-screen-icon-13`; BUG-704…707 không hồi quy; backup→restore 155 bảng/818 dòng counts khớp + negative `TARGET_NOT_EMPTY`; RAM limit 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB; cold boot 134.280s (advisory >60s), warm 9.874s; F-09/TC-S22-013 vẫn Blocked baseline BUG-186; QR valid Not Run browser; **verdict QA 1.3 PASS** (AC 10 Pass; Flow 15 Pass / 0 Fail / 1 Blocked; TC 20 Pass / 0 Fail / 1 Blocked; 0 Critical/High mở) |

## 11. Retest TR-S22-001 1.1 (2026-12-17) — sau fix round BUG-689…703

### 11.1 Tóm tắt và verdict 1.1

**Verdict QA 1.1: PASS.** QA đã retest thật trên baseline fix round `BUG-689…703` (working tree HEAD `453e9017`, chưa commit; artifact backend/web build lại sau fix round), DB `openerp_qa_s22` reset sạch rồi seed lại **chỉ qua API chính thức**, backend Quarkus một artifact `:8090` + PostgreSQL 16/Redis thật (không H2/mock DB) + web dist same-origin `:4200`, Playwright Chromium Desktop `1440×1000` + Mobile `390×844`.

- **15/15 bug của 1.0 (BUG-689…703: 9 High, 5 Medium, 1 Low) retest Pass → chuyển Verified/Done**: public form không còn trắng trang/TypeError, mount `op-form-fill` và submit thành công Desktop + Mobile; form publish, workflow publish, employee update, catalog update versioning đều persisted thật (API + DB); 4 endpoint Employee hết 500; params `module` + `errors` + thông báo 409 i18n đúng; deep link manifest + redirect legacy, URL inventory sạch, touch target ≥40px/overflow 0, stable ID module UI + user menu/mobile drawer switchers có `#id` và thao tác được.
- **E2E xuyên module đạt**: submit public form từ browser → `module_outbox_events` có `form.response.submitted` `DELIVERED` → `ModuleEventRelayJob`/dispatcher tạo `plg_workflow_instances` mới (`trigger=EVENT`, `source_ref` trỏ đúng FormResponse, `COMPLETED`); UI workflow tab `Lượt chạy` và form `Câu trả lời` hiển thị dữ liệu.
- **Không còn Critical/High mở.** Còn **2 Medium + 1 Low mở** là defect mới phát hiện trong retest (không chặn luồng chính): **BUG-704** (Medium — `GET /api/v1/workflow/triggers` và `/workflow/instances/{id}` trả 200 nhưng body JSON hỏng do lộ field Hibernate; UI chi tiết lượt chạy báo lỗi), **BUG-705** (Medium — dictionary form được serve thiếu 13 key → trang lỗi public form hiện raw `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND`, bảng câu trả lời hiện raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`), **BUG-706** (Low — residual stable-ID: hamburger mobile + link drawer không `id`, 5 tab workflow không `id`, nút hành động bảng form trùng id tĩnh giữa các dòng).
- **Giữ nguyên Blocked**: F-05/TC-S22-009 (không có platform super admin), F-09/TC-S22-013 (punch attendance baseline BUG-186, `plg_attendance_employee_refs=0`), F-13/TC-S22-017 (không có API tạo/mời user tenant trong scope QA), F-14/TC-S22-018 (`sme:up`, healthy 4/4, backup/restore, đo RAM bị chặn bởi lệnh không đụng container `openerp-postgres-primary`/`openerp-redis`). Các Blocked này được ghi nhận là giới hạn, **không ghi Pass khống**.
- **Verdict chỉ là kết quả QA**: QA không ký thay PM/khách hàng, không tuyên bố Sprint Done/Approved/Closed. PM quyết định gate DoD trên cơ sở verdict 1.1 + điều kiện 0 Critical/High + các Medium/Low/Blocked nêu tại §11.6.

| Kết quả 1.1 | Giá trị |
| :--- | :--- |
| Tổng số flow / TC | 16 flow (F-01…F-16) / 21 TC (TC-S22-001…021) |
| Flow Pass / Fail / Blocked / Not Run | **12 / 0 / 4 / 0** (Blocked: F-05, F-09, F-13, F-14) |
| TC Pass / Fail / Blocked / Not Run | **17 / 0 / 4 / 0** (Blocked: TC-S22-009, 013, 017, 018) |
| Critical / High mở | **0 / 0** |
| Medium / Low mở | **2 / 1** — Medium: BUG-704, BUG-705; Low: BUG-706 (đều Open, tạo mới trong retest 1.1) |
| Bug 1.0 retest | **15 Verified/Done** (BUG-689…703) — không còn Open/In Review |
| AC | AC-S22-01…06, 08, 09, 10 **Pass** (AC-04/05/06/09 có caveat Medium/Low mở); AC-S22-07 **Blocked** |
| Baseline / build đã kiểm | HEAD `453e9017` + working tree fix round (1104 mục porcelain); jar app `2026-12-17T23:00:37`, web dist `22:57`; Flyway 79 migration → `v12.12.0`; boot 72.246s |
| Bằng chứng | 54 ảnh 1.0 (giữ nguyên) + **39 ảnh retest** nhúng inline §11.5 + 9 log retest sanitized `evidence/s22-qa-2026-12-17/retest/` |

Kết quả script thật của retest 1.1:

| Script / bước | Kết quả | Fail / ghi chú |
| :--- | :--- | :--- |
| `node scripts/qa/s22-retest-boot.mjs` | HEALTH 200 UP; BOOT 72.246s; first-run setup `TENANT_READY`; `SETUP_READY` 10/10 module; login TENANT_ADMIN 200; `/api/v1/modules` 10 ACTIVE; ui-manifest 12 screens; 4 legacy endpoint 404 | 0 Fail |
| `node scripts/qa/s22-api-seed.mjs` | 53 Pass / 0 Fail / 7 Info — seed qua API chính thức | 0 Fail |
| `node scripts/qa/s22-retest-api.mjs` | 56 check + 3 Info: **54 Pass / 2 Fail** | 2 Fail đều do **BUG-704**: `NEW-704` (`/workflow/triggers` JSON hỏng) và `E2E-5` (`/workflow/instances/{id}` JSON hỏng) |
| `node scripts/qa/s22-retest-browser.mjs` | 31 bước: **30 Pass / 1 Fail** | 1 Fail do **BUG-705**: `F07-689-2b` raw key `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND` trên trang lỗi public form |
| `node scripts/qa/s22-retest-extra.mjs` | Ghi log + ảnh đối chứng BUG-704 (API corrupt + UI run detail lỗi) và BUG-705 (diff dictionary serve vs nguồn) | — |
| `node scripts/qa/s22-retest-bug706-ids.mjs` | Audit DOM bổ sung BUG-706: workflow 5/5 tab thiếu `id`; form `form-screen-btn-4/5/6` ×5 mỗi id; hamburger mobile `id=null`; 5 link/drawer `id=null`; employee shadow DOM 15/15 control có `id` | — |
| Read-only psql snapshot (`default_transaction_read_only=on`) | `tenant_modules` 10 ACTIVE; outbox `form.response.submitted` DELIVERED=6 + `workflow.instance.completed` DELIVERED=6; form responses 6; workflow instances 6 COMPLETED; trigger đúng; employee name mới; field config; catalog 3 version; audit MODULE_DISABLE/ENABLE 4/4; RLS 121/155 bảng public enabled+forced; `openerp_app` NOSUPERUSER NOBYPASSRLS; baseline gates `platform_super_admins=0`, `plg_attendance_employee_refs=0` | — |

### 11.2 Baseline, môi trường, dữ liệu và lệnh đã chạy

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e90176b66d566a49a81dc422701544fd0111a`, working tree 1104 mục porcelain (Sprint 13 + Sprint 22 W1–W10 + fix round `BUG-689…703`), chưa commit. QA không commit/push/merge/tag/PR; không sửa code sản phẩm, frontend, config, migration (`V12*.sql`); chỉ ghi `08_testing/**`, `07_items/BUG-*.md` và script `scripts/qa/s22-*.mjs`. Giữ nguyên `openerp-postgres-primary`/`openerp-redis` suốt quá trình.
- **Artifact dưới test:** `src/backend/target/quarkus-app/quarkus-run.jar` (app jar `src/backend/target/quarkus-app/app/openerp-backend-1.0.0-SNAPSHOT.jar` mtime `2026-12-17T23:00:37`, build lại sau fix round); web dist `src/frontend/web/dist/web/browser` (index `22:57`, 10 module bundle `/modules/<key>/main.js`). QA không build lại backend/web trong retest.
- **Môi trường:** Windows 10, Git Bash, Node v24.15.0, JDK 21; PostgreSQL 16 container `openerp-postgres-primary` DB `openerp_qa_s22` reset sạch trước retest (Flyway 79 migration → `v12.12.0`); Redis container `openerp-redis`; backend local jar `:8090` với env theo TASK-697 §4.9.2 (tên biến: `QUARKUS_HTTP_PORT`, `QUARKUS_DATASOURCE_*`, `QUARKUS_REDIS_HOSTS`, `QUARKUS_MAILER_MOCK`, `OPENERP_STORAGE_*`, `DOCTPL_STORAGE_DIR`, `FORM_FILES_STORAGE_DIR`, `OPENERP_FRONTEND_URL`, `OPENERP_DEPLOYMENT_MODE`, `OPENERP_BOOTSTRAP_SECRET`; giá trị chỉ ở `.tmp/qa-s22-env.sh`, không copy vào docs/evidence); nginx tạm container `openerp-qa-s22-web-retest` `:4200` serve dist + proxy `/api` → `host.docker.internal:8090` (cấu hình `.tmp/nginx-s22-qa.conf`); Playwright Chromium Desktop `1440×1000` / Mobile `390×844` (isMobile, hasTouch, DSF 3).
- **Tenant / tài khoản:** `QA S22 Demo` (slug `qa-s22-demo`, tenant id `a5f78dea-ea41-49d3-943d-45c2ecec8854`), admin `qa-admin@example.com` `TENANT_ADMIN` (mật khẩu local tạm chỉ ở `.tmp/qa-s22-creds.json`, không ghi docs/evidence). `platform_super_admins=0`.
- **Dữ liệu seed retest (chỉ API chính thức):** org branch `QA-S22-BR`, dept `QA-S22-DEPT`; employee `S22EMP001`; kiosk `KIOSK-S22-01`; inventory warehouse `QA-S22-WH`, SKU `QA-S22-SKU`; catalog type `QA_S22_TYPE`, item `QA-S22-ITEM-01` (3 version sau retest: v1 seed, v2/v3 cập nhật); form `qa-s22-form` PUBLISHED + form nháp `qa-s22-draft-*` + form tạm publish/close; workflow definition `qa-s22-form-flow` + trigger `form.response.submitted` + definition thứ hai; template `QA_S22_TEMPLATE`; notification; office doc; in-app notification mới cho bước mark-read.
- **E2E public form → outbox → workflow (browser thật):** response `03c56962-9f42-4a1a-8ede-82836bee70a4` (Desktop) → outbox row `24706253-a92c-3913-8722-9b484bf8bd28` `form.response.submitted` `DELIVERED` attempts=0 → workflow instance `0953a5a2-1cd0-448e-8e0f-f842a6b598f2` `COMPLETED`, `trigger=EVENT`, `source_ref={"entity":"FormResponse","plugin":"form","aggregate_id":"03c56962-..."}`; ngoài ra API E2E response `4514ce20-6b07-49bd-8e92-3bdba6bf76f4` idempotent + instance `84ca2b00-6d39-4d00-b813-f2cab1a41157` — đối chứng tại [qa-retest-browser.log](evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log), [qa-retest-api.log](evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).

**Lệnh đã chạy / chưa chạy (retest 1.1)**

| Hạng mục | Lệnh / cách làm | Trạng thái | Kết quả thật |
| :--- | :--- | :--- | :--- |
| Reset DB QA | `DROP/CREATE DATABASE openerp_qa_s22 OWNER openerp` trước retest (container giữ nguyên) | Đã chạy | DB sạch, Flyway 79 migration → v12.12.0 |
| Boot backend + first-run | `s22-retest-boot.mjs` trên backend `:8090` (jar build lại sau fix, env QA) | Đã chạy | BOOT_SECONDS=72.246; health 200 UP; first-run `qa-s22-demo` + admin; `SETUP_READY` 10/10; 10 module ACTIVE; 4 legacy endpoint 404 |
| Web same-origin | container tạm `openerp-qa-s22-web-retest` `:4200` (dist mới + proxy `/api`) | Đã chạy | `GET /` 200; `/modules/<key>/main.js` 200/304; `/api` proxy OK |
| Seed API chính thức | `node scripts/qa/s22-api-seed.mjs` | Đã chạy | 53 Pass / 0 Fail / 7 Info — [qa-retest-api-seed.log](evidence/s22-qa-2026-12-17/retest/qa-retest-api-seed.log) |
| API/DB retest | `node scripts/qa/s22-retest-api.mjs` | Đã chạy | 54 Pass / 2 Fail (cả 2 do BUG-704) — [qa-retest-api.log](evidence/s22-qa-2026-12-17/retest/qa-retest-api.log) |
| Browser retest Desktop+Mobile | `node scripts/qa/s22-retest-browser.mjs` | Đã chạy | 30 Pass / 1 Fail (do BUG-705) — [qa-retest-browser.log](evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log); 39 ảnh retest |
| Bằng chứng bổ sung BUG-704/705 | `node scripts/qa/s22-retest-extra.mjs` | Đã chạy | Log + ảnh `retest-bug704-workflow-run-detail-error-desktop.png` |
| Audit DOM bổ sung BUG-706 | `node scripts/qa/s22-retest-bug706-ids.mjs` | Đã chạy | 5 tab workflow thiếu `id`; form id trùng ×5; hamburger/drawer link thiếu `id`; employee 15/15 có `id` |
| DB read-only snapshot | `docker exec -i openerp-postgres-primary psql -X -tA` với `default_transaction_read_only=on` | Đã chạy | [qa-retest-db-readonly-snapshot.log](evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log); không SQL business write |
| Static/infra retest | Kiểm tra HEAD, spec count, RLS, baseline gates | Đã chạy | 0 `.spec.ts`; RLS 121/155 bảng public enabled+forced; `platform_super_admins=0`; `plg_attendance_employee_refs=0` — [qa-retest-static-and-infra.log](evidence/s22-qa-2026-12-17/retest/qa-retest-static-and-infra.log) |
| Full backend tests / plugin tests / build web | `mvn test` / `build-web-sme.mjs` | **Không rerun** bởi QA | Dùng artifact/ log W10 + fix round do dev bàn giao; retest xác minh trên runtime thật |
| `sme:up` / healthy 4/4 / `sme:doctor` | `npm run sme:up`, `sme:doctor`, `sme:status` | **Không chạy** | Bị chặn bởi lệnh không đụng `openerp-postgres-primary`/`openerp-redis`; giữ Blocked như 1.0 |
| Backup/restore drill, đo RAM | `scripts/sme/backup.mjs`, `restore.mjs`, `docker stats` | **Không chạy** | Giữ Blocked; chỉ có static compose limits từ 1.0 |
| Platform admin UI / tenant module switch | `/platform/modules` | **Không chạy UI** | `platform_super_admins=0`; chỉ negative API 403 `PLATFORM_ACCESS_DENIED` (S-06 retest Pass) |
| Tạo user không có `core:module:manage` | API IAM | **Không chạy** | Không có API tạo/mời user tenant trong scope QA; giữ Blocked |
| Attendance punch E2E | Kiosk session + punch | **Không chạy** | `plg_attendance_employee_refs=0` (baseline BUG-186); kiosk session/scope mismatch retest Pass (B698-6) |
| `check-docs` | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | Đã chạy | PASS `errors: []` (sau cập nhật TR 1.1, TP 1.1, bug files) |

### 11.3 Bug retest và bug mới

**Bug 1.0 (15) — retest trên baseline fix:**

| ID | Severity | Trạng thái 1.0 | Trạng thái 1.1 | Bằng chứng chính (log / ảnh) | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-689](../07_items/BUG-689_public_form_page_blank_typeerror.md) | High | Open | **Verified/Done** | `F07-689-1/2/3`; B690-1…14; ảnh Hình 79–82, 91–92 | Lỗi gốc hết; raw key trang lỗi theo dõi tại BUG-705 |
| [BUG-690](../07_items/BUG-690_form_publish_not_persisted.md) | High | Open | **Verified/Done** | B690-1…14 Pass; DB `PUBLISHED`; `F06-690-1`; ảnh Hình 72 | Publish/close/409/404/draft đều đúng |
| [BUG-691](../07_items/BUG-691_workflow_publish_noop.md) | High | Open | **Verified/Done** | B691-1…3, 5…7 Pass; trigger DB đúng; `F06-691-1`; ảnh Hình 73 | Defect JSON `/triggers` & `/instances/{id}` tách BUG-704 |
| [BUG-692](../07_items/BUG-692_employee_update_not_persisted.md) | High | Open | **Verified/Done** | B692-1…4 Pass; DB tên mới; `F06-694-1`; ảnh Hình 69 | Ghi chú `/employee/me` 404 không chặn luồng |
| [BUG-693](../07_items/BUG-693_catalog_item_update_500.md) | High | Open | **Verified/Done** | B693-1…4 Pass; v3; DB 3 dòng; `F06-693-1`; ảnh Hình 71 | Versioning đúng, bản cũ đóng |
| [BUG-694](../07_items/BUG-694_employee_campaigns_list_500.md) | High | Open | **Verified/Done** | B694-1/2 Pass; `F06-694-1`; ảnh Hình 69 | Hết 500, create+list OK |
| [BUG-695](../07_items/BUG-695_employee_onboarding_invites_500.md) | High | Open | **Verified/Done** | B695-1/2 Pass; `F06-694-1`; ảnh Hình 69 | Hết 500, create+list OK |
| [BUG-696](../07_items/BUG-696_employee_privacy_requests_500.md) | High | Open | **Verified/Done** | B696-1/2 Pass; `F06-694-1`; ảnh Hình 69 | Hết 500, create+list OK |
| [BUG-697](../07_items/BUG-697_employee_config_fields_500.md) | High | Open | **Verified/Done** | B697-1…3 Pass; `F06-697-1`; ảnh Hình 70 | Insert/update persisted, UI F5 giữ giá trị |
| [BUG-698](../07_items/BUG-698_module_error_params_module_key_and_raw_placeholder.md) | Medium | Open | **Verified/Done** | B698-1…6 Pass; `F03-02/03`; ảnh Hình 58–61 | `params.module` + `errors[0].params.module` + thông báo 409 i18n đầy đủ |
| [BUG-699](../07_items/BUG-699_manifest_routes_deeplink_not_found.md) | Medium | Open | **Verified/Done** | S-04; `F06-699-1…4`; ảnh Hình 62–65 | Route chuẩn `/apps/org-structure`, `/apps/office-webapp`; legacy redirect + F5 |
| [BUG-700](../07_items/BUG-700_inventory_url_duplicated_apps_inventory.md) | Medium | Open | **Verified/Done** | `F06-700-1…5`; ảnh Hình 66–68, 89 | URL sạch, F5/Back/nav tab ổn |
| [BUG-701](../07_items/BUG-701_mobile_touch_targets_below_40px.md) | Medium | Open | **Verified/Done** | `F04-701-mobile`; ảnh Hình 85–89 | 9 module mobile overflow=0, 0 control <40px |
| [BUG-702](../07_items/BUG-702_module_ui_missing_stable_ids.md) | Medium | Open | **Verified/Done** | `F06-702-org` 18/18; `F06-702-notif` 5/5; ảnh Hình 74, 75, 86, 88 | Residual workflow tab/form row ids tách BUG-706 |
| [BUG-703](../07_items/BUG-703_user_menu_switchers_missing_stable_ids.md) | Low | Open | **Verified/Done** | `F16-703-desktop`, `F16-703-mobile-nav`; ảnh Hình 76–78, 90 | Switcher theme/language có `id`; hamburger/drawer link tách BUG-706 |

**Bug mới phát hiện trong retest 1.1 (3) — tất cả Open, QA không sửa code:**

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-704](../07_items/BUG-704_workflow_serialization_corrupt_json.md) | **Medium** | `GET /api/v1/workflow/triggers` và `GET /api/v1/workflow/instances/{id}` trả HTTP 200 nhưng body ~139 KB JSON hỏng do lộ field Hibernate (`$$_hibernate_*`) + envelope `INTERNAL_SERVER_ERROR` nối cuối; UI chi tiết lượt chạy báo `Không tải được tiến trình lượt chạy.` | Gọi 2 endpoint với token tenant; mở `/settings/apps/workflow` → `Lượt chạy` → `Mở` | JSON hợp lệ chỉ field nghiệp vụ; UI xem được chi tiết / body không parse được, lộ field Hibernate, UI báo lỗi | Open | — (retest 1.1 Fail `NEW-704`, `B691-4`, `E2E-5`; ảnh Hình 93) |
| [BUG-705](../07_items/BUG-705_form_i18n_served_dictionary_missing_keys.md) | **Medium** | `/modules/form/i18n/{vi,en}.json` được serve thiếu 13 key so với `plugins/form/web/src/i18n/*.json` (`FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_RESPONSE_ENTITY_EVENT`, 10 key `PLUGIN_FORM_ENTITY_WRITE_STATUS_*`/`*_HINT`); trang lỗi public form và bảng câu trả lời form hiện raw key | Mở form nháp `/public/forms/qa-s22-demo/<draft-slug>`, slug không tồn tại; `/settings/apps/form` → `Câu trả lời`; tải `/modules/form/i18n/{vi,en}.json` | Thông báo/nhãn i18n đầy đủ / raw `FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED` | Open | — (retest 1.1 Fail `F07-689-2b`; ảnh Hình 81, 82, 84) |
| [BUG-706](../07_items/BUG-706_residual_stable_id_gaps.md) | **Low** | Residual stable-ID ngoài phạm vi BUG-702/703: hamburger topbar mobile + 5 link/đăng xuất drawer không `id`; 5/5 tab workflow không `id`; nút hành động bảng form `form-screen-btn-4/5/6` trùng id ×5 mỗi id giữa 5 dòng | Audit DOM Desktop `/settings/apps/workflow`, `/settings/apps/form`; Mobile `/settings/modules` + mở drawer | Mọi control có `id` ổn định, duy nhất / thiếu `id` hoặc trùng `id`; QA phải fallback text/aria/row scope | Open | — (log `bug-706-residual-stable-id-gaps.log`; ảnh Hình 73, 72, 90) |

**Tổng hợp trạng thái bug sau retest 1.1:** 0 Critical; **0 High mở**; **2 Medium mở** (BUG-704, BUG-705); **1 Low mở** (BUG-706); **15 bug cũ Verified/Done** (BUG-689…703). Các bug Verified/Done do QA xác nhận Pass trên baseline fix; PM là người quyết định đóng item.

### 11.4 AC, TC, Flow cập nhật

**AC — kết quả 1.1:**

| AC | Business flow | TC | Kết quả 1.1 | Ghi chú / bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S22-01 | F-01 Monolith boot + API 10 module cùng JVM | TC-001, 002, 010, 018 | **Pass** | Boot lại DB sạch 72.246s; health 200 UP; 10 module ACTIVE; 4 legacy endpoint 404; ma trận 10 module desktop render/bundle 200; `qa-retest-boot.log`, `qa-retest-static-and-infra.log` |
| AC-S22-02 | F-01/F-15 Bỏ gRPC/Kafka/plugin runtime/lifecycle cũ | TC-002, 010, 018, 019 | **Pass** | S-05 4 legacy endpoint 404/401/405 không còn 200; 0 request plugin runtime trên module pages; static scan/ W10 giữ nguyên |
| AC-S22-03 | F-15/F-16 Schema thống nhất + RLS + migration | TC-020 | **Pass** | DB read-only retest: 155 bảng public, 121 RLS enabled + 121 forced; `openerp_app` NOSUPERUSER/NOBYPASSRLS; Flyway 79 → `v12.12.0`; W10 logs giữ nguyên |
| AC-S22-04 | F-02/F-03/F-05/F-13 ModuleRegistry, toggle, dependency, permission, audit, UI admin | TC-002…009, 017 | **Pass (có caveat)** | BUG-698 Verified: 409 dependency + 403 disabled + audit + UI i18n + bật/tắt inventory Pass; S-03/S-06 Pass; **Blocked** phần permission-negative user (TC-017, không có API tạo user trong scope) |
| AC-S22-05 | F-02…F-07/F-10/F-11/F-16 Web app 10 module UI, deep link, i18n, stable ID, data-view, Desktop+Mobile | TC-003…011, 014, 017, 021 | **Pass (có caveat)** | BUG-698/699/700/701/702/703 Verified; 10 module desktop render sạch; mobile 9 module overflow 0/touch ≥40; deep link + legacy redirect Pass; **caveat Medium BUG-705** (raw key trên đường lỗi public form + cột trạng thái ghi entity bảng câu trả lời form) và **Low BUG-706** (residual stable ID) |
| AC-S22-06 | F-03, F-06…F-12, F-16 Giữ đủ nghiệp vụ 10 module, không hồi quy | TC-007, 010…016, 021 | **Pass (có caveat)** | BUG-689…697 Verified: form publish/submit, workflow publish/trigger, employee update/campaigns/invites/privacy/config, catalog versioning Pass; E2E form → outbox → workflow instance Pass; **caveat Medium BUG-704** (workflow triggers list + run detail API hỏng); attendance punch vẫn Blocked (baseline BUG-186) |
| AC-S22-07 | F-14 Hạ tầng SME tối giản 4 container, health, startup, backup/restore, RAM | TC-001, 018 | **Blocked** | Retest chỉ xác nhận boot backend :8090 72.246s > mục tiêu ≤60s; `sme:up`/healthy 4/4/backup-restore/RAM chưa chạy (không đụng container DB/Redis nền) — giữ Blocked như 1.0, không báo Pass |
| AC-S22-08 | F-15 Tài liệu/quy chuẩn đồng bộ, check-docs | TC-019 (và W-DOC ngoài write scope QA) | **Pass** | `check-docs` Sprint 22 PASS `errors: []` sau cập nhật 1.1; docs/rules/guides W-DOC hiện diện; QA không review thay PM/Architect |
| AC-S22-09 | F-15/F-16 An toàn & chất lượng, test thật, không `.spec.ts`, E2E Desktop/Mobile, 0 Critical/High mở | TC-004…021 | **Pass (có caveat)** | 0 Critical/High mở; 15 bug cũ Verified; còn BUG-704/705 Medium + BUG-706 Low mở và 4 TC Blocked được ghi nhận; 0 `.spec.ts`; 1 TR canonical; không secret trong docs/evidence |
| AC-S22-10 | F-15 Ràng buộc thực hiện: không revert Sprint 13, không commit/push, check-docs Pass, đúng write scope | TC-019 | **Pass** | HEAD vẫn `453e9017`; không commit/push/merge/tag/PR; QA chỉ ghi `08_testing/**`, `07_items/BUG-*.md`, `scripts/qa/s22-*.mjs`; không sửa `V12*.sql`/code/frontend/config; DB/Redis container không bị dừng/xóa |

**Ma trận TC → kết quả 1.1:**

| TC | Flow | AC | Kết quả 1.1 | Ghi chú / bằng chứng retest |
| :--- | :--- | :--- | :--- | :--- |
| TC-S22-001 | F-01 | AC-S22-01, 02, 07 | **Pass** | Boot lại jar sau fix trên DB reset: 79 migration → v12.12.0, 72.246s, `/q/health/ready` 200 UP (DB/Redis), log vẫn có D-S22-PM-02 (30 dòng Hibernate metadata, không chặn readiness) — `qa-retest-boot.log` |
| TC-S22-002 | F-01 | AC-S22-01, 02, 04 | **Pass** | S-01…S-06: no-auth `/modules` 401; token tenant `/platform/modules` 403 `PLATFORM_ACCESS_DENIED`; 10 module ACTIVE; ui-manifest contract 1.0 route chuẩn; 4 legacy endpoint 404 — `qa-retest-api.log` |
| TC-S22-003 | F-02 | AC-S22-04, 05 | **Pass** | `F02-01/02`: login page stable IDs, đăng nhập TENANT_ADMIN → `/dashboard` — Hình 55, 56 |
| TC-S22-004 | F-03 | AC-S22-04, 05, 09 | **Pass** | `F03-01`: 10 module rows, sort URL state, context menu 5 item, Escape đóng; regress module admin không hồi quy — Hình 57 |
| TC-S22-005 | F-03/F-04 | AC-S22-04, 05 | **Pass** | Context menu/drawer/Escape F03-01 Pass; mobile module admin drawer giữ Pass từ 1.0 (không hồi quy quan sát ở `F16-703-mobile-nav`) — Hình 57, 90 |
| TC-S22-006 | F-03 | AC-S22-04 | **Pass** | BUG-698 Verified: 409 `MODULE_DEPENDENCY_CONFLICT` có `params.module=org-structure`, `params.dependents`, `errors[0].params.module`; DB giữ ACTIVE; UI thông báo đã nội suy đủ tên module (`F03-02`) — Hình 58 |
| TC-S22-007 | F-03/F-13 | AC-S22-04, 05, 06 | **Pass** | BUG-698 Verified: tắt inventory qua UI → toast i18n, badge TẠM DỪNG, route disabled i18n, API 403 `MODULE_DISABLED_FOR_TENANT` `params.module` + `errors`, audit tăng, DB INACTIVE; bật lại → ACTIVE, audit tăng, API 200 (`F03-03`, B698-3…5) — Hình 59–61 |
| TC-S22-008 | F-04 | AC-S22-04, 05 | **Pass** | Mobile module admin Pass từ 1.0; retest mobile xác nhận overflow=0/touch ≥40 ở 9 module UI và drawer mobile thao tác bằng `#id` (`F04-701-mobile`, `F16-703-mobile-nav`) — Hình 85–90 |
| TC-S22-009 | F-05 | AC-S22-01, 04 | **Blocked** | Negative API 403 Pass (S-06 retest); `platform_super_admins=0` → không có tài khoản platform để chạy UI `/platform/modules` — Blocked như 1.0 |
| TC-S22-010 | F-06 | AC-S22-01, 02, 05 | **Pass (caveat BUG-706)** | BUG-699/700/701/702 Verified: deep link `/apps/org-structure`, `/apps/office-webapp` + legacy redirect + F5 Pass; URL inventory sạch + Back/F5; touch ≥40/overflow 0 mobile; stable ID org 18/18 + notification 5/5; 10 module desktop render/bundle 200/0 5xx/0 console/0 plugin runtime; **caveat Low BUG-706** (5 tab workflow, row button form trùng id, hamburger mobile) — Hình 62–75, 85–89 |
| TC-S22-011 | F-07 | AC-S22-05, 06, 09 | **Pass (caveat BUG-705)** | BUG-689 Verified: public form Desktop + Mobile mount `op-form-fill`, `GET /api/v1/form/public/forms/qa-s22-form` 200, fill + submit 200 thành công, 0 console.error; negative không trắng/crash; **caveat Medium BUG-705**: raw key `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND` trên tiêu đề lỗi (`F07-689-2b` Fail) — Hình 79–82, 91–92 |
| TC-S22-012 | F-08 | AC-S22-06, 09 | **Pass (caveat BUG-704)** | BUG-690/691 Verified: form publish lưu DB; workflow publish PUBLISHED + `published_at`; E2E submit public form (API + browser) → `module_outbox_events` `form.response.submitted` DELIVERED → `plg_workflow_instances` tạo mới `EVENT`/`COMPLETED`; UI tab `Lượt chạy` + form `Câu trả lời` hiển thị; **caveat Medium BUG-704**: `/workflow/triggers` và `/workflow/instances/{id}` body JSON hỏng, UI mở chi tiết lượt chạy báo lỗi (`E2E-5`, `NEW-704`) — Hình 73, 83, 84, 93 |
| TC-S22-013 | F-09 | AC-S22-06, 09 | **Blocked** | Kiosk public session 200 + scope mismatch 403 Pass (B698-6); `plg_attendance_employee_refs=0` (baseline BUG-186) → không chạy được punch E2E — Blocked như 1.0 |
| TC-S22-014 | F-10 | AC-S22-05, 06 | **Pass** | Retest inventory: `/settings/apps/inventory` → `/stock` URL sạch, `/warehouses` hiển thị `QA-S22-WH`, `/skus` hiển thị `QA-S22-SKU`, navbar tab ids + Back + F5 Pass (`F06-700-1…5`) — Hình 66–68, 89 |
| TC-S22-015 | F-11 | AC-S22-06 | **Pass** | Giữ Pass từ 1.0 (template/render/signed download/verify-invalid; W10 valid-token integration test là bằng chứng bổ trợ); không có thay đổi fix round trên luồng doctpl; giới hạn token QR hợp lệ không phơi ra vẫn giữ |
| TC-S22-016 | F-12 | AC-S22-06 | **Pass** | BUG-692/693/694…697 Verified: employee update persisted DB + UI; catalog update v3 + UI; 4 endpoint Employee 200 + UI không 500; org/notification/office giữ Pass từ 1.0; `F06-694-1`, `F06-697-1`, `F06-693-1` — Hình 69–71 |
| TC-S22-017 | F-13 | AC-S22-04, 09 | **Blocked** | Phần disabled state Pass (B698-3…5, `F03-03`); phần user không có `core:module:manage` vẫn Not Run (không có API mời/tạo user tenant trong scope QA, không SQL write đổi role) — Blocked như 1.0 |
| TC-S22-018 | F-14 | AC-S22-01, 02, 07, 10 | **Blocked** | Giữ Blocked như 1.0: `sme:up`/healthy 4/4, backup/restore drill, đo RAM không chạy do lệnh không đụng `openerp-postgres-primary`/`openerp-redis`; retest xác nhận boot 72.246s > mục tiêu ≤60s |
| TC-S22-019 | F-15 | AC-S22-02, 08, 09, 10 | **Pass** | 0 `.spec.ts`; `check-docs` PASS `errors: []`; 0 secret/token trong docs/evidence; HEAD vẫn `453e9017`, working tree không commit/push; write scope đúng — `qa-retest-static-and-infra.log` |
| TC-S22-020 | F-15/F-16 | AC-S22-03, 09 | **Pass** | DB read-only retest: 155 bảng public, 121 RLS enabled + 121 forced, `openerp_app` NOSUPERUSER NOBYPASSRLS; Flyway 79 → v12.12.0; giữ đối chiếu W10 logs RLS/migrator — `qa-retest-db-readonly-snapshot.log` |
| TC-S22-021 | F-16 | AC-S22-05, 09 | **Pass (caveat BUG-705, BUG-706)** | BUG-698/703 Verified: user menu theme modes + selects có `id`, đổi dark/light + language vi/en bằng `#id`, Escape đóng drawer, mobile drawer switchers đổi theme/language bằng `#id`, 0 id trùng; **caveat**: raw key ở trang lỗi public form (BUG-705) và residual ID hamburger/link drawer/tab workflow/row button form (BUG-706) — Hình 76–78, 90 |

**Tổng hợp Flow — kết quả 1.1:**

| Flow | Kết quả 1.1 | Ghi chú ngắn |
| :--- | :--- | :--- |
| F-01 Khởi động monolith, API surface, loại bỏ plugin runtime | **Pass** | S-01…S-06; legacy 404; 10 module ACTIVE; TC-001/002 |
| F-02 First-run/đăng nhập → dashboard → menu Modules | **Pass** | `F02-01/02`; Hình 55–56 |
| F-03 Module admin Desktop: Data View, URL state, context menu, drawer, 409 dependency, toggle inventory | **Pass** | BUG-698 Verified; `F03-01/02/03`; Hình 57–61 |
| F-04 Module admin Mobile 390×844 | **Pass** | Giữ Pass 1.0 + retest mobile overflow/touch/drawer (`F04-701-mobile`, `F16-703-mobile-nav`) |
| F-05 Platform module admin & tenant module switch | **Blocked** | `platform_super_admins=0` — giữ Blocked 1.0 |
| F-06 10 module UI entry, bundle tĩnh same-origin, deep link | **Pass (caveat BUG-706)** | BUG-699/700/701/702 Verified; 10/10 desktop render; caveat ID residual |
| F-07 Public form end-to-end Desktop + Mobile | **Pass (caveat BUG-705)** | BUG-689 Verified; submit thật Desktop+Mobile; raw key lỗi theo dõi BUG-705 |
| F-08 Workflow + outbox in-process | **Pass (caveat BUG-704)** | BUG-690/691 Verified; outbox DELIVERED + instance mới; run detail API lỗi theo dõi BUG-704 |
| F-09 Attendance + org directory + kiosk public | **Blocked** | `plg_attendance_employee_refs=0` baseline BUG-186 |
| F-10 Inventory end-to-end (warehouse + SKU + UI) | **Pass** | `F06-700-1…5`; URL sạch; dữ liệu QA-S22-WH/SKU |
| F-11 Document-template + render + signed download + public verify | **Pass** | Giữ Pass 1.0; không hồi quy từ fix round |
| F-12 Catalog / Organization / Employee / Notification / Office basic | **Pass** | BUG-692/693/694…697 Verified; UI + API + DB khớp |
| F-13 Module disabled state (UI/API/permission) | **Blocked** | Disabled state Pass; permission-negative user Blocked như 1.0 |
| F-14 Hạ tầng / NFR SME tối giản | **Blocked** | Không chạy `sme:up`/backup/RAM; boot 72.246s > 60s |
| F-15 Kiểm tra tĩnh / đối chứng | **Pass** | 0 `.spec.ts`; check-docs PASS; không secret |
| F-16 Cross-cutting i18n vi/en, theme sáng/tối, Escape, stable ID | **Pass (caveat BUG-705, BUG-706)** | BUG-703 Verified; raw key + ID residual theo dõi BUG-705/706 |

**Tổng hợp:** Flow 12 Pass / 0 Fail / 4 Blocked / 0 Not Run; TC 17 Pass / 0 Fail / 4 Blocked / 0 Not Run; AC 9 Pass (AC-04/05/06/09 có caveat Medium/Low mở) / 0 Fail / 1 Blocked (AC-S22-07).

### 11.5 Evidence retest 1.1 (39 ảnh nhúng inline)

Tất cả ảnh dưới đây được chụp mới trong lần chạy retest 1.1 trên đúng baseline fix (Chromium, full viewport), lưu trong `evidence/s22-qa-2026-12-17/retest/` và nhúng trực tiếp trong TR; **54 ảnh của bản 1.0 trong `evidence/s22-qa-2026-12-17/` được giữ nguyên, không ghi đè/xóa** (Hình 1–54 ở §4).

**F-02 — Đăng nhập và dashboard retest**

![Hình 55 — F-02 retest — Trang đăng nhập Desktop](evidence/s22-qa-2026-12-17/retest/retest-f02-login-desktop.png)

*Hình 55 — F-02 retest — Trang đăng nhập Desktop (`1440×1000`), stable ID `#auth-login-*`.*

![Hình 56 — F-02 retest — Dashboard sau đăng nhập Desktop](evidence/s22-qa-2026-12-17/retest/retest-f02-dashboard-desktop.png)

*Hình 56 — F-02 retest — Dashboard sau đăng nhập `TENANT_ADMIN` tenant `QA S22 Demo`.*

**F-03 — Module admin: dependency 409 i18n, tắt/bật inventory, disabled route, audit**

![Hình 57 — F-03 retest — Danh sách 10 phân hệ Desktop](evidence/s22-qa-2026-12-17/retest/retest-f03-module-admin-list-desktop.png)

*Hình 57 — F-03 retest — Danh sách 10 phân hệ ACTIVE, Data View + context menu/Escape không hồi quy.*

![Hình 58 — F-03 retest — Thông báo 409 dependency đã nội suy tên phân hệ](evidence/s22-qa-2026-12-17/retest/retest-f03-dependency-409-desktop.png)

*Hình 58 — F-03 retest — 409 `MODULE_DEPENDENCY_CONFLICT`: thông báo i18n đầy đủ “Không thể tắt phân hệ Cơ cấu tổ chức: đang được phân hệ Quy trình, Nhân sự, Chấm công, Mẫu tài liệu sử dụng.”; API trả `params.module` + `errors`.*

![Hình 59 — F-03 retest — Inventory bị tắt hiển thị badge TẠM DỪNG](evidence/s22-qa-2026-12-17/retest/retest-f03-inventory-disabled-list-desktop.png)

*Hình 59 — F-03 retest — Sau khi tắt inventory qua UI: badge `TẠM DỪNG`, toast i18n, audit `MODULE_DISABLE` tăng.*

![Hình 60 — F-03 retest — Route module bị tắt hiển thị thông báo i18n](evidence/s22-qa-2026-12-17/retest/retest-f03-module-disabled-route-desktop.png)

*Hình 60 — F-03 retest — Route `/settings/apps/inventory` khi module bị tắt: thông báo i18n “Phân hệ này đang tắt cho doanh nghiệp của bạn. Liên hệ quản trị viên để bật lại.”*

![Hình 61 — F-03 retest — Inventory bật lại ĐANG HOẠT ĐỘNG](evidence/s22-qa-2026-12-17/retest/retest-f03-inventory-reenabled-desktop.png)

*Hình 61 — F-03 retest — Bật lại inventory: badge `ĐANG HOẠT ĐỘNG`, API 200, audit `MODULE_ENABLE` tăng.*

**F-06 — Deep link manifest, legacy redirect, inventory URL sạch, module UI + stable ID**

![Hình 62 — F-06 retest — Deep link /apps/org-structure Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-deeplink-desktop.png)

*Hình 62 — F-06 retest — Deep link manifest `/apps/org-structure` mở đúng màn hình org-structure (`/settings/apps/org-structure`, không not-found; dữ liệu QA-S22-BR/DEPT).*

![Hình 63 — F-06 retest — Legacy /apps/organization redirect Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-org-legacy-redirect-desktop.png)

*Hình 63 — F-06 retest — Legacy `/apps/organization` redirect `/settings/apps/org-structure`, F5 giữ màn hình.*

![Hình 64 — F-06 retest — Deep link /apps/office-webapp Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-office-webapp-deeplink-desktop.png)

*Hình 64 — F-06 retest — Deep link manifest `/apps/office-webapp` mở đúng module office-webapp.*

![Hình 65 — F-06 retest — Legacy /apps/office redirect Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-office-legacy-redirect-desktop.png)

*Hình 65 — F-06 retest — Legacy `/apps/office` redirect `/settings/apps/office-webapp`.*

![Hình 66 — F-06 retest — Inventory /stock URL sạch Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-stock-desktop.png)

*Hình 66 — F-06 retest — `/settings/apps/inventory` → `/settings/apps/inventory/stock` (URL sạch, không lặp `apps/inventory`).*

![Hình 67 — F-06 retest — Inventory /warehouses URL sạch Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-warehouses-desktop.png)

*Hình 67 — F-06 retest — `/settings/apps/inventory/warehouses` hiển thị kho `QA-S22-WH`; F5 giữ URL/dữ liệu.*

![Hình 68 — F-06 retest — Inventory /skus URL sạch Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-skus-desktop.png)

*Hình 68 — F-06 retest — `/settings/apps/inventory/skus` hiển thị SKU `QA-S22-SKU`; navbar tab có `id` + Back hoạt động.*

![Hình 69 — F-06 retest — Employee Desktop với tên đã cập nhật](evidence/s22-qa-2026-12-17/retest/retest-f06-employee-desktop.png)

*Hình 69 — F-06 retest — Employee Desktop: tên `Nguyễn Văn QA S22 Đã Cập Nhật` hiển thị từ DB, không còn 500 ở campaigns/onboarding-invites/config-fields/privacy.*

![Hình 70 — F-06 retest — Employee cấu hình trường Desktop](evidence/s22-qa-2026-12-17/retest/retest-f06-employee-field-config-desktop.png)

*Hình 70 — F-06 retest — Employee cấu hình trường: toggle + lưu (`PUT` 200) + F5 giữ giá trị.*

![Hình 71 — F-06 retest — Catalog Desktop với item đã cập nhật v3](evidence/s22-qa-2026-12-17/retest/retest-f06-catalog-desktop.png)

*Hình 71 — F-06 retest — Catalog Desktop hiển thị item `QA-S22-ITEM-01` version 3 tên đã cập nhật.*

![Hình 72 — F-06 retest — Form module Desktop với form PUBLISHED](evidence/s22-qa-2026-12-17/retest/retest-f06-form-desktop.png)

*Hình 72 — F-06 retest — Form module Desktop hiển thị `qa-s22-form` badge `PUBLISHED`.*

![Hình 73 — F-06 retest — Workflow module Desktop với flow PUBLISHED](evidence/s22-qa-2026-12-17/retest/retest-f06-workflow-desktop.png)

*Hình 73 — F-06 retest — Workflow module Desktop: tab `Luồng` hiển thị `qa-s22-form-flow` PUBLISHED (tab chưa có `id` — BUG-706).*

![Hình 74 — F-06 retest — Org-structure Desktop stable ID](evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-desktop.png)

*Hình 74 — F-06 retest — Org-structure Desktop: 18/18 control tương tác có `id` ổn định, 0 trùng.*

![Hình 75 — F-06 retest — In-app notification Desktop mark-read bằng #id](evidence/s22-qa-2026-12-17/retest/retest-f06-in-app-notification-desktop.png)

*Hình 75 — F-06 retest — In-app notification Desktop: 5/5 control có `id`; mark-read qua `#in-app-notification-notification-screen-item-…-mark-read` trả 200.*

**F-16 — User menu/theme/i18n và mobile nav drawer**

![Hình 76 — F-16 retest — User menu Desktop đầy đủ stable ID](evidence/s22-qa-2026-12-17/retest/retest-f16-user-menu-ids-desktop.png)

*Hình 76 — F-16 retest — User menu Desktop: 3 nút mode + các select theme/shape/layout/language có `id`; 0 id trùng.*

![Hình 77 — F-16 retest — Theme tối áp dụng từ user menu](evidence/s22-qa-2026-12-17/retest/retest-f16-theme-dark-desktop.png)

*Hình 77 — F-16 retest — Đổi theme tối bằng `#core-user-menu-theme-mode-dark`, áp dụng đúng.*

![Hình 78 — F-16 retest — Module admin tiếng Anh sau chuyển ngôn ngữ](evidence/s22-qa-2026-12-17/retest/retest-f16-module-admin-en-desktop.png)

*Hình 78 — F-16 retest — Chuyển ngôn ngữ EN bằng `#core-user-menu-language`, nhãn module admin hiển thị tiếng Anh.*

**F-07 — Public form Desktop: render, submit thành công, negative path**

![Hình 79 — F-07 retest — Public form Desktop render](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-desktop.png)

*Hình 79 — F-07 retest — Public form Desktop: `op-form-fill` mount trong `#public-form-fill`, tiêu đề form hiển thị, `GET /api/v1/form/public/forms/qa-s22-form` 200.*

![Hình 80 — F-07 retest — Public form Desktop submit thành công](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-success-desktop.png)

*Hình 80 — F-07 retest — Public form Desktop submit thành công (`POST .../submit` 200, hiển thị xác nhận/response ref), 0 `console.error`.*

![Hình 81 — F-07 retest — Public form Desktop form chưa publish (raw key FORM_NOT_PUBLISHED)](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-unpublished-error-desktop.png)

*Hình 81 — F-07 retest — Negative form nháp: không trắng trang/crash (BUG-689 hết) nhưng tiêu đề lỗi hiện raw `FORM_NOT_PUBLISHED` thay vì chuỗi i18n — **BUG-705**.*

![Hình 82 — F-07 retest — Public form Desktop slug không tồn tại (raw key FORM_NOT_FOUND)](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-notfound-error-desktop.png)

*Hình 82 — F-07 retest — Negative slug không tồn tại: hiển thị raw `FORM_NOT_FOUND` — **BUG-705**.*

**F-08 — Workflow runs + form responses + lỗi chi tiết lượt chạy (BUG-704)**

![Hình 83 — F-08 retest — Workflow tab Lượt chạy hiển thị instance tạo từ form](evidence/s22-qa-2026-12-17/retest/retest-f06-workflow-runs-desktop.png)

*Hình 83 — F-08 retest — Tab `Lượt chạy` hiển thị 6 lượt chạy gồm instance tạo mới từ outbox `form.response.submitted`.*

![Hình 84 — F-08 retest — Form tab Câu trả lời hiển thị response đã submit](evidence/s22-qa-2026-12-17/retest/retest-f06-form-responses-desktop.png)

*Hình 84 — F-08 retest — Form `Câu trả lời` hiển thị response đã submit (cột trạng thái ghi entity hiện raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED` — **BUG-705**).*

![Hình 85 — F-06 retest — Catalog Mobile 390×844](evidence/s22-qa-2026-12-17/retest/retest-f06-catalog-mobile.png)

*Hình 85 — F-06 retest — Catalog Mobile `390×844`: overflow=0, 18 control ≥40px, 0 console.error.*

![Hình 86 — F-06 retest — Org-structure Mobile 390×844](evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-mobile.png)

*Hình 86 — F-06 retest — Org-structure Mobile: overflow=0, 21 control ≥40px.*

![Hình 87 — F-06 retest — Employee Mobile 390×844](evidence/s22-qa-2026-12-17/retest/retest-f06-employee-mobile.png)

*Hình 87 — F-06 retest — Employee Mobile (shadow DOM): overflow=0, 0 control <40px.*

![Hình 88 — F-06 retest — In-app notification Mobile 390×844](evidence/s22-qa-2026-12-17/retest/retest-f06-in-app-notification-mobile.png)

*Hình 88 — F-06 retest — In-app notification Mobile: overflow=0, 3 control ≥40px.*

![Hình 89 — F-06 retest — Inventory Mobile 390×844](evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-mobile.png)

*Hình 89 — F-06 retest — Inventory Mobile: overflow=0, 22 control ≥40px.*

**F-16 / F-07 Mobile — drawer điều hướng và public form Mobile**

![Hình 90 — F-16 retest — Mobile nav drawer với switcher có stable ID](evidence/s22-qa-2026-12-17/retest/retest-f16-mobile-nav-drawer-mobile.png)

*Hình 90 — F-16 retest — Mobile nav drawer `390×844`: theme/language/shape/layout/mode có `id`, đổi dark + ngôn ngữ bằng `#id`; hamburger + 5 link drawer thiếu `id` — **BUG-706**.*

![Hình 91 — F-07 retest — Public form Mobile render](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-mobile.png)

*Hình 91 — F-07 retest — Public form Mobile `390×844`: render, overflow=0, 0 `console.error`.*

![Hình 92 — F-07 retest — Public form Mobile submit thành công](evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-success-mobile.png)

*Hình 92 — F-07 retest — Public form Mobile submit thành công, hiển thị xác nhận gửi.*

![Hình 93 — BUG-704 — Lỗi UI chi tiết lượt chạy workflow Desktop](evidence/s22-qa-2026-12-17/retest/retest-bug704-workflow-run-detail-error-desktop.png)

*Hình 93 — BUG-704 — Bấm `Mở` lượt chạy trên tab `Lượt chạy`: `GET /api/v1/workflow/instances/{id}` trả 200 body JSON hỏng → UI hiện “Không tải được tiến trình lượt chạy.”*

**Log đối chứng retest 1.1 (sanitized, không token/mật khẩu):**

- [qa-retest-boot.log](evidence/s22-qa-2026-12-17/retest/qa-retest-boot.log) — boot 72.246s, first-run, setup 10/10, login, modules, ui-manifest, legacy 404.
- [qa-retest-api-seed.log](evidence/s22-qa-2026-12-17/retest/qa-retest-api-seed.log) — seed API chính thức 53 Pass / 0 Fail / 7 Info.
- [qa-retest-api.log](evidence/s22-qa-2026-12-17/retest/qa-retest-api.log) — 56 check API/DB: 54 Pass / 2 Fail (BUG-704).
- [qa-retest-browser.log](evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log) — 31 bước browser Desktop+Mobile: 30 Pass / 1 Fail (BUG-705).
- [qa-retest-db-readonly-snapshot.log](evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log) — snapshot PostgreSQL read-only sau retest.
- [qa-retest-static-and-infra.log](evidence/s22-qa-2026-12-17/retest/qa-retest-static-and-infra.log) — baseline build, môi trường, lệnh đã chạy, RLS, baseline gates.
- [bug-704-workflow-serialization-corrupt.log](evidence/s22-qa-2026-12-17/retest/bug-704-workflow-serialization-corrupt.log) — body `/workflow/triggers` + `/workflow/instances/{id}` hỏng, Hibernate holder, ảnh UI run detail.
- [bug-705-form-i18n-dictionary-missing-keys.log](evidence/s22-qa-2026-12-17/retest/bug-705-form-i18n-dictionary-missing-keys.log) — diff 13 key thiếu giữa nguồn plugin form và dictionary public được serve.
- [bug-706-residual-stable-id-gaps.log](evidence/s22-qa-2026-12-17/retest/bug-706-residual-stable-id-gaps.log) — audit DOM workflow tab, form row buttons, hamburger/drawer mobile, employee (verified negative 15/15 có `id`).

**Bảng index 39 ảnh retest:**

| Hình | File (trong `evidence/s22-qa-2026-12-17/retest/`) | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 55 | `retest-f02-login-desktop.png` | F-02 | 1440×1000 | 2026-12-17 / 1.1 |
| 56 | `retest-f02-dashboard-desktop.png` | F-02 | 1440×1000 | 2026-12-17 / 1.1 |
| 57 | `retest-f03-module-admin-list-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.1 |
| 58 | `retest-f03-dependency-409-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.1 |
| 59 | `retest-f03-inventory-disabled-list-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.1 |
| 60 | `retest-f03-module-disabled-route-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.1 |
| 61 | `retest-f03-inventory-reenabled-desktop.png` | F-03 | 1440×1000 | 2026-12-17 / 1.1 |
| 62 | `retest-f06-org-structure-deeplink-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 63 | `retest-f06-org-legacy-redirect-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 64 | `retest-f06-office-webapp-deeplink-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 65 | `retest-f06-office-legacy-redirect-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 66 | `retest-f06-inventory-stock-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 67 | `retest-f06-inventory-warehouses-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 68 | `retest-f06-inventory-skus-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 69 | `retest-f06-employee-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 70 | `retest-f06-employee-field-config-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 71 | `retest-f06-catalog-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 72 | `retest-f06-form-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 73 | `retest-f06-workflow-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 74 | `retest-f06-org-structure-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 75 | `retest-f06-in-app-notification-desktop.png` | F-06 | 1440×1000 | 2026-12-17 / 1.1 |
| 76 | `retest-f16-user-menu-ids-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.1 |
| 77 | `retest-f16-theme-dark-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.1 |
| 78 | `retest-f16-module-admin-en-desktop.png` | F-16 | 1440×1000 | 2026-12-17 / 1.1 |
| 79 | `retest-f07-public-form-desktop.png` | F-07 | 1440×1000 | 2026-12-17 / 1.1 |
| 80 | `retest-f07-public-form-success-desktop.png` | F-07 | 1440×1000 | 2026-12-17 / 1.1 |
| 81 | `retest-f07-public-form-unpublished-error-desktop.png` | F-07 | 1440×1000 | 2026-12-17 / 1.1 |
| 82 | `retest-f07-public-form-notfound-error-desktop.png` | F-07 | 1440×1000 | 2026-12-17 / 1.1 |
| 83 | `retest-f06-workflow-runs-desktop.png` | F-08 | 1440×1000 | 2026-12-17 / 1.1 |
| 84 | `retest-f06-form-responses-desktop.png` | F-08 | 1440×1000 | 2026-12-17 / 1.1 |
| 85 | `retest-f06-catalog-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.1 |
| 86 | `retest-f06-org-structure-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.1 |
| 87 | `retest-f06-employee-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.1 |
| 88 | `retest-f06-in-app-notification-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.1 |
| 89 | `retest-f06-inventory-mobile.png` | F-06 | 390×844 | 2026-12-17 / 1.1 |
| 90 | `retest-f16-mobile-nav-drawer-mobile.png` | F-16 | 390×844 | 2026-12-17 / 1.1 |
| 91 | `retest-f07-public-form-mobile.png` | F-07 | 390×844 | 2026-12-17 / 1.1 |
| 92 | `retest-f07-public-form-success-mobile.png` | F-07 | 390×844 | 2026-12-17 / 1.1 |
| 93 | `retest-bug704-workflow-run-detail-error-desktop.png` | F-08/BUG-704 | 1440×1000 | 2026-12-17 / 1.1 |

### 11.6 Giới hạn, rủi ro và mục Blocked còn lại

- **Medium/Low mở (không chặn verdict PASS nhưng cần PM giao owner):** BUG-704 (Medium — `/workflow/triggers` & `/workflow/instances/{id}` JSON hỏng do `TypedStore.row` lộ field Hibernate; UI run detail lỗi; cần rà soát cùng mẫu ở plugin khác), BUG-705 (Medium — dictionary form được serve thiếu 13 key, raw key trên trang lỗi public form + bảng câu trả lời form), BUG-706 (Low — hamburger/drawer link mobile, tab workflow, row action buttons form trùng id tĩnh). Đây là defect thật, đã có bug file + bằng chứng; QA không tự sửa/không tự đóng.
- **Blocked giữ nguyên từ 1.0 (không có bằng chứng mới để chuyển Pass):**
  - F-05/TC-S22-009: `platform_super_admins=0` trong `SINGLE_COMPANY` → không có tài khoản platform để chạy UI `/platform/modules`, tenant module switch; chỉ negative API 403.
  - F-09/TC-S22-013: `plg_attendance_employee_refs=0` (baseline BUG-186) và không có sync job trong scope → không chạy được punch E2E; kiosk session/scope vẫn Pass.
  - F-13/TC-S22-017: không có API tạo/mời user tenant trong scope QA; SINGLE_COMPANY chỉ có admin; QA không tự SQL write đổi role → phần user không có `core:module:manage` Not Run.
  - F-14/TC-S22-018 + AC-S22-07: `npm run sme:up`/healthy 4/4/`sme:doctor`, backup/restore drill, đo RAM thật chưa chạy vì lệnh cấm dừng/đụng container `openerp-postgres-primary`/`openerp-redis`; mới có static compose/limits (1.0) + boot backend thật.
- **NFR:** boot backend retest 72.246s > mục tiêu đề xuất ≤60s (1.0: 71.475s; W10: 91.862s); D-S22-PM-02 vẫn còn trong log boot (30 dòng `Tenant-scoped connection requires an active JTA transaction`, không chặn readiness); RAM thật chưa đo, chỉ có static limit compose tổng 3.375 GB từ 1.0; host tham chiếu 4vCPU/8GB chưa chuẩn hóa.
- **Document-template verify:** token QR `dtv1` hợp lệ không phơi ra qua API/HTML; QA chỉ kiểm invalid-token + signed download; path valid-token dựa vào W10 `PublicSurfaceGapIntegrationTest` (bằng chứng bổ trợ, không thay browser thật).
- **Dirty-tracking / regression sâu:** retest 1.1 xác minh đúng các endpoint/luồng trong phạm vi BUG-689…697 (form publish, workflow publish, employee update/campaigns/invites/privacy/config, catalog versioning), chưa quét toàn bộ mọi đường update reflection/bulk khác của 10 module; các luồng sâu ngoài phạm vi fix (inventory receipt/transfer/stocktake/period/audit, office edit/save/version/PDF, catalog import/export/relations, notification settings, doctpl email/batch, attendance leave/timesheet/lock/export) giữ nguyên trạng thái từ 1.0 (không chạy lại đầy đủ trong retest).
- **Artifact/tests:** QA không rebuild backend/web và không rerun full suite `mvn test` backend/plugin; artifact dưới test là bản build lại sau fix round (jar `23:00:37`, dist `22:57`) do dev bàn giao; W10 test logs là bằng chứng bổ trợ, không thay runtime thật.
- **Không nâng cấp hồi quy môi trường:** container `openerp-postgres-primary`/`openerp-redis` không bị dừng/xóa; QA backend `:8090` và nginx tạm `openerp-qa-s22-web-retest` `:4200` được dừng/xóa sau khi kết thúc retest; DB `openerp_qa_s22` giữ lại để đối chứng.
- **Secret/evidence:** không có mật khẩu/token/bootstrap secret thật trong docs/evidence/ảnh; credential local chỉ ở `.tmp/qa-s22-creds.json` ngoài docs; 54 ảnh 1.0 giữ nguyên, 39 ảnh 1.1 nằm trong `retest/` và được nhúng đầy đủ tại §11.5.

### 11.7 Sign-off 1.1

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off (1.1) | **PASS — QA verdict 1.1**: 15/15 bug 1.0 Verified/Done; 0 Critical / 0 High mở; 2 Medium + 1 Low mở (BUG-704/705/706) có bug file + bằng chứng; Flow 12 Pass / 0 Fail / 4 Blocked; TC 17 Pass / 0 Fail / 4 Blocked; AC 9 Pass (có caveat) / 0 Fail / 1 Blocked (AC-S22-07). QA ghi nhận Blocked/giới hạn tại §11.6, không báo Pass khống. | `sdlc-qa` / 2026-12-17 | TR-S22-001 1.1 §11; branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted); artifact jar `23:00:37` + web dist `22:57`; DB `openerp_qa_s22` reset + seed API |
| PM DoD gate | **Pending** — PM quyết định trên cơ sở verdict QA 1.1, `REV-S22-001` và các Medium/Low mở + Blocked; QA chỉ khuyến nghị, không ký thay | `sdlc-pm` / — | `REV-S22-001` chưa cập nhật sau retest |
| Customer acceptance | **Pending** — chưa ký | Khách hàng / — | Chưa có nguồn xác nhận |

QA chỉ ký vai trò QA theo kết quả thật; không ký thay PM/khách hàng; không tuyên bố Sprint Done/Approved/Closed.

## 12. Retest TR-S22-001 1.2 (2026-12-18) — retest vòng 2 & nghiệm thu AC-S22-07 cụm SME thật

### 12.1 Tóm tắt và verdict 1.2

**Verdict QA 1.2: FAIL.** QA đã chạy thật `npm run sme:up` trên môi trường sạch, đo NFR, chạy first-run/onboarding thật, backup→restore drill thật, kiểm web/API same-origin, retest BUG-704/705/706/707 trên backend image SME thật + web dist fix vòng 2 (Desktop `1440×1000` + Mobile `390×844`), và thực hiện F-05 platform admin lần đầu. **Không có PASS khống:** mọi kết quả dưới đây gắn log sanitized + ảnh chụp mới trong `evidence/s22-qa-2026-12-18/`.

- **`npm run sme:up` thật trên môi trường sạch FAIL** tại build web image: 482 lỗi `Could not resolve "@angular/core"`/`TS2307` do `src/frontend/shared` không resolve được `node_modules` trong Docker build → **BUG-708 (High, Open)**. Build riêng backend (`docker compose build backend` exit 0) rồi khởi động DB sạch: Flyway V11.0.0 fail `PLUGIN_DB_CONTROL_ROLE_MISSING` (thiếu 5 role control-plane Sprint 21 vì compose chỉ mount init 01–03, không mount `04-create-plugin-db-roles.sql`) → backend crash-loop → **BUG-709 (High, Open)**. Sau workaround role của QA, backend compose khởi động được nhưng `/q/health/ready` trả **503 DOWN** do datasource `read` mặc định trỏ `localhost:5432/openerp_dev` (compose thiếu `QUARKUS_DATASOURCE_READ_*`) → **BUG-710 (High, Open)**. Vì vậy **AC-S22-07 Fail** (không đạt 4/4 container healthy, không đạt 1 lệnh).
- **Defect container mới:** trong backend container thật từ image SME, `POST /api/v1/doctpl/outputs/render` trả **500 `DOCTPL_STORAGE_FAILED`** do `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` chưa set, default `data/...` dưới `/app` (root-owned) không ghi được bởi uid 10001 → **BUG-711 (High, Open)**; F-11/TC-S22-015 chuyển Fail.
- **F-05 platform admin đã chạy được (trước đây Blocked):** tài khoản platform tạm qua `admin-cli`/support session; `/platform/modules` Desktop+Mobile (10 phân hệ), `/platform/tenants`, chi tiết tenant hoạt động; **nhưng** `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[...]` trả **404 `NOT_FOUND`** dù OpenAPI có route, drawer “Cấu hình hạn mức khách thuê” hiện “Không tìm thấy dữ liệu yêu cầu. Thử lại”, 0 dòng → **BUG-713 (High, Open)**; TC-S22-009/F-05 Fail. Đã dọn sạch trạng thái platform tạm sau test.
- **Retest BUG-704/705/706/707 — Pass → Verified/Done:** BUG-704 (Medium) JSON workflow hợp lệ, UI chi tiết lượt chạy Desktop+Mobile hoạt động; BUG-705 (Medium) dictionary form 5006 key đủ 13 key, trang lỗi public form tiếng Việt, badge câu trả lời “Bỏ qua”, public submit Desktop+Mobile → outbox `DELIVERED` → workflow instance; BUG-706 (Low) hamburger/drawer mobile, 5 tab workflow, tab/row-action/badge/icon/close form đủ id duy nhất; BUG-707 (High) 4 hạng mục fix (`.env` bootstrap/deployment, compose env, first-run 401/200 + READY 10/10, `OPENERP_FRONTEND_URL` hiệu lực, healthcheck 120s + cold boot healthy 69s không unhealthy sớm) đều Pass **trong phạm vi BUG-707**, kèm caveat E2E `sme:up` vẫn Fail do BUG-708/709/710. Còn 1 bug mới Low **BUG-712** (id trùng `workflow-screen-btn-23`/`workflow-screen-badge-10/11` giữa 5 dòng bảng Lượt chạy workflow).
- **Backup/restore drill thật Pass:** `npm run sme:backup` → dump 819.036 byte, sha256 `658f0c3796f9d8d3e73548f9fc24c0674f693a8860359419da37655b8aa916a6`, `pg_restore --list` 1.682 dòng; restore vào DB sạch `openerp_restore_qa_s22` exit 0 (155 bảng / 851 dòng), đối chiếu số dòng các bảng chính khớp 100%; negative restore vào DB không rỗng trả `TARGET_NOT_EMPTY` exit 1; DB restore đã drop sau drill.
- **Fallback harness khai báo minh bạch:** do cụm SME thật không thể dựng 4/4 healthy (BUG-708/709/710), các retest nghiệp vụ chạy trên QA harness dùng đúng image `openerp/openerp-backend:sme-local` + PostgreSQL 16/Redis thật của compose (DB mới `openerp`, volume `openerp-pgdata`) + nginx tạm phục vụ web dist fix vòng 2. QA không coi harness này là `sme:up` Pass; AC-S22-07 vẫn Fail.
- **Verdict chỉ là kết quả QA:** QA không ký thay PM/khách hàng, không tuyên bố Sprint Done/Approved/Closed. Đề nghị PM **không đóng DoD** ở 1.2; giao developer xử lý BUG-708/709/710/711/713 (High) + BUG-712 (Low) rồi QA retest 1.3 trên cùng TR này.

| Kết quả 1.2 | Giá trị |
| :--- | :--- |
| Tổng số flow / TC | 16 flow (F-01…F-16) / 21 TC (TC-S22-001…021) |
| Flow Pass / Fail / Blocked / Not Run | **11 / 3 / 2 / 0** — Fail: F-05, F-11, F-14; Blocked: F-09, F-13 |
| TC Pass / Fail / Blocked / Not Run | **16 / 3 / 2 / 0** — Fail: TC-S22-009, TC-S22-015, TC-S22-018; Blocked: TC-S22-013, TC-S22-017 |
| Critical / High mở | **0 / 5** — High Open: BUG-708, BUG-709, BUG-710, BUG-711, BUG-713 |
| Medium / Low mở | **0 / 1** — Low Open: BUG-712 (Medium BUG-704/705 đã Verified/Done) |
| Bug vòng trước | BUG-704, BUG-705, BUG-706, BUG-707 → **Verified/Done** (BUG-707 caveat phạm vi: `sme:up` E2E vẫn Fail do BUG-708/709/710) |
| AC | **6 Pass / 4 Fail / 0 Blocked** — Pass: AC-01, 02, 03, 05 (caveat Low BUG-712), 08 (caveat anchor lỗi có sẵn ở user guide Sprint 13), 10; Fail: AC-04, 06, 07, 09 |
| Baseline / artifact đã kiểm | HEAD `453e9017` + working tree fix round 1/2 (uncommitted); image `openerp/openerp-backend:sme-local` (592 MB, build từ working tree) + web dist rebuild sau fix vòng 2 (10 module bundle); DB mới `openerp` first-run thật; Flyway 79 migration → `v12.12.0` |
| Bằng chứng | **21 ảnh mới** nhúng inline §12.4/§12.7/§12.8 + 17 log sanitized trong `evidence/s22-qa-2026-12-18/`; giữ nguyên 54 ảnh 1.0 + 39 ảnh 1.1 trong `evidence/s22-qa-2026-12-17/` |

Kết quả script/lệnh thật vòng 2:

| Script / lệnh | Kết quả | Fail / ghi chú |
| :--- | :--- | :--- |
| `npm run sme:up` (môi trường sạch, lần đầu) | **Fail — exit 1** | Build web image fail 482 lỗi `@angular/core`/`TS2307` (BUG-708); stack dừng tại build |
| `docker compose build backend` | Pass — exit 0 | Image `openerp/openerp-backend:sme-local` build thành công (592 MB) |
| First boot backend compose trên DB sạch | **Fail** | Flyway V11.0.0 `PLUGIN_DB_CONTROL_ROLE_MISSING` (BUG-709); backend crash-loop; QA workaround chạy `04-create-plugin-db-roles.sql` thủ công |
| `docker compose up -d` backend (sau role workaround) | **Fail readiness** | App started 8.898s nhưng `/q/health/ready` 503 DOWN do read datasource `localhost:5432/openerp_dev` (BUG-710); container gỡ sau khi lấy evidence |
| `node scripts/sme/status.mjs` + `doctor.mjs` | **Fail** | Trên topology QA harness: `backend`/`web` container compose missing; doctor PASS 9/13, FAIL 4/13 (`container.backend`, `container.web`, `backend.ready`, `web.healthz`), exit 1; `all 4 services healthy: no` |
| `node scripts/qa/s22-retest2-setup-onboarding.mjs` | **16 Pass / 0 Fail / 0 Info** | `.env`, setup wizard Desktop+Mobile, negative 401, first-run thật 200, READY 10/10, login UI Desktop+Mobile |
| `node scripts/qa/s22-retest2-smoke.mjs` | **7 Pass / 0 Fail / 1 Info** | `/`, `/healthz`, 10 bundle `/modules/<key>/main.js`, i18n form, `/api/v1/setup/status`, backend ready, 4 legacy endpoint không 200 |
| `node scripts/qa/s22-retest2-seed.mjs` | **35 Pass / 1 Fail / 2 Info** | 1 Fail: `G-03` render doctpl 500 `DOCTPL_STORAGE_FAILED` (BUG-711); seed chỉ qua API chính thức, không SQL business write |
| `node scripts/qa/s22-retest2-api.mjs` | **61 Pass / 0 Fail / 3 Info** | B705 dict vi/en + host, B704-1/E2E-5, B707-1, toggle/dependency/audit, public form E2E |
| `node scripts/qa/s22-retest2-browser.mjs` | **12 Pass / 0 Fail** | Public form submit Desktop+Mobile + E2E outbox/workflow, draft/notfound i18n, responses i18n, workflow run detail Desktop+Mobile, form IDs, mobile drawer |
| `node scripts/qa/s22-retest2-f05-platform.mjs` | **7 Pass / 1 Fail / 2 Info** | 1 Fail: `F05-7` tenant modules API 404/drawer lỗi (BUG-713); đã cleanup platform admin tạm |
| Backup → restore drill (`sme:backup` + `restore.mjs`) | **Pass** | Dump 819.036 byte/1.682 dòng; restore 155 bảng/851 dòng; negative `TARGET_NOT_EMPTY` exit 1; DB restore đã drop |
| Cold boot đo container (QA workaround role + read) | **Pass có điều kiện** | Flyway 79 migration 50.039s; app started 66.795s; healthy tại 69s (trong `start_period` 120s); > mục tiêu đề xuất 60s backend ready 6.795s |

### 12.2 Baseline, môi trường, dữ liệu và lệnh đã chạy

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` (không đổi), working tree gồm Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 BUG-689…707 (uncommitted). QA **không** commit/push/merge/tag/PR; **không** sửa code/frontend/config/migration/docs ngoài `08_testing/**`, bug files `07_items/BUG-*.md`, script QA `scripts/qa/s22-*.mjs`; **không** sửa `V12*.sql`; không sửa file trong `evidence/s22-qa-2026-12-17/` (54 ảnh 1.0 + 39 ảnh 1.1 giữ nguyên).
- **Dọn/tái tạo hạ tầng cũ (được phép, không xóa volume):** dừng/tái tạo 2 container cũ `openerp-postgres-primary`/`openerp-redis` sang compose SME mới với volume mới `openerp-pgdata`, `openerp-redisdata`, `openerp-storage`; **các volume cũ `open-erp_postgres_primary_data`, `open-erp_redis_data`, `open-erp_kafka_data`, `open-erp_minio_data`, `open-erp_registry_data`, `open-erp_web_angular_cache`, `open-erp_web_node_modules` vẫn còn nguyên**; không chạy `down -v`, không `volume rm/prune`, không xóa volume/dump. Backup dump vẫn ở `backups/` (gitignored).
- **Môi trường chạy thật:** Windows 10 Pro, Git Bash, Node v24.15.0, Docker Desktop Engine 29.6.2, JDK 21; Docker Compose default 4 service (`postgres-primary`, `redis`, `backend`, `web`); `.env` do `scripts/sme/up.mjs` sinh (12 key, secret 48-hex, `SINGLE_COMPANY`, frontend URL `http://localhost:8080`) + JWT key pair ở `deployments/docker/secrets/jwt/` (gitignored); container `openerp-qa-backend-s22` chạy đúng image `openerp/openerp-backend:sme-local` (thay cho compose backend/readiness BUG-710), `openerp-qa-s22-web-retest2` (nginx:1.27-alpine) phục vụ web dist `src/frontend/web/dist/web/browser` rebuild sau fix vòng 2 và proxy `/api/` → host `:8088`.
- **Workaround QA harness (khai báo rõ, không tính là sản phẩm Pass):**
  1. Build backend riêng `docker compose build backend` (exit 0) vì web image build fail BUG-708.
  2. Chạy `docker exec -i openerp-postgres-primary psql -U openerp -d postgres -v ON_ERROR_STOP=1 < docker/postgres/init/04-create-plugin-db-roles.sql` (script có sẵn trong repo) để vượt BUG-709 cho DB QA; không sửa compose/script.
  3. Override read datasource cho container QA `openerp-qa-backend-s22`: `QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, `QUARKUS_DATASOURCE_READ_USERNAME=openerp`, `QUARKUS_DATASOURCE_READ_PASSWORD=<redacted>` (cùng primary, vượt BUG-710) — chỉ ở `.tmp/qa-s22-backend.env` (gitignored, không copy secret vào docs/evidence).
  4. Web serve bằng container nginx tạm `openerp-qa-s22-web-retest2` (web image compose không build được) — chỉ dùng để test hành vi sản phẩm, không thay thế nghiệm thu image web.
  5. Cold boot đo thời gian trên DB scratch `openerp_boot_qa_s22` (tạo mới, container tạm `openerp-qa-boot-s22`, đã xóa container + drop DB); restore drill tạo DB `openerp_restore_qa_s22` rồi drop sau khi đối chiếu.
  6. Temporary platform admin cho F-05: nâng `qa-admin@example.com` qua `admin-cli` ngoài luồng + support session, đổi mật khẩu bắt buộc; sau test disable support session, logout token, xóa dòng `platform_super_admins` tạm (DELETE 1, `count=0`) — QA harness cleanup, không phải SQL business write.
- **Không SQL business write:** dữ liệu nghiệp vụ seed hoàn toàn qua API/UI chính thức (`s22-retest2-seed.mjs` + browser submit thật); SQL chỉ `SELECT` read-only để đối chứng (snapshot, backup/restore counts), tạo/drop DB drill, chạy script role có sẵn của repo và dọn fixture platform admin tạm.
- **Lệnh đã chạy:** xem bảng 12.1; log đầy đủ tại `evidence/s22-qa-2026-12-18/` (17 file log sanitized, gồm `qa-s22-retest2-final-state.log`). **Lệnh không chạy:** `git commit/push/merge/tag/PR`; `docker compose down -v`/xóa volume; sửa code/frontend/config/`V12*.sql`; full `mvn test` backend/plugin lần nữa; KIỂM TRA UI 10 module sâu lặp lại toàn bộ (giữ kết quả 1.1 cho các màn không chạy lại); không chạy `sme:up --no-build` retry vì lỗi build tất định ở web image (BUG-708).
- **Trạng thái cuối sau QA:** QA đã dừng/xóa 2 container QA harness (`openerp-qa-backend-s22`, `openerp-qa-s22-web-retest2`) và chạy `npm run sme:down` (không `-v`) để dừng `openerp-postgres-primary`/`openerp-redis`; các volume `openerp-pgdata`, `openerp-redisdata`, `openerp-storage` cùng toàn bộ volume cũ được giữ nguyên; `backups/openerp-2026-12-17T18-59-39-373Z.dump` + `.sha256` còn trong `backups/` (gitignored); `.env` + `deployments/docker/secrets/jwt/*.pem` giữ local gitignored; `platform_super_admins=0`.

### 12.3 Phase A — chạy thật `npm run sme:up` trên môi trường sạch (FAIL) và fallback harness

**Bước 1 — `npm run sme:up`:** `scripts/sme/up.mjs` sinh JWT key local + `.env` mới (12 key, bootstrap secret 48-hex; giá trị không in ra log), sau đó chạy `docker compose up -d --build`. Image backend build thành công; image web fail tại `Dockerfile.web:28 RUN node scripts/build-web-sme.mjs` với **482 lỗi** Angular/bundler bắt đầu bằng `Could not resolve "@angular/core"` / `TS2307: Cannot find module '@angular/core'`, `@angular/common`, `tslib` tại component trong `src/frontend/shared/**`; kết thúc `target web: failed to solve: process ... did not complete successfully: exit code: 1`; `sme:up` in `COMMAND_FAILED` và thoát `EXIT_CODE=1`. Image `openerp/openerp-web:sme-local` không được tạo. Nguyên nhân (đọc mã): `.dockerignore` loại `node_modules`/`**/node_modules`; `Dockerfile.web` chỉ cài `src/frontend/web/node_modules`; host có symlink root `node_modules -> src/frontend/web/node_modules` nhưng container không có, nên `src/frontend/shared/**` không resolve được `@angular/*`/`tslib`. → **BUG-708 (High, Open)**.

**Bước 2 — first boot backend trên DB sạch (sau khi build riêng backend):** Postgres compose khởi tạo DB `openerp` chỉ với init script 01–03 (không mount `04-create-plugin-db-roles.sql`). Backend profile `prod` chạy Flyway V1.0.0 → V10.3.4 thành công rồi fail tại **V11.0.0 – plugin direct db control plane**: `ERROR: PLUGIN_DB_CONTROL_ROLE_MISSING: openerp_control, openerp_meta, openerp_migrator, openerp_provisioner, openerp_verifier` (SQL State `P0001`), `Failed to start application: java.lang.RuntimeException: Failed to start quarkus`; container crash-loop, lặp lại lỗi V11.0.0 nhiều lần và rollback về `10.3.4`. QA chạy thủ công `04-create-plugin-db-roles.sql` (script có sẵn của repo) rồi backend migrate tiếp 79 migration tới `v12.12.0`. → **BUG-709 (High, Open)**.

**Bước 3 — readiness backend compose (sau workaround role):** khởi động lại `openerp-backend` bằng compose mặc định; app khởi động xong `8.898s` trên DB đã migrate nhưng `GET http://localhost:8088/q/health/ready` trả **HTTP 503 `status: DOWN`**: `Database connections health check` DOWN với `read: Unable to execute the validation check for DataSource 'read': Connection to localhost:5432 refused...`, `<default>: UP`; `Redis connection health check: UP (PONG)`; backend log lặp `SRHCK01001: Reporting health down status` và `Datasource 'read': Connection to localhost:5432 refused`. Env container (sanitized): `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, `QUARKUS_DATASOURCE_READ_JDBC_URL=<unset>`; `application.properties` mặc định `quarkus.datasource.read.jdbc.url=${QUARKUS_DATASOURCE_READ_JDBC_URL:jdbc:postgresql://localhost:5432/openerp_dev}` → health check luôn DOWN trong container. → **BUG-710 (High, Open)**. Container compose backend được gỡ sau khi lấy evidence.

**Fallback harness cho retest nghiệp vụ (minh bạch):** vì 3 lỗi High trên chặn cụm 4/4 healthy, QA dựng harness gồm `openerp-postgres-primary` + `openerp-redis` từ đúng compose SME (DB mới `openerp`, volume `openerp-pgdata`), container `openerp-qa-backend-s22` từ đúng image `openerp/openerp-backend:sme-local` với env compose + 2 workaround nêu trên, nginx tạm `openerp-qa-s22-web-retest2` cổng `:8080` phục vụ web dist rebuild sau fix vòng 2 + proxy `/api/`. Harness đủ cho kiểm hành vi backend/web/DB/Redis thật và first-run/onboarding, nhưng **không** thay thế `npm run sme:up`/4 container healthy; mọi kết quả nghiệp vụ trong §12.4–§12.8 được ghi nhận là chạy trên baseline sản phẩm + harness này.

Bằng chứng Phase A: [qa-sme-up.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-up.log) · [qa-sme-backend-image-build.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-image-build.log) · [qa-sme-backend-first-boot-migration-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-first-boot-migration-fail.log) · [qa-s22-retest2-compose-backend-readiness-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-compose-backend-readiness-fail.log) · [qa-s22-retest2-sme-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-sme-status-doctor.log) · [qa-s22-retest2-topology-nfr.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-topology-nfr.log).

### 12.4 First-run / onboarding thật (16 Pass / 0 Fail) — `.env`, setup wizard, login, dashboard

Chạy `scripts/qa/s22-retest2-setup-onboarding.mjs` trên harness/DB mới `openerp` (chưa first-run), bootstrap secret đọc trực tiếp từ `.env` trong shell, không in/ghi ra evidence:

| Bước | Kết quả | Bằng chứng tóm tắt |
| :--- | :--- | :--- |
| A1-1…A1-4 `.env` do `sme:up` sinh | **Pass** | Đủ 12 key: `OPENERP_DB_NAME=openerp`, `OPENERP_DB_USER=openerp`, `OPENERP_DB_PASSWORD` (48 ký tự, redacted), `OPENERP_REDIS_PASSWORD` (48, redacted), `OPENERP_SECURITY_AES_KEY` (44, redacted), `OPENERP_HTTP_PORT=8080`, `OPENERP_BACKEND_PORT=8088`, `OPENERP_FRONTEND_URL=http://localhost:8080`, `OPENERP_CORS_ORIGINS=http://localhost:8080`, `OPENERP_MAIL_MOCK=true`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_BOOTSTRAP_SECRET` dạng 48 ký tự hex (không in giá trị) |
| A2-1 Trước first-run `GET /api/v1/setup/status` (qua web proxy) | **Pass** | 200 `SETUP_STATUS_SUCCESS`, `state: NOT_INSTALLED`, `mode: SINGLE_COMPANY`, `first_run_completed: false` |
| A2-2 Backend `:8088/q/health/ready` | **Pass** | 200 UP (Redis UP + Database connections UP trên harness có read override) |
| A3-1/A3-2 `/setup` Desktop + Mobile | **Pass** | Wizard render đúng (stable ID `#core-setup-*`, i18n, không raw key, step `NOT_INSTALLED · SINGLE_COMPANY`); Mobile 390×844 overflow=0, 0 app console.error/0 pageerror — Hình 94, 95 |
| A4-1 Negative first-run sai bootstrap secret | **Pass** | `POST /api/v1/setup/first-run` với `X-OPENERP-BOOTSTRAP-SECRET` sai → **401** `SETUP_BOOTSTRAP_SECRET_INVALID`, `success:false` |
| A5-1 Positive first-run thật | **Pass** | `POST /api/v1/setup/first-run` qua web proxy (header `X-OPENERP-BOOTSTRAP-SECRET` từ `.env`) company `QA S22 Demo`, slug `qa-s22-demo`, admin `qa-admin@example.com` → **200** `SETUP_FIRST_RUN_SUCCESS`, `state: TENANT_READY`, `tenant_slug: qa-s22-demo`, `tenant_id: 108382d3-d138-498d-aeed-8bc272f16369` (response tức thời có `plugins_pending:true` rồi chuyển READY) |
| A6-1…A6-4 Trạng thái sau first-run + login | **Pass** | `GET /api/v1/setup/status` 200 `state: READY`, `first_run_completed:true`, `plugins: total 10 / active 10 / pending 0 / failed 0`; login API 200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN` tenant `qa-s22-demo`; `/api/v1/modules` và `/api/v1/tenant/modules` đều 10 module ACTIVE |
| A7-1/A7-2 UI login Desktop + Mobile | **Pass** | `/login` → đăng nhập → `/dashboard` hiển thị tenant QA S22 Demo, topbar, 0 app console.error/0 pageerror/0 plugin runtime request; Mobile overflow=0, hamburger `#core-topbar-mobile-menu-btn` tồn tại — Hình 96–99 |

**Kết luận:** first-run/onboarding hoạt động thật trên DB mới với `.env` do `sme:up` sinh và UI Desktop/Mobile sạch; `OPENERP_BOOTSTRAP_SECRET` sai bị 401, đúng 200, status READY 10/10. Đây là kiểm chứng các hạng mục fix của BUG-707 (xem §12.7) trên QA harness (chưa phải `sme:up` 4/4 healthy do BUG-708/709/710).

![Hình 94 — First-run /setup trước khi khởi tạo Desktop 1440×1000](evidence/s22-qa-2026-12-18/retest2-first-run-setup-desktop.png)

*Hình 94 — Màn hình `/setup` trước first-run (Desktop `1440×1000`): wizard 3 bước Công ty / Quản trị viên / Xác nhận, step indicator `NOT_INSTALLED · SINGLE_COMPANY`, stable ID `#core-setup-*`.*

![Hình 95 — First-run /setup trước khi khởi tạo Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-first-run-setup-mobile.png)

*Hình 95 — Màn hình `/setup` trước first-run (Mobile `390×844`), overflow ngang = 0, 0 app console.error.*

![Hình 96 — Đăng nhập sau first-run Desktop 1440×1000](evidence/s22-qa-2026-12-18/retest2-onboarding-login-desktop.png)

*Hình 96 — Trang `/login` sau first-run, hiển thị tenant `QA S22 Demo`, form stable ID `#auth-login-*` (mật khẩu được che dấu `••••`, không lộ secret).*

![Hình 97 — Đăng nhập sau first-run Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-onboarding-login-mobile.png)

*Hình 97 — Trang `/login` sau first-run (Mobile `390×844`), overflow = 0, 0 app console.error.*

![Hình 98 — Dashboard sau first-run Desktop 1440×1000](evidence/s22-qa-2026-12-18/retest2-onboarding-dashboard-desktop.png)

*Hình 98 — Dashboard sau đăng nhập lần đầu (Desktop `1440×1000`): tenant `QA S22 Demo` (`qa-s22-demo`), topbar `TENANT_ADMIN`, menu không gọi plugin runtime.*

![Hình 99 — Dashboard sau first-run Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-onboarding-dashboard-mobile.png)

*Hình 99 — Dashboard sau đăng nhập lần đầu (Mobile `390×844`): overflow = 0, hamburger `#core-topbar-mobile-menu-btn` hiển thị.*

### 12.5 Smoke web/API same-origin và legacy endpoints (7 Pass / 0 Fail / 1 Info)

Chạy `scripts/qa/s22-retest2-smoke.mjs` trên QA harness (`http://localhost:8080` → backend `:8088`):

| Check | Kết quả | Chi tiết |
| :--- | :--- | :--- |
| SM-1 `GET /` | Pass | 200 HTML app shell (13.458 byte) |
| SM-2 `GET /healthz` | Pass | 200 `ok` |
| SM-3 10 module bundle `/modules/<key>/main.js` | Pass | Cả 10 key 200 static (không token query): catalog 438.713 B, org-structure 348.837 B, employee 381.659 B, form 527.107 B, workflow 358.577 B, attendance 615.550 B, document-template 666.186 B, in-app-notification 279.107 B, office-webapp 2.855.443 B, inventory 429.712 B |
| SM-4 `GET /modules/form/i18n/vi.json` | Pass | 200 JSON hợp lệ, **5006 key**, `FORM_NOT_PUBLISHED` = “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”, `FORM_NOT_FOUND` = “Không tìm thấy biểu mẫu.”, `SKIPPED` = “Bỏ qua” |
| SM-5 `GET /api/v1/setup/status` qua web proxy | Pass | 200 `SETUP_STATUS_SUCCESS`, `state: READY` |
| SM-6 Backend trực tiếp `:8088/q/health/ready` | Pass | 200 UP: Redis `PONG`, Database connections `read: UP`, `<default>: UP` (harness có read override) |
| SM-7 4 legacy endpoint plugin runtime | Pass | Không endpoint nào 200: `/api/v1/plugins/runtime/inventory/...` 404, `/api/v1/plugins/ui-manifest` 404, `/api/v1/plugins/session-token` 404, `/api/v1/plugins/public-session` 404 |
| SM-8 Info topology | Info | Ghi rõ web dùng QA nginx tạm + backend harness image (không phải compose web/backend healthy) |

Bằng chứng: [qa-s22-retest2-web-api-smoke.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-web-api-smoke.log) · [qa-s22-retest2-api.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-api.log) (S-01…S-06: no-auth `/api/v1/modules` 401; 10 module ACTIVE; ui-manifest 12 screens; token tenant gọi `/api/v1/platform/modules` 403 `PLATFORM_ACCESS_DENIED`).

### 12.6 NFR thực đo, cold/warm boot, backup→restore drill, DB read-only snapshot, doctor

**NFR — kết quả đo vòng 2:**

| NFR | Mục tiêu đề xuất | Đo thực tế 1.2 | Kết luận |
| :--- | :--- | :--- | :--- |
| NFR-S22-01 Số container mặc định | 4 service `web`, `backend`, `postgres`, `redis` | `docker compose config --services` → đúng 4: `postgres-primary`, `redis`, `backend`, `web`; thực tế `sme:up` chỉ lên được `postgres-primary` + `redis` (web build fail, backend không healthy) | Static Pass; thực thi **Fail** (BUG-708/709/710) |
| NFR-S22-02 Dịch vụ nặng | 0 bắt buộc (không Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container/Vault) | Compose default chỉ 4 service trên; backend chạy được với PostgreSQL + Redis local; không gọi dịch vụ ngoài | **Pass** (static + harness runtime) |
| NFR-S22-03 Cài/chạy 1 lệnh | 1 lệnh sạch exit 0, 4/4 healthy, web mở được, first-run OK | `npm run sme:up` từ môi trường sạch **exit 1** tại build web (BUG-708); backend first boot fail migration (BUG-709), readiness 503 (BUG-710); first-run chỉ chạy được trên QA harness | **Fail** |
| NFR-S22-04 RAM | Tổng limit mặc định ≤ 4 GB (PG 1 GB, Redis 256 MB, backend 2 GB, web 128 MB); đo RSS thực tế | Static limits compose: `1g + 256m + 2g + 128m = 3.375 GiB (3.456 MiB) ≤ 4 GB`. `docker stats --no-stream` (QA harness, backend/web không bị giới hạn compose): PG 115 MiB / 1 GiB (11.23%), Redis 9.441 MiB / 256 MiB (3.69%), backend QA 500.8 MiB, web QA 10.28 MiB → **tổng ~635.5 MiB** | Static **Pass**; đo thực tế trên harness ~635.5 MiB (thấp hơn mục tiêu) nhưng chưa đo được trên cụm compose 4/4 healthy vì BUG-708/709/710 → **Partial** |
| NFR-S22-05 Thời gian khởi động | Backend ready ≤ 60s; 4 container healthy ≤ 120s sau khi có image local (host tham chiếu 4vCPU/8GB) | Cold boot container backend image SME trên DB scratch mới (có workaround role + read override): Flyway 79 migration **50.039s**, app started **66.795s**, healthcheck `starting` t=0…65s → **healthy tại 69s** (trong start_period 120s). Compose backend trên DB đã migrate: app started 8.898s nhưng readiness DOWN (BUG-710). Cụm compose 4/4 healthy: không đạt. Host tham chiếu 4vCPU/8GB chưa chuẩn hóa — ghi nhận host dev hiện tại | Backend ready 66.795s **vượt mục tiêu 60s 6.795s** (owner `sdlc-developer` nếu muốn đạt); 69s < 120s start_period nhưng **Fail** do compose không đạt 4/4 healthy |
| NFR-S22-06 Healthcheck | Backend `/q/health/ready`; web `/healthz`; phản ánh DB/Redis | QA harness: backend ready 200 UP, `/healthz` 200 ok; compose default: `/q/health/ready` **503 DOWN** (read localhost, BUG-710); healthcheck backend compose cấu hình `start_period 2m0s`, `retries 18`, `interval 10s`, `timeout 5s`; cold boot 69s healthy không bị unhealthy sớm; `sme:doctor` FAIL 4/13 (thiếu container compose backend/web) | **Fail** trên compose default; config timing Pass |
| NFR-S22-07 Backup/restore | 1 lệnh backup + 1 lệnh restore vào môi trường sạch; restore drill Pass; không mất dữ liệu; không lộ secret | **Backup:** `npm run sme:backup` trên `openerp-postgres-primary` DB `openerp` → exit 0, file `backups/openerp-2026-12-17T18-59-39-373Z.dump` **819.036 byte**, sha256 `658f0c3796f9d8d3e73548f9fc24c0674f693a8860359419da37655b8aa916a6`, file `.sha256`; `pg_restore --list` **1.682 dòng**. **Restore:** `node scripts/sme/restore.mjs backups/... --database openerp_restore_qa_s22 --yes --skip-doctor` → checksum OK, tạo DB sạch, restore exit 0, **tables=155, rows=851**. **Đối chiếu read-only:** `openerp` vs `openerp_restore_qa_s22` khớp: tables 155, tenants 2, tenant_modules 10, form_defs 7, form_responses 6, wf_instances 6, outbox 12, audit 5, flyway 79. **Negative:** restore vào DB đích không rỗng `openerp` (không `--force`) → **exit 1 `TARGET_NOT_EMPTY`** (“Database "openerp" already has 155 table(s) in schema public...”); DB restore drill đã `DROP DATABASE` sau kiểm chứng | **Pass** |
| NFR-S22-08 Không phụ thuộc dịch vụ ngoài | Chạy mặc định không cần cloud/SMTP/Mongo/Kafka | Backend chạy chỉ với PostgreSQL 16 + Redis local; `OPENERP_MAIL_MOCK=true`; public form/notification in-app/workflow/outbox hoạt động; không Kafka/Mongo/MinIO | **Pass** (trên harness) |
| NFR-S22-09 Cô lập tenant | 0 rò rỉ chéo tenant; thiếu context fail-closed | DB snapshot: 155 bảng public, **121 RLS enabled / 121 forced**; `openerp_app` NOSUPERUSER + NOBYPASSRLS; không chạy lại bộ test xuyên tenant trong vòng 2, giữ đối chứng W10/1.0 | **Pass (đối chứng snapshot; không chạy lại full suite)** |
| NFR-S22-10 Chất lượng kiểm thử | Backend test PostgreSQL/Redis thật; không `.spec.ts`; E2E Desktop/Mobile 0 console.error; ảnh trong 1 TR canonical | Không `.spec.ts` mới; API 61/61, browser 12/12, setup 16/16, seed 35/1, F-05 7/1, backup/restore Pass; 21 ảnh mới nhúng inline §12 trong cùng TR canonical; 0 secret trong docs/evidence | **Pass** phần bằng chứng; **Fail** điều kiện 0 Critical/High mở (5 High Open) |
| NFR-S22-11 Scale-out/HA | Ngoài phạm vi Sprint 22 | Không tuyên bố đạt | Không đánh giá |

**Cold/warm boot chi tiết:**

| Kịch bản | Kết quả đo | Ghi chú |
| :--- | :--- | :--- |
| Cold boot container image SME trên DB mới `openerp_boot_qa_s22` | Health `starting` t=0…65s → **healthy t=69s**; Flyway “Successfully applied 79 migrations … execution time 00:50.039s”; `openerp-backend … started in 66.795s` | Có workaround QA: chạy trước script role `04-create-plugin-db-roles.sql` + override read datasource; container `--memory=2g`; healthcheck mô phỏng compose (`start_period 120s`, `retries 18`) — chứng minh healthcheck không đánh unhealthy sớm (fix BUG-707) |
| Compose backend trên DB đã migrate (sau role workaround) | App started `8.898s`; `/q/health/ready` vẫn **503 DOWN** do read datasource (`localhost:5432` refused) | Chỉ đo được thời gian app start; không có warm-start healthy thực sự vì BUG-710 |
| Mục tiêu | Backend ready ≤ 60s; stack healthy ≤ 120s | 66.795s > 60s (vượt 6.795s); 69s < 120s về thời gian boot nếu stack chạy được, nhưng compose thực tế không healthy vì BUG-708/709/710 |

**Backup → restore drill (thật, trên PostgreSQL 16 container `openerp-postgres-primary`, DB `openerp`):**

| Bước | Lệnh / kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Backup | `npm run sme:backup` → exit 0; `backup: OK file=backups/openerp-2026-12-17T18-59-39-373Z.dump sha256=658f0c3796f9d8d3e73548f9fc24c0674f693a8860359419da37655b8aa916a6 bytes=819036`; `pg_restore --list` 1.682 dòng; file `.sha256` được ghi | `qa-s22-retest2-backup-restore.log` |
| Restore vào DB sạch | `node scripts/sme/restore.mjs backups/openerp-2026-12-17T18-59-39-373Z.dump --database openerp_restore_qa_s22 --yes --skip-doctor` → checksum OK, `restore: OK database=openerp_restore_qa_s22 tables=155 rows=851`, exit 0 | `qa-s22-retest2-backup-restore.log` |
| Đối chiếu dữ liệu | Đọc read-only cả 2 DB: `tables=155 tenants=2 tenant_modules=10 form_defs=7 form_responses=6 wf_instances=6 outbox=12 audit=5 flyway=79` — khớp 100% | `qa-s22-retest2-backup-restore.log` |
| Negative target không rỗng | Restore vào `openerp` không có `--force` → exit 1 `TARGET_NOT_EMPTY` (“already has 155 table(s) in schema public”); không ghi đè dữ liệu | `qa-s22-retest2-backup-restore.log` |
| Dọn DB drill | `DROP DATABASE openerp_restore_qa_s22`; kiểm 0 tồn tại | `qa-s22-retest2-backup-restore.log` |
| Trạng thái dump cuối | Giữ `backups/openerp-2026-12-17T18-59-39-373Z.dump` (819.036 B) + `.dump.sha256`; thư mục `backups/` gitignored, không commit | `qa-s22-retest2-topology-nfr.log`; `git check-ignore` |

**`sme:status` / `sme:doctor`:** chạy lúc 19:27:59–19:28:00Z trên topology QA harness (chỉ có `openerp-postgres-primary`, `openerp-redis` đúng tên compose; backend/web là container QA tên khác): `status` báo `backend missing`, `web missing`, `all 4 services healthy: no`; `doctor` PASS 9/13, **FAIL 4/13** (`container.backend`, `container.web`, `backend.ready`, `web.healthz` — do `openerp-backend`/`openerp-web` không tồn tại vì `sme:up` fail), exit 1. Hai check `web.spa` (`GET /` 200) và `api.proxy` (200 `SETUP_STATUS_SUCCESS`) pass nhờ QA nginx tạm — **không phải** doctor của cụm compose thật. Bằng chứng: [qa-s22-retest2-sme-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-sme-status-doctor.log).

**DB read-only snapshot (sau seed/browser, trước backup):** 155 bảng public; RLS enabled/forced 121/121 trên 154 bảng; `openerp_app` NOSUPERUSER/NOBYPASSRLS (`f|f`); 5 role control-plane hiện diện (nhờ workaround 04); tenants 2 (`system`, `qa-s22-demo`); tenant_modules 10/10 ACTIVE; form definitions 1 PUBLISHED / 4 DRAFT / 2 CLOSED; form responses 6 `SKIPPED`; workflow definitions/triggers/instances `3|1|6|COMPLETED`; outbox `form.response.submitted|DELIVERED|6` và `workflow.instance.completed|DELIVERED|6`; audit MODULE_DISABLE 2 / MODULE_ENABLE 2; `platform_super_admins=0`; attendance `employee_refs=0`; Flyway 79; key counts khớp backup/restore. Bằng chứng: [qa-s22-retest2-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-db-readonly-snapshot.log) · [qa-s22-retest2-topology-nfr.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-topology-nfr.log).

### 12.7 Phase B — Retest BUG-704/705/706/707 trên backend image SME thật + web dist fix vòng 2

**Môi trường retest:** QA harness mô tả tại §12.2–§12.3; seed dữ liệu nghiệp vụ **chỉ qua API chính thức** bằng `scripts/qa/s22-retest2-seed.mjs` (35 Pass / 1 Fail do BUG-711 / 2 Info; gồm org branch/department, employee/assignment, kiosk device + public session, inventory warehouse/SKU, catalog type/item, notification, office document, form `qa-s22-form` PUBLISHED + form nháp `qa-s22-draft-*`, backend public HTML bootstrap + web SPA shell, public form session/view, workflow definition `qa-s22-form-flow` + trigger, document template `QA_S22_TEMPLATE` + version). Script QA mới/điều chỉnh nằm trong `scripts/qa/`: `s22-retest2-lib.mjs`, `s22-retest2-setup-onboarding.mjs`, `s22-retest2-smoke.mjs`, `s22-retest2-seed.mjs`, `s22-retest2-api.mjs`, `s22-retest2-browser.mjs`, `s22-retest2-f05-platform.mjs` (dùng selector mới `#form-screen-btn-responses-<formId>`, web `http://localhost:8080`, backend `http://localhost:8088`).

| Bug | Kết quả retest | Chi tiết & bằng chứng |
| :--- | :--- | :--- |
| **BUG-704** (Medium, Open → Verified/Done) | **Pass** | API 61/61: `B704-1` `GET /api/v1/workflow/triggers` 200, 428 byte JSON hợp lệ `WORKFLOW_TRIGGER_LIST_SUCCESS`, 1 item field nghiệp vụ, **0** dấu vết `$$_hibernate_`/`INTERNAL_SERVER_ERROR`; `E2E-5` `GET /api/v1/workflow/instances/{id}` 200, 1.690 byte JSON hợp lệ `WORKFLOW_INSTANCE_PROGRESS` (instance + tasks 0 + events 2), không leak Hibernate. Browser Desktop + Mobile: tab `Lượt chạy` click `#workflow-screen-tab-runs`, mở chi tiết bằng nút dòng đầu, API detail 200/1.682 byte, panel hiển thị “TIẾN TRÌNH” (CSS uppercase của “Tiến trình”), HOÀN THÀNH/APPROVED, Các bước, Sự kiện; **không còn** “Không tải được tiến trình lượt chạy.”; 0 app console.error/pageerror; mobile overflow=0. Bằng chứng: `qa-s22-retest2-api.log`, `qa-s22-retest2-browser.log`, Hình 103, 107. Ghi chú: id trùng giữa dòng bảng Lượt chạy → bug mới BUG-712 (Low). |
| **BUG-705** (Medium, Open → Verified/Done) | **Pass** | API: `/modules/form/i18n/vi.json` 200 269.804 B **5006 key**, `en.json` 200 267.216 B **5006 key**, đủ **13/13 key** thiếu trước đây, khớp nguồn (`missingVsSource:0`); `/i18n/{vi,en}.json` host cũng 5006 key đủ 13; `SKIPPED` vi “Bỏ qua”/en “Skipped”. Browser Desktop: form nháp hiển thị “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”, slug không tồn tại hiển thị “Không tìm thấy biểu mẫu.”, **không raw key**; `/settings/apps/form` → Câu trả lời hiển thị 6/6 badge `BỎ QUA` (CSS uppercase), không còn `PLUGIN_FORM_ENTITY_WRITE_STATUS_*`, 0 id trùng. Browser Desktop + Mobile: public form submit thật 200 `FORM_PUBLIC_SUBMIT_SUCCESS` (response `2f077d3c-ea2f-4d16-815b-34c8c9370b1d` / `685dc07e-01fe-4689-99af-069652cedd79`) → outbox `form.response.submitted` **DELIVERED** → workflow instance tạo mới; mobile draft/submit overflow=0, 0 app console.error. Bằng chứng: `qa-s22-retest2-api.log`, `qa-s22-retest2-browser.log`, Hình 100, 101, 102, 105, 108, 109. |
| **BUG-706** (Low, Open → Verified/Done) | **Pass** | Browser Desktop: form screen đủ 4 tab `form-screen-tab-{forms,builder,responses,summary}`, 7 dòng form có đủ **35 id hành động** (`form-screen-btn-open-<id>`, `form-screen-btn-responses-<id>`, `form-screen-btn-edit-<id>`, badge/icon keyed), **0 id trùng**, nút đóng `form-screen-error-close` + `form-screen-success-close` có trong built bundle; workflow đủ 5 tab `workflow-screen-tab-{inbox,flows,builder,runs,reports}`, bấm `#workflow-screen-tab-runs` hoạt động. Mobile 390×844: hamburger `#core-topbar-mobile-menu-btn` 40×40 hiển thị; drawer 14 id `core-mobile-nav-*`, **0 missing id, 0 trùng, min height 40px, overflow=0**. 0 app console.error/pageerror. Bằng chứng: `qa-s22-retest2-browser.log`, Hình 104, 106. Ghi chú: id trùng `workflow-screen-btn-23`/`workflow-screen-badge-10/11` ở các dòng bảng Lượt chạy workflow ngoài phạm vi BUG-706 → bug mới BUG-712 (Low). |
| **BUG-707** (High, Resolved → Verified/Done có caveat) | **Pass 4 hạng mục fix** | `.env` sinh bởi `sme:up` đủ 12 key: `SINGLE_COMPANY`, bootstrap secret **48-hex** (không in log), frontend URL `http://localhost:8080`; compose backend env sanitized có `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_FRONTEND_URL=http://localhost:8080`, `OPENERP_BOOTSTRAP_SECRET` len 48; first-run sai secret **401** `SETUP_BOOTSTRAP_SECRET_INVALID`, đúng secret qua web proxy **200** `SETUP_FIRST_RUN_SUCCESS`, status **READY**, 10/10 active; login UI Desktop+Mobile → dashboard (Hình 94–99); `OPENERP_FRONTEND_URL` hiệu lực ở `prod`: onboarding invite link prefix `http://localhost:8080/apps/employee/onboarding?token=<redacted>` (`B707-1`), không dùng domain production; healthcheck compose `start_period 2m0s`/`retries 18`, cold boot container healthy tại **69s** không bị unhealthy sớm (`qa-s22-retest2-coldboot-measure.log`). **Caveat:** E2E `npm run sme:up` 4/4 healthy vẫn **Fail** do bug mới BUG-708/709/710 → AC-S22-07 Fail; không tuyên bố `sme:up` Pass. |

**Ảnh retest Phase B (10 ảnh, chụp mới trên baseline 1.2):**

![Hình 100 — BUG-705 public form submit thành công Desktop 1440×1000](evidence/s22-qa-2026-12-18/retest2-bug705-public-submit-desktop.png)

*Hình 100 — BUG-705: public form Desktop submit thành công bằng response thật, không hiển thị raw key.*

![Hình 101 — BUG-705 public form nháp Desktop hiển thị thông báo tiếng Việt](evidence/s22-qa-2026-12-18/retest2-bug705-public-draft-desktop.png)

*Hình 101 — BUG-705: form nháp Desktop hiển thị “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”, không còn raw `FORM_NOT_PUBLISHED`.*

![Hình 102 — BUG-705 public form không tồn tại Desktop hiển thị “Không tìm thấy biểu mẫu.”](evidence/s22-qa-2026-12-18/retest2-bug705-public-notfound-desktop.png)

*Hình 102 — BUG-705: slug không tồn tại Desktop hiển thị “Không tìm thấy biểu mẫu.”, không còn raw `FORM_NOT_FOUND`.*

![Hình 103 — BUG-704 chi tiết lượt chạy workflow Desktop 1440×1000](evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-desktop.png)

*Hình 103 — BUG-704: tab `Lượt chạy` mở chi tiết tiến trình (instance, HOÀN THÀNH/APPROVED, Các bước, Sự kiện) không còn lỗi “Không tải được tiến trình lượt chạy.”.*

![Hình 104 — BUG-706 màn hình form stable ID duy nhất Desktop](evidence/s22-qa-2026-12-18/retest2-bug706-form-screen-desktop.png)

*Hình 104 — BUG-706: màn hình form Desktop với tab/row-action/badge có stable ID duy nhất (35 row action id, 0 trùng).*

![Hình 105 — BUG-705 bảng Câu trả lời form hiển thị badge i18n “Bỏ qua”](evidence/s22-qa-2026-12-18/retest2-bug705-form-responses-desktop.png)

*Hình 105 — BUG-705: bảng Câu trả lời form hiển thị badge “BỎ QUA” (i18n “Bỏ qua”) cho `SKIPPED`, không còn raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_*`.*

![Hình 106 — BUG-706 mobile nav drawer đủ id, hamburger 40×40 Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-bug706-mobile-nav-drawer-mobile.png)

*Hình 106 — BUG-706: mobile nav drawer 390×844 có 14 id `#core-mobile-nav-*`, hamburger `#core-topbar-mobile-menu-btn` 40×40, 0 trùng/0 thiếu, overflow=0.*

![Hình 107 — BUG-704 chi tiết lượt chạy workflow Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-mobile.png)

*Hình 107 — BUG-704: tab `Lượt chạy` mở chi tiết tiến trình trên Mobile 390×844, overflow=0, 0 app console.error.*

![Hình 108 — BUG-705 public form nháp Mobile hiển thị thông báo tiếng Việt](evidence/s22-qa-2026-12-18/retest2-bug705-public-draft-mobile.png)

*Hình 108 — BUG-705: public form nháp Mobile 390×844 hiển thị thông báo tiếng Việt, overflow=0.*

![Hình 109 — BUG-705 public form Mobile submit thành công](evidence/s22-qa-2026-12-18/retest2-bug705-public-submit-mobile.png)

*Hình 109 — BUG-705: public form Mobile 390×844 submit thành công (overflow trước/sau = 0, outbox DELIVERED + workflow instance tạo mới).*

### 12.8 Phase C — F-05 platform admin, F-13, F-09, QR `dtv1`

**F-05 / TC-S22-009 — đã thực hiện lần đầu (7 Pass / 1 Fail / 2 Info):**

- Chuẩn bị tài khoản platform tạm cho `SINGLE_COMPANY`: `admin-cli bootstrap`/`grant-admin` ngoài luồng + support session (bootstrap secret chỉ dùng trong shell); đăng nhập lần đầu bị chặn đổi mật khẩu (`PLATFORM_PASSWORD_CHANGE_REQUIRED`), QA đổi mật khẩu bắt buộc qua `POST /api/v1/account/change-password` → 200 `ACCOUNT_PASSWORD_CHANGE_SUCCESS`, sau đó login platform → 200 `AUTH_LOGIN_SUCCESS` role `SUPER_ADMIN`.
- **Pass:** `GET /api/v1/platform/modules` 200 `PLATFORM_MODULE_LIST_SUCCESS` (10 module gồm `inventory`); `GET /api/v1/platform/tenants` 200 `PLATFORM_TENANT_LIST_SUCCESS` (tenant `qa-s22-demo` id `108382d3-d138-498d-aeed-8bc272f16369`); `GET /api/v1/platform/tenants/{id}` 200 `PLATFORM_TENANT_DETAIL_SUCCESS`; UI `/platform/modules` Desktop 1440×1000 render 10 dòng `#platform-modules-row-*`, i18n, 0 app console.error/pageerror, 0 plugin runtime; UI `/platform/tenants` Desktop danh sách tenant; Mobile `/platform/modules` overflow=0, 0 app console.error; path drawer `/platform/tenants/all/-/20/1/<tenantId>/quota` Mobile overflow=0.
- **Fail (BUG-713 High):** `GET /api/v1/platform/tenants/108382d3-d138-498d-aeed-8bc272f16369/modules` → **404 `NOT_FOUND`**; `PUT .../modules/inventory` → 404; UI drawer `#platform-tenant-modules-screen` (“Phân hệ của doanh nghiệp”) 0 dòng + `#platform-tenant-modules-error`: “Không tìm thấy dữ liệu yêu cầu. Thử lại”. Route có trong OpenAPI và `PlatformModuleResource` (`@Path("/api/v1/platform")` + `/tenants/{tenantId}/modules`) nhưng không gọi được; `PlatformTenantResource` cũng khai báo `/api/v1/platform/tenants`. Không có mutation module nào được thực hiện. Chi tiết bug file [BUG-713](../07_items/BUG-713_platform_tenant_modules_api_404.md).
- **Cleanup:** `DELETE /api/v1/internal/support/sessions/current` → 200 `SUPPORT_SESSION_DISABLED`; logout platform token → 200 `AUTH_LOGOUT_SUCCESS`; API tự revoke bị `PLATFORM_SELF_DISABLE_FORBIDDEN`, CLI revoke bị guard self-disable; QA xóa dòng fixture `platform_super_admins` tạm (DELETE 1, `count=0`); xác nhận tenant login `TENANT_ADMIN` tenant `qa-s22-demo` trả 200 `AUTH_LOGIN_SUCCESS`; snapshot `platform_super_admins=0`.
- **Ghi chú vận hành:** `admin-cli grant-admin` in `ERROR: No user available to attribute the CLI audit entry` dù dòng `platform_super_admins` được tạo; `admin-cli bootstrap` sau đó skip `ACTIVE_SUPER_ADMIN_EXISTS`; cần quy trình bootstrap/revoke platform admin sạch cho operator (ghi nhận, không tạo bug riêng trong vòng này).

![Hình 110 — F-05 /platform/modules Desktop 1440×1000 10 phân hệ](evidence/s22-qa-2026-12-18/retest2-f05-platform-modules-desktop.png)

*Hình 110 — F-05: `/platform/modules` Desktop `1440×1000` hiển thị 10 phân hệ (i18n, 0 app console.error, 0 plugin runtime).*

![Hình 111 — F-05 /platform/tenants Desktop danh sách tenant](evidence/s22-qa-2026-12-18/retest2-f05-platform-tenants-desktop.png)

*Hình 111 — F-05: `/platform/tenants` Desktop danh sách tenant `QA S22 Demo`.*

![Hình 112 — F-05 drawer Cấu hình hạn mức khách thuê lỗi 404 Desktop](evidence/s22-qa-2026-12-18/retest2-f05-platform-tenant-modules-error-desktop.png)

*Hình 112 — F-05/BUG-713: drawer “Cấu hình hạn mức khách thuê” Desktop hiển thị lỗi “Không tìm thấy dữ liệu yêu cầu.”, 0 dòng phân hệ do API tenant modules trả 404.*

![Hình 113 — F-05 /platform/modules Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-f05-platform-modules-mobile.png)

*Hình 113 — F-05: `/platform/modules` Mobile `390×844`, overflow=0, 0 app console.error.*

![Hình 114 — F-05 drawer hạn mức tenant lỗi 404 Mobile 390×844](evidence/s22-qa-2026-12-18/retest2-f05-platform-tenant-modules-error-mobile.png)

*Hình 114 — F-05/BUG-713: drawer hạn mức tenant trên Mobile `390×844` cùng lỗi 404, overflow=0.*

**F-13 / TC-S22-017 — vẫn Blocked (permission-negative):** phần disabled state đã Pass lại (B698-3…5: tắt inventory 200 → DB INACTIVE + audit + API 403 `MODULE_DISABLED_FOR_TENANT` → bật lại ACTIVE + audit); phần tạo user tenant **không có `core:module:manage`** vẫn **Not Run/Blocked** vì trong scope hiện tại không có API tạo/mời user tenant dùng được (SINGLE_COMPANY chỉ có admin; QA không SQL write đổi role, không tạo user giả). Hướng dẫn sprint sau: bổ sung API IAM invite/create user + gán role hoặc fixture QA chính thức để kiểm 403/ẩn nút module admin bằng user không có quyền.

**F-09 / TC-S22-013 — vẫn Blocked do baseline BUG-186:** seed xác nhận `plg_attendance_employee_refs` = **0** (`B-09-note`, DB snapshot), nên không có dữ liệu chấm công để chạy punch E2E; các phần kiosk public vẫn Pass: tạo/rotate kiosk device, `POST /api/v1/public/session/kiosk` 200 `PUBLIC_SESSION_ISSUED` scope device 900s, kiosk employees 200 `KIOSK_EMPLOYEES_LIST_SUCCESS` (items 0), token sai scope 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`, device token sai 401 `KIOSK_DEVICE_TOKEN_INVALID`, endpoint admin attendance loads 200. Hướng dẫn sprint sau: xử lý BUG-186/sync job hoặc seed projection qua luồng chính thức được duyệt rồi QA punch E2E.

**QR `dtv1` valid token — vẫn Not Run browser path:** invalid token public verify trả 404 `DOCTPL_QR_TOKEN_INVALID` (G-05, endpoint wired); valid `dtv1` token không phơi qua API output/HTML sản phẩm; bằng chứng bổ trợ W10 `PublicSurfaceGapIntegrationTest` (seed token). Vòng này render output trong container fail vì BUG-711 nên cũng không tạo được output/signed download/QR hợp lệ trong container; giữ Not Run browser cho valid-token, ghi trong giới hạn F-11/TC-S22-015.

### 12.9 Bug mới và bug cập nhật trong vòng 2

**Bug mới (6 file trong `07_items/`):**

| Bug | Severity / trạng thái | Mô tả ngắn | Bằng chứng chính |
| :--- | :--- | :--- | :--- |
| [BUG-708](../07_items/BUG-708_sme_web_image_build_fails_shared_angular_resolution.md) | **High / Open** | `npm run sme:up` không build được web image: 482 lỗi `Could not resolve "@angular/core"`/`TS2307` do `src/frontend/shared` không resolve được `node_modules` trong Docker build (thiếu symlink root), exit 1 | `qa-sme-up.log`; `qa-sme-backend-image-build.log` |
| [BUG-709](../07_items/BUG-709_sme_fresh_db_missing_plugin_control_roles.md) | **High / Open** | DB sạch của SME compose thiếu 5 role control-plane Sprint 21 (compose chỉ mount init 01–03, thiếu `04-create-plugin-db-roles.sql`) → Flyway V11.0.0 fail `PLUGIN_DB_CONTROL_ROLE_MISSING`, backend crash-loop | `qa-sme-backend-first-boot-migration-fail.log` |
| [BUG-710](../07_items/BUG-710_compose_backend_read_datasource_readiness_down.md) | **High / Open** | Backend compose `/q/health/ready` luôn 503 DOWN: datasource `read` mặc định trỏ `localhost:5432/openerp_dev`, compose thiếu `QUARKUS_DATASOURCE_READ_*` | `qa-s22-retest2-compose-backend-readiness-fail.log`; `qa-s22-retest2-coldboot-measure.log` |
| [BUG-711](../07_items/BUG-711_container_doctpl_form_storage_dir_unwritable.md) | **High / Open** | Container SME thiếu thư mục ghi được cho doctpl/form files (`DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` unset, default `data/...` dưới `/app` root-owned) → `POST /api/v1/doctpl/outputs/render` 500 `DOCTPL_STORAGE_FAILED` | `qa-s22-retest2-seed.log` (G-03); `qa-s22-retest2-storage-fail-evidence.log` |
| [BUG-712](../07_items/BUG-712_workflow_run_rows_duplicate_ids.md) | **Low / Open** | Bảng `Lượt chạy` workflow còn id trùng giữa 5 dòng: `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11` | `qa-s22-retest2-browser.log` (bước `B704-workflow-run-detail-desktop`); Hình 103 |
| [BUG-713](../07_items/BUG-713_platform_tenant_modules_api_404.md) | **High / Open** | `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[...]` trả 404 `NOT_FOUND` dù OpenAPI có route; drawer platform “Cấu hình hạn mức khách thuê” báo lỗi, 0 dòng phân hệ | `qa-s22-retest2-f05-platform.log` (F05-7); Hình 110–114 |

**Bug cập nhật (4 file trong `07_items/`):**

| Bug | Trạng thái trước | Trạng thái sau QA 1.2 | Ghi chú |
| :--- | :--- | :--- | :--- |
| [BUG-704](../07_items/BUG-704_workflow_serialization_corrupt_json.md) | Resolved | **Verified/Done** | Retest Pass API B704-1/E2E-5 + UI Desktop/Mobile; ghi nhận residual id trùng dòng tại BUG-712 (Low) |
| [BUG-705](../07_items/BUG-705_form_i18n_served_dictionary_missing_keys.md) | Resolved | **Verified/Done** | Dictionary serve 5006 key đủ 13 key; UI public form lỗi + badge câu trả lời hết raw key; public submit Desktop+Mobile E2E Pass |
| [BUG-706](../07_items/BUG-706_residual_stable_id_gaps.md) | Resolved | **Verified/Done** | Hamburger + drawer mobile 14 id, 5 tab workflow, 4 tab form + 35 row action id 0 trùng + close button dist Pass |
| [BUG-707](../07_items/BUG-707_sme_first_run_bootstrap_env_missing.md) | Resolved | **Verified/Done (có caveat phạm vi)** | 4 hạng mục fix (`.env`, compose env, first-run/onboarding, frontend URL, healthcheck) Pass; caveat E2E `sme:up` 4/4 healthy vẫn Fail do BUG-708/709/710, AC-S22-07 Fail |

Các bug BUG-689…703 giữ nguyên **Verified/Done** từ TR 1.1 (không mở lại; không có hồi quy được quan sát trong phạm vi chạy lại vòng 2).

### 12.10 AC-S22-01…10 — kết quả cập nhật 1.2

| AC | Business flow | TC | Kết quả 1.2 | Ghi chú / bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S22-01 | F-01 Một backend artifact Quarkus duy nhất + API 10 module cùng JVM + compose 4 service không plugin container | TC-001, 002, 010, 018 | **Pass (có caveat)** | Image `openerp/openerp-backend:sme-local` (1 artifact, gồm 10 module lib in-process) boot trên DB mới QA harness (cold boot 66.795s, `/q/health/ready` 200 UP với read override, 10 module ACTIVE, API 61/61 + smoke 7/7); `docker compose config --services` đúng 4 service, không plugin container; **caveat:** compose mặc định chưa boot được do BUG-709/710 (TC-018 Fail, AC-07 Fail) |
| AC-S22-02 | F-01/F-15 Bỏ gRPC/Kafka/plugin runtime/lifecycle cũ | TC-002, 010, 018, 019 | **Pass** | 4 legacy endpoint `/api/v1/plugins/runtime/...`, `/ui-manifest`, `/session-token`, `/public-session` đều không 200 (404 — S-05, SM-7); 0 request plugin runtime trên các flow UI retest; compose default 4 service; static/W10 giữ nguyên |
| AC-S22-03 | F-15/F-16 Schema thống nhất `public` + `tenant_id` + RLS + migration | TC-020 | **Pass** | DB read-only vòng 2: 155 bảng public, **121 RLS enabled / 121 forced**, `openerp_app` NOSUPERUSER/NOBYPASSRLS, Flyway 79 → `v12.12.0`; backup/restore giữ nguyên 155 bảng/851 dòng và counts khớp; W10 test logs giữ nguyên (QA không rerun full suite) |
| AC-S22-04 | F-02/F-03/F-05/F-13 ModuleRegistry, toggle theo tenant, dependency, permission, audit, UI quản trị | TC-002…009, 017 | **Fail** | Pass: registry 10 module, tenant toggle/dependency/403/audit/persisted (B698-1…6), UI `/platform/modules` + `/platform/tenants` Desktop+Mobile; **Fail:** `GET/PUT /api/v1/platform/tenants/{id}/modules[...]` trả 404 `NOT_FOUND`, drawer “Cấu hình hạn mức khách thuê” lỗi 0 dòng (**BUG-713 High**); phần permission-negative user không có `core:module:manage` vẫn **Blocked** (F-13/TC-017: không có API tạo/mời user trong scope QA) |
| AC-S22-05 | F-02…F-07/F-10/F-11/F-16 Một web app 10 module UI, bundle tĩnh same-origin, deep link, i18n, stable ID, data-view, Desktop+Mobile, overflow=0, touch≥40, 0 console.error | TC-003…011, 014, 017, 021 | **Pass (có caveat)** | BUG-705 Verified: dictionary form 5006 key đủ 13 key, public form lỗi tiếng Việt, badge câu trả lời “Bỏ qua”; BUG-706 Verified: hamburger/drawer mobile 14 id, 5 tab workflow, 35 row action form 0 trùng, 0 console.error, mobile overflow=0; 10 bundle `/modules/<key>/main.js` 200; `#id` ổn định theo §12.7; **caveat Low BUG-712** (id trùng 3 phần tử giữa các dòng bảng Lượt chạy workflow); các màn hình không chạy lại vòng 2 giữ kết quả 1.1; UI F-11 render trong container fail theo BUG-711 (nghiệp vụ) |
| AC-S22-06 | F-03, F-06…F-12, F-16 Giữ đủ nghiệp vụ 10 module, không hồi quy | TC-007, 010…016, 021 | **Fail** | Pass vòng 2: form i18n + public form submit Desktop+Mobile → outbox `form.response.submitted` DELIVERED → workflow instance; workflow triggers/run detail JSON hợp lệ; seed API org/employee/kiosk/inventory/catalog/notification/office/form/workflow; **Fail:** document-template render trong container SME trả 500 `DOCTPL_STORAGE_FAILED`, signed download không chạy (**BUG-711 High**) → F-11/TC-015 Fail; attendance punch vẫn Blocked baseline BUG-186; các luồng sâu ngoài phạm vi retest giữ kết quả 1.1 |
| AC-S22-07 | F-14 Hạ tầng SME tối giản 1 lệnh, 4 container healthy, health, startup, backup/restore, RAM | TC-001, 018 | **Fail** | Đã chạy thật: `docker compose config --services` 4 service; `.env` tự sinh đủ key (48-hex bootstrap secret, `SINGLE_COMPANY`, frontend URL); first-run sai secret 401/đúng secret 200 `SETUP_FIRST_RUN_SUCCESS` → READY 10/10 (QA harness); backup/restore drill Pass (819.036 B, 155 bảng/851 dòng, counts khớp, negative `TARGET_NOT_EMPTY`); RAM limit static 3.375 GiB ≤ 4 GB, RSS đo ~635.5 MiB (harness); cold boot healthy 69s/66.795s; **nhưng `npm run sme:up` thật exit 1 tại build web (BUG-708), DB sạch thiếu role Flyway V11.0.0 fail (BUG-709), readiness 503 do read datasource (BUG-710), 4/4 healthy không đạt, `sme:doctor` FAIL 4/13; backend ready 66.795s > mục tiêu 60s** |
| AC-S22-08 | F-15 Tài liệu/quy chuẩn đồng bộ, check-docs | TC-019 (và W-DOC ngoài write scope QA) | **Pass (có caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` → PASS `errors: []` sau cập nhật 1.2 (66 file, 988 link, 817 item); `check-docs docs/sprints/sprint_22_modular_monolith docs/06_user_guides` exit 1 do **3 anchor lỗi có sẵn trong `docs/06_user_guides/sprint_13_inventory_user_guide.md`** (file modified baseline mtime 2026-12-16, không do QA 1.2 chạm tới, ngoài write scope QA: `#38-luồng-8--tra-cứu-thẻ-kho`, `#39-luồng-9--báo-cáo-xntaging-70-dòng-70-id`, `#310-luồng-10--lịch-sử-duyệt-và-truy-vết`); tài liệu/rules/guides W-DOC hiện diện; QA không review thay PM/Architect. Kiến nghị PM giao owner sửa 3 anchor user guide Sprint 13 (không tự sửa ngoài scope) |
| AC-S22-09 | F-15/F-16 An toàn & chất lượng: test PostgreSQL/Redis thật, không `.spec.ts`, E2E Desktop/Mobile, 0 `console.error`, 1 TR canonical, 0 Critical/High mở | TC-004…021 | **Fail** | 0 `.spec.ts` mới; backend/API/browser chạy thật PostgreSQL 16 + Redis, setup 16/16, API 61/61, browser 12/12, backup/restore Pass; 1 TR canonical, 21 ảnh mới nhúng inline; **nhưng còn 5 High Open (BUG-708/709/710/711/713) + 1 Low (BUG-712) và 2 TC Blocked** → không đạt điều kiện 0 Critical/High mở |
| AC-S22-10 | F-15 Ràng buộc thực hiện: không revert Sprint 13, không commit/push/merge/tag/PR, check-docs Pass, đúng write scope | TC-019 | **Pass** | HEAD vẫn `453e9017`, working tree không commit/push/merge/tag/PR; QA chỉ ghi `08_testing/**`, `07_items/BUG-*.md`, `scripts/qa/s22-*.mjs`; không sửa `V12*.sql`/code/frontend/config; volume cũ không xóa; secret nằm ngoài docs/evidence (`.env`, `secrets/jwt/*.pem`, `backups/`, `.tmp/` đều gitignored) |

**Tổng AC 1.2:** 6 Pass (AC-S22-01, 02, 03, 05 có caveat Low BUG-712, 08 caveat 3 anchor lỗi có sẵn ở user guide Sprint 13 ngoài write scope QA, 10) / 4 Fail (AC-S22-04, 06, 07, 09) / 0 Blocked. So với 1.1: AC-04/06/09 chuyển Pass → Fail do BUG-711/713 và High mở; AC-07 chuyển Blocked → Fail (đã chạy thật và phát hiện BUG-708/709/710).

### 12.11 Flow F-01…F-16 — kết quả cập nhật 1.2

| Flow | Kết quả 1.2 | Ghi chú ngắn / bằng chứng |
| :--- | :--- | :--- |
| F-01 Khởi động monolith, API surface mới, loại bỏ plugin runtime | **Pass (có caveat)** | Backend image SME boot sạch trên DB mới QA harness (66.795s, 69s healthy, 79 migration); API S-01…S-06 + smoke SM-1…SM-7 Pass; 4 legacy endpoint 404; caveat compose mặc định fail boot do BUG-709/710 — TC-001, 002 |
| F-02 First-run/đăng nhập → dashboard → menu Modules | **Pass (có caveat)** | Thật: `.env` 48-hex secret, `/setup` Desktop+Mobile, sai secret 401, first-run 200, READY 10/10, login/dashboard Desktop+Mobile, 0 console.error, overflow=0 (Hình 94–99, 16 Pass); caveat 1 lệnh `sme:up` bị chặn bởi BUG-708/709/710 |
| F-03 Module admin Desktop: Data View, URL state, context menu, drawer, 409 dependency, toggle inventory | **Pass** | Giữ Pass 1.1 (không chạy lại UI module admin vòng 2); API B698-1…B698-6 chạy lại Pass (409 dependency, tắt/bật inventory, 403 disabled, audit, DB) |
| F-04 Module admin Mobile 390×844 | **Pass** | Giữ Pass 1.1; vòng 2 xác nhận mobile drawer 14 id/0 trùng/overflow 0 (BUG-706) — Hình 106 |
| F-05 Platform module admin & tenant module switch | **Fail** | Lần đầu chạy được: platform modules 10 dòng Desktop+Mobile, tenants list, tenant detail Pass; **Fail** tenant modules API GET/PUT 404 + drawer lỗi 0 dòng (**BUG-713 High**) — Hình 110–114, F05-7 |
| F-06 10 module UI entry, bundle tĩnh same-origin, deep link | **Pass (có caveat Low BUG-712)** | 10 bundle `/modules/<key>/main.js` 200 (SM-3); BUG-705/706 Verified trên form/workflow/mobile; deep link/legacy giữ 1.1; caveat 3 id trùng giữa dòng bảng Lượt chạy workflow (BUG-712) |
| F-07 Public form end-to-end Desktop + Mobile | **Pass** | Public form submit thật Desktop + Mobile (`FORM_PUBLIC_SUBMIT_SUCCESS`) → outbox DELIVERED → workflow instance; form nháp/không tồn tại hiển thị thông báo tiếng Việt; badge câu trả lời “Bỏ qua”; 0 console.error, overflow=0 — Hình 100–102, 105, 108, 109 |
| F-08 Workflow + outbox in-process | **Pass (có caveat Low BUG-712)** | API E2E-1…E2E-5 Pass (submit → outbox DELIVERED → instance; triggers/instance JSON hợp lệ); UI chi tiết lượt chạy Desktop+Mobile hoạt động (BUG-704 Verified); caveat id trùng dòng bảng Lượt chạy (BUG-712) — Hình 103, 107 |
| F-09 Attendance + org directory + kiosk public | **Blocked** | Kiosk device/session/scope 403/device token 401/admin endpoints Pass; `plg_attendance_employee_refs=0` (baseline BUG-186) → punch E2E không chạy được |
| F-10 Inventory end-to-end (warehouse + SKU + UI) | **Pass** | Seed API C-01…C-03 Pass (warehouse `QA-S22-WH`, SKU `QA-S22-SKU`, stock endpoint 200); UI giữ Pass 1.1 (không chạy lại UI vòng 2) |
| F-11 Document-template + render + signed download + public verify | **Fail** | Template `QA_S22_TEMPLATE` + version PUBLISHED Pass (G-01/G-02); **Fail** render output trong container 500 `DOCTPL_STORAGE_FAILED` (BUG-711), signed download bỏ qua; invalid verify 404 `DOCTPL_QR_TOKEN_INVALID` Pass (G-05); valid QR `dtv1` Not Run browser (W10 bổ trợ) |
| F-12 Catalog / Organization / Employee / Notification / Office basic | **Pass** | Seed API vòng 2 Pass: org branch/department, employee list/assignment, catalog type/item, notification create/list, office document create/list; chi tiết UI/update giữ Pass 1.1 (BUG-692…697 Verified) |
| F-13 Module disabled state (UI/API/permission) | **Blocked** | Disabled state Pass lại (B698-3…5: tắt inventory → DB INACTIVE + audit + API 403; bật lại → ACTIVE + audit); phần user không có `core:module:manage` Not Run (không có API tạo/mời user trong scope) |
| F-14 Hạ tầng / NFR SME tối giản | **Fail** | `sme:up` thật fail build web (BUG-708), first boot fail role (BUG-709), readiness 503 (BUG-710), doctor 4/13 fail; backup/restore drill Pass (155 bảng/851 dòng); RAM static 3.375 GiB/đo ~635.5 MiB; cold boot 69s healthy/66.795s > 60s |
| F-15 Kiểm tra tĩnh / đối chứng | **Pass (có caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` PASS `errors: []`; lệnh gộp thêm `docs/06_user_guides` exit 1 do 3 anchor lỗi có sẵn trong `sprint_13_inventory_user_guide.md` (baseline mtime 2026-12-16, ngoài write scope QA); 0 `.spec.ts` mới; 0 secret/token/password thật trong docs/evidence; HEAD `453e9017` không commit/push; write scope đúng |
| F-16 Cross-cutting i18n vi/en, theme sáng/tối, Escape, stable ID | **Pass (có caveat Low BUG-712)** | BUG-705 Verified (i18n vi/en dictionary + UI tiếng Việt, 0 raw key), BUG-706 Verified (stable ID form/workflow tabs/mobile drawer); theme/language switcher giữ Pass 1.1 (không chạy lại vòng 2); caveat BUG-712 Low |

**Tổng Flow 1.2:** 11 Pass / 3 Fail / 2 Blocked / 0 Not Run.

### 12.12 TC-S22-001…021 — kết quả cập nhật 1.2

| TC | Flow | AC | Kết quả 1.2 | Ghi chú / bằng chứng vòng 2 |
| :--- | :--- | :--- | :--- | :--- |
| TC-S22-001 | F-01 | AC-01, 02, 07 | **Pass (có caveat)** | Cold boot image SME trên DB scratch mới (workaround role 04 + read override): 79 migration → v12.12.0, migration 50.039s, app started 66.795s, health UP, healthy tại 69s; compose backend default 503 do BUG-710, first boot DB sạch fail V11.0.0 do BUG-709 — `qa-s22-retest2-coldboot-measure.log`, `qa-s22-retest2-compose-backend-readiness-fail.log` |
| TC-S22-002 | F-01 | AC-01, 02, 04 | **Pass** | S-01…S-06: backend ready 200 UP; no-auth `/api/v1/modules` 401; token 10 module ACTIVE; ui-manifest contract 1.0 12 screens; 4 legacy endpoint 404; token tenant `/platform/modules` 403 `PLATFORM_ACCESS_DENIED`; SM-1…SM-7 — `qa-s22-retest2-api.log`, `qa-s22-retest2-web-api-smoke.log` |
| TC-S22-003 | F-02 | AC-04, 05 | **Pass** | Setup wizard `/setup` Desktop+Mobile, negative first-run 401, positive 200 `SETUP_FIRST_RUN_SUCCESS`, status READY 10/10, login UI Desktop+Mobile → dashboard, 0 app console.error, overflow=0 — Hình 94–99, `qa-s22-retest2-setup-onboarding.log` |
| TC-S22-004 | F-03 | AC-04, 05, 09 | **Pass** | Giữ Pass 1.1 (không chạy lại UI module admin vòng 2); API toggle/dependency/403/audit B698-1…6 chạy lại Pass — `qa-s22-retest2-api.log` |
| TC-S22-005 | F-03/F-04 | AC-04, 05 | **Pass** | Giữ Pass 1.1 (context menu/drawer/Escape); mobile drawer vòng 2 14 id, hamburger 40×40, overflow=0 — Hình 106 |
| TC-S22-006 | F-03 | AC-04 | **Pass** | B698-1/B698-2: tắt `org-structure` → 409 `MODULE_DEPENDENCY_CONFLICT` `params.module` + dependents + `errors[0].params.module`; DB giữ ACTIVE — `qa-s22-retest2-api.log` |
| TC-S22-007 | F-03/F-13 | AC-04, 05, 06 | **Pass** | B698-3…B698-5: tắt inventory → 200 DB INACTIVE + audit; API 403 `MODULE_DISABLED_FOR_TENANT` `params.module` + `errors`; bật lại → ACTIVE + audit tăng + API 200 — `qa-s22-retest2-api.log` |
| TC-S22-008 | F-04 | AC-04, 05 | **Pass** | Giữ Pass 1.1; vòng 2 mobile drawer BUG-706 overflow=0, control min 40px, 0 id trùng — Hình 106 |
| TC-S22-009 | F-05 | AC-01, 04 | **Fail** | F05-1…F05-9: platform login/đổi mật khẩu, `/platform/modules` 10 dòng Desktop+Mobile, `/platform/tenants`, tenant detail Pass; **F05-7 Fail**: `GET/PUT /api/v1/platform/tenants/{id}/modules[...]` 404 `NOT_FOUND`, drawer “Cấu hình hạn mức khách thuê” lỗi 0 dòng (**BUG-713 High**) — Hình 110–114, `qa-s22-retest2-f05-platform.log` |
| TC-S22-010 | F-06 | AC-01, 02, 05 | **Pass (có caveat Low BUG-712)** | 10 bundle `/modules/<key>/main.js` 200 (SM-3); BUG-705/706 Verified (i18n/stable ID form, workflow tabs, mobile); deep link/legacy giữ Pass 1.1; caveat id trùng dòng bảng Lượt chạy workflow (BUG-712) |
| TC-S22-011 | F-07 | AC-05, 06, 09 | **Pass** | Public form Desktop+Mobile submit thật (response `2f077d3c-…`/`685dc07e-…`) → outbox `form.response.submitted` DELIVERED → workflow instance; draft/notfound tiếng Việt không raw key; responses badge “Bỏ qua”; 0 app console.error, overflow=0 — Hình 100–102, 105, 108, 109, `qa-s22-retest2-browser.log` |
| TC-S22-012 | F-08 | AC-06, 09 | **Pass (có caveat Low BUG-712)** | API E2E-1…E2E-5 Pass (idempotent submit, outbox DELIVERED, instance `EVENT`/`COMPLETED`, triggers JSON 428B, progress JSON 1.690B không leak); UI chi tiết lượt chạy Desktop+Mobile Pass (BUG-704 Verified); caveat BUG-712 — Hình 103, 107 |
| TC-S22-013 | F-09 | AC-06, 09 | **Blocked** | `plg_attendance_employee_refs=0` (`B-09-note`, DB snapshot) baseline BUG-186 → không chạy được punch E2E; kiosk device/session 200, kiosk employees 200 items 0, scope mismatch 403, wrong token 401, attendance admin endpoints 200 — `qa-s22-retest2-seed.log` |
| TC-S22-014 | F-10 | AC-05, 06 | **Pass** | Seed API C-01…C-03 Pass (warehouse/SKU/stock 200) vòng 2; UI inventory giữ Pass 1.1 (không chạy lại UI) — `qa-s22-retest2-seed.log` |
| TC-S22-015 | F-11 | AC-06 | **Fail** | Template/version `QA_S22_TEMPLATE` pass (G-01/G-02); **G-03 Fail**: `POST /api/v1/doctpl/outputs/render` 500 `DOCTPL_STORAGE_FAILED` (**BUG-711 High**); G-04 signed download bỏ qua; G-05 invalid token 404 `DOCTPL_QR_TOKEN_INVALID` Pass; valid QR `dtv1` Not Run browser (W10 bổ trợ); G-06 Info — `qa-s22-retest2-seed.log`, `qa-s22-retest2-storage-fail-evidence.log` |
| TC-S22-016 | F-12 | AC-06 | **Pass** | Seed API vòng 2 Pass: org branch/department/employee/assignment/kiosk/inventory/catalog/notification/office; UI/update sâu giữ Pass 1.1 (BUG-692…697 Verified) — `qa-s22-retest2-seed.log` |
| TC-S22-017 | F-13 | AC-04, 09 | **Blocked** | Disabled state Pass lại (B698-3…5); user không có `core:module:manage` Not Run vì không có API tạo/mời user tenant dùng được trong scope QA (SINGLE_COMPANY, không SQL role write) — giữ Blocked kèm hướng dẫn sprint sau tại §12.8 |
| TC-S22-018 | F-14 | AC-01, 02, 07, 10 | **Fail** | Đã chạy thật: `docker compose config --services` 4 service; backup/restore drill Pass (819.036 B, 155 bảng/851 dòng, counts khớp, negative `TARGET_NOT_EMPTY` exit 1); cold boot 69s healthy/66.795s/50.039s migration; RAM static 3.375 GiB ≤ 4 GB, RSS đo ~635.5 MiB; **Fail:** `npm run sme:up` exit 1 build web (BUG-708), first boot DB sạch fail V11.0.0 (BUG-709), readiness 503 (BUG-710), `sme:doctor` FAIL 4/13, không đạt 4/4 healthy — `qa-sme-up.log`, `qa-sme-backend-first-boot-migration-fail.log`, `qa-s22-retest2-compose-backend-readiness-fail.log`, `qa-s22-retest2-backup-restore.log`, `qa-s22-retest2-coldboot-measure.log`, `qa-s22-retest2-sme-status-doctor.log`, `qa-s22-retest2-topology-nfr.log` |
| TC-S22-019 | F-15 | AC-02, 08, 09, 10 | **Pass (có caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` PASS `errors: []`; `check-docs docs/sprints/sprint_22_modular_monolith docs/06_user_guides` exit 1 do 3 anchor lỗi có sẵn trong `docs/06_user_guides/sprint_13_inventory_user_guide.md` (baseline 2026-12-16, không do QA 1.2 chạm tới, ngoài write scope QA); 0 `.spec.ts` mới; 0 secret/token/password thật trong docs/evidence (kiểm grep giá trị secret); HEAD `453e9017`, không commit/push/merge/tag/PR, write scope đúng — bằng chứng cuối §12.13–§12.14 |
| TC-S22-020 | F-15/F-16 | AC-03, 09 | **Pass** | DB read-only snapshot vòng 2: 155 bảng public, 121 RLS enabled/121 forced, `openerp_app` NOSUPERUSER NOBYPASSRLS, 79 migration; restore counts khớp; giữ đối chiếu W10 RLS/migrator logs — `qa-s22-retest2-db-readonly-snapshot.log`, `qa-s22-retest2-backup-restore.log` |
| TC-S22-021 | F-16 | AC-05, 09 | **Pass (có caveat Low BUG-712)** | BUG-705 Verified i18n vi/en dictionary 5006 key + UI tiếng Việt không raw key; BUG-706 Verified stable ID form/workflow tabs/mobile drawer; 0 console.error, overflow=0, touch≥40; theme/language switcher giữ Pass 1.1; caveat BUG-712 Low id trùng dòng bảng Lượt chạy — Hình 100–109 |

**Tổng TC 1.2:** 16 Pass / 3 Fail / 2 Blocked / 0 Not Run. **Tổng Flow:** 11 Pass / 3 Fail / 2 Blocked / 0 Not Run.

### 12.13 Evidence index vòng 2 (`evidence/s22-qa-2026-12-18/`)

Thư mục mới `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/s22-qa-2026-12-18/` gồm **17 log sanitized + 21 ảnh full-viewport** (không token/mật khẩu/bootstrap secret; credential local chỉ ở `.tmp/` gitignored; `backups/` gitignored; giữ nguyên toàn bộ 54 ảnh 1.0 + 39 ảnh 1.1 trong `evidence/s22-qa-2026-12-17/`):

| Log | Nội dung | Ghi chú |
| :--- | :--- | :--- |
| [qa-sme-up.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-up.log) | Log đầy đủ `npm run sme:up` lần đầu (sinh `.env`/JWT key; build web fail 482 lỗi; exit 1) | 509 KB; không in secret |
| [qa-sme-backend-image-build.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-image-build.log) | Log `docker compose build backend` exit 0 | 540 KB |
| [qa-sme-backend-first-boot-migration-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-first-boot-migration-fail.log) | First boot backend DB sạch: Flyway V11.0.0 `PLUGIN_DB_CONTROL_ROLE_MISSING`, crash-loop | 101 KB |
| [qa-s22-retest2-compose-backend-readiness-fail.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-compose-backend-readiness-fail.log) | Compose backend sau role workaround: `/q/health/ready` 503 JSON, env sanitized, log health down, healthcheck config, cleanup | — |
| [qa-s22-retest2-setup-onboarding.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-setup-onboarding.log) | Setup/onboarding 16 Pass/0 Fail: `.env`, setup wizard, negative 401, first-run 200, READY, login UI Desktop+Mobile | — |
| [qa-s22-retest2-web-api-smoke.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-web-api-smoke.log) | Smoke same-origin 7 Pass/1 Info: `/`, `/healthz`, 10 bundle, form i18n, setup status, backend ready, legacy | — |
| [qa-s22-retest2-seed.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-seed.log) | Seed qua API chính thức 35 Pass/1 Fail (G-03 `DOCTPL_STORAGE_FAILED`)/2 Info | — |
| [qa-s22-retest2-storage-fail-evidence.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-storage-fail-evidence.log) | Bằng chứng BUG-711: uid 10001, `/app` root-owned, `/app/data` không tồn tại, `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` unset | — |
| [qa-s22-retest2-api.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-api.log) | API retest 61 Pass/0 Fail/3 Info: S-01…S-06, BUG-705 dict/host, form/workflow/employee/catalog/module/outbox E2E, BUG-704, BUG-707 frontend URL | — |
| [qa-s22-retest2-browser.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log) | Browser Desktop+Mobile 12 Pass/0 Fail: public form submit/E2E, draft/notfound i18n, responses i18n, workflow run detail, form IDs, mobile drawer | 0 console.error |
| [qa-s22-retest2-f05-platform.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-f05-platform.log) | F-05 platform admin 7 Pass/1 Fail (F05-7 404 BUG-713)/2 Info + cleanup support session/platform fixture | — |
| [qa-s22-retest2-backup-restore.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-backup-restore.log) | Backup 819.036 B/sha256/1.682 dòng; restore DB sạch 155 bảng/851 dòng; compare counts; negative `TARGET_NOT_EMPTY`; drop DB | — |
| [qa-s22-retest2-coldboot-measure.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-coldboot-measure.log) | Cold boot đo thật: health t=0…65s starting, t=69s healthy; 79 migration 50.039s; app started 66.795s | QA workaround role + read |
| [qa-s22-retest2-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-db-readonly-snapshot.log) | DB read-only: 155 bảng, 121/121 RLS, openerp_app f/f, roles, counts, platform_super_admins=0, employee_refs=0, flyway 79 | — |
| [qa-s22-retest2-sme-status-doctor.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-sme-status-doctor.log) | `sme:status` + `sme:doctor` trên topology QA harness: backend/web missing, `all 4 services healthy: no`, doctor FAIL 4/13 | — |
| [qa-s22-retest2-topology-nfr.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-topology-nfr.log) | Snapshot topology/NFR: compose services 4, static limits 3.375 GiB, docker stats RSS (~635.5 MiB), volumes, backups | — |
| [qa-s22-retest2-final-state.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-final-state.log) | Trạng thái cuối: HEAD `453e9017`, không `.env`/`*.pem`/`backups/` untracked; không container nào còn chạy; volume `open-erp_*` + `openerp-pgdata/redisdata/storage` giữ nguyên; backup dump còn; metadata secret local gitignored; kết quả `check-docs` Sprint 22 PASS + lệnh gộp user guides còn 3 anchor lỗi baseline | — |

**Danh mục 21 ảnh mới (Hình 94–114, tất cả nhúng inline trong §12.4/§12.7/§12.8):**

| Hình | File | Nội dung | Viewport |
| :--- | :--- | :--- | :--- |
| 94 | `retest2-first-run-setup-desktop.png` | First-run `/setup` trước khởi tạo | 1440×1000 |
| 95 | `retest2-first-run-setup-mobile.png` | First-run `/setup` trước khởi tạo | 390×844 |
| 96 | `retest2-onboarding-login-desktop.png` | Login sau first-run | 1440×1000 |
| 97 | `retest2-onboarding-login-mobile.png` | Login sau first-run | 390×844 |
| 98 | `retest2-onboarding-dashboard-desktop.png` | Dashboard sau đăng nhập | 1440×1000 |
| 99 | `retest2-onboarding-dashboard-mobile.png` | Dashboard sau đăng nhập | 390×844 |
| 100 | `retest2-bug705-public-submit-desktop.png` | Public form submit thành công (BUG-705) | 1440×1000 |
| 101 | `retest2-bug705-public-draft-desktop.png` | Public form nháp thông báo tiếng Việt | 1440×1000 |
| 102 | `retest2-bug705-public-notfound-desktop.png` | Public form không tồn tại thông báo tiếng Việt | 1440×1000 |
| 103 | `retest2-bug704-workflow-run-detail-desktop.png` | Workflow chi tiết lượt chạy | 1440×1000 |
| 104 | `retest2-bug706-form-screen-desktop.png` | Form screen stable ID duy nhất | 1440×1000 |
| 105 | `retest2-bug705-form-responses-desktop.png` | Form responses badge “Bỏ qua” | 1440×1000 |
| 106 | `retest2-bug706-mobile-nav-drawer-mobile.png` | Mobile nav drawer + hamburger | 390×844 |
| 107 | `retest2-bug704-workflow-run-detail-mobile.png` | Workflow chi tiết lượt chạy | 390×844 |
| 108 | `retest2-bug705-public-draft-mobile.png` | Public form nháp mobile | 390×844 |
| 109 | `retest2-bug705-public-submit-mobile.png` | Public form submit mobile | 390×844 |
| 110 | `retest2-f05-platform-modules-desktop.png` | Platform modules 10 phân hệ | 1440×1000 |
| 111 | `retest2-f05-platform-tenants-desktop.png` | Platform tenants list | 1440×1000 |
| 112 | `retest2-f05-platform-tenant-modules-error-desktop.png` | Drawer tenant modules lỗi 404 | 1440×1000 |
| 113 | `retest2-f05-platform-modules-mobile.png` | Platform modules mobile | 390×844 |
| 114 | `retest2-f05-platform-tenant-modules-error-mobile.png` | Drawer tenant modules lỗi 404 mobile | 390×844 |

**Ảnh/log cũ giữ nguyên:** `evidence/s22-qa-2026-12-17/` (54 ảnh 1.0) và `evidence/s22-qa-2026-12-17/retest/` (39 ảnh 1.1) không bị ghi đè/xóa; các log W10 `evidence/w10-*.log` giữ nguyên.

### 12.14 Giới hạn, rủi ro và mục Blocked/Not Run còn lại

- **Chặn DoD/verdict:** còn **5 High Open** (BUG-708, BUG-709, BUG-710, BUG-711, BUG-713) và **1 Low Open** (BUG-712); **AC-S22-07 Fail**; QA verdict 1.2 **FAIL** — QA không ký Pass, không đề nghị đóng Sprint/release. PM cần giao `sdlc-developer` fix và cho QA retest 1.3 trên cùng TR.
- **`npm run sme:up` chưa Pass:** 3 lỗi độc lập chặn cụm 4/4 healthy (BUG-708 build web, BUG-709 role DB sạch, BUG-710 read datasource readiness). Sau khi fix phải chạy lại thật `npm run sme:up` từ volume `openerp-pgdata` sạch, xác nhận `exit 0`, 4/4 healthy, `sme:status`/`sme:doctor` Pass; QA retest 1.3 không được chấp nhận workaround harness thay cho `sme:up`.
- **QA fallback harness không phải sản phẩm:** retest BUG-704/705/706/707, first-run và E2E vòng 2 chạy trên harness (backend image thật + web dist rebuild + nginx tạm + workaround role/read override) — chứng minh hành vi sản phẩm nhưng **không thay thế** nghiệm thu compose 4 container healthy. Web image compose (`Dockerfile.web`) chưa từng build thành công; cần kiểm lại UI trên đúng ảnh web sau fix BUG-708.
- **BUG-711 (document-template/form storage container):** render trong container fail 500 `DOCTPL_STORAGE_FAILED`; signed download/QR valid không kiểm được trong container; `form.files.storage-dir` tương đối chưa test upload file form (cùng cấu hình, cần rà soát khi fix). Các luồng doctpl email/batch/PDF không chạy lại vòng này.
- **F-13 Blocked (`core:module:manage` permission-negative):** không có API tạo/mời user tenant dùng được trong scope QA; SINGLE_COMPANY chỉ có admin; không SQL write đổi role. Hướng dẫn sprint sau: cung cấp API IAM invite/create user + gán role (hoặc fixture QA được duyệt) rồi kiểm 403/ẩn nút module admin bằng user không có quyền.
- **F-09 Blocked (attendance punch):** `plg_attendance_employee_refs=0` (baseline BUG-186, không có sync job) xác nhận lại vòng 2; kiosk session/employees/scope 403/device token 401/admin endpoints Pass. Cần xử lý BUG-186 hoặc luồng seed projection chính thức trước khi test punch E2E.
- **QR `dtv1` valid token:** vẫn **Not Run** browser path; invalid token 404 đã kiểm (G-05); valid token không phơi qua API/HTML sản phẩm; bằng chứng bổ trợ W10 `PublicSurfaceGapIntegrationTest`; BUG-711 chặn render output trong container nên không thể tạo signed output/QR hợp lệ vòng này.
- **NFR chưa đo trên cụm compose 4/4 healthy:** RAM thực đo ~635.5 MiB là RSS của harness (backend/web QA không áp limit compose); static limits tổng 3.375 GiB ≤ 4 GB mục tiêu; cold boot 66.795s > mục tiêu đề xuất 60s (vượt 6.795s, owner `sdlc-developer` nếu cần tối ưu) nhưng 69s healthy < 120s start_period; host tham chiếu 4vCPU/8GB chưa chuẩn hóa; không có số đo warm-start healthy đầy đủ (compose 503 do BUG-710).
- **Phạm vi chưa chạy lại toàn bộ vòng 2:** không chạy lại UI module admin, 10 module screen deep, theme sáng/tối, language switcher UI, full `mvn test` backend/plugin; các phần này giữ kết quả 1.1. Rủi ro hồi quy do thay đổi shared UI (topbar/mobile drawer/workflow tabs/form screen) đã kiểm ở form/workflow/mobile drawer nhưng chưa quét lại mọi module; các luồng sâu inventory (receipt/transfer/stocktake/period/audit), office (edit/save/version/PDF), catalog (import/export/relations), notification settings, doctpl email/batch, employee onboarding accept/privacy action chưa chạy lại sâu vòng 2.
- **Platform admin bootstrap/cleanup:** F-05 chạy được bằng fixture tạm; `admin-cli grant-admin` báo lỗi audit attribution (`No user available to attribute the CLI audit entry`) dù tạo được dòng; API/CLI chặn tự revoke (`PLATFORM_SELF_DISABLE_FORBIDDEN`), QA phải xóa fixture bằng SQL cleanup. Cần quy trình bootstrap/revoke platform admin sạch cho operator (ghi nhận cho PM/Architect; chưa tạo bug riêng).
- **BUG-712 Low:** id trùng giữa 5 dòng bảng Lượt chạy workflow (`workflow-screen-btn-23`, `workflow-screen-badge-10/11`) không chặn thao tác nhưng vi phạm Stable Element ID Invariant; nên xử lý cùng đợt fix (cùng pattern `form-screen-btn-*-<id>` đã sửa).
- **Secret/evidence:** không có mật khẩu/token/bootstrap secret/secret thật trong docs/evidence/ảnh vòng 2; `.env`, `deployments/docker/secrets/jwt/*.pem`, `backups/`, `.tmp/` đều gitignored; `git status --porcelain` không có `.env`/`*.pem`/`backups/`; các giá trị secret chỉ kiểm tra độ dài/presence, không copy giá trị.
- **`check-docs` lệnh gộp với `docs/06_user_guides` còn lỗi baseline ngoài phạm vi:** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` → PASS `errors: []` (66 file, 988 link, 817 item); nhưng lệnh gộp `docs/sprints/sprint_22_modular_monolith docs/06_user_guides` → exit 1 với 3 lỗi `missing anchor` trong `docs/06_user_guides/sprint_13_inventory_user_guide.md` (file đã `M` trong baseline working tree từ 2026-12-16, QA không sửa theo ràng buộc write scope): `#38-luồng-8--tra-cứu-thẻ-kho`, `#39-luồng-9--báo-cáo-xntaging-70-dòng-70-id`, `#310-luồng-10--lịch-sử-duyệt-và-truy-vết` (heading hiện tại là `3.8. Tra cứu thẻ kho`, `3.9. Báo cáo XNT/Aging, 70 dòng 70 ID`, `3.10. Lịch sử duyệt và truy vết`). QA không sửa ngoài `08_testing/**`/`BUG-*`/`scripts/qa`; kiến nghị PM giao owner Sprint 13 hoặc docs owner cập nhật 3 link trong user guide rồi chạy lại lệnh gộp. Đây là lỗi tài liệu có sẵn, không làm thay đổi kết luận sản phẩm 1.2.
- **Trạng thái cuối hạ tầng:** 2 container QA harness đã xóa, `npm run sme:down` (không `-v`) dừng 2 container compose `openerp-postgres-primary`/`openerp-redis`; volume `openerp-pgdata`, `openerp-redisdata`, `openerp-storage` và toàn bộ volume cũ giữ nguyên; backup dump + `.sha256` giữ trong `backups/`; không commit/push; HEAD vẫn `453e9017`.
- **Đề nghị PM/DoD:** không đóng Sprint ở 1.2; giao `sdlc-developer` fix BUG-708/709/710/711/713 (High) + BUG-712 (Low), ưu tiên BUG-708/709/710 để stack `sme:up` chạy được thật, BUG-711 cho doctpl/form storage container, BUG-713 cho platform tenant modules + test hồi quy; sau fix QA retest 1.3 (cập nhật cùng file này) gồm `npm run sme:up` sạch, doctor 4/4, F-05, G-03/G-04, kiểm lại BUG-712.

### 12.15 Sign-off 1.2

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off (1.2) | **FAIL — QA verdict 1.2**: `npm run sme:up` thật Fail (BUG-708/709/710 High), AC-S22-07 Fail; 5 High Open (BUG-708/709/710/711/713) + 1 Low Open (BUG-712); BUG-704/705/706/707 Verified/Done (707 caveat phạm vi); Flow 11 Pass / 3 Fail / 2 Blocked; TC 16 Pass / 3 Fail / 2 Blocked; AC 6 Pass / 4 Fail. QA không ký Pass, không báo cáo khống; các giới hạn/Blocked ghi tại §12.14. | `sdlc-qa` / 2026-12-18 | TR-S22-001 1.2 §12; branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round 1/2 (uncommitted); image `openerp/openerp-backend:sme-local` + web dist rebuild; DB mới `openerp`; evidence `evidence/s22-qa-2026-12-18/` |
| PM DoD gate | **Pending** — PM quyết định trên cơ sở verdict QA 1.2 + `REV-S22-001`; QA đề nghị **chưa đóng DoD**, giao developer fix 5 High + 1 Low rồi retest 1.3 | `sdlc-pm` / — | `REV-S22-001` chưa cập nhật sau 1.2 |
| Customer acceptance | **Pending** — chưa ký | Khách hàng / — | Chưa có nguồn xác nhận |

QA chỉ ký vai trò QA theo kết quả thật; không ký thay PM/khách hàng; không tuyên bố Sprint Done/Approved/Closed.


---

## 13. Retest TR-S22-001 1.3 (2026-12-18) — retest vòng 3: `npm run sme:up` thật trên volume sạch & xác nhận fix BUG-708…713

### 13.1 Tóm tắt và verdict 1.3

**Verdict QA 1.3: PASS.** QA đã chạy lại thật **`npm run sme:up`** (không `--no-build`) trên volume PostgreSQL 16 mới tinh, đo NFR, chạy first-run/onboarding thật, backup→restore drill thật, seed + API + Dual-Mode browser (Desktop `1440×1000` + Mobile `390×844`) trên **đúng cụm compose 4 container** (web `openerp-web` → backend `openerp-backend` → `openerp-postgres-primary` + `openerp-redis`), retest đầy đủ **F-05 platform tenant module switch** (BUG-713) và **F-13 permission-negative `core:module:manage`** trên backend SAAS tạm cô lập (DB riêng, đã dọn), và xác nhận kết quả fix vòng 3 của `BUG-708/709/710/711/712/713`. **Không có PASS khống:** mọi kết quả dưới đây gắn log sanitized + ảnh chụp mới trong `evidence/s22-qa-2026-12-18-r3/`.

- **`npm run sme:up` thật trên volume sạch: PASS — exit 0 (tổng 218s).** Volume `openerp-pgdata` cũ (dữ liệu QA 1.2) được backup sang volume mới `openerp-pgdata-qa12-bak` (`diff -r` OK, 3.140 file) rồi mới xoá để Postgres khởi tạo lại từ đầu; toàn bộ volume `open-erp_*` không bị đụng. `docker compose up -d --build` build thành công cả 2 image (các layer dùng cache từ build clean fix vòng 3 của developer), 4 container `openerp-postgres-primary`/`openerp-redis`/`openerp-backend`/`openerp-web` **healthy 4/4**; `sme:status` → `all 4 services healthy: yes`; `sme:doctor` → **PASS 13/13**; `/q/health/ready` → **200 UP** với `read` UP, `<default>` UP, Redis UP (env container không có `QUARKUS_DATASOURCE_READ_*`); web `/healthz` 200.
- **BUG-709 Verified:** Postgres fresh init (script 01–04) tạo đủ **5 role control-plane**; backend Flyway log `Successfully applied 79 migrations … now at version v12.12.0`; `flyway_schema_history` 79 success, bản ghi mới nhất `12.12.0`; backend healthy, không crash-loop.
- **BUG-708 Verified:** web image `openerp/openerp-web:sme-local` (139 MB) được `openerp-web` dùng thật; `/usr/share/nginx/html/` có `index.html` 13.458 B, đủ **10/10** `modules/<key>/main.js`, `i18n/vi.json` 298.838 B + `i18n/en.json` 267.354 B (**5006 key** mỗi file); `GET /`, `/healthz`, 10 bundle, i18n, `/api/v1/setup/status`, 4 legacy plugin endpoint 404 đều Pass trên cụm thật.
- **BUG-710 Verified:** `/q/health/ready` 200 UP (`read` UP, `<default>` UP, Redis PONG) trên container compose thật không override env; log first boot 0 lỗi `localhost:5432/openerp_dev`/`DataSource 'read'`/`Reporting health down`; healthy cả cold boot và warm restart.
- **BUG-711 Verified:** trên container compose thật, `POST /api/v1/doctpl/outputs/render` → **201 `DOCTPL_OUTPUT_RENDERED`** (`snapshotId=1217f67b-0c08-4ac7-8243-34ef9981da10`, HTML, sha256 prefix `09ea8eb60f1c`); `POST /outputs/{id}/download-url` → **200 `DOCTPL_SIGNED_URL_ISSUED`** (300s); `GET` signed URL → **200, 2.495 byte**, `Cache-Control: private, no-store`, `X-Content-Type-Options: nosniff`; blob lưu trên volume `/var/lib/openerp/object-storage/doctpl/...` (2.495 B); thư mục `doctpl` + `form-files` thuộc `openerp:openerp` (uid 10001) ghi được.
- **BUG-713 Verified / F-05 Pass (25/25):** `GET /api/v1/platform/tenants/{id}/modules` → **200 `PLATFORM_TENANT_MODULE_LIST_SUCCESS` đủ 10 module**; `PUT .../modules/attendance` INACTIVE→ACTIVE → **200 `PLATFORM_MODULE_UPDATED_SUCCESS`** kèm audit `PLATFORM_MODULE_DISABLE`/`PLATFORM_MODULE_ENABLE` + DB `source=PLATFORM` persisted; validation/conflict 404/409/400/409 đúng; UI `/platform/modules`, `/platform/tenants`, drawer “Cấu hình hạn mức khách thuê” Desktop+Mobile hiển thị **10 dòng phân hệ, không còn lỗi “Không tìm thấy dữ liệu yêu cầu.”**, toggle qua drawer hoạt động (badge “TẠM DỪNG”, toast, drawer đóng), bật lại 10/10 ACTIVE; cleanup sạch: support session `REVOKED`, platform logout, `platform_super_admins=0`, tenant login 200; tenant token gọi platform tenant modules → 403 `PLATFORM_ACCESS_DENIED`.
- **F-13 / TC-S22-017 Pass (17/17):** trên backend SAAS tạm cô lập (`openerp-s22-qa-saas`, DB riêng `openerp_qa_saas`, port `:8089`, đã xoá container + drop DB sau test), `POST /api/v1/auth/register/business` tạo tenant + admin; admin tạo role `QA_MODULE_VIEWER` chỉ có `core:module:read`, gán role, gỡ `TENANT_ADMIN`; user giới hạn login (JWT chỉ có `core:module:read`, không có `core:module:manage`); `GET /api/v1/tenant/modules` 200; **`PUT /api/v1/tenant/modules/attendance` → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`** (DB giữ 10/10 ACTIVE); UI `/settings/modules` Desktop+Mobile hiển thị 10 dòng, nút toggle **disabled** + tooltip i18n “Bạn không có quyền thay đổi trạng thái phân hệ.”, drawer confirm disabled, `overflow=0`, 0 app `console.error`, 0 duplicate id.
- **BUG-712 Reopened (Low) — residual:** 3 id tĩnh nêu trong bug (`workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11`) **đã hết 0 lần**; bảng **Lượt chạy** (3 dòng Desktop, 2 dòng Mobile) có nút/badge keyed theo UUID duy nhất, mở chi tiết **dòng thứ 2** bằng `#workflow-screen-btn-open-<runId>` thành công (BUG-704 vẫn Pass); bảng **Việc của tôi** 0 dòng/0 trùng; bảng **Luồng** có nút sửa + badge keyed theo UUID định nghĩa và unique — **nhưng** tab Luồng còn **id trùng `workflow-screen-icon-13` xuất hiện 2 lần** (2 định nghĩa, cả Desktop lẫn Mobile) do `[hostId]` tĩnh trong nút Sửa nằm trong `@for`. Do đó tiêu chí “DOM audit 0 duplicate id” chưa đạt → QA **Reopen BUG-712 (Low)**, không chặn AC-S22-06; là caveat duy nhất còn mở.
- **Hồi quy BUG-704/705/706/707:** Pass lại trên cụm thật (API 61/61; browser 12/13 với 1 Fail duy nhất là bước audit mới của BUG-712 residual; form/workflow/mobile drawer/IDs đều Pass). Không có hồi quy.
- **Seed + backup/restore + first-run trên DB sạch:** setup/onboarding **16/16**; smoke web/API **7/7**; seed API chính thức **42/42**; backup `backups/openerp-2026-12-17T20-55-06-143Z.dump` (**817.586 B**, sha256 `f2cedde6…66efe9`), restore vào DB sạch `openerp_restore_qa_s22` exit 0 (**155 bảng, 818 dòng**), đối chiếu số dòng khớp 100%, negative restore DB không rỗng → exit 1 `TARGET_NOT_EMPTY`, đã drop DB.
- **NFR thực đo:** cold boot container backend từ `StartedAt` → app started **139,81s** (Quarkus `started in 134.280s`; Flyway 79 migration **80,915s**), backend healthy ≤**145,3s** (web container bắt đầu khi backend healthy), 4/4 healthy ~**216s** sau khi bắt đầu lệnh `npm run sme:up` (up.mjs in `stack healthy in 10s`, tổng lệnh 218s) — **vượt mục tiêu đề xuất backend ready ≤ 60s (advisory, +74–80s; đo thực tế, không bào chữa)**; warm restart (`docker compose restart backend`) app started **9.874s**, ready 200 sau **11,06s**, healthy sau **11,78s**; RAM `docker stats` 4 container compose (cold) PG 87,2 MiB / Redis 7,68 MiB / backend 465,4 MiB / web 10,49 MiB = **~570,8 MiB** (limit tổng 3,375 GiB ≤ 4 GB mục tiêu; steady-state sau thao tác ~581,4 MiB). Log boot vẫn còn 10 dòng ERROR `Tenant-scoped connection requires an active JTA transaction` (JPA Startup Thread — D-S22-PM-02 đã biết, không chặn readiness).
- **Verdict chỉ là kết quả QA:** QA chỉ ký vai trò QA; không ký thay PM/khách hàng; không tuyên bố Done/Approved/Closed. Đề nghị PM chạy DoD gate trên verdict 1.3; điểm mở duy nhất là **1 Low Reopened (BUG-712 residual)** và **F-09 Blocked baseline BUG-186**; QR `dtv1` valid token vẫn **Not Run** browser path.

| Kết quả 1.3 | Giá trị |
| :--- | :--- |
| Tổng số flow / TC | 16 flow (F-01…F-16) / 21 TC (TC-S22-001…021) |
| Flow Pass / Fail / Blocked / Not Run | **15 / 0 / 1 / 0** — Blocked: F-09 (baseline BUG-186) |
| TC Pass / Fail / Blocked / Not Run | **20 / 0 / 1 / 0** — Blocked: TC-S22-013 (baseline BUG-186) |
| Critical / High mở | **0 / 0** — BUG-708, 709, 710, 711, 713 → Verified/Done |
| Medium / Low mở | **0 / 1** — Low Reopened: BUG-712 (residual `workflow-screen-icon-13` tab Luồng) |
| Bug vòng 3 | BUG-708/709/710/711/713 → **Verified/Done**; BUG-712 → **Reopened (Low)**; BUG-704/705/706/707 giữ Verified/Done (hồi quy Pass); không tạo bug mới |
| AC | **10 Pass / 0 Fail / 0 Blocked** — AC-01…10 Pass kèm caveat: AC-05 caveat Low BUG-712; AC-06 F-09 Blocked baseline; AC-07 cold boot advisory + D-S22-PM-02; AC-08 3 anchor lỗi có sẵn user guide Sprint 13 |
| Baseline / artifact đã kiểm | HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2/3 (uncommitted); image `openerp/openerp-backend:sme-local` (592 MB) + `openerp/openerp-web:sme-local` (139 MB); cụm compose thật `npm run sme:up` exit 0; DB `openerp` trên volume mới tinh; Flyway 79 → `v12.12.0` |
| Bằng chứng | **32 ảnh mới** nhúng inline §13.3/§13.5/§13.6 + **24 log sanitized** trong `evidence/s22-qa-2026-12-18-r3/`; giữ nguyên evidence cũ `s22-qa-2026-12-17/` (54 ảnh 1.0 + 39 ảnh 1.1) và `s22-qa-2026-12-18/` (21 ảnh + 17 log 1.2) |

Kết quả script/lệnh thật vòng 3:

| Script / lệnh | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| `npm run sme:up` (không `--no-build`, volume Postgres sạch) | **Pass — exit 0** | 218s tổng; build 2 image thành công (layer CACHED từ build fix vòng 3); 4/4 healthy; `stack healthy in 10s`; log `qa-r3-sme-up.log` |
| `npm run sme:status` / `npm run sme:doctor` | **Pass** | `all 4 services healthy: yes`; doctor **PASS 13/13** (exit 0), chạy 2 lần (sau `sme:up` và sau warm restart) |
| Volume backup `openerp-pgdata` → `openerp-pgdata-qa12-bak` | **Pass** | 3.140 file; `diff -r` OK; xoá `openerp-pgdata`; `open-erp_*` nguyên vẹn; `qa-r3-volume-backup-remove.log` |
| `node scripts/qa/s22-retest3-setup-onboarding.mjs` | **16 Pass / 0 Fail** | `.env` 12 key; `/setup` Desktop+Mobile; secret sai 401; first-run thật 200; READY 10/10; login/dashboard Desktop+Mobile; 6 ảnh |
| `node scripts/qa/s22-retest3-smoke.mjs` | **7 Pass / 0 Fail / 1 Info** | `/`, `/healthz`, 10 bundle 200, form i18n vi/en 5006 key, setup READY, ready 200 (read/default/Redis), 4 legacy 404 |
| `node scripts/qa/s22-retest3-seed.mjs` | **42 Pass / 0 Fail / 2 Info** | Seed chỉ qua API chính thức; **G-03 render 201 + G-04 signed download 200/2.495 B Pass**; B-09-note employee_refs=0 (baseline BUG-186); G-06 QR valid token không phơi |
| `node scripts/qa/s22-retest3-api.mjs` | **61 Pass / 0 Fail / 3 Info** | S-01…S-06; B705 vi/en dictionary; B690/B691; B704-1 triggers JSON; B692…B698; E2E-1…E2E-5 public form→outbox DELIVERED→workflow instance |
| `node scripts/qa/s22-retest3-browser.mjs` | **12 Pass / 1 Fail** | 1 Fail là bước audit mới `B712-workflow-flows-tasks-ids-desktop` do residual `workflow-screen-icon-13` (BUG-712 Reopened); các bước BUG-704/705/706 Pass; 0 app console.error; overflow=0 |
| `node scripts/qa/s22-retest3-bug712-audit.mjs` | **2 Pass / 2 Fail / 1 Info** | Runs + inbox 0 trùng, id keyed; flows tab còn `workflow-screen-icon-13` ×2 (Desktop+Mobile) → evidence reopen BUG-712 |
| `node scripts/qa/s22-retest3-f05-platform.mjs` | **25 Pass / 0 Fail / 1 Info** | BUG-713 GET/PUT/audit/DB/UI Desktop+Mobile + cleanup sạch; 8 ảnh |
| `node scripts/qa/s22-retest3-f13-permission.mjs` | **17 Pass / 0 Fail / 1 Info** | SAAS tạm cô lập (DB `openerp_qa_saas`, `:8089`) — register/business, role viewer `core:module:read`, gỡ TENANT_ADMIN, PUT 403, UI toggle disabled Desktop+Mobile; 4 ảnh |
| `npm run sme:backup` + `node scripts/sme/restore.mjs` drill | **Pass** | Dump 817.586 B/sha256; restore DB sạch 155 bảng/818 dòng; counts khớp; negative `TARGET_NOT_EMPTY` exit 1; DB drill đã drop |
| Cold boot đo thật / warm restart đo thật | **Đã đo (advisory)** | Cold: app started 134.280s / Flyway 80.915s / backend healthy ≤145,3s / 4-4 healthy ~216s; Warm: app started 9.874s / ready 11,06s / healthy 11,78s |

### 13.2 Baseline, môi trường, dữ liệu và lệnh đã chạy

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` (không đổi), working tree gồm Sprint 13 + Sprint 22 W1–W10 + fix round 1/2/3 `BUG-689…713` (uncommitted). QA **không** commit/push/merge/tag/PR; **không** sửa code/frontend/config/migration (`V12*.sql`); chỉ ghi `08_testing/**`, bug files `07_items/BUG-*.md`, script QA `scripts/qa/s22-retest3-*.mjs`; **không** sửa evidence cũ `s22-qa-2026-12-17/` và `s22-qa-2026-12-18/`.
- **Chuẩn bị volume sạch an toàn cho BUG-709:** volume `openerp-pgdata` (dữ liệu QA 1.2) được copy sang volume mới `openerp-pgdata-qa12-bak` bằng container tạm `postgres:16-alpine` (`cp -a`, 3.140 file, `diff -r` OK) trước khi `docker volume rm openerp-pgdata`; các volume cũ `open-erp_*` (kafka/minio/postgres_primary/redis/registry/web_angular_cache/web_node_modules) **không bị đụng**; `backups/` cũ (dump 1.2 819.036 B) giữ nguyên; port 8080/8088/5432/6379 rảnh trước khi up.
- **Môi trường chạy thật:** Windows 10 Pro, Git Bash, Node v24.15.0, Docker Desktop Engine 29.6.2, Docker Compose v5.3.1; `.env` hiện hữu (12 key, `SINGLE_COMPANY`, `OPENERP_BOOTSTRAP_SECRET` 48-hex — không in giá trị) + JWT key pair local gitignored; cụm compose default 4 service (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend`, `openerp-web`) chạy bằng **`npm run sme:up` thật** (không `--no-build`).
- **Dữ liệu:** DB `openerp` trên volume mới tinh; first-run thật tạo tenant `QA S22 Demo` slug `qa-s22-demo` (tenant id `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`), admin `qa-admin@example.com` role `TENANT_ADMIN` (mật khẩu local tạm chỉ ở `.tmp/qa-s22-r3-creds.json` gitignored, không ghi docs/evidence); seed nghiệp vụ **chỉ qua API/UI chính thức** (`scripts/qa/s22-retest3-seed.mjs` + public form submit thật qua browser); SQL chỉ `SELECT` read-only để đối chứng, tạo/drop DB drill, và dọn fixture platform admin tạm.
- **Platform admin tạm (F-05):** nâng `qa-admin@example.com` qua `admin-cli bootstrap` chạy trong container backend thật (env `OPENERP_PLATFORM_BOOTSTRAP_EMAILS`, `OPENERP_ADMIN_BOOTSTRAP_SECRET` chỉ trong shell; log `Platform bootstrap: granted SUPER_ADMIN to qa-admin@example.com`), bật support session audited (`POST /api/v1/internal/support/sessions`, `ttl_seconds=3600`), đổi mật khẩu bắt buộc, login platform `SUPER_ADMIN`; sau test **dọn sạch**: `DELETE /api/v1/internal/support/sessions/current` → 200 `SUPPORT_SESSION_DISABLED`, logout platform token, xoá dòng `platform_super_admins` tạm → `count=0`, xác nhận tenant login 200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN`, support session state `REVOKED`.
- **SAAS tạm cho F-13:** container tạm `openerp-s22-qa-saas` từ cùng image `openerp/openerp-backend:sme-local`, network `openerp-net`, `:8089`, `OPENERP_DEPLOYMENT_MODE=SAAS`, DB riêng `openerp_qa_saas` (tạo mới, 79 migration → `v12.12.0`, `started in 66.747s`), hoàn toàn tách khỏi DB `openerp`/tenant `qa-s22-demo`. (Lần chạy đầu QA bị Git Bash chuyển sai env path `/deploy/secrets/...` thành `C:/Program Files/Git/...` nên login 500 `MalformedURLException: unknown protocol: c`; đã dựng lại container với `MSYS_NO_PATHCONV=1` + DB mới và chạy sạch 17/17 — đây là lỗi thao tác shell của QA, không phải lỗi sản phẩm.) Sau test: xoá container + `DROP DATABASE openerp_qa_saas` (`saas_db_exists=0`).
- **Không SQL business write:** dữ liệu nghiệp vụ seed hoàn toàn qua API/UI chính thức; SQL chỉ read-only đối chứng, tạo/drop DB drill/SAAS, và xoá fixture `platform_super_admins` tạm như QA 1.2.
- **Lệnh đã chạy:** xem bảng 13.1. **Lệnh không chạy:** `git commit/push/merge/tag/PR`; `docker compose down -v`/xoá volume; sửa code/frontend/config/`V12*.sql`; full `mvn test` backend/plugin; đọc-read-replica tests; doctpl email/batch/PDF; upload endpoint file form (chỉ xác nhận thư mục ghi được); rebuild Docker web/backend image from-scratch (layer CACHED từ build sạch của developer sau fix).
- **Trạng thái cuối sau QA:** 4 container SME **đang chạy healthy** (ghi rõ để PM/Dev tiếp tục quan sát; có thể `npm run sme:down` không `-v` khi không cần). Container/DB tạm đã dọn: `openerp-s22-qa-saas` removed, DB `openerp_qa_saas` dropped, DB `openerp_restore_qa_s22` dropped, `platform_super_admins=0`, support session `REVOKED`. Volumes giữ nguyên: `openerp-pgdata` (dữ liệu QA 1.3), `openerp-pgdata-qa12-bak` (backup QA 1.2), `openerp-redisdata`, `openerp-storage`, `openerp_backend_storage`, `openerp_plugin_certs`, `openerp-onprem-*`, toàn bộ `open-erp_*`; `backups/` giữ cả dump 1.2 (819.036 B) và dump 1.3 (817.586 B) + `.sha256`; `.env`, `deployments/docker/secrets/jwt/*.pem`, `backups/`, `.tmp/` đều gitignored.

### 13.3 Phase A — `npm run sme:up` thật trên volume Postgres sạch: 4/4 healthy, first-run, smoke

**Bước 1 — backup volume cũ rồi xoá để fresh init:** `docker run --rm -v openerp-pgdata:/from:ro -v openerp-pgdata-qa12-bak:/to postgres:16-alpine sh -c 'cp -a /from/. /to/; diff -r /from /to'` → `FROM_FILES=3140`, `TO_FILES=3140`, `DIFF_OK`; `docker volume rm openerp-pgdata` → volume list còn `openerp-pgdata-qa12-bak` + toàn bộ `open-erp_*`/`openerp-onprem-*`; ports 8080/8088/5432/6379 `ports_free`. Bằng chứng: [qa-r3-volume-backup-remove.log](evidence/s22-qa-2026-12-18-r3/qa-r3-volume-backup-remove.log).

**Bước 2 — `npm run sme:up` (không `--no-build`):** bắt đầu `2026-12-17T20:40:07Z`; `docker compose up -d --build` build cả backend + web image thành công (các layer `COPY plugins/`, `COPY src/backend/`, `RUN ln -s /app/src/frontend/web/node_modules /app/node_modules`, `RUN node scripts/build-web-sme.mjs`, `COPY …/dist` đều **CACHED** từ build fix vòng 3 của developer; export image DONE), sau đó `waiting… 0s (postgres-primary: running/healthy, redis: running/healthy, backend: running/healthy, web: running/starting)` → `stack healthy in 10s`; **EXIT_CODE=0**, tổng **218s**. Image dùng thật: `openerp/openerp-backend:sme-local` (592 MB) cho `openerp-backend`, `openerp/openerp-web:sme-local` (139 MB) cho `openerp-web` (`docker compose ps`). Bằng chứng: [qa-r3-sme-up.log](evidence/s22-qa-2026-12-18-r3/qa-r3-sme-up.log).

**Bước 3 — 4 container healthy + healthcheck thật:**
- `docker compose ps`: `openerp-postgres-primary` (postgres:16-alpine), `openerp-redis` (redis:7.2-alpine), `openerp-backend` (openerp/openerp-backend:sme-local), `openerp-web` (openerp/openerp-web:sme-local) — cả 4 `Up … (healthy)`.
- `npm run sme:status`: bảng 4/4 `running healthy`; `[sme] all 4 services healthy: yes`.
- `npm run sme:doctor`: **PASS 13/13** (docker.engine 29.6.2; container 4/4; postgres.ready/query; redis.ping PONG; backend.ready `status=UP checks=2`; web.healthz `ok`; web.spa `GET / status=200 bytes=13458`; api.proxy `200 SETUP_STATUS_SUCCESS`; volumes.named đủ 3).
- `GET http://localhost:8088/q/health/ready` → **200**, `status: "UP"`, `Redis connection health check: UP (default: PONG)`, `Database connections health check: UP` (`read: "UP"`, `"<default>": "UP"`).
- `docker inspect` env backend (sanitized): `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/openerp`, `QUARKUS_DATASOURCE_USERNAME=openerp`, `QUARKUS_DATASOURCE_PASSWORD=<redacted>`, `QUARKUS_REDIS_HOSTS=<redacted>`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_FRONTEND_URL=http://localhost:8080`, `DOCTPL_STORAGE_DIR=/var/lib/openerp/object-storage/doctpl`, `FORM_FILES_STORAGE_DIR=/var/lib/openerp/object-storage/form-files`; **không có** `QUARKUS_DATASOURCE_READ_*`.
- Log first boot backend: 0 dòng `localhost:5432/openerp_dev` / `DataSource 'read'` / `Reporting health down`; 10 dòng ERROR `SqlExceptionHelper ... Tenant-scoped connection requires an active JTA transaction` (JPA Startup Thread — D-S22-PM-02 đã biết, không chặn readiness); container healthy không crash-loop.
- Bằng chứng: [qa-r3-first-status-doctor.log](evidence/s22-qa-2026-12-18-r3/qa-r3-first-status-doctor.log) · [qa-r3-health-ready.json](evidence/s22-qa-2026-12-18-r3/qa-r3-health-ready.json) · [qa-r3-health-inspect.log](evidence/s22-qa-2026-12-18-r3/qa-r3-health-inspect.log) · [qa-r3-fresh-db-and-containers.log](evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-backend-first-boot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backend-first-boot.log) · [qa-r3-web-first-boot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-web-first-boot.log).

**Bước 4 — Fresh migration + role control-plane (BUG-709) & web image contents (BUG-708):**
- Flyway (log container): `Successfully validated 79 migrations` → `Successfully applied 79 migrations to schema "public", now at version v12.12.0 (execution time 01:20.915s)`; DB: `select count(*) from flyway_schema_history where success` = **79**, bản ghi mới nhất theo `installed_rank` = `12.12.0` (`tenant modules backfill`), `11.0.0` success; không có `PLUGIN_DB_CONTROL_ROLE_MISSING`.
- Roles (`pg_roles`): đủ **5 role control-plane** `openerp_control`, `openerp_meta`, `openerp_migrator`, `openerp_provisioner` (LOGIN), `openerp_verifier` (NOLOGIN trừ provisioner, tất cả NOSUPERUSER/NOBYPASSRLS); runtime roles `openerp`, `openerp_app`, `openerp_job`, `openerp_platform`, `openerp_outbox_relay` tồn tại; 4 DB `openerp`, `openerp_read`, `openerp_tenant_dedicated`, `openerp_test`.
- Web container (`docker exec openerp-web`): `index.html` 13.458 B; 10/10 `modules/<key>/main.js` (catalog 439.125 B, org-structure 349.198 B, employee 382.033 B, form 528.130 B, workflow 359.211 B, attendance 616.164 B, document-template 666.605 B, in-app-notification 279.435 B, office-webapp 2.857.441 B, inventory 431.849 B); `i18n/vi.json` 298.838 B, `i18n/en.json` 267.354 B; backend storage dirs `doctpl` + `form-files` thuộc `openerp:openerp` (uid 10001), ghi thử file OK (`doctpl_write_ok`, `formfiles_write_ok`).
- Bằng chứng: [qa-r3-fresh-db-and-containers.log](evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-backend-first-boot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backend-first-boot.log) · [qa-r3-db-readonly-snapshot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log).

**Bước 5 — First-run/onboarding thật trên DB sạch (`scripts/qa/s22-retest3-setup-onboarding.mjs` — 16 Pass / 0 Fail):**
- `.env` do `sme:up` sinh đủ 12 key: `OPENERP_DB_NAME=openerp`, `OPENERP_DB_USER=openerp`, `OPENERP_DB_PASSWORD` (48 ký tự, redacted), `OPENERP_REDIS_PASSWORD` (48, redacted), `OPENERP_SECURITY_AES_KEY` (44, redacted), `OPENERP_HTTP_PORT=8080`, `OPENERP_BACKEND_PORT=8088`, `OPENERP_FRONTEND_URL=http://localhost:8080`, `OPENERP_CORS_ORIGINS=http://localhost:8080`, `OPENERP_MAIL_MOCK=true`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_BOOTSTRAP_SECRET` (48-hex, không in giá trị).
- Trước first-run `GET /api/v1/setup/status` → 200 `NOT_INSTALLED`, mode `SINGLE_COMPANY`, `first_run_completed:false`; `/setup` Desktop+Mobile render wizard đúng (`#core-setup-*`, step `NOT_INSTALLED · SINGLE_COMPANY`, không raw key; Mobile overflow=0, 0 app console.error).
- Negative: `POST /api/v1/setup/first-run` với bootstrap secret sai → **401 `SETUP_BOOTSTRAP_SECRET_INVALID`**. Positive: cùng endpoint qua web proxy với `OPENERP_BOOTSTRAP_SECRET` từ `.env` (header `X-OPENERP-BOOTSTRAP-SECRET`, không log giá trị) → **200 `SETUP_FIRST_RUN_SUCCESS`**, `state: TENANT_READY`, `tenant_slug: qa-s22-demo`, `tenant_id: 28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`.
- Sau first-run: `GET /api/v1/setup/status` → 200 **`state: READY`**, `first_run_completed:true`, `installed:true`, plugins `total 10 / active 10 / pending 0 / failed 0`; login API → 200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN` tenant `qa-s22-demo`; `/api/v1/modules` và `/api/v1/tenant/modules` đều 10 module `ACTIVE`; UI `/login` → `/dashboard` Desktop+Mobile hiển thị tenant `QA S22 Demo`, topbar, hamburger `#core-topbar-mobile-menu-btn`, 0 app console.error/pageerror, 0 plugin runtime, Mobile overflow=0.
- Ảnh: Hình 115–120 dưới đây. Log: [qa-s22-retest3-setup-onboarding.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-setup-onboarding.log).

![Hình 115 — F-02/BUG-707 first-run /setup Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-first-run-setup-desktop.png)

*Hình 115 — F-02/BUG-707: màn hình `/setup` trước first-run (Desktop `1440×1000`), wizard 3 bước, step `NOT_INSTALLED · SINGLE_COMPANY`, stable ID `#core-setup-*`.*

![Hình 116 — F-02/BUG-707 first-run /setup Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-first-run-setup-mobile.png)

*Hình 116 — F-02/BUG-707: màn hình `/setup` trước first-run (Mobile `390×844`), overflow ngang = 0, 0 app console.error.*

![Hình 117 — F-02/BUG-707 đăng nhập sau first-run Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-onboarding-login-desktop.png)

*Hình 117 — F-02/BUG-707: trang `/login` sau first-run (Desktop `1440×1000`), form stable ID `#auth-login-*`, không lộ secret.*

![Hình 118 — F-02/BUG-707 đăng nhập sau first-run Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-onboarding-login-mobile.png)

*Hình 118 — F-02/BUG-707: trang `/login` sau first-run (Mobile `390×844`), overflow = 0, 0 app console.error.*

![Hình 119 — F-02/BUG-707 dashboard sau first-run Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-onboarding-dashboard-desktop.png)

*Hình 119 — F-02/BUG-707: dashboard sau đăng nhập lần đầu (Desktop `1440×1000`), tenant `QA S22 Demo` (`qa-s22-demo`), topbar `TENANT_ADMIN`.*

![Hình 120 — F-02/BUG-707 dashboard sau first-run Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-onboarding-dashboard-mobile.png)

*Hình 120 — F-02/BUG-707: dashboard sau đăng nhập lần đầu (Mobile `390×844`), overflow = 0, hamburger `#core-topbar-mobile-menu-btn` hiển thị.*

**Bước 6 — Smoke web/API same-origin trên cụm compose thật (`scripts/qa/s22-retest3-smoke.mjs` — 7 Pass / 0 Fail / 1 Info):**
- SM-1 `GET http://localhost:8080/` → 200 HTML app shell 13.458 B; SM-2 `/healthz` → 200 `ok`; SM-3 10 bundle `/modules/<key>/main.js` 200 static không token query (catalog 438.713 B, org-structure 348.837 B, employee 381.659 B, form 527.107 B, workflow 358.771 B, attendance 615.550 B, document-template 666.186 B, in-app-notification 279.107 B, office-webapp 2.855.455 B, inventory 429.712 B); SM-4 `/modules/form/i18n/{vi,en}.json` 200, **5006 key** mỗi file, `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND`/`SKIPPED` = “Bỏ qua”/“Skipped”; SM-5 `/api/v1/setup/status` qua web proxy 200 READY; SM-6 backend `:8088/q/health/ready` 200 UP (DB `read` + `<default>` + Redis UP); SM-7 4 legacy endpoint `/api/v1/plugins/runtime/...`, `/ui-manifest`, `/session-token`, `/public-session` đều **404 `NOT_FOUND`**; SM-8 Info topology: web `openerp-web` từ compose + backend `openerp-backend` từ compose, không override read.
- Log: [qa-s22-retest3-web-api-smoke.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-web-api-smoke.log).


### 13.4 NFR thực đo, cold/warm boot, backup→restore drill, DB read-only snapshot

**NFR — kết quả đo vòng 3 (trên đúng cụm compose 4 container):**

| NFR | Mục tiêu đề xuất | Đo thực tế 1.3 | Kết luận |
| :--- | :--- | :--- | :--- |
| NFR-S22-01 Số container mặc định | 4 service `web`, `backend`, `postgres`, `redis` | `docker compose config --services` → đúng 4 (`postgres-primary`, `redis`, `backend`, `web`); thực thi `npm run sme:up` → 4/4 container `running healthy` (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), không plugin container | **Pass** |
| NFR-S22-02 Dịch vụ nặng | 0 bắt buộc (không Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container/Vault) | Compose default chỉ 4 service; runtime chỉ PostgreSQL 16 + Redis; không gọi dịch vụ ngoài; `OPENERP_MAIL_MOCK=true` | **Pass** |
| NFR-S22-03 Cài/chạy 1 lệnh | 1 lệnh sạch exit 0, 4/4 healthy, web mở được, first-run OK | `npm run sme:up` (không `--no-build`) trên volume Postgres sạch → **exit 0** (218s); 4/4 healthy; `sme:status` yes; `sme:doctor` 13/13; first-run 200 → READY 10/10; web `/` 200, 10 bundle 200 | **Pass** |
| NFR-S22-04 RAM | Tổng limit mặc định ≤ 4 GB (PG 1 GB, Redis 256 MB, backend 2 GB, web 128 MB); đo RSS thực tế | Static limits compose: **2.048 + 1.024 + 256 + 128 = 3.456 MiB (3,375 GiB) ≤ 4 GB**. `docker stats --no-stream` 4 container compose: **cold (ngay sau up)** PG 87,2 MiB/1 GiB, Redis 7,68 MiB/256 MiB, backend 465,4 MiB/2 GiB, web 10,49 MiB/128 MiB → **tổng ~570,8 MiB**; **steady-state cuối** (sau seed/F-05/F-13/warm restart) PG 108,5 MiB, Redis 9,125 MiB, backend 446,2 MiB, web 17,59 MiB → **tổng ~581,4 MiB** | **Pass** (thấp hơn mục tiêu 4 GB) |
| NFR-S22-05 Thời gian khởi động | Backend ready ≤ 60s; 4 container healthy ≤ 120s sau khi có image local (host tham chiếu 4vCPU/8GB) | **Cold boot (lần đầu, đúng `npm run sme:up`):** PG/Redis StartedAt 20:40:55; backend StartedAt `20:41:08.34`; Flyway `Successfully validated 79` 20:41:47; `Successfully applied 79 migrations … execution time 01:20.915s` 20:43:17.55; Quarkus `started in 134.280s` 20:43:28.155 → **container StartedAt → app started 139,81s**; web container StartedAt 20:43:33.62 (depends_on backend healthy) → **backend healthy ≤ 145,3s**; web healthy ~20:43:40; `sme:up` `stack healthy in 10s`, 4/4 healthy ~20:43:43 (**~216s** từ đầu lệnh; tổng lệnh 218s). **Warm restart** (`docker compose restart backend`): command trả về 3,36s; container StartedAt 21:05:13.75; app `started in 9.874s`; `GET /q/health/ready` 200 lúc 21:05:24.81 (**11,06s** sau StartedAt); container healthy 21:05:25.54 (**11,78s**); tổng từ lệnh restart đến healthy 14,18s. Tham chiếu: container SAAS tạm cùng image trên DB mới tinh boot `started in 66.747s` (Flyway 49,77s) khi không có bước build/export ảnh chạy song song. | **Cold boot vượt mục tiêu 60s (advisory, +74–80s; đo thật, ghi rõ số)**; 4/4 healthy ~216s > mục tiêu 120s (advisory); warm restart 9,874s/11,8s; healthcheck compose `start_period 120s`/`retries 18` không đánh unhealthy sớm |
| NFR-S22-06 Healthcheck | Backend `/q/health/ready`; web `/healthz`; phản ánh DB/Redis | Trên compose default: `/q/health/ready` **200 UP** (`read` UP, `<default>` UP, Redis PONG), `/healthz` 200 `ok`; container backend/web healthy; chỉ còn log nhiễu D-S22-PM-02 (10 ERROR JPA startup metadata) không chặn readiness | **Pass** (caveat D-S22-PM-02) |
| NFR-S22-07 Backup/restore | 1 lệnh backup + 1 lệnh restore vào môi trường sạch; restore drill Pass; không mất dữ liệu; không lộ secret | **Backup:** `npm run sme:backup` → exit 0; file `backups/openerp-2026-12-17T20-55-06-143Z.dump` **817.586 byte**, sha256 `f2cedde6ab39f199bb79f014ecaa47d2aed83265e8555eeeb7bd144a6166efe9`, `.sha256`; `pg_restore --list` 1.682 dòng (backup script) và 1.681 dòng wc thô. **Restore:** `node scripts/sme/restore.mjs <dump> --database openerp_restore_qa_s22 --yes --skip-doctor` → checksum OK, tạo DB sạch, restore exit 0, **tables=155, rows=818**. **Đối chiếu read-only 2 DB:** base_tables 155=155; tenants 2=2; tenant_modules 10 (10 ACTIVE)=10; form_defs 4=4; form_responses 3=3; wf_defs 2=2; wf_instances 3=3; outbox 6=6; flyway 79 latest 12.12.0 = 79 latest 12.12.0. **Negative:** restore vào DB đích không rỗng `openerp` không `--force` → **exit 1 `TARGET_NOT_EMPTY`** (“already has 155 table(s) in schema public”). Đã `DROP DATABASE openerp_restore_qa_s22` (`restore_db_exists=0`); backend ready vẫn 200. | **Pass** |
| NFR-S22-08 Không phụ thuộc dịch vụ ngoài | Chạy mặc định không cần cloud/SMTP/Mongo/Kafka | Backend chạy chỉ với PostgreSQL 16 + Redis local; mail mock; public form/notification in-app/workflow/outbox hoạt động; không Kafka/Mongo/MinIO/read-replica | **Pass** |
| NFR-S22-09 Cô lập tenant | 0 rò rỉ chéo tenant; thiếu context fail-closed | DB snapshot: 155 bảng public; **121 RLS enabled / 121 forced** trên 154 bảng `relkind='r'`; `openerp_app` NOSUPERUSER + NOBYPASSRLS; 5 role control-plane NOSUPERUSER/NOBYPASSRLS; không chạy lại full bộ test xuyên tenant vòng 3, giữ đối chứng W10/1.0/1.1/1.2 | **Pass (đối chứng snapshot; không rerun full suite)** |
| NFR-S22-10 Chất lượng kiểm thử | Backend test PostgreSQL/Redis thật; không `.spec.ts`; E2E Desktop/Mobile 0 console.error; ảnh trong 1 TR canonical | Không `.spec.ts` mới; setup 16/16, smoke 7/7, seed 42/42, API 61/61, browser 12/13 (1 Fail = residual BUG-712), bug712 audit 2/4, F-05 25/25, F-13 17/17; 32 ảnh mới + 24 log nhúng trong cùng TR canonical 1.3; 0 secret/token trong evidence/docs; **0 Critical/High mở**, 1 Low Reopened | **Pass** |
| NFR-S22-11 Scale-out/HA | Ngoài phạm vi Sprint 22 | Không tuyên bố đạt; không chạy read-replica tests vòng 3 | Không đánh giá |

**Cold/warm boot chi tiết:**

| Kịch bản | Kết quả đo thật | Ghi chú |
| :--- | :--- | :--- |
| Cold boot — `npm run sme:up` trên volume Postgres sạch | `npm` bắt đầu 20:40:07Z; PG/Redis StartedAt 20:40:55; backend StartedAt 20:41:08.34; Flyway 79 migration **80,915s** (20:41:47→20:43:17.55); Quarkus `started in 134.280s` (20:43:28.155); **container StartedAt → app started 139,81s**; web StartedAt 20:43:33.62 → **backend healthy ≤145,3s**; web healthy ~20:43:40; all healthy ~20:43:43 (~216s từ đầu lệnh; `up.mjs` in `stack healthy in 10s`; tổng lệnh 218s) | Đúng stack compose 4 container thật, không workaround; layer image dùng cache từ build fix vòng 3; so sánh: container SAAS tạm cùng image/DB mới boot 66,747s khi không chạy build/export song song |
| Warm restart — `docker compose restart backend` (DB đã migrate) | Lệnh bắt đầu 21:05:11.354Z; container StartedAt 21:05:13.752; Quarkus `started in 9.874s`; ready 200 lúc 21:05:24.810 (**11,06s** sau StartedAt); healthy lúc 21:05:25.536 (**11,78s**); tổng từ lệnh đến healthy **14,18s**; `/q/health/ready` vẫn 200 UP (read/default/Redis) | Warm rất nhanh; cold >60s là advisory cần owner cân nhắc tối ưu (Flyway/JPA startup) |
| Mục tiêu | Backend ready ≤ 60s; stack healthy ≤ 120s | Cold **vượt 60s ~74–80s** (134,280s app start / ≤145,3s healthy); 4/4 healthy ~216s > 120s; warm đạt mục tiêu |

**Backup → restore drill (thật, PostgreSQL 16 container `openerp-postgres-primary`, DB `openerp`):**

| Bước | Lệnh / kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Backup | `npm run sme:backup` → exit 0; `backup: OK file=backups/openerp-2026-12-17T20-55-06-143Z.dump sha256=f2cedde6ab39f199bb79f014ecaa47d2aed83265e8555eeeb7bd144a6166efe9 bytes=817586`; `pg_restore --list` 1.682 dòng; `.sha256` ghi kèm | [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) |
| Restore vào DB sạch | `node scripts/sme/restore.mjs <dump> --database openerp_restore_qa_s22 --yes --skip-doctor` → checksum OK, `restore: OK database=openerp_restore_qa_s22 tables=155 rows=818`, exit 0 | [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) |
| Đối chiếu dữ liệu | Đọc read-only cả 2 DB: `base_tables 155/155, tenants 2/2, tenant_modules 10(10 active)/10, form_defs 4/4, form_responses 3/3, wf_defs 2/2, wf_instances 3/3, outbox 6/6, flyway 79 latest 12.12.0/79 latest 12.12.0` — khớp 100% | [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) |
| Negative target không rỗng | Restore vào `openerp` không `--force` → **exit 1 `TARGET_NOT_EMPTY`** (“already has 155 table(s) in schema public”); không ghi đè dữ liệu | [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) |
| Dọn DB drill | `DROP DATABASE openerp_restore_qa_s22`; `restore_db_exists=0`; backend ready 200 | [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) |
| Dump cuối | Giữ cả dump 1.2 (`819.036 B`) và dump 1.3 (`817.586 B`) + `.sha256` trong `backups/` gitignored | [qa-r3-topology-nfr.log](evidence/s22-qa-2026-12-18-r3/qa-r3-topology-nfr.log) |

**DB read-only snapshot cuối (sau seed/browser/F-05/warm restart, trước khi chốt TR):** 155 bảng public (`relkind='r'` 154, RLS enabled 121 / forced 121); `openerp` superuser (owner kết nối compose), `openerp_app` NOSUPERUSER/NOBYPASSRLS; 5 role control-plane NOSUPERUSER/NOBYPASSRLS; Flyway 79, latest `12.12.0` (`tenant modules backfill`); tenants 2 (`system`, `qa-s22-demo`); `tenant_modules` 10/10 ACTIVE (attendance `ACTIVE:PLATFORM:v4`, inventory `ACTIVE:TENANT_ADMIN:v2`); form_defs 4; form_responses 3; wf_defs 2; wf_instances 3 `COMPLETED`; outbox 6 `DELIVERED` (form.response.submitted + workflow.instance.completed); `plg_doctpl_output_snapshots=1`; attendance employee_refs 0 (baseline BUG-186); audit `MODULE_DISABLE=1`, `MODULE_ENABLE=1`, `PLATFORM_MODULE_DISABLE=2`, `PLATFORM_MODULE_ENABLE=2`; `platform_super_admins=0`; support_sessions total 1, active_not_revoked 0, API state `REVOKED`; DB `openerp`, `openerp_read`, `openerp_tenant_dedicated`, `openerp_test` (không còn DB tạm `openerp_qa_saas`/`openerp_restore_qa_s22`). Bằng chứng: [qa-r3-db-readonly-snapshot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log) · [qa-r3-final-status-doctor.log](evidence/s22-qa-2026-12-18-r3/qa-r3-final-status-doctor.log) · [qa-r3-warm-restart.log](evidence/s22-qa-2026-12-18-r3/qa-r3-warm-restart.log) · [qa-r3-topology-nfr.log](evidence/s22-qa-2026-12-18-r3/qa-r3-topology-nfr.log).

**Warm restart — kết quả trạng thái sau restart (`docker compose restart backend`, web không restart):** `sme:status` → 4/4 running healthy, `all 4 services healthy: yes`; `sme:doctor` → PASS 13/13 (backend.ready UP checks=2, web.healthz ok, api.proxy 200); `GET /q/health/ready` 200 UP (`read`: UP, `<default>`: UP, Redis PONG). Bằng chứng: [qa-r3-final-status-doctor.log](evidence/s22-qa-2026-12-18-r3/qa-r3-final-status-doctor.log) · [qa-r3-warm-restart.log](evidence/s22-qa-2026-12-18-r3/qa-r3-warm-restart.log).

### 13.5 Phase B — seed, API và Dual-Mode browser trên cụm compose thật; xác nhận fix BUG-704…713

**Dữ liệu seed (chỉ qua API chính thức — `scripts/qa/s22-retest3-seed.mjs`, 42 Pass / 0 Fail / 2 Info):** org branch `QA-S22-BR` + department `QA-S22-DEPT`; employee `S22EMP001` + primary assignment; kiosk device `KIOSK-S22-01` + `POST /api/v1/public/session/kiosk` (scope device, 900s) + kiosk employees 200 (items 0) + scope mismatch 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` + device token sai 401 `KIOSK_DEVICE_TOKEN_INVALID` + admin attendance endpoints 200; inventory warehouse `QA-S22-WH` + SKU `QA-S22-SKU`; catalog type `QA_S22_TYPE` + item `QA-S22-ITEM-01`; notification; office document metadata; form `qa-s22-form` **PUBLISHED** + form nháp `qa-s22-draft-mxs1ani6` (DRAFT) + public form HTML/SPA + public session scope `form`/slug + view 200 + scope mismatch 403; workflow definition `qa-s22-form-flow` PUBLISHED + trigger `form.response.submitted`; document template `QA_S22_TEMPLATE` + version PUBLISHED (SoD relax → approve → restore `ENFORCED`). **G-03 render 201** (`snapshotId=1217f67b-0c08-4ac7-8243-34ef9981da10`, HTML, sha256 prefix `09ea8eb60f1c`) + **G-04 signed download 200/2.495 B** (`Cache-Control: private, no-store`, `nosniff`) — **BUG-711 fix hoạt động**; G-05 invalid verify token 404 `DOCTPL_QR_TOKEN_INVALID`; G-06 Info: valid `dtv1` token vẫn không được API/HTML phơi ra. B-09-note: `attendance employee_refs=0` (baseline BUG-186). Log: [qa-s22-retest3-seed.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-seed.log).

**API retest (`scripts/qa/s22-retest3-api.mjs` — 61 Pass / 0 Fail / 3 Info):** S-01 `/q/health/ready` 200 UP; S-02 no-auth `/api/v1/modules` 401; S-03 10 module ACTIVE; S-04 ui-manifest contract 1.0, route canonical `org-structure`/`office-webapp`; S-05 4 legacy endpoint 404; S-06 tenant token `/platform/modules` 403 `PLATFORM_ACCESS_DENIED`; BUG-705 dictionary `/modules/form/i18n/{vi,en}.json` + `/i18n/{vi,en}.json` đủ 13 key khớp source (5006 key); BUG-690 form publish lifecycle DRAFT→PUBLISHED→CLOSED→409; BUG-691 workflow publish + 409 republish; **BUG-704** `B704-1` `GET /api/v1/workflow/triggers` JSON hợp lệ không leak Hibernate, `E2E-5` `GET /api/v1/workflow/instances/{id}` 200 `WORKFLOW_INSTANCE_PROGRESS` instance/tasks/events không leak; BUG-692 employee update persisted; BUG-693 catalog versioned update; BUG-694…697 employee endpoints 200; BUG-698 dependency 409 `params.module`/`errors[0].params.module`, toggle inventory INACTIVE + API 403 `MODULE_DISABLED_FOR_TENANT` + audit + bật lại ACTIVE, kiosk scope mismatch params.module; E2E public form submit Bearer → idempotent → outbox `form.response.submitted` **DELIVERED** → workflow instance tạo mới (API + DB). Log: [qa-s22-retest3-api.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-api.log).

**Dual-Mode browser retest (`scripts/qa/s22-retest3-browser.mjs` + `s22-retest3-bug712-audit.mjs`) — Desktop `1440×1000` + Mobile `390×844`:**

| Bước kiểm | Kết quả | Chi tiết thật |
| :--- | :--- | :--- |
| Public form submit Desktop (`B705-public-submit-desktop` + E2E) | **Pass** | `/public/forms/qa-s22-demo/qa-s22-form` render `op-form-fill`, submit 200 `FORM_PUBLIC_SUBMIT_SUCCESS`, success view “Cảm ơn”, outbox DELIVERED + workflow instance; 0 app console.error/pageerror, 0 plugin runtime, không token trên URL |
| Public draft + notfound Desktop (`B705-public-draft-desktop` / `notfound`) | **Pass** | Form nháp hiển thị tiếng Việt “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”; slug lạ “Không tìm thấy biểu mẫu.”; không raw key |
| **BUG-712 + BUG-704 Desktop** (`B704-workflow-run-detail-desktop`) | **Pass** | `/settings/apps/workflow`: 5 tab `workflow-screen-tab-{inbox,flows,builder,runs,reports}`; tab Lượt chạy 2 dòng (tại thời điểm browser): `oldStaticIdsPresent` `btn-23=0, badge-10=0, badge-11=0`; nút mở/badge trạng thái/badge kết quả keyed UUID unique; **mở chi tiết dòng thứ 2** `#workflow-screen-btn-open-a5b96389-5be5-4f06-9932-079488e9f7fa` → API 200/1.690 B, panel “Tiến trình”, `workflowDuplicates=[]`, 0 app console.error/pageerror. Ảnh Hình 121–122 |
| Form screen IDs + responses i18n (`B706-form-screen-ids-desktop` / `B705-form-responses-i18n-desktop`) | **Pass** | 4 tab form, 7 dòng form đủ 35 id hành động keyed, 0 id trùng; badge câu trả lời “Bỏ qua” cho SKIPPED (không raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_*`), 0 trùng. Ảnh Hình 123–124 |
| Mobile nav drawer (`B706-mobile-nav-drawer`) | **Pass** | Hamburger `#core-topbar-mobile-menu-btn` 40×40; drawer 14 id `#core-mobile-nav-*`, 0 thiếu/0 trùng, min height 40px, overflow=0, 0 app console.error; bấm `#core-mobile-nav-dashboard` điều hướng. Ảnh Hình 128 |
| **BUG-712 + BUG-704 Mobile** (`B704-workflow-run-detail-mobile`) | **Pass** | 5 tab; tab Lượt chạy 2 dòng keyed UUID unique, 0 old static ids; mở chi tiết `#workflow-screen-btn-open-c543fa90-0eea-4b62-870d-0172babcb0c2` → API 200; overflow=0, 0 app console.error/pageerror, 0 id trùng. Ảnh Hình 129–130 |
| Public draft + submit Mobile (`B705-public-draft-mobile` / `submit-mobile` + E2E) | **Pass** | Draft thông báo tiếng Việt; submit 200 `FORM_PUBLIC_SUBMIT_SUCCESS`; overflow trước/sau = 0; outbox DELIVERED + instance; 0 app console.error. Ảnh Hình 131–132 |
| Flows + inbox ID audit (`B712-workflow-flows-tasks-ids-desktop`) | **Fail (residual BUG-712)** | Tab Luồng: 2 định nghĩa → `editButtons` 2 keyed UUID unique, `statusBadges` 2 keyed, nhưng **duplicate ids = `workflow-screen-icon-13` ×2**; tab Việc của tôi: 0 dòng, 0 trùng. Ảnh Hình 133 (Desktop) + Hình 134 (Mobile, cũng `icon13Occurrences=2`, overflow=0, 0 console.error) |
| **BUG-712 audit chi tiết** (`s22-retest3-bug712-audit.mjs`) | **2 Pass / 2 Fail** | Desktop runs: 3 dòng (sau API+browser), `openButtons` 3 unique, `statusBadges` 3 unique, `resultBadges` 3 unique, oldStatic 0, duplicates `[]` → **B712-A1 Pass**; Desktop flows: editButtons 2, statusBadges 2, `icon13Occurrences=2`, duplicates `[{id:"workflow-screen-icon-13",count:2}]` → **B712-A2 Fail**; Desktop inbox: taskRows 0, duplicates `[]` → **B712-A3 Pass**; Mobile flows: definitionRows 2, icon13Occurrences 2, duplicates 2 → **B712-A4 Fail**. Kết luận: 3 id được nêu đã sửa; residual icon trong nút Sửa của bảng Luồng → Reopen BUG-712 (Low) |

**Tổng hợp xác nhận fix vòng 3 (BUG-704…713):**

| Bug | Kết quả retest 1.3 | Bằng chứng / kết luận |
| :--- | :--- | :--- |
| **BUG-704** (Medium, đã Verified 1.2) | **Pass — giữ Verified/Done** | `B704-1` triggers JSON hợp lệ không leak; `E2E-5` instance progress 200/1.690 B `WORKFLOW_INSTANCE_PROGRESS`; UI mở chi tiết dòng 2 Desktop+Mobile bằng selector mới, panel “Tiến trình”; 0 console.error. Log `qa-s22-retest3-api.log`, `qa-s22-retest3-browser.log`; Hình 122, 130 |
| **BUG-705** (Medium, đã Verified 1.2) | **Pass — giữ Verified/Done** | Dictionary form vi/en 5006 key đủ 13 key khớp source; public draft/notfound tiếng Việt không raw key; badge câu trả lời “Bỏ qua”; public submit Desktop+Mobile → outbox DELIVERED → workflow instance; overflow=0; Hình 124–127, 131–132 |
| **BUG-706** (Low, đã Verified 1.2) | **Pass — giữ Verified/Done** | Form screen 4 tab + 35 row-action id keyed 0 trùng; mobile hamburger 40×40 + drawer 14 id 0 thiếu/0 trùng/overflow 0; tab workflow đủ 5 id. Lưu ý: flows tab icon residual thuộc BUG-712 (đã Reopen), không phải hồi quy phần BUG-706 đã xác nhận; Hình 123, 128 |
| **BUG-707** (High, đã Verified 1.2 có caveat) | **Pass — giữ Verified/Done** | `.env` 12 key + 48-hex secret; first-run sai secret 401/đúng 200 → READY 10/10 thật trên cụm `sme:up`; login UI Desktop+Mobile; `OPENERP_FRONTEND_URL` hiệu lực (`B707-1` link onboarding `http://localhost:8080/...`); cold boot 4/4 healthy (dù >60s advisory) không unhealthy sớm; Hình 115–120 |
| **BUG-708** (High, Resolved → **Verified/Done**) | **Pass** | `npm run sme:up` exit 0, build web image exit 0 (layer CACHED từ build clean dev), image `openerp/openerp-web:sme-local` được `openerp-web` dùng thật, 10 bundle + i18n 5006 key + `/` + `/healthz` 200; limitation: không rebuild from-scratch cache |
| **BUG-709** (High, Resolved → **Verified/Done**) | **Pass** | Volume sạch init 01–04 → 5 role control-plane; Flyway log 79 migration → `v12.12.0`; DB 79 success/latest 12.12.0; backend healthy không crash-loop |
| **BUG-710** (High, Resolved → **Verified/Done**) | **Pass** | Compose backend không override env `/q/health/ready` 200 UP (`read` UP, `<default>` UP, Redis UP); log 0 lỗi read/localhost:5432/openerp_dev; healthy cold+warm |
| **BUG-711** (High, Resolved → **Verified/Done**) | **Pass** | Container thật: render 201 `DOCTPL_OUTPUT_RENDERED`, download-url 200 `DOCTPL_SIGNED_URL_ISSUED`, signed download 200/2.495 B (`private, no-store`/`nosniff`), blob trên volume; `doctpl` + `form-files` thuộc uid 10001 ghi được |
| **BUG-712** (Low, Resolved → **Reopened**) | **Partial / Reopened** | 3 id nêu trong bug đã hết; runs/inbox/flows nút+badge keyed UUID unique; **còn duplicate `workflow-screen-icon-13` ×2 trên tab Luồng (Desktop+Mobile)** → DOM audit chưa 0 duplicate id; Low, chờ dev sửa nốt; chi tiết file bug + Hình 121–122, 129–130, 133–134 |
| **BUG-713** (High, Resolved → **Verified/Done**) | **Pass** | F-05 25/25: GET tenant modules 200 đủ 10; PUT attendance INACTIVE→ACTIVE 200 + audit + DB `source=PLATFORM`; validation 404/409/400/409; UI drawer Desktop+Mobile 10 dòng không lỗi + toggle UI hoạt động; cleanup sạch; tenant token 403; Hình 135–142 |

**Ảnh retest Phase B (Hình 121–134, chụp mới trên cụm `sme:up` thật):**

![Hình 121 — BUG-712 bảng Lượt chạy workflow id theo UUID dòng Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-desktop.png)

*Hình 121 — BUG-712: tab `Lượt chạy` Desktop `1440×1000` với 3 dòng, nút mở và badge keyed theo UUID lượt chạy (`#workflow-screen-btn-open-<runId>`, `#workflow-screen-badge-status-<runId>`, `#workflow-screen-badge-result-<runId>`), 0 id tĩnh cũ.*

![Hình 122 — BUG-704 mở chi tiết lượt chạy dòng thứ 2 Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-bug704-workflow-run-detail-desktop.png)

*Hình 122 — BUG-704: mở chi tiết lượt chạy dòng thứ 2 bằng `#workflow-screen-btn-open-<runId>`, panel “Tiến trình” hiển thị, API detail 200/1.690 B không leak Hibernate.*

![Hình 123 — BUG-706 form screen stable ID Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-bug706-form-screen-desktop.png)

*Hình 123 — BUG-706: màn hình form Desktop với 4 tab + 35 row-action id keyed, 0 id trùng.*

![Hình 124 — BUG-705 bảng Câu trả lời form badge i18n Bỏ qua Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-bug705-form-responses-desktop.png)

*Hình 124 — BUG-705: bảng Câu trả lời form hiển thị badge “BỎ QUA” (i18n “Bỏ qua”) cho `SKIPPED`, không raw key, 0 id trùng.*

![Hình 125 — BUG-705 public form Desktop submit thành công](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-submit-desktop.png)

*Hình 125 — BUG-705: public form Desktop `1440×1000` submit thành công (response thật, không raw key).*

![Hình 126 — BUG-705 public form nháp Desktop tiếng Việt](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-draft-desktop.png)

*Hình 126 — BUG-705: form nháp Desktop hiển thị “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”*

![Hình 127 — BUG-705 public form không tồn tại Desktop](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-notfound-desktop.png)

*Hình 127 — BUG-705: slug không tồn tại Desktop hiển thị “Không tìm thấy biểu mẫu.”.*

![Hình 128 — BUG-706 mobile nav drawer + hamburger Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-bug706-mobile-nav-drawer-mobile.png)

*Hình 128 — BUG-706: Mobile `390×844` drawer điều hướng có 14 id `#core-mobile-nav-*`, 0 thiếu/0 trùng, hamburger `#core-topbar-mobile-menu-btn` 40×40, overflow=0.*

![Hình 129 — BUG-712 bảng Lượt chạy workflow Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-mobile.png)

*Hình 129 — BUG-712: tab `Lượt chạy` Mobile `390×844` với id keyed theo UUID dòng, 0 id tĩnh cũ, overflow=0.*

![Hình 130 — BUG-704 chi tiết lượt chạy Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-bug704-workflow-run-detail-mobile.png)

*Hình 130 — BUG-704: mở chi tiết lượt chạy trên Mobile `390×844` bằng `#workflow-screen-btn-open-<runId>`, overflow=0, 0 app console.error.*

![Hình 131 — BUG-705 public form nháp Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-draft-mobile.png)

*Hình 131 — BUG-705: public form nháp Mobile hiển thị thông báo tiếng Việt, overflow=0.*

![Hình 132 — BUG-705 public form Mobile submit thành công](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-submit-mobile.png)

*Hình 132 — BUG-705: public form Mobile `390×844` submit thành công, overflow=0, outbox DELIVERED + workflow instance.*

![Hình 133 — BUG-712 residual tab Luồng workflow Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-desktop.png)

*Hình 133 — BUG-712 residual: tab `Luồng` Desktop `1440×1000` với 2 định nghĩa — nút Sửa/badge keyed correctly nhưng icon `workflow-screen-icon-13` bị lặp 2 lần (DOM duplicate id) → Reopened Low.*

![Hình 134 — BUG-712 residual tab Luồng workflow Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-mobile.png)

*Hình 134 — BUG-712 residual: tab `Luồng` Mobile `390×844` cũng có `workflow-screen-icon-13` lặp 2 lần; overflow=0, 0 app console.error.*


### 13.6 Phase C — F-05 platform tenant module switch (BUG-713), F-13 permission-negative SAAS, F-09, QR `dtv1`

**F-05 / TC-S22-009 — Pass (25 Pass / 0 Fail / 1 Info, `scripts/qa/s22-retest3-f05-platform.mjs`):**
- Chuẩn bị platform admin tạm cho `SINGLE_COMPANY`: `admin-cli bootstrap` trong container `openerp-backend` thật (`OPENERP_PLATFORM_BOOTSTRAP_EMAILS=qa-admin@example.com`, `OPENERP_ADMIN_BOOTSTRAP_SECRET` từ `.env` chỉ trong shell; log `Platform bootstrap: granted SUPER_ADMIN to qa-admin@example.com`, CLI `Bootstrap skipped: ACTIVE_SUPER_ADMIN_EXISTS`); DB `platform_super_admins` = `1|SUPER_ADMIN|ACTIVE`; bật support session audited `POST /api/v1/internal/support/sessions` (`ttl_seconds=3600`, `operator=sdlc-qa`) → `SUPPORT_SESSION_ENABLED`; login platform → 200 `AUTH_LOGIN_SUCCESS` role `SUPER_ADMIN`; đổi mật khẩu bắt buộc → 200 `ACCOUNT_PASSWORD_CHANGE_SUCCESS`.
- **API (F05-3…F05-8):** `GET /api/v1/platform/modules` 200 (10 module gồm inventory); `GET /api/v1/platform/tenants` 200 includes `qa-s22-demo`; `GET /api/v1/platform/tenants/{id}` 200; **`GET /api/v1/platform/tenants/{id}/modules` 200 `PLATFORM_TENANT_MODULE_LIST_SUCCESS` đủ 10 module `ACTIVE` có `row_version`** (attendance 0); **`PUT .../modules/attendance` `{status:"INACTIVE", expected_version:0}` → 200 `PLATFORM_MODULE_UPDATED_SUCCESS`** (`previous_status ACTIVE`, `row_version 1`), DB `INACTIVE|PLATFORM|1`, audit `PLATFORM_MODULE_DISABLE` 0→1; GET lại thấy `INACTIVE, enabled=false, row_version=1`; **`PUT` ACTIVE `expected_version:1` → 200** (`row_version 2`), DB `ACTIVE|PLATFORM|2`, audit `PLATFORM_MODULE_ENABLE` 0→1. Negative: tenant lạ 404 `PLATFORM_TENANT_NOT_FOUND`; tắt catalog 409 `MODULE_DEPENDENCY_CONFLICT` (`params.module=catalog`, dependents ≥4); module lạ 404 `MODULE_NOT_FOUND`; status `BOGUS` 400 `VALIDATION_FAILED`/`VALIDATION_INVALID_ENUM`; `expected_version=99` 409 `MODULE_STATUS_CONFLICT`.
- **UI Desktop `1440×1000` (F05-9…F05-12):** `/platform/modules` 10 dòng, i18n, 0 console.error/pageerror; `/platform/tenants` danh sách tenant; mở drawer quota tenant `#platform-tenant-modules-screen` → **10 dòng**, **không có `#platform-tenant-modules-error`** (hết lỗi “Không tìm thấy dữ liệu yêu cầu.”), 0 console.error; **toggle qua drawer**: bấm `#platform-tenant-modules-toggle-attendance` → drawer xác nhận → `#platform-tenant-modules-drawer-confirm` → PUT 200, badge “TẠM DỪNG”, toast “Đã tắt phân hệ Chấm công.”, drawer đóng, API/DB `INACTIVE` (`row_version=3`); bấm lại + xác nhận → PUT 200, **10/10 module ACTIVE** persisted (`attendance row_version=4`), 0 app console.error/pageerror.
- **UI Mobile `390×844` (F05-13):** `/platform/modules` + path drawer `/platform/tenants/all/-/20/1/<tenantId>/quota` → 10 dòng, không lỗi, `overflow=0` cả 2 màn, 0 app console.error/pageerror, 0 duplicate id.
- **Cleanup + negative (F05-14…F05-18):** `DELETE /api/v1/internal/support/sessions/current` → 200 `SUPPORT_SESSION_DISABLED`; logout platform token → 200; xoá dòng fixture `platform_super_admins` tạm (DELETE 1, `count=0`); tenant admin login lại → **200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN` tenant `qa-s22-demo`**; tenant token gọi `GET/PUT /api/v1/platform/tenants/{id}/modules[...]` → **403 `PLATFORM_ACCESS_DENIED`** (no-auth → 401 `UNAUTHORIZED`); DB cuối: 10/10 module `ACTIVE`, `platform_super_admins=0`; support session state `REVOKED`. Log: [qa-s22-retest3-f05-platform.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-f05-platform.log) · [qa-r3-platform-bootstrap.log](evidence/s22-qa-2026-12-18-r3/qa-r3-platform-bootstrap.log) · [qa-r3-db-readonly-snapshot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log).

![Hình 135 — F-05 /platform/modules Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-modules-desktop.png)

*Hình 135 — F-05: `/platform/modules` Desktop `1440×1000` hiển thị 10 phân hệ, 0 app console.error, 0 plugin runtime.*

![Hình 136 — F-05 /platform/tenants Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenants-desktop.png)

*Hình 136 — F-05: `/platform/tenants` Desktop danh sách tenant `QA S22 Demo`.*

![Hình 137 — F-05 drawer Cấu hình hạn mức khách thuê đủ 10 phân hệ Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-desktop.png)

*Hình 137 — F-05/BUG-713: drawer “Cấu hình hạn mức khách thuê” Desktop hiển thị đủ 10 dòng phân hệ, không còn lỗi 404/“Không tìm thấy dữ liệu yêu cầu.”.*

![Hình 138 — F-05 drawer xác nhận tắt phân hệ attendance Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-toggle-drawer-desktop.png)

*Hình 138 — F-05/BUG-713: drawer xác nhận bật/tắt phân hệ `attendance` (Desktop `1440×1000`).*

![Hình 139 — F-05 attendance đã tắt qua drawer Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-toggled-desktop.png)

*Hình 139 — F-05/BUG-713: sau khi xác nhận, `attendance` chuyển “TẠM DỪNG”, toast thành công hiển thị, drawer đóng; API/DB `INACTIVE` (`row_version=3`).*

![Hình 140 — F-05 attendance bật lại ACTIVE qua drawer Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-restored-desktop.png)

*Hình 140 — F-05/BUG-713: bật lại `attendance` ACTIVE qua drawer, 10/10 phân hệ ACTIVE persisted (`row_version=4`).*

![Hình 141 — F-05 /platform/modules Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-modules-mobile.png)

*Hình 141 — F-05: `/platform/modules` Mobile `390×844`, overflow=0, 0 app console.error.*

![Hình 142 — F-05 drawer hạn mức tenant đủ 10 phân hệ Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-mobile.png)

*Hình 142 — F-05/BUG-713: drawer hạn mức tenant trên Mobile `390×844` hiển thị 10 dòng phân hệ, không lỗi, overflow=0, 0 duplicate id.*

**F-13 / TC-S22-017 — Pass (17 Pass / 0 Fail / 1 Info, `scripts/qa/s22-retest3-f13-permission.mjs`, SAAS tạm cô lập `openerp-s22-qa-saas` `:8089` + DB `openerp_qa_saas`):**
- `GET /q/health/ready` 200 UP (DB riêng đã 79 migration → `v12.12.0`); `GET /api/v1/setup/status` mode `SAAS`, state `NOT_INSTALLED` (đăng ký doanh nghiệp mở; tenant `qa-s22-demo` trên cụm chính không bị tác động).
- `POST /api/v1/auth/register/business` → **201 `AUTH_BUSINESS_REGISTER_SUCCESS`** (tenant `qa-s22-saas-*` + user admin `TENANT_ADMIN`); login admin 200 `AUTH_LOGIN_SUCCESS` role `TENANT_ADMIN`.
- `GET /api/v1/iam/roles` thấy system roles (TENANT_ADMIN); `POST /api/v1/iam/roles` tạo `QA_MODULE_VIEWER`; `GET /api/v1/iam/permissions` có `core:module:read` + `core:module:manage`; `PUT /roles/{viewer}/permissions` `{permission_ids:[core:module:read]}` → 200 `total_permissions_granted=1`; `POST /iam/users/{userId}/roles` gán viewer (200, assigned 1); `DELETE /iam/users/{userId}/roles/{TENANT_ADMIN}` → 200; DB `user_roles` của user: TENANT_ADMIN=0, viewer=1 (tổng 1).
- Login user giới hạn → 200; JWT `functional_permissions = ["core:module:read"]` (**không có `core:module:manage`**); `GET /api/v1/tenant/modules` → **200** (10 module — quyền đọc vẫn hoạt động); **`PUT /api/v1/tenant/modules/attendance` `{status:"INACTIVE", expected_version:0}` → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`** (message “You do not have permission for this function”); DB `tenant_modules` giữ **10/10 ACTIVE** (không mutation).
- UI Desktop `1440×1000` + Mobile `390×844` (web `:8080`, Playwright route forward `/api/**` → `:8089`): `/settings/modules` render **10 dòng** `#module-admin-row-*`; nút `#module-admin-toggle-attendance` **disabled=true** + tooltip title i18n **“Bạn không có quyền thay đổi trạng thái phân hệ.”** (key `MODULE_ADMIN_NO_PERMISSION`, không raw key); mở drawer `?drawer=toggle&module=attendance` → nút `#module-admin-drawer-confirm` **disabled=true** cùng tooltip; 0 app console.error/pageerror, 0 duplicate id, Mobile `overflow=0` cả trang và drawer.
- Dọn sạch sau test: container `openerp-s22-qa-saas` đã xóa, DB `openerp_qa_saas` đã drop (`saas_db_exists=0`); không tạo/xoá gì trên DB `openerp` chính. Log: [qa-s22-retest3-f13-permission.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-f13-permission.log).

![Hình 143 — F-13 restricted user /settings/modules toggle disabled Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f13-module-admin-no-permission-desktop.png)

*Hình 143 — F-13/TC-S22-017: user thiếu `core:module:manage` mở `/settings/modules` Desktop `1440×1000` — 10 dòng, nút toggle disabled + tooltip “Bạn không có quyền thay đổi trạng thái phân hệ.”, 0 console.error.*

![Hình 144 — F-13 drawer xác nhận toggle disabled Desktop 1440×1000](evidence/s22-qa-2026-12-18-r3/r3-f13-drawer-confirm-disabled-desktop.png)

*Hình 144 — F-13: drawer xác nhận bật/tắt phân hệ `attendance` với nút xác nhận disabled + tooltip quyền, Desktop `1440×1000`.*

![Hình 145 — F-13 restricted user /settings/modules toggle disabled Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-f13-module-admin-no-permission-mobile.png)

*Hình 145 — F-13: `/settings/modules` Mobile `390×844` — 10 dòng, toggle disabled + tooltip, overflow=0, 0 console.error.*

![Hình 146 — F-13 drawer xác nhận toggle disabled Mobile 390×844](evidence/s22-qa-2026-12-18-r3/r3-f13-drawer-confirm-disabled-mobile.png)

*Hình 146 — F-13: drawer xác nhận toggle disabled trên Mobile `390×844`, overflow=0.*

**F-09 / TC-S22-013 — vẫn Blocked do baseline BUG-186:** seed lại xác nhận `plg_attendance_employee_refs` = **0** (`B-09-note`), không có dữ liệu chấm công để chạy punch E2E; các phần kiosk public vẫn **Pass** trên cụm thật: tạo kiosk device `KIOSK-S22-01`, rotate token, `POST /api/v1/public/session/kiosk` 200 `PUBLIC_SESSION_ISSUED` scope device 900s, kiosk employees 200 `KIOSK_EMPLOYEES_LIST_SUCCESS` (items 0), token sai scope 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` params.module=attendance, device token sai 401 `KIOSK_DEVICE_TOKEN_INVALID`, attendance admin endpoints (employees/shifts/settings) 200. Hướng xử lý Sprint sau: xử lý BUG-186/sync job hoặc luồng seed projection chính thức được duyệt rồi QA chạy punch E2E.

**QR `dtv1` valid token — vẫn Not Run browser path:** invalid token public verify trả **404 `DOCTPL_QR_TOKEN_INVALID`** (G-05, endpoint wired); valid `dtv1` token vẫn không phơi qua API output/HTML sản phẩm (`G-06` Info); bằng chứng bổ trợ W10 `PublicSurfaceGapIntegrationTest` (seeded token). Vòng này render output trong container đã hoạt động (BUG-711 Verified) nhưng vẫn không có token `dtv1` hợp lệ nào lộ qua API/UI để trình duyệt kiểm; giữ **Not Run** cho sub-path valid-token, không fake.

### 13.7 Bug cập nhật trong vòng 3

| Bug | Trạng thái trước | Trạng thái sau QA 1.3 | Ghi chú |
| :--- | :--- | :--- | :--- |
| [BUG-708](../07_items/BUG-708_sme_web_image_build_fails_shared_angular_resolution.md) | Resolved | **Verified/Done** | `npm run sme:up` exit 0; web image build OK (layer CACHED từ build clean dev), container `openerp-web` phục vụ 10 bundle + i18n 5006 key; caveat: không rebuild from-scratch |
| [BUG-709](../07_items/BUG-709_sme_fresh_db_missing_plugin_control_roles.md) | Resolved | **Verified/Done** | Volume sạch init 01–04 đủ 5 role control-plane; Flyway 79 migration → `v12.12.0`, backend healthy |
| [BUG-710](../07_items/BUG-710_compose_backend_read_datasource_readiness_down.md) | Resolved | **Verified/Done** | Compose backend thật không override env: `/q/health/ready` 200 UP `read`+`<default>`+Redis; 0 log lỗi read |
| [BUG-711](../07_items/BUG-711_container_doctpl_form_storage_dir_unwritable.md) | Resolved | **Verified/Done** | Render 201 + download-url 200 + signed download 200/2.495 B header an toàn; blob + form-files trên volume thuộc uid 10001 |
| [BUG-712](../07_items/BUG-712_workflow_run_rows_duplicate_ids.md) | Resolved | **Reopened (Low)** | 3 id đã nêu + runs/inbox/flows nút+badge keyed UUID unique; **còn duplicate `workflow-screen-icon-13` ×2 tab Luồng (Desktop+Mobile)** → chưa đạt DOM audit 0 duplicate id; chờ dev sửa nốt |
| [BUG-713](../07_items/BUG-713_platform_tenant_modules_api_404.md) | Resolved | **Verified/Done** | F-05 25/25: GET/PUT tenant modules 200 + audit/DB/source PLATFORM, validation, UI drawer Desktop+Mobile + toggle UI, cleanup sạch, tenant token 403 |

**Bug không hồi quy:** BUG-704/705/706/707 giữ **Verified/Done** (retest lại Pass trên cụm thật); BUG-689…703 giữ Verified/Done từ 1.1. **Không tạo bug mới** trong vòng 3; BUG-712 Reopened là residual Low duy nhất còn mở.

### 13.8 AC-S22-01…10 — kết quả cập nhật 1.3

| AC | Business flow | TC | Kết quả 1.3 | Ghi chú / bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S22-01 | F-01 Một backend artifact Quarkus duy nhất + API 10 module cùng JVM + compose 4 service không plugin container | TC-001, 002, 010, 018 | **Pass** | Cụm compose thật từ `npm run sme:up`: 4/4 service `postgres-primary`, `redis`, `backend`, `web` healthy; image `openerp/openerp-backend:sme-local` 1 artifact chứa 10 module in-process; `/api/v1/modules` 10 ACTIVE; không plugin container. Caveat: cold boot >60s advisory |
| AC-S22-02 | F-01/F-15 Bỏ gRPC/Kafka/plugin runtime/lifecycle cũ | TC-002, 010, 018, 019 | **Pass** | 4 legacy endpoint `/api/v1/plugins/runtime/...`, `/ui-manifest`, `/session-token`, `/public-session` đều **404** (S-05, SM-7); 0 request plugin runtime trên mọi flow UI; compose default 4 service; static/W10 giữ nguyên |
| AC-S22-03 | F-15/F-16 Schema thống nhất `public` + `tenant_id` + RLS + migration | TC-020 | **Pass** | Volume Postgres sạch: Flyway 79 migration → `v12.12.0`; 155 bảng public, **121 RLS enabled / 121 forced** (154 bảng `relkind='r'`), `openerp_app` NOSUPERUSER/NOBYPASSRLS, 5 role control-plane NOSUPERUSER/NOBYPASSRLS; backup/restore giữ nguyên 155 bảng/818 dòng và counts khớp; W10 test logs giữ nguyên (QA không rerun full suite) |
| AC-S22-04 | F-02/F-03/F-05/F-13 ModuleRegistry, toggle theo tenant, dependency, permission, audit, UI quản trị | TC-002…009, 017 | **Pass** | Registry 10 module; tenant toggle/dependency/403/audit (B698-1…6); **platform GET/PUT tenant modules** 200 + audit `PLATFORM_MODULE_DISABLE/ENABLE` + DB `source=PLATFORM` + validation 404/409/400/409 + UI drawer Desktop+Mobile + toggle UI (F05-6…13); **permission-negative `core:module:manage`** US/RBAC 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` + UI toggle disabled + tooltip + drawer confirm disabled Desktop+Mobile (F13-1…16, SAAS tạm cô lập đã dọn) |
| AC-S22-05 | F-02…F-07/F-10/F-11/F-16 Một web app 10 module UI, bundle tĩnh same-origin, deep link, i18n, stable ID, data-view, Desktop+Mobile, overflow=0, touch≥40, 0 console.error | TC-003…011, 014, 017, 021 | **Pass (có caveat Low BUG-712 Reopened)** | 10 bundle `/modules/<key>/main.js` 200; form i18n vi/en 5006 key; public form/submit/draft/notfound; form screen 35 row action id 0 trùng; mobile drawer 14 id 0 thiếu/0 trùng/overflow=0; 0 app console.error trên mọi flow; **caveat:** tab Luồng workflow còn duplicate `workflow-screen-icon-13` ×2 (BUG-712 Reopened Low) — không chặn chức năng; các màn không chạy lại vòng 3 giữ kết quả 1.1/1.2 |
| AC-S22-06 | F-03, F-06…F-12, F-16 Giữ đủ nghiệp vụ 10 module, không hồi quy | TC-007, 010…016, 021 | **Pass (có caveat F-09 Blocked baseline)** | Seed API 42/42: org/employee/assignment, kiosk device + public session, inventory warehouse/SKU, catalog type/item, notification, office document, form publish + draft, workflow definition + trigger, doctpl template PUBLISHED; **doctpl render 201 + signed download 200/2.495 B (BUG-711 Verified)**; form public submit Desktop+Mobile → outbox DELIVERED → workflow instance; employee update/catalog update/4 employee endpoints (BUG-692…697) Pass; **F-09 punch Blocked** baseline BUG-186 (`employee_refs=0`), kiosk/scope/token/admin endpoints Pass |
| AC-S22-07 | F-14 Hạ tầng SME tối giản 1 lệnh, 4 container healthy, health, startup, backup/restore, RAM | TC-001, 018 | **Pass (caveat cold boot advisory)** | **Đã chạy thật `npm run sme:up` trên volume Postgres sạch: exit 0**; 4/4 container healthy; `sme:status` yes; `sme:doctor` **13/13 PASS**; fresh Flyway 79 + 5 role; first-run 200 → READY 10/10; backup 817.586 B + restore DB sạch 155 bảng/818 dòng + counts khớp + negative `TARGET_NOT_EMPTY`; RAM limit static 3,375 GiB ≤ 4 GB, RSS thật cold ~570,8 MiB / steady ~581,4 MiB; **cold boot app started 134.280s / backend healthy ≤145,3s / 4-4 healthy ~216s vượt mục tiêu 60s/120s (advisory, ghi số thật)**; warm restart 9.874s / ready 11,06s / healthy 11,78s; log còn D-S22-PM-02 (10 ERROR JPA metadata, không chặn readiness) |
| AC-S22-08 | F-15 Tài liệu/quy chuẩn đồng bộ, check-docs | TC-019 (và W-DOC ngoài write scope QA) | **Pass (có caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` → PASS `errors: []` sau cập nhật 1.3; lệnh gộp thêm `docs/06_user_guides` vẫn còn **3 anchor lỗi có sẵn** trong `docs/06_user_guides/sprint_13_inventory_user_guide.md` (baseline 2026-12-16, ngoài write scope QA); tài liệu/rules/guides W-DOC hiện diện; QA không review thay PM/Architect. Kiến nghị PM giao owner sửa 3 anchor |
| AC-S22-09 | F-15/F-16 An toàn & chất lượng: test PostgreSQL/Redis thật, không `.spec.ts`, E2E Desktop/Mobile, 0 `console.error`, 1 TR canonical, 0 Critical/High mở | TC-004…021 | **Pass** | 0 `.spec.ts` mới; toàn bộ kiểm chứng trên PostgreSQL 16 + Redis thật; setup 16/16, smoke 7/7, seed 42/42, API 61/61, browser 12/13 (1 Fail = residual BUG-712), bug712 audit 2/4, F-05 25/25, F-13 17/17; 1 TR canonical, 32 ảnh mới + 24 log nhúng inline; **0 Critical/High mở**, 1 Low Reopened (BUG-712); 1 TC Blocked baseline BUG-186; 0 secret/token trong docs/evidence |
| AC-S22-10 | F-15 Ràng buộc thực hiện: không revert Sprint 13, không commit/push/merge/tag/PR, check-docs Pass, đúng write scope | TC-019 | **Pass** | HEAD vẫn `453e9017`, working tree không commit/push/merge/tag/PR; QA chỉ ghi `08_testing/**`, `07_items/BUG-*.md`, `scripts/qa/s22-retest3-*.mjs`; không sửa `V12*.sql`/code/frontend/config; volume cũ `open-erp_*` không xoá; volume QA 1.2 backup an toàn (`openerp-pgdata-qa12-bak`); secret nằm ngoài docs/evidence (`.env`, `secrets/jwt/*.pem`, `backups/`, `.tmp/` đều gitignored) |

**Tổng AC 1.3:** **10 Pass / 0 Fail / 0 Blocked** (kèm caveat: AC-05 Low BUG-712; AC-06 F-09 Blocked baseline; AC-07 cold boot advisory + D-S22-PM-02; AC-08 3 anchor lỗi có sẵn user guide Sprint 13). So với 1.2 (6 Pass / 4 Fail): AC-04, AC-06, AC-07, AC-09 chuyển Fail → Pass sau khi 5 bug High được Verified và F-05/F-13 Pass.

### 13.9 Flow F-01…F-16 — kết quả cập nhật 1.3

| Flow | Kết quả 1.3 | Ghi chú ngắn / bằng chứng |
| :--- | :--- | :--- |
| F-01 Khởi động monolith, API surface mới, loại bỏ plugin runtime | **Pass (có caveat advisory)** | Cụm compose thật boot sạch volume (79 migration → v12.12.0), `/q/health/ready` 200 UP (read/default/Redis), API S-01…S-06 + smoke SM-1…SM-7 Pass, 4 legacy 404; caveat cold boot 134.280s > 60s advisory + D-S22-PM-02 log |
| F-02 First-run/đăng nhập → dashboard → menu Modules | **Pass** | Trên cụm `sme:up` thật: `.env` 48-hex secret, `/setup` Desktop+Mobile, sai secret 401, first-run 200, READY 10/10, login/dashboard Desktop+Mobile, 0 console.error, overflow=0 — Hình 115–120, setup 16/16 |
| F-03 Module admin Desktop: Data View, URL state, context menu, drawer, 409 dependency, toggle inventory | **Pass** | Giữ Pass 1.1/1.2 (không chạy lại UI module admin chi tiết vòng 3); API B698-1…B698-6 chạy lại Pass trên cụm thật (409 dependency `params.module`+errors, tắt/bật inventory, 403 disabled, audit, DB) |
| F-04 Module admin Mobile 390×844 | **Pass** | Giữ Pass 1.1/1.2; vòng 3 xác nhận mobile drawer 14 id/0 trùng/overflow 0 (Hình 128) |
| F-05 Platform module admin & tenant module switch | **Pass** | F-05 25/25: `/platform/modules` 10 dòng Desktop+Mobile, `/platform/tenants`, tenant modules GET 200 đủ 10, PUT attendance INACTIVE→ACTIVE 200 + audit/DB source PLATFORM, validation 404/409/400/409, drawer Desktop+Mobile 10 dòng không lỗi + toggle UI hoạt động, cleanup sạch, tenant token 403 — Hình 135–142, `qa-s22-retest3-f05-platform.log` |
| F-06 10 module UI entry, bundle tĩnh same-origin, deep link | **Pass (có caveat Low BUG-712)** | 10 bundle `/modules/<key>/main.js` 200 (SM-3); 10 module screen vẫn 200; i18n 5006 key; caveat duplicate `workflow-screen-icon-13` tab Luồng (BUG-712 Reopened Low) |
| F-07 Public form end-to-end Desktop + Mobile | **Pass** | Public form submit thật Desktop + Mobile (`FORM_PUBLIC_SUBMIT_SUCCESS`) → outbox DELIVERED → workflow instance; draft/notfound tiếng Việt; badge “Bỏ qua”; 0 console.error, overflow=0 — Hình 124–127, 131–132 |
| F-08 Workflow + outbox in-process | **Pass (có caveat Low BUG-712)** | API E2E-1…E2E-5 Pass (idempotent submit, outbox DELIVERED, instance); triggers/instance JSON hợp lệ không Hibernate; UI chi tiết lượt chạy Desktop+Mobile mở dòng 2 bằng selector keyed mới (BUG-704 Pass); caveat BUG-712 residual flows icon — Hình 121–122, 129–130 |
| F-09 Attendance + org directory + kiosk public | **Blocked** | Kiosk device/session/scope 403/device token 401/admin endpoints Pass; `plg_attendance_employee_refs=0` (baseline BUG-186) → punch E2E không chạy được |
| F-10 Inventory end-to-end (warehouse + SKU + UI) | **Pass** | Seed API C-01…C-03 Pass (warehouse `QA-S22-WH`, SKU `QA-S22-SKU`, stock endpoint 200); UI inventory giữ Pass 1.1; toggle inventory B698-3…5 Pass |
| F-11 Document-template + render + signed download + public verify | **Pass (caveat QR valid Not Run)** | Template `QA_S22_TEMPLATE` + version PUBLISHED; **render 201 `DOCTPL_OUTPUT_RENDERED` + download-url 200 `DOCTPL_SIGNED_URL_ISSUED` + signed download 200/2.495 B header an toàn** (BUG-711 Verified); invalid verify 404 `DOCTPL_QR_TOKEN_INVALID`; valid `dtv1` token Not Run browser (không lộ qua API/HTML; W10 bổ trợ) |
| F-12 Catalog / Organization / Employee / Notification / Office basic | **Pass** | Seed API Pass: org branch/department, employee list/assignment/update, catalog type/item/update versioned, 4 employee endpoints 200, notification create/list, office document create/list; UI/chi tiết giữ Pass 1.1/1.2 |
| F-13 Module disabled state (UI/API/permission) | **Pass** | Disabled state Pass lại (tắt inventory → DB INACTIVE + audit + API 403 → bật lại ACTIVE); **permission-negative Pass (F-13 17/17, SAAS tạm cô lập)**: user không có `core:module:manage` → API PUT 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`, UI `/settings/modules` toggle disabled + tooltip + drawer confirm disabled Desktop+Mobile — Hình 143–146 |
| F-14 Hạ tầng / NFR SME tối giản | **Pass (caveat cold boot advisory)** | `npm run sme:up` exit 0; 4/4 healthy; status yes; doctor 13/13; fresh Flyway 79 + 5 role; first-run READY 10/10; backup/restore drill Pass (155 bảng/818 dòng, counts khớp, negative `TARGET_NOT_EMPTY`); RAM limit 3,375 GiB ≤ 4 GB, RSS cold ~570,8 MiB / steady ~581,4 MiB; cold boot 134.280s app/≤145,3s healthy (vượt 60s advisory), warm 9.874s/11,78s |
| F-15 Kiểm tra tĩnh / đối chứng | **Pass (có caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` PASS `errors: []`; lệnh gộp `docs/06_user_guides` exit 1 do 3 anchor lỗi có sẵn `sprint_13_inventory_user_guide.md` (baseline 2026-12-16, ngoài write scope QA); 0 `.spec.ts` mới; 0 secret/token trong docs/evidence; HEAD `453e9017` không commit/push; write scope đúng |
| F-16 Cross-cutting i18n vi/en, theme sáng/tối, Escape, stable ID | **Pass (có caveat Low BUG-712)** | i18n vi/en dictionary form 5006 key + UI tiếng Việt không raw key; tooltip quyền hạn i18n; stable ID form/workflow runs/tabs/mobile drawer; theme/language switcher giữ Pass 1.1; Escape/drawer giữ Pass 1.1/1.2; caveat BUG-712 Reopened Low (`workflow-screen-icon-13`) |

**Tổng Flow 1.3:** **15 Pass / 0 Fail / 1 Blocked / 0 Not Run.** (1.2: 11 / 3 / 2 / 0)

### 13.10 TC-S22-001…021 — kết quả cập nhật 1.3

| TC | Flow | AC | Kết quả 1.3 | Ghi chú / bằng chứng vòng 3 |
| :--- | :--- | :--- | :--- | :--- |
| TC-S22-001 | F-01 | AC-01, 02, 07 | **Pass (caveat cold boot advisory)** | Cụm compose thật từ `npm run sme:up`: Flyway 79 → v12.12.0, `/q/health/ready` 200 UP (read/default/Redis), cold app started 134.280s / healthy ≤145,3s, warm 9.874s/11,78s; log 0 lỗi read; còn D-S22-PM-02 — `qa-r3-backend-first-boot.log`, `qa-r3-warm-restart.log`, `qa-r3-health-ready.json` |
| TC-S22-002 | F-01 | AC-01, 02, 04 | **Pass** | S-01…S-06 + SM-1…SM-7: backend ready 200 UP; no-auth `/api/v1/modules` 401; token 10 module ACTIVE; ui-manifest contract 1.0; 4 legacy endpoint 404; token tenant `/platform/modules` 403 `PLATFORM_ACCESS_DENIED` — `qa-s22-retest3-api.log`, `qa-s22-retest3-web-api-smoke.log` |
| TC-S22-003 | F-02 | AC-04, 05 | **Pass** | Trên cụm thật: `/setup` Desktop+Mobile → negative 401 → first-run 200 `SETUP_FIRST_RUN_SUCCESS` → status READY 10/10 → login UI Desktop+Mobile → dashboard, 0 app console.error, overflow=0 — Hình 115–120, `qa-s22-retest3-setup-onboarding.log` |
| TC-S22-004 | F-03 | AC-04, 05, 09 | **Pass** | Giữ Pass 1.1/1.2 (không chạy lại UI module admin chi tiết vòng 3); API toggle/dependency/403/audit B698-1…6 chạy lại Pass trên cụm thật — `qa-s22-retest3-api.log` |
| TC-S22-005 | F-03/F-04 | AC-04, 05 | **Pass** | Giữ Pass 1.1/1.2 (context menu/drawer/Escape); mobile drawer vòng 3 14 id, hamburger 40×40, overflow=0 — Hình 128 |
| TC-S22-006 | F-03 | AC-04 | **Pass** | B698-1/B698-2: tắt `org-structure` → 409 `MODULE_DEPENDENCY_CONFLICT` `params.module` + dependents + `errors[0].params.module`; DB giữ ACTIVE — `qa-s22-retest3-api.log` |
| TC-S22-007 | F-03/F-13 | AC-04, 05, 06 | **Pass** | B698-3…B698-5: tắt inventory → 200 DB INACTIVE + audit; API 403 `MODULE_DISABLED_FOR_TENANT` `params.module` + `errors`; bật lại → ACTIVE + audit tăng + API 200 — `qa-s22-retest3-api.log` |
| TC-S22-008 | F-04 | AC-04, 05 | **Pass** | Giữ Pass 1.1/1.2; vòng 3 mobile drawer (BUG-706) overflow=0, control min 40px, 0 id trùng — Hình 128 |
| TC-S22-009 | F-05 | AC-01, 04 | **Pass** | F-05 25/25 trên cụm thật: platform login/đổi mật khẩu; `/platform/modules` Desktop+Mobile 10 dòng; `/platform/tenants`; tenant detail; **GET tenant modules 200 đủ 10**; **PUT attendance INACTIVE→ACTIVE 200 + audit + DB source PLATFORM**; validation 404/409/400/409; drawer Desktop+Mobile 10 dòng không lỗi + toggle UI hoạt động; cleanup sạch; tenant token 403 — Hình 135–142, `qa-s22-retest3-f05-platform.log` |
| TC-S22-010 | F-06 | AC-01, 02, 05 | **Pass (caveat Low BUG-712)** | 10 bundle `/modules/<key>/main.js` 200 (SM-3); 10 module screen 200; BUG-705/706 Verified lại; caveat duplicate `workflow-screen-icon-13` tab Luồng (BUG-712 Reopened Low) |
| TC-S22-011 | F-07 | AC-05, 06, 09 | **Pass** | Public form Desktop+Mobile submit thật → outbox `form.response.submitted` DELIVERED → workflow instance; draft/notfound tiếng Việt không raw key; responses badge “Bỏ qua”; 0 app console.error, overflow=0 — Hình 125–127, 131–132, `qa-s22-retest3-browser.log` |
| TC-S22-012 | F-08 | AC-06, 09 | **Pass (caveat Low BUG-712)** | API E2E-1…E2E-5 Pass (idempotent submit, outbox DELIVERED, instance `COMPLETED`, triggers JSON hợp lệ, progress JSON không leak); UI chi tiết lượt chạy Desktop+Mobile mở dòng 2 bằng selector keyed mới Pass (BUG-704); caveat BUG-712 residual — Hình 121–122, 129–130 |
| TC-S22-013 | F-09 | AC-06, 09 | **Blocked** | `plg_attendance_employee_refs=0` (baseline BUG-186) → không chạy được punch E2E; kiosk device/session 200, kiosk employees 200 items 0, scope mismatch 403, wrong token 401, attendance admin endpoints 200 — `qa-s22-retest3-seed.log` |
| TC-S22-014 | F-10 | AC-05, 06 | **Pass** | Seed API C-01…C-03 Pass (warehouse/SKU/stock 200); UI inventory giữ Pass 1.1; toggle inventory B698-3…5 Pass — `qa-s22-retest3-seed.log`, `qa-s22-retest3-api.log` |
| TC-S22-015 | F-11 | AC-06 | **Pass (caveat QR valid Not Run)** | Template/version PUBLISHED; **render 201 `DOCTPL_OUTPUT_RENDERED` (`snapshotId 1217f67b…`) + download-url 200 + signed download 200/2.495 B header an toàn** (BUG-711 Verified); invalid token 404 `DOCTPL_QR_TOKEN_INVALID`; valid `dtv1` token Not Run browser (không lộ; W10 bổ trợ) — `qa-s22-retest3-seed.log`, `qa-r3-doctpl-download-url.log` |
| TC-S22-016 | F-12 | AC-06 | **Pass** | Seed API vòng 3 Pass: org/employee/assignment, kiosk, inventory, catalog, notification, office; employee update/catalog versioned update/4 employee endpoints B692…697 Pass; UI chi tiết giữ Pass 1.1/1.2 — `qa-s22-retest3-seed.log`, `qa-s22-retest3-api.log` |
| TC-S22-017 | F-13 | AC-04, 09 | **Pass** | Disabled state Pass lại (B698-3…5); **permission-negative Pass (F-13 17/17)**: SAAS tạm cô lập tạo tenant/user, role `QA_MODULE_VIEWER` chỉ `core:module:read`, gỡ `TENANT_ADMIN`, user login JWT không có `core:module:manage`, `PUT /api/v1/tenant/modules/attendance` → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (DB không đổi), UI `/settings/modules` toggle disabled + tooltip + drawer confirm disabled Desktop+Mobile, 0 console.error, overflow=0 — Hình 143–146, `qa-s22-retest3-f13-permission.log` |
| TC-S22-018 | F-14 | AC-01, 02, 07, 10 | **Pass (caveat cold boot advisory)** | `npm run sme:up` thật trên volume sạch exit 0 (218s); 4/4 healthy; `sme:status` yes; `sme:doctor` 13/13; fresh Flyway 79 + 5 role; first-run READY 10/10; backup/restore drill Pass (817.586 B, 155 bảng/818 dòng, counts khớp, negative `TARGET_NOT_EMPTY`); RAM limit 3,375 GiB ≤ 4 GB, RSS cold ~570,8 MiB/steady ~581,4 MiB; cold boot 134.280s/≤145,3s (advisory >60s), warm 9.874s/11,78s — `qa-r3-sme-up.log`, `qa-r3-first-status-doctor.log`, `qa-r3-backup-restore.log`, `qa-r3-warm-restart.log`, `qa-r3-topology-nfr.log` |
| TC-S22-019 | F-15 | AC-02, 08, 09, 10 | **Pass (caveat)** | `check-docs docs/sprints/sprint_22_modular_monolith` PASS `errors: []`; lệnh gộp `docs/06_user_guides` còn 3 anchor lỗi có sẵn `sprint_13_inventory_user_guide.md` (baseline 2026-12-16, ngoài write scope QA); 0 `.spec.ts` mới; 0 secret/token thật trong docs/evidence (scan 5 secret + 2 token = 0 hit); HEAD `453e9017`, không commit/push/merge/tag/PR, write scope đúng |
| TC-S22-020 | F-15/F-16 | AC-03, 09 | **Pass** | DB read-only snapshot vòng 3: 155 bảng public, 121 RLS enabled/121 forced, `openerp_app` NOSUPERUSER NOBYPASSRLS, 5 role control-plane, 79 migration latest 12.12.0; restore counts khớp; giữ đối chiếu W10 RLS/migrator logs — `qa-r3-db-readonly-snapshot.log`, `qa-r3-backup-restore.log` |
| TC-S22-021 | F-16 | AC-05, 09 | **Pass (caveat Low BUG-712)** | BUG-705 Verified i18n vi/en 5006 key + UI tiếng Việt không raw key; BUG-706 Verified stable ID form/workflow tabs/mobile drawer; F-13 tooltip quyền hạn i18n; 0 console.error, overflow=0, touch≥40; theme/language switcher giữ Pass 1.1; caveat BUG-712 Reopened Low — Hình 124–134, 143–146 |

**Tổng TC 1.3:** **20 Pass / 0 Fail / 1 Blocked / 0 Not Run.** (1.2: 16 / 3 / 2 / 0)


### 13.11 Evidence index vòng 3 (`08_testing/evidence/s22-qa-2026-12-18-r3/`)

Toàn bộ evidence vòng 3 nằm trong thư mục mới `08_testing/evidence/s22-qa-2026-12-18-r3/` (32 ảnh PNG + 24 log/json), **không ghi đè/xoá** evidence cũ `s22-qa-2026-12-17/` và `s22-qa-2026-12-18/`. Log đã được làm sạch (không chứa mật khẩu/token/bootstrap secret; token truyền qua file `.tmp/` gitignored). Mọi ảnh đều được **nhúng inline** trong §13.3, §13.5, §13.6.

**Log / JSON (24 file):**

| File | Nội dung |
| :--- | :--- |
| [qa-r3-volume-backup-remove.log](evidence/s22-qa-2026-12-18-r3/qa-r3-volume-backup-remove.log) | Backup volume `openerp-pgdata` → `openerp-pgdata-qa12-bak` (`diff -r` khớp 3140 file) rồi mới xoá volume cũ |
| [qa-r3-sme-up.log](evidence/s22-qa-2026-12-18-r3/qa-r3-sme-up.log) | Log `npm run sme:up` thật (exit 0, 218s) trên volume Postgres sạch, kèm mốc thời gian và `sme:up` output |
| [qa-r3-first-status-doctor.log](evidence/s22-qa-2026-12-18-r3/qa-r3-first-status-doctor.log) | `npm run sme:status` (`all 4 services healthy: yes`) và `npm run sme:doctor` (13/13 PASS) sau lần up đầu |
| [qa-r3-health-ready.json](evidence/s22-qa-2026-12-18-r3/qa-r3-health-ready.json) | `GET /q/health/ready` 200 UP: DB `read` UP, `<default>` UP, Redis UP (PONG) |
| [qa-r3-health-inspect.log](evidence/s22-qa-2026-12-18-r3/qa-r3-health-inspect.log) | `docker inspect` health 4 container + kiểm tra env backend không có `QUARKUS_DATASOURCE_READ_*` |
| [qa-r3-backend-first-boot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backend-first-boot.log) | Log backend cold boot: Flyway validate 79, apply 79 (`01:20.915s`) → `v12.12.0`, `started in 134.280s`; 0 lỗi read, 10 ERROR D-S22-PM-02 |
| [qa-r3-web-first-boot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-web-first-boot.log) | Log web first boot `openerp-web` healthy, nginx phục vụ `/healthz` 200 |
| [qa-r3-fresh-db-and-containers.log](evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) | Volume Postgres sạch: 5 role control-plane từ init SQL, 4 DB, container start time |
| [qa-r3-docker-stats-cold.log](evidence/s22-qa-2026-12-18-r3/qa-r3-docker-stats-cold.log) | `docker stats` thời điểm cold (RSS từng container) |
| [qa-r3-topology-nfr.log](evidence/s22-qa-2026-12-18-r3/qa-r3-topology-nfr.log) | `docker compose config --services`, memory limits hợp lệ |
| [qa-r3-backup-restore.log](evidence/s22-qa-2026-12-18-r3/qa-r3-backup-restore.log) | `sme:backup` (817.586 B, sha256, `pg_restore --list` 1682 dòng), restore DB sạch `openerp_restore_qa_s22` (exit 0, 155 bảng/818 dòng), đối chiếu counts, negative `TARGET_NOT_EMPTY`, drop DB |
| [qa-r3-platform-bootstrap.log](evidence/s22-qa-2026-12-18-r3/qa-r3-platform-bootstrap.log) | `admin-cli bootstrap` (SUPER_ADMIN tạm), support session audited, đổi mật khẩu platform, cleanup fixture |
| [qa-r3-warm-restart.log](evidence/s22-qa-2026-12-18-r3/qa-r3-warm-restart.log) | Warm restart backend: `started in 9.874s`, ready 11,06s, healthy 11,78s, tổng 14.182s |
| [qa-r3-final-status-doctor.log](evidence/s22-qa-2026-12-18-r3/qa-r3-final-status-doctor.log) | `sme:status` + `sme:doctor` cuối vòng 3 (4/4 healthy, 13/13 PASS) |
| [qa-r3-db-readonly-snapshot.log](evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log) | Snapshot đọc-only DB cuối vòng 3: 155 bảng/121 RLS forced, Flyway 79, tenant/module/audit/outbox/platform fixture |
| [qa-r3-doctpl-download-url.log](evidence/s22-qa-2026-12-18-r3/qa-r3-doctpl-download-url.log) | Xin `download-url` 200 `DOCTPL_SIGNED_URL_ISSUED`, tải 200/2.495 B header an toàn, kiểm tra blob trên volume đúng uid 10001 + form-files ghi được |
| [qa-s22-retest3-setup-onboarding.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-setup-onboarding.log) | First-run/onboarding 16/16: negative 401, first-run 200, READY 10/10, login/dashboard Desktop+Mobile |
| [qa-s22-retest3-web-api-smoke.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-web-api-smoke.log) | Smoke 7/7 + 1 Info: web/healthz/API same-origin, 10 bundle `/modules/<key>/main.js`, i18n 5006 key, READY, legacy 404 |
| [qa-s22-retest3-seed.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-seed.log) | Seed API 42/42 + 2 Info trên tenant mới `qa-s22-demo`: org/employee/kiosk/inventory/catalog/notification/office/form/workflow/doctpl |
| [qa-s22-retest3-api.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-api.log) | API 61/61 + 3 Info: module toggle/dependency/403/audit, legacy API, employee/catalog, workflow/outbox E2E, kiosk, doctpl |
| [qa-s22-retest3-browser.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-browser.log) | Browser Dual-Mode 12/13: BUG-705/706/704/712 runs, public form Desktop+Mobile (1 Fail = residual BUG-712 flows icon) |
| [qa-s22-retest3-bug712-audit.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-bug712-audit.log) | DOM audit keyed runs/flows/inbox Desktop+Mobile: 2 Pass / 2 Fail / 1 Info (`workflow-screen-icon-13` ×2 tab Luồng) |
| [qa-s22-retest3-f05-platform.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-f05-platform.log) | F-05/BUG-713 25/25 + 1 Info: platform login, modules/tenants/tenant modules GET+PUT, validation, drawer+toast Desktop+Mobile, cleanup, tenant 403 |
| [qa-s22-retest3-f13-permission.log](evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-f13-permission.log) | F-13/TC-S22-017 17/17 + 1 Info: SAAS tạm cô lập, role `QA_MODULE_VIEWER` chỉ `core:module:read`, PUT 403, UI disabled+tooltip Desktop+Mobile, dọn temp |

**Ảnh nghiệm thu (32 file, Hình 115–146, nhúng inline):**

| Hình | File | Mục |
| :--- | :--- | :--- |
| Hình 115 | [r3-first-run-setup-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-first-run-setup-desktop.png) | §13.3 first-run `/setup` Desktop |
| Hình 116 | [r3-first-run-setup-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-first-run-setup-mobile.png) | §13.3 first-run `/setup` Mobile |
| Hình 117 | [r3-onboarding-login-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-onboarding-login-desktop.png) | §13.3 đăng nhập sau first-run Desktop |
| Hình 118 | [r3-onboarding-login-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-onboarding-login-mobile.png) | §13.3 đăng nhập sau first-run Mobile |
| Hình 119 | [r3-onboarding-dashboard-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-onboarding-dashboard-desktop.png) | §13.3 dashboard sau first-run Desktop |
| Hình 120 | [r3-onboarding-dashboard-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-onboarding-dashboard-mobile.png) | §13.3 dashboard sau first-run Mobile |
| Hình 121 | [r3-bug712-workflow-runs-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-desktop.png) | §13.5 BUG-712 runs keyed id Desktop |
| Hình 122 | [r3-bug704-workflow-run-detail-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug704-workflow-run-detail-desktop.png) | §13.5 BUG-704 mở dòng 2 Desktop |
| Hình 123 | [r3-bug706-form-screen-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug706-form-screen-desktop.png) | §13.5 BUG-706 form screen Desktop |
| Hình 124 | [r3-bug705-form-responses-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-form-responses-desktop.png) | §13.5 BUG-705 responses badge Bỏ qua Desktop |
| Hình 125 | [r3-bug705-public-submit-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-submit-desktop.png) | §13.5 public form submit Desktop |
| Hình 126 | [r3-bug705-public-draft-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-draft-desktop.png) | §13.5 public form nháp Desktop |
| Hình 127 | [r3-bug705-public-notfound-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-notfound-desktop.png) | §13.5 public form không tồn tại Desktop |
| Hình 128 | [r3-bug706-mobile-nav-drawer-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug706-mobile-nav-drawer-mobile.png) | §13.5 BUG-706 mobile nav drawer |
| Hình 129 | [r3-bug712-workflow-runs-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-mobile.png) | §13.5 BUG-712 runs keyed id Mobile |
| Hình 130 | [r3-bug704-workflow-run-detail-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug704-workflow-run-detail-mobile.png) | §13.5 BUG-704 chi tiết lượt chạy Mobile |
| Hình 131 | [r3-bug705-public-draft-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-draft-mobile.png) | §13.5 public form nháp Mobile |
| Hình 132 | [r3-bug705-public-submit-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug705-public-submit-mobile.png) | §13.5 public form submit Mobile |
| Hình 133 | [r3-bug712-workflow-flows-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-desktop.png) | §13.5 BUG-712 residual tab Luồng Desktop |
| Hình 134 | [r3-bug712-workflow-flows-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-mobile.png) | §13.5 BUG-712 residual tab Luồng Mobile |
| Hình 135 | [r3-f05-platform-modules-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-modules-desktop.png) | §13.6 F-05 `/platform/modules` Desktop |
| Hình 136 | [r3-f05-platform-tenants-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenants-desktop.png) | §13.6 F-05 `/platform/tenants` Desktop |
| Hình 137 | [r3-f05-platform-tenant-modules-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-desktop.png) | §13.6 F-05 drawer hạn mức tenant 10 dòng Desktop |
| Hình 138 | [r3-f05-platform-tenant-toggle-drawer-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-toggle-drawer-desktop.png) | §13.6 F-05 drawer xác nhận toggle Desktop |
| Hình 139 | [r3-f05-platform-tenant-modules-toggled-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-toggled-desktop.png) | §13.6 F-05 attendance TẠM DỪNG Desktop |
| Hình 140 | [r3-f05-platform-tenant-modules-restored-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-restored-desktop.png) | §13.6 F-05 attendance bật lại ACTIVE Desktop |
| Hình 141 | [r3-f05-platform-modules-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-modules-mobile.png) | §13.6 F-05 `/platform/modules` Mobile |
| Hình 142 | [r3-f05-platform-tenant-modules-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-f05-platform-tenant-modules-mobile.png) | §13.6 F-05 drawer hạn mức tenant Mobile |
| Hình 143 | [r3-f13-module-admin-no-permission-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f13-module-admin-no-permission-desktop.png) | §13.6 F-13 toggle disabled Desktop |
| Hình 144 | [r3-f13-drawer-confirm-disabled-desktop.png](evidence/s22-qa-2026-12-18-r3/r3-f13-drawer-confirm-disabled-desktop.png) | §13.6 F-13 drawer confirm disabled Desktop |
| Hình 145 | [r3-f13-module-admin-no-permission-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-f13-module-admin-no-permission-mobile.png) | §13.6 F-13 toggle disabled Mobile |
| Hình 146 | [r3-f13-drawer-confirm-disabled-mobile.png](evidence/s22-qa-2026-12-18-r3/r3-f13-drawer-confirm-disabled-mobile.png) | §13.6 F-13 drawer confirm disabled Mobile |

### 13.12 Giới hạn, rủi ro, Blocked/Not Run còn lại và trạng thái hạ tầng cuối

**Còn mở / theo dõi (không chặn verdict QA 1.3):**

1. **BUG-712 Reopened (Low)** — residual duplicate id `workflow-screen-icon-13` (×2) trên nút sửa của tab `Luồng` workflow (Desktop + Mobile), nguồn `plugins/workflow/web/src/app/workflow-screen.component.html` ~dòng 269 `[hostId]="'workflow-screen-icon-13'"` trong `@for`. 3 id đã nêu trong bug (runs rows, tabs) + các nút/badge keyed UUID đã unique; chỉ còn id icon này. Ảnh Hình 133–134. Đề nghị dev sửa nốt và QA retest nhanh trong vòng kế tiếp; không chặn chức năng, không phải Critical/High.
2. **F-09 / TC-S22-013 Blocked (baseline BUG-186)** — `plg_attendance_employee_refs` = 0 nên không có dữ liệu để chạy punch E2E; kiosk device/session/scope/token/admin endpoints đều Pass. Không fake Pass; cần xử lý BUG-186 hoặc luồng seed projection chính thức.
3. **QR `dtv1` valid browser path Not Run** — token hợp lệ vẫn không phơi qua API/HTML sản phẩm; invalid token 404 `DOCTPL_QR_TOKEN_INVALID` Pass; bằng chứng bổ trợ W10 `PublicSurfaceGapIntegrationTest`. Không chặn vì render + signed download + public verify endpoint đã Pass; ghi rõ để PM biết phạm vi chưa test bằng trình duyệt.
4. **Cold boot vượt mục tiêu advisory** — app `started in 134.280s`, backend healthy ≤145,3s, 4-4 healthy ~216s (mục tiêu đề xuất 60s/120s); warm restart 9.874s/11,78s. Đây là số đo thật trên máy dev Windows/Docker Desktop, không phải lỗi chức năng; đề nghị PM/Architect đánh giá lại ngưỡng NFR hoặc ghi nhận là nợ hiệu năng (D-S22-PM-02: 10 ERROR JPA metadata không chặn readiness vẫn còn).
5. **BUG-708 caveat** — `npm run sme:up` vòng 3 tận dụng layer build web CACHED từ build clean trước; vòng clean `--no-cache` from-scratch đã được kiểm trong retest 1.2 trước khi fix; vòng này chỉ xác nhận compose up dùng image build được + runtime 10 bundle hợp lệ. Nếu muốn bằng chứng build from-scratch lần cuối, PM có thể yêu cầu một lần `--no-cache` riêng.
6. **3 anchor lỗi có sẵn** trong `docs/06_user_guides/sprint_13_inventory_user_guide.md` (baseline 2026-12-16) khiến lệnh check-docs gộp với `docs/06_user_guides` exit 1; phạm vi sprint `docs/sprints/sprint_22_modular_monolith` PASS `errors: []`; ngoài write scope QA, đề nghị PM giao owner sửa.
7. **F-13 kiểm qua backend SAAS tạm cô lập** (`openerp-s22-qa-saas` `:8089` + DB `openerp_qa_saas`, đã xoá/drop sau test) vì cụm SME chính chạy `SINGLE_COMPANY` không cấu hình đăng ký doanh nghiệp; cùng code base/image build, chỉ khác deployment mode. Không tác động tenant `qa-s22-demo` trên cụm chính.
8. **Không chạy lại trong vòng 3:** full Maven/W10 test suite (giữ log 1.1/1.2), read-replica/lag test, doctpl email-batch/PDF, form file upload endpoint, theme/language switcher, context menu/column reorder UI chi tiết (giữ Pass 1.1/1.2). Không suy diễn thêm ngoài bằng chứng đã có.
9. **Platform bootstrap vẫn là thao tác vận hành nhiều bước** (`admin-cli bootstrap` trong container + support session audited + đổi mật khẩu) như ghi nhận 1.2; chưa có lệnh `sme:*` wrapper. Không phải bug chức năng (F-05 Pass), ghi để cải thiện DX.

**Trạng thái hạ tầng cuối vòng 3 (bàn giao PM):**
- **4 container compose SME được để RUNNING healthy** (không chạy `sme:down`): `openerp-postgres-primary` (StartedAt 2026-12-17T20:40:55Z), `openerp-redis` (20:40:55Z), `openerp-backend` (restart warm 21:05:13Z), `openerp-web` (20:43:33Z); `sme:status` `all 4 services healthy: yes`; `sme:doctor` 13/13 PASS.
- **Volume giữ nguyên:** `openerp-pgdata` (volume mới sạch từ `sme:up` vòng 3, chứa dữ liệu QA 1.3: 2 tenant `system` + `qa-s22-demo`, 79 migration → `v12.12.0`, 10/10 module ACTIVE, 4 form/responses 3, workflow 2/3, doctpl snapshot 1), `openerp-pgdata-qa12-bak` (backup volume QA 1.2, giữ nguyên), `openerp-redisdata`, `openerp-storage`, và **toàn bộ `open-erp_*`** (compose Main Session cũ — tuyệt đối không xoá/đụng). Backup `backups/openerp-*.dump` (1.2 cũ + 1.3 mới `openerp-2026-12-17T20-55-06-143Z.dump` 817.586 B) còn nguyên, gitignored.
- **Đã dọn sạch:** DB tạm restore `openerp_restore_qa_s22` đã drop; container `openerp-s22-qa-saas` đã `rm -f`; DB `openerp_qa_saas` đã drop; platform fixture `platform_super_admins` = 0; support session `REVOKED` (1 dòng audit total); `user_roles` user SaaS nằm trong DB đã drop; token/mật khẩu tạm chỉ nằm `.tmp/` gitignored.
- **Không commit/push/merge/tag/PR:** HEAD vẫn `453e9017`, working tree chỉ có thay đổi trong write scope QA (`08_testing/**` TR/TP/evidence r3, `07_items/BUG-708…713`, `scripts/qa/s22-retest3-*.mjs`); `.env`, `*.pem`, `backups/`, `.tmp/` đều gitignored, không xuất hiện trong `git status --porcelain`.

**Kiểm chứng cuối vòng 3:** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` → PASS `errors: []`; quét evidence vòng 3 + TR/TP + bug files mới không có secret/token thật (0 hit cho 5 giá trị secret + 2 token + JWT/PEM); `git rev-parse --short HEAD` = `453e9017`; `git status --porcelain` không có `.env`/`*.pem`/`backups/`.

### 13.13 Kết luận và sign-off phiên bản 1.3

**Verdict QA TR-S22-001 v1.3 (2026-12-18): PASS (QA role).**
- 0 bug `Critical`/`High` còn mở: BUG-708, 709, 710, 711, 713 **Verified/Done**; BUG-704, 705, 706, 707 không hồi quy; còn 1 bug `Low` **Reopened** (BUG-712 — residual `workflow-screen-icon-13`) không chặn chức năng/AC.
- AC-S22-01…10: **10 Pass / 0 Fail / 0 Blocked** (kèm caveat đã ghi: AC-05 Low BUG-712; AC-06 F-09 Blocked baseline BUG-186; AC-07 cold boot advisory + D-S22-PM-02; AC-08 3 anchor lỗi có sẵn user guide Sprint 13).
- Flow: 15 Pass / 0 Fail / 1 Blocked (F-09). TC: 20 Pass / 0 Fail / 1 Blocked (TC-S22-013). Not Run duy nhất: QR `dtv1` valid browser sub-path.
- `npm run sme:up` thật trên volume Postgres sạch: exit 0, 4/4 healthy, `sme:status` yes, `sme:doctor` 13/13 PASS, fresh Flyway 79 → `v12.12.0` + 5 role control-plane, first-run READY 10/10, backup→restore drift-free (155 bảng/818 dòng, negative `TARGET_NOT_EMPTY`), RAM limit 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB.
- **AC-S22-07 chuyển Fail (1.2) → Pass (1.3).** F-05 Pass (BUG-713 Verified); F-13 permission-negative Pass; F-09 giữ Blocked baseline BUG-186.

**Sign-off (QA chỉ ký vai trò QA):**

| Vai trò | Tên / Agent | Ngày | Quyết định | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| QA/QC | `sdlc-qa` | 2026-12-18 | **PASS** (TR-S22-001 v1.3) | Ký với vai trò QA trên baseline `453e9017`; 0 Critical/High mở; BUG-712 Low Reopened theo dõi; F-09/TC-S22-013 Blocked baseline BUG-186; QR valid Not Run browser; 1 TR canonical, 32 ảnh nhúng inline + 24 log |
| PM (DoD gate) | `sdlc-pm` | — | **Pending** | QA không ký thay PM/khách hàng; đề nghị PM xem xét DoD gate trên cơ sở TR v1.3, quyết định xử lý BUG-712 Low + BUG-186/F-09 + 3 anchor user guide + ngưỡng NFR cold boot; QA không tuyên bố Closed/Approved/DoD |
| Khách hàng / Product Owner | — | — | **Pending** | Ngoài phạm vi QA |
