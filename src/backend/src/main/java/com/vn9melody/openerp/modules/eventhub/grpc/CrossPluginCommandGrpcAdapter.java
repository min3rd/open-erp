package com.vn9melody.openerp.modules.eventhub.grpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteCode;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteOpsReplayService;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteService;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteStatusItem;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteStatusService;
import com.vn9melody.openerp.modules.plugin.data.PluginDataMetadataInterceptor;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentity;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteEnqueue;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteStatus;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteStatusQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WriteStatus;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginCommandServiceGrpc;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-640: the typed data-plane adapter for {@code CrossPluginCommandService}
 * (Enqueue/GetStatus) is now a real {@code @GrpcService} bound directly to the
 * ONE canonical contract {@code openerp.crossplugin.v1} published by
 * {@code plugin-sdk} (DES-API 1.7 §20.1, ADR-S21-004 1.2 §4.4). This closes the
 * TASK-631 gap where the adapter was a transport-agnostic stub without the
 * canonical proto on the Core classpath. Typed business methods stay unchanged
 * so no logic is duplicated; gRPC messages are mapped onto them and identity is
 * resolved from verified service-token/mTLS metadata, never from the body.
 *
 * <p>Settlement (applied/failed) remains Kafka-only (no auto FAILED -> OK).</p>
 */
