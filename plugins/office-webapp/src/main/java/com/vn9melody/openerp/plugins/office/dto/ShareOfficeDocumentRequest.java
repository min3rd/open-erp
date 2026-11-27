package com.vn9melody.openerp.plugins.office.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record ShareOfficeDocumentRequest(
        @JsonProperty("subject_type") String subjectType,
        @JsonProperty("subject_id") UUID subjectId,
        @JsonProperty("permission") String permission) {
}
