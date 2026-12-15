package com.vn9melody.openerp.plugins.employee.repository;

import com.vn9melody.openerp.plugins.employee.entity.CrossPluginWriteInboxEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeApprovalConfigEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeAssignmentEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeChangeRequestEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeChangeRequestStepEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeConsentEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeContractEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeDocumentEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeFieldConfigEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeOnboardingInviteEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeOutboxEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeePrivacyRequestEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeReportingRelationshipEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeUpdateCampaignEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeUpdateCampaignRecipientEntity;
import com.vn9melody.openerp.plugins.employee.repository.TypedStore.Predicates;
import com.vn9melody.openerp.plugins.employee.repository.TypedStore.Read;
import com.vn9melody.openerp.plugins.employee.repository.TypedStore.Write;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Compile-time catalogue of typed JPQL reads and entity writes for the
 * employee plugin. Replaces the former SQL/column string catalogue.
 *
 * <p>All predicates use JPQL paths on real {@code @Entity} attributes; dynamic
 * values are always named bound parameters. No physical identifier appears in
 * this class.</p>
 */
final class EmployeeQueries {

    private EmployeeQueries() {
    }

    static boolean isWrite(EmployeeOperation operation) {
        return switch (operation) {
            case EMPLOYEE_INSERT, EMPLOYEE_ANONYMIZE, EMPLOYEE_UPDATE, EMPLOYEE_MARK_SCOPE_SYNC,
                 EMPLOYEE_LINK_USER, ASSIGNMENT_INSERT, CHANGE_REQUEST_INSERT,
                 CHANGE_REQUEST_UPDATE_STATUS, CHANGE_REQUEST_SET_WORKFLOW,
                 CHANGE_REQUEST_STEP_INSERT, CHANGE_REQUEST_STEP_UPDATE, FIELD_CONFIG_INSERT,
                 FIELD_CONFIG_UPDATE, DOCUMENT_INSERT, DOCUMENT_UPDATE_SCAN, OUTBOX_INSERT,
                 CONTRACT_INSERT, CONTRACT_UPDATE, REPORTING_INSERT, REPORTING_DELETE,
                 APPROVAL_CONFIG_INSERT, APPROVAL_CONFIG_UPDATE, APPROVAL_CONFIG_DELETE,
                 ONBOARDING_INSERT, ONBOARDING_UPDATE_STATUS, CAMPAIGN_INSERT,
                 CAMPAIGN_UPDATE_STATUS, CAMPAIGN_RECIPIENT_INSERT,
                 CAMPAIGN_RECIPIENT_SKIP_PENDING, PRIVACY_INSERT, PRIVACY_UPDATE_STATUS,
                 CONSENT_INSERT, CONSENT_UPDATE, EMPLOYEE_CROSS_PLUGIN_INBOX_INSERT,
                 EMPLOYEE_CROSS_PLUGIN_WRITE_INSERT -> true;
            default -> false;
        };
    }

