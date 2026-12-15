package com.vn9melody.openerp.modules.eventhub.grpc;

import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteOpsReplayService.OpsReplayResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginOpsServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.ReplayAck;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.ReplayRequest;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * TASK-640: thin {@code @GrpcService} binding of {@code CrossPluginOpsService.Replay}
 * onto the ONE canonical {@code openerp.crossplugin.v1} artifact. The replay
 * business logic (platform-admin guard, no auto FAILED -> OK) stays in
 * {@link CrossPluginCommandGrpcAdapter}; only the typed message mapping lives here.
 */
@GrpcService
@Blocking
public class CrossPluginOpsGrpcService extends CrossPluginOpsServiceGrpc.CrossPluginOpsServiceImplBase {

    private static final Logger LOG = Logger.getLogger(CrossPluginOpsGrpcService.class);
    private static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    @Inject
    @io.quarkus.grpc.GrpcService
    CrossPluginCommandGrpcAdapter adapter;

    @Override
    public void replay(ReplayRequest request, StreamObserver<ReplayAck> responseObserver) {
        try {
            CrossPluginCommandGrpcAdapter.GrpcCaller caller = adapter.caller();
            OpsReplayResult result = adapter.replay(caller,
                    new CrossPluginCommandGrpcAdapter.ReplayCommand(
                            request.getEventId(), request.getReason(), request.getActorId()));
            boolean replayed = result.outcome() != null
                    && result.outcome().name().startsWith("REPLAYED");
            responseObserver.onNext(ReplayAck.newBuilder()
                    .setReplayed(replayed)
                    .setCode(result.outcome() == null ? "CROSS_PLUGIN_REPLAY_UNKNOWN" : result.outcome().name())
                    .setEventId(result.eventId() == null ? request.getEventId() : result.eventId().toString())
                    .build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            String code = e.getClass().getSimpleName();
            LOG.debugf("cross-plugin ops replay gRPC failure code=%s: %s", code, e.getMessage());
            Metadata trailers = new Metadata();
            trailers.put(ERROR_CODE, code);
            responseObserver.onError(Status.fromCode(Status.Code.INTERNAL)
                    .withDescription(code).asRuntimeException(trailers));
        }
    }
}
