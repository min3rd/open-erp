package com.vn9melody.openerp.support;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/**
 * ADR-S13-009 §5.1 — short TTLs for real PostgreSQL + Redis session rotation tests.
 * access=2s, sliding idle=6s, absolute=30s, rotation grace=2s.
 */
public class ShortSessionRotationProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
            "openerp.auth.access-token-ttl-seconds", "2",
            "openerp.auth.refresh-idle-ttl-seconds", "6",
            "openerp.auth.refresh-absolute-ttl-seconds", "30",
            "openerp.auth.refresh-rotation-grace-seconds", "2");
    }
}
