package com.vn9melody.openerp.gateway.grpc;

import com.google.protobuf.ListValue;
import com.google.protobuf.NullValue;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;
import com.vn9melody.openerp.gateway.data.GatewayDataExecutor;
import com.vn9melody.openerp.gateway.data.PluginDataException;
import com.vn9melody.openerp.gateway.identity.PluginDataMetadataInterceptor;
import com.vn9melody.openerp.gateway.identity.PluginServiceIdentity;
import com.vn9melody.openerp.gateway.identity.PluginServiceIdentityResolver;
import com.vn9melody.openerp.plugin.data.v1.ExecuteBatchRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteBatchResponse;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.plugin.data.v1.PingRequest;
import com.vn9melody.openerp.plugin.data.v1.PingResponse;
import com.vn9melody.openerp.plugin.data.v1.PluginDataServiceGrpc;
import com.vn9melody.openerp.plugin.data.v1.Row;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.opentelemetry.api.trace.Span;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.jboss.logging.Logger;

/**
 * Stateless implementation of the plugin data contract (Sprint 19 / FEAT-57).
 * Identity, tenant, manifest and schema resolution all happen here; the Core
 * gRPC endpoint can proxy here unchanged or fall back to its local executor.
 */
@GrpcService
@Blocking
public class PluginDataGatewayGrpcService extends PluginDataServiceGrpc.PluginDataServiceImplBase {

    private static final Logger LOG = Logger.getLogger(PluginDataGatewayGrpcService.class);

    private static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    @Inject
    PluginServiceIdentityResolver identityResolver;

    @Inject
    GatewayDataExecutor executor;

    @Override
    public void ping(PingRequest request, StreamObserver<PingResponse> responseObserver) {
        responseObserver.onNext(PingResponse.newBuilder()
                .setService("openerp-plugin-data")
                .setVersion("1.0.0")
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void execute(ExecuteRequest request, StreamObserver<ExecuteResponse> responseObserver) {
        try {
            PluginServiceIdentity identity = identity();
            GatewayDataExecutor.Result result = executor.execute(identity, request.getQueryId(),
                    request.getRequestId(), request.getParamsMap(), request.getIdempotencyKey());
            responseObserver.onNext(response(request.getRequestId(), result));
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            fail(e, responseObserver);
        }
    }

    @Override
    public void executeBatch(ExecuteBatchRequest request,
                             StreamObserver<ExecuteBatchResponse> responseObserver) {
        try {
            PluginServiceIdentity identity = identity();
            List<GatewayDataExecutor.BatchStatement> statements = request.getStatementsList().stream()
                    .map(statement -> new GatewayDataExecutor.BatchStatement(statement.getQueryId(),
                            statement.getRequestId(), statement.getParamsMap()))
                    .toList();
            List<GatewayDataExecutor.Result> results = executor.executeBatch(identity, statements,
                    request.getIdempotencyKey());
            ExecuteBatchResponse.Builder response = ExecuteBatchResponse.newBuilder()
                    .setSuccess(true)
                    .setCode("PLUGIN_DATA_SUCCESS")
                    .setRequestId(requestId(request.getStatementsList()));
            for (int index = 0; index < results.size(); index++) {
                String statementRequestId = request.getStatements(index).getRequestId();
                response.addStatements(response(statementRequestId, results.get(index)));
            }
            responseObserver.onNext(response.build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            fail(e, responseObserver);
        }
    }

    private PluginServiceIdentity identity() {
        Metadata metadata = PluginDataMetadataInterceptor.METADATA.get();
        PluginServiceIdentity identity = identityResolver.resolve(
                metadata != null ? metadata : new Metadata());
        Span span = Span.current();
        if (span.getSpanContext().isValid()) {
            span.setAttribute("tenant_id", identity.tenantId().toString());
            span.setAttribute("plugin_key", identity.pluginKey());
        }
        return identity;
    }

    private ExecuteResponse response(String requestId, GatewayDataExecutor.Result result) {
        ExecuteResponse.Builder response = ExecuteResponse.newBuilder()
                .setSuccess(true)
                .setCode("PLUGIN_DATA_SUCCESS")
                .setRequestId(requestId == null ? "" : requestId)
                .setAffectedRows(result.affectedRows())
                .setTotalRows(result.totalRows());
        for (Map<String, Object> row : result.rows()) {
            Row.Builder builder = Row.newBuilder();
            row.forEach((key, value) -> builder.putValues(key, value(value)));
            response.addRows(builder.build());
        }
        return response.build();
    }

    private String requestId(List<ExecuteRequest> statements) {
        return statements.isEmpty() ? "" : statements.get(0).getRequestId();
    }

    private Value value(Object raw) {
        if (raw == null) {
            return Value.newBuilder().setNullValue(NullValue.NULL_VALUE).build();
        }
        if (raw instanceof Boolean bool) {
            return Value.newBuilder().setBoolValue(bool).build();
        }
        if (raw instanceof Short || raw instanceof Integer || raw instanceof Long) {
            long value = ((Number) raw).longValue();
            if (Math.abs(value) <= 9_007_199_254_740_991L) {
                return Value.newBuilder().setNumberValue(value).build();
            }
            return Value.newBuilder().setStringValue(String.valueOf(value)).build();
        }
        if (raw instanceof Double || raw instanceof Float) {
            return Value.newBuilder().setNumberValue(((Number) raw).doubleValue()).build();
        }
        if (raw instanceof BigDecimal decimal) {
            return Value.newBuilder().setStringValue(decimal.toPlainString()).build();
        }
        if (raw instanceof List<?> list) {
            ListValue.Builder values = ListValue.newBuilder();
            list.forEach(item -> values.addValues(value(item)));
            return Value.newBuilder().setListValue(values).build();
        }
        if (raw instanceof Map<?, ?> map) {
            Struct.Builder struct = Struct.newBuilder();
            map.forEach((key, item) -> struct.putFields(String.valueOf(key), value(item)));
            return Value.newBuilder().setStructValue(struct).build();
        }
        return Value.newBuilder().setStringValue(String.valueOf(raw)).build();
    }

    private void fail(RuntimeException error, StreamObserver<?> observer) {
        PluginDataException exception = error instanceof PluginDataException plugin
                ? plugin
                : new PluginDataException(PluginDataException.Code.EXECUTION_FAILED,
                        "PLUGIN_DATA_EXECUTION_FAILED", error);
        if (!(error instanceof PluginDataException)) {
            LOG.error("Unexpected gateway plugin-data failure", error);
        }
        String code = exception.getMessage() != null ? exception.getMessage() : "PLUGIN_DATA_FAILED";
        int separator = code.indexOf(':');
        if (separator > 0) {
            code = code.substring(0, separator);
        }
        LOG.debugf("gateway plugin-data gRPC failure code=%s trace_id=%s: %s",
                code, Span.current().getSpanContext().getTraceId(), exception.getMessage());
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, code);
        observer.onError(Status.fromCode(exception.status())
                .withDescription(code)
                .asRuntimeException(trailers));
    }
}
