# TASK-540: Conditional Formatting đầy đủ 5 nhóm (`Top/Bottom`, `Icon Sets`, `Duplicate`), Style tùy chỉnh, `Stop If True` & `Manage Rules`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-540` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [BUG-261](./BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F32`, `475-F33`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

- Hiện tại ở `office-webapp.component.html:3322–3368`, panel Conditional Formatting chỉ có 4 lựa chọn: `cellIs`, `containsText`, `dataBar`, `colorScale`; trong `conditional.ts` mới hỗ trợ thêm `top10` và `expression` ở mức engine nhưng **chưa nối ra UI**, và chưa có nhóm **`Icon Sets`**, **`Above/Below Average`**, **`Date Occurring`**, **`Duplicate/Unique Values`**.
- Chưa cho người dùng chọn Fill/Text Color/Bold/Border của quy tắc từ UI, chưa hỗ trợ cờ **`Stop If True`**, chưa có nút đổi thứ tự ưu tiên **Move Up / Move Down** trong `Manage Rules`, chưa có menu con chuẩn Excel (`Highlight Cells Rules`, `Top/Bottom Rules`, `Data Bars`, `Color Scales`, `Icon Sets`, `New Rule`, `Clear Rules ▸ Selection / Entire Sheet`, `Manage Rules`).

## 2. Phạm vi thực hiện

- Mở rộng `conditional.ts` + `excel-grid.component.ts` vẽ đủ 5 nhóm gồm `Icon Sets` (3 mũi tên, 3 đèn giao thông, 3 cờ, 5 đánh giá), `Data Bars` gradient/solid âm dương, `Color Scales` 2–3 màu, `Top/Bottom`, `Duplicate/Unique`, `Expression` (`=...`).
- Tự động lấy `excelRange()` làm mặc định khi mở drawer CF; nâng cấp Drawer `Manage Rules` hỗ trợ sửa rule, đổi ưu tiên (kéo/nút Lên-Xuống), bật/tắt `stopIfTrue`, và `Clear Rules` (chỉ vùng chọn vs toàn sheet).
- Round-trip OOXML `<conditionalFormatting>` & `<cfRule>` (kèm `<extLst>` nếu cần).

## 3. Acceptance Criteria

- [x] Người dùng tạo được đủ 5 nhóm rule (`Highlight`, `Top/Bottom`, `Data Bars`, `Color Scales`, `Icon Sets`) từ menu ribbon & drawer CF.
- [x] Lưới canvas vẽ sắc nét Icon Sets, Data Bars và Color Scales theo đúng giá trị ô và sau recalc công thức.
- [x] `Manage Rules` cho phép sửa rule, đổi thứ tự ưu tiên ảnh hưởng kết quả render cuối, bật `Stop If True`, xóa quy tắc theo vùng chọn / toàn sheet và lưu `.xlsx` mở lại còn nguyên.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
