package com.vn9melody.openerp.modules.plugin.gateway;

import com.google.protobuf.Value;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.plugin.data.v1.PluginDataServiceGrpc;
import com.vn9melody.openerp.plugin.data.v1.Row;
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
 * In-process fake of the Plugin Data Gateway used to verify Core's compatibility
 * proxy (no database plugin data path in Core when the URL is configured).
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

    private static final class FakeGateway extends PluginDataServiceGrpc.PluginDataServiceImplBase {
        @Override
        public void execute(ExecuteRequest request, StreamObserver<ExecuteResponse> observer) {
            observer.onNext(ExecuteResponse.newBuilder()
                    .setSuccess(true)
                    .setCode("PLUGIN_DATA_SUCCESS")
                    .setRequestId(request.getRequestId())
                    .addRows(Row.newBuilder()
                            .putValues("name", Value.newBuilder().setStringValue("proxied").build())
                            .build())
                    .build());
            observer.onCompleted();
        }
    }
}
