package com.vn9melody.openerp.modules.eventhub.grpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteCode;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchAck;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTargetDispatcher.DispatchCommand;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.RecordRef;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-644: production {@link CrossPluginWriteTargetDispatcher.DispatchTransport}.
 *
 * <p>This is the typed gRPC data plane for SaaS cross-plugin writes
 * (ADR-S21-004 1.4 §4.2 #17/#24, DES-API §20.1, AC-S21-13/18): it maps a
 * {@link DispatchCommand} onto the canonical {@code DispatchRequest} proto and
 * reads back a typed {@code DispatchAck}. No {@code HttpClient}, no REST data
 * call-site and no free-form payload map are introduced. Tenant, producer,
 * event id and idempotency key are command claims minted from the already
 * verified Core request and are also attached as gRPC metadata; the receiving
 * plugin authorizes from mTLS/service-token metadata, never from the body.</p>
 *
 * <p>Transport-level failures fail closed to {@code unavailable}, which keeps
 * the existing unavailable-to-DLQ settlement and never masquerades as an
 * applied write. A structured {@code DISPATCH_ACK_FAILED} from the target is a
 * terminal business rejection and is mapped to {@link DispatchAck#failed}.</p>
 */
@ApplicationScoped
public class GrpcDispatchTransport implements CrossPluginWriteTargetDispatcher.DispatchTransport {

    private static final Logger LOG = Logger.getLogger(GrpcDispatchTransport.class);

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.crossplugin.dispatch.grpc-host", defaultValue = "localhost")
    String targetHost;

    @ConfigProperty(name = "openerp.crossplugin.dispatch.grpc-port", defaultValue = "9091")
    int targetPort;

    @ConfigProperty(name = "openerp.crossplugin.dispatch.grpc-timeout-seconds", defaultValue = "30")
    int timeoutSeconds;

    /** B4: mandatory outbound service token; absent/blank fails closed. */
    @ConfigProperty(name = CrossPluginGrpcCredentials.CONFIG_KEY)
    java.util.Optional<String> configuredServiceToken;

    String serviceToken() {
        return configuredServiceToken.orElse("");
    }

    /** Test seam: a method call reaches the contextual instance behind the CDI proxy. */
    void setServiceTokenForTest(java.util.Optional<String> token) {
        this.configuredServiceToken = token;
    }

    /** Test seam: a real blocking stub bound to a random-port test server. */
    volatile CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub stubOverride;

    private volatile ManagedChannel channel;
    private volatile CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub channelStub;

    public void setStubOverride(
            CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub stubOverride) {
        this.stubOverride = stubOverride;
    }

    @Override
    public DispatchAck dispatch(DispatchCommand command) {
        try {
            DispatchRequest request = toRequest(command);
            Metadata metadata = metadata(command);
            CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub callStub = stub()
                    .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata))
                    .withDeadlineAfter(Math.max(1, timeoutSeconds), TimeUnit.SECONDS);
            return fromAck(callStub.dispatch(request));
        } catch (StatusRuntimeException e) {
            LOG.warnf("Cross-plugin gRPC dispatch unavailable target=%s status=%s: %s",
                    command == null ? "unknown" : command.targetPlugin(),
                    e.getStatus().getCode(), e.getMessage());
            return DispatchAck.unavailable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin gRPC dispatch failed target=%s: %s",
                    command == null ? "unknown" : command.targetPlugin(), e.getMessage());
            return DispatchAck.unavailable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
    }

    private DispatchRequest toRequest(DispatchCommand command) {
        if (command == null || command.tenantId() == null || command.targetPlugin() == null) {
            throw new IllegalArgumentException("tenant_id and target_plugin are required");
        }
        JsonNode record = command.typedRecord() == null ? objectMapper.nullNode() : command.typedRecord();
        final byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(record);
        } catch (Exception e) {
            throw new IllegalArgumentException("typed record is not serializable", e);
        }
        String targetEntity = emptyIfNull(command.targetEntity());
        return DispatchRequest.newBuilder()
                .setTenantId(command.tenantId().toString())
                .setProducerPlugin(emptyIfNull(command.producerPlugin()))
                .setTargetPlugin(command.targetPlugin())
                .setTargetEntity(targetEntity)
                .setEventId(command.eventId() == null ? "" : command.eventId().toString())
                .setIdempotencyKey(emptyIfNull(command.idempotencyKey()))
                .setCommand(RecordRef.newBuilder()
                        .setRecordType(targetEntity)
                        .setTypedDto(ByteString.copyFrom(payload)))
                .setTraceId(emptyIfNull(command.traceId()))
                .build();
    }

    /** Identity claims travel as metadata, never as client-declared body truth. */
    private Metadata metadata(DispatchCommand command) {
        Metadata metadata = new Metadata();
        metadata.put(PluginServiceIdentityResolver.TENANT_ID, command.tenantId().toString());
        metadata.put(PluginServiceIdentityResolver.PLUGIN_KEY, emptyIfNull(command.producerPlugin()));
        if (command.traceId() != null && !command.traceId().isBlank()) {
            metadata.put(CrossPluginCommandGrpcAdapter.TRACE_ID, command.traceId());
        }
        if (command.idempotencyKey() != null && !command.idempotencyKey().isBlank()) {
            metadata.put(CrossPluginCommandGrpcAdapter.IDEMPOTENCY_KEY, command.idempotencyKey());
        }
        CrossPluginGrpcCredentials.attach(metadata, serviceToken());
        return metadata;
    }

    private static DispatchAck fromAck(com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DispatchAck ack) {
        if (ack == null) {
            return DispatchAck.unavailable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        }
        String code = emptyIfNull(ack.getCode());
        String aggregateId = emptyIfNull(ack.getAggregateId());
        return switch (ack.getStatus()) {
            case DISPATCH_ACK_APPLIED -> DispatchAck.applied(aggregateId);
            case DISPATCH_ACK_DUPLICATE -> DispatchAck.duplicate(aggregateId);
            case DISPATCH_ACK_FAILED -> DispatchAck.failed(code);
            case DISPATCH_ACK_RETRYABLE -> DispatchAck.retryable(code);
            case DISPATCH_ACK_UNAVAILABLE -> DispatchAck.unavailable(code);
            default -> DispatchAck.unavailable(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE);
        };
    }

    private CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub stub() {
        CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub override = stubOverride;
        if (override != null) {
            return override;
        }
        CrossPluginCommandServiceGrpc.CrossPluginCommandServiceBlockingStub cached = channelStub;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (channelStub == null) {
                channel = ManagedChannelBuilder.forAddress(targetHost, Math.max(1, targetPort))
                        .usePlaintext()
                        .build();
                channelStub = CrossPluginCommandServiceGrpc.newBlockingStub(channel);
            }
            return channelStub;
        }
    }

    @PreDestroy
    void closeChannel() {
        ManagedChannel active = channel;
        if (active != null) {
            active.shutdownNow();
        }
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
