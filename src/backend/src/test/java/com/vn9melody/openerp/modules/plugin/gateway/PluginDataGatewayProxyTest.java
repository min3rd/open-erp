package com.vn9melody.openerp.modules.plugin.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import io.grpc.Context;
import io.grpc.Metadata;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

/**
 * TASK-640: Core's gateway probe speaks the canonical {@code openerp.crossplugin.v1}
 * contract and forwards the verified service identity metadata unchanged. The
 * retired string-id descriptor proxy is not part of this contract.
 */
@QuarkusTest
@QuarkusTestResource(value = GatewayStubResource.class, restrictToAnnotatedClass = true)
class PluginDataGatewayProxyTest {

    @Inject
    PluginDataGatewayClient gatewayClient;

    @Test
    void forwardsCanonicalPingAndIdentityMetadataToGateway() {
        Metadata metadata = new Metadata();
        metadata.put(Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER),
                "test-service-token");
        Context attached = Context.current();
        Context previous = attached.attach();
        try {
            PingReply reply = gatewayClient.ping(
                    PingRequest.newBuilder().setService("openerp-plugin-data").build(), metadata);
            assertTrue(reply.getOk());
            assertEquals("PLUGIN_DATA_SUCCESS", reply.getCode());
            assertEquals("gateway-stub", reply.getVersion());
            assertEquals("test-service-token", GatewayStubResource.SERVICE_TOKEN.get());
        } finally {
            attached.detach(previous);
        }
    }
}
