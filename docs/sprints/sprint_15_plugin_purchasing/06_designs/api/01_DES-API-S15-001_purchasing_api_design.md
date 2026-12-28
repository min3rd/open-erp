# [DES-API-S15-001] Thiết Kế API Contract, Enums, `ResponseKey` & Error Codes (`purchasing`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-API-S15-001` / Thiết kế API Contract / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-DB-S15-001](../db/01_DES-DB-S15-001_purchasing_database_design.md) (v0.1), [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.0), [api_standards.md](../../../../../.agents/rules/api_standards.md) §1–§6 |
| Đọc trước / đọc tiếp | Đọc trước: [DES-DB-S15-001](../db/01_DES-DB-S15-001_purchasing_database_design.md) / Đọc tiếp: [DES-UI-S15-001](../ui/01_DES-UI-S15-001_purchasing_ui_ux.md) |

---

## 1. Quy Ước Bất Biến (`api_standards.md` §1–§6)

- **Base Path trực tiếp (Modular Monolith SME):** **`/api/v1/purchasing`** (không dùng `/api/v1/plugins/runtime/purchasing`).
- **4 khuôn mẫu response bắt buộc:** Single (`{ success: true, code, message, params, data }`), Paginated (`{ items, page, size, total_items, total_pages }`, `page` 0-based, UI gửi `size` tường minh `20/50/100/200`), List (`{ items }`), Error (`{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }`).
- **DTO `record` định kiểu mạnh + `@JsonProperty("snake_case")`** khớp 1-1 model TypeScript; cấm `Map<String, Object>` và cấm hardcode JSON key (dùng `PurchasingResponseKey`).
- **Validation hai chiều:** query enum hợp lệ → `200`; enum sai → `400 PURCHASING_INVALID_FILTER_ENUM` (không bao giờ trả `500`).
- **Module tắt:** mọi endpoint `/api/v1/purchasing/**` trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "purchasing"`).

---

## 2. Enums Đồng Bộ Java ↔ TypeScript (`1-1`)

- `PurchaseItemType`: `STOCKABLE | SERVICE_OR_EXPENSE`
- `SupplierLifecycleStatus`: `PROBATION | ACTIVE | WATCH | BLACKLISTED`
- `SupplierChangeType`: `BANK_ACCOUNT | TAX_CODE | UNBLACKLIST`
- `BudgetPeriodType`: `MONTH | QUARTER | YEAR`
- `OverBudgetPolicy`: `WARN_ESCALATE | STRICT_BLOCK`
- `PrSourceType`: `DEPARTMENT_PR | MIN_REPLENISHMENT | BACK_TO_BACK`
- `PrStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | PARTIALLY_ORDERED | ORDERED | REJECTED | CANCELLED`
- `RfqStatus`: `DRAFT | SENT | QUOTING | EVALUATING | PENDING_AWARD_APPROVAL | AWARDED | CANCELLED`
- `BlanketCapType`: `AMOUNT | QUANTITY`
- `BlanketStatus`: `DRAFT | PENDING_APPROVAL | ACTIVE | EXHAUSTED | EXPIRED | CLOSED`
- `PoType`: `STANDARD | RELEASE`
- `PoStatus`: `DRAFT | PENDING_APPROVAL | CONFIRMED | PARTIALLY_RECEIVED | FULLY_RECEIVED | CLOSED_SHORT | CANCELLED`
- `SesStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | REJECTED`
- `LandedCostMethod`: `BY_VALUE | BY_QUANTITY | BY_WEIGHT_VOLUME`
- `BillMatchStatus`: `PENDING | MATCHED | BLOCKED_MISMATCH | OVERRIDE_APPROVED`
- `SupplierScoreGrade`: `A | B | C | D`
- `ReturnSourceType`: `QC_QUARANTINE | POST_RECEIPT`
- `MatchResultCode`: `MATCHED_EXACT | MATCHED_WITHIN_TOLERANCE | BLOCKED_QTY_MISMATCH | BLOCKED_PRICE_MISMATCH | BLOCKED_BOTH`
- `PaymentType`: `BILL_PAYMENT | PREPAYMENT | REVERSAL`
- `PurchaseReturnStatus`: `DRAFT | PENDING_APPROVAL | WAITING_WAREHOUSE | RETURNED | REJECTED | CANCELLED`
- `AgingBucket`: `CURRENT | DAYS_1_30 | DAYS_31_60 | DAYS_61_90 | OVER_90`
- `AuditTabType`: `APPROVAL | DIFF | LINEAGE | LEDGER`

---

## 3. Danh Mục Endpoint Chi Tiết (`/api/v1/purchasing`)

### 3.1. Tổng quan & Nhà cung cấp 360 (`FL01`, `FL02`)

| Method & Path | Quyền | Response Archetype & Success Code | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /overview` | `purchasing:view` | Single `PurOverviewDto` / `PURCHASING_OVERVIEW_SUCCESS` | `MODULE_DISABLED_FOR_TENANT` |
| `GET /suppliers` | `purchasing:supplier:read` | Paginated `SupplierSummaryDto` / `PURCHASING_SUPPLIER_LIST_SUCCESS` | `400` enum sai |
| `POST /suppliers` | `purchasing:supplier:manage` | Single `SupplierDetailDto` / `PURCHASING_SUPPLIER_CREATED` | `409 PURCHASING_SUPPLIER_TAX_CODE_DUPLICATE` |
| `GET /suppliers/{id}` | `purchasing:supplier:read` | Single `SupplierDetailDto` / `PURCHASING_SUPPLIER_GET_SUCCESS` | `404 PURCHASING_SUPPLIER_NOT_FOUND` |
| `POST /suppliers/{id}/change-requests` | `purchasing:supplier:manage` | Single `SupplierChangeRequestDto` / `PURCHASING_CHANGE_REQUEST_CREATED` | `409 PURCHASING_CHANGE_REQUEST_PENDING` |
| `POST /suppliers/{id}/change-requests/{reqId}/decide` | `purchasing:supplier:approve` | Single `SupplierChangeRequestDto` / `PURCHASING_CHANGE_REQUEST_DECIDED` | `403 PURCHASING_SOD_VIOLATION` |
| `POST /suppliers/{id}/blacklist` | `purchasing:supplier:blacklist` | Single `SupplierDetailDto` / `PURCHASING_SUPPLIER_BLACKLISTED` | `400` thiếu lý do |
| `POST /suppliers/{id}/contacts` · `PUT /suppliers/{id}/contacts/{contactId}` | `purchasing:supplier:manage` | Single `SupplierContactDto` / `PURCHASING_CONTACT_SAVED` | `400` email sai |
| `GET /suppliers/{id}/kyc-documents` · `POST /suppliers/{id}/kyc-documents` · `PUT /suppliers/{id}/kyc-documents/{docId}` | `purchasing:supplier:read/manage` | List / Single `KycDocumentDto` / `PURCHASING_KYC_SAVED` | `400` ngày hết hạn `<` ngày cấp |
| `GET /avl` · `POST /avl` · `PUT /avl/{id}` | `purchasing:avl:read/manage` | Paginated / Single `AvlItemDto` / `PURCHASING_AVL_*` | `409 PURCHASING_AVL_DUPLICATE`, `400 PURCHASING_SUPPLIER_BLACKLISTED` |
| `GET /pricelists` · `POST /pricelists` · `PUT /pricelists/{id}` | `purchasing:avl:read/manage` | Paginated / Single `VendorPricelistDto` / `PURCHASING_PRICELIST_*` | `400 PURCHASING_PRICE_TIER_OVERLAP` |
| `GET /suppliers/{id}/scorecards` | `purchasing:supplier:read` | List `SupplierScorecardDto` / `PURCHASING_SCORECARD_LIST_SUCCESS` | — |

