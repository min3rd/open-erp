# TASK-546: Web Worker tính toán nền (`office-calc.worker.ts`), Benchmark 10.000 ô `< 300ms`, Bằng chứng ma trận 505 hàm & Visual Gate Excel

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-546` |
| **Thuộc Feature** | [FEAT-52](./FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Open` |
| **Phụ thuộc** | [TASK-475](./TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F20`–`F25`, `AC-475-02`, `AC-475-04`), [TR-S12-009](../08_testing/09_TR-S12-009_excel_full_ui_qa.md) |
| **Owner** | Frontend Developer Agent |

## 1. Mục tiêu & Khoảng trống hiện tại (theo `TR-S12-009`)

1. **Web Worker Recalc (`475-F20`, `F21`, `F22`)**: Hiện `recalculateWorkbook` chạy đồng bộ hoàn toàn trên UI main thread, **chưa tồn tại `office-calc.worker.ts`**, chưa có đồ thị phụ thuộc DAG để chỉ tính các `dirtyCells` phụ thuộc thay vì duyệt lại toàn bộ workbook, và chưa có đo hiệu năng cuộn + tính 10.000 ô (`< 300ms` recalc, `< 50ms` long task, FPS `>= 50`).
2. **Bằng chứng ma trận `2×N` hàm (`475-F24`, `F25`)**: Bộ `smoke.mts` đã kiểm chứng 505 tên hàm (gồm toàn bộ 95 hàm audit trước đây), nhưng **chưa xuất file bằng chứng `08_testing/evidence/task-475-functions.csv`** gồm `>= 2` ca test (`valid` + `edge/error`) cho từng hàm trong catalogue 505 hàm (`>= 1010` ca PASS) và file trace hiệu năng `08_testing/evidence/task-475-perf.json`.
3. **Automated Visual Regression Gate cho Excel**: Bổ sung bộ baseline screenshots & ngưỡng đo (`office:ui:excel:visual:diff` song hành với `office:ui:visual:diff` của Word) vào CI script.

## 2. Acceptance Criteria

- [ ] Xây dựng `office-calc.worker.ts` + DAG dirty-cell incremental recalculation qua giao thức `EXCEL_INIT_WORKBOOK`, `EXCEL_SET_CELL`, `EXCEL_SET_RANGE`, `EXCEL_INSERT_ROWS/COLS`, `EXCEL_DELETE_ROWS/COLS` → `EXCEL_CALC_DONE`.
- [ ] Benchmark 10.000 dòng công thức đạt recalc `< 300ms`, không có main-thread long task `> 50ms`, FPS cuộn `>= 50` (lưu kết quả vào `08_testing/evidence/task-475-perf.json`).
- [ ] Tạo & chạy script xuất `08_testing/evidence/task-475-functions.csv` với đủ `>= 2` ca cho tất cả 505 hàm (`100% PASS`), `task-475-grid.png`, `task-475-before.xlsx`/`after.xlsx`, `task-475-csv.csv` và baseline visual regression Excel.
