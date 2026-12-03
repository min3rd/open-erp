# BUG-273: Giao diện 9 Panel bên phải Excel chưa đồng nhất với Ribbon Fluent 2, lỗi nhãn nút `"Xóa trang tính"`, sai cỡ chữ mặc định & lỗi Dark Mode biểu đồ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-273` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Design System Consistency / UI Defects / Dark Mode Contrast) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md), [`FEAT-52`](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-02`, [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md)) |
| **Bằng chứng** | [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png), [`panel-comments-1440.png`](../08_testing/evidence/excel-qa-ui/panel-comments-1440.png), [`panel-cf-1440.png`](../08_testing/evidence/excel-qa-ui/panel-cf-1440.png), [`panel-dv-1440.png`](../08_testing/evidence/excel-qa-ui/panel-dv-1440.png), [`panel-table-1440.png`](../08_testing/evidence/excel-qa-ui/panel-table-1440.png), [`panel-chart-dark-1440.png`](../08_testing/evidence/excel-qa-ui/panel-chart-dark-1440.png), [`excel-ui-audit.json`](../08_testing/evidence/excel-ui-audit.json) |

## 1. Mô tả lỗi & Tác động

So sánh trực tiếp thanh Ribbon Fluent 2 (và hệ Word Drawer `.op-info-drawer`/`.op-erp-drawer`) với toàn bộ **9 Panel bên phải của Excel** (`chart`, `pivot`, `table`, `excelFormat`, `excelData`, `cf`, `dv`, `excelComments`, `excelStats`) cho thấy thiết kế rời rạc, thiếu đồng bộ ngôn ngữ giao diện và có nhiều lỗi hiển thị trực quan:

1. **Không đồng nhất hệ thống thiết kế Fluent 2 (`9/9` panel)**:
   - Dùng class vỏ cũ `.op-pivot-panel` / `.op-chart-panel` và header `.op-chart-head` với `position: static` (trôi mất tiêu đề & nút đóng khi cuộn nội dung dài như `excelData` hay `excelFormat`), thay vì `.op-info-head` sticky.
   - Cả **9/9 panel** đóng bằng nút chữ **`Đóng`** (`closeIsIconBtn: false`) thay vì nút icon `✕` (`.op-icon-btn`) như các drawer chuẩn.
   - **0/9 panel** có nút hành động chính màu xanh Excel `#107c41` (`primaryCtaCount: 0`); các nút chính (`Áp dụng biểu đồ`, `Tạo Pivot`, `Tạo bảng`, `Thêm quy tắc`, `Lưu ghi chú`) đều là nút xám phẳng `.op-text-btn`, lẫn lộn với hàng chục nút phụ (`31` nút ở Format, `34` nút ở Data).
   - Các form control dùng `<select>` hệ điều hành cồng kềnh, `<input type="color">` hình chữ nhật thô và `<input type="checkbox">` mặc định, lệch hẳn với combo/pill mảnh và bảng màu Fluent của Ribbon.
2. **Nút xóa trong Panel Bình luận hiển thị sai thành `"Xóa trang tính"`**:
   - Trong [`panel-comments-1440.png`](../08_testing/evidence/excel-qa-ui/panel-comments-1440.png), ngay bên cạnh `Lưu ghi chú` là nút **`Xóa trang tính`**! Người dùng muốn xóa ghi chú ô lại tưởng nút đó xóa cả sheet.
3. **Select cỡ chữ trong Panel `Định dạng ô` hiển thị sai thành `8`**:
   - Trên ô `A1` của `sample.xlsx`, Ribbon hiển thị `Calibri` và `11`, nhưng trong [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png) ngay bên cạnh, dropdown cỡ chữ lại hiển thị **`8`** (mục đầu tiên của `excelFontSizes`).
