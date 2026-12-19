# [REV-S13-005] Review & DoD Gate — Rework 4 Sprint 13 `inventory` (4 vai nhân sự, nghiệp vụ thực tế, UI hoàn thiện)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-005 / Sprint 13 — Rework 4 (2026-12-18/19) / **PASS — DoD đạt cho phạm vi P0 Rework 4 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập Pending** / **1.0** |
| Ngày / owner / người quyết định | 2026-12-19 / `sdlc-pm` / **Owner-directed** theo yêu cầu trực tiếp Chủ dự án 2026-12-18 (nguyên văn tại [READ-S13-001](../00_READING_GUIDE.md) §10.1): *"@sdlc-pm sửa lại toàn bộ sprint 13 theo nghiệp vụ thực tế và giao diện phải hoàn thiện và thân thiện với người dùng hơn, @sdlc-ba phải tham khảo các phần mềm khác và đưa ra các luồng làm việc của từng nhân sự từ quản trị hệ thống, quản trị kho, quản lý vận hành kho đến các nhân sự vận hành kho."* — PM không tự ký nghiệm thu khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **7.0 Pass** (QA verdict Pass, không sign-off thay PM/khách hàng) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **4.2** · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) **0.1** (24 AC: 20 P0 + 4 P1) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) **0.2** · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) **0.2** · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) **0.3** · [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) **0.2** · [ADRs-S13-005..007](../05_solutions/) **0.2** · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) **0.2** · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) **0.2** · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [ANL-S13-002..006](../02_analysis/) 0.1 · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 |
| Input bàn giao / tài liệu | [FEAT-85](../07_items/FEAT-85_inventory_rework4_business_roles_ux.md) · [TASK-761..771](../07_items/) · [BUG-731..745](../07_items/) · [00_HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) … [FIX2-QA](../07_items/00_HANDOFF-S13-REWORK4-FIX2-QA.md) · [UG-S13-INV-001 2.0](../../../06_user_guides/sprint_13_inventory_user_guide.md) · [TEMPLATE 1.3](../../../06_user_guides/TEMPLATE.md) · [Developer guide 0.3](../../../08_developer_guides/inventory_developer_guide.md) · [Deployment guide 0.4](../../../07_deployment_guides/inventory_deployment_guide.md) · [READ-S13-001 2.4](../00_READING_GUIDE.md) |
| Lịch sử trước đó | `REV-S13-001` 1.0 CLOSED, `REV-S13-002` 1.0 PASS, `REV-S13-003` 0.1 NOT PASS, `REV-S13-004` 1.0 PASS P0 (rework 3/4 cũ) — **giữ nguyên, không ghi đè**; `TR-S13-001` 4.7 lịch sử; Rework 4 thay thế bằng TR 5.0 → 6.0 → 7.0 |
| Baseline | `develop` HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 **chưa commit** (không commit/push); 4 container healthy `openerp-postgres-primary` `32cec72a…`, `openerp-redis` `16dfcf31…`, `openerp-backend` `3a6a2a92…`, `openerp-web` `5db707c7…`; Flyway `V12.12.0` (79 migration); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) |

---

## 1. Nguồn yêu cầu và các vòng lặp đã đi qua

