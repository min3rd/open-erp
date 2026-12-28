# [DES-API-S17-001] Thiết Kế API Contract, Enums, `ResponseKey` & Error Codes (`accounting`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-API-S17-001` / Thiết kế API Contract / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-DB-S17-001](../db/01_DES-DB-S17-001_accounting_database_design.md) (v0.1), [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0), [api_standards.md](../../../../../.agents/rules/api_standards.md) §1–§6 |
| Đọc trước / đọc tiếp | Đọc trước: [DES-DB-S17-001](../db/01_DES-DB-S17-001_accounting_database_design.md) / Đọc tiếp: [DES-UI-S17-001](../ui/01_DES-UI-S17-001_accounting_ui_ux.md) |

---

## 1. Quy Ước Bất Biến (`api_standards.md` §1–§6)

- **Base Path trực tiếp:** **`/api/v1/accounting`** (Modular Monolith SME, không dùng `/api/v1/plugins/runtime/accounting`).
- **4 khuôn mẫu response:** Single (`{ success: true, code, message, params, data }`), Paginated (`{ items, page, size, total_items, total_pages }`, `page` 0-based, UI gửi `size` tường minh `20/50/100/200`), List (`{ items }`), Error (`{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }`).
- **DTO `record` định kiểu mạnh + `@JsonProperty("snake_case")`** khớp 1-1 TypeScript; cấm `Map<String, Object>`; dùng `AccountingResponseKey`; tính tiền tệ/tỷ giá 100% bằng `BigDecimal`.
- **Enum sai -> `400 ACCOUNTING_INVALID_FILTER_ENUM`**; module tắt -> **`403 MODULE_DISABLED_FOR_TENANT`** (`params.module = "accounting"`).

---

## 2. Enums Đồng Bộ Java <-> TypeScript (`1-1`)

- `AccountingMode`: `CASHBOOK_ONLY | VAS_TT133 | VAS_TT200`
- `LiquidityPolicy`: `STRICT_BLOCK | WARN_WITH_APPROVAL`
- `CashAccountType`: `CASH | BANK`
- `FiscalPeriodStatus`: `OPEN | SOFT_LOCKED | HARD_LOCKED`
- `VoucherDirection`: `RECEIPT | PAYMENT`
- `CashVoucherType`: `RECEIPT_01TT | PAYMENT_02TT | BANK_ORDER_UNC | ADVANCE_DISB | REVERSAL`
- `VoucherStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | EXECUTED | REVERSED | CANCELLED | REJECTED`
- `AdvanceStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | DISBURSED | PARTIALLY_SETTLED | SETTLED | REJECTED`
- `ClaimSettlementMode`: `NONE | EXTRA_PAYMENT | CASH_REFUND | PAYROLL_DEDUCT`
- `StatementMatchStatus`: `UNMATCHED | MATCHED | IGNORED`
- `OpenItemType`: `AR | AP | PREPAYMENT`
- `AgingBucket`: `CURRENT | DAYS_1_30 | DAYS_31_60 | DAYS_61_90 | OVER_90`
- `JournalEntryType`: `AUTO | MANUAL | REVERSAL | OPENING | CLOSING | DEPRECIATION | FX | COST_154`
- `FixedAssetType`: `FIXED_TANGIBLE | FIXED_INTANGIBLE | TOOL_242 | PREPAID_242`
- `FixedAssetStatus`: `ACTIVE | FULLY_DEPRECIATED | DISPOSED`
- `FsPeriodType`: `MONTH | QUARTER | SEMI_ANNUAL | ANNUAL`
- `FsDossierStatus`: `SELF_PREPARED | PUBLISHED_PRE_AUDIT | UNDER_AUDIT_REVIEW | AUDITED_PUBLISHED`
- `AuditAdjType`: `AJE | RJE`
- `EquityEventType`: `IPO_ISSUE | ESOP | TREASURY_419 | DIVIDEND_CASH | DIVIDEND_STOCK`
- `GroupEntityRole`: `PARENT | SUBSIDIARY | ASSOCIATE`
- `IfrsStandardCode`: `IFRS9 | IFRS15 | IFRS16`
- `DisclosureType`: `QUARTER | SEMI_ANNUAL | ANNUAL | PROFIT_EXPLANATION`
- `AuditTabType`: `APPROVAL | DIFF | LINEAGE | LEDGER`

