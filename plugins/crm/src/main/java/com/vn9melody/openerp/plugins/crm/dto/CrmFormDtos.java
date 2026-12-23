package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** CRM dynamic form schema / snapshot DTO records (DES-API §5.14, AC-22). */
public final class CrmFormDtos {
    private CrmFormDtos() {}

    public record FormSchemaDto(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.FORM_ID) UUID formId,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) Integer formVersion,
            @JsonProperty(CrmResponseKey.Json.SCHEMA_JSON) JsonNode schemaJson,
            @JsonProperty(CrmResponseKey.Json.SYSTEM_LOCKED_FIELDS) List<String> systemLockedFields,
            @JsonProperty(CrmResponseKey.Json.SCOPE_LEVEL) String scopeLevel) {}

    public record FormSnapshotDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.FORM_ID) UUID formId,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.SCHEMA_JSON) JsonNode schemaJson,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.SYSTEM_LOCKED_HASH) String systemLockedHash,
            @JsonProperty(CrmResponseKey.Json.CAPTURED_AT) Instant capturedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_BY) UUID createdBy) {}
}
