# BUG-269: Formula Bar hiển thị mã số serial thô (`46357`) sau khi nhập ngày hoặc nhấn `Ctrl+;`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-269` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UX Nhập liệu & Hiển thị ngày/giờ) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Open` |
| **Phụ thuộc** | `TASK-475` (`475-F02`, `475-F11`, `475-F26`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/09_TR-S12-009_excel_full_ui_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`authoringSteps.ctrl_semicolon_insert_date`: `got='46357'`) |

## 1. Mô tả lỗi & Tác động

- Khi người dùng bấm `Ctrl+;` (`insertCurrentExcelDate('date')`) hoặc nhập ngày hợp lệ (`2026-12-01`), `parseUserCellInput` chuyển đổi ngày thành serial Excel (`46357`) với `type: 'number'` và định dạng `yyyy-mm-dd`. Trên lưới canvas hiển thị đúng `2026-12-01`, **nhưng trên thanh Formula Bar (`formulaBarValue()` -> `selectedCellValue()`) lại hiển thị số thô `46357`**, gây khó hiểu khi người dùng bấm lại vào ô để xem hoặc sửa ngày.

## 2. Các bước tái hiện

1. Chọn ô trống `A3` trên sheet, nhấn `Ctrl+;`.
2. Chọn lại ô `A3` và nhìn lên thanh Formula Bar: hiển thị `46357` thay vì `2026-12-01` (hoặc `01/12/2026`).

## 3. Kết quả mong đợi

- Khi ô không có công thức nhưng có `type === 'number'` kèm `numberFormat` dạng ngày/giờ (`yyyy-mm-dd`, `dd/mm/yyyy`, `h:mm`, ...), `selectedCellValue()` (dùng cho Formula Bar và trình soạn thảo nội tuyến `F2`/`dblclick`) cần hiển thị chuỗi ngày/giờ dễ đọc thay vì số serial thô, để người dùng chỉnh sửa trực tiếp chính ngày đó.

## 4. Acceptance Criteria

- [ ] Bấm `Ctrl+;`, `Ctrl+Shift+;`, hoặc nhập `2026-12-01` / `14:30`: lưới và Formula Bar + editor khi mở lại `F2` đều hiển thị chuỗi ngày/giờ chuẩn (`2026-12-01` / `14:30`), trong khi giá trị tính toán công thức (`=YEAR(A3)`, `=A3+7`) vẫn giữ đúng serial numeric.
