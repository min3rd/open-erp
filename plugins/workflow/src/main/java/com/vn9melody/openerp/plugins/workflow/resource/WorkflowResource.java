package com.vn9melody.openerp.plugins.workflow.resource;

import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import com.vn9melody.openerp.plugins.workflow.repository.TypedPage;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.EnumParser;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowErrorCode;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowInboxScope;
import com.vn9melody.openerp.plugins.workflow.dto.WorkflowDefinitionDto;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowTask;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowDefinitionService;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowEngineService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Blocking
@Path("/api/v1/workflow")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkflowResource {

    @Inject
    WorkflowDefinitionService service;

    @Inject
    WorkflowEngineService engineService;

    @Inject
    WorkflowRepository repository;

    @Inject
    TenantContext context;

    @GET
    @Path("/definitions")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<ListData<WorkflowDefinitionDto>> list() {
        return ApiResponse.successList(
                WorkflowErrorCode.WORKFLOW_DEFINITION_LIST_SUCCESS,
                "Workflow definitions retrieved.",
                service.list());
    }

    @GET
    @Path("/definitions/{id}")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<WorkflowDefinitionDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(
                WorkflowErrorCode.WORKFLOW_DEFINITION_RETRIEVED,
                "Workflow definition retrieved.",
                service.get(id));
    }

    public record SaveDefinitionRequest(String key, Map<String, Object> document) {}

    @POST
    @Path("/definitions")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<WorkflowDefinitionDto> create(SaveDefinitionRequest request) {
        return ApiResponse.success(
                "WORKFLOW_DEFINITION_CREATED",
                "Workflow definition created.",
                service.create(request.key(), request.document()));
    }

    @POST
    @Path("/definitions/{id}/publish")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<WorkflowDefinitionDto> publish(@PathParam("id") UUID id) {
        return ApiResponse.success(
                "WORKFLOW_PUBLISHED",
                "Workflow definition published.",
                service.publish(id));
    }

    @GET
    @Path("/instances")
    @RequirePermission("workflow:instance:read")
    public ApiResponse<ListData<WorkflowInstance>> instances() {
        return ApiResponse.successList(
                "WORKFLOW_INSTANCE_LIST_SUCCESS",
                "Instances retrieved.",
                query(WorkflowOperation.INSTANCE_LIST, Map.of()).rows().stream()
                        .map(WorkflowInstance::from)
                        .toList());
    }

    @GET
    @Path("/instances/{id}")
    @RequirePermission("workflow:instance:read")
    public ApiResponse<Map<String, Object>> progress(@PathParam("id") UUID id) {
        List<Map<String, Object>> rows = query(WorkflowOperation.INSTANCE_GET, Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, "INSTANCE_NOT_FOUND", "Instance was not found");
        }
        List<WorkflowTask> tasks = query(WorkflowOperation.TASK_LIST_BY_INSTANCE,
                Map.of("instance_id", id)).rows().stream()
                .map(WorkflowTask::from)
                .toList();
        List<Map<String, Object>> events = query(WorkflowOperation.EVENT_LIST_BY_INSTANCE,
                Map.of("instance_id", id)).rows();
        return ApiResponse.success("WORKFLOW_INSTANCE_PROGRESS",
                "Instance progress retrieved.",
                Map.of("instance", rows.get(0), "tasks", tasks, "events", events));
    }

    /**
     * Task action request (DES-API-S08-001 0.3 §4.1.1).
     * {@code actor_user_id} is a deprecated/optional backward-compatibility field:
     * the actor is always {@link TenantContext#userId()}; a value that differs from
     * the authenticated caller is rejected with 403 {@code WORKFLOW_ACTOR_MISMATCH}.
     */
    public record TaskActionRequest(
            @com.fasterxml.jackson.annotation.JsonProperty("actor_user_id") UUID actorUserId,
            String action, String comment,
            @com.fasterxml.jackson.annotation.JsonProperty("target_step_node_id") String targetStepNodeId,
            @com.fasterxml.jackson.annotation.JsonProperty("target_user_id") UUID targetUserId) {}

    private static final int INBOX_PAGE_SIZE = 100;

    @GET
    @Path("/tasks/inbox")
    @RequirePermission("workflow:task:action")
    public ApiResponse<ListData<WorkflowTask>> inbox(
            @QueryParam("scope") String scope) {
        UUID userId = context.userId();
        if (userId == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Authenticated user is required");
        }
        WorkflowInboxScope inboxScope = parseInboxScope(scope);
        if (inboxScope == WorkflowInboxScope.ALL && !canViewAllInbox()) {
            Map<String, Object> params = Map.of(
                    ResponseKey.SCOPE.getKey(), inboxScope.name(),
                    ResponseKey.REQUIRED_PERMISSION.getKey(), "workflow:instance:read");
            throw new ApiException(403, WorkflowErrorCode.WORKFLOW_SCOPE_FORBIDDEN,
                    "Scope ALL requires workflow:instance:read.", params,
                    List.of(new ApiFieldError("scope", WorkflowErrorCode.WORKFLOW_SCOPE_FORBIDDEN,
                            params)));
        }
        List<WorkflowTask> tasks = inboxTasks();
        String caller = userId.toString();
        List<WorkflowTask> filtered = switch (inboxScope) {
            case MINE -> tasks.stream()
                    .filter(task -> task.assignees().contains(caller)
                            || task.candidates().contains(caller))
                    .toList();
            case CANDIDATE -> tasks.stream()
                    .filter(task -> task.candidates().contains(caller))
                    .toList();
            case ALL -> tasks;
        };
        return ApiResponse.successList("WORKFLOW_INBOX_SUCCESS",
                "Task inbox retrieved.", filtered);
    }

    @POST
    @Path("/tasks/{id}/actions")
    @RequirePermission("workflow:task:action")
    public ApiResponse<WorkflowTask> act(@PathParam("id") UUID id, TaskActionRequest request) {
        UUID actor = context.userId();
        if (actor == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Authenticated user is required");
        }
        if (request == null) {
            throw actionInvalid();
        }
        if (request.actorUserId() != null && !request.actorUserId().equals(actor)) {
            throw new ApiException(403, WorkflowErrorCode.WORKFLOW_ACTOR_MISMATCH,
                    "Actor does not match the authenticated user.", Map.of(),
                    List.of(new ApiFieldError("actor_user_id",
                            WorkflowErrorCode.WORKFLOW_ACTOR_MISMATCH, Map.of())));
        }
        WorkflowTask task = engineService.act(id, actor, request.action(),
                request.comment(), request.targetStepNodeId(), request.targetUserId());
        return ApiResponse.success("WORKFLOW_TASK_ACTION_SUCCESS", "Action applied.", task);
    }

    private static WorkflowInboxScope parseInboxScope(String raw) {
        if (raw == null || raw.isBlank()) {
            return WorkflowInboxScope.MINE;
        }
        WorkflowInboxScope parsed = EnumParser.parse(WorkflowInboxScope.class, raw, null);
        if (parsed == null) {
            Map<String, Object> params = Map.of(ResponseKey.SCOPE.getKey(), raw);
            throw new ApiException(400, WorkflowErrorCode.WORKFLOW_SCOPE_INVALID,
                    "Invalid inbox scope.", params,
                    List.of(new ApiFieldError("scope", WorkflowErrorCode.WORKFLOW_SCOPE_INVALID,
                            params)));
        }
        return parsed;
    }

    /**
     * {@code scope=ALL} requires {@code workflow:instance:read}, a wildcard
     * permission ({@code workflow:*} / {@code *}) or a platform context.
     */
    private boolean canViewAllInbox() {
        if (context.platform()) {
            return true;
        }
        var permissions = context.permissions();
        return permissions.contains("workflow:instance:read")
                || permissions.contains("workflow:*")
                || permissions.contains("*");
    }

    /**
     * Reads every page of PENDING/IN_PROGRESS tenant tasks ({@code pageThrough})
     * so inbox filtering never truncates at a single page.
     */
    private List<WorkflowTask> inboxTasks() {
        List<WorkflowTask> tasks = new ArrayList<>();
        int page = 0;
        while (true) {
            TypedPage<Map<String, Object>> result = query(WorkflowOperation.TASK_INBOX,
                    Map.of("statuses", List.of("PENDING", "IN_PROGRESS"),
                            "page", page, "size", INBOX_PAGE_SIZE));
            for (Map<String, Object> row : result.rows()) {
                tasks.add(WorkflowTask.from(row));
            }
            page++;
            if (result.rows().size() < INBOX_PAGE_SIZE
                    || tasks.size() >= result.totalRows()) {
                break;
            }
        }
        return tasks;
    }

    private ApiException actionInvalid() {
        return new ApiException(400, WorkflowErrorCode.TASK_ACTION_INVALID,
                "action is required", Map.of(),
                List.of(new ApiFieldError("action", WorkflowErrorCode.TASK_ACTION_INVALID,
                        Map.of())));
    }

    public record SaveTriggerRequest(
            @com.fasterxml.jackson.annotation.JsonProperty("definition_id") String definitionId,
            @com.fasterxml.jackson.annotation.JsonProperty("source_plugin") String sourcePlugin,
            String entity,
            @com.fasterxml.jackson.annotation.JsonProperty("event_type") String eventType) {}

    @POST
    @Path("/triggers")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<Map<String, Object>> createTrigger(SaveTriggerRequest request) {
        if (request == null || request.definitionId() == null || request.definitionId().isBlank()
                || request.eventType() == null || request.eventType().isBlank()) {
            throw new ApiException(400, "WORKFLOW_TRIGGER_INVALID",
                    "definition_id and event_type are required");
        }
        var result = write(WorkflowOperation.TRIGGER_INSERT, Map.of(
                "definition_id", UUID.fromString(request.definitionId()),
                "source_plugin", request.sourcePlugin() == null || request.sourcePlugin().isBlank()
                        ? "*" : request.sourcePlugin(),
                "entity", request.entity() == null || request.entity().isBlank()
                        ? "*" : request.entity(),
                "event_type", request.eventType(),
                "enabled", true));
        return ApiResponse.success("WORKFLOW_TRIGGER_CREATED", "Trigger created.",
                result.first());
    }

    @GET
    @Path("/triggers")
    @RequirePermission("workflow:definition:manage")
    public ApiResponse<ListData<Map<String, Object>>> triggers() {
        return ApiResponse.successList("WORKFLOW_TRIGGER_LIST_SUCCESS",
                "Triggers retrieved.",
                query(WorkflowOperation.TRIGGER_LIST, Map.of("enabled", true)).rows());
    }

    private TypedPage<Map<String, Object>> query(WorkflowOperation operation, Map<String, ?> params) {
        return repository.query(operation, params, context.tenantId());
    }

    private TypedPage<Map<String, Object>> write(WorkflowOperation operation, Map<String, ?> params) {
        return new TypedPage<>(repository.write(operation, params, context.tenantId()), 0, 0);
    }
}
