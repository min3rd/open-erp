-- =====================================================================
-- Sprint 22 / W1 — Office-webapp module schema (3 tables)
-- Unified schema: module tables live in schema public (no per-tenant schema).
-- Copied from plugins/*/migrations (up files only); RLS + grants are applied
-- in V12.11.0__module_rls_and_grants.sql.
-- =====================================================================
SET search_path = public;


-- >>> source: plugins/office-webapp/migrations/V1.0.0__office_documents.sql
CREATE TABLE IF NOT EXISTS plg_office_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    file_extension VARCHAR(16) NOT NULL,
    doc_type VARCHAR(24) NOT NULL,
    mime_type VARCHAR(128) NOT NULL DEFAULT 'application/octet-stream',
    size_bytes BIGINT NOT NULL DEFAULT 0,
    storage_key VARCHAR(512) NOT NULL DEFAULT '',
    checksum_sha256 VARCHAR(64) NOT NULL DEFAULT '',
    current_version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by UUID NOT NULL,
    updated_by UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT ck_office_doc_type CHECK (doc_type IN ('WORD', 'EXCEL', 'POWERPOINT', 'CSV', 'PDF')),
    CONSTRAINT ck_office_doc_status CHECK (status IN ('ACTIVE', 'ARCHIVED', 'DELETED'))
);

CREATE INDEX IF NOT EXISTS idx_office_docs_tenant_status_updated
    ON plg_office_documents (tenant_id, status, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_office_docs_tenant_type
    ON plg_office_documents (tenant_id, doc_type, status);

CREATE INDEX IF NOT EXISTS idx_office_docs_tenant_title
    ON plg_office_documents (tenant_id, LOWER(title));

-- >>> source: plugins/office-webapp/migrations/V1.0.1__office_document_versions.sql
CREATE TABLE IF NOT EXISTS plg_office_document_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    document_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    size_bytes BIGINT NOT NULL DEFAULT 0,
    storage_key VARCHAR(512) NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    change_note VARCHAR(255),
    created_by UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_office_doc_version UNIQUE (tenant_id, document_id, version_number)
);

CREATE INDEX IF NOT EXISTS idx_office_doc_versions_doc
    ON plg_office_document_versions (tenant_id, document_id, version_number DESC);

-- >>> source: plugins/office-webapp/migrations/V1.0.2__office_document_permissions.sql
CREATE TABLE IF NOT EXISTS plg_office_document_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    document_id UUID NOT NULL,
    subject_type VARCHAR(16) NOT NULL,
    subject_id UUID NOT NULL,
    permission VARCHAR(8) NOT NULL,
    created_by UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_office_doc_permission UNIQUE (tenant_id, document_id, subject_type, subject_id),
    CONSTRAINT ck_office_permission_subject CHECK (subject_type IN ('USER', 'ROLE')),
    CONSTRAINT ck_office_permission_level CHECK (permission IN ('READ', 'WRITE'))
);

CREATE INDEX IF NOT EXISTS idx_office_permissions_subject
    ON plg_office_document_permissions (tenant_id, subject_type, subject_id);

-- >>> source: plugins/office-webapp/migrations/V1.0.3__office_document_constraints_and_indexes.sql
ALTER TABLE plg_office_documents
    ADD CONSTRAINT ck_office_doc_size_nonneg CHECK (size_bytes >= 0);

ALTER TABLE plg_office_documents
    ADD CONSTRAINT ck_office_doc_ver_pos CHECK (current_version >= 1);

ALTER TABLE plg_office_document_versions
    ADD CONSTRAINT ck_office_ver_num_pos CHECK (version_number >= 1);

ALTER TABLE plg_office_document_versions
    ADD CONSTRAINT ck_office_ver_size_nonneg CHECK (size_bytes >= 0);

ALTER TABLE plg_office_document_versions
    ADD CONSTRAINT fk_office_versions_doc
    FOREIGN KEY (document_id) REFERENCES plg_office_documents(id) ON DELETE CASCADE;

ALTER TABLE plg_office_document_permissions
    ADD CONSTRAINT fk_office_permissions_doc
    FOREIGN KEY (document_id) REFERENCES plg_office_documents(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_office_permissions_doc_created
    ON plg_office_document_permissions (tenant_id, document_id, created_at ASC);
