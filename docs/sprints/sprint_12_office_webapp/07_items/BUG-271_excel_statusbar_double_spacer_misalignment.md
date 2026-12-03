# BUG-271: Status Bar Excel lặp đôi `<span class="op-status-spacer">` làm đẩy nhãn `"Sẵn sàng"` và cụm thống kê ra giữa thanh trạng thái

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-271` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI / Layout / Alignment) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md), [`FEAT-52`](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-02`, [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md)) |
| **Bằng chứng** | [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png), [`excel-ui-audit.json`](../08_testing/evidence/excel-ui-audit.json) (`statusBarDesktop1440`) |

## 1. Mô tả lỗi & Tác động

Trên màn hình Desktop (`1440×900` & `1280×800`), thanh trạng thái (`.op-statusbar`) của Excel Web xuất hiện một **khoảng trống trắng rộng `434px` ở phía mép trái (`left: 12px → 446px`)**, khiến toàn bộ phần bên trái theo chuẩn Excel M365 gồm nhãn `"Sẵn sàng"` (`left: 454..502px`), nút `"Thống kê Workbook"` (`left: 510..636px`) và cụm thống kê vùng chọn (`Trung bình / Số lượng / Tổng`) bị đẩy trôi ra **chính giữa thanh trạng thái**.

## 2. Các bước tái hiện

1. Mở tệp Excel bất kỳ (`sample.xlsx`) trên viewport `1440×900`.
2. Quan sát thanh `.op-statusbar` ở đáy cửa sổ (hình minh họa [`panel-format-1440.png`](../08_testing/evidence/excel-qa-ui/panel-format-1440.png)).
3. Đo DOM qua `document.querySelectorAll('.op-statusbar .op-status-spacer')`: trả về `spacerCount = 2`, với spacer đầu tiên chiếm `width: 434px` (`left: 12, right: 446`) và spacer thứ hai chiếm `width: 434px` (`left: 644, right: 1078`).

## 3. Kết quả mong đợi

- Cụm bên trái thanh trạng thái (`Sẵn sàng`, `Thống kê Workbook`, `Trung bình / Số lượng / Tổng`) neo sát **mép trái** Status Bar (`left ~ 12px`) đúng bố cục Excel 365 Web và đồng bộ với Word/PowerPoint.
- Cụm bên phải (`Chế độ xem`, `Thu phóng`, `Đổi nền`) neo sát mép phải, ở giữa chỉ có đúng **1** `.op-status-spacer`.

## 4. Nguyên nhân gốc

- Tại `plugins/office-webapp/web/src/app/office-webapp.component.html:7056`, một `<span class="op-status-spacer"></span>` được đặt chung trước các nhánh `@if (app() === 'word')` và `@else if (app() === 'excel')` (phục vụ cho Word đẩy cụm phải sang phải khi Word đặt item trái ở dòng 7026–7054).
- Sang nhánh `@else if (app() === 'excel')` (dòng 7087–7107), nhóm trạng thái bên trái của Excel (`op-status-hint`, `op-excel-stats-btn`, `op-excel-aggregates`) được render **sau** spacer dòng 7056, rồi mới đặt thêm một `<span class="op-status-spacer"></span>` thứ hai ở dòng 7107. Vì `.op-status-spacer { flex: 1; }` (`styles.css:1894`), cả hai spacer chia đôi khoảng trống hai bên làm phần thông tin bên trái của Excel bị căn giữa thanh trạng thái.

## 5. Acceptance Criteria

- [x] Chỉ giữ duy nhất **1** `.op-status-spacer` giữa cụm thông tin bên trái và cụm View/Zoom bên phải trong chế độ Excel (`spacerCount === 1`).
- [x] Trên Desktop `1440×900`, `.op-status-hint` (`"Sẵn sàng"`) có `left <= 24px`, sát mép trái Status Bar; kiểm chứng lại qua `qa-excel-ui-layout-audit.mjs` trên cả Word, Excel, PPT.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Regression**: `excel-ui-audit.json` ghi 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`; ảnh baseline `visual-excel/baseline` khớp 0.00%.
