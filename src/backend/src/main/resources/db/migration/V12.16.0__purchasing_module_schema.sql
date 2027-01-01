-- =====================================================================
-- Sprint 15 / TASK-830 — Purchasing module schema (41 pur_* tables + RLS)
-- DES-DB-S15-001 v0.2; ADR-S22-001 v1.0.
--
-- * Unified schema public, prefix pur_*.
-- * All 41 tables carry tenant_id UUID NOT NULL, ENABLE + FORCE RLS,
--   policy pol_<table>_tenant (tenant_id = public.op_current_tenant()).
-- * 6 append-only tables guarded by trigger public.fn_pur_prevent_mutation()
--   and SELECT/INSERT-only grants for openerp_app:
--     pur_budget_ledger, pur_po_revisions, pur_ap_ledger,
--     pur_approval_logs, pur_field_audit_diffs, pur_document_lineage.
-- * Zero demo transactions in Flyway production migrations.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. Supplier 360, KYC, AVL, Pricelists & Scorecards (9 tables)
-- ---------------------------------------------------------------------

-- #1
CREATE TABLE IF NOT EXISTS public.pur_suppliers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    tax_code VARCHAR(32),
    tax_code_normalized VARCHAR(32),
    group_code VARCHAR(64),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    payment_term_code VARCHAR(64),
    address VARCHAR(500),
    lifecycle_status VARCHAR(24) NOT NULL DEFAULT 'PROBATION',
    payment_hold_pending_bank BOOLEAN NOT NULL DEFAULT FALSE,
    blacklist_reason VARCHAR(500),
    latest_score NUMERIC(5,2),
    score_grade VARCHAR(2),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_suppliers_code UNIQUE (tenant_id, supplier_code),
    CONSTRAINT chk_pur_suppliers_status CHECK (lifecycle_status IN ('PROBATION','ACTIVE','WATCH','BLACKLISTED')),
    CONSTRAINT chk_pur_suppliers_grade CHECK (score_grade IS NULL OR score_grade IN ('A','B','C','D'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_suppliers_tax_code_norm
    ON public.pur_suppliers (tenant_id, tax_code_normalized)
    WHERE tax_code_normalized IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_pur_suppliers_status_name
    ON public.pur_suppliers (tenant_id, lifecycle_status, name);
CREATE INDEX IF NOT EXISTS idx_pur_suppliers_demo
    ON public.pur_suppliers (tenant_id, is_demo_data) WHERE is_demo_data = TRUE;

-- #2
CREATE TABLE IF NOT EXISTS public.pur_supplier_kyc_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    doc_type_code VARCHAR(64) NOT NULL,
    doc_number VARCHAR(100) NOT NULL,
    issued_date DATE,
    expiry_date DATE,
    attachment_file_id UUID,
    alert_status VARCHAR(24) NOT NULL DEFAULT 'VALID',
    expiry_notified_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_kyc_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_kyc_dates CHECK (expiry_date IS NULL OR issued_date IS NULL OR expiry_date >= issued_date),
    CONSTRAINT chk_pur_kyc_alert CHECK (alert_status IN ('VALID','EXPIRING_SOON','EXPIRED'))
);
CREATE INDEX IF NOT EXISTS idx_pur_kyc_supplier_expiry
    ON public.pur_supplier_kyc_documents (tenant_id, supplier_id, expiry_date);

-- #3
CREATE TABLE IF NOT EXISTS public.pur_supplier_bank_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    bank_name VARCHAR(255) NOT NULL,
    branch_name VARCHAR(255),
    account_number VARCHAR(64) NOT NULL,
    account_holder VARCHAR(255) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_bank_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_bank_status CHECK (status IN ('ACTIVE','INACTIVE'))
);
CREATE INDEX IF NOT EXISTS idx_pur_bank_supplier_status
    ON public.pur_supplier_bank_accounts (tenant_id, supplier_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_bank_default_active
    ON public.pur_supplier_bank_accounts (tenant_id, supplier_id)
    WHERE is_default = TRUE AND status = 'ACTIVE';

-- #4
CREATE TABLE IF NOT EXISTS public.pur_supplier_change_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    change_type VARCHAR(24) NOT NULL,
    before_snapshot JSONB,
    proposed_snapshot JSONB NOT NULL,
    reason VARCHAR(500) NOT NULL,
    attachment_file_ids JSONB,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_APPROVAL',
    maker_user_id UUID NOT NULL,
    checker_user_id UUID,
    decision_comment VARCHAR(500),
    decided_at TIMESTAMPTZ,
    workflow_instance_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_scr_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_scr_type CHECK (change_type IN ('BANK_ACCOUNT','TAX_CODE','UNBLACKLIST')),
    CONSTRAINT chk_pur_scr_status CHECK (status IN ('PENDING_APPROVAL','APPROVED','REJECTED')),
    CONSTRAINT chk_pur_scr_sod CHECK (checker_user_id IS NULL OR checker_user_id <> maker_user_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_scr_pending
    ON public.pur_supplier_change_requests (tenant_id, supplier_id, change_type)
    WHERE status = 'PENDING_APPROVAL';

-- #5
CREATE TABLE IF NOT EXISTS public.pur_supplier_contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    job_title VARCHAR(120),
    email VARCHAR(255),
    phone VARCHAR(40),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_contact_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_contact_primary_active
    ON public.pur_supplier_contacts (tenant_id, supplier_id)
    WHERE is_primary = TRUE AND is_active = TRUE;

-- #6
CREATE TABLE IF NOT EXISTS public.pur_avl_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    sku_id UUID NOT NULL,
    sku_code VARCHAR(80) NOT NULL,
    sku_name_snapshot VARCHAR(255),
    vendor_sku_code VARCHAR(80),
    purchase_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    uom_factor NUMERIC(18,6) NOT NULL DEFAULT 1,
    moq NUMERIC(18,6) NOT NULL DEFAULT 1,
    lead_time_days INTEGER NOT NULL DEFAULT 0,
    is_preferred BOOLEAN NOT NULL DEFAULT FALSE,
    approval_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    approved_by UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_avl_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_avl_supplier_sku UNIQUE (tenant_id, supplier_id, sku_id),
    CONSTRAINT chk_pur_avl_moq CHECK (moq > 0),
    CONSTRAINT chk_pur_avl_lead_time CHECK (lead_time_days >= 0),
    CONSTRAINT chk_pur_avl_factor CHECK (uom_factor > 0),
    CONSTRAINT chk_pur_avl_status CHECK (approval_status IN ('PENDING','APPROVED','SUSPENDED'))
);

-- #7
CREATE TABLE IF NOT EXISTS public.pur_vendor_pricelists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    avl_item_id UUID NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    valid_from DATE NOT NULL,
    valid_to DATE,
    version_no INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_pl_avl FOREIGN KEY (avl_item_id)
        REFERENCES public.pur_avl_items(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_pl_dates CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CONSTRAINT chk_pur_pl_status CHECK (status IN ('ACTIVE','INACTIVE'))
);
CREATE INDEX IF NOT EXISTS idx_pur_pl_avl_status
    ON public.pur_vendor_pricelists (tenant_id, avl_item_id, status, valid_from);

-- #8
CREATE TABLE IF NOT EXISTS public.pur_vendor_pricelist_tiers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    pricelist_id UUID NOT NULL,
    min_qty NUMERIC(18,6) NOT NULL,
    max_qty NUMERIC(18,6),
    unit_price NUMERIC(19,4) NOT NULL,
    discount_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_plt_pl FOREIGN KEY (pricelist_id)
        REFERENCES public.pur_vendor_pricelists(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_plt_qty CHECK (min_qty >= 0 AND (max_qty IS NULL OR max_qty >= min_qty)),
    CONSTRAINT chk_pur_plt_price CHECK (unit_price > 0)
);

-- #9
CREATE TABLE IF NOT EXISTS public.pur_supplier_scorecards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    otd_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    quality_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    match_compliance_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    overall_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    score_grade VARCHAR(2),
    sample_count INTEGER NOT NULL DEFAULT 0,
    calculated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_sc_supplier FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_sc_period UNIQUE (tenant_id, supplier_id, period_key),
    CONSTRAINT chk_pur_sc_grade CHECK (score_grade IS NULL OR score_grade IN ('A','B','C','D'))
);

