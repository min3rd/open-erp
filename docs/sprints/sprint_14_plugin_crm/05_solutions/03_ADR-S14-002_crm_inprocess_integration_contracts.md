# ADR-S14-002 — Hợp Đồng Tích Hợp In-Process Giữa Module `crm` Và Các Module Hiện Hữu

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S14-002 / Architecture Decision Record / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23; **bổ sung 1.3 (2026-12-28): caller nội bộ phải binding `task_id` thuộc open workflow link trước `WorkflowCommandPort.act` theo `REV-S14-006` 1.0 §4.2 (`IR-09`, High) / `BUG-841` / `TASK-823`** — không tạo approval mới / `1.3` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2; bản 1.3 bổ sung contract binding `task_id` tại §4.4 theo `IR-09`/`BUG-841`/`TASK-823` — giữ nguyên Gate DES `REV-S14-002` 1.0, không tạo approval mới, không đổi Owner acceptance/QA verdict |
| Đầu vào | Owner decision A 2026-12-22; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 §1.3–§1.4; [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md) 1.0; [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S14-003](./04_ADR-S14-003_workflow_actor_scope_contract.md) 1.1; [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.9; [REV-S14-003](../09_review/03_REV-S14-003_dod_gate.md) 2.0; [REV-S14-006](../09_review/06_REV-S14-006_independent_review_post_fix.md) 1.0 §4.2 (`IR-09`); [BUG-841](../07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md); [TASK-823](../07_items/TASK-823_fix_crm_approval_action_task_binding.md); source `plugins/sdk/.../port/*`, `plugins/inventory/.../api/*`, `plugins/inventory/.../service/{ReservationService,InventoryOutboxPublisher,InventoryPostingService}.java`, `plugins/document-template/.../api/{DocumentOutputApi,DocumentEmailApi,DocumentOutputApiImpl,DocumentEmailApiImpl}.java`, `plugins/document-template/.../{resource,service}/*`, `plugins/crm/.../service/{CrmDocumentService,CrmSettingsService,CrmSodGuard,CrmDataScopeService,CrmWorkflowSupport,CrmContractService,CrmQuotationService,CrmRmaService,CrmReceivableService}.java`, `plugins/crm/.../resource/{CrmDocumentResource,CrmSettingsResource,CrmModuleGuardFilter,CrmContractResource,CrmQuotationResource,CrmRmaResource,CrmReceivableResource}.java`, `plugins/form/.../api/FormDefinitionQueryApiImpl.java`, `src/backend/.../core/event/ModuleEventPublisherImpl.java`, `plugins/crm/web/src/app/components/crm-doc-output-drawer.component.ts` |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md) → [ADR-S14-003](./04_ADR-S14-003_workflow_actor_scope_contract.md). Đọc tiếp: [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) → [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) → [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Chốt nguyên tắc in-process, contract `PROPOSED` cho `inventory`/`document-template`/`form`/`in-app-notification`, event catalog, ma trận transaction và idempotency |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung Referral validate qua `EmployeeDirectoryPort`/CRM data scope, snapshot tên, cấm PII trong outbox và không công thức/ledger hoa hồng; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử. |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: ghi contract additive đã triển khai (`DocumentOutputApi.downloadUrl`/`SignedUrl`, `templateCode` trên `RenderRequest`/`SendEmailCommand`); endpoint additive `POST /api/v1/crm/settings/duplicate-rules` (B4); deviation export CSV-only (XLSX → 400 `CRM_INVALID_ENUM`); contract assumptions thực tế (`GET /price-lists` chưa có `q`, `/reports/receivables-aging` bỏ qua `aging_bucket`, `UpdateLeadRequest` không đổi `status`, `note` chỉ ở submit/accept/convert quotation); đóng `source_module` `doctpl.*` → `document-template` (`TASK-816`/`BUG-824`); `BUG-815` bin-aware reservation Open — Deferred; B3/B4/B5 Pending Owner/Architect; giữ 1.0/1.1 lịch sử |
| 1.3 | 2026-12-28 | `sdlc-architect` | **Bổ sung contract binding `task_id` với open workflow link theo `REV-S14-006` 1.0 §4.2 (`IR-09`, High) / `BUG-841` / `TASK-823`** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: thêm §4.4 quy định caller nội bộ CRM phải xác minh `req.taskId()` là task đang mở (`PENDING`/`IN_PROGRESS`) thuộc `link.workflowInstanceId` của chính entity trước khi gọi `WorkflowCommandPort.act` (helper `CrmWorkflowSupport.requireOpenLinkTask(link, taskId)`; engine không kiểm link); áp cho `CrmContractService.approvalAction`, `CrmQuotationService.approvalAction`, `CrmRmaService.approvalAction`, `CrmReceivableService.reversalAction`; mismatch → 400 `CRM_VALIDATION_FAILED` (`errors[0].field="task_id"`, `code="VALIDATION_INVALID"`); thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; `task_id` null → 400 `VALIDATION_REQUIRED`; không mutate task/entity/link/event/audit; giữ 1.0–1.2 lịch sử |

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
>
> **Trạng thái triển khai 1.2 (`TR-S14-001` 1.2):** `InventoryAvailabilityApi`/`InventoryReservationApi`/`InventoryVoucherApi` đã triển khai in-process và kiểm chứng (`InventoryInProcessApiIntegrationTest` 5/5). Tồn đọng **`BUG-815` (Medium, Open — Deferred theo PM decision 2026-12-23):** kho `bin_mode=SIMPLE` — availability cộng tồn theo bin nhưng reservation chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`; workaround `bin_mode=NONE`; owner `sdlc-developer`; đích Sprint 15 backlog + Architect; không chặn QA Pass (xem §13.6).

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
- Event `doctpl.email.sent` là tên **hiện hành trong manifest lịch sử Sprint 16** (`event_publications`: `doctpl.email.sent`, `doctpl.email.failed`, `doctpl.email.bounced`); đây là tên event đã kiểm chứng trong tài liệu/module hiện hữu, **không** phải tên cũ đã bãi bỏ.
- **Trạng thái 1.2 (đã triển khai + kiểm chứng, `TR-S14-001` 1.2):** `DocumentOutputApi`/`DocumentEmailApi` đã được công bố trong `plugins/document-template/.../api/` (`DocumentOutputApiImpl`/`DocumentEmailApiImpl` gọi `OutputService`/`EmailService`, kiểm `ModuleStatusPort.isActive("document-template")` → 403 `MODULE_DISABLED_FOR_TENANT`, `TenantContext` → 401 `TENANT_CONTEXT_REQUIRED`). `EmailService`/`OutputService` phát outbox `doctpl.email.sent` (khi `SENT`, `idempotencyKey = "doctpl-email-sent:" + emailLogId`) và `doctpl.output.issued` (`idempotencyKey` theo snapshot); sau `TASK-816`/`BUG-824`, `ModuleEventPublisherImpl.sourceModule` map `doctpl.*` → `source_module='document-template'` (xem §13.5). CRM chỉ lắng nghe event, không tự ghi bảng doctpl.

### 3.2. Contract đã triển khai (additive so với bản `PROPOSED` 1.1)

```java
public interface DocumentOutputApi {
    RenderResult render(RenderRequest request);
    SignedUrl downloadUrl(UUID snapshotId, String reason);

    record RenderRequest(String entityType, UUID recordId, UUID templateId, Integer templateVersionId,
                         String format, String outputMode, Map<String, Object> mergeData,
                         Map<String, String> runtimeParams, WatermarkMode watermarkMode,
                         String idempotencyKey, String templateCode) {
        // Constructor 10 tham số cũ delegate templateCode=null (tương thích additive)
    }
    record SignedUrl(String url, Instant expiresAt, long expiresInSeconds, String sha256Hash) {}
    record RenderResult(UUID snapshotId, String documentCode, String format, String status,
                        boolean watermarked, String verifyToken, Instant issuedAt) {}
    enum WatermarkMode { NONE, DRAFT_PENDING_APPROVAL }
}

public interface DocumentEmailApi {
    EmailResult send(SendEmailCommand command);

    record SendEmailCommand(String entityType, UUID recordId, UUID snapshotId, UUID templateId,
                            String language, List<String> to, List<String> cc, List<String> bcc,
                            Map<String, Object> runtimeParams, String idempotencyKey,
                            String templateCode) {
        // Constructor 10 tham số cũ delegate templateCode=null (tương thích additive)
    }
    record EmailResult(UUID emailLogId, String status, String subject, Instant queuedAt) {}
}
```

> Bản 1.1 mô tả các contract này ở trạng thái `PROPOSED`; bản 1.2 ghi nhận đã triển khai thực tế (additive `downloadUrl`/`SignedUrl`/`templateCode`), chi tiết hành vi/lỗi/tải tệp ở §13.1–§13.2.

| Khía cạnh | Quy định |
| :--- | :--- |
| Dữ liệu trộn | CRM truyền `mergeData` đã chuẩn bị (trường lõi + `custom_fields_data` + dòng chứng từ + milestone) để `document-template` không phải đọc chéo bảng CRM; `mergeData` không chứa dữ liệu ngoài phạm vi chứng từ; không log |
| Template | `templateId` null → `document-template` resolve template theo `entityType` + tenant/branch + ngôn ngữ; CRM chỉ lưu `template_code`/`template_id` gợi ý trong `crm_tenant_settings`/`crm_document_links` |
| Watermark | `DRAFT_PENDING_APPROVAL` cho Quotation/SO có discount chờ duyệt hoặc `Credit Override` chưa `APPROVED`; `NONE` cho bản chính thức; nhãn hiển thị lấy từ i18n/template của doctpl (không gửi chuỗi bản địa trong request) |
| QR Verify | Bản chính thức có QR Verify do doctpl tạo; `verifyToken` trả về trong `RenderResult`; CRM lưu `snapshot_id`/`document_code`, không tự sinh QR |
| Email | `DocumentEmailApi.send` render (nếu `snapshotId` null) + gửi; `idempotencyKey = "crm-email:<entityType>:<recordId>:<templateCode>:<revision>"`; kết quả `QUEUED`/`SENT`/`FAILED`; khi thành công phát `doctpl.email.sent` |
| Danh mục chứng từ | Quotation, Sales Order, Contract B2B (.docx/.pdf), AR Statement + VietQR, RMA; hỗ trợ batch (AR statement) qua doctpl batch nếu cần |
| Drawer | UI mở `?drawer=doc-output&entity=<type>&id=<uuid>&templateId=<id>&format=pdf\|docx\|xlsx`; dữ liệu lấy từ doctpl API + CRM document links |
| Tải tệp | `DocumentOutputApi.downloadUrl(snapshotId, reason)` trả `SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)` (signed URL HMAC/TTL + download ledger); `CrmDocumentService.downloadUrl` trả `SignedUrlDto(url, expires_at)`; UI tải bằng `HttpClient` blob + `Authorization` từ `SESSION_TOKEN_KEY` (không token trên URL/history); lỗi 401/403/404/410 |
| Lỗi | Mapping mã doctpl (`DOCTPL_TEMPLATE_NOT_FOUND`, `DOCTPL_OUTPUT_*`, `DOCTPL_EMAIL_*`, `DOCTPL_DRAFT_EXPORT_BLOCKED`, `MODULE_DISABLED_FOR_TENANT`); CRM trả lỗi chuẩn hóa, không lộ stack trace |
| Module tắt | 403 `MODULE_DISABLED_FOR_TENANT` (`module="document-template"`) |

### 3.3. Event CRM tiêu thụ từ `document-template`

| Event | Trạng thái | Payload tối thiểu | CRM xử lý |
| :--- | :--- | :--- | :--- |
| `doctpl.email.sent` | Tên event hiện hành (manifest); **đã bổ sung publish outbox** khi triển khai (`EmailService`); `source_module='document-template'` sau `TASK-816`/`BUG-824` (các dòng lịch sử trước fix vẫn `core`, không backfill) | `email_log_id`, `snapshot_id`, `source_entity_type`, `source_record_id`, `status`, `sent_at` | `CrmDoctplEmailEventHandler` ghi `crm_email_logs` + `crm_activities` (loại Email) vào Customer 360 Timeline, idempotent theo `event_id`; QA `BUG-824` Verified (probe-824 15/15) |
| `doctpl.output.issued` | Tên event thật trong code (`OutputService`/`CrmDoctplEventHandler.OUTPUT_ISSUED`); **đã phát outbox**; `source_module='document-template'` sau `TASK-816`/`BUG-824` | `snapshot_id`, `document_code`, `source_entity_type`, `source_record_id`, `format`, `issued_at` | Ghi `crm_document_links`/lineage nếu chưa có; không chặn luồng chính; QA kiểm render mới → document link + processed event |

---

## 4. Contract Với Module `workflow`

### 4.1. Sử dụng port hiện hữu

- CRM dùng SDK `WorkflowCommandPort` (`Đã tồn tại trong code`):
  - `openInstance(definitionKey, context, idempotencyKey, initiatedBy) → UUID instanceId`;
  - `progress(instanceId) → WorkflowProgressView`;
  - `act(taskId, actor, action, comment, targetStepNodeId, targetUserId)`.
- **Binding `task_id`–open workflow link (1.3 — `IR-09`/`BUG-841`/`TASK-823`):** trước khi gọi `WorkflowCommandPort.act`, caller nội bộ CRM **phải xác minh** `taskId` là task đang mở (`PENDING`/`IN_PROGRESS`) thuộc workflow instance của open link của chính entity (`link.workflowInstanceId`); `WorkflowCommandPort.act`/`WorkflowEngineService.act` **không** thay thế kiểm tra này. Chi tiết tại §4.4.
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

### 4.4. Binding `task_id` Với Open Workflow Link — Trách Nhiệm Caller (1.3 — `IR-09`/`BUG-841`/`TASK-823`)

> Nguồn: `REV-S14-006` 1.0 §4.2 (`IR-09`, High); `BUG-841` (#208); `TASK-823` (#209); ngày 2026-12-28. Đồng bộ `DES-API-S14-001` 1.3 §5.18 và đính chính `ADR-S14-003` 1.1 D-05. Bản 1.3 chỉ cập nhật contract (chưa khẳng định code đã sửa/QA đã retest); không tạo approval mới.

| Hạng mục | Quy định |
| :--- | :--- |
| Quy định bắt buộc | Trước khi gọi `WorkflowCommandPort.act` (qua `CrmWorkflowSupport.act`), caller nội bộ CRM phải xác minh `ApprovalActionRequest.task_id` là task đang mở (`PENDING` hoặc `IN_PROGRESS`) thuộc workflow instance của open link của **chính entity đang xử lý** (`link.workflowInstanceId`); không tin `task_id` từ client |
| Giới hạn của engine | `WorkflowCommandPort.act` → `WorkflowEngineService.act` chỉ kiểm task thuộc tenant, trạng thái task, `actor ∈ assignees ∪ candidates`, self-approval (`initiator != actor`) và điều kiện action; engine **không** biết entity/link CRM nào và **không** thay thế kiểm tra binding ở caller. Không đổi chữ ký `WorkflowCommandPort.act`/`WorkflowResource` trong phạm vi 1.3 |
| Helper đề xuất | `CrmWorkflowSupport.requireOpenLinkTask(CrmWorkflowLink link, UUID taskId)` — dùng `progress(link.workflowInstanceId)`/`pendingTaskId(tenantId, entityType, entityId)` để xác nhận task tồn tại trong instance và ở trạng thái `PENDING`/`IN_PROGRESS` |
| Nhánh lỗi (fail-closed, 4xx trước mọi mutation) | `task_id == null` → 400 `CRM_VALIDATION_FAILED` (`errors[0].field="task_id"`, `code="VALIDATION_REQUIRED"`); không có open link hoặc `progress` null/không có task → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` (fail-closed); task không thuộc `link.workflowInstanceId`/không tồn tại/không mở → **400 `CRM_VALIDATION_FAILED`** với `errors[0].field="task_id"`, `errors[0].code="VALIDATION_INVALID"`; không thêm mã lỗi mới; không mutate task/entity/link/audit/event/outbox |
| Phạm vi áp dụng (4 service/endpoint) | `CrmContractService.approvalAction` (`POST /contracts/{id}/approval-action`, entityType `CONTRACT`); `CrmQuotationService.approvalAction` (`POST /quotations/{id}/approval-action`, `QUOTATION`); `CrmRmaService.approvalAction` (`POST /sales-returns/{id}/approval-action`, `RMA`); `CrmReceivableService.reversalAction` (`POST /payment-receipts/{id}/reversal-action`, `PAYMENT_RECEIPT`). Gọi sau khi có `link` OPEN (từ `findOpenLink`) và trước `workflows.act`; có thể đặt trước hoặc sau khối SoD theo thứ tự implementation hiện có, miễn 4xx trước mọi mutation (SoD vẫn `403 SOD_VIOLATION`) |
| Happy path | `task_id` đúng task mở của entity + actor hợp lệ + SoD pass → 200 như hiện hữu (gọi `workflows.act`, callback/`completeLink`/đổi trạng thái/audit/event giữ nguyên; `idempotency_key` giữ nguyên) |
| Kiểm chứng | Integration test PostgreSQL 16 + Redis 7 thật (không H2/mock DB) cho cả 4 endpoint: task khác của chính caller (caller là assignee/candidate) → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`) và snapshot task hai workflow/entity/link/event/audit không đổi; cross-role `BRANCH_MANAGER` dùng task RMA duyệt contract và `CFO` dùng task contract duyệt RMA → 400; task đúng → 200; `task_id` null → `VALIDATION_REQUIRED`; thiếu link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; QA retest cập nhật cùng `TR-S14-001` (> 1.9); independent reviewer xác nhận lại `IR-09` |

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
- **Trạng thái triển khai 1.2 (`TR-S14-001` 1.2):** `FormDefinitionQueryApi`/`FormDefinitionQueryApiImpl` đã triển khai; `FormDefinitionQueryContractsIntegrationTest` 5/5, `CrmFormIntegrationTest` 2/2; schema 8 entity `CRM_*` trả 200; snapshot `crm_form_snapshots` ghi đủ. **B3 (Pending Owner/Architect):** tầng `scope_level=SYSTEM` hiện là form `PUBLISHED` tenant-visible (row theo tenant), **chưa có global cross-tenant row**; `AC-22` đạt qua TENANT/BRANCH + `system_locked_fields` + snapshot. Nếu Owner/Architect yêu cầu global cross-tenant row thì cần thiết kế riêng (xem §13.7).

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

## 13. Đồng Bộ Triển Khai Thực Tế & Mục Mở (1.2 — `TR-S14-001` 1.2 QA Pass)

> Nguồn: triển khai thực tế + `TR-S14-001` 1.2 (QA Pass, 34/34 AC, 143/143 backend test, 58/58 static, 83 ảnh mới) + `REV-S14-003` 1.3. Bản 1.2 chỉ **đồng bộ tài liệu thiết kế** với thực tế; không tạo approval mới, không thay đổi Gate DES `REV-S14-002` 1.0, không đổi trạng thái Owner acceptance/closure (Owner vẫn "Chưa nghiệm thu").

### 13.1. `DocumentOutputApi.downloadUrl` + tải tệp an toàn

| Khía cạnh | Thực tế đã triển khai / kiểm chứng |
| :--- | :--- |
| Contract | `DocumentOutputApi.downloadUrl(UUID snapshotId, String reason)` → `SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)`; `DocumentOutputApiImpl` gọi `requireActive()`/`requireTenant()` rồi `OutputService.downloadUrl` (signed URL HMAC/TTL + download ledger) |
| CRM REST | `POST /api/v1/crm/documents/{id}/download-url` → `SignedUrlDto(url, expires_at)`; giữ 403 `MODULE_DISABLED_FOR_TENANT` khi `document-template` tắt; 404 `CRM_DOCUMENT_NOT_FOUND` khi snapshot/link không tồn tại hoặc ngoài scope |
| UI | Drawer `doc-output` tải qua `HttpClient` blob + `Authorization: Bearer` lấy từ `SESSION_TOKEN_KEY` (`CrmApiService.downloadSignedDocument`); **không** đưa token lên URL/history; map lỗi 401/403/404/410 |
| Signed URL | TTL 300s; lỗi 401 `UNAUTHORIZED`/`DOCTPL_SIGNED_URL_INVALID`, 403, 404, **410 `DOCTPL_SIGNED_URL_EXPIRED`** sau hết hạn |
| Kiểm chứng | QA `signed.*` 6/6 (no-auth 401, tampered sig/exp 401, unknown token 401, invalid bearer 401, other-role same tenant 200), `signed-expiry.mjs` 200 → 410 expired; `document.*` 25/25; `CrmDocumentApiIntegrationTest` 4/4; PDF 4 loại glyph dấu 11/11, DejaVuSans Type0 |

### 13.2. `templateCode` additive trên `RenderRequest`/`SendEmailCommand`

- `RenderRequest`/`SendEmailCommand` thêm field cuối `String templateCode`; constructor 10 tham số cũ giữ nguyên delegating `templateCode=null` → tương thích source/binary với consumer cũ.
- `DocumentOutputApiImpl.render`/`DocumentEmailApiImpl.send`: khi `templateId`/`snapshotId` không xác định template, resolve theo `templateCode` (trim) nếu có; nếu `templateCode=null` → resolve theo `entity_type`/document type mặc định (200 nếu có template active); CRM gửi `template_code` cho mã thật hoặc `template_code: null` + `template_id: <uuid>` khi giá trị là UUID (`BUG-825`).
- QA: `email.default-no-template-200`, `email.template-id-only-200`, `render.template-id-only-200`, `render.template-id-only-link-no-uuid` (`template_code=(null)`), chọn mã `QA_BAO_GIA` → 200; `BUG-825` Verified (probe-825 10/10); `DocumentTemplateContractsIntegrationTest` 9/9.

### 13.3. Endpoint additive `POST /api/v1/crm/settings/duplicate-rules` (B4)

- **Ngoài DES-API §5.14 bản 1.1**; additive, không thay đổi endpoint hiện hữu; **B4 vẫn Pending Owner/Architect** (backlog) — ghi nhận đúng contract đã triển khai:

| Hạng mục | Giá trị thực tế (`CrmSettingsResource`/`CrmSettingsService`/`CrmSettingsDtos`) |
| :--- | :--- |
| Method/Path | `POST /api/v1/crm/settings/duplicate-rules` (cùng nhóm `GET /settings/duplicate-rules`, `PUT /settings/duplicate-rules/{id}`) |
| Auth/permission/tenant | Tenant Bearer; `@RequirePermission("crm:settings:manage")`; module `crm` tắt → 403 `MODULE_DISABLED_FOR_TENANT`; tenant từ `TenantContext`, RLS |
| Request | `CreateDuplicateRuleRequest` `{ "field_code": "TAX_CODE\|PHONE\|EMAIL", "mode": "WARN\|BLOCK", "applies_to": "LEAD\|ACCOUNT\|BOTH", "is_active": true\|false (tùy chọn, mặc định true) }` |
| Response | Single 200: `{ success: true, code: "CRM_DUPLICATE_RULE_CREATED", message: "Duplicate rule created.", params: {}, data: { id, field_code, mode, applies_to, is_active, created_at, updated_at } }` (`DuplicateRuleDto`, snake_case `@JsonProperty`) |
| Validation | Thiếu/sai enum → 400 `CRM_INVALID_ENUM` (`errors[{field, code: VALIDATION_INVALID_ENUM, params:{allowed}}]`) hoặc 400 `CRM_VALIDATION_FAILED` (`VALIDATION_REQUIRED` khi thiếu field/bỏ trống `field_code`/`mode`/`applies_to`); `field_code` không đổi khi update (`UpdateDuplicateRuleRequest` chỉ `mode`/`applies_to`/`is_active`) |
| Trùng lặp | Unique `(tenant_id, field_code, applies_to)`; trùng → 409 `CRM_DUPLICATE_RULE_EXISTS`; update id không tồn tại/khác tenant → 404 `CRM_DUPLICATE_RULE_NOT_FOUND` |
| SoD/audit | `CrmSodGuard.requireNotAuditor` → 403 `SOD_VIOLATION` (`action=DUPLICATE_RULE_CREATE\|DUPLICATE_RULE_UPDATE`, `actor_role=AUDITOR`); ghi `crm_field_diffs` (`entity_type=DUPLICATE_RULE`, `field_name=rule`, reason `CREATE`/`UPDATE`) |
| Idempotency/event | Không có `idempotency_key`; chống trùng bằng unique constraint; không phát outbox event |

### 13.4. Deviation export CSV-only (so với DES-API §5.13)

- Thực tế: `POST /api/v1/crm/reports/export`, `POST /api/v1/crm/receivables/aging/export`, `POST /api/v1/crm/audit/export` chỉ chấp nhận `format=CSV` (mặc định `CSV` khi bỏ trống); giá trị khác kể cả `XLSX` → 400 `CRM_INVALID_ENUM` (`params.allowed=["CSV"]`); tải file qua `GET .../export/{token}` (`text/csv`, `Content-Disposition: attachment`, `Cache-Control: no-store`).
- DES-API §5.13 bản 1.1 ghi `XLSX/CSV` → **deviation**; `AC-16` vẫn đạt (QA test CSV Pass); `XLSX` ghi `Not Run/Deviation`; **backlog Architect/BA** (không tự mở rộng scope).

### 13.5. `source_module` của outbox `doctpl.*` — đã đóng (`TASK-816`/`BUG-824`)

- Trước fix: `ModuleEventPublisherImpl.sourceModule` chỉ map theo `ModuleKey.value()` (`document-template.`), nên `doctpl.email.sent`/`doctpl.output.issued` bị gán `source_module='core'`; `CrmDoctplEventHandler.supports()` false → không ghi `crm_email_logs`/activity `EMAIL`.
- Đã đóng: `ModuleEventPublisherImpl.sourceModule` map prefix `doctpl.` → `ModuleKey.DOCUMENT_TEMPLATE.value()` = `document-template`, giữ fallback `core` cho event ngoài module; `CrmDoctplEventHandler` (`OUTPUT_ISSUED="doctpl.output.issued"`, `EMAIL_SENT="doctpl.email.sent"`) xử lý idempotent qua `crm_processed_events` + `source_event_id` (activity `EMAIL`/`EMAIL_SENT` trên Customer 360 Timeline). Tên event thật trong code/`TR-S14-001` 1.2 là **`doctpl.output.issued`** (không phải `doctpl.output.rendered`).
- QA `BUG-824` Verified: email mới qua drawer → outbox `source_module='document-template'` `DELIVERED`, `crm_processed_events` 1 dòng, `crm_email_logs` `SENT`, activity `EMAIL`/`EMAIL_SENT`; replay không nhân đôi; `doctpl.output.issued` render mới → document link + processed event; Core `ModuleOutboxDispatcherTest` 3/3, CRM `CrmOutboxIdempotencyIntegrationTest` 4/4. Các dòng lịch sử trước fix vẫn `core` (không backfill).

### 13.6. `BUG-815` — bin-aware reservation (Open — Deferred, Medium)

- Kho `bin_mode=SIMPLE`: `InventoryAvailabilityApi` cộng tồn theo bin nhưng `InventoryReservationApi`/`ReservationService.reserveInCurrentTransaction` chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`; `StockReservation` hiện chưa có `bin_id`.
- PM decision 2026-12-23: **Open — Deferred** (Sprint 15 backlog + Architect), workaround `bin_mode=NONE` (mặc định khi tạo kho qua API), owner `sdlc-developer`, **không chặn QA Pass** (Medium, có workaround; `AC-09` Pass với ghi chú). Hướng xử lý tương lai: bin-aware reservation hoặc đồng nhất availability/reservation + chặn cấu hình không hỗ trợ giữ hàng.

