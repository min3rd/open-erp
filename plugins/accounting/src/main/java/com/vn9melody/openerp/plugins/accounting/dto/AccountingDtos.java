package com.vn9melody.openerp.plugins.accounting.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Strongly-typed Java record DTOs for Accounting (DES-API-S17-001; api_standards.md §6).
 * All JSON properties use explicit snake_case contracts matching frontend TypeScript 1-1.
 */
public final class AccountingDtos {

    private AccountingDtos() {}

    // --- Common envelopes & actions ---
    public record DecisionReq(
            @JsonProperty("decision") String decision,
            @JsonProperty("comment") String comment) {}

    public record ReasonReq(@JsonProperty("reason") String reason) {}

    public record PageResult<T>(
            @JsonProperty("items") List<T> items,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_items") long totalItems,
            @JsonProperty("total_pages") int totalPages) {
        public static <T> PageResult<T> of(List<T> items, int page, int size, long total) {
            int pages = size <= 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, pages);
        }
    }

    public record ListResult<T>(@JsonProperty("items") List<T> items) {}

    // --- Overview, Policy, Starter Pack ---
    public record AccOverviewDto(
            @JsonProperty("physical_balance") BigDecimal physicalBalance,
            @JsonProperty("pending_inflow") BigDecimal pendingInflow,
            @JsonProperty("committed_outflow") BigDecimal committedOutflow,
            @JsonProperty("available_liquidity") BigDecimal availableLiquidity,
            @JsonProperty("net_working_capital") BigDecimal netWorkingCapital,
            @JsonProperty("pending_requests") long pendingRequests,
            @JsonProperty("unmatched_bank_lines") long unmatchedBankLines,
            @JsonProperty("overdue_advances") long overdueAdvances,
            @JsonProperty("open_fs_dossiers") long openFsDossiers,
            @JsonProperty("accounting_mode") String accountingMode,
            @JsonProperty("is_public_listed_company") boolean isPublicListedCompany,
            @JsonProperty("has_demo_data") boolean hasDemoData) {}

    public record AccPolicyDto(
            @JsonProperty("accounting_mode") String accountingMode,
            @JsonProperty("base_currency") String baseCurrency,
            @JsonProperty("cash_liquidity_policy") String cashLiquidityPolicy,
            @JsonProperty("bank_liquidity_policy") String bankLiquidityPolicy,
            @JsonProperty("max_advance_per_employee") BigDecimal maxAdvancePerEmployee,
            @JsonProperty("advance_overdue_days_alert") Integer advanceOverdueDaysAlert,
            @JsonProperty("block_new_advance_if_overdue") boolean blockNewAdvanceIfOverdue,
            @JsonProperty("four_eyes_cash_threshold") BigDecimal fourEyesCashThreshold,
            @JsonProperty("rounding_diff_tolerance") BigDecimal roundingDiffTolerance,
            @JsonProperty("cit_rate_default") BigDecimal citRateDefault,
            @JsonProperty("is_public_listed_company") boolean isPublicListedCompany,
            @JsonProperty("sod_relaxed_small_team") boolean sodRelaxedSmallTeam,
            @JsonProperty("sod_relaxed_reason") String sodRelaxedReason,
            @JsonProperty("updated_at") Instant updatedAt) {}

    public record ModeUpgradeReq(@JsonProperty("target_mode") String targetMode) {}

    public record RetroactiveJobDto(
            @JsonProperty("previous_mode") String previousMode,
            @JsonProperty("new_mode") String newMode,
            @JsonProperty("retroactive_entries_created") int retroactiveEntriesCreated,
            @JsonProperty("status") String status) {}

    public record AccReadinessDto(
            @JsonProperty("policy_configured") boolean policyConfigured,
            @JsonProperty("coa_count") long coaCount,
            @JsonProperty("posting_rules_count") long postingRulesCount,
            @JsonProperty("cashflow_categories_count") long cashflowCategoriesCount,
            @JsonProperty("default_forms_count") int defaultFormsCount,
            @JsonProperty("default_templates_count") int defaultTemplatesCount,
            @JsonProperty("default_workflows_count") int defaultWorkflowsCount,
            @JsonProperty("has_demo_data") boolean hasDemoData,
            @JsonProperty("demo_cash_accounts_count") long demoCashAccountsCount,
            @JsonProperty("demo_vouchers_count") long demoVouchersCount) {}

    public record BootstrapResultDto(
            @JsonProperty("policy_created") boolean policyCreated,
            @JsonProperty("coa_inserted") int coaInserted,
            @JsonProperty("posting_rules_inserted") int postingRulesInserted,
            @JsonProperty("categories_inserted") int categoriesInserted,
            @JsonProperty("forms_ready") int formsReady,
            @JsonProperty("templates_ready") int templatesReady,
            @JsonProperty("workflows_ready") int workflowsReady) {}

    public record DemoResetReq(@JsonProperty("confirm") String confirm) {}

    public record DemoDataResultDto(
            @JsonProperty("action") String action,
            @JsonProperty("cash_accounts_affected") long cashAccountsAffected,
            @JsonProperty("vouchers_affected") long vouchersAffected,
            @JsonProperty("open_items_affected") long openItemsAffected,
            @JsonProperty("journals_affected") long journalsAffected,
            @JsonProperty("dossiers_affected") long dossiersAffected) {}

    // --- FL01: COA, Cash Accounts, Fiscal Periods, Opening Balances ---
    public record AccountDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("account_code") String accountCode,
            @JsonProperty("name") String name,
            @JsonProperty("parent_code") String parentCode,
            @JsonProperty("normal_side") String normalSide,
            @JsonProperty("track_partner") boolean trackPartner,
            @JsonProperty("track_currency") boolean trackCurrency,
            @JsonProperty("track_project") boolean trackProject,
            @JsonProperty("status") String status,
            @JsonProperty("is_active") boolean isActive,
            @JsonProperty("is_demo_data") boolean isDemoData) {}

    public record AccountReq(
            @JsonProperty("account_code") String accountCode,
            @JsonProperty("name") String name,
            @JsonProperty("parent_code") String parentCode,
            @JsonProperty("normal_side") String normalSide,
            @JsonProperty("track_partner") Boolean trackPartner,
            @JsonProperty("track_currency") Boolean trackCurrency,
            @JsonProperty("track_project") Boolean trackProject) {}

    public record CashAccountDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("account_type") String accountType,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("gl_account_code") String glAccountCode,
            @JsonProperty("bank_name") String bankName,
            @JsonProperty("bank_bin") String bankBin,
            @JsonProperty("bank_account_no") String bankAccountNo,
            @JsonProperty("opening_balance") BigDecimal openingBalance,
            @JsonProperty("physical_balance") BigDecimal physicalBalance,
            @JsonProperty("committed_outflow") BigDecimal committedOutflow,
            @JsonProperty("pending_inflow") BigDecimal pendingInflow,
            @JsonProperty("available_liquidity") BigDecimal availableLiquidity,
            @JsonProperty("vietqr_payload") String vietqrPayload,
            @JsonProperty("is_ipo_proceed_account") boolean isIpoProceedAccount,
            @JsonProperty("is_active") boolean isActive,
            @JsonProperty("is_demo_data") boolean isDemoData) {}

    public record CashAccountReq(
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("account_type") String accountType,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("gl_account_code") String glAccountCode,
            @JsonProperty("bank_name") String bankName,
            @JsonProperty("bank_bin") String bankBin,
            @JsonProperty("bank_account_no") String bankAccountNo,
            @JsonProperty("opening_balance") BigDecimal openingBalance,
            @JsonProperty("is_ipo_proceed_account") Boolean isIpoProceedAccount) {}

    public record FiscalPeriodDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("fiscal_year") int fiscalYear,
            @JsonProperty("period_no") int periodNo,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            @JsonProperty("status") String status,
            @JsonProperty("unlock_reason") String unlockReason,
            @JsonProperty("temp_unlock_until") Instant tempUnlockUntil,
            @JsonProperty("locked_at") Instant lockedAt) {}

    public record InitYearReq(@JsonProperty("fiscal_year") Integer fiscalYear) {}

    public record LockPeriodReq(@JsonProperty("target_status") String targetStatus) {}

    public record OpeningLineDto(
            @JsonProperty("account_code") String accountCode,
            @JsonProperty("debit") BigDecimal debit,
            @JsonProperty("credit") BigDecimal credit,
            @JsonProperty("note") String note) {}

    public record OpeningBalanceDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("batch_code") String batchCode,
            @JsonProperty("as_of_date") LocalDate asOfDate,
            @JsonProperty("total_debit") BigDecimal totalDebit,
            @JsonProperty("total_credit") BigDecimal totalCredit,
            @JsonProperty("diff") BigDecimal diff,
            @JsonProperty("status") String status,
            @JsonProperty("lines") List<OpeningLineDto> lines) {}

    public record OpeningBalanceReq(
            @JsonProperty("as_of_date") LocalDate asOfDate,
            @JsonProperty("lines") List<OpeningLineDto> lines) {}

    public record CashflowCategoryDto(
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("direction") String direction,
            @JsonProperty("b03_code") String b03Code,
            @JsonProperty("default_gl_account") String defaultGlAccount) {}

    // --- FL02: Payment Requests, Cash Vouchers, Fund Transfers ---
    public record PaymentRequestLineDto(
            @JsonProperty("line_no") int lineNo,
            @JsonProperty("cashflow_category_code") String cashflowCategoryCode,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("allocation_pct") BigDecimal allocationPct,
            @JsonProperty("ipo_proceed_item_id") UUID ipoProceedItemId,
            @JsonProperty("note") String note) {}

    public record PaymentRequestDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("request_code") String requestCode,
            @JsonProperty("direction") String direction,
            @JsonProperty("partner_type") String partnerType,
            @JsonProperty("partner_id") UUID partnerId,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("base_amount") BigDecimal baseAmount,
            @JsonProperty("is_related_party") boolean isRelatedParty,
            @JsonProperty("rpt_resolution_no") String rptResolutionNo,
            @JsonProperty("status") String status,
            @JsonProperty("reason") String reason,
            @JsonProperty("requester_user_id") UUID requesterUserId,
            @JsonProperty("approver_user_id") UUID approverUserId,
            @JsonProperty("workflow_instance_id") UUID workflowInstanceId,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("lines") List<PaymentRequestLineDto> lines) {}

    public record PaymentRequestReq(
            @JsonProperty("direction") String direction,
            @JsonProperty("partner_type") String partnerType,
            @JsonProperty("partner_id") UUID partnerId,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("is_related_party") Boolean isRelatedParty,
            @JsonProperty("rpt_resolution_no") String rptResolutionNo,
            @JsonProperty("reason") String reason,
            @JsonProperty("lines") List<PaymentRequestLineDto> lines,
            @JsonProperty("form_id") UUID formId,
            @JsonProperty("form_version") Integer formVersion,
            @JsonProperty("custom_fields_data") com.fasterxml.jackson.databind.JsonNode customFieldsData) {
        public PaymentRequestReq(String direction, String partnerType, UUID partnerId, String partnerName,
                                 String currencyCode, BigDecimal fxRate, Boolean isRelatedParty,
                                 String rptResolutionNo, String reason, List<PaymentRequestLineDto> lines) {
            this(direction, partnerType, partnerId, partnerName, currencyCode, fxRate,
                    isRelatedParty, rptResolutionNo, reason, lines, null, null, null);
        }
    }

    public record RptResolutionReq(@JsonProperty("rpt_resolution_no") String rptResolutionNo) {}

    public record CashVoucherDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("voucher_code") String voucherCode,
            @JsonProperty("voucher_type") String voucherType,
            @JsonProperty("request_id") UUID requestId,
            @JsonProperty("cash_account_id") UUID cashAccountId,
            @JsonProperty("cash_account_name") String cashAccountName,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("base_amount") BigDecimal baseAmount,
            @JsonProperty("voucher_date") LocalDate voucherDate,
            @JsonProperty("actual_cash_date") LocalDate actualCashDate,
            @JsonProperty("description") String description,
            @JsonProperty("status") String status,
            @JsonProperty("preparer_user_id") UUID preparerUserId,
            @JsonProperty("cashier_user_id") UUID cashierUserId,
            @JsonProperty("reversed_voucher_id") UUID reversedVoucherId,
            @JsonProperty("journal_entry_id") UUID journalEntryId,
            @JsonProperty("has_proof") boolean hasProof,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("created_at") Instant createdAt) {}

    public record CashVoucherReq(
            @JsonProperty("voucher_type") String voucherType,
            @JsonProperty("request_id") UUID requestId,
            @JsonProperty("cash_account_id") UUID cashAccountId,
            @JsonProperty("partner_type") String partnerType,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("voucher_date") LocalDate voucherDate,
            @JsonProperty("description") String description,
            @JsonProperty("form_id") UUID formId,
            @JsonProperty("form_version") Integer formVersion,
            @JsonProperty("custom_fields_data") com.fasterxml.jackson.databind.JsonNode customFieldsData) {
        public CashVoucherReq(String voucherType, UUID requestId, UUID cashAccountId, String partnerType,
                              String partnerName, String currencyCode, BigDecimal fxRate, BigDecimal amount,
                              LocalDate voucherDate, String description) {
            this(voucherType, requestId, cashAccountId, partnerType, partnerName, currencyCode,
                    fxRate, amount, voucherDate, description, null, null, null);
        }
    }

    public record ExecuteVoucherReq(
            @JsonProperty("actual_cash_date") LocalDate actualCashDate,
            @JsonProperty("proof_photo_data") String proofPhotoData,
            @JsonProperty("signature_data") String signatureData) {}

    public record FundTransferDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("transfer_code") String transferCode,
            @JsonProperty("source_account_id") UUID sourceAccountId,
            @JsonProperty("target_account_id") UUID targetAccountId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("transfer_date") LocalDate transferDate,
            @JsonProperty("description") String description,
            @JsonProperty("status") String status,
            @JsonProperty("is_demo_data") boolean isDemoData) {}

    public record FundTransferReq(
            @JsonProperty("source_account_id") UUID sourceAccountId,
            @JsonProperty("target_account_id") UUID targetAccountId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("transfer_date") LocalDate transferDate,
            @JsonProperty("description") String description) {}

    // --- FL03: Advances & Expense Claims ---
    public record EmployeeAdvanceDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("advance_code") String advanceCode,
            @JsonProperty("employee_id") UUID employeeId,
            @JsonProperty("employee_name") String employeeName,
            @JsonProperty("requested_amount") BigDecimal requestedAmount,
            @JsonProperty("disbursed_amount") BigDecimal disbursedAmount,
            @JsonProperty("settled_amount") BigDecimal settledAmount,
            @JsonProperty("open_amount") BigDecimal openAmount,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("days_overdue") long daysOverdue,
            @JsonProperty("reason") String reason,
            @JsonProperty("status") String status,
            @JsonProperty("is_demo_data") boolean isDemoData) {}

    public record EmployeeAdvanceReq(
            @JsonProperty("employee_id") UUID employeeId,
            @JsonProperty("employee_name") String employeeName,
            @JsonProperty("requested_amount") BigDecimal requestedAmount,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("reason") String reason) {}

    public record DisburseAdvanceReq(
            @JsonProperty("cash_account_id") UUID cashAccountId,
            @JsonProperty("disburse_date") LocalDate disburseDate) {}

    public record ExpenseClaimLineDto(
            @JsonProperty("line_no") int lineNo,
            @JsonProperty("expense_group_code") String expenseGroupCode,
            @JsonProperty("amount_before_tax") BigDecimal amountBeforeTax,
            @JsonProperty("vat_rate") BigDecimal vatRate,
            @JsonProperty("vat_amount") BigDecimal vatAmount,
            @JsonProperty("invoice_no") String invoiceNo,
            @JsonProperty("invoice_series") String invoiceSeries,
            @JsonProperty("supplier_tax_code") String supplierTaxCode,
            @JsonProperty("description") String description) {}

    public record ExpenseClaimDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("claim_code") String claimCode,
            @JsonProperty("employee_name") String employeeName,
            @JsonProperty("advance_id") UUID advanceId,
            @JsonProperty("total_claimed") BigDecimal totalClaimed,
            @JsonProperty("total_approved") BigDecimal totalApproved,
            @JsonProperty("diff_amount") BigDecimal diffAmount,
            @JsonProperty("settlement_mode") String settlementMode,
            @JsonProperty("status") String status,
            @JsonProperty("lines") List<ExpenseClaimLineDto> lines) {}

    public record ExpenseClaimReq(
            @JsonProperty("employee_id") UUID employeeId,
            @JsonProperty("employee_name") String employeeName,
            @JsonProperty("advance_id") UUID advanceId,
            @JsonProperty("proof_photo_data") String proofPhotoData,
            @JsonProperty("signature_data") String signatureData,
            @JsonProperty("lines") List<ExpenseClaimLineDto> lines) {}

    public record SettleClaimReq(
            @JsonProperty("settlement_mode") String settlementMode,
            @JsonProperty("cash_account_id") UUID cashAccountId) {}

    // --- FL04: Bank Reconciliation & FX ---
    public record BankLineInput(
            @JsonProperty("tx_date") LocalDate txDate,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("description") String description,
            @JsonProperty("bank_ref_no") String bankRefNo) {}

    public record BankImportReq(
            @JsonProperty("bank_account_id") UUID bankAccountId,
            @JsonProperty("bank_template_code") String bankTemplateCode,
            @JsonProperty("file_name") String fileName,
            @JsonProperty("rows") List<BankLineInput> rows) {}

    public record BankImportResultDto(
            @JsonProperty("import_id") UUID importId,
            @JsonProperty("total_rows") int totalRows,
            @JsonProperty("inserted_rows") int insertedRows,
            @JsonProperty("duplicate_rows") int duplicateRows) {}

    public record BankLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("bank_account_id") UUID bankAccountId,
            @JsonProperty("source_type") String sourceType,
            @JsonProperty("tx_date") LocalDate txDate,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("description") String description,
            @JsonProperty("bank_ref_no") String bankRefNo,
            @JsonProperty("match_status") String matchStatus) {}

    public record BankMatchCandidateDto(
            @JsonProperty("ref_type") String refType,
            @JsonProperty("ref_id") UUID refId,
            @JsonProperty("ref_code") String refCode,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("score") int score) {}

    public record BankMatchReq(
            @JsonProperty("ref_type") String refType,
            @JsonProperty("ref_ids") List<UUID> refIds) {}

    public record BankQuickCreateReq(
            @JsonProperty("rule_type") String ruleType,
            @JsonProperty("target_gl_account") String targetGlAccount,
            @JsonProperty("description") String description) {}

    public record FxRevalReq(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("usd_rate") BigDecimal usdRate) {}

    public record FxRevalDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("total_gain") BigDecimal totalGain,
            @JsonProperty("total_loss") BigDecimal totalLoss,
            @JsonProperty("status") String status,
            @JsonProperty("journal_entry_id") UUID journalEntryId) {}

    // --- FL05: AR/AP Open Items, Aging, Offsets, Payment Runs ---
    public record OpenItemDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("item_type") String itemType,
            @JsonProperty("source_module") String sourceModule,
            @JsonProperty("source_doc_code") String sourceDocCode,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("partner_tax_code") String partnerTaxCode,
            @JsonProperty("is_related_party") boolean isRelatedParty,
            @JsonProperty("is_intercompany") boolean isIntercompany,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("original_amount") BigDecimal originalAmount,
            @JsonProperty("open_amount") BigDecimal openAmount,
            @JsonProperty("issue_date") LocalDate issueDate,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("aging_bucket") String agingBucket,
            @JsonProperty("status") String status) {}

    public record OpenItemReq(
            @JsonProperty("item_type") String itemType,
            @JsonProperty("source_doc_code") String sourceDocCode,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("partner_tax_code") String partnerTaxCode,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("fx_rate") BigDecimal fxRate,
            @JsonProperty("original_amount") BigDecimal originalAmount,
            @JsonProperty("issue_date") LocalDate issueDate,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("is_intercompany") Boolean isIntercompany) {}

    public record AgingSummaryDto(
            @JsonProperty("item_type") String itemType,
            @JsonProperty("current") BigDecimal current,
            @JsonProperty("days_1_30") BigDecimal days1To30,
            @JsonProperty("days_31_60") BigDecimal days31To60,
            @JsonProperty("days_61_90") BigDecimal days61To90,
            @JsonProperty("over_90") BigDecimal over90,
            @JsonProperty("total_open") BigDecimal totalOpen) {}

    public record AllocationReq(
            @JsonProperty("open_item_id") UUID openItemId,
            @JsonProperty("voucher_id") UUID voucherId,
            @JsonProperty("prepayment_item_id") UUID prepaymentItemId,
            @JsonProperty("settled_amount") BigDecimal settledAmount,
            @JsonProperty("discount_amount") BigDecimal discountAmount,
            @JsonProperty("fx_rate_payment") BigDecimal fxRatePayment) {}

    public record OffsetReq(
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("partner_tax_code") String partnerTaxCode,
            @JsonProperty("ar_item_id") UUID arItemId,
            @JsonProperty("ap_item_id") UUID apItemId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("offset_date") LocalDate offsetDate) {}

    public record OffsetDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("offset_code") String offsetCode,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("total_offset_amount") BigDecimal totalOffsetAmount,
            @JsonProperty("offset_date") LocalDate offsetDate,
            @JsonProperty("status") String status,
            @JsonProperty("journal_entry_id") UUID journalEntryId) {}

    public record PaymentRunReq(
            @JsonProperty("bank_account_id") UUID bankAccountId,
            @JsonProperty("scheduled_date") LocalDate scheduledDate,
            @JsonProperty("bank_export_template") String bankExportTemplate,
            @JsonProperty("open_item_ids") List<UUID> openItemIds) {}

    public record PaymentRunDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("run_code") String runCode,
            @JsonProperty("bank_account_id") UUID bankAccountId,
            @JsonProperty("scheduled_date") LocalDate scheduledDate,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("bank_export_template") String bankExportTemplate,
            @JsonProperty("status") String status,
            @JsonProperty("line_count") int lineCount) {}

    public record BankExportDto(
            @JsonProperty("run_code") String runCode,
            @JsonProperty("template") String template,
            @JsonProperty("csv_content") String csvContent,
            @JsonProperty("total_amount") BigDecimal totalAmount) {}

    // --- FL06: Posting Rules, Inbox, Journals, Ledger, Trial Balance, P&L, Cost 154 ---
    public record PostingRuleDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("rule_code") String ruleCode,
            @JsonProperty("accounting_mode") String accountingMode,
            @JsonProperty("event_type") String eventType,
            @JsonProperty("category_code") String categoryCode,
            @JsonProperty("debit_account") String debitAccount,
            @JsonProperty("credit_account") String creditAccount,
            @JsonProperty("tax_account") String taxAccount,
            @JsonProperty("status") String status,
            @JsonProperty("is_active") boolean isActive) {}

    public record PostingRuleUpdateReq(
            @JsonProperty("debit_account") String debitAccount,
            @JsonProperty("credit_account") String creditAccount,
            @JsonProperty("tax_account") String taxAccount) {}

    public record InboxEventDto(
            @JsonProperty("event_id") String eventId,
            @JsonProperty("event_type") String eventType,
            @JsonProperty("source_module") String sourceModule,
            @JsonProperty("status") String status,
            @JsonProperty("error_code") String errorCode,
            @JsonProperty("processed_at") Instant processedAt) {}

    public record JournalLineDto(
            @JsonProperty("line_no") int lineNo,
            @JsonProperty("account_code") String accountCode,
            @JsonProperty("debit_base") BigDecimal debitBase,
            @JsonProperty("credit_base") BigDecimal creditBase,
            @JsonProperty("cashflow_b03_code") String cashflowB03Code,
            @JsonProperty("business_segment_id") String businessSegmentId,
            @JsonProperty("is_related_party") boolean isRelatedParty,
            @JsonProperty("is_intercompany") boolean isIntercompany,
            @JsonProperty("memo") String memo) {}

    public record JournalEntryDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("entry_code") String entryCode,
            @JsonProperty("entry_type") String entryType,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("posting_date") LocalDate postingDate,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("total_debit_base") BigDecimal totalDebitBase,
            @JsonProperty("total_credit_base") BigDecimal totalCreditBase,
            @JsonProperty("description") String description,
            @JsonProperty("status") String status,
            @JsonProperty("reversed_entry_id") UUID reversedEntryId,
            @JsonProperty("maker_user_id") UUID makerUserId,
            @JsonProperty("lines") List<JournalLineDto> lines) {}

    public record JournalEntryReq(
            @JsonProperty("posting_date") LocalDate postingDate,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("description") String description,
            @JsonProperty("lines") List<JournalLineDto> lines) {}

    public record TrialBalanceRowDto(
            @JsonProperty("account_code") String accountCode,
            @JsonProperty("account_name") String accountName,
            @JsonProperty("debit_sum") BigDecimal debitSum,
            @JsonProperty("credit_sum") BigDecimal creditSum,
            @JsonProperty("ending_debit") BigDecimal endingDebit,
            @JsonProperty("ending_credit") BigDecimal endingCredit) {}

    public record PnlReportDto(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("revenue") BigDecimal revenue,
            @JsonProperty("cogs") BigDecimal cogs,
            @JsonProperty("gross_profit") BigDecimal grossProfit,
            @JsonProperty("operating_expense") BigDecimal operatingExpense,
            @JsonProperty("financial_net") BigDecimal financialNet,
            @JsonProperty("profit_before_tax") BigDecimal profitBeforeTax,
            @JsonProperty("cit_expense") BigDecimal citExpense,
            @JsonProperty("net_profit") BigDecimal netProfit) {}

    public record CostAllocReq(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("allocation_basis") String allocationBasis) {}

    public record CostAllocDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("allocation_basis") String allocationBasis,
            @JsonProperty("total_627_allocated") BigDecimal total627Allocated,
            @JsonProperty("status") String status,
            @JsonProperty("journal_entry_id") UUID journalEntryId) {}

    // --- FL07 & FL08: Fixed Assets, Depreciation, VAT ---
    public record FixedAssetDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("asset_code") String assetCode,
            @JsonProperty("name") String name,
            @JsonProperty("asset_type") String assetType,
            @JsonProperty("original_cost") BigDecimal originalCost,
            @JsonProperty("salvage_value") BigDecimal salvageValue,
            @JsonProperty("accumulated_depr") BigDecimal accumulatedDepr,
            @JsonProperty("net_book_value") BigDecimal netBookValue,
            @JsonProperty("useful_life_months") int usefulLifeMonths,
            @JsonProperty("monthly_depr") BigDecimal monthlyDepr,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("cost_account_code") String costAccountCode,
            @JsonProperty("depr_account_code") String deprAccountCode,
            @JsonProperty("status") String status) {}

    public record FixedAssetReq(
            @JsonProperty("asset_code") String assetCode,
            @JsonProperty("name") String name,
            @JsonProperty("asset_type") String assetType,
            @JsonProperty("original_cost") BigDecimal originalCost,
            @JsonProperty("salvage_value") BigDecimal salvageValue,
            @JsonProperty("useful_life_months") Integer usefulLifeMonths,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("cost_account_code") String costAccountCode,
            @JsonProperty("depr_account_code") String deprAccountCode) {}

    public record AssetEventReq(
            @JsonProperty("event_type") String eventType,
            @JsonProperty("effective_date") LocalDate effectiveDate,
            @JsonProperty("new_cost_account_code") String newCostAccountCode,
            @JsonProperty("upgrade_amount") BigDecimal upgradeAmount,
            @JsonProperty("reason") String reason) {}

    public record DepreciationRunDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("asset_count") int assetCount,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("status") String status,
            @JsonProperty("journal_entry_id") UUID journalEntryId) {}

    public record PeriodKeyReq(@JsonProperty("period_key") String periodKey) {}

    public record VatInvoiceDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("direction") String direction,
            @JsonProperty("partner_tax_code") String partnerTaxCode,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("invoice_series") String invoiceSeries,
            @JsonProperty("invoice_number") String invoiceNumber,
            @JsonProperty("invoice_date") LocalDate invoiceDate,
            @JsonProperty("tax_code") String taxCode,
            @JsonProperty("amount_before_tax") BigDecimal amountBeforeTax,
            @JsonProperty("vat_amount") BigDecimal vatAmount,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("adjustment_type") String adjustmentType) {}

    public record VatInvoiceReq(
            @JsonProperty("direction") String direction,
            @JsonProperty("partner_tax_code") String partnerTaxCode,
            @JsonProperty("partner_name") String partnerName,
            @JsonProperty("invoice_series") String invoiceSeries,
            @JsonProperty("invoice_number") String invoiceNumber,
            @JsonProperty("invoice_date") LocalDate invoiceDate,
            @JsonProperty("tax_code") String taxCode,
            @JsonProperty("amount_before_tax") BigDecimal amountBeforeTax,
            @JsonProperty("vat_amount") BigDecimal vatAmount) {}

    public record VatDeductionDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("input_vat") BigDecimal inputVat,
            @JsonProperty("output_vat") BigDecimal outputVat,
            @JsonProperty("deducted_amount") BigDecimal deductedAmount,
            @JsonProperty("carry_forward_input") BigDecimal carryForwardInput,
            @JsonProperty("payable_amount") BigDecimal payableAmount,
            @JsonProperty("status") String status) {}

    // --- FL09: Closing 8 Steps, Provisions, CIT ---
    public record ClosingCheckItem(
            @JsonProperty("step_no") int stepNo,
            @JsonProperty("code") String code,
            @JsonProperty("passed") boolean passed,
            @JsonProperty("pending_count") long pendingCount) {}

    public record ClosingChecklistDto(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("passed_count") int passedCount,
            @JsonProperty("total_steps") int totalSteps,
            @JsonProperty("status") String status,
            @JsonProperty("items") List<ClosingCheckItem> items) {}

    public record ProvisionReq(@JsonProperty("provision_type") String provisionType) {}

    public record ProvisionDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("provision_type") String provisionType,
            @JsonProperty("adjustment_amount") BigDecimal adjustmentAmount,
            @JsonProperty("status") String status) {}

    public record CitReq(
            @JsonProperty("perm_adj") BigDecimal permAdj,
            @JsonProperty("temp_diff") BigDecimal tempDiff,
            @JsonProperty("cit_rate") BigDecimal citRate) {}

    public record CitDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("accounting_profit") BigDecimal accountingProfit,
            @JsonProperty("current_cit") BigDecimal currentCit,
            @JsonProperty("deferred_tax_asset_243") BigDecimal deferredTaxAsset243,
            @JsonProperty("deferred_tax_liab_347") BigDecimal deferredTaxLiab347,
            @JsonProperty("status") String status) {}

    // --- FL10: FS Dossiers, B09 Notes, AJE/RJE ---
    public record FsLineDto(
            @JsonProperty("code") String code,
            @JsonProperty("label") String label,
            @JsonProperty("current_amount") BigDecimal currentAmount,
            @JsonProperty("prior_amount") BigDecimal priorAmount) {}

    public record FsNoteDto(
            @JsonProperty("note_code") String noteCode,
            @JsonProperty("title") String title,
            @JsonProperty("narrative_text") String narrativeText,
            @JsonProperty("auto_amount") BigDecimal autoAmount) {}

    public record FsNoteUpdateReq(@JsonProperty("narrative_text") String narrativeText) {}

    public record AuditAdjDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("adj_code") String adjCode,
            @JsonProperty("adj_type") String adjType,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("profit_impact") BigDecimal profitImpact,
            @JsonProperty("reason") String reason,
            @JsonProperty("status") String status) {}

    public record AuditAdjReq(
            @JsonProperty("adj_type") String adjType,
            @JsonProperty("debit_account") String debitAccount,
            @JsonProperty("credit_account") String creditAccount,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("profit_impact") BigDecimal profitImpact,
            @JsonProperty("reason") String reason) {}

    public record FsDossierDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("dossier_code") String dossierCode,
            @JsonProperty("period_type") String periodType,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("status") String status,
            @JsonProperty("balance_diff") BigDecimal balanceDiff,
            @JsonProperty("cf_diff") BigDecimal cfDiff,
            @JsonProperty("b01") List<FsLineDto> b01,
            @JsonProperty("b02") List<FsLineDto> b02,
            @JsonProperty("b03_direct") List<FsLineDto> b03Direct,
            @JsonProperty("b03_indirect") List<FsLineDto> b03Indirect,
            @JsonProperty("notes") List<FsNoteDto> notes,
            @JsonProperty("adjustments") List<AuditAdjDto> adjustments,
            @JsonProperty("approval_level") int approvalLevel) {}

    public record FsDossierCreateReq(
            @JsonProperty("period_type") String periodType,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("reclassify_short_long") Boolean reclassifyShortLong) {}

    public record AuditCompareDto(
            @JsonProperty("dossier_code") String dossierCode,
            @JsonProperty("pre_audit_net_profit") BigDecimal preAuditNetProfit,
            @JsonProperty("audit_adjustment_impact") BigDecimal auditAdjustmentImpact,
            @JsonProperty("post_audit_net_profit") BigDecimal postAuditNetProfit,
            @JsonProperty("variance_pct") BigDecimal variancePct,
            @JsonProperty("triggers_tt96") boolean triggersTt96) {}

    // --- FL11 & FL12: Equity, EPS, RPT, Consolidation, TT96, IPO Proceeds, IFRS ---
    public record EquityEventDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("event_code") String eventCode,
            @JsonProperty("event_type") String eventType,
            @JsonProperty("effective_date") LocalDate effectiveDate,
            @JsonProperty("share_delta") long shareDelta,
            @JsonProperty("par_value") BigDecimal parValue,
            @JsonProperty("issue_price") BigDecimal issuePrice,
            @JsonProperty("resolution_no") String resolutionNo,
            @JsonProperty("status") String status) {}

    public record EquityEventReq(
            @JsonProperty("event_type") String eventType,
            @JsonProperty("effective_date") LocalDate effectiveDate,
            @JsonProperty("share_delta") Long shareDelta,
            @JsonProperty("par_value") BigDecimal parValue,
            @JsonProperty("issue_price") BigDecimal issuePrice,
            @JsonProperty("issue_cost") BigDecimal issueCost,
            @JsonProperty("resolution_no") String resolutionNo) {}

    public record EpsReq(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("net_profit_parent") BigDecimal netProfitParent,
            @JsonProperty("bonus_welfare_353") BigDecimal bonusWelfare353,
            @JsonProperty("preferred_dividends") BigDecimal preferredDividends,
            @JsonProperty("weighted_avg_shares") Long weightedAvgShares,
            @JsonProperty("dilutive_shares") Long dilutiveShares) {}

    public record EpsDto(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("net_profit_parent") BigDecimal netProfitParent,
            @JsonProperty("weighted_avg_shares") long weightedAvgShares,
            @JsonProperty("dilutive_shares") long dilutiveShares,
            @JsonProperty("basic_eps") BigDecimal basicEps,
            @JsonProperty("diluted_eps") BigDecimal dilutedEps) {}

    public record RelatedPartyDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("party_code") String partyCode,
            @JsonProperty("party_name") String partyName,
            @JsonProperty("relationship_type") String relationshipType,
            @JsonProperty("board_approval_threshold") BigDecimal boardApprovalThreshold,
            @JsonProperty("remuneration_amount") BigDecimal remunerationAmount,
            @JsonProperty("is_active") boolean isActive) {}

    public record RelatedPartyReq(
            @JsonProperty("party_code") String partyCode,
            @JsonProperty("party_name") String partyName,
            @JsonProperty("relationship_type") String relationshipType,
            @JsonProperty("board_approval_threshold") BigDecimal boardApprovalThreshold,
            @JsonProperty("remuneration_amount") BigDecimal remunerationAmount) {}

    public record RptSummaryDto(
            @JsonProperty("party_count") int partyCount,
            @JsonProperty("total_remuneration") BigDecimal totalRemuneration,
            @JsonProperty("related_requests_count") long relatedRequestsCount,
            @JsonProperty("related_requests_amount") BigDecimal relatedRequestsAmount) {}

    public record GroupEntityDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("entity_code") String entityCode,
            @JsonProperty("name") String name,
            @JsonProperty("entity_role") String entityRole,
            @JsonProperty("ownership_pct") BigDecimal ownershipPct,
            @JsonProperty("voting_pct") BigDecimal votingPct,
            @JsonProperty("nci_pct") BigDecimal nciPct) {}

    public record GroupEntityReq(
            @JsonProperty("entity_code") String entityCode,
            @JsonProperty("name") String name,
            @JsonProperty("entity_role") String entityRole,
            @JsonProperty("ownership_pct") BigDecimal ownershipPct,
            @JsonProperty("voting_pct") BigDecimal votingPct,
            @JsonProperty("nci_pct") BigDecimal nciPct) {}

    public record ConsolidationRunDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("entity_count") int entityCount,
            @JsonProperty("eliminated_revenue") BigDecimal eliminatedRevenue,
            @JsonProperty("eliminated_ar_ap") BigDecimal eliminatedArAp,
            @JsonProperty("nci_profit") BigDecimal nciProfit,
            @JsonProperty("ic_diff") BigDecimal icDiff,
            @JsonProperty("status") String status) {}

    public record SegmentReportRowDto(
            @JsonProperty("segment_code") String segmentCode,
            @JsonProperty("revenue") BigDecimal revenue,
            @JsonProperty("expense") BigDecimal expense,
            @JsonProperty("segment_profit") BigDecimal segmentProfit) {}

    public record DisclosureDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("filing_code") String filingCode,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("filing_type") String filingType,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("trigger_reasons") List<String> triggerReasons,
            @JsonProperty("variance_yoy_pct") BigDecimal varianceYoyPct,
            @JsonProperty("variance_audit_pct") BigDecimal varianceAuditPct,
            @JsonProperty("explanation_text") String explanationText,
            @JsonProperty("status") String status) {}

    public record Tt96CheckReq(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("net_profit_current") BigDecimal netProfitCurrent,
            @JsonProperty("net_profit_prior_year") BigDecimal netProfitPriorYear,
            @JsonProperty("net_profit_audited") BigDecimal netProfitAudited) {}

    public record IpoProceedItemDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("item_code") String itemCode,
            @JsonProperty("name") String name,
            @JsonProperty("prospectus_limit") BigDecimal prospectusLimit,
            @JsonProperty("disbursed_amount") BigDecimal disbursedAmount,
            @JsonProperty("remaining_amount") BigDecimal remainingAmount,
            @JsonProperty("amendment_resolution_no") String amendmentResolutionNo,
            @JsonProperty("status") String status) {}

    public record IpoProceedItemReq(
            @JsonProperty("item_code") String itemCode,
            @JsonProperty("name") String name,
            @JsonProperty("prospectus_limit") BigDecimal prospectusLimit,
            @JsonProperty("disbursed_amount") BigDecimal disbursedAmount,
            @JsonProperty("amendment_resolution_no") String amendmentResolutionNo) {}

    public record IfrsAdjDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("adj_code") String adjCode,
            @JsonProperty("standard_code") String standardCode,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("description") String description,
            @JsonProperty("status") String status) {}

    public record IfrsAdjReq(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("standard_code") String standardCode,
            @JsonProperty("debit_account") String debitAccount,
            @JsonProperty("credit_account") String creditAccount,
            @JsonProperty("total_amount") BigDecimal totalAmount,
            @JsonProperty("description") String description) {}

    public record IfrsReconciliationDto(
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("vas_net_profit") BigDecimal vasNetProfit,
            @JsonProperty("ifrs9_adj") BigDecimal ifrs9Adj,
            @JsonProperty("ifrs15_adj") BigDecimal ifrs15Adj,
            @JsonProperty("ifrs16_adj") BigDecimal ifrs16Adj,
            @JsonProperty("ifrs_net_profit") BigDecimal ifrsNetProfit) {}

    // --- FL13 & FL14: Audit 4-Layer, Form Schema, Document Output ---
    public record AuditApprovalItem(
            @JsonProperty("id") UUID id,
            @JsonProperty("step_no") int stepNo,
            @JsonProperty("action") String action,
            @JsonProperty("actor_user_id") UUID actorUserId,
            @JsonProperty("actor_role") String actorRole,
            @JsonProperty("comment") String comment,
            @JsonProperty("created_at") Instant createdAt) {}

    public record AuditDiffItem(
            @JsonProperty("id") UUID id,
            @JsonProperty("severity") String severity,
            @JsonProperty("reason") String reason,
            @JsonProperty("actor_user_id") UUID actorUserId,
            @JsonProperty("before_json") String beforeJson,
            @JsonProperty("after_json") String afterJson,
            @JsonProperty("created_at") Instant createdAt) {}

    public record AuditLineageItem(
            @JsonProperty("id") UUID id,
            @JsonProperty("source_module") String sourceModule,
            @JsonProperty("source_type") String sourceType,
            @JsonProperty("source_code") String sourceCode,
            @JsonProperty("target_type") String targetType,
            @JsonProperty("target_code") String targetCode,
            @JsonProperty("relation_type") String relationType,
            @JsonProperty("created_at") Instant createdAt) {}

    public record AuditBundleDto(
            @JsonProperty("entity_type") String entityType,
            @JsonProperty("entity_id") UUID entityId,
            @JsonProperty("approvals") List<AuditApprovalItem> approvals,
            @JsonProperty("diffs") List<AuditDiffItem> diffs,
            @JsonProperty("lineage") List<AuditLineageItem> lineage) {}

    public record FormSchemaDto(
            @JsonProperty("entity_type") String entityType,
            @JsonProperty("form_id") UUID formId,
            @JsonProperty("form_version") Integer formVersion,
            @JsonProperty("scope") String scope,
            @JsonProperty("schema_json") String schemaJson,
            @JsonProperty("system_locked_fields") List<String> systemLockedFields) {}

    public record DocRenderDto(
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("document_code") String documentCode,
            @JsonProperty("format") String format,
            @JsonProperty("watermarked") boolean watermarked,
            @JsonProperty("download_url") String downloadUrl,
            @JsonProperty("file_name") String fileName) {}

    public record DocHistoryItemDto(
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("document_code") String documentCode,
            @JsonProperty("format") String format,
            @JsonProperty("file_name") String fileName,
            @JsonProperty("download_url") String downloadUrl,
            @JsonProperty("created_at") Instant createdAt) {}

    public record ModuleLinkDto(
            @JsonProperty("module_key") String moduleKey,
            @JsonProperty("active") boolean active,
            @JsonProperty("route_path") String routePath) {}

    public record PartnerLookupDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("partner_type") String partnerType,
            @JsonProperty("source_module") String sourceModule,
            @JsonProperty("tax_code") String taxCode,
            @JsonProperty("currency_code") String currencyCode) {}

    public record EmployeeLookupDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("employee_type") String employeeType,
            @JsonProperty("status") String status) {}

    public record OrgOptionDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("branch_id") UUID branchId) {}

    public record CatalogOptionDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("code") String code,
            @JsonProperty("name") String name,
            @JsonProperty("name_en") String nameEn) {}

    public record ArApSyncResultDto(
            @JsonProperty("ar_synced") int arSynced,
            @JsonProperty("ap_synced") int apSynced,
            @JsonProperty("total_synced") int totalSynced) {}

    public record DocEmailReq(
            @JsonProperty("recipient") String recipient,
            @JsonProperty("language") String language,
            @JsonProperty("template_code") String templateCode) {}

    public record DocEmailResultDto(
            @JsonProperty("queued") boolean queued,
            @JsonProperty("recipient") String recipient,
            @JsonProperty("language") String language) {}
}
