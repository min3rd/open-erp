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
