package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;

/** DES-API-S20-001 §3.4: frontend bootstrap flags. */
public record DeploymentContextData(
    @JsonProperty(ResponseKey.Json.MODE) String mode,
    @JsonProperty(ResponseKey.Json.SINGLE_COMPANY) boolean singleCompany,
    @JsonProperty(ResponseKey.Json.REGISTRATION_ENABLED) boolean registrationEnabled,
    @JsonProperty(ResponseKey.Json.SHOW_TENANT_SWITCHER) boolean showTenantSwitcher,
    @JsonProperty(ResponseKey.Json.PLATFORM_PORTAL_ENABLED) boolean platformPortalEnabled,
    @JsonProperty(ResponseKey.Json.SUPPORT_MODE_ENABLED) boolean supportModeEnabled,
    @JsonProperty(ResponseKey.Json.FIRST_RUN_COMPLETED) boolean firstRunCompleted,
    @JsonProperty(ResponseKey.Json.COMPANY_NAME) String companyName,
    @JsonProperty(ResponseKey.Json.PRODUCT_NAME) String productName
) {
}
