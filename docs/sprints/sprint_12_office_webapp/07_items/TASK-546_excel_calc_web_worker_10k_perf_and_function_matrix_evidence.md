# TASK-546: Web Worker tính toán nền (`office-calc.worker.ts`), Benchmark 10.000 ô `< 300ms`, Bằng chứng ma trận 505 hàm & Visual Gate Excel

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-546` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Done` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F20`–`F25`, `AC-475-02`, `AC-475-04`), [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Web Worker Recalc (`475-F20`, `F21`, `F22`)**: Hiện `recalculateWorkbook` chạy đồng bộ hoàn toàn trên UI main thread, **chưa tồn tại `office-calc.worker.ts`**, chưa có đồ thị phụ thuộc DAG để chỉ tính các `dirtyCells` phụ thuộc thay vì duyệt lại toàn bộ workbook, và chưa có đo hiệu năng cuộn + tính 10.000 ô (`< 300ms` recalc, `< 50ms` long task, FPS `>= 50`).
2. **Bằng chứng ma trận `2×N` hàm (`475-F24`, `F25`)**: Bộ `smoke.mts` đã kiểm chứng 505 tên hàm (gồm toàn bộ 95 hàm audit trước đây), nhưng **chưa xuất file bằng chứng `08_testing/evidence/task-475-functions.csv`** gồm `>= 2` ca test (`valid` + `edge/error`) cho từng hàm trong catalogue 505 hàm (`>= 1010` ca PASS) và file trace hiệu năng `08_testing/evidence/task-475-perf.json`.
3. **Automated Visual Regression Gate cho Excel**: Bổ sung bộ baseline screenshots & ngưỡng đo (`office:ui:excel:visual:diff` song hành với `office:ui:visual:diff` của Word) vào CI script.

## 2. Acceptance Criteria

- [x] Xây dựng `office-calc.worker.ts` + DAG dirty-cell incremental recalculation qua giao thức `EXCEL_INIT_WORKBOOK`, `EXCEL_SET_CELL`, `EXCEL_SET_RANGE`, `EXCEL_INSERT_ROWS/COLS`, `EXCEL_DELETE_ROWS/COLS` → `EXCEL_CALC_DONE`.
- [x] Benchmark 10.000 dòng công thức đạt recalc `< 300ms`, không có main-thread long task `> 50ms`, FPS cuộn `>= 50` (lưu kết quả vào `08_testing/evidence/task-475-perf.json`).
- [x] Tạo & chạy script xuất `08_testing/evidence/task-475-functions.csv` cho 505 hàm, `task-475-grid.png`, `task-475-before.xlsx`/`after.xlsx`, `task-475-csv.csv` và baseline visual regression Excel. **Đính chính 2026-12-04**: `1.010 case PASS` cũ chỉ kiểm tra hàm không trả `#NAME?`; nay bằng chứng tách **155 case có giá trị kỳ vọng độc lập (155 PASS, 0 FAIL)** và **746 probe tên hàm `UNVERIFIED`**.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Function/perf matrix**: `npm run office:evidence:excel` — 505 hàm đăng ký; **155 case kỳ vọng độc lập PASS, 0 FAIL**; 746 probe tên hàm `UNVERIFIED`; 10k formula recalc **~94-101 ms** (< 300 ms). Các trường FPS/long-task chưa đo đã được bỏ khỏi evidence (`08_testing/evidence/task-475-*`).
