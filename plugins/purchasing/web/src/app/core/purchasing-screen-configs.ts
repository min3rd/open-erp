import { SelectOption } from '@shared';

export type PurchasingColumnType = 'text' | 'code' | 'money' | 'number' | 'pct' | 'date' | 'badge' | 'bool-hold' | 'enum';

export interface PurchasingColumnDef {
  key: string;
  labelKey: string;
  type: PurchasingColumnType;
  align?: 'left' | 'center' | 'right';
  sortable?: boolean;
  defaultHidden?: boolean;
  /** Optional composite field formatter (e.g. serial/number or score/grade). */
  format?: 'serial_no' | 'score_grade' | 'effective_range' | 'tiers_count' | 'lines_count' | 'code_name_dept';
}

export interface PurchasingTabDef {
  id: string;
  labelKey: string;
}

export interface PurchasingFilterOption {
  value: string;
  labelKey: string;
}

export interface PurchasingScreenDef {
  key: string;
  entityPrefix: string;
  titleKey: string;
  infoKey: string;
  codeField: string;
  statusField?: string;
  auditEntityType?: string;
  createLabelKey?: string;
  showSearch?: boolean;
  statusOptions?: PurchasingFilterOption[];
  tabs?: PurchasingTabDef[];
  columns: PurchasingColumnDef[];
  tabColumns?: Record<string, PurchasingColumnDef[]>;
}

