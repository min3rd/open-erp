package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process employee directory port implemented by {@code employee} and
 * consumed by attendance and document-template (Sprint 22 / ADR-S22-002
 * §2.5.2 X2, X6). Replaces the cross-plugin contract views
 * {@code api_employee_identity_v}, {@code api_employee_assignment_v} and
 * {@code api_employee_profile_v}. Tenant is always the authenticated
 * {@code TenantContext}, never a caller parameter.
 */
public interface EmployeeDirectoryPort {

    Optional<EmployeeIdentityView> findIdentity(UUID employeeId);

    PageResult<EmployeeIdentityView> listIdentities(String status, int page, int size);

    Optional<EmployeeIdentityView> findIdentityByUserId(UUID userId);

    Optional<EmployeeIdentityView> findIdentityByCode(String employeeCode);

    PageResult<EmployeeAssignmentView> listAssignments(UUID employeeId, int page, int size);

    Optional<EmployeeProfileView> findProfile(UUID employeeId);

    PageResult<EmployeeProfileView> listProfiles(String status, int page, int size);

    /** Contract columns of {@code api_employee_identity_v}. */
    record EmployeeIdentityView(UUID employeeId, String employeeCode, String fullName, UUID userId,
                                String status, String employeeType, LocalDate exitDate,
                                Instant updatedAt) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("employee_id", employeeId);
            row.put("employee_code", employeeCode);
            row.put("full_name", fullName);
            row.put("user_id", userId);
            row.put("status", status);
            row.put("employee_type", employeeType);
            row.put("exit_date", exitDate);
            row.put("updated_at", updatedAt);
            return row;
        }
    }

    /** Contract columns of {@code api_employee_assignment_v}. */
    record EmployeeAssignmentView(UUID id, UUID employeeId, UUID branchId, UUID departmentId,
                                  String jobTitle, UUID managerEmployeeId, Boolean isPrimary,
                                  LocalDate validFrom, LocalDate validTo, String status,
                                  Instant updatedAt) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("employee_id", employeeId);
            row.put("branch_id", branchId);
            row.put("department_id", departmentId);
            row.put("job_title", jobTitle);
            row.put("manager_employee_id", managerEmployeeId);
            row.put("is_primary", isPrimary);
            row.put("valid_from", validFrom);
            row.put("valid_to", validTo);
            row.put("status", status);
            row.put("updated_at", updatedAt);
            return row;
        }
    }

    /** Contract columns of {@code api_employee_profile_v}. */
    record EmployeeProfileView(UUID id, String employeeCode, UUID userId, String status,
                               String employeeType, String fullName, LocalDate dateOfBirth,
                               String gender, String nationality, String maritalStatus,
                               String nationalId, LocalDate nationalIdIssueDate,
                               String nationalIdIssuePlace, String taxCode,
                               String socialInsuranceNo, String healthInsuranceNo,
                               String personalEmail, String workEmail, String phone,
                               String currentAddress, String permanentAddress,
                               String emergencyContactName, String emergencyContactRelationship,
                               String emergencyContactPhone, String educationLevel, String school,
                               String major, Integer graduationYear, LocalDate exitDate,
                               String exitReason, Instant createdAt, Instant updatedAt) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("employee_code", employeeCode);
            row.put("user_id", userId);
            row.put("status", status);
            row.put("employee_type", employeeType);
            row.put("full_name", fullName);
            row.put("date_of_birth", dateOfBirth);
            row.put("gender", gender);
            row.put("nationality", nationality);
            row.put("marital_status", maritalStatus);
            row.put("national_id", nationalId);
            row.put("national_id_issue_date", nationalIdIssueDate);
            row.put("national_id_issue_place", nationalIdIssuePlace);
            row.put("tax_code", taxCode);
            row.put("social_insurance_no", socialInsuranceNo);
            row.put("health_insurance_no", healthInsuranceNo);
            row.put("personal_email", personalEmail);
            row.put("work_email", workEmail);
            row.put("phone", phone);
            row.put("current_address", currentAddress);
            row.put("permanent_address", permanentAddress);
            row.put("emergency_contact_name", emergencyContactName);
            row.put("emergency_contact_relationship", emergencyContactRelationship);
            row.put("emergency_contact_phone", emergencyContactPhone);
            row.put("education_level", educationLevel);
            row.put("school", school);
            row.put("major", major);
            row.put("graduation_year", graduationYear);
            row.put("exit_date", exitDate);
            row.put("exit_reason", exitReason);
            row.put("created_at", createdAt);
            row.put("updated_at", updatedAt);
            return row;
        }
    }
}
