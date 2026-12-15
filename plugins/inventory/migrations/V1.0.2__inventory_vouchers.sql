-- Sprint 13 / DES-DB-S13-001 §4 — vouchers, QC, transfer discrepancy, stocktake.
CREATE TABLE IF NOT EXISTS inventory_vouchers (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id          UUID NOT NULL,
    voucher_no         VARCHAR(40) NOT NULL,
    voucher_type       VARCHAR(24) NOT NULL,
    status             VARCHAR(28) NOT NULL DEFAULT 'DRAFT',
    from_warehouse_id  UUID,
    to_warehouse_id    UUID,
    reference_type     VARCHAR(24),
    reference_code     VARCHAR(64),
    reference_id       UUID,
    employee_id        UUID,
    department_id      UUID,
    parent_voucher_id  UUID,
    reversal_of_id     UUID,
    workflow_instance_id UUID,
    posting_at         TIMESTAMPTZ,
    custom_fields_data JSONB,
    form_version       VARCHAR(32),
    created_by         UUID NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    posted_by          UUID,
    posted_at          TIMESTAMPTZ,
    approved_by        UUID,
    approved_at        TIMESTAMPTZ,
    CONSTRAINT chk_voucher_type CHECK (voucher_type IN (
      'PURCHASE_IN','RETURN_IN','TRANSFER_IN','OPENING_BALANCE','OTHER_IN','STOCKTAKE_GAIN',
      'DELIVERY_OUT','INTERNAL_ISSUE','SUPPLIER_RETURN','DISPOSAL_OUT','TRANSFER_OUT','STOCKTAKE_LOSS','OTHER_OUT','REVERSAL')),
    CONSTRAINT chk_voucher_status CHECK (status IN (
      'DRAFT','PENDING_APPROVAL','REJECTED','READY_TO_RECEIVE','IN_QC','RECEIVING','PARTIAL_POSTED',
      'READY_TO_DISPATCH','IN_TRANSIT','RECEIVED_WITH_DISCREPANCY','POSTED','REVERSED','CANCELLED')),
    CONSTRAINT uq_voucher_no UNIQUE (tenant_id, voucher_no)
);

CREATE TABLE IF NOT EXISTS inventory_voucher_lines (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id         UUID NOT NULL,
    voucher_id        UUID NOT NULL REFERENCES inventory_vouchers(id) ON DELETE CASCADE,
    line_no           INT NOT NULL,
    sku_id            UUID NOT NULL,
    uom_id            UUID NOT NULL,
    qty               NUMERIC(18,6) NOT NULL,
    base_qty          NUMERIC(18,6) NOT NULL,
    unit_cost         NUMERIC(18,6),
    lot_id            UUID,
    lot_no            VARCHAR(64),
    expiry_date       DATE,
    serial_ids        JSONB,
    bin_id            UUID,
    to_bin_id         UUID,
    expected_qty      NUMERIC(18,6),
    actual_qty        NUMERIC(18,6),
    received_qty      NUMERIC(18,6),
    qc_status         VARCHAR(16),
    cost_status       VARCHAR(16) DEFAULT 'FINAL',
    backorder_voucher_id UUID,
    custom_fields_data JSONB,
    note              TEXT,
    CONSTRAINT uq_voucher_line UNIQUE (tenant_id, voucher_id, line_no)
);

CREATE TABLE IF NOT EXISTS qc_inspections (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID NOT NULL,
    voucher_id   UUID NOT NULL REFERENCES inventory_vouchers(id) ON DELETE RESTRICT,
    line_id      UUID NOT NULL REFERENCES inventory_voucher_lines(id) ON DELETE RESTRICT,
    lot_id       UUID,
    inspected_qty NUMERIC(18,6) NOT NULL,
    pass_qty     NUMERIC(18,6) NOT NULL DEFAULT 0,
    fail_qty     NUMERIC(18,6) NOT NULL DEFAULT 0,
    result       VARCHAR(12) NOT NULL,
    inspector_id UUID NOT NULL,
    attachments  JSONB,
    inspected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_qc_sum CHECK (pass_qty + fail_qty = inspected_qty),
    CONSTRAINT chk_qc_result CHECK (result IN ('PASS','FAIL','PARTIAL'))
);

