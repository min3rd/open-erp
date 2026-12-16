# [TP-S13-001] Kế hoạch kiểm thử `plugins/inventory` — Sprint 13 (rework 2026-12-15/16)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S13-001 / Test Plan (Bước 08) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Reviewed (Self-reviewed) / **2.0** / 2026-12-16 09:35 (+07) |
| Owner / reviewer | `sdlc-qa` / PM (nhận kết quả) |
| Đầu vào | [00_READING_GUIDE.md](../00_READING_GUIDE.md) 1.3 (rework PASS 2026-12-16, §7) · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-01`..`AC-23`) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) **0.4** · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.4** · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.1 · [HANDOFF-S13-BE](../07_items/00_HANDOFF-S13-BE.md) · BUG-348..355 · REFACTOR-12 · TASK-664 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 2.1/3.0 (lịch sử) |
| Đọc trước / đọc tiếp | Handoff/dev items / **TR-S13-001 3.1** (một TR canonical duy nhất, cập nhật tại chỗ) |

> Kế hoạch này mô tả cách kiểm chứng và phạm vi đã thực thi; **kết quả thực nằm trong [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 3.1**. Không thay đổi scope/AC `CONF-S13-001` 1.0. Yêu cầu Chủ dự án 2026-12-15 (giao diện đồng nhất, tiếng Việt có dấu, đủ ảnh từng bước mọi luồng) là tiêu chí nghiệm thu bổ sung cho AC-18/19/20.

## 1. Baseline, môi trường và dữ liệu thật

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `d3cf416e` (lịch sử), **working tree rework chưa commit** (không commit/push). Backend runtime `:8088` (PID 7092, `/q/health` = 200) chạy bundle `.tmp/s13-onprem-minimal/target/quarkus-app/quarkus-run.jar`; web dev server `:4200`; PostgreSQL 16 thật — QA DB `openerp_qa_s13`, test DB `openerp_test_s13`; Redis thật `localhost:6379`.
- **Tài khoản/tenant QA:** tenant `42b58388-17a7-4258-8f57-e36d98477c09`; user QA `qa-s13-inventory@example.com` (role `TENANT_ADMIN`, 89 permission gồm 16 `inventory:*`); **fixture user thứ hai cho SoD** `qa-s13-checker@example.com` (UUID `fde6772d-0575-4f34-b5a6-a114891b3c73`) tạo bằng SQL **chỉ ở bảng user fixture** (clone `password_hash`, `users`, `user_credentials`, `user_tenants`, `user_roles` cùng role `TENANT_ADMIN`) — không phải dữ liệu nghiệp vụ; đăng nhập thật `/api/v1/auth/login` = 200.
- **Chiến lược seed nghiệp vụ (chỉ qua API/UI, không insert trực tiếp bảng nghiệp vụ):**
  1. Phase 1 (API): `KHO-BD`, `KHO-CT`; SKU `SP-003` (`LOT_EXPIRY`), `SP-004` (`NONE`, `min_qty=1000`).
  2. FL-01 UI: Desktop tạo `KHO-HCM` + `SP-001`; Mobile tạo `KHO-HN` + `SP-002`.
  3. Phase 2 (API): receipt POSTED cho tồn (`SP-001` 20 @100000; `SP-003` lot `LOT-NEAR` expiry `2026-12-20` 10; `SP-003` lot `LOT-FAR` expiry `2027-12-31` 10; `SP-004` 5); receipt `READY_TO_RECEIVE` cho FL-03 desktop/mobile (`COMPLETE_SHORT` + `BACKORDER`); issue DRAFT cho FL-04 desktop/mobile (`SP-003` qty 4/2); transfer `TWO_STEP` `READY_TO_DISPATCH` `KHO-HCM→KHO-HN` cho FL-05 desktop/mobile (3/2); stocktake blind DRAFT tạo bởi **checker user B** cho FL-06 desktop/mobile; stocktake do user A tạo + đẩy tới `REVIEWING` cho test SoD; audit seed: `PUT` tên kho `KHO-BD`, `PATCH` trạng thái kho 2 lần, `PUT` SKU `SP-002`, reservation tạo + release 1; period: FL-07 tạo/mở khóa qua UI, API check tạo/mở khóa kỳ riêng.
  4. FL-12: API check gọi thật 4 envelope, `/issues/{id}/lines`, phân trang, enrichment, unlock validation/SoD, export CSV, PATCH/PUT SKU audit, đọc `inventory_lineage`/ledger read-only qua SQL để đối chiếu; kèm ảnh UI dữ liệu thật.
- **Frontend test:** Playwright (`e2e/node_modules/playwright`), selector `#id` theo DES-UI 0.4 §7/§8.6; Dual-Mode Desktop `1440×1000` và Mobile emulation `390×844`; mỗi bước assert DOM/URL/text/API + chụp **full-viewport**; 0 raw key toàn document, 0 emoji, không modal, `scrollWidth <= innerWidth`, touch plugin-owned `>=40px` mobile, F5/Back/Forward.
- **Script QA:** `scripts/qa/inventory-rework-seed.mjs`, `scripts/qa/inventory-rework-browser.mjs`, `scripts/qa/inventory-rework-api-check.mjs`, `scripts/qa/inventory-rework-fl12-ui.mjs`.
- **Giới hạn công bố trước từ Developer (được QA kiểm chứng lại, ghi rõ trong TR):** `branch_name`/`category_name` null/omitted; `view` stock balances chưa grouping; audit chỉ có writer hiện có (WAREHOUSE/SKU/LOT/RESERVATION); export UI chỉ đổi param; context action `create_issue` disable.

