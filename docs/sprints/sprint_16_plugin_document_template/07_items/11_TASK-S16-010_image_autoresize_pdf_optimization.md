# [TASK-S16-010] Image auto-resize theo DPI và tối ưu PDF lớn

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-010 / Task / Sprint 16 |
| Trạng thái | **Backlog — Low** (chuyển tiếp sau PASS LIVE 2026-12-06) |
| Thuộc | FEAT-S16-002 |
| Output | Ảnh `IMAGE_UPLOAD`/`SIGNATURE` tự resize theo DPI; PDF lớn dưới ngưỡng cấu hình |

## Bối cảnh
- QA live xác nhận render PDF Unicode và layout chạy thật; chưa đo dung lượng ảnh lớn trong tài liệu nhiều trang.
- `TASK-S16-008` Medium đang theo dõi fidelity fixture và các mục hardening khác.

## Phạm vi
1. Chuẩn hóa ảnh theo DPI mục tiêu trước khi nhúng PDF; giữ tỉ lệ và không vỡ layout.
2. Đo PDF với ảnh `4000x3000px` và nhiều trang; đặt ngưỡng cảnh báo dung lượng.
3. Bổ sung kiểm chứng vào `TR-S16-001` (không tạo báo cáo QA thứ hai) và User/Developer Guide khi hoàn tất.

## Kiểm chứng dự kiến
- Render PDF có ảnh lớn trên PostgreSQL/Redis thật; so sánh dung lượng và độ phân giải.
- 0 `console.error`; preview/canvas không cắt nội dung.
