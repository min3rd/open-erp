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
 * Framework JPA entity for form/FormDefinition (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_form_definitions")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "FormDefinition",
    pluginId = "form",
    table = "plg_form_definitions",
    schemaPattern = "^tenant_[0-9a-f]{8}_form$",
    repositorySignature = "com.vn9melody.openerp.plugins.form.repository.FormRepository",
    fields = {"tenant_id", "slug", "title_text", "description", "document", "entity_mapping", "publish_status", "captcha", "close_at", "response_limit", "accept_responses", "latest_version", "created_by", "created_at", "updated_at"},
    publicFields = {"tenant_id", "slug", "title_text", "description", "document", "entity_mapping", "publish_status", "captcha", "close_at", "response_limit", "accept_responses", "latest_version", "created_by", "created_at", "updated_at"}
)
public class FormDefinitionEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "slug", nullable = true)
    public String slug;

    @Column(name = "title_text", nullable = true)
    public String titleText;

    @Column(name = "description", nullable = true)
    public String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "document", columnDefinition = "jsonb", nullable = true)
    public String document;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "entity_mapping", columnDefinition = "jsonb", nullable = true)
    public String entityMapping;

    @Column(name = "publish_status", nullable = true)
    public String publishStatus;

    @Column(name = "captcha", nullable = true)
    public String captcha;

    @Column(name = "close_at", nullable = true)
    public Instant closeAt;

    @Column(name = "response_limit", nullable = true)
    public Integer responseLimit;

    @Column(name = "accept_responses", nullable = true)
    public Boolean acceptResponses;

    @Column(name = "latest_version", nullable = true)
    public Integer latestVersion;

    @Column(name = "created_by", nullable = true)
    public UUID createdBy;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    public FormDefinitionEntity() {
    }

    public static FormDefinitionEntity from(Map<String, Object> row) {
        FormDefinitionEntity entity = new FormDefinitionEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "slug", "title_text", "description", "document", "entity_mapping", "publish_status", "captcha", "close_at", "response_limit", "accept_responses", "latest_version", "created_by", "created_at", "updated_at");
}
