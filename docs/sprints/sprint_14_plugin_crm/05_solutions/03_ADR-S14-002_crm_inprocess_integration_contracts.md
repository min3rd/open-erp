# ADR-S14-002 — Hợp Đồng Tích Hợp In-Process Giữa Module `crm` Và Các Module Hiện Hữu

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S14-002 / Architecture Decision Record / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22) / `1.1` / `2026-12-22` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập) |
| Đầu vào | Owner decision A 2026-12-22; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 §1.3–§1.4; [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md) 1.0; [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; source `plugins/sdk/.../port/*`, `plugins/inventory/.../api/*`, `plugins/inventory/.../service/{ReservationService,InventoryOutboxPublisher,InventoryPostingService}.java`, `plugins/document-template/.../{api,resource,service}/*`, `plugins/workflow/.../service/WorkflowEngineService.java`, `plugins/form/.../api/*`, `plugins/in-app-notification/.../service/*` |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md). Đọc tiếp: [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) → [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) → [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Chốt nguyên tắc in-process, contract `PROPOSED` cho `inventory`/`document-template`/`form`/`in-app-notification`, event catalog, ma trận transaction và idempotency |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung Referral validate qua `EmployeeDirectoryPort`/CRM data scope, snapshot tên, cấm PII trong outbox và không công thức/ledger hoa hồng; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử. |

---

## 1. Bối Cảnh & Hiện Trạng

### 1.1. Nguyên tắc nền tảng (bắt buộc)

1. **Chỉ in-process:** module `crm` gọi module khác qua interface CDI công bố trong package `api/` của module sản xuất (hoặc SDK port `com.vn9melody.openerp.plugin.sdk.port.*`) với DTO `record` định kiểu, không lộ `@Entity`; cùng transaction JTA khi cần đồng bộ. Sự kiện bất đồng bộ qua `ModuleEventPublisher` → `module_outbox_events` (unique `(tenant_id, event_id)`) → `ModuleEventDispatcher` → `ModuleEventHandler` CDI.
2. **Cấm:** REST nội bộ, RPC/broker nội bộ, `/api/v1/internal/*` mang dữ liệu nghiệp vụ, import `entity`/`repository`/`service`/`resource` nội bộ module khác (test kiến trúc Jandex chặn), đọc/ghi trực tiếp bảng module khác, fix cứng `size = 100` hoặc đọc thiếu trang (phải phân trang chuẩn/`pageThrough`).
3. **Tenant & RLS:** tenant lấy từ phiên đã xác thực (`TenantContext`/`TenantRequestContext`), không tin `tenant_id` client gửi; transaction đặt GUC tenant-local (`app.current_tenant_id`/`app.tenant_id`) + `SET LOCAL ROLE openerp_app`; mọi bảng CRM có RLS ENABLE/FORCE.
4. **Module tắt fail-closed:** module đích tắt → `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "<key>"`) qua `ModuleStatusPort`/API impl; module `crm` tắt → `ModuleAccessFilter` chặn API CRM; handler không chạy khi source/target tắt (`SKIPPED`).
5. **Idempotency:** outbox dùng `idempotencyKey` ổn định; consumer dùng `event_id` + bảng/unique key phía CRM (`crm_processed_events`); gọi API đồng bộ dùng `idempotencyKey` do CRM sinh ổn định theo nghiệp vụ (không random mỗi retry).
6. **Không log payload:** log chỉ chứa `event_type`, `event_id`, `tenant_id`, `error_code`; payload có thể chứa dữ liệu nghiệp vụ/PII — không ghi log, không đưa văn bản bản địa vào payload.

### 1.2. Hiện trạng đã kiểm chứng

| Module | Contract hiện có (`Đã tồn tại trong code`) | Gap so với nhu cầu CRM |
| :--- | :--- | :--- |
| `inventory` | `api/`: enum + `InventoryErrorCode` + `InventorySupport`; `ReservationService` nội bộ dùng `InventoryTx.run` (`QuarkusTransaction.requiringNew()`); `InventoryOutboxPublisher` phát `inventory.reservation.created`, `inventory.reservation.released`, `inventory.voucher.posted`, `inventory.voucher.reversed`; payload `voucher.posted` hiện chỉ `tenant_id`/`warehouse_id`/`sku_id` | Chưa có interface công bố available/reserve/release/RETURN_IN; transaction đang mở transaction mới; event thiếu `voucher_type`/`voucher_id`/`reference_*`/dòng hàng |
| `document-template` | REST `/api/v1/doctpl/outputs/render`, `/outputs`, `/emails/send`, `/emails`; `DocumentVerifyPort`; `EmailService`/`OutputService` nội bộ; manifest lịch sử khai báo event `doctpl.email.sent` nhưng chưa thấy `ModuleEventPublisher.publish` | Chưa có CDI API render/email cho module khác; chưa phát outbox `doctpl.email.sent` |
| `workflow` | SDK `WorkflowCommandPort` (`openInstance`, `progress`, `act`); `WorkflowEngineService` phát `workflow.instance.completed` (và `workflow.task.reminder`) | Cần definition key CRM được định nghĩa/publish theo tenant; map outcome |
| `form` | SDK `FormResponseQueryPort`; REST `/api/v1/form/**` | Chưa có CDI API resolve form definition 3 tầng cho backend |
| `in-app-notification` | `NotificationService` nội bộ; `OnboardingNotificationPort` | Chưa có consumer event nghiệp vụ CRM |
| `employee` | SDK `EmployeeDirectoryPort` | Đủ dùng (tra cứu owner/manager/identity) |
| `org-structure` | SDK `OrganizationDirectoryPort` | Đủ dùng (branch/department) |
| `catalog` | SDK `CatalogQueryPort` (phân trang `PageResult`) | Đủ dùng (loại danh mục/lựa chọn) |
| Core | `ModuleStatusPort`, `IamDirectoryPort`, `TenantGucTransaction`, `SecurityContextService`, `AuditRecorder` | Đủ dùng |

---

## 2. Contract Đề Xuất Với Module `inventory` (`PROPOSED` — Chưa Tồn Tại Trong Code)

> Các interface/DTO dưới đây **chưa có trong code**; cần bổ sung vào package `com.vn9melody.openerp.plugins.inventory.api` khi triển khai Sprint 14. Tên có thể điều chỉnh khi implementation nhưng phải giữ: DTO record, không lộ `@Entity`, idempotency, transaction, tenant GUC/RLS, fail-closed module tắt, không import service nội bộ từ CRM.

### 2.1. `InventoryAvailabilityApi`

