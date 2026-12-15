package com.vn9melody.openerp.plugins.form.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Framework JPA entity for form/FormFile (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_form_files")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "FormFile",
    pluginId = "form",
    table = "plg_form_files",
    schemaPattern = "^tenant_[0-9a-f]{8}_form$",
    repositorySignature = "com.vn9melody.openerp.plugins.form.repository.FormRepository",
    fields = {"tenant_id", "form_id", "response_id", "storage_key", "original_name", "content_type", "size_bytes", "scan_status", "scan_error", "created_at"},
    publicFields = {"tenant_id", "form_id", "response_id", "storage_key", "original_name", "content_type", "size_bytes", "scan_status", "scan_error", "created_at"}
)
public class FormFileEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "form_id", nullable = true)
    public UUID formId;

    @Column(name = "response_id", nullable = true)
    public UUID responseId;

    @Column(name = "storage_key", nullable = true)
    public String storageKey;

    @Column(name = "original_name", nullable = true)
    public String originalName;

    @Column(name = "content_type", nullable = true)
    public String contentType;

    @Column(name = "size_bytes", nullable = true)
    public Long sizeBytes;

    @Column(name = "scan_status", nullable = true)
    public String scanStatus;

    @Column(name = "scan_error", nullable = true)
    public String scanError;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    public FormFileEntity() {
    }

    public static FormFileEntity from(Map<String, Object> row) {
        FormFileEntity entity = new FormFileEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "form_id", "response_id", "storage_key", "original_name", "content_type", "size_bytes", "scan_status", "scan_error", "created_at");
}
