package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.time.Instant;
import java.util.UUID;

/** CRM Activity / Task DTO records (DES-API §5.12). */
public final class CrmActivityDtos {
    private CrmActivityDtos() {}

    public record CreateActivityRequest(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.ACTIVITY_TYPE) String activityType,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.CONTENT) String content,
            @JsonProperty(CrmResponseKey.Json.HAPPENED_AT) Instant happenedAt,
            @JsonProperty(CrmResponseKey.Json.LOCATION) JsonNode location,
            @JsonProperty(CrmResponseKey.Json.METADATA) JsonNode metadata,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId) {}

    public record UpdateActivityRequest(
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.CONTENT) String content,
            @JsonProperty(CrmResponseKey.Json.HAPPENED_AT) Instant happenedAt,
            @JsonProperty(CrmResponseKey.Json.LOCATION) JsonNode location,
            @JsonProperty(CrmResponseKey.Json.METADATA) JsonNode metadata) {}

    public record ActivityDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.ACTIVITY_TYPE) String activityType,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.CONTENT) String content,
            @JsonProperty(CrmResponseKey.Json.HAPPENED_AT) Instant happenedAt,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.LOCATION) JsonNode location,
            @JsonProperty(CrmResponseKey.Json.METADATA) JsonNode metadata,
            @JsonProperty(CrmResponseKey.Json.CREATED_BY) UUID createdBy,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.ENTITY_DISPLAY) String entityDisplay) {}

    public record CreateTaskRequest(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.DUE_AT) Instant dueAt,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status) {}

    public record UpdateTaskRequest(
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.DUE_AT) Instant dueAt,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status) {}

    public record CompleteTaskRequest(
            @JsonProperty(CrmResponseKey.Json.NOTE) String note) {}

    public record TaskDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.DUE_AT) Instant dueAt,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_DISPLAY) String assigneeDisplay,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.COMPLETED_AT) Instant completedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}
}
