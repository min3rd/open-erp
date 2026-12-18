package com.vn9melody.openerp.plugins.doctpl.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.port.DocumentVerifyPort;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;

/**
 * In-process implementation of {@link DocumentVerifyPort} (Sprint 22 / W3).
 * Replaces the former {@code DocumentVerifyService.Verify} gRPC receiver:
 * Core's public verification edge calls {@link OutputService#verify(String)}
 * directly in the same JVM and tenant transaction. HMAC, revocation and stale
 * checks stay in the document-template module.
 */
@ApplicationScoped
public class DocumentVerifyPortImpl implements DocumentVerifyPort {

    @Inject
    OutputService outputs;

    @Override
    public DocumentVerifyResult verify(String token) {
        DocumentTemplateDtos.QrVerifyResultDto result = outputs.verify(token == null ? "" : token);
        List<String> maskedFields = new ArrayList<>();
        JsonNode masked = result.maskedFields();
        if (masked != null && masked.isObject()) {
            masked.fields().forEachRemaining(entry -> maskedFields.add(
                    entry.getKey() + "=" + (entry.getValue() == null ? "" : entry.getValue().asText())));
        }
        return new DocumentVerifyResult(
                result.status() == QrVerifyStatus.VALID,
                DocumentTemplateErrorCode.QR_VERIFY_SUCCESS,
                result.documentCode(),
                result.status() == null ? null : result.status().name(),
                result.sourceStatus(),
                result.verifiedAt() == null ? null : result.verifiedAt().toInstant(),
                result.issuedAt() == null ? null : result.issuedAt().toInstant(),
                List.copyOf(maskedFields),
                result.warnings() == null ? List.of() : List.copyOf(result.warnings()));
    }
}
