-- =====================================================================
-- Sprint 16 - Document Template plugin schema (16 tables)
-- Runs inside the tenant schema `tenant_<id8>_document_template` created by
-- Core PluginSchemaBootstrap. Tenant isolation is two-layered: dedicated
-- schema + tenant_id RLS. Audit tables are append-only.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Template registry, versions, runtime parameters and data sources
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS plg_doctpl_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    module_code VARCHAR(40) NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    form_id UUID,
    scope_level VARCHAR(16) NOT NULL DEFAULT 'TENANT',
    branch_id UUID,
    lang VARCHAR(10) NOT NULL DEFAULT 'vi',
    designer_mode VARCHAR(24) NOT NULL,
    paper_preset VARCHAR(24) NOT NULL,
    is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE,
    parent_template_id UUID,
    active_version_id UUID,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_tpl_scope CHECK (scope_level IN ('SYSTEM', 'TENANT', 'BRANCH')),
    CONSTRAINT ck_doctpl_tpl_branch CHECK (
        (scope_level = 'BRANCH' AND branch_id IS NOT NULL)
        OR (scope_level IN ('SYSTEM', 'TENANT') AND branch_id IS NULL)
    ),
    CONSTRAINT ck_doctpl_tpl_designer CHECK (designer_mode IN ('OFFICE_FILE', 'VISUAL_PRINT', 'VISUAL_LABEL')),
    CONSTRAINT ck_doctpl_tpl_paper CHECK (paper_preset IN ('A4', 'A5', 'K80', 'K58', 'LABEL_MM')),
    CONSTRAINT ck_doctpl_tpl_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_doctpl_tpl_code CHECK (template_code ~ '^[A-Z0-9_]{3,80}$')
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_doctpl_tpl_scope_active ON plg_doctpl_templates
    (tenant_id, scope_level, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid),
     entity_type, template_code, lang)
    WHERE status = 'ACTIVE';
CREATE INDEX IF NOT EXISTS idx_doctpl_tpl_module ON plg_doctpl_templates (tenant_id, module_code, status);
CREATE INDEX IF NOT EXISTS idx_doctpl_tpl_entity ON plg_doctpl_templates (tenant_id, entity_type, status);

CREATE TABLE IF NOT EXISTS plg_doctpl_template_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    template_id UUID NOT NULL REFERENCES plg_doctpl_templates (id),
    version_number INTEGER NOT NULL,
    version_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    source_format VARCHAR(16),
    source_storage_key VARCHAR(512),
    source_sha256 VARCHAR(64),
    linked_office_doc_id UUID,
    linked_office_doc_version INTEGER,
    visual_layout JSONB,
    paper_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    signature_config JSONB,
    watermark_policy JSONB NOT NULL DEFAULT '{}'::jsonb,
    email_template_config JSONB,
    merge_fields_used JSONB NOT NULL DEFAULT '[]'::jsonb,
    validation_errors JSONB NOT NULL DEFAULT '[]'::jsonb,
    block_editable_export_on_draft BOOLEAN NOT NULL DEFAULT TRUE,
    track_reprint_copy BOOLEAN NOT NULL DEFAULT TRUE,
    enable_qr_verification BOOLEAN NOT NULL DEFAULT TRUE,
    change_note VARCHAR(500),
    is_locked_immutable BOOLEAN NOT NULL DEFAULT FALSE,
    is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID NOT NULL,
    approved_by UUID,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_ver_status CHECK (version_status IN ('DRAFT', 'PENDING_APPROVAL', 'PUBLISHED', 'REJECTED', 'ARCHIVED')),
    CONSTRAINT ck_doctpl_ver_source CHECK (source_format IS NULL OR source_format IN ('DOCX', 'XLSX', 'HTML_DSL')),
    CONSTRAINT uq_doctpl_ver_number UNIQUE (tenant_id, template_id, version_number)
);
CREATE INDEX IF NOT EXISTS idx_doctpl_ver_template ON plg_doctpl_template_versions (tenant_id, template_id, version_number DESC);

