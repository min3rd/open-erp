# TASK-543: Tab Bố cục trang (Margins, Orientation, Size, Print Area, Breaks, Print Titles, RTL), In/PDF chia trang & Đọc file `.xls` legacy

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-543` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Open` |
| **Phụ thuộc** | [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F05`, `475-F40`, `475-F41`, `475-F57`), [AUDIT-S12-001](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) (`X-A13`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Tab `Bố cục trang` (`Page Layout`)**: Hiện chỉ có 4 nút (`Đường lưới`, `Tiêu đề cột/hàng`, `Bố cục trang`, `In`), thiếu toàn bộ chức năng cấu hình trang in theo `X-A13` & `475-F57`: **Margins** (Normal/Wide/Narrow/Custom), **Orientation** (Portrait/Landscape), **Paper Size** (A4, A3, Letter...), **Print Area** (Set/Clear), **Breaks** (Insert/Remove Page Break), **Print Titles** (lặp hàng tiêu đề khi in nhiều trang), **Sheet Right-to-Left (RTL)**, Header/Footer trang in, và persist vào `<pageSetup>`, `<pageMargins>`, `<rowBreaks>`, `sheetViews/@rightToLeft`.
2. **In & Xuất PDF chia trang (`475-F40`)**: Bổ sung engine chia trang vùng có dữ liệu + Header/Footer + ẩn gridlines theo tùy chọn khi in hoặc xuất PDF.
3. **Đọc `.xls` (OLE2 BIFF8) & chuyển đổi (`475-F05`, `475-F41`)**: Hỗ trợ mở tệp `.xls` cũ dạng read-only + cảnh báo `OFFICE_LEGACY_EXPORT_AS_OOXML` + nút chuyển đổi / `Ctrl+S` xuất sang `.xlsx` (giống luồng `.doc`/`.rtf` bên Word).

## 2. Acceptance Criteria

- [ ] Tab `Bố cục trang` có đầy đủ nhóm `Page Setup (Margins, Orientation, Size, Print Area, Breaks, Print Titles)` và `Sheet Options (RTL, View/Print Gridlines, View/Print Headings)`.
- [ ] Thay đổi Orientation/Margins/Print Area phản ánh đúng trên đường ngắt trang `Page Break Preview` & chế độ `Page Layout` và lưu vào XML `.xlsx`.
- [ ] Mở file `.xls` hiển thị đầy đủ giá trị các sheet ở chế độ chỉ đọc kèm banner cảnh báo và nút lưu thành `.xlsx`.
