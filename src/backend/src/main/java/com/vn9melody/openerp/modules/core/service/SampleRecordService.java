package com.vn9melody.openerp.modules.core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.api.PagedData;
import com.vn9melody.openerp.core.audit.AuditRecorder;
import com.vn9melody.openerp.core.context.DataScopeEngine;
import com.vn9melody.openerp.core.context.DataScopePredicate;
import com.vn9melody.openerp.core.context.DataScopeTarget;
import com.vn9melody.openerp.core.context.ScopeProjectionService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.datasource.ReadQueryExecutor;
import com.vn9melody.openerp.core.enums.DataOperation;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.modules.core.dto.CreateSampleRecordRequest;
import com.vn9melody.openerp.modules.core.dto.SampleRecordExportResponse;
import com.vn9melody.openerp.modules.core.dto.SampleRecordResponse;
import com.vn9melody.openerp.modules.core.dto.UpdateSampleRecordRequest;
import com.vn9melody.openerp.modules.core.model.CoreSampleRecord;
import com.vn9melody.openerp.modules.core.repository.CoreSampleRecordRepository;
import com.vn9melody.openerp.modules.iam.model.UserProfile;
import com.vn9melody.openerp.modules.iam.model.UserTenant;
import com.vn9melody.openerp.modules.platform.service.TenantPluginAllowlistService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;

/**
 * Business service of the reference entity {@code core_sample_records}
 * (TASK-283/284). Every read goes through the Data Permission Engine Hibernate
 * filter; mutations go through {@code canMutate} explicit checks.
 */
@ApplicationScoped
public class SampleRecordService {

    public static final String RESOURCE = "CORE_SAMPLE_RECORD";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_ARCHIVED = "ARCHIVED";

    private static final int MAX_PAGE_SIZE = 100;

    @Inject
    CoreSampleRecordRepository repository;

    @Inject
    ReadQueryExecutor readQueryExecutor;

    @Inject
    DataScopePredicate dataScopePredicate;

    @Inject
    DataScopeEngine dataScopeEngine;

    @Inject
    ScopeProjectionService scopeProjectionService;

    @Inject
    Instance<AuditRecorder> auditRecorders;

    @Inject
    TenantPluginAllowlistService pluginAllowlistService;

    @Inject
    ObjectMapper objectMapper;

    @Transactional
    public SampleRecordResponse create(UserSecurityContext context, CreateSampleRecordRequest request) {
        // TASK-270 hook: the reference entity belongs to plugin "core"; every plugin entry
        // point must pass the tenant allowlist before touching tenant data.
        pluginAllowlistService.assertAllowed(context.tenantId(), TenantPluginAllowlistService.PLUGIN_CORE);
        String status = normalizeStatus(request.status);
        String title = requireTitle(request.title);
        BigDecimal amount = normalizeAmount(request.amount);

        DataScopeTarget target = dataScopeEngine.resolveCreateTarget(
            context, RESOURCE, request.branchId, request.departmentId);
        UUID branchId = target.branchId();
        UUID departmentId = target.departmentId();
        validateAssignee(context.tenantId(), request.assigneeId);

        CoreSampleRecord record = new CoreSampleRecord();
        record.tenantId = context.tenantId();
        record.branchId = branchId;
        record.departmentId = departmentId;
        record.createdBy = context.userId();
        record.assigneeId = request.assigneeId;
        record.title = title;
        record.amount = amount;
        record.status = status;
        record.createdAt = Instant.now();
        record.updatedAt = Instant.now();
        record.persist();

        recordAudit(context, record, "CORE_SAMPLE_RECORD_CREATE");
        return toResponse(record);
    }

