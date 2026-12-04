# TASK-541: Data Validation 3 tab, AutoFilter dropdown theo cột, Sort 3 khóa, Split Text, Flash Fill, Remove Duplicates, Group/Subtotal & Workbook Links

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-541` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [BUG-261](./BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md), [BUG-264](./BUG-264_excel_data_validation_panel_stale_range_no_stop_alert_ui.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F29`, `F30`, `F34`–`F36`, `F48`, `F49`, `F58`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Data Validation (`475-F34`, `F35`)**: UI thiếu chọn `Operator`, thiếu loại `date`/`time`/`custom`, thiếu tab `Input Message` (tooltip khi chọn ô), thiếu tab `Error Alert` (`Stop`/`Warning`/`Information`), thiếu `Ignore blank` và `Clear All`.
2. **AutoFilter Dropdown trên cột (`475-F30`)**: Hiện chỉ có 1 ô `<input class="op-excel-filter-input">` gõ text đơn trên ribbon Data, không thể bấm vào mũi tên `▾` ngay trên tiêu đề bảng/cột để tìm, tick/untick danh sách giá trị duy nhất, lọc nhiều cột đồng thời hoặc lọc theo điều kiện (`>`, `<`, `contains`).
3. **Sort hộp thoại 1–3 khóa (`475-F29`)**: Hiện nút `customSort` dùng 1 input số cột phụ thô, chưa có UI chọn tối đa 3 khóa (Cột + Tăng/Giảm + checkbox `Dữ liệu có tiêu đề`).
4. **Data Tools thiếu hoàn toàn trên UI & core**: **Split Text to Columns** (`475-F49`), **Flash Fill** (`Ctrl+E`, `475-F49`), **Remove Duplicates** (`475-F36`), **Group / Ungroup Rows & Columns + Subtotal** (`475-F48`), **Workbook Links / Local Refresh All** (`475-F58`).

## 2. Phạm vi thực hiện

- Hoàn thiện Data Validation drawer 3 tab + tooltip Input Message khi chọn ô + cảnh báo Stop/Warning/Info chuẩn OOXML.
- Vẽ nút AutoFilter `▾` trực tiếp trên canvas tại các cột có AutoFilter; click mở popover tìm kiếm + danh sách checkbox giá trị duy nhất + sắp xếp A→Z/Z→A ngay tại cột.
- Bổ sung Drawer Sort 1–3 khóa, Text to Columns (preview theo delimiter/fixed width), Flash Fill (tự suy pattern chuỗi), Remove Duplicates (thông báo số dòng trùng đã xóa), Group/Ungroup outline level & Subtotal, và Workbook Links local.

## 3. Acceptance Criteria

- [x] Data Validation có đủ 3 tab (`Settings`, `Input Message`, `Error Alert`), chọn ô hiện Input Message, nhập sai xử lý đúng theo `Stop`/`Warning`/`Information`, paste dữ liệu sai chỉ cảnh báo không chặn cứng.
- [x] Bật Filter hiện mũi tên tại tiêu đề từng cột, mở danh sách tick/bỏ tick giá trị và lọc chéo nhiều cột + `Clear` khôi phục đúng.
- [x] Text to Columns, Flash Fill (`Ctrl+E`), Remove Duplicates, Group/Ungroup + Subtotal hoạt động chính xác trên vùng chọn, có Undo và persist OOXML (`outlinePr`).

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