```java
public interface InventoryAvailabilityApi {
    PageResult<AvailabilityItem> checkAvailability(AvailabilityQuery query);

    record AvailabilityQuery(List<UUID> skuIds, UUID warehouseId, String uomCode, int page, int size) {}
    record AvailabilityItem(UUID skuId, String skuCode, UUID warehouseId, String warehouseCode,
                            String warehouseName, BigDecimal onHandQty, BigDecimal reservedQty,
                            BigDecimal availableQty, String uomCode) {}
}
```

| Khía cạnh | Quy định |
| :--- | :--- |
| Mục đích | Trả `Available Qty` theo SKU × kho (nếu `warehouseId` null: mọi kho trong phạm vi caller), quy đổi `uomCode` nếu truyền |
| Phân trang | `PageResult` với `page`/`size`; caller **bắt buộc** `pageThrough` (`while (result.hasNext())`) khi cần toàn bộ; `size` nhận `20/50/100/200` (không fix `size=100` trong service; mặc định caller gửi tường minh) |
| Tenant/RLS | Trong transaction hiện tại, GUC tenant của caller; đọc `stock_balances`/`skus`/`warehouses` qua typed repository `pu-inventory` |
| Module tắt | Gọi `ModuleStatusPort.isActive("inventory")`; nếu false → `ApiException(403, MODULE_DISABLED_FOR_TENANT, params {module: "inventory"})` |
| Lỗi | 400 `INV_VALIDATION_REQUIRED` (thiếu `skuIds`/`page`/`size` sai), 403 `MODULE_DISABLED_FOR_TENANT`, 404 `INV_WAREHOUSE_NOT_FOUND` (kho chỉ định không tồn tại) |
| Không lưu cache | CRM không lưu `availableQty` vào DB làm nguồn sự thật (BR-C05) |
| Hiệu năng | Chunk `skuIds` ≤ 100 phần tử/lần gọi; caller dùng `pageThrough`; không N+1 |

### 2.2. `InventoryReservationApi`

```java
public interface InventoryReservationApi {
    ReservationResult reserve(ReserveRequest request);
    ReleaseResult release(ReleaseRequest request);

    record ReserveRequest(String referenceType, UUID referenceId, String referenceCode,
                          String idempotencyKey, Instant holdExpiresAt, List<ReserveLine> lines) {}
    record ReserveLine(UUID skuId, UUID warehouseId, BigDecimal qty, String uomCode, UUID lotId) {}
    record ReservedLine(UUID reservationId, UUID skuId, UUID warehouseId, BigDecimal qty,
                        String uomCode, String status) {}
    record ReservationResult(String status, List<ReservedLine> lines) {}
    record ReleaseRequest(UUID reservationId, String referenceType, UUID referenceId,
                          String idempotencyKey) {}
    record ReleaseResult(String status, List<UUID> releasedReservationIds, BigDecimal releasedQty) {}
}
```

| Khía cạnh | Quy định |
| :--- | :--- |
| `referenceType` | CRM dùng `SALES_ORDER` (SO), `SALES_RETURN` chỉ cho phiếu nhập trả (§2.3) |
| Transaction | **Bắt buộc chạy trong transaction JTA hiện có của caller** (`@Transactional(TxType.MANDATORY)` hoặc join existing); **không** gọi `InventoryTx.requiringNew()`/`QuarkusTransaction.requiringNew()` để đảm bảo thiếu hàng rollback toàn bộ transaction Confirm SO của CRM (EC-03) |
| Đồng thời | Khóa theo thứ tự `skuId` UUID tăng dần; `SELECT FOR UPDATE` trên `stock_balances` theo `(tenantId, warehouseId, skuId, lotId)`; Redis lock nhanh nếu có, nhả sau commit; chống deadlock |
| Idempotency | `idempotencyKey` ổn định (CRM: `so-reserve:<salesOrderId>:<attemptKey>`; retry dùng lại key); key trùng + cùng payload → trả kết quả cũ; key trùng + khác payload → 409 `INV_IDEMPOTENCY_CONFLICT` |
| Nhiều dòng | Tạo 1 `stock_reservations` row cho mỗi dòng (SKU × kho) hoặc cơ chế tương đương; trả danh sách `reservationId` để release chính xác |
| Lỗi thiếu hàng | `ApiException(422, ERR_INSUFFICIENT_AVAILABLE_STOCK)` với `params`: `sku_id`, `warehouse_id`, `available`, `requested`, `alternatives` (danh sách `{warehouse_id, warehouse_code, available_qty}` từ các kho khác trong phạm vi) — CRM transaction rollback, SO không `CONFIRMED` |
| Lỗi khác | 400 `INV_VALIDATION_REQUIRED`; 403 `MODULE_DISABLED_FOR_TENANT`; 404 `INV_SKU_NOT_FOUND`/`INV_WAREHOUSE_NOT_FOUND`/`INV_RESERVATION_NOT_FOUND`; 422 `INV_SERIAL_RESERVE_BLOCKED` (SKU serial), `INV_RESERVATION_ALREADY_CONSUMED`, `INV_PERIOD_CLOSED` |
| Event phát ra (thật) | `inventory.reservation.created`, `inventory.reservation.released` qua `ModuleEventPublisher` trong cùng transaction (như `InventoryOutboxPublisher` hiện hành) |
| Release | Hủy SO khi `delivered_qty == 0`: gọi `release` với `referenceType="SALES_ORDER"`, `referenceId=orderId`, `idempotencyKey="so-release:<orderId>"`; nhả hết lượng còn giữ; trả `releasedQty` để CRM hoàn `Pending Exposure` |
| Module tắt | Fail-closed 403 `MODULE_DISABLED_FOR_TENANT` (`module="inventory"`) |

> **Ghi chú hiện trạng:** `ReservationService.create` hiện dùng `InventoryTx.run(tenantId, ...)` (mở transaction mới) và tạo một `stock_reservations` row theo dòng đầu tiên. Implementation phải bổ sung lớp facade trong `api/` thực thi trong transaction caller (không gọi lại `InventoryTx.requiringNew()`), tách đúng reservation theo từng dòng và giữ nguyên các invariant `qty_released + qty_consumed <= qty_requested`, `status` enum `InventoryReservationStatus`.

### 2.3. `InventoryVoucherApi` (cho RMA `RETURN_IN`)

```java
public interface InventoryVoucherApi {
    ReturnInResult createReturnIn(CreateReturnInRequest request);

    record CreateReturnInRequest(String referenceType, UUID referenceId, String referenceCode,
                                 UUID warehouseId, String idempotencyKey, List<ReturnInLine> lines) {}
    record ReturnInLine(UUID skuId, BigDecimal qty, String uomCode, UUID lotId,
                        List<String> serialNos, String condition) {}
    record ReturnInResult(UUID voucherId, String voucherNo, String voucherType, String status) {}
}
```

