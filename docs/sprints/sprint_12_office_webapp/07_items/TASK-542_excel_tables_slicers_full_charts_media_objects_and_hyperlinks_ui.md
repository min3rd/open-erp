# TASK-542: Hoàn thiện PivotTable, Table/Forms/Checkbox, Slicer, 8 nhóm Chart, Pictures/Shapes/TextBox & Hyperlinks UI

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-542` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [BUG-261](./BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md), [BUG-270](./BUG-270_excel_chart_panel_hardcoded_range_negative_bars_and_small_desktop_targets.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F43`–`F46`, `F53`, `F55`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Insert Tab hiện chỉ có 4 nút** (`Pivot`, `Bảng`, `Biểu đồ`, `Bình luận mới`) — thiếu hoàn toàn các nhóm lệnh client theo `AUDIT-S12-001` `X-A08`..`X-A12`: **Pictures, Shapes, Text Box, Slicer, Checkbox cell, Form nhập liệu, Hyperlink UI**.
2. **Table (`xlsx-save.ts:150`)**: `writeTableParts` hiện cố định `doc.sheets[0]`, cần gắn đúng sheet chứa bảng, thêm toggle `Total Row` trực tiếp và tab ngữ cảnh `Table Design` khi con trỏ nằm trong bảng.
3. **PivotTable (`X-A07`)**: Bổ sung vùng `Filters` + gom nhóm ngày/số, nhiều trường Values/Rows cùng lúc, xuất kết quả thành sheet Pivot độc lập và persist `pivotTable*.xml` / `pivotCache*.xml`.
4. **Charts (`X-A10`)**: Bổ sung đủ 8 nhóm (thêm `Scatter`, `Pie/Doughnut`, `Statistical/Histogram`, `Combo`, `Area`), hiển thị trục `0` cho số âm, hiển thị trực tiếp trên lớp canvas/overlay của sheet (thay vì chỉ xem trước nhỏ trong drawer) và persist chart XML (`xl/charts/chart*.xml`, `drawing*.xml`).
5. **Hyperlinks (`X-A12`)**: Đã có model `ExcelHyperlink` & hàm `HYPERLINK()`, cần bổ sung giao diện chèn/sửa/xóa/mở liên kết trên ribbon Chèn & context menu chuột phải ô (`Ctrl+K`).

## 2. Acceptance Criteria

- [x] Tab `Chèn` hiển thị đầy đủ các nhóm `Tables (PivotTable, Table, Checkbox, Forms)`, `Illustrations (Pictures, Shapes)`, `Charts`, `Slicer`, `Text Box`, `Link (Ctrl+K)`, `Comment`.
- [x] Table hỗ trợ multi-sheet, Total Row & tab ngữ cảnh `Table`; Checkbox cell toggle trực tiếp bằng click/Space (giá trị `TRUE`/`FALSE`).
- [x] Biểu đồ, ảnh, shape/textbox hiển thị di chuyển/kéo kích thước được trên sheet và giữ nguyên khi lưu/mở lại `.xlsx`.
- [x] Hyperlink `Ctrl+K` hoạt động cả link sheet nội bộ (`#'Sheet2'!A1`) lẫn URL ngoài an toàn (`url-safety.ts`).

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
