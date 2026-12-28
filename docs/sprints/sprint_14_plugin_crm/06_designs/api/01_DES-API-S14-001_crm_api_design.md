# DES-API-S14-001 — Thiết Kế API `/api/v1/crm` (4 Khuôn Mẫu, Contract, In-Process & Test Matrix)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S14-001 / Thiết kế API Contract / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23; **bổ sung 1.3 (2026-12-28): contract binding `task_id` phải là task mở thuộc open workflow link của entity cho 4 endpoint approval-action theo `REV-S14-006` 1.0 §4.2 (`IR-09`, High) / `BUG-841` / `TASK-823`**; **bổ sung 1.4 (2026-12-28): ghi chú carry-over Sprint 15 — `BUG-815`/`TASK-824` bin-aware inventory contract (§5.19.1/§6), `BUG-832`/`TASK-825` idempotency aging (§5.9/§5.19.2), `BUG-836`/`TASK-827` wording merge AC-21 (§5.3/§5.19.3), `BUG-837`/`TASK-828` build note (§5.19.4)** — không tạo approval mới / `1.4` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2; bản 1.3 bổ sung contract binding `task_id` cho 4 endpoint approval-action (`IR-09`/`BUG-841`/`TASK-823`); bản 1.4 ghi chú thiết kế carry-over Sprint 15 (`BUG-815`/`BUG-832`/`BUG-836`/`BUG-837`, `TASK-824..828`) — giữ nguyên Gate DES `REV-S14-002` 1.0, không tạo approval mới, không đổi Owner acceptance/QA verdict; chưa khẳng định code/QA đã chạy |
| Đầu vào | [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (+ 3.1 đồng bộ văn bản AC-21); [ANL-S14-001](../../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1; [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1; [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4; [ADR-S14-003](../../05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.1; [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.9; [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) 2.0; [REV-S14-005](../../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 §3.4 (`IR-05`/`IR-06`); [REV-S14-006](../../09_review/06_REV-S14-006_independent_review_post_fix.md) 1.0 §4.2 (`IR-09`); [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md); [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md); [BUG-836](../../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md); [BUG-837](../../07_items/BUG-837_host_dist_tailwind_deviation.md); [BUG-841](../../07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md); [TASK-823](../../07_items/TASK-823_fix_crm_approval_action_task_binding.md); [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md); [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md); [TASK-827](../../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md); [TASK-828](../../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md); `.agents/rules/api_standards.md`; source `plugins/sdk/.../api/*`, `plugins/sdk/.../port/WorkflowCommandPort.java`, `plugins/inventory/.../resource/*`, `plugins/inventory/.../service/{InventoryAvailabilityApiImpl,InventoryReservationApiImpl,ReservationService,InventoryInProcessSupport,InventoryPostingService}.java`, `plugins/crm/.../service/{CrmSlaService,CrmReceivableService,CrmAccountService,CrmDocumentService,CrmSettingsService,CrmReportService,CrmAuditQueryService,CrmWorkflowSupport,CrmContractService,CrmQuotationService,CrmRmaService}.java`, `plugins/document-template/.../api/{DocumentOutputApi,DocumentEmailApi,DocumentOutputApiImpl,DocumentEmailApiImpl}.java`, `plugins/crm/.../resource/{CrmDocumentResource,CrmSettingsResource,CrmModuleGuardFilter,CrmContractResource,CrmQuotationResource,CrmRmaResource,CrmReceivableResource}.java`, `plugins/crm/.../dto/{CrmDocumentDtos,CrmSettingsDtos,CrmLeadDtos,CrmQuotationDtos}.java`, `core/api/ErrorCode.java`, `core/enums/ResponseKey.java`, `core/module/ModuleAccessFilter.java`, `core/event/ModuleEventPublisherImpl.java` |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) → [ADR-S14-003](../../05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) → [DES-ARCH-S14-001](../architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) → [DES-DB-S14-001](../db/01_DES-DB-S14-001_crm_database_design.md). Đọc tiếp: [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) → [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Thiết kế chuẩn response/DTO/enum/error, list query contract, endpoint inventory nhóm A–P, contract in-process, test matrix PostgreSQL/Redis thật |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung `ReferrerType`, DTO/field Referral cho Lead/Account, mã lỗi Referral, filter/validate/audit, quy tắc convert Lead; thêm §1.5 ma trận 9 vai trò × permission × data scope (3 vai trò mới CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán); bỏ nhãn Pending; PM Gate DES PASS có điều kiện, independent reviewer Pending |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới: bổ sung §5.17 (additive `POST /api/v1/crm/settings/duplicate-rules` B4; deviation export CSV-only so với §5.13; contract assumptions `GET /price-lists` chưa có `q`, `/reports/receivables-aging` bỏ qua `aging_bucket`, `UpdateLeadRequest` không đổi `status`, `note` chỉ ở submit/accept/convert quotation; `DocumentOutputApi.downloadUrl`/`SignedUrl`; `templateCode` additive); cập nhật §5.14/§5.16/§6/§7 (kết quả thực tế 143/143 backend test, 34/34 AC Pass); giữ 1.0/1.1 lịch sử |
| 1.3 | 2026-12-28 | `sdlc-architect` | **Bổ sung contract binding `task_id` cho 4 endpoint approval-action theo `REV-S14-006` 1.0 §4.2 (`IR-09`, High) / `BUG-841` / `TASK-823`** — không tạo approval mới: thêm §5.18 (caller CRM phải xác minh `task_id` là task mở `PENDING`/`IN_PROGRESS` thuộc open workflow link của chính entity trước `WorkflowCommandPort.act`; helper `CrmWorkflowSupport.requireOpenLinkTask(link, taskId)`; mismatch → 400 `CRM_VALIDATION_FAILED` `errors[0].field="task_id"` `code="VALIDATION_INVALID"`; thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` fail-closed; không mutate gì; happy path 200 giữ nguyên); cập nhật 4 dòng endpoint §5.6/§5.8/§5.9/§5.10, error catalog §3.2 (`CRM_WORKFLOW_LINK_NOT_FOUND`), §6 `WorkflowCommandPort`; giữ 1.0–1.2 lịch sử; không ghi QA Pass/không đổi Owner acceptance |
| 1.4 | 2026-12-28 | `sdlc-architect` | **Ghi chú thiết kế carry-over Sprint 15 (`BUG-815`/`TASK-824`, `BUG-832`/`TASK-825`, `BUG-836`/`TASK-827`, `BUG-837`/`TASK-828`)** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: thêm §5.19 (tổng hợp quyết định carry-over), cập nhật §5.3 dòng `POST /accounts/{id}/merge` theo câu chữ `AC-21`/`CONF-S14-001` 3.1 (`sourceOpen > 0 && approvedLink == null`), ghi chú §5.7 confirm/reserve bin-aware, §5.9 aging evaluate idempotent, §6 in-process inventory contract (không đổi method/path/DTO/enum/response/error code), bổ sung §7.5 test matrix carry-over; giữ 1.0–1.3 lịch sử; chưa khẳng định code/QA đã chạy |

> **Trạng thái 1.2:** nội dung §1–§6 giữ nguyên **thiết kế nền** của bản 1.1 (mọi endpoint/`code`/DTO là contract được thiết kế trước Gate DES); các điểm **đã triển khai thực tế**, additive, deviation và contract assumptions được đồng bộ tại **§5.17** và **§7.4** theo `TR-S14-001` 1.2 (QA Pass). Gate DES `REV-S14-002` 1.0 giữ nguyên; không tạo approval mới; Owner acceptance vẫn "Chưa nghiệm thu".

> **Trạng thái 1.3 (2026-12-28):** bổ sung **§5.18** và cập nhật 4 dòng approval-action (§5.6/§5.8/§5.9/§5.10) theo `REV-S14-006` 1.0 §4.2 (`IR-09`, High) / `BUG-841` / `TASK-823`: `task_id` trong `ApprovalActionRequest` của 4 endpoint (`contracts/{id}/approval-action`, `quotations/{id}/approval-action`, `sales-returns/{id}/approval-action`, `payment-receipts/{id}/reversal-action`) phải là task đang mở (`PENDING`/`IN_PROGRESS`) thuộc workflow instance của open link của chính entity; caller CRM xác minh trước `WorkflowCommandPort.act`, engine không thay thế kiểm tra này. Bản 1.3 chỉ cập nhật contract tài liệu (chưa khẳng định code đã sửa/QA đã retest); QA retest cập nhật cùng `TR-S14-001` (> 1.9) và independent reviewer xác nhận lại `IR-09`; không tạo approval mới, không đổi Gate DES/`REV-S14-002`, không đổi Owner acceptance, không ghi QA Pass.

---

## 1. Chuẩn Chung Bắt Buộc

### 1.1. Prefix, auth, tenant & permission

| Hạng mục | Quy định |
| :--- | :--- |
| Prefix | `/api/v1/crm` cho toàn bộ resource CRM |
| Auth | Tenant Bearer token (JWT) qua `TenantGucFilter` (`Đã tồn tại trong code`); session/tenant lấy từ token đã xác thực — **không** nhận `tenant_id` từ body/query/header |
| Module gate | `ModuleAccessFilter` map package `com.vn9melody.openerp.plugins.crm.resource` → `ModuleKey.CRM`; module `INACTIVE`/thiếu row → HTTP 403 `MODULE_DISABLED_FOR_TENANT` (`params: {module: "crm"}`), không chạy service, không lộ dữ liệu |
| Permission | Mọi endpoint có `@RequirePermission("crm:...")` (63 mã tại `ADR-S14-001` §4); product permission trong `ModuleRegistry`; thiếu quyền → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (`params.permission`) theo filter hiện hữu |
| Data Scope | `OWN / TEAM / BRANCH / ALL` áp ở service/repository sau auth theo ma trận 9 vai trò tại §1.5; permission chỉ kiểm chức năng. Scope không lấy từ query; hệ thống tự xác định từ `SecurityContextService` + `org-structure` + `owner_employee_id`/`branch_id`/`team_id`; Kiểm toán chỉ đọc; Quản lý Chi nhánh chỉ trong `BRANCH`; referrer employee/account cũng phải nằm trong phạm vi caller (xem §1.5/§3) |
| Idempotency | Endpoint tạo/xác nhận nhạy cảm nhận `idempotency_key` (body) hoặc `Idempotency-Key` header; trùng key cùng payload → trả kết quả cũ; khác payload → 409 |
| Response HTTP | Thành công 200/201 (theo endpoint, vẫn dùng 4 khuôn mẫu); lỗi 400/401/403/404/409/422/503; **không** 500 cho dữ liệu/filter/enum sai |
| Cache | API dữ liệu CRM `Cache-Control: no-store` (hoặc no-store cho dữ liệu tài chính); không cache response người dùng trong shared proxy |
| URL frontend | Mọi URL frontend trong backend dùng `@ConfigProperty(name = "openerp.frontend.url", defaultValue = "https://openerp.9ms.io.vn") String frontendUrl`; **cấm hardcode** (dùng cho link chứng từ/CSAT/verify nếu có) |
| Không lộ kỹ thuật | Lỗi/params không chứa tiếng Việt; UI map i18n theo `code`; không trả stack trace; `params` không chứa token/secret |

### 1.2. Bốn khuôn mẫu phản hồi (bắt buộc 100%)

1. **Single:** `{ "success": true, "code": "CRM_...", "message": "English technical text", "params": {}, "data": { ... } }`.
2. **Paginated:** `data: { "items": [...], "page": 0, "size": 100, "total_items": 0, "total_pages": 0 }` — chỉ dùng `items`/`page`/`size`/`total_items`/`total_pages` (cấm `content`, `total_elements`, `records`, `total`).
3. **List (không phân trang):** `data: { "items": [...] }` — cho danh mục nhỏ/cấu hình.
4. **Error:** `{ "success": false, "code": "CRM_...", "message": "English technical text", "params": {...}, "errors": [{ "field": "email", "code": "VALIDATION_REQUIRED", "params": {} }], "timestamp": "2026-12-22T10:00:00Z" }` — `errors[].field` có thể `null` cho lỗi nghiệp vụ chung; **cấm** chuỗi tiếng Việt trong `errors`/`message`.

### 1.3. DTO, `ResponseKey` & JSON snake_case

- Service/Resource trả DTO `record` định kiểu mạnh; **cấm** `Map<String, Object>` cho response nghiệp vụ; `Map<String,Object>` chỉ dùng cho `mergeData`/`runtime_params`/`custom_fields_data` dạng dữ liệu động có kiểm soát.
- Mọi key payload dùng enum `ResponseKey`/`CrmResponseKey` (không string literal); mọi field DTO dùng `@JsonProperty("snake_case")` tường minh, kể cả nested (`items`, `created_at`, `updated_at`, `documents`...).
- Frontend model/interface dùng đúng wire key snake_case (không đổi tên qua lớp trung gian); đồng bộ với `@shared/models`. Enum Java ↔ enum TypeScript 1-1.

| Backend DTO field | `@JsonProperty` wire key | UI model property (TS) | Kiểu |
| :--- | :--- | :--- | :--- |
| `leadCode` | `lead_code` | `lead_code` | string |
| `phoneNormalized` | `phone_normalized` | `phone_normalized` | string |
| `ownerEmployeeId` | `owner_employee_id` | `owner_employee_id` | string (UUID) |
| `status` | `status` | `status` | enum string |
| `slaDeadlineAt` | `sla_deadline_at` | `sla_deadline_at` | ISO-8601 |
| `referrerType` | `referrer_type` | `referrer_type` | enum string (`NONE`/`EMPLOYEE`/`CUSTOMER`/`OTHER`) |
| `referrerEmployeeId` | `referrer_employee_id` | `referrer_employee_id` | UUID string (nullable) |
| `referrerAccountId` | `referrer_account_id` | `referrer_account_id` | UUID string (nullable) |
| `referrerName` | `referrer_name` | `referrer_name` | string (nullable; bắt buộc khi `OTHER`) |
| `referrerPhone` | `referrer_phone` | `referrer_phone` | string (nullable) |
| `referrerNote` | `referrer_note` | `referrer_note` | string (nullable) |
| `referrerDisplay` | `referrer_display` | `referrer_display` | string read-only (tên + mã; fallback snapshot) |
| `creditLimit` / `remainingCredit` | `credit_limit` / `remaining_credit` | `credit_limit` / `remaining_credit` | string decimal (BigDecimal serialize) |
| `grandTotal` | `grand_total` | `grand_total` | string decimal |
| `deliveredQty` | `delivered_qty` | `delivered_qty` | string decimal |
| `customFieldsData` | `custom_fields_data` | `custom_fields_data` | object JSONB |
| `formVersion` | `form_version` | `form_version` | string |
| `createdAt` / `updatedAt` | `created_at` / `updated_at` | `created_at` / `updated_at` | ISO-8601 |
| `totalItems` / `totalPages` | `total_items` / `total_pages` | `total_items` / `total_pages` | integer |

- Tiền/chiết khấu/số lượng dùng `BigDecimal`; serialize dạng string decimal (không float/double) để tránh sai số; UI format theo locale bằng i18n/pipe, không tự tính lại tổng nguồn.
- `ResponseKey`/`CrmResponseKey` không dùng làm key truy cập dữ liệu/DB (chỉ cho payload/annotation); dữ liệu truy cập qua entity/repository định kiểu.

### 1.4. Enum Java ↔ TypeScript ↔ i18n (1-1)

> Java enum đặt tại `plugins/crm/.../enums`; TypeScript đặt tại `src/frontend/shared/enums/crm.enum.ts` (dùng chung Web/Mobile); i18n key `enum.crm.<enum_snake>.<value_snake>` trong `vi.json`/`en.json` (và dictionary module). Giá trị Java ghi đúng `name()`.

| Enum Java / TS | Giá trị | Nguồn |
| :--- | :--- | :--- |
| `LeadStatus` | `NEW`, `CONTACTED`, `QUALIFIED`, `UNQUALIFIED`, `CONVERTED`, `RECLAIMED` | `crm_leads.status` |
| `ReferrerType` | `NONE`, `EMPLOYEE`, `CUSTOMER`, `OTHER` | `crm_leads.referrer_type`, `crm_accounts.referrer_type` |
| `OpportunityStatus` | `OPEN`, `WON`, `LOST` | `crm_opportunities.status` |
| `PipelineStageType` | `OPEN`, `WON`, `LOST` | `crm_pipeline_stages.stage_type` |
| `QuotationStatus` | `DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `SENT`, `ACCEPTED`, `REJECTED`, `EXPIRED`, `SUPERSEDED`, `CANCELLED`, `CONVERTED` | `crm_quotations.status` |
| `SalesOrderStatus` | `DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `CONFIRMED`, `CONFIRMED_BACKORDER`, `PARTIAL_DELIVERED`, `DELIVERED`, `CANCELLED`, `CLOSED_REMAINING`, `CLOSED` | `crm_sales_orders.status` |
| `ConfirmationMode` | `STOCK_RESERVED`, `BACKORDER` | `crm_sales_orders.confirmation_mode` |
| `ContractStatus` | `DRAFT`, `PENDING_APPROVAL`, `ACTIVE`, `EXPIRING_SOON`, `EXPIRED`, `TERMINATED`, `REJECTED` | `crm_contracts.status` |
| `MilestoneStatus` | `PLANNED`, `DUE`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED` | `crm_payment_milestones.status` |
| `PaymentReceiptStatus` | `DRAFT`, `PENDING_APPROVAL`, `POSTED`, `REVERSAL_PENDING`, `REVERSED`, `CANCELLED` | `crm_payment_receipts.status` |
| `PaymentMethod` | `CASH`, `BANK_TRANSFER`, `OTHER` | `crm_payment_receipts.payment_method` |
| `ReceivableEntryType` | `ORDER_DELIVERED`, `RETURN_CREDIT`, `PAYMENT`, `REVERSAL`, `ADJUSTMENT`, `OPENING` | `crm_receivable_ledger.entry_type` |
| `RmaStatus` | `DRAFT`, `PENDING_APPROVAL`, `REJECTED`, `APPROVED_WAIT_INVENTORY`, `STOCK_RECEIVED`, `COMPLETED`, `CANCELLED` | `crm_sales_returns.status` |
| `RmaMethod` | `CREDIT_NOTE`, `REFUND`, `EXCHANGE` | `crm_sales_returns.method` |
| `ReturnCondition` | `GOOD`, `QUARANTINE` | `crm_sales_return_lines.condition` |
| `TicketPriority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` | `crm_support_tickets.priority` |
| `TicketStatus` | `NEW`, `OPEN`, `IN_PROGRESS`, `WAITING_CUSTOMER`, `RESOLVED`, `CLOSED`, `CANCELLED` | `crm_support_tickets.status` |
| `SlaState` | `ON_TRACK`, `WARNING`, `BREACHED`, `PAUSED`, `CLOSED` | `crm_support_tickets.sla_state` |
| `SlaEventType` | `FIRST_RESPONSE_DUE_SET`, `RESPONSE_LOG`, `PAUSE`, `RESUME`, `WARNING_75`, `BREACH_100`, `ESCALATE`, `CLOSE`, `REOPEN` | `crm_ticket_sla_events.event_type` |
| `CsatStatus` | `PENDING`, `SENT`, `RESPONDED`, `EXPIRED`, `CANCELLED` | `crm_csat_responses.status` |
| `CsatChannel` | `IN_APP`, `EMAIL`, `PUBLIC_FORM`, `PHONE` | `crm_csat_responses.channel` |
| `ActivityType` | `CALL`, `MEETING`, `EMAIL`, `NOTE`, `CHECK_IN`, `STATUS_CHANGE`, `SYSTEM`, `DIRECT_SALES` | `crm_activities.activity_type` |
| `CrmEntityType` | `LEAD`, `ACCOUNT`, `CONTACT`, `OPPORTUNITY`, `QUOTATION`, `SALES_ORDER`, `CONTRACT`, `RMA`, `TICKET` | `crm_activities.entity_type`, audit |
| `AgingBucket` | `CURRENT`, `DAYS_1_30`, `DAYS_31_60`, `DAYS_61_90`, `OVER_90` | Báo cáo tuổi nợ |
| `AssignmentStrategy` | `ROUND_ROBIN`, `TERRITORY` | `crm_lead_assignment_rules.strategy` |
| `DuplicateField` | `TAX_CODE`, `PHONE`, `EMAIL` | `crm_duplicate_rules.field_code` |
| `DuplicateMode` | `WARN`, `BLOCK` | `crm_duplicate_rules.mode` |
| `DuplicateScope` | `LEAD`, `ACCOUNT`, `BOTH` | `crm_duplicate_rules.applies_to` |
| `WatermarkMode` | `NONE`, `DRAFT_PENDING_APPROVAL` | `crm_document_links.watermark_mode` |
| `DocumentType` | `QUOTATION`, `SALES_ORDER`, `CONTRACT`, `AR_STATEMENT`, `RMA`, `OTHER` | `crm_document_links.document_type` |
| `ApprovalDecision` | `SUBMIT`, `APPROVE`, `REJECT`, `REQUEST_CHANGES`, `DELEGATE`, `ESCALATE` | `crm_approval_history.decision` |
| `LineageRelation` | `CONVERTED_TO`, `REVISED_FROM`, `QUOTED_TO`, `ORDERED_FROM`, `RESERVED_BY`, `DELIVERED_BY`, `INVOICED_BY`, `PAID_BY`, `RETURNED_BY`, `SETTLED_BY`, `DOCUMENTED_BY`, `TICKET_FOR`, `CSAT_FOR` | `crm_lineage_edges.relation` |
| `DataScope` | `OWN`, `TEAM`, `BRANCH`, `ALL` | Phân quyền dữ liệu (không nhận từ client) |

### 1.5. Ma Trận Vai Trò — Quyền Chức Năng & Data Scope (Owner-confirmed 2026-12-22)

> Danh sách permission đầy đủ 63 mã tại `ADR-S14-001` §4. Mọi vai trò đều có `crm:workspace:read` để vào workspace. `TENANT_OWNER`/`TENANT_ADMIN` nhận toàn bộ 63 mã qua `ModulePermissionSeeder` như 10 module hiện hữu. Ba vai trò hệ thống mới **`CFO`**, **`BRANCH_MANAGER`**, **`AUDITOR`** được seed idempotent; các role code nghiệp vụ còn lại (`TELESALES`, `SALES_REP`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `CS_STAFF`, `CRM_ADMIN`) được ensure/seed với mapping mặc định dưới đây (không nới quyền hệ thống role khác ngoài mapping đã duyệt). Data Scope áp ở `CrmDataScopeService` sau auth; workflow/DOA vẫn chặn theo ngưỡng & SoD bất kể permission.

| Vai trò (role code) | Quyền chính (ngoài `crm:workspace:read`) | Data Scope mặc định | Giới hạn / SoD |
| :--- | :--- | :--- | :--- |
| Telesales / Marketing (`TELESALES`) | `lead:read`, `lead:manage`, `lead:import`, `account:read`, `contact:read`, `activity:read`, `activity:manage`, `task:read`, `task:manage` | `OWN` (Lead được giao/chiến dịch; Account read-only nếu được chia sẻ) | Không convert/assign/duyệt; không sửa Account/tài chính/settings; không xem audit toàn tenant |
| Nhân viên Kinh doanh (`SALES_REP`) | `lead:read/manage/convert`, `account:read/manage`, `contact:read/manage`, `opportunity:read/manage/stage-move`, `pipeline:read`, `price-list:read`, `quotation:read/manage/revise`, `sales-order:read/manage/confirm/cancel`, `contract:read`, `payment:read`, `receivable:read`, `credit-limit:read`, `rma:read/manage`, `ticket:read/manage`, `activity:read/manage`, `task:read/manage`, `report:read`, `document:read`, `document:output` | `OWN` (Own/Shared; không xuyên Team/Branch) | Không có `quotation:approve`, `credit-override:approve`, `rma:approve`, `contract:approve`, `payment:reverse`, `credit-limit:manage`, `settings:manage`, `audit:read`; không tự duyệt chứng từ mình tạo/là owner (SoD); không tính hoa hồng |
| Trưởng nhóm / Quản lý Kinh doanh (`SALES_MANAGER`) | Quyền Sales Rep + `lead:assign`, `account:reassign`, `quotation:approve`, `credit-override:approve`, `sales-order:close-remaining`, `report:export`, `audit:read` | `TEAM` (nhân sự/nhóm do `org-structure`; không xuyên chi nhánh) | Chỉ duyệt trong ngưỡng DOA & Team; không duyệt ngoài scope, không sửa AR/payment/settings; actor ≠ owner/maker |
| Quản lý Chi nhánh (`BRANCH_MANAGER`) — **mới** | Quyền Sales Manager + `contract:approve`, `rma:approve`, `ticket:assign`, `ticket:close`, `receivable:read`, `settings:read`, `sla:read` | `BRANCH` (`branch_id` thuộc chi nhánh; không xuyên chi nhánh) | Chỉ duyệt trong phạm vi chi nhánh + ngưỡng DOA; **không** `credit-limit:manage`, `payment:record`, `payment:reverse`, `settings:manage` (tenant config chỉ khi Tenant admin ủy quyền riêng); actor ≠ owner/maker |
| Kế toán Công nợ (`AR_ACCOUNTANT`) | `account:read`, `contact:read`, `opportunity:read`, `quotation:read`, `sales-order:read`, `contract:read`, `payment:read/record/allocate`, `receivable:read/export`, `credit-limit:read/manage`, `credit-override:approve`, `rma:read/settle`, `ticket:read`, `csat:read`, `activity:read`, `task:read`, `report:read/export`, `audit:read`, `document:read`, `settings:read` | `BRANCH` mặc định; `ALL` khi được cấp quyền tenant-level rõ ràng | Maker-Checker: `credit-limit:manage` là maker, checker phải khác actor; không có `payment:reverse` (CFO), không tạo/sửa Lead/Quotation/SO, không settings manage |
| CFO / Kế toán trưởng (`CFO`) — **mới** | `workspace:read` + `lead:read`, `account:read`, `contact:read`, `opportunity:read`, `pipeline:read`, `price-list:read`, `quotation:read`, `sales-order:read`, `contract:read`, `payment:read`, `receivable:read/export`, `credit-limit:read/manage`, `rma:read`, `ticket:read`, `sla:read`, `csat:read`, `activity:read`, `task:read`, `report:read/export`, `settings:read`, `audit:read`, `document:read/output`; duyệt: `quotation:approve`, `contract:approve`, `credit-override:approve`, `rma:approve`, `rma:settle`, `payment:reverse` | `ALL` (toàn tenant theo permission) | Không tạo/sửa giao dịch trực tiếp (không manage/confirm/record); duyệt cuối theo DOA; actor ≠ maker/owner; không tick duyệt thay người khác; không `settings:manage` mặc định |
| Nhân viên CSKH / Bảo hành (`CS_STAFF`) | `account:read`, `contact:read`, `sales-order:read`, `contract:read`, `rma:read/manage`, `ticket:read/manage/close`, `csat:read/manage`, `sla:read`, `activity:read/manage`, `task:read/manage`, `report:read`, `document:read` | `OWN` (Ticket/Khách hàng được phân công) | Không `rma:approve/settle`, không duyệt/credit/payment/settings; không sửa Account tài chính |
| Kiểm toán (`AUDITOR`) — **mới** | Chỉ đọc/export: toàn bộ `:read` CRM (`workspace:read`, `lead:read`, `account:read`, `contact:read`, `opportunity:read`, `pipeline:read`, `price-list:read`, `quotation:read`, `sales-order:read`, `contract:read`, `payment:read`, `receivable:read`, `credit-limit:read`, `rma:read`, `ticket:read`, `sla:read`, `csat:read`, `activity:read`, `task:read`, `report:read`, `settings:read`, `audit:read`, `document:read`) + `receivable:export`, `report:export` | `ALL` read-only | Không có bất kỳ permission ghi/duyệt/manage/confirm/settle/record/reverse/import/convert/output nào; mọi truy cập audit ghi Core audit log nếu có; export chỉ bằng chứng kiểm toán, không sửa dữ liệu |
| Quản trị Hệ thống CRM (`CRM_ADMIN`) | Toàn bộ 63 mã `crm:*` (cấu hình Pipeline, Guardrails, Duplicate, Lead routing, SLA, Bảng giá, workflow definitions, Pre-order/Backorder, CSAT, Tenant config) | `ALL` (toàn tenant) | Là role nghiệp vụ quản trị module; **không** thay IAM/platform admin; vẫn bị DOA/SoD chặn tự duyệt; không có quyền module ngoài CRM nếu không được cấp |

- **Quy tắc Referral theo vai trò:** người tạo/sửa Lead/Account cần `lead:manage`/`account:manage`; khi chọn người giới thiệu `EMPLOYEE`, nhân viên phải active và thuộc phạm vi tổ chức của caller (`OWN/TEAM`: cùng team hoặc chính mình; `BRANCH`: cùng branch; `ALL`: toàn tenant); khi chọn `CUSTOMER`, Account phải cùng tenant, thuộc data scope của caller và không phải chính Account đó; đọc `referrer_*` cần quyền read tương ứng của Lead/Account. Không có permission/endpoint/bảng hoa hồng.
- **Ghi chú seed/test:** `ModulePermissionSeeder` (hoặc seeder CRM gọi sau khi seed permission) upsert role hệ thống mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` và mapping role mặc định theo bảng trên; `TENANT_OWNER`/`TENANT_ADMIN` giữ all 63; test role/permission/data scope trên PostgreSQL & Redis thật (không mock DB) và không làm đổi quyền 10 module cũ.

---

## 2. `CrmResponseKey` & Bảng Field Backend ↔ UI (Trọng Tâm)

- Tạo `CrmResponseKey` (enum/constant trong `plugins/crm/.../api` hoặc bổ sung `ResponseKey` SDK/Core nếu dùng chung) chứa toàn bộ key `snake_case`; DTO dùng `@JsonProperty(CrmResponseKey.Json.X)`.
- Key dùng chung hiện hữu (`USER_ID`, `STATUS`, `BRANCH_ID`, `CREATED_AT`...) tái sử dụng `ResponseKey`; key mới thêm vào `CrmResponseKey`.

| DTO tiêu biểu | Trường chính (JSON snake_case) | Ghi chú hiển thị UI |
| :--- | :--- | :--- |
| `LeadListItemDto` / `LeadDetailDto` | `id`, `lead_code`, `name`, `company_name`, `phone`, `email`, `tax_code`, `source_code`, `owner_employee_id`, `owner_display` (tên + mã), `branch_id`, `branch_display`, `status`, `sla_deadline_at`, `referrer_type`, `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`, `referrer_display`, `created_at`, `updated_at`, `custom_fields_data`, `form_version` | `referrer_display` = tên + mã (nhân viên/khách) hoặc `referrer_name`; fallback snapshot + nhãn i18n khi referrer ngừng hoạt động; UI không hiển thị UUID thô, không có khu vực hoa hồng |
| `AccountDetailDto` / `AccountListItemDto` | `id`, `account_code`, `name`, `customer_type`, `parent_account_id`, `parent_display`, `tax_code`, `phone`, `email`, `tier`, `payment_term_code`, `credit_limit`, `credit_limit_unlimited`, `currency_code`, `owner_employee_id`, `branch_id`, `team_id`, `status`, `referrer_type`, `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`, `referrer_display`, `custom_fields_data`, `form_version`, `created_at`, `updated_at` | Tiền dạng string decimal; `credit_limit_unlimited` hiển thị nhãn riêng; `AccountListItemDto` mang `referrer_type`/`referrer_display` cho cột bảng; `referrer_display` fallback snapshot |
| `OpportunityListItemDto` | `id`, `opportunity_code`, `name`, `account_id`, `account_display`, `pipeline_id`, `stage_id`, `stage_name`, `expected_amount`, `currency_code`, `probability`, `weighted_amount`, `expected_close_date`, `status`, `lost_reason_code`, `owner_employee_id`, `branch_id` | `weighted_amount` tính server; Kanban nhóm theo stage |
| `QuotationDetailDto` | `id`, `quotation_no`, `account_id`, `opportunity_id`, `status`, `current_version_id`, `currency_code`, `grand_total`, `valid_until`, `owner_employee_id`, `source_type`, `source_ref_id`, `versions` (summary), `lines` (version hiện tại) | Version `v1` chỉ đọc khi `SUPERSEDED`; `grand_total` server |
| `SalesOrderDetailDto` | `id`, `order_no`, `account_id`, `quotation_id`, `contract_id`, `status`, `confirmation_mode`, `currency_code`, `subtotal`, `discount_total`, `tax_total`, `grand_total`, `delivered_amount`, `lines` (line summary gồm `delivered_qty`, `qty`), `confirmed_at`, `cancelled_at`, `expected_delivery_date`, `custom_fields_data`, `form_version` | Không lộ reservation ID kỹ thuật ra copy; hiển thị trạng thái giao hàng theo dòng |
| `CreditSnapshotDto` | `account_id`, `credit_limit`, `credit_limit_unlimited`, `open_receivable`, `pending_exposure`, `remaining_credit`, `currency_code`, `as_of` | Tooltip nghiệp vụ giải thích số dư/hạn mức |
| `ReceivableLedgerEntryDto` | `id`, `entry_type`, `entry_date`, `due_date`, `debit_amount`, `credit_amount`, `currency_code`, `order_id`, `rma_id`, `receipt_id`, `source_type`, `source_id`, `description`, `created_at` | Append-only; không có nút sửa/xóa |
| `SalesReturnDetailDto` | `id`, `rma_no`, `order_id`, `account_id`, `status`, `method`, `reason_code`, `restocking_fee`, `accepted_return_amount`, `inventory_voucher_id`, `stock_received_at`, `exchange_order_id`, `lines` (summary), `created_at` | Trạng thái chờ kho hiển thị rõ; không giảm nợ trước `STOCK_RECEIVED` |
| `TicketListItemDto` / `TicketDetailDto` | `id`, `ticket_code`, `account_id`, `order_id`, `serial_no`, `subject`, `priority`, `status`, `assignee_employee_id`, `sla_policy_id`, `sla_state`, `first_response_due_at`, `resolution_due_at`, `paused_total_seconds`, `closed_at`, `custom_fields_data`, `form_version` | Đồng hồ SLA hiển thị theo giờ làm việc; `paused_total_seconds` |
| `Paginated<T>` | `items`, `page`, `size`, `total_items`, `total_pages` | 4 khuôn mẫu; `size` mặc định UI 100 |

- Không đưa các trường kỹ thuật (`reservation_id` thô, `workflow_instance_id`, `event_id`, UUID nội bộ) vào copy UI; có thể trả trong DTO audit/technical fields nhưng UI không hiển thị thô; mọi tham chiếu hiển thị tên/mô tả kèm mã.

---

## 3. Error Catalog CRM & Mapping i18n

### 3.1. Quy ước mã

- Success code: `CRM_<RESOURCE>_<ACTION>_SUCCESS` (ví dụ `CRM_LEAD_LIST_SUCCESS`, `CRM_LEAD_GET_SUCCESS`, `CRM_LEAD_CREATED`, `CRM_LEAD_UPDATED`, `CRM_LEAD_ARCHIVED`, `CRM_SALES_ORDER_CONFIRMED`, `CRM_RMA_SETTLED`); UPPER_SNAKE_CASE; mỗi code có key i18n `crm.success.<code_lower_snake>` trong `vi.json`/`en.json`.
- Error code: `CRM_*` (UPPER_SNAKE_CASE) + mã dùng chung Core/SDK (`MODULE_DISABLED_FOR_TENANT`, `IAM_PERMISSION_DENIED_FUNCTIONAL`, `UNAUTHORIZED`, `TENANT_CONTEXT_REQUIRED`, `VALIDATION_*`, `SOD_VIOLATION`). i18n key `crm.error.<code_lower_snake>` (trừ mã dùng chung lấy dictionary Core/SDK). **Không** đặt tiếng Việt trong `errors`/`message`; không đưa route/permission key/UUID/stack trace vào copy i18n.

### 3.2. Danh sách mã lỗi chính

| HTTP | `code` | Khi nào | `params` / `errors` gợi ý | i18n key |
| :---: | :--- | :--- | :--- | :--- |
| 400 | `VALIDATION_FAILED` / `CRM_VALIDATION_FAILED` | Thiếu/sai field request | `errors[{field, code: VALIDATION_REQUIRED/VALIDATION_INVALID_ENUM/...}]` | `crm.error.validation_failed` |
| 400 | `CRM_INVALID_PAGE_SIZE` | `size` ngoài `20/50/100/200` | `params.allowed=[20,50,100,200]` | `crm.error.invalid_page_size` |
| 400 | `CRM_UNSUPPORTED_SORT` | sort ngoài allowlist | `params.field` | `crm.error.unsupported_sort` |
| 400 | `CRM_INVALID_ENUM` | filter enum/path enum sai | `errors[{field, code: VALIDATION_INVALID_ENUM, params:{allowed:[...]}}]` | `crm.error.invalid_enum` |
| 400 | `CRM_REFERRER_INVALID` | Referrer sai kiểu/shape (`NONE` còn field, `OTHER` thiếu tên, `EMPLOYEE`/`CUSTOMER` thiếu/không tồn tại/ngừng hoạt động) | `errors[{field, code: VALIDATION_..., params:{reason: NOT_FOUND/INACTIVE/INVALID_SHAPE}}]` (không chuỗi bản địa) | `crm.error.referrer_invalid` |
| 401 | `UNAUTHORIZED` / `TENANT_CONTEXT_REQUIRED` | Thiếu token/tenant context | `{}` | Core i18n |
| 403 | `MODULE_DISABLED_FOR_TENANT` | Module `crm` hoặc module đích tắt | `module` | Core i18n |
| 403 | `IAM_PERMISSION_DENIED_FUNCTIONAL` | Thiếu permission `crm:*` | `permission` | Core i18n |
| 403 | `SOD_VIOLATION` | Vi phạm SoD (tự duyệt/tự chuyển quyền/self-approve) | `action`, `actor_role` | `crm.error.sod_violation` |
| 403 | `CRM_DATA_SCOPE_DENIED` | Ngoài phạm vi `OWN/TEAM/BRANCH/ALL` (gồm referrer employee/account ngoài phạm vi) | `scope` | `crm.error.data_scope_denied` |
| 404 | `CRM_LEAD_NOT_FOUND` | Lead không tồn tại/không thuộc tenant/scope | `lead_id` (không hiển thị thô UI) | `crm.error.lead_not_found` |
| 404 | `CRM_ACCOUNT_NOT_FOUND` | Account không tồn tại/scope | `account_id` | `crm.error.account_not_found` |
| 404 | `CRM_CONTACT_NOT_FOUND` | Contact không tồn tại | `contact_id` | `crm.error.contact_not_found` |
| 404 | `CRM_OPPORTUNITY_NOT_FOUND` | Opportunity không tồn tại | `opportunity_id` | `crm.error.opportunity_not_found` |
| 404 | `CRM_QUOTATION_NOT_FOUND` | Quotation/version không tồn tại | `quotation_id`/`version_id` | `crm.error.quotation_not_found` |
| 404 | `CRM_SALES_ORDER_NOT_FOUND` | SO không tồn tại | `sales_order_id` | `crm.error.sales_order_not_found` |
| 404 | `CRM_CONTRACT_NOT_FOUND` | Hợp đồng không tồn tại | `contract_id` | `crm.error.contract_not_found` |
| 404 | `CRM_PAYMENT_RECEIPT_NOT_FOUND` | Phiếu thu không tồn tại | `receipt_id` | `crm.error.payment_receipt_not_found` |
| 404 | `CRM_RMA_NOT_FOUND` | RMA không tồn tại | `rma_id` | `crm.error.rma_not_found` |
| 404 | `CRM_TICKET_NOT_FOUND` | Ticket không tồn tại | `ticket_id` | `crm.error.ticket_not_found` |
| 404 | `CRM_CSAT_NOT_FOUND` | CSAT không tồn tại | `csat_id` | `crm.error.csat_not_found` |
| 404 | `CRM_FORM_NOT_FOUND` | Không có form cho entity type 3 tầng | `entity_type` | `crm.error.form_not_found` |
| 404 | `CRM_DOCUMENT_NOT_FOUND` / `CRM_EMAIL_NOT_FOUND` | Link/tài liệu/email không tồn tại | `document_id`/`email_id` | `crm.error.document_not_found` |
| 409 | `CRM_DUPLICATE_BLOCKED` | Trùng MST/SĐT/Email ở mode `BLOCK` | `errors[{field, code: CRM_DUPLICATE_VALUE, params:{matched_type}}]` | `crm.error.duplicate_blocked` |
| 409 | `CRM_LEAD_ALREADY_CONVERTED` | Lead đã `CONVERTED` | `lead_id` | `crm.error.lead_already_converted` |
| 409 | `CRM_QUOTATION_IMMUTABLE` | Sửa bản `SENT`/`ACCEPTED`/`SUPERSEDED` | `quotation_id` | `crm.error.quotation_immutable` |
| 409 | `CRM_QUOTATION_NOT_APPROVED` | Chuyển SO khi chưa `APPROVED`/`ACCEPTED` | `quotation_id` | `crm.error.quotation_not_approved` |
| 409 | `CRM_WORKFLOW_DEFINITION_MISSING` | `workflow` thiếu definition key CRM | `definition_key`, `trigger_code` | `crm.error.workflow_definition_missing` |
| 409 | `CRM_WORKFLOW_LINK_NOT_FOUND` | Approval-action không có open workflow link cho entity hoặc `progress(link.workflowInstanceId)` null/không có task (fail-closed; 1.3 `IR-09`/`BUG-841`) | `contract_id`/`quotation_id`/`rma_id`/`receipt_id` (theo entity) hoặc `{}` | `crm.error.workflow_link_not_found` |
| 409 | `CRM_ORDER_STATUS_INVALID` | Confirm/cancel/close sai trạng thái | `current_status` (enumerate value i18n phía UI) | `crm.error.order_status_invalid` |
| 409 | `CRM_ORDER_PARTIALLY_DELIVERED` | Hủy ngang khi `delivered_qty > 0` | `sales_order_id` | `crm.error.order_partially_delivered` |
| 409 | `CRM_BACKORDER_NOT_ENABLED` | Thiếu hàng và tenant không bật Pre-order | `{}` | `crm.error.backorder_not_enabled` |
| 409 | `CRM_RECEIPT_ALREADY_REVERSED` / `CRM_RECEIPT_REVERSAL_PENDING` | Đảo phiếu thu trùng/đang chờ | `receipt_id` | `crm.error.receipt_reversal_conflict` |
| 409 | `CRM_RMA_INVALID_STATE` | Thao tác RMA sai trạng thái | `current_status` | `crm.error.rma_invalid_state` |
| 409 | `CRM_RMA_NOT_STOCK_RECEIVED` | Settle khi kho chưa xác nhận `RETURN_IN` | `rma_id` | `crm.error.rma_not_stock_received` |
| 409 | `CRM_TICKET_INVALID_TRANSITION` | Chuyển trạng thái Ticket không hợp lệ | `from`, `to` (UI map enum i18n) | `crm.error.ticket_invalid_transition` |
| 409 | `CRM_CSAT_ALREADY_RESPONDED` / `CRM_CSAT_DISABLED` | CSAT đã trả lời / tenant tắt CSAT | `{}` | `crm.error.csat_conflict` / `crm.error.csat_disabled` |
| 409 | `CRM_IDEMPOTENCY_CONFLICT` | Cùng `idempotency_key` khác payload | `{}` | `crm.error.idempotency_conflict` |
| 422 | `CRM_STAGE_GUARDRAIL_VIOLATION` | Thiếu trường bước đích/lost reason | `errors[{field, code: CRM_GUARDRAIL_REQUIRED}]` | `crm.error.stage_guardrail_violation` |
| 422 | `CRM_LOST_REASON_REQUIRED` | Đóng `LOST` không có lý do | `{}` | `crm.error.lost_reason_required` |
| 422 | `CRM_CREDIT_LIMIT_EXCEEDED` | Vượt hạn mức công nợ (chưa override) | `remaining_credit`, `required_amount` | `crm.error.credit_limit_exceeded` |
| 422 | `CRM_ORDER_INSUFFICIENT_STOCK` | Inventory trả `ERR_INSUFFICIENT_AVAILABLE_STOCK` | `sku_id`, `warehouse_id`, `available`, `requested`, `alternatives` | `crm.error.order_insufficient_stock` |
| 422 | `CRM_ALLOCATION_EXCEEDS_RECEIVABLE` | Phân bổ vượt dư nợ/chứng từ | `allocated`, `remaining` | `crm.error.allocation_exceeds_receivable` |
| 422 | `CRM_RMA_CAP_EXCEEDED` | Tổng SL trả > `delivered_qty - RMA trước` | `line_id`, `max_returnable`, `requested` | `crm.error.rma_cap_exceeded` |
| 422 | `CRM_SETTINGS_INVALID` | Cấu hình tenant không hợp lệ | `errors[{field, code: VALIDATION_...}]` | `crm.error.settings_invalid` |
| 422 | `CRM_IMPORT_ROW_INVALID` | Dòng import lỗi | `errors[{field, code, params:{row}}]` | `crm.error.import_row_invalid` |
| 422 | `CRM_REFERRER_SELF_REFERENCE` | `referrer_type=CUSTOMER` nhưng chọn chính Account hiện tại | `errors[{field:"referrer_account_id", code:"CRM_REFERRER_SELF_REFERENCE"}]` | `crm.error.referrer_self_reference` |
| 422 | `CRM_EXPORT_TOO_LARGE` | Export vượt giới hạn (không cắt im lặng) | `max_rows`, `requested_rows` hoặc `filters` | `crm.error.export_too_large` |
| 422 | `CRM_DOCUMENT_RENDER_FAILED` | Doctpl render/email lỗi nghiệp vụ | `document_type` | `crm.error.document_render_failed` |
| 503 | `CRM_DOCUMENT_TEMPLATE_UNAVAILABLE` / `CRM_INVENTORY_UNAVAILABLE` | Module đích tắt/không khả dụng (fallback khi không map được 403) | `module` | `crm.error.dependency_unavailable` |

- Khi inventory trả `ERR_INSUFFICIENT_AVAILABLE_STOCK`, CRM map sang `CRM_ORDER_INSUFFICIENT_STOCK` (giữ params `sku_id`, `warehouse_id`, `available`, `requested`, `alternatives`) để UI dùng bộ i18n CRM; log ghi cả mã nguồn. Không trả tiếng Việt/không lộ stack trace.
- `errors[]` mỗi phần tử `{field, code, params}`; lỗi field ví dụ `VALIDATION_REQUIRED`, `VALIDATION_INVALID_ENUM`, `VALIDATION_MIN_LENGTH`, `VALIDATION_MAX_LENGTH`; frontend map i18n theo `code`.

---

## 4. List Query Contract (Phân Trang, Lọc, Sắp Xếp)

| Tham số | Quy định |
| :--- | :--- |
| `page` | 0-indexed integer ≥ 0; mặc định 0; giá trị sai/âm → 400 `VALIDATION_FAILED` (`errors[{field:"page", code:"VALIDATION_MIN_VALUE"}]`) |
| `size` | **UI mặc định gửi `100` tường minh**; lựa chọn `20/50/100/200`; backend chỉ nhận 4 giá trị này (hoặc `pageThrough` dùng `size` tường minh cùng allowlist); **cấm fix cứng `size = 100` trong service**; giá trị khác → 400 `CRM_INVALID_PAGE_SIZE` (`params.allowed`); không 500 |
| `sort` + `direction` | `sort` ∈ allowlist theo endpoint (tên cột snake_case); `direction ∈ {asc, desc}` (mặc định `desc` cho thời gian/tiền, `asc` cho mã/tên); ngoài allowlist → 400 `CRM_UNSUPPORTED_SORT`; `direction` sai → 400 `CRM_INVALID_ENUM` |
| Filter allowlist | Mỗi endpoint liệt kê filter hợp lệ (enum/ID/date range/`q`); enum giá trị hợp lệ → 200; giá trị sai → 400 `CRM_INVALID_ENUM`/`VALIDATION_FAILED` (không 500, không chuỗi bản địa) |
| Response | Paginated `{items, page, size, total_items, total_pages}`; list không phân trang `{items}`; **không** `content`/`total_elements` |
| `pageThrough` | Tích hợp backend/module khác (port/`PageResult`) lặp `page` tăng tới `hasNext()==false` (`page+1 < total_pages`) hoặc `fetched >= total_items`; không đọc trang 1 rồi dừng; giới hạn export trả `CRM_EXPORT_TOO_LARGE` thay vì cắt |
| Search `q` | Trim, tối đa 200 ký tự; tìm theo mã/tên/SĐT/Email/MST tùy endpoint allowlist; không log nội dung `q` ở mức nhạy cảm (tránh PII) |
| Date range | `date_from`/`date_to` ISO `YYYY-MM-DD`; `from > to` → 400 |
| Scope | Luôn áp Data Scope + RLS sau filter; filter ngoài scope → dữ liệu 0 dòng hoặc 403 nếu cố chọn ngữ cảnh không thuộc scope (theo endpoint) |

- Ví dụ URL: `/api/v1/crm/leads?status=NEW&owner_employee_id=<id>&page=0&size=100&sort=created_at&direction=desc&q=acme`.
- Mọi endpoint list/detail/subresource phải có integration test PostgreSQL/Redis thật (xem §7).

---

## 5. Endpoint Inventory (Prefix `/api/v1/crm`)

> Ký hiệu: `P` = Paginated response, `L` = List `{items}`, `S` = Single. Mọi endpoint yêu cầu Tenant Bearer; permission ghi trong cột Permission; module `crm` tắt → 403 `MODULE_DISABLED_FOR_TENANT` cho tất cả. DTO `Request`/`Response` đặt trong `plugins/crm/.../dto` (record, `@JsonProperty` snake_case).

### 5.1. Nhóm A — Workspace / Overview

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/overview` | `crm:workspace:read` | — → `OverviewDto` (lead counts, open opportunities, pending orders, AR due, tickets SLA, my tasks) | S | Read-only, scope theo user; dùng cho alias/màn home 1 request |
| GET | `/context` | `crm:workspace:read` | — → `CrmContextDto` (branch mặc định, pipeline mặc định, price list mặc định, `user_id`, `tenant_id`? không trả tenant_id ra copy; chỉ ID/filter options an toàn) | S | Read-only; dùng validate context continuity; không trả token/quyền thô |

### 5.2. Nhóm B — Leads

Filter list: `status`, `owner_employee_id`, `branch_id`, `source_code`, `sla_state` (`ON_TRACK/WARNING/BREACHED/RECLAIMED`), `referrer_type`, `referrer_employee_id`, `referrer_account_id`, `created_at` range, `q`; sort: `created_at`, `updated_at`, `lead_code`, `status`, `sla_deadline_at`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/leads` | `crm:lead:read` | filter/sort → `LeadListItemDto` | P | Read-only |
| POST | `/leads` | `crm:lead:manage` | `CreateLeadRequest` → `LeadDetailDto` | S | Chuẩn hóa SĐT/Email/MST, duplicate check theo rule, validate Referral (loại/data scope) + audit Before/After nếu có, assign Round-Robin nếu trống owner, event `crm.lead.created`/`lead.assigned`; `idempotency_key` tùy chọn |
| GET | `/leads/{id}` | `crm:lead:read` | — → `LeadDetailDto` | S | Read-only, scope |
| PUT | `/leads/{id}` | `crm:lead:manage` | `UpdateLeadRequest` (gồm đủ trường `referrer_*`, `referrer_type=NONE` để xóa tham chiếu) → `LeadDetailDto` | S | Không sửa Lead `CONVERTED` (409); validate Referral theo loại/data scope, lỗi 400/403/422 không ghi một phần; ghi `crm_field_diffs` cho trường nhạy cảm (gồm `referrer_*`) |
| DELETE | `/leads/{id}` | `crm:lead:manage` | — → `DeletedDto` | S | Archive mềm (`archived_at`), idempotent nếu đã archive; không xóa lịch sử |
| POST | `/leads/duplicate-check` | `crm:lead:read` | `DuplicateCheckRequest` (phone, email, tax_code, scope) → `DuplicateCheckResultDto` (matches, mode `WARN/BLOCK`) | S | Read-only; kiểm cả Lead mở và Account/Contact |
| POST | `/leads/import` | `crm:lead:import` | `ImportLeadsRequest` (rows, duplicate_mode override?) → `LeadImportResultDto` (created, skipped, errors) | S | Tạo hàng loạt có kiểm trùng; `idempotency_key` bắt buộc; rollback từng dòng lỗi chính tả? **Chốt:** toàn bộ batch 1 transaction, có lỗi → 422 `CRM_IMPORT_ROW_INVALID` kèm `errors[].params.row` (không tạo một phần) |
| POST | `/leads/{id}/assign` | `crm:lead:assign` | `AssignLeadRequest` (owner_employee_id, branch_id?, reason?) → `LeadDetailDto` | S | Kiểm phạm vi; audit/diff owner; event `crm.lead.assigned`; không cho Sales Rep tự nhận khách người khác nếu thiếu quyền/SoD |
| POST | `/leads/{id}/convert` | `crm:lead:convert` | `ConvertLeadRequest` (mode `CREATE_ACCOUNT/MERGE_ACCOUNT`, account_id?, create_opportunity, contact, opportunity fields) → `LeadConversionResultDto` (account_id, contact_id, opportunity_id) | S | **1 transaction JTA**: tạo/gộp Account + Contact + Opportunity, chuyển activity, Lead `CONVERTED` chỉ đọc, lineage, event `crm.lead.converted`; `CREATE_ACCOUNT` sao chép `referrer_*` từ Lead sang Account; `MERGE_ACCOUNT` giữ referrer hiện hữu của Account, chỉ điền khi Account chưa có referrer và ghi diff/audit; `idempotency_key` |
| POST | `/leads/{id}/disqualify` | `crm:lead:manage` | `DisqualifyLeadRequest` (lost_reason_code, note?) → `LeadDetailDto` | S | `UNQUALIFIED`; audit diff; bắt buộc lý do theo rule |
| GET | `/leads/{id}/activities` | `crm:activity:read` | filter/sort → `ActivityDto` | P | Subresource timeline; read-only |
| POST | `/leads/{id}/activities` | `crm:activity:manage` | `CreateActivityRequest` (activity_type, subject, content, happened_at, location?) → `ActivityDto` | S | Ghi `crm_activities`; cập nhật `first_contact_at`/SLA nếu lần chạm đầu; audit |

### 5.3. Nhóm C — Accounts, Contacts & Customer 360

Filter accounts: `customer_type`, `status`, `owner_employee_id`, `branch_id`, `tier`, `referrer_type`, `referrer_employee_id`, `referrer_account_id`, `created_at` range, `q`; sort: `created_at`, `account_code`, `name`, `status`, `tier`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/accounts` | `crm:account:read` | filter/sort → `AccountListItemDto` | P | Read-only, scope |
| POST | `/accounts` | `crm:account:manage` | `CreateAccountRequest` → `AccountDetailDto` | S | Duplicate check; validate Referral (loại/data scope/không tự giới thiệu) + audit; tạo credit snapshot mặc định; audit; event? (không bắt buộc) |
| GET | `/accounts/{id}` | `crm:account:read` | — → `AccountDetailDto` | S | Read-only |
| PUT | `/accounts/{id}` | `crm:account:manage` | `UpdateAccountRequest` (gồm đủ trường `referrer_*`, `referrer_type=NONE` để xóa tham chiếu) → `AccountDetailDto` | S | Trường nhạy cảm (`credit_limit`, `payment_term_code`, `tax_code`, tier) cần quyền/workflow; validate Referral theo loại/data scope/không tự giới thiệu (400/403/422, không ghi một phần); ghi `crm_field_diffs` (gồm `referrer_*`); không cho sửa trực tiếp `credit_limit` qua đây nếu cần Maker-Checker (dùng endpoint credit-limit-requests) |
| DELETE | `/accounts/{id}` | `crm:account:manage` | — → `DeletedDto` | S | Archive mềm; chặn nếu còn chứng từ mở? cho phép archive + ẩn; idempotent |
| GET | `/accounts/{id}/overview` | `crm:account:read` | — → `Customer360OverviewDto` (profile, contacts, open opps, orders summary, AR summary, tickets summary, recent activities) | S | Read-only; dùng 1 request cho Customer 360 overview |
| POST | `/accounts/{id}/merge` | `crm:account:merge` | `MergeAccountRequest` (source_account_id, field selection) → `AccountMergeResultDto` | S | Yêu cầu quyền `crm:account:merge`. **Điều kiện SoD/workflow (1.4 — đồng bộ `AC-21`/`CONF-S14-001` 3.1, `BUG-836`):** `Customer Merge` vào SoD/workflow `crm.customer_merge` khi **có công nợ mở và chưa có phê duyệt workflow** (tương đương code đã duyệt `CrmAccountService.java:703-727`: `sourceOpen.signum() > 0 && approvedLink == null`) — khi đó nếu đã có link `ACCOUNT_MERGE` đang mở trả `PENDING_APPROVAL`; nếu chưa có thì kiểm SoD (actor ≠ owner/creator source/target) và mở workflow `crm.customer_merge`, trả `PENDING_APPROVAL`; khi **không còn công nợ mở** (`sourceOpen == 0`) hoặc **đã có phê duyệt workflow** (`approvedLink != null`) thì thực hiện gộp (hoàn tất link `APPROVED` nếu có) và trả `MERGED`. Ghi diff/lineage/audit; `idempotency_key` |
| POST | `/accounts/{id}/reassign` | `crm:account:reassign` | `ReassignAccountRequest` (owner_employee_id, reason) → `AccountDetailDto` | S | Kiểm scope/SoD; diff owner; event? audit; `idempotency_key` |
| POST | `/accounts/{id}/credit-limit-requests` | `crm:credit-limit:manage` | `CreditLimitChangeRequest` (new_limit, unlimited?, payment_term_code?, reason) → `CreditLimitChangeResultDto` (status `PENDING_APPROVAL`/`APPLIED`) | S | Maker-Checker qua workflow `crm.credit_limit_change`; actor ≠ checker; audit/diff; `idempotency_key` |
| GET | `/accounts/{id}/credit` | `crm:credit-limit:read` | — → `CreditSnapshotDto` | S | Read-only; `SELECT FOR UPDATE` chỉ khi confirm SO |
| GET | `/accounts/{id}/addresses` | `crm:account:read` | — → `AccountAddressDto` | L | Subresource list |
| POST | `/accounts/{id}/addresses` | `crm:account:manage` | `CreateAddressRequest` → `AccountAddressDto` | S | Tạo địa chỉ; nếu is_default → bỏ default cũ trong cùng transaction |
| PUT | `/accounts/{id}/addresses/{addressId}` | `crm:account:manage` | `UpdateAddressRequest` → `AccountAddressDto` | S | Cập nhật; diff |
| DELETE | `/accounts/{id}/addresses/{addressId}` | `crm:account:manage` | — → `DeletedDto` | S | Idempotent |
| GET | `/accounts/{id}/contacts` | `crm:contact:read` | filter/sort → `ContactDto` | P | Subresource list |
| POST | `/accounts/{id}/contacts` | `crm:contact:manage` | `CreateContactRequest` → `ContactDto` | S | Tạo contact; duplicate email/phone warning theo rule |
| GET | `/contacts` | `crm:contact:read` | filter account_id/role/is_active/q → `ContactDto` | P | Read-only |
| GET | `/contacts/{id}` | `crm:contact:read` | — → `ContactDto` | S | Read-only |
| PUT | `/contacts/{id}` | `crm:contact:manage` | `UpdateContactRequest` → `ContactDto` | S | Diff audit |
| DELETE | `/contacts/{id}` | `crm:contact:manage` | — → `DeletedDto` | S | Archive `is_active=false`; idempotent |
| GET | `/accounts/{id}/orders` | `crm:sales-order:read` | filter status/date → `SalesOrderListItemDto` | P | Subresource Customer 360 orders |
| GET | `/accounts/{id}/receivable-summary` | `crm:receivable:read` | — → `ReceivableSummaryDto` (open, buckets 5 rổ, overdue count) | S | Read-only tính từ ledger |
| GET | `/accounts/{id}/receivable-ledger` | `crm:receivable:read` | filter entry_type/date → `ReceivableLedgerEntryDto` | P | Subresource ledger, append-only |
| GET | `/accounts/{id}/tickets` | `crm:ticket:read` | filter status/priority → `TicketListItemDto` | P | Subresource Customer 360 tickets |
| GET | `/accounts/{id}/activities` | `crm:activity:read` | filter activity_type/date → `ActivityDto` | P | Timeline tổng hợp (theo account và entity con) |
| POST | `/accounts/{id}/activities` | `crm:activity:manage` | `CreateActivityRequest` → `ActivityDto` | S | Ghi activity; audit |

### 5.4. Nhóm D — Pipelines & Opportunities (Kanban/Table/Forecast)

Filter opportunities: `pipeline_id`, `stage_id`, `status`, `owner_employee_id`, `branch_id`, `expected_close_date` range, `account_id`, `q`; sort: `expected_close_date`, `expected_amount`, `weighted_amount`, `created_at`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/pipelines` | `crm:pipeline:read` | — → `PipelineDto` (kèm stages) | L | Đọc danh sách pipeline active + stage |
| POST | `/pipelines` | `crm:pipeline:manage` | `CreatePipelineRequest` (stages?) → `PipelineDto` | S | Tạo pipeline/stage; audit |
| PUT | `/pipelines/{id}` | `crm:pipeline:manage` | `UpdatePipelineRequest` → `PipelineDto` | S | Cập nhật; không xóa stage đang có opportunity mở |
| POST | `/pipelines/{id}/stages` | `crm:pipeline:manage` | `CreateStageRequest` → `PipelineStageDto` | S | Tạo stage; validate win_probability 0..100 |
| PUT | `/pipelines/{pipelineId}/stages/{stageId}` | `crm:pipeline:manage` | `UpdateStageRequest` → `PipelineStageDto` | S | Cập nhật guardrails/probability; ảnh hưởng cơ hội mở hiện tại (ghi audit) |
| DELETE | `/pipelines/{pipelineId}/stages/{stageId}` | `crm:pipeline:manage` | — → `DeletedDto` | S | Chặn nếu còn opportunity mở/đích chuyển; 409 `CRM_STAGE_IN_USE` |
| GET | `/opportunities` | `crm:opportunity:read` | filter/sort → `OpportunityListItemDto` | P | Table mode; read-only |
| GET | `/opportunities/board` | `crm:opportunity:read` | `pipeline_id` bắt buộc, filter owner/branch/q, `size` (≤200) → `OpportunityBoardDto` (stages kèm items + total_items + has_more) | S | Kanban data; **không cắt im lặng**: mỗi cột trả `total_items`/`has_more`, UI tải tiếp theo `page`/`stage` nếu cần; query URL state vẫn giữ |
| POST | `/opportunities` | `crm:opportunity:manage` | `CreateOpportunityRequest` → `OpportunityDetailDto` | S | Direct path (account hiện hữu) hoặc từ lead; guardrails stage đầu; lineage; event `crm.opportunity.stage_changed`? chỉ khi đổi stage |
| GET | `/opportunities/{id}` | `crm:opportunity:read` | — → `OpportunityDetailDto` | S | Read-only |
| PUT | `/opportunities/{id}` | `crm:opportunity:manage` | `UpdateOpportunityRequest` → `OpportunityDetailDto` | S | Không sửa `stage_id` qua đây (dùng `/stage`); diff audit |
| DELETE | `/opportunities/{id}` | `crm:opportunity:manage` | — → `DeletedDto` | S | Archive; idempotent |
| POST | `/opportunities/{id}/stage` | `crm:opportunity:stage-move` | `MoveStageRequest` (stage_id, lost_reason_code?, note?) → `OpportunityDetailDto` | S | Validate guardrails bước đích; nếu `LOST` bắt buộc `lost_reason_code` (422); cập nhật probability/weighted; diff audit; event `crm.opportunity.stage_changed`; `idempotency_key` |
| POST | `/opportunities/{id}/close` | `crm:opportunity:manage` | `CloseOpportunityRequest` (outcome `WON/LOST`, lost_reason_code) → `OpportunityDetailDto` | S | Guardrails; `WON`/`LOST`; diff/audit; event; chỉ chuyển stage WON/LOST tương ứng |
| GET | `/opportunities/{id}/quotations` | `crm:quotation:read` | filter/sort → `QuotationListItemDto` | P | Subresource |
| GET | `/opportunities/{id}/activities` | `crm:activity:read` | filter → `ActivityDto` | P | Subresource timeline |

### 5.5. Nhóm E — Price Lists

Filter price lists: `applies_to`, `is_active`, `customer_id`, `tier`, `branch_id`, `valid_on`; sort: `priority`, `code`, `valid_from`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/price-lists` | `crm:price-list:read` | filter/sort → `PriceListDto` | P | Read-only |
| POST | `/price-lists` | `crm:price-list:manage` | `CreatePriceListRequest` → `PriceListDto` | S | Validate hiệu lực; audit |
| GET | `/price-lists/{id}` | `crm:price-list:read` | — → `PriceListDetailDto` | S | Read-only |
| PUT | `/price-lists/{id}` | `crm:price-list:manage` | `UpdatePriceListRequest` → `PriceListDto` | S | Cập nhật; diff/audit |
| DELETE | `/price-lists/{id}` | `crm:price-list:manage` | — → `DeletedDto` | S | Archive `is_active=false`; idempotent |
| GET | `/price-lists/{id}/items` | `crm:price-list:read` | filter sku/q, page/size → `PriceListItemDto` | P | Subresource |
| POST | `/price-lists/{id}/items` | `crm:price-list:manage` | `CreatePriceListItemRequest` → `PriceListItemDto` | S | Unique SKU/UoM/min_qty; audit |
| PUT | `/price-lists/{id}/items/{itemId}` | `crm:price-list:manage` | `UpdatePriceListItemRequest` → `PriceListItemDto` | S | Diff/audit |
| DELETE | `/price-lists/{id}/items/{itemId}` | `crm:price-list:manage` | — → `DeletedDto` | S | Xóa item cấu hình (chưa dùng? cho phép, không ảnh hưởng chứng từ đã lập) |

### 5.6. Nhóm F — Quotations (Versioning & Approval)

Filter quotations: `status`, `account_id`, `opportunity_id`, `owner_employee_id`, `branch_id`, `valid_until` range, `created_at` range, `q` (số báo giá/tên khách); sort: `created_at`, `quotation_no`, `grand_total`, `valid_until`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/quotations` | `crm:quotation:read` | filter/sort → `QuotationListItemDto` | P | Read-only |
| POST | `/quotations` | `crm:quotation:manage` | `CreateQuotationRequest` (account_id, opportunity_id?, price_list_id?, valid_until, lines[], source_type?) → `QuotationDetailDto` | S | Lấy giá theo Price List ưu tiên; kiểm available qty chỉ hiển thị (không giữ); tính tổng server; tạo version `v1`; direct path Q1 ghi audit `DIRECT_SALES`; `idempotency_key` |
| GET | `/quotations/{id}` | `crm:quotation:read` | — → `QuotationDetailDto` | S | Read-only (kèm version hiện tại + lines) |
| PUT | `/quotations/{id}` | `crm:quotation:manage` | `UpdateQuotationRequest` → `QuotationDetailDto` | S | Chỉ sửa bản `DRAFT`; bản `SENT`/`ACCEPTED` → 409 `CRM_QUOTATION_IMMUTABLE` (phải tạo revision); diff audit |
| DELETE | `/quotations/{id}` | `crm:quotation:manage` | — → `DeletedDto` | S | Chỉ `DRAFT`/`CANCELLED`; archive |
| POST | `/quotations/{id}/revisions` | `crm:quotation:revise` | `CreateRevisionRequest` (revision_reason?, lines?) → `QuotationVersionDto` | S | Tạo `v(n+1)` copy; version cũ `SUPERSEDED` chỉ đọc; `is_current` chuyển; event `crm.quotation.revised`; `idempotency_key` |
| GET | `/quotations/{id}/versions` | `crm:quotation:read` | — → `QuotationVersionDto` | L | Danh sách version (kèm status, totals) |
| GET | `/quotations/{id}/versions/{versionId}` | `crm:quotation:read` | — → `QuotationVersionDetailDto` | S | Chi tiết version (kèm lines summary) |
| PUT | `/quotations/{id}/versions/{versionId}/lines` | `crm:quotation:manage` | `ReplaceQuotationLinesRequest` (lines[]) → `QuotationVersionDetailDto` | S | Chỉ version `DRAFT`; tính lại tổng; nếu vượt ngưỡng chiết khấu → trạng thái cần duyệt khi submit; diff |
| POST | `/quotations/{id}/submit` | `crm:quotation:manage` | `SubmitQuotationRequest` (note?) → `QuotationDetailDto` | S | Nếu chiết khấu vượt ngưỡng → mở workflow `crm.discount_approval`, status `PENDING_APPROVAL`, ghi `crm_workflow_links`; nếu không → `APPROVED`; `idempotency_key` |
| POST | `/quotations/{id}/approval-action` | `crm:quotation:approve` | `ApprovalActionRequest` (task_id, action `APPROVE/REJECT`, comment, idempotency_key?) → `QuotationDetailDto` | S | **1.3 (§5.18):** trước `WorkflowCommandPort.act`, xác minh `task_id` là task mở (`PENDING`/`IN_PROGRESS`) thuộc open workflow link của chính quotation (`CrmWorkflowSupport.requireOpenLinkTask`); `task_id` null → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_REQUIRED`); task không khớp/không mở → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`); thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; lỗi 4xx không mutate task/entity/link/audit/event. Gọi `WorkflowCommandPort.act`; SoD actor ≠ sales owner; callback cập nhật trạng thái; lỗi SoD → 403 `SOD_VIOLATION`; happy path 200 `CRM_QUOTATION_APPROVAL_ACTION_SUCCESS` giữ nguyên; `idempotency_key` |
| POST | `/quotations/{id}/accept` | `crm:quotation:manage` | `AcceptQuotationRequest` (note?) → `QuotationDetailDto` | S | Chỉ `APPROVED`/`SENT`; chuyển `ACCEPTED`; khóa version; audit; `idempotency_key` |
| POST | `/quotations/{id}/convert-to-order` | `crm:sales-order:manage` | `ConvertQuotationRequest` (expected_delivery_date?, note?) → `SalesOrderDetailDto` | S | Tạo SO `DRAFT` từ version `ACCEPTED`/`APPROVED` (nếu tenant cho phép); 1 version chỉ convert 1 SO (trừ cấu hình nhiều đơn) — EC-08; lineage; `idempotency_key` |

### 5.7. Nhóm G — Sales Orders (Credit, Reserve, Delivery, Pre-order)

Filter orders: `status`, `account_id`, `owner_employee_id`, `branch_id`, `confirmation_mode`, `created_at` range, `q`; sort: `created_at`, `order_no`, `grand_total`, `expected_delivery_date`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/sales-orders` | `crm:sales-order:read` | filter/sort → `SalesOrderListItemDto` | P | Read-only |
| POST | `/sales-orders` | `crm:sales-order:manage` | `CreateSalesOrderRequest` (account_id, quotation_id?, contract_id?, lines[], expected_delivery_date?, source_type?) → `SalesOrderDetailDto` | S | Tạo `DRAFT`; direct path Q1 nếu account hiện hữu; tính tổng server; `idempotency_key` |
| GET | `/sales-orders/{id}` | `crm:sales-order:read` | — → `SalesOrderDetailDto` | S | Read-only, gồm delivery progress |
| PUT | `/sales-orders/{id}` | `crm:sales-order:manage` | `UpdateSalesOrderRequest` → `SalesOrderDetailDto` | S | Chỉ `DRAFT`; diff audit |
| GET | `/sales-orders/{id}/credit-check` | `crm:sales-order:read` | — → `CreditCheckResultDto` (remaining_credit, required, allowed, override_needed) | S | Read-only (preview); không tạo cam kết |
| POST | `/sales-orders/{id}/confirm` | `crm:sales-order:confirm` | `ConfirmSalesOrderRequest` (idempotency_key bắt buộc, note?) → `SalesOrderConfirmResultDto` (status, reservation lines, confirmation_mode) | S | **Transaction JTA**: khóa `crm_credit_snapshots` FOR UPDATE → kiểm hạn mức (vượt → mở workflow credit override, `PENDING_APPROVAL`; hoặc chặn 422) → gọi `InventoryReservationApi.reserve` cùng JTA (thiếu hàng → 422 `CRM_ORDER_INSUFFICIENT_STOCK`, rollback; **1.4 — `BUG-815`:** kho `bin_mode=SIMPLE/FULL_TREE` reserve bin-aware khớp tổng availability nên confirm trả 200 khi tổng tồn khả dụng đủ; 422 `available` là tổng toàn bin; contract/DTO CRM không đổi) → cập nhật SO `CONFIRMED` + `Pending Exposure` (hoặc Pre-order `CONFIRMED_BACKORDER` nếu tenant bật, không reserve/không pending) → event `crm.sales_order.confirmed`; idempotent theo SO status + `idempotency_key` |
| POST | `/sales-orders/{id}/reserve` | `crm:sales-order:confirm` | `ReserveBackorderRequest` (idempotency_key, warehouse_id?/lines?) → `SalesOrderConfirmResultDto` | S | Chỉ `CONFIRMED_BACKORDER`; gọi reserve thực tế cùng JTA; thành công → `CONFIRMED`/giữ hàng + pending exposure; thiếu hàng → 422; idempotent |
| POST | `/sales-orders/{id}/cancel` | `crm:sales-order:cancel` | `CancelSalesOrderRequest` (reason, idempotency_key) → `SalesOrderDetailDto` | S | Chỉ khi `delivered_qty == 0` (nếu >0 → 409 `CRM_ORDER_PARTIALLY_DELIVERED`); gọi `InventoryReservationApi.release` cùng JTA; hoàn `Pending Exposure`; event `crm.sales_order.cancelled`; idempotent |
| POST | `/sales-orders/{id}/close-remaining` | `crm:sales-order:close-remaining` | `CloseRemainingRequest` (reason) → `SalesOrderDetailDto` | S | Giải phóng phần chưa giao còn giữ (release phần dư); `delivered_qty > 0`; trạng thái `CLOSED_REMAINING`/`CLOSED`; audit; idempotent |
| GET | `/sales-orders/{id}/lines` | `crm:sales-order:read` | — → `SalesOrderLineDto` | P | Subresource |
| GET | `/sales-orders/{id}/deliveries` | `crm:sales-order:read` | — → `DeliveryProgressDto` | P | Subresource từ `crm_processed_events`/audit giao hàng; gồm voucher_no/date/qty (không PII) |
| GET | `/sales-orders/{id}/reservations` | `crm:sales-order:read` | — → `ReservationRefDto` | P | Subresource tham chiếu reservation (`reservation_id`, trạng thái, qty) — chỉ đọc, không lộ dữ liệu kho ngoài phạm vi |

### 5.8. Nhóm H — Contracts & Payment Milestones

Filter contracts: `status`, `account_id`, `owner_employee_id`, `branch_id`, `end_date` range, `q`; sort: `created_at`, `contract_no`, `end_date`, `contract_value`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/contracts` | `crm:contract:read` | filter/sort → `ContractListItemDto` | P | Read-only |
| POST | `/contracts` | `crm:contract:manage` | `CreateContractRequest` → `ContractDetailDto` | S | Tạo `DRAFT`; audit; `idempotency_key` |
| GET | `/contracts/{id}` | `crm:contract:read` | — → `ContractDetailDto` | S | Read-only (orders, milestones summary) |
| PUT | `/contracts/{id}` | `crm:contract:manage` | `UpdateContractRequest` → `ContractDetailDto` | S | Không sửa trường đã ký/active nhạy cảm nếu chưa có revision/duyệt; diff audit |
| POST | `/contracts/{id}/submit` | `crm:contract:manage` | `SubmitContractRequest` → `ContractDetailDto` | S | Nếu cần duyệt → workflow `crm.contract_approval`, `PENDING_APPROVAL`; idempotent |
| POST | `/contracts/{id}/approval-action` | `crm:contract:approve` | `ApprovalActionRequest` (task_id, action `APPROVE/REJECT`, comment, idempotency_key?) → `ContractDetailDto` | S | **1.3 (§5.18):** trước `WorkflowCommandPort.act`, xác minh `task_id` là task mở thuộc open workflow link của chính contract (`requireOpenLinkTask`); task null → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_REQUIRED`); task không khớp/không mở → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`); thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; lỗi 4xx không mutate gì. Workflow act + SoD; callback cập nhật `ACTIVE`/`REJECTED`; happy path 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` giữ nguyên |
| POST | `/contracts/{id}/terminate` | `crm:contract:manage` | `TerminateContractRequest` (reason) → `ContractDetailDto` | S | `TERMINATED`; audit/diff; không xóa milestones/receipts |
| GET | `/contracts/{id}/orders` | `crm:sales-order:read` | — → `SalesOrderListItemDto` | P | Subresource |
| POST | `/contracts/{id}/orders` | `crm:contract:manage` | `LinkContractOrdersRequest` (sales_order_ids) → `ContractDetailDto` | S | Liên kết unique; idempotent theo tổ hợp |
| GET | `/contracts/{id}/milestones` | `crm:contract:read` | — → `PaymentMilestoneDto` | L | Subresource; tính trạng thái theo paid_amount |
| POST | `/contracts/{id}/milestones` | `crm:contract:manage` | `CreateMilestoneRequest` → `PaymentMilestoneDto` | S | Tạo đợt thanh toán; audit |
| PUT | `/contracts/{id}/milestones/{milestoneId}` | `crm:contract:manage` | `UpdateMilestoneRequest` → `PaymentMilestoneDto` | S | Cập nhật; diff audit |
| DELETE | `/contracts/{id}/milestones/{milestoneId}` | `crm:contract:manage` | — → `DeletedDto` | S | Chỉ khi `paid_amount == 0`; nếu đã có phân bổ → 409 |
| GET | `/payment-milestones` | `crm:contract:read` | filter status/due date/account_id → `PaymentMilestoneDto` | P | Danh sách đợt đến hạn (cho dashboard/AR) |

### 5.9. Nhóm I — Payment Receipts, Receivable Ledger & AR Aging

Filter receipts: `status`, `account_id`, `receipt_date` range, `q` (số phiếu); sort: `receipt_date`, `receipt_no`, `amount`.
Filter ledger: `account_id`, `order_id`, `entry_type`, `entry_date` range, `q`; sort: `entry_date`, `created_at`.
Filter aging: `as_of` (mặc định hôm nay), `account_id` tùy chọn, `branch_id`, `agingBucket`; sort: `account_code`, `total_outstanding`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/payment-receipts` | `crm:payment:read` | filter/sort → `PaymentReceiptDto` | P | Read-only |
| POST | `/payment-receipts` | `crm:payment:record` | `CreatePaymentReceiptRequest` (account_id, receipt_date, amount, payment_method, bank_reference?, note?, allocations[]?, idempotency_key) → `PaymentReceiptDto` | S | 1 transaction: tạo receipt `POSTED` + allocations (nếu có) + bút toán `PAYMENT` vào `crm_receivable_ledger` (append-only) + cập nhật `crm_credit_snapshots` (mở lại remaining credit); kiểm phân bổ ≤ dư nợ; event `crm.payment.recorded`; idempotent theo `idempotency_key` |
| GET | `/payment-receipts/{id}` | `crm:payment:read` | — → `PaymentReceiptDetailDto` (kèm allocations) | S | Read-only |
| POST | `/payment-receipts/{id}/allocations` | `crm:payment:allocate` | `CreateAllocationRequest` (order_id?, milestone_id?, amount, allocation_type) → `PaymentAllocationDto` | S | Phân bổ thêm (ON_ACCOUNT); kiểm tổng không vượt số tiền còn lại của receipt/ dư nợ; ghi ledger/credit; audit |
| GET | `/payment-receipts/{id}/allocations` | `crm:payment:read` | — → `PaymentAllocationDto` | L | Subresource |
| POST | `/payment-receipts/{id}/reverse` | `crm:payment:reverse` | `ReverseReceiptRequest` (reason) → `PaymentReceiptDto` (status `REVERSAL_PENDING`) | S | Mở workflow `crm.payment_reversal`/Maker-Checker; SoD actor ≠ maker; ghi workflow link; idempotent |
| POST | `/payment-receipts/{id}/reversal-action` | `crm:payment:reverse` | `ApprovalActionRequest` (task_id, action `APPROVE/REJECT`, comment, idempotency_key?) → `PaymentReceiptDto` | S | **1.3 (§5.18):** trước `WorkflowCommandPort.act`, xác minh `task_id` là task mở thuộc open workflow link của chính receipt (`requireOpenLinkTask`); task null → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_REQUIRED`); task không khớp/không mở → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`); thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; lỗi 4xx không mutate gì. Workflow act; callback tạo bút toán `REVERSAL` tham chiếu gốc, cập nhật status `REVERSED` + credit; không xóa receipt/ledger; happy path 200 `CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS` giữ nguyên |
| GET | `/receivables/ledger` | `crm:receivable:read` | filter/sort → `ReceivableLedgerEntryDto` | P | Read-only append-only ledger |
| GET | `/receivables/aging/summary` | `crm:receivable:read` | `as_of`, `branch_id?` → `AgingSummaryDto` (5 rổ: amount, count) | S | Read-only; 5 rổ `CURRENT`, `DAYS_1_30`, `DAYS_31_60`, `DAYS_61_90`, `OVER_90` |
| GET | `/receivables/aging/customers` | `crm:receivable:read` | filter `agingBucket`, `as_of`, `branch_id`, `q`; sort allowlist → `CustomerAgingRowDto` | P | Read-only; tổng theo khách + 5 rổ |
| POST | `/receivables/aging/export` | `crm:receivable:export` | `ExportAgingRequest` (as_of, branch_id?, format `CSV` — deviation 1.2: chỉ CSV; filters) → `CrmExportResultDto` (download_url `/api/v1/crm/receivables/aging/export/{token}`, row_count, format, generated_at) | S | Export CSV qua token ngắn hạn (`GET .../export/{token}`, `text/csv`, `no-store`); `XLSX`/khác → 400 `CRM_INVALID_ENUM`; vượt giới hạn → 422 `CRM_EXPORT_TOO_LARGE`; scope + RLS |

> **Idempotency/concurrency `evaluateReceivables` (1.4 — `BUG-832`/`TASK-825`):** `GET /receivables/aging/summary` và `GET /receivables/aging/customers` đều gọi lazy-evaluate `CrmSlaService.evaluateReceivables` trước khi tính aging. Thiết kế chốt khóa pessimistic dòng `CrmAccount` theo từng account (thứ tự UUID tăng dần) trước khi kiểm/ghi `crm_processed_events` + phát outbox `crm.receivable.overdue`, nên gọi song song lần đầu trên tenant có khoản quá hạn trả **cả hai 200**, đúng 1 `crm_processed_events`/event/account và 1 outbox/account; không đổi response/DTO/status/params/error code, không thêm migration; chi tiết & test matrix tại `ADR-S14-002` 1.4 §13.9 và §7.5.

### 5.10. Nhóm J — Sales Returns (RMA)

Filter RMA: `status`, `order_id`, `account_id`, `method`, `created_at` range, `q` (số RMA); sort: `created_at`, `rma_no`, `status`.
Filter milestones/aging separate.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/sales-returns` | `crm:rma:read` | filter/sort → `SalesReturnListItemDto` | P | Read-only |
| POST | `/sales-returns` | `crm:rma:manage` | `CreateSalesReturnRequest` (order_id, method, reason_code, lines[], restocking_fee?, note?, idempotency_key) → `SalesReturnDetailDto` | S | Tạo `DRAFT`; validate cap từng dòng `qty <= delivered_qty - tổng RMA chưa hủy` (422 `CRM_RMA_CAP_EXCEEDED`); chỉ SO `PARTIAL_DELIVERED`/`DELIVERED`; audit; idempotent |
| GET | `/sales-returns/{id}` | `crm:rma:read` | — → `SalesReturnDetailDto` | S | Read-only |
| PUT | `/sales-returns/{id}` | `crm:rma:manage` | `UpdateSalesReturnRequest` → `SalesReturnDetailDto` | S | Chỉ `DRAFT`; re-validate cap; diff audit |
| POST | `/sales-returns/{id}/submit` | `crm:rma:manage` | `SubmitSalesReturnRequest` → `SalesReturnDetailDto` | S | Mở workflow `crm.rma_approval`, status `PENDING_APPROVAL`, ghi workflow link; idempotent |
| POST | `/sales-returns/{id}/approval-action` | `crm:rma:approve` | `ApprovalActionRequest` (task_id, action `APPROVE/REJECT`, comment, idempotency_key?) → `SalesReturnDetailDto` | S | **1.3 (§5.18):** trước `WorkflowCommandPort.act`, xác minh `task_id` là task mở thuộc open workflow link của chính RMA (`requireOpenLinkTask`); task null → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_REQUIRED`); task không khớp/không mở → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`); thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; lỗi 4xx không mutate gì. Workflow act + SoD (người tạo/người đề xuất không tự duyệt); callback `APPROVED` → gọi `InventoryVoucherApi.createReturnIn` cùng transaction, status `APPROVED_WAIT_INVENTORY`; lỗi inventory rollback; happy path 200 `CRM_RMA_APPROVAL_ACTION_SUCCESS` giữ nguyên |
| POST | `/sales-returns/{id}/cancel` | `crm:rma:manage` | `CancelSalesReturnRequest` (reason) → `SalesReturnDetailDto` | S | Chỉ `DRAFT`/`PENDING_APPROVAL` (nếu đã tạo phiếu kho/đã nhận hàng → 409 `CRM_RMA_INVALID_STATE`) |
| GET | `/sales-returns/{id}/lines` | `crm:rma:read` | — → `SalesReturnLineDto` | P | Subresource |
| GET | `/sales-returns/{id}/settlements` | `crm:rma:read` | — → `ReturnSettlementDto` | L | Subresource (tối đa 1 settlement/RMA) |
| POST | `/sales-returns/{id}/settle` | `crm:rma:settle` | `SettleSalesReturnRequest` (idempotency_key) → `ReturnSettlementDto` | S | Chỉ khi RMA `STOCK_RECEIVED` (chưa có settlement); nếu chưa nhận hàng → 409 `CRM_RMA_NOT_STOCK_RECEIVED`; ghi `RETURN_CREDIT` append-only + `EXCHANGE` tạo SO giao bù + `REFUND` ghi nhận hoàn tiền; chuyển `COMPLETED`; idempotent; thường tự động từ event `RETURN_IN`, endpoint này là retry/idempotent |

### 5.11. Nhóm K — Support Tickets, SLA & CSAT

Filter tickets: `status`, `priority`, `sla_state`, `assignee_employee_id`, `account_id`, `branch_id`, `created_at` range, `q`; sort: `created_at`, `ticket_code`, `priority`, `resolution_due_at`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/tickets` | `crm:ticket:read` | filter/sort → `TicketListItemDto` | P | Read-only |
| POST | `/tickets` | `crm:ticket:manage` | `CreateTicketRequest` (account_id, order_id?, contact_id?, serial_no?, subject, description, priority, category_code?, assignee_employee_id?) → `TicketDetailDto` | S | Gán `crm_sla_policies` theo priority, tính `first_response_due_at`/`resolution_due_at` theo giờ làm việc tenant; ghi SLA event; event `crm.ticket.created`; `idempotency_key` |
| GET | `/tickets/{id}` | `crm:ticket:read` | — → `TicketDetailDto` | S | Read-only |
| PUT | `/tickets/{id}` | `crm:ticket:manage` | `UpdateTicketRequest` → `TicketDetailDto` | S | Cập nhật thông tin; đổi priority → tính lại SLA (ghi event/audit); diff |
| POST | `/tickets/{id}/assign` | `crm:ticket:assign` | `AssignTicketRequest` (assignee_employee_id, note?) → `TicketDetailDto` | S | Kiểm scope/employee; audit diff; event? audit |
| POST | `/tickets/{id}/status` | `crm:ticket:manage` | `ChangeTicketStatusRequest` (status, note?) → `TicketDetailDto` | S | Validate transition; vào/ rời `WAITING_CUSTOMER` → pause/resume SLA (`paused_total_seconds`); ghi `crm_ticket_sla_events`; diff audit; không cho đóng qua endpoint này (dùng `/close` với `crm:ticket:close`) |
| POST | `/tickets/{id}/close` | `crm:ticket:close` | `CloseTicketRequest` (resolution_note) → `TicketDetailDto` | S | `CLOSED`; dừng SLA; nếu tenant bật CSAT → tạo `crm_csat_responses` + event `crm.csat.requested`; event `crm.ticket.closed`; idempotent |
| GET | `/tickets/{id}/sla-events` | `crm:ticket:read` | — → `TicketSlaEventDto` | P | Subresource append-only |
| GET | `/tickets/{id}/csat` | `crm:csat:read` | — → `CsatResponseDto` | L | Subresource CSAT của ticket |
| POST | `/tickets/{id}/csat/send` | `crm:csat:manage` | `SendCsatRequest` (channel, contact_id?) → `CsatResponseDto` | S | Gửi khảo sát qua form/public link hoặc in-app; kiểm `csat_enabled` (nếu tắt 409 `CRM_CSAT_DISABLED`); event `crm.csat.requested`; idempotent theo ticket/đợt |
| POST | `/csat/{id}/responses` | `crm:csat:manage` | `SubmitCsatRequest` (score 1..5, comment?, channel) → `CsatResponseDto` | S | Lưu điểm/nhận xét; chỉ một lần trả lời (409 nếu đã `RESPONDED`); không sửa/xóa trực tiếp (điều chỉnh có lịch sử/audit); event `crm.csat.responded` |
| GET | `/csat/responses` | `crm:csat:read` | filter status/account_id/ticket_id/date; sort → `CsatResponseDto` | P | Read-only |

### 5.12. Nhóm L — Activities & Tasks

Filter activities: `entity_type`, `entity_id`, `activity_type`, `owner_employee_id`, `happened_at` range, `q`; sort: `happened_at`, `created_at`.
Filter tasks: `status`, `assignee_employee_id`, `priority`, `due_at` range, `entity_type`, `entity_id`; sort: `due_at`, `created_at`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/activities` | `crm:activity:read` | filter/sort → `ActivityDto` | P | Read-only timeline theo scope |
| POST | `/activities` | `crm:activity:manage` | `CreateActivityRequest` → `ActivityDto` | S | Tạo activity (Call/Meeting/Note/Check-in/Email); check-in lưu `location` JSONB; audit |
| PUT | `/activities/{id}` | `crm:activity:manage` | `UpdateActivityRequest` → `ActivityDto` | S | Chỉ sửa activity do mình/trong scope; diff audit |
| DELETE | `/activities/{id}` | `crm:activity:manage` | — → `DeletedDto` | S | Archive/soft delete; không xóa activity hệ thống/Email timeline |
| GET | `/tasks` | `crm:task:read` | filter/sort → `TaskDto` | P | Read-only |
| POST | `/tasks` | `crm:task:manage` | `CreateTaskRequest` → `TaskDto` | S | Tạo task gắn entity; audit |
| GET | `/tasks/{id}` | `crm:task:read` | — → `TaskDto` | S | Read-only |
| PUT | `/tasks/{id}` | `crm:task:manage` | `UpdateTaskRequest` → `TaskDto` | S | Cập nhật; diff audit |
| POST | `/tasks/{id}/complete` | `crm:task:manage` | `CompleteTaskRequest` (note?) → `TaskDto` | S | `DONE`, `completed_at`; idempotent nếu đã done |
| DELETE | `/tasks/{id}` | `crm:task:manage` | — → `DeletedDto` | S | Chuyển `CANCELLED`/archive; idempotent |

### 5.13. Nhóm M — Reports

Tất cả báo cáo tôn trọng Data Scope + RLS; tham số `date_from`/`date_to`, `branch_id`, `owner_employee_id`, `pipeline_id` tùy báo cáo; trả Single (tổng hợp); bảng chi tiết dùng endpoint list tương ứng nếu cần.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/reports/lead-funnel` | `crm:report:read` | query date/branch/owner → `LeadFunnelReportDto` (số lead theo trạng thái, tỷ lệ chuyển đổi) | S | Read-only |
| GET | `/reports/forecast` | `crm:report:read` | query period/date range/branch/owner/pipeline → `ForecastReportDto` (weighted theo stage/nhân viên/chi nhánh) | S | Read-only |
| GET | `/reports/win-loss` | `crm:report:read` | query date/branch/owner/pipeline → `WinLossReportDto` (số/tỷ lệ theo `lost_reason_code`) | S | Read-only |
| GET | `/reports/sales-performance` | `crm:report:read` | query date/branch/owner → `SalesPerformanceReportDto` (doanh số thực giao theo nhân viên/chi nhánh) | S | Read-only; cơ cấu từ `org-structure`/`employee` qua port |
| GET | `/reports/receivables-aging` | `crm:report:read` | query as_of/branch (`aging_bucket` không phải param — bỏ qua) → `AgingReportDto` (5 rổ) | S | Read-only; có thể trùng nguồn với `/receivables/aging/summary` |
| GET | `/reports/csat` | `crm:report:read` | query period/branch/team/employee → `CsatReportDto` (điểm TB, phân bố, tỷ lệ phản hồi) | S | Read-only; tôn trọng `csat_enabled` |
| GET | `/reports/tickets-sla` | `crm:report:read` | query period/branch/team → `TicketSlaReportDto` (first response/resolution, vi phạm, pause) | S | Read-only |
| POST | `/reports/export` | `crm:report:export` | `ExportReportRequest` (report_code, filters, format `CSV` — deviation 1.2) → `CrmExportResultDto` (download_url `/api/v1/crm/reports/export/{token}`, row_count, format, generated_at) | S | Export CSV qua token (`GET .../export/{token}`, `text/csv`, `no-store`); `XLSX`/khác → 400 `CRM_INVALID_ENUM` (`allowed=["CSV"]`); giới hạn dòng → 422 `CRM_EXPORT_TOO_LARGE`; không cắt im lặng |

> **Deviation 1.2 — export CSV-only (so với bản 1.1 ghi `XLSX/CSV`):** cả 3 endpoint `POST /reports/export`, `POST /receivables/aging/export`, `POST /audit/export` chỉ nhận `format=CSV` (mặc định `CSV`); `XLSX` hoặc giá trị khác → 400 `CRM_INVALID_ENUM` (`errors[{field:"format", code:"VALIDATION_INVALID_ENUM", params:{allowed:["CSV"]}}]`). File tải qua `GET .../export/{token}` (`text/csv`, `Content-Disposition: attachment`, `Cache-Control: no-store`). `AC-16` vẫn đạt (QA test CSV Pass; `XLSX` ghi `Not Run/Deviation`); **backlog Architect/BA** — xem §5.17.2.

### 5.14. Nhóm N — Settings, Tenant Config & Forms

Filter cấu hình nhỏ dùng List; ghi cấu hình cần permission `crm:settings:manage`/`crm:sla:manage`; audit diff; hiệu lực cho thao tác mới, không làm sai dữ liệu đã ghi.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/settings` | `crm:settings:read` | — → `CrmTenantSettingsDto` | S | Read-only |
| PUT | `/settings` | `crm:settings:manage` | `UpdateSettingsRequest` (lead_layer_enabled, discount thresholds, preorder_backorder_enabled, csat_enabled, credit_override_enabled, lead_sla_hours, sla_work_hours, workflow_definition_map, currency_code, timezone) → `CrmTenantSettingsDto` | S | Validate; audit Core/diff; không làm sai dữ liệu đã ghi; `settings_version++`; idempotent theo payload/version? |
| GET | `/settings/lead-assignment-rules` | `crm:settings:read` | — → `LeadAssignmentRuleDto` | L | Read-only |
| POST | `/settings/lead-assignment-rules` | `crm:settings:manage` | `CreateAssignmentRuleRequest` → `LeadAssignmentRuleDto` | S | Validate danh sách nhân viên qua `EmployeeDirectoryPort`; audit |
| PUT | `/settings/lead-assignment-rules/{id}` | `crm:settings:manage` | `UpdateAssignmentRuleRequest` → `LeadAssignmentRuleDto` | S | Audit/diff |
| DELETE | `/settings/lead-assignment-rules/{id}` | `crm:settings:manage` | — → `DeletedDto` | S | Xóa/disable; idempotent |
| GET | `/settings/duplicate-rules` | `crm:settings:read` | — → `DuplicateRuleDto` | L | Read-only |
| POST | `/settings/duplicate-rules` | `crm:settings:manage` | `CreateDuplicateRuleRequest` (field_code `TAX_CODE/PHONE/EMAIL`, mode `WARN/BLOCK`, applies_to `LEAD/ACCOUNT/BOTH`, is_active?) → `DuplicateRuleDto` | S | **Additive 1.2 (B4, ngoài DES-API 1.1; Pending Owner/Architect)**: unique `(tenant_id, field_code, applies_to)`; trùng → 409 `CRM_DUPLICATE_RULE_EXISTS`; audit `crm_field_diffs`; auditor → 403 `SOD_VIOLATION`; chi tiết §5.17.1 |
| PUT | `/settings/duplicate-rules/{id}` | `crm:settings:manage` | `UpdateDuplicateRuleRequest` (mode, applies_to, is_active) → `DuplicateRuleDto` | S | Audit/diff |
| GET | `/settings/sla-policies` | `crm:sla:read` | — → `SlaPolicyDto` | L | Read-only |
| POST | `/settings/sla-policies` | `crm:sla:manage` | `CreateSlaPolicyRequest` → `SlaPolicyDto` | S | Audit |
| PUT | `/settings/sla-policies/{id}` | `crm:sla:manage` | `UpdateSlaPolicyRequest` → `SlaPolicyDto` | S | Audit/diff; chỉ áp ticket mới hoặc tính lại theo quyết định (ghi rõ) |
| DELETE | `/settings/sla-policies/{id}` | `crm:sla:manage` | — → `DeletedDto` | S | Chặn nếu còn ticket mở dùng policy? 409 `CRM_SLA_POLICY_IN_USE` |
| GET | `/forms/{entityType}/schema` | `crm:workspace:read` | `branch_id?` → `FormSchemaDto` (resolved 3-tier qua `FormDefinitionQueryApi`: form_id, form_version, schema_json, system_locked_fields, scope_level) | S | Read-only; module `form` tắt → 403 `MODULE_DISABLED_FOR_TENANT`; `entityType` sai → 400 `CRM_INVALID_ENUM` |
| GET | `/forms/snapshots` | `crm:workspace:read` | filter `entity_type`, `entity_id` → `FormSnapshotDto` | P | Read-only append-only snapshot |

### 5.15. Nhóm O — Audit & Lineage

Filter audit: `entity_type`, `entity_id`, `decision`, `changed_by`, `date_from`/`date_to`, `q`; sort: `decided_at`/`changed_at`/`created_at`.

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| GET | `/audit/approvals` | `crm:audit:read` | filter/sort → `ApprovalHistoryDto` | P | Read-only; append-only |
| GET | `/audit/field-diffs` | `crm:audit:read` | filter/sort → `FieldDiffDto` | P | Read-only; append-only |
| GET | `/audit/lineage` | `crm:audit:read` | `entity_type`, `entity_id` → `LineageGraphDto` (nodes, edges) | S | Read-only; chuỗi `Lead -> Account -> Opp -> Quote -> SO -> Reservation/Delivery -> AR -> RMA/Ticket` |
| GET | `/audit/entities/{entityType}/{entityId}` | `crm:audit:read` | — → `AuditBundleDto` (approval_history, field_diffs, lineage, ledger refs) | S | Dùng cho Drawer `?drawer=audit`; read-only |
| POST | `/audit/export` | `crm:audit:read` | `ExportAuditRequest` (entityType, entityId, date range, format) → `CrmExportResultDto` | S | Export bằng chứng kiểm toán; giới hạn dòng → `CRM_EXPORT_TOO_LARGE`; audit hành vi export (Core audit nếu có) |

### 5.16. Nhóm P — Document Output & Email

Tích hợp `DocumentOutputApi`/`DocumentEmailApi` (đã triển khai 1.2, xem `ADR-S14-002` §3/§13); kiểm cả `crm:document:output` và quyền doctpl tương ứng (`doctpl:output:export`/`doctpl:email:send`); module `document-template` tắt → 403 `MODULE_DISABLED_FOR_TENANT` (`module="document-template"`).

| Method | Path | Permission | Request → Response | Kiểu | Side effects / Idempotency |
| :--- | :--- | :--- | :--- | :---: | :--- |
| POST | `/documents/render` | `crm:document:output` | `RenderCrmDocumentRequest` (entity_type, entity_id, template_code?, template_id?, template_version_id?, format `PDF/DOCX/XLSX/HTML`, runtime_params?, idempotency_key) → `DocumentRenderResultDto` (snapshot_id, document_code, format, document_type, watermark_mode, watermarked, verify_token, issued_at) | S | Chuẩn bị `mergeData` từ DB CRM; gọi `DocumentOutputApi.render` cùng transaction; xác định `watermark_mode = DRAFT_PENDING_APPROVAL` server-side cho Quotation/SO/Contract/RMA ở `DRAFT`/`PENDING_APPROVAL`; ghi `crm_document_links`; idempotent. `template_code` truyền qua field additive `RenderRequest.templateCode`; mã thật → `template_code`, UUID → `template_code: null` + `template_id` (`BUG-825`); cả hai null → resolve mặc định theo document_type (200) |
| POST | `/documents/email` | `crm:document:output` | `SendCrmEmailRequest` (entity_type, entity_id, template_code?, template_id?, snapshot_id?, language, to[], cc[], bcc[], runtime_params?, idempotency_key) → `EmailSendResultDto` (email_log_id, status, subject, queued_at) | S | Gọi `DocumentEmailApi.send` (field additive `SendEmailCommand.templateCode`); ghi `crm_email_logs`; event `doctpl.email.sent` từ doctpl cập nhật timeline; `idempotency_key` bắt buộc; `template_code: null` + `template_id: <uuid>` cho UUID, mặc định null → 200 |
| GET | `/documents` | `crm:document:read` | filter entity_type/entity_id/document_type/date/q → `DocumentLinkDto` | P | Read-only |
| GET | `/documents/{id}` | `crm:document:read` | — → `DocumentLinkDto` | S | Read-only |
| POST | `/documents/{id}/download-url` | `crm:document:read` | `{}` → `SignedUrlDto` (url, expires_at) — gọi `DocumentOutputApi.downloadUrl(snapshotId, "CRM_DOCUMENT_DOWNLOAD")` → `SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)` | S | Signed URL HMAC/TTL 300s + download ledger; không lưu token vào DB/log; UI tải bằng `HttpClient` blob + `Authorization` từ `SESSION_TOKEN_KEY` (không token trên URL/history); lỗi 401/403/404/**410 `DOCTPL_SIGNED_URL_EXPIRED`**; `document-template` tắt → 403 `MODULE_DISABLED_FOR_TENANT`; link/snapshot lạ/ngoài scope → 404 `CRM_DOCUMENT_NOT_FOUND` |
| GET | `/emails` | `crm:document:read` | filter entity_type/entity_id/status/date → `EmailLogDto` | P | Read-only |
| GET | `/emails/{id}` | `crm:document:read` | — → `EmailLogDto` | S | Read-only |
| POST | `/emails/{id}/resend` | `crm:document:output` | `ResendEmailRequest` (idempotency_key) → `EmailSendResultDto` | S | Gọi doctpl resend; ghi log mới liên kết; `idempotency_key`; không sửa email cũ |

> **Kiểm chứng 1.2 (`TR-S14-001` 1.2):** `document.*` 25/25 (4 loại PDF + watermark + glyph dấu 11/11, `DejaVuSans` Type0); `signed.*` 6/6 (401/403/404/410 expired sau TTL 300s + 20s); `email.*` 7/7; `CrmDocumentApiIntegrationTest` 4/4; `DocumentTemplateContractsIntegrationTest` 9/9; `BUG-824`/`BUG-825` Verified.

> **Quy ước subresource:** mọi subresource list/detail (`/accounts/{id}/orders`, `/quotations/{id}/versions/{versionId}`, `/sales-orders/{id}/lines`, `/sales-orders/{id}/deliveries`, `/contracts/{id}/milestones`, `/sales-returns/{id}/lines`, `/sales-returns/{id}/settlements`, `/tickets/{id}/sla-events`, `/tickets/{id}/csat`, `/audit/*`, `/documents/*`, `/emails/*`) dùng đúng 4 khuôn mẫu, kiểm scope + RLS, và **phải có integration test 200/4xx** (không 500). Không endpoint nào trả mảng trần.

---

### 5.17. Additive, Deviation & Contract Assumptions Thực Tế (1.2 — `TR-S14-001` 1.2 QA Pass)

> Các mục dưới đây ghi đúng những gì **đã triển khai thực tế** (nguồn: code + `TR-S14-001` 1.2). Không thay thế §1–§5 (thiết kế nền 1.1); không tạo approval mới; các mục Pending Owner/Architect được giữ nguyên trạng thái.

#### 5.17.1. Endpoint additive `POST /api/v1/crm/settings/duplicate-rules` (B4 — Pending Owner/Architect)

| Hạng mục | Contract đã triển khai |
| :--- | :--- |
| Vị trí / trạng thái | Ngoài DES-API §5.14 bản 1.1; **additive** (không đổi endpoint hiện hữu); **B4 Pending Owner/Architect** (backlog) |
| Method / path / auth | `POST /api/v1/crm/settings/duplicate-rules`; Tenant Bearer; `@RequirePermission("crm:settings:manage")`; module `crm` tắt → 403 `MODULE_DISABLED_FOR_TENANT`; tenant lấy từ `TenantContext` + RLS |
| Request DTO | `CreateDuplicateRuleRequest` (snake_case `@JsonProperty`): `field_code` (`TAX_CODE\|PHONE\|EMAIL`, bắt buộc), `mode` (`WARN\|BLOCK`, bắt buộc), `applies_to` (`LEAD\|ACCOUNT\|BOTH`, bắt buộc), `is_active` (boolean tùy chọn, mặc định `true`) |
| Response | Single HTTP 200: `{ "success": true, "code": "CRM_DUPLICATE_RULE_CREATED", "message": "Duplicate rule created.", "params": {}, "data": { "id", "field_code", "mode", "applies_to", "is_active", "created_at", "updated_at" } }` (`DuplicateRuleDto`) |
| Validation | Thiếu field → 400 `CRM_VALIDATION_FAILED` (`errors[{field, code:"VALIDATION_REQUIRED"}]`); enum sai → 400 `CRM_INVALID_ENUM` (`errors[{field, code:"VALIDATION_INVALID_ENUM", params:{allowed}}]`) |
| Nghiệp vụ / trùng | Unique `(tenant_id, field_code, applies_to)`; đã tồn tại → 409 `CRM_DUPLICATE_RULE_EXISTS`; update id không tồn tại/khác tenant → 404 `CRM_DUPLICATE_RULE_NOT_FOUND`; `field_code` không đổi khi update (`UpdateDuplicateRuleRequest`: `mode`, `applies_to`, `is_active`) |
| SoD / audit / event | `CrmSodGuard.requireNotAuditor` → 403 `SOD_VIOLATION` (`params.action = DUPLICATE_RULE_CREATE\|DUPLICATE_RULE_UPDATE`, `params.actor_role = AUDITOR`); ghi `crm_field_diffs` (`entity_type=DUPLICATE_RULE`, `field_name=rule`, reason `CREATE`/`UPDATE`); không có `idempotency_key`, không phát outbox event |

#### 5.17.2. Deviation export CSV-only

- `POST /api/v1/crm/reports/export`, `POST /api/v1/crm/receivables/aging/export`, `POST /api/v1/crm/audit/export`: chỉ chấp nhận `format=CSV` (mặc định `CSV` khi bỏ trống); `XLSX` hoặc giá trị khác → 400 `CRM_INVALID_ENUM` (`params.allowed=["CSV"]`).
- Tải file: `GET /api/v1/crm/reports/export/{token}`, `GET /api/v1/crm/receivables/aging/export/{token}`, `GET /api/v1/crm/audit/export/{token}` → `text/csv`, `Content-Disposition: attachment`, `Cache-Control: no-store`; token ngắn hạn; vượt giới hạn dòng → 422 `CRM_EXPORT_TOO_LARGE`.
- `AC-16` vẫn đạt (QA test CSV Pass); `XLSX` ghi `Not Run/Deviation`; **backlog Architect/BA**.

#### 5.17.3. Document output/email additive & tải tệp

- `DocumentOutputApi.downloadUrl(UUID snapshotId, String reason) → SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)`; `CrmDocumentService.downloadUrl` trả `SignedUrlDto(url, expires_at)`; `POST /documents/{id}/download-url` giữ 403 `MODULE_DISABLED_FOR_TENANT` (module `document-template` tắt) và 404 `CRM_DOCUMENT_NOT_FOUND` (snapshot/link không tồn tại hoặc ngoài scope); UI tải qua `HttpClient` blob + `Authorization` từ `SESSION_TOKEN_KEY` (không token trên URL/history), xử lý 401/403/404/410; QA đã test 200/401/403/404/410 expired.
- `templateCode` additive trên `DocumentOutputApi.RenderRequest` và `DocumentEmailApi.SendEmailCommand` (constructor 10 tham số cũ giữ nguyên, delegate `templateCode=null`); CRM gửi `template_code` cho mã thật hoặc `template_code: null` + `template_id` khi UUID; mặc định `null` → 200; QA `BUG-825` Verified.
- Event `doctpl.email.sent`/`doctpl.output.issued` (tên thật trong code/`TR-S14-001` 1.2; không phải `doctpl.output.rendered`) phát từ `document-template` với `source_module='document-template'` sau `TASK-816`/`BUG-824`; CRM ghi activity `EMAIL` idempotent; các dòng lịch sử trước fix vẫn `core` (không backfill); QA `BUG-824` Verified.

#### 5.17.4. Contract assumptions / deviation thực tế

| # | Endpoint / DTO | Thực tế triển khai | Ghi chú |
| :---: | :--- | :--- | :--- |
| 1 | `GET /price-lists` | Chưa có tham số `q`; filter hiện có `applies_to`, `is_active`, `customer_id`, `tier`, `branch_id`, `valid_on` | Không chặn AC; cần tìm kiếm bảng giá → backlog |
| 2 | `GET /reports/receivables-aging` | Nhận `as_of`, `branch_id`; bỏ qua `aging_bucket` | Lọc theo rổ tuổi nợ dùng `/receivables/aging/customers` |
| 3 | `UpdateLeadRequest` | Không đổi `status`; chuyển trạng thái qua `/assign`, `/convert`, `/disqualify` | Đúng state machine |
| 4 | `note` quotation | Chỉ có ở `SubmitQuotationRequest`/`AcceptQuotationRequest`/`ConvertQuotationRequest`; không có cột DB | Không kỳ vọng lưu cột `note` |
| 5 | `POST /api/v1/crm/settings/duplicate-rules` | Additive ngoài DES-API 1.1 (xem §5.17.1) | B4 Pending Owner/Architect |
| 6 | Export `XLSX` | Không hỗ trợ; CSV-only (xem §5.17.2) | Deviation/backlog Architect/BA |

#### 5.17.5. Mục mở & liên kết thực tế

- **B3** (form `SYSTEM` tier = tenant-visible `scope_level=SYSTEM`, chưa có global cross-tenant row; `AC-22` đạt qua TENANT/BRANCH + system locked fields + snapshot + schema `CRM_*` 200) — **Pending Owner/Architect**.
- **B5** (RLS production seeder global role cần datasource owner/BYPASSRLS hoặc phương án migration/DBA; RLS fail-closed không đổi) — **Pending Owner/Architect/vận hành**.
- **`BUG-815`** (bin-aware reservation, kho `bin_mode=SIMPLE`; Medium **Open — Deferred** theo PM decision 2026-12-23; workaround `bin_mode=NONE`; owner `sdlc-developer`; đích Sprint 15 backlog + Architect; không chặn QA Pass) — xem `ADR-S14-002` 1.2 §13.6.
- **`DEV-S14-ROUTE-01`** (route deviation) — xem `DES-UI-S14-001` 1.2 §2.4.

---

### 5.18. Binding `task_id` — Open Workflow Link Của Entity (1.3 — `IR-09`/`BUG-841`/`TASK-823`)

> Nguồn: `REV-S14-006` 1.0 §4.2 (`IR-09`, High); `BUG-841` (GitHub #208); `TASK-823` (#209); ngày 2026-12-28. Bản 1.3 bổ sung quy định binding cho 4 endpoint approval-action đã có trong §5.6/§5.8/§5.9/§5.10; **không** đổi method/path/auth/permission/happy path 200, không thêm endpoint, không tạo approval mới. Contract in-process chi tiết tại [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.3 §4.4 và đính chính tại [ADR-S14-003](../../05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.1 D-05.

#### 5.18.1. Quy định bắt buộc

- **Caller CRM chịu trách nhiệm binding:** trước khi gọi `WorkflowCommandPort.act` (`workflows.act`), caller nội bộ CRM (service xử lý endpoint) **phải xác minh** `ApprovalActionRequest.task_id` là task đang mở (`PENDING` hoặc `IN_PROGRESS`) thuộc workflow instance của open link của **chính entity đang xử lý** (`link.workflowInstanceId`). Không tin `task_id` do client gửi.
- **Engine không thay thế kiểm tra này:** `WorkflowCommandPort.act` → `WorkflowEngineService.act` chỉ kiểm task thuộc tenant, trạng thái task, `actor ∈ assignees ∪ candidates`, self-approval (`initiator != actor`) và điều kiện từng action; engine **không biết** entity/link CRM nào. Không đổi chữ ký `WorkflowCommandPort.act`/`WorkflowResource` trong phạm vi 1.3.
- **Helper đề xuất:** `CrmWorkflowSupport.requireOpenLinkTask(CrmWorkflowLink link, UUID taskId)` (hoặc tương đương) dùng `progress(link.workflowInstanceId)` (có thể đối chiếu `pendingTaskId(tenantId, entityType, entityId)`) để xác nhận `taskId` tồn tại trong instance và ở trạng thái `PENDING`/`IN_PROGRESS`.
- **Nhánh lỗi (mọi nhánh trả 4xx trước mọi mutation):**
  - `task_id == null` → giữ validation bắt buộc hiện có: **400 `CRM_VALIDATION_FAILED`** (`errors[0].field="task_id"`, `errors[0].code="VALIDATION_REQUIRED"`).
  - Không có open link cho entity hoặc `progress(link.workflowInstanceId)` null/không có task (fail-closed) → **409 `CRM_WORKFLOW_LINK_NOT_FOUND`** (params theo entity hiện hữu `contract_id`/`quotation_id`/`rma_id`/`receipt_id` hoặc `{}`).
  - `task_id` không thuộc `link.workflowInstanceId` / không tồn tại trong instance / task không ở `PENDING`/`IN_PROGRESS` → **400 `CRM_VALIDATION_FAILED`** với `errors[0].field="task_id"`, `errors[0].code="VALIDATION_INVALID"`.
  - Không thêm mã lỗi mới (`CRM_WORKFLOW_TASK_MISMATCH` không dùng); dùng mã sẵn có `CRM_VALIDATION_FAILED` + field `task_id` + `VALIDATION_INVALID` và `CRM_WORKFLOW_LINK_NOT_FOUND` (i18n `crm.error.workflow_link_not_found` đã có trong `vi`/`en`).
- **Không mutate khi lỗi:** mọi nhánh 4xx trên **không** gọi `workflows.act`, không `completeLink`, không đổi trạng thái entity, không ghi `crm_approval_history`/`crm_field_diffs`/`crm_receivable_ledger`, không phát event/outbox, không đổi task của entity đích hay của instance khác.
- **Thứ tự:** thực hiện sau khi có `link` OPEN (từ `findOpenLink(tenantId, entityType, entityId)`) và **trước** `workflows.act`; có thể đặt trước hoặc sau khối SoD theo thứ tự implementation hiện có, miễn trả 4xx trước mọi mutation (vi phạm SoD vẫn `403 SOD_VIOLATION` như hiện hữu).
- **Happy path 200 giữ nguyên:** `task_id` đúng task mở của entity + actor hợp lệ (assignee/candidate, SoD pass) → `workflows.act`, callback/`completeLink`/đổi trạng thái/audit/event như trước; `idempotency_key` giữ như hiện hữu (replay cùng key trả kết quả cũ như hiện trạng).

#### 5.18.2. Phạm vi 4 endpoint & service

| Endpoint | Service (method) | Entity type | Permission | Success code (200, giữ nguyên) | Ghi chú SoD/callback hiện hữu |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `POST /api/v1/crm/contracts/{id}/approval-action` | `CrmContractService.approvalAction` | `CONTRACT` | `crm:contract:approve` | `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` | SoD `CONTRACT_APPROVE`; callback cập nhật `ACTIVE`/`REJECTED` |
| `POST /api/v1/crm/quotations/{id}/approval-action` | `CrmQuotationService.approvalAction` | `QUOTATION` | `crm:quotation:approve` | `CRM_QUOTATION_APPROVAL_ACTION_SUCCESS` | SoD `QUOTATION_APPROVE`; callback cập nhật `APPROVED`/`REJECTED` |
| `POST /api/v1/crm/sales-returns/{id}/approval-action` | `CrmRmaService.approvalAction` | `RMA` | `crm:rma:approve` | `CRM_RMA_APPROVAL_ACTION_SUCCESS` | SoD `RMA_APPROVE`; `APPROVED` → `InventoryVoucherApi.createReturnIn` cùng transaction |
| `POST /api/v1/crm/payment-receipts/{id}/reversal-action` | `CrmReceivableService.reversalAction` | `PAYMENT_RECEIPT` | `crm:payment:reverse` | `CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS` | SoD `PAYMENT_REVERSE_APPROVE`; callback tạo bút toán `REVERSAL` |

#### 5.18.3. Request / Response / Lỗi

Request DTO `ApprovalActionRequest` (snake_case `@JsonProperty`, không đổi so với 1.2): `task_id` (UUID, bắt buộc — task đang mở của open link workflow của chính entity), `action` (`APPROVE`/`REJECT`), `comment` (bắt buộc khi `REJECT`), `idempotency_key` (tùy chọn).

| HTTP | `code` | Khi nào | `params` / `errors` |
| :---: | :--- | :--- | :--- |
| 200 | `CRM_<...>_APPROVAL_ACTION_SUCCESS` / `CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS` (giữ nguyên) | Task đúng thuộc open link + actor hợp lệ + SoD pass | Single `{ success: true, code, message, params, data: <Entity>DetailDto }` |
| 400 | `CRM_VALIDATION_FAILED` | `task_id` thiếu/`null` | `errors[{ "field": "task_id", "code": "VALIDATION_REQUIRED" }]` |
| 400 | `CRM_VALIDATION_FAILED` | `task_id` không thuộc `link.workflowInstanceId`, không tồn tại trong instance, hoặc task không ở `PENDING`/`IN_PROGRESS` | `errors[{ "field": "task_id", "code": "VALIDATION_INVALID" }]` |
| 409 | `CRM_WORKFLOW_LINK_NOT_FOUND` | Không có open link cho entity hoặc `progress(link.workflowInstanceId)` null/không có task (fail-closed) | `params` theo entity hiện hữu hoặc `{}` |
| 403 | `SOD_VIOLATION` | Vi phạm SoD (giữ hiện hữu) | `action`, `actor_role` |
| 403/404/409/422 | Các mã hiện hữu (module/tắt, thiếu quyền, entity không tồn tại, sai trạng thái, `action` sai, thiếu `comment`, lỗi tích hợp) | Không đổi so với 1.2 | Không đổi |

#### 5.18.4. Kiểm chứng bắt buộc (Dev/QA)

- Integration test **PostgreSQL 16 + Redis 7 thật** (DB/Redis riêng, không H2/mock DB, không `.spec.ts`) bổ sung cho cả 4 endpoint:
  1. Caller có permission duyệt + là assignee/candidate của một task khác gửi `task_id` của task khác đó → **400 `CRM_VALIDATION_FAILED`** (`errors[0].field="task_id"`, `errors[0].code="VALIDATION_INVALID"`); snapshot task của cả hai workflow, entity đích, link đích, event/audit **không đổi**.
  2. Cross-role: `BRANCH_MANAGER` dùng task RMA để duyệt contract → 400; `CFO` dùng task contract để duyệt RMA → 400 (các chiều tương tự nếu phù hợp).
  3. Caller hợp lệ + task đúng → **200** (happy path hiện hữu giữ nguyên).
  4. `task_id` null → 400 `VALIDATION_REQUIRED`; entity không có open link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`.
- QA retest cập nhật **cùng `TR-S14-001`** (version > 1.9, giữ lịch sử, evidence mới unique nếu có ảnh/API mới); independent reviewer xác nhận lại `IR-09` trước khi đóng Sprint 14. Bản 1.3 **không** ghi QA Pass, **không** đổi Owner acceptance/Gate.

---

### 5.19. Ghi Chú Carry-Over Sprint 15 (`BUG-815`/`832`/`836`/`837` — 1.4)

> Nguồn: carry-over Sprint 14 → Sprint 15 (`TASK-824`, `TASK-825`, `TASK-827`, `TASK-828`); `BUG-815`/`BUG-832` Medium, `BUG-836`/`BUG-837` Low; PM decision 2026-12-28. Bản 1.4 chỉ bổ sung/đồng bộ thiết kế tài liệu; **không thay đổi method/path/auth/permission/DTO/enum/4 khuôn mẫu response/mã lỗi hiện hữu**, không tạo approval mới, chưa khẳng định code/QA carry-over đã chạy.

#### 5.19.1. `BUG-815` — bin-aware inventory availability/reservation (`TASK-824`)

| Hạng mục | Contract / quyết định 1.4 |
| :--- | :--- |
| API contract | `InventoryAvailabilityApi` và `InventoryReservationApi` **giữ nguyên chữ ký/record** (`AvailabilityQuery`, `AvailabilityItem`, `ReserveRequest`, `ReserveLine`, `ReservedLine`, `ReservationResult`, `ReleaseRequest`, `ReleaseResult`); **1 `ReservedLine` trả về cho mỗi request line** (CRM map `openLines[i]` ↔ `result.lines()[i]` không đổi); không thêm endpoint/field/mã lỗi; `ReservationDto` REST hiện hữu không đổi (không trả `bin_allocations` ra ngoài). |
| Hành vi | Kho `bin_mode=NONE`: giữ nguyên hoàn toàn (bucket `bin_id NULL`). Kho `bin_mode=SIMPLE/FULL_TREE`: reserve phân bổ trên toàn bộ balance bucket của `(warehouse, sku, lot)` theo thứ tự default bin → bin khác (`code asc, id asc`) → bucket `bin_id NULL` di sản; tổng available kiểm tra khớp `InventoryAvailabilityApi` cấp kho; `alternatives` cộng toàn bộ bin; release/cancel/expire/consume trừ đúng bucket qua `bin_allocations` (`stock_reservations.bin_allocations JSONB`, migration `V12.15.1`); thiếu tổng tồn vẫn 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` với `available` là tổng toàn bin. |
| CRM consumer | `POST /sales-orders/{id}/confirm` (và `cancel`/`close-remaining`) không đổi request/response; với kho bin có đủ tổng tồn trả 200 `CONFIRMED`/`CANCELLED` như hiện hữu; lỗi thiếu tồn vẫn map 422 `CRM_ORDER_INSUFFICIENT_STOCK`. Chi tiết: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §2.1/§2.2.1/§13.6; schema/RLS/Entity Registry: `DES-DB-S14-001` 1.3 §10.5; test: §7.5. |

#### 5.19.2. `BUG-832` — `evaluateReceivables` idempotent dưới gọi đồng thời (`TASK-825`)

- `GET /api/v1/crm/receivables/aging/summary` và `GET /api/v1/crm/receivables/aging/customers` giữ nguyên contract/response; lazy-evaluate `CrmSlaService.evaluateReceivables` được tuần tự hóa theo account bằng khóa pessimistic dòng `CrmAccount` (thứ tự UUID tăng dần) trước khi kiểm/ghi `crm_processed_events` + phát outbox `crm.receivable.overdue` trong cùng transaction. Gọi song song lần đầu cả hai trả 200, đúng 1 `crm_processed_events` + 1 outbox/account; không đổi schema/migration/mã lỗi; chi tiết [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §13.9.

#### 5.19.3. `BUG-836` — đồng bộ wording `AC-21`/merge (`TASK-827`)

- Câu chữ thống nhất (theo `CONF-S14-001` 3.1 `AC-21`, không sửa `CONF` bởi Architect): "`Customer Merge` vào SoD/workflow `crm.customer_merge` khi có công nợ mở và chưa có phê duyệt workflow (không tự gộp nếu có công nợ mở khi chưa duyệt)" — tương đương `sourceOpen.signum() > 0 && approvedLink == null` tại `CrmAccountService.java:703-727`. Đã cập nhật dòng `POST /accounts/{id}/merge` tại §5.3; không đổi code/hành vi/scope/approval.

#### 5.19.4. `BUG-837` — phạm vi Tailwind build host vs image (`TASK-828`)

- Không thay đổi API contract/runtime; build design chốt content scope tường minh (`@import 'tailwindcss' source(none)` + `@source` core/shared/module) tại `DES-ARCH-S14-001` 1.3 §4.2.1 và `DEP-CRM-001` 1.7 §5 để host dist == image/served (token, selector, md5); QA verification matrix tại `DEP-CRM-001` 1.7 §5; không có migration/API change.

---

## 6. In-Process Contract APIs (Tóm Tắt; Chi Tiết Ở ADR-S14-002)

| Contract | Method / DTO | Transaction | Idempotency | Module tắt |
| :--- | :--- | :--- | :--- | :--- |
| `InventoryAvailabilityApi` (đã triển khai 1.2; bin-aware 1.4) | `PageResult<AvailabilityItem> checkAvailability(AvailabilityQuery)` | Read trong transaction caller; `pageThrough` | Không ghi DB; **1.4:** tổng cấp kho cộng mọi bucket `stock_balances` (theo bin + `bin_id NULL` di sản) và là tổng có thể giữ được | 403 `MODULE_DISABLED_FOR_TENANT` (`module="inventory"`) |
| `InventoryReservationApi` (đã triển khai 1.2; bin-aware 1.4) | `reserve(ReserveRequest)` / `release(ReleaseRequest)` | **MANDATORY** cùng JTA với confirm/cancel SO | `idempotencyKey`; trùng khác payload → 409 `INV_IDEMPOTENCY_CONFLICT`; **1.4 (`BUG-815`):** phân bổ giữ hàng theo bin cho kho `bin_mode=SIMPLE/FULL_TREE` (1 reservation row + 1 `ReservedLine`/request line, `bin_allocations JSONB` additive migration `V12.15.1`), release/cancel/expire/consume trừ đúng bucket; `bin_mode=NONE` giữ nguyên; contract/record/params/error code không đổi | 403 `MODULE_DISABLED_FOR_TENANT` |
| `InventoryVoucherApi` (đã triển khai 1.2) | `createReturnIn(CreateReturnInRequest)` | MANDATORY cùng transaction duyệt RMA | `idempotencyKey = rma-return-in:<rmaId>` | 403 `MODULE_DISABLED_FOR_TENANT` |
| `WorkflowCommandPort` (hiện hữu) | `openInstance`, `progress`, `act` | Cùng JTA khi mở/ghi link; callback transaction riêng | `idempotencyKey = crm-wf:<trigger>:<entity>:<id>:<revision>` | 403 `MODULE_DISABLED_FOR_TENANT` (`module="workflow"`); thiếu definition → 409 `CRM_WORKFLOW_DEFINITION_MISSING`. **1.3 (§5.18):** caller CRM phải xác minh `task_id` thuộc open link (`requireOpenLinkTask`) trước khi gọi `act` — engine không kiểm link; mismatch → 400 `CRM_VALIDATION_FAILED` (`task_id`/`VALIDATION_INVALID`), thiếu link/progress → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` |
| `FormResponseQueryPort` (hiện hữu) + `FormDefinitionQueryApi` (đã triển khai 1.2) | `resolveDefinition`, `findResponse`, `listResponses`, `listFiles` | Read; `PageResult`/`pageThrough` | Không ghi | 403 `MODULE_DISABLED_FOR_TENANT` (`module="form"`) |
| `DocumentOutputApi` + `DocumentEmailApi` (đã triển khai 1.2) | `render(RenderRequest)` (có `templateCode` additive), `downloadUrl(UUID snapshotId, String reason) → SignedUrl`, `send(SendEmailCommand)` (có `templateCode` additive) | Transaction request (hoặc transaction doctpl nếu cần); `DocumentOutputApi` gọi trong transaction CRM để ghi link | `idempotencyKey` render/email; `doctpl.email.sent`/`doctpl.output.issued` phát từ doctpl với `source_module='document-template'` | 403 `MODULE_DISABLED_FOR_TENANT` (`module="document-template"`) |
| `EmployeeDirectoryPort` / `OrganizationDirectoryPort` / `CatalogQueryPort` (hiện hữu) | Tra cứu batch/`PageResult` | Read | Không ghi | 403 nếu module đích tắt qua port `requireActive` |
| `ModuleStatusPort` / `IamDirectoryPort` (hiện hữu) | `isActive`, `offboardingCheck`, ... | Trong tenant GUC transaction | — | Fail-closed |
| Event CRUD | `ModuleEventPublisher.publish`; `ModuleEventHandler` | Publish trong transaction nghiệp vụ; consume transaction dispatcher | `event_id`/`idempotencyKey`; `crm_processed_events` | Dispatcher `SKIPPED` |

- **Bin-aware inventory contract (1.4 — `BUG-815`/`TASK-824`):** không thay đổi interface/DTO/record, không thêm endpoint/mã lỗi; `InventoryAvailabilityApi.checkAvailability` trả tổng theo kho trên toàn bộ bucket `stock_balances` (gồm bin) và `InventoryReservationApi.reserve` phân bổ giữ hàng trên cùng tập bucket (default bin → bin khác theo `code/id` → bucket `bin_id NULL` di sản) lưu trong `stock_reservations.bin_allocations JSONB`; `alternatives` cộng toàn bộ bin; release/cancel/expire/consume trừ đúng bucket; `bin_mode=NONE` giữ nguyên. Chi tiết quyết định/invariants/test matrix: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §2.2.1; schema/migration tại `DES-DB-S14-001` 1.3 §10.5.
- Chi tiết DTO record, payload event, ma trận transaction, lỗi/retry: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md).

---

## 7. Test Matrix (PostgreSQL & Redis Thật — Seeded/Migrated; Đã Kiểm Chứng Theo TR-S14-001 1.2)

> **Quy tắc:** JUnit 5 + RestAssured chạy trên PostgreSQL 16 & Redis 7 thật với dữ liệu seeded/migrated; **cấm H2/in-memory mock DB**; **không viết `.spec.ts`**. §7.1–§7.2 là ma trận dự kiến của bản 1.1 (giữ lịch sử); **kết quả thực tế** của triển khai được ghi tại §7.4 (nguồn `TR-S14-001` 1.2 — QA Pass).

### 7.1. Test class dự kiến (module `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/...`)

| Nhóm | Test class dự kiến | Phạm vi chính |
| :--- | :--- | :--- |
| Module lifecycle | `CrmModuleLifecycleIntegrationTest` | ModuleRegistry 11, permission 159, seed 3 vai trò mới + mapping quyền, manifest `/apps/crm`, toggle off/on, data retention |
| RLS/Tenant | `CrmRlsIntegrationTest` | 41 bảng RLS ENABLE/FORCE; GUC thiếu fail-closed; 0 dòng chéo tenant `openerp_app`; append-only trigger/grant |
| Lead/Account | `CrmLeadApiIntegrationTest`, `CrmAccountApiIntegrationTest` | CRUD + persistence, duplicate WARN/BLOCK, routing, convert 3-trong-1 transaction + copy/keep referrer, direct path Q1, Customer 360 overview/subresources, Referral 4 loại validate/data scope/audit/fallback + không có bảng/endpoint hoa hồng |
| Roles/Permissions | `CrmModuleLifecycleIntegrationTest`, `CrmRolePermissionIntegrationTest` | Seed 3 vai trò mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò; đăng nhập role thật kiểm permission/data scope; Auditor chỉ đọc/export; SoD self-approval chặn; 159 permission tổng |
| Opportunity/Pipeline | `CrmOpportunityApiIntegrationTest` | Kanban board, stage guardrails (lost reason), weighted forecast, URL filter parity |
| Price/Quotation | `CrmQuotationApiIntegrationTest` | Price list priority, availability (inventory API stub? **không mock DB**; dùng inventory thật hoặc seed `stock_balances`), versioning immutable, discount workflow, convert SO 1 lần |
| Sales Order/Credit | `CrmSalesOrderApiIntegrationTest`, `CrmCreditConcurrencyIntegrationTest` | Confirm sync reserve, insufficient stock rollback, cancel release, close remaining, pre-order no fake reservation; **5 request đồng thời** chỉ 1 vượt trần |
| Contract/AR | `CrmContractArApiIntegrationTest` | Milestones, receipt allocation, ledger append-only, aging 5 rổ, reversal workflow |
| RMA | `CrmRmaApiIntegrationTest` | Cap trả, 3 method, restocking fee, RETURN_IN event → STOCK_RECEIVED → settle; không giảm nợ trước event |
| Ticket/SLA/CSAT | `CrmTicketApiIntegrationTest` | SLA pause/resume, 75/100 warning event, close → CSAT, CSAT disabled, edit correction audit |
| Settings/Forms | `CrmSettingsApiIntegrationTest`, `CrmFormIntegrationTest` | Tenant config validate/audit, form 3-tier resolve, system locked, custom_fields_data/form_version |
| Audit/Lineage | `CrmAuditApiIntegrationTest` | 4-layer audit, drawer bundle, export, role Kiểm toán read-only |
| Document/Email | `CrmDocumentApiIntegrationTest` | Render watermark draft/QR, email send + `doctpl.email.sent` timeline, module tắt |
| Outbox/Idempotency | `CrmOutboxIdempotencyIntegrationTest` | `event_id` trùng, reserve/release trùng key, ledger không cộng trùng, failure backoff |
| API contract chung | `CrmApiContractIntegrationTest` | Mọi endpoint list/detail/subresource 200 đúng 4 khuôn mẫu; enum/filter invalid 400; 401/403 scope/module disabled; 404; 409; không 500; JSON snake_case khớp UI model |

### 7.2. Ma trận kiểm chứng theo loại

| Kiểm chứng | Nội dung bắt buộc | Ghi chú |
| :--- | :--- | :--- |
| 200 đúng 4 khuôn mẫu | Mọi endpoint list/detail/subresource (kể cả `/accounts/{id}/orders`, `/quotations/{id}/versions`, `/orders/{id}/lines`, `/contracts/{id}/milestones`, `/sales-returns/{id}/lines`, `/tickets/{id}/sla-events`, `/documents`) | Assert `success`, `code`, `params`, `data`; paginated đủ 5 key |
| 400 filter/enum invalid | `size` sai, enum filter sai, sort ngoài allowlist, page âm | Không 500, không message bản địa |
| 401/403 | Thiếu token; thiếu permission; scope ngoài; module CRM tắt (`MODULE_DISABLED_FOR_TENANT` params module) | RLS fail-closed |
| 404 | Không tồn tại/khác tenant | Không lộ thông tin khác tenant |
| 409/422 nghiệp vụ | Duplicate block, immutable quotation, invalid state, credit limit, insufficient stock, RMA cap, allocation exceed... | `code` + `params`/`errors` đúng |
| Concurrency | 5 request xác nhận SO đồng thời cùng customer còn 1 slot | Đúng 1 thành công/credit override; 0 vượt trần |
| Idempotency | Reserve/release/receipt/RMA/email/outbox trùng key/event | Kết quả ổn định, không double ledger |
| Outbox event | Publish trong transaction; rollback không để event; handler idempotent; retry/backoff | Kiểm `module_outbox_events` + `crm_processed_events` |
| RLS cross-tenant | Tenant A không đọc/ghi dữ liệu tenant B ở mọi bảng | `openerp_app` role |
| CRUD + persistence | Tạo/sửa/đọc lại đúng DB; soft archive; append-only | Seeded/migrated |
| Module disabled/dependency | Tắt CRM → 403 API; tắt inventory/workflow/doctpl → lỗi chuẩn, rollback đúng | Test toggle + audit |
| JSON naming | Tất cả response snake_case (`@JsonProperty`), FE model khớp key | BUG-795 pattern; không camelCase lọt |

### 7.3. Trạng thái

- **Bản 1.1 (2026-12-22, docs-only):** chưa chạy test nào; số test/class dự kiến chốt tại `07_items`/`08_testing` (PM Gate DES PASS có điều kiện `REV-S14-002`).
- **Bản 1.2 (2026-12-23, đồng bộ thực tế):** test đã được triển khai và chạy thật trên PostgreSQL 16 + Redis 7 — xem kết quả tại §7.4 (`TR-S14-001` 1.2, QA Pass). QA Dual-Mode browser trên bảng viewport `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844` thuộc `DES-UI-S14-001` 1.2 §8 / `TRACE-S14-001` 1.2.

### 7.4. Kết quả thực tế (`TR-S14-001` 1.2 — QA Pass 2026-12-23)

| Hạng mục | Kết quả thực tế |
| :--- | :--- |
| Backend tổng | **143/143 Pass** — 0 Fail/Error/Skipped (CRM 22 class/78 test + inventory 5 + doctpl 9 + form 5 + workflow 8 + notification 5 + boundary/registry 12 + foundation 4 + `UnifiedSchemaRlsTest` 11 + Core event 6); PostgreSQL 16 + Redis 7 thật, DB/Redis QA riêng `openerp_test_s14_qa3_*` + Redis `/3`,`/4`,`/5`,`/10`; không H2/mock |
| CRM API contract | `CrmApiContractIntegrationTest` 6/6; QA API checks **136/136** (envelope, 404 + `errors`/`timestamp`, page-size 400, enum 400, no-auth 401) |
| Module lifecycle | `ModuleRegistryTest` 6/6, `ModuleBoundaryArchitectureTest` 6/6, `ModuleFoundationIntegrationTest` 4/4; toggle off → 403 `MODULE_DISABLED_FOR_TENANT` (leads/overview), manifest/menu ẩn; bật lại dữ liệu còn |
| Document/email/signed | `document.*` 25/25, `signed.*` 6/6, `email.*` 7/7, `render.*` 2/2; PDF 4 loại glyph dấu 11/11; signed URL 200/401/403/404/**410 expired**; `CrmDocumentApiIntegrationTest` 4/4; probe-824 15/15, probe-825 10/10 |
| Report/export | `CrmReportApiIntegrationTest` 1/1; CSV export Pass; `XLSX` `Not Run/Deviation` (CSV-only — §5.17.2) |
| Static/QA | Static served==local 58/58; browser flows 84/84, viewport matrix 169/169, routes 38/38, ID scan 22 màn/9076 ID (0 trùng/raw key); 83 ảnh mới 100% unique nhúng `TR-S14-001` 1.2 |
| Bug | 15/16 `Verified` (`BUG-810..814`, `BUG-816..825`); `BUG-815` Medium **Open — Deferred** (PM decision 2026-12-23; workaround `bin_mode=NONE`; owner `sdlc-developer`; Sprint 15 backlog + Architect; không chặn QA Pass) |
| Not Run (TR 1.2) | XLSX export (deviation CSV-only); DOCX/HTML & VietQR visual; deep browser regression 10 module cũ (chỉ smoke 13 màn); cross-tenant UI browser; real Ionic device; real SMTP (mail mock) |

### 7.5. Test Matrix Carry-Over Sprint 15 (1.4 — Chưa Chạy; Developer/QA)

> Nguyên tắc giữ nguyên: JUnit 5 + RestAssured trên **PostgreSQL 16 + Redis 7 thật** (DB/Redis riêng, seeded/migrated; cấm H2/in-memory mock DB; không `.spec.ts`). Bảng dưới là kế hoạch kiểm chứng cho `BUG-815`/`BUG-832`/`BUG-836`/`BUG-837`; kết quả QA ghi vào **cùng `TR-S14-001` 1.11** (không tạo TR thứ hai), evidence mới nhúng đủ.

| Bug / Task | Test bắt buộc | Assertion chính |
| :--- | :--- | :--- |
| `BUG-815` / `TASK-824` | `InventoryInProcessApiIntegrationTest` (bổ sung test bin-aware): kho `SIMPLE`/`FULL_TREE` 2 bin, nhập tồn vào bin, reserve/release/cancel/expire/consume, kho thiếu tồn, hai reserve đồng thời, replay idempotent; hồi quy `bin_mode=NONE` toàn bộ suite inventory; `CrmSalesOrderApiIntegrationTest` hoặc test CRM mới kho `SIMPLE` confirm/cancel | 1 `ReservedLine`/request line; `bin_allocations` đúng bucket & tổng; `reserved_qty`/`available_qty` từng bin và availability cấp kho khớp; 422 params `available` = tổng toàn bin + `alternatives` gồm tồn trong bin kho khác; release/idempotent không trừ hai lần; CRM confirm 200 khi đủ tồn, 422 `CRM_ORDER_INSUFFICIENT_STOCK` khi thiếu; `bin_mode=NONE` không hồi quy; migration `V12.15.1`/RLS/Entity Registry pass; QA retest `bin-mode-repro` + kịch bản đa bin |
| `BUG-832` / `TASK-825` | `CrmReceivablesAgingConcurrencyIntegrationTest` (hoặc tương đương): seed tenant có khoản quá hạn; chạy song song HTTP `aging/summary` + `aging/customers?page=0&size=100` lặp ≥3–5 vòng/account mới; 2 account quá hạn concurrent; gọi lại tuần tự/reload; regression aging + outbox idempotency + full CRM suite | Cả hai HTTP 200 đúng 4 khuôn mẫu, 0 exception/500, 0 `uq_crm_processed_events`; `crm_processed_events` đúng 1 dòng/event/account; outbox `crm.receivable.overdue` đúng 1/account; không deadlock; gọi lại không tăng counts; dữ liệu aging không đổi; QA browser lần đầu/reload 0 `console.error` |
| `BUG-836` / `TASK-827` | Đối chiếu văn bản (docs review + `check-docs.mjs`): `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` §5.3 ↔ `TRACE-S14-001` §7.5 ↔ code `CrmAccountService.java:703-727` | Cùng điều kiện "có công nợ mở và chưa có phê duyệt workflow" / `sourceOpen > 0 && approvedLink == null`; không sửa code/hành vi/scope; giữ ma trận 34 AC/32 US/24 BR/13 EC; QA/PM xác nhận văn bản |
| `BUG-837` / `TASK-828` | Build host dist + build image web từ cùng baseline; so token/md5/selector; HTTP served; browser Desktop + Mobile regression (chi tiết `DEP-CRM-001` 1.7 §5) | host token == image/served token; `hostOnlySelectors=0`, `imageOnlySelectors=0`; served==image 100%; 11 module `main.js`/`styles.css` khớp; cache header đúng; 0 `console.error`, 0 regression UI; evidence mới trong `TR-S14-001` 1.11 |

---

## 8. Liên Kết

- [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) · [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [DES-ARCH-S14-001](../architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../db/01_DES-DB-S14-001_crm_database_design.md) · [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) · [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md)
- [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.9 · [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) 2.0 · [REV-S14-005](../../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 · [REV-S14-006](../../09_review/06_REV-S14-006_independent_review_post_fix.md) 1.0 §4.2 · [TASK-816](../../07_items/TASK-816_crm_qa_retest_defect_fixes_round2.md) · [TASK-823](../../07_items/TASK-823_fix_crm_approval_action_task_binding.md) · [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [BUG-824](../../07_items/BUG-824_crm_email_outbox_timeline_activity_missing.md) · [BUG-825](../../07_items/BUG-825_crm_doc_output_drawer_uuid_template_code_422.md) · [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [BUG-836](../../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) · [BUG-837](../../07_items/BUG-837_host_dist_tailwind_deviation.md) · [BUG-841](../../07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md)
- Carry-over Sprint 15: [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) · [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) · [TASK-827](../../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) · [TASK-828](../../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md)
- [api_standards.md](../../../../../.agents/rules/api_standards.md) · [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [ANL-S14-001](../../02_analysis/01_ANL-S14-001_crm_customer_workflows.md)
