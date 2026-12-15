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
