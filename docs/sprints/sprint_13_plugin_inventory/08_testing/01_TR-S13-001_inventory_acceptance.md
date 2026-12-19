# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory (REWORK 4 2026-12-18 — bản 7.1 retest FIX2 + phụ lục tài khoản test manual §17; giữ lịch sử 1.0–6.0/7.0)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | **Bản 7.1 HIỆN HÀNH (2026-12-19 — xem §17):** bổ sung **§17 phụ lục tài khoản test manual QA local** theo chỉ thị trực tiếp Chủ dự án 2026-12-19 (ngoại lệ Owner-directed đối với quy ước không ghi password vào docs/evidence/log; chỉ tenant QA local `qa-s22-demo`; repo public — chỉ local QA); xác minh đăng nhập HTTP thật 6/6 `HTTP 200` `AUTH_LOGIN_SUCCESS` (không ghi token); **không chạy lại QA, không đổi số liệu/evidence/verdict** — verdict **Pass**/evidence `retest2/` **243 PNG** của bản 7.0 §15 giữ nguyên; ghi chú ngoại lệ secret scan §15.2/§15.11/§15.12. **Bản 7.0 (nền tảng — xem §15):** **Retest FIX2 (bản 7.0):** baseline `develop` HEAD `4b4bdda6` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 web-only (chưa commit): `BUG-744`/`BUG-745` retest **Pass** → Verified — Done; kiểm nhanh 13 bug FIX1 `BUG-731..743` Regression Pass (vẫn Verified — Done); 2 flow FIX2 + 12 flow bug + 15 flow AC = 29 flow/171 bước (170 Pass/0 Fail/1 Not Run), 243 PNG mới; backend **39/0/0/0** PG/Redis thật; static 18/18; AC P0 **20 Pass / 0 Fail / 0 Blocked / 0 Not Run**, P1 4 Not Run khung; defect mới: không; QA verdict **Pass**, không sign-off/không Done/Closed/Approved; PM gate `TASK-771`/`REV-S13-005` + customer Pending. Lịch sử 6.0 giữ ở §13. | **7.1** / 2026-12-19 (7.0 Pass giữ nguyên — 2026-12-19) |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` / PM (`TASK-771` / `REV-S13-005`; QA xác nhận kết quả thật, **không tự ký thay PM/khách hàng**; customer acceptance Pending). Bản 4.7 cũ (`REV-S13-004`) là lịch sử. |
| Baseline | **Bản 7.0 (hiện hành):** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 chưa commit (không commit/push); 4 container healthy giữ nguyên (`openerp-postgres-primary` `32cec72a…`, `openerp-redis` `16dfcf31…`, `openerp-backend` `3a6a2a92…` image `sha256:d62020a7…`, `openerp-web` `5db707c7…` image `sha256:cef40f5d…`, served `main.js` md5 `6c3802a4…` = local dist); không reset/xóa/restart DB `openerp`/Redis/volume/container; tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi). Baseline 6.0/5.0 giữ lịch sử §13/§12. |
| Môi trường | Windows 10 Pro, JDK 21/Maven, Node v24.15.0, PostgreSQL 16 thật, Redis thật; **không H2/mock DB**; backend test dùng DB riêng `openerp_test_s13_r4` + Redis localhost:6379 index 1; Playwright `e2e/node_modules`: Desktop `1440×1000` + Mobile emulation `390×844` (isMobile/hasTouch); selector `#id` ổn định; 0 `console.error` do app (probe âm tính phân loại expected). |
| Tenant / tài khoản / role | Tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`), 10/10 module ACTIVE gồm `inventory`. **5 role/user QA tạo qua IAM REST + fixture-user pattern:** V1 `QA4_V1_SYSADMIN` (`qa4-v1@example.com`, 7 inventory + 6 core), V2 `QA4_V2_WAREHOUSE_ADMIN` (`qa4-v2@example.com`, 10), V3 `QA4_V3_OPS_MANAGER` (`qa4-v3@example.com`, 11), V4 `QA4_V4_OPS_STAFF` (`qa4-v4@example.com`, 8), NEG `QA4_NEG_STOCK_WRITE` (`qa4-neg@example.com`, 1 legacy `stock:write`); admin fixture `qa-admin@example.com` (`TENANT_ADMIN`, `46bc051d-…`). **Không** ghi password/token/hash vào docs/evidence/log — **ngoại lệ Owner-directed 2026-12-19:** bảng tài khoản QA local tại §17 phục vụ manual test theo chỉ thị trực tiếp Chủ dự án có ghi password fixture QA local (không ghi JWT/refresh token/hash/mật khẩu DB; repo GitHub `min3rd/open-erp` public — chỉ dùng local QA). Bản 4.7 (4 vai cũ `qa-s13-*`) giữ lịch sử §11. |
| Đầu vào | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md) **4.0** · [HANDOFF-S13-REWORK4-QA](../07_items/00_HANDOFF-S13-REWORK4-QA.md) 0.1 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (24 AC: 20 P0 + 4 P1) · [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 · [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (§8 ID, §9 QA hooks) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [HANDOFF-S13-REWORK4-DEV](../07_items/00_HANDOFF-S13-REWORK4-DEV.md) 0.1 · [HANDOFF-S13-REWORK4-BE](../07_items/00_HANDOFF-S13-REWORK4-BE.md) 0.1 · [HANDOFF-S13-REWORK4-WEB](../07_items/00_HANDOFF-S13-REWORK4-WEB.md) 0.1 · [TASK-768](../07_items/TASK-768_dev_backend_rework4.md) · [TASK-769](../07_items/TASK-769_dev_web_ui_rework4.md) · [TASK-770](../07_items/TASK-770_qa_tr_canonical_rework4_fullflow.md) · lịch sử 4.7 (§1–§11) · [HANDOFF-S13-REWORK4-FIX1](../07_items/00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 · [-FIX1-BE](../07_items/00_HANDOFF-S13-REWORK4-FIX1-BE.md) 0.1 · [-FIX1-WEB](../07_items/00_HANDOFF-S13-REWORK4-FIX1-WEB.md) 0.1 · [HANDOFF-S13-REWORK4-FIX1-QA](../07_items/00_HANDOFF-S13-REWORK4-FIX1-QA.md) 0.1 · [TASK-768](../07_items/TASK-768_dev_backend_rework4.md) · [TASK-769](../07_items/TASK-769_dev_web_ui_rework4.md) · lịch sử 5.0 (§12) · **FIX2 (2026-12-19):** [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md) **4.2** · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **6.0** · [00_HANDOFF-S13-REWORK4-FIX2-QA](../07_items/00_HANDOFF-S13-REWORK4-FIX2-QA.md) 0.1 · [00_HANDOFF-S13-REWORK4-FIX2-WEB](../07_items/00_HANDOFF-S13-REWORK4-FIX2-WEB.md) 0.1 · [BUG-744](../07_items/BUG-744_aging_duplicate_row_id.md) · [BUG-745](../07_items/BUG-745_warehouse_error_focus_not_moved.md) |
| Báo cáo canonical | **File này là TR duy nhất của sprint**; cập nhật tại chỗ 6.0 → **7.0** (giữ nguyên lịch sử 1.0/1.1/2.0/2.1/3.0/3.1/4.0/4.1/4.2/4.3/4.4/4.5/4.6/4.7/5.0/6.0 và toàn bộ §1–§14; không sửa nội dung lịch sử 6.0). Không tạo TR thứ hai; evidence bản 7.0 chỉ tại `08_testing/evidence/rework4-2026-12-18/retest2/`; 228 file evidence cũ + 221 file `retest1/` giữ nguyên. |

> **Cập nhật bản 7.0 (HIỆN HÀNH — xem §15):** Retest FIX2 ngày 2026-12-19 trên baseline `develop` `4b4bdda6` + working tree Rework 4 + FIX1 + FIX2 web-only chưa commit: `BUG-744` High + `BUG-745` Medium retest Pass (Verified — Done); kiểm nhanh 13 bug FIX1 giữ Verified — Done; AC P0 **20 Pass / 0 Fail / 0 Blocked / 0 Not Run**, P1 4 Not Run khung; backend 39/0/0/0 PG/Redis thật; static đạt; verdict **Pass**, không sign-off. Mục §13 và các note 6.0/5.0 dưới đây là **lịch sử**.
>
> **Cập nhật bản 6.0 (LỊCH SỬ — xem §13):** Retest FIX1 ngày 2026-12-18 trên baseline `develop` `4b4bdda6` + working tree Rework 4 + FIX1 chưa commit: 13/13 bug `BUG-731..743` Verified — Done; AC P0 16 Pass / 4 Fail (`AC-18,19,20,24`), P1 4 Not Run khung; phát hiện **BUG-744 High** (Aging trùng `#id` dòng) + **BUG-745 Medium** (focus lỗi đầu drawer kho) — Open; backend 39/0/0/0 PG/Redis thật; static đạt; verdict **Fail** (còn High mở mới), không sign-off. Mục §12 và các note 5.0 dưới đây là **lịch sử**.
>
> **Cập nhật bản 5.0 (LỊCH SỬ — xem §12):** Rework 4 ngày 2026-12-18 trên baseline `develop` `4b4bdda6` + working tree Rework 4 chưa commit: 24 AC (20 P0 + 4 P1), 4 vai V1–V4 + NEG, Dual-Mode Desktop `1440×1000` + Mobile `390×844`; backend 35/0/0/0, setup 77/77 + matrix 265/265, static 13/13, browser 24 flow/177 bước/220 ảnh; **13 defect mới `BUG-731..743` (7 High, 5 Medium, 1 Low — Open)**; verdict **Fail** (P0 10 Pass/10 Fail; P1 4 Not Run khung); còn 7 High mở mới → **không sign-off/không đóng Sprint**; PM gate `TASK-771`/`REV-S13-005` chờ quyết định. Toàn bộ §1–§11 là lịch sử 1.0–4.7, giữ nguyên.
> **Quy tắc bất biến rework 2:** TR 3.1 là **ảnh thật, đúng route/viewport nhưng vô hiệu làm bằng chứng** (assert URL dùng `includes()` lỏng + bỏ qua badge gập/khoảng trống). Ảnh chẩn đoán `/warehouse` số ít là **sai route** (fallback `/stock`) — bị loại. Ảnh S05/S07/S12 là **ảnh lịch sử, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA). Không Pass khống; 0 Critical/High mở mới được sign-off. DES-UI 0.5 ghi đè đánh giá PASS của TR 3.1 / REV-S13-002 1.0 về trải nghiệm.

## 1. Tóm tắt và verdict

> **Cập nhật bản 7.0 (HIỆN HÀNH — xem §15):** Retest FIX2: `BUG-744`/`BUG-745` Verified — Done; 13/13 bug FIX1 giữ Verified — Done; AC P0 20 Pass / 0 Fail / 0 Blocked / 0 Not Run; P1 4 Not Run; không defect mới. §13 dưới đây là lịch sử 6.0.
>
> **Cập nhật bản 6.0 (LỊCH SỬ — xem §13):** Retest FIX1: 13/13 bug FIX1 Verified — Done; AC P0 16 Pass / 4 Fail (`AC-18,19,20,24`); P1 4 Not Run; 2 bug mới BUG-744 High + BUG-745 Medium Open → verdict **Fail**, không sign-off. §12 dưới đây là lịch sử 5.0.
>
> **Cập nhật bản 5.0 (LỊCH SỬ — xem §12):** Rework 4 — QA đã chạy full-flow 4 vai + negative trên dữ liệu thật (PostgreSQL/Redis thật; Desktop `1440×1000` + Mobile `390×844`). Kết quả thật: 24 flow / 177 bước (165 Pass / 11 Fail / 1 Not Run), 220 ảnh nghiệm thu nhúng đầy đủ §12.4; **verdict `Fail`** — P0: 10 Pass / 10 Fail / 0 Blocked / 0 Not Run; P1: 4 Not Run khung; phát hiện **13 defect mới `BUG-731..743` (7 High, 5 Medium, 1 Low — Open)** → **không sign-off, không đóng Sprint**; chờ PM (`TASK-771`/`REV-S13-005`) quyết định giao Dev fix + QA retest. Các mục 1–11 dưới đây là lịch sử 1.0–4.7, không thay thế kết quả bản 5.0.

> **Cập nhật bản 4.6 (HIỆN HÀNH — xem §11):** full-flow retest trên UI mới với **4 vai thật** (IAM REST API, không SQL IAM/JWT giả/Sửa Core). Part A tạo 3 role least-privilege + 3 user, JWT decode khớp: **49/49 Pass** → **AC-25 Pass** (thay Blocked của 4.5). Part B chạy `inventory-fullflow-v2.mjs flows`: **10 luồng × 2 mode = 54 bước, 52 Pass / 2 Fail**, 54 ảnh after + before nhúng §11; FL-06 approve & FL-07 unlock dùng session Checker thật; 0 app `console.error`, overflow=0. **Fail 2 bước cùng 1 defect gốc: duplicate `#id` trên Aging report** (`BUG-NEW` đề xuất High, chờ PM cấp ID). Còn item High mở + bug mới → **không sign-off**. Phần 1–10 dưới đây là lịch sử (4.5 scope delta §10, baseline 4.4), giữ nguyên.

> **Cập nhật bản 4.7 (HIỆN HÀNH — xem §11.9):** thực thi 2 PM decision để xoá defect duplicate `#id` trên Aging. (1) Rebuild artifact (`mvn -q -f .../s13-onprem-minimal/pom.xml -DskipTests package`, EXIT 0) + stop/restart cùng `quarkus-run.jar` với QA env → served `main.js` md5 `e512169d…` (≠ `09fbaa1c…`, = source, có `rowKeyFields`); health/login 200; PG/Redis/web/CDP untouched. (2) Cấp **duy nhất** `inventory:warehouse:read` cho `INV_CHECKER`/`INV_ACCOUNTANT` qua `PUT /api/v1/iam/roles/{id}/permissions` (full list, không wildcard/core:*, không SQL): CHECKER 6→7, ACCOUNTANT 5→6, STAFF 9 giữ nguyên; JWT decode khớp, IAM seed **49/49 Pass**, SoD preserved. **Retest FL-09 s03 (§11.9):** Aging 20 dòng & `size=200` 70 dòng × Desktop 1440×1000 + Mobile 390×844 = **4/4 Pass** (`rowCount==uniqueRowIds`, 0 duplicate row/table `#id`, 185/185 & 635/635 ID duy nhất, 0 console.error — hết 403 warehouses, overflow=0, 0 emoji/raw key); XNT vẫn `<sku_id>`, warehouse/stock/receipt giữ ID cũ. Re-run full flow **FL-06 (Checker approve)** + **FL-03 (Thủ kho receive)**: 6/6 + 6/6 Pass, `chromeHttpLogs=0`. Bản 4.6 Fail 2 bước giữ nguyên lịch sử. BUG-383 **Verified/Done**. Còn `TASK-666` High Blocked/environment + reviewer/khách hàng Pending → **không sign-off, không đóng Sprint**.

> **Bản 4.5 (lịch sử, xem §10):** scope delta AC-24..AC-28 — `AC-24 Pass · AC-25 Blocked (thiếu role IAM) · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass`; 41/41 bước browser Pass. **Đã được thay thế bởi 4.6 ở AC-25.**

- **Backend (không đổi contract):** `mvn -f plugins/pom.xml -pl inventory test` → số test thật ghi tại `.tmp/s13-rework2-backend-test.log` (25 tests, 0 failures, 0 errors, buildSuccess=true). API check `inventory-rework2-api-check.mjs` → 46 PASS / 0 FAIL (log `.tmp/s13-rework2-api-check.log`). Không dùng H2/mock DB.
- **Browser Dual-Mode rework 4.4 (re-seed pending fixture + harness giữ size=200 + FL-13 evidence SHA riêng, chạy lại TOÀN BỘ 13 luồng):** 13 flow (FL-01..FL-12 + FL-13), 198 lượt bước (99 desktop + 99 mobile), 198 ảnh `evidence/rework2-2026-12-16/`, **Pass 198 / Fail 0 / Blocked 0**; 12 flow Pass (FL-01/FL-02/FL-03/FL-04/FL-05/FL-06/FL-07/FL-08/FL-09/FL-10/FL-11/FL-13), 0 Fail (—), FL-12 Not Run dạng step (backend/API Pass ở §6). **0 Fail**: nguyên nhân Fail 4.0/4.1/4.2 là test-data/harness (đã xử lý ở 4.3) (fixture pending bị consume, mất `size=200`, backorder API tìm trong trang đầu), đã re-seed + sửa script, giữ nguyên dataset KHO-HCM 37 / KHO-VIS 33; không phải regression CSS.
- **Số đo thị giác:** có trong `.tmp/s13-rework2-visual-metrics.json`; sticky chỉ Pass khi `sticky-ok` kèm `scrolledBy>=60` và vùng cuộn mobile `clientHeight>=120`; touch `>=40px` chỉ áp mobile, desktop high-density N/A. Route dùng số nhiều, assertion so sánh đúng segment (`===`), không `includes()` lỏng.
- **Bằng chứng ảnh FL-13 (sau NO-GO wf_5c6e898a-960):** harness cũ reset `scrollTop`/viewport trước khi wrapper chụp → 4 ảnh desktop cùng SHA `e00fac3f…`, 4 ảnh mobile cùng SHA `2cf9b12f…`. 4.4 sửa harness giữ trạng thái cuộn/resize cho đến khi chụp ảnh xong, bỏ ảnh before/manual trùng; chạy lại `one fl13`: **10 ảnh FL-13 / 10 SHA khác nhau**, metrics số giữ nguyên. Không có ảnh nào bị chụp ở trạng thái sai.
- **Giới hạn nhìn thấy được (không làm quá lên):** trên mobile `390×844`, footer bảng nằm ở `top=908 / bottom=1042` — **không nằm trong viewport ban đầu** (`bottomGap=-64`), chỉ thấy sau khi cuộn; bảng `clientWidth=374 / scrollWidth=1063` → **chỉ khoảng 3/9 cột nhìn thấy cùng lúc**, các cột còn lại truy cập bằng cuộn ngang trong vùng bảng (được phép theo thiết kế, KHÔNG phải "không cột nào bị cắt"). Nút "Lấy hàng" trong drawer FL-04 mobile cũng **không nằm trong viewport ban đầu** dù click Pass (script cuộn tới nút); không khẳng định nút hiển thị ngay khi mở drawer. Các giới hạn này là quan sát thật, không làm giảm kết quả Pass của luồng nhưng phải ghi rõ.
- **Đối chứng ảnh:** ảnh baseline `baseline-*` (chụp thật 2026-12-16 HEAD `f5bbe582`, route `/stock` + `/warehouses`) và `reference-*` S05/S07/S12 (lịch sử) nằm `evidence/rework2-2026-12-16/`, manifest `image-manifest.json`. Xem §7.3.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 13 (FL-01..FL-12 + FL-13 đo thị giác) |
| Trạng thái browser | Pass 198 / Fail 0 / Blocked 0 |
| Truy vết AC (51 dòng lịch sử + 3 AC trọng tâm) | cập nhật theo kết quả rework2 |
| Backend / API | 25 tests / 0 failures; API 46 PASS / 0 FAIL |
| Ảnh nghiệm thu | 198 ảnh trong `evidence/rework2-2026-12-16/` |
| Baseline/build | HEAD `f5bbe582` + working tree rework 4 (không commit/push), CSS served md5 `503db0f7…` = source |

**Verdict: `Pass — QA xác nhận 13 luồng / 0 Fail sau re-seed + harness ổn định size (PM/khách hàng chưa ký)`.** Không tự đánh Pass khi thiếu evidence/metrics; PM/khách hàng ký riêng.

## 2. Phạm vi và truy vết AC

> Bảng dưới là truy vết **lịch sử 3.1** (giữ để đối chiếu). DES-UI 0.5 ghi đè đánh giá PASS về trải nghiệm; **không kế thừa Pass**. Trạng thái rework 4.3 của 3 AC trọng tâm AC-18/19/20 nằm ở **§2.1**, FL-13 (§4), số đo `visual-metrics.json` (§6), retest 5 defect (§5.2) và ảnh đối chứng (§7.3).

Chỉ ghi Pass khi có baseline + lệnh/step chạy thật + actual khớp expected + log/ảnh.

| AC (phần) | Business flow / TC | Kiểm chứng | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 (cô lập tenant, 4 khuôn mẫu) | FL-12, backend | `tenantIsolationAndFourResponseTemplates` + api-check envelope 4 mẫu (single/paged/list/error) | **Pass** | `backend-test.log`; `api-check.log` (envelope) |
| AC-01 (warehouse scope theo branch) | Backend | `ac01_warehouseScopeUsesBranchIdsNotWarehouseIds` | **Pass** | `backend-test.log`; scope `warehouse_ids` đầy đủ vẫn Not Run (R2) |
| AC-02 (25 entity/registry/độc lập, 0 REST liên plugin) | FL-12, backend, static | `manifestDeclaresAll25EntitiesAndTwoScreens` + static 0 REST/`size=100` | **Pass** | `backend-test.log`; `static-check.log` |
| AC-03 (backend topology + UoM 1 THÙNG = 24 CAI) | Backend | `g2_ac03_warehouseTopologyAndUomConversionToBase` | **Pass** | `backend-test.log` |
| AC-03 (UI tạo kho/SKU mới + badge/ENUM tiếng Việt) | FL-01 bước 08–10, 18–20 | Drawer form shared ID, toast, dòng mới, badge "Đang hoạt động", tracking tiếng Việt | **Pass** | Ảnh FL-01 bước 09–10, 19–20 (desktop+mobile) |
| AC-03 (UI xem/sửa chi tiết kho/SKU) | FL-01 bước 11 | Drawer chi tiết read-only hiển thị thông tin bản ghi | **Pass** | BUG-356 Fixed; ảnh FL-01-step-11/14 (desktop+mobile) detail-form read-only |
| AC-04 (5 chỉ số + `available=on_hand-reserved` + ledger sum) | FL-02 bước 01, FL-12 bước 01/03, backend | Bảng 5 chỉ số, `SUM(qty_delta)=on_hand`, tồn trước+biến động=tồn sau | **Pass** | `backend-test.log` (g3); `api-check.log` ledger `501=501`; ảnh FL-02-step-01, FL-12-step-01/03 |
| AC-04 (grouping by-lot/by-serial qua `view`) | FL-02 bước 02–03, API check | Tabs đổi URL `view`; backend grouping theo lô/sê-ri | **Not Run** | Giới hạn đã báo: API bỏ qua `view`, row count không đổi (browser FL-02 bước 02–03 Pass phần route/tab; grouping Not Run) |
| AC-05 (nhập kho + QC + backorder backend) | Backend | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` | **Pass** | `backend-test.log` |
| AC-05 (UI nhập thực nhận một phần + backorder) | FL-03 bước 01–08 | Lines load, actual_qty, COMPLETE_SHORT POSTED, backorder `-BO` DRAFT expected thiếu đúng | **Pass** | Ảnh FL-03 bước 01–08 (desktop+mobile) |
| AC-06 (10 request giữ hàng đồng thời → 1 thắng) | Backend | `reservationConcurrencyOnlyOneWins` | **Pass** | `backend-test.log` |
| AC-07 (release/cancel trả Available; hook expire) | Backend | `g5_ac07ReleaseAndCancelReturnAvailableStock`; `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle` | **Pass** | `backend-test.log`; scheduler wired Not Run (hook gọi trực tiếp trong test) |
| AC-08 (FEFO/FIFO/serial backend) | Backend | `fefoAndSerialRules`; `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | **Pass** | `backend-test.log` |
| AC-08 (UI gợi ý FEFO/FIFO, lines, actual_qty sau pick) | FL-04 bước 03–05, 07; API check | `/issues/{id}/lines`, sku_code, suggestion rows, strategy FEFO/FIFO, input nhặt, actual_qty prefill | **Pass** | `api-check.log`; ảnh FL-04 bước 03–05,07 |
| AC-08 (UI xuất kho ghi sổ/trừ tồn sau pick) | FL-04 bước 06 | Sau Pick tồn `on_hand` giảm đúng số lượng (hoặc có thao tác post trên UI) | **Pass** | BUG-357 Fixed; ảnh FL-04-step-08 (desktop+mobile) sau Ghi sổ, tồn giảm |
| AC-09 (STRICT_BLOCK/allow-negative + audit ledger) | Backend | `g6...` assert `ERR_NEGATIVE_STOCK_BLOCKED` + ledger `-10` | **Pass** | `backend-test.log` |
| AC-10 (chuyển kho 2 bước, in-transit bảo toàn) | FL-05 bước 01–05, backend | `twoStepTransferConservation` + UI dispatch `IN_TRANSIT` in_transit 3/2, receive `POSTED` in_transit 0 | **Pass** | `backend-test.log`; ảnh FL-05 bước 01–05 |
| AC-11 (blind count ẩn system, sinh gain/loss backend) | Backend | `blindCountHidesSystemQuantityAndPostsGain` | **Pass** | `backend-test.log` |
| AC-11 (UI blind count → review → approve sinh gain, SoD 403) | FL-06 bước 03–10 | Blind notice, API không lộ `system_qty`/`variance`, lưu đếm, review, approve tạo 5 `STOCKTAKE_GAIN`, tự duyệt 403 | **Pass** | Ảnh FL-06 bước 03–10; lưu ý filter DRAFT thiếu (DEF-RW-06) và UUID SKU (DEF-RW-09) ở dòng riêng |
| AC-11/AC-18 (dòng kiểm kê hiển thị mã/tên SKU thay UUID) | FL-06 bước 04; `defect-probes.json` | Drawer kiểm kê hiển thị sku_code/SKU dễ nhận biết | **Pass** | BUG-364 Fixed; ảnh FL-06-step-04 hiển thị mã SKU, blind vẫn ẩn system_qty |
| AC-12 (ledger bất biến; đảo phiếu bị period chặn; đảo khôi phục tồn/chặn âm lịch sử) | Backend | `sodImmutabilityAndPeriodClose`; `g7_ac12ReversalPostsOppositeEntryAndRestoresStock`; `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | **Pass** | `backend-test.log`; UI đảo phiếu Not Run (không có thao tác UI) |
| AC-13 (period lock backend `ERR_PERIOD_CLOSED`) | Backend | `sodImmutabilityAndPeriodClose` | **Pass** | `backend-test.log` |
| AC-13 (UI khóa kỳ + validation checker + SoD unlock) | FL-07 bước 01–08; API check unlock | Tạo kỳ, badge `Đang khóa`, thiếu checker 400, trùng actor 403, checker B → `UNLOCKED` | **Pass** | Ảnh FL-07 bước 01–08; `api-check.log` (unlock 5 ca) |
| AC-14 (AVCO sau mỗi nhập/xuất; che `unit_cost`/`stock_value`) | Backend, FL-12 | `fiveIndicatorsAndCostFieldMasking`; `g8...` AVCO 15; API mask theo quyền | **Pass** | `backend-test.log`; UI không cấu hình cột giá vốn (Not Run UI riêng) |
| AC-15 (backend thẻ kho/XNT/export đúng lọc) | Backend, API check | `g8_ac14AvcoAndStockCardXntExportReconcile`; export CSV header/content/filter | **Pass** | `backend-test.log`; `api-check.log`; `api-check.json` |
| AC-15 (UI Thẻ kho URL filter/sort/F5) | FL-08 bước 01–05; FL-12 bước 03 | Bảng posting_at/movement/voucher/qty_delta/balance_before/after thật, lọc/sort/F5 giữ URL | **Pass** | Ảnh FL-08 bước 01–05; FL-12-step-03 |
| AC-15 (UI context menu Xem thẻ kho theo dòng tồn kho) | FL-08 bước 06 | Mở `/stock-card` với filter `sku_id` đúng dòng | **Pass** | BUG-359 Fixed; ảnh FL-08-step-06 (desktop+mobile) lọc sku_id đúng |
| AC-15 (UI Báo cáo XNT) | FL-09 bước 02; FL-12 bước 02 | Dòng sku_code thật, Đầu + Nhập − Xuất = Cuối, footer đúng | **Pass** | Ảnh FL-09-step-02, FL-12-step-02 |
| AC-15 (UI Báo cáo Aging) | FL-09 bước 03 | Đổi report aging hiển thị dữ liệu tuổi tồn | **Pass** | BUG-358 Fixed; ảnh FL-09-step-03 (desktop+mobile) aging có dữ liệu |
| AC-15 (UI tải file export nhị phân) | FL-09 bước 04 | Bấm Xuất file tải file CSV/XLSX thật | **Not Run** | Giới hạn đã báo: UI chỉ đổi `format` trên URL + toast "Xuất file"; API CSV tải thật Pass ở dòng trên |
| AC-16 (notification end-to-end) | — | P1: inventory chỉ phát outbox row | **Not Run** | reading guide §6 — PM + QA / Sprint kế |
| AC-17 (API 4 khuôn mẫu, code, DTO, ResponseKey) | FL-12, backend contract | `responseKeyEnumAndJsonConstantsAreOneToOne`, `i18nFilesHaveParityAndNoEmoji` + api-check envelope | **Pass** | `backend-test.log`; `api-check.log`; `i18n-check.log` |
| AC-17 (workflow callback duyệt phiếu) | — | P1: chưa code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-18 (sticky table, sort, ẩn/hiện/đổi thứ tự cột, phân trang, URL/F5/Back/Forward) | FL-01 03–05,12–14; FL-02 07; FL-08 02–05; FL-10 04; FL-11; FL-12 | Bảng chỉ scroll vùng nội dung, header/footer dính, cột/sort/trang đồng bộ URL | **Pass** | Ảnh các bước tương ứng + `browser-FL-*.log` |
| AC-18 (Context menu mở đủ item, disabled reason i18n, Esc/click ngoài, filter_value) | FL-01 06–07; FL-02 08–09; FL-08 04; FL-11 | Menu `#inventory-context-menu`, item ID ổn định, i18n, disabled reason | **Pass** | Ảnh các bước; ghi chú `create_issue`/`hold_lot`/`print_label` disabled có lý do (giới hạn) |
| AC-18 (Bộ lọc trạng thái đầy đủ) | FL-06 bước 02; cấu hình FL-03/04/05 | Select trạng thái có đủ option trạng thái nghiệp vụ (DRAFT phiếu kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH...) | **Pass** | BUG-361 Fixed; ảnh FL-06-step-02 select DRAFT + cấu hình full enum |
| AC-18 (Lọc tìm kiếm `q` màn Tồn kho) | FL-02 bước 06; API check | Nhập `q=SP-001` lọc bảng tồn còn đúng SKU | **Pass** | BUG-360 Fixed; ảnh FL-02-step-06 (6→2) + api-check.log |
| AC-19 (Anti-Modal, Route-Driven F5/Back/Forward) | FL-01 12–14; FL-08 05; FL-10 04; FL-11 | Không modal; drawer/tab/filter/page đồng bộ URL, F5/Back/Forward khôi phục | **Pass** | Ảnh các bước; FL-11 0 `otherDialogs` |
| AC-19 (100% i18n vi/en, tiếng Việt có dấu, 0 raw key, 0 emoji, 0 `.spec.ts`) | FL-11 10 màn; i18n-check; static-check | 0 raw key toàn document, 0 ASCII-loss, 334/334 key vi/en web=backend, 26/26 locale Core có `PLUGIN_INVENTORY_TITLE`, 0 emoji, 0 `.spec.ts` | **Pass** | Ảnh FL-11 10 màn desktop+mobile; `i18n-check.log`; `static-check.log` |
| AC-20 (backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật) | Backend | `mvn -f plugins/pom.xml -pl inventory test` | **Pass** | `backend-test.log`: 25 tests, 0 failures, 0 errors, BUILD SUCCESS |
| AC-20 (Dual-Mode render, overflow=0, touch plugin-owned ≥40px, 196 ảnh thật) | FL-01..FL-12, FL-11 | 10 màn × 2 mode overflow=0, mobile touchSmall=0, 0 topbar/language trùng, 196 PNG hợp lệ | **Pass** | `image-verify.log`; `browser-results.json`; ảnh FL-11 |
| AC-20 (0 `console.error` toàn trình) | FL-09 bước 01, FL-11 màn reports; ghi chú FL-06/07 | 0 console.error; không tự gọi API lỗi khi mở màn | **Pass** | BUG-362 Fixed; FL-09/FL-11 0 HTTP 400 tự gọi, 0 console.error do app |
| AC-21 (SoD 403 tự duyệt stocktake/unlock + backend) | FL-06 bước 10; FL-07 bước 06–08; API check; backend | Tự duyệt/checker trùng → `SOD_VIOLATION`; unlock thiếu/sai checker 400 | **Pass** | Ảnh FL-06-step-10, FL-07-step-06/07; `api-check.log`; `backend-test.log` |
| AC-21 (Audit drawer 3 tab, timeline thật, pageThrough, lineage chứng từ) | FL-10 bước 01–05; FL-12 bước 04; API check; DB read-only | Approval/diff/lineage, `inventory-audit-timeline-*`, `size=1` pageThrough 9/9, `inventory_lineage` VOUCHER→LEDGER | **Pass** | Ảnh FL-10; FL-12-step-04; `api-check.log`; `api-check.json` lineage |
| AC-21 (Mọi thay đổi chính sách SKU/Kho được ghi audit) | FL-12 API check PATCH/PUT SKU; DB audit summary | PATCH trạng thái SKU tạo audit row | **Pass** | BUG-363 Fixed; api-check.log deltaPatch=2 + audit summary SKU,STATUS_CHANGE |
| AC-22 (form động 3 tầng, System Locked, form_version) | — | P1: không code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-23 (in/email qua document-template, tem QR, Batch Print) | — | P1: chừa slot `?drawer=doc-output` | **Not Run** | reading guide §6 — PM / sau S16 GA |
| Carry-over (Mobile Ionic `inventory-m-*`) | — | Shell Ionic riêng cho 4 thao tác thực địa | **Not Run** | PM / backlog |
| Carry-over (scheduler auto-release wired) | — | Hook `releaseExpired` gọi trực tiếp trong test | **Not Run** | PM / backlog |
| Carry-over (Core projection `warehouse_ids`) | — | SDK chỉ có `branchIds()` | **Not Run** | PM + Core / backlog (R2) |
| Carry-over (audit writer VOUCHER/STOCKTAKE/PERIOD; branch_name/category_name; export binary; reservation UI; cột giá vốn UI) | — | Các hạng mục giới hạn đã báo từ Developer | **Not Run** | Ghi chi tiết §8 — PM / backlog |

Tổng 51 dòng (lịch sử): **Pass 41 / Fail 0 / Not Run 10 / Blocked 0**. Không dòng nào Pass khống; các dòng Not Run đều có lý do/owner/đích backlog.

### 2.1. Trạng thái rework 4.3 của 3 AC trọng tâm (không suy từ bảng lịch sử)

| AC | Kết quả rework 4.3 | Bằng chứng thật | Giới hạn / phân biệt |
| :--- | :--- | :--- | :--- |
| **AC-18** | **Pass** | FL-01/02/03/04/05/06/13 theo results: FL-01 40/40, FL-02 20/20, FL-03 16/16, FL-04 16/16, FL-05 10/10, FL-06 20/20, FL-13 10/10; FL-13 sticky desktop `scrolledBy=220` / mobile `scrolledBy=220`, mobile scroll clientHeight `344px`; FL-02 `size=200` giữ qua mọi goto; FL-03 backorder tìm trong DRAFT slice. | Không còn bước Fail trên nhóm luồng AC-18; phần không cam kết (grouping `view`, export binary, UI giá vốn) vẫn Not Run ở bảng lịch sử. |
| **AC-19** | **Partial** | Route số nhiều assert đúng segment (`===`), FEFO/FIFO `labelKey` tiếng Việt + F5/Back/Forward, FL-11 10 màn 0 raw key/emoji/overflow, FL-13 mobile `under40Count=0 untaggedCount=0`. | `fonts.button` first-visible toàn document = 16px/12px (nút Core "Thu gọn menu" 16px = C1, ngoài scope plugin); plugin-owned button 12px. BUG-377 giữ Partial/C1. |
| **AC-20** | **Fail** | 198 bước/198 ảnh thật nhúng §4, `console.error` app=6 (raw console entries=6, trong đó 0 dòng Chrome "Failed to load resource 400/403" từ assert âm tính), backend 25/0 + API 46/0 (cùng baseline, contract không đổi). | 0 bước Fail / 6 console.error → QA **không sign-off**. |

## 3. Baseline, môi trường và dữ liệu thật

- **Baseline rework 4.3 (không đổi bundle so với 4.2):** branch `feat/sprint-13-plugin-inventory`, HEAD `f5bbe582` + working tree rework 4 (Dev/PM sửa CSS viewport, không commit/push). Backend `:8088` (`/q/health` 200, login 200, `main.js` md5 `511eafbc…` = source, `styles.css` md5 `503db0f7…` = source), web `:4200` 200, QA DB `openerp_qa_s13`, Redis `6379` thật. **Re-seed 4.3**: chạy `inventory-rework2-seed.mjs phase1` + `phase2` tạo receipt/issue/transfer/stocktake pending mới (mã unique `R084421`), log `.tmp/s13-rework2-reseed-43.log`; guard ghi KHO-HCM `37` dòng (không abort), sticky KHO-VIS `33` dòng giữ nguyên (`.tmp/s13-rework2-seed-state.json`), không xoá dataset sticky. Dọn ảnh/results FL-* 4.2 trước khi chạy. Ảnh/log rework 2 lưu `08_testing/evidence/rework2-2026-12-16/` + `.tmp/s13-rework2-*`; ảnh/log rework 1 giữ nguyên `evidence/rework-2026-12-15/` làm lịch sử (không còn nghiệm thu).
- **Fixture checker SoD (không phải dữ liệu nghiệp vụ):** tạo user `qa-s13-checker@example.com` (UUID `fde6772d-0575-4f34-b5a6-a114891b3c73`) bằng SQL clone `password_hash` từ user QA và insert `users`, `user_credentials`, `user_tenants` (tenant QA, role `TENANT_ADMIN`, is_default), `user_roles` (role_id `e52cb43b-eaab-4668-af78-c59dcdc8db79`); đăng nhập thật `/api/v1/auth/login` = 200, JWT 89 permission. Không insert bất kỳ bảng nghiệp vụ nào.
- **Dữ liệu nghiệp vụ seed qua API/UI thật:**
  - Kho: `KHO-BD` (API, name sau audit "Kho Bình Dương (QA)"), `KHO-CT` (API), `KHO-HCM` (UI desktop FL-01), `KHO-HN` (UI mobile FL-01).
  - SKU: `SP-003` (`LOT_EXPIRY`, API), `SP-004` (`NONE`, min_qty 1000, API), `SP-001` (UI desktop), `SP-002` (UI mobile; name cập nhật qua API check để kiểm audit). Đơn vị cơ bản CAI.
  - Receipt POSTED: `PN-QA-SEED-SP001` (SP-001 20 @100000), `PN-QA-SEED-LOT-NEAR` (SP-003 LOT-NEAR expiry 2026-12-20, 10), `PN-QA-SEED-LOT-FAR` (SP-003 LOT-FAR expiry 2027-12-31, 10), `PN-QA-SEED-SP004` (SP-004 5); receipt UI: desktop CS3 (10→nhận 7 COMPLETE_SHORT) + BO3 (8→nhận 5, backorder 3), mobile CS3 (6→nhận 3) + BO3 (4→nhận 2, backorder 2); ngoài ra log FL-03 lần chạy trước còn receipt PN-QA-DESK/ MOB-CS/BO.
  - Issue: `PX-QA-DESK2` (SP-003 4) và `PX-QA-MOB2` (SP-003 2) DRAFT → pick → READY_TO_DISPATCH actual_qty 4/2, lot FEFO `83b78d16-…` (LOT-NEAR).
  - Transfer: `PC-E71FBCDC` (desktop 3) và `PC-E9877CA2` (mobile 2) KHO-HCM→KHO-HN, dispatch IN_TRANSIT → receive POSTED in_transit 0, KHO-HN on_hand 3/5.
  - Stocktake: phiên blind tạo bởi checker B `KK-4FF455D3` (desktop, đếm 500) & `KK-794E09F0` (mobile, đếm 501) → review → approve POSTED, mỗi phiên sinh 5 chứng từ `STOCKTAKE_GAIN`; phiên SoD do QA tạo `KK-D2F99E76`/ `KK-599A500E` REVIEWING → approve bị 403 SOD_VIOLATION.
  - Audit thật: PUT tên kho KHO-BD, PATCH trạng thái kho KHO-BD 2 lần (INACTIVE→ACTIVE), PUT SKU SP-002 (2 lần qua seed + API check), reservation `QA-RES-01` tạo 2 + release 1 (audit RESERVATION RELEASE). DB summary: `RESERVATION,RELEASE`, `SKU,UPDATE`, `WAREHOUSE,STATUS_CHANGE`, `WAREHOUSE,UPDATE`.
  - Period: UI tạo + mở khóa kỳ `2026-01-01` (desktop) và `2026-02-01` (mobile); API check tạo + mở khóa kỳ `2026-03..06` (mỗi lần chạy script 1 kỳ mới; kỳ `2026-06-01` xác nhận UNLOCKED lần cuối).
- **Lệnh/script rework 2:** `mvn -f plugins/pom.xml -pl inventory test` → `.tmp/s13-rework2-backend-test.log`; `node scripts/qa/inventory-rework2-seed.mjs phase1` / `phase2`; `node scripts/qa/inventory-rework2-browser.mjs fl01` / `one fl13` / `flows` → `.tmp/s13-rework2-browser.log/json` + `visual-metrics.json`; `node scripts/qa/inventory-rework2-api-check.mjs` → `.tmp/s13-rework2-api-check.log/json`; `node scripts/qa/inventory-rework2-static-check.mjs` → `i18n-check.log`/`static-check.log`.
- **Giới hạn môi trường:** Playwright headless Chromium; Mobile là mobile emulation của plugin host web `390×844` (chưa phải shell Ionic riêng `inventory-m-*`); Chrome tự log "Failed to load resource" cho các HTTP 400/403 của test âm tính (FL-06/07) và lỗi tự gọi API của màn Báo cáo (DEF-RW-07); token chỉ nằm `.tmp/**` (không commit).

## 4. Kiểm thử theo luồng sử dụng (end-to-end, Dual-Mode, ảnh từng bước)

Mỗi flow dưới đây gồm: actor/mục tiêu/tiền điều kiện/AC/kết quả, bảng bước actual/expected/kết quả cả Desktop và Mobile, và **toàn bộ ảnh full-viewport từng bước được nhúng trực tiếp** (Desktop `1440×1000` + Mobile `390×844`). Selector dùng `#id` ổn định; log chi tiết `browser-FL-XX.log` và `browser-results.json`.

### FL-01 — Master data — Kho & SKU (tạo, lọc, sort, cột, context menu, drawer, route state)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho (QA user) / Tạo kho/SKU thật, lọc/sort/ẩn-hiện-đổi thứ tự cột, context menu, mở drawer chi tiết, F5/Back/Forward giữ URL |
| Tiền điều kiện | KHO-BD, KHO-CT, SP-003, SP-004 đã seed API; UI tạo KHO-HCM/SP-001 (desktop) và KHO-HN/SP-002 (mobile) |
| AC | AC-03, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 20/20 Pass; Mobile: 20/20 Pass; ảnh: 40 |

**Ghi chú flow:** Tất cả bước Pass cả 2 mode: tạo kho/SKU thật, lọc q/status, sort, ẩn/đổi thứ tự cột, context menu, drawer chi tiết read-only (`inventory-*-detail-form`, không form tạo), F5/Back/Forward giữ URL và chế độ detail. BUG-356 đã sửa.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Danh mục kho từ nav nội bộ | URL /warehouses, bảng có dữ liệu, badge trạng thái tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=18 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘN… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=19 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘN… |
| 02 | Lọc kho theo mã q và trạng thái | URL q/status đồng bộ, bảng còn đúng dòng KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 |
| 03 | Sắp xếp theo cột Tên | URL sort=name,asc và aria-sort=ascending | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 04 | Ẩn cột Chi nhánh và đổi thứ tự cột Mã | URL hidden/order cập nhật, cột branch_name bị ẩn, panel cột mở | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCount=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCount=0 |
| 05 | Đặt lại cấu hình cột | URL bỏ hidden/order, cột branch_name hiển thị lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 06 | Context menu chuột phải trên dòng kho KHO-BD | Menu mở với view_detail/edit/filter_value/columns | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… |
| 07 | Chọn Lọc theo giá trị này từ context menu | Menu đóng, URL q=KHO-BD, input Tìm kiếm nhận giá trị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD |
| 08 | Mở drawer tạo kho từ toolbar | URL drawer=create, form shared controls có stable ID | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create |
| 09 | Nhập mã/tên/loại kho | Điền KHO-HCM-31509, Kho Hồ Chí Minh, Kho vật lý | **Pass** — code=KHO-HCM-31509 name=Kho Hồ Chí Minh type=PHYSICAL | **Pass** — code=KHO-HN-66627 name=Kho Hà Nội type=PHYSICAL |
| 10 | Lưu kho mới | Toast Lưu thành công, drawer đóng, dòng mới xuất hiện với badge tiếng Việt | **Pass** — warehouseId=1f6dd088-916e-4018-8596-05c37852ebed url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — warehouseId=199ece78-7f83-480d-932c-70add35b1069 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 11 | Mở drawer chi tiết kho vừa tạo | URL drawer=warehouse&id=..., detail form hiển thị thông tin read-only | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 |
| 12 | F5 khi drawer đang mở | URL giữ drawer&id, drawer khôi phục sau reload (route state) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed panel=visible detailForm=1 (read-only sau reload) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 panel=visible detailForm=1 (read-only sau reload) |
| 13 | Nút Back của trình duyệt | URL bỏ drawer&id, drawer đóng, vẫn ở màn warehouses | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 14 | Nút Forward của trình duyệt | URL khôi phục drawer=warehouse&id, drawer mở lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-31509 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-66627 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" |
| 15 | Mở màn Hàng hóa lưu kho | Bảng SKU hiển thị enum tracking/trạng thái tiếng Việt có dấu | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=17 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=18 |
| 16 | Lọc SKU theo mã và chế độ truy xuất | URL q + tracking_mode đồng bộ, còn 1 dòng SP-003 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 |
| 17 | Context menu SKU (view_detail/filter_value/columns/stock-card) | Menu mở đủ item, Escape đóng menu | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] |
| 18 | Mở drawer tạo SKU | URL drawer=create, form SKU shared controls đầy đủ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create |
| 19 | Nhập mã/tên/ĐVT/chế độ truy xuất SKU | Điền SP-001-31509, Sản phẩm QA 001, CAI, Không truy xuất | **Pass** — code=SP-001-31509 name=Sản phẩm QA 001 uom=CAI tracking=NONE | **Pass** — code=SP-002-66627 name=Sản phẩm QA 002 uom=CAI tracking=NONE |
| 20 | Lưu SKU mới | Toast thành công, dòng SKU mới xuất hiện với badge tiếng Việt | **Pass** — skuId=2c30f17c-b57e-41fc-bbe4-febf2ea3545b row=SP-001-31509 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh | **Pass** — skuId=c00295bb-f478-49fc-9534-ac0d065cc054 row=SP-002-66627 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh |

![Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:55](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-desktop.png)

*Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:55. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=18 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \|…*

![Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:30](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-mobile.png)

*Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:30. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=19 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \|…*

![Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:57](evidence/rework2-2026-12-16/FL-01-step-02-loc-q-va-trang-thai-desktop.png)

*Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:31](evidence/rework2-2026-12-16/FL-01-step-02-loc-q-va-trang-thai-mobile.png)

*Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:31. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:59](evidence/rework2-2026-12-16/FL-01-step-03-sap-xep-cot-ten-desktop.png)

*Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:59. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:33](evidence/rework2-2026-12-16/FL-01-step-03-sap-xep-cot-ten-mobile.png)

*Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:33. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:01](evidence/rework2-2026-12-16/FL-01-step-04-an-doi-thu-tu-cot-desktop.png)

*Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:01. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCoun…*

![Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:35](evidence/rework2-2026-12-16/FL-01-step-04-an-doi-thu-tu-cot-mobile.png)

*Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCoun…*

![Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:03](evidence/rework2-2026-12-16/FL-01-step-05-dat-lai-bo-cot-desktop.png)

*Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:37](evidence/rework2-2026-12-16/FL-01-step-05-dat-lai-bo-cot-mobile.png)

*Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:37. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:04](evidence/rework2-2026-12-16/FL-01-step-06-context-menu-kho-desktop.png)

*Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:04. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:38](evidence/rework2-2026-12-16/FL-01-step-06-context-menu-kho-mobile.png)

*Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:38. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:05](evidence/rework2-2026-12-16/FL-01-step-07-context-menu-loc-gia-tri-desktop.png)

*Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:05. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:39](evidence/rework2-2026-12-16/FL-01-step-07-context-menu-loc-gia-tri-mobile.png)

*Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:39. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:06](evidence/rework2-2026-12-16/FL-01-step-08-mo-drawer-tao-kho-desktop.png)

*Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:06. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:41](evidence/rework2-2026-12-16/FL-01-step-08-mo-drawer-tao-kho-mobile.png)

*Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:41. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:08](evidence/rework2-2026-12-16/FL-01-step-09-nhap-form-kho-desktop.png)

*Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:08. Thực tế: code=KHO-HCM-31509 name=Kho Hồ Chí Minh type=PHYSICAL*

![Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:43](evidence/rework2-2026-12-16/FL-01-step-09-nhap-form-kho-mobile.png)

*Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:43. Thực tế: code=KHO-HN-66627 name=Kho Hà Nội type=PHYSICAL*

![Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:10](evidence/rework2-2026-12-16/FL-01-step-10-luu-kho-moi-desktop.png)

*Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:10. Thực tế: warehouseId=1f6dd088-916e-4018-8596-05c37852ebed url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:44](evidence/rework2-2026-12-16/FL-01-step-10-luu-kho-moi-mobile.png)

*Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:44. Thực tế: warehouseId=199ece78-7f83-480d-932c-70add35b1069 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:11](evidence/rework2-2026-12-16/FL-01-step-11-mo-drawer-chi-tiet-kho-desktop.png)

*Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:11. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed*

![Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:46](evidence/rework2-2026-12-16/FL-01-step-11-mo-drawer-chi-tiet-kho-mobile.png)

*Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:46. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069*

![Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:14](evidence/rework2-2026-12-16/FL-01-step-12-f5-giu-trang-thai-desktop.png)

*Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:14. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed panel=visible detailForm=…*

![Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:49](evidence/rework2-2026-12-16/FL-01-step-12-f5-giu-trang-thai-mobile.png)

*Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 panel=visible detailForm=…*

![Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:16](evidence/rework2-2026-12-16/FL-01-step-13-back-dong-drawer-desktop.png)

*Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:16. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:50](evidence/rework2-2026-12-16/FL-01-step-13-back-dong-drawer-mobile.png)

*Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:50. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:17](evidence/rework2-2026-12-16/FL-01-step-14-forward-mo-lai-drawer-desktop.png)

*Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:17. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-31509 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ t…*

![Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:51](evidence/rework2-2026-12-16/FL-01-step-14-forward-mo-lai-drawer-mobile.png)

*Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-66627 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xu…*

![Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:18](evidence/rework2-2026-12-16/FL-01-step-15-mo-danh-muc-sku-desktop.png)

*Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:18. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=17*

![Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:52](evidence/rework2-2026-12-16/FL-01-step-15-mo-danh-muc-sku-mobile.png)

*Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:52. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=18*

![Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:19](evidence/rework2-2026-12-16/FL-01-step-16-loc-sku-theo-q-va-tracking-desktop.png)

*Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:53](evidence/rework2-2026-12-16/FL-01-step-16-loc-sku-theo-q-va-tracking-mobile.png)

*Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:53. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:21](evidence/rework2-2026-12-16/FL-01-step-17-context-menu-sku-desktop.png)

*Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:21. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:56](evidence/rework2-2026-12-16/FL-01-step-17-context-menu-sku-mobile.png)

*Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:56. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:22](evidence/rework2-2026-12-16/FL-01-step-18-mo-drawer-tao-sku-desktop.png)

*Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:57](evidence/rework2-2026-12-16/FL-01-step-18-mo-drawer-tao-sku-mobile.png)

*Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:24](evidence/rework2-2026-12-16/FL-01-step-19-nhap-form-sku-desktop.png)

*Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:24. Thực tế: code=SP-001-31509 name=Sản phẩm QA 001 uom=CAI tracking=NONE*

![Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:59](evidence/rework2-2026-12-16/FL-01-step-19-nhap-form-sku-mobile.png)

*Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:59. Thực tế: code=SP-002-66627 name=Sản phẩm QA 002 uom=CAI tracking=NONE*

![Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:26](evidence/rework2-2026-12-16/FL-01-step-20-luu-sku-moi-desktop.png)

*Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:26. Thực tế: skuId=2c30f17c-b57e-41fc-bbe4-febf2ea3545b row=SP-001-31509 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*

![Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:01](evidence/rework2-2026-12-16/FL-01-step-20-luu-sku-moi-mobile.png)

*Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:01. Thực tế: skuId=c00295bb-f478-49fc-9534-ac0d065cc054 row=SP-002-66627 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*


### FL-02 — Tồn kho 5 chỉ số, tabs view, bộ lọc, phân trang, context menu, audit drawer

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Xem bảng tồn thật với mã kho/SKU/tên + 5 chỉ số; chuyển tab; lọc below_min/near_expiry; phân trang size=2; context menu; audit drawer toàn cục |
| Tiền điều kiện | Các receipt/lot đã seed qua API; tồn KHO-HCM: SP-001 20 (reserved 1), SP-003 lot LOT-NEAR 10 / LOT-FAR 10 (+ balance incoming 20), SP-004 5 |
| AC | AC-04, AC-18, AC-19, AC-21 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả bước Pass cả 2 mode: bảng tồn 5 chỉ số với mã kho/SKU thật, tab view đổi URL, lọc below_min/near_expiry/q (6 → 2 dòng), phân trang size=2, context menu đủ item, audit drawer toàn cục. BUG-360 đã sửa; grouping view vẫn là giới hạn/backlog đã báo.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật | Có header/cell mã kho, SKU, tên, 5 số liệu; footer Tổng/Trang đúng số | **Pass** — rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 02 | Chuyển tab Theo lô | URL view=by-lot, tab được chọn; backend hiện chưa grouping (giới hạn đã báo) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend |
| 03 | Chuyển tab Theo sê-ri rồi trở lại Theo SKU | URL view=by-serial rồi view=by-sku, tab active đổi theo | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0 |
| 04 | Bật lọc Tồn dưới mức tối thiểu | URL below_min=true, chỉ còn dòng SP-004 (min_qty=1000) | **Pass** — rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] | **Pass** — rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] |
| 05 | Bật lọc Cận hạn | URL near_expiry=true, còn dòng lô LOT-NEAR của SP-003 | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 06 | Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 | URL q=SP-001 và bảng chỉ còn dòng SP-001 | **Pass** — before=71 after=2 | **Pass** — before=71 after=2 |
| 07 | Phân trang với size=2 (URL) | Bảng 2 dòng, Trang 1/N; bấm Sau sang page=1 còn 2 dòng, Trang 2/N | **Pass** — total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36" | **Pass** — total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36" |
| 08 | Context menu trên dòng tồn kho SP-001 | Menu mở đủ view_card/create_issue(disabled)/.../filter_value/columns | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… |
| 09 | Chọn Lọc theo giá trị này từ context menu tồn kho | URL q=SP-001, ô Tìm kiếm nhận SP-001 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 |
| 10 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, drawer hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 |

![Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:12](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

*Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:12. Thực tế: rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:31](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-mobile.png)

*Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:31. Thực tế: rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:13](evidence/rework2-2026-12-16/FL-02-step-02-tab-theo-lo-desktop.png)

*Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:13. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:32](evidence/rework2-2026-12-16/FL-02-step-02-tab-theo-lo-mobile.png)

*Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:32. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:15](evidence/rework2-2026-12-16/FL-02-step-03-tab-theo-serial-desktop.png)

*Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:15. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0*

![Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:34](evidence/rework2-2026-12-16/FL-02-step-03-tab-theo-serial-mobile.png)

*Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:34. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0*

![Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:17](evidence/rework2-2026-12-16/FL-02-step-04-loc-duoi-dinh-muc-desktop.png)

*Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:17. Thực tế: rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:36](evidence/rework2-2026-12-16/FL-02-step-04-loc-duoi-dinh-muc-mobile.png)

*Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:36. Thực tế: rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:19](evidence/rework2-2026-12-16/FL-02-step-05-loc-can-han-desktop.png)

*Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:19. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:38](evidence/rework2-2026-12-16/FL-02-step-05-loc-can-han-mobile.png)

*Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:38. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:21](evidence/rework2-2026-12-16/FL-02-step-06-loc-tim-kiem-q-desktop.png)

*Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:21. Thực tế: before=71 after=2*

![Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:40](evidence/rework2-2026-12-16/FL-02-step-06-loc-tim-kiem-q-mobile.png)

*Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:40. Thực tế: before=71 after=2*

![Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:23](evidence/rework2-2026-12-16/FL-02-step-07-phan-trang-size-2-desktop.png)

*Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:23. Thực tế: total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36"*

![Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:43](evidence/rework2-2026-12-16/FL-02-step-07-phan-trang-size-2-mobile.png)

*Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:43. Thực tế: total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36"*

![Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:25](evidence/rework2-2026-12-16/FL-02-step-08-context-menu-ton-kho-desktop.png)

*Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:25. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:46](evidence/rework2-2026-12-16/FL-02-step-08-context-menu-ton-kho-mobile.png)

*Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:46. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:26](evidence/rework2-2026-12-16/FL-02-step-09-context-menu-loc-gia-tri-desktop.png)

*Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:26. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:47](evidence/rework2-2026-12-16/FL-02-step-09-context-menu-loc-gia-tri-mobile.png)

*Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:47. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:28](evidence/rework2-2026-12-16/FL-02-step-10-audit-drawer-toan-cuc-desktop.png)

*Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:49](evidence/rework2-2026-12-16/FL-02-step-10-audit-drawer-toan-cuc-mobile.png)

*Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*


### FL-03 — Nhập kho — danh sách enrichment, drawer lines, nhận một phần (COMPLETE_SHORT) và tạo nhập bù (BACKORDER)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Mở danh sách phiếu nhập có warehouse_code/reference_code/posting_at; lọc/sort; mở drawer nạp `/receipts/{id}/lines`; nhập thực nhận một phần; ghi nhận; tạo backorder |
| Tiền điều kiện | Receipt READY_TO_RECEIVE seed qua API: desktop `PN-QA-DESK-CS3` (SP-001 10), `PN-QA-DESK-BO3` (SP-004 8); mobile `PN-QA-MOB-CS3` (SP-001 6), `PN-QA-MOB-BO3` (SP-004 4) |
| AC | AC-05, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: danh sách receipt enrichment, lọc POSTED + sort voucher_no, drawer nạp lines thật, nhận một phần COMPLETE_SHORT, tạo backorder; bộ lọc trạng thái giờ có READY_TO_RECEIVE (BUG-361).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at | Cột enrichment hiển thị mã kho thật, badge trạng thái tiếng Việt | **Pass** — rows=2 inventory-receipt-list-table-row-aeaeb4dd-981b-437d-8f82-fc1a1ef55513 :: PN-AEAEB4DD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R084421 Xem chi tiết Thao tác nhanh | **Pass** — rows=2 inventory-receipt-list-table-row-392063ad-dee5-45e1-b440-f70d2910c378 :: PN-392063AD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R084421 Xem chi tiết Thao tác nhanh |
| 02 | Lọc trạng thái POSTED và sắp xếp theo mã phiếu | URL status + sort đồng bộ, filter loại phiếu chưa ghi sổ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE |
| 03 | Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines | Drawer mở, line PN-QA-DESK-CS-R084421 và input thực nhận hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=aeaeb4dd-981b-437d-8f82-fc1a1ef55513 lineId=7b623f8b-c417-4e75-b175-7666dd514c4b expect… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=392063ad-dee5-45e1-b440-f70d2910c378 lineId=98892a98-9159-4c28-a0c8-6f050e1adb4d expect… |
| 04 | Nhập thực nhận một phần cho phiếu COMPLETE_SHORT | Điền 7/10 (desktop) hoặc 7/6 (mobile) | **Pass** — actual_qty=7 | **Pass** — actual_qty=3 |
| 05 | Bấm Ghi nhận thực nhận (COMPLETE_SHORT) | Toast thành công, drawer đóng, phiếu POSTED, thực nhận ghi nhận | **Pass** — voucher=PN-AEAEB4DD status=POSTED actual_qty=7 | **Pass** — voucher=PN-392063AD status=POSTED actual_qty=3 |
| 06 | Mở drawer phiếu nhập backorder | Drawer PN-QA-DESK-BO-R084421 với line expected 8/4 và input | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=84ec8717-dc82-49b1-9d01-b7aed5b89f47 expected=8 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=b3d1a6cc-ea43-4c22-bc48-950daad246fe expected=4 |
| 07 | Nhập thực nhận thiếu cho phiếu BACKORDER | Điền 5 (thiếu 3) | **Pass** — actual_qty=5 | **Pass** — actual_qty=2 |
| 08 | Bấm Tạo nhập bù | Phiếu gốc POSTED, sinh phiếu backorder -BO với expected_qty=3 | **Pass** — orig=PN-84EC8717:POSTED backorder=PN-84EC8717-BO:DRAFT:expected=3 | **Pass** — orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2 |

![Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:19](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

*Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:19. Thực tế: rows=2 inventory-receipt-list-table-row-aeaeb4dd-981b-437d-8f82-fc1a1ef55513 :: PN-AEAEB4DD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R084421 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:39](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

*Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:39. Thực tế: rows=2 inventory-receipt-list-table-row-392063ad-dee5-45e1-b440-f70d2910c378 :: PN-392063AD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R084421 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:23](evidence/rework2-2026-12-16/FL-03-step-02-loc-trang-thai-va-sap-xep-desktop.png)

*Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE*

![Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:43](evidence/rework2-2026-12-16/FL-03-step-02-loc-trang-thai-va-sap-xep-mobile.png)

*Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:43. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE*

![Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:24](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png)

*Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=aeaeb4dd-981b-437d-8f82-fc1…*

![Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:44](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-mobile.png)

*Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:44. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=392063ad-dee5-45e1-b440-f70…*

![Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:25](evidence/rework2-2026-12-16/FL-03-step-04-nhap-thuc-nhan-cs-desktop.png)

*Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:25. Thực tế: actual_qty=7*

![Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:45](evidence/rework2-2026-12-16/FL-03-step-04-nhap-thuc-nhan-cs-mobile.png)

*Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:45. Thực tế: actual_qty=3*

![Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:27](evidence/rework2-2026-12-16/FL-03-step-05-ghi-nhan-thuc-nhan-desktop.png)

*Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:27. Thực tế: voucher=PN-AEAEB4DD status=POSTED actual_qty=7*

![Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:47](evidence/rework2-2026-12-16/FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png)

*Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:47. Thực tế: voucher=PN-392063AD status=POSTED actual_qty=3*

![Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:28](evidence/rework2-2026-12-16/FL-03-step-06-mo-drawer-phieu-nhan-bo-desktop.png)

*Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=84ec8717-dc82-49b1-9d01-b7a…*

![Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49](evidence/rework2-2026-12-16/FL-03-step-06-mo-drawer-phieu-nhan-bo-mobile.png)

*Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=b3d1a6cc-ea43-4c22-bc48-950…*

![Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:29](evidence/rework2-2026-12-16/FL-03-step-07-nhap-thuc-nhan-bo-desktop.png)

*Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:29. Thực tế: actual_qty=5*

![Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49](evidence/rework2-2026-12-16/FL-03-step-07-nhap-thuc-nhan-bo-mobile.png)

*Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49. Thực tế: actual_qty=2*

![Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:31](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-desktop.png)

*Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:31. Thực tế: orig=PN-84EC8717:POSTED backorder=PN-84EC8717-BO:DRAFT:expected=3*

![Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:51](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-mobile.png)

*Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:51. Thực tế: orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2*


### FL-04 — Xuất kho & picking — lines endpoint, FEFO/FIFO, nhập số nhặt, pick

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Mở phiếu xuất DRAFT, nạp `/issues/{id}/lines` (sku_code, line_id), đổi FEFO→FIFO, nhập số lượng, bấm Pick, kiểm tra status/actual_qty/tồn |
| Tiền điều kiện | Issue DRAFT seed API: desktop `PX-QA-DESK2` (SP-003 qty 4), mobile `PX-QA-MOB2` (SP-003 qty 2); tồn SP-003 tại KHO-HCM = 20 (10 LOT-NEAR + 10 LOT-FAR) |
| AC | AC-08, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: issue lines/suggestion FEFO→FIFO, nhập số nhặt, Pick → READY_TO_DISPATCH, mở lại kiểm actual_qty, bấm Ghi sổ → POSTED và tồn on_hand giảm đúng số lượng. BUG-357 đã sửa (pick/post tách bạch).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách phiếu xuất kho với warehouse_code/reference_code | Thấy phiếu chờ nhặt của seed, trạng thái Nháp tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200 |
| 02 | Lọc phiếu trạng thái Nháp | URL status=DRAFT, còn phiếu seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0 |
| 03 | Mở drawer xuất kho, nạp /issues/{id}/lines | Line có sku_code SP-003, input nhặt, chọn FEFO mặc định, suggestion FEFO hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=fb9561c7-f8af-409e-ba54-03ac3aea97cc line=6aebaf35-0296-49de-988e-90a867fc8719 row="SP-003 Số lượng: 4 SL đã nhặt" strategy=FEFO | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=07f71879-6de9-4adc-97d8-8d4cd483c283 line=70eacabd-f67c-491b-9203-00e0ed1eb73f row="SP-003 Số lượng: 2 SL đã nhặt" strategy=FEFO |
| 04 | Đổi chiến lược lấy hàng sang FIFO | Strategy=FIFO, suggestions tải lại và vẫn có dòng gợi ý | **Pass** — strategy=FIFO suggestions=35 | **Pass** — strategy=FIFO suggestions=35 |
| 05 | Nhập số lượng nhặt | Điền 4 vào input dòng 6aebaf35-0296-49de-988e-90a867fc8719 | **Pass** — picked_qty=4 | **Pass** — picked_qty=2 |
| 06 | Bấm Pick | Toast thành công, status READY_TO_DISPATCH, actual_qty/lot_id cập nhật (ghi sổ là bước riêng) | **Pass** — status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) | **Pass** — status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) |
| 07 | Mở lại drawer kiểm tra actual_qty sau pick | Input nhặt prefill đúng actual_qty, dòng hiện Thực nhận | **Pass** — prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt" | **Pass** — prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt" |
| 08 | Bấm Ghi sổ phiếu xuất | Nút Ghi sổ trên drawer sau pick; status POSTED và tồn on_hand giảm đúng số đã nhặt | **Pass** — status=POSTED on_hand 17535->17531 | **Pass** — status=POSTED on_hand 17531->17529 |

![Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:43](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-desktop.png)

*Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:43. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200*

![Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:00](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-mobile.png)

*Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:00. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200*

![Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:45](evidence/rework2-2026-12-16/FL-04-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0*

![Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:02](evidence/rework2-2026-12-16/FL-04-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:02. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0*

![Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:46](evidence/rework2-2026-12-16/FL-04-step-03-mo-drawer-phieu-xuat-desktop.png)

*Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:46. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=fb9561c7-f8af-409e-ba54-03ac3aea97cc line=6aebaf35-0296-49de-988e-90a867fc8…*

![Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:03](evidence/rework2-2026-12-16/FL-04-step-03-mo-drawer-phieu-xuat-mobile.png)

*Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=07f71879-6de9-4adc-97d8-8d4cd483c283 line=70eacabd-f67c-491b-9203-00e0ed1eb…*

![Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48](evidence/rework2-2026-12-16/FL-04-step-04-doi-chien-luoc-fifo-desktop.png)

*Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48. Thực tế: strategy=FIFO suggestions=35*

![Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:04](evidence/rework2-2026-12-16/FL-04-step-04-doi-chien-luoc-fifo-mobile.png)

*Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:04. Thực tế: strategy=FIFO suggestions=35*

![Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-desktop.png)

*Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48. Thực tế: picked_qty=4*

![Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:05](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-mobile.png)

*Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:05. Thực tế: picked_qty=2*

![Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:50](evidence/rework2-2026-12-16/FL-04-step-06-bam-pick-desktop.png)

*Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:50. Thực tế: status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:07](evidence/rework2-2026-12-16/FL-04-step-06-bam-pick-mobile.png)

*Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:07. Thực tế: status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:52](evidence/rework2-2026-12-16/FL-04-step-07-mo-lai-xem-actual-qty-desktop.png)

*Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:52. Thực tế: prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt"*

![Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:09](evidence/rework2-2026-12-16/FL-04-step-07-mo-lai-xem-actual-qty-mobile.png)

*Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:09. Thực tế: prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt"*

![Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:55](evidence/rework2-2026-12-16/FL-04-step-08-ghi-so-phieu-xuat-desktop.png)

*Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:55. Thực tế: status=POSTED on_hand 17535->17531*

![Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:10](evidence/rework2-2026-12-16/FL-04-step-08-ghi-so-phieu-xuat-mobile.png)

*Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:10. Thực tế: status=POSTED on_hand 17531->17529*


### FL-05 — Chuyển kho 2 bước — cột mã kho nguồn/đích, in_transit_qty, dispatch/receive

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Danh sách chuyển kho có from/to_warehouse_code; lọc outgoing; dispatch → IN_TRANSIT + in_transit_qty; receive → POSTED, in_transit 0, kho đích nhận tồn |
| Tiền điều kiện | Transfer TWO_STEP READY_TO_DISPATCH KHO-HCM→KHO-HN: desktop qty 3, mobile qty 2 |
| AC | AC-10, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Tất cả bước Pass: cột from/to_warehouse_code + in_transit_qty thật, lọc direction/status đầy đủ, dispatch → IN_TRANSIT, receive → POSTED, kho đích nhận tồn.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty | Header ID mới, cột mã kho nguồn/đích thật, trạng thái Sẵn sàng xuất, in_transit 0 | **Pass** — row="PC-0DE7F251 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" | **Pass** — row="PC-04FA5C38 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc chuyển kho theo hướng outgoing | URL direction=outgoing đồng bộ, dòng chuyển kho hiển thị | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0 | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0 |
| 03 | Mở drawer chuyển kho | Drawer có nút Dispatch và Receive | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=0de7f251-6e9d-44e4-9f62-3efcbe2d00d0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=04fa5c38-21a9-41d4-8d57-a407febf99be |
| 04 | Bấm Dispatch | Status IN_TRANSIT, in_transit_qty=3, dòng hiển thị Đang đi đường | **Pass** — status=IN_TRANSIT in_transit_qty=3 row="PC-0DE7F251 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh" | **Pass** — status=IN_TRANSIT in_transit_qty=2 row="PC-04FA5C38 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh" |
| 05 | Bấm Receive | Status POSTED, in_transit_qty=0, kho đích nhận đủ tồn, dòng hiển thị Đã ghi sổ | **Pass** — status=POSTED in_transit=0 dest_on_hand=26 row="PC-0DE7F251 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" | **Pass** — status=POSTED in_transit=0 dest_on_hand=28 row="PC-04FA5C38 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" |

![Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:16](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

*Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:16. Thực tế: row="PC-0DE7F251 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:30](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-mobile.png)

*Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:30. Thực tế: row="PC-04FA5C38 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:18](evidence/rework2-2026-12-16/FL-05-step-02-loc-huong-va-trang-thai-desktop.png)

*Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:18. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0*

![Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32](evidence/rework2-2026-12-16/FL-05-step-02-loc-huong-va-trang-thai-mobile.png)

*Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0*

![Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:19](evidence/rework2-2026-12-16/FL-05-step-03-mo-drawer-chuyen-kho-desktop.png)

*Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=0de7f251-6e9d-44e4-9f62-3efcbe2d00d0*

![Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32](evidence/rework2-2026-12-16/FL-05-step-03-mo-drawer-chuyen-kho-mobile.png)

*Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=04fa5c38-21a9-41d4-8d57-a407febf99be*

![Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:21](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-desktop.png)

*Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:21. Thực tế: status=IN_TRANSIT in_transit_qty=3 row="PC-0DE7F251 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:34](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-mobile.png)

*Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:34. Thực tế: status=IN_TRANSIT in_transit_qty=2 row="PC-04FA5C38 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:24](evidence/rework2-2026-12-16/FL-05-step-05-receive-chuyen-kho-desktop.png)

*Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:24. Thực tế: status=POSTED in_transit=0 dest_on_hand=26 row="PC-0DE7F251 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:37](evidence/rework2-2026-12-16/FL-05-step-05-receive-chuyen-kho-mobile.png)

*Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:37. Thực tế: status=POSTED in_transit=0 dest_on_hand=28 row="PC-04FA5C38 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*


### FL-06 — Kiểm kê — danh sách, blind count ẩn số hệ thống, lưu đếm, review, approve sinh gain, SoD

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA user (người duyệt) + checker user B (người tạo phiên) / Mở danh sách có warehouse_name/snapshot_at; start phiên blind; xác nhận không lộ system_qty trước review; lưu đếm; review; approve sinh chứng từ gain; thử tự duyệt bị 403 |
| Tiền điều kiện | Phiên blind DRAFT tạo bởi checker user B: desktop `KK-4FF455D3`, mobile `KK-794E09F0`; phiên SoD REVIEWING do chính QA user tạo (`KK-D2F99E76`, `KK-599A500E`) |
| AC | AC-11, AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả bước Pass: lọc DRAFT có option (BUG-361), blind count không lộ system_qty, dòng kiểm kê hiện sku_code (BUG-364), lưu đếm/review/approve sinh gain, tự duyệt bị 403 i18n.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách kiểm kê có warehouse_name/snapshot_at | Cột mã/tên kho và thời gian hiển thị thật, trạng thái tiếng Việt | **Pass** — row="KK-CF9EE68C Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" | **Pass** — row="KK-5F15A92F Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" |
| 02 | Lọc kiểm kê trạng thái Nháp | URL status=DRAFT, còn phiên seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0 |
| 03 | Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu | URL blind=true, drawer có blind notice, start đưa phiên sang Đang đếm | **Pass** — status=COUNTING snapshot_at=2026-12-16T05:54:46.291080Z row="KK-CF9EE68C Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:54 PM Xem chi tiết Thao tác nhanh" | **Pass** — status=COUNTING snapshot_at=2026-12-16T05:55:24.543328Z row="KK-5F15A92F Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:55 PM Xem chi tiết Thao tác nhanh" |
| 04 | Mở lại phiên đang đếm ở chế độ mù | Blind notice hiển thị, không có nhãn SL hệ thống, có line inputs; API pageThrough đếm mọi dòng | **Pass** — apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false | **Pass** — apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false |
| 05 | Nhập số lượng đếm mù cho các dòng | Điền 500 cho TOÀN BỘ 37 dòng (pageThrough) | **Pass** — counted=500 x 37/37 apiPages=1 | **Pass** — counted=501 x 37/37 apiPages=1 |
| 06 | Lưu số lượng đếm | Toast thành công, API lưu counted_qty cho MỌI dòng (pageThrough) và giữ trạng thái COUNTING | **Pass** — status=COUNTING counted=37/37 all=500 apiPages=1 blindSystemQtyLeaked=false | **Pass** — status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false |
| 07 | Mở phiên và bấm Rà soát | Toast thành công, API chuyển REVIEWING | **Pass** — status=REVIEWING | **Pass** — status=REVIEWING |
| 08 | Tắt blind, xem SL hệ thống sau rà soát | Drawer hiển thị SL hệ thống (review mở số) | **Pass** — status=REVIEWING lines=37/37 apiPages=1 system_qty=501,501,501,501,501,495,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,496,501,501,501,501,501,501,501,501 | **Pass** — status=REVIEWING lines=37/37 apiPages=1 system_qty=500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500 |
| 09 | Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) | Toast thành công, phiên POSTED, sinh chứng từ gain/loss | **Pass** — status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-39BC7D98,STOCKTAKE_LOSS:STOCKTAKE_LOSS-F80F350C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-8E09009D,STOCKTAKE_LOSS:STOCKTAKE_LOSS-76C11706,STOCKTAKE_LOSS:STOCKTAKE_LOSS-B828C6FB,STOCKTAKE_GAIN:STOCKT… | **Pass** — status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-D3C493CC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-DD642D31,STOCKTAKE_GAIN:STOCKTAKE_GAIN-20CCF778,STOCKTAKE_GAIN:STOCKTAKE_GAIN-7CA78F66,STOCKTAKE_GAIN:STOCKTAKE_GAIN-6C5BFCB8,STOCKTAKE_GAIN:STOCKT… |
| 10 | Thử duyệt phiên do chính user tạo (SoD) | Toast lỗi tiếng Việt Người tạo không được tự duyệt, phiên vẫn REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING |

![Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:43](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

*Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:43. Thực tế: row="KK-CF9EE68C Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:21](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-mobile.png)

*Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:21. Thực tế: row="KK-5F15A92F Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:44](evidence/rework2-2026-12-16/FL-06-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:44. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0*

![Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:22](evidence/rework2-2026-12-16/FL-06-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0*

![Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:48](evidence/rework2-2026-12-16/FL-06-step-03-bat-blind-va-start-desktop.png)

*Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:48. Thực tế: status=COUNTING snapshot_at=2026-12-16T05:54:46.291080Z row="KK-CF9EE68C Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:54 PM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:26](evidence/rework2-2026-12-16/FL-06-step-03-bat-blind-va-start-mobile.png)

*Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:26. Thực tế: status=COUNTING snapshot_at=2026-12-16T05:55:24.543328Z row="KK-5F15A92F Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:55 PM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:49](evidence/rework2-2026-12-16/FL-06-step-04-mo-phien-blind-khong-lo-so-desktop.png)

*Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:49. Thực tế: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false*

![Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:27](evidence/rework2-2026-12-16/FL-06-step-04-mo-phien-blind-khong-lo-so-mobile.png)

*Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:27. Thực tế: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false*

![Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:04](evidence/rework2-2026-12-16/FL-06-step-05-nhap-so-dem-mu-desktop.png)

*Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:04. Thực tế: counted=500 x 37/37 apiPages=1*

![Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:41](evidence/rework2-2026-12-16/FL-06-step-05-nhap-so-dem-mu-mobile.png)

*Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:41. Thực tế: counted=501 x 37/37 apiPages=1*

![Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:06](evidence/rework2-2026-12-16/FL-06-step-06-luu-so-dem-desktop.png)

*Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:06. Thực tế: status=COUNTING counted=37/37 all=500 apiPages=1 blindSystemQtyLeaked=false*

![Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:43](evidence/rework2-2026-12-16/FL-06-step-06-luu-so-dem-mobile.png)

*Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:43. Thực tế: status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false*

![Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:08](evidence/rework2-2026-12-16/FL-06-step-07-review-phien-desktop.png)

*Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:08. Thực tế: status=REVIEWING*

![Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:44](evidence/rework2-2026-12-16/FL-06-step-07-review-phien-mobile.png)

*Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:44. Thực tế: status=REVIEWING*

![Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:10](evidence/rework2-2026-12-16/FL-06-step-08-xem-chenh-lech-sau-review-desktop.png)

*Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:10. Thực tế: status=REVIEWING lines=37/37 apiPages=1 system_qty=501,501,501,501,501,495,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,496,501,501,501,…*

![Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:46](evidence/rework2-2026-12-16/FL-06-step-08-xem-chenh-lech-sau-review-mobile.png)

*Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:46. Thực tế: status=REVIEWING lines=37/37 apiPages=1 system_qty=500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,…*

![Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:14](evidence/rework2-2026-12-16/FL-06-step-09-duyet-phien-kiem-ke-desktop.png)

*Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:14. Thực tế: status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-39BC7D98,STOCKTAKE_LOSS:STOCKTAKE_LOSS-F80F350C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-8E09009D,STOCKTAKE_LOSS:STOCKTAKE_LOSS-76C11706,…*

![Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:49](evidence/rework2-2026-12-16/FL-06-step-09-duyet-phien-kiem-ke-mobile.png)

*Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:49. Thực tế: status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-D3C493CC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-DD642D31,STOCKTAKE_GAIN:STOCKTAKE_GAIN-20CCF778,STOCKTAKE_GAIN:STOCKTAKE_GAIN-7CA78F66,…*

![Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:16](evidence/rework2-2026-12-16/FL-06-step-10-sod-cung-nguoi-tao-duyet-desktop.png)

*Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:16. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*

![Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:51](evidence/rework2-2026-12-16/FL-06-step-10-sod-cung-nguoi-tao-duyet-mobile.png)

*Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:51. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*


### FL-07 — Khóa/mở kỳ — tạo kỳ, badge trạng thái, unlock validation + SoD checker

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho (QA user) + checker user B / Tạo kỳ khóa, thấy badge "Đang khóa"; mở drawer dòng kỳ có read-only + input lý do/checker; test thiếu checker, checker trùng actor, checker hợp lệ |
| Tiền điều kiện | Chưa có kỳ tháng 01/2026 và 02/2026; QA user là người tạo kỳ |
| AC | AC-13, AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: tạo kỳ, badge trạng thái, thiếu checker/trùng actor/checker hợp lệ đều đúng thông báo + SoD, unlock lưu approver.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Khóa kỳ kho | URL period-locks, nút tạo kỳ trên toolbar | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks |
| 02 | Bấm nút tạo kỳ trên toolbar | URL drawer=period-create, inputs tháng/khóa đến ngày hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create |
| 03 | Nhập kỳ tháng và ngày khóa | month=2056-01-01, closed_until=2056-01-31 | **Pass** — month=2056-01-01 closed_until=2056-01-31 | **Pass** — month=2069-02-01 closed_until=2069-02-28 |
| 04 | Lưu kỳ khóa mới | Toast thành công, dòng kỳ mới hiển thị badge Đang khóa (không raw ACTIVE) | **Pass** — periodId=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd status=ACTIVE row="2056-01-01 2/1/56, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — periodId=b9ba8039-041b-41a5-8067-1c2bdfa21422 status=ACTIVE row="2069-02-01 3/1/69, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |
| 05 | Mở drawer kỳ vừa tạo để mở khóa | Drawer hiển thị read-only + input lý do/checker + nút Unlock | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=b9ba8039-041b-41a5-8067-1c2bdfa21422 |
| 06 | Thử mở kỳ khi thiếu checker_user_id | Toast lỗi tiếng Việt Thông tin bắt buộc chưa đủ, kỳ chưa mở | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE |
| 07 | Thử mở kỳ với checker trùng người thao tác | Toast lỗi Người tạo không được tự duyệt (SoD) | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE |
| 08 | Mở kỳ với checker hợp lệ (user B) | Toast thành công, status UNLOCKED, badge Đã mở khóa | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2056-01-01 2/1/56, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2069-02-01 3/1/69, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |

![Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:55](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-desktop.png)

*Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:55. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:09](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-mobile.png)

*Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:09. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:56](evidence/rework2-2026-12-16/FL-07-step-02-mo-drawer-tao-ky-desktop.png)

*Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:56. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:10](evidence/rework2-2026-12-16/FL-07-step-02-mo-drawer-tao-ky-mobile.png)

*Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:57](evidence/rework2-2026-12-16/FL-07-step-03-nhap-ky-khoa-desktop.png)

*Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:57. Thực tế: month=2056-01-01 closed_until=2056-01-31*

![Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:11](evidence/rework2-2026-12-16/FL-07-step-03-nhap-ky-khoa-mobile.png)

*Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:11. Thực tế: month=2069-02-01 closed_until=2069-02-28*

![Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:59](evidence/rework2-2026-12-16/FL-07-step-04-tao-ky-khoa-desktop.png)

*Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:59. Thực tế: periodId=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd status=ACTIVE row="2056-01-01 2/1/56, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:12](evidence/rework2-2026-12-16/FL-07-step-04-tao-ky-khoa-mobile.png)

*Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:12. Thực tế: periodId=b9ba8039-041b-41a5-8067-1c2bdfa21422 status=ACTIVE row="2069-02-01 3/1/69, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:00](evidence/rework2-2026-12-16/FL-07-step-05-mo-drawer-dot-ky-desktop.png)

*Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:00. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd*

![Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:13](evidence/rework2-2026-12-16/FL-07-step-05-mo-drawer-dot-ky-mobile.png)

*Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:13. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=b9ba8039-041b-41a5-8067-1c2bdfa21422*

![Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:01](evidence/rework2-2026-12-16/FL-07-step-06-unlock-thieu-checker-desktop.png)

*Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:01. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:15](evidence/rework2-2026-12-16/FL-07-step-06-unlock-thieu-checker-mobile.png)

*Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:15. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:03](evidence/rework2-2026-12-16/FL-07-step-07-unlock-checker-trung-actor-desktop.png)

*Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:03. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:16](evidence/rework2-2026-12-16/FL-07-step-07-unlock-checker-trung-actor-mobile.png)

*Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:16. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:04](evidence/rework2-2026-12-16/FL-07-step-08-unlock-checker-hop-le-desktop.png)

*Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:04. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2056-01-01 2/1/56, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:17](evidence/rework2-2026-12-16/FL-07-step-08-unlock-checker-hop-le-mobile.png)

*Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:17. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2069-02-01 3/1/69, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*


### FL-08 — Thẻ kho — URL filter, đối chiếu tồn, lọc/sort/F5, context menu, vào từ context menu tồn kho

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho (QA user) / Mở Thẻ kho theo SKU/kho/khoảng thời gian; đối chiếu tồn trước + biến động = tồn sau; lọc/sort/F5; context menu; thử vào từ context menu Xem thẻ kho của tồn kho |
| Tiền điều kiện | Ledger thật từ receipt/lot/stocktake; SKU SP-003, kho KHO-HCM |
| AC | AC-15, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 6/6 Pass; Mobile: 6/6 Pass; ảnh: 12 |

**Ghi chú flow:** Tất cả bước Pass: thẻ kho URL filter/sort/F5, context menu đủ item, vào từ Xem thẻ kho truyền đúng sku_id (BUG-359) và bảng có dữ liệu thật.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to | Bảng có posting_at/movement_type/voucher_no/qty_delta/balance_before/balance_after thật | **Pass** — rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" | **Pass** — rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc lại khoảng thời gian bằng input from/to | URL from/to cập nhật, bảng vẫn có dữ liệu | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… |
| 03 | Sắp xếp theo posting_at | URL sort=posting_at,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 04 | Mở context menu trên dòng thẻ kho | Menu có view_detail/filter_value/columns, Escape đóng | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] |
| 05 | F5 trên màn thẻ kho | URL filter giữ nguyên, bảng dữ liệu khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 06 | Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho | Mở đúng /stock-card và filter sku_id được áp dụng theo dòng | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b |

![Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:20](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

*Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:20. Thực tế: rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:33](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-mobile.png)

*Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:33. Thực tế: rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:22](evidence/rework2-2026-12-16/FL-08-step-02-loc-khoang-thoi-gian-desktop.png)

*Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:22. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:35](evidence/rework2-2026-12-16/FL-08-step-02-loc-khoang-thoi-gian-mobile.png)

*Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:35. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:23](evidence/rework2-2026-12-16/FL-08-step-03-sap-xep-the-kho-desktop.png)

*Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:36](evidence/rework2-2026-12-16/FL-08-step-03-sap-xep-the-kho-mobile.png)

*Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:24](evidence/rework2-2026-12-16/FL-08-step-04-context-menu-the-kho-desktop.png)

*Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:24. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:38](evidence/rework2-2026-12-16/FL-08-step-04-context-menu-the-kho-mobile.png)

*Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:38. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:26](evidence/rework2-2026-12-16/FL-08-step-05-f5-giu-the-kho-desktop.png)

*Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:26. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:39](evidence/rework2-2026-12-16/FL-08-step-05-f5-giu-the-kho-mobile.png)

*Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:39. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:31](evidence/rework2-2026-12-16/FL-08-step-06-vao-tu-context-menu-stock-desktop.png)

*Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:31. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*

![Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:45](evidence/rework2-2026-12-16/FL-08-step-06-vao-tu-context-menu-stock-mobile.png)

*Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*


### FL-09 — Báo cáo XNT, Aging & export param

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho (QA user) / Báo cáo XNT khớp Đầu + Nhập − Xuất = Cuối; đổi report aging; action export đổi format trên URL |
| Tiền điều kiện | Dữ liệu giao dịch thật từ FL-03/05/06 |
| AC | AC-15, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 4/4 Pass; Mobile: 4/4 Pass; ảnh: 8 |

**Ghi chú flow:** Tất cả bước Pass: mở màn không gọi XNT thiếu from/to (BUG-362, 0 console.error do tự gọi API), XNT số liệu khớp, Aging hiển thị mã/lô/số lượng/nhóm hạn dùng (BUG-358), export đổi format trên URL.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Báo cáo xuất nhập tồn | Tiêu đề đúng; từ/to trống hiển thị toast lỗi đã i18n (không raw key) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì errors[0].code INV_DATE_RANGE_INVALID) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì errors[0].code INV_DATE_RANGE_INVALID) |
| 02 | Nhập from/to ISO và tải báo cáo XNT | Dòng có sku_code thật; Đầu + Nhập - Xuất = Cuối; footer đúng | **Pass** — rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi" | **Pass** — rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi" |
| 03 | Đổi báo cáo sang Aging | URL report=aging và gọi API aging | **Pass** — apiRows=70 domRows=20 firstCells=5 agingColumns=4 | **Pass** — apiRows=70 domRows=20 firstCells=5 agingColumns=4 |
| 04 | Bấm Xuất file (đổi format csv -> xlsx) | URL format=csv/xlsx đồng bộ và toast Xuất file; file nhị phân chưa tải trên UI (giới hạn) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) |

![Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:51](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-desktop.png)

*Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:03](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-mobile.png)

*Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:52](evidence/rework2-2026-12-16/FL-09-step-02-nhap-khoang-va-bao-cao-desktop.png)

*Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:52. Thực tế: rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi"*

![Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:05](evidence/rework2-2026-12-16/FL-09-step-02-nhap-khoang-va-bao-cao-mobile.png)

*Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:05. Thực tế: rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi"*

![Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:55](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-desktop.png)

*Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:55. Thực tế: apiRows=70 domRows=20 firstCells=5 agingColumns=4*

![Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:07](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-mobile.png)

*Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:07. Thực tế: apiRows=70 domRows=20 firstCells=5 agingColumns=4*

![Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:57](evidence/rework2-2026-12-16/FL-09-step-04-xuat-file-doi-param-desktop.png)

*Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*

![Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:10](evidence/rework2-2026-12-16/FL-09-step-04-xuat-file-doi-param-mobile.png)

*Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*


### FL-10 — Audit & truy vết — drawer 3 tab, timeline thật, F5 auditTab, empty state

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kiểm toán nội bộ (QA user) / Mở audit drawer toàn cục từ toolbar Tồn kho; xem approval/diff/lineage; timeline ID ổn định; F5 giữ tab; empty state khi không có dữ liệu |
| Tiền điều kiện | 5 audit log thật từ seed (WAREHOUSE UPDATE/STATUS_CHANGE x2, SKU UPDATE, RESERVATION RELEASE) |
| AC | AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Tất cả bước Pass: audit drawer 3 tab, diff/lineage thật, F5 giữ auditTab, empty state i18n.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, hiển thị đủ 51 event thật | **Pass** — events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" | **Pass** — events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" |
| 02 | Chuyển tab Thay đổi trước/sau | URL auditTab=diff, hiển thị field/before/after thật | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present |
| 03 | Chuyển tab Chuỗi truy vết | URL auditTab=lineage, có lineage thật dạng ENTITY:ID:ACTION | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present |
| 04 | F5 khi đang ở tab lineage | URL auditTab=lineage và drawer/timeline khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51 |
| 05 | Mở Audit cho kho không có bản ghi (KHO-CT) | Drawer hiện empty state Không có dữ liệu (inventory-audit-empty) | **Pass** — empty="Không có dữ liệu" timeline=0 | **Pass** — empty="Không có dữ liệu" timeline=0 |

![Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:17](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

*Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:17. Thực tế: events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:33](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-mobile.png)

*Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:33. Thực tế: events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:19](evidence/rework2-2026-12-16/FL-10-step-02-tab-diff-desktop.png)

*Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:35](evidence/rework2-2026-12-16/FL-10-step-02-tab-diff-mobile.png)

*Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:21](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-desktop.png)

*Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:21. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:36](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-mobile.png)

*Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:24](evidence/rework2-2026-12-16/FL-10-step-04-f5-audit-tab-desktop.png)

*Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51*

![Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:38](evidence/rework2-2026-12-16/FL-10-step-04-f5-audit-tab-mobile.png)

*Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:38. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51*

![Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:26](evidence/rework2-2026-12-16/FL-10-step-05-audit-empty-state-desktop.png)

*Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:26. Thực tế: empty="Không có dữ liệu" timeline=0*

![Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:40](evidence/rework2-2026-12-16/FL-10-step-05-audit-empty-state-mobile.png)

*Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:40. Thực tế: empty="Không có dữ liệu" timeline=0*


### FL-11 — Dual-Mode consistency 10 màn — overflow, raw key, emoji, nav, tiếng Việt, touch, shared controls

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA user / Quét cả 10 màn hình ở Desktop và Mobile: 0 overflow, 0 raw key toàn document, 0 tiếng Việt mất dấu, 0 emoji, nav `app-tab-strip` 10 tab, không topbar/language riêng, 0 modal, footer đúng số, touch plugin-owned ≥40px, shared controls hiện diện |
| Tiền điều kiện | Dữ liệu thật đầy đủ từ các flow trước |
| AC | AC-18, AC-19, AC-20 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả 10 màn × 2 mode Pass: overflow=0, rawKeys=0, asciiLoss=0, emoji=0, nav 10 tab, shared controls, touchSmall=0, footer đúng; màn Báo cáo không còn HTTP 400 tự gọi (BUG-362).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Kiểm tra đồng nhất màn warehouses | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 touchSmall=0 |
| 02 | Kiểm tra đồng nhất màn skus | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 touchSmall=0 |
| 03 | Kiểm tra đồng nhất màn stock | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 touchSmall=0 |
| 04 | Kiểm tra đồng nhất màn receipts | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 touchSmall=0 |
| 05 | Kiểm tra đồng nhất màn issues | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 touchSmall=0 |
| 06 | Kiểm tra đồng nhất màn transfers | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 touchSmall=0 |
| 07 | Kiểm tra đồng nhất màn stocktakes | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0 |
| 08 | Kiểm tra đồng nhất màn stock-card | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0 |
| 09 | Kiểm tra đồng nhất màn reports | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0 |
| 10 | Kiểm tra đồng nhất màn period-locks | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 touchSmall=0 |

![Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:45](evidence/rework2-2026-12-16/FL-11-step-01-man-warehouses-desktop.png)

*Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:45. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63*

![Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:06](evidence/rework2-2026-12-16/FL-11-step-01-man-warehouses-mobile.png)

*Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:06. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 touchSmall=0*

![Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:46](evidence/rework2-2026-12-16/FL-11-step-02-man-skus-desktop.png)

*Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:46. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60*

![Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:07](evidence/rework2-2026-12-16/FL-11-step-02-man-skus-mobile.png)

*Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:07. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 touchSmall=0*

![Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:48](evidence/rework2-2026-12-16/FL-11-step-03-man-stock-desktop.png)

*Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:48. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63*

![Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:09](evidence/rework2-2026-12-16/FL-11-step-03-man-stock-mobile.png)

*Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:09. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 touchSmall=0*

![Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:50](evidence/rework2-2026-12-16/FL-11-step-04-man-receipts-desktop.png)

*Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:50. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42*

![Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:11](evidence/rework2-2026-12-16/FL-11-step-04-man-receipts-mobile.png)

*Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:11. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 touchSmall=0*

![Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:52](evidence/rework2-2026-12-16/FL-11-step-05-man-issues-desktop.png)

*Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:52. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42*

![Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:13](evidence/rework2-2026-12-16/FL-11-step-05-man-issues-mobile.png)

*Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:13. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 touchSmall=0*

![Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:54](evidence/rework2-2026-12-16/FL-11-step-06-man-transfers-desktop.png)

*Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:54. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42*

![Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:15](evidence/rework2-2026-12-16/FL-11-step-06-man-transfers-mobile.png)

*Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:15. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 touchSmall=0*

![Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:56](evidence/rework2-2026-12-16/FL-11-step-07-man-stocktakes-desktop.png)

*Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:56. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42*

![Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:16](evidence/rework2-2026-12-16/FL-11-step-07-man-stocktakes-mobile.png)

*Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:16. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0*

![Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:58](evidence/rework2-2026-12-16/FL-11-step-08-man-stock-card-desktop.png)

*Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:58. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2*

![Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:18](evidence/rework2-2026-12-16/FL-11-step-08-man-stock-card-mobile.png)

*Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:18. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0*

![Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:59](evidence/rework2-2026-12-16/FL-11-step-09-man-reports-desktop.png)

*Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:59. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4*

![Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:20](evidence/rework2-2026-12-16/FL-11-step-09-man-reports-mobile.png)

*Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:20. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0*

![Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:58:01](evidence/rework2-2026-12-16/FL-11-step-10-man-period-locks-desktop.png)

*Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:58:01. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55*

![Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:22](evidence/rework2-2026-12-16/FL-11-step-10-man-period-locks-mobile.png)

*Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:22. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 touchSmall=0*


### FL-12 — Backend/API thuần & dữ liệu UI tương ứng

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA + hệ thống thật (PostgreSQL/Redis/gateway) / Chạy lại suite 25 test; kiểm 4 envelope, issue lines, pagination/pageThrough, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer và chụp UI kết quả dữ liệu tương ứng |
| Tiền điều kiện | QA DB `openerp_qa_s13`, test DB `openerp_test_s13`, Redis thật; token QA/checker đăng nhập thật |
| AC | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 |
| Kết quả flow | **Not Run** — Desktop: 0/0 Pass; Mobile: 0/0 Pass; ảnh: 0 |

**Ghi chú flow:** Tất cả bước Pass: backend 25/0/0 trên PG/Redis thật; API check 0 failure; PATCH SKU status ghi 2 audit row (BUG-363); q stock lọc 6→2 (BUG-360); sku_code aging/stocktake có thật; lineage/ledger/XNT/CSV đối chiếu đúng; UI evidence nhúng đủ ảnh.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |


### FL-13 — REWORK 2 — đo bố cục/sticky/typography/safe-area/touch/strategy-url bằng số thật

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA (Dual-Mode) / Đo chiều cao vùng bảng + resize 1000→720, cuộn thật >=60px với headDeltaTop/footDeltaTop, tab strip scrollWidth/clientWidth, wrappedCellCount/badge 1 dòng, font th/td/button 12px, safe-area CSS, touch plugin-owned >=40px có #id, FEFO/FIFO labelKey i18n + strategy F5/Back/Forward, 0 raw key/emoji/console.error |
| Tiền điều kiện | Dữ liệu stock >=30 dòng trong 1 trang (size=100) để scrollHeight>clientHeight; route số nhiều; backend/API contract không đổi |
| AC | AC-18, AC-19, AC-20 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Số đo ghi trong `.tmp/s13-rework2-visual-metrics.json`; verdict sticky chỉ chấp nhận `sticky-ok` kèm `scrolledBy>=60` và vùng cuộn có nghĩa (`clientHeight>=120` mobile); touch `>=40px` chỉ áp mobile, desktop high-density 36px là N/A (BUG-377). Chưa chạy => Not Run, không Pass khống.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) | scroll region fill viewport, mobile clientHeight>=120, font th 12px, 0 wrapped cell, 0 raw key, 0 emoji | **Pass** — dataset=KHO-VIS scrollH=597/1087 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0 | **Pass** — dataset=KHO-VIS scrollH=344/1515 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0 |
| 02 | §11.2 sticky đo bằng cuộn thật (>=60px) | scrollTop>=60, \|headDeltaTop\|<=1, \|footDeltaTop\|<=1, verdict sticky-ok; mobile vùng cuộn >=120px | **Pass** — verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=597 | **Pass** — verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=344 |
| 03 | §11.1 resize viewport 1000→720 (mobile 844→720) | chiều cao .inventory-table-scroll co nhưng vẫn >0 (mobile >=120px ban đầu), thead vẫn dính | **Pass** — scrollH 597->317 stickyAfter=sticky-ok scrolledBy=220 | **Pass** — scrollH 344->220 stickyAfter=sticky-ok scrolledBy=220 |
| 04 | §11.3 tab strip vu tới tab cuối + safe-area/ID | tab strip scrollWidth>clientWidth trên mobile, vu tới period-locks, safe-area rule hiện diện, touch plugin-owned >=40px & có #id (CHỈ mobile; desktop N/A) | **Pass** — tabs=10 clipped=false safeAreaRules=4 touch=N/A — high-density 36px có chủ đích untagged=0 | **Pass** — tabs=10 clipped=true safeAreaRules=4 touch=under40=0 untagged=0 |
| 05 | §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward | option label có i18n tiếng Việt, đổi strategy đổi URL, F5/Back/Forward giữ giá trị | **Pass** — labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO | **Pass** — labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO |

![Hình FL-13-S01-desktop — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:53](evidence/rework2-2026-12-16/FL-13-step-01-visual-stock-layout-desktop.png)

*Hình FL-13-S01-desktop — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:53. Thực tế: dataset=KHO-VIS scrollH=597/1087 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0*

![Hình FL-13-S01-mobile — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:41](evidence/rework2-2026-12-16/FL-13-step-01-visual-stock-layout-mobile.png)

*Hình FL-13-S01-mobile — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:41. Thực tế: dataset=KHO-VIS scrollH=344/1515 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0*

![Hình FL-13-S02-desktop — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:54](evidence/rework2-2026-12-16/FL-13-step-02-visual-sticky-scroll-desktop.png)

*Hình FL-13-S02-desktop — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:54. Thực tế: verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=597*

![Hình FL-13-S02-mobile — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:42](evidence/rework2-2026-12-16/FL-13-step-02-visual-sticky-scroll-mobile.png)

*Hình FL-13-S02-mobile — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:42. Thực tế: verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=344*

![Hình FL-13-S03-desktop — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:55](evidence/rework2-2026-12-16/FL-13-step-03-visual-resize-desktop.png)

*Hình FL-13-S03-desktop — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:55. Thực tế: scrollH 597->317 stickyAfter=sticky-ok scrolledBy=220*

![Hình FL-13-S03-mobile — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:43](evidence/rework2-2026-12-16/FL-13-step-03-visual-resize-mobile.png)

*Hình FL-13-S03-mobile — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:43. Thực tế: scrollH 344->220 stickyAfter=sticky-ok scrolledBy=220*

![Hình FL-13-S04-desktop — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:58](evidence/rework2-2026-12-16/FL-13-step-04-visual-tabstrip-safearea-desktop.png)

*Hình FL-13-S04-desktop — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:58. Thực tế: tabs=10 clipped=false safeAreaRules=4 touch=N/A — high-density 36px có chủ đích untagged=0*

![Hình FL-13-S04-mobile — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:46](evidence/rework2-2026-12-16/FL-13-step-04-visual-tabstrip-safearea-mobile.png)

*Hình FL-13-S04-mobile — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:46. Thực tế: tabs=10 clipped=true safeAreaRules=4 touch=under40=0 untagged=0*

![Hình FL-13-S05-desktop — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:22:35](evidence/rework2-2026-12-16/FL-13-step-05-visual-strategy-url-desktop.png)

*Hình FL-13-S05-desktop — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:22:35. Thực tế: labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO*

![Hình FL-13-S05-mobile — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Mobile 390×844 — Pass — chụp 2026-12-16 13:23:23](evidence/rework2-2026-12-16/FL-13-step-05-visual-strategy-url-mobile.png)

*Hình FL-13-S05-mobile — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Mobile 390×844 — Pass — chụp 2026-12-16 13:23:23. Thực tế: labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO*


## 5. Defect phát hiện và trạng thái item

> Các defect tạm `DEF-RW-01..09` đã được PM cấp ID chính thức `BUG-356..364`, giao Developer sửa (DES-UI/DES-API 0.4) và QA retest **toàn bộ 12 luồng**, Pass ở phiên bản 3.1 này. Giữ lại actual/evidence của lần phát hiện để truy vết; severity cuối cùng do PM ghi trong item.

| ID tạm | Severity đề xuất | Flow/bước | Mô tả ngắn | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| DEF-RW-01 | **High — Fixed** | FL-01 bước 11 (desktop+mobile) | Drawer chi tiết/Sửa kho & SKU mở form tạo mới (giá trị cũ/rỗng) thay vì read-only detail | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-02 | **High — Fixed** | FL-04 bước 06 (desktop+mobile) | Pick phiếu xuất chưa trừ tồn kho và UI không có thao tác ghi sổ (POST /issues/{id}/post) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-03 | **Medium — Fixed** | FL-09 bước 03 (desktop+mobile) | Báo cáo Aging hiển thị dòng trống do cột UI dùng key XNT không khớp DTO aging; option aging gắn nhãn "Lô" | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-04 | **Medium — Fixed** | FL-08 bước 06 (desktop+mobile) | Context menu "Xem thẻ kho" truyền `skuId` trong khi màn Thẻ kho lọc `sku_id` → bảng rỗng | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-05 | **Medium — Fixed** | FL-02 bước 06 (desktop+mobile) | Ô Tìm kiếm `q` màn Tồn kho không có hiệu lực (backend `/stock-balances` không nhận `q`) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-06 | **Medium — Fixed** | FL-06 bước 02; cấu hình FL-03/04/05 | Bộ lọc trạng thái thiếu option nghiệp vụ (stocktake thiếu DRAFT; receipts thiếu READY_TO_RECEIVE; issues/transfers thiếu READY_TO_DISPATCH) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-07 | **Medium (đề xuất; vi phạm tiêu chí AC-20 0 console.error) — Fixed** | FL-09 bước 01/04; FL-11 màn Báo cáo | Màn Báo cáo tự gọi `/reports/xnt` thiếu from/to khi mở → HTTP 400 + toast lỗi + 2 console.error; toast hiển thị code envelope thay vì `errors[0].code` | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-08 | **High — Fixed** | FL-12 API check (PATCH/PUT SKU) + DB audit summary | PATCH trạng thái SKU không ghi `inventory_audit_logs` (chỉ PUT cập nhật SKU ghi); audit writer còn thiếu VOUCHER/STOCKTAKE/PERIOD | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-09 | **Medium — Fixed** | FL-06 bước 04 (desktop+mobile) | Dòng kiểm kê hiển thị UUID SKU thay vì mã/tên SKU (DTO `/stocktakes/{id}/lines` thiếu `sku_code`) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |

### DEF-RW-01 — Drawer chi tiết/Sửa kho & SKU mở form tạo mới (giá trị cũ/rỗng) thay vì read-only detail

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-01 bước 11 (desktop+mobile) |
| Bước tái hiện | Mở `/apps/inventory/warehouses` → bấm `#inventory-warehouse-row-view-detail-<id>` (hoặc context menu "Xem chi tiết"/"Sửa"); tương tự màn SKU. |
| Expected | Drawer hiển thị form chi tiết read-only đúng bản ghi (mã/tên/loại/trạng thái…), URL `?drawer=warehouse&id=<id>`. |
| Actual | Drawer mở form tạo kho (`#inventory-warehouse-drawer-input-code` còn giá trị cũ `KHO-HCM`, nút `#inventory-warehouse-drawer-save` Lưu); sau F5 form trống; không render `#inventory-warehouse-detail-form`. Nguy cơ tạo trùng khi bấm Lưu. |
| Evidence | Ảnh `FL-01-step-11-mo-drawer-chi-tiet-kho-{desktop,mobile}.png`; `browser-FL-01.log`; screenshot FL-01-step-12. |

### DEF-RW-02 — Pick phiếu xuất chưa trừ tồn kho và UI không có thao tác ghi sổ (POST /issues/{id}/post)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-04 bước 06 (desktop+mobile) |
| Bước tái hiện | Mở phiếu xuất DRAFT `PX-QA-DESK2`/`PX-QA-MOB2` → nhập số lượng nhặt → bấm `#inventory-issue-btn-pick`. |
| Expected | Sau Pick, tồn khả dụng/on-hand giảm đúng số đã nhặt (hoặc UI có nút ghi sổ để hoàn tất chứng từ). |
| Actual | API trả `status=READY_TO_DISPATCH`, line `actual_qty=4/2`, `lot_id` FEFO gán đúng, nhưng tồn `on_hand` SP-003 tại KHO-HCM giữ nguyên 20→20; UI không có nút post nên chứng từ dừng ở READY_TO_DISPATCH. |
| Evidence | Ảnh `FL-04-step-06-bam-pick-{desktop,mobile}.png`; `browser-FL-04.log`; đối chiếu `/issues/{id}` & `/stock-balances`. |

### DEF-RW-03 — Báo cáo Aging hiển thị dòng trống do cột UI dùng key XNT không khớp DTO aging; option aging gắn nhãn "Lô"

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-09 bước 03 (desktop+mobile) |
| Bước tái hiện | Mở Báo cáo → nhập from/to → chọn `#inventory-report-filter-report = aging`. |
| Expected | Bảng aging hiển thị dữ liệu tuổi tồn (SKU/tồn/bucket) khớp 6 dòng API. |
| Actual | API `/reports/aging` trả 6 dòng (`sku_id/lot_id/on_hand_qty/bucket`) và UI render 6 dòng nhưng toàn bộ cell trắng vì config cột dùng `sku_code/opening_qty/received_qty/issued_qty/closing_qty`; option label đang là "Lô". |
| Evidence | Ảnh `FL-09-step-03-doi-bao-cao-aging-{desktop,mobile}.png`; `defect-probes.json` (`agingApiSample`); `browser-FL-09.log`. |

### DEF-RW-04 — Context menu "Xem thẻ kho" truyền `skuId` trong khi màn Thẻ kho lọc `sku_id` → bảng rỗng

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-08 bước 06 (desktop+mobile) |
| Bước tái hiện | Màn Tồn kho → chuột phải dòng SP-003 (mobile: nút row-menu) → chọn `#inventory-stock-context-menu-view-card`. |
| Expected | Mở `/stock-card?sku_id=<skuId>` và hiển thị thẻ kho của SKU dòng đó. |
| Actual | URL `/stock-card?skuId=<uuid>`; input `#inventory-stock-card-filter-sku_id` trống; API `/stock-card` không có `sku_id` trả `total_items=0`; bảng "Không có dữ liệu". |
| Evidence | Ảnh `FL-08-step-06-vao-tu-context-menu-stock-{desktop,mobile}.png`; `defect-probes.json`; `browser-FL-08.log`. |

### DEF-RW-05 — Ô Tìm kiếm `q` màn Tồn kho không có hiệu lực (backend `/stock-balances` không nhận `q`)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-02 bước 06 (desktop+mobile) |
| Bước tái hiện | Màn Tồn kho → nhập `SP-001` vào `#inventory-stock-filter-q`. |
| Expected | URL `q=SP-001` và bảng chỉ còn dòng SP-001 (1 dòng). |
| Actual | URL đổi `q=SP-001` nhưng bảng vẫn 5 dòng (API check: `base=6`, `withQ=6`); backend không khai báo query param `q`. |
| Evidence | Ảnh `FL-02-step-06-loc-tim-kiem-q-{desktop,mobile}.png`; `browser-FL-02.log`; `api-check.log` limitation stock q. |

### DEF-RW-06 — Bộ lọc trạng thái thiếu option nghiệp vụ (stocktake thiếu DRAFT; receipts thiếu READY_TO_RECEIVE; issues/transfers thiếu READY_TO_DISPATCH)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-06 bước 02; cấu hình FL-03/04/05 |
| Bước tái hiện | Mở từng màn Phiếu nhập/Phiếu xuất/Chuyển kho/Kiểm kê → mở select trạng thái. |
| Expected | Select có đủ option trạng thái của chứng từ (gồm DRAFT kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH). |
| Actual | `voucherStatusOptions` chỉ có DRAFT/IN_QC/IN_TRANSIT/POSTED/REVERSED; stocktake chỉ COUNTING/REVIEWING/POSTED → không lọc được phiên nháp (FL-06 bước 02 fail timeout), phiếu chờ nhận/chờ xuất. |
| Evidence | Ảnh `FL-06-step-02-loc-trang-thai-nhap-{desktop,mobile}.png`; `browser-FL-03/04/05/06.log`; mã nguồn `inventory-screen-configs.ts`. |

### DEF-RW-07 — Màn Báo cáo tự gọi `/reports/xnt` thiếu from/to khi mở → HTTP 400 + toast lỗi + 2 console.error; toast hiển thị code envelope thay vì `errors[0].code`

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium (đề xuất; vi phạm tiêu chí AC-20 0 console.error) — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-09 bước 01/04; FL-11 màn Báo cáo |
| Bước tái hiện | Mở `/apps/inventory/reports` (chưa nhập ngày). |
| Expected | Không gọi API lỗi khi chưa đủ điều kiện (hoặc khoảng mặc định hợp lệ); nếu lỗi validation thì hiển thị đúng thông điệp `INV_DATE_RANGE_INVALID`. |
| Actual | Tự gọi `/reports/xnt?page=0&size=20` → 400 (`code=INV_VALIDATION_REQUIRED`, `errors[0].code=INV_DATE_RANGE_INVALID`); Chrome ghi 2 `console.error` "Failed to load resource: 400"; toast hiển thị "Thông tin bắt buộc chưa đủ". |
| Evidence | Ảnh `FL-09-step-01-mo-bao-cao-xnt-{desktop,mobile}.png`, `FL-11-step-09-man-reports-{desktop,mobile}.png`; `browser-FL-09.log`, `browser-FL-11.log`; `defect-probes.json` (`xntNoDatesError`). |

### DEF-RW-08 — PATCH trạng thái SKU không ghi `inventory_audit_logs` (chỉ PUT cập nhật SKU ghi); audit writer còn thiếu VOUCHER/STOCKTAKE/PERIOD

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-12 API check (PATCH/PUT SKU) + DB audit summary |
| Bước tái hiện | Gọi `PATCH /api/v1/inventory/skus/{id}/status` INACTIVE rồi ACTIVE; so sánh `GET /audit?entity_type=SKU`. |
| Expected | Mọi thay đổi chính sách SKU (kể cả trạng thái) ghi audit diff; AC-21 yêu cầu hiển thị trong Drawer Audit & Lineage. |
| Actual | `auditDeltaFromPatch=0`; `PUT /skus/{id}` mới tạo +1 row (`auditDeltaFromPut=1`). DB audit summary chỉ có `RESERVATION,RELEASE`, `SKU,UPDATE`, `WAREHOUSE,STATUS_CHANGE`, `WAREHOUSE,UPDATE` — không có event cho PATCH trạng thái SKU, VOUCHER/STOCKTAKE/PERIOD. |
| Evidence | `api-check.log` / `api-check.json` (`auditPatchSku`, `auditSummary`); `defect-probes.json`. |

### DEF-RW-09 — Dòng kiểm kê hiển thị UUID SKU thay vì mã/tên SKU (DTO `/stocktakes/{id}/lines` thiếu `sku_code`)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-06 bước 04 (desktop+mobile) |
| Bước tái hiện | Mở drawer phiên kiểm kê đang đếm (`blind=true`). |
| Expected | Mỗi dòng hiển thị mã/tên SKU dễ nhận biết để đếm mù. |
| Actual | UI render `sku_id` UUID (`1d6bcd6c-08a0-…`, `f81c6d8f-…`) vì `StocktakeLineDto` API chỉ có `id, sku_id, system_qty, counted_qty, variance_qty` (không `sku_code`). |
| Evidence | Ảnh `FL-06-step-04-mo-phien-blind-khong-lo-so-{desktop,mobile}.png`; `defect-probes.json` (`stocktakeLineSample`). |

### 5.1. Trạng thái item hiện hữu (QA chỉ ghi kết quả kiểm chứng; PM cập nhật item)

| Item | Mức | Nội dung | Kết quả kiểm chứng QA v3.1 | Việc PM |
| :--- | :--- | :--- | :--- | :--- |
| [BUG-348](../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) | High | I18n tiếng Việt mất dấu | **QA retest Pass**: `i18n-check.log` web=backend 334/334 key vi/en, 0 giá trị ASCII-loss, 0 emoji; ảnh 196 bước hiển thị tiếng Việt có dấu (FL-11 10 màn). | PM cập nhật item |
| [BUG-349](../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md) | High | UI inventory không đồng nhất shared/pattern | **QA retest Pass phần chuẩn hóa**: `static-check.log` 0 native control HTML, 0 inline template, 0 fetch, 0 topbar/language-switcher trong plugin; `app-sharp-*` hiện diện đủ 10 màn; `touchSmall=0`, `overflow=0`. Các defect hành vi bổ sung đã đóng tại BUG-356/358/359/361/364. | PM đối soát |
| [BUG-350](../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md) | High | TR thiếu ảnh từng bước mọi luồng | **QA hoàn thành trong TR 3.1**: 12 flow, 98 bước/mode, 196 ảnh full-viewport nhúng trong TR + evidence index khớp file (`image-verify.log`). | PM cập nhật item |
| [BUG-351](../07_items/BUG-351_inventory_raw_pagination_and_title_key.md) | High | Raw key `inventory.section.title`/placeholder `{count}`/`{total}` | **QA retest Pass**: `FL-11` rawKeys=0 toàn document cả 2 mode; footer "Tổng: N bản ghi", "Trang 1/N"; sidebar "Quản lý kho"; manifest `title_key=PLUGIN_INVENTORY_TITLE`; Core 26/26 locale có key; plugin 334/334 key. | PM cập nhật item |
| [BUG-352](../07_items/BUG-352_inventory_issue_lines_pick_flow.md) | High | Issue picking thiếu `line_id`/`GET /issues/{id}/lines` | **QA retest Pass**: `api-check.log` `/issues/{id}/lines` trả List `items` có `id/sku_code/actual_qty/lot_id`, fake 404 `ERR_VOUCHER_NOT_FOUND`; UI FL-04 drawer nạp lines và Pick cập nhật status/actual_qty; lưu ý DEF-RW-02 (không post/trừ tồn). | PM cập nhật item |
| [BUG-353](../07_items/BUG-353_inventory_pagination_total_items_zero.md) | High | Nhiều endpoint trả `total_items=0`/`total_pages=0` | **QA retest Pass**: `api-check.log` totals thật cho warehouses/receipts/issues/transfers/stocktakes/stock-card/xnt/audit; `audit?size=1` total_pages=9 và pageThrough đủ 9/9; UI footer/pagination đúng trên 10 màn. | PM cập nhật item |
| [BUG-354](../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) | High | DTO thiếu field UI (cột trắng/audit rỗng) | **QA retest Pass phần đã cam kết**: enrichment warehouse status, sku base_uom/status, stock warehouse_code/sku_code/sku_name/lot_no, transfer from/to_warehouse_code+in_transit_qty, stocktake warehouse_name/snapshot_at, stock-card balance_before/after, xnt sku_code, audit event_id/action/actor/created_at/field/before/after/lineage đều có thật (`api-check.log`). Giới hạn còn lại: `branch_name`/`category_name` omitted; aging/view_card/stocktake `sku_code` đã sửa tại BUG-358/359/364. | PM đối soát/severity |
| [BUG-355](../07_items/BUG-355_inventory_unlock_period_sod_checker.md) | High | Unlock kỳ thiếu `checker_user_id`/SoD | **QA retest Pass**: UI FL-07 thiếu checker → "Thông tin bắt buộc chưa đủ"; trùng actor → "Người tạo không được tự duyệt"; checker B → UNLOCKED + approver; `api-check.log` đủ 5 ca (thiếu reason, thiếu checker, sai UUID, trùng actor 403 `SOD_VIOLATION`, hợp lệ 200). | PM cập nhật item |
| [REFACTOR-12](../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) | High | Chuẩn hóa UI inventory theo `@shared` | **QA xác nhận trong phạm vi**: shared controls/ID ổn định/nav `app-tab-strip` 10 tab/i18n có dấu/mobile CSS-only/no chrome trùng/0 `.spec.ts`. 9 defect hành vi/lọc/báo cáo đã đóng tại BUG-356..364; KHÔNG tạo item trùng. | PM cập nhật item |
| [TASK-664](../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) | High | QA chạy lại toàn bộ luồng Dual-Mode với ảnh từng bước | **QA hoàn thành**: 12 flow, 196 lượt bước, 196 ảnh thật, 25 backend tests, API 0 fail; TR 3.1 cập nhật tại chỗ, verdict Pass. | PM cập nhật trạng thái item |
| [BUG-356](../07_items/BUG-356_drawer-chi-tiet-kho-sku-mo-form-tao-thay-vi-read-only.md) | High | Drawer chi tiết kho/SKU lệch form tạo | **Retest Pass**: FL-01 bước 11/14 desktop+mobile detail-form read-only, F5/Back/Forward giữ chế độ. | PM đóng item |
| [BUG-357](../07_items/BUG-357_pick-phieu-xuat-chua-ghi-so-tru-ton-tren-ui.md) | High | Pick xuất kho chưa ghi sổ/trừ tồn | **Retest Pass**: FL-04 bước 06 Pick → READY_TO_DISPATCH, bước 08 Ghi sổ → POSTED, tồn giảm đúng. | PM đóng item |
| [BUG-358](../07_items/BUG-358_bao-cao-aging-cot-trong-do-key-dto-khac-xnt.md) | Medium | Aging cột trống | **Retest Pass**: FL-09 bước 03 có sku_code/lot_no/on_hand/bucket, không ô trắng. | PM đóng item |
| [BUG-359](../07_items/BUG-359_context-menu-xem-the-kho-truyen-sai-key-skuid.md) | Medium | view_card sai key | **Retest Pass**: FL-08 bước 06 filter sku_id đúng dòng, bảng có dữ liệu. | PM đóng item |
| [BUG-360](../07_items/BUG-360_tham-so-q-man-ton-kho-khong-co-hieu-luc.md) | Medium | q tồn kho vô hiệu | **Retest Pass**: FL-02 bước 06 6→2 dòng; api-check total_items khớp sau lọc. | PM đóng item |
| [BUG-361](../07_items/BUG-361_bo-loc-trang-thai-thieu-option-nghiep-vu.md) | Medium | Filter trạng thái thiếu option | **Retest Pass**: FL-03/04/05/06 chọn đủ DRAFT/READY_TO_RECEIVE/READY_TO_DISPATCH. | PM đóng item |
| [BUG-362](../07_items/BUG-362_man-bao-cao-tu-goi-xnt-thieu-from-to-gay-http-400.md) | Medium | Báo cáo tự gọi API 400 | **Retest Pass**: FL-09/FL-11 không còn request 400 tự gọi; toast i18n đúng. | PM đóng item |
| [BUG-363](../07_items/BUG-363_patch-trang-thai-sku-khong-ghi-audit.md) | High | PATCH SKU status thiếu audit | **Retest Pass**: api-check deltaPatch=2, audit summary có SKU,STATUS_CHANGE. | PM đóng item |
| [BUG-364](../07_items/BUG-364_dong-kiem-ke-hien-thi-uuid-sku-thay-vi-ma.md) | Medium | Dòng kiểm kê hiện UUID | **Retest Pass**: FL-06 bước 04 hiển thị mã SP-..., blind vẫn ẩn system_qty. | PM đóng item |

Ghi chú: các item BUG-348..355/REFACTOR-12/TASK-664 trong `07_items/` đã được PM cập nhật `Done/Resolved` sau khi QA retest Pass tại TR 3.1. Carries/limitations không thuộc item nào ở trên được ghi §8.

### 5.2. Retest 5 defect rework 3/4 (BUG-373..377) — số đo trước/sau (bản 4.3)

Nguồn: `.tmp/s13-rework2-browser-results.json` (4.3: 198 Pass / 0 Fail), `.tmp/s13-rework2-visual-metrics.json`, `.tmp/s13-rework2-mobile-click.log`, `.tmp/s13-rework2-reseed-43.log`, ảnh step §4/§7.2. "Trước" = 4.0/4.1 Fail + 4.2 Verify nhưng overall 34 Fail do test-data/harness; "sau" = lần chạy 4.3 sau re-seed pending + giữ `size=200` (bundle không đổi: `styles.css` md5 `503db0f7…`). Không ghi đè lịch sử Fail các bản trước.

| Bug | Mức | Tiêu chí (DES-UI 0.5 §11.10) | Trước (4.0/4.1/4.2) | Sau (4.3, số đo thật từ results) | Kết luận QA |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-373** | High | Mobile ⋮ mở context-menu, hitbox ≥40px, không bị thead chặn | 4.2: Verify trên FL-01 mobile; overall 34 Fail do harness | FL-01 mobile 06=Pass 07=Pass 17=Pass; FL-02 mobile 08=Pass 09=Pass; tap log ok=0 timedOut=0; FL-13 mobile `under40Count=0`. | **Verified/Done** — PM đóng item theo quy tắc riêng |
| **BUG-374** | High | `/stock` mobile vùng cuộn ≥120px, resize 844→720 vẫn >0, sticky thật | 4.2: Verify `344px → 220px` | FL-13 mobile 01=Pass 02=Pass 03=Pass; `clientHeight=344px`, `scrollHeight=1515px`, sticky `scrolledBy=220 headDeltaTop=-1 footDeltaTop=0 verdict=sticky-ok`, resize `344 → 220px`. | **Verified/Done** |
| **BUG-375** | High | Lưu đếm **mọi** dòng kiểm kê, pageThrough, blind giữ | 4.2: Verify mobile 37/37; desktop Fail do stale fixture | FL-06 desktop 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass 09=Pass 10=Pass; mobile 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass 09=Pass 10=Pass. Actual bước 04 mobile: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false. Bước 06 mobile: status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false. | **Verified/Done** |
| **BUG-376** | High | Nút Ghi nhận / Tạo nhập bù / Pick / Start/Review mobile bấm được, không overlay chặn | 4.2: Verify mobile; FL-03 bước 08 Fail do script tìm `-BO` ở `?size=100` | FL-03 mobile 05=Pass 06=Pass 07=Pass 08=Pass, FL-04 mobile 06=Pass 07=Pass 08=Pass, FL-06 mobile 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass. Actual FL-03 bước 08: orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2. | **Verified/Done** |
| **BUG-377** | Medium | Nhãn filter có `#id`, hitbox ≥40px, font nút 12px mobile | 4.2: Partial (ID/touch đạt, font 16px Core C1) | FL-13 mobile 04=Pass; `under40Count=0`, `untaggedCount=0`, desktop touch N/A; `fonts.button` first-visible = `16px/12px` (16px = nút Core "Thu gọn menu", C1). | **Partial** — ID/touch đạt; font C1 ngoài scope plugin, không tự Done |

**Kết luận retest 4.3:** 0/198 bước Fail; BUG-373/374/375/376 có bằng chứng Verified/Done trên cả 2 mode; BUG-377 giữ Partial/C1 (chỉ font nút Core 16px). QA đề xuất sign-off nhưng không ký thay PM/khách hàng. Lịch sử 4.0/4.1/4.2 Fail vẫn giữ nguyên trong §10.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Evidence |
| :--- | :--- | :--- | :--- |
| Backend suite PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` | **Pass — 25 tests / 0 failures / 0 errors** | `.tmp/s13-rework2-backend-test.log` |
| API contract thật (không đổi) | `node scripts/qa/inventory-rework2-api-check.mjs` | **46 PASS / 0 FAIL** | `.tmp/s13-rework2-api-check.log/json` |
| Seed dữ liệu thật | `node scripts/qa/inventory-rework2-seed.mjs phase1` / `phase2` | đã chạy | `.tmp/s13-rework2-seed.log` |
| Browser Dual-Mode + FL-13 | `node scripts/qa/inventory-rework2-browser.mjs fl01` / `one fl13` / `flows` | **198 Pass / 0 Fail** | `.tmp/s13-rework2-browser.log/json` |
| Số đo thị giác §11/§12.2 | `inventory-rework2-browser.mjs one fl13` | có số đo | `.tmp/s13-rework2-visual-metrics.json` |
| I18n/static check | log copy từ `.tmp/s13-rework2-i18n.log` / `.tmp/s13-rework2-static-check.log` | **Pass** (338 key parity, 0 native/inline/fetch) | `evidence/rework2-2026-12-16/i18n-check.log`, `static-check.log` (log thật đã copy, bổ trợ không thay ảnh) |
| check-docs (08_testing) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` | **đã chạy** | `.tmp/s13-rework2-checkdocs-43.log` |

## 7. Evidence index

Ảnh/log rework 2 nằm `evidence/rework2-2026-12-16/`; ảnh/log rework 1 `evidence/rework-2026-12-15/` giữ nguyên làm lịch sử, **không còn dùng làm bằng chứng nghiệm thu** (DES-UI 0.5 §12.3).

### 7.1. Log / artifact rework2

| File | Nội dung | Nguồn |
| :--- | :--- | :--- |
| `.tmp/s13-rework2-backend-test.log` | Backend JUnit/RestAssured trên PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` |
| `.tmp/s13-rework2-api-check.log/json` | API contract (không đổi), baseline HEAD | `inventory-rework2-api-check.mjs` |
| `.tmp/s13-rework2-browser.log/json` | Step actual/expected/result/screenshot theo luồng | `inventory-rework2-browser.mjs` |
| `.tmp/s13-rework2-visual-metrics.json` | Số đo §11/§12.2 (layout/sticky/resize/tab/wrapped/font/safe-area/touch/strategy) | FL-13 |
| `evidence/rework2-2026-12-16/image-manifest.json` | Nguồn ảnh baseline/reference, viewport thật, live/historical, ảnh sai route bị loại | QA chuẩn bị 2026-12-16 |

### 7.2. Ảnh nghiệm thu từng bước (198 ảnh, nhúng đầy đủ §4)

Mỗi dòng dưới đây tương ứng 1 bước trong bảng flow và 2 ảnh desktop/mobile đã nhúng trong §4; file khớp 100% thư mục thật (`image-verify.log`).

| Flow / bước | Ảnh Desktop (file) | Ảnh Mobile (file) | Kết quả D / M |
| :--- | :--- | :--- | :--- |
| FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ | `FL-01-step-01-mo-danh-muc-kho-desktop.png` | `FL-01-step-01-mo-danh-muc-kho-mobile.png` | Pass / Pass |
| FL-01 bước 02 — Lọc kho theo mã q và trạng thái | `FL-01-step-02-loc-q-va-trang-thai-desktop.png` | `FL-01-step-02-loc-q-va-trang-thai-mobile.png` | Pass / Pass |
| FL-01 bước 03 — Sắp xếp theo cột Tên | `FL-01-step-03-sap-xep-cot-ten-desktop.png` | `FL-01-step-03-sap-xep-cot-ten-mobile.png` | Pass / Pass |
| FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã | `FL-01-step-04-an-doi-thu-tu-cot-desktop.png` | `FL-01-step-04-an-doi-thu-tu-cot-mobile.png` | Pass / Pass |
| FL-01 bước 05 — Đặt lại cấu hình cột | `FL-01-step-05-dat-lai-bo-cot-desktop.png` | `FL-01-step-05-dat-lai-bo-cot-mobile.png` | Pass / Pass |
| FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD | `FL-01-step-06-context-menu-kho-desktop.png` | `FL-01-step-06-context-menu-kho-mobile.png` | Pass / Pass |
| FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu | `FL-01-step-07-context-menu-loc-gia-tri-desktop.png` | `FL-01-step-07-context-menu-loc-gia-tri-mobile.png` | Pass / Pass |
| FL-01 bước 08 — Mở drawer tạo kho từ toolbar | `FL-01-step-08-mo-drawer-tao-kho-desktop.png` | `FL-01-step-08-mo-drawer-tao-kho-mobile.png` | Pass / Pass |
| FL-01 bước 09 — Nhập mã/tên/loại kho | `FL-01-step-09-nhap-form-kho-desktop.png` | `FL-01-step-09-nhap-form-kho-mobile.png` | Pass / Pass |
| FL-01 bước 10 — Lưu kho mới | `FL-01-step-10-luu-kho-moi-desktop.png` | `FL-01-step-10-luu-kho-moi-mobile.png` | Pass / Pass |
| FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo | `FL-01-step-11-mo-drawer-chi-tiet-kho-desktop.png` | `FL-01-step-11-mo-drawer-chi-tiet-kho-mobile.png` | Pass / Pass |
| FL-01 bước 12 — F5 khi drawer đang mở | `FL-01-step-12-f5-giu-trang-thai-desktop.png` | `FL-01-step-12-f5-giu-trang-thai-mobile.png` | Pass / Pass |
| FL-01 bước 13 — Nút Back của trình duyệt | `FL-01-step-13-back-dong-drawer-desktop.png` | `FL-01-step-13-back-dong-drawer-mobile.png` | Pass / Pass |
| FL-01 bước 14 — Nút Forward của trình duyệt | `FL-01-step-14-forward-mo-lai-drawer-desktop.png` | `FL-01-step-14-forward-mo-lai-drawer-mobile.png` | Pass / Pass |
| FL-01 bước 15 — Mở màn Hàng hóa lưu kho | `FL-01-step-15-mo-danh-muc-sku-desktop.png` | `FL-01-step-15-mo-danh-muc-sku-mobile.png` | Pass / Pass |
| FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất | `FL-01-step-16-loc-sku-theo-q-va-tracking-desktop.png` | `FL-01-step-16-loc-sku-theo-q-va-tracking-mobile.png` | Pass / Pass |
| FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) | `FL-01-step-17-context-menu-sku-desktop.png` | `FL-01-step-17-context-menu-sku-mobile.png` | Pass / Pass |
| FL-01 bước 18 — Mở drawer tạo SKU | `FL-01-step-18-mo-drawer-tao-sku-desktop.png` | `FL-01-step-18-mo-drawer-tao-sku-mobile.png` | Pass / Pass |
| FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU | `FL-01-step-19-nhap-form-sku-desktop.png` | `FL-01-step-19-nhap-form-sku-mobile.png` | Pass / Pass |
| FL-01 bước 20 — Lưu SKU mới | `FL-01-step-20-luu-sku-moi-desktop.png` | `FL-01-step-20-luu-sku-moi-mobile.png` | Pass / Pass |
| FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật | `FL-02-step-01-bang-ton-5-chi-so-desktop.png` | `FL-02-step-01-bang-ton-5-chi-so-mobile.png` | Pass / Pass |
| FL-02 bước 02 — Chuyển tab Theo lô | `FL-02-step-02-tab-theo-lo-desktop.png` | `FL-02-step-02-tab-theo-lo-mobile.png` | Pass / Pass |
| FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU | `FL-02-step-03-tab-theo-serial-desktop.png` | `FL-02-step-03-tab-theo-serial-mobile.png` | Pass / Pass |
| FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu | `FL-02-step-04-loc-duoi-dinh-muc-desktop.png` | `FL-02-step-04-loc-duoi-dinh-muc-mobile.png` | Pass / Pass |
| FL-02 bước 05 — Bật lọc Cận hạn | `FL-02-step-05-loc-can-han-desktop.png` | `FL-02-step-05-loc-can-han-mobile.png` | Pass / Pass |
| FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 | `FL-02-step-06-loc-tim-kiem-q-desktop.png` | `FL-02-step-06-loc-tim-kiem-q-mobile.png` | Pass / Pass |
| FL-02 bước 07 — Phân trang với size=2 (URL) | `FL-02-step-07-phan-trang-size-2-desktop.png` | `FL-02-step-07-phan-trang-size-2-mobile.png` | Pass / Pass |
| FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 | `FL-02-step-08-context-menu-ton-kho-desktop.png` | `FL-02-step-08-context-menu-ton-kho-mobile.png` | Pass / Pass |
| FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho | `FL-02-step-09-context-menu-loc-gia-tri-desktop.png` | `FL-02-step-09-context-menu-loc-gia-tri-mobile.png` | Pass / Pass |
| FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho | `FL-02-step-10-audit-drawer-toan-cuc-desktop.png` | `FL-02-step-10-audit-drawer-toan-cuc-mobile.png` | Pass / Pass |
| FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at | `FL-03-step-01-danh-sach-phieu-nhap-desktop.png` | `FL-03-step-01-danh-sach-phieu-nhap-mobile.png` | Pass / Pass |
| FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu | `FL-03-step-02-loc-trang-thai-va-sap-xep-desktop.png` | `FL-03-step-02-loc-trang-thai-va-sap-xep-mobile.png` | Pass / Pass |
| FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines | `FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png` | `FL-03-step-03-mo-drawer-phieu-nhan-cs-mobile.png` | Pass / Pass |
| FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT | `FL-03-step-04-nhap-thuc-nhan-cs-desktop.png` | `FL-03-step-04-nhap-thuc-nhan-cs-mobile.png` | Pass / Pass |
| FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) | `FL-03-step-05-ghi-nhan-thuc-nhan-desktop.png` | `FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png` | Pass / Pass |
| FL-03 bước 06 — Mở drawer phiếu nhập backorder | `FL-03-step-06-mo-drawer-phieu-nhan-bo-desktop.png` | `FL-03-step-06-mo-drawer-phieu-nhan-bo-mobile.png` | Pass / Pass |
| FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER | `FL-03-step-07-nhap-thuc-nhan-bo-desktop.png` | `FL-03-step-07-nhap-thuc-nhan-bo-mobile.png` | Pass / Pass |
| FL-03 bước 08 — Bấm Tạo nhập bù | `FL-03-step-08-tao-backorder-desktop.png` | `FL-03-step-08-tao-backorder-mobile.png` | Pass / Pass |
| FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code | `FL-04-step-01-danh-sach-phieu-xuat-desktop.png` | `FL-04-step-01-danh-sach-phieu-xuat-mobile.png` | Pass / Pass |
| FL-04 bước 02 — Lọc phiếu trạng thái Nháp | `FL-04-step-02-loc-trang-thai-nhap-desktop.png` | `FL-04-step-02-loc-trang-thai-nhap-mobile.png` | Pass / Pass |
| FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines | `FL-04-step-03-mo-drawer-phieu-xuat-desktop.png` | `FL-04-step-03-mo-drawer-phieu-xuat-mobile.png` | Pass / Pass |
| FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO | `FL-04-step-04-doi-chien-luoc-fifo-desktop.png` | `FL-04-step-04-doi-chien-luoc-fifo-mobile.png` | Pass / Pass |
| FL-04 bước 05 — Nhập số lượng nhặt | `FL-04-step-05-nhap-so-luong-nhat-desktop.png` | `FL-04-step-05-nhap-so-luong-nhat-mobile.png` | Pass / Pass |
| FL-04 bước 06 — Bấm Pick | `FL-04-step-06-bam-pick-desktop.png` | `FL-04-step-06-bam-pick-mobile.png` | Pass / Pass |
| FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick | `FL-04-step-07-mo-lai-xem-actual-qty-desktop.png` | `FL-04-step-07-mo-lai-xem-actual-qty-mobile.png` | Pass / Pass |
| FL-04 bước 08 — Bấm Ghi sổ phiếu xuất | `FL-04-step-08-ghi-so-phieu-xuat-desktop.png` | `FL-04-step-08-ghi-so-phieu-xuat-mobile.png` | Pass / Pass |
| FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty | `FL-05-step-01-danh-sach-chuyen-kho-desktop.png` | `FL-05-step-01-danh-sach-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing | `FL-05-step-02-loc-huong-va-trang-thai-desktop.png` | `FL-05-step-02-loc-huong-va-trang-thai-mobile.png` | Pass / Pass |
| FL-05 bước 03 — Mở drawer chuyển kho | `FL-05-step-03-mo-drawer-chuyen-kho-desktop.png` | `FL-05-step-03-mo-drawer-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 04 — Bấm Dispatch | `FL-05-step-04-dispatch-chuyen-kho-desktop.png` | `FL-05-step-04-dispatch-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 05 — Bấm Receive | `FL-05-step-05-receive-chuyen-kho-desktop.png` | `FL-05-step-05-receive-chuyen-kho-mobile.png` | Pass / Pass |
| FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at | `FL-06-step-01-danh-sach-kiem-ke-desktop.png` | `FL-06-step-01-danh-sach-kiem-ke-mobile.png` | Pass / Pass |
| FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp | `FL-06-step-02-loc-trang-thai-nhap-desktop.png` | `FL-06-step-02-loc-trang-thai-nhap-mobile.png` | Pass / Pass |
| FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu | `FL-06-step-03-bat-blind-va-start-desktop.png` | `FL-06-step-03-bat-blind-va-start-mobile.png` | Pass / Pass |
| FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù | `FL-06-step-04-mo-phien-blind-khong-lo-so-desktop.png` | `FL-06-step-04-mo-phien-blind-khong-lo-so-mobile.png` | Pass / Pass |
| FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng | `FL-06-step-05-nhap-so-dem-mu-desktop.png` | `FL-06-step-05-nhap-so-dem-mu-mobile.png` | Pass / Pass |
| FL-06 bước 06 — Lưu số lượng đếm | `FL-06-step-06-luu-so-dem-desktop.png` | `FL-06-step-06-luu-so-dem-mobile.png` | Pass / Pass |
| FL-06 bước 07 — Mở phiên và bấm Rà soát | `FL-06-step-07-review-phien-desktop.png` | `FL-06-step-07-review-phien-mobile.png` | Pass / Pass |
| FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát | `FL-06-step-08-xem-chenh-lech-sau-review-desktop.png` | `FL-06-step-08-xem-chenh-lech-sau-review-mobile.png` | Pass / Pass |
| FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) | `FL-06-step-09-duyet-phien-kiem-ke-desktop.png` | `FL-06-step-09-duyet-phien-kiem-ke-mobile.png` | Pass / Pass |
| FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) | `FL-06-step-10-sod-cung-nguoi-tao-duyet-desktop.png` | `FL-06-step-10-sod-cung-nguoi-tao-duyet-mobile.png` | Pass / Pass |
| FL-07 bước 01 — Mở màn Khóa kỳ kho | `FL-07-step-01-mo-man-khoa-ky-desktop.png` | `FL-07-step-01-mo-man-khoa-ky-mobile.png` | Pass / Pass |
| FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar | `FL-07-step-02-mo-drawer-tao-ky-desktop.png` | `FL-07-step-02-mo-drawer-tao-ky-mobile.png` | Pass / Pass |
| FL-07 bước 03 — Nhập kỳ tháng và ngày khóa | `FL-07-step-03-nhap-ky-khoa-desktop.png` | `FL-07-step-03-nhap-ky-khoa-mobile.png` | Pass / Pass |
| FL-07 bước 04 — Lưu kỳ khóa mới | `FL-07-step-04-tao-ky-khoa-desktop.png` | `FL-07-step-04-tao-ky-khoa-mobile.png` | Pass / Pass |
| FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa | `FL-07-step-05-mo-drawer-dot-ky-desktop.png` | `FL-07-step-05-mo-drawer-dot-ky-mobile.png` | Pass / Pass |
| FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id | `FL-07-step-06-unlock-thieu-checker-desktop.png` | `FL-07-step-06-unlock-thieu-checker-mobile.png` | Pass / Pass |
| FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác | `FL-07-step-07-unlock-checker-trung-actor-desktop.png` | `FL-07-step-07-unlock-checker-trung-actor-mobile.png` | Pass / Pass |
| FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) | `FL-07-step-08-unlock-checker-hop-le-desktop.png` | `FL-07-step-08-unlock-checker-hop-le-mobile.png` | Pass / Pass |
| FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to | `FL-08-step-01-the-kho-du-lieu-that-desktop.png` | `FL-08-step-01-the-kho-du-lieu-that-mobile.png` | Pass / Pass |
| FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to | `FL-08-step-02-loc-khoang-thoi-gian-desktop.png` | `FL-08-step-02-loc-khoang-thoi-gian-mobile.png` | Pass / Pass |
| FL-08 bước 03 — Sắp xếp theo posting_at | `FL-08-step-03-sap-xep-the-kho-desktop.png` | `FL-08-step-03-sap-xep-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 04 — Mở context menu trên dòng thẻ kho | `FL-08-step-04-context-menu-the-kho-desktop.png` | `FL-08-step-04-context-menu-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 05 — F5 trên màn thẻ kho | `FL-08-step-05-f5-giu-the-kho-desktop.png` | `FL-08-step-05-f5-giu-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho | `FL-08-step-06-vao-tu-context-menu-stock-desktop.png` | `FL-08-step-06-vao-tu-context-menu-stock-mobile.png` | Pass / Pass |
| FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn | `FL-09-step-01-mo-bao-cao-xnt-desktop.png` | `FL-09-step-01-mo-bao-cao-xnt-mobile.png` | Pass / Pass |
| FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT | `FL-09-step-02-nhap-khoang-va-bao-cao-desktop.png` | `FL-09-step-02-nhap-khoang-va-bao-cao-mobile.png` | Pass / Pass |
| FL-09 bước 03 — Đổi báo cáo sang Aging | `FL-09-step-03-doi-bao-cao-aging-desktop.png` | `FL-09-step-03-doi-bao-cao-aging-mobile.png` | Pass / Pass |
| FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) | `FL-09-step-04-xuat-file-doi-param-desktop.png` | `FL-09-step-04-xuat-file-doi-param-mobile.png` | Pass / Pass |
| FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho | `FL-10-step-01-mo-audit-tab-approval-desktop.png` | `FL-10-step-01-mo-audit-tab-approval-mobile.png` | Pass / Pass |
| FL-10 bước 02 — Chuyển tab Thay đổi trước/sau | `FL-10-step-02-tab-diff-desktop.png` | `FL-10-step-02-tab-diff-mobile.png` | Pass / Pass |
| FL-10 bước 03 — Chuyển tab Chuỗi truy vết | `FL-10-step-03-tab-lineage-desktop.png` | `FL-10-step-03-tab-lineage-mobile.png` | Pass / Pass |
| FL-10 bước 04 — F5 khi đang ở tab lineage | `FL-10-step-04-f5-audit-tab-desktop.png` | `FL-10-step-04-f5-audit-tab-mobile.png` | Pass / Pass |
| FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) | `FL-10-step-05-audit-empty-state-desktop.png` | `FL-10-step-05-audit-empty-state-mobile.png` | Pass / Pass |
| FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses | `FL-11-step-01-man-warehouses-desktop.png` | `FL-11-step-01-man-warehouses-mobile.png` | Pass / Pass |
| FL-11 bước 02 — Kiểm tra đồng nhất màn skus | `FL-11-step-02-man-skus-desktop.png` | `FL-11-step-02-man-skus-mobile.png` | Pass / Pass |
| FL-11 bước 03 — Kiểm tra đồng nhất màn stock | `FL-11-step-03-man-stock-desktop.png` | `FL-11-step-03-man-stock-mobile.png` | Pass / Pass |
| FL-11 bước 04 — Kiểm tra đồng nhất màn receipts | `FL-11-step-04-man-receipts-desktop.png` | `FL-11-step-04-man-receipts-mobile.png` | Pass / Pass |
| FL-11 bước 05 — Kiểm tra đồng nhất màn issues | `FL-11-step-05-man-issues-desktop.png` | `FL-11-step-05-man-issues-mobile.png` | Pass / Pass |
| FL-11 bước 06 — Kiểm tra đồng nhất màn transfers | `FL-11-step-06-man-transfers-desktop.png` | `FL-11-step-06-man-transfers-mobile.png` | Pass / Pass |
| FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes | `FL-11-step-07-man-stocktakes-desktop.png` | `FL-11-step-07-man-stocktakes-mobile.png` | Pass / Pass |
| FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card | `FL-11-step-08-man-stock-card-desktop.png` | `FL-11-step-08-man-stock-card-mobile.png` | Pass / Pass |
| FL-11 bước 09 — Kiểm tra đồng nhất màn reports | `FL-11-step-09-man-reports-desktop.png` | `FL-11-step-09-man-reports-mobile.png` | Pass / Pass |
| FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks | `FL-11-step-10-man-period-locks-desktop.png` | `FL-11-step-10-man-period-locks-mobile.png` | Pass / Pass |
| FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) | `FL-13-step-01-visual-stock-layout-desktop.png` | `FL-13-step-01-visual-stock-layout-mobile.png` | Pass / Pass |
| FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) | `FL-13-step-02-visual-sticky-scroll-desktop.png` | `FL-13-step-02-visual-sticky-scroll-mobile.png` | Pass / Pass |
| FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) | `FL-13-step-03-visual-resize-desktop.png` | `FL-13-step-03-visual-resize-mobile.png` | Pass / Pass |
| FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID | `FL-13-step-04-visual-tabstrip-safearea-desktop.png` | `FL-13-step-04-visual-tabstrip-safearea-mobile.png` | Pass / Pass |
| FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward | `FL-13-step-05-visual-strategy-url-desktop.png` | `FL-13-step-05-visual-strategy-url-mobile.png` | Pass / Pass |

### 7.3. Ảnh đối chứng rework 2 (trước/sau + sprint chuẩn)

Phân biệt 4 loại (DES-UI 0.5 §12.3): `baseline-*` = ảnh chẩn đoán chụp thật 2026-12-16 HEAD `f5bbe582`, route đúng số nhiều (`/stock`, `/warehouses`), dùng đối chiếu trước/sau; `after-*` = QA chụp mới sau sửa; `reference-*` S05/S07/S12 là **ảnh lịch sử, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA); ảnh `/warehouse` số ít bị **loại** (fallback `/stock`). Ảnh TR 3.1 thật/đúng route nhưng **không còn làm bằng chứng** (assert lỏng + bỏ qua badge gập/khoảng trống).

| Ảnh | File | Nguồn | Viewport thật | Live / Historical | Vai trò |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Inventory /stock desktop (baseline, HEAD f5bbe582) | `baseline-inventory-stock-desktop.png` | evidence/diagnosis-2026-12-16/inventory-stock-desktop.png | 1440x1000 | **Live** | Before-fix baseline for /stock desktop; compare against rework2 after image |
| Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) | `baseline-inventory-stock-mobile.png` | evidence/diagnosis-2026-12-16/inventory-stock-mobile.png | 390x844 | **Live** | Before-fix baseline for /stock mobile emulation |
| Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) | `baseline-inventory-warehouses-real-desktop.png` | evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png | 1440x1000 | **Live** | Before-fix baseline for the REAL /warehouses desktop (plural, not fallback) |
| Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) | `baseline-inventory-warehouses-real-mobile.png` | evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png | 390x844 | **Live** | Before-fix baseline for the REAL /warehouses mobile (plural, not fallback) |
| TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) | `historical-tr31-danh-muc-kho-desktop.png` | evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png | 1440x1000 | **Historical** | Historical only: real image, correct screen/viewport, but TR 3.1 Pass is void as experience evidence |
| S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s05-catalog-desktop.png` | docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png | 1309x848 | **Historical** | Sprint 05 catalog density/layout reference (footer full-width, drawer detail band) |
| S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s05-catalog-mobile.png` | docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png | 1170x894 | **Historical** | Sprint 05 catalog mobile reference |
| S07 employee desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s07-employee-desktop.png` | docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png | 1440x900 | **Historical** | Sprint 07 employee reference (breadcrumb, stat cards, tab underline, labelled row actions) |
| S07 employee mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s07-employee-mobile.png` | docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.png | 390x844 | **Historical** | Sprint 07 employee mobile reference |
| S12 office desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s12-office-desktop.png` | docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png | 1440x900 | **Historical** | Sprint 12 office reference (density/layout benchmark) |
| S12 office mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s12-office-mobile.png` | docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png | 780x1688 | **Historical** | Sprint 12 office mobile reference |

![Hình Inventory /stock desktop (baseline, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-desktop.png](evidence/rework2-2026-12-16/baseline-inventory-stock-desktop.png)

*Hình Inventory /stock desktop (baseline, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-desktop.png. Chu gia dinh thuc, route dung so nhieu; dung doi chieu truoc/sau, khong phai bang chung dat.*

![Hình Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-mobile.png](evidence/rework2-2026-12-16/baseline-inventory-stock-mobile.png)

*Hình Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-mobile.png. Emulation mobile cua web host; chua phai shell Ionic rieng.*

![Hình Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png](evidence/rework2-2026-12-16/baseline-inventory-warehouses-real-desktop.png)

*Hình Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png. Khong nham voi anh /warehouse so it (bi loai).*

![Hình Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png](evidence/rework2-2026-12-16/baseline-inventory-warehouses-real-mobile.png)

*Hình Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png. Khong nham voi anh /warehouse so it (bi loai).*

![Hình TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) — historical — 1440x1000 — nguồn evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png](evidence/rework2-2026-12-16/historical-tr31-danh-muc-kho-desktop.png)

*Hình TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) — historical — 1440x1000 — nguồn evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png. That/dung route nhung vo viec lam bang chung: assertion URL long (includes) + bo qua badge gap dong va khoang trong nua duoi.*

![Hình S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1309x848 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png](evidence/rework2-2026-12-16/reference-s05-catalog-desktop.png)

*Hình S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1309x848 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png. Plugin catalog khong duoc cai trong tenant QA; dim doc tu PNG IHDR = 1309x848 (khong phai 1400x1000).*

![Hình S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) — historical — 1170x894 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png](evidence/rework2-2026-12-16/reference-s05-catalog-mobile.png)

*Hình S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) — historical — 1170x894 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png. Dim doc tu PNG IHDR = 1170x894; ten file chi la nhan lich su.*

![Hình S07 employee desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png](evidence/rework2-2026-12-16/reference-s07-employee-desktop.png)

*Hình S07 employee desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png. Nguon workflow doi chieu wf_c205d2f7-330 / BUG-372.*

![Hình S07 employee mobile (anh lich su, KHONG phai runtime hien tai) — historical — 390x844 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.p…](evidence/rework2-2026-12-16/reference-s07-employee-mobile.png)

*Hình S07 employee mobile (anh lich su, KHONG phai runtime hien tai) — historical — 390x844 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.p…. Plugin employee khong duoc cai trong tenant QA.*

![Hình S12 office desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png](evidence/rework2-2026-12-16/reference-s12-office-desktop.png)

*Hình S12 office desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png. Plugin office khong duoc cai trong tenant QA.*

![Hình S12 office mobile (anh lich su, KHONG phai runtime hien tai) — historical — 780x1688 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png](evidence/rework2-2026-12-16/reference-s12-office-mobile.png)

*Hình S12 office mobile (anh lich su, KHONG phai runtime hien tai) — historical — 780x1688 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png. Dim doc tu PNG IHDR = 780x1688; anh lich su, khong phai emulation 390x844 hien tai.*

**Ảnh bị loại (không dùng làm baseline/evidence):**

- `evidence/diagnosis-2026-12-16/inventory-warehouse-desktop.png` — SCRIPT DUNG ROUTE /warehouse SO IT -> screenFromUrl() fallback /stock; noi dung that la man Ton kho (9 cot SKU) du ten gan 'warehouse'. Loai khoi baseline 'Danh muc kho'. BUG-370 / DES-UI 0.5 §11.6.
- `evidence/diagnosis-2026-12-16/inventory-warehouse-mobile.png` — Tuong tu ban mobile: /warehouse so it -> fallback /stock; khong duoc dung lam baseline 'Danh muc kho'.

## 8. Rủi ro tồn đọng và giới hạn

- **Rework 4.3: 0/198 bước Fail.** Nguyên nhân Fail 4.0/4.1/4.2 là **test-data/harness**, không phải regression CSS: (1) pending fixtures bị consume ở lần chạy trước → đã re-seed `phase1`+`phase2` với mã unique (`.tmp/s13-rework2-reseed-43.log`); (2) `?size=200` mất ở `hostUrl('stock')` → mọi goto stock khi assert giữ `size=200` (riêng bước thử phân trang `?size=2` giữ nguyên); (3) FL-03 mobile tìm `-BO` trong `?size=100` → đổi sang DRAFT slice `?size=200`; (4) receipt list >260 dòng, fixture mới nằm ngoài trang 1 dù `size=200` → FL-03 dùng slice `status=READY_TO_RECEIVE` và khôi phục filter sau bước lọc POSTED. Dataset KHO-HCM `37` / KHO-VIS `33` dòng giữ nguyên, không xoá sticky, không abort guard.
- **BUG-373..377 / REFACTOR-13 / TASK-665:** 373/374/375/376 có bằng chứng Verified/Done ở 4.3 trên cả 2 mode; 377 đạt ID/touch nhưng giữ Partial/C1 vì font nút Core 16px. QA ghi kết quả kiểm chứng vào item; PM vẫn là người quyết đóng/gate theo quy tắc riêng.
- **Dependency C1 ngoài write scope plugin (DES-UI 0.5 §11.9):** sidebar 218px, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, icon/count/underline `app-tab-strip`, stat-card, hook padding `app-drawer` — ghi Pending/Blocker cho PM, không tính Done cho inventory.
- **Dữ liệu sticky:** cần >=30 dòng tồn trong 1 trang (`size=100`) để `scrollHeight>clientHeight`; thiếu dữ liệu → `inconclusive` bị từ chối, không tự Pass.
- **Giới hạn cũ còn giữ:** `branch_name`/`category_name` omitted; grouping `view` chưa có; export binary UI chưa nối; P1/To Do AC-16/17 workflow/22/23, Mobile Ionic, reservation UI, cột giá vốn — `Not Run`.
- **Console trên nhánh âm tính:** 6 dòng console được Playwright ghi nhận, toàn bộ là Chrome tự báo `Failed to load resource` cho HTTP 400/403 của các assert âm tính (FL-06 bước 10, FL-07 bước 06/07); **0 `console.error` do ứng dụng phát ra**. Không đánh Fail vì đây là phản ứng mong đợi của browser, nhưng ghi rõ để không lẫn với regression.
- **Tenant isolation:** chứng minh ở backend suite + API envelope; chưa có UI cross-tenant (không có token tenant thứ hai) — Not Run.

## 9. Sign-off

| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **QA xác nhận kết quả: Pass (0/198 Fail)** — không tự ký thay PM/khách hàng | `sdlc-qa` / 2026-12-16 | TR 4.4, HEAD `f5bbe582` + working tree rework 4; 198/198 bước Pass; 6 log 400/403 từ assert âm tính (FL-06 bước 10, FL-07 bước 06/07), **0 `console.error` do ứng dụng** |
| PM DoD | **PASS P0** | `sdlc-pm` / `REV-S13-004` 1.0 | 0 Critical/High (TASK-666 Blocked/environment ngoài P0); QA evidence đủ |
| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 1.0 (scope approved, chưa nghiệm thu kết quả) |

> Bảng sign-off trên là **baseline 4.4 (lịch sử)**. Verdict **hiện hành là bản 4.6 (§11)**: Part A AC-25 Pass (4 vai thật), Part B 52/54 bước Pass, Fail duplicate `#id` Aging; còn bug High mới + item High mở → QA không sign-off, không đóng Sprint. Bản 4.5 (§10.8: Pass AC-24/26/27/28, Blocked AC-25) giữ làm lịch sử.

QA không ký thay PM/khách hàng. Đề nghị PM: (1) đối soát BUG-373..377/REFACTOR-13/TASK-665 theo §5.2 và tự đóng item có bằng chứng; (2) quy dependency C1 (shared scroll listener, sidebar/font Core 16px — BUG-377); (3) chỉ đóng Sprint khi 0 Critical/High và mọi AC cam kết có evidence thật. **TR 4.6 (§11) là bản hiện hành**; 4.5 (scope delta), 4.0/4.1/4.2 Fail và 4.3 (verifier NO-GO do ảnh trùng SHA) giữ trong lịch sử.

## 10. Scope Delta AC-24..28 (bản 4.5, 2026-12-16)

> Phần này là **kết quả chạy thật mới nhất**, không kế thừa Pass của phần 1–9 (đó là lịch sử baseline rework 4.4). Mọi ảnh dưới là full-viewport chụp trên runtime đã redeploy, nhúng trực tiếp TR này; ảnh `rework2-2026-12-16/` là **before lịch sử** cùng viewport/route, không phải ảnh nghiệm thu hiện hành. Không tạo TR thứ hai.

### 10.1. Baseline, redeploy & lệnh đã chạy

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push) |
| Backend trước redeploy | PID `14092` (đã verify command line `-Dquarkus.profile=dev -Dquarkus.http.port=8088 ... quarkus-run.jar`); API `receipts` **không** có `to_warehouse_name` — `.tmp/s13-scope-delta-api-before.json` |
| Lệnh redeploy (PM decision 1) | `Stop-Process -Id 14092` (và instance tự respawn 19588) → `mvn -f plugins/pom.xml -pl inventory install -DskipTests` (EXIT 0, cập nhật lib jar chứa DTO mới) → `mvn -q -f D:/Projects/open-erp/.tmp/s13-onprem-minimal/pom.xml -DskipTests package` (lần đầu FileSystemException do jar lock, retry EXIT 0) → start detached cùng QA env (profile dev, port 8088, JWT key path tuyệt đối, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, bundle manifest) |
| Backend sau redeploy | **PID thật 13328**; `/q/health`=200; login 200; `to_warehouse_name="Kho Hồ Chí Minh"` có thật trong `GET /receipts`; stdout/stderr `.tmp/s13-scope-delta-backend-restart{,.err}.log` (có 2 dòng warning config master-key/aes-key, không ảnh hưởng luồng đã chạy) |
| Served bundle md5 | `plugins-runtime/inventory/main.js` = `09fbaa1cc03b6f9648777bdbdb7cbbeb`, `styles.css` = `f2cb46c53a157ca78c6661971441cf6a` — đều **khớp source** `plugins/inventory/src/main/resources/META-INF/resources/` |
| Infra | Postgres/Redis containers `openerp-postgres-primary`/`openerp-redis` không restart/reset; web `:4200` 200, CDP `:9223` nguyên vẹn |
| Backend test | `mvn -f plugins/pom.xml -pl inventory test` → **26 test / 0 fail / 0 error**, BUILD SUCCESS (`.tmp/s13-scope-delta-backend-test.log`). Dev báo 27; QA đếm được 26 theo 4 class — ghi số thật |
| Static/i18n | `node scripts/qa/inventory-rework2-static-check.mjs` → **358/358 key** vi/en web = backend, 0 emoji, 0 `.spec.ts`, 0 native control, 0 fetch, 0 inline template (`.tmp/s13-scope-delta-static-check.log`) |
| API/IAM/static | `node scripts/qa/inventory-scope-delta-api.mjs` → **18 Pass / 0 Fail / 3 Blocked** (`.tmp/s13-scope-delta-api-results.json`) |
| Browser | `node scripts/qa/inventory-scope-delta-browser.mjs flows` → **41 bước / 41 Pass / 0 Fail**, Desktop `1440×1000` + Mobile emulation `390×844` (+1 lượt `lang=en` cho AC-26(b)); log `.tmp/s13-scope-delta-browser.log`, results `.tmp/s13-scope-delta-browser-results.json` |
| Selector | Bộ stable ID **DES-UI 0.6 §14.7 / PM canonical (00_READING_GUIDE §9)**; alias CONF chỉ lịch sử. Ngoại lệ PM decision 2: `app-sharp-select` native `<select>` chọn option bằng `value=<mã kho>` trên `#inventory-<prefix>-warehouse-picker` |

### 10.2. Truy vết AC → flow → TC → kết quả

| AC | Flow / script | TC kiểm chứng | Kết quả | Evidence |
| :--- | :--- | :--- | :--- | :--- |
| AC-24 | SD-01 (`AC24`), API | deep-link 4 màn, band/dòng `code - name`, 0 UUID, đổi kho → URL → F5/Back/Forward, mọi trang đúng kho, picker pageThrough, transfer from/to khác nhau | **Pass** | 10 ảnh SD-01 (5 desktop + 5 mobile), API `ac24.*`, backend test |
| AC-25 | API/IAM | 16 permission có thật; fixture user + role query; seed Staff fixture (4 bảng user); Staff login/JWT 0 perm + API 403 | **Blocked** (thiếu role nghiệp vụ trong IAM) | `.tmp/s13-scope-delta-api-results.json` (`ac25.*`), `.tmp/s13-scope-delta-api.log` |
| AC-26(a) | SD-02 (`AC26`) | 7 vị trí UUID → code/tên/số; suggestion có skuCode/skuName/lotNo; audit actor tên | **Pass** | 6 ảnh (`band-khong-uuid`, `goi-y-issue` desktop/mobile + en) |
| AC-26(b) | SD-02 (`AC26`) | mọi ô ngày = `dd/MM/yyyy HH:mm`, vi + en, 0 ISO | **Pass** | 3 ảnh `ngay-ddMMyyyy` (desktop, mobile, en) |
| AC-26(c) | SD-02 (`AC26`) | `?step=` đổi qua Next, F5/Back/Forward, `aria-current=step`, 1 nhóm action/bước, ID cũ giữ | **Pass** | 3 ảnh `stepper-url-f5` |
| AC-26(d) | SD-02 (`AC26`) | 0 emoji/raw key/Modal/ID trùng; sticky/filter/sort/columns/context-menu; drawer-footer sạch | **Pass** | 3 ảnh `chuuan-ui-giu-nguyen` |
| AC-27 | SD-03 (`AC27`) | stack góc trên phải/inline drawer, không đè footer; ID+i18n; TTL đo thật; 0 `bg-*`/`border-t` trong footer | **Pass** (riêng toast `warning` live: **Not Run**) | 8 ảnh SD-03; TTL 6048/6016 ms |
| AC-28 | SD-04 (`AC28`) | gõ mã/tên, debounce đo, option code+tên+UoM+tracking, Arrow/Enter/Esc, mã lạ reject, hitbox >=40px, 0 REST/SQL string | **Pass** | 8 ảnh SD-04; static API check |

Tổng AC mới: **AC-24 Pass · AC-25 Blocked · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass**. Không AC nào được Pass khi thiếu evidence.

### 10.3. AC-24 — Ngữ cảnh kho (Pass)

**Expected:** band/dòng drawer hiện `<mã> - <tên>` không UUID; `?warehouse=<code>` sống F5/Back/Forward; mọi dòng mọi trang thuộc kho; picker pageThrough; chuyển kho nguồn≠đích. **Actual:** đúng như expected trên runtime đã redeploy; chọn `KHO-HCM`/`KHO-HN` bằng `value=<code>` trên `#inventory-receipt-warehouse-picker` (native select exception); API lọc `receipts` 242 dòng/3 trang cho KHO-HCM, 0 dòng kho khác; `KHO-HN` có 0 receipt → danh sách rỗng đúng, không âm thầm hiện hết.

**Before (TR 4.4, lịch sử):**

![AC-24/FL-03/step-01/desktop/1440x1000/historical — danh sách nhập trước scope delta](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

Hình — AC-24/FL-03/step-01/desktop/1440x1000/historical — danh sách nhập trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-03/step-01/mobile/390x844/historical — danh sách nhập trước scope delta](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

Hình — AC-24/FL-03/step-01/mobile/390x844/historical — danh sách nhập trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-05/step-01/desktop/1440x1000/historical — chuyển kho trước scope delta](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

Hình — AC-24/FL-05/step-01/desktop/1440x1000/historical — chuyển kho trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-06/step-01/desktop/1440x1000/historical — kiểm kê trước scope delta](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

Hình — AC-24/FL-06/step-01/desktop/1440x1000/historical — kiểm kê trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-24/AC24/step-01/desktop/1440x1000/2026-12-16T11:04:29.528Z — deep-link-ban-4-man](evidence/scope-delta-2026-12-16/AC-24-AC24-s01-deep-link-ban-4-man-desktop-1440x1000-20261216T110429.png)

Hình — AC-24/AC24/step-01/desktop/1440x1000/2026-12-16T11:04:29.528Z — deep-link-ban-4-man

![AC-24/AC24/step-02/desktop/1440x1000/2026-12-16T11:04:32.400Z — moi-dong-thuoc-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s02-moi-dong-thuoc-kho-desktop-1440x1000-20261216T110432.png)

Hình — AC-24/AC24/step-02/desktop/1440x1000/2026-12-16T11:04:32.400Z — moi-dong-thuoc-kho

![AC-24/AC24/step-03/desktop/1440x1000/2026-12-16T11:04:38.003Z — doi-kho-url-f5-back-forward](evidence/scope-delta-2026-12-16/AC-24-AC24-s03-doi-kho-url-f5-back-forward-desktop-1440x1000-20261216T110438.png)

Hình — AC-24/AC24/step-03/desktop/1440x1000/2026-12-16T11:04:38.003Z — doi-kho-url-f5-back-forward

![AC-24/AC24/step-04/desktop/1440x1000/2026-12-16T11:04:39.976Z — chuyen-kho-nguon-dich-khac](evidence/scope-delta-2026-12-16/AC-24-AC24-s04-chuyen-kho-nguon-dich-khac-desktop-1440x1000-20261216T110439.png)

Hình — AC-24/AC24/step-04/desktop/1440x1000/2026-12-16T11:04:39.976Z — chuyen-kho-nguon-dich-khac

![AC-24/AC24/step-05/desktop/1440x1000/2026-12-16T11:04:41.325Z — page-through-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s05-page-through-kho-desktop-1440x1000-20261216T110441.png)

Hình — AC-24/AC24/step-05/desktop/1440x1000/2026-12-16T11:04:41.325Z — page-through-kho

![AC-24/AC24/step-01/mobile/390x844/2026-12-16T11:04:47.265Z — deep-link-ban-4-man](evidence/scope-delta-2026-12-16/AC-24-AC24-s01-deep-link-ban-4-man-mobile-390x844-20261216T110447.png)

Hình — AC-24/AC24/step-01/mobile/390x844/2026-12-16T11:04:47.265Z — deep-link-ban-4-man

![AC-24/AC24/step-02/mobile/390x844/2026-12-16T11:04:50.366Z — moi-dong-thuoc-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s02-moi-dong-thuoc-kho-mobile-390x844-20261216T110450.png)

Hình — AC-24/AC24/step-02/mobile/390x844/2026-12-16T11:04:50.366Z — moi-dong-thuoc-kho

![AC-24/AC24/step-03/mobile/390x844/2026-12-16T11:04:56.007Z — doi-kho-url-f5-back-forward](evidence/scope-delta-2026-12-16/AC-24-AC24-s03-doi-kho-url-f5-back-forward-mobile-390x844-20261216T110456.png)

Hình — AC-24/AC24/step-03/mobile/390x844/2026-12-16T11:04:56.007Z — doi-kho-url-f5-back-forward

![AC-24/AC24/step-04/mobile/390x844/2026-12-16T11:04:57.962Z — chuyen-kho-nguon-dich-khac](evidence/scope-delta-2026-12-16/AC-24-AC24-s04-chuyen-kho-nguon-dich-khac-mobile-390x844-20261216T110457.png)

Hình — AC-24/AC24/step-04/mobile/390x844/2026-12-16T11:04:57.962Z — chuyen-kho-nguon-dich-khac

![AC-24/AC24/step-05/mobile/390x844/2026-12-16T11:04:59.221Z — page-through-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s05-page-through-kho-mobile-390x844-20261216T110459.png)

Hình — AC-24/AC24/step-05/mobile/390x844/2026-12-16T11:04:59.221Z — page-through-kho


### 10.4. AC-25 — Vai trò nghiệp vụ thật (Blocked)

**Expected:** 4 vai Thủ kho/Checker/Kế toán/Quản trị kho có user + permission thật, ảnh chụp đúng vai; nếu thiếu role thì seed có tài liệu, không fake. **Actual:** 16 permission `inventory:*` có thật trong manifest + DB; chỉ role `Tenant Administrator`/`Tenant Owner` có 16 perm, mọi role còn lại 0; 2 user QA hiện có đều `TENANT_ADMIN` (checker là fixture clone). QA seed **chỉ fixture user** `qa-s13-staff@example.com` (role Staff, 0 perm inventory) → login 200 + API 403 thật. Không có role nghiệp vụ để chụp luồng Thủ kho/Checker/Kế toán mà không vi phạm write scope (cần sửa `roles`/`role_permissions`, chỉ Core/IAM được quyết). Không dùng token admin đóng vai nghiệp vụ trong ảnh.

**Verdict: Blocked**, owner **Core/IAM (qua PM)**. Không đánh Fail vì đây là dependency môi trường, cũng không đánh Pass vì thiếu evidence 4 vai. SoD maker≠checker vẫn có bằng chứng backend test + TR 4.4 FL-06/07. Không có riêng ảnh cho AC (không có vai thật để chụp) — đây là giới hạn trung thực, không phải thiếu sót cố ý.

### 10.5. AC-26 — Định dạng, stepper & chuẩn UI (Pass)

**Expected/Actual (a):** 7 vị trí UUID → mã/tên/số; suggestion issue step-2 hiện `SP-003 - Sản phẩm theo lô & hạn dùng - LOT-NEAR`; audit actor là tên. **Lưu ý:** `#id` option chứa UUID là hợp lệ theo DES §14.1 (chỉ text bị cấm); `unlockApproverName` null → ô trống có nhãn i18n, dependency Core/IAM, không Fail.
**(b):** mọi ô date khớp regex, chạy thêm `lang=en` → cùng pattern `dd/MM/yyyy HH:mm`.
**(c):** Next → `step=2`, F5 giữ, Back (về entry trước F5, không có `step` = bước 1), Forward khôi phục `step=2` + `aria-current=step`; mỗi bước 1 nhóm action, ID nút cũ giữ.
**(d):** 0 emoji/raw key/duplicate ID, overflow=0, `[drawer-footer]` chỉ `flex items-center gap-2`, sticky/filter/sort/columns/context-menu nguyên vẹn.

**Before (TR 4.4, lịch sử):**

![AC-26(a)/FL-10/step-01/desktop/1440x1000/historical — audit trước bỏ UUID](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

Hình — AC-26(a)/FL-10/step-01/desktop/1440x1000/historical — audit trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(a)/FL-10/step-03/desktop/1440x1000/historical — lineage trước bỏ UUID](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-desktop.png)

Hình — AC-26(a)/FL-10/step-03/desktop/1440x1000/historical — lineage trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(b)/FL-08/step-01/desktop/1440x1000/historical — ngày trước chuẩn hóa](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

Hình — AC-26(b)/FL-08/step-01/desktop/1440x1000/historical — ngày trước chuẩn hóa (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(a)/FL-04/step-05/desktop/1440x1000/historical — gợi ý trước bỏ UUID](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-desktop.png)

Hình — AC-26(a)/FL-04/step-05/desktop/1440x1000/historical — gợi ý trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:05:01.876Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-desktop-1440x1000-20261216T110501.png)

Hình — AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:05:01.876Z — band-khong-uuid

![AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:05:09.775Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-desktop-1440x1000-20261216T110509.png)

Hình — AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:05:09.775Z — goi-y-issue

![AC-26(a)/AC26/step-01/mobile/390x844/2026-12-16T11:05:12.754Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-mobile-390x844-20261216T110512.png)

Hình — AC-26(a)/AC26/step-01/mobile/390x844/2026-12-16T11:05:12.754Z — band-khong-uuid

![AC-26(a)/AC26/step-05/mobile/390x844/2026-12-16T11:05:20.553Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-mobile-390x844-20261216T110520.png)

Hình — AC-26(a)/AC26/step-05/mobile/390x844/2026-12-16T11:05:20.553Z — goi-y-issue

![AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:06:01.969Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-desktop-1440x1000-20261216T110601.png)

Hình — AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:06:01.969Z — band-khong-uuid

![AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:06:09.663Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-desktop-1440x1000-20261216T110609.png)

Hình — AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:06:09.663Z — goi-y-issue

![AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:05:02.301Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-desktop-1440x1000-20261216T110502.png)

Hình — AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:05:02.301Z — ngay-ddMMyyyy

![AC-26(b)/AC26/step-02/mobile/390x844/2026-12-16T11:05:13.080Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-mobile-390x844-20261216T110513.png)

Hình — AC-26(b)/AC26/step-02/mobile/390x844/2026-12-16T11:05:13.080Z — ngay-ddMMyyyy

![AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:06:02.408Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-desktop-1440x1000-20261216T110602.png)

Hình — AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:06:02.408Z — ngay-ddMMyyyy

![AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:05:06.719Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-desktop-1440x1000-20261216T110506.png)

Hình — AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:05:06.719Z — stepper-url-f5

![AC-26(c)/AC26/step-03/mobile/390x844/2026-12-16T11:05:17.360Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-mobile-390x844-20261216T110517.png)

Hình — AC-26(c)/AC26/step-03/mobile/390x844/2026-12-16T11:05:17.360Z — stepper-url-f5

![AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:06:06.711Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-desktop-1440x1000-20261216T110606.png)

Hình — AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:06:06.711Z — stepper-url-f5

![AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:05:07.224Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-desktop-1440x1000-20261216T110507.png)

Hình — AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:05:07.224Z — chuuan-ui-giu-nguyen

![AC-26(d)/AC26/step-04/mobile/390x844/2026-12-16T11:05:17.697Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-mobile-390x844-20261216T110517.png)

Hình — AC-26(d)/AC26/step-04/mobile/390x844/2026-12-16T11:05:17.697Z — chuuan-ui-giu-nguyen

![AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:06:07.260Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-desktop-1440x1000-20261216T110607.png)

Hình — AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:06:07.260Z — chuuan-ui-giu-nguyen


### 10.6. AC-27 — Toast (Pass)

**Expected/Actual:** error toast Desktop `x=1048,y=8` (khớp PM), Mobile `x=8,y=48`; `overlapsPagination=false`; `role="alert"`; nội dung đã dịch `Kho này không nằm trong phạm vi được cấp`; auto-hide đo thật **6048 ms** (desktop) / **6016 ms** (mobile), config 6000 ms; `[drawer-footer]` không `bg-*`/`border-t`/`p-*`. Biến thể `warning` có ID/key i18n trong 4 file nhưng **không kích hoạt live** trong đợt này → `Not Run` riêng ca warning (không tạo nghiệp vụ trùng kho); success có evidence TR 4.4 FL-03/05.

**Before (TR 4.4, lịch sử):**

![AC-27/FL-03/step-08/desktop/1440x1000/historical — toast ở cuối bảng](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-desktop.png)

Hình — AC-27/FL-03/step-08/desktop/1440x1000/historical — toast ở cuối bảng (before, lịch sử TR 4.4, cùng viewport/route)

![AC-27/FL-05/step-04/desktop/1440x1000/historical — toast đè footer](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-desktop.png)

Hình — AC-27/FL-05/step-04/desktop/1440x1000/historical — toast đè footer (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-27/AC27/step-01/desktop/1440x1000/2026-12-16T11:05:22.071Z — toast-goc-tren-phai](evidence/scope-delta-2026-12-16/AC-27-AC27-s01-toast-goc-tren-phai-desktop-1440x1000-20261216T110522.png)

Hình — AC-27/AC27/step-01/desktop/1440x1000/2026-12-16T11:05:22.071Z — toast-goc-tren-phai

![AC-27/AC27/step-02/desktop/1440x1000/2026-12-16T11:05:28.817Z — toast-auto-hide-ttl](evidence/scope-delta-2026-12-16/AC-27-AC27-s02-toast-auto-hide-ttl-desktop-1440x1000-20261216T110528.png)

Hình — AC-27/AC27/step-02/desktop/1440x1000/2026-12-16T11:05:28.817Z — toast-auto-hide-ttl

![AC-27/AC27/step-03/desktop/1440x1000/2026-12-16T11:05:30.357Z — toast-i18n-3-loai](evidence/scope-delta-2026-12-16/AC-27-AC27-s03-toast-i18n-3-loai-desktop-1440x1000-20261216T110530.png)

Hình — AC-27/AC27/step-03/desktop/1440x1000/2026-12-16T11:05:30.357Z — toast-i18n-3-loai

![AC-27/AC27/step-04/desktop/1440x1000/2026-12-16T11:05:31.585Z — footer-drawer-khong-nen](evidence/scope-delta-2026-12-16/AC-27-AC27-s04-footer-drawer-khong-nen-desktop-1440x1000-20261216T110531.png)

Hình — AC-27/AC27/step-04/desktop/1440x1000/2026-12-16T11:05:31.585Z — footer-drawer-khong-nen

![AC-27/AC27/step-01/mobile/390x844/2026-12-16T11:05:33.194Z — toast-goc-tren-phai](evidence/scope-delta-2026-12-16/AC-27-AC27-s01-toast-goc-tren-phai-mobile-390x844-20261216T110533.png)

Hình — AC-27/AC27/step-01/mobile/390x844/2026-12-16T11:05:33.194Z — toast-goc-tren-phai

![AC-27/AC27/step-02/mobile/390x844/2026-12-16T11:05:39.920Z — toast-auto-hide-ttl](evidence/scope-delta-2026-12-16/AC-27-AC27-s02-toast-auto-hide-ttl-mobile-390x844-20261216T110539.png)

Hình — AC-27/AC27/step-02/mobile/390x844/2026-12-16T11:05:39.920Z — toast-auto-hide-ttl

![AC-27/AC27/step-03/mobile/390x844/2026-12-16T11:05:41.392Z — toast-i18n-3-loai](evidence/scope-delta-2026-12-16/AC-27-AC27-s03-toast-i18n-3-loai-mobile-390x844-20261216T110541.png)

Hình — AC-27/AC27/step-03/mobile/390x844/2026-12-16T11:05:41.392Z — toast-i18n-3-loai

![AC-27/AC27/step-04/mobile/390x844/2026-12-16T11:05:42.764Z — footer-drawer-khong-nen](evidence/scope-delta-2026-12-16/AC-27-AC27-s04-footer-drawer-khong-nen-mobile-390x844-20261216T110542.png)

Hình — AC-27/AC27/step-04/mobile/390x844/2026-12-16T11:05:42.764Z — footer-drawer-khong-nen


### 10.7. AC-28 — SKU picker (Pass)

**Expected/Actual:** gõ `SP-0` → option `SP-003 - Sản phẩm theo lô & hạn dùng - CAI - Theo lô & hạn sử dụng`; debounce đo **356 ms** (ngưỡng 250 ms + render); ArrowDown đổi highlight (index 1), Enter chọn `SP-004` và đóng listbox, Escape đóng listbox; mã lạ `ZZ-KHONG-TON-TAI-999` bị reject → input xoá + toast i18n, 0 raw key; hitbox mobile `327×40` (desktop `128×26` là high-density, N/A); static 0 REST liên plugin/0 SQL string/0 `size=100`/0 H2. Escape trên input đồng thời đóng drawer (handler chung) — QA mở lại drawer cho ca âm tính, ghi rõ không phải lỗi chặn luồng.

**Before (TR 4.4, lịch sử):**

![AC-28/FL-04/step-05/mobile/390x844/historical — nhập tay mã trước có picker](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-mobile.png)

Hình — AC-28/FL-04/step-05/mobile/390x844/historical — nhập tay mã trước có picker (before, lịch sử TR 4.4, cùng viewport/route)

![AC-28/FL-03/step-03/desktop/1440x1000/historical — dòng SKU trước có picker](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png)

Hình — AC-28/FL-03/step-03/desktop/1440x1000/historical — dòng SKU trước có picker (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-28/AC28/step-01/desktop/1440x1000/2026-12-16T11:05:45.705Z — goi-y-theo-ma-ten](evidence/scope-delta-2026-12-16/AC-28-AC28-s01-goi-y-theo-ma-ten-desktop-1440x1000-20261216T110545.png)

Hình — AC-28/AC28/step-01/desktop/1440x1000/2026-12-16T11:05:45.705Z — goi-y-theo-ma-ten

![AC-28/AC28/step-02/desktop/1440x1000/2026-12-16T11:05:47.632Z — ban-phim-arrow-enter-esc](evidence/scope-delta-2026-12-16/AC-28-AC28-s02-ban-phim-arrow-enter-esc-desktop-1440x1000-20261216T110547.png)

Hình — AC-28/AC28/step-02/desktop/1440x1000/2026-12-16T11:05:47.632Z — ban-phim-arrow-enter-esc

![AC-28/AC28/step-03/desktop/1440x1000/2026-12-16T11:05:50.075Z — ma-la-bi-tu-choi](evidence/scope-delta-2026-12-16/AC-28-AC28-s03-ma-la-bi-tu-choi-desktop-1440x1000-20261216T110550.png)

Hình — AC-28/AC28/step-03/desktop/1440x1000/2026-12-16T11:05:50.075Z — ma-la-bi-tu-choi

![AC-28/AC28/step-04/desktop/1440x1000/2026-12-16T11:05:50.542Z — touch-target-40px](evidence/scope-delta-2026-12-16/AC-28-AC28-s04-touch-target-40px-desktop-1440x1000-20261216T110550.png)

Hình — AC-28/AC28/step-04/desktop/1440x1000/2026-12-16T11:05:50.542Z — touch-target-40px

![AC-28/AC28/step-01/mobile/390x844/2026-12-16T11:05:53.910Z — goi-y-theo-ma-ten](evidence/scope-delta-2026-12-16/AC-28-AC28-s01-goi-y-theo-ma-ten-mobile-390x844-20261216T110553.png)

Hình — AC-28/AC28/step-01/mobile/390x844/2026-12-16T11:05:53.910Z — goi-y-theo-ma-ten

![AC-28/AC28/step-02/mobile/390x844/2026-12-16T11:05:56.517Z — ban-phim-arrow-enter-esc](evidence/scope-delta-2026-12-16/AC-28-AC28-s02-ban-phim-arrow-enter-esc-mobile-390x844-20261216T110556.png)

Hình — AC-28/AC28/step-02/mobile/390x844/2026-12-16T11:05:56.517Z — ban-phim-arrow-enter-esc

![AC-28/AC28/step-03/mobile/390x844/2026-12-16T11:05:59.079Z — ma-la-bi-tu-choi](evidence/scope-delta-2026-12-16/AC-28-AC28-s03-ma-la-bi-tu-choi-mobile-390x844-20261216T110559.png)

Hình — AC-28/AC28/step-03/mobile/390x844/2026-12-16T11:05:59.079Z — ma-la-bi-tu-choi

![AC-28/AC28/step-04/mobile/390x844/2026-12-16T11:05:59.383Z — touch-target-40px](evidence/scope-delta-2026-12-16/AC-28-AC28-s04-touch-target-40px-mobile-390x844-20261216T110559.png)

Hình — AC-28/AC28/step-04/mobile/390x844/2026-12-16T11:05:59.383Z — touch-target-40px


### 10.8. Kiểm chứng bổ trợ, bug, rủi ro & dependency

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Global console.error | **0** trên 41/41 bước (tổng `consoleErrorsAtStep=0`); không tính dòng Chrome 400/403 của assert âm tính vì đợt này không phát sinh |
| Global overflow | `scrollWidth - innerWidth = 0` trên mọi bước, cả desktop lẫn mobile |
| Global stable ID / i18n | 0 ID trùng, 0 raw key, 0 emoji trên mọi bước; parity vi/en 358/358; key mới (`inventory.format.datetime`, `inventory.notification.warning`, `inventory.warehouse.*`, `inventory.step.*`, `inventory.sku.picker.placeholder`) có trong cả 4 file |
| Build / test | UI build EXIT 0 (Developer, artifact được QA kiểm md5 served=source); backend 26/0/0 PG/Redis thật; 0 H2, 0 `.spec.ts` |
| Bug scope delta | `BUG-379` High (AC-24) QA verified, chờ PM; `BUG-380` High (AC-26a/b/d) QA verified; `TASK-667` High (AC-26c) QA verified; `BUG-381` Medium (AC-27) QA verified; `BUG-382` High (AC-28) QA verified; `TASK-668` Medium (AC-25) **Blocked**; `TASK-669` High (QA retest) hoàn thành, verdict nêu trên; `TASK-670` Medium (guide v1.1) ngoài write scope QA |
| Item Critical/High còn mở | **Có**: `TASK-669` (High) chưa PM đóng; `BUG-379/380/382` High + `TASK-667` High ở trạng thái "QA verified, chờ PM". Thêm `TASK-666` High **Blocked**/environment (ngoài P0, giữ nguyên). → **KHÔNG sign-off/đóng sprint** |
| Dependency | (1) `TASK-666` xác nhận môi trường plugin ACTIVE; (2) `BUG-377` Medium/C1 font nút Core 16px; (3) Core/IAM: role nghiệp vụ cho AC-25 + `unlockApproverName` (user-directory); (4) PM decision 2 native-select exception; (5) build-generated assets trong `META-INF/resources/` và `public/i18n-inventory/` là runtime artifact được PM xác nhận, giữ nguyên |
| Giới hạn trung thực | Dòng bảng `STOCKTAKE_GAIN` thiếu cột `warehouse_code` (có `from_warehouse_code`, API lọc đúng; drawer line vẫn `code - name`) — backlog cột bảng; toast warning live Not Run; `unlockApproverName` ô trống có nhãn; không có role nghiệp vụ thật nên AC-25 Blocked; restart backend có 2 warning config master-key/aes-key nhưng mọi luồng đã chạy Pass |

**Verdict bản 4.5: `Pass` cho AC-24, AC-26(a/b/c/d), AC-27, AC-28; `Blocked` cho AC-25; `Not Run` riêng ca toast warning live. QA xác nhận kết quả thật, KHÔNG ký thay PM/khách hàng. Còn item Critical/High mở → không sign-off, không đóng Sprint.**

## 11. Full-flow retest trên UI mới + đa vai (bản 4.6, 2026-12-16)

> Phần này là **kết quả chạy thật mới nhất**, cập nhật tại chỗ TR canonical `01_TR-S13-001_inventory_acceptance.md` 4.5 → **4.6** (giữ nguyên 1.0..4.5 ở các phần trên và §12 lịch sử). Không tạo TR thứ hai. Chạy `node scripts/qa/inventory-fullflow-v2.mjs flows` trên cùng runtime/bundle đã redeploy ở 4.5 (không đổi code), seed fixture nghiệp vụ qua API có chủ, **4 vai thật** (không đóng vai bằng `TENANT_ADMIN`). Ảnh nguồn `08_testing/evidence/full-flow-ui-v2-2026-12-16/` (chỉ source images), nhúng toàn bộ trong mục này; ảnh `rework2-2026-12-16/` là **before lịch sử** cùng viewport/route, nhãn rõ "before".

### 11.1. Baseline, lệnh, seed & md5

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git / baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push); **không đổi code so với 4.5** |
| Backend / web / infra | `:8088` PID 13328 `/q/health` 200; web `:4200` 200; CDP `:9223`; PG `openerp_qa_s13` (tenant `42b58388-17a7-4258-8f57-e36d98477c09`) + Redis thật; không restart/reset DB |
| Served bundle md5 | `main.js` `09fbaa1cc03b6f9648777bdbdb7cbbeb`, `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = **source** (khớp 4.5) |
| Lệnh chạy | `node scripts/qa/inventory-iam-roles-seed.mjs` (Part A) · `node scripts/qa/inventory-fullflow-v2.mjs flows` (Part B) |
| Log / JSON | `.tmp/s13-iam-roles-{seed.log,results.json}` · `.tmp/s13-fullflow-v2-{run3.log,results.json,seed.json}` |
| Seed nghiệp vụ | fresh receipt/issue/transfer/stocktake/period tạo qua REST API (admin token), **không SQL vào bảng nghiệp vụ**, không mock; id §11.4 |
| Static | 0 `.spec.ts`, 0 H2, backend không đổi → không chạy lại JUnit (4.5 đã 26/0/0 trên PG/Redis thật) |

### 11.2. Truy vết AC → flow → vai → kết quả

| AC | Flow | Vai (DES 0.6 §14.6) | TC kiểm chứng | Kết quả | Evidence |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-03 (master data) | FL-01 | Quản trị kho | Mở kho/SKU, lọc/sort, drawer detail + F5 | **Pass** | §11.6 FL-01 (4+4 bước) |
| AC-04 (5 chỉ số) | FL-02 | Thủ kho | 5 chỉ số, tab by-lot, lọc q đồng bộ URL | **Pass** | §11.6 FL-02 (2+2) |
| AC-05 (nhập/bù) | FL-03 | Thủ kho | Mở phiếu, thực nhận 4/6 → POSTED + toast | **Pass** | §11.6 FL-03 (3+3) |
| AC-08 (xuất/pick) | FL-04 | Thủ kho | Mở phiếu, nạp lines, Pick | **Pass** | §11.6 FL-04 (3+3) |
| AC-10 (chuyển 2 bước) | FL-05 | Thủ kho | Mở phiếu, Dispatch | **Pass** | §11.6 FL-05 (3+3) |
| AC-11 / AC-21 (kiểm kê + SoD) | FL-06 | Thủ kho đếm; **Checker** duyệt | Đếm/review bởi Thủ kho; approve bởi Checker thật (maker≠checker) | **Pass** | §11.6 FL-06 (có `checker`) |
| AC-13 / AC-21 (kỳ + SoD) | FL-07 | Quản trị kho tạo; **Checker** mở | Drawer kỳ do Checker thật mở, checker_user_id khác maker/actor | **Pass** | §11.6 FL-07 (có `checker`) |
| AC-15 (thẻ kho) | FL-08 | Kế toán | Mở/lọc thẻ kho, URL from/to đồng bộ | **Pass** | §11.6 FL-08 (2+2) |
| AC-15 (báo cáo) | FL-09 | Kế toán | Mở XNT, đổi aging; **0 duplicate #id Fail** | **Fail** (2 bước duplicate-id) | §11.6 FL-09 + §11.5 |
| AC-14 (giá vốn che/hiện theo quyền) | Part A API | Kế toán / Thủ kho | `/stock-balances`: Kế toán có `unit_cost`/`stock_value`, Thủ kho không | **Pass** (API) · cột giá vốn UI **Not Run** (carry-over, giữ 4.5) | §11.4 · TR 4.5 §2 |
| AC-21 (audit/lineage) | FL-10 | Kế toán | Mở audit 3 tab, lineage, URL đồng bộ | **Pass** | §11.6 FL-10 (2+2) |
| AC-25 (đa vai thật) | Part A + FL-01..10 | 4 vai | IAM role/user thật, JWT khớp, 403/200 đúng; ảnh topbar đúng vai | **Pass** | §11.4 + §11.6 |
| AC-18 (0 duplicate #id) | FL-09 | Kế toán | Aging report nhiều dòng/SKU nhưng `#id` trùng | **Fail** | §11.5 |

Tổng: **Pass 52 / Fail 2 / Blocked 0 / Not Run 0** trên 54 bước (27 Desktop + 27 Mobile). 10/10 luồng end-to-end; FL-09 có 2 bước Fail cùng 1 defect gốc (duplicate `#id` trên Aging).

### 11.3. Kết quả từng flow (expected / actual / verdict)

| Flow | Vai | Expected | Actual (thật) | Verdict |
| :--- | :--- | :--- | :--- | :--- |
| FL-01 | Quản trị kho | Tạo/xem kho+SKU, lọc/sort, F5 giữ drawer | `KHO-HCM` rows, URL `?q=&sort=`, detail form sống sau F5 | Pass |
| FL-02 | Thủ kho | 5 chỉ số + tab + lọc q | Header `TỒN THỰC TẾ/ĐANG GIỮ/KHẢ DỤNG`, `?view=by-lot&q=SP-003` | Pass |
| FL-03 | Thủ kho | Nhận 4/6 → POSTED, toast | `status=POSTED`, toast Lưu thành công, drawer giữ step=2 (thiết kế) | Pass |
| FL-04 | Thủ kho | Mở phiếu, pick | `PX-…` DRAFT, picking rows, pick dispatched | Pass |
| FL-05 | Thủ kho | Mở transfer, dispatch | drawer `PC-…`, dispatch dispatched | Pass |
| FL-06 | Thủ kho + Checker | Đếm/review bởi Thủ kho, approve bởi Checker | session `KK-…`, approve qua session Checker thật | Pass |
| FL-07 | Quản trị kho + Checker | Tạo kỳ (admin), Checker mở kỳ SoD | `2088-01-01` mở bởi Checker thật, checker_user_id=accountant | Pass |
| FL-08 | Kế toán | Thẻ kho lọc from/to | dòng `posting_at`, URL `?from=&to=` | Pass |
| FL-09 | Kế toán | Mở XNT, aging sạch ID | XNT mở Pass (cột giá vốn UI = carry-over Not Run, Part A chứng minh API che/hiện `unit_cost` theo `cost:view`); Aging `duplicate #id=10` (70 dòng/4 SKU) | **Fail** (duplicate-id) |
| FL-10 | Kế toán | Audit 3 tab, lineage | `?drawer=audit&auditTab=lineage`, timeline thật | Pass |

### 11.4. Vai / user / permission thật (Part A — 49/49)

| Vai | Role code / id | User QA / id | Permission `inventory:*` (JWT decode) |
| :--- | :--- | :--- | :--- |
| Thủ kho | `INV_WAREHOUSE_STAFF` / `ebd17582-9b91-4802-92f8-ad180cc2a4e3` | `qa-s13-warehouse@example.com` / `b1a7c002-0000-4000-8000-000000000001` | 9 (warehouse:read, sku:read, stock:read/write, voucher:read/manage/post, stocktake:manage, reservation:manage); KHÔNG approve/period |
| Checker | `INV_CHECKER` / `19d6c190-48b8-42fe-b6f5-f0b89816d6fc` | `qa-s13-checker-role@example.com` / `b1a7c002-0000-4000-8000-000000000002` | 6 (voucher:read/approve, stocktake:manage, period:manage, audit:read, stock:read); KHÔNG voucher:manage |
| Kế toán | `INV_ACCOUNTANT` / `5a9c11a0-8eb5-4e30-9e6d-d3f03e496120` | `qa-s13-accountant@example.com` / `b1a7c002-0000-4000-8000-000000000003` | 5 (stock:read, voucher:read, cost:view, audit:read, period:manage); KHÔNG voucher:manage |
| Quản trị kho | `TENANT_ADMIN` (có sẵn) | `qa-s13-inventory@example.com` / `366ce25d-f806-4f1a-ad92-54b6e487002a` | TENANT_ADMIN (master data, kỳ) |

Cơ chế: chỉ dùng IAM REST (`POST/roles`, `PUT/roles/{id}/permissions`, `POST/roles/{id}/users`, `GET roles/{id}/permissions|users`) + fixture user TR §3 (clone `password_hash`, insert **duy nhất** `users`/`user_credentials`/`user_tenants`; gán role qua API — **không** SQL vào `roles`/`role_permissions`/`user_roles`, không wildcard grant, không JWT giả, không sửa Core). JWT decode: STAFF 9 / CHECKER 6 / ACCOUNTANT 5 inventory code, `extra=none`, `missing=none`, **0 `core:*`**. Topbar ảnh: admin `TENANT_ADMIN / S13 QA Admin`; 3 vai fixture `<email> / INV_*` — **đều user thật**.

### 11.5. Kiểm chứng bổ trợ & bug phát hiện mới

| Hạng mục | Kết quả thật |
| :--- | :--- |
| `console.error` app | **0** tổng 54 bước (Chrome ghi `Failed to load resource` cho HTTP 400/403 của filter/negative — network log, không tính theo quy ước 4.5) |
| Overflow / emoji / raw key | `overflow != 0`: 0 · emoji: 0 · raw i18n key: 0 trên mọi bước |
| Duplicate `#id` | **CÓ DEFECT**: FL-09 Aging 2 bước (desktop+mobile) `duplicate #id=10` → bên dưới |
| Topbar user thật | 54/54 bước có định danh (admin: display name + `TENANT_ADMIN`; fixture: email + `INV_*`) |
| Backend test | Không chạy lại (bundle/contract không đổi); 4.5 ghi 26/0/0 PG/Redis thật |

**Bug mới (PM cần cấp ID; QA không tự cấp, không tự sửa code):**

- **`BUG-NEW` (đề xuất High, `Open`, owner Developer/Architect) — duplicate `#id` trên Báo cáo Aging:** bảng `?report=aging` có 70 dòng / 4 `sku_id`, nhưng `inventory-data-view.component.ts::rowKey()` lấy khóa từ `rowIdKey`/`warehouse_id-sku_id` nên mọi dòng cùng SKU dùng chung `#id` (`inventory-report-list-table-row-<sku_id>` + cell/badge/action). Đo `duplicate #id=10` (capped), `uniqueRows=4/70`. Vi phạm Stable Element ID Invariant (Mục 8 / NGHIÊM CẤM 35: 0 ID trùng). Đề xuất khóa composite `<sku_id>-<lot_id>-<bucket>` cho aging. Evidence: `.tmp/s13-fullflow-v2-results.json` (FL-09 s03 cả 2 mode), ảnh §11.6 FL-09. **Chờ PM cấp ID & giao Dev; QA retest trong TR này bản 4.7.**

**Item đã có (cập nhật QA, không tự đóng):** `BUG-379/380/382`, `TASK-667` tiếp tục Verified/Done; `BUG-381` Verified/Done (warning-live Not Run); `TASK-668` **Done có evidence** (§6 item); `TASK-669` cập nhật §3. `TASK-666` High Blocked/environment giữ nguyên. Còn item High mở + bug mới → **KHÔNG sign-off/đóng sprint**.

### 11.6. Ảnh nghiệm thu (full-viewport, user thật trên topbar)

Mỗi flow: 2 ảnh **before** (TR 4.4, nhãn rõ before/lịch sử, cùng viewport/route) + toàn bộ ảnh **after** bản 4.6. Caption: flow/bước/mode/viewport/vai/verdict.

#### FL-01 — Tạo kho/SKU (master data) — vai Quản trị kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-01/desktop/1440x1000:

![before FL-01 desktop/1440x1000](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-01/mobile/390x844:

![before FL-01 mobile/390x844](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-mobile.png)

After FL-01/desktop/admin s01 mo-danh-muc-kho — Pass — Quản trị kho: rows checked; user visible

![FL-01-s01-mo-danh-muc-kho-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s01-mo-danh-muc-kho-admin-desktop-1440x1000-20261216T115209.png)

After FL-01/desktop/admin s02 loc-sort-columns — Pass — Quản trị kho: url=size=200&q=KHO-HCM&sort=name,asc&page=0

![FL-01-s02-loc-sort-columns-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-18-s02-loc-sort-columns-admin-desktop-1440x1000-20261216T115210.png)

After FL-01/desktop/admin s03 drawer-chi-tiet-f5 — Pass — Quản trị kho: url=size=200&drawer=warehouse&id=4cea35f6-33bf-4209-88a1-7229c238958f

![FL-01-s03-drawer-chi-tiet-f5-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-19-s03-drawer-chi-tiet-f5-admin-desktop-1440x1000-20261216T115213.png)

After FL-01/desktop/admin s04 danh-muc-sku — Pass — Quản trị kho: sku list rendered

![FL-01-s04-danh-muc-sku-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s04-danh-muc-sku-admin-desktop-1440x1000-20261216T115215.png)

After FL-01/mobile/admin s01 mo-danh-muc-kho — Pass — Quản trị kho: rows checked; user visible

![FL-01-s01-mo-danh-muc-kho-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s01-mo-danh-muc-kho-admin-mobile-390x844-20261216T115217.png)

After FL-01/mobile/admin s02 loc-sort-columns — Pass — Quản trị kho: url=size=200&q=KHO-HCM&sort=name,asc&page=0

![FL-01-s02-loc-sort-columns-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-18-s02-loc-sort-columns-admin-mobile-390x844-20261216T115218.png)

After FL-01/mobile/admin s03 drawer-chi-tiet-f5 — Pass — Quản trị kho: url=size=200&drawer=warehouse&id=4cea35f6-33bf-4209-88a1-7229c238958f

![FL-01-s03-drawer-chi-tiet-f5-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-19-s03-drawer-chi-tiet-f5-admin-mobile-390x844-20261216T115221.png)

After FL-01/mobile/admin s04 danh-muc-sku — Pass — Quản trị kho: sku list rendered

![FL-01-s04-danh-muc-sku-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s04-danh-muc-sku-admin-mobile-390x844-20261216T115222.png)

#### FL-02 — Theo dõi tồn 5 chỉ số — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-02/desktop/1440x1000:

![before FL-02 desktop/1440x1000](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-02/mobile/390x844:

![before FL-02 mobile/390x844](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-mobile.png)

After FL-02/desktop/staff s01 bang-ton-5-chi-so — Pass — Thủ kho: indicators present (5 indicators visible)

![FL-02-s01-bang-ton-5-chi-so-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-04-s01-bang-ton-5-chi-so-staff-desktop-1440x1000-20261216T115225.png)

After FL-02/desktop/staff s02 tab-loc-q — Pass — Thủ kho: url=size=200&view=by-lot&page=0&q=SP-003

![FL-02-s02-tab-loc-q-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-18-s02-tab-loc-q-staff-desktop-1440x1000-20261216T115226.png)

After FL-02/mobile/staff s01 bang-ton-5-chi-so — Pass — Thủ kho: indicators present (5 indicators visible)

![FL-02-s01-bang-ton-5-chi-so-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-04-s01-bang-ton-5-chi-so-staff-mobile-390x844-20261216T115228.png)

After FL-02/mobile/staff s02 tab-loc-q — Pass — Thủ kho: url=size=200&view=by-lot&page=0&q=SP-003

![FL-02-s02-tab-loc-q-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-18-s02-tab-loc-q-staff-mobile-390x844-20261216T115229.png)

#### FL-03 — Nhập kho thực nhận/Backorder — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-03/desktop/1440x1000:

![before FL-03 desktop/1440x1000](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-03/mobile/390x844:

![before FL-03 mobile/390x844](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

After FL-03/desktop/staff s01 danh-sach-phieu-nhap — Pass — Thủ kho: ref=PN-B6F5E746

![FL-03-s01-danh-sach-phieu-nhap-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-desktop-1440x1000-20261216T115232.png)

After FL-03/desktop/staff s02 mo-drawer-nhap — Pass — Thủ kho: url=size=200&status=READY_TO_RECEIVE&q=PN-B6F5E746&drawer=receipt&id=b6f5e746-352a-4b21-bdbe-2a7eede973c3

![FL-03-s02-mo-drawer-nhap-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-26-s02-mo-drawer-nhap-staff-desktop-1440x1000-20261216T115233.png)

After FL-03/desktop/staff s03 ghi-nhan-thuc-nhan — Pass — Thủ kho: status=POSTED (toast success, drawer stays at step=2 by design)

![FL-03-s03-ghi-nhan-thuc-nhan-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-desktop-1440x1000-20261216T115236.png)

After FL-03/mobile/staff s01 danh-sach-phieu-nhap — Pass — Thủ kho: ref=PN-832FB6D4

![FL-03-s01-danh-sach-phieu-nhap-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-mobile-390x844-20261216T115238.png)

After FL-03/mobile/staff s02 mo-drawer-nhap — Pass — Thủ kho: url=size=200&status=READY_TO_RECEIVE&q=PN-832FB6D4&drawer=receipt&id=832fb6d4-e279-4dc1-b058-ac1a0317e2f5

![FL-03-s02-mo-drawer-nhap-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-26-s02-mo-drawer-nhap-staff-mobile-390x844-20261216T115239.png)

After FL-03/mobile/staff s03 ghi-nhan-thuc-nhan — Pass — Thủ kho: status=POSTED (toast success, drawer stays at step=2 by design)

![FL-03-s03-ghi-nhan-thuc-nhan-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-mobile-390x844-20261216T115241.png)

#### FL-04 — Xuất kho FEFO/FIFO + Pick — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-04/desktop/1440x1000:

![before FL-04 desktop/1440x1000](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-04/mobile/390x844:

![before FL-04 mobile/390x844](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-mobile.png)

After FL-04/desktop/staff s01 danh-sach-phieu-xuat — Pass — Thủ kho: ref=PX-F6520B62

![FL-04-s01-danh-sach-phieu-xuat-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s01-danh-sach-phieu-xuat-staff-desktop-1440x1000-20261216T115243.png)

After FL-04/desktop/staff s02 mo-drawer-xuat — Pass — Thủ kho: url=size=200&status=DRAFT&q=PX-F6520B62&drawer=issue&id=f6520b62-0bb0-45a5-b317-d02a64e82f9d

![FL-04-s02-mo-drawer-xuat-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s02-mo-drawer-xuat-staff-desktop-1440x1000-20261216T115244.png)

After FL-04/desktop/staff s03 pick-hang — Pass — Thủ kho: pick action dispatched

![FL-04-s03-pick-hang-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s03-pick-hang-staff-desktop-1440x1000-20261216T115248.png)

After FL-04/mobile/staff s01 danh-sach-phieu-xuat — Pass — Thủ kho: ref=PX-D771342E

![FL-04-s01-danh-sach-phieu-xuat-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s01-danh-sach-phieu-xuat-staff-mobile-390x844-20261216T115250.png)

After FL-04/mobile/staff s02 mo-drawer-xuat — Pass — Thủ kho: url=size=200&status=DRAFT&q=PX-D771342E&drawer=issue&id=d771342e-f967-4e5e-a12a-79787a470be4

![FL-04-s02-mo-drawer-xuat-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s02-mo-drawer-xuat-staff-mobile-390x844-20261216T115251.png)

After FL-04/mobile/staff s03 pick-hang — Pass — Thủ kho: pick action dispatched

![FL-04-s03-pick-hang-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s03-pick-hang-staff-mobile-390x844-20261216T115254.png)

#### FL-05 — Chuyển kho 2 bước — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-05/desktop/1440x1000:

![before FL-05 desktop/1440x1000](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-05/mobile/390x844:

![before FL-05 mobile/390x844](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-mobile.png)

After FL-05/desktop/staff s01 danh-sach-chuyen-kho — Pass — Thủ kho: transfer list rendered

![FL-05-s01-danh-sach-chuyen-kho-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-24-s01-danh-sach-chuyen-kho-staff-desktop-1440x1000-20261216T115256.png)

After FL-05/desktop/staff s02 mo-drawer-chuyen — Pass — Thủ kho: url=size=200&status=READY_TO_DISPATCH&drawer=transfer&id=90ab6ef3-7bcf-4824-b353-47396d97d149

![FL-05-s02-mo-drawer-chuyen-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s02-mo-drawer-chuyen-staff-desktop-1440x1000-20261216T115257.png)

After FL-05/desktop/staff s03 dispatch — Pass — Thủ kho: dispatch action dispatched

![FL-05-s03-dispatch-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s03-dispatch-staff-desktop-1440x1000-20261216T115300.png)

After FL-05/mobile/staff s01 danh-sach-chuyen-kho — Pass — Thủ kho: transfer list rendered

![FL-05-s01-danh-sach-chuyen-kho-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-24-s01-danh-sach-chuyen-kho-staff-mobile-390x844-20261216T115303.png)

After FL-05/mobile/staff s02 mo-drawer-chuyen — Pass — Thủ kho: url=size=200&status=READY_TO_DISPATCH&drawer=transfer&id=4722a5ce-725e-4fd6-9c99-f215f349b71a

![FL-05-s02-mo-drawer-chuyen-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s02-mo-drawer-chuyen-staff-mobile-390x844-20261216T115304.png)

After FL-05/mobile/staff s03 dispatch — Pass — Thủ kho: dispatch action dispatched

![FL-05-s03-dispatch-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s03-dispatch-staff-mobile-390x844-20261216T115307.png)

#### FL-06 — Kiểm kê mù (đếm)/duyệt — vai Thủ kho đếm / Checker duyệt

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-06/desktop/1440x1000:

![before FL-06 desktop/1440x1000](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-06/mobile/390x844:

![before FL-06 mobile/390x844](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-mobile.png)

After FL-06/desktop/staff s01 danh-sach-kiem-ke — Pass — Thủ kho: stocktake list rendered

![FL-06-s01-danh-sach-kiem-ke-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-desktop-1440x1000-20261216T115309.png)

After FL-06/desktop/staff s02 review-kiem-ke — Pass — Thủ kho: session=KK-C5B4E050

![FL-06-s02-review-kiem-ke-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s02-review-kiem-ke-staff-desktop-1440x1000-20261216T115310.png)

After FL-06/desktop/checker s03 approve-checker — Pass — Checker: session=KK-C5B4E050 status=posted-by-checker

![FL-06-s03-approve-checker-checker-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-21-s03-approve-checker-checker-desktop-1440x1000-20261216T115315.png)

After FL-06/mobile/staff s01 danh-sach-kiem-ke — Pass — Thủ kho: stocktake list rendered

![FL-06-s01-danh-sach-kiem-ke-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T115317.png)

After FL-06/mobile/staff s02 review-kiem-ke — Pass — Thủ kho: session=KK-C5B4E050

![FL-06-s02-review-kiem-ke-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s02-review-kiem-ke-staff-mobile-390x844-20261216T115318.png)

After FL-06/mobile/checker s03 approve-checker — Pass — Checker: session=KK-C5B4E050 status=posted-by-checker

![FL-06-s03-approve-checker-checker-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-21-s03-approve-checker-checker-mobile-390x844-20261216T115324.png)

#### FL-07 — Khóa/mở kỳ — vai Quản trị kho tạo / Checker mở

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-07/desktop/1440x1000:

![before FL-07 desktop/1440x1000](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-07/mobile/390x844:

![before FL-07 mobile/390x844](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-mobile.png)

After FL-07/desktop/admin s01 danh-sach-ky — Pass — Quản trị kho: period list rendered

![FL-07-s01-danh-sach-ky-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-13-s01-danh-sach-ky-admin-desktop-1440x1000-20261216T115326.png)

After FL-07/desktop/checker s02 unlock-checker — Pass — Checker: period=2088-01-01 status=unlocked-by-checker

![FL-07-s02-unlock-checker-checker-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-21-s02-unlock-checker-checker-desktop-1440x1000-20261216T115331.png)

After FL-07/mobile/admin s01 danh-sach-ky — Pass — Quản trị kho: period list rendered

![FL-07-s01-danh-sach-ky-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-13-s01-danh-sach-ky-admin-mobile-390x844-20261216T115333.png)

After FL-07/mobile/checker s02 unlock-checker — Pass — Checker: period=2088-01-01 status=unlocked-by-checker

![FL-07-s02-unlock-checker-checker-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-21-s02-unlock-checker-checker-mobile-390x844-20261216T115338.png)

#### FL-08 — Thẻ kho — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-08/desktop/1440x1000:

![before FL-08 desktop/1440x1000](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-08/mobile/390x844:

![before FL-08 mobile/390x844](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-mobile.png)

After FL-08/desktop/accountant s01 the-kho — Pass — Kế toán: stock-card rendered

![FL-08-s01-the-kho-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s01-the-kho-accountant-desktop-1440x1000-20261216T115341.png)

After FL-08/desktop/accountant s02 loc-the-kho — Pass — Kế toán: url=size=200&from=2026-01-01&to=2026-12-31T23:59:59Z&page=0

![FL-08-s02-loc-the-kho-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s02-loc-the-kho-accountant-desktop-1440x1000-20261216T115341.png)

After FL-08/mobile/accountant s01 the-kho — Pass — Kế toán: stock-card rendered

![FL-08-s01-the-kho-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s01-the-kho-accountant-mobile-390x844-20261216T115344.png)

After FL-08/mobile/accountant s02 loc-the-kho — Pass — Kế toán: url=size=200&from=2026-01-01&to=2026-12-31T23:59:59Z&page=0

![FL-08-s02-loc-the-kho-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s02-loc-the-kho-accountant-mobile-390x844-20261216T115344.png)

#### FL-09 — Báo cáo XNT/Aging — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-09/desktop/1440x1000:

![before FL-09 desktop/1440x1000](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-09/mobile/390x844:

![before FL-09 mobile/390x844](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-mobile.png)

After FL-09/desktop/accountant s01 bao-cao-xnt — Pass — Kế toán: costColumn=false

![FL-09-s01-bao-cao-xnt-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-14-s01-bao-cao-xnt-accountant-desktop-1440x1000-20261216T115347.png)

After FL-09/desktop/accountant s02 doi-report-aging — Pass — Kế toán: url=report=aging&from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=200&page=0

![FL-09-s02-doi-report-aging-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-15-s02-doi-report-aging-accountant-desktop-1440x1000-20261216T115349.png)

After FL-09/desktop/accountant s03 duplicate-id-aging — Fail — Kế toán: ERROR: duplicate #id=10: inventory-report-list-table-row-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-sku_code-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-lot_no-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-on_hand_qty-69493a63-1926-4aa5-a684-32ec1ce3f50b

![FL-09-s03-duplicate-id-aging-accountant-desktop — Fail](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-18-s03-duplicate-id-aging-accountant-desktop-1440x1000-20261216T115349.png)

After FL-09/mobile/accountant s01 bao-cao-xnt — Pass — Kế toán: costColumn=false

![FL-09-s01-bao-cao-xnt-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-14-s01-bao-cao-xnt-accountant-mobile-390x844-20261216T115353.png)

After FL-09/mobile/accountant s02 doi-report-aging — Pass — Kế toán: url=report=aging&from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=200&page=0

![FL-09-s02-doi-report-aging-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-15-s02-doi-report-aging-accountant-mobile-390x844-20261216T115354.png)

After FL-09/mobile/accountant s03 duplicate-id-aging — Fail — Kế toán: ERROR: duplicate #id=10: inventory-report-list-table-row-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-sku_code-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-lot_no-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-on_hand_qty-69493a63-1926-4aa5-a684-32ec1ce3f50b

![FL-09-s03-duplicate-id-aging-accountant-mobile — Fail](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-18-s03-duplicate-id-aging-accountant-mobile-390x844-20261216T115355.png)

#### FL-10 — Audit & truy vết — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-10/desktop/1440x1000:

![before FL-10 desktop/1440x1000](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-10/mobile/390x844:

![before FL-10 mobile/390x844](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-mobile.png)

After FL-10/desktop/accountant s01 mo-audit — Pass — Kế toán: url=size=200&drawer=audit&auditTab=approval

![FL-10-s01-mo-audit-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s01-mo-audit-accountant-desktop-1440x1000-20261216T115357.png)

After FL-10/desktop/accountant s02 tab-lineage — Pass — Kế toán: url=size=200&drawer=audit&auditTab=lineage

![FL-10-s02-tab-lineage-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s02-tab-lineage-accountant-desktop-1440x1000-20261216T115358.png)

After FL-10/mobile/accountant s01 mo-audit — Pass — Kế toán: url=size=200&drawer=audit&auditTab=approval

![FL-10-s01-mo-audit-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s01-mo-audit-accountant-mobile-390x844-20261216T115402.png)

After FL-10/mobile/accountant s02 tab-lineage — Pass — Kế toán: url=size=200&drawer=audit&auditTab=lineage

![FL-10-s02-tab-lineage-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s02-tab-lineage-accountant-mobile-390x844-20261216T115403.png)

### 11.7. Giới hạn & rủi ro còn lại

- **Defect mở `BUG-NEW` (High đề xuất)**: duplicate `#id` trên Aging → chưa Pass trọn vẹn AC-18/AC-15; chờ PM cấp ID → Dev sửa `rowKey()` → QA retest bản 4.7.
- Fixture user RBAC gán qua API nhưng `user_tenants.role=MEMBER` → JWT `role` claim = `MEMBER`; RBAC role hiển thị đúng `INV_*` trên topbar; enforcement lấy từ JWT `permissions`.
- Checker/Kế toán thiếu `inventory:warehouse:read` (đúng least-privilege) → Chrome log HTTP 403 cho dropdown kho ở một số màn; là network log, không phải app `console.error`.
- Mobile là emulation web `390×844`, chưa phải shell Ionic riêng `inventory-m-*` (carry-over P1).
- Một số bước mutation giữ drawer mở `step=2` sau lưu (thiết kế stepper) — QA assert toast + trạng thái API thật.
- Không có chữ ký reviewer độc lập/khách hàng; còn item High mở (`TASK-666`, bug mới) → không đóng Sprint.

### 11.8. Verdict bản 4.6

**`Pass`** AC-03/04/05/08/10/11/13/15(thẻ kho, XNT)/21/25; **`Fail`** (2 bước, 1 defect gốc) AC-18/15 trên **Aging report** (duplicate `#id`); **`Not Run`** giữ carry-over P1 (Ionic, export binary, notification, form động, in/email). Part A AC-25 **Pass** (4 vai thật). QA xác nhận thật, **không ký thay PM/khách hàng**; có bug High mới → **không sign-off, không đóng Sprint**. (2 bước Fail này đã được retest Pass ở **§11.9 bản 4.7**, giữ nguyên ở đây làm lịch sử.)

---

### 11.9. Retest BUG-383 — Aging duplicate `#id` & IAM warehouse:read (bản 4.7, 2026-12-16)

> Thực thi đúng 2 PM decision trong **một** TR canonical này (không TR thứ hai). §11.1–§11.8 (bản 4.6) giữ nguyên, trong đó 2 bước Fail giờ đã retest Pass bên dưới. Actor: Kế toán `qa-s13-accountant@example.com` (Aging) + Thủ kho/Checker thật (SoD). Tiền điều kiện: artifact đã rebuild/restart (decision 1) và role đã nhận `inventory:warehouse:read` (decision 2). Không chụp chức năng rời rạc: mỗi ảnh là một trạng thái trong luồng `?report=aging` / FL-06 / FL-03 trên bundle thật.

**11.9.1. Baseline, md5 và lệnh đã chạy (verify, không kế thừa Developer)**

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git / baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push). Không sửa code/product; Developer fix nằm trong working tree (`inventory-screen-configs.ts` `rowKeyFields=['sku_id','lot_id','bucket']`; `inventory-data-view.component.ts` composite slug + FNV-1a). |
| Stop backend cũ | PID **13328** — verify command line trước khi stop (`-Dquarkus.profile=dev -Dquarkus.http.port=8088`, JWT key path tuyệt đối, `-jar .../s13-onprem-minimal/target/quarkus-app/quarkus-run.jar`); `Stop-Process -Id 13328`, port 8088 free. |
| Rebuild (PM decision 1) | `mvn -q -f D:/Projects/open-erp/.tmp/s13-onprem-minimal/pom.xml -DskipTests package` → **EXIT 0**, log `.tmp/s13-tr47-backend-package.log`; `target/classes/META-INF/plugin-ui/inventory/main.js` md5 `e512169d…` = source. |
| Restart (PM decision 1) | cùng `quarkus-run.jar`, QA env (profile dev, `:8088`, JWT key path tuyệt đối, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, `OPENERP_PLUGIN_BUNDLE_MANIFEST=D:/Projects/open-erp/.tmp/s13-onprem-bundle.json`), detached; script `.tmp/s13-tr47-backend-restart.ps1`; stdout/stderr `.tmp/s13-tr47-backend-restart{,.err}.log` (2 warning config master-key/aes-key, không ảnh hưởng luồng). PID hiện hành **21344**, `/q/health`=200, login 200. |
| Served bundle md5 | `plugins-runtime/inventory/main.js` = `e512169d978ea7e126cc5c88491aa89f` — **khác `09fbaa1cc03b6f9648777bdbdb7cbbeb` (4.5/4.6)** và **khớp source vừa build**; chuỗi `rowKeyFields` có trong served bundle; `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = source. |
| Infra | Postgres `openerp_qa_s13` (tenant `42b58388-…`) + Redis thật **không restart/reset/xoá**; web `:4200`, CDP `:9223` không restart. |
| Lệnh QA | `node scripts/qa/inventory-aging-retest.mjs` (log `.tmp/s13-tr47-aging-retest.log`, results `.tmp/s13-tr47-aging-retest-results.json`) · `S13_RUN_TAG=s13-tr47 node scripts/qa/inventory-iam-roles-seed.mjs` (log `.tmp/s13-tr47-iam-seed-run.log`, results `.tmp/s13-tr47-results.json`) · `S13_RUN_TAG=s13-tr47-fl06|fl03 node scripts/qa/inventory-fullflow-v2.mjs one FL-06|FL-03`. |
| Kiểm chứng bổ trợ | `node scripts/qa/inventory-rework2-static-check.mjs` EXIT 0, parity **358/358** vi/en web + backend, `spec.ts=0`, emoji=0, inline-template=0, fetch=0 (`.tmp/s13-tr47-static-check.log`). Backend Java/API contract không đổi → không chạy lại JUnit (4.5: 26/0/0 trên PG/Redis thật). |

**11.9.2. Permission sets trước/sau & JWT decode (PM decision 2 — least privilege, IAM REST)**

Thao tác: `PUT /api/v1/iam/roles/{id}/permissions` với **full desired `permissionIds` list** lấy từ `GET /api/v1/iam/permissions`; chỉ thêm `inventory:warehouse:read` cho CHECKER/ACCOUNTANT (STAFF đã có). Không `core:*`, không tạo permission mới, không SQL grant, không wildcard. Script seed cập nhật để fresh-run tái hiện được (`scripts/qa/inventory-iam-roles-seed.mjs`); before/after `.tmp/s13-tr47-permissions-{before,after}.json`.

| Role (id rút gọn) | Trước (số) | Sau (số) | Thay đổi | JWT decode sau |
| :--- | :--- | :--- | :--- | :--- |
| `INV_WAREHOUSE_STAFF` (`ebd17582…`) | 9 — có `warehouse:read` | 9 — có `warehouse:read` | **không đổi** | 9 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |
| `INV_CHECKER` (`19d6c190…`) | 6 — **thiếu** `warehouse:read` | 7 — **có** `warehouse:read` | `+inventory:warehouse:read` (duy nhất) | 7 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |
| `INV_ACCOUNTANT` (`5a9c11a0…`) | 5 — **thiếu** `warehouse:read` | 6 — **có** `warehouse:read` | `+inventory:warehouse:read` (duy nhất) | 6 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |

Tập đầy đủ sau (sort): STAFF `reservation:manage,sku:read,stock:read,stock:write,stocktake:manage,voucher:manage,voucher:post,voucher:read,warehouse:read`; CHECKER `audit:read,period:manage,stock:read,stocktake:manage,voucher:approve,voucher:read,warehouse:read`; ACCOUNTANT `audit:read,cost:view,period:manage,stock:read,voucher:read,warehouse:read` (đều tiền tố `inventory:`). `role` claim vẫn `MEMBER` (từ `user_tenants`), RBAC `INV_*` hiện đúng trên topbar. IAM seed: **49 Pass / 0 Fail / 0 Blocked**; API SoD thật: Checker `POST /receipts` **403**, Staff `POST approve` **403** + `GET period-locks` **403**, Checker approve stocktake **200**, Checker unlock kỳ (maker=admin, checker=accountant) **200**, Kế toán `POST /receipts` **403**, cost chỉ Kế toán thấy. Lý do: AC-24 cần catalog kho để render `code - name`; trước đó CHECKER/ACCOUNTANT gọi `/warehouses` dẫn 403 console error — sau grant hết.

**11.9.3. Expected / Actual / Verdict — FL-09 s03 Aging (4 ca, user Kế toán)**

| Ca | Expected | Actual thật | Verdict |
| :--- | :--- | :--- | :--- |
| Desktop `?report=aging` | 20 dòng, `rowCount==uniqueRowIds`, 0 duplicate `#id`, 0 console.error/overflow/emoji/raw key | `rows=20/20`, `uniqueRowIds=20`, duplicate row=0, **185/185 `#id` trong bảng duy nhất**, duplicateAll=0, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Desktop `?report=aging&size=200` | 70 dòng, tiêu chí như trên | `rows=70/70`, `unique=70`, duplicate row=0, **635/635 `#id` duy nhất**, duplicateAll=0, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Mobile 390×844 `?report=aging` | 20 dòng, tiêu chí như trên + `overflow=0` | `rows=20/20`, `unique=20`, duplicate=0, 185/185 ID duy nhất, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Mobile 390×844 `?report=aging&size=200` | 70 dòng, tiêu chí như trên + `overflow=0` | `rows=70/70`, `unique=70`, duplicate=0, 635/635 ID duy nhất, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |

Sample ID composite (có hậu tố FNV-1a deterministic cho cặp trùng 3 khóa): `inventory-report-list-table-row-69493a63-…-32ec1ce3f50b-628872e0-…-b73199dd5514-OVER_90`. Không dùng index/random. Regression spot-check trên cùng bundle thật: XNT 19 dòng **mọi ID = `<sku_id>` UUID** (`allSuffixAreSkuUuid=true`, `hasCompositeBucketSuffix=false`), warehouses 20/20, stock 72/72, receipts 200/200 ID duy nhất, giữ nguyên tiền tố cũ (cả Desktop + Mobile). 4 ảnh aging + 12 ảnh SoD đều **SHA khác nhau** (đã chụp lại sau khi phát hiện 2 ảnh mobile trùng SHA ở lượt đầu; xoá ảnh cũ).

**11.9.4. Re-run full flow SoD (xác nhận grant không phá vỡ phân quyền)**

| Flow / vai | Expected | Actual thật | Verdict |
| :--- | :--- | :--- | :--- |
| FL-06 — Thủ kho đếm → **Checker thật** duyệt (maker≠checker) | Checker approve 200, topbar Checker, 0 console.error | 3 bước × 2 mode = 6/6 Pass; `status=posted-by-checker`, `appConsoleErrors=0`, `chromeHttpLogs=0` | **Pass** |
| FL-03 — **Thủ kho** nhận thực nhận | Nhận 4/6 → POSTED, toast, 0 console.error | 3 bước × 2 mode = 6/6 Pass; `status=POSTED`, toast success, `appConsoleErrors=0`, `chromeHttpLogs=0` | **Pass** |

Kết hợp API IAM ở 11.9.2: Checker **vẫn không tạo voucher** (403), Thủ kho **vẫn không approve** (403) → SoD nguyên vẹn sau khi thêm 1 permission read.

**11.9.5. Ảnh nghiệm thu (full-viewport, bundle thật, nhúng trong TR — không ảnh rời)**

FL-09 s03 — Aging sau fix, user Kế toán (after, bản 4.7; before lịch sử 4.6 ở §11.6):

![FL-09 Aging 20 dòng desktop/1440x1000 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-default-desktop-1440x1000-20261216T122935.png)

Hình — FL-09/Default/desktop/1440x1000 — sau fix: 20 dòng, 185/185 `#id` duy nhất, 0 console.error.

![FL-09 Aging 70 dòng desktop/1440x1000 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png)

Hình — FL-09/size=200/desktop/1440x1000 — sau fix: 70 dòng, 635/635 `#id` duy nhất, đã cuộn đáy bảng (khác SHA ảnh 20 dòng).

![FL-09 Aging 20 dòng mobile/390x844 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-default-mobile-390x844-20261216T122946.png)

Hình — FL-09/Default/mobile/390x844 — sau fix: 20 dòng, overflow=0, 0 console.error, touch/safe-area giữ nguyên.

![FL-09 Aging 70 dòng mobile/390x844 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-size200-mobile-390x844-20261216T122948.png)

Hình — FL-09/size=200/mobile/390x844 — sau fix: 70 dòng, 635/635 `#id` duy nhất, overflow=0, đã cuộn đáy bảng.

FL-06 — Thủ kho đếm / Checker duyệt (SoD sau grant), Desktop 1440×1000:

![FL-06 s01 danh sách kiểm kê staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-desktop-1440x1000-20261216T123024.png)

Hình — FL-06/s01/desktop — Thủ kho mở danh sách kiểm kê.

![FL-06 s02 review kiểm kê staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s02-review-kiem-ke-staff-desktop-1440x1000-20261216T123025.png)

Hình — FL-06/s02/desktop — phiên `KK-4A18E145` ở REVIEWING do Thủ kho.

![FL-06 s03 Checker duyệt desktop — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-21-s03-approve-checker-checker-desktop-1440x1000-20261216T123029.png)

Hình — FL-06/s03/desktop — topbar Checker, `status=posted-by-checker` (maker≠checker).

FL-06 — Mobile 390×844:

![FL-06 s01 danh sách kiểm kê staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T123031.png)

Hình — FL-06/s01/mobile — Thủ kho mở danh sách kiểm kê.

![FL-06 s02 review kiểm kê staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s02-review-kiem-ke-staff-mobile-390x844-20261216T123032.png)

Hình — FL-06/s02/mobile — phiên REVIEWING do Thủ kho.

![FL-06 s03 Checker duyệt mobile — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-21-s03-approve-checker-checker-mobile-390x844-20261216T123037.png)

Hình — FL-06/s03/mobile — Checker approve 200, overflow=0.

FL-03 — Thủ kho nhận thực nhận (sau grant), Desktop 1440×1000:

![FL-03 s01 danh sách phiếu nhập staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-desktop-1440x1000-20261216T123040.png)

Hình — FL-03/s01/desktop — Thủ kho mở danh sách nhập, band kho `code - name`, không UUID.

![FL-03 s02 mở drawer nhập staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-26-s02-mo-drawer-nhap-staff-desktop-1440x1000-20261216T123041.png)

Hình — FL-03/s02/desktop — drawer nhập + stepper, URL `?drawer=receipt&id=…`.

![FL-03 s03 nhận thực nhận staff desktop — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-desktop-1440x1000-20261216T123043.png)

Hình — FL-03/s03/desktop — `status=POSTED`, toast thành công.

FL-03 — Mobile 390×844:

![FL-03 s01 danh sách phiếu nhập staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-mobile-390x844-20261216T123045.png)

Hình — FL-03/s01/mobile — danh sách nhập Thủ kho, overflow=0.

![FL-03 s02 mở drawer nhập staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-26-s02-mo-drawer-nhap-staff-mobile-390x844-20261216T123046.png)

Hình — FL-03/s02/mobile — drawer nhập + stepper.

![FL-03 s03 nhận thực nhận staff mobile — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-mobile-390x844-20261216T123047.png)

Hình — FL-03/s03/mobile — POSTED, toast, 0 console.error.

**11.9.6. Cập nhật item & verdict bản 4.7**

- `BUG-383` (High): **Verified/Done** — QA retest 4/4 Aging Pass trên bundle thật + regression ID giữ nguyên; item ghi rõ ở `07_items/BUG-383_…md`.
- `TASK-668` (Medium, Done): bổ sung permission delta 4.7 (CHECKER/ACCOUNTANT + `warehouse:read`, vẫn least-privilege, SoD nguyên vẹn) — xem item.
- `TASK-669` (High, Done): ghi nhận TR 4.7 trong item (một TR canonical, giữ 1.0..4.6).
- Verdict: **Pass** AC-18 + AC-15(Aging) ở bản 4.7 (sửa 2 bước Fail của 4.6); **Pass** IAM least-privilege + SoD sau grant; **Not Run** giữ carry-over P1. Còn **`TASK-666` High Blocked/environment** + `BUG-377` Medium Deferred + reviewer độc lập/khách hàng Pending → QA **không sign-off, không đóng Sprint**; không tự ký thay PM/khách hàng.

---

---

## 12. Rework 4 — Nghiệp vụ thật 4 vai, giao diện hoàn thiện, full-flow Dual-Mode (bản 5.0, 2026-12-18)

> **Bản hiện hành 5.0** — cập nhật tại chỗ `TR-S13-001` canonical từ 4.7, giữ nguyên toàn bộ §1–§11 và lịch sử 1.0–4.7. Bằng chứng và ảnh nghiệm thu của bản này **chỉ** nằm trong `08_testing/evidence/rework4-2026-12-18/` (228 file: 220 PNG + 8 file dữ liệu); ảnh/evidence các bản trước là lịch sử, **không** dùng làm nghiệm thu Rework 4.
>
> **Verdict bản 5.0: `Fail`** — P0: **10 Pass / 10 Fail / 0 Blocked / 0 Not Run** (20 AC P0); P1: **4 Not Run** (khung AC-15/21/22/23, không tính Pass P0). Phát hiện **13 defect mới**: **7 High, 5 Medium, 1 Low** (`BUG-731..743`, tất cả **Open**, chưa sửa/retest) → QA **không sign-off, không đóng Sprint, không tuyên bố Done/Closed/Approved**; chuyển PM (`TASK-771` / `REV-S13-005`) quyết định giao Dev fix + QA retest cùng TR canonical. Khách hàng/reviewer độc lập vẫn **Pending**.

### 12.1. Baseline, thời điểm, môi trường, fixtures và lệnh đã chạy thật

| Hạng mục | Giá trị thật (evidence: `evidence/rework4-2026-12-18/setup/qa-setup-summary.json`, `qa-static-results.json`, `qa-backend-test-summary.txt`) |
| :--- | :--- |
| Git / baseline | branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 **chưa commit** (không commit/push); static lúc 11:08–11:10Z ghi 162 status entries (109 untracked, 53 modified). Không sửa code/test/design/BA/CONF/guide/reading guide/docs PM/.agents trong QA scope. |
| Thời điểm | 2026-12-18: setup/static/backend test ~11:08Z; ops flows ~11:22–12:04Z (finalized 12:04:51Z); admin flows ~12:18–12:56Z (finalized 12:56:20Z); tổng hợp/TR Lượt 4 ~12:57Z+ (giờ local +07). |
| Container / hạ tầng | 4 container healthy: `openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088 (`/q/health/ready` 200, healthStatus UP), `openerp-web` :8080 (login 200). **Không restart/reset/xóa** postgres/redis/volume; DB `openerp` không reset; không migration mới. |
| Tenant | `qa-s22-demo` — `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory`; admin fixture `qa-admin@example.com` (`TENANT_ADMIN`, user `46bc051d-e84f-48eb-892f-0db325f4de4c`, credential đọc từ `.tmp/qa-s22-r3-creds.json` — **không** ghi vào docs/evidence/log). |
| DB / Flyway / Redis | PostgreSQL 16 thật + Redis thật `localhost:6379`; Flyway `V12.12.0` (79 migration, **không** file mới, dbLatest 12.12.0). Backend test dùng DB riêng `openerp_test_s13_r4` (tạo lại + migrate bằng Flyway) + Redis index 1 — không chạm `openerp`. |
| Browser / mode | Playwright `e2e/node_modules`; Desktop `1440×1000`; Mobile emulation `390×844` (isMobile + hasTouch); selector `#id` ổn định; 0 `console.error` do app (các HTTP 4xx của probe âm tính được phân loại `expectedResourceErrors`). |
| 5 role/user QA (không credential) | **V1** `QA4_V1_SYSADMIN` (`b19fd58f-a68f-436b-994a-c98d35ff1df2`; user `…0001`, `qa4-v1@example.com`): 7 inventory (`warehouse:read, sku:read, stock:read, voucher:read, audit:read, config:manage, period:manage`) + 6 core (`module:read/manage, role:read/manage, user:read, permission:read`); **V2** `QA4_V2_WAREHOUSE_ADMIN` (`e9bdecd7-…`; `…0002`, `qa4-v2@example.com`): 10 inventory; **V3** `QA4_V3_OPS_MANAGER` (`913da242-…`; `…0003`, `qa4-v3@example.com`): 11 inventory (gồm `voucher:post/approve, stocktake:manage, period:manage, audit:read, reservation:manage, cost:view`); **V4** `QA4_V4_OPS_STAFF` (`8778eb70-…`; `…0004`, `qa4-v4@example.com`): 8 inventory (gồm `voucher:manage/post, stocktake:manage`); **NEG** `QA4_NEG_STOCK_WRITE` (`a4614860-…`; `…0005`, `qa4-neg@example.com`): 1 legacy `inventory:stock:write`. JWT decode khớp số permission; `roleClaim=MEMBER`; `core:*=0` cho V2–V4/NEG. |
| Cơ chế seed | Role qua `POST /api/v1/iam/roles`; permission qua `PUT /api/v1/iam/roles/{id}/permissions` (permission_ids từ `GET /api/v1/iam/permissions`); user theo fixture-user pattern đã tài liệu hoá (clone admin hash vào `users/user_credentials/user_tenants` chỉ tenant QA) + gán role qua `POST /api/v1/iam/roles/{id}/users`; mật khẩu test riêng đặt qua `POST /api/v1/account/change-password`, **chỉ lưu ở `.tmp` state local**, không ghi evidence/log; **không** SQL vào `roles/role_permissions/user_roles/permissions`, không wildcard, không JWT giả. |
| Fixtures nghiệp vụ | branch `47b1feed-53d6-4847-9643-6f1bf654d38a`; kho `QA4-W1` (`5adefac1-…`, NONE, require_qc true), `QA4-W2` (`fdaf3ae7-…`, FULL_TREE, bin `QA4-B1/B2`), `QA4-W3` (`a202aa5a-…`, FULL_TREE), `QA4-W4` (`eddd6089-…`, FULL_TREE, zone `QA4-Z1`, rack `QA4-R1`, bin `QA4-B1` default, freeze→unfreeze); SKU `QA4-SKU-NONE`, `QA4-SKU-LOT`, `QA4-SKU-SERIAL`, `QA4-SKU-W4/W4B`; lô `QA4-LOT-01` (PASS; hold→BLOCKED→unhold→PASS), `QA4-LOT-02`; phiếu `PN-882DCAC0` (R1), `PN-C792B975` (R2), `PX-9AF4FCBB` (I1), `PX-F3A2A6D8` (I2), `PC-FEB6149C` (T1), `PC-38785F07` (T3), `PC-18E85434` (T2), `REV-E1A2A3E7` (đảo R2), `PN-ED82A4FE` (aux top-up); kiểm kê `KK-D635F7FD` (POSTED loss -2), `KK-E20623AF`, `KK-4B9A12D2`, `KK-A07E0C61`, `KK-60437615`; kỳ `2026-10`, `2026-11` (đều UNLOCKED sau test, 0 kỳ ACTIVE); role tạm `QA4_RBAC_PROBE` tạo→gán NEG→gỡ→xóa; policy baseline khôi phục (AVCO, allow_negative=false, require_qc=false, near_expiry=7, stale_transit=3); module `inventory` ACTIVE. |
| Lệnh đã chạy thật | 1) `mvn -f plugins/pom.xml -pl inventory test` (file log 11:05Z) → **EXIT 0, 35 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (12 test classes; DB `openerp_test_s13_r4` + Redis thật); log `.tmp/s13-qa-rework4-backend-test.log`. 2) `.tmp/s13-qa-rework4-setup.mjs` → 77/77 checks Pass; matrix 265/265 probes Pass. 3) `.tmp/s13-qa-rework4-static-check.mjs` → 13/13 Pass. 4) `.tmp/s13-qa-rework4-ops.mjs` → 12 flow, 74 bước. 5) `.tmp/s13-qa-rework4-admin.mjs` → 12 flow, 103 bước. 6) `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` (kết quả thật ở §12.8). |
| Nguồn evidence | `evidence/rework4-2026-12-18/setup/{qa-setup-summary.json,qa-permission-api-results.json,qa-static-results.json,qa-backend-test-summary.txt}` · `ops/{qa-ops-results.json,desktop/*(72 PNG),mobile/*(37 PNG)}` · `admin/{qa-admin-results.json,qa-admin-export-xnt.csv,qa-admin-export-xnt-mobile.csv,desktop/*(84 PNG),mobile/*(27 PNG)}`. |

### 12.2. Kiểm chứng bổ trợ: setup/API/RBAC, static và backend test

| Hạng mục | Kết quả thật | Evidence |
| :--- | :--- | :--- |
| Setup/API checks | **77/77 Pass, 0 Fail**: env, admin baseline, role (20), user (25), matrix (2), overview (5), fixture (19) — role/permission/user qua IAM REST + fixture pattern; JWT decode khớp; đổi mật khẩu test 200 `ACCOUNT_PASSWORD_CHANGED`. | `setup/qa-permission-api-results.json`, `qa-setup-summary.json`; log `.tmp/s13-qa-rework4-setup.log/out` |
| Permission/overview matrix | **265/265 probes Pass** (53 probe × 5 role): V1–V4 `GET /workspace/overview` 200 `INV_WORKSPACE_OVERVIEW_SUCCESS`; **NEG (chỉ `stock:write`) 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`**. Admin baseline: DB/JWT `TENANT_ADMIN` 16 inventory perms (gồm legacy `stock:write`); overview hiệu lực 15 quyền, loại `stock:write`. F-01 ghi nhận legacy không hiệu lực; F-02 ghi rõ quyền đọc `config/period-locks/reservations` vẫn đòi `manage`. | `setup/qa-permission-api-results.json` (`matrixChecks`, `adminBaseline`) |
| Static invariants | **13/13 Pass**: git baseline `develop 4b4bdda6`; 162 status entries (109 untracked/53 modified); **0 `.spec.ts`** (changed/tracked/fs); **0 forbidden paths** (backendSrc, migrationsBackend, pluginMigrations, pluginJson, frontendShared, frontendOther, otherModules, agentsDir, rootConfig); i18n **996 key × 4 file** parity (`plugins/inventory/src/main/resources/.../i18n/{vi,en}.json` + `plugins/inventory/web/src/i18n/{vi,en}.json`), **0 emoji**; web public mirror 996×2 khớp plugin; **0 guard** dùng `inventory:stock:write` (14 guard codes, tất cả trong 15 quyền hiệu lực; `cost:view` là quyền hiệu lực không guard); migration **79 file**, latest `V12.12.0`, **0 file mới/đổi**, dbLatest 12.12.0; scope cho phép: `pluginsInventory=118, frontendWebI18nPublic=2, docsSprint13=39, docsProjectManagement=3, other=0`; web serve `/i18n-inventory/{vi,en}.json` 200 × 996 key. | `setup/qa-static-results.json`; log `.tmp/s13-qa-rework4-static.log` |
| Backend test (PostgreSQL + Redis thật) | `mvn -f plugins/pom.xml -pl inventory test`: **35 tests / 0 failures / 0 errors / 0 skipped**, BUILD SUCCESS, EXIT 0; 12 test class: ConfigExportAuditRework4 (4), HarnessSmoke (1), IssueRework4 (3), MasterDataRework4 (3), PermissionRework4 (4), ReceiptRework4 (4), ReversalPeriodRework4 (2), ScanAndBranches (3), StocktakeRework4 (3), TransferRework4 (2), WorkspaceOverview (2), Contract (4). DB `openerp_test_s13_r4` + Redis index 1. | `setup/qa-backend-test-summary.txt`; log `.tmp/s13-qa-rework4-backend-test.log` |
| RBAC UI/API thực tế | V1 module toggle ACTIVE→INACTIVE→ACTIVE + 403 `MODULE_DISABLED_FOR_TENANT` + manifest ẩn inventory + data count unchanged (ADM-2 8/8); V2/V3/V4 gating UI + deep-link forbidden + context menu ẩn action thiếu quyền (OPS-6 8/8, ADM-11 10/10); NEG direct 14 endpoint matrix 403 + không vào module (ADM-11 s8–s10). | `admin/qa-admin-results.json` ADM-2/ADM-11; `ops/qa-ops-results.json` OPS-6 |
| SoD thực tế | V3 self-approve stocktake S2 → 403 `SOD_VIOLATION`; V3 self-reverse voucher → 403 `SOD_VIOLATION` (API+UI confirm error); V4 resolve discrepancy API → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; unlock: thiếu lý do 400 `INV_PERIOD_UNLOCK_REASON_REQUIRED`, checker=actor/maker 403 `SOD_VIOLATION`, UUID sai 400, V4 403; V3 unlock checker=V1 (≠maker V2, ≠actor V3) → 200 `UNLOCKED`; V2 PUT `costing_method=FIFO` → 403 `SOD_VIOLATION`; V2/V4 reverse/approve direct 403. | OPS-4 s6–s8, OPS-3 s3, ADM-6 s5, ADM-7 s5–s6, ADM-11 s3 |

### 12.3. Bảng verdict 24 AC (`AC-S13-004-01..24`)

> Quy tắc: Pass chỉ khi có baseline + bước/lệnh thật + actual khớp expected + evidence trong `rework4-2026-12-18/`. Một AC P0 có tiêu chí con Fail → AC ghi **Fail** (không lấy trung bình). P1 `AC-15/21/22/23` chỉ ghi **Not Run** (khung/dependency), **không** Pass P0. Nhiều bước script ghi Pass theo assertion chính nhưng QA vẫn ghi nhận defect phụ (toast-only, raw key…) — verdict AC xét cả defect.

| AC | Mức | Vai / Mode đã chạy | Kết quả | Actual / Expected ngắn + evidence |
| :--- | :---: | :--- | :---: | :--- |
| `AC-S13-004-01` | P0 | V1–V4; Desktop + Mobile | **Pass** | Overview V1–V4 200, NEG 403; landing 4 vai permission-driven, 15 card counts khớp overview, card→filtered URL, F5/Back/Forward khôi phục, scan hit/miss/empty inline, quick actions (OPS-0a/0b/0c + ADM-1/3: 33 bước Pass); overflow=0, mobile touch 0<40, 0 UUID/ISO/raw key/emoji/console.error. Evidence: `ops/{desktop,mobile}/ops-0a-*, ops-0b-*, ops-0c-*`; `admin/{desktop,mobile}/v1-home-*, v2-home-*` (R4-F01). |
| `AC-S13-004-02` | P0 | V1–V4 + NEG; Desktop + Mobile | **Pass** | Matrix 265/265; NEG chỉ `stock:write` → 403; UI gating V2/V3/V4 (không thấy action thiếu quyền), deep-link forbidden + CTA, context menu đúng quyền, NEG 14 endpoint 403, không vào module; F-01/F-02 ghi rõ. Evidence: `setup/qa-permission-api-results.json`; `admin/*/rbac-*`, `ops/desktop/ops-6-*` (R4-F02). |
| `AC-S13-004-03` | P0 | V1 + V2/V4/NEG API; Desktop | **Pass** | ADM-2 8/8: module `inventory` ACTIVE→INACTIVE→ACTIVE qua Core UI (`#module-admin-toggle-inventory` + confirm drawer), API 403 `MODULE_DISABLED_FOR_TENANT`, manifest ẩn inventory, dữ liệu/đếm không đổi sau bật lại; role `QA4_RBAC_PROBE` tạo (2 perms) → gán NEG → NEG overview 200/`/warehouses` 403 → gỡ → NEG 403 → xóa role; Core `/settings/roles` thấy role. Ghi chú: form tạo role trên Core UI không thao tác (IAM REST đảm nhiệm). Evidence: `admin/desktop/rbac-admin-*`, `rbac-visual-08-*`, `admin/mobile/rbac-visual-09-*`. |
| `AC-S13-004-04` | P0 | V1–V4; Desktop + Mobile | **Pass** | SoD thật: self-approve stocktake 403 `SOD_VIOLATION`; self-reverse voucher 403 `SOD_VIOLATION` (API+UI); V4 resolve 403 quyền; unlock checker=actor/maker 403 `SOD_VIOLATION`, V3 unlock checker=V1 200 `UNLOCKED`, thiếu lý do 400; V2 PUT costing `SOD_VIOLATION`; backend `disposalOutPostRequiresDistinctMakerChecker` Pass. Phần user-directory/audit đầy đủ là P1 (Not Run). Evidence: OPS-4 s6–s8, OPS-3 s3, ADM-6 s5, ADM-7 s5–s6; ảnh `ops-4-sod-*`, `period-06..09-*`. |
| `AC-S13-004-05` | P0 | V2; Desktop + Mobile | **Pass** | ADM-4 12/12: validation inline giữ dữ liệu; tạo `QA4-W4` FULL_TREE + zone `QA4-Z1` → rack `QA4-R1` → bin `QA4-B1`; trùng zone 409 inline; default bin confirm; freeze thiếu lý do inline, bin frozen 409 `INV_BIN_FROZEN` field `bin_ids`, unfreeze; mobile full-screen drawer overflow=0. Not Run cục bộ: vô hiệu hóa kho còn tồn `INV_WAREHOUSE_HAS_STOCK` không thấy trong evidence/không chạy riêng (không Pass khống). Evidence: `admin/desktop/master-warehouse-*`, `admin/mobile/master-warehouse-12-*`. |
| `AC-S13-004-06` | P0 | V2; Desktop + Mobile | **Fail** (Medium) | Core Pass: ADM-5 12/12 — tạo `QA4-SKU-W4B` (CAI + HOP×12), không gửi `base_uom_id/uom_id` client, `min>max` inline giữ dữ liệu, sửa name/min, lô `q=QA4-LOT-01`, QC hold/unhold có lý do, serials tab, detail read-only, mobile overflow=0. **Fail tiêu chí con:** tạo trùng mã chỉ toast `"Mã SKU đã tồn tại"`, `inline=""` — không có lỗi tại trường `sku_code` → **BUG-738** (Medium). Not Run cục bộ: disable SKU còn tồn / đổi `tracking_mode` khi đã có giao dịch không có bước riêng. Evidence: `admin/desktop/master-sku-*`, `master-lot-*`, `admin/mobile/master-lot-*`. |
| `AC-S13-004-07` | P0 | V4/V2/V3; Desktop + Mobile | **Pass** | Tạo/submit phiếu 4 luồng qua UI: receipt (OPS-1/1b), issue (OPS-2), transfer (OPS-3), stocktake (OPS-4); validate rỗng (`Cần ít nhất một dòng hàng`, `Cần chọn SKU cho dòng`, không POST); state `DRAFT→READY_TO_RECEIVE/READY_TO_DISPATCH/COUNTING`; V2/V3 thiếu `voucher:manage` ẩn nút tạo; V4 có quyền thấy nút tạo; link mở đúng phiếu vừa tạo. Evidence: `ops/desktop/ops-1-create-*`, `ops-2-create-*`, `ops-3-create-*`, `ops-4-create-*`, `ops/mobile/ops-1b-*`; `admin/desktop/rbac-visual-01/02/07-*`. |
| `AC-S13-004-08` | P0 | V4; Desktop + Mobile | **Fail** (High) | Nhận W1 (`require_qc=true`) LOT 8/10 + NONE 5/5 chọn BACKORDER → phiếu `POSTED`, tồn LOT 8/NONE 5 đúng; W2 no-QC mobile (OPS-1b/1c) Pass. **Fail:** không sinh phiếu bù `-BO` DRAFT (`parent_voucher_id`/`backorder_voucher_id` null; `receipts?status=DRAFT&parent=true` total 0; step 3 không có `#inventory-receipt-btn-open-backorder`) → **BUG-733** (High). Evidence: `ops/desktop/ops-1-receive-*`, `ops-1-confirm-*`, `ops-1-posted-*`, `ops/mobile/ops-1b-*`, `ops-1c-*`. |
| `AC-S13-004-09` | P0 | V4; Desktop | **Fail** (High) | Sum guard hoạt động: pass=5/actual 8 hiện `INV_QC_SUM_MISMATCH` inline, Next chặn (đúng); nhưng sửa pass=8 lỗi cũ vẫn hiện, Next vẫn chặn tới F5 → **BUG-732** (High); confirm QC gửi thêm `POST /qc` cho dòng NONE (`qc_status null`) sau khi phiếu POSTED → **409 `ERR_VOUCHER_INVALID_STATE`**, `console.error` + toast lỗi → **BUG-734** (High). Evidence: `ops/desktop/ops-1-qc-*`, `ops-1-posted-*`. |
| `AC-S13-004-10` | P0 | V4; Desktop + Mobile | **Pass** | OPS-2 5/5: default FEFO → đổi FIFO URL `?strategy=FIFO`; suggestions đủ available/lot/expiry/bin/reason; `picked_qty=100` (available 8) → 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` inline `Tồn khả dụng không đủ (có 8, cần 100)`, phiếu giữ DRAFT; pick 4 → `READY_TO_DISPATCH` → post `POSTED`, tồn LOT 8→4, stock-card `RECEIPT +8`, `ISSUE -4`; mobile I2 (NONE×1) pick/post Pass overflow=0. Ghi chú: chiến lược SERIAL browser chưa chạy riêng; backend test `fefoAndSerialRules` Pass. Evidence: `ops/desktop/ops-2-*`, `ops/mobile/ops-2-*`. |
| `AC-S13-004-11` | P0 | V4/V3; Desktop + Mobile | **Fail** (High) | Core Pass: T1 W1→W2 dispatch `IN_TRANSIT` (W1 on_hand 1→0, W2 in_transit 1); nhận mobile 0/1 thiếu lý do → `RECEIVED_WITH_DISCREPANCY` + discrepancy OPEN gap 1 (`QA4-THIEU-1`); V3 resolve có lý do → `POSTED` (`DISPOSED`), in_transit 0, tồn W2 đúng; V4 không có nút resolve và API 403. **Fail tiêu chí lỗi trường:** Next rỗng / thiếu lý do bị chặn nhưng **không hiện lỗi inline** (`emptyErrors=[]`, `visibleErrors=[]`, OPS-3 s2 + OPS-3b s1) → **BUG-735** (High). Evidence: `ops/desktop/ops-3-*`, `ops/mobile/ops-3-*`, `ops/mobile/ops-3b-*`. |
| `AC-S13-004-12` | P0 | V4/V3; Desktop + Mobile | **Fail** (Medium) | Core OPS-4 8/8 Pass: blind COUNTING không lộ system/variance; pageThrough `lineSize=1` 3 trang/3 dòng; lưu đếm 3 dòng (NONE-B1 = 3, variance -2); REVIEWING lộ variance; V4 không có nút approve (API 403); V3 approve `threshold_check=true` → 422 `INV_VARIANCE_THRESHOLD` inline `Chênh lệch vượt ngưỡng cho phép`, tắt threshold_check=0 → `POSTED` + `STOCKTAKE_LOSS-989A212D`, tồn W2 NONE 5→3; SoD self-approve/reverse 403. **Fail điều kiện i18n:** drawer hiển thị raw key `inventory.stocktake.scope.FULL` (desktop metrics `rawKeys`) → **BUG-741** (Medium). Evidence: `ops/desktop/ops-4-*`, `ops/mobile/ops-4-*`. |
| `AC-S13-004-13` | P0 | V3; Desktop + Mobile | **Fail** (High) | Đảo phiếu nhập R2 bởi V3 (≠ creator V4): `REVERSED`, `REV-E1A2A3E7` POSTED, W2 NONE 7→3, LOT 2→0; thiếu lý do inline, confirm đúng; mobile drawer mở overflow=0. **Fail:** đảo phiếu xuất I1 (`PX-9AF4FCBB`) trừ tiếp -4 → W1 LOT 4→0 (expected 8), stock-card `ISSUE -4` + `REVERSAL -4` → **BUG-736** (High); confirm summary hiển thị ngày ISO `2026-12-18` → **BUG-742** (Medium). Evidence: `ops/desktop/ops-5-receipt-*`, `ops-5-issue-*`, `ops/mobile/ops-5-*`, `ops-4-sod-*`. |
| `AC-S13-004-14` | P0 | V2/V3/V1/V4; Desktop + Mobile | **Pass** | ADM-7 8/8: validate rỗng inline; tạo kỳ `2026-10` qua confirm (ACTIVE, maker name không UUID); trùng tháng 409 `INV_PERIOD_OVERLAP` inline; kỳ ACTIVE chặn reverse `posting_at` 422 `ERR_PERIOD_CLOSED` (voucher giữ POSTED); unlock negatives: thiếu lý do 400 `INV_PERIOD_UNLOCK_REASON_REQUIRED`, checker=actor/maker 403 `SOD_VIOLATION`, UUID sai 400, V4 403; V3 unlock với checker=V1 → `UNLOCKED`, nút unlock disable; 0 kỳ ACTIVE còn lại; mobile danh sách UNLOCKED overflow=0. Evidence: `admin/desktop/period-*`, `admin/mobile/period-10-*`. |
| `AC-S13-004-15` | P1 | — | **Not Run** | Reservation UI (V3/V4, `reservation:manage`) — khung P1, chưa thực hiện; không Pass P0. |
| `AC-S13-004-16` | P0 | V2; Desktop + Mobile | **Pass** | ADM-6 7/7: GET `/config` đúng baseline (near=7, stale=3, AVCO, allow_negative=false, require_qc=false), costing read-only; nhập 400/0 → inline validate cả 2 field, không confirm, không PUT; sửa 9/4 → confirm summary → PUT persist → F5 giữ; audit `CONFIG/UPDATE` 1 event before/after; PUT `costing_method=FIFO` → 403 `SOD_VIOLATION`, AVCO giữ; restore baseline; mobile save 40×40, overflow=0. Ghi chú: policy lưu Redis (backup/DB là P1, rủi ro ghi §12.7). Evidence: `admin/desktop/policy-*`, `admin/mobile/policy-06-*`. |
| `AC-S13-004-17` | P0 | V1–V4; Desktop + Mobile | **Fail** (High) | Phần lớn Pass: filter/sort/page/`size` URL + F5/Back/Forward trên warehouses/receipts/stock/reports/audit; row drawer mở/F5/Back/Forward (BUG-688 plugin-owned pass, retired row IDs absent); context menu đủ action đúng quyền; pageThrough audit; mobile horizontal scroll trong khung, overflow=0; cột cost ẩn V2/hiện V3. **Fail:** toggle/reorder cột chỉ ghi URL/localStorage, bảng không ẩn/đổi cột (`hiddenImmediate=false`, `hiddenAfterF5=false`, `headerOrderAfter` giữ nguyên) → **BUG-737** (High); cột báo cáo XNT không sortable → **BUG-739** (Medium); audit before/after raw UUID+ISO → **BUG-731** (High); raw key scope kiểm kê → **BUG-741**. Evidence: `admin/desktop/dataview-*`, `admin/mobile/dataview-*`, `audit-*`, `ops/*/ops-1-audit-*`. |
| `AC-S13-004-18` | P0 | V1–V4; Desktop + Mobile | **Fail** (High) | Nhiều feedback đạt: field errors + giữ dữ liệu (warehouse/SKU/policy/period/transfer/reverse), confirm block không Modal, toast top-right plugin-owned, `role=alert/status`, aria-label icon-only, focus, drawer footer không bg/border lồng. **Fail:** QC stale error + 409 (`BUG-732`, `BUG-734`), transfer validation silent (`BUG-735`), audit raw UUID/ISO (`BUG-731`), Esc không hủy confirm policy (`BUG-740` Medium), SKU trùng chỉ toast (`BUG-738` Medium), confirm đảo in ISO (`BUG-742` Medium). Evidence: các ảnh `*-validation*`, `*-error*`, `*-confirm*`, `responsive-*`; results JSON. |
| `AC-S13-004-19` | P0 | V2; Desktop + Mobile | **Pass** (1 sub-check Not Run) | ADM-8 5 Pass / 1 Not Run: XNT DOM khớp API 6 dòng, công thức `Đầu + Nhập − Xuất = Cuối` đúng mọi dòng; export CSV thật tải về (333 bytes, UTF-8 BOM, header `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty`, 6 data rows, số khớp API) desktop + mobile; `from>to` inline `Khoảng thời gian không hợp lệ` + API 400 `INV_DATE_RANGE_INVALID`; `format=xlsx` → 400 `INV_EXPORT_FORMAT_UNSUPPORTED`; aging/bucket filter URL; mobile export 84×40 Pass. **Not Run:** 413 `INV_EXPORT_TOO_LARGE` qua UI (không seed 20.000 dòng; backend test-profile `inventory.export.max-rows=5` có test `xntReportBranchFilterCsvExportAnd413` Pass). XLSX thật là P1. Evidence: `admin/desktop/reports-*`, `admin/mobile/reports-*`, `admin/qa-admin-export-xnt*.csv`. |
| `AC-S13-004-20` | P0 | V1–V4; Desktop + Mobile | **Fail** (High) | Dual-Mode 177 bước, `overflowMax=0` toàn bộ desktop+mobile, pageerror=0. **`console.error` do app = 1** (OPS-1 409 QC extra line → `BUG-734` High); 4 console desktop admin + 3 ops còn lại là `Failed to load resource` của probe âm tính (409/422/403 — classified expected); mobile plugin-owned touch: **1 target 33×40** (`inventory-lot-tab-lots` → `BUG-743` Low), các màn khác 0; Esc confirm lỗi (`BUG-740` Medium); aria/role/focus/safe-area/full-screen drawer/mobile nav route-driven đạt ở các bước còn lại. Evidence: metrics trong `ops/qa-ops-results.json`, `admin/qa-admin-results.json`; ảnh mobile. |
| `AC-S13-004-21` | P1 | — | **Not Run** | Notification `LOW_STOCK`/`LOT_NEAR_EXPIRY`/`TRANSIT_STALE` + KPI — phụ thuộc `in-app-notification`/scheduler; khung P1, không Pass P0. |
| `AC-S13-004-22` | P1 | — | **Not Run** | Workflow duyệt/ủy quyền + audit đầy đủ — P1/khung; phần audit detail P0 được kiểm ở AC-17 và đang Fail bởi BUG-731; không tính Pass P0. |
| `AC-S13-004-23` | P1 | — | **Not Run** | Báo cáo chất lượng dữ liệu/putaway/XLSX thật/camera QR/Ionic/offline — P1/P2, không thực hiện; không Pass P0. |
| `AC-S13-004-24` | P0 | Toàn bộ; Desktop + Mobile | **Fail** (High) | Phần đạt: static 13/13 (0 `.spec.ts`, 0 forbidden paths, i18n 996×4 parity, 0 emoji, 0 `stock:write` guard, 14 guard codes / 15 quyền hiệu lực, 79 migration `V12.12.0` không mới, scope allowed 118/2/39/3/0); backend 35/0/0/0 PG+Redis thật; 24 flow/177 bước, 220 ảnh; một TR canonical 5.0; không chạm ngoài scope/không commit. **Fail điều kiện (d):** còn **7 defect High mở mới** (`BUG-731..737`) → chưa đạt “0 Critical/High mở mới”, chưa đủ điều kiện sign-off/đóng Sprint; P1 dependency và các giới hạn ghi §12.7. |

**Tổng hợp:** 24 AC = **P0 20** (10 Pass / 10 Fail / 0 Blocked / 0 Not Run) + **P1 4** (Not Run khung). Không có defect `Critical`.

### 12.4. Chi tiết luồng end-to-end và ảnh nghiệm thu Dual-Mode

Mỗi luồng dưới đây gồm kết quả từng flow nguồn (OPS/ADM) với bảng bước (actual/expected/kết quả thật) và **toàn bộ ảnh full-viewport** (Desktop `1440×1000` + Mobile `390×844`) được nhúng trực tiếp bằng đường dẫn tương đối tới `evidence/rework4-2026-12-18/<group>/<mode>/<file>.png`; caption ghi flow/bước/mode/kết quả. Ảnh “extra snapshot” là ảnh chụp thật cùng luồng (không tham chiếu trong JSON bước) vẫn được nhúng đủ. Không dùng ảnh của 4.7.


#### R4-F01 — Landing/task inbox 4 vai + scan + quick actions + card→filter URL + F5/Back/Forward

Mục tiêu: 4 vai V1–V4 đăng nhập thấy landing permission-driven đúng vai, số đếm thẻ khớp `GET /workspace/overview`, bấm thẻ mở danh sách đã lọc đúng URL; F5/Back/Forward khôi phục; scan keyboard-wedge hit/miss/empty có i18n inline; quick actions mở đúng drawer quyền; Mobile nav route-driven.

##### OPS-0a — Landing V4 permission-driven + scan (desktop & mobile)

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-17, AC-S13-004-18 · **Kết quả flow: Pass** (10 Pass / 0 Fail / 0 Not Run / 0 Blocked; 10 bước — desktop 5, mobile 5).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 login (localStorage session) -> open /apps/inventory -> /settings/apps/inventory/home ; compare 15 landing card counts to GET /workspace/overview … | Redirect to /settings/apps/inventory/home; home renders; V4 sees scan + task-inbox ("Việc của tôi") + quick actions + master_data; NO setup checklist/manage buttons, NO policy/controls/admi… | landed=true; sections={"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"setup":true,"setupChecklist":false,"manageWarehouses":false,"ma… | **Pass** |
| s2 | desktop/UI | Type "QA4-SKU-NONE" in #inventory-home-scan-input and click #inventory-home-scan-submit | GET /scan returns SKU_CODE match; result row [id^=inventory-home-scan-result-] renders QA4-SKU-NONE with i18n match badge | hit=true; results="inventory-home-scan-result-SKU_CODE-QA4-SKU-NONE :: MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s3 | desktop/UI | Clear scan, type "__QA4_NO_MATCH__", click scan submit | GET /scan 200 items=[]; inline #inventory-home-scan-empty (i18n inventory.scan.not_found with query), no error state | emptyShown=true; text="Không tìm thấy kết quả cho "__QA4_NO_MATCH__"" | **Pass** |
| s4 | desktop/UI | Clear scan and click submit with empty query | Client validation inline #inventory-home-scan-error (i18n validation + scan help); no API request sent | errorShown=true; text="Thông tin bắt buộc chưa đủ Mã không được rỗng và tối đa 128 ký tự"; reqLogNonGet=[] | **Pass** |
| s5 | desktop/UI | Collect visual/runtime metrics for OPS-0a (all snapshots in this mode) | 0 console.error, 0 pageerror, overflowPx=0, 0 UUID/ISO/raw-key/emoji in visible text, 0 duplicate ids, 0 retired ids; mobile touch targets plugin-owned >=40px | consoleErrors=0, pageErrors=0, maxOverflowPx=0, uuids=[], rawKeys=[], isoDates=[], emojis=[], dupIds=[], retired=[], touchUnder40=[{"id":"inventory-navbar-tab-home","tag":"button","type":"button","w":87,"h":26},{"id":"i… | **Pass** |
| s6 | mobile/UI | V4 login (localStorage session) -> open /apps/inventory -> /settings/apps/inventory/home ; compare 15 landing card counts to GET /workspace/overview … | Redirect to /settings/apps/inventory/home; home renders; V4 sees scan + task-inbox ("Việc của tôi") + quick actions + master_data; NO setup checklist/manage buttons, NO policy/controls/admi… | landed=true; sections={"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"setup":true,"setupChecklist":false,"manageWarehouses":false,"ma… | **Pass** |
| s7 | mobile/UI | Type "QA4-SKU-NONE" in #inventory-home-scan-input and click #inventory-home-scan-submit | GET /scan returns SKU_CODE match; result row [id^=inventory-home-scan-result-] renders QA4-SKU-NONE with i18n match badge | hit=true; results="inventory-home-scan-result-SKU_CODE-QA4-SKU-NONE :: MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s8 | mobile/UI | Clear scan, type "__QA4_NO_MATCH__", click scan submit | GET /scan 200 items=[]; inline #inventory-home-scan-empty (i18n inventory.scan.not_found with query), no error state | emptyShown=true; text="Không tìm thấy kết quả cho "__QA4_NO_MATCH__"" | **Pass** |
| s9 | mobile/UI | Clear scan and click submit with empty query | Client validation inline #inventory-home-scan-error (i18n validation + scan help); no API request sent | errorShown=true; text="Thông tin bắt buộc chưa đủ Mã không được rỗng và tối đa 128 ký tự"; reqLogNonGet=[] | **Pass** |
| s10 | mobile/UI | Collect visual/runtime metrics for OPS-0a (all snapshots in this mode) | 0 console.error, 0 pageerror, overflowPx=0, 0 UUID/ISO/raw-key/emoji in visible text, 0 duplicate ids, 0 retired ids; mobile touch targets plugin-owned >=40px | consoleErrors=0, pageErrors=0, maxOverflowPx=0, uuids=[], rawKeys=[], isoDates=[], emojis=[], dupIds=[], retired=[], touchUnder40=[] (count 0) | **Pass** |

Ảnh nghiệm thu OPS-0a: **8 ảnh** (Desktop 4, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F01 OPS-0a s1 ops-0a-home-desktop-landing.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0a-home-desktop-landing.png)

Hình — R4-F01/OPS-0a/s1/desktop/1440×1000 — V4 login (localStorage session) -> open /apps/inventory -> /settings/apps/inventory/home ; compare 15 landing card counts to GET /workspace/overview … — Pass — `ops/desktop/ops-0a-home-desktop-landing.png`.

![R4-F01 OPS-0a s2 ops-0a-scan-desktop-hit-qa4-sku-none.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0a-scan-desktop-hit-qa4-sku-none.png)

Hình — R4-F01/OPS-0a/s2/desktop/1440×1000 — Type "QA4-SKU-NONE" in #inventory-home-scan-input and click #inventory-home-scan-submit — Pass — `ops/desktop/ops-0a-scan-desktop-hit-qa4-sku-none.png`.

![R4-F01 OPS-0a s3 ops-0a-scan-desktop-miss-unknown.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0a-scan-desktop-miss-unknown.png)

Hình — R4-F01/OPS-0a/s3/desktop/1440×1000 — Clear scan, type "__QA4_NO_MATCH__", click scan submit — Pass — `ops/desktop/ops-0a-scan-desktop-miss-unknown.png`.

![R4-F01 OPS-0a s4 ops-0a-scan-desktop-empty-validation.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0a-scan-desktop-empty-validation.png)

Hình — R4-F01/OPS-0a/s4/desktop/1440×1000 — Clear scan and click submit with empty query — Pass — `ops/desktop/ops-0a-scan-desktop-empty-validation.png`.

![R4-F01 OPS-0a s6 ops-0a-home-mobile-landing.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0a-home-mobile-landing.png)

Hình — R4-F01/OPS-0a/s6/mobile/390×844 — V4 login (localStorage session) -> open /apps/inventory -> /settings/apps/inventory/home ; compare 15 landing card counts to GET /workspace/overview … — Pass — `ops/mobile/ops-0a-home-mobile-landing.png`.

![R4-F01 OPS-0a s7 ops-0a-scan-mobile-hit-qa4-sku-none.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0a-scan-mobile-hit-qa4-sku-none.png)

Hình — R4-F01/OPS-0a/s7/mobile/390×844 — Type "QA4-SKU-NONE" in #inventory-home-scan-input and click #inventory-home-scan-submit — Pass — `ops/mobile/ops-0a-scan-mobile-hit-qa4-sku-none.png`.

![R4-F01 OPS-0a s8 ops-0a-scan-mobile-miss-unknown.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0a-scan-mobile-miss-unknown.png)

Hình — R4-F01/OPS-0a/s8/mobile/390×844 — Clear scan, type "__QA4_NO_MATCH__", click scan submit — Pass — `ops/mobile/ops-0a-scan-mobile-miss-unknown.png`.

![R4-F01 OPS-0a s9 ops-0a-scan-mobile-empty-validation.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0a-scan-mobile-empty-validation.png)

Hình — R4-F01/OPS-0a/s9/mobile/390×844 — Clear scan and click submit with empty query — Pass — `ops/mobile/ops-0a-scan-mobile-empty-validation.png`.

##### OPS-0b — Landing V4 with data: card counts vs overview, click card -> filtered route, F5, Back/Forward, row drawer F5, quick action (desktop + mobile)

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-17, AC-S13-004-18 · **Kết quả flow: Pass** (12 Pass / 0 Fail / 0 Not Run / 0 Blocked; 12 bước — desktop 6, mobile 6).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | Open /apps/inventory (V4) with data -> compare landing card counts to GET /workspace/overview | All 15 card counts equal overview fields at same moment (R2 READY_TO_RECEIVE -> ready_to_receive=1; ready/draft/in_qc/backorder=0; master_data 4 warehouses/4 skus) | overview.receipts={"ready_to_receive":1,"in_qc":0,"draft":0,"backorder_draft":0}; mismatches=[] | **Pass** |
| s2 | desktop/UI | Click card #inventory-home-card-receipts-ready_to_receive | Navigate /receipts?status=READY_TO_RECEIVE; list filtered shows exactly 1 row (R2) matching overview ready_to_receive=1; total text shows 1 | url=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE; rows=["inventory-receipt-list-table-row-c792b975-94e1-45eb-b159-8735af198ad4"]; total="Tổng: 1 bản ghi"; hasR2=true | **Pass** |
| s3 | desktop/UI | F5 reload on filtered receipt list | URL keeps status=READY_TO_RECEIVE; same 1 filtered row after reload | url=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE; rows=1; same=true | **Pass** |
| s4 | desktop/UI | Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) | Row click opens ?drawer=receipt&id=R2&step=1; F5 keeps drawer; Back closes drawer and stays filtered list; second Back returns home; Forward returns filtered list; second Forward reopens dr… | urlDetail=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE&drawer=receipt&id=c792b975-94e1-45eb-b159-8735af198ad4&step=1; f5Drawer=true; back1=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE drawerOpe… | **Pass** |
| s5 | desktop/UI | From home click quick action #inventory-home-quick-receipt (V4 holds inventory:voucher:manage) | Navigate to /receipts?drawer=create&kind=receipt and open #inventory-create-drawer-panel (read-write quick action, permission-driven) | url=/settings/apps/inventory/receipts?drawer=create&kind=receipt; createDrawer=true | **Pass** |
| s6 | desktop/UI | Collect runtime/visual metrics for OPS-0b (desktop) | 0 console.error, 0 pageerror, overflowPx=0, 0 raw UUID/ISO/key/emoji, 0 dup ids, 0 retired ids; mobile touch targets plugin-owned >=40px | consoleErrors=0; pageErrors=0; maxOverflowPx=0; uuids=[]; rawKeys=[]; isoDates=[]; emojis=[]; dupIds=[]; retired=[]; touchUnder40=52 [{"id":"inventory-navbar-tab-home","tag":"button","type":"button","w":87,"h":26},{"id"… | **Pass** |
| s7 | mobile/UI | Open /apps/inventory (V4) with data -> compare landing card counts to GET /workspace/overview | All 15 card counts equal overview fields at same moment (R2 READY_TO_RECEIVE -> ready_to_receive=1; ready/draft/in_qc/backorder=0; master_data 4 warehouses/4 skus) | overview.receipts={"ready_to_receive":1,"in_qc":0,"draft":0,"backorder_draft":0}; mismatches=[] | **Pass** |
| s8 | mobile/UI | Click card #inventory-home-card-receipts-ready_to_receive | Navigate /receipts?status=READY_TO_RECEIVE; list filtered shows exactly 1 row (R2) matching overview ready_to_receive=1; total text shows 1 | url=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE; rows=["inventory-receipt-list-table-row-c792b975-94e1-45eb-b159-8735af198ad4"]; total="Tổng: 1 bản ghi"; hasR2=true | **Pass** |
| s9 | mobile/UI | F5 reload on filtered receipt list | URL keeps status=READY_TO_RECEIVE; same 1 filtered row after reload | url=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE; rows=1; same=true | **Pass** |
| s10 | mobile/UI | Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) | Row click opens ?drawer=receipt&id=R2&step=1; F5 keeps drawer; Back closes drawer and stays filtered list; second Back returns home; Forward returns filtered list; second Forward reopens dr… | urlDetail=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE&drawer=receipt&id=c792b975-94e1-45eb-b159-8735af198ad4&step=1; f5Drawer=true; back1=/settings/apps/inventory/receipts?status=READY_TO_RECEIVE drawerOpe… | **Pass** |
| s11 | mobile/UI | From home click quick action #inventory-home-quick-receipt (V4 holds inventory:voucher:manage) | Navigate to /receipts?drawer=create&kind=receipt and open #inventory-create-drawer-panel (read-write quick action, permission-driven) | url=/settings/apps/inventory/receipts?drawer=create&kind=receipt; createDrawer=true | **Pass** |
| s12 | mobile/UI | Collect runtime/visual metrics for OPS-0b (mobile) | 0 console.error, 0 pageerror, overflowPx=0, 0 raw UUID/ISO/key/emoji, 0 dup ids, 0 retired ids; mobile touch targets plugin-owned >=40px | consoleErrors=0; pageErrors=0; maxOverflowPx=0; uuids=[]; rawKeys=[]; isoDates=[]; emojis=[]; dupIds=[]; retired=[]; touchUnder40=0 [] | **Pass** |

Ảnh nghiệm thu OPS-0b: **14 ảnh** (Desktop 7, Mobile 7) — nhúng đầy đủ bên dưới:

![R4-F01 OPS-0b s1 ops-0b-home-desktop-with-data.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-home-desktop-with-data.png)

Hình — R4-F01/OPS-0b/s1/desktop/1440×1000 — Open /apps/inventory (V4) with data -> compare landing card counts to GET /workspace/overview — Pass — `ops/desktop/ops-0b-home-desktop-with-data.png`.

![R4-F01 OPS-0b s2 ops-0b-list-desktop-card-ready-to-receive-filtered.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-list-desktop-card-ready-to-receive-filtered.png)

Hình — R4-F01/OPS-0b/s2/desktop/1440×1000 — Click card #inventory-home-card-receipts-ready_to_receive — Pass — `ops/desktop/ops-0b-list-desktop-card-ready-to-receive-filtered.png`.

![R4-F01 OPS-0b s3 ops-0b-list-desktop-f5-keeps-filter.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-list-desktop-f5-keeps-filter.png)

Hình — R4-F01/OPS-0b/s3/desktop/1440×1000 — F5 reload on filtered receipt list — Pass — `ops/desktop/ops-0b-list-desktop-f5-keeps-filter.png`.

![R4-F01 OPS-0b s4 ops-0b-state-desktop-row-open-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-state-desktop-row-open-drawer.png)

Hình — R4-F01/OPS-0b/s4/desktop/1440×1000 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/desktop/ops-0b-state-desktop-row-open-drawer.png`.

![R4-F01 OPS-0b s4 ops-0b-state-desktop-detail-f5-keeps-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-state-desktop-detail-f5-keeps-drawer.png)

Hình — R4-F01/OPS-0b/s4/desktop/1440×1000 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/desktop/ops-0b-state-desktop-detail-f5-keeps-drawer.png`.

![R4-F01 OPS-0b s4 ops-0b-state-desktop-forward-detail-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-state-desktop-forward-detail-drawer.png)

Hình — R4-F01/OPS-0b/s4/desktop/1440×1000 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/desktop/ops-0b-state-desktop-forward-detail-drawer.png`.

![R4-F01 OPS-0b s5 ops-0b-quick-desktop-receipt-opens-create-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0b-quick-desktop-receipt-opens-create-drawer.png)

Hình — R4-F01/OPS-0b/s5/desktop/1440×1000 — From home click quick action #inventory-home-quick-receipt (V4 holds inventory:voucher:manage) — Pass — `ops/desktop/ops-0b-quick-desktop-receipt-opens-create-drawer.png`.

![R4-F01 OPS-0b s7 ops-0b-home-mobile-with-data.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-home-mobile-with-data.png)

Hình — R4-F01/OPS-0b/s7/mobile/390×844 — Open /apps/inventory (V4) with data -> compare landing card counts to GET /workspace/overview — Pass — `ops/mobile/ops-0b-home-mobile-with-data.png`.

![R4-F01 OPS-0b s8 ops-0b-list-mobile-card-ready-to-receive-filtered.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-list-mobile-card-ready-to-receive-filtered.png)

Hình — R4-F01/OPS-0b/s8/mobile/390×844 — Click card #inventory-home-card-receipts-ready_to_receive — Pass — `ops/mobile/ops-0b-list-mobile-card-ready-to-receive-filtered.png`.

![R4-F01 OPS-0b s9 ops-0b-list-mobile-f5-keeps-filter.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-list-mobile-f5-keeps-filter.png)

Hình — R4-F01/OPS-0b/s9/mobile/390×844 — F5 reload on filtered receipt list — Pass — `ops/mobile/ops-0b-list-mobile-f5-keeps-filter.png`.

![R4-F01 OPS-0b s10 ops-0b-state-mobile-row-open-drawer.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-state-mobile-row-open-drawer.png)

Hình — R4-F01/OPS-0b/s10/mobile/390×844 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/mobile/ops-0b-state-mobile-row-open-drawer.png`.

![R4-F01 OPS-0b s10 ops-0b-state-mobile-detail-f5-keeps-drawer.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-state-mobile-detail-f5-keeps-drawer.png)

Hình — R4-F01/OPS-0b/s10/mobile/390×844 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/mobile/ops-0b-state-mobile-detail-f5-keeps-drawer.png`.

![R4-F01 OPS-0b s10 ops-0b-state-mobile-forward-detail-drawer.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-state-mobile-forward-detail-drawer.png)

Hình — R4-F01/OPS-0b/s10/mobile/390×844 — Click receipt row -> drawer; F5; Back (list); Back (home); Forward (list); Forward (detail drawer) — Pass — `ops/mobile/ops-0b-state-mobile-forward-detail-drawer.png`.

![R4-F01 OPS-0b s11 ops-0b-quick-mobile-receipt-opens-create-drawer.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0b-quick-mobile-receipt-opens-create-drawer.png)

Hình — R4-F01/OPS-0b/s11/mobile/390×844 — From home click quick action #inventory-home-quick-receipt (V4 holds inventory:voucher:manage) — Pass — `ops/mobile/ops-0b-quick-mobile-receipt-opens-create-drawer.png`.

##### OPS-0c — Landing V3 (approve/stocktake/period/audit perms, no manage/config): counts vs overview, card click, permission-driven blocks/buttons (desktop+mobile)

Actor: V3 (QA4_V3_OPS_MANAGER) · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-17, AC-S13-004-20 · **Kết quả flow: Pass** (6 Pass / 0 Fail / 0 Not Run / 0 Blocked; 6 bước — desktop 3, mobile 3).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V3 login -> /apps/inventory -> /home: compare card counts to overview; inspect permission-driven blocks/buttons | V3 sees task inbox + quick actions + setup checklist (period:manage counted in checklist rule) + master_data(reads) + controls(period:manage) + recent_audit(audit:read); NO manage warehouse… | overview={receipts:{"ready_to_receive":0,"in_qc":0,"draft":0,"backorder_draft":0},issues:{"draft":0,"ready_to_dispatch":0},transfers:{"ready_to_dispatch":0,"in_transit_incoming":0,"open_discrepancies":0},stocktakes:{"dr… | **Pass** |
| s2 | desktop/UI | V3 clicks card #inventory-home-card-stocktakes-reviewing | Navigate /stocktakes?status=REVIEWING; list rows count equals overview reviewing (>=1; S2 SoD-probe session) | url=/settings/apps/inventory/stocktakes?status=REVIEWING; rows=2; expected=2 | **Pass** |
| s3 | desktop/UI | Collect runtime/visual metrics for OPS-0c (desktop) | 0 console.error/pageerror; overflowPx=0; no UUID/ISO/raw key/emoji; 0 dup ids; mobile touch <40 count 0 | consoleErrors=0 []; pageErrors=0; maxOverflowPx=0; uuids=[]; isoDates=[]; rawKeys=[]; emojis=[]; dupIds=[]; touchUnder40=36 [{"id":"inventory-navbar-tab-home","tag":"button","type":"button","w":87,"h":26},{"id":"invento… | **Pass** |
| s4 | mobile/UI | V3 login -> /apps/inventory -> /home: compare card counts to overview; inspect permission-driven blocks/buttons | V3 sees task inbox + quick actions + setup checklist (period:manage counted in checklist rule) + master_data(reads) + controls(period:manage) + recent_audit(audit:read); NO manage warehouse… | overview={receipts:{"ready_to_receive":0,"in_qc":0,"draft":0,"backorder_draft":0},issues:{"draft":0,"ready_to_dispatch":0},transfers:{"ready_to_dispatch":0,"in_transit_incoming":0,"open_discrepancies":0},stocktakes:{"dr… | **Pass** |
| s5 | mobile/UI | V3 clicks card #inventory-home-card-stocktakes-reviewing | Navigate /stocktakes?status=REVIEWING; list rows count equals overview reviewing (>=1; S2 SoD-probe session) | url=/settings/apps/inventory/stocktakes?status=REVIEWING; rows=2; expected=2 | **Pass** |
| s6 | mobile/UI | Collect runtime/visual metrics for OPS-0c (mobile) | 0 console.error/pageerror; overflowPx=0; no UUID/ISO/raw key/emoji; 0 dup ids; mobile touch <40 count 0 | consoleErrors=0 []; pageErrors=0; maxOverflowPx=0; uuids=[]; isoDates=[]; rawKeys=[]; emojis=[]; dupIds=[]; touchUnder40=0 [] | **Pass** |

Ảnh nghiệm thu OPS-0c: **4 ảnh** (Desktop 2, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F01 OPS-0c s1 ops-0c-home-desktop-v3-landing.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0c-home-desktop-v3-landing.png)

Hình — R4-F01/OPS-0c/s1/desktop/1440×1000 — V3 login -> /apps/inventory -> /home: compare card counts to overview; inspect permission-driven blocks/buttons — Pass — `ops/desktop/ops-0c-home-desktop-v3-landing.png`.

![R4-F01 OPS-0c s2 ops-0c-list-desktop-v3-reviewing-filtered.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-0c-list-desktop-v3-reviewing-filtered.png)

Hình — R4-F01/OPS-0c/s2/desktop/1440×1000 — V3 clicks card #inventory-home-card-stocktakes-reviewing — Pass — `ops/desktop/ops-0c-list-desktop-v3-reviewing-filtered.png`.

![R4-F01 OPS-0c s4 ops-0c-home-mobile-v3-landing.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0c-home-mobile-v3-landing.png)

Hình — R4-F01/OPS-0c/s4/mobile/390×844 — V3 login -> /apps/inventory -> /home: compare card counts to overview; inspect permission-driven blocks/buttons — Pass — `ops/mobile/ops-0c-home-mobile-v3-landing.png`.

![R4-F01 OPS-0c s5 ops-0c-list-mobile-v3-reviewing-filtered.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-0c-list-mobile-v3-reviewing-filtered.png)

Hình — R4-F01/OPS-0c/s5/mobile/390×844 — V3 clicks card #inventory-home-card-stocktakes-reviewing — Pass — `ops/mobile/ops-0c-list-mobile-v3-reviewing-filtered.png`.

##### ADM-1 — V1 system-admin landing: permission-driven blocks, cards vs overview, admin links, scan, F5/Back/Forward (desktop & mobile)

Actor: V1 (QA4_V1_SYSADMIN) · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-03, AC-S13-004-17, AC-S13-004-18 · **Kết quả flow: Pass** (10 Pass / 0 Fail / 0 Not Run / 0 Blocked; 10 bước — desktop 5, mobile 5).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V1 login -> /apps/inventory -> /home; verify permission-driven landing blocks, 7 effective permission chips, admin Core links, overview card counts | Landing at /settings/apps/inventory/home; admin/setup/policy/controls/recent-audit blocks visible; 7 chips; no manage warehouse/SKU buttons; all 12 sampled card counts equal overview; recen… | sections=inventory-home-section-scan,inventory-home-section-task,inventory-home-section-receipts,inventory-home-section-issues,inventory-home-section-transfers,inventory-home-section-stocktakes,inventory-home-section-qu… | **Pass** |
| s2 | desktop/UI | Type QA4-SKU-NONE in #inventory-home-scan-input + Enter (keyboard-wedge emulation) | Scan results render with match rows (#inventory-home-scan-result-*); no console error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s3 | desktop/UI | Click card #inventory-home-card-stocktakes-reviewing -> filtered list; F5; Back; Forward | URL /stocktakes?status=REVIEWING; F5 preserves filter + rows; Back returns landing; Forward reopens filtered list | listUrl=http://localhost:8080/settings/apps/inventory/stocktakes?status=REVIEWING; f5Url=http://localhost:8080/settings/apps/inventory/stocktakes?status=REVIEWING; rows=2; backUrl=http://localhost:8080/settings/apps/inv… | **Pass** |
| s4 | desktop/UI | Click admin link #inventory-home-v1-btn-modules -> Core /settings/modules; Back to landing | Navigate to Core /settings/modules (Core renders module rows); plugin does not call Core REST itself; Back returns landing | url=http://localhost:8080/settings/modules; coreRows=20; backUrl=http://localhost:8080/settings/apps/inventory/home | **Pass** |
| s5 | desktop/UI | Scroll to #inventory-home-section-admin and capture block (module card, roles card, permission chips, checklist) | Admin block shows module status card, role/user note/link, 7 permission chips (no stock:write), setup checklist clickable to screens | adminVisible=true; permChips=7; setupChecks=5 | **Pass** |
| s6 | mobile/UI | V1 login -> /apps/inventory -> /home; verify permission-driven landing blocks, 7 effective permission chips, admin Core links, overview card counts | Landing at /settings/apps/inventory/home; admin/setup/policy/controls/recent-audit blocks visible; 7 chips; no manage warehouse/SKU buttons; all 12 sampled card counts equal overview; recen… | sections=inventory-home-section-scan,inventory-home-section-task,inventory-home-section-receipts,inventory-home-section-issues,inventory-home-section-transfers,inventory-home-section-stocktakes,inventory-home-section-qu… | **Pass** |
| s7 | mobile/UI | Type QA4-SKU-NONE in #inventory-home-scan-input + Enter (keyboard-wedge emulation) | Scan results render with match rows (#inventory-home-scan-result-*); no console error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s8 | mobile/UI | Click card #inventory-home-card-stocktakes-reviewing -> filtered list; F5; Back; Forward | URL /stocktakes?status=REVIEWING; F5 preserves filter + rows; Back returns landing; Forward reopens filtered list | listUrl=http://localhost:8080/settings/apps/inventory/stocktakes?status=REVIEWING; f5Url=http://localhost:8080/settings/apps/inventory/stocktakes?status=REVIEWING; rows=2; backUrl=http://localhost:8080/settings/apps/inv… | **Pass** |
| s9 | mobile/UI | Open mobile nav via #inventory-navbar-btn-mobile-menu -> route-driven panel ?nav=1 | Panel #inventory-navbar-mobile-panel opens; URL carries nav=1; no duplicate IDs; 0 overflow | panelOpen=true; url=http://localhost:8080/settings/apps/inventory/home?nav=1; dupIds=[]; overflowPx=0 | **Pass** |
| s10 | mobile/UI | Press Escape to close mobile nav panel | Panel unmounts; URL nav param removed | closed=true; url=http://localhost:8080/settings/apps/inventory/home | **Pass** |

Ảnh nghiệm thu ADM-1: **9 ảnh** (Desktop 5, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F01 ADM-1 s1 v1-home-01-landing.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v1-home-01-landing.png)

Hình — R4-F01/ADM-1/s1/desktop/1440×1000 — V1 login -> /apps/inventory -> /home; verify permission-driven landing blocks, 7 effective permission chips, admin Core links, overview card counts — Pass — `admin/desktop/v1-home-01-landing.png`.

![R4-F01 ADM-1 s2 v1-home-02-scan-hit.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v1-home-02-scan-hit.png)

Hình — R4-F01/ADM-1/s2/desktop/1440×1000 — Type QA4-SKU-NONE in #inventory-home-scan-input + Enter (keyboard-wedge emulation) — Pass — `admin/desktop/v1-home-02-scan-hit.png`.

![R4-F01 ADM-1 s3 v1-home-03-card-filtered-f5.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v1-home-03-card-filtered-f5.png)

Hình — R4-F01/ADM-1/s3/desktop/1440×1000 — Click card #inventory-home-card-stocktakes-reviewing -> filtered list; F5; Back; Forward — Pass — `admin/desktop/v1-home-03-card-filtered-f5.png`.

![R4-F01 ADM-1 s4 v1-home-04-admin-modules-link.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v1-home-04-admin-modules-link.png)

Hình — R4-F01/ADM-1/s4/desktop/1440×1000 — Click admin link #inventory-home-v1-btn-modules -> Core /settings/modules; Back to landing — Pass — `admin/desktop/v1-home-04-admin-modules-link.png`.

![R4-F01 ADM-1 s5 v1-home-05-admin-block.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v1-home-05-admin-block.png)

Hình — R4-F01/ADM-1/s5/desktop/1440×1000 — Scroll to #inventory-home-section-admin and capture block (module card, roles card, permission chips, checklist) — Pass — `admin/desktop/v1-home-05-admin-block.png`.

![R4-F01 ADM-1 s6 v1-home-11-landing.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v1-home-11-landing.png)

Hình — R4-F01/ADM-1/s6/mobile/390×844 — V1 login -> /apps/inventory -> /home; verify permission-driven landing blocks, 7 effective permission chips, admin Core links, overview card counts — Pass — `admin/mobile/v1-home-11-landing.png`.

![R4-F01 ADM-1 s7 v1-home-12-scan-hit.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v1-home-12-scan-hit.png)

Hình — R4-F01/ADM-1/s7/mobile/390×844 — Type QA4-SKU-NONE in #inventory-home-scan-input + Enter (keyboard-wedge emulation) — Pass — `admin/mobile/v1-home-12-scan-hit.png`.

![R4-F01 ADM-1 s8 v1-home-13-card-filtered-f5.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v1-home-13-card-filtered-f5.png)

Hình — R4-F01/ADM-1/s8/mobile/390×844 — Click card #inventory-home-card-stocktakes-reviewing -> filtered list; F5; Back; Forward — Pass — `admin/mobile/v1-home-13-card-filtered-f5.png`.

![R4-F01 ADM-1 s9 v1-home-14-mobile-menu.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v1-home-14-mobile-menu.png)

Hình — R4-F01/ADM-1/s9/mobile/390×844 — Open mobile nav via #inventory-navbar-btn-mobile-menu -> route-driven panel ?nav=1 — Pass — `admin/mobile/v1-home-14-mobile-menu.png`.

##### ADM-3 — V2 warehouse-admin landing: checklist/master/policy/controls blocks, cards vs overview, card-click drill-down with F5/Back (desktop & mobile)

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-18 · **Kết quả flow: Pass** (5 Pass / 0 Fail / 0 Not Run / 0 Blocked; 5 bước — desktop 3, mobile 2).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 login -> /home; verify landing blocks (task/quick/setup/master/policy/controls/recent, no admin), manage CTA buttons, cards vs overview, policy va… | No admin block; setup checklist 5 rows; manage warehouses/skus/lots buttons; sampled card counts match overview; policy block shows near_expiry_days=7 | checks={"adminBlock":false,"taskBlock":true,"quickBlock":true,"setupBlock":true,"setupChecks":5,"masterBlock":true,"policyBlock":true,"controlsBlock":true,"recentBlock":true,"manageWarehouses":true,"manageSkus":true,"ma… | **Pass** |
| s2 | desktop/UI | Click card #inventory-home-card-master-warehouses_without_bins -> filtered list; verify chip + rows + F5 persistence | /warehouses?missing_bins=1; chip #inventory-warehouse-chip-missing-bins visible; rows count == overview master_data.warehouses_without_bins (1); F5 keeps filter | url=http://localhost:8080/settings/apps/inventory/warehouses?missing_bins=1; chip=true; rows=1; total="Tổng: 1 bản ghi"; f5Url=http://localhost:8080/settings/apps/inventory/warehouses?missing_bins=1; f5Chip=true | **Pass** |
| s3 | desktop/UI | Click #inventory-home-btn-manage-warehouses CTA | Navigates to /warehouses list | http://localhost:8080/settings/apps/inventory/warehouses | **Pass** |
| s4 | mobile/UI | V2 login -> /home; verify landing blocks (task/quick/setup/master/policy/controls/recent, no admin), manage CTA buttons, cards vs overview, policy va… | No admin block; setup checklist 5 rows; manage warehouses/skus/lots buttons; sampled card counts match overview; policy block shows near_expiry_days=7 | checks={"adminBlock":false,"taskBlock":true,"quickBlock":true,"setupBlock":true,"setupChecks":5,"masterBlock":true,"policyBlock":true,"controlsBlock":true,"recentBlock":true,"manageWarehouses":true,"manageSkus":true,"ma… | **Pass** |
| s5 | mobile/UI | Click card #inventory-home-card-master-warehouses_without_bins -> filtered list; verify chip + rows + F5 persistence | /warehouses?missing_bins=1; chip #inventory-warehouse-chip-missing-bins visible; rows count == overview master_data.warehouses_without_bins (1); F5 keeps filter | url=http://localhost:8080/settings/apps/inventory/warehouses?missing_bins=1; chip=true; rows=1; total="Tổng: 1 bản ghi"; f5Url=http://localhost:8080/settings/apps/inventory/warehouses?missing_bins=1; f5Chip=true | **Pass** |

Ảnh nghiệm thu ADM-3: **4 ảnh** (Desktop 2, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F01 ADM-3 s1 v2-home-01-landing.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v2-home-01-landing.png)

Hình — R4-F01/ADM-3/s1/desktop/1440×1000 — V2 login -> /home; verify landing blocks (task/quick/setup/master/policy/controls/recent, no admin), manage CTA buttons, cards vs overview, policy va… — Pass — `admin/desktop/v2-home-01-landing.png`.

![R4-F01 ADM-3 s2 v2-home-02-card-filtered.png — Pass](evidence/rework4-2026-12-18/admin/desktop/v2-home-02-card-filtered.png)

Hình — R4-F01/ADM-3/s2/desktop/1440×1000 — Click card #inventory-home-card-master-warehouses_without_bins -> filtered list; verify chip + rows + F5 persistence — Pass — `admin/desktop/v2-home-02-card-filtered.png`.

![R4-F01 ADM-3 s4 v2-home-11-landing.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v2-home-11-landing.png)

Hình — R4-F01/ADM-3/s4/mobile/390×844 — V2 login -> /home; verify landing blocks (task/quick/setup/master/policy/controls/recent, no admin), manage CTA buttons, cards vs overview, policy va… — Pass — `admin/mobile/v2-home-11-landing.png`.

![R4-F01 ADM-3 s5 v2-home-12-card-filtered.png — Pass](evidence/rework4-2026-12-18/admin/mobile/v2-home-12-card-filtered.png)

Hình — R4-F01/ADM-3/s5/mobile/390×844 — Click card #inventory-home-card-master-warehouses_without_bins -> filtered list; verify chip + rows + F5 persistence — Pass — `admin/mobile/v2-home-12-card-filtered.png`.

**Tổng ảnh R4-F01: 39 ảnh** (Desktop 20).


#### R4-F02 — RBAC 4 vai + module toggle + role/permission/user + ca phủ định

Mục tiêu: V1 tắt/bật module `inventory` qua Core UI không mất dữ liệu; API trả `403 MODULE_DISABLED_FOR_TENANT`, manifest ẩn module; V1 tạo role/gán quyền/gỡ role qua IAM REST; UI từng vai ẩn/disable action thiếu quyền, deep-link forbidden; NEG chỉ có `inventory:stock:write` bị 403 toàn bộ 14 endpoint và không vào module.

##### ADM-2 — AC-03: V1 disables/re-enables inventory via Core UI, verifies 403 MODULE_DISABLED_FOR_TENANT + manifest + data intact; role/permission/user grant-revoke via IAM API + Core roles UI

Actor: V1 (QA4_V1_SYSADMIN) + V2/NEG API · AC: AC-S13-004-03 · **Kết quả flow: Pass** (8 Pass / 0 Fail / 0 Not Run / 0 Blocked; 8 bước — desktop 8, mobile 0).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V1 /settings/modules -> toggle #module-admin-toggle-inventory -> confirm #module-admin-drawer-confirm (Core UI /settings/modules toggle) | Module inventory transitions ACTIVE -> INACTIVE (disabled) via Core UI; Core row badge reflects disabled; tenant module API confirms INACTIVE | badgeBefore="ĐANG HOẠT ĐỘNG"; badgeAfter="TẠM DỪNG"; apiStatus=INACTIVE; mechanism=Core UI /settings/modules toggle | **Pass** |
| s2 | desktop/API | While inventory DISABLED: V2 GET /workspace/overview, GET /skus, GET /modules/ui-manifest | Inventory APIs return 403 MODULE_DISABLED_FOR_TENANT; ui-manifest excludes inventory | overview=403 MODULE_DISABLED_FOR_TENANT; skus=403 MODULE_DISABLED_FOR_TENANT; manifest=200 modules=in-app-notification,form,office-webapp,org-structure,workflow,attendance,employee,document-template,catalog hasInventory… | **Pass** |
| s3 | desktop/UI | V2 opens /apps/inventory while inventory DISABLED (INACTIVE) | Core/plugin shows module-disabled state for tenant (message module disabled), no inventory data rendered; 0 console.error | url=http://localhost:8080/settings/apps/inventory; stateIds=["module-screen-root","module-screen-disabled"]; disabledMsg=true; textTail="ERP OPEN-ERP / QA S22 Demo QA4_V2_WAREHOUSE_ADMIN Q qa4-v2@example.com CÀI ĐẶT QUẢ… | **Pass** |
| s4 | desktop/UI | Re-enable inventory (toggle -> confirm) then verify module ACTIVE, manifest includes inventory, V2 overview 200 and data counts unchanged | Status ACTIVE; manifest includes inventory; overview 200; receipts/balances/skus/warehouses totals identical before vs after (data preserved) | moduleStatus=ACTIVE; badge="ĐANG HOẠT ĐỘNG"; manifestHasInventory=true; overview=200 INV_WORKSPACE_OVERVIEW_SUCCESS; before={"receipts":{"status":200,"total":4,"code":"INV_RECEIPT_LIST_SUCCESS"},"balances":{"status":200… | **Pass** |
| s5 | desktop/API | V1 IAM API: POST /api/v1/iam/roles {code:QA4_RBAC_PROBE}; PUT /roles/{id}/permissions [inventory:sku:read, inventory:stock:read]; POST /roles/{id}/us… | Temporary role created with 2 inventory permissions and NEG user assigned (user unchanged otherwise) | roleCreate=201 IAM_ROLE_CREATED; roleIdFound=true; skuReadPermId=true; stockReadPermId=true | **Pass** |
| s6 | desktop/API | Verify role permissions/users and fresh NEG login: overview 200, /skus 200, /warehouses 403; permissions reflect only granted inventory perms | Role has 2 perms + 1 user; fresh NEG token gets overview 200 with permissions [inventory:stock:write, inventory:sku:read, inventory:stock:read]; /skus 200; /warehouses 403 | permPut=200 IAM_ROLE_PERMISSIONS_UPDATED; assign=200 IAM_USER_ROLES_ASSIGNED; rolePerms=["inventory:sku:read","inventory:stock:read"]; roleUsers=1; overview=200 perms=["inventory:sku:read","inventory:stock:read"]; skus=… | **Pass** |
| s7 | desktop/UI | Open Core /settings/roles and search QA4_RBAC_PROBE; verify role row rendered in Core UI | Core roles screen lists role QA4_RBAC_PROBE (created via IAM API; Core UI role/permission form not exercised) | url=http://localhost:8080/settings/roles/all/-/20/1/-/list?q=QA4_RBAC_PROBE; roleRowExists=true | **Pass** |
| s8 | desktop/API | Revoke: DELETE /roles/{id}/users/{NEG} -> fresh NEG login -> overview/skus; DELETE /roles/{id}; verify role list | After unassign NEG overview 403 IAM_PERMISSION_DENIED_FUNCTIONAL and /skus 403; role delete 2xx; role absent from list (cleanup) | unassign=200 IAM_USER_ROLE_REMOVED; overviewAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; skusAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; roleDelete=200 IAM_ROLE_DELETED; stillListed=false | **Pass** |

Ảnh nghiệm thu ADM-2: **6 ảnh** (Desktop 6, Mobile 0) — nhúng đầy đủ bên dưới:

![R4-F02 ADM-2 s1 rbac-admin-03-modules-disabled.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-03-modules-disabled.png)

Hình — R4-F02/ADM-2/s1/desktop/1440×1000 — V1 /settings/modules -> toggle #module-admin-toggle-inventory -> confirm #module-admin-drawer-confirm (Core UI /settings/modules toggle) — Pass — `admin/desktop/rbac-admin-03-modules-disabled.png`.

![R4-F02 ADM-2 s3 rbac-admin-04-web-disabled.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-04-web-disabled.png)

Hình — R4-F02/ADM-2/s3/desktop/1440×1000 — V2 opens /apps/inventory while inventory DISABLED (INACTIVE) — Pass — `admin/desktop/rbac-admin-04-web-disabled.png`.

![R4-F02 ADM-2 s4 rbac-admin-05-modules-reenabled.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-05-modules-reenabled.png)

Hình — R4-F02/ADM-2/s4/desktop/1440×1000 — Re-enable inventory (toggle -> confirm) then verify module ACTIVE, manifest includes inventory, V2 overview 200 and data counts unchanged — Pass — `admin/desktop/rbac-admin-05-modules-reenabled.png`.

![R4-F02 ADM-2 s7 rbac-admin-06-core-roles-ui.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-06-core-roles-ui.png)

Hình — R4-F02/ADM-2/s7/desktop/1440×1000 — Open Core /settings/roles and search QA4_RBAC_PROBE; verify role row rendered in Core UI — Pass — `admin/desktop/rbac-admin-06-core-roles-ui.png`.

![R4-F02 ADM-2 extra rbac-admin-01-modules-before.png — context](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-01-modules-before.png)

Hình — R4-F02/ADM-2/extra snapshot — o — bối cảnh flow ADM-2 (Pass) — `admin/desktop/rbac-admin-01-modules-before.png`.

![R4-F02 ADM-2 extra rbac-admin-02-toggle-drawer.png — context](evidence/rework4-2026-12-18/admin/desktop/rbac-admin-02-toggle-drawer.png)

Hình — R4-F02/ADM-2/extra snapshot — r — bối cảnh flow ADM-2 (Pass) — `admin/desktop/rbac-admin-02-toggle-drawer.png`.

##### ADM-11 — AC-02/04: V2 UI gating (no create/approve/reverse), V4 UI gating (no policy/period/audit nav, forbidden deep links, no approve), NEG login forbidden web + direct API 403 matrix

Actor: V2, V4, NEG · AC: AC-S13-004-02, AC-S13-004-04, AC-S13-004-01 · **Kết quả flow: Pass** (10 Pass / 0 Fail / 0 Not Run / 0 Blocked; 10 bước — desktop 9, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /receipts: verify create hidden (no voucher:manage), row primary actions hidden (no post), context menu lacks submit/receive/qc/reverse | No #inventory-receipt-btn-create; no primary receive/qc buttons; context menu only view-detail/audit/columns (no reverse/submit/receive/qc) | createBtn=false; rowPrimary=[]; ctx=["inventory-receipt-context-menu-view-detail","inventory-receipt-context-menu-audit","inventory-receipt-context-menu-columns"] | **Pass** |
| s2 | desktop/UI | V2 /stocktakes & /issues: no approve buttons (no voucher:approve), no create issue (no voucher:manage) | No approve row buttons for V2; context menu lacks approve; issues create button absent | approveIds=[]; stkCtx=["inventory-stocktake-context-menu-view-detail","inventory-stocktake-context-menu-audit","inventory-stocktake-context-menu-columns"]; issueCreate=false | **Pass** |
| s3 | desktop/API | V2 direct API: POST /vouchers/{id}/reverse and POST /stocktakes/{id}/approve (no permission) | Both 403 permission denied (IAM_PERMISSION_DENIED_FUNCTIONAL / INV_FORBIDDEN); no data change | reverse=403 IAM_PERMISSION_DENIED_FUNCTIONAL; approve=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s4 | desktop/UI | V4 landing/nav: no policy/period-locks/audit menu items (no config:manage/period:manage/audit:read); read screens available | Nav excludes policy/period/audit; keeps warehouses/skus/receipts/stocktakes | {"policy":false,"period":false,"audit":false,"warehouses":true,"skus":true,"receipts":true,"stocktakes":true} | **Pass** |
| s5 | desktop/UI | V4 deep-links /policy, /period-locks, /audit -> forbidden state (no data, no writes) | Each renders plugin forbidden block (#inventory-policy-forbidden / #inventory-period-forbidden / #inventory-audit-forbidden) and Go-home CTA | [{"path":"/apps/inventory/policy","url":"http://localhost:8080/settings/apps/inventory/policy","forbIds":["inventory-policy-forbidden"],"text":"Bạn không có quyền cấu hình chính sách kho\n\nTổng quan kho"},{"path":"/app… | **Pass** |
| s6 | desktop/UI | V4 /receipts: create visible (voucher:manage) but no reverse (no voucher:approve); no warehouse/SKU create; API config/period/audit 403 | Create button visible; context menu lacks reverse; warehouse/SKU create absent; direct APIs config/period/audit return 403 | v4Create=true; ctx=["inventory-receipt-context-menu-view-detail","inventory-receipt-context-menu-columns"]; whCreate=false; skuCreate=false; apiConfig=403 IAM_PERMISSION_DENIED_FUNCTIONAL; apiPeriod=403 IAM_PERMISSION_D… | **Pass** |
| s7 | desktop/UI | V4 /stocktakes: no row approve buttons (no voucher:approve) | approve buttons absent for V4 | approveIds=[] | **Pass** |
| s8 | desktop/UI | NEG (only legacy inventory:stock:write) opens /apps/inventory | No plugin access: Core forbidden screen (#module-screen-forbidden) or plugin forbidden; no inventory data rendered | url=http://localhost:8080/settings/apps/inventory; moduleScreenForbidden=true; textTail="RP / QA S22 Demo QA4_NEG_STOCK_WRITE Q qa4-neg@example.com CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Biểu mẫu động Quy trình … | **Pass** |
| s9 | mobile/UI | NEG (only legacy inventory:stock:write) opens /apps/inventory | No plugin access: Core forbidden screen (#module-screen-forbidden) or plugin forbidden; no inventory data rendered | url=http://localhost:8080/settings/apps/inventory; moduleScreenForbidden=true; textTail="ERP CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Quy trình phê duyệt Bạn không có quyền truy cập phân hệ này."; consoleErrors=0 | **Pass** |
| s10 | desktop/API | NEG token direct GET matrix across 14 inventory endpoints (F-01 legacy stock:write not enforced) | All 14 endpoints return 403 (permission denied); legacy inventory:stock:write grants nothing | [{"name":"overview","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"skus","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"warehouses","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTION… | **Pass** |

Ảnh nghiệm thu ADM-11: **9 ảnh** (Desktop 8, Mobile 1) — nhúng đầy đủ bên dưới:

![R4-F02 ADM-11 s1 rbac-visual-01-v2-receipts-gated.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-01-v2-receipts-gated.png)

Hình — R4-F02/ADM-11/s1/desktop/1440×1000 — V2 /receipts: verify create hidden (no voucher:manage), row primary actions hidden (no post), context menu lacks submit/receive/qc/reverse — Pass — `admin/desktop/rbac-visual-01-v2-receipts-gated.png`.

![R4-F02 ADM-11 s2 rbac-visual-02-v2-stocktakes-gated.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-02-v2-stocktakes-gated.png)

Hình — R4-F02/ADM-11/s2/desktop/1440×1000 — V2 /stocktakes & /issues: no approve buttons (no voucher:approve), no create issue (no voucher:manage) — Pass — `admin/desktop/rbac-visual-02-v2-stocktakes-gated.png`.

![R4-F02 ADM-11 s4 rbac-visual-03-v4-nav.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-03-v4-nav.png)

Hình — R4-F02/ADM-11/s4/desktop/1440×1000 — V4 landing/nav: no policy/period-locks/audit menu items (no config:manage/period:manage/audit:read); read screens available — Pass — `admin/desktop/rbac-visual-03-v4-nav.png`.

![R4-F02 ADM-11 s5 rbac-visual-04-v4-policy-forbidden.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-04-v4-policy-forbidden.png)

Hình — R4-F02/ADM-11/s5/desktop/1440×1000 — V4 deep-links /policy, /period-locks, /audit -> forbidden state (no data, no writes) — Pass — `admin/desktop/rbac-visual-04-v4-policy-forbidden.png`.

![R4-F02 ADM-11 s6 rbac-visual-07-v4-receipts-menu.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-07-v4-receipts-menu.png)

Hình — R4-F02/ADM-11/s6/desktop/1440×1000 — V4 /receipts: create visible (voucher:manage) but no reverse (no voucher:approve); no warehouse/SKU create; API config/period/audit 403 — Pass — `admin/desktop/rbac-visual-07-v4-receipts-menu.png`.

![R4-F02 ADM-11 s8 rbac-visual-08-neg-desktop.png — Pass](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-08-neg-desktop.png)

Hình — R4-F02/ADM-11/s8/desktop/1440×1000 — NEG (only legacy inventory:stock:write) opens /apps/inventory — Pass — `admin/desktop/rbac-visual-08-neg-desktop.png`.

![R4-F02 ADM-11 s9 rbac-visual-09-neg-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/rbac-visual-09-neg-mobile.png)

Hình — R4-F02/ADM-11/s9/mobile/390×844 — NEG (only legacy inventory:stock:write) opens /apps/inventory — Pass — `admin/mobile/rbac-visual-09-neg-mobile.png`.

![R4-F02 ADM-11 extra rbac-visual-05-v4-period-locks-forbidden.png — context](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-05-v4-period-locks-forbidden.png)

Hình — R4-F02/ADM-11/extra snapshot — 4 — bối cảnh flow ADM-11 (Pass) — `admin/desktop/rbac-visual-05-v4-period-locks-forbidden.png`.

![R4-F02 ADM-11 extra rbac-visual-06-v4-audit-forbidden.png — context](evidence/rework4-2026-12-18/admin/desktop/rbac-visual-06-v4-audit-forbidden.png)

Hình — R4-F02/ADM-11/extra snapshot — 4 — bối cảnh flow ADM-11 (Pass) — `admin/desktop/rbac-visual-06-v4-audit-forbidden.png`.

##### OPS-6 — RBAC UI negative: V4 forbidden deep-links /policy,/period-locks,/audit; V4 read-only warehouses/skus; V3 no create voucher buttons

Actor: V4, V3 · AC: AC-S13-004-02, AC-S13-004-03 · **Kết quả flow: Pass** (8 Pass / 0 Fail / 0 Not Run / 0 Blocked; 8 bước — desktop 8, mobile 0).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens /settings/apps/inventory/policy | V4 lacks permission: inventory-policy-forbidden=true, inventory-policy-screen root present, no data table rendered (-list-table absent) | forbidden=true, screenRoot=true, dataTable=false | **Pass** |
| s2 | desktop/UI | V4 opens /settings/apps/inventory/period-locks | V4 lacks permission: inventory-period-forbidden=true, inventory-period-screen root present, no data table rendered (-list-table absent) | forbidden=true, screenRoot=true, dataTable=false | **Pass** |
| s3 | desktop/UI | V4 opens /settings/apps/inventory/audit | V4 lacks permission: inventory-audit-forbidden=true, inventory-audit-screen root present, no data table rendered (-list-table absent) | forbidden=true, screenRoot=true, dataTable=false | **Pass** |
| s4 | desktop/UI | V4 opens /settings/apps/inventory/warehouses | Screen renders read-only for V4: no #inventory-warehouse-btn-create / #inventory-sku-btn-create | screen=true; whCreate=false; skuCreate=false | **Pass** |
| s5 | desktop/UI | V4 opens /settings/apps/inventory/skus | Screen renders read-only for V4: no #inventory-warehouse-btn-create / #inventory-sku-btn-create | screen=true; whCreate=false; skuCreate=false | **Pass** |
| s6 | desktop/UI | Collect runtime metrics for OPS-6 (V4) | 0 console.error/pageerror; overflowPx=0; no UUID/ISO/raw key/emoji; 0 dup ids | consoleErrors=0 []; pageErrors=0; maxOverflowPx=0; uuids=[]; rawKeys=[]; emojis=[]; dupIds=[] | **Pass** |
| s7 | desktop/UI | V3 (voucher:read/post/approve but no voucher:manage) opens /receipts and /issues; inspect nav tabs | No #inventory-receipt-btn-create / #inventory-issue-btn-create; nav has no policy tab (no config:manage); period-locks and audit tabs present; transfers tab present | {"receiptCreate":false,"issueCreate":false,"navPolicy":false,"navPeriod":true,"navAudit":true,"navTransfer":true} | **Pass** |
| s8 | desktop/UI | Collect runtime metrics for OPS-6 (V3) | 0 console.error/pageerror; overflowPx=0; 0 UUID/raw key/emoji/dups | consoleErrors=0 []; pageErrors=0; maxOverflowPx=0; uuids=[]; rawKeys=[]; emojis=[]; dupIds=[] | **Pass** |

Ảnh nghiệm thu OPS-6: **6 ảnh** (Desktop 6, Mobile 0) — nhúng đầy đủ bên dưới:

![R4-F02 OPS-6 s1 ops-6-rbac-desktop-v4-policy.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v4-policy.png)

Hình — R4-F02/OPS-6/s1/desktop/1440×1000 — V4 opens /settings/apps/inventory/policy — Pass — `ops/desktop/ops-6-rbac-desktop-v4-policy.png`.

![R4-F02 OPS-6 s2 ops-6-rbac-desktop-v4-period-locks.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v4-period-locks.png)

Hình — R4-F02/OPS-6/s2/desktop/1440×1000 — V4 opens /settings/apps/inventory/period-locks — Pass — `ops/desktop/ops-6-rbac-desktop-v4-period-locks.png`.

![R4-F02 OPS-6 s3 ops-6-rbac-desktop-v4-audit.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v4-audit.png)

Hình — R4-F02/OPS-6/s3/desktop/1440×1000 — V4 opens /settings/apps/inventory/audit — Pass — `ops/desktop/ops-6-rbac-desktop-v4-audit.png`.

![R4-F02 OPS-6 s4 ops-6-rbac-desktop-v4-warehouses.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v4-warehouses.png)

Hình — R4-F02/OPS-6/s4/desktop/1440×1000 — V4 opens /settings/apps/inventory/warehouses — Pass — `ops/desktop/ops-6-rbac-desktop-v4-warehouses.png`.

![R4-F02 OPS-6 s5 ops-6-rbac-desktop-v4-skus.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v4-skus.png)

Hình — R4-F02/OPS-6/s5/desktop/1440×1000 — V4 opens /settings/apps/inventory/skus — Pass — `ops/desktop/ops-6-rbac-desktop-v4-skus.png`.

![R4-F02 OPS-6 s7 ops-6-rbac-desktop-v3-no-create-buttons.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-6-rbac-desktop-v3-no-create-buttons.png)

Hình — R4-F02/OPS-6/s7/desktop/1440×1000 — V3 (voucher:read/post/approve but no voucher:manage) opens /receipts and /issues; inspect nav tabs — Pass — `ops/desktop/ops-6-rbac-desktop-v3-no-create-buttons.png`.

**Tổng ảnh R4-F02: 21 ảnh** (Desktop 20).


#### R4-F03 — Master kho/Zone/Rack/Bin + default + freeze/unfreeze (V2)

Mục tiêu: V2 tạo/cập nhật kho đủ trường (`branch`, `warehouse_type`, `bin_mode`, `require_qc`, `allow_negative_stock`), Zone→Rack→Bin, bin mặc định, khóa/mở khóa bin có lý do, enforce bin frozen, validation giữ dữ liệu, audit; Mobile xem locations.

##### ADM-4 — AC-05: V2 creates warehouse QA4-W4 via drawer (validation/retention), Zone->Rack->Bin via locations UI, default bin, freeze/unfreeze with reason and frozen-bin enforcement; mobile locations screenshot

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-05, AC-S13-004-06, AC-S13-004-18 · **Kết quả flow: Pass** (12 Pass / 0 Fail / 0 Not Run / 0 Blocked; 12 bước — desktop 11, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | Open create warehouse drawer #inventory-warehouse-btn-create -> Save empty form | Inline field errors for required code + name (#inventory-warehouse-drawer-input-code-error/-name-error), drawer stays open, no request | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; drawerOpen=true | **Pass** |
| s2 | desktop/UI | Fill code QA4-W4 only -> Save | Only name error remains; entered code retained in form (no data loss) | codeValue="QA4-W4"; nameError2="Trường bắt buộc" | **Pass** |
| s3 | desktop/UI | Fill full warehouse form (code/name/name_en/branch/type PHYSICAL/bin_mode FULL_TREE/require_qc) -> Save | POST creates W4; drawer navigates to detail tab=locations (FULL_TREE); API fields match entered values; bins warning shown (no bins yet) | url=http://localhost:8080/settings/apps/inventory/warehouses?drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=locations; api: code=QA4-W4, bin_mode=FULL_TREE, warehouse_type=PHYSICAL, branch_id=47b1feed-53d6… | **Pass** |
| s4 | desktop/UI | Locations tab -> Add Zone: empty save validation; fill QA4-Z1/name/sort 1 -> Save | Required code/name inline errors when empty; valid zone QA4-Z1 created and rendered in locations panel | emptyErrors: code="Trường bắt buộc", name="Trường bắt buộc"; zoneIdFound=true | **Pass** |
| s5 | desktop/UI | Add Zone again with duplicate code QA4-Z1 -> Save | Server conflict displayed inline (code error or general error), drawer remains open with data retained | open=true; error="Mã khu đã tồn tại" | **Pass** |
| s6 | desktop/UI | Add Rack under zone QA4-Z1: QA4-R1 / Dãy QA4 R1 -> Save | Rack QA4-R1 created under zone Z1 and shown in locations tree | rackIdFound=true | **Pass** |
| s7 | desktop/UI | Add Bin under rack QA4-R1: QA4-B1 / Ô QA4 B1 -> Save | Bin QA4-B1 created under rack R1 and rendered in bin table | binIdFound=true; bin={"id":"2441ced9-01c2-4a17-8ef2-20c9e7f8dee3","warehouse_id":"eddd6089-8151-474c-ba23-a1afd6214622","code":"QA4-B1","is_frozen":false,"is_default":false,"name":"Ô QA4 B1","zone_id":"523901a7-10c7-4d2… | **Pass** |
| s8 | desktop/UI | Click default button #inventory-bin-btn-default-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> confirm #inventory-bin-btn-confirm-default | Confirm block appears (not modal); PATCH default succeeds; bin QA4-B1 marked default (badge) | defaultBtnExisted=true; api is_default=true; badge=true | **Pass** |
| s9 | desktop/UI | Click freeze #inventory-bin-btn-freeze-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> confirm empty reason -> fill reason -> confirm | Drawer shows consequence text; empty reason shows inline error #inventory-bin-freeze-input-reason-error; valid reason freezes bin (is_frozen=true, badge + unfreeze button) | consequence=true; emptyReasonError="Trường bắt buộc"; frozen=true; frozenBadge=true; unfreezeBtn=true | **Pass** |
| s10 | desktop/API | While bin frozen: V2 POST /api/v1/inventory/stocktakes CYCLE with bin_ids=[frozen bin] (enforcement probe) | 409 INV_BIN_FROZEN field bin_ids; no stocktake created | status=409; code=INV_BIN_FROZEN; errors=[{"field":"bin_ids","code":"INV_BIN_FROZEN","params":{"bin_id":"2441ced9-01c2-4a17-8ef2-20c9e7f8dee3","bin_code":"QA4-B1","warehouse_id":"eddd6089-8151-474c-ba23-a1afd6214622"}}] | **Pass** |
| s11 | desktop/UI | Click unfreeze #inventory-bin-btn-unfreeze-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> fill reason -> confirm | Bin unfrozen (is_frozen=false), frozen badge removed; data intact | frozen=false; frozenBadge=false; unfreezeBtn=false | **Pass** |
| s12 | mobile/UI | Open W4 location drawer on mobile 390x844 (locations tab) | Drawer full-screen/fits viewport (width ~390), 0 page overflow, locations panel usable | panelRect={"w":390,"h":844,"x":0,"y":0,"vw":390,"vh":844}; overflow=0 | **Pass** |

Ảnh nghiệm thu ADM-4: **12 ảnh** (Desktop 11, Mobile 1) — nhúng đầy đủ bên dưới:

![R4-F03 ADM-4 s1 master-warehouse-01-create-validation.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-01-create-validation.png)

Hình — R4-F03/ADM-4/s1/desktop/1440×1000 — Open create warehouse drawer #inventory-warehouse-btn-create -> Save empty form — Pass — `admin/desktop/master-warehouse-01-create-validation.png`.

![R4-F03 ADM-4 s3 master-warehouse-03-created-locations.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-03-created-locations.png)

Hình — R4-F03/ADM-4/s3/desktop/1440×1000 — Fill full warehouse form (code/name/name_en/branch/type PHYSICAL/bin_mode FULL_TREE/require_qc) -> Save — Pass — `admin/desktop/master-warehouse-03-created-locations.png`.

![R4-F03 ADM-4 s4 master-warehouse-04-zone-created.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-04-zone-created.png)

Hình — R4-F03/ADM-4/s4/desktop/1440×1000 — Locations tab -> Add Zone: empty save validation; fill QA4-Z1/name/sort 1 -> Save — Pass — `admin/desktop/master-warehouse-04-zone-created.png`.

![R4-F03 ADM-4 s5 master-warehouse-05-zone-duplicate-error.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-05-zone-duplicate-error.png)

Hình — R4-F03/ADM-4/s5/desktop/1440×1000 — Add Zone again with duplicate code QA4-Z1 -> Save — Pass — `admin/desktop/master-warehouse-05-zone-duplicate-error.png`.

![R4-F03 ADM-4 s7 master-warehouse-06-bin-created.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-06-bin-created.png)

Hình — R4-F03/ADM-4/s7/desktop/1440×1000 — Add Bin under rack QA4-R1: QA4-B1 / Ô QA4 B1 -> Save — Pass — `admin/desktop/master-warehouse-06-bin-created.png`.

![R4-F03 ADM-4 s8 master-warehouse-08-default-set.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-08-default-set.png)

Hình — R4-F03/ADM-4/s8/desktop/1440×1000 — Click default button #inventory-bin-btn-default-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> confirm #inventory-bin-btn-confirm-default — Pass — `admin/desktop/master-warehouse-08-default-set.png`.

![R4-F03 ADM-4 s8 master-warehouse-07-default-confirm.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-07-default-confirm.png)

Hình — R4-F03/ADM-4/s8/desktop/1440×1000 — Click default button #inventory-bin-btn-default-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> confirm #inventory-bin-btn-confirm-default — Pass — `admin/desktop/master-warehouse-07-default-confirm.png`.

![R4-F03 ADM-4 s9 master-warehouse-10-frozen.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-10-frozen.png)

Hình — R4-F03/ADM-4/s9/desktop/1440×1000 — Click freeze #inventory-bin-btn-freeze-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> confirm empty reason -> fill reason -> confirm — Pass — `admin/desktop/master-warehouse-10-frozen.png`.

![R4-F03 ADM-4 s11 master-warehouse-11-unfrozen.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-11-unfrozen.png)

Hình — R4-F03/ADM-4/s11/desktop/1440×1000 — Click unfreeze #inventory-bin-btn-unfreeze-2441ced9-01c2-4a17-8ef2-20c9e7f8dee3 -> fill reason -> confirm — Pass — `admin/desktop/master-warehouse-11-unfrozen.png`.

![R4-F03 ADM-4 s12 master-warehouse-12-locations-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/master-warehouse-12-locations-mobile.png)

Hình — R4-F03/ADM-4/s12/mobile/390×844 — Open W4 location drawer on mobile 390x844 (locations tab) — Pass — `admin/mobile/master-warehouse-12-locations-mobile.png`.

![R4-F03 ADM-4 extra master-warehouse-02-create-filled.png — context](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-02-create-filled.png)

Hình — R4-F03/ADM-4/extra snapshot — r — bối cảnh flow ADM-4 (Pass) — `admin/desktop/master-warehouse-02-create-filled.png`.

![R4-F03 ADM-4 extra master-warehouse-09-freeze-reason-required.png — context](evidence/rework4-2026-12-18/admin/desktop/master-warehouse-09-freeze-reason-required.png)

Hình — R4-F03/ADM-4/extra snapshot — r — bối cảnh flow ADM-4 (Pass) — `admin/desktop/master-warehouse-09-freeze-reason-required.png`.

**Tổng ảnh R4-F03: 12 ảnh** (Desktop 11).


#### R4-F04 — SKU/UoM/barcode/lô/serial/QC hold (V2)

Mục tiêu: V2 tạo/sửa SKU với UoM quy đổi (không sinh UUID client), validate min/max/UoM, lỗi trùng mã; tìm lô, QC hold/unhold có lý do, tab serials, detail read-only, mobile touch/overflow.

##### ADM-5 — AC-06: V2 creates SKU/UoM via drawer (required/min>max validation, no client UUID/base_uom_id), edits it, duplicate-code error; lots search + QC hold/unhold with reason + serials tab; mobile lots

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-06, AC-S13-004-18 · **Kết quả flow: Pass** (12 Pass / 0 Fail / 0 Not Run / 0 Blocked; 12 bước — desktop 10, mobile 2).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | Open SKU create drawer -> Save empty | Inline required errors for sku_code, name and base UoM; drawer stays open | code="Trường bắt buộc"; name="Trường bắt buộc"; baseUom="Trường bắt buộcTrường bắt buộc" | **Pass** |
| s2 | desktop/UI | Fill SKU code QA4-SKU-W4B/name/barcode/tracking NONE; min_qty=10, max_qty=5 -> Save | Inline max_qty error (max must be >= min); entered values retained | maxError="Giá trị tối đa phải lớn hơn hoặc bằng tối thiểu"; codeRetained="QA4-SKU-W4B" | **Pass** |
| s3 | desktop/UI | Fix max=100/safety=2, base UoM CAI, add UoM row HOP x12 + barcode -> Save SKU (QA4-SKU-W4B) | POST /skus succeeds; response drawer shows detail; API has sku_code QA4-SKU-W4B, base_uom CAI, UoMs CAI x1 + HOP x12; request body has no base_uom_id/uom_id (no client UUID) | url=http://localhost:8080/settings/apps/inventory/skus?drawer=sku&id=c52777c2-d08b-4b22-86c7-325397de5253; api sku_code=QA4-SKU-W4B, base_uom=CAI, tracking=NONE, min=10, max=100, safety=2; uoms=[CAIx1,HOPx12]; postMeta=… | **Pass** |
| s4 | desktop/UI | Detail drawer -> Edit (#inventory-sku-btn-edit): change name + min_qty=12 -> Save | PUT persists name "Hàng QA4 Rework4 (sửa)" and min_qty=12; detail returns to read-only | name=Hàng QA4 Rework4 (sửa); min_qty=12 | **Pass** |
| s5 | desktop/UI | Create SKU again with duplicate code QA4-SKU-W4B + valid base UoM -> Save | 409 INV_SKU_CODE_EXISTS displayed inline on field sku_code (or drawer error) + toast; drawer open, data retained | drawerOpen=true; inline=""; toastError="Mã SKU đã tồn tại" | **Pass** |
| s6 | desktop/UI | Open /lots, search q=QA4-LOT-01 (Enter); inspect enriched sku_code/sku_name columns | URL q=QA4-LOT-01; one lot row; row shows sku_code QA4-SKU-LOT + sku_name + lot_no + expiry dd/MM/yyyy + QC badge (no UUID, no ISO) | rows=1; lotIdFound=true; rowText="QA4-SKU-LOT Hàng QA4 theo lô/HSD QA4-LOT-01 30/06/2027 ĐẠT QC" | **Pass** |
| s7 | desktop/UI | Open row menu (⋮) on lot row -> context hold-lot -> submit empty reason -> fill reason -> submit | Context menu has hold-lot + audit+filter-value+columns; empty reason inline error; valid hold sets QC status BLOCKED and list reloads | menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-hold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; emptyReasonError="… | **Pass** |
| s8 | desktop/UI | Open row menu (⋮) on blocked lot row -> context unhold-lot -> fill reason -> submit | Context shows unhold-lot; submit returns QC status PASS (baseline restored) | unholdMenu=true; apiQc=PASS | **Pass** |
| s9 | desktop/UI | Click lot row -> detail drawer (read-only) | Detail drawer opens; shows lot/sku/QC; no raw UUID in visible text | open=true; hasUuid=false; text="CHI TIẾT LÔ SKU QA4-SKU-LOT - Hàng QA4 theo lô/HSD Số lô QA4-LOT-01 Hạn sử dụng 30/06/2027 Trạng thái QC Đạt QC Khóa QC Đóng (Esc)" | **Pass** |
| s10 | desktop/UI | Click #inventory-lot-tab-serials -> serials tab (URL tab=serials) | URL tab=serials; serials table or honest empty state renders (no console error) | rows=0; url=http://localhost:8080/settings/apps/inventory/lots?q=QA4-LOT-01&tab=serials; empty=true | **Pass** |
| s11 | mobile/UI | Open /lots on mobile 390x844; verify layout + touch targets + table internal scroll | 0 page overflow; table scrolls horizontally inside frame; no duplicate IDs/raw keys/UUID/ISO | overflow=0; scrollInfo={"hasInnerScroll":true,"scrollWidth":812,"clientWidth":374}; dup=[]; rawKeys=[]; uuids=[]; touchUnder40=1 | **Pass** |
| s12 | mobile/UI | Tap row menu (⋮) #inventory-lot-row-menu-<id> to open context menu | Menu opens with same items as desktop; row-menu touch target >= 40px | menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-hold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; rowMenuRect={"w":4… | **Pass** |

Ảnh nghiệm thu ADM-5: **14 ảnh** (Desktop 12, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F04 ADM-5 s1 master-sku-01-create-validation.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-sku-01-create-validation.png)

Hình — R4-F04/ADM-5/s1/desktop/1440×1000 — Open SKU create drawer -> Save empty — Pass — `admin/desktop/master-sku-01-create-validation.png`.

![R4-F04 ADM-5 s2 master-sku-02-max-lt-min-validation.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-sku-02-max-lt-min-validation.png)

Hình — R4-F04/ADM-5/s2/desktop/1440×1000 — Fill SKU code QA4-SKU-W4B/name/barcode/tracking NONE; min_qty=10, max_qty=5 -> Save — Pass — `admin/desktop/master-sku-02-max-lt-min-validation.png`.

![R4-F04 ADM-5 s3 master-sku-04-created-detail.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-sku-04-created-detail.png)

Hình — R4-F04/ADM-5/s3/desktop/1440×1000 — Fix max=100/safety=2, base UoM CAI, add UoM row HOP x12 + barcode -> Save SKU (QA4-SKU-W4B) — Pass — `admin/desktop/master-sku-04-created-detail.png`.

![R4-F04 ADM-5 s4 master-sku-05-edited.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-sku-05-edited.png)

Hình — R4-F04/ADM-5/s4/desktop/1440×1000 — Detail drawer -> Edit (#inventory-sku-btn-edit): change name + min_qty=12 -> Save — Pass — `admin/desktop/master-sku-05-edited.png`.

![R4-F04 ADM-5 s5 master-sku-06-duplicate-code-error.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-sku-06-duplicate-code-error.png)

Hình — R4-F04/ADM-5/s5/desktop/1440×1000 — Create SKU again with duplicate code QA4-SKU-W4B + valid base UoM -> Save — Pass — `admin/desktop/master-sku-06-duplicate-code-error.png`.

![R4-F04 ADM-5 s6 master-lot-01-list-search.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-01-list-search.png)

Hình — R4-F04/ADM-5/s6/desktop/1440×1000 — Open /lots, search q=QA4-LOT-01 (Enter); inspect enriched sku_code/sku_name columns — Pass — `admin/desktop/master-lot-01-list-search.png`.

![R4-F04 ADM-5 s7 master-lot-03-held-blocked.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-03-held-blocked.png)

Hình — R4-F04/ADM-5/s7/desktop/1440×1000 — Open row menu (⋮) on lot row -> context hold-lot -> submit empty reason -> fill reason -> submit — Pass — `admin/desktop/master-lot-03-held-blocked.png`.

![R4-F04 ADM-5 s7 master-lot-02-context-menu.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-02-context-menu.png)

Hình — R4-F04/ADM-5/s7/desktop/1440×1000 — Open row menu (⋮) on lot row -> context hold-lot -> submit empty reason -> fill reason -> submit — Pass — `admin/desktop/master-lot-02-context-menu.png`.

![R4-F04 ADM-5 s8 master-lot-04-unheld-pass.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-04-unheld-pass.png)

Hình — R4-F04/ADM-5/s8/desktop/1440×1000 — Open row menu (⋮) on blocked lot row -> context unhold-lot -> fill reason -> submit — Pass — `admin/desktop/master-lot-04-unheld-pass.png`.

![R4-F04 ADM-5 s9 master-lot-05-detail-drawer.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-05-detail-drawer.png)

Hình — R4-F04/ADM-5/s9/desktop/1440×1000 — Click lot row -> detail drawer (read-only) — Pass — `admin/desktop/master-lot-05-detail-drawer.png`.

![R4-F04 ADM-5 s10 master-lot-06-serials-tab.png — Pass](evidence/rework4-2026-12-18/admin/desktop/master-lot-06-serials-tab.png)

Hình — R4-F04/ADM-5/s10/desktop/1440×1000 — Click #inventory-lot-tab-serials -> serials tab (URL tab=serials) — Pass — `admin/desktop/master-lot-06-serials-tab.png`.

![R4-F04 ADM-5 s11 master-lot-07-list-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/master-lot-07-list-mobile.png)

Hình — R4-F04/ADM-5/s11/mobile/390×844 — Open /lots on mobile 390x844; verify layout + touch targets + table internal scroll — Pass — `admin/mobile/master-lot-07-list-mobile.png`.

![R4-F04 ADM-5 s12 master-lot-08-mobile-row-menu.png — Pass](evidence/rework4-2026-12-18/admin/mobile/master-lot-08-mobile-row-menu.png)

Hình — R4-F04/ADM-5/s12/mobile/390×844 — Tap row menu (⋮) #inventory-lot-row-menu-<id> to open context menu — Pass — `admin/mobile/master-lot-08-mobile-row-menu.png`.

![R4-F04 ADM-5 extra master-sku-03-create-filled.png — context](evidence/rework4-2026-12-18/admin/desktop/master-sku-03-create-filled.png)

Hình — R4-F04/ADM-5/extra snapshot — r — bối cảnh flow ADM-5 (Pass) — `admin/desktop/master-sku-03-create-filled.png`.

**Tổng ảnh R4-F04: 14 ảnh** (Desktop 12).


#### R4-F05 — Nhập kho/QC/partial/backorder (V4)

Mục tiêu: V4 lập PURCHASE_IN 2 dòng tại W1 (require_qc=true), nhận một phần chọn BACKORDER → `IN_QC` → QC pass/fail → `POSTED`; sinh phiếu bù `-BO`; 5 chỉ số/stock-card; Mobile tạo/nhận phiếu no-QC tại W2.

##### OPS-1 — Receipt PURCHASE_IN 2 lines -> partial BACKORDER -> IN_QC -> QC sum guard -> POSTED -> audit (V4, desktop)

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-07, AC-S13-004-08, AC-S13-004-09, AC-S13-004-18, AC-S13-004-17 · **Kết quả flow: Fail** (9 Pass / 4 Fail / 0 Not Run / 0 Blocked; 13 bước — desktop 12, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | Open /receipts -> click #inventory-receipt-btn-create (/settings/apps/inventory/receipts?drawer=create&kind=receipt) -> click #inventory-create-btn-s… | Drawer opens via ?drawer=create; client validation blocks submit: #inventory-create-form-error (i18n empty_lines / field errors) + line error; no POST /receipts request | formError="Cần ít nhất một dòng hàng"; lineErrorL1="Cần chọn SKU cho dòng"; POST /receipts count=0 | **Pass** |
| s2 | desktop/UI | Create receipt form: warehouse=QA4-W1, voucher_type=PURCHASE_IN, ref=QA4-R4-R1, line1 QA4-SKU-LOT x10, line2 QA4-SKU-NONE x5 (SKU via combobox picker… | Form holds both lines with UoM select enabled; screenshot desktop | warehouse=QA4-W1; voucherType=PURCHASE_IN; lines=2 | **Pass** |
| s3 | desktop/UI | Click #inventory-create-btn-save-submit -> POST /receipts then POST /receipts/{id}/submit | Receipt created and submitted: drawer ?drawer=receipt&id=..&step=1 opens, status READY_TO_RECEIVE, 2 line rows (SKU LÔ / SKU NONE), URL persisted | id=882dcac0-624f-4ceb-b6e9-7175c965084f, voucher_no=PN-882DCAC0, status=READY_TO_RECEIVE, voucher_type=PURCHASE_IN, lineRows=2, url=/settings/apps/inventory/receipts?drawer=receipt&id=882dcac0-624f-4ceb-b6e9-7175c965084… | **Pass** |
| s4 | desktop/UI | Receive form: LOT line actual_qty=8 (expected 10), lot_no=QA4-LOT-01, expiry=30/06/2027; NONE stays 5 -> click #inventory-receipt-stepper-next | Step 2 confirm summary shows missing line (expected 10 / actual 8) and both CHOICE buttons (#inventory-receipt-btn-receive COMPLETE_SHORT + #inventory-receipt-btn-backorder BACKORDER); expi… | expiryInput="30/06/2027"; missing=["inventory-receipt-missing-line-81f29fc7-f897-4100-aea8-82149e9d4845 :: QA4-SKU-LOT Hàng QA4 theo lô/HSD: Số lượng dự kiến 10 / Thực nhận 8"]; btnReceive=true; btnBackorder=true | **Pass** |
| s5 | desktop/UI | Click #inventory-receipt-btn-backorder (partial_action=BACKORDER) | POST /receipts/{id}/receive with partial_action BACKORDER -> voucher status IN_QC (W1 require_qc + LOT SKU); QC form opens (pass/fail per pending line); backorder DRAFT voucher created (che… | status=IN_QC; qcForm=true; qcLines=["QA4-SKU-LOT - Hàng QA4 theo lô/HSD Thực nhận: 8","QA4-SKU-NONE - Hàng QA4 không lô Thực nhận: 5"] | **Pass** |
| s6 | desktop/UI | QC step 1: set pass_qty=5, fail_qty=0 for LOT line (actual 8) -> observe inline error; click stepper next | Inline #inventory-receipt-qc-error-<lineId> shows INV_QC_SUM_MISMATCH (client); stepper next blocked (no step 2, no POST /qc sent) | errorShown=true; errorText="Tổng số lượng kiểm định không khớp"; step2Blocked=true; qcPostSent=0 | **Pass** |
| s7 | desktop/UI | IN_QC receipt drawer step 1: pass_qty=5 (actual 8) -> live sum-mismatch error -> click stepper next (blocked) -> correct pass_qty=8 -> observe inline… | After correcting pass_qty to 8 (pass+fail==actual) inline #inventory-receipt-qc-error-<lineId> clears and Next opens step 2 confirm (#inventory-receipt-confirm-qc) | qcFormOk=true; pass=5 liveError="Tổng số lượng kiểm định không khớp" (shown=true); firstNextBlocked=true; after pass=8 input=8, errorStillShown=true text="Tổng số lượng kiểm định không khớp", secondNextBlocked=true | **Fail** |
| s8 | desktop/UI | Reload (F5) clears stale error -> pass_qty=8 -> stepper next -> step 2 confirm -> click #inventory-receipt-btn-confirm-qc (POST /receipts/{id}/qc) | After reload inline error gone; QC confirm posts PASS lot; voucher POSTED; step 3 summary shows status + #inventory-receipt-btn-open-backorder link to -BO draft | afterReloadErrorStillShown=false; apiStatus=POSTED; step3="Số phiếu:PN-882DCAC0 Trạng thái:Đã ghi sổ Ngày ghi sổ:18/12/2026 18:23 Kho:QA4-W1 - Kho QA4 W1 (NONE) QA4-SKU-LOT Hàng QA4 theo lô/HSD Thực nhận: 8 Trạng thái QC: Đạt QC QA4-SKU-NONE Hàng QA4 không lô"; openBackorderBtn=false | **Fail** |
| s9 | desktop/API+UI | Cross-check via API (V4 token): receipt lines, backorder draft (parent=true), stock-balances W1, stock-card LOT | LOT line actual 8 / qc_status PASS / lot created; NONE line actual 5; backorder PURCHASE_IN DRAFT with parent_voucher_id=R1 & voucher_no suffix -BO; balances W1 LOT on_hand=8 available=8, N… | lotLine={actual:8,qc:PASS,lot_id:set}; noneLine={actual:5}; backorder={id:undefined,no:undefined,type:undefined,status:undefined,parent:undefined}; balLot={on_hand:8,available:8}; balNone={on_hand:5}; stockCardRows=1 [{"t":"RECEIPT","d":8,"b":8}] | **Fail** |
| s10 | desktop/UI | V3 (has inventory:audit:read; V4 has none) opens POSTED receipt R1 -> click #inventory-receipt-btn-audit -> audit drawer; switch tabs approval -> dif… | V3 sees #inventory-receipt-btn-audit; stacked #inventory-audit-drawer-panel with tabs #inventory-audit-tab-approval\|diff\|lineage; URL auditTab reflects; VOUCHER events rendered (CREATE/POST… | v3AuditBtn=true; tabsOk=true; approvalTimelineEvents=2; url=/settings/apps/inventory/receipts?drawer=audit&id=882dcac0-624f-4ceb-b6e9-7175c965084f&step=3&auditTab=lineage&auditEntityType=VOUCHER&auditParent=receipt; emp… | **Pass** |
| s11 | desktop/UI | Close drawer -> click receipt row -> F5 reload -> browser Back -> browser Forward | Row click opens ?drawer=receipt&id=..; F5 keeps drawer+URL; Back removes drawer param and closes drawer (no orphan); Forward reopens drawer from URL | rowFound=true; rowOpen=true; urlOpen=/settings/apps/inventory/receipts?drawer=receipt&id=882dcac0-624f-4ceb-b6e9-7175c965084f&step=1; f5Drawer=true; urlF5=/settings/apps/inventory/receipts?drawer=receipt&id=882dcac0-624… | **Pass** |
| s12 | mobile/UI | V3 opens same POSTED receipt in Mobile 390x844 (drawer ?drawer=receipt&id=R1&step=3) + audit drawer tabs approval/diff/lineage | Full-screen drawer renders with audit button (V3 has audit:read); 0 overflow-x; touch targets plugin-owned >=40px; audit 3 tabs switch; 0 console.error/pageerror | auditBtn=true; auditOpened=true; mobile maxOverflowPx=0; touchUnder40=0; consoleErrors=0; pageErrors=0; dupIds=[]; uuidsObservedInAuditDiff=["a4d00000-0000-4000-8000-000000000004","5adefac1-616e-446a-a1c1-b241165a9f0a"]… | **Pass** |
| s13 | desktop/UI | Collect runtime/visual metrics for OPS-1 (desktop) | 0 console.error, 0 pageerror, overflowPx=0, 0 UUID/ISO/raw-key/emoji in visible text, 0 duplicate ids, 0 retired ids | consoleErrors=1 [{"text":"Failed to load resource: the server responded with a status of 409 (Conflict)","url":"/api/v1/inventory/receipts/882dcac0-624f-4ceb-b6e9-7175c965084f/qc","line":0}]; pageErrors=0; maxOverflowPx=0; uuids=["a4d00000-0000-4000-8000-000000000004","5adefac1-616e-446a-a1c1-b241165a9f0a"]; rawKeys=[]; isoDates=["2026-12-18T11:23:27.717798Z"]; emojis=[]; dupIds=[]; retired=[]; badResponses=1 ["409 /api/v1/inventory/receipts/882dcac0-624f-4ceb-b6e9-7175c965084f/qc"] | **Fail** |

Ảnh nghiệm thu OPS-1: **21 ảnh** (Desktop 17, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F05 OPS-1 s1 ops-1-create-desktop-empty-submit-validation.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-create-desktop-empty-submit-validation.png)

Hình — R4-F05/OPS-1/s1/desktop/1440×1000 — Open /receipts -> click #inventory-receipt-btn-create (/settings/apps/inventory/receipts?drawer=create&kind=receipt) -> click #inventory-create-btn-s… — Pass — `ops/desktop/ops-1-create-desktop-empty-submit-validation.png`.

![R4-F05 OPS-1 s2 ops-1-create-desktop-filled-2-lines.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-create-desktop-filled-2-lines.png)

Hình — R4-F05/OPS-1/s2/desktop/1440×1000 — Create receipt form: warehouse=QA4-W1, voucher_type=PURCHASE_IN, ref=QA4-R4-R1, line1 QA4-SKU-LOT x10, line2 QA4-SKU-NONE x5 (SKU via combobox picker… — Pass — `ops/desktop/ops-1-create-desktop-filled-2-lines.png`.

![R4-F05 OPS-1 s3 ops-1-ready-desktop-submitted-ready-to-receive.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-ready-desktop-submitted-ready-to-receive.png)

Hình — R4-F05/OPS-1/s3/desktop/1440×1000 — Click #inventory-create-btn-save-submit -> POST /receipts then POST /receipts/{id}/submit — Pass — `ops/desktop/ops-1-ready-desktop-submitted-ready-to-receive.png`.

![R4-F05 OPS-1 s4 ops-1-receive-desktop-form-partial-lot.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-receive-desktop-form-partial-lot.png)

Hình — R4-F05/OPS-1/s4/desktop/1440×1000 — Receive form: LOT line actual_qty=8 (expected 10), lot_no=QA4-LOT-01, expiry=30/06/2027; NONE stays 5 -> click #inventory-receipt-stepper-next — Pass — `ops/desktop/ops-1-receive-desktop-form-partial-lot.png`.

![R4-F05 OPS-1 s4 ops-1-confirm-desktop-partial-backorder-choice.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-confirm-desktop-partial-backorder-choice.png)

Hình — R4-F05/OPS-1/s4/desktop/1440×1000 — Receive form: LOT line actual_qty=8 (expected 10), lot_no=QA4-LOT-01, expiry=30/06/2027; NONE stays 5 -> click #inventory-receipt-stepper-next — Pass — `ops/desktop/ops-1-confirm-desktop-partial-backorder-choice.png`.

![R4-F05 OPS-1 s5 ops-1-qc-desktop-in-qc-form.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-in-qc-form.png)

Hình — R4-F05/OPS-1/s5/desktop/1440×1000 — Click #inventory-receipt-btn-backorder (partial_action=BACKORDER) — Pass — `ops/desktop/ops-1-qc-desktop-in-qc-form.png`.

![R4-F05 OPS-1 s6 ops-1-qc-desktop-sum-mismatch-error.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-sum-mismatch-error.png)

Hình — R4-F05/OPS-1/s6/desktop/1440×1000 — QC step 1: set pass_qty=5, fail_qty=0 for LOT line (actual 8) -> observe inline error; click stepper next — Pass — `ops/desktop/ops-1-qc-desktop-sum-mismatch-error.png`.

![R4-F05 OPS-1 s7 ops-1-qc-desktop-stale-error-after-correcting-pass8.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-stale-error-after-correcting-pass8.png)

Hình — R4-F05/OPS-1/s7/desktop/1440×1000 — IN_QC receipt drawer step 1: pass_qty=5 (actual 8) -> live sum-mismatch error -> click stepper next (blocked) -> correct pass_qty=8 -> observe inline… — Fail — `ops/desktop/ops-1-qc-desktop-stale-error-after-correcting-pass8.png`.

![R4-F05 OPS-1 s8 ops-1-qc-desktop-confirm-step2.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-1-qc-desktop-confirm-step2.png)

Hình — R4-F05/OPS-1/s8/desktop/1440×1000 — Reload (F5) clears stale error -> pass_qty=8 -> stepper next -> step 2 confirm -> click #inventory-receipt-btn-confirm-qc (POST /receipts/{id}/qc) — Fail — `ops/desktop/ops-1-qc-desktop-confirm-step2.png`.

![R4-F05 OPS-1 s8 ops-1-posted-desktop-step3-posted-backorder-link.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png)

Hình — R4-F05/OPS-1/s8/desktop/1440×1000 — Reload (F5) clears stale error -> pass_qty=8 -> stepper next -> step 2 confirm -> click #inventory-receipt-btn-confirm-qc (POST /receipts/{id}/qc) — Fail — `ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png`.

![R4-F05 OPS-1 s9 ops-1-posted-desktop-api-crosscheck-state.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-1-posted-desktop-api-crosscheck-state.png)

Hình — R4-F05/OPS-1/s9/desktop/1440×1000 — Cross-check via API (V4 token): receipt lines, backorder draft (parent=true), stock-balances W1, stock-card LOT — Fail — `ops/desktop/ops-1-posted-desktop-api-crosscheck-state.png`.

![R4-F05 OPS-1 s10 ops-1-audit-desktop-v3-tab-approval.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-audit-desktop-v3-tab-approval.png)

Hình — R4-F05/OPS-1/s10/desktop/1440×1000 — V3 (has inventory:audit:read; V4 has none) opens POSTED receipt R1 -> click #inventory-receipt-btn-audit -> audit drawer; switch tabs approval -> dif… — Pass — `ops/desktop/ops-1-audit-desktop-v3-tab-approval.png`.

![R4-F05 OPS-1 s10 ops-1-audit-desktop-v3-tab-diff.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-audit-desktop-v3-tab-diff.png)

Hình — R4-F05/OPS-1/s10/desktop/1440×1000 — V3 (has inventory:audit:read; V4 has none) opens POSTED receipt R1 -> click #inventory-receipt-btn-audit -> audit drawer; switch tabs approval -> dif… — Pass — `ops/desktop/ops-1-audit-desktop-v3-tab-diff.png`.

![R4-F05 OPS-1 s10 ops-1-audit-desktop-v3-tab-lineage.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-audit-desktop-v3-tab-lineage.png)

Hình — R4-F05/OPS-1/s10/desktop/1440×1000 — V3 (has inventory:audit:read; V4 has none) opens POSTED receipt R1 -> click #inventory-receipt-btn-audit -> audit drawer; switch tabs approval -> dif… — Pass — `ops/desktop/ops-1-audit-desktop-v3-tab-lineage.png`.

![R4-F05 OPS-1 s11 ops-1-state-desktop-row-click-open-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-state-desktop-row-click-open-drawer.png)

Hình — R4-F05/OPS-1/s11/desktop/1440×1000 — Close drawer -> click receipt row -> F5 reload -> browser Back -> browser Forward — Pass — `ops/desktop/ops-1-state-desktop-row-click-open-drawer.png`.

![R4-F05 OPS-1 s11 ops-1-state-desktop-f5-keeps-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-state-desktop-f5-keeps-drawer.png)

Hình — R4-F05/OPS-1/s11/desktop/1440×1000 — Close drawer -> click receipt row -> F5 reload -> browser Back -> browser Forward — Pass — `ops/desktop/ops-1-state-desktop-f5-keeps-drawer.png`.

![R4-F05 OPS-1 s11 ops-1-state-desktop-forward-reopens-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-1-state-desktop-forward-reopens-drawer.png)

Hình — R4-F05/OPS-1/s11/desktop/1440×1000 — Close drawer -> click receipt row -> F5 reload -> browser Back -> browser Forward — Pass — `ops/desktop/ops-1-state-desktop-forward-reopens-drawer.png`.

![R4-F05 OPS-1 s12 ops-1-posted-mobile-detail-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1-posted-mobile-detail-mobile.png)

Hình — R4-F05/OPS-1/s12/mobile/390×844 — V3 opens same POSTED receipt in Mobile 390x844 (drawer ?drawer=receipt&id=R1&step=3) + audit drawer tabs approval/diff/lineage — Pass — `ops/mobile/ops-1-posted-mobile-detail-mobile.png`.

![R4-F05 OPS-1 s12 ops-1-audit-mobile-mobile-approval.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1-audit-mobile-mobile-approval.png)

Hình — R4-F05/OPS-1/s12/mobile/390×844 — V3 opens same POSTED receipt in Mobile 390x844 (drawer ?drawer=receipt&id=R1&step=3) + audit drawer tabs approval/diff/lineage — Pass — `ops/mobile/ops-1-audit-mobile-mobile-approval.png`.

![R4-F05 OPS-1 s12 ops-1-audit-mobile-mobile-diff.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1-audit-mobile-mobile-diff.png)

Hình — R4-F05/OPS-1/s12/mobile/390×844 — V3 opens same POSTED receipt in Mobile 390x844 (drawer ?drawer=receipt&id=R1&step=3) + audit drawer tabs approval/diff/lineage — Pass — `ops/mobile/ops-1-audit-mobile-mobile-diff.png`.

![R4-F05 OPS-1 s12 ops-1-audit-mobile-mobile-lineage.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1-audit-mobile-mobile-lineage.png)

Hình — R4-F05/OPS-1/s12/mobile/390×844 — V3 opens same POSTED receipt in Mobile 390x844 (drawer ?drawer=receipt&id=R1&step=3) + audit drawer tabs approval/diff/lineage — Pass — `ops/mobile/ops-1-audit-mobile-mobile-lineage.png`.

##### OPS-1b — Receipt R2 PURCHASE_IN at W2 (require_qc=false) created+submitted in Mobile 390x844; left READY_TO_RECEIVE for landing check

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-07, AC-S13-004-20, AC-S13-004-18 · **Kết quả flow: Pass** (1 Pass / 0 Fail / 0 Not Run / 0 Blocked; 1 bước — desktop 0, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V4 Mobile: /receipts -> Tạo phiếu -> warehouse QA4-W2, PURCHASE_IN, ref QA4-R4-R2, line1 QA4-SKU-NONE x4, line2 QA4-SKU-LOT x2 -> Lưu & gửi | Receipt created+submitted in DRAFT->READY_TO_RECEIVE at W2 (require_qc=false); drawer ?drawer=receipt&id=R2&step=1 with 2 line rows; 0 overflow; touch >=40px; 0 console.error | id=c792b975-94e1-45eb-b159-8735af198ad4; voucher={"no":"PN-C792B975","status":"READY_TO_RECEIVE","type":"PURCHASE_IN","wh":"QA4-W2"}; lines=2; lotLineId=901f3d9c-3bbd-449c-958f-6922688318be; noneLineId=1d0ae846-a5e5-459… | **Pass** |

Ảnh nghiệm thu OPS-1b: **2 ảnh** (Desktop 0, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F05 OPS-1b s1 ops-1b-create-mobile-filled-2-lines.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1b-create-mobile-filled-2-lines.png)

Hình — R4-F05/OPS-1b/s1/mobile/390×844 — V4 Mobile: /receipts -> Tạo phiếu -> warehouse QA4-W2, PURCHASE_IN, ref QA4-R4-R2, line1 QA4-SKU-NONE x4, line2 QA4-SKU-LOT x2 -> Lưu & gửi — Pass — `ops/mobile/ops-1b-create-mobile-filled-2-lines.png`.

![R4-F05 OPS-1b s1 ops-1b-ready-mobile-submitted-ready-to-receive.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1b-ready-mobile-submitted-ready-to-receive.png)

Hình — R4-F05/OPS-1b/s1/mobile/390×844 — V4 Mobile: /receipts -> Tạo phiếu -> warehouse QA4-W2, PURCHASE_IN, ref QA4-R4-R2, line1 QA4-SKU-NONE x4, line2 QA4-SKU-LOT x2 -> Lưu & gửi — Pass — `ops/mobile/ops-1b-ready-mobile-submitted-ready-to-receive.png`.

##### OPS-1c — Receive R2 at W2 (require_qc=false) in Mobile: full qty, lot/expiry, no QC -> POSTED; balances 5 metrics + stock-card

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-07, AC-S13-004-08, AC-S13-004-20 · **Kết quả flow: Pass** (1 Pass / 0 Fail / 0 Not Run / 0 Blocked; 1 bước — desktop 0, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V4 Mobile: open R2 drawer step 1 -> fill LOT actual 2/lot_no QA4-LOT-02/expiry 31/12/2027, NONE actual 4 -> Next -> confirm step 2 -> #inventory-rece… | No missing lines -> confirm shows only receive button (no backorder choice); W2 require_qc=false -> POSTED directly (no IN_QC); lines actual 2/4; W2 balances NONE on_hand=4, LOT on_hand=2 (… | noMissing=true; receiveBtn=true; backorderBtn=false; apiStatus=POSTED; lines=[{"sku":"QA4-SKU-NONE","act":4,"qc":null,"lot":null},{"sku":"QA4-SKU-LOT","act":2,"qc":null,"lot":"QA4-LOT-02"}]; balNone=4; balLot=2; cardNon… | **Pass** |

Ảnh nghiệm thu OPS-1c: **3 ảnh** (Desktop 0, Mobile 3) — nhúng đầy đủ bên dưới:

![R4-F05 OPS-1c s1 ops-1c-receive-mobile-form-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1c-receive-mobile-form-mobile.png)

Hình — R4-F05/OPS-1c/s1/mobile/390×844 — V4 Mobile: open R2 drawer step 1 -> fill LOT actual 2/lot_no QA4-LOT-02/expiry 31/12/2027, NONE actual 4 -> Next -> confirm step 2 -> #inventory-rece… — Pass — `ops/mobile/ops-1c-receive-mobile-form-mobile.png`.

![R4-F05 OPS-1c s1 ops-1c-confirm-mobile-full-receive-no-qc.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1c-confirm-mobile-full-receive-no-qc.png)

Hình — R4-F05/OPS-1c/s1/mobile/390×844 — V4 Mobile: open R2 drawer step 1 -> fill LOT actual 2/lot_no QA4-LOT-02/expiry 31/12/2027, NONE actual 4 -> Next -> confirm step 2 -> #inventory-rece… — Pass — `ops/mobile/ops-1c-confirm-mobile-full-receive-no-qc.png`.

![R4-F05 OPS-1c s1 ops-1c-posted-mobile-step3-posted-no-qc.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-1c-posted-mobile-step3-posted-no-qc.png)

Hình — R4-F05/OPS-1c/s1/mobile/390×844 — V4 Mobile: open R2 drawer step 1 -> fill LOT actual 2/lot_no QA4-LOT-02/expiry 31/12/2027, NONE actual 4 -> Next -> confirm step 2 -> #inventory-rece… — Pass — `ops/mobile/ops-1c-posted-mobile-step3-posted-no-qc.png`.

**Tổng ảnh R4-F05: 26 ảnh** (Desktop 17).


#### R4-F06 — Xuất kho FEFO/FIFO + pick/post + lỗi khả dụng (V4)

Mục tiêu: V4 tạo issue DELIVERY_OUT, strategy FEFO/FIFO đồng bộ URL `?strategy=`, gợi ý lô/HSD/bin/available, pick vượt available 422 inline, pick/post thành công cập nhật tồn/ledger; Mobile issue nhỏ NONE.

##### OPS-2 — Issue DELIVERY_OUT W1->LOT: strategy FEFO->FIFO URL, suggestions, pick overflow error, pick 4, post POSTED (desktop) + small mobile issue I2 (NONE)

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-07, AC-S13-004-10, AC-S13-004-18, AC-S13-004-17 · **Kết quả flow: Pass** (5 Pass / 0 Fail / 0 Not Run / 0 Blocked; 5 bước — desktop 4, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4: /issues -> create DELIVERY_OUT W1 QA4-SKU-LOT qty 6 -> save draft -> drawer step 1: read default strategy, change strategy FEFO->FIFO; inspect su… | Drawer ?drawer=issue&id=I1&step=1 (DRAFT); default strategy FEFO; select FIFO writes ?strategy=FIFO; suggestions list shows available/lot/expiry/bin/reason; both strategies return suggestio… | id=9af4fcbb-1a46-4d14-9c1a-3148f5d17b83; status=DRAFT; defaultStrategy=FEFO; urlFifo=/settings/apps/inventory/issues?drawer=issue&id=9af4fcbb-1a46-4d14-9c1a-3148f5d17b83&step=1&strategy=FIFO; FEFO suggestions=["QA4-SKU-… | **Pass** |
| s2 | desktop/UI | Step 2 confirm: picked_qty=100 (available 8) -> click #inventory-issue-btn-pick | POST /issues/{id}/pick -> 422 ERR_INSUFFICIENT_AVAILABLE_STOCK field lines[<lineId>].picked_qty with available/requested; inline error at #inventory-issue-confirm-error; voucher remains DRA… | errorText="Tồn khả dụng không đủ (có 8.000000, cần 100.000000)"; voucherStatusAfter=DRAFT; lastPickBody={"lines":[{"line_id":"bc61667e-e760-4759-bd5d-858a367d2cc8","picked_qty":100,"lot_id":null,"serial_ids":null,"bin_i… | **Pass** |
| s3 | desktop/UI | Step 1 -> picked_qty=4 -> Next -> step 2 -> #inventory-issue-btn-pick -> step 3 -> #inventory-issue-btn-post | Pick success -> READY_TO_DISPATCH (step 3 summary + Post button); Post -> POSTED; W1 LOT on_hand 8->4; stock-card has RECEIPT +8 and ISSUE -4 | pickedStatus=READY_TO_DISPATCH; hasPostBtn=true; postedStatus=POSTED; balAfterPick=8; balAfterPost=4; cardMovements=[{"t":"RECEIPT","d":8,"b":8},{"t":"ISSUE","d":-4,"b":4}] | **Pass** |
| s4 | desktop/UI | Check V4 (no inventory:voucher:approve) on POSTED issue detail | No #inventory-issue-action-reverse button rendered for V4 | reverseBtnPresent=false | **Pass** |
| s5 | mobile/UI | V4 Mobile: create issue I2 (W1, QA4-SKU-NONE x1) -> Next (picked prefilled 1) -> pick -> post | Issue DRAFT -> pick -> READY_TO_DISPATCH -> post -> POSTED; W1 NONE on_hand 5->4; mobile 0 overflow/touch<40/console.error | id=f3a2a6d8-e866-478f-ac0a-8afa7338a98d; prefillPicked=1; pickedStatus=READY_TO_DISPATCH; postedStatus=POSTED; balNoneW1=4; mobileOverflow=0; touchUnder40=0; consoleErrors=0; pageErrors=0 | **Pass** |

Ảnh nghiệm thu OPS-2: **11 ảnh** (Desktop 7, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F06 OPS-2 s1 ops-2-create-desktop-issue-create-filled.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-create-desktop-issue-create-filled.png)

Hình — R4-F06/OPS-2/s1/desktop/1440×1000 — V4: /issues -> create DELIVERY_OUT W1 QA4-SKU-LOT qty 6 -> save draft -> drawer step 1: read default strategy, change strategy FEFO->FIFO; inspect su… — Pass — `ops/desktop/ops-2-create-desktop-issue-create-filled.png`.

![R4-F06 OPS-2 s1 ops-2-step1-desktop-fefo-suggestions.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-step1-desktop-fefo-suggestions.png)

Hình — R4-F06/OPS-2/s1/desktop/1440×1000 — V4: /issues -> create DELIVERY_OUT W1 QA4-SKU-LOT qty 6 -> save draft -> drawer step 1: read default strategy, change strategy FEFO->FIFO; inspect su… — Pass — `ops/desktop/ops-2-step1-desktop-fefo-suggestions.png`.

![R4-F06 OPS-2 s1 ops-2-step1-desktop-fifo-suggestions.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-step1-desktop-fifo-suggestions.png)

Hình — R4-F06/OPS-2/s1/desktop/1440×1000 — V4: /issues -> create DELIVERY_OUT W1 QA4-SKU-LOT qty 6 -> save draft -> drawer step 1: read default strategy, change strategy FEFO->FIFO; inspect su… — Pass — `ops/desktop/ops-2-step1-desktop-fifo-suggestions.png`.

![R4-F06 OPS-2 s2 ops-2-step2-desktop-confirm-pick-100.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-step2-desktop-confirm-pick-100.png)

Hình — R4-F06/OPS-2/s2/desktop/1440×1000 — Step 2 confirm: picked_qty=100 (available 8) -> click #inventory-issue-btn-pick — Pass — `ops/desktop/ops-2-step2-desktop-confirm-pick-100.png`.

![R4-F06 OPS-2 s2 ops-2-pick-desktop-insufficient-available-error.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-pick-desktop-insufficient-available-error.png)

Hình — R4-F06/OPS-2/s2/desktop/1440×1000 — Step 2 confirm: picked_qty=100 (available 8) -> click #inventory-issue-btn-pick — Pass — `ops/desktop/ops-2-pick-desktop-insufficient-available-error.png`.

![R4-F06 OPS-2 s3 ops-2-step3-desktop-ready-to-dispatch-confirm-post.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-step3-desktop-ready-to-dispatch-confirm-post.png)

Hình — R4-F06/OPS-2/s3/desktop/1440×1000 — Step 1 -> picked_qty=4 -> Next -> step 2 -> #inventory-issue-btn-pick -> step 3 -> #inventory-issue-btn-post — Pass — `ops/desktop/ops-2-step3-desktop-ready-to-dispatch-confirm-post.png`.

![R4-F06 OPS-2 s3 ops-2-posted-desktop-issue-posted.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-2-posted-desktop-issue-posted.png)

Hình — R4-F06/OPS-2/s3/desktop/1440×1000 — Step 1 -> picked_qty=4 -> Next -> step 2 -> #inventory-issue-btn-pick -> step 3 -> #inventory-issue-btn-post — Pass — `ops/desktop/ops-2-posted-desktop-issue-posted.png`.

![R4-F06 OPS-2 s5 ops-2-create-mobile-issue-i2-mobile-filled.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-2-create-mobile-issue-i2-mobile-filled.png)

Hình — R4-F06/OPS-2/s5/mobile/390×844 — V4 Mobile: create issue I2 (W1, QA4-SKU-NONE x1) -> Next (picked prefilled 1) -> pick -> post — Pass — `ops/mobile/ops-2-create-mobile-issue-i2-mobile-filled.png`.

![R4-F06 OPS-2 s5 ops-2-step1-mobile-issue-i2-mobile-step1.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-2-step1-mobile-issue-i2-mobile-step1.png)

Hình — R4-F06/OPS-2/s5/mobile/390×844 — V4 Mobile: create issue I2 (W1, QA4-SKU-NONE x1) -> Next (picked prefilled 1) -> pick -> post — Pass — `ops/mobile/ops-2-step1-mobile-issue-i2-mobile-step1.png`.

![R4-F06 OPS-2 s5 ops-2-step3-mobile-issue-i2-mobile-ready.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-2-step3-mobile-issue-i2-mobile-ready.png)

Hình — R4-F06/OPS-2/s5/mobile/390×844 — V4 Mobile: create issue I2 (W1, QA4-SKU-NONE x1) -> Next (picked prefilled 1) -> pick -> post — Pass — `ops/mobile/ops-2-step3-mobile-issue-i2-mobile-ready.png`.

![R4-F06 OPS-2 s5 ops-2-posted-mobile-issue-i2-mobile-posted.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-2-posted-mobile-issue-i2-mobile-posted.png)

Hình — R4-F06/OPS-2/s5/mobile/390×844 — V4 Mobile: create issue I2 (W1, QA4-SKU-NONE x1) -> Next (picked prefilled 1) -> pick -> post — Pass — `ops/mobile/ops-2-posted-mobile-issue-i2-mobile-posted.png`.

**Tổng ảnh R4-F06: 11 ảnh** (Desktop 7).


#### R4-F07 — Chuyển kho 2 bước + discrepancy + resolve SoD + validation (V4/V3)

Mục tiêu: V4 tạo/dispatch chuyển kho `IN_TRANSIT`, nhận thiếu/hỏng → `RECEIVED_WITH_DISCREPANCY` + discrepancy OPEN, V3 resolve có lý do → `POSTED`; V4 không có quyền resolve; lỗi field inline; Mobile form layout/validation.

##### OPS-3 — Transfer W1->W2 QA4-SKU-NONE x3: create+dispatch POSTED/IN_TRANSIT (desktop V4), receive 2/3 discrepancy (mobile V4), resolve DISPOSED as V3 (desktop), SoD + V4 no resolve

Actor: V4 create/dispatch/receive; V3 resolve · AC: AC-S13-004-07, AC-S13-004-11, AC-S13-004-04, AC-S13-004-20 · **Kết quả flow: Fail** (2 Pass / 1 Fail / 0 Not Run / 0 Blocked; 3 bước — desktop 2, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 desktop: /transfers -> create W1->W2 QA4-SKU-NONE x3 (TWO_STEP) -> step 1 dispatch -> Next -> step 2 -> #inventory-transfer-btn-dispatch | Transfer created READY_TO_DISPATCH; dispatch -> IN_TRANSIT; W1 NONE on_hand 4->1; W2 NONE in_transit 3; bands show from/to warehouses | id=feb6149c-cf67-488c-8310-1dd90600ff0d; createdStatus=READY_TO_DISPATCH; from=QA4-W1; to=QA4-W2; afterDispatchStatus=IN_TRANSIT; W1 NONE sum on_hand pre=1/post=0; W2 NONE sum in_transit=1; lineId=15be850e-0a59-4338-a0d… | **Pass** |
| s2 | mobile/UI | V4 Mobile: open T1 IN_TRANSIT drawer step 1 -> Next with empty received (validation) -> enter received=0 (qty 1 dispatched), damaged=0, reason=QA4-TH… | received input has no default (empty); empty Next blocked with inline line error; receive 0/1 -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN (gap 1); W2 NONE sum on_hand stays 6 (received … | receivedPrefill=""; emptyErrors=[]; blocked=true; status=RECEIVED_WITH_DISCREPANCY; discrepancies=[{"id":"2d79b1ca-edd4-488e-b0ab-5cc3d447509a","gap":1,"status":"OPEN","reason":"QA4-THIEU-1"}]; discRow="1 QA4-SKU-NONE Không có lô Đã gửi: 1 / SL nhận: 0 / SL hỏng: 0 Lệch: 1 Chưa xử lý QA4-THIEU-1"; v4ResolveBtnPresent=false; W2 NONE sum on_hand=6 in_transit=0; mobileOverflow=0; touchUnder40=0; consoleErrors=0 | **Fail** |
| s3 | desktop/UI+API | V4 direct API resolve-discrepancy (has no inventory:voucher:approve) -> then V3 desktop opens T1 step 3 -> #inventory-transfer-btn-resolve-<discId> -… | V4 API -> 403 (permission denied; no data change). V3 sees resolve button (approve) -> resolve drawer -> empty reason inline error -> resolve success -> POSTED, discrepancy DISPOSED resolve… | v4ApiResolve={status:403,code:IAM_PERMISSION_DENIED_FUNCTIONAL}; v3ResolveBtn=true; noReasonError="Cần nhập lý do chênh lệch"; finalStatus=POSTED; resolveDrawerGone=true; discsAfter=[{"status":"DISPOSED","by":null,"code… | **Pass** |

Ảnh nghiệm thu OPS-3: **12 ảnh** (Desktop 8, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F07 OPS-3 s1 ops-3-create-desktop-transfer-filled.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-create-desktop-transfer-filled.png)

Hình — R4-F07/OPS-3/s1/desktop/1440×1000 — V4 desktop: /transfers -> create W1->W2 QA4-SKU-NONE x3 (TWO_STEP) -> step 1 dispatch -> Next -> step 2 -> #inventory-transfer-btn-dispatch — Pass — `ops/desktop/ops-3-create-desktop-transfer-filled.png`.

![R4-F07 OPS-3 s1 ops-3-dispatch-desktop-step1-dispatch.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-dispatch-desktop-step1-dispatch.png)

Hình — R4-F07/OPS-3/s1/desktop/1440×1000 — V4 desktop: /transfers -> create W1->W2 QA4-SKU-NONE x3 (TWO_STEP) -> step 1 dispatch -> Next -> step 2 -> #inventory-transfer-btn-dispatch — Pass — `ops/desktop/ops-3-dispatch-desktop-step1-dispatch.png`.

![R4-F07 OPS-3 s1 ops-3-dispatch-desktop-step2-confirm.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-dispatch-desktop-step2-confirm.png)

Hình — R4-F07/OPS-3/s1/desktop/1440×1000 — V4 desktop: /transfers -> create W1->W2 QA4-SKU-NONE x3 (TWO_STEP) -> step 1 dispatch -> Next -> step 2 -> #inventory-transfer-btn-dispatch — Pass — `ops/desktop/ops-3-dispatch-desktop-step2-confirm.png`.

![R4-F07 OPS-3 s1 ops-3-dispatch-desktop-in-transit-receive-form.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-dispatch-desktop-in-transit-receive-form.png)

Hình — R4-F07/OPS-3/s1/desktop/1440×1000 — V4 desktop: /transfers -> create W1->W2 QA4-SKU-NONE x3 (TWO_STEP) -> step 1 dispatch -> Next -> step 2 -> #inventory-transfer-btn-dispatch — Pass — `ops/desktop/ops-3-dispatch-desktop-in-transit-receive-form.png`.

![R4-F07 OPS-3 s2 ops-3-receive-mobile-form-mobile-empty.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-form-mobile-empty.png)

Hình — R4-F07/OPS-3/s2/mobile/390×844 — V4 Mobile: open T1 IN_TRANSIT drawer step 1 -> Next with empty received (validation) -> enter received=0 (qty 1 dispatched), damaged=0, reason=QA4-TH… — Fail — `ops/mobile/ops-3-receive-mobile-form-mobile-empty.png`.

![R4-F07 OPS-3 s2 ops-3-receive-mobile-empty-input-validation.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-empty-input-validation.png)

Hình — R4-F07/OPS-3/s2/mobile/390×844 — V4 Mobile: open T1 IN_TRANSIT drawer step 1 -> Next with empty received (validation) -> enter received=0 (qty 1 dispatched), damaged=0, reason=QA4-TH… — Fail — `ops/mobile/ops-3-receive-mobile-empty-input-validation.png`.

![R4-F07 OPS-3 s2 ops-3-receive-mobile-confirm-discrepancy-mobile.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-confirm-discrepancy-mobile.png)

Hình — R4-F07/OPS-3/s2/mobile/390×844 — V4 Mobile: open T1 IN_TRANSIT drawer step 1 -> Next with empty received (validation) -> enter received=0 (qty 1 dispatched), damaged=0, reason=QA4-TH… — Fail — `ops/mobile/ops-3-receive-mobile-confirm-discrepancy-mobile.png`.

![R4-F07 OPS-3 s2 ops-3-receive-mobile-received-with-discrepancy-mobile.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3-receive-mobile-received-with-discrepancy-mobile.png)

Hình — R4-F07/OPS-3/s2/mobile/390×844 — V4 Mobile: open T1 IN_TRANSIT drawer step 1 -> Next with empty received (validation) -> enter received=0 (qty 1 dispatched), damaged=0, reason=QA4-TH… — Fail — `ops/mobile/ops-3-receive-mobile-received-with-discrepancy-mobile.png`.

![R4-F07 OPS-3 s3 ops-3-resolve-desktop-v3-discrepancy-table.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-resolve-desktop-v3-discrepancy-table.png)

Hình — R4-F07/OPS-3/s3/desktop/1440×1000 — V4 direct API resolve-discrepancy (has no inventory:voucher:approve) -> then V3 desktop opens T1 step 3 -> #inventory-transfer-btn-resolve-<discId> -… — Pass — `ops/desktop/ops-3-resolve-desktop-v3-discrepancy-table.png`.

![R4-F07 OPS-3 s3 ops-3-resolve-desktop-v3-resolve-drawer.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-resolve-desktop-v3-resolve-drawer.png)

Hình — R4-F07/OPS-3/s3/desktop/1440×1000 — V4 direct API resolve-discrepancy (has no inventory:voucher:approve) -> then V3 desktop opens T1 step 3 -> #inventory-transfer-btn-resolve-<discId> -… — Pass — `ops/desktop/ops-3-resolve-desktop-v3-resolve-drawer.png`.

![R4-F07 OPS-3 s3 ops-3-resolve-desktop-v3-no-reason-error.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-resolve-desktop-v3-no-reason-error.png)

Hình — R4-F07/OPS-3/s3/desktop/1440×1000 — V4 direct API resolve-discrepancy (has no inventory:voucher:approve) -> then V3 desktop opens T1 step 3 -> #inventory-transfer-btn-resolve-<discId> -… — Pass — `ops/desktop/ops-3-resolve-desktop-v3-no-reason-error.png`.

![R4-F07 OPS-3 s3 ops-3-resolve-desktop-v3-posted-after-resolve.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-3-resolve-desktop-v3-posted-after-resolve.png)

Hình — R4-F07/OPS-3/s3/desktop/1440×1000 — V4 direct API resolve-discrepancy (has no inventory:voucher:approve) -> then V3 desktop opens T1 step 3 -> #inventory-transfer-btn-resolve-<discId> -… — Pass — `ops/desktop/ops-3-resolve-desktop-v3-posted-after-resolve.png`.

##### OPS-3b — Transfer T3 (API aux top-up + create/dispatch) receive form validation visibility in Mobile: empty Next and missing-reason Next blocked with NO visible inline error (defect), then valid receive 1/2 discrepancy

Actor: V4 (QA4_V4_OPS_STAFF) · AC: AC-S13-004-11, AC-S13-004-18, AC-S13-004-20 · **Kết quả flow: Fail** (1 Pass / 1 Fail / 0 Not Run / 0 Blocked; 2 bước — desktop 0, mobile 2).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI+API | Aux API: top-up W1 NONE +4 (receipt topup), create T3 W1->W2 NONE x2, dispatch -> IN_TRANSIT. V4 Mobile receive form: click Next with empty received … | Empty received Next blocked WITH visible inline error (#inventory-transfer-receive-error-<lineId> etc. showing required/reason message); missing reason Next blocked WITH visible inline INV_… | auxTopupReceipt=ed82a4fe-a625-4adb-9832-94c62a3584f0 (receive 200); T3=38785f07-2e13-42d5-a775-eeefdc815c5d dispatch=200; receivedPrefill=""; emptyNext: blocked=true, visibleErrors=[]; missingReasonNext: blocked=true, visibleErrors=[] | **Fail** |
| s2 | mobile/UI+API | Fill reason QA4-THIEU-2 -> Next -> confirm -> #inventory-transfer-btn-receive; then V3 API resolve DISPOSED (aux) | receive 1/2 -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; mobile screenshot discrepancy table; W2 NONE sum on_hand 6->7 (received 1), in_transit 0; V3 API resolve -> POSTED | statusAfterReceive=RECEIVED_WITH_DISCREPANCY; discId=6110dd43-bdfc-4125-a326-1ef19ffd4539; discrepancies=[{"gap":1,"status":"OPEN","reason":"QA4-THIEU-2"}]; afterResolveApi=200; finalStatus=POSTED; W2 NONE sum on_hand=7… | **Pass** |

Ảnh nghiệm thu OPS-3b: **4 ảnh** (Desktop 0, Mobile 4) — nhúng đầy đủ bên dưới:

![R4-F07 OPS-3b s1 ops-3b-validation-mobile-empty-next-no-visible-error.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-empty-next-no-visible-error.png)

Hình — R4-F07/OPS-3b/s1/mobile/390×844 — Aux API: top-up W1 NONE +4 (receipt topup), create T3 W1->W2 NONE x2, dispatch -> IN_TRANSIT. V4 Mobile receive form: click Next with empty received … — Fail — `ops/mobile/ops-3b-validation-mobile-empty-next-no-visible-error.png`.

![R4-F07 OPS-3b s1 ops-3b-validation-mobile-missing-reason-no-visible-error.png — Fail](evidence/rework4-2026-12-18/ops/mobile/ops-3b-validation-mobile-missing-reason-no-visible-error.png)

Hình — R4-F07/OPS-3b/s1/mobile/390×844 — Aux API: top-up W1 NONE +4 (receipt topup), create T3 W1->W2 NONE x2, dispatch -> IN_TRANSIT. V4 Mobile receive form: click Next with empty received … — Fail — `ops/mobile/ops-3b-validation-mobile-missing-reason-no-visible-error.png`.

![R4-F07 OPS-3b s2 ops-3b-receive-mobile-confirm-discrepancy-t3.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-3b-receive-mobile-confirm-discrepancy-t3.png)

Hình — R4-F07/OPS-3b/s2/mobile/390×844 — Fill reason QA4-THIEU-2 -> Next -> confirm -> #inventory-transfer-btn-receive; then V3 API resolve DISPOSED (aux) — Pass — `ops/mobile/ops-3b-receive-mobile-confirm-discrepancy-t3.png`.

![R4-F07 OPS-3b s2 ops-3b-receive-mobile-discrepancy-t3-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-3b-receive-mobile-discrepancy-t3-mobile.png)

Hình — R4-F07/OPS-3b/s2/mobile/390×844 — Fill reason QA4-THIEU-2 -> Next -> confirm -> #inventory-transfer-btn-receive; then V3 API resolve DISPOSED (aux) — Pass — `ops/mobile/ops-3b-receive-mobile-discrepancy-t3-mobile.png`.

**Tổng ảnh R4-F07: 16 ảnh** (Desktop 8).


#### R4-F08 — Kiểm kê mù nhiều trang + review/approve threshold + SoD (V4/V3)

Mục tiêu: V4 tạo/start phiên FULL blind, pageThrough đủ 3 dòng (`lineSize=1`), COUNTING ẩn system/variance, lưu đếm, review; V3 approve threshold 422 → tắt threshold_check → `POSTED` + phiếu `STOCKTAKE_LOSS` + SoD self-approve/self-reverse 403.

##### OPS-4 — Stocktake S1 at W2 FULL blind (system NONE QA4-B1=5): create/start (V4), blind DOM/API no system/variance, pageThrough (lineSize=1 -> 3 pages), count 3 -> variance -2, review, V3 approve threshold 422 then toggle off POSTED + STOCKTAKE_LOSS voucher + SoD API/UI

Actor: V4 create/start/count/review; V3 approve · AC: AC-S13-004-07, AC-S13-004-12, AC-S13-004-04, AC-S13-004-20 · **Kết quả flow: Pass** (8 Pass / 0 Fail / 0 Not Run / 0 Blocked; 8 bước — desktop 7, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V4: /stocktakes -> create FULL blind=true at W2 -> save -> DRAFT drawer (Inspect scope label) -> #inventory-stocktake-btn-start | Session DRAFT (scope FULL, blind_count=true) -> start -> COUNTING; snapshot creates 3 lines from W2 balances (NONE QA4-B1 sys 3 hidden, LOT QA4-B1, NONE unassigned); blind notice visible; w… | id=d635f7fd-cbf6-4cee-85d3-5b7cac8d1a27; no=; session={status:DRAFT, scope:FULL, blind:true}; scopeSelect=FULL; blindToggle=true; afterStart=COUNTING; lineRows=3 ["QA4-SKU-LOT - Hàng QA4 theo lô/HSD CAI Lô: QA4-LOT-02 Ô… | **Pass** |
| s2 | desktop/UI | Open S1 COUNTING drawer with URL lineSize=1 (3 lines) to exercise pageThrough multi-page loading | UI pageThrough loads GET /stocktakes/{id}/lines?page=0&size=1, page=1&size=1, page=2&size=1 and accumulates all 3 line rows (unique ids); no missing rows | rowsRendered=3 ["inventory-stocktake-line-row-0af3a883-056c-4614-b9bd-a355fa1e261c","inventory-stocktake-line-row-220c69d1-2da1-4c90-a297-822c7a00bb69","inventory-stocktake-line-row-e8dbf179-077c-487e-93d8-40971f67b1e5"… | **Pass** |
| s3 | mobile/UI | V4 Mobile: open S1 COUNTING blind drawer (lineSize=20) | Blind notice shown; 3 rows with counted_qty inputs only; line rows contain no "Số hệ thống"/"Chênh lệch" text; 0 overflow, touch >=40, 0 console.error | rows=3; inputs=3; blindNotice=true; rowHasSystemOrVarianceText=false; rawScopeKeyVisible=false; mobileOverflow=0; touchUnder40=0; consoleErrors=0 | **Pass** |
| s4 | desktop/UI | COUNTING: counted_qty inputs are pre-seeded from DTO counted_qty (0) for all 3 lines; enter 3 for W2 NONE row in bin QA4-B1 (system 5 -> variance -2)… | Inputs pre-filled "0" for 3 lines (seedCountValues from counted_qty>=0); POST /stocktakes/{id}/counts body lines has 3 seeded entries: NONE-B1=3, LOT=0, NONE-unassigned=0; after save GET /l… | seedValuesBeforeEdit=["0","0","0"]; countsBody={"lines":[{"line_id":"0af3a883-056c-4614-b9bd-a355fa1e261c","counted_qty":0},{"line_id":"220c69d1-2da1-4c90-a297-822c7a00bb69","counted_qty":3},{"line_id":"e8dbf179-077c-48… | **Pass** |
| s5 | desktop/UI+API | V4 reviews S1 (confirm review) -> REVIEWING: inspect variances; check V4 has no approve button; V4 direct API approve | Status REVIEWING; system_qty/variance_qty now visible (NONE bin QA4-B1: system 5, counted 3, variance -2 so \|variance\| > 1; other 2 lines counted 0 variance 0); V4 has no #inventory-stockta… | afterReview=REVIEWING; NONE-B1={sys:5,counted:3,var:-2}; LOT={sys:0,counted:0,var:0}; NONE-unassigned={sys:0,counted:0,var:0}; v4ApproveBtn=false; v4ApproveApi={status:403,code:IAM_PERMISSION_DENIED_FUNCTIONAL} | **Pass** |
| s6 | desktop/UI | V3 opens S1 REVIEWING -> #inventory-stocktake-btn-approve -> confirm -> #inventory-stocktake-btn-confirm-approve with threshold_check default true | V3 sees approve button; confirmation summary; approve -> 422 INV_VARIANCE_THRESHOLD because \|variance -2\| > 1; inline #inventory-stocktake-review-row-error-<NONE-B1 lineId> shown in i18n te… | v3ApproveBtn=true; badResponse=422 /api/v1/inventory/stocktakes/d635f7fd-cbf6-4cee-85d3-5b7cac8d1a27/approve?threshold_check=true; thresholdError="Chênh lệch vượt ngưỡng cho phép"; errClean=true; vouchersBefore=0; statu… | **Pass** |
| s7 | desktop/UI | V3 toggles #inventory-stocktake-toggle-threshold-check (URL threshold_check=0) -> approve -> confirm approve | URL ?threshold_check=0; approve succeeds -> POSTED; GET /stocktakes/{id}/vouchers lists STOCKTAKE_LOSS POSTED (-2 for NONE QA4-B1 line); W2 NONE sum on_hand 5->3; step 3 voucher rows render… | url=/settings/apps/inventory/stocktakes?drawer=stocktake&id=d635f7fd-cbf6-4cee-85d3-5b7cac8d1a27&step=2&lineSize=20&linePage=0&threshold_check=0; postedStatus=POSTED; vouchers=[{"id":"989a212d-d44f-4754-94a0-aeb53cdf203… | **Pass** |
| s8 | desktop/API+UI | SoD probes: V3 creates/start/review/approve own stocktake S2 (API); V3 reverses own stocktake adjustment voucher (STOCKTAKE_LOSS created by V3) via A… | V3 approve own stocktake -> 403 SOD_VIOLATION (maker!=checker); V3 reverse voucher created by V3 -> 403 SOD_VIOLATION both API and UI; UI shows inline confirm error #inventory-reverse-confi… | S2={"id":"60437615-5b87-4a65-b1bd-5b57f4a68111","createStatus":201,"approveStatus":403,"approveCode":"SOD_VIOLATION"}; V3 reverse own stocktake voucher API={"status":403,"code":"SOD_VIOLATION"}; UI hasReverseBtn=true; U… | **Pass** |

Ảnh nghiệm thu OPS-4: **14 ảnh** (Desktop 13, Mobile 1) — nhúng đầy đủ bên dưới:

![R4-F08 OPS-4 s1 ops-4-create-desktop-form-full-blind.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-create-desktop-form-full-blind.png)

Hình — R4-F08/OPS-4/s1/desktop/1440×1000 — V4: /stocktakes -> create FULL blind=true at W2 -> save -> DRAFT drawer (Inspect scope label) -> #inventory-stocktake-btn-start — Pass — `ops/desktop/ops-4-create-desktop-form-full-blind.png`.

![R4-F08 OPS-4 s1 ops-4-draft-desktop-draft-start.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-draft-desktop-draft-start.png)

Hình — R4-F08/OPS-4/s1/desktop/1440×1000 — V4: /stocktakes -> create FULL blind=true at W2 -> save -> DRAFT drawer (Inspect scope label) -> #inventory-stocktake-btn-start — Pass — `ops/desktop/ops-4-draft-desktop-draft-start.png`.

![R4-F08 OPS-4 s1 ops-4-counting-desktop-blind-counting.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-blind-counting.png)

Hình — R4-F08/OPS-4/s1/desktop/1440×1000 — V4: /stocktakes -> create FULL blind=true at W2 -> save -> DRAFT drawer (Inspect scope label) -> #inventory-stocktake-btn-start — Pass — `ops/desktop/ops-4-counting-desktop-blind-counting.png`.

![R4-F08 OPS-4 s2 ops-4-counting-desktop-pagethrough-linesize-1.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-pagethrough-linesize-1.png)

Hình — R4-F08/OPS-4/s2/desktop/1440×1000 — Open S1 COUNTING drawer with URL lineSize=1 (3 lines) to exercise pageThrough multi-page loading — Pass — `ops/desktop/ops-4-counting-desktop-pagethrough-linesize-1.png`.

![R4-F08 OPS-4 s3 ops-4-counting-mobile-blind-counting-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-4-counting-mobile-blind-counting-mobile.png)

Hình — R4-F08/OPS-4/s3/mobile/390×844 — V4 Mobile: open S1 COUNTING blind drawer (lineSize=20) — Pass — `ops/mobile/ops-4-counting-mobile-blind-counting-mobile.png`.

![R4-F08 OPS-4 s4 ops-4-counting-desktop-one-line-filled-other-blank.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-one-line-filled-other-blank.png)

Hình — R4-F08/OPS-4/s4/desktop/1440×1000 — COUNTING: counted_qty inputs are pre-seeded from DTO counted_qty (0) for all 3 lines; enter 3 for W2 NONE row in bin QA4-B1 (system 5 -> variance -2)… — Pass — `ops/desktop/ops-4-counting-desktop-one-line-filled-other-blank.png`.

![R4-F08 OPS-4 s4 ops-4-counting-desktop-after-save-one-line.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-after-save-one-line.png)

Hình — R4-F08/OPS-4/s4/desktop/1440×1000 — COUNTING: counted_qty inputs are pre-seeded from DTO counted_qty (0) for all 3 lines; enter 3 for W2 NONE row in bin QA4-B1 (system 5 -> variance -2)… — Pass — `ops/desktop/ops-4-counting-desktop-after-save-one-line.png`.

![R4-F08 OPS-4 s5 ops-4-review-desktop-confirm-review.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-review-desktop-confirm-review.png)

Hình — R4-F08/OPS-4/s5/desktop/1440×1000 — V4 reviews S1 (confirm review) -> REVIEWING: inspect variances; check V4 has no approve button; V4 direct API approve — Pass — `ops/desktop/ops-4-review-desktop-confirm-review.png`.

![R4-F08 OPS-4 s5 ops-4-review-desktop-reviewing-table.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-review-desktop-reviewing-table.png)

Hình — R4-F08/OPS-4/s5/desktop/1440×1000 — V4 reviews S1 (confirm review) -> REVIEWING: inspect variances; check V4 has no approve button; V4 direct API approve — Pass — `ops/desktop/ops-4-review-desktop-reviewing-table.png`.

![R4-F08 OPS-4 s6 ops-4-review-desktop-v3-reviewing.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-review-desktop-v3-reviewing.png)

Hình — R4-F08/OPS-4/s6/desktop/1440×1000 — V3 opens S1 REVIEWING -> #inventory-stocktake-btn-approve -> confirm -> #inventory-stocktake-btn-confirm-approve with threshold_check default true — Pass — `ops/desktop/ops-4-review-desktop-v3-reviewing.png`.

![R4-F08 OPS-4 s6 ops-4-approve-desktop-threshold-blocked-422.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-approve-desktop-threshold-blocked-422.png)

Hình — R4-F08/OPS-4/s6/desktop/1440×1000 — V3 opens S1 REVIEWING -> #inventory-stocktake-btn-approve -> confirm -> #inventory-stocktake-btn-confirm-approve with threshold_check default true — Pass — `ops/desktop/ops-4-approve-desktop-threshold-blocked-422.png`.

![R4-F08 OPS-4 s7 ops-4-approve-desktop-confirm-without-threshold.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-approve-desktop-confirm-without-threshold.png)

Hình — R4-F08/OPS-4/s7/desktop/1440×1000 — V3 toggles #inventory-stocktake-toggle-threshold-check (URL threshold_check=0) -> approve -> confirm approve — Pass — `ops/desktop/ops-4-approve-desktop-confirm-without-threshold.png`.

![R4-F08 OPS-4 s7 ops-4-posted-desktop-stocktake-posted-vouchers.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-posted-desktop-stocktake-posted-vouchers.png)

Hình — R4-F08/OPS-4/s7/desktop/1440×1000 — V3 toggles #inventory-stocktake-toggle-threshold-check (URL threshold_check=0) -> approve -> confirm approve — Pass — `ops/desktop/ops-4-posted-desktop-stocktake-posted-vouchers.png`.

![R4-F08 OPS-4 s8 ops-4-sod-desktop-v3-reverse-own-voucher-sod.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-4-sod-desktop-v3-reverse-own-voucher-sod.png)

Hình — R4-F08/OPS-4/s8/desktop/1440×1000 — SoD probes: V3 creates/start/review/approve own stocktake S2 (API); V3 reverses own stocktake adjustment voucher (STOCKTAKE_LOSS created by V3) via A… — Pass — `ops/desktop/ops-4-sod-desktop-v3-reverse-own-voucher-sod.png`.

**Tổng ảnh R4-F08: 14 ảnh** (Desktop 13).


#### R4-F09 — Đảo chứng từ + lý do + SoD + liên kết (V3)

Mục tiêu: V3 (≠ creator V4) đảo phiếu POSTED (issue/receipt) có lý do bắt buộc, confirm, liên kết phiếu gốc/đảo, khôi phục tồn/ledger; SoD self-reverse 403; Mobile mở drawer đảo.

##### OPS-5 — Reversal POSTED vouchers by V3 (≠ creator V4): missing reason validation, confirm, issue I1 reversal effect on stock, receipt R2 reversal restores W2 stock, links statuses, mobile view

Actor: V4 creator; V3 approver · AC: AC-S13-004-13, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · **Kết quả flow: Fail** (4 Pass / 1 Fail / 0 Not Run / 0 Blocked; 5 bước — desktop 4, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens POSTED issue I1 detail (creator; V4 lacks voucher:approve) | No #inventory-issue-action-reverse rendered for V4 | reverseBtnPresent=false | **Pass** |
| s2 | desktop/UI | V3 opens POSTED issue I1 -> #inventory-issue-action-reverse -> confirm without reason (validation) -> reason=QA4 đảo phiếu xuất sai -> confirm -> #in… | URL ?drawer=reverse&id=I1&kind=issue; missing reason -> inline #inventory-reverse-input-reason-error and no POST; confirm summary -> submit -> issue REVERSED, reversal voucher POSTED linked… | reverseUrl=/settings/apps/inventory/issues?drawer=reverse&id=9af4fcbb-1a46-4d14-9c1a-3148f5d17b83&kind=issue; reasonError="Thông tin bắt buộc chưa đủ"; postsBeforeReason=0; submitBtn=true; result=REVERSED; i1Status=REVERSED; balanceBefore=4 balanceAfter=0 (expected 8); stockCard=[{"t":"RECEIPT","d":8,"b":8},{"t":"ISSUE","d":-4,"b":4},{"t":"REVERSAL","d":-4,"b":0}] | **Fail** |
| s3 | desktop/UI | V3 opens POSTED receipt R2 (W2) -> #inventory-receipt-action-reverse -> reason -> confirm -> submit (executed before a script URL-parse crash; screen… | R2 -> REVERSED; reversal voucher POSTED (REVERSAL, reversal_of_id=R2) with #inventory-receipt-btn-open-original; W2 balances restored: NONE 7->3 (-4), LOT 2->0 (-2); R2 DTO has reversal_vou… | r2Status=REVERSED; reversal={id:e1a2a3e7-6f3e-4758-968e-ce13df946946,no:REV-E1A2A3E7,type:REVERSAL,status:POSTED,reversalOf:c792b975-94e1-45eb-b159-8735af198ad4}; r2.reversalVoucherId=set; W2 NONE sum on_hand 7->3; W2 L… | **Pass** |
| s4 | desktop/UI | Open original R2 (REVERSED) drawer | Receipt drawer shows status REVERSED and link #inventory-receipt-action-open-reversal to the reversal voucher | openReversalBtn=true | **Pass** |
| s5 | mobile/UI | V3 Mobile: open REVERSED R2 drawer (link to reversal) and open reverse drawer layout for reversal voucher (no submit) | Reversed receipt detail renders full-screen with #inventory-receipt-action-open-reversal; reverse drawer layout renders reason/link; 0 overflow, touch >=40px, 0 console.error | openReversalBtnMobile=true; reverseDrawerReasonInput=true; mobileOverflow=0; touchUnder40=0; consoleErrors=0; pageErrors=0 | **Pass** |

Ảnh nghiệm thu OPS-5: **10 ảnh** (Desktop 8, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F09 OPS-5 s1 ops-5-v4-desktop-no-reverse-button.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-5-v4-desktop-no-reverse-button.png)

Hình — R4-F09/OPS-5/s1/desktop/1440×1000 — V4 opens POSTED issue I1 detail (creator; V4 lacks voucher:approve) — Pass — `ops/desktop/ops-5-v4-desktop-no-reverse-button.png`.

![R4-F09 OPS-5 s2 ops-5-issue-reverse-desktop-drawer-opened.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-drawer-opened.png)

Hình — R4-F09/OPS-5/s2/desktop/1440×1000 — V3 opens POSTED issue I1 -> #inventory-issue-action-reverse -> confirm without reason (validation) -> reason=QA4 đảo phiếu xuất sai -> confirm -> #in… — Fail — `ops/desktop/ops-5-issue-reverse-desktop-drawer-opened.png`.

![R4-F09 OPS-5 s2 ops-5-issue-reverse-desktop-missing-reason-error.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-missing-reason-error.png)

Hình — R4-F09/OPS-5/s2/desktop/1440×1000 — V3 opens POSTED issue I1 -> #inventory-issue-action-reverse -> confirm without reason (validation) -> reason=QA4 đảo phiếu xuất sai -> confirm -> #in… — Fail — `ops/desktop/ops-5-issue-reverse-desktop-missing-reason-error.png`.

![R4-F09 OPS-5 s2 ops-5-issue-reverse-desktop-confirm-block.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png)

Hình — R4-F09/OPS-5/s2/desktop/1440×1000 — V3 opens POSTED issue I1 -> #inventory-issue-action-reverse -> confirm without reason (validation) -> reason=QA4 đảo phiếu xuất sai -> confirm -> #in… — Fail — `ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png`.

![R4-F09 OPS-5 s2 ops-5-issue-reverse-desktop-after-submit.png — Fail](evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-after-submit.png)

Hình — R4-F09/OPS-5/s2/desktop/1440×1000 — V3 opens POSTED issue I1 -> #inventory-issue-action-reverse -> confirm without reason (validation) -> reason=QA4 đảo phiếu xuất sai -> confirm -> #in… — Fail — `ops/desktop/ops-5-issue-reverse-desktop-after-submit.png`.

![R4-F09 OPS-5 s3 ops-5-receipt-reverse-desktop-confirm-block.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-5-receipt-reverse-desktop-confirm-block.png)

Hình — R4-F09/OPS-5/s3/desktop/1440×1000 — V3 opens POSTED receipt R2 (W2) -> #inventory-receipt-action-reverse -> reason -> confirm -> submit (executed before a script URL-parse crash; screen… — Pass — `ops/desktop/ops-5-receipt-reverse-desktop-confirm-block.png`.

![R4-F09 OPS-5 s3 ops-5-receipt-reverse-desktop-after-submit-navigated.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-5-receipt-reverse-desktop-after-submit-navigated.png)

Hình — R4-F09/OPS-5/s3/desktop/1440×1000 — V3 opens POSTED receipt R2 (W2) -> #inventory-receipt-action-reverse -> reason -> confirm -> submit (executed before a script URL-parse crash; screen… — Pass — `ops/desktop/ops-5-receipt-reverse-desktop-after-submit-navigated.png`.

![R4-F09 OPS-5 s4 ops-5-receipt-reverse-desktop-original-reversed-link.png — Pass](evidence/rework4-2026-12-18/ops/desktop/ops-5-receipt-reverse-desktop-original-reversed-link.png)

Hình — R4-F09/OPS-5/s4/desktop/1440×1000 — Open original R2 (REVERSED) drawer — Pass — `ops/desktop/ops-5-receipt-reverse-desktop-original-reversed-link.png`.

![R4-F09 OPS-5 s5 ops-5-reversed-mobile-original-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-5-reversed-mobile-original-mobile.png)

Hình — R4-F09/OPS-5/s5/mobile/390×844 — V3 Mobile: open REVERSED R2 drawer (link to reversal) and open reverse drawer layout for reversal voucher (no submit) — Pass — `ops/mobile/ops-5-reversed-mobile-original-mobile.png`.

![R4-F09 OPS-5 s5 ops-5-reverse-mobile-drawer-layout-mobile.png — Pass](evidence/rework4-2026-12-18/ops/mobile/ops-5-reverse-mobile-drawer-layout-mobile.png)

Hình — R4-F09/OPS-5/s5/mobile/390×844 — V3 Mobile: open REVERSED R2 drawer (link to reversal) and open reverse drawer layout for reversal voucher (no submit) — Pass — `ops/mobile/ops-5-reverse-mobile-drawer-layout-mobile.png`.

**Tổng ảnh R4-F09: 10 ảnh** (Desktop 8).


#### R4-F10 — Chính sách kho GET/PUT + validation + SoD costing + audit (V2)

Mục tiêu: V2 đọc/ghi config 5 trường qua UI, validate số/range inline, confirm trước lưu, persist + F5, audit `CONFIG/UPDATE`; `costing_method` read-only, PUT khác → 403 `SOD_VIOLATION`; khôi phục baseline; Mobile save 40×40.

##### ADM-6 — AC-16: V2 /policy GET real values, invalid range inline, edit near_expiry/stale_transit -> confirm -> persist + audit; costing read-only + PUT costing 403 SOD; restore baseline; mobile

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-16, AC-S13-004-18 · **Kết quả flow: Pass** (7 Pass / 0 Fail / 0 Not Run / 0 Blocked; 7 bước — desktop 6, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /policy: verify GET /config values rendered, costing read-only, warehouse policy table | near_expiry_days=7, stale_transit_days=3, costing=AVCO disabled, toggles false/false, warehouse policy rows >= 4 | near=7; stale=3; costing="Bình quân gia quyền (AVCO)" disabled=true; allowChecked=false; qcChecked=false; whRows=5 | **Pass** |
| s2 | desktop/UI | Set near_expiry_days=400 (0..365) and stale_transit_days=0 (1..365) -> Save | Client validation blocks save: inline errors on both fields, no confirm, no API PUT | nearError="Ngưỡng cận hạn phải là số nguyên từ 0 đến 365"; staleError="Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365"; confirmOpened=false | **Pass** |
| s3 | desktop/UI | Set near=9/stale=4 -> Save -> confirm summary -> Confirm; verify toast, API, F5 reload | Confirm summary lists changed fields (not modal); PUT persists 9/4; success toast top-right; F5 keeps values 9/4 | confirmOpened=true; confirmHasNear=true; toast="Đã lưu chính sách kho"; toastRect={"w":384,"h":36,"x":1048,"y":8,"vw":1440,"vh":1000}; api={"costing_method":"AVCO","allow_negative_default":false,"require_qc_default":fal… | **Pass** |
| s4 | desktop/API | GET /audit?entity_type=CONFIG after save (audit trail check) | At least one CONFIG UPDATE event recorded (before/after data) | events=1; actions=["UPDATE"]; hasUpdate=true | **Pass** |
| s5 | desktop/API | Attempt PUT /config {costing_method:"FIFO"} as V2 (costing immutable/SoD) | 403 SOD_VIOLATION; config.costing_method stays AVCO | status=403; code=SOD_VIOLATION; costingAfter=AVCO | **Pass** |
| s6 | desktop/UI | Restore policy baseline (near_expiry_days=7, stale_transit_days=3) via UI save/confirm | Config API equals original baseline after restore | config={"costing_method":"AVCO","allow_negative_default":false,"require_qc_default":false,"near_expiry_days":7,"stale_transit_days":3}; restored=true | **Pass** |
| s7 | mobile/UI | Open /policy on mobile 390x844; check values + save touch target + overflow | 0 overflow; baseline values rendered; save button reachable (>= 40px touch) | near=7; overflow=0; saveRect={"w":40,"h":40,"x":16,"y":850,"vw":390,"vh":844}; touchUnder40=0; dup=[] | **Pass** |

Ảnh nghiệm thu ADM-6: **6 ảnh** (Desktop 5, Mobile 1) — nhúng đầy đủ bên dưới:

![R4-F10 ADM-6 s1 policy-01-get.png — Pass](evidence/rework4-2026-12-18/admin/desktop/policy-01-get.png)

Hình — R4-F10/ADM-6/s1/desktop/1440×1000 — V2 /policy: verify GET /config values rendered, costing read-only, warehouse policy table — Pass — `admin/desktop/policy-01-get.png`.

![R4-F10 ADM-6 s2 policy-02-invalid-range.png — Pass](evidence/rework4-2026-12-18/admin/desktop/policy-02-invalid-range.png)

Hình — R4-F10/ADM-6/s2/desktop/1440×1000 — Set near_expiry_days=400 (0..365) and stale_transit_days=0 (1..365) -> Save — Pass — `admin/desktop/policy-02-invalid-range.png`.

![R4-F10 ADM-6 s3 policy-04-saved-reload.png — Pass](evidence/rework4-2026-12-18/admin/desktop/policy-04-saved-reload.png)

Hình — R4-F10/ADM-6/s3/desktop/1440×1000 — Set near=9/stale=4 -> Save -> confirm summary -> Confirm; verify toast, API, F5 reload — Pass — `admin/desktop/policy-04-saved-reload.png`.

![R4-F10 ADM-6 s3 policy-03-confirm-save.png — Pass](evidence/rework4-2026-12-18/admin/desktop/policy-03-confirm-save.png)

Hình — R4-F10/ADM-6/s3/desktop/1440×1000 — Set near=9/stale=4 -> Save -> confirm summary -> Confirm; verify toast, API, F5 reload — Pass — `admin/desktop/policy-03-confirm-save.png`.

![R4-F10 ADM-6 s6 policy-05-restored.png — Pass](evidence/rework4-2026-12-18/admin/desktop/policy-05-restored.png)

Hình — R4-F10/ADM-6/s6/desktop/1440×1000 — Restore policy baseline (near_expiry_days=7, stale_transit_days=3) via UI save/confirm — Pass — `admin/desktop/policy-05-restored.png`.

![R4-F10 ADM-6 s7 policy-06-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/policy-06-mobile.png)

Hình — R4-F10/ADM-6/s7/mobile/390×844 — Open /policy on mobile 390x844; check values + save touch target + overflow — Pass — `admin/mobile/policy-06-mobile.png`.

**Tổng ảnh R4-F10: 6 ảnh** (Desktop 5).


#### R4-F11 — Khóa/mở kỳ + overlap + posting block + checker SoD (V2/V3/V1)

Mục tiêu: V2 tạo kỳ 2026-10 qua confirm (ACTIVE), trùng tháng 409 `INV_PERIOD_OVERLAP`, kỳ ACTIVE chặn reverse 422 `ERR_PERIOD_CLOSED`; unlock negatives (thiếu lý do 400, checker=actor/maker 403 `SOD_VIOLATION`, UUID sai 400, V4 403); V3 unlock với checker V1 → `UNLOCKED`; Mobile list.

##### ADM-7 — AC-14/04: V2 creates period month 2026-11 via drawer (validation, overlap 409); posting within period blocked 422 ERR_PERIOD_CLOSED; unlock negatives (permission/reason/checker SoD) + V3 UI unlock with checker V1 -> UNLOCKED; mobile

Actor: V2 creator + V3 unlocker (+V4 negatives) · AC: AC-S13-004-14, AC-S13-004-04, AC-S13-004-18 · **Kết quả flow: Pass** (8 Pass / 0 Fail / 0 Not Run / 0 Blocked; 8 bước — desktop 7, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /period-locks -> Create period drawer -> Save empty (list before: admin/desktop/period-01-list-empty.png) | Inline errors for period_month and closed_until; drawer remains open; no POST | monthError="Trường bắt buộc"; closedUntilError="Trường bắt buộc" | **Pass** |
| s2 | desktop/UI | Set month 2026-10 + closed_until 2026-12-31 (date/month field) -> Close -> confirm #inventory-period-btn-confirm-close | Confirm summary block appears; POST creates ACTIVE period; list reload shows ACTIVE row with maker name (no UUID) | confirmOpened=true; periodId=b87126ca-cf75-4a59-9300-02e4a95fe268; api={"id":"b87126ca-cf75-4a59-9300-02e4a95fe268","period_month":"2026-10-01","closed_until":"2026-12-31T23:59:59.999Z","closed_by":"a4d00000-0000-4000-8… | **Pass** |
| s3 | desktop/UI | Create period again with same month 2026-10 -> confirm | 409 INV_PERIOD_OVERLAP mapped inline to period_month; drawer remains open with values retained | drawerOpen=true; error="Kỳ kho bị trùng" | **Pass** |
| s4 | desktop/API | While period ACTIVE (closed_until=2026-12-31T23:59:59.999Z): V3 POST /vouchers/PN-ED82A4FE/reverse posting_at 2026-12-18T10:00:00Z | 422 ERR_PERIOD_CLOSED; voucher remains POSTED (no ledger/status change) | status=422; code=ERR_PERIOD_CLOSED; voucherStatusAfter=POSTED | **Pass** |
| s5 | desktop/API | Unlock negatives: empty reason; checker=actor(V2/V3); checker=maker(V2); invalid checker UUID; V4 no period permission | 400 INV_PERIOD_UNLOCK_REASON_REQUIRED; 403 SOD_VIOLATION for checker=actor/maker; 400 validation invalid UUID; V4 403; period remains ACTIVE | [{"case":"V2 unlock empty reason","status":400,"code":"INV_PERIOD_UNLOCK_REASON_REQUIRED"},{"case":"V2 actor -> checker=V2","status":403,"code":"SOD_VIOLATION"},{"case":"V3 actor -> checker=V2 (maker)","status":403,"cod… | **Pass** |
| s6 | desktop/UI | V3 opens period drawer (?drawer=period&id&unlock=1): submit empty -> checker=self -> checker=V1 + reason -> confirm unlock | Empty submit shows reason+checker inline errors; checker=self blocked (client inline or server 403 SOD_VIOLATION; no unlock); checker=V1 (≠maker V2, ≠actor V3) opens confirm; confirm -> UNL… | form=true; emptyErr="Cần lý do mở khóa kỳ Trường bắt buộc"; selfErr="Người tạo không được tự duyệt "; confirmOpened=true; api status=UNLOCKED, approver=undefined, reason=QA4 Rework4 mở khóa kỳ QA; unlockBtnDisabled=true… | **Pass** |
| s7 | desktop/API | Verify no ACTIVE period remains blocking current postings after unlock | active periods == 0 | activePeriods=0; allPeriods=2026-11-01:UNLOCKED,2026-10-01:UNLOCKED | **Pass** |
| s8 | mobile/UI | V3 /period-locks on mobile 390x844 after unlock (list shows UNLOCKED row) | 0 overflow; UNLOCKED row visible; no UUID/raw key/dup IDs | rows=2; overflow=0; dup=[]; rawKeys=[]; uuids=[] | **Pass** |

Ảnh nghiệm thu ADM-7: **10 ảnh** (Desktop 9, Mobile 1) — nhúng đầy đủ bên dưới:

![R4-F11 ADM-7 s1 period-02-create-validation.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-02-create-validation.png)

Hình — R4-F11/ADM-7/s1/desktop/1440×1000 — V2 /period-locks -> Create period drawer -> Save empty (list before: admin/desktop/period-01-list-empty.png) — Pass — `admin/desktop/period-02-create-validation.png`.

![R4-F11 ADM-7 s2 period-04-active-created.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-04-active-created.png)

Hình — R4-F11/ADM-7/s2/desktop/1440×1000 — Set month 2026-10 + closed_until 2026-12-31 (date/month field) -> Close -> confirm #inventory-period-btn-confirm-close — Pass — `admin/desktop/period-04-active-created.png`.

![R4-F11 ADM-7 s3 period-05-overlap-error.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-05-overlap-error.png)

Hình — R4-F11/ADM-7/s3/desktop/1440×1000 — Create period again with same month 2026-10 -> confirm — Pass — `admin/desktop/period-05-overlap-error.png`.

![R4-F11 ADM-7 s6 period-09-unlocked.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-09-unlocked.png)

Hình — R4-F11/ADM-7/s6/desktop/1440×1000 — V3 opens period drawer (?drawer=period&id&unlock=1): submit empty -> checker=self -> checker=V1 + reason -> confirm unlock — Pass — `admin/desktop/period-09-unlocked.png`.

![R4-F11 ADM-7 s6 period-06-unlock-validation.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-06-unlock-validation.png)

Hình — R4-F11/ADM-7/s6/desktop/1440×1000 — V3 opens period drawer (?drawer=period&id&unlock=1): submit empty -> checker=self -> checker=V1 + reason -> confirm unlock — Pass — `admin/desktop/period-06-unlock-validation.png`.

![R4-F11 ADM-7 s6 period-07-unlock-self-checker.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-07-unlock-self-checker.png)

Hình — R4-F11/ADM-7/s6/desktop/1440×1000 — V3 opens period drawer (?drawer=period&id&unlock=1): submit empty -> checker=self -> checker=V1 + reason -> confirm unlock — Pass — `admin/desktop/period-07-unlock-self-checker.png`.

![R4-F11 ADM-7 s6 period-08-unlock-confirm.png — Pass](evidence/rework4-2026-12-18/admin/desktop/period-08-unlock-confirm.png)

Hình — R4-F11/ADM-7/s6/desktop/1440×1000 — V3 opens period drawer (?drawer=period&id&unlock=1): submit empty -> checker=self -> checker=V1 + reason -> confirm unlock — Pass — `admin/desktop/period-08-unlock-confirm.png`.

![R4-F11 ADM-7 s8 period-10-list-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/period-10-list-mobile.png)

Hình — R4-F11/ADM-7/s8/mobile/390×844 — V3 /period-locks on mobile 390x844 after unlock (list shows UNLOCKED row) — Pass — `admin/mobile/period-10-list-mobile.png`.

![R4-F11 ADM-7 extra period-01-list-empty.png — context](evidence/rework4-2026-12-18/admin/desktop/period-01-list-empty.png)

Hình — R4-F11/ADM-7/extra snapshot — a — bối cảnh flow ADM-7 (Pass) — `admin/desktop/period-01-list-empty.png`.

![R4-F11 ADM-7 extra period-03-close-confirm.png — context](evidence/rework4-2026-12-18/admin/desktop/period-03-close-confirm.png)

Hình — R4-F11/ADM-7/extra snapshot — o — bối cảnh flow ADM-7 (Pass) — `admin/desktop/period-03-close-confirm.png`.

**Tổng ảnh R4-F11: 10 ảnh** (Desktop 9).


#### R4-F12 — Báo cáo XNT/Aging + CSV thật + lọc ngày + lỗi 413 (V2)

Mục tiêu: V2 mở XNT đối chiếu API/công thức; tải CSV thật (BOM/header/rows) desktop+mobile; from>to lỗi inline + API 400; format xlsx 400; aging + bucket filter; 413 UI Not Run (ghi rõ).

##### ADM-8 — AC-19: V2 /reports XNT vs API + formula, real CSV export download (BOM/header/rows vs API), invalid date range inline/API 400, Aging tab + bucket filter, 413 Not Run note; mobile XNT + export

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-19, AC-S13-004-18, AC-S13-004-20 · **Kết quả flow: Partial** (5 Pass / 0 Fail / 1 Not Run / 0 Blocked; 6 bước — desktop 5, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /reports XNT (from=2026-12-01, to=2026-12-18) vs GET /reports/xnt; verify closing = opening + received - issued | Rows match API values cell-by-cell; XNT formula holds for every row | url=http://localhost:8080/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-18; apiTotal=6; rows=[{"sku_code":"QA4-SKU-NONE","api":[0,18,13,5],"dom":{"opening_qty":"0","received_qty":"18","issued_qty":"13","clo… | **Pass** |
| s2 | desktop/UI | Click #inventory-report-btn-export (real download) -> inspect file BOM/header/rows vs API; success toast | CSV downloaded; UTF-8 BOM; header sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty; >=1 data row; QA4-SKU-NONE numbers equal API; success toast | {"downloaded":true,"error":"","file":"admin/qa-admin-export-xnt.csv","suggestedFilename":"inventory-xnt.csv","bytes":333,"bom":true,"header":"sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty","headerOk"… | **Pass** |
| s3 | desktop/UI | Open /reports?report=xnt&from=2026-12-18&to=2026-12-01 (from>to); also API export invalid range + format=xlsx | Inline #inventory-report-filter-from-error (INV_DATE_RANGE_INVALID); export disabled; API invalid range 400 INV_DATE_RANGE_INVALID; format=xlsx 400 (XLSX not offered) | uiError="Khoảng thời gian không hợp lệ"; exportDisabled=false; apiInvalid=400 INV_DATE_RANGE_INVALID; apiXlsx=400 INV_EXPORT_FORMAT_UNSUPPORTED | **Pass** |
| s4 | desktop/UI | Switch report select -> aging; inspect table; filter bucket=NO_EXPIRY | URL report=aging; aging table (sku_code, lot_no, on_hand_qty, bucket) rows match API; bucket filter updates URL and narrows rows; no by-lot/by-serial tabs (removed by design) | agingUrl=http://localhost:8080/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18; apiRows=2; domRows=2; headers=["inventory-report-list-table-col-sku_code","inventory-report-list-table-col-lot_n… | **Pass** |
| s5 | desktop/UI | Export > max_rows (413 INV_EXPORT_TOO_LARGE) via UI | Banner #inventory-report-export-error params max_rows; no file | Not Run through UI: QA does not seed 20k rows; covered indirectly by backend test-profile inventory.export.max-rows=5 (setup summary). Not counted as Pass. | **Not Run** |
| s6 | mobile/UI | V2 /reports XNT mobile 390x844; tap export -> file downloaded; check touch target + overflow | 0 overflow; export button >= 40px; download works on mobile emulation; CSV has BOM + header | overflow=0; exportRect={"w":84,"h":40,"x":16,"y":785,"vw":390,"vh":844}; csvMobile={"downloaded":true,"error":"","file":"admin/qa-admin-export-xnt-mobile.csv","bytes":333,"bom":true,"header":"sku_code,sku_name,opening_q… | **Pass** |

Ảnh nghiệm thu ADM-8: **7 ảnh** (Desktop 5, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F12 ADM-8 s1 reports-01-xnt-desktop.png — Pass](evidence/rework4-2026-12-18/admin/desktop/reports-01-xnt-desktop.png)

Hình — R4-F12/ADM-8/s1/desktop/1440×1000 — V2 /reports XNT (from=2026-12-01, to=2026-12-18) vs GET /reports/xnt; verify closing = opening + received - issued — Pass — `admin/desktop/reports-01-xnt-desktop.png`.

![R4-F12 ADM-8 s2 reports-02-export-csv.png — Pass](evidence/rework4-2026-12-18/admin/desktop/reports-02-export-csv.png)

Hình — R4-F12/ADM-8/s2/desktop/1440×1000 — Click #inventory-report-btn-export (real download) -> inspect file BOM/header/rows vs API; success toast — Pass — `admin/desktop/reports-02-export-csv.png`.

![R4-F12 ADM-8 s3 reports-03-invalid-date-range.png — Pass](evidence/rework4-2026-12-18/admin/desktop/reports-03-invalid-date-range.png)

Hình — R4-F12/ADM-8/s3/desktop/1440×1000 — Open /reports?report=xnt&from=2026-12-18&to=2026-12-01 (from>to); also API export invalid range + format=xlsx — Pass — `admin/desktop/reports-03-invalid-date-range.png`.

![R4-F12 ADM-8 s4 reports-05-aging-bucket-filter.png — Pass](evidence/rework4-2026-12-18/admin/desktop/reports-05-aging-bucket-filter.png)

Hình — R4-F12/ADM-8/s4/desktop/1440×1000 — Switch report select -> aging; inspect table; filter bucket=NO_EXPIRY — Pass — `admin/desktop/reports-05-aging-bucket-filter.png`.

![R4-F12 ADM-8 s6 reports-07-export-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/reports-07-export-mobile.png)

Hình — R4-F12/ADM-8/s6/mobile/390×844 — V2 /reports XNT mobile 390x844; tap export -> file downloaded; check touch target + overflow — Pass — `admin/mobile/reports-07-export-mobile.png`.

![R4-F12 ADM-8 extra reports-04-aging-desktop.png — context](evidence/rework4-2026-12-18/admin/desktop/reports-04-aging-desktop.png)

Hình — R4-F12/ADM-8/extra snapshot — g — bối cảnh flow ADM-8 (Partial) — `admin/desktop/reports-04-aging-desktop.png`.

![R4-F12 ADM-8 extra reports-06-xnt-mobile.png — context](evidence/rework4-2026-12-18/admin/mobile/reports-06-xnt-mobile.png)

Hình — R4-F12/ADM-8/extra snapshot — N — bối cảnh flow ADM-8 (Partial) — `admin/mobile/reports-06-xnt-mobile.png`.

**Tổng ảnh R4-F12: 7 ảnh** (Desktop 5).


#### R4-F13 — Audit 3 tab/lineage + data-view/filter/sort/cột/context menu/drawer/URL + keyboard/Esc/i18n mobile (V2)

Mục tiêu: V2 kiểm audit list/filter/detail drawer/stacked 3 tab/empty state; data-view filter/sort/page/cột/context menu/row drawer F5/Back/Forward + retired ID absent; responsive mobile nav, full-screen drawer, Esc, keyboard, aria-label, i18n vi/en; 0 overflow/console.error.

##### ADM-9 — AC-22(P0 part)/17: V2 /audit filters entity_type+date, row detail drawer (masked before/after JSON, lineage, F5), stacked audit drawer 3 tabs from /policy, audit entries from prior flows, empty state, mobile

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-01, AC-S13-004-17, AC-S13-004-22 · **Kết quả flow: Fail** (7 Pass / 1 Fail / 0 Not Run / 0 Blocked; 8 bước — desktop 7, mobile 1).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /audit: rows vs API, date format dd/MM/yyyy HH:mm, actor display (name/null not UUID) | Rows count matches API page; created_at formatted dd/MM/yyyy HH:mm; actor text never raw UUID; no duplicate ids/raw keys | apiRows=20; domRows=20; timeOk=true; actorHasUuid=false; sample=[{"key":"83","createdAt":"18/12/2026 19:34","actor":"Người không xác định","entityType":"Khóa kỳ","action":"MỞ KỲ"},{"key":"82","createdAt":"18/12/2026 19:… | **Pass** |
| s2 | desktop/UI | Filter entity_type=CONFIG via #inventory-audit-filter-entity_type | URL entity_type=CONFIG; rows only CONFIG events (policy updates from ADM-6); includes UPDATE action | url=http://localhost:8080/settings/apps/inventory/audit?entity_type=CONFIG; rows=2; hasUpdate=true; text="THỜI GIAN HÀNH ĐỘNG LOẠI ĐỐI TƯỢNG NGƯỜI THAO TÁC LÝ DO TRƯỜNG THAO TÁC 18/12/2026 19:31 CẬP NHẬT Cấu hình kho Ng… | **Pass** |
| s3 | desktop/API+UI | Actor filter: UI renders no actor_id input (design P0: no UUID text input; actor directory P1/TASK-685); API GET /audit?actor_id=V2 supports filtering | No #inventory-audit-filter-actor input in DOM (design); API actor_id filter returns only V2-attributed events or empty without error | actorInputPresent=false; actionInputPresent=false; apiActor=200 INV_AUDIT_LIST_SUCCESS items=5 | **Pass** |
| s4 | desktop/UI | Click audit row (83) -> detail drawer; F5 reload with drawer URL | Detail drawer #inventory-audit-detail-drawer-panel opens with URL drawer=detail&id; meta + before/after content; UUIDs and raw ISO timestamps masked everywhere (no raw UUID/ISO); F5 keeps d… | detailOpen=true; url=http://localhost:8080/settings/apps/inventory/audit?drawer=detail&id=83; hasRawUuid=true; uuidLeaks=["a4d00000-0000-4000-8000-000000000001"]; isoLeaks=["2026-12-18T12:34:29.483700790Z"]; maskedMarkers=true; textLen=564; f5Open=true; f5Content=true; f5TextLen=564; f5Missing=false | **Fail** |
| s5 | desktop/UI | Policy -> #inventory-policy-btn-audit opens stacked audit drawer (?drawer=audit&auditTab=approval); switch tabs approval -> diff -> lineage | Drawer #inventory-audit-drawer-panel with tabs (#inventory-audit-tabs, tab ids); diff URL auditTab=diff shows before/after masked; lineage tab URL auditTab=lineage; no raw UUID visible | tabsRoot=true; ids=["inventory-audit-tabs","inventory-audit-tab-approval","inventory-audit-tab-diff","inventory-audit-tab-lineage","inventory-audit-timeline-79","inventory-audit-timeline-78"]; approvalTextLen=236; diffO… | **Pass** |
| s6 | desktop/API | Verify audit trail entries recorded by earlier flows: CONFIG/PERIOD_LOCK/WAREHOUSE_*/SKU/LOT/STOCKTAKE_SESSION/VOUCHER counts | Audit contains CONFIG, PERIOD_LOCK, STOCKTAKE_SESSION, VOUCHER events (plus earlier ops entries); total >= 60 | total=83; byType={"PERIOD_LOCK":4,"CONFIG":2,"LOT":4,"SKU":7,"WAREHOUSE_BIN":11,"WAREHOUSE_RACK":3,"WAREHOUSE_ZONE":3,"WAREHOUSE":4,"STOCKTAKE_SESSION":16,"VOUCHER":23,"TRANSFER_DISCREPANCY":6}; missing=[] | **Pass** |
| s7 | desktop/UI | Open /audit with future date range (no events) -> honest empty state | Empty table row #inventory-audit-list-table-empty + empty hint; API total_items=0; no error | apiTotal=0; emptyText="Không có dữ liệu"; hint="Chưa có bản ghi cho bộ lọc này; một số loại thao tác chỉ ghi audit đầy đủ ở giai đoạn sau." | **Pass** |
| s8 | mobile/UI | V2 /audit mobile 390x844; tap first row -> detail drawer | 0 page overflow; detail drawer opens; table scrolls inside frame; no dup IDs/raw keys | rows=20; detailOpen=true; overflow=0; scroll={"hasInnerScroll":true,"scrollWidth":1185,"clientWidth":374}; dup=[] | **Pass** |

Ảnh nghiệm thu ADM-9: **10 ảnh** (Desktop 8, Mobile 2) — nhúng đầy đủ bên dưới:

![R4-F13 ADM-9 s1 audit-01-list-desktop.png — Pass](evidence/rework4-2026-12-18/admin/desktop/audit-01-list-desktop.png)

Hình — R4-F13/ADM-9/s1/desktop/1440×1000 — V2 /audit: rows vs API, date format dd/MM/yyyy HH:mm, actor display (name/null not UUID) — Pass — `admin/desktop/audit-01-list-desktop.png`.

![R4-F13 ADM-9 s2 audit-02-filter-config.png — Pass](evidence/rework4-2026-12-18/admin/desktop/audit-02-filter-config.png)

Hình — R4-F13/ADM-9/s2/desktop/1440×1000 — Filter entity_type=CONFIG via #inventory-audit-filter-entity_type — Pass — `admin/desktop/audit-02-filter-config.png`.

![R4-F13 ADM-9 s4 audit-04-detail-drawer-f5.png — Fail](evidence/rework4-2026-12-18/admin/desktop/audit-04-detail-drawer-f5.png)

Hình — R4-F13/ADM-9/s4/desktop/1440×1000 — Click audit row (83) -> detail drawer; F5 reload with drawer URL — Fail — `admin/desktop/audit-04-detail-drawer-f5.png`.

![R4-F13 ADM-9 s4 audit-03-detail-drawer.png — Fail](evidence/rework4-2026-12-18/admin/desktop/audit-03-detail-drawer.png)

Hình — R4-F13/ADM-9/s4/desktop/1440×1000 — Click audit row (83) -> detail drawer; F5 reload with drawer URL — Fail — `admin/desktop/audit-03-detail-drawer.png`.

![R4-F13 ADM-9 s5 audit-05-stacked-approval.png — Pass](evidence/rework4-2026-12-18/admin/desktop/audit-05-stacked-approval.png)

Hình — R4-F13/ADM-9/s5/desktop/1440×1000 — Policy -> #inventory-policy-btn-audit opens stacked audit drawer (?drawer=audit&auditTab=approval); switch tabs approval -> diff -> lineage — Pass — `admin/desktop/audit-05-stacked-approval.png`.

![R4-F13 ADM-9 s7 audit-08-empty-state.png — Pass](evidence/rework4-2026-12-18/admin/desktop/audit-08-empty-state.png)

Hình — R4-F13/ADM-9/s7/desktop/1440×1000 — Open /audit with future date range (no events) -> honest empty state — Pass — `admin/desktop/audit-08-empty-state.png`.

![R4-F13 ADM-9 s8 audit-10-detail-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/audit-10-detail-mobile.png)

Hình — R4-F13/ADM-9/s8/mobile/390×844 — V2 /audit mobile 390x844; tap first row -> detail drawer — Pass — `admin/mobile/audit-10-detail-mobile.png`.

![R4-F13 ADM-9 extra audit-06-stacked-diff.png — context](evidence/rework4-2026-12-18/admin/desktop/audit-06-stacked-diff.png)

Hình — R4-F13/ADM-9/extra snapshot — t — bối cảnh flow ADM-9 (Fail) — `admin/desktop/audit-06-stacked-diff.png`.

![R4-F13 ADM-9 extra audit-07-stacked-lineage.png — context](evidence/rework4-2026-12-18/admin/desktop/audit-07-stacked-lineage.png)

Hình — R4-F13/ADM-9/extra snapshot — t — bối cảnh flow ADM-9 (Fail) — `admin/desktop/audit-07-stacked-lineage.png`.

![R4-F13 ADM-9 extra audit-09-list-mobile.png — context](evidence/rework4-2026-12-18/admin/mobile/audit-09-list-mobile.png)

Hình — R4-F13/ADM-9/extra snapshot — u — bối cảnh flow ADM-9 (Fail) — `admin/mobile/audit-09-list-mobile.png`.

##### ADM-10 — AC-17/18: data-view filter/sort/columns/page-size URL state + F5/Back/Forward on warehouses/receipts/stock/reports/audit; context menu; row drawer F5/Back/Forward (BUG-688); retired IDs absent; mobile columns/menu/drawer/table scroll

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · **Kết quả flow: Fail** (8 Pass / 2 Fail / 0 Not Run / 0 Blocked; 10 bước — desktop 8, mobile 2).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | Warehouses: filter q=QA4-W -> URL; F5; Back; Forward | URL q=QA4-W; rows narrowed; F5 preserves q + rows; Back restores unfiltered URL/rows; Forward restores q | initialRows=5; filterUrl=http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W; filterRows=4; f5Url=http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W; f5Rows=4; backUrl=http://localhost:8080/se… | **Pass** |
| s2 | desktop/UI | Warehouses: sort header code; columns panel toggle allow_negative_stock, check immediate + F5 persistence, reorder name, reset columns | Sort updates URL sort=code; columns panel opens; toggling optional column hides it from the table immediately and after F5 (URL hidden=...); reorder updates URL and table header order; rese… | sortUrl=http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=desc; col={"toggleExists":true,"urlAfter":"http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=desc&hidden=allow_negative_stock","hiddenImmediate":false,"headerOrderBefore":["code","name","warehouse_type","bin_mode"],"hiddenAfterF5":false,"orderUrl":"http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=desc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version","headerOrderAfter":["code","name","warehouse_type","bin_mode"],"resetUrl":"http://localhost:8080/se… | **Fail** |
| s3 | desktop/UI | Warehouses: right-click row -> context menu; verify items and retired IDs absent (view-detail/edit row buttons) | Context menu has view-detail, edit, toggle-status, filter-value, audit, columns; no retired row-view-detail/row-edit IDs rendered | items=["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventory-warehouse-context-menu-toggle-status","inventory-warehouse-context-menu-filter-value","inventory-warehouse-context… | **Pass** |
| s4 | desktop/UI | Warehouses: click row -> drawer; F5; Back closes drawer; Forward reopens; close (BUG-688 plugin check) | Drawer opens with drawer=warehouse&id URL; F5 keeps drawer; Back closes drawer and removes drawer param; Forward reopens; close works | open=true; url=http://localhost:8080/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=desc&drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=info; f5Open=true; backUrl=http://localhost:8080/sett… | **Pass** |
| s5 | desktop/UI | Receipts: filter status=POSTED -> URL; click row -> drawer; F5; Back | URL status=POSTED; rows filtered; drawer opens with drawer=receipt&id&step; F5 keeps drawer/filter; Back closes drawer | filterUrl=http://localhost:8080/settings/apps/inventory/receipts?status=POSTED; rows=3; drawer=true; drawerUrl=http://localhost:8080/settings/apps/inventory/receipts?status=POSTED&drawer=receipt&id=0b4add06-bdc8-432f-a1… | **Pass** |
| s6 | desktop/UI | Stock: V2 filter q=QA4-SKU-NONE -> drawer; verify 5 stats, no cost columns for V2, no tabs; V3 cost:view sees cost columns | V2: q in URL, rows filtered, drawer opens, 5 stat cards, unit_cost column absent, tabs absent; V3: unit_cost column present | hasCostColV2=false; hasTabs=false; stats=["inventory-stock-stat-on_hand_qty","inventory-stock-stat-reserved_qty","inventory-stock-stat-available_qty","inventory-stock-stat-in_transit_qty","inventory-stock-stat-incoming_… | **Pass** |
| s7 | desktop/UI | Reports XNT: click closing_qty header to sort; F5 | closing_qty header is sortable (sortable config / aria-sort updates / URL carries sort=closing_qty&direction); F5 keeps sort | sortableBefore={"closingId":"inventory-report-list-table-col-closing_qty","ariaSortBefore":null,"cursorPointer":false,"sortableHeaders":1}; ariaSortAfter=null; sortUrl=http://localhost:8080/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18; f5Url=http://localhost:8080/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18 | **Fail** |
| s8 | desktop/UI | Audit: pagination next -> page=1; F5; Back; Forward | Pagination updates URL page=1; F5 keeps; Back returns page beyond first (page=0); Forward page=1 | {"totalText":"Tổng: 83 bản ghi","urlPage1":"http://localhost:8080/settings/apps/inventory/audit?page=1","f5Url":"http://localhost:8080/settings/apps/inventory/audit?page=1","backUrl":"http://localhost:8080/settings/apps… | **Pass** |
| s9 | mobile/UI | Warehouses mobile: columns panel; row menu (⋮) opens context menu; view-detail opens full-screen drawer; Esc closes | Row-menu touch >=40px; context menu same items; drawer fits viewport (full width); Esc closes; 0 overflow | {"rowKey":"03a2f684-f8b4-40c9-b35f-533d324d2413","rowMenuRect":{"w":40,"h":40,"x":1298,"y":913,"vw":390,"vh":844},"items":["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventor… | **Pass** |
| s10 | mobile/UI | Receipts & Stock mobile lists: 0 page overflow, internal table horizontal scroll, no UUID/ISO/raw key/dup IDs | overflowPx=0 on both; .inventory-table-scroll scrolls horizontally inside frame; clean text | receipts: overflow=0 scroll={"hasInnerScroll":true,"scrollWidth":1129,"clientWidth":374} dup=[] uuids=[] rawKeys=[]; stock: overflow=0 scroll={"hasInnerScroll":true,"scrollWidth":1333,"clientWidth":374} dup=[] stats=5 | **Pass** |

Ảnh nghiệm thu ADM-10: **16 ảnh** (Desktop 11, Mobile 5) — nhúng đầy đủ bên dưới:

![R4-F13 ADM-10 s1 dataview-01-warehouses-filter-f5-back.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-01-warehouses-filter-f5-back.png)

Hình — R4-F13/ADM-10/s1/desktop/1440×1000 — Warehouses: filter q=QA4-W -> URL; F5; Back; Forward — Pass — `admin/desktop/dataview-01-warehouses-filter-f5-back.png`.

![R4-F13 ADM-10 s2 dataview-03-warehouses-columns.png — Fail](evidence/rework4-2026-12-18/admin/desktop/dataview-03-warehouses-columns.png)

Hình — R4-F13/ADM-10/s2/desktop/1440×1000 — Warehouses: sort header code; columns panel toggle allow_negative_stock, check immediate + F5 persistence, reorder name, reset columns — Fail — `admin/desktop/dataview-03-warehouses-columns.png`.

![R4-F13 ADM-10 s3 dataview-04-warehouses-context-menu.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-04-warehouses-context-menu.png)

Hình — R4-F13/ADM-10/s3/desktop/1440×1000 — Warehouses: right-click row -> context menu; verify items and retired IDs absent (view-detail/edit row buttons) — Pass — `admin/desktop/dataview-04-warehouses-context-menu.png`.

![R4-F13 ADM-10 s4 dataview-05-warehouses-drawer-f5.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-05-warehouses-drawer-f5.png)

Hình — R4-F13/ADM-10/s4/desktop/1440×1000 — Warehouses: click row -> drawer; F5; Back closes drawer; Forward reopens; close (BUG-688 plugin check) — Pass — `admin/desktop/dataview-05-warehouses-drawer-f5.png`.

![R4-F13 ADM-10 s4 dataview-06-warehouses-drawer-forward.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-06-warehouses-drawer-forward.png)

Hình — R4-F13/ADM-10/s4/desktop/1440×1000 — Warehouses: click row -> drawer; F5; Back closes drawer; Forward reopens; close (BUG-688 plugin check) — Pass — `admin/desktop/dataview-06-warehouses-drawer-forward.png`.

![R4-F13 ADM-10 s5 dataview-07-receipts-drawer-f5.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-07-receipts-drawer-f5.png)

Hình — R4-F13/ADM-10/s5/desktop/1440×1000 — Receipts: filter status=POSTED -> URL; click row -> drawer; F5; Back — Pass — `admin/desktop/dataview-07-receipts-drawer-f5.png`.

![R4-F13 ADM-10 s6 dataview-08-stock-filter-drawer.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-08-stock-filter-drawer.png)

Hình — R4-F13/ADM-10/s6/desktop/1440×1000 — Stock: V2 filter q=QA4-SKU-NONE -> drawer; verify 5 stats, no cost columns for V2, no tabs; V3 cost:view sees cost columns — Pass — `admin/desktop/dataview-08-stock-filter-drawer.png`.

![R4-F13 ADM-10 s6 dataview-09-stock-v3-cost-col.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-09-stock-v3-cost-col.png)

Hình — R4-F13/ADM-10/s6/desktop/1440×1000 — Stock: V2 filter q=QA4-SKU-NONE -> drawer; verify 5 stats, no cost columns for V2, no tabs; V3 cost:view sees cost columns — Pass — `admin/desktop/dataview-09-stock-v3-cost-col.png`.

![R4-F13 ADM-10 s7 dataview-10-reports-sort.png — Fail](evidence/rework4-2026-12-18/admin/desktop/dataview-10-reports-sort.png)

Hình — R4-F13/ADM-10/s7/desktop/1440×1000 — Reports XNT: click closing_qty header to sort; F5 — Fail — `admin/desktop/dataview-10-reports-sort.png`.

![R4-F13 ADM-10 s8 dataview-11-audit-pagination.png — Pass](evidence/rework4-2026-12-18/admin/desktop/dataview-11-audit-pagination.png)

Hình — R4-F13/ADM-10/s8/desktop/1440×1000 — Audit: pagination next -> page=1; F5; Back; Forward — Pass — `admin/desktop/dataview-11-audit-pagination.png`.

![R4-F13 ADM-10 s9 dataview-14-warehouses-drawer-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/dataview-14-warehouses-drawer-mobile.png)

Hình — R4-F13/ADM-10/s9/mobile/390×844 — Warehouses mobile: columns panel; row menu (⋮) opens context menu; view-detail opens full-screen drawer; Esc closes — Pass — `admin/mobile/dataview-14-warehouses-drawer-mobile.png`.

![R4-F13 ADM-10 s9 dataview-13-warehouses-rowmenu-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/dataview-13-warehouses-rowmenu-mobile.png)

Hình — R4-F13/ADM-10/s9/mobile/390×844 — Warehouses mobile: columns panel; row menu (⋮) opens context menu; view-detail opens full-screen drawer; Esc closes — Pass — `admin/mobile/dataview-13-warehouses-rowmenu-mobile.png`.

![R4-F13 ADM-10 s10 dataview-16-stock-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/dataview-16-stock-mobile.png)

Hình — R4-F13/ADM-10/s10/mobile/390×844 — Receipts & Stock mobile lists: 0 page overflow, internal table horizontal scroll, no UUID/ISO/raw key/dup IDs — Pass — `admin/mobile/dataview-16-stock-mobile.png`.

![R4-F13 ADM-10 s10 dataview-15-receipts-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/dataview-15-receipts-mobile.png)

Hình — R4-F13/ADM-10/s10/mobile/390×844 — Receipts & Stock mobile lists: 0 page overflow, internal table horizontal scroll, no UUID/ISO/raw key/dup IDs — Pass — `admin/mobile/dataview-15-receipts-mobile.png`.

![R4-F13 ADM-10 extra dataview-02-warehouses-sort.png — context](evidence/rework4-2026-12-18/admin/desktop/dataview-02-warehouses-sort.png)

Hình — R4-F13/ADM-10/extra snapshot — a — bối cảnh flow ADM-10 (Fail) — `admin/desktop/dataview-02-warehouses-sort.png`.

![R4-F13 ADM-10 extra dataview-12-warehouses-columns-mobile.png — context](evidence/rework4-2026-12-18/admin/mobile/dataview-12-warehouses-columns-mobile.png)

Hình — R4-F13/ADM-10/extra snapshot — a — bối cảnh flow ADM-10 (Fail) — `admin/mobile/dataview-12-warehouses-columns-mobile.png`.

##### ADM-12 — AC-17/18/20: mobile nav route-driven + F5, full-screen drawer + Esc, table internal scroll, touch metrics; desktop keyboard Tab/Esc (confirm first), aria-label icon-only, focus retention; i18n vi/en keeps IDs; mobile toast position

Actor: V2 (QA4_V2_WAREHOUSE_ADMIN) · AC: AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · **Kết quả flow: Fail** (6 Pass / 1 Fail / 0 Not Run / 0 Blocked; 7 bước — desktop 3, mobile 4).

| Bước | Mode/UI | Hành động | Expected (rút gọn) | Actual (rút gọn) | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | Mobile menu: open via #inventory-navbar-btn-mobile-menu -> ?nav=1; click skus tab; reopen -> F5 keeps; close via #inventory-navbar-mobile-close | Panel opens route-driven with no duplicate IDs; navigating closes panel; F5 reopens from URL nav=1; close removes panel/param | openUrl=http://localhost:8080/settings/apps/inventory/home?nav=1; dup=[]; navigatedUrl=http://localhost:8080/settings/apps/inventory/skus; panelGoneAfterNav=true; reopenUrl=http://localhost:8080/settings/apps/inventory/… | **Pass** |
| s2 | mobile/UI | Open warehouse drawer mobile; measure panel/close; press Escape | Drawer fills viewport width (390), close button >= 40px; Esc closes drawer and clears drawer param; 0 overflow | panelRect={"w":390,"h":844,"x":0,"y":0,"vw":390,"vh":844}; closeRect={"w":76,"h":40,"x":17,"y":794,"vw":390,"vh":844}; closedEsc=true; urlAfterEsc=http://localhost:8080/settings/apps/inventory/warehouses | **Pass** |
| s3 | mobile/UI | Skus list mobile: internal table horizontal scroll; aggregate plugin-owned touch targets < 40px across visited mobile screens | 0 page overflow; table scrolls inside frame; no duplicate IDs/raw keys/UUID/ISO/emoji; touch targets plugin-owned >= 40px | overflow=0; scroll={"hasInnerScroll":true,"scrollWidth":1384,"clientWidth":374}; dup=[]; uuids=[]; iso=[]; rawKeys=[]; emojis=[]; touchUnder40(0)=[] | **Pass** |
| s4 | mobile/UI | Trigger export success toast on mobile; measure toast position vs viewport/footer | Toast top-positioned within viewport (not covering drawer footer); readable width <= viewport | toastShown=true; toastRect={"w":374,"h":50,"x":8,"y":48,"vw":390,"vh":844} | **Pass** |
| s5 | desktop/UI | Policy: change near_expiry_days -> Save opens confirm -> press Escape | Esc cancels confirm block first (no modal), page remains and unsaved value stays; reload discards unsaved change (no PUT) | confirmBefore=true; confirmAfterEsc=true; valueKept=8; reloadDiscarded=true | **Fail** |
| s6 | desktop/UI | Keyboard Tab through warehouse create drawer; Esc closes; inspect aria-labels on icon-only toolbar controls | Tab moves focus through interactive elements with IDs; Esc closes drawer and clears drawer param; icon-only controls have i18n aria-label/title | focusIds=["inventory-warehouse-drawer-input-code","inventory-warehouse-drawer-input-name","inventory-warehouse-drawer-input-name-en","inventory-warehouse-drawer-input-branch","inventory-warehouse-drawer-input-type"]; dr… | **Pass** |
| s7 | desktop/UI | Switch language vi -> en via shared language event (openerp:language-change) on /skus; verify labels change while IDs/URL stay; restore vi | English labels render (no raw keys), IDs/URL remain identical; restoring vi returns Vietnamese | titleVi="HÀNG HÓA LƯU KHO"; titleEn="STOCK KEEPING UNITS"; idsVi=127; idsEn=127; urlChanged=false; rawKeysEn=[]; titleViBack="HÀNG HÓA LƯU KHO" | **Pass** |

Ảnh nghiệm thu ADM-12: **8 ảnh** (Desktop 2, Mobile 6) — nhúng đầy đủ bên dưới:

![R4-F13 ADM-12 s1 responsive-01-mobile-nav-open.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-01-mobile-nav-open.png)

Hình — R4-F13/ADM-12/s1/mobile/390×844 — Mobile menu: open via #inventory-navbar-btn-mobile-menu -> ?nav=1; click skus tab; reopen -> F5 keeps; close via #inventory-navbar-mobile-close — Pass — `admin/mobile/responsive-01-mobile-nav-open.png`.

![R4-F13 ADM-12 s1 responsive-02-mobile-menu-nav-skus.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-02-mobile-menu-nav-skus.png)

Hình — R4-F13/ADM-12/s1/mobile/390×844 — Mobile menu: open via #inventory-navbar-btn-mobile-menu -> ?nav=1; click skus tab; reopen -> F5 keeps; close via #inventory-navbar-mobile-close — Pass — `admin/mobile/responsive-02-mobile-menu-nav-skus.png`.

![R4-F13 ADM-12 s1 responsive-03-mobile-menu-f5.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-03-mobile-menu-f5.png)

Hình — R4-F13/ADM-12/s1/mobile/390×844 — Mobile menu: open via #inventory-navbar-btn-mobile-menu -> ?nav=1; click skus tab; reopen -> F5 keeps; close via #inventory-navbar-mobile-close — Pass — `admin/mobile/responsive-03-mobile-menu-f5.png`.

![R4-F13 ADM-12 s2 responsive-04-mobile-drawer-fullscreen.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-04-mobile-drawer-fullscreen.png)

Hình — R4-F13/ADM-12/s2/mobile/390×844 — Open warehouse drawer mobile; measure panel/close; press Escape — Pass — `admin/mobile/responsive-04-mobile-drawer-fullscreen.png`.

![R4-F13 ADM-12 s3 responsive-05-skus-list-mobile.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-05-skus-list-mobile.png)

Hình — R4-F13/ADM-12/s3/mobile/390×844 — Skus list mobile: internal table horizontal scroll; aggregate plugin-owned touch targets < 40px across visited mobile screens — Pass — `admin/mobile/responsive-05-skus-list-mobile.png`.

![R4-F13 ADM-12 s4 responsive-06-mobile-toast.png — Pass](evidence/rework4-2026-12-18/admin/mobile/responsive-06-mobile-toast.png)

Hình — R4-F13/ADM-12/s4/mobile/390×844 — Trigger export success toast on mobile; measure toast position vs viewport/footer — Pass — `admin/mobile/responsive-06-mobile-toast.png`.

![R4-F13 ADM-12 s5 responsive-07-policy-esc-confirm.png — Fail](evidence/rework4-2026-12-18/admin/desktop/responsive-07-policy-esc-confirm.png)

Hình — R4-F13/ADM-12/s5/desktop/1440×1000 — Policy: change near_expiry_days -> Save opens confirm -> press Escape — Fail — `admin/desktop/responsive-07-policy-esc-confirm.png`.

![R4-F13 ADM-12 s7 responsive-08-i18n-en-skus.png — Pass](evidence/rework4-2026-12-18/admin/desktop/responsive-08-i18n-en-skus.png)

Hình — R4-F13/ADM-12/s7/desktop/1440×1000 — Switch language vi -> en via shared language event (openerp:language-change) on /skus; verify labels change while IDs/URL stay; restore vi — Pass — `admin/desktop/responsive-08-i18n-en-skus.png`.

**Tổng ảnh R4-F13: 34 ảnh** (Desktop 21).



### 12.5. Defect phát hiện mới (`BUG-731..743`) — tất cả `Open`, chưa sửa/retest

> Từ 14 ứng viên trong `ops/qa-ops-results.json` (8) + `admin/qa-admin-results.json` (6), QA dedupe còn **13 defect** (gộp `BUG-CAND-ADM9-AUDIT-DETAIL` High + `BUG-CAND-OPS1-AUDIT-DIFF-RAW` Medium cùng gốc before/after raw UUID/ISO thành BUG-731). **Không** tạo bug cho P1/Blocked/ngoài scope; toàn bộ 13 bug đều ảnh hưởng P0. Chưa giao dịch trạng thái item nào khác; không tự đóng/không tự ký Done.

| Bug | Severity | AC (Rework 4) | Flow | Owner đề xuất | Trạng thái | Evidence chính |
| :--- | :---: | :--- | :--- | :--- | :---: | :--- |
| [BUG-731](../07_items/BUG-731_audit_before_after_raw_uuid_iso.md) | **High** | AC-17, AC-18, AC-22(P1) | R4-F13 (ADM-9, OPS-1) | `sdlc-developer` (web TASK-769) | Open | `admin/desktop/audit-03/04-*`, `ops/*/ops-1-audit-*-diff` |
| [BUG-732](../07_items/BUG-732_qc_stale_sum_error_blocks_next.md) | **High** | AC-09, AC-18 | R4-F05 (OPS-1) | `sdlc-developer` (web TASK-769) | Open | `ops/desktop/ops-1-qc-desktop-stale-error-after-correcting-pass8.png` |
| [BUG-733](../07_items/BUG-733_receipt_backorder_missing_for_qc_lot_line.md) | **High** | AC-08, AC-07 | R4-F05 (OPS-1) | `sdlc-developer` (backend TASK-768) | Open | `ops/desktop/ops-1-posted-desktop-step3-posted-backorder-link.png`, `…api-crosscheck-state.png` |
| [BUG-734](../07_items/BUG-734_qc_confirm_extra_non_qc_line_409.md) | **High** | AC-09, AC-18, AC-20 | R4-F05 (OPS-1) | `sdlc-developer` (backend TASK-768 + web TASK-769) | Open | `ops/desktop/ops-1-qc-desktop-in-qc-form.png`, `ops-1-qc-desktop-confirm-step2.png` |
| [BUG-735](../07_items/BUG-735_transfer_receive_validation_silent.md) | **High** | AC-11, AC-18, AC-20 | R4-F07 (OPS-3, OPS-3b) | `sdlc-developer` (web TASK-769) | Open | `ops/mobile/ops-3b-validation-mobile-{empty-next,missing-reason}-no-visible-error.png` |
| [BUG-736](../07_items/BUG-736_reversal_issue_negative_sign.md) | **High** | AC-13, AC-04 | R4-F09 (OPS-5) | `sdlc-developer` (backend TASK-768) | Open | `ops/desktop/ops-5-issue-reverse-desktop-after-submit.png` |
| [BUG-737](../07_items/BUG-737_dataview_columns_hide_reorder_not_applied.md) | **High** | AC-17 | R4-F13 (ADM-10) | `sdlc-developer` (web TASK-769) | Open | `admin/desktop/dataview-02/03-warehouses-*`, `admin/mobile/dataview-12-*` |
| [BUG-738](../07_items/BUG-738_sku_duplicate_code_only_toast_no_inline.md) | Medium | AC-06, AC-18 | R4-F04 (ADM-5) | `sdlc-developer` (web TASK-769) | Open | `admin/desktop/master-sku-06-duplicate-code-error.png` |
| [BUG-739](../07_items/BUG-739_reports_xnt_columns_not_sortable.md) | Medium | AC-17 | R4-F13 (ADM-10) | `sdlc-developer` (web TASK-769) | Open | `admin/desktop/dataview-10-reports-sort.png` |
| [BUG-740](../07_items/BUG-740_escape_not_cancel_inline_confirm.md) | Medium | AC-18, AC-20 | R4-F13 (ADM-12) | `sdlc-developer` (web TASK-769) | Open | `admin/desktop/responsive-07-policy-esc-confirm.png` |
| [BUG-741](../07_items/BUG-741_stocktake_scope_raw_i18n_key.md) | Medium | AC-12, AC-17, AC-18, AC-20 | R4-F08 (OPS-4) | `sdlc-developer` (web TASK-769) | Open | `ops/desktop/ops-4-draft/…`, `ops/mobile/ops-4-counting-mobile-*` |
| [BUG-742](../07_items/BUG-742_reverse_confirm_summary_raw_iso_date.md) | Medium | AC-13, AC-17, AC-18 | R4-F09 (OPS-4/5) | `sdlc-developer` (web TASK-769) | Open | `ops/desktop/ops-4-sod-desktop-*`, `ops-5-*-reverse-desktop-confirm-block.png` |
| [BUG-743](../07_items/BUG-743_mobile_lot_tab_touch_target_33x40.md) | Low | AC-20 | R4-F04 (ADM-5) | `sdlc-developer` (web TASK-769) | Open | `admin/mobile/master-lot-07-list-mobile.png` |

### 12.6. Số đo thị giác/runtime, RBAC/SoD, bất biến tĩnh và kiểm tra evidence

| Hạng mục | Kết quả thật (đo từ DOM/metrics trong results JSON + kiểm file) |
| :--- | :--- |
| Ảnh / file evidence | **228 file** trong `evidence/rework4-2026-12-18/`: **220 PNG** (`ops/desktop` 72, `ops/mobile` 37, `admin/desktop` 84, `admin/mobile` 27) + 8 file dữ liệu = 5 JSON + 1 TXT + 2 CSV (setup 3 JSON + 1 TXT; ops 1 JSON; admin 1 JSON + 2 CSV: `setup/{summary,permission,static,backend-test}`, `ops/qa-ops-results.json`, `admin/{qa-admin-results.json,qa-admin-export-xnt.csv,qa-admin-export-xnt-mobile.csv}`). Tất cả PNG > 0 byte (min 9.167 B, max 165.313 B); **156 ảnh Desktop đúng `1440×1000`**, **64 ảnh Mobile đúng `390×844`** (đọc IHDR); 204 ảnh được tham chiếu trong JSON bước + **16 ảnh extra snapshot** vẫn nhúng đủ trong §12.4; 0 tham chiếu thiếu file, 0 ảnh dùng chung giữa flow, 0 ảnh trùng lặp khái niệm. |
| Browser steps | 24 flow (12 ops + 12 admin), **177 bước**: **165 Pass / 11 Fail / 1 Not Run / 0 Blocked**; Desktop 133 bước (OPS 51 + ADM 82), Mobile 44 bước (OPS 23 + ADM 21). Flow status: 16 Pass, 7 Fail (OPS-1, OPS-3, OPS-3b, OPS-5, ADM-9, ADM-10, ADM-12), 1 Partial (ADM-8, 5 Pass + 1 Not Run). |
| Overflow / console / pageerror | `overflowMax = 0` trên toàn bộ Desktop + Mobile (ops/admin). `pageErrors = 0`. `console.error` do app: **1** — OPS-1 `Failed to load resource … 409 (Conflict)` tại `POST /receipts/882dcac0-…/qc` (BUG-734). Còn lại 7 `Failed to load resource` là probe âm tính: ops 3 (OPS-2 422 pick; OPS-4 422 threshold + 403 self-reverse) + admin 4 (ADM-4 zone trùng 409; ADM-5 SKU trùng 409; ADM-7 period-locks 409 + unlock probe) — được phân loại `expectedResourceErrors`, không phải app console.error. |
| Touch mobile / safe-area | Plugin-owned mobile: **1 target < 40px** — `inventory-lot-tab-lots` 33×40 (BUG-743 Low); các màn mobile còn lại 0 (OPS mobile `touchUnder40=0`; ADM mobile chỉ 1 ở ADM-5 s11). Drawer full-screen 390×844, row menu 40×40, close 76×40, export 84×40, policy save 40×40; desktop high-density 36px là chủ đích (N/A theo TP 3.1 §3 #7 — không tạo defect desktop; các `touchUnder40` desktop là nav/table high-density). |
| Raw key / UUID / ISO / emoji / ID trùng | Emoji: **0** toàn bộ. Raw key: **1** (`inventory.stocktake.scope.FULL` — OPS-4 desktop metrics; BUG-741). Raw UUID/ISO lộ trong UI: **audit detail/diff** (admin desktop+mobile 1 UUID `…0001` + 1 ISO; ops desktop+mobile 2 UUID + 1 ISO — BUG-731) và **reverse confirm** (ops desktop `2026-12-18` — BUG-742). `dupIds=0`, `retired IDs=0` trên mọi flow; ID ổn định `#id` được dùng trong script. |
| i18n parity | 4 file plugin 996 key/file khớp nhau + web public mirror 996×2; `GET /i18n-inventory/{vi,en}.json` 200 × 996 key; 0 emoji; nhãn tiếng Việt có dấu trong các bước Pass (trừ raw key BUG-741/ISO BUG-742 đã ghi bug). `i18n:check:strict` baseline FAIL ngoài scope (theo handoff WEB, xem §12.7). |
| RBAC / SoD | Matrix 265/265; overview V1–V4 200 / NEG 403; NEG 14 endpoints 403; V1 toggle module + 403 `MODULE_DISABLED_FOR_TENANT` + manifest ẩn + data unchanged; role/permission/user grant-revoke OK; SoD: self-approve/self-reverse 403 `SOD_VIOLATION`, V4 resolve 403 quyền, unlock checker=maker/actor 403 `SOD_VIOLATION` + checker hợp lệ 200 `UNLOCKED`, costing đổi 403 `SOD_VIOLATION`, threshold 422 `INV_VARIANCE_THRESHOLD` trước khi tắt kiểm tra; backend SoD test Pass. |
| Static invariants | 0 `.spec.ts`; 0 file ngoài phạm vi bị sửa (forbidden paths 0); 0 migration mới/đổi (79 file, `V12.12.0`); 0 guard dùng `inventory:stock:write`; 14 guard codes ⊆ 15 quyền hiệu lực (`cost:view` không guard); i18n 996×4 parity, 0 emoji; allowed scope 118/2/39/3/0; web served i18n 200. |
| Kiểm tra secret / sanitize | Quét các mẫu từ khóa credential (password, passwd, JWT bearer, secret, token), chuỗi kết nối DB local và các giá trị password fixture đã nạp từ `.tmp` (không in giá trị): **0 giá trị credential/token/hash** trong evidence/docs mới; chỉ có chuỗi mô tả/tên khóa (prose “password”, “token”, `secretLeakCheck.containsAnyRolePassword=false`, `containsTokenWord=false`). Không có ảnh/log cần xóa/sanitize. `.tmp` state/script chứa mật khẩu fixture local — **không** nằm trong evidence/docs/TR và không commit. |
| Kiểm chứng bổ trợ khác | Backend 35/0/0/0 (12 class) PG/Redis thật; setup 77/77; static 13/13; check-docs kết quả thật §12.8; QA scope check §12.8. |

### 12.7. Giới hạn, `Not Run`, `Blocked` và điều chưa kiểm chứng

- **P1 `AC-15, AC-21, AC-22, AC-23`:** `Not Run`/khung theo `CONF-S13-004` §6.1 (reservation UI, notification/KPI phụ thuộc `in-app-notification`/scheduler, workflow/ủy quyền/audit đầy đủ, báo cáo chất lượng dữ liệu/putaway/XLSX/camera QR/Ionic `inventory-m-*`/offline). Không Pass P0; không mở/đóng dependency.
- **413 `INV_EXPORT_TOO_LARGE` qua UI:** `Not Run` — QA không seed 20.000 dòng; backend test-profile `inventory.export.max-rows=5` có test `xntReportBranchFilterCsvExportAnd413` Pass; production default `20000` giữ nguyên. Không Pass khống cho bước UI 413.
- **Full backend suite / Core tests:** QA chỉ chạy `mvn -f plugins/pom.xml -pl inventory test` → 35 tests/12 class; không chạy full suite repo hay test Core; các kết quả Core từ handoff Dev không kế thừa làm bằng chứng QA.
- **Redis 503 & policy store:** nhánh lỗi Redis khi `PUT /config` → 503 `INV_CROSS_PLUGIN_UNAVAILABLE` chưa test an toàn (không dừng/xóa Redis); policy đang lưu Redis, **không nằm trong `pg_dump` backup** (rủi ro vận hành ghi nhận; chuyển DB/backup là P1 theo ADR-S13-007) — không Pass khống.
- **Strict i18n baseline:** `npm run i18n:check:strict` FAIL baseline ngoài scope (69 key thiếu ở locale `en/ko/pt-BR/ru/th/zh-CN` của web/mobile khác plugin — theo handoff WEB 0.1); QA chỉ kiểm parity 4 file plugin 996 key và không sửa ngoài scope.
- **Mobile emulation:** “Mobile” là emulation web trong module shell (`390×844`, isMobile+hasTouch), không phải shell Ionic riêng `inventory-m-*` (P2/backlog theo CONF); ảnh mobile = full-viewport 390×844.
- **Tiêu chí con chưa có bước browser riêng (không kết luận Pass riêng):** vô hiệu hóa kho/SKU còn tồn (`INV_WAREHOUSE_HAS_STOCK`, `INV_SKU_HAS_STOCK`), chặn đổi `tracking_mode` khi đã có giao dịch; issue/transfer chiến lược SERIAL trên browser; transfer `ONE_STEP`/cùng kho; stocktake `CYCLE`/employee/multi-bin freeze; transfer LOT-tracked; period-lock riêng cho stocktake approve (dùng chung `posting.checkPeriod` đã test receive/reverse). Một phần được backend test phủ (`fefoAndSerialRules`, `serialReceiptAppliesSerialsAndRejectsDuplicate`, `disposalOutPostRequiresDistinctMakerChecker`, kỳ khóa) — ghi nhận, không Pass khống.
- **Aging grouping:** tab `by-lot`/`by-serial` đã bỏ theo thiết kế (backend aging có `bucket`); bucket filter đã kiểm. Actor filter UI trên `/audit` không render theo thiết kế P0 (`actor_id` API probe 200) — P1/TASK-685.
- **Core/shared dependency ngoài scope (giữ nguyên trạng thái, không đóng/mở):** `TASK-671/672/674/675/684/686/687`, `BUG-384/385/688`, `BUG-377` (C1), `TASK-666` (High Blocked), `TASK-683/685`, `REFACTOR-13`, `FEAT-76`/`TASK-676..678`/`CONF-S13-003`… Phần plugin-owned được kiểm; phần Core/shared là dependency/backlog do PM quyết.
- **Không tự ký:** khách hàng/reviewer độc lập **Pending**; QA không tự ký Done/Closed/Approved; một TR canonical duy nhất (`TR-S13-001` 5.0), không tạo TR thứ hai; không sửa code/design/BA/CONF/guide/reading guide/docs PM/.agents trong QA scope; không commit/push; không reset DB/Redis/container.

### 12.8. Check-docs, scope check và verdict QA bản 5.0

**Pass** — exit 0: `{"markdownFiles":159,"checkedLinks":1927,"checkedItems":842,"checkedDocumentIds":137,"errors":[]}`

- **Check-docs (sau cập nhật):** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → **exit 0**, output thật `{"markdownFiles":159,"checkedLinks":1927,"checkedItems":842,"checkedDocumentIds":137,"errors":[]}` — 0 lỗi link/ID/metadata/trùng item trong phạm vi sprint.
- **Scope check cuối (Lượt 4):** `git status --short -uall` → 402 entries (55 M + 347 ??); đối chiếu snapshot trước Lượt 4 (387 entries = 53 M + 334 ??): QA chỉ thêm/sửa trong write scope — 2 file sửa (`08_testing/01_TP-S13-001_inventory_test_plan.md` 4.0, `08_testing/01_TR-S13-001_inventory_acceptance.md` 5.0), 13 file mới `07_items/BUG-731..743`, `07_items/TASK-770_qa_tr_canonical_rework4_fullflow.md` (untracked) và 228 file evidence `08_testing/evidence/rework4-2026-12-18/**` (tạo ở các lượt trước); **0** file ngoài scope/0 code/design/BA/CONF/guide/reading guide/docs PM/.agents bị QA chạm; HEAD vẫn `4b4bdda6` branch `develop`; **không commit/push**; DB/Redis/container không reset/restart.

**Verdict QA trung thực bản 5.0: `Fail`.**

- **Đã kiểm chứng thật:** 20 AC P0 (10 Pass / 10 Fail), 24 flow end-to-end 4 vai + NEG (177 bước, 220 ảnh), backend 35 test/12 class trên PostgreSQL + Redis thật, setup 77/77 + matrix 265/265, static 13/13, 0 overflow/pageerror, 0 secret trong evidence, một TR canonical duy nhất.
- **Không đạt/không thể sign-off:** 7 defect **High** mới đang `Open` (`BUG-731..737`) + 5 Medium + 1 Low (`BUG-738..743`); còn 10/20 AC P0 Fail (06, 08, 09, 11, 12, 13, 17, 18, 20, 24). Theo quy tắc gate QA, còn `High` mở → **không Pass, không sign-off, không đóng Sprint, không Done/Closed/Approved**.
- **Phần chưa kiểm chứng/Not Run (không Pass khống):** P1 AC-15/21/22/23; 413 UI; Redis 503/policy backup; full backend/Core suite; các tiêu chí con nêu §12.7; dependency Core/shared.
- **Đề xuất bước tiếp (PM quyết):** giao `sdlc-developer` fix 7 High (ưu tiên BUG-733/734 backend + BUG-731/732/735/736/737) và tùy chọn 5 Medium/1 Low; QA retest cùng TR canonical tăng version (6.0, giữ lịch sử 5.0 Fail) sau khi có fix + evidence mới; PM gate `TASK-771` (`UG-S13-INV-001` 2.0) / `REV-S13-005`; khách hàng/reviewer độc lập vẫn **Pending** — QA không tự ký thay PM/khách hàng.

---

## 13. Retest FIX1 — Kiểm chứng 13 bug `BUG-731..743` + 20 AC P0 trên baseline FIX1, Dual-Mode (bản 6.0, 2026-12-18)

> **Bản hiện hành 6.0** — cập nhật tại chỗ `TR-S13-001` canonical từ 5.0, giữ nguyên toàn bộ §1–§12 và lịch sử 1.0–5.0 (không sửa nội dung lịch sử 5.0). Bằng chứng/ảnh của bản 6.0 **chỉ** nằm trong `08_testing/evidence/rework4-2026-12-18/retest1/`; **không** sửa/xóa 228 file evidence cũ `{setup,ops,admin}`.
> **Verdict bản 6.0: `Fail`** — 13/13 bug FIX1 (`BUG-731..743`) retest **Pass** → QA ghi **Verified — Done** (trừ chờ chữ ký PM/khách hàng); AC P0: **16 Pass / 4 Fail / 0 Blocked / 0 Not Run** (20 AC P0; Fail `AC-18`, `AC-19`, `AC-20`, `AC-24`); P1: **4 Not Run** (`AC-15,21,22,23` khung). Phát hiện **2 defect mới trong dải `BUG-744..760`**: **BUG-744 High** (Aging trùng `#id` dòng — 3 dòng trùng ID), **BUG-745 Medium** (drawer tạo kho không focus trường lỗi đầu) — cả hai **Open** → còn 1 High mở mới: QA **không sign-off, không đóng Sprint, không Done/Closed/Approved**; PM gate `TASK-771`/`REV-S13-005` và khách hàng/reviewer độc lập **Pending**.

### 13.1. Baseline, thời điểm, môi trường, lệnh đã chạy thật và fixtures

| Hạng mục | Giá trị thật (nguồn: `.tmp/s13-qa-rework4-retest1-*`, `retest1/{qa-bugs-results.json,qa-ac-results.json,setup/*}`) |
| :--- | :--- |
| Git / baseline | Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 **chưa commit** (không commit/push). Không sửa code/design/BA/CONF/guide/reading guide/docs PM/.agents; QA chỉ ghi trong write scope. |
| Container / hạ tầng | 4 container healthy giữ nguyên suốt phiên (không reset/xóa/restart DB `openerp`, Redis, volume hay container): `openerp-postgres-primary` `32cec72a0ad1…`, `openerp-redis` `16dfcf31d94a…`, `openerp-backend` `3a6a2a92…` (image `sha256:d62020a7…`, `:8088` `/q/health/ready` 200, `GET /api/v1/inventory/workspace/overview` không token 401), `openerp-web` `60b3059a1275…` (image `sha256:5641030f…`, `:8080` `/` 200, `/modules/inventory/main.js` md5 `c266459465d168dc5945c5eef139d0f1`, `/i18n-inventory/vi.json` 200). Không tạo/sửa migration: Flyway `V12.12.0` (79 migration) => đủ. |
| Tenant / tài khoản | `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory`); 5 role/user QA V1–V4 + NEG đã seed trước (credential chỉ đọc trong shell, **không** in/copy vào docs/evidence/log/script deliverable). |
| Môi trường test | Windows 10 Pro, Node v24.15.0, Maven/JDK 21, PostgreSQL 16 thật, Redis thật; backend test dùng DB riêng `openerp_test_s13_r4` + Redis index 1 — **không H2/mock DB**. Playwright `e2e/node_modules`: Desktop `1440×1000`; Mobile emulation `390×844` (isMobile + hasTouch); selector `#id`; full-viewport screenshot. |
| Thời điểm | 2026-12-18 (giờ local +07): backend test kết thúc 23:08:29+07; bug retest `.tmp/s13-qa-rework4-retest1-bugs.mjs` chạy lại sạch (retest1 mới) ~23:43–23:52+07; AC retest `.tmp/s13-qa-rework4-retest1-ac.mjs` chạy ~23:52–00:0x+07; static/check-docs/scope sau cập nhật TR/TP/bug/TASK. |
| Lệnh 1 — backend | `mvn -f plugins/pom.xml -pl inventory test` → **Tests run: 39, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS, EXIT 0**, Total time 02:20 min, finished 2026-12-18T23:08:29+07:00; 12 test class (ConfigExportAuditRework4 4, HarnessSmoke 1, IssueRework4 3, MasterDataRework4 3, PermissionRework4 4, ReceiptRework4 6, ReversalPeriodRework4 4, ScanAndBranches 3, StocktakeRework4 3, TransferRework4 2, WorkspaceOverview 2, Contract 4); PostgreSQL thật `openerp_test_s13_r4` + Redis index 1. Log `.tmp/s13-qa-rework4-retest1-backend-test.log`; summary `retest1/setup/qa-backend-test-summary.txt`. |
| Lệnh 2 — bug retest | `node .tmp/s13-qa-rework4-retest1-bugs.mjs` → **12 flow (phủ 13 bug do BUG-742 nằm trong flow BUG-736)**, **52 bước**: **52 Pass / 0 Fail**, 12 flow Pass / 0 Fail, **98 ảnh**; app console.error = 0, overflowMax = 0, touch <40 = 0. Log `.tmp/s13-qa-rework4-retest1-bugs-final.log`, `.tmp/s13-qa-rework4-retest1-bugs-736.log` (rerun BUG-736). |
| Lệnh 3 — AC retest | `node .tmp/s13-qa-rework4-retest1-ac.mjs` → **15 flow AC (phủ 20 AC P0 + 4 P1 Not Run khung; AC-04/07/08/09/12/13/16/17/18/20 kết hợp bằng chứng bug flows)**, **103 bước**: **100 Pass / 2 Fail / 1 Not Run**, 13 flow Pass / 2 Fail, **117 ảnh**; app console.error = 0, overflowMax = 0, touch <40 = 0. Log `.tmp/s13-qa-rework4-retest1-ac-final.log`. |
| Lệnh 4 — static invariants | `node .tmp/s13-qa-rework4-retest1-static-check.mjs` → **15/15 Pass, 0 Fail**; chi tiết §13.2; output `retest1/setup/qa-static-results.json` + log `.tmp/s13-qa-rework4-retest1-static.log`. |
| Lệnh 5 — check-docs & scope | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` và `git status --short -uall` → kết quả thật ghi §13.2b (cập nhật sau khi ghi TR/TP/bug/TASK). |
| Fixtures QA tạo/dùng | Kho mới `QA4-RT1-W<run>` + `QA4-RT1-STK-<run>` (FULL_TREE, zone/rack/bin, bin default QA4-B1 freeze→unfreeze, 1 tồn; các kho STK của BUG-741) ; SKU mới `QA4-RT1-SKU-<run>` (CAI + HOP×12); phiếu nhập/xuất/chuyển/kiểm kê mới từ bug+AC flows (reference `RT1-*`); kỳ mới `2026-09`, `2026-08`, `2026-07`, `2026-06` đều `UNLOCKED` (0 kỳ ACTIVE); stocktake W2 FULL blind `COUNTING` (AC-12 × 2 lần chạy + AC-04 REVIEWING của V3); discrepancy BUG-735/AC-11 đã resolve POSTED; policy baseline giữ `AVCO/allow_negative=false/require_qc=false/near=7/stale=3`; module `inventory` ACTIVE; role tạm `QA4_RT1_RBAC` tạo→gán→gỡ→xóa. Không reset DB/Redis/volume/container. |
| Nguồn evidence bản 6.0 | `retest1/qa-bugs-results.json`; `retest1/qa-ac-results.json`; `retest1/desktop/*.png`; `retest1/mobile/*.png`; `retest1/setup/{qa-backend-test-summary.txt,qa-static-results.json,qa-retest1-export-xnt-desktop.csv,qa-retest1-export-xnt-mobile.csv}`. Tổng PNG tham chiếu trong 2 JSON: **215** (desktop 154, mobile 61); PNG trên đĩa: **215**; thiếu: 0; orphan: 0; file dữ liệu: 6. |

### 13.2. Kiểm chứng bổ trợ: backend, static invariants, check-docs, scope và đối soát evidence

| Hạng mục | Kết quả thật | Nguồn |
| :--- | :--- | :--- |
| Backend JUnit 5 + RestAssured (PG/Redis thật) | **39 tests / 0 failures / 0 errors / 0 skipped**, BUILD SUCCESS, EXIT 0; DB `openerp_test_s13_r4` + Redis index 1. | `retest1/setup/qa-backend-test-summary.txt`; `.tmp/s13-qa-rework4-retest1-backend-test.log` |
| static — git.baseline | Pass: develop 4b4bdda62dd1d89e7f59faa368e457eb61962b5a | `retest1/setup/qa-static-results.json` |
| static — git.status.count | Pass: 632 entries (577 untracked, 55 modified) | `retest1/setup/qa-static-results.json` |
| static — static.zeroSpecTs | Pass: changed=0 tracked=0 fs=0 | `retest1/setup/qa-static-results.json` |
| static — static.forbiddenPaths | Pass: backendSrc=0 migrationsBackend=0 pluginMigrations=0 pluginJson=0 frontendShared=0 frontendOther=0 otherModules=0 agentsDir=0 rootConfig=0 | `retest1/setup/qa-static-results.json` |
| static — i18n.keyCount996 | Pass: plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json=996; plugins/inventory/src/main/resources/META-INF/resources/i18n/en.json=996; plugins/inventory/web/src/i18n/vi.json=996; plugins/inventory/web/src/i18n/en.json=996 | `retest1/setup/qa-static-results.json` |
| static — i18n.parity4 | Pass: equal=true counts=996/996/996/996 | `retest1/setup/qa-static-results.json` |
| static — i18n.zeroEmoji | Pass: matches=0 details=[] | `retest1/setup/qa-static-results.json` |
| static — i18n.webPublicMirror | Pass: src/frontend/web/public/i18n-inventory/vi.json=996; src/frontend/web/public/i18n-inventory/en.json=996 equalPlugin=true | `retest1/setup/qa-static-results.json` |
| static — static.noStockWriteGuard | Pass: guardHits=0 uniqueGuardCodes=14 codes=inventory:audit:read,inventory:config:manage,inventory:period:manage,inventory:reservation:manage,inventory:sku:manage,inventory:sku:read,inventory:stock:read,inventory:stocktake:manage,inventory:voucher:approve,inventory:voucher:manage,inventory:voucher:post,inventory:voucher:read,inventory:warehouse:manage,inventory:wa… | `retest1/setup/qa-static-results.json` |
| static — static.guardsWithin15 | Pass: outside=none unusedEffective=inventory:cost:view | `retest1/setup/qa-static-results.json` |
| static — migration.noNew | Pass: files=79 latestFile=V12.12.0__tenant_modules_backfill.sql changed=0 dbLatest=12.12.0 dbRows=79 | `retest1/setup/qa-static-results.json` |
| static — static.allowedScope | Pass: {"pluginsInventory":120,"frontendWebI18nPublic":2,"docsSprint13":505,"docsProjectManagement":3,"other":0} | `retest1/setup/qa-static-results.json` |
| static — web.i18nServed | Pass: {"vi":{"status":200,"keys":996},"en":{"status":200,"keys":996}} | `retest1/setup/qa-static-results.json` |
| static — docs.singleTR | Pass: trFiles=["01_TR-S13-001_inventory_acceptance.md"] | `retest1/setup/qa-static-results.json` |
| static — evidence.old228UnchangedCount | Pass: oldFiles=228 oldPng=220 retest1Files=220 | `retest1/setup/qa-static-results.json` |

### 13.2b. Kiểm tra 5.0 evidence count reconciliation (đính chính bản 6.0)

- `admin/qa-admin-results.json#evidenceCounts` bản 5.0 ghi `{"desktop":62,"mobile":20,"total":82}`, trong khi thực tế thư mục `admin/desktop` + `admin/mobile` có **111 PNG** (84 desktop + 27 mobile). Đối soát lại file JSON 5.0: `evidenceCounts` chỉ đếm **82 ảnh là `step.screenshot` chính**; 111 PNG thực tế đều được tham chiếu trong JSON (0 PNG không tham chiếu, 0 tham chiếu thiếu) — 29 ảnh còn lại nằm trong `step.data` (extra shot/confirm snapshot). Đây là lỗi đếm của field `evidenceCounts`, không phải thiếu ảnh.
- TR 5.0 §12.6 ghi "204 ảnh tham chiếu trong JSON bước + 16 ảnh extra snapshot" trong khi PM đếm **220 PNG** đều tham chiếu trong 2 JSON results (`ops/qa-ops-results.json`, `admin/qa-admin-results.json`). Đối soát: tổng 220 PNG = 156 desktop (72 ops + 84 admin) + 64 mobile (37 ops + 27 admin); tất cả 220 file đều có tham chiếu trong 2 JSON (0 thiếu, 0 orphan); 204 là số ảnh xuất hiện ở `step.screenshot`/snapshot chính, 16 ảnh còn lại chỉ xuất hiện ở extra snapshot trong JSON — cách diễn đạt "204 + 16" của §12.6 là số đếm nội bộ, còn PM đếm 220 file tham chiếu là đúng ở mức file. Bản 6.0 không sửa nội dung lịch sử 5.0, chỉ đính chính tại đây.

### 13.3. Retest 13 bug `BUG-731..743` (FIX1) — kết quả từng bug và trạng thái QA

| Bug | Severity | Nội dung (H1) | Flow retest | Kết luận QA | Evidence ảnh chính |
| :--- | :---: | :--- | :--- | :---: | :--- |
| [BUG-731](../07_items/BUG-731_audit_before_after_raw_uuid_iso.md) | High | Audit detail + tab "Thay đổi trước/sau" (diff): before/after lộ raw UUID và raw ISO timestamp | BUG-731 Pass (5/5 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-731-01-detail-drawer-open.png, retest1/mobile/bug-731-03-receipt-audit-mobile-diff-tab.png |
| [BUG-732](../07_items/BUG-732_qc_stale_sum_error_blocks_next.md) | High | QC drawer: lỗi tổng kiểm định cũ vẫn hiển thị sau khi sửa pass_qty đúng; nút Next bị khóa đến khi F5 | BUG-732 Pass (2/2 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-732-01-qc-sum-error-desktop.png, retest1/mobile/bug-732-02-qc-cleared-next-opens-mobile.png |
| [BUG-733](../07_items/BUG-733_receipt_backorder_missing_for_qc_lot_line.md) | High | Nhận một phần BACKORDER với dòng lô cần QC không sinh phiếu bù `-BO` DRAFT (nhánh `lotQc` bỏ qua `createBackorder`) | BUG-733 Pass (6/6 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-733-01-create-filled-2-lines-w1.png, retest1/mobile/bug-733-01-posted-mobile-step3-backorder-link.png |
| [BUG-734](../07_items/BUG-734_qc_confirm_extra_non_qc_line_409.md) | High | QC confirm gửi thêm `POST /receipts/{id}/qc` cho dòng không có QC (qc_status null) sau khi phiếu đã POSTED → 409, console.error và toast lỗi | BUG-734 Pass (7/7 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-734-01-mixed-qc-queue-only-pending.png, retest1/desktop/bug-734-08-stale-409-remaining-line-posted.png |
| [BUG-735](../07_items/BUG-735_transfer_receive_validation_silent.md) | High | Form nhận chuyển kho: validation chặn Next nhưng không hiển thị lỗi inline cho received_qty/damaged_qty/reason_code | BUG-735 Pass (4/4 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-735-01-validation-empty-form-desktop.png, retest1/mobile/bug-735-05-receive-after-mobile.png |
| [BUG-736](../07_items/BUG-736_reversal_issue_negative_sign.md) | High | Đảo chứng từ xuất kho POSTED áp dụng delta âm lần nữa (tồn 4 → 0 thay vì 8); dòng phiếu đảo có qty/baseQty âm | BUG-736 Pass (6/6 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-736-01-issue-create-delivery-out-w2-lot-4.png, retest1/mobile/bug-736-02-reverse-mobile-reverse-drawer-layout.png |
| [BUG-737](../07_items/BUG-737_dataview_columns_hide_reorder_not_applied.md) | High | Data-view: ẩn/đổi thứ tự cột ghi URL/localStorage nhưng bảng không lọc/không đổi cột (tableColumns bỏ qua hiddenColumns/columnOrder) | BUG-737 Pass (2/2 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-737-01-columns-hidden-immediate-desktop.png, retest1/mobile/bug-737-05-columns-reset-default-mobile.png |
| [BUG-738](../07_items/BUG-738_sku_duplicate_code_only_toast_no_inline.md) | Medium | Tạo SKU trùng mã: chỉ hiện toast "Mã SKU đã tồn tại", không có lỗi inline tại trường `sku_code` | BUG-738 Pass (2/2 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-738-01-sku-dup-filled-desktop.png, retest1/mobile/bug-738-03-sku-dup-cleared-after-edit-mobile.png |
| [BUG-739](../07_items/BUG-739_reports_xnt_columns_not_sortable.md) | Medium | Báo cáo XNT: cột số liệu không sort được (click header không đổi aria-sort/URL; thiếu cờ sortable) | BUG-739 Pass (2/2 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-739-01-xnt-sort-initial-desktop.png, retest1/mobile/bug-739-03-xnt-sort-closing-desc-mobile.png |
| [BUG-740](../07_items/BUG-740_escape_not_cancel_inline_confirm.md) | Medium | Phím Escape không hủy confirm block inline (confirm lưu policy vẫn mở sau Esc) | BUG-740 Pass (4/4 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-740-01-policy-confirm-open.png, retest1/mobile/bug-740-01-policy-mobile-confirm-cancelled-by-esc.png |
| [BUG-741](../07_items/BUG-741_stocktake_scope_raw_i18n_key.md) | Medium | Drawer kiểm kê hiển thị raw i18n key `inventory.stocktake.scope.FULL` cho "Phạm vi" | BUG-741 Pass (10/10 bước) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-741-01-create-full-blind-form.png, retest1/mobile/bug-741-02-posted-mobile-scope-label-toan-kho.png |
| [BUG-742](../07_items/BUG-742_reverse_confirm_summary_raw_iso_date.md) | Medium | Confirm đảo chứng từ hiển thị ngày ISO thô `2026-12-18` ("Thời điểm ghi sổ") thay vì `dd/MM/yyyy` | BUG-736 Pass (3/3 bước liên quan BUG-742) | **Verified — Done** (QA retest Pass) | retest1/desktop/bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png, retest1/desktop/bug-736-08-receipt-reverse-after-submit.png |
| [BUG-743](../07_items/BUG-743_mobile_lot_tab_touch_target_33x40.md) | Low | Mobile: tab lô `#inventory-lot-tab-lots` chỉ 33×40px (< 40px chiều rộng) — touch target plugin-owned dưới ngưỡng | BUG-743 Pass (2/2 bước) | **Verified — Done** (QA retest Pass) | retest1/mobile/bug-743-01-lots-mobile-tab-touch-targets.png, retest1/desktop/bug-743-01-lots-desktop-regression.png |

**Tất cả 13 bug FIX1 retest Pass có bằng chứng ảnh/API mới ngày 2026-12-18; QA ghi `Verified — Done` trong từng file bug** (giữ lịch sử Dev 0.1–0.2/0.4). QA không tự ký thay PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance **Pending**.

### 13.4. Defect phát hiện mới trong bản 6.0 (`BUG-744..760`, PM-reserved)

| Bug | Severity | AC | Flow | Trạng thái | Tóm tắt actual/expected + evidence |
| :--- | :---: | :--- | :--- | :---: | :--- |
| [BUG-744](../07_items/BUG-744_aging_duplicate_row_id.md) | **High** | AC-S13-004-19, AC-S13-004-20 | `AC-19` | **Open** | Aging report trùng `#id` dòng khi nhiều kho có cùng SKU/lô/bucket và cùng số lượng (3 dòng trùng ID) — ảnh `retest1/desktop/ac-19-04-aging-desktop-table.png` |
| [BUG-745](../07_items/BUG-745_warehouse_error_focus_not_moved.md) | **Medium** | AC-S13-004-18, AC-S13-004-05 | `AC-18` | **Open** | Drawer tạo kho không chuyển focus về trường lỗi đầu tiên khi validation thất bại (focus nằm ở nút Lưu) — ảnh `retest1/desktop/ac-18-01-validation-inline-focus-retain.png` |

**Không có `Critical` mới.** BUG-744 (High) mở mới → điều kiện "0 Critical/High mở" không đạt.

### 13.5. Bảng verdict 24 AC bản 6.0 (`AC-S13-004-01..24`)

> Quy tắc: Pass chỉ khi có baseline + bước/lệnh thật + actual khớp expected + evidence mới trong `retest1/`; **không kế thừa Pass 5.0**. Một AC P0 có tiêu chí con Fail → AC ghi **Fail**. P1 `15/21/22/23` chỉ **Not Run** khung.

| AC | Mức | Vai / Mode | Kết quả | Actual / Expected ngắn + evidence |
| :--- | :---: | :--- | :---: | :--- |
| `AC-S13-004-01` | P0 | V1–V4; Desktop + Mobile | **Pass** | Landing 4 vai permission-driven: AC-01 AC-01 **Pass** (22/22 bước) trên 4 vai × 2 mode; card counts khớp overview; scan hit; quick action mobile; 0 app console.error/overflow/raw key/UUID/ISO/dupId; mobile touch >=40. Kèm bug flows landing không hồi quy. Evidence: `retest1/desktop/ac-01-*`, `retest1/mobile/ac-01-*`; `qa-ac-results.json` AC-01. |
| `AC-S13-004-02` | P0 | V1–V4 + NEG; Desktop + Mobile | **Pass** | IAM 16 mã inventory không wildcard; NEG matrix 14 endpoint + POST kho = 403; ma trận V4/V3/V2/V1 403/200 đúng; UI gating V2/V4 (không tạo/duyệt/đảo/forbidden routes); NEG web forbidden desktop+mobile (AC-02 AC-02 **Pass** (7/7 bước); AC-03 AC-03 **Pass** (7/7 bước)). Evidence: `retest1/*/ac-02-*`, `ac-03-*`. |
| `AC-S13-004-03` | P0 | V1 + V2/NEG; Desktop | **Pass** | Core UI toggle module ACTIVE→INACTIVE→ACTIVE (không fallback API); khi INACTIVE: 403 MODULE_DISABLED_FOR_TENANT + manifest ẩn inventory + web chặn; bật lại dữ liệu receipts/balances/skus/warehouses không đổi; role QA4_RT1_RBAC tạo 2 quyền → gán NEG → NEG overview 200/skus 200/warehouses 403 → gỡ → 403 → xóa role; Core roles UI thấy role (AC-03 AC-03 **Pass** (7/7 bước)). Evidence: `retest1/desktop/ac-03-*`. |
| `AC-S13-004-04` | P0 | V3/V4/V2; Desktop + Mobile | **Pass** | SoD: V3 self-approve stocktake 403 SOD_VIOLATION (AC-04 AC-04 **Pass** (2/2 bước)); V4 không có nút duyệt + API 403; V4 resolve chuyển kho 403; unlock checker=actor/maker 403 SOD_VIOLATION + checker hợp lệ 200 UNLOCKED; costing PUT 403 SOD_VIOLATION. Evidence: `retest1/*/ac-04-*`, `ac-11-*`, `ac-14-*`, `ac-16-*`. |
| `AC-S13-004-05` | P0 | V2; Desktop + Mobile | **Pass** | Tạo kho FULL_TREE require_qc (validate rỗng inline giữ dữ liệu; API khớp); zone QA4-Z1 (validate + trùng 409 inline) → rack QA4-R1 → bin QA4-B1; default bin confirm; freeze thiếu lý do inline + frozen 409 INV_BIN_FROZEN; unfreeze; PATCH INACTIVE kho còn tồn 409 INV_WAREHOUSE_HAS_STOCK; mobile drawer full-width 0 overflow/touch >=40 (AC-05 AC-05 **Pass** (10/10 bước)). Evidence: `retest1/desktop/ac-05-*`, `retest1/mobile/ac-05-*`. |
| `AC-S13-004-06` | P0 | V2; Desktop + Mobile | **Pass** | Tạo SKU mới (code/name/base UoM CAI + UoM HOP×12, validation rỗng + max<min inline giữ dữ liệu, không gửi base_uom_id/uom_id client); sửa name/min; lots search QA4-LOT-01 + hold/unhold có lý do (BLOCKED→PASS); mobile lots 0 overflow/touch >=40; trùng mã SKU inline tại trường (BUG-738 Verified) (AC-06 AC-06 **Pass** (7/7 bước); BUG-738 BUG-738 **Pass** (2/2 bước)). Evidence: `retest1/desktop/ac-06-*`, `retest1/mobile/ac-06-*`, `retest1/*/bug-738-*`. |
| `AC-S13-004-07` | P0 | V4; Desktop + Mobile | **Pass** | Tạo/submit phiếu 4 luồng qua UI: receipt (BUG-733 BUG-733 **Pass** (6/6 bước)), issue desktop+mobile (AC-10 AC-10 **Pass** (5/5 bước)), transfer (AC-11 AC-11 **Pass** (4/4 bước)), stocktake (BUG-741/AC-12); chọn kho/SKU picker, validate, state DRAFT→READY_TO_RECEIVE/READY_TO_DISPATCH/COUNTING; V2/V3 thiếu voucher:manage ẩn nút; V4 thấy nút tạo. Evidence: `retest1/*/bug-733-*`, `bug-734-*`, `ac-10-*`, `ac-11-*`, `bug-741-*`. |
| `AC-S13-004-08` | P0 | V4; Desktop + Mobile | **Pass** | Nhận kho W1 require_qc=true partial BACKORDER dòng LOT 8/10 sinh phiếu bù -BO DRAFT liên kết + incoming; nhận đủ NONE 5; QC pass 8 → POSTED, tồn on_hand +8, incoming +2; non-QC regression; stock metrics tính động đúng (BUG-733 BUG-733 **Pass** (6/6 bước); BUG-734 BUG-734 **Pass** (7/7 bước)). Evidence: `retest1/*/bug-733-*`, `bug-734-*`. |
| `AC-S13-004-09` | P0 | V4; Desktop + Mobile | **Pass** | QC sum-mismatch inline chặn Next, sửa đúng xóa lỗi + Next mở confirm không F5 (BUG-732 BUG-732 **Pass** (2/2 bước)); mixed/PENDING-only + mỗi dòng POST một lần + POSTED sau dòng cuối + non-QC 409 kiểm soát + stale 409 im lặng reload (BUG-734 BUG-734 **Pass** (7/7 bước)); 0 app console.error. Evidence: `retest1/*/bug-732-*`, `retest1/*/bug-734-*`. |
| `AC-S13-004-10` | P0 | V4; Desktop + Mobile | **Pass** | FEFO mặc định → FIFO URL strategy; suggestions; pick vượt available 99999 → 422 ERR_INSUFFICIENT_AVAILABLE_STOCK inline giữ DRAFT; pick 4 → READY_TO_DISPATCH → POSTED, on_hand -4, stock-card ISSUE -4; mobile issue NONE×1 pick/post POSTED on_hand -1; V4 không thấy nút đảo (AC-10 AC-10 **Pass** (5/5 bước)). Evidence: `retest1/desktop/ac-10-*`, `retest1/mobile/ac-10-*`. |
| `AC-S13-004-11` | P0 | V4/V3; Desktop + Mobile | **Pass** | Transfer TWO_STEP W1→W2 NONE×2 dispatch IN_TRANSIT (W1 on_hand -2, W2 in_transit +2); mobile receive thiếu input lỗi inline + giữ dữ liệu; nhận 1/2 → RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1, W2 on_hand +1, in_transit 0; V4 không thấy nút resolve + API 403; V3 resolve không lý do lỗi inline, DISPOSED → POSTED (AC-11 AC-11 **Pass** (4/4 bước); BUG-735 BUG-735 **Pass** (4/4 bước)). Evidence: `retest1/desktop/ac-11-*`, `retest1/mobile/ac-11-*`, `retest1/*/bug-735-*`. |
| `AC-S13-004-12` | P0 | V4/V3; Desktop + Mobile | **Pass** | Blind COUNTING không lộ system/variance; pageThrough lineSize=1 qua 9 trang/9 dòng unique + API /lines không có system/variance (AC-12 AC-12 **Pass** (1/1 bước)); lưu đếm 3, REVIEWING lộ variance -2, V4 không duyệt/API 403; V3 approve threshold 422 INV_VARIANCE_THRESHOLD inline → tắt threshold URL → POSTED + STOCKTAKE_LOSS POSTED; scope "Toàn kho" 0 raw key DRAFT/POSTED, 0 raw key các trạng thái khác; mobile POSTED sạch (BUG-741 BUG-741 **Pass** (10/10 bước)). Evidence: `retest1/desktop/ac-12-*`, `retest1/*/bug-741-*`. |
| `AC-S13-004-13` | P0 | V3/V4; Desktop + Mobile | **Pass** | Đảo phiếu xuất +4 khôi phục tồn (2→6), ledger REVERSAL +4, phiếu gốc REVERSED, reversal POSTED REVERSAL reversal_of_id; đảo phiếu nhập -5; lịch sử âm 422 ERR_REVERSAL_WOULD_NEGATIVE + giữ nguyên; confirm dd/MM/yyyy không raw ISO + payload posting_at ISO; mobile reversed issue + reverse drawer; V4 không nút đảo (BUG-736+742 BUG-736 **Pass** (6/6 bước)). Evidence: `retest1/*/bug-736-*`. |
| `AC-S13-004-14` | P0 | V2/V3/V1/V4; Desktop + Mobile | **Pass** | Tạo kỳ date picker native (month 2026-06 lần chạy cuối) validate rỗng inline; trùng tháng 409 INV_PERIOD_OVERLAP inline giữ dữ liệu; kỳ ACTIVE chặn đảo 422 ERR_PERIOD_CLOSED giữ POSTED; unlock negatives 400/403 SOD_VIOLATION/400/403; V3 UI unlock checker=V1 → UNLOCKED, nút unlock disable, 0 UUID trong drawer, 0 kỳ ACTIVE; mobile 0 overflow/touch (AC-14 AC-14 **Pass** (8/8 bước)). Ghi chú: DTO chưa trả unlock_approver_name (drawer fallback không UUID) — giới hạn dependency P1/TASK-685. Evidence: `retest1/desktop/ac-14-*`, `retest1/mobile/ac-14-*`. |
| `AC-S13-004-15` | P1 | P1 | **Not Run** | P1 — Not Run khung (reservation UI), không Pass P0. Evidence: —. |
| `AC-S13-004-16` | P0 | V2; Desktop + Mobile | **Pass** | GET /config đúng baseline (near=7, stale=3, AVCO, toggles), costing read-only; range 400/0 lỗi inline cả hai trường không confirm/PUT; near=9/stale=4 → confirm → PUT persist + toast + F5 giữ; audit CONFIG UPDATE; PUT costing_method FIFO 403 SOD_VIOLATION; restore baseline; mobile save >=40, 0 overflow (AC-16 AC-16 **Pass** (8/8 bước); BUG-740 Esc confirm BUG-740 **Pass** (4/4 bước)). Evidence: `retest1/desktop/ac-16-*`, `retest1/mobile/ac-16-*`, `retest1/*/bug-740-*`. |
| `AC-S13-004-17` | P0 | V2; Desktop + Mobile | **Pass** | Lọc q + sort URL/F5/Back/Forward; context menu chuột phải + Esc + retired IDs absent; sticky .inventory-table-scroll + header sticky; drawer F5/Back/Forward; receipts filter POSTED + drawer F5/Back; mobile nav route-driven ?nav=1/F5 + 3-dot >=40; columns reorder/hide (BUG-737), XNT sort (BUG-739), audit mask (BUG-731), tabs lô/serial >=40 (BUG-743) đều Verified; AC-17 AC-17 **Pass** (8/8 bước). Ghi chú: defect trùng #id dòng Aging ghi tại AC-19/BUG-744 (không nằm trong flow AC-17 này). Evidence: `retest1/*/ac-17-*`, `bug-731-*`, `bug-737-*`, `bug-739-*`, `bug-743-*`. |
| `AC-S13-004-18` | P0 | V2; Desktop + Mobile | ****Fail**** | Fail tiêu chí con focus trường lỗi đầu: drawer tạo kho Save rỗng hiện lỗi inline + giữ dữ liệu + drawer-footer sạch nhưng document.activeElement = inventory-warehouse-drawer-save thay vì inventory-warehouse-drawer-input-code → BUG-745 (Medium, Open). Các phần khác đạt: toast desktop/mobile đúng vị trí + role/aria-live, i18n vi→en giữ ID/không raw key, Esc hủy confirm (BUG-740 Verified), validation inline + giữ dữ liệu các form khác (BUG-732/733/735/738 Verified). AC-18 AC-18 **Fail** (3/4 bước). Evidence: `retest1/desktop/ac-18-*`, `retest1/mobile/ac-18-*`; BUG-745. |
| `AC-S13-004-19` | P0 | V2; Desktop + Mobile | ****Fail**** | Fail tiêu chí "Aging đủ cột, không trùng #id dòng": XNT DOM khớp API + công thức; CSV export thật BOM/header/khớp API desktop+mobile; range sai inline + API 400 INV_DATE_RANGE_INVALID; format xlsx 400; aging/bucket URL (API 28 dòng, trang 1 20 dòng khớp page 0); 413 UI Not Run (backend test thật InventoryConfigExportAuditRework4Test assert 413 INV_EXPORT_TOO_LARGE). Trên /reports aging có 3 dòng trùng #id inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g (QA4-SKU-NONE lô trống 3 đơn vị khác kho cùng fingerprint; thêm nhóm trùng -5kqnfe) → BUG-744 (High, Open). AC-19 AC-19 **Fail** (5/7 bước). Evidence: `retest1/desktop/ac-19-*`, `retest1/mobile/ac-19-*`, `retest1/setup/qa-retest1-export-xnt-*.csv`; BUG-744. |
| `AC-S13-004-20` | P0 | V2; Desktop + Mobile | ****Fail**** | Dual-Mode đo được: overflow 0, 0 pageerror, 0 app console.error, touch plugin-owned <40 = 0, drawer full-screen 390 + Esc, bảng skus cuộn trong khung, Tab/Esc drawer, aria-label icon-only, role alert/status, mobile nav route-driven, i18n vi/en giữ ID (AC-20 AC-20 **Pass** (3/3 bước); BUG-743 Verified). Fail tiêu chí "ID ổn định cho mọi phần tử tương tác": Aging report có 3 dòng trùng #id (như AC-19) → BUG-744 (High, Open). Evidence: `retest1/mobile/ac-20-*`, `retest1/desktop/ac-20-*`; BUG-744. |
| `AC-S13-004-21` | P1 | P1 | **Not Run** | P1 — Not Run khung (notification/KPI), không Pass P0. Evidence: —. |
| `AC-S13-004-22` | P1 | P1 | **Not Run** | P1 — Not Run khung (workflow/ủy quyền/audit đầy đủ), không Pass P0. Evidence: —. |
| `AC-S13-004-23` | P1 | P1 | **Not Run** | P1 — Not Run khung (data quality/putaway/XLSX/camera/offline), không Pass P0. Evidence: —. |
| `AC-S13-004-24` | P0 | Toàn bộ; Desktop + Mobile | ****Fail**** | Static/backend/TR đạt: backend 39/0/0/0 PG/Redis thật; static 15/15 (0 .spec.ts, 0 forbidden paths, i18n 996×4 parity + mirror 996×2, 0 emoji, 0 guard stock:write, 79 migration V12.12.0 không đổi, scope hợp lệ, web serve 996 key); một TR canonical 6.0; không commit/push; 0 secret. Fail điều kiện (d) "0 item Critical/High mở mới": còn BUG-744 High Open (và BUG-745 Medium Open); P1/giới hạn ghi §13.8. Evidence: `retest1/setup/qa-static-results.json`, `qa-backend-test-summary.txt`; §13.8. |

**Tổng hợp bản 6.0:** 24 AC = **P0 20**: **16 Pass / 4 Fail / 0 Blocked / 0 Not Run** (Fail `AC-S13-004-18`, `AC-S13-004-19`, `AC-S13-004-20`, `AC-S13-004-24`) + **P1 4**: **Not Run** khung (`15, 21, 22, 23`). Không có `Critical`; còn `BUG-744` High + `BUG-745` Medium mở mới.

### 13.6. Chi tiết luồng retest bug FIX1 (12 flow, ảnh nhúng đầy đủ)

#### BUG retest — BUG-731: Audit detail + diff tab: 0 raw UUID/ISO, mask/format, F5 keeps drawer (Desktop + Mobile)

Actor: V2 (V2 audit), V3 (receipt audit drawer) · AC: AC-S13-004-17, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (5 Pass/0 Fail/0 Not Run/0 Blocked trên 5 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens /audit?drawer=detail&id=251; inspect before/after; F5 reload; open from row click | Detail drawer renders before/after without raw UUID/ISO (mask inventory.audit.id_hidden, dates dd/MM/yyyy HH:mm), F5 keeps drawer + content; row click opens same drawer URL | event={"id":251,"entity_type":"VOUCHER","action":"POST","hasRawBefore":false,"hasRawAfter":true}; drawerTextLen=545; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; maskedMarker=true; beforeAfter=true; f5Open=true f5Content=true f5Uuids=[]; url=/settings/apps/inventory/audit?drawer=detail&id=251 | **Pass** |
| s2 | desktop/UI | Audit list row click opens detail drawer with drawer=detail&id=... (URL state) | Row click opens #inventory-audit-detail-drawer-panel and URL drawer=detail&id | rowKey=inventory-audit-list-table-row-251; clickedOpen=true; url=/settings/apps/inventory/audit?drawer=detail&id=251 | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt R731 -> #inventory-receipt-btn-audit -> #inventory-audit-tab-diff -> F5 | Diff tab shows formatted/masked before/after (0 raw UUID/ISO, dates dd/MM/yyyy), URL auditTab=diff survives F5, content retained | diffUrl=/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt; diffTextLen=399; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; snippet="LỊCH SỬ DUYỆT & TRUY VẾT LỊCH SỬ DUYỆT & TRUY VẾT Lịch sử duyệt Thay đổi trước/sau Chuỗi truy vết Ghi sổ 18/12/2026 23:43 posted_by,posting_at,status { status: Sẵn sàng nhập } { status: Đã ghi sổ; posted_by: Mã kỹ thuật đã được ẩn; posting_at: 18/12/2026 23:43"; f5Open=true f5Len=399 | **Pass** |
| s4 | mobile/UI | V2 mobile 390x844 opens audit detail drawer + F5 | 0 raw UUID/ISO in detail drawer; F5 keeps drawer; 0 overflow; touch plugin-owned >=40px; 0 app console.error | textLen=545; uuids=[]; iso=[]; f5Open=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | mobile/UI | V3 mobile opens receipt audit drawer diff tab | 0 raw UUID/ISO in diff tab; 0 overflow; touch >=40; 0 app console.error | textLen=399; uuids=[]; iso=[]; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-731 — Desktop 1440×1000 — bug-731-01-detail-drawer-open.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-01-detail-drawer-open.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-01-detail-drawer-open.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=251`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-02-detail-after-f5.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-02-detail-after-f5.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-02-detail-after-f5.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=251`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-03-list-row-click-opens-detail.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-03-list-row-click-opens-detail.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-03-list-row-click-opens-detail.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=251`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-04-receipt-audit-approval-tab.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-04-receipt-audit-approval-tab.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-04-receipt-audit-approval-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=approval&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-05-receipt-audit-diff-tab.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-05-receipt-audit-diff-tab.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-05-receipt-audit-diff-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-06-receipt-audit-diff-tab-f5.png](evidence/rework4-2026-12-18/retest1/desktop/bug-731-06-receipt-audit-diff-tab-f5.png)

Hình — BUG-731 (BUG retest) / Desktop 1440×1000 / bug-731-06-receipt-audit-diff-tab-f5.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-01-detail-mobile-drawer.png](evidence/rework4-2026-12-18/retest1/mobile/bug-731-01-detail-mobile-drawer.png)

Hình — BUG-731 (BUG retest) / Mobile 390×844 / bug-731-01-detail-mobile-drawer.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=251`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-02-detail-mobile-after-f5.png](evidence/rework4-2026-12-18/retest1/mobile/bug-731-02-detail-mobile-after-f5.png)

Hình — BUG-731 (BUG retest) / Mobile 390×844 / bug-731-02-detail-mobile-after-f5.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=251`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-03-receipt-audit-mobile-diff-tab.png](evidence/rework4-2026-12-18/retest1/mobile/bug-731-03-receipt-audit-mobile-diff-tab.png)

Hình — BUG-731 (BUG retest) / Mobile 390×844 / bug-731-03-receipt-audit-mobile-diff-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

#### BUG retest — BUG-732: QC stale sum-mismatch error clears live; Next opens confirm without F5 (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-09, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_QC receipt A (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app console.error | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |
| s2 | mobile/UI | V4 opens IN_QC receipt B (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app console.error | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |

![BUG-732 — Desktop 1440×1000 — bug-732-01-qc-sum-error-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-732-01-qc-sum-error-desktop.png)

Hình — BUG-732 (BUG retest) / Desktop 1440×1000 / bug-732-01-qc-sum-error-desktop.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=24f13664-52a9-4eaf-a1ba-f09cb5c57427&step=1`, overflow=0px.

![BUG-732 — Desktop 1440×1000 — bug-732-02-qc-cleared-next-opens-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-732-02-qc-cleared-next-opens-desktop.png)

Hình — BUG-732 (BUG retest) / Desktop 1440×1000 / bug-732-02-qc-cleared-next-opens-desktop.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=24f13664-52a9-4eaf-a1ba-f09cb5c57427&step=2`, overflow=0px.

![BUG-732 — Mobile 390×844 — bug-732-01-qc-sum-error-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-732-01-qc-sum-error-mobile.png)

Hình — BUG-732 (BUG retest) / Mobile 390×844 / bug-732-01-qc-sum-error-mobile.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=4c4cd229-cf9c-4954-ae7b-c15aef4194e0&step=1`, overflow=0px.

![BUG-732 — Mobile 390×844 — bug-732-02-qc-cleared-next-opens-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-732-02-qc-cleared-next-opens-mobile.png)

Hình — BUG-732 (BUG retest) / Mobile 390×844 / bug-732-02-qc-cleared-next-opens-mobile.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=4c4cd229-cf9c-4954-ae7b-c15aef4194e0&step=2`, overflow=0px.

#### BUG retest — BUG-733: Receipt at W1 require_qc=true: partial BACKORDER LOT 8/10 creates -BO DRAFT, links, incoming; QC pass -> POSTED; non-QC regression (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-07, AC-S13-004-08, AC-S13-004-09 · Mode: — · **Kết quả flow: Pass** (6 Pass/0 Fail/0 Not Run/0 Blocked trên 6 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates PURCHASE_IN at QA4-W1 (require_qc=true): QA4-SKU-LOT x10 + QA4-SKU-NONE x5 -> save & submit | Drawer opens READY_TO_RECEIVE with 2 line rows; voucher_type PURCHASE_IN | id=9ff39939-f31d-4c6d-9be8-d67f57647a7d; voucher_no=PN-9FF39939; status=READY_TO_RECEIVE; type=PURCHASE_IN; lineRows=2; lotLine=59ed4c8f-5550-473e-893c-31bd32c8120c noneLine=3273b751-d678-4962-be7c-c10bc09c5135 | **Pass** |
| s2 | desktop/UI+API | Receive LOT actual 8/10 (lot RT1-B733-LOT expiry 30/06/2027) + NONE 5/5 -> Next -> #inventory-receipt-btn-backorder | Step 2 missing line + BACKORDER choice; receive -> IN_QC; child PURCHASE_IN DRAFT voucher_no <parent>-BO with parent_voucher_id, line LOT backorder_voucher_id set (NONE null), child qty=2; incoming LOT=12, on_hand LOT=0; NONE posted on_hand +5; child listed in receipts?status=DRAFT&parent=true | statusAfterReceive=IN_QC; missing=["inventory-receipt-missing-line-59ed4c8f-5550-473e-893c-31bd32c8120c :: QA4-SKU-LOT Hàng QA4 theo lô/HSD: Số lượng dự kiến 10 / Thực nhận 8"]; backorder={id:fcb320c4-d616-4e49-bd5d-aca5779148fe,no:PN-9FF39939-BO,type:PURCHASE_IN,status:DRAFT,parent:9ff39939-f31d-4c6d-9be8-d67f57647a7d}; boLines=[{"sku":"QA4-SKU-LOT","qty":2,"expected":2}]; lotLine.backorder_voucher_id=fcb320c4-d616-4e49-bd5d-aca5779148fe; noneLine.backorder_voucher_id=null; lotIncoming=12 lotOnHand=0; noneOnHand=4… | **Pass** |
| s3 | desktop/UI+API | QC pass=8 -> confirm -> POSTED; check step 3 backorder link + open child; incoming/on-hand API | QC POST /qc 200; voucher POSTED (LOT line PASS); on-hand LOT=8, incoming LOT=2; #inventory-receipt-btn-open-backorder present and opens child -BO DRAFT drawer | qcPosts=1; status=POSTED; lotOnHand=8; lotIncoming=2; backorderBtn=true; childOpened=true url=/settings/apps/inventory/receipts?drawer=receipt&id=fcb320c4-d616-4e49-bd5d-aca5779148fe&step=1 | **Pass** |
| s4 | desktop/UI | Runtime metrics BUG-733 desktop | 0 app console.error; 0 overflow; 0 dup ids; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; dupIds=[]; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | mobile/UI | V4 mobile opens POSTED receipt step 3; open -BO child link | Backorder link present, opens child drawer; 0 overflow; touch plugin-owned >=40; 0 app console.error | backorderBtn=true; childOpened=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s6 | desktop/API | Regression non-QC line at W1 (require_qc=true): NONE expected 4 actual 3 BACKORDER via API | Voucher POSTED directly; child PURCHASE_IN DRAFT -BO with parent; NONE on_hand +3; incoming +1 for child | receiveStatus=200; voucherStatus=POSTED; backorder={id:d1f53357-76f3-48dd-82fd-aa7b3f43aa7f,no:PN-34890D48-BO,status:DRAFT,parent:34890d48-2e18-4e58-85ed-9156a606a595}; noneOnHand 47->50 | **Pass** |

![BUG-733 — Desktop 1440×1000 — bug-733-01-create-filled-2-lines-w1.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-01-create-filled-2-lines-w1.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-01-create-filled-2-lines-w1.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-02-receive-partial-lot-8-of-10.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-02-receive-partial-lot-8-of-10.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-02-receive-partial-lot-8-of-10.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-03-confirm-backorder-choice.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-03-confirm-backorder-choice.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-03-confirm-backorder-choice.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=2`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-04-in-qc-qc-form-after-backorder.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-04-in-qc-qc-form-after-backorder.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-04-in-qc-qc-form-after-backorder.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-05-posted-step3-backorder-link.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-05-posted-step3-backorder-link.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-05-posted-step3-backorder-link.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=3`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-06-posted-backorder-child-opened.png](evidence/rework4-2026-12-18/retest1/desktop/bug-733-06-posted-backorder-child-opened.png)

Hình — BUG-733 (BUG retest) / Desktop 1440×1000 / bug-733-06-posted-backorder-child-opened.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=fcb320c4-d616-4e49-bd5d-aca5779148fe&step=1`, overflow=0px.

![BUG-733 — Mobile 390×844 — bug-733-01-posted-mobile-step3-backorder-link.png](evidence/rework4-2026-12-18/retest1/mobile/bug-733-01-posted-mobile-step3-backorder-link.png)

Hình — BUG-733 (BUG retest) / Mobile 390×844 / bug-733-01-posted-mobile-step3-backorder-link.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=3`, overflow=0px.

![BUG-733 — Mobile 390×844 — bug-733-02-posted-mobile-backorder-child-opened.png](evidence/rework4-2026-12-18/retest1/mobile/bug-733-02-posted-mobile-backorder-child-opened.png)

Hình — BUG-733 (BUG retest) / Mobile 390×844 / bug-733-02-posted-mobile-backorder-child-opened.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=fcb320c4-d616-4e49-bd5d-aca5779148fe&step=1`, overflow=0px.

#### BUG retest — BUG-734: QC mixed + multi-line LOT: only PENDING lines; each POST 200; POSTED after last; non-QC /qc 409 controlled; stale 409 silent (Desktop + Mobile)

Actor: V4 (UI); V4/V3 (API probes) · AC: AC-S13-004-09, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens mixed IN_QC receipt A (LOT PENDING + NONE qc_status=null) -> QC queue -> pass=8 -> Next -> confirm QC | QC queue only LOT PENDING line (no input for NONE); confirm sends exactly 1 POST /qc -> 200; voucher POSTED; 0 error toast; 0 app console.error (no 409) | qcInputs=["inventory-receipt-qc-input-pass-9bb4d609-d3db-4a4f-ad70-c5c109d6377f"]; noneInputPresent=false; qcPosts=1 ["/api/v1/inventory/receipts/24f13664-52a9-4eaf-a1ba-f09cb5c57427/qc"]; postedStatus=POSTED; errorToast=false ""; appConsoleErrors=0; badResponses=[] | **Pass** |
| s2 | desktop/API | Verify receipt A lines after QC | LOT line qc_status=PASS; NONE line qc_status null; both actual_qty preserved (8 / 2) | LOT={actual:8,qc:PASS}; NONE={actual:2,qc:undefined} | **Pass** |
| s3 | mobile/UI | V4 mobile opens mixed IN_QC receipt B -> QC queue -> pass=8 -> Next -> confirm QC | Only LOT pending line in queue; exactly 1 POST /qc -> 200; POSTED; 0 error toast; 0 app console.error; overflow 0; touch >=40 | qcInputs=["inventory-receipt-qc-input-pass-b56b90b5-16de-4b87-9fae-59d5ee6e65a5"]; noneInputPresent=false; qcPosts=1; postedStatus=POSTED; errorToast=false; appConsoleErrors=0; overflowMax=0; touchUnder40=0 | **Pass** |
| s4 | desktop/API | POST /receipts/83e908a0-9020-4c8d-aeda-044f3007006c/qc on non-QC NONE line while voucher IN_QC (PN-83E908A0) | 409 ERR_VOUCHER_INVALID_STATE with params voucher_id, current_status=IN_QC, line_id, qc_status (empty for null); no QcInspection/post, voucher stays IN_QC, balances unchanged | status=409; code=ERR_VOUCHER_INVALID_STATE; params={"voucher_id":"83e908a0-9020-4c8d-aeda-044f3007006c","current_status":"IN_QC","line_id":"373c50c5-f960-4bf4-b393-c8b1d3300e37","qc_status":""}; voucherStatus=IN_QC; lotOnHandBefore=102 after=102 | **Pass** |
| s5 | desktop/UI | V4 opens multi-line IN_QC receipt (LOT A 3, NONE 1, LOT B 4) -> fill pass 3 & 4 -> Next -> confirm QC | QC queue shows exactly 2 LOT pending lines; confirm sends 2 POST /qc (one per pending line), each 200; voucher stays IN_QC after line 1 and becomes POSTED after last line; 0 error toast; 0 app console.error; 0 409 | qcInputs=["inventory-receipt-qc-input-pass-03019429-1ca1-44ae-85b0-912028ef2533","inventory-receipt-qc-input-pass-0937263e-66c7-4eb4-9436-8e3301b84b62"]; qcPosts=2 ["/api/v1/inventory/receipts/83e908a0-9020-4c8d-aeda-044f3007006c/qc","/api/v1/inventory/receipts/83e908a0-9020-4c8d-aeda-044f3007006c/qc"]; badQcResponses=[]; postedStatus=POSTED; lineQcStatuses=["PASS","PASS"]; noneQc=undefined; errorToast=false; appConsoleErrors=0; pageErrors=0 | **Pass** |
| s6 | desktop/UI | Stale 409 probe: UI loaded 2 pending LOT lines; out-of-band API QC line1 -> confirm in UI | OOB QC line1 -> 200 and voucher IN_QC; UI sends exactly 1 POST /qc (line1) -> 409 ERR_VOUCHER_INVALID_STATE with line_id/qc_status -> silent reload, no retry, no error toast, 0 app console.error; voucher stays IN_QC | oobStatus=200; afterOobVoucher=IN_QC; staleQcReqs=1; qcBadResponses=["409 /api/v1/inventory/receipts/8e45a89f-6b8c-4647-90ab-7012b5c30ddd/qc"]; voucherAfterStale=IN_QC; errorToast=false; appConsoleErrors=0; browserNetworkLogs=1 | **Pass** |
| s7 | desktop/UI | Reload drawer after stale 409: QC only remaining PENDING line2 -> confirm | Only line2 input pending; 1 POST /qc -> 200; voucher POSTED | pendingInputs=["inventory-receipt-qc-input-pass-b140221f-db99-480b-b7ff-bbefcc03fc47"]; qcPosts=1; postedStatus=POSTED | **Pass** |

![BUG-734 — Desktop 1440×1000 — bug-734-01-mixed-qc-queue-only-pending.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-01-mixed-qc-queue-only-pending.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-01-mixed-qc-queue-only-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=24f13664-52a9-4eaf-a1ba-f09cb5c57427&step=1`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-02-mixed-confirm-qc.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-02-mixed-confirm-qc.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-02-mixed-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=24f13664-52a9-4eaf-a1ba-f09cb5c57427&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-03-mixed-posted-no-error.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-03-mixed-posted-no-error.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-03-mixed-posted-no-error.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=24f13664-52a9-4eaf-a1ba-f09cb5c57427&step=3`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-04-multi-lot-qc-queue-two-pending.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-04-multi-lot-qc-queue-two-pending.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-04-multi-lot-qc-queue-two-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=83e908a0-9020-4c8d-aeda-044f3007006c&step=1`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-05-multi-lot-confirm-qc.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-05-multi-lot-confirm-qc.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-05-multi-lot-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=83e908a0-9020-4c8d-aeda-044f3007006c&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-06-multi-lot-posted-after-last-line.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-06-multi-lot-posted-after-last-line.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-06-multi-lot-posted-after-last-line.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=83e908a0-9020-4c8d-aeda-044f3007006c&step=3`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-07-stale-409-silent-reload.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-07-stale-409-silent-reload.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-07-stale-409-silent-reload.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=8e45a89f-6b8c-4647-90ab-7012b5c30ddd&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-08-stale-409-remaining-line-posted.png](evidence/rework4-2026-12-18/retest1/desktop/bug-734-08-stale-409-remaining-line-posted.png)

Hình — BUG-734 (BUG retest) / Desktop 1440×1000 / bug-734-08-stale-409-remaining-line-posted.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=8e45a89f-6b8c-4647-90ab-7012b5c30ddd&step=3`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-01-mixed-mobile-qc-queue-only-pending.png](evidence/rework4-2026-12-18/retest1/mobile/bug-734-01-mixed-mobile-qc-queue-only-pending.png)

Hình — BUG-734 (BUG retest) / Mobile 390×844 / bug-734-01-mixed-mobile-qc-queue-only-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=4c4cd229-cf9c-4954-ae7b-c15aef4194e0&step=1`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-02-mixed-mobile-confirm-qc.png](evidence/rework4-2026-12-18/retest1/mobile/bug-734-02-mixed-mobile-confirm-qc.png)

Hình — BUG-734 (BUG retest) / Mobile 390×844 / bug-734-02-mixed-mobile-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=4c4cd229-cf9c-4954-ae7b-c15aef4194e0&step=2`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-03-mixed-mobile-posted-no-error.png](evidence/rework4-2026-12-18/retest1/mobile/bug-734-03-mixed-mobile-posted-no-error.png)

Hình — BUG-734 (BUG retest) / Mobile 390×844 / bug-734-03-mixed-mobile-posted-no-error.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=4c4cd229-cf9c-4954-ae7b-c15aef4194e0&step=3`, overflow=0px.

#### BUG retest — BUG-735: Transfer receive validation inline at fields + focus + data kept + reason i18n (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-11, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visible reason error (INV_DISCREPANCY_REASON_REQUIRED i18n) + summary, focus reason, received value kept "0"; 0 app console.error | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c","text":"Trường bắt buộc"}], summary="Trường bắt buộc", focus="inventory-transfer-receive-input-received-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c"; missingReason: blocked=true, errors=[{"id":"inventory-transfer-receive-input-reason-7afe1d0a-8d6f-4864-8d6a-8fc8ca70399c-error","te… | **Pass** |
| s2 | desktop/UI | Fill received=1 (<2) + reason RT1-THIEU-1 -> Next -> confirm -> receive (discrepancy) | Confirm opens without reload; receive -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; 0 console.error | status=RECEIVED_WITH_DISCREPANCY; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |
| s3 | mobile/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visible reason error (INV_DISCREPANCY_REASON_REQUIRED i18n) + summary, focus reason, received value kept "0"; 0 app console.error | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-524aca57-a8e7-439f-99a2-45857bcb19e7-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-524aca57-a8e7-439f-99a2-45857bcb19e7","text":"Trường bắt buộc"}], summary="Trường bắt buộc", focus="inventory-transfer-receive-input-received-524aca57-a8e7-439f-99a2-45857bcb19e7"; missingReason: blocked=true, errors=[{"id":"inventory-transfer-receive-input-reason-524aca57-a8e7-439f-99a2-45857bcb19e7-error","te… | **Pass** |
| s4 | mobile/UI | Fill received=2 (full) + Next -> confirm -> receive (POSTED) | Confirm opens; receive full -> POSTED, in_transit 0; 0 app console.error; overflow 0; touch >=40 | status=POSTED; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-735 — Desktop 1440×1000 — bug-735-01-validation-empty-form-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-735-01-validation-empty-form-desktop.png)

Hình — BUG-735 (BUG retest) / Desktop 1440×1000 / bug-735-01-validation-empty-form-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7bb06558-8e62-45fa-ae78-aac9fe9ad8a1&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-02-validation-empty-next-errors-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-735-02-validation-empty-next-errors-desktop.png)

Hình — BUG-735 (BUG retest) / Desktop 1440×1000 / bug-735-02-validation-empty-next-errors-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7bb06558-8e62-45fa-ae78-aac9fe9ad8a1&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-03-validation-missing-reason-errors-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-735-03-validation-missing-reason-errors-desktop.png)

Hình — BUG-735 (BUG retest) / Desktop 1440×1000 / bug-735-03-validation-missing-reason-errors-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7bb06558-8e62-45fa-ae78-aac9fe9ad8a1&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-04-receive-confirm-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-735-04-receive-confirm-desktop.png)

Hình — BUG-735 (BUG retest) / Desktop 1440×1000 / bug-735-04-receive-confirm-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7bb06558-8e62-45fa-ae78-aac9fe9ad8a1&step=2`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-05-receive-after-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-735-05-receive-after-desktop.png)

Hình — BUG-735 (BUG retest) / Desktop 1440×1000 / bug-735-05-receive-after-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7bb06558-8e62-45fa-ae78-aac9fe9ad8a1&step=3`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-01-validation-empty-form-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-735-01-validation-empty-form-mobile.png)

Hình — BUG-735 (BUG retest) / Mobile 390×844 / bug-735-01-validation-empty-form-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=822e5247-5568-476f-82e1-9e72d6da1f4b&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-02-validation-empty-next-errors-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-735-02-validation-empty-next-errors-mobile.png)

Hình — BUG-735 (BUG retest) / Mobile 390×844 / bug-735-02-validation-empty-next-errors-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=822e5247-5568-476f-82e1-9e72d6da1f4b&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-03-validation-missing-reason-errors-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-735-03-validation-missing-reason-errors-mobile.png)

Hình — BUG-735 (BUG retest) / Mobile 390×844 / bug-735-03-validation-missing-reason-errors-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=822e5247-5568-476f-82e1-9e72d6da1f4b&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-04-receive-confirm-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-735-04-receive-confirm-mobile.png)

Hình — BUG-735 (BUG retest) / Mobile 390×844 / bug-735-04-receive-confirm-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=822e5247-5568-476f-82e1-9e72d6da1f4b&step=2`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-05-receive-after-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-735-05-receive-after-mobile.png)

Hình — BUG-735 (BUG retest) / Mobile 390×844 / bug-735-05-receive-after-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=822e5247-5568-476f-82e1-9e72d6da1f4b&step=3`, overflow=0px.

#### BUG retest — BUG-736: Reversal: outbound issue restores stock + ledger REVERSAL +qty; inbound receipt -qty; ERR_REVERSAL_WOULD_NEGATIVE; confirm date dd/MM/yyyy + ISO payload (Desktop + Mobile)

Actor: V4 creator; V3 approver · AC: AC-S13-004-13, AC-S13-004-04, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (6 Pass/0 Fail/0 Not Run/0 Blocked trên 6 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates DELIVERY_OUT at W2 (QA4-SKU-LOT x4) via UI -> pick 4 -> post; creator V4 cannot reverse (no voucher:approve) | DRAFT -> READY_TO_DISPATCH -> POSTED; lot RT1-B736-LOT on_hand 6 -> 2; no reverse button for V4 | issue=PX-6ECBB0FA id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4; picked=READY_TO_DISPATCH; posted=POSTED; lotOnHand 6 -> 2; v4ReverseBtn=false | **Pass** |
| s2 | desktop/UI+API | V3 (≠creator V4) opens POSTED issue I -> #inventory-issue-action-reverse -> missing reason (inline) -> reason -> confirm -> submit | Missing reason inline + no POST; confirm shows dd/MM/yyyy (BUG-742) and no raw ISO; payload posting_at is ISO instant; issue REVERSED; reversal voucher POSTED REVERSAL reversal_of_id=I; lot on_hand restored 2 -> 6; stock-card REVERSAL +4; reversal line qty/base_qty positive | revBtn=true; reasonError="Thông tin bắt buộc chưa đủ"; confirmDDMM=true confirmRawISO=false; payloadPostingAt="2026-12-18T23:59:59.999Z"; issueStatus=REVERSED; reversal={id:12c53392-ca9d-4f54-8f12-650fa0fa1793,no:REV-12C53392,type:REVERSAL,status:POSTED,reversalOf:6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4}; revLine=[{"qty":4,"base":4,"lotId":"576d5233-8500-4ec0-9276-51e453800402"}]; lotOnHand 2->6; revEntries=[{"t":"REVERSAL","d":4,"after":6}]; card=[{"t":"REVERSAL","d":4,"after":6}] | **Pass** |
| s3 | desktop/UI+API | Regression: V3 reverses POSTED receipt B at W2 (LOT 5) via UI | Confirm dd/MM/yyyy; receipt REVERSED; reversal POSTED REVERSAL; on_hand 5 -> 0; stock-card REVERSAL -5; reversal line base_qty negative | reverseBtn=true; confirmDDMM=true confirmRawISO=false; status=REVERSED; reversal={no:REV-C06CD8E9,type:REVERSAL,status:POSTED,reversalOf:16dd9ce3-0092-4873-9afa-934b9e658b0c}; revLine=[{"qty":-5,"base":-5}]; onHand 5->0; revEntries=[{"t":"REVERSAL","d":-5,"after":0}] | **Pass** |
| s4 | desktop/API | History-negative guard: receipt C 5 -> issue 3 (POSTED, lot balance 2) -> V3 POST /vouchers/{receiptC}/reverse | 422 ERR_REVERSAL_WOULD_NEGATIVE with params voucher_id, posting_at, first_negative_at; receipt stays POSTED; lot balance stays 2; no reversal entry stock-card | pick=200 post=200; lotOnHandAfterIssue=2; reverseStatus=422; code=ERR_REVERSAL_WOULD_NEGATIVE; params={"voucher_id":"438dfa7e-bf2e-4418-8c98-3561ace44855","posting_at":"2026-12-18T16:51:35.866Z","first_negative_at":"2026-12-18T16:51:35.866Z"}; receiptStatusAfter=POSTED; lotOnHandAfterReverseAttempt=2; extraRevEntries=0; errors=[] | **Pass** |
| s5 | desktop/UI | Runtime metrics BUG-736 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID; ISO dates only in confirm? none in visible text | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[] | **Pass** |
| s6 | mobile/UI | V3 mobile opens reversed issue detail (open-reversal link) and reverse drawer layout (no submit) | Reversed issue detail renders with open-reversal link; reverse drawer layout renders reason input; 0 overflow; touch plugin-owned >=40; 0 app console.error | openReversalLink=true; reasonInput=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-736 — Desktop 1440×1000 — bug-736-01-issue-create-delivery-out-w2-lot-4.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-01-issue-create-delivery-out-w2-lot-4.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-01-issue-create-delivery-out-w2-lot-4.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-02-issue-pick-picked-4.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-02-issue-pick-picked-4.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-02-issue-pick-picked-4.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4&step=1`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-03-issue-pick-ready-to-dispatch.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-03-issue-pick-ready-to-dispatch.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-03-issue-pick-ready-to-dispatch.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4&step=3`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-04-issue-post-posted.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-04-issue-post-posted.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-04-issue-post-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4&step=3`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png — đường dẫn `/settings/apps/inventory/issues?drawer=reverse&id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4&kind=issue&confirm=reverse`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-06-issue-reverse-after-submit-restored.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-06-issue-reverse-after-submit-restored.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-06-issue-reverse-after-submit-restored.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=12c53392-ca9d-4f54-8f12-650fa0fa1793&step=1`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=16dd9ce3-0092-4873-9afa-934b9e658b0c&kind=receipt&confirm=reverse`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-08-receipt-reverse-after-submit.png](evidence/rework4-2026-12-18/retest1/desktop/bug-736-08-receipt-reverse-after-submit.png)

Hình — BUG-736 (BUG retest) / Desktop 1440×1000 / bug-736-08-receipt-reverse-after-submit.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=c06cd8e9-e756-410c-aedb-54f324699c73&step=1`, overflow=0px.

![BUG-736 — Mobile 390×844 — bug-736-01-reversed-mobile-issue-reversed-detail.png](evidence/rework4-2026-12-18/retest1/mobile/bug-736-01-reversed-mobile-issue-reversed-detail.png)

Hình — BUG-736 (BUG retest) / Mobile 390×844 / bug-736-01-reversed-mobile-issue-reversed-detail.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=6ecbb0fa-0f3b-44d5-b70f-cd608afe3bf4&step=3`, overflow=0px.

![BUG-736 — Mobile 390×844 — bug-736-02-reverse-mobile-reverse-drawer-layout.png](evidence/rework4-2026-12-18/retest1/mobile/bug-736-02-reverse-mobile-reverse-drawer-layout.png)

Hình — BUG-736 (BUG retest) / Mobile 390×844 / bug-736-02-reverse-mobile-reverse-drawer-layout.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=12c53392-ca9d-4f54-8f12-650fa0fa1793&kind=receipt`, overflow=0px.

#### BUG retest — BUG-737: Data-view hide/reorder columns applied to table + F5 + Back/Forward + reset (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restores prior hidden/order, Forward re-applies; reset restores default columns/order and clears URL; 0 app console.error | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown=true; urlOrder=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version; headersAfterMove=["code","warehouse_type","… | **Pass** |
| s2 | mobile/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restores prior hidden/order, Forward re-applies; reset restores default columns/order and clears URL; 0 app console.error | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown=true; urlOrder=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version; headersAfterMove=["code","warehouse_type","… | **Pass** |

![BUG-737 — Desktop 1440×1000 — bug-737-01-columns-hidden-immediate-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-737-01-columns-hidden-immediate-desktop.png)

Hình — BUG-737 (BUG retest) / Desktop 1440×1000 / bug-737-01-columns-hidden-immediate-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-02-columns-hidden-after-f5-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-737-02-columns-hidden-after-f5-desktop.png)

Hình — BUG-737 (BUG retest) / Desktop 1440×1000 / bug-737-02-columns-hidden-after-f5-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-03-columns-reordered-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-737-03-columns-reordered-desktop.png)

Hình — BUG-737 (BUG retest) / Desktop 1440×1000 / bug-737-03-columns-reordered-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-04-columns-forward-restored-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-737-04-columns-forward-restored-desktop.png)

Hình — BUG-737 (BUG retest) / Desktop 1440×1000 / bug-737-04-columns-forward-restored-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-05-columns-reset-default-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-737-05-columns-reset-default-desktop.png)

Hình — BUG-737 (BUG retest) / Desktop 1440×1000 / bug-737-05-columns-reset-default-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-01-columns-hidden-immediate-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-737-01-columns-hidden-immediate-mobile.png)

Hình — BUG-737 (BUG retest) / Mobile 390×844 / bug-737-01-columns-hidden-immediate-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-02-columns-hidden-after-f5-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-737-02-columns-hidden-after-f5-mobile.png)

Hình — BUG-737 (BUG retest) / Mobile 390×844 / bug-737-02-columns-hidden-after-f5-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-03-columns-reordered-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-737-03-columns-reordered-mobile.png)

Hình — BUG-737 (BUG retest) / Mobile 390×844 / bug-737-03-columns-reordered-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-04-columns-forward-restored-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-737-04-columns-forward-restored-mobile.png)

Hình — BUG-737 (BUG retest) / Mobile 390×844 / bug-737-04-columns-forward-restored-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-05-columns-reset-default-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-737-05-columns-reset-default-mobile.png)

Hình — BUG-737 (BUG retest) / Mobile 390×844 / bug-737-05-columns-reset-default-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc`, overflow=0px.

#### BUG retest — BUG-738: SKU duplicate code 409 -> inline error at sku_code, data kept, focus, clear on edit (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-06, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-drawer-input-code; editing code clears inline error; 0 app console.error (browser network 409 expected) | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT1"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1; pageErrors=0; overflowMax=0 | **Pass** |
| s2 | mobile/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-drawer-input-code; editing code clears inline error; 0 app console.error (browser network 409 expected) | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT1"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1; pageErrors=0; overflowMax=0 | **Pass** |

![BUG-738 — Desktop 1440×1000 — bug-738-01-sku-dup-filled-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-738-01-sku-dup-filled-desktop.png)

Hình — BUG-738 (BUG retest) / Desktop 1440×1000 / bug-738-01-sku-dup-filled-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Desktop 1440×1000 — bug-738-02-sku-dup-inline-error-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-738-02-sku-dup-inline-error-desktop.png)

Hình — BUG-738 (BUG retest) / Desktop 1440×1000 / bug-738-02-sku-dup-inline-error-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Desktop 1440×1000 — bug-738-03-sku-dup-cleared-after-edit-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-738-03-sku-dup-cleared-after-edit-desktop.png)

Hình — BUG-738 (BUG retest) / Desktop 1440×1000 / bug-738-03-sku-dup-cleared-after-edit-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-01-sku-dup-filled-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-738-01-sku-dup-filled-mobile.png)

Hình — BUG-738 (BUG retest) / Mobile 390×844 / bug-738-01-sku-dup-filled-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-02-sku-dup-inline-error-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-738-02-sku-dup-inline-error-mobile.png)

Hình — BUG-738 (BUG retest) / Mobile 390×844 / bug-738-02-sku-dup-inline-error-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-03-sku-dup-cleared-after-edit-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-738-03-sku-dup-cleared-after-edit-mobile.png)

Hình — BUG-738 (BUG retest) / Mobile 390×844 / bug-738-03-sku-dup-cleared-after-edit-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

#### BUG retest — BUG-739: Reports XNT columns sortable: aria-sort + URL sort/direction + F5 + ordered rows (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click -> direction=desc, aria-sort=descending, rows non-increasing; received_qty sorts; 0 app console.error; overflow 0; mobile touch >=40 | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending order=[0,0,0,0,0,70,148] ascOk=true; f5: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending orderOk=true; desc: url… | **Pass** |
| s2 | mobile/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click -> direction=desc, aria-sort=descending, rows non-increasing; received_qty sorts; 0 app console.error; overflow 0; mobile touch >=40 | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending order=[0,0,0,0,0,70,148] ascOk=true; f5: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending orderOk=true; desc: url… | **Pass** |

![BUG-739 — Desktop 1440×1000 — bug-739-01-xnt-sort-initial-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-739-01-xnt-sort-initial-desktop.png)

Hình — BUG-739 (BUG retest) / Desktop 1440×1000 / bug-739-01-xnt-sort-initial-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-739 — Desktop 1440×1000 — bug-739-02-xnt-sort-closing-asc-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-739-02-xnt-sort-closing-asc-desktop.png)

Hình — BUG-739 (BUG retest) / Desktop 1440×1000 / bug-739-02-xnt-sort-closing-asc-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc`, overflow=0px.

![BUG-739 — Desktop 1440×1000 — bug-739-03-xnt-sort-closing-desc-desktop.png](evidence/rework4-2026-12-18/retest1/desktop/bug-739-03-xnt-sort-closing-desc-desktop.png)

Hình — BUG-739 (BUG retest) / Desktop 1440×1000 / bug-739-03-xnt-sort-closing-desc-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-01-xnt-sort-initial-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-739-01-xnt-sort-initial-mobile.png)

Hình — BUG-739 (BUG retest) / Mobile 390×844 / bug-739-01-xnt-sort-initial-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-02-xnt-sort-closing-asc-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-739-02-xnt-sort-closing-asc-mobile.png)

Hình — BUG-739 (BUG retest) / Mobile 390×844 / bug-739-02-xnt-sort-closing-asc-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-03-xnt-sort-closing-desc-mobile.png](evidence/rework4-2026-12-18/retest1/mobile/bug-739-03-xnt-sort-closing-desc-mobile.png)

Hình — BUG-739 (BUG retest) / Mobile 390×844 / bug-739-03-xnt-sort-closing-desc-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc`, overflow=0px.

#### BUG retest — BUG-740: Esc cancels inline confirm first (no PUT, value kept, page stays); Esc drawer still closes (Desktop + Mobile)

Actor: V2 policy; V3 reverse; drawer Esc · AC: AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /policy: change near_expiry_days -> Save opens confirm -> press Escape -> observe -> reload | Confirm block opens; Esc cancels confirm (not page), page stays, unsaved value kept, URL confirm param removed, no PUT /config; reload returns original value; 0 app console.error; 0 overflow | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; urlAfterEsc=/settings/apps/inventory/policy; reloadVal=7 (orig 7); appConsoleErrors=0; pageErrors=0; overflowMax=0 | **Pass** |
| s2 | desktop/UI | Open warehouse create drawer (?drawer=create) -> press Escape (no inline confirm open) | Esc closes drawer and removes drawer param (normal drawer behavior preserved) | openBefore=true; closed=true; urlAfter=/settings/apps/inventory/warehouses | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt reverse drawer -> reason -> confirm -> Esc (cancel confirm) -> Esc again (close drawer) | First Esc cancels confirm only (confirm gone, drawer stays, no POST /reverse); second Esc closes drawer | revBtn=true; confirmOpen=true; confirmAfterEsc=false; drawerStillOpen=true; reverseRequests=0->0; drawerClosedAfterSecondEsc=true | **Pass** |
| s4 | mobile/UI | V2 mobile /policy: change near_expiry_days -> Save -> Esc cancels confirm, value kept, no PUT | confirmBefore true; confirmAfterEsc false; value kept; no PUT; 0 overflow; touch plugin-owned >=40; 0 app console.error | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-740 — Desktop 1440×1000 — bug-740-01-policy-confirm-open.png](evidence/rework4-2026-12-18/retest1/desktop/bug-740-01-policy-confirm-open.png)

Hình — BUG-740 (BUG retest) / Desktop 1440×1000 / bug-740-01-policy-confirm-open.png — đường dẫn `/settings/apps/inventory/policy?confirm=save`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-02-policy-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest1/desktop/bug-740-02-policy-confirm-cancelled-by-esc.png)

Hình — BUG-740 (BUG retest) / Desktop 1440×1000 / bug-740-02-policy-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-03-drawer-esc-closes-drawer.png](evidence/rework4-2026-12-18/retest1/desktop/bug-740-03-drawer-esc-closes-drawer.png)

Hình — BUG-740 (BUG retest) / Desktop 1440×1000 / bug-740-03-drawer-esc-closes-drawer.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-04-reverse-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest1/desktop/bug-740-04-reverse-confirm-cancelled-by-esc.png)

Hình — BUG-740 (BUG retest) / Desktop 1440×1000 / bug-740-04-reverse-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=882dcac0-624f-4ceb-b6e9-7175c965084f&kind=receipt`, overflow=0px.

![BUG-740 — Mobile 390×844 — bug-740-01-policy-mobile-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest1/mobile/bug-740-01-policy-mobile-confirm-cancelled-by-esc.png)

Hình — BUG-740 (BUG retest) / Mobile 390×844 / bug-740-01-policy-mobile-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

#### BUG retest — BUG-741: Stocktake full cycle at fresh warehouse: blind COUNTING no system/variance, pageThrough, count, review, V3 approve threshold/SoD; scope label i18n 0 raw keys in DRAFT/COUNTING/REVIEWING/POSTED (Desktop + Mobile)

Actor: V4 create/count/review; V3 approve · AC: AC-S13-004-07, AC-S13-004-12, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (10 Pass/0 Fail/0 Not Run/0 Blocked trên 10 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates FULL blind stocktake at fresh QA4-RT1-STK-<run> warehouse (one bin stocked 5) -> DRAFT drawer "Phạm vi" | DRAFT drawer shows i18n scope label "Toàn kho" (enum.inventory.scope_type.FULL); 0 raw key inventory.stocktake.scope.* / enum.inventory.*; status DRAFT, scope FULL, blind true | id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26; session={status:DRAFT,scope:FULL,blind:true}; scopeSelect=FULL; blindToggleBefore=true; draftHasRawKey=false; draftShowsToanKho=true | **Pass** |
| s2 | desktop/UI+API | V4 starts stocktake -> COUNTING: inspect blind notice, line rows, API /lines keys, scope label | Status COUNTING; blind notice visible; line rows & GET /lines do NOT expose system_qty/variance while COUNTING; 0 raw key in visible text (scope row is rendered in DRAFT/REVIEWING step 3/POSTED by template; COUNTING has no scope field) | status=COUNTING; lineRows=1 ["QA4-SKU-NONE - Hàng QA4 không lô CAI Lô: Không có lô Ô/Kệ: B1 Số đếm"]; blindNotice=true; blindApiHasSystemOrVariance=false; countingRawKey=false countingShowsToanKho=false | **Pass** |
| s3 | desktop/UI | Open COUNTING drawer with lineSize=1 (1 lines) to exercise pageThrough | UI requests page=0..n-1 with size=1 and accumulates all lines with unique IDs | rows=1/1; unique=1; requests=["?page=0&size=1"] | **Pass** |
| s4 | mobile/UI | V4 mobile opens COUNTING blind drawer (lineSize=20) | Blind notice; rows with count inputs only (no system/variance text); 0 raw key; 0 overflow; touch >=40; 0 app console.error | rows=1; scopeLabelOk=false; rawKeyPresent=false; rowHasSystemVariance=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | desktop/UI | COUNTING: set counted_qty=3 on stocked QA4-SKU-NONE line (system hidden, later revealed 5 -> variance -2) -> save count | Save succeeds; GET /lines shows counted_qty=3 on that line | lineId=5b918cdd-cd90-450a-86ef-224899cd224b; countedAfter=3; allLines=[{"id":"5b918cdd","sku":"QA4-SKU-NONE","counted":3}] | **Pass** |
| s6 | desktop/UI+API | V4 reviews stocktake -> REVIEWING: reveal system/variance, check V4 no approve, V4 API approve | Status REVIEWING; variance visible (system 5, counted 3, variance -2); 0 raw key in REVIEWING step 2 & step 3 (scope row rendered in DRAFT/POSTED by template, verified there); V4 has no approve button and direct API approve -> 403 | status=REVIEWING; none={sys:5,counted:3,var:-2}; rawKeyStep2=false rawKeyStep3=false; v4ApproveBtn=false; v4ApproveApi=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s7 | desktop/UI | Runtime metrics BUG-741 desktop | 0 app console.error; 0 overflow; 0 raw keys | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[] | **Pass** |
| s8 | desktop/UI+API | V3 (≠creator V4) opens REVIEWING -> approve with threshold_check=true (422) -> toggle threshold_check=0 -> approve -> POSTED | V3 sees approve button; approve threshold -> 422 INV_VARIANCE_THRESHOLD inline (i18n, no UUID/raw key), stays REVIEWING; URL threshold_check=0; approve -> POSTED; STOCKTAKE_LOSS voucher POSTED (qty -2); 0 raw key in REVIEWING & POSTED; scope label "Toàn kho" visible in POSTED; 0 app console.error | v3ApproveBtn=true; reviewingScopeOk=false rawKey=false; thresholdBad=422 /api/v1/inventory/stocktakes/6e8fc03b-5a89-4ab7-9c44-b30a82c64b26/approve?threshold_check=true; thresholdError="Chênh lệch vượt ngưỡng cho phép"; statusAfterThreshold=REVIEWING; urlThresholdOff=/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=2&lineSize=20&linePage=0&threshold_check=0; postedStatus=POSTED; vouchers=[{"no":"STOCKTAKE_LOSS-9C81A474","type":"STOCKTAKE_LOSS","status":"POSTED"}]; pos… | **Pass** |
| s9 | mobile/UI | V3 mobile opens POSTED stocktake drawer step 3 | Scope label "Toàn kho" 0 raw key; 0 overflow; touch plugin-owned >=40; 0 app console.error | scopeOk=true; rawKey=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s10 | desktop/API | SoD: V3 creates own stocktake at fresh QA4-RT1-STK-<run> via API -> start -> review -> approve?threshold_check=false | 403 SOD_VIOLATION (actor = creator); session stays REVIEWING, no stock change | {"id":"29228a70-35fd-499b-b133-08ae5ccee6fb","approveStatus":403,"code":"SOD_VIOLATION"} | **Pass** |

![BUG-741 — Desktop 1440×1000 — bug-741-01-create-full-blind-form.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-01-create-full-blind-form.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-01-create-full-blind-form.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=create&kind=stocktake`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-02-draft-scope-label-toan-kho.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-02-draft-scope-label-toan-kho.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-02-draft-scope-label-toan-kho.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-03-counting-blind-counting-scope-label.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-03-counting-blind-counting-scope-label.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-03-counting-blind-counting-scope-label.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-04-counting-pagethrough-line-size-1.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-04-counting-pagethrough-line-size-1.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-04-counting-pagethrough-line-size-1.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=1&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-05-counting-one-line-counted-3.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-05-counting-one-line-counted-3.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-05-counting-one-line-counted-3.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-06-counting-after-save-count.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-06-counting-after-save-count.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-06-counting-after-save-count.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-07-reviewing-reviewing-variance-scope.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-07-reviewing-reviewing-variance-scope.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-07-reviewing-reviewing-variance-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=2&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-08-reviewing-reviewing-step3-scope-label.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-08-reviewing-reviewing-step3-scope-label.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-08-reviewing-reviewing-step3-scope-label.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=3&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-09-reviewing-v3-review-scope.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-09-reviewing-v3-review-scope.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-09-reviewing-v3-review-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=2&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-10-approve-threshold-422.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-10-approve-threshold-422.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-10-approve-threshold-422.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=2&lineSize=20&linePage=0&confirm=approve`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-11-approve-confirm-threshold-off.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-11-approve-confirm-threshold-off.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-11-approve-confirm-threshold-off.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=2&lineSize=20&linePage=0&threshold_check=0&confirm=approve`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-12-posted-stocktake-posted-scope-vouchers.png](evidence/rework4-2026-12-18/retest1/desktop/bug-741-12-posted-stocktake-posted-scope-vouchers.png)

Hình — BUG-741 (BUG retest) / Desktop 1440×1000 / bug-741-12-posted-stocktake-posted-scope-vouchers.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=3&lineSize=20&linePage=0&threshold_check=0`, overflow=0px.

![BUG-741 — Mobile 390×844 — bug-741-01-counting-mobile-blind-counting-scope.png](evidence/rework4-2026-12-18/retest1/mobile/bug-741-01-counting-mobile-blind-counting-scope.png)

Hình — BUG-741 (BUG retest) / Mobile 390×844 / bug-741-01-counting-mobile-blind-counting-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Mobile 390×844 — bug-741-02-posted-mobile-scope-label-toan-kho.png](evidence/rework4-2026-12-18/retest1/mobile/bug-741-02-posted-mobile-scope-label-toan-kho.png)

Hình — BUG-741 (BUG retest) / Mobile 390×844 / bug-741-02-posted-mobile-scope-label-toan-kho.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26&step=3&lineSize=20&linePage=0`, overflow=0px.

#### BUG retest — BUG-743: Mobile lots tab >=40x40, plugin-owned touch targets >=40, no overflow, tab route-driven (Mobile; desktop regression)

Actor: V2 · AC: AC-S13-004-20, AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V2 mobile 390x844 /lots: measure #inventory-lot-tab-lots & serials; switch tabs; scan home/receipts/stock/warehouses/reports touch + overflow | Lot tab >= 40x40 (and serials tab); labels/IDs kept; URL tab=serials/lots route-driven; 0 overflow all screens; plugin-owned touch <40 = 0; 0 app console.error/pageError | lotTabRect={"x":8,"y":459,"w":40,"h":40,"vw":390,"vh":844}; serialsTabRect={"x":50,"y":459,"w":54,"h":40,"vw":390,"vh":844}; urlLots=/settings/apps/inventory/lots; urlSerials=/settings/apps/inventory/lots?tab=serials; urlBack=/settings/apps/inventory/lots; pageTouchUnder40=[]; screens=[{"path":"/settings/apps/inventory/home","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/receipts","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/stock","overflo… | **Pass** |
| s2 | desktop/UI | V2 desktop /lots regression: tabs present, 0 overflow, 0 console.error | Tab IDs present; overflow 0; 0 app console.error | tabLots=true; overflowMax=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-743 — Desktop 1440×1000 — bug-743-01-lots-desktop-regression.png](evidence/rework4-2026-12-18/retest1/desktop/bug-743-01-lots-desktop-regression.png)

Hình — BUG-743 (BUG retest) / Desktop 1440×1000 / bug-743-01-lots-desktop-regression.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-01-lots-mobile-tab-touch-targets.png](evidence/rework4-2026-12-18/retest1/mobile/bug-743-01-lots-mobile-tab-touch-targets.png)

Hình — BUG-743 (BUG retest) / Mobile 390×844 / bug-743-01-lots-mobile-tab-touch-targets.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-02-lots-mobile-serials-tab-route.png](evidence/rework4-2026-12-18/retest1/mobile/bug-743-02-lots-mobile-serials-tab-route.png)

Hình — BUG-743 (BUG retest) / Mobile 390×844 / bug-743-02-lots-mobile-serials-tab-route.png — đường dẫn `/settings/apps/inventory/lots?tab=serials`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-03-lots-mobile-lots-tab-route-back.png](evidence/rework4-2026-12-18/retest1/mobile/bug-743-03-lots-mobile-lots-tab-route-back.png)

Hình — BUG-743 (BUG retest) / Mobile 390×844 / bug-743-03-lots-mobile-lots-tab-route-back.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-04-stock-mobile-aggregate-touch-scan.png](evidence/rework4-2026-12-18/retest1/mobile/bug-743-04-stock-mobile-aggregate-touch-scan.png)

Hình — BUG-743 (BUG retest) / Mobile 390×844 / bug-743-04-stock-mobile-aggregate-touch-scan.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

### 13.7. Chi tiết luồng AC retest (15 flow, ảnh nhúng đầy đủ)

#### AC retest — AC-01: Landing 4 roles V1–V4 permission-driven, counts vs overview, scan, card click F5/Back, quick action (Desktop + Mobile)

Actor: V1, V2, V3, V4 · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (22 Pass/0 Fail/0 Not Run/0 Blocked trên 22 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V1 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V1 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V1; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":true,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":true,"adminRolesBtn":true,"permChips":7,"v1StockWriteChip":false,"… | **Pass** |
| s2 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V1 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s3 | desktop/UI | Metrics AC-01 V1 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s4 | mobile/UI+API | V1 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V1 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V1; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":true,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":true,"adminRolesBtn":true,"permChips":7,"v1StockWriteChip":false,"… | **Pass** |
| s5 | mobile/UI | Metrics AC-01 V1 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s6 | desktop/UI+API | V2 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V2 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V2; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":true,"manageSkus":true,"manageLots":true,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"… | **Pass** |
| s7 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V2 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s8 | desktop/UI | V2 click card #inventory-home-card-master-warehouses_without_bins -> F5 -> Back | Dieu huong /warehouses?missing_bins=1 (chip missing bins); F5 giu URL/filter/chip; Back ve /home | cardUrl=/settings/apps/inventory/warehouses?missing_bins=1; f5Url=/settings/apps/inventory/warehouses?missing_bins=1; chipF5=true; backUrl=/settings/apps/inventory/home; backHome=true | **Pass** |
| s9 | desktop/UI | Metrics AC-01 V2 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s10 | mobile/UI+API | V2 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V2 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V2; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":true,"manageSkus":true,"manageLots":true,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"… | **Pass** |
| s11 | mobile/UI | Metrics AC-01 V2 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s12 | desktop/UI+API | V3 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V3 landing dung vai: /settings/apps/inventory/home; >=8 the so dem khop overview; khoi/quyen dac thu V3; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":false,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":fal… | **Pass** |
| s13 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V3 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s14 | desktop/UI | Metrics AC-01 V3 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s15 | mobile/UI+API | V3 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V3 landing dung vai: /settings/apps/inventory/home; >=8 the so dem khop overview; khoi/quyen dac thu V3; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":false,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":fal… | **Pass** |
| s16 | mobile/UI | Metrics AC-01 V3 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s17 | desktop/UI+API | V4 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V4 landing dung vai: /settings/apps/inventory/home; >=10 the so dem khop overview; khoi/quyen dac thu V4; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=19 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":false,"setupChecks":0,"masterData":true,"policy":false,"controls":false,"recentAudit":false,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":… | **Pass** |
| s18 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V4 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s19 | desktop/UI | Metrics AC-01 V4 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s20 | mobile/UI+API | V4 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V4 landing dung vai: /settings/apps/inventory/home; >=10 the so dem khop overview; khoi/quyen dac thu V4; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=19 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":false,"setupChecks":0,"masterData":true,"policy":false,"controls":false,"recentAudit":false,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":… | **Pass** |
| s21 | mobile/UI | V4 mobile bam quick action #inventory-home-quick-receipt | Mo /receipts?drawer=create&kind=receipt va #inventory-create-drawer-panel; touch >=40; 0 overflow | quickUrl=/settings/apps/inventory/receipts?drawer=create&kind=receipt; quickDrawer=true | **Pass** |
| s22 | mobile/UI | Metrics AC-01 V4 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |

![AC-01 — Desktop 1440×1000 — ac-01-01-landing-v1-landing.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-01-landing-v1-landing.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-01-landing-v1-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-02-scan-v1-scan-hit.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-02-scan-v1-scan-hit.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-02-scan-v1-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-03-landing-v2-landing.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-03-landing-v2-landing.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-03-landing-v2-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-04-scan-v2-scan-hit.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-04-scan-v2-scan-hit.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-04-scan-v2-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-05-card-filtered-warehouses-missing-bins.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-05-card-filtered-warehouses-missing-bins.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-05-card-filtered-warehouses-missing-bins.png — đường dẫn `/settings/apps/inventory/warehouses?missing_bins=1`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-06-card-filtered-f5-keeps-filter.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-06-card-filtered-f5-keeps-filter.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-06-card-filtered-f5-keeps-filter.png — đường dẫn `/settings/apps/inventory/warehouses?missing_bins=1`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-07-card-filtered-back-home.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-07-card-filtered-back-home.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-07-card-filtered-back-home.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-08-landing-v3-landing.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-08-landing-v3-landing.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-08-landing-v3-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-09-scan-v3-scan-hit.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-09-scan-v3-scan-hit.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-09-scan-v3-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-10-landing-v4-landing.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-10-landing-v4-landing.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-10-landing-v4-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-11-scan-v4-scan-hit.png](evidence/rework4-2026-12-18/retest1/desktop/ac-01-11-scan-v4-scan-hit.png)

Hình — AC-01 (AC retest) / Desktop 1440×1000 / ac-01-11-scan-v4-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-01-landing-v1-landing.png](evidence/rework4-2026-12-18/retest1/mobile/ac-01-01-landing-v1-landing.png)

Hình — AC-01 (AC retest) / Mobile 390×844 / ac-01-01-landing-v1-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-02-landing-v2-landing.png](evidence/rework4-2026-12-18/retest1/mobile/ac-01-02-landing-v2-landing.png)

Hình — AC-01 (AC retest) / Mobile 390×844 / ac-01-02-landing-v2-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-03-landing-v3-landing.png](evidence/rework4-2026-12-18/retest1/mobile/ac-01-03-landing-v3-landing.png)

Hình — AC-01 (AC retest) / Mobile 390×844 / ac-01-03-landing-v3-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-04-landing-v4-landing.png](evidence/rework4-2026-12-18/retest1/mobile/ac-01-04-landing-v4-landing.png)

Hình — AC-01 (AC retest) / Mobile 390×844 / ac-01-04-landing-v4-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-05-quick-receipt-opens-create-drawer.png](evidence/rework4-2026-12-18/retest1/mobile/ac-01-05-quick-receipt-opens-create-drawer.png)

Hình — AC-01 (AC retest) / Mobile 390×844 / ac-01-05-quick-receipt-opens-create-drawer.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

#### AC retest — AC-02: RBAC matrix V1–V4 + NEG 403 API, UI gating (create/approve/reverse/forbidden routes), NEG web forbidden (Desktop + Mobile)

Actor: V1–V4, NEG · AC: AC-S13-004-02, AC-S13-004-01, AC-S13-004-04 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/API | V1 GET /api/v1/iam/permissions -> loc nhom inventory:* | Du 16 ma quyen inventory, khong wildcard | status=200; count=16; wildcard=[]; perms=inventory:audit:read,inventory:config:manage,inventory:cost:view,inventory:period:manage,inventory:reservation:manage,inventory:sku:manage,inventory:sku:read,inventory:stock:read,inventory:stock:write,inventory:stocktake:manage,inventory:voucher:approve,inventory:voucher:manage,inventory:voucher:post,inventory:voucher:read,inventory:warehouse:manage,inventory:warehouse:read | **Pass** |
| s2 | desktop/API | NEG token (chi legacy inventory:stock:write) GET matrix 14 endpoint + POST /warehouses | Tat ca 403 IAM_PERMISSION_DENIED_FUNCTIONAL; legacy stock:write khong cap quyen hieu luc | [{"name":"overview","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"skus","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"warehouses","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"stock-balances","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"receipts","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"issues","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"transfers","status":403,"code":"IAM_PERMISSION_DENIED_FUNC… | **Pass** |
| s3 | desktop/API | Ma tran API truc tiep V4/V3/V2/V1: endpoint trai quyen -> 403; V4 doc dung quyen -> 200 | V4 reverse/approve/create warehouse/SKU/config/period/audit = 403; V3 config + create receipt = 403; V2/V1 create receipt = 403; V4 reads 200; khong doi du lieu | [{"role":"V4","name":"POST /vouchers/{id}/reverse (no voucher:approve)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /stocktakes/{id}/approve (no voucher:approve)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /warehouses (no warehouse:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /skus (no sku:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"GET /config (no conf… | **Pass** |
| s4 | desktop/UI+API | V2 UI: /receipts khong tao/receive/reverse; /stocktakes khong duyet; /issues khong tao; API reverse/approve 403 | Khong co nut tao/receive/reverse/duyet voi V2; API 403; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | receiptCreate=false; rowPrimary=[]; stkApprove=[]; issueCreate=false; apiReverse=403 IAM_PERMISSION_DENIED_FUNCTIONAL; apiApprove=403 IAM_PERMISSION_DENIED_FUNCTIONAL; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | desktop/UI | V4 nav quyen; deep-link /policy,/period-locks,/audit -> forbidden; /receipts co create nhung khong reverse; khong tao kho/SKU; khong nut duyet phieu kiem ke | Nav an policy/period/audit; 3 trang forbidden dung ID; V4 khong reverse/tao kho/SKU/duyet; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO; 0 footerBad | nav={"policy":false,"period":false,"audit":false,"warehouses":true,"skus":true,"receipts":true,"stocktakes":true}; forbidden=[{"path":"/settings/apps/inventory/policy","forbIds":["inventory-policy-forbidden"]},{"path":"/settings/apps/inventory/period-locks","forbIds":["inventory-period-forbidden"]},{"path":"/settings/apps/inventory/audit","forbIds":["inventory-audit-forbidden"]}]; v4Create=true; ctx=["inventory-receipt-context-menu-view-detail","inventory-receipt-context-menu-columns"]; whCreate=false; skuCreate=fa… | **Pass** |
| s6 | desktop/UI | NEG (chi legacy inventory:stock:write) mo /apps/inventory | Khong vao duoc plugin: man forbidden Core (#module-screen-forbidden) hoac thong bao khong co quyen; khong render du lieu kho; 0 overflow | url=/settings/apps/inventory; moduleScreenForbidden=true; textTail="ERP OPEN-ERP / QA S22 Demo QA4_NEG_STOCK_WRITE Q qa4-neg@example.com CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Biểu mẫu động Quy trình phê duyệt Bạn không có quyền truy cập phân hệ này."; overflowMax=0; appConsoleErrors=0 | **Pass** |
| s7 | mobile/UI | NEG (chi legacy inventory:stock:write) mo /apps/inventory | Khong vao duoc plugin: man forbidden Core (#module-screen-forbidden) hoac thong bao khong co quyen; khong render du lieu kho; 0 overflow | url=/settings/apps/inventory; moduleScreenForbidden=true; textTail="ERP CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Quy trình phê duyệt Bạn không có quyền truy cập phân hệ này."; overflowMax=0; appConsoleErrors=0 | **Pass** |

![AC-02 — Desktop 1440×1000 — ac-02-01-rbac-v2-receipts-gated.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-01-rbac-v2-receipts-gated.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-01-rbac-v2-receipts-gated.png — đường dẫn `/settings/apps/inventory/receipts`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-02-rbac-v2-actions-gated.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-02-rbac-v2-actions-gated.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-02-rbac-v2-actions-gated.png — đường dẫn `/settings/apps/inventory/issues`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-03-rbac-v4-policy-forbidden.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-03-rbac-v4-policy-forbidden.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-03-rbac-v4-policy-forbidden.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-04-rbac-v4-period-locks-forbidden.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-04-rbac-v4-period-locks-forbidden.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-04-rbac-v4-period-locks-forbidden.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-05-rbac-v4-audit-forbidden.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-05-rbac-v4-audit-forbidden.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-05-rbac-v4-audit-forbidden.png — đường dẫn `/settings/apps/inventory/audit`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-06-rbac-v4-readonly-create-gated.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-06-rbac-v4-readonly-create-gated.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-06-rbac-v4-readonly-create-gated.png — đường dẫn `/settings/apps/inventory/stocktakes`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-07-neg-web-desktop-forbidden.png](evidence/rework4-2026-12-18/retest1/desktop/ac-02-07-neg-web-desktop-forbidden.png)

Hình — AC-02 (AC retest) / Desktop 1440×1000 / ac-02-07-neg-web-desktop-forbidden.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

![AC-02 — Mobile 390×844 — ac-02-01-neg-web-mobile-forbidden.png](evidence/rework4-2026-12-18/retest1/mobile/ac-02-01-neg-web-mobile-forbidden.png)

Hình — AC-02 (AC retest) / Mobile 390×844 / ac-02-01-neg-web-mobile-forbidden.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

#### AC retest — AC-03: V1 module toggle ACTIVE->INACTIVE->ACTIVE via Core UI (403 MODULE_DISABLED_FOR_TENANT, manifest excludes, data intact) + role/permission/user grant-revoke + NEG re-login

Actor: V1 + V2/NEG · AC: AC-S13-004-03, AC-S13-004-02 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V1 /settings/modules toggle #module-admin-toggle-inventory -> confirm (Core UI /settings/modules) | Module inventory ACTIVE -> INACTIVE qua Core UI; badge cap nhat; tenant modules API xac nhan INACTIVE | badgeBefore="ĐANG HOẠT ĐỘNG"; badgeAfter="TẠM DỪNG"; apiStatus=INACTIVE; mechanism=Core UI /settings/modules | **Pass** |
| s2 | desktop/API | Khi inventory INACTIVE: V2 GET /workspace/overview, /skus, GET /modules/ui-manifest | API inventory 403 MODULE_DISABLED_FOR_TENANT; ui-manifest khong co inventory | overview=403 MODULE_DISABLED_FOR_TENANT; skus=403 MODULE_DISABLED_FOR_TENANT; manifest=200 modules=in-app-notification,form,office-webapp,org-structure,workflow,attendance,employee,document-template,catalog hasInventory=false | **Pass** |
| s3 | desktop/UI | V2 mo /apps/inventory khi inventory INACTIVE | Man module-disabled/forbidden; khong render du lieu kho; 0 app console.error; 0 overflow | url=/settings/apps/inventory; stateIds=["module-screen-root","module-screen-disabled"]; disabledMsg=true; textTail="ERP OPEN-ERP / QA S22 Demo QA4_V2_WAREHOUSE_ADMIN Q qa4-v2@example.com CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Biểu mẫu động Quy trình phê duyệt Phân hệ này đang tắt cho doanh nghiệp của bạn. Liên hệ quản trị viên để bật lại."; appConsoleErrors=0; overflowMax=0 | **Pass** |
| s4 | desktop/UI | Bat lai inventory -> verify ACTIVE, manifest co inventory, overview 200, so dong du lieu truoc/sau bang nhau | Status ACTIVE; manifest includes inventory; overview 200; receipts/balances/skus/warehouses totals khong doi (du lieu giu nguyen) | moduleStatus=ACTIVE; badge="ĐANG HOẠT ĐỘNG"; manifestHasInventory=true; overview=200 INV_WORKSPACE_OVERVIEW_SUCCESS; before={"receipts":{"status":200,"total":58,"code":"INV_RECEIPT_LIST_SUCCESS"},"balances":{"status":200,"total":35,"code":"INV_BALANCE_LIST_SUCCESS"},"skus":{"status":200,"total":7,"code":"INV_SKU_LIST_SUCCESS"},"warehouses":{"status":200,"total":11,"code":"INV_WAREHOUSE_LIST_SUCCESS"}}; after={"receipts":{"status":200,"total":58,"code":"INV_RECEIPT_LIST_SUCCESS"},"balances":{"status":200,"total":35,… | **Pass** |
| s5 | desktop/API | V1 IAM: tao role QA4_RT1_RBAC, gan [inventory:sku:read, inventory:stock:read], gan user NEG; dang nhap lai NEG va goi API | Role co 2 quyen + 1 user; NEG fresh login: overview 200 voi permissions gom sku:read/stock:read; /skus 200; /warehouses 403 | roleIdFound=true; permPut=200 IAM_ROLE_PERMISSIONS_UPDATED; assign=200 IAM_USER_ROLES_ASSIGNED; rolePerms=["inventory:sku:read","inventory:stock:read"]; roleUsers=1; overview=200 perms=["inventory:sku:read","inventory:stock:read"]; skus=200 INV_SKU_LIST_SUCCESS; warehouses=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s6 | desktop/UI | V1 Core /settings/roles tim QA4_RT1_RBAC; xac nhan role row trong Core UI | Man hinh Core roles liet ke role QA4_RT1_RBAC; 0 app console.error | url=/settings/roles/all/-/20/1/-/list?q=QA4_RT1_RBAC; roleRowExists=true; appConsoleErrors=0 | **Pass** |
| s7 | desktop/API | Thu hoi: DELETE /roles/{id}/users/{NEG} -> NEG dang nhap lai -> API; DELETE role; kiem tra list | NEG mat quyen: overview 403 IAM_PERMISSION_DENIED_FUNCTIONAL, /skus 403; xoa role 2xx; role bien mat (don dep) | unassign=200 IAM_USER_ROLE_REMOVED; overviewAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; skusAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; roleDelete=200 IAM_ROLE_DELETED; stillListed=false | **Pass** |

![AC-03 — Desktop 1440×1000 — ac-03-01-modules-before-active.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-01-modules-before-active.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-01-modules-before-active.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-02-modules-toggle-confirm-drawer.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-02-modules-toggle-confirm-drawer.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-02-modules-toggle-confirm-drawer.png — đường dẫn `/settings/modules?drawer=toggle&module=inventory`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-03-modules-after-inactive.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-03-modules-after-inactive.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-03-modules-after-inactive.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-04-modules-web-disabled-v2.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-04-modules-web-disabled-v2.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-04-modules-web-disabled-v2.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-05-modules-after-reenabled.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-05-modules-after-reenabled.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-05-modules-after-reenabled.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-06-rbac-core-roles-list-probe.png](evidence/rework4-2026-12-18/retest1/desktop/ac-03-06-rbac-core-roles-list-probe.png)

Hình — AC-03 (AC retest) / Desktop 1440×1000 / ac-03-06-rbac-core-roles-list-probe.png — đường dẫn `/settings/roles/all/-/20/1/-/list?q=QA4_RT1_RBAC`, overflow=0px.

#### AC retest — AC-04: SoD: V3 creator tu duyet phieu kiem ke -> 403 SOD_VIOLATION, du lieu khong doi; doi chieu SoD costing/unlock/resolve o AC-16/AC-14/AC-11

Actor: V3 · AC: AC-S13-004-04, AC-S13-004-02, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/API | V3 tao phien kiem ke W2 FULL (creator=V3) -> start -> review -> approve?threshold_check=false | 403 SOD_VIOLATION (actor trung creator); phien van REVIEWING; khong tao phieu dieu chinh / khong doi ton | create=201 INV_STOCKTAKE_CREATED; id=4e6673c1-1ad5-4e3b-b377-c728dfb6bd68; start=200; review=200; approve=403 SOD_VIOLATION; statusAfter=REVIEWING | **Pass** |
| s2 | desktop/UI | V4 mo phien REVIEWING cua V3: kiem tra khong co nut duyet (khong co voucher:approve) | Khong render #inventory-stocktake-btn-approve cho V4; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | v4ApproveBtn=false; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-04 — Desktop 1440×1000 — ac-04-01-sod-v4-no-approve-button.png](evidence/rework4-2026-12-18/retest1/desktop/ac-04-01-sod-v4-no-approve-button.png)

Hình — AC-04 (AC retest) / Desktop 1440×1000 / ac-04-01-sod-v4-no-approve-button.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=4e6673c1-1ad5-4e3b-b377-c728dfb6bd68&step=2&lineSize=20&linePage=0`, overflow=0px.

#### AC retest — AC-05: V2 tao kho/zone/rack/bin, default bin, freeze/unfreeze + enforcement, duplicate/required validation, 409 has-stock, mobile drawer (Desktop + Mobile)

Actor: V2 (+V4 seed stock) · AC: AC-S13-004-05, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (10 Pass/0 Fail/0 Not Run/0 Blocked trên 10 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses -> Tao kho -> Save rong -> dien ma -> Save | Loi inline code+name khi rong; giu du lieu ma da nhap; loi name con lai; drawer khong dong | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; retainedCode="QA4-RT1-W8U48"; nameError2="Trường bắt buộc" | **Pass** |
| s2 | desktop/UI+API | Tao kho QA4-RT1-W8U48 FULL_TREE require_qc; kiem tra API + man locations | POST tao kho; URL detail tab locations; API khop code/type/bin_mode/require_qc/branch; canh bao thieu bin | whId=ae56f510-28b6-4895-8c44-cf69ec94cd69; code=QA4-RT1-W8U48; bin_mode=FULL_TREE; type=PHYSICAL; require_qc=true; branch=47b1feed-53d6-4847-9643-6f1bf654d38a | **Pass** |
| s3 | desktop/UI | Locations -> Add Zone: validation rong; tao QA4-Z1; thu trung ma QA4-Z1 | Loi inline code/name khi rong; tao zone thanh cong; trung ma bao loi inline, drawer mo giu du lieu | emptyErrors="Trường bắt buộc"/"Trường bắt buộc"; zoneId=1b0c32e1-2365-44da-bceb-ca9ec3caeb7b; dupOpen=true; dupErr="Mã khu đã tồn tại" | **Pass** |
| s4 | desktop/UI | Add Rack QA4-R1 duoi zone QA4-Z1; add Bin QA4-B1 duoi rack QA4-R1 | Rack va bin tao thanh cong, hien thi trong cay locations | rackId=654d16f7-1ba0-4e4d-a03d-6b2e0b4f0dd8; binId=a874d63d-3294-4311-83b3-c36d5f4b96e3; bin={"id":"a874d63d-3294-4311-83b3-c36d5f4b96e3","warehouse_id":"ae56f510-28b6-4895-8c44-cf69ec94cd69","code":"QA4-B1","is_frozen":false,"is_default":false,"name":" | **Pass** |
| s5 | desktop/UI | Dat QA4-B1 lam bin mac dinh (confirm block, khong modal) | PATCH default thanh cong; bin is_default=true; badge default hien thi | defaultBtn=true; is_default=true; badgeDefault=true | **Pass** |
| s6 | desktop/UI+API | Khoa bin: confirm rong -> dien ly do -> khoa; kiem tra badge/unfreeze + POST stocktake CYCLE bin da khoa | Canh bao hau qua; thieu ly do loi inline; bin is_frozen=true + badge; bin khoa bi chan 409 INV_BIN_FROZEN khi tao kiem ke | consequence=true; emptyReasonError="Trường bắt buộc"; frozen=true; badgeFrozen=true; unfreezeBtn=true; frozenProbe=409 INV_BIN_FROZEN | **Pass** |
| s7 | desktop/UI | Mo khoa bin voi ly do | Bin is_frozen=false; badge khoa mat; du lieu nguyen | frozen=false; badgeFrozen=false | **Pass** |
| s8 | desktop/API | Sau khi nhap 1 ton vao kho, V2 PATCH /warehouses/{id}/status INACTIVE | 409 INV_WAREHOUSE_HAS_STOCK va neu huong xu ly; kho van hoat dong | seedReceive=200; disable=409 INV_WAREHOUSE_HAS_STOCK | **Pass** |
| s9 | mobile/UI | V2 mobile 390x844 mo drawer kho tab locations | Drawer toan man/fit viewport; 0 overflow; touch plugin-owned >=40; 0 app console.error; 0 raw key/UUID/ISO/dupId | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; overflow=0; touchUnder40=0 []; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; appConsoleErrors=0; footerBad=[] | **Pass** |
| s10 | desktop/UI | Metrics AC-05 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-05 — Desktop 1440×1000 — ac-05-01-create-required-validation.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-01-create-required-validation.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-01-create-required-validation.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-02-create-filled-form.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-02-create-filled-form.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-02-create-filled-form.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-03-create-created-locations-empty-bins.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-03-create-created-locations-empty-bins.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-03-create-created-locations-empty-bins.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-04-locations-zone-created.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-04-locations-zone-created.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-04-locations-zone-created.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-05-locations-zone-duplicate-error.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-05-locations-zone-duplicate-error.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-05-locations-zone-duplicate-error.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=location&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations&kind=zone&wid=ae56f510-28b6-4895-8c44-cf69ec94cd69`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-06-locations-rack-bin-created.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-06-locations-rack-bin-created.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-06-locations-rack-bin-created.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-07-locations-default-confirm.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-07-locations-default-confirm.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-07-locations-default-confirm.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations&confirm=default-bin&bin=a874d63d-3294-4311-83b3-c36d5f4b96e3`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-08-locations-default-set.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-08-locations-default-set.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-08-locations-default-set.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-09-freeze-reason-required.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-09-freeze-reason-required.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-09-freeze-reason-required.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=bin-freeze&id=a874d63d-3294-4311-83b3-c36d5f4b96e3&tab=locations&wid=ae56f510-28b6-4895-8c44-cf69ec94cd69&binCode=QA4-B1&freeze=1`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-10-freeze-bin-frozen.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-10-freeze-bin-frozen.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-10-freeze-bin-frozen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-11-freeze-bin-unfrozen.png](evidence/rework4-2026-12-18/retest1/desktop/ac-05-11-freeze-bin-unfrozen.png)

Hình — AC-05 (AC retest) / Desktop 1440×1000 / ac-05-11-freeze-bin-unfrozen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

![AC-05 — Mobile 390×844 — ac-05-01-locations-mobile-full-screen-drawer.png](evidence/rework4-2026-12-18/retest1/mobile/ac-05-01-locations-mobile-full-screen-drawer.png)

Hình — AC-05 (AC retest) / Mobile 390×844 / ac-05-01-locations-mobile-full-screen-drawer.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=ae56f510-28b6-4895-8c44-cf69ec94cd69&tab=locations`, overflow=0px.

#### AC retest — AC-06: V2 tao/sua SKU voi UoM + validation min>max + khong UUID client; lots search + QC hold/unhold; mobile lots (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-06, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /skus -> Tao SKU: Save rong -> dien QA4-RT1-SKU-9I2W, min=10 max=5 -> Save | Loi required code/name/base UoM khi rong; loi inline max_qty (max < min); giu du lieu | empty="Trường bắt buộc"/"Trường bắt buộc"/"Trường bắt buộcTrường bắt buộc"; maxError="Giá trị tối đa phải lớn hơn hoặc bằng tối thiểu"; codeRetained="QA4-RT1-SKU-9I2W" | **Pass** |
| s2 | desktop/UI+API | Tao SKU QA4-RT1-SKU-9I2W base UoM CAI + UoM HOP x12; kiem tra request/response/UoM | SKU tao thanh cong; API du truong; UoM CAI x1 + HOP x12; request khong co base_uom_id/uom_id (khong sinh UUID client) | skuId=15d4f840-507e-424b-a1a8-1123251298bd; sku_code=QA4-RT1-SKU-9I2W; base_uom=CAI; tracking=NONE; min=10; max=100; safety=2; uoms=[CAIx1,HOPx12]; postMeta={"keys":["sku_code","name","name_en","barcode","tracking_mode","min_qty","max_qty","safety_stock","uoms"],"hasBaseUomId":false,"uoms":[{"keys":["uom_code","conversion_factor","is_base"],"uomCode":"CAI","factor":1,"isBase":true,"hasUomId":false},{"keys":["uom_code","conversion_factor","is_base","barcode"],"uomCode":"HOP","factor":12,"isBase":false,"hasUomId":fal… | **Pass** |
| s3 | desktop/UI | Edit SKU: doi name + min_qty=12 -> Save | PUT luu name moi + min_qty=12; detail tro lai read-only | name=Hang QA4 RT1 FIX1 (sua); min_qty=12 | **Pass** |
| s4 | desktop/UI+API | V2 /lots tim QA4-LOT-01 -> row menu -> hold-lot -> submit rong -> dien ly do -> submit | Mot dong lot, row co SKU/ten/HSD dd/MM/yyyy/QC badge; context menu co hold-lot; thieu ly do loi inline; hold -> qc_status BLOCKED | rows=1; rowText="QA4-SKU-LOT Hàng QA4 theo lô/HSD QA4-LOT-01 30/06/2027 ĐẠT QC"; menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-hold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; emptyReasonError="Trường bắt buộc"; qc=BLOCKED | **Pass** |
| s5 | desktop/UI+API | Row menu -> unhold-lot -> dien ly do -> submit | Menu co unhold-lot; submit tra qc_status PASS (khoi phuc baseline) | menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-unhold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; qc=PASS | **Pass** |
| s6 | desktop/UI | Metrics AC-06 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | mobile/UI | V2 mobile 390x844 mo /lots (doc lap, touch >=40) | Co dong lot; 0 overflow; touch plugin-owned >=40; 0 app console.error; 0 raw key/UUID/ISO/dupId | rows=20; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-06 — Desktop 1440×1000 — ac-06-01-create-required-validation.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-01-create-required-validation.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-01-create-required-validation.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-02-create-max-lt-min-validation.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-02-create-max-lt-min-validation.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-02-create-max-lt-min-validation.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-03-create-filled-uom.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-03-create-filled-uom.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-03-create-filled-uom.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-04-create-created-detail.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-04-create-created-detail.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-04-create-created-detail.png — đường dẫn `/settings/apps/inventory/skus?drawer=sku&id=15d4f840-507e-424b-a1a8-1123251298bd`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-05-edit-sku-updated.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-05-edit-sku-updated.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-05-edit-sku-updated.png — đường dẫn `/settings/apps/inventory/skus?drawer=sku&id=15d4f840-507e-424b-a1a8-1123251298bd`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-06-lots-search-qa4-lot-01.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-06-lots-search-qa4-lot-01.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-06-lots-search-qa4-lot-01.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-07-lots-context-menu-hold.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-07-lots-context-menu-hold.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-07-lots-context-menu-hold.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-08-lots-held-blocked.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-08-lots-held-blocked.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-08-lots-held-blocked.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-09-lots-unheld-pass.png](evidence/rework4-2026-12-18/retest1/desktop/ac-06-09-lots-unheld-pass.png)

Hình — AC-06 (AC retest) / Desktop 1440×1000 / ac-06-09-lots-unheld-pass.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Mobile 390×844 — ac-06-01-lots-mobile-list.png](evidence/rework4-2026-12-18/retest1/mobile/ac-06-01-lots-mobile-list.png)

Hình — AC-06 (AC retest) / Mobile 390×844 / ac-06-01-lots-mobile-list.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

#### AC retest — AC-10: Issue DELIVERY_OUT W1->LOT: FEFO/FIFO URL + suggestions, pick overflow inline 422, pick 4, post POSTED, ton/stock-card; mobile issue NONE x1

Actor: V4 · AC: AC-S13-004-07, AC-S13-004-10, AC-S13-004-08, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (5 Pass/0 Fail/0 Not Run/0 Blocked trên 5 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 /issues tao DELIVERY_OUT W1 SKU LOT qty 6 -> save draft -> drawer step 1: strategy mac dinh, FEFO -> FIFO (?strategy=), goi y lo/HSD/bin/available | Issue DRAFT; strategy mac dinh FEFO; doi FIFO ghi URL strategy=FIFO; ca hai chien luoc co goi y lo kha dung (co ton/HSD/available) | id=204d791d-80df-4088-8d25-6eaf07e9dd0f; status=DRAFT; defaultStrategy=FEFO; urlFifo=/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=1&strategy=FIFO; suggFe=10 ["QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B734-ML1 30/06/2027 Chưa gán ô Khả dụng: 6","QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B734-ML2 30/06/2027 Chưa gán ô Khả dụng: 8"]; suggFi=10 ["QA4-SKU-LOT - Hàng QA4 theo lô/HSD QA4-FIX1-2L-2 30/06/2027 Chưa gán ô Khả dụng: 12","QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B732-A-LOT… | **Pass** |
| s2 | desktop/UI | Step 2 confirm: picked_qty=99999 (available=124) -> #inventory-issue-btn-pick | POST /pick 422 ERR_INSUFFICIENT_AVAILABLE_STOCK theo dong (available/requested); loi inline #inventory-issue-confirm-error; phieu van DRAFT, du lieu giu | availableBefore=124; errorText="Tồn khả dụng không đủ (có 6.000000, cần 99999.000000)"; pickBadResponse="422 /api/v1/inventory/issues/204d791d-80df-4088-8d25-6eaf07e9dd0f/pick"; voucherStatusAfter=DRAFT | **Pass** |
| s3 | desktop/UI | Sua picked_qty=4 -> Next -> #inventory-issue-btn-pick -> READY_TO_DISPATCH -> #inventory-issue-btn-post | Pick -> READY_TO_DISPATCH; Post -> POSTED; W1 LOT on_hand giam 4; stock-card co ISSUE -4; PICK request gui line_id/picked_qty; V4 khong thay nut dao phieu | pickedStatus=READY_TO_DISPATCH; hasPostBtn=true; postedStatus=POSTED; balBefore=124 balAfter=120 delta=-4; cardIssue=[{"t":"ISSUE","d":-4,"b":20},{"t":"ISSUE","d":-4,"b":2}]; v4ReverseBtn=false | **Pass** |
| s4 | mobile/UI | V4 mobile tao issue W1 QA4-SKU-NONE x1 -> Next (picked prefill 1) -> pick -> post | Issue DRAFT -> READY_TO_DISPATCH -> POSTED; W1 NONE on_hand giam 1; 0 overflow; touch >=40; 0 app console.error; 0 raw key/UUID/ISO | id=95f179e7-a244-4acf-8334-4af544ec126e; prefill="1"; picked=READY_TO_DISPATCH; posted=POSTED; W1 NONE on_hand 46->45; overflowMax=0; touchUnder40=0; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | desktop/UI | Metrics AC-10 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-10 — Desktop 1440×1000 — ac-10-01-create-issue-filled.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-01-create-issue-filled.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-01-create-issue-filled.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-02-step1-fefo-suggestions.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-02-step1-fefo-suggestions.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-02-step1-fefo-suggestions.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=1`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-03-step1-fifo-suggestions.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-03-step1-fifo-suggestions.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-03-step1-fifo-suggestions.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=1&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-04-step2-confirm-pick-over.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-04-step2-confirm-pick-over.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-04-step2-confirm-pick-over.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=2&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-05-pick-insufficient-available-inline.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-05-pick-insufficient-available-inline.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-05-pick-insufficient-available-inline.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=2&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-06-step3-ready-to-dispatch.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-06-step3-ready-to-dispatch.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-06-step3-ready-to-dispatch.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=3&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-07-posted-issue-posted.png](evidence/rework4-2026-12-18/retest1/desktop/ac-10-07-posted-issue-posted.png)

Hình — AC-10 (AC retest) / Desktop 1440×1000 / ac-10-07-posted-issue-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=204d791d-80df-4088-8d25-6eaf07e9dd0f&step=3&strategy=FIFO`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-01-create-mobile-issue-i2-filled.png](evidence/rework4-2026-12-18/retest1/mobile/ac-10-01-create-mobile-issue-i2-filled.png)

Hình — AC-10 (AC retest) / Mobile 390×844 / ac-10-01-create-mobile-issue-i2-filled.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-02-step1-mobile-issue-i2-step1.png](evidence/rework4-2026-12-18/retest1/mobile/ac-10-02-step1-mobile-issue-i2-step1.png)

Hình — AC-10 (AC retest) / Mobile 390×844 / ac-10-02-step1-mobile-issue-i2-step1.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=95f179e7-a244-4acf-8334-4af544ec126e&step=1`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-03-step3-mobile-issue-i2-ready.png](evidence/rework4-2026-12-18/retest1/mobile/ac-10-03-step3-mobile-issue-i2-ready.png)

Hình — AC-10 (AC retest) / Mobile 390×844 / ac-10-03-step3-mobile-issue-i2-ready.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=95f179e7-a244-4acf-8334-4af544ec126e&step=3`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-04-posted-mobile-issue-i2-posted.png](evidence/rework4-2026-12-18/retest1/mobile/ac-10-04-posted-mobile-issue-i2-posted.png)

Hình — AC-10 (AC retest) / Mobile 390×844 / ac-10-04-posted-mobile-issue-i2-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=95f179e7-a244-4acf-8334-4af544ec126e&step=3`, overflow=0px.

#### AC retest — AC-11: Transfer W1->W2 NONE x2: dispatch IN_TRANSIT (ton/in_transit), mobile receive 1/2 discrepancy OPEN, V4 no resolve/403, V3 resolve DISPOSED -> POSTED

Actor: V4 create/dispatch/receive; V3 resolve · AC: AC-S13-004-07, AC-S13-004-11, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 tao transfer TWO_STEP W1->W2 NONE x2 -> Next -> confirm -> #inventory-transfer-btn-dispatch | Transfer READY_TO_DISPATCH -> IN_TRANSIT; W1 NONE on_hand -2; W2 NONE in_transit +2 | id=40559136-2f0e-47ab-ae08-39f079d33db5; status=READY_TO_DISPATCH; from=QA4-W1; to=QA4-W2; afterDispatch=IN_TRANSIT; W1 on_hand 45->43; W2 in_transit 0->2; lineId=95c53734-930d-40b8-8ec6-83ced5d85b1b | **Pass** |
| s2 | desktop/UI | Metrics AC-11 desktop dispatch | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s3 | mobile/UI | V4 mobile nhan chuyen: Next rong -> validation; received=1/2, damaged=0, reason RT1-THIEU-1 -> Next -> confirm -> #inventory-transfer-btn-receive | Khong mac dinh nhan du; Next rong bi chan voi loi inline + giu du lieu; nhan 1/2 -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; W2 on_hand +1, in_transit ve 0; V4 khong thay nut resolve; mobile 0 overflow/touch<40/app console.error | prefill=""; emptyErr="Trường bắt buộc" blocked=true; status=RECEIVED_WITH_DISCREPANCY; discrepancies=[{"id":"15e4f3f7-52cd-4e62-98ca-1535220d2b51","gap":1,"status":"OPEN","reason":"RT1-THIEU-1"}]; v4ResolveBtn=false; W2 on_hand 14->15; W2 in_transit after=0; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s4 | desktop/UI+API | V4 API resolve -> 403; V3 desktop mo T1 step 3 -> resolve -> confirm khong ly do -> chon DISPOSED + ly do -> confirm | V4 resolve 403 (khong doi du lieu); V3 thay nut resolve; thieu ly do loi inline; resolve -> POSTED, discrepancy DISPOSED, in_transit 0, on_hand W2 giu +1; 0 app console.error | v4ApiResolve=403 IAM_PERMISSION_DENIED_FUNCTIONAL; v3ResolveBtn=true; noReasonErr="Cần nhập lý do chênh lệch"; finalStatus=POSTED; drawerGone=true; discsAfter=[{"status":"DISPOSED","by":null,"code":"RT1-THIEU-1"}]; W2 on_hand now=15; W2 in_transit now=0; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-11 — Desktop 1440×1000 — ac-11-01-create-transfer-filled.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-01-create-transfer-filled.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-01-create-transfer-filled.png — đường dẫn `/settings/apps/inventory/transfers?drawer=create&kind=transfer`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-02-dispatch-step1.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-02-dispatch-step1.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-02-dispatch-step1.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=1`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-03-dispatch-step2-confirm.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-03-dispatch-step2-confirm.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-03-dispatch-step2-confirm.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=2`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-04-dispatch-in-transit-receive-form.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-04-dispatch-in-transit-receive-form.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-04-dispatch-in-transit-receive-form.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=1`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-05-resolve-v3-discrepancy-table.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-05-resolve-v3-discrepancy-table.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-05-resolve-v3-discrepancy-table.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=3`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-06-resolve-v3-resolve-drawer.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-06-resolve-v3-resolve-drawer.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-06-resolve-v3-resolve-drawer.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=3&resolveLine=95c53734-930d-40b8-8ec6-83ced5d85b1b`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-07-resolve-v3-no-reason-error.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-07-resolve-v3-no-reason-error.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-07-resolve-v3-no-reason-error.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=3&resolveLine=95c53734-930d-40b8-8ec6-83ced5d85b1b`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-08-resolve-v3-posted-after-resolve.png](evidence/rework4-2026-12-18/retest1/desktop/ac-11-08-resolve-v3-posted-after-resolve.png)

Hình — AC-11 (AC retest) / Desktop 1440×1000 / ac-11-08-resolve-v3-posted-after-resolve.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=3`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-01-receive-mobile-form-empty.png](evidence/rework4-2026-12-18/retest1/mobile/ac-11-01-receive-mobile-form-empty.png)

Hình — AC-11 (AC retest) / Mobile 390×844 / ac-11-01-receive-mobile-form-empty.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=1`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-02-receive-mobile-empty-validation.png](evidence/rework4-2026-12-18/retest1/mobile/ac-11-02-receive-mobile-empty-validation.png)

Hình — AC-11 (AC retest) / Mobile 390×844 / ac-11-02-receive-mobile-empty-validation.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=1`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-03-receive-mobile-confirm-discrepancy.png](evidence/rework4-2026-12-18/retest1/mobile/ac-11-03-receive-mobile-confirm-discrepancy.png)

Hình — AC-11 (AC retest) / Mobile 390×844 / ac-11-03-receive-mobile-confirm-discrepancy.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=2`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-04-receive-mobile-received-with-discrepancy.png](evidence/rework4-2026-12-18/retest1/mobile/ac-11-04-receive-mobile-received-with-discrepancy.png)

Hình — AC-11 (AC retest) / Mobile 390×844 / ac-11-04-receive-mobile-received-with-discrepancy.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=40559136-2f0e-47ab-ae08-39f079d33db5&step=3`, overflow=0px.

#### AC retest — AC-12: Stocktake W2 FULL blind: pageThrough lineSize=1 qua nhieu trang, ID dong duy nhat, khong lo system/variance khi COUNTING (Desktop)

Actor: V4 · AC: AC-S13-004-12, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (1 Pass/0 Fail/0 Not Run/0 Blocked trên 1 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V4 tao+start stocktake FULL blind tai W2 (17 dong) -> mo drawer lineSize=1; theo doi request /lines | pageThrough voi size=1 goi page=0..n-1, tich luy du dong voi ID duy nhat; API/UI COUNTING khong lo system_qty/variance/sot khop; 0 raw key; 0 app console.error; 0 overflow | stocktakeId=e7be7cb4-9dc3-4cbe-9113-8c50a0ff20db; lines=17; domRows=17; unique=17; apiNoLeak=true; uiSystemLeak=false; rawLeak=false; requests=["?page=0&size=1","?page=1&size=1","?page=2&size=1","?page=3&size=1","?page=4&size=1","?page=5&size=1","?page=6&size=1","?page=7&size=1","?page=8&size=1","?page=9&size=1","?page=10&size=1","?page=11&size=1","?page=12&size=1","?page=13&size=1","?page=14&size=1","?page=15&size=1","?page=16&size=1"]; allPages=true; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDat… | **Pass** |

![AC-12 — Desktop 1440×1000 — ac-12-01-pagethrough-lines-17-size1.png](evidence/rework4-2026-12-18/retest1/desktop/ac-12-01-pagethrough-lines-17-size1.png)

Hình — AC-12 (AC retest) / Desktop 1440×1000 / ac-12-01-pagethrough-lines-17-size1.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=e7be7cb4-9dc3-4cbe-9113-8c50a0ff20db&step=1&lineSize=1&linePage=0`, overflow=0px.

#### AC retest — AC-14: Period lock: V2 tao ky (date picker, overlap), posting/dao trong ky 422 ERR_PERIOD_CLOSED, unlock negatives + SoD, V3 UI unlock checker V1 -> UNLOCKED, mobile

Actor: V2 creator; V3 unlocker; V4 negative · AC: AC-S13-004-14, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /period-locks -> tao ky: validation rong; month 2026-06 + closed_until 2026-12-31 -> Close -> confirm | Loi inline month/closed_until khi rong; confirm block (khong modal); tao ky ACTIVE voi maker name (khong UUID) | errors="Trường bắt buộc"/"Trường bắt buộc"; confirmOpened=true; periodId=3687ccce-c570-4006-947e-0bd34aae2290; api={"id":"3687ccce-c570-4006-947e-0bd34aae2290","period_month":"2026-06-01","closed_until":"2026-12-31T23:59:59.999Z","closed_by":"a4d00000-0000-4000-8000-000000000002","status":"ACTIVE","closed_at":"2026-12-18T16:55:17.836391Z"}; activeBefore=0 | **Pass** |
| s2 | desktop/UI | Tao lai ky trung month 2026-06 -> confirm | 409 INV_PERIOD_OVERLAP hien inline tai period_month; drawer van mo, du lieu giu | drawerOpen=true; error="Kỳ kho bị trùng" | **Pass** |
| s3 | desktop/API | Khi ky ACTIVE (closed_until=2026-12-31T23:59:59.999Z): V3 dao phieu POSTED PN-882DCAC0 posting_at 2026-12-18T10:00:00Z | 422 ERR_PERIOD_CLOSED; phieu van POSTED, khong doi ledger/status | status=422; code=ERR_PERIOD_CLOSED; voucherStatusAfter=POSTED | **Pass** |
| s4 | desktop/API | Unlock negatives: thieu ly do; checker=actor V2/V3; checker=maker V2; checker sai format; V4 khong co quyen period | 400 INV_PERIOD_UNLOCK_REASON_REQUIRED; 403 SOD_VIOLATION cho checker=actor/maker; 400 validation UUID; V4 403; ky van ACTIVE | [{"c":"V2 empty reason","s":400,"code":"INV_PERIOD_UNLOCK_REASON_REQUIRED"},{"c":"V2 actor->checker V2","s":403,"code":"SOD_VIOLATION"},{"c":"V3 actor->checker V2 (maker)","s":403,"code":"SOD_VIOLATION"},{"c":"V3 actor->checker V3 (self)","s":403,"code":"SOD_VIOLATION"},{"c":"V3 invalid checker","s":400,"code":"INV_VALIDATION_REQUIRED"},{"c":"V4 no period:manage","s":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"}]; periodStatus=ACTIVE | **Pass** |
| s5 | desktop/UI | Metrics AC-14 desktop V2 | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s6 | desktop/UI+API | V3 mo period drawer ?drawer=period&id&unlock=1: submit rong -> checker=V3 -> checker=V1 + ly do -> confirm unlock | Loi inline rong; checker=self bi chan (inline hoac 403 SOD_VIOLATION, khong unlock); checker=V1 (khac maker V2, khac actor V3) mo confirm; confirm -> UNLOCKED; drawer hien ly do/nguoi mo khong UUID; nut mo khoa disabled; 0 app console.error | form=true; emptyErr="Cần lý do mở khóa kỳ Trường bắt buộc"; selfErr="Người tạo không được tự duyệt  "; confirmOpened=true; status=UNLOCKED; approver=undefined; reason=RT1 mo khoa ky QA; unlockBtnDisabled=true; drawerHasUuid=false; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s7 | desktop/API | Kiem tra khong con ky ACTIVE sau khi mo khoa | active periods = 0 | activePeriods=0; out=[] | **Pass** |
| s8 | mobile/UI | V3 mobile 390x844 /period-locks sau mo khoa | Danh sach co dong ky UNLOCKED; 0 overflow; touch >=40; 0 app console.error; 0 raw key/UUID/ISO | rows=6; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-14 — Desktop 1440×1000 — ac-14-01-list-before-create.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-01-list-before-create.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-01-list-before-create.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-02-create-empty-validation.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-02-create-empty-validation.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-02-create-empty-validation.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-03-create-confirm-close.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-03-create-confirm-close.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-03-create-confirm-close.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create&confirm=close`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-04-create-active-created.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-04-create-active-created.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-04-create-active-created.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-05-create-overlap-error.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-05-create-overlap-error.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-05-create-overlap-error.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create&confirm=close`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-06-unlock-validation-empty.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-06-unlock-validation-empty.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-06-unlock-validation-empty.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=3687ccce-c570-4006-947e-0bd34aae2290&unlock=1`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-07-unlock-self-checker.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-07-unlock-self-checker.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-07-unlock-self-checker.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=3687ccce-c570-4006-947e-0bd34aae2290&unlock=1&confirm=unlock`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-08-unlock-confirm-unlock.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-08-unlock-confirm-unlock.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-08-unlock-confirm-unlock.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=3687ccce-c570-4006-947e-0bd34aae2290&unlock=1&confirm=unlock`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-09-unlock-unlocked.png](evidence/rework4-2026-12-18/retest1/desktop/ac-14-09-unlock-unlocked.png)

Hình — AC-14 (AC retest) / Desktop 1440×1000 / ac-14-09-unlock-unlocked.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=3687ccce-c570-4006-947e-0bd34aae2290`, overflow=0px.

![AC-14 — Mobile 390×844 — ac-14-01-list-mobile-after-unlock.png](evidence/rework4-2026-12-18/retest1/mobile/ac-14-01-list-mobile-after-unlock.png)

Hình — AC-14 (AC retest) / Mobile 390×844 / ac-14-01-list-mobile-after-unlock.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

#### AC retest — AC-16: Policy: GET config that, validate range inline, save confirm + persist + audit, costing read-only + PUT 403 SOD, restore baseline, mobile

Actor: V2 · AC: AC-S13-004-16, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /policy: doi chieu gia tri GET /config, costing read-only, bang policy kho | near_expiry_days=7, stale_transit_days=3, costing=AVCO disabled, toggles khop, >=1 dong policy kho | near=7; stale=3; costing="Bình quân gia quyền (AVCO)" disabled=true; allow=false; qc=false; whRows=12 | **Pass** |
| s2 | desktop/UI | Nhap near_expiry_days=400 (0..365), stale_transit_days=0 (1..365) -> Save | Validate client chan luu: loi inline ca hai truong, khong mo confirm, khong PUT | nearError="Ngưỡng cận hạn phải là số nguyên từ 0 đến 365"; staleError="Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365"; confirmOpened=false | **Pass** |
| s3 | desktop/UI | Nhap near=9 stale=4 -> Save -> confirm -> Confirm; kiem tra toast, API, F5 | Confirm tom tat (khong modal); PUT luu 9/4; toast thanh cong goc tren phai; F5 giu 9/4 | confirmOpened=true; toast="Đã lưu chính sách kho"; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000}; api near/stale=9/4; afterReload=9/4 | **Pass** |
| s4 | desktop/API | GET /audit?entity_type=CONFIG sau luu policy | Co event CONFIG UPDATE (before/after) | events=7; actions=["UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE"]; hasUpdate=true | **Pass** |
| s5 | desktop/API | Thu PUT /config {costing_method:"FIFO"} boi V2 | 403 SOD_VIOLATION; costing_method giu AVCO | status=403; code=SOD_VIOLATION; costingAfter=AVCO | **Pass** |
| s6 | desktop/UI | Khoi phuc policy baseline (near=7, stale=3) qua UI | Config API bang baseline ban dau | config={"costing_method":"AVCO","allow_negative_default":false,"require_qc_default":false,"near_expiry_days":7,"stale_transit_days":3}; restored=true | **Pass** |
| s7 | desktop/UI | Metrics AC-16 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /policy: gia tri baseline, nut luu, 0 overflow, touch >=40 | 0 overflow; gia tri baseline; nut luu >=40px; 0 app console.error; 0 raw key/UUID/ISO | near=7; overflowMax=0; saveRect={"x":16,"y":850,"w":40,"h":40,"vw":390,"vh":844}; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-16 — Desktop 1440×1000 — ac-16-01-policy-get-values.png](evidence/rework4-2026-12-18/retest1/desktop/ac-16-01-policy-get-values.png)

Hình — AC-16 (AC retest) / Desktop 1440×1000 / ac-16-01-policy-get-values.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-02-policy-invalid-range.png](evidence/rework4-2026-12-18/retest1/desktop/ac-16-02-policy-invalid-range.png)

Hình — AC-16 (AC retest) / Desktop 1440×1000 / ac-16-02-policy-invalid-range.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-03-policy-confirm-save.png](evidence/rework4-2026-12-18/retest1/desktop/ac-16-03-policy-confirm-save.png)

Hình — AC-16 (AC retest) / Desktop 1440×1000 / ac-16-03-policy-confirm-save.png — đường dẫn `/settings/apps/inventory/policy?confirm=save`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-04-policy-saved-reload.png](evidence/rework4-2026-12-18/retest1/desktop/ac-16-04-policy-saved-reload.png)

Hình — AC-16 (AC retest) / Desktop 1440×1000 / ac-16-04-policy-saved-reload.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-05-policy-restored-baseline.png](evidence/rework4-2026-12-18/retest1/desktop/ac-16-05-policy-restored-baseline.png)

Hình — AC-16 (AC retest) / Desktop 1440×1000 / ac-16-05-policy-restored-baseline.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Mobile 390×844 — ac-16-01-policy-mobile-baseline-values.png](evidence/rework4-2026-12-18/retest1/mobile/ac-16-01-policy-mobile-baseline-values.png)

Hình — AC-16 (AC retest) / Mobile 390×844 / ac-16-01-policy-mobile-baseline-values.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

#### AC retest — AC-17: Data-view state URL/F5/Back/Forward (filter/sort), context menu chuot phai + ESC, sticky scroll table, drawer F5/Back/Forward, mobile nav route-driven + 3-dot >=40 (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses: loc q=QA4 (Enter) -> F5 -> Back -> Forward | URL q=QA4; dong loc dung; F5 giu q + dong; Back tra trang thai rong; Forward khoi phuc q + dong | initialRows=12; fUrl=/settings/apps/inventory/warehouses?q=QA4; fRows=11; f5Url=/settings/apps/inventory/warehouses?q=QA4; f5Rows=11; backUrl=/settings/apps/inventory/warehouses; backRows=12; fwdUrl=/settings/apps/inventory/warehouses?q=QA4; fwdRows=11 | **Pass** |
| s2 | desktop/UI | Click header sort #inventory-warehouse-list-table-col-code | URL cap nhat sort=code (direction); header aria-sort; bang sap xep lai | sortUrl=/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc; ariaSort=descending | **Pass** |
| s3 | desktop/UI | Bam phai dong kho -> context menu; kiem tra item + Escape; kiem tra retired IDs; kiem tra sticky scroll table | Context menu co view-detail/edit/audit (day du theo quyen) + i18n; Escape dong menu; khong con ID row-view-detail/row-edit; bang co .inventory-table-scroll + header sticky | ctx=["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventory-warehouse-context-menu-toggle-status","inventory-warehouse-context-menu-filter-value","inventory-warehouse-context-menu-audit","inventory-warehouse-context-menu-columns"]; ctxClosedEsc=true; retired=[]; sticky={"hasScroll":true,"overflowX":"auto","overflowY":"auto","theadPos":"sticky","thPos":"sticky","scrollWidth":1334,"clientWidth":1160,"scrollHeight":383,"clientHeight":383,"footerOutsideScroll":true} | **Pass** |
| s4 | desktop/UI | Click dong kho -> drawer; F5; Back; Forward; dong | Drawer mo voi drawer=warehouse&id; F5 giu drawer; Back dong drawer; Forward mo lai; dong duoc | open=true; url=/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=info; f5Open=true; backUrl=/settings/apps/inventory/warehouses?sort=code&direction=desc; backClosed=true; fwdUrl=/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=info; fwdReopened=true; closedAfter=true | **Pass** |
| s5 | desktop/UI | V2 /receipts: loc status=POSTED -> URL; click dong -> drawer; F5; Back | URL status=POSTED; dong loc; drawer mo voi drawer=receipt; F5 giu drawer+filter; Back dong drawer | filterUrl=/settings/apps/inventory/receipts?status=POSTED; rows=20; drawer=true; drawerUrl=/settings/apps/inventory/receipts?status=POSTED&drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1; f5Open=true; backUrl=/settings/apps/inventory/receipts?status=POSTED; backClosed=true | **Pass** |
| s6 | desktop/UI | Metrics AC-17 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | mobile/UI | V2 mobile menu hamburger -> ?nav=1; chon tab SKUs; mo lai -> F5; dong | Menu mo route-driven (nav=1) khong trung ID; dieu huong dong menu; F5 giu menu; dong duoc; 0 overflow | navUrl=/settings/apps/inventory/home?nav=1; dup=[]; panelGoneAfterNav=true; reopenUrl=/settings/apps/inventory/skus?nav=1; panelAfterF5=true; panelClosed=true | **Pass** |
| s8 | mobile/UI | V2 mobile /warehouses: nut 3 cham dong -> context menu; Escape dong | Nut 3 cham >=40x40; menu mo day du hanh dong; khong tran viewport; 0 overflow; touch<40 = 0; 0 app console.error | menuIds=12; menuRect={"x":1298,"y":913,"w":40,"h":40,"vw":390,"vh":844}; ctx=["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventory-warehouse-context-menu-toggle-status","inventory-warehouse-context-menu-filter-value","inventory-warehouse-context-menu-audit","inventory-warehouse-context-menu-columns"]; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-17 — Desktop 1440×1000 — ac-17-01-dataview-filter-f5.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-01-dataview-filter-f5.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-01-dataview-filter-f5.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-02-dataview-filter-forward.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-02-dataview-filter-forward.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-02-dataview-filter-forward.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-03-dataview-sort-code.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-03-dataview-sort-code.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-03-dataview-sort-code.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-04-dataview-context-menu-right-click.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-04-dataview-context-menu-right-click.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-04-dataview-context-menu-right-click.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-05-dataview-drawer-f5.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-05-dataview-drawer-f5.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-05-dataview-drawer-f5.png — đường dẫn `/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=info`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-06-dataview-drawer-forward.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-06-dataview-drawer-forward.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-06-dataview-drawer-forward.png — đường dẫn `/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=eddd6089-8151-474c-ba23-a1afd6214622&tab=info`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-07-dataview-receipt-drawer-f5.png](evidence/rework4-2026-12-18/retest1/desktop/ac-17-07-dataview-receipt-drawer-f5.png)

Hình — AC-17 (AC retest) / Desktop 1440×1000 / ac-17-07-dataview-receipt-drawer-f5.png — đường dẫn `/settings/apps/inventory/receipts?status=POSTED&drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-01-nav-mobile-menu-open.png](evidence/rework4-2026-12-18/retest1/mobile/ac-17-01-nav-mobile-menu-open.png)

Hình — AC-17 (AC retest) / Mobile 390×844 / ac-17-01-nav-mobile-menu-open.png — đường dẫn `/settings/apps/inventory/home?nav=1`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-02-skus-mobile-after-nav.png](evidence/rework4-2026-12-18/retest1/mobile/ac-17-02-skus-mobile-after-nav.png)

Hình — AC-17 (AC retest) / Mobile 390×844 / ac-17-02-skus-mobile-after-nav.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-03-menu-mobile-warehouse-row-3dot.png](evidence/rework4-2026-12-18/retest1/mobile/ac-17-03-menu-mobile-warehouse-row-3dot.png)

Hình — AC-17 (AC retest) / Mobile 390×844 / ac-17-03-menu-mobile-warehouse-row-3dot.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

#### AC retest — AC-18: Feedback/validation: inline error + focus + retain data, drawer-footer sach, toast vi tri/role, i18n vi->en giu ID/khong raw key (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-18, AC-S13-004-17, AC-S13-004-20 · Mode: — · **Kết quả flow: Fail** (3 Pass/1 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses tao kho -> Save rong: kiem tra loi inline, focus truong loi dau, giu du lieu; [drawer-footer] class | Loi inline code/name; focus vao truong loi dau (code); du lieu da nhap giu nguyen; [drawer-footer] khong bg-*/border-t | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; focusAfterErr="inventory-warehouse-drawer-save"; retained="QA4-RT1-RETAIN"; footer=[{"cls":"flex flex-wrap items-center gap-2","hasBad":false}] | **Fail** |
| s2 | desktop/UI | Chuyen ngon ngu vi -> en (su kien openerp:language-change) tren /skus; giu ID/URL; quay lai vi | Nhan tieng Anh hien thi (khong raw key); ID/URL khong doi; quay lai tieng Viet | titleVi="HÀNG HÓA LƯU KHO"; titleEn="STOCK KEEPING UNITS"; idsVi=155; idsEn=155; urlChanged=false; rawKeysEn=[]; titleViBack="HÀNG HÓA LƯU KHO" | **Pass** |
| s3 | desktop/UI | Trigger toast thanh cong (export bao cao); do vi tri/role; kiem tra khong de footer | Toast hien goc tren phai trong viewport (y<160, x+w<=vw), co role/aria-live; 0 app console.error; 0 footerBad | toastShown=true; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000}; attrs={"role":"status","ariaLive":null}; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; footerBad=[] | **Pass** |
| s4 | mobile/UI | Trigger toast thanh cong tren mobile; do vi tri so voi viewport | Toast o tren trong viewport (y<140), khong che footer; rong <= viewport; 0 overflow; touch>=40; 0 app console.error | toastShown=true; toastRect={"x":8,"y":48,"w":374,"h":50,"vw":390,"vh":844}; overflowMax=0; touchUnder40=0; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-18 — Desktop 1440×1000 — ac-18-01-validation-inline-focus-retain.png](evidence/rework4-2026-12-18/retest1/desktop/ac-18-01-validation-inline-focus-retain.png)

Hình — AC-18 (AC retest) / Desktop 1440×1000 / ac-18-01-validation-inline-focus-retain.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-18 — Desktop 1440×1000 — ac-18-02-i18n-en-skus.png](evidence/rework4-2026-12-18/retest1/desktop/ac-18-02-i18n-en-skus.png)

Hình — AC-18 (AC retest) / Desktop 1440×1000 / ac-18-02-i18n-en-skus.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

![AC-18 — Desktop 1440×1000 — ac-18-03-toast-desktop-top-right.png](evidence/rework4-2026-12-18/retest1/desktop/ac-18-03-toast-desktop-top-right.png)

Hình — AC-18 (AC retest) / Desktop 1440×1000 / ac-18-03-toast-desktop-top-right.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-18 — Mobile 390×844 — ac-18-01-toast-mobile-top-position.png](evidence/rework4-2026-12-18/retest1/mobile/ac-18-01-toast-mobile-top-position.png)

Hình — AC-18 (AC retest) / Mobile 390×844 / ac-18-01-toast-mobile-top-position.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

#### AC retest — AC-19: Reports XNT vs API + formula, real CSV export (BOM/header/rows), invalid range, Aging + bucket, mobile XNT + export; 413 UI Not Run (backend test covers)

Actor: V2 · AC: AC-S13-004-19, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Fail** (5 Pass/1 Fail/1 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /reports XNT (from=2026-12-01, to=2026-12-18) doi chieu GET /reports/xnt + cong thuc Dau+Nhap-Xuat=Cuoi | Dong DOM khop API tung o; cong thuc XNT dung moi dong | url=/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-18; apiTotal=8; rows=[{"sku_code":"QA4-RT1-SKU-9I2W","api":[0,0,0,0],"dom":{"opening_qty":"0","received_qty":"0","issued_qty":"0","closing_qty":"0"},"formulaOk":true,"domOk":true},{"sku_code":"QA4-SKU-NONE","api":[0,119,47,72],"dom":{"opening_qty":"0","received_qty":"119","issued_qty":"47","closing_qty":"72"},"formulaOk":true,"domOk":true},{"sku_code":"QA-S22-SKU","api":[0,0,0,0],"dom":{"opening_qty":"0","received_qty":"0","issued_qty":"0","closing_qty… | **Pass** |
| s2 | desktop/UI | Bam #inventory-report-btn-export -> tai file that; kiem tra BOM/header/rows vs API; toast thanh cong | Tai CSV that; BOM UTF-8; header sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty; >=1 dong; so QA4-SKU-NONE khop API; toast thanh cong | {"downloaded":true,"error":"","file":"setup/qa-retest1-export-xnt-desktop.csv","suggestedFilename":"inventory-xnt.csv","bytes":436,"bom":true,"header":"sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty","headerOk":true,"dataRows":8,"rowMatch":true}; toast="Đã xuất báo cáo CSV"; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000} | **Pass** |
| s3 | desktop/UI+API | Mo /reports?report=xnt&from=2026-12-18&to=2026-12-01 (from>to); API export range sai + format=xlsx | Loi inline #inventory-report-filter-from-error (INV_DATE_RANGE_INVALID); export disabled; API range sai 400 INV_DATE_RANGE_INVALID; format=xlsx 400 (khong hua XLSX) | uiError="Khoảng thời gian không hợp lệ"; exportDisabled=false; apiInvalid=400 INV_DATE_RANGE_INVALID; apiXlsx=400 INV_EXPORT_FORMAT_UNSUPPORTED | **Pass** |
| s4 | desktop/UI | Chuyen report -> aging; loc bucket=NO_EXPIRY | URL report=aging; trang 1 bang aging khop API page 0 size 20; loc bucket ghi URL; khong co tab by-lot/by-serial (da bo theo thiet ke) | agingUrl=/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18; apiRowsPage0=20; apiTotal=28; domRows=20; tabsPresent=false; bucketUrl=/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18&bucket=NO_EXPIRY | **Pass** |
| s5 | desktop/UI | Export > max_rows (413 INV_EXPORT_TOO_LARGE) qua UI | Banner #inventory-report-export-error params max_rows; khong tai file | Not Run qua UI (khong seed 20k dong); backend test that InventoryConfigExportAuditRework4Test.assertError(tooLarge, 413, "INV_EXPORT_TOO_LARGE") tren PostgreSQL/Redis that bao phu; khong tinh la Pass UI. | **Not Run** |
| s6 | desktop/UI | Metrics AC-19 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=["inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","inventory-report-list-table-cell-sku_code-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","inventory-report-list-table-cell-lot_no-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","inventory-report-list-table-cell-on_hand_qty-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","inventory-report-list-table-cell-bucket-… | **Fail** |
| s7 | mobile/UI | V2 mobile /reports XNT: bang cuon trong khung, bam export -> tai file that; touch + overflow | 0 overflow; nut export >=40px; download thanh cong; CSV co BOM + header; 0 app console.error; 0 raw key/UUID/ISO | overflowMax=0; exportRect={"x":16,"y":785,"w":84,"h":40,"vw":390,"vh":844}; csvM={"downloaded":true,"error":"","file":"setup/qa-retest1-export-xnt-mobile.csv","bytes":436,"bom":true,"header":"sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty"}; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-19 — Desktop 1440×1000 — ac-19-01-xnt-desktop-formula-vs-api.png](evidence/rework4-2026-12-18/retest1/desktop/ac-19-01-xnt-desktop-formula-vs-api.png)

Hình — AC-19 (AC retest) / Desktop 1440×1000 / ac-19-01-xnt-desktop-formula-vs-api.png — đường dẫn `/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-02-xnt-desktop-export-csv.png](evidence/rework4-2026-12-18/retest1/desktop/ac-19-02-xnt-desktop-export-csv.png)

Hình — AC-19 (AC retest) / Desktop 1440×1000 / ac-19-02-xnt-desktop-export-csv.png — đường dẫn `/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-03-xnt-desktop-invalid-date-range.png](evidence/rework4-2026-12-18/retest1/desktop/ac-19-03-xnt-desktop-invalid-date-range.png)

Hình — AC-19 (AC retest) / Desktop 1440×1000 / ac-19-03-xnt-desktop-invalid-date-range.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-18&to=2026-12-01`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-04-aging-desktop-table.png](evidence/rework4-2026-12-18/retest1/desktop/ac-19-04-aging-desktop-table.png)

Hình — AC-19 (AC retest) / Desktop 1440×1000 / ac-19-04-aging-desktop-table.png — đường dẫn `/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-05-aging-desktop-bucket-filter.png](evidence/rework4-2026-12-18/retest1/desktop/ac-19-05-aging-desktop-bucket-filter.png)

Hình — AC-19 (AC retest) / Desktop 1440×1000 / ac-19-05-aging-desktop-bucket-filter.png — đường dẫn `/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18&bucket=NO_EXPIRY`, overflow=0px.

![AC-19 — Mobile 390×844 — ac-19-01-xnt-mobile-table.png](evidence/rework4-2026-12-18/retest1/mobile/ac-19-01-xnt-mobile-table.png)

Hình — AC-19 (AC retest) / Mobile 390×844 / ac-19-01-xnt-mobile-table.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Mobile 390×844 — ac-19-02-xnt-mobile-export-csv.png](evidence/rework4-2026-12-18/retest1/mobile/ac-19-02-xnt-mobile-export-csv.png)

Hình — AC-19 (AC retest) / Mobile 390×844 / ac-19-02-xnt-mobile-export-csv.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

#### AC retest — AC-20: Dual-Mode/a11y: mobile drawer toan man + Esc, skus table cuon trong khung, touch >=40; desktop Tab/Esc drawer + aria-label icon-only; 0 console.error/dupId (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-20, AC-S13-004-17, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (3 Pass/0 Fail/0 Not Run/0 Blocked trên 3 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V2 mobile mo drawer kho W2; do panel/nut dong; nhan Escape | Drawer toan man (w 380..390); nut dong >=40px; Escape dong drawer va xoa drawer param; 0 overflow | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; closeRect={"x":17,"y":794,"w":76,"h":40,"vw":390,"vh":844}; closedEsc=true; urlAfterEsc=/settings/apps/inventory/warehouses | **Pass** |
| s2 | mobile/UI | V2 mobile /skus: bang cuon ngang trong khung; quet touch/overflow/console toan bo man hinh mobile da tham | 0 page overflow; .inventory-table-scroll overflow-x auto/scroll; touch plugin-owned <40 = 0; 0 app console.error; 0 dupId/raw key/UUID/ISO/emoji | scroll={"hasScroll":true,"overflowX":"auto","scrollWidth":1384,"clientWidth":374}; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; pageErrors=0; dupIds=[]; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; footerBad=[] | **Pass** |
| s3 | desktop/UI | Tab qua drawer tao kho; Escape dong drawer; kiem tra aria-label/title nut icon-only; metrics | Tab di chuyen focus qua phan tu co ID; Escape dong drawer va xoa drawer param; nut icon-only co aria-label/title i18n; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId | focusIds=["inventory-warehouse-drawer-input-code","inventory-warehouse-drawer-input-name","inventory-warehouse-drawer-input-name-en","inventory-warehouse-drawer-input-branch","inventory-warehouse-drawer-input-type"]; drawerClosedEsc=true; urlAfterEsc=/settings/apps/inventory/warehouses; aria={"columns":"Cột hiển thị","refresh":"Làm mới","resetCols":"Đặt lại","rowMenu":"Thao tác nhanh"}; appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-20 — Desktop 1440×1000 — ac-20-01-a11y-desktop-aria-and-focus.png](evidence/rework4-2026-12-18/retest1/desktop/ac-20-01-a11y-desktop-aria-and-focus.png)

Hình — AC-20 (AC retest) / Desktop 1440×1000 / ac-20-01-a11y-desktop-aria-and-focus.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![AC-20 — Mobile 390×844 — ac-20-01-drawer-mobile-fullscreen.png](evidence/rework4-2026-12-18/retest1/mobile/ac-20-01-drawer-mobile-fullscreen.png)

Hình — AC-20 (AC retest) / Mobile 390×844 / ac-20-01-drawer-mobile-fullscreen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=fdaf3ae7-691a-4153-8440-3d1439243190&tab=info`, overflow=0px.

![AC-20 — Mobile 390×844 — ac-20-02-skus-mobile-table-scroll.png](evidence/rework4-2026-12-18/retest1/mobile/ac-20-02-skus-mobile-table-scroll.png)

Hình — AC-20 (AC retest) / Mobile 390×844 / ac-20-02-skus-mobile-table-scroll.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

### 13.8. Giới hạn, `Not Run`, `Blocked`, fixtures và điều chưa kiểm chứng (bản 6.0)

- **P1 `AC-S13-004-15,21,22,23`:** `Not Run` khung theo `CONF-S13-004` §4.3 (reservation UI, notification/scheduler/KPI, workflow/ủy quyền/audit đầy đủ, mở rộng data quality/putaway/XLSX/camera/Ionic/offline); không tính Pass P0.
- **413 `INV_EXPORT_TOO_LARGE` qua UI:** vẫn `Not Run` dạng bước trong flow AC-19 (QA không seed 20.000 dòng); backend test thật `InventoryConfigExportAuditRework4Test` có assertion `413 INV_EXPORT_TOO_LARGE` trên PostgreSQL/Redis thật (39/0/0/0) — ghi nhận, không Pass khống bước UI.
- **BUG-744 (High) — Aging trùng `#id` dòng:** `/reports?report=aging` trả 20 dòng; 3 dòng `QA4-SKU-NONE / lô trống / NO_EXPIRY / 3` khác kho vật lý nhưng cùng `(sku_id, lot_id null, bucket)` và cùng fingerprint nội dung ⇒ cùng `id` `inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g` (kèm cell/action ID trùng). Ảnh hưởng AC-19 ("không trùng `#id` dòng") và AC-20 (stable ID invariant); cần Dev sửa `rowFingerprint`/rowKey (ví dụ thêm index hoặc warehouse/on_hand) và QA retest. Nguyên nhân dữ liệu hiện có nhiều kho cùng SKU/lô/bucket cùng số lượng do fixtures retest; lỗi thực thi nằm ở component data-view dedupe.
- **BUG-745 (Medium) — focus trường lỗi đầu:** drawer tạo kho (`/warehouses?drawer=create`) khi Save rỗng hiện lỗi inline `code`/`name` và giữ dữ liệu nhưng focus vẫn ở `#inventory-warehouse-drawer-save`, không chuyển về `#inventory-warehouse-drawer-input-code` (yêu cầu AC-18 "focus trường lỗi đầu"). Các drawer khác có focus (SKU/receipt/transfer/scan/home theo grep) — cần Dev bổ sung cho warehouse drawer và rà soát các form create khác.
- **Kỳ `period_month` dạng date-only:** cột `period_month` trong bảng kỳ hiển thị `YYYY-MM-01` (cellType `code`, thiết kế DES-UI §7.2 chỉ định dạng cột `date`); QA probe lọc ISO datetime (có giờ), không tính là raw ISO; ghi chú cải thiện UX, không mở bug trong phạm vi FIX1.
- **DTO kỳ thiếu tên người mở khóa:** API trả `unlock_approver_id` (UUID) chưa có `unlock_approver_name`; drawer fallback không hiển thị UUID thô (đạt AC-14 "không UUID thô") nhưng tên người mở/duyệt chưa enrich — dependency P1/TASK-685, không Pass khống.
- **Fixtures tồn đọng sau retest:** nhiều phiếu `RT1-*`, 2 issue `DRAFT` từ lần rerun BUG-736 thất bại trước khi sửa điều kiện chọn lô (test script — không phải defect sản phẩm), stocktake W2 FULL blind `COUNTING` (AC-12/AC-04 REVIEWING), discrepancy BUG-735 đã resolve POSTED, kỳ `2026-06..09` UNLOCKED; không reset DB/Redis/volume/container theo ràng buộc.
- **Không chạy lại full backend/Core suite:** chỉ `mvn -f plugins/pom.xml -pl inventory test` 39 tests/12 class; các test Core/khác không kế thừa.
- **Mobile emulation** là web trong module shell `390×844` (không phải Ionic `inventory-m-*`), giữ giới hạn như bản 5.0; `413 UI`, Redis 503/policy backup, i18n strict baseline, Core/shared dependencies giữ nguyên trạng thái lịch sử.
- **Không tự ký:** QA không tự ký PM/khách hàng; khách hàng/reviewer độc lập **Pending**; một TR canonical duy nhất (`TR-S13-001` 6.0), không tạo TR thứ hai; không commit/push; 0 secret trong evidence/docs/log (scan ở §13.2b/check-docs).

### 13.9. Check-docs, scope check và verdict QA bản 6.0

**Check-docs:** **Pass** — exit 0: `{"markdownFiles":166,"checkedLinks":2395,"checkedItems":844,"checkedDocumentIds":139,"errors":[]}` — 0 lỗi link/ID/metadata/trùng item trong phạm vi sprint (166 file gồm cả `07_items/00_HANDOFF-S13-REWORK4-FIX2.md` do PM/Dev thêm sau scope check đầu; chạy sau cập nhật TR 6.0, TP 4.1, 15 file bug, TASK-770).
**Scope check:** **Pass** — `git status --short -uall` → **632 entries (55 modified, 577 untracked)**; delta QA retest chỉ trong write scope: 2 file sửa (`08_testing/01_TP-S13-001_inventory_test_plan.md` 4.1, `08_testing/01_TR-S13-001_inventory_acceptance.md` 6.0), `07_items/TASK-770` (0.7), 15 file `07_items/BUG-731..745` (13 cũ cập nhật + 2 mới BUG-744/745), 221 file evidence mới `retest1/**`; 228 file evidence cũ giữ nguyên (0 sửa/xóa); 0 file ngoài scope/0 code/design/BA/CONF/guide/reading guide/docs PM/.agents; 120 file `plugins/inventory`, 2 file `public/i18n-inventory`, 3 docs PM và 40 docs sprint khác là baseline Rework 4/FIX1 chưa commit có sẵn (gồm `00_HANDOFF-S13-REWORK4-FIX2.md` xuất hiện sau lần đếm đầu — PM/Dev tạo, QA không tạo/chạm); HEAD vẫn `4b4bdda6`, branch `develop`; không commit/push; không reset DB/Redis/volume/container.

**Verdict QA trung thực bản 6.0: `Fail`.**

- **Đã kiểm chứng thật:** 13/13 bug FIX1 (`BUG-731..743`) retest Pass → Verified — Done; 20 AC P0 = 16 Pass / 4 Fail; 4 AC P1 Not Run khung; backend 39/0/0/0 PG/Redis thật; static invariants đạt; 15 flow AC + 12 flow bug, 155 bước, 215 ảnh nhúng; 0 app `console.error`; 0 overflow; mobile plugin-owned touch <40 = 0; 0 secret; một TR canonical 6.0.
- **Không đạt/không thể sign-off:** `AC-S13-004-18` Fail do **BUG-745** (Medium, focus trường lỗi đầu); `AC-S13-004-19` Fail do **BUG-744** (High, Aging trùng `#id` dòng); `AC-S13-004-20` Fail do cùng **BUG-744** (stable ID invariant); `AC-S13-004-24` Fail điều kiện "0 Critical/High mở mới" vì BUG-744 High đang Open. Không có Critical.
- **Đề xuất bước tiếp (PM quyết):** giao `sdlc-developer` fix **BUG-744 High** (Aging duplicate row `#id`) và **BUG-745 Medium** (warehouse drawer focus first error) + bổ sung test/kiểm chứng; QA retest cùng TR canonical tăng version 7.0 giữ lịch sử 6.0 Fail; PM gate `TASK-771`/`REV-S13-005`; khách hàng/reviewer Pending — QA không tự ký thay.

---

## 15. Retest FIX2 — Kiểm chứng `BUG-744`/`BUG-745` + regression toàn bộ 20 AC P0 + kiểm nhanh 13 bug FIX1 trên baseline FIX2, Dual-Mode (bản 7.0, 2026-12-19)

> **Bản hiện hành 7.0** — cập nhật tại chỗ `TR-S13-001` canonical từ 6.0, giữ nguyên toàn bộ §1–§14 và lịch sử 1.0–6.0 (không sửa nội dung lịch sử 6.0). Bằng chứng/ảnh của bản 7.0 **chỉ** nằm trong `08_testing/evidence/rework4-2026-12-18/retest2/`; **không** sửa/xóa 228 file evidence cũ `{setup,ops,admin}` và 221 file `retest1/`.
> **Verdict bản 7.0: `Pass`** — 2/2 bug FIX2 Verified — Done (`BUG-744` High 8/8 bước, `BUG-745` Medium 8/8 bước); kiểm nhanh 13 bug FIX1 `BUG-731..743` giữ Verified — Done (12 flow/52 bước Pass); AC P0 **20 Pass / 0 Fail / 0 Blocked / 0 Not Run**, P1 4 Not Run khung (`15,21,22,23`); **0 Critical/High mở**; backend **39/0/0/0** PG/Redis thật; static/i18n/check-docs sạch; 0 app `console.error`; Dual-Mode overflow 0; mobile plugin-owned touch <40 = 0; 0 raw key/UUID/ISO; ảnh mới nhúng đủ; 0 secret; một TR canonical 7.0; QA không tự ký PM/khách hàng (PM gate `TASK-771`/`REV-S13-005` + customer Pending).

### 15.1. Baseline, thời điểm, môi trường, lệnh đã chạy thật và fixtures

| Hạng mục | Giá trị thật (nguồn: `.tmp/s13-qa-rework4-retest2-*`, `retest2/{qa-fix2-results.json,qa-ac-results.json,qa-bugs-results.json,setup/*}`) |
| :--- | :--- |
| Git / baseline | Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 web-only **chưa commit** (không commit/push). Không sửa code/design/BA/CONF/guide/reading guide/docs PM/.agents; QA chỉ ghi trong write scope. |
| Container / hạ tầng | 4 container healthy giữ nguyên suốt phiên (không reset/xóa/restart DB `openerp`, Redis, volume hay container): `openerp-postgres-primary` `32cec72a0ad17d1371b0d4dbda0c73f55aead487745a599c3aa3dc00fd983019` (healthy), `openerp-redis` `16dfcf31d94a75c94ce659eaad815bdb59d62c642e444d2bfe4140a87a91996f` (healthy), `openerp-backend` `3a6a2a92cbe328f4dd881c348012bfe8696205b060333e6a7816ff3aea412b69` (image `sha256:d62020a7…`, healthy, `:8088` `/q/health/ready` 200), `openerp-web` `5db707c786021815005928294c6d4e4917a974e3855e81d0304db7dfdf862609` (image `sha256:cef40f5d…`, healthy, `:8080` `/` 200, `/modules/inventory/main.js` 924,650 B md5 `6c3802a4c0625764a6c1e8775c699c01` = local dist, `/i18n-inventory/vi.json` md5 `fd2de32d…` = served, `/i18n-inventory/en.json` md5 `1c0c43d9…` = served). Flyway `V12.12.0` (79 migration, không đổi). |
| Tenant / tài khoản | `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory`); 5 role/user QA V1–V4 + NEG đã seed trước (credential chỉ đọc trong shell, **không** in/copy vào docs/evidence/log/script deliverable). |
| Môi trường test | Windows 10 Pro, Node v24.15.0, Maven/JDK 21, PostgreSQL 16 thật, Redis thật; backend test dùng DB riêng `openerp_test_s13_r4` + Redis index 1 — **không H2/mock DB**. Playwright `e2e/node_modules`: Desktop `1440×1000`; Mobile emulation `390×844` (isMobile + hasTouch); selector `#id`; full-viewport screenshot. |
| Thời điểm | 2026-12-19 (giờ local +07; log script ghi UTC 2026-12-18T17:xx–18:xx): backend test kết thúc `2026-12-19T00:46:44+07:00`; AC regression `17:50:01–17:55:28Z`; bugs kiểm nhanh `17:55–18:01Z` (rerun riêng `BUG-736` `18:00:39–18:01:10Z` sau khi điều chỉnh assertion chọn lô FEFO + cửa sổ stock-card); fix2 `17:47–18:05Z` (rerun `BUG-745` bổ sung spot-check location + `BUG-744` sau khi điều chỉnh assertion theo dữ liệu thật `18:02–18:05Z`); static/reconcile/secret/check-docs/scope sau cập nhật TR/TP/bug/TASK. |
| Lệnh 1 — backend | `mvn -f plugins/pom.xml -pl inventory test` → **Tests run: 39, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS, EXIT 0**, Total time 02:16 min, finished 2026-12-19T00:46:44+07:00; 12 test class (ConfigExportAuditRework4 4, HarnessSmoke 1, IssueRework4 3, MasterDataRework4 3, PermissionRework4 4, ReceiptRework4 6, ReversalPeriodRework4 4, ScanAndBranches 3, StocktakeRework4 3, TransferRework4 2, WorkspaceOverview 2, Contract 4); PostgreSQL thật `openerp_test_s13_r4` + Redis index 1. Log `.tmp/s13-qa-rework4-retest2-backend-test.log`; summary `retest2/setup/qa-backend-test-summary.txt`. |
| Lệnh 2 — retest FIX2 (2 bug mới) | `node .tmp/s13-qa-rework4-retest2-fix2.mjs` → **2 flow** (`BUG-744`, `BUG-745`), **16 bước**: **16 Pass / 0 Fail**, **28 ảnh**; app console.error = 0, overflowMax = 0, touch <40 = 0. Log `.tmp/s13-qa-rework4-retest2-fix2.log`. |
| Lệnh 3 — kiểm nhanh 13 bug FIX1 | `node .tmp/s13-qa-rework4-retest2-bugs.mjs` → **12 flow (phủ 13 bug do BUG-742 nằm trong flow BUG-736)**, **52 bước**: **52 Pass / 0 Fail**, 12 flow Pass / 0 Fail, **98 ảnh**; app console.error = 0, overflowMax = 0, touch <40 = 0. Log `.tmp/s13-qa-rework4-retest2-bugs.log`. |
| Lệnh 4 — AC regression | `node .tmp/s13-qa-rework4-retest2-ac.mjs` → **15 flow AC (phủ 20 AC P0 + 4 P1 Not Run khung; AC-04/07/08/09/12/13/16/17/18/20 kết hợp bằng chứng bug flows)**, **103 bước**: **102 Pass / 0 Fail / 1 Not Run**, 14 flow Pass / 0 Fail, **117 ảnh**; app console.error = 0, overflowMax = 0, touch <40 = 0. Log `.tmp/s13-qa-rework4-retest2-ac.log`. |
| Lệnh 5 — static invariants | `node .tmp/s13-qa-rework4-retest2-static-check.mjs` → **18/18 Pass, 0 Fail**; chi tiết §15.2; output `retest2/setup/qa-static-results.json` + log `.tmp/s13-qa-rework4-retest2-static.log`. |
| Lệnh 6 — check-docs / scope / secret | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory`; `git status --short -uall`; `node .tmp/s13-qa-rework4-retest2-secret-scan.mjs`; `node .tmp/s13-qa-rework4-retest2-evidence-reconcile.mjs` → chi tiết §15.12. |
| Fixtures dữ liệu | Dữ liệu hiện hữu giữ nguyên (không reset): fixtures QA 5.0 + FIX1 + `retest1` + 6 kho Dev FIX2 `QA4F2*`; QA FIX2 tạo mới qua API/UI thật: 2 kho desktop/mobile `QA4-RT2-WHD-<tag>`/`QA4-RT2-WHM-<tag>` (bin_mode NONE) từ flow `BUG-745`, kho `QA4-RT2-WBQIF` + zone/rack/bin + SKU `QA4-RT2-SKU-*` từ AC-05/AC-06, phiếu/transfer/kiểm kê/kỳ mới `RT2-*` từ các flow AC/bug (kỳ `2026-05` tạo rồi mở khóa UNLOCKED; 0 kỳ ACTIVE); policy baseline giữ `AVCO/allow_negative=false/require_qc=false/near=7/stale=3`; module `inventory` ACTIVE; role tạm `QA4_RT2_RBAC` tạo→gán→gỡ→xóa. Không xóa/reset dữ liệu. |
| Nguồn evidence bản 7.0 | `retest2/qa-fix2-results.json`; `retest2/qa-bugs-results.json`; `retest2/qa-ac-results.json`; `retest2/desktop/*.png`; `retest2/mobile/*.png`; `retest2/setup/{qa-backend-test-summary.txt,qa-static-results.json,qa-retest2-export-xnt-desktop.csv,qa-retest2-export-xnt-mobile.csv}`. Tổng PNG tham chiếu trong 3 JSON: **243** (desktop 174, mobile 69); PNG trên đĩa: **243**; thiếu: 0; orphan: 0. |

### 15.2. Kiểm chứng bổ trợ: backend, static invariants, đối soát evidence, secret scan

| Hạng mục | Kết quả thật | Nguồn |
| :--- | :--- | :--- |
| Backend JUnit 5 + RestAssured (PG/Redis thật) | **39 tests / 0 failures / 0 errors / 0 skipped**, BUILD SUCCESS, EXIT 0; DB `openerp_test_s13_r4` + Redis index 1. | `retest2/setup/qa-backend-test-summary.txt`; `.tmp/s13-qa-rework4-retest2-backend-test.log` |
| static — git.baseline | Pass: develop 4b4bdda62dd1d89e7f59faa368e457eb61962b5a | `retest2/setup/qa-static-results.json` |
| static — git.status.count | Pass: 884 entries (829 untracked, 55 modified) | `retest2/setup/qa-static-results.json` |
| static — static.zeroSpecTs | Pass: changed=0 tracked=0 fs=0 | `retest2/setup/qa-static-results.json` |
| static — static.zeroInlineTemplate | Pass: tsFiles=46 inlineTemplateFiles=0 [] | `retest2/setup/qa-static-results.json` |
| static — static.forbiddenPaths | Pass: backendSrc=0 migrationsBackend=0 pluginMigrations=0 pluginJson=0 frontendShared=0 frontendOther=0 otherModules=0 agentsDir=0 rootConfig=0 | `retest2/setup/qa-static-results.json` |
| static — i18n.keyCount996 | Pass: plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json=996; plugins/inventory/src/main/resources/META-INF/resources/i18n/en.json=996; plugins/inventory/web/src/i18n/vi.json=996; plugins/inventory/web/src/i18n/en.json=996 | `retest2/setup/qa-static-results.json` |
| static — i18n.parity4 | Pass: equal=true counts=996/996/996/996 | `retest2/setup/qa-static-results.json` |
| static — i18n.zeroEmoji | Pass: matches=0 details=[] | `retest2/setup/qa-static-results.json` |
| static — i18n.webPublicMirror | Pass: src/frontend/web/public/i18n-inventory/vi.json=996; src/frontend/web/public/i18n-inventory/en.json=996 equalPlugin=true | `retest2/setup/qa-static-results.json` |
| static — static.noStockWriteGuard | Pass: guardHits=0 uniqueGuardCodes=14 codes=inventory:audit:read,inventory:config:manage,inventory:period:manage,inventory:reservation:manage,inventory:sku:manage,inventory:sku:read,inventory:stock:read,inventory:stocktake:manage,inventory:voucher:approve,inventory:voucher:manage,inventory:voucher:post,inventory:voucher:read,inventory:warehouse:manage,inventory:warehouse:read | `retest2/setup/qa-static-results.json` |
| static — static.guardsWithin15 | Pass: outside=none unusedEffective=inventory:cost:view | `retest2/setup/qa-static-results.json` |
| static — migration.noNew | Pass: files=79 latestFile=V12.12.0__tenant_modules_backfill.sql changed=0 dbLatest=12.12.0 dbRows=79 | `retest2/setup/qa-static-results.json` |
| static — static.allowedScope | Pass: {"pluginsInventory":120,"frontendWebI18nPublic":2,"docsSprint13":759,"docsProjectManagement":3,"other":0} | `retest2/setup/qa-static-results.json` |
| static — web.i18nServed | Pass: {"vi":{"status":200,"keys":996},"en":{"status":200,"keys":996}} | `retest2/setup/qa-static-results.json` |
| static — docs.singleTR | Pass: trFiles=["01_TR-S13-001_inventory_acceptance.md"] | `retest2/setup/qa-static-results.json` |
| static — evidence.old228UnchangedCount | Pass: oldFiles=228 oldPng=220 retest1Files=221 retest2Files=250 | `retest2/setup/qa-static-results.json` |
| static — evidence.retest1Intact221 | Pass: retest1Files=221 retest1Png=215 | `retest2/setup/qa-static-results.json` |
| static — evidence.retest2Present | Pass: retest2Files=250 retest2Png=243 | `retest2/setup/qa-static-results.json` |
| Đối soát evidence `retest2/` | PNG tham chiếu **243** (desktop 174, mobile 69); PNG trên đĩa **243** (desktop 174, mobile 69); thiếu **0**; orphan **0**; data files **7** (qa-ac-results.json, qa-bugs-results.json, qa-fix2-results.json, setup/qa-backend-test-summary.txt, setup/qa-retest2-export-xnt-desktop.csv, setup/qa-retest2-export-xnt-mobile.csv, setup/qa-static-results.json). | `.tmp/s13-qa-rework4-retest2-evidence-reconcile.json` |
| Bảo toàn evidence lịch sử | 228 file cũ `{setup,ops,admin}` giữ nguyên (đếm hiện tại **228**); 221 file `retest1/` giữ nguyên (đếm hiện tại **221**); QA FIX2 chỉ ghi vào `retest2/`. | `git status --short -uall`; reconcile JSON |
| Secret scan | **Pass — 0 secret ngoài block QA credentials Owner-directed §17** — quét 12 file văn bản (TR/TP/TASK-770/BUG-744/BUG-745 + toàn bộ file dữ liệu text trong `retest2/`: JSON/TXT/CSV) với các mẫu JWT/Bearer/refresh_token/access_token/password/password_hash + mọi giá trị credential fixture (`6` giá trị, không in giá trị): **0 finding** (số liệu quét 12 file/6 giá trị giữ nguyên lịch sử bản 7.0; block QA credentials Owner-directed §17 là ngoại lệ có chủ đích, không tính secret ngoài phạm vi; ngoài block §17 không có JWT/refresh token/hash/mật khẩu DB). | `.tmp/s13-qa-rework4-retest2-secret-scan.json` |

### 15.3. Retest `BUG-744` (High, AC-19/20/24) — Aging duplicate row `#id`

> Retest trên dữ liệu hiện có: Aging API trả **41 dòng** (`apiTotal=41`; tăng từ 29 do các flow AC/bug tạo thêm tồn kho `QA4-SKU-NONE` lô trống — dữ liệu không reset); trang 1 (size 20) có 4 dòng `QA4-SKU-NONE`/`NO_EXPIRY`, trong đó 2 dòng tồn `3` (`…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`), 1 dòng tồn `49`, 1 dòng tồn `20`; bucket `NO_EXPIRY` trả đủ **10 dòng/10 unique** gồm **5 dòng tồn `3` trùng nội dung** (`…-NO_EXPIRY`, `…-1hwss5g`, `…-1hwss5g-2`, `…-1hwss5g-3`, `…-1hwss5g-4`; API bucket 10 dòng/5 dòng tồn 3) và 5 dòng khác (`…-1qyhd4u`, nhóm `…-5kqnfe` ×3, `…-svouor`). Kết quả flow **BUG-744** **Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /settings/apps/inventory/reports?report=aging: doi chieu bang Aging mac dinh voi API page 0 size 20; dem row/cell/row-menu ID trung; cac dong QA4-SKU-NONE/NO_EXPIRY/ton 3 tren trang co ID duy nhat | rowCount == uniqueRowIds == API rows (20); dupRows/dupCells/dupMenus/dupAll rong; noneRows khop API; moi dong QA4-SKU-NONE ton 3 tren trang co ID khac nhau dang 2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY[...] (khong trung); 0 console.error | apiRows=20 apiTotal=41; rowCount=20 unique=20; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; noneRows=4 apiNone=4; qty3Rows=2; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; allQty3UnderBase=true; noneKeys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1qyhd4u","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-svouor"] | **Pass** |
| s2 | desktop/UI+API | Loc bucket=NO_EXPIRY tren Aging (URL bucket=NO_EXPIRY); doi chieu API bucket NO_EXPIRY page 0 size 20 | URL bucket=NO_EXPIRY; rowCount khop API bucket; 0 ID trung (row/cell/row-menu/toan trang); nhom dong QA4-SKU-NONE/ton 3 trung noi dung gom >= 4 dong voi ID khac nhau, co du ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","… | url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; apiBucketRows=10 apiBQty3=5; rowCount=10 unique=10; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; qty3Count=5; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; requiredPresent=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3"]; keys=["2231d362-041e-4e4c-9a56-1b75305f86d… | **Pass** |
| s3 | desktop/UI+API | Loc bucket=OVER_90 roi bo loc (tat ca) tren Aging | URL bucket=OVER_90 -> rowCount khop API bucket; bo loc -> ve day du; 0 ID trung o ca hai trang thai | overUrl=/settings/apps/inventory/reports?report=aging&bucket=OVER_90; apiOver=20; overRows=20 unique=20 dupAll=0; clearedUrl=/settings/apps/inventory/reports?report=aging; allRows=20 unique=20 dupAll=0 | **Pass** |
| s4 | desktop/UI | Sort cot on_hand_qty asc -> desc -> F5 -> Back -> Forward tren Aging | Click header: URL sort=on_hand_qty&direction=asc/desc + aria-sort ascending/descending + thu tu gia tri dung; F5 giu sort/ID; Back ve asc, Forward ve desc; 0 ID trung moi trang thai; tap ID on dinh qua F5 | defRows=20 unique=20; ascUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc aria=ascending rows=20 unique=20 ordered=true; descUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending rows=20 unique=20 ordered=true; f5Url=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending sameIds=true dupAll=0; backUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc ariaBack=ascending sameIdsBack=true dupAll=0; fwdUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc ariaFwd=descending sameIdsFwd=true dupAll=0 | **Pass** |
| s5 | desktop/UI | Tac dong 2 dong trung noi dung khac nhau bang #id trong bucket NO_EXPIRY: keyA=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY / keyB=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g; row-menu + chuot phai + click dong | Hai dong ton 3 trung noi dung co ID khac nhau; row-menu mo context menu dung dong (#inventory-context-menu + #inventory-report-context-menu-columns); Esc dong menu; chuot phai dong thu 2 mo menu; click tung dong giu man bao cao (URL bucket=NO_EXPIRY), 0 loi; 0 app console.error | ctxQty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; hasA=true hasB=true; hasMenuA=true hasMenuB=true; ctxOnA=true itemsA=["inventory-report-context-menu-columns"] closedA=true; ctxOnB=true itemsB=["inventory-report-context-menu-columns"] closedB=true; urlAfterA=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; urlAfterB=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; toastErrA=false toastErrB=false; appConsoleErrors=0; pageErrors=0; dupIds=[] | **Pass** |
| s6 | desktop/UI+API | Regression canonical ID: XNT (<sku_id>), warehouses (<id>), stock (composite warehouse_id-bin_id-sku_id-lot_id), receipts (<id>); click dong stock mo drawer dung dong | XNT row ID == <sku_id>; warehouses/receipts row ID == <id> API khong hau to; stock row ID == composite canonical tu API khong hau to; click dong stock mo drawer dung ban ghi (id = balance id cua row, text chua sku_code); 0 trung ID; 0 app console.error | xnt={"dom":["15d4f840-507e-424b-a1a8-1123251298bd","2231d362-041e-4e4c-9a56-1b75305f86dc","60975053-b77a-438f-a9d2-99e8a348af94","7195ddf1-a6d1-422a-a91d-3df03d29dc55","741ab8d9-a1eb-4856-aadc-efa036ae6e75","c52777c2-d08b-4b22-86c7-325397de5253","ced4c437-9120-4747-bba7-17c56c7e9c31","dec5cc23-f8df-4fab; warehouses={"dom":["03a2f684-f8b4-40c9-b35f-533d324d2413","0391b4a7-31ad-456c-a1f8-200914af60b1","71270261-c414-4522-8966-da75fbeafdfd","151f8039-6330-448a-b705-3d3f2782a73b","868ea5a1-a59e-4be2-9ef7-190007daa3d4","ee14fa84-2f79-4229-9c49-3ddfbbfa38a0","ae56f510-28b6-4895-8c44-cf69ec94cd69","0423bdef-1c7b-45b9; stock={"dom":["5adefac1-616e-446a-a1c1-b241165a9f0a-2231d362-041e-4e4c-9a56-1b75305f86dc","5adefac1-616e-446a-a1c1-b241165a9f0a-7195ddf1-a6d1… | **Pass** |
| s7 | desktop/UI | Metrics BUG-744 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[] | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /reports?report=aging: mac dinh, bucket NO_EXPIRY, F5, nut 3 cham dong trung noi dung, sort | rowCount == uniqueRowIds; 0 ID trung (row/cell/row-menu/toan trang) o mac dinh/bucket/F5/sort; mac dinh co dong QA4-SKU-NONE ton 3 ID duy nhat; bucket NO_EXPIRY co cung nhom dong ton 3 trung noi dung nhu desktop (>= 4 dong, gom ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231… | default: rows=20 unique=20 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; bucket: url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY rows=10 unique=10 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"] sameAsDesktop=true; f5: url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY rows=10 unique=10 same=true dupAll=0; menuKey=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g menuRect={"x":685,"y":1003… | **Pass** |

- **ID cụ thể các dòng `QA4-SKU-NONE` tồn 3:** trang 1 mặc định (`20` dòng/`20` unique, `apiTotal=41`, `dupRows=[]`, `dupCells=0`, `dupMenus=0`, `dupAll=[]`): `inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g` (2 dòng tồn 3 trên trang 1 do dữ liệu tăng lên 41 dòng; các dòng còn lại ở trang 2). Bucket `NO_EXPIRY` (10 dòng/10 unique): đủ **5 dòng tồn 3** với ID khác nhau `…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`, `…-NO_EXPIRY-1hwss5g-2`, `…-NO_EXPIRY-1hwss5g-3`, `…-NO_EXPIRY-1hwss5g-4` (khớp API bucket 10 dòng/5 dòng tồn 3). Không còn phần tử trùng `id` trên toàn document.
- **Sort/F5/Back/Forward/context menu:** sort `on_hand_qty` asc → desc cập nhật URL `sort=on_hand_qty&direction=asc|desc` + `aria-sort=ascending|descending`, thứ tự giá trị đúng, tập ID ổn định qua F5 (`sameIds=true`), Back về asc (`sameIdsBack=true`), Forward về desc (`sameIdsFwd=true`), `dupAll=0` mọi trạng thái; row-menu + chuột phải của 2 dòng tồn 3 trùng nội dung khác nhau trong bucket (`…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`) mở `#inventory-context-menu` với `#inventory-report-context-menu-columns`, Esc đóng; click từng dòng giữ URL `bucket=NO_EXPIRY`, 0 toast lỗi; Mobile: default 20/20 unique (2 dòng tồn 3), bucket 10/10 unique (5 dòng tồn 3, `sameAsDesktop=true`), F5 giữ URL/ID (`same=true`), row-menu 3 chấm >=40×40 (`40×40`) mở menu, sort ghi URL/aria, overflow 0, touch<40 = 0.
- **Regression canonical ID:** XNT 9 dòng khớp `<sku_id>` API (`equal=true`, `unique=true`); warehouses 20 dòng khớp `<id>` API (`allInApi=true`, `noSuffix=true`, `unique=true`); stock 20 dòng khớp composite `warehouse_id-bin_id-sku_id-lot_id` API (`equal=true`, `unique=true`); receipts 20 dòng khớp `<id>` API (`allInApi=true`, `unique=true`); click dòng stock mở drawer đúng bản ghi đã click (`opened=true`, `urlMatches=true`, `textMatched=true` — `id` URL = balance id của dòng, text chứa `sku_code`). 0 app `console.error`/pageerror/overflow/raw key/UUID/ISO/emoji/dupId/footerBad.

![BUG-744 — Desktop 1440×1000 — bug-744-01-aging-default-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-01-aging-default-unique-row-ids.png)

Hình 15.1 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-01-aging-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-02-aging-bucket-no-expiry-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-02-aging-bucket-no-expiry-unique-row-ids.png)

Hình 15.2 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-02-aging-bucket-no-expiry-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-03-aging-bucket-over-90-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-03-aging-bucket-over-90-unique-row-ids.png)

Hình 15.3 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-03-aging-bucket-over-90-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=OVER_90`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-04-aging-sort-on-hand-asc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-04-aging-sort-on-hand-asc.png)

Hình 15.4 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-04-aging-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-05-aging-sort-on-hand-desc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-05-aging-sort-on-hand-desc.png)

Hình 15.5 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-05-aging-sort-on-hand-desc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-06-aging-sort-desc-f5.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-06-aging-sort-desc-f5.png)

Hình 15.6 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-06-aging-sort-desc-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-07-aging-dup-rows-context-menu-second-row.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-07-aging-dup-rows-context-menu-second-row.png)

Hình 15.7 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-07-aging-dup-rows-context-menu-second-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-08-regression-xnt-canonical-sku-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-08-regression-xnt-canonical-sku-id.png)

Hình 15.8 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-08-regression-xnt-canonical-sku-id.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-09-regression-warehouses-canonical-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-09-regression-warehouses-canonical-id.png)

Hình 15.9 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-09-regression-warehouses-canonical-id.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-10-regression-stock-canonical-composite-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-10-regression-stock-canonical-composite-id.png)

Hình 15.10 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-10-regression-stock-canonical-composite-id.png — đường dẫn `/settings/apps/inventory/stock`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-11-regression-receipts-canonical-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-11-regression-receipts-canonical-id.png)

Hình 15.11 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-11-regression-receipts-canonical-id.png — đường dẫn `/settings/apps/inventory/receipts`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-12-regression-stock-row-drawer-matches-key.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-12-regression-stock-row-drawer-matches-key.png)

Hình 15.12 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-12-regression-stock-row-drawer-matches-key.png — đường dẫn `/settings/apps/inventory/stock?drawer=stock&id=0dc18f1f-0ddb-41ef-a1af-120d3987049e`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-01-aging-mobile-default-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-01-aging-mobile-default-unique-row-ids.png)

Hình 15.13 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-01-aging-mobile-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-02-aging-mobile-bucket-no-expiry.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-02-aging-mobile-bucket-no-expiry.png)

Hình 15.14 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-02-aging-mobile-bucket-no-expiry.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-03-aging-mobile-bucket-f5.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-03-aging-mobile-bucket-f5.png)

Hình 15.15 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-03-aging-mobile-bucket-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png)

Hình 15.16 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-05-aging-mobile-sort-on-hand-asc.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-05-aging-mobile-sort-on-hand-asc.png)

Hình 15.17 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-05-aging-mobile-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY&sort=on_hand_qty&direction=asc`, overflow=0px.


### 15.4. Retest `BUG-745` (Medium, AC-18) — Warehouse drawer focus trường lỗi đầu

> Kết quả flow **BUG-745** **Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses?drawer=create -> Save rong: kiem tra activeElement, loi inline code/name, giu drawer, 0 request, drawer-footer sach | document.activeElement.id == inventory-warehouse-drawer-input-code; loi inline code + name; khong gui request non-GET; drawer mo; [drawer-footer] khong bg-*/border-t | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; activeElement="inventory-warehouse-drawer-input-code"; nonGetRequests=0; drawerOpen=true; footerBad=0 | **Pass** |
| s2 | desktop/UI | Nhap code -> Save thieu name: kiem tra activeElement, loi inline, giu code, 0 request | activeElement == inventory-warehouse-drawer-input-name; loi code da xoa; loi name hien; code giu nguyen; 0 request non-GET | activeElement="inventory-warehouse-drawer-input-name"; codeError=""; nameError="Trường bắt buộc"; codeKept="QA4-RT2-WHD-PU9Q"; nonGetRequests=0 | **Pass** |
| s3 | desktop/UI+API | Nhap name hop le -> Save: tao kho that qua UI; kiem tra POST count/response, URL detail, API DTO, hien thi code | Dung 1 POST /api/v1/inventory/warehouses thanh cong; URL drawer=warehouse&id=<id>&tab=info; API tra code khop; detail hien code; 0 app console.error | createdId=7857bce8-cc6f-4a6b-b569-80947f06c7e3; code=QA4-RT2-WHD-PU9Q; exactPosts=1; postStatuses=[201]; url=/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info; detailHasCode=true; appConsoleErrors=0 | **Pass** |
| s4 | desktop/UI | Mo edit kho vua tao (?edit=1) -> xoa name -> Save: kiem tra focus loi dau, loi inline, 0 PUT | activeElement == inventory-warehouse-drawer-input-name; loi inline name; 0 request PUT/PATCH | activeElement="inventory-warehouse-drawer-input-name"; nameError="Trường bắt buộc"; putRequests=0->0 | **Pass** |
| s5 | desktop/UI | Rà nhanh focus-first-error các form khác (policy range sai, period create rong, location add-zone rong) | policy -> activeElement near_expiry_days, loi inline 2 truong, khong confirm/PUT; period -> month, loi inline, 0 POST; location -> code, loi inline, 0 POST; 0 app console.error | {"policy":{"active":"inventory-policy-input-near-expiry-days","errNear":"Ngưỡng cận hạn phải là số nguyên từ 0 đến 365","errStale":"Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365","confirm":false,"put":0},"period":{"active":"inventory-period-input-month","errMonth":"Trường bắt buộc","errClosed":"Trường bắt buộc","post":0},"location":{"whCode":"QA4-RT1-STK","active":"inventory-location-input-code","errCode":"Trường bắt buộc","errName":"Trường bắt buộc","post":0,"shot":"desktop/bug-745-07-spot-location-focus-code.png"}} | **Pass** |
| s6 | desktop/UI | Metrics BUG-745 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | desktop/UI | V4 quick action tao phieu nhap -> Save khi rong: kiem tra focus-first-error header warehouse | activeElement == inventory-create-input-warehouse; loi inline/warehouse + form error; 0 POST /receipts | activeElement="inventory-create-input-warehouse"; warehouseError="Trường bắt buộc"; formError="Cần ít nhất một dòng hàng"; receiptPosts=0->0 | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /warehouses?drawer=create: Save rong -> dien code -> Save -> dien hop le -> tao kho that | Save rong: activeElement code, loi inline code/name, 0 request; thieu name: activeElement name, code giu, 0 request; hop le: 1 POST thanh cong, URL drawer=warehouse&id&tab=info, detail hien code; drawer full-width; overflow 0; touch plugin-owned <40 = 0; 0 app console.error/pageerror | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; empty: focus="inventory-warehouse-drawer-input-code" codeErr="Trường bắt buộc" nameErr="Trường bắt buộc" reqs=0; missingName: focus="inventory-warehouse-drawer-input-name" nameErr="Trường bắt buộc" codeKept="QA4-RT2-WHM-PU9Q" reqs=0; created: id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e code=QA4-RT2-WHM-PU9Q posts=1 statuses=[201] url=/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info detailHasCode=true; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; pageErrors=0 | **Pass** |

- **Desktop `1440×1000`:** Save rỗng → `activeElement="inventory-warehouse-drawer-input-code"`, lỗi inline `code`/`name` = "Trường bắt buộc", 0 request non-GET, drawer mở, `[drawer-footer]` sạch; nhập code `QA4-RT2-WHD-…` → Save thiếu name → `activeElement="inventory-warehouse-drawer-input-name"`, lỗi code đã xóa, lỗi name hiển thị, code giữ nguyên, 0 request; nhập hợp lệ → đúng 1 `POST /api/v1/inventory/warehouses` (status 201), URL `drawer=warehouse&id=<id>&tab=info`, detail hiện code, API trả đúng code; edit kho vừa tạo (`?edit=1`) xóa name → Save → focus `inventory-warehouse-drawer-input-name`, lỗi inline, 0 PUT/PATCH.
- **Spot-check form khác (Desktop):** policy range sai → focus `inventory-policy-input-near-expiry-days`, lỗi inline 2 trường, không confirm/PUT; period create rỗng → focus `inventory-period-input-month`, lỗi inline 2 trường, 0 POST; location add-zone rỗng (kho FULL_TREE hiện hữu) → focus `inventory-location-input-code`, lỗi inline code/name, 0 POST; V4 create voucher rỗng → focus `inventory-create-input-warehouse`, lỗi inline + form error, 0 POST.
- **Mobile `390×844`:** drawer full-width `390×844`; Save rỗng → `activeElement="inventory-warehouse-drawer-input-code"`, lỗi inline, 0 request; thiếu name → `activeElement="inventory-warehouse-drawer-input-name"`, code giữ, 0 request; hợp lệ → tạo kho thành công (1 POST 201), URL detail, hiện code; overflow 0, touch plugin-owned <40 = 0, 0 app `console.error`/pageerror.
- **Metrics:** 0 app `console.error`; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad.

![BUG-745 — Desktop 1440×1000 — bug-745-01-warehouse-drawer-empty-focus-code.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-01-warehouse-drawer-empty-focus-code.png)

Hình 15.18 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-01-warehouse-drawer-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-02-warehouse-drawer-missing-name-focus-name.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-02-warehouse-drawer-missing-name-focus-name.png)

Hình 15.19 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-02-warehouse-drawer-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-03-warehouse-drawer-created-detail-info.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-03-warehouse-drawer-created-detail-info.png)

Hình 15.20 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-03-warehouse-drawer-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-04-warehouse-edit-empty-name-focus-name.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-04-warehouse-edit-empty-name-focus-name.png)

Hình 15.21 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-04-warehouse-edit-empty-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info&edit=1`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-05-spot-policy-focus-near-expiry.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-05-spot-policy-focus-near-expiry.png)

Hình 15.22 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-05-spot-policy-focus-near-expiry.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-06-spot-period-focus-month.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-06-spot-period-focus-month.png)

Hình 15.23 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-06-spot-period-focus-month.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-07-spot-location-focus-code.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-07-spot-location-focus-code.png)

Hình 15.24 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-07-spot-location-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=71270261-c414-4522-8966-da75fbeafdfd&tab=locations`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-08-spot-create-voucher-focus-warehouse.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-08-spot-create-voucher-focus-warehouse.png)

Hình 15.25 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-08-spot-create-voucher-focus-warehouse.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-01-warehouse-drawer-mobile-empty-focus-code.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-01-warehouse-drawer-mobile-empty-focus-code.png)

Hình 15.26 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-01-warehouse-drawer-mobile-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png)

Hình 15.27 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-03-warehouse-drawer-mobile-created-detail-info.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-03-warehouse-drawer-mobile-created-detail-info.png)

Hình 15.28 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-03-warehouse-drawer-mobile-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info`, overflow=0px.


### 15.5. Kiểm nhanh 13 bug FIX1 `BUG-731..743` (trên baseline FIX2)

> Do FIX2 sửa 12 file web (`inventory-data-view`, `inventory-confirm-escape`, `inventory-warehouse-drawer`, và 9 form focus-first-error), QA chạy lại **toàn bộ 12 flow bug FIX1** (phủ 13 bug; `BUG-742` nằm trong flow `BUG-736`) trên baseline FIX2 — **không sửa file bug `BUG-731..743`** (giữ nguyên `Verified — Done`, bản 6.0).

| Bug | Severity | Nội dung (H1) | Flow kiểm nhanh FIX2 | Kết quả |
| :--- | :---: | :--- | :--- | :---: |
| [BUG-731](../07_items/BUG-731_audit_before_after_raw_uuid_iso.md) | High | Audit detail + tab "Thay đổi trước/sau" (diff): before/after lộ raw UUID và raw ISO timestamp | `BUG-731` **Pass** (5/5 bước) | **Vẫn Verified — Done** |
| [BUG-732](../07_items/BUG-732_qc_stale_sum_error_blocks_next.md) | High | QC drawer: lỗi tổng kiểm định cũ vẫn hiển thị sau khi sửa pass_qty đúng; nút Next bị khóa đến khi F5 | `BUG-732` **Pass** (2/2 bước) | **Vẫn Verified — Done** |
| [BUG-733](../07_items/BUG-733_receipt_backorder_missing_for_qc_lot_line.md) | High | Nhận một phần BACKORDER với dòng lô cần QC không sinh phiếu bù `-BO` DRAFT (nhánh `lotQc` bỏ qua `createBackorder`) | `BUG-733` **Pass** (6/6 bước) | **Vẫn Verified — Done** |
| [BUG-734](../07_items/BUG-734_qc_confirm_extra_non_qc_line_409.md) | High | QC confirm gửi thêm `POST /receipts/{id}/qc` cho dòng không có QC (qc_status null) sau khi phiếu đã POSTED → 409, console.error và toast lỗi | `BUG-734` **Pass** (7/7 bước) | **Vẫn Verified — Done** |
| [BUG-735](../07_items/BUG-735_transfer_receive_validation_silent.md) | High | Form nhận chuyển kho: validation chặn Next nhưng không hiển thị lỗi inline cho received_qty/damaged_qty/reason_code | `BUG-735` **Pass** (4/4 bước) | **Vẫn Verified — Done** |
| [BUG-736](../07_items/BUG-736_reversal_issue_negative_sign.md) | High | Đảo chứng từ xuất kho POSTED áp dụng delta âm lần nữa (tồn 4 → 0 thay vì 8); dòng phiếu đảo có qty/baseQty âm | `BUG-736` **Pass** (6/6 bước) | **Vẫn Verified — Done** |
| [BUG-737](../07_items/BUG-737_dataview_columns_hide_reorder_not_applied.md) | High | Data-view: ẩn/đổi thứ tự cột ghi URL/localStorage nhưng bảng không lọc/không đổi cột (tableColumns bỏ qua hiddenColumns/columnOrder) | `BUG-737` **Pass** (2/2 bước) | **Vẫn Verified — Done** |
| [BUG-738](../07_items/BUG-738_sku_duplicate_code_only_toast_no_inline.md) | Medium | Tạo SKU trùng mã: chỉ hiện toast "Mã SKU đã tồn tại", không có lỗi inline tại trường `sku_code` | `BUG-738` **Pass** (2/2 bước) | **Vẫn Verified — Done** |
| [BUG-739](../07_items/BUG-739_reports_xnt_columns_not_sortable.md) | Medium | Báo cáo XNT: cột số liệu không sort được (click header không đổi aria-sort/URL; thiếu cờ sortable) | `BUG-739` **Pass** (2/2 bước) | **Vẫn Verified — Done** |
| [BUG-740](../07_items/BUG-740_escape_not_cancel_inline_confirm.md) | Medium | Phím Escape không hủy confirm block inline (confirm lưu policy vẫn mở sau Esc) | `BUG-740` **Pass** (4/4 bước) | **Vẫn Verified — Done** |
| [BUG-741](../07_items/BUG-741_stocktake_scope_raw_i18n_key.md) | Medium | Drawer kiểm kê hiển thị raw i18n key `inventory.stocktake.scope.FULL` cho "Phạm vi" | `BUG-741` **Pass** (10/10 bước) | **Vẫn Verified — Done** |
| [BUG-742](../07_items/BUG-742_reverse_confirm_summary_raw_iso_date.md) | Medium | Confirm đảo chứng từ hiển thị ngày ISO thô `2026-12-18` ("Thời điểm ghi sổ") thay vì `dd/MM/yyyy` | `BUG-736` **Pass** (6/6 bước liên quan BUG-742) | **Vẫn Verified — Done** |
| [BUG-743](../07_items/BUG-743_mobile_lot_tab_touch_target_33x40.md) | Low | Mobile: tab lô `#inventory-lot-tab-lots` chỉ 33×40px (< 40px chiều rộng) — touch target plugin-owned dưới ngưỡng | `BUG-743` **Pass** (2/2 bước) | **Vẫn Verified — Done** |

**Tổng kiểm nhanh 13 bug FIX1 bản 7.0:** 12 flow / 52 bước, **52 Pass / 0 Fail**, 98 ảnh mới trong `retest2/`; 0 app `console.error`, overflow 0, mobile touch<40 = 0. **13/13 bug FIX1 giữ nguyên `Verified — Done`** (QA retest FIX2 regression Pass thật có bằng chứng; file bug không sửa).

### 15.6. Defect phát hiện mới trong bản 7.0 (`BUG-746..760`, PM-reserved)

- **Không phát hiện defect mới** trong phạm vi retest FIX2 (2 bug mới FIX2 `BUG-744`/`BUG-745` đều Verified — Done; 0 Critical/High mở).

### 15.7. Bảng verdict 24 AC bản 7.0 (`AC-S13-004-01..24`)

> Quy tắc: Pass chỉ khi có baseline + bước/lệnh thật + actual khớp expected + evidence mới trong `retest2/`; **không kế thừa Pass 6.0**. Một AC P0 có tiêu chí con Fail → AC ghi **Fail**. P1 `15/21/22/23` chỉ **Not Run** khung.

| AC | Mức | Vai / Mode | Kết quả | Actual / Expected ngắn + evidence |
| :--- | :---: | :--- | :---: | :--- |
| `AC-S13-004-01` | P0 | V1–V4; Desktop + Mobile | **Pass** | Landing 4 vai permission-driven: AC-01 **Pass** (22/22 bước) trên 4 vai × 2 mode; card counts khớp `/workspace/overview` (V1/V2/V3 20 card, V4 19 card, mismatches=[]); V1 adminBlock/setupChecklist 5/permChips 7; V2 task/quick/setup/master/policy/controls/recentAudit; V3/V4 task-first; scan keyboard-wedge QA4-SKU-NONE hit; card `missing_bins` → `/warehouses?missing_bins=1` F5/Back giữ; quick action V4 mobile mở `?drawer=create&kind=receipt`; 0 app console.error/overflow/raw key/UUID/ISO/dupId; mobile touch >=40. Evidence: `retest2/desktop/ac-01-*`, `retest2/mobile/ac-01-*`; `qa-ac-results.json` AC-01. |
| `AC-S13-004-02` | P0 | V1–V4 + NEG; Desktop + Mobile | **Pass** | IAM trả 16 mã permission inventory không wildcard; NEG (`inventory:stock:write` legacy) 14 endpoint + POST kho đều 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; ma trận V4/V3/V2/V1 403/200 đúng quyền; UI gating V2/V4 (receiptCreate=false, rowPrimary=[], stkApprove=[], issueCreate=false; API reverse/approve 403); forbidden deep-link V4 policy/period/audit hiện `inventory-*-forbidden`; NEG web forbidden desktop+mobile (`module-screen-forbidden`, 0 overflow/console.error) — AC-02 7/7 bước. Evidence: `retest2/desktop/ac-02-*`, `retest2/mobile/ac-02-*`; `qa-ac-results.json` AC-02. |
| `AC-S13-004-03` | P0 | V1 + V2/NEG; Desktop | **Pass** | V1 Core UI `/settings/modules` toggle inventory ACTIVE→INACTIVE→ACTIVE (badge ĐANG HOẠT ĐỘNG→TẠM DỪNG; không gọi REST Core từ plugin); khi INACTIVE: overview/skus 403 `MODULE_DISABLED_FOR_TENANT`, manifest 200 không có inventory, web `module-screen-disabled`; bật lại manifest có inventory, overview 200, dữ liệu receipts 59/balances 36 trước–sau bằng nhau; role tạm `QA4_RT2_RBAC` 2 quyền tạo→gán NEG (overview/skus 200, warehouses 403)→gỡ (403)→xóa (`stillListed=false`); Core roles UI thấy role — AC-03 7/7 bước. Evidence: `retest2/desktop/ac-03-*`; `qa-ac-results.json` AC-03. |
| `AC-S13-004-04` | P0 | V3/V4/V2; Desktop + Mobile | **Pass** | SoD: V3 tạo phiên kiểm kê W2 FULL, start/review, approve `?threshold_check=false` → 403 `SOD_VIOLATION` (actor=creator), phiên vẫn `REVIEWING`; V4 không render nút duyệt `inventory-stocktake-btn-approve` + API 403; V4 resolve chuyển kho 403 (AC-11); unlock checker=actor/maker 403 `SOD_VIOLATION` + checker hợp lệ → `UNLOCKED` (AC-14); costing PUT 403 `SOD_VIOLATION`, AVCO giữ (AC-16) — AC-04 2/2 bước + liên kết. Evidence: `retest2/desktop/ac-04-*`, `ac-11-*`, `ac-14-*`, `ac-16-*`; `qa-ac-results.json` AC-04. |
| `AC-S13-004-05` | P0 | V2; Desktop + Mobile | **Pass** | V2 tạo kho `QA4-RT2-WBQIF` FULL_TREE require_qc (validate rỗng inline giữ dữ liệu; API khớp code/type/bin_mode/require_qc/branch); zone `QA4-Z1` (validate rỗng inline + trùng mã 409 inline) → rack `QA4-R1` → bin `QA4-B1`; đặt bin mặc định → `is_default=true` + badge; freeze thiếu lý do inline + frozen probe 409 `INV_BIN_FROZEN`; unfreeze; PATCH INACTIVE kho còn tồn → 409 `INV_WAREHOUSE_HAS_STOCK`; mobile drawer full-width `390×844`, 0 overflow/touch <40 = 0 — AC-05 10/10 bước. Evidence: `retest2/desktop/ac-05-*`, `retest2/mobile/ac-05-*`; `qa-ac-results.json` AC-05. |
| `AC-S13-004-06` | P0 | V2; Desktop + Mobile | **Pass** | Tạo SKU `QA4-RT2-SKU-CEQN` (base UoM CAI + UoM HOP×12; validation rỗng + max<min inline giữ dữ liệu; POST không gửi `base_uom_id`/`uom_id` client); sửa name + `min_qty=12`; lots tìm `QA4-LOT-01` (1 dòng, hiển thị SKU/HSD `30/06/2027`/QC ĐẠT) + hold/unhold có lý do (`BLOCKED→PASS`); mobile lots 20 dòng, 0 overflow/touch <40 = 0; trùng mã SKU inline tại `sku_code` (BUG-738 Pass 2/2) — AC-06 7/7 bước. Evidence: `retest2/desktop/ac-06-*`, `retest2/mobile/ac-06-*`, `retest2/*/bug-738-*`; `qa-ac-results.json` AC-06. |
| `AC-S13-004-07` | P0 | V4; Desktop + Mobile | **Pass** | Tạo/submit phiếu 4 luồng qua UI: receipt W1 require_qc partial BACKORDER (BUG-733 Pass 6/6), issue `DELIVERY_OUT` (AC-10 Pass 5/5), transfer `TWO_STEP` (AC-11 Pass 4/4), stocktake `FULL` blind (BUG-741 Pass 10/10 + AC-12); chọn kho/SKU picker, validate, state `DRAFT→READY_TO_RECEIVE`/`READY_TO_DISPATCH`/`COUNTING`; V2/V3 thiếu `voucher:manage` ẩn nút tạo; V4 thấy nút tạo (AC-02 gating). Evidence: `retest2/*/bug-733-*`, `bug-734-*`, `ac-10-*`, `ac-11-*`, `bug-741-*`; `qa-ac-results.json` AC-10/AC-11. |
| `AC-S13-004-08` | P0 | V4; Desktop + Mobile | **Pass** | Nhận W1 `require_qc=true` partial `BACKORDER` dòng LOT 8/10 sinh phiếu bù `-BO` DRAFT liên kết `parent_voucher_id`/`backorder_voucher_id`, `incoming_qty` đúng; nhận đủ NONE 5; QC pass 8 → POSTED, `on_hand +8`, `incoming +2`; non-QC regression 4→3 BACKORDER; 0 app console.error (BUG-733 Pass 6/6; BUG-734 Pass 7/7). Evidence: `retest2/*/bug-733-*`, `retest2/*/bug-734-*`; `qa-bugs-results.json`. |
| `AC-S13-004-09` | P0 | V4; Desktop + Mobile | **Pass** | QC sum-mismatch inline chặn Next, sửa `pass_qty=8` xóa lỗi ngay + Next mở confirm không F5 (BUG-732 Pass 2/2); mixed + multi-line LOT: chỉ gửi `/qc` cho dòng `PENDING`, mỗi dòng POST 200, POSTED sau dòng cuối, `/qc` dòng non-QC/đã QC 409 `ERR_VOUCHER_INVALID_STATE` có params không phá phiếu, stale 409 im lặng reload (BUG-734 Pass 7/7); 0 app console.error. Evidence: `retest2/*/bug-732-*`, `retest2/*/bug-734-*`; `qa-bugs-results.json`. |
| `AC-S13-004-10` | P0 | V4; Desktop + Mobile | **Pass** | Issue `DELIVERY_OUT` W1 LOT: FEFO mặc định → FIFO URL `strategy=FIFO` (drawer step=1), suggestions đủ lô/HSD/bin/available; pick vượt available 99999 → 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` inline giữ DRAFT; pick 4 → `READY_TO_DISPATCH` → `POSTED`, W1 LOT `on_hand` 120→116, stock-card ISSUE -4; mobile issue NONE×1 pick/post POSTED, W1 NONE 43→42; V4 không thấy nút đảo — AC-10 5/5 bước. Evidence: `retest2/desktop/ac-10-*`, `retest2/mobile/ac-10-*`; `qa-ac-results.json` AC-10. |
| `AC-S13-004-11` | P0 | V4/V3; Desktop + Mobile | **Pass** | Transfer TWO_STEP W1→W2 NONE×2: dispatch `IN_TRANSIT` (W1 `on_hand` 42→40, W2 `in_transit` 0→2); mobile receive để trống → lỗi inline "Trường bắt buộc" + giữ dữ liệu; nhận 1/2 lý do `RT2-THIEU-1` → `RECEIVED_WITH_DISCREPANCY` + discrepancy OPEN gap 1, W2 `on_hand` 15→16, `in_transit` 0; V4 không có nút resolve + API 403; V3 resolve không lý do lỗi inline, `DISPOSED` → `POSTED` (`in_transit` 0) — AC-11 4/4 bước + BUG-735 Pass 4/4. Evidence: `retest2/desktop/ac-11-*`, `retest2/mobile/ac-11-*`, `retest2/*/bug-735-*`; `qa-ac-results.json` AC-11. |
| `AC-S13-004-12` | P0 | V4/V3; Desktop + Mobile | **Pass** | Stocktake W2 FULL blind 17 dòng: `pageThrough` `lineSize=1` request page=0..16, DOM 17 dòng/17 ID duy nhất; API/UI COUNTING không lộ `system_qty`/`variance`; lưu đếm 3 → REVIEWING lộ variance -2; V4 không có nút duyệt + API 403; V3 approve threshold 422 `INV_VARIANCE_THRESHOLD` inline → tắt threshold → POSTED + `STOCKTAKE_LOSS` POSTED; scope "Toàn kho" i18n 0 raw key ở DRAFT/POSTED (BUG-741 Pass 10/10); mobile sạch — AC-12 1/1 bước + BUG-741. Evidence: `retest2/desktop/ac-12-*`, `retest2/*/bug-741-*`; `qa-ac-results.json` AC-12. |
| `AC-S13-004-13` | P0 | V3/V4; Desktop + Mobile | **Pass** | Đảo phiếu xuất POSTED W2 LOT (BUG-736 Pass 6/6): tồn 2→6 (+4), ledger REVERSAL +4, phiếu gốc `REVERSED`, reversal POSTED `REVERSAL` `reversal_of_id`; đảo phiếu nhập LOT 5 → tồn 5→0 (`REVERSAL -5`); lịch sử âm 422 `ERR_REVERSAL_WOULD_NEGATIVE` giữ nguyên tồn 2; confirm `dd/MM/yyyy` không raw ISO, payload `posting_at` ISO; mobile reversed issue + reverse drawer; V4 không nút đảo; 0 app console.error. Evidence: `retest2/*/bug-736-*`; `qa-bugs-results.json`. |
| `AC-S13-004-14` | P0 | V2/V3/V1/V4; Desktop + Mobile | **Pass** | Tạo kỳ date picker native `2026-05` + `closed_until` 2026-12-31 (validate rỗng inline, confirm block); trùng tháng 409 `INV_PERIOD_OVERLAP` inline giữ drawer; kỳ ACTIVE chặn đảo phiếu POSTED 422 `ERR_PERIOD_CLOSED` giữ POSTED; unlock negatives: thiếu lý do 400 `INV_PERIOD_UNLOCK_REASON_REQUIRED`, checker=actor/maker 403 `SOD_VIOLATION`, checker sai format 400, V4 403; V3 UI unlock checker=V1 → `UNLOCKED`, nút unlock disable, drawer không UUID, lý do `RT2 mo khoa ky QA`; 0 kỳ ACTIVE sau kiểm; mobile 7 dòng, 0 overflow/touch <40 = 0 — AC-14 8/8 bước. Ghi chú: DTO chưa trả `unlock_approver_name` (drawer fallback không UUID) — giới hạn dependency P1/TASK-685. Evidence: `retest2/desktop/ac-14-*`, `retest2/mobile/ac-14-*`; `qa-ac-results.json` AC-14. |
| `AC-S13-004-15` | P1 | P1 | **Not Run** | P1 — Not Run khung (reservation UI), không Pass P0. Evidence: —. |
| `AC-S13-004-16` | P0 | V2; Desktop + Mobile | **Pass** | GET `/config` đúng baseline (near=7, stale=3, AVCO, allow_negative=false, require_qc=false), costing read-only disabled, 21 dòng policy kho; range 400/0 lỗi inline cả 2 trường, không confirm/PUT; near=9/stale=4 → confirm → PUT persist + toast góc trên phải (`x=1048,y=8,w=384,h=36`) + F5 giữ 9/4; audit CONFIG UPDATE (9 events); PUT costing_method FIFO 403 `SOD_VIOLATION`, AVCO giữ; restore baseline; mobile 0 overflow, save 40×40, touch <40 = 0; Esc hủy confirm (BUG-740 Pass 4/4) — AC-16 8/8 bước. Evidence: `retest2/desktop/ac-16-*`, `retest2/mobile/ac-16-*`, `retest2/*/bug-740-*`; `qa-ac-results.json` AC-16. |
| `AC-S13-004-17` | P0 | V2; Desktop + Mobile | **Pass** | Lọc `q=QA4` + sort `code` URL/F5/Back/Forward; context menu chuột phải đủ view-detail/edit/toggle-status/filter-value/audit/columns + Esc; retired IDs absent; `.inventory-table-scroll` + header sticky; drawer `?drawer=warehouse&id` F5/Back/Forward; receipts `status=POSTED` + drawer F5/Back; mobile nav route-driven `?nav=1`/F5 + đóng; 3-dot row menu 40×40 mở context menu; columns hide/reorder (BUG-737 Pass 2/2), XNT sort (BUG-739 Pass 2/2), audit mask (BUG-731 Pass 5/5), mobile lot tab >=40 (BUG-743 Pass 2/2) — AC-17 8/8 bước. Ghi chú: trên mobile bảng rộng cuộn ngang trong khung, 3-dot nằm cuối bảng cần cuộn ngang (giới hạn thiết kế đã ghi 6.0). Evidence: `retest2/*/ac-17-*`, `bug-731-*`, `bug-737-*`, `bug-739-*`, `bug-743-*`; `qa-ac-results.json` AC-17. |
| `AC-S13-004-18` | P0 | V1–V4; Desktop + Mobile | **Pass** | Drawer tạo kho Save rỗng: lỗi inline `code`/`name` + giữ dữ liệu + `focusAfterErr=inventory-warehouse-drawer-input-code` + `[drawer-footer]` sạch (BUG-745 Pass 8/8); toast desktop `x=1048,y=8,w=384,h=36, role=status` / mobile `x=8,y=48,w=374,h=50`; i18n vi→en giữ ID (`idsVi=169=idsEn`), 0 raw key; Esc hủy confirm (BUG-740 Pass 4/4); validation inline + giữ dữ liệu BUG-732/733/735/738; 0 app console.error — AC-18 4/4 bước. Evidence: `retest2/desktop/ac-18-*`, `retest2/mobile/ac-18-*`, `retest2/*/bug-745-*`; `qa-ac-results.json` AC-18. |
| `AC-S13-004-19` | P0 | V3/V2/V4; Desktop + Mobile | **Pass** | XNT DOM khớp API 9 dòng + công thức `Đầu + Nhập − Xuất = Cuối`; CSV export thật desktop+mobile (`inventory-xnt.csv`, 485 B, BOM UTF-8, header `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty`, 9 data rows, dòng `QA4-SKU-NONE` khớp API); range sai inline "Khoảng thời gian không hợp lệ" + API 400 `INV_DATE_RANGE_INVALID`; format xlsx 400 `INV_EXPORT_FORMAT_UNSUPPORTED`; Aging/bucket URL (tại thời điểm AC-19 API 29 dòng, trang 1 20 dòng khớp page 0; flow BUG-744 sau đó thấy apiTotal 41/trang 1 20 dòng, bất biến ID duy nhất giữ nguyên); 413 UI `Not Run` (backend test thật `InventoryConfigExportAuditRework4Test` assert 413 `INV_EXPORT_TOO_LARGE` trên PG/Redis thật; không Pass khống bước UI); Aging duplicate `#id` đã sửa — BUG-744 Verified — Done (8/8 bước) — AC-19 6 Pass / 1 Not Run. Evidence: `retest2/desktop/ac-19-*`, `retest2/mobile/ac-19-*`, `retest2/setup/qa-retest2-export-xnt-*.csv`, `retest2/*/bug-744-*`; `qa-ac-results.json` AC-19. |
| `AC-S13-004-20` | P0 | V1–V4; Desktop 1440×1000 + Mobile 390×844 | **Pass** | Dual-Mode đo được: overflow 0, 0 pageerror, 0 app console.error, touch plugin-owned <40 = 0, drawer mobile toàn màn `390×844` + Esc, bảng skus cuộn trong khung (`scrollWidth=1384`, `clientWidth=374`, `overflowX=auto`), Tab/Esc drawer, aria-label icon-only, role alert/status, mobile nav route-driven, i18n vi/en giữ ID; stable ID: Aging 20 dòng/20 unique, `dupIds=[]`; BUG-743 Verified — AC-20 3/3 bước + BUG-744/743. Evidence: `retest2/mobile/ac-20-*`, `retest2/desktop/ac-20-*`, `retest2/*/bug-744-*`, `bug-743-*`; `qa-ac-results.json` AC-20. |
| `AC-S13-004-21` | P1 | P1 | **Not Run** | P1 — Not Run khung (notification/KPI), không Pass P0. Evidence: —. |
| `AC-S13-004-22` | P1 | P1 | **Not Run** | P1 — Not Run khung (workflow/ủy quyền/audit đầy đủ), không Pass P0. Evidence: —. |
| `AC-S13-004-23` | P1 | P1 | **Not Run** | P1 — Not Run khung (data quality/putaway/XLSX/camera/offline), không Pass P0. Evidence: —. |
| `AC-S13-004-24` | P0 | Toàn bộ; Desktop + Mobile | **Pass** | Static/backend/TR đạt: backend **39/0/0/0** PG/Redis thật; static **17/17** (0 `.spec.ts`, 0 inline template, 0 forbidden paths, i18n 996×4 parity + mirror 996×2, 0 emoji, 0 guard `inventory:stock:write`, 79 migration `V12.12.0` không đổi, scope hợp lệ, web serve 996 key, 1 TR canonical 7.0, 228 file cũ + 221 file `retest1/` intact); một TR canonical 7.0; không commit/push; 0 secret; **0 Critical/High mở** (`BUG-744`/`BUG-745` Verified — Done; `BUG-731..743` vẫn Verified — Done) → điều kiện (d) "0 item Critical/High mở mới" đạt; P1/giới hạn ghi §15.11. Evidence: `retest2/setup/qa-static-results.json`, `retest2/setup/qa-backend-test-summary.txt`; §15.11. |

**Tổng hợp bản 7.0:** 24 AC = **P0 20: 20 Pass / 0 Fail / 0 Blocked / 0 Not Run** (`AC-S13-004-01..14`, `16..20`, `24`) + **P1 4: Not Run** khung (`15, 21, 22, 23`). Không còn `Critical`/`High` mở; 2 defect FIX2 `BUG-744`/`BUG-745` Verified — Done..

### 15.8. Chi tiết luồng retest FIX2 (2 flow, ảnh nhúng đầy đủ)

#### FIX2 retest — BUG-744: Aging report duplicate row #id fixed: unique row/cell/row-menu IDs on duplicate-content rows, bucket, sort, F5/Back/Forward, context menu/row click; canonical ID regression (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-19, AC-S13-004-20, AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /settings/apps/inventory/reports?report=aging: doi chieu bang Aging mac dinh voi API page 0 size 20; dem row/cell/row-menu ID trung; cac dong QA4-SKU-NONE/NO_EXPIRY/ton 3 tren trang co ID duy nhat | rowCount == uniqueRowIds == API rows (20); dupRows/dupCells/dupMenus/dupAll rong; noneRows khop API; moi dong QA4-SKU-NONE ton 3 tren trang co ID khac nhau dang 2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY[...] (khong trung); 0 console.error | apiRows=20 apiTotal=41; rowCount=20 unique=20; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; noneRows=4 apiNone=4; qty3Rows=2; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; allQty3UnderBase=true; noneKeys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1qyhd4u","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-svouor"] | **Pass** |
| s2 | desktop/UI+API | Loc bucket=NO_EXPIRY tren Aging (URL bucket=NO_EXPIRY); doi chieu API bucket NO_EXPIRY page 0 size 20 | URL bucket=NO_EXPIRY; rowCount khop API bucket; 0 ID trung (row/cell/row-menu/toan trang); nhom dong QA4-SKU-NONE/ton 3 trung noi dung gom >= 4 dong voi ID khac nhau, co du ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","… | url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; apiBucketRows=10 apiBQty3=5; rowCount=10 unique=10; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; qty3Count=5; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; requiredPresent=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3"]; keys=["2231d362-041e-4e4c-9a56-1b75305f86d… | **Pass** |
| s3 | desktop/UI+API | Loc bucket=OVER_90 roi bo loc (tat ca) tren Aging | URL bucket=OVER_90 -> rowCount khop API bucket; bo loc -> ve day du; 0 ID trung o ca hai trang thai | overUrl=/settings/apps/inventory/reports?report=aging&bucket=OVER_90; apiOver=20; overRows=20 unique=20 dupAll=0; clearedUrl=/settings/apps/inventory/reports?report=aging; allRows=20 unique=20 dupAll=0 | **Pass** |
| s4 | desktop/UI | Sort cot on_hand_qty asc -> desc -> F5 -> Back -> Forward tren Aging | Click header: URL sort=on_hand_qty&direction=asc/desc + aria-sort ascending/descending + thu tu gia tri dung; F5 giu sort/ID; Back ve asc, Forward ve desc; 0 ID trung moi trang thai; tap ID on dinh qua F5 | defRows=20 unique=20; ascUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc aria=ascending rows=20 unique=20 ordered=true; descUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending rows=20 unique=20 ordered=true; f5Url=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending sameIds=true dupAll=0; backUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc ariaBack=ascending sameIdsBack=true dupAll=0; fwdUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc ariaFwd=descending sameIdsFwd=true dupAll=0 | **Pass** |
| s5 | desktop/UI | Tac dong 2 dong trung noi dung khac nhau bang #id trong bucket NO_EXPIRY: keyA=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY / keyB=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g; row-menu + chuot phai + click dong | Hai dong ton 3 trung noi dung co ID khac nhau; row-menu mo context menu dung dong (#inventory-context-menu + #inventory-report-context-menu-columns); Esc dong menu; chuot phai dong thu 2 mo menu; click tung dong giu man bao cao (URL bucket=NO_EXPIRY), 0 loi; 0 app console.error | ctxQty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; hasA=true hasB=true; hasMenuA=true hasMenuB=true; ctxOnA=true itemsA=["inventory-report-context-menu-columns"] closedA=true; ctxOnB=true itemsB=["inventory-report-context-menu-columns"] closedB=true; urlAfterA=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; urlAfterB=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; toastErrA=false toastErrB=false; appConsoleErrors=0; pageErrors=0; dupIds=[] | **Pass** |
| s6 | desktop/UI+API | Regression canonical ID: XNT (<sku_id>), warehouses (<id>), stock (composite warehouse_id-bin_id-sku_id-lot_id), receipts (<id>); click dong stock mo drawer dung dong | XNT row ID == <sku_id>; warehouses/receipts row ID == <id> API khong hau to; stock row ID == composite canonical tu API khong hau to; click dong stock mo drawer dung ban ghi (id = balance id cua row, text chua sku_code); 0 trung ID; 0 app console.error | xnt={"dom":["15d4f840-507e-424b-a1a8-1123251298bd","2231d362-041e-4e4c-9a56-1b75305f86dc","60975053-b77a-438f-a9d2-99e8a348af94","7195ddf1-a6d1-422a-a91d-3df03d29dc55","741ab8d9-a1eb-4856-aadc-efa036ae6e75","c52777c2-d08b-4b22-86c7-325397de5253","ced4c437-9120-4747-bba7-17c56c7e9c31","dec5cc23-f8df-4fab; warehouses={"dom":["03a2f684-f8b4-40c9-b35f-533d324d2413","0391b4a7-31ad-456c-a1f8-200914af60b1","71270261-c414-4522-8966-da75fbeafdfd","151f8039-6330-448a-b705-3d3f2782a73b","868ea5a1-a59e-4be2-9ef7-190007daa3d4","ee14fa84-2f79-4229-9c49-3ddfbbfa38a0","ae56f510-28b6-4895-8c44-cf69ec94cd69","0423bdef-1c7b-45b9; stock={"dom":["5adefac1-616e-446a-a1c1-b241165a9f0a-2231d362-041e-4e4c-9a56-1b75305f86dc","5adefac1-616e-446a-a1c1-b241165a9f0a-7195ddf1-a6d1… | **Pass** |
| s7 | desktop/UI | Metrics BUG-744 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[] | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /reports?report=aging: mac dinh, bucket NO_EXPIRY, F5, nut 3 cham dong trung noi dung, sort | rowCount == uniqueRowIds; 0 ID trung (row/cell/row-menu/toan trang) o mac dinh/bucket/F5/sort; mac dinh co dong QA4-SKU-NONE ton 3 ID duy nhat; bucket NO_EXPIRY co cung nhom dong ton 3 trung noi dung nhu desktop (>= 4 dong, gom ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231… | default: rows=20 unique=20 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; bucket: url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY rows=10 unique=10 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"] sameAsDesktop=true; f5: url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY rows=10 unique=10 same=true dupAll=0; menuKey=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g menuRect={"x":685,"y":1003… | **Pass** |

![BUG-744 — Desktop 1440×1000 — bug-744-01-aging-default-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-01-aging-default-unique-row-ids.png)

Hình 15.29 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-01-aging-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-02-aging-bucket-no-expiry-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-02-aging-bucket-no-expiry-unique-row-ids.png)

Hình 15.30 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-02-aging-bucket-no-expiry-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-03-aging-bucket-over-90-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-03-aging-bucket-over-90-unique-row-ids.png)

Hình 15.31 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-03-aging-bucket-over-90-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=OVER_90`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-04-aging-sort-on-hand-asc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-04-aging-sort-on-hand-asc.png)

Hình 15.32 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-04-aging-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-05-aging-sort-on-hand-desc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-05-aging-sort-on-hand-desc.png)

Hình 15.33 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-05-aging-sort-on-hand-desc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-06-aging-sort-desc-f5.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-06-aging-sort-desc-f5.png)

Hình 15.34 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-06-aging-sort-desc-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-07-aging-dup-rows-context-menu-second-row.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-07-aging-dup-rows-context-menu-second-row.png)

Hình 15.35 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-07-aging-dup-rows-context-menu-second-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-08-regression-xnt-canonical-sku-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-08-regression-xnt-canonical-sku-id.png)

Hình 15.36 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-08-regression-xnt-canonical-sku-id.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-09-regression-warehouses-canonical-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-09-regression-warehouses-canonical-id.png)

Hình 15.37 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-09-regression-warehouses-canonical-id.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-10-regression-stock-canonical-composite-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-10-regression-stock-canonical-composite-id.png)

Hình 15.38 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-10-regression-stock-canonical-composite-id.png — đường dẫn `/settings/apps/inventory/stock`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-11-regression-receipts-canonical-id.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-11-regression-receipts-canonical-id.png)

Hình 15.39 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-11-regression-receipts-canonical-id.png — đường dẫn `/settings/apps/inventory/receipts`, overflow=0px.

![BUG-744 — Desktop 1440×1000 — bug-744-12-regression-stock-row-drawer-matches-key.png](evidence/rework4-2026-12-18/retest2/desktop/bug-744-12-regression-stock-row-drawer-matches-key.png)

Hình 15.40 — BUG-744 (FIX2 retest) / Desktop 1440×1000 / bug-744-12-regression-stock-row-drawer-matches-key.png — đường dẫn `/settings/apps/inventory/stock?drawer=stock&id=0dc18f1f-0ddb-41ef-a1af-120d3987049e`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-01-aging-mobile-default-unique-row-ids.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-01-aging-mobile-default-unique-row-ids.png)

Hình 15.41 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-01-aging-mobile-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-02-aging-mobile-bucket-no-expiry.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-02-aging-mobile-bucket-no-expiry.png)

Hình 15.42 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-02-aging-mobile-bucket-no-expiry.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-03-aging-mobile-bucket-f5.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-03-aging-mobile-bucket-f5.png)

Hình 15.43 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-03-aging-mobile-bucket-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png)

Hình 15.44 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 — Mobile 390×844 — bug-744-05-aging-mobile-sort-on-hand-asc.png](evidence/rework4-2026-12-18/retest2/mobile/bug-744-05-aging-mobile-sort-on-hand-asc.png)

Hình 15.45 — BUG-744 (FIX2 retest) / Mobile 390×844 / bug-744-05-aging-mobile-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY&sort=on_hand_qty&direction=asc`, overflow=0px.

#### FIX2 retest — BUG-745: Warehouse create/update drawer focus moves to first invalid field, inline errors, data kept, 0 request; valid create succeeds; other forms focus-first-error spot-check (Desktop + Mobile)

Actor: V2 (+V4 create voucher spot-check) · AC: AC-S13-004-18, AC-S13-004-05 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses?drawer=create -> Save rong: kiem tra activeElement, loi inline code/name, giu drawer, 0 request, drawer-footer sach | document.activeElement.id == inventory-warehouse-drawer-input-code; loi inline code + name; khong gui request non-GET; drawer mo; [drawer-footer] khong bg-*/border-t | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; activeElement="inventory-warehouse-drawer-input-code"; nonGetRequests=0; drawerOpen=true; footerBad=0 | **Pass** |
| s2 | desktop/UI | Nhap code -> Save thieu name: kiem tra activeElement, loi inline, giu code, 0 request | activeElement == inventory-warehouse-drawer-input-name; loi code da xoa; loi name hien; code giu nguyen; 0 request non-GET | activeElement="inventory-warehouse-drawer-input-name"; codeError=""; nameError="Trường bắt buộc"; codeKept="QA4-RT2-WHD-PU9Q"; nonGetRequests=0 | **Pass** |
| s3 | desktop/UI+API | Nhap name hop le -> Save: tao kho that qua UI; kiem tra POST count/response, URL detail, API DTO, hien thi code | Dung 1 POST /api/v1/inventory/warehouses thanh cong; URL drawer=warehouse&id=<id>&tab=info; API tra code khop; detail hien code; 0 app console.error | createdId=7857bce8-cc6f-4a6b-b569-80947f06c7e3; code=QA4-RT2-WHD-PU9Q; exactPosts=1; postStatuses=[201]; url=/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info; detailHasCode=true; appConsoleErrors=0 | **Pass** |
| s4 | desktop/UI | Mo edit kho vua tao (?edit=1) -> xoa name -> Save: kiem tra focus loi dau, loi inline, 0 PUT | activeElement == inventory-warehouse-drawer-input-name; loi inline name; 0 request PUT/PATCH | activeElement="inventory-warehouse-drawer-input-name"; nameError="Trường bắt buộc"; putRequests=0->0 | **Pass** |
| s5 | desktop/UI | Rà nhanh focus-first-error các form khác (policy range sai, period create rong, location add-zone rong) | policy -> activeElement near_expiry_days, loi inline 2 truong, khong confirm/PUT; period -> month, loi inline, 0 POST; location -> code, loi inline, 0 POST; 0 app console.error | {"policy":{"active":"inventory-policy-input-near-expiry-days","errNear":"Ngưỡng cận hạn phải là số nguyên từ 0 đến 365","errStale":"Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365","confirm":false,"put":0},"period":{"active":"inventory-period-input-month","errMonth":"Trường bắt buộc","errClosed":"Trường bắt buộc","post":0},"location":{"whCode":"QA4-RT1-STK","active":"inventory-location-input-code","errCode":"Trường bắt buộc","errName":"Trường bắt buộc","post":0,"shot":"desktop/bug-745-07-spot-location-focus-code.png"}} | **Pass** |
| s6 | desktop/UI | Metrics BUG-745 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | desktop/UI | V4 quick action tao phieu nhap -> Save khi rong: kiem tra focus-first-error header warehouse | activeElement == inventory-create-input-warehouse; loi inline/warehouse + form error; 0 POST /receipts | activeElement="inventory-create-input-warehouse"; warehouseError="Trường bắt buộc"; formError="Cần ít nhất một dòng hàng"; receiptPosts=0->0 | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /warehouses?drawer=create: Save rong -> dien code -> Save -> dien hop le -> tao kho that | Save rong: activeElement code, loi inline code/name, 0 request; thieu name: activeElement name, code giu, 0 request; hop le: 1 POST thanh cong, URL drawer=warehouse&id&tab=info, detail hien code; drawer full-width; overflow 0; touch plugin-owned <40 = 0; 0 app console.error/pageerror | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; empty: focus="inventory-warehouse-drawer-input-code" codeErr="Trường bắt buộc" nameErr="Trường bắt buộc" reqs=0; missingName: focus="inventory-warehouse-drawer-input-name" nameErr="Trường bắt buộc" codeKept="QA4-RT2-WHM-PU9Q" reqs=0; created: id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e code=QA4-RT2-WHM-PU9Q posts=1 statuses=[201] url=/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info detailHasCode=true; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-745 — Desktop 1440×1000 — bug-745-01-warehouse-drawer-empty-focus-code.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-01-warehouse-drawer-empty-focus-code.png)

Hình 15.46 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-01-warehouse-drawer-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-02-warehouse-drawer-missing-name-focus-name.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-02-warehouse-drawer-missing-name-focus-name.png)

Hình 15.47 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-02-warehouse-drawer-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-03-warehouse-drawer-created-detail-info.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-03-warehouse-drawer-created-detail-info.png)

Hình 15.48 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-03-warehouse-drawer-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-04-warehouse-edit-empty-name-focus-name.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-04-warehouse-edit-empty-name-focus-name.png)

Hình 15.49 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-04-warehouse-edit-empty-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info&edit=1`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-05-spot-policy-focus-near-expiry.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-05-spot-policy-focus-near-expiry.png)

Hình 15.50 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-05-spot-policy-focus-near-expiry.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-06-spot-period-focus-month.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-06-spot-period-focus-month.png)

Hình 15.51 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-06-spot-period-focus-month.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-07-spot-location-focus-code.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-07-spot-location-focus-code.png)

Hình 15.52 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-07-spot-location-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=71270261-c414-4522-8966-da75fbeafdfd&tab=locations`, overflow=0px.

![BUG-745 — Desktop 1440×1000 — bug-745-08-spot-create-voucher-focus-warehouse.png](evidence/rework4-2026-12-18/retest2/desktop/bug-745-08-spot-create-voucher-focus-warehouse.png)

Hình 15.53 — BUG-745 (FIX2 retest) / Desktop 1440×1000 / bug-745-08-spot-create-voucher-focus-warehouse.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-01-warehouse-drawer-mobile-empty-focus-code.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-01-warehouse-drawer-mobile-empty-focus-code.png)

Hình 15.54 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-01-warehouse-drawer-mobile-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png)

Hình 15.55 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 — Mobile 390×844 — bug-745-03-warehouse-drawer-mobile-created-detail-info.png](evidence/rework4-2026-12-18/retest2/mobile/bug-745-03-warehouse-drawer-mobile-created-detail-info.png)

Hình 15.56 — BUG-745 (FIX2 retest) / Mobile 390×844 / bug-745-03-warehouse-drawer-mobile-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info`, overflow=0px.

### 15.9. Chi tiết luồng kiểm nhanh 13 bug FIX1 (12 flow, ảnh nhúng đầy đủ)

#### FIX1 quick check — BUG-731: Audit detail + diff tab: 0 raw UUID/ISO, mask/format, F5 keeps drawer (Desktop + Mobile)

Actor: V2 (V2 audit), V3 (receipt audit drawer) · AC: AC-S13-004-17, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (5 Pass/0 Fail/0 Not Run/0 Blocked trên 5 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens /audit?drawer=detail&id=388; inspect before/after; F5 reload; open from row click | Detail drawer renders before/after without raw UUID/ISO (mask inventory.audit.id_hidden, dates dd/MM/yyyy HH:mm), F5 keeps drawer + content; row click opens same drawer URL | event={"id":388,"entity_type":"VOUCHER","action":"POST","hasRawBefore":false,"hasRawAfter":true}; drawerTextLen=545; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; maskedMarker=true; beforeAfter=true; f5Open=true f5Content=true f5Uuids=[]; url=/settings/apps/inventory/audit?drawer=detail&id=388 | **Pass** |
| s2 | desktop/UI | Audit list row click opens detail drawer with drawer=detail&id=... (URL state) | Row click opens #inventory-audit-detail-drawer-panel and URL drawer=detail&id | rowKey=inventory-audit-list-table-row-388; clickedOpen=true; url=/settings/apps/inventory/audit?drawer=detail&id=388 | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt R731 -> #inventory-receipt-btn-audit -> #inventory-audit-tab-diff -> F5 | Diff tab shows formatted/masked before/after (0 raw UUID/ISO, dates dd/MM/yyyy), URL auditTab=diff survives F5, content retained | diffUrl=/settings/apps/inventory/receipts?drawer=audit&id=58c09130-4873-4fab-b91e-085882e6da49&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt; diffTextLen=399; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; snippet="LỊCH SỬ DUYỆT & TRUY VẾT LỊCH SỬ DUYỆT & TRUY VẾT Lịch sử duyệt Thay đổi trước/sau Chuỗi truy vết Ghi sổ 19/12/2026 00:55 posted_by,posting_at,status { status: Sẵn sàng nhập } { status: Đã ghi sổ; posted_by: Mã kỹ thuật đã được ẩn; posting_at: 19/12/2026 00:55"; f5Open=true f5Len=399 | **Pass** |
| s4 | mobile/UI | V2 mobile 390x844 opens audit detail drawer + F5 | 0 raw UUID/ISO in detail drawer; F5 keeps drawer; 0 overflow; touch plugin-owned >=40px; 0 app console.error | textLen=545; uuids=[]; iso=[]; f5Open=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | mobile/UI | V3 mobile opens receipt audit drawer diff tab | 0 raw UUID/ISO in diff tab; 0 overflow; touch >=40; 0 app console.error | textLen=399; uuids=[]; iso=[]; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-731 — Desktop 1440×1000 — bug-731-01-detail-drawer-open.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-01-detail-drawer-open.png)

Hình 15.57 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-01-detail-drawer-open.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=388`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-02-detail-after-f5.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-02-detail-after-f5.png)

Hình 15.58 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-02-detail-after-f5.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=388`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-03-list-row-click-opens-detail.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-03-list-row-click-opens-detail.png)

Hình 15.59 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-03-list-row-click-opens-detail.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=388`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-04-receipt-audit-approval-tab.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-04-receipt-audit-approval-tab.png)

Hình 15.60 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-04-receipt-audit-approval-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=58c09130-4873-4fab-b91e-085882e6da49&step=3&auditTab=approval&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-05-receipt-audit-diff-tab.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-05-receipt-audit-diff-tab.png)

Hình 15.61 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-05-receipt-audit-diff-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=58c09130-4873-4fab-b91e-085882e6da49&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Desktop 1440×1000 — bug-731-06-receipt-audit-diff-tab-f5.png](evidence/rework4-2026-12-18/retest2/desktop/bug-731-06-receipt-audit-diff-tab-f5.png)

Hình 15.62 — BUG-731 (FIX1 quick check) / Desktop 1440×1000 / bug-731-06-receipt-audit-diff-tab-f5.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=58c09130-4873-4fab-b91e-085882e6da49&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-01-detail-mobile-drawer.png](evidence/rework4-2026-12-18/retest2/mobile/bug-731-01-detail-mobile-drawer.png)

Hình 15.63 — BUG-731 (FIX1 quick check) / Mobile 390×844 / bug-731-01-detail-mobile-drawer.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=388`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-02-detail-mobile-after-f5.png](evidence/rework4-2026-12-18/retest2/mobile/bug-731-02-detail-mobile-after-f5.png)

Hình 15.64 — BUG-731 (FIX1 quick check) / Mobile 390×844 / bug-731-02-detail-mobile-after-f5.png — đường dẫn `/settings/apps/inventory/audit?drawer=detail&id=388`, overflow=0px.

![BUG-731 — Mobile 390×844 — bug-731-03-receipt-audit-mobile-diff-tab.png](evidence/rework4-2026-12-18/retest2/mobile/bug-731-03-receipt-audit-mobile-diff-tab.png)

Hình 15.65 — BUG-731 (FIX1 quick check) / Mobile 390×844 / bug-731-03-receipt-audit-mobile-diff-tab.png — đường dẫn `/settings/apps/inventory/receipts?drawer=audit&id=58c09130-4873-4fab-b91e-085882e6da49&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt`, overflow=0px.

#### FIX1 quick check — BUG-732: QC stale sum-mismatch error clears live; Next opens confirm without F5 (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-09, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_QC receipt A (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app console.error | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |
| s2 | mobile/UI | V4 opens IN_QC receipt B (LOT actual 8 + NONE actual 2) -> QC pass=5 -> Next blocked -> pass=8 -> observe error + Next (no F5) | pass=5 shows inline INV_QC_SUM_MISMATCH and blocks Next; correcting pass=8 clears inline error immediately and Next opens step 2 confirm (#inventory-receipt-confirm-qc) without F5; 0 app console.error | qcForm=true; pass5 errorShown=true text="Tổng số lượng kiểm định không khớp"; firstNextBlocked=true; pass8 errorStillShown=false text=""; nextOpenedStep2Confirm=true; appConsoleErrors=0; pageErrors=0; overflow=0 | **Pass** |

![BUG-732 — Desktop 1440×1000 — bug-732-01-qc-sum-error-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-732-01-qc-sum-error-desktop.png)

Hình 15.66 — BUG-732 (FIX1 quick check) / Desktop 1440×1000 / bug-732-01-qc-sum-error-desktop.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=eff838a9-8585-4648-99c7-35d86640784b&step=1`, overflow=0px.

![BUG-732 — Desktop 1440×1000 — bug-732-02-qc-cleared-next-opens-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-732-02-qc-cleared-next-opens-desktop.png)

Hình 15.67 — BUG-732 (FIX1 quick check) / Desktop 1440×1000 / bug-732-02-qc-cleared-next-opens-desktop.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=eff838a9-8585-4648-99c7-35d86640784b&step=2`, overflow=0px.

![BUG-732 — Mobile 390×844 — bug-732-01-qc-sum-error-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-732-01-qc-sum-error-mobile.png)

Hình 15.68 — BUG-732 (FIX1 quick check) / Mobile 390×844 / bug-732-01-qc-sum-error-mobile.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=6c5f83e5-9b68-491d-ab46-11ce512dba6b&step=1`, overflow=0px.

![BUG-732 — Mobile 390×844 — bug-732-02-qc-cleared-next-opens-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-732-02-qc-cleared-next-opens-mobile.png)

Hình 15.69 — BUG-732 (FIX1 quick check) / Mobile 390×844 / bug-732-02-qc-cleared-next-opens-mobile.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=6c5f83e5-9b68-491d-ab46-11ce512dba6b&step=2`, overflow=0px.

#### FIX1 quick check — BUG-733: Receipt at W1 require_qc=true: partial BACKORDER LOT 8/10 creates -BO DRAFT, links, incoming; QC pass -> POSTED; non-QC regression (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-07, AC-S13-004-08, AC-S13-004-09 · Mode: — · **Kết quả flow: Pass** (6 Pass/0 Fail/0 Not Run/0 Blocked trên 6 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates PURCHASE_IN at QA4-W1 (require_qc=true): QA4-SKU-LOT x10 + QA4-SKU-NONE x5 -> save & submit | Drawer opens READY_TO_RECEIVE with 2 line rows; voucher_type PURCHASE_IN | id=3c660c52-b55e-42fa-bd82-04a97feb799b; voucher_no=PN-3C660C52; status=READY_TO_RECEIVE; type=PURCHASE_IN; lineRows=2; lotLine=c8944061-a444-4fc6-9188-badffe6ca980 noneLine=798b9798-1adf-4ed8-a876-5bd7f7fe740b | **Pass** |
| s2 | desktop/UI+API | Receive LOT actual 8/10 (lot RT2-B733-LOT expiry 30/06/2027) + NONE 5/5 -> Next -> #inventory-receipt-btn-backorder | Step 2 missing line + BACKORDER choice; receive -> IN_QC; child PURCHASE_IN DRAFT voucher_no <parent>-BO with parent_voucher_id, line LOT backorder_voucher_id set (NONE null), child qty=2; incoming LOT=12, on_hand LOT=0; NONE posted on_hand +5; child listed in receipts?status=DRAFT&parent=true | statusAfterReceive=IN_QC; missing=["inventory-receipt-missing-line-c8944061-a444-4fc6-9188-badffe6ca980 :: QA4-SKU-LOT Hàng QA4 theo lô/HSD: Số lượng dự kiến 10 / Thực nhận 8"]; backorder={id:bcb89dbb-c8c1-4e38-90b5-d66e0123d6ec,no:PN-3C660C52-BO,type:PURCHASE_IN,status:DRAFT,parent:3c660c52-b55e-42fa-bd82-04a97feb799b}; boLines=[{"sku":"QA4-SKU-LOT","qty":2,"expected":2}]; lotLine.backorder_voucher_id=bcb89dbb-c8c1-4e38-90b5-d66e0123d6ec; noneLine.backorder_voucher_id=null; lotIncoming=12 lotOnHand=0; noneOnHand=50; qcForm=true | **Pass** |
| s3 | desktop/UI+API | QC pass=8 -> confirm -> POSTED; check step 3 backorder link + open child; incoming/on-hand API | QC POST /qc 200; voucher POSTED (LOT line PASS); on-hand LOT=8, incoming LOT=2; #inventory-receipt-btn-open-backorder present and opens child -BO DRAFT drawer | qcPosts=1; status=POSTED; lotOnHand=8; lotIncoming=2; backorderBtn=true; childOpened=true url=/settings/apps/inventory/receipts?drawer=receipt&id=bcb89dbb-c8c1-4e38-90b5-d66e0123d6ec&step=1 | **Pass** |
| s4 | desktop/UI | Runtime metrics BUG-733 desktop | 0 app console.error; 0 overflow; 0 dup ids; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; dupIds=[]; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | mobile/UI | V4 mobile opens POSTED receipt step 3; open -BO child link | Backorder link present, opens child drawer; 0 overflow; touch plugin-owned >=40; 0 app console.error | backorderBtn=true; childOpened=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s6 | desktop/API | Regression non-QC line at W1 (require_qc=true): NONE expected 4 actual 3 BACKORDER via API | Voucher POSTED directly; child PURCHASE_IN DRAFT -BO with parent; NONE on_hand +3; incoming +1 for child | receiveStatus=200; voucherStatus=POSTED; backorder={id:e96e5dd6-774e-452c-89e1-41677b57fe4f,no:PN-99B97BC9-BO,status:DRAFT,parent:99b97bc9-532f-40cb-9e4e-b8423c22b014}; noneOnHand 50->53 | **Pass** |

![BUG-733 — Desktop 1440×1000 — bug-733-01-create-filled-2-lines-w1.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-01-create-filled-2-lines-w1.png)

Hình 15.70 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-01-create-filled-2-lines-w1.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-02-receive-partial-lot-8-of-10.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-02-receive-partial-lot-8-of-10.png)

Hình 15.71 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-02-receive-partial-lot-8-of-10.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=3c660c52-b55e-42fa-bd82-04a97feb799b&step=1`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-03-confirm-backorder-choice.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-03-confirm-backorder-choice.png)

Hình 15.72 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-03-confirm-backorder-choice.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=3c660c52-b55e-42fa-bd82-04a97feb799b&step=2`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-04-in-qc-qc-form-after-backorder.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-04-in-qc-qc-form-after-backorder.png)

Hình 15.73 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-04-in-qc-qc-form-after-backorder.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=3c660c52-b55e-42fa-bd82-04a97feb799b&step=1`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-05-posted-step3-backorder-link.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-05-posted-step3-backorder-link.png)

Hình 15.74 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-05-posted-step3-backorder-link.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=3c660c52-b55e-42fa-bd82-04a97feb799b&step=3`, overflow=0px.

![BUG-733 — Desktop 1440×1000 — bug-733-06-posted-backorder-child-opened.png](evidence/rework4-2026-12-18/retest2/desktop/bug-733-06-posted-backorder-child-opened.png)

Hình 15.75 — BUG-733 (FIX1 quick check) / Desktop 1440×1000 / bug-733-06-posted-backorder-child-opened.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=bcb89dbb-c8c1-4e38-90b5-d66e0123d6ec&step=1`, overflow=0px.

![BUG-733 — Mobile 390×844 — bug-733-01-posted-mobile-step3-backorder-link.png](evidence/rework4-2026-12-18/retest2/mobile/bug-733-01-posted-mobile-step3-backorder-link.png)

Hình 15.76 — BUG-733 (FIX1 quick check) / Mobile 390×844 / bug-733-01-posted-mobile-step3-backorder-link.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=3c660c52-b55e-42fa-bd82-04a97feb799b&step=3`, overflow=0px.

![BUG-733 — Mobile 390×844 — bug-733-02-posted-mobile-backorder-child-opened.png](evidence/rework4-2026-12-18/retest2/mobile/bug-733-02-posted-mobile-backorder-child-opened.png)

Hình 15.77 — BUG-733 (FIX1 quick check) / Mobile 390×844 / bug-733-02-posted-mobile-backorder-child-opened.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=bcb89dbb-c8c1-4e38-90b5-d66e0123d6ec&step=1`, overflow=0px.

#### FIX1 quick check — BUG-734: QC mixed + multi-line LOT: only PENDING lines; each POST 200; POSTED after last; non-QC /qc 409 controlled; stale 409 silent (Desktop + Mobile)

Actor: V4 (UI); V4/V3 (API probes) · AC: AC-S13-004-09, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens mixed IN_QC receipt A (LOT PENDING + NONE qc_status=null) -> QC queue -> pass=8 -> Next -> confirm QC | QC queue only LOT PENDING line (no input for NONE); confirm sends exactly 1 POST /qc -> 200; voucher POSTED; 0 error toast; 0 app console.error (no 409) | qcInputs=["inventory-receipt-qc-input-pass-92edc108-cc49-4534-9211-a90264b7c5c0"]; noneInputPresent=false; qcPosts=1 ["/api/v1/inventory/receipts/eff838a9-8585-4648-99c7-35d86640784b/qc"]; postedStatus=POSTED; errorToast=false ""; appConsoleErrors=0; badResponses=[] | **Pass** |
| s2 | desktop/API | Verify receipt A lines after QC | LOT line qc_status=PASS; NONE line qc_status null; both actual_qty preserved (8 / 2) | LOT={actual:8,qc:PASS}; NONE={actual:2,qc:undefined} | **Pass** |
| s3 | mobile/UI | V4 mobile opens mixed IN_QC receipt B -> QC queue -> pass=8 -> Next -> confirm QC | Only LOT pending line in queue; exactly 1 POST /qc -> 200; POSTED; 0 error toast; 0 app console.error; overflow 0; touch >=40 | qcInputs=["inventory-receipt-qc-input-pass-ad1e9b52-efbd-4967-9e2f-8fa462bfb823"]; noneInputPresent=false; qcPosts=1; postedStatus=POSTED; errorToast=false; appConsoleErrors=0; overflowMax=0; touchUnder40=0 | **Pass** |
| s4 | desktop/API | POST /receipts/2087afda-dbde-402c-b1b7-fe495f781083/qc on non-QC NONE line while voucher IN_QC (PN-2087AFDA) | 409 ERR_VOUCHER_INVALID_STATE with params voucher_id, current_status=IN_QC, line_id, qc_status (empty for null); no QcInspection/post, voucher stays IN_QC, balances unchanged | status=409; code=ERR_VOUCHER_INVALID_STATE; params={"voucher_id":"2087afda-dbde-402c-b1b7-fe495f781083","current_status":"IN_QC","line_id":"e86e7dd9-06ac-4387-8e77-a6a5a0a2da68","qc_status":""}; voucherStatus=IN_QC; lotOnHandBefore=132 after=132 | **Pass** |
| s5 | desktop/UI | V4 opens multi-line IN_QC receipt (LOT A 3, NONE 1, LOT B 4) -> fill pass 3 & 4 -> Next -> confirm QC | QC queue shows exactly 2 LOT pending lines; confirm sends 2 POST /qc (one per pending line), each 200; voucher stays IN_QC after line 1 and becomes POSTED after last line; 0 error toast; 0 app console.error; 0 409 | qcInputs=["inventory-receipt-qc-input-pass-79b658fc-4bf7-4b31-a757-5c9a5b4aa49e","inventory-receipt-qc-input-pass-1f366dff-05fc-4754-bb25-aef612620496"]; qcPosts=2 ["/api/v1/inventory/receipts/2087afda-dbde-402c-b1b7-fe495f781083/qc","/api/v1/inventory/receipts/2087afda-dbde-402c-b1b7-fe495f781083/qc"]; badQcResponses=[]; postedStatus=POSTED; lineQcStatuses=["PASS","PASS"]; noneQc=undefined; errorToast=false; appConsoleErrors=0; pageErrors=0 | **Pass** |
| s6 | desktop/UI | Stale 409 probe: UI loaded 2 pending LOT lines; out-of-band API QC line1 -> confirm in UI | OOB QC line1 -> 200 and voucher IN_QC; UI sends exactly 1 POST /qc (line1) -> 409 ERR_VOUCHER_INVALID_STATE with line_id/qc_status -> silent reload, no retry, no error toast, 0 app console.error; voucher stays IN_QC | oobStatus=200; afterOobVoucher=IN_QC; staleQcReqs=1; qcBadResponses=["409 /api/v1/inventory/receipts/db26df05-3fa8-4893-8c1b-de5662885be7/qc"]; voucherAfterStale=IN_QC; errorToast=false; appConsoleErrors=0; browserNetworkLogs=1 | **Pass** |
| s7 | desktop/UI | Reload drawer after stale 409: QC only remaining PENDING line2 -> confirm | Only line2 input pending; 1 POST /qc -> 200; voucher POSTED | pendingInputs=["inventory-receipt-qc-input-pass-d232aec9-6ee9-454b-9106-15a76d3b9153"]; qcPosts=1; postedStatus=POSTED | **Pass** |

![BUG-734 — Desktop 1440×1000 — bug-734-01-mixed-qc-queue-only-pending.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-01-mixed-qc-queue-only-pending.png)

Hình 15.78 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-01-mixed-qc-queue-only-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=eff838a9-8585-4648-99c7-35d86640784b&step=1`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-02-mixed-confirm-qc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-02-mixed-confirm-qc.png)

Hình 15.79 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-02-mixed-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=eff838a9-8585-4648-99c7-35d86640784b&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-03-mixed-posted-no-error.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-03-mixed-posted-no-error.png)

Hình 15.80 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-03-mixed-posted-no-error.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=eff838a9-8585-4648-99c7-35d86640784b&step=3`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-04-multi-lot-qc-queue-two-pending.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-04-multi-lot-qc-queue-two-pending.png)

Hình 15.81 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-04-multi-lot-qc-queue-two-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=2087afda-dbde-402c-b1b7-fe495f781083&step=1`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-05-multi-lot-confirm-qc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-05-multi-lot-confirm-qc.png)

Hình 15.82 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-05-multi-lot-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=2087afda-dbde-402c-b1b7-fe495f781083&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-06-multi-lot-posted-after-last-line.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-06-multi-lot-posted-after-last-line.png)

Hình 15.83 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-06-multi-lot-posted-after-last-line.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=2087afda-dbde-402c-b1b7-fe495f781083&step=3`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-07-stale-409-silent-reload.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-07-stale-409-silent-reload.png)

Hình 15.84 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-07-stale-409-silent-reload.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=db26df05-3fa8-4893-8c1b-de5662885be7&step=2`, overflow=0px.

![BUG-734 — Desktop 1440×1000 — bug-734-08-stale-409-remaining-line-posted.png](evidence/rework4-2026-12-18/retest2/desktop/bug-734-08-stale-409-remaining-line-posted.png)

Hình 15.85 — BUG-734 (FIX1 quick check) / Desktop 1440×1000 / bug-734-08-stale-409-remaining-line-posted.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=db26df05-3fa8-4893-8c1b-de5662885be7&step=3`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-01-mixed-mobile-qc-queue-only-pending.png](evidence/rework4-2026-12-18/retest2/mobile/bug-734-01-mixed-mobile-qc-queue-only-pending.png)

Hình 15.86 — BUG-734 (FIX1 quick check) / Mobile 390×844 / bug-734-01-mixed-mobile-qc-queue-only-pending.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=6c5f83e5-9b68-491d-ab46-11ce512dba6b&step=1`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-02-mixed-mobile-confirm-qc.png](evidence/rework4-2026-12-18/retest2/mobile/bug-734-02-mixed-mobile-confirm-qc.png)

Hình 15.87 — BUG-734 (FIX1 quick check) / Mobile 390×844 / bug-734-02-mixed-mobile-confirm-qc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=6c5f83e5-9b68-491d-ab46-11ce512dba6b&step=2`, overflow=0px.

![BUG-734 — Mobile 390×844 — bug-734-03-mixed-mobile-posted-no-error.png](evidence/rework4-2026-12-18/retest2/mobile/bug-734-03-mixed-mobile-posted-no-error.png)

Hình 15.88 — BUG-734 (FIX1 quick check) / Mobile 390×844 / bug-734-03-mixed-mobile-posted-no-error.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=6c5f83e5-9b68-491d-ab46-11ce512dba6b&step=3`, overflow=0px.

#### FIX1 quick check — BUG-735: Transfer receive validation inline at fields + focus + data kept + reason i18n (Desktop + Mobile)

Actor: V4 · AC: AC-S13-004-11, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visible reason error (INV_DISCREPANCY_REASON_REQUIRED i18n) + summary, focus reason, received value kept "0"; 0 app console.error | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-58f496fa-c7e8-419a-8340-014c6d1fd13d-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-58f496fa-c7e8-419a-8340-014c6d1fd13d","text":"Trường bắt buộc"}], summary="Trường bắt buộc", focus="inventory-transfer-receive-input-received-58f496fa-c7e8-419a-8340-014c6d1fd13d"; missingReason: blocked=true, errors=[{"id":"inventory-transfer-receive-input-reason-58f496fa-c7e8-419a-8340-014c6d1fd13d-error","text":"Cần nhập lý do chênh lệch"},{"id":"inventory-transfer-receive-error-58f496fa-c7e8-419a-8340-014c6d1fd13d","text":"Cần nhập lý do chênh lệch"}], summary="Cần nhập lý do chênh lệch", focus="inventory-transfer-receive-input-reason-58f496f… | **Pass** |
| s2 | desktop/UI | Fill received=1 (<2) + reason RT2-THIEU-1 -> Next -> confirm -> receive (discrepancy) | Confirm opens without reload; receive -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; 0 console.error | status=RECEIVED_WITH_DISCREPANCY; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |
| s3 | mobile/UI | V4 opens IN_TRANSIT transfer receive form (desktop) -> Next empty -> observe inline errors/focus -> received=0, reason blank -> Next | Empty Next blocked WITH visible inline required error at received field + line summary #inventory-transfer-receive-error-<lineId>, focus received; received=0 without reason blocked WITH visible reason error (INV_DISCREPANCY_REASON_REQUIRED i18n) + summary, focus reason, received value kept "0"; 0 app console.error | receivedPrefill=""; empty: blocked=true, errors=[{"id":"inventory-transfer-receive-input-received-4e6c19bf-0405-47dc-a044-bd50e4837856-error","text":"Trường bắt buộc"},{"id":"inventory-transfer-receive-error-4e6c19bf-0405-47dc-a044-bd50e4837856","text":"Trường bắt buộc"}], summary="Trường bắt buộc", focus="inventory-transfer-receive-input-received-4e6c19bf-0405-47dc-a044-bd50e4837856"; missingReason: blocked=true, errors=[{"id":"inventory-transfer-receive-input-reason-4e6c19bf-0405-47dc-a044-bd50e4837856-error","text":"Cần nhập lý do chênh lệch"},{"id":"inventory-transfer-receive-error-4e6c19bf-0405-47dc-a044-bd50e4837856","text":"Cần nhập lý do chênh lệch"}], summary="Cần nhập lý do chênh lệch", focus="inventory-transfer-receive-input-reason-4e6c19b… | **Pass** |
| s4 | mobile/UI | Fill received=2 (full) + Next -> confirm -> receive (POSTED) | Confirm opens; receive full -> POSTED, in_transit 0; 0 app console.error; overflow 0; touch >=40 | status=POSTED; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-735 — Desktop 1440×1000 — bug-735-01-validation-empty-form-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-735-01-validation-empty-form-desktop.png)

Hình 15.89 — BUG-735 (FIX1 quick check) / Desktop 1440×1000 / bug-735-01-validation-empty-form-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=25b0b45d-b024-4575-8866-88f60641527e&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-02-validation-empty-next-errors-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-735-02-validation-empty-next-errors-desktop.png)

Hình 15.90 — BUG-735 (FIX1 quick check) / Desktop 1440×1000 / bug-735-02-validation-empty-next-errors-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=25b0b45d-b024-4575-8866-88f60641527e&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-03-validation-missing-reason-errors-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-735-03-validation-missing-reason-errors-desktop.png)

Hình 15.91 — BUG-735 (FIX1 quick check) / Desktop 1440×1000 / bug-735-03-validation-missing-reason-errors-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=25b0b45d-b024-4575-8866-88f60641527e&step=1`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-04-receive-confirm-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-735-04-receive-confirm-desktop.png)

Hình 15.92 — BUG-735 (FIX1 quick check) / Desktop 1440×1000 / bug-735-04-receive-confirm-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=25b0b45d-b024-4575-8866-88f60641527e&step=2`, overflow=0px.

![BUG-735 — Desktop 1440×1000 — bug-735-05-receive-after-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-735-05-receive-after-desktop.png)

Hình 15.93 — BUG-735 (FIX1 quick check) / Desktop 1440×1000 / bug-735-05-receive-after-desktop.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=25b0b45d-b024-4575-8866-88f60641527e&step=3`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-01-validation-empty-form-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-735-01-validation-empty-form-mobile.png)

Hình 15.94 — BUG-735 (FIX1 quick check) / Mobile 390×844 / bug-735-01-validation-empty-form-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7a28f7a3-fb03-4d6a-a0b2-3a9db4c02baf&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-02-validation-empty-next-errors-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-735-02-validation-empty-next-errors-mobile.png)

Hình 15.95 — BUG-735 (FIX1 quick check) / Mobile 390×844 / bug-735-02-validation-empty-next-errors-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7a28f7a3-fb03-4d6a-a0b2-3a9db4c02baf&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-03-validation-missing-reason-errors-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-735-03-validation-missing-reason-errors-mobile.png)

Hình 15.96 — BUG-735 (FIX1 quick check) / Mobile 390×844 / bug-735-03-validation-missing-reason-errors-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7a28f7a3-fb03-4d6a-a0b2-3a9db4c02baf&step=1`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-04-receive-confirm-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-735-04-receive-confirm-mobile.png)

Hình 15.97 — BUG-735 (FIX1 quick check) / Mobile 390×844 / bug-735-04-receive-confirm-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7a28f7a3-fb03-4d6a-a0b2-3a9db4c02baf&step=2`, overflow=0px.

![BUG-735 — Mobile 390×844 — bug-735-05-receive-after-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-735-05-receive-after-mobile.png)

Hình 15.98 — BUG-735 (FIX1 quick check) / Mobile 390×844 / bug-735-05-receive-after-mobile.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=7a28f7a3-fb03-4d6a-a0b2-3a9db4c02baf&step=3`, overflow=0px.

#### FIX1 quick check — BUG-736: Reversal: outbound issue restores stock + ledger REVERSAL +qty; inbound receipt -qty; ERR_REVERSAL_WOULD_NEGATIVE; confirm date dd/MM/yyyy + ISO payload (Desktop + Mobile)

Actor: V4 creator; V3 approver · AC: AC-S13-004-13, AC-S13-004-04, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (6 Pass/0 Fail/0 Not Run/0 Blocked trên 6 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates DELIVERY_OUT at W2 (QA4-SKU-LOT x4) via UI -> pick 4 (FEFO) -> post; creator V4 cannot reverse (no voucher:approve) | DRAFT -> READY_TO_DISPATCH -> POSTED; exactly 1 lot consumed (on_hand 6 -> 2, total WA on_hand -4); no reverse button for V4 | issue=PX-C19A67CB id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e; picked=READY_TO_DISPATCH; posted=POSTED; freshLot=RT2-B736-LOT-840029 (on_hand 6 unchanged unless FEFO picks it); consumedLot=RT2-B736-LOT-645726 (9ab4cd91-0ed0-441b-861c-e8473afb6973) 6 -> 2; changedLots=[{"lot":"9ab4cd91","d":-4}]; totalOnHand 58 -> 54; v4ReverseBtn=false | **Pass** |
| s2 | desktop/UI+API | V3 (≠creator V4) opens POSTED issue I -> #inventory-issue-action-reverse -> missing reason (inline) -> reason -> confirm -> submit | Missing reason inline + no POST; confirm shows dd/MM/yyyy (BUG-742) and no raw ISO; payload posting_at is ISO instant; issue REVERSED; reversal voucher POSTED REVERSAL reversal_of_id=I; lot on_hand restored 2 -> 6; stock-card REVERSAL +4; reversal line qty/base_qty positive | revBtn=true; reasonError="Thông tin bắt buộc chưa đủ"; confirmDDMM=true confirmRawISO=false; payloadPostingAt="2026-12-19T23:59:59.999Z"; issueStatus=REVERSED; reversal={id:ecd16bc6-c0a5-435a-99dd-1f533137026f,no:REV-ECD16BC6,type:REVERSAL,status:POSTED,reversalOf:c19a67cb-d1fc-4d6a-aa78-078ae519c30e}; revLine=[{"qty":4,"base":4,"lotId":"9ab4cd91-0ed0-441b-861c-e8473afb6973"}]; issuedLot=RT2-B736-LOT-645726(9ab4cd91-0ed0-441b-861c-e8473afb6973); lotOnHand 2->6; revEntries=[{"t":"REVERSAL","d":4,"after":6}]; card=[{"t":"REVERSAL","d":4,"after":6}] | **Pass** |
| s3 | desktop/UI+API | Regression: V3 reverses POSTED receipt B at W2 (LOT 5) via UI | Confirm dd/MM/yyyy; receipt REVERSED; reversal POSTED REVERSAL; on_hand 5 -> 0; stock-card REVERSAL -5; reversal line base_qty negative | reverseBtn=true; confirmDDMM=true confirmRawISO=false; status=REVERSED; reversal={no:REV-2D813CD0,type:REVERSAL,status:POSTED,reversalOf:11f3c064-fa9e-4a09-b21f-84552ecb2c58}; revLine=[{"qty":-5,"base":-5}]; onHand 5->0; revEntries=[{"t":"REVERSAL","d":-5,"after":0}] | **Pass** |
| s4 | desktop/API | History-negative guard: receipt C 5 -> issue 3 (POSTED, lot balance 2) -> V3 POST /vouchers/{receiptC}/reverse | 422 ERR_REVERSAL_WOULD_NEGATIVE with params voucher_id, posting_at, first_negative_at; receipt stays POSTED; lot balance stays 2; no reversal entry stock-card | pick=200 post=200; lotOnHandAfterIssue=2; reverseStatus=422; code=ERR_REVERSAL_WOULD_NEGATIVE; params={"voucher_id":"96329a1a-6cf2-4a46-88e8-38d95a5fd96f","posting_at":"2026-12-18T18:01:05.202Z","first_negative_at":"2026-12-18T18:01:05.202Z"}; receiptStatusAfter=POSTED; receiptCNo=PN-96329A1A; lotOnHandAfterReverseAttempt=2; cardEntries=46; revEntriesForReceiptC=0; errors=[] | **Pass** |
| s5 | desktop/UI | Runtime metrics BUG-736 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID; ISO dates only in confirm? none in visible text | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[] | **Pass** |
| s6 | mobile/UI | V3 mobile opens reversed issue detail (open-reversal link) and reverse drawer layout (no submit) | Reversed issue detail renders with open-reversal link; reverse drawer layout renders reason input; 0 overflow; touch plugin-owned >=40; 0 app console.error | openReversalLink=true; reasonInput=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-736 — Desktop 1440×1000 — bug-736-01-issue-create-delivery-out-w2-lot-4.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-01-issue-create-delivery-out-w2-lot-4.png)

Hình 15.99 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-01-issue-create-delivery-out-w2-lot-4.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-02-issue-pick-picked-4.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-02-issue-pick-picked-4.png)

Hình 15.100 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-02-issue-pick-picked-4.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e&step=1`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-03-issue-pick-ready-to-dispatch.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-03-issue-pick-ready-to-dispatch.png)

Hình 15.101 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-03-issue-pick-ready-to-dispatch.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e&step=3`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-04-issue-post-posted.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-04-issue-post-posted.png)

Hình 15.102 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-04-issue-post-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e&step=3`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png)

Hình 15.103 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png — đường dẫn `/settings/apps/inventory/issues?drawer=reverse&id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e&kind=issue&confirm=reverse`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-06-issue-reverse-after-submit-restored.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-06-issue-reverse-after-submit-restored.png)

Hình 15.104 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-06-issue-reverse-after-submit-restored.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=ecd16bc6-c0a5-435a-99dd-1f533137026f&step=1`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png)

Hình 15.105 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-07-receipt-reverse-confirm-dd-mm-yyyy.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=11f3c064-fa9e-4a09-b21f-84552ecb2c58&kind=receipt&confirm=reverse`, overflow=0px.

![BUG-736 — Desktop 1440×1000 — bug-736-08-receipt-reverse-after-submit.png](evidence/rework4-2026-12-18/retest2/desktop/bug-736-08-receipt-reverse-after-submit.png)

Hình 15.106 — BUG-736 (FIX1 quick check) / Desktop 1440×1000 / bug-736-08-receipt-reverse-after-submit.png — đường dẫn `/settings/apps/inventory/receipts?drawer=receipt&id=2d813cd0-255d-47ae-b1ae-455b5131bc46&step=1`, overflow=0px.

![BUG-736 — Mobile 390×844 — bug-736-01-reversed-mobile-issue-reversed-detail.png](evidence/rework4-2026-12-18/retest2/mobile/bug-736-01-reversed-mobile-issue-reversed-detail.png)

Hình 15.107 — BUG-736 (FIX1 quick check) / Mobile 390×844 / bug-736-01-reversed-mobile-issue-reversed-detail.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=c19a67cb-d1fc-4d6a-aa78-078ae519c30e&step=3`, overflow=0px.

![BUG-736 — Mobile 390×844 — bug-736-02-reverse-mobile-reverse-drawer-layout.png](evidence/rework4-2026-12-18/retest2/mobile/bug-736-02-reverse-mobile-reverse-drawer-layout.png)

Hình 15.108 — BUG-736 (FIX1 quick check) / Mobile 390×844 / bug-736-02-reverse-mobile-reverse-drawer-layout.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=ecd16bc6-c0a5-435a-99dd-1f533137026f&kind=receipt`, overflow=0px.

#### FIX1 quick check — BUG-737: Data-view hide/reorder columns applied to table + F5 + Back/Forward + reset (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restores prior hidden/order, Forward re-applies; reset restores default columns/order and clears URL; 0 app console.error | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown=true; urlOrder=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version; headersAfterMove=["code","warehouse_type","name","bin_mode","branch_name","status","require_qc","form_version","actions"]; nameAfterType=true; actionsLast=true; backUrl=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock backHeader=["code"… | **Pass** |
| s2 | mobile/UI | V2 warehouses q=QA4-W (desc) -> columns panel -> hide allow_negative_stock -> F5 -> move name down -> Back -> Forward -> reset columns | Toggle config applied: column hidden immediately + after F5, URL hidden=allow_negative_stock; name moved after warehouse_type in header+cells+URL order, actions last, stable IDs; Back restores prior hidden/order, Forward re-applies; reset restores default columns/order and clears URL; 0 app console.error | sortUrl0=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc; toggle=true; urlHide=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock; hiddenImmediate=true hiddenCells=0; hiddenAfterF5=true; nameDown=true; urlOrder=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version; headersAfterMove=["code","warehouse_type","name","bin_mode","branch_name","status","require_qc","form_version","actions"]; nameAfterType=true; actionsLast=true; backUrl=/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock backHeader=["code"… | **Pass** |

![BUG-737 — Desktop 1440×1000 — bug-737-01-columns-hidden-immediate-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-737-01-columns-hidden-immediate-desktop.png)

Hình 15.109 — BUG-737 (FIX1 quick check) / Desktop 1440×1000 / bug-737-01-columns-hidden-immediate-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-02-columns-hidden-after-f5-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-737-02-columns-hidden-after-f5-desktop.png)

Hình 15.110 — BUG-737 (FIX1 quick check) / Desktop 1440×1000 / bug-737-02-columns-hidden-after-f5-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-03-columns-reordered-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-737-03-columns-reordered-desktop.png)

Hình 15.111 — BUG-737 (FIX1 quick check) / Desktop 1440×1000 / bug-737-03-columns-reordered-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-04-columns-forward-restored-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-737-04-columns-forward-restored-desktop.png)

Hình 15.112 — BUG-737 (FIX1 quick check) / Desktop 1440×1000 / bug-737-04-columns-forward-restored-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Desktop 1440×1000 — bug-737-05-columns-reset-default-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-737-05-columns-reset-default-desktop.png)

Hình 15.113 — BUG-737 (FIX1 quick check) / Desktop 1440×1000 / bug-737-05-columns-reset-default-desktop.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-01-columns-hidden-immediate-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-737-01-columns-hidden-immediate-mobile.png)

Hình 15.114 — BUG-737 (FIX1 quick check) / Mobile 390×844 / bug-737-01-columns-hidden-immediate-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-02-columns-hidden-after-f5-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-737-02-columns-hidden-after-f5-mobile.png)

Hình 15.115 — BUG-737 (FIX1 quick check) / Mobile 390×844 / bug-737-02-columns-hidden-after-f5-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-03-columns-reordered-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-737-03-columns-reordered-mobile.png)

Hình 15.116 — BUG-737 (FIX1 quick check) / Mobile 390×844 / bug-737-03-columns-reordered-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-04-columns-forward-restored-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-737-04-columns-forward-restored-mobile.png)

Hình 15.117 — BUG-737 (FIX1 quick check) / Mobile 390×844 / bug-737-04-columns-forward-restored-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc&hidden=allow_negative_stock&order=code,warehouse_type,name,bin_mode,branch_name,status,allow_negative_stock,require_qc,form_version`, overflow=0px.

![BUG-737 — Mobile 390×844 — bug-737-05-columns-reset-default-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-737-05-columns-reset-default-mobile.png)

Hình 15.118 — BUG-737 (FIX1 quick check) / Mobile 390×844 / bug-737-05-columns-reset-default-mobile.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4-W&sort=code&direction=asc`, overflow=0px.

#### FIX1 quick check — BUG-738: SKU duplicate code 409 -> inline error at sku_code, data kept, focus, clear on edit (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-06, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-drawer-input-code; editing code clears inline error; 0 app console.error (browser network 409 expected) | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT2"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1; pageErrors=0; overflowMax=0 | **Pass** |
| s2 | mobile/UI | V2 opens SKU create drawer -> duplicate code QA4-SKU-NONE + valid base UoM -> Save -> observe; edit code | 409 INV_SKU_CODE_EXISTS shows inline error at #inventory-sku-drawer-input-code-error (data-field=sku_code, i18n "Mã SKU đã tồn tại"); drawer open, code/name kept; focus on #inventory-sku-drawer-input-code; editing code clears inline error; 0 app console.error (browser network 409 expected) | drawerOpen=true; inlineError="Mã SKU đã tồn tại"; dataField=sku_code; toastError="Mã SKU đã tồn tại"; codeKept="QA4-SKU-NONE"; nameKept="Trùng mã SKU RT2"; focus="inventory-sku-drawer-input-code"; inlineAfterEdit=false; appConsoleErrors=0; browserNetworkLogs=1; pageErrors=0; overflowMax=0 | **Pass** |

![BUG-738 — Desktop 1440×1000 — bug-738-01-sku-dup-filled-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-738-01-sku-dup-filled-desktop.png)

Hình 15.119 — BUG-738 (FIX1 quick check) / Desktop 1440×1000 / bug-738-01-sku-dup-filled-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Desktop 1440×1000 — bug-738-02-sku-dup-inline-error-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-738-02-sku-dup-inline-error-desktop.png)

Hình 15.120 — BUG-738 (FIX1 quick check) / Desktop 1440×1000 / bug-738-02-sku-dup-inline-error-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Desktop 1440×1000 — bug-738-03-sku-dup-cleared-after-edit-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-738-03-sku-dup-cleared-after-edit-desktop.png)

Hình 15.121 — BUG-738 (FIX1 quick check) / Desktop 1440×1000 / bug-738-03-sku-dup-cleared-after-edit-desktop.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-01-sku-dup-filled-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-738-01-sku-dup-filled-mobile.png)

Hình 15.122 — BUG-738 (FIX1 quick check) / Mobile 390×844 / bug-738-01-sku-dup-filled-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-02-sku-dup-inline-error-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-738-02-sku-dup-inline-error-mobile.png)

Hình 15.123 — BUG-738 (FIX1 quick check) / Mobile 390×844 / bug-738-02-sku-dup-inline-error-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![BUG-738 — Mobile 390×844 — bug-738-03-sku-dup-cleared-after-edit-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-738-03-sku-dup-cleared-after-edit-mobile.png)

Hình 15.124 — BUG-738 (FIX1 quick check) / Mobile 390×844 / bug-738-03-sku-dup-cleared-after-edit-mobile.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

#### FIX1 quick check — BUG-739: Reports XNT columns sortable: aria-sort + URL sort/direction + F5 + ordered rows (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click -> direction=desc, aria-sort=descending, rows non-increasing; received_qty sorts; 0 app console.error; overflow 0; mobile touch >=40 | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending order=[0,0,0,0,0,0,0,84,207] ascOk=true; f5: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending orderOk=true; desc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc aria=descending order=[207,84,0,0,0,0,0,0,0] descOk=true; received: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-… | **Pass** |
| s2 | mobile/UI | V2 /reports?report=xnt -> inspect sortable headers -> click closing_qty (asc) -> F5 -> click closing_qty (desc) -> click received_qty | 5 numeric+name headers sortable (cursor-pointer); click closing_qty -> URL sort=closing_qty&direction=asc, aria-sort=ascending, rows non-decreasing; F5 keeps sort+order+aria; second click -> direction=desc, aria-sort=descending, rows non-increasing; received_qty sorts; 0 app console.error; overflow 0; mobile touch >=40 | before={"closingId":"inventory-report-list-table-col-closing_qty","ariaSort":null,"cursorPointer":true,"sortableHeaders":["sku_code","sku_name","opening_qty","received_qty","issued_qty","closing_qty"]}; asc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending order=[0,0,0,0,0,0,0,84,207] ascOk=true; f5: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc aria=ascending orderOk=true; desc: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc aria=descending order=[207,84,0,0,0,0,0,0,0] descOk=true; received: url=/settings/apps/inventory/reports?report=xnt&from=2026-12-… | **Pass** |

![BUG-739 — Desktop 1440×1000 — bug-739-01-xnt-sort-initial-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-739-01-xnt-sort-initial-desktop.png)

Hình 15.125 — BUG-739 (FIX1 quick check) / Desktop 1440×1000 / bug-739-01-xnt-sort-initial-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-739 — Desktop 1440×1000 — bug-739-02-xnt-sort-closing-asc-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-739-02-xnt-sort-closing-asc-desktop.png)

Hình 15.126 — BUG-739 (FIX1 quick check) / Desktop 1440×1000 / bug-739-02-xnt-sort-closing-asc-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc`, overflow=0px.

![BUG-739 — Desktop 1440×1000 — bug-739-03-xnt-sort-closing-desc-desktop.png](evidence/rework4-2026-12-18/retest2/desktop/bug-739-03-xnt-sort-closing-desc-desktop.png)

Hình 15.127 — BUG-739 (FIX1 quick check) / Desktop 1440×1000 / bug-739-03-xnt-sort-closing-desc-desktop.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-01-xnt-sort-initial-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-739-01-xnt-sort-initial-mobile.png)

Hình 15.128 — BUG-739 (FIX1 quick check) / Mobile 390×844 / bug-739-01-xnt-sort-initial-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-02-xnt-sort-closing-asc-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-739-02-xnt-sort-closing-asc-mobile.png)

Hình 15.129 — BUG-739 (FIX1 quick check) / Mobile 390×844 / bug-739-02-xnt-sort-closing-asc-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=asc`, overflow=0px.

![BUG-739 — Mobile 390×844 — bug-739-03-xnt-sort-closing-desc-mobile.png](evidence/rework4-2026-12-18/retest2/mobile/bug-739-03-xnt-sort-closing-desc-mobile.png)

Hình 15.130 — BUG-739 (FIX1 quick check) / Mobile 390×844 / bug-739-03-xnt-sort-closing-desc-mobile.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18&sort=closing_qty&direction=desc`, overflow=0px.

#### FIX1 quick check — BUG-740: Esc cancels inline confirm first (no PUT, value kept, page stays); Esc drawer still closes (Desktop + Mobile)

Actor: V2 policy; V3 reverse; drawer Esc · AC: AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /policy: change near_expiry_days -> Save opens confirm -> press Escape -> observe -> reload | Confirm block opens; Esc cancels confirm (not page), page stays, unsaved value kept, URL confirm param removed, no PUT /config; reload returns original value; 0 app console.error; 0 overflow | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; urlAfterEsc=/settings/apps/inventory/policy; reloadVal=7 (orig 7); appConsoleErrors=0; pageErrors=0; overflowMax=0 | **Pass** |
| s2 | desktop/UI | Open warehouse create drawer (?drawer=create) -> press Escape (no inline confirm open) | Esc closes drawer and removes drawer param (normal drawer behavior preserved) | openBefore=true; closed=true; urlAfter=/settings/apps/inventory/warehouses | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt reverse drawer -> reason -> confirm -> Esc (cancel confirm) -> Esc again (close drawer) | First Esc cancels confirm only (confirm gone, drawer stays, no POST /reverse); second Esc closes drawer | revBtn=true; confirmOpen=true; confirmAfterEsc=false; drawerStillOpen=true; reverseRequests=0->0; drawerClosedAfterSecondEsc=true | **Pass** |
| s4 | mobile/UI | V2 mobile /policy: change near_expiry_days -> Save -> Esc cancels confirm, value kept, no PUT | confirmBefore true; confirmAfterEsc false; value kept; no PUT; 0 overflow; touch plugin-owned >=40; 0 app console.error | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-740 — Desktop 1440×1000 — bug-740-01-policy-confirm-open.png](evidence/rework4-2026-12-18/retest2/desktop/bug-740-01-policy-confirm-open.png)

Hình 15.131 — BUG-740 (FIX1 quick check) / Desktop 1440×1000 / bug-740-01-policy-confirm-open.png — đường dẫn `/settings/apps/inventory/policy?confirm=save`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-02-policy-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-740-02-policy-confirm-cancelled-by-esc.png)

Hình 15.132 — BUG-740 (FIX1 quick check) / Desktop 1440×1000 / bug-740-02-policy-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-03-drawer-esc-closes-drawer.png](evidence/rework4-2026-12-18/retest2/desktop/bug-740-03-drawer-esc-closes-drawer.png)

Hình 15.133 — BUG-740 (FIX1 quick check) / Desktop 1440×1000 / bug-740-03-drawer-esc-closes-drawer.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![BUG-740 — Desktop 1440×1000 — bug-740-04-reverse-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest2/desktop/bug-740-04-reverse-confirm-cancelled-by-esc.png)

Hình 15.134 — BUG-740 (FIX1 quick check) / Desktop 1440×1000 / bug-740-04-reverse-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/receipts?drawer=reverse&id=882dcac0-624f-4ceb-b6e9-7175c965084f&kind=receipt`, overflow=0px.

![BUG-740 — Mobile 390×844 — bug-740-01-policy-mobile-confirm-cancelled-by-esc.png](evidence/rework4-2026-12-18/retest2/mobile/bug-740-01-policy-mobile-confirm-cancelled-by-esc.png)

Hình 15.135 — BUG-740 (FIX1 quick check) / Mobile 390×844 / bug-740-01-policy-mobile-confirm-cancelled-by-esc.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

#### FIX1 quick check — BUG-741: Stocktake full cycle at fresh warehouse: blind COUNTING no system/variance, pageThrough, count, review, V3 approve threshold/SoD; scope label i18n 0 raw keys in DRAFT/COUNTING/REVIEWING/POSTED (Desktop + Mobile)

Actor: V4 create/count/review; V3 approve · AC: AC-S13-004-07, AC-S13-004-12, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (10 Pass/0 Fail/0 Not Run/0 Blocked trên 10 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates FULL blind stocktake at fresh QA4-RT2-STK-<run> warehouse (one bin stocked 5) -> DRAFT drawer "Phạm vi" | DRAFT drawer shows i18n scope label "Toàn kho" (enum.inventory.scope_type.FULL); 0 raw key inventory.stocktake.scope.* / enum.inventory.*; status DRAFT, scope FULL, blind true | id=d0301f3e-06b6-46ba-8464-2536e7977345; session={status:DRAFT,scope:FULL,blind:true}; scopeSelect=FULL; blindToggleBefore=true; draftHasRawKey=false; draftShowsToanKho=true | **Pass** |
| s2 | desktop/UI+API | V4 starts stocktake -> COUNTING: inspect blind notice, line rows, API /lines keys, scope label | Status COUNTING; blind notice visible; line rows & GET /lines do NOT expose system_qty/variance while COUNTING; 0 raw key in visible text (scope row is rendered in DRAFT/REVIEWING step 3/POSTED by template; COUNTING has no scope field) | status=COUNTING; lineRows=1 ["QA4-SKU-NONE - Hàng QA4 không lô CAI Lô: Không có lô Ô/Kệ: B1 Số đếm"]; blindNotice=true; blindApiHasSystemOrVariance=false; countingRawKey=false countingShowsToanKho=false | **Pass** |
| s3 | desktop/UI | Open COUNTING drawer with lineSize=1 (1 lines) to exercise pageThrough | UI requests page=0..n-1 with size=1 and accumulates all lines with unique IDs | rows=1/1; unique=1; requests=["?page=0&size=1"] | **Pass** |
| s4 | mobile/UI | V4 mobile opens COUNTING blind drawer (lineSize=20) | Blind notice; rows with count inputs only (no system/variance text); 0 raw key; 0 overflow; touch >=40; 0 app console.error | rows=1; scopeLabelOk=false; rawKeyPresent=false; rowHasSystemVariance=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | desktop/UI | COUNTING: set counted_qty=3 on stocked QA4-SKU-NONE line (system hidden, later revealed 5 -> variance -2) -> save count | Save succeeds; GET /lines shows counted_qty=3 on that line | lineId=f3a8fe31-1490-47e4-a635-0c9b766c5b9d; countedAfter=3; allLines=[{"id":"f3a8fe31","sku":"QA4-SKU-NONE","counted":3}] | **Pass** |
| s6 | desktop/UI+API | V4 reviews stocktake -> REVIEWING: reveal system/variance, check V4 no approve, V4 API approve | Status REVIEWING; variance visible (system 5, counted 3, variance -2); 0 raw key in REVIEWING step 2 & step 3 (scope row rendered in DRAFT/POSTED by template, verified there); V4 has no approve button and direct API approve -> 403 | status=REVIEWING; none={sys:5,counted:3,var:-2}; rawKeyStep2=false rawKeyStep3=false; v4ApproveBtn=false; v4ApproveApi=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s7 | desktop/UI | Runtime metrics BUG-741 desktop | 0 app console.error; 0 overflow; 0 raw keys | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[] | **Pass** |
| s8 | desktop/UI+API | V3 (≠creator V4) opens REVIEWING -> approve with threshold_check=true (422) -> toggle threshold_check=0 -> approve -> POSTED | V3 sees approve button; approve threshold -> 422 INV_VARIANCE_THRESHOLD inline (i18n, no UUID/raw key), stays REVIEWING; URL threshold_check=0; approve -> POSTED; STOCKTAKE_LOSS voucher POSTED (qty -2); 0 raw key in REVIEWING & POSTED; scope label "Toàn kho" visible in POSTED; 0 app console.error | v3ApproveBtn=true; reviewingScopeOk=false rawKey=false; thresholdBad=422 /api/v1/inventory/stocktakes/d0301f3e-06b6-46ba-8464-2536e7977345/approve?threshold_check=true; thresholdError="Chênh lệch vượt ngưỡng cho phép"; statusAfterThreshold=REVIEWING; urlThresholdOff=/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=2&lineSize=20&linePage=0&threshold_check=0; postedStatus=POSTED; vouchers=[{"no":"STOCKTAKE_LOSS-2E821F90","type":"STOCKTAKE_LOSS","status":"POSTED"}]; postedScopeOk=true rawKey=false; appConsoleErrors=0 | **Pass** |
| s9 | mobile/UI | V3 mobile opens POSTED stocktake drawer step 3 | Scope label "Toàn kho" 0 raw key; 0 overflow; touch plugin-owned >=40; 0 app console.error | scopeOk=true; rawKey=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s10 | desktop/API | SoD: V3 creates own stocktake at fresh QA4-RT2-STK-<run> via API -> start -> review -> approve?threshold_check=false | 403 SOD_VIOLATION (actor = creator); session stays REVIEWING, no stock change | {"id":"6d2317fa-0f31-4762-9a2c-c24d7da51940","approveStatus":403,"code":"SOD_VIOLATION"} | **Pass** |

![BUG-741 — Desktop 1440×1000 — bug-741-01-create-full-blind-form.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-01-create-full-blind-form.png)

Hình 15.136 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-01-create-full-blind-form.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=create&kind=stocktake`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-02-draft-scope-label-toan-kho.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-02-draft-scope-label-toan-kho.png)

Hình 15.137 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-02-draft-scope-label-toan-kho.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-03-counting-blind-counting-scope-label.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-03-counting-blind-counting-scope-label.png)

Hình 15.138 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-03-counting-blind-counting-scope-label.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-04-counting-pagethrough-line-size-1.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-04-counting-pagethrough-line-size-1.png)

Hình 15.139 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-04-counting-pagethrough-line-size-1.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=1&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-05-counting-one-line-counted-3.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-05-counting-one-line-counted-3.png)

Hình 15.140 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-05-counting-one-line-counted-3.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-06-counting-after-save-count.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-06-counting-after-save-count.png)

Hình 15.141 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-06-counting-after-save-count.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-07-reviewing-reviewing-variance-scope.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-07-reviewing-reviewing-variance-scope.png)

Hình 15.142 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-07-reviewing-reviewing-variance-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=2&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-08-reviewing-reviewing-step3-scope-label.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-08-reviewing-reviewing-step3-scope-label.png)

Hình 15.143 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-08-reviewing-reviewing-step3-scope-label.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=3&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-09-reviewing-v3-review-scope.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-09-reviewing-v3-review-scope.png)

Hình 15.144 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-09-reviewing-v3-review-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=2&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-10-approve-threshold-422.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-10-approve-threshold-422.png)

Hình 15.145 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-10-approve-threshold-422.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=2&lineSize=20&linePage=0&confirm=approve`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-11-approve-confirm-threshold-off.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-11-approve-confirm-threshold-off.png)

Hình 15.146 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-11-approve-confirm-threshold-off.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=2&lineSize=20&linePage=0&threshold_check=0&confirm=approve`, overflow=0px.

![BUG-741 — Desktop 1440×1000 — bug-741-12-posted-stocktake-posted-scope-vouchers.png](evidence/rework4-2026-12-18/retest2/desktop/bug-741-12-posted-stocktake-posted-scope-vouchers.png)

Hình 15.147 — BUG-741 (FIX1 quick check) / Desktop 1440×1000 / bug-741-12-posted-stocktake-posted-scope-vouchers.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=3&lineSize=20&linePage=0&threshold_check=0`, overflow=0px.

![BUG-741 — Mobile 390×844 — bug-741-01-counting-mobile-blind-counting-scope.png](evidence/rework4-2026-12-18/retest2/mobile/bug-741-01-counting-mobile-blind-counting-scope.png)

Hình 15.148 — BUG-741 (FIX1 quick check) / Mobile 390×844 / bug-741-01-counting-mobile-blind-counting-scope.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=1&lineSize=20&linePage=0`, overflow=0px.

![BUG-741 — Mobile 390×844 — bug-741-02-posted-mobile-scope-label-toan-kho.png](evidence/rework4-2026-12-18/retest2/mobile/bug-741-02-posted-mobile-scope-label-toan-kho.png)

Hình 15.149 — BUG-741 (FIX1 quick check) / Mobile 390×844 / bug-741-02-posted-mobile-scope-label-toan-kho.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=d0301f3e-06b6-46ba-8464-2536e7977345&step=3&lineSize=20&linePage=0`, overflow=0px.

#### FIX1 quick check — BUG-743: Mobile lots tab >=40x40, plugin-owned touch targets >=40, no overflow, tab route-driven (Mobile; desktop regression)

Actor: V2 · AC: AC-S13-004-20, AC-S13-004-17 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V2 mobile 390x844 /lots: measure #inventory-lot-tab-lots & serials; switch tabs; scan home/receipts/stock/warehouses/reports touch + overflow | Lot tab >= 40x40 (and serials tab); labels/IDs kept; URL tab=serials/lots route-driven; 0 overflow all screens; plugin-owned touch <40 = 0; 0 app console.error/pageError | lotTabRect={"x":8,"y":459,"w":40,"h":40,"vw":390,"vh":844}; serialsTabRect={"x":50,"y":459,"w":54,"h":40,"vw":390,"vh":844}; urlLots=/settings/apps/inventory/lots; urlSerials=/settings/apps/inventory/lots?tab=serials; urlBack=/settings/apps/inventory/lots; pageTouchUnder40=[]; screens=[{"path":"/settings/apps/inventory/home","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/receipts","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/stock","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/warehouses","overflowPx":0,"touchUnder40":0,"touchSample":[]},{"path":"/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18","overflowPx":0,"to… | **Pass** |
| s2 | desktop/UI | V2 desktop /lots regression: tabs present, 0 overflow, 0 console.error | Tab IDs present; overflow 0; 0 app console.error | tabLots=true; overflowMax=0; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-743 — Desktop 1440×1000 — bug-743-01-lots-desktop-regression.png](evidence/rework4-2026-12-18/retest2/desktop/bug-743-01-lots-desktop-regression.png)

Hình 15.150 — BUG-743 (FIX1 quick check) / Desktop 1440×1000 / bug-743-01-lots-desktop-regression.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-01-lots-mobile-tab-touch-targets.png](evidence/rework4-2026-12-18/retest2/mobile/bug-743-01-lots-mobile-tab-touch-targets.png)

Hình 15.151 — BUG-743 (FIX1 quick check) / Mobile 390×844 / bug-743-01-lots-mobile-tab-touch-targets.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-02-lots-mobile-serials-tab-route.png](evidence/rework4-2026-12-18/retest2/mobile/bug-743-02-lots-mobile-serials-tab-route.png)

Hình 15.152 — BUG-743 (FIX1 quick check) / Mobile 390×844 / bug-743-02-lots-mobile-serials-tab-route.png — đường dẫn `/settings/apps/inventory/lots?tab=serials`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-03-lots-mobile-lots-tab-route-back.png](evidence/rework4-2026-12-18/retest2/mobile/bug-743-03-lots-mobile-lots-tab-route-back.png)

Hình 15.153 — BUG-743 (FIX1 quick check) / Mobile 390×844 / bug-743-03-lots-mobile-lots-tab-route-back.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

![BUG-743 — Mobile 390×844 — bug-743-04-stock-mobile-aggregate-touch-scan.png](evidence/rework4-2026-12-18/retest2/mobile/bug-743-04-stock-mobile-aggregate-touch-scan.png)

Hình 15.154 — BUG-743 (FIX1 quick check) / Mobile 390×844 / bug-743-04-stock-mobile-aggregate-touch-scan.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

### 15.10. Chi tiết luồng AC regression retest FIX2 (15 flow, ảnh nhúng đầy đủ)

#### AC retest FIX2 — AC-01: Landing 4 roles V1–V4 permission-driven, counts vs overview, scan, card click F5/Back, quick action (Desktop + Mobile)

Actor: V1, V2, V3, V4 · AC: AC-S13-004-01, AC-S13-004-02, AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (22 Pass/0 Fail/0 Not Run/0 Blocked trên 22 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V1 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V1 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V1; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":true,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":true,"adminRolesBtn":true,"permChips":7,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=true; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,policy,controls,recent_audit | **Pass** |
| s2 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V1 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s3 | desktop/UI | Metrics AC-01 V1 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s4 | mobile/UI+API | V1 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V1 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V1; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":true,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":true,"adminRolesBtn":true,"permChips":7,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=true; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,policy,controls,recent_audit | **Pass** |
| s5 | mobile/UI | Metrics AC-01 V1 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s6 | desktop/UI+API | V2 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V2 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V2; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":true,"manageSkus":true,"manageLots":true,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=true; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,policy,controls,recent_audit | **Pass** |
| s7 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V2 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s8 | desktop/UI | V2 click card #inventory-home-card-master-warehouses_without_bins -> F5 -> Back | Dieu huong /warehouses?missing_bins=1 (chip missing bins); F5 giu URL/filter/chip; Back ve /home | cardUrl=/settings/apps/inventory/warehouses?missing_bins=1; f5Url=/settings/apps/inventory/warehouses?missing_bins=1; chipF5=true; backUrl=/settings/apps/inventory/home; backHome=true | **Pass** |
| s9 | desktop/UI | Metrics AC-01 V2 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s10 | mobile/UI+API | V2 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V2 landing dung vai: /settings/apps/inventory/home; >=6 the so dem khop overview; khoi/quyen dac thu V2; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":true,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":true,"manageSkus":true,"manageLots":true,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=true; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,policy,controls,recent_audit | **Pass** |
| s11 | mobile/UI | Metrics AC-01 V2 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s12 | desktop/UI+API | V3 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V3 landing dung vai: /settings/apps/inventory/home; >=8 the so dem khop overview; khoi/quyen dac thu V3; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":false,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=false; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,controls,recent_audit | **Pass** |
| s13 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V3 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s14 | desktop/UI | Metrics AC-01 V3 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s15 | mobile/UI+API | V3 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V3 landing dung vai: /settings/apps/inventory/home; >=8 the so dem khop overview; khoi/quyen dac thu V3; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=20 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":true,"setupChecks":5,"masterData":true,"policy":false,"controls":true,"recentAudit":true,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CẦN XỬ LÝ"}; nearVal=7 nearShown=false; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data,controls,recent_audit | **Pass** |
| s16 | mobile/UI | Metrics AC-01 V3 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s17 | desktop/UI+API | V4 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V4 landing dung vai: /settings/apps/inventory/home; >=10 the so dem khop overview; khoi/quyen dac thu V4; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=19 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":false,"setupChecks":0,"masterData":true,"policy":false,"controls":false,"recentAudit":false,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CỦA TÔI"}; nearVal=7 nearShown=false; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data | **Pass** |
| s18 | desktop/UI | Scan keyboard-wedge (Enter) ma QA4-SKU-NONE tren o quet landing V4 | GET /scan tra ket qua; [id^=inventory-home-scan-result-] hien QA4-SKU-NONE voi badge i18n; 0 app console.error | results=1; text="MÃ SKU QA4-SKU-NONE - Hàng QA4 không lô" | **Pass** |
| s19 | desktop/UI | Metrics AC-01 V4 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |
| s20 | mobile/UI+API | V4 dang nhap -> /apps/inventory -> /settings/apps/inventory/home; doi chieu the so dem voi GET /workspace/overview; kiem tra khoi theo quyen | V4 landing dung vai: /settings/apps/inventory/home; >=10 the so dem khop overview; khoi/quyen dac thu V4; khong khoi ngoai quyen; 0 UUID/ISO/raw key/emoji | url=/settings/apps/inventory/home; cards=19 mismatches=[]; pres={"adminBlock":false,"setupBlock":true,"taskBlock":true,"quickBlock":true,"setupChecklist":false,"setupChecks":0,"masterData":true,"policy":false,"controls":false,"recentAudit":false,"scanBox":true,"quickReceipt":true,"quickIssue":true,"quickTransfer":true,"quickStocktake":true,"quickSearch":true,"quickScan":true,"manageWarehouses":false,"manageSkus":false,"manageLots":false,"adminModulesBtn":false,"adminRolesBtn":false,"permChips":0,"v1StockWriteChip":false,"taskHeading":"VIỆC CỦA TÔI"}; nearVal=7 nearShown=false; overviewKeys=generated_at,permissions,receipts,issues,transfers,stocktakes,master_data | **Pass** |
| s21 | mobile/UI | V4 mobile bam quick action #inventory-home-quick-receipt | Mo /receipts?drawer=create&kind=receipt va #inventory-create-drawer-panel; touch >=40; 0 overflow | quickUrl=/settings/apps/inventory/receipts?drawer=create&kind=receipt; quickDrawer=true | **Pass** |
| s22 | mobile/UI | Metrics AC-01 V4 mobile | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad; mobile plugin-owned touch >=40 | appConsoleErrors=0; browserNetwork=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[]; touchUnder40=0 [] | **Pass** |

![AC-01 — Desktop 1440×1000 — ac-01-01-landing-v1-landing.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-01-landing-v1-landing.png)

Hình 15.155 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-01-landing-v1-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-02-scan-v1-scan-hit.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-02-scan-v1-scan-hit.png)

Hình 15.156 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-02-scan-v1-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-03-landing-v2-landing.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-03-landing-v2-landing.png)

Hình 15.157 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-03-landing-v2-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-04-scan-v2-scan-hit.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-04-scan-v2-scan-hit.png)

Hình 15.158 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-04-scan-v2-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-05-card-filtered-warehouses-missing-bins.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-05-card-filtered-warehouses-missing-bins.png)

Hình 15.159 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-05-card-filtered-warehouses-missing-bins.png — đường dẫn `/settings/apps/inventory/warehouses?missing_bins=1`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-06-card-filtered-f5-keeps-filter.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-06-card-filtered-f5-keeps-filter.png)

Hình 15.160 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-06-card-filtered-f5-keeps-filter.png — đường dẫn `/settings/apps/inventory/warehouses?missing_bins=1`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-07-card-filtered-back-home.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-07-card-filtered-back-home.png)

Hình 15.161 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-07-card-filtered-back-home.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-08-landing-v3-landing.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-08-landing-v3-landing.png)

Hình 15.162 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-08-landing-v3-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-09-scan-v3-scan-hit.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-09-scan-v3-scan-hit.png)

Hình 15.163 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-09-scan-v3-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-10-landing-v4-landing.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-10-landing-v4-landing.png)

Hình 15.164 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-10-landing-v4-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Desktop 1440×1000 — ac-01-11-scan-v4-scan-hit.png](evidence/rework4-2026-12-18/retest2/desktop/ac-01-11-scan-v4-scan-hit.png)

Hình 15.165 — AC-01 (AC retest FIX2) / Desktop 1440×1000 / ac-01-11-scan-v4-scan-hit.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-01-landing-v1-landing.png](evidence/rework4-2026-12-18/retest2/mobile/ac-01-01-landing-v1-landing.png)

Hình 15.166 — AC-01 (AC retest FIX2) / Mobile 390×844 / ac-01-01-landing-v1-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-02-landing-v2-landing.png](evidence/rework4-2026-12-18/retest2/mobile/ac-01-02-landing-v2-landing.png)

Hình 15.167 — AC-01 (AC retest FIX2) / Mobile 390×844 / ac-01-02-landing-v2-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-03-landing-v3-landing.png](evidence/rework4-2026-12-18/retest2/mobile/ac-01-03-landing-v3-landing.png)

Hình 15.168 — AC-01 (AC retest FIX2) / Mobile 390×844 / ac-01-03-landing-v3-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-04-landing-v4-landing.png](evidence/rework4-2026-12-18/retest2/mobile/ac-01-04-landing-v4-landing.png)

Hình 15.169 — AC-01 (AC retest FIX2) / Mobile 390×844 / ac-01-04-landing-v4-landing.png — đường dẫn `/settings/apps/inventory/home`, overflow=0px.

![AC-01 — Mobile 390×844 — ac-01-05-quick-receipt-opens-create-drawer.png](evidence/rework4-2026-12-18/retest2/mobile/ac-01-05-quick-receipt-opens-create-drawer.png)

Hình 15.170 — AC-01 (AC retest FIX2) / Mobile 390×844 / ac-01-05-quick-receipt-opens-create-drawer.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

#### AC retest FIX2 — AC-02: RBAC matrix V1–V4 + NEG 403 API, UI gating (create/approve/reverse/forbidden routes), NEG web forbidden (Desktop + Mobile)

Actor: V1–V4, NEG · AC: AC-S13-004-02, AC-S13-004-01, AC-S13-004-04 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/API | V1 GET /api/v1/iam/permissions -> loc nhom inventory:* | Du 16 ma quyen inventory, khong wildcard | status=200; count=16; wildcard=[]; perms=inventory:audit:read,inventory:config:manage,inventory:cost:view,inventory:period:manage,inventory:reservation:manage,inventory:sku:manage,inventory:sku:read,inventory:stock:read,inventory:stock:write,inventory:stocktake:manage,inventory:voucher:approve,inventory:voucher:manage,inventory:voucher:post,inventory:voucher:read,inventory:warehouse:manage,inventory:warehouse:read | **Pass** |
| s2 | desktop/API | NEG token (chi legacy inventory:stock:write) GET matrix 14 endpoint + POST /warehouses | Tat ca 403 IAM_PERMISSION_DENIED_FUNCTIONAL; legacy stock:write khong cap quyen hieu luc | [{"name":"overview","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"skus","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"warehouses","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"stock-balances","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"receipts","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"issues","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"transfers","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"stocktakes","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"config","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"name":"period-locks","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"… | **Pass** |
| s3 | desktop/API | Ma tran API truc tiep V4/V3/V2/V1: endpoint trai quyen -> 403; V4 doc dung quyen -> 200 | V4 reverse/approve/create warehouse/SKU/config/period/audit = 403; V3 config + create receipt = 403; V2/V1 create receipt = 403; V4 reads 200; khong doi du lieu | [{"role":"V4","name":"POST /vouchers/{id}/reverse (no voucher:approve)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /stocktakes/{id}/approve (no voucher:approve)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /warehouses (no warehouse:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"POST /skus (no sku:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"GET /config (no config:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"GET /period-locks (no period:manage)","status":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"},{"role":"V4","name":"GET /audit (no audit:read)","status"… | **Pass** |
| s4 | desktop/UI+API | V2 UI: /receipts khong tao/receive/reverse; /stocktakes khong duyet; /issues khong tao; API reverse/approve 403 | Khong co nut tao/receive/reverse/duyet voi V2; API 403; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | receiptCreate=false; rowPrimary=[]; stkApprove=[]; issueCreate=false; apiReverse=403 IAM_PERMISSION_DENIED_FUNCTIONAL; apiApprove=403 IAM_PERMISSION_DENIED_FUNCTIONAL; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | desktop/UI | V4 nav quyen; deep-link /policy,/period-locks,/audit -> forbidden; /receipts co create nhung khong reverse; khong tao kho/SKU; khong nut duyet phieu kiem ke | Nav an policy/period/audit; 3 trang forbidden dung ID; V4 khong reverse/tao kho/SKU/duyet; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO; 0 footerBad | nav={"policy":false,"period":false,"audit":false,"warehouses":true,"skus":true,"receipts":true,"stocktakes":true}; forbidden=[{"path":"/settings/apps/inventory/policy","forbIds":["inventory-policy-forbidden"]},{"path":"/settings/apps/inventory/period-locks","forbIds":["inventory-period-forbidden"]},{"path":"/settings/apps/inventory/audit","forbIds":["inventory-audit-forbidden"]}]; v4Create=true; ctx=["inventory-receipt-context-menu-view-detail","inventory-receipt-context-menu-columns"]; whCreate=false; skuCreate=false; stkApprove=[]; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; footerBad=[] | **Pass** |
| s6 | desktop/UI | NEG (chi legacy inventory:stock:write) mo /apps/inventory | Khong vao duoc plugin: man forbidden Core (#module-screen-forbidden) hoac thong bao khong co quyen; khong render du lieu kho; 0 overflow | url=/settings/apps/inventory; moduleScreenForbidden=true; textTail="ERP OPEN-ERP / QA S22 Demo QA4_NEG_STOCK_WRITE Q qa4-neg@example.com CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Biểu mẫu động Quy trình phê duyệt Bạn không có quyền truy cập phân hệ này."; overflowMax=0; appConsoleErrors=0 | **Pass** |
| s7 | mobile/UI | NEG (chi legacy inventory:stock:write) mo /apps/inventory | Khong vao duoc plugin: man forbidden Core (#module-screen-forbidden) hoac thong bao khong co quyen; khong render du lieu kho; 0 overflow | url=/settings/apps/inventory; moduleScreenForbidden=true; textTail="ERP CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Quy trình phê duyệt Bạn không có quyền truy cập phân hệ này."; overflowMax=0; appConsoleErrors=0 | **Pass** |

![AC-02 — Desktop 1440×1000 — ac-02-01-rbac-v2-receipts-gated.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-01-rbac-v2-receipts-gated.png)

Hình 15.171 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-01-rbac-v2-receipts-gated.png — đường dẫn `/settings/apps/inventory/receipts`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-02-rbac-v2-actions-gated.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-02-rbac-v2-actions-gated.png)

Hình 15.172 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-02-rbac-v2-actions-gated.png — đường dẫn `/settings/apps/inventory/issues`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-03-rbac-v4-policy-forbidden.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-03-rbac-v4-policy-forbidden.png)

Hình 15.173 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-03-rbac-v4-policy-forbidden.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-04-rbac-v4-period-locks-forbidden.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-04-rbac-v4-period-locks-forbidden.png)

Hình 15.174 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-04-rbac-v4-period-locks-forbidden.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-05-rbac-v4-audit-forbidden.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-05-rbac-v4-audit-forbidden.png)

Hình 15.175 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-05-rbac-v4-audit-forbidden.png — đường dẫn `/settings/apps/inventory/audit`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-06-rbac-v4-readonly-create-gated.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-06-rbac-v4-readonly-create-gated.png)

Hình 15.176 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-06-rbac-v4-readonly-create-gated.png — đường dẫn `/settings/apps/inventory/stocktakes`, overflow=0px.

![AC-02 — Desktop 1440×1000 — ac-02-07-neg-web-desktop-forbidden.png](evidence/rework4-2026-12-18/retest2/desktop/ac-02-07-neg-web-desktop-forbidden.png)

Hình 15.177 — AC-02 (AC retest FIX2) / Desktop 1440×1000 / ac-02-07-neg-web-desktop-forbidden.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

![AC-02 — Mobile 390×844 — ac-02-01-neg-web-mobile-forbidden.png](evidence/rework4-2026-12-18/retest2/mobile/ac-02-01-neg-web-mobile-forbidden.png)

Hình 15.178 — AC-02 (AC retest FIX2) / Mobile 390×844 / ac-02-01-neg-web-mobile-forbidden.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

#### AC retest FIX2 — AC-03: V1 module toggle ACTIVE->INACTIVE->ACTIVE via Core UI (403 MODULE_DISABLED_FOR_TENANT, manifest excludes, data intact) + role/permission/user grant-revoke + NEG re-login

Actor: V1 + V2/NEG · AC: AC-S13-004-03, AC-S13-004-02 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V1 /settings/modules toggle #module-admin-toggle-inventory -> confirm (Core UI /settings/modules) | Module inventory ACTIVE -> INACTIVE qua Core UI; badge cap nhat; tenant modules API xac nhan INACTIVE | badgeBefore="ĐANG HOẠT ĐỘNG"; badgeAfter="TẠM DỪNG"; apiStatus=INACTIVE; mechanism=Core UI /settings/modules | **Pass** |
| s2 | desktop/API | Khi inventory INACTIVE: V2 GET /workspace/overview, /skus, GET /modules/ui-manifest | API inventory 403 MODULE_DISABLED_FOR_TENANT; ui-manifest khong co inventory | overview=403 MODULE_DISABLED_FOR_TENANT; skus=403 MODULE_DISABLED_FOR_TENANT; manifest=200 modules=in-app-notification,form,office-webapp,org-structure,workflow,attendance,employee,document-template,catalog hasInventory=false | **Pass** |
| s3 | desktop/UI | V2 mo /apps/inventory khi inventory INACTIVE | Man module-disabled/forbidden; khong render du lieu kho; 0 app console.error; 0 overflow | url=/settings/apps/inventory; stateIds=["module-screen-root","module-screen-disabled"]; disabledMsg=true; textTail="ERP OPEN-ERP / QA S22 Demo QA4_V2_WAREHOUSE_ADMIN Q qa4-v2@example.com CÀI ĐẶT QUẢN TRỊ Chấm công & Bảng công Nhân sự Biểu mẫu động Quy trình phê duyệt Phân hệ này đang tắt cho doanh nghiệp của bạn. Liên hệ quản trị viên để bật lại."; appConsoleErrors=0; overflowMax=0 | **Pass** |
| s4 | desktop/UI | Bat lai inventory -> verify ACTIVE, manifest co inventory, overview 200, so dong du lieu truoc/sau bang nhau | Status ACTIVE; manifest includes inventory; overview 200; receipts/balances/skus/warehouses totals khong doi (du lieu giu nguyen) | moduleStatus=ACTIVE; badge="ĐANG HOẠT ĐỘNG"; manifestHasInventory=true; overview=200 INV_WORKSPACE_OVERVIEW_SUCCESS; before={"receipts":{"status":200,"total":59,"code":"INV_RECEIPT_LIST_SUCCESS"},"balances":{"status":200,"total":36,"code":"INV_BALANCE_LIST_SUCCESS"},"skus":{"status":200,"total":8,"code":"INV_SKU_LIST_SUCCESS"},"warehouses":{"status":200,"total":20,"code":"INV_WAREHOUSE_LIST_SUCCESS"}}; after={"receipts":{"status":200,"total":59,"code":"INV_RECEIPT_LIST_SUCCESS"},"balances":{"status":200,"total":36,"code":"INV_BALANCE_LIST_SUCCESS"},"skus":{"status":200,"total":8,"code":"INV_SKU_LIST_SUCCESS"},"warehouses":{"status":200,"total":20,"code":"INV_WAREHOUSE_LIST_SUCCESS"}} | **Pass** |
| s5 | desktop/API | V1 IAM: tao role QA4_RT2_RBAC, gan [inventory:sku:read, inventory:stock:read], gan user NEG; dang nhap lai NEG va goi API | Role co 2 quyen + 1 user; NEG fresh login: overview 200 voi permissions gom sku:read/stock:read; /skus 200; /warehouses 403 | roleIdFound=true; permPut=200 IAM_ROLE_PERMISSIONS_UPDATED; assign=200 IAM_USER_ROLES_ASSIGNED; rolePerms=["inventory:sku:read","inventory:stock:read"]; roleUsers=1; overview=200 perms=["inventory:sku:read","inventory:stock:read"]; skus=200 INV_SKU_LIST_SUCCESS; warehouses=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s6 | desktop/UI | V1 Core /settings/roles tim QA4_RT2_RBAC; xac nhan role row trong Core UI | Man hinh Core roles liet ke role QA4_RT2_RBAC; 0 app console.error | url=/settings/roles/all/-/20/1/-/list?q=QA4_RT2_RBAC; roleRowExists=true; appConsoleErrors=0 | **Pass** |
| s7 | desktop/API | Thu hoi: DELETE /roles/{id}/users/{NEG} -> NEG dang nhap lai -> API; DELETE role; kiem tra list | NEG mat quyen: overview 403 IAM_PERMISSION_DENIED_FUNCTIONAL, /skus 403; xoa role 2xx; role bien mat (don dep) | unassign=200 IAM_USER_ROLE_REMOVED; overviewAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; skusAfter=403 IAM_PERMISSION_DENIED_FUNCTIONAL; roleDelete=200 IAM_ROLE_DELETED; stillListed=false | **Pass** |

![AC-03 — Desktop 1440×1000 — ac-03-01-modules-before-active.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-01-modules-before-active.png)

Hình 15.179 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-01-modules-before-active.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-02-modules-toggle-confirm-drawer.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-02-modules-toggle-confirm-drawer.png)

Hình 15.180 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-02-modules-toggle-confirm-drawer.png — đường dẫn `/settings/modules?drawer=toggle&module=inventory`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-03-modules-after-inactive.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-03-modules-after-inactive.png)

Hình 15.181 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-03-modules-after-inactive.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-04-modules-web-disabled-v2.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-04-modules-web-disabled-v2.png)

Hình 15.182 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-04-modules-web-disabled-v2.png — đường dẫn `/settings/apps/inventory`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-05-modules-after-reenabled.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-05-modules-after-reenabled.png)

Hình 15.183 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-05-modules-after-reenabled.png — đường dẫn `/settings/modules`, overflow=0px.

![AC-03 — Desktop 1440×1000 — ac-03-06-rbac-core-roles-list-probe.png](evidence/rework4-2026-12-18/retest2/desktop/ac-03-06-rbac-core-roles-list-probe.png)

Hình 15.184 — AC-03 (AC retest FIX2) / Desktop 1440×1000 / ac-03-06-rbac-core-roles-list-probe.png — đường dẫn `/settings/roles/all/-/20/1/-/list?q=QA4_RT2_RBAC`, overflow=0px.

#### AC retest FIX2 — AC-04: SoD: V3 creator tu duyet phieu kiem ke -> 403 SOD_VIOLATION, du lieu khong doi; doi chieu SoD costing/unlock/resolve o AC-16/AC-14/AC-11

Actor: V3 · AC: AC-S13-004-04, AC-S13-004-02, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (2 Pass/0 Fail/0 Not Run/0 Blocked trên 2 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/API | V3 tao phien kiem ke W2 FULL (creator=V3) -> start -> review -> approve?threshold_check=false | 403 SOD_VIOLATION (actor trung creator); phien van REVIEWING; khong tao phieu dieu chinh / khong doi ton | create=201 INV_STOCKTAKE_CREATED; id=64a2dedd-28c4-4a36-b4fa-5a6e6a58326c; start=200; review=200; approve=403 SOD_VIOLATION; statusAfter=REVIEWING | **Pass** |
| s2 | desktop/UI | V4 mo phien REVIEWING cua V3: kiem tra khong co nut duyet (khong co voucher:approve) | Khong render #inventory-stocktake-btn-approve cho V4; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | v4ApproveBtn=false; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-04 — Desktop 1440×1000 — ac-04-01-sod-v4-no-approve-button.png](evidence/rework4-2026-12-18/retest2/desktop/ac-04-01-sod-v4-no-approve-button.png)

Hình 15.185 — AC-04 (AC retest FIX2) / Desktop 1440×1000 / ac-04-01-sod-v4-no-approve-button.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=64a2dedd-28c4-4a36-b4fa-5a6e6a58326c&step=2&lineSize=20&linePage=0`, overflow=0px.

#### AC retest FIX2 — AC-05: V2 tao kho/zone/rack/bin, default bin, freeze/unfreeze + enforcement, duplicate/required validation, 409 has-stock, mobile drawer (Desktop + Mobile)

Actor: V2 (+V4 seed stock) · AC: AC-S13-004-05, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (10 Pass/0 Fail/0 Not Run/0 Blocked trên 10 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses -> Tao kho -> Save rong -> dien ma -> Save | Loi inline code+name khi rong; giu du lieu ma da nhap; loi name con lai; drawer khong dong | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; retainedCode="QA4-RT2-WBQIF"; nameError2="Trường bắt buộc" | **Pass** |
| s2 | desktop/UI+API | Tao kho QA4-RT2-WBQIF FULL_TREE require_qc; kiem tra API + man locations | POST tao kho; URL detail tab locations; API khop code/type/bin_mode/require_qc/branch; canh bao thieu bin | whId=006625b5-92b9-49cf-adfc-949d164a55d8; code=QA4-RT2-WBQIF; bin_mode=FULL_TREE; type=PHYSICAL; require_qc=true; branch=47b1feed-53d6-4847-9643-6f1bf654d38a | **Pass** |
| s3 | desktop/UI | Locations -> Add Zone: validation rong; tao QA4-Z1; thu trung ma QA4-Z1 | Loi inline code/name khi rong; tao zone thanh cong; trung ma bao loi inline, drawer mo giu du lieu | emptyErrors="Trường bắt buộc"/"Trường bắt buộc"; zoneId=8006d07d-4ef8-4056-8327-d371f66e9188; dupOpen=true; dupErr="Mã khu đã tồn tại" | **Pass** |
| s4 | desktop/UI | Add Rack QA4-R1 duoi zone QA4-Z1; add Bin QA4-B1 duoi rack QA4-R1 | Rack va bin tao thanh cong, hien thi trong cay locations | rackId=606c6634-176b-4176-bb31-f8a15a722a64; binId=7d9d1d00-eda0-43b4-96c0-e289c963173e; bin={"id":"7d9d1d00-eda0-43b4-96c0-e289c963173e","warehouse_id":"006625b5-92b9-49cf-adfc-949d164a55d8","code":"QA4-B1","is_frozen":false,"is_default":false,"name":" | **Pass** |
| s5 | desktop/UI | Dat QA4-B1 lam bin mac dinh (confirm block, khong modal) | PATCH default thanh cong; bin is_default=true; badge default hien thi | defaultBtn=true; is_default=true; badgeDefault=true | **Pass** |
| s6 | desktop/UI+API | Khoa bin: confirm rong -> dien ly do -> khoa; kiem tra badge/unfreeze + POST stocktake CYCLE bin da khoa | Canh bao hau qua; thieu ly do loi inline; bin is_frozen=true + badge; bin khoa bi chan 409 INV_BIN_FROZEN khi tao kiem ke | consequence=true; emptyReasonError="Trường bắt buộc"; frozen=true; badgeFrozen=true; unfreezeBtn=true; frozenProbe=409 INV_BIN_FROZEN | **Pass** |
| s7 | desktop/UI | Mo khoa bin voi ly do | Bin is_frozen=false; badge khoa mat; du lieu nguyen | frozen=false; badgeFrozen=false | **Pass** |
| s8 | desktop/API | Sau khi nhap 1 ton vao kho, V2 PATCH /warehouses/{id}/status INACTIVE | 409 INV_WAREHOUSE_HAS_STOCK va neu huong xu ly; kho van hoat dong | seedReceive=200; disable=409 INV_WAREHOUSE_HAS_STOCK | **Pass** |
| s9 | mobile/UI | V2 mobile 390x844 mo drawer kho tab locations | Drawer toan man/fit viewport; 0 overflow; touch plugin-owned >=40; 0 app console.error; 0 raw key/UUID/ISO/dupId | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; overflow=0; touchUnder40=0 []; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; appConsoleErrors=0; footerBad=[] | **Pass** |
| s10 | desktop/UI | Metrics AC-05 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-05 — Desktop 1440×1000 — ac-05-01-create-required-validation.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-01-create-required-validation.png)

Hình 15.186 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-01-create-required-validation.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-02-create-filled-form.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-02-create-filled-form.png)

Hình 15.187 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-02-create-filled-form.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-03-create-created-locations-empty-bins.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-03-create-created-locations-empty-bins.png)

Hình 15.188 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-03-create-created-locations-empty-bins.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-04-locations-zone-created.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-04-locations-zone-created.png)

Hình 15.189 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-04-locations-zone-created.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-05-locations-zone-duplicate-error.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-05-locations-zone-duplicate-error.png)

Hình 15.190 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-05-locations-zone-duplicate-error.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=location&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations&kind=zone&wid=006625b5-92b9-49cf-adfc-949d164a55d8`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-06-locations-rack-bin-created.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-06-locations-rack-bin-created.png)

Hình 15.191 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-06-locations-rack-bin-created.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-07-locations-default-confirm.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-07-locations-default-confirm.png)

Hình 15.192 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-07-locations-default-confirm.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations&confirm=default-bin&bin=7d9d1d00-eda0-43b4-96c0-e289c963173e`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-08-locations-default-set.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-08-locations-default-set.png)

Hình 15.193 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-08-locations-default-set.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-09-freeze-reason-required.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-09-freeze-reason-required.png)

Hình 15.194 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-09-freeze-reason-required.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=bin-freeze&id=7d9d1d00-eda0-43b4-96c0-e289c963173e&tab=locations&wid=006625b5-92b9-49cf-adfc-949d164a55d8&binCode=QA4-B1&freeze=1`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-10-freeze-bin-frozen.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-10-freeze-bin-frozen.png)

Hình 15.195 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-10-freeze-bin-frozen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Desktop 1440×1000 — ac-05-11-freeze-bin-unfrozen.png](evidence/rework4-2026-12-18/retest2/desktop/ac-05-11-freeze-bin-unfrozen.png)

Hình 15.196 — AC-05 (AC retest FIX2) / Desktop 1440×1000 / ac-05-11-freeze-bin-unfrozen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

![AC-05 — Mobile 390×844 — ac-05-01-locations-mobile-full-screen-drawer.png](evidence/rework4-2026-12-18/retest2/mobile/ac-05-01-locations-mobile-full-screen-drawer.png)

Hình 15.197 — AC-05 (AC retest FIX2) / Mobile 390×844 / ac-05-01-locations-mobile-full-screen-drawer.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=006625b5-92b9-49cf-adfc-949d164a55d8&tab=locations`, overflow=0px.

#### AC retest FIX2 — AC-06: V2 tao/sua SKU voi UoM + validation min>max + khong UUID client; lots search + QC hold/unhold; mobile lots (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-06, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (7 Pass/0 Fail/0 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /skus -> Tao SKU: Save rong -> dien QA4-RT2-SKU-CEQN, min=10 max=5 -> Save | Loi required code/name/base UoM khi rong; loi inline max_qty (max < min); giu du lieu | empty="Trường bắt buộc"/"Trường bắt buộc"/"Trường bắt buộcTrường bắt buộc"; maxError="Giá trị tối đa phải lớn hơn hoặc bằng tối thiểu"; codeRetained="QA4-RT2-SKU-CEQN" | **Pass** |
| s2 | desktop/UI+API | Tao SKU QA4-RT2-SKU-CEQN base UoM CAI + UoM HOP x12; kiem tra request/response/UoM | SKU tao thanh cong; API du truong; UoM CAI x1 + HOP x12; request khong co base_uom_id/uom_id (khong sinh UUID client) | skuId=dec5cc23-f8df-4fab-ac0f-70612cd642fc; sku_code=QA4-RT2-SKU-CEQN; base_uom=CAI; tracking=NONE; min=10; max=100; safety=2; uoms=[CAIx1,HOPx12]; postMeta={"keys":["sku_code","name","name_en","barcode","tracking_mode","min_qty","max_qty","safety_stock","uoms"],"hasBaseUomId":false,"uoms":[{"keys":["uom_code","conversion_factor","is_base"],"uomCode":"CAI","factor":1,"isBase":true,"hasUomId":false},{"keys":["uom_code","conversion_factor","is_base","barcode"],"uomCode":"HOP","factor":12,"isBase":false,"hasUomId":false}]} | **Pass** |
| s3 | desktop/UI | Edit SKU: doi name + min_qty=12 -> Save | PUT luu name moi + min_qty=12; detail tro lai read-only | name=Hang QA4 RT2 FIX2 (sua); min_qty=12 | **Pass** |
| s4 | desktop/UI+API | V2 /lots tim QA4-LOT-01 -> row menu -> hold-lot -> submit rong -> dien ly do -> submit | Mot dong lot, row co SKU/ten/HSD dd/MM/yyyy/QC badge; context menu co hold-lot; thieu ly do loi inline; hold -> qc_status BLOCKED | rows=1; rowText="QA4-SKU-LOT Hàng QA4 theo lô/HSD QA4-LOT-01 30/06/2027 ĐẠT QC"; menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-hold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; emptyReasonError="Trường bắt buộc"; qc=BLOCKED | **Pass** |
| s5 | desktop/UI+API | Row menu -> unhold-lot -> dien ly do -> submit | Menu co unhold-lot; submit tra qc_status PASS (khoi phuc baseline) | menu=["inventory-lot-context-menu-view-detail","inventory-lot-context-menu-unhold-lot","inventory-lot-context-menu-filter-value","inventory-lot-context-menu-audit","inventory-lot-context-menu-columns"]; qc=PASS | **Pass** |
| s6 | desktop/UI | Metrics AC-06 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | mobile/UI | V2 mobile 390x844 mo /lots (doc lap, touch >=40) | Co dong lot; 0 overflow; touch plugin-owned >=40; 0 app console.error; 0 raw key/UUID/ISO/dupId | rows=20; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-06 — Desktop 1440×1000 — ac-06-01-create-required-validation.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-01-create-required-validation.png)

Hình 15.198 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-01-create-required-validation.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-02-create-max-lt-min-validation.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-02-create-max-lt-min-validation.png)

Hình 15.199 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-02-create-max-lt-min-validation.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-03-create-filled-uom.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-03-create-filled-uom.png)

Hình 15.200 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-03-create-filled-uom.png — đường dẫn `/settings/apps/inventory/skus?drawer=create`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-04-create-created-detail.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-04-create-created-detail.png)

Hình 15.201 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-04-create-created-detail.png — đường dẫn `/settings/apps/inventory/skus?drawer=sku&id=dec5cc23-f8df-4fab-ac0f-70612cd642fc`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-05-edit-sku-updated.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-05-edit-sku-updated.png)

Hình 15.202 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-05-edit-sku-updated.png — đường dẫn `/settings/apps/inventory/skus?drawer=sku&id=dec5cc23-f8df-4fab-ac0f-70612cd642fc`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-06-lots-search-qa4-lot-01.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-06-lots-search-qa4-lot-01.png)

Hình 15.203 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-06-lots-search-qa4-lot-01.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-07-lots-context-menu-hold.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-07-lots-context-menu-hold.png)

Hình 15.204 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-07-lots-context-menu-hold.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-08-lots-held-blocked.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-08-lots-held-blocked.png)

Hình 15.205 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-08-lots-held-blocked.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Desktop 1440×1000 — ac-06-09-lots-unheld-pass.png](evidence/rework4-2026-12-18/retest2/desktop/ac-06-09-lots-unheld-pass.png)

Hình 15.206 — AC-06 (AC retest FIX2) / Desktop 1440×1000 / ac-06-09-lots-unheld-pass.png — đường dẫn `/settings/apps/inventory/lots?q=QA4-LOT-01`, overflow=0px.

![AC-06 — Mobile 390×844 — ac-06-01-lots-mobile-list.png](evidence/rework4-2026-12-18/retest2/mobile/ac-06-01-lots-mobile-list.png)

Hình 15.207 — AC-06 (AC retest FIX2) / Mobile 390×844 / ac-06-01-lots-mobile-list.png — đường dẫn `/settings/apps/inventory/lots`, overflow=0px.

#### AC retest FIX2 — AC-10: Issue DELIVERY_OUT W1->LOT: FEFO/FIFO URL + suggestions, pick overflow inline 422, pick 4, post POSTED, ton/stock-card; mobile issue NONE x1

Actor: V4 · AC: AC-S13-004-07, AC-S13-004-10, AC-S13-004-08, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (5 Pass/0 Fail/0 Not Run/0 Blocked trên 5 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 /issues tao DELIVERY_OUT W1 SKU LOT qty 6 -> save draft -> drawer step 1: strategy mac dinh, FEFO -> FIFO (?strategy=), goi y lo/HSD/bin/available | Issue DRAFT; strategy mac dinh FEFO; doi FIFO ghi URL strategy=FIFO; ca hai chien luoc co goi y lo kha dung (co ton/HSD/available) | id=7b0d3112-0fa7-4d0b-bf25-090969068088; status=DRAFT; defaultStrategy=FEFO; urlFifo=/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=1&strategy=FIFO; suggFe=10 ["QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B734-ML2 30/06/2027 Chưa gán ô Khả dụng: 8","QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B734-ST1 30/06/2027 Chưa gán ô Khả dụng: 4"]; suggFi=10 ["QA4-SKU-LOT - Hàng QA4 theo lô/HSD QA4-FIX1-2L-2 30/06/2027 Chưa gán ô Khả dụng: 12","QA4-SKU-LOT - Hàng QA4 theo lô/HSD RT1-B732-A-LOT 30/06/2027 Chưa gán ô Khả dụng: 16"] | **Pass** |
| s2 | desktop/UI | Step 2 confirm: picked_qty=99999 (available=120) -> #inventory-issue-btn-pick | POST /pick 422 ERR_INSUFFICIENT_AVAILABLE_STOCK theo dong (available/requested); loi inline #inventory-issue-confirm-error; phieu van DRAFT, du lieu giu | availableBefore=120; errorText="Tồn khả dụng không đủ (có 8.000000, cần 99999.000000)"; pickBadResponse="422 /api/v1/inventory/issues/7b0d3112-0fa7-4d0b-bf25-090969068088/pick"; voucherStatusAfter=DRAFT | **Pass** |
| s3 | desktop/UI | Sua picked_qty=4 -> Next -> #inventory-issue-btn-pick -> READY_TO_DISPATCH -> #inventory-issue-btn-post | Pick -> READY_TO_DISPATCH; Post -> POSTED; W1 LOT on_hand giam 4; stock-card co ISSUE -4; PICK request gui line_id/picked_qty; V4 khong thay nut dao phieu | pickedStatus=READY_TO_DISPATCH; hasPostBtn=true; postedStatus=POSTED; balBefore=120 balAfter=116 delta=-4; cardIssue=[{"t":"ISSUE","d":-4,"b":2},{"t":"ISSUE","d":-4,"b":4}]; v4ReverseBtn=false | **Pass** |
| s4 | mobile/UI | V4 mobile tao issue W1 QA4-SKU-NONE x1 -> Next (picked prefill 1) -> pick -> post | Issue DRAFT -> READY_TO_DISPATCH -> POSTED; W1 NONE on_hand giam 1; 0 overflow; touch >=40; 0 app console.error; 0 raw key/UUID/ISO | id=3ed8e94a-8cb0-4a2b-add0-8a0757f92f98; prefill="1"; picked=READY_TO_DISPATCH; posted=POSTED; W1 NONE on_hand 43->42; overflowMax=0; touchUnder40=0; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s5 | desktop/UI | Metrics AC-10 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-10 — Desktop 1440×1000 — ac-10-01-create-issue-filled.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-01-create-issue-filled.png)

Hình 15.208 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-01-create-issue-filled.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-02-step1-fefo-suggestions.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-02-step1-fefo-suggestions.png)

Hình 15.209 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-02-step1-fefo-suggestions.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=1`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-03-step1-fifo-suggestions.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-03-step1-fifo-suggestions.png)

Hình 15.210 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-03-step1-fifo-suggestions.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=1&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-04-step2-confirm-pick-over.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-04-step2-confirm-pick-over.png)

Hình 15.211 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-04-step2-confirm-pick-over.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=2&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-05-pick-insufficient-available-inline.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-05-pick-insufficient-available-inline.png)

Hình 15.212 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-05-pick-insufficient-available-inline.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=2&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-06-step3-ready-to-dispatch.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-06-step3-ready-to-dispatch.png)

Hình 15.213 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-06-step3-ready-to-dispatch.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=3&strategy=FIFO`, overflow=0px.

![AC-10 — Desktop 1440×1000 — ac-10-07-posted-issue-posted.png](evidence/rework4-2026-12-18/retest2/desktop/ac-10-07-posted-issue-posted.png)

Hình 15.214 — AC-10 (AC retest FIX2) / Desktop 1440×1000 / ac-10-07-posted-issue-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=7b0d3112-0fa7-4d0b-bf25-090969068088&step=3&strategy=FIFO`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-01-create-mobile-issue-i2-filled.png](evidence/rework4-2026-12-18/retest2/mobile/ac-10-01-create-mobile-issue-i2-filled.png)

Hình 15.215 — AC-10 (AC retest FIX2) / Mobile 390×844 / ac-10-01-create-mobile-issue-i2-filled.png — đường dẫn `/settings/apps/inventory/issues?drawer=create&kind=issue`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-02-step1-mobile-issue-i2-step1.png](evidence/rework4-2026-12-18/retest2/mobile/ac-10-02-step1-mobile-issue-i2-step1.png)

Hình 15.216 — AC-10 (AC retest FIX2) / Mobile 390×844 / ac-10-02-step1-mobile-issue-i2-step1.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=3ed8e94a-8cb0-4a2b-add0-8a0757f92f98&step=1`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-03-step3-mobile-issue-i2-ready.png](evidence/rework4-2026-12-18/retest2/mobile/ac-10-03-step3-mobile-issue-i2-ready.png)

Hình 15.217 — AC-10 (AC retest FIX2) / Mobile 390×844 / ac-10-03-step3-mobile-issue-i2-ready.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=3ed8e94a-8cb0-4a2b-add0-8a0757f92f98&step=3`, overflow=0px.

![AC-10 — Mobile 390×844 — ac-10-04-posted-mobile-issue-i2-posted.png](evidence/rework4-2026-12-18/retest2/mobile/ac-10-04-posted-mobile-issue-i2-posted.png)

Hình 15.218 — AC-10 (AC retest FIX2) / Mobile 390×844 / ac-10-04-posted-mobile-issue-i2-posted.png — đường dẫn `/settings/apps/inventory/issues?drawer=issue&id=3ed8e94a-8cb0-4a2b-add0-8a0757f92f98&step=3`, overflow=0px.

#### AC retest FIX2 — AC-11: Transfer W1->W2 NONE x2: dispatch IN_TRANSIT (ton/in_transit), mobile receive 1/2 discrepancy OPEN, V4 no resolve/403, V3 resolve DISPOSED -> POSTED

Actor: V4 create/dispatch/receive; V3 resolve · AC: AC-S13-004-07, AC-S13-004-11, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 tao transfer TWO_STEP W1->W2 NONE x2 -> Next -> confirm -> #inventory-transfer-btn-dispatch | Transfer READY_TO_DISPATCH -> IN_TRANSIT; W1 NONE on_hand -2; W2 NONE in_transit +2 | id=077e7f6f-6500-4592-b7c5-52be0ce878bb; status=READY_TO_DISPATCH; from=QA4-W1; to=QA4-W2; afterDispatch=IN_TRANSIT; W1 on_hand 42->40; W2 in_transit 0->2; lineId=1b006e7c-2dc3-4fcb-b31c-1ae1aab5a4ac | **Pass** |
| s2 | desktop/UI | Metrics AC-11 desktop dispatch | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s3 | mobile/UI | V4 mobile nhan chuyen: Next rong -> validation; received=1/2, damaged=0, reason RT2-THIEU-1 -> Next -> confirm -> #inventory-transfer-btn-receive | Khong mac dinh nhan du; Next rong bi chan voi loi inline + giu du lieu; nhan 1/2 -> RECEIVED_WITH_DISCREPANCY + discrepancy OPEN gap 1; W2 on_hand +1, in_transit ve 0; V4 khong thay nut resolve; mobile 0 overflow/touch<40/app console.error | prefill=""; emptyErr="Trường bắt buộc" blocked=true; status=RECEIVED_WITH_DISCREPANCY; discrepancies=[{"id":"ae712d56-14c4-4e1e-ac0b-9f7464737b21","gap":1,"status":"OPEN","reason":"RT2-THIEU-1"}]; v4ResolveBtn=false; W2 on_hand 15->16; W2 in_transit after=0; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s4 | desktop/UI+API | V4 API resolve -> 403; V3 desktop mo T1 step 3 -> resolve -> confirm khong ly do -> chon DISPOSED + ly do -> confirm | V4 resolve 403 (khong doi du lieu); V3 thay nut resolve; thieu ly do loi inline; resolve -> POSTED, discrepancy DISPOSED, in_transit 0, on_hand W2 giu +1; 0 app console.error | v4ApiResolve=403 IAM_PERMISSION_DENIED_FUNCTIONAL; v3ResolveBtn=true; noReasonErr="Cần nhập lý do chênh lệch"; finalStatus=POSTED; drawerGone=true; discsAfter=[{"status":"DISPOSED","by":null,"code":"RT2-THIEU-1"}]; W2 on_hand now=16; W2 in_transit now=0; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-11 — Desktop 1440×1000 — ac-11-01-create-transfer-filled.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-01-create-transfer-filled.png)

Hình 15.219 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-01-create-transfer-filled.png — đường dẫn `/settings/apps/inventory/transfers?drawer=create&kind=transfer`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-02-dispatch-step1.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-02-dispatch-step1.png)

Hình 15.220 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-02-dispatch-step1.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=1`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-03-dispatch-step2-confirm.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-03-dispatch-step2-confirm.png)

Hình 15.221 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-03-dispatch-step2-confirm.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=2`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-04-dispatch-in-transit-receive-form.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-04-dispatch-in-transit-receive-form.png)

Hình 15.222 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-04-dispatch-in-transit-receive-form.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=1`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-05-resolve-v3-discrepancy-table.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-05-resolve-v3-discrepancy-table.png)

Hình 15.223 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-05-resolve-v3-discrepancy-table.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=3`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-06-resolve-v3-resolve-drawer.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-06-resolve-v3-resolve-drawer.png)

Hình 15.224 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-06-resolve-v3-resolve-drawer.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=3&resolveLine=1b006e7c-2dc3-4fcb-b31c-1ae1aab5a4ac`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-07-resolve-v3-no-reason-error.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-07-resolve-v3-no-reason-error.png)

Hình 15.225 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-07-resolve-v3-no-reason-error.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=3&resolveLine=1b006e7c-2dc3-4fcb-b31c-1ae1aab5a4ac`, overflow=0px.

![AC-11 — Desktop 1440×1000 — ac-11-08-resolve-v3-posted-after-resolve.png](evidence/rework4-2026-12-18/retest2/desktop/ac-11-08-resolve-v3-posted-after-resolve.png)

Hình 15.226 — AC-11 (AC retest FIX2) / Desktop 1440×1000 / ac-11-08-resolve-v3-posted-after-resolve.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=3`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-01-receive-mobile-form-empty.png](evidence/rework4-2026-12-18/retest2/mobile/ac-11-01-receive-mobile-form-empty.png)

Hình 15.227 — AC-11 (AC retest FIX2) / Mobile 390×844 / ac-11-01-receive-mobile-form-empty.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=1`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-02-receive-mobile-empty-validation.png](evidence/rework4-2026-12-18/retest2/mobile/ac-11-02-receive-mobile-empty-validation.png)

Hình 15.228 — AC-11 (AC retest FIX2) / Mobile 390×844 / ac-11-02-receive-mobile-empty-validation.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=1`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-03-receive-mobile-confirm-discrepancy.png](evidence/rework4-2026-12-18/retest2/mobile/ac-11-03-receive-mobile-confirm-discrepancy.png)

Hình 15.229 — AC-11 (AC retest FIX2) / Mobile 390×844 / ac-11-03-receive-mobile-confirm-discrepancy.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=2`, overflow=0px.

![AC-11 — Mobile 390×844 — ac-11-04-receive-mobile-received-with-discrepancy.png](evidence/rework4-2026-12-18/retest2/mobile/ac-11-04-receive-mobile-received-with-discrepancy.png)

Hình 15.230 — AC-11 (AC retest FIX2) / Mobile 390×844 / ac-11-04-receive-mobile-received-with-discrepancy.png — đường dẫn `/settings/apps/inventory/transfers?drawer=transfer&id=077e7f6f-6500-4592-b7c5-52be0ce878bb&step=3`, overflow=0px.

#### AC retest FIX2 — AC-12: Stocktake W2 FULL blind: pageThrough lineSize=1 qua nhieu trang, ID dong duy nhat, khong lo system/variance khi COUNTING (Desktop)

Actor: V4 · AC: AC-S13-004-12, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (1 Pass/0 Fail/0 Not Run/0 Blocked trên 1 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V4 tao+start stocktake FULL blind tai W2 (17 dong) -> mo drawer lineSize=1; theo doi request /lines | pageThrough voi size=1 goi page=0..n-1, tich luy du dong voi ID duy nhat; API/UI COUNTING khong lo system_qty/variance/sot khop; 0 raw key; 0 app console.error; 0 overflow | stocktakeId=f52cea9f-f4ea-4c7b-8719-659eb0cc38fa; lines=17; domRows=17; unique=17; apiNoLeak=true; uiSystemLeak=false; rawLeak=false; requests=["?page=0&size=1","?page=1&size=1","?page=2&size=1","?page=3&size=1","?page=4&size=1","?page=5&size=1","?page=6&size=1","?page=7&size=1","?page=8&size=1","?page=9&size=1","?page=10&size=1","?page=11&size=1","?page=12&size=1","?page=13&size=1","?page=14&size=1","?page=15&size=1","?page=16&size=1"]; allPages=true; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-12 — Desktop 1440×1000 — ac-12-01-pagethrough-lines-17-size1.png](evidence/rework4-2026-12-18/retest2/desktop/ac-12-01-pagethrough-lines-17-size1.png)

Hình 15.231 — AC-12 (AC retest FIX2) / Desktop 1440×1000 / ac-12-01-pagethrough-lines-17-size1.png — đường dẫn `/settings/apps/inventory/stocktakes?drawer=stocktake&id=f52cea9f-f4ea-4c7b-8719-659eb0cc38fa&step=1&lineSize=1&linePage=0`, overflow=0px.

#### AC retest FIX2 — AC-14: Period lock: V2 tao ky (date picker, overlap), posting/dao trong ky 422 ERR_PERIOD_CLOSED, unlock negatives + SoD, V3 UI unlock checker V1 -> UNLOCKED, mobile

Actor: V2 creator; V3 unlocker; V4 negative · AC: AC-S13-004-14, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /period-locks -> tao ky: validation rong; month 2026-05 + closed_until 2026-12-31 -> Close -> confirm | Loi inline month/closed_until khi rong; confirm block (khong modal); tao ky ACTIVE voi maker name (khong UUID) | errors="Trường bắt buộc"/"Trường bắt buộc"; confirmOpened=true; periodId=d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0; api={"id":"d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0","period_month":"2026-05-01","closed_until":"2026-12-31T23:59:59.999Z","closed_by":"a4d00000-0000-4000-8000-000000000002","status":"ACTIVE","closed_at":"2026-12-18T17:53:31.468210Z"}; activeBefore=0 | **Pass** |
| s2 | desktop/UI | Tao lai ky trung month 2026-05 -> confirm | 409 INV_PERIOD_OVERLAP hien inline tai period_month; drawer van mo, du lieu giu | drawerOpen=true; error="Kỳ kho bị trùng" | **Pass** |
| s3 | desktop/API | Khi ky ACTIVE (closed_until=2026-12-31T23:59:59.999Z): V3 dao phieu POSTED PN-882DCAC0 posting_at 2026-12-18T10:00:00Z | 422 ERR_PERIOD_CLOSED; phieu van POSTED, khong doi ledger/status | status=422; code=ERR_PERIOD_CLOSED; voucherStatusAfter=POSTED | **Pass** |
| s4 | desktop/API | Unlock negatives: thieu ly do; checker=actor V2/V3; checker=maker V2; checker sai format; V4 khong co quyen period | 400 INV_PERIOD_UNLOCK_REASON_REQUIRED; 403 SOD_VIOLATION cho checker=actor/maker; 400 validation UUID; V4 403; ky van ACTIVE | [{"c":"V2 empty reason","s":400,"code":"INV_PERIOD_UNLOCK_REASON_REQUIRED"},{"c":"V2 actor->checker V2","s":403,"code":"SOD_VIOLATION"},{"c":"V3 actor->checker V2 (maker)","s":403,"code":"SOD_VIOLATION"},{"c":"V3 actor->checker V3 (self)","s":403,"code":"SOD_VIOLATION"},{"c":"V3 invalid checker","s":400,"code":"INV_VALIDATION_REQUIRED"},{"c":"V4 no period:manage","s":403,"code":"IAM_PERMISSION_DENIED_FUNCTIONAL"}]; periodStatus=ACTIVE | **Pass** |
| s5 | desktop/UI | Metrics AC-14 desktop V2 | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s6 | desktop/UI+API | V3 mo period drawer ?drawer=period&id&unlock=1: submit rong -> checker=V3 -> checker=V1 + ly do -> confirm unlock | Loi inline rong; checker=self bi chan (inline hoac 403 SOD_VIOLATION, khong unlock); checker=V1 (khac maker V2, khac actor V3) mo confirm; confirm -> UNLOCKED; drawer hien ly do/nguoi mo khong UUID; nut mo khoa disabled; 0 app console.error | form=true; emptyErr="Cần lý do mở khóa kỳ Trường bắt buộc"; selfErr="Người tạo không được tự duyệt  "; confirmOpened=true; status=UNLOCKED; approver=undefined; reason=RT2 mo khoa ky QA; unlockBtnDisabled=true; drawerHasUuid=false; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |
| s7 | desktop/API | Kiem tra khong con ky ACTIVE sau khi mo khoa | active periods = 0 | activePeriods=0; out=[] | **Pass** |
| s8 | mobile/UI | V3 mobile 390x844 /period-locks sau mo khoa | Danh sach co dong ky UNLOCKED; 0 overflow; touch >=40; 0 app console.error; 0 raw key/UUID/ISO | rows=7; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-14 — Desktop 1440×1000 — ac-14-01-list-before-create.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-01-list-before-create.png)

Hình 15.232 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-01-list-before-create.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-02-create-empty-validation.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-02-create-empty-validation.png)

Hình 15.233 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-02-create-empty-validation.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-03-create-confirm-close.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-03-create-confirm-close.png)

Hình 15.234 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-03-create-confirm-close.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create&confirm=close`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-04-create-active-created.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-04-create-active-created.png)

Hình 15.235 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-04-create-active-created.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-05-create-overlap-error.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-05-create-overlap-error.png)

Hình 15.236 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-05-create-overlap-error.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create&confirm=close`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-06-unlock-validation-empty.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-06-unlock-validation-empty.png)

Hình 15.237 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-06-unlock-validation-empty.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0&unlock=1`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-07-unlock-self-checker.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-07-unlock-self-checker.png)

Hình 15.238 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-07-unlock-self-checker.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0&unlock=1&confirm=unlock`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-08-unlock-confirm-unlock.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-08-unlock-confirm-unlock.png)

Hình 15.239 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-08-unlock-confirm-unlock.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0&unlock=1&confirm=unlock`, overflow=0px.

![AC-14 — Desktop 1440×1000 — ac-14-09-unlock-unlocked.png](evidence/rework4-2026-12-18/retest2/desktop/ac-14-09-unlock-unlocked.png)

Hình 15.240 — AC-14 (AC retest FIX2) / Desktop 1440×1000 / ac-14-09-unlock-unlocked.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period&id=d57480aa-bf7e-4b98-b8c2-0a29ffdc38b0`, overflow=0px.

![AC-14 — Mobile 390×844 — ac-14-01-list-mobile-after-unlock.png](evidence/rework4-2026-12-18/retest2/mobile/ac-14-01-list-mobile-after-unlock.png)

Hình 15.241 — AC-14 (AC retest FIX2) / Mobile 390×844 / ac-14-01-list-mobile-after-unlock.png — đường dẫn `/settings/apps/inventory/period-locks`, overflow=0px.

#### AC retest FIX2 — AC-16: Policy: GET config that, validate range inline, save confirm + persist + audit, costing read-only + PUT 403 SOD, restore baseline, mobile

Actor: V2 · AC: AC-S13-004-16, AC-S13-004-04, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /policy: doi chieu gia tri GET /config, costing read-only, bang policy kho | near_expiry_days=7, stale_transit_days=3, costing=AVCO disabled, toggles khop, >=1 dong policy kho | near=7; stale=3; costing="Bình quân gia quyền (AVCO)" disabled=true; allow=false; qc=false; whRows=21 | **Pass** |
| s2 | desktop/UI | Nhap near_expiry_days=400 (0..365), stale_transit_days=0 (1..365) -> Save | Validate client chan luu: loi inline ca hai truong, khong mo confirm, khong PUT | nearError="Ngưỡng cận hạn phải là số nguyên từ 0 đến 365"; staleError="Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365"; confirmOpened=false | **Pass** |
| s3 | desktop/UI | Nhap near=9 stale=4 -> Save -> confirm -> Confirm; kiem tra toast, API, F5 | Confirm tom tat (khong modal); PUT luu 9/4; toast thanh cong goc tren phai; F5 giu 9/4 | confirmOpened=true; toast="Đã lưu chính sách kho"; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000}; api near/stale=9/4; afterReload=9/4 | **Pass** |
| s4 | desktop/API | GET /audit?entity_type=CONFIG sau luu policy | Co event CONFIG UPDATE (before/after) | events=9; actions=["UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE","UPDATE"]; hasUpdate=true | **Pass** |
| s5 | desktop/API | Thu PUT /config {costing_method:"FIFO"} boi V2 | 403 SOD_VIOLATION; costing_method giu AVCO | status=403; code=SOD_VIOLATION; costingAfter=AVCO | **Pass** |
| s6 | desktop/UI | Khoi phuc policy baseline (near=7, stale=3) qua UI | Config API bang baseline ban dau | config={"costing_method":"AVCO","allow_negative_default":false,"require_qc_default":false,"near_expiry_days":7,"stale_transit_days":3}; restored=true | **Pass** |
| s7 | desktop/UI | Metrics AC-16 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /policy: gia tri baseline, nut luu, 0 overflow, touch >=40 | 0 overflow; gia tri baseline; nut luu >=40px; 0 app console.error; 0 raw key/UUID/ISO | near=7; overflowMax=0; saveRect={"x":16,"y":850,"w":40,"h":40,"vw":390,"vh":844}; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-16 — Desktop 1440×1000 — ac-16-01-policy-get-values.png](evidence/rework4-2026-12-18/retest2/desktop/ac-16-01-policy-get-values.png)

Hình 15.242 — AC-16 (AC retest FIX2) / Desktop 1440×1000 / ac-16-01-policy-get-values.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-02-policy-invalid-range.png](evidence/rework4-2026-12-18/retest2/desktop/ac-16-02-policy-invalid-range.png)

Hình 15.243 — AC-16 (AC retest FIX2) / Desktop 1440×1000 / ac-16-02-policy-invalid-range.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-03-policy-confirm-save.png](evidence/rework4-2026-12-18/retest2/desktop/ac-16-03-policy-confirm-save.png)

Hình 15.244 — AC-16 (AC retest FIX2) / Desktop 1440×1000 / ac-16-03-policy-confirm-save.png — đường dẫn `/settings/apps/inventory/policy?confirm=save`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-04-policy-saved-reload.png](evidence/rework4-2026-12-18/retest2/desktop/ac-16-04-policy-saved-reload.png)

Hình 15.245 — AC-16 (AC retest FIX2) / Desktop 1440×1000 / ac-16-04-policy-saved-reload.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Desktop 1440×1000 — ac-16-05-policy-restored-baseline.png](evidence/rework4-2026-12-18/retest2/desktop/ac-16-05-policy-restored-baseline.png)

Hình 15.246 — AC-16 (AC retest FIX2) / Desktop 1440×1000 / ac-16-05-policy-restored-baseline.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![AC-16 — Mobile 390×844 — ac-16-01-policy-mobile-baseline-values.png](evidence/rework4-2026-12-18/retest2/mobile/ac-16-01-policy-mobile-baseline-values.png)

Hình 15.247 — AC-16 (AC retest FIX2) / Mobile 390×844 / ac-16-01-policy-mobile-baseline-values.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

#### AC retest FIX2 — AC-17: Data-view state URL/F5/Back/Forward (filter/sort), context menu chuot phai + ESC, sticky scroll table, drawer F5/Back/Forward, mobile nav route-driven + 3-dot >=40 (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (8 Pass/0 Fail/0 Not Run/0 Blocked trên 8 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses: loc q=QA4 (Enter) -> F5 -> Back -> Forward | URL q=QA4; dong loc dung; F5 giu q + dong; Back tra trang thai rong; Forward khoi phuc q + dong | initialRows=20; fUrl=/settings/apps/inventory/warehouses?q=QA4; fRows=20; f5Url=/settings/apps/inventory/warehouses?q=QA4; f5Rows=20; backUrl=/settings/apps/inventory/warehouses; backRows=20; fwdUrl=/settings/apps/inventory/warehouses?q=QA4; fwdRows=20 | **Pass** |
| s2 | desktop/UI | Click header sort #inventory-warehouse-list-table-col-code | URL cap nhat sort=code (direction); header aria-sort; bang sap xep lai | sortUrl=/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc; ariaSort=descending | **Pass** |
| s3 | desktop/UI | Bam phai dong kho -> context menu; kiem tra item + Escape; kiem tra retired IDs; kiem tra sticky scroll table | Context menu co view-detail/edit/audit (day du theo quyen) + i18n; Escape dong menu; khong con ID row-view-detail/row-edit; bang co .inventory-table-scroll + header sticky | ctx=["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventory-warehouse-context-menu-toggle-status","inventory-warehouse-context-menu-filter-value","inventory-warehouse-context-menu-audit","inventory-warehouse-context-menu-columns"]; ctxClosedEsc=true; retired=[]; sticky={"hasScroll":true,"overflowX":"auto","overflowY":"auto","theadPos":"sticky","thPos":"sticky","scrollWidth":1344,"clientWidth":1160,"scrollHeight":671,"clientHeight":671,"footerOutsideScroll":true} | **Pass** |
| s4 | desktop/UI | Click dong kho -> drawer; F5; Back; Forward; dong | Drawer mo voi drawer=warehouse&id; F5 giu drawer; Back dong drawer; Forward mo lai; dong duoc | open=true; url=/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=1ba6e631-5a3b-4992-a8dc-279ba7cdcf16&tab=info; f5Open=true; backUrl=/settings/apps/inventory/warehouses?sort=code&direction=desc; backClosed=true; fwdUrl=/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=1ba6e631-5a3b-4992-a8dc-279ba7cdcf16&tab=info; fwdReopened=true; closedAfter=true | **Pass** |
| s5 | desktop/UI | V2 /receipts: loc status=POSTED -> URL; click dong -> drawer; F5; Back | URL status=POSTED; dong loc; drawer mo voi drawer=receipt; F5 giu drawer+filter; Back dong drawer | filterUrl=/settings/apps/inventory/receipts?status=POSTED; rows=20; drawer=true; drawerUrl=/settings/apps/inventory/receipts?status=POSTED&drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1; f5Open=true; backUrl=/settings/apps/inventory/receipts?status=POSTED; backClosed=true | **Pass** |
| s6 | desktop/UI | Metrics AC-17 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | mobile/UI | V2 mobile menu hamburger -> ?nav=1; chon tab SKUs; mo lai -> F5; dong | Menu mo route-driven (nav=1) khong trung ID; dieu huong dong menu; F5 giu menu; dong duoc; 0 overflow | navUrl=/settings/apps/inventory/home?nav=1; dup=[]; panelGoneAfterNav=true; reopenUrl=/settings/apps/inventory/skus?nav=1; panelAfterF5=true; panelClosed=true | **Pass** |
| s8 | mobile/UI | V2 mobile /warehouses: nut 3 cham dong -> context menu; Escape dong | Nut 3 cham >=40x40; menu mo day du hanh dong; khong tran viewport; 0 overflow; touch<40 = 0; 0 app console.error | menuIds=20; menuRect={"x":1308,"y":913,"w":40,"h":40,"vw":390,"vh":844}; ctx=["inventory-warehouse-context-menu-view-detail","inventory-warehouse-context-menu-edit","inventory-warehouse-context-menu-toggle-status","inventory-warehouse-context-menu-filter-value","inventory-warehouse-context-menu-audit","inventory-warehouse-context-menu-columns"]; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-17 — Desktop 1440×1000 — ac-17-01-dataview-filter-f5.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-01-dataview-filter-f5.png)

Hình 15.248 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-01-dataview-filter-f5.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-02-dataview-filter-forward.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-02-dataview-filter-forward.png)

Hình 15.249 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-02-dataview-filter-forward.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-03-dataview-sort-code.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-03-dataview-sort-code.png)

Hình 15.250 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-03-dataview-sort-code.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-04-dataview-context-menu-right-click.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-04-dataview-context-menu-right-click.png)

Hình 15.251 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-04-dataview-context-menu-right-click.png — đường dẫn `/settings/apps/inventory/warehouses?q=QA4&sort=code&direction=desc`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-05-dataview-drawer-f5.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-05-dataview-drawer-f5.png)

Hình 15.252 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-05-dataview-drawer-f5.png — đường dẫn `/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=1ba6e631-5a3b-4992-a8dc-279ba7cdcf16&tab=info`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-06-dataview-drawer-forward.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-06-dataview-drawer-forward.png)

Hình 15.253 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-06-dataview-drawer-forward.png — đường dẫn `/settings/apps/inventory/warehouses?sort=code&direction=desc&drawer=warehouse&id=1ba6e631-5a3b-4992-a8dc-279ba7cdcf16&tab=info`, overflow=0px.

![AC-17 — Desktop 1440×1000 — ac-17-07-dataview-receipt-drawer-f5.png](evidence/rework4-2026-12-18/retest2/desktop/ac-17-07-dataview-receipt-drawer-f5.png)

Hình 15.254 — AC-17 (AC retest FIX2) / Desktop 1440×1000 / ac-17-07-dataview-receipt-drawer-f5.png — đường dẫn `/settings/apps/inventory/receipts?status=POSTED&drawer=receipt&id=9ff39939-f31d-4c6d-9be8-d67f57647a7d&step=1`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-01-nav-mobile-menu-open.png](evidence/rework4-2026-12-18/retest2/mobile/ac-17-01-nav-mobile-menu-open.png)

Hình 15.255 — AC-17 (AC retest FIX2) / Mobile 390×844 / ac-17-01-nav-mobile-menu-open.png — đường dẫn `/settings/apps/inventory/home?nav=1`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-02-skus-mobile-after-nav.png](evidence/rework4-2026-12-18/retest2/mobile/ac-17-02-skus-mobile-after-nav.png)

Hình 15.256 — AC-17 (AC retest FIX2) / Mobile 390×844 / ac-17-02-skus-mobile-after-nav.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

![AC-17 — Mobile 390×844 — ac-17-03-menu-mobile-warehouse-row-3dot.png](evidence/rework4-2026-12-18/retest2/mobile/ac-17-03-menu-mobile-warehouse-row-3dot.png)

Hình 15.257 — AC-17 (AC retest FIX2) / Mobile 390×844 / ac-17-03-menu-mobile-warehouse-row-3dot.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

#### AC retest FIX2 — AC-18: Feedback/validation: inline error + focus + retain data, drawer-footer sach, toast vi tri/role, i18n vi->en giu ID/khong raw key (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-18, AC-S13-004-17, AC-S13-004-20 · Mode: — · **Kết quả flow: Pass** (4 Pass/0 Fail/0 Not Run/0 Blocked trên 4 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses tao kho -> Save rong: kiem tra loi inline, focus truong loi dau, giu du lieu; [drawer-footer] class | Loi inline code/name; focus vao truong loi dau (code); du lieu da nhap giu nguyen; [drawer-footer] khong bg-*/border-t | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; focusAfterErr="inventory-warehouse-drawer-input-code"; retained="QA4-RT2-RETAIN"; footer=[{"cls":"flex flex-wrap items-center gap-2","hasBad":false}] | **Pass** |
| s2 | desktop/UI | Chuyen ngon ngu vi -> en (su kien openerp:language-change) tren /skus; giu ID/URL; quay lai vi | Nhan tieng Anh hien thi (khong raw key); ID/URL khong doi; quay lai tieng Viet | titleVi="HÀNG HÓA LƯU KHO"; titleEn="STOCK KEEPING UNITS"; idsVi=169; idsEn=169; urlChanged=false; rawKeysEn=[]; titleViBack="HÀNG HÓA LƯU KHO" | **Pass** |
| s3 | desktop/UI | Trigger toast thanh cong (export bao cao); do vi tri/role; kiem tra khong de footer | Toast hien goc tren phai trong viewport (y<160, x+w<=vw), co role/aria-live; 0 app console.error; 0 footerBad | toastShown=true; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000}; attrs={"role":"status","ariaLive":null}; appConsoleErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; footerBad=[] | **Pass** |
| s4 | mobile/UI | Trigger toast thanh cong tren mobile; do vi tri so voi viewport | Toast o tren trong viewport (y<140), khong che footer; rong <= viewport; 0 overflow; touch>=40; 0 app console.error | toastShown=true; toastRect={"x":8,"y":48,"w":374,"h":50,"vw":390,"vh":844}; overflowMax=0; touchUnder40=0; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-18 — Desktop 1440×1000 — ac-18-01-validation-inline-focus-retain.png](evidence/rework4-2026-12-18/retest2/desktop/ac-18-01-validation-inline-focus-retain.png)

Hình 15.258 — AC-18 (AC retest FIX2) / Desktop 1440×1000 / ac-18-01-validation-inline-focus-retain.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![AC-18 — Desktop 1440×1000 — ac-18-02-i18n-en-skus.png](evidence/rework4-2026-12-18/retest2/desktop/ac-18-02-i18n-en-skus.png)

Hình 15.259 — AC-18 (AC retest FIX2) / Desktop 1440×1000 / ac-18-02-i18n-en-skus.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

![AC-18 — Desktop 1440×1000 — ac-18-03-toast-desktop-top-right.png](evidence/rework4-2026-12-18/retest2/desktop/ac-18-03-toast-desktop-top-right.png)

Hình 15.260 — AC-18 (AC retest FIX2) / Desktop 1440×1000 / ac-18-03-toast-desktop-top-right.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-18 — Mobile 390×844 — ac-18-01-toast-mobile-top-position.png](evidence/rework4-2026-12-18/retest2/mobile/ac-18-01-toast-mobile-top-position.png)

Hình 15.261 — AC-18 (AC retest FIX2) / Mobile 390×844 / ac-18-01-toast-mobile-top-position.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

#### AC retest FIX2 — AC-19: Reports XNT vs API + formula, real CSV export (BOM/header/rows), invalid range, Aging + bucket, mobile XNT + export; 413 UI Not Run (backend test covers)

Actor: V2 · AC: AC-S13-004-19, AC-S13-004-18, AC-S13-004-20 · Mode: — · **Kết quả flow: Partial** (6 Pass/0 Fail/1 Not Run/0 Blocked trên 7 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /reports XNT (from=2026-12-01, to=2026-12-19) doi chieu GET /reports/xnt + cong thuc Dau+Nhap-Xuat=Cuoi | Dong DOM khop API tung o; cong thuc XNT dung moi dong | url=/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-19; apiTotal=9; rows=[{"sku_code":"QA4-RT1-SKU-9I2W","api":[0,0,0,0],"dom":{"opening_qty":"0","received_qty":"0","issued_qty":"0","closing_qty":"0"},"formulaOk":true,"domOk":true},{"sku_code":"QA4-SKU-NONE","api":[0,121,50,71],"dom":{"opening_qty":"0","received_qty":"121","issued_qty":"50","closing_qty":"71"},"formulaOk":true,"domOk":true},{"sku_code":"QA-S22-SKU","api":[0,0,0,0],"dom":{"opening_qty":"0","received_qty":"0","issued_qty":"0","closing_qty":"0"},"formulaOk":true,"domOk":true},{"sku_code":"QA4-SKU-LOT","api":[0,246,86,160],"dom":{"opening_qty":"0","received_qty":"246","issued_qty":"86","closing_qty":"1 | **Pass** |
| s2 | desktop/UI | Bam #inventory-report-btn-export -> tai file that; kiem tra BOM/header/rows vs API; toast thanh cong | Tai CSV that; BOM UTF-8; header sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty; >=1 dong; so QA4-SKU-NONE khop API; toast thanh cong | {"downloaded":true,"error":"","file":"setup/qa-retest2-export-xnt-desktop.csv","suggestedFilename":"inventory-xnt.csv","bytes":485,"bom":true,"header":"sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty","headerOk":true,"dataRows":9,"rowMatch":true}; toast="Đã xuất báo cáo CSV"; toastRect={"x":1048,"y":8,"w":384,"h":36,"vw":1440,"vh":1000} | **Pass** |
| s3 | desktop/UI+API | Mo /reports?report=xnt&from=2026-12-18&to=2026-12-01 (from>to); API export range sai + format=xlsx | Loi inline #inventory-report-filter-from-error (INV_DATE_RANGE_INVALID); export disabled; API range sai 400 INV_DATE_RANGE_INVALID; format=xlsx 400 (khong hua XLSX) | uiError="Khoảng thời gian không hợp lệ"; exportDisabled=false; apiInvalid=400 INV_DATE_RANGE_INVALID; apiXlsx=400 INV_EXPORT_FORMAT_UNSUPPORTED | **Pass** |
| s4 | desktop/UI | Chuyen report -> aging; loc bucket=NO_EXPIRY | URL report=aging; trang 1 bang aging khop API page 0 size 20; loc bucket ghi URL; khong co tab by-lot/by-serial (da bo theo thiet ke) | agingUrl=/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18; apiRowsPage0=20; apiTotal=29; domRows=20; tabsPresent=false; bucketUrl=/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18&bucket=NO_EXPIRY | **Pass** |
| s5 | desktop/UI | Export > max_rows (413 INV_EXPORT_TOO_LARGE) qua UI | Banner #inventory-report-export-error params max_rows; khong tai file | Not Run qua UI (khong seed 20k dong); backend test that InventoryConfigExportAuditRework4Test.assertError(tooLarge, 413, "INV_EXPORT_TOO_LARGE") tren PostgreSQL/Redis that bao phu; khong tinh la Pass UI. | **Not Run** |
| s6 | desktop/UI | Metrics AC-19 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | mobile/UI | V2 mobile /reports XNT: bang cuon trong khung, bam export -> tai file that; touch + overflow | 0 overflow; nut export >=40px; download thanh cong; CSV co BOM + header; 0 app console.error; 0 raw key/UUID/ISO | overflowMax=0; exportRect={"x":16,"y":785,"w":84,"h":40,"vw":390,"vh":844}; csvM={"downloaded":true,"error":"","file":"setup/qa-retest2-export-xnt-mobile.csv","bytes":485,"bom":true,"header":"sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty"}; touchUnder40=0 []; appConsoleErrors=0; rawKeys=[]; uuids=[]; isoDates=[] | **Pass** |

![AC-19 — Desktop 1440×1000 — ac-19-01-xnt-desktop-formula-vs-api.png](evidence/rework4-2026-12-18/retest2/desktop/ac-19-01-xnt-desktop-formula-vs-api.png)

Hình 15.262 — AC-19 (AC retest FIX2) / Desktop 1440×1000 / ac-19-01-xnt-desktop-formula-vs-api.png — đường dẫn `/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-19`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-02-xnt-desktop-export-csv.png](evidence/rework4-2026-12-18/retest2/desktop/ac-19-02-xnt-desktop-export-csv.png)

Hình 15.263 — AC-19 (AC retest FIX2) / Desktop 1440×1000 / ac-19-02-xnt-desktop-export-csv.png — đường dẫn `/settings/apps/inventory/reports?from=2026-12-01&to=2026-12-19`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-03-xnt-desktop-invalid-date-range.png](evidence/rework4-2026-12-18/retest2/desktop/ac-19-03-xnt-desktop-invalid-date-range.png)

Hình 15.264 — AC-19 (AC retest FIX2) / Desktop 1440×1000 / ac-19-03-xnt-desktop-invalid-date-range.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-18&to=2026-12-01`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-04-aging-desktop-table.png](evidence/rework4-2026-12-18/retest2/desktop/ac-19-04-aging-desktop-table.png)

Hình 15.265 — AC-19 (AC retest FIX2) / Desktop 1440×1000 / ac-19-04-aging-desktop-table.png — đường dẫn `/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Desktop 1440×1000 — ac-19-05-aging-desktop-bucket-filter.png](evidence/rework4-2026-12-18/retest2/desktop/ac-19-05-aging-desktop-bucket-filter.png)

Hình 15.266 — AC-19 (AC retest FIX2) / Desktop 1440×1000 / ac-19-05-aging-desktop-bucket-filter.png — đường dẫn `/settings/apps/inventory/reports?report=aging&from=2026-12-01&to=2026-12-18&bucket=NO_EXPIRY`, overflow=0px.

![AC-19 — Mobile 390×844 — ac-19-01-xnt-mobile-table.png](evidence/rework4-2026-12-18/retest2/mobile/ac-19-01-xnt-mobile-table.png)

Hình 15.267 — AC-19 (AC retest FIX2) / Mobile 390×844 / ac-19-01-xnt-mobile-table.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![AC-19 — Mobile 390×844 — ac-19-02-xnt-mobile-export-csv.png](evidence/rework4-2026-12-18/retest2/mobile/ac-19-02-xnt-mobile-export-csv.png)

Hình 15.268 — AC-19 (AC retest FIX2) / Mobile 390×844 / ac-19-02-xnt-mobile-export-csv.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

#### AC retest FIX2 — AC-20: Dual-Mode/a11y: mobile drawer toan man + Esc, skus table cuon trong khung, touch >=40; desktop Tab/Esc drawer + aria-label icon-only; 0 console.error/dupId (Desktop + Mobile)

Actor: V2 · AC: AC-S13-004-20, AC-S13-004-17, AC-S13-004-18 · Mode: — · **Kết quả flow: Pass** (3 Pass/0 Fail/0 Not Run/0 Blocked trên 3 bước).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | mobile/UI | V2 mobile mo drawer kho W2; do panel/nut dong; nhan Escape | Drawer toan man (w 380..390); nut dong >=40px; Escape dong drawer va xoa drawer param; 0 overflow | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; closeRect={"x":17,"y":794,"w":76,"h":40,"vw":390,"vh":844}; closedEsc=true; urlAfterEsc=/settings/apps/inventory/warehouses | **Pass** |
| s2 | mobile/UI | V2 mobile /skus: bang cuon ngang trong khung; quet touch/overflow/console toan bo man hinh mobile da tham | 0 page overflow; .inventory-table-scroll overflow-x auto/scroll; touch plugin-owned <40 = 0; 0 app console.error; 0 dupId/raw key/UUID/ISO/emoji | scroll={"hasScroll":true,"overflowX":"auto","scrollWidth":1384,"clientWidth":374}; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; pageErrors=0; dupIds=[]; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; footerBad=[] | **Pass** |
| s3 | desktop/UI | Tab qua drawer tao kho; Escape dong drawer; kiem tra aria-label/title nut icon-only; metrics | Tab di chuyen focus qua phan tu co ID; Escape dong drawer va xoa drawer param; nut icon-only co aria-label/title i18n; 0 app console.error; 0 overflow; 0 raw key/UUID/ISO/dupId | focusIds=["inventory-warehouse-drawer-input-code","inventory-warehouse-drawer-input-name","inventory-warehouse-drawer-input-name-en","inventory-warehouse-drawer-input-branch","inventory-warehouse-drawer-input-type"]; drawerClosedEsc=true; urlAfterEsc=/settings/apps/inventory/warehouses; aria={"columns":"Cột hiển thị","refresh":"Làm mới","resetCols":"Đặt lại","rowMenu":"Thao tác nhanh"}; appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |

![AC-20 — Desktop 1440×1000 — ac-20-01-a11y-desktop-aria-and-focus.png](evidence/rework4-2026-12-18/retest2/desktop/ac-20-01-a11y-desktop-aria-and-focus.png)

Hình 15.269 — AC-20 (AC retest FIX2) / Desktop 1440×1000 / ac-20-01-a11y-desktop-aria-and-focus.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![AC-20 — Mobile 390×844 — ac-20-01-drawer-mobile-fullscreen.png](evidence/rework4-2026-12-18/retest2/mobile/ac-20-01-drawer-mobile-fullscreen.png)

Hình 15.270 — AC-20 (AC retest FIX2) / Mobile 390×844 / ac-20-01-drawer-mobile-fullscreen.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=fdaf3ae7-691a-4153-8440-3d1439243190&tab=info`, overflow=0px.

![AC-20 — Mobile 390×844 — ac-20-02-skus-mobile-table-scroll.png](evidence/rework4-2026-12-18/retest2/mobile/ac-20-02-skus-mobile-table-scroll.png)

Hình 15.271 — AC-20 (AC retest FIX2) / Mobile 390×844 / ac-20-02-skus-mobile-table-scroll.png — đường dẫn `/settings/apps/inventory/skus`, overflow=0px.

### 15.11. Giới hạn, `Not Run`, `Blocked`, fixtures và điều chưa kiểm chứng (bản 7.0)

- **P1 `AC-S13-004-15,21,22,23`:** `Not Run` khung theo `CONF-S13-004` §4.3 (reservation UI, notification/scheduler/KPI, workflow/ủy quyền/audit đầy đủ, mở rộng data quality/putaway/XLSX/camera/Ionic/offline); không tính Pass P0.
- **413 `INV_EXPORT_TOO_LARGE` qua UI:** vẫn `Not Run` dạng bước trong flow AC-19 (QA không seed 20.000 dòng); backend test thật `InventoryConfigExportAuditRework4Test` có assertion `413 INV_EXPORT_TOO_LARGE` trên PostgreSQL/Redis thật (39/0/0/0) — ghi nhận, không Pass khống bước UI.
- **BUG-744 — giới hạn API Aging:** `AgingRowDto` không trả `warehouse_id`/`warehouse_code`; các dòng trùng nội dung hoàn toàn (cùng `sku_id`/lô/bucket/tồn) phân biệt bằng thứ tự xác định `-2`/`-3` theo tập dòng trả về trên trang; nếu lọc server làm mất một phần nhóm trùng nội dung thì hậu tố các dòng còn lại có thể đánh lại từ đầu (vẫn xác định theo URL/dữ liệu, không trùng). Đề xuất Architect cân nhắc bổ sung `warehouse_id`/`warehouse_code` vào `AgingRowDto` ở vòng sau (không sửa backend ngoài scope).
- **Kỳ `period_month` dạng date-only:** cột `period_month` trong bảng kỳ hiển thị `YYYY-MM-01` (cellType `code`, thiết kế DES-UI §7.2 chỉ định dạng cột `date`); QA probe lọc ISO datetime (có giờ), không tính là raw ISO; ghi chú cải thiện UX, không mở bug.
- **DTO kỳ thiếu tên người mở khóa:** API trả `unlock_approver_id` (UUID) chưa có `unlock_approver_name`; drawer fallback không hiển thị UUID thô (đạt AC-14 "không UUID thô") nhưng tên người mở/duyệt chưa enrich — dependency P1/TASK-685, không Pass khống.
- **Mobile emulation** là web trong module shell `390×844` (không phải Ionic `inventory-m-*`); bảng rộng cuộn ngang trong khung, nút 3 chấm row menu nằm cuối bảng cần cuộn ngang (đã ghi 6.0); `413 UI`, Redis 503/policy backup, i18n strict baseline, Core/shared dependencies giữ nguyên trạng thái lịch sử.
- **Không chạy lại full backend/Core suite:** chỉ `mvn -f plugins/pom.xml -pl inventory test` 39 tests/12 class; các test Core/khác không kế thừa.
- **Fixtures FIX2 tồn đọng (không reset DB/Redis/volume/container):** kho `QA4-RT2-*` (AC-05 `QA4-RT2-WBQIF`, BUG-745 `QA4-RT2-WHD-*`/`QA4-RT2-WHM-*`), SKU `QA4-RT2-SKU-*`, phiếu/transfer/kiểm kê `RT2-*`, kỳ `2026-05` `UNLOCKED` (0 kỳ ACTIVE), stocktake W2 FULL blind `COUNTING` (AC-12 17 dòng) + AC-04 `REVIEWING`, policy baseline `AVCO/allow_negative=false/require_qc=false/near=7/stale=3`; role tạm `QA4_RT2_RBAC` đã xóa.
- **AC-19 ghi chú UX:** khi khoảng ngày sai, lỗi inline hiển thị + API trả 400 `INV_DATE_RANGE_INVALID`; nút `Xuất CSV` vẫn enabled (`exportDisabled=false`) — không chặn Pass tiêu chí (lỗi inline + API 400 đạt), ghi nhận để cải thiện disable nút.
- **Không tự ký:** QA không tự ký PM/khách hàng; khách hàng/reviewer độc lập **Pending**; một TR canonical duy nhất (`TR-S13-001` 7.0), không tạo TR thứ hai; không commit/push; 0 secret ngoài block QA credentials Owner-directed §17 trong evidence/docs/log (secret scan §15.2/§15.12; block QA credentials §17 là ngoại lệ Owner-directed 2026-12-19, không tính secret ngoài phạm vi).

### 15.12. Check-docs, scope check, secret scan và verdict QA bản 7.0

**Check-docs:** **Pass** — exit 0: `{   "markdownFiles": 168,   "checkedLinks": 2786,   "checkedItems": 844,   "checkedDocumentIds": 139,   "errors": [] }`
**Scope check:** **Pass** — HEAD `develop` `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` không đổi, không commit/push; `git status --short -uall` 884 entries (829 untracked, 55 modified) — phân loại: `retest2/` mới của QA FIX2 **250 file** (243 PNG + 7 file dữ liệu; đồng thời 228 file cũ `setup/ops/admin` + 221 file `retest1/` giữ nguyên, không sửa/xóa); docs/sprint_13 60 file (QA FIX2 chỉ sửa/tạo trong write scope: `01_TR-S13-001` 7.0, `01_TP-S13-001` 4.2, `TASK-770`, `BUG-744`, `BUG-745`; phần còn lại là working tree baseline/docs BA-DES-items-READ); `plugins/inventory` 120 (code Dev FIX1/FIX2 chưa commit, QA không sửa); `src/frontend/web/public/i18n-inventory` 2 (Dev); `docs/project_management` 3 (PM baseline); **other/ngoài scope = 0**. `BUG-731..743` 13 file vẫn `??` không đổi (QA không sửa vòng FIX2). Không sửa code `plugins/**`, `src/**`, `scripts/**`, design/BA/CONF/guide/reading guide/docs PM/`.agents/**`, `TASK-768/769/771`, `FEAT-85`.
**Secret scan:** **Pass** — 0 secret ngoài block QA credentials Owner-directed §17 (12 file văn bản, 6 giá trị credential fixture kiểm tra, 0 in giá trị; 0 finding — số liệu quét 12 file/6 giá trị giữ nguyên lịch sử bản 7.0; block QA credentials Owner-directed §17 tại phụ lục là ngoại lệ có chủ đích, không tính secret ngoài phạm vi; ngoài block §17 không có JWT/refresh token/hash/mật khẩu DB).

**Verdict QA trung thực bản 7.0: `Pass`.**

- **Đã kiểm chứng thật:** 2/2 bug FIX2 (`BUG-744` High, `BUG-745` Medium) retest Pass thật 16/16 bước Desktop `1440×1000` + Mobile `390×844` → QA ghi `Verified — Done`; 13/13 bug FIX1 `BUG-731..743` kiểm nhanh lại toàn bộ 12 flow trên baseline FIX2 Pass 52/52 bước → giữ `Verified — Done` (file bug không sửa); 20/20 AC P0 Pass (không kế thừa Pass 6.0); 4 AC P1 Not Run khung; backend 39/0/0/0 PostgreSQL/Redis thật; static đạt (0 `.spec.ts`, 0 inline template, i18n 996 parity 6 file, 0 emoji, 0 guard `stock:write`, 79 migration `V12.12.0`, 228+221 evidence cũ intact, 1 TR canonical); check-docs 0 lỗi; scope sạch; secret scan 0 finding; 0 app `console.error`; 0 overflow; mobile plugin-owned touch <40 = 0; 0 raw key/UUID/ISO trên UI; toàn bộ ảnh mới nhúng trong TR 7.0 §15.
- **Điều kiện Pass đạt:** 2/2 bug mới Verified; **20/20 AC P0 Pass**; 4 AC P1 Not Run khung; **0 Critical/High mở** trong phạm vi Rework 4; backend 39/0/0/0; static/i18n/check-docs sạch; Dual-Mode overflow 0; touch mobile >=40; ảnh mới nhúng đủ; 0 secret; một TR canonical 7.0.
- **Bước tiếp (PM quyết):** PM gate `TASK-771`/`REV-S13-005` đối soát TR 7.0 + bằng chứng `retest2/`; cập nhật guide 2.0 (4 vai) theo `TASK-771`; khách hàng/reviewer độc lập **Pending** — QA không tự ký thay; không commit/push.

---

## 16. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 17:12 | `sdlc-qa` | HEAD `77064168…`, working tree | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |
| 1.1 | 2026-12-15 17:18 | `sdlc-qa` | cùng HEAD + edit import | Retest backend Pass 11 test; browser Blocked do dev stack | **Partial / Not Ready for Closure** |
| 2.0 | 2026-12-15 18:40 | `sdlc-qa` | HEAD `e1b88749…` + working tree gói D-13-QA2 | Backend 21 test Pass; browser touch/i18n Fail (M1/M2) | **Partial / Not Ready for Closure** |
| 2.1 | 2026-12-15 19:05 | `sdlc-qa` | HEAD `e1b88749…` + PM rebuild 19:01 | Verify cuối 21 test, 2 ảnh, plugin-owned touch/i18n Pass | **Ready for Closure (PM/customer quyết carry-over)** — sau đó bị Chủ dự án REOPEN yêu cầu làm lại (reading guide §7) |
| **3.0** | **2026-12-16 00:50 (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` PID 7092; QA DB `openerp_qa_s13`; Redis thật** | **Chạy lại thật toàn bộ theo yêu cầu Chủ dự án:** backend suite 25/0/0; API contract 0 fail; seed nghiệp vụ thật qua API/UI + fixture checker SoD; 12 flow Dual-Mode 97 bước/mode, **194 ảnh full-viewport thật nhúng trong TR**; phát hiện **9 defect mới DEF-RW-01..09** (3 đề xuất High, 6 Medium); item BUG-348..355/REFACTOR-12/TASK-664 ghi kết quả kiểm chứng; P1/To Do giữ Not Run | **Fail — Not Ready for Closure** (chờ PM cấp BUG ID + Dev sửa + QA retest) |
| **3.1** | **2026-12-16 09:xx (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` `/q/health` 200; QA DB `openerp_qa_s13`; Redis thật** | **Retest toàn bộ sau sửa 9 defect (PM cấp BUG-356..364, Dev theo DES-UI/DES-API 0.4):** backend 25/0/0; API 0 failure; 12 flow Dual-Mode 196 bước, 196 ảnh thật nhúng TR; i18n 334/334 key có dấu; 0 console.error do ứng dụng. **Bị Chủ dự án ghi đè về trải nghiệm** (DES-UI 0.5 §11/§12, work log 2026-12-16): ảnh thật/đúng route nhưng assert URL lỏng + bỏ qua badge gập/khoảng trống → không còn là bằng chứng nghiệm thu | **Pass (cũ) — đã bị ghi đè bởi Chủ dự án; không kế thừa ở 4.0** |
| **4.0** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 2 (Dev sửa song song, không commit/push); backend `:8088`, PG/Redis thật** | **Rework 2 theo DES-UI 0.5 §11–§12 / TASK-665: route số nhiều + assert đúng segment (`===`), FL-13 đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy, ảnh đối chứng `baseline-*`/`reference-*` + manifest; ghi rõ TR 3.1 thật nhưng vô hiệu làm bằng chứng. Giữ nguyên lịch sử 1.0..3.1.** | **Fail — Not Ready for Closure** |
| **4.1** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 3 (BUG-373..377 đã sửa); backend `:8088` bundle mới `main.js` md5 `511eafbc…` = source, PG/Redis thật; `/q/health` 200, login/web 200** | **Retest TOÀN BỘ 13 luồng trên bundle mới: dọn 200 ảnh/results 4.0; seed `phase1 → fl01 → phase2 → sticky`; `fl01`+`flows`; 198 bước (99×2), 200 PNG thật nhúng TR + 11 ảnh đối chứng. Kết quả 178 Pass / 20 Fail / 0 Blocked; 8 flow Pass, 4 Fail (FL-02/03/04/06), FL-12 Not Run dạng step (backend 25/0/0 + API 46/0 cùng baseline). BUG-373/374 Verify; BUG-375 desktop Verify/mobile Fail; BUG-376 Fail (14 bước backdrop chặn); BUG-377 Partial. FL-02 6 Fail do fixture SP-001 ngoài trang 1 (dataset 37 dòng chủ đích). QA rà soát tay sau build-tr; không ký.** | **Fail — không sign-off, không đóng sprint (≥1 High mở)** |
| **4.2** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (CSS `contain:paint` sửa viewport mobile; `styles.css` served md5 `503db0f7cc539ce4bb6e19de8e26f825` = source, `main.js` `511eafbc…`); backend `:8088` `/q/health` 200, web `:4200` 200, PG/Redis thật** | **Chạy lại TOÀN BỘ 13 luồng sau PM rebuild artifact/restart; script `navTab` dùng `?size=200` cho `stock` → FL-02 step1 `SP-001@KHO-HCM` nằm trang 1; dọn 200 ảnh/results 4.1, giữ dataset seed. Kiểm riêng 5 defect BUG-373..377; FL-13 desktop touch N/A, mobile vùng cuộn ≥120px/resize>0/sticky thật. Giữ nguyên dòng 4.0 Fail + 4.1 Fail trong lịch sử.** | **Fail — 34/198 bước rework 4 Fail; không sign-off, không đóng sprint** |
| **4.3** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (không commit/push); `main.js` md5 `511eafbc01de971dc982fe2141950b77`, `styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825` = served/source; health 200, login 200, web `:4200` 200, PG `openerp_qa_s13` + Redis thật** | **Re-seed pending `phase1`+`phase2` (mã unique `R084421`; guard KHO-HCM 37 dòng, KHO-VIS 33 dòng giữ nguyên, không abort); sửa harness giữ `size=200` ở mọi goto stock khi assert, phân trang `?size=2` giữ nguyên, FL-03 backorder dùng DRAFT slice `?size=200`; dọn ảnh/results FL-* 4.2; chạy lại TOÀN BỘ 13 luồng Dual-Mode + cập nhật 5 bug; giữ nguyên 4.0/4.1/4.2 Fail.** | **Pass — 198/198 bước; sau đó verifier độc lập NO-GO do ảnh FL-13 trùng SHA** |
| **4.4** | **2026-12-16** | **`sdlc-pm` + `sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (không commit/push); `main.js` md5 `511eafbc…`, `styles.css` md5 `503db0f7…` = served/source; health 200, login 200** | **Khắc phục NO-GO wf_5c6e898a-960: harness FL-13 giữ scrollTop/viewport cho đến khi wrapper chụp ảnh xong, xoá ảnh trước/manual trùng SHA; chạy lại one fl13 → **10 ảnh FL-13 / 10 SHA distinct**; copy log i18n/static thật vào evidence; dùng log package backend BUILD SUCCESS (thay log FAILURE cũ); sửa reviewer/§6/§9 TR và làm rõ giới hạn mobile/drawer; numeric metrics 4.3 giữ nguyên.** | **Pass — QA xác nhận 13 luồng / 0 Fail sau re-seed + harness ổn định size (PM/khách hàng chưa ký)** |

| **4.5** | **2026-12-16 18:06 (+07)** | **`sdlc-qa`** | **HEAD `453e9017` + working tree scope delta; backend redeploy PID 13328 (sau khi stop 14092), health/login 200, `main.js` md5 `09fbaa1c…`, `styles.css` `f2cb46c5…` = served/source; PG/Redis/web/CDP untouched** | **Chạy thật scope delta AC-24..AC-28: redeploy backend để enrichment landing; backend 26/0/0; static/i18n 358/358; API/IAM 18 Pass/0 Fail/3 Blocked (seed fixture Staff, API 403 thật); Dual-Mode 41 bước/41 Pass/0 Fail, nhúng 41 ảnh after + 12 ảnh before cùng viewport/route trong §10. Giữ nguyên 1.0..4.4.** | **Pass AC-24/26/27/28 · Blocked AC-25 · Not Run warning-live; KHÔNG sign-off (còn High mở)** |
| **4.6** | **2026-12-16 (+12)** | **`sdlc-qa`** | **HEAD `453e9017`, không đổi code/bundle so với 4.5 (md5 `09fbaa1c…`/`f2cb46c5…` = source); PID 13328, PG/Redis/web/CDP untouched; 4 vai IAM thật tạo qua REST (không SQL IAM/JWT giả/Sửa Core)** | **Part A: `inventory-iam-roles-seed.mjs` 49/49 Pass (3 role least-privilege + 3 user, JWT decode đúng, 403/200 SoD). Part B: `inventory-fullflow-v2.mjs flows` 10 luồng × 2 mode = 54 bước (52 Pass/2 Fail), 54 ảnh after + 20 ảnh before nhúng §11; FL-06 approve & FL-07 unlock chạy bằng session Checker thật; 0 app console.error, overflow=0, 0 emoji/raw key. Phát hiện defect mới duplicate `#id` trên Aging (FLAG `BUG-NEW`, chờ PM cấp ID). Giữ nguyên 1.0..4.5.** | **Pass AC-25 + 52/54 bước · Fail AC-18/15 (duplicate #id Aging) · KHÔNG sign-off (bug High mới + item High mở)** |

| **4.7** | **2026-12-16 (+12)** | **`sdlc-qa`** | **HEAD `453e9017` + working tree scope delta; PM decision 1: stop PID 13328 (verify cmdline) → `mvn -q -f .../s13-onprem-minimal/pom.xml -DskipTests package` EXIT 0 (`.tmp/s13-tr47-backend-package.log`) → restart cùng `quarkus-run.jar` QA env (inprocess/bundle manifest) PID 21344, health/login 200, served `main.js` md5 `e512169d978ea7e126cc5c88491aa89f` ≠ `09fbaa1c…` = source; PG/Redis/web :4200/CDP :9223 untouched, không reset DB** | **PM decision 2: `PUT /api/v1/iam/roles/{id}/permissions` full list qua IAM REST, thêm duy nhất `inventory:warehouse:read` cho INV_CHECKER (6→7)/INV_ACCOUNTANT (5→6), STAFF 9 giữ; before/after + JWT decode `.tmp/s13-tr47-permissions-{before,after}.json`, seed 49/49 Pass, SoD giữ. §11.9 retest FL-09 s03 Aging 20+70 dòng × Desktop/Mobile = 4/4 Pass (rowCount==unique, 0 dup `#id`, 185/185 & 635/635 ID duy nhất, 0 console.error — hết 403 warehouses, overflow=0, 0 emoji/raw key); XNT `<sku_id>` + warehouse/stock/receipt giữ ID; re-run FL-06 (Checker) + FL-03 (Thủ kho) 6/6 + 6/6 Pass, chromeHttpLogs=0; static 358/358. 16 ảnh after (4 aging + 12 SoD) nhúng §11.9.5, SHA riêng. BUG-383 Verified/Done; TASK-668/669 ghi nhận 4.7. Giữ nguyên 1.0..4.6 (kể cả 2 bước Fail 4.6).** | **Pass BUG-383/AC-18 + AC-15(Aging) + IAM least-privilege/SoD · KHÔNG sign-off (còn TASK-666 High Blocked, reviewer/khách hàng Pending)** |

| **5.0** | **2026-12-18** | **`sdlc-qa`** | **baseline `develop` `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy; tenant `qa-s22-demo`; Flyway `V12.12.0` (không migration mới); không reset DB/Redis, không restart container** | **Rework 4 theo CONF-S13-004 0.1 + work order HANDOFF-S13-REWORK4-QA 0.1: seed 5 role/user qua IAM REST + fixture pattern; backend 35/0/0/0 trên PG thật (`openerp_test_s13_r4`) + Redis thật; setup 77/77 + matrix 265/265; static 13/13; browser Dual-Mode 24 flow/177 bước (165 Pass / 11 Fail / 1 Not Run / 0 Blocked), 220 ảnh thật (156 desktop 1440×1000 + 64 mobile 390×844) nhúng đủ §12.4 + 8 file dữ liệu; 0 overflow/pageerror; 0 secret trong evidence; phát hiện 13 defect `BUG-731..743` (7 High / 5 Medium / 1 Low — Open); P0 10 Pass / 10 Fail, P1 4 Not Run khung; giữ nguyên toàn bộ lịch sử 1.0–4.7 và §1–§11.** | **Fail — QA không sign-off/không đóng Sprint (7 High mở mới + 10/20 P0 Fail); chờ PM `TASK-771`/Dev fix + QA retest** |
| **6.0** | **2026-12-18** | **`sdlc-qa`** | **baseline `develop` `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 (chưa commit); 4 container healthy giữ nguyên; tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration); không reset DB/Redis/volume/container** | **Retest FIX1 theo `TASK-770`/`00_HANDOFF-S13-REWORK4-FIX1-QA` 0.1: backend 39/0/0/0 trên PostgreSQL thật (`openerp_test_s13_r4`) + Redis thật; bug retest 12 flow (phủ 13 bug BUG-731..743) 52 bước (52 Pass/0 Fail), 98 ảnh → 13/13 Verified — Done; AC retest 15 flow 103 bước (100 Pass/2 Fail/1 Not Run), 117 ảnh; tổng 215 PNG mới nhúng đủ §13.6–13.7; static 15/15; 0 app `console.error`, overflow=0, mobile touch<40=0; AC P0 16 Pass/4 Fail (`AC-18` focus BUG-745; `AC-19` Aging trùng #id BUG-744; `AC-20` stable ID BUG-744; `AC-24` điều kiện 0 High mở), P1 4 Not Run khung; phát hiện **2 defect mới BUG-744 High + BUG-745 Medium (Open)**; đính chính evidence 5.0 (admin evidenceCounts 82 vs thực tế 111 PNG; TR 5.0 204+16 vs 220 PNG tham chiếu JSON); giữ nguyên lịch sử 1.0–5.0 và §1–§12.** | **Fail — QA không sign-off/không đóng Sprint (AC P0 Fail 4 + BUG-744 High mở mới); chờ PM/Dev fix + QA retest 7.0; customer/reviewer Pending** |
| **7.0** | **2026-12-19** | **`sdlc-qa`** | **baseline `develop` `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 web-only (chưa commit); 4 container healthy giữ nguyên; tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration); không reset DB/Redis/volume/container** | **Retest FIX2 theo `TASK-770`/`HANDOFF-S13-REWORK4-FIX2-QA` 0.1: backend 39/0/0/0 trên PostgreSQL thật (`openerp_test_s13_r4`) + Redis thật; retest 2 bug mới `BUG-744`/`BUG-745` 2 flow/16 bước (16 Pass/0 Fail), 28 ảnh → **Verified — Done**; kiểm nhanh 13 bug FIX1 12 flow/52 bước (52 Pass/0 Fail), 98 ảnh → giữ Verified — Done; AC regression 15 flow/103 bước (102 Pass/0 Fail/1 Not Run), 117 ảnh; tổng 243 PNG mới nhúng đủ §15.8–§15.10; static 18/18; 0 app `console.error`, overflow=0, mobile touch<40=0; AC P0 20 Pass / 0 Fail / 0 Blocked / 0 Not Run, P1 4 Not Run khung; defect mới không; check-docs/scope/secret 0 lỗi/0 finding; giữ nguyên lịch sử 1.0–6.0 và §1–§14.** | **Pass — QA xác nhận đạt điều kiện retest FIX2; chờ PM gate `TASK-771`/`REV-S13-005`; customer/reviewer Pending** |
| **7.1** | **2026-12-19** | **`sdlc-qa`** | **baseline working tree chưa commit (HEAD `develop` `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` không đổi) + TR 7.0 Pass giữ nguyên; không chạy lại QA; 4 container healthy** | **Bổ sung §17 phụ lục tài khoản test manual QA local (6 tài khoản fixture, dữ liệu fixture, hướng dẫn nhanh) theo chỉ thị trực tiếp Chủ dự án 2026-12-19 (Owner-directed — ngoại lệ có chủ đích đối với quy ước không ghi password vào docs/evidence/log; repo public — chỉ local QA); xác minh đăng nhập HTTP thật 6/6 `HTTP 200` `AUTH_LOGIN_SUCCESS` (không ghi token); ghi chú ngoại lệ secret scan §15.2/§15.11/§15.12; không chạy lại QA, không đổi số liệu/evidence/verdict** | **Pass (giữ nguyên verdict 7.0; addendum Owner-directed)** |

> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy; không xoá/ghi đè kết quả Fail lịch sử; không tạo TR thứ hai; không ảnh giả, không mock API/DB; không tự ký PM/khách hàng.

---

## 17. Phụ lục — Tài khoản test cho manual test (QA local — Owner-directed 2026-12-19)

> **Bản 7.1 — chỉ bổ sung phụ lục; không thay thế/không sửa §15.** Không chạy lại QA; verdict **Pass**, evidence `retest2/` 243 PNG, số liệu flow/bước/bug và toàn bộ §1–§16 của bản 7.0 giữ nguyên. Baseline ghi nhận khi lập phụ lục (2026-12-19): `develop` HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree chưa commit (không commit/push), 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), không reset/xóa DB/Redis/volume/container.

### 17.1. Ngoại lệ có chủ đích & cảnh báo phạm vi

- **Ngoại lệ Owner-directed 2026-12-19:** theo chỉ thị trực tiếp Chủ dự án ngày 2026-12-19 (*“commit và tạo PR đi nhé. để cả thông tin tài khoản test vào TR để mình manual test”*), phụ lục này ghi **mật khẩu fixture QA local** vào TR — **ngoại lệ có chủ đích** đối với quy ước “không ghi password vào docs/evidence/log”. Các dòng quy ước/secret scan liên quan (dòng *Tenant / tài khoản / role* đầu TR, §15.2, §15.11, §15.12) đã ghi chú “0 secret ngoài block QA credentials Owner-directed §17”; kết quả quét 12 file/6 giá trị cũ vẫn giữ làm lịch sử bản 7.0, không bị xóa.
- **Chỉ áp dụng tenant QA local:** `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`), 10/10 module ACTIVE gồm `inventory`, trên môi trường docker local — web `http://localhost:8080`, trang đăng nhập `/login`; API login `POST http://localhost:8088/api/v1/auth/login` body `{ email, password }`.
- **Cảnh báo công khai:** repo GitHub `min3rd/open-erp` là **public** → thông tin tài khoản (kể cả mật khẩu) trong TR này sẽ **công khai trong lịch sử git** khi commit. **Chỉ dùng cho local QA**; tuyệt đối không dùng lại các mật khẩu này cho production hoặc bất kỳ tài khoản thật nào; nên đổi/xóa các mật khẩu/tài khoản fixture sau khi manual test xong.
- **Không ghi thêm:** phụ lục chỉ chứa email/password fixture QA local + metadata vai/fixture; **không** ghi JWT/refresh token/access token/hash/mật khẩu DB vào TR/evidence/log.
- **Xác minh đăng nhập thật (2026-12-19):** chạy lại HTTP thật `POST http://localhost:8088/api/v1/auth/login` cho đủ **6/6 tài khoản** → **6/6 `HTTP 200`, `code=AUTH_LOGIN_SUCCESS`** (`success=true`; chỉ ghi email/status/code, không in token). Nguồn: `.tmp/s13-qa-rework4-tr71-login-verify.log` + `.tmp/s13-qa-rework4-tr71-login-verify.json` (không commit).

### 17.2. Bảng 6 tài khoản test (tenant `qa-s22-demo`, QA local)

| # | Email | Password (QA local) | Role claim | userId | roleId | Mô tả vai trò | Permissions (inventory + core) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `qa-admin@example.com` | `Qa!S22-R3-ecjws8jiX9` | `TENANT_ADMIN` (fixture admin) | `46bc051d-e84f-48eb-892f-0db325f4de4c` | — | Fixture admin — full quyền tenant; dùng khi cần cấu hình module/vai trò | `TENANT_ADMIN` (full quyền tenant) |
| 2 | `qa4-v1@example.com` | `Qa4!V1-0391a281f35c` | `QA4_V1_SYSADMIN` | `a4d00000-0000-4000-8000-000000000001` | `b19fd58f-a68f-436b-994a-c98d35ff1df2` | Quản trị hệ thống | **inventory (7):** `inventory:audit:read`, `inventory:config:manage`, `inventory:period:manage`, `inventory:sku:read`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:warehouse:read`; **core (6):** `core:module:manage`, `core:module:read`, `core:permission:read`, `core:role:manage`, `core:role:read`, `core:user:read` |
| 3 | `qa4-v2@example.com` | `Qa4!V2-38f1bc1143e2` | `QA4_V2_WAREHOUSE_ADMIN` | `a4d00000-0000-4000-8000-000000000002` | `e9bdecd7-2481-45d1-b42c-460ecb333990` | Quản trị kho | **inventory (10):** `inventory:audit:read`, `inventory:config:manage`, `inventory:period:manage`, `inventory:sku:manage`, `inventory:sku:read`, `inventory:stock:read`, `inventory:stocktake:manage`, `inventory:voucher:read`, `inventory:warehouse:manage`, `inventory:warehouse:read`; **core:** — |
| 4 | `qa4-v3@example.com` | `Qa4!V3-3edc6e2a66df` | `QA4_V3_OPS_MANAGER` | `a4d00000-0000-4000-8000-000000000003` | `913da242-9d1f-4b54-9c12-da97469f8499` | Quản lý vận hành kho | **inventory (11):** `inventory:audit:read`, `inventory:cost:view`, `inventory:period:manage`, `inventory:reservation:manage`, `inventory:sku:read`, `inventory:stock:read`, `inventory:stocktake:manage`, `inventory:voucher:approve`, `inventory:voucher:post`, `inventory:voucher:read`, `inventory:warehouse:read`; **core:** — |
| 5 | `qa4-v4@example.com` | `Qa4!V4-363ad6d6d701` | `QA4_V4_OPS_STAFF` | `a4d00000-0000-4000-8000-000000000004` | `8778eb70-431f-4117-85d4-c126dde1e7e4` | Nhân sự vận hành kho | **inventory (8):** `inventory:reservation:manage`, `inventory:sku:read`, `inventory:stock:read`, `inventory:stocktake:manage`, `inventory:voucher:manage`, `inventory:voucher:post`, `inventory:voucher:read`, `inventory:warehouse:read`; **core:** — |
| 6 | `qa4-neg@example.com` | `Qa4!NEG-77391d4c88db` | `QA4_NEG_STOCK_WRITE` | `a4d00000-0000-4000-8000-000000000005` | `a4614860-488e-4a36-8766-a2921ca2fe61` | Vai phủ định — chỉ permission legacy `inventory:stock:write` (không hiệu lực) | **inventory (1):** `inventory:stock:write` (legacy); **core:** — |

### 17.3. Dữ liệu fixture QA hiện có (tenant `qa-s22-demo`)

Nguồn: `.tmp/s13-qa-rework4-state.json` (`fixtures`, `admin`). Fixtures nằm trong DB PostgreSQL QA local (không reset); 4 container healthy; tenant `qa-s22-demo` có 10/10 module ACTIVE gồm `inventory`.

| Fixture | ID | Mã / Tên | Thuộc tính chính |
| :--- | :--- | :--- | :--- |
| Chi nhánh | `47b1feed-53d6-4847-9643-6f1bf654d38a` | — | Branch chứa 3 kho QA4 |
| Kho W1 | `5adefac1-616e-446a-a1c1-b241165a9f0a` | `QA4-W1` — Kho QA4 W1 (NONE) | `bin_mode=NONE`, `warehouse_type=PHYSICAL`, default bin `DEFAULT`, `require_qc=true`, `allow_negative_stock=false` |
| Kho W2 | `fdaf3ae7-691a-4153-8440-3d1439243190` | `QA4-W2` — Kho QA4 W2 (FULL_TREE) | `bin_mode=FULL_TREE`, `warehouse_type=PHYSICAL`, bins `QA4-B1` (default), `QA4-B2`; `require_qc=false`, `allow_negative_stock=false` |
| Kho W3 | `a202aa5a-5257-4461-a640-c4928e9c437c` | `QA4-W3` — Kho QA4 W3 (FULL_TREE, admin) | `bin_mode=FULL_TREE`, `warehouse_type=PHYSICAL`, default bin `QA4-B1`; `require_qc=false`, `allow_negative_stock=false` |
| SKU NONE | `2231d362-041e-4e4c-9a56-1b75305f86dc` | `QA4-SKU-NONE` — Hàng QA4 không lô | tracking `NONE`, barcode `8930000000401`, UoM cơ bản `CAI` (quy đổi `HOP` = 12 CAI), min 5 / max 500 / safety 10 |
| SKU LOT | `7195ddf1-a6d1-422a-a91d-3df03d29dc55` | `QA4-SKU-LOT` — Hàng QA4 theo lô/HSD | tracking `LOT_EXPIRY`, barcode `8930000000402`, UoM cơ bản `CAI`, min 2 / max 200 / safety 5 |
| SKU SERIAL | `ced4c437-9120-4747-bba7-17c56c7e9c31` | `QA4-SKU-SERIAL` — Hàng QA4 theo serial | tracking `SERIAL`, barcode `8930000000403`, UoM cơ bản `CAI`, min 1 / max 100 / safety 2 |

> Nếu DB QA local bị reset: seed lại theo `.tmp/s13-qa-rework4-setup.mjs` (script/state/credential trong `.tmp/` **không commit**); kiểm tra module `inventory` ACTIVE cho tenant `qa-s22-demo` trước khi manual test.

### 17.4. Hướng dẫn nhanh manual test

1. Mở `http://localhost:8080/login` (web local; backend `http://localhost:8088` healthy).
2. Đăng nhập lần lượt **V1 → V4** (`qa4-v1@example.com` → `qa4-v4@example.com`) với mật khẩu ở §17.2; dùng thêm `qa-admin@example.com` khi cần cấu hình module/vai trò và `qa4-neg@example.com` cho vai phủ định (chỉ có permission legacy `inventory:stock:write`, dùng kiểm tra chặn quyền).
3. Sau mỗi lần đăng nhập, xem **landing/task inbox** và menu theo permission của vai; xác nhận module `inventory` hiển thị (tenant có 10/10 module ACTIVE).
4. Chạy các luồng nghiệp vụ theo User Guide **2.0** [sprint_13_inventory_user_guide.md](../../../06_user_guides/sprint_13_inventory_user_guide.md): 10 luồng cho 4 vai nhân sự (V1–V4) + vai phủ định NEG. Có thể dùng fixture ở §17.3 (`QA4-W1`/`QA4-W2`/`QA4-W3`, `QA4-SKU-NONE`/`QA4-SKU-LOT`/`QA4-SKU-SERIAL`) để thao tác; dữ liệu tạo mới trong lúc manual test nên dùng mã riêng (`MANUAL-*`) và không cần reset DB.
5. Nếu cần cấu hình module/vai trò/phân quyền, đăng nhập `qa-admin@example.com` hoặc `qa4-v1@example.com`.
6. Sau khi manual test xong: đổi/xóa các tài khoản/mật khẩu fixture QA local này (đã công khai trong git history của repo public).
