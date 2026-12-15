package com.vn9melody.openerp.plugins.employee.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.IdClass;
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
 * Framework JPA entity for employee/EmployeeUpdateCampaignRecipient (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_update_campaign_recipients")
@IdClass(EmployeeUpdateCampaignRecipientEntity.Key.class)
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeeUpdateCampaignRecipient",
    pluginId = "employee",
    table = "plg_employee_update_campaign_recipients",
    schemaPattern = "^tenant_[0-9a-f]{8}_employee$",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "campaign_id", "employee_id", "status", "completed_at"},
    publicFields = {"tenant_id", "campaign_id", "employee_id", "status", "completed_at"}
)
public class EmployeeUpdateCampaignRecipientEntity {

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Id
    @Column(name = "campaign_id", nullable = false)
    public UUID campaignId;

    @Id
    @Column(name = "employee_id", nullable = false)
    public UUID employeeId;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "completed_at", nullable = true)
    public Instant completedAt;

    /** Composite identity of a campaign recipient row. */
    public static class Key implements java.io.Serializable {
        public UUID campaignId;
        public UUID employeeId;
        public Key() { }
        public Key(UUID campaignId, UUID employeeId) {
            this.campaignId = campaignId;
            this.employeeId = employeeId;
        }
        @Override public boolean equals(Object o) {
            if (!(o instanceof Key other)) return false;
            return java.util.Objects.equals(campaignId, other.campaignId)
                    && java.util.Objects.equals(employeeId, other.employeeId);
        }
        @Override public int hashCode() {
            return java.util.Objects.hash(campaignId, employeeId);
        }
    }

    public EmployeeUpdateCampaignRecipientEntity() {
    }

    public static EmployeeUpdateCampaignRecipientEntity from(Map<String, Object> row) {
        EmployeeUpdateCampaignRecipientEntity entity = new EmployeeUpdateCampaignRecipientEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "campaign_id", "employee_id", "status", "completed_at");
}
