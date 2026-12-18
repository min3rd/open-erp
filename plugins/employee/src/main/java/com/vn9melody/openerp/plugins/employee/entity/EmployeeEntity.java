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
 * Framework JPA entity for employee/Employee (ADR-S21-004 1.3 §14.1.4 step 3).
 *
 * <p>Real {@code @Entity}/{@code @Table}/{@code @Column} mapping with fixed
 * compile-time column names and a Core-owned {@code @RegisterEntity} registry
 * record. The physical schema is selected by the Core persistence unit via
 * {@code SET LOCAL search_path = tenant_<id8>_<plugin>}; no table/column is
 * ever derived from a manifest string, request body or header.</p>
 */
@Entity
@Table(name = "plg_employee_profiles")
@DynamicInsert
@DynamicUpdate
@RegisterEntity(
    entityName = "Employee",
    moduleKey = "employee",
    table = "plg_employee_profiles",
    repositorySignature = "com.vn9melody.openerp.plugins.employee.repository.EmployeeRepository",
    fields = {"tenant_id", "employee_code", "user_id", "status", "employee_type", "full_name", "photo_url", "date_of_birth", "gender", "nationality", "marital_status", "national_id", "tax_code", "social_insurance_no", "health_insurance_no", "personal_email", "work_email", "phone", "current_address", "permanent_address", "emergency_contact_name", "emergency_contact_relationship", "emergency_contact_phone", "education_level", "school", "major", "graduation_year", "notes", "scope_sync_status", "updated_at", "archived_at", "version", "exit_date", "exit_reason"},
    publicFields = {"tenant_id", "employee_code", "user_id", "status", "employee_type", "full_name", "photo_url", "date_of_birth", "gender", "nationality", "marital_status", "national_id", "tax_code", "social_insurance_no", "health_insurance_no", "personal_email", "work_email", "phone", "current_address", "permanent_address", "emergency_contact_name", "emergency_contact_relationship", "emergency_contact_phone", "education_level", "school", "major", "graduation_year", "notes", "scope_sync_status", "updated_at", "archived_at", "version", "exit_date", "exit_reason"}
)
public class EmployeeEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "employee_code", nullable = true)
    public String employeeCode;

    @Column(name = "user_id", nullable = true)
    public UUID userId;

    @Column(name = "status", nullable = true)
    public String status;

    @Column(name = "employee_type", nullable = true)
    public String employeeType;

    @Column(name = "full_name", nullable = true)
    public String fullName;

    @Column(name = "photo_url", nullable = true)
    public String photoUrl;

    @Column(name = "date_of_birth", nullable = true)
    public LocalDate dateOfBirth;

    @Column(name = "gender", nullable = true)
    public String gender;

    @Column(name = "nationality", nullable = true)
    public String nationality;

    @Column(name = "marital_status", nullable = true)
    public String maritalStatus;

    @Column(name = "national_id", nullable = true)
    public String nationalId;

    @Column(name = "national_id_issue_date", nullable = true)
    public LocalDate nationalIdIssueDate;

    @Column(name = "national_id_issue_place", nullable = true)
    public String nationalIdIssuePlace;

    @Column(name = "tax_code", nullable = true)
    public String taxCode;

    @Column(name = "social_insurance_no", nullable = true)
    public String socialInsuranceNo;

    @Column(name = "health_insurance_no", nullable = true)
    public String healthInsuranceNo;

    @Column(name = "personal_email", nullable = true)
    public String personalEmail;

    @Column(name = "work_email", nullable = true)
    public String workEmail;

    @Column(name = "phone", nullable = true)
    public String phone;

    @Column(name = "current_address", nullable = true)
    public String currentAddress;

    @Column(name = "permanent_address", nullable = true)
    public String permanentAddress;

    @Column(name = "emergency_contact_name", nullable = true)
    public String emergencyContactName;

    @Column(name = "emergency_contact_relationship", nullable = true)
    public String emergencyContactRelationship;

    @Column(name = "emergency_contact_phone", nullable = true)
    public String emergencyContactPhone;

    @Column(name = "education_level", nullable = true)
    public String educationLevel;

    @Column(name = "school", nullable = true)
    public String school;

    @Column(name = "major", nullable = true)
    public String major;

    @Column(name = "graduation_year", nullable = true)
    public Integer graduationYear;

    @Column(name = "notes", nullable = true)
    public String notes;

    @Column(name = "scope_sync_status", nullable = true)
    public String scopeSyncStatus;

    @Column(name = "updated_at", nullable = true)
    public Instant updatedAt;

    @Column(name = "archived_at", nullable = true)
    public Instant archivedAt;

    @Column(name = "version", nullable = true)
    public Long version;

    @Column(name = "exit_date", nullable = true)
    public LocalDate exitDate;

    @Column(name = "exit_reason", nullable = true)
    public String exitReason;

    @Column(name = "created_at", nullable = true)
    public Instant createdAt;

    public EmployeeEntity() {
    }

    public static EmployeeEntity from(Map<String, Object> row) {
        EmployeeEntity entity = new EmployeeEntity();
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

    public static final List<String> ALLOWED_FIELDS = List.of("tenant_id", "employee_code", "user_id", "status", "employee_type", "full_name", "photo_url", "date_of_birth", "gender", "nationality", "marital_status", "national_id", "tax_code", "social_insurance_no", "health_insurance_no", "personal_email", "work_email", "phone", "current_address", "permanent_address", "emergency_contact_name", "emergency_contact_relationship", "emergency_contact_phone", "education_level", "school", "major", "graduation_year", "notes", "scope_sync_status", "updated_at", "archived_at", "version", "exit_date", "exit_reason");
}
