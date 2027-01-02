-- =====================================================================
-- Sprint 17 / TASK-837 — Accounting module schema (50 acc_* tables + RLS)
-- DES-DB-S17-001 v0.1; ADR-S22-001 v1.0.
--
-- * Unified schema public, prefix acc_*.
-- * All 50 tables carry tenant_id UUID NOT NULL, ENABLE + FORCE RLS,
--   policy pol_<table>_tenant (tenant_id = public.op_current_tenant()).
-- * Append-only tables guarded by trigger public.fn_acc_prevent_mutation()
--   and SELECT/INSERT-only grants for openerp_app:
--     acc_journal_lines, acc_ar_ap_allocations, acc_approval_logs,
--     acc_field_audit_diffs, acc_document_lineage.
-- * Zero demo transactions in Flyway production migrations.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. Config, COA, Cash/Bank Accounts, Fiscal Periods & Opening (6 tables)
-- ---------------------------------------------------------------------

-- #1
CREATE TABLE IF NOT EXISTS public.acc_tenant_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    accounting_mode VARCHAR(24) NOT NULL DEFAULT 'VAS_TT133',
    base_currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    cash_liquidity_policy VARCHAR(24) NOT NULL DEFAULT 'STRICT_BLOCK',
    bank_liquidity_policy VARCHAR(24) NOT NULL DEFAULT 'WARN_WITH_APPROVAL',
    max_advance_per_employee NUMERIC(19,4) NOT NULL DEFAULT 50000000.0000,
    advance_overdue_days_alert INTEGER NOT NULL DEFAULT 15,
    block_new_advance_if_overdue BOOLEAN NOT NULL DEFAULT FALSE,
    four_eyes_cash_threshold NUMERIC(19,4) NOT NULL DEFAULT 5000000.0000,
    rounding_diff_tolerance NUMERIC(19,4) NOT NULL DEFAULT 1000.0000,
    cit_rate_default NUMERIC(5,2) NOT NULL DEFAULT 20.00,
    is_public_listed_company BOOLEAN NOT NULL DEFAULT FALSE,
    sod_relaxed_small_team BOOLEAN NOT NULL DEFAULT FALSE,
    sod_relaxed_reason VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_tenant_policies UNIQUE (tenant_id),
    CONSTRAINT chk_acc_policy_mode CHECK (accounting_mode IN ('CASHBOOK_ONLY','VAS_TT133','VAS_TT200')),
    CONSTRAINT chk_acc_policy_cash_liq CHECK (cash_liquidity_policy IN ('STRICT_BLOCK','WARN_WITH_APPROVAL')),
    CONSTRAINT chk_acc_policy_bank_liq CHECK (bank_liquidity_policy IN ('STRICT_BLOCK','WARN_WITH_APPROVAL'))
);

-- #2
CREATE TABLE IF NOT EXISTS public.acc_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_code VARCHAR(20) NOT NULL,
    name VARCHAR(255) NOT NULL,
    parent_code VARCHAR(20),
    normal_side VARCHAR(10) NOT NULL DEFAULT 'DEBIT',
    track_partner BOOLEAN NOT NULL DEFAULT FALSE,
    track_currency BOOLEAN NOT NULL DEFAULT FALSE,
    track_project BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    maker_user_id UUID,
    checker_user_id UUID,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_accounts_code UNIQUE (tenant_id, account_code),
    CONSTRAINT chk_acc_accounts_side CHECK (normal_side IN ('DEBIT','CREDIT','BOTH')),
    CONSTRAINT chk_acc_accounts_status CHECK (status IN ('PENDING_APPROVAL','ACTIVE','INACTIVE'))
);
CREATE INDEX IF NOT EXISTS idx_acc_accounts_parent ON public.acc_accounts (tenant_id, parent_code);

-- #3
CREATE TABLE IF NOT EXISTS public.acc_cash_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    account_type VARCHAR(16) NOT NULL DEFAULT 'CASH',
    branch_id UUID,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    gl_account_code VARCHAR(20) NOT NULL DEFAULT '1111',
    custodian_employee_id UUID,
    custodian_user_id UUID,
    bank_name VARCHAR(255),
    bank_bin VARCHAR(16),
    bank_account_no VARCHAR(64),
    opening_balance NUMERIC(19,4) NOT NULL DEFAULT 0,
    physical_balance NUMERIC(19,4) NOT NULL DEFAULT 0,
    committed_outflow NUMERIC(19,4) NOT NULL DEFAULT 0,
    pending_inflow NUMERIC(19,4) NOT NULL DEFAULT 0,
    is_ipo_proceed_account BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_cash_accounts_code UNIQUE (tenant_id, code),
    CONSTRAINT chk_acc_cash_type CHECK (account_type IN ('CASH','BANK'))
);
CREATE INDEX IF NOT EXISTS idx_acc_cash_demo ON public.acc_cash_accounts (tenant_id, is_demo_data) WHERE is_demo_data = TRUE;

-- #4
CREATE TABLE IF NOT EXISTS public.acc_fiscal_periods (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    fiscal_year INTEGER NOT NULL,
    period_no INTEGER NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    temp_unlock_until TIMESTAMPTZ,
    unlock_reason VARCHAR(500),
    unlock_maker_user_id UUID,
    unlock_checker_user_id UUID,
    locked_by UUID,
    locked_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_fiscal_periods_key UNIQUE (tenant_id, period_key),
    CONSTRAINT chk_acc_period_no CHECK (period_no BETWEEN 1 AND 12),
    CONSTRAINT chk_acc_period_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_acc_period_status CHECK (status IN ('OPEN','SOFT_LOCKED','HARD_LOCKED'))
);

