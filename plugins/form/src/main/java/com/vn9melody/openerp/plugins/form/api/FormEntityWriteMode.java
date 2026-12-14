package com.vn9melody.openerp.plugins.form.api;

/**
 * TASK-621 / DES-ARCH-S21-001 0.9 section 16.7: the form plugin can run the
 * async Core command plane (OUTBOX, default) or the legacy synchronous proxy
 * (PROXY, rollback only while {@code entity-write-proxy-retired=false}).
 */
public enum FormEntityWriteMode {

    OUTBOX,
    PROXY;

    /**
     * Unknown values fail safe to OUTBOX so a typo never silently re-enables
     * writes through the retired proxy path.
     */
    public static FormEntityWriteMode from(String raw) {
        if (raw != null && "PROXY".equalsIgnoreCase(raw.trim())) {
            return PROXY;
        }
        return OUTBOX;
    }

    public boolean outbox() {
        return this == OUTBOX;
    }
}
