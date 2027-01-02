# Entity Registry (Sổ Đăng Ký Thực Thể CSDL)

Tài liệu này mô tả cơ chế **Entity Registry** của nền tảng Open-ERP theo quy định tại `docs/system/architecture/SYSTEM_BLUEPRINT.md` mục 5.1.

---

## 1. Mục Đích

- Mọi entity CSDL của module/plugin (Core hoặc Plugin nghiệp vụ) **bắt buộc** phải đăng ký vào sổ đăng ký chung trước khi được plugin khác tham chiếu.
- Metadata đăng ký (tên entity, bảng vật lý, các trường public, quan hệ xuất ra ngoài) được lưu tập trung tại bảng PostgreSQL `sys_entity_registry`.
- Ngăn chặn truy cập chéo không kiểm soát vào cấu trúc dữ liệu nội bộ của module khác; chỉ các trường nằm trong `publicFields` mới được phép tham chiếu từ bên ngoài.

---

## 2. Cách Dùng Annotation `@RegisterEntity`

```java
@Entity
@Table(name = "users")
@RegisterEntity(
    entityName = "User",
    table = "users",
    publicFields = {"id", "email", "status", "email_verified_at", "created_at"},
    relations = {"users"}
)
public class User extends PanacheEntityBase { ... }
```

Các thuộc tính của `@RegisterEntity`:

| Thuộc Tính | Bắt Buộc | Mặc Định | Ý Nghĩa |
| :--- | :---: | :--- | :--- |
| `entityName` | Có | - | Tên định danh duy nhất của entity trong phạm vi plugin. |
| `table` | Có | - | Tên bảng vật lý (`users`, `tenants`, ...). |
| `pluginId` | Không | `core-iam` | Mã plugin sở hữu entity. |
| `storage` | Không | `postgres` | Loại lưu trữ (`postgres`, `mongodb`, ...). |
| `publicFields` | Không | `{}` | Danh sách trường được phép tham chiếu từ plugin khác. |
| `relations` | Không | `{}` | Danh sách entity/bảng có quan hệ xuất ra ngoài. |

`EntityRegistryService` quét Jandex index ngay khi ứng dụng khởi động (`StartupEvent`) và `UPSERT` metadata vào `sys_entity_registry` theo khóa duy nhất `(plugin_id, entity_name)` — nhờ đó chạy lại ứng dụng không sinh bản ghi trùng.

---

## 3. Bảng `sys_entity_registry`

Khởi tạo bởi migration `V1.0.2__entity_registry.sql`:

| Cột | Kiểu | Ý Nghĩa |
| :--- | :--- | :--- |
| `id` | UUID (PK) | Khóa chính, sinh tự động. |
| `plugin_id` | VARCHAR(100) | Mã plugin sở hữu (ví dụ `core-iam`). |
| `entity_name` | VARCHAR(100) | Tên entity. |
| `storage_type` | VARCHAR(20) | Loại lưu trữ (`postgres`, `mongodb`). |
| `table_or_collection` | VARCHAR(100) | Bảng/collection vật lý. |
| `schema_definition` | JSONB | Metadata trường public (`{"fields": [...]}`). |
| `exported_relations` | JSONB | Danh sách quan hệ xuất ra ngoài. |
| `registered_at` | TIMESTAMPTZ | Thời điểm đăng ký. |
| - | UNIQUE | Ràng buộc `(plugin_id, entity_name)`. |

---

## 4. Danh Mục Đăng Ký

- Core IAM (plugin `core-iam`): [CORE_IAM_REGISTRY.md](CORE_IAM_REGISTRY.md) — 7 entity.
- Super Admin, Cơ cấu tổ chức & Phân quyền (plugin `core-platform` / `core-organization` / `core-iam` / `core`): [SUPERADMIN_RBAC_REGISTRY.md](SUPERADMIN_RBAC_REGISTRY.md) — 13 entity (Sprint 02).
- Inventory (plugin `inventory`, Sprint 13): 25 entity bên dưới — đăng ký qua `@RegisterEntity(pluginId="inventory", schemaPattern="^tenant_[0-9a-f]{8}_inventory$", repositorySignature=...)`, Core `EntityRegistryService` UPSERT theo `(plugin_id, entity_name)`.

