package com.vn9melody.openerp.gateway.grpc;

import com.vn9melody.openerp.gateway.data.PluginDataException;
import com.vn9melody.openerp.gateway.identity.PluginDataMetadataInterceptor;
import com.vn9melody.openerp.gateway.identity.PluginServiceIdentity;
import com.vn9melody.openerp.gateway.identity.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginHealthServiceGrpc;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.opentelemetry.api.trace.Span;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-640: the standalone gateway speaks the ONE canonical cross-plugin
 * contract {@code openerp.crossplugin.v1} published by {@code plugin-sdk}. The
 * duplicated legacy descriptor proto with its string-id/batch execute is
 * removed; descriptor strings are no longer a data
 * plane (AGENTS #24, DES-API 1.7 §20.1). Identity (tenant/plugin) is resolved
 * here from the verified service token / mTLS metadata, never from the request.
 */
@GrpcService
@Blocking
public class PluginDataGatewayGrpcService extends PluginHealthServiceGrpc.PluginHealthServiceImplBase {

    private static final Logger LOG = Logger.getLogger(PluginDataGatewayGrpcService.class);
    public static final String HEALTHY_CODE = "PLUGIN_DATA_HEALTHY";

    private static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    @Inject
    PluginServiceIdentityResolver identityResolver;

    @ConfigProperty(name = "openerp.plugin.data.contract-version", defaultValue = "1.0.0")
    String contractVersion;

    @Override
    public void ping(PingRequest request, StreamObserver<PingReply> responseObserver) {
        try {
            PluginServiceIdentity identity = identity();
            responseObserver.onNext(PingReply.newBuilder()
                    .setOk(true)
                    .setCode(HEALTHY_CODE)
                    .setVersion(contractVersion == null ? "1.0.0" : contractVersion)
                    .build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            fail(e, responseObserver);
        }
    }

    private PluginServiceIdentity identity() {
        Metadata metadata = PluginDataMetadataInterceptor.METADATA.get();
        PluginServiceIdentity identity = identityResolver.resolve(
                metadata != null ? metadata : new Metadata());
        Span span = Span.current();
        if (span.getSpanContext().isValid()) {
            span.setAttribute("tenant_id", identity.tenantId().toString());
            span.setAttribute("plugin_key", identity.pluginKey());
        }
        return identity;
    }

    private void fail(RuntimeException error, StreamObserver<?> observer) {
        PluginDataException exception = error instanceof PluginDataException plugin
                ? plugin
                : new PluginDataException(PluginDataException.Code.EXECUTION_FAILED,
                        "PLUGIN_DATA_GATEWAY_FAILED", error);
        String code = exception.getMessage() != null ? exception.getMessage() : "PLUGIN_DATA_GATEWAY_FAILED";
        int separator = code.indexOf(':');
        if (separator > 0) {
            code = code.substring(0, separator);
        }
        LOG.debugf("gateway canonical gRPC failure code=%s trace_id=%s: %s",
                code, Span.current().getSpanContext().getTraceId(), exception.getMessage());
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, code);
        observer.onError(Status.fromCode(exception.status())
                .withDescription(code)
                .asRuntimeException(trailers));
    }
}
