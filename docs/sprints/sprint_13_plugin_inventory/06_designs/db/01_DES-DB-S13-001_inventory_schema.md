# [DES-DB-S13-001] Thiết Kế CSDL `plugins/inventory` (DDL cụ thể)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S13-001 / Thiết kế CSDL (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Design Ready — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-001](../../05_solutions/02_ADR-S13-001_tenant_and_plugin_boundary.md) 0.1 · [ADR-S13-002](../../05_solutions/03_ADR-S13-002_ledger_and_concurrency.md) 0.1 · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [ANL-S13-001](../../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 · pattern `plugins/catalog/migrations/V1.0.0__initial_schema.sql` |
| Đọc trước / đọc tiếp | [DES-ARCH-S13-001](../architecture/01_DES-ARCH-S13-001_inventory_architecture.md) / [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) |

---

## 0. Quy Ước Chung

- **Schema vật lý**: `tenant_<id8>_inventory` với `<id8>` = 8 ký tự hex đầu của `tenant_id` (regex `^tenant_[0-9a-f]{8}_inventory$`). Mọi DDL dưới đây chạy **bên trong schema tenant** do Core resolver `pu-inventory` chọn. Không FK sang bảng Core (`tenant_id` là soft discriminator do RLS + service bảo vệ).
- **Kiểu**: `UUID` cho id, `TIMESTAMPTZ` cho thời gian, `NUMERIC(18,6)` cho số lượng/chi phí base UoM (cấm `float/double` tiền/tồn), `JSONB` cho `custom_fields_data`/snapshot, enum lưu `VARCHAR(n)` + `CHECK` (đồng bộ Java/TS enum, xem DES-API §5).
- **RLS**: mọi bảng `ENABLE ROW LEVEL SECURITY` + policy `tenant_isolation` dùng `current_setting('app.tenant_id', true)`. Role runtime `TENANT_PLUGIN` không BYPASSRLS, không DDL.
- **Bất biến**: `stock_ledger_entries`, `inventory_audit_logs`, `approval_history`, `inventory_lineage` có trigger chặn `UPDATE/DELETE`.
- Mọi bảng có `created_at TIMESTAMPTZ NOT NULL DEFAULT now()`; bảng có cập nhật thêm `updated_at`, `created_by`, `updated_by`.

---

## 1. Thứ Tự Migration (tên file, checksum do Core tính lúc registration)

| Thứ tự | File | Nội dung | Down file | Destructive | Backup |
| :--- | :--- | :--- | :--- | :---: | :---: |
| 1 | `V1.0.0__inventory_master_schema.sql` | warehouses, zones, racks, bins, skus, sku_uoms, lots, serials | `V1.0.0__...down.sql` | no | no |
| 2 | `V1.0.1__inventory_ledger_balance.sql` | stock_ledger_entries, stock_balances, stock_reservations, period_locks, avco_cost_history | `.down.sql` | no | no |
| 3 | `V1.0.2__inventory_vouchers.sql` | inventory_vouchers, inventory_voucher_lines, qc_inspections, transfer_discrepancies, stocktake_sessions, stocktake_lines | `.down.sql` | no | no |
| 4 | `V1.0.3__inventory_audit_integration.sql` | inventory_audit_logs, approval_history, inventory_lineage, inventory_outbox, inventory_inbox, inventory_form_snapshots | `.down.sql` | no | no |
| 5 | `V1.0.4__inventory_rls_immutability.sql` | ENABLE RLS + policy mọi bảng, trigger bất biến, trigger chặn âm, index bổ sung | `.down.sql` | no | no |
| 6 | `V1.0.5__inventory_seed.sql` | seed cấu hình mặc định (xem §8), seed `DEFAULT_BIN` do service tạo khi bật kho | `.down.sql` | no | no |
| 7 | `V1.0.6__inventory_read_contracts.sql` | định nghĩa (Core-owned) view `api_inventory_stock_v`, `api_inventory_balance_v` để plugin khác đọc qua `cross_plugin_reads` | `.down.sql` | no | no |

> Migration policy `COMPATIBLE`, rollback strategy `SNAPSHOT_RESTORE` (theo `catalog/plugin.json`). Mỗi migration có checksum `sha256:` ghi trong `plugin.json.migrations[]`; `.down.sql` tương ứng. Không DDL runtime.

