-- =====================================================================
-- Sprint 21 / FEAT-74 / TASK-622
-- Cross-plugin write settlement uniqueness.
--
-- A "form.entity.write.requested" event may be settled exactly once with an
-- "applied" or a "failed" event. The target applier, the Core dispatcher and
-- the ack-timeout job can race; the unique partial index below makes the
-- database the final arbiter:
--   * aggregate_id of the settlement row is the request event id;
--   * only applied/failed rows participate in the index;
--   * a second settlement raises SQLSTATE 23505, which the service maps to
--     409 CROSS_PLUGIN_WRITE_ALREADY_SETTLED (or a duplicate no-op when the
--     same settlement type is retried).
--
-- PostgreSQL 16+. Idempotent: re-running converges the index. The duplicate
-- pre-check fails fast (no index creation) when older data already violates
-- the one-settlement invariant, so the operator can reconcile deliberately
-- instead of silently dropping/overwriting settlement history.
--
-- Rollback (manual, only after the cross-plugin consumer/timeout jobs stopped):
--   DROP INDEX IF EXISTS public.uq_event_outbox_cross_plugin_settlement;
-- =====================================================================

DO $$
DECLARE
    v_duplicates integer;
BEGIN
    SELECT count(*) INTO v_duplicates
    FROM (
        SELECT aggregate_id
        FROM public.event_outbox
        WHERE event_type IN ('form.entity.write.applied', 'form.entity.write.failed')
          AND aggregate_id IS NOT NULL
        GROUP BY aggregate_id
        HAVING count(*) > 1
    ) d;
    IF v_duplicates > 0 THEN
        RAISE EXCEPTION 'CROSS_PLUGIN_WRITE_DUPLICATE_SETTLEMENT_EXISTS count=%', v_duplicates;
    END IF;
END;
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_event_outbox_cross_plugin_settlement
    ON public.event_outbox (aggregate_id)
    WHERE event_type IN ('form.entity.write.applied', 'form.entity.write.failed');

COMMENT ON INDEX public.uq_event_outbox_cross_plugin_settlement IS
    'Sprint 21 / TASK-622: one applied/failed settlement per cross-plugin write request (aggregate_id = request event id).';
