package com.vn9melody.openerp.modules.eventhub.crossplugin;

/**
 * Outcome of dispatching one cross-plugin write request to a SaaS target
 * plugin (DES-ARCH 0.9 §16.4). The dispatcher never writes target data: it
 * only relays the Core-minted command and classifies the HTTP result for the
 * settlement path.
 */
public record CrossPluginWriteDispatchResult(Kind kind, String aggregateId, String errorCode) {

    public enum Kind {
        /** Target returned 2xx (or an idempotent duplicate) with an aggregate id. */
        APPLIED,
        /** Target rejected the record with a business error; do not retry. */
        FAILED,
        /** Target/endpoint is unavailable; terminal failure with DLQ. */
        UNAVAILABLE,
        /** Target was temporarily unavailable (5xx/timeout/429); retry with backoff. */
        RETRYABLE
    }

    public static CrossPluginWriteDispatchResult applied(String aggregateId) {
        return new CrossPluginWriteDispatchResult(Kind.APPLIED, aggregateId, null);
    }

    public static CrossPluginWriteDispatchResult failed(String errorCode) {
        return new CrossPluginWriteDispatchResult(Kind.FAILED, null, errorCode);
    }

    public static CrossPluginWriteDispatchResult unavailable(String errorCode) {
        return new CrossPluginWriteDispatchResult(Kind.UNAVAILABLE, null, errorCode);
    }

    public static CrossPluginWriteDispatchResult retryable(String errorCode) {
        return new CrossPluginWriteDispatchResult(Kind.RETRYABLE, null, errorCode);
    }
}