- **Nguồn:** yêu cầu trực tiếp Chủ dự án 2026-12-18 (Owner-directed; nguyên văn trên). Không đổi scope/AC gốc `CONF-S13-001`; Rework 4 chốt scope/AC mới `CONF-S13-004` 0.1 (24 AC: **20 P0** `AC-S13-004-01..14, 16..20, 24` + **4 P1** `15, 21, 22, 23` khung/Not Run) theo ma trận 4 vai nhân sự + vai phủ định.
- **BA 00–04 (`TASK-761..764`, gate `TASK-765` Accepted — Owner-directed):** 8 tài liệu — `RAW-S13-002`, `BENCH-S13-002`, `ANL-S13-002..005` (4 vai), `ANL-S13-006` (hành trình liên vai/UX/gap), `CONF-S13-004`.
- **Architect 05–06 (`TASK-766`, gate `TASK-767` Design Accepted — Owner-directed):** `SOL-S13-002`, `ADR-S13-005..007`, `DES-ARCH-S13-002`, `DES-API-S13-003`, `DES-DB-S13-003` (xác nhận **không migration**), `DES-UI-S13-002`, `TRACE-S13-001` 0.2 (24/24 AC).
- **Dev Rework 4 (`TASK-768/769`, PM gate Dev Deliverables Accepted — Owner-directed):** backend additive không migration, 35 test PG/Redis thật; web UI 4 vai, 10 màn/3 màn mới, i18n 996 parity; PM kiểm chứng độc lập.
- **QA Lượt 4 (`TASK-770`, TR 5.0 Fail):** 13 bug `BUG-731..743` (7 High/5 Medium/1 Low), P0 10 Pass/10 Fail → PM gate QA **Not Accepted — Fail** → mở `FIX1` (BE `TASK-768` trước → Web `TASK-769` sau).
- **FIX1 + QA retest FIX1 (`TR 6.0` Fail):** Dev sửa 13 bug, PM kiểm chứng độc lập (backend 39/0/0/0 PG/Redis thật; web build EXIT 0, i18n 996 parity, contract 4/0, chỉ rebuild `openerp-backend`/`openerp-web`, md5 served==local); QA retest **13/13 `BUG-731..743` Verified — Done**, phát hiện 2 defect mới `BUG-744` High (Aging trùng `#id` dòng khi nhiều kho cùng SKU/lô/bucket/số lượng) + `BUG-745` Medium (drawer tạo kho không focus trường lỗi đầu) → P0 16 Pass/4 Fail (`18,19,20,24`) → PM gate **Not Accepted — Fail** → mở `FIX2` web-only.
- **FIX2 + QA retest FIX2 (`TR 7.0` Pass):** Dev sửa `BUG-744` (`compositeRowKeys` unique tuyệt đối, giữ canonical ID) + `BUG-745` (`focusFirstInventoryField` + rà nhanh 9 form), 12 file web; PM kiểm chứng độc lập (build EXIT 0, main.js 924,650 B md5 `6c3802a4…` local==served, contract 4/0, i18n 996 parity, chỉ rebuild `openerp-web` `5db707c7…`, browser Dev 132/132, static sạch); QA retest **2/2 bug mới Verified — Done**, **13/13 bug FIX1 giữ Verified**, **20/20 AC P0 Pass**, P1 4 Not Run khung, **0 Critical/High mở**, backend 39/0/0/0, static 18/18 → verdict **Pass**; không defect mới (`BUG-746..760` không dùng).

## 2. Rà soát yêu cầu BA (bước 6 — bốn vai nhân sự và benchmark)

