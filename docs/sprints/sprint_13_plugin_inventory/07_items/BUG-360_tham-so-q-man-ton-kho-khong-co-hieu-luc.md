# [BUG-360] Tham số `q` màn Tồn kho không có hiệu lực

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-360 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-04, AC-18 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-02 bước 06; api-check, TR 3.0 DEF-RW-05.
- Hiện tượng: URL đổi `q=SP-001` nhưng backend `/stock-balances` bỏ qua tham số, bảng không lọc.

## 2. Cách sửa đã triển khai

- `InventoryStockResource.balances` nhận `@QueryParam("q")`; `ReportService.balances` lọc theo sku_code/tên SKU/lot_no/mã+tên kho **trước** phân trang; api-check đổi assertion từ "giới hạn" sang kiểm lọc có hiệu lực.

## 3. Điều kiện Done

- `q` lọc đúng, `total_items` khớp số dòng sau lọc (API: 6 → 2), UI bảng còn đúng SKU.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
