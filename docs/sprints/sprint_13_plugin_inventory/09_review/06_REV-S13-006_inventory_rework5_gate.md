# [REV-S13-006] Review & DoD Gate — Rework 5 Sprint 13 `inventory` (10 yêu cầu người dùng 2026-12-19)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-006 / Sprint 13 — Rework 5 (2026-12-19) / **PASS — DoD đạt cho phạm vi Rework 5 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập Pending** / **1.0** |
| Ngày / owner / người quyết định | 2026-12-19 / `sdlc-pm` / **Owner-directed** theo yêu cầu trực tiếp Chủ dự án 2026-12-19 (10 mục: tab phân tầng; màn tổng quan theo vai; vị trí kho trên bản đồ Leaflet/OSM; lưới khu/kệ/ô; khoảng cách label–giá trị chi tiết; footer bảng + mặc định 100 bản ghi + sửa rule; hiển thị mã + tên; lỗi form một nơi không xô lệch; phiên không bị thoát sau 15 phút; mobile menu layout luôn mở) — PM không tự ký nghiệm thu khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.1 Pass** (retest FIX1; giữ lịch sử 1.0–8.0 gồm 8.0 Fail) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.1** · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) **0.1** (`AC-S13-005-01..12`, §8 quyết định PM `Q-R5-01..16`, §9 gate DES) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) **0.3** · [SOL-S13-003](../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md)/[009](../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md)/[010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) 0.1 · [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) · [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md) · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) · [ANL-S13-007..009](../02_analysis/) 0.1 |
| Input bàn giao / tài liệu | [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [TASK-772..783](../07_items/) · [BUG-761..766](../07_items/) · [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) · [BUG-767..779](../07_items/) (QA 8.0 → FIX1 → Verified 8.1) · [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) … [FIX1-WEB](../07_items/00_HANDOFF-S13-REWORK5-FIX1-WEB.md)/[FIX1-BE](../07_items/00_HANDOFF-S13-REWORK5-FIX1-BE.md) · [FIX1-QA](../07_items/00_HANDOFF-S13-REWORK5-FIX1-QA.md) · [UG-S13-INV-001 **3.1**](../../../06_user_guides/sprint_13_inventory_user_guide.md) · [TEMPLATE 1.3](../../../06_user_guides/TEMPLATE.md) · [Deployment guide **0.5**](../../../07_deployment_guides/inventory_deployment_guide.md) §8 · [Developer guide **0.4**](../../../08_developer_guides/inventory_developer_guide.md) §8 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [AGENTS.md](../../../../AGENTS.md) · [READ-S13-001](../00_READING_GUIDE.md) 3.2 |
| Lịch sử trước đó | `REV-S13-001` 1.0 CLOSED, `REV-S13-002` 1.0 PASS, `REV-S13-003` 0.1 NOT PASS, `REV-S13-004` 1.0 PASS P0, `REV-S13-005` 1.0/1.1 PASS P0 Rework 4 (addendum §8) — **giữ nguyên, không ghi đè**; `TR-S13-001` giữ lịch sử 1.0–8.0 |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree Rework 5 + FIX1 **chưa commit** (không commit/push; `git status --porcelain` 277 mục khớp `baseline.json` QA 8.1); 4 container healthy: `openerp-web` :8080 bản FIX1 (md5 serve==local: inventory `95abe96f2afa64f2764146e454d55c7a`, catalog `392ef24b…`, attendance `f5816e97…`, document-template `8d5bb5bb…`, form `f31bc4bb…`, workflow `987a4962…`, org-structure `01e0b01d…`), `openerp-backend` :8088 bản FIX1 healthy, Flyway `V12.13.0` (rank 80, không migration mới ở FIX1), `openerp-postgres-primary` :5432, `openerp-redis` :6379; tenant QA `qa-s22-demo` |

---

## 1. Nguồn yêu cầu & các vòng lặp đã đi qua

- **Nguồn:** 10 yêu cầu trực tiếp Chủ dự án 2026-12-19 (Owner-directed; nguyên văn tại `RAW-S13-003` / `CONF-S13-005`). Phân loại: **mục 1–4** đổi scope/AC (feature: `TASK-775..778`); **mục 5–10** bug/refactor trong scope đã duyệt: `BUG-761` (spacing chi tiết), `BUG-762` (footer bảng), `BUG-763` (chỉ mã thiếu tên), `BUG-764` (lỗi trùng + xô lệch form), `BUG-765` (phiên 15 phút), `BUG-766` (mobile menu luôn mở), `REFACTOR-31` (mục 6b: mặc định 100 bản ghi + đồng bộ rule).
- **BA 00–04 (`TASK-772`, gate CONF `TASK-774` Accepted — Owner-directed):** `RAW-S13-003`, `BENCH-S13-003` (benchmark + bài học `BL-R5-*`), `ANL-S13-007..009`, `CONF-S13-005` 0.1 với 12 AC `AC-S13-005-01..12` và quyết định PM `Q-R5-01..16`.
- **Architect 05–06 (`TASK-773`, gate DES `TASK-774` Accepted — Owner-directed):** `SOL-S13-003`, `ADR-S13-008` (Leaflet/OSM + migration additive + CSP), `ADR-S13-009` (phiên sliding 8h/absolute 7d/rotation+grace 15s), `ADR-S13-010` (shared UI table/error/detail/page-size), `DES-ARCH-S13-003`, `DES-DB-S13-004` (migration `V12.13.0`), `DES-API-S13-004`, `DES-UI-S13-003`, `TRACE-S13-001` 0.3 (12/12 AC).
- **Dev Rework 5 (`TASK-779` backend, `TASK-780` web/shared/core/mobile, `TASK-783` consumer 6 module khác; PM review OK):** backend 37 file + frontend 120 sửa/12 mới + consumer 28 file; migration `V12.13.0`; Leaflet 1.9.4 same-origin; session coordinator; i18n inventory 1099, core 5011, backend 1003; `openerp-backend`/`openerp-web` rebuild.
- **QA 8.0 (`TASK-781`, verdict Fail):** 12 flow/177 bước = 144 Pass/28 Fail/3 Blocked/2 Not Run; AC 5 Pass/7 Fail; **13 bug `BUG-767..779`** (0 Critical, 5 High `767/771/772/773/774`, 8 Medium `768/769/770/775/776/777/778/779`) → PM gate QA **Not Accepted — Fail** (`TASK-774` §5).
- **FIX1 (2 gói song song, `HANDOFF-S13-REWORK5-FIX1` §5 Accepted):** Gói A frontend 12 bug (`BUG-767..777,779`, 24 file); Gói B backend `BUG-778` (`DoctplMailChannelsEntity` bỏ mapping cột `and` không tồn tại); dev smoke 19/19 PASS; backend mail-channels 200; PM review OK + cập nhật guide/rules.
- **QA retest 8.1 (`TASK-781`, verdict Pass):** 12 flow/183 bước = **179 Pass / 0 Fail / 2 Blocked / 2 Not Run**; **13/13 bug Verified — Done**; **AC-S13-005 12/12 Pass**; 149 PNG mới + 8 file dữ liệu nhúng đủ §19; 0 bug mới (`BUG-780` không dùng).

## 2. Rà soát BA/Architect

| Hạng mục | Tài liệu | Kết luận PM |
| :--- | :--- | :--- |
| Phân tích 10 yêu cầu + benchmark | `RAW-S13-003`, `BENCH-S13-003`, `ANL-S13-007..009` | Đạt — nguồn nguyên văn, phân loại rõ, benchmark phần mềm kho/map/grid/session/table, gap `GAP-R5-*`, quyết định `Q-R5-01..16` |
| Chốt scope/AC | `CONF-S13-005` 0.1 (`AC-S13-005-01..12`) | Đạt — 12 AC có tiêu chí kiểm được, truy vết item + thiết kế; không xóa AC cũ, hồi quy theo AC-12 |
| Thiết kế DB | `DES-DB-S13-004`, migration `V12.13.0` | Đạt — nullable additive (`warehouses.latitude/longitude/address`, `warehouse_racks.grid_row`, `warehouse_bins.grid_row/grid_col/grid_level`) + check/unique partial index; không sửa migration cũ; dữ liệu cũ `grid_* NULL` fallback list; đã áp dụng thật (rank 80) |
| Thiết kế API | `DES-API-S13-004` | Đạt — `GET /workspace/map-config`, `POST /warehouses/{id}/locations/bulk` (all-or-nothing, 100 kệ/2000 ô, idempotency Redis, lỗi ≤50 + total_errors), POST/PUT warehouse `latitude/longitude/address/clear_location`, grid rack/bin, DTO enrichment tên batch, `/auth/refresh` additive + rotation/grace/reuse; 4 khuôn mẫu, không tiếng Việt trong `errors[]` |
| Thiết kế UI/UX | `DES-UI-S13-003` | Đạt — nav 2 tầng 5 nhóm + tab nội màn 2 tầng; home 4 biến thể `action-first→data-ops→data-master→data-admin`; map Leaflet offline fallback; grid + wizard; `code_name`; lỗi 1 nơi slot 18px; mobile off-canvas; ID canonical + mới |
| ADR / bất biến | `ADR-S13-008/009/010`, `ADR-S22-001` | Đạt — Leaflet bundle same-origin (ngoại lệ dependency được duyệt, không CDN), migration additive, session trượt/rotation, shared UI; giữ Modular Monolith, tenant/RLS, Entity Registry, không REST/gRPC/Kafka nội bộ, không H2, không `.spec.ts` |
| Truy vết | `TRACE-S13-001` 0.3 + TR 8.1 §19 | Đạt — 12/12 AC truy vết BA→DES→item→test/TR; 10/10 yêu cầu người dùng có flow tương ứng `R5-F01..F12` |

## 3. Đối soát DoD gate Rework 5

| Điều kiện DoD | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| `CONF` có scope/AC, nguồn người duyệt, phiên bản; `DES` đủ DB/API/UI để code | `CONF-S13-005` 0.1 Accepted; `DES-*` 0.1 + `TRACE` 0.3 Accepted — Owner-directed; quyết định PM `Q-R5-01..16` ghi tại CONF §8/§9 | Đạt (phần vai trò độc lập: Pending) |
| Mỗi AC truy vết tới thiết kế, item, test/TR | `TR-S13-001` 8.1 §19.4: **AC-S13-005-01..12 = 12/12 Pass** (có giới hạn môi trường ghi rõ cho 03/06/10/11/12); trace đủ trong `TRACE` + TR; item riêng | Đạt |
| Item có file riêng, trạng thái/severity hiện hành, dependency rõ | `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31` đều có file riêng; trạng thái cuối tại §5; `BUG-780` Reserved | Đạt |
| Đúng một TR canonical, version/lịch sử cập nhật; ảnh nhúng trong TR; test end-to-end | **Một** `TR-S13-001` 8.0 → **8.1** tại chỗ (giữ lịch sử 1.0–8.0, §1–§18; thêm §19); evidence mới `rework5-fix1-2026-12-19/` **157 file = 149 PNG + 8 dữ liệu**, 149/149 ảnh nhúng đúng 1 lần §19; evidence 8.0 `rework5-2026-12-19/` 148 file giữ nguyên (chỉ redact 3 JWT); flow `R5-F01..F12` 183 bước Dual-Mode 1440×1000 + 390×844 | Đạt |
| Không còn `Critical`/`High` mở; `Medium`/`Low` còn lại có lý do/owner/đích | Trong phạm vi Rework 5: **0 Critical, 0 High, 0 Medium, 0 Low mở** — 13 bug QA `BUG-767..779` + 6 bug gốc `BUG-761..766` + `REFACTOR-31` đều Verified/Done (QA evidence 8.1/8.0); `BUG-780` không dùng; `OBS-10-LOGOUT-ACCESS` là observation pre-existing (không phải defect Rework 5), `BUG-377`/`TASK-666` lịch sử ngoài scope | Đạt |
| User guide/deployment/developer guide đồng bộ | User guide **3.1** (§3B 10 mục Rework 5 + §4.1 mobile + §5/§6/§7, 35 ảnh `r5/` từ TR 8.0+8.1); Deployment guide **0.5** §8 (migration `V12.13.0`, env map/session/idempotency, OSM/Nominatim/CSP, Redis, kiểm chứng); Developer guide **0.4** §8 (shared/UI/backend/FIX1/consumer); rule `ui_ux_standards.md` §1/§7.1/§7.2 + `AGENTS.md` Data View & UI bất biến | Đạt |
| Link/anchor kiểm bằng `check-docs.mjs` | Chạy thật sau cập nhật cuối: xem §6 (kết quả chính xác ghi ngay dưới) | Đạt |
| Backend/static/secret/scope | Backend current run **93 tests** = inventory **49** + auth **36** + document-template **8**, 0 failure/error/skip trên PostgreSQL/Redis thật (không H2/mock); API cross-check **47/47**; org API 4/4 200; mail-channels 200/401; static/i18n sạch (0 `.spec.ts`, 0 inline template, 0 native fetch, 0 emoji inventory; parity core 5011/inventory 1099/mobile 3782/backend 1003); 0 app `console.error`; scope QA khớp `baseline.json` 277 mục; 3 refresh token JWT trong TR 8.0/evidence 8.0 đã PM redact + QA redact 8.1 | Đạt |
| Baseline, lệnh đã/chưa chạy, giới hạn, việc tiếp theo ghi trong handoff/closure | Ghi đầy đủ trong `TR-S13-001` 8.1 §19, `TASK-781`, `HANDOFF-S13-REWORK5-FIX1-QA`, `READ-S13-001` §11.8–§11.9, bản review này §4–§6 | Đạt |

## 4. Tóm tắt kết quả QA/kiểm thử hiện hành (TR-S13-001 8.1)

| Hạng mục | Kết quả thật |
| :--- | :--- |
| QA verdict bản 8.1 | **Pass** (QA không sign-off thay PM/khách hàng) |
| Bug | **13/13 `BUG-767..779` Verified — Done** (QA retest 8.1, ảnh nhúng trong bug files); 0 Reopened; 0 bug mới (`BUG-780` không dùng); 0 Critical/High/Medium/Low mở |
| AC | **`AC-S13-005-01..12` = 12/12 Pass**, 0 Fail |
| Luồng/bước/ảnh | 12 flow `R5-F01..F12` / **183 bước = 179 Pass / 0 Fail / 2 Blocked / 2 Not Run**; 149 PNG mới (full-viewport) + 8 file dữ liệu; evidence 8.1 157 file; 8.0 148 file giữ nguyên |
| Backend | 93 tests (inventory 49 + auth 36 + doctpl 8) 0 fail/error/skip PG/Redis thật; API 47/47; org API 4/4; mail-channels 200; voucher UI đọc đại diện V4 4/4 |
| Static/docs | Static/i18n/console sạch; `check-docs` 0 lỗi; 0 app `console.error`; `overflow=0`; mobile touch `>=40px`; stable ID duy nhất; guide 3.1 AC-12(e) Pass |
| Not Run/Blocked | **Blocked:** platform screens/tenant-list (F06 s19) + platform layout mobile (F11 s15) do không có credential platform admin; **Not Run:** mobile Ionic app (không có server trong cụm 4 container; `mobile:build` EXIT 0), hồi quy UI chứng từ tạo→post đầy đủ (bù bằng luồng đại diện đọc V4 4/4 + backend 49 test + API 47/47; full UI Pass ở TR 7.1), OSM online tile/geocoder (DNS môi trường; đã kiểm offline fallback + nhập tay/CRUD/clear) |
| FIX1 trước retest | Dev smoke 19/19 PASS (refresh 200/retry 200/sai token 401; org 200; footer/100/scroll; V4 48px; aria; mobile panel 0 trùng ID; wizard zone mới; consumer footer); backend mail-channels 200; PM kiểm độc lập container/md5/check-docs |

## 5. Quyết định gate, đóng item & phần Pending/carry-over

- **Quyết định gate:** **PASS DoD Rework 5 cho phạm vi 10 yêu cầu 2026-12-19 (Owner-directed)** — căn cứ `TR-S13-001` 8.1 Pass (12/12 AC-S13-005 Pass, 13/13 bug Verified — Done, 0 Critical/High/Medium mở), backend 93 test PG/Redis thật, static/i18n/console sạch, guides 3.1/0.5/0.4 + rule đồng bộ, `check-docs` 0 lỗi, secret đã làm sạch. **Không** tuyên bố nghiệm thu khách hàng/reviewer độc lập: giữ **Pending** (PM không tự ký thay). Giới hạn môi trường (Blocked/Not Run) ghi rõ, không Pass khống.
- **Đóng item đúng trạng thái thật:**
  - `TASK-772` (BA 00–04 + CONF): **Done — Verified**; `TASK-773` (Architect 05–06 + DES): **Done — Verified**.
  - `TASK-774` (PM gate CONF/DES/QA/DoD + điều phối): **Done — Verified (Self-reviewed)**.
  - `TASK-775..778` (feature mục 1–4): **Done — Verified** (QA 8.1 F01/F02/F03/F04 Pass).
  - `TASK-779` (backend Rework 5 + FIX1 B `BUG-778`): **Done — Verified**; `TASK-780` (web/shared/core/mobile + FIX1 A): **Done — Verified**; `TASK-783` (consumer 6 module): **Done — Verified**.
  - `TASK-781` (QA canonical TR 8.0 → 8.1): **Done — Verified** (QA không tự ký thay PM/khách hàng).
  - `TASK-782` (PM guides/rules/reading guide/REV-006): **Done — Verified (Self-reviewed)**.
  - `FEAT-86`: **Done — Verified** cho phạm vi Rework 5 (chỉ dẫn task/bug con; không thay nghiệm thu khách hàng).
  - `BUG-761..766` + `REFACTOR-31`: **Verified — Done** (QA TR 8.0/8.1: AC-05, 06 qua FIX1/BUG-771, AC-07, 08, 09, 10 qua FIX1/BUG-772, 11 qua FIX1/BUG-767/773/774/775).
  - `BUG-767..779`: **Verified — Done** (13/13, QA retest 8.1); `BUG-780`: **Reserved** (không dùng); `REFACTOR-32..35`: Reserved; `TASK-784..790`: Reserved.
- **Carry-over / việc tiếp theo (không chặn gate Rework 5):**
  - Nghiệm thu khách hàng/reviewer độc lập: **Pending** (Chủ dự án).
  - Platform mobile/screens (platform-module-admin, tenant-list, user-list, audit-log-list): cần tài khoản platform admin để QA kiểm (owner Chủ dự án/Platform; màn dùng chung cơ chế layout đã kiểm ở settings).
  - Mobile Ionic runtime: kiểm trên thiết bị/server mobile thật (owner Mobile; build đã EXIT 0, interceptor refresh đã sửa).
  - OSM online/Nominatim thật: môi trường QA không DNS; triển khai thật cần mạng ra OSM hoặc cấu hình tile/geocoder nội bộ (`INVENTORY_MAP_*`); cân nhắc bật CSP ở proxy theo deployment guide §8.2 (hiện R5 chưa bật CSP — rủi ro ghi nhận).
  - Tối ưu bundle: Leaflet 1.9.4 nằm trong main bundle inventory (~1,17 MB raw; budget riêng 2/2,5 MB) — cân nhắc lazy-load vòng sau nếu cần.
  - `OBS-10-LOGOUT-ACCESS`: blacklist access token sau logout chưa được API ngoài IAM kiểm (pre-existing, ADR giữ logout); `OrganizationService.moveDepartment` chưa có endpoint backend/consumer (không dùng trong UI); `inventory-field-error.component` không còn dùng trong plugin (dọn vòng sau); `gridWizard=1` mở lại form mặc định khi F5 theo DES §5.2.
  - Chưa chạy full backend suite (chỉ 93 test liên quan inventory/auth/doctpl + API 47/47); chưa chạy full luồng tạo→post chứng từ trên UI ở round này (đã chạy đại diện đọc + backend voucher tests).
  - **Chưa commit/push**: toàn bộ thay đổi Rework 5 + FIX1 + guide + review nằm ở working tree trên HEAD `486e18f5`; chỉ commit/push khi có chỉ thị riêng của Chủ dự án. Không reset/xóa DB/Redis/volume/container trong suốt quá trình.
- **Cần Chủ dự án/khách hàng xác nhận:** giá trị chính sách phiên mặc định (access 15m, idle trượt 8h, tuyệt đối 7d, grace 15s — đổi qua `AUTH_REFRESH_*`); nhà cung cấp tile/geocoder triển khai thật (OSM public hay nội bộ, có bật CSP không); mapping vai V1–V4 ↔ permission IAM (`Q-R5-03`, giữ nguyên quyết định hiện tại nếu không đổi); có cần chạy full hồi quy UI chứng từ P0 trước khi commit/PR không.

## 6. Ghi chú kiểm chứng & giới hạn

- Mọi gate dựa trên bằng chứng thật: `TR-S13-001` 8.0 §18 + 8.1 §19, `TP-S13-001` 5.1, handoffs 0.1, bug files `BUG-767..779` §7–§9; PM đã tự kiểm: 4 container healthy, md5 7 module serve==local, `/q/health/ready` 200, Flyway `V12.13.0`, dev smoke 19/19 (đọc log), API 47/47, evidence count, `check-docs` 0 lỗi, scope `git status` 277 mục khớp `baseline.json`.
- **Redaction bảo mật:** QA 8.1 đã redact token trong evidence mới; 3 giá trị JWT refresh token trong `TR-S13-001` §18 (lịch sử 8.0) và `evidence/rework5-2026-12-19/qa-rework5-results.json` đã được PM thay bằng `[REDACTED_TOKEN]` ngày 2026-12-19 (không đổi nội dung/kết luận/kích thước đáng kể; note này ghi rõ). Tài khoản QA local trong TR §17 vẫn theo ngoại lệ Owner-directed (repo public, chỉ local QA — khuyến nghị đổi/xóa sau manual test). Docs/evidence/log mới không chứa JWT/password.
- **Kết quả `check-docs.mjs` sau cùng** (chạy sau khi tạo bản review này + cập nhật guide/reading guide/items, phạm vi `docs/sprints/sprint_13_plugin_inventory` + user/deployment/developer guide): `{"markdownFiles":231,"checkedLinks":4490,"checkedItems":877,"checkedDocumentIds":191,"errors":[]}` — **0 lỗi**.
- Người ký phần kỹ thuật: `sdlc-pm` với tư cách điều phối/gate theo chỉ thị Owner-directed; **không** thay chữ ký khách hàng/reviewer độc lập.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-19 | `sdlc-pm` | Lập gate DoD Rework 5 sau QA retest `TR-S13-001` 8.1 Pass: 10 yêu cầu (4 feature `TASK-775..778`, 6 bug `BUG-761..766` + `REFACTOR-31`, follow-up `TASK-783`), 13 bug QA `BUG-767..779` FIX1 Verified — Done, 12/12 AC-S13-005 Pass, 183 bước 179 Pass/0 Fail/2 Blocked/2 Not Run, backend 93 test PG/Redis thật, API 47/47, static/i18n/console sạch, guide 3.1/0.5/0.4 + rule đồng bộ, `check-docs` 0 lỗi, redact 3 JWT lịch sử; quyết định **PASS DoD Rework 5 (Owner-directed)**; đóng `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31` đúng thực tế; khách hàng/reviewer **Pending**; không commit/push | **PASS (Owner-directed) — customer/reviewer Pending** |