export const PURCHASING_SCREENS: Record<string, PurchasingScreenDef> = {
  suppliers: {
    key: 'suppliers',
    entityPrefix: 'purchasing-suppliers',
    titleKey: 'PUR_SUP_TITLE',
    infoKey: 'PUR_SUP_INFO',
    codeField: 'supplier_code',
    statusField: 'lifecycle_status',
    auditEntityType: 'SUPPLIER',
    createLabelKey: 'PUR_SUP_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'ACTIVE', labelKey: 'PUR_STATUS_ACTIVE' },
      { value: 'PROBATION', labelKey: 'PUR_STATUS_PROBATION' },
      { value: 'WATCH', labelKey: 'PUR_STATUS_WATCH' },
      { value: 'BLACKLISTED', labelKey: 'PUR_STATUS_BLACKLISTED' },
    ],
    columns: [
      { key: 'supplier_code', labelKey: 'PUR_SUP_COL_CODE', type: 'code', sortable: true },
      { key: 'name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'tax_code', labelKey: 'PUR_SUP_COL_TAX', type: 'code' },
      { key: 'group_code', labelKey: 'PUR_SUP_COL_GROUP', type: 'text', align: 'center' },
      { key: 'latest_score', labelKey: 'PUR_SUP_COL_SCORE', type: 'text', align: 'center', format: 'score_grade', sortable: true },
      { key: 'lifecycle_status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center', sortable: true },
      { key: 'payment_hold_pending_bank', labelKey: 'PUR_SUP_COL_HOLD', type: 'bool-hold', align: 'center' },
    ],
  },
  avl: {
    key: 'avl',
    entityPrefix: 'purchasing-avl',
    titleKey: 'PUR_AVL_TITLE',
    infoKey: 'PUR_AVL_INFO',
    codeField: 'sku_code',
    statusField: 'approval_status',
    showSearch: true,
    tabs: [
      { id: 'avl', labelKey: 'PUR_AVL_TAB_AVL' },
      { id: 'pricelists', labelKey: 'PUR_AVL_TAB_PRICELIST' },
    ],
    columns: [
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'sku_code', labelKey: 'PUR_AVL_COL_SKU', type: 'code', sortable: true },
      { key: 'moq', labelKey: 'PUR_AVL_COL_MOQ', type: 'number', align: 'right' },
      { key: 'lead_time_days', labelKey: 'PUR_AVL_COL_LEAD_TIME', type: 'number', align: 'right' },
      { key: 'approval_status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
    tabColumns: {
      pricelists: [
        { key: 'id', labelKey: 'PUR_AVL_COL_PRICE_CODE', type: 'code' },
        { key: 'currency_code', labelKey: 'PUR_COMMON_CURRENCY', type: 'code', align: 'center' },
        { key: 'valid_from', labelKey: 'PUR_AVL_COL_EFFECTIVE', type: 'text', format: 'effective_range' },
        { key: 'tiers', labelKey: 'PUR_AVL_COL_TIERS', type: 'text', align: 'center', format: 'tiers_count' },
      ],
    },
  },
  budgets: {
    key: 'budgets',
    entityPrefix: 'purchasing-budgets',
    titleKey: 'PUR_BUD_TITLE',
    infoKey: 'PUR_BUD_INFO',
    codeField: 'cost_center_code',
    createLabelKey: 'PUR_BUD_ADD',
    showSearch: true,
    columns: [
      { key: 'cost_center_code', labelKey: 'PUR_BUD_COL_COST_CENTER', type: 'code', sortable: true },
      { key: 'expense_category_code', labelKey: 'PUR_SUP_COL_GROUP', type: 'text', align: 'center' },
      { key: 'period_key', labelKey: 'PUR_COMMON_PERIOD', type: 'code', align: 'center', sortable: true },
      { key: 'budget_limit', labelKey: 'PUR_BUD_COL_ALLOCATED', type: 'money', align: 'right' },
      { key: 'committed_amount', labelKey: 'PUR_BUD_COL_COMMITTED', type: 'money', align: 'right' },
      { key: 'actual_spent', labelKey: 'PUR_BUD_COL_SPENT', type: 'money', align: 'right' },
      { key: 'remaining_amount', labelKey: 'PUR_BUD_COL_AVAILABLE', type: 'money', align: 'right' },
      { key: 'utilization_pct', labelKey: 'PUR_BUD_COL_UTIL', type: 'pct', align: 'right' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  requisitions: {
    key: 'requisitions',
    entityPrefix: 'purchasing-pr',
    titleKey: 'PUR_PR_TITLE',
    infoKey: 'PUR_PR_INFO',
    codeField: 'pr_code',
    statusField: 'status',
    auditEntityType: 'PR',
    createLabelKey: 'PUR_PR_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'DRAFT', labelKey: 'PUR_STATUS_DRAFT' },
      { value: 'PENDING_APPROVAL', labelKey: 'PUR_STATUS_PENDING_APPROVAL' },
      { value: 'APPROVED', labelKey: 'PUR_STATUS_APPROVED' },
      { value: 'REJECTED', labelKey: 'PUR_STATUS_REJECTED' },
    ],
    columns: [
      { key: 'pr_code', labelKey: 'PUR_PR_COL_CODE', type: 'code', sortable: true },
      { key: 'source_type', labelKey: 'PUR_PR_COL_SOURCE', type: 'enum' },
      { key: 'total_estimated', labelKey: 'PUR_PR_COL_AMOUNT', type: 'money', align: 'right', sortable: true },
      { key: 'lines', labelKey: 'PUR_PR_COL_LINES', type: 'text', align: 'center', format: 'lines_count' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center', sortable: true },
    ],
  },
  rfqs: {
    key: 'rfqs',
    entityPrefix: 'purchasing-rfq',
    titleKey: 'PUR_RFQ_TITLE',
    infoKey: 'PUR_RFQ_INFO',
    codeField: 'rfq_code',
    statusField: 'status',
    auditEntityType: 'RFQ',
    createLabelKey: 'PUR_RFQ_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'DRAFT', labelKey: 'PUR_STATUS_DRAFT' },
      { value: 'SENT', labelKey: 'PUR_STATUS_SENT' },
      { value: 'EVALUATING', labelKey: 'PUR_STATUS_EVALUATING' },
      { value: 'AWARDED', labelKey: 'PUR_STATUS_AWARDED' },
    ],
    columns: [
      { key: 'rfq_code', labelKey: 'PUR_RFQ_COL_CODE', type: 'code', sortable: true },
      { key: 'title', labelKey: 'PUR_RFQ_COL_TITLE', type: 'text', sortable: true },
      { key: 'quote_round', labelKey: 'PUR_RFQ_COL_ROUND', type: 'number', align: 'center' },
      { key: 'quote_deadline', labelKey: 'PUR_RFQ_COL_DEADLINE', type: 'date', align: 'center' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  'blanket-orders': {
    key: 'blanket-orders',
    entityPrefix: 'purchasing-bpa',
    titleKey: 'PUR_BPA_TITLE',
    infoKey: 'PUR_BPA_INFO',
    codeField: 'blanket_code',
    statusField: 'status',
    createLabelKey: 'PUR_BPA_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'ACTIVE', labelKey: 'PUR_STATUS_ACTIVE' },
      { value: 'EXHAUSTED', labelKey: 'PUR_STATUS_EXHAUSTED' },
      { value: 'CLOSED', labelKey: 'PUR_STATUS_CLOSED' },
    ],
    columns: [
      { key: 'blanket_code', labelKey: 'PUR_BPA_COL_CODE', type: 'code', sortable: true },
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'max_amount', labelKey: 'PUR_BPA_COL_CAP', type: 'money', align: 'right' },
      { key: 'used_amount', labelKey: 'PUR_BPA_COL_CALLED', type: 'money', align: 'right' },
      { key: 'used_pct', labelKey: 'PUR_BPA_COL_UTIL', type: 'pct', align: 'right' },
      { key: 'valid_to', labelKey: 'PUR_BPA_COL_END', type: 'date', align: 'center' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  orders: {
    key: 'orders',
    entityPrefix: 'purchasing-po',
    titleKey: 'PUR_PO_TITLE',
    infoKey: 'PUR_PO_INFO',
    codeField: 'po_code',
    statusField: 'status',
    auditEntityType: 'PO',
    createLabelKey: 'PUR_PO_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'DRAFT', labelKey: 'PUR_STATUS_DRAFT' },
      { value: 'PENDING_APPROVAL', labelKey: 'PUR_STATUS_PENDING_APPROVAL' },
      { value: 'APPROVED', labelKey: 'PUR_STATUS_APPROVED' },
      { value: 'ORDERED', labelKey: 'PUR_STATUS_ORDERED' },
      { value: 'PARTIALLY_RECEIVED', labelKey: 'PUR_STATUS_PARTIALLY_RECEIVED' },
      { value: 'FULLY_RECEIVED', labelKey: 'PUR_STATUS_FULLY_RECEIVED' },
    ],
    columns: [
      { key: 'po_code', labelKey: 'PUR_PO_COL_CODE', type: 'code', sortable: true },
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'expected_date', labelKey: 'PUR_PO_COL_EXPECTED', type: 'date', align: 'center', sortable: true },
      { key: 'grand_total', labelKey: 'PUR_COMMON_TOTAL', type: 'money', align: 'right', sortable: true },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center', sortable: true },
    ],
  },
  ses: {
    key: 'ses',
    entityPrefix: 'purchasing-ses',
    titleKey: 'PUR_SES_TITLE',
    infoKey: 'PUR_SES_INFO',
    codeField: 'ses_code',
    statusField: 'status',
    auditEntityType: 'SES',
    createLabelKey: 'PUR_SES_ADD',
    showSearch: true,
    columns: [
      { key: 'ses_code', labelKey: 'PUR_SES_COL_CODE', type: 'code', sortable: true },
      { key: 'po_code', labelKey: 'PUR_PO_COL_CODE', type: 'code' },
      { key: 'total_accepted_amount', labelKey: 'PUR_SES_COL_AMOUNT', type: 'money', align: 'right' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  'landed-costs': {
    key: 'landed-costs',
    entityPrefix: 'purchasing-lc',
    titleKey: 'PUR_LC_TITLE',
    infoKey: 'PUR_LC_INFO',
    codeField: 'lcv_code',
    statusField: 'status',
    createLabelKey: 'PUR_LC_ADD',
    showSearch: true,
    columns: [
      { key: 'lcv_code', labelKey: 'PUR_LC_COL_CODE', type: 'code', sortable: true },
      { key: 'allocation_method', labelKey: 'PUR_LC_COL_METHOD', type: 'enum' },
      { key: 'total_charge_amount', labelKey: 'PUR_COMMON_TOTAL', type: 'money', align: 'right' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  bills: {
    key: 'bills',
    entityPrefix: 'purchasing-bill',
    titleKey: 'PUR_BILL_TITLE',
    infoKey: 'PUR_BILL_INFO',
    codeField: 'bill_code',
    statusField: 'match_status',
    auditEntityType: 'BILL',
    createLabelKey: 'PUR_BILL_ADD',
    showSearch: true,
    statusOptions: [
      { value: 'MATCHED', labelKey: 'PUR_STATUS_MATCHED' },
      { value: 'BLOCKED_MISMATCH', labelKey: 'PUR_STATUS_BLOCKED_MISMATCH' },
      { value: 'OVERRIDE_APPROVED', labelKey: 'PUR_STATUS_OVERRIDE_APPROVED' },
      { value: 'POSTED', labelKey: 'PUR_STATUS_POSTED' },
    ],
    columns: [
      { key: 'bill_code', labelKey: 'PUR_BILL_COL_CODE', type: 'code', sortable: true },
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'invoice_number', labelKey: 'PUR_BILL_COL_SERIAL', type: 'code', format: 'serial_no' },
      { key: 'due_date', labelKey: 'PUR_BILL_COL_DUE', type: 'date', align: 'center', sortable: true },
      { key: 'grand_total', labelKey: 'PUR_COMMON_TOTAL', type: 'money', align: 'right', sortable: true },
      { key: 'match_status', labelKey: 'PUR_BILL_COL_MATCH', type: 'badge', align: 'center' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
  },
  ap: {
    key: 'ap',
    entityPrefix: 'purchasing-ap',
    titleKey: 'PUR_AP_TITLE',
    infoKey: 'PUR_AP_INFO',
    codeField: 'payment_code',
    statusField: 'status',
    createLabelKey: 'PUR_PAY_ADD',
    tabs: [
      { id: 'payments', labelKey: 'PUR_AP_TAB_PAYMENTS' },
      { id: 'ledger', labelKey: 'PUR_AP_TAB_LEDGER' },
      { id: 'aging', labelKey: 'PUR_AP_TAB_AGING' },
    ],
    columns: [
      { key: 'payment_code', labelKey: 'PUR_AP_COL_PAY_CODE', type: 'code', sortable: true },
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text' },
      { key: 'payment_date', labelKey: 'PUR_AP_COL_PAY_DATE', type: 'date', align: 'center' },
      { key: 'amount', labelKey: 'PUR_COMMON_TOTAL', type: 'money', align: 'right' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
    tabColumns: {
      ledger: [
        { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text' },
        { key: 'entry_type', labelKey: 'PUR_AP_COL_ENTRY_TYPE', type: 'enum' },
        { key: 'debit_amount', labelKey: 'PUR_AP_COL_DEBIT', type: 'money', align: 'right' },
        { key: 'credit_amount', labelKey: 'PUR_AP_COL_CREDIT', type: 'money', align: 'right' },
        { key: 'running_balance', labelKey: 'PUR_AP_COL_BALANCE', type: 'money', align: 'right' },
      ],
      aging: [
        { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text' },
        { key: 'current_amt', labelKey: 'PUR_AP_COL_CURRENT', type: 'money', align: 'right' },
        { key: 'days_1_30', labelKey: 'PUR_AP_COL_1_30', type: 'money', align: 'right' },
        { key: 'days_31_60', labelKey: 'PUR_AP_COL_31_60', type: 'money', align: 'right' },
        { key: 'days_61_90', labelKey: 'PUR_AP_COL_61_90', type: 'money', align: 'right' },
        { key: 'over_90', labelKey: 'PUR_AP_COL_OVER_90', type: 'money', align: 'right' },
        { key: 'total_outstanding', labelKey: 'PUR_AP_COL_OUTSTANDING', type: 'money', align: 'right' },
      ],
    },
  },
  returns: {
    key: 'returns',
    entityPrefix: 'purchasing-ret',
    titleKey: 'PUR_RET_TITLE',
    infoKey: 'PUR_RET_INFO',
    codeField: 'return_code',
    statusField: 'status',
    auditEntityType: 'RETURN',
    createLabelKey: 'PUR_RET_ADD',
    tabs: [
      { id: 'returns', labelKey: 'PUR_RET_TAB_RETURNS' },
      { id: 'debit-notes', labelKey: 'PUR_RET_TAB_DEBIT' },
    ],
    columns: [
      { key: 'return_code', labelKey: 'PUR_RET_COL_CODE', type: 'code', sortable: true },
      { key: 'po_code', labelKey: 'PUR_PO_COL_CODE', type: 'code' },
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text' },
      { key: 'return_reason', labelKey: 'PUR_COMMON_REASON', type: 'text' },
      { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
    ],
    tabColumns: {
      'debit-notes': [
        { key: 'debit_note_code', labelKey: 'PUR_RET_COL_DN_CODE', type: 'code', sortable: true },
        { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text' },
        { key: 'amount', labelKey: 'PUR_COMMON_TOTAL', type: 'money', align: 'right' },
        { key: 'status', labelKey: 'PUR_SUP_COL_STATUS', type: 'badge', align: 'center' },
      ],
    },
  },
  reports: {
    key: 'reports',
    entityPrefix: 'purchasing-rep',
    titleKey: 'PUR_REP_TITLE',
    infoKey: 'PUR_REP_INFO',
    codeField: 'supplier_name',
    columns: [
      { key: 'supplier_name', labelKey: 'PUR_SUP_COL_NAME', type: 'text', sortable: true },
      { key: 'order_count', labelKey: 'PUR_REP_COL_ORDERS', type: 'number', align: 'right' },
      { key: 'total_spend', labelKey: 'PUR_REP_COL_SPEND', type: 'money', align: 'right', sortable: true },
    ],
  },
};

export function toSelectOptions(
  options: PurchasingFilterOption[] | undefined,
  translate: (k: string) => string,
  allLabel: string,
): SelectOption[] {
  return [
    { value: '', label: allLabel },
    ...(options ?? []).map((opt) => ({ value: opt.value, label: translate(opt.labelKey) })),
  ];
}
