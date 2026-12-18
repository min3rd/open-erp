package com.vn9melody.openerp.tools.legacy;

import java.util.List;

/**
 * JSON report emitted by {@link LegacySchemaMigrator} (DES-DB-S22-001 §9.1).
 *
 * <p>The report contains metadata, row counts and md5 checksums only — never
 * row values or PII. Serialization uses snake_case field names.</p>
 */
public record LegacySchemaMigrationReport(
        String runId,
        String mode,
        String status,
        String errorCode,
        String errorMessage,
        String startedAt,
        String finishedAt,
        List<TenantReport> tenants,
        List<String> warnings) {

    public record TenantReport(String tenantId, List<ModuleReport> modules) {}

    public record ModuleReport(String moduleKey, String sourceSchema, List<TableReport> tables) {}

    public record TableReport(
            String table,
            long sourceRows,
            long targetRowsExisting,
            long inserted,
            long skippedExisting,
            String sourceChecksum,
            String targetChecksum,
            long conflictDiffCount,
            long insertedEstimate,
            String status) {}
}
