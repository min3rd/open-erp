-- =====================================================================
-- Sprint 22 / W1 — In-app-notification module schema (2 tables)
-- Unified schema: module tables live in schema public (no per-tenant schema).
-- Copied from plugins/*/migrations (up files only); RLS + grants are applied
-- in V12.11.0__module_rls_and_grants.sql.
-- =====================================================================
SET search_path = public;


-- >>> source: plugins/in-app-notification/migrations/V1.0.0__initial_schema.sql
CREATE TABLE IF NOT EXISTS plg_in_app_notification_notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    recipient_id UUID NOT NULL,
    recipient_text VARCHAR(255) NOT NULL DEFAULT '',
    title VARCHAR(255) NOT NULL,
    body TEXT,
    level VARCHAR(16) NOT NULL DEFAULT 'INFO',
    read_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_in_app_notification_level CHECK (level IN ('INFO', 'WARN', 'ERROR'))
);

CREATE INDEX IF NOT EXISTS idx_in_app_notification_recipient_created
    ON plg_in_app_notification_notifications (recipient_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_in_app_notification_recipient_unread
    ON plg_in_app_notification_notifications (recipient_id, read_at)
    WHERE read_at IS NULL;

CREATE TABLE IF NOT EXISTS plg_in_app_notification_preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    user_id UUID NOT NULL,
    channel_email BOOLEAN NOT NULL DEFAULT FALSE,
    channel_in_app BOOLEAN NOT NULL DEFAULT TRUE,
    level_min VARCHAR(16) NOT NULL DEFAULT 'INFO',
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_in_app_notification_pref_user UNIQUE (user_id),
    CONSTRAINT ck_in_app_notification_pref_level CHECK (level_min IN ('INFO', 'WARN', 'ERROR'))
);

-- >>> source: plugins/in-app-notification/migrations/V1.0.1__tenant_notification_settings.sql
ALTER TABLE plg_in_app_notification_preferences
    ALTER COLUMN user_id DROP NOT NULL;

ALTER TABLE plg_in_app_notification_preferences
    DROP CONSTRAINT IF EXISTS uq_in_app_notification_pref_user;

ALTER TABLE plg_in_app_notification_preferences
    ADD COLUMN IF NOT EXISTS scope VARCHAR(16) NOT NULL DEFAULT 'USER';

ALTER TABLE plg_in_app_notification_preferences
    ADD COLUMN IF NOT EXISTS display_name VARCHAR(160);

ALTER TABLE plg_in_app_notification_preferences
    ADD COLUMN IF NOT EXISTS support_email VARCHAR(255);

CREATE UNIQUE INDEX IF NOT EXISTS uq_in_app_notification_pref_user
    ON plg_in_app_notification_preferences (user_id)
    WHERE scope = 'USER';

CREATE UNIQUE INDEX IF NOT EXISTS uq_in_app_notification_pref_tenant
    ON plg_in_app_notification_preferences (scope)
    WHERE scope = 'TENANT';

-- >>> source: plugins/in-app-notification/migrations/V1.0.2__nullable_tenant_overrides.sql
ALTER TABLE plg_in_app_notification_preferences
    ALTER COLUMN channel_email DROP NOT NULL;

ALTER TABLE plg_in_app_notification_preferences
    ALTER COLUMN channel_in_app DROP NOT NULL;

ALTER TABLE plg_in_app_notification_preferences
    ALTER COLUMN level_min DROP NOT NULL;
