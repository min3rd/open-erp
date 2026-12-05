# [ADR-S16-004] Hàng Đợi Gửi Email (`Mail-Merge` & Provider Webhook) & Xử Lý Hàng Loạt (`Batch PDF/ZIP`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-004 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-05` đã đóng ở mức tài liệu, chờ review độc lập) / 0.3 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`Q8`, `Q9`, `Q11`, `AC-11`, `AC-12`, `AC-20`); [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-16`, `Q-S16-18`, `Q-S16-26`, `F-03`) |
| Đọc trước / đọc tiếp | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) / [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |

---

## 1. Bối cảnh

1. **Gửi Email nghiệp vụ & Tracking `BOUNCED` (`AC-11`, `Q-S16-18`, `Q-S16-26`, `F-03`)**:
   - Giao thức SMTP truyền thống chỉ trả về kết quả chuyển giao tới relay tiếp theo (`SENT` hoặc lỗi kết nối/5xx tức thời `FAILED`), **không thể tự nhận biết bounce bất đồng bộ từ hộp thư người nhận**.
   - Theo quyết định `Q-S16-26`, để đạt `DELIVERED / BOUNCED / COMPLAINT` thực chất, hệ thống bắt buộc hỗ trợ cấu hình **Email Provider API & Webhook theo tenant/chi nhánh**, đồng thời phân định rõ cam kết đối với tenant dùng SMTP thường không webhook.
2. **In gộp & Xuất hàng loạt (`AC-12`, `EC-05`, `Q-S16-16`)**:
   - Hỗ trợ mô hình Hybrid: dùng Kafka khi profile `kafka` bật, fallback bảng job PostgreSQL + scheduler khi chạy tối giản.

---

## 2. Quyết định kiến trúc

### 2.1. Mail-Merge Outbox, Kênh Gửi Đa Provider & Webhook Nhận Bounce (`Q-S16-26`)

1. **Cấu hình Kênh gửi (`plg_doctpl_mail_channels`)**:
   - Phân giải 3 tầng (`Branch Channel -> Tenant Channel -> System Default Mailer`).
   - Hỗ trợ 2 nhóm `provider_type`:
     - **Nhóm có Webhook (`SENDGRID`, `AWS_SES`, `MAILGUN`, `POSTMARK`)**: lưu `api_key_enc` (AES-256-GCM), `webhook_channel_token` (chuỗi ngẫu nhiên 48 ký tự duy nhất), `webhook_secret_enc` (AES-256-GCM), `supports_bounce_webhook = true`.
     - **Nhóm SMTP chuẩn (`SMTP`, `SYSTEM_DEFAULT`)**: lưu `host`, `port`, `use_tls`, `username`, `password_enc` (hoặc dùng Quarkus Mailer / Mailpit `localhost:1025` ở dev), `supports_bounce_webhook = false`.
   - **Quy tắc cam kết trạng thái**: Tenant dùng kênh `SMTP` / `SYSTEM_DEFAULT` không có webhook chỉ cam kết tới `QUEUED -> SENDING -> SENT / FAILED` (UI hiển thị rõ nhãn *"Kênh SMTP thường — không theo dõi Bounce bất đồng bộ"*). Trạng thái `DELIVERED`, `BOUNCED`, `COMPLAINT` chỉ kích hoạt khi tenant cấu hình kênh thuộc nhóm có Webhook.
   - Thay đổi kênh gửi hoặc `sender_email` đi qua luồng duyệt `SoD` (theo chính sách tenant tại `ADR-S16-003`).

2. **Endpoint nhận Provider Webhook (`PublicDocumentMailWebhookResource`)**:
   - Core mở public route **`POST /api/v1/public/document-mail-webhooks/{channelToken}`** qua `PluginPublicRateLimiter` và forward sang `document-template` kèm raw body + HTTP signature headers.
   - Plugin tra `plg_doctpl_mail_channels` theo `webhook_channel_token`, giải mã `webhook_secret_enc`, xác thực chữ ký provider (HMAC-SHA256 / ECDSA / SNS signature + kiểm tra timestamp chống replay `<= 5 phút`; sai chữ ký trả `401 DOCTPL_WEBHOOK_SIGNATURE_INVALID`).
   - Chuẩn hóa payload về 3 sự kiện:

| Sự kiện chuẩn | Cập nhật trên `plg_doctpl_email_logs` | Hành động tiếp theo |
| :--- | :--- | :--- |
| `DELIVERED` | `status = 'DELIVERED'`, `delivered_at = event_time` | Ghi `Distribution Ledger` |
| `BOUNCED` | `status = 'BOUNCED'`, `bounced_at = event_time`, `bounce_type`, `bounce_reason` | Ghi `Distribution Ledger` + phát event `doctpl.email.bounced` tới `in-app-notification` báo người gửi |
| `COMPLAINT` | `status = 'COMPLAINT'`, `bounce_reason` | Ghi `Distribution Ledger` + phát cảnh báo `in-app-notification` |

3. **Hai luồng kích hoạt gửi & `Resend` (`EC-07`)**:
   - **Thủ công (Drawer `?drawer=doc-output&step=email`)** và **Tự động theo `Workflow Event`** (`workflow.instance.completed` với `outcome == "APPROVED"`, idempotency key `wf:{instanceId}:{templateCode}`).
   - Lỗi gửi Email hoặc `BOUNCED` **không rollback chứng từ nguồn**; cho phép sửa `To/CC` và gọi `POST /emails/{id}/resend` tái sử dụng đúng `snapshot_id` (`SHA-256` bất biến).

### 2.1a. Hợp đồng webhook theo provider, replay & secret rotation (`DR-S16-05` — Closed)

Chi tiết header/canonical payload nằm tại `DES-API-S16-001` §2.5a; ADR này chốt các quyết định kiến trúc:

1. **Per-provider adapter, không “verify signature” chung chung**: mỗi provider có `MailWebhookVerifier` riêng (`SendGridEcdsaVerifier`, `SesSnsVerifier`, `MailgunHmacVerifier`, `PostmarkHmacVerifier`) chọn theo `mail_channels.provider_type`; secret/public key lưu mã hóa (`webhook_secret_enc`, `provider_config`), không đọc từ biến môi trường toàn cục.
2. **Canonical input** là raw body/header do Core forward nguyên vẹn; plugin **không** parse/transform trước khi verify. Timestamp bắt buộc, clock skew ≤ `webhook_tolerance_seconds` (60–900, mặc định 300); thiếu/lệch trả `DOCTPL_WEBHOOK_TIMESTAMP_INVALID`.
3. **Replay/idempotency bền vững**: `distribution_ledger` thêm `provider_event_id` + `mail_channel_id`, unique partial index `(tenant_id, mail_channel_id, provider_event_id) WHERE provider_event_id IS NOT NULL`. Ghi ledger **trước** khi cập nhật `email_logs`; trùng ⇒ `200` với `duplicates`, không đổi trạng thái. `provider_event_id` canonical: SendGrid `sg_event_id`, SES `MessageId`, Mailgun `token`, Postmark `MessageID+Recipient+RecordType`.
4. **Mapping event chuẩn**: `DELIVERED|BOUNCED|COMPLAINT`; bounce hard/soft lưu `bounce_type`; event không map (`processed`, `deferred`, `open`, `click`) ghi ledger `ignored`, không đổi trạng thái cuối.
5. **Secret rotation**: secret mới ghi `webhook_secret_enc`, secret cũ giữ `webhook_secret_prev_enc` trong tối đa `webhook_tolerance_seconds` để không mất event đang bay; mọi rotation ghi `approval_logs` (`target_type = MAIL_CHANNEL`) và yêu cầu `SoD`.
6. **Retry semantics**: lỗi xác thực ⇒ `401` (provider không retry vô hạn); channel không tồn tại ⇒ `404`; channel `INACTIVE` ⇒ `410`; lỗi transient nội bộ (DB/blob) ⇒ `503 + Retry-After`, **không** trả `200` giả; thành công/trùng ⇒ `200` JSON trong ≤ 2s.
7. **Audit**: mỗi event append `distribution_ledger` (`EMAIL_DELIVERED/BOUNCED/COMPLAINT`) với `metadata.provider`, `provider_event_id`, `occurred_at`; `BOUNCED/COMPLAINT` phát `doctpl.email.bounced` tới `in-app-notification`; không log raw payload chứa địa chỉ/PHI.

### 2.2. Kiến trúc Batch Print (`Merged PDF` + `Duplex Padding`) & `Bulk ZIP` (`Q-S16-16`)

| Tham số / Cơ chế | Giá trị / Quy tắc thiết kế |
| :--- | :--- |
| Ngưỡng đồng bộ (`SYNC`) | `1 <= record_ids.size() <= 20`: xử lý trực tiếp, trả về `BatchJobDto` ở trạng thái `COMPLETED` kèm `signed_download_url`. |
| Ngưỡng bất đồng bộ (`ASYNC`) | `21 <= record_ids.size() <= 500`: tạo `plg_doctpl_batch_jobs` (`QUEUED`), trả HTTP `202 Accepted` + `job_id`. |
| Giới hạn trần | `> 500` bản ghi/lô: từ chối ngay với `422 DOCTPL_BATCH_LIMIT_EXCEEDED`. |
| **Merged PDF & Duplex Padding (`EC-05`)** | Dùng **`Apache PDFBox`** (`Apache-2.0`, `PDFMergerUtility`) nối các PDF thành 1 file. Nếu `duplex_padding == true`, trước khi nối chứng từ `i` có `numPages % 2 == 1`, chèn thêm 1 `PDPage` trắng cùng kích thước khổ giấy để chứng từ `i+1` luôn bắt đầu ở mặt trước tờ giấy mới. |
| **Bulk ZIP & Dynamic Naming** | Dùng `java.util.zip.ZipOutputStream` nén từng file đặt tên theo pattern đã sanitize ký tự an toàn (`{{doc.code}}_{{doc.partner_code}}.pdf`, chống Zip Slip và trùng tên). |
| **Hybrid Queue (`Q-S16-16`)** | Khi `doctpl.batch.kafka-enabled=true`: đẩy message vào Kafka topic `openerp.doctpl.batch.requested` (`key = tenantId`). Khi `kafka-enabled=false` (dev tối giản): Quarkus Scheduler poll `plg_doctpl_batch_jobs` bằng `SELECT ... FOR UPDATE SKIP LOCKED`. |
| **Lưu trữ & Thông báo** | Kết quả lưu MinIO/LocalBlob với `expires_at = NOW() + 24h`, tải qua HMAC passthrough Signed URL; phát `doctpl.batch.completed` tới `in-app-notification`. |

---

## 3. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt thiết kế Mail-Merge Outbox, mã hóa SMTP, Batch PDFBox Duplex Padding và Kafka/Fallback Worker | Solution Architect |
| 0.2 | 2026-11-27 | Bổ sung Email Provider Webhook per tenant (`Q-S16-18`, `Q-S16-26`, `F-03`), quy tắc cam kết SMTP thường vs Webhook, ghi rõ Apache-2.0 cho `PDFBox` | Solution Architect |
| 0.3 | 2026-12-05 | Đóng `DR-S16-05`: adapter verify theo provider, canonical input/skew, dedup ledger unique, mapping event, secret rotation, retry/audit | Solution Architect |