@GrpcService
@Blocking
public class CrossPluginCommandGrpcAdapter
        extends CrossPluginCommandServiceGrpc.CrossPluginCommandServiceImplBase {

    private static final Logger LOG = Logger.getLogger(CrossPluginCommandGrpcAdapter.class);

    /** Canonical metadata keys; values are set by the verified mTLS/token interceptor. */
    public static final Metadata.Key<String> TRACE_ID =
            Metadata.Key.of("x-openerp-trace-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> IDEMPOTENCY_KEY =
            Metadata.Key.of("x-openerp-idempotency-key", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> ACTOR_ID =
            Metadata.Key.of("x-openerp-actor-id", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    /** Verified metadata; constructed by the gRPC identity resolver only. */
    public record GrpcCaller(UUID tenantId, String pluginKey, String traceId,
                             String idempotencyKey, boolean platformAdmin, String actorId) {
        public GrpcCaller {
            if (tenantId == null) {
                throw new ApiException(401, "TENANT_CONTEXT_REQUIRED", "tenant metadata is required");
            }
            if (pluginKey == null || pluginKey.isBlank()) {
                throw new ApiException(401, "CROSS_PLUGIN_WRITE_SOURCE_REQUIRED",
                        "plugin_key metadata is required");
            }
        }
    }

    /** Mirrors proto {@code RecordRef} / {@code EntityWriteEnqueue} fields. */
    public record EnqueueCommand(String targetPlugin, String targetEntity, JsonNode typedDto,
                                 List<String> allowedFields) {}

    /** Mirrors proto {@code EntityWriteStatusQuery}. */
    public record StatusQuery(List<String> eventIds) {}

    /** Mirrors proto {@code ReplayRequest}. */
    public record ReplayCommand(String eventId, String reason, String actorId) {}

    /** Mirrors proto {@code EnqueueAck}. */
    public record EnqueueAck(boolean accepted, String code, String eventId) {}

    /** Mirrors proto {@code EntityWriteStatus}; epoch ms derived from the settled/created instant. */
    public record StatusView(String eventId, String status, String errorCode,
                             long updatedAtEpochMs, String idempotencyKey) {}

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteStatusService statusService;

    @Inject
    CrossPluginWriteOpsReplayService replayService;

    @Inject
    PluginServiceIdentityResolver identityResolver;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.crossplugin.grpc-data-plane-enabled", defaultValue = "true")
    boolean grpcDataPlaneEnabled;

    /* ------------------------- canonical gRPC surface ------------------------- */

    @Override
    public void enqueue(EntityWriteEnqueue request,
                        StreamObserver<com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EnqueueAck> responseObserver) {
        try {
            EnqueueAck ack = enqueue(caller(), toCommand(request));
            responseObserver.onNext(com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EnqueueAck
                    .newBuilder()
                    .setAccepted(ack.accepted())
                    .setCode(ack.code() == null ? "" : ack.code())
                    .setEventId(ack.eventId() == null ? "" : ack.eventId())
                    .build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            fail(e, responseObserver);
        }
    }

    @Override
    public void getStatus(EntityWriteStatusQuery request,
                          StreamObserver<EntityWriteStatus> responseObserver) {
        try {
            GrpcCaller caller = caller();
            String eventId = request == null ? "" : request.getEventId();
            List<StatusView> views = getStatus(caller,
                    new StatusQuery(eventId == null || eventId.isBlank() ? List.of() : List.of(eventId)));
            EntityWriteStatus.Builder reply = EntityWriteStatus.newBuilder()
                    .setEventId(eventId == null ? "" : eventId);
            if (views.isEmpty()) {
                reply.setStatus(WriteStatus.NOT_FOUND)
                        .setCode("CROSS_PLUGIN_WRITE_NOT_FOUND");
            } else {
                StatusView view = views.get(0);
                reply.setStatus(writeStatus(view.status()))
                        .setCode(view.status() == null ? "" : view.status())
                        .setErrorCode(view.errorCode() == null ? "" : view.errorCode())
                        .setUpdatedAtEpochMs(view.updatedAtEpochMs());
            }
            responseObserver.onNext(reply.build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            fail(e, responseObserver);
        }
    }

    /** Builds verified caller identity from gRPC metadata (token/mTLS), never from body fields. */
    public GrpcCaller caller() {
        Metadata metadata = metadata();
        PluginServiceIdentity identity = identityResolver.resolve(metadata);
        String trace = metadata.get(TRACE_ID);
        String idempotency = metadata.get(IDEMPOTENCY_KEY);
        if (idempotency == null || idempotency.isBlank()) {
            idempotency = metadata.get(PluginServiceIdentityResolver.REQUEST_ID);
        }
        String actor = metadata.get(ACTOR_ID);
        return new GrpcCaller(identity.tenantId(), identity.pluginKey(), trace, idempotency,
                identity.system(), actor == null || actor.isBlank() ? identity.pluginKey() : actor);
    }

    private EnqueueCommand toCommand(EntityWriteEnqueue request) {
        if (request == null) {
            return null;
        }
        JsonNode dto;
        try {
            byte[] raw = request.getRecord().getTypedDto().toByteArray();
            dto = raw.length == 0 ? objectMapper.nullNode()
                    : objectMapper.readTree(new String(raw, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "typed_dto is not a valid typed DTO");
        }
        return new EnqueueCommand(request.getTargetPlugin(), request.getTargetEntity(), dto,
                request.getAllowedFieldsList());
    }

    private static WriteStatus writeStatus(String raw) {
        if (raw == null) {
            return WriteStatus.WRITE_STATUS_UNSPECIFIED;
        }
        try {
            return WriteStatus.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return WriteStatus.WRITE_STATUS_UNSPECIFIED;
        }
    }

    private static Metadata metadata() {
        Metadata metadata = PluginDataMetadataInterceptor.METADATA.get();
        return metadata != null ? metadata : new Metadata();
    }

    private static void fail(RuntimeException error, StreamObserver<?> observer) {
        Status.Code code = Status.Code.INTERNAL;
        String errorCode = "CROSS_PLUGIN_GRPC_FAILED";
        if (error instanceof ApiException api) {
            errorCode = api.getErrorCode() == null ? api.getCode() : api.getErrorCode();
            code = switch (api.getStatusCode()) {
                case 401 -> Status.Code.UNAUTHENTICATED;
                case 403 -> Status.Code.PERMISSION_DENIED;
                case 404 -> Status.Code.NOT_FOUND;
                case 400, 422 -> Status.Code.INVALID_ARGUMENT;
                case 503 -> Status.Code.UNAVAILABLE;
                case 409 -> Status.Code.ALREADY_EXISTS;
                default -> Status.Code.INTERNAL;
            };
        }
        if (errorCode == null || errorCode.isBlank()) {
            errorCode = "CROSS_PLUGIN_GRPC_FAILED";
        }
        LOG.debugf("cross-plugin command gRPC failure code=%s: %s", errorCode, error.getMessage());
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, errorCode);
        observer.onError(Status.fromCode(code).withDescription(errorCode).asRuntimeException(trailers));
    }

    /* --------------------- typed business logic (unchanged) ------------------- */

    /** Enqueue -> the same outbox transaction used by the old REST endpoint. */
    public EnqueueAck enqueue(GrpcCaller caller, EnqueueCommand command) {
        requireEnabled();
        if (command == null || command.targetPlugin() == null || command.targetEntity() == null
                || command.typedDto() == null || command.typedDto().isNull()) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "target_plugin, target_entity and typed_dto are required");
        }
        CrossPluginWriteService.Accepted accepted = writeService.request(
                caller.tenantId(), caller.pluginKey(), command.targetPlugin(),
                command.targetEntity(), command.typedDto(), caller.idempotencyKey());
        String code = accepted.created()
                ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACCEPTED
                : CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE;
        return new EnqueueAck(true, code, accepted.eventId().toString());
    }

    /** GetStatus -> typed status list; tenant/plugin from metadata only. */
    public List<StatusView> getStatus(GrpcCaller caller, StatusQuery query) {
        requireEnabled();
        List<CrossPluginWriteStatusItem> items = statusService.status(
                caller.tenantId(), caller.pluginKey(),
                query == null ? null : query.eventIds());
        return items.stream()
                .map(item -> new StatusView(
                        item.eventId() == null ? null : item.eventId().toString(),
                        item.status() == null ? null : item.status().name(),
                        item.errorCode(),
                        item.settledAt() == null ? 0L : item.settledAt().toEpochMilli(),
                        item.idempotencyKey()))
                .toList();
    }

    /** Replay -> SUPER_ADMIN/platform identity only; never auto-flips FAILED -> OK. */
    public CrossPluginWriteOpsReplayService.OpsReplayResult replay(GrpcCaller caller,
                                                                   ReplayCommand command) {
        requireEnabled();
        if (!caller.platformAdmin()) {
            throw new ApiException(403, "PLATFORM_ACCESS_DENIED",
                    "Cross-plugin write ops replay requires a platform admin identity");
        }
        if (command == null || command.eventId() == null) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "event_id is required");
        }
        return replayService.replay(caller.tenantId(), UUID.fromString(command.eventId()),
                false, null, command.reason(),
                command.actorId() == null ? caller.actorId() : command.actorId(),
                caller.traceId());
    }

    /** Fail closed: no REST proxy fallback when the gRPC data plane is disabled. */
    private void requireEnabled() {
        if (!grpcDataPlaneEnabled) {
            throw new ApiException(503, "CROSS_PLUGIN_GRPC_UNAVAILABLE",
                    "Cross-plugin gRPC data plane is disabled; REST data fallback is removed");
        }
    }
}
