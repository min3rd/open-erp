package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CompleteTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.TaskDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.UpdateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.UpdateTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.service.CrmActivityService;
import com.vn9melody.openerp.plugins.crm.service.CrmActivityService.ActivityFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmTaskService;
import com.vn9melody.openerp.plugins.crm.service.CrmTaskService.TaskFilter;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

/** Group L — Activities and tasks (DES-API §5.12). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmActivityResource {

    @Inject CrmActivityService activityService;
    @Inject CrmTaskService taskService;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/activities")
    @RequirePermission("crm:activity:read")
    public ApiResponse<PagedData<ActivityDto>> listActivities(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("activity_type") String activityType,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("happened_from") String happenedFrom,
            @QueryParam("happened_to") String happenedTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        ActivityFilter filter = new ActivityFilter(entityType,
            CrmSupport.parseUuid(entityId, "entity_id"), activityType,
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseDate(happenedFrom, "happened_from"),
            CrmSupport.parseDate(happenedTo, "happened_to"), q, page, size, sort, direction);
        var result = activityService.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_ACTIVITY_LIST_SUCCESS,
            "Activities retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/activities/{id}")
    @RequirePermission("crm:activity:read")
    public ApiResponse<ActivityDto> getActivity(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACTIVITY_GET_SUCCESS, "Activity retrieved.",
            activityService.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/activities")
    @RequirePermission("crm:activity:manage")
    public ApiResponse<ActivityDto> createActivity(CreateActivityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACTIVITY_CREATED, "Activity created.",
            activityService.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @PUT
    @Path("/activities/{id}")
    @RequirePermission("crm:activity:manage")
    public ApiResponse<ActivityDto> updateActivity(@PathParam("id") UUID id,
                                                   UpdateActivityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACTIVITY_UPDATED, "Activity updated.",
            activityService.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/activities/{id}")
    @RequirePermission("crm:activity:manage")
    public ApiResponse<DeletedDto> deleteActivity(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACTIVITY_DELETED, "Activity deleted.",
            activityService.delete(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/tasks")
    @RequirePermission("crm:task:read")
    public ApiResponse<PagedData<TaskDto>> listTasks(
            @QueryParam("status") String status,
            @QueryParam("assignee_employee_id") String assigneeEmployeeId,
            @QueryParam("priority") String priority,
            @QueryParam("due_from") String dueFrom,
            @QueryParam("due_to") String dueTo,
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        TaskFilter filter = new TaskFilter(status,
            CrmSupport.parseUuid(assigneeEmployeeId, "assignee_employee_id"), priority,
            CrmSupport.parseDate(dueFrom, "due_from"), CrmSupport.parseDate(dueTo, "due_to"),
            entityType, CrmSupport.parseUuid(entityId, "entity_id"), page, size, sort, direction);
        var result = taskService.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_TASK_LIST_SUCCESS, "Tasks retrieved.",
            result.items(), result.page(), result.size(), result.totalItems());
    }

    @POST
    @Path("/tasks")
    @RequirePermission("crm:task:manage")
    public ApiResponse<TaskDto> createTask(CreateTaskRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TASK_CREATED, "Task created.",
            taskService.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/tasks/{id}")
    @RequirePermission("crm:task:read")
    public ApiResponse<TaskDto> getTask(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_TASK_GET_SUCCESS, "Task retrieved.",
            taskService.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/tasks/{id}")
    @RequirePermission("crm:task:manage")
    public ApiResponse<TaskDto> updateTask(@PathParam("id") UUID id, UpdateTaskRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TASK_UPDATED, "Task updated.",
            taskService.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/tasks/{id}/complete")
    @RequirePermission("crm:task:manage")
    public ApiResponse<TaskDto> completeTask(@PathParam("id") UUID id,
                                             CompleteTaskRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TASK_COMPLETED, "Task completed.",
            taskService.complete(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/tasks/{id}")
    @RequirePermission("crm:task:manage")
    public ApiResponse<DeletedDto> cancelTask(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_TASK_CANCELLED, "Task cancelled.",
            taskService.cancel(ctx.tenantId(), ctx.actorId(), id));
    }
}
