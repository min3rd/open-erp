package com.vn9melody.openerp.support;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/**
 * Sprint 22 / W10: enables the optional read-replica routing path only for
 * the legacy read/replica routing tests. The default test profile keeps
 * {@code openerp.datasource.read.enabled=false} matching the SME default
 * (read replica is an optional extras-profile service).
 */
public class ReadReplicaTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of("openerp.datasource.read.enabled", "true");
    }
}