## 2. Phạm vi kiểm chứng P0 / P1 / Carry-over

| Mức | Nội dung | Cách kiểm | Kết quả ghi trong TR |
| :--- | :--- | :--- | :--- |
| **P0 backend** | AC-01..15, AC-17 (API), AC-20 (backend), AC-21 (SoD + audit) | `mvn -f plugins/pom.xml -pl inventory test` trên PostgreSQL/Redis thật + API check thật trên gateway | Pass/Fail theo log thật; không H2/mock |
| **P0 UI** | AC-03/04/05/08/10/11/13/15/18/19/20 browser: 10 màn hình, drawer, audit 3 tab, context menu, filter/sort/cột/trang, F5/Back/Forward, i18n/tiếng Việt, touch, overflow | Playwright Dual-Mode 12 flow, ảnh từng bước nhúng TR | Pass/Fail theo từng bước; defect trong TR |
| **P1 — KHÔNG code** | AC-16 notification, AC-17 workflow callback, AC-21 workflow DOA + Drawer đầy đủ, AC-22 form động, AC-23 document-template | Đối chiếu làm rõ phạm vi | `Not Run` kèm owner/đích backlog, **không** Pass/Done |
| **UI To Do / carry-over** | Mobile Ionic `inventory-m-*`, export binary thật, cột Giá vốn UI, bảng reservation UI, `view` by-lot/by-serial grouping, scheduler auto-release wired, audit writer VOUCHER/STOCKTAKE/PERIOD, Core `warehouse_ids` | Đối chiếu handoff + code/API | `Not Run`/limitation trong TR, không Pass |

## 3. Luồng end-to-end, số bước và ảnh nghiệm thu (thực thi)

Mỗi luồng chạy thật cả Desktop và Mobile; mỗi bước có bảng actual/expected/kết quả và ảnh full-viewport trong TR 3.1.

