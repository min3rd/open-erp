# [BUG-364] Dòng kiểm kê hiển thị UUID SKU thay vì mã

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-364 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-11, AC-19 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-06 bước 04, TR 3.0 DEF-RW-09.
- Hiện tượng: Drawer blind-count hiển thị UUID `sku_id`; QA/người dùng không nhận diện được hàng cần đếm.

## 2. Cách sửa đã triển khai

- `StocktakeLineDto` bổ sung `sku_code`; `StocktakeService.lines` tra cứu SKU theo tenant theo trang, vẫn giữ invariant blind (không trả `system_qty`/`variance` khi COUNTING); UI đã đọc `sku_code`.

## 3. Điều kiện Done

- _drawer kiểm kê_ hiển thị `SP-...`, không lộ số hệ thống trước khi review.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
