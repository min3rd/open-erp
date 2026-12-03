# TASK-547: Đồng bộ Hệ thống Thiết kế 9 Panel Excel với Ribbon Fluent 2, Sửa Phân tầng Z-Index, Responsive Docking & Layout Status/Formula/Popover

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-547` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md), [BUG-271](./BUG-271_excel_statusbar_double_spacer_misalignment.md)–[BUG-275](./BUG-275_excel_popovers_formula_hint_single_line_labels_and_page_view_defects.md), [TASK-539](./TASK-539_excel_ribbon_overflow_function_library_find_replace_and_paste_special.md) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu

Xử lý dứt điểm toàn bộ lỗi che phủ, sai layout, thiếu đồng bộ giữa **Ribbon Fluent 2 / Shared Drawers** với **9 Panel phải của Excel** và các bề mặt chrome (Status Bar, Formula Bar, Popovers, Ribbon Overlay, Tablet `1024×768`, Mobile `390×844`, Dark Mode) được ghi nhận tại [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md).

## 2. Phạm vi thực hiện

1. **Khung Drawer Excel Fluent 2 đồng nhất (`.op-excel-drawer`) — khắc phục `BUG-273`**:
   - Thay thế vỏ cũ `.op-pivot-panel` / `.op-chart-panel` / `.op-chart-head` trên cả 9 panel (`chart`, `pivot`, `table`, `excelFormat`, `excelData`, `cf`, `dv`, `excelComments`, `excelStats`) bằng cấu trúc thống nhất:
     - Sticky header `.op-info-head` (`position: sticky; top: 0; background: var(--op-word-surface); z-index: 3`) có nút đóng icon `uiIcon('dismiss')` (`.op-icon-btn`), bỏ toàn bộ nút chữ `"Đóng"`.
     - CTA chính (`Áp dụng biểu đồ`, `Tạo Pivot`, `Tạo bảng`, `Thêm quy tắc`, `Lưu ghi chú`) dùng `.op-share-primary` (`#107c41`, chữ trắng).
     - Chuẩn hóa inputs/selects/color swatches/toggles theo token `--op-word-*` (tương thích Dark Mode), highlight nút loại biểu đồ đang chọn (`op-rb-active` / `aria-pressed`), và chuyển màu SVG biểu đồ sang CSS tokens thay vì `#9ca3af`/`#6b7280`/`#374151`.
   - Sửa ngay lỗi nhãn `"Xóa trang tính"` thành `"Xóa bình luận"` tại panel Bình luận (`office-webapp.component.html:3409`) và sửa đồng bộ dropdown cỡ chữ ô (`11` thay vì `8`) tại panel Định dạng ô (`office-webapp.component.html:3133`).
2. **Tách Panel Ngữ cảnh (`.op-excel-data` / `.op-excel-format`) — khắc phục `BUG-274`**:
   - Tách `excelDataOpen()` thành các drawer chuyên biệt: `Tìm & Thay thế` (từ `Tìm & Chọn` / `Tìm trong sheet`), `Quản lý tên` (từ `Công thức ▸ Thêm tên`), và `Tùy chỉnh Sắp xếp & Lọc` (chọn tên cột `A/B/C` + header thay vì input số `0..20`).
   - Tổ chức lại `excelFormatOpen()` theo accordion/section gọn gàng đồng bộ ngôn ngữ Ribbon.
3. **Sửa Phân tầng Z-Index, Docking Tablet/Mobile & Ribbon Overlay — khắc phục `BUG-272`**:
   - Sửa thang `z-index` tại `.op-shell-excel`: `.op-formula-bar-wrap` không được cao hơn Drawer/Panel (`z-index <= 12`, dưới `--op-z-panel: 20` và `.op-info-drawer`/`.op-erp-drawer`/`.op-settings-panel` >= `30`); áp style `.op-settings-panel .op-info-head` dùng chung cho `.op-office-root` thay vì chỉ `.op-shell-word`.
   - Sửa `@media (max-width: 1179px)` (`styles.css:4072`) & `@media (max-width: 640px)` (`styles.css:4188`): bỏ `height: 100%` thắng `bottom`, dock hoặc float drawer từ dưới Ribbon + Formula Bar đến trên Status Bar (`height: auto; top: var(--op-excel-drawer-top); bottom: var(--op-status-h)` trên Tablet, kèm `.op-panel-scrim` click ngoài/ESC để đóng).
   - Bổ sung Responsive Overflow `...` trên `1024px`, `1280px` và Single-Line; cải thiện `.op-ribbon-overlay` không trùm cứng đè mất Rows 1–2 / Formula Bar.
4. **Status Bar, Popovers & Formula Bar Overlay — khắc phục `BUG-271`, `BUG-275`**:
   - Xóa `.op-status-spacer` thừa ở `office-webapp.component.html:7056` khi `app() === 'excel'` để `"Sẵn sàng"` + `"Thống kê Workbook"` + selection stats neo sát mép trái.
   - Mở rộng `max-width` cho `excelInsertFn` hoặc thu `.op-fn-picker` khớp `100%` (`0` thanh cuộn ngang); bổ sung `excelAllSheets` vào logic neo hướng lên trên (`keepPopoverInViewport`) sát `.op-sheet-bar`; neo `.op-formula-ac` & `.op-formula-hint` theo mép trái vùng nhập công thức; bỏ `max-width: 62px` cắt chữ ở Single-Line Ribbon.

## 3. Acceptance Criteria

- [x] Đóng toàn bộ `BUG-271`..`BUG-275` khi chạy lại `qa-excel-ui-layout-audit.mjs` (`0` lỗi console, `0` lỗi chồng che chrome trên `1440×900`, `1280×800`, Tablet `1024×768`, Mobile `390×844`).
- [x] `9/9` panel Excel vượt qua kiểm toán đồng nhất Fluent 2 (`closeIsIconBtn === true`, sticky header, CTA `#107c41`, `hasHorizontalOverflow === false`, Dark Mode tương phản >= `4.5:1`).
- [x] Kiểm tra ảnh chụp sau sửa cho mọi panel, shared drawer, overlay, popover và status bar.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Panel audit**: 9/9 panel + 3 shared drawer + ribbon overlay + status/formula bar đo tại 1440×900, 1280×800, 1024×768, 390×844; không còn label/group bị che, ribbon Home không còn scrollbar ngang.