-- #5
CREATE TABLE IF NOT EXISTS public.acc_cashflow_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    direction VARCHAR(8) NOT NULL DEFAULT 'OUT',
    b03_code VARCHAR(16),
    default_gl_account VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_cashflow_cat_code UNIQUE (tenant_id, code),
    CONSTRAINT chk_acc_cashflow_dir CHECK (direction IN ('IN','OUT'))
);

-- #6
CREATE TABLE IF NOT EXISTS public.acc_opening_balance_batches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    batch_code VARCHAR(40) NOT NULL,
    as_of_date DATE NOT NULL,
    total_debit NUMERIC(19,4) NOT NULL DEFAULT 0,
    total_credit NUMERIC(19,4) NOT NULL DEFAULT 0,
    lines_json JSONB,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    journal_entry_id UUID,
    posted_by UUID,
    posted_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_opening_batch_code UNIQUE (tenant_id, batch_code),
    CONSTRAINT chk_acc_opening_status CHECK (status IN ('DRAFT','POSTED')),
    CONSTRAINT chk_acc_opening_balanced CHECK (status <> 'POSTED' OR total_debit = total_credit)
);

-- ---------------------------------------------------------------------
-- 2. Payment Requests, Cash Vouchers & Fund Transfers (4 tables)
-- ---------------------------------------------------------------------

-- #7
CREATE TABLE IF NOT EXISTS public.acc_payment_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    request_code VARCHAR(40) NOT NULL,
    direction VARCHAR(16) NOT NULL DEFAULT 'PAYMENT',
    partner_type VARCHAR(24),
    partner_id UUID,
    partner_name VARCHAR(255),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    fx_rate NUMERIC(19,8) NOT NULL DEFAULT 1,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    base_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    is_related_party BOOLEAN NOT NULL DEFAULT FALSE,
    rpt_resolution_no VARCHAR(100),
    rpt_resolution_file_id UUID,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    reason VARCHAR(500),
    reject_reason VARCHAR(500),
    requester_user_id UUID,
    approver_user_id UUID,
    workflow_instance_id UUID,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_pay_req_code UNIQUE (tenant_id, request_code),
    CONSTRAINT chk_acc_pay_req_dir CHECK (direction IN ('RECEIPT','PAYMENT')),
    CONSTRAINT chk_acc_pay_req_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','CONVERTED','REJECTED','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_acc_pay_req_status ON public.acc_payment_requests (tenant_id, status, requester_user_id);

-- #8
CREATE TABLE IF NOT EXISTS public.acc_payment_request_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    request_id UUID NOT NULL REFERENCES public.acc_payment_requests(id) ON DELETE CASCADE,
    line_no INTEGER NOT NULL DEFAULT 1,
    cashflow_category_code VARCHAR(40),
    amount NUMERIC(19,4) NOT NULL,
    branch_id UUID,
    department_id UUID,
    project_id UUID,
    business_segment_id VARCHAR(64),
    allocation_pct NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    ipo_proceed_item_id UUID,
    note VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_acc_pay_req_line_amt CHECK (amount > 0)
);

-- #9
CREATE TABLE IF NOT EXISTS public.acc_cash_vouchers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    voucher_code VARCHAR(40) NOT NULL,
    voucher_type VARCHAR(24) NOT NULL DEFAULT 'PAYMENT_02TT',
    request_id UUID REFERENCES public.acc_payment_requests(id) ON DELETE SET NULL,
    cash_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    partner_type VARCHAR(24),
    partner_id UUID,
    partner_name VARCHAR(255),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    fx_rate NUMERIC(19,8) NOT NULL DEFAULT 1,
    amount NUMERIC(19,4) NOT NULL,
    base_amount NUMERIC(19,4) NOT NULL,
    voucher_date DATE NOT NULL,
    actual_cash_date DATE,
    description VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    preparer_user_id UUID,
    approver_user_id UUID,
    cashier_user_id UUID,
    reversed_voucher_id UUID,
    reversal_reason VARCHAR(500),
    journal_entry_id UUID,
    reprint_count INTEGER NOT NULL DEFAULT 0,
    proof_photo_data TEXT,
    signature_data TEXT,
    signature_file_id UUID,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_cash_voucher_code UNIQUE (tenant_id, voucher_code),
    CONSTRAINT chk_acc_voucher_type CHECK (voucher_type IN ('RECEIPT_01TT','PAYMENT_02TT','BANK_ORDER_UNC','ADVANCE_DISB','REVERSAL')),
    CONSTRAINT chk_acc_voucher_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','EXECUTED','REVERSED','CANCELLED','REJECTED'))
);
CREATE INDEX IF NOT EXISTS idx_acc_cash_voucher_acct ON public.acc_cash_vouchers (tenant_id, cash_account_id, status, actual_cash_date);

-- #10
CREATE TABLE IF NOT EXISTS public.acc_fund_transfers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    transfer_code VARCHAR(40) NOT NULL,
    source_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    target_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    amount NUMERIC(19,4) NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    fx_rate NUMERIC(19,8) NOT NULL DEFAULT 1,
    transfer_date DATE NOT NULL,
    description VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    maker_user_id UUID,
    checker_user_id UUID,
    journal_entry_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_fund_transfer_code UNIQUE (tenant_id, transfer_code),
    CONSTRAINT chk_acc_fund_transfer_diff CHECK (source_account_id <> target_account_id AND amount > 0),
    CONSTRAINT chk_acc_fund_transfer_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','EXECUTED','REVERSED','REJECTED','CANCELLED'))
);

-- ---------------------------------------------------------------------
-- 3. Employee Advances (141) & Expense Claims (3 tables)
-- ---------------------------------------------------------------------