-- ---------------------------------------------------------------------
-- 2. Department Budgets (2 tables)
-- ---------------------------------------------------------------------

-- #10
CREATE TABLE IF NOT EXISTS public.pur_department_budgets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    department_id UUID NOT NULL,
    cost_center_code VARCHAR(64),
    expense_category_code VARCHAR(64) NOT NULL DEFAULT 'GENERAL',
    period_type VARCHAR(16) NOT NULL DEFAULT 'MONTH',
    period_key VARCHAR(16) NOT NULL,
    budget_limit NUMERIC(19,2) NOT NULL,
    committed_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    actual_spent NUMERIC(19,2) NOT NULL DEFAULT 0,
    over_budget_policy VARCHAR(24) NOT NULL DEFAULT 'WARN_ESCALATE',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_budget_key UNIQUE (tenant_id, department_id, expense_category_code, period_key),
    CONSTRAINT chk_pur_budget_nonneg CHECK (budget_limit >= 0 AND committed_amount >= 0 AND actual_spent >= 0),
    CONSTRAINT chk_pur_budget_period_type CHECK (period_type IN ('MONTH','QUARTER','YEAR')),
    CONSTRAINT chk_pur_budget_policy CHECK (over_budget_policy IN ('WARN_ESCALATE','STRICT_BLOCK')),
    CONSTRAINT chk_pur_budget_status CHECK (status IN ('ACTIVE','CLOSED'))
);

-- #11 — append-only
CREATE TABLE IF NOT EXISTS public.pur_budget_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    budget_id UUID NOT NULL,
    entry_type VARCHAR(24) NOT NULL,
    amount_delta NUMERIC(19,2) NOT NULL,
    balance_after NUMERIC(19,2) NOT NULL,
    ref_doc_type VARCHAR(32),
    ref_doc_id UUID,
    ref_doc_code VARCHAR(64),
    reason VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_bl_budget FOREIGN KEY (budget_id)
        REFERENCES public.pur_department_budgets(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_bl_type CHECK (entry_type IN ('INIT','ADJUST','COMMIT','RELEASE','ACTUAL','REVERSAL'))
);
CREATE INDEX IF NOT EXISTS idx_pur_bl_budget_created
    ON public.pur_budget_ledger (tenant_id, budget_id, created_at DESC);

-- ---------------------------------------------------------------------
-- 3. PR, RFQ & Quotations (7 tables)
-- ---------------------------------------------------------------------

