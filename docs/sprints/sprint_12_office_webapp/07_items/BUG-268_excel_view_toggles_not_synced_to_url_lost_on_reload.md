# BUG-268: Các tùy chọn hiển thị ở tab View (`Đường lưới`, `Tiêu đề`, `Thanh công thức`, `Chế độ xem`) không đồng bộ URL và mất khi F5

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-268` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Route-Driven State / `AGENTS.md` #31) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F15`), `AGENTS.md` |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`shellAndModes.routeDrivenState`: `urlAfterToggle = "?embedded=1&tab=view"`) |

## 1. Mô tả lỗi & Tác động

- Khi người dùng bật/tắt `Thanh công thức` (`excelShowFormulaBar`), `Đường lưới` (`excelShowGridLines`), `Tiêu đề cột/hàng` (`excelShowHeadings`) hoặc chuyển giữa `Bình thường` / `Bố cục trang` / `Xem trước ngắt trang` (`excelViewMode`), state chỉ được giữ cục bộ trong Angular `signal()`, hoàn toàn **không đồng bộ lên URL query params** (`?gridlines=0`, `?headings=0`, `?formulabar=0`, `?view=...`), trái với quy chuẩn `Route-Driven State` của `AGENTS.md` (#31) và yêu cầu `475-F15`.
- Sau khi F5 / tải lại trang, mọi thiết lập View này bị đặt lại mặc định.

## 2. Các bước tái hiện

1. Mở `sample.xlsx`, chuyển sang tab `Xem`.
2. Lần lượt tắt `Thanh công thức`, `Đường lưới`, `Tiêu đề cột/hàng`.
3. Kiểm tra `location.search`: chỉ có `?embedded=1&tab=view`, không chứa `gridlines=0` / `headings=0` / `formulabar=0`.
4. Reload lại trang: cả 3 tùy chọn quay lại trạng thái bật mặc định.

## 3. Acceptance Criteria

- [x] Các trạng thái `excelShowGridLines`, `excelShowHeadings`, `excelShowFormulaBar`, `excelViewMode` đồng bộ hai chiều với URL query params (`?gridlines=0`, `?headings=0`, `?formulabar=0`, `?view=pageLayout|pageBreakPreview`), khôi phục nguyên vẹn sau F5 / Back / Forward.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