| Khía cạnh | Quy định |
| :--- | :--- |
| Mục đích | Tạo phiếu nhập trả **DRAFT** loại `RETURN_IN` với `reference_type = SALES_RETURN`, `reference_code = <rma_no>`, `reference_id = <rma_id>`; **không** tự ghi sổ/không tự post |
| `condition` | `GOOD` (nhập kho chính) hoặc `QUARANTINE` (khu cách ly/QC) — inventory quyết định bin/QC theo cấu hình |
| Transaction | Cùng transaction JTA của lời gọi (MANDATORY) nếu được gọi trong request duyệt RMA? **Chốt:** tạo phiếu DRAFT trong transaction CRM khi RMA chuyển `APPROVED_WAIT_INVENTORY`; nếu inventory không sẵn sàng → lỗi và CRM rollback trạng thái duyệt (tránh RMA duyệt mà không có phiếu) |
| Idempotency | `idempotencyKey = "rma-return-in:<rmaId>"`; trùng → trả voucher cũ |
| Lỗi | 400 `INV_VALIDATION_REQUIRED`; 403 `MODULE_DISABLED_FOR_TENANT`; 404 `INV_SKU_NOT_FOUND`/`INV_WAREHOUSE_NOT_FOUND`; 409 `INV_IDEMPOTENCY_CONFLICT`; 422 `INV_QC_REQUIRED`/`INV_SERIAL_DUPLICATE` nếu SKU serial/lot không hợp lệ |
| Hoàn tất | Thủ kho kiểm đếm/QC và post phiếu trong `inventory`; inventory phát event thật `inventory.voucher.posted` với `voucher_type = RETURN_IN`; CRM chỉ chuyển `STOCK_RECEIVED` khi nhận event này |

### 2.4. Mở rộng payload event `inventory.voucher.posted` (additive — cần triển khai ở `inventory`)

Hiện trạng: `InventoryPostingService.emitEvents` gọi `outbox.publish(tenantId, VOUCHER_POSTED, "VOUCHER", voucherId, "voucher-posted:"+voucherId, payload(tenantId, warehouseId, skuId))` — payload chỉ có `tenant_id`, `warehouse_id`, `sku_id`.

**Đề xuất payload mới (giữ các key cũ, thêm key mới):**

| Key | Kiểu | Bắt buộc | Ý nghĩa |
| :--- | :--- | :---: | :--- |
| `tenant_id` | string UUID | Có | Giữ nguyên (tương thích consumer cũ) |
| `warehouse_id` | string UUID | Có | Giữ nguyên |
| `sku_id` | string UUID | Có | Giữ nguyên (dòng đầu/đại diện) |
| `voucher_id` | string UUID | Có | ID phiếu kho |
| `voucher_no` | string | Có | Số phiếu |
| `voucher_type` | string | Có | `DELIVERY_OUT` / `RETURN_IN` / ... (theo `InventoryVoucherType`) |
| `voucher_status` | string | Có | `POSTED` |
| `reference_type` | string | Không | `SALES_ORDER` / `SALES_RETURN` / ... |
| `reference_id` | string UUID | Không | ID chứng từ nguồn |
| `reference_code` | string | Không | Mã chứng từ nguồn |
| `posted_at` | string ISO-8601 | Có | Thời điểm ghi sổ |
| `lines` | array | Có | Mỗi phần tử `{sku_id, uom_id, base_qty, lot_id, serial_ids, source_line_no}`; `source_line_no` là số dòng trên chứng từ nguồn nếu inventory lưu được, nếu không CRM phân bổ FIFO theo SKU |

- Event `inventory.voucher.reversed` cũng nên bổ sung `voucher_id`, `voucher_no`, `voucher_type`, `reference_type`, `reference_id`, `reversal_of_id`, `reversed_at` (additive).
- **Không** thay đổi tên event; event thật vẫn là `inventory.voucher.posted`/`inventory.voucher.reversed`. CRM **không** tự phát/giả lập event inventory.

---

## 3. Contract Với Module `document-template`

### 3.1. Hiện trạng & quyết định

- Module `document-template` hiện hữu; REST `/api/v1/doctpl/outputs/render`, `/outputs`, `/outputs/{id}/download-url`, `/outputs/{id}/revoke`, `/emails/preview`, `/emails/send`, `/emails`, `/emails/{id}/resend`, `/verify/{token}`; `DocumentVerifyPort` đã công bố; `OutputService`/`EmailService` là service nội bộ.
- Event `doctpl.email.sent` là tên **hiện hành trong manifest lịch sử Sprint 16** (`event_publications`: `doctpl.email.sent`, `doctpl.email.failed`, `doctpl.email.bounced`); đây là tên event đã kiểm chứng trong tài liệu/module hiện hữu, **không** phải tên cũ đã bãi bỏ. Tuy nhiên trong code baseline **chưa thấy** `ModuleEventPublisher.publish` cho event này (chỉ ghi `plg_doctpl_email_logs` + ledger nội bộ `EMAIL_SENT`/`EMAIL_FAILED`). Vì vậy:
  - **Cần xác nhận/bổ sung contract outbox** tại `document-template` khi triển khai: phát `doctpl.email.sent` qua `ModuleEventPublisher` khi `EmailDeliveryStatus` chuyển `SENT`, `idempotencyKey = "doctpl-email-sent:" + emailLogId`; `doctpl.email.failed` tương tự.
  - CRM chỉ lắng nghe event sau khi contract này được bổ sung; không tự ghi bảng doctpl.

### 3.2. Contract đề xuất (`PROPOSED`)

```java
public interface DocumentOutputApi {
    RenderResult render(RenderRequest request);

    record RenderRequest(String entityType, UUID recordId, UUID templateId, Integer templateVersionId,
                         String format, String outputMode, Map<String, Object> mergeData,
                         Map<String, String> runtimeParams, WatermarkMode watermarkMode,
                         String idempotencyKey) {}
    record RenderResult(UUID snapshotId, String documentCode, String format, String status,
                        boolean watermarked, String verifyToken, Instant issuedAt) {}
    enum WatermarkMode { NONE, DRAFT_PENDING_APPROVAL }
}

public interface DocumentEmailApi {
    EmailResult send(SendEmailCommand command);

    record SendEmailCommand(String entityType, UUID recordId, UUID snapshotId, UUID templateId,
                            String language, List<String> to, List<String> cc, List<String> bcc,
                            Map<String, Object> runtimeParams, String idempotencyKey) {}
    record EmailResult(UUID emailLogId, String status, String subject, Instant queuedAt) {}
}
```

