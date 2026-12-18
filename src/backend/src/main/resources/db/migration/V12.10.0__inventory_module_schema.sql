-- =====================================================================
-- Sprint 22 / W1 — Inventory module schema (25 tables + immutability & negative-stock triggers)
-- Unified schema: module tables live in schema public (no per-tenant schema).
-- Copied from plugins/*/migrations (up files only); RLS + grants are applied
-- in V12.11.0__module_rls_and_grants.sql.
-- =====================================================================
SET search_path = public;


-- >>> source: plugins/inventory/migrations/V1.0.0__inventory_master_schema.sql
-- Sprint 13 / DES-DB-S13-001 §2 — master data (runs inside tenant_<id8>_inventory).
CREATE TABLE IF NOT EXISTS warehouses (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id             UUID NOT NULL,
    branch_id             UUID,
    code                  VARCHAR(64) NOT NULL,
    name                  VARCHAR(255) NOT NULL,
    name_en               VARCHAR(255),
    warehouse_type        VARCHAR(24) NOT NULL DEFAULT 'PHYSICAL',
    bin_mode              VARCHAR(16) NOT NULL DEFAULT 'NONE',
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    allow_negative_stock  BOOLEAN NOT NULL DEFAULT FALSE,
    require_qc            BOOLEAN NOT NULL DEFAULT FALSE,
    inbound_prefix        VARCHAR(8) NOT NULL DEFAULT 'PN',
    outbound_prefix       VARCHAR(8) NOT NULL DEFAULT 'PX',
    transfer_prefix       VARCHAR(8) NOT NULL DEFAULT 'PC',
    stocktake_prefix      VARCHAR(8) NOT NULL DEFAULT 'KK',
    custom_fields_data    JSONB,
    form_version          VARCHAR(32),
    created_by            UUID,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by            UUID,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_wh_type CHECK (warehouse_type IN ('PHYSICAL','QUARANTINE','VIRTUAL_TRANSIT','CONSIGNMENT')),
    CONSTRAINT chk_wh_binmode CHECK (bin_mode IN ('NONE','SIMPLE','FULL_TREE')),
    CONSTRAINT uq_warehouse_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS warehouse_zones (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    warehouse_id UUID NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_zone_code UNIQUE (tenant_id, warehouse_id, code)
);

CREATE TABLE IF NOT EXISTS warehouse_racks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    warehouse_id UUID NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    zone_id UUID NOT NULL REFERENCES warehouse_zones(id) ON DELETE RESTRICT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(255),
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_rack_code UNIQUE (tenant_id, zone_id, code)
);

CREATE TABLE IF NOT EXISTS warehouse_bins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    warehouse_id UUID NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    zone_id UUID REFERENCES warehouse_zones(id) ON DELETE RESTRICT,
    rack_id UUID REFERENCES warehouse_racks(id) ON DELETE RESTRICT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(255),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    is_frozen BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_bin_code UNIQUE (tenant_id, warehouse_id, code)
);

CREATE TABLE IF NOT EXISTS skus (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    sku_code VARCHAR(64) NOT NULL,
    barcode VARCHAR(128),
    name VARCHAR(255) NOT NULL,
    name_en VARCHAR(255),
    category_id UUID,
    tracking_mode VARCHAR(16) NOT NULL DEFAULT 'NONE',
    base_uom_id UUID NOT NULL,
    min_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    max_qty NUMERIC(18,6),
    safety_stock NUMERIC(18,6) NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    custom_fields_data JSONB,
    form_version VARCHAR(32),
    created_by UUID, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_sku_tracking CHECK (tracking_mode IN ('NONE','LOT_EXPIRY','SERIAL')),
    CONSTRAINT chk_sku_minmax CHECK (max_qty IS NULL OR max_qty >= min_qty),
    CONSTRAINT uq_sku_code UNIQUE (tenant_id, sku_code)
);

CREATE TABLE IF NOT EXISTS sku_uoms (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    sku_id UUID NOT NULL REFERENCES skus(id) ON DELETE CASCADE,
    uom_id UUID NOT NULL,
    uom_code VARCHAR(32) NOT NULL,
    conversion_factor NUMERIC(18,6) NOT NULL CHECK (conversion_factor > 0),
    barcode VARCHAR(128),
    is_base BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_sku_uom UNIQUE (tenant_id, sku_id, uom_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_sku_one_base ON sku_uoms (tenant_id, sku_id) WHERE is_base;

CREATE TABLE IF NOT EXISTS lots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    sku_id UUID NOT NULL REFERENCES skus(id) ON DELETE RESTRICT,
    lot_no VARCHAR(64) NOT NULL,
    mfg_date DATE,
    expiry_date DATE,
    unit_cost NUMERIC(18,6),
    cost_status VARCHAR(16) NOT NULL DEFAULT 'FINAL',
    qc_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_lot_cost CHECK (cost_status IN ('PROVISIONAL','FINAL')),
    CONSTRAINT chk_lot_qc CHECK (qc_status IN ('PENDING','PASS','FAIL','BLOCKED','EXPIRED')),
    CONSTRAINT uq_lot_no UNIQUE (tenant_id, sku_id, lot_no)
);

CREATE TABLE IF NOT EXISTS serials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    sku_id UUID NOT NULL REFERENCES skus(id) ON DELETE RESTRICT,
    serial_no VARCHAR(128) NOT NULL,
    lot_id UUID REFERENCES lots(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_STOCK',
    current_warehouse_id UUID,
    current_bin_id UUID,
    voucher_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_serial_status CHECK (status IN ('IN_STOCK','RESERVED','IN_TRANSIT','ISSUED','DISPOSED','RETURNED')),
    CONSTRAINT uq_serial_no UNIQUE (tenant_id, sku_id, serial_no)
);

CREATE INDEX IF NOT EXISTS idx_wh_tenant ON warehouses (tenant_id, is_active);
CREATE INDEX IF NOT EXISTS idx_bin_wh ON warehouse_bins (tenant_id, warehouse_id) WHERE is_active;
CREATE INDEX IF NOT EXISTS idx_sku_lookup ON skus (tenant_id, sku_code);
CREATE INDEX IF NOT EXISTS idx_sku_barcode ON skus (tenant_id, barcode) WHERE barcode IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_lot_fefo ON lots (tenant_id, sku_id, expiry_date) WHERE qc_status = 'PASS';
CREATE INDEX IF NOT EXISTS idx_serial_status ON serials (tenant_id, sku_id, status);

-- >>> source: plugins/inventory/migrations/V1.0.1__inventory_ledger_balance.sql
-- Sprint 13 / DES-DB-S13-001 §3 — ledger, balance, reservation, period, AVCO.
CREATE TABLE IF NOT EXISTS stock_ledger_entries (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id      UUID NOT NULL,
    posting_at     TIMESTAMPTZ NOT NULL,
    posted_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    warehouse_id   UUID NOT NULL,
    bin_id         UUID,
    sku_id         UUID NOT NULL,
    lot_id         UUID,
    serial_id      UUID,
    qty_delta      NUMERIC(18,6) NOT NULL,
    qty_after      NUMERIC(18,6) NOT NULL,
    unit_cost      NUMERIC(18,6),
    value_delta    NUMERIC(18,6),
    movement_type  VARCHAR(24) NOT NULL,
    voucher_type   VARCHAR(24) NOT NULL,
    voucher_id     UUID NOT NULL,
    voucher_line_id UUID,
    reference_type VARCHAR(24),
    reference_code VARCHAR(64),
    reference_id   UUID,
    reversal_of_id UUID,
    lineage_hash   TEXT NOT NULL,
    idempotency_key VARCHAR(160),
    created_by     UUID NOT NULL,
    CONSTRAINT chk_ledger_qty_nonzero CHECK (qty_delta <> 0),
    CONSTRAINT uq_ledger_idem UNIQUE NULLS NOT DISTINCT (tenant_id, idempotency_key)
);

CREATE TABLE IF NOT EXISTS stock_balances (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id      UUID NOT NULL,
    warehouse_id   UUID NOT NULL,
    bin_id         UUID,
    sku_id         UUID NOT NULL,
    lot_id         UUID,
    on_hand_qty    NUMERIC(18,6) NOT NULL DEFAULT 0,
    reserved_qty   NUMERIC(18,6) NOT NULL DEFAULT 0,
    available_qty  NUMERIC(18,6) NOT NULL DEFAULT 0,
    -- in_transit_qty is stored on the DESTINATION warehouse balance row (DES-DB §2.2).
    in_transit_qty NUMERIC(18,6) NOT NULL DEFAULT 0,
    incoming_qty   NUMERIC(18,6) NOT NULL DEFAULT 0,
    avco_cost      NUMERIC(18,6),
    stock_value    NUMERIC(18,6),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_balance_available CHECK (available_qty = on_hand_qty - reserved_qty),
    CONSTRAINT chk_balance_nonneg CHECK (reserved_qty >= 0 AND in_transit_qty >= 0 AND incoming_qty >= 0),
    CONSTRAINT uq_balance UNIQUE NULLS NOT DISTINCT (tenant_id, warehouse_id, bin_id, sku_id, lot_id)
);

CREATE TABLE IF NOT EXISTS stock_reservations (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID NOT NULL,
    reservation_no   VARCHAR(40) NOT NULL,
    warehouse_id     UUID NOT NULL,
    sku_id           UUID NOT NULL,
    lot_id           UUID,
    qty_requested    NUMERIC(18,6) NOT NULL CHECK (qty_requested > 0),
    qty_released     NUMERIC(18,6) NOT NULL DEFAULT 0,
    qty_consumed     NUMERIC(18,6) NOT NULL DEFAULT 0,
    reference_type   VARCHAR(24) NOT NULL,
    reference_code   VARCHAR(64),
    reference_id     UUID,
    hold_expires_at  TIMESTAMPTZ,
    status           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    idempotency_key  VARCHAR(160),
    created_by       UUID NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_res_status CHECK (status IN ('ACTIVE','PARTIAL','RELEASED','EXPIRED','CONSUMED')),
    CONSTRAINT chk_res_qty CHECK (qty_released + qty_consumed <= qty_requested),
    CONSTRAINT uq_res_no UNIQUE (tenant_id, reservation_no),
    CONSTRAINT uq_res_idem UNIQUE NULLS NOT DISTINCT (tenant_id, idempotency_key)
);

CREATE TABLE IF NOT EXISTS period_locks (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id         UUID NOT NULL,
    period_month      DATE NOT NULL,
    closed_until      TIMESTAMPTZ NOT NULL,
    closed_by         UUID NOT NULL,
    closed_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    unlocked_at       TIMESTAMPTZ,
    unlock_reason     TEXT,
    unlock_approver_id UUID,
    CONSTRAINT uq_period UNIQUE (tenant_id, period_month)
);

CREATE TABLE IF NOT EXISTS avco_cost_history (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id     UUID NOT NULL,
    sku_id        UUID NOT NULL,
    ledger_id     BIGINT NOT NULL,
    voucher_id    UUID NOT NULL,
    movement_at   TIMESTAMPTZ NOT NULL,
    qty_before    NUMERIC(18,6) NOT NULL,
    cost_before   NUMERIC(18,6),
    qty_delta     NUMERIC(18,6) NOT NULL,
    cost_in       NUMERIC(18,6),
    avco_after    NUMERIC(18,6) NOT NULL,
    value_after   NUMERIC(18,6) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ledger_tenant_posting ON stock_ledger_entries (tenant_id, posting_at DESC);
CREATE INDEX IF NOT EXISTS idx_ledger_card ON stock_ledger_entries (tenant_id, sku_id, warehouse_id, lot_id, posting_at);
CREATE INDEX IF NOT EXISTS idx_ledger_voucher ON stock_ledger_entries (tenant_id, voucher_id);
CREATE INDEX IF NOT EXISTS idx_res_active ON stock_reservations (tenant_id, status, hold_expires_at) WHERE status = 'ACTIVE';
CREATE INDEX IF NOT EXISTS idx_avco_sku ON avco_cost_history (tenant_id, sku_id, movement_at);

-- >>> source: plugins/inventory/migrations/V1.0.2__inventory_vouchers.sql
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

-- >>> source: plugins/inventory/migrations/V1.0.3__inventory_audit_integration.sql
-- Sprint 13 / DES-DB-S13-001 §5 — 4-tier audit, outbox/inbox, form snapshot.
CREATE TABLE IF NOT EXISTS approval_history (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    target_type  VARCHAR(32) NOT NULL,
    target_id    UUID NOT NULL,
    workflow_instance_id UUID,
    step_no      INT NOT NULL,
    actor_id     UUID NOT NULL,
    role_code    VARCHAR(80),
    decision     VARCHAR(16) NOT NULL,
    comment      TEXT,
    decided_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_audit_logs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    entity_type  VARCHAR(40) NOT NULL,
    entity_id    UUID NOT NULL,
    action       VARCHAR(40) NOT NULL,
    before_data  JSONB,
    after_data   JSONB,
    reason       TEXT,
    actor_id     UUID NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_lineage (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    from_type    VARCHAR(32) NOT NULL,
    from_id      UUID,
    to_type      VARCHAR(32) NOT NULL,
    to_id        UUID,
    ledger_id    BIGINT,
    voucher_type VARCHAR(24),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_outbox (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id        UUID NOT NULL,
    event_id         UUID NOT NULL,
    event_type       VARCHAR(64) NOT NULL,
    aggregate_type   VARCHAR(32) NOT NULL,
    aggregate_id     UUID NOT NULL,
    idempotency_key  VARCHAR(160) NOT NULL,
    payload          JSONB NOT NULL,
    status           VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts         INT NOT NULL DEFAULT 0,
    available_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_outbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT uq_outbox_idem UNIQUE (tenant_id, idempotency_key),
    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING','PUBLISHED','FAILED','DEAD'))
);

CREATE TABLE IF NOT EXISTS inventory_inbox (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id       UUID NOT NULL,
    event_id        UUID NOT NULL,
    source_plugin   VARCHAR(40) NOT NULL,
    event_type      VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL,
    payload         JSONB NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    processed_at    TIMESTAMPTZ,
    CONSTRAINT uq_inbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT uq_inbox_idem UNIQUE (tenant_id, source_plugin, idempotency_key)
);

CREATE TABLE IF NOT EXISTS inventory_form_snapshots (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID NOT NULL,
    entity_type   VARCHAR(40) NOT NULL,
    entity_id     UUID NOT NULL,
    form_key      VARCHAR(80) NOT NULL,
    form_version  VARCHAR(32) NOT NULL,
    schema_snapshot JSONB NOT NULL,
    data_snapshot  JSONB NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_form_snapshot UNIQUE (tenant_id, entity_type, entity_id, form_version)
);

CREATE INDEX IF NOT EXISTS idx_audit_entity ON inventory_audit_logs (tenant_id, entity_type, entity_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_lineage_from ON inventory_lineage (tenant_id, from_type, from_id);
CREATE INDEX IF NOT EXISTS idx_lineage_to ON inventory_lineage (tenant_id, to_type, to_id);
CREATE INDEX IF NOT EXISTS idx_outbox_pending ON inventory_outbox (status, available_at) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_inbox_pending ON inventory_inbox (status) WHERE status = 'PENDING';

-- >>> source: plugins/inventory/migrations/V1.0.4__inventory_rls_immutability.sql (RLS block omitted; V12.11 owns RLS)
-- Immutability triggers (DES-DB §0/§5): ledger, audit, approval, lineage are append-only.
CREATE OR REPLACE FUNCTION inv_block_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'inventory immutable table: %', TG_TABLE_NAME
    USING ERRCODE = 'insufficient_privilege';
END; $$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_ledger_no_update ON stock_ledger_entries;
CREATE TRIGGER trg_ledger_no_update BEFORE UPDATE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_ledger_no_delete ON stock_ledger_entries;
CREATE TRIGGER trg_ledger_no_delete BEFORE DELETE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_audit_no_update ON inventory_audit_logs;
CREATE TRIGGER trg_audit_no_update BEFORE UPDATE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_audit_no_delete ON inventory_audit_logs;
CREATE TRIGGER trg_audit_no_delete BEFORE DELETE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_approval_no_update ON approval_history;
CREATE TRIGGER trg_approval_no_update BEFORE UPDATE ON approval_history
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_lineage_no_update ON inventory_lineage;
CREATE TRIGGER trg_lineage_no_update BEFORE UPDATE ON inventory_lineage
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();

-- Negative stock guard (STRICT_BLOCK default; SERIAL always blocked at service layer).
CREATE OR REPLACE FUNCTION inv_guard_negative() RETURNS trigger AS $$
BEGIN
  IF NEW.on_hand_qty < 0 AND NOT EXISTS (
     SELECT 1 FROM public.warehouses w
     WHERE w.id = NEW.warehouse_id AND w.warehouse_type <> 'VIRTUAL_TRANSIT'
       AND w.allow_negative_stock = TRUE
  ) THEN
     RAISE EXCEPTION 'ERR_NEGATIVE_STOCK_BLOCKED' USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END; $$ LANGUAGE plpgsql;
DROP TRIGGER IF EXISTS trg_balance_negative ON stock_balances;
CREATE TRIGGER trg_balance_negative BEFORE INSERT OR UPDATE ON stock_balances
  FOR EACH ROW EXECUTE FUNCTION inv_guard_negative();

-- >>> source: plugins/inventory/migrations/V1.0.5__inventory_seed.sql
-- Sprint 13 / DES-DB-S13-001 §6 — seed.
-- No tenant data, secret or PII is seeded statically. Reason codes and UoM are
-- resolved from catalog/organization read views (never copied into inventory).
-- Voucher prefixes default on warehouses (PN/PX/PC/KK). DEFAULT_BIN is created
-- by the warehouse service when bin_mode='NONE' (depends on tenant). Tenant-level
-- costing / QC / negative-stock defaults live in code configuration, not SQL rows.
SELECT 'inventory seed baseline 1.0' AS inventory_seed_baseline;