    @Transactional
    public PagedData<SampleRecordResponse> list(UserSecurityContext context, int page, int size,
                                                String keyword, String status) {
        int safePage = Math.max(page, 0);
        int safeSize = size > 0 ? Math.min(size, MAX_PAGE_SIZE) : 20;

        // S21-078 (TASK-651): the high-volume business GET now goes through the
        // audited read path. ReadQueryExecutor asks ReadWriteRoutingService for a
        // fail-closed decision per query: REPLICA_OK -> real streaming replica,
        // PRIMARY_FALLBACK -> fresh primary, HARD_ERROR -> canonical error. The
        // tenant predicate is always the authenticated context tenant (never a
        // client value) and the data-scope predicate is compiled by the same
        // DataScopePredicate that drives the Panache @Filter path, so removing
        // Hibernate from this query does not widen data visibility.
        ScopeSql scope = scopeSql(context);
        if (scope == null) {
            return PagedData.of(List.of(), safePage, safeSize, 0);
        }

        StringBuilder where = new StringBuilder(" WHERE ").append(scope.sql());
        List<Object> countParams = new ArrayList<>(scope.params());
        String normalizedStatus = status != null && !status.isBlank()
            ? status.trim().toUpperCase() : null;
        if (normalizedStatus != null) {
            where.append(" AND status = ?");
            countParams.add(normalizedStatus);
        } else {
            where.append(" AND status <> ?");
            countParams.add(STATUS_ARCHIVED);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND lower(title) LIKE ?");
            countParams.add("%" + keyword.trim().toLowerCase() + "%");
        }

        ReadQueryExecutor.RowMapper<CoreSampleRecord> mapper = rs -> {
            CoreSampleRecord record = new CoreSampleRecord();
            record.id = rs.getObject("id", UUID.class);
            record.tenantId = rs.getObject("tenant_id", UUID.class);
            record.branchId = rs.getObject("branch_id", UUID.class);
            record.departmentId = rs.getObject("department_id", UUID.class);
            record.createdBy = rs.getObject("created_by", UUID.class);
            record.assigneeId = rs.getObject("assignee_id", UUID.class);
            record.title = rs.getString("title");
            record.amount = rs.getBigDecimal("amount");
            record.status = rs.getString("status");
            Timestamp createdAt = rs.getTimestamp("created_at");
            record.createdAt = createdAt == null ? null : createdAt.toInstant();
            Timestamp updatedAt = rs.getTimestamp("updated_at");
            record.updatedAt = updatedAt == null ? null : updatedAt.toInstant();
            return record;
        };

        List<Long> totals = readQueryExecutor.query(
            "SELECT count(*) FROM core_sample_records" + where,
            rs -> rs.getLong(1), countParams.toArray());
        long total = totals.isEmpty() ? 0 : totals.get(0);

        List<Object> rowParams = new ArrayList<>(countParams);
        rowParams.add((long) safeSize);
        rowParams.add((long) safePage * safeSize);
        List<CoreSampleRecord> records = readQueryExecutor.query(
            "SELECT id, tenant_id, branch_id, department_id, created_by, assignee_id, "
                + "title, amount, status, created_at, updated_at FROM core_sample_records"
                + where + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?",
            mapper, rowParams.toArray());

        return PagedData.of(toResponses(records), safePage, safeSize, total);
    }

    private record ScopeSql(String sql, List<Object> params) {
    }

    /** Compiles the resolved data scope to a bound SQL predicate (fail-closed: null = deny). */
    private ScopeSql scopeSql(UserSecurityContext context) {
        if (context == null || context.tenantId() == null) {
            return null;
        }
        DataScopePredicate.ScopeFilter filter = dataScopePredicate.filterFor(
            context, dataScopeEngine.resolveScope(context, RESOURCE, DataOperation.READ));
        List<Object> params = new ArrayList<>();
        params.add(context.tenantId());
        return switch (filter.filterName()) {
            case DataScopePredicate.FILTER_ALL -> new ScopeSql("tenant_id = ?", params);
            case DataScopePredicate.FILTER_BRANCH -> inScope("branch_id", "branchIds", filter, params);
            case DataScopePredicate.FILTER_DEPARTMENT -> inScope("department_id", "departmentIds", filter, params);
            case DataScopePredicate.FILTER_OWN -> {
                Object ownerId = filter.parameters().get("ownerId");
                if (!(ownerId instanceof UUID)) {
                    yield null;
                }
                params.add(ownerId);
                params.add(ownerId);
                yield new ScopeSql("tenant_id = ? AND (created_by = ? OR assignee_id = ?)", params);
            }
            case DataScopePredicate.FILTER_OWNER_IDS -> {
                if (!(filter.parameters().get("ownerIds") instanceof Collection<?> owners) || owners.isEmpty()) {
                    yield null;
                }
                params.addAll(owners);
                params.addAll(owners);
                String marks = placeholders(owners.size());
                yield new ScopeSql("tenant_id = ? AND (created_by IN (" + marks
                    + ") OR assignee_id IN (" + marks + "))", params);
            }
            default -> null;
        };
    }