| Khía cạnh | Quy định |
| :--- | :--- |
| Dữ liệu trộn | CRM truyền `mergeData` đã chuẩn bị (trường lõi + `custom_fields_data` + dòng chứng từ + milestone) để `document-template` không phải đọc chéo bảng CRM; `mergeData` không chứa dữ liệu ngoài phạm vi chứng từ; không log |
| Template | `templateId` null → `document-template` resolve template theo `entityType` + tenant/branch + ngôn ngữ; CRM chỉ lưu `template_code`/`template_id` gợi ý trong `crm_tenant_settings`/`crm_document_links` |
| Watermark | `DRAFT_PENDING_APPROVAL` cho Quotation/SO có discount chờ duyệt hoặc `Credit Override` chưa `APPROVED`; `NONE` cho bản chính thức; nhãn hiển thị lấy từ i18n/template của doctpl (không gửi chuỗi bản địa trong request) |
| QR Verify | Bản chính thức có QR Verify do doctpl tạo; `verifyToken` trả về trong `RenderResult`; CRM lưu `snapshot_id`/`document_code`, không tự sinh QR |
| Email | `DocumentEmailApi.send` render (nếu `snapshotId` null) + gửi; `idempotencyKey = "crm-email:<entityType>:<recordId>:<templateCode>:<revision>"`; kết quả `QUEUED`/`SENT`/`FAILED`; khi thành công phát `doctpl.email.sent` |
| Danh mục chứng từ | Quotation, Sales Order, Contract B2B (.docx/.pdf), AR Statement + VietQR, RMA; hỗ trợ batch (AR statement) qua doctpl batch nếu cần |
| Drawer | UI mở `?drawer=doc-output&entity=<type>&id=<uuid>&templateId=<id>&format=pdf\|docx\|xlsx`; dữ liệu lấy từ doctpl API + CRM document links |
| Lỗi | Mapping mã doctpl (`DOCTPL_TEMPLATE_NOT_FOUND`, `DOCTPL_OUTPUT_*`, `DOCTPL_EMAIL_*`, `DOCTPL_DRAFT_EXPORT_BLOCKED`, `MODULE_DISABLED_FOR_TENANT`); CRM trả lỗi chuẩn hóa, không lộ stack trace |
| Module tắt | 403 `MODULE_DISABLED_FOR_TENANT` (`module="document-template"`) |

### 3.3. Event CRM tiêu thụ từ `document-template`

| Event | Trạng thái | Payload tối thiểu | CRM xử lý |
| :--- | :--- | :--- | :--- |
| `doctpl.email.sent` | Tên event hiện hành (manifest); **cần bổ sung publish outbox** khi triển khai | `email_log_id`, `snapshot_id`, `source_entity_type`, `source_record_id`, `status`, `sent_at` | `CrmDoctplEmailEventHandler` ghi `crm_email_logs` + `crm_activities` (loại Email) vào Customer 360 Timeline, idempotent theo `event_id` |
| `doctpl.output.issued` | Có trong manifest lịch sử; **cần xác nhận publish** | `snapshot_id`, `document_code`, `source_entity_type`, `source_record_id`, `format`, `issued_at` | Tùy chọn ghi `crm_document_links`/lineage; không chặn luồng chính nếu chưa phát |

---

## 4. Contract Với Module `workflow`

### 4.1. Sử dụng port hiện hữu

- CRM dùng SDK `WorkflowCommandPort` (`Đã tồn tại trong code`):
  - `openInstance(definitionKey, context, idempotencyKey, initiatedBy) → UUID instanceId`;
  - `progress(instanceId) → WorkflowProgressView`;
  - `act(taskId, actor, action, comment, targetStepNodeId, targetUserId)`.
- Mỗi lần mở phiếu duyệt, CRM ghi `crm_workflow_links` (`entity_type`, `entity_id`, `instance_id`, `definition_key`, `trigger_code`, `status`, `requested_by`, `created_at`) trong cùng transaction; `idempotencyKey = "crm-wf:<triggerCode>:<entityType>:<entityId>:<revision>"`.
- **Definition key đề xuất** (lưu trong `crm_tenant_settings`, cần `workflow` có/seed định nghĩa theo tenant):

| Trigger | `definition_key` đề xuất | Entity | Điều kiện |
| :--- | :--- | :--- | :--- |
| Duyệt chiết khấu Quotation/SO vượt ngưỡng | `crm.discount_approval` | `crm_quotations`, `crm_sales_orders` | Discount vượt ngưỡng theo `crm_tenant_settings` |
| Credit Override | `crm.credit_override` | `crm_sales_orders` | Vượt `Remaining Credit` |
| Duyệt RMA | `crm.rma_approval` | `crm_sales_returns` | Mọi RMA (hoặc theo ngưỡng giá trị) |
| Duyệt Hợp đồng | `crm.contract_approval` | `crm_contracts` | Hợp đồng/điều khoản đặc biệt |
| Đảo Phiếu Thu | `crm.payment_reversal` | `crm_payment_receipts` | Maker-Checker |
| Gộp khách hàng | `crm.customer_merge` | `crm_accounts` | Merge Account |
| Thay đổi Credit Limit / Payment Term / Blacklist | `crm.credit_limit_change` | `crm_accounts` | Maker-Checker |
| Chuyển quyền sở hữu hàng loạt | `crm.owner_reassign` | `crm_leads`, `crm_accounts`, `crm_opportunities` | Reassign |

- Nếu definition chưa tồn tại: `WorkflowCommandPort.openInstance` ném lỗi → CRM map thành `409 CRM_WORKFLOW_DEFINITION_MISSING` (params `definition_key`, `trigger_code`), không tạo trạng thái nửa vời (rollback).
- **SoD phía CRM:** trước khi mở/duyệt, `CrmSodGuard` kiểm `actorId` ≠ `owner_employee_id`/maker; Maker-Checker cho Credit Limit/Payment Term/Blacklist/Reversal; `RMA` người tạo/người đề xuất không tự duyệt; Quản lý Chi nhánh chỉ duyệt trong phạm vi chi nhánh; Kiểm toán chỉ đọc. Vi phạm → `403 SOD_VIOLATION` (`params`: `action`, `actor_role`).
- **Callback:** CRM đăng ký `ModuleEventHandler` cho event `workflow.instance.completed` (thật, `Đã tồn tại trong code`): payload hiện có `instance_id`, `outcome`, `source_ref`, `context`, `business_key`, `variables`, `comment`. CRM tìm `crm_workflow_links` theo `instance_id`/`business_key`, cập nhật trạng thái đích idempotent theo `event_id` (`crm_processed_events`), ghi `crm_approval_history`.
- **Trạng thái ánh xạ:** `outcome` của workflow (`APPROVED`/`REJECTED`/...) → trạng thái CRM:

