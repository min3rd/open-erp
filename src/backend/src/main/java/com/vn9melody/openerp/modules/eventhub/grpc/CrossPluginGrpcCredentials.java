package com.vn9melody.openerp.modules.eventhub.grpc;

import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import io.grpc.Metadata;

/**
 * B4 / HANDOFF-S21-076: single place where Core attaches the mandatory service
 * token to every outbound cross-plugin gRPC call (dispatch, public verify,
 * onboarding notification). The receivers validate the same shared secret
 * fail-closed. This is an application-layer credential over the gRPC channel;
 * it does NOT establish mTLS and no mTLS claim is made.
 */
public final class CrossPluginGrpcCredentials {

    public static final String CONFIG_KEY = "openerp.crossplugin.grpc.service-token";

    private CrossPluginGrpcCredentials() {}

    /** Fail closed locally as well: never send an unauthenticated data call. */
    public static void attach(Metadata metadata, String serviceToken) {
        if (serviceToken == null || serviceToken.isBlank()) {
            throw new IllegalStateException("PLUGIN_GRPC_SERVICE_TOKEN_NOT_CONFIGURED");
        }
        metadata.put(PluginServiceIdentityResolver.SERVICE_TOKEN, serviceToken);
    }
}