### 3.2. Ngân sách Phòng ban (`FL03`)

| Method & Path | Quyền | Response Archetype & Success Code | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /budgets` | `purchasing:budget:read` | Paginated `DepartmentBudgetDto` / `PURCHASING_BUDGET_LIST_SUCCESS` | — |
| `POST /budgets` | `purchasing:budget:manage` | Single `DepartmentBudgetDto` / `PURCHASING_BUDGET_CREATED` | `409 PURCHASING_BUDGET_DUPLICATE` |
| `POST /budgets/{id}/adjust` | `purchasing:budget:manage` | Single `DepartmentBudgetDto` / `PURCHASING_BUDGET_ADJUSTED` | `400 PURCHASING_BUDGET_BELOW_USED` |
| `GET /budgets/{id}/ledger` | `purchasing:budget:read` | Paginated `BudgetLedgerEntryDto` / `PURCHASING_BUDGET_LEDGER_SUCCESS` | `403` khác phòng ban |

### 3.3. Đề nghị Mua (`PR`), `RFQ`, So sánh Báo giá & Chốt thầu (`FL04`, `FL05`)

| Method & Path | Quyền | Response Archetype & Success Code | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /requisitions` · `GET /requisitions/{id}` | `purchasing:pr:read` | Paginated / Single `PrDto` / `PURCHASING_PR_*` | `404` |
| `POST /requisitions` · `PUT /requisitions/{id}` | `purchasing:pr:create` | Single `PrDto` / `PURCHASING_PR_SAVED` | `400` thiếu dòng / SKU |
| `GET /requisitions/reorder-suggestions` | `purchasing:pr:create` | Paginated `ReorderSuggestionDto` / `PURCHASING_REORDER_LIST_SUCCESS` | `403 MODULE_DISABLED_FOR_TENANT` (`inventory`) |
| `GET /requisitions/crm-demands` | `purchasing:pr:create` | Paginated `CrmDemandDto` / `PURCHASING_CRM_DEMAND_LIST_SUCCESS` | `403 MODULE_DISABLED_FOR_TENANT` (`crm`) |
| `POST /requisitions/{id}/submit` | `purchasing:pr:create` | Single `PrDto` / `PURCHASING_PR_SUBMITTED` | `409 PURCHASING_BUDGET_EXCEEDED` |
| `POST /requisitions/{id}/decide` | `purchasing:pr:approve` | Single `PrDto` / `PURCHASING_PR_DECIDED` | `403 PURCHASING_SOD_VIOLATION`, `409 PURCHASING_BUDGET_EXCEEDED` |
| `POST /requisitions/consolidate` | `purchasing:rfq:manage` | Single `ConsolidationResultDto` / `PURCHASING_PR_CONSOLIDATED` | `400 PURCHASING_PR_NOT_APPROVED` |
| `POST /requisitions/{id}/cancel` | `purchasing:pr:create` | Single `PrDto` / `PURCHASING_PR_CANCELLED` | `409 PURCHASING_PR_ALREADY_ORDERED` |
| `GET /rfqs` · `GET /rfqs/{id}` · `POST /rfqs` | `purchasing:rfq:read/manage` | Paginated / Single `RfqDto` / `PURCHASING_RFQ_*` | `400 PURCHASING_SUPPLIER_BLACKLISTED` |
| `POST /rfqs/{id}/send-invitations` | `purchasing:rfq:manage` | Single `RfqBulkMailResultDto` / `PURCHASING_RFQ_INVITATIONS_SENT` | `403 MODULE_DISABLED_FOR_TENANT` (`document-template`) |
| `POST /rfqs/{id}/quotations` | `purchasing:rfq:manage` | Single `QuotationDto` / `PURCHASING_QUOTATION_SAVED` | `400 PURCHASING_UOM_CONVERSION_MISSING` |
| `GET /rfqs/{id}/comparison` | `purchasing:rfq:read` | Single `BidComparisonMatrixDto` / `PURCHASING_BID_MATRIX_SUCCESS` | — |
| `POST /rfqs/{id}/award` | `purchasing:rfq:manage` | Single `AwardResultDto` / `PURCHASING_RFQ_AWARD_SUBMITTED` | `400 PURCHASING_AWARD_JUSTIFICATION_REQUIRED` |
| `POST /rfqs/{id}/award/decide` | `purchasing:rfq:approve` | Single `AwardResultDto` / `PURCHASING_RFQ_AWARD_DECIDED` | `403 PURCHASING_SOD_VIOLATION` |
| `POST /rfqs/{id}/requote` | `purchasing:rfq:manage` | Single `RfqDto` / `PURCHASING_RFQ_BAFO_ISSUED` | `400` chưa có báo giá vòng 1 |