4. **Panel Biểu đồ thiếu trạng thái Active và lỗi màu cứng ở Dark Mode**:
   - Các nút chọn loại biểu đồ (`Cột`, `Thanh`, `Đường`, `Tròn`) không có trạng thái active (`chartActiveIndicator: false`), không rõ loại nào đang được chọn.
   - Trong Dark Mode ([`panel-chart-dark-1440.png`](../08_testing/evidence/excel-qa-ui/panel-chart-dark-1440.png)), SVG biểu đồ hardcode `stroke="#9ca3af"`, `fill="#6b7280"` (nhãn trục) và `fill="#374151"` (chú giải & tiêu đề trục) lên nền tối `#212121`, làm chữ chú giải tối màu chìm vào nền.

## 2. Các bước tái hiện

1. Mở `sample.xlsx` (`1440×900`), mở lần lượt 9 panel từ Ribbon/Status Bar và đối chiếu với Ribbon Fluent 2 + [`panel-info-drawer-1440.png`](../08_testing/evidence/excel-qa-ui/panel-info-drawer-1440.png).
2. Bấm nút `Bình luận` trên tabstrip: quan sát nút cạnh `Lưu ghi chú` ghi nhãn `Xóa trang tính`.
3. Bấm `Định dạng` trên tab `Trang chủ` khi đang chọn `A1`: quan sát dropdown cỡ chữ bên phải hiện `8` thay vì `11`.
4. Chuyển Dark Mode (`Đổi nền`), mở `Chèn ▸ Biểu đồ`: quan sát 4 nút loại biểu đồ không highlight loại đang dùng và nhãn SVG chú giải tối màu khó đọc.

## 3. Kết quả mong đợi

- Cả 9 panel Excel dùng chung khung Fluent 2 drawer (sticky `.op-info-head`, icon đóng `✕`, CTA chính `#107c41`, control/select/color swatch/toggle đồng bộ token `--op-word-*`, Dark Mode tự thích ứng).
- Nút xóa ghi chú ô dùng đúng key `"office.comments.delete"` / `"office.action.delete"` (`Xóa bình luận` / `Xóa`).
- Dropdown cỡ chữ đồng bộ đúng giá trị số/chuỗi (`11`) theo ô đang chọn.
- Nút loại biểu đồ highlight `op-rb-active` / `aria-pressed="true"`; SVG biểu đồ dùng `var(--op-word-text)` / `var(--op-word-muted)` / `var(--op-word-border)` cho trục và nhãn.

## 4. Nguyên nhân gốc

- `office-webapp.component.html:2925..3437`: cả 9 panel dùng cấu trúc cũ `.op-chart-panel` / `.op-pivot-panel` / `.op-chart-head` + `.op-text-btn`.
- `office-webapp.component.html:3409`: nút `(click)="deleteExcelComment()"` binding sai key `'office.excel.sheet.delete' | translate` (thay vì `'office.action.delete'` hay `'office.comments.delete'`).
- `office-webapp.component.html:3133-3135`: `<select [value]="selectedExcelStyle().sizePt ?? 11">` thiết lập `.value` trước hoặc sai kiểu so với các `<option [value]="size">` sinh bởi `@for`, khiến browser rơi về option đầu tiên (`8`).
- `office-webapp.component.html:2929-2932` & `:2960-2983`: 4 nút `setChartType(...)` thiếu `[class.op-rb-active]="chartType() === ..."` và SVG hardcode `#9ca3af` / `#6b7280` / `#374151`.

## 5. Acceptance Criteria

- [x] `9/9` Excel side panel chuyển sang Fluent header sticky (`.op-info-head`), nút đóng icon `✕` (`closeIsIconBtn: true`), nút hành động chính dùng `#107c41`, control nhất quán Light/Dark mode.
- [x] Panel Bình luận hiển thị đúng `"Xóa bình luận"` (hoặc `"Xóa"`), không còn `"Xóa trang tính"`.
- [x] Panel Định dạng ô đồng bộ đúng cỡ chữ ô đang chọn (`11` cho `A1` mặc định).
- [x] Panel Biểu đồ highlight loại chart đang chọn và nhãn/trục SVG đạt tương phản >= `4.5:1` trên cả Light & Dark mode.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Regression**: `excel-ui-audit.json` ghi 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`; ảnh baseline `visual-excel/baseline` khớp 0.00%.
