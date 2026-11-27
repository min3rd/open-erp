# [ADR-S16-004] Hàng Đợi Gửi Email Đối Tác (`Mail-Merge Outbox`) & Xử Lý Hàng Loạt (`Batch PDF/ZIP`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-004 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) Q8, Q9, Q11, AC-11, AC-12, AC-20; [ANL-S16-001](../02_analysis/01_ANL-S16-001_document_template_workflows.md) EC-05, EC-07 |
| Đọc trước / đọc tiếp | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) / [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |

---

## 1. Bối cảnh

1. **Gửi Email nghiệp vụ (`AC-11`, `EC-07`)**: Nhân viên cần gửi Email kèm file vừa kết xuất (và phụ lục tùy chọn) cho Khách hàng/NCC từ Drawer, đồng thời hệ thống phải tự động gửi sau khi `plugins/workflow` duyệt xong (`APPROVED`). Lỗi SMTP/sai địa chỉ Email (`BOUNCED/FAILED`) tuyệt đối **không được rollback giao dịch chứng từ nguồn**, phải ghi log rõ ràng và cho phép `Resend`.
2. **In gộp & Xuất hàng loạt (`AC-12`, `EC-05`)**:
   - Lô nhỏ (`<= 20` phiếu): xử lý đồng bộ, tải/in ngay.
   - Lô lớn (`21..500` phiếu): đẩy bất đồng bộ qua Kafka để tránh timeout HTTP Gateway (`30s` theo `application.properties`), phát thông báo `in-app-notification` kèm MinIO Signed URL hết hạn sau `24h`.
   - Hỗ trợ **Duplex Blank Page Padding (`EC-05`)**: tự chèn 1 trang trắng vào cuối các chứng từ có số trang lẻ khi ghép thành 1 file PDF duy nhất để in 2 mặt hàng loạt.

---

## 2. Quyết định kiến trúc

### 2.1. Kiến trúc Mail-Merge Outbox & Cấu hình SMTP đa tầng

1. **Cấu hình Kênh gửi (`plg_doctpl_mail_channels`)**:
   - Hỗ trợ phân giải 3 tầng tương tự mẫu in (`Branch SMTP -> Tenant SMTP -> System Default Mailer`).
   - Trường `smtp_password_enc` mã hóa bằng **AES-256-GCM** (master key nạp qua `@ConfigProperty(name = "doctpl.crypto.master-key")`, tuyệt đối không trả mật khẩu plain ra API).
   - Thay đổi cấu hình kênh Email hoặc `sender_address` bắt buộc đi qua luồng duyệt **`Maker-Checker` (`SoD`: `Approver != Requester`)**.
   - Trên môi trường dev tối giản, tự động dùng Mailpit (`localhost:1025`, Web UI `:8025` đã có sẵn trong `docker-compose.yml` profile `mail` và `quarkus.mailer` trong `application.properties`).
2. **Hai luồng kích hoạt gửi Email**:
   - **Thủ công (Interactive Send Drawer)**:
     - Người dùng mở Drawer `?drawer=doc-output&step=email`, hệ thống render trước bản xem PDF (`OutputSnapshot`), trộn `Subject` + `Body HTML` từ `email_template_config` (sanitize HTML body chống XSS trước khi lưu & gửi), cho phép chỉnh `To / CC / BCC`, gắn thêm phụ lục từ MinIO, rồi gọi `POST /outputs/send-email`.
     - Ghi bản ghi `plg_doctpl_email_logs` ở trạng thái `QUEUED` -> gửi qua Jakarta Mail/Quarkus Mailer (worker retry tối đa 3 lần với exponential backoff cho lỗi mạng tạm thời `4xx/timeout`; lỗi `5xx`/địa chỉ sai đánh dấu `FAILED` hoặc `BOUNCED` ngay).
   - **Tự động theo `Workflow Event` (`BR-D12`)**:
     - `document-template` đăng ký nhận sự kiện từ Core Event Hub (`POST /api/v1/internal/events`) cho event `workflow.instance.completed`.
     - Kiểm tra `outcome == "APPROVED"` và `source_ref` có cấu hình auto-mail binding đang bật -> kiểm tra template đã `PUBLISHED` -> gọi `UnifiedMergeContext` + Render PDF chính thức (`OutputSnapshot` kèm `idempotency_key` = `wf:{instanceId}:{templateCode}`) -> đẩy `plg_doctpl_email_logs` gửi Email.
     - Nếu gửi lỗi (`FAILED/BOUNCED`), gửi thông báo cảnh báo tới người tạo chứng từ thông qua `in-app-notification` (`PluginEventPublisher` phát `doctpl.email.failed` -> `in-app-notification` hoặc gọi Internal Event Hub).
3. **Thao tác `Resend` (`EC-07`)**:
   - Cho phép sửa danh sách `To / CC` và bấm `POST /emails/{id}/resend`: tạo bản ghi gửi mới liên kết `parent_email_log_id`, tái sử dụng đúng `snapshot_id` (`SHA-256` đã phát hành) mà không làm biến đổi nội dung chứng từ đã chốt.

### 2.2. Kiến trúc Batch Print (`Merged PDF` + `Duplex Padding`) & `Bulk ZIP`

| Tham số / Cơ chế | Giá trị / Quy tắc thiết kế |
| :--- | :--- |
| Ngưỡng đồng bộ (`SYNC`) | `1 <= record_ids.size() <= 20`: xử lý trực tiếp, trả về `BatchJobDto` ở trạng thái `COMPLETED` kèm `download_url` (Signed URL). |
| Ngưỡng bất đồng bộ (`ASYNC`) | `21 <= record_ids.size() <= 500`: tạo `plg_doctpl_batch_jobs` (`QUEUED`), trả HTTP `202 Accepted` + `job_id` để UI theo dõi tiến độ. |
| Giới hạn trần | `> 500` bản ghi/lô: từ chối ngay với `400 DOCTPL_BATCH_LIMIT_EXCEEDED`. |
| **Merged PDF & Duplex Padding (`EC-05`)** | Dùng **Apache PDFBox** (`PDFMergerUtility`) nối các PDF thành 1 file. Nếu `duplex_padding == true`, trước khi nối chứng từ `i` có `numPages % 2 == 1`, chèn thêm 1 `PDPage` trắng cùng kích thước khổ giấy để chứng từ `i+1` luôn bắt đầu ở trang lẻ (mặt trước tờ giấy). |
| **Bulk ZIP & Dynamic Naming** | Dùng `java.util.zip.ZipOutputStream` nén từng file đặt tên theo pattern đã sanitize ký tự an toàn (`{{doc.code}}_{{doc.partner_code}}.pdf`, chống Zip Slip và trùng tên bằng hậu tố `_01`, `_02`). |
| **Kafka Queue + Fallback Dev** | Khi `doctpl.batch.kafka-enabled=true` (profile `kafka`), producer đẩy message vào topic `openerp.doctpl.batch.requested` (`key = tenantId`). Khi chạy dev tối giản (`kafka-enabled=false`), scheduler nội bộ poll `plg_doctpl_batch_jobs` bằng `SELECT ... FOR UPDATE SKIP LOCKED` để vẫn hoàn thành job mượt mà. |
| **Lưu trữ & Thông báo** | Kết quả lưu MinIO/LocalBlob với `expires_at = NOW() + 24h`; khi `COMPLETED` hoặc `PARTIAL_FAILED`, phát sự kiện `doctpl.batch.completed` qua Core Event Hub tới `in-app-notification` kèm link tải về. |

---

## 3. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt thiết kế Mail-Merge Outbox, mã hóa SMTP, Batch PDFBox Duplex Padding và Kafka/Fallback Worker | Solution Architect |
