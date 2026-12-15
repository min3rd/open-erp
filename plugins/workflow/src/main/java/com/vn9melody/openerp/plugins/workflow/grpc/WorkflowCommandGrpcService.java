package com.vn9melody.openerp.plugins.workflow.grpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TaskAction;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.TaskActionAck;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowCreate;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WorkflowRef;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowInstance;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowTask;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowEngineService;
import io.grpc.stub.StreamObserver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;

/**
 * Typed gRPC replacement for the former data-carrying REST paths
 * {@code /api/v1/workflow/internal/instances} and {@code /tasks/{id}/actions}
 * (ADR-S21-004 1.2 §4.2.2 X1/X3, group G). Tenant/plugin identity is supplied
 * by the mTLS interceptor into the request-scoped context; it is never read
 * from the proto message or client-supplied header.
 */
@ApplicationScoped
public class WorkflowCommandGrpcService
        extends WorkflowCommandServiceGrpc.WorkflowCommandServiceImplBase {

    @Inject
    WorkflowEngineService engineService;

    @Inject
    ObjectMapper objectMapper;

    @Override
    public void createInstance(WorkflowCreate request, StreamObserver<WorkflowRef> response) {
        try {
            Map<String, Object> context = objectMapper.readValue(
                    request.getTypedContext().toByteArray(), Map.class);
            String idempotencyKey = request.getSourceRefKey().isBlank()
                    ? "grpc:" + request.getDefinitionKey() + ":" + request.getInitiatedBy()
                    : request.getSourceRefKey();
            UUID initiatedBy = parseUuid(request.getInitiatedBy());
            WorkflowInstance instance = engineService.open(request.getDefinitionKey(), context,
                    "GRPC", idempotencyKey, Map.of("source_ref_key", request.getSourceRefKey()),
                    initiatedBy);
            response.onNext(WorkflowRef.newBuilder()
                    .setInstanceId(String.valueOf(instance.id()))
                    .setCode("WORKFLOW_INSTANCE_OPENED")
                    .setOpenedAtEpochMs(instance.createdAt() == null ? 0L
                            : instance.createdAt().toInstant().toEpochMilli())
                    .build());
            response.onCompleted();
        } catch (RuntimeException e) {
            response.onError(e);
        } catch (Exception e) {
            response.onError(new RuntimeException("Invalid typed workflow context", e));
        }
    }

    @Override
    public void act(TaskAction request, StreamObserver<TaskActionAck> response) {
        try {
            String kind = request.getAction().name();
            WorkflowTask task = engineService.act(UUID.fromString(request.getTaskId()),
                    parseUuid(request.getActorUserId()), kind, request.getComment(),
                    request.getTargetStepNodeId(), parseUuid(request.getTargetUserId()));
            response.onNext(TaskActionAck.newBuilder()
                    .setTaskId(String.valueOf(task.id()))
                    .setCode("WORKFLOW_TASK_ACTED")
                    .setApplied(true)
                    .build());
            response.onCompleted();
        } catch (RuntimeException e) {
            response.onError(e);
        }
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return UUID.fromString(value);
    }
}