### 3.4. Hợp đồng Khung, Đơn Đặt Hàng, `SES` & `Landed Cost` (`FL06`, `FL07`, `FL08`)

| Method & Path | Quyền | Response Archetype & Success Code | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /blanket-orders` · `POST /blanket-orders` · `POST /blanket-orders/{id}/submit` · `POST /blanket-orders/{id}/decide` · `POST /blanket-orders/{id}/close` | `purchasing:po:read/manage/approve` | Paginated / Single `BlanketOrderDto` / `PURCHASING_BLANKET_*` | `403 PURCHASING_SOD_VIOLATION` |
| `POST /blanket-orders/{id}/release-po` | `purchasing:po:manage` | Single `PoDetailDto` / `PURCHASING_RELEASE_PO_CREATED` | `409 PURCHASING_BLANKET_CAP_EXCEEDED` |
| `GET /orders` · `GET /orders/{id}` · `POST /orders` · `PUT /orders/{id}` | `purchasing:po:read/manage` | Paginated / Single `PoDetailDto` / `PURCHASING_PO_*` | `400 PURCHASING_AVL_REQUIRED` |
| `POST /orders/{id}/submit` · `POST /orders/{id}/decide` | `purchasing:po:manage/approve` | Single `PoDetailDto` / `PURCHASING_PO_DECIDED` | `403 PURCHASING_SOD_VIOLATION`, `409 PURCHASING_BUDGET_EXCEEDED` |
| `POST /orders/{id}/change-order` | `purchasing:po:manage` | Single `PoDetailDto` / `PURCHASING_PO_CHANGE_ORDER_CREATED` | `400 PURCHASING_PO_QTY_BELOW_RECEIVED_OR_BILLED` |
| `POST /orders/{id}/close-short` | `purchasing:po:approve` | Single `PoDetailDto` / `PURCHASING_PO_CLOSED_SHORT` | `409` đã nhận đủ |
| `GET /orders/{id}/revisions` | `purchasing:po:read` | List `PoRevisionDto` / `PURCHASING_PO_REVISIONS_SUCCESS` | — |
| `GET /orders/{id}/delivery-schedules` · `PUT /orders/{id}/delivery-schedules` | `purchasing:po:read/manage` | List `DeliveryScheduleDto` / `PURCHASING_PO_SCHEDULE_SAVED` | `400 PURCHASING_SCHEDULE_QTY_MISMATCH` |
| `GET /ses` · `POST /ses` · `POST /ses/{id}/submit` · `POST /ses/{id}/decide` | `purchasing:ses:read/create/approve` | Paginated / Single `SesDto` / `PURCHASING_SES_*` | `403 PURCHASING_SOD_VIOLATION` (`Buyer == Acceptor`), `400 PURCHASING_SES_QTY_EXCEEDED` |
| `GET /landed-costs` · `POST /landed-costs` · `POST /landed-costs/preview` · `POST /landed-costs/{id}/post` | `purchasing:cost:read/manage` | Paginated / Single `LandedCostDto` / `PURCHASING_LANDED_COST_*` | `400 PURCHASING_LANDED_COST_WEIGHT_MISSING` |

### 3.5. Hóa đơn NCC, `3-Way Match`, Thanh toán, `AP`, Trả hàng, Kiểm toán & Cấu hình (`FL09`–`FL13`)

| Method & Path | Quyền | Response Archetype & Success Code | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /bills` · `GET /bills/{id}` · `POST /bills` | `purchasing:bill:read/manage` | Paginated / Single `VendorBillDto` / `PURCHASING_BILL_*` | `409 PURCHASING_DUPLICATE_INVOICE` |
| `GET /bills/{id}/three-way-match` | `purchasing:bill:read` | Single `ThreeWayMatchViewDto` / `PURCHASING_THREE_WAY_MATCH_SUCCESS` | — |
| `POST /bills/{id}/post` | `purchasing:bill:manage` | Single `VendorBillDto` / `PURCHASING_BILL_POSTED` | `409 PURCHASING_THREE_WAY_MISMATCH` |
| `POST /bills/{id}/variance-override` · `POST /bills/{id}/variance-override/decide` | `purchasing:bill:manage/override` | Single `VendorBillDto` / `PURCHASING_VARIANCE_OVERRIDE_*` | `403 PURCHASING_SOD_VIOLATION` |
| `POST /bills/{id}/rerun-match` | `purchasing:bill:manage` | Single `ThreeWayMatchViewDto` / `PURCHASING_MATCH_RERUN_SUCCESS` | `409` hóa đơn đã ghi sổ |
| `POST /payments/{id}/reverse` · `POST /payments/{id}/reverse/decide` | `purchasing:payment:manage` / `purchasing:ap:approve` | Single `VendorPaymentDto` / `PURCHASING_PAYMENT_REVERSED` | `403 PURCHASING_SOD_VIOLATION`, `409` đã đảo |
| `POST /debit-notes/{id}/refund-receipt` | `purchasing:payment:manage` | Single `DebitNoteDto` / `PURCHASING_DEBIT_NOTE_REFUNDED` | `400` vượt số dư hoàn |
| `GET /payments` · `POST /payments` · `POST /payments/{id}/offset` | `purchasing:payment:read/manage` | Paginated / Single `VendorPaymentDto` / `PURCHASING_PAYMENT_*` | `409 PURCHASING_BANK_CHANGE_PENDING_APPROVAL` |
| `GET /ap/ledger` · `GET /ap/aging` | `purchasing:ap:read` | Paginated `ApLedgerEntryDto` / Single `ApAgingReportDto` | `400` khoảng ngày sai |
| `GET /reports/spend` · `GET /reports/price-variance` · `GET /reports/overdue-orders` | `purchasing:report:read` | Paginated / List DTO tương ứng | — |
| `GET /returns` · `POST /returns` · `POST /returns/{id}/submit` | `purchasing:return:read/manage` | Paginated / Single `PurchaseReturnDto` / `PURCHASING_RETURN_*` | `400 PURCHASING_RETURN_QTY_EXCEEDED` |
| `GET /debit-notes` · `GET /debit-notes/{id}` | `purchasing:ap:read` | Paginated / Single `DebitNoteDto` / `PURCHASING_DEBIT_NOTE_*` | — |
| `GET /audit/{entityType}/{entityId}` | `purchasing:audit:read` | Single `AuditFourLayerDto` / `PURCHASING_AUDIT_SUCCESS` | `403` ngoài scope |
| `GET /settings/policy` · `PUT /settings/policy` | `purchasing:settings:manage` | Single `TenantPolicyDto` / `PURCHASING_POLICY_*` | `400 PURCHASING_SCORECARD_WEIGHT_INVALID` |
| `GET /settings/readiness` | `purchasing:settings:manage` | Single `SmeReadinessDto` / `PURCHASING_READINESS_SUCCESS` | — |
| `POST /settings/bootstrap-defaults` | `purchasing:settings:manage` | Single `BootstrapResultDto` / `PURCHASING_DEFAULTS_BOOTSTRAPPED` | `403 MODULE_DISABLED_FOR_TENANT` (module phụ thuộc) |
| `POST /settings/demo-data/seed` | `purchasing:settings:manage` | Single `DemoDataResultDto` / `PURCHASING_DEMO_DATA_SEEDED` | `403` môi trường tắt demo |
| `POST /settings/demo-data/reset` | `purchasing:settings:manage` | Single `DemoDataResultDto` / `PURCHASING_DEMO_DATA_RESET` | `400` sai mã xác nhận `XOA DEMO` |
| `POST /documents/{entityType}/{entityId}/render` · `POST /documents/{entityType}/{entityId}/email` | `purchasing:doc:output` | Single `DocOutputResultDto` (ủy quyền `DocumentOutputApi`/`DocumentEmailApi`) | `403 MODULE_DISABLED_FOR_TENANT` |