| Yêu cầu Chủ dự án | Tài liệu BA đã có | Kết quả rà soát PM |
| :--- | :--- | :--- |
| Tham khảo các phần mềm khác | [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 — 12 sản phẩm (33 URL nguồn), 20 bài học `BL-R4-01..20`; [BENCH-S13-001](../03_benchmarks/01_BENCH-S13-001_inventory_warehouse_benchmarks.md) lịch sử | **Đạt** — có đối sánh thực tế, gắn bài học vào quyết định thiết kế/UX; không cần sửa |
| Luồng từng nhân sự: quản trị hệ thống | [ANL-S13-002](../02_analysis/02_ANL-S13-002_system_admin_workflows.md) 0.1 — V1: 10 luồng `FL-R4-V1-*`, permission, task inbox, quản trị module/vai trò/chính sách/audit | **Đạt** — khớp AC-01..03, 16, 17, 20, 24 và triển khai web; không cần sửa |
| Luồng quản trị kho | [ANL-S13-003](../02_analysis/03_ANL-S13-003_warehouse_admin_workflows.md) 0.1 — V2: 12 luồng `FL-R4-V2-*`, danh mục, chính sách, khóa kỳ, báo cáo | **Đạt** — khớp AC-05..07, 13..16, 18..20; không cần sửa |
| Luồng quản lý vận hành kho | [ANL-S13-004](../02_analysis/04_ANL-S13-004_warehouse_operations_manager_workflows.md) 0.1 — V3: 9 luồng `FL-R4-V3-*`, điều chuyển/chênh lệch/kiểm kê/duyệt/SoD | **Đạt** — khớp AC-09..12, 14, 16, 18, 21; không cần sửa |
| Luồng nhân sự vận hành kho | [ANL-S13-005](../02_analysis/05_ANL-S13-005_warehouse_operations_staff_workflows.md) 0.1 — V4: 9 luồng `FL-R4-V4-*`, nhập/xuất/QC/kiểm kê/tra tồn/mobile | **Đạt** — khớp AC-04, 08..12, 17, 18, 20; không cần sửa |
| Hành trình liên vai, UX, gap | [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 — 12 `CJ-R4`, 24 `GAP-R4`, 20 `UXP-R4`, state machine, RACI, bản đồ màn hình P0/P1/P2 | **Đạt** — dùng làm nguồn thiết kế/QA; không phát hiện thiếu/sai nghiệp vụ cần sửa |
| Chốt scope/AC | [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 — 24 AC, truy vết, ngoài phạm vi, câu hỏi mở (`Q-R4-01/25` Pending không chặn) | **Đạt** — 24/24 AC có thiết kế/triển khai/kiểm thử; **không yêu cầu BA cập nhật** ở bước này (tránh phá AC đã chốt) |

Kết luận rà soát BA: 4 tài liệu luồng theo 4 vai + benchmark + phân tích liên vai **đầy đủ, nhất quán** với `CONF-S13-004`, `TRACE-S13-001`, web/backend đã triển khai và `TR-S13-001` 7.0; không phát sinh việc giao lại `sdlc-ba`. Câu hỏi mở `Q-R4-01`, `Q-R4-25` (role/IAM mapping) giữ Pending Chủ dự án; QA dùng ma trận permission + seed fixture hợp lệ, không chặn nghiệm thu P0.

## 3. Đối soát DoD gate Rework 4 (bằng chứng thật)

| Điều kiện DoD | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| `CONF` có scope/AC, nguồn người duyệt, phiên bản; `DES` đủ DB/API/UI để code | `CONF-S13-004` 0.1 Accepted (Owner-directed; khách hàng Pending); `DES-*` 0.2/0.3 + `TRACE` 0.2 Design Accepted (Owner-directed); 12 quyết định phê chuẩn trong `HANDOFF-S13-REWORK4-DEV` §2 | Đạt (phần vai trò độc lập: Pending) |
| Mỗi AC truy vết tới thiết kế, item, test/TR | `TRACE-S13-001` 0.2: 24/24 AC (`AC-S13-004-01..24`); `TR-S13-001` 7.0 §15.7: **20/20 AC P0 Pass**; 4 P1 `Not Run` khung theo `CONF-S13-004` §4.3 (không Pass khống) | Đạt cho P0 |
| Item có file riêng, trạng thái/severity hiện hành, dependency rõ | `FEAT-85`, `TASK-761..771`, `BUG-731..745` (15 bug) đều có file riêng trong `07_items/`; trạng thái cuối: `TASK-761..771` Done — Verified; `BUG-731..745` Verified — Done; `BUG-746..760` Reserved (0 bug mới) | Đạt |
| Đúng một TR canonical, version/lịch sử cập nhật; ảnh nhúng trong TR; test end-to-end | **Một** `01_TR-S13-001_inventory_acceptance.md` bản **7.0** (6.0 → 7.0 tại chỗ; giữ lịch sử 1.0–6.0, §1–§14 + §16 lịch sử; thêm §15 retest FIX2); 243 PNG mới trong `retest2/` nhúng đủ §15 + bug files; 228 file cũ + 221 file `retest1/` intact; 29 flow/171 bước (170 Pass/1 Not Run) Dual-Mode | Đạt |
| Không còn `Critical`/`High` mở; `Medium`/`Low` còn lại có lý do/owner/đích | `0 Critical`, `0 High`, `0 Medium`, `0 Low` mở trong phạm vi Rework 4: 13 bug FIX1 + 2 bug FIX2 đều **Verified — Done**; `BUG-377` Medium Deferred (font nút Core, owner Core/shared C1 — lịch sử, ngoài scope Rework 4); `TASK-666` Blocked/environment (lịch sử ngoài P0); ghi chú UX (`period_month` date-only, `unlock_approver_name` P1, nút Xuất CSV bật khi range sai, Aging API thiếu trường kho) đã có owner/đích đề xuất, không phải bug mở | Đạt |
| User guide/deployment/developer guide đồng bộ | User guide `UG-S13-INV-001` **2.0** (10 luồng 4 vai V1–V4 + NEG, 81 ảnh chú thích đỏ `assets/sprint_13_inventory/r4/`, mobile 11 ảnh, §5 giới hạn); `TEMPLATE.md` **1.3** (checklist 23 mục); Developer guide **0.3** (mục 7 Rework 4); Deployment guide **0.4** (mục 7 Rework 4, không migration, hạ tầng 4 container) | Đạt |
| Link/anchor kiểm bằng `check-docs.mjs` | Chạy thật sau cập nhật cuối: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":169,"checkedLinks":2833,"checkedItems":844,"checkedDocumentIds":140,"errors":[]}` (kết quả chính xác sau cùng ghi tại §6/§7 và reading guide §10.14) | Đạt |
| Backend/static/secret/scope | Backend `mvn -f plugins/pom.xml -pl inventory test` **39 tests/0 fail/0 error/0 skip** trên PostgreSQL thật `openerp_test_s13_r4` + Redis thật index 1 (12 class, không H2/mock); static 18/18 (0 `.spec.ts`, 0 inline template, i18n 6 file 996 parity, 0 emoji, 0 guard `inventory:stock:write`, 79 migration `V12.12.0`, 1 TR canonical, evidence cũ intact); scope QA delta chỉ trong write scope (884 entries working tree, 0 file ngoài scope do QA sửa); secret scan 0 finding | Đạt |
| Baseline, lệnh đã/chưa chạy, giới hạn, việc tiếp theo ghi trong handoff/closure | Ghi đầy đủ trong `TR-S13-001` 7.0 §15.1/§15.11/§15.12, `TASK-770` 0.10, `READ-S13-001` §10.12–§10.14 và bản review này | Đạt (phần giới hạn ghi rõ §5 dưới đây) |

## 4. Tóm tắt kết quả QA/kiểm thử hiện hành (TR-S13-001 7.0)

| Hạng mục | Kết quả thật |
| :--- | :--- |
| QA verdict bản 7.0 | **Pass** (QA không sign-off thay PM/khách hàng) |
| Bug | **15/15 Verified — Done**: `BUG-731..743` (FIX1, retest lại 12 flow/52 bước Pass) + `BUG-744` High (8/8 bước) + `BUG-745` Medium (8/8 bước); 0 bug mới; 0 Critical/High/Medium/Low mở trong phạm vi Rework 4 |
| AC | **P0 20/20 Pass** (`AC-S13-004-01..14, 16..20, 24`), 0 Fail/0 Blocked/0 Not Run; **P1 4 Not Run khung** (`15, 21, 22, 23`) |
| Luồng/bước/ảnh | 29 flow/171 bước = **170 Pass / 0 Fail / 1 Not Run** (bước 413 `INV_EXPORT_TOO_LARGE` qua UI; backend test thật assert 413); 243 PNG mới (desktop 174, mobile 69) + 7 dữ liệu = 250 file `retest2/`, 0 thiếu/0 orphan, nhúng đủ TR 7.0 |
| Backend | 39 tests/0 failures/0 errors/0 skipped (PostgreSQL thật `openerp_test_s13_r4` + Redis thật, không H2/mock) |
| Static / docs | Static 18/18; `check-docs` 0 lỗi; 0 secret; 0 app `console.error`; overflow 0; touch mobile plugin-owned <40 = 0; 0 raw key/UUID/ISO/emoji |
| Evidence lịch sử | `setup/ops/admin` 228 file + `retest1/` 221 file giữ nguyên; tổng `rework4-2026-12-18/` 699 file |

## 5. Quyết định gate, đóng item & phần Pending

- **Quyết định gate:** **PASS DoD Rework 4 cho phạm vi P0 (Owner-directed, 2026-12-19)** — căn cứ yêu cầu trực tiếp Chủ dự án 2026-12-18 và bằng chứng thật `TR-S13-001` 7.0 (20/20 AC P0 Pass, 0 Critical/High mở, 15/15 bug Verified — Done, backend 39/0/0/0, static/check-docs/secret sạch, BA 4 vai + benchmark đầy đủ, guide 2.0/deploy/dev guide đồng bộ). **Không** tuyên bố nghiệm thu khách hàng/reviewer độc lập: giữ **Pending** (PM không tự ký thay).
- **Đóng item đúng trạng thái thật:**
  - `TASK-761..765`: **Done — Verified** (BA 00–04 + PM gate CONF).
  - `TASK-766..767`: **Done — Verified** (Architect 05–06 + PM gate DES).
  - `TASK-768` (backend Rework 4 + FIX1 BE): **Done — Verified** (QA TR 7.0 + PM gate).
  - `TASK-769` (web/UI Rework 4 + FIX1 + FIX2): **Done — Verified** (QA TR 7.0 + PM gate).
  - `TASK-770` (QA TR canonical): **Done — Verified** (TR 7.0 Pass; QA không tự ký thay PM/khách hàng).
  - `TASK-771` (PM: UG 2.0, TEMPLATE 1.3, REV-S13-005, reading guide/project management): **Done — Verified (Self-reviewed)**.
  - `FEAT-85`: **Done — Verified** cho phạm vi P0 Rework 4 (P1 Not Run khung theo `CONF-S13-004` §4.3; khách hàng/reviewer độc lập Pending). `FEAT` chỉ dẫn task con, không thay nghiệm thu khách hàng.
  - `BUG-731..745`: **Verified — Done** (15/15); `BUG-746..760`: **Reserved** (chưa dùng); `REFACTOR-26..30`: Reserved.
- **Việc tiếp theo (không chặn gate P0):**
  - Nghiệm thu khách hàng/reviewer độc lập: **Pending** (Chủ dự án).
  - P1 `AC-S13-004-15, 21, 22, 23` (reservation UI, notification/KPI, workflow mở rộng, data quality/XLSX/camera/Ionic/offline): Not Run khung — backlog PM/Chủ dự án theo `CONF-S13-004` §4.3.
  - Cải thiện UX/API vòng sau: bổ sung `warehouse_id`/`warehouse_code` vào `AgingRowDto` (đề xuất Architect); `period_month` định dạng ngày theo `DES-UI` §7.2; enrich `unlock_approver_name` (P1/TASK-685); disable nút Xuất CSV khi khoảng ngày sai; `TASK-666` môi trường Chủ dự án, `BUG-377` font Core 16px (owner Core/shared C1).
  - **Chưa commit/push**: toàn bộ thay đổi Rework 4 + FIX1 + FIX2 + guide + review nằm ở working tree trên `develop` HEAD `4b4bdda6`; chỉ commit/push khi có chỉ thị riêng của Chủ dự án. Không reset/xóa DB/Redis/volume/container trong suốt quá trình.

## 6. Ghi chú kiểm chứng & giới hạn

- Mọi gate trong review này dựa trên bằng chứng QA/Dev/PM thật: `TR-S13-001` 7.0 §15.1–§15.12, `TP-S13-001` 4.2, `HANDOFF-S13-REWORK4-FIX2-WEB` 0.1, `HANDOFF-S13-REWORK4-FIX2-QA` 0.1, `READ-S13-001` 2.4 §10.10–§10.14; PM đã tự đọc/đếm evidence (`retest2/` 250 file = 243 PNG + 7 dữ liệu; `retest1/` 221; 4+110+114 = 228 file cũ), tự chạy `check-docs`, tự chạy lại `InventoryContractTest`/md5 served/local, kiểm scope/mtime.
- Giới hạn ghi nhận (không chặn P0): QA không chạy lại full backend/Core suite (chỉ `plugins/inventory` 39 test); Mobile là emulation web `390×844` trong shell module; 413 qua UI là bước Not Run (backend test thật assert 413); API Aging thiếu trường kho (dòng trùng nội dung hoàn toàn dùng hậu tố thứ tự xác định theo trang, vẫn duy nhất và ổn định F5/sort/filter); `Q-R4-01/25` Pending không chặn; fixtures QA/Dev còn trong DB QA (không reset).
- Người ký phần kỹ thuật: `sdlc-pm` với tư cách điều phối/gate theo chỉ thị Owner-directed; **không** thay chữ ký khách hàng/reviewer độc lập.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-19 | `sdlc-pm` | Lập gate DoD Rework 4 sau QA `TR-S13-001` 7.0 Pass: đối soát 24 AC (20/20 P0 Pass, 4 P1 Not Run khung), 15/15 bug Verified — Done, 0 Critical/High mở, backend 39/0/0/0 PG/Redis thật, static 18/18, check-docs 0 lỗi, BA 4 vai + benchmark đầy đủ (không cần sửa), UG 2.0/TEMPLATE 1.3/dev guide 0.3/deploy guide 0.4; quyết định **PASS DoD phạm vi P0 (Owner-directed)**; đóng `FEAT-85`/`TASK-761..771` đúng thực tế; nghiệm thu khách hàng/reviewer độc lập **Pending**; không commit/push | **PASS (Owner-directed) — customer/reviewer Pending** |

## 8. Cập nhật addendum Owner-directed 2026-12-19 — `TR-S13-001` 7.1 (phụ lục tài khoản manual test QA local) & chỉ thị commit/PR

| Trường | Giá trị |
| :--- | :--- |
| Nguồn | Chỉ thị trực tiếp Chủ dự án 2026-12-19 trong phiên chính: *"commit và tạo PR đi nhé. để cả thông tin tài khoản test vào TR để mình manual test"* — **Owner-directed**; cho phép commit/push lần này (nhánh `feat/sprint-13-rework4-inventory`, PR tới `develop`) |
| Cập nhật TR | `TR-S13-001` 7.0 → **7.1**: thêm **§17 Phụ lục tài khoản test cho manual test (QA local — Owner-directed 2026-12-19)** gồm 6 tài khoản QA local (`qa-admin@example.com` + `qa4-v1..v4@example.com` + `qa4-neg@example.com`) với password thật đọc từ `.tmp/qa-s22-r3-creds.json`/`.tmp/s13-qa-rework4-state.json`, role claim/userId/roleId/permissions đầy đủ, fixture kho/SKU, hướng dẫn manual test và cảnh báo repo `min3rd/open-erp` **public** (chỉ local QA, không dùng production, nên đổi/xoá sau manual test; không ghi JWT/refresh token/hash/mật khẩu DB); xác minh đăng nhập thật 6/6 HTTP 200 `AUTH_LOGIN_SUCCESS`; ghi chú ngoại lệ secret-scan nhất quán ("0 secret ngoài block QA credentials Owner-directed §17"); thêm dòng lịch sử 7.1. **Không thay đổi verdict Pass/evidence/số liệu §15; không chạy lại QA.** |
| Ảnh hưởng kết luận gate | **Không đổi** — `REV-S13-005` 1.0 vẫn **PASS DoD phạm vi P0 Rework 4 (Owner-directed)**; 20/20 AC P0 Pass, 15/15 bug `BUG-731..745` Verified — Done, 0 Critical/High mở, evidence `retest2/` 243 PNG giữ nguyên; nghiệm thu khách hàng/reviewer độc lập **Pending**; commit/PR theo chỉ thị Owner-directed là bước bàn giao, không phải nghiệm thu khách hàng |
| Ghi chú bảo mật | Ngoại lệ có chủ đích theo chỉ thị trực tiếp Chủ dự án; repo **public** nên thông tin tài khoản trong TR 7.1 công khai trong lịch sử git — chỉ local QA; khuyến nghị đổi/xoá mật khẩu sau khi manual test; không thêm JWT/refresh token/hash/mật khẩu DB |