-- #11
CREATE TABLE IF NOT EXISTS public.acc_employee_advances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    advance_code VARCHAR(40) NOT NULL,
    employee_id UUID,
    employee_name VARCHAR(255),
    requester_user_id UUID,
    approver_user_id UUID,
    project_id UUID,
    department_id UUID,
    requested_amount NUMERIC(19,4) NOT NULL,
    disbursed_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    settled_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    due_date DATE NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    disburse_voucher_id UUID,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_emp_adv_code UNIQUE (tenant_id, advance_code),
    CONSTRAINT chk_acc_emp_adv_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','DISBURSED','PARTIALLY_SETTLED','SETTLED','REJECTED'))
);
CREATE INDEX IF NOT EXISTS idx_acc_emp_adv_emp ON public.acc_employee_advances (tenant_id, employee_id, status, due_date);

-- #12
CREATE TABLE IF NOT EXISTS public.acc_expense_claims (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    claim_code VARCHAR(40) NOT NULL,
    employee_id UUID,
    employee_name VARCHAR(255),
    requester_user_id UUID,
    approver_user_id UUID,
    advance_id UUID REFERENCES public.acc_employee_advances(id) ON DELETE SET NULL,
    total_claimed NUMERIC(19,4) NOT NULL DEFAULT 0,
    total_approved NUMERIC(19,4) NOT NULL DEFAULT 0,
    diff_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    settlement_mode VARCHAR(24) NOT NULL DEFAULT 'NONE',
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    settlement_doc_id UUID,
    proof_photo_data TEXT,
    signature_data TEXT,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_exp_claim_code UNIQUE (tenant_id, claim_code),
    CONSTRAINT chk_acc_exp_claim_mode CHECK (settlement_mode IN ('NONE','EXTRA_PAYMENT','CASH_REFUND','PAYROLL_DEDUCT')),
    CONSTRAINT chk_acc_exp_claim_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','SETTLED','REJECTED'))
);

-- #13
CREATE TABLE IF NOT EXISTS public.acc_expense_claim_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    claim_id UUID NOT NULL REFERENCES public.acc_expense_claims(id) ON DELETE CASCADE,
    line_no INTEGER NOT NULL DEFAULT 1,
    expense_group_code VARCHAR(40),
    amount_before_tax NUMERIC(19,4) NOT NULL DEFAULT 0,
    vat_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    vat_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    invoice_no VARCHAR(64),
    invoice_series VARCHAR(32),
    supplier_tax_code VARCHAR(32),
    invoice_file_id UUID,
    department_id UUID,
    project_id UUID,
    description VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_acc_exp_claim_line_amt CHECK (amount_before_tax >= 0)
);

-- ---------------------------------------------------------------------
-- 4. Bank Statements, Recon Rules & FX Revaluations (4 tables)
-- ---------------------------------------------------------------------

-- #14
CREATE TABLE IF NOT EXISTS public.acc_bank_statement_imports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    bank_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    bank_template_code VARCHAR(32) NOT NULL DEFAULT 'GENERIC_CSV',
    file_name VARCHAR(255),
    total_rows INTEGER NOT NULL DEFAULT 0,
    inserted_rows INTEGER NOT NULL DEFAULT 0,
    duplicate_rows INTEGER NOT NULL DEFAULT 0,
    imported_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    imported_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- #15
CREATE TABLE IF NOT EXISTS public.acc_bank_statement_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    import_id UUID REFERENCES public.acc_bank_statement_imports(id) ON DELETE SET NULL,
    bank_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    source_type VARCHAR(24) NOT NULL DEFAULT 'FILE',
    tx_date DATE NOT NULL,
    amount NUMERIC(19,4) NOT NULL,
    description VARCHAR(500),
    bank_ref_no VARCHAR(100),
    tx_hash VARCHAR(64) NOT NULL,
    match_status VARCHAR(16) NOT NULL DEFAULT 'UNMATCHED',
    matched_refs JSONB,
    matched_by UUID,
    matched_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_bank_line_hash UNIQUE (tenant_id, bank_account_id, tx_hash),
    CONSTRAINT chk_acc_bank_line_status CHECK (match_status IN ('UNMATCHED','MATCHED','IGNORED'))
);

-- #16
CREATE TABLE IF NOT EXISTS public.acc_bank_recon_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rule_name VARCHAR(120) NOT NULL,
    keyword_pattern VARCHAR(200) NOT NULL,
    direction VARCHAR(8) NOT NULL DEFAULT 'OUT',
    target_gl_account VARCHAR(20) NOT NULL,
    cashflow_category_code VARCHAR(40),
    priority INTEGER NOT NULL DEFAULT 10,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE
);

