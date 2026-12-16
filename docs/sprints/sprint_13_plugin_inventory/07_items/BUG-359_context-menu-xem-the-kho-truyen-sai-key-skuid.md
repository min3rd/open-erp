# [BUG-359] Context menu Xem thẻ kho truyền sai key `skuId`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-359 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **Medium** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-15, AC-18 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-08 bước 06 (desktop+mobile), TR 3.0 DEF-RW-04.
- Hiện tượng: `view_card` điều hướng `/stock-card?skuId=...` trong khi màn thẻ kho lọc `sku_id`; bảng rỗng dù context menu đúng dòng tồn kho.

## 2. Cách sửa đã triển khai

- `onRowAction` đổi queryParams sang `sku_id` (giữ route plugin).

## 3. Điều kiện Done

- Mở thẻ kho từ context menu có filter `sku_id` đúng dòng, bảng có dữ liệu thật.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
