package com.vn9melody.openerp.plugins.employee.entity;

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
 * Framework JPA entity for employee/EmployeeChangeRequestStep (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_change_request_steps")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeeChangeRequestStep",
    pluginId = "employee",
    table = "plg_employee_change_request_steps",
    schemaPattern = "^tenant_[0-9a-f]{8}_employee$",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "request_id", "step_no", "approver_type", "approver_id", "status", "acted_by", "acted_at", "comment", "updated_at"},
    publicFields = {"tenant_id", "request_id", "step_no", "approver_type", "approver_id", "status", "acted_by", "acted_at", "comment", "updated_at"}
)
public class EmployeeChangeRequestStepEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "request_id", nullable = true)
    public UUID requestId;

    @Column(name = "step_no", nullable = true)
    public Integer stepNo;

    @Column(name = "approver_type", nullable = true)
    public String approverType;

    @Column(name = "approver_id", nullable = true)
    public UUID approverId;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "acted_by", nullable = true)
    public UUID actedBy;

    @Column(name = "acted_at", nullable = true)
    public Instant actedAt;

    @Column(name = "comment", nullable = true)
    public String comment;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    public EmployeeChangeRequestStepEntity() {
    }

    public static EmployeeChangeRequestStepEntity from(Map<String, Object> row) {
        EmployeeChangeRequestStepEntity entity = new EmployeeChangeRequestStepEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "request_id", "step_no", "approver_type", "approver_id", "status", "acted_by", "acted_at", "comment", "updated_at");
}
