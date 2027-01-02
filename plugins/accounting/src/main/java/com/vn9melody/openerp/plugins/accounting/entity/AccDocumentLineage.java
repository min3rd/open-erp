package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccDocumentLineage -> acc_document_lineage. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_document_lineage")
@RegisterEntity(
    entityName = "AccDocumentLineage",
    moduleKey = "accounting",
    table = "acc_document_lineage",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccDocumentLineageRepository",
    fields = {"id", "tenantId", "sourceModule", "sourceType", "sourceId", "sourceCode", "targetType", "targetId", "targetCode", "relationType", "isDemoData", "createdAt"}
)
public class AccDocumentLineage {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "source_module")
    public String sourceModule;
    @Column(name = "source_type")
    public String sourceType;
    @Column(name = "source_id")
    public UUID sourceId;
    @Column(name = "source_code")
    public String sourceCode;
    @Column(name = "target_type")
    public String targetType;
    @Column(name = "target_id")
    public UUID targetId;
    @Column(name = "target_code")
    public String targetCode;
    @Column(name = "relation_type")
    public String relationType;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccDocumentLineage() {
    }
}
