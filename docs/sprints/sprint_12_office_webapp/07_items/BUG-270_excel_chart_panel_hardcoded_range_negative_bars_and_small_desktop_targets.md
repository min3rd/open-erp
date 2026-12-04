# BUG-270: Chart panel hardcode `A2:A4`/`B2:B4`, cột âm thiếu trục `0`; nút mũi tên ribbon `20×10px` và nhãn Single-Line Help bị cắt

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-270` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI / Visual Polish & Chart Usability) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F46`), `TASK-542` |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | [`excel-qa-chart-panel.png`](../08_testing/evidence/excel-qa/excel-qa-chart-panel.png), [`excel-qa-desktop-1440.png`](../08_testing/evidence/excel-qa/excel-qa-desktop-1440.png), `excel-full-qa-report.json` (`visualAudit`) |

## 1. Mô tả lỗi & Tác động

1. **Panel Biểu đồ (`toggleChart()`)**: Khi người dùng chọn vùng `A1:B4` rồi bấm `Chèn ▸ Biểu đồ`, panel luôn khởi tạo bằng chuỗi cứng `categories = 'A2:A4'`, `series = 'B2:B4'` với tên mặc định `'Doanh thu'` thay vì suy từ vùng đang chọn (`A1:B4`); biểu đồ cột khi gặp giá trị âm (`-105`) không vẽ đường trục `0` giữa đồ thị (thanh âm rủ từ phía trên xuống lơ lửng); nút `Đóng` đặt cùng dải nút chọn loại (`Cột | Thanh | Đường | Tròn | Đóng`) dễ bấm nhầm.
2. **4 vùng chạm nhỏ trên Desktop (`< 20px`)**: Các nút mũi tên combobox (`Phông chữ ô`, `Cỡ chữ ô`, `Định dạng số` dùng class `.op-rb-combo-btn`) có kích thước `20×10px` và thanh kéo zoom `.op-status-zoom` cao `16px`.
3. **Single-Line tab Trợ giúp**: Trong ảnh quét Single-Line tab `Trợ giúp`, nhãn nút `Thông tin...` và `Thống kê ...` bị cắt chữ bằng ellipsis dù chiều rộng thanh ribbon còn dư chỗ.

## 2. Acceptance Criteria

- [x] Mở `Chèn ▸ Biểu đồ` khi đang chọn một bảng/vùng bất kỳ tự suy luận series/categories từ vùng chọn; vẽ đúng baseline trục `0` với số âm; tách nút `Đóng` ra góc phải chuẩn `.op-chart-head` như các panel khác.
- [x] Nâng chiều cao vùng nhấn `.op-rb-combo-btn` lên `>= 20px` và bỏ giới hạn chiều rộng cứng khiến nút ở Single-Line tab Trợ giúp bị cắt chữ `...`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
