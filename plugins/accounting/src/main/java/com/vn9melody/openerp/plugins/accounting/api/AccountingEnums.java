package com.vn9melody.openerp.plugins.accounting.api;

/** 1-1 Java mirror of Accounting enums in `@shared/enums/accounting.enum.ts` (DES-API-S17-001 §2). */
public final class AccountingEnums {

    private AccountingEnums() {}

    public enum AccountingMode { CASHBOOK_ONLY, VAS_TT133, VAS_TT200 }
    public enum LiquidityPolicy { STRICT_BLOCK, WARN_WITH_APPROVAL }
    public enum CashAccountType { CASH, BANK }
    public enum FiscalPeriodStatus { OPEN, SOFT_LOCKED, HARD_LOCKED }
    public enum VoucherDirection { RECEIPT, PAYMENT }
    public enum CashVoucherType { RECEIPT_01TT, PAYMENT_02TT, BANK_ORDER_UNC, ADVANCE_DISB, REVERSAL }
    public enum VoucherStatus { DRAFT, PENDING_APPROVAL, APPROVED, EXECUTED, REVERSED, CANCELLED, REJECTED }
    public enum AdvanceStatus { DRAFT, PENDING_APPROVAL, APPROVED, DISBURSED, PARTIALLY_SETTLED, SETTLED, REJECTED }
    public enum ClaimSettlementMode { NONE, EXTRA_PAYMENT, CASH_REFUND, PAYROLL_DEDUCT }
    public enum StatementMatchStatus { UNMATCHED, MATCHED, IGNORED }
    public enum OpenItemType { AR, AP, PREPAYMENT }
    public enum AgingBucket { CURRENT, DAYS_1_30, DAYS_31_60, DAYS_61_90, OVER_90 }
    public enum JournalEntryType { AUTO, MANUAL, REVERSAL, OPENING, CLOSING, DEPRECIATION, FX, COST_154 }
    public enum FixedAssetType { FIXED_TANGIBLE, FIXED_INTANGIBLE, TOOL_242, PREPAID_242 }
    public enum FixedAssetStatus { ACTIVE, FULLY_DEPRECIATED, DISPOSED }
    public enum FsPeriodType { MONTH, QUARTER, SEMI_ANNUAL, ANNUAL }
    public enum FsDossierStatus { SELF_PREPARED, PUBLISHED_PRE_AUDIT, UNDER_AUDIT_REVIEW, AUDITED_PUBLISHED }
    public enum AuditAdjType { AJE, RJE }
    public enum EquityEventType { IPO_ISSUE, ESOP, TREASURY_419, DIVIDEND_CASH, DIVIDEND_STOCK }
    public enum GroupEntityRole { PARENT, SUBSIDIARY, ASSOCIATE }
    public enum IfrsStandardCode { IFRS9, IFRS15, IFRS16 }
    public enum DisclosureType { QUARTER, SEMI_ANNUAL, ANNUAL, PROFIT_EXPLANATION }
    public enum AuditTabType { APPROVAL, DIFF, LINEAGE, LEDGER }
}
