package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** Body of {@code POST /api/v1/public/session/kiosk} (DES-API-S22-001 §7.3). */
public record PublicKioskSessionRequest(
        @JsonProperty(ResponseKey.Json.TENANT_SLUG) String tenantSlug,
        @JsonProperty(ResponseKey.Json.DEVICE_CODE) String deviceCode,
        @JsonProperty(ResponseKey.Json.DEVICE_TOKEN) String deviceToken) {
}
