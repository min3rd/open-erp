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
