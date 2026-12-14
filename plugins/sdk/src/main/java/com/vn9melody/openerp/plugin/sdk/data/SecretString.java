package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Objects;

/**
 * One-time secret wrapper for a connection descriptor (DES-API-S21-001
 * sections 4.2 and 14.2). Jackson serializes the raw value only when the
 * descriptor is delivered to the plugin; every log/trace/string
 * representation is redacted.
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
        return other instanceof SecretString secret && value.equals(secret.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
