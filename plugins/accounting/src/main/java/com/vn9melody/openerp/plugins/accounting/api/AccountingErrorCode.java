package com.vn9melody.openerp.plugins.accounting.api;

/**
 * Standardized UPPER_SNAKE_CASE error & success codes for Accounting (DES-API-S17-001 §4).
 */
public final class AccountingErrorCode {

    private AccountingErrorCode() {}

    // Errors
    public static final String VALIDATION_FAILED = "ACCOUNTING_VALIDATION_FAILED";
    public static final String INVALID_FILTER_ENUM = "ACCOUNTING_INVALID_FILTER_ENUM";
    public static final String INVALID_PAGE_SIZE = "ACCOUNTING_INVALID_PAGE_SIZE";
    public static final String SOD_VIOLATION = "ACCOUNTING_SOD_VIOLATION";
    public static final String SOD_REASON_REQUIRED = "ACCOUNTING_SOD_REASON_REQUIRED";
    public static final String NOT_FOUND = "ACCOUNTING_NOT_FOUND";
    public static final String CONFLICT = "ACCOUNTING_CONFLICT";
    public static final String INVALID_STATE = "ACCOUNTING_INVALID_STATE";
    public static final String DOWNGRADE_FORBIDDEN = "ACCOUNTING_DOWNGRADE_FORBIDDEN";
    public static final String UNBALANCED_ENTRY = "ACCOUNTING_UNBALANCED_ENTRY";
    public static final String PERIOD_LOCKED = "ACCOUNTING_PERIOD_LOCKED";
    public static final String INSUFFICIENT_LIQUIDITY = "ACCOUNTING_INSUFFICIENT_LIQUIDITY";
    public static final String ADVANCE_LIMIT_EXCEEDED = "ACCOUNTING_ADVANCE_LIMIT_EXCEEDED";
    public static final String DUPLICATE_VAT_INVOICE = "ACCOUNTING_DUPLICATE_VAT_INVOICE";
    public static final String ALLOC_EXCEEDS_OPEN = "ACCOUNTING_ALLOC_EXCEEDS_OPEN";
    public static final String DEPRECIATION_DUPLICATE = "ACCOUNTING_DEPRECIATION_DUPLICATE";
    public static final String CLOSING_INCOMPLETE = "ACCOUNTING_CLOSING_INCOMPLETE";
    public static final String FS_UNBALANCED = "ACCOUNTING_FS_UNBALANCED";
    public static final String RPT_RESOLUTION_REQUIRED = "ACCOUNTING_RPT_RESOLUTION_REQUIRED";
    public static final String IPO_BUDGET_EXCEEDED = "ACCOUNTING_IPO_BUDGET_EXCEEDED";
    public static final String DEMO_RESET_CONFIRM_INVALID = "ACCOUNTING_DEMO_RESET_CONFIRM_INVALID";
    public static final String DEMO_REFERENCED_BY_REAL = "ACCOUNTING_DEMO_REFERENCED_BY_REAL";

    // Success codes
    public static final String OK_OVERVIEW = "ACCOUNTING_OVERVIEW_SUCCESS";
    public static final String OK_POLICY = "ACCOUNTING_POLICY_SUCCESS";
    public static final String OK_MODE_UPGRADED = "ACCOUNTING_MODE_UPGRADED";
    public static final String OK_READINESS = "ACCOUNTING_READINESS_SUCCESS";
    public static final String OK_BOOTSTRAPPED = "ACCOUNTING_DEFAULTS_BOOTSTRAPPED";
    public static final String OK_DEMO_SEEDED = "ACCOUNTING_DEMO_DATA_SEEDED";
    public static final String OK_DEMO_RESET = "ACCOUNTING_DEMO_DATA_RESET";
    public static final String OK_LIST = "ACCOUNTING_LIST_SUCCESS";
    public static final String OK_GET = "ACCOUNTING_GET_SUCCESS";
    public static final String OK_SAVED = "ACCOUNTING_SAVED_SUCCESS";
    public static final String OK_DECIDED = "ACCOUNTING_DECIDED_SUCCESS";
    public static final String OK_EXECUTED = "ACCOUNTING_EXECUTED_SUCCESS";
    public static final String OK_REVERSED = "ACCOUNTING_REVERSED_SUCCESS";
    public static final String OK_POSTED = "ACCOUNTING_POSTED_SUCCESS";
    public static final String OK_IMPORTED = "ACCOUNTING_IMPORTED_SUCCESS";
    public static final String OK_MATCHED = "ACCOUNTING_MATCHED_SUCCESS";
    public static final String OK_ALLOCATED = "ACCOUNTING_ALLOCATED_SUCCESS";
    public static final String OK_EXPORTED = "ACCOUNTING_EXPORTED_SUCCESS";
    public static final String OK_CALCULATED = "ACCOUNTING_CALCULATED_SUCCESS";
    public static final String OK_AUDIT = "ACCOUNTING_AUDIT_SUCCESS";
    public static final String OK_DOC_OUTPUT = "ACCOUNTING_DOC_OUTPUT_SUCCESS";
}