-- #17
CREATE TABLE IF NOT EXISTS public.acc_fx_revaluation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    rates_json JSONB,
    total_gain NUMERIC(19,4) NOT NULL DEFAULT 0,
    total_loss NUMERIC(19,4) NOT NULL DEFAULT 0,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_fx_reval_status CHECK (status IN ('POSTED','REVERSED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_fx_reval_posted
    ON public.acc_fx_revaluation_runs (tenant_id, period_key) WHERE status = 'POSTED';

-- ---------------------------------------------------------------------
-- 5. AR/AP Open Items, Allocations, Offsets & Payment Runs (6 tables)
-- ---------------------------------------------------------------------

-- #18
CREATE TABLE IF NOT EXISTS public.acc_open_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    item_type VARCHAR(16) NOT NULL,
    source_module VARCHAR(32) NOT NULL DEFAULT 'accounting',
    source_doc_id UUID,
    source_doc_code VARCHAR(64) NOT NULL,
    partner_type VARCHAR(24),
    partner_id UUID,
    partner_name VARCHAR(255),
    partner_tax_code VARCHAR(32),
    is_related_party BOOLEAN NOT NULL DEFAULT FALSE,
    is_intercompany BOOLEAN NOT NULL DEFAULT FALSE,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    fx_rate NUMERIC(19,8) NOT NULL DEFAULT 1,
    original_amount NUMERIC(19,4) NOT NULL,
    open_amount NUMERIC(19,4) NOT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_open_item_type CHECK (item_type IN ('AR','AP','PREPAYMENT')),
    CONSTRAINT chk_acc_open_item_status CHECK (status IN ('OPEN','PARTIAL','SETTLED')),
    CONSTRAINT chk_acc_open_item_amt CHECK (open_amount >= 0 AND open_amount <= original_amount)
);
CREATE INDEX IF NOT EXISTS idx_acc_open_item_aging ON public.acc_open_items (tenant_id, item_type, status, due_date);

-- #19 — append-only
CREATE TABLE IF NOT EXISTS public.acc_ar_ap_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    open_item_id UUID NOT NULL REFERENCES public.acc_open_items(id) ON DELETE RESTRICT,
    voucher_id UUID REFERENCES public.acc_cash_vouchers(id) ON DELETE RESTRICT,
    prepayment_item_id UUID,
    settled_amount NUMERIC(19,4) NOT NULL,
    discount_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    fx_diff_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    allocated_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    allocated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- #20
CREATE TABLE IF NOT EXISTS public.acc_ar_ap_offsets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    offset_code VARCHAR(40) NOT NULL,
    partner_id UUID,
    partner_name VARCHAR(255),
    partner_tax_code VARCHAR(32),
    offset_date DATE NOT NULL,
    total_offset_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    fx_diff_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    maker_user_id UUID,
    checker_user_id UUID,
    journal_entry_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_offset_code UNIQUE (tenant_id, offset_code),
    CONSTRAINT chk_acc_offset_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','POSTED','REVERSED','REJECTED'))
);

-- #21
CREATE TABLE IF NOT EXISTS public.acc_ar_ap_offset_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    offset_id UUID NOT NULL REFERENCES public.acc_ar_ap_offsets(id) ON DELETE CASCADE,
    ar_item_id UUID NOT NULL REFERENCES public.acc_open_items(id) ON DELETE RESTRICT,
    ap_item_id UUID NOT NULL REFERENCES public.acc_open_items(id) ON DELETE RESTRICT,
    amount NUMERIC(19,4) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_acc_offset_line_amt CHECK (amount > 0)
);

-- #22
CREATE TABLE IF NOT EXISTS public.acc_payment_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    run_code VARCHAR(40) NOT NULL,
    bank_account_id UUID NOT NULL REFERENCES public.acc_cash_accounts(id) ON DELETE RESTRICT,
    scheduled_date DATE NOT NULL,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    bank_export_template VARCHAR(32) NOT NULL DEFAULT 'VIETCOMBANK_CSV',
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    approver_user_id UUID,
    workflow_instance_id UUID,
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_pay_run_code UNIQUE (tenant_id, run_code),
    CONSTRAINT chk_acc_pay_run_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','EXPORTED','EXECUTED','CANCELLED','REJECTED'))
);

-- #23
CREATE TABLE IF NOT EXISTS public.acc_payment_run_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    run_id UUID NOT NULL REFERENCES public.acc_payment_runs(id) ON DELETE CASCADE,
    open_item_id UUID NOT NULL REFERENCES public.acc_open_items(id) ON DELETE RESTRICT,
    supplier_id UUID,
    supplier_name VARCHAR(255),
    pay_amount NUMERIC(19,4) NOT NULL,
    bank_account_snapshot JSONB,
    voucher_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_acc_pay_run_line_amt CHECK (pay_amount > 0)
);

-- ---------------------------------------------------------------------
-- 6. Auto-Posting Matrix, GL, Cost 154 & Inbox Events (5 tables)
-- ---------------------------------------------------------------------

-- #24
CREATE TABLE IF NOT EXISTS public.acc_posting_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rule_code VARCHAR(64) NOT NULL,
    accounting_mode VARCHAR(24) NOT NULL DEFAULT 'VAS_TT133',
    event_type VARCHAR(64) NOT NULL,
    category_code VARCHAR(40),
    payment_method VARCHAR(24),
    debit_account VARCHAR(20) NOT NULL,
    credit_account VARCHAR(20) NOT NULL,
    tax_account VARCHAR(20),
    priority INTEGER NOT NULL DEFAULT 10,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    maker_user_id UUID,
    checker_user_id UUID,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_posting_rule_code UNIQUE (tenant_id, rule_code)
);

-- #25
CREATE TABLE IF NOT EXISTS public.acc_journal_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entry_code VARCHAR(40) NOT NULL,
    entry_type VARCHAR(24) NOT NULL DEFAULT 'MANUAL',
    period_id UUID REFERENCES public.acc_fiscal_periods(id) ON DELETE RESTRICT,
    period_key VARCHAR(16),
    posting_date DATE NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    total_debit_base NUMERIC(19,4) NOT NULL DEFAULT 0,
    total_credit_base NUMERIC(19,4) NOT NULL DEFAULT 0,
    description VARCHAR(500),
    source_module VARCHAR(32),
    source_doc_id UUID,
    source_doc_code VARCHAR(64),
    reversed_entry_id UUID,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    maker_user_id UUID,
    checker_user_id UUID,
    posted_at TIMESTAMPTZ,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_je_code UNIQUE (tenant_id, entry_code),
    CONSTRAINT chk_acc_je_type CHECK (entry_type IN ('AUTO','MANUAL','REVERSAL','OPENING','CLOSING','DEPRECIATION','FX','COST_154')),
    CONSTRAINT chk_acc_je_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','POSTED','REVERSED','REJECTED')),
    CONSTRAINT chk_acc_je_balanced CHECK (status <> 'POSTED' OR total_debit_base = total_credit_base)
);

