# [TP-S13-001] Kế hoạch kiểm thử `plugins/inventory` — Sprint 13 (Rework 5 FOLLOW-UP 2 retest 2026-12-21; bản 5.4 kế hoạch bổ sung 8.5 retest `BUG-787` màn module cuộn được + 22 ảnh f08 trên bundle cuối; giữ lịch sử 1.0–5.3)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S13-001 / Test Plan (Bước 08) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Reviewed (Self-reviewed) / **5.4** / 2026-12-21 — bổ sung **§18 kế hoạch bổ sung 8.5** (retest `BUG-787` theo `HANDOFF-S13-FOLLOWUP2D-DEV` 0.1: matrix 28 màn × 5 viewport `1440×1000`, `1366×768`, `840×700`, `840×560`, `390×844`; tab/subpage; regression `BUG-781..786`; 22 ảnh f08 mới; một TR canonical `TR-S13-001` **8.5** §24); QA đã thực thi, kết quả thật tại TR 8.5 §24 (retest `BUG-787` Pass; 7/7 bug `BUG-781..787` Verified — Done; matrix 140 dòng: 139 Pass / 0 Fail / 1 Not Applicable; tab/subpage 145 bước: 128 Pass / 0 Fail / 17 Not Run; 22 ảnh f08 mới; tổng 179 ảnh, cross-dir md5 0; verdict Pass phạm vi follow-up 2; OBS-8 mới). **5.3 (LỊCH SỬ — 2026-12-21):** bổ sung **§17 kế hoạch bổ sung 8.4** (retest `BUG-786` trên bundle cuối `e402d8f6…`: kho & SKU × Desktop `1440×1000`, `840×700` + Mobile `390×844`; chạy lại F01–F07 + chụp lại 100% ảnh follow-up 2 để thay 12 ảnh trùng md5 evidence cũ, thêm 8 ảnh `BUG-786`; cross-dir md5 overlap 0; một TR canonical `TR-S13-001` **8.4** §22 cập nhật + §23); QA đã thực thi, kết quả thật tại TR 8.4 §23 (retest `BUG-786` Pass 6/6 tổ hợp; 6/6 bug `BUG-781..786` Verified — Done; 7 flow/121 bước: 118 Pass / 0 Fail / 0 Observed / 3 Not Run; 157 ảnh mới trên bundle cuối, 142 md5 duy nhất, cross-dir 0; verdict Pass phạm vi follow-up 2). **5.2 (LỊCH SỬ — 2026-12-21):** bổ sung **§16 kế hoạch retest follow-up 2** (retest 5 bug `BUG-781..785`, Dual-Mode mở rộng `1440×1000`/`390×844`/`768×700`/`840×700`/`900×800`/`911×433`/`900×450`/`860×440`/`800×420`/`390×420`, request tracker 0 request list, hồi quy consumer `app-pagination` + end-to-end, evidence mới `followup2-2026-12-21/`, một TR canonical `TR-S13-001` **8.3** §22); QA đã thực thi, kết quả thật tại TR-S13-001 8.3 §22 (7 flow/121 bước: 117 Pass / 0 Fail / 1 Observed / 3 Not Run; 5/5 bug Verified — Done; 149 ảnh mới; verdict Pass phạm vi follow-up 2); **5.1 (LỊCH SỬ — 2026-12-19):** bổ sung §15 kế hoạch retest FIX1 Rework 5 (retest 13 bug `BUG-767..779`, chạy lại 12 flow `R5-F01..R5-F12` với kỳ vọng FIX1, `AC-S13-005-01..12`, hồi quy static/i18n/backend/API/docs, AC-12(e) guide 3.0, evidence mới `rework5-fix1-2026-12-19/`, một TR canonical `TR-S13-001` **8.1** §19); **5.0 (lịch sử):** bổ sung §13 kế hoạch kiểm thử Rework 5 (kết quả 8.0 §18 Fail, 13 bug Open). Giữ lịch sử 5.1/5.0/4.0–4.2 và 1.0–3.1. |
| Owner / reviewer | `sdlc-qa` / PM (`TASK-782` / `REV-S13-006` dự kiến cho Rework 5/FIX1; `REV-S13-005` / `TASK-771` cho Rework 4; `REV-S13-003` lịch sử Rework 2) |
| Đầu vào | **Follow-up 2 bổ sung 8.5 (2026-12-21, bản 5.4):** [BUG-787](../07_items/BUG-787_module_screens_content_clipped_without_scroll.md) 0.2 · [HANDOFF-S13-FOLLOWUP2D-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2D-DEV.md) 0.1 · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [HANDOFF-S13-FOLLOWUP2-QA](../07_items/00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.5 §24**. **Follow-up 2 bổ sung 8.4 (lịch sử, 2026-12-21, bản 5.3):** [BUG-786](../07_items/BUG-786_row_menu_button_context_menu_closes_on_scroll.md) 0.2 · [HANDOFF-S13-FOLLOWUP2C-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2C-DEV.md) 0.1 · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.4 §22 + §23** (kết quả thật). **Follow-up 2 (2026-12-21, bản 5.2 — lịch sử):** [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [HANDOFF-S13-FOLLOWUP2-QA](../07_items/00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 · [HANDOFF-S13-FOLLOWUP2-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2-DEV.md) 0.1 · [HANDOFF-S13-FOLLOWUP2B-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 · [BUG-781](../07_items/BUG-781_table_footer_pagination_left_clustered.md) · [BUG-782](../07_items/BUG-782_settings_layout_menu_missing_768_1023.md) · [BUG-783](../07_items/BUG-783_inventory_table_footer_clipped_low_viewport.md) · [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) · [BUG-785](../07_items/BUG-785_drawer_tab_interactions_reload_list.md) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.3 §22** (kết quả thật). **Lịch sử Rework 2:** [00_READING_GUIDE.md](../00_READING_GUIDE.md) §8/§8.1 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-01`..`AC-23`) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) **0.4** · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5** §11–§12 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.1 · [TASK-665](../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md) · BUG-365..372 · REFACTOR-13 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 3.1 (đối chiếu lịch sử). **Rework 4 (hiện hành):** [00_READING_GUIDE.md](../00_READING_GUIDE.md) **1.9** §10.9 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) **0.1** (24 AC: 20 P0 + 4 P1) · [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 · [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (§8 ID, §9 QA hooks) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [HANDOFF-S13-REWORK4-QA](../07_items/00_HANDOFF-S13-REWORK4-QA.md) 0.1 · [HANDOFF-S13-REWORK4-BE](../07_items/00_HANDOFF-S13-REWORK4-BE.md) 0.1 · [HANDOFF-S13-REWORK4-WEB](../07_items/00_HANDOFF-S13-REWORK4-WEB.md) 0.1 · [TASK-768](../07_items/TASK-768_dev_backend_rework4.md) · [TASK-769](../07_items/TASK-769_dev_web_ui_rework4.md) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **5.0** (kết quả thật). **Rework 5 FIX1 (lịch sử):** [HANDOFF-S13-REWORK5-FIX1-QA](../07_items/00_HANDOFF-S13-REWORK5-FIX1-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1-WEB](../07_items/00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1-BE](../07_items/00_HANDOFF-S13-REWORK5-FIX1-BE.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §3 (`AC-S13-005-01..12`) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.0 §18** (Fail, nguồn 13 bug) · [BUG-767](../07_items/BUG-767_mobile_nav_query_param_conflict_settings_inventory.md)..[BUG-779](../07_items/BUG-779_core_sample_records_mobile_touch_targets_under_40.md) · [TASK-781](../07_items/TASK-781_qa_tr_canonical_rework5.md) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.1 §19** (kết quả thật FIX1) |
| Đọc trước / đọc tiếp | Dev handoff (BUG-373..377) · Rework 4: [HANDOFF-S13-REWORK4-QA](../07_items/00_HANDOFF-S13-REWORK4-QA.md) 0.1, [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1, [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2, [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 / **TR-S13-001 5.0 §12** (một TR canonical duy nhất, đã cập nhật kết quả thật; kế hoạch Rework 4 tại §10 dưới đây) |

> **Bản 5.4 (HIỆN HÀNH — kế hoạch bổ sung 8.5; kết quả thật tại TR-S13-001 8.5 §24):** bổ sung §18 theo `TASK-787` / `BUG-787` 0.2 / `HANDOFF-S13-FOLLOWUP2D-DEV` 0.1: retest `BUG-787` (màn module bị cắt nội dung không scroll) trên bundle cuối `ba0f7cc0…` — matrix 28 màn × 5 viewport, tab/subpage, regression `BUG-781..786`, 22 ảnh f08 mới; QA đã thực thi, kết quả thật tại TR 8.5 §24 (retest `BUG-787` Pass; 7/7 bug `BUG-781..787` Verified — Done; matrix 139 Pass / 0 Fail / 1 N/A; tab/subpage 128 Pass / 0 Fail / 17 Not Run; 22 ảnh f08 mới, tổng 179 ảnh cross-dir 0; verdict Pass phạm vi follow-up 2; OBS-8 mới); giữ nguyên §1–§17, lịch sử 1.0–5.3 và evidence cũ (thư mục cũ không sửa).
>
> **Bản 5.3 (LỊCH SỬ — kế hoạch bổ sung 8.4; kết quả thật tại TR-S13-001 8.4 §22 + §23):** bổ sung §17 theo `TASK-787` / `BUG-786` 0.2 / `HANDOFF-S13-FOLLOWUP2C-DEV` 0.1: retest `BUG-786` (nút `...` mở context menu giữ mở, đúng vị trí, đủ 6/7 mục, focus/Arrow/Escape/click ngoài/cuộn nền/chuột phải, Xem chi tiết đúng drawer, 0 cuộn bảng, 0 write/console) trên bundle cuối `e402d8f6…`; chạy lại F01–F07 + chụp lại toàn bộ ảnh `followup2-2026-12-21/` (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt, thêm 8 ảnh `BUG-786`; cross-dir md5 overlap 0); QA đã thực thi, kết quả thật tại TR 8.4 §22/§23 (retest `BUG-786` Pass 6/6 tổ hợp; 6/6 bug `BUG-781..786` Verified — Done; 118 Pass / 0 Fail / 0 Observed / 3 Not Run; 157 ảnh mới; verdict Pass phạm vi follow-up 2); giữ nguyên §1–§16, lịch sử 1.0–5.2 và evidence cũ (thư mục cũ không sửa).
>
> **Bản 5.2 (LỊCH SỬ — kế hoạch retest follow-up 2; kết quả thật tại TR-S13-001 8.3 §22):** bổ sung §16 kế hoạch retest follow-up 2 theo `TASK-787` / `HANDOFF-S13-FOLLOWUP2-QA` 0.1: retest 5 bug `BUG-781..785` (footer trái–phải, rail/menu layout tổng 768–1023px, footer trọn viewport thấp, bản đồ Leaflet tile Esri thật + Photon + V1 read-only + offline, 0 request list khi thao tác drawer/tab), viewport Dual-Mode mở rộng, hồi quy consumer `app-pagination` + end-to-end Desktop/Mobile, evidence mới chỉ `08_testing/evidence/followup2-2026-12-21/` (ảnh mới 100%, không tái dùng ảnh cũ), một TR canonical `TR-S13-001` **8.3** §22; QA đã thực thi, kết quả thật tại TR 8.3 §22 (7 flow/121 bước: 117 Pass / 0 Fail / 1 Observed / 3 Not Run; 5/5 bug Verified — Done; 149 ảnh mới; backend 49/49; check-docs đạt); giữ nguyên toàn bộ §1–§15, lịch sử 1.0–5.1 và evidence cũ.
>
> **Bản 5.1 (LỊCH SỬ — kế hoạch retest FIX1 Rework 5; kết quả thật tại TR-S13-001 8.1 §19):** bổ sung §15 kế hoạch retest FIX1 Rework 5 theo `HANDOFF-S13-REWORK5-FIX1-QA` 0.1: retest 13 bug `BUG-767..779`, chạy lại 12 flow `R5-F01..R5-F12` (cập nhật kỳ vọng theo thay đổi có chủ đích FIX1), bảng verdict `AC-S13-005-01..12`, hồi quy static/i18n/backend/API/docs và AC-12(e) user guide 3.0; evidence mới chỉ `08_testing/evidence/rework5-fix1-2026-12-19/`; giữ nguyên toàn bộ §1–§14, lịch sử 1.0–5.0 và evidence cũ.
>
> **Bản 5.0 (LỊCH SỬ — kế hoạch Rework 5; kết quả thật tại TR-S13-001 8.0 §18):** bổ sung §13 kế hoạch Rework 5 theo `CONF-S13-005` §3 (`AC-S13-005-01..12`) + 10 yêu cầu người dùng: nav/tab phân tầng, home theo vai, bản đồ kho, lưới khu/kệ/ô, spacing detail, footer bảng + mặc định 100 bản ghi, mã + tên, validation 1 nơi, phiên refresh/sliding/rotation, mobile settings off-canvas; evidence mới chỉ `08_testing/evidence/rework5-2026-12-19/`; giữ nguyên toàn bộ §1–§12 và lịch sử 1.0–4.2.
>
> Kế hoạch này mô tả **cách kiểm chứng rework 2**; kết quả thực sẽ nằm trong [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 4.1 (cập nhật tại chỗ từ 4.0). DES-UI 0.5 **ghi đè** đánh giá PASS của TR 3.1 / REV-S13-002 1.0 về trải nghiệm (không đổi scope/AC/contract). Ảnh TR 3.1 là ảnh thật/đúng route nhưng **vô hiệu làm bằng chứng** (assert URL dùng `includes()` lỏng + bỏ qua badge gập dòng/khoảng trống). Không tự đánh Pass khi chưa chạy browser.
>
> **Bản 3.1 (chuẩn bị TR 4.1):** tách dataset sticky khỏi FL-06 (§1.3), chỉ áp tiêu chí `>=40px` cho mobile (§3 dòng 7), yêu cầu vùng cuộn mobile `clientHeight >= 120px` và resize 720 vẫn `>0` (§3 dòng 1–3), pageThrough toàn bộ dòng kiểm kê (§3/§5 FL-06) và chờ mobile tap ổn định mà **không tự ép Pass** (§5 FL-01/02/03/08). Chưa có kết quả chạy mới; mọi luồng vẫn `Not Run` ở bản 4.1 cho tới khi Dev xong BUG-373..377 và QA chạy lại.

## 1. Baseline, môi trường và dữ liệu thật

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD **`f5bbe582`** + working tree rework 2 (Developer sửa code song song; QA **không commit/push**, không đụng file code). Backend runtime `:8088` (`/q/health` = 200); web dev `:4200`; PostgreSQL 16 thật — QA DB `openerp_qa_s13`, test DB `openerp_test_s13`; Redis thật `localhost:6379`. **Không H2/mock DB/mock API.**
- **Tài khoản/tenant QA:** tenant `42b58388-17a7-4258-8f57-e36d98477c09`; user QA `qa-s13-inventory@example.com` (`TENANT_ADMIN`); fixture user thứ hai cho SoD `qa-s13-checker@example.com` (tạo bằng SQL **chỉ bảng user fixture**, không phải dữ liệu nghiệp vụ; đăng nhập thật 200).
- **Chiến lược seed nghiệp vụ (chỉ qua API/UI, không insert trực tiếp bảng nghiệp vụ):**
  1. `node scripts/qa/inventory-rework2-seed.mjs phase1`: `KHO-BD`, `KHO-CT`; SKU `SP-003` (`LOT_EXPIRY`), `SP-004` (`NONE`, `min_qty=1000`).
  2. FL-01 UI: Desktop tạo `KHO-HCM` + `SP-001`; Mobile tạo `KHO-HN` + `SP-002`.
  3. **Phase nghiệp vụ (FL-01..FL-12) — dataset gọn:** `inventory-rework2-seed.mjs phase1/phase2` giữ receipt POSTED cho tồn (`SP-001` 20; `SP-003` `LOT-NEAR` 10 / `LOT-FAR` 10; `SP-004` 5), receipt `READY_TO_RECEIVE` cho FL-03, issue DRAFT cho FL-04, transfer `TWO_STEP` cho FL-05, stocktake blind DRAFT do checker B tạo + phiên SoD do QA tạo cho FL-06, audit `PUT`/`PATCH` kho + SKU, reservation create/release. **KHO-HCM phải có ≤20 dòng tồn** để phiên kiểm kê FL-06 không bị phình (BUG-375). Script có guard `BUSINESS_DATASET_GUARD`: nếu KHO-HCM đang có nhiều hơn 20 dòng (ví dụ 38 dòng từ bulkseed ad-hoc `PN-QA-VIS-SEED-01..32` của TR 4.0) thì **abort** — cần reset QA DB / gỡ các receipt cũ bằng bước DB được PM duyệt (ngoài write scope QA), không seed chồng lên tenant bẩn. Guard ghi `.tmp/s13-rework2-seed.log`.
  4. **Phase sticky riêng (FL-13) — tách hẳn khỏi FL-06:** `inventory-rework2-seed.mjs sticky` tạo warehouse `KHO-VIS` + SKU `SP-VIS` (`LOT_EXPIRY`) riêng, post **32 receipt thật** `PN-VIS-SEED-01..32` với lot `LOT-VIS-01..32` → **≥30 dòng tồn trên đúng SKU/kho riêng**, chỉ dùng để đo sticky (DES-UI §11.2). Vì các dòng này nằm ở `KHO-VIS` (không phải `KHO-HCM`), chúng **không làm đổi dòng kiểm kê đang test**; script log số dòng KHO-VIS/KHO-HCM trước–sau và abort nếu có rò rỉ (`STICKY_DATASET_LEAK`) hoặc KHO-HCM vượt 20. Chi tiết tại `.tmp/s13-rework2-sticky-seed.log` + `state.stickyDataset` trong `.tmp/s13-rework2-seed-state.json`. Browser FL-13 đọc `stickyDataset.warehouseId` và mở `/stock?size=100&warehouse_id=KHO-VIS`; thiếu state → step Fail, không tự đo trên dataset nghiệp vụ.
  5. FL-12/FL-13: API contract + số đo thị giác; đọc `inventory_lineage`/ledger read-only qua SQL để đối chiếu. Thứ tự chạy: `phase1` → FL-01 UI → `phase2` → `sticky` → FL-02..FL-13.
- **Script QA mới (rework2, không ghi đè rework 1):** `scripts/qa/inventory-rework2-seed.mjs` (`phase1`/`phase2`/`sticky`), `inventory-rework2-browser.mjs`, `inventory-rework2-api-check.mjs`, `inventory-rework2-static-check.mjs`, `inventory-rework2-build-tr.mjs`. State/log/json: `.tmp/s13-rework2-*` (có `s13-rework2-sticky-seed.log` cho dataset tách và `s13-rework2-mobile-click.log` cho call log tap mobile); ảnh: `08_testing/evidence/rework2-2026-12-16/`. Mọi script đã qua `node --check` ở bước chuẩn bị 3.1.
- **Frontend test:** Playwright (`e2e/node_modules/playwright`), selector `#id` theo DES-UI 0.5 §7; Dual-Mode Desktop `1440×1000` và Mobile emulation `390×844` (isMobile/hasTouch); mỗi bước assert DOM/URL/text/API + chụp **full-viewport**; 0 raw key, 0 emoji, 0 `console.error`, `scrollWidth <= innerWidth`, touch **plugin-owned** `>=40px` mobile, F5/Back/Forward.

## 2. Route đúng số nhiều & assertion (bắt buộc)

| Route Deep-link | Màn hình | Prefix stable ID |
| :--- | :--- | :--- |
| `/apps/inventory/warehouses` | Kho & Zone/Rack/Bin | `inventory-warehouse-*` |
| `/apps/inventory/skus` | SKU & Multi-UoM | `inventory-sku-*` |
| `/apps/inventory/stock` | Tồn 5 chỉ số | `inventory-stock-*` |
| `/apps/inventory/receipts` | Nhập kho | `inventory-receipt-*` |
| `/apps/inventory/issues` | Xuất kho / picking (`?strategy=FEFO\|FIFO\|SERIAL`) | `inventory-issue-*` |
| `/apps/inventory/transfers` | Chuyển kho | `inventory-transfer-*` |
| `/apps/inventory/stocktakes` | Kiểm kê | `inventory-stocktake-*` |
| `/apps/inventory/stock-card` | Thẻ kho | `inventory-stock-card-*` |
| `/apps/inventory/reports` | Báo cáo XNT/Aging | `inventory-report-*` |
| `/apps/inventory/period-locks` | Khóa kỳ | `inventory-period-*` |

- **Cấm** dùng `/warehouse` (số ít): `screenFromUrl()` rơi về `/stock` (BUG-370). Ảnh chẩn đoán `inventory-warehouse-{desktop,mobile}.png` bị **loại** khỏi baseline.
- **Assertion URL:** tách pathname, lấy segment đầu sau `/apps/inventory/`, so sánh **đúng segment** (`=== 'warehouses'`). **Cấm** `url.includes('warehouse')` lỏng (khớp nhầm `/warehouses` → false Pass). Deep-link/F5/Back/Forward phải khôi phục đúng màn.

## 3. Tiêu chí nhìn thấy được phải có số đo (DES-UI 0.5 §11/§12.2)

| # | Tiêu chí | Số đo / cách chạy | Kết quả chấp nhận |
| :-- | :--- | :--- | :--- |
| 1 | Bảng/footer phủ vùng nội dung | `.inventory-table-scroll.clientHeight`, `bottomGapPx`, `tableHeightRatioOfViewport`; resize `1440×1000 → 1440×720` (mobile `844 → 720`) | chiều cao vùng bảng đổi theo `flex-1`, không còn ~478px trống; footer dính dưới; **mobile `clientHeight >= 120px`** và sau resize 720 **vẫn `> 0`** (45px/0px của BUG-374 bị từ chối). Expected/actual ghi rõ vào `visual-metrics.json` (`expected`/`actual` theo mode) |
| 2 | Sticky đo bằng **cuộn thật** | `scrollTop` tăng `>=60px` trên `.inventory-table-scroll` (duy nhất), `headDeltaTop`, `footDeltaTop`; ảnh trước/sau cuộn cùng bước | `verdict=sticky-ok` **kèm** `scrolledBy>=60`, `|headDeltaTop|<=1`, `|footDeltaTop|<=1`; từ chối `inconclusive-no-scroll-region` / `header-scrolls-away`. Sticky chỉ Pass khi vùng cuộn có nghĩa (**mobile `clientHeight >= 120px`**) — không chấp nhận verdict `ok` trên vùng 45px |
| 3 | Có dữ liệu để cuộn | `rowCount>=30`, `scrollHeight > clientHeight` (`size=100`) trên **dataset sticky riêng** `/stock?size=100&warehouse_id=KHO-VIS` (`state.stickyDataset`) | không chấp nhận scroll bằng 0; FL-06 dùng dataset nghiệp vụ ≤20 dòng, không trộn dòng sticky |
| 4 | Tab strip mobile | `tabStrip.scrollWidth/clientWidth`, vu tới `#inventory-navbar-tab-period-locks` | không cắt chữ, bấm được tab cuối, `overflowPx=0` |
| 5 | Ô/badge 1 dòng | `wrappedCellCount`, `badgeMultiLineCount`, ellipsis + `title` đầy đủ | `0` ô gập, `0` badge gập dòng, ID cell/badge giữ nguyên |
| 6 | Font & viền | `fontSize` của `th/td/button/input`, `borderRadius` | `th` 12px (không 10px), ô text sans-serif, button 12px cả 2 mode (chỉ hitbox phình trên mobile), góc `0px/rounded-sm` |
| 7 | Safe-area & touch | `safeArea.cssRuleMentions`, `paddingBottom`, `touchTargets.under40Count/untaggedCount` trong `#inventory-root` | rule `env(safe-area-inset-bottom,0px)` hiện diện (khi inset=0 ghi rõ); plugin-owned `>=40px` & có `#id` ổn định **CHỈ mobile**; **desktop bỏ assertion `under40Count`, ghi `N/A — high-density 36px có chủ đích`** (BUG-377 §4, DES-UI §12.2 #3); Core 28×28 = C1, N/A |
| 8 | FEFO/FIFO i18n + strategy URL | `strategySelect.optionLabels/rawAsciiLabels`; đổi strategy → URL `?strategy=` → F5/Back/Forward | nhãn tiếng Việt có dấu, **0 raw ASCII**; URL giữ giá trị sau F5/Back/Forward |
| 9 | Stable ID | `stableIds.unknownIndexIds/duplicateIds` | không `unknown-<index>`, không ID trùng, giữ toàn bộ ID §7 |
| 10 | i18n / console | `text.rawKeys/emoji`, `errors[]` | `0 raw key`, `0 emoji`, `0 console.error`, tiếng Việt có dấu |
| 11 | Kiểm kê đủ dòng (FL-06) | `GET /stocktakes/{id}/lines?size=200` **pageThrough mọi trang**, so `counted_qty` toàn bộ | số dòng API = số ô đã nhập = số `counted_qty` khớp; không đánh Pass khi chỉ 20 dòng đầu; blind vẫn ẩn `system_qty` ở mọi dòng (BUG-375) |
| 12 | Tap mobile ổn định (FL-01/02/03/08) | `waitTapReady` (scrollIntoView + hit-test không bị overlay chặn) trước khi bấm row-menu/nút drawer; `.tmp/s13-rework2-mobile-click.log` | chờ DOM ổn định rồi chạm thường (không `force`); nếu vẫn bị chặn → **Fail kèm call log**, không tự ép Pass (BUG-373/376) |

Số đo ghi `.tmp/s13-rework2-visual-metrics.json` (luồng **FL-13**, chạy `inventory-rework2-browser.mjs one fl13` hoặc `flows`). Các grep tĩnh (`static-check.log`) chỉ là kiểm chứng **bổ trợ**, không thay ảnh/số đo.

## 4. Phạm vi kiểm chứng P0 / P1 / Carry-over

| Mức | Nội dung | Cách kiểm | Kết quả ghi trong TR 4.0 |
| :--- | :--- | :--- | :--- |
| **P0 backend** | AC-01..15, AC-17 (API), AC-20 (backend), AC-21 (SoD+audit) | `mvn -f plugins/pom.xml -pl inventory test` + `inventory-rework2-api-check.mjs` trên PG/Redis thật; **contract không đổi** | Pass/Fail theo log thật; không H2/mock |
| **P0 UI rework 2** | AC-18/19/20 (trọng tâm) + AC-03/04/05/08/10/11/13/15/21: bố cục/sticky/mobile/typography/drawer/route/i18n + 12 luồng FL-01..12 | Playwright Dual-Mode, route số nhiều, ảnh từng bước + FL-13 metrics; dataset tách (§1.3–1.4), tap mobile chờ ổn định (§3 #12) | Not Run → Pass/Fail sau khi Dev xong BUG-373..377; defect ghi TR |
| **P1 — KHÔNG code** | AC-16 notification, AC-17 workflow callback, AC-21 workflow DOA, AC-22 form động, AC-23 document-template | Đối chiếu phạm vi | `Not Run` kèm owner/đích backlog |
| **UI To Do / carry-over** | Mobile Ionic `inventory-m-*`, export binary thật, cột Giá vốn UI, reservation UI, `view` grouping, scheduler wired, audit writer VOUCHER/STOCKTAKE/PERIOD, Core `warehouse_ids` | Đối chiếu handoff/code/API | `Not Run`/limitation, không Pass |
| **Dependency C1 (ngoài write scope plugin)** | sidebar 218px, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, icon/count/underline `app-tab-strip`, stat-card, hook padding `app-drawer` | Ghi nhận quá trình đo | Pending/Blocker cho PM; không tính Done cho inventory |

## 5. Luồng end-to-end, số bước, ảnh và trạng thái rework 2

Mỗi luồng chạy thật cả Desktop và Mobile; mỗi bước có actual/expected/kết quả và ảnh full-viewport trong TR 4.0. **Cột "Trạng thái rework 2" là `Not Run` cho đến khi chạy lại sau khi Dev sửa xong** — không kế thừa Pass của TR 3.1.

| Flow | Luồng | AC chính | Trạng thái rework 2 |
| :--- | :--- | :--- | :--- |
| FL-01 | Master data: Kho + SKU (tạo, lọc, sort, cột, context menu, drawer, F5/Back/Forward) — route `/warehouses`, `/skus` | AC-03, AC-18, AC-19 | Not Run |
| FL-02 | Tồn 5 chỉ số, tabs, lọc below_min/near_expiry/q, phân trang, context menu, audit drawer | AC-04, AC-18, AC-19, AC-21 | Not Run |
| FL-03 | Nhập kho: enrichment, lọc/sort, drawer lines, thực nhận một phần + backorder | AC-05, AC-18, AC-19 | Not Run |
| FL-04 | Xuất kho: `/issues/{id}/lines`, FEFO/FIFO (`labelKey`), nhặt hàng, actual_qty, ghi sổ; strategy → URL | AC-08, AC-18, AC-19 | Not Run |
| FL-05 | Chuyển kho 2 bước: cột mã kho, dispatch `IN_TRANSIT`, receive `POSTED` | AC-10, AC-18, AC-19 | Not Run |
| FL-06 | Kiểm kê: blind count, lưu đếm, review, approve, SoD 403 — **dataset nghiệp vụ ≤20 dòng; pageThrough `size=200` mọi dòng, so `counted_qty` toàn bộ, giữ invariant blind** | AC-11, AC-21, AC-18, AC-19 | Not Run |
| FL-07 | Khóa/mở kỳ: tạo kỳ, badge, thiếu/sai checker, SoD, checker hợp lệ | AC-13, AC-21, AC-18, AC-19 | Not Run |
| FL-08 | Thẻ kho: URL filter, đối chiếu tồn, lọc/sort/F5, context menu | AC-15, AC-18, AC-19 | Not Run |
| FL-09 | Báo cáo XNT + aging + export param; error strip i18n chỉ khi có lỗi | AC-15, AC-18, AC-19 | Not Run |
| FL-10 | Audit & lineage: 3 tab, timeline thật, F5 auditTab, empty state | AC-21, AC-18, AC-19 | Not Run |
| FL-11 | Dual-Mode consistency 10 màn route số nhiều: 0 overflow/raw key/emoji, nav 10 tab, touch >=40px | AC-18, AC-19, AC-20 | Not Run |
| FL-12 | Backend/API thuần + ảnh UI dữ liệu thật (contract không đổi) | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 | **Backend/API đã chạy ở bước chuẩn bị (xem §7); browser sau** |
| **FL-13 (mới)** | **Đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy-url — chỉ trên dataset sticky KHO-VIS/SP-VIS; touch `>=40px` mobile-only, desktop `N/A`; mobile scroll `>=120px` & resize 720 `>0`** | AC-18, AC-19, AC-20 | Not Run |

## 6. Ảnh đối chứng (bắt buộc, TASK-665)

Thư mục `08_testing/evidence/rework2-2026-12-16/`, kèm `image-manifest.json` (nguồn, viewport **thật** đọc từ PNG IHDR, live/historical):

| Loại | File | Nhãn trong TR |
| :--- | :--- | :--- |
| Baseline route đúng số nhiều | `baseline-inventory-stock-{desktop,mobile}.png`, `baseline-inventory-warehouses-real-{desktop,mobile}.png` | Live capture HEAD `f5bbe582`, **trước sửa**, dùng đối chiếu trước/sau |
| Ảnh TR 3.1 (lịch sử) | `historical-tr31-danh-muc-kho-desktop.png` | Ảnh thật/đúng viewport nhưng **vô hiệu làm bằng chứng** |
| Sprint chuẩn S05/S07/S12 | `reference-s05-catalog-{desktop,mobile}.png`, `reference-s07-employee-{desktop,mobile}.png`, `reference-s12-office-{desktop,mobile}.png` | **Historical, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA) |
| Bị loại | `inventory-warehouse-{desktop,mobile}.png` (trong `evidence/diagnosis-2026-12-16/`) | Sai route số ít → fallback `/stock` (BUG-370) |

Khi chạy browser, QA chụp thêm `after-*` cùng route + viewport và nhúng **toàn bộ** ảnh vào TR 4.0 kèm caption route/viewport/timestamp/nguồn. Không chụp ảnh chức năng rời rạc; không ảnh giả.

## 7. Kiểm chứng bổ trợ đã chạy ở bước chuẩn bị (2026-12-16)

| Hạng mục | Lệnh | Kết quả thật | Log |
| :--- | :--- | :--- | :--- |
| Backend JUnit/RestAssured PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` | **25 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-rework2-backend-test.log` |
| API contract (không đổi) | `node scripts/qa/inventory-rework2-api-check.mjs` | **46 PASS / 0 FAIL**; 4 envelope, issue lines + fake 404, pagination/pageThrough `audit 16/16`, enrichment, unlock 5 ca, export CSV, lineage/ledger `501=501`, audit writer PATCH SKU +2, `q` 6→2 | `.tmp/s13-rework2-api-check.log/json` |

> Hai lệnh trên **chứng minh backend/contract ổn**, không thay thế browser QA. Trạng thái UI rework 2 vẫn `Not Run` cho đến khi Dev xong code và QA chạy FL-01..FL-13. Không có blocker từ backend/API ở thời điểm chuẩn bị.

### 7.1 Kế hoạch chạy TR 4.1 (sau khi Developer xong BUG-373..377)

Bản 3.1 **chỉ chuẩn bị script/dataset**; không chạy browser, không sửa TR, không commit/push. Trình tự khi nhận gói QA riêng:

1. **Tiền điều kiện Dev:** BUG-373 (row-menu mobile), BUG-374 (vùng cuộn mobile), BUG-375 (pageThrough dòng kiểm kê), BUG-376 (nút drawer mobile), BUG-377 (ID/font mobile) ở trạng thái Fixed/Verification; baseline mới ghi rõ commit/working tree + md5 bundle. Kiểm `/q/health`=200, web `:4200`=200, PG/Redis thật.
2. **Dọn dataset:** reset QA DB hoặc gỡ (bước DB được PM duyệt) 32 receipt ad-hoc `PN-QA-VIS-SEED-01..32` của TR 4.0 để KHO-HCM có ≤20 dòng tồn; nếu guard `BUSINESS_DATASET_GUARD_FAIL` vẫn bắn thì **dừng**, báo PM — không seed chồng.
3. **Seed tách:** `node scripts/qa/inventory-rework2-seed.mjs phase1` → FL-01 UI → `... phase2` (kiểm log guard) → `... sticky` (kiểm `KHO-VIS >=30` dòng, KHO-HCM không đổi, `state.stickyDataset` có `warehouseId`). `node --check` lại cả 5 script trước khi chạy.
4. **Chạy browser:** `...browser.mjs fl01`, rồi `...browser.mjs one fl06`, `...browser.mjs one fl13`, cuối cùng `...browser.mjs flows` (hoặc từng luồng). Kiểm `.tmp/s13-rework2-mobile-click.log`: mọi tap có `ok=true` mới được tính Pass; tap `timedOut=true` mà step vẫn Fail thì giữ Fail. `visual-metrics.json` phải có `expected`/`actual` và `touchCriterion.desktop.result = N/A — high-density 36px có chủ đích`.
5. **Cập nhật TR:** gói QA riêng cập nhật **cùng file** `01_TR-S13-001_inventory_acceptance.md` tại chỗ `4.0 → 4.1`, giữ mọi lần Fail cũ trong lịch sử, nhúng toàn bộ ảnh full-viewport mới, ghi bug còn mở; **không tạo TR thứ hai**. Verdict do kết quả thật quyết; QA không ký thay PM/khách hàng. Gate: 0 Critical/High mở mới được phép sign-off.

> Lưu ý cho gói TR: `inventory-rework2-build-tr.mjs` hiện vẫn ghi "sticky chỉ Pass khi `sticky-ok` kèm `scrolledBy>=60`" — cần chỉnh thêm điều kiện `clientHeight>=120` (mobile) + touch mobile-only khi sinh bản 4.1. Gói chuẩn bị này **không sửa** build-tr/TR.

## 8. Ma trận AC → flow → bằng chứng

| AC | Flow liên quan | Kỳ vọng chính |
| :--- | :--- | :--- |
| AC-01..02 | FL-12, backend | Tenant isolation, 4 envelope, 25 entity registry, 0 REST liên plugin |
| AC-03 | FL-01, backend G2 | Kho/SKU/UoM, 3 tracking mode; drawer chi tiết read-only |
| AC-04 | FL-02, FL-12, backend G3 | 5 chỉ số, `available=on_hand-reserved`, ledger sum; view grouping Not Run |
| AC-05 | FL-03, backend G4 | Nhập kho, QC, backorder |
| AC-06..07 | Backend suite | Concurrency 10→1, release/cancel trả available; scheduler wired Not Run |
| AC-08..09 | FL-04, backend | FEFO/FIFO/serial, chặn âm kho; `labelKey` + strategy URL (FL-13) |
| AC-10 | FL-05, backend | Chuyển 2 bước, in-transit bảo toàn |
| AC-11 | FL-06, backend | Blind count ẩn system, gain/loss; SoD approve |
| AC-12..13 | Backend, FL-07, API check | Ledger bất biến, đảo phiếu, khóa/mở kỳ + SoD |
| AC-14 | Backend, FL-12 | AVCO, che `unit_cost`/`stock_value` |
| AC-15 | FL-08, FL-09, FL-12, API check | Thẻ kho, XNT đối chiếu, export CSV; export binary UI Not Run |
| AC-16 | — | P1 Not Run |
| AC-17 | API check, backend contract; workflow callback Not Run | 4 khuôn mẫu, DTO, ResponseKey |
| **AC-18** | **FL-01..FL-13 (trọng tâm FL-13)** | **Sticky đo thật, ẩn/hiện/đổi cột, phân trang, URL/F5/Back/Forward, bố cục phủ viewport** |
| **AC-19** | **FL-01/04/08/10/11/13, static check** | **Anti-Modal, route số nhiều + đúng segment, FEFO/FIFO `labelKey`, 100% i18n vi/en, 0 emoji** |
| **AC-20** | **Backend suite, FL-11, FL-12, FL-13** | **25 test PG/Redis thật; Dual-Mode + ảnh + số đo; 0 console.error** |
| AC-21 | FL-06, FL-07, FL-10, API check, backend | SoD 403; audit 3 tab + pageThrough; PATCH SKU status có audit |
| AC-22 | — | P1 Not Run |
| AC-23 | — | P1 Not Run |

## 9. Điều kiện kết quả & sign-off

- **Pass/Fail/Blocked/Not Run:** Pass chỉ khi có baseline + lệnh/step thật + actual khớp expected + log/ảnh/số đo; Fail khi actual khác expected (ghi bug riêng `07_items/BUG-<n>_*.md`); Blocked khi môi trường chặn; Not Run khi chưa/chắc chắn không thực thi (P1/To Do) kèm owner.
- **Canonical TR:** mọi lần chạy/retest cập nhật duy nhất `01_TR-S13-001_inventory_acceptance.md` **tại chỗ**, tăng `4.0 → 4.1` ở gói QA riêng, giữ lịch sử (kể cả các lần Fail 4.0); ảnh/log nhúng trong TR. `inventory-rework2-build-tr.mjs` ghi vào **cùng file**, không tạo report thứ hai. Bản 3.1 này **không chạy QA, không ký TR**.
- **Gate:** QA không tự ký Done/Approved thay PM/khách hàng; không đóng Sprint khi còn `Critical`/`High` mở. Verdict TR 4.0 do kết quả thật quyết, không điền sẵn Pass.

## 10. Kế hoạch kiểm thử Rework 4 (2026-12-18, bản 4.0 — đã thực thi, kết quả thật tại TR-S13-001 5.0 §12)

> Bản 4.0 bổ sung kế hoạch kiểm thử **Rework 4** theo [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 và work order [HANDOFF-S13-REWORK4-QA](../07_items/00_HANDOFF-S13-REWORK4-QA.md) 0.1; giữ nguyên toàn bộ nội dung Rework 2 (1.0–3.1) ở các §1–§9 làm lịch sử. Kế hoạch được QA thực thi thật ngày 2026-12-18; **mọi kết quả, actual/expected, số đo, ảnh nhúng, defect và verdict nằm tại [TR-S13-001 5.0 §12](./01_TR-S13-001_inventory_acceptance.md)** (một TR canonical duy nhất, giữ lịch sử 1.0–4.7) cùng evidence `08_testing/evidence/rework4-2026-12-18/`. Kế hoạch/QA không tự ký Done/Closed/Approved thay PM/khách hàng.

### 10.1. Baseline, môi trường và thời điểm

| Hạng mục | Giá trị thật (2026-12-18) |
| :--- | :--- |
| Git / baseline | branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 **chưa commit** (không commit/push); baseline tĩnh lúc 11:08Z: 162 status entries (109 untracked, 53 modified) |
| Stack / container | 4 container healthy: `openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088 (`/q/health/ready` 200), `openerp-web` :8080 (login 200); **không restart/reset** postgres/redis/volume |
| Tenant QA | `qa-s22-demo` — `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory` |
| CSDL / migration | PostgreSQL thật + Redis thật; Flyway `V12.12.0` (79 migration, không file mới); DB `openerp` không reset; test backend dùng DB riêng `openerp_test_s13_r4` (tạo lại + migrate bằng Flyway) và Redis localhost:6379 index 1 |
| Thời điểm thực thi | 2026-12-18: setup + static + backend test ~11:08Z; ops flows ~11:22–12:04Z; admin flows ~12:18–12:56Z; tổng hợp/TR ~12:57Z+ (giờ local +07) |
| User/fixture | Admin fixture `qa-admin@example.com` (`TENANT_ADMIN`, user `46bc051d-e84f-48eb-892f-0db325f4de4c`) từ `.tmp/qa-s22-r3-creds.json`; 5 role/user QA tạo qua IAM REST + fixture-user pattern (xem §10.2). **Không** ghi password/token/hash vào docs/evidence/log. |
| Browser / mode | Playwright `e2e/node_modules`: Desktop `1440×1000` + Mobile emulation `390×844` (isMobile + hasTouch); selector `#id` ổn định; 0 `console.error` do app (probe âm tính phân loại expected) |
| Script / log | Script QA tại `.tmp/s13-qa-rework4-*.mjs` (không commit); log/JSON `.tmp/s13-qa-rework4-*.log/json`; evidence trong `08_testing/evidence/rework4-2026-12-18/` (220 PNG + 8 file dữ liệu) |

### 10.2. Vai, phân quyền và ca phủ định

| Vai | Role code (IAM) / role id | User id / email | Permission inventory được cấp (JWT decode) | Core perms |
| :--- | :--- | :--- | :--- | :--- |
| **V1 — Quản trị hệ thống** | `QA4_V1_SYSADMIN` / `b19fd58f-a68f-436b-994a-c98d35ff1df2` | `a4d00000-0000-4000-8000-000000000001` / `qa4-v1@example.com` | 7: `warehouse:read, sku:read, stock:read, voucher:read, audit:read, config:manage, period:manage` | 6: `core:module:read/manage, core:role:read/manage, core:user:read, core:permission:read` |
| **V2 — Quản trị kho** | `QA4_V2_WAREHOUSE_ADMIN` / `e9bdecd7-2481-45d1-b42c-460ecb333990` | `a4d00000-0000-4000-8000-000000000002` / `qa4-v2@example.com` | 10: `warehouse:read/manage, sku:read/manage, stock:read, voucher:read, stocktake:manage, period:manage, audit:read, config:manage` | — |
| **V3 — Quản lý vận hành kho** | `QA4_V3_OPS_MANAGER` / `913da242-9d1f-4b54-9c12-da97469f8499` | `a4d00000-0000-4000-8000-000000000003` / `qa4-v3@example.com` | 11: `warehouse:read, sku:read, stock:read, voucher:read/post/approve, stocktake:manage, period:manage, audit:read, reservation:manage, cost:view` | — |
| **V4 — Nhân sự vận hành kho** | `QA4_V4_OPS_STAFF` / `8778eb70-431f-4117-85d4-c126dde1e7e4` | `a4d00000-0000-4000-8000-000000000004` / `qa4-v4@example.com` | 8: `warehouse:read, sku:read, stock:read, voucher:read/post/manage, stocktake:manage, reservation:manage` | — |
| **Vai phủ định NEG** | `QA4_NEG_STOCK_WRITE` / `a4614860-488e-4a36-8766-a2921ca2fe61` | `a4d00000-0000-4000-8000-000000000005` / `qa4-neg@example.com` | 1 (legacy, không hiệu lực): `inventory:stock:write` | — |

- **Cơ chế seed:** role qua `POST /api/v1/iam/roles`; permission qua `PUT /api/v1/iam/roles/{id}/permissions` (permission_ids lấy từ `GET /api/v1/iam/permissions`); user theo fixture-user pattern đã tài liệu hoá (clone admin hash vào `users/user_credentials/user_tenants` chỉ tenant QA) + gán role qua `POST /api/v1/iam/roles/{id}/users`; mật khẩu test riêng đặt qua `POST /api/v1/account/change-password` và chỉ lưu ở `.tmp` state local — **không** SQL vào `roles/role_permissions/user_roles/permissions`, không wildcard, không JWT giả; không ghi secret vào evidence/log.
- **Kỳ vọng ma trận:** `GET /api/v1/inventory/workspace/overview` trả 200 cho V1–V4 với `permissions` = giao của JWT với 15 quyền hiệu lực; NEG chỉ có `inventory:stock:write` bị 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; mọi API thiếu quyền trả 403 và **không đổi dữ liệu**; `inventory:stock:write` (F-01 legacy) không mở quyền; F-02 (đọc config/period/reservation đòi `manage`) ghi rõ giới hạn.

### 10.3. Seed/fixtures & dữ liệu kiểm thử

| Nhóm | Dữ liệu thật (mã/id; không credential) | Nguồn tạo |
| :--- | :--- | :--- |
| Chi nhánh / kho nền | branch `47b1feed-53d6-4847-9643-6f1bf654d38a`; kho `QA4-W1` (`5adefac1-…`, bin_mode NONE, require_qc true, default bin DEFAULT), `QA4-W2` (`fdaf3ae7-…`, FULL_TREE, bin `QA4-B1`/`QA4-B2`), `QA4-W3` (`a202aa5a-…`, FULL_TREE); kho nền `QA-S22-WH` (SIMPLE) | Setup script qua API/UI thật |
| Kho master (Rework 4) | `QA4-W4` (`eddd6089-…`, FULL_TREE, require_qc true) + zone `QA4-Z1` (`523901a7-…`), rack `QA4-R1` (`d5498132-…`), bin `QA4-B1` (`2441ced9-…`, default; freeze → unfreeze) | ADM-4 UI/API |
| SKU / UoM | `QA4-SKU-NONE` (NONE, barcode 8930000000401, CAI + HOP×12), `QA4-SKU-LOT` (LOT_EXPIRY, …402), `QA4-SKU-SERIAL` (SERIAL, …403), `QA4-SKU-W4`/`QA4-SKU-W4B` (CAI + HOP×12) | Setup + ADM-5 |
| Lô / QC | `QA4-LOT-01` (LOT_EXPIRY, hạn 30/06/2027, PASS), `QA4-LOT-02` (từ nhận R2), QC hold → BLOCKED rồi unhold → PASS | OPS-1/1c + ADM-5 |
| Phiếu nhập/xuất/chuyển | `PN-882DCAC0` (R1 W1 LOT 10/NONE 5, partial 8/5 BACKORDER), `PN-C792B975` (R2 W2, no QC), `PX-9AF4FCBB` (I1 issue 4), `PX-F3A2A6D8` (I2 mobile issue 1), `PC-FEB6149C` (T1 transfer 3), `PC-38785F07` (T3 transfer 2), `PC-18E85434` (T2), `REV-E1A2A3E7` (đảo R2), `REV-…` (đảo I1 – defect BUG-736), `PN-ED82A4FE` (aux top-up) | OPS-1..5 UI/API |
| Kiểm kê | `KK-E20623AF` (POSTED gain +2, lần đầu), `KK-4B9A12D2`/`KK-60437615` (REVIEWING SoD probe), `KK-A07E0C61` (COUNTING leftover), `KK-D635F7FD` (POSTED loss -2, canonical); voucher `STOCKTAKE_LOSS-989A212D` | OPS-4 UI/API |
| Kỳ / policy / RBAC | kỳ `2026-11` & `2026-10` (đều UNLOCKED sau test), không còn kỳ ACTIVE; policy baseline (AVCO, allow_negative=false, require_qc=false, near_expiry=7, stale_transit=3) khôi phục; role tạm `QA4_RBAC_PROBE` tạo rồi xóa | ADM-2/6/7 |
| Cleanup | Không reset/xóa DB/Redis; mọi thay đổi policy/kỳ/module/role tạm được khôi phục; dữ liệu nghiệp vụ giữ làm evidence | ADM finalize |

### 10.4. Kịch bản Dual-Mode & bản đồ flow

Mỗi flow chạy thật UI → API → PostgreSQL/Redis → UI; Desktop `1440×1000` + Mobile `390×844`; ảnh full-viewport lưu `evidence/rework4-2026-12-18/{ops,admin}/{desktop,mobile}/`; selector `#id`.

| Flow Rework 4 | Nguồn OPS/ADM | Vai | AC trọng tâm | Mode |
| :--- | :--- | :--- | :--- | :--- |
| **R4-F01** Landing/task inbox + scan + quick actions + card→filtered URL + F5/Back/Forward | OPS-0a, OPS-0b, OPS-0c, ADM-1, ADM-3 | V4, V3, V1, V2 | AC-01, 02, 17, 18, 20 | Desktop + Mobile |
| **R4-F02** RBAC 4 vai + module toggle + role/permission/user + negative | ADM-2, ADM-11, OPS-6 | V1, V2, V3, V4, NEG | AC-02, 03, 04 | Desktop + Mobile |
| **R4-F03** Master kho/Zone/Rack/Bin + default + freeze/unfreeze | ADM-4 | V2 | AC-05, 06, 18 | Desktop + Mobile |
| **R4-F04** SKU/UoM/barcode/lô/serial/QC hold | ADM-5 | V2 | AC-06, 18, 20 | Desktop + Mobile |
| **R4-F05** Nhập kho/QC/partial/backorder | OPS-1, OPS-1b, OPS-1c | V4 | AC-07, 08, 09, 18, 17 | Desktop + Mobile |
| **R4-F06** Xuất kho FEFO/FIFO + pick/post + lỗi khả dụng | OPS-2 | V4 | AC-07, 10, 18, 17 | Desktop + Mobile |
| **R4-F07** Chuyển kho 2 bước + discrepancy + resolve SoD + validation | OPS-3, OPS-3b | V4, V3 | AC-07, 11, 04, 20 | Desktop + Mobile |
| **R4-F08** Kiểm kê mù nhiều trang + review/approve threshold + SoD | OPS-4 | V4, V3 | AC-07, 12, 04, 20 | Desktop + Mobile |
| **R4-F09** Đảo chứng từ + lý do + SoD + liên kết | OPS-5 | V3 | AC-13, 04, 18, 20 | Desktop + Mobile |
| **R4-F10** Chính sách kho GET/PUT + validation + SoD costing + audit | ADM-6 | V2 | AC-16, 18 | Desktop + Mobile |
| **R4-F11** Khóa/mở kỳ + overlap + posting block + checker SoD | ADM-7 | V2, V3, V1, V4 | AC-14, 04, 18 | Desktop + Mobile |
| **R4-F12** Báo cáo XNT/Aging + CSV thật + lọc ngày + lỗi 413 | ADM-8 | V2 | AC-19, 18, 20 | Desktop + Mobile |
| **R4-F13** Audit 3 tab/lineage + data-view/filter/sort/cột/context menu/drawer/URL + keyboard/Esc/i18n mobile | ADM-9, ADM-10, ADM-12 | V2, V1, V3, V4 | AC-17, 18, 20, 22 (P1 part) | Desktop + Mobile |

### 10.5. Bảng AC ↔ flow ↔ dữ liệu ↔ evidence

| AC | Mức | Flow Rework 4 | Dữ liệu / fixture chính | Evidence (thư mục/file) |
| :--- | :---: | :--- | :--- | :--- |
| AC-S13-004-01 | P0 | R4-F01 | tenant, 4 role, 15 card counts vs overview, scan SKU/lạ | `ops/{desktop,mobile}/ops-0a-*, ops-0b-*, ops-0c-*`, `admin/{desktop,mobile}/v1-home-*, v2-home-*`; `setup/qa-setup-summary.json`, `ops/qa-ops-results.json`, `admin/qa-admin-results.json` |
| AC-S13-004-02 | P0 | R4-F02 | 5 role/permission matrix, NEG stock:write, deep-link forbidden | `setup/qa-permission-api-results.json`, `admin/*/rbac-*`, `ops/desktop/ops-6-*` |
| AC-S13-004-03 | P0 | R4-F02 | module inventory toggle, role QA4_RBAC_PROBE, user NEG | `admin/desktop/rbac-admin-*`, `admin/desktop/rbac-visual-08-*`, `admin/mobile/rbac-visual-09-*` |
| AC-S13-004-04 | P0 | R4-F07, F08, F09, F10, F11 | self-approve stocktake S2, reverse own voucher, unlock checker, costing FIFO | `ops/desktop/ops-4-sod-*`, `ops/desktop/ops-3-resolve-*`, `admin/desktop/period-0[6-9]-*`; backend test log |
| AC-S13-004-05 | P0 | R4-F03 | QA4-W4, QA4-Z1, QA4-R1, QA4-B1, freeze/unfreeze | `admin/desktop/master-warehouse-*`, `admin/mobile/master-warehouse-12-*` |
| AC-S13-004-06 | P0 | R4-F04 | QA4-SKU-W4B, CAI/HOP×12, QA4-LOT-01 hold/unhold | `admin/desktop/master-sku-*`, `admin/desktop/master-lot-*`, `admin/mobile/master-lot-*` |
| AC-S13-004-07 | P0 | R4-F05, F06, F07, F08 | tạo phiếu nhập/xuất/chuyển/kiểm kê; validation rỗng | `ops/desktop/ops-1-create-*, ops-2-create-*, ops-3-create-*, ops-4-create-*`, `ops/mobile/ops-1b-*` |
| AC-S13-004-08 | P0 | R4-F05 | R1 PN-882DCAC0 partial LOT 8/10 + NONE 5; R2 no-QC mobile | `ops/desktop/ops-1-receive-*, ops-1-confirm-*, ops-1-posted-*`, `ops/mobile/ops-1b-*, ops-1c-*` |
| AC-S13-004-09 | P0 | R4-F05 | QC form R1 (pass/fail, sum guard, line NONE) | `ops/desktop/ops-1-qc-*, ops-1-posted-*` |
| AC-S13-004-10 | P0 | R4-F06 | I1 issue LOT 4, strategy FEFO/FIFO URL, pick 100→422, pick 4→POSTED; I2 mobile | `ops/desktop/ops-2-*`, `ops/mobile/ops-2-*` |
| AC-S13-004-11 | P0 | R4-F07 | T1 PC-FEB6149C, T3 PC-38785F07, discrepancy QA4-THIEU-*, V3 resolve | `ops/desktop/ops-3-*`, `ops/mobile/ops-3-*`, `ops/mobile/ops-3b-*` |
| AC-S13-004-12 | P0 | R4-F08 | KK-D635F7FD blind FULL W2, lineSize=1 pageThrough 3 trang, threshold_check | `ops/desktop/ops-4-*`, `ops/mobile/ops-4-`; backend test log |
| AC-S13-004-13 | P0 | R4-F09 | R2 reversal REV-E1A2A3E7; I1 reversal (defect); reason required | `ops/desktop/ops-5-receipt-*`, `ops/desktop/ops-5-issue-*`, `ops/mobile/ops-5-*`, `ops/desktop/ops-4-sod-*` |
| AC-S13-004-14 | P0 | R4-F11 | kỳ 2026-10, overlap 409, reverse blocked 422, checker V1 unlock | `admin/desktop/period-*`, `admin/mobile/period-10-*` |
| AC-S13-004-15 | P1 | — | reservation UI chưa làm | `Not Run` — khung P1 (`CONF-S13-004` §6.1) |
| AC-S13-004-16 | P0 | R4-F10 | config baseline/9-4/save/audit; PUT costing FIFO 403 | `admin/desktop/policy-*`, `admin/mobile/policy-06-*` |
| AC-S13-004-17 | P0 | R4-F13 (+F05/F06/F10) | warehouses/receipts/stock/reports/audit URL state; cột; context menu; drawer F5 | `admin/desktop/dataview-*`, `admin/mobile/dataview-*`, `admin/desktop/audit-*`, `ops/desktop/ops-1-audit-*`, `ops/mobile/ops-1-audit-*` |
| AC-S13-004-18 | P0 | Tất cả form (F03–F13) | field errors/retention, confirm blocks, toast, Esc, aria | ảnh `*-validation*`, `*-error*`, `*-confirm*`, `responsive-*`, `rbac-visual-*`; results JSON |
| AC-S13-004-19 | P0 | R4-F12 | XNT 6 dòng, export CSV 333B (desktop + mobile), aging bucket, date range | `admin/desktop/reports-*`, `admin/mobile/reports-*`, `admin/qa-admin-export-xnt*.csv` |
| AC-S13-004-20 | P0 | Tất cả (Dual-Mode) | overflow/touch/console/aria/keyboard/safe-area | metrics trong `ops/qa-ops-results.json`, `admin/qa-admin-results.json`; toàn bộ ảnh desktop/mobile |
| AC-S13-004-21 | P1 | — | notification/KPI phụ thuộc in-app-notification/scheduler | `Not Run` — khung P1 |
| AC-S13-004-22 | P1 | — | workflow/ủy quyền/audit đầy đủ (phần audit detail P0 nằm ở AC-17) | `Not Run` — khung P1; ghi nhận audit view trong ADM-9/OPS-1 |
| AC-S13-004-23 | P1 | — | báo cáo chất lượng dữ liệu/putaway/XLSX/camera/Ionic/offline | `Not Run` — khung P1 |
| AC-S13-004-24 | P0 | Toàn bộ | static invariants, backend 35 test PG/Redis thật, i18n 996×4, 0 .spec.ts, 0 migration | `setup/qa-static-results.json`, `setup/qa-backend-test-summary.txt`, `setup/qa-permission-api-results.json`, TR 5.0 §12 |

### 10.6. Tiêu chí Pass/Fail/Blocked/Not Run & verdict

- **Pass:** có baseline + bước/lệnh thật + actual khớp expected + evidence (ảnh/JSON/log) trong `rework4-2026-12-18/`; với P0 AC phải đủ cả điều kiện nền (i18n, ID, Dual-Mode, 0 console.error do app).
- **Fail:** actual khác expected (ghi BUG riêng `BUG-731..743`); một AC P0 có điều kiện con Fail → AC đó ghi Fail (kể cả khi phần chính đạt), không lấy trung bình.
- **Blocked:** môi trường/dependency chặn không thể thực thi; `Not Run`: chưa/chắc chắn không thực thi (P1 khung, 413 UI, tiêu chí con không có trong kịch bản) — **không** Pass khống.
- **Verdict QA:** chỉ Pass khi 0 Critical/High mở mới và mọi P0 có evidence; còn Critical/High → `Fail/Partial`, không sign-off/không đóng Sprint; QA không tự ký Done/Closed/Approved thay PM/khách hàng. P1 (AC-15/21/22/23) luôn `Not Run`/khung, không tính Pass P0.

### 10.7. Công cụ, script & log (đều ở `.tmp`, không commit)

| Script / artifact | Mục đích | Kết quả / log |
| :--- | :--- | :--- |
| `.tmp/s13-qa-rework4-setup.mjs` + `-probe.mjs` | Tạo role/user qua IAM REST + fixture pattern, matrix 265 probe, overview | `-setup.log/out`, `-permission-results.json`, `-state.json` |
| `.tmp/s13-qa-rework4-static-check.mjs` | 13 kiểm tra tĩnh (git, forbidden paths, i18n 996, emoji, guard, migration, scope, web served) | `-static-check.json/log` (13/13 Pass) |
| `mvn -f plugins/pom.xml -pl inventory test` | Backend JUnit 5 + RestAssured trên PostgreSQL thật (`openerp_test_s13_r4`) + Redis thật | `.tmp/s13-qa-rework4-backend-test.log`, `evidence/.../setup/qa-backend-test-summary.txt` (35 tests, 0 fail/error/skip, 12 classes) |
| `.tmp/s13-qa-rework4-ops.mjs` (+ `-browser-lib.mjs`, probe) | 12 flow vận hành V4/V3 + NEG, Dual-Mode | `-ops.log`, `evidence/.../ops/qa-ops-results.json` |
| `.tmp/s13-qa-rework4-admin.mjs` (+ probe) | 12 flow quản trị V1/V2/V4/NEG, Dual-Mode | `-admin.log`, `evidence/.../admin/qa-admin-results.json`, CSV export |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | Kiểm link/ID/duplicate items toàn sprint | Kết quả thật ghi tại TR 5.0 §12.7 + TASK-770 (kết quả chạy sau cập nhật) |

### 10.8. Kết quả thực thi (tóm tắt — chi tiết tại TR 5.0 §12)

- **Backend:** 35 tests (12 class) / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS, PostgreSQL thật (DB riêng `openerp_test_s13_r4`) + Redis thật.
- **Setup/API:** 77/77 checks Pass; matrix 265/265 probes Pass (5 role × 53 probe); overview V1–V4 200, NEG 403.
- **Static:** 13/13 Pass; i18n 4 file 996 key/file parity, 0 emoji; 0 `.spec.ts`; 0 migration mới; 0 vi phạm forbidden paths; 14 guard codes trong 15 quyền hiệu lực (không có `stock:write` guard; `cost:view` là quyền hiệu lực không guard).
- **Browser Dual-Mode:** 24 flow (12 ops + 12 admin), **177 bước**: 165 Pass / 11 Fail / 1 Not Run / 0 Blocked; **220 ảnh** (156 Desktop 1440×1000 + 64 Mobile 390×844) + 8 file dữ liệu; 0 overflow toàn bộ; 0 pageerror; console.error do app: 1 (OPS-1 409) + 4/3 probe âm tính được phân loại expected; 1 raw key, 2 raw UUID/1 raw ISO, 1 touch 33×40 (đã tạo bug).
- **Defect:** 13 bug mới `BUG-731..743` (7 High, 5 Medium, 1 Low) — tất cả **Open**, chưa sửa/retest.
- **Verdict P0:** 10 Pass / 10 Fail / 0 Blocked / 0 Not Run (20 AC P0); **P1:** 4 Not Run (khung). **Verdict chung: Fail** (còn 7 High mở mới) — không sign-off, chờ PM `TASK-771`/giao Dev fix + QA retest cùng TR canonical.

### 10.9. Rủi ro & giới hạn (ghi nhận thật, không Pass khống)

- P1 AC-15/21/22/23 (reservation UI, notification/KPI, workflow/ủy quyền/audit đầy đủ, báo cáo chất lượng dữ liệu/putaway/XLSX/camera/Ionic/offline): **Not Run** theo phạm vi; không tính Pass P0.
- 413 `INV_EXPORT_TOO_LARGE` **qua UI**: Not Run (không seed 20k dòng); backend test-profile `inventory.export.max-rows=5` có test `xntReportBranchFilterCsvExportAnd413` Pass; production default 20000.
- Full backend suite/Core tests không chạy trong lượt QA; chỉ `mvn -f plugins/pom.xml -pl inventory test` 35 tests/12 lớp; các test Core liên quan do Dev chạy ở handoff, QA không kế thừa.
- Redis 503 khi `PUT /config` và policy store Redis (rủi ro backup ngoài `pg_dump`) không test an toàn; ghi nhận từ handoff BE/ADR-S13-007, không Pass khống.
- `i18n:check:strict` baseline FAIL ngoài scope (69 key thiếu ở locale web/mobile khác plugin — theo handoff WEB); QA chỉ kiểm parity 4 file plugin 996 key.
- Mobile là mobile emulation web trong module shell (`390×844`, isMobile+hasTouch), **không phải** shell Ionic riêng `inventory-m-*` (P2/backlog theo `CONF-S13-004`).
- Tiêu chí con chưa có bước browser riêng: vô hiệu hóa kho/SKU còn tồn (`INV_WAREHOUSE_HAS_STOCK`/`INV_SKU_HAS_STOCK`), chặn đổi `tracking_mode` khi đã có giao dịch, issue/transfer chiến lược SERIAL, transfer ONE_STEP/cùng kho, stocktake CYCLE/employee/multi-bin freeze, transfer LOT-tracked, period lock cho stocktake approve; một phần được backend test phủ (serial, disposal-out SoD, kỳ khóa) — ghi rõ không kết luận Pass riêng.
- Core/shared dependency ngoài scope giữ nguyên trạng thái: `TASK-671/672/674/675/684/686/687`, `BUG-384/385/688`, `BUG-377` (C1), `TASK-666` (High Blocked), `TASK-683/685`, `REFACTOR-13`, `FEAT-76`... — QA không mở/đóng; phần plugin-owned được kiểm, phần dependency ghi nhận giới hạn.
- Không tự ký Done/Closed/Approved; khách hàng/reviewer độc lập Pending; một TR canonical duy nhất (`TR-S13-001` 5.0), không tạo TR thứ hai.

## 11. Kế hoạch retest FIX1 (2026-12-18, bản 4.1 — QA đã thực thi, kết quả thật tại TR-S13-001 6.0 §13)

### 11.1. Phạm vi & nguyên tắc

- **Đối tượng:** retest toàn bộ **13 defect FIX1 `BUG-731..743`** (7 High, 5 Medium, 1 Low) trên baseline FIX1 (backend `TASK-768` + web `TASK-769` đã PM chấp nhận, runtime đang chạy FIX1 cuối); **retest lại toàn bộ 20 AC P0** (`AC-S13-004-01..14,16..20,24`) theo luồng end-to-end 4 vai V1–V4 + vai phủ định NEG, **không kế thừa Pass 5.0**; ghi rõ **4 AC P1** (`15,21,22,23`) Not Run khung; đánh giá "giao diện hoàn thiện, thân thiện" trên Dual-Mode.
- **Nguyên tắc bằng chứng:** mọi kết quả chỉ `Pass/Fail/Blocked/Not Run`; Pass chỉ khi có baseline + bước/lệnh thật + actual khớp expected + ảnh/log/JSON mới. Không chạy lại trên H2/mock DB; không dùng ảnh/evidence bản 5.0 làm nghiệm thu 6.0. **Không sửa/xóa 228 file evidence cũ** `08_testing/evidence/rework4-2026-12-18/{setup,ops,admin}`.
- **Baseline/giới hạn thao tác:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a`; working tree Rework 4 + FIX1 chưa commit — **không commit/push**; 4 container healthy (không reset/xóa/restart DB `openerp`, Redis, volume, container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không tạo/sửa); backend test dùng PostgreSQL thật DB `openerp_test_s13_r4` + Redis thật index 1; credential chỉ đọc trong shell, không ghi vào docs/evidence/log.
- **Write scope QA:** `08_testing/**` (TR 6.0 tại chỗ, TP 4.1, evidence mới chỉ trong `evidence/rework4-2026-12-18/retest1/`), `07_items/TASK-770`, 13 file `07_items/BUG-731..743`, bug mới trong dải PM-reserved `BUG-744..760`; script/log/state mới ở `.tmp/s13-qa-rework4-retest1*` (không commit). Không sửa code/design/BA/CONF/guide/reading guide/docs PM/.agents/TASK-768/769/771/FEAT-85.

### 11.2. Ma trận retest AC P0 → flow → dữ liệu/kiểm chứng

| Nhóm | AC P0 | Flow/kịch bản retest | Điểm đo chính |
| :--- | :--- | :--- | :--- |
| Landing/vai | 01 | `AC-01` (V1–V4 × Desktop+Mobile): card counts vs `/workspace/overview`, permission-driven blocks, scan keyboard-wedge, quick action mobile, card→filter F5/Back | 4 vai × 2 mode; 0 app console.error/overflow/raw key/UUID/ISO/dupId; mobile touch >=40 |
| RBAC/SoD/admin | 02, 03, 04 | `AC-02` (IAM 16 mã, NEG 14 endpoint 403, matrix V1–V4, UI gating, forbidden routes, NEG web), `AC-03` (Core UI module toggle + 403 `MODULE_DISABLED_FOR_TENANT` + manifest + data intact; role/permission/user grant-revoke), `AC-04` (V3 self-approve 403 SOD, V4 no approve/resolve, costing/unlock SOD) | 403/409/422 codes i18n; không đổi dữ liệu; role tạm xóa sạch |
| Master data | 05, 06 | `AC-05` (kho/zone/rack/bin/default/freeze/unfreeze/frozen 409/INACTIVE 409/mobile), `AC-06` (SKU/UoM no client UUID/min>max/edit/lots hold-unhold/mobile) | validation inline giữ dữ liệu; API khớp; mobile full-width/0 overflow/touch |
| Nhập/QC/backorder | 07, 08, 09 | `BUG-733`, `BUG-734`, `BUG-732` (receipt W1 require_qc partial BACKORDER `-BO`, QC sum-mismatch/PENDING-only/stale 409/POSTED), `AC-10` (issue), `AC-11` (transfer), `BUG-741`/`AC-12` (stocktake) | phiếu bù `-BO` liên kết + incoming; mỗi dòng QC POST 1 lần; 0 app console.error; stock động |
| Xuất/chuyển/kiểm kê/đảo/kỳ | 10, 11, 12, 13, 14 | `AC-10` (FEFO/FIFO URL, pick 99999 422 inline, pick/post, stock-card, mobile), `AC-11` (dispatch IN_TRANSIT, mobile receive 1/2 discrepancy, V3 resolve DISPOSED, V4 403), `AC-12` (W2 FULL blind 9 dòng pageThrough size=1 + `BUG-741` full cycle), `BUG-736` (+`BUG-742`: đảo xuất +4, đảo nhập -5, lịch sử âm 422, confirm dd/MM/yyyy + ISO payload), `AC-14` (tạo kỳ, overlap 409, 422 ERR_PERIOD_CLOSED, unlock negatives, V3 UI unlock V1, mobile) | tồn 5 chỉ số/ledger; SoD; confirm block; 0 UUID thô; 0 raw ISO datetime |
| Chính sách/báo cáo | 16, 19 | `AC-16` (GET/PUT config, range inline, audit, costing 403 SOD, restore, mobile; `BUG-740` Esc), `AC-19` (XNT formula/DOM vs API, CSV export thật BOM/header desktop+mobile, range sai 400, format xlsx 400, Aging + bucket, 413 UI Not Run backend-covered) | export file thật khớp API; aging rowCount/unique `#id`; 0 dupId |
| Data-view/feedback/Dual-Mode | 17, 18, 20 | `AC-17` (filter/sort URL/F5/Back/Forward, context menu chuột phải + Esc + retired IDs absent, sticky table, drawer F5/Back/Forward, receipts filter, mobile nav `?nav=1`/F5 + 3-dot >=40), `AC-18` (validation inline + focus lỗi đầu + giữ dữ liệu, `[drawer-footer]` sạch, toast vị trí/role desktop+mobile, i18n vi→en giữ ID), `AC-20` (mobile drawer full-screen + Esc, table cuộn trong khung, touch >=40, Tab/Esc desktop, aria-label icon-only), kèm `BUG-731`, `737`, `739`, `743`, `740` | 0 app console.error; 0 overflow; mobile plugin-owned touch <40 = 0; 0 raw key/UUID/ISO datetime/emoji/dupId; ID ổn định |
| Bất biến chất lượng | 24 | Static script (`qa-static-results.json` — 0 `.spec.ts`, 0 forbidden paths, i18n 996×4 parity + mirror, 0 emoji, 0 guard `stock:write`, 79 migration `V12.12.0`, scope), backend `mvn -f plugins/pom.xml -pl inventory test` (PostgreSQL/Redis thật, kỳ vọng 39/0/0/0), `check-docs.mjs` sprint 13 = 0 lỗi, một TR canonical 6.0, 0 secret | 0 Critical/High mở mới; không commit/push; không chạm ngoài scope |

### 11.3. Công cụ, evidence & quy tắc verdict

- Script mới (local `.tmp`, không commit): `s13-qa-rework4-retest1-lib.mjs` (Dual-Mode + probe), `-bugs.mjs` (12 flow phủ 13 bug, gồm BUG-742 trong flow BUG-736), `-ac.mjs` (15 flow AC), `-static-check.mjs`; log/state `.tmp/s13-qa-rework4-retest1*`.
- Evidence mới **chỉ** trong `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/retest1/{desktop,mobile,setup}`: ảnh full-viewport Desktop `1440×1000` + Mobile `390×844`, selector `#id`, JSON results, CSV export, backend summary, static results; toàn bộ ảnh nhúng trong TR 6.0 §13.
- Quy tắc verdict: Pass chỉ khi 13/13 bug retest Pass có bằng chứng + 20/20 AC P0 Pass + 4 P1 Not Run khung rõ + 0 Critical/High mở (cũ/mới trong phạm vi Rework 4) + backend 0 fail/error/skip + static/i18n/check-docs sạch + 0 raw key/UUID/ISO UI + 0 app console.error + Dual-Mode overflow 0 + mobile plugin-owned touch >=40 + mọi ảnh nhúng + 0 secret. Còn Critical/High/Fail bất kỳ → verdict **Fail**, không sign-off, mở bug mới trong `BUG-744..760`. QA không tự ký PM/khách hàng; customer/reviewer Pending.
- Đối soát số liệu evidence 5.0 khi cập nhật 6.0: `admin/qa-admin-results.json#evidenceCounts` 82 (62+20) vs thực tế 111 PNG admin (84+27); TR 5.0 §12.6 "204+16" vs PM đếm 220 PNG tham chiếu trong 2 JSON results — ghi rõ trong TR 6.0 §13.2b, không sửa lịch sử 5.0.


## 12. Kế hoạch retest FIX2 (2026-12-19, bản 4.2 — QA đã thực thi, kết quả thật tại TR-S13-001 7.0 §15)

### 12.1. Phạm vi & nguyên tắc

- **Đối tượng:** retest **2 defect FIX2** (`BUG-744` High — Aging trùng `#id` dòng, AC-19/20/24; `BUG-745` Medium — drawer tạo kho không focus trường lỗi đầu, AC-18) trên baseline `develop` `4b4bdda6` + working tree Rework 4 + FIX1 + FIX2 (web-only, chưa commit; runtime `openerp-web` `5db707c7…`, `main.js` md5 `6c3802a4…`).
- **Regression:** toàn bộ **20 AC P0** (`AC-S13-004-01..14, 16..20, 24`) theo luồng end-to-end 4 vai V1–V4 + vai phủ định NEG, **không kế thừa Pass 6.0**; giữ **4 AC P1** (`15,21,22,23`) `Not Run` khung; **kiểm nhanh 13 bug FIX1** `BUG-731..743` (ghi rõ phần retest lại + kết quả).
- **Nguyên tắc bằng chứng:** chỉ `Pass/Fail/Blocked/Not Run`; Pass chỉ khi baseline + bước/lệnh thật + actual khớp expected + ảnh/log/JSON mới trong `retest2/`. Không H2/mock DB; không dùng ảnh/evidence 6.0 làm nghiệm thu 7.0; **không sửa/xóa** 228 file evidence cũ `{setup,ops,admin}` và 221 file `retest1/`.
- **Baseline/giới hạn thao tác:** không commit/push; **không reset/xóa/restart** DB `openerp`, Redis, volume hay 4 container; tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); credential chỉ đọc trong shell, không ghi vào docs/evidence/log; script/log/state mới ở `.tmp/s13-qa-rework4-retest2*` (không commit).

### 12.2. Ma trận retest AC P0 → flow → điểm đo

| Nhóm | AC P0 | Flow/kịch bản retest 7.0 | Điểm đo chính |
| :--- | :--- | :--- | :--- |
| Landing/vai | 01 | `AC-01` (V1–V4 × Desktop+Mobile): card counts vs `/workspace/overview`, permission-driven blocks, scan keyboard-wedge, quick action mobile, card→filter F5/Back | 4 vai × 2 mode; 0 app console.error/overflow/raw key/UUID/ISO/dupId; mobile touch ≥40 |
| RBAC/SoD/admin | 02, 03, 04 | `AC-02` (IAM 16 mã, NEG 14 endpoint 403, matrix V1–V4, UI gating, forbidden routes, NEG web), `AC-03` (Core UI module toggle + 403 `MODULE_DISABLED_FOR_TENANT` + manifest + data intact; role/permission grant-revoke), `AC-04` (V3 self-approve 403 SOD; V4 no approve/resolve; costing/unlock SOD) | 403/409/422 codes i18n; không đổi dữ liệu; role tạm xóa sạch |
| Master data | 05, 06 | `AC-05` (kho/zone/rack/bin/default/freeze/unfreeze/frozen 409/INACTIVE 409/mobile), `AC-06` (SKU/UoM, validation, sửa SKU, lots hold/unhold, mobile) + `BUG-738`/`BUG-743` | validation inline giữ dữ liệu; API khớp; mobile full-width/0 overflow/touch |
| Nhập/QC/backorder | 07, 08, 09 | `BUG-733`, `BUG-734`, `BUG-732` (receipt W1 require_qc partial BACKORDER `-BO`, QC sum-mismatch/PENDING-only/stale 409/POSTED), `AC-10` (issue), `AC-11` (transfer), `BUG-741`/`AC-12` (stocktake) | phiếu bù `-BO` liên kết + incoming; mỗi dòng QC POST 1 lần; 0 app console.error; stock động |
| Xuất/chuyển/kiểm kê/đảo/kỳ | 10, 11, 12, 13, 14 | `AC-10` (FEFO/FIFO URL, pick 99999 422 inline, pick/post, stock-card, mobile), `AC-11` (dispatch IN_TRANSIT, mobile receive 1/2 discrepancy, V3 resolve DISPOSED, V4 403), `AC-12` (W2 FULL blind pageThrough size=1), `BUG-736`+`BUG-742` (đảo xuất +4, đảo nhập -5, lịch sử âm 422, confirm dd/MM/yyyy + ISO payload), `AC-14` (tạo kỳ, overlap 409, ERR_PERIOD_CLOSED, unlock negatives, V3 UI unlock V1, mobile) | tồn 5 chỉ số/ledger; SoD; confirm block; 0 UUID thô; 0 raw ISO datetime |
| Chính sách/báo cáo | 16, 19 | `AC-16` (GET/PUT config, range inline, audit, costing 403 SOD, restore, mobile; `BUG-740` Esc), `BUG-744` (Aging duplicate row `#id`: default 20 dòng/20 unique, bucket `NO_EXPIRY` 8 dòng/8 unique, 3/4 dòng tồn 3 ID khác nhau, sort/F5/Back/Forward, context menu, canonical regression), `AC-19` (XNT formula/DOM vs API, CSV export thật desktop+mobile, range sai 400, format xlsx 400, 413 UI Not Run) | export file thật khớp API; aging `rowCount == uniqueRowIds`; `dupIds=[]`; canonical ID không đổi |
| Data-view/feedback/Dual-Mode | 17, 18, 20 | `AC-17` (filter/sort URL/F5/Back/Forward, context menu chuột phải + Esc + retired IDs absent, sticky table, drawer F5/Back/Forward, receipts filter, mobile nav route-driven `?nav=1`/F5 + 3-dot ≥40) + `BUG-737`, `BUG-739`, `BUG-731`; `AC-18` (validation inline + focus lỗi đầu + giữ dữ liệu, `[drawer-footer]` sạch, toast vị trí/role desktop+mobile, i18n vi→en giữ ID) + `BUG-745` (warehouse drawer focus code/name + edit + spot-check policy/period/location/create); `AC-20` (mobile drawer full-screen + Esc, table cuộn trong khung, touch ≥40, Tab/Esc desktop, aria-label icon-only, 0 console.error/dupId) + `BUG-743` | 0 app console.error; 0 overflow; mobile plugin-owned touch <40 = 0; 0 raw key/UUID/ISO/emoji/dupId; ID ổn định |
| Bất biến chất lượng | 24 | Backend `mvn -f plugins/pom.xml -pl inventory test` (PostgreSQL/Redis thật, kỳ vọng 39/0/0/0); static script (0 `.spec.ts`, 0 inline template, 0 forbidden paths, i18n 996×4 parity + mirror, 0 emoji, 0 guard `stock:write`, 79 migration `V12.12.0`, scope, 228 file cũ + 221 file `retest1/` intact, 1 TR canonical); `check-docs.mjs` sprint 13 = 0 lỗi; 0 secret | 0 Critical/High mở mới; không commit/push; không chạm ngoài scope |

### 12.3. Công cụ, evidence & quy tắc verdict

- Script mới (local `.tmp`, không commit): `s13-qa-rework4-retest2-lib.mjs` (Dual-Mode + probe), `-fix2.mjs` (BUG-744 8 bước + BUG-745 8 bước + focus spot-check + canonical ID regression), `-bugs.mjs` (12 flow phủ 13 bug FIX1, kiểm nhanh), `-ac.mjs` (15 flow AC P0), `-static-check.mjs` (18 check), `-secret-scan.mjs`, `-evidence-reconcile.mjs`; log/state `.tmp/s13-qa-rework4-retest2*`.
- Evidence mới **chỉ** trong `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/retest2/{desktop,mobile,setup}`: ảnh full-viewport Desktop `1440×1000` + Mobile `390×844`, selector `#id`, JSON results (`qa-fix2-results.json`, `qa-ac-results.json`, `qa-bugs-results.json`), CSV export, backend summary, static results; toàn bộ ảnh nhúng trong TR 7.0 §15.
- Quy tắc verdict: chỉ Pass khi 2/2 bug mới Verified; 20/20 AC P0 Pass; 4 P1 Not Run khung; 0 Critical/High mở; backend 39/0/0/0; static/i18n/check-docs sạch; 0 app `console.error`; Dual-Mode overflow 0; mobile plugin-owned touch ≥40; 0 raw key/UUID/ISO; ảnh nhúng đủ; 0 secret; một TR canonical 7.0. Còn Critical/High/Fail/AC P0 Fail → verdict **Fail**, không sign-off, mở bug mới trong `BUG-746..760`. QA không tự ký PM/khách hàng; customer/reviewer Pending.


## 13. Kế hoạch kiểm thử Rework 5 (2026-12-19, bản 5.0 — QA đã thực thi, kết quả thật tại TR-S13-001 8.0 §18)

### 13.1. Phạm vi & nguyên tắc

- **Đối tượng:** Rework 5 theo `CONF-S13-005` §3 (`AC-S13-005-01..12`) + 10 yêu cầu người dùng: nav/tab phân tầng, home theo vai V1–V4, bản đồ kho (Leaflet/OSM offline fallback + nhập tay + validate), lưới khu/kệ/ô + wizard bulk, spacing detail, footer bảng cố định + mặc định 100 bản ghi/trang, hiển thị mã + tên, lỗi form 1 nơi không xô lệch, phiên đăng nhập refresh/sliding/rotation/reuse, mobile menu settings off-canvas `?nav=1`.
- **Nguyên tắc:** một `TR-S13-001` canonical duy nhất (tăng 7.1 → **8.0**, giữ lịch sử 1.0–7.1); mọi kết quả chỉ `Pass/Fail/Blocked/Not Run`; Pass chỉ khi có baseline + bước/lệnh thật + actual khớp expected + ảnh/JSON/log mới trong `08_testing/evidence/rework5-2026-12-19/`; không Pass khống; không sửa code/design/CONF/evidence cũ; không commit/push; không reset DB/Redis/volume/container.
- **Regression:** P0 backend/API + UI các luồng Rework 5 và các luồng cũ liên quan; ghi rõ phần `Not Run`/`Blocked` (online OSM tile/geocoder do DNS môi trường, platform screens thiếu credential platform admin, mobile Ionic app không có server trong cụm 4 container, luồng chứng từ UI đầy đủ không chạy lại trong Rework 5).

### 13.2. Baseline, môi trường và dữ liệu

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; 4 container healthy: `openerp-web` :8080 (rebuilt sau TASK-783; md5 `modules/inventory/main.js` = `a12284b5039699c5fe4dea0bd17ecb3f`, catalog `6cbb0784…`, attendance `40000a94…`, document-template `129fa4d4…`, form `ce1b022c…`, workflow `1816c9a0…`, org-structure `c23dce53…`), `openerp-backend` :8088 (Flyway `V12.13.0` applied, healthy), `openerp-postgres-primary` :5432, `openerp-redis` :6379; tenant QA `qa-s22-demo`; tài khoản QA local chỉ đọc từ TR §17, không chép secret vào evidence/log/docs mới; baseline snapshot/checksum lưu `evidence/rework5-2026-12-19/baseline.json`.
- **Môi trường QA:** Windows 10 Pro, Node v24.15.0, Playwright `e2e/node_modules/playwright`; Desktop `1440×1000` + Mobile emulation `390×844` (isMobile+hasTouch); selector `#id` ưu tiên (khi thiếu id ghi bug); 0 `console.error` do app; `overflow=0`; touch plugin-owned `>=40px` mobile.
- **Tài khoản/role:** V1 (`QA4_V1_SYSADMIN`), V2 (`QA4_V2_WAREHOUSE_ADMIN`), V3 (`QA4_V3_OPS_MANAGER`), V4 (`QA4_V4_OPS_STAFF`), NEG (`QA4_NEG_STOCK_WRITE`), admin (`qa-admin@example.com` — `TENANT_ADMIN`).
- **Dữ liệu seed Rework 5 (chỉ tenant `qa-s22-demo`, không phá dữ liệu demo, không reset):**
  - Map warehouse `QA5-MAP-780132A` (id `20ea9655-ff9a-4487-86b8-1d4532b9fe0d`) tạo qua API/UI bởi flow `R5-F03`; cập nhật tọa độ/address/clear_location kiểm qua flow.
  - Grid warehouse `QA5-GRID-780132` (`4ef33425-d3ef-4675-866b-338f96690f24`, FULL_TREE) với zone `QA5-Z1`/`QA5-Z2`, rack/bin QA5; các lần wizard tạo khu mới `QA5-WZ-<stamp>` (bump idempotency_key, dữ liệu additive).
  - Pagination seed: `seed-qa5-pagination-skus.json` — 105 SKU `QA5-PAGE-001..105` nâng tổng SKU `9 → 114`; core sample-records: `seed-qa5-sample-records.json` (25 bản ghi) + `seed-qa5-sample-records-page.json` (tạo thêm 103 `QA5-SR-PAGE-001..103`, tổng `128` cho test phân trang 100/trang + footer).
  - Dữ liệu QA4 cũ (kho W1–W3, SKU/QA4-LOT, chứng từ POSTED, stocktake, kỳ khóa, audit 599+ dòng) giữ nguyên phục vụ đọc/chi tiết/phân trang.
- **Luồng 15 phút (AC-10):** không chờ 15 phút, không sửa TTL/cấu hình backend; mô phỏng access token hết hạn bằng cách thay `openerp_token` trong localStorage bằng token sai (giữ refresh token thật) rồi thao tác; đo network/URL/storage; đối chiếu API trực tiếp `POST /api/v1/auth/refresh` (10 checks AC10-API-01..10) và surefire auth session/rotation tests. Context đo dùng `noSession` + seed localStorage một lần để không bị init script phục hồi token khi đo xóa 4 key.
- **OSM/Leaflet:** `tile.openstreetmap.org` / `nominatim.openstreetmap.org` không resolve từ shell QA → kiểm offline fallback bằng `page.route(... abort)` + nhập tay/validate/lưu/xóa; phần tải tile/geocoder online ghi **Not Run/Blocked do môi trường** (không Pass khống).

### 13.3. Ma trận AC → flow → phương pháp/điểm đo → evidence

| AC | Flow | Phương pháp / điểm đo chính | Evidence chính |
| :--- | :--- | :--- | :--- |
| AC-S13-005-01 | `R5-F01` | Desktop: 5 nhóm cấp 1, tab cấp 2 chỉ nhóm active, `aria-expanded/controls/current`; click nhóm/tab, keyboard Arrow/Home/End; F5/Back/Forward `?tab`/`?auditTab`/`?report`; mobile panel off-canvas `?nav=1`, đóng chọn mục/Esc/backdrop, focus trap, `overflow=0`; xung đột settings/inventory `?nav=1` | `R5-F01/{desktop,mobile}/*.png`, results `R5-F01` |
| AC-S13-005-02 | `R5-F02` | V1–V4 `data-home-variant`, thứ tự khối (`#inventory-home-content > section`), V4 nút primary/accent + cao >=48 mobile, thẻ counts vs `/workspace/overview` scoped `?warehouse_id=`, skeleton/error/retry, V1 read-only, mobile V4/V1 | `R5-F02/{desktop,mobile}/*.png`, results `R5-F02` |
| AC-S13-005-03 | `R5-F03` + API `AC03-API-01..14` | Map drawer create/edit: offline banner, validate lat/lng ngoài miền/thiếu cặp/address, nhập tay, click/drag marker, clear_location, lưu-đọc-F5-chi tiết, V1 read-only, mobile; geocoder offline 1 request; 14 API checks (persist, pair, range, address len, 403, audit, clear) | `R5-F03/{desktop,mobile}/*.png`, `api-results.json` |
| AC-S13-005-04 | `R5-F04` + API `AC04-API-00..12` | Grid `?view=grid&zone=`: chọn ô, keyboard, freeze/unfreeze drawer validation, default confirm, detail→list, zone filter, legacy bins fallback, wizard validation/preview/duplicates/save/idempotency/limit, F5/Back/V1 read-only/mobile; 13 API checks (bulk, replay, conflict, limit, 403, legacy) | `R5-F04/{desktop,mobile}/*.png`, `api-results.json` |
| AC-S13-005-05 | `R5-F05` | 11 màn/drawer detail + confirm summary: label 11px/value 12px, rowGap 6px, colGap 16px desktop/12px mobile, gapPx, overflowX=0, empty `—`, không raw value/UUID, desktop+mobile | `R5-F05/{desktop,mobile}/*.png`, results `R5-F05` |
| AC-S13-005-06 | `R5-F06` | Table: header sticky/footer cố định/chỉ vùng dữ liệu cuộn trên stock 51 dòng, audit 100 dòng/trang (đổi trang 2), core sample-records 128 dòng, module-admin, doctpl templates/outputs/emails/batch-jobs, attendance, catalog, form/workflow/org; context menu/ẩn cột/đổi thứ tự cột; desktop+mobile; platform Blocked | `R5-F06/{desktop,mobile}/*.png`, results `R5-F06` |
| AC-S13-005-07 | `R5-F07` + API `AC07-API-01..04` | Mặc định request/hiển thị `size=100`, options `[20,50,100,200]`, next page, F5/Back, size 20/200, audit size 50, mobile; SKU 114 rows (100+14), sample-records 128 rows, các consumer shared size 100; API default 20, explicit 100, clamp MAX 200; rule `ui_ux_standards.md` + `AGENTS.md` đã PM cập nhật | `R5-F07/{desktop,mobile}/*.png`, `api-results.json`, `static-results.json` |
| AC-S13-005-08 | `R5-F08` + API `AC08-API-01..06` | Mã + tên trên stock/detail/aging/XNT/stock-card/receipts/issues/transfers/stocktakes/lots/bin/warehouse/picker/home/context menu; fallback tên rỗng; không UUID/enum thô; mobile; 6 API checks DTO names | `R5-F08/{desktop,mobile}/*.png`, `api-results.json` |
| AC-S13-005-09 | `R5-F09` | Drawer kho/SKU/location: required/duplicate server, mỗi lỗi 1 nơi (inline/global, không toast), đo vị trí/chiều cao field không đổi, `aria-invalid`/`aria-describedby`, focus field đầu, dữ liệu giữ, đóng/mở lại lỗi xóa, mobile; tham chiếu F03/F04 | `R5-F09/{desktop,mobile}/*.png`, results `R5-F09` |
| AC-S13-005-10 | `R5-F10` + API `AC10-API-01..10` | Browser plugin inventory + core web: 401 → refresh single-flight → retry; rotation; 2 request đồng thời; refresh token sai → clear 4 key + login 1 lần + thông báo; API trực tiếp TTL/sliding 8h/absolute 7d/rotation/grace 15s/reuse revoke/logout; mobile app Not Run | `R5-F10/desktop/*.png`, `api-results.json`, `backend-test-summary.txt` |
| AC-S13-005-11 | `R5-F11` | Mobile settings `/settings/roles`, `/settings/modules`, `/settings/sample-records`, `/settings/apps/inventory/home`: sidebar ẩn mặc định, mở off-canvas `?nav=1`, không mở account drawer, Esc/backdrop/chọn mục, F5/Back/Forward, touch >=40/stable ID, conflict inventory nav; desktop >=lg sidebar; platform Blocked | `R5-F11/{desktop,mobile}/*.png`, results `R5-F11` |
| AC-S13-005-12 | `R5-F12` | Static (`.spec.ts`, inline template, native fetch, emoji), i18n parity vi/en 3 cặp + key template, stable ID/dup, console.error theo app, backend tests PG/Redis thật (inventory 49 + auth 36), API 47 checks, P0 regression backend/UI, docs, bug gate, evidence nhúng TR | `static-results.json`, `backend-test-summary.txt`, `baseline.json`, results `R5-F12` |

### 13.4. Tiêu chí Pass/Fail/Blocked/Not Run & verdict

- **Pass:** có baseline + bước/lệnh thật + actual khớp expected + evidence trong `rework5-2026-12-19/`; với AC P1/trường con phải đủ điều kiện (0 raw key, 0 emoji, overflow=0, touch mobile >=40, i18n parity).
- **Fail:** actual khác expected → lập file bug riêng `07_items/BUG-767..780_*.md` kèm severity (Critical/High/Medium/Low), AC/flow, bước tái hiện, evidence; không sửa code; không tự đóng bug. AC có điều kiện con Fail → AC ghi Fail.
- **Blocked / Not Run:** ghi rõ lý do và không Pass khống: (1) OSM tile/geocoder online — DNS môi trường; (2) platform layout mobile `/platform/*` — không có credential platform admin; (3) mobile Ionic app — không có server trong cụm 4 container; (4) hồi quy UI end-to-end chứng từ P0 đầy đủ — không chạy lại trong Rework 5 (backend test + API + các flow đọc Rework 5 đã chạy); (5) user guide Rework 5 chưa cập nhật trong working tree (TASK-782/PM).
- **Verdict QA:** chỉ Pass khi 0 bug Critical/High mở mới + mọi AC có evidence; còn Critical/High mở → verdict **Fail**, không sign-off/không đóng Sprint; QA verdict chỉ là khuyến nghị, PM/khách hàng quyết gate riêng.

### 13.5. Công cụ, script & lệnh đã chạy (local `.tmp/`, không commit)

| Script / artifact | Mục đích | Kết quả / log |
| :--- | :--- | :--- |
| `.tmp/s13-qa-rework5-lib.mjs` | Helper Playwright, API call, tracker console/request/response, snap screenshot, probe overflow/ID/raw key/emoji/touch | dùng chung cho F01–F12 |
| `.tmp/s13-qa-rework5-b1.mjs` | Flow F01 (nav/tab 2 tầng), F02 (home V1–V4), F03 (map offline/manual/validate/CRUD) | results `qa-rework5-results.json` |
| `.tmp/s13-qa-rework5-b2.mjs` | Flow F04 (grid/wizard), F05 (spacing 11 màn detail) | results |
| `.tmp/s13-qa-rework5-b3.mjs` | Flow F06 (table footer 11 nhóm màn + context menu/columns), F07 (mặc định 100 + phân trang + rule/API) | results |
| `.tmp/s13-qa-rework5-b4.mjs` | Flow F08 (mã + tên), F09 (validation 1 nơi/khổng xô lệch) | results |
| `.tmp/s13-qa-rework5-b5.mjs` | Flow F10 (session refresh/rotation/reuse browser + API cross-check), F11 (mobile settings off-canvas/platform/desktop) | results |
| `.tmp/s13-qa-rework5-static.mjs` | Static checks, i18n parity, surefire summary, baseline md5 | `evidence/.../static-results.json`, `backend-test-summary.txt`, `baseline.json` |
| `.tmp/s13-qa-rework5-b6.mjs` | Flow F12 tổng hợp hồi quy AC-12 (static/i18n/console/backend/API/P0/docs/bug gate/evidence) | results |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | Kiểm link/ID/duplicate items toàn sprint | kết quả thật ghi ở TR 8.0 §18.12 + TASK-781 |

- **Evidence mới:** chỉ trong `08_testing/evidence/rework5-2026-12-19/` (`R5-F01..R5-F12/` ảnh full-viewport; `qa-rework5-results.json`; `api-results.json`; `static-results.json`; `backend-test-summary.txt`; `baseline.json`; `seed-qa5-*.json`); **không sửa** evidence cũ `rework2-2026-12-16/`, `rework4-2026-12-18/`; toàn bộ ảnh mới nhúng trong TR 8.0 §18.


## 14. Lịch sử phiên bản

| Version | Ngày | Owner | Thay đổi |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | `sdlc-qa` | Kế hoạch ban đầu cho HEAD `77064168`, scope/luồng sơ bộ; đối chiếu TR 1.0/2.x. |
| 2.0 | 2026-12-16 | `sdlc-qa` | Rework 2026-12-15/16: baseline `d3cf416e`, 12 flow Dual-Mode 196 ảnh, TR 3.1 Pass; API contract BUG-352..355. |
| **3.0** | **2026-12-16** | **`sdlc-qa`** | **Rework 2 theo DES-UI 0.5 §11–§12 / TASK-665: baseline `f5bbe582`; route số nhiều + assertion đúng segment; luồng FL-13 đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy-url; ảnh đối chứng `baseline-*` (live) / `reference-*` S05/S07/S12 (historical) + manifest, ảnh `/warehouse` số ít bị loại; script `inventory-rework2-*`; backend 25/0/0 + API 46 PASS/0 FAIL chạy ở bước chuẩn bị; UI rework 2 `Not Run` chờ Dev xong.** |
| **3.1** | **2026-12-16** | **`sdlc-qa`** | **Chuẩn bị TR 4.1 (không chạy QA/không ký TR): tách dataset — `phase2` giữ KHO-HCM ≤20 dòng cho FL-06, `sticky` mới tạo ≥30 dòng trên KHO-VIS/SP-VIS riêng cho FL-13 (guard chặn rò rỉ/bẩn); FL-06 pageThrough `size=200` so `counted_qty` toàn bộ + giữ blind; FL-13 bỏ assertion `touchUnder40` desktop (N/A), mobile yêu cầu vùng cuộn `>=120px`, resize 720 `>0`, sticky `scrollTop>=60` kèm vùng cuộn có nghĩa; FL-01/02/03/08 mobile tap chờ DOM/hit-test nhưng không ép Pass (call log `.tmp/s13-rework2-mobile-click.log`); `navTab` voucher dùng `size=200`; bổ sung §7.1 kế hoạch chạy TR 4.1. `node --check` cả 2 script đạt.** |
| **4.0** | **2026-12-18** | **`sdlc-qa`** | **Rework 4 (CONF-S13-004 0.1): baseline `develop` `4b4bdda6` + working tree Rework 4; 24 AC (20 P0 + 4 P1), 4 vai + NEG, seed qua IAM REST/fixture, Dual-Mode Desktop `1440×1000` + Mobile `390×844`; kế hoạch §10 + thực thi thật: backend 35/0/0, setup 77/77 + matrix 265/265, static 13/13, browser 24 flow/177 bước (165 Pass/11 Fail/1 Not Run), 220 ảnh; defect BUG-731..743 (7 High/5 Medium/1 Low); verdict Fail — chờ PM gate `TASK-771`/Dev fix. Giữ nguyên lịch sử 1.0–3.1.** |
| **4.1** | **2026-12-18** | **`sdlc-qa`** | **Retest FIX1 theo `TASK-770`/`HANDOFF-S13-REWORK4-FIX1-QA` 0.1: backend 39/0/0/0 PostgreSQL thật (`openerp_test_s13_r4`) + Redis thật; 12 flow bug (13 bug `BUG-731..743`) 52/52 bước Pass → Verified — Done; 15 flow AC 103 bước (100 Pass/2 Fail/1 Not Run), 215 ảnh nhúng TR 6.0; static 15/15; AC P0 16 Pass/4 Fail (`AC-18` BUG-745, `AC-19`/`AC-20` BUG-744, `AC-24` High mở), P1 4 Not Run khung; phát hiện BUG-744 High + BUG-745 Medium (Open); verdict Fail; check-docs/scope ở TR 6.0 §13.9. Giữ nguyên lịch sử 1.0–4.0.** |
| **4.2** | **2026-12-19** | **`sdlc-qa`** | **Retest FIX2 theo `TASK-770`/`HANDOFF-S13-REWORK4-FIX2-QA` 0.1: thêm §12 kế hoạch retest FIX2 (`BUG-744` High + `BUG-745` Medium, regression toàn bộ 20 AC P0 không kế thừa Pass 6.0 + 4 P1 Not Run khung, kiểm nhanh 13 bug FIX1, Dual-Mode, evidence mới chỉ `retest2/`, một TR canonical 7.0); QA đã thực thi, kết quả thật tại TR-S13-001 7.0 §15; giữ nguyên lịch sử 1.0–4.1 và §11/§12 (lịch sử chuyển thành §13).** |
| **5.0** | **2026-12-19** | **`sdlc-qa`** | **Rework 5 theo `HANDOFF-S13-REWORK5-QA` 0.1 / `CONF-S13-005` §3 (`AC-S13-005-01..12`): bổ sung §13 kế hoạch kiểm thử Rework 5 (baseline `feat/sprint-13-rework4-inventory` HEAD `486e18f5` + working tree Rework 5 chưa commit; 4 container healthy; tenant `qa-s22-demo`; Flyway `V12.13.0`; seed QA5 SKU 105 + sample-records 128 + warehouse/map/grid QA5; Dual-Mode Desktop `1440×1000` + Mobile `390×844`; 12 flow `R5-F01..R5-F12`; evidence mới `rework5-2026-12-19/`; offline OSM mock/fallback + nhập tay, online Not Run/Blocked; mô phỏng access hết hạn cho AC-10; một TR canonical 8.0). QA đã thực thi, kết quả thật tại TR-S13-001 8.0 §18; giữ nguyên lịch sử 1.0–4.2.** |
| **5.1** | **2026-12-19** | **`sdlc-qa`** | **Retest FIX1 Rework 5 theo `HANDOFF-S13-REWORK5-FIX1-QA` 0.1: bổ sung §15 kế hoạch retest FIX1 (13 bug `BUG-767..779`, 12 flow `R5-F01..R5-F12` với kỳ vọng cập nhật theo thay đổi có chủ đích của FIX1: `?settingsNav=1`/`?platformNav=1`, mobile ID prefix `settings-nav-mobile-*`/`platform-nav-mobile-*`, `OrganizationService` gọi `/api/v1/org/*`, lọc `HttpResponse` khi refresh, mail-channels 200, height chain bảng, wizard chọn `zone=<newId>`; baseline `feat/sprint-13-rework4-inventory` HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit; evidence mới chỉ `rework5-fix1-2026-12-19/`; một TR canonical 8.1 §19). QA đã thực thi, kết quả thật tại TR-S13-001 8.1 §19 (12 flow/183 bước: 179 Pass/0 Fail/2 Blocked/2 Not Run; 13/13 bug Verified — Done; AC-S13-005 12/12 Pass; 149 PNG; verdict QA Pass); giữ nguyên lịch sử 1.0–5.0.** |
| **5.2** | **2026-12-21** | **`sdlc-qa`** | **Retest follow-up 2 theo `TASK-787` / `HANDOFF-S13-FOLLOWUP2-QA` 0.1: bổ sung §16 kế hoạch retest follow-up 2 (5 bug `BUG-781..785`; viewport `1440×1000`, `390×844`, `768×700`, `840×700`, `900×800`, `911×433`, `900×450`, `860×440`, `800×420`, `390×420`; request tracker 0 request list; hồi quy consumer `app-pagination` + end-to-end; evidence mới chỉ `followup2-2026-12-21/` 149 ảnh; một TR canonical 8.3 §22). QA đã thực thi, kết quả thật tại TR-S13-001 8.3 §22 (7 flow/121 bước: 117 Pass / 0 Fail / 1 Observed / 3 Not Run; 5/5 bug Verified — Done; 149 ảnh mới; verdict Pass phạm vi follow-up 2); giữ nguyên lịch sử 1.0–5.1.** |
| **5.3** | **2026-12-21** | **`sdlc-qa`** | **Bổ sung 8.4 theo `TASK-787` / `BUG-786` 0.2 / `HANDOFF-S13-FOLLOWUP2C-DEV` 0.1: bổ sung §17 kế hoạch retest `BUG-786` (kho & SKU × Desktop `1440×1000`, `840×700` + Mobile `390×844`) + chạy lại F01–F07 + chụp lại toàn bộ ảnh `followup2-2026-12-21/` trên bundle cuối `e402d8f6…` (thay 12 ảnh trùng md5 cũ, thêm 8 ảnh `BUG-786`; cross-dir md5 overlap 0); một TR canonical `TR-S13-001` 8.4 §22 cập nhật + §23. QA đã thực thi, kết quả thật tại TR 8.4 §23 (retest `BUG-786` Pass 6/6 tổ hợp; 6/6 bug `BUG-781..786` Verified — Done; 7 flow/121 bước: 118 Pass / 0 Fail / 0 Observed / 3 Not Run; 157 ảnh mới; verdict Pass phạm vi follow-up 2); giữ nguyên lịch sử 1.0–5.2.** |
| **5.4** | **2026-12-21** | **`sdlc-qa`** | **Bổ sung 8.5 theo `TASK-787` / `BUG-787` 0.2 / `HANDOFF-S13-FOLLOWUP2D-DEV` 0.1: bổ sung §18 kế hoạch retest `BUG-787` (matrix 28 màn × 5 viewport `1440×1000`/`1366×768`/`840×700`/`840×560`/`390×844`; tab/subpage; regression `BUG-781..786`; 22 ảnh f08 mới `f08-module-scroll/`; một TR canonical `TR-S13-001` 8.5 §24). QA đã thực thi, kết quả thật tại TR 8.5 §24 (retest `BUG-787` Pass; 7/7 bug `BUG-781..787` Verified — Done; 140 dòng matrix: 139 Pass / 0 Fail / 1 N/A; 145 bước tab/subpage: 128 Pass / 0 Fail / 17 Not Run; 22 ảnh f08 mới — tổng 179 ảnh cross-dir md5 0; verdict Pass phạm vi follow-up 2; OBS-8 mới). Giữ nguyên lịch sử 1.0–5.3.** |

## 15. Kế hoạch retest FIX1 Rework 5 (2026-12-19; bản 5.1 — kết quả thật tại TR-S13-001 8.1 §19) — LỊCH SỬ

- **Đầu vào:** [HANDOFF-S13-REWORK5-FIX1-QA](../07_items/00_HANDOFF-S13-REWORK5-FIX1-QA.md) 0.1 (2026-12-19) · [HANDOFF-S13-REWORK5-FIX1-WEB](../07_items/00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1-BE](../07_items/00_HANDOFF-S13-REWORK5-FIX1-BE.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §3 (`AC-S13-005-01..12`) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.0 §18** (Fail — 13 bug `BUG-767..779` Open) · 13 bug file · [TASK-781](../07_items/TASK-781_qa_tr_canonical_rework5.md).
- **Baseline (PM xác nhận, QA kiểm lại bằng `baseline.json`):** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree Rework 5 + **FIX1 chưa commit**; 4 container healthy; `openerp-web` :8080 md5 served==local: inventory `95abe96f2afa64f2764146e454d55c7a`, catalog `392ef24be05a1b9436b3dea0a3acd443`, attendance `f5816e97fad51b7d786d8690d34173bf`, document-template `8d5bb5bbb0dabd405944b24732a21690`, form `f31bc4bb5e00cbc2a1d2ba7de260e68f`, workflow `987a4962995ec1791164c9ad2d018de5`, org-structure `01e0b01d40619259844a28f95cd65400`; `openerp-backend` :8088 FIX1 healthy, Flyway `V12.13.0` không migration mới; `openerp-postgres-primary`/`openerp-redis` không đụng; tenant QA `qa-s22-demo`; **không reset/xóa DB/Redis/volume/container**; không sửa code/guide/rules/reading guide/handoff dev; không commit/push; không ghi secret/token/password vào docs/evidence/log mới.
- **Dữ liệu additive FIX1 (không xóa fixture QA5 cũ):** zone Dev smoke `QA5-FIX1-WZ-458321` (id `938b4565-d82e-4972-a7ff-020c67d160e2`, 6 ô, kho `4ef33425-d3ef-4675-866b-338f96690f24`); QA tạo thêm zone qua wizard trong cùng kho; kho map `QA5-MAP-*` additive; giữ nguyên SKU 114, sample-records 128, audit 683.
- **Thay đổi hành vi có chủ đích của FIX1 (kỳ vọng cập nhật):** plugin route settings dùng `?settingsNav=1` (route thường vẫn `?nav=1`); inventory mobile nav `?nav=1`; platform plugin `?platformNav=1`; mobile settings ID prefix `settings-nav-mobile-*`/`platform-nav-mobile-*` (desktop canonical giữ); `OrganizationService` gọi `/api/v1/org/branches`, `/api/v1/org/departments`, `/api/v1/org/memberships?all=true` (+ `/api/v1/iam/users`); BUG-772 lọc `filter instanceof HttpResponse` trong `SessionRefreshService`; BUG-778 mail-channels 200; BUG-771 height chain; BUG-770 wizard chọn `zone=<newId>`.
- **Phạm vi kiểm thử:**
  1. Retest **13 bug `BUG-767..779`** (5 High: BUG-767/771/772/773/774; 8 Medium: BUG-768/769/770/775/776/777/778/779) theo bước tái hiện + tiêu chí §5 từng bug → cập nhật bug file `Verified — Done` hoặc `Reopened` kèm actual/evidence.
  2. Chạy lại **12 flow `R5-F01..R5-F12`** end-to-end Dual-Mode Desktop `1440×1000` + Mobile emulation `390×844` với kỳ vọng FIX1; mỗi bước có expected/actual/evidence/URL, tracker console/request/response.
  3. Bảng verdict **`AC-S13-005-01..12`** (Pass/Fail/Blocked/Not Run; ghi rõ giới hạn môi trường).
  4. Hồi quy: backend tests (inventory + auth + document-template FIX1; PostgreSQL/Redis thật, không H2/mock), API cross-check, static/i18n/stable-ID/emoji, user guide 3.0 (AC-12(e)), deployment/developer guide.
  5. Kiểm chứng bổ trợ: `bug776-org-api.json` (org API 200), `bug778-doctpl-mail-channels.json` (200/401 + desktop/mobile settings), `voucher-ui-readflow.json` (luồng chứng từ đại diện V4 desktop 4 bước).
- **Ma trận flow → AC → bug trọng tâm:**

| Flow | AC | Bug trọng tâm |
| :--- | :--- | :--- |
| R5-F01 | AC-S13-005-01 | BUG-767, BUG-769 |
| R5-F02 | AC-S13-005-02 | BUG-768 |
| R5-F03 | AC-S13-005-03 | (hồi quy) |
| R5-F04 | AC-S13-005-04 | BUG-770 |
| R5-F05 | AC-S13-005-05 | (hồi quy) |
| R5-F06 | AC-S13-005-06 | BUG-771, BUG-776, BUG-777, BUG-778, BUG-779 |
| R5-F07 | AC-S13-005-07 | (hồi quy) |
| R5-F08 | AC-S13-005-08 | (hồi quy) |
| R5-F09 | AC-S13-005-09 | (hồi quy) |
| R5-F10 | AC-S13-005-10 | BUG-772 |
| R5-F11 | AC-S13-005-11 | BUG-767, BUG-773, BUG-774, BUG-775 |
| R5-F12 | AC-S13-005-12 | bug gate 13/13, static/i18n/backend/API/docs/guide |

- **Script & lệnh (local `.tmp/s13-qa-rework5-fix1-*`, không commit):** `s13-qa-rework5-fix1-lib.mjs` (helper Playwright/API/snap/tracker), `-api.mjs` (47 API checks), `-static.mjs` (static/i18n/surefire/baseline/guide), `-b1.mjs` (F01–F03), `-b2.mjs` (F04–F05), `-b3.mjs` (F06–F07), `-b4.mjs` (F08–F09), `-b5.mjs` (F10–F11), `-b6.mjs` (F12), `-bug776.mjs`, `-bug778.mjs`, `-voucher-read.mjs`.
- **Evidence:** mới **chỉ** `08_testing/evidence/rework5-fix1-2026-12-19/` (ảnh full-viewport `R5-F01..R5-F12/{desktop,mobile}/` + JSON results/API/static/baseline/backend/voucher/bug); **không sửa** `rework5-2026-12-19/` và evidence cũ; toàn bộ ảnh mới nhúng trong TR 8.1 §19.6; một TR canonical duy nhất `01_TR-S13-001_inventory_acceptance.md` (8.0 → 8.1).
- **Tiêu chí verdict:** chỉ `Pass` khi 13/13 bug `Verified — Done`, 0 Critical/High mở, 0 bước Fail, AC-S13-005 được chứng minh bằng evidence; mọi phần chưa chạy ghi `Not Run`/`Blocked` (platform screens/layout mobile nếu thiếu credential platform admin — không Pass khống; mobile Ionic app; OSM online tile/geocoder do DNS; hồi quy UI chứng từ tạo→post đầy đủ nếu không chạy, thay bằng luồng đại diện + backend + API). Nếu còn Critical/High mở → verdict `Fail` rõ ràng. QA không tự ký thay PM/khách hàng; customer/reviewer Pending; PM gate `TASK-782`/`REV-S13-006`.
- **Kết quả thật:** xem TR-S13-001 **8.1 §19** (12 flow/183 bước: 179 Pass / 0 Fail / 2 Blocked / 2 Not Run; 13/13 bug Verified — Done; AC-S13-005 12/12 Pass; 149 PNG; verdict QA Pass).

## 16. Kế hoạch retest follow-up 2 (2026-12-21; bản 5.2 — kết quả thật tại TR-S13-001 8.3 §22)

- **Đầu vào:** [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [HANDOFF-S13-FOLLOWUP2-QA](../07_items/00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 · [HANDOFF-S13-FOLLOWUP2-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2-DEV.md) 0.1 · [HANDOFF-S13-FOLLOWUP2B-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 · [BUG-781](../07_items/BUG-781_table_footer_pagination_left_clustered.md) · [BUG-782](../07_items/BUG-782_settings_layout_menu_missing_768_1023.md) · [BUG-783](../07_items/BUG-783_inventory_table_footer_clipped_low_viewport.md) · [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) · [BUG-785](../07_items/BUG-785_drawer_tab_interactions_reload_list.md) · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.2 §21** (nguồn bug) · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md).
- **Baseline (QA kiểm lại, `baseline.json`):** branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244a3922bd5b2e317740e3a6d588665dcc2` + working tree Dev fix gói 1 (layout/footer `BUG-782/783`) + gói 2 (map/list `BUG-784/785`) chưa commit; 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad` (1,168,238 bytes), i18n vi `ff0a5290dfc4fe1460f0290f176b229b`, settings chunk `4dbff4bc84587c250666508662633f0b`, core CSS `38f84f45d0b6d77e2f3857d91308f176`, pagination chunk `9a2a464021524c8a29ca159e2f661521`, `index.html` `18ef4ad910ccfa3fe48a42fb832b7ce5`; plugin `styles.css` served `ec27c5c042ba65bc85953ce486526dea` khác local `7af1080c97ea47b99eaf567b1875efff` do quét Tailwind (kiểm marker); `GET /api/v1/inventory/workspace/map-config` trả Esri ArcGIS World Street Map `{z}/{y}/{x}` + Photon `https://photon.komoot.io/api/` (`max_zoom=19`, `geocoder_enabled=true`); tenant `qa-s22-demo`; **không reset/xóa DB/Redis/volume/container**; không ghi token/password vào evidence/log/docs mới; không sửa code.
- **Phạm vi kiểm thử:**
  1. Retest 5 bug: `BUG-781` footer dàn trái–phải desktop + đối chứng consumer; `BUG-782` rail/menu layout tổng 768–1023px + menu → Quản lý kho → Danh mục kho/SKU → drawer + Role Matrix/settings 840px + mobile off-canvas; `BUG-783` footer trọn main/viewport tại 911×433, 900×450, 860×440, 800×420, 390×420 + sticky header + phân trang; `BUG-784` tile Leaflet Esri thật, click/chạm + kéo marker, Photon 5 kết quả, lưu/F5 giữ tọa độ, V1 read-only, 0 link OSM, offline nhập tay; `BUG-785` 0 request list cho tab/view/zone/ô/wizard/đóng drawer + audit drawer + drawer/màn khác + lots/serials + deep link/F5/Back/Forward.
  2. Hồi quy consumer `app-pagination` (core module-admin, sample-records + phân trang, catalog admin, document-template, attendance; platform/mobile roles nếu truy cập được) và luồng end-to-end Desktop 1440×1000 + Mobile 390×844 (đăng nhập UI → menu layout tổng → kho/SKU/tồn/chứng từ/kỳ/audit/policy).
  3. Kiểm chứng bổ trợ: backend inventory tests trên PostgreSQL/Redis thật (không H2/mock); i18n; static (0 `.spec.ts`/inline/emoji/selector `#id` CSS mới); check-docs.
- **Viewport bắt buộc (Dual-Mode, Playwright):** Desktop `1440×1000`; Mobile emulation `390×844` (isMobile/hasTouch); `768×700`, `840×700`, `900×800`; chiều cao thấp `911×433`, `900×450`, `860×440`, `800×420`, `390×420`. Mỗi bước ghi actual/expected, `overflow`, `console.error`, request count trước/sau; selector `#id` ổn định.
- **Evidence (yêu cầu trực tiếp Chủ dự án 2026-12-21 — ảnh mới 100%):** chỉ `08_testing/evidence/followup2-2026-12-21/<flow>/<viewport>/<ascii-kebab>.png`; **không tái dùng/dán/copy ảnh cũ**, không ảnh giả; ảnh full-viewport, đúng route/state sau fix, không token/password; toàn bộ ảnh mới nhúng trong TR 8.3 §22.9 (đường dẫn tương đối thật); ảnh §18/§19 và thư mục evidence cũ giữ lịch sử, không sửa.
- **Tài liệu cập nhật:** một TR canonical `TR-S13-001` **8.2 → 8.3** (§22; đầu TR ghi rõ "Ảnh nghiệm thu mới nhất đợt follow-up 2 ngày 2026-12-21: §22 — `evidence/followup2-2026-12-21/` (149 ảnh mới)"; §7.4 Evidence index; §16 lịch sử; §18/§19/§21/ảnh cũ đánh dấu lịch sử); 5 bug file cập nhật `Verified — Done` nếu Pass thật; `TASK-787`; handoff §5.
- **Tiêu chí verdict:** chỉ Pass khi 5/5 bug Pass thật kèm ảnh/evidence; 0 Fail; 0 Critical/High mở trong phạm vi; phần chưa chạy ghi rõ Not Run/Blocked (không Pass khống); QA không tự ký thay PM/khách hàng.
- **Kết quả thật:** TR-S13-001 **8.3 §22** — 7 flow/121 bước: **117 Pass / 0 Fail / 1 Observed / 3 Not Run**; **5/5 bug Verified — Done**; **149 ảnh mới 100%**; backend inventory 49 tests 0 failure/0 error/0 skip EXIT 0; i18n EXIT 0; check-docs `EXIT 0 — markdownFiles=245, checkedLinks=4822, checkedItems=887, checkedDocumentIds=200, errors=[] (0 lỗi)`; verdict **Pass phạm vi follow-up 2**.

## 17. Kế hoạch bổ sung 8.4 — retest `BUG-786` + chụp lại toàn bộ ảnh follow-up 2 trên bundle cuối (2026-12-21; bản 5.3 — kết quả thật tại TR-S13-001 8.4 §22 + §23)

- **Đầu vào:** [BUG-786](../07_items/BUG-786_row_menu_button_context_menu_closes_on_scroll.md) 0.2 (`Fixed — chờ QA retest`) · [HANDOFF-S13-FOLLOWUP2C-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2C-DEV.md) 0.1 · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [HANDOFF-S13-FOLLOWUP2-QA](../07_items/00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.3 §22** (nền) / **8.4 §23** (kết quả thật).
- **Bối cảnh:** Dev sửa `BUG-786` trong 2 file shared context-menu (`focus({ preventScroll: true })`, bỏ qua scroll nội bộ panel, trả focus trigger không cuộn, bù offset containing block transformed) + rebuild/redeploy chỉ `openerp-web`; backend không đổi. Bundle served đổi `0cea61c5…` → `e402d8f6950677a31ccc25fa029ea2f7` (1,168,964 B); `index.html` `4f02624c3626e292a6feb3c1df0751ac`.
- **Kiểm chứng trước khi test/chụp ảnh (bắt buộc):** 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); `/healthz` 200; `/q/health/ready` 200; md5 served == local `modules/inventory/main.js` `e402d8f6…`, 10/10 module bundles served == local; 6/6 tài khoản QA local login `HTTP 200`; map-config Esri ArcGIS + Photon; không reset/xóa DB/Redis/volume/container; không ghi token/password vào log/docs/ảnh.
- **Phạm vi kiểm thử:**
  1. Retest `BUG-786` theo `HANDOFF-S13-FOLLOWUP2C-DEV` 0.1: kho (`#inventory-warehouse-row-menu-4ef33425-…`) & SKU (`#inventory-sku-row-menu-60975053-…`) × Desktop `1440×1000`, `840×700` + Mobile `390×844` — bấm nút `...` → menu `#inventory-context-menu` mở, giữ mở >500 ms (quan sát 120/650/1300 ms), vị trí trong viewport gần nút/đúng host, đủ 6 mục kho/7 mục SKU, focus mục đầu; chọn "Xem chi tiết" mở đúng drawer, đóng không lưu (0 write); Escape đóng + trả focus trigger; click ngoài đóng; cuộn nền đóng; cuộn nội bộ panel không tự đóng (nếu panel tràn); chuột phải dòng vẫn đủ mục; không cuộn bảng khi mở/đóng; 0 `console.error`/`pageerror`.
  2. Chạy lại F01–F07 trên bundle cuối (7 flow / 121 bước) để tạo lại toàn bộ ảnh evidence; giữ nguyên phạm vi/viewport của §16.
  3. Chụp lại toàn bộ `08_testing/evidence/followup2-2026-12-21/` trên bundle cuối (mới 100%): thay 12 ảnh từng trùng md5 evidence cũ ở 8.3 bằng trạng thái UI hợp lệ khác biệt (cuộn bảng, chọn bản ghi/phạm vi/số dòng khác, lọc/tìm kiếm); thêm 8 ảnh `BUG-786`; kiểm md5 toàn bộ ảnh mới so với mọi ảnh cũ ngoài thư mục mới → **cross-dir overlap = 0**; không sửa/xóa thư mục evidence cũ; không ảnh giả.
- **Tiêu chí verdict:** chỉ Pass khi retest `BUG-786` Pass thật 6/6 tổ hợp kèm ảnh/evidence trên bundle cuối; F01–F07 0 Fail; 0 Critical/High mở trong phạm vi; 157 ảnh mới trên bundle cuối, cross-dir md5 0; 3 bước Not Run ghi rõ (không Pass khống); check-docs 0 lỗi; QA không tự ký thay PM/khách hàng.
- **Kết quả thật:** TR-S13-001 **8.4** — retest `BUG-786` **Pass 6/6 tổ hợp → Verified — Done** (6/6 bug `BUG-781..786` Verified — Done); F01–F07 121 bước: **118 Pass / 0 Fail / 0 Observed / 3 Not Run**; **157 ảnh mới 100%** trên bundle cuối (142 md5 duy nhất; 14 nhóm/29 file trùng trong thư mục mới do cùng trạng thái UI; **cross-dir md5 overlap = 0**; 12/12 file từng trùng md5 cũ đã đổi); additive +2 kho `QA6-MAP-F2D-202612210619` / `QA6-MAP-F2M-202612210619` (kho 44 → 46, audit 687 → 690); check-docs EXIT 0 — markdownFiles=247, checkedLinks=4860, checkedItems=888, checkedDocumentIds=201, errors=[] (0 lỗi); verdict **Pass phạm vi follow-up 2**.
- **Giới hạn:** panel 6/7 mục không tràn → nhánh cuộn nội bộ panel kiểm bằng sự kiện scroll trên panel; desktop menu lệch ~5px do đo width panel lúc render đầu (trong viewport, clickable); mobile bottom sheet theo host (cách mép 8px); backend/i18n/static không chạy lại (không đổi code backend/i18n/static; kết quả 8.3 giữ).


## 18. Kế hoạch bổ sung 8.5 — retest `BUG-787` (màn module bị cắt nội dung không scroll) + 22 ảnh f08 trên bundle cuối (2026-12-21; bản 5.4 — kết quả thật tại TR-S13-001 8.5 §24)

- **Đầu vào:** [BUG-787](../07_items/BUG-787_module_screens_content_clipped_without_scroll.md) 0.2 (`Fixed — chờ QA retest`) · [HANDOFF-S13-FOLLOWUP2D-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2D-DEV.md) 0.1 · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [HANDOFF-S13-FOLLOWUP2-QA](../07_items/00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) **8.4 §22/§23** (nền) / **8.5 §24** (kết quả thật).
- **Bối cảnh:** phản hồi trực tiếp Chủ dự án 2026-12-21 (*"rất nhiều màn nội dung bị che khuất nhưng không cho scroll"*); Dev sửa `BUG-787` trong 6 file frontend/scroll (module host mount `overflow-hidden` → `overflow-auto`; office-webapp root `height:100%` + titlebar `min-width:0`; workflow/form `@media (max-height:640px)` main scroll + bảng min 16rem + builder tabs/bố cục 1279px) + rebuild/redeploy chỉ `openerp-web`; backend không đổi. Bundle served cuối: `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (nguồn không đổi), loader chunk `chunk-DMsNgkRA.js` `1c9c2662…` (mount `overflow-auto`), 10/10 module + 12/12 index refs served==local.
- **Kiểm chứng trước khi test/chụp ảnh (bắt buộc):** 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); `/healthz` 200; `/q/health/ready` 200; md5 served==local 10/10 module bundles + `index.html` + core refs/loader chunk; module CSS served đủ marker BUG-787 (`onlyServed=0`, đã kiểm nội dung không kết luận theo md5 CSS); 6/6 tài khoản QA local login `HTTP 200`; manifest mobile không có screen form (desktop-only); dữ liệu trước test kho 46/SKU 114/lots 39/audit 690; không reset/xóa DB/Redis/volume/container; không ghi token/password vào log/docs/ảnh.
- **Phạm vi kiểm thử:**
  1. Matrix **28 màn × 5 viewport** (`1440×1000`, `1366×768`, `840×700`, `840×560`, `390×844`): 10 module (employee, attendance, form, workflow, catalog, document-template, in-app-notification, org-structure, office-webapp; 14 route inventory gồm home/warehouses/skus/lots/stock/receipts/issues/transfers/stocktakes/reports/stock-card/period-locks/policy/audit) + core (`/dashboard`, `/settings/roles`, `/settings/modules`, `/settings/system`, `/settings/sample-records`). Đo mount/root ch/sh/cw/sw, scrollable ancestor, clipped overflow-hidden không scroll thay thế, vùng cuộn tiny (<80px), wheel/touch tới cuối nội dung cuối, nội dung ngang cuộn/wrap, nội dung vượt khung sau khi cuộn hết, dòng cuối bảng, overflow trang, console.error/pageerror, write request.
  2. Ca người dùng phản hồi: employee 840×700 trước/sau cuộn + 840×560 + 390×844 cuộn tới dòng cuối bảng (Shadow DOM); office-webapp 840×700/840×560/390×844 (không cắt "Sẵn sàng"/"Thông tin", không tràn ngang, workspace cuộn được); workflow 840×560 bảng (không còn 17px) + builder 840×700 vùng cuộn; form 840×560 (không còn 45px) + builder 840×700; attendance/catalog/document-template/in-app-notification/org-structure không cắt; inventory giữ inner scroll/footer/không double scrollbar; core settings không cắt.
  3. Tab/subpage: employee tabs; workflow tabs (inbox/flows/builder/runs/reports); form tabs + builder desktop; document-template tabs + settings sub-tabs; org tabs; catalog views; attendance desktop tabs (840×700/560) + mobile tabs (390×844).
  4. Regression `BUG-781..786` trên bundle cuối: footer 911×433 + 1440×1000 trái–phải, map tiles Esri/Photon + không link OSM, context menu nút `...` giữ mở, drawer tab zero-reload (đo request), mobile 390×844 inventory + module.
  5. Evidence mới: **22 ảnh f08** tại `08_testing/evidence/followup2-2026-12-21/f08-module-scroll/<viewport>/<ascii-kebab>.png` (full-viewport, mới 100%, không sửa 157 ảnh cũ; cross-dir md5 overlap 0); nhúng đầy đủ §22.9.8; cập nhật một TR canonical `TR-S13-001` 8.4 → 8.5 (§24 addendum, §22.9.8, §7.4, §16), `BUG-787` Verified — Done, `BUG-781..786` tham chiếu nhẹ, `TASK-787`, handoff §5; check-docs.
- **Tiêu chí verdict:** chỉ Pass khi `BUG-787` Pass thật trên bundle cuối kèm số đo/ảnh; 0 Fail; 0 Critical/High mở trong phạm vi; các điểm chưa chạy/N/A/Observed ghi rõ (không Pass khống); 22 ảnh f08 mới unique, cross-dir md5 0, 157 ảnh cũ không sửa; check-docs 0 lỗi; QA không tự ký thay PM/khách hàng.
- **Kết quả thật:** TR-S13-001 **8.5 §24** — retest `BUG-787` **Pass → Verified — Done**; matrix 140 dòng: **139 Pass / 0 Fail / 1 Not Applicable** (`form@390×844`); tab/subpage 145 bước: **128 Pass / 0 Fail / 17 Not Run**; ca chuyên biệt 21/21 Pass; regression `BUG-781..786` Pass; **22 ảnh f08 mới** (tổng thư mục follow-up 2 = **179 PNG**: 157 cũ không sửa + 22 mới; 164 md5 duy nhất; **cross-dir overlap 0**); **7/7 bug `BUG-781..787` Verified — Done**; 1 OBS-8 mới (inventory-policy wheel/touch trap do `overscroll-behavior: contain` có sẵn — ngoài 6 file sửa; §24.8, đề nghị PM cấp BUG ID nếu muốn xử lý); backend/i18n/static 8.3 giữ nguyên; check-docs `EXIT 0 — markdownFiles=249, checkedLinks=4926, checkedItems=889, checkedDocumentIds=202, errors=[] (0 lỗi)`; verdict **Pass phạm vi follow-up 2**.
- **Giới hạn:** Not Run màn Platform (không có credential platform-admin local); Not Applicable `form@390×844` (desktop-only); Not Run 17 bước tab responsive; Observed 404 `/api/v1/employee/me` có sẵn + OBS-8; chỉ chạy Chromium Playwright; không kiểm sâu lưu/publish; không tạo additive (kho 46/SKU 114/lots 39/audit 690).
