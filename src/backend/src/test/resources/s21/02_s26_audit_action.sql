-- =====================================================================
-- Sprint 21 — S-26 audit action verification (DES-DB 0.8 §3.5, DES-API 0.8
-- §14.3/V-API-33, ADR-002 0.8 §2.10) on real PostgreSQL 16.16.
--
-- Runs after: 00_fixture_baseline.sql -> V10.0.0 -> V11.0.0 (twice).
-- Database:   disposable s21_dev_s26 (never openerp_dev/openerp_test).
-- Roles:      disposable s21s26_* created by run_s26_db_checks.sh, plus the
--             real openerp_app/openerp_migrator/openerp_verifier grants that
--             V11.0.0 installs.
--
-- Every assertion raises on failure; the harness stops on the first error.
-- =====================================================================

\set ON_ERROR_STOP on
\pset pager off
\echo 'S26_BEGIN audit action verification'

-- ---------------------------------------------------------------------
-- 1. Migration shape: action varchar(64) and the full CHECK list
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_len integer;
    v_def text;
    v_action text;
BEGIN
    SELECT c.character_maximum_length
      INTO v_len
      FROM information_schema.columns c
     WHERE c.table_schema = 'core_meta'
       AND c.table_name = 'plugin_db_audit'
       AND c.column_name = 'action';
    IF v_len IS DISTINCT FROM 64 THEN
        RAISE EXCEPTION 'S26_ACTION_WIDTH_FAIL: expected 64, got %', coalesce(v_len::text, '<null>');
    END IF;

    SELECT pg_get_constraintdef(pc.oid)
      INTO v_def
      FROM pg_constraint pc
      JOIN pg_class t ON t.oid = pc.conrelid
      JOIN pg_namespace n ON n.oid = t.relnamespace
     WHERE n.nspname = 'core_meta'
       AND t.relname = 'plugin_db_audit'
       AND pc.conname = 'plugin_db_audit_action_check';
    IF v_def IS NULL THEN
        RAISE EXCEPTION 'S26_ACTION_CHECK_MISSING';
    END IF;

    FOREACH v_action IN ARRAY ARRAY[
        'RESTORE_CONTRACT_VIEW_DROP',
        'RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED'
    ] LOOP
        IF position(v_action IN v_def) = 0 THEN
            RAISE EXCEPTION 'S26_ACTION_CHECK_MISSING_VALUE: %', v_action;
        END IF;
    END LOOP;

    IF length('RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED') <> 41 THEN
        RAISE EXCEPTION 'S26_LONGEST_ACTION_LENGTH_UNEXPECTED';
    END IF;
END
$$;
\echo 'S26_ACTION_WIDTH_AND_CHECK=PASS'

-- ---------------------------------------------------------------------
-- 2. Disposable s21s26_* roles: production-equivalent audit grants/policies
--    (same privileges as openerp_app/migrator/verifier; the roles themselves
--    are created and dropped by run_s26_db_checks.sh)
-- ---------------------------------------------------------------------
GRANT USAGE ON SCHEMA core_meta
    TO s21s26_app, s21s26_migrator, s21s26_verifier;
GRANT SELECT, INSERT ON core_meta.plugin_db_audit
    TO s21s26_app, s21s26_migrator, s21s26_verifier;
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO s21s26_app, s21s26_migrator, s21s26_verifier;

DROP POLICY IF EXISTS pol_s21s26_app ON core_meta.plugin_db_audit;
CREATE POLICY pol_s21s26_app ON core_meta.plugin_db_audit
    FOR ALL TO s21s26_app USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_s21s26_migrator ON core_meta.plugin_db_audit;
CREATE POLICY pol_s21s26_migrator ON core_meta.plugin_db_audit
    FOR ALL TO s21s26_migrator USING (true) WITH CHECK (true);
DROP POLICY IF EXISTS pol_s21s26_verifier ON core_meta.plugin_db_audit;
CREATE POLICY pol_s21s26_verifier ON core_meta.plugin_db_audit
    FOR ALL TO s21s26_verifier USING (true) WITH CHECK (true);

-- ---------------------------------------------------------------------
-- 3. Insert all three S-26 actions as app (rc=0), especially the 41-char one
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE s21s26_app;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id, detail)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_DROP', 's21s26_app', 's26-trace-app-drop',
     '{"view_name":"api_employee_identity_v","contract_name":"employee_identity"}'::jsonb),
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_REPROVISION', 's21s26_app', 's26-trace-app-reprovision',
     '{"view_name":"api_employee_identity_v","contract_name":"employee_identity"}'::jsonb),
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED', 's21s26_app', 's26-trace-app-skipped',
     '{"error_code":"PLUGIN_DB_RESTORE_FAILED","restore_run_id":"b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2"}'::jsonb)
