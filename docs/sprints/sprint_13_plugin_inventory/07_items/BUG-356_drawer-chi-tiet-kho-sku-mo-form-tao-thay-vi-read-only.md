# [BUG-356] Drawer chi tiết kho/SKU mở form tạo thay vì read-only

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-356 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-03, AC-18, AC-19 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-01 bước 11/14 (desktop+mobile), TR 3.0 DEF-RW-01.
- Hiện tượng: Khi mở `?drawer=warehouse|sku&id=...` từ `Xem chi tiết`/`Sửa`, drawer render form tạo (có input + nút Lưu) thay vì detail-form只读; F5/Back/Forward khôi phục sai chế độ.

## 2. Cách sửa đã triển khai

- `inventory-list-screen.component.ts/html`: thêm `detailRecordMode` (có `?id=`), render `<screen>-detail-form` read-only, ẩn nút Lưu; QA script FL-01 bước 11/14 cập nhật kỳ vọng detail.

## 3. Điều kiện Done

- Drawer chi tiết hiển thị field thật, không có input/form tạo, F5/Back/Forward giữ read-only.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
