-- =====================================================================
-- Sprint 14 / TASK-805 — CRM module schema (41 tables + append-only triggers)
-- DES-DB-S14-001 1.1 §2, §3, §5; ADR-S14-001 1.1; CONF-S14-001 3.0.
--
-- * Additive only: 41 tables with prefix crm_ in schema public; no commission
--   table/formula/ledger (total remains exactly 41 crm_* tables).
-- * Referral columns (Owner-confirmed 2026-12-22): 6 columns on crm_leads and
--   crm_accounts with shape checks, crm_accounts self-reference guard
--   (referrer_account_id <> id) and FK referrer_account_id -> crm_accounts.
--   crm_accounts is created before crm_leads so the FK is valid in order.
-- * 7 append-only tables: crm_receivable_ledger, crm_approval_history,
--   crm_field_diffs, crm_lineage_edges, crm_form_snapshots,
--   crm_ticket_sla_events, crm_processed_events (UPDATE/DELETE blocked by
--   trigger and by openerp_app grants).
-- * RLS ENABLE + FORCE + policy pol_<table>_tenant on all 41 tables
--   (tenant_id = public.op_current_tenant()).
-- * Grants for openerp_app: normal tables SELECT/INSERT/UPDATE/DELETE;
--   append-only tables SELECT/INSERT only (UPDATE/DELETE revoked).
-- * Fail-fast invariant checks at the end of this migration.
-- * Does not modify V12.0.0..V12.13.0; no runtime DDL.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. Configuration tables (8)
-- ---------------------------------------------------------------------

-- #1
CREATE TABLE IF NOT EXISTS public.crm_tenant_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    lead_layer_enabled BOOLEAN DEFAULT true,
    discount_approval_threshold_pct NUMERIC(5,2),
    discount_approval_threshold_amount NUMERIC(19,2),
    preorder_backorder_enabled BOOLEAN DEFAULT false,
    csat_enabled BOOLEAN DEFAULT true,
    credit_override_enabled BOOLEAN DEFAULT true,
    lead_sla_hours INT,
    sla_work_hours JSONB,
    workflow_definition_map JSONB,
    currency_code VARCHAR(3) DEFAULT 'VND',
    timezone VARCHAR(64),
    settings_version INT DEFAULT 0,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_tenant_settings_tenant UNIQUE (tenant_id),
    CONSTRAINT chk_crm_tenant_settings_version CHECK (settings_version >= 0),
    CONSTRAINT chk_crm_tenant_settings_lead_sla_hours CHECK (lead_sla_hours IS NULL OR lead_sla_hours > 0)
);

-- #2
CREATE TABLE IF NOT EXISTS public.crm_lead_assignment_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    team_id UUID,
    source_code VARCHAR(64),
    strategy VARCHAR(16),
    target_employee_ids UUID[] DEFAULT '{}',
    next_pointer INT DEFAULT 0,
    priority INT DEFAULT 100,
    sla_first_contact_hours INT,
    auto_reclaim BOOLEAN DEFAULT false,
    is_active BOOLEAN DEFAULT true,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_crm_lead_assignment_rules_strategy CHECK (strategy IN ('ROUND_ROBIN','TERRITORY')),
    CONSTRAINT chk_crm_lead_assignment_rules_sla CHECK (
        sla_first_contact_hours IS NULL OR sla_first_contact_hours > 0
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_lead_assignment_rules_active
    ON public.crm_lead_assignment_rules (tenant_id, is_active, priority);
CREATE INDEX IF NOT EXISTS idx_crm_lead_assignment_rules_branch
    ON public.crm_lead_assignment_rules (tenant_id, branch_id, source_code);

-- #3
CREATE TABLE IF NOT EXISTS public.crm_duplicate_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    field_code VARCHAR(32),
    mode VARCHAR(16),
    applies_to VARCHAR(16),
    is_active BOOLEAN DEFAULT true,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_duplicate_rules UNIQUE (tenant_id, field_code, applies_to),
    CONSTRAINT chk_crm_duplicate_rules_field CHECK (field_code IN ('TAX_CODE','PHONE','EMAIL')),
    CONSTRAINT chk_crm_duplicate_rules_mode CHECK (mode IN ('WARN','BLOCK')),
    CONSTRAINT chk_crm_duplicate_rules_applies_to CHECK (applies_to IN ('LEAD','ACCOUNT','BOTH'))
);

-- #4
CREATE TABLE IF NOT EXISTS public.crm_pipelines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    is_default BOOLEAN DEFAULT false,
    is_active BOOLEAN DEFAULT true,
    sort_order INT DEFAULT 0,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_pipelines_code UNIQUE (tenant_id, code)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_pipelines_default
    ON public.crm_pipelines (tenant_id) WHERE is_default;
CREATE INDEX IF NOT EXISTS idx_crm_pipelines_active
    ON public.crm_pipelines (tenant_id, is_active, sort_order);

-- #5
CREATE TABLE IF NOT EXISTS public.crm_pipeline_stages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    pipeline_id UUID NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    sort_order INT,
    win_probability NUMERIC(5,2),
    stage_type VARCHAR(16),
    guardrails JSONB,
    is_active BOOLEAN DEFAULT true,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_pipeline_stages_code UNIQUE (tenant_id, pipeline_id, code),
    CONSTRAINT fk_crm_pipeline_stages_pipeline FOREIGN KEY (pipeline_id)
        REFERENCES public.crm_pipelines(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_pipeline_stages_probability CHECK (win_probability BETWEEN 0 AND 100),
    CONSTRAINT chk_crm_pipeline_stages_type CHECK (stage_type IN ('OPEN','WON','LOST'))
);

CREATE INDEX IF NOT EXISTS idx_crm_pipeline_stages_order
    ON public.crm_pipeline_stages (tenant_id, pipeline_id, sort_order);

