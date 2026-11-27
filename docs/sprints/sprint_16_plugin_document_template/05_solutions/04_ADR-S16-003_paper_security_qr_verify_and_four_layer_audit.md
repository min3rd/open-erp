# [ADR-S16-003] Bảo Mật Bản Giấy, Watermark, Đếm Bản In Nguyên Tử, QR Verify & Kiểm Toán 4 Tầng Bất Biến

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-003 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) Q6, Q7, Q11, AC-01, AC-09, AC-10, AC-14, AC-21; [ANL-S16-001](../02_analysis/01_ANL-S16-001_document_template_workflows.md) Luồng 4, Luồng 8 |
| Đọc trước / đọc tiếp | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) / [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |

---

## 1. Bối cảnh

Chứng từ xuất ra từ ERP (`Hợp đồng`, `PO`, `Báo giá`, `Phiếu Xuất Kho`, `Công nợ`) thường được in ra giấy để **ký tươi/đóng dấu** hoặc gửi cho đối tác bên ngoài. Bốn rủi ro thực tế cần khóa chặt bằng thiết kế:
1. Nhân viên in chứng từ khi còn `DRAFT` hoặc xuất ra `.docx` rồi sửa xóa để lừa ký (`EC-04`).
2. Hai người cùng in hoặc một người in nhiều lần tạo ra nhiều tờ tự nhận là **"Bản gốc"** (`BR-D08`).
3. Đối tác hoặc nội bộ chỉnh sửa số tiền/số lượng trên bản giấy trước hoặc sau khi ký (`EC-10`).
4. Thiết kế viên tự sửa mẫu Hợp đồng/SMTP/Con dấu rồi tự `Publish`, hoặc xóa/sửa log kiểm toán (`BR-D15`, `BR-D16`).

---

## 2. Quyết định kiến trúc

### 2.1. Ma trận kiểm soát Watermark & Chặn xuất nháp (`EC-04`, `AC-09`)

| Trạng thái chứng từ nguồn | Watermark trên PDF | Cho phép xuất `.docx` / `.xlsx`? | Ghi chú |
| :--- | :--- | :--- | :--- |
| `DRAFT` | Bắt buộc: `BẢN NHÁP` / `DRAFT` | **Cấm** nếu `block_editable_export_on_draft = true` (`403 DOCTPL_DRAFT_EXPORT_BLOCKED`) | Chỉ cho xem thử & in nháp có dấu chìm |
| `PENDING_APPROVAL` | Bắt buộc: `CHỜ PHÊ DUYỆT` / `PENDING APPROVAL` | **Cấm** nếu bật bảo vệ bản chính thức | Không cấp `QR Verify` chính thức |
| `REJECTED` / `CANCELLED` / `REVERSED` | Bắt buộc: `ĐÃ HỦY` / `CANCELLED` | **Cấm** | Nếu trước đó đã cấp `QR Verify`, tự động đánh dấu cảnh báo hủy khi quét |
| `APPROVED` / `POSTED` (lần in đầu `copy_number = 0`) | Không watermark (Bản chính thức) | Theo quyền và cấu hình mẫu | Sinh `OutputSnapshot`, `SHA-256` và `QR Verify` |
| `APPROVED` / `POSTED` (từ lần in 2 khi `track_reprint_copy = true`) | Bắt buộc: `BẢN SAO LẦN N` / `COPY #N` | Theo quyền (nếu tải lại đúng snapshot không tăng bộ đếm in chính thức trừ khi bấm *In*) | Có thể mở khóa cấp lại `ORIGINAL` nếu có **Reprint Override** đã duyệt `SoD` |

- **Cài đặt Watermark PDF**: Với PDF, Watermark được nhúng ở cấp PDF layer (xoay `-35 deg`, độ mờ `opacity: 0.16`, lặp trên mọi trang bằng CSS `@page` / PDFBox overlay sau khi convert từ Office) để người dùng không thể ẩn bằng chế độ xem đơn giản.

### 2.2. Đếm bản in nguyên tử (`Atomic Print Counter`) & Ngoại lệ `Reprint Original Override`

- Để chống race condition khi 2 yêu cầu in đồng thời cho cùng 1 chứng từ `(tenant_id, entity_type, record_id, template_code)`:
  - Bảng `plg_doctpl_print_counters` lưu `next_copy_number` (`0` chưa in; sau lần in đầu trả về `0` và tăng lên `1`).
  - Dùng câu lệnh SQL nguyên tử:
    ```sql
    INSERT INTO plg_doctpl_print_counters (tenant_id, entity_type, record_id, template_code, print_count, last_printed_at, last_printed_by)
    VALUES (:tenantId, :entityType, :recordId, :templateCode, 1, NOW(), :userId)
    ON CONFLICT (tenant_id, entity_type, record_id, template_code)
    DO UPDATE SET print_count = plg_doctpl_print_counters.print_count + 1,
                  last_printed_at = NOW(),
                  last_printed_by = EXCLUDED.last_printed_by
    RETURNING print_count;
    ```
  - `copy_number = returned_count - 1` (`0` = `ORIGINAL`, `>= 1` = `COPY #N`).
- **Luồng Ngoại lệ `Original Reprint Override`**:
  - Nhân viên gửi yêu cầu kèm lý do bắt buộc (`reason >= 10` ký tự) → tạo bản ghi `plg_doctpl_reprint_overrides` (`PENDING`) + mở instance `plugins/workflow` qua `InternalWorkflowProxyResource`.
  - Quản lý/Kế toán trưởng duyệt (`Approver != Requester` — chặn `403 DOCTPL_SOD_VIOLATION` nếu trùng người) → đánh dấu 1 lượt `grant_original = true` dùng một lần (có `consumed_snapshot_id` chống dùng lặp).

### 2.3. Thiết kế `QR Verify Token` & Endpoint Công Khai (`AC-10`, `EC-10`)

- **Cấu trúc Token** (ngắn gọn để QR mật độ thấp dễ quét trên tem/giấy A4):
  `dtv1.<base64url(16-byte snapshotUuid + 8-byte issuedEpochSec)>.<base64url(16-byte HMAC-SHA256)>`
  (Tổng độ dài ~60 ký tự, vừa vặn QR Version 4 mức sửa lỗi `M`).
- **Xác thực & Chống giả mạo**:
  - Secret HMAC lấy từ `@ConfigProperty(name = "doctpl.verify.hmac-secret")` (hỗ trợ xoay key qua `key_id` hoặc cấu hình).
  - Trong `plg_doctpl_output_snapshots` lưu `qr_verify_token_hash` (`SHA-256` của token) cùng `source_fingerprint_sha256` (hash các trường cốt lõi tại thời điểm phát hành: `status`, `grand_total`, `currency`, `partner_id`, `line_count`).
- **Kiến trúc đường dẫn xác thực**:
  - **Core Public Route**: `GET /api/v1/public/document-verify/{token}` trên Core (`PublicDocumentVerifyResource`), bọc `PluginPublicRateLimiter` (theo mô hình `PublicFormPageResource`) để bảo vệ chống brute-force. Core trích `snapshotId`, tra bản đồ tenant (hoặc gửi tới plugin endpoint nội bộ đã cấu hình `tenant_id` nhúng kèm trong token đã xác thực chữ ký HMAC -> mở rộng payload token gồm `tenantId` 16 byte để Core định tuyến chuẩn xác mà không lộ dữ liệu tenant khác).
  - **Phản hồi tối giản an toàn (`QrVerifyResultDto`)**:
    - Kiểm tra chữ ký HMAC -> tìm snapshot -> kiểm tra `plg_doctpl_output_revocations` -> gọi `PluginDataServiceGrpc` kiểm tra trạng thái & `source_fingerprint_sha256` hiện tại của chứng từ nguồn:
      - `VALID`: khớp hoàn toàn (`Khớp bản gốc hệ thống`).
      - `STALE_MODIFIED`: chứng từ gốc trên ERP đã bị sửa sau thời điểm in (`Cảnh báo đỏ: Chứng từ gốc đã bị thay đổi sau lúc in`).
      - `SOURCE_CANCELLED`: chứng từ gốc đã bị `CANCELLED / REVERSED`.
      - `REVOKED` / `INVALID_TOKEN`: bản in bị thu hồi hoặc mã QR không hợp lệ.
    - Chỉ trả về trường whitelist: `doc_code`, `entity_type`, `branch_name`, `issued_at`, `output_sha256_short`, `copy_label`, `verify_status`, `source_status` (che tên khách hàng/giá trị nhạy cảm nếu tenant bật `mask_public_verify = true`).

### 2.4. Lưu trữ MinIO, Signed URL & Kiến trúc Kiểm toán 4 Tầng Bất Biến (`AC-01`, `AC-21`)

1. **MinIO Storage & Fallback Dev**:
   - Tuân thủ chính xác pattern `OfficeBlobStore` (`plugins/office-webapp`): dùng S3 SigV4 (`doctpl.storage.minio-endpoint`) khi bật profile `storage`, tự fallback sang `doctpl.storage.local-dir` khi dev tối giản.
   - Quy ước Key bắt buộc có prefix Tenant: `<tenantId>/document-template/{templates|outputs|batches|assets}/<yyyy>/<MM>/<uuid>_<safeName>`.
   - Tải xuống tệp qua endpoint passthrough chuẩn của Core Gateway: `/api/v1/plugins/runtime/document-template/signed-documents/{downloadToken}?tenant_id={tenantId}&sig={hmac}&exp={epoch}`, kiểm tra chặt chẽ `tenant_id`, chữ ký HMAC và thời hạn TTL (`5 phút` cho xem/tải tức thời, `24 giờ` cho link Batch ZIP).
2. **Kiểm toán 4 tầng bất biến (`Append-Only DB Guard`)**:
   - **Tầng 1 — `plg_doctpl_approval_logs`**: Quyết định `SUBMIT / APPROVE / REJECT / ARCHIVE` mẫu, SMTP channel, brand asset, reprint override kèm `workflow_instance_id`, `maker_user_id`, `checker_user_id`.
   - **Tầng 2 — `plg_doctpl_template_diffs`**: Lưu diff JSON cấu trúc (`before_json`, `after_json`, `changed_fields[]`, `before_blob_sha256`, `after_blob_sha256`, `email_diff`) mỗi lần lưu phiên bản/Publish.
   - **Tầng 3 — `plg_doctpl_output_snapshots`**: Bất biến gắn `(source_entity_type, source_record_id, source_status, source_fingerprint_sha256, template_id, template_version_id, form_id, form_version, runtime_params_data, output_format, sha256_hash, storage_key, qr_verify_token_hash)`. Hủy/thu hồi bản phát hành ghi sang bảng riêng `plg_doctpl_output_revocations` để bảng snapshot không bao giờ bị `UPDATE`.
   - **Tầng 4 — `plg_doctpl_distribution_ledger`**: Nhật ký append-only mọi sự kiện `PREVIEW_EXPORT`, `DOWNLOAD`, `PRINT_ORIGINAL`, `PRINT_COPY`, `EMAIL_QUEUED`, `EMAIL_SENT`, `EMAIL_FAILED`, `QR_VERIFIED`, `BATCH_GENERATED` kèm `actor_id`, `ip_address`, `branch_id`, `copy_number`, `reason`.
   - **Bảo vệ cấp CSDL**: Cả 5 bảng (`approval_logs`, `template_diffs`, `output_snapshots`, `output_revocations`, `distribution_ledger`) gắn PostgreSQL Trigger `BEFORE UPDATE OR DELETE` gọi `fn_doctpl_prevent_mutation()` ném exception `DOCTPL_IMMUTABLE_AUDIT_VIOLATION`.

---

## 3. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt Watermark Matrix, Atomic Print Counter, QR Verify HMAC và 4 tầng Audit append-only | Solution Architect |