-- #26 — append-only
CREATE TABLE IF NOT EXISTS public.acc_journal_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entry_id UUID NOT NULL REFERENCES public.acc_journal_entries(id) ON DELETE RESTRICT,
    line_no INTEGER NOT NULL DEFAULT 1,
    account_code VARCHAR(20) NOT NULL,
    debit_foreign NUMERIC(19,4) NOT NULL DEFAULT 0,
    credit_foreign NUMERIC(19,4) NOT NULL DEFAULT 0,
    fx_rate NUMERIC(19,8) NOT NULL DEFAULT 1,
    debit_base NUMERIC(19,4) NOT NULL DEFAULT 0,
    credit_base NUMERIC(19,4) NOT NULL DEFAULT 0,
    branch_id UUID,
    department_id UUID,
    project_id UUID,
    partner_id UUID,
    business_segment_id VARCHAR(64),
    geographic_region_id VARCHAR(64),
    cashflow_b03_code VARCHAR(16),
    is_related_party BOOLEAN NOT NULL DEFAULT FALSE,
    is_intercompany BOOLEAN NOT NULL DEFAULT FALSE,
    ipo_proceed_item_id UUID,
    memo VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_acc_jl_acct_entry ON public.acc_journal_lines (tenant_id, account_code, entry_id);

-- #27
CREATE TABLE IF NOT EXISTS public.acc_cost_allocation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    allocation_basis VARCHAR(24) NOT NULL DEFAULT 'MATERIAL',
    total_627_allocated NUMERIC(19,4) NOT NULL DEFAULT 0,
    summary_json JSONB,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_cost_status CHECK (status IN ('POSTED','REVERSED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_cost_posted
    ON public.acc_cost_allocation_runs (tenant_id, period_key) WHERE status = 'POSTED';

-- #28
CREATE TABLE IF NOT EXISTS public.acc_inbox_events (
    event_id VARCHAR(120) PRIMARY KEY,
    tenant_id UUID NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    source_module VARCHAR(40) NOT NULL,
    payload_json JSONB,
    status VARCHAR(24) NOT NULL DEFAULT 'PROCESSED',
    error_code VARCHAR(64),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_inbox_status CHECK (status IN ('PROCESSED','FAILED_MAPPING'))
);

-- ---------------------------------------------------------------------
-- 7. Fixed Assets, 242 Tools/Prepaid & VAT (5 tables)
-- ---------------------------------------------------------------------

-- #29
CREATE TABLE IF NOT EXISTS public.acc_fixed_assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    asset_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    asset_type VARCHAR(24) NOT NULL DEFAULT 'FIXED_TANGIBLE',
    vendor_bill_id UUID,
    original_cost NUMERIC(19,4) NOT NULL,
    salvage_value NUMERIC(19,4) NOT NULL DEFAULT 0,
    accumulated_depr NUMERIC(19,4) NOT NULL DEFAULT 0,
    useful_life_months INTEGER NOT NULL,
    start_date DATE NOT NULL,
    department_id UUID,
    cost_account_code VARCHAR(20) NOT NULL DEFAULT '6424',
    depr_account_code VARCHAR(20) NOT NULL DEFAULT '2141',
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_asset_code UNIQUE (tenant_id, asset_code),
    CONSTRAINT chk_acc_asset_type CHECK (asset_type IN ('FIXED_TANGIBLE','FIXED_INTANGIBLE','TOOL_242','PREPAID_242')),
    CONSTRAINT chk_acc_asset_status CHECK (status IN ('ACTIVE','FULLY_DEPRECIATED','DISPOSED')),
    CONSTRAINT chk_acc_asset_cost CHECK (original_cost > 0 AND useful_life_months > 0)
);

-- #30
CREATE TABLE IF NOT EXISTS public.acc_asset_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    asset_id UUID NOT NULL REFERENCES public.acc_fixed_assets(id) ON DELETE CASCADE,
    event_type VARCHAR(16) NOT NULL,
    effective_date DATE NOT NULL,
    before_snapshot JSONB,
    after_snapshot JSONB,
    journal_entry_id UUID,
    reason VARCHAR(500),
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_asset_event_type CHECK (event_type IN ('ACQUIRE','TRANSFER','UPGRADE','DISPOSE'))
);

