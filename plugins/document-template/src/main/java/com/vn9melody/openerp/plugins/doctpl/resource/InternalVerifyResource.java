package com.vn9melody.openerp.plugins.doctpl.resource;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyServiceGrpc;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Typed gRPC receiver of the Core -> document-template verification hop
 * (ADR-S21-004 1.4 §4.2.2 X8, §4.4; DES-API §20.1). The former service-to-service
 * JAX-RS entry is removed: business data no longer crosses plugin boundaries
 * over HTTP. Tenant identity is supplied by the authenticated gRPC metadata
 * interceptor, never by this request body or a client-declared header.
 *
 * <p>Hosting note: binding this service to the plugin runtime requires the
 * quarkus-grpc extension on the document-template module and the
 * {@code @GrpcService} stereotype. That POM change is outside this work order;
 * it is recorded as a handoff blocker. The typed implementation itself is
 * complete and is exercised by an in-process gRPC server in the backend tests.</p>
 */
@ApplicationScoped
public class InternalVerifyResource
        extends DocumentVerifyServiceGrpc.DocumentVerifyServiceImplBase {

    @Inject
    OutputService outputs;

    @Override
    public void verify(DocumentVerifyRequest request,
                       StreamObserver<DocumentVerifyResult> responseObserver) {
        try {
            DocumentTemplateDtos.QrVerifyResultDto result =
                    outputs.verify(request == null ? "" : request.getToken());
            responseObserver.onNext(DocumentVerifyResult.newBuilder()
                    .setValid(result.status() == QrVerifyStatus.VALID)
                    .setDocumentId(result.documentCode() == null ? "" : result.documentCode())
                    .setStatus(result.status() == null ? "" : result.status().name())
                    .setCode(DocumentTemplateErrorCode.QR_VERIFY_SUCCESS)
                    .setVerifiedAtEpochMs(result.verifiedAt() == null
                            ? 0L : result.verifiedAt().toInstant().toEpochMilli())
                    .build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("DOCTPL_VERIFY_FAILED")
                    .asRuntimeException());
        }
    }
}