### 4.1. Plugin `inventory` — 25 entity (DES-DB-S13-001 §7)

| Entity | Bảng vật lý | Repository (`@PersistenceUnit("pu-inventory")`) |
| :--- | :--- | :--- |
| Warehouse | `warehouses` | WarehouseRepository |
| WarehouseZone | `warehouse_zones` | WarehouseZoneRepository |
| WarehouseRack | `warehouse_racks` | WarehouseRackRepository |
| WarehouseBin | `warehouse_bins` | WarehouseBinRepository |
| Sku | `skus` | SkuRepository |
| SkuUom | `sku_uoms` | SkuUomRepository |
| Lot | `lots` | LotRepository |
| Serial | `serials` | SerialRepository |
| StockLedgerEntry | `stock_ledger_entries` | StockLedgerEntryRepository |
| StockBalance | `stock_balances` | StockBalanceRepository |
| StockReservation | `stock_reservations` | StockReservationRepository |
| InventoryVoucher | `inventory_vouchers` | InventoryVoucherRepository |
| InventoryVoucherLine | `inventory_voucher_lines` | InventoryVoucherLineRepository |
| QcInspection | `qc_inspections` | QcInspectionRepository |
| TransferDiscrepancy | `transfer_discrepancies` | TransferDiscrepancyRepository |
| StocktakeSession | `stocktake_sessions` | StocktakeSessionRepository |
| StocktakeLine | `stocktake_lines` | StocktakeLineRepository |
| PeriodLock | `period_locks` | PeriodLockRepository |
| AvcoCostHistory | `avco_cost_history` | AvcoCostHistoryRepository |
| InventoryAuditLog | `inventory_audit_logs` | InventoryAuditLogRepository |
| ApprovalHistory | `approval_history` | ApprovalHistoryRepository |
| InventoryLineage | `inventory_lineage` | InventoryLineageRepository |
| InventoryOutbox | `inventory_outbox` | InventoryOutboxRepository |
| InventoryInbox | `inventory_inbox` | InventoryInboxRepository |
| InventoryFormSnapshot | `inventory_form_snapshots` | InventoryFormSnapshotRepository |

> Mọi field/column được khai báo trên class entity (`@Column`, `@JdbcTypeCode`, `@Enumerated`), không dùng chuỗi descriptor cho data access. Đọc bảng gốc của plugin khác bị cấm; cross-plugin dùng read-view do Core sở hữu hoặc gRPC/Kafka (ZERO REST dữ liệu).

## Module `purchasing` (`module_key = "purchasing"`, schema `public`, `pu-purchasing` — Sprint 15 / 41 bảng)