---

## 3. Danh Mục Endpoints (`/api/v1/accounting`)

### 3.1. Tổng quan, Chế độ, `COA`, Quỹ/NH, Kỳ & Đầu kỳ (`FL01`, `FL02-S01`, `FL16`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /overview` | `accounting:view` | Single `AccOverviewDto` | `MODULE_DISABLED_FOR_TENANT` |
| `GET /settings/policy` · `PUT /settings/policy` | `accounting:settings:manage` | Single `AccPolicyDto` | `400 ACCOUNTING_SOD_REASON_REQUIRED` |
| `POST /settings/mode/upgrade` | `accounting:settings:manage` | Single `RetroactiveJobDto` | `409 ACCOUNTING_DOWNGRADE_FORBIDDEN` |
| `GET /settings/readiness` | `accounting:settings:manage` | Single `AccReadinessDto` | — |
| `POST /settings/bootstrap-defaults` | `accounting:settings:manage` | Single `BootstrapResultDto` | — |
| `POST /settings/demo-data/seed` | `accounting:settings:manage` | Single `DemoSeedResultDto` | `403` nếu prod cấm demo |
| `POST /settings/demo-data/reset` | `accounting:settings:manage` | Single `DemoResetResultDto` | `409 ACCOUNTING_DEMO_REFERENCED_BY_REAL` |
| `GET /accounts` · `POST /accounts` · `POST /accounts/{id}/decide` | `accounting:coa:read/manage/approve` | List / Single `AccountDto` | `409`, `403 ACCOUNTING_SOD_VIOLATION` |
| `GET /cash-accounts` · `POST /cash-accounts` · `PUT /cash-accounts/{id}` | `accounting:treasury:read/manage` | Paginated / Single `CashAccountDto` | `409` trùng số TK |
| `GET /fiscal-periods` · `POST /fiscal-periods/init-year` · `POST /fiscal-periods/{id}/lock` · `POST /fiscal-periods/{id}/request-unlock` · `POST /fiscal-periods/{id}/decide-unlock` | `accounting:period:read/manage/approve` | List / Single `FiscalPeriodDto` | `409 ACCOUNTING_CLOSING_INCOMPLETE`, `403 SoD` |
| `GET /opening-balances` · `PUT /opening-balances` · `POST /opening-balances/post` | `accounting:gl:manage` | Single `OpeningBalanceDto` | `409 ACCOUNTING_UNBALANCED_ENTRY` |

### 3.2. Thu - Chi 2 Bước, Chuyển quỹ & Tạm ứng / Hoàn ứng (`FL02`, `FL03`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /payment-requests` · `POST /payment-requests` · `POST /payment-requests/{id}/submit` · `POST /payment-requests/{id}/decide` | `accounting:request:read/create/approve` | Paginated / Single `PaymentRequestDto` | `403 SoD`, `409 ACCOUNTING_RPT_RESOLUTION_REQUIRED` |
| `GET /vouchers` · `POST /vouchers` · `POST /vouchers/{id}/decide` · `POST /vouchers/{id}/execute` · `POST /vouchers/{id}/reverse` · `POST /vouchers/{id}/reverse/decide` | `accounting:voucher:read/create/approve/execute` | Paginated / Single `CashVoucherDto` | `409 ACCOUNTING_INSUFFICIENT_LIQUIDITY`, `403 SoD` |
| `GET /fund-transfers` · `POST /fund-transfers` · `POST /fund-transfers/{id}/decide` · `POST /fund-transfers/{id}/execute` | `accounting:treasury:read/manage/execute` | Paginated / Single `FundTransferDto` | `400` nguồn==đích, `409` thiếu quỹ |
| `GET /advances` · `POST /advances` · `POST /advances/{id}/decide` · `POST /advances/{id}/disburse` · `GET /advances/balances` | `accounting:advance:read/create/approve` | Paginated / Single `EmployeeAdvanceDto` | `409 ACCOUNTING_ADVANCE_LIMIT_EXCEEDED` |
| `GET /expense-claims` · `POST /expense-claims` · `POST /expense-claims/{id}/submit` · `POST /expense-claims/{id}/settle` | `accounting:claim:read/create/approve` | Paginated / Single `ExpenseClaimDto` | `409 ACCOUNTING_DUPLICATE_VAT_INVOICE` |

