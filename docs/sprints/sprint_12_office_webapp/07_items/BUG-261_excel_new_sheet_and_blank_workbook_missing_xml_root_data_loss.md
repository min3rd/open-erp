# BUG-261: Sheet thêm mới (`+`) và sổ trống (`Excel trống`) thiếu `xmlRoot`/`path` — mất dữ liệu sheet mới khi lưu `.xlsx` và vô hiệu hóa Protect/DV/CF

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-261` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Toàn vẹn dữ liệu / OOXML Persistence) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F28`, `475-F32`–`F35`, `475-F38`, `475-F50`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`data_validation_create_and_dropdown_pick`, `protect_sheet_locks_editing_and_ribbon`) |

## 1. Mô tả lỗi & Tác động

- Khi người dùng bấm nút `+` trên thanh sheet (`addExcelSheet()`) để thêm trang tính mới vào một file `.xlsx` đã mở, hoặc tạo sổ mới từ `Tệp ▸ Mới ▸ Excel trống` (`newDocument('excel')`), model sheet được khởi tạo dưới dạng `{ name, cells: new Map(), maxRow: 0, maxCol: 0, merges: [] }` **không có `xmlRoot` và `path`**.
- Hệ quả trực tiếp:
  1. **Mất dữ liệu khi lưu/xuất `.xlsx` (`xlsx-save.ts:51`)**: Khi lưu file gốc (`zip != null`), vòng lặp `for (const sheet of doc.sheets) { if (!sheet.path || !sheet.xmlRoot) continue; ... }` **bỏ qua toàn bộ sheet vừa thêm bằng `+`** — mọi ô, công thức mới nhập ở sheet mới biến mất hoàn toàn khi mở lại file `.xlsx`!
  2. **Vô hiệu hóa âm thầm các tính năng XML**: `setSheetProtection` (`excel-names.ts:66`), `addValidationRule` (`excel-rules.ts:67`), `addConditionalRule` (`conditional.ts:44`), `writeTableParts` (`xlsx-save.ts:151`) đều có `if (!sheet.xmlRoot) return;` nên **Bảo vệ sheet, Data Validation, Conditional Formatting, Table đều không hoạt động** trên sheet vừa tạo mới hoặc workbook tạo từ đầu!
  3. Ngoài ra, `writeTableParts` (`xlsx-save.ts:150`) và `saveCsv` (`xlsx-save.ts:256`) cố định `doc.sheets[0]`, làm xuất CSV sai sheet khi người dùng đang đứng ở Sheet 2/Sheet 3.

## 2. Các bước tái hiện (thao tác thật)

1. Mở `sample.xlsx` bằng thao tác kéo-thả hoặc `File ▸ Mở`.
2. Bấm nút `+` ở góc phải thanh sheet tabs để thêm sheet mới (`Sheet3`).
3. Nhập dữ liệu vào `A1`, sau đó vào `Xem lại ▸ Bảo vệ sheet` -> thử gõ phím vào ô `F1`: vẫn gõ được (`blockedTyping = false`, `boldDisabled = false`).
4. Vào `Dữ liệu ▸ Kiểm tra dữ liệu`, áp dụng rule lên vùng chọn -> không lưu được rule XML vì `sheet.xmlRoot` bằng `undefined`.
5. Vào `Tệp ▸ Xuất ▸ .xlsx` để lưu lại workbook.

## 3. Kết quả mong đợi

- Mọi sheet khởi tạo mới (`addExcelSheet`, `duplicateExcelSheet`, `newDocument('excel')`) phải có sẵn `xmlRoot` (`<worksheet>...<sheetData/></worksheet>`) và `path` (`xl/worksheets/sheetN.xml`) đồng bộ với `workbookRoot` và `[Content_Types].xml` / `workbook.xml.rels`.
- Xuất `.xlsx` bảo toàn 100% sheet mới thêm (cùng toàn bộ ô, công thức, format, DV, CF, Protect) và `saveCsv` xuất đúng sheet đang chọn (`activeSheetIndex`).

## 4. Nguyên nhân gốc (đã kiểm chứng)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:3933` (`newDocument('excel')`): khởi tạo `sheets: [{ name: 'Sheet1', cells: new Map(), maxRow: 0, maxCol: 0, merges: [] }]` thiếu `xmlRoot`, `path`, `workbookRoot`, `stylesRoot`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:15911` (`addExcelSheet`): tạo sheet mới không có `xmlRoot`, `path` và không cập nhật `<sheet>` + `<Relationship>` + `<Override>` vào `workbookRoot`/`packageEntries`.
- `plugins/office-webapp/web/src/app/core/office/xlsx-save.ts:51, 150, 256`: bỏ qua sheet thiếu `sheet.path`/`sheet.xmlRoot`; `writeTableParts` & `saveCsv` hardcode `doc.sheets[0]`.

## 5. Hướng sửa đề xuất

- Viết helper `ensureSheetXmlPart(excelDoc, sheet)` + `ensureWorkbookXmlRoot(excelDoc)` trong `core/office/xlsx-save.ts` hoặc `xlsx.ts`:
  - Khởi tạo `<worksheet xmlns="...">` hợp lệ cho mọi sheet chưa có `xmlRoot`, đồng bộ các cell/merge đang có vào `<sheetData>`.
  - Tự cấp `sheet.path = xl/worksheets/sheetN.xml`, thêm `<sheet>`, `<Relationship>`, `<Override>` vào `workbookRoot`, `xl/_rels/workbook.xml.rels`, `[Content_Types].xml` trước khi chạy `addValidationRule` / `addConditionalRule` / `setSheetProtection` / `saveXlsx`.
- Truyền `sheetIndex` đang chọn vào `saveCsv(doc, selectedSheet)`.

## 6. Acceptance Criteria

- [x] Sheet thêm mới qua `+` và sổ mới qua `Tệp ▸ Mới ▸ Excel trống` hỗ trợ đầy đủ Protect Sheet, Data Validation, Conditional Formatting ngay lập tức.
- [x] Xuất `.xlsx` sau khi thêm sheet mới (có công thức, style, DV, CF, Protect) rồi mở lại: **100% sheet mới và dữ liệu bên trong còn nguyên vẹn** (LibreOffice & app đều mở sạch).
- [x] Xuất `.csv` khi đang đứng ở Sheet 2 xuất đúng dữ liệu của Sheet 2 với UTF-8 BOM.
- [x] Có test trong `smoke.mts` và E2E xác minh round-trip `addExcelSheet` + `newDocument('excel')`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