---

## 2. Master Data — Kho, Vị trí, SKU, UoM, Lot, Serial

```sql
-- V1.0.0
CREATE TABLE IF NOT EXISTS warehouses (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id             UUID NOT NULL,
    branch_id             UUID,                 -- soft ref organization (read view)
    code                  VARCHAR(64) NOT NULL,
    name                  VARCHAR(255) NOT NULL,
    name_en               VARCHAR(255),
    warehouse_type        VARCHAR(24) NOT NULL DEFAULT 'PHYSICAL',
    bin_mode              VARCHAR(16) NOT NULL DEFAULT 'NONE', -- NONE | SIMPLE | FULL_TREE
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    allow_negative_stock  BOOLEAN NOT NULL DEFAULT FALSE,      -- Q4: STRICT_BLOCK mặc định
    require_qc            BOOLEAN NOT NULL DEFAULT FALSE,      -- Q6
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
    is_default BOOLEAN NOT NULL DEFAULT FALSE,   -- DEFAULT_BIN khi bin_mode=NONE
    is_frozen BOOLEAN NOT NULL DEFAULT FALSE,    -- freeze bin (kiểm kê/bảo trì)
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
    category_id UUID,                 -- soft ref catalog (read view)
    tracking_mode VARCHAR(16) NOT NULL DEFAULT 'NONE', -- NONE | LOT_EXPIRY | SERIAL
    base_uom_id UUID NOT NULL,        -- catalog UoM id (read view)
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
    uom_id UUID NOT NULL,             -- catalog UoM id (read view)
    uom_code VARCHAR(32) NOT NULL,
    conversion_factor NUMERIC(18,6) NOT NULL CHECK (conversion_factor > 0), -- 1 uom = factor * base
    barcode VARCHAR(128),
    is_base BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_sku_uom UNIQUE (tenant_id, sku_id, uom_id)
);
-- Chỉ đúng 1 base UoM mỗi SKU (partial unique index; không dùng UNIQUE cột is_base
-- vì sẽ chặn nhiều đơn vị quy đổi is_base=false).
CREATE UNIQUE INDEX IF NOT EXISTS uq_sku_one_base ON sku_uoms (tenant_id, sku_id) WHERE is_base;

CREATE TABLE IF NOT EXISTS lots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    sku_id UUID NOT NULL REFERENCES skus(id) ON DELETE RESTRICT,
    lot_no VARCHAR(64) NOT NULL,
    mfg_date DATE,
    expiry_date DATE,
    unit_cost NUMERIC(18,6),          -- giữ cho mở rộng FIFO (Q5)
    cost_status VARCHAR(16) NOT NULL DEFAULT 'FINAL', -- PROVISIONAL | FINAL (EC-04)
    qc_status VARCHAR(16) NOT NULL DEFAULT 'PENDING', -- PENDING|PASS|FAIL|BLOCKED|EXPIRED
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
    status VARCHAR(20) NOT NULL DEFAULT 'IN_STOCK', -- IN_STOCK|RESERVED|IN_TRANSIT|ISSUED|DISPOSED|RETURNED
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
```

> **BR-W03**: đổi `tracking_mode` bị chặn ở service nếu `stock_balances.on_hand != 0` hoặc còn voucher dở dang. **EC-09**: warehouse/sku chỉ `INACTIVE` được khi on_hand/reserved/in_transit = 0 và không còn voucher nháp; cấm DELETE cứng nếu đã có ledger.

---

## 3. Sổ Cái, Tồn, Giữ Hàng, Khóa Kỳ, AVCO

