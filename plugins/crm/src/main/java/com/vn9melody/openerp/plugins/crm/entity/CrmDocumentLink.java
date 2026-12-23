package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.DocumentFormat;
import com.vn9melody.openerp.plugins.crm.enums.DocumentType;
import com.vn9melody.openerp.plugins.crm.enums.WatermarkMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmDocumentLink -> crm_document_links. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_document_links")
@RegisterEntity(
    entityName = "CrmDocumentLink",
    moduleKey = "crm",
    table = "crm_document_links",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmDocumentLinkRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "documentType", "templateCode", "doctplSnapshotId", "documentCode", "format", "watermarkMode", "status", "issuedAt", "createdBy", "createdAt"}
)
public class CrmDocumentLink {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Enumerated(EnumType.STRING)
    @Column(name = "document_type")
    public DocumentType documentType;
    @Column(name = "template_code")
    public String templateCode;
    @Column(name = "doctpl_snapshot_id")
    public UUID doctplSnapshotId;
    @Column(name = "document_code")
    public String documentCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "format")
    public DocumentFormat format;
    @Enumerated(EnumType.STRING)
    @Column(name = "watermark_mode")
    public WatermarkMode watermarkMode;
    @Column(name = "status")
    public String status;
    @Column(name = "issued_at")
    public Instant issuedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmDocumentLink() {
    }
}
