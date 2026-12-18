package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.util.List;

/**
 * In-process port implemented by the {@code document-template} module and
 * consumed by Core's public verification endpoint (Sprint 22 / ADR-S22-002
 * §2.5.1). The port lives in the shared SDK jar because module source roots
 * compile independently of the Core backend artifact.
 */
public interface DocumentVerifyPort {

    DocumentVerifyResult verify(String token);

    record DocumentVerifyResult(
            boolean valid,
            String code,
            String documentCode,
            String status,
            String sourceStatus,
            Instant verifiedAt,
            Instant issuedAt,
            List<String> maskedFields,
            List<String> warnings) {
    }
}
