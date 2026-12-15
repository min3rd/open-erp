package com.vn9melody.openerp.plugins.form.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteEnqueue;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteStatus;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EntityWriteStatusQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EnqueueAck;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.RecordRef;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.WriteStatus;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * ZERO-REST cross-plugin write producer for {@code form} (ADR-S21-004 1.2 §4,
 * D-02, O-R21-03). Former REST clients and
 * HTTP call-sites are removed: enqueue and status
 * now use the ONE canonical typed contract {@code cross_plugin_v1.proto}
 * ({@code CrossPluginCommandService.Enqueue/GetStatus}). The Core side writes
 * the outbox record in the same transaction and relays it to
 * {@code openerp.events} / {@code openerp.events.dlq} with idempotency and DLQ
 * (A1 M-12 option B, ack timeout 1800s is Core-owned and unchanged).
 *
 * <p>Tenant, plugin key, trace and idempotency are NEVER taken from the body:
 * they travel in gRPC metadata derived from the authenticated request-scoped
 * service token/tenant context. Transport failures stay retryable (PENDING),
 * never auto-FAIL to OK (A1 residual).</p>
 */
@ApplicationScoped
public class FormCrossPluginWriteClient {

    private static final Logger LOG = Logger.getLogger(FormCrossPluginWriteClient.class);
    private static final Metadata.Key<String> SERVICE_TOKEN =
            Metadata.Key.of("x-openerp-service-token", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> IDEMPOTENCY_KEY =
            Metadata.Key.of("x-openerp-idempotency-key", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> PLUGIN_KEY =
            Metadata.Key.of("x-openerp-plugin-key", Metadata.ASCII_STRING_MARSHALLER);

    @Inject
    ObjectMapper objectMapper;

    @Inject
    TenantContext tenantContext;

    @ConfigProperty(name = "openerp.crossplugin.grpc-endpoint", defaultValue = "localhost:9090")
    String grpcEndpoint;

    @ConfigProperty(name = "openerp.crossplugin.grpc-deadline-seconds", defaultValue = "5")
    int deadlineSeconds;

    public record EnqueueResult(boolean accepted, String eventId, String errorCode,
                                boolean retryable) {
        static EnqueueResult accepted(String eventId) {
            return new EnqueueResult(true, eventId, null, false);
        }

        static EnqueueResult terminal(String errorCode) {
            return new EnqueueResult(false, null, errorCode, false);
        }

        static EnqueueResult pending(String errorCode) {
            return new EnqueueResult(false, null, errorCode, true);
        }
    }

    public record StatusItem(String idempotencyKey, String status, String errorCode,
                             String aggregateId) {
    }

    public record StatusResult(boolean available, Map<String, StatusItem> items) {
        static StatusResult unavailable() {
            return new StatusResult(false, Map.of());
        }
    }

    /** Result of the former synchronous proxy path, now served over gRPC. */
    public record WriteResult(boolean ok, Object response, String error) {
    }

    public EnqueueResult enqueue(String targetPlugin, String targetEntity,
                                 Map<String, Object> record, String idempotencyKey) {
        String token = serviceToken();
        if (token == null || token.isBlank()) {
            return EnqueueResult.terminal("UNAUTHORIZED");
        }
        ManagedChannel channel = channel();
        if (channel == null) {
            return EnqueueResult.pending("CROSS_PLUGIN_WRITE_ENQUEUE_RETRY");
        }
        try {
            CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub stub =
                    CrossPluginCommandServiceGrpc.newBlockingStub(channel)
                            .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                    metadata(token, idempotencyKey)))
                            .withDeadlineAfter(Math.max(1, deadlineSeconds), TimeUnit.SECONDS);
            EntityWriteEnqueue request = EntityWriteEnqueue.newBuilder()
                    .setTargetPlugin(targetPlugin == null ? "" : targetPlugin)
                    .setTargetEntity(targetEntity == null ? "" : targetEntity)
                    .setRecord(RecordRef.newBuilder()
                            .setRecordType(targetEntity == null ? "" : targetEntity)
                            .setTypedDto(toBytes(record))
                            .build())
                    .build();
            EnqueueAck ack = stub.enqueue(request);
            if (ack.getAccepted()) {
                return EnqueueResult.accepted(ack.getEventId());
            }
            String code = ack.getCode() == null || ack.getCode().isBlank()
                    ? "CROSS_PLUGIN_WRITE_ENQUEUE_FAILED" : ack.getCode();
            boolean retryable = code.endsWith("_RETRY") || code.endsWith("_UNAVAILABLE");
            return retryable ? EnqueueResult.pending(code) : EnqueueResult.terminal(code);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin gRPC enqueue failed target=%s.%s: %s",
                    targetPlugin, targetEntity, e.getMessage());
            return EnqueueResult.pending("CROSS_PLUGIN_WRITE_ENQUEUE_RETRY");
        } finally {
            channel.shutdownNow();
        }
    }

    public StatusResult status(List<String> idempotencyKeys) {
        if (idempotencyKeys == null || idempotencyKeys.isEmpty()) {
            return new StatusResult(true, Map.of());
        }
        String token = serviceToken();
        if (token == null || token.isBlank()) {
            return StatusResult.unavailable();
        }
        ManagedChannel channel = channel();
        if (channel == null) {
            return StatusResult.unavailable();
        }
        try {
            CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub stub =
                    CrossPluginCommandServiceGrpc.newBlockingStub(channel)
                            .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                    metadata(token, idempotencyKeys.get(0))))
                            .withDeadlineAfter(Math.max(1, deadlineSeconds), TimeUnit.SECONDS);
            Map<String, StatusItem> items = new LinkedHashMap<>();
            for (String key : idempotencyKeys) {
                String eventId = key.startsWith("form:") ? key.substring(5) : key;
                EntityWriteStatus response = stub.getStatus(EntityWriteStatusQuery.newBuilder()
                        .setEventId(eventId).build());
                items.put(key, new StatusItem(key, mapStatus(response.getStatus()),
                        response.getErrorCode(), eventId));
            }
            return new StatusResult(true, items);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin gRPC status failed: %s", e.getMessage());
            return StatusResult.unavailable();
        } finally {
            channel.shutdownNow();
        }
    }

    /** Synchronous command path (former PROXY) over the same typed gRPC contract. */
    public WriteResult write(String targetPlugin, String targetEntity,
                             Map<String, Object> record, String idempotencyKey) {
        EnqueueResult result = enqueue(targetPlugin, targetEntity, record, idempotencyKey);
        return result.accepted()
                ? new WriteResult(true, result.eventId(), null)
                : new WriteResult(false, null, result.errorCode());
    }

    private static String mapStatus(WriteStatus status) {
        return switch (status) {
            case APPLIED -> "APPLIED";
            case FAILED -> "FAILED";
            case PENDING -> "PENDING";
            case NOT_FOUND -> "NOT_FOUND";
            default -> "PENDING";
        };
    }

    private com.google.protobuf.ByteString toBytes(Map<String, Object> record) {
        try {
            return com.google.protobuf.ByteString.copyFrom(
                    objectMapper.writeValueAsBytes(record == null ? Map.of() : record));
        } catch (Exception e) {
            return com.google.protobuf.ByteString.EMPTY;
        }
    }

    private Metadata metadata(String token, String idempotencyKey) {
        Metadata metadata = new Metadata();
        metadata.put(SERVICE_TOKEN, token);
        if (idempotencyKey != null) {
            metadata.put(IDEMPOTENCY_KEY, idempotencyKey);
        }
        metadata.put(PLUGIN_KEY, "form");
        return metadata;
    }

    private String serviceToken() {
        try {
            return tenantContext.serviceToken();
        } catch (ContextNotActiveException e) {
            return null;
        }
    }

    private ManagedChannel channel() {
        if (grpcEndpoint == null || grpcEndpoint.isBlank()) {
            return null;
        }
        try {
            return ManagedChannelBuilder.forTarget(grpcEndpoint).usePlaintext().build();
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin gRPC channel unavailable: %s", e.getMessage());
            return null;
        }
    }
}
