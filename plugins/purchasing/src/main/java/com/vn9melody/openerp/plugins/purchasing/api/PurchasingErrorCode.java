package com.vn9melody.openerp.plugins.purchasing.api;

/**
 * Standardized UPPER_SNAKE_CASE error & success codes for Purchasing (DES-API-S15-001).
 */
public final class PurchasingErrorCode {

    private PurchasingErrorCode() {}

    // Common
    public static final String PUR_VALIDATION_FAILED = "PURCHASING_VALIDATION_FAILED";
    public static final String PUR_INVALID_FILTER_ENUM = "PURCHASING_INVALID_FILTER_ENUM";
    public static final String PUR_INVALID_PAGE_SIZE = "PURCHASING_INVALID_PAGE_SIZE";
    public static final String PUR_SOD_VIOLATION = "PURCHASING_SOD_VIOLATION";
    public static final String PUR_NOT_FOUND = "PURCHASING_NOT_FOUND";
    public static final String PUR_CONFLICT = "PURCHASING_CONFLICT";
    public static final String PUR_INVALID_STATE = "PURCHASING_INVALID_STATE";
    public static final String PUR_DATE_RANGE_INVALID = "PURCHASING_DATE_RANGE_INVALID";

    // Suppliers / KYC / AVL / Pricelist
    public static final String PUR_SUPPLIER_NOT_FOUND = "PURCHASING_SUPPLIER_NOT_FOUND";
    public static final String PUR_SUPPLIER_TAX_CODE_DUPLICATE = "PURCHASING_SUPPLIER_TAX_CODE_DUPLICATE";
    public static final String PUR_SUPPLIER_BLACKLISTED = "PURCHASING_SUPPLIER_BLACKLISTED";
    public static final String PUR_CHANGE_REQUEST_PENDING = "PURCHASING_CHANGE_REQUEST_PENDING";
    public static final String PUR_BANK_CHANGE_PENDING_APPROVAL = "PURCHASING_BANK_CHANGE_PENDING_APPROVAL";
    public static final String PUR_AVL_DUPLICATE = "PURCHASING_AVL_DUPLICATE";
    public static final String PUR_AVL_REQUIRED = "PURCHASING_AVL_REQUIRED";
    public static final String PUR_PRICE_TIER_OVERLAP = "PURCHASING_PRICE_TIER_OVERLAP";

    // Budgets
    public static final String PUR_BUDGET_DUPLICATE = "PURCHASING_BUDGET_DUPLICATE";
    public static final String PUR_BUDGET_EXCEEDED = "PURCHASING_BUDGET_EXCEEDED";
    public static final String PUR_BUDGET_BELOW_USED = "PURCHASING_BUDGET_BELOW_USED";

    // PR / RFQ
    public static final String PUR_PR_NOT_APPROVED = "PURCHASING_PR_NOT_APPROVED";
    public static final String PUR_PR_ALREADY_ORDERED = "PURCHASING_PR_ALREADY_ORDERED";
    public static final String PUR_AWARD_JUSTIFICATION_REQUIRED = "PURCHASING_AWARD_JUSTIFICATION_REQUIRED";
    public static final String PUR_RFQ_MIN_SUPPLIERS = "PURCHASING_RFQ_MIN_SUPPLIERS";

    // Blanket / PO
    public static final String PUR_BLANKET_CAP_EXCEEDED = "PURCHASING_BLANKET_CAP_EXCEEDED";
    public static final String PUR_PO_QTY_BELOW_RECEIVED_OR_BILLED = "PURCHASING_PO_QTY_BELOW_RECEIVED_OR_BILLED";
    public static final String PUR_SCHEDULE_QTY_MISMATCH = "PURCHASING_SCHEDULE_QTY_MISMATCH";

    // SES / Landed Cost
    public static final String PUR_SES_QTY_EXCEEDED = "PURCHASING_SES_QTY_EXCEEDED";
    public static final String PUR_LANDED_COST_WEIGHT_MISSING = "PURCHASING_LANDED_COST_WEIGHT_MISSING";