CREATE TABLE IF NOT EXISTS plg_doctpl_runtime_param_bindings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    scope_level VARCHAR(16) NOT NULL DEFAULT 'TENANT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    branch_id UUID,
    form_id UUID NOT NULL,
    pinned_form_version INTEGER,
    system_locked_fields JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_param_scope CHECK (scope_level IN ('SYSTEM', 'TENANT', 'BRANCH')),
    CONSTRAINT ck_doctpl_param_branch CHECK (
        (scope_level = 'BRANCH' AND branch_id IS NOT NULL)
        OR (scope_level IN ('SYSTEM', 'TENANT') AND branch_id IS NULL)
    )
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_doctpl_param_active ON plg_doctpl_runtime_param_bindings
    (tenant_id, scope_level, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid), template_code, entity_type)
    WHERE is_active = TRUE;

CREATE TABLE IF NOT EXISTS plg_doctpl_data_sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    template_id UUID NOT NULL REFERENCES plg_doctpl_templates (id),
    template_version_id UUID NOT NULL REFERENCES plg_doctpl_template_versions (id),
    source_key VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    source_kind VARCHAR(16) NOT NULL,
    plugin_key VARCHAR(64) NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    named_query_id VARCHAR(160) NOT NULL,
    query_version INTEGER NOT NULL DEFAULT 1,
    schema_hash VARCHAR(64) NOT NULL,
    cardinality VARCHAR(8) NOT NULL,
    join_type VARCHAR(8),
    join_path JSONB NOT NULL DEFAULT '[]'::jsonb,
    field_aliases JSONB NOT NULL DEFAULT '{}'::jsonb,
    field_schema JSONB NOT NULL DEFAULT '[]'::jsonb,
    default_sort JSONB NOT NULL DEFAULT '[]'::jsonb,
    max_rows INTEGER NOT NULL DEFAULT 1000,
    timeout_ms INTEGER NOT NULL DEFAULT 5000,
    is_required BOOLEAN NOT NULL DEFAULT FALSE,
    on_missing VARCHAR(16) NOT NULL DEFAULT 'FAIL',
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    validation_errors JSONB NOT NULL DEFAULT '[]'::jsonb,
    provenance_policy JSONB NOT NULL DEFAULT '{}'::jsonb,
    is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE,
    row_version INTEGER NOT NULL DEFAULT 0,
    created_by UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_ds_key CHECK (source_key ~ '^[a-z][a-z0-9_]{1,63}$'),
    CONSTRAINT ck_doctpl_ds_kind CHECK (source_kind IN ('ENTITY', 'FORM', 'WORKFLOW', 'PARAM', 'COMPUTED')),
    CONSTRAINT ck_doctpl_ds_cardinality CHECK (cardinality IN ('ONE', 'MANY')),
    CONSTRAINT ck_doctpl_ds_join CHECK (
        (cardinality = 'ONE' AND join_type IS NULL AND join_path = '[]'::jsonb)
        OR (cardinality = 'MANY' AND join_type IN ('INNER', 'LEFT') AND jsonb_array_length(join_path) BETWEEN 1 AND 3)
    ),
    CONSTRAINT ck_doctpl_ds_status CHECK (status IN ('DRAFT', 'VALIDATED', 'STALE', 'DISABLED')),
    CONSTRAINT ck_doctpl_ds_missing CHECK (on_missing IN ('FAIL', 'EMPTY')),
    CONSTRAINT ck_doctpl_ds_limits CHECK (max_rows BETWEEN 1 AND 50000 AND timeout_ms BETWEEN 200 AND 30000),
    CONSTRAINT ck_doctpl_ds_query CHECK (named_query_id ~ '^[a-z0-9_-]+\.[a-z0-9_.]+$' AND query_version >= 1),
    CONSTRAINT ck_doctpl_ds_schema_hash CHECK (schema_hash ~ '^[a-f0-9]{64}$'),
    CONSTRAINT uq_doctpl_ds_version_source UNIQUE (tenant_id, template_version_id, source_key)
);
CREATE INDEX IF NOT EXISTS idx_doctpl_ds_version_status ON plg_doctpl_data_sources (tenant_id, template_version_id, status);
CREATE INDEX IF NOT EXISTS idx_doctpl_ds_query ON plg_doctpl_data_sources (tenant_id, plugin_key, named_query_id, query_version);

