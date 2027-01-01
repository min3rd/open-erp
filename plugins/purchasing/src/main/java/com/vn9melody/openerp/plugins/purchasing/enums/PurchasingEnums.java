package com.vn9melody.openerp.plugins.purchasing.enums;

/** Canonical Purchasing domain enums (1-1 with @shared/enums/purchasing.enum.ts). */
public final class PurchasingEnums {

    private PurchasingEnums() {}

    public enum PurchaseItemType { STOCKABLE, SERVICE_OR_EXPENSE }
    public enum SupplierLifecycleStatus { PROBATION, ACTIVE, WATCH, BLACKLISTED }
    public enum SupplierChangeType { BANK_ACCOUNT, TAX_CODE, UNBLACKLIST }
    public enum ChangeRequestStatus { PENDING_APPROVAL, APPROVED, REJECTED }
    public enum KycAlertStatus { VALID, EXPIRING_SOON, EXPIRED }
    public enum AvlApprovalStatus { PENDING, APPROVED, SUSPENDED }
    public enum SupplierScoreGrade { A, B, C, D }
    public enum BudgetPeriodType { MONTH, QUARTER, YEAR }
    public enum OverBudgetPolicy { WARN_ESCALATE, STRICT_BLOCK }
    public enum BudgetEntryType { INIT, ADJUST, COMMIT, RELEASE, ACTUAL, REVERSAL }
    public enum PrSourceType { DEPARTMENT_PR, MIN_REPLENISHMENT, BACK_TO_BACK }
    public enum PrStatus { DRAFT, PENDING_APPROVAL, APPROVED, PARTIALLY_ORDERED, ORDERED, REJECTED, CANCELLED }
    public enum RfqStatus { DRAFT, SENT, QUOTING, EVALUATING, PENDING_AWARD_APPROVAL, AWARDED, CANCELLED }
    public enum QuotationStatus { RECEIVED, SELECTED, PARTIALLY_SELECTED, NOT_SELECTED }
    public enum BlanketCapType { AMOUNT, QUANTITY }
    public enum BlanketStatus { DRAFT, PENDING_APPROVAL, ACTIVE, EXHAUSTED, EXPIRED, CLOSED }
    public enum PoType { STANDARD, RELEASE }
    public enum PoStatus { DRAFT, PENDING_APPROVAL, CONFIRMED, PARTIALLY_RECEIVED, FULLY_RECEIVED, CLOSED_SHORT, CANCELLED }
    public enum SesStatus { DRAFT, PENDING_APPROVAL, APPROVED, REJECTED }
    public enum LandedCostMethod { BY_VALUE, BY_QUANTITY, BY_WEIGHT_VOLUME }
    public enum LandedCostStatus { DRAFT, POSTED, REVERSED }
    public enum BillMatchStatus { PENDING, MATCHED, BLOCKED_MISMATCH, OVERRIDE_APPROVED }
    public enum BillStatus { DRAFT, MATCHED, BLOCKED_MISMATCH, READY_FOR_PAYMENT, PARTIALLY_PAID, PAID, CANCELLED }
    public enum MatchResultCode { MATCHED_EXACT, MATCHED_WITHIN_TOLERANCE, BLOCKED_QTY_MISMATCH, BLOCKED_PRICE_MISMATCH, BLOCKED_BOTH }
    public enum PaymentType { BILL_PAYMENT, PREPAYMENT, REVERSAL }
    public enum PaymentStatus { POSTED, PENDING_REVERSAL, REVERSED }
    public enum ReturnSourceType { QC_QUARANTINE, POST_RECEIPT }
    public enum PurchaseReturnStatus { DRAFT, PENDING_APPROVAL, WAITING_WAREHOUSE, RETURNED, REJECTED, CANCELLED }
    public enum DebitNoteStatus { DRAFT, POSTED, PARTIALLY_APPLIED, APPLIED }
    public enum AgingBucket { CURRENT, DAYS_1_30, DAYS_31_60, DAYS_61_90, OVER_90 }
    public enum ApprovalDecision { SUBMIT, APPROVE, REJECT, REQUEST_CHANGES, DELEGATE, TIMEOUT_ESCALATE }
    public enum AuditTabType { APPROVAL, DIFF, LINEAGE, LEDGER }
    public enum DecisionAction { APPROVE, REJECT, REQUEST_CHANGES }
}