| Entity CRM | Trước duyệt | Sau `outcome=APPROVED` | Sau `outcome=REJECTED` |
| :--- | :--- | :--- | :--- |
| Quotation | `PENDING_APPROVAL` | `APPROVED` (cho phép chuyển SO) | `REJECTED` |
| Sales Order (discount/credit) | `PENDING_APPROVAL` | `APPROVED` → tiếp tục confirm | `REJECTED`/`DRAFT` |
| RMA | `PENDING_APPROVAL` | `APPROVED_WAIT_INVENTORY` (gọi tạo phiếu `RETURN_IN`) | `REJECTED` |
| Contract | `PENDING_APPROVAL` | `ACTIVE`/`DRAFT` theo cấu hình | `REJECTED` |
| Payment Receipt reversal | `REVERSAL_PENDING` | `REVERSED` | giữ `POSTED` |
| Account merge/credit limit | `PENDING_CHANGE` | áp dụng thay đổi + diff | giữ nguyên |

- **4-layer audit:** mọi callback ghi `crm_approval_history` (tầng 1); thay đổi trường nhạy cảm ghi `crm_field_diffs` (tầng 2); cập nhật `crm_lineage_edges` (tầng 3); bút toán công nợ append-only `crm_receivable_ledger` (tầng 4).

---

## 5. Contract Với Module `form`

| Khía cạnh | Quy định |
| :--- | :--- |
| Hiện có | SDK `FormResponseQueryPort` (`findResponse`, `listResponses`, `findFile`, `listFiles` — phân trang `PageResult`); REST `/api/v1/form/**` cho UI/Form Studio |
| Đề xuất (`PROPOSED`) | `FormDefinitionQueryApi` trong `plugins/form/api`: `Optional<FormDefinitionSnapshot> resolveDefinition(String entityType, UUID branchId)`; `FormDefinitionSnapshot(UUID formId, int formVersion, String schemaJson, List<String> systemLockedFields, String scopeLevel)` |
| Phân giải 3 tầng | Branch Override → Tenant Override → System Default; `scopeLevel ∈ {BRANCH, TENANT, SYSTEM}`; `branchId` lấy từ context chi nhánh của bản ghi/người dùng |
| Entity type | `CRM_LEAD`, `CRM_ACCOUNT`, `CRM_CONTACT`, `CRM_OPPORTUNITY`, `CRM_QUOTATION`, `CRM_SALES_ORDER`, `CRM_CONTRACT`, `CRM_RMA`, `CRM_TICKET`, `CRM_CSAT` |
| System locked | Trường lõi (`tax_code`, `credit_limit`, `sku_id`, `qty`, `unit_price`, `discount`, `grand_total`, `phone`, `email`, `owner_id`, `branch_id`, `pipeline_id`, `stage_id`, `expected_amount`, `probability`, `lost_reason`, `order_id`, `serial_no`, `rma_reason`, `priority`, `sla_policy_id`, tùy entity) có `system_locked = true`; không cho xóa/đổi kiểu qua Form Studio |
| Lưu dữ liệu | Mỗi entity CRM có cột `custom_fields_data JSONB` + `form_version VARCHAR(32)`; `crm_form_snapshots` lưu snapshot `form_id`, `form_version`, `schema_json`, `custom_fields_data`, `system_locked_hash`, `entity_type`, `entity_id` để mở lại đúng phiên bản |
| Workflow & table | `custom_fields_data` truyền vào `context` của `WorkflowCommandPort.openInstance` để điều kiện rẽ nhánh; cột động hiển thị/lọc trên `@shared` Sticky Table theo `form_version` |
| Module tắt | `form` tắt → không resolve được form; CRM dùng hệ thống trường lõi mặc định? **Chốt fail-closed:** trả `403 MODULE_DISABLED_FOR_TENANT` (`module="form"`) cho thao tác cần form động; không tự dựng form engine riêng |
| Lỗi | `MODULE_DISABLED_FOR_TENANT`, `CRM_FORM_NOT_FOUND` (nếu entity chưa cấu hình và không có system template), mapping lỗi form |

- Sau khi `form` trả response (public form/CSAT), CRM có thể nhận `form.response.submitted` nếu cần? Hiện `FormResponseService.EVENT_RESPONSE_SUBMITTED = "form.response.submitted"` đã tồn tại; CRM có thể dùng cho CSAT survey submission (đề xuất optional, xác nhận payload khi triển khai). Không bắt buộc cho luồng cốt lõi; CSAT có thể dùng form nội bộ/CRM endpoint.

---

## 6. Contract Với Module `in-app-notification`

- **Hiện trạng:** chưa có consumer event nghiệp vụ; `NotificationService` nội bộ.
- **Đề xuất (`PROPOSED`):** `in-app-notification` bổ sung `CrmNotificationEventHandler implements ModuleEventHandler`:
  - `supports`: các event `crm.lead.sla_warning`, `crm.lead.sla_breached`, `crm.contract.renewal_due`, `crm.receivable.overdue`, `crm.ticket.sla_warning`, `crm.ticket.sla_breached`, `crm.csat.requested`.
  - `handle`: parse payload tối thiểu; tạo notification cho `recipient_user_ids`; nội dung render từ i18n key theo `notification_type` (enum code) + `params` nghiệp vụ; **không** dùng UUID/label kỹ thuật/đoạn copy kỹ thuật trong title/body; idempotent theo `event_id` (unique/dedupe key `crm-notif:<event_id>:<recipientUserId>` hoặc dùng `event_id` + recipient).
  - Payload notification gồm: `notification_type`, `recipient_user_ids` (UUID), `entity_type`, `entity_id`, `entity_code`, `severity` (`INFO`/`WARNING`/`CRITICAL`), `due_at`, `params` (ví dụ `hours_left`, `days_left`, `aging_bucket`, không chứa PII/giá/số lượng/serial/lô).
  - Không log payload; lỗi handler → dispatcher retry/backoff.
- Nếu `in-app-notification` tắt: dispatcher đánh dấu `SKIPPED`; không chặn nghiệp vụ CRM.

---

## 7. `employee` / `org-structure` / `catalog` / Core / Optional

