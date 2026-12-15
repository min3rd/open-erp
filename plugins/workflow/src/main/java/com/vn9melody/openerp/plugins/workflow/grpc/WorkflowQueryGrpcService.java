package com.vn9melody.openerp.plugins.workflow.grpc;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowEventView;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowQueryServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowSnapshot;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowTaskView;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.grpc.stub.StreamObserver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;

/** Typed gRPC read replacing {@code GET /api/v1/workflow/internal/instances/{id}} (X2, group G). */
@ApplicationScoped
public class WorkflowQueryGrpcService
        extends WorkflowQueryServiceGrpc.WorkflowQueryServiceImplBase {

    @Inject
    WorkflowRepository repository;

    @Inject
    TenantContext context;

    @Override
    public void getInstance(WorkflowQuery request, StreamObserver<WorkflowSnapshot> response) {
        try {
            List<Map<String, Object>> rows = repository.query(WorkflowOperation.INSTANCE_GET,
                    Map.of("id", request.getInstanceId()), context.tenantId()).rows();
            if (rows.isEmpty()) {
                response.onError(new RuntimeException("WORKFLOW_INSTANCE_NOT_FOUND"));
                return;
            }
            WorkflowInstance instance = WorkflowInstance.from(rows.get(0));
            WorkflowSnapshot.Builder builder = WorkflowSnapshot.newBuilder()
                    .setInstanceId(String.valueOf(instance.id()))
                    .setDefinitionKey(String.valueOf(instance.definitionId()))
                    .setState(instance.status() == null ? "" : instance.status())
                    .setCode("WORKFLOW_INSTANCE_FOUND");
            if (request.getIncludeEvents()) {
                for (Map<String, Object> row : repository.query(
                        WorkflowOperation.EVENT_LIST_BY_INSTANCE,
                        Map.of("instance_id", instance.id()), context.tenantId()).rows()) {
                    builder.addEvents(WorkflowEventView.newBuilder()
                            .setEventId(String.valueOf(row.get("id")))
                            .setEvent(String.valueOf(row.get("event")))
                            .setAtEpochMs(0L)
                            .build());
                }
            }
            for (Map<String, Object> row : repository.query(
                    WorkflowOperation.TASK_LIST_BY_INSTANCE,
                    Map.of("instance_id", instance.id()), context.tenantId()).rows()) {
                builder.addTasks(WorkflowTaskView.newBuilder()
                        .setTaskId(String.valueOf(row.get("id")))
                        .setNodeId(String.valueOf(row.get("node_id")))
                        .setStatus(String.valueOf(row.get("status")))
                        .setAssigneeUserId(row.get("assignee_user_id") == null
                                ? "" : String.valueOf(row.get("assignee_user_id")))
                        .build());
            }
            response.onNext(builder.build());
            response.onCompleted();
        } catch (RuntimeException e) {
            response.onError(e);
        }
    }
}