CREATE TABLE IF NOT EXISTS transfer_discrepancies (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID NOT NULL,
    voucher_id       UUID NOT NULL REFERENCES inventory_vouchers(id) ON DELETE RESTRICT,
    line_id          UUID NOT NULL REFERENCES inventory_voucher_lines(id) ON DELETE RESTRICT,
    dispatched_qty   NUMERIC(18,6) NOT NULL,
    received_qty     NUMERIC(18,6) NOT NULL,
    damaged_qty      NUMERIC(18,6) NOT NULL DEFAULT 0,
    discrepancy_qty  NUMERIC(18,6) NOT NULL,
    reason_code      VARCHAR(64),
    resolution_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolved_by      UUID,
    resolved_at      TIMESTAMPTZ,
    CONSTRAINT chk_disc CHECK (discrepancy_qty = dispatched_qty - received_qty),
    CONSTRAINT chk_disc_status CHECK (resolution_status IN ('OPEN','DISPOSED','COMPENSATED','CLEARED'))
);

CREATE TABLE IF NOT EXISTS stocktake_sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID NOT NULL,
    session_no      VARCHAR(40) NOT NULL,
    warehouse_id    UUID NOT NULL,
    scope_type      VARCHAR(16) NOT NULL,
    bin_ids         JSONB,
    category_ids    JSONB,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    blind_count     BOOLEAN NOT NULL DEFAULT FALSE,
    snapshot_at     TIMESTAMPTZ,
    freeze_bins     BOOLEAN NOT NULL DEFAULT FALSE,
    workflow_instance_id UUID,
    employee_ids    JSONB,
    custom_fields_data JSONB,
    form_version    VARCHAR(32),
    created_by      UUID NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_st_scope CHECK (scope_type IN ('FULL','CYCLE')),
    CONSTRAINT chk_st_status CHECK (status IN ('DRAFT','COUNTING','REVIEWING','PENDING_APPROVAL','POSTED','RECONCILED','CANCELLED')),
    CONSTRAINT uq_st_no UNIQUE (tenant_id, session_no)
);

CREATE TABLE IF NOT EXISTS stocktake_lines (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID NOT NULL,
    session_id   UUID NOT NULL REFERENCES stocktake_sessions(id) ON DELETE CASCADE,
    sku_id       UUID NOT NULL,
    lot_id       UUID,
    bin_id       UUID,
    system_qty   NUMERIC(18,6) NOT NULL,
    counted_qty  NUMERIC(18,6) NOT NULL DEFAULT 0,
    variance_qty NUMERIC(18,6) GENERATED ALWAYS AS (counted_qty - system_qty) STORED,
    counter_ids  JSONB,
    recount_count INT NOT NULL DEFAULT 0,
    status       VARCHAR(16) NOT NULL DEFAULT 'COUNTING',
    counted_at   TIMESTAMPTZ,
    CONSTRAINT chk_st_line_status CHECK (status IN ('COUNTING','REVIEWED','RECOUNT','RECONCILED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_st_line_nn
  ON stocktake_lines (tenant_id, session_id, COALESCE(sku_id,'00000000-0000-0000-0000-000000000000'::uuid),
                      COALESCE(lot_id,'00000000-0000-0000-0000-000000000000'::uuid),
                      COALESCE(bin_id,'00000000-0000-0000-0000-000000000000'::uuid));

CREATE INDEX IF NOT EXISTS idx_voucher_tenant_status ON inventory_vouchers (tenant_id, status, posting_at DESC);
CREATE INDEX IF NOT EXISTS idx_voucher_ref ON inventory_vouchers (tenant_id, reference_type, reference_id);
CREATE INDEX IF NOT EXISTS idx_voucher_parent ON inventory_vouchers (tenant_id, parent_voucher_id) WHERE parent_voucher_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_vline_voucher ON inventory_voucher_lines (tenant_id, voucher_id);
CREATE INDEX IF NOT EXISTS idx_st_lines ON stocktake_lines (tenant_id, session_id);