### 3.3. Ngân hàng `Split-View`, `FX`, Công nợ `AR/AP`, `Offset` & `Payment Run` (`FL04`, `FL05`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `POST /bank-statements/import` · `GET /bank-statements/lines` | `accounting:bank:read/manage` | Single / Paginated | `400` sai định dạng |
| `GET /bank-statements/lines/{id}/candidates` · `POST /bank-statements/lines/{id}/match` · `POST /bank-statements/lines/{id}/quick-create` | `accounting:bank:manage` | List / Single | `409` kỳ khóa / đã khớp |
| `POST /fx-revaluations/preview` · `POST /fx-revaluations/post` | `accounting:gl:manage` | Single `FxRevaluationDto` | `409` đã chạy kỳ này |
| `GET /open-items` · `GET /open-items/aging` · `POST /allocations` · `POST /prepayments/apply` | `accounting:arap:read/manage` | Paginated / Single | `400 ACCOUNTING_ALLOC_EXCEEDS_OPEN` |
| `GET /offsets` · `POST /offsets` · `POST /offsets/{id}/decide` | `accounting:arap:manage/approve` | Paginated / Single | `400` vượt `min(AR,AP)`, `403 SoD` |
| `GET /payment-runs` · `POST /payment-runs` · `POST /payment-runs/{id}/decide` · `GET /payment-runs/{id}/export-bank` | `accounting:paymentrun:read/manage/approve` | Paginated / Single / File | `409` thiếu quỹ |

### 3.4. `Auto-Posting`, `GL`, Giá thành `154`, TSCĐ/`242`, `VAT` & Đóng sổ (`FL06`–`FL09`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /posting-rules` · `PUT /posting-rules/{id}` · `POST /posting-rules/{id}/decide` · `GET /inbox-events` · `POST /inbox-events/{id}/retry` | `accounting:matrix:read/manage/approve` | List / Single | `403 SoD`, `400` TK không hợp lệ |
| `GET /journals` · `POST /journals` · `POST /journals/{id}/decide` · `POST /journals/{id}/reverse` · `GET /ledgers/general` · `GET /ledgers/trial-balance` · `GET /reports/pnl` | `accounting:gl:read/create/approve` | Paginated / Single | `400 ACCOUNTING_UNBALANCED_ENTRY`, `409` kỳ khóa |
| `POST /cost-allocations/preview` · `POST /cost-allocations/post` | `accounting:cost:manage` | Single `CostAllocationDto` | `409` đã kết chuyển kỳ |
| `GET /fixed-assets` · `POST /fixed-assets` · `POST /fixed-assets/{id}/events` · `POST /depreciations/preview` · `POST /depreciations/post` · `POST /depreciations/{id}/reverse` | `accounting:asset:read/manage/approve` | Paginated / Single | `409 ACCOUNTING_DEPRECIATION_DUPLICATE` |
| `GET /vat-invoices` · `POST /vat-invoices` · `POST /vat-invoices/{id}/adjust` · `GET /vat-invoices/register` · `POST /vat-deductions/post` | `accounting:vat:read/manage` | Paginated / Single | `409 ACCOUNTING_DUPLICATE_VAT_INVOICE` |
| `GET /closing/{periodKey}/checklist` · `POST /closing/{periodKey}/provisions` · `POST /closing/{periodKey}/cit-tax` · `POST /closing/{periodKey}/close-911` | `accounting:closing:manage` | Single | `409 ACCOUNTING_CLOSING_INCOMPLETE` |