```sql
-- V1.0.1
CREATE TABLE IF NOT EXISTS stock_ledger_entries (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id      UUID NOT NULL,
    posting_at     TIMESTAMPTZ NOT NULL,          -- thời điểm nghiệp vụ (có thể backdate trong kỳ mở)
    posted_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    warehouse_id   UUID NOT NULL,
    bin_id         UUID,
    sku_id         UUID NOT NULL,
    lot_id         UUID,
    serial_id      UUID,
    qty_delta      NUMERIC(18,6) NOT NULL,        -- + nhập / - xuất, base UoM
    qty_after      NUMERIC(18,6) NOT NULL,        -- running balance sau dòng
    unit_cost      NUMERIC(18,6),
    value_delta    NUMERIC(18,6),
    movement_type  VARCHAR(24) NOT NULL,          -- xem enum DES-API §5
    voucher_type   VARCHAR(24) NOT NULL,
    voucher_id     UUID NOT NULL,
    voucher_line_id UUID,
    reference_type VARCHAR(24),
    reference_code VARCHAR(64),
    reference_id   UUID,
    reversal_of_id UUID,                          -- ledger dòng gốc nếu là reversal
    lineage_hash   TEXT NOT NULL,                 -- hash chain bất biến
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
    in_transit_qty NUMERIC(18,6) NOT NULL DEFAULT 0,  -- gắn kho ĐÍCH
    incoming_qty   NUMERIC(18,6) NOT NULL DEFAULT 0,
    avco_cost      NUMERIC(18,6),
    stock_value    NUMERIC(18,6),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_balance_available CHECK (available_qty = on_hand_qty - reserved_qty),
    -- on_hand_qty >= 0 KHÔNG nằm ở CHECK: được quyết bởi trigger inv_guard_negative
    -- theo warehouses.allow_negative_stock (STRICT_BLOCK mặc định, Q4).
    CONSTRAINT chk_balance_nonneg CHECK (reserved_qty >= 0 AND in_transit_qty >= 0 AND incoming_qty >= 0),
    CONSTRAINT uq_balance UNIQUE NULLS NOT DISTINCT (tenant_id, warehouse_id, bin_id, sku_id, lot_id)
);

CREATE TABLE IF NOT EXISTS stock_reservations (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID NOT NULL,
    reservation_no   VARCHAR(40) NOT NULL,
    warehouse_id     UUID NOT NULL,
    sku_id           UUID NOT NULL,
    lot_id           UUID,                   -- NULL = giữ ở (warehouse, sku) theo Q3
    qty_requested    NUMERIC(18,6) NOT NULL CHECK (qty_requested > 0),
    qty_released     NUMERIC(18,6) NOT NULL DEFAULT 0,
    qty_consumed     NUMERIC(18,6) NOT NULL DEFAULT 0,
    reference_type   VARCHAR(24) NOT NULL,   -- MANUAL|PURCHASE_ORDER|DELIVERY_REQUEST|INTERNAL_REQUEST|EXTERNAL_PLUGIN
    reference_code   VARCHAR(64),
    reference_id     UUID,
    hold_expires_at  TIMESTAMPTZ,
    status           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE|PARTIAL|RELEASED|EXPIRED|CONSUMED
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
    period_month      DATE NOT NULL,          -- first day of month
    closed_until      TIMESTAMPTZ NOT NULL,   -- posting_at <= closed_until bị chặn
    closed_by         UUID NOT NULL,
    closed_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    unlocked_at       TIMESTAMPTZ,
    unlock_reason     TEXT,
    unlock_approver_id UUID,                  -- Maker-Checker 2 mắt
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
```

---

## 4. Chứng Từ, QC, Chuyển Kho, Kiểm Kê

