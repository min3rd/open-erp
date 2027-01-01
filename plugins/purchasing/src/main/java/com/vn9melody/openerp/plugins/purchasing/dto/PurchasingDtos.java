package com.vn9melody.openerp.plugins.purchasing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Strongly-typed snake_case DTO records for Purchasing APIs (zero Map<String, Object>). */
public final class PurchasingDtos {

    private PurchasingDtos() {}

    // ---------------- Overview ----------------
    public record OverviewDto(
            @JsonProperty("pending_prs") long pendingPrs,
            @JsonProperty("overdue_pos") long overduePos,
            @JsonProperty("blocked_bills") long blockedBills,
            @JsonProperty("expiring_blankets") long expiringBlankets,
            @JsonProperty("active_suppliers") long activeSuppliers,
            @JsonProperty("pending_bank_changes") long pendingBankChanges,
            @JsonProperty("total_ap_outstanding") BigDecimal totalApOutstanding,
            @JsonProperty("demo_data_present") boolean demoDataPresent) {}

    // ---------------- Supplier 360 ----------------
    public record SupplierSummaryDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("supplier_code") String supplierCode,
            @JsonProperty("name") String name,
            @JsonProperty("tax_code") String taxCode,
            @JsonProperty("group_code") String groupCode,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("payment_term_code") String paymentTermCode,
            @JsonProperty("lifecycle_status") String lifecycleStatus,
            @JsonProperty("payment_hold_pending_bank") boolean paymentHoldPendingBank,
            @JsonProperty("latest_score") BigDecimal latestScore,
            @JsonProperty("score_grade") String scoreGrade,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("created_at") Instant createdAt) {}

    public record BankAccountDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("bank_name") String bankName,
            @JsonProperty("branch_name") String branchName,
            @JsonProperty("account_number") String accountNumber,
            @JsonProperty("account_holder") String accountHolder,
            @JsonProperty("is_default") boolean isDefault,
            @JsonProperty("status") String status,
            @JsonProperty("approved_at") Instant approvedAt) {}

    public record ChangeRequestDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("change_type") String changeType,
            @JsonProperty("reason") String reason,
            @JsonProperty("status") String status,
            @JsonProperty("maker_user_id") UUID makerUserId,
            @JsonProperty("checker_user_id") UUID checkerUserId,
            @JsonProperty("proposed_bank_name") String proposedBankName,
            @JsonProperty("proposed_account_number") String proposedAccountNumber,
            @JsonProperty("proposed_account_holder") String proposedAccountHolder,
            @JsonProperty("proposed_tax_code") String proposedTaxCode,
            @JsonProperty("decision_comment") String decisionComment,
            @JsonProperty("decided_at") Instant decidedAt,
            @JsonProperty("created_at") Instant createdAt) {}

    public record ContactDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("full_name") String fullName,
            @JsonProperty("job_title") String jobTitle,
            @JsonProperty("email") String email,
            @JsonProperty("phone") String phone,
            @JsonProperty("is_primary") boolean isPrimary,
            @JsonProperty("is_active") boolean isActive) {}

    public record KycDocumentDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("doc_type_code") String docTypeCode,
            @JsonProperty("doc_number") String docNumber,
            @JsonProperty("issued_date") LocalDate issuedDate,
            @JsonProperty("expiry_date") LocalDate expiryDate,
            @JsonProperty("alert_status") String alertStatus) {}

    public record SupplierDetailDto(
            @JsonProperty("supplier") SupplierSummaryDto supplier,
            @JsonProperty("address") String address,
            @JsonProperty("blacklist_reason") String blacklistReason,
            @JsonProperty("bank_accounts") List<BankAccountDto> bankAccounts,
            @JsonProperty("contacts") List<ContactDto> contacts,
            @JsonProperty("kyc_documents") List<KycDocumentDto> kycDocuments,
            @JsonProperty("pending_change_requests") List<ChangeRequestDto> pendingChangeRequests) {}

    public record CreateSupplierReq(
            @JsonProperty("supplier_code") String supplierCode,
            @JsonProperty("name") String name,
            @JsonProperty("tax_code") String taxCode,
            @JsonProperty("group_code") String groupCode,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("payment_term_code") String paymentTermCode,
            @JsonProperty("address") String address,
            @JsonProperty("bank_name") String bankName,
            @JsonProperty("account_number") String accountNumber,
            @JsonProperty("account_holder") String accountHolder,
            @JsonProperty("contact_name") String contactName,
            @JsonProperty("contact_email") String contactEmail,
            @JsonProperty("contact_phone") String contactPhone) {}

    public record CreateChangeReq(
            @JsonProperty("change_type") String changeType,
            @JsonProperty("reason") String reason,
            @JsonProperty("bank_name") String bankName,
            @JsonProperty("branch_name") String branchName,
            @JsonProperty("account_number") String accountNumber,
            @JsonProperty("account_holder") String accountHolder,
            @JsonProperty("tax_code") String taxCode) {}

    public record DecisionReq(
            @JsonProperty("decision") String decision,
            @JsonProperty("comment") String comment) {}

    public record BlacklistReq(
            @JsonProperty("reason") String reason) {}

    public record ContactReq(
            @JsonProperty("full_name") String fullName,
            @JsonProperty("job_title") String jobTitle,
            @JsonProperty("email") String email,
            @JsonProperty("phone") String phone,
            @JsonProperty("is_primary") Boolean isPrimary) {}

    public record KycDocReq(
            @JsonProperty("doc_type_code") String docTypeCode,
            @JsonProperty("doc_number") String docNumber,
            @JsonProperty("issued_date") LocalDate issuedDate,
            @JsonProperty("expiry_date") LocalDate expiryDate) {}

    // ---------------- AVL / Pricelist / Scorecard ----------------
    public record AvlItemDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_code") String supplierCode,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("sku_code") String skuCode,
            @JsonProperty("sku_name_snapshot") String skuNameSnapshot,
            @JsonProperty("vendor_sku_code") String vendorSkuCode,
            @JsonProperty("purchase_uom_code") String purchaseUomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("moq") BigDecimal moq,
            @JsonProperty("lead_time_days") Integer leadTimeDays,
            @JsonProperty("is_preferred") boolean isPreferred,
            @JsonProperty("approval_status") String approvalStatus) {}

    public record AvlReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("sku_code") String skuCode,
            @JsonProperty("sku_name_snapshot") String skuNameSnapshot,
            @JsonProperty("vendor_sku_code") String vendorSkuCode,
            @JsonProperty("purchase_uom_code") String purchaseUomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("moq") BigDecimal moq,
            @JsonProperty("lead_time_days") Integer leadTimeDays,
            @JsonProperty("is_preferred") Boolean isPreferred,
            @JsonProperty("approval_status") String approvalStatus) {}

    public record PriceTierDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("min_qty") BigDecimal minQty,
            @JsonProperty("max_qty") BigDecimal maxQty,
            @JsonProperty("unit_price") BigDecimal unitPrice,
            @JsonProperty("discount_pct") BigDecimal discountPct) {}

    public record PricelistDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("avl_item_id") UUID avlItemId,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("tax_rate") BigDecimal taxRate,
            @JsonProperty("valid_from") LocalDate validFrom,
            @JsonProperty("valid_to") LocalDate validTo,
            @JsonProperty("version_no") Integer versionNo,
            @JsonProperty("status") String status,
            @JsonProperty("tiers") List<PriceTierDto> tiers) {}

    public record PricelistReq(
            @JsonProperty("avl_item_id") UUID avlItemId,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("tax_rate") BigDecimal taxRate,
            @JsonProperty("valid_from") LocalDate validFrom,
            @JsonProperty("valid_to") LocalDate validTo,
            @JsonProperty("tiers") List<PriceTierDto> tiers) {}

    public record ScorecardDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("otd_pct") BigDecimal otdPct,
            @JsonProperty("quality_pct") BigDecimal qualityPct,
            @JsonProperty("match_compliance_pct") BigDecimal matchCompliancePct,
            @JsonProperty("overall_score") BigDecimal overallScore,
            @JsonProperty("score_grade") String scoreGrade,
            @JsonProperty("sample_count") Integer sampleCount,
            @JsonProperty("calculated_at") Instant calculatedAt) {}

    // ---------------- Budgets ----------------
    public record BudgetDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("cost_center_code") String costCenterCode,
            @JsonProperty("expense_category_code") String expenseCategoryCode,
            @JsonProperty("period_type") String periodType,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("budget_limit") BigDecimal budgetLimit,
            @JsonProperty("committed_amount") BigDecimal committedAmount,
            @JsonProperty("actual_spent") BigDecimal actualSpent,
            @JsonProperty("remaining_amount") BigDecimal remainingAmount,
            @JsonProperty("utilization_pct") BigDecimal utilizationPct,
            @JsonProperty("over_budget_policy") String overBudgetPolicy,
            @JsonProperty("status") String status,
            @JsonProperty("is_demo_data") boolean isDemoData) {}

    public record BudgetReq(
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("cost_center_code") String costCenterCode,
            @JsonProperty("expense_category_code") String expenseCategoryCode,
            @JsonProperty("period_type") String periodType,
            @JsonProperty("period_key") String periodKey,
            @JsonProperty("budget_limit") BigDecimal budgetLimit,
            @JsonProperty("over_budget_policy") String overBudgetPolicy) {}

    public record BudgetAdjustReq(
            @JsonProperty("new_limit") BigDecimal newLimit,
            @JsonProperty("reason") String reason) {}

    public record BudgetLedgerDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("entry_type") String entryType,
            @JsonProperty("amount_delta") BigDecimal amountDelta,
            @JsonProperty("balance_after") BigDecimal balanceAfter,
            @JsonProperty("ref_doc_type") String refDocType,
            @JsonProperty("ref_doc_code") String refDocCode,
            @JsonProperty("reason") String reason,
            @JsonProperty("created_at") Instant createdAt) {}

    // ---------------- PR ----------------
    public record PrLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("line_no") Integer lineNo,
            @JsonProperty("item_type") String itemType,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("uom_code") String uomCode,
            @JsonProperty("base_uom_code") String baseUomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("qty") BigDecimal qty,
            @JsonProperty("base_qty") BigDecimal baseQty,
            @JsonProperty("ordered_qty") BigDecimal orderedQty,
            @JsonProperty("estimated_unit_price") BigDecimal estimatedUnitPrice,
            @JsonProperty("expense_category_code") String expenseCategoryCode,
            @JsonProperty("suggested_supplier_id") UUID suggestedSupplierId) {}

    public record PrDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("pr_code") String prCode,
            @JsonProperty("source_type") String sourceType,
            @JsonProperty("ref_code") String refCode,
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("requester_user_id") UUID requesterUserId,
            @JsonProperty("required_date") LocalDate requiredDate,
            @JsonProperty("total_estimated") BigDecimal totalEstimated,
            @JsonProperty("budget_status") String budgetStatus,
            @JsonProperty("status") String status,
            @JsonProperty("note") String note,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("lines") List<PrLineDto> lines,
            @JsonProperty("created_at") Instant createdAt) {}

    public record PrReq(
            @JsonProperty("source_type") String sourceType,
            @JsonProperty("ref_type") String refType,
            @JsonProperty("ref_id") UUID refId,
            @JsonProperty("ref_code") String refCode,
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("required_date") LocalDate requiredDate,
            @JsonProperty("note") String note,
            @JsonProperty("lines") List<PrLineDto> lines) {}

    public record ConsolidateReq(
            @JsonProperty("pr_ids") List<UUID> prIds,
            @JsonProperty("target_type") String targetType,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("title") String title) {}

    public record ConsolidateResultDto(
            @JsonProperty("target_type") String targetType,
            @JsonProperty("target_id") UUID targetId,
            @JsonProperty("target_code") String targetCode,
            @JsonProperty("source_pr_count") int sourcePrCount) {}

    // ---------------- RFQ & Bid Matrix ----------------
    public record RfqLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("line_no") Integer lineNo,
            @JsonProperty("item_type") String itemType,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("base_uom_code") String baseUomCode,
            @JsonProperty("qty") BigDecimal qty,
            @JsonProperty("awarded_supplier_id") UUID awardedSupplierId) {}

    public record RfqSupplierDto(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_code") String supplierCode,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("invite_email") String inviteEmail,
            @JsonProperty("invite_status") String inviteStatus) {}

    public record RfqDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("rfq_code") String rfqCode,
            @JsonProperty("title") String title,
            @JsonProperty("quote_round") Integer quoteRound,
            @JsonProperty("quote_deadline") LocalDate quoteDeadline,
            @JsonProperty("delivery_terms") String deliveryTerms,
            @JsonProperty("status") String status,
            @JsonProperty("award_justification") String awardJustification,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("lines") List<RfqLineDto> lines,
            @JsonProperty("suppliers") List<RfqSupplierDto> suppliers,
            @JsonProperty("created_at") Instant createdAt) {}

    public record RfqReq(
            @JsonProperty("title") String title,
            @JsonProperty("quote_deadline") LocalDate quoteDeadline,
            @JsonProperty("delivery_terms") String deliveryTerms,
            @JsonProperty("supplier_ids") List<UUID> supplierIds,
            @JsonProperty("lines") List<RfqLineDto> lines) {}

    public record QuotationLineReq(
            @JsonProperty("rfq_line_id") UUID rfqLineId,
            @JsonProperty("quoted_uom_code") String quotedUomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("quoted_unit_price") BigDecimal quotedUnitPrice,
            @JsonProperty("discount_pct") BigDecimal discountPct,
            @JsonProperty("tax_rate") BigDecimal taxRate) {}

    public record QuotationReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("quote_no") String quoteNo,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("lead_time_days") Integer leadTimeDays,
            @JsonProperty("payment_term_code") String paymentTermCode,
            @JsonProperty("shipping_fee") BigDecimal shippingFee,
            @JsonProperty("valid_until") LocalDate validUntil,
            @JsonProperty("lines") List<QuotationLineReq> lines) {}

    public record BidCellDto(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("quotation_line_id") UUID quotationLineId,
            @JsonProperty("base_unit_price") BigDecimal baseUnitPrice,
            @JsonProperty("effective_landed_unit_price") BigDecimal effectiveLandedUnitPrice,
            @JsonProperty("lead_time_days") Integer leadTimeDays,
            @JsonProperty("is_lowest") boolean isLowest,
            @JsonProperty("is_awarded") boolean isAwarded) {}

    public record BidRowDto(
            @JsonProperty("rfq_line_id") UUID rfqLineId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("base_uom_code") String baseUomCode,
            @JsonProperty("qty") BigDecimal qty,
            @JsonProperty("cells") List<BidCellDto> cells) {}

    public record BidMatrixDto(
            @JsonProperty("rfq_id") UUID rfqId,
            @JsonProperty("rfq_code") String rfqCode,
            @JsonProperty("quote_round") Integer quoteRound,
            @JsonProperty("status") String status,
            @JsonProperty("rows") List<BidRowDto> rows) {}

    public record AwardSelection(
            @JsonProperty("rfq_line_id") UUID rfqLineId,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("quotation_line_id") UUID quotationLineId) {}

    public record AwardReq(
            @JsonProperty("selections") List<AwardSelection> selections,
            @JsonProperty("justification") String justification) {}

    public record RequoteReq(
            @JsonProperty("new_deadline") LocalDate newDeadline,
            @JsonProperty("note") String note) {}

    // ---------------- Blanket & PO ----------------
    public record BlanketLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("line_no") Integer lineNo,
            @JsonProperty("item_type") String itemType,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("uom_code") String uomCode,
            @JsonProperty("agreed_unit_price") BigDecimal agreedUnitPrice,
            @JsonProperty("max_qty") BigDecimal maxQty,
            @JsonProperty("used_qty") BigDecimal usedQty) {}

    public record BlanketDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("blanket_code") String blanketCode,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("cap_type") String capType,
            @JsonProperty("max_amount") BigDecimal maxAmount,
            @JsonProperty("used_amount") BigDecimal usedAmount,
            @JsonProperty("used_pct") BigDecimal usedPct,
            @JsonProperty("valid_from") LocalDate validFrom,
            @JsonProperty("valid_to") LocalDate validTo,
            @JsonProperty("status") String status,
            @JsonProperty("lines") List<BlanketLineDto> lines) {}

    public record BlanketReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("cap_type") String capType,
            @JsonProperty("max_amount") BigDecimal maxAmount,
            @JsonProperty("valid_from") LocalDate validFrom,
            @JsonProperty("valid_to") LocalDate validTo,
            @JsonProperty("note") String note,
            @JsonProperty("lines") List<BlanketLineDto> lines) {}

    public record PoLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("line_no") Integer lineNo,
            @JsonProperty("item_type") String itemType,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("uom_code") String uomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("ordered_qty") BigDecimal orderedQty,
            @JsonProperty("received_qty") BigDecimal receivedQty,
            @JsonProperty("accepted_qty") BigDecimal acceptedQty,
            @JsonProperty("qc_failed_qty") BigDecimal qcFailedQty,
            @JsonProperty("billed_qty") BigDecimal billedQty,
            @JsonProperty("returned_qty") BigDecimal returnedQty,
            @JsonProperty("unit_price") BigDecimal unitPrice,
            @JsonProperty("discount_pct") BigDecimal discountPct,
            @JsonProperty("tax_rate") BigDecimal taxRate,
            @JsonProperty("line_total") BigDecimal lineTotal) {}

    public record PoDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("po_code") String poCode,
            @JsonProperty("po_type") String poType,
            @JsonProperty("blanket_order_id") UUID blanketOrderId,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("warehouse_id") UUID warehouseId,
            @JsonProperty("buyer_user_id") UUID buyerUserId,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("prepayment_pct") BigDecimal prepaymentPct,
            @JsonProperty("expected_date") LocalDate expectedDate,
            @JsonProperty("subtotal") BigDecimal subtotal,
            @JsonProperty("tax_total") BigDecimal taxTotal,
            @JsonProperty("grand_total") BigDecimal grandTotal,
            @JsonProperty("current_revision") Integer currentRevision,
            @JsonProperty("status") String status,
            @JsonProperty("incoming_sync_id") UUID incomingSyncId,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("lines") List<PoLineDto> lines,
            @JsonProperty("created_at") Instant createdAt) {}

    public record PoReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("branch_id") UUID branchId,
            @JsonProperty("department_id") UUID departmentId,
            @JsonProperty("warehouse_id") UUID warehouseId,
            @JsonProperty("currency_code") String currencyCode,
            @JsonProperty("payment_term_code") String paymentTermCode,
            @JsonProperty("prepayment_pct") BigDecimal prepaymentPct,
            @JsonProperty("expected_date") LocalDate expectedDate,
            @JsonProperty("note") String note,
            @JsonProperty("lines") List<PoLineDto> lines) {}

    public record PoChangeLineReq(
            @JsonProperty("po_line_id") UUID poLineId,
            @JsonProperty("new_qty") BigDecimal newQty,
            @JsonProperty("new_unit_price") BigDecimal newUnitPrice) {}

    public record PoChangeReq(
            @JsonProperty("reason") String reason,
            @JsonProperty("lines") List<PoChangeLineReq> lines) {}

    public record PoRevisionDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("revision_no") Integer revisionNo,
            @JsonProperty("change_reason") String changeReason,
            @JsonProperty("delta_amount") BigDecimal deltaAmount,
            @JsonProperty("requires_reapproval") boolean requiresReapproval,
            @JsonProperty("changed_by") UUID changedBy,
            @JsonProperty("created_at") Instant createdAt) {}

    public record DeliveryScheduleDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("po_line_id") UUID poLineId,
            @JsonProperty("batch_no") Integer batchNo,
            @JsonProperty("expected_date") LocalDate expectedDate,
            @JsonProperty("scheduled_qty") BigDecimal scheduledQty,
            @JsonProperty("received_qty") BigDecimal receivedQty,
            @JsonProperty("note") String note) {}

    // ---------------- SES & Landed Cost ----------------
    public record SesLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("po_line_id") UUID poLineId,
            @JsonProperty("accepted_qty") BigDecimal acceptedQty,
            @JsonProperty("completion_pct") BigDecimal completionPct,
            @JsonProperty("unit_price") BigDecimal unitPrice,
            @JsonProperty("line_amount") BigDecimal lineAmount) {}

    public record SesDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("ses_code") String sesCode,
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("po_code") String poCode,
            @JsonProperty("acceptance_date") LocalDate acceptanceDate,
            @JsonProperty("acceptor_user_id") UUID acceptorUserId,
            @JsonProperty("total_accepted_amount") BigDecimal totalAcceptedAmount,
            @JsonProperty("status") String status,
            @JsonProperty("note") String note,
            @JsonProperty("lines") List<SesLineDto> lines) {}

    public record SesReq(
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("acceptance_date") LocalDate acceptanceDate,
            @JsonProperty("note") String note,
            @JsonProperty("lines") List<SesLineDto> lines) {}

    public record LandedCostAllocationDto(
            @JsonProperty("gr_voucher_id") UUID grVoucherId,
            @JsonProperty("gr_voucher_code") String grVoucherCode,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("base_value") BigDecimal baseValue,
            @JsonProperty("weight") BigDecimal weight,
            @JsonProperty("allocated_amount") BigDecimal allocatedAmount,
            @JsonProperty("stock_portion") BigDecimal stockPortion,
            @JsonProperty("cogs_portion") BigDecimal cogsPortion) {}

    public record LandedCostDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("lcv_code") String lcvCode,
            @JsonProperty("allocation_method") String allocationMethod,
            @JsonProperty("total_charge_amount") BigDecimal totalChargeAmount,
            @JsonProperty("status") String status,
            @JsonProperty("note") String note,
            @JsonProperty("allocations") List<LandedCostAllocationDto> allocations) {}

    public record LandedCostReq(
            @JsonProperty("allocation_method") String allocationMethod,
            @JsonProperty("total_charge_amount") BigDecimal totalChargeAmount,
            @JsonProperty("note") String note,
            @JsonProperty("items") List<LandedCostAllocationDto> items) {}

    // ---------------- Vendor Bills / 3-Way Match / AP / Returns ----------------
    public record BillLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("po_line_id") UUID poLineId,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("item_name") String itemName,
            @JsonProperty("billed_uom_code") String billedUomCode,
            @JsonProperty("uom_factor") BigDecimal uomFactor,
            @JsonProperty("billed_qty") BigDecimal billedQty,
            @JsonProperty("base_billed_qty") BigDecimal baseBilledQty,
            @JsonProperty("billed_unit_price") BigDecimal billedUnitPrice,
            @JsonProperty("po_unit_price_snapshot") BigDecimal poUnitPriceSnapshot,
            @JsonProperty("accepted_qty_snapshot") BigDecimal acceptedQtySnapshot,
            @JsonProperty("qty_variance") BigDecimal qtyVariance,
            @JsonProperty("price_variance_pct") BigDecimal priceVariancePct,
            @JsonProperty("line_match_result") String lineMatchResult,
            @JsonProperty("tax_rate") BigDecimal taxRate,
            @JsonProperty("line_total") BigDecimal lineTotal) {}

    public record BillDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("bill_code") String billCode,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("invoice_series") String invoiceSeries,
            @JsonProperty("invoice_number") String invoiceNumber,
            @JsonProperty("invoice_date") LocalDate invoiceDate,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("subtotal") BigDecimal subtotal,
            @JsonProperty("tax_total") BigDecimal taxTotal,
            @JsonProperty("grand_total") BigDecimal grandTotal,
            @JsonProperty("paid_amount") BigDecimal paidAmount,
            @JsonProperty("match_status") String matchStatus,
            @JsonProperty("status") String status,
            @JsonProperty("override_reason") String overrideReason,
            @JsonProperty("is_demo_data") boolean isDemoData,
            @JsonProperty("lines") List<BillLineDto> lines) {}

    public record BillReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("invoice_series") String invoiceSeries,
            @JsonProperty("invoice_number") String invoiceNumber,
            @JsonProperty("invoice_date") LocalDate invoiceDate,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("lines") List<BillLineDto> lines) {}

    public record ThreeWayMatchDto(
            @JsonProperty("bill_id") UUID billId,
            @JsonProperty("bill_code") String billCode,
            @JsonProperty("match_status") String matchStatus,
            @JsonProperty("match_result_code") String matchResultCode,
            @JsonProperty("lines") List<BillLineDto> lines) {}

    public record VarianceOverrideReq(
            @JsonProperty("reason") String reason,
            @JsonProperty("decision") String decision) {}

    public record PaymentDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("payment_code") String paymentCode,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("payment_type") String paymentType,
            @JsonProperty("payment_date") LocalDate paymentDate,
            @JsonProperty("method_code") String methodCode,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("unallocated_amount") BigDecimal unallocatedAmount,
            @JsonProperty("status") String status,
            @JsonProperty("note") String note) {}

    public record PaymentReq(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("payment_type") String paymentType,
            @JsonProperty("bill_id") UUID billId,
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("payment_date") LocalDate paymentDate,
            @JsonProperty("method_code") String methodCode,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("note") String note) {}

    public record OffsetReq(
            @JsonProperty("bill_id") UUID billId,
            @JsonProperty("debit_note_id") UUID debitNoteId,
            @JsonProperty("amount") BigDecimal amount) {}

    public record ApLedgerDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("entry_type") String entryType,
            @JsonProperty("credit_amount") BigDecimal creditAmount,
            @JsonProperty("debit_amount") BigDecimal debitAmount,
            @JsonProperty("running_balance") BigDecimal runningBalance,
            @JsonProperty("ref_doc_type") String refDocType,
            @JsonProperty("ref_doc_code") String refDocCode,
            @JsonProperty("due_date") LocalDate dueDate,
            @JsonProperty("created_at") Instant createdAt) {}

    public record ApAgingRowDto(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("current_amt") BigDecimal currentAmt,
            @JsonProperty("days_1_30") BigDecimal days130,
            @JsonProperty("days_31_60") BigDecimal days3160,
            @JsonProperty("days_61_90") BigDecimal days6190,
            @JsonProperty("over_90") BigDecimal over90,
            @JsonProperty("total_outstanding") BigDecimal totalOutstanding) {}

    public record ApAgingReportDto(
            @JsonProperty("as_of_date") LocalDate asOfDate,
            @JsonProperty("total_current") BigDecimal totalCurrent,
            @JsonProperty("total_1_30") BigDecimal total130,
            @JsonProperty("total_31_60") BigDecimal total3160,
            @JsonProperty("total_61_90") BigDecimal total6190,
            @JsonProperty("total_over_90") BigDecimal totalOver90,
            @JsonProperty("grand_total") BigDecimal grandTotal,
            @JsonProperty("rows") List<ApAgingRowDto> rows) {}

    public record SpendReportRowDto(
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("order_count") long orderCount,
            @JsonProperty("total_spend") BigDecimal totalSpend) {}

    public record ReturnLineDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("po_line_id") UUID poLineId,
            @JsonProperty("sku_id") UUID skuId,
            @JsonProperty("return_qty") BigDecimal returnQty,
            @JsonProperty("unit_price_snapshot") BigDecimal unitPriceSnapshot,
            @JsonProperty("line_amount") BigDecimal lineAmount,
            @JsonProperty("condition_code") String conditionCode) {}

    public record PurchaseReturnDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("return_code") String returnCode,
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("po_code") String poCode,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("return_source_type") String returnSourceType,
            @JsonProperty("return_reason") String returnReason,
            @JsonProperty("status") String status,
            @JsonProperty("debit_note_id") UUID debitNoteId,
            @JsonProperty("lines") List<ReturnLineDto> lines) {}

    public record PurchaseReturnReq(
            @JsonProperty("po_id") UUID poId,
            @JsonProperty("gr_voucher_id") UUID grVoucherId,
            @JsonProperty("return_source_type") String returnSourceType,
            @JsonProperty("return_reason") String returnReason,
            @JsonProperty("lines") List<ReturnLineDto> lines) {}

    public record DebitNoteDto(
            @JsonProperty("id") UUID id,
            @JsonProperty("debit_note_code") String debitNoteCode,
            @JsonProperty("supplier_id") UUID supplierId,
            @JsonProperty("supplier_name") String supplierName,
            @JsonProperty("purchase_return_id") UUID purchaseReturnId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("applied_amount") BigDecimal appliedAmount,
            @JsonProperty("status") String status,
            @JsonProperty("reason") String reason,
            @JsonProperty("posted_at") Instant postedAt) {}

    public record RefundReceiptReq(
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("note") String note) {}

    // ---------------- Audit / Policy / Starter Pack ----------------
    public record ApprovalLogDto(
            @JsonProperty("step_no") Integer stepNo,
            @JsonProperty("actor_user_id") UUID actorUserId,
            @JsonProperty("actor_role") String actorRole,
            @JsonProperty("decision") String decision,
            @JsonProperty("comment") String comment,
            @JsonProperty("device_channel") String deviceChannel,
            @JsonProperty("decided_at") Instant decidedAt) {}

    public record FieldDiffDto(
            @JsonProperty("field_name") String fieldName,
            @JsonProperty("old_value") String oldValue,
            @JsonProperty("new_value") String newValue,
            @JsonProperty("reason") String reason,
            @JsonProperty("changed_by") UUID changedBy,
            @JsonProperty("changed_at") Instant changedAt) {}

    public record LineageEdgeDto(
            @JsonProperty("from_doc_type") String fromDocType,
            @JsonProperty("from_doc_code") String fromDocCode,
            @JsonProperty("to_doc_type") String toDocType,
            @JsonProperty("to_doc_code") String toDocCode,
            @JsonProperty("relation_type") String relationType,
            @JsonProperty("created_at") Instant createdAt) {}

    public record AuditFourLayerDto(
            @JsonProperty("entity_type") String entityType,
            @JsonProperty("entity_id") UUID entityId,
            @JsonProperty("approvals") List<ApprovalLogDto> approvals,
            @JsonProperty("diffs") List<FieldDiffDto> diffs,
            @JsonProperty("lineage") List<LineageEdgeDto> lineage) {}

    public record PolicyDto(
            @JsonProperty("strict_avl_required") boolean strictAvlRequired,
            @JsonProperty("rfq_required_threshold") BigDecimal rfqRequiredThreshold,
            @JsonProperty("min_rfq_suppliers") Integer minRfqSuppliers,
            @JsonProperty("default_over_budget_policy") String defaultOverBudgetPolicy,
            @JsonProperty("match_qty_tolerance_pct") BigDecimal matchQtyTolerancePct,
            @JsonProperty("match_price_tolerance_pct") BigDecimal matchPriceTolerancePct,
            @JsonProperty("match_price_tolerance_amt") BigDecimal matchPriceToleranceAmt,
            @JsonProperty("po_change_reapprove_pct") BigDecimal poChangeReapprovePct,
            @JsonProperty("score_weight_otd") BigDecimal scoreWeightOtd,
            @JsonProperty("score_weight_quality") BigDecimal scoreWeightQuality,
            @JsonProperty("score_weight_match") BigDecimal scoreWeightMatch,
            @JsonProperty("sod_enforced") boolean sodEnforced,
            @JsonProperty("sod_relaxed_small_team") boolean sodRelaxedSmallTeam) {}

    public record ReadinessDto(
            @JsonProperty("policy_configured") boolean policyConfigured,
            @JsonProperty("default_forms_count") int defaultFormsCount,
            @JsonProperty("default_forms_target") int defaultFormsTarget,
            @JsonProperty("default_templates_count") int defaultTemplatesCount,
            @JsonProperty("default_templates_target") int defaultTemplatesTarget,
            @JsonProperty("default_workflows_count") int defaultWorkflowsCount,
            @JsonProperty("default_workflows_target") int defaultWorkflowsTarget,
            @JsonProperty("demo_data_present") boolean demoDataPresent,
            @JsonProperty("demo_suppliers_count") long demoSuppliersCount,
            @JsonProperty("demo_orders_count") long demoOrdersCount) {}

    public record BootstrapResultDto(
            @JsonProperty("policy_created") boolean policyCreated,
            @JsonProperty("workflows_seeded") int workflowsSeeded,
            @JsonProperty("forms_seeded") int formsSeeded,
            @JsonProperty("templates_seeded") int templatesSeeded,
            @JsonProperty("catalogs_seeded") int catalogsSeeded) {}

    public record DemoDataResultDto(
            @JsonProperty("action") String action,
            @JsonProperty("suppliers_affected") long suppliersAffected,
            @JsonProperty("orders_affected") long ordersAffected,
            @JsonProperty("budgets_affected") long budgetsAffected) {}

    public record DemoResetReq(
            @JsonProperty("confirm") String confirm) {}

    public record DocOutputResultDto(
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("document_code") String documentCode,
            @JsonProperty("format") String format,
            @JsonProperty("watermarked") boolean watermarked,
            @JsonProperty("email_status") String emailStatus) {}

    public record FormSchemaDto(
            @JsonProperty("entity_type") String entityType,
            @JsonProperty("form_id") UUID formId,
            @JsonProperty("form_version") int formVersion,
            @JsonProperty("schema_json") JsonNode schemaJson,
            @JsonProperty("system_locked_fields") List<String> systemLockedFields,
            @JsonProperty("scope_level") String scopeLevel) {}

    public record DocEmailReq(
            @JsonProperty("to") List<String> to,
            @JsonProperty("language") String language,
            @JsonProperty("format") String format,
            @JsonProperty("template_code") String templateCode,
            @JsonProperty("snapshot_id") UUID snapshotId) {}

    public record DocEmailResultDto(
            @JsonProperty("email_log_id") UUID emailLogId,
            @JsonProperty("status") String status,
            @JsonProperty("subject") String subject,
            @JsonProperty("queued_at") Instant queuedAt) {}

    public record DocDownloadUrlDto(
            @JsonProperty("url") String url,
            @JsonProperty("expires_in_seconds") long expiresInSeconds) {}
}
