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
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Framework JPA entity for employee/EmployeeDocument (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_documents")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "EmployeeDocument",
    moduleKey = "employee",
    table = "plg_employee_documents",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "employee_id", "document_type", "version", "storage_key", "file_name", "mime_type", "size_bytes", "checksum", "scan_status", "uploaded_by", "upload_source", "retention_until", "status", "updated_at"},
    publicFields = {"tenant_id", "employee_id", "document_type", "version", "storage_key", "file_name", "mime_type", "size_bytes", "checksum", "scan_status", "uploaded_by", "upload_source", "retention_until", "status", "updated_at"}
)
public class EmployeeDocumentEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "employee_id", nullable = true)
    public UUID employeeId;

    @Column(name = "document_type", nullable = true)
    public String documentType;

    @Column(name = "version", nullable = true)
    public Long version;

    @Column(name = "storage_key", nullable = true)
    public String storageKey;

    @Column(name = "file_name", nullable = true)
    public String fileName;

    @Column(name = "mime_type", nullable = true)
    public String mimeType;

    @Column(name = "size_bytes", nullable = true)
    public Long sizeBytes;

    @Column(name = "checksum", nullable = true)
    public String checksum;

    @Column(name = "scan_status", nullable = true)
    public String scanStatus;

    @Column(name = "uploaded_by", nullable = true)
    public UUID uploadedBy;

    @Column(name = "upload_source", nullable = true)
    public String uploadSource;

    @Column(name = "retention_until", nullable = true)
    public LocalDate retentionUntil;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    public EmployeeDocumentEntity() {
    }

    public static EmployeeDocumentEntity from(Map<String, Object> row) {
        EmployeeDocumentEntity entity = new EmployeeDocumentEntity();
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
        Object rawCreated = row.get("created_at");
        if (rawCreated != null) {
            entity.createdAt = rawCreated instanceof Instant instant ? instant
                    : Instant.parse(String.valueOf(rawCreated));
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
        row.put("created_at", createdAt);
        return row;
    }

    @Transient
    public final Map<String, Object> fields = new LinkedHashMap<>();

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "employee_id", "document_type", "version", "storage_key", "file_name", "mime_type", "size_bytes", "checksum", "scan_status", "uploaded_by", "upload_source", "retention_until", "status", "updated_at", "created_at");
}
