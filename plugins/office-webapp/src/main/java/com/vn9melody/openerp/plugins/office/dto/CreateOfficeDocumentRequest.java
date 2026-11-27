package com.vn9melody.openerp.plugins.office.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateOfficeDocumentRequest(
        @JsonProperty("title") String title,
        @JsonProperty("original_filename") String originalFilename,
        @JsonProperty("file_extension") String fileExtension,
        @JsonProperty("doc_type") String docType,
        @JsonProperty("mime_type") String mimeType,
        @JsonProperty("size_bytes") Long sizeBytes) {
}