-- ---------------------------------------------------------------------
-- 2. Paper security, print counter and immutable audit (7 tables)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS plg_doctpl_approval_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id UUID NOT NULL,
    workflow_instance_id UUID,
    action VARCHAR(24) NOT NULL,
    maker_user_id UUID NOT NULL,
    checker_user_id UUID,
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_appr_target CHECK (target_type IN ('TEMPLATE_VERSION', 'REPRINT_OVERRIDE', 'MAIL_CHANNEL', 'BRAND_ASSET', 'TENANT_POLICY')),
    CONSTRAINT ck_doctpl_appr_action CHECK (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'ARCHIVE', 'SOD_RELAXED', 'SOD_ENFORCED'))
);
CREATE INDEX IF NOT EXISTS idx_doctpl_appr_target ON plg_doctpl_approval_logs (tenant_id, target_type, target_id, created_at DESC);

CREATE TABLE IF NOT EXISTS plg_doctpl_template_diffs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    template_id UUID NOT NULL,
    from_version_id UUID,
    to_version_id UUID NOT NULL,
    changed_fields JSONB NOT NULL DEFAULT '[]'::jsonb,
    before_json JSONB,
    after_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    before_blob_sha256 VARCHAR(64),
    after_blob_sha256 VARCHAR(64),
    actor_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_doctpl_diff_template ON plg_doctpl_template_diffs (tenant_id, template_id, created_at DESC);

CREATE TABLE IF NOT EXISTS plg_doctpl_output_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    source_plugin_key VARCHAR(64) NOT NULL,
    source_entity_type VARCHAR(120) NOT NULL,
    source_record_id UUID NOT NULL,
    source_doc_code VARCHAR(100),
    source_status VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN',
    source_fingerprint_sha256 VARCHAR(64) NOT NULL,
    template_id UUID NOT NULL,
    template_version_id UUID NOT NULL,
    template_version_number INTEGER NOT NULL,
    form_id UUID,
    form_version INTEGER,
    runtime_params_data JSONB NOT NULL DEFAULT '{}'::jsonb,
    output_format VARCHAR(16) NOT NULL,
    action_mode VARCHAR(24) NOT NULL,
    watermark_applied VARCHAR(32) NOT NULL DEFAULT 'NONE',
    copy_number INTEGER NOT NULL DEFAULT 0,
    is_official_original BOOLEAN NOT NULL DEFAULT FALSE,
    page_count INTEGER NOT NULL DEFAULT 1,
    file_size_bytes BIGINT NOT NULL DEFAULT 0,
    sha256_hash VARCHAR(64) NOT NULL,
    storage_key VARCHAR(512) NOT NULL,
    qr_verify_token_hash VARCHAR(64),
    reprint_override_id UUID,
    execution_plan_hash VARCHAR(72) NOT NULL,
    provenance_manifest JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_out_format CHECK (output_format IN ('PDF', 'DOCX', 'XLSX', 'HTML')),
    CONSTRAINT ck_doctpl_out_mode CHECK (action_mode IN ('EXPORT', 'PRINT', 'EMAIL_ATTACHMENT', 'BATCH')),
    CONSTRAINT ck_doctpl_out_watermark CHECK (watermark_applied IN ('NONE', 'DRAFT', 'PENDING_APPROVAL', 'CANCELLED', 'COPY_N'))
);
CREATE INDEX IF NOT EXISTS idx_doctpl_out_source ON plg_doctpl_output_snapshots (tenant_id, source_entity_type, source_record_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_doctpl_out_qr ON plg_doctpl_output_snapshots (tenant_id, qr_verify_token_hash);
CREATE INDEX IF NOT EXISTS idx_doctpl_out_sha ON plg_doctpl_output_snapshots (tenant_id, sha256_hash);
CREATE INDEX IF NOT EXISTS idx_doctpl_out_version ON plg_doctpl_output_snapshots (tenant_id, template_version_id, created_at DESC);

CREATE TABLE IF NOT EXISTS plg_doctpl_output_revocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    snapshot_id UUID NOT NULL REFERENCES plg_doctpl_output_snapshots (id),
    reason TEXT NOT NULL,
    revoked_by UUID NOT NULL,
    revoked_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_doctpl_revocation_snapshot ON plg_doctpl_output_revocations (tenant_id, snapshot_id);

CREATE TABLE IF NOT EXISTS plg_doctpl_print_counters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    record_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    print_count INTEGER NOT NULL DEFAULT 0,
    last_printed_by UUID,
    last_printed_at TIMESTAMPTZ,
    CONSTRAINT uq_doctpl_counter_key UNIQUE (tenant_id, entity_type, record_id, template_code)
);

