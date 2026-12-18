package com.vn9melody.openerp.core.module;

import com.fasterxml.jackson.annotation.JsonValue;

/** Supported client platforms for a module screen/contribution (lowercase in JSON). */
public enum ModulePlatform {

    DESKTOP("desktop"),
    MOBILE("mobile");

    private final String value;

    ModulePlatform(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    public static ModulePlatform fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ModulePlatform platform : values()) {
            if (platform.value.equalsIgnoreCase(value.trim())) {
                return platform;
            }
        }
        return null;
    }
}