| Module | Port hiện hữu (`Đã tồn tại trong code`) | Cách CRM dùng | Lưu ý |
| :--- | :--- | :--- | :--- |
| `employee` | `EmployeeDirectoryPort`: `findIdentity`, `listIdentities(status,page,size)`, `findIdentityByUserId`, `findIdentityByCode`, `listAssignments`, `findProfile`, `listProfiles` | Map `owner_employee_id`, `approver_employee_id`, nhân viên báo cáo; join tên/mã khi hiển thị; **validate `referrer_employee_id` active/trong phạm vi** và lấy snapshot tên/mã khi lưu Referral; lưu ID tham chiếu, không lưu bản sao làm nguồn sự thật | `pageThrough` khi liệt kê; `profile` có PII — chỉ lấy trường cần, không ghi payload/event/log |
| `org-structure` | `OrganizationDirectoryPort`: `listBranches(status,page,size)`, `listDepartments(status,page,size)` | `branch_id`, `department_id`/`team_id`; phạm vi dữ liệu `Branch/Team`; báo cáo theo chi nhánh | Legacy package `plugins/organization`; `pageThrough` |
| `catalog` | `CatalogQueryPort`: `listVisibleTypes`, `findVisibleTypeByCode`, `listItemsByType(typeId,status,asOf,q,page,size)` | Nguồn khách, ngành nghề, nhóm khách, điều khoản thanh toán, lý do thắng/thua/trả hàng, loại Ticket; dropdown UI | Không fix `size=100`; dùng `PageResult.hasNext()`; tenant row thắng system row |
| Core IAM | `IamDirectoryPort`, `SecurityContextService`, `TenantContext`, `ModuleStatusPort`, `AuditRecorder` | Tenant context, RBAC, data scope, kiểm module đích active, audit Core | Không nhận `tenant_id` từ client |
| `attendance` | API công bố khi cần (chưa có contract chi tiết) | Tùy chọn liên kết check-in/activity nếu tenant bật; không chặn luồng cốt lõi | Không import internal |
| `office-webapp` | API công bố khi cần | Tùy chọn tệp đính kèm văn phòng; không chặn luồng cốt lõi | Không import internal |

---

## 8. Event Catalog CRM Phát Ra (Qua `ModuleEventPublisher` → `module_outbox_events`)

> Quy tắc chung: event name lowercase dot; `source_module = "crm"` (suy từ prefix `crm.` hoặc truyền tường minh); publish **trong transaction nghiệp vụ** để atomic với dữ liệu; `idempotencyKey` ổn định; payload chỉ gồm ID/mã/trạng thái/thời điểm/severity/recipient ids — **không** chứa PII (tên/email/sđt/địa chỉ), giá, số lượng, serial/lô, lý do chi tiết hay đoạn copy kỹ thuật.

| Event | Trigger | Payload tối thiểu | `idempotencyKey` | Consumer |
| :--- | :--- | :--- | :--- | :--- |
| `crm.lead.created` | Tạo Lead | `lead_id`, `lead_code`, `owner_employee_id`, `branch_id`, `source_code` | `crm:lead:created:<leadId>` | (mở rộng/báo cáo) |
| `crm.lead.assigned` | Phân bổ/chuyển owner | `lead_id`, `owner_employee_id`, `assigned_by`, `rule_id` | `crm:lead:assigned:<leadId>:<assignmentSeq>` | (mở rộng) |
| `crm.lead.sla_warning` | Lead gần quá hạn chạm đầu tiên | `lead_id`, `lead_code`, `owner_employee_id`, `recipient_user_ids`, `deadline_at`, `severity` | `crm:lead:sla:warning:<leadId>:<deadlineEpoch>` | `in-app-notification` |
| `crm.lead.sla_breached` | Lead quá hạn SLA | `lead_id`, `lead_code`, `owner_employee_id`, `recipient_user_ids`, `deadline_at`, `severity` | `crm:lead:sla:breached:<leadId>:<deadlineEpoch>` | `in-app-notification` |
| `crm.lead.converted` | Convert 3-trong-1 | `lead_id`, `account_id`, `contact_id`, `opportunity_id`, `performed_by` | `crm:lead:converted:<leadId>` | (mở rộng) |
| `crm.opportunity.stage_changed` | Kéo thả/đổi stage | `opportunity_id`, `pipeline_id`, `from_stage_id`, `to_stage_id`, `changed_by` | `crm:opp:stage:<opportunityId>:<stageHistoryId>` | (mở rộng) |
| `crm.quotation.revised` | Tạo phiên bản mới | `quotation_id`, `from_version_id`, `to_version_id`, `created_by` | `crm:quotation:revised:<quotationId>:<versionNo>` | (mở rộng) |
| `crm.sales_order.confirmed` | Xác nhận SO thành công (giữ hàng OK / Pre-order) | `sales_order_id`, `order_code`, `customer_id`, `mode` (`STOCK_RESERVED`/`BACKORDER`), `confirmed_by` | `crm:so:confirmed:<salesOrderId>` | (mở rộng) |
| `crm.sales_order.cancelled` | Hủy SO thành công | `sales_order_id`, `order_code`, `customer_id`, `cancelled_by` | `crm:so:cancelled:<salesOrderId>` | (mở rộng) |
| `crm.sales_order.delivery_updated` | Nhận `DELIVERY_OUT` cập nhật tiến độ | `sales_order_id`, `order_code`, `status`, `voucher_id` | `crm:so:delivery:<salesOrderId>:<voucherId>` | (mở rộng) |
| `crm.contract.renewal_due` | Hợp đồng sắp hết hạn (30/15/7 ngày) | `contract_id`, `contract_code`, `customer_id`, `owner_employee_id`, `recipient_user_ids`, `end_date`, `days_left` | `crm:contract:renewal:<contractId>:<daysLeft>:<endDate>` | `in-app-notification` |
| `crm.payment.recorded` | Ghi nhận phiếu thu | `receipt_id`, `receipt_code`, `customer_id`, `order_id`, `recorded_by` | `crm:payment:recorded:<receiptId>` | (mở rộng) |
| `crm.receivable.overdue` | Khoản nợ chuyển quá hạn | `customer_id`, `order_id`, `aging_bucket`, `due_date`, `recipient_user_ids` | `crm:receivable:overdue:<orderId>:<agingBucket>:<runDate>` | `in-app-notification` |
| `crm.rma.approved` | RMA được duyệt | `rma_id`, `rma_code`, `sales_order_id`, `method` (`CREDIT_NOTE`/`REFUND`/`EXCHANGE`) | `crm:rma:approved:<rmaId>` | (mở rộng) |
| `crm.rma.stock_received` | Nhận `RETURN_IN` hợp lệ | `rma_id`, `voucher_id`, `received_by_event_id` | `crm:rma:stock_received:<rmaId>` | (mở rộng) |
| `crm.rma.settled` | Ghi nhận giảm nợ/hoàn tiền/đổi hàng | `rma_id`, `settlement_id`, `method` | `crm:rma:settled:<rmaId>` | (mở rộng) |
| `crm.ticket.created` | Tạo Ticket | `ticket_id`, `ticket_code`, `priority`, `sla_policy_id`, `assignee_employee_id` | `crm:ticket:created:<ticketId>` | (mở rộng) |
| `crm.ticket.sla_warning` | SLA đạt 75% | `ticket_id`, `ticket_code`, `recipient_user_ids`, `sla_type`, `deadline_at`, `severity` | `crm:ticket:sla:warning:<ticketId>:<slaType>:<deadlineEpoch>` | `in-app-notification` |
| `crm.ticket.sla_breached` | SLA đạt 100% | `ticket_id`, `ticket_code`, `recipient_user_ids`, `sla_type`, `deadline_at`, `severity` | `crm:ticket:sla:breached:<ticketId>:<slaType>:<deadlineEpoch>` | `in-app-notification` |
| `crm.ticket.closed` | Đóng Ticket | `ticket_id`, `ticket_code`, `closed_by`, `closed_at` | `crm:ticket:closed:<ticketId>` | (mở rộng) |
| `crm.csat.requested` | Gửi khảo sát sau đóng Ticket | `ticket_id`, `csat_response_id`, `customer_id`, `recipient_user_ids`, `channel` | `crm:csat:requested:<ticketId>:<csatResponseId>` | `in-app-notification` (nếu nội bộ) |
| `crm.csat.responded` | Khách gửi CSAT | `csat_response_id`, `ticket_id`, `score` | `crm:csat:responded:<csatResponseId>` | (mở rộng/báo cáo) |

