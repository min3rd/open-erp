# BUG-295: Ô chọn số dòng/trang trên toolbar không khôi phục từ URL sau F5

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-295` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Route-driven state (page size) |
| **Mức độ** | `Medium` — dữ liệu và footer đúng nhưng control toolbar hiển thị sai, dễ khiến người dùng chọn lại sai cỡ trang |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.1: 4 màn `size=50`/`100` F5 → toolbar = footer = URL |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.0 |
| **Bằng chứng** | Log DOM 4 màn; `pages/template-registry.component.html:56`, `pages/output-history.component.html:29`, `pages/mail-log.component.html:30`, `pages/batch-jobs.component.html:36` |
| **Liên quan** | `BUG-289` (đã đóng phần drawer/filter/page/sort), `DES-UI-S16-001` 0.5 §2.3 |

## 1. Hiện tượng

Trên 4 màn Kho mẫu / Lịch sử xuất / Email / Hàng loạt:

1. Đổi "Số dòng/trang" (toolbar) sang `50` → URL ghi `size=50`, request API dùng `size=50`, footer pagination hiển thị `50`.
2. F5 → URL vẫn `size=50`, dữ liệu vẫn 50 dòng, **footer** vẫn `50`, nhưng **select toolbar** hiển thị `20`.
3. Chọn lại toolbar 100 hoạt động bình thường (cả URL và footer đổi), nên chỉ lỗi ở bước khởi tạo từ URL.

Nguyên nhân: template dùng `[value]="size()"` trên `<select>` mà option render bằng `@for`; khi options được thêm sau khi bind, browser giữ option đầu tiên (`20`) thay vì option khớp.

## 2. Bước tái hiện

1. Mở `/settings/apps/document-template/outputs`.
2. Chọn `#doctpl-outputs-size` = `50`; xác nhận URL `?size=50`, footer `50`.
3. F5; đọc `document.querySelector('#doctpl-outputs-size').value` → `20`, trong khi `location.search` có `size=50`.
4. Lặp lại với `templates`, `emails`, `batch-jobs` → cùng kết quả (`toolbar=20`, footer/URL=50).

## 3. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| Sau F5, mọi control size (toolbar + footer) và dữ liệu cùng phản ánh `size=50` | Toolbar hiển thị `20`, footer/URL/dữ liệu `50` |

## 4. Ảnh hưởng

- Trạng thái điều hướng không đồng bộ 2 chiều ở một control bắt buộc (page size); người dùng mở dropdown thấy sai.
- Có workaround: dùng select ở footer hoặc chọn lại toolbar; không mất dữ liệu.

## 5. Hướng sửa

- Bind select theo `[ngModel]`/`[selected]` trên option, hoặc set `value` sau khi options render; bảo đảm `size()` từ query là nguồn sự thật.
- Áp dụng thống nhất cho 4 màn (không chỉ templates).
- Thêm assertion QA: sau F5, `toolbar.value === footer.value === String(sizeFromUrl)`.

## 6. Kiểm chứng sau sửa

- F5 ở `templates/outputs/emails/batch-jobs` với `size=20/50/100/200` → toolbar = footer = URL.
- QA retest cập nhật TR-S16-001 4.x và đóng bug khi Pass.

## 7. Bàn giao triển khai (Developer 2026-12-06)

- 4 toolbar size (`templates`, `outputs`, `emails`, `batch-jobs`): thêm `[selected]="option === size()"` cho từng `<option>` cạnh `[value]="size()"`, khớp pattern footer `app-pagination` đã dùng. `size()` từ query là nguồn sự thật nên F5 với `?size=50` chọn đúng option 50.
- 3 bảng Settings chỉ dùng `app-pagination` (không có toolbar size) nên không cần sửa; footer đã có `[selected]`.
- Kiểm chứng static: cả 4 file đều có `[selected]`; không đổi API/query. Chưa chạy browser live (QA retest F5 `size=20/50/100/200`).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.0 phát hiện size toolbar stale sau F5; tạo bug `Medium` | QA/QC |
| 0.2 | 2026-12-06 | Developer bind `[selected]` cho 4 select size; `Fixed (dev)` chờ QA retest | Developer |
| 0.3 | 2026-12-06 | QA retest 4.1: templates/outputs/emails/batch-jobs với `?size=50` F5 → toolbar 50 = footer 50 = URL; đổi 100 → đồng bộ; outputs reload giữ 100. Đóng bug | QA/QC |
