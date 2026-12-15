package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.EnqueueCommand;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginCommandGrpcAdapter.GrpcCaller;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-631 AC-S21-13 dual-mode rollback: disabling the gRPC data plane fails
 * closed with CROSS_PLUGIN_GRPC_UNAVAILABLE. There is no REST proxy to fall
 * back to (ADR-S21-004 D-04 / O-R21-02), and Kafka A1 settlement never auto
 * flips FAILED to OK.
 */
@QuarkusTest
@TestProfile(CrossPluginGrpcDualModeGuardTest.DisabledProfile.class)
class CrossPluginGrpcDualModeGuardTest {

    @Inject
    @io.quarkus.grpc.GrpcService
    CrossPluginCommandGrpcAdapter adapter;

    @Test
    @DisplayName("grpc-data-plane-enabled=false fails closed; no REST fallback is reintroduced")
    void grpcDisabledFailsClosed() {
        GrpcCaller caller = new GrpcCaller(UUID.randomUUID(), "form", "trace-disabled",
                "grpc-disabled-" + UUID.randomUUID(), false, "test");
        EnqueueCommand command = new EnqueueCommand("employee", "Thing", null, List.of());

        ApiException thrown = assertThrows(ApiException.class, () -> adapter.enqueue(caller, command));
        assertEquals(503, thrown.getStatusCode());
        assertEquals("CROSS_PLUGIN_GRPC_UNAVAILABLE", thrown.getCode());
    }

    public static class DisabledProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "openerp.crossplugin.grpc-data-plane-enabled", "false",
                    "openerp.plugin.db.direct-enabled", "false");
        }
    }
}
