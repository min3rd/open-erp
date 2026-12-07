package com.vn9melody.openerp.modules.plugin.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.plugin.data.PluginDataGrpcService;
import com.vn9melody.openerp.modules.plugin.data.PluginDataMetadataInterceptor;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.stub.StreamObserver;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-09/11: Core's gRPC endpoint proxies to the standalone gateway when
 * {@code openerp.plugin.data.gateway-url} is set and forwards the service
 * identity metadata unchanged.
 */
@QuarkusTest
@QuarkusTestResource(value = GatewayStubResource.class, restrictToAnnotatedClass = true)
class PluginDataGatewayProxyTest {

    @Inject
    @io.quarkus.grpc.GrpcService
    PluginDataGrpcService grpcService;

    @Test
    void forwardsExecuteAndIdentityMetadataToGateway() throws Exception {
        Metadata metadata = new Metadata();
        metadata.put(Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER),
                "test-service-token");
        Context attached = Context.current()
                .withValue(PluginDataMetadataInterceptor.METADATA, metadata);
        Context previous = attached.attach();
        try {
            AtomicReference<ExecuteResponse> response = new AtomicReference<>();
            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            grpcService.execute(ExecuteRequest.newBuilder()
                            .setQueryId("gateway-demo.widgets.list")
                            .setRequestId("proxy-1")
                            .build(),
                    new StreamObserver<>() {
                        @Override
                        public void onNext(ExecuteResponse value) {
                            response.set(value);
                        }

                        @Override
                        public void onError(Throwable throwable) {
                            error.set(throwable);
                            done.countDown();
                        }

                        @Override
                        public void onCompleted() {
                            done.countDown();
                        }
                    });

            assertTrue(done.await(10, TimeUnit.SECONDS), "Gateway proxy did not complete");
            assertNull(error.get(), () -> "Gateway proxy failed: " + error.get());
            assertEquals("PLUGIN_DATA_SUCCESS", response.get().getCode());
            assertEquals("proxy-1", response.get().getRequestId());
            assertEquals("proxied",
                    response.get().getRows(0).getValuesMap().get("name").getStringValue());
            assertEquals("test-service-token", GatewayStubResource.SERVICE_TOKEN.get());
        } finally {
            attached.detach(previous);
        }
    }
}