    private ScopeSql inScope(String column, String parameter, DataScopePredicate.ScopeFilter filter,
                             List<Object> params) {
        if (!(filter.parameters().get(parameter) instanceof Collection<?> ids) || ids.isEmpty()) {
            return null;
        }
        params.addAll(ids);
        return new ScopeSql("tenant_id = ? AND " + column + " IN (" + placeholders(ids.size()) + ")", params);
    }

    private String placeholders(int count) {
        StringJoiner joiner = new StringJoiner(", ");
        for (int i = 0; i < count; i++) {
            joiner.add("?");
        }
        return joiner.toString();
    }

    @Transactional
    public SampleRecordResponse get(UserSecurityContext context, UUID id) {
        CoreSampleRecord record = findTenantRecord(context, id);
        dataScopeEngine.assertCanMutate(context, RESOURCE, DataOperation.READ, toTarget(record));
        return toResponse(record);
    }

    @Transactional
    public SampleRecordResponse update(UserSecurityContext context, UUID id, UpdateSampleRecordRequest request) {
        CoreSampleRecord record = findTenantRecord(context, id);
        dataScopeEngine.assertCanMutate(context, RESOURCE, DataOperation.UPDATE, toTarget(record));

        if (request.title != null) {
            record.title = requireTitle(request.title);
        }
        if (request.amount != null) {
            record.amount = normalizeAmount(request.amount);
        }
        if (request.status != null) {
            record.status = normalizeStatus(request.status);
        }
        if (request.branchId != null || request.departmentId != null) {
            UUID branchId = request.branchId != null ? request.branchId : record.branchId;
            UUID departmentId = request.departmentId != null ? request.departmentId : record.departmentId;
            DataScopeTarget requested = new DataScopeTarget(branchId, departmentId, context.userId(), context.userId());
            if (!dataScopeEngine.canMutate(context, RESOURCE, DataOperation.UPDATE, requested)) {
                throw dataScopeEngine.deniedDataScope(RESOURCE, DataOperation.UPDATE);
            }
            record.branchId = branchId;
            record.departmentId = departmentId;
        }
        if (request.assigneeId != null) {
            validateAssignee(context.tenantId(), request.assigneeId);
            record.assigneeId = request.assigneeId;
        }
        record.updatedAt = Instant.now();
        record.persist();

        recordAudit(context, record, "CORE_SAMPLE_RECORD_UPDATE");
        return toResponse(record);
    }

    /** Soft delete: the row is archived, never physically removed. */
    @Transactional
    public SampleRecordResponse delete(UserSecurityContext context, UUID id) {
        CoreSampleRecord record = findTenantRecord(context, id);
        dataScopeEngine.assertCanMutate(context, RESOURCE, DataOperation.DELETE, toTarget(record));
        record.status = STATUS_ARCHIVED;
        record.updatedAt = Instant.now();
        record.persist();

        recordAudit(context, record, "CORE_SAMPLE_RECORD_DELETE");
        return toResponse(record);
    }

    @Transactional
    public SampleRecordResponse share(UserSecurityContext context, UUID id, UUID assigneeId) {
        CoreSampleRecord record = findTenantRecord(context, id);
        dataScopeEngine.assertCanMutate(context, RESOURCE, DataOperation.SHARE, toTarget(record));
        validateAssignee(context.tenantId(), assigneeId);
        record.assigneeId = assigneeId;
        record.updatedAt = Instant.now();
        record.persist();

        recordAudit(context, record, "CORE_SAMPLE_RECORD_SHARE");
        return toResponse(record);
    }

