package com.vn9melody.openerp.plugins.inappnotification.grpc;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.quarkus.grpc.GlobalInterceptor;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-646 / B2: captures the verified call metadata into the gRPC
 * {@link io.grpc.Context} so {@link NotificationCommandGrpcService} can authorize
 * the onboarding command without reading identity from the proto body.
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
