-- =====================================================================
-- Sprint 21 / FEAT-74 / TASK-610
-- Consumer-side retry/DLQ state for cross-plugin write events.
--
-- The transactional outbox (V10.1.0/V10.2.0) covers producer retries. This
-- table covers consumer retries after an event was already published: a
-- target consumer that cannot apply a "form.entity.write.requested" event
-- records attempts/next_attempt_at here, and the retry job reloads the
-- persisted payload instead of depending on Kafka offset replay.
--
-- Tenant isolation:
--   * openerp_app only sees/writes rows of the transaction-local tenant GUC.
--   * openerp_outbox_relay (NOLOGIN) may scan/update every tenant; only the
--     Core retry job assumes it inside a short transaction.
--   * The payload is business data (not secrets); it is protected by the same
--     database access controls as event_outbox and never logged.
--
-- Everything is idempotent: re-running converges table/index/policies/grants.
-- Rollback (manual, only after the retry job is stopped):
--   DROP TABLE IF EXISTS public.event_consumer_retry;
-- =====================================================================

CREATE TABLE IF NOT EXISTS public.event_consumer_retry (
    consumer_group VARCHAR(80) NOT NULL,
    event_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    idempotency_key VARCHAR(160),
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(16) NOT NULL DEFAULT 'RETRY',
    last_error TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (consumer_group, event_id),
    CONSTRAINT chk_event_consumer_retry_status CHECK (status IN ('RETRY', 'DLQ'))
);

CREATE INDEX IF NOT EXISTS idx_event_consumer_retry_due
    ON public.event_consumer_retry (status, next_attempt_at);

CREATE INDEX IF NOT EXISTS idx_event_consumer_retry_tenant
    ON public.event_consumer_retry (tenant_id, updated_at DESC);

COMMENT ON TABLE public.event_consumer_retry IS
    'Consumer-side retry/DLQ state for event-driven cross-plugin writes (TASK-610).';

-- ---------------------------------------------------------------------
-- RLS: tenant sessions are limited to their own rows; the relay role is the
-- only cross-tenant reader used by the Core retry job.
-- ---------------------------------------------------------------------
ALTER TABLE public.event_consumer_retry ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.event_consumer_retry FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        EXECUTE 'DROP POLICY IF EXISTS pol_event_consumer_retry_app ON public.event_consumer_retry';
        EXECUTE 'CREATE POLICY pol_event_consumer_retry_app ON public.event_consumer_retry
                 FOR ALL TO openerp_app
                 USING (tenant_id = public.op_current_tenant())
                 WITH CHECK (tenant_id = public.op_current_tenant())';
        EXECUTE 'GRANT SELECT, INSERT, UPDATE, DELETE ON public.event_consumer_retry TO openerp_app';
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay') THEN
        EXECUTE 'DROP POLICY IF EXISTS pol_event_consumer_retry_relay ON public.event_consumer_retry';
        EXECUTE 'CREATE POLICY pol_event_consumer_retry_relay ON public.event_consumer_retry
                 FOR ALL TO openerp_outbox_relay
                 USING (true)
                 WITH CHECK (true)';
        EXECUTE 'GRANT SELECT, INSERT, UPDATE, DELETE ON public.event_consumer_retry TO openerp_outbox_relay';
    END IF;
END;
$$;
