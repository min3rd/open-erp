package com.vn9melody.openerp.modules.plugin.data;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingReply;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PingRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginHealthServiceGrpc;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * TASK-640: Core's sole plugin-data gRPC surface is now the ONE canonical
 * contract published by {@code plugin-sdk} — {@code openerp.crossplugin.v1}.
 * The retired legacy descriptor proto and its string-id/batch-execute data
 * plane are gone: descriptor strings are
 * never accepted as a cross-plugin data plane (AGENTS #24, DES-API 1.7 §20.1,
 * ADR-S21-004 1.2 §4.4). The typed use-case services (cross-plugin command,
 * scope projection, identity query, ...) are bound by their own
 * {@code @GrpcService} adapters on the same canonical artifact.
 *
 * <p>Only the retained health service ({@code PluginHealthService.Ping}) lives
 * here. Identity/metadata for the typed services is resolved from the verified
 * service token / mTLS by the interceptors, never from a request body.</p>
 */
@GrpcService
@Blocking
public class PluginDataGrpcService extends PluginHealthServiceGrpc.PluginHealthServiceImplBase {

    /** Canonical UPPER_SNAKE_CASE health code, stable for i18n mapping. */
    public static final String HEALTHY_CODE = "PLUGIN_DATA_HEALTHY";

    @ConfigProperty(name = "openerp.plugin.data.contract-version", defaultValue = "1.0.0")
    String contractVersion;

    @Override
    public void ping(PingRequest request, StreamObserver<PingReply> responseObserver) {
        responseObserver.onNext(PingReply.newBuilder()
                .setOk(true)
                .setCode(HEALTHY_CODE)
                .setVersion(contractVersion == null ? "1.0.0" : contractVersion)
                .build());
        responseObserver.onCompleted();
    }
}
