package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/**
 * Body of {@code PUT /api/v1/tenant/modules/{moduleKey}} and the platform
 * variant (DES-API-S22-001 §5.2). {@code status} stays a String so the
 * resource can emit the canonical {@code VALIDATION_INVALID_ENUM} field error.
 */
public record UpdateModuleStatusRequest(
        @JsonProperty(ResponseKey.Json.STATUS) String status,
        @JsonProperty(ResponseKey.Json.EXPECTED_VERSION) Integer expectedVersion) {
}
