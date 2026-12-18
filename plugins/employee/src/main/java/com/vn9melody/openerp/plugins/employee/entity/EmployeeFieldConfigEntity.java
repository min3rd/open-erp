package com.vn9melody.openerp.plugins.employee.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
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
 * Framework JPA entity for employee/EmployeeFieldConfig (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The table primary key is the composite {@code (tenant_id, field_key)}
 * (see V12.3.0), so the entity has no surrogate {@code id} column.</p>
 */
@Entity
@Table(name = "plg_employee_field_config")
@IdClass(EmployeeFieldConfigEntity.Key.class)
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeeFieldConfig",
    moduleKey = "employee",
    table = "plg_employee_field_config",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "field_key", "editable_by_employee", "requires_approval", "sort_order", "updated_by", "updated_at"},
    publicFields = {"tenant_id", "field_key", "editable_by_employee", "requires_approval", "sort_order", "updated_by", "updated_at"}
)
public class EmployeeFieldConfigEntity {

    @Id
    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Id
    @Column(name = "field_key", nullable = false)
    public String fieldKey;

    @Column(name = "editable_by_employee", nullable = true)
    public Boolean editableByEmployee;

    @Column(name = "requires_approval", nullable = true)
    public Boolean requiresApproval;

    @Column(name = "sort_order", nullable = true)
    public Integer sortOrder;

    @Column(name = "updated_by", nullable = true)
    public UUID updatedBy;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    /** Composite identity of a tenant field-config row. */
    public static class Key implements java.io.Serializable {
        public UUID tenantId;
        public String fieldKey;
        public Key() { }
        public Key(UUID tenantId, String fieldKey) {
            this.tenantId = tenantId;
            this.fieldKey = fieldKey;
        }
        @Override public boolean equals(Object o) {
            if (!(o instanceof Key other)) return false;
            return java.util.Objects.equals(tenantId, other.tenantId)
                    && java.util.Objects.equals(fieldKey, other.fieldKey);
        }
        @Override public int hashCode() {
            return java.util.Objects.hash(tenantId, fieldKey);
        }
    }

    public EmployeeFieldConfigEntity() {
    }

    public static EmployeeFieldConfigEntity from(Map<String, Object> row) {
        EmployeeFieldConfigEntity entity = new EmployeeFieldConfigEntity();
        if (row == null) {
            return entity;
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "field_key", "editable_by_employee", "requires_approval", "sort_order", "updated_by", "updated_at");
}