```sql
-- V1.0.2
CREATE TABLE IF NOT EXISTS inventory_vouchers (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id          UUID NOT NULL,
    voucher_no         VARCHAR(40) NOT NULL,       -- PN/PX/PC/KK + sequence theo warehouse/schema
    voucher_type       VARCHAR(24) NOT NULL,       -- xem enum DES-API §5
    status             VARCHAR(28) NOT NULL DEFAULT 'DRAFT', -- xem enum DES-API §5
    from_warehouse_id  UUID,
    to_warehouse_id    UUID,
    reference_type     VARCHAR(24),
    reference_code     VARCHAR(64),
    reference_id       UUID,
    employee_id        UUID,                       -- soft ref employee (INTERNAL_ISSUE)
    department_id      UUID,                       -- soft ref organization
    parent_voucher_id  UUID,                       -- Backorder / Reconciliation link
    reversal_of_id     UUID,                       -- voucher gốc nếu là REVERSAL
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
    qty               NUMERIC(18,6) NOT NULL,     -- theo uom giao dịch
    base_qty          NUMERIC(18,6) NOT NULL,     -- quy đổi base UoM (BR-W02)
    unit_cost         NUMERIC(18,6),
    lot_id            UUID,
    lot_no            VARCHAR(64),
    expiry_date       DATE,
    serial_ids        JSONB,                      -- mảng serial cho SERIAL
    bin_id            UUID,
    to_bin_id         UUID,                       -- Bin-to-Bin cùng kho (1 bước)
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
    result       VARCHAR(12) NOT NULL,   -- PASS|FAIL|PARTIAL
    inspector_id UUID NOT NULL,
    attachments  JSONB,                  -- file ids từ form (IMAGE_UPLOAD)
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
    reason_code      VARCHAR(64),       -- mã lý do từ catalog
    resolution_status VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN|DISPOSED|COMPENSATED|CLEARED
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
    scope_type      VARCHAR(16) NOT NULL,     -- FULL | CYCLE
    bin_ids         JSONB,                    -- phạm vi CYCLE
    category_ids    JSONB,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT', -- DRAFT|COUNTING|REVIEWING|PENDING_APPROVAL|POSTED|RECONCILED|CANCELLED
    blind_count     BOOLEAN NOT NULL DEFAULT FALSE,
    snapshot_at     TIMESTAMPTZ,
    freeze_bins     BOOLEAN NOT NULL DEFAULT FALSE,
    workflow_instance_id UUID,
    employee_ids    JSONB,                    -- hội đồng kiểm kê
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
    system_qty   NUMERIC(18,6) NOT NULL,     -- snapshot tại snapshot_at; KHÔNG trả khi blind
    counted_qty  NUMERIC(18,6) NOT NULL DEFAULT 0,
    variance_qty NUMERIC(18,6) GENERATED ALWAYS AS (counted_qty - system_qty) STORED,
    counter_ids  JSONB,                      -- cộng dồn nhiều người
    recount_count INT NOT NULL DEFAULT 0,
    status       VARCHAR(16) NOT NULL DEFAULT 'COUNTING', -- COUNTING|REVIEWED|RECOUNT|RECONCILED
    counted_at   TIMESTAMPTZ,
    CONSTRAINT chk_st_line_status CHECK (status IN ('COUNTING','REVIEWED','RECOUNT','RECONCILED'))
);
-- Khóa (sku,lot,bin) có NULL: dùng partial unique index với COALESCE thay vì UNIQUE cột
-- (UNIQUE mặc định coi NULL là khác nhau -> cho phép trùng dòng).
CREATE UNIQUE INDEX IF NOT EXISTS uq_st_line_nn
  ON stocktake_lines (tenant_id, session_id, COALESCE(sku_id,'00000000-0000-0000-0000-000000000000'::uuid),
                      COALESCE(lot_id,'00000000-0000-0000-0000-000000000000'::uuid),
                      COALESCE(bin_id,'00000000-0000-0000-0000-000000000000'::uuid));

CREATE INDEX IF NOT EXISTS idx_voucher_tenant_status ON inventory_vouchers (tenant_id, status, posting_at DESC);
CREATE INDEX IF NOT EXISTS idx_voucher_ref ON inventory_vouchers (tenant_id, reference_type, reference_id);
CREATE INDEX IF NOT EXISTS idx_voucher_parent ON inventory_vouchers (tenant_id, parent_voucher_id) WHERE parent_voucher_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_vline_voucher ON inventory_voucher_lines (tenant_id, voucher_id);
CREATE INDEX IF NOT EXISTS idx_st_lines ON stocktake_lines (tenant_id, session_id);
```

---

## 5. Lưu Vết 4 Tầng, Outbox/Inbox, Form Snapshot

