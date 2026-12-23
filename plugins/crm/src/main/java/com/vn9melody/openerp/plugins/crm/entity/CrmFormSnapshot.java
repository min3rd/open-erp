package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmFormSnapshot -> crm_form_snapshots. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_form_snapshots")
@RegisterEntity(
    entityName = "CrmFormSnapshot",
    moduleKey = "crm",
    table = "crm_form_snapshots",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmFormSnapshotRepository",
    fields = {"id", "tenantId", "entityType", "entityId", "formId", "formVersion", "schemaJson", "customFieldsData", "systemLockedHash", "capturedAt", "createdBy"}
)
public class CrmFormSnapshot {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_type")
    public String entityType;
    @Column(name = "entity_id")
    public UUID entityId;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public String formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "schema_json")
    public JsonNode schemaJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "system_locked_hash")
    public String systemLockedHash;
    @Column(name = "captured_at")
    public Instant capturedAt;
    @Column(name = "created_by")
    public UUID createdBy;

    public CrmFormSnapshot() {
    }
}
