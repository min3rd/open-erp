# TASK-539: Ribbon Overflow `...`, 6 nhóm Function Library, Find & Replace, Go To Special, Paste Special & Fill Series cho Excel

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-539` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [BUG-262](./BUG-262_excel_ribbon_horizontal_scrollbar_overlap_and_1280_single_clipping.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F23`, `475-F60`, `475-F62`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Responsive Ribbon Overflow & Single-Line**: Excel hiện không có nút overflow `...` ở Classic (`1280px`) lẫn Single-Line (`1440px`), và panel `toggleExcelData()` bị dùng chung ôm cả 3 nút khác nhau (`Home ▸ Find`, `Formulas ▸ Thêm tên`, `Data ▸ Tìm trong sheet`).
2. **Function Library (`X-A14`)**: Tab Công thức mới chỉ có `Chèn hàm` và `AutoSum`, thiếu 6 nhóm menu thư viện hàm chuẩn Excel (`Tài chính`, `Logic`, `Văn bản`, `Ngày & Giờ`, `Tra cứu & Tham chiếu`, `Toán học & Lượng giác`, `Thêm hàm...` -> Thống kê/Kỹ thuật/Thông tin).
3. **Find & Replace + Go To Special (`475-F60`)**: Panel dữ liệu chỉ hỗ trợ tìm kiếm đơn (`updateExcelFind`), **chưa có Replace / Replace All** (Match case, Whole cell, Search in Formulas/Values) và **Go To / Go To Special** (Blanks, Constants, Formulas, Comments, Conditional Formats, Data Validation).
4. **Paste Special & Fill Series (`475-F62`)**: Nút `Dán` chưa có dropdown menu `Paste Values`, `Paste Formulas`, `Paste Formats`, `Transpose`; thiếu hộp thoại `Fill ▸ Series` (Linear, Growth, Date, Step, Stop value).

## 2. Phạm vi thực hiện

- Tách panel riêng cho `Find & Replace` (Drawer chuyên biệt bên phải, `?drawer=excelFind`), `Name Manager`, và `Data Tools`.
- Bổ sung cơ chế thu gọn nhóm overflow `...` cho `.op-ribbon-excel` ở mọi kích thước (`1280px`, Single-Line `1440px`, Mobile).
- Mở rộng `excel-edit.ts` / `excel-sort.ts` với `replaceInSheet()`, `findSpecialCells()`, `pasteSpecial()`, `fillSeries()`.
- Thêm 6 menu dropdown trên tab Công thức liên kết thẳng tới `formula-catalog.ts` theo từng category.

## 3. Acceptance Criteria

- [ ] Ở `1280px` Classic và `1440px` Single-Line: không còn nút nào bị cắt/tràn; nút overflow `...` mở đầy đủ các nhóm bị ẩn.
- [ ] `Find & Replace` hỗ trợ Tìm & Thay thế từng ô / tất cả (`Ctrl+H`) với Undo trọn gói; `Go To Special` chọn chính xác tất cả ô `Constants` / `Formulas` / `Blanks` / `Comments`.
- [ ] Menu dropdown dưới `Paste` cho phép `Paste Values Only` (tách bỏ công thức giữ kết quả), `Paste Formulas`, `Paste Formatting`, `Transpose`.
- [ ] Tab `Công thức` có 6 nhóm Function Library dropdown chọn trực tiếp hàm vào Formula Bar + gợi ý tham số.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs --phase=all` — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
