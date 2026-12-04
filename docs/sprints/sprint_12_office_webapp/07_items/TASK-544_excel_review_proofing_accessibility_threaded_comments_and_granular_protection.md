# TASK-544: Tab Review — Spelling, Accessibility, Performance, Threaded Comments (Reply/Resolve), Notes & Protect mật khẩu/quyền chi tiết

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-544` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [BUG-263](./BUG-263_excel_sheet_tab_ctx_unguarded_in_viewing_and_sheet_protect_fails_new_sheets.md), [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F47`, `475-F50`, `475-F59`) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Comments & Notes (`X-A22`, `475-F47`)**: Hiện chỉ có Notes phẳng trên một chuỗi text cho mỗi ô; thiếu tách biệt **Notes** (chỉ định dạng ghi chú vàng truyền thống) vs **Threaded Comments** (`threadedComments/*.xml`: New/Reply/Resolve/Reopen/Delete, Prev/Next Comment, Show/Hide all comments).
2. **Kiểm tra Review (`X-A25`, `475-F59`)**: Tab `Xem lại` mới có Comments & Workbook Statistics; thiếu **Spelling** (tận dụng bộ từ điển/kiểm lỗi tiếng Việt + tiếng Anh ở client), **Check Accessibility** (tìm merged cell khó đọc, thiếu tên sheet/mô tả biểu đồ, tương phản thấp -> nhảy tới ô), **Check Performance** (phát hiện formatting dư thừa ngoài vùng dữ liệu / tối ưu ô trống).
3. **Bảo vệ chi tiết (`X-A26`, `475-F50`)**: Nâng cấp nút `Bảo vệ sheet` / `Bảo vệ workbook` thành drawer cho phép nhập **mật khẩu tùy chọn** (hash OOXML chuẩn SHA-512/legacy), chọn danh sách quyền chi tiết được phép khi khóa sheet (`Format cells`, `Insert rows`, `Sort`, `Use AutoFilter`), `Pause Protection`, và hỗ trợ thuộc tính ô `Locked`/`Hidden` trong `Format Cells`.

## 2. Acceptance Criteria

- [x] Threaded Comments hỗ trợ Reply/Resolve/Reopen/Prev/Next và lưu đúng vào `xl/threadedComments/` bên cạnh Notes (`xl/comments*.xml`).
- [x] Spelling, Accessibility, Performance panel chạy offline ở client, click từng mục nhảy đúng tới ô/biểu đồ mục tiêu.
- [x] Protect Sheet hỗ trợ mật khẩu, chọn quyền (vd: cho phép AutoFilter/Sort nhưng khóa sửa ô), `Pause Protection`, và khóa chính xác các ô có cờ `locked`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Review/protection**: threaded comments round-trip, spell/accessibility/performance scan, password + granular `Locked`/`Hidden` protection được kiểm bằng smoke và E2E `protect_sheet_locks_editing_and_ribbon`.