CREATE TABLE IF NOT EXISTS plg_doctpl_reprint_overrides (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    record_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    requested_by UUID NOT NULL,
    approved_by UUID,
    workflow_instance_id UUID,
    consumed_snapshot_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at TIMESTAMPTZ,
    CONSTRAINT ck_doctpl_reprint_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CONSUMED'))
);
CREATE INDEX IF NOT EXISTS idx_doctpl_reprint_target ON plg_doctpl_reprint_overrides (tenant_id, entity_type, record_id, template_code, status);

CREATE TABLE IF NOT EXISTS plg_doctpl_distribution_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    snapshot_id UUID,
    batch_job_id UUID,
    email_log_id UUID,
    mail_channel_id UUID,
    provider_event_id VARCHAR(255),
    event_type VARCHAR(32) NOT NULL,
    copy_number INTEGER,
    actor_id UUID,
    ip_address VARCHAR(64),
    user_agent VARCHAR(255),
    reason TEXT,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_ledger_event CHECK (event_type IN (
        'PREVIEW_EXPORT', 'DOWNLOAD', 'PRINT_ORIGINAL', 'PRINT_COPY', 'EMAIL_QUEUED', 'EMAIL_SENT',
        'EMAIL_DELIVERED', 'EMAIL_FAILED', 'EMAIL_BOUNCED', 'EMAIL_COMPLAINT', 'QR_VERIFIED', 'BATCH_GENERATED'
    ))
);
CREATE INDEX IF NOT EXISTS idx_doctpl_ledger_snapshot ON plg_doctpl_distribution_ledger (tenant_id, snapshot_id, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_doctpl_ledger_provider_event
    ON plg_doctpl_distribution_ledger (tenant_id, mail_channel_id, provider_event_id)
    WHERE provider_event_id IS NOT NULL;

-- ---------------------------------------------------------------------
-- 3. Email, batch, mail channel, brand asset and tenant policy (5 tables)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS plg_doctpl_email_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    mail_channel_id UUID,
    snapshot_id UUID NOT NULL,
    parent_email_log_id UUID,
    trigger_mode VARCHAR(24) NOT NULL DEFAULT 'MANUAL',
    source_entity_type VARCHAR(120) NOT NULL,
    source_record_id UUID NOT NULL,
    to_addresses JSONB NOT NULL DEFAULT '[]'::jsonb,
    cc_addresses JSONB NOT NULL DEFAULT '[]'::jsonb,
    bcc_addresses JSONB NOT NULL DEFAULT '[]'::jsonb,
    subject VARCHAR(500) NOT NULL,
    body_html TEXT NOT NULL,
    extra_attachments JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(24) NOT NULL DEFAULT 'QUEUED',
    retry_count INTEGER NOT NULL DEFAULT 0,
    provider_message_id VARCHAR(255),
    error_code VARCHAR(80),
    error_detail TEXT,
    bounce_type VARCHAR(32),
    bounce_reason TEXT,
    delivered_at TIMESTAMPTZ,
    bounced_at TIMESTAMPTZ,
    last_provider_event_at TIMESTAMPTZ,
    provider_event_count INTEGER NOT NULL DEFAULT 0,
    idempotency_key VARCHAR(120) NOT NULL,
    sent_by UUID,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_email_trigger CHECK (trigger_mode IN ('MANUAL', 'WORKFLOW_AUTO', 'RESEND')),
    CONSTRAINT ck_doctpl_email_status CHECK (status IN ('QUEUED', 'SENDING', 'SENT', 'DELIVERED', 'FAILED', 'BOUNCED', 'COMPLAINT')),
    CONSTRAINT uq_doctpl_email_idem UNIQUE (tenant_id, idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_doctpl_email_snapshot ON plg_doctpl_email_logs (tenant_id, snapshot_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_doctpl_email_status ON plg_doctpl_email_logs (tenant_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS plg_doctpl_batch_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    branch_id UUID,
    job_type VARCHAR(24) NOT NULL,
    entity_type VARCHAR(120) NOT NULL,
    template_code VARCHAR(80),
    output_format VARCHAR(16) NOT NULL,
    duplex_padding BOOLEAN NOT NULL DEFAULT FALSE,
    file_name_pattern VARCHAR(200),
    record_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    total_count INTEGER NOT NULL,
    processed_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    error_items JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(24) NOT NULL DEFAULT 'QUEUED',
    result_storage_key VARCHAR(512),
    result_sha256 VARCHAR(64),
    result_size_bytes BIGINT,
    expires_at TIMESTAMPTZ,
    requested_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_doctpl_batch_type CHECK (job_type IN ('MERGED_PDF', 'BULK_ZIP')),
    CONSTRAINT ck_doctpl_batch_status CHECK (status IN ('QUEUED', 'PROCESSING', 'COMPLETED', 'PARTIAL_FAILED', 'FAILED'))
);

CREATE TABLE IF NOT EXISTS plg_doctpl_mail_channels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    scope_level VARCHAR(16) NOT NULL DEFAULT 'TENANT',
    branch_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    provider_type VARCHAR(24) NOT NULL DEFAULT 'SYSTEM_DEFAULT',
    host VARCHAR(255),
    port INTEGER,
    use_tls BOOLEAN NOT NULL DEFAULT TRUE,
    username VARCHAR(255),
    password_enc TEXT,
    api_key_enc TEXT,
    webhook_channel_token VARCHAR(64) UNIQUE,
    webhook_secret_enc TEXT,
    webhook_secret_prev_enc TEXT,
    webhook_secret_rotated_at TIMESTAMPTZ,
    webhook_tolerance_seconds INTEGER NOT NULL DEFAULT 300,
    provider_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    supports_bounce_webhook BOOLEAN NOT NULL DEFAULT FALSE,
    sender_name VARCHAR(200) NOT NULL,
    sender_email VARCHAR(320) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    created_by UUID NOT NULL,
    approved_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_mail_scope CHECK (scope_level IN ('SYSTEM', 'TENANT', 'BRANCH')),
    CONSTRAINT ck_doctpl_mail_provider CHECK (provider_type IN ('SYSTEM_DEFAULT', 'SMTP', 'SENDGRID', 'AWS_SES', 'MAILGUN', 'POSTMARK')),
    CONSTRAINT ck_doctpl_mail_status CHECK (status IN ('DRAFT', 'PENDING_APPROVAL', 'ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_doctpl_mail_tolerance CHECK (webhook_tolerance_seconds BETWEEN 60 AND 900),
    CONSTRAINT ck_doctpl_mail_webhook CHECK (
        (provider_type IN ('SYSTEM_DEFAULT', 'SMTP') AND supports_bounce_webhook = FALSE)
        OR (provider_type IN ('SENDGRID', 'AWS_SES', 'MAILGUN', 'POSTMARK')
            AND webhook_channel_token IS NOT NULL AND webhook_secret_enc IS NOT NULL)
    )
);

CREATE TABLE IF NOT EXISTS plg_doctpl_brand_assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    scope_level VARCHAR(16) NOT NULL DEFAULT 'TENANT',
    branch_id UUID,
    asset_type VARCHAR(24) NOT NULL,
    name VARCHAR(200) NOT NULL,
    storage_key VARCHAR(512) NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by UUID NOT NULL,
    approved_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_asset_type CHECK (asset_type IN ('LOGO', 'STAMP', 'SIGNATURE')),
    CONSTRAINT ck_doctpl_asset_status CHECK (status IN ('PENDING_APPROVAL', 'ACTIVE', 'ARCHIVED'))
);

CREATE TABLE IF NOT EXISTS plg_doctpl_tenant_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sod_mode VARCHAR(32) NOT NULL DEFAULT 'ENFORCED',
    sod_relaxed_reason TEXT,
    mask_public_verify BOOLEAN NOT NULL DEFAULT FALSE,
    default_watermark_policy JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_by UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_doctpl_policy_sod CHECK (sod_mode IN ('ENFORCED', 'RELAXED_SINGLE_APPROVER')),
    CONSTRAINT ck_doctpl_policy_reason CHECK (
        sod_mode = 'ENFORCED' OR LENGTH(TRIM(COALESCE(sod_relaxed_reason, ''))) >= 10
    )
);

-- ---------------------------------------------------------------------
-- 4. Append-only audit guard and SYSTEM seed immutability guard
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_doctpl_prevent_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'DOCTPL_IMMUTABLE_AUDIT_VIOLATION: table % is append-only', TG_TABLE_NAME
        USING ERRCODE = '42501';
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION fn_doctpl_guard_system_seed()
RETURNS TRIGGER AS $$
DECLARE
    v_owner name;
BEGIN
    SELECT tableowner INTO v_owner
      FROM pg_tables
     WHERE schemaname = TG_TABLE_SCHEMA AND tablename = TG_TABLE_NAME;
    IF OLD.is_system_readonly AND NOT pg_has_role(current_user, v_owner, 'member') THEN
        RAISE EXCEPTION 'DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE: table % row is system readonly', TG_TABLE_NAME
            USING ERRCODE = '42501';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_doctpl_templates_system_guard ON plg_doctpl_templates;
CREATE TRIGGER trg_doctpl_templates_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_templates
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();

DROP TRIGGER IF EXISTS trg_doctpl_versions_system_guard ON plg_doctpl_template_versions;
CREATE TRIGGER trg_doctpl_versions_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_template_versions
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();

DROP TRIGGER IF EXISTS trg_doctpl_datasources_system_guard ON plg_doctpl_data_sources;
CREATE TRIGGER trg_doctpl_datasources_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_data_sources
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();

DO $$
DECLARE
    t text;
BEGIN
    FOREACH t IN ARRAY ARRAY[
        'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs', 'plg_doctpl_output_snapshots',
        'plg_doctpl_output_revocations', 'plg_doctpl_distribution_ledger'
    ] LOOP
        EXECUTE format('DROP TRIGGER IF EXISTS trg_%1$s_immutable ON %1$I', t);
        EXECUTE format('CREATE TRIGGER trg_%1$s_immutable
                        BEFORE UPDATE OR DELETE ON %1$I
                        FOR EACH ROW EXECUTE FUNCTION fn_doctpl_prevent_mutation()', t);
    END LOOP;
END $$;

-- ---------------------------------------------------------------------
-- 5. Row-level security for all 16 tables
-- ---------------------------------------------------------------------
DO $$
DECLARE
    t text;
    tables text[] := ARRAY[
        'plg_doctpl_templates', 'plg_doctpl_template_versions', 'plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources', 'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots', 'plg_doctpl_output_revocations', 'plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides', 'plg_doctpl_distribution_ledger', 'plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs', 'plg_doctpl_mail_channels', 'plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies'
    ];
BEGIN
    FOREACH t IN ARRAY tables LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('DROP POLICY IF EXISTS pol_%1$s_tenant ON %1$I', t);
        IF t = 'plg_doctpl_templates' THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND scope_level <> 'SYSTEM')$f$, t);
        ELSIF t IN ('plg_doctpl_template_versions', 'plg_doctpl_data_sources') THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND NOT is_system_readonly)$f$, t);
        ELSE
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)$f$, t);
        END IF;
    END LOOP;
END $$;