-- #12
CREATE TABLE IF NOT EXISTS public.pur_requisitions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    pr_code VARCHAR(40) NOT NULL,
    source_type VARCHAR(24) NOT NULL DEFAULT 'DEPARTMENT_PR',
    ref_type VARCHAR(32),
    ref_id UUID,
    ref_code VARCHAR(64),
    branch_id UUID,
    department_id UUID,
    requester_user_id UUID NOT NULL,
    required_date DATE,
    total_estimated NUMERIC(19,2) NOT NULL DEFAULT 0,
    budget_status VARCHAR(24) NOT NULL DEFAULT 'OK',
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    workflow_instance_id UUID,
    note VARCHAR(1000),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_pr_code UNIQUE (tenant_id, pr_code),
    CONSTRAINT chk_pur_pr_source CHECK (source_type IN ('DEPARTMENT_PR','MIN_REPLENISHMENT','BACK_TO_BACK')),
    CONSTRAINT chk_pur_pr_budget_status CHECK (budget_status IN ('OK','EXCEEDED_WARN','BLOCKED')),
    CONSTRAINT chk_pur_pr_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','PARTIALLY_ORDERED','ORDERED','REJECTED','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_pur_pr_status_dept
    ON public.pur_requisitions (tenant_id, status, department_id, required_date);

-- #13
CREATE TABLE IF NOT EXISTS public.pur_requisition_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    pr_id UUID NOT NULL,
    line_no INTEGER NOT NULL,
    item_type VARCHAR(24) NOT NULL DEFAULT 'STOCKABLE',
    sku_id UUID,
    item_name VARCHAR(255) NOT NULL,
    uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    base_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    uom_factor NUMERIC(18,6) NOT NULL DEFAULT 1,
    qty NUMERIC(18,6) NOT NULL,
    base_qty NUMERIC(18,6) NOT NULL,
    ordered_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    estimated_unit_price NUMERIC(19,4) NOT NULL DEFAULT 0,
    cost_center_code VARCHAR(64),
    expense_category_code VARCHAR(64),
    suggested_supplier_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_prl_pr FOREIGN KEY (pr_id)
        REFERENCES public.pur_requisitions(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_prl_type CHECK (item_type IN ('STOCKABLE','SERVICE_OR_EXPENSE')),
    CONSTRAINT chk_pur_prl_qty CHECK (qty > 0 AND base_qty > 0 AND ordered_qty >= 0)
);

-- #14
CREATE TABLE IF NOT EXISTS public.pur_rfqs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rfq_code VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    quote_round INTEGER NOT NULL DEFAULT 1,
    quote_deadline DATE,
    delivery_terms VARCHAR(500),
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    award_justification VARCHAR(1000),
    requires_award_approval BOOLEAN NOT NULL DEFAULT FALSE,
    workflow_instance_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_rfq_code UNIQUE (tenant_id, rfq_code),
    CONSTRAINT chk_pur_rfq_status CHECK (status IN ('DRAFT','SENT','QUOTING','EVALUATING','PENDING_AWARD_APPROVAL','AWARDED','CANCELLED'))
);

-- #15
CREATE TABLE IF NOT EXISTS public.pur_rfq_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rfq_id UUID NOT NULL,
    line_no INTEGER NOT NULL,
    item_type VARCHAR(24) NOT NULL DEFAULT 'STOCKABLE',
    sku_id UUID,
    item_name VARCHAR(255) NOT NULL,
    base_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    qty NUMERIC(18,6) NOT NULL,
    source_pr_line_ids JSONB,
    awarded_supplier_id UUID,
    awarded_quotation_line_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_rfql_rfq FOREIGN KEY (rfq_id)
        REFERENCES public.pur_rfqs(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_rfql_type CHECK (item_type IN ('STOCKABLE','SERVICE_OR_EXPENSE')),
    CONSTRAINT chk_pur_rfql_qty CHECK (qty > 0)
);
CREATE INDEX IF NOT EXISTS idx_pur_rfql_rfq
    ON public.pur_rfq_lines (tenant_id, rfq_id);

-- #16
CREATE TABLE IF NOT EXISTS public.pur_rfq_suppliers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rfq_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    invite_email VARCHAR(255),
    invite_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    email_log_id UUID,
    sent_at TIMESTAMPTZ,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_rfqs_rfq FOREIGN KEY (rfq_id)
        REFERENCES public.pur_rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_rfqs_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_rfqs_unique UNIQUE (tenant_id, rfq_id, supplier_id),
    CONSTRAINT chk_pur_rfqs_status CHECK (invite_status IN ('PENDING','SENT','FAILED','QUOTED','DECLINED'))
);

-- #17
CREATE TABLE IF NOT EXISTS public.pur_supplier_quotations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rfq_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    quote_no VARCHAR(64),
    quote_round INTEGER NOT NULL DEFAULT 1,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    lead_time_days INTEGER NOT NULL DEFAULT 0,
    payment_term_code VARCHAR(64),
    shipping_fee NUMERIC(19,2) NOT NULL DEFAULT 0,
    valid_until DATE,
    total_landed_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'RECEIVED',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_sq_rfq FOREIGN KEY (rfq_id)
        REFERENCES public.pur_rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_sq_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_sq_rfq_sup_round UNIQUE (tenant_id, rfq_id, supplier_id, quote_round),
    CONSTRAINT chk_pur_sq_status CHECK (status IN ('RECEIVED','SELECTED','PARTIALLY_SELECTED','NOT_SELECTED'))
);