### 13.7. Mục Pending Owner/Architect & ghi chú đồng bộ

| Mục | Trạng thái | Nội dung |
| :--- | :---: | :--- |
| B3 — form `SYSTEM` tier | **Pending Owner/Architect** | `scope_level=SYSTEM` là form `PUBLISHED` tenant-visible, chưa có global cross-tenant row; `AC-22` đã triển khai/kiểm qua TENANT/BRANCH + system locked fields + snapshot + schema `CRM_*` 200. Nếu cần global cross-tenant row: câu hỏi mở cho Owner/Architect, không tự quyết định. |
| B4 — duplicate-rules endpoint | **Pending Owner/Architect** | Endpoint additive ngoài DES-API §5.14 (xem §13.3); cần Owner/Architect chốt bổ sung vào contract chính thức hoặc giữ backlog. |
| B5 — RLS production seeder global role | **Pending Owner/Architect/vận hành** | Seed global role `tenant_id IS NULL` dưới FORCE RLS: local datasource là superuser; production cần datasource owner/BYPASSRLS hoặc phương án migration/DBA. Không thay đổi thiết kế RLS fail-closed (`openerp_app` NOSUPERUSER NOBYPASSRLS, không owner). |
| XLSX export | **Deviation/backlog Architect/BA** | CSV-only; xem §13.4. |
| Route `DEV-S14-ROUTE-01` | **Deviation/backlog Architect/Core guard** | Xem `DES-UI-S14-001` 1.2 §2.4; không sửa Core. |
| QA / Gate | Đã kiểm chứng | `TR-S14-001` 1.2 Pass (34/34 AC, 0 Critical/High mở, 143/143 backend, 58/58 static, 83 ảnh mới); `REV-S14-003` 1.3 PM Gate DoD PASS; **Owner acceptance vẫn "Chưa nghiệm thu"**, independent reviewer Pending; không tạo approval mới. |

