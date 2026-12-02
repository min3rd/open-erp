# TASK-545: Tab Xem (Sheet Views, New Window, Focus Cell, Navigation, Immersive Reader, Full Screen) & Tab Vẽ (Draw / Ink)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-545` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Open` |
| **Phụ thuộc** | [BUG-268](./BUG-268_excel_view_toggles_not_synced_to_url_lost_on_reload.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F51`, `475-F52`), [AUDIT-S12-001](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) (`X-A27`–`A33`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Sheet Views (`X-A27`)**: Chưa có chế độ tạo Sheet View tạm thời riêng (`New Sheet View`, `Keep`, `Exit`, `Switch View`) để lọc/sắp xếp riêng mà không làm xáo trộn trạng thái mặc định của sheet.
2. **Focus Cell, Navigation, New Window, Immersive Reader, Full Screen (`X-A28`, `X-A29`, `X-A31`)**:
   - **Focus Cell**: tô màu chữ thập nổi bật theo hàng & cột của ô đang chọn để dễ dò bảng lớn.
   - **Navigation Pane**: cây điều hướng toàn bộ Sheet, Named Ranges, Tables, Charts, PivotTables; click nhảy ngay tới đối tượng.
   - **Immersive Reader**: chế độ đọc giá trị ô dạng thẻ rõ nét cỡ lớn + chuyển tiếp hàng/cột.
   - **Full Screen** & **New Window** (mở tab/cửa sổ cùng URL state của workbook).
3. **Tab `Vẽ` (`Draw / Ink`, `X-A33`, `475-F52`)**: Hiện Excel Web chưa có tab `Draw`; bổ sung công cụ `Select`, `Draw with Touch`, `Pen`, `Highlighter`, `Eraser`, `Action Pen`, bảng màu/độ dày nét vẽ đè trên lưới và lưu nét vẽ vào `xl/drawings/`.

## 2. Acceptance Criteria

- [ ] Sheet Views cho phép tạo/đổi/thoát view với Sort/Filter độc lập và giữ trạng thái URL (`?sheetView=...`).
- [ ] Focus Cell vẽ highlight hàng+cột ô active mượt mà không làm trễ cuộn lưới; Navigation Pane liệt kê đủ sheets/tables/names/charts.
- [ ] Tab `Vẽ (Draw)` cho phép vẽ/xóa Ink trực tiếp bằng chuột/cảm ứng trên lưới Excel và lưu giữ nét vẽ khi xuất/mở lại `.xlsx`.
