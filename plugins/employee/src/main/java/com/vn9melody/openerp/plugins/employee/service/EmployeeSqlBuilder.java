package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every one of the 62 query
 * descriptors in {@code plugins/employee/plugin.json} 1:1
 * (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5).
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants; tenant scoping comes strictly from the authenticated
 * {@code tenantId} parameter.</p>
 */
public final class EmployeeSqlBuilder {

    private static final String EMP_LIST_COLS =
            "t.id, t.employee_code, t.user_id, t.status, t.employee_type, t.full_name, "
            + "t.photo_url, t.work_email, t.phone, t.scope_sync_status, t.created_at, "
            + "t.updated_at, t.exit_date, t.exit_reason";
    private static final String EMP_FULL_COLS =
            "t.id, t.employee_code, t.user_id, t.status, t.employee_type, t.full_name, "
            + "t.photo_url, t.date_of_birth, t.gender, t.nationality, t.marital_status, "
            + "t.national_id, t.tax_code, t.social_insurance_no, t.health_insurance_no, "
            + "t.personal_email, t.work_email, t.phone, t.current_address, t.permanent_address, "
            + "t.emergency_contact_name, t.emergency_contact_relationship, t.emergency_contact_phone, "
            + "t.education_level, t.school, t.major, t.graduation_year, t.notes, "
            + "t.scope_sync_status, t.created_at, t.updated_at, t.archived_at, t.version, "
            + "t.exit_date, t.exit_reason";
    private static final String EMP_FULL_RET =
            "id, employee_code, user_id, status, employee_type, full_name, photo_url, "
            + "date_of_birth, gender, nationality, marital_status, national_id, tax_code, "
            + "social_insurance_no, health_insurance_no, personal_email, work_email, phone, "
            + "current_address, permanent_address, emergency_contact_name, "
            + "emergency_contact_relationship, emergency_contact_phone, education_level, "
            + "school, major, graduation_year, notes, scope_sync_status, created_at, "
            + "updated_at, archived_at, version, exit_date, exit_reason";
    private static final String EMP_CODE_COLS =
            "t.id, t.employee_code, t.user_id, t.full_name, t.status, t.exit_date, t.exit_reason";
    private static final String DIRECTORY_COLS =
            "t.id, t.employee_code, t.full_name, t.photo_url, t.work_email, t.phone, "
            + "t.employee_type, t.status";
    private static final String ASSIGNMENT_COLS =
            "t.id, t.employee_id, t.branch_id, t.department_id, t.job_title, "
            + "t.job_title_catalog_id, t.manager_employee_id, t.is_primary, "
            + "t.valid_from, t.valid_to, t.status, t.created_at";
    private static final String ASSIGNMENT_RET =
            "id, employee_id, branch_id, department_id, job_title, job_title_catalog_id, "
            + "manager_employee_id, is_primary, valid_from, valid_to, status, created_at";
    private static final String EMP_ASSIGNMENT_LIST_COLS =
            "t.id, t.employee_id, t.branch_id, t.department_id, t.job_title, t.is_primary, "
            + "t.valid_from, t.valid_to, t.status";
    private static final String ASSIGNMENT_MANAGER_COLS =
            "t.id, t.employee_id, t.manager_employee_id, t.is_primary, t.status, "
            + "t.valid_from, t.valid_to";
    private static final String CHANGE_REQ_LIST_COLS =
            "t.id, t.employee_id, t.requested_by_user_id, t.status, t.current_step, "
            + "t.submitted_at, t.reviewed_at, t.rejection_reason, t.version, t.created_at";
    private static final String CHANGE_REQ_DETAIL_COLS =
            "t.id, t.employee_id, t.requested_by_user_id, t.status, t.current_step, "
            + "t.changes, t.submitted_at, t.reviewed_at, t.rejection_reason, t.version, t.created_at";
    private static final String CHANGE_REQ_RET =
            "id, employee_id, requested_by_user_id, status, current_step, changes, "
            + "submitted_at, reviewed_at, rejection_reason, version, created_at";
    private static final String CHANGE_STEP_COLS =
            "t.id, t.request_id, t.step_no, t.approver_type, t.approver_id, t.status, "
            + "t.acted_by, t.acted_at, t.comment, t.created_at";
    private static final String CHANGE_STEP_RET =
            "id, request_id, step_no, approver_type, approver_id, status, acted_by, "
            + "acted_at, comment, created_at";
    private static final String FIELD_CONFIG_COLS =
            "t.field_key, t.editable_by_employee, t.requires_approval, t.sort_order, "
            + "t.updated_by, t.updated_at";
    private static final String FIELD_CONFIG_RET =
            "field_key, editable_by_employee, requires_approval, sort_order, updated_by, updated_at";
    private static final String DOCUMENT_COLS =
            "t.id, t.employee_id, t.document_type, t.version, t.storage_key, t.file_name, "
            + "t.mime_type, t.size_bytes, t.checksum, t.scan_status, t.uploaded_by, "
            + "t.upload_source, t.retention_until, t.status, t.created_at";
    private static final String DOCUMENT_RET =
            "id, employee_id, document_type, version, storage_key, file_name, mime_type, "
            + "size_bytes, checksum, scan_status, uploaded_by, upload_source, "
            + "retention_until, status, created_at";
    private static final String CONTRACT_COLS =
            "t.id, t.employee_id, t.contract_type, t.contract_no, t.start_date, "
            + "t.end_date, t.status, t.document_id, t.created_at";
    private static final String CONTRACT_RET =
            "id, employee_id, contract_type, contract_no, start_date, end_date, "
            + "status, document_id, created_at";
    private static final String REPORTING_COLS =
            "t.id, t.employee_id, t.manager_employee_id, t.relationship_type, "
            + "t.valid_from, t.valid_to, t.created_at";
    private static final String REPORTING_RET =
            "id, employee_id, manager_employee_id, relationship_type, valid_from, valid_to, created_at";
    private static final String REPORTING_ALL_COLS =
            "t.id, t.employee_id, t.manager_employee_id, t.relationship_type, "
            + "t.valid_from, t.valid_to";
    private static final String APPROVAL_CFG_COLS =
            "t.id, t.scope_type, t.scope_id, t.field_group, t.step_no, t.approver_type, "
            + "t.approver_id, t.created_at";
    private static final String APPROVAL_CFG_RET =
            "id, scope_type, scope_id, field_group, step_no, approver_type, approver_id, created_at";
    private static final String ONBOARDING_COLS =
            "t.id, t.employee_id, t.email, t.expires_at, t.status, t.submitted_at, "
            + "t.created_by, t.created_at";
    private static final String ONBOARDING_RET =
            "id, employee_id, email, expires_at, status, submitted_at, created_by, created_at";
    private static final String CAMPAIGN_COLS =
            "t.id, t.name, t.filter, t.deadline, t.status, t.created_by, t.created_at";
    private static final String CAMPAIGN_RET =
            "id, name, filter, deadline, status, created_by, created_at";
    private static final String RECIPIENT_COLS =
            "t.campaign_id, t.employee_id, t.status, t.completed_at";
    private static final String RECIPIENT_RET =
            "campaign_id, employee_id, status, completed_at";
    private static final String PRIVACY_COLS =
            "t.id, t.subject_user_id, t.employee_id, t.request_type, t.status, t.payload, "
            + "t.due_at, t.completed_at, t.created_at";
    private static final String PRIVACY_RET =
            "id, subject_user_id, employee_id, request_type, status, payload, due_at, "
            + "completed_at, created_at";
    private static final String CONSENT_COLS =
            "t.id, t.employee_id, t.purpose, t.status, t.granted_at, t.revoked_at, "
            + "t.source, t.created_at";
    private static final String CONSENT_RET =
            "id, employee_id, purpose, status, granted_at, revoked_at, source, created_at";
    private static final String INBOX_COLS =
            "t.event_id, t.tenant_id, t.idempotency_key, t.target_entity, t.aggregate_id, t.applied_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        DATE,
        TIMESTAMPTZ,
        JSONB
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private static final List<FieldSpec> EMP_INSERT_FIELDS = List.of(
            new FieldSpec("employee_code", "employee_code", ValueKind.PLAIN, false, false),
            new FieldSpec("full_name", "full_name", ValueKind.PLAIN, false, false),
            new FieldSpec("user_id", "user_id", ValueKind.UUID, true, true),
            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
            new FieldSpec("employee_type", "employee_type", ValueKind.PLAIN, true, false),
            new FieldSpec("photo_url", "photo_url", ValueKind.PLAIN, true, true),
            new FieldSpec("date_of_birth", "date_of_birth", ValueKind.DATE, true, true),
            new FieldSpec("gender", "gender", ValueKind.PLAIN, true, true),
            new FieldSpec("nationality", "nationality", ValueKind.PLAIN, true, true),
            new FieldSpec("marital_status", "marital_status", ValueKind.PLAIN, true, true),
            new FieldSpec("national_id", "national_id", ValueKind.PLAIN, true, true),
            new FieldSpec("tax_code", "tax_code", ValueKind.PLAIN, true, true),
            new FieldSpec("social_insurance_no", "social_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("health_insurance_no", "health_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("personal_email", "personal_email", ValueKind.PLAIN, true, true),
            new FieldSpec("work_email", "work_email", ValueKind.PLAIN, true, true),
            new FieldSpec("phone", "phone", ValueKind.PLAIN, true, true),
            new FieldSpec("current_address", "current_address", ValueKind.PLAIN, true, true),
            new FieldSpec("permanent_address", "permanent_address", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_name", "emergency_contact_name", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_relationship", "emergency_contact_relationship", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_phone", "emergency_contact_phone", ValueKind.PLAIN, true, true),
            new FieldSpec("education_level", "education_level", ValueKind.PLAIN, true, true),
            new FieldSpec("school", "school", ValueKind.PLAIN, true, true),
            new FieldSpec("major", "major", ValueKind.PLAIN, true, true),
            new FieldSpec("graduation_year", "graduation_year", ValueKind.PLAIN, true, true),
            new FieldSpec("notes", "notes", ValueKind.PLAIN, true, true),
            new FieldSpec("exit_date", "exit_date", ValueKind.DATE, true, true),
            new FieldSpec("exit_reason", "exit_reason", ValueKind.PLAIN, true, true));

    private static final List<FieldSpec> EMP_CROSS_PLUGIN_INSERT_FIELDS;

    static {
        List<FieldSpec> list = new ArrayList<>(EMP_INSERT_FIELDS.size() + 1);
        list.add(new FieldSpec("id", "aggregate_id", ValueKind.UUID, false, false));
        list.addAll(EMP_INSERT_FIELDS);
        EMP_CROSS_PLUGIN_INSERT_FIELDS = List.copyOf(list);
    }

    private static final List<FieldSpec> EMP_UPDATE_FIELDS = List.of(
            new FieldSpec("employee_code", "employee_code", ValueKind.PLAIN, true, false),
            new FieldSpec("full_name", "full_name", ValueKind.PLAIN, true, false),
            new FieldSpec("user_id", "user_id", ValueKind.UUID, true, false),
            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
            new FieldSpec("employee_type", "employee_type", ValueKind.PLAIN, true, false),
            new FieldSpec("photo_url", "photo_url", ValueKind.PLAIN, true, true),
            new FieldSpec("date_of_birth", "date_of_birth", ValueKind.DATE, true, true),
            new FieldSpec("gender", "gender", ValueKind.PLAIN, true, true),
            new FieldSpec("nationality", "nationality", ValueKind.PLAIN, true, true),
            new FieldSpec("marital_status", "marital_status", ValueKind.PLAIN, true, true),
            new FieldSpec("national_id", "national_id", ValueKind.PLAIN, true, true),
            new FieldSpec("tax_code", "tax_code", ValueKind.PLAIN, true, true),
            new FieldSpec("social_insurance_no", "social_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("health_insurance_no", "health_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("personal_email", "personal_email", ValueKind.PLAIN, true, true),
            new FieldSpec("work_email", "work_email", ValueKind.PLAIN, true, true),
            new FieldSpec("phone", "phone", ValueKind.PLAIN, true, true),
            new FieldSpec("current_address", "current_address", ValueKind.PLAIN, true, true),
            new FieldSpec("permanent_address", "permanent_address", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_name", "emergency_contact_name", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_relationship", "emergency_contact_relationship", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_phone", "emergency_contact_phone", ValueKind.PLAIN, true, true),
            new FieldSpec("education_level", "education_level", ValueKind.PLAIN, true, true),
            new FieldSpec("school", "school", ValueKind.PLAIN, true, true),
            new FieldSpec("major", "major", ValueKind.PLAIN, true, true),
            new FieldSpec("graduation_year", "graduation_year", ValueKind.PLAIN, true, true),
            new FieldSpec("notes", "notes", ValueKind.PLAIN, true, true),
            new FieldSpec("scope_sync_status", "scope_sync_status", ValueKind.PLAIN, true, false),
            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false),
            new FieldSpec("version", "version", ValueKind.PLAIN, true, false),
            new FieldSpec("exit_date", "exit_date", ValueKind.DATE, true, true),
            new FieldSpec("exit_reason", "exit_reason", ValueKind.PLAIN, true, true));

    private static final List<FieldSpec> EMP_ANONYMIZE_FIELDS = List.of(
            new FieldSpec("full_name", "full_name", ValueKind.PLAIN, false, false),
            new FieldSpec("photo_url", "photo_url", ValueKind.PLAIN, true, true),
            new FieldSpec("user_id", "user_id", ValueKind.UUID, true, true),
            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
            new FieldSpec("date_of_birth", "date_of_birth", ValueKind.DATE, true, true),
            new FieldSpec("gender", "gender", ValueKind.PLAIN, true, true),
            new FieldSpec("nationality", "nationality", ValueKind.PLAIN, true, true),
            new FieldSpec("marital_status", "marital_status", ValueKind.PLAIN, true, true),
            new FieldSpec("national_id", "national_id", ValueKind.PLAIN, true, true),
            new FieldSpec("tax_code", "tax_code", ValueKind.PLAIN, true, true),
            new FieldSpec("social_insurance_no", "social_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("health_insurance_no", "health_insurance_no", ValueKind.PLAIN, true, true),
            new FieldSpec("personal_email", "personal_email", ValueKind.PLAIN, true, true),
            new FieldSpec("work_email", "work_email", ValueKind.PLAIN, true, true),
            new FieldSpec("phone", "phone", ValueKind.PLAIN, true, true),
            new FieldSpec("current_address", "current_address", ValueKind.PLAIN, true, true),
            new FieldSpec("permanent_address", "permanent_address", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_name", "emergency_contact_name", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_relationship", "emergency_contact_relationship", ValueKind.PLAIN, true, true),
            new FieldSpec("emergency_contact_phone", "emergency_contact_phone", ValueKind.PLAIN, true, true),
            new FieldSpec("education_level", "education_level", ValueKind.PLAIN, true, true),
            new FieldSpec("school", "school", ValueKind.PLAIN, true, true),
            new FieldSpec("major", "major", ValueKind.PLAIN, true, true),
            new FieldSpec("graduation_year", "graduation_year", ValueKind.PLAIN, true, true),
            new FieldSpec("notes", "notes", ValueKind.PLAIN, true, true),
            new FieldSpec("scope_sync_status", "scope_sync_status", ValueKind.PLAIN, true, false),
            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false));

    private EmployeeSqlBuilder() {
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- EMPLOYEE PROFILES ---
            case "employee.list" -> employeeList(params, tenantId);
            case "employee.get" -> getOne(
                    "plg_employee_profiles", EMP_FULL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "employee.get_by_code" -> getOne(
                    "plg_employee_profiles", EMP_CODE_COLS,
                    List.of("t.tenant_id = ?", "LOWER(t.employee_code) = LOWER(?)"),
                    List.of(tenantId, requireParam(params, "employee_code")));
            case "employee.get_by_user" -> getOne(
                    "plg_employee_profiles", EMP_FULL_COLS,
                    List.of("t.tenant_id = ?", "t.user_id = ?"),
                    List.of(tenantId, requireUuid(params, "user_id")));
            case "employee.insert" -> insert(
                    "plg_employee_profiles", EMP_INSERT_FIELDS, EMP_FULL_RET, params, tenantId);
            case "employee.anonymize" -> update(
                    "plg_employee_profiles", EMP_ANONYMIZE_FIELDS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_code, full_name, status", params);
            case "employee.update" -> update(
                    "plg_employee_profiles", EMP_UPDATE_FIELDS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    EMP_FULL_RET, params);
            case "employee.mark_scope_sync" -> update(
                    "plg_employee_profiles",
                    List.of(
                            new FieldSpec("scope_sync_status", "scope_sync_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, scope_sync_status, updated_at", params);
            case "employee.link_user" -> update(
                    "plg_employee_profiles",
                    List.of(
                            new FieldSpec("user_id", "user_id", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("version", "version", ValueKind.PLAIN, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_code, user_id, full_name, status, scope_sync_status, updated_at, version",
                    params);
            case "directory.list" -> directoryList(params, tenantId);

            // --- ASSIGNMENTS ---
            case "assignment.list" -> pagedList(
                    "plg_employee_assignments", ASSIGNMENT_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "t.valid_from DESC", params, 100, 200);
            case "employee.assignment.list" -> employeeAssignmentList(params, tenantId);
            case "assignment.list_by_manager" -> unpagedList(
                    "plg_employee_assignments", ASSIGNMENT_MANAGER_COLS,
                    List.of("t.tenant_id = ?", "t.manager_employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "manager_employee_id")),
                    "t.id ASC", 200);
            case "assignment.insert" -> insert(
                    "plg_employee_assignments",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, false, false),
                            new FieldSpec("department_id", "department_id", ValueKind.UUID, false, false),
                            new FieldSpec("job_title", "job_title", ValueKind.PLAIN, false, false),
                            new FieldSpec("job_title_catalog_id", "job_title_catalog_id", ValueKind.UUID, true, true),
                            new FieldSpec("manager_employee_id", "manager_employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("is_primary", "is_primary", ValueKind.PLAIN, true, false),
                            new FieldSpec("valid_from", "valid_from", ValueKind.DATE, false, false),
                            new FieldSpec("valid_to", "valid_to", ValueKind.DATE, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false)),
                    ASSIGNMENT_RET, params, tenantId);

            // --- CHANGE REQUESTS & STEPS ---
            case "change_request.list" -> changeRequestList(params, tenantId);
            case "change_request.get" -> getOne(
                    "plg_employee_change_requests", CHANGE_REQ_DETAIL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "change_request.insert" -> insert(
                    "plg_employee_change_requests",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("requested_by_user_id", "requested_by_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("current_step", "current_step", ValueKind.PLAIN, true, false),
                            new FieldSpec("changes", "changes", ValueKind.JSONB, false, false),
                            new FieldSpec("submitted_at", "submitted_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("version", "version", ValueKind.PLAIN, true, false),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true)),
                    CHANGE_REQ_RET, params, tenantId);
            case "change_request.update_status" -> update(
                    "plg_employee_change_requests",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("current_step", "current_step", ValueKind.PLAIN, false, false),
                            new FieldSpec("reviewed_at", "reviewed_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("rejection_reason", "rejection_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    CHANGE_REQ_RET, params);
            case "change_request.set_workflow" -> update(
                    "plg_employee_change_requests",
                    List.of(new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, workflow_instance_id", params);
            case "change_request_step.list" -> pagedList(
                    "plg_employee_change_request_steps", CHANGE_STEP_COLS,
                    List.of("t.tenant_id = ?", "t.request_id = ?"),
                    List.of(tenantId, requireUuid(params, "request_id")),
                    "t.step_no ASC", params, 100, 200);
            case "change_request_step.insert" -> insert(
                    "plg_employee_change_request_steps",
                    List.of(
                            new FieldSpec("request_id", "request_id", ValueKind.UUID, false, false),
                            new FieldSpec("step_no", "step_no", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_type", "approver_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_id", "approver_id", ValueKind.UUID, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false)),
                    CHANGE_STEP_RET, params, tenantId);
            case "change_request_step.update" -> update(
                    "plg_employee_change_request_steps",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("acted_by", "acted_by", ValueKind.UUID, true, true),
                            new FieldSpec("acted_at", "acted_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("comment", "comment", ValueKind.PLAIN, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, request_id, status, acted_by, acted_at, comment", params);

            // --- FIELD CONFIG ---
            case "field_config.list" -> pagedList(
                    "plg_employee_field_config", FIELD_CONFIG_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.sort_order ASC", params, 200, 200);
            case "field_config.insert" -> insert(
                    "plg_employee_field_config",
                    List.of(
                            new FieldSpec("field_key", "field_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("editable_by_employee", "editable_by_employee", ValueKind.PLAIN, false, false),
                            new FieldSpec("requires_approval", "requires_approval", ValueKind.PLAIN, false, false),
                            new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    FIELD_CONFIG_RET, params, tenantId);
            case "field_config.update" -> update(
                    "plg_employee_field_config",
                    List.of(
                            new FieldSpec("editable_by_employee", "editable_by_employee", ValueKind.PLAIN, false, false),
                            new FieldSpec("requires_approval", "requires_approval", ValueKind.PLAIN, false, false),
                            new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.field_key = ?"),
                    List.of(tenantId, requireParam(params, "field_key")),
                    FIELD_CONFIG_RET, params);

            // --- DOCUMENTS ---
            case "document.list" -> pagedList(
                    "plg_employee_documents", DOCUMENT_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "t.created_at DESC", params, 100, 200);
            case "document.get" -> getOne(
                    "plg_employee_documents", DOCUMENT_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "document.insert" -> insert(
                    "plg_employee_documents",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("document_type", "document_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("file_name", "file_name", ValueKind.PLAIN, false, false),
                            new FieldSpec("mime_type", "mime_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("size_bytes", "size_bytes", ValueKind.PLAIN, false, false),
                            new FieldSpec("checksum", "checksum", ValueKind.PLAIN, true, true),
                            new FieldSpec("scan_status", "scan_status", ValueKind.PLAIN, true, false),
                            new FieldSpec("uploaded_by", "uploaded_by", ValueKind.UUID, true, true),
                            new FieldSpec("upload_source", "upload_source", ValueKind.PLAIN, true, false),
                            new FieldSpec("retention_until", "retention_until", ValueKind.DATE, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false)),
                    DOCUMENT_RET, params, tenantId);
            case "document.update_scan" -> update(
                    "plg_employee_documents",
                    List.of(
                            new FieldSpec("scan_status", "scan_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    DOCUMENT_RET, params);

            // --- OUTBOX ---
            case "outbox.insert" -> insert(
                    "plg_employee_outbox",
                    List.of(
                            new FieldSpec("event_type", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("aggregate_id", "aggregate_id", ValueKind.UUID, false, false),
                            new FieldSpec("payload", "payload", ValueKind.JSONB, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("retry_count", "retry_count", ValueKind.PLAIN, true, false),
                            new FieldSpec("next_retry_at", "next_retry_at", ValueKind.TIMESTAMPTZ, true, true)),
                    "id, event_type, aggregate_id, status, created_at", params, tenantId);

            // --- CONTRACTS ---
            case "contract.list" -> unpagedList(
                    "plg_employee_contracts", CONTRACT_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "t.start_date DESC", 100);
            case "contract.insert" -> insert(
                    "plg_employee_contracts",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("contract_type", "contract_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("contract_no", "contract_no", ValueKind.PLAIN, false, false),
                            new FieldSpec("start_date", "start_date", ValueKind.DATE, false, false),
                            new FieldSpec("end_date", "end_date", ValueKind.DATE, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("document_id", "document_id", ValueKind.UUID, true, true)),
                    CONTRACT_RET, params, tenantId);
            case "contract.update" -> update(
                    "plg_employee_contracts",
                    List.of(
                            new FieldSpec("contract_type", "contract_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("contract_no", "contract_no", ValueKind.PLAIN, false, false),
                            new FieldSpec("start_date", "start_date", ValueKind.DATE, false, false),
                            new FieldSpec("end_date", "end_date", ValueKind.DATE, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("document_id", "document_id", ValueKind.UUID, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    CONTRACT_RET, params);

            // --- REPORTING ---
            case "reporting.list" -> unpagedList(
                    "plg_employee_reporting_relationships", REPORTING_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "t.id ASC", 100);
            case "reporting.list_all" -> unpagedList(
                    "plg_employee_reporting_relationships", REPORTING_ALL_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.id ASC", 5000);
            case "reporting.insert" -> insert(
                    "plg_employee_reporting_relationships",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("manager_employee_id", "manager_employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("relationship_type", "relationship_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("valid_from", "valid_from", ValueKind.DATE, false, false),
                            new FieldSpec("valid_to", "valid_to", ValueKind.DATE, true, true)),
                    REPORTING_RET, params, tenantId);
            case "reporting.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_employee_reporting_relationships t "
                    + "WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));

            // --- APPROVAL CONFIG ---
            case "approval_config.list" -> approvalConfigList(params, tenantId);
            case "approval_config.insert" -> insert(
                    "plg_employee_approval_config",
                    List.of(
                            new FieldSpec("scope_type", "scope_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scope_id", "scope_id", ValueKind.UUID, true, true),
                            new FieldSpec("field_group", "field_group", ValueKind.PLAIN, false, false),
                            new FieldSpec("step_no", "step_no", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_type", "approver_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_id", "approver_id", ValueKind.UUID, true, true)),
                    APPROVAL_CFG_RET, params, tenantId);
            case "approval_config.update" -> update(
                    "plg_employee_approval_config",
                    List.of(
                            new FieldSpec("scope_type", "scope_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scope_id", "scope_id", ValueKind.UUID, true, true),
                            new FieldSpec("field_group", "field_group", ValueKind.PLAIN, false, false),
                            new FieldSpec("step_no", "step_no", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_type", "approver_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("approver_id", "approver_id", ValueKind.UUID, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    APPROVAL_CFG_RET, params);
            case "approval_config.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_employee_approval_config t "
                    + "WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));

            // --- ONBOARDING ---
            case "onboarding.list" -> onboardingList(params, tenantId);
            case "onboarding.get" -> getOne(
                    "plg_employee_onboarding_invites", ONBOARDING_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "onboarding.get_by_token" -> getOne(
                    "plg_employee_onboarding_invites", ONBOARDING_COLS,
                    List.of("t.tenant_id = ?", "t.token_hash = ?"),
                    List.of(tenantId, requireParam(params, "token_hash")));
            case "onboarding.insert" -> insert(
                    "plg_employee_onboarding_invites",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("email", "email", ValueKind.PLAIN, false, false),
                            new FieldSpec("token_hash", "token_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("expires_at", "expires_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    ONBOARDING_RET, params, tenantId);
            case "onboarding.update_status" -> onboardingUpdateStatus(params, tenantId);

            // --- CAMPAIGNS & RECIPIENTS ---
            case "campaign.list" -> campaignList(params, tenantId);
            case "campaign.get" -> getOne(
                    "plg_employee_update_campaigns", CAMPAIGN_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "campaign.insert" -> insert(
                    "plg_employee_update_campaigns",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("filter", "filter", ValueKind.JSONB, false, false),
                            new FieldSpec("deadline", "deadline", ValueKind.DATE, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    CAMPAIGN_RET, params, tenantId);
            case "campaign.update_status" -> campaignUpdateStatus(params, tenantId);
            case "campaign_recipient.list" -> campaignRecipientList(params, tenantId);
            case "campaign_recipient.insert" -> insert(
                    "plg_employee_update_campaign_recipients",
                    List.of(
                            new FieldSpec("campaign_id", "campaign_id", ValueKind.UUID, false, false),
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("completed_at", "completed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    RECIPIENT_RET, params, tenantId);
            case "campaign_recipient.skip_pending" -> campaignRecipientSkipPending(params, tenantId);

            // --- PRIVACY & CONSENTS ---
            case "privacy.list" -> privacyList(params, tenantId);
            case "privacy.get" -> getOne(
                    "plg_employee_privacy_requests", PRIVACY_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "privacy.insert" -> insert(
                    "plg_employee_privacy_requests",
                    List.of(
                            new FieldSpec("subject_user_id", "subject_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("request_type", "request_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("payload", "payload", ValueKind.JSONB, false, false),
                            new FieldSpec("due_at", "due_at", ValueKind.TIMESTAMPTZ, true, true)),
                    PRIVACY_RET, params, tenantId);
            case "privacy.update_status" -> update(
                    "plg_employee_privacy_requests",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("completed_at", "completed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    PRIVACY_RET, params);
            case "consent.list" -> consentList(params, tenantId);
            case "consent.get_by_key" -> getOne(
                    "plg_employee_consents", CONSENT_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?", "t.purpose = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id"), requireParam(params, "purpose")));
            case "consent.insert" -> insert(
                    "plg_employee_consents",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("purpose", "purpose", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("granted_at", "granted_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("revoked_at", "revoked_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, true, true)),
                    CONSENT_RET, params, tenantId);
            case "consent.update" -> update(
                    "plg_employee_consents",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("granted_at", "granted_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("revoked_at", "revoked_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    CONSENT_RET, params);

            // --- CROSS-PLUGIN INBOX & WRITE (TASK-623) ---
            case "employee.cross_plugin_inbox.get" -> unpagedList(
                    "plg_employee_cross_plugin_inbox", INBOX_COLS,
                    List.of("t.tenant_id = ?", "t.event_id = ?"),
                    List.of(tenantId, requireUuid(params, "event_id")),
                    "t.event_id ASC", 1);
            case "employee.cross_plugin_inbox.by_key" -> unpagedList(
                    "plg_employee_cross_plugin_inbox", INBOX_COLS,
                    List.of("t.tenant_id = ?", "t.idempotency_key = ?"),
                    List.of(tenantId, requireParam(params, "idempotency_key")),
                    "t.event_id ASC", 1);
            case "employee.cross_plugin_inbox.insert" -> insert(
                    "plg_employee_cross_plugin_inbox",
                    List.of(
                            new FieldSpec("event_id", "event_id", ValueKind.UUID, false, false),
                            new FieldSpec("idempotency_key", "idempotency_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("target_entity", "target_entity", ValueKind.PLAIN, false, false),
                            new FieldSpec("aggregate_id", "aggregate_id", ValueKind.PLAIN, true, true)),
                    "event_id, aggregate_id", params, tenantId);
            case "employee.cross_plugin_write.insert" -> insert(
                    "plg_employee_profiles", EMP_CROSS_PLUGIN_INSERT_FIELDS,
                    "id, employee_code, full_name, status", params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported employee queryId: " + queryId);
        };
    }

    private static PluginSqlQuery employeeList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);

        addOptionalEq(where, args, "t.status", params.get("status"));
        addOptionalEq(where, args, "t.employee_type", params.get("employee_type"));

        Object qRaw = params.get("q");
        if (qRaw != null && !String.valueOf(qRaw).isEmpty()) {
            String pattern = "%" + qRaw + "%";
            where.add("(t.employee_code ILIKE ? OR t.full_name ILIKE ? "
                    + "OR t.work_email ILIKE ? OR t.personal_email ILIKE ?)");
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }

        Object branchId = params.get("branch_id");
        if (branchId != null) {
            where.add("EXISTS (SELECT 1 FROM plg_employee_assignments e "
                    + "WHERE e.employee_id = t.id AND e.branch_id = ? AND e.tenant_id = ?)");
            args.add(toUuid(branchId));
            args.add(tenantId);
        }

        Object branchIdsRaw = params.get("branch_ids");
        if (branchIdsRaw != null) {
            List<UUID> branchIds = toUuidList(branchIdsRaw);
            if (branchIds.isEmpty()) {
                where.add("1 = 0");
            } else {
                List<String> marks = new ArrayList<>(branchIds.size());
                for (UUID b : branchIds) {
                    marks.add("?");
                    args.add(b);
                }
                where.add("EXISTS (SELECT 1 FROM plg_employee_assignments e "
                        + "WHERE e.employee_id = t.id AND e.branch_id IN ("
                        + String.join(", ", marks) + ") AND e.tenant_id = ?)");
                args.add(tenantId);
            }
        }

        Object departmentId = params.get("department_id");
        if (departmentId != null) {
            where.add("EXISTS (SELECT 1 FROM plg_employee_assignments e "
                    + "WHERE e.employee_id = t.id AND e.department_id = ? AND e.tenant_id = ?)");
            args.add(toUuid(departmentId));
            args.add(tenantId);
        }

        return pagedList("plg_employee_profiles", EMP_LIST_COLS, where, args,
                "t.created_at DESC", params, 20, 100);
    }

    private static PluginSqlQuery directoryList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.status", params.get("status"));
        addOptionalEq(where, args, "t.employee_type", params.get("employee_type"));

        Object qRaw = params.get("q");
        if (qRaw != null && !String.valueOf(qRaw).isEmpty()) {
            String pattern = "%" + qRaw + "%";
            where.add("(t.employee_code ILIKE ? OR t.full_name ILIKE ? OR t.work_email ILIKE ?)");
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }
        return pagedList("plg_employee_profiles", DIRECTORY_COLS, where, args,
                "t.full_name ASC", params, 20, 100);
    }

    private static PluginSqlQuery employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (params.get("employee_id") != null) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        addOptionalEq(where, args, "t.status", params.get("status"));
        return pagedList("plg_employee_assignments", EMP_ASSIGNMENT_LIST_COLS, where, args,
                "t.valid_from DESC", params, 200, 500);
    }

    private static PluginSqlQuery changeRequestList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.status", params.get("status"));
        if (params.get("employee_id") != null) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        return pagedList("plg_employee_change_requests", CHANGE_REQ_LIST_COLS, where, args,
                "t.submitted_at DESC", params, 20, 100);
    }

    private static PluginSqlQuery approvalConfigList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.scope_type", params.get("scope_type"));
        addOptionalEq(where, args, "t.field_group", params.get("field_group"));
        return pagedList("plg_employee_approval_config", APPROVAL_CFG_COLS, where, args,
                "t.step_no ASC, t.scope_type ASC, t.field_group ASC", params, 200, 200);
    }

    private static PluginSqlQuery onboardingList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.status", params.get("status"));
        Object email = params.get("email");
        if (email != null) {
            where.add("LOWER(t.email) = LOWER(?)");
            args.add(email);
        }
        return pagedList("plg_employee_onboarding_invites", ONBOARDING_COLS, where, args,
                "t.created_at DESC", params, 20, 100);
    }

    private static PluginSqlQuery onboardingUpdateStatus(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> whereArgs = new ArrayList<>();
        where.add("t.tenant_id = ?");
        whereArgs.add(tenantId);
        where.add("t.id = ?");
        whereArgs.add(requireUuid(params, "id"));
        addOptionalEq(where, whereArgs, "t.status", params.get("expected_status"));
        return update(
                "plg_employee_onboarding_invites",
                List.of(
                        new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                        new FieldSpec("submitted_at", "submitted_at", ValueKind.TIMESTAMPTZ, true, true),
                        new FieldSpec("payload", "payload", ValueKind.JSONB, true, true)),
                where, whereArgs, ONBOARDING_RET, params);
    }

    private static PluginSqlQuery campaignList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.status", params.get("status"));
        return pagedList("plg_employee_update_campaigns", CAMPAIGN_COLS, where, args,
                "t.created_at DESC", params, 20, 100);
    }

    private static PluginSqlQuery campaignUpdateStatus(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> whereArgs = new ArrayList<>();
        where.add("t.tenant_id = ?");
        whereArgs.add(tenantId);
        where.add("t.id = ?");
        whereArgs.add(requireUuid(params, "id"));
        addOptionalEq(where, whereArgs, "t.status", params.get("expected_status"));
        return update(
                "plg_employee_update_campaigns",
                List.of(new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                where, whereArgs, CAMPAIGN_RET, params);
    }

    private static PluginSqlQuery campaignRecipientList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        where.add("t.campaign_id = ?");
        args.add(requireUuid(params, "campaign_id"));
        addOptionalEq(where, args, "t.status", params.get("status"));
        return pagedList("plg_employee_update_campaign_recipients", RECIPIENT_COLS, where, args,
                "t.employee_id ASC", params, 20, 100);
    }

    private static PluginSqlQuery campaignRecipientSkipPending(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> whereArgs = new ArrayList<>();
        where.add("t.tenant_id = ?");
        whereArgs.add(tenantId);
        where.add("t.campaign_id = ?");
        whereArgs.add(requireUuid(params, "campaign_id"));
        addOptionalEq(where, whereArgs, "t.status", params.get("from_status"));
        return update(
                "plg_employee_update_campaign_recipients",
                List.of(new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                where, whereArgs, RECIPIENT_RET, params);
    }

    private static PluginSqlQuery privacyList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        addOptionalEq(where, args, "t.status", params.get("status"));
        if (params.get("employee_id") != null) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        return pagedList("plg_employee_privacy_requests", PRIVACY_COLS, where, args,
                "t.created_at DESC", params, 20, 100);
    }

    private static PluginSqlQuery consentList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        where.add("t.employee_id = ?");
        args.add(requireUuid(params, "employee_id"));
        addOptionalEq(where, args, "t.purpose", params.get("purpose"));
        return pagedList("plg_employee_consents", CONSENT_COLS, where, args,
                "t.purpose ASC", params, 200, 200);
    }

    private static void addOptionalEq(List<String> where, List<Object> args,
                                      String column, Object value) {
        if (value != null) {
            where.add(column + " = ?");
            args.add(value);
        }
    }

    private static PluginSqlQuery getOne(String table, String cols,
                                         List<String> where, List<Object> args) {
        String sql = "SELECT " + cols + " FROM " + table + " t WHERE "
                + String.join(" AND ", where) + " LIMIT 1";
        return PluginSqlQuery.read(sql, args);
    }

    private static PluginSqlQuery unpagedList(String table, String cols,
                                              List<String> where, List<Object> baseArgs,
                                              String orderBy, int maxRows) {
        int size = Math.max(1, Math.min(20, Math.max(1, maxRows)));
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(0);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery pagedList(String table, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery insert(String table, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    columns.add(spec.column());
                    placeholders.add(placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            columns.add(spec.column());
            placeholders.add(placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        columns.add("tenant_id");
        placeholders.add("?");
        args.add(tenantId);
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", placeholders) + ") RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery update(String table, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        List<String> assignments = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    assignments.add(spec.column() + " = " + placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            assignments.add(spec.column() + " = " + placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for table " + table);
        }
        args.addAll(whereArgs);
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE " + String.join(" AND ", where) + " RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static String placeholder(ValueKind kind) {
        return kind == ValueKind.JSONB ? "CAST(? AS jsonb)" : "?";
    }

    private static Object convertValue(Object raw, ValueKind kind) {
        if (raw == null) {
            return null;
        }
        return switch (kind) {
            case UUID -> toUuid(raw);
            case DATE -> toLocalDate(raw);
            case TIMESTAMPTZ -> toTimestamp(raw);
            case JSONB -> raw instanceof String s ? s : String.valueOf(raw);
            case PLAIN -> raw;
        };
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Object requireParam(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value;
    }

    private static UUID requireUuid(Map<String, ?> params, String key) {
        return toUuid(requireParam(params, key));
    }

    private static UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID u) {
            return u;
        }
        return UUID.fromString(String.valueOf(value).trim());
    }

    private static List<UUID> toUuidList(Object value) {
        if (value instanceof Collection<?> col) {
            List<UUID> out = new ArrayList<>(col.size());
            for (Object item : col) {
                if (item != null) {
                    out.add(toUuid(item));
                }
            }
            return out;
        }
        return List.of(toUuid(value));
    }

    private static LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value).trim());
    }

    private static Object toTimestamp(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof OffsetDateTime || value instanceof Instant) {
            return value;
        }
        String text = String.valueOf(value).trim();
        try {
            return OffsetDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException ignoredAgain) {
                return LocalDate.parse(text);
            }
        }
    }
}
