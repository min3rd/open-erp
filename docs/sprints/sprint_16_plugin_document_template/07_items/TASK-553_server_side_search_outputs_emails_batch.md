# TASK-553: Bổ sung tìm kiếm `q` phía server cho Outputs / Emails / Batch

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-553` |
| **Sprint** | Backlog sau Sprint 16 (theo dõi tại Sprint 16) |
| **Loại** | API contract / Search |
| **Mức độ** | `Medium` — UI hiện lọc client-side trên trang hiện tại; dữ liệu nhiều trang có thể bỏ sót kết quả |
| **Trạng thái** | `Backlog` |
| **Owner** | Architect thiết kế API; Developer triển khai khi mở sprint đích |
| **Nguồn** | `TASK-551` handoff 2026-12-06; `DES-UI-S16-001` 0.5 §2.2; `DES-API-S16-001` 0.4 |
| **Đích** | Sprint 17 hoặc sprint hardening API |

## 1. Hiện tượng

`TASK-551` đã đồng bộ `q` lên URL và lọc client-side trên trang hiện tại cho 3 màn hình vận hành. Tuy nhiên backend `listOutputs`, `listEmails`, `listBatches` chưa nhận tham số `q`, nên:

- Không tìm được bản ghi ở trang khác.
- `total_items` không phản ánh kết quả tìm kiếm.
- Người dùng có thể hiểu nhầm là không có dữ liệu.

## 2. Kỳ vọng

- API danh sách nhận `q`, lọc theo mã chứng từ/mẫu/người nhận/tiêu đề tùy màn hình, kết hợp filter hiện có.
- Phân trang/tổng số theo kết quả tìm kiếm; tenant isolation giữ nguyên.
- UI gửi `q`, reset `page=0`, F5/Back/Forward giữ query.
- Có test backend trên PostgreSQL thật và QA live.

## 3. Phạm vi

- `DES-API-S16-001` bổ sung contract `q` (Architect).
- Backend `DocumentTemplateResource`/service/query cho 3 endpoint danh sách.
- UI `output-history`, `mail-log`, `batch-jobs` bỏ lọc client-side, dùng server `q`.
- TR/QA cập nhật khi triển khai.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo backlog từ giới hạn handoff `TASK-551`; không đổi API trong Sprint 16 | PM |
