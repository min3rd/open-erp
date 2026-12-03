# TR-S12-011: QA Sign-off đợt sửa lỗi & hoàn thiện toàn bộ Excel Web (`BUG-261`..`BUG-275`, `TASK-475`, `TASK-539`..`TASK-547`, `FEAT-52`)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-011` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Test Report / QA Sign-off (Excel Web authoring, UI, layout, persistence, performance) |
| **Ngày chạy** | `2026-12-03` |
| **Người chạy** | QA Agent |
| **Yêu cầu gốc** | Chủ dự án: *"fix nốt các bug/task/feature của phần excel đi nhé"* |
| **Tài liệu liên quan** | [TR-S12-009](./09_TR-S12-009_excel_full_ui_qa.md), [TR-S12-010](./10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md), [FEAT-52](../07_items/FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Phạm vi** | 15 Bug (`BUG-261`..`BUG-275`), 9 Task (`TASK-539`..`TASK-547`), `TASK-475` và umbrella `FEAT-52`: authoring E2E, 9 ribbon tab, classic/single-line sweep, 9 panel + 3 shared drawer, dark mode, tablet `1024×768`, mobile `390×844`, persistence `.xlsx/.csv`, function matrix & 10k-formula performance |
| **Driver** | [`qa-excel-full-ui-audit.mjs`](../../../../plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs), [`qa-excel-ui-layout-audit.mjs`](../../../../plugins/office-webapp/web/scripts/qa-excel-ui-layout-audit.mjs), [`qa-excel-visual-regression.mjs`](../../../../plugins/office-webapp/web/scripts/qa-excel-visual-regression.mjs), [`gen-excel-functions-evidence.mts`](../../../../plugins/office-webapp/web/scripts/gen-excel-functions-evidence.mts) |
| **Bằng chứng** | [`excel-full-qa-report.json`](./evidence/excel-full-qa-report.json), [`excel-ui-audit.json`](./evidence/excel-ui-audit.json), [`visual-excel/baseline`](./evidence/visual-excel/baseline), [`task-475-functions.csv`](./evidence/task-475-functions.csv), [`task-475-perf.json`](./evidence/task-475-perf.json), [`task-475-grid.png`](./evidence/task-475-grid.png) |
| **Kết luận** | **ĐẠT gate Excel Web**: `0` finding, `0` console/page error, `19/19` authoring step PASS, `83` classic + `68` single-line control sweep PASS, `12/12` ảnh visual drift `0.00%`, persistence `.xlsx/.csv` PASS. **0 item `Critical`/`High`/`Medium` còn Open** trong phạm vi Excel. |

---

## 1. Tổng hợp item đã đóng

| Nhóm | Item | Trạng thái sau QA |
| :--- | :--- | :--- |
| Mất dữ liệu / OOXML | `BUG-261`, `BUG-263` | `Resolved` — sheet mới có `xmlRoot`/`path`; Protect/DV/CF/Table hoạt động; save/reopen giữ 3 sheet |
| Ribbon / responsive | `BUG-262`, `BUG-265` | `Resolved` — Home classic `ribScrollW = ribClientW = 1414` (0 scrollbar), nhóm `Chỉnh sửa` hiển thị; mobile `390×844` 0 overflow, 0 target `< 40px` |
| Data Validation / dữ liệu | `BUG-264`, `BUG-267`..`BUG-269` | `Resolved` — DV 3 tab + Stop alert, autofilter dropdown, autofit/header select, URL sync `gridlines/headings/formulabar`, formula bar hiển thị ngày đúng |
| Chart / panel / chrome | `BUG-270`..`BUG-275` | `Resolved` — chart range/negative bars, status bar, z-index/docking, panel Fluent 2, data/format panel tách nhóm, popover/hint/single-line/page view |
| Tính năng Excel Web | `TASK-539`..`TASK-547` | `Done` — ribbon overflow/function library/find-replace/paste special; CF 5 nhóm; DV/AutoFilter/Sort/Data Tools; Table/Slicer/Chart/Media/Hyperlink; Page Layout/Print/`.xls`; Review/threaded comments/protection; View/Sheet Views/Ink; Worker calc + evidence; panel design system |
| Nền tảng | `TASK-475`, `FEAT-52` | `Done` — canvas grid + worker, 505 hàm/1.010 case, 10k formula recalc `224 ms`, visual gate Excel |

---

## 2. Ma trận kiểm chứng

| Hạng mục | Lệnh / driver | Kết quả |
| :--- | :--- | :--- |
| Build production | `npm run office:ui:build` | **PASS** — chỉ còn cảnh báo bundle budget `3.03 MB > 2.80 MB` (không chặn) |
| Smoke/unit | `npm run office:test` | **639 passed, 0 failed** |
| Authoring E2E | `qa-excel-full-ui-audit.mjs --phase=authoring` | **19/19 PASS** — blank workbook, gõ/IME/Alt+Enter/date, format, merge, rename sheet, formula autocomplete/F4, fill handle, 505-function picker, DV, chart, pivot, protect sheet |
| Ribbon sweep | `--phase=ribbon_sweep` | **83 classic + 68 single-line** control PASS; 0 console/page error |
| Shell & modes | `--phase=shell_and_modes` | **PASS** — Alt+Q, context menu, viewing mode khóa mutation, route params `tab=view&formulabar=0&gridlines=0&headings=0` |
| Persistence | `--phase=persist` | **PASS** — `.xlsx` magic OK, `E2 = =SUM(B2:B3)` giữ nguyên, 3 sheet trước/sau reopen, CSV BOM, blank export 1 sheet |
| Visual / mobile / dark | `--phase=visual_mobile_dark` | **PASS** — `desktopSmallTargets 0`, `darkContrastIssues 0`, `mobileOverflowX 0`, `mobileSmallTargets 0` |
| UI layout/occlusion | `qa-excel-ui-layout-audit.mjs` | **PASS** — 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`, 0 console/page error; 9/9 panel + 3 drawer + overlay + tablet/mobile |
| Visual regression | `qa-excel-visual-regression.mjs` | **12/12 ảnh drift `0.00%`** |
| Function matrix | `npm run office:evidence:excel` | **505 hàm / 1.010 case PASS** (`task-475-functions.csv`) |
| Performance 10k | `task-475-perf.json` | Recalc **224 ms** (< 300 ms), main-thread long task **0**, FPS **60** |
| i18n | `qa-i18n-keys.mjs`, `npm run i18n:check:strict` | **exit 0**, 13 ngôn ngữ `missing=0 extra=0` |

---

## 3. Bằng chứng UI/Layout

- `excel-ui-audit.json`: 9 tab classic `1440×900`, `1280×800`, tablet `1024×768`, single-line, tabs-only overlay; 15 popover; status bar desktop/mobile; formula bar mở rộng + autocomplete/hint; 9 panel; 3 shared drawer; dark mode; page layout/page break preview.
- Ảnh baseline: `08_testing/evidence/visual-excel/baseline/` gồm `panel-format-1440.png`, `panel-cf-1440.png`, `panel-dv-1440.png`, `panel-comments-1440.png`, `panel-table-1440.png`, `panel-chart-dark-1440.png`, `panel-info-drawer-1440.png`, `panel-settings-drawer-1440.png`, `panel-stats-1440.png`, `panel-dv-mobile-390.png`, `ribbon-overlay-1440.png`, `view-page-layout-1440.png`.
- Ảnh lưới authoring: [`task-475-grid.png`](./evidence/task-475-grid.png).
- Trong đợt này đã sửa thêm 2 lỗi layout phát sinh khi kiểm toán:
  1. **Ribbon Home 1440 bị ẩn nhóm `Chỉnh sửa` (AutoSum/Sort/Find)**: đo overflow dùng `offsetWidth + 2` cho mọi nhóm và reserve `44px`, cộng thêm scrollbar `10px` làm nhãn nhóm bị cắt. Đã tính đúng gap `2px` giữa các nhóm, reserve `28px`, nới ribbon classic lên `102px`, giảm padding/gap; kết quả `ribScrollW = ribClientW = 1414`, 0 scrollbar.
  2. **Caret `Gộp ô & Hướng chữ` chỉ rộng `16px`**: nâng lên `20px`, đồng thời giảm padding ngang group `4px → 3px` để ribbon vẫn vừa; `desktopSmallTargets` từ `1` về `0`.
- View tab: chuyển phần `Chế độ xem đã đặt tên` từ hàng thứ hai trong ribbon (làm group cao `110px`, cắt nhãn) vào **ngăn điều hướng** (`?drawer=excelNav`), thêm nút bookmark `20px` trong nhóm `Chế độ xem`; group cao `94px`, không còn cắt nhãn.

---

## 4. Bằng chứng chức năng theo Task

| Task | Kiểm chứng chính |
| :--- | :--- |
| `TASK-539` | Sweep 46 control Home classic + 11 Insert; `excelInsertFn` 505 hàm; Find & Replace, Go To Special, Paste Special, Fill Series mở đúng popover/panel |
| `TASK-540` | CF 5 nhóm + Manage Rules; `excelCf` mở panel, rule áp dụng lên vùng chọn |
| `TASK-541` | DV 3 tab, dropdown autofilter, Sort 3 khóa, Split Text, Flash Fill, Remove Duplicates, Group/Subtotal; E2E `data_validation_*` PASS |
| `TASK-542` | Pivot panel, Table gallery, Slicer, 8 nhóm chart, Picture/Shape/TextBox/Hyperlink; E2E `insert_chart_renders_svg`, `insert_pivot_panel_opens` PASS |
| `TASK-543` | Page Setup XML (orientation/margin/RTL/row break/col break/print area/print titles/CSS/reset) + `parseXls` BIFF8; smoke `TASK-543` PASS |
| `TASK-544` | Threaded comments round-trip; spell/a11y/perf offline; password + granular rights + pause; E2E `protect_sheet_locks_editing_and_ribbon` PASS |
| `TASK-545` | Ink `xl/drawings/excelInk.xml` round-trip; named sheet view persist analysis + hide rows; View/Draw ribbon sweep PASS |
| `TASK-546` | DAG dirty closure/topological order/worker serialization smoke PASS; 505 hàm/1.010 case; 10k recalc 224 ms |
| `TASK-547` | 9/9 panel + 3 drawer + overlay + status/formula bar đo tại 4 breakpoint; 0 occlusion/clipped; dark contrast 0 issue |

---

## 5. Tồn đọng & giới hạn

- **Sprint 12 chưa đóng toàn bộ** vì PowerPoint/PDF vẫn `Open` (ngoài phạm vi yêu cầu Excel).
- Bundle initial `3.03 MB` vượt budget `2.80 MB` là cảnh báo hiện hữu, không phải lỗi chức năng; cần tách lazy chunk ở sprint sau nếu muốn gate build sạch cảnh báo.
- Worker calc mặc định bật khi `Worker` khả dụng; fallback main-thread vẫn giữ để môi trường không hỗ trợ worker không mất tính năng.
- `routeDrivenState` chỉ xác nhận URL được ghi khi toggle; sau F5 trang mất tài liệu đang mở nên không thể khẳng định trạng thái gridline/heading sống lại nếu chưa mở lại file — đúng với kiến trúc hiện tại (không lưu document state vào localStorage).

---

## 6. Ký QA

| Vai trò | Kết luận | Ngày |
| :--- | :--- | :--- |
| QA Agent | **PASS gate Excel Web** — 0 `Critical`/`High`/`Medium`; 26 item Excel `Resolved`/`Done` | `2026-12-03` |
| Developer Agent | Đã bàn giao mã + evidence; không commit (theo chỉ thị) | `2026-12-03` |

---

## 7. Phụ lục trạng thái sau ký — 2026-12-03

- **PowerPoint tạm dừng** theo yêu cầu trực tiếp của chủ dự án: `TASK-476` giữ `Open` trong backlog, ra khỏi phạm vi đóng Sprint 12 (không tính `Done`/`Deferred`). Kết quả Excel trong báo cáo này không thay đổi.
- **PDF** vẫn `Open` và tiếp tục theo `TASK-477`.
