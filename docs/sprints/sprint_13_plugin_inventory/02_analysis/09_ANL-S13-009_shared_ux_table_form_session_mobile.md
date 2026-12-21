# [ANL-S13-009] Phân Tích Mục 5–10 (Rework 5) — Spacing Chi Tiết, Footer Bảng & Cỡ Trang 100, Hiển Thị Mã+Tên, Validation Trùng/Xô Lệch, Phiên Đăng Nhập & Menu Mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-009 / Phân tích yêu cầu (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19), mục 5–10 của 10 yêu cầu người dùng; tác động `@shared`, module inventory, shell/settings/platform, backend auth/session, mobile |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate (`TASK-774`)**; khách hàng/reviewer độc lập **Pending** / 0.1 / 2026-12-19 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`); người dùng là nguồn yêu cầu (**Owner-directed 2026-12-19**), BA không tự ký thay |
| Nguồn yêu cầu | Nguyên văn mục 5–10 tại [READ-S13-001](../00_READING_GUIDE.md) §11.1 = [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1 = [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) §1 |
| Đầu vào | [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) 0.1 · [BUG-761](../07_items/BUG-761_detail_label_value_spacing.md) … [BUG-766](../07_items/BUG-766_mobile_layout_menu_always_open.md) · [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · code đọc trực tiếp (chỉ đọc) baseline `486e18f5` (xem `file:line` từng mục, không chép lại code) |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§8, [api_standards.md](../../../../.agents/rules/api_standards.md), [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md), [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md). Đọc tiếp: [ANL-S13-007](./07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-008](./08_ANL-S13-008_warehouse_map_and_location_grid.md), [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md); sau gate PM: `sdlc-architect` (`TASK-773`) → `DES-*-S13-004`, `ADR-S13-009/010` |

> **Quy ước:** **Đã kiểm chứng** = đọc code/tài liệu cục bộ có `file:line`; **Chưa kiểm chứng** = chưa chạy runtime/browser/network; **Đề xuất** = phân tích/AC đề xuất của BA, chưa phải thiết kế chốt hay approval. Tài liệu **không** thay `CONF-S13-005`, không đổi trạng thái item, không tự ký approval/QA. Các trích dẫn `file:line` là bằng chứng tại baseline `486e18f5`, đường dẫn tắt theo cấu trúc repo (FE tại `src/frontend/`, module tại `plugins/inventory/`, BE tại `src/backend/src/main/java/com/vn9melody/openerp/...`).

---

## 1. Tổng hợp phân loại mục 5–10

| Mục | Loại (PM) | Item | Severity | Nguyên nhân gốc đã kiểm chứng (tóm tắt) | AC đề xuất |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 5 | Bug UI trong scope | [BUG-761](../07_items/BUG-761_detail_label_value_spacing.md) | Medium | Chi tiết dùng `gap-0.5`/`gap-1` (2–4px) hoặc `label:` cách 1 dấu cách, không chuẩn chung giữa drawer/màn | `AC-S13-005-05` |
| 6a | Bug UI/shared | [BUG-762](../07_items/BUG-762_table_footer_obscured_all_tables.md) | High | `app-table` không có footer/`tfoot`; footer là `app-pagination` tách ngoài vùng cuộn, sticky không nhất quán, chuỗi chiều cao layout/mobile không khóa | `AC-S13-005-06` |
| 6b | Refactor/rule | [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) | Medium | Mặc định 20 ở shared `app-pagination`, inventory, backend `@DefaultValue("20")`, nhiều màn khác; rule UI chỉ nêu ví dụ 20/50/100 chưa chốt mặc định 100 | `AC-S13-005-07` |
| 7 | Bug hiển thị | [BUG-763](../07_items/BUG-763_codes_only_display_missing_names.md) | High | Nhiều cột/DTO chỉ có `*_code` (kho, kệ, ô, lô, SKU ở serial/aging/discrepancy), thiếu trường tên đi kèm; detail/picker thiếu đồng nhất | `AC-S13-005-08` |
| 8 | Bug form/validation shared | [BUG-764](../07_items/BUG-764_duplicate_validation_error_layout_shift.md) | High | Cùng lỗi hiện đồng thời inline field + `errorText` form + toast; `<p>` lỗi render có điều kiện làm xô lệch form; trùng `id` lỗi, có field 2 component lỗi | `AC-S13-005-09` |
| 9 | Bug phiên đăng nhập | [BUG-765](../07_items/BUG-765_session_expires_15_minutes.md) | High | Access token 15 phút; module UI dùng shared `authHeaderInterceptor` xóa phiên + chuyển `/login?expired=true` khi 401 thay vì refresh; Redis session TTL cố định 7 ngày, không sliding; refresh không xoay vòng | `AC-S13-005-10` |
| 10 | Bug layout mobile | [BUG-766](../07_items/BUG-766_mobile_layout_menu_always_open.md) | High | `settings-layout` và `platform-layout` luôn render `<aside>` trước `<main>`; chỉ `lg:flex-row` nên dưới `lg` menu đẩy nội dung xuống; hamburger topbar mở nhầm `mobile-nav-drawer` tài khoản/apps | `AC-S13-005-11` |
| Chung | Kiểm chứng/hồi quy | — | — | Chất lượng chung đợt sửa | `AC-S13-005-12` |

---

## 2. Mục 5 — Label và giá trị chi tiết quá sát nhau (`BUG-761`)

### 2.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Drawer kho, tab thông tin | Grid chi tiết dùng `gap-0.5` (2px); một số dòng dạng text `label:` cách 1 khoảng trắng | `inventory-warehouse-drawer.component.html:158-168` |
| Drawer SKU | Grid chi tiết `gap-0.5` | `inventory-sku-drawer.component.html:208` |
| Màn danh sách — chi tiết tồn kho & thẻ kho | `gap-0.5` | `inventory-list-screen.component.html:258,296` |
| Drawer audit / JSON | `gap-0.5` | `inventory-audit-screen.component.html:105`; `inventory-audit-json.component.html:7` |
| Drawer chuyển kho / kiểm kê | `gap-0.5` | `inventory-transfer-drawer.component.html:108`; `inventory-stocktake-drawer.component.html:60` |
| Drawer kỳ kế toán / lô | `gap-1` (4px) + `grid-cols-[9rem_1fr]` | `inventory-period-drawer.component.html:70-103`; `inventory-lot-drawer.component.html:15-55` |
| Chi tiết khác | Cần rà khi triển khai: các drawer confirm/summary (`inventory-confirm-summary.component.html`), picker detail, `app-detail-*` nếu có | Đề xuất Dev rà toàn bộ `gap-0.5`/`gap-1` trong `plugins/inventory/web/src` và `src/frontend/shared` |

### 2.2. Quy tắc đề xuất (`BR-R5-32..`)

- `BR-R5-32`: **Chuẩn khoảng cách chi tiết:** vùng “label — giá trị” dùng một chuẩn chung (đề xuất tối thiểu: cột label rộng cố định/thống nhất `minmax(8rem, 11rem)` hoặc label trên value ở mobile; khoảng cách ngang `>= 12–16px`, khoảng cách dòng `>= 6–8px` — giá trị cụ thể do `DES-UI-S13-003` chốt theo token spacing hiện hành, không phá mật độ bảng); label và value **không bao giờ** nối bằng `label:` + 1 dấu cách.
- `BR-R5-33`: **Nhất quán & chống tràn:** label dùng màu/độ đậm phụ, value rõ; value dài (tên, địa chỉ, JSON) wrap trong cột hoặc có tooltip/`title`, không đẩy vỡ cột hoặc tràn ngang mobile; giá trị rỗng hiển thị `—` i18n thay vì trống; mọi nhãn i18n 100%, Zero-Emoji.
- `BR-R5-34`: **Phạm vi:** áp dụng cho **mọi** màn xem chi tiết (drawer, detail panel, confirm summary, thẻ audit, lưới thông tin trong bảng) của inventory và các phần dùng chung bị ảnh hưởng; không thay đổi cấu trúc dữ liệu/API; không nới rộng bảng dữ liệu chính.

### 2.3. AC đề xuất (`AC-S13-005-05`) — Given/When/Then
**Given** người dùng có quyền xem mở bất kỳ màn/drawer chi tiết nào trong inventory, **When** xem thông tin chi tiết ở Desktop (`1440×1000`) và Mobile (`390×844`) — kiểm chứng tối thiểu bộ màn: drawer kho, drawer SKU, chi tiết tồn kho, chi tiết thẻ kho, drawer chuyển kho, drawer kiểm kê, drawer audit, drawer kỳ, drawer lô — **Then**: (a) label và value tách biệt rõ theo chuẩn `BR-R5-32/33` (không còn `gap-0.5`/`label:` 1 dấu cách), nhất quán giữa các màn; (b) không tràn ngang/không chồng chữ trên mobile (`overflow=0`), giá trị dài wrap/tooltip; (c) không ảnh hưởng dữ liệu/quyền/API; (d) 0 key i18n thô, 0 emoji, 0 `console.error`; ảnh chứng minh Desktop + Mobile trong TR canonical.
**Truy vết:** `RAW-S13-003` mục 5 (`EV-R5-05`, `GAP-R5-05`); `BUG-761`; `BL-R5-05`.

---

## 3. Mục 6a — Footer bảng bị che ở tất cả bảng (`BUG-762`)

### 3.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Shared table | Template chỉ có `<thead>` + `<tbody>`, **không có `tfoot`/footer slot**; component không có input footer | `src/frontend/shared/components/table/table.component.html:1-49`; `table.component.ts:19-32` |
| Shared pagination | Mặc định `size=20`, options `[10,20,50,100]`; là component rời | `src/frontend/shared/components/pagination/pagination.component.ts:15-18` |
| Inventory data view | Vùng cuộn chứa bảng; footer/pagination nằm ngoài vùng cuộn; CSS có chú thích không có `tfoot`, có `safe-area` cho footer và mobile `min-height: 30vh` | `inventory-data-view.component.html:234-325`; `plugins/inventory/web/src/styles.css:82-84,118-120,196-198` |
| Shared admin (module admin) | Pagination sticky nằm trong khung `max-h-[calc(100vh-17rem)] overflow-auto` — khác kiểu so với inventory | `src/frontend/shared/components/module-admin/module-admin.component.html:134-244` |
| Shared tenant/sample lists | Pagination đặt sau bảng trong luồng trang, **không sticky** | `src/frontend/shared/components/tenant-list/tenant-list.component.html:42-171`; `sample-record-list.component.html:84-129` |
| Layout chứa | Settings layout `h-screen overflow-hidden` + `main overflow-y-auto`; platform layout `min-h-screen` (không khóa chiều cao tương đương) | `src/frontend/shared/layouts/settings-layout/settings-layout.component.html:1,41,59`; `platform-layout.component.html:1-15` |

**Kết luận nguyên nhân (đã kiểm chứng ở mức code, chưa chạy browser):** không có cơ chế footer chung trong `app-table`; mỗi màn tự đặt `app-pagination` ngoài bảng với sticky/chiều cao khác nhau; các màn có `main` cuộn tổng (settings/platform/tenant/sample) hoặc mobile `min-height` khiến footer bị đẩy ra ngoài vùng nhìn/che bởi đáy viewport hoặc bị cắt. Mức độ che cụ thể từng màn phải được QA chụp lại trong TR canonical (chưa kiểm chứng trong lần phân tích này).

### 3.2. Quy tắc đề xuất (`BR-R5-35..`)

- `BR-R5-35`: **Footer chuẩn cho mọi bảng:** footer (chứa phân trang + tổng số bản ghi + chọn cỡ trang) phải **luôn hiển thị trọn vẹn** trong viewport tại mọi màn dùng bảng (inventory list/audit, module-admin, tenant-list, sample-record-list, document-template, audit-log, platform-*, mobile web), không bị che bởi đáy màn/thanh cuộn/safe-area; **chỉ vùng nội dung dữ liệu cuộn bên trong**, header và footer cố định (sticky) theo `AGENTS.md` và [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2. Đề xuất theo hướng: bổ sung footer slot/`tfoot` hoặc bọc footer sticky trong `app-data-view`/`app-table` dùng chung; thống nhất chuỗi chiều cao `h-dvh`/`h-screen` + `min-h-0` + flex-col cho layout để `main` không cuộn thay bảng; kiểm tra safe-area iOS.
- `BR-R5-36`: **Mobile `390×844`:** bảng/footer không tràn ngang (`overflow=0`), vùng cuộn nội dung có chiều cao tối thiểu hợp lý (không bị `30vh` đẩy footer khỏi màn), footer luôn thấy trong 1 lần cuộn trang; nút phân trang/chọn cỡ trang `>=40px`; không `console.error`.
- `BR-R5-37`: **Không phá vỡ đặc tả bảng:** giữ đủ filter/sort/ẩn-hiện cột/đổi thứ tự cột/context menu/stable ID/sticky header; thay đổi chỉ ở tầng shared component/layout, không nhân bản code từng màn; không thêm thư viện ngoài; `app-pagination` giữ ID ổn định hiện có.

### 3.3. AC đề xuất (`AC-S13-005-06`) — Given/When/Then
**Given** ít nhất một bộ dữ liệu đủ dài để cuộn (nhiều hơn 1 trang) trên các màn đại diện của nhóm bảng (inventory list, inventory audit, module-admin, tenant-list, sample-record-list, document-template/list platform liên quan), **When** người dùng xem ở Desktop `1440×1000` và Mobile `390×844`, cuộn nội dung, đổi cỡ trang/trang, **Then**: (a) footer phân trang + tổng số hiển thị đầy đủ, không bị che khuất/cắt/nằm ngoài viewport ở mọi vị trí cuộn; (b) chỉ vùng dữ liệu cuộn, header cố định (sticky), footer cố định; (c) mobile `overflow=0`, touch `>=40px`, safe-area; (d) không mất chức năng context menu/ẩn cột/đổi thứ tự cột; (e) ảnh chụp trước-sau trong TR canonical cho từng nhóm màn, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 6 (`EV-R5-06`, `GAP-R5-06`); `BUG-762`; `BL-R5-06` (MUI/AG Grid sticky footer/pagination).

---

## 4. Mục 6b — Mặc định 100 bản ghi/trang và đồng bộ rule (`REFACTOR-31`)

### 4.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng mặc định / lựa chọn | Dẫn chứng |
| :--- | :--- | :--- |
| Shared pagination | `size=20` mặc định; options `[10,20,50,100]` | `src/frontend/shared/components/pagination/pagination.component.ts:15-18` |
| Inventory data view | Mặc định 20; options `[20,50,100,200]` | `inventory-data-view.component.ts:131-132` |
| Inventory list screen | `SIZES [20,50,100,200]`, mặc định 20; `size=20` bị xóa khỏi URL (mất tham số) | `inventory-list-screen.component.ts:78,192-195,937-940` |
| Inventory audit screen | Tương tự mặc định 20, `[20,50,100,200]` | `inventory-audit-screen.component.ts:46,108-109,335-337` |
| Backend inventory | `DEFAULT_PAGE_SIZE=20`, `MAX_PAGE_SIZE=200`; nhiều resource `@DefaultValue("20")` | `InventorySupport.java:18-32`; các resource inventory |
| Shared/Core/Mobile mặc định 20 | `path-list-state.ts:21`; `platform-module-admin.component.ts:76`; `module-admin.component.ts:86`; `audit-log-list.component.ts:203`; `tenant-list.component.ts:198`; `platform-user-list.component.ts:169`; các trang document-template `size = signal(20)`; `organization.component.ts:36`; mobile `roles.page.ts:77,113`; `sample-records.page.ts:52`; `iam.service.ts:117` | như liệt kê |
| Rule hiện hành | [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.1 chỉ nêu ví dụ lựa chọn cỡ trang 20/50/100, chưa quy định rõ mặc định 100; người dùng nêu “sửa rule đi” | rule dự án |

### 4.2. Quy tắc đề xuất (`BR-R5-38..`)

- `BR-R5-38`: **Mặc định UI = 100 bản ghi/trang** cho **tất cả màn hình danh sách/bảng** (web + mobile) dùng `app-pagination`/`app-data-view`/bảng shared; lựa chọn cỡ trang giữ tối thiểu `[20, 50, 100, 200]` (hoặc theo `DES-UI`), mặc định chọn `100`; hiển thị số lượng hàng/trang đúng; URL state phản ánh cỡ trang (F5/Back/Forward giữ); khi cỡ trang là mặc định 100 vẫn nên có hoặc bỏ khỏi URL theo `DES-UI` nhưng **không** để mất trạng thái; chuyển trang/cỡ trang reset page hợp lý.
- `BR-R5-39`: **Backend & an toàn dữ liệu:** UI gửi `size=100` (nằm trong `MAX_PAGE_SIZE=200`); backend phải phân trang thật, không cắt im lặng; **phân biệt rõ** với điều cấm tại [AGENTS.md](../../../../AGENTS.md) điều 25 (cấm fix cứng `size=100` hoặc chỉ đọc trang 1 khi nạp dữ liệu liên module/cho danh sách trong service — phải phân trang chuẩn hoặc `pageThrough`); Architect/PM chốt có đổi `DEFAULT_PAGE_SIZE` backend thành 100 hay giữ 20 (API vẫn nhận `size` tường minh từ UI; thay đổi backend default là breaking với client không truyền size → cân nhắc `DES-API-S13-004`). Các chỗ nạp toàn bộ có giới hạn (ví dụ stocktake counts — xem bài học `BUG-375`) phải dùng phân trang/`pageThrough`, không dựa vào default 100.
- `BR-R5-40`: **Đồng bộ rule/tài liệu:** PM cập nhật [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.1 (và nếu cần hướng dẫn liên quan) ghi rõ mặc định 100 bản ghi/trang, bộ lựa chọn cỡ trang, yêu cầu URL state, và ghi chú phân biệt điều 25; cập nhật test plan/TR kiểm chứng; `REFACTOR-31` chỉ coi Done khi rule + code + tài liệu đồng bộ (PM gate `TASK-782`).
- `BR-R5-41`: **Hiệu năng/UX:** 100 bản ghi vẫn phản hồi nhanh trên mobile (`390×844`), không treo/cuộn giật; giữ sticky header/footer; backend test PostgreSQL/Redis thật với bộ dữ liệu `>100` bản ghi chứng minh phân trang đúng `page=1,size=100` và chuyển trang; không bỏ sót dữ liệu (không chỉ trang 1).

### 4.3. AC đề xuất (`AC-S13-005-07`) — Given/When/Then
**Given** màn danh sách có nhiều hơn 100 bản ghi (seed test), **When** người dùng mở màn lần đầu ở Desktop và Mobile, **Then**: (a) mặc định yêu cầu/hiển thị `size=100` (trang 1) trên toàn bộ màn dùng bảng shared (inventory list/audit + các màn shared/core/mobile được liệt kê), có thể đổi sang 20/50/200; (b) phân trang backend trả đúng `total_items/total_pages`, chuyển trang đủ dữ liệu, API vẫn chấp nhận `size` tường minh và không phá điều 25 (không fix cứng service); (c) URL/F5/Back giữ cỡ trang và trang; (d) rule [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) + tài liệu Sprint được PM cập nhật đồng bộ (ghi rõ trong REV); (e) backend test PostgreSQL/Redis thật + browser test Desktop/Mobile đạt, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 6 (`D-R5-06`, `A-R5-08`, `GAP-R5-06`); `REFACTOR-31`; `TASK-782`; `BL-R5-06`.

---

## 5. Mục 7 — Dữ liệu chỉ hiển thị mã, thiếu tên (`BUG-763`)

### 5.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Cấu hình cột inventory | Tồn kho: cột `warehouse_code`, `bin_code`, `lot_no`; serial: `current_warehouse_code`; chứng từ: `warehouse_code` (from/to) chỉ mã; aging: không có `sku_name` trong khi XNT có `sku_name` | `plugins/inventory/web/src/config/inventory-screen-configs.ts:278-289,310,341,369-370,247-251,442-455` |
| DTO backend | `StockBalanceDto` chỉ mã kho/ô/lô; `SerialDto` chỉ mã kho; discrepancy chỉ `skuCode`; stocktake có cả tên+mã; suggestion có code+name+lotNo+binCode | `InventoryDtoEnricher.java:430-462,405-423,691-728,597-611,734-757`; `InventoryResponseDtos.java:143-167` (`StockCardEntryDto`, `AgingRowDto` thiếu tên); `VoucherDto:212-214` đã có tên kho from/to |
| UI chi tiết | Detail tồn kho hiện mã; chi tiết thẻ kho chỉ `voucher_no`; dòng bin trong drawer kho chỉ `zone_code`/`rack_code`; home gần đây hiện raw `entity_type` và actor fallback | `inventory-list-screen.component.html:259-262,296-305`; `inventory-warehouse-drawer.component.html:256-271`; `inventory-home-screen.component.ts:463-466,477-479` |
| Picker | Kho hiện `code - name`; SKU hiện tên+SKU; lô `lot_no · expiry`; bin `code - name` → không đồng nhất cách hiển thị | `inventory-warehouse-picker.component.html:19`; `inventory-sku-picker.component.html:47-48`; `inventory-lot-picker.component.ts:83-85`; `inventory-bin-picker.component.html:19` |

### 5.2. Quy tắc đề xuất (`BR-R5-42..`)

- `BR-R5-42`: **Mọi tham chiếu thực thể hiển thị cho người dùng phải có tên kèm mã** theo định dạng thống nhất (đề xuất `Tên (mã)` hoặc `mã - Tên` do `DES-UI-S13-003` chốt; ví dụ ưu tiên `Tên (mã)` cho cột/detail, giữ mã để đối chiếu); nếu tên rỗng/không có dữ liệu → hiển thị mã và không vỡ layout; không bao giờ chỉ có mã/UUID đơn thuần (UUID không hiển thị; nếu cần hiển thị mã nghiệp vụ).
- `BR-R5-43`: **DTO/API đủ dữ liệu tên:** bổ sung trường tên (và đơn vị tính nếu cần) **additive** vào DTO record định kiểu — tối thiểu `StockBalanceDto` (warehouse_name, bin_name/zone_name?, lot?, sku_name nếu thiếu), `SerialDto` (warehouse_name), discrepancy (skuName), `StockCardEntryDto`/`AgingRowDto` (sku_name, warehouse_name, bin_name, lot_no nếu có) — đặt tên theo `@JsonProperty` snake_case và `InventoryResponseKey`, enrich từ dữ liệu tenant trong cùng transaction/tenant; **không** N+1 query từng dòng; RLS/tenant giữ nguyên; không trả tên kho ngoài phạm vi tenant; giữ tương thích client cũ (trường mới optional).
- `BR-R5-44`: **Phạm vi đồng nhất:** bảng, detail, drawer, context menu, confirm summary, export (nếu có cột tham chiếu), home “gần đây” (hiển thị tên loại đối tượng i18n thay raw `entity_type`, actor theo tên/mã nhân viên thay UUID), picker dùng chung format; mobile giữ đủ tên; i18n nhãn; tooltip/title khi cột hẹp; 0 UUID thô, 0 enum thô.
- `BR-R5-45`: **Hiệu năng/backward compat:** enrich theo lô/join hiệu quả; kiểm tra payload không phình quá mức; test backend PostgreSQL/Redis thật có seed đủ tên/mã; các test cũ không vỡ.

### 5.3. AC đề xuất (`AC-S13-005-08`) — Given/When/Then
**Given** dữ liệu seed có tên + mã cho kho, khu/kệ/ô, SKU, lô, nhân viên và dữ liệu có bản ghi tên rỗng, **When** người dùng xem các màn inventory (tồn kho, serial, aging, XNT, thẻ kho, chứng từ nhập/xuất/chuyển/kiểm kê, discrepancy, gợi ý, drawer kho dòng bin, home gần đây, context menu, detail, picker), **Then**: (a) mọi tham chiếu hiển thị tên kèm mã theo format thống nhất, không chỉ mã; (b) bản ghi tên rỗng fallback mã rõ ràng; không UUID/enum thô; (c) DTO/API additive có kiểm chứng backend PostgreSQL/Redis thật (happy path, fallback rỗng, tenant cô lập, query hiệu quả không N+1); (d) Desktop + Mobile hiển thị đủ, không tràn cột (`overflow=0`, tooltip khi cần), i18n parity, 0 emoji, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 7 (`EV-R5-07`, `GAP-R5-07`); `BUG-763`; `BL-R5-07`.

---

## 6. Mục 8 — Lỗi validation hiển thị trùng & làm xô lệch form (`BUG-764`)

### 6.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Shared sharp input/select/textarea | Thông báo lỗi là `<p>` render **có điều kiện** (`@if`) ngay dưới control → khi xuất hiện làm thay đổi chiều cao field/form | `src/frontend/shared/components/sharp-input/sharp-input.component.html:30-32`; `sharp-select.component.html:33-35`; `sharp-textarea.component.html:24-26` |
| Inventory field error | Component lỗi riêng, cũng chèn trong luồng khi có lỗi | `inventory-field-error.component.html:1-5` |
| Drawer kho `applyError` | Một lỗi server gán đồng thời `fieldErrors`, `errorText` (form) và gọi toast; template hiển thị cả lỗi field + lỗi form | `inventory-warehouse-drawer.component.ts:473-485`; `inventory-warehouse-drawer.component.html:106-108,185-187` |
| Drawer SKU | Cùng pattern `applyError` field + `errorText` + toast; field `base_uom` có **2** `app-inventory-field-error` cùng `fieldError('base_uom')`; trùng `id` lỗi giữa 2 nhánh template | `inventory-sku-drawer.component.ts:478-522`; `inventory-sku-drawer.component.html:118-119,37,190` |
| Drawer vị trí | Cùng pattern field + form error | `inventory-location-drawer.component.ts:181-194`; `inventory-location-drawer.component.html:110-114`; trùng `id` `inventory-location-input-zone-error` tại `:71,88` |
| Confirm summary | Nhận `[error]` như một vùng lỗi form có thể trùng với lỗi field/toast | `inventory-confirm-summary.component.html:22-24` |
| Drawer khác | Các drawer transfer/stocktake/period/lot/audit… cần rà cùng pattern khi triển khai (dùng chung `sharp-*`/`app-inventory-field-error`/`applyError`) | Đề xuất Dev rà toàn bộ drawer trong `plugins/inventory/web/src/app/drawers` |

### 6.2. Quy tắc đề xuất (`BR-R5-46..`)

- `BR-R5-46`: **Một lỗi — một nơi hiển thị:** lỗi gắn trường (`errors[].field` từ backend hoặc validator client) chỉ hiển thị **inline tại trường đó**; **không** đồng thời hiện ở vùng lỗi form (`errorText`/confirm summary) và **không** toast cho lỗi validation trường. Vùng lỗi form chỉ dành cho lỗi **không gắn trường** (ví dụ 409 nghiệp vụ, 403, lỗi mạng/hệ thống) và hiển thị đúng 1 lần; toast chỉ cho thành công hoặc lỗi toàn cục không gắn trường (theo chuẩn toast hiện hành); nếu backend trả nhiều lỗi field → mỗi trường 1 lỗi (hoặc gộp gọn tại trường) và form-level không lặp lại; mỗi `id` lỗi duy nhất trong DOM (không trùng giữa các nhánh `@if` đang render), `aria-describedby`/`aria-invalid` liên kết đúng.
- `BR-R5-47`: **Không xô lệch layout:** mọi field có vùng dành sẵn cho lỗi (ví dụ wrapper có chiều cao tối thiểu cố định cho 1 dòng lỗi) hoặc cơ chế không làm thay đổi chiều cao/khoảng cách lưới form khi lỗi xuất hiện/biến mất; lỗi dài wrap trong vùng dành sẵn (không đẩy các field khác); không nhảy scroll/focus ngoài dự kiến; khi submit lỗi: focus trường lỗi đầu tiên và cuộn tới trong drawer; giữ nguyên dữ liệu người dùng đã nhập; xóa lỗi khi sửa/đối tượng đổi.
- `BR-R5-48`: **Nhất quán component:** sửa ở `sharp-input`/`sharp-select`/`sharp-textarea`/`inventory-field-error`/`app-confirm-summary` và pattern `applyError` các drawer; không sửa lẻ từng màn; 100% thông điệp từ `code/params` i18n (`errors[].code` không hardcode tiếng Việt); Zero-Emoji; stable ID lỗi theo `ui_ux_standards.md` §8 (không sinh ID ngẫu nhiên/trùng); không đổi API contract.
- `BR-R5-49`: **Phân biệt lỗi confirm/global:** confirm summary chỉ hiển thị lỗi tổng của hành động xác nhận nếu không gắn trường; tránh lặp với inline/toast/cửa sổ khác.

### 6.3. AC đề xuất (`AC-S13-005-09`) — Given/When/Then
**Given** người dùng mở form/drawer có validation (tối thiểu drawer tạo/sửa kho, SKU, vị trí; các drawer khác rà cùng pattern), **When** kích hoạt lỗi field (ví dụ thiếu mã, trùng mã server, `base_uom` không hợp lệ, tọa độ sai) và lỗi không gắn trường (nếu có), **Then**: (a) mỗi lỗi chỉ xuất hiện **một lần** đúng nơi (field → inline; global → vùng lỗi form) — không đồng thời inline + form error + toast; (b) khi lỗi xuất hiện/biến mất, chiều cao/vị trí các field trong form **không thay đổi** (đo trước/sau, ảnh chứng minh), không xô lệch; (c) không có `id` trùng trong DOM; `aria-invalid`/`aria-describedby` đúng; focus trường lỗi đầu; dữ liệu nhập còn nguyên; (d) mọi message qua i18n vi/en parity, Zero-Emoji, 0 `console.error`; (e) áp dụng shared cho toàn bộ drawer inventory + các form shared; kiểm Desktop + Mobile.
**Truy vết:** `RAW-S13-003` mục 8 (`EV-R5-08`, `GAP-R5-08`); `BUG-764`; `BL-R5-08`.

---

## 7. Mục 9 — Phiên đăng nhập quá ngắn, cứ 15 phút bị thoát (`BUG-765`)

### 7.1. Bằng chứng đã kiểm chứng

| Lớp | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Access token (BE) | Thời hạn **15 phút**; JWT lifespan 900 giây; hằng `ACCESS_TOKEN_TTL_SECONDS = 900` | `JwtTokenService.java:54` (`Duration.ofMinutes(15)`); `application.properties:87` (`smallrye.jwt.new-token.lifespan=900`); `AuthService.java:41` |
| Refresh token (BE) | 7 ngày; endpoint refresh trả **chỉ access token mới** (`access_token`, `expires_in`), không trả refresh token mới/xoay vòng | `JwtTokenService.java:70`; `AuthService.java:449-486`; `RefreshTokenResponse.java:5-9` |
| Redis session | TTL cố định 7 ngày, `SETEX` chỉ lúc tạo; `lastActiveAt` chỉ gán ở constructor; không thấy cơ chế sliding gia hạn theo hoạt động/không thấy xoay vòng refresh token | `SessionManager.java:15,32,56-63` |
| Core web | Có interceptor refresh khi 401 qua `HttpBackend`; `app.config.ts` đăng ký `[loadingInterceptor, authInterceptor]` | `src/frontend/web/src/app/core/interceptors/auth.interceptor.ts:42-70,104-138`; `app.config.ts:17`; `AuthService.setSession:267-279`, `refreshAccessToken:196-200`, `auth.guard.ts:5-25` |
| Shared/module web | `authHeaderInterceptor` dùng chung: khi 401 **xóa** token/refresh/session/user khỏi localStorage và chuyển `/login?expired=true`, **không thử refresh**; module inventory đăng ký chỉ interceptor này | `src/frontend/shared/services/auth-header.interceptor.ts:57-72`; `plugins/inventory/web/src/plugin-main.ts:86` (cần rà các module UI khác cùng đăng ký) |
| Mobile | Interceptor mobile có refresh khi 401 và ghi token vào `STORAGE_KEY_TENANT_TOKEN` (`openerp_token`), nhưng `auth.service.ts` không cập nhật `tokenSignal` sau refresh | `src/frontend/mobile/src/app/core/interceptors/auth.interceptor.ts:107-134`; `auth.service.ts:201-210` |

**Kết luận nguyên nhân gốc (đã kiểm chứng ở mức code, chưa chạy thực tế):** thời hạn access token 15 phút là thiết kế ngắn có chủ ý; trải nghiệm “cứ 15 phút bị thoát” xảy ra vì **module UI (gồm inventory) dùng shared `authHeaderInterceptor` không refresh mà xóa phiên khi gặp 401**, trong khi core web có refresh. Đồng thời phiên phía server cố định 7 ngày không trượt theo hoạt động và refresh không xoay vòng. Vì vậy không chỉ “tăng TTL” mà phải sửa cơ chế refresh/sliding đồng bộ web/module/mobile; một số tham số chính sách cần Architect/khách hàng chốt (`Q-R5-15`).

### 7.2. Đề xuất chính sách phiên (cần xác nhận)

| Mã | Nội dung đề xuất | Trạng thái |
| :--- | :--- | :--- |
| `BR-R5-50` | **Một cơ chế refresh thống nhất ở shared** cho core web + mọi module UI same-origin: khi request trả 401 (trừ endpoint auth/login/refresh), thực hiện refresh **single-flight** qua `HttpBackend` (không lặp interceptor, không vòng lặp vô hạn), gắn token mới và **retry lại đúng 1 lần** request gốc (giữ method/body/headers); nhiều request 401 đồng thời chỉ gọi refresh 1 lần và chờ chung; refresh lỗi/hết hạn/thu hồi → xóa sạch phiên local, điều hướng `/login?expired=true` **một lần** với thông báo i18n; không có redirect loop. Mobile: cập nhật đúng `tokenSignal` sau refresh và thống nhất storage key/luồng. | **Đề xuất — cần Architect thiết kế (`DES-API/ARCH-S13-004`)** |
| `BR-R5-51` | **Server refresh + sliding + xoay vòng:** endpoint refresh trả access token mới kèm (nếu xoay vòng) refresh token mới; Redis cập nhật atomic session (gia hạn theo hoạt động/sliding tới idle timeout, có absolute max); phát hiện tái sử dụng refresh cũ (reuse detection) → thu hồi phiên; logout thu hồi session; giữ tenant isolation, chống replay, không ghi token vào log/URL. | **Đề xuất — chờ khách hàng/Architect chốt (`Q-R5-15`)** |
| `BR-R5-52` | **Tham số gợi ý (để chốt):** access token 15–30 phút (giữ 15 phút nếu silent refresh ổn định; hoặc 30 phút); refresh/session **sliding idle 8 giờ** (hoặc 12 giờ); **absolute max 7 ngày**; refresh token xoay vòng mỗi lần refresh (bắt buộc lưu token mới); có thể có “ghi nhớ đăng nhập” gia hạn; không đổi sang cookie HttpOnly trong đợt này trừ khi Architect/khách hàng yêu cầu (hiện lưu localStorage). Các con số **không phải approval**, cần khách hàng xác nhận. | **Đề xuất cần xác nhận** |
| `BR-R5-53` | **Không hạ chuẩn bảo mật:** access token vẫn ngắn hạn; refresh chỉ gửi HTTPS (hoặc cấu hình dev nhất quán); không nhúng refresh token vào URL/query; không log; giới hạn tần suất refresh; kiểm tra session/tenant ở Redis; thu hồi khi đổi mật khẩu/khóa tài khoản nếu hệ thống có. | **Đề xuất — Architect xác nhận** |
| `BR-R5-54` | **Kiểm chứng:** backend test trên PostgreSQL/Redis thật cho cấp phát/refresh/sliding/rotation/reuse/revoke/TTL; browser test (không `.spec.ts`) mô phỏng hết hạn access token (TTL ngắn test hoặc chờ) trên core web + module inventory + mobile: không bị đăng xuất khi phiên còn hiệu lực; hết refresh → về login với thông báo 1 lần; 0 `console.error`. | Đề xuất |

### 7.3. AC đề xuất (`AC-S13-005-10`) — Given/When/Then
**Given** người dùng đã đăng nhập ở core web/module inventory (và mobile nếu trong phạm vi), access token hết hạn sau thời hạn ngắn (15 phút hoặc cấu hình test), **When** người dùng tiếp tục thao tác (mọi request API), **Then**: (a) request 401 được refresh tự động **một lần** qua shared interceptor và request gốc được retry thành công — người dùng **không** bị chuyển về `/login?expired=true`, không mất dữ liệu đang nhập; nhiều request đồng thời chỉ refresh 1 lần; (b) refresh token còn hiệu lực + phiên hoạt động → Redis sliding gia hạn đúng theo chính sách được chốt; refresh token hết hạn/thu hồi/reuse → xóa phiên sạch, chuyển login 1 lần kèm thông báo i18n, không vòng lặp; (c) nếu áp dụng xoay vòng, client lưu refresh token mới và refresh lần sau thành công; (d) mobile cập nhật token signal đúng sau refresh; (e) có test backend PostgreSQL/Redis thật (TTL/sliding/rotation/reuse/logout) + browser test end-to-end core web + inventory (và mobile nếu thuộc phạm vi), 0 `console.error`; (f) tài liệu chính sách phiên (giá trị TTL/sliding/absolute) được ghi trong `DES` + hướng dẫn triển khai/người dùng, có xác nhận của người quyết định.
**Truy vết:** `RAW-S13-003` mục 9 (`EV-R5-09`, `GAP-R5-09`); `BUG-765`; `BL-R5-09` (OWASP/NIST/Auth0/RFC 9700); **các phần cần xác nhận:** con số chính sách, xoay vòng refresh token, cookie vs localStorage, phạm vi mobile.

---

## 8. Mục 10 — Mobile: menu layout luôn mở, đẩy nội dung xuống (`BUG-766`)

### 8.1. Bằng chứng đã kiểm chứng

| Vị trí | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Settings layout | `<aside>` nav luôn render khi `navRail()` (không ẩn theo breakpoint); container chỉ `lg:flex-row` → dưới `lg` aside nằm trên `<main>` (block) đẩy nội dung xuống toàn bộ chiều rộng menu | `src/frontend/shared/layouts/settings-layout/settings-layout.component.html:1,20-24,26-39,41-62`; `settings-layout.component.ts:78-82` |
| Theme mặc định | `defaultLayout: LayoutId.SIDE` | `theme-registry.ts:38` |
| Topbar | Nút hamburger mở `mobile-nav-drawer` (menu tài khoản/apps/drawer mobile), **không phải** menu điều hướng section của settings | `topbar.component.html:47-58,62-75`; `mobile-nav-drawer.component.ts:85-102` |
| Platform layout | `<aside>` luôn nằm trên `<main>` (không có responsive/off-canvas); `platform-topbar` không có nút menu mobile | `platform-layout.component.html:1-15`; `platform-topbar.component.html` |
| Inventory nav (đã đúng) | Panel mobile chỉ hiện khi URL `?nav=1`, tự ẩn mặc định — mẫu để áp dụng | `inventory-nav.component.ts:142-146`; `inventory-nav.component.html:45-109` |

### 8.2. Quy tắc đề xuất (`BR-R5-55..`)

- `BR-R5-55`: **Dưới breakpoint desktop (`< lg`, gồm mobile `390×844`):** aside nav của settings layout và platform layout **ẩn mặc định**, không chiếm chỗ; `<main>` chiếm toàn bộ chiều rộng; chỉ mở menu khi người dùng bấm nút menu (hamburger) dưới dạng **off-canvas drawer** (trượt từ trái, có overlay, đóng khi chọn mục/Esc/click overlay, focus trap, khóa cuộn nền, touch target `>=40px`); **desktop `>= lg` giữ sidebar như hiện tại**. Từ `>= 1024px` (lg) giữ nguyên không phá layout desktop.
- `BR-R5-56`: **Route-driven state:** trạng thái mở/đóng menu mobile lưu trên URL (ví dụ `?nav=1` / `?drawer=nav` theo pattern `?nav=1` của inventory nav do `DES-UI` chốt), F5/Back/Forward khôi phục; chọn mục điều hướng đóng drawer và giữ/không kẹt `?nav=1`; không dùng `signal()` thuần; nút mở menu có `aria-expanded`, `aria-controls`; drawer có `aria-modal`/role phù hợp.
- `BR-R5-57`: **Không xung đột với topbar/mobile-nav-drawer:** nút menu section phải phân biệt rõ với menu tài khoản/apps (`mobile-nav-drawer`) và menu module inventory (`inventory-nav`); không mở chồng 2 drawer cùng lúc; ID ổn định theo `ui_ux_standards.md` §8 (ví dụ `settings-mobile-nav-toggle`, `settings-mobile-nav-drawer`, `platform-mobile-nav-toggle`, `platform-mobile-nav-drawer` — DES chốt); i18n aria-label/title; Zero-Emoji; 0 `console.error`.
- `BR-R5-58`: **Kiểm tra responsive thật:** xác nhận ẩn/hiện theo đúng breakpoint; không nháy layout khi resize; cổng portal/overlay nằm trong viewport; `overflow=0` ngang; safe-area; menu cuộn được nếu nhiều mục; vẫn điều hướng được toàn bộ mục có quyền (theo `AC-S13-005-01`).

### 8.3. AC đề xuất (`AC-S13-005-11`) — Given/When/Then
**Given** người dùng mở ứng dụng web ở Mobile `390×844` (và Desktop `1440×1000` để đối chiếu) trên layout settings (có `navRail`) và platform layout, **When** vào trang bất kỳ (ví dụ settings, platform, module admin), **Then**: (a) ở mobile, menu điều hướng **ẩn hoàn toàn mặc định**, nội dung chính bắt đầu ngay trong viewport, không bị đẩy xuống dưới bởi `<aside>`; `overflow=0`, 0 `console.error`; (b) bấm nút menu mở off-canvas drawer đúng menu section (không mở nhầm drawer tài khoản/apps), đóng được bằng chọn mục/Esc/overlay, focus trap, touch `>=40px`, trạng thái đồng bộ URL (`?nav=1` hoặc tương đương) qua F5/Back/Forward; (c) ở desktop `>= lg` sidebar hiển thị bình thường như trước; (d) áp dụng nhất quán settings + platform layout, không xung đột mobile-nav-drawer/topbar/inventory nav; (e) ảnh chứng minh mobile trước-sau + desktop regression trong TR canonical; i18n parity, Zero-Emoji, stable ID.
**Truy vết:** `RAW-S13-003` mục 10 (`EV-R5-10`, `GAP-R5-10`); `BUG-766`; `BL-R5-10` (Bootstrap offcanvas/Ionic menu); liên hệ `AC-S13-005-01` (inventory nav).

---

## 9. AC kiểm chứng/hồi quy chung đợt Rework 5 (`AC-S13-005-12`)

**Given** toàn bộ thay đổi mục 1–10 đã triển khai, **When** QA chạy luồng end-to-end theo vai (V1–V4 như [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4) trên Desktop `1440×1000` và Mobile `390×844`, **Then**: (a) luồng nghiệp vụ inventory end-to-end vẫn đạt, không hồi quy các AC cũ; (b) 0 `console.error`, 0 key i18n thô, 4 file `vi`/`en` parity, Zero-Emoji, không inline template, stable ID duy nhất, không `.spec.ts`; (c) backend test JUnit 5 + RestAssured trên PostgreSQL/Redis thật (không H2/mock DB); (d) ảnh nghiệm thu đầy đủ trong một `TR-S13-001` canonical (cập nhật version, không tách ảnh), có bằng chứng từng mục 1–10; (e) tài liệu hướng dẫn liên quan (user/developer/deployment) cập nhật ở `TASK-782`; (f) không còn bug `Critical`/`High` mở. 
**Truy vết:** `RAW-S13-003` §2; [AGENTS.md](../../../../AGENTS.md); [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §6.

---

## 10. Truy vết & bàn giao Architect (`TASK-773`)

| AC | Nguồn RAW | Item | Design/ADR phải chốt |
| :--- | :--- | :--- | :--- |
| `AC-S13-005-05` | `RAW-S13-003` mục 5 | `BUG-761` | `DES-UI-S13-003`: chuẩn spacing chi tiết, class/component dùng chung, danh sách màn áp dụng, ảnh kiểm chứng |
| `AC-S13-005-06` | `RAW-S13-003` mục 6 | `BUG-762` | `DES-UI-S13-003` + `DES-ARCH-S13-003`/ADR-010: kiến trúc footer bảng chung (`tfoot`/slot/sticky), chuỗi chiều cao layout settings/platform + mobile data view, danh sách màn rà soát; giữ chuẩn bảng §7.3 |
| `AC-S13-005-07` | `RAW-S13-003` mục 6 | `REFACTOR-31` | `DES-UI-S13-003`: default 100 + options + URL state; `DES-API-S13-004`: quyết định backend default/`MAX_PAGE_SIZE`, giữ điều 25; `TASK-782` PM sửa rule + tài liệu; test dữ liệu `>100` |
| `AC-S13-005-08` | `RAW-S13-003` mục 7 | `BUG-763` | `DES-API-S13-004`: trường tên bổ sung trong DTO record + `ResponseKey`, enrich theo lô, tránh N+1, tương thích cũ; `DES-UI-S13-003`: format hiển thị thống nhất, danh sách cột/màn/detail/picker/home; test fallback tên rỗng/tenant |
| `AC-S13-005-09` | `RAW-S13-003` mục 8 | `BUG-764` | `DES-UI-S13-003`: shared error strategy (một nơi, vùng dành sẵn chống shift, focus/aria, ID duy nhất), sửa `sharp-*`/`inventory-field-error`/`confirm-summary`/`applyError`; `DES-API-S13-004`: giữ contract `errors[]` |
| `AC-S13-005-10` | `RAW-S13-003` mục 9 | `BUG-765` | `ADR-S13-009` + `DES-ARCH/API-S13-004`: thống nhất interceptor refresh shared; rotation/sliding/reuse; `RefreshTokenResponse` mở rộng additive; `SessionManager` Redis; mobile tokenSignal; tham số TTL cần khách hàng xác nhận; test PostgreSQL/Redis thật |
| `AC-S13-005-11` | `RAW-S13-003` mục 10 | `BUG-766` | `DES-UI-S13-003`: off-canvas menu mobile cho settings + platform layout, breakpoint, URL state, ID/i18n/a11y, không xung đột drawer hiện có; giữ desktop |
| `AC-S13-005-12` | `RAW-S13-003` §2 | Tổng hợp | `TRACE-S13-001` 0.3; `TP-S13-001`; một `TR-S13-001` canonical; `REV-S13-006` |

**Điểm cần Architect/PM quyết trước khi code:** `Q-R5-05..07` (bản đồ/CSP/offline — xem [ANL-S13-008](./08_ANL-S13-008_warehouse_map_and_location_grid.md)), `Q-R5-11` (mức chuẩn spacing chi tiết + shared), `Q-R5-12` (có đổi backend default page size sang 100 hay không, mobile), `Q-R5-13` (phạm vi “tất cả bảng”/module ngoài inventory), `Q-R5-14` (danh sách field/tên hiển thị mã - tên), `Q-R5-15` (con số chính sách phiên + xoay vòng + cookie, phạm vi mobile), `Q-R5-16` (cơ chế route-driven menu mobile, gộp hamburger). Chi tiết tại [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.4.
