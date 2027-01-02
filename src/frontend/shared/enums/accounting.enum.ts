/**
 * Sprint 17 Accounting enums — 1-1 mirror of Java enums in
 * `com.vn9melody.openerp.plugins.accounting.api` (DES-API-S17-001 §2).
 */

export enum AccountingMode {
  CASHBOOK_ONLY = 'CASHBOOK_ONLY',
  VAS_TT133 = 'VAS_TT133',
  VAS_TT200 = 'VAS_TT200',
}

export enum LiquidityPolicy {
  STRICT_BLOCK = 'STRICT_BLOCK',
  WARN_WITH_APPROVAL = 'WARN_WITH_APPROVAL',
}

export enum CashAccountType {
  CASH = 'CASH',
  BANK = 'BANK',
}

export enum FiscalPeriodStatus {
  OPEN = 'OPEN',
  SOFT_LOCKED = 'SOFT_LOCKED',
  HARD_LOCKED = 'HARD_LOCKED',
}

export enum VoucherDirection {
  RECEIPT = 'RECEIPT',
  PAYMENT = 'PAYMENT',
}

export enum CashVoucherType {
  RECEIPT_01TT = 'RECEIPT_01TT',
  PAYMENT_02TT = 'PAYMENT_02TT',
  BANK_ORDER_UNC = 'BANK_ORDER_UNC',
  ADVANCE_DISB = 'ADVANCE_DISB',
  REVERSAL = 'REVERSAL',
}

export enum VoucherStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  APPROVED = 'APPROVED',
  EXECUTED = 'EXECUTED',
  REVERSED = 'REVERSED',
  CANCELLED = 'CANCELLED',
  REJECTED = 'REJECTED',
}

export enum AdvanceStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  APPROVED = 'APPROVED',
  DISBURSED = 'DISBURSED',
  PARTIALLY_SETTLED = 'PARTIALLY_SETTLED',
  SETTLED = 'SETTLED',
  REJECTED = 'REJECTED',
}

export enum ClaimSettlementMode {
  NONE = 'NONE',
  EXTRA_PAYMENT = 'EXTRA_PAYMENT',
  CASH_REFUND = 'CASH_REFUND',
  PAYROLL_DEDUCT = 'PAYROLL_DEDUCT',
}

export enum StatementMatchStatus {
  UNMATCHED = 'UNMATCHED',
  MATCHED = 'MATCHED',
  IGNORED = 'IGNORED',
}

export enum OpenItemType {
  AR = 'AR',
  AP = 'AP',
  PREPAYMENT = 'PREPAYMENT',
}

export enum AccAgingBucket {
  CURRENT = 'CURRENT',
  DAYS_1_30 = 'DAYS_1_30',
  DAYS_31_60 = 'DAYS_31_60',
  DAYS_61_90 = 'DAYS_61_90',
  OVER_90 = 'OVER_90',
}

export enum JournalEntryType {
  AUTO = 'AUTO',
  MANUAL = 'MANUAL',
  REVERSAL = 'REVERSAL',
  OPENING = 'OPENING',
  CLOSING = 'CLOSING',
  DEPRECIATION = 'DEPRECIATION',
  FX = 'FX',
  COST_154 = 'COST_154',
}

export enum FixedAssetType {
  FIXED_TANGIBLE = 'FIXED_TANGIBLE',
  FIXED_INTANGIBLE = 'FIXED_INTANGIBLE',
  TOOL_242 = 'TOOL_242',
  PREPAID_242 = 'PREPAID_242',
}

export enum FixedAssetStatus {
  ACTIVE = 'ACTIVE',
  FULLY_DEPRECIATED = 'FULLY_DEPRECIATED',
  DISPOSED = 'DISPOSED',
}

export enum FsPeriodType {
  MONTH = 'MONTH',
  QUARTER = 'QUARTER',
  SEMI_ANNUAL = 'SEMI_ANNUAL',
  ANNUAL = 'ANNUAL',
}

export enum FsDossierStatus {
  SELF_PREPARED = 'SELF_PREPARED',
  PUBLISHED_PRE_AUDIT = 'PUBLISHED_PRE_AUDIT',
  UNDER_AUDIT_REVIEW = 'UNDER_AUDIT_REVIEW',
  AUDITED_PUBLISHED = 'AUDITED_PUBLISHED',
}

export enum AuditAdjType {
  AJE = 'AJE',
  RJE = 'RJE',
}

export enum EquityEventType {
  IPO_ISSUE = 'IPO_ISSUE',
  ESOP = 'ESOP',
  TREASURY_419 = 'TREASURY_419',
  DIVIDEND_CASH = 'DIVIDEND_CASH',
  DIVIDEND_STOCK = 'DIVIDEND_STOCK',
}

export enum GroupEntityRole {
  PARENT = 'PARENT',
  SUBSIDIARY = 'SUBSIDIARY',
  ASSOCIATE = 'ASSOCIATE',
}

export enum IfrsStandardCode {
  IFRS9 = 'IFRS9',
  IFRS15 = 'IFRS15',
  IFRS16 = 'IFRS16',
}

export enum DisclosureType {
  QUARTER = 'QUARTER',
  SEMI_ANNUAL = 'SEMI_ANNUAL',
  ANNUAL = 'ANNUAL',
  PROFIT_EXPLANATION = 'PROFIT_EXPLANATION',
}

export enum AuditTabType {
  APPROVAL = 'APPROVAL',
  DIFF = 'DIFF',
  LINEAGE = 'LINEAGE',
  LEDGER = 'LEDGER',
}
