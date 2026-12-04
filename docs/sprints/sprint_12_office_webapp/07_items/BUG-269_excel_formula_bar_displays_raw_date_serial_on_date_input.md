# BUG-269: Formula Bar hiển thị mã số serial thô (`46357`) sau khi nhập ngày hoặc nhấn `Ctrl+;`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-269` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UX Nhập liệu & Hiển thị ngày/giờ) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F02`, `475-F11`, `475-F26`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`authoringSteps.ctrl_semicolon_insert_date`: `got='46357'`) |

## 1. Mô tả lỗi & Tác động

- Khi người dùng bấm `Ctrl+;` (`insertCurrentExcelDate('date')`) hoặc nhập ngày hợp lệ (`2026-12-01`), `parseUserCellInput` chuyển đổi ngày thành serial Excel (`46357`) với `type: 'number'` và định dạng `yyyy-mm-dd`. Trên lưới canvas hiển thị đúng `2026-12-01`, **nhưng trên thanh Formula Bar (`formulaBarValue()` -> `selectedCellValue()`) lại hiển thị số thô `46357`**, gây khó hiểu khi người dùng bấm lại vào ô để xem hoặc sửa ngày.

## 2. Các bước tái hiện

1. Chọn ô trống `A3` trên sheet, nhấn `Ctrl+;`.
2. Chọn lại ô `A3` và nhìn lên thanh Formula Bar: hiển thị `46357` thay vì `2026-12-01` (hoặc `01/12/2026`).

## 3. Kết quả mong đợi

- Khi ô không có công thức nhưng có `type === 'number'` kèm `numberFormat` dạng ngày/giờ (`yyyy-mm-dd`, `dd/mm/yyyy`, `h:mm`, ...), `selectedCellValue()` (dùng cho Formula Bar và trình soạn thảo nội tuyến `F2`/`dblclick`) cần hiển thị chuỗi ngày/giờ dễ đọc thay vì số serial thô, để người dùng chỉnh sửa trực tiếp chính ngày đó.

## 4. Acceptance Criteria

- [x] Bấm `Ctrl+;`, `Ctrl+Shift+;`, hoặc nhập `2026-12-01` / `14:30`: lưới và Formula Bar + editor khi mở lại `F2` đều hiển thị chuỗi ngày/giờ chuẩn (`2026-12-01` / `14:30`), trong khi giá trị tính toán công thức (`=YEAR(A3)`, `=A3+7`) vẫn giữ đúng serial numeric.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
