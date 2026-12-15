package com.vn9melody.openerp.plugins.attendance.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_attendance_requests}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_attendance_requests")
@RegisterEntity(
    entityName = "AttendanceRequests",
    pluginId = "attendance",
    table = "plg_attendance_requests",
    schemaPattern = "^tenant_[0-9a-f]{8}_attendance$",
    repositorySignature = "com.vn9melody.openerp.plugins.attendance.repository.AttendanceRequestsRepository",
    fields = {"id", "tenantId", "requestTypeId", "code", "subjectEmployeeId", "submittedByUserId", "formVersion", "response", "status", "workflowInstanceId", "approvalMode", "fallbackApproverEmployeeId", "fallbackComment", "affectedWindow", "mappingStatus", "mappingError", "createdAt", "updatedAt"},
    publicFields = {"id", "tenantId", "requestTypeId", "code", "subjectEmployeeId", "submittedByUserId"}
)
public class AttendanceRequestsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "request_type_id")
    private UUID requestTypeId;
    @Column(name = "code")
    private String code;
    @Column(name = "subject_employee_id")
    private UUID subjectEmployeeId;
    @Column(name = "submitted_by_user_id")
    private UUID submittedByUserId;
    @Column(name = "form_version")
    private Integer formVersion;
    @Column(name = "response")
    @JdbcTypeCode(SqlTypes.JSON)
    private String response;
    @Column(name = "status")
    private String status;
    @Column(name = "workflow_instance_id")
    private UUID workflowInstanceId;
    @Column(name = "approval_mode")
    private String approvalMode;
    @Column(name = "fallback_approver_employee_id")
    private UUID fallbackApproverEmployeeId;
    @Column(name = "fallback_comment")
    private String fallbackComment;
    @Column(name = "affected_window")
    @JdbcTypeCode(SqlTypes.JSON)
    private String affectedWindow;
    @Column(name = "mapping_status")
    private String mappingStatus;
    @Column(name = "mapping_error")
    private String mappingError;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;

    public AttendanceRequestsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getRequestTypeId() { return requestTypeId; }
    public void setRequestTypeId(UUID requestTypeId) { this.requestTypeId = requestTypeId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public UUID getSubjectEmployeeId() { return subjectEmployeeId; }
    public void setSubjectEmployeeId(UUID subjectEmployeeId) { this.subjectEmployeeId = subjectEmployeeId; }

    public UUID getSubmittedByUserId() { return submittedByUserId; }
    public void setSubmittedByUserId(UUID submittedByUserId) { this.submittedByUserId = submittedByUserId; }

    public Integer getFormVersion() { return formVersion; }
    public void setFormVersion(Integer formVersion) { this.formVersion = formVersion; }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public UUID getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(UUID workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }

    public String getApprovalMode() { return approvalMode; }
    public void setApprovalMode(String approvalMode) { this.approvalMode = approvalMode; }

    public UUID getFallbackApproverEmployeeId() { return fallbackApproverEmployeeId; }
    public void setFallbackApproverEmployeeId(UUID fallbackApproverEmployeeId) { this.fallbackApproverEmployeeId = fallbackApproverEmployeeId; }

    public String getFallbackComment() { return fallbackComment; }
    public void setFallbackComment(String fallbackComment) { this.fallbackComment = fallbackComment; }

    public String getAffectedWindow() { return affectedWindow; }
    public void setAffectedWindow(String affectedWindow) { this.affectedWindow = affectedWindow; }

    public String getMappingStatus() { return mappingStatus; }
    public void setMappingStatus(String mappingStatus) { this.mappingStatus = mappingStatus; }

    public String getMappingError() { return mappingError; }
    public void setMappingError(String mappingError) { this.mappingError = mappingError; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }
}
