-- =====================================================================
-- Open-ERP Sprint 17: Accounting Hardening (REV-S17-002 Remediation)
-- Forward migration — preserves V12.18.0 checksum on existing DBs.
-- Fixes:
--   Critical #1: Tenant check + REVOKE PUBLIC + no GUC hijack in
--                public.fn_acc_delete_demo_append_only(uuid)
--   Medium #12:  Composite unique index (tenant_id, event_id) on acc_inbox_events
--   Medium #18:  Covering indexes + chk_acc_offset_diff_items constraint
-- =====================================================================

-- 1. Harden SECURITY DEFINER demo cleanup function (Critical #1)
CREATE OR REPLACE FUNCTION public.fn_acc_delete_demo_append_only(p_tenant uuid)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    v_ctx uuid;
    v_tbl text;
    v_append text[] := ARRAY[
        'acc_journal_lines', 'acc_ar_ap_allocations',
        'acc_approval_logs', 'acc_field_audit_diffs', 'acc_document_lineage'
    ];
BEGIN
    IF p_tenant IS NULL THEN
        RAISE EXCEPTION 'tenant_id is required for accounting demo cleanup';
    END IF;
    v_ctx := public.op_current_tenant();
    IF v_ctx IS NULL OR p_tenant IS DISTINCT FROM v_ctx THEN
        RAISE EXCEPTION 'Tenant mismatch for accounting demo cleanup';
    END IF;

    PERFORM set_config('app.acc_demo_reset', 'true', true);
    BEGIN
        FOREACH v_tbl IN ARRAY v_append LOOP
            EXECUTE format('DELETE FROM public.%I WHERE tenant_id = $1 AND is_demo_data = TRUE', v_tbl)
                USING p_tenant;
        END LOOP;
    EXCEPTION WHEN OTHERS THEN
        PERFORM set_config('app.acc_demo_reset', 'false', true);
        RAISE;
    END;
    PERFORM set_config('app.acc_demo_reset', 'false', true);
END;
$$;

REVOKE ALL ON FUNCTION public.fn_acc_delete_demo_append_only(uuid) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT EXECUTE ON FUNCTION public.fn_acc_delete_demo_append_only(uuid) TO openerp_app;
    END IF;
END
$$;

-- 2. Composite tenant + event uniqueness on inbox events (Medium #12)
CREATE UNIQUE INDEX IF NOT EXISTS uq_acc_inbox_tenant_event
    ON public.acc_inbox_events (tenant_id, event_id);

-- 3. Prevent self-offsetting the same open item (Medium #18)
ALTER TABLE public.acc_ar_ap_offset_lines DROP CONSTRAINT IF EXISTS chk_acc_offset_diff_items;
ALTER TABLE public.acc_ar_ap_offset_lines
    ADD CONSTRAINT chk_acc_offset_diff_items CHECK (ar_item_id <> ap_item_id);

-- 4. Covering query indexes (Medium #18)
CREATE INDEX IF NOT EXISTS idx_acc_je_tenant_period_status
    ON public.acc_journal_entries (tenant_id, period_key, status);

CREATE INDEX IF NOT EXISTS idx_acc_bank_lines_tenant_acct_status
    ON public.acc_bank_statement_lines (tenant_id, bank_account_id, match_status, tx_date);

CREATE INDEX IF NOT EXISTS idx_acc_vat_tenant_date_dir
    ON public.acc_vat_invoices (tenant_id, invoice_date, direction);