---

## 4. Ma Trận Kiểm Thử Tích Hợp Backend Bắt Buộc (PostgreSQL 16 + Redis 7 Thật, Cấm H2)

1. Cô lập tenant RLS (`openerp_app`): truy vấn chéo tenant trả 0 dòng; tắt module trả `403 MODULE_DISABLED_FOR_TENANT`.
2. Concurrency thật (`>= 5` luồng song song): `Budget` (`BR-P04`) & `Blanket Order Cap` (`BR-P06`) chỉ đúng số giao dịch hợp lệ thành công.
3. `PurSodGuard`: kiểm case `userId != employeeId` (tự duyệt `PR/PO/Award/Change Order`, `Buyer` tự nghiệm thu `SES`, `Maker` tự duyệt đổi STK/gỡ `Blacklist`/`Variance Override`) trả `403 PURCHASING_SOD_VIOLATION`.
4. `3-Way Match` + `Multi-UoM` + `Tolerance` + Chống trùng hóa đơn (`409 PURCHASING_DUPLICATE_INVOICE`) + `PO Change Order` (`400 PURCHASING_PO_QTY_BELOW_RECEIVED_OR_BILLED`).
5. Mọi endpoint list/detail & subresource (`revisions`, `ledger`, `scorecards`, `comparison`, `three-way-match`, `audit`) trả `200` / `4xx` đúng 4 khuôn mẫu, `0` lỗi `500`, enum filter sai trả `400`.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Thiết kế đầy đủ API `/api/v1/purchasing/**`, enums, error codes và test matrix PostgreSQL/Redis thật | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
| 0.2 | 2026-12-28 | Bổ sung 10 endpoint chuyên sâu & SME Starter Pack (`kyc-documents`, `requote`, `delivery-schedules`, `rerun-match`, `payments/reverse`, `refund-receipt`, `readiness`, `bootstrap-defaults`, `demo-data/seed|reset`) đồng bộ `ANL-S15-001` v1.1 | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