-- #18
CREATE TABLE IF NOT EXISTS public.pur_quotation_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    quotation_id UUID NOT NULL,
    rfq_line_id UUID NOT NULL,
    quoted_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    uom_factor NUMERIC(18,6) NOT NULL DEFAULT 1,
    quoted_unit_price NUMERIC(19,4) NOT NULL,
    base_unit_price NUMERIC(19,4) NOT NULL,
    discount_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    effective_landed_unit_price NUMERIC(19,4) NOT NULL,
    is_awarded BOOLEAN NOT NULL DEFAULT FALSE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_sql_q FOREIGN KEY (quotation_id)
        REFERENCES public.pur_supplier_quotations(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_sql_rfql FOREIGN KEY (rfq_line_id)
        REFERENCES public.pur_rfq_lines(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_sql_price CHECK (quoted_unit_price >= 0)
);

-- ---------------------------------------------------------------------
-- 4. Blanket Orders & Purchase Orders (7 tables)
-- ---------------------------------------------------------------------

-- #19
CREATE TABLE IF NOT EXISTS public.pur_blanket_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    blanket_code VARCHAR(40) NOT NULL,
    supplier_id UUID NOT NULL,
    cap_type VARCHAR(16) NOT NULL DEFAULT 'AMOUNT',
    max_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    used_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    valid_from DATE NOT NULL,
    valid_to DATE NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    threshold_85_notified BOOLEAN NOT NULL DEFAULT FALSE,
    workflow_instance_id UUID,
    note VARCHAR(1000),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_bpa_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_bpa_code UNIQUE (tenant_id, blanket_code),
    CONSTRAINT chk_pur_bpa_cap CHECK (cap_type IN ('AMOUNT','QUANTITY')),
    CONSTRAINT chk_pur_bpa_dates CHECK (valid_to >= valid_from),
    CONSTRAINT chk_pur_bpa_used CHECK (used_amount >= 0),
    CONSTRAINT chk_pur_bpa_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','ACTIVE','EXHAUSTED','EXPIRED','CLOSED'))
);

-- #20
CREATE TABLE IF NOT EXISTS public.pur_blanket_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    blanket_id UUID NOT NULL,
    line_no INTEGER NOT NULL,
    item_type VARCHAR(24) NOT NULL DEFAULT 'STOCKABLE',
    sku_id UUID,
    item_name VARCHAR(255) NOT NULL,
    uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    agreed_unit_price NUMERIC(19,4) NOT NULL,
    max_qty NUMERIC(18,6),
    used_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_bpal_bpa FOREIGN KEY (blanket_id)
        REFERENCES public.pur_blanket_orders(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_bpal_type CHECK (item_type IN ('STOCKABLE','SERVICE_OR_EXPENSE')),
    CONSTRAINT chk_pur_bpal_qty CHECK (used_qty >= 0 AND (max_qty IS NULL OR max_qty > 0))
);

-- #21
CREATE TABLE IF NOT EXISTS public.pur_purchase_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    po_code VARCHAR(40) NOT NULL,
    po_type VARCHAR(16) NOT NULL DEFAULT 'STANDARD',
    blanket_order_id UUID,
    source_rfq_id UUID,
    supplier_id UUID NOT NULL,
    branch_id UUID,
    department_id UUID,
    warehouse_id UUID,
    buyer_user_id UUID NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'VND',
    payment_term_code VARCHAR(64),
    prepayment_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    expected_date DATE,
    subtotal NUMERIC(19,2) NOT NULL DEFAULT 0,
    tax_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    grand_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    current_revision INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    incoming_sync_id UUID,
    workflow_instance_id UUID,
    last_sent_at TIMESTAMPTZ,
    note VARCHAR(1000),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_po_bpa FOREIGN KEY (blanket_order_id)
        REFERENCES public.pur_blanket_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_po_rfq FOREIGN KEY (source_rfq_id)
        REFERENCES public.pur_rfqs(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_po_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_po_code UNIQUE (tenant_id, po_code),
    CONSTRAINT chk_pur_po_type CHECK (po_type IN ('STANDARD','RELEASE')),
    CONSTRAINT chk_pur_po_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','CONFIRMED','PARTIALLY_RECEIVED','FULLY_RECEIVED','CLOSED_SHORT','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_pur_po_status_sup
    ON public.pur_purchase_orders (tenant_id, status, supplier_id, expected_date);

-- #22
CREATE TABLE IF NOT EXISTS public.pur_po_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    po_id UUID NOT NULL,
    line_no INTEGER NOT NULL,
    item_type VARCHAR(24) NOT NULL DEFAULT 'STOCKABLE',
    sku_id UUID,
    item_name VARCHAR(255) NOT NULL,
    uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    base_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    uom_factor NUMERIC(18,6) NOT NULL DEFAULT 1,
    ordered_qty NUMERIC(18,6) NOT NULL,
    received_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    accepted_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    qc_failed_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    billed_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    returned_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    unit_price NUMERIC(19,4) NOT NULL,
    discount_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    line_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    source_pr_line_ids JSONB,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_pol_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE CASCADE,
    CONSTRAINT chk_pur_pol_type CHECK (item_type IN ('STOCKABLE','SERVICE_OR_EXPENSE')),
    CONSTRAINT chk_pur_pol_qty CHECK (ordered_qty > 0 AND received_qty >= 0 AND accepted_qty >= 0 AND billed_qty >= 0 AND returned_qty >= 0)
);