-- #6
CREATE TABLE IF NOT EXISTS public.crm_price_lists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    applies_to VARCHAR(16),
    customer_id UUID,
    tier VARCHAR(32),
    branch_id UUID,
    currency_code VARCHAR(3),
    valid_from DATE,
    valid_to DATE,
    priority INT DEFAULT 100,
    is_active BOOLEAN DEFAULT true,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_price_lists_code UNIQUE (tenant_id, code),
    CONSTRAINT chk_crm_price_lists_applies_to CHECK (applies_to IN ('CUSTOMER','TIER','BRANCH','STANDARD')),
    CONSTRAINT chk_crm_price_lists_valid_range CHECK (
        valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_price_lists_active
    ON public.crm_price_lists (tenant_id, is_active, valid_from, valid_to);
CREATE INDEX IF NOT EXISTS idx_crm_price_lists_customer
    ON public.crm_price_lists (tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_crm_price_lists_tier
    ON public.crm_price_lists (tenant_id, tier);

-- #7
CREATE TABLE IF NOT EXISTS public.crm_price_list_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    price_list_id UUID NOT NULL,
    sku_id UUID NOT NULL,
    uom_code VARCHAR(32),
    unit_price NUMERIC(19,4) NOT NULL,
    min_qty NUMERIC(18,6) DEFAULT 1,
    discount_pct NUMERIC(5,2) DEFAULT 0,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_price_list_items UNIQUE (tenant_id, price_list_id, sku_id, uom_code, min_qty),
    CONSTRAINT fk_crm_price_list_items_list FOREIGN KEY (price_list_id)
        REFERENCES public.crm_price_lists(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_price_list_items_unit_price CHECK (unit_price >= 0),
    CONSTRAINT chk_crm_price_list_items_min_qty CHECK (min_qty > 0),
    CONSTRAINT chk_crm_price_list_items_discount CHECK (discount_pct BETWEEN 0 AND 100)
);

CREATE INDEX IF NOT EXISTS idx_crm_price_list_items_list
    ON public.crm_price_list_items (tenant_id, price_list_id);
CREATE INDEX IF NOT EXISTS idx_crm_price_list_items_sku
    ON public.crm_price_list_items (tenant_id, sku_id);

-- #8
CREATE TABLE IF NOT EXISTS public.crm_sla_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    priority VARCHAR(16),
    first_response_hours NUMERIC(8,2),
    resolution_hours NUMERIC(8,2),
    work_hours JSONB,
    pause_on_waiting_customer BOOLEAN DEFAULT true,
    warning_pct INT DEFAULT 75,
    escalation_user_ids UUID[] DEFAULT '{}',
    is_active BOOLEAN DEFAULT true,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_sla_policies_code UNIQUE (tenant_id, code),
    CONSTRAINT chk_crm_sla_policies_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')),
    CONSTRAINT chk_crm_sla_policies_first_response CHECK (first_response_hours > 0),
    CONSTRAINT chk_crm_sla_policies_resolution CHECK (resolution_hours > 0),
    CONSTRAINT chk_crm_sla_policies_warning_pct CHECK (warning_pct BETWEEN 1 AND 99)
);

CREATE INDEX IF NOT EXISTS idx_crm_sla_policies_priority
    ON public.crm_sla_policies (tenant_id, priority, is_active);

-- ---------------------------------------------------------------------
-- 2. Customer, Lead, Opportunity & AR tables
--    crm_accounts (#10) is created before crm_leads (#9) so the Referral FK
--    crm_leads.referrer_account_id -> crm_accounts(id) is valid in order.
-- ---------------------------------------------------------------------

-- #10
CREATE TABLE IF NOT EXISTS public.crm_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    customer_type VARCHAR(8),
    parent_account_id UUID,
    tax_code VARCHAR(32),
    phone VARCHAR(32),
    email VARCHAR(255),
    tier VARCHAR(32),
    payment_term_code VARCHAR(64),
    credit_limit NUMERIC(19,2) DEFAULT 0,
    credit_limit_unlimited BOOLEAN DEFAULT false,
    credit_limit_pending NUMERIC(19,2),
    referrer_type VARCHAR(16) NOT NULL DEFAULT 'NONE',
    referrer_employee_id UUID,
    referrer_account_id UUID,
    referrer_name VARCHAR(255),
    referrer_phone VARCHAR(32),
    referrer_note VARCHAR(500),
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    price_list_id UUID,
    currency_code VARCHAR(3),
    status VARCHAR(16),
    blacklist_reason VARCHAR(500),
    merged_into_account_id UUID,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_accounts_code UNIQUE (tenant_id, account_code),
    CONSTRAINT chk_crm_accounts_customer_type CHECK (customer_type IN ('B2B','B2C')),
    CONSTRAINT chk_crm_accounts_status CHECK (status IN ('ACTIVE','INACTIVE','BLACKLISTED')),
    CONSTRAINT chk_crm_accounts_credit_limit CHECK (credit_limit >= 0),
    CONSTRAINT chk_crm_accounts_parent_not_self CHECK (parent_account_id <> id),
    CONSTRAINT chk_crm_accounts_referrer_type CHECK (
        referrer_type IN ('NONE','EMPLOYEE','CUSTOMER','OTHER')
    ),
    CONSTRAINT chk_crm_accounts_referrer_shape CHECK (
        (referrer_type = 'NONE' AND referrer_employee_id IS NULL AND referrer_account_id IS NULL
         AND referrer_name IS NULL AND referrer_phone IS NULL AND referrer_note IS NULL)
        OR (referrer_type = 'EMPLOYEE' AND referrer_employee_id IS NOT NULL
            AND referrer_account_id IS NULL)
        OR (referrer_type = 'CUSTOMER' AND referrer_account_id IS NOT NULL
            AND referrer_employee_id IS NULL)
        OR (referrer_type = 'OTHER' AND referrer_name IS NOT NULL
            AND referrer_employee_id IS NULL AND referrer_account_id IS NULL)
    ),
    CONSTRAINT chk_crm_accounts_referrer_not_self CHECK (
        referrer_type <> 'CUSTOMER' OR referrer_account_id <> id
    ),
    CONSTRAINT fk_crm_accounts_parent FOREIGN KEY (parent_account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_accounts_referrer_account FOREIGN KEY (referrer_account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_accounts_merged_into FOREIGN KEY (merged_into_account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_accounts_price_list FOREIGN KEY (price_list_id)
        REFERENCES public.crm_price_lists(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_crm_accounts_tax ON public.crm_accounts (tenant_id, tax_code);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_phone ON public.crm_accounts (tenant_id, phone);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_email ON public.crm_accounts (tenant_id, email);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_owner_status
    ON public.crm_accounts (tenant_id, owner_employee_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_branch_status
    ON public.crm_accounts (tenant_id, branch_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_parent
    ON public.crm_accounts (tenant_id, parent_account_id);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_referrer_type
    ON public.crm_accounts (tenant_id, referrer_type);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_referrer_employee_id
    ON public.crm_accounts (tenant_id, referrer_employee_id);
CREATE INDEX IF NOT EXISTS idx_crm_accounts_referrer_account_id
    ON public.crm_accounts (tenant_id, referrer_account_id);

-- #9
CREATE TABLE IF NOT EXISTS public.crm_leads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    lead_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    company_name VARCHAR(255),
    tax_code VARCHAR(32),
    phone VARCHAR(32),
    phone_normalized VARCHAR(32),
    email VARCHAR(255),
    email_normalized VARCHAR(255),
    source_code VARCHAR(64),
    industry_code VARCHAR(64),
    referrer_type VARCHAR(16) NOT NULL DEFAULT 'NONE',
    referrer_employee_id UUID,
    referrer_account_id UUID,
    referrer_name VARCHAR(255),
    referrer_phone VARCHAR(32),
    referrer_note VARCHAR(500),
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    status VARCHAR(24) NOT NULL DEFAULT 'NEW',
    first_contact_at TIMESTAMPTZ,
    sla_deadline_at TIMESTAMPTZ,
    reclaim_at TIMESTAMPTZ,
    lost_reason_code VARCHAR(64),
    converted_account_id UUID,
    converted_contact_id UUID,
    converted_opportunity_id UUID,
    converted_at TIMESTAMPTZ,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_lead_code UNIQUE (tenant_id, lead_code),
    CONSTRAINT chk_crm_lead_status CHECK (
        status IN ('NEW','CONTACTED','QUALIFIED','UNQUALIFIED','CONVERTED','RECLAIMED')
    ),
    CONSTRAINT chk_crm_lead_referrer_type CHECK (
        referrer_type IN ('NONE','EMPLOYEE','CUSTOMER','OTHER')
    ),
    CONSTRAINT chk_crm_lead_referrer_shape CHECK (
        (referrer_type = 'NONE' AND referrer_employee_id IS NULL AND referrer_account_id IS NULL
         AND referrer_name IS NULL AND referrer_phone IS NULL AND referrer_note IS NULL)
        OR (referrer_type = 'EMPLOYEE' AND referrer_employee_id IS NOT NULL
            AND referrer_account_id IS NULL)
        OR (referrer_type = 'CUSTOMER' AND referrer_account_id IS NOT NULL
            AND referrer_employee_id IS NULL)
        OR (referrer_type = 'OTHER' AND referrer_name IS NOT NULL
            AND referrer_employee_id IS NULL AND referrer_account_id IS NULL)
    ),
    CONSTRAINT fk_crm_lead_referrer_account FOREIGN KEY (referrer_account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_crm_leads_status_owner
    ON public.crm_leads (tenant_id, status, owner_employee_id);
CREATE INDEX IF NOT EXISTS idx_crm_leads_phone ON public.crm_leads (tenant_id, phone_normalized);
CREATE INDEX IF NOT EXISTS idx_crm_leads_email ON public.crm_leads (tenant_id, email_normalized);
CREATE INDEX IF NOT EXISTS idx_crm_leads_tax ON public.crm_leads (tenant_id, tax_code);
CREATE INDEX IF NOT EXISTS idx_crm_leads_sla ON public.crm_leads (tenant_id, sla_deadline_at);
CREATE INDEX IF NOT EXISTS idx_crm_leads_branch_created
    ON public.crm_leads (tenant_id, branch_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_leads_referrer_type
    ON public.crm_leads (tenant_id, referrer_type);
CREATE INDEX IF NOT EXISTS idx_crm_leads_referrer_employee_id
    ON public.crm_leads (tenant_id, referrer_employee_id);
CREATE INDEX IF NOT EXISTS idx_crm_leads_referrer_account_id
    ON public.crm_leads (tenant_id, referrer_account_id);

-- #11
CREATE TABLE IF NOT EXISTS public.crm_contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_id UUID NOT NULL,
    full_name VARCHAR(255),
    title VARCHAR(128),
    email VARCHAR(255),
    phone VARCHAR(32),
    role VARCHAR(32),
    is_primary BOOLEAN DEFAULT false,
    is_active BOOLEAN DEFAULT true,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_contacts_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_contacts_role CHECK (role IN ('DECISION_MAKER','ACCOUNTING','RECEIVER','OTHER'))
);

CREATE INDEX IF NOT EXISTS idx_crm_contacts_account ON public.crm_contacts (tenant_id, account_id);
CREATE INDEX IF NOT EXISTS idx_crm_contacts_email ON public.crm_contacts (tenant_id, email);
CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_contacts_primary
    ON public.crm_contacts (tenant_id, account_id) WHERE is_primary;

-- #12
CREATE TABLE IF NOT EXISTS public.crm_account_addresses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_id UUID NOT NULL,
    address_type VARCHAR(16),
    label VARCHAR(64),
    recipient_name VARCHAR(255),
    phone VARCHAR(32),
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    ward VARCHAR(128),
    district VARCHAR(128),
    province VARCHAR(128),
    country VARCHAR(64) DEFAULT 'VN',
    is_default BOOLEAN DEFAULT false,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_account_addresses_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_account_addresses_type CHECK (address_type IN ('BILLING','SHIPPING','OTHER'))
);

CREATE INDEX IF NOT EXISTS idx_crm_account_addresses_account
    ON public.crm_account_addresses (tenant_id, account_id, address_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_account_addresses_default
    ON public.crm_account_addresses (tenant_id, account_id, address_type) WHERE is_default;

-- #13
CREATE TABLE IF NOT EXISTS public.crm_opportunities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    opportunity_code VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    contact_id UUID,
    pipeline_id UUID NOT NULL,
    stage_id UUID NOT NULL,
    name VARCHAR(255),
    expected_amount NUMERIC(19,2) DEFAULT 0,
    currency_code VARCHAR(3),
    probability NUMERIC(5,2),
    weighted_amount NUMERIC(19,2),
    expected_close_date DATE,
    status VARCHAR(16),
    lost_reason_code VARCHAR(64),
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    source_lead_id UUID,
    stage_entered_at TIMESTAMPTZ,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_opportunities_code UNIQUE (tenant_id, opportunity_code),
    CONSTRAINT fk_crm_opportunities_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_opportunities_contact FOREIGN KEY (contact_id)
        REFERENCES public.crm_contacts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_opportunities_pipeline FOREIGN KEY (pipeline_id)
        REFERENCES public.crm_pipelines(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_opportunities_stage FOREIGN KEY (stage_id)
        REFERENCES public.crm_pipeline_stages(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_opportunities_status CHECK (status IN ('OPEN','WON','LOST')),
    CONSTRAINT chk_crm_opportunities_probability CHECK (probability BETWEEN 0 AND 100),
    CONSTRAINT chk_crm_opportunities_expected_amount CHECK (expected_amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_crm_opportunities_pipeline
    ON public.crm_opportunities (tenant_id, pipeline_id, stage_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_opportunities_account
    ON public.crm_opportunities (tenant_id, account_id);
CREATE INDEX IF NOT EXISTS idx_crm_opportunities_owner
    ON public.crm_opportunities (tenant_id, owner_employee_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_opportunities_close
    ON public.crm_opportunities (tenant_id, expected_close_date);
CREATE INDEX IF NOT EXISTS idx_crm_opportunities_branch
    ON public.crm_opportunities (tenant_id, branch_id, status);

-- #14
CREATE TABLE IF NOT EXISTS public.crm_credit_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_id UUID NOT NULL,
    credit_limit NUMERIC(19,2),
    credit_limit_unlimited BOOLEAN,
    open_receivable NUMERIC(19,2) DEFAULT 0,
    pending_exposure NUMERIC(19,2) DEFAULT 0,
    remaining_credit NUMERIC(19,2),
    currency_code VARCHAR(3),
    as_of TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_credit_snapshots_account UNIQUE (tenant_id, account_id),
    CONSTRAINT fk_crm_credit_snapshots_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_credit_snapshots_open CHECK (open_receivable >= 0),
    CONSTRAINT chk_crm_credit_snapshots_pending CHECK (pending_exposure >= 0),
    CONSTRAINT chk_crm_credit_snapshots_limit CHECK (credit_limit >= 0)
);

-- #15
CREATE TABLE IF NOT EXISTS public.crm_quotations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    quotation_no VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    opportunity_id UUID,
    contact_id UUID,
    price_list_id UUID,
    currency_code VARCHAR(3),
    status VARCHAR(28),
    current_version_id UUID,
    valid_until DATE,
    subtotal NUMERIC(19,2),
    discount_total NUMERIC(19,2),
    tax_total NUMERIC(19,2),
    grand_total NUMERIC(19,2),
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    source_type VARCHAR(16),
    source_ref_id UUID,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_quotations_no UNIQUE (tenant_id, quotation_no),
    CONSTRAINT fk_crm_quotations_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_quotations_opportunity FOREIGN KEY (opportunity_id)
        REFERENCES public.crm_opportunities(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_quotations_contact FOREIGN KEY (contact_id)
        REFERENCES public.crm_contacts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_quotations_price_list FOREIGN KEY (price_list_id)
        REFERENCES public.crm_price_lists(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_quotations_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','APPROVED','SENT','ACCEPTED','REJECTED',
                   'EXPIRED','SUPERSEDED','CANCELLED','CONVERTED')
    ),
    CONSTRAINT chk_crm_quotations_source_type CHECK (source_type IN ('LEAD','OPPORTUNITY','CUSTOMER')),
    CONSTRAINT chk_crm_quotations_totals CHECK (
        (subtotal IS NULL OR subtotal >= 0)
        AND (discount_total IS NULL OR discount_total >= 0)
        AND (tax_total IS NULL OR tax_total >= 0)
        AND (grand_total IS NULL OR grand_total >= 0)
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_quotations_status
    ON public.crm_quotations (tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_quotations_account
    ON public.crm_quotations (tenant_id, account_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_quotations_owner
    ON public.crm_quotations (tenant_id, owner_employee_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_quotations_branch_created
    ON public.crm_quotations (tenant_id, branch_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_quotations_valid_until
    ON public.crm_quotations (tenant_id, valid_until);

-- #16
CREATE TABLE IF NOT EXISTS public.crm_quotation_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    quotation_id UUID NOT NULL,
    version_no INT,
    status VARCHAR(24),
    subtotal NUMERIC(19,2),
    discount_total NUMERIC(19,2),
    tax_total NUMERIC(19,2),
    grand_total NUMERIC(19,2),
    currency_code VARCHAR(3),
    valid_until DATE,
    revision_reason VARCHAR(500),
    is_current BOOLEAN DEFAULT false,
    approved_at TIMESTAMPTZ,
    approved_by UUID,
    created_by UUID,
    created_at TIMESTAMPTZ DEFAULT now(),
    CONSTRAINT uq_crm_quotation_versions UNIQUE (tenant_id, quotation_id, version_no),
    CONSTRAINT fk_crm_quotation_versions_quotation FOREIGN KEY (quotation_id)
        REFERENCES public.crm_quotations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_quotation_versions_no CHECK (version_no >= 1),
    CONSTRAINT chk_crm_quotation_versions_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','APPROVED','SENT','ACCEPTED','REJECTED',
                   'EXPIRED','SUPERSEDED','CANCELLED','CONVERTED')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_quotation_versions_current
    ON public.crm_quotation_versions (tenant_id, quotation_id) WHERE is_current;
CREATE INDEX IF NOT EXISTS idx_crm_quotation_versions_quotation
    ON public.crm_quotation_versions (tenant_id, quotation_id);
CREATE INDEX IF NOT EXISTS idx_crm_quotation_versions_status
    ON public.crm_quotation_versions (tenant_id, status);

-- #17
CREATE TABLE IF NOT EXISTS public.crm_quotation_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    quotation_version_id UUID NOT NULL,
    line_no INT,
    sku_id UUID NOT NULL,
    sku_code VARCHAR(64),
    description VARCHAR(500),
    uom_code VARCHAR(32),
    qty NUMERIC(18,6),
    unit_price NUMERIC(19,4),
    discount_pct NUMERIC(5,2),
    discount_amount NUMERIC(19,2),
    tax_rate NUMERIC(5,2),
    line_subtotal NUMERIC(19,2),
    line_total NUMERIC(19,2),
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_quotation_lines UNIQUE (tenant_id, quotation_version_id, line_no),
    CONSTRAINT fk_crm_quotation_lines_version FOREIGN KEY (quotation_version_id)
        REFERENCES public.crm_quotation_versions(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_quotation_lines_qty CHECK (qty > 0),
    CONSTRAINT chk_crm_quotation_lines_unit_price CHECK (unit_price >= 0),
    CONSTRAINT chk_crm_quotation_lines_discount CHECK (discount_pct BETWEEN 0 AND 100),
    CONSTRAINT chk_crm_quotation_lines_tax CHECK (tax_rate BETWEEN 0 AND 100)
);

CREATE INDEX IF NOT EXISTS idx_crm_quotation_lines_version
    ON public.crm_quotation_lines (tenant_id, quotation_version_id);
CREATE INDEX IF NOT EXISTS idx_crm_quotation_lines_sku
    ON public.crm_quotation_lines (tenant_id, sku_id);

-- #20
CREATE TABLE IF NOT EXISTS public.crm_contracts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    contract_no VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    title VARCHAR(255),
    status VARCHAR(24),
    signed_date DATE,
    start_date DATE,
    end_date DATE,
    contract_value NUMERIC(19,2),
    currency_code VARCHAR(3),
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    renewal_notice_days INT DEFAULT 30,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_contracts_no UNIQUE (tenant_id, contract_no),
    CONSTRAINT fk_crm_contracts_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_contracts_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','ACTIVE','EXPIRING_SOON','EXPIRED','TERMINATED','REJECTED')
    ),
    CONSTRAINT chk_crm_contracts_dates CHECK (
        end_date IS NULL OR start_date IS NULL OR end_date >= start_date
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_contracts_account
    ON public.crm_contracts (tenant_id, account_id);
CREATE INDEX IF NOT EXISTS idx_crm_contracts_status_end
    ON public.crm_contracts (tenant_id, status, end_date);
CREATE INDEX IF NOT EXISTS idx_crm_contracts_branch
    ON public.crm_contracts (tenant_id, branch_id);

-- #18
CREATE TABLE IF NOT EXISTS public.crm_sales_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    order_no VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    opportunity_id UUID,
    quotation_id UUID,
    quotation_version_id UUID,
    contract_id UUID,
    price_list_id UUID,
    status VARCHAR(28),
    confirmation_mode VARCHAR(16),
    currency_code VARCHAR(3),
    subtotal NUMERIC(19,2),
    discount_total NUMERIC(19,2),
    tax_total NUMERIC(19,2),
    grand_total NUMERIC(19,2),
    delivered_amount NUMERIC(19,2) DEFAULT 0,
    owner_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    source_type VARCHAR(16),
    source_ref_id UUID,
    expected_delivery_date DATE,
    confirmed_at TIMESTAMPTZ,
    confirmed_by UUID,
    cancelled_at TIMESTAMPTZ,
    cancelled_by UUID,
    close_remaining_reason VARCHAR(500),
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_sales_orders_no UNIQUE (tenant_id, order_no),
    CONSTRAINT fk_crm_sales_orders_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_orders_opportunity FOREIGN KEY (opportunity_id)
        REFERENCES public.crm_opportunities(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_orders_quotation FOREIGN KEY (quotation_id)
        REFERENCES public.crm_quotations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_orders_quotation_version FOREIGN KEY (quotation_version_id)
        REFERENCES public.crm_quotation_versions(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_orders_contract FOREIGN KEY (contract_id)
        REFERENCES public.crm_contracts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_orders_price_list FOREIGN KEY (price_list_id)
        REFERENCES public.crm_price_lists(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_sales_orders_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','APPROVED','CONFIRMED','CONFIRMED_BACKORDER',
                   'PARTIAL_DELIVERED','DELIVERED','CANCELLED','CLOSED_REMAINING','CLOSED')
    ),
    CONSTRAINT chk_crm_sales_orders_confirmation_mode CHECK (
        confirmation_mode IN ('STOCK_RESERVED','BACKORDER')
    ),
    CONSTRAINT chk_crm_sales_orders_source_type CHECK (
        source_type IN ('QUOTATION','OPPORTUNITY','CUSTOMER')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_sales_orders_account
    ON public.crm_sales_orders (tenant_id, account_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_sales_orders_status_created
    ON public.crm_sales_orders (tenant_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_sales_orders_branch_created
    ON public.crm_sales_orders (tenant_id, branch_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_sales_orders_owner
    ON public.crm_sales_orders (tenant_id, owner_employee_id, status);

-- #19
CREATE TABLE IF NOT EXISTS public.crm_sales_order_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    order_id UUID NOT NULL,
    line_no INT,
    sku_id UUID NOT NULL,
    sku_code VARCHAR(64),
    description VARCHAR(500),
    uom_code VARCHAR(32),
    qty NUMERIC(18,6),
    delivered_qty NUMERIC(18,6) DEFAULT 0,
    closed_remaining_qty NUMERIC(18,6) DEFAULT 0,
    reserved_qty NUMERIC(18,6) DEFAULT 0,
    stock_reservation_ids JSONB,
    unit_price NUMERIC(19,4),
    discount_pct NUMERIC(5,2),
    discount_amount NUMERIC(19,2),
    tax_rate NUMERIC(5,2),
    line_subtotal NUMERIC(19,2),
    line_total NUMERIC(19,2),
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_sales_order_lines UNIQUE (tenant_id, order_id, line_no),
    CONSTRAINT fk_crm_sales_order_lines_order FOREIGN KEY (order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_sales_order_lines_qty CHECK (qty > 0),
    CONSTRAINT chk_crm_sales_order_lines_delivered CHECK (delivered_qty >= 0),
    CONSTRAINT chk_crm_sales_order_lines_closed CHECK (closed_remaining_qty >= 0),
    CONSTRAINT chk_crm_sales_order_lines_total CHECK (delivered_qty + closed_remaining_qty <= qty)
);

CREATE INDEX IF NOT EXISTS idx_crm_sales_order_lines_order
    ON public.crm_sales_order_lines (tenant_id, order_id);
CREATE INDEX IF NOT EXISTS idx_crm_sales_order_lines_sku
    ON public.crm_sales_order_lines (tenant_id, sku_id);

-- #21
CREATE TABLE IF NOT EXISTS public.crm_contract_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    contract_id UUID NOT NULL,
    sales_order_id UUID NOT NULL,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_contract_orders UNIQUE (tenant_id, contract_id, sales_order_id),
    CONSTRAINT fk_crm_contract_orders_contract FOREIGN KEY (contract_id)
        REFERENCES public.crm_contracts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_contract_orders_order FOREIGN KEY (sales_order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_crm_contract_orders_order
    ON public.crm_contract_orders (tenant_id, sales_order_id);

-- #22
CREATE TABLE IF NOT EXISTS public.crm_payment_milestones (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    contract_id UUID,
    sales_order_id UUID,
    milestone_no INT,
    name VARCHAR(200),
    due_date DATE,
    amount NUMERIC(19,2),
    paid_amount NUMERIC(19,2) DEFAULT 0,
    status VARCHAR(16),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_payment_milestones_contract FOREIGN KEY (contract_id)
        REFERENCES public.crm_contracts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_payment_milestones_order FOREIGN KEY (sales_order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_payment_milestones_parent CHECK (
        contract_id IS NOT NULL OR sales_order_id IS NOT NULL
    ),
    CONSTRAINT chk_crm_payment_milestones_amount CHECK (amount > 0),
    CONSTRAINT chk_crm_payment_milestones_paid CHECK (paid_amount >= 0),
    CONSTRAINT chk_crm_payment_milestones_status CHECK (
        status IN ('PLANNED','DUE','PARTIALLY_PAID','PAID','OVERDUE','CANCELLED')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_payment_milestones_contract
    ON public.crm_payment_milestones (tenant_id, contract_id, milestone_no)
    WHERE contract_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_payment_milestones_order
    ON public.crm_payment_milestones (tenant_id, sales_order_id, milestone_no)
    WHERE sales_order_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_payment_milestones_due
    ON public.crm_payment_milestones (tenant_id, due_date, status);
CREATE INDEX IF NOT EXISTS idx_crm_payment_milestones_contract
    ON public.crm_payment_milestones (tenant_id, contract_id);
CREATE INDEX IF NOT EXISTS idx_crm_payment_milestones_order
    ON public.crm_payment_milestones (tenant_id, sales_order_id);

-- #23
CREATE TABLE IF NOT EXISTS public.crm_payment_receipts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    receipt_no VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    receipt_date DATE,
    amount NUMERIC(19,2),
    currency_code VARCHAR(3),
    payment_method VARCHAR(24),
    bank_reference VARCHAR(128),
    status VARCHAR(24),
    note VARCHAR(500),
    idempotency_key VARCHAR(160),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    posted_by UUID,
    posted_at TIMESTAMPTZ,
    reversed_by UUID,
    reversed_at TIMESTAMPTZ,
    reversal_receipt_id UUID,
    CONSTRAINT uq_crm_payment_receipts_no UNIQUE (tenant_id, receipt_no),
    CONSTRAINT fk_crm_payment_receipts_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_payment_receipts_reversal FOREIGN KEY (reversal_receipt_id)
        REFERENCES public.crm_payment_receipts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_payment_receipts_amount CHECK (amount > 0),
    CONSTRAINT chk_crm_payment_receipts_method CHECK (
        payment_method IN ('CASH','BANK_TRANSFER','OTHER')
    ),
    CONSTRAINT chk_crm_payment_receipts_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','POSTED','REVERSAL_PENDING','REVERSED','CANCELLED')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_payment_receipts_idem
    ON public.crm_payment_receipts (tenant_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_payment_receipts_account_date
    ON public.crm_payment_receipts (tenant_id, account_id, receipt_date DESC);
CREATE INDEX IF NOT EXISTS idx_crm_payment_receipts_status
    ON public.crm_payment_receipts (tenant_id, status);

-- #24
CREATE TABLE IF NOT EXISTS public.crm_payment_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    receipt_id UUID NOT NULL,
    account_id UUID NOT NULL,
    order_id UUID,
    milestone_id UUID,
    amount NUMERIC(19,2),
    allocation_type VARCHAR(16),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_payment_allocations_receipt FOREIGN KEY (receipt_id)
        REFERENCES public.crm_payment_receipts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_payment_allocations_order FOREIGN KEY (order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_payment_allocations_milestone FOREIGN KEY (milestone_id)
        REFERENCES public.crm_payment_milestones(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_payment_allocations_amount CHECK (amount > 0),
    CONSTRAINT chk_crm_payment_allocations_type CHECK (
        allocation_type IN ('ORDER','MILESTONE','ON_ACCOUNT')
    ),
    CONSTRAINT chk_crm_payment_allocations_target CHECK (
        order_id IS NOT NULL OR milestone_id IS NOT NULL OR allocation_type = 'ON_ACCOUNT'
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_payment_allocations_receipt
    ON public.crm_payment_allocations (tenant_id, receipt_id);
CREATE INDEX IF NOT EXISTS idx_crm_payment_allocations_order
    ON public.crm_payment_allocations (tenant_id, order_id);
CREATE INDEX IF NOT EXISTS idx_crm_payment_allocations_milestone
    ON public.crm_payment_allocations (tenant_id, milestone_id);

-- #26 (created before crm_receivable_ledger for the rma_id FK)
CREATE TABLE IF NOT EXISTS public.crm_sales_returns (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rma_no VARCHAR(40) NOT NULL,
    order_id UUID NOT NULL,
    account_id UUID NOT NULL,
    status VARCHAR(32),
    method VARCHAR(16),
    reason_code VARCHAR(64),
    reason_note VARCHAR(500),
    requested_by UUID,
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    inventory_voucher_id UUID,
    inventory_voucher_no VARCHAR(40),
    stock_received_at TIMESTAMPTZ,
    restocking_fee NUMERIC(19,2) DEFAULT 0,
    accepted_return_amount NUMERIC(19,2),
    currency_code VARCHAR(3),
    exchange_order_id UUID,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    idempotency_key VARCHAR(160),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_sales_returns_no UNIQUE (tenant_id, rma_no),
    CONSTRAINT fk_crm_sales_returns_order FOREIGN KEY (order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_returns_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_returns_exchange_order FOREIGN KEY (exchange_order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_sales_returns_status CHECK (
        status IN ('DRAFT','PENDING_APPROVAL','REJECTED','APPROVED_WAIT_INVENTORY',
                   'STOCK_RECEIVED','COMPLETED','CANCELLED')
    ),
    CONSTRAINT chk_crm_sales_returns_method CHECK (method IN ('CREDIT_NOTE','REFUND','EXCHANGE')),
    CONSTRAINT chk_crm_sales_returns_fee CHECK (restocking_fee >= 0),
    CONSTRAINT chk_crm_sales_returns_accepted CHECK (accepted_return_amount >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_sales_returns_idem
    ON public.crm_sales_returns (tenant_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_sales_returns_order
    ON public.crm_sales_returns (tenant_id, order_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_sales_returns_account
    ON public.crm_sales_returns (tenant_id, account_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_sales_returns_status_created
    ON public.crm_sales_returns (tenant_id, status, created_at DESC);

-- #27
CREATE TABLE IF NOT EXISTS public.crm_sales_return_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rma_id UUID NOT NULL,
    order_line_id UUID NOT NULL,
    line_no INT,
    sku_id UUID NOT NULL,
    uom_code VARCHAR(32),
    qty NUMERIC(18,6),
    unit_price NUMERIC(19,4),
    accepted_amount NUMERIC(19,2),
    restocking_fee NUMERIC(19,2) DEFAULT 0,
    lot_id UUID,
    serial_nos JSONB,
    condition VARCHAR(16),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_sales_return_lines UNIQUE (tenant_id, rma_id, line_no),
    CONSTRAINT fk_crm_sales_return_lines_rma FOREIGN KEY (rma_id)
        REFERENCES public.crm_sales_returns(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_sales_return_lines_order_line FOREIGN KEY (order_line_id)
        REFERENCES public.crm_sales_order_lines(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_sales_return_lines_qty CHECK (qty > 0),
    CONSTRAINT chk_crm_sales_return_lines_condition CHECK (condition IN ('GOOD','QUARANTINE'))
);

CREATE INDEX IF NOT EXISTS idx_crm_sales_return_lines_rma
    ON public.crm_sales_return_lines (tenant_id, rma_id);
CREATE INDEX IF NOT EXISTS idx_crm_sales_return_lines_order_line
    ON public.crm_sales_return_lines (tenant_id, order_line_id);

-- #25 — append-only
CREATE TABLE IF NOT EXISTS public.crm_receivable_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    account_id UUID NOT NULL,
    order_id UUID,
    rma_id UUID,
    receipt_id UUID,
    entry_type VARCHAR(24),
    entry_date DATE,
    due_date DATE,
    debit_amount NUMERIC(19,2) DEFAULT 0,
    credit_amount NUMERIC(19,2) DEFAULT 0,
    currency_code VARCHAR(3),
    source_type VARCHAR(24),
    source_id UUID,
    source_line_id UUID,
    description VARCHAR(500),
    reverses_entry_id UUID,
    idempotency_key VARCHAR(160),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_receivable_ledger_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_receivable_ledger_order FOREIGN KEY (order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_receivable_ledger_rma FOREIGN KEY (rma_id)
        REFERENCES public.crm_sales_returns(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_receivable_ledger_receipt FOREIGN KEY (receipt_id)
        REFERENCES public.crm_payment_receipts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_receivable_ledger_reverses FOREIGN KEY (reverses_entry_id)
        REFERENCES public.crm_receivable_ledger(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_receivable_ledger_debit CHECK (debit_amount >= 0),
    CONSTRAINT chk_crm_receivable_ledger_credit CHECK (credit_amount >= 0),
    CONSTRAINT chk_crm_receivable_ledger_one_side CHECK (
        (debit_amount > 0) <> (credit_amount > 0)
    ),
    CONSTRAINT chk_crm_receivable_ledger_entry_type CHECK (
        entry_type IN ('ORDER_DELIVERED','RETURN_CREDIT','PAYMENT','REVERSAL','ADJUSTMENT','OPENING')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_receivable_ledger_idem
    ON public.crm_receivable_ledger (tenant_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_receivable_ledger_account_date
    ON public.crm_receivable_ledger (tenant_id, account_id, entry_date);
CREATE INDEX IF NOT EXISTS idx_crm_receivable_ledger_account_due
    ON public.crm_receivable_ledger (tenant_id, account_id, due_date);
CREATE INDEX IF NOT EXISTS idx_crm_receivable_ledger_order
    ON public.crm_receivable_ledger (tenant_id, order_id);
CREATE INDEX IF NOT EXISTS idx_crm_receivable_ledger_type
    ON public.crm_receivable_ledger (tenant_id, entry_type);

-- #28
CREATE TABLE IF NOT EXISTS public.crm_return_settlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    rma_id UUID NOT NULL,
    method VARCHAR(16),
    ledger_entry_id UUID,
    refund_receipt_id UUID,
    exchange_order_id UUID,
    amount NUMERIC(19,2),
    status VARCHAR(16),
    idempotency_key VARCHAR(160),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_return_settlements_rma UNIQUE (tenant_id, rma_id),
    CONSTRAINT fk_crm_return_settlements_rma FOREIGN KEY (rma_id)
        REFERENCES public.crm_sales_returns(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_return_settlements_ledger FOREIGN KEY (ledger_entry_id)
        REFERENCES public.crm_receivable_ledger(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_return_settlements_receipt FOREIGN KEY (refund_receipt_id)
        REFERENCES public.crm_payment_receipts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_return_settlements_exchange_order FOREIGN KEY (exchange_order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_return_settlements_method CHECK (method IN ('CREDIT_NOTE','REFUND','EXCHANGE')),
    CONSTRAINT chk_crm_return_settlements_amount CHECK (amount >= 0),
    CONSTRAINT chk_crm_return_settlements_status CHECK (status IN ('POSTED','REVERSED'))
);

CREATE INDEX IF NOT EXISTS idx_crm_return_settlements_ledger
    ON public.crm_return_settlements (tenant_id, ledger_entry_id);

-- #29
CREATE TABLE IF NOT EXISTS public.crm_support_tickets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    ticket_code VARCHAR(40) NOT NULL,
    account_id UUID NOT NULL,
    order_id UUID,
    contact_id UUID,
    serial_no VARCHAR(128),
    subject VARCHAR(255),
    description TEXT,
    priority VARCHAR(16),
    category_code VARCHAR(64),
    status VARCHAR(24),
    assignee_employee_id UUID,
    branch_id UUID,
    team_id UUID,
    sla_policy_id UUID,
    first_response_due_at TIMESTAMPTZ,
    resolution_due_at TIMESTAMPTZ,
    first_responded_at TIMESTAMPTZ,
    paused_at TIMESTAMPTZ,
    paused_total_seconds BIGINT DEFAULT 0,
    sla_state VARCHAR(24),
    closed_at TIMESTAMPTZ,
    closed_by UUID,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    archived_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_support_tickets_code UNIQUE (tenant_id, ticket_code),
    CONSTRAINT fk_crm_support_tickets_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_support_tickets_order FOREIGN KEY (order_id)
        REFERENCES public.crm_sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_support_tickets_contact FOREIGN KEY (contact_id)
        REFERENCES public.crm_contacts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_support_tickets_sla_policy FOREIGN KEY (sla_policy_id)
        REFERENCES public.crm_sla_policies(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_support_tickets_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')),
    CONSTRAINT chk_crm_support_tickets_status CHECK (
        status IN ('NEW','OPEN','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED','CANCELLED')
    ),
    CONSTRAINT chk_crm_support_tickets_sla_state CHECK (
        sla_state IN ('ON_TRACK','WARNING','BREACHED','PAUSED','CLOSED')
    ),
    CONSTRAINT chk_crm_support_tickets_paused CHECK (paused_total_seconds >= 0)
);

CREATE INDEX IF NOT EXISTS idx_crm_support_tickets_status_priority
    ON public.crm_support_tickets (tenant_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_crm_support_tickets_assignee
    ON public.crm_support_tickets (tenant_id, assignee_employee_id, status);
CREATE INDEX IF NOT EXISTS idx_crm_support_tickets_account
    ON public.crm_support_tickets (tenant_id, account_id);
CREATE INDEX IF NOT EXISTS idx_crm_support_tickets_sla
    ON public.crm_support_tickets (tenant_id, sla_state, resolution_due_at);

-- #30 — append-only
CREATE TABLE IF NOT EXISTS public.crm_ticket_sla_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    ticket_id UUID NOT NULL,
    event_type VARCHAR(24),
    occurred_at TIMESTAMPTZ NOT NULL,
    actor_id UUID,
    detail JSONB,
    created_at TIMESTAMPTZ DEFAULT now(),
    CONSTRAINT fk_crm_ticket_sla_events_ticket FOREIGN KEY (ticket_id)
        REFERENCES public.crm_support_tickets(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_ticket_sla_events_type CHECK (
        event_type IN ('FIRST_RESPONSE_DUE_SET','RESPONSE_LOG','PAUSE','RESUME','WARNING_75',
                       'BREACH_100','ESCALATE','CLOSE','REOPEN')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_ticket_sla_events_ticket
    ON public.crm_ticket_sla_events (tenant_id, ticket_id, occurred_at);

-- #31
CREATE TABLE IF NOT EXISTS public.crm_csat_responses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    ticket_id UUID NOT NULL,
    account_id UUID NOT NULL,
    contact_id UUID,
    score INT,
    status VARCHAR(16),
    comment VARCHAR(1000),
    channel VARCHAR(16),
    sent_at TIMESTAMPTZ,
    responded_at TIMESTAMPTZ,
    form_id UUID,
    form_version VARCHAR(32),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_crm_csat_responses_ticket FOREIGN KEY (ticket_id)
        REFERENCES public.crm_support_tickets(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_csat_responses_account FOREIGN KEY (account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT fk_crm_csat_responses_contact FOREIGN KEY (contact_id)
        REFERENCES public.crm_contacts(id) ON DELETE RESTRICT,
    CONSTRAINT chk_crm_csat_responses_score CHECK (score IS NULL OR score BETWEEN 1 AND 5),
    CONSTRAINT chk_crm_csat_responses_status CHECK (
        status IN ('PENDING','SENT','RESPONDED','EXPIRED','CANCELLED')
    ),
    CONSTRAINT chk_crm_csat_responses_channel CHECK (
        channel IN ('IN_APP','EMAIL','PUBLIC_FORM','PHONE')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_csat_responses_ticket
    ON public.crm_csat_responses (tenant_id, ticket_id);
CREATE INDEX IF NOT EXISTS idx_crm_csat_responses_account
    ON public.crm_csat_responses (tenant_id, account_id, status);

-- #32
CREATE TABLE IF NOT EXISTS public.crm_activities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    activity_type VARCHAR(24),
    subject VARCHAR(255),
    content TEXT,
    happened_at TIMESTAMPTZ NOT NULL,
    owner_employee_id UUID,
    branch_id UUID,
    location JSONB,
    source_event_id UUID,
    metadata JSONB,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_crm_activities_entity_type CHECK (
        entity_type IN ('LEAD','ACCOUNT','CONTACT','OPPORTUNITY','QUOTATION','SALES_ORDER',
                        'CONTRACT','RMA','TICKET')
    ),
    CONSTRAINT chk_crm_activities_type CHECK (
        activity_type IN ('CALL','MEETING','EMAIL','NOTE','CHECK_IN','STATUS_CHANGE',
                          'SYSTEM','DIRECT_SALES')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_activities_entity
    ON public.crm_activities (tenant_id, entity_type, entity_id, happened_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_activities_owner
    ON public.crm_activities (tenant_id, owner_employee_id, happened_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_activities_type
    ON public.crm_activities (tenant_id, activity_type, happened_at);

-- #33
CREATE TABLE IF NOT EXISTS public.crm_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    title VARCHAR(255),
    description TEXT,
    due_at TIMESTAMPTZ,
    assignee_employee_id UUID,
    status VARCHAR(16),
    priority VARCHAR(16),
    completed_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_crm_tasks_status CHECK (status IN ('OPEN','IN_PROGRESS','DONE','CANCELLED')),
    CONSTRAINT chk_crm_tasks_priority CHECK (priority IN ('LOW','MEDIUM','HIGH'))
);

CREATE INDEX IF NOT EXISTS idx_crm_tasks_assignee
    ON public.crm_tasks (tenant_id, assignee_employee_id, status, due_at);
CREATE INDEX IF NOT EXISTS idx_crm_tasks_entity
    ON public.crm_tasks (tenant_id, entity_type, entity_id);

-- ---------------------------------------------------------------------
-- 3. Audit & integration tables (8)
-- ---------------------------------------------------------------------

-- #34 — append-only
CREATE TABLE IF NOT EXISTS public.crm_approval_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    workflow_instance_id UUID,
    step_no INT,
    decision VARCHAR(24),
    actor_id UUID,
    actor_role VARCHAR(64),
    comment VARCHAR(1000),
    decided_at TIMESTAMPTZ NOT NULL,
    source_event_id UUID,
    created_at TIMESTAMPTZ DEFAULT now(),
    CONSTRAINT chk_crm_approval_history_decision CHECK (
        decision IN ('SUBMIT','APPROVE','REJECT','REQUEST_CHANGES','DELEGATE','ESCALATE')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_approval_history_entity
    ON public.crm_approval_history (tenant_id, entity_type, entity_id, decided_at);
CREATE INDEX IF NOT EXISTS idx_crm_approval_history_workflow
    ON public.crm_approval_history (tenant_id, workflow_instance_id);

-- #35 — append-only
CREATE TABLE IF NOT EXISTS public.crm_field_diffs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    field_name VARCHAR(128),
    old_value JSONB,
    new_value JSONB,
    reason VARCHAR(500),
    changed_by UUID,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    workflow_instance_id UUID,
    source_event_id UUID
);

CREATE INDEX IF NOT EXISTS idx_crm_field_diffs_entity
    ON public.crm_field_diffs (tenant_id, entity_type, entity_id, changed_at DESC);
CREATE INDEX IF NOT EXISTS idx_crm_field_diffs_field
    ON public.crm_field_diffs (tenant_id, field_name);

-- #36 — append-only
CREATE TABLE IF NOT EXISTS public.crm_lineage_edges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    from_type VARCHAR(24),
    from_id UUID,
    to_type VARCHAR(24),
    to_id UUID,
    relation VARCHAR(32),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    CONSTRAINT uq_crm_lineage_edges UNIQUE (tenant_id, from_type, from_id, to_type, to_id, relation),
    CONSTRAINT chk_crm_lineage_edges_relation CHECK (
        relation IN ('CONVERTED_TO','REVISED_FROM','QUOTED_TO','ORDERED_FROM','RESERVED_BY',
                     'DELIVERED_BY','INVOICED_BY','PAID_BY','RETURNED_BY','SETTLED_BY',
                     'DOCUMENTED_BY','TICKET_FOR','CSAT_FOR')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_lineage_edges_from
    ON public.crm_lineage_edges (tenant_id, from_type, from_id);
CREATE INDEX IF NOT EXISTS idx_crm_lineage_edges_to
    ON public.crm_lineage_edges (tenant_id, to_type, to_id);

-- #37 — append-only
CREATE TABLE IF NOT EXISTS public.crm_form_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    form_id UUID,
    form_version VARCHAR(32),
    schema_json JSONB,
    custom_fields_data JSONB,
    system_locked_hash VARCHAR(64),
    captured_at TIMESTAMPTZ DEFAULT now(),
    created_by UUID,
    CONSTRAINT uq_crm_form_snapshots UNIQUE (tenant_id, entity_type, entity_id, form_id, form_version)
);

CREATE INDEX IF NOT EXISTS idx_crm_form_snapshots_entity
    ON public.crm_form_snapshots (tenant_id, entity_type, entity_id, captured_at DESC);

-- #38
CREATE TABLE IF NOT EXISTS public.crm_workflow_links (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    trigger_code VARCHAR(64),
    definition_key VARCHAR(128),
    workflow_instance_id UUID NOT NULL,
    status VARCHAR(24),
    requested_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT now(),
    CONSTRAINT uq_crm_workflow_links_instance UNIQUE (tenant_id, workflow_instance_id),
    CONSTRAINT chk_crm_workflow_links_status CHECK (
        status IN ('OPEN','APPROVED','REJECTED','CANCELLED','ESCALATED')
    )
);

CREATE INDEX IF NOT EXISTS idx_crm_workflow_links_entity
    ON public.crm_workflow_links (tenant_id, entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_crm_workflow_links_status
    ON public.crm_workflow_links (tenant_id, status);

-- #39
CREATE TABLE IF NOT EXISTS public.crm_document_links (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    document_type VARCHAR(32),
    template_code VARCHAR(80),
    doctpl_snapshot_id UUID,
    document_code VARCHAR(80),
    format VARCHAR(8),
    watermark_mode VARCHAR(24),
    status VARCHAR(24),
    issued_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_crm_document_links_type CHECK (
        document_type IN ('QUOTATION','SALES_ORDER','CONTRACT','AR_STATEMENT','RMA','OTHER')
    ),
    CONSTRAINT chk_crm_document_links_format CHECK (format IN ('PDF','DOCX','XLSX','HTML')),
    CONSTRAINT chk_crm_document_links_watermark CHECK (watermark_mode IN ('NONE','DRAFT_PENDING_APPROVAL'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_document_links_snapshot
    ON public.crm_document_links (tenant_id, doctpl_snapshot_id)
    WHERE doctpl_snapshot_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_document_links_entity
    ON public.crm_document_links (tenant_id, entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_crm_document_links_type
    ON public.crm_document_links (tenant_id, document_type);

-- #40
CREATE TABLE IF NOT EXISTS public.crm_email_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(24),
    entity_id UUID,
    doctpl_email_log_id UUID,
    doctpl_snapshot_id UUID,
    subject VARCHAR(500),
    status VARCHAR(24),
    recipient_count INT,
    sent_at TIMESTAMPTZ,
    source_event_id UUID,
    created_at TIMESTAMPTZ DEFAULT now(),
    CONSTRAINT uq_crm_email_logs_doctpl UNIQUE (tenant_id, doctpl_email_log_id),
    CONSTRAINT chk_crm_email_logs_status CHECK (status IN ('QUEUED','SENT','FAILED','BOUNCED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_crm_email_logs_event
    ON public.crm_email_logs (tenant_id, source_event_id)
    WHERE source_event_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_crm_email_logs_entity
    ON public.crm_email_logs (tenant_id, entity_type, entity_id, created_at DESC);

-- #41 — append-only (insert-only)
CREATE TABLE IF NOT EXISTS public.crm_processed_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    event_id UUID NOT NULL,
    event_type VARCHAR(150),
    source_module VARCHAR(100),
    aggregate_id VARCHAR(200),
    processed_at TIMESTAMPTZ DEFAULT now(),
    result_code VARCHAR(100),
    CONSTRAINT uq_crm_processed_events UNIQUE (tenant_id, event_id)
);

CREATE INDEX IF NOT EXISTS idx_crm_processed_events_type
    ON public.crm_processed_events (tenant_id, event_type, processed_at);

-- ---------------------------------------------------------------------
-- 4. Append-only guards (function + 7 triggers; DES-DB §5.3)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.crm_block_append_only_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'append-only table % does not allow %', TG_TABLE_NAME, TG_OP;
END
$$;

DROP TRIGGER IF EXISTS trg_crm_receivable_ledger_append_only ON public.crm_receivable_ledger;
CREATE TRIGGER trg_crm_receivable_ledger_append_only
    BEFORE UPDATE OR DELETE ON public.crm_receivable_ledger
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_approval_history_append_only ON public.crm_approval_history;
CREATE TRIGGER trg_crm_approval_history_append_only
    BEFORE UPDATE OR DELETE ON public.crm_approval_history
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_field_diffs_append_only ON public.crm_field_diffs;
CREATE TRIGGER trg_crm_field_diffs_append_only
    BEFORE UPDATE OR DELETE ON public.crm_field_diffs
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_lineage_edges_append_only ON public.crm_lineage_edges;
CREATE TRIGGER trg_crm_lineage_edges_append_only
    BEFORE UPDATE OR DELETE ON public.crm_lineage_edges
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_form_snapshots_append_only ON public.crm_form_snapshots;
CREATE TRIGGER trg_crm_form_snapshots_append_only
    BEFORE UPDATE OR DELETE ON public.crm_form_snapshots
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_ticket_sla_events_append_only ON public.crm_ticket_sla_events;
CREATE TRIGGER trg_crm_ticket_sla_events_append_only
    BEFORE UPDATE OR DELETE ON public.crm_ticket_sla_events
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

DROP TRIGGER IF EXISTS trg_crm_processed_events_append_only ON public.crm_processed_events;
CREATE TRIGGER trg_crm_processed_events_append_only
    BEFORE UPDATE OR DELETE ON public.crm_processed_events
    FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();

-- ---------------------------------------------------------------------
-- 5. RLS ENABLE + FORCE + tenant policy on all 41 tables (DES-DB §5.1)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    t text;
    crm_tables text[] := ARRAY[
        'crm_tenant_settings', 'crm_lead_assignment_rules', 'crm_duplicate_rules',
        'crm_pipelines', 'crm_pipeline_stages', 'crm_price_lists', 'crm_price_list_items',
        'crm_sla_policies',
        'crm_accounts', 'crm_leads', 'crm_contacts', 'crm_account_addresses',
        'crm_opportunities', 'crm_credit_snapshots', 'crm_quotations',
        'crm_quotation_versions', 'crm_quotation_lines', 'crm_contracts',
        'crm_sales_orders', 'crm_sales_order_lines', 'crm_contract_orders',
        'crm_payment_milestones', 'crm_payment_receipts', 'crm_payment_allocations',
        'crm_sales_returns', 'crm_sales_return_lines', 'crm_receivable_ledger',
        'crm_return_settlements', 'crm_support_tickets', 'crm_ticket_sla_events',
        'crm_csat_responses', 'crm_activities', 'crm_tasks',
        'crm_approval_history', 'crm_field_diffs', 'crm_lineage_edges',
        'crm_form_snapshots', 'crm_workflow_links', 'crm_document_links',
        'crm_email_logs', 'crm_processed_events'
    ];
BEGIN
    FOREACH t IN ARRAY crm_tables LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', t);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'pol_' || t || '_tenant', t);
        EXECUTE format(
            'CREATE POLICY %I ON public.%I FOR ALL '
            || 'USING (tenant_id = public.op_current_tenant()) '
            || 'WITH CHECK (tenant_id = public.op_current_tenant())',
            'pol_' || t || '_tenant', t);
    END LOOP;
END
$$;

-- ---------------------------------------------------------------------
-- 6. Grants for openerp_app (DES-DB §5.2)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    t text;
    crm_tables text[] := ARRAY[
        'crm_tenant_settings', 'crm_lead_assignment_rules', 'crm_duplicate_rules',
        'crm_pipelines', 'crm_pipeline_stages', 'crm_price_lists', 'crm_price_list_items',
        'crm_sla_policies',
        'crm_accounts', 'crm_leads', 'crm_contacts', 'crm_account_addresses',
        'crm_opportunities', 'crm_credit_snapshots', 'crm_quotations',
        'crm_quotation_versions', 'crm_quotation_lines', 'crm_contracts',
        'crm_sales_orders', 'crm_sales_order_lines', 'crm_contract_orders',
        'crm_payment_milestones', 'crm_payment_receipts', 'crm_payment_allocations',
        'crm_sales_returns', 'crm_sales_return_lines', 'crm_receivable_ledger',
        'crm_return_settlements', 'crm_support_tickets', 'crm_ticket_sla_events',
        'crm_csat_responses', 'crm_activities', 'crm_tasks',
        'crm_approval_history', 'crm_field_diffs', 'crm_lineage_edges',
        'crm_form_snapshots', 'crm_workflow_links', 'crm_document_links',
        'crm_email_logs', 'crm_processed_events'
    ];
    append_only text[] := ARRAY[
        'crm_receivable_ledger', 'crm_approval_history', 'crm_field_diffs',
        'crm_lineage_edges', 'crm_form_snapshots', 'crm_ticket_sla_events',
        'crm_processed_events'
    ];
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        EXECUTE 'GRANT USAGE ON SCHEMA public TO openerp_app';
        FOREACH t IN ARRAY crm_tables LOOP
            IF t = ANY (append_only) THEN
                EXECUTE format('REVOKE ALL ON TABLE public.%I FROM openerp_app', t);
                EXECUTE format('GRANT SELECT, INSERT ON TABLE public.%I TO openerp_app', t);
                EXECUTE format('REVOKE UPDATE, DELETE ON TABLE public.%I FROM openerp_app', t);
            ELSE
                EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.%I TO openerp_app', t);
            END IF;
        END LOOP;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 7. Invariant checks (fail-fast; DES-DB §5.1)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    bad text;
    crm_count int;
    crm_tables text[] := ARRAY[
        'crm_tenant_settings', 'crm_lead_assignment_rules', 'crm_duplicate_rules',
        'crm_pipelines', 'crm_pipeline_stages', 'crm_price_lists', 'crm_price_list_items',
        'crm_sla_policies',
        'crm_accounts', 'crm_leads', 'crm_contacts', 'crm_account_addresses',
        'crm_opportunities', 'crm_credit_snapshots', 'crm_quotations',
        'crm_quotation_versions', 'crm_quotation_lines', 'crm_contracts',
        'crm_sales_orders', 'crm_sales_order_lines', 'crm_contract_orders',
        'crm_payment_milestones', 'crm_payment_receipts', 'crm_payment_allocations',
        'crm_sales_returns', 'crm_sales_return_lines', 'crm_receivable_ledger',
        'crm_return_settlements', 'crm_support_tickets', 'crm_ticket_sla_events',
        'crm_csat_responses', 'crm_activities', 'crm_tasks',
        'crm_approval_history', 'crm_field_diffs', 'crm_lineage_edges',
        'crm_form_snapshots', 'crm_workflow_links', 'crm_document_links',
        'crm_email_logs', 'crm_processed_events'
    ];
    append_only text[] := ARRAY[
        'crm_receivable_ledger', 'crm_approval_history', 'crm_field_diffs',
        'crm_lineage_edges', 'crm_form_snapshots', 'crm_ticket_sla_events',
        'crm_processed_events'
    ];
BEGIN
    -- 7.1 All 41 crm_* tables must exist.
    SELECT string_agg(e.t, ',' ORDER BY e.t) INTO bad
      FROM unnest(crm_tables) AS e(t)
     WHERE to_regclass('public.' || quote_ident(e.t)) IS NULL;
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'CRM schema invariant failed: missing tables: %', bad;
    END IF;

    -- 7.2 Exactly 41 crm_* tables in public (no commission/extra tables).
    SELECT count(*) INTO crm_count
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public'
       AND c.relkind = 'r'
       AND c.relname LIKE 'crm\_%';
    IF crm_count <> 41 THEN
        RAISE EXCEPTION 'CRM schema invariant failed: expected exactly 41 crm_* tables, found %', crm_count;
    END IF;

    -- 7.3 Every crm table has tenant_id NOT NULL.
    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public'
       AND c.relkind = 'r'
       AND c.relname = ANY (crm_tables)
       AND NOT EXISTS (
           SELECT 1 FROM information_schema.columns col
            WHERE col.table_schema = 'public'
              AND col.table_name = c.relname
              AND col.column_name = 'tenant_id'
              AND col.is_nullable = 'NO');
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'CRM schema invariant failed: tenant_id missing or nullable for: %', bad;
    END IF;

    -- 7.4 Every crm table has ENABLE + FORCE RLS and policy pol_<table>_tenant.
    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public'
       AND c.relkind = 'r'
       AND c.relname = ANY (crm_tables)
       AND (NOT c.relrowsecurity
            OR NOT c.relforcerowsecurity
            OR NOT EXISTS (
                SELECT 1 FROM pg_policy p
                 WHERE p.polrelid = c.oid
                   AND p.polname = 'pol_' || c.relname || '_tenant'));
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'CRM schema invariant failed: RLS incomplete for: %', bad;
    END IF;

    -- 7.5 All 7 append-only tables carry the blocking trigger.
    SELECT string_agg(t, ',' ORDER BY t) INTO bad
      FROM unnest(append_only) AS t
     WHERE NOT EXISTS (
         SELECT 1
           FROM pg_trigger tg
           JOIN pg_class c ON c.oid = tg.tgrelid
           JOIN pg_namespace n ON n.oid = c.relnamespace
          WHERE n.nspname = 'public'
            AND c.relname = t
            AND NOT tg.tgisinternal
            AND tg.tgname = 'trg_' || t || '_append_only');
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'CRM schema invariant failed: append-only trigger missing for: %', bad;
    END IF;

    -- 7.6 Runtime role invariants.
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app' AND (rolsuper OR rolbypassrls)) THEN
        RAISE EXCEPTION 'CRM schema invariant failed: openerp_app must be NOSUPERUSER NOBYPASSRLS';
    END IF;
    IF EXISTS (
        SELECT 1
          FROM pg_class c
          JOIN pg_namespace n ON n.oid = c.relnamespace
          JOIN pg_roles r ON r.oid = c.relowner
         WHERE n.nspname = 'public'
           AND r.rolname = 'openerp_app'
           AND c.relname = ANY (crm_tables)) THEN
        RAISE EXCEPTION 'CRM schema invariant failed: openerp_app must not own crm tables';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        SELECT string_agg(t, ',' ORDER BY t) INTO bad
          FROM unnest(crm_tables) AS t
         WHERE NOT has_table_privilege('openerp_app', 'public.' || t, 'SELECT')
            OR NOT has_table_privilege('openerp_app', 'public.' || t, 'INSERT');
        IF bad IS NOT NULL THEN
            RAISE EXCEPTION 'CRM schema invariant failed: openerp_app missing SELECT/INSERT on: %', bad;
        END IF;

        SELECT string_agg(t, ',' ORDER BY t) INTO bad
          FROM unnest(crm_tables) AS t
         WHERE NOT (t = ANY (append_only))
           AND (NOT has_table_privilege('openerp_app', 'public.' || t, 'UPDATE')
                OR NOT has_table_privilege('openerp_app', 'public.' || t, 'DELETE'));
        IF bad IS NOT NULL THEN
            RAISE EXCEPTION 'CRM schema invariant failed: openerp_app missing UPDATE/DELETE on: %', bad;
        END IF;

        SELECT string_agg(t, ',' ORDER BY t) INTO bad
          FROM unnest(append_only) AS t
         WHERE has_table_privilege('openerp_app', 'public.' || t, 'UPDATE')
            OR has_table_privilege('openerp_app', 'public.' || t, 'DELETE');
        IF bad IS NOT NULL THEN
            RAISE EXCEPTION 'CRM schema invariant failed: openerp_app must not UPDATE/DELETE append-only: %', bad;
        END IF;
    END IF;
END
$$;