- Không phát event khi transaction rollback (publish cùng transaction; `ModuleEventPublisherImpl` insert row `PENDING` trong transaction; rollback loại bỏ row).
- Publish best-effort theo SDK hiện hành: lỗi publish không làm fail giao dịch nhưng log code; nghiệp vụ chính vẫn phải ghi nhận dữ liệu. Với event quyết định (như `crm.sales_order.confirmed`), implementation cần test outbox row tồn tại sau commit.

---

## 9. Event CRM Tiêu Thụ

| Event nguồn (thật) | Handler CRM | Idempotency | Xử lý |
| :--- | :--- | :--- | :--- |
| `inventory.voucher.posted` (`voucher_type = DELIVERY_OUT`) | `CrmInventoryEventHandler` | `crm_processed_events(tenant_id, event_id)` unique + unique ledger source | Xác định SO theo `reference_type=SALES_ORDER`, `reference_id`; phân bổ `lines[].base_qty` FIFO theo SKU/line_no nếu thiếu `source_line_no`; cộng `delivered_qty`; chuyển `PARTIAL_DELIVERED`/`DELIVERED`; ghi bút toán tăng công nợ vào `crm_receivable_ledger` (append-only); phát `crm.sales_order.delivery_updated` |
| `inventory.voucher.posted` (`voucher_type = RETURN_IN`) | `CrmInventoryEventHandler` | như trên | Xác định RMA theo `reference_type=SALES_RETURN`, `reference_id`; chuyển RMA `APPROVED_WAIT_INVENTORY` → `STOCK_RECEIVED`; gọi settlement (`CREDIT_NOTE`/`REFUND`/`EXCHANGE`); ghi `crm_return_settlements` + bút toán `RETURN_CREDIT` (append-only); chuyển `COMPLETED`; phát `crm.rma.stock_received`/`crm.rma.settled` |
| `inventory.voucher.reversed` | `CrmInventoryEventHandler` | như trên | Ghi nhận đảo phiếu; không tự xóa ledger; tạo bút toán điều chỉnh tham chiếu chứng từ gốc; cập nhật trạng thái giao hàng nếu cần; audit diff |
| `inventory.reservation.created` / `inventory.reservation.released` | `CrmInventoryEventHandler` | như trên | Đối soát trạng thái giữ hàng (log/lineage); nguồn sự thật vẫn là response đồng bộ khi confirm/cancel; không tạo `Pending Exposure` lần hai |
| `workflow.instance.completed` | `CrmWorkflowEventHandler` | `crm_processed_events` | Tìm `crm_workflow_links` theo `instance_id`/`business_key`; áp dụng outcome theo bảng §4; ghi `crm_approval_history`; kích hoạt bước tiếp theo (ví dụ RMA tạo `RETURN_IN`) |
| `doctpl.email.sent` | `CrmDoctplEmailEventHandler` | `crm_processed_events` | Ghi `crm_email_logs` + `crm_activities` (Email) vào Customer 360 Timeline; liên kết `crm_document_links` |
| `doctpl.output.issued` | `CrmDoctplOutputEventHandler` (tùy chọn) | `crm_processed_events` | Ghi `crm_document_links` nếu chưa có; không chặn |

- Handler chạy trong transaction tenant GUC do `ModuleEventDispatcher` mở (`TenantGucTransaction`); `supports` chỉ khớp đúng `event_type` cần thiết; lỗi ném ra để dispatcher tăng `attempts`/backoff.
- `crm_processed_events` lưu `event_id` (unique theo tenant), `event_type`, `source_module`, `aggregate_id`, `processed_at`, `result_code`; chèn trong cùng transaction với effect để chống xử lý trùng khi dispatcher retry.

---

## 10. Ma Trận Transaction & Idempotency

