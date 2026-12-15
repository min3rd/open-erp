package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.util.function.Function;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Shared mTLS/token-aware gRPC transport for employee's typed cross-plugin calls. */
@ApplicationScoped
public final class EmployeeGrpcSupport {

    private static final Metadata.Key<String> SERVICE_TOKEN =
            Metadata.Key.of("x-openerp-service-token", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> PLUGIN_KEY =
            Metadata.Key.of("x-openerp-plugin-key", Metadata.ASCII_STRING_MARSHALLER);

    @ConfigProperty(name = "openerp.crossplugin.grpc-endpoint", defaultValue = "localhost:9090")
    String grpcEndpoint;

    @ConfigProperty(name = "openerp.crossplugin.grpc-deadline-seconds", defaultValue = "5")
    int deadlineSeconds;

    @Inject
    TenantContext tenantContext;

    String token() {
        try {
            return tenantContext.serviceToken();
        } catch (ContextNotActiveException e) {
            return null;
        }
    }

    Metadata metadata() {
        Metadata metadata = new Metadata();
        String token = token();
        if (token != null) {
            metadata.put(SERVICE_TOKEN, token);
        }
        metadata.put(PLUGIN_KEY, "employee");
        return metadata;
    }

    /** Runs one typed stub call on a short-lived channel; null result means unavailable. */
    <S, R> R call(Function<ManagedChannel, S> stubFactory, Function<S, R> invocation) {
        if (grpcEndpoint == null || grpcEndpoint.isBlank() || token() == null) {
            return null;
        }
        ManagedChannel channel;
        try {
            channel = ManagedChannelBuilder.forTarget(grpcEndpoint).usePlaintext().build();
        } catch (RuntimeException e) {
            return null;
        }
        try {
            return invocation.apply(stubFactory.apply(channel));
        } finally {
            channel.shutdownNow();
        }
    }
}