| Entity | Bảng | Repository |
| :--- | :--- | :--- |
| PurSuppliers | `pur_suppliers` | PurSuppliersRepository |
| PurSupplierKycDocuments | `pur_supplier_kyc_documents` | PurSupplierKycDocumentsRepository |
| PurSupplierBankAccounts | `pur_supplier_bank_accounts` | PurSupplierBankAccountsRepository |
| PurSupplierChangeRequests | `pur_supplier_change_requests` | PurSupplierChangeRequestsRepository |
| PurSupplierContacts | `pur_supplier_contacts` | PurSupplierContactsRepository |
| PurAvlItems | `pur_avl_items` | PurAvlItemsRepository |
| PurVendorPricelists | `pur_vendor_pricelists` | PurVendorPricelistsRepository |
| PurVendorPricelistTiers | `pur_vendor_pricelist_tiers` | PurVendorPricelistTiersRepository |
| PurSupplierScorecards | `pur_supplier_scorecards` | PurSupplierScorecardsRepository |
| PurDepartmentBudgets | `pur_department_budgets` | PurDepartmentBudgetsRepository |
| PurBudgetLedger | `pur_budget_ledger` | PurBudgetLedgerRepository |
| PurRequisitions | `pur_requisitions` | PurRequisitionsRepository |
| PurRequisitionLines | `pur_requisition_lines` | PurRequisitionLinesRepository |
| PurRfqs | `pur_rfqs` | PurRfqsRepository |
| PurRfqLines | `pur_rfq_lines` | PurRfqLinesRepository |
| PurRfqSuppliers | `pur_rfq_suppliers` | PurRfqSuppliersRepository |
| PurSupplierQuotations | `pur_supplier_quotations` | PurSupplierQuotationsRepository |
| PurQuotationLines | `pur_quotation_lines` | PurQuotationLinesRepository |
| PurBlanketOrders | `pur_blanket_orders` | PurBlanketOrdersRepository |
| PurBlanketLines | `pur_blanket_lines` | PurBlanketLinesRepository |
| PurPurchaseOrders | `pur_purchase_orders` | PurPurchaseOrdersRepository |
| PurPoLines | `pur_po_lines` | PurPoLinesRepository |
| PurPoDeliverySchedules | `pur_po_delivery_schedules` | PurPoDeliverySchedulesRepository |
| PurPoPrAllocations | `pur_po_pr_allocations` | PurPoPrAllocationsRepository |
| PurPoRevisions | `pur_po_revisions` | PurPoRevisionsRepository |
| PurServiceEntrySheets | `pur_service_entry_sheets` | PurServiceEntrySheetsRepository |
| PurSesLines | `pur_ses_lines` | PurSesLinesRepository |
| PurLandedCostVouchers | `pur_landed_cost_vouchers` | PurLandedCostVouchersRepository |
| PurLandedCostAllocations | `pur_landed_cost_allocations` | PurLandedCostAllocationsRepository |
| PurVendorBills | `pur_vendor_bills` | PurVendorBillsRepository |
| PurVendorBillLines | `pur_vendor_bill_lines` | PurVendorBillLinesRepository |
| PurVendorPayments | `pur_vendor_payments` | PurVendorPaymentsRepository |
| PurPurchaseReturns | `pur_purchase_returns` | PurPurchaseReturnsRepository |
| PurPurchaseReturnLines | `pur_purchase_return_lines` | PurPurchaseReturnLinesRepository |
| PurDebitNotes | `pur_debit_notes` | PurDebitNotesRepository |
| PurPaymentAllocations | `pur_payment_allocations` | PurPaymentAllocationsRepository |
| PurApLedger | `pur_ap_ledger` | PurApLedgerRepository |
| PurTenantPolicies | `pur_tenant_policies` | PurTenantPoliciesRepository |
| PurApprovalLogs | `pur_approval_logs` | PurApprovalLogsRepository |
| PurFieldAuditDiffs | `pur_field_audit_diffs` | PurFieldAuditDiffsRepository |
| PurDocumentLineage | `pur_document_lineage` | PurDocumentLineageRepository |

## Module `accounting` (`module_key = "accounting"`, schema `public`, `pu-accounting` — Sprint 17 / 50 bảng)