| Nghiệp vụ | Cơ chế | Transaction boundary | Khi lỗi/thiếu | Chống trùng |
| :--- | :--- | :--- | :--- | :--- |
| Kiểm tồn trên Báo giá | Đồng bộ `InventoryAvailabilityApi` | Read trong transaction request (hoặc read-only tx) | Thiếu kho/module tắt → lỗi chuẩn; không lưu cache | Không ghi DB |
| Confirm Sales Order | Đồng bộ `InventoryReservationApi.reserve` **trong cùng JTA** + khóa credit `SELECT FOR UPDATE` | 1 transaction: lock credit snapshot → check remaining → reserve → cập nhật SO `CONFIRMED` → ghi `Pending Exposure`/snapshot → phát event | Thiếu hàng `ERR_INSUFFICIENT_AVAILABLE_STOCK` → rollback cả transaction (EC-03); vượt hạn mức → `CREDIT_OVERRIDE` (workflow) hoặc chặn | `idempotencyKey` reserve ổn định; request confirm idempotent theo trạng thái SO |
| Pre-order/Backorder (Q5 bật) | Không gọi reserve; SO `CONFIRMED_BACKORDER` | Transaction CRM: kiểm credit (không cộng Pending Exposure cho phần chưa giữ) → lưu trạng thái → event; khi hàng về gọi reserve thực tế | Không tạo cam kết ảo; nếu reserve thực tế sau này thiếu → vẫn chờ/điều phối | `idempotencyKey = so-reserve:<orderId>:<releaseAttempt>`; không đánh dấu đã giữ |
| Hủy SO (chưa giao) | Đồng bộ `InventoryReservationApi.release` | Cùng JTA: kiểm `delivered_qty == 0` → release → cập nhật SO `CANCELLED` → hoàn `Pending Exposure` | Nếu `delivered_qty > 0` → 409 `CRM_ORDER_PARTIALLY_DELIVERED`; không hủy ngang | `idempotencyKey=so-release:<orderId>`; trạng thái SO chặn lặp |
| Nhận giao hàng (`DELIVERY_OUT`) | Outbox event inventory → CRM handler | Transaction riêng của dispatcher (tenant GUC) | Retry/backoff; event trùng bỏ qua nhờ `crm_processed_events` | `event_id` + unique ledger `(source_type, source_id, source_line_id, entry_type)` |
| Duyệt Quotation/SO discount hoặc Credit Override | `WorkflowCommandPort.openInstance` (đồng bộ) + callback outbox | Tạo instance + `crm_workflow_links` + trạng thái `PENDING_APPROVAL` cùng transaction request; callback transaction riêng | Workflow thiếu definition/không khả dụng → 409/503 chuẩn, rollback trạng thái | `idempotencyKey=crm-wf:<trigger>:<entity>:<id>:<revision>` |
| Ghi phiếu thu | Transaction CRM: tạo receipt + allocation + ledger append-only + cập nhật credit snapshot | Cùng JTA; khóa `crm_credit_snapshots` theo `customer_id` | Số phân bổ > số dư → 422 `CRM_ALLOCATION_EXCEEDS_RECEIVABLE`; rollback | `idempotencyKey` từ request header/body nếu có; receipt code unique |
| Đảo phiếu thu | Qua workflow duyệt (Maker-Checker) → tạo bút toán điều chỉnh | Transaction riêng sau callback | Chặn nếu thiếu quyền/SoD | `crm_processed_events` event_id; ledger adjustment unique |
| Duyệt RMA → `RETURN_IN` | `WorkflowCommandPort` callback → `InventoryVoucherApi.createReturnIn` | Cùng transaction handler callback: cập nhật RMA `APPROVED_WAIT_INVENTORY` + tạo voucher DRAFT | Inventory lỗi/tắt → rollback, RMA giữ `PENDING_APPROVAL`/báo lỗi | `idempotencyKey=rma-return-in:<rmaId>` |
| Kho nhận hàng RMA (`RETURN_IN`) | Outbox `inventory.voucher.posted` → CRM handler | Transaction handler: `crm_processed_events` → RMA `STOCK_RECEIVED` → settlement + ledger `RETURN_CREDIT` → `COMPLETED` → event | Retry; không ghi giảm nợ trước event | `event_id` + unique ledger `(source_type='RMA', source_id=rma_id, entry_type='RETURN_CREDIT', source_line_id)` |
| Pre-order/Backorder giữ hàng khi hàng về | Gọi `reserve` thực tế | Cùng JTA với chuyển trạng thái giữ hàng | Thiếu hàng vẫn chờ; không ghi nhận đã giữ | `idempotencyKey=so-reserve:<orderId>:<reserveSeq>` |
| Nhắc SLA/Công nợ/Hợp đồng | Outbox event CRM → notification | Transaction job/scheduler CRM phát event; notification xử lý transaction riêng | Dispatcher retry/backoff | `idempotencyKey` theo kỳ/deadline + `event_id` |
| Email/Tài liệu | Đồng bộ `DocumentOutputApi`/`DocumentEmailApi` + outbox `doctpl.email.sent` | Render/email trong transaction request hoặc transaction doctpl; CRM ghi link/log; event được doctpl phát | Nếu doctpl lỗi → lỗi chuẩn, CRM không ghi timeline giả | `idempotencyKey` render/email; `crm_processed_events` event_id |

---

## 11. Lỗi, Retry, DLQ & Quan Sát

- **Outbox Core hiện hữu:** `ModuleEventDispatcher` xử lý `module_outbox_events` với `status ∈ {PENDING, DELIVERED, FAILED, SKIPPED}`, `attempts` tăng khi handler ném lỗi, backoff lũy tiến (`openerp.module-events.base-backoff-seconds` mặc định 5s, `max-backoff-seconds` 300s, `max-attempts` 8), quá ngưỡng → `FAILED` + `last_error_code`; không có hàng đợi ngoài.
- **DLQ:** trạng thái `FAILED` trong `module_outbox_events` là hàng đợi lỗi; vận hành/QA theo dõi `last_error_code` (`HANDLER_ERROR`, `SOURCE_MODULE_DISABLED`, `TARGET_MODULE_DISABLED`, `NO_HANDLER`); không xóa payload khỏi bảng một cách thủ công khi chưa điều tra.
- **Lỗi đồng bộ:** `ApiException` với HTTP status chuẩn + code UPPER_SNAKE_CASE; CRM map lỗi từ port/module khác (giữ `code`, `params`; không bọc lại thành 500 nếu lỗi nghiệp vụ đã chuẩn hóa).
- **Observability:** log có `tenant_id`, `event_type`, `event_id`, `aggregate_id`, `error_code`; không log payload/PII/token; health `/q/health/ready` kiểm PostgreSQL + Redis; metric outbox backlog (PENDING/FAILED) đề xuất bổ sung (nếu chưa có) trong implementation.
- **Fail-closed:** module đích tắt → 403 `MODULE_DISABLED_FOR_TENANT`; DB/GUC lỗi → lỗi request, không fallback dữ liệu khác tenant.

---

## 12. Bảo Mật, Tenant & Không Phá Contract

- Không thay đổi method/path/response hiện hữu của 10 module; phần bổ sung là **additive** (API mới trong package `api/`, payload event thêm key giữ key cũ).
- Mọi interface `api/`/port dùng DTO `record` định kiểu; không trả `@Entity`; không trả `Map<String, Object>` cho response nghiệp vụ; map JSON tường minh khi đi qua REST CRM.
- Mọi contract dùng tenant từ `TenantContext`/`TenantRequestContext`; không tham số `tenantId` từ client; platform admin không dùng để gọi dữ liệu tenant CRM ngoài cơ chế hiện hữu.
- `mergeData`/payload không chứa token/session/PII không cần thiết; `crm_email_logs`/activity Email lưu `subject` nghiệp vụ do người dùng/doctpl trả, không lưu token.
- **Referral (Owner-confirmed 2026-12-22):** validate `referrer_employee_id` qua `EmployeeDirectoryPort` (active + trong phạm vi), `referrer_account_id` qua repository CRM dưới RLS + data scope và không tự giới thiệu chính mình; lưu snapshot `referrer_name`; **không** đưa PII người giới thiệu vào payload outbox/log; **không** có event/ledger/công thức hoa hồng tham chiếu trong Sprint 14.
- Regression bắt buộc khi triển khai: test 10 module hiện hữu + test contract mới (xem `TRACE-S14-001` §Test plan).

---

## 13. Liên Kết

- [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md)
- [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md)
- [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) §1.3–§1.4 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md)
