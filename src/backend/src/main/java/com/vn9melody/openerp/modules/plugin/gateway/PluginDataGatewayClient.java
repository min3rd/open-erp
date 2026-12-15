package com.vn9melody.openerp.modules.plugin.gateway;

import com.vn9melody.openerp.modules.plugin.data.PluginDataException;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginHealthServiceGrpc;
import io.grpc.Metadata;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.MetadataUtils;
import io.netty.handler.ssl.SslContext;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapSetter;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.File;
import java.net.URI;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-640: compatibility probe to the standalone Plugin Data Gateway. The
 * descriptor-based string-id/batch proxy is retired (one canonical
 * {@code openerp.crossplugin.v1} contract only); this
 * client now speaks the canonical {@code PluginHealthService.Ping} so a gateway
 * can be health-checked with the same typed stub the plugins use. The original
 * service identity metadata is forwarded unchanged; identity is always resolved
 * by the receiving interceptor from the verified token/mTLS, not from the body.
 */
@ApplicationScoped
public class PluginDataGatewayClient {

    private static final Logger LOG = Logger.getLogger(PluginDataGatewayClient.class);

    private static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    @ConfigProperty(name = "openerp.plugin.data.gateway-url")
    Optional<String> gatewayUrl;

    @ConfigProperty(name = "openerp.plugin.data.gateway-deadline-ms", defaultValue = "5000")
    long deadlineMs;

    @ConfigProperty(name = "openerp.plugin.data.gateway-tls-ca")
    Optional<String> tlsCa;

    @ConfigProperty(name = "openerp.plugin.data.gateway-tls-cert")
    Optional<String> tlsCert;

    @ConfigProperty(name = "openerp.plugin.data.gateway-tls-key")
    Optional<String> tlsKey;

    private volatile ManagedChannel channel;

    public boolean enabled() {
        return gatewayUrl != null && gatewayUrl.isPresent() && !gatewayUrl.get().isBlank();
    }

    public String target() {
        return gatewayUrl == null ? "" : gatewayUrl.orElse("");
    }

    /** Health probe over the one canonical cross-plugin contract. */
    public PingReply ping(PingRequest request, Metadata metadata) {
        try {
            return stub(metadata).ping(request);
        } catch (StatusRuntimeException e) {
            throw mapError("ping", e);
        }
    }

    private PluginHealthServiceGrpc.PluginHealthServiceBlockingStub stub(Metadata metadata) {
        Metadata headers = new Metadata();
        if (metadata != null) {
            for (String key : new String[]{
                    "x-service-token", "authorization", "x-plugin-key", "x-tenant-id", "x-scope",
                    "x-request-id", "x-openerp-trace-id", "x-openerp-idempotency-key"}) {
                Metadata.Key<String> metadataKey = Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER);
                String value = metadata.get(metadataKey);
                if (value != null && !value.isBlank()) {
                    headers.put(metadataKey, value);
                }
            }
        }
        injectTraceParent(headers);
        return PluginHealthServiceGrpc.newBlockingStub(channel())
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers))
                .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
    }

    /** W3C trace context is propagated explicitly because the channel is created by code. */
    private void injectTraceParent(Metadata headers) {
        try {
            W3CTraceContextPropagator.getInstance().inject(
                    Context.current(), headers, new TextMapSetter<Metadata>() {
                        @Override
                        public void set(Metadata carrier, String key, String value) {
                            if (key != null && value != null) {
                                carrier.put(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER), value);
                            }
                        }
                    });
        } catch (RuntimeException e) {
            LOG.debugf("Cannot inject traceparent into gateway call: %s", e.getMessage());
        }
    }

    private ManagedChannel channel() {
        ManagedChannel current = channel;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (channel == null) {
                channel = buildChannel();
            }
            return channel;
        }
    }

    private ManagedChannel buildChannel() {
        URI uri = URI.create(gatewayUrl.orElse("").trim());
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new PluginDataException(PluginDataException.Code.UNAVAILABLE,
                    "PLUGIN_DATA_GATEWAY_URL_INVALID");
        }
        boolean tls = "https".equalsIgnoreCase(uri.getScheme());
        int port = uri.getPort() > 0 ? uri.getPort() : (tls ? 443 : 9091);
        NettyChannelBuilder builder = NettyChannelBuilder.forAddress(host, port);
        if (tls) {
            if (isBlank(tlsCa) || isBlank(tlsCert) || isBlank(tlsKey)) {
                throw new PluginDataException(PluginDataException.Code.UNAVAILABLE,
                        "PLUGIN_DATA_GATEWAY_TLS_NOT_CONFIGURED");
            }
            try {
                SslContext ssl = GrpcSslContexts.forClient()
                        .trustManager(new File(tlsCa.orElseThrow()))
                        .keyManager(new File(tlsCert.orElseThrow()), new File(tlsKey.orElseThrow()))
                        .build();
                builder.sslContext(ssl);
            } catch (Exception e) {
                throw new PluginDataException(PluginDataException.Code.UNAVAILABLE,
                        "PLUGIN_DATA_GATEWAY_TLS_INVALID", e);
            }
        } else {
            builder.usePlaintext();
        }
        return builder.build();
    }

    private PluginDataException mapError(String operation, StatusRuntimeException error) {
        PluginDataException.Code code = switch (error.getStatus().getCode()) {
            case UNAVAILABLE, DEADLINE_EXCEEDED -> PluginDataException.Code.UNAVAILABLE;
            case PERMISSION_DENIED, UNAUTHENTICATED -> PluginDataException.Code.INVALID_IDENTITY;
            case INVALID_ARGUMENT -> PluginDataException.Code.PARAM_INVALID;
            case FAILED_PRECONDITION -> PluginDataException.Code.PLUGIN_NOT_ACTIVE;
            case ALREADY_EXISTS -> PluginDataException.Code.IDEMPOTENCY_CONFLICT;
            case ABORTED -> PluginDataException.Code.IDEMPOTENCY_IN_PROGRESS;
            default -> PluginDataException.Code.EXECUTION_FAILED;
        };
        String remoteCode = null;
        Metadata trailers = error.getTrailers();
        if (trailers != null && trailers.get(ERROR_CODE) != null) {
            remoteCode = trailers.get(ERROR_CODE);
        }
        String message = remoteCode != null && !remoteCode.isBlank()
                ? remoteCode
                : "PLUGIN_DATA_GATEWAY_REQUEST_FAILED";
        LOG.warnf("Plugin data gateway probe failed operation=%s target=%s status=%s code=%s",
                operation, target(), error.getStatus().getCode(), message);
        return new PluginDataException(code, message, error);
    }

    private boolean isBlank(Optional<String> value) {
        return value == null || value.isEmpty() || value.get().isBlank();
    }

    @PreDestroy
    void close() {
        ManagedChannel current = channel;
        if (current != null) {
            current.shutdownNow();
        }
    }
}
