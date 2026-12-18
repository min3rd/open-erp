package com.vn9melody.openerp.tools.legacy;

/**
 * Typed failure for the legacy schema migrator. The {@code errorCode} is one of
 * the stable {@code LEGACY_MIGRATION_*} codes documented in
 * DES-DB-S22-001 §9.2.
 */
public class LegacySchemaMigrationException extends RuntimeException {

    private final String errorCode;

    public LegacySchemaMigrationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public LegacySchemaMigrationException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