### 13.8. Contract assumptions / deviation thực tế (không che giấu)

| # | Điểm | Thực tế triển khai | Ảnh hưởng |
| :---: | :--- | :--- | :--- |
| 1 | `GET /api/v1/crm/price-lists` | Chưa có tham số `q`; filter hiện có `applies_to`, `is_active`, `customer_id`, `tier`, `branch_id`, `valid_on` | UI/tests không gửi `q`; nếu cần tìm kiếm bảng giá → backlog (không chặn AC) |
| 2 | `GET /api/v1/crm/reports/receivables-aging` | Nhận `as_of`, `branch_id`; bỏ qua `aging_bucket` (không phải param) | Filter theo rổ tuổi nợ dùng `/receivables/aging/customers`; report tổng hợp 5 rổ |
| 3 | `UpdateLeadRequest` | Không có `status`; chuyển trạng thái qua `/assign`, `/convert`, `/disqualify` | Đúng thiết kế state machine; UI dùng action tương ứng |
| 4 | `note` quotation | Chỉ có ở `SubmitQuotationRequest`/`AcceptQuotationRequest`/`ConvertQuotationRequest`; không có cột DB | Ghi nhận trong luồng/audit nếu có; không kỳ vọng lưu cột `note` |

---

## 14. Liên Kết

- [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](./02_ADR-S14-001_crm_module_11_modular_monolith.md)
- [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md)
- [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) · [REV-S14-003](../09_review/03_REV-S14-003_dod_gate.md) · [TASK-816](../07_items/TASK-816_crm_qa_retest_defect_fixes_round2.md) · [BUG-815](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [BUG-824](../07_items/BUG-824_crm_email_outbox_timeline_activity_missing.md) · [BUG-825](../07_items/BUG-825_crm_doc_output_drawer_uuid_template_code_422.md)
- [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) §1.3–§1.4 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md)
