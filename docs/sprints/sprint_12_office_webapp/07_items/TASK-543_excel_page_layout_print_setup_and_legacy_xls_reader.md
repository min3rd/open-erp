# TASK-543: Tab Bố cục trang (Margins, Orientation, Size, Print Area, Breaks, Print Titles, RTL), In/PDF chia trang & Đọc file `.xls` legacy

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-543` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F05`, `475-F40`, `475-F41`, `475-F57`), [AUDIT-S12-001](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) (`X-A13`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Tab `Bố cục trang` (`Page Layout`)**: Hiện chỉ có 4 nút (`Đường lưới`, `Tiêu đề cột/hàng`, `Bố cục trang`, `In`), thiếu toàn bộ chức năng cấu hình trang in theo `X-A13` & `475-F57`: **Margins** (Normal/Wide/Narrow/Custom), **Orientation** (Portrait/Landscape), **Paper Size** (A4, A3, Letter...), **Print Area** (Set/Clear), **Breaks** (Insert/Remove Page Break), **Print Titles** (lặp hàng tiêu đề khi in nhiều trang), **Sheet Right-to-Left (RTL)**, Header/Footer trang in, và persist vào `<pageSetup>`, `<pageMargins>`, `<rowBreaks>`, `sheetViews/@rightToLeft`.
2. **In & Xuất PDF chia trang (`475-F40`)**: Bổ sung engine chia trang vùng có dữ liệu + Header/Footer + ẩn gridlines theo tùy chọn khi in hoặc xuất PDF.
3. **Đọc `.xls` (OLE2 BIFF8) & chuyển đổi (`475-F05`, `475-F41`)**: Hỗ trợ mở tệp `.xls` cũ dạng read-only + cảnh báo `OFFICE_LEGACY_EXPORT_AS_OOXML` + nút chuyển đổi / `Ctrl+S` xuất sang `.xlsx` (giống luồng `.doc`/`.rtf` bên Word).

## 2. Acceptance Criteria

- [x] Tab `Bố cục trang` có đầy đủ nhóm `Page Setup (Margins, Orientation, Size, Print Area, Breaks, Print Titles)` và `Sheet Options (RTL, View/Print Gridlines, View/Print Headings)`.
- [x] Thay đổi Orientation/Margins/Print Area phản ánh đúng trên đường ngắt trang `Page Break Preview` & chế độ `Page Layout` và lưu vào XML `.xlsx`.
- [x] Mở file `.xls` hiển thị đầy đủ giá trị các sheet ở chế độ chỉ đọc kèm banner cảnh báo và nút lưu thành `.xlsx`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
