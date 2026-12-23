package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.EmailLogStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmEmailLog -> crm_email_logs. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_email_logs")
@RegisterEntity(
    entityName = "CrmEmailLog",
    moduleKey = "crm",
    table = "crm_email_logs",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmEmailLogRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "doctplEmailLogId", "doctplSnapshotId", "subject", "status", "recipientCount", "sentAt", "sourceEventId", "createdAt"}
)
public class CrmEmailLog {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "doctpl_email_log_id")
    public UUID doctplEmailLogId;
    @Column(name = "doctpl_snapshot_id")
    public UUID doctplSnapshotId;
    @Column(name = "subject")
    public String subject;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public EmailLogStatus status;
    @Column(name = "recipient_count")
    public Integer recipientCount;
    @Column(name = "sent_at")
    public Instant sentAt;
    @Column(name = "source_event_id")
    public UUID sourceEventId;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmEmailLog() {
    }
}