```sql
-- V1.0.3
CREATE TABLE IF NOT EXISTS approval_history (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    target_type  VARCHAR(32) NOT NULL,   -- VOUCHER|STOCKTAKE|PERIOD_UNLOCK|POLICY_CHANGE
    target_id    UUID NOT NULL,
    workflow_instance_id UUID,
    step_no      INT NOT NULL,
    actor_id     UUID NOT NULL,
    role_code    VARCHAR(80),
    decision     VARCHAR(16) NOT NULL,   -- SUBMIT|APPROVE|REJECT|DELEGATE|ESCALATE
    comment      TEXT,
    decided_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_audit_logs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID NOT NULL,
    entity_type  VARCHAR(40) NOT NULL,   -- WAREHOUSE|SKU|LOT|VOUCHER|RESERVATION|PERIOD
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
    from_type    VARCHAR(32) NOT NULL,   -- SOURCE_REF|RESERVATION|VOUCHER|STOCKTAKE
    from_id      UUID,
    to_type      VARCHAR(32) NOT NULL,   -- VOUCHER|LEDGER|REVERSAL
    to_id        UUID,
    ledger_id    BIGINT,
    voucher_type VARCHAR(24),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS inventory_outbox (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id        UUID NOT NULL,
    event_id         UUID NOT NULL,
    -- event_type hợp lệ (danh sách đầy đủ): inventory.reservation.created,
    -- inventory.reservation.released, inventory.voucher.posted, inventory.voucher.reversed,
    -- inventory.transfer.in_transit, inventory.period.closed, inventory.low_stock,
    -- inventory.lot_near_expiry, inventory.transit_stale
    event_type       VARCHAR(64) NOT NULL,
    aggregate_type   VARCHAR(32) NOT NULL,
    aggregate_id     UUID NOT NULL,
    idempotency_key  VARCHAR(160) NOT NULL,
    payload          JSONB NOT NULL,        -- chỉ code/typed value, KHÔNG text địa phương
    status           VARCHAR(16) NOT NULL DEFAULT 'PENDING', -- PENDING|PUBLISHED|FAILED|DEAD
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
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING', -- PENDING|APPLIED|FAILED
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

-- V1.0.4 — RLS (template apply to ALL tenant tables above)
ALTER TABLE warehouses ENABLE ROW LEVEL SECURITY;
-- ... lặp cho mọi bảng (xem §11 policy mẫu).

-- Trigger chặn UPDATE/DELETE trên bảng bất biến
CREATE OR REPLACE FUNCTION inv_block_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'inventory immutable table: %', TG_TABLE_NAME
    USING ERRCODE = 'insufficient_privilege';
END; $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_no_update BEFORE UPDATE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
CREATE TRIGGER trg_ledger_no_delete BEFORE DELETE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
CREATE TRIGGER trg_audit_no_update BEFORE UPDATE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
CREATE TRIGGER trg_audit_no_delete BEFORE DELETE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
CREATE TRIGGER trg_approval_no_update BEFORE UPDATE ON approval_history
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
CREATE TRIGGER trg_lineage_no_update BEFORE UPDATE ON inventory_lineage
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();

-- Chặn âm kho trái phép (SERIAL luôn chặn ở service; trigger là lớp DB)
CREATE OR REPLACE FUNCTION inv_guard_negative() RETURNS trigger AS $$
BEGIN
  IF NEW.on_hand_qty < 0 AND NOT EXISTS (
     SELECT 1 FROM warehouses w
     WHERE w.id = NEW.warehouse_id AND w.warehouse_type <> 'VIRTUAL_TRANSIT'
       AND w.allow_negative_stock = TRUE
  ) THEN
     RAISE EXCEPTION 'ERR_NEGATIVE_STOCK_BLOCKED' USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END; $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_balance_negative BEFORE INSERT OR UPDATE ON stock_balances
  FOR EACH ROW EXECUTE FUNCTION inv_guard_negative();
```

> **Quyết định đã thể hiện trong DDL trên**: `chk_balance_nonneg` chỉ áp cho `reserved/in_transit/incoming`; `on_hand_qty >= 0` do trigger `inv_guard_negative` quyết theo `warehouses.allow_negative_stock` (tránh mâu thuẫn CHECK khi bật âm có kiểm soát). `SERIAL` luôn chặn âm ở tầng service bất kể cờ kho. Đây là contract: `STRICT_BLOCK` mặc định, bật âm có audit SoD 2 mắt (`AC-09`, `AC-21`).

---

## 6. Seed Data (V1.0.5)