    // Bill / Match / Payment / Return
    public static final String PUR_DUPLICATE_INVOICE = "PURCHASING_DUPLICATE_INVOICE";
    public static final String PUR_THREE_WAY_MISMATCH = "PURCHASING_THREE_WAY_MISMATCH";
    public static final String PUR_RETURN_QTY_EXCEEDED = "PURCHASING_RETURN_QTY_EXCEEDED";
    public static final String PUR_SCORECARD_WEIGHT_INVALID = "PURCHASING_SCORECARD_WEIGHT_INVALID";
    public static final String PUR_DEMO_RESET_CONFIRM_INVALID = "PURCHASING_DEMO_RESET_CONFIRM_INVALID";

    // Success codes
    public static final String OK_OVERVIEW = "PURCHASING_OVERVIEW_SUCCESS";
    public static final String OK_SUPPLIER_LIST = "PURCHASING_SUPPLIER_LIST_SUCCESS";
    public static final String OK_SUPPLIER_GET = "PURCHASING_SUPPLIER_GET_SUCCESS";
    public static final String OK_SUPPLIER_CREATED = "PURCHASING_SUPPLIER_CREATED";
    public static final String OK_SUPPLIER_UPDATED = "PURCHASING_SUPPLIER_UPDATED";
    public static final String OK_SUPPLIER_BLACKLISTED = "PURCHASING_SUPPLIER_BLACKLISTED";
    public static final String OK_CHANGE_REQUEST_CREATED = "PURCHASING_CHANGE_REQUEST_CREATED";
    public static final String OK_CHANGE_REQUEST_DECIDED = "PURCHASING_CHANGE_REQUEST_DECIDED";
    public static final String OK_CONTACT_SAVED = "PURCHASING_CONTACT_SAVED";
    public static final String OK_KYC_SAVED = "PURCHASING_KYC_SAVED";
    public static final String OK_AVL_LIST = "PURCHASING_AVL_LIST_SUCCESS";
    public static final String OK_AVL_SAVED = "PURCHASING_AVL_SAVED";
    public static final String OK_PRICELIST_LIST = "PURCHASING_PRICELIST_LIST_SUCCESS";
    public static final String OK_PRICELIST_SAVED = "PURCHASING_PRICELIST_SAVED";
    public static final String OK_SCORECARD_LIST = "PURCHASING_SCORECARD_LIST_SUCCESS";
    public static final String OK_BUDGET_LIST = "PURCHASING_BUDGET_LIST_SUCCESS";
    public static final String OK_BUDGET_CREATED = "PURCHASING_BUDGET_CREATED";
    public static final String OK_BUDGET_ADJUSTED = "PURCHASING_BUDGET_ADJUSTED";
    public static final String OK_BUDGET_LEDGER = "PURCHASING_BUDGET_LEDGER_SUCCESS";
    public static final String OK_PR_LIST = "PURCHASING_PR_LIST_SUCCESS";
    public static final String OK_PR_SAVED = "PURCHASING_PR_SAVED";
    public static final String OK_PR_SUBMITTED = "PURCHASING_PR_SUBMITTED";
    public static final String OK_PR_DECIDED = "PURCHASING_PR_DECIDED";
    public static final String OK_PR_CONSOLIDATED = "PURCHASING_PR_CONSOLIDATED";
    public static final String OK_PR_CANCELLED = "PURCHASING_PR_CANCELLED";
    public static final String OK_REORDER_LIST = "PURCHASING_REORDER_LIST_SUCCESS";
    public static final String OK_CRM_DEMAND_LIST = "PURCHASING_CRM_DEMAND_LIST_SUCCESS";
    public static final String OK_RFQ_LIST = "PURCHASING_RFQ_LIST_SUCCESS";
    public static final String OK_RFQ_SAVED = "PURCHASING_RFQ_SAVED";
    public static final String OK_RFQ_INVITATIONS_SENT = "PURCHASING_RFQ_INVITATIONS_SENT";
    public static final String OK_QUOTATION_SAVED = "PURCHASING_QUOTATION_SAVED";
    public static final String OK_BID_MATRIX = "PURCHASING_BID_MATRIX_SUCCESS";
    public static final String OK_RFQ_AWARD_SUBMITTED = "PURCHASING_RFQ_AWARD_SUBMITTED";
    public static final String OK_RFQ_AWARD_DECIDED = "PURCHASING_RFQ_AWARD_DECIDED";
    public static final String OK_RFQ_BAFO_ISSUED = "PURCHASING_RFQ_BAFO_ISSUED";
    public static final String OK_BLANKET_LIST = "PURCHASING_BLANKET_LIST_SUCCESS";
    public static final String OK_BLANKET_SAVED = "PURCHASING_BLANKET_SAVED";
    public static final String OK_RELEASE_PO_CREATED = "PURCHASING_RELEASE_PO_CREATED";
    public static final String OK_PO_LIST = "PURCHASING_PO_LIST_SUCCESS";
    public static final String OK_PO_SAVED = "PURCHASING_PO_SAVED";
    public static final String OK_PO_DECIDED = "PURCHASING_PO_DECIDED";
    public static final String OK_PO_CHANGE_ORDER = "PURCHASING_PO_CHANGE_ORDER_CREATED";
    public static final String OK_PO_CLOSED_SHORT = "PURCHASING_PO_CLOSED_SHORT";
    public static final String OK_PO_REVISIONS = "PURCHASING_PO_REVISIONS_SUCCESS";
    public static final String OK_PO_SCHEDULE_SAVED = "PURCHASING_PO_SCHEDULE_SAVED";
    public static final String OK_SES_LIST = "PURCHASING_SES_LIST_SUCCESS";
    public static final String OK_SES_SAVED = "PURCHASING_SES_SAVED";
    public static final String OK_LCV_LIST = "PURCHASING_LANDED_COST_LIST_SUCCESS";
    public static final String OK_LCV_SAVED = "PURCHASING_LANDED_COST_SAVED";
    public static final String OK_BILL_LIST = "PURCHASING_BILL_LIST_SUCCESS";
    public static final String OK_BILL_SAVED = "PURCHASING_BILL_SAVED";
    public static final String OK_BILL_POSTED = "PURCHASING_BILL_POSTED";
    public static final String OK_MATCH_VIEW = "PURCHASING_THREE_WAY_MATCH_SUCCESS";
    public static final String OK_MATCH_RERUN = "PURCHASING_MATCH_RERUN_SUCCESS";
    public static final String OK_OVERRIDE_DECIDED = "PURCHASING_VARIANCE_OVERRIDE_DECIDED";
    public static final String OK_PAYMENT_LIST = "PURCHASING_PAYMENT_LIST_SUCCESS";
    public static final String OK_PAYMENT_SAVED = "PURCHASING_PAYMENT_SAVED";
    public static final String OK_PAYMENT_REVERSED = "PURCHASING_PAYMENT_REVERSED";
    public static final String OK_AP_LEDGER = "PURCHASING_AP_LEDGER_SUCCESS";
    public static final String OK_AP_AGING = "PURCHASING_AP_AGING_SUCCESS";
    public static final String OK_REPORT_SUCCESS = "PURCHASING_REPORT_SUCCESS";
    public static final String OK_RETURN_LIST = "PURCHASING_RETURN_LIST_SUCCESS";
    public static final String OK_RETURN_SAVED = "PURCHASING_RETURN_SAVED";
    public static final String OK_DEBIT_NOTE_LIST = "PURCHASING_DEBIT_NOTE_LIST_SUCCESS";
    public static final String OK_DEBIT_NOTE_REFUNDED = "PURCHASING_DEBIT_NOTE_REFUNDED";
    public static final String OK_AUDIT_SUCCESS = "PURCHASING_AUDIT_SUCCESS";
    public static final String OK_POLICY_SUCCESS = "PURCHASING_POLICY_SUCCESS";
    public static final String OK_READINESS_SUCCESS = "PURCHASING_READINESS_SUCCESS";
    public static final String OK_DEFAULTS_BOOTSTRAPPED = "PURCHASING_DEFAULTS_BOOTSTRAPPED";
    public static final String OK_DEMO_SEEDED = "PURCHASING_DEMO_DATA_SEEDED";
    public static final String OK_DEMO_RESET = "PURCHASING_DEMO_DATA_RESET";
    public static final String OK_DOC_OUTPUT = "PURCHASING_DOC_OUTPUT_SUCCESS";
}
