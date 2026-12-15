package com.vn9melody.openerp.plugins.doctpl.grpc;

import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * TASK-646 / B1: verifies the caller identity of {@code DocumentVerifyService.Verify}
 * from gRPC metadata only. The identity is minted by the Core from an already
 * authenticated request and travels as metadata (mTLS/service token), never in
 * the {@link com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest}
 * body or a client-declared header. Both the canonical {@code x-openerp-*} keys
 * and the {@code PluginServiceIdentityResolver} keys used by the current Core
 * clients are accepted; the value is parsed and validated here.
 */
public final class GrpcCallerMetadata {

    /** Set by {@link PluginMetadataInterceptor} before the service method runs. */
    public static final Context.Key<Metadata> METADATA =
            Context.key("openerp.doctpl.grpc.metadata");

    public static final Metadata.Key<String> TENANT_ID =
            Metadata.Key.of("x-tenant-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> TENANT_ID_CANONICAL =
            Metadata.Key.of("x-openerp-tenant-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> PLUGIN_KEY =
            Metadata.Key.of("x-plugin-key", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> PLUGIN_KEY_CANONICAL =
            Metadata.Key.of("x-openerp-plugin-key", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> SERVICE_TOKEN =
            Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> SERVICE_TOKEN_CANONICAL =
            Metadata.Key.of("x-openerp-service-token", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> TRACE_ID =
            Metadata.Key.of("x-openerp-trace-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    public record Caller(UUID tenantId, String pluginKey, String traceId, String serviceToken) {}

    private GrpcCallerMetadata() {}

    /**
     * B4 / HANDOFF-S21-076: fail-closed service-token authentication. The shared
     * secret is mandatory — a blank receiver configuration or a missing/mismatched
     * metadata token is denied. This is an application-layer credential over the
     * gRPC call; it is NOT mTLS and no mTLS claim is made here.
     *
     * @param expectedToken configured shared secret (never a code literal)
     */
    public static Caller read(String expectedToken) {
        Metadata metadata = METADATA.get();
        if (metadata == null) {
            throw unauthenticated("PLUGIN_GRPC_IDENTITY_REQUIRED");
        }
        String tenantRaw = first(metadata, TENANT_ID, TENANT_ID_CANONICAL);
        UUID tenantId;
        try {
            tenantId = tenantRaw == null || tenantRaw.isBlank() ? null : UUID.fromString(tenantRaw.trim());
        } catch (IllegalArgumentException e) {
            throw unauthenticated("PLUGIN_GRPC_TENANT_INVALID");
        }
        if (tenantId == null) {
            throw unauthenticated("PLUGIN_GRPC_TENANT_REQUIRED");
        }
        String pluginKey = first(metadata, PLUGIN_KEY, PLUGIN_KEY_CANONICAL);
        if (pluginKey == null || pluginKey.isBlank()) {
            throw unauthenticated("PLUGIN_GRPC_PLUGIN_KEY_REQUIRED");
        }
        if (expectedToken == null || expectedToken.isBlank()) {
            throw unauthenticated("PLUGIN_GRPC_SERVICE_TOKEN_NOT_CONFIGURED");
        }
        String token = first(metadata, SERVICE_TOKEN, SERVICE_TOKEN_CANONICAL);
        if (token == null || token.isBlank()) {
            throw unauthenticated("PLUGIN_GRPC_SERVICE_TOKEN_REQUIRED");
        }
        if (!MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))) {
            throw unauthenticated("PLUGIN_GRPC_SERVICE_TOKEN_INVALID");
        }
        String trace = metadata.get(TRACE_ID);
        return new Caller(tenantId, pluginKey, trace, token);
    }

    /** Fail closed for unexpected callers; the allowlist is small and explicit. */
    public static void requirePluginKey(Caller caller, String... allowed) {
        for (String key : allowed) {
            if (key.equals(caller.pluginKey())) {
                return;
            }
        }
        throw status(Status.Code.PERMISSION_DENIED, "PLUGIN_GRPC_CALLER_FORBIDDEN");
    }

    public static StatusRuntimeException unauthenticated(String code) {
        return status(Status.Code.UNAUTHENTICATED, code);
    }

    public static StatusRuntimeException status(Status.Code code, String errorCode) {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, errorCode);
        return Status.fromCode(code).withDescription(errorCode).asRuntimeException(trailers);
    }

    private static String first(Metadata metadata, Metadata.Key<String> a, Metadata.Key<String> b) {
        String value = metadata.get(a);
        return value != null && !value.isBlank() ? value : metadata.get(b);
    }
}
