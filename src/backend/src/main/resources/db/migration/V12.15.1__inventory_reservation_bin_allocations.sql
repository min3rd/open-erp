-- =====================================================================
-- Sprint 15 / carry-over BUG-815 (TASK-824) — bin-aware reservation
-- ADR-S14-002 1.4 §2.2.1 / §13.6; DES-DB-S14-001 1.3 §10.5; DES-ARCH-S14-001 1.3 §11.5
--
-- Additive, nullable column on the existing inventory table:
--   * stock_reservations.bin_allocations JSONB — current allocation array
--     [{"bin_id": "<uuid|null>", "sku_id": "<uuid>", "lot_id": "<uuid|null>",
--       "qty": "<decimal>"}] (decimal as string, sum = remaining held qty;
--     NULL for bin_mode=NONE and legacy rows).
--
-- No backfill; no new table/entity; no change to V12.10.0/V12.11.0.
-- stock_reservations already has ENABLE+FORCE RLS, policy pol_stock_reservations_tenant
-- and table-level grants for openerp_app from V12.11.0 — the new column
-- inherits them, so no new policy/grant is needed.
-- Rollback = deploy previous artifact (nullable column ignored); never DROP COLUMN.
-- Numbered V12.15.1 (below the planned purchasing V12.16.0/V12.17.0).
-- =====================================================================
SET search_path = public;

ALTER TABLE public.stock_reservations
    ADD COLUMN IF NOT EXISTS bin_allocations JSONB;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_res_bin_allocations_array'
          AND conrelid = 'public.stock_reservations'::regclass
    ) THEN
        ALTER TABLE public.stock_reservations
            ADD CONSTRAINT chk_res_bin_allocations_array
            CHECK (bin_allocations IS NULL OR jsonb_typeof(bin_allocations) = 'array');
    END IF;
END $$;

COMMENT ON COLUMN public.stock_reservations.bin_allocations IS
    'Sprint 15 / ADR-S14-002 1.4 §2.2.1 (BUG-815/TASK-824): current bin allocation array [{bin_id, sku_id, lot_id, qty}] (qty decimal string) summing to remaining held qty; NULL for bin_mode=NONE and legacy rows';