-- #31
CREATE TABLE IF NOT EXISTS public.acc_depreciation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    asset_count INTEGER NOT NULL DEFAULT 0,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_depr_status CHECK (status IN ('POSTED','REVERSED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_depr_posted
    ON public.acc_depreciation_runs (tenant_id, period_key) WHERE status = 'POSTED';

-- #32
CREATE TABLE IF NOT EXISTS public.acc_vat_invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    direction VARCHAR(10) NOT NULL DEFAULT 'INPUT',
    partner_tax_code VARCHAR(32) NOT NULL,
    partner_name VARCHAR(255),
    invoice_series VARCHAR(32) NOT NULL,
    invoice_number VARCHAR(32) NOT NULL,
    invoice_date DATE NOT NULL,
    tax_code VARCHAR(16) NOT NULL DEFAULT 'VAT10',
    amount_before_tax NUMERIC(19,4) NOT NULL DEFAULT 0,
    vat_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    source_doc_id UUID,
    ref_invoice_id UUID,
    adjustment_type VARCHAR(16),
    period_key VARCHAR(16) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_vat_dir CHECK (direction IN ('INPUT','OUTPUT'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_vat_input_dedup
    ON public.acc_vat_invoices (tenant_id, partner_tax_code, invoice_series, invoice_number)
    WHERE direction = 'INPUT' AND adjustment_type IS NULL;

-- #33
CREATE TABLE IF NOT EXISTS public.acc_vat_deduction_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    input_vat NUMERIC(19,4) NOT NULL DEFAULT 0,
    output_vat NUMERIC(19,4) NOT NULL DEFAULT 0,
    deducted_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    carry_forward_input NUMERIC(19,4) NOT NULL DEFAULT 0,
    payable_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_vat_ded_status CHECK (status IN ('POSTED','REVERSED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_vat_ded_posted
    ON public.acc_vat_deduction_runs (tenant_id, period_key) WHERE status = 'POSTED';

-- ---------------------------------------------------------------------
-- 8. Closing, Provisions, CIT/Deferred Tax & FS Dossiers (6 tables)
-- ---------------------------------------------------------------------

-- #34
CREATE TABLE IF NOT EXISTS public.acc_closing_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    checklist_json JSONB,
    attachments_json JSONB,
    passed_count INTEGER NOT NULL DEFAULT 0,
    closing_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS',
    updated_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_closing_period UNIQUE (tenant_id, period_key)
);

-- #35
CREATE TABLE IF NOT EXISTS public.acc_provision_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    provision_type VARCHAR(24) NOT NULL,
    calc_snapshot JSONB,
    adjustment_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_prov_type CHECK (provision_type IN ('AR_2293','INV_2294','INVEST_2291','WARRANTY_352'))
);

-- #36
CREATE TABLE IF NOT EXISTS public.acc_cit_tax_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    accounting_profit NUMERIC(19,4) NOT NULL DEFAULT 0,
    perm_adj NUMERIC(19,4) NOT NULL DEFAULT 0,
    temp_diff NUMERIC(19,4) NOT NULL DEFAULT 0,
    cit_rate NUMERIC(5,2) NOT NULL DEFAULT 20.00,
    current_cit NUMERIC(19,4) NOT NULL DEFAULT 0,
    deferred_tax_asset_243 NUMERIC(19,4) NOT NULL DEFAULT 0,
    deferred_tax_liab_347 NUMERIC(19,4) NOT NULL DEFAULT 0,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_cit_status CHECK (status IN ('POSTED','REVERSED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_cit_posted
    ON public.acc_cit_tax_runs (tenant_id, period_key) WHERE status = 'POSTED';

-- #37
CREATE TABLE IF NOT EXISTS public.acc_fs_dossiers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    dossier_code VARCHAR(40) NOT NULL,
    period_type VARCHAR(16) NOT NULL DEFAULT 'ANNUAL',
    period_key VARCHAR(16) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SELF_PREPARED',
    reclassify_short_long BOOLEAN NOT NULL DEFAULT TRUE,
    b01_json JSONB,
    b02_json JSONB,
    b03_direct_json JSONB,
    b03_indirect_json JSONB,
    balance_diff NUMERIC(19,4) NOT NULL DEFAULT 0,
    cf_diff NUMERIC(19,4) NOT NULL DEFAULT 0,
    pre_audit_snapshot JSONB,
    approvals_json JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_fs_dossier_code UNIQUE (tenant_id, dossier_code),
    CONSTRAINT chk_acc_fs_period_type CHECK (period_type IN ('MONTH','QUARTER','SEMI_ANNUAL','ANNUAL')),
    CONSTRAINT chk_acc_fs_status CHECK (status IN ('SELF_PREPARED','PUBLISHED_PRE_AUDIT','UNDER_AUDIT_REVIEW','AUDITED_PUBLISHED'))
);

-- #38
CREATE TABLE IF NOT EXISTS public.acc_fs_note_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    dossier_id UUID NOT NULL REFERENCES public.acc_fs_dossiers(id) ON DELETE CASCADE,
    note_code VARCHAR(32) NOT NULL,
    title VARCHAR(255) NOT NULL,
    auto_table_json JSONB,
    narrative_text TEXT,
    updated_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_fs_note_code UNIQUE (tenant_id, dossier_id, note_code)
);

-- #39
CREATE TABLE IF NOT EXISTS public.acc_audit_adjustments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    dossier_id UUID NOT NULL REFERENCES public.acc_fs_dossiers(id) ON DELETE CASCADE,
    adj_code VARCHAR(40) NOT NULL,
    adj_type VARCHAR(8) NOT NULL DEFAULT 'AJE',
    lines_json JSONB,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    profit_impact NUMERIC(19,4) NOT NULL DEFAULT 0,
    reason VARCHAR(500),
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    maker_user_id UUID,
    checker_user_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_audit_adj_code UNIQUE (tenant_id, dossier_id, adj_code),
    CONSTRAINT chk_acc_audit_adj_type CHECK (adj_type IN ('AJE','RJE')),
    CONSTRAINT chk_acc_audit_adj_status CHECK (status IN ('DRAFT','APPROVED','REJECTED'))
);

-- ---------------------------------------------------------------------
-- 9. Equity, EPS, RPT, Consolidation TT202, TT96, IPO & IFRS (8 tables)
-- ---------------------------------------------------------------------

-- #40
CREATE TABLE IF NOT EXISTS public.acc_equity_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    event_code VARCHAR(40) NOT NULL,
    event_type VARCHAR(24) NOT NULL,
    effective_date DATE NOT NULL,
    share_delta BIGINT NOT NULL DEFAULT 0,
    par_value NUMERIC(19,4) NOT NULL DEFAULT 10000,
    issue_price NUMERIC(19,4) NOT NULL DEFAULT 10000,
    issue_cost NUMERIC(19,4) NOT NULL DEFAULT 0,
    resolution_no VARCHAR(100),
    resolution_file_id UUID,
    journal_entry_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_equity_event_code UNIQUE (tenant_id, event_code),
    CONSTRAINT chk_acc_equity_type CHECK (event_type IN ('IPO_ISSUE','ESOP','TREASURY_419','DIVIDEND_CASH','DIVIDEND_STOCK'))
);

-- #41
CREATE TABLE IF NOT EXISTS public.acc_eps_calculations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    net_profit_parent NUMERIC(19,4) NOT NULL DEFAULT 0,
    bonus_welfare_353 NUMERIC(19,4) NOT NULL DEFAULT 0,
    preferred_dividends NUMERIC(19,4) NOT NULL DEFAULT 0,
    weighted_avg_shares BIGINT NOT NULL DEFAULT 1,
    dilutive_shares BIGINT NOT NULL DEFAULT 0,
    basic_eps NUMERIC(19,4) NOT NULL DEFAULT 0,
    diluted_eps NUMERIC(19,4) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    calculated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_eps_period UNIQUE (tenant_id, period_key)
);

-- #42
CREATE TABLE IF NOT EXISTS public.acc_related_parties (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    party_code VARCHAR(40) NOT NULL,
    party_name VARCHAR(255) NOT NULL,
    partner_id UUID,
    employee_id UUID,
    relationship_type VARCHAR(64) NOT NULL,
    board_approval_threshold NUMERIC(19,4) NOT NULL DEFAULT 0,
    remuneration_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    valid_from DATE,
    valid_to DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_rpt_code UNIQUE (tenant_id, party_code)
);

-- #43
CREATE TABLE IF NOT EXISTS public.acc_group_entities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    entity_role VARCHAR(16) NOT NULL DEFAULT 'SUBSIDIARY',
    ownership_pct NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    voting_pct NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    nci_pct NUMERIC(5,2) NOT NULL DEFAULT 0.00,
    partner_ic_id UUID,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_group_entity_code UNIQUE (tenant_id, entity_code),
    CONSTRAINT chk_acc_group_role CHECK (entity_role IN ('PARENT','SUBSIDIARY','ASSOCIATE')),
    CONSTRAINT chk_acc_group_pct CHECK (ownership_pct + nci_pct <= 100.00)
);

