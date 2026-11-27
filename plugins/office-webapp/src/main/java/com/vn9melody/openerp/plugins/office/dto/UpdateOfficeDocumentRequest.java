package com.vn9melody.openerp.plugins.office.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UpdateOfficeDocumentRequest(
        @JsonProperty("title") String title,
        @JsonProperty("status") String status) {
}
