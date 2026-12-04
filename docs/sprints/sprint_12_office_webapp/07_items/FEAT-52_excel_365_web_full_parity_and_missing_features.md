# FEAT-52: Hoàn thiện toàn diện tính năng & giao diện Excel Web đạt chuẩn M365 Web (theo `TASK-475` & `AUDIT-S12-001`)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-52` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Feature (Umbrella Excel 365 Web Completion) |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md), [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), [TR-S12-010](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), [BUG-261](./BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md)–[BUG-275](./BUG-275_excel_popovers_formula_hint_single_line_labels_and_page_view_defects.md) |
| **Owner** | Developer Agent / Architect |

## 1. Mục tiêu

Đóng toàn bộ khoảng cách chức năng và UX còn thiếu của **Excel Web** đối chiếu trực tiếp với đặc tả [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F01`–`F62`) và danh mục lệnh client [AUDIT-S12-001](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) (`X-A01`–`X-A35`, loại trừ 5 nhóm `SERVICE` cần đám mây Microsoft: `X-A16`, `X-A18`, `X-A23`, `X-A30`, `X-A32`), dựa trên kết quả kiểm toán thực tế [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

## 2. Danh sách Task con

| ID | Ưu tiên | Phạm vi chính | Mã `TASK-475` / `AUDIT` |
| :--- | :---: | :--- | :--- |
| [`TASK-539`](./TASK-539_excel_ribbon_overflow_function_library_find_replace_and_paste_special.md) | `High` | Ribbon Overflow `...`, Single-Line thu gọn, 6 dropdown Function Library, Find & Replace, Go To Special, Paste Special & Fill Series | `X-A01`, `X-A06`, `X-A14`, `475-F23`, `475-F60`, `475-F62` |
| [`TASK-540`](./TASK-540_excel_conditional_formatting_five_groups_and_manage_rules.md) | `High` | Conditional Formatting đủ 5 nhóm (`Top/Bottom`, `Icon Sets`, `Duplicate`), Style tùy chỉnh, `Stop If True` & sắp xếp ưu tiên `Manage Rules` | `X-A05`, `475-F32`, `475-F33` |
| [`TASK-541`](./TASK-541_excel_data_validation_three_tabs_autofilter_dropdown_and_data_tools.md) | `High` | Data Validation 3 tab (`Settings/Input/Error`), AutoFilter dropdown từng cột, Sort 1–3 khóa có header, Split Text to Columns, Flash Fill, Remove Duplicates, Group/Subtotal & Workbook Links | `X-A17`, `X-A19`–`A21`, `475-F29`, `F30`, `F34`–`F36`, `F48`, `F49`, `F58` |
| [`TASK-542`](./TASK-542_excel_tables_slicers_full_charts_media_objects_and_hyperlinks_ui.md) | `High` | PivotTable multi-sheet/group/persist, Table multi-sheet/Checkbox/Forms, Slicer, 8 nhóm Chart, Pictures/Shapes/TextBox & Hyperlinks UI | `X-A07`–`A12`, `475-F43`–`F46`, `F53`, `F55` |
| [`TASK-543`](./TASK-543_excel_page_layout_print_setup_and_legacy_xls_reader.md) | `Medium` | Tab Page Layout (`Margins/Orientation/Size/Print Area/Page Breaks/Print Titles/RTL`), Print Pagination & trình đọc `.xls` legacy | `X-A13`, `475-F05`, `475-F40`, `F41`, `F57` |
| [`TASK-544`](./TASK-544_excel_review_proofing_accessibility_threaded_comments_and_granular_protection.md) | `Medium` | Tab Review (Spelling, Accessibility, Performance, Threaded Comments Reply/Resolve, Notes riêng, Protect mật khẩu & quyền chi tiết) | `X-A22`, `X-A25`, `X-A26`, `475-F47`, `F50`, `F59` |
| [`TASK-545`](./TASK-545_excel_view_sheet_views_focus_cell_navigation_immersive_and_draw_ink.md) | `Medium` | Tab View (`Sheet Views`, `New Window`, `Focus Cell`, `Navigation Pane`, `Immersive Reader`, `Full Screen`) & Tab `Draw / Ink` | `X-A27`–`A29`, `X-A31`, `X-A33`, `475-F51`, `F52` |
| [`TASK-546`](./TASK-546_excel_calc_web_worker_10k_perf_and_function_matrix_evidence.md) | `High` | Web Worker `office-calc.worker.ts`, benchmark 10.000 ô `< 300ms`, xuất `task-475-functions.csv` (`2×N` ca) & Visual Regression Gate cho Excel | `X-A34`, `475-F20`–`F25`, `TASK-537` |
| [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md) | `High` | Đồng bộ 9 Panel Excel với Ribbon Fluent 2 (sticky head, icon close, `#107c41` CTA, Dark Mode SVG), tách panel ngữ cảnh, sửa z-index Formula Bar / Drawer, Responsive Tablet `1024×768` / Mobile `390×844` & Status Bar / Popovers | [TR-S12-010](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), `BUG-271`–`BUG-275` |

## 3. Tiêu chí đóng Feature

- Tất cả bug `BUG-261`..`BUG-275` và 9 Task con `TASK-539`..`TASK-547` đạt `Done` sau QA thao tác thật qua CDP + kiểm chứng LibreOffice / Excel round-trip.
- Zero `console.error`, `i18n:check:strict` 100%, và cổng hồi quy thị giác Word (`12/12`) + Excel đều xanh.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
