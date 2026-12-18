package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** Body of {@code POST /api/v1/public/session/form} (DES-API-S22-001 §7.2). */
public record PublicFormSessionRequest(
        @JsonProperty(ResponseKey.Json.TENANT_SLUG) String tenantSlug,
        @JsonProperty(ResponseKey.Json.FORM_SLUG) String formSlug) {
}
