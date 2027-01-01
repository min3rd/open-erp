package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurDocumentLineage -> pur_document_lineage. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_document_lineage")
@RegisterEntity(
    entityName = "PurDocumentLineage",
    moduleKey = "purchasing",
    table = "pur_document_lineage",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurDocumentLineageRepository",
    fields = {"id", "tenantId", "fromDocType", "fromDocId", "fromDocCode", "toDocType", "toDocId", "toDocCode", "relationType", "isDemoData", "createdAt"}
)
public class PurDocumentLineage {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "from_doc_type")
    public String fromDocType;
    @Column(name = "from_doc_id")
    public UUID fromDocId;
    @Column(name = "from_doc_code")
    public String fromDocCode;
    @Column(name = "to_doc_type")
    public String toDocType;
    @Column(name = "to_doc_id")
    public UUID toDocId;
    @Column(name = "to_doc_code")
    public String toDocCode;
    @Column(name = "relation_type")
    public String relationType;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurDocumentLineage() {
    }
}
