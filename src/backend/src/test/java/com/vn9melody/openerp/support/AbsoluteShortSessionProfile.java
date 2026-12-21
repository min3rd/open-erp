package com.vn9melody.openerp.support;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/**
 * ADR-S13-009 §5.1 — short absolute deadline to verify session expiry while idle
 * TTL still has remaining time: access=2s, idle=10s, absolute=3s, grace=2s.
 */
public class AbsoluteShortSessionProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
            "openerp.auth.access-token-ttl-seconds", "2",
            "openerp.auth.refresh-idle-ttl-seconds", "10",
            "openerp.auth.refresh-absolute-ttl-seconds", "3",
            "openerp.auth.refresh-rotation-grace-seconds", "2");
    }
}
