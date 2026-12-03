# BUG-274: Panel `Dữ liệu` (`excelDataOpen`) và `Định dạng ô` (`excelFormatOpen`) nhồi nhét hàng loạt nút rời rạc không đúng ngữ cảnh lệnh mở từ Ribbon

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-274` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UX Architecture / Information Hierarchy) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md), [`TASK-539`](./TASK-539_excel_ribbon_overflow_function_library_find_replace_and_paste_special.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-02`, [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md)) |
| **Bằng chứng** | [`panel-data-1440.png`](../08_testing/evidence/excel-qa-ui/panel-data-1440.png), [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png), [`excel-ui-audit.json`](../08_testing/evidence/excel-ui-audit.json) (`panelsDesktop1440`) |

## 1. Mô tả lỗi & Tác động

1. **Panel `excelDataOpen()` ("kitchen sink" — 14 nhóm lệnh không liên quan nhét chung 1 bảng)**:
   - Người dùng bấm **`Tìm & Chọn`** (tab Trang chủ), **`Sắp xếp & Lọc ▸ Áp dụng bộ lọc`** (popover Trang chủ), **`Thêm tên`** (tab Công thức), hoặc **`Tìm trong sheet`** (tab Dữ liệu) đều mở ra **cùng một panel `"Dữ liệu"`** chứa **34 nút `.op-text-btn`** xếp nối đuôi nhau không phân nhóm: Tìm kiếm, Sắp xếp tăng/giảm, **`Khóa phụ (cột) 0..20`** (bắt nhập chỉ số cột thô thay vì tên cột A/B/C), Chèn phải/xuống, Xóa trái/lên, Chèn/Xóa dòng cột, AutoSum/Xóa nội dung, Lọc, Hiện công thức, Tính lại/Tính thủ công, Bảo vệ sheet/workbook, Quản lý tên và Bình luận ([`panel-data-1440.png`](../08_testing/evidence/excel-qa-ui/panel-data-1440.png)). Phần Quản lý tên và Bình luận bị đẩy khuất hẳn xuống dưới fold không nhìn thấy khi mở từ `Công thức ▸ Thêm tên`.
2. **Panel `excelFormatOpen()` lặp lại thô sơ thanh Ribbon**:
   - Bấm `Định dạng` trên tab `Trang chủ` mở panel chứa **31 nút chữ thô** (`B`, `I`, `U`, `U2`, `S`, `A−`, `A+`, `%`, `,`, `₫`, `.0−`, `.0+`) thay vì các nhóm thuộc tính chuẩn của hộp thoại Format Cells (Number / Alignment / Font / Border / Fill / Protection dạng Accordion hoặc Tab).

## 2. Các bước tái hiện

1. Mở `sample.xlsx`, bấm `Trang chủ ▸ Tìm & Chọn` hoặc `Công thức ▸ Thêm tên`.
2. Quan sát [`panel-data-1440.png`](../08_testing/evidence/excel-qa-ui/panel-data-1440.png): dù bấm `Tìm & Chọn` hay `Thêm tên`, panel đều hiện đủ 14 nhóm chức năng dàn dài tràn màn hình và phải cuộn mới thấy Name Manager ở gần đáy.
3. Bấm `Trang chủ ▸ Định dạng` -> quan sát [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png).

## 3. Kết quả mong đợi

- Tách `excelDataOpen()` thành các drawer đúng ngữ cảnh tương ứng với nút bấm trên Ribbon:
  - `Tìm & Chọn` / `Tìm trong sheet` / `Ctrl+F` / `Ctrl+H` → Drawer **Tìm & Thay thế** chuyên biệt (kèm Go To / Go To Special).
  - `Công thức ▸ Thêm tên` → Drawer **Quản lý tên (Name Manager)** chuyên biệt.
  - `Sắp xếp & Lọc nâng cao` → Drawer/Dialog **Tùy chỉnh Sắp xếp & Bộ lọc** chọn theo tên cột (`A`, `B`, header dòng đầu), không bắt gõ số index thô `0..20`.
- `Định dạng ô` tổ chức theo các tab/section thu gọn Fluent (Số, Căn chỉnh, Phông chữ, Viền, Màu nền, Bảo vệ ô) thay vì 31 nút text rời rạc.

## 4. Nguyên nhân gốc

- `office-webapp.component.html:1287, 1388, 1476, 6906` và `office-webapp.component.ts:13521`: nhiều lệnh Ribbon khác nhau cùng trỏ vào `toggleExcelData()` -> mở khối `office-webapp.component.html:3212..3311`.
- `office-webapp.component.html:3121..3210`: `excelFormatOpen` chỉ render các hàng `.op-format-row` nối tiếp nhau không có card/tab/accordion.

## 5. Acceptance Criteria

- [x] Bấm `Tìm & Chọn` mở đúng panel Tìm & Thay thế; bấm `Thêm tên` mở thẳng Quản lý tên (Name Manager) ở ngay vùng nhìn thấy không cần cuộn qua Sort/Cell Ops.
- [x] Khóa phụ Sort cho phép chọn cột theo nhãn cột/header thay vì `<input type="number" min="0" max="20">`.
- [x] Panel Định dạng ô tổ chức theo nhóm section/tab Fluent gọn gàng, tái sử dụng component/style chung.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Regression**: `excel-ui-audit.json` ghi 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`; ảnh baseline `visual-excel/baseline` khớp 0.00%.