RETURNING id, action, length(action) AS action_len;
COMMIT;
\echo 'S26_APP_INSERT_THREE_ACTION=PASS'

-- 4. Unknown action still violates the CHECK (append-only list, no free text)
BEGIN;
SET LOCAL ROLE s21s26_app;
DO $$
BEGIN
    BEGIN
        INSERT INTO core_meta.plugin_db_audit
            (tenant_id, plugin_key, action, actor, trace_id)
        VALUES
            ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
             'RESTORE_CONTRACT_VIEW_UNKNOWN', 's21s26_app', 's26-trace-unknown');
        RAISE EXCEPTION 'S26_UNKNOWN_ACTION_ACCEPTED';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;
END
$$;
COMMIT;
\echo 'S26_UNKNOWN_ACTION_REJECTED=PASS'

-- ---------------------------------------------------------------------
-- 5. Append-only: app/migrator/verifier UPDATE/DELETE denied
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE s21s26_app;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_APP_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_APP_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE s21s26_migrator;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'MIGRATION_ROLE_USED', 's21s26_migrator', 's26-trace-migrator')
RETURNING id, action;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_MIGRATOR_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_MIGRATOR_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE s21s26_verifier;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'VERIFIER_ROLE_USED', 's21s26_verifier', 's26-trace-verifier')
RETURNING id, action;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_VERIFIER_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_VERIFIER_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;
\echo 'S26_APPEND_ONLY_DISPOSABLE_ROLES=PASS'

-- ---------------------------------------------------------------------
-- 6. Real V11.0.0 grants/policies: openerp_app/migrator/verifier insert rc=0,
--    UPDATE/DELETE denied (no harness replica used here)
-- ---------------------------------------------------------------------
BEGIN;
SET LOCAL ROLE openerp_app;
SELECT set_config('app.current_tenant_id',
                  'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true);
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_DROP', 'openerp_app', 's26-trace-real-app')
RETURNING id, action;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_APP_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_APP_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_migrator;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_REPROVISION', 'openerp_migrator', 's26-trace-real-migrator')
RETURNING id, action;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_MIGRATOR_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_MIGRATOR_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;

BEGIN;
SET LOCAL ROLE openerp_verifier;
INSERT INTO core_meta.plugin_db_audit
    (tenant_id, plugin_key, action, actor, trace_id)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance',
     'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED', 'openerp_verifier', 's26-trace-real-verifier')
RETURNING id, action, length(action) AS action_len;
DO $$
BEGIN
    BEGIN
        UPDATE core_meta.plugin_db_audit SET actor = 'hacked'
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_VERIFIER_UPDATE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
    BEGIN
        DELETE FROM core_meta.plugin_db_audit
         WHERE action = 'RESTORE_CONTRACT_VIEW_DROP';
        RAISE EXCEPTION 'S26_REAL_VERIFIER_DELETE_LEAK';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;
END
$$;
COMMIT;
\echo 'S26_REAL_CONTROL_ROLE_GRANTS=PASS'

-- ---------------------------------------------------------------------
-- 7. Stored rows and lengths (26/33/41)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_drop integer;
    v_reprovision integer;
    v_skipped integer;
    v_skipped_len integer;
BEGIN
    SELECT count(*) FILTER (WHERE action = 'RESTORE_CONTRACT_VIEW_DROP'),
           count(*) FILTER (WHERE action = 'RESTORE_CONTRACT_VIEW_REPROVISION'),
           count(*) FILTER (WHERE action = 'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED')
      INTO v_drop, v_reprovision, v_skipped
      FROM core_meta.plugin_db_audit;

    IF v_drop < 2 OR v_reprovision < 2 OR v_skipped < 2 THEN
        RAISE EXCEPTION 'S26_AUDIT_ROWS_MISSING: drop=%, reprovision=%, skipped=%',
            v_drop, v_reprovision, v_skipped;
    END IF;

    SELECT max(length(action)) INTO v_skipped_len
      FROM core_meta.plugin_db_audit
     WHERE action = 'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED';
    IF v_skipped_len IS DISTINCT FROM 41 THEN
        RAISE EXCEPTION 'S26_SKIPPED_LENGTH_FAIL: %', v_skipped_len;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM core_meta.plugin_db_audit
                    WHERE action = 'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED'
                      AND detail->>'error_code' IS NOT NULL) THEN
        RAISE EXCEPTION 'S26_SKIPPED_DETAIL_ERROR_CODE_MISSING';
    END IF;
END
$$;
\echo 'S26_STORED_ROWS_AND_LENGTHS=PASS'

\echo 'S26_SQL_CHECKS=PASS'