-- #23
CREATE TABLE IF NOT EXISTS public.pur_po_delivery_schedules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    po_id UUID NOT NULL,
    po_line_id UUID NOT NULL,
    batch_no INTEGER NOT NULL,
    expected_date DATE NOT NULL,
    scheduled_qty NUMERIC(18,6) NOT NULL,
    received_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    note VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_pods_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_pods_pol FOREIGN KEY (po_line_id)
        REFERENCES public.pur_po_lines(id) ON DELETE CASCADE,
    CONSTRAINT uq_pur_pods_batch UNIQUE (tenant_id, po_line_id, batch_no),
    CONSTRAINT chk_pur_pods_qty CHECK (scheduled_qty > 0 AND received_qty >= 0)
);

-- #24
CREATE TABLE IF NOT EXISTS public.pur_po_pr_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    po_line_id UUID NOT NULL,
    pr_id UUID NOT NULL,
    pr_line_id UUID NOT NULL,
    department_id UUID,
    budget_id UUID,
    allocated_qty NUMERIC(18,6) NOT NULL,
    allocated_ratio_pct NUMERIC(5,2) NOT NULL DEFAULT 100,
    allocated_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_popr_pol FOREIGN KEY (po_line_id)
        REFERENCES public.pur_po_lines(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_popr_pr FOREIGN KEY (pr_id)
        REFERENCES public.pur_requisitions(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_popr_prl FOREIGN KEY (pr_line_id)
        REFERENCES public.pur_requisition_lines(id) ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS idx_pur_popr_pol_dept
    ON public.pur_po_pr_allocations (tenant_id, po_line_id, department_id);

-- #25 — append-only
CREATE TABLE IF NOT EXISTS public.pur_po_revisions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    po_id UUID NOT NULL,
    revision_no INTEGER NOT NULL,
    change_reason VARCHAR(500) NOT NULL,
    before_snapshot JSONB,
    after_snapshot JSONB NOT NULL,
    delta_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    requires_reapproval BOOLEAN NOT NULL DEFAULT FALSE,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    changed_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_porev_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_porev_no UNIQUE (tenant_id, po_id, revision_no)
);

-- ---------------------------------------------------------------------
-- 5. Service Entry Sheets (SES) & Landed Cost (4 tables)
-- ---------------------------------------------------------------------

-- #26
CREATE TABLE IF NOT EXISTS public.pur_service_entry_sheets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    ses_code VARCHAR(40) NOT NULL,
    po_id UUID NOT NULL,
    acceptance_date DATE NOT NULL,
    acceptor_user_id UUID NOT NULL,
    total_accepted_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    workflow_instance_id UUID,
    note VARCHAR(1000),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_ses_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_ses_code UNIQUE (tenant_id, ses_code),
    CONSTRAINT chk_pur_ses_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED'))
);

-- #27
CREATE TABLE IF NOT EXISTS public.pur_ses_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    ses_id UUID NOT NULL,
    po_line_id UUID NOT NULL,
    accepted_qty NUMERIC(18,6) NOT NULL,
    completion_pct NUMERIC(5,2) NOT NULL DEFAULT 100,
    unit_price NUMERIC(19,4) NOT NULL,
    line_amount NUMERIC(19,2) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_sesl_ses FOREIGN KEY (ses_id)
        REFERENCES public.pur_service_entry_sheets(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_sesl_pol FOREIGN KEY (po_line_id)
        REFERENCES public.pur_po_lines(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_sesl_qty CHECK (accepted_qty > 0)
);

-- #28
CREATE TABLE IF NOT EXISTS public.pur_landed_cost_vouchers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    lcv_code VARCHAR(40) NOT NULL,
    allocation_method VARCHAR(24) NOT NULL DEFAULT 'BY_VALUE',
    total_charge_amount NUMERIC(19,2) NOT NULL,
    charges_json JSONB,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    posted_at TIMESTAMPTZ,
    posted_by UUID,
    note VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_lcv_code UNIQUE (tenant_id, lcv_code),
    CONSTRAINT chk_pur_lcv_method CHECK (allocation_method IN ('BY_VALUE','BY_QUANTITY','BY_WEIGHT_VOLUME')),
    CONSTRAINT chk_pur_lcv_amount CHECK (total_charge_amount > 0),
    CONSTRAINT chk_pur_lcv_status CHECK (status IN ('DRAFT','POSTED','REVERSED'))
);

