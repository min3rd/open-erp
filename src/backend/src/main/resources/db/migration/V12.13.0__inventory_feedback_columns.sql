-- =====================================================================
-- Sprint 13 / Rework 5 (2026-12-19) — Inventory feedback columns
-- DES-DB-S13-004 0.1; ADR-S13-008; SOL-S13-003
--
-- Additive, nullable-only columns on existing inventory tables:
--   * warehouses.latitude / longitude / address       (warehouse map location)
--   * warehouse_racks.grid_row                         (rack row order inside zone grid)
--   * warehouse_bins.grid_row / grid_col / grid_level  (2D grid slot inside zone/rack)
--
-- Dữ liệu cũ giữ NULL (fallback danh sách phẳng); không backfill.
-- RLS/policy/grants: bảng đã ENABLE+FORCE RLS + grant table-level ở V12.11.0;
-- cột mới kế thừa, không cần grant/policy mới.
-- Không sửa V12.10.0; không tạo bảng mới; không DDL runtime.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. warehouses — vị trí bản đồ (ADR-S13-008 D2/D5)
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouses
    ADD COLUMN IF NOT EXISTS latitude  NUMERIC(9,6),
    ADD COLUMN IF NOT EXISTS longitude NUMERIC(9,6),
    ADD COLUMN IF NOT EXISTS address   VARCHAR(512);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_latitude_range' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_latitude_range
            CHECK (latitude IS NULL OR (latitude >= -90 AND latitude <= 90));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_longitude_range' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_longitude_range
            CHECK (longitude IS NULL OR (longitude >= -180 AND longitude <= 180));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_coord_pair' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_coord_pair
            CHECK ((latitude IS NULL) = (longitude IS NULL));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_address_length' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_address_length
            CHECK (address IS NULL OR char_length(address) <= 512);
    END IF;
END $$;

COMMENT ON COLUMN public.warehouses.latitude IS
    'Rework 5 / ADR-S13-008: warehouse map latitude (WGS84, -90..90), NULL = no location';
COMMENT ON COLUMN public.warehouses.longitude IS
    'Rework 5 / ADR-S13-008: warehouse map longitude (WGS84, -180..180), paired with latitude';
COMMENT ON COLUMN public.warehouses.address IS
    'Rework 5 / ADR-S13-008: optional display address (<=512 chars), NULL when no location';

-- ---------------------------------------------------------------------
-- 2. warehouse_racks — thứ tự hàng (kệ/dãy) trong lưới của khu
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouse_racks
    ADD COLUMN IF NOT EXISTS grid_row INT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_rack_grid_row' AND conrelid = 'public.warehouse_racks'::regclass
    ) THEN
        ALTER TABLE public.warehouse_racks
            ADD CONSTRAINT chk_rack_grid_row
            CHECK (grid_row IS NULL OR grid_row >= 1);
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_rack_grid_row
    ON public.warehouse_racks (tenant_id, zone_id, grid_row)
    WHERE grid_row IS NOT NULL;

COMMENT ON COLUMN public.warehouse_racks.grid_row IS
    'Rework 5 / DES-DB-S13-004: 1-based rack row inside zone grid, NULL = legacy/non-grid';

-- ---------------------------------------------------------------------
-- 3. warehouse_bins — ô lưới 2 chiều trong khu (grid_row x grid_col)
--    grid_level: dự phòng tầng 3 chiều, R5 luôn NULL
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouse_bins
    ADD COLUMN IF NOT EXISTS grid_row   INT,
    ADD COLUMN IF NOT EXISTS grid_col   INT,
    ADD COLUMN IF NOT EXISTS grid_level INT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_row' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_row
            CHECK (grid_row IS NULL OR grid_row >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_col' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_col
            CHECK (grid_col IS NULL OR grid_col >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_level' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_level
            CHECK (grid_level IS NULL OR grid_level >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_pair' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_pair
            CHECK ((grid_row IS NULL) = (grid_col IS NULL));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_level_coords' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_level_coords
            CHECK (grid_level IS NULL OR (grid_row IS NOT NULL AND grid_col IS NOT NULL));
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_bin_grid_slot
    ON public.warehouse_bins (tenant_id, zone_id, grid_row, grid_col, COALESCE(grid_level, 0))
    WHERE grid_row IS NOT NULL AND grid_col IS NOT NULL AND zone_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_bin_grid_zone
    ON public.warehouse_bins (tenant_id, warehouse_id, zone_id, grid_row, grid_col)
    WHERE grid_row IS NOT NULL;

COMMENT ON COLUMN public.warehouse_bins.grid_row IS
    'Rework 5 / DES-DB-S13-004: 1-based grid row (rack/dãy) inside zone; NULL = legacy flat bin';
COMMENT ON COLUMN public.warehouse_bins.grid_col IS
    'Rework 5 / DES-DB-S13-004: 1-based grid column (ô/tầng) inside rack/row; paired with grid_row';
COMMENT ON COLUMN public.warehouse_bins.grid_level IS
    'Rework 5 / DES-DB-S13-004: reserved optional 3rd level; NULL in v1 2D grid';