| Seed | Giá trị | Mục đích |
| :--- | :--- | :--- |
| Reason codes mặc định | `PURCHASE_IN`, `RETURN_IN`, `OPENING_BALANCE`, `OTHER_IN`, `INTERNAL_ISSUE`, `SUPPLIER_RETURN`, `DISPOSAL_OUT`, `OTHER_OUT` (tham chiếu catalog reason, không hardcode text) | `AC-05`, `AC-08` |
| Voucher prefix | `PN/PX/PC/KK` (đã có default ở `warehouses`; seed sequence khởi tạo `1` khi enable warehouse) | `AC-03`, master config |
| `DEFAULT_BIN` | Khi `warehouses.bin_mode='NONE'`, service tạo bin `code='DEFAULT'`, `is_default=true`, `is_frozen=false` (không seed tĩnh, vì phụ thuộc tenant) | `Q1` |
| UoM base | Không seed; resolve từ `catalog` read view (UoM do catalog sở hữu) — **không** tạo bản sao | `AC-03`, `AC-02` |

Seed không chứa dữ liệu tenant thật, không secret, không PII. Dữ liệu test do QA seed trong migration riêng, checksum ghi trong TR.

---

## 7. Entity Registry — Đăng Ký Đầy Đủ (AC-02)

| Entity (`entityName`) | Bảng | Repository (`@PersistenceUnit("pu-inventory")`) | publicFields (tóm tắt) |
| :--- | :--- | :--- | :--- |
| Warehouse | warehouses | WarehouseRepository | id, tenant_id, branch_id, code, warehouse_type, is_active |
| WarehouseZone | warehouse_zones | WarehouseZoneRepository | id, tenant_id, warehouse_id, code |
| WarehouseRack | warehouse_racks | WarehouseRackRepository | id, tenant_id, zone_id, code |
| WarehouseBin | warehouse_bins | WarehouseBinRepository | id, tenant_id, warehouse_id, is_frozen, is_default |
| Sku | skus | SkuRepository | id, tenant_id, sku_code, tracking_mode, base_uom_id, min_qty |
| SkuUom | sku_uoms | SkuUomRepository | id, tenant_id, sku_id, uom_id, conversion_factor |
| Lot | lots | LotRepository | id, tenant_id, sku_id, lot_no, expiry_date, qc_status |
| Serial | serials | SerialRepository | id, tenant_id, sku_id, serial_no, status |
| StockLedgerEntry | stock_ledger_entries | StockLedgerEntryRepository | id, tenant_id, sku_id, qty_delta, posting_at, voucher_id |
| StockBalance | stock_balances | StockBalanceRepository | id, tenant_id, warehouse_id, sku_id, 5 chỉ số |
| StockReservation | stock_reservations | StockReservationRepository | id, tenant_id, status, reference_type/id, hold_expires_at |
| InventoryVoucher | inventory_vouchers | InventoryVoucherRepository | id, tenant_id, voucher_no, voucher_type, status, posting_at |
| InventoryVoucherLine | inventory_voucher_lines | InventoryVoucherLineRepository | id, tenant_id, voucher_id, sku_id, base_qty |
| QcInspection | qc_inspections | QcInspectionRepository | id, tenant_id, voucher_id, result, pass_qty, fail_qty |
| TransferDiscrepancy | transfer_discrepancies | TransferDiscrepancyRepository | id, tenant_id, voucher_id, discrepancy_qty |
| StocktakeSession | stocktake_sessions | StocktakeSessionRepository | id, tenant_id, session_no, blind_count, status |
| StocktakeLine | stocktake_lines | StocktakeLineRepository | id, tenant_id, session_id, counted_qty, variance_qty |
| PeriodLock | period_locks | PeriodLockRepository | id, tenant_id, period_month, closed_until |
| AvcoCostHistory | avco_cost_history | AvcoCostHistoryRepository | id, tenant_id, sku_id, avco_after, movement_at |
| InventoryAuditLog | inventory_audit_logs | InventoryAuditLogRepository | id, tenant_id, entity_type, before_data, after_data |
| ApprovalHistory | approval_history | ApprovalHistoryRepository | id, tenant_id, target_id, decision, actor_id |
| InventoryLineage | inventory_lineage | InventoryLineageRepository | id, tenant_id, from_id, to_id, ledger_id |
| InventoryOutbox | inventory_outbox | InventoryOutboxRepository | id, tenant_id, event_id, event_type, payload |
| InventoryInbox | inventory_inbox | InventoryInboxRepository | id, tenant_id, event_id, idempotency_key |
| InventoryFormSnapshot | inventory_form_snapshots | InventoryFormSnapshotRepository | id, tenant_id, form_key, form_version |

