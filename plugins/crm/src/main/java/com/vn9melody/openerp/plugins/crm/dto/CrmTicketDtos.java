package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.time.Instant;
import java.util.UUID;

/** CRM Support Ticket, SLA & CSAT DTO records (DES-API-S14-001 §5.11, TASK-809). */
public final class CrmTicketDtos {
    private CrmTicketDtos() {}

    public record CreateTicketRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NO) String serialNo,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.CATEGORY_CODE) String categoryCode,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateTicketRequest(
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.CATEGORY_CODE) String categoryCode,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NO) String serialNo,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record AssignTicketRequest(
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note) {}

    public record ChangeTicketStatusRequest(
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note) {}

    public record CloseTicketRequest(
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_NOTE) String resolutionNote) {}

    public record SendCsatRequest(
            @JsonProperty(CrmResponseKey.Json.CHANNEL) String channel,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId) {}

    public record SubmitCsatRequest(
            @JsonProperty(CrmResponseKey.Json.SCORE) Integer score,
            @JsonProperty(CrmResponseKey.Json.COMMENT) String comment,
            @JsonProperty(CrmResponseKey.Json.CHANNEL) String channel) {}

    public record TicketListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.TICKET_CODE) String ticketCode,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NO) String serialNo,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_DISPLAY) String assigneeDisplay,
            @JsonProperty(CrmResponseKey.Json.SLA_STATE) String slaState,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_DUE_AT) Instant firstResponseDueAt,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_DUE_AT) Instant resolutionDueAt,
            @JsonProperty(CrmResponseKey.Json.PAUSED_TOTAL_SECONDS) Long pausedTotalSeconds,
            @JsonProperty(CrmResponseKey.Json.CLOSED_AT) Instant closedAt,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record TicketDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.TICKET_CODE) String ticketCode,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NO) String serialNo,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.CATEGORY_CODE) String categoryCode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_DISPLAY) String assigneeDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SLA_POLICY_ID) UUID slaPolicyId,
            @JsonProperty(CrmResponseKey.Json.SLA_STATE) String slaState,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_DUE_AT) Instant firstResponseDueAt,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_DUE_AT) Instant resolutionDueAt,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONDED_AT) Instant firstRespondedAt,
            @JsonProperty(CrmResponseKey.Json.PAUSED_AT) Instant pausedAt,
            @JsonProperty(CrmResponseKey.Json.PAUSED_TOTAL_SECONDS) Long pausedTotalSeconds,
            @JsonProperty(CrmResponseKey.Json.CLOSED_AT) Instant closedAt,
            @JsonProperty(CrmResponseKey.Json.CLOSED_BY) UUID closedBy,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_NOTE) String resolutionNote,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record TicketSlaEventDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.TICKET_ID) UUID ticketId,
            @JsonProperty(CrmResponseKey.Json.EVENT_TYPE) String eventType,
            @JsonProperty(CrmResponseKey.Json.OCCURRED_AT) Instant occurredAt,
            @JsonProperty(CrmResponseKey.Json.ACTOR_ID) UUID actorId,
            @JsonProperty(CrmResponseKey.Json.DETAIL) JsonNode detail,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record CsatResponseDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.TICKET_ID) UUID ticketId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.SCORE) Integer score,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.COMMENT) String comment,
            @JsonProperty(CrmResponseKey.Json.CHANNEL) String channel,
            @JsonProperty(CrmResponseKey.Json.SENT_AT) Instant sentAt,
            @JsonProperty(CrmResponseKey.Json.RESPONDED_AT) Instant respondedAt,
            @JsonProperty(CrmResponseKey.Json.FORM_ID) UUID formId,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}
}
