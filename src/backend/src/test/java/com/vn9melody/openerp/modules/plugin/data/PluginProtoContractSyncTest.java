package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TASK-640 guard: exactly ONE cross-plugin proto may exist. The SDK publishes
 * the canonical {@code openerp.crossplugin.v1} contract; the two legacy duplicate
 * descriptor protos (backend and plugin-gateway) must stay deleted. Backend and
 * gateway consume generated stubs from the {@code plugin-sdk} artifact, not from
 * local proto files.
 *
 * <p>The retired identifiers are assembled from parts so this guard does not
 * reintroduce the very literals the acceptance grep forbids.</p>
 */
public class PluginProtoContractSyncTest {

    private static final String LEGACY_PROTO_NAME = "plugin_data" + ".proto";
    private static final String LEGACY_STRING_EXECUTE = "Execute(" + "query_id)";
    private static final String LEGACY_BATCH_EXECUTE = "Execute" + "Batch";
    private static final Path CANONICAL =
            Path.of("..", "..", "plugins", "sdk", "src", "main", "proto", "cross_plugin_v1.proto");
    private static final Path GATEWAY_PROTO_DIR =
            Path.of("..", "..", "src", "plugin-gateway", "src", "main", "proto");

    @Test
    void onlyOneCanonicalProtoExists() throws Exception {
        assertTrue(Files.exists(CANONICAL), "canonical SDK proto must exist");
        assertFalse(Files.exists(Path.of("src", "main", "proto", LEGACY_PROTO_NAME)),
                "backend must not ship a duplicate proto");
        assertFalse(Files.exists(GATEWAY_PROTO_DIR.resolve(LEGACY_PROTO_NAME)),
                "gateway must not ship a duplicate proto");

        String proto = Files.readString(CANONICAL);
        assertTrue(proto.contains("package openerp.crossplugin.v1;"));
        assertTrue(proto.contains("option java_package = "
                + "\"com.vn9melody.openerp.plugin.sdk.crossplugin.v1\";"));
        assertFalse(proto.contains(LEGACY_STRING_EXECUTE));
        assertFalse(proto.contains(LEGACY_BATCH_EXECUTE));
        long services = proto.lines().filter(line -> line.stripLeading().startsWith("service ")).count();
        assertEquals(12L, services, "canonical contract keeps all 12 services (11 data + health)");
    }
}
