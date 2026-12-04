# BUG-265: Mobile `390×844` — 5 vùng chạm quan trọng chỉ cao `22–24px` (`< 40px`), cắt giữa chữ tab (`Dữ`) và cắt nửa ô `Calibri`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-265` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Mobile Touch / Responsive UI) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-532`, `AGENTS.md` |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | [`excel-qa-mobile-390.png`](../08_testing/evidence/excel-qa/excel-qa-mobile-390.png), `excel-full-qa-report.json` (`visualAudit.surfaces[mobile-390]`) |

## 1. Mô tả lỗi & Tác động

Qua đo Layer A và duyệt ảnh chụp chế độ Mobile Emulation `390×844` với cảm ứng (`hasTouch: true`):
1. **Vi phạm ngưỡng chạm `>= 40px` trên 5 control thao tác nhiều nhất**:
   - Ô chọn `Phông chữ ô` (`.op-rb-fontname`): `168×22px`
   - Ô `Cỡ chữ ô` (`.op-rb-size`): `32×22px`
   - Ô `Định dạng số` (`.op-rb-select`): `96×22px`
   - `Hộp tên` (`.op-name-box`): `84×24px`
   - `Ô nhập thanh công thức` (`.op-formula-input`): `107×24px`
2. **Cắt giữa từ trên thanh Tab & cắt đôi combobox trên Ribbon**:
   - Ở `excel-qa-mobile-390.png`, nhãn tab `Dữ liệu` bị cắt còn `Dữ` ngay mép phải thanh tab, thiếu dấu hiệu/affordance cuộn rõ ràng.
   - Trên ribbon `Trang chủ`, ô chọn font `Calibri` bị cắt dọc một nửa ngay sát mép phải, toàn bộ cụm B/I/U/Căn chỉnh/Số bị khuất hẳn không biết để cuộn tới.

## 2. Các bước tái hiện

1. Bật Mobile Emulation `390×844`, `hasTouch: true`.
2. Mở `sample.xlsx` ở giao diện Mobile Excel.
3. Quan sát thanh tab, thanh ribbon và Formula Bar (`excel-qa-mobile-390.png`), đồng thời đo bounding box các thẻ `input`/`button`.

## 3. Kết quả mong đợi

- Tất cả control tương tác hiển thị trên Mobile (`.op-name-box`, `.op-formula-input`, `.op-rb-select`, nút ribbon/tab/sheet) phải có **hit target >= 40×40px** (theo quy tắc `AGENTS.md` Dual-Mode Testing).
- Thanh tab & ribbon mobile hỗ trợ cuộn ngang mượt kèm chevron/nút overflow `...` và scroll hint, không cắt cụt combobox nửa chừng.

## 4. Acceptance Criteria

- [x] Ở viewport `390×844` (cả light & dark): `overflowX = 0`, **0 control** có `width < 40` hoặc `height < 40`.
- [x] Tab `Chèn`, `Dữ liệu`, `Công thức` không bị cắt giữa từ mà có cuộn/overflow `...` rõ ràng; Formula Bar & Name Box cao `>= 40px` dễ chạm bằng ngón tay.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