    /** Exports the rows inside the EXPORT scope (TASK-284). */
    @Transactional
    public ExportPayload export(UserSecurityContext context, String format) {
        dataScopeEngine.assertExportAllowed(context, RESOURCE);
        boolean json = "json".equalsIgnoreCase(format != null ? format.trim() : "");

        dataScopeEngine.applyScopeFilter(context, RESOURCE, DataOperation.EXPORT);
        List<CoreSampleRecord> records;
        try {
            records = repository.list("tenantId = ?1 and status <> ?2 order by createdAt desc, id desc",
                context.tenantId(), STATUS_ARCHIVED);
        } finally {
            dataScopeEngine.clearFilters();
        }

        String content = json ? toJson(records) : toCsv(records);
        String contentType = json ? "application/json" : "text/csv";
        String extension = json ? "json" : "csv";
        String filename = "core-sample-records-" + context.tenantId() + "." + extension;
        String dataUrl = "data:" + contentType + ";base64,"
            + Base64.getEncoder().encodeToString(content.getBytes(StandardCharsets.UTF_8));

        recordAudit(context, null, "CORE_SAMPLE_RECORD_EXPORT");
        return new ExportPayload(content, contentType, filename,
            new SampleRecordExportResponse(dataUrl, dataUrl, extension.toUpperCase(), records.size()));
    }

    public record ExportPayload(String content, String contentType, String filename,
                                SampleRecordExportResponse metadata) {
    }

    private CoreSampleRecord findTenantRecord(UserSecurityContext context, UUID id) {
        if (id == null) {
            throw new ApiException(404, ErrorCode.NOT_FOUND, "Sample record not found");
        }
        CoreSampleRecord record = repository.find("id = ?1 and tenantId = ?2", id, context.tenantId()).firstResult();
        if (record == null) {
            throw new ApiException(404, ErrorCode.NOT_FOUND, "Sample record not found");
        }
        return record;
    }

    private DataScopeTarget toTarget(CoreSampleRecord record) {
        return new DataScopeTarget(record.branchId, record.departmentId, record.createdBy, record.assigneeId);
    }

    private void validateAssignee(UUID tenantId, UUID assigneeId) {
        if (assigneeId == null) {
            return;
        }
        // Organization data now lives in the org plugin; membership is visible to
        // Core only through the scope projection (Sprint 07 cutover).
        boolean member = UserTenant.findByUserAndTenant(assigneeId, tenantId) != null
            || scopeProjectionService.find(tenantId, assigneeId).isPresent();
        if (!member) {
            throw new ApiException(400, ErrorCode.VALIDATION_INVALID, "Assignee does not belong to the tenant",
                Map.of(ResponseKey.FIELD.getKey(), ResponseKey.ASSIGNEE_ID.getKey()),
                List.of(new ApiFieldError(ResponseKey.ASSIGNEE_ID.getKey(), ErrorCode.VALIDATION_INVALID, Map.of())));
        }
    }

