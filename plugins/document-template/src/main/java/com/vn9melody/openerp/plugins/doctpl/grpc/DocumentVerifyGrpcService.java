package com.vn9melody.openerp.plugins.doctpl.grpc;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-646 / B1 — production receiver for the canonical
 * {@code DocumentVerifyService.Verify} RPC (ADR-S21-004 1.4 §4.2.2 X8, §4.4;
 * DES-API §20.1). The former service-to-service JAX-RS entry is gone: no REST
 * data hop, no in-process-only test server. This bean is hosted by the Quarkus
 * gRPC server via {@code @GrpcService} and delegates the typed business logic to
 * the existing {@link OutputService}; it never re-implements verification.
 *
 * <p>The tenant identity is taken from the gRPC metadata validated by
 * {@link GrpcCallerMetadata} (mTLS/service token minted by Core), bound both to
 * the request-scoped {@link TenantContext} used by the typed statement catalogue
 * and to the SPI bridge used by the Panache/connection layer. Nothing is read
 * from the request body as an identity claim.</p>
 */
@GrpcService
@Blocking
@ActivateRequestContext
public class DocumentVerifyGrpcService
        extends DocumentVerifyServiceGrpc.DocumentVerifyServiceImplBase {

    private static final Logger LOG = Logger.getLogger(DocumentVerifyGrpcService.class);
    private static final String VERIFY_FAILED = "DOCTPL_VERIFY_FAILED";
    private static final Set<String> ALLOWED_CALLERS = Set.of("core", "document-template");

    @Inject
    OutputService outputs;

    @Inject
    TenantContext tenantContext;

    /**
     * B4 / HANDOFF-S21-076: mandatory shared service token. Empty (unset) means
     * fail-closed — there is no transport-only trust bypass. Config is
     * env-driven in application.properties; no literal secret is stored here.
     */
    @ConfigProperty(name = "openerp.crossplugin.doctpl.grpc.service-token")
    java.util.Optional<String> expectedServiceToken;

    @Override
    public void verify(DocumentVerifyRequest request,
                       StreamObserver<DocumentVerifyResult> responseObserver) {
        try {
            GrpcCallerMetadata.Caller caller = GrpcCallerMetadata.read(expectedServiceToken.orElse(""));
            GrpcCallerMetadata.requirePluginKey(caller, ALLOWED_CALLERS.toArray(String[]::new));
            bindTenant(caller.tenantId(), caller.serviceToken());

            String token = request == null ? "" : request.getToken();
            DocumentTemplateDtos.QrVerifyResultDto result = TenantContextBridge.withTenant(
                    caller.tenantId(), () -> outputs.verify(token));
            // B3: restore the four fields the public verify JSON contract used
            // before the Core hop became gRPC, all typed and code-based.
            responseObserver.onNext(DocumentVerifyResult.newBuilder()
                    .setValid(result.status() == QrVerifyStatus.VALID)
                    .setDocumentId(result.documentCode() == null ? "" : result.documentCode())
                    .setStatus(result.status() == null ? "" : result.status().name())
                    .setCode(DocumentTemplateErrorCode.QR_VERIFY_SUCCESS)
                    .setVerifiedAtEpochMs(epochMs(result.verifiedAt()))
                    .setSourceStatus(result.sourceStatus() == null ? "" : result.sourceStatus())
                    .setIssuedAtEpochMs(epochMs(result.issuedAt()))
                    .addAllMaskedFields(VerifyResponseMapper.maskedFields(result.maskedFields()))
                    .addAllWarnings(VerifyResponseMapper.warnings(result.warnings()))
                    .build());
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            responseObserver.onError(e);
        } catch (ApiException e) {
            Status.Code code = switch (e.getStatusCode()) {
                case 401 -> Status.Code.UNAUTHENTICATED;
                case 403 -> Status.Code.PERMISSION_DENIED;
                case 404 -> Status.Code.NOT_FOUND;
                case 400, 422 -> Status.Code.INVALID_ARGUMENT;
                case 503 -> Status.Code.UNAVAILABLE;
                default -> Status.Code.INTERNAL;
            };
            responseObserver.onError(GrpcCallerMetadata.status(code, e.getCode()));
        } catch (RuntimeException e) {
            LOG.debugf("document-template verify gRPC failure: %s", e.getMessage());
            responseObserver.onError(GrpcCallerMetadata.status(Status.Code.INTERNAL, VERIFY_FAILED));
        }
    }

    private static long epochMs(java.time.OffsetDateTime value) {
        return value == null ? 0L : value.toInstant().toEpochMilli();
    }

    /**
     * The SDK {@code TenantContext.set} methods are package-private; the Arc
     * client proxy for this request-scoped bean is generated in that package and
     * delegates them. Binding reflectively keeps the single SDK context class as
     * the source of truth (no duplicate context type in this plugin).
     */
    private void bindTenant(UUID tenantId, String serviceToken) {
        try {
            Method set = TenantContext.class.getDeclaredMethod("set", UUID.class, UUID.class,
                    Set.class, Set.class, Set.class, boolean.class);
            set.setAccessible(true);
            set.invoke(tenantContext, tenantId, null, Set.of(), Set.of(), Set.of(), false);
            if (serviceToken != null && !serviceToken.isBlank()) {
                Method setToken = TenantContext.class.getDeclaredMethod("setServiceToken", String.class);
                setToken.setAccessible(true);
                setToken.invoke(tenantContext, serviceToken);
            }
        } catch (ReflectiveOperationException e) {
            throw GrpcCallerMetadata.status(Status.Code.INTERNAL, "PLUGIN_GRPC_CONTEXT_BIND_FAILED");
        }
    }
}
