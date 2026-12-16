# [BUG-362] Màn Báo cáo tự gọi XNT thiếu from/to gây HTTP 400

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-362 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-20, AC-18 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-09 bước 01, FL-11 màn reports, TR 3.0 DEF-RW-07.
- Hiện tượng: Mở màn Báo cáo gọi `/reports/xnt` khi chưa có khoảng thời gian → 400 + toast lỗi + 2 console.error/mỗi lần tải.

## 2. Cách sửa đã triển khai

- `InventoryListScreenComponent.load()` validate `from`/`to` trên UI (report xnt), hiển thị i18n `inventory.error.INV_VALIDATION_REQUIRED`, không gọi API khi thiếu; aging không yêu cầu dates.

## 3. Điều kiện Done

- Mở màn Báo cáo không phát request 400, 0 console.error do tự gọi API; người dùng nhập đủ khoảng thời gian thì bảng XNT có dữ liệu.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
