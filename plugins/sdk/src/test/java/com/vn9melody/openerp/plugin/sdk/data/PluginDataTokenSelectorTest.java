package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Unit tests for the dispatch/data-plane token selector (TASK-629, T21-11). */
class PluginDataTokenSelectorTest {

    @Test
    void detectsDispatchAudienceString() {
        assertTrue(PluginDataTokenSelector.isDispatchToken(jwt(
                "{\"aud\":\"plugin-dispatch\",\"tenant_id\":\"t\",\"plugin_key\":\"employee\"}")));
    }

    @Test
    void detectsDispatchAudienceArray() {
        assertTrue(PluginDataTokenSelector.isDispatchToken(jwt(
                "{\"aud\":[\"plugin-data\",\"plugin-dispatch\"]}")));
    }

    @Test
    void detectsDispatchScopeWithoutAudience() {
        assertTrue(PluginDataTokenSelector.isDispatchToken(jwt(
                "{\"dispatch_scope\":\"CROSS_PLUGIN_WRITE\"}")));
    }

    @Test
    void acceptsPluginDataToken() {
        assertFalse(PluginDataTokenSelector.isDispatchToken(jwt(
                "{\"aud\":\"plugin-data\",\"tenant_id\":\"t\",\"plugin_key\":\"employee\"}")));
    }

    @Test
    void rejectsMissingMalformedOrBlankToken() {
        assertFalse(PluginDataTokenSelector.isDispatchToken(null));
        assertFalse(PluginDataTokenSelector.isDispatchToken(""));
        assertFalse(PluginDataTokenSelector.isDispatchToken("not-a-jwt"));
        assertFalse(PluginDataTokenSelector.isDispatchToken("e30.%%%.sig"));
    }

    private static String jwt(String payloadJson) {
        String header = base64Url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        String payload = base64Url(payloadJson);
        return header + "." + payload + ".signature";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
