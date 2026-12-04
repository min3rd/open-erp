# BUG-267: Double-click mép cột để Auto-Fit vô hiệu (`PointerEvent.detail === 0`) và click tiêu đề cột trên sheet trống chỉ chọn 1 ô

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-267` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Thao tác lưới Canvas) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F08`, `475-F13`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `plugins/office-webapp/web/src/app/ui/excel/excel-grid.component.ts:585, 1560-1565` |

## 1. Mô tả lỗi & Tác động

1. **Auto-Fit độ rộng cột bằng double-click mép tiêu đề cột không hoạt động trong Chromium/Edge**: `onColHeaderDown(event: PointerEvent)` dựa vào điều kiện `if (event.detail >= 2)` để gọi `this.autofitColumn(edge)`, trong khi theo chuẩn W3C Pointer Events `PointerEvent.detail` luôn bằng `0` trên `pointerdown`! (Chứng minh tương tự đã từng gặp ở `onPointerDown` trước khi sửa bằng `(dblclick)` trên scroller.) Đồng thời tiêu đề hàng `onRowHeaderDown` cũng thiếu `(dblclick)` auto-fit chiều cao hàng.
2. **Click tiêu đề cột trên sheet mới/trống không chọn cả cột**: `selectColumn(col)` đặt `focusCell.row = Math.max(1, this.sheet?.maxRow ?? 1)`. Khi sheet mới (`maxRow <= 1`), click tiêu đề cột `B` chỉ chọn duy nhất ô `B1` (`Name Box = B1`), khiến người dùng bấm Bold / Number Format / Fill không áp dụng cho cả cột `B` như kỳ vọng Excel.

## 2. Các bước tái hiện

1. Rê chuột tới mép phải tiêu đề cột `A` (con trỏ biến thành `col-resize`) và double-click chuột trái: độ rộng cột `A` không thay đổi (chỉ kích hoạt drag resize 0px).
2. Mở sheet trống (`+`), bấm vào tiêu đề cột `B`: `Name Box` chỉ hiện `B1` thay vì chọn toàn bộ cột `B:B`.

## 3. Nguyên nhân gốc (đã kiểm chứng)

- `excel-grid.component.html:5` chỉ bind `(pointerdown)="onColHeaderDown($event)"`, chưa bind `(dblclick)` -> `excel-grid.component.ts:585` `if (event.detail >= 2)` không bao giờ chạy trên Chromium/Edge.
- `excel-grid.component.ts:1560-1574` (`selectColumn` / `selectRow`) giới hạn vào `sheet.maxRow`/`maxCol` thay vì hỗ trợ chọn cả cột (`colStyles`/vùng đầy đủ `1..MAX_ROWS` hoặc `B:B`).

## 4. Acceptance Criteria

- [x] Double-click mép cột trên `op-xl-colheader` qua `(dblclick)` kích hoạt `autofitColumn(edge)` và khớp độ rộng chuỗi dài nhất (tối đa 400–600px) theo `475-F13`; tương tự cho auto-fit hàng.
- [x] Click tiêu đề cột `B` / hàng `2` trên cả sheet trống lẫn sheet có dữ liệu hiển thị vùng chọn cả cột/hàng và áp dụng format cho cột/hàng đúng chuẩn Excel.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
