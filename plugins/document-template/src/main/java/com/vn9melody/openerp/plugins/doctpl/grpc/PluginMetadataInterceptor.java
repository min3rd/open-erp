package com.vn9melody.openerp.plugins.doctpl.grpc;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.quarkus.grpc.GlobalInterceptor;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-646 / B1: captures the verified call metadata into the gRPC
 * {@link io.grpc.Context} so {@link DocumentVerifyGrpcService} can authorize the
 * hop without reading any value from the request body. The metadata is produced
 * by the platform mTLS/service-token layer, never trusted from the payload.
 */
@ApplicationScoped
@GlobalInterceptor
public class PluginMetadataInterceptor implements ServerInterceptor {

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
        return Contexts.interceptCall(
                Context.current().withValue(GrpcCallerMetadata.METADATA, headers), call, headers, next);
    }
}
