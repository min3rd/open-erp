package com.vn9melody.openerp.plugins.employee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.AdminList;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.AdminListQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TaskAction;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TaskActionAck;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TaskActionKind;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TenantAdminQueryServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowCreate;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowQueryServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowRef;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowSnapshot;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowTaskView;
import com.google.protobuf.ByteString;
import io.grpc.stub.MetadataUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Workflow delegation via canonical typed gRPC (ADR-S21-004 1.2 §4.2
 * #20..#23), replacing every former REST call to
 * the former internal workflow and tenant-admin REST paths.
 */
@ApplicationScoped
public class WorkflowApprovalClient {

    private static final Logger LOG = Logger.getLogger(WorkflowApprovalClient.class);

    @Inject
    EmployeeGrpcSupport transport;

    @Inject
    ObjectMapper objectMapper;

    public record Progress(WorkflowInstanceView instance, List<TaskView> tasks) {}
    public record WorkflowInstanceView(String id, String status, String outcome) {}
    public record TaskView(String id, String nodeId, String status, String approvalMode,
                           List<String> assignees, List<String> candidates,
                           List<Map<String, Object>> actionVotes) {}

    public UUID openInstance(UUID initiatedBy, Map<String, Object> context,
            String idempotencyKey, Map<String, Object> sourceRef) {
        WorkflowRef ref = transport.call(
                channel -> WorkflowCommandServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.createInstance(WorkflowCreate.newBuilder()
                        .setDefinitionKey("employee-profile-change")
                        .setTypedContext(bytes(context))
                        .setSourceRefKey(idempotencyKey)
                        .setInitiatedBy(String.valueOf(initiatedBy))
                        .build()));
        if (ref == null || ref.getInstanceId().isBlank()) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        return UUID.fromString(ref.getInstanceId());
    }

    public Progress progress(UUID instanceId) {
        WorkflowSnapshot snapshot = transport.call(
                channel -> WorkflowQueryServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.getInstance(WorkflowQuery.newBuilder()
                        .setInstanceId(String.valueOf(instanceId))
                        .setIncludeEvents(false).build()));
        if (snapshot == null) {
            throw new IllegalStateException("WORKFLOW_INSTANCE_UNAVAILABLE");
        }
        List<TaskView> tasks = new ArrayList<>();
        for (WorkflowTaskView task : snapshot.getTasksList()) {
            tasks.add(new TaskView(task.getTaskId(), task.getNodeId(), task.getStatus(),
                    "ANY_ONE", List.of(task.getAssigneeUserId()), List.of(), List.of()));
        }
        return new Progress(new WorkflowInstanceView(snapshot.getInstanceId(),
                snapshot.getState(), snapshot.getCode()), tasks);
    }

    public void act(UUID taskId, UUID actor, String action, String comment,
            String targetStepNodeId, UUID targetUserId) {
        transport.call(
                channel -> WorkflowCommandServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.act(TaskAction.newBuilder()
                        .setTaskId(String.valueOf(taskId))
                        .setActorUserId(String.valueOf(actor))
                        .setAction(taskActionKind(action))
                        .setComment(comment == null ? "" : comment)
                        .setTargetStepNodeId(targetStepNodeId == null ? "" : targetStepNodeId)
                        .setTargetUserId(targetUserId == null ? "" : String.valueOf(targetUserId))
                        .build()));
    }

    public List<String> tenantAdmins() {
        AdminList admins = transport.call(
                channel -> TenantAdminQueryServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.list(AdminListQuery.newBuilder().setActiveOnly(true).build()));
        if (admins == null) {
            LOG.warn("Cannot resolve tenant admins over gRPC");
            return List.of();
        }
        return List.copyOf(admins.getUserIdsList());
    }

    private ByteString bytes(Map<String, Object> value) {
        try {
            return ByteString.copyFrom(objectMapper.writeValueAsBytes(value == null ? Map.of() : value));
        } catch (Exception e) {
            return ByteString.EMPTY;
        }
    }

    private static TaskActionKind taskActionKind(String action) {
        if ("REJECT".equalsIgnoreCase(action)) {
            return TaskActionKind.REJECT;
        }
        return TaskActionKind.APPROVE;
    }
}