-- #44
CREATE TABLE IF NOT EXISTS public.acc_consolidation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    elimination_entries_json JSONB,
    separate_summary_json JSONB,
    consolidated_summary_json JSONB,
    ic_diff NUMERIC(19,4) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- #45
CREATE TABLE IF NOT EXISTS public.acc_disclosure_filings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    filing_code VARCHAR(40) NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    filing_type VARCHAR(24) NOT NULL DEFAULT 'PROFIT_EXPLANATION',
    due_date DATE,
    trigger_reasons JSONB,
    variance_yoy_pct NUMERIC(10,2),
    variance_audit_pct NUMERIC(10,2),
    explanation_text TEXT,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING_DUE',
    doc_output_id UUID,
    filed_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_disclosure_code UNIQUE (tenant_id, filing_code),
    CONSTRAINT chk_acc_disclosure_type CHECK (filing_type IN ('QUARTER','SEMI_ANNUAL','ANNUAL','PROFIT_EXPLANATION')),
    CONSTRAINT chk_acc_disclosure_status CHECK (status IN ('PENDING_DUE','DRAFTING','APPROVED','FILED'))
);

-- #46
CREATE TABLE IF NOT EXISTS public.acc_ipo_proceed_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    item_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    prospectus_limit NUMERIC(19,4) NOT NULL,
    disbursed_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    amendment_resolution_no VARCHAR(100),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_acc_ipo_item_code UNIQUE (tenant_id, item_code),
    CONSTRAINT chk_acc_ipo_amt CHECK (prospectus_limit >= 0 AND disbursed_amount >= 0)
);

-- #47
CREATE TABLE IF NOT EXISTS public.acc_ifrs_adjustments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    adj_code VARCHAR(40) NOT NULL,
    standard_code VARCHAR(16) NOT NULL,
    lines_json JSONB,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    description VARCHAR(500),
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    created_by UUID,
    approved_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_acc_ifrs_adj_code UNIQUE (tenant_id, period_key, adj_code),
    CONSTRAINT chk_acc_ifrs_std CHECK (standard_code IN ('IFRS9','IFRS15','IFRS16'))
);

-- ---------------------------------------------------------------------
-- 10. 4-Layer Immutable Audit Trail (3 tables — all append-only)
-- ---------------------------------------------------------------------

-- #48 — append-only
CREATE TABLE IF NOT EXISTS public.acc_approval_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    step_no INTEGER NOT NULL DEFAULT 1,
    action VARCHAR(32) NOT NULL,
    actor_user_id UUID,
    actor_role VARCHAR(64),
    comment VARCHAR(500),
    client_ip VARCHAR(64),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_acc_apr_log_entity ON public.acc_approval_logs (tenant_id, entity_type, entity_id, created_at);

-- #49 — append-only
CREATE TABLE IF NOT EXISTS public.acc_field_audit_diffs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    severity VARCHAR(16) NOT NULL DEFAULT 'INFO',
    before_json JSONB,
    after_json JSONB,
    reason VARCHAR(500),
    actor_user_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_acc_diff_severity CHECK (severity IN ('INFO','HIGH','CRITICAL'))
);
CREATE INDEX IF NOT EXISTS idx_acc_diff_entity ON public.acc_field_audit_diffs (tenant_id, entity_type, entity_id, created_at DESC);