| Flow | Luồng | Bước/mode | Ảnh (desktop+mobile) | AC chính | Kết quả tóm tắt (chi tiết TR §5) |
| :--- | :--- | :---: | :---: | :--- | :--- |
| FL-01 | Master data: Kho + SKU (tạo, lọc, sort, cột, context menu, drawer, F5/Back/Forward) | 20 | 40 | AC-03, AC-18, AC-19 | **Pass** — BUG-356 drawer chi tiết read-only đã sửa, retest 3.1 |
| FL-02 | Tồn kho 5 chỉ số, tabs, lọc below_min/near_expiry/q, phân trang, context menu, audit drawer | 10 | 20 | AC-04, AC-18, AC-19, AC-21 | **Pass** — BUG-360 lọc `q` 6→2 đã sửa |
| FL-03 | Nhập kho: list enrichment, lọc/sort, drawer lines, thực nhận một phần + backorder | 8 | 16 | AC-05, AC-18, AC-19 | Pass |
| FL-04 | Xuất kho: list, drawer `/issues/{id}/lines`, FEFO/FIFO, nhặt hàng, actual_qty, ghi sổ/trừ tồn | 8 | 16 | AC-08, AC-18, AC-19 | **Pass** — BUG-357 Pick→Ghi sổ POSTED, tồn giảm |
| FL-05 | Chuyển kho 2 bước: cột mã kho, dispatch `IN_TRANSIT`, receive `POSTED`, in_transit=0 | 5 | 10 | AC-10, AC-18, AC-19 | Pass |
| FL-06 | Kiểm kê: list, blind count (ẩn SL hệ thống), lưu đếm, review, approve sinh gain, SoD 403 | 10 | 20 | AC-11, AC-21, AC-18, AC-19 | **Pass** — BUG-361 filter DRAFT + BUG-364 `sku_code` |
| FL-07 | Khóa/mở kỳ: tạo kỳ, badge Đang khóa, thiếu/sai checker, SoD trùng actor, checker hợp lệ UNLOCKED | 8 | 16 | AC-13, AC-21, AC-18, AC-19 | Pass |
| FL-08 | Thẻ kho: URL filter thật, đối chiếu tồn, lọc/sort/F5, context menu, vào từ context menu tồn kho | 6 | 12 | AC-15, AC-18, AC-19 | **Pass** — BUG-359 `sku_id` đúng dòng |
| FL-09 | Báo cáo XNT + aging + export param | 4 | 8 | AC-15, AC-18, AC-19 | **Pass** — BUG-358 aging có dữ liệu/4 cột, BUG-362 hết 400 tự gọi; export binary UI Not Run |
| FL-10 | Audit & lineage: 3 tab, timeline thật, F5 auditTab, empty state, pageThrough API | 5 | 10 | AC-21, AC-18, AC-19 | Pass |
| FL-11 | Dual-Mode consistency 10 màn: 0 overflow/raw key/emoji, nav tab-strip 10 tab, tiếng Việt có dấu, touch >=40px | 10 | 20 | AC-18, AC-19, AC-20 | Pass (0 HTTP 400 tự gọi; BUG-362 đã sửa) |
| FL-12 | Backend/API thuần + ảnh UI dữ liệu thật: 25 test, 4 envelope, pagination, enrichment, unlock SoD, export CSV, lineage, audit writer, limitation probes | 4 | 8 | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 | Pass (API 0 fail; BUG-363 PATCH SKU status ghi audit) |

**Tổng:** 12 flow; 98 bước/mode × 2 mode = **196 lượt bước**, **196 ảnh PNG thật** (98 Desktop `1440×1000` + 98 Mobile `390×844`, tổng 9,694,679 bytes) lưu `08_testing/evidence/rework-2026-12-15/`; **196 Pass / 0 Fail**; 0 Blocked.

## 4. Ma trận AC → flow → bằng chứng

Chi tiết từng dòng AC (Pass/Fail/Not Run + evidence) nằm tại [TR-S13-001 §2](./01_TR-S13-001_inventory_acceptance.md). Bảng tóm tắt:

