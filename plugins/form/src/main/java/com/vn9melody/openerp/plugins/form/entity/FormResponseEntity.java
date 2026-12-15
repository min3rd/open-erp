package com.vn9melody.openerp.plugins.form.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Framework JPA entity for form/FormResponse (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_form_responses")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "FormResponse",
    pluginId = "form",
    table = "plg_form_responses",
    schemaPattern = "^tenant_[0-9a-f]{8}_form$",
    repositorySignature = "com.vn9melody.openerp.plugins.form.repository.FormRepository",
    fields = {"tenant_id", "form_id", "form_version", "answers", "responder_email", "submitted_by_user_id", "entity_write_status", "entity_write_error", "entity_write_event_id", "workflow_instance_id", "ip_hash", "idempotency_key", "status", "submitted_at"},
    publicFields = {"tenant_id", "form_id", "form_version", "answers", "responder_email", "submitted_by_user_id", "entity_write_status", "entity_write_error", "entity_write_event_id", "workflow_instance_id", "ip_hash", "idempotency_key", "status", "submitted_at"}
)
public class FormResponseEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "form_id", nullable = true)
    public UUID formId;

    @Column(name = "form_version", nullable = true)
    public Integer formVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "answers", columnDefinition = "jsonb", nullable = true)
    public String answers;

    @Column(name = "responder_email", nullable = true)
    public String responderEmail;

    @Column(name = "submitted_by_user_id", nullable = true)
    public UUID submittedByUserId;

    @Column(name = "entity_write_status", nullable = true)
    public String entityWriteStatus;

    @Column(name = "entity_write_error", nullable = true)
    public String entityWriteError;

    @Column(name = "entity_write_event_id", nullable = true)
    public UUID entityWriteEventId;

    @Column(name = "workflow_instance_id", nullable = true)
    public UUID workflowInstanceId;

    @Column(name = "ip_hash", nullable = true)
    public String ipHash;

    @Column(name = "idempotency_key", nullable = true)
    public String idempotencyKey;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "submitted_at", nullable = true)
    public Instant submittedAt;

    public FormResponseEntity() {
    }

    public static FormResponseEntity from(Map<String, Object> row) {
        FormResponseEntity entity = new FormResponseEntity();
        if (row == null) {
            return entity;
        }
        Object rawId = row.get("id");
        if (rawId != null) {
            entity.id = rawId instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(rawId));
        }
        Object rawTenant = row.get("tenant_id");
        if (rawTenant != null) {
            entity.tenantId = rawTenant instanceof UUID u ? u : UUID.fromString(String.valueOf(rawTenant));
        }
        for (String field : ALLOWED_FIELDS) {
            if (row.containsKey(field)) {
                entity.fields.put(field, row.get(field));
            }
        }
        return entity;
    }

    /** Snake_case column map for the tolerant service row readers. */
    public Map<String, Object> toRowMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("tenant_id", tenantId);
        for (String field : ALLOWED_FIELDS) {
            if (!"tenant_id".equals(field) && fields.containsKey(field)) {
                row.put(field, fields.get(field));
            }
        }
        return row;
    }

    @Transient
    public final Map<String, Object> fields = new LinkedHashMap<>();

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "form_id", "form_version", "answers", "responder_email", "submitted_by_user_id", "entity_write_status", "entity_write_error", "entity_write_event_id", "workflow_instance_id", "ip_hash", "idempotency_key", "status", "submitted_at");
}