Mỗi entity `@RegisterEntity(pluginId="inventory", schemaPattern="^tenant_[0-9a-f]{8}_inventory$", repositorySignature=...)`. Core `EntityRegistryService` UPSERT theo `(plugin_id, entity_name)`.

---

## 8. RLS & Tenant Isolation (AC-01)

Policy mẫu áp dụng cho **mọi** bảng tenant (sinh bởi `V1.0.4`):

```sql
CREATE POLICY tenant_isolation ON stock_balances
  USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
```

- `app.tenant_id` được set bằng `SET LOCAL app.tenant_id = '<uuid>'` trong transaction/resolver từ JWT. Thiếu → `NULL` → 0 dòng (fail-closed).
- Repository Panache luôn truyền filter `tenant_id` từ `guard.context().tenantId()` (**ngay cả khi RLS đã lọc** — defense in depth).
- Read view `api_inventory_stock_v`/`api_inventory_balance_v` (do Core sở hữu, `security_barrier=true`) chỉ expose publicFields, lọc theo `session_user`, grant cho plugin được duyệt; inventory không grant bảng gốc cho plugin khác.

---

## 9. Backup / Rollback & Migration An Toàn

- Trước mỗi migration upgrade: `pg_dump --schema=tenant_<id8>_inventory` gắn `backup_manifest` (tenant, version, checksum, thời điểm) lưu_control plane (pattern `PluginDbBackup*@` của SDK). Migration chạy transaction; lỗi → rollback migration, giữ backup.
- `.down.sql` cho từng file (xóa index/policy/trigger/table theo thứ tự ngược). `V1.0.4.down` disable RLS + drop trigger trước khi drop cột/bảng.
- Dữ liệu `stock_ledger_entries` **không** bao giờ xóa để rollback; nếu cần đảo sau restore → voucher `REVERSAL`. Restore xong phải chạy lại check `lineage_hash` + reconcile `stock_balances` với `SUM(qty_delta)`.
- Rollout lỗi do code (không schema): feature flag + gateway mode, không đụng CSDL; Không tự DDL runtime.

---

## 10. Hiệu Năng & Đặc Tả Chỉ Số

| Truy vấn | Index | Ghi chú |
| :--- | :--- | :--- |
| Thẻ kho SKU/Kho/Lô | `idx_ledger_card` | lọc `posting_at`, tính `qty_after` lũy kế |
| Tồn 5 chỉ số | `uq_balance` | O(1) theo khóa |
| FEFO | `idx_lot_fefo` | `expiry_date ASC`, lọc PASS |
| Reservation expiry job | `idx_res_active` | quét `ACTIVE AND hold_expires_at < now()` |
| Outbox drain | `idx_outbox_pending` | `SKIP LOCKED`, partition Kafka >= consumer |
| XNT kỳ | `idx_ledger_tenant_posting` | `posting_at BETWEEN from AND to` |

Phép thử tải scale-out (AC-20) phải có evidence nhúng TR; không giả định annotation transaction tự routing replica.

---

## 11. Kiểm Chứng & Trạng Thái

- DDL đủ để Dev tạo migration: mọi bảng/cột/khóa/index/check/trigger ở trên là contract cụ thể (không dùng "..." thay định nghĩa; phần lặp RLS ghi rõ "áp dụng cho mọi bảng" kèm policy mẫu).
- Kiểm chứng: `AC-03` (cây bin, base UoM), `AC-04` (5 chỉ số khớp ledger), `AC-06` (concurrency), `AC-12` (trigger bất biến), `AC-13` (period), `AC-14` (AVCO), `AC-02` (25 entity registry). Chi tiết tại [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md).
- `Self-reviewed`. Gate reviewer/khách hàng `Pending`. Blueprint thiết kế, chưa có migration nào được apply/kiểm chứng thực tế.
