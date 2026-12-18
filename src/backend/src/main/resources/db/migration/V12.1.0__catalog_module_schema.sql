-- =====================================================================
-- Sprint 22 / W1 — Catalog module schema (8 tables + system type seed)
-- Unified schema: module tables live in schema public (no per-tenant schema).
-- Copied from plugins/*/migrations (up files only); RLS + grants are applied
-- in V12.11.0__module_rls_and_grants.sql.
-- =====================================================================
SET search_path = public;


-- >>> source: plugins/catalog/migrations/V1.0.0__initial_schema.sql
-- Catalog plugin schema (runs inside DB_SCHEMA = tenant_<short>_catalog).
-- No FK to core tables: tenant_id is a soft discriminator (NULL = system row),
-- role_code references core roles by code. ADR-S05-001 A4/A5/A13.
-- Platform prerequisite: btree_gist + pg_trgm are installed by the core
-- migration (V4/V5) in public. The tenant plugin role has no CREATE EXTENSION
-- privilege and must not need it.

CREATE TABLE IF NOT EXISTS catalog_types (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id            UUID,
    code                 VARCHAR(64)  NOT NULL,
    name_key             VARCHAR(128) NOT NULL,
    description_key      VARCHAR(128),
    hierarchy_mode       VARCHAR(16)  NOT NULL DEFAULT 'TREE',
    allowed_relations    VARCHAR(32)[] NOT NULL DEFAULT '{HIERARCHY}',
    allowed_parent_types VARCHAR(64)[],
    max_depth            SMALLINT,
    min_parents          SMALLINT     NOT NULL DEFAULT 0,
    allow_free_text      BOOLEAN      NOT NULL DEFAULT FALSE,
    versioned            BOOLEAN      NOT NULL DEFAULT TRUE,
    effective_dated      BOOLEAN      NOT NULL DEFAULT TRUE,
    attributes_schema    JSONB,
    status               VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_catalog_type_mode CHECK (hierarchy_mode IN ('TREE', 'DAG', 'FLAT')),
    CONSTRAINT chk_catalog_type_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_catalog_type_code UNIQUE NULLS NOT DISTINCT (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS catalog_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id          UUID,
    type_id            UUID NOT NULL REFERENCES catalog_types(id) ON DELETE RESTRICT,
    version_group_id   UUID NOT NULL,
    version            INT  NOT NULL DEFAULT 1,
    code               VARCHAR(64)  NOT NULL,
    name               VARCHAR(255) NOT NULL,
    name_en            VARCHAR(255),
    description        TEXT,
    attributes         JSONB,
    sort_order         INT  NOT NULL DEFAULT 0,
    status             VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    valid_from         TIMESTAMPTZ NOT NULL DEFAULT now(),
    valid_to           TIMESTAMPTZ,
    supersedes_item_id UUID REFERENCES catalog_items(id),
    created_by         UUID,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by         UUID,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_catalog_item_window CHECK (valid_to IS NULL OR valid_to > valid_from),
    CONSTRAINT uq_catalog_item_version UNIQUE (tenant_id, type_id, code, version),
    CONSTRAINT ex_catalog_item_window EXCLUDE USING gist (
        COALESCE(tenant_id, '00000000-0000-0000-0000-000000000000'::uuid) WITH =,
        type_id WITH =,
        code WITH =,
        tstzrange(valid_from, valid_to) WITH &&
    )
);

CREATE TABLE IF NOT EXISTS catalog_item_edges (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id      UUID,
    parent_item_id UUID NOT NULL REFERENCES catalog_items(id) ON DELETE RESTRICT,
    child_item_id  UUID NOT NULL REFERENCES catalog_items(id) ON DELETE RESTRICT,
    relation_type  VARCHAR(32) NOT NULL DEFAULT 'HIERARCHY',
    sort_order     INT NOT NULL DEFAULT 0,
    status         VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    valid_from     TIMESTAMPTZ NOT NULL DEFAULT now(),
    valid_to       TIMESTAMPTZ,
    created_by     UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_catalog_edge_self CHECK (parent_item_id <> child_item_id),
    CONSTRAINT chk_catalog_edge_window CHECK (valid_to IS NULL OR valid_to > valid_from),
    CONSTRAINT ex_catalog_edge_window EXCLUDE USING gist (
        COALESCE(tenant_id, '00000000-0000-0000-0000-000000000000'::uuid) WITH =,
        parent_item_id WITH =,
        child_item_id WITH =,
        relation_type WITH =,
        tstzrange(valid_from, valid_to) WITH &&
    )
);

CREATE TABLE IF NOT EXISTS catalog_type_grants (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL,
    type_id    UUID NOT NULL REFERENCES catalog_types(id) ON DELETE CASCADE,
    role_code  VARCHAR(80) NOT NULL,
    can_read   BOOLEAN NOT NULL DEFAULT TRUE,
    can_write  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_catalog_type_grant UNIQUE (tenant_id, type_id, role_code)
);

CREATE TABLE IF NOT EXISTS catalog_audit (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID,
    actor_user_id UUID,
    action        VARCHAR(80) NOT NULL,
    resource_type VARCHAR(80),
    resource_id   UUID,
    result        VARCHAR(16) NOT NULL DEFAULT 'SUCCESS',
    details       JSONB,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_catalog_edges_parent ON catalog_item_edges (parent_item_id) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS idx_catalog_edges_child  ON catalog_item_edges (child_item_id)  WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS idx_catalog_edges_tenant ON catalog_item_edges (tenant_id, relation_type);
CREATE INDEX IF NOT EXISTS idx_catalog_items_lookup ON catalog_items (tenant_id, type_id, code) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS idx_catalog_items_group  ON catalog_items (version_group_id, version DESC);
CREATE INDEX IF NOT EXISTS idx_catalog_items_name_trgm ON catalog_items USING gin (name public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_catalog_types_tenant ON catalog_types (tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_catalog_audit_tenant ON catalog_audit (tenant_id, created_at DESC);

-- System types live in every schema (tenant_id NULL); the fan-out copies them.
INSERT INTO catalog_types (tenant_id, code, name_key, hierarchy_mode, allowed_relations, allowed_parent_types, max_depth, allow_free_text)
VALUES
    (NULL, 'PROVINCE', 'CATALOG_TYPE_PROVINCE', 'TREE', '{HIERARCHY}', NULL, NULL, FALSE),
    (NULL, 'DISTRICT', 'CATALOG_TYPE_DISTRICT', 'TREE', '{HIERARCHY}', '{PROVINCE}', NULL, FALSE),
    (NULL, 'COMMUNE',  'CATALOG_TYPE_COMMUNE',  'TREE', '{HIERARCHY}', '{PROVINCE,DISTRICT}', NULL, FALSE),
    (NULL, 'INDUSTRY', 'CATALOG_TYPE_INDUSTRY', 'DAG',  '{CLASSIFICATION}', NULL, NULL, FALSE),
    (NULL, 'JOB',      'CATALOG_TYPE_JOB',      'DAG',  '{CLASSIFICATION,ALLOCATION}', '{INDUSTRY}', NULL, TRUE)
ON CONFLICT (tenant_id, code) DO NOTHING;

-- >>> source: plugins/catalog/migrations/V1.0.1__type_relations.sql
-- FEAT-31: type-level parent/child relations, many relation types, many parents.
-- Backfills the legacy allowed_parent_types array into explicit relation rows.

CREATE TABLE IF NOT EXISTS catalog_type_relations (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id      UUID,
    parent_type_id UUID NOT NULL REFERENCES catalog_types(id) ON DELETE CASCADE,
    child_type_id  UUID NOT NULL REFERENCES catalog_types(id) ON DELETE CASCADE,
    relation_type  VARCHAR(32) NOT NULL DEFAULT 'HIERARCHY',
    sort_order     INT NOT NULL DEFAULT 0,
    status         VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_catalog_type_relation_self CHECK (parent_type_id <> child_type_id),
    CONSTRAINT chk_catalog_type_relation_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_catalog_type_relation UNIQUE NULLS NOT DISTINCT
        (tenant_id, parent_type_id, child_type_id, relation_type)
);

CREATE INDEX IF NOT EXISTS idx_catalog_type_rel_parent
    ON catalog_type_relations (tenant_id, parent_type_id);
CREATE INDEX IF NOT EXISTS idx_catalog_type_rel_child
    ON catalog_type_relations (tenant_id, child_type_id);

-- One relation row per allowed parent code; the tenant row wins over the system row.
INSERT INTO catalog_type_relations (tenant_id, parent_type_id, child_type_id, relation_type)
SELECT DISTINCT ON (c.tenant_id, c.id, p.code)
       c.tenant_id,
       p.id,
       c.id,
       COALESCE(c.allowed_relations[1], 'HIERARCHY')
FROM catalog_types c
JOIN catalog_types p ON p.code = ANY (c.allowed_parent_types)
WHERE p.tenant_id IS NULL OR p.tenant_id = c.tenant_id
ORDER BY c.tenant_id, c.id, p.code, (p.tenant_id IS NULL) ASC
ON CONFLICT DO NOTHING;

-- >>> source: plugins/catalog/migrations/V1.1.0__type_clone_sync.sql
-- FEAT-32: tenant clone of a system type cluster + sync mapping.
-- system_*_id points a tenant row at the system row it was cloned from.

ALTER TABLE catalog_types          ADD COLUMN IF NOT EXISTS system_type_id UUID;
ALTER TABLE catalog_items          ADD COLUMN IF NOT EXISTS system_item_id UUID;
ALTER TABLE catalog_item_edges     ADD COLUMN IF NOT EXISTS system_edge_id UUID;
ALTER TABLE catalog_type_relations ADD COLUMN IF NOT EXISTS system_relation_id UUID;

CREATE UNIQUE INDEX IF NOT EXISTS uq_catalog_type_system_type
    ON catalog_types (tenant_id, system_type_id) WHERE system_type_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_catalog_item_system_item
    ON catalog_items (tenant_id, system_item_id) WHERE system_item_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_catalog_edge_system_edge
    ON catalog_item_edges (tenant_id, system_edge_id) WHERE system_edge_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_catalog_type_relation_system
    ON catalog_type_relations (tenant_id, system_relation_id) WHERE system_relation_id IS NOT NULL;

-- >>> source: plugins/catalog/migrations/V1.1.1__catalog_cross_plugin_write_inbox.sql
-- TASK-623 / DES-DB-S21-001 0.9 section 10.7
-- Idempotency inbox for the catalog target applier. Additive, transactional,
-- non-destructive. The table lives in the catalog schema; Core never reads or
-- writes it directly.

CREATE TABLE IF NOT EXISTS plg_catalog_cross_plugin_inbox (
    event_id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    idempotency_key varchar(160) NOT NULL,
    target_entity varchar(120) NOT NULL,
    aggregate_id varchar(120),
    applied_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_catalog_inbox_idempotency UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_catalog_inbox_tenant_applied
    ON plg_catalog_cross_plugin_inbox (tenant_id, applied_at DESC);

-- >>> source: plugins/catalog/migrations/V1.1.2__catalog_inbox_system_columns.sql
-- TASK-623 / D-21 (Sprint 21 hotfix)
-- Core PluginManifest injects the system columns `id` and `created_at` into
-- every entity, and PluginQueryCompiler orders LIST queries by the entity
-- primary key. The inbox table created in V1.1.1 did not declare those columns,
-- so `catalog.cross_plugin_inbox.get` would compile to `ORDER BY t.id` and fail
-- with `column t.id does not exist`. Align the table with the manifest
-- contract. Additive, transactional, non-destructive; existing rows receive a
-- generated stable id and the inbox idempotency ledger is unchanged.

ALTER TABLE plg_catalog_cross_plugin_inbox
    ADD COLUMN IF NOT EXISTS id uuid NOT NULL DEFAULT gen_random_uuid();

ALTER TABLE plg_catalog_cross_plugin_inbox
    ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT now();

CREATE UNIQUE INDEX IF NOT EXISTS uq_catalog_inbox_row_id
    ON plg_catalog_cross_plugin_inbox (id);

-- >>> source: plugins/catalog/migrations/V1.2.0__catalog_sync_inbox.sql
-- TASK-634 / ADR-S21-004 1.2 X13: Kafka catalog-sync reception inbox.
-- Additive, transactional, non-destructive. The inbox is owned by the catalog
-- plugin and keyed by (event_id, tenant_id); the idempotency key is
-- (tenant_id, snapshot_version). Core never reads or writes this table.

CREATE TABLE IF NOT EXISTS plg_catalog_catalog_sync_inbox (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    event_type varchar(80) NOT NULL,
    snapshot_version varchar(80) NOT NULL,
    payload jsonb,
    applied_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_catalog_sync_event_tenant UNIQUE (event_id, tenant_id),
    CONSTRAINT uq_catalog_sync_idempotency UNIQUE (tenant_id, snapshot_version)
);

CREATE INDEX IF NOT EXISTS idx_catalog_sync_inbox_tenant_applied
    ON plg_catalog_catalog_sync_inbox (tenant_id, applied_at DESC);
