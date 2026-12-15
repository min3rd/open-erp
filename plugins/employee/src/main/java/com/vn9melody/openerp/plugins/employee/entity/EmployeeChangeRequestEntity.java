package com.vn9melody.openerp.plugins.employee.entity;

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
 * Framework JPA entity for employee/EmployeeChangeRequest (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_change_requests")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeeChangeRequest",
    pluginId = "employee",
    table = "plg_employee_change_requests",
    schemaPattern = "^tenant_[0-9a-f]{8}_employee$",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "employee_id", "workflow_instance_id", "requested_by_user_id", "status", "current_step", "changes", "submitted_at", "reviewed_at", "rejection_reason", "version", "updated_at"},
    publicFields = {"tenant_id", "employee_id", "workflow_instance_id", "requested_by_user_id", "status", "current_step", "changes", "submitted_at", "reviewed_at", "rejection_reason", "version", "updated_at"}
)
public class EmployeeChangeRequestEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "employee_id", nullable = true)
    public UUID employeeId;

    @Column(name = "workflow_instance_id", nullable = true)
    public UUID workflowInstanceId;

    @Column(name = "requested_by_user_id", nullable = true)
    public UUID requestedByUserId;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "current_step", nullable = true)
    public Integer currentStep;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "changes", columnDefinition = "jsonb", nullable = true)
    public String changes;

    @Column(name = "submitted_at", nullable = true)
    public Instant submittedAt;

    @Column(name = "reviewed_at", nullable = true)
    public Instant reviewedAt;

    @Column(name = "rejection_reason", nullable = true)
    public String rejectionReason;

    @Column(name = "version", nullable = true)
    public Long version;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    public EmployeeChangeRequestEntity() {
    }

    public static EmployeeChangeRequestEntity from(Map<String, Object> row) {
        EmployeeChangeRequestEntity entity = new EmployeeChangeRequestEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "employee_id", "workflow_instance_id", "requested_by_user_id", "status", "current_step", "changes", "submitted_at", "reviewed_at", "rejection_reason", "version", "updated_at");
}