    private String requireTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new ApiException(400, ErrorCode.VALIDATION_REQUIRED, "Title is required",
                Map.of(ResponseKey.FIELD.getKey(), ResponseKey.TITLE.getKey()),
                List.of(new ApiFieldError(ResponseKey.TITLE.getKey(), ErrorCode.VALIDATION_REQUIRED, Map.of())));
        }
        return title.trim();
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO;
        }
        if (amount.signum() < 0) {
            throw new ApiException(400, ErrorCode.VALIDATION_INVALID, "Amount must not be negative");
        }
        return amount;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return STATUS_ACTIVE;
        }
        String normalized = status.trim().toUpperCase();
        if (!STATUS_ACTIVE.equals(normalized) && !STATUS_ARCHIVED.equals(normalized)) {
            throw new ApiException(400, ErrorCode.VALIDATION_INVALID, "Invalid sample record status");
        }
        return normalized;
    }

    private List<SampleRecordResponse> toResponses(List<CoreSampleRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        Set<UUID> userIds = new HashSet<>();
        records.forEach(r -> {
            if (r.assigneeId != null) {
                userIds.add(r.assigneeId);
            }
            if (r.createdBy != null) {
                userIds.add(r.createdBy);
            }
        });

        // Branch/department master data lives in the org plugin; Core only stores
        // the scope UUIDs and resolves user display names.
        Map<UUID, String> userNames = names(userIds, id -> {
            UserProfile profile = UserProfile.findByUserId(id);
            return profile != null ? profile.fullName : null;
        });

        List<SampleRecordResponse> responses = new ArrayList<>(records.size());
        for (CoreSampleRecord record : records) {
            responses.add(SampleRecordResponse.from(record,
                null,
                null,
                record.assigneeId != null ? userNames.get(record.assigneeId) : null));
        }
        return responses;
    }

    private SampleRecordResponse toResponse(CoreSampleRecord record) {
        List<SampleRecordResponse> responses = toResponses(List.of(record));
        return responses.get(0);
    }

    private Map<UUID, String> names(Collection<UUID> ids, java.util.function.Function<UUID, String> resolver) {
        Map<UUID, String> result = new LinkedHashMap<>();
        for (UUID id : ids) {
            result.put(id, resolver.apply(id));
        }
        return result;
    }

    private String toCsv(List<CoreSampleRecord> records) {
        StringBuilder builder = new StringBuilder("id,title,amount,status,branch_id,department_id,created_by,assignee_id,created_at\n");
        for (CoreSampleRecord record : records) {
            builder.append(csv(record.id)).append(',')
                .append(csv(record.title)).append(',')
                .append(record.amount != null ? record.amount.toPlainString() : "0").append(',')
                .append(csv(record.status)).append(',')
                .append(csv(record.branchId)).append(',')
                .append(csv(record.departmentId)).append(',')
                .append(csv(record.createdBy)).append(',')
                .append(csv(record.assigneeId)).append(',')
                .append(csv(record.createdAt)).append('\n');
        }
        return builder.toString();
    }

    private String toJson(List<CoreSampleRecord> records) {
        List<Map<String, Object>> rows = new ArrayList<>(records.size());
        for (CoreSampleRecord record : records) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", record.id != null ? record.id.toString() : null);
            row.put("title", record.title);
            row.put("amount", record.amount != null ? record.amount : BigDecimal.ZERO);
            row.put("status", record.status);
            row.put("branch_id", record.branchId != null ? record.branchId.toString() : null);
            row.put("department_id", record.departmentId != null ? record.departmentId.toString() : null);
            row.put("created_by", record.createdBy != null ? record.createdBy.toString() : null);
            row.put("assignee_id", record.assigneeId != null ? record.assigneeId.toString() : null);
            row.put("created_at", record.createdAt != null ? record.createdAt.toString() : null);
            rows.add(row);
        }
        try {
            return objectMapper.writeValueAsString(rows);
        } catch (JsonProcessingException e) {
            throw new ApiException(500, ErrorCode.INTERNAL_SERVER_ERROR, "Unable to serialize export");
        }
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private void recordAudit(UserSecurityContext context, CoreSampleRecord record, String action) {
        Map<String, Object> details = new HashMap<>();
        if (record != null) {
            details.put(ResponseKey.ID.getKey(), record.id != null ? record.id.toString() : null);
            details.put(ResponseKey.TITLE.getKey(), record.title);
        }
        com.vn9melody.openerp.core.enums.AuditResult result = com.vn9melody.openerp.core.enums.AuditResult.SUCCESS;
        AuditRecorder.AuditEvent event = new AuditRecorder.AuditEvent(
            context != null ? context.tenantId() : null,
            context != null ? context.userId() : null,
            action, RESOURCE, record != null ? record.id : null,
            result, details, null);
        for (AuditRecorder recorder : auditRecorders) {
            recorder.record(event);
        }
    }
}
