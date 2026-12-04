# BUG-263: Chế độ `Chỉ xem` không khóa menu chuột phải Sheet Tab & Bảo vệ sheet thiếu `[disabled]` trên 22 nút ribbon

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-263` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Phân quyền / Bảo vệ dữ liệu) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `BUG-261`, `TASK-544`, `TASK-475` (`475-F50`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`shellAndModes.viewingMode`, `authoringSteps.protect_sheet_locks_editing_and_ribbon`) |

## 1. Mô tả lỗi & Tác động

1. **Trong chế độ `Chỉ xem` (`readingView() === true`)**: Tuy ứng dụng ẩn ribbon, khóa phím gõ ô, disable ô nhập Formula Bar và nút `+` thêm sheet, nhưng toàn bộ **menu ngữ cảnh chuột phải trên Sheet Tab (`.op-sheet-ctx`: `Thêm trang tính`, `Đổi tên`, `Nhân bản`, `Xóa trang tính`, 8 ô màu tab + `Không màu`) vẫn hoạt động bình thường (`disabled: false`)**, và các hàm `duplicateExcelSheet`, `startRenameSheet`, `deleteExcelSheet`, `setSheetTabColor` không kiểm tra `excelReadOnly()`. Ngoài ra double-click lên tiêu đề file hoặc double-click lên tên sheet tab vẫn cần khóa chặt ở chế độ Chỉ xem.
2. **Khi bật `Bảo vệ sheet` (`excelSheetProtected() === true`)**: Ribbon không ẩn đi, và **22 nút chỉnh sửa/định dạng trên ribbon** (`excelPainter`, `excelFontPicker`, `excelFontSizePicker`, `excelNumberFormat`, `excelCf`, `excelTableFmt`, `excelCellStyles`, `excelFormat`, `excelSort`, `togglePivot`, `toggleTable`, `toggleChart`, `excelAutoSum` trên Formulas, `applyExcelFilter`, `clearExcelFilter`, `toggleDv`, `toggleExcelWorkbookProtection`, `excelFreeze`, v.v.) **không hề gắn `[disabled]="excelReadOnly()"`**, khiến các popover/panel chỉnh sửa vẫn mở và bấm được (hoặc một số nút `toggleFreezePane`, `setSheetTabColor` không check `if (this.excelReadOnly()) return;` trong `.ts` vẫn sửa đổi được workbook đang bảo vệ!).
3. **Kế thừa từ `BUG-261`**: Trên sheet mới tạo bằng `+`, `setSheetProtection()` bỏ qua vì `!sheet.xmlRoot`, khiến Bảo vệ sheet hoàn toàn vô dụng (`blockedTyping = false`).

## 2. Các bước tái hiện (thao tác thật)

1. Mở `sample.xlsx`, bấm nút `Đang chỉnh sửa ▾` ở góc phải thanh tab -> chọn `Chỉ xem` (`[data-mode="viewing"]`).
2. Chuột phải vào tab sheet `Doanh thu`: menu `.op-sheet-ctx` vẫn hiện đầy đủ `Thêm trang tính`, `Đổi tên`, `Nhân bản`, `Xóa trang tính`, màu tab đều `disabled: false` -> bấm `Nhân bản` hoặc đổi màu tab vẫn thay đổi workbook.
3. Chuyển về `Đang chỉnh sửa`, vào `Xem lại ▸ Bảo vệ sheet` -> sang `Trang chủ`: `excelCellStyles`, `excelFormat`, `excelCf`, `excelTableFmt`, `excelBorders`, `excelFillColor`, `excelFontColor`, `excelPainter`, tab `Chèn` / `Dữ liệu` / `Xem ▸ Cố định ngăn` vẫn sáng và bấm mở bình thường.

## 3. Kết quả mong đợi

- Trong chế độ `Chỉ xem`, mọi thao tác ghi/sửa/cấu trúc (bao gồm `.op-sheet-ctx`, double-click rename sheet/file, phím tắt `Ctrl+B/I/U/X/D/R/;`, context menu ô) đều bị khóa hoàn toàn.
- Khi bật `Bảo vệ sheet`, **100%** nút thay đổi dữ liệu/định dạng/cấu trúc trên 8 tab ribbon (trừ các nút điều hướng/tìm kiếm/tính toán/bỏ bảo vệ/hiển thị View) phải gắn `[disabled]="excelReadOnly()"` và hàm `.ts` tương ứng phải có guard `if (this.excelReadOnly()) return;`.

## 4. Nguyên nhân gốc

- `plugins/office-webapp/web/src/app/office-webapp.component.html:1069..1566`: 22 nút chỉnh sửa thiếu `[disabled]="excelReadOnly()"`; lines `3467–3505`: `.op-sheet-ctx` & `dblclick rename` thiếu khóa `excelReadOnly()`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts`: `duplicateExcelSheet`, `deleteExcelSheet`, `startRenameSheet`, `setSheetTabColor`, `toggleFreezePane` thiếu guard `if (this.excelReadOnly()) return;`.

## 5. Acceptance Criteria

- [x] Ở chế độ `Chỉ xem`: mở `.op-sheet-ctx` các mục Thêm/Đổi tên/Nhân bản/Xóa/Đổi màu đều `disabled` (hoặc không mở menu sửa), double-click tên sheet/tên file không kích hoạt nhập sửa.
- [x] Khi bật `Bảo vệ sheet` (kể cả trên sheet vừa thêm `+` hoặc file trống): không thể gõ vào ô, dán, kéo fill handle, và toàn bộ 22 nút sửa đổi trên ribbon đều chuyển trạng thái `disabled`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