### 3.5. Hồ sơ BCTC, `AJE/RJE`, Vốn/`EPS`/`RPT`, Hợp nhất `TT202`, `TT96`, `IPO`, `IFRS` & Audit (`FL10`–`FL14`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /fs-dossiers` · `POST /fs-dossiers` · `GET /fs-dossiers/{id}` · `PUT /fs-dossiers/{id}/notes/{noteCode}` · `POST /fs-dossiers/{id}/approve` | `accounting:fs:read/manage/approve` | Paginated / Single | `409 ACCOUNTING_FS_UNBALANCED`, `403 SoD` |
| `POST /fs-dossiers/{id}/adjustments` · `POST /fs-dossiers/{id}/adjustments/{adjId}/decide` · `GET /fs-dossiers/{id}/compare-audit` | `accounting:audit_adj:create/approve` | Single | `400` lệch Nợ/Có, `403 SoD` |
| `GET /equity/events` · `POST /equity/events` · `POST /equity/eps/calculate` · `GET /equity/eps` | `accounting:ipo:read/manage` | Paginated / Single | `400` mẫu số `0` |
| `GET /rpt/parties` · `POST /rpt/parties` · `GET /rpt/summary` | `accounting:rpt:read/manage` | Paginated / Single | `409` trùng `RPT` |
| `GET /consolidation/entities` · `POST /consolidation/entities` · `POST /consolidation/run` · `GET /reports/segments` | `accounting:consolidation:read/manage` | List / Single | `400` tỷ lệ `> 100%` |
| `GET /disclosures` · `POST /disclosures/{id}/generate-tt96` · `GET /ipo-proceeds` · `POST /ipo-proceeds` | `accounting:ipo:read/manage` | Paginated / Single | `409 ACCOUNTING_IPO_BUDGET_EXCEEDED` |
| `GET /ifrs-adjustments` · `POST /ifrs-adjustments` · `GET /ifrs-adjustments/reconciliation` | `accounting:ifrs:read/manage` | Paginated / Single | `400` lệch Nợ/Có |
| `GET /audit/{entityType}/{entityId}` · `POST /documents/{entityType}/{id}/render` · `POST /documents/{entityType}/{id}/email` | `accounting:audit:read` / `accounting:view` | Single | `403 MODULE_DISABLED_FOR_TENANT` (`document-template`) |

---

## 4. Bộ Mã Lỗi `UPPER_SNAKE_CASE` & Ma Trận Kiểm Thử Thực Dụng Backend

- Nhóm mã lỗi chính: `ACCOUNTING_INVALID_FILTER_ENUM`, `ACCOUNTING_SOD_VIOLATION`, `ACCOUNTING_SOD_REASON_REQUIRED`, `ACCOUNTING_DOWNGRADE_FORBIDDEN`, `ACCOUNTING_UNBALANCED_ENTRY`, `ACCOUNTING_PERIOD_LOCKED`, `ACCOUNTING_INSUFFICIENT_LIQUIDITY`, `ACCOUNTING_ADVANCE_LIMIT_EXCEEDED`, `ACCOUNTING_DUPLICATE_VAT_INVOICE`, `ACCOUNTING_ALLOC_EXCEEDS_OPEN`, `ACCOUNTING_DEPRECIATION_DUPLICATE`, `ACCOUNTING_CLOSING_INCOMPLETE`, `ACCOUNTING_FS_UNBALANCED`, `ACCOUNTING_RPT_RESOLUTION_REQUIRED`, `ACCOUNTING_IPO_BUDGET_EXCEEDED`, `ACCOUNTING_DEMO_REFERENCED_BY_REAL`, `MODULE_DISABLED_FOR_TENANT`.
- **Kiểm thử JUnit 5 + RestAssured (PostgreSQL 16 + Redis 7 thật, cấm H2):** cô lập tenant RLS fail-closed; concurrency `SELECT FOR UPDATE` xuất quỹ (`EC-17`); `SoD` với `userId != employeeId`; cân bằng `BigDecimal` `GL`/`B01`/`B03` Trực tiếp == Gián tiếp; chống trùng sao kê `tx_hash` & VAT; idempotency `acc_inbox_events`; `Basic/Diluted EPS`; ngưỡng `TT96 >=10%/Lãi-Lỗ/>=5%`; `bootstrap-defaults` không ghi đè; `demo-data/reset` giữ 100% bản ghi thật.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo API Contract `/api/v1/accounting`, Enums 1-1, endpoints phủ `FL01`–`FL16` và bộ mã lỗi chuẩn | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
