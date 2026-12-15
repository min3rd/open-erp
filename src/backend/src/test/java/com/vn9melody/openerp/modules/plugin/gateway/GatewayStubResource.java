package com.vn9melody.openerp.modules.plugin.gateway;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginHealthServiceGrpc;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.ServerInterceptors;
import io.grpc.stub.StreamObserver;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TASK-640: in-process fake gateway speaking the ONE canonical
 * {@code openerp.crossplugin.v1} health contract, used to verify that Core's
 * gateway probe forwards the service identity metadata unchanged. No duplicate
 * proto and no descriptor data plane.
 */
public class GatewayStubResource implements QuarkusTestResourceLifecycleManager {

    public static final AtomicReference<String> SERVICE_TOKEN = new AtomicReference<>();

    private static final Metadata.Key<String> TOKEN =
            Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER);

    private Server server;

    @Override
    public Map<String, String> start() {
        try {
            server = ServerBuilder.forPort(0)
                    .addService(ServerInterceptors.intercept(new FakeGateway(), new TokenCapture()))
                    .build()
                    .start();
            return Map.of("openerp.plugin.data.gateway-url",
                    "http://localhost:" + server.getPort());
        } catch (Exception e) {
            throw new IllegalStateException("Cannot start fake plugin data gateway", e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            server.shutdownNow();
        }
    }

    private static final class TokenCapture implements ServerInterceptor {
        @Override
        public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
            SERVICE_TOKEN.set(headers.get(TOKEN));
            return next.startCall(call, headers);
        }
    }

    private static final class FakeGateway extends PluginHealthServiceGrpc.PluginHealthServiceImplBase {
        @Override
        public void ping(PingRequest request, StreamObserver<PingReply> observer) {
            observer.onNext(PingReply.newBuilder()
                    .setOk(true)
                    .setCode("PLUGIN_DATA_SUCCESS")
                    .setVersion("gateway-stub")
                    .build());
            observer.onCompleted();
        }
    }
}