| Entity | Bảng | Repository |
| :--- | :--- | :--- |
| AccAccounts | `acc_accounts` | AccAccountsRepository |
| AccApprovalLogs | `acc_approval_logs` | AccApprovalLogsRepository |
| AccArApAllocations | `acc_ar_ap_allocations` | AccArApAllocationsRepository |
| AccArApOffsetLines | `acc_ar_ap_offset_lines` | AccArApOffsetLinesRepository |
| AccArApOffsets | `acc_ar_ap_offsets` | AccArApOffsetsRepository |
| AccAssetEvents | `acc_asset_events` | AccAssetEventsRepository |
| AccAuditAdjustments | `acc_audit_adjustments` | AccAuditAdjustmentsRepository |
| AccBankReconRules | `acc_bank_recon_rules` | AccBankReconRulesRepository |
| AccBankStatementImports | `acc_bank_statement_imports` | AccBankStatementImportsRepository |
| AccBankStatementLines | `acc_bank_statement_lines` | AccBankStatementLinesRepository |
| AccCashAccounts | `acc_cash_accounts` | AccCashAccountsRepository |
| AccCashVouchers | `acc_cash_vouchers` | AccCashVouchersRepository |
| AccCashflowCategories | `acc_cashflow_categories` | AccCashflowCategoriesRepository |
| AccCitTaxRuns | `acc_cit_tax_runs` | AccCitTaxRunsRepository |
| AccClosingRuns | `acc_closing_runs` | AccClosingRunsRepository |
| AccConsolidationRuns | `acc_consolidation_runs` | AccConsolidationRunsRepository |
| AccCostAllocationRuns | `acc_cost_allocation_runs` | AccCostAllocationRunsRepository |
| AccDepreciationRuns | `acc_depreciation_runs` | AccDepreciationRunsRepository |
| AccDisclosureFilings | `acc_disclosure_filings` | AccDisclosureFilingsRepository |
| AccDocumentLineage | `acc_document_lineage` | AccDocumentLineageRepository |
| AccEmployeeAdvances | `acc_employee_advances` | AccEmployeeAdvancesRepository |
| AccEpsCalculations | `acc_eps_calculations` | AccEpsCalculationsRepository |
| AccEquityEvents | `acc_equity_events` | AccEquityEventsRepository |
| AccExpenseClaimLines | `acc_expense_claim_lines` | AccExpenseClaimLinesRepository |
| AccExpenseClaims | `acc_expense_claims` | AccExpenseClaimsRepository |
| AccFieldAuditDiffs | `acc_field_audit_diffs` | AccFieldAuditDiffsRepository |
| AccFiscalPeriods | `acc_fiscal_periods` | AccFiscalPeriodsRepository |
| AccFixedAssets | `acc_fixed_assets` | AccFixedAssetsRepository |
| AccFsDossiers | `acc_fs_dossiers` | AccFsDossiersRepository |
| AccFsNoteEntries | `acc_fs_note_entries` | AccFsNoteEntriesRepository |
| AccFundTransfers | `acc_fund_transfers` | AccFundTransfersRepository |
| AccFxRevaluationRuns | `acc_fx_revaluation_runs` | AccFxRevaluationRunsRepository |
| AccGroupEntities | `acc_group_entities` | AccGroupEntitiesRepository |
| AccIfrsAdjustments | `acc_ifrs_adjustments` | AccIfrsAdjustmentsRepository |
| AccInboxEvents | `acc_inbox_events` | AccInboxEventsRepository |
| AccIpoProceedItems | `acc_ipo_proceed_items` | AccIpoProceedItemsRepository |
| AccJournalEntries | `acc_journal_entries` | AccJournalEntriesRepository |
| AccJournalLines | `acc_journal_lines` | AccJournalLinesRepository |
| AccOpenItems | `acc_open_items` | AccOpenItemsRepository |
| AccOpeningBalanceBatches | `acc_opening_balance_batches` | AccOpeningBalanceBatchesRepository |
| AccPaymentRequestLines | `acc_payment_request_lines` | AccPaymentRequestLinesRepository |
| AccPaymentRequests | `acc_payment_requests` | AccPaymentRequestsRepository |
| AccPaymentRunLines | `acc_payment_run_lines` | AccPaymentRunLinesRepository |
| AccPaymentRuns | `acc_payment_runs` | AccPaymentRunsRepository |
| AccPostingRules | `acc_posting_rules` | AccPostingRulesRepository |
| AccProvisionRuns | `acc_provision_runs` | AccProvisionRunsRepository |
| AccRelatedParties | `acc_related_parties` | AccRelatedPartiesRepository |
| AccTenantPolicies | `acc_tenant_policies` | AccTenantPoliciesRepository |
| AccVatDeductionRuns | `acc_vat_deduction_runs` | AccVatDeductionRunsRepository |
| AccVatInvoices | `acc_vat_invoices` | AccVatInvoicesRepository |
