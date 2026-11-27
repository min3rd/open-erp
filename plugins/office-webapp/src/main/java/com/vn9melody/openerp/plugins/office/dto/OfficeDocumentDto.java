package com.vn9melody.openerp.plugins.office.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record OfficeDocumentDto(
        @JsonProperty("id") UUID id,
        @JsonProperty("title") String title,
        @JsonProperty("original_filename") String originalFilename,
        @JsonProperty("file_extension") String fileExtension,
        @JsonProperty("doc_type") String docType,
        @JsonProperty("mime_type") String mimeType,
        @JsonProperty("size_bytes") long sizeBytes,
        @JsonProperty("checksum_sha256") String checksumSha256,
        @JsonProperty("current_version") int currentVersion,
        @JsonProperty("status") String status,
        @JsonProperty("created_by") UUID createdBy,
        @JsonProperty("updated_by") UUID updatedBy,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("deleted_at") Instant deletedAt) {

    public static OfficeDocumentDto from(Map<String, Object> row) {
        return new OfficeDocumentDto(
                uuid(row.get("id")),
                text(row.get("title")),
                text(row.get("original_filename")),
                text(row.get("file_extension")),
                text(row.get("doc_type")),
                text(row.get("mime_type")),
                number(row.get("size_bytes")),
                text(row.get("checksum_sha256")),
                (int) number(row.get("current_version")),
                text(row.get("status")),
                uuid(row.get("created_by")),
                uuid(row.get("updated_by")),
                instant(row.get("created_at")),
                instant(row.get("updated_at")),
                instant(row.get("deleted_at")));
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static UUID uuid(Object value) {
        return value == null ? null : UUID.fromString(String.valueOf(value));
    }

    private static Instant instant(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value);
        try {
            return Instant.parse(text);
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}