-- #50 — append-only
CREATE TABLE IF NOT EXISTS public.acc_document_lineage (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    source_module VARCHAR(32) NOT NULL DEFAULT 'accounting',
    source_type VARCHAR(40) NOT NULL,
    source_id UUID NOT NULL,
    source_code VARCHAR(64),
    target_type VARCHAR(40) NOT NULL,
    target_id UUID NOT NULL,
    target_code VARCHAR(64),
    relation_type VARCHAR(40) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_acc_lineage_src ON public.acc_document_lineage (tenant_id, source_type, source_id);
CREATE INDEX IF NOT EXISTS idx_acc_lineage_tgt ON public.acc_document_lineage (tenant_id, target_type, target_id);

-- ---------------------------------------------------------------------
-- 11. Append-Only Trigger & Safe Demo Cleanup Helper
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_acc_prevent_mutation()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'DELETE'
       AND COALESCE(current_setting('app.acc_demo_reset', true), '') = 'true'
       AND OLD.is_demo_data = TRUE THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'Accounting append-only table % prohibits % operations', TG_TABLE_NAME, TG_OP;
END;
$$;

CREATE OR REPLACE FUNCTION public.fn_acc_delete_demo_append_only(p_tenant uuid)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    v_tbl text;
    v_append text[] := ARRAY[
        'acc_journal_lines', 'acc_ar_ap_allocations',
        'acc_approval_logs', 'acc_field_audit_diffs', 'acc_document_lineage'
    ];
BEGIN
    IF p_tenant IS NULL THEN
        RAISE EXCEPTION 'tenant_id is required for accounting demo cleanup';
    END IF;
    PERFORM set_config('app.current_tenant_id', p_tenant::text, true);
    PERFORM set_config('app.tenant_id', p_tenant::text, true);
    PERFORM set_config('app.acc_demo_reset', 'true', true);
    FOREACH v_tbl IN ARRAY v_append LOOP
        EXECUTE format('DELETE FROM public.%I WHERE tenant_id = $1 AND is_demo_data = TRUE', v_tbl)
            USING p_tenant;
    END LOOP;
    PERFORM set_config('app.acc_demo_reset', 'false', true);
END;
$$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT EXECUTE ON FUNCTION public.fn_acc_delete_demo_append_only(uuid) TO openerp_app;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 12. RLS, Append-Only Triggers & Least-Privilege Grants (50 tables)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_table text;
    v_tables text[] := ARRAY[
        'acc_tenant_policies', 'acc_accounts', 'acc_cash_accounts',
        'acc_fiscal_periods', 'acc_cashflow_categories', 'acc_opening_balance_batches',
        'acc_payment_requests', 'acc_payment_request_lines', 'acc_cash_vouchers', 'acc_fund_transfers',
        'acc_employee_advances', 'acc_expense_claims', 'acc_expense_claim_lines',
        'acc_bank_statement_imports', 'acc_bank_statement_lines', 'acc_bank_recon_rules', 'acc_fx_revaluation_runs',
        'acc_open_items', 'acc_ar_ap_allocations', 'acc_ar_ap_offsets', 'acc_ar_ap_offset_lines',
        'acc_payment_runs', 'acc_payment_run_lines',
        'acc_posting_rules', 'acc_journal_entries', 'acc_journal_lines', 'acc_cost_allocation_runs', 'acc_inbox_events',
        'acc_fixed_assets', 'acc_asset_events', 'acc_depreciation_runs', 'acc_vat_invoices', 'acc_vat_deduction_runs',
        'acc_closing_runs', 'acc_provision_runs', 'acc_cit_tax_runs',
        'acc_fs_dossiers', 'acc_fs_note_entries', 'acc_audit_adjustments',
        'acc_equity_events', 'acc_eps_calculations', 'acc_related_parties', 'acc_group_entities',
        'acc_consolidation_runs', 'acc_disclosure_filings', 'acc_ipo_proceed_items', 'acc_ifrs_adjustments',
        'acc_approval_logs', 'acc_field_audit_diffs', 'acc_document_lineage'
    ];
    v_append_only text[] := ARRAY[
        'acc_journal_lines', 'acc_ar_ap_allocations',
        'acc_approval_logs', 'acc_field_audit_diffs', 'acc_document_lineage'
    ];
BEGIN
    FOREACH v_table IN ARRAY v_tables LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', v_table);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', v_table);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'pol_' || v_table || '_tenant', v_table);
        EXECUTE format(
            'CREATE POLICY %I ON public.%I USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant())',
            'pol_' || v_table || '_tenant', v_table
        );
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
            EXECUTE format('REVOKE ALL ON TABLE public.%I FROM openerp_app', v_table);
            IF v_table = ANY (v_append_only) THEN
                EXECUTE format('GRANT SELECT, INSERT ON TABLE public.%I TO openerp_app', v_table);
            ELSE
                EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.%I TO openerp_app', v_table);
            END IF;
        END IF;
    END LOOP;

    FOREACH v_table IN ARRAY v_append_only LOOP
        EXECUTE format('DROP TRIGGER IF EXISTS %I ON public.%I', 'trg_' || v_table || '_append_only', v_table);
        EXECUTE format(
            'CREATE TRIGGER %I BEFORE UPDATE OR DELETE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.fn_acc_prevent_mutation()',
            'trg_' || v_table || '_append_only', v_table
        );
    END LOOP;
END
$$;

-- ---------------------------------------------------------------------
-- 13. Fail-Fast Invariant Verification
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_count int;
    v_bad text;
BEGIN
    SELECT count(*) INTO v_count
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname LIKE 'acc\_%';
    IF v_count <> 50 THEN
        RAISE EXCEPTION 'Accounting schema invariant failed: expected 50 acc_* tables, found %', v_count;
    END IF;

    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO v_bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname LIKE 'acc\_%'
       AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity
            OR NOT EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid));
    IF v_bad IS NOT NULL THEN
        RAISE EXCEPTION 'Accounting schema invariant failed: RLS incomplete for %', v_bad;
    END IF;
END
$$;