-- #29
CREATE TABLE IF NOT EXISTS public.pur_landed_cost_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    lcv_id UUID NOT NULL,
    gr_voucher_id UUID NOT NULL,
    gr_voucher_code VARCHAR(64),
    sku_id UUID,
    base_value NUMERIC(19,2) NOT NULL DEFAULT 0,
    allocated_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    stock_portion NUMERIC(19,2) NOT NULL DEFAULT 0,
    cogs_portion NUMERIC(19,2) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_lca_lcv FOREIGN KEY (lcv_id)
        REFERENCES public.pur_landed_cost_vouchers(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_pur_lca_lcv_gr
    ON public.pur_landed_cost_allocations (tenant_id, lcv_id, gr_voucher_id);

-- ---------------------------------------------------------------------
-- 6. Vendor Bills, Payments, AP Ledger, Returns & Debit Notes (8 tables)
-- ---------------------------------------------------------------------

-- #30
CREATE TABLE IF NOT EXISTS public.pur_vendor_bills (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    bill_code VARCHAR(40) NOT NULL,
    supplier_id UUID NOT NULL,
    po_id UUID,
    invoice_series VARCHAR(32) NOT NULL,
    invoice_number VARCHAR(64) NOT NULL,
    invoice_date DATE NOT NULL,
    due_date DATE NOT NULL,
    subtotal NUMERIC(19,2) NOT NULL DEFAULT 0,
    tax_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    grand_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    paid_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    match_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    override_reason VARCHAR(500),
    override_by_user_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_bill_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_bill_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_bill_code UNIQUE (tenant_id, bill_code),
    CONSTRAINT chk_pur_bill_match CHECK (match_status IN ('PENDING','MATCHED','BLOCKED_MISMATCH','OVERRIDE_APPROVED')),
    CONSTRAINT chk_pur_bill_status CHECK (status IN ('DRAFT','MATCHED','BLOCKED_MISMATCH','READY_FOR_PAYMENT','PARTIALLY_PAID','PAID','CANCELLED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_bill_supplier_invoice
    ON public.pur_vendor_bills (tenant_id, supplier_id, invoice_series, invoice_number)
    WHERE status <> 'CANCELLED';

-- #31
CREATE TABLE IF NOT EXISTS public.pur_vendor_bill_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    bill_id UUID NOT NULL,
    po_line_id UUID,
    sku_id UUID,
    item_name VARCHAR(255) NOT NULL,
    billed_uom_code VARCHAR(32) NOT NULL DEFAULT 'UNIT',
    uom_factor NUMERIC(18,6) NOT NULL DEFAULT 1,
    billed_qty NUMERIC(18,6) NOT NULL,
    base_billed_qty NUMERIC(18,6) NOT NULL,
    billed_unit_price NUMERIC(19,4) NOT NULL,
    base_unit_price NUMERIC(19,4) NOT NULL,
    po_unit_price_snapshot NUMERIC(19,4) NOT NULL DEFAULT 0,
    accepted_qty_snapshot NUMERIC(18,6) NOT NULL DEFAULT 0,
    qty_variance NUMERIC(18,6) NOT NULL DEFAULT 0,
    price_variance_pct NUMERIC(7,4) NOT NULL DEFAULT 0,
    line_match_result VARCHAR(24) NOT NULL DEFAULT 'MATCHED',
    tax_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    line_total NUMERIC(19,2) NOT NULL DEFAULT 0,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_vbl_bill FOREIGN KEY (bill_id)
        REFERENCES public.pur_vendor_bills(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_vbl_pol FOREIGN KEY (po_line_id)
        REFERENCES public.pur_po_lines(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_vbl_match CHECK (line_match_result IN ('MATCHED','QTY_EXCEEDED','PRICE_EXCEEDED','BOTH_EXCEEDED'))
);
CREATE INDEX IF NOT EXISTS idx_pur_vbl_bill
    ON public.pur_vendor_bill_lines (tenant_id, bill_id);

-- #32
CREATE TABLE IF NOT EXISTS public.pur_vendor_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    payment_code VARCHAR(40) NOT NULL,
    supplier_id UUID NOT NULL,
    payment_type VARCHAR(24) NOT NULL DEFAULT 'BILL_PAYMENT',
    bank_account_id UUID,
    payment_date DATE NOT NULL,
    method_code VARCHAR(32) NOT NULL DEFAULT 'BANK_TRANSFER',
    amount NUMERIC(19,2) NOT NULL,
    unallocated_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    reversed_payment_id UUID,
    reversal_reason VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'POSTED',
    note VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_pay_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_pay_bank FOREIGN KEY (bank_account_id)
        REFERENCES public.pur_supplier_bank_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_pay_code UNIQUE (tenant_id, payment_code),
    CONSTRAINT chk_pur_pay_type CHECK (payment_type IN ('BILL_PAYMENT','PREPAYMENT','REVERSAL')),
    CONSTRAINT chk_pur_pay_amount CHECK (amount > 0 AND unallocated_amount >= 0),
    CONSTRAINT chk_pur_pay_status CHECK (status IN ('POSTED','PENDING_REVERSAL','REVERSED'))
);

-- #33
CREATE TABLE IF NOT EXISTS public.pur_purchase_returns (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    return_code VARCHAR(40) NOT NULL,
    po_id UUID NOT NULL,
    gr_voucher_id UUID,
    supplier_id UUID NOT NULL,
    return_source_type VARCHAR(24) NOT NULL DEFAULT 'POST_RECEIPT',
    return_reason VARCHAR(500) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    inventory_voucher_id UUID,
    debit_note_id UUID,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    form_id UUID,
    form_version INTEGER,
    custom_fields_data JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_ret_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_ret_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_ret_code UNIQUE (tenant_id, return_code),
    CONSTRAINT chk_pur_ret_src CHECK (return_source_type IN ('QC_QUARANTINE','POST_RECEIPT')),
    CONSTRAINT chk_pur_ret_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','WAITING_WAREHOUSE','RETURNED','REJECTED','CANCELLED'))
);

-- #34
CREATE TABLE IF NOT EXISTS public.pur_purchase_return_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    return_id UUID NOT NULL,
    po_line_id UUID NOT NULL,
    sku_id UUID,
    return_qty NUMERIC(18,6) NOT NULL,
    unit_price_snapshot NUMERIC(19,4) NOT NULL,
    line_amount NUMERIC(19,2) NOT NULL,
    condition_code VARCHAR(32),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pur_retl_ret FOREIGN KEY (return_id)
        REFERENCES public.pur_purchase_returns(id) ON DELETE CASCADE,
    CONSTRAINT fk_pur_retl_pol FOREIGN KEY (po_line_id)
        REFERENCES public.pur_po_lines(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_retl_qty CHECK (return_qty > 0)
);

-- #35
CREATE TABLE IF NOT EXISTS public.pur_debit_notes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    debit_note_code VARCHAR(40) NOT NULL,
    supplier_id UUID NOT NULL,
    purchase_return_id UUID,
    bill_id UUID,
    amount NUMERIC(19,2) NOT NULL,
    applied_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'POSTED',
    reason VARCHAR(500),
    posted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_dn_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_dn_ret FOREIGN KEY (purchase_return_id)
        REFERENCES public.pur_purchase_returns(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_dn_bill FOREIGN KEY (bill_id)
        REFERENCES public.pur_vendor_bills(id) ON DELETE RESTRICT,
    CONSTRAINT uq_pur_dn_code UNIQUE (tenant_id, debit_note_code),
    CONSTRAINT chk_pur_dn_amount CHECK (amount > 0 AND applied_amount >= 0),
    CONSTRAINT chk_pur_dn_status CHECK (status IN ('DRAFT','POSTED','PARTIALLY_APPLIED','APPLIED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pur_dn_return
    ON public.pur_debit_notes (tenant_id, purchase_return_id)
    WHERE purchase_return_id IS NOT NULL;

-- #36
CREATE TABLE IF NOT EXISTS public.pur_payment_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    payment_id UUID NOT NULL,
    bill_id UUID,
    po_id UUID,
    debit_note_id UUID,
    allocated_amount NUMERIC(19,2) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_pa_pay FOREIGN KEY (payment_id)
        REFERENCES public.pur_vendor_payments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_pa_bill FOREIGN KEY (bill_id)
        REFERENCES public.pur_vendor_bills(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_pa_po FOREIGN KEY (po_id)
        REFERENCES public.pur_purchase_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_pa_dn FOREIGN KEY (debit_note_id)
        REFERENCES public.pur_debit_notes(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_pa_amount CHECK (allocated_amount > 0)
);

-- #37 — append-only
CREATE TABLE IF NOT EXISTS public.pur_ap_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    entry_type VARCHAR(24) NOT NULL,
    credit_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    debit_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    running_balance NUMERIC(19,2) NOT NULL DEFAULT 0,
    ref_doc_type VARCHAR(32),
    ref_doc_id UUID,
    ref_doc_code VARCHAR(64),
    due_date DATE,
    note VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_pur_ap_sup FOREIGN KEY (supplier_id)
        REFERENCES public.pur_suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_pur_ap_type CHECK (entry_type IN ('BILL_CREDIT','PAYMENT_DEBIT','PREPAYMENT_DEBIT','DEBIT_NOTE_DEBIT','OFFSET','REVERSAL','REFUND_RECEIPT'))
);
CREATE INDEX IF NOT EXISTS idx_pur_ap_sup_created
    ON public.pur_ap_ledger (tenant_id, supplier_id, created_at DESC);

-- ---------------------------------------------------------------------
-- 7. Tenant Policies & 4-Layer Audit Trail (4 tables)
-- ---------------------------------------------------------------------

-- #38
CREATE TABLE IF NOT EXISTS public.pur_tenant_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    strict_avl_required BOOLEAN NOT NULL DEFAULT FALSE,
    rfq_required_threshold NUMERIC(19,2) NOT NULL DEFAULT 20000000,
    min_rfq_suppliers INTEGER NOT NULL DEFAULT 2,
    default_over_budget_policy VARCHAR(24) NOT NULL DEFAULT 'WARN_ESCALATE',
    match_qty_tolerance_pct NUMERIC(5,2) NOT NULL DEFAULT 0,
    match_price_tolerance_pct NUMERIC(5,2) NOT NULL DEFAULT 2,
    match_price_tolerance_amt NUMERIC(19,2) NOT NULL DEFAULT 500000,
    po_change_reapprove_pct NUMERIC(5,2) NOT NULL DEFAULT 5,
    score_weight_otd NUMERIC(5,2) NOT NULL DEFAULT 40,
    score_weight_quality NUMERIC(5,2) NOT NULL DEFAULT 40,
    score_weight_match NUMERIC(5,2) NOT NULL DEFAULT 20,
    sod_enforced BOOLEAN NOT NULL DEFAULT TRUE,
    sod_relaxed_small_team BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_policy_tenant UNIQUE (tenant_id),
    CONSTRAINT chk_pur_policy_weights CHECK (score_weight_otd + score_weight_quality + score_weight_match = 100),
    CONSTRAINT chk_pur_policy_budget CHECK (default_over_budget_policy IN ('WARN_ESCALATE','STRICT_BLOCK'))
);

-- #39 — append-only
CREATE TABLE IF NOT EXISTS public.pur_approval_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(32) NOT NULL,
    entity_id UUID NOT NULL,
    step_no INTEGER NOT NULL DEFAULT 1,
    actor_user_id UUID NOT NULL,
    actor_role VARCHAR(64),
    decision VARCHAR(24) NOT NULL,
    comment VARCHAR(1000),
    device_channel VARCHAR(24) DEFAULT 'WEB',
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    decided_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_pur_apr_decision CHECK (decision IN ('SUBMIT','APPROVE','REJECT','REQUEST_CHANGES','DELEGATE','TIMEOUT_ESCALATE'))
);
CREATE INDEX IF NOT EXISTS idx_pur_apr_entity
    ON public.pur_approval_logs (tenant_id, entity_type, entity_id, decided_at);

-- #40 — append-only
CREATE TABLE IF NOT EXISTS public.pur_field_audit_diffs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(32) NOT NULL,
    entity_id UUID NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    old_value_json JSONB,
    new_value_json JSONB,
    reason VARCHAR(500),
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    changed_by UUID,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_pur_diff_entity
    ON public.pur_field_audit_diffs (tenant_id, entity_type, entity_id, changed_at DESC);

-- #41 — append-only
CREATE TABLE IF NOT EXISTS public.pur_document_lineage (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    from_doc_type VARCHAR(32) NOT NULL,
    from_doc_id UUID NOT NULL,
    from_doc_code VARCHAR(64),
    to_doc_type VARCHAR(32) NOT NULL,
    to_doc_id UUID NOT NULL,
    to_doc_code VARCHAR(64),
    relation_type VARCHAR(40) NOT NULL,
    is_demo_data BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_pur_lineage_edge UNIQUE (tenant_id, from_doc_type, from_doc_id, to_doc_type, to_doc_id, relation_type)
);

-- ---------------------------------------------------------------------
-- 8. Append-Only Trigger Function (blocks UPDATE / DELETE)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_pur_prevent_mutation()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    -- Allow demo data cleanup ONLY when session explicitly enables demo reset
    IF TG_OP = 'DELETE'
       AND COALESCE(current_setting('app.pur_demo_reset', true), '') = 'true'
       AND OLD.is_demo_data = TRUE THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'Purchasing append-only table % prohibits % operations', TG_TABLE_NAME, TG_OP;
END;
$$;

-- Narrow SECURITY DEFINER helper allowing demo-only cleanup of append-only
-- rows while keeping openerp_app strictly SELECT/INSERT-only on those tables.
CREATE OR REPLACE FUNCTION public.fn_pur_delete_demo_append_only(p_tenant uuid)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    v_tbl text;
    v_append text[] := ARRAY[
        'pur_approval_logs', 'pur_field_audit_diffs', 'pur_document_lineage',
        'pur_ap_ledger', 'pur_budget_ledger', 'pur_po_revisions'
    ];
BEGIN
    IF p_tenant IS NULL THEN
        RAISE EXCEPTION 'tenant_id is required for demo cleanup';
    END IF;
    PERFORM set_config('app.current_tenant_id', p_tenant::text, true);
    PERFORM set_config('app.tenant_id', p_tenant::text, true);
    PERFORM set_config('app.pur_demo_reset', 'true', true);
    FOREACH v_tbl IN ARRAY v_append LOOP
        EXECUTE format('DELETE FROM public.%I WHERE tenant_id = $1 AND is_demo_data = TRUE', v_tbl)
            USING p_tenant;
    END LOOP;
    PERFORM set_config('app.pur_demo_reset', 'false', true);
END;
$$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT EXECUTE ON FUNCTION public.fn_pur_delete_demo_append_only(uuid) TO openerp_app;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 9. RLS, Append-Only Triggers & Least-Privilege Grants
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_table text;
    v_tables text[] := ARRAY[
        'pur_suppliers', 'pur_supplier_kyc_documents', 'pur_supplier_bank_accounts',
        'pur_supplier_change_requests', 'pur_supplier_contacts', 'pur_avl_items',
        'pur_vendor_pricelists', 'pur_vendor_pricelist_tiers', 'pur_supplier_scorecards',
        'pur_department_budgets', 'pur_budget_ledger',
        'pur_requisitions', 'pur_requisition_lines', 'pur_rfqs', 'pur_rfq_lines',
        'pur_rfq_suppliers', 'pur_supplier_quotations', 'pur_quotation_lines',
        'pur_blanket_orders', 'pur_blanket_lines', 'pur_purchase_orders',
        'pur_po_lines', 'pur_po_delivery_schedules', 'pur_po_pr_allocations',
        'pur_po_revisions',
        'pur_service_entry_sheets', 'pur_ses_lines',
        'pur_landed_cost_vouchers', 'pur_landed_cost_allocations',
        'pur_vendor_bills', 'pur_vendor_bill_lines', 'pur_vendor_payments',
        'pur_purchase_returns', 'pur_purchase_return_lines', 'pur_debit_notes',
        'pur_payment_allocations', 'pur_ap_ledger',
        'pur_tenant_policies', 'pur_approval_logs', 'pur_field_audit_diffs',
        'pur_document_lineage'
    ];
    v_append_only text[] := ARRAY[
        'pur_budget_ledger', 'pur_po_revisions', 'pur_ap_ledger',
        'pur_approval_logs', 'pur_field_audit_diffs', 'pur_document_lineage'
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
            'CREATE TRIGGER %I BEFORE UPDATE OR DELETE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.fn_pur_prevent_mutation()',
            'trg_' || v_table || '_append_only', v_table
        );
    END LOOP;
END
$$;

-- ---------------------------------------------------------------------
-- 10. Fail-Fast Invariant Verification
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_count int;
    v_bad text;
BEGIN
    SELECT count(*) INTO v_count
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname LIKE 'pur\_%';
    IF v_count <> 41 THEN
        RAISE EXCEPTION 'Purchasing schema invariant failed: expected 41 pur_* tables, found %', v_count;
    END IF;

    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO v_bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relname LIKE 'pur\_%'
       AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity
            OR NOT EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid));
    IF v_bad IS NOT NULL THEN
        RAISE EXCEPTION 'Purchasing schema invariant failed: RLS incomplete for %', v_bad;
    END IF;
END
$$;
