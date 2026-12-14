-- =====================================================================
-- Sprint 21 Package A — disposable baseline fixture for V11.0.0/V11.0.1.
--
-- This fixture reproduces only the Flyway baseline objects that V11 needs:
--   * public.tenants / public.plugin_catalog / public.tenant_plugins
--     (V3.0.0 subset, including UNIQUE (tenant_id, plugin_key));
--   * the Core scope projection tables (V7.0.0);
--   * public.op_current_tenant() and FORCE RLS are installed by running the
--     real V10.0.0 migration against this fixture before V11.0.0.
--
-- The fixture is applied to a disposable database (openerp_test_s21) only.
-- It must not be applied to openerp_dev/openerp_test.
-- =====================================================================

CREATE TABLE IF NOT EXISTS public.tenants (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid()
);

CREATE TABLE IF NOT EXISTS public.plugin_catalog (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    plugin_key varchar(100) NOT NULL,
    CONSTRAINT uq_plugin_catalog_key UNIQUE (plugin_key)
);

CREATE TABLE IF NOT EXISTS public.tenant_plugins (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES public.tenants (id) ON DELETE CASCADE,
    catalog_id uuid NOT NULL REFERENCES public.plugin_catalog (id) ON DELETE RESTRICT,
    plugin_key varchar(100) NOT NULL,
    status varchar(24) NOT NULL DEFAULT 'NOT_INSTALLED',
    storage_model varchar(24) NOT NULL DEFAULT 'DEDICATED_SCHEMA',
    storage_schema varchar(63),
    installed_version varchar(32),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_tenant_plugin UNIQUE (tenant_id, plugin_key)
);

CREATE TABLE IF NOT EXISTS public.core_user_scope (
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    primary_branch_id uuid,
    primary_department_id uuid,
    member_branch_ids uuid[] NOT NULL DEFAULT '{}',
    managed_branch_ids uuid[] NOT NULL DEFAULT '{}',
    department_ids uuid[] NOT NULL DEFAULT '{}',
    version bigint NOT NULL DEFAULT 0,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, user_id)
);

CREATE TABLE IF NOT EXISTS public.core_user_manager_edge (
    tenant_id uuid NOT NULL,
    manager_user_id uuid NOT NULL,
    subordinate_user_id uuid NOT NULL,
    source varchar(16) NOT NULL DEFAULT 'ORG',
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, manager_user_id, subordinate_user_id)
);

CREATE TABLE IF NOT EXISTS public.core_department_closure (
    tenant_id uuid NOT NULL,
    ancestor_id uuid NOT NULL,
    descendant_id uuid NOT NULL,
    depth integer NOT NULL DEFAULT 0,
    updated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, ancestor_id, descendant_id)
);
