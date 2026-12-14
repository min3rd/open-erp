package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Objects;

/**
 * One-time secret wrapper (password, upload credential, decryption key,
 * proof token). Jackson serializes the raw value because the connection
 * descriptor must deliver it once to the plugin; every log/trace/string
 * representation is redacted (DES-API-S21-001 sections 4.2, 10.1 and 14.2).
 */
public final class SecretString {

    public static final String REDACTED = "SecretString[REDACTED]";

    private final String value;

    private SecretString(String value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public static SecretString of(String value) {
        return new SecretString(value);
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SecretString fromJson(String value) {
        return of(value);
    }

    @JsonValue
    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return REDACTED;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SecretString secret)) {
            return false;
        }
        return value.equals(secret.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
