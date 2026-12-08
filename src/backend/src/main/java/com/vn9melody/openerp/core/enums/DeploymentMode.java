package com.vn9melody.openerp.core.enums;

/** Sprint 20 / ADR-S20-001: SaaS multi-tenant vs on-premise single-company. */
public enum DeploymentMode {
    SAAS,
    SINGLE_COMPANY;

    public static DeploymentMode fromConfig(String value) {
        if (value == null || value.isBlank()) {
            return SAAS;
        }
        return EnumParser.parse(DeploymentMode.class, value, SAAS);
    }
}
