package com.vn9melody.openerp.modules.eventhub.crossplugin;

/**
 * Raised by a target applier when a cross-plugin write cannot be applied.
 * {@code retryable} decides whether the consumer schedules a retry or moves
 * the event straight to the DLQ (for example invalid data is not retryable).
 */
public class CrossPluginWriteException extends Exception {

    private final String code;
    private final boolean retryable;

    public CrossPluginWriteException(String code, String message, boolean retryable) {
        super(message);
        this.code = code;
        this.retryable = retryable;
    }

    public CrossPluginWriteException(String code, String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.retryable = retryable;
    }

    public String code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }
}
