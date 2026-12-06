# BUG-288: Plugin container không ghi được blob xuất tài liệu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-288` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | Deployment / Storage |
| **Mức độ** | `High` — render/email/batch trả 500 trên container mới |
| **Trạng thái** | `Resolved` — sửa và retest `2026-12-06` |
| **Owner** | Developer Agent |
| **Phát hiện** | QA live TR-S16-001 3.0 |
| **Bằng chứng** | `DOCTPL_STORAGE_FAILED`; container `/app` thuộc root, không có `data/` |

## 1. Hiện tượng

Trên container `open-erp/document-template:1.0.0` mới:

- `POST /outputs/render` → `500 DOCTPL_STORAGE_FAILED` (`Cannot write document blob`).
- `POST /emails/send` và `POST /batch-jobs` cũng lỗi do không tạo được blob.

Kiểm tra container:

```text
/app            root:root 0755
data/           không tồn tại
user            openerp (uid 100)
```

`DOCTPL_STORAGE_DIR` mặc định là `data/document-template-files` (tương đối theo `/app`), nên `Files.createDirectories()` không có quyền ghi.

## 2. Bản sửa

- `deploy/Dockerfile`: tạo `/app/data/document-template-files`, chown `openerp:openerp`, đặt `DOCTPL_STORAGE_DIR` tuyệt đối.
- Môi trường QA hiện tại: tạo thư mục và chown trong container đang chạy để retest ngay.

## 3. Kiểm chứng

| Thao tác | Trước sửa | Sau sửa |
| :--- | :--- | :--- |
| Render PDF PRINT | `500 DOCTPL_STORAGE_FAILED` | `201 DOCTPL_OUTPUT_RENDERED` |
| Gửi email | `500` | `201 DOCTPL_EMAIL_QUEUED`, `SENT` |
| Batch MERGED_PDF | `500` | `201 DOCTPL_BATCH_COMPLETED`, `COMPLETED` |

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Phát hiện, sửa Dockerfile/runtime, retest | QA live + Developer |
