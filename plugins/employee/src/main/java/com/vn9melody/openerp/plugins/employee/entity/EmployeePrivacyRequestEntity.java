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
 * Framework JPA entity for employee/EmployeePrivacyRequest (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_privacy_requests")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeePrivacyRequest",
    moduleKey = "employee",
    table = "plg_employee_privacy_requests",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "subject_user_id", "employee_id", "request_type", "status", "payload", "due_at", "completed_at"},
    publicFields = {"tenant_id", "subject_user_id", "employee_id", "request_type", "status", "payload", "due_at", "completed_at"}
)
public class EmployeePrivacyRequestEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "subject_user_id", nullable = true)
    public UUID subjectUserId;

    @Column(name = "employee_id", nullable = true)
    public UUID employeeId;

    @Column(name = "request_type", nullable = true)
    public String requestType;

    @Column(name = "status", nullable = true)
    public String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = true)
    public String payload;

    @Column(name = "due_at", nullable = true)
    public Instant dueAt;

    @Column(name = "completed_at", nullable = true)
    public Instant completedAt;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    public EmployeePrivacyRequestEntity() {
    }

    public static EmployeePrivacyRequestEntity from(Map<String, Object> row) {
        EmployeePrivacyRequestEntity entity = new EmployeePrivacyRequestEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "subject_user_id", "employee_id", "request_type", "status", "payload", "due_at", "completed_at");
}