| AC | Flow liên quan | Kỳ vọng chính |
| :--- | :--- | :--- |
| AC-01..02 | FL-12, backend suite | Tenant isolation, 4 envelope, 25 entity registry, 0 REST liên plugin |
| AC-03 | FL-01 (tạo mới + drawer chi tiết read-only Pass), backend G2 | Kho/SKU/UoM, 3 tracking mode |
| AC-04 | FL-02, FL-12, backend G3 | 5 chỉ số, `available=on_hand-reserved`, ledger sum; view grouping Not Run |
| AC-05 | FL-03, backend G4 | Nhập kho, QC, backorder |
| AC-06..07 | Backend suite (AC-06, AC-07 hook), scheduler wired Not Run | Concurrency 10→1, release/cancel trả available |
| AC-08..09 | FL-04 (Pick + Ghi sổ/trừ tồn Pass), backend | FEFO/FIFO/serial, chặn âm kho |
| AC-10 | FL-05, backend | Chuyển 2 bước, in-transit bảo toàn |
| AC-11 | FL-06, backend | Blind count ẩn system, gain/loss; SoD approve |
| AC-12..13 | Backend, FL-07, API check | Ledger bất biến, đảo phiếu, khóa/mở kỳ + soD |
| AC-14 | Backend, FL-12 | AVCO, che giấu `unit_cost`/`stock_value` |
| AC-15 | FL-08, FL-09, FL-12, API check, backend G8 | Thẻ kho, XNT đối chiếu, export CSV; aging/view_card Pass; export binary UI Not Run |
| AC-16 | — | P1 Not Run |
| AC-17 | API check, backend contract; workflow callback Not Run | 4 khuôn mẫu, DTO, ResponseKey |
| AC-18 | FL-01/02/03/04/05/06/07/08/09/10/11 | Table sticky, cột/sort/trang/URL, context menu; filter/detail/view_card Pass |
| AC-19 | FL-01/08/10/11, static/i18n check | Anti-Modal, route state F5/Back/Forward, 100% i18n vi/en, 0 emoji, 0 `.spec.ts` |
| AC-20 | Backend suite, FL-11, FL-12 | 25 test PG/Redis thật; Dual-Mode overflow/touch/196 ảnh; 0 console.error do ứng dụng |
| AC-21 | FL-06, FL-07, FL-10, API check, backend | SoD 403; audit 3 tab + pageThrough; PATCH SKU status có audit (BUG-363) |
| AC-22 | — | P1 Not Run |
| AC-23 | — | P1 Not Run |

## 5. Điều kiện kết quả & sign-off

- **Pass/Fail/Blocked/Not Run:** Pass chỉ khi có baseline + lệnh/step thật + actual khớp expected + log/ảnh; Fail khi actual khác expected (ghi defect + ảnh); Blocked khi môi trường chặn; Not Run khi chưa/chắc chắn không thực thi (P1/To Do) kèm owner.
- **Canonical TR:** mọi lần chạy/retest cập nhật duy nhất `01_TR-S13-001_inventory_acceptance.md`, tăng version, giữ lịch sử; ảnh nghiệm thu nhúng trong TR.
- **Sign-off:** QA không tự ký Done/Approved thay PM/khách hàng; không đóng Sprint khi còn Critical/High mở. Kết quả thực hiện ở TR 3.1: **Pass — QA sign-off, PM DoD PASS** (9 defect của 3.0 đã đóng BUG-356..364, 0 Critical/High).

## 6. Lịch sử phiên bản

| Version | Ngày | Owner | Thay đổi |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | `sdlc-qa` | Kế hoạch ban đầu cho baseline HEAD `77064168`, scope/luồng sơ bộ; đối chiếu TR 1.0/2.x. |
| **2.0** | **2026-12-16** | **`sdlc-qa`** | Rework 2026-12-15/16 theo reading guide 1.3 §7: baseline `d3cf416e` + working tree rework; chiến lược seed thật qua API/UI + fixture checker SoD; 12 flow Dual-Mode 98 bước/mode, 196 ảnh từng bước; TR 3.1 Pass; bổ sung kiểm chứng API contract mới BUG-352..355; P1/To Do giữ Not Run. |
