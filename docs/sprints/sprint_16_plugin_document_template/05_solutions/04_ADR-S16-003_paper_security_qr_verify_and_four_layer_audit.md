# [ADR-S16-003] Bảo Mật Bản Giấy, Watermark, Đếm Bản In, QR Verify, Tenant `SoD` & Kiểm Toán 4 Tầng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-003 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-02` đã đóng ở mức tài liệu, chờ review độc lập) / 0.3 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`Q6`, `Q7`, `Q11`, `AC-01`, `AC-09`, `AC-10`, `AC-14`, `AC-21`); [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-17`, `Q-S16-20`, `Q-S16-21`, `Q-S16-23`, `F-05`, `F-09`) |
| Đọc trước / đọc tiếp | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) / [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |

---

## 1. Bối cảnh

Chứng từ xuất ra từ ERP (`Hợp đồng`, `PO`, `Báo giá`, `Phiếu Xuất Kho`, `Công nợ`) thường được in ra giấy để **ký tươi/đóng dấu** hoặc gửi cho đối tác bên ngoài. Năm yêu cầu kiểm soát trọng tâm:
1. Chống in chứng từ `DRAFT` hoặc xuất file `.docx` sửa tay khi chưa duyệt (`EC-04`).
2. Chuẩn hóa cách đếm bản in ở môi trường web không có print agent (`Q-S16-17`), tránh race condition 2 người cùng lấy nhãn `BẢN GỐC`.
3. Xác thực bản giấy qua mã QR ngắn gọn chống tẩy sửa (`EC-10`).
4. Giải quyết bài toán tải file bảo mật bằng cơ chế có sẵn của Core (`Q-S16-23` — không đòi hỏi MinIO S3 presign).
5. Cho phép tenant nhỏ chỉ có 1 người dùng không bị kẹt bởi quy tắc `SoD` (`Q-S16-21`, `F-05`) mà vẫn kiểm toán 4 tầng chặt chẽ.

---

## 2. Quyết định kiến trúc

### 2.1. Ma trận kiểm soát Watermark & Chặn xuất nháp (`EC-04`, `AC-09`)

| Trạng thái chứng từ nguồn | Watermark trên PDF | Cho phép xuất `.docx` / `.xlsx`? | Ghi chú |
| :--- | :--- | :--- | :--- |
| `DRAFT` | Bắt buộc: `BẢN NHÁP` / `DRAFT` | **Cấm** nếu `block_editable_export_on_draft = true` (`403 DOCTPL_DRAFT_EXPORT_BLOCKED`) | Chỉ cho xem thử & in nháp có dấu chìm |
| `PENDING_APPROVAL` | Bắt buộc: `CHỜ PHÊ DUYỆT` / `PENDING APPROVAL` | **Cấm** nếu bật bảo vệ bản chính thức | Không cấp `QR Verify` chính thức |
| `REJECTED` / `CANCELLED` / `REVERSED` | Bắt buộc: `ĐÃ HỦY` / `CANCELLED` | **Cấm** | Nếu trước đó đã cấp `QR Verify`, tự động đánh dấu cảnh báo hủy khi quét |
| `APPROVED` / `POSTED` (lần in đầu `copy_number = 0`) | Không watermark (Bản chính thức) | Theo quyền và cấu hình mẫu | Sinh `OutputSnapshot`, `SHA-256` và `QR Verify` |
| `APPROVED` / `POSTED` (từ lần in 2 khi `track_reprint_copy = true`) | Bắt buộc: `BẢN SAO LẦN N` / `COPY #N` (`N = copy_number >= 1`) | Theo quyền (chỉ tăng bộ đếm khi `action_mode = PRINT`) | Có thể mở khóa cấp lại `ORIGINAL` nếu có **Reprint Override** đã duyệt `SoD` |

- **Cài đặt Watermark PDF**: Nhúng trực tiếp ở tầng content stream của từng trang PDF qua `InHousePdfLayoutEngine` + `PDFBox` (xoay `-35 deg`, độ mờ `0.16f`).

### 2.2. Định nghĩa lần in (`Q-S16-17`), Atomic `print_count` (`F-09`) & `Reprint Override`

- **Định nghĩa lần in (`Q-S16-17`)**: Vì hệ thống không cài đặt print agent OS (`CONF-S16-001` §2.2), **1 lần in được định nghĩa là 1 lần server render với `action_mode = PRINT`** (tách biệt với `PREVIEW`, `EXPORT` hay `EMAIL_ATTACHMENT`).
- **Bộ đếm nguyên tử**: Bảng `plg_doctpl_print_counters` lưu cột `print_count` (`0` = chưa in lần nào):
  ```sql
  INSERT INTO plg_doctpl_print_counters (tenant_id, entity_type, record_id, template_code, print_count, last_printed_at, last_printed_by)
  VALUES (:tenantId, :entityType, :recordId, :templateCode, 1, NOW(), :userId)
  ON CONFLICT (tenant_id, entity_type, record_id, template_code)
  DO UPDATE SET print_count = plg_doctpl_print_counters.print_count + 1,
                last_printed_at = NOW(),
                last_printed_by = EXCLUDED.last_printed_by
  RETURNING print_count;
  ```
- **Quy tắc đánh số `copy_number`**: `copy_number = print_count - 1`. Lần 1 (`copy_number = 0`) mang nhãn `ORIGINAL / BẢN GỐC`; lần 2 (`copy_number = 1`) mang nhãn `BẢN SAO LẦN 1 / COPY #1`; lần `k` mang nhãn `BẢN SAO LẦN {k-1} / COPY #{k-1}`.
- **Ngoại lệ `Original Reprint Override`**: Gửi yêu cầu kèm lý do (`>= 10` ký tự) → `plg_doctpl_reprint_overrides` (`PENDING`) + `InternalWorkflowProxyResource`. Khi được duyệt (`SoD` theo chính sách tenant tại §2.5), cấp đúng 1 lượt `grant_original` có `consumed_snapshot_id` chống dùng lặp.

### 2.3. Thiết kế `QR Verify Token` (40-byte payload + 16-byte HMAC) & Endpoint Công Khai (`AC-10`, `F-09`)

- **Cấu trúc Token thống nhất**:
  `dtv1.<base64url(16-byte tenantUuid + 16-byte snapshotUuid + 8-byte issuedEpochSec = 40 bytes)>.<base64url(16-byte HMAC-SHA256)>`
  (Nhờ nhúng đủ `tenantUuid` + `snapshotUuid` ngay trong payload đã ký HMAC, Core Public Route định tuyến được đúng tenant mà không cần tra chéo hay lộ cấu trúc DB).
- **Xác thực & Chống giả mạo**:
  - Secret HMAC lấy từ `@ConfigProperty(name = "doctpl.verify.hmac-secret")`.
  - `plg_doctpl_output_snapshots` lưu `qr_verify_token_hash` (`SHA-256` của token) cùng `source_fingerprint_sha256` (hash các trường cốt lõi tại thời điểm phát hành: `status`, `grand_total`, `currency`, `partner_id`, `line_count`).
- **Core Public Route**: `GET /api/v1/public/document-verify/{token}` trên Core (`PublicDocumentVerifyResource`), bọc `PluginPublicRateLimiter` (theo mô hình `PublicFormPageResource`), trả `QrVerifyResultDto` gồm các trường whitelist (`VALID`, `STALE_MODIFIED`, `SOURCE_CANCELLED`, `REVOKED`, `INVALID_TOKEN`); che thông tin nhạy cảm khi `mask_public_verify = true`.

### 2.4. Lưu trữ MinIO, Signed URL HMAC Passthrough (`Q-S16-23`) & Kiểm toán 4 Tầng Bất Biến

1. **MinIO / LocalBlob & Signed URL Passthrough**:
   - Tuân thủ pattern `OfficeBlobStore`: S3 SigV4 (`doctpl.storage.minio-endpoint`) khi bật profile `storage`, fallback `doctpl.storage.local-dir` khi dev tối giản. Prefix key: `<tenantId>/document-template/{templates|outputs|batches|assets}/<yyyy>/<MM>/<uuid>_<safeName>`.
   - **Cơ chế Signed URL (`Q-S16-23`, `DR-S16-02`)**: Không cần triển khai MinIO S3 presign; tái dùng trực tiếp passthrough đã kiểm chứng trên Core `PluginRuntimeGatewayResource`:
     `/api/v1/plugins/runtime/document-template/signed-documents/{downloadToken}?tenant_id={tenantId}&sig={hmac}&exp={epoch}`
     Plugin xác thực `sig = base64url(HMAC-SHA256(secret, "dtv-signed-v1\n/api/v1/plugins/runtime/document-template\n{tenantId}\n{downloadToken}\n{exp}"))`; `tenant_id` phải khớp token/bản ghi; `exp` chưa hết hạn (`300s` cho tải tức thời, `86400s` cho Batch ZIP); đọc bytes từ `DocTplBlobStore` và stream kèm `Content-Disposition`, `X-Content-Type-Options: nosniff`, `Cache-Control: private, no-store`.
     - **Nguồn tenant**: Chỉ route signed nhận `tenant_id` từ query vì không có bearer; giá trị này nằm trong canonical HMAC nên sửa sẽ làm chữ ký vô hiệu. Mọi API khác lấy tenant từ `TenantContext` đã xác thực; **cấm** nhận `tenant_id` client gửi.
     - **Lỗi**: `401 DOCTPL_SIGNED_URL_INVALID`, `410 DOCTPL_SIGNED_URL_EXPIRED`, `404 DOCTPL_SNAPSHOT_NOT_FOUND`, `403 DOCTPL_OUTPUT_REVOKED`; body luôn Error JSON.
     - **Audit**: `GET` không tăng `print_count`; mỗi lần tải ghi `distribution_ledger` event `DOWNLOAD`. Contract đầy đủ tại `DES-API-S16-001` §1.1.
2. **Kiểm toán 4 tầng bất biến (`Append-Only DB Guard`)**:
   - Tầng 1: `plg_doctpl_approval_logs` (`SUBMIT / APPROVE / REJECT / ARCHIVE / SOD_RELAXED / SOD_ENFORCED`).
   - Tầng 2: `plg_doctpl_template_diffs` (Diff JSON + hash file `.docx/.xlsx` trước/sau).
   - Tầng 3: `plg_doctpl_output_snapshots` + `plg_doctpl_output_revocations` (bảng thu hồi tách riêng để snapshot không bị `UPDATE`).
   - Tầng 4: `plg_doctpl_distribution_ledger` (nhật ký In/Tải/Email/QR Verify).
   - Cả 5 bảng gắn trigger PostgreSQL `fn_doctpl_prevent_mutation()` chặn mọi `UPDATE`/`DELETE`.

### 2.5. Chính sách `SoD` cấu hình theo Tenant (`Q-S16-21`, `F-05`)

Để giải quyết bài toán tenant nhỏ chỉ có 1 quản trị viên/người dùng mà vẫn giữ kiểm soát chặt cho doanh nghiệp nhiều người:
1. Bảng **`plg_doctpl_tenant_policies`** lưu cấu hình từng tenant với cột `sod_mode`:
   - `ENFORCED` *(Mặc định bắt buộc)*: `Maker != Checker` cho Publish mẫu, Reprint Override, Mail Channel và Brand Asset; trùng `actor_id` trả `403 DOCTPL_SOD_VIOLATION`.
   - `RELAXED_SINGLE_APPROVER`: Cho phép tự duyệt **chỉ khi** hệ thống kiểm tra qua Core IAM/RBAC xác nhận tenant hiện tại có **`< 2` người dùng hoạt động mang quyền duyệt tương ứng** (`doctpl:template:approve` / `doctpl:output:reprint_override`).
2. **Ràng buộc chuyển đổi `sod_mode`**:
   - Yêu cầu quyền riêng **`doctpl:sod:configure`** (tách biệt với quyền sửa mẫu thông thường) và bắt buộc nhập `reason` (`>= 10` ký tự).
   - Nếu tenant có `>= 2` người dùng hoạt động có quyền duyệt mà cố gọi tắt `SoD` → chặn với **`409 DOCTPL_SOD_RELAX_DENIED_MULTI_APPROVER`**.
   - Mọi thao tác chuyển sang `RELAXED_SINGLE_APPROVER` hoặc `ENFORCED` đều ghi ngay vào **`plg_doctpl_approval_logs`** (`target_type = 'TENANT_POLICY'`, `action = 'SOD_RELAXED' | 'SOD_ENFORCED'`) và hiển thị nhãn cảnh báo rõ trên Drawer `Audit & Lineage`.

---

## 3. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt Watermark Matrix, Atomic Counter, QR Verify HMAC và 4 tầng Audit | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001`: định nghĩa lần in (`Q-S16-17`), Signed URL HMAC passthrough (`Q-S16-23`), chính sách `SoD` theo tenant (`Q-S16-21`), sửa thống nhất token QR 40B+16B & cột `print_count` (`F-09`) | Solution Architect |
| 0.3 | 2026-12-05 | Đóng `DR-S16-02`: canonical HMAC signed URL, nguồn tenant, TTL 300s/86400s, mã lỗi và audit tải xuống | Solution Architect |
