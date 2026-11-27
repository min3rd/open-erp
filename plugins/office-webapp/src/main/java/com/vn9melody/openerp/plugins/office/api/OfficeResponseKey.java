package com.vn9melody.openerp.plugins.office.api;

public enum OfficeResponseKey {
    FIELD("field"),
    DOCUMENT_ID("document_id"),
    EXPECTED_VERSION("expected_version"),
    CURRENT_VERSION("current_version"),
    VERSION("version"),
    MAX_MB("max_mb"),
    ACTUAL_MB("actual_mb"),
    EXTENSION("extension"),
    MAX_LENGTH("max_length");

    private final String key;

    OfficeResponseKey(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