    static Read read(EmployeeOperation operation, Map<String, ?> params, UUID tenantId) {
        return switch (operation) {
            case EMPLOYEE_LIST -> employeeList(params, tenantId);
            case EMPLOYEE_GET -> single(EmployeeEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case EMPLOYEE_GET_BY_CODE -> single(EmployeeEntity.class,
                    new Predicates().tenant(tenantId)
                            .lowerEq("employeeCode", "employeeCode", params.get("employee_code")),
                    "e.id ASC", params, 20, 100);
            case EMPLOYEE_GET_BY_USER -> single(EmployeeEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("userId", "userId", TypedStore.uuidOrNull(params.get("user_id"))),
                    "e.id ASC", params, 20, 100);
            case DIRECTORY_LIST -> directoryList(params, tenantId);
            case ASSIGNMENT_LIST -> paged(EmployeeAssignmentEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                    "e.validFrom DESC", params, 100, 200);
            case EMPLOYEE_ASSIGNMENT_LIST -> employeeAssignmentList(params, tenantId);
            case ASSIGNMENT_LIST_BY_MANAGER -> paged(EmployeeAssignmentEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("managerEmployeeId", "managerEmployeeId",
                                    TypedStore.uuidOrNull(params.get("manager_employee_id"))),
                    "e.id ASC", params, 20, 200);
            case CHANGE_REQUEST_LIST -> changeRequestList(params, tenantId);
            case CHANGE_REQUEST_GET -> single(EmployeeChangeRequestEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case CHANGE_REQUEST_STEP_LIST -> paged(EmployeeChangeRequestStepEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("requestId", "requestId", TypedStore.uuidOrNull(params.get("request_id"))),
                    "e.stepNo ASC", params, 100, 200);
            case FIELD_CONFIG_LIST -> paged(EmployeeFieldConfigEntity.class,
                    new Predicates().tenant(tenantId), "e.sortOrder ASC", params, 200, 200);
            case DOCUMENT_LIST -> paged(EmployeeDocumentEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                    "e.createdAt DESC", params, 100, 200);
            case DOCUMENT_GET -> single(EmployeeDocumentEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case CONTRACT_LIST -> paged(EmployeeContractEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                    "e.startDate DESC", params, 20, 100);
            case REPORTING_LIST -> paged(EmployeeReportingRelationshipEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                    "e.id ASC", params, 20, 100);
            case REPORTING_LIST_ALL -> paged(EmployeeReportingRelationshipEntity.class,
                    new Predicates().tenant(tenantId), "e.id ASC", params, 5000, 5000);
            case APPROVAL_CONFIG_LIST -> approvalConfigList(params, tenantId);
            case ONBOARDING_LIST -> onboardingList(params, tenantId);
            case ONBOARDING_GET -> single(EmployeeOnboardingInviteEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case ONBOARDING_GET_BY_TOKEN -> single(EmployeeOnboardingInviteEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("tokenHash", "tokenHash", params.get("token_hash")),
                    "e.id ASC", params, 20, 100);
            case CAMPAIGN_LIST -> campaignList(params, tenantId);
            case CAMPAIGN_GET -> single(EmployeeUpdateCampaignEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case CAMPAIGN_RECIPIENT_LIST -> paged(EmployeeUpdateCampaignRecipientEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("campaignId", "campaignId", TypedStore.uuidOrNull(params.get("campaign_id")))
                            .eq("status", "status", params.get("status")),
                    "e.employeeId ASC", params, 20, 100);
            case PRIVACY_LIST -> privacyList(params, tenantId);
            case PRIVACY_GET -> single(EmployeePrivacyRequestEntity.class,
                    byId(tenantId, params), "e.id ASC", params, 20, 100);
            case CONSENT_LIST -> paged(EmployeeConsentEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id")))
                            .eq("purpose", "purpose", params.get("purpose")),
                    "e.purpose ASC", params, 200, 200);
            case CONSENT_GET_BY_KEY -> single(EmployeeConsentEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id")))
                            .eq("purpose", "purpose", params.get("purpose")),
                    "e.id ASC", params, 20, 100);
            case EMPLOYEE_CROSS_PLUGIN_INBOX_GET -> single(CrossPluginWriteInboxEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("eventId", "eventId", TypedStore.uuidOrNull(params.get("event_id"))),
                    "e.eventId ASC", params, 20, 1);
            case EMPLOYEE_CROSS_PLUGIN_INBOX_BY_KEY -> single(CrossPluginWriteInboxEntity.class,
                    new Predicates().tenant(tenantId)
                            .eq("idempotencyKey", "idempotencyKey", params.get("idempotency_key")),
                    "e.eventId ASC", params, 20, 1);
            default -> throw new IllegalArgumentException("Not a read operation: " + operation);
        };
    }

    static Write write(EmployeeOperation operation, Map<String, ?> params, UUID tenantId) {
        return switch (operation) {
            case EMPLOYEE_INSERT -> insert(EmployeeEntity.class, tenantId, params, List.of(
                    "employee_code", "full_name", "user_id", "status", "employee_type", "photo_url",
                    "date_of_birth", "gender", "nationality", "marital_status", "national_id",
                    "tax_code", "social_insurance_no", "health_insurance_no", "personal_email",
                    "work_email", "phone", "current_address", "permanent_address",
                    "emergency_contact_name", "emergency_contact_relationship",
                    "emergency_contact_phone", "education_level", "school", "major",
                    "graduation_year", "notes", "exit_date", "exit_reason"),
                    List.of("employee_code", "full_name"));
            case EMPLOYEE_CROSS_PLUGIN_WRITE_INSERT -> insert(EmployeeEntity.class, tenantId, params,
                    List.of("id", "employee_code", "full_name", "user_id", "status", "employee_type",
                            "photo_url", "date_of_birth", "gender", "nationality", "marital_status",
                            "national_id", "tax_code", "social_insurance_no", "health_insurance_no",
                            "personal_email", "work_email", "phone", "current_address",
                            "permanent_address", "emergency_contact_name",
                            "emergency_contact_relationship", "emergency_contact_phone",
                            "education_level", "school", "major", "graduation_year", "notes",
                            "exit_date", "exit_reason"),
                    List.of("employee_code", "full_name"));
            case EMPLOYEE_ANONYMIZE -> update(EmployeeEntity.class, tenantId, params,
                    List.of("full_name", "photo_url", "user_id", "status", "date_of_birth", "gender",
                            "nationality", "marital_status", "national_id", "tax_code",
                            "social_insurance_no", "health_insurance_no", "personal_email",
                            "work_email", "phone", "current_address", "permanent_address",
                            "emergency_contact_name", "emergency_contact_relationship",
                            "emergency_contact_phone", "education_level", "school", "major",
                            "graduation_year", "notes", "scope_sync_status", "updated_at"),
                    List.of("id"), List.of("full_name", "status", "scope_sync_status", "updated_at"),
                    Map.of());
            case EMPLOYEE_UPDATE -> update(EmployeeEntity.class, tenantId, params,
                    List.of("employee_code", "full_name", "user_id", "status", "employee_type",
                            "photo_url", "date_of_birth", "gender", "nationality", "marital_status",
                            "national_id", "tax_code", "social_insurance_no", "health_insurance_no",
                            "personal_email", "work_email", "phone", "current_address",
                            "permanent_address", "emergency_contact_name",
                            "emergency_contact_relationship", "emergency_contact_phone",
                            "education_level", "school", "major", "graduation_year", "notes",
                            "scope_sync_status", "updated_at", "version", "exit_date", "exit_reason"),
                    List.of("id"), List.of("employee_code", "full_name", "status", "scope_sync_status",
                            "updated_at", "version", "exit_date", "exit_reason"), Map.of());
            case EMPLOYEE_MARK_SCOPE_SYNC -> update(EmployeeEntity.class, tenantId, params,
                    List.of("scope_sync_status", "updated_at"), List.of("id"),
                    List.of("scope_sync_status", "updated_at"),
                    Map.of("scope_sync_status", params.get("scope_sync_status")));
            case EMPLOYEE_LINK_USER -> update(EmployeeEntity.class, tenantId, params,
                    List.of("user_id", "updated_at", "version"), List.of("id"),
                    List.of("employee_code", "user_id", "full_name", "status", "scope_sync_status",
                            "updated_at", "version"), Map.of());
            case ASSIGNMENT_INSERT -> insert(EmployeeAssignmentEntity.class, tenantId, params,
                    List.of("employee_id", "branch_id", "department_id", "job_title",
                            "job_title_catalog_id", "manager_employee_id", "is_primary",
                            "valid_from", "valid_to", "status"),
                    List.of("employee_id", "branch_id", "department_id", "job_title", "valid_from"));
            case CHANGE_REQUEST_INSERT -> insert(EmployeeChangeRequestEntity.class, tenantId, params,
                    List.of("employee_id", "requested_by_user_id", "status", "current_step",
                            "changes", "submitted_at", "version", "workflow_instance_id"),
                    List.of("employee_id", "requested_by_user_id", "changes", "submitted_at"));
            case CHANGE_REQUEST_UPDATE_STATUS -> update(EmployeeChangeRequestEntity.class, tenantId, params,
                    List.of("status", "current_step", "reviewed_at", "rejection_reason", "version",
                            "updated_at"),
                    List.of("id"), List.of("status", "current_step", "reviewed_at",
                            "rejection_reason", "version", "updated_at"), Map.of());
            case CHANGE_REQUEST_SET_WORKFLOW -> update(EmployeeChangeRequestEntity.class, tenantId, params,
                    List.of("workflow_instance_id"), List.of("id"),
                    List.of("workflow_instance_id"), Map.of());
            case CHANGE_REQUEST_STEP_INSERT -> insert(EmployeeChangeRequestStepEntity.class, tenantId, params,
                    List.of("request_id", "step_no", "approver_type", "approver_id", "status"),
                    List.of("request_id", "step_no", "approver_type"));
            case CHANGE_REQUEST_STEP_UPDATE -> update(EmployeeChangeRequestStepEntity.class, tenantId, params,
                    List.of("status", "acted_by", "acted_at", "comment", "updated_at"),
                    List.of("id"), List.of("status", "acted_by", "acted_at", "comment"), Map.of());
            case FIELD_CONFIG_INSERT -> insert(EmployeeFieldConfigEntity.class, tenantId, params,
                    List.of("field_key", "editable_by_employee", "requires_approval", "sort_order",
                            "updated_by", "updated_at"),
                    List.of("field_key", "editable_by_employee", "requires_approval", "sort_order",
                            "updated_at"));
            case FIELD_CONFIG_UPDATE -> update(EmployeeFieldConfigEntity.class, tenantId, params,
                    List.of("editable_by_employee", "requires_approval", "sort_order", "updated_by",
                            "updated_at"),
                    List.of("field_key"), List.of("field_key", "editable_by_employee",
                            "requires_approval", "sort_order", "updated_by", "updated_at"), Map.of());
            case DOCUMENT_INSERT -> insert(EmployeeDocumentEntity.class, tenantId, params,
                    List.of("employee_id", "document_type", "version", "storage_key", "file_name",
                            "mime_type", "size_bytes", "checksum", "scan_status", "uploaded_by",
                            "upload_source", "retention_until", "status"),
                    List.of("employee_id", "document_type", "version", "storage_key", "file_name",
                            "mime_type", "size_bytes"));
            case DOCUMENT_UPDATE_SCAN -> update(EmployeeDocumentEntity.class, tenantId, params,
                    List.of("scan_status", "updated_at"), List.of("id"),
                    List.of("scan_status", "updated_at"), Map.of());
            case OUTBOX_INSERT -> insert(EmployeeOutboxEntity.class, tenantId, params,
                    List.of("event_type", "aggregate_id", "payload", "status", "retry_count",
                            "next_retry_at"),
                    List.of("event_type", "aggregate_id", "payload"));
            case CONTRACT_INSERT -> insert(EmployeeContractEntity.class, tenantId, params,
                    List.of("employee_id", "contract_type", "contract_no", "start_date", "end_date",
                            "status", "document_id"),
                    List.of("employee_id", "contract_type", "contract_no", "start_date"));
            case CONTRACT_UPDATE -> update(EmployeeContractEntity.class, tenantId, params,
                    List.of("contract_type", "contract_no", "start_date", "end_date", "status",
                            "document_id"),
                    List.of("id"), List.of("contract_type", "contract_no", "start_date", "end_date",
                            "status", "document_id"), Map.of());
            case REPORTING_INSERT -> insert(EmployeeReportingRelationshipEntity.class, tenantId, params,
                    List.of("employee_id", "manager_employee_id", "relationship_type", "valid_from",
                            "valid_to"),
                    List.of("employee_id", "manager_employee_id", "relationship_type", "valid_from"));
            case REPORTING_DELETE -> delete(EmployeeReportingRelationshipEntity.class, tenantId, params,
                    List.of("id"), List.of("id"));
            case APPROVAL_CONFIG_INSERT -> insert(EmployeeApprovalConfigEntity.class, tenantId, params,
                    List.of("scope_type", "scope_id", "field_group", "step_no", "approver_type",
                            "approver_id"),
                    List.of("scope_type", "field_group", "step_no", "approver_type"));
            case APPROVAL_CONFIG_UPDATE -> update(EmployeeApprovalConfigEntity.class, tenantId, params,
                    List.of("scope_type", "scope_id", "field_group", "step_no", "approver_type",
                            "approver_id"),
                    List.of("id"), List.of("scope_type", "scope_id", "field_group", "step_no",
                            "approver_type", "approver_id"), Map.of());
            case APPROVAL_CONFIG_DELETE -> delete(EmployeeApprovalConfigEntity.class, tenantId, params,
                    List.of("id"), List.of("id"));
            case ONBOARDING_INSERT -> insert(EmployeeOnboardingInviteEntity.class, tenantId, params,
                    List.of("employee_id", "email", "token_hash", "expires_at", "status", "created_by"),
                    List.of("email", "token_hash", "expires_at"));
            case ONBOARDING_UPDATE_STATUS -> update(EmployeeOnboardingInviteEntity.class, tenantId, params,
                    List.of("status", "submitted_at", "payload"), List.of("id"),
                    List.of("status", "submitted_at", "payload"),
                    Map.of("status", params.get("expected_status")));
            case CAMPAIGN_INSERT -> insert(EmployeeUpdateCampaignEntity.class, tenantId, params,
                    List.of("name", "filter", "deadline", "status", "created_by"),
                    List.of("name", "filter"));
            case CAMPAIGN_UPDATE_STATUS -> update(EmployeeUpdateCampaignEntity.class, tenantId, params,
                    List.of("status"), List.of("id"), List.of("status"),
                    Map.of("status", params.get("expected_status")));
            case CAMPAIGN_RECIPIENT_INSERT -> insert(EmployeeUpdateCampaignRecipientEntity.class,
                    tenantId, params, List.of("campaign_id", "employee_id", "status", "completed_at"),
                    List.of("campaign_id", "employee_id"));
            case CAMPAIGN_RECIPIENT_SKIP_PENDING -> bulk(EmployeeUpdateCampaignRecipientEntity.class,
                    tenantId, params, List.of("status"),
                    List.of("campaign_id", "status"), List.of("campaign_id", "status"));
            case PRIVACY_INSERT -> insert(EmployeePrivacyRequestEntity.class, tenantId, params,
                    List.of("subject_user_id", "employee_id", "request_type", "status", "payload",
                            "due_at"),
                    List.of("subject_user_id", "request_type", "payload"));
            case PRIVACY_UPDATE_STATUS -> update(EmployeePrivacyRequestEntity.class, tenantId, params,
                    List.of("status", "completed_at"), List.of("id"),
                    List.of("status", "completed_at"), Map.of());
            case CONSENT_INSERT -> insert(EmployeeConsentEntity.class, tenantId, params,
                    List.of("employee_id", "purpose", "status", "granted_at", "revoked_at", "source"),
                    List.of("employee_id", "purpose", "status"));
            case CONSENT_UPDATE -> update(EmployeeConsentEntity.class, tenantId, params,
                    List.of("status", "granted_at", "revoked_at", "source"), List.of("id"),
                    List.of("status", "granted_at", "revoked_at", "source"), Map.of());
            case EMPLOYEE_CROSS_PLUGIN_INBOX_INSERT -> insert(CrossPluginWriteInboxEntity.class,
                    tenantId, params, List.of("event_id", "idempotency_key", "target_entity",
                            "aggregate_id"),
                    List.of("event_id", "idempotency_key", "target_entity"));
            default -> throw new IllegalArgumentException("Not a write operation: " + operation);
        };
    }

    private static Predicates byId(UUID tenantId, Map<String, ?> params) {
        return new Predicates().tenant(tenantId)
                .eq("id", "id", TypedStore.uuidOrNull(params.get("id")));
    }

    private static Read single(Class<?> type, Predicates where, String order,
                               Map<String, ?> params, int defaultSize, int maxSize) {
        return paged(type, where, order, params, defaultSize, maxSize);
    }

    private static Read paged(Class<?> type, Predicates where, String order,
                              Map<String, ?> params, int defaultSize, int maxSize) {
        return TypedStore.read(type, where, order, params, defaultSize, maxSize);
    }

    private static Read employeeList(Map<String, ?> params, UUID tenantId) {
        Predicates where = new Predicates().tenant(tenantId)
                .eq("status", "status", params.get("status"))
                .eq("employeeType", "employeeType", params.get("employee_type"))
                .like("employeeCode", "qEmployeeCode", params.get("q"))
                .like("fullName", "qFullName", params.get("q"))
                .like("workEmail", "qWorkEmail", params.get("q"))
                .like("personalEmail", "qPersonalEmail", params.get("q"));
        where.existsIn(EmployeeAssignmentEntity.class.getSimpleName(), "employeeId",
                "branchId", TypedStore.uuidOrNull(params.get("branch_id")), tenantId);
        List<UUID> branchIds = TypedStore.uuidsOrEmpty(params.get("branch_ids"));
        if (!branchIds.isEmpty()) {
            where.raw("EXISTS (SELECT 1 FROM " + EmployeeAssignmentEntity.class.getSimpleName()
                            + " subBranches WHERE subBranches.employeeId = e.id"
                            + " AND subBranches.branchId IN :branchIds AND subBranches.tenantId = :tenantId)",
                    Map.of("branchIds", branchIds));
        }
        where.existsIn(EmployeeAssignmentEntity.class.getSimpleName(), "employeeId",
                "departmentId", TypedStore.uuidOrNull(params.get("department_id")), tenantId);
        return paged(EmployeeEntity.class, where, "e.createdAt DESC", params, 20, 100);
    }

    private static Read directoryList(Map<String, ?> params, UUID tenantId) {
        Predicates where = new Predicates().tenant(tenantId)
                .eq("status", "status", params.get("status"))
                .eq("employeeType", "employeeType", params.get("employee_type"))
                .like("employeeCode", "qEmployeeCode", params.get("q"))
                .like("fullName", "qFullName", params.get("q"))
                .like("workEmail", "qWorkEmail", params.get("q"));
        return paged(EmployeeEntity.class, where, "e.fullName ASC", params, 20, 100);
    }

    private static Read employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeeAssignmentEntity.class,
                new Predicates().tenant(tenantId)
                        .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id")))
                        .eq("status", "status", params.get("status")),
                "e.validFrom DESC", params, 200, 500);
    }

    private static Read changeRequestList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeeChangeRequestEntity.class,
                new Predicates().tenant(tenantId)
                        .eq("status", "status", params.get("status"))
                        .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                "e.submittedAt DESC", params, 20, 100);
    }

    private static Read approvalConfigList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeeApprovalConfigEntity.class,
                new Predicates().tenant(tenantId)
                        .eq("scopeType", "scopeType", params.get("scope_type"))
                        .eq("fieldGroup", "fieldGroup", params.get("field_group")),
                "e.stepNo ASC, e.scopeType ASC, e.fieldGroup ASC", params, 200, 200);
    }

    private static Read onboardingList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeeOnboardingInviteEntity.class,
                new Predicates().tenant(tenantId)
                        .eq("status", "status", params.get("status"))
                        .lowerEq("email", "email", params.get("email")),
                "e.createdAt DESC", params, 20, 100);
    }

    private static Read campaignList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeeUpdateCampaignEntity.class,
                new Predicates().tenant(tenantId).eq("status", "status", params.get("status")),
                "e.createdAt DESC", params, 20, 100);
    }

    private static Read privacyList(Map<String, ?> params, UUID tenantId) {
        return paged(EmployeePrivacyRequestEntity.class,
                new Predicates().tenant(tenantId)
                        .eq("status", "status", params.get("status"))
                        .eq("employeeId", "employeeId", TypedStore.uuidOrNull(params.get("employee_id"))),
                "e.createdAt DESC", params, 20, 100);
    }

    private static Write insert(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> required) {
        Map<String, Object> effective = new java.util.LinkedHashMap<>(params);
        if (effective.get("aggregate_id") != null && fields.contains("id")) {
            effective.put("id", effective.get("aggregate_id"));
        }
        return new Write(type, Write.Kind.INSERT, tenantId,
                TypedStore.values(effective, fields, required), Map.of(), Map.of(), required);
    }

    private static Write update(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> whereKeys, List<String> returning,
                                Map<String, Object> expected) {
        Map<String, Object> values = TypedStore.values(params, fields, List.of());
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Update has no typed values");
        }
        return new Write(type, Write.Kind.UPDATE, tenantId, values,
                TypedStore.where(tenantId, params, whereKeys), expected, returning);
    }

    private static Write bulk(Class<?> type, UUID tenantId, Map<String, ?> params,
                              List<String> fields, List<String> whereKeys, List<String> returning) {
        return new Write(type, Write.Kind.BULK, tenantId,
                TypedStore.values(params, fields, fields),
                TypedStore.where(tenantId, params, whereKeys), Map.of(), returning);
    }

    private static Write delete(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> whereKeys, List<String> returning) {
        return new Write(type, Write.Kind.DELETE, tenantId, Map.of(),
                TypedStore.where(tenantId, params, whereKeys), Map.of(), returning);
    }
}
