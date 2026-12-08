package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** DES-API-S20-001 §3.2. */
public record FirstRunResponse(
    @JsonProperty(ResponseKey.Json.TENANT_ID) String tenantId,
    @JsonProperty(ResponseKey.Json.TENANT_SLUG) String tenantSlug,
    @JsonProperty(ResponseKey.Json.ADMIN_USER_ID) String adminUserId,
    @JsonProperty(ResponseKey.Json.ADMIN_EMAIL) String adminEmail,
    @JsonProperty(ResponseKey.Json.STATE) String state,
    @JsonProperty(ResponseKey.Json.PLUGINS_PENDING) boolean pluginsPending,
    @JsonProperty(ResponseKey.Json.ALREADY_COMPLETED) boolean alreadyCompleted,
    @JsonProperty(ResponseKey.Json.NEXT_ACTION) String nextAction
) {
}
