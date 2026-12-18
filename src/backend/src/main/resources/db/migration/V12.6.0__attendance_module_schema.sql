-- =====================================================================
-- Sprint 22 / W1 — Attendance module schema (21 tables)
-- Unified schema: module tables live in schema public (no per-tenant schema).
-- Copied from plugins/*/migrations (up files only); RLS + grants are applied
-- in V12.11.0__module_rls_and_grants.sql.
-- =====================================================================
SET search_path = public;


-- >>> source: plugins/attendance/migrations/V1.0.0__attendance_schema.sql
-- Sprint 09 / DES-DB-S09-001: plugin attendance schema (part 1 of the approved design).
-- Covers shifts, schedules, holidays, logs, daily records, OT windows, hanging checks,
-- devices, tenant settings, employee projection and the plugin outbox. Request forms,
-- leave ledger and timesheet tables ship with their own migrations (FEAT-44/45/46).

CREATE TABLE IF NOT EXISTS plg_attendance_shift_definitions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(128) NOT NULL,
    catalog_shift_id UUID,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    grace_in_minutes INTEGER NOT NULL DEFAULT 0,
    grace_out_minutes INTEGER NOT NULL DEFAULT 0,
    break_minutes INTEGER NOT NULL DEFAULT 0,
    ot_grace_minutes INTEGER NOT NULL DEFAULT 0,
    min_ot_minutes INTEGER NOT NULL DEFAULT 15,
    working_minutes INTEGER NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_shift_code UNIQUE (tenant_id, code),
    CONSTRAINT ck_attendance_shift_minutes CHECK (working_minutes > 0)
);

CREATE TABLE IF NOT EXISTS plg_attendance_shift_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    scope_type VARCHAR(16) NOT NULL,
    scope_id UUID,
    name VARCHAR(128) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    week JSONB NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_attendance_template_scope CHECK (scope_type IN ('TENANT', 'BRANCH', 'DEPARTMENT'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_template_scope
    ON plg_attendance_shift_templates (tenant_id, scope_type, scope_id, effective_from);

CREATE TABLE IF NOT EXISTS plg_attendance_shift_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    work_date DATE NOT NULL,
    shift_definition_id UUID,
    source VARCHAR(16) NOT NULL DEFAULT 'HR',
    reason VARCHAR(255),
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_assignment_day UNIQUE (tenant_id, employee_id, work_date),
    CONSTRAINT ck_attendance_assignment_source CHECK (source IN ('HR', 'SHIFT_SWAP'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_assignment_date
    ON plg_attendance_shift_assignments (tenant_id, work_date);

CREATE TABLE IF NOT EXISTS plg_attendance_holidays (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    name VARCHAR(128) NOT NULL,
    holiday_date DATE NOT NULL,
    recurring_annual BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_holiday_date UNIQUE (tenant_id, holiday_date)
);

CREATE TABLE IF NOT EXISTS plg_attendance_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    event_type VARCHAR(8) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    work_date DATE NOT NULL,
    source VARCHAR(16) NOT NULL,
    device_id UUID,
    meta JSONB,
    deleted_by UUID,
    deleted_reason TEXT,
    deleted_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_attendance_log_event CHECK (event_type IN ('IN', 'OUT')),
    CONSTRAINT ck_attendance_log_source CHECK (source IN ('WEB', 'MOBILE', 'KIOSK', 'IMPORT', 'PUSH', 'MANUAL'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_logs_employee_time
    ON plg_attendance_logs (tenant_id, employee_id, occurred_at);

CREATE UNIQUE INDEX IF NOT EXISTS uq_attendance_logs_machine
    ON plg_attendance_logs (tenant_id, source, device_id, occurred_at, employee_id)
    WHERE source IN ('KIOSK', 'PUSH', 'IMPORT') AND deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS plg_attendance_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    work_date DATE NOT NULL,
    shift_definition_id UUID,
    shift_name_snapshot VARCHAR(128),
    status VARCHAR(16) NOT NULL,
    effective_in TIMESTAMP WITH TIME ZONE,
    effective_out TIMESTAMP WITH TIME ZONE,
    worked_minutes INTEGER NOT NULL DEFAULT 0,
    late_minutes INTEGER NOT NULL DEFAULT 0,
    early_leave_minutes INTEGER NOT NULL DEFAULT 0,
    ot_minutes INTEGER NOT NULL DEFAULT 0,
    calc_version INTEGER NOT NULL DEFAULT 1,
    is_override BOOLEAN NOT NULL DEFAULT FALSE,
    override_reason TEXT,
    override_by UUID,
    needs_review BOOLEAN NOT NULL DEFAULT FALSE,
    review_note TEXT,
    timesheet_id UUID,
    lock_version INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_record_day UNIQUE (tenant_id, employee_id, work_date, shift_definition_id),
    CONSTRAINT ck_attendance_record_status CHECK (status IN
        ('PRESENT', 'ABSENT', 'HALF_DAY', 'WFH', 'ON_LEAVE', 'BUSINESS_TRIP'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_records_employee
    ON plg_attendance_records (tenant_id, employee_id, work_date DESC);

CREATE INDEX IF NOT EXISTS idx_attendance_records_day_status
    ON plg_attendance_records (tenant_id, work_date, status);

CREATE INDEX IF NOT EXISTS idx_attendance_records_review
    ON plg_attendance_records (tenant_id, needs_review) WHERE needs_review;

CREATE TABLE IF NOT EXISTS plg_attendance_ot_windows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    request_id UUID,
    work_date DATE NOT NULL,
    start_at TIMESTAMP WITH TIME ZONE NOT NULL,
    end_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_attendance_ot_status CHECK (status IN ('ACTIVE', 'CANCELLED')),
    CONSTRAINT ck_attendance_ot_window CHECK (end_at > start_at)
);

CREATE INDEX IF NOT EXISTS idx_attendance_ot_employee_date
    ON plg_attendance_ot_windows (tenant_id, employee_id, work_date);

CREATE TABLE IF NOT EXISTS plg_attendance_hanging_checks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    log_id UUID NOT NULL,
    detected_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    handled_at TIMESTAMP WITH TIME ZONE,
    handled_by UUID,
    CONSTRAINT uq_attendance_hanging_log UNIQUE (tenant_id, log_id)
);

CREATE TABLE IF NOT EXISTS plg_attendance_devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    name VARCHAR(128) NOT NULL,
    device_type VARCHAR(16) NOT NULL,
    branch_id UUID,
    device_code VARCHAR(64) NOT NULL,
    pin_hash VARCHAR(128),
    ingest_secret_hash VARCHAR(128),
    secret_rotated_at TIMESTAMP WITH TIME ZONE,
    locked_until TIMESTAMP WITH TIME ZONE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_device_code UNIQUE (tenant_id, device_code),
    CONSTRAINT ck_attendance_device_type CHECK (device_type IN ('KIOSK', 'MIDDLEWARE'))
);

CREATE TABLE IF NOT EXISTS plg_attendance_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    hanging_threshold_hours INTEGER NOT NULL DEFAULT 16,
    geofence_radius_m INTEGER NOT NULL DEFAULT 200,
    default_shift_definition_id UUID,
    mobile_require_gps BOOLEAN NOT NULL DEFAULT TRUE,
    kiosk_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    work_week JSONB,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_settings_tenant UNIQUE (tenant_id)
);

CREATE TABLE IF NOT EXISTS plg_attendance_employee_refs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    employee_code VARCHAR(32) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    user_id UUID,
    primary_branch_id UUID,
    primary_department_id UUID,
    manager_employee_id UUID,
    employment_status VARCHAR(16) NOT NULL,
    hire_date DATE,
    exit_date DATE,
    synced_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_ref_employee UNIQUE (tenant_id, employee_id)
);

CREATE TABLE IF NOT EXISTS plg_attendance_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    aggregate_id UUID NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    retry_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMP WITH TIME ZONE,
    sent_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_attendance_outbox_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_outbox_pending
    ON plg_attendance_outbox (created_at) WHERE status = 'PENDING';

-- >>> source: plugins/attendance/migrations/V1.1.0__attendance_timesheet_and_leave_schema.sql
-- Sprint 09 / DES-DB-S09-001: Plugin attendance schema part 2
-- Covers requests, request types, leave types, leave ledger & balances,
-- monthly timesheets (4-step lifecycle), confirmations and export templates.

CREATE TABLE IF NOT EXISTS plg_attendance_request_types (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(128) NOT NULL,
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    form_ref JSONB,
    workflow_definition_key VARCHAR(80),
    status_mapping JSONB,
    window_days INTEGER NOT NULL DEFAULT 30,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_req_type_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS plg_attendance_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    request_type_id UUID NOT NULL,
    code VARCHAR(32) NOT NULL,
    subject_employee_id UUID NOT NULL,
    submitted_by_user_id UUID NOT NULL,
    form_version INTEGER,
    response JSONB NOT NULL,
    status VARCHAR(16) NOT NULL,
    workflow_instance_id UUID,
    approval_mode VARCHAR(16) NOT NULL DEFAULT 'ENGINE',
    fallback_approver_employee_id UUID,
    fallback_comment TEXT,
    affected_window JSONB,
    mapping_status VARCHAR(16) NOT NULL DEFAULT 'NOT_APPLICABLE',
    mapping_error TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_request_code UNIQUE (tenant_id, code),
    CONSTRAINT ck_attendance_request_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT ck_attendance_approval_mode CHECK (approval_mode IN ('ENGINE', 'INTERNAL_FALLBACK')),
    CONSTRAINT ck_attendance_mapping_status CHECK (mapping_status IN ('NOT_APPLICABLE', 'PENDING', 'APPLIED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_requests_subject
    ON plg_attendance_requests (tenant_id, subject_employee_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_attendance_requests_status
    ON plg_attendance_requests (tenant_id, status);

CREATE TABLE IF NOT EXISTS plg_attendance_leave_types (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(128) NOT NULL,
    paid BOOLEAN NOT NULL DEFAULT TRUE,
    counts_as_work BOOLEAN NOT NULL DEFAULT FALSE,
    deduct_balance BOOLEAN NOT NULL DEFAULT TRUE,
    allow_negative BOOLEAN NOT NULL DEFAULT FALSE,
    carry_over_max_days INTEGER NOT NULL DEFAULT 0,
    validity_months INTEGER,
    default_annual_grant NUMERIC(5,2),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_leave_type_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS plg_attendance_leave_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    leave_type_id UUID NOT NULL,
    entry_type VARCHAR(16) NOT NULL,
    days NUMERIC(5,2) NOT NULL,
    valid_until DATE,
    source_request_id UUID,
    source VARCHAR(16) NOT NULL DEFAULT 'HR',
    note TEXT,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_attendance_ledger_entry CHECK (entry_type IN ('GRANT', 'USAGE', 'USAGE_REVERSAL', 'ADJUSTMENT', 'EXPIRY')),
    CONSTRAINT ck_attendance_ledger_source CHECK (source IN ('REQUEST', 'HR', 'JOB'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_leave_ledger_emp_type
    ON plg_attendance_leave_ledger (tenant_id, employee_id, leave_type_id);

CREATE TABLE IF NOT EXISTS plg_attendance_leave_balances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    leave_type_id UUID NOT NULL,
    granted NUMERIC(5,2) NOT NULL DEFAULT 0,
    used NUMERIC(5,2) NOT NULL DEFAULT 0,
    remaining NUMERIC(5,2) NOT NULL DEFAULT 0,
    expiring NUMERIC(5,2) NOT NULL DEFAULT 0,
    recomputed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_leave_balance UNIQUE (tenant_id, employee_id, leave_type_id)
);

CREATE TABLE IF NOT EXISTS plg_attendance_timesheets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    period_year INTEGER NOT NULL,
    period_month INTEGER NOT NULL,
    scope_type VARCHAR(16) NOT NULL,
    scope_id UUID,
    wage_calc_mode VARCHAR(24) NOT NULL DEFAULT 'STANDARD_MINUS_UNPAID',
    step VARCHAR(16) NOT NULL DEFAULT 'S1_LOGS',
    locked_at TIMESTAMP WITH TIME ZONE,
    locked_by UUID,
    unlocked_at TIMESTAMP WITH TIME ZONE,
    unlocked_by UUID,
    unlock_reason TEXT,
    snapshot JSONB,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_attendance_timesheet_period UNIQUE (tenant_id, scope_type, scope_id, period_year, period_month),
    CONSTRAINT ck_attendance_timesheet_scope CHECK (scope_type IN ('TENANT', 'BRANCH', 'DEPARTMENT')),
    CONSTRAINT ck_attendance_timesheet_wage CHECK (wage_calc_mode IN ('STANDARD_MINUS_UNPAID', 'ACTUAL_TOTAL')),
    CONSTRAINT ck_attendance_timesheet_step CHECK (step IN ('S1_LOGS', 'S2_SCHEDULE', 'S3_CALCULATE', 'S4_ADJUST', 'DONE'))
);

CREATE TABLE IF NOT EXISTS plg_attendance_timesheet_confirmations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    timesheet_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    comment TEXT,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    acted_at TIMESTAMP WITH TIME ZONE,
    acted_by UUID,
    CONSTRAINT uq_attendance_confirmation UNIQUE (tenant_id, timesheet_id, employee_id),
    CONSTRAINT ck_attendance_confirmation_status CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_confirmation_ts_status
    ON plg_attendance_timesheet_confirmations (tenant_id, timesheet_id, status);

CREATE TABLE IF NOT EXISTS plg_attendance_export_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    name VARCHAR(128) NOT NULL,
    columns JSONB NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- >>> source: plugins/attendance/migrations/V1.2.0__widen_attendance_approval_mode.sql
-- Widen approval_mode: INTERNAL_FALLBACK (17 chars) did not fit varchar(16).
ALTER TABLE plg_attendance_requests
    ALTER COLUMN approval_mode TYPE varchar(32);

-- >>> source: plugins/attendance/migrations/V1.4.0__attendance_audit_logs.sql
-- Plugin-local activity trail for attendance user actions.
CREATE TABLE IF NOT EXISTS plg_attendance_audit_logs (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    actor_user_id uuid,
    action varchar(64) NOT NULL,
    entity_type varchar(64),
    entity_id uuid,
    detail jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_attendance_audit_tenant_created
    ON plg_attendance_audit_logs (tenant_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_attendance_audit_tenant_action
    ON plg_attendance_audit_logs (tenant_id, action, created_at DESC);

-- >>> source: plugins/attendance/migrations/V1.5.0__attendance_kiosk_pin.sql
ALTER TABLE plg_attendance_employee_refs
    ADD COLUMN IF NOT EXISTS kiosk_pin_hash VARCHAR(128),
    ADD COLUMN IF NOT EXISTS kiosk_pin_updated_at TIMESTAMP WITH TIME ZONE;

-- >>> source: plugins/attendance/migrations/V1.6.0__attendance_device_public_token.sql
ALTER TABLE plg_attendance_devices
    ADD COLUMN IF NOT EXISTS public_token VARCHAR(128);
