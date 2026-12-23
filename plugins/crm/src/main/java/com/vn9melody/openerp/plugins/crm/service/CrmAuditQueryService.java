package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.ApprovalHistoryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.AuditBundleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.ExportAuditRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.FieldDiffDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.LineageEdgeDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.LineageGraphDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.LineageNodeDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccountAddress;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmApprovalHistory;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmCsatResponse;
import com.vn9melody.openerp.plugins.crm.entity.CrmDocumentLink;
import com.vn9melody.openerp.plugins.crm.entity.CrmEmailLog;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmLineageEdge;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentMilestone;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentReceipt;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationVersion;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturn;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTask;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.DataScope;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountAddressRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmApprovalHistoryRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmCsatResponseRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmDocumentLinkRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmEmailLogRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLineageEdgeRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentMilestoneRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentReceiptRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationVersionRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmTaskRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Group O — Audit 4-layer queries, lineage graph, entity audit bundle and CSV
 * export (DES-API §5.15; AC-24, AC-32). Read-only; export is capped and fails
 * loudly when the row limit is exceeded (no silent truncation).
 */
@ApplicationScoped
public class CrmAuditQueryService {

    private static final Logger LOG = Logger.getLogger(CrmAuditQueryService.class);
    private static final String EXPORT_KEY_PREFIX = "crm:audit:export:";
    private static final long EXPORT_TTL_SECONDS = 900L;
    private static final int MAX_LINEAGE_NODES = 500;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmAuditService audit;
    @Inject RedisDataSource redis;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmApprovalHistoryRepository approvals;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLineageEdgeRepository lineageEdges;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationRepository quotations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationVersionRepository quotationVersions;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesReturnRepository salesReturns;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountAddressRepository addresses;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmCsatResponseRepository csatResponses;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmDocumentLinkRepository documentLinks;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmEmailLogRepository emailLogs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentMilestoneRepository milestones;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentReceiptRepository receipts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTaskRepository tasks;

    @ConfigProperty(name = "crm.export.max-rows", defaultValue = "20000")
    int exportMaxRows;

    public record ApprovalFilter(String entityType, UUID entityId, String decision,
                                 UUID changedBy, LocalDate dateFrom, LocalDate dateTo, String q,
                                 int page, Integer size, String sort, String direction) {}

    public record FieldDiffFilter(String entityType, UUID entityId, String fieldName,
                                  UUID changedBy, LocalDate dateFrom, LocalDate dateTo, String q,
                                  int page, Integer size, String sort, String direction) {}

    public record ExportDownload(String filename, String content) {}

    public PageResult<ApprovalHistoryDto> approvalHistory(UUID tenantId, ApprovalFilter filter) {
        ApprovalFilter f = filter == null ? new ApprovalFilter(null, null, null, null, null, null,
            null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "decided_at",
            List.of("decided_at", "created_at"));
        String direction = CrmSupport.direction(f.direction(), "desc");
        ApprovalDecision decision = CrmSupport.parseEnum(ApprovalDecision.class, f.decision(),
            "decision", null);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            ScopeGate gate = new ScopeGate(tenantId);
            String needle = f.q() == null || f.q().isBlank() ? null
                : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmApprovalHistory> rows = new ArrayList<>();
            for (CrmApprovalHistory row : approvals.find("tenantId = ?1", tenantId).list()) {
                if (f.entityType() != null && !f.entityType().isBlank()
                    && !row.entityType.equalsIgnoreCase(f.entityType().trim())) continue;
                if (f.entityId() != null && !f.entityId().equals(row.entityId)) continue;
                if (decision != null && row.decision != decision) continue;
                if (f.changedBy() != null && !f.changedBy().equals(row.actorId)) continue;
                if (!inDateRange(row.decidedAt, f.dateFrom(), f.dateTo())) continue;
                if (needle != null && (row.comment == null
                    || !row.comment.toLowerCase(Locale.ROOT).contains(needle))) continue;
                if (!gate.visible(row.entityType, row.entityId)) continue;
                rows.add(row);
            }
            Comparator<CrmApprovalHistory> cmp = "created_at".equals(sort)
                ? Comparator.comparing((CrmApprovalHistory r) -> r.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing((CrmApprovalHistory r) -> r.decidedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<ApprovalHistoryDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmAuditQueryService::toApprovalDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public PageResult<FieldDiffDto> fieldDiffs(UUID tenantId, FieldDiffFilter filter) {
        FieldDiffFilter f = filter == null ? new FieldDiffFilter(null, null, null, null, null,
            null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "changed_at", List.of("changed_at"));
        String direction = CrmSupport.direction(f.direction(), "desc");
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            ScopeGate gate = new ScopeGate(tenantId);
            String needle = f.q() == null || f.q().isBlank() ? null
                : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmFieldDiff> rows = new ArrayList<>();
            for (CrmFieldDiff row : fieldDiffs.find("tenantId = ?1", tenantId).list()) {
                if (f.entityType() != null && !f.entityType().isBlank()
                    && !row.entityType.equalsIgnoreCase(f.entityType().trim())) continue;
                if (f.entityId() != null && !f.entityId().equals(row.entityId)) continue;
                if (f.fieldName() != null && !f.fieldName().isBlank()
                    && !row.fieldName.equalsIgnoreCase(f.fieldName().trim())) continue;
                if (f.changedBy() != null && !f.changedBy().equals(row.changedBy)) continue;
                if (!inDateRange(row.changedAt, f.dateFrom(), f.dateTo())) continue;
                if (needle != null && (row.fieldName == null
                    || !row.fieldName.toLowerCase(Locale.ROOT).contains(needle))
                    && (row.reason == null
                        || !row.reason.toLowerCase(Locale.ROOT).contains(needle))) continue;
                if (!gate.visible(row.entityType, row.entityId)) continue;
                rows.add(row);
            }
            Comparator<CrmFieldDiff> cmp = Comparator.comparing((CrmFieldDiff r) -> r.changedAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<FieldDiffDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmAuditQueryService::toDiffDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public LineageGraphDto lineage(UUID tenantId, String entityType, UUID entityId) {
        if (entityType == null || entityType.isBlank() || entityId == null) {
            throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
        }
        String type = entityType.trim().toUpperCase(Locale.ROOT);
        return tx.run(tenantId, () -> {
            ScopeGate gate = new ScopeGate(tenantId);
            if (!gate.visible(type, entityId)) {
                throw notFoundEntity(type, entityId);
            }
            return buildLineage(tenantId, type, entityId, gate);
        });
    }

    public AuditBundleDto entityBundle(UUID tenantId, String entityTypeRaw, UUID entityId) {
        if (entityTypeRaw == null || entityTypeRaw.isBlank() || entityId == null) {
            throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
        }
        String entityType = entityTypeRaw.trim().toUpperCase(Locale.ROOT);
        return tx.run(tenantId, () -> {
            ScopeGate gate = new ScopeGate(tenantId);
            if (!gate.visible(entityType, entityId)) {
                throw notFoundEntity(entityType, entityId);
            }
            List<ApprovalHistoryDto> approvalList = approvals.find(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3 "
                        + "order by decidedAt desc, createdAt desc", tenantId, entityType, entityId)
                .list().stream().map(CrmAuditQueryService::toApprovalDto).toList();
            List<FieldDiffDto> diffList = fieldDiffs.find(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3 "
                        + "order by changedAt desc", tenantId, entityType, entityId)
                .list().stream().map(CrmAuditQueryService::toDiffDto).toList();
            LineageGraphDto graph = buildLineage(tenantId, entityType, entityId, gate);
            List<ReceivableLedgerEntryDto> ledgerRefs = ledgerRefs(tenantId, entityType, entityId);
            return new AuditBundleDto(entityType, entityId, approvalList, diffList, graph,
                ledgerRefs);
        });
    }

    public ExportResultDto export(UUID tenantId, UUID actorId, ExportAuditRequest req) {
        ExportAuditRequest r = req == null
            ? new ExportAuditRequest(null, null, null, null, null) : req;
        String format = r.format() == null || r.format().isBlank() ? "CSV"
            : r.format().trim().toUpperCase(Locale.ROOT);
        if (!"CSV".equals(format)) {
            throw CrmSupport.invalidEnum("format", List.of("CSV"));
        }
        CrmSupport.validateDateRange(r.dateFrom(), r.dateTo(), "date");
        String entityType = r.entityType() == null || r.entityType().isBlank() ? null
            : r.entityType().trim().toUpperCase(Locale.ROOT);
        return tx.run(tenantId, () -> {
            ScopeGate gate = new ScopeGate(tenantId);
            List<String> csvRows = new ArrayList<>();
            csvRows.add("layer,entity_type,entity_id,field_or_step,old_value,new_value,decision_or_reason,actor,timestamp");
            for (CrmApprovalHistory row : approvals.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equalsIgnoreCase(row.entityType)) continue;
                if (r.entityId() != null && !r.entityId().equals(row.entityId)) continue;
                if (!inDateRange(row.decidedAt, r.dateFrom(), r.dateTo())) continue;
                if (!gate.visible(row.entityType, row.entityId)) continue;
                csvRows.add(csvRow("APPROVAL", row.entityType, row.entityId,
                    row.stepNo == null ? "" : String.valueOf(row.stepNo), "",
                    row.decision == null ? "" : row.decision.name(),
                    row.comment == null ? "" : row.comment,
                    row.actorId == null ? "" : row.actorId.toString(), row.decidedAt));
            }
            for (CrmFieldDiff row : fieldDiffs.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equalsIgnoreCase(row.entityType)) continue;
                if (r.entityId() != null && !r.entityId().equals(row.entityId)) continue;
                if (!inDateRange(row.changedAt, r.dateFrom(), r.dateTo())) continue;
                if (!gate.visible(row.entityType, row.entityId)) continue;
                csvRows.add(csvRow("FIELD_DIFF", row.entityType, row.entityId, row.fieldName,
                    jsonValue(row.oldValue), jsonValue(row.newValue),
                    row.reason == null ? "" : row.reason,
                    row.changedBy == null ? "" : row.changedBy.toString(), row.changedAt));
            }
            for (CrmLineageEdge edge : lineageEdges.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equalsIgnoreCase(edge.fromType)
                    && !entityType.equalsIgnoreCase(edge.toType)) continue;
                if (r.entityId() != null && !r.entityId().equals(edge.fromId)
                    && !r.entityId().equals(edge.toId)) continue;
                if (!inDateRange(edge.createdAt, r.dateFrom(), r.dateTo())) continue;
                if (!gate.visible(edge.fromType, edge.fromId)
                    || !gate.visible(edge.toType, edge.toId)) continue;
                csvRows.add(csvRow("LINEAGE", edge.fromType, edge.fromId,
                    edge.fromType + "->" + edge.toType, "", "",
                    edge.relation == null ? "" : edge.relation.name(),
                    edge.createdBy == null ? "" : edge.createdBy.toString(), edge.createdAt));
            }
            long rowCount = csvRows.size() - 1L;
            if (rowCount > exportMaxRows) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.MAX_ROWS, exportMaxRows);
                params.put(CrmResponseKey.Json.REQUESTED_ROWS, rowCount);
                throw new ApiException(422, CrmErrorCode.CRM_EXPORT_TOO_LARGE,
                    "The audit export exceeds the configured row limit", params);
            }
            String token = UUID.randomUUID().toString();
            String content = String.join("\n", csvRows) + "\n";
            try {
                redis.value(String.class).setex(exportKey(tenantId, actorId, token),
                    EXPORT_TTL_SECONDS, content);
            } catch (RuntimeException e) {
                LOG.warnf("CRM audit export cache write failed (%s)", e.getClass().getSimpleName());
                throw new ApiException(503, CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                    "Audit export storage is unavailable", Map.of());
            }
            Instant generatedAt = Instant.now();
            String downloadUrl = "/api/v1/crm/audit/export/" + token;
            return new ExportResultDto(downloadUrl, rowCount, format, generatedAt);
        });
    }

    public ExportDownload download(UUID tenantId, UUID actorId, String token) {
        String content;
        try {
            content = redis.value(String.class).get(exportKey(tenantId, actorId, token));
        } catch (RuntimeException e) {
            content = null;
        }
        if (content == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.TOKEN, String.valueOf(token)));
        }
        return new ExportDownload("crm-audit-export-" + token + ".csv", content);
    }

    /** Export cache key is tenant- and actor-scoped: only the issuer can download. */
    private static String exportKey(UUID tenantId, UUID actorId, String token) {
        return EXPORT_KEY_PREFIX + tenantId + ":" + actorId + ":" + token;
    }

    // ------------------------------------------------------------------
    // Data scope (IR-01 / AC-01, AC-16, AC-21)
    // ------------------------------------------------------------------

    private static ApiException notFoundEntity(String entityType, UUID entityId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.ENTITY_TYPE, entityType);
        params.put(CrmResponseKey.Json.ENTITY_ID, entityId == null ? null : entityId.toString());
        return CrmSupport.notFound(CrmErrorCode.CRM_ENTITY_NOT_FOUND, params);
    }

    /**
     * Per-request data-scope gate for audit queries/exports. Mirrors
     * {@link CrmDataScopeService#inScope(UUID, UUID, UUID, UUID)} with membership
     * sets resolved once per request so bulk scans do not re-read the directory
     * for every row. {@code ALL} keeps the existing tenant-wide audit behaviour;
     * scoped callers fail closed for unknown or out-of-scope entities.
     */
    private final class ScopeGate {
        private final UUID tenantId;
        private final DataScope scope;
        private final UUID actor;
        private final UUID callerEmployee;
        private final Set<UUID> teamMembers;
        private final Set<UUID> branches;
        private final Map<String, Boolean> cache = new HashMap<>();

        private ScopeGate(UUID tenantId) {
            this.tenantId = tenantId;
            this.scope = dataScope.currentScope();
            this.actor = ctx.actorId();
            this.callerEmployee = scope == DataScope.ALL ? null : dataScope.callerEmployeeId();
            this.teamMembers = scope == DataScope.TEAM ? dataScope.teamMemberEmployeeIds() : Set.of();
            this.branches = scope == DataScope.BRANCH ? dataScope.effectiveBranchIds() : Set.of();
        }

        private boolean visible(String entityType, UUID entityId) {
            if (scope == DataScope.ALL) {
                return true;
            }
            if (entityType == null || entityType.isBlank() || entityId == null) {
                return false;
            }
            String type = entityType.trim().toUpperCase(Locale.ROOT);
            String key = type + ":" + entityId;
            Boolean cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
            boolean result = resolveInScope(type, entityId, new HashSet<>());
            cache.put(key, result);
            return result;
        }

        private boolean resolveInScope(String type, UUID id, Set<String> visiting) {
            String key = type + ":" + id;
            if (!visiting.add(key)) {
                return false;
            }
            return switch (type) {
                case "LEAD" -> {
                    CrmLead row = leads.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "ACCOUNT" -> {
                    CrmAccount row = accounts.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "CONTACT" -> {
                    CrmContact row = contacts.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && accountInScope(row.accountId);
                }
                case "ADDRESS" -> {
                    CrmAccountAddress row = addresses.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && accountInScope(row.accountId);
                }
                case "OPPORTUNITY" -> {
                    CrmOpportunity row = opportunities.find("tenantId = ?1 and id = ?2", tenantId,
                        id).firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "QUOTATION" -> {
                    CrmQuotation row = quotations.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "QUOTATION_VERSION" -> {
                    CrmQuotationVersion row = quotationVersions.find(
                        "tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                    if (row == null) {
                        yield false;
                    }
                    if (row.quotationId != null) {
                        CrmQuotation quote = quotations.find("tenantId = ?1 and id = ?2", tenantId,
                            row.quotationId).firstResult();
                        if (quote != null) {
                            yield inScope(quote.ownerEmployeeId, quote.branchId, quote.createdBy);
                        }
                    }
                    yield inScope(null, null, row.createdBy);
                }
                case "SALES_ORDER" -> {
                    CrmSalesOrder row = salesOrders.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "CONTRACT" -> {
                    CrmContract row = contracts.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "RMA" -> {
                    CrmSalesReturn row = salesReturns.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    if (row == null) {
                        yield false;
                    }
                    if (row.orderId != null) {
                        CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2",
                            tenantId, row.orderId).firstResult();
                        if (order != null) {
                            yield inScope(order.ownerEmployeeId, order.branchId, order.createdBy);
                        }
                    }
                    if (row.accountId != null) {
                        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                            row.accountId).firstResult();
                        if (account != null) {
                            yield inScope(account.ownerEmployeeId, account.branchId,
                                account.createdBy);
                        }
                    }
                    yield inScope(null, null, row.createdBy);
                }
                case "TICKET" -> {
                    CrmSupportTicket row = tickets.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.assigneeEmployeeId, row.branchId,
                        row.createdBy);
                }
                case "PAYMENT_RECEIPT" -> {
                    CrmPaymentReceipt row = receipts.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && accountInScope(row.accountId);
                }
                case "PAYMENT_MILESTONE" -> {
                    CrmPaymentMilestone row = milestones.find("tenantId = ?1 and id = ?2",
                        tenantId, id).firstResult();
                    if (row == null) {
                        yield false;
                    }
                    if (row.contractId != null) {
                        CrmContract contract = contracts.find("tenantId = ?1 and id = ?2",
                            tenantId, row.contractId).firstResult();
                        if (contract != null) {
                            yield inScope(contract.ownerEmployeeId, contract.branchId,
                                contract.createdBy);
                        }
                    }
                    if (row.salesOrderId != null) {
                        CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2",
                            tenantId, row.salesOrderId).firstResult();
                        if (order != null) {
                            yield inScope(order.ownerEmployeeId, order.branchId, order.createdBy);
                        }
                    }
                    yield inScope(null, null, row.createdBy);
                }
                case "EMAIL_LOG" -> {
                    CrmEmailLog row = emailLogs.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && row.entityType != null && row.entityId != null
                        && resolveInScope(row.entityType.trim().toUpperCase(Locale.ROOT),
                            row.entityId, visiting);
                }
                case "DOCUMENT" -> {
                    CrmDocumentLink row = documentLinks.find("tenantId = ?1 and id = ?2", tenantId,
                        id).firstResult();
                    yield row != null && row.entityType != null && row.entityId != null
                        && resolveInScope(row.entityType.trim().toUpperCase(Locale.ROOT),
                            row.entityId, visiting);
                }
                case "TASK" -> {
                    CrmTask row = tasks.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.assigneeEmployeeId, null, row.createdBy);
                }
                case "CSAT_RESPONSE" -> {
                    CrmCsatResponse row = csatResponses.find("tenantId = ?1 and id = ?2", tenantId,
                        id).firstResult();
                    if (row == null) {
                        yield false;
                    }
                    if (row.ticketId != null) {
                        CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2",
                            tenantId, row.ticketId).firstResult();
                        if (ticket != null) {
                            yield inScope(ticket.assigneeEmployeeId, ticket.branchId,
                                ticket.createdBy);
                        }
                    }
                    if (row.accountId != null) {
                        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                            row.accountId).firstResult();
                        if (account != null) {
                            yield inScope(account.ownerEmployeeId, account.branchId,
                                account.createdBy);
                        }
                    }
                    yield inScope(null, null, row.createdBy);
                }
                case "ACTIVITY" -> {
                    CrmActivity row = activities.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    yield row != null && inScope(row.ownerEmployeeId, row.branchId, row.createdBy);
                }
                case "RECEIVABLE_LEDGER" -> {
                    CrmReceivableLedger row = ledger.find("tenantId = ?1 and id = ?2", tenantId, id)
                        .firstResult();
                    if (row == null) {
                        yield false;
                    }
                    if (row.accountId != null) {
                        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                            row.accountId).firstResult();
                        if (account != null) {
                            yield inScope(account.ownerEmployeeId, account.branchId,
                                account.createdBy);
                        }
                    }
                    if (row.orderId != null) {
                        CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2",
                            tenantId, row.orderId).firstResult();
                        if (order != null) {
                            yield inScope(order.ownerEmployeeId, order.branchId, order.createdBy);
                        }
                    }
                    if (row.rmaId != null) {
                        yield resolveInScope("RMA", row.rmaId, visiting);
                    }
                    yield inScope(null, null, row.createdBy);
                }
                default -> false;
            };
        }

        private boolean accountInScope(UUID accountId) {
            if (accountId == null) {
                return false;
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
                .firstResult();
            return account != null && inScope(account.ownerEmployeeId, account.branchId,
                account.createdBy);
        }

        private boolean inScope(UUID ownerEmployeeId, UUID branchId, UUID createdBy) {
            return switch (scope) {
                case ALL -> true;
                case OWN -> owned(ownerEmployeeId, createdBy);
                case TEAM -> owned(ownerEmployeeId, createdBy)
                    || (ownerEmployeeId != null && teamMembers.contains(ownerEmployeeId));
                case BRANCH -> {
                    if (owned(ownerEmployeeId, createdBy)) {
                        yield true;
                    }
                    if (branches.isEmpty()) {
                        yield false;
                    }
                    if (branchId != null && branches.contains(branchId)) {
                        yield true;
                    }
                    if (ownerEmployeeId != null) {
                        var assignment = ctx.primaryAssignment(ownerEmployeeId);
                        yield assignment != null && assignment.branchId() != null
                            && branches.contains(assignment.branchId());
                    }
                    yield false;
                }
            };
        }

        private boolean owned(UUID ownerEmployeeId, UUID createdBy) {
            if (callerEmployee != null && callerEmployee.equals(ownerEmployeeId)) {
                return true;
            }
            return ownerEmployeeId == null && actor != null && actor.equals(createdBy);
        }
    }

    // ------------------------------------------------------------------
    // Lineage
    // ------------------------------------------------------------------

    private LineageGraphDto buildLineage(UUID tenantId, String entityType, UUID entityId,
                                         ScopeGate gate) {
        List<CrmLineageEdge> allEdges = lineageEdges.find("tenantId = ?1", tenantId).list();
        Set<String> visited = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        String startKey = entityType + ":" + entityId;
        visited.add(startKey);
        queue.add(startKey);
        Set<CrmLineageEdge> collected = new LinkedHashSet<>();
        while (!queue.isEmpty() && visited.size() < MAX_LINEAGE_NODES) {
            String key = queue.poll();
            int sep = key.indexOf(':');
            String type = key.substring(0, sep);
            UUID id = UUID.fromString(key.substring(sep + 1));
            for (CrmLineageEdge edge : allEdges) {
                boolean touches = (type.equalsIgnoreCase(edge.fromType) && id.equals(edge.fromId))
                    || (type.equalsIgnoreCase(edge.toType) && id.equals(edge.toId));
                if (!touches) {
                    continue;
                }
                // Fail-closed for scoped callers: an edge is only traversed and
                // returned when both endpoints are inside the caller's scope.
                if (!gate.visible(edge.fromType, edge.fromId)
                    || !gate.visible(edge.toType, edge.toId)) {
                    continue;
                }
                collected.add(edge);
                String fromKey = edge.fromType + ":" + edge.fromId;
                String toKey = edge.toType + ":" + edge.toId;
                if (visited.add(fromKey)) {
                    queue.add(fromKey);
                }
                if (visited.add(toKey)) {
                    queue.add(toKey);
                }
            }
        }
        List<LineageNodeDto> nodes = new ArrayList<>();
        for (String key : visited) {
            int sep = key.indexOf(':');
            String type = key.substring(0, sep);
            UUID id = UUID.fromString(key.substring(sep + 1));
            nodes.add(resolveNode(tenantId, type, id));
        }
        List<LineageEdgeDto> edges = collected.stream()
            .sorted(Comparator.comparing((CrmLineageEdge e) -> e.createdAt,
                Comparator.nullsLast(Comparator.naturalOrder())))
            .map(e -> new LineageEdgeDto(e.fromType, e.fromId, e.toType, e.toId,
                e.relation == null ? null : e.relation.name(), e.createdAt))
            .toList();
        return new LineageGraphDto(nodes, edges);
    }

    private LineageNodeDto resolveNode(UUID tenantId, String type, UUID id) {
        if (type == null) {
            return new LineageNodeDto(type, id, null, null);
        }
        switch (type.toUpperCase(Locale.ROOT)) {
            case "LEAD" -> {
                CrmLead row = leads.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (row != null) return new LineageNodeDto("LEAD", id, row.leadCode, row.name);
            }
            case "ACCOUNT" -> {
                CrmAccount row = accounts.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("ACCOUNT", id, row.accountCode, row.name);
            }
            case "CONTACT" -> {
                CrmContact row = contacts.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("CONTACT", id, null, row.fullName);
            }
            case "OPPORTUNITY" -> {
                CrmOpportunity row = opportunities.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("OPPORTUNITY", id, row.opportunityCode,
                    row.name);
            }
            case "QUOTATION" -> {
                CrmQuotation row = quotations.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("QUOTATION", id, row.quotationNo, null);
            }
            case "QUOTATION_VERSION" -> {
                CrmQuotationVersion row = quotationVersions.find(
                    "tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (row != null) return new LineageNodeDto("QUOTATION_VERSION", id,
                    row.versionNo == null ? null : "v" + row.versionNo, null);
            }
            case "SALES_ORDER" -> {
                CrmSalesOrder row = salesOrders.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("SALES_ORDER", id, row.orderNo, null);
            }
            case "CONTRACT" -> {
                CrmContract row = contracts.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("CONTRACT", id, row.contractNo, row.title);
            }
            case "RMA" -> {
                CrmSalesReturn row = salesReturns.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("RMA", id, row.rmaNo, null);
            }
            case "TICKET" -> {
                CrmSupportTicket row = tickets.find("tenantId = ?1 and id = ?2", tenantId, id)
                    .firstResult();
                if (row != null) return new LineageNodeDto("TICKET", id, row.ticketCode,
                    row.subject);
            }
            default -> { }
        }
        return new LineageNodeDto(type, id, null, null);
    }

    private List<ReceivableLedgerEntryDto> ledgerRefs(UUID tenantId, String entityType, UUID id) {
        List<CrmReceivableLedger> rows;
        switch (entityType.toUpperCase(Locale.ROOT)) {
            case "ACCOUNT" -> rows = ledger.find("tenantId = ?1 and accountId = ?2", tenantId, id)
                .list();
            case "SALES_ORDER" -> rows = ledger.find("tenantId = ?1 and orderId = ?2", tenantId, id)
                .list();
            case "RMA" -> rows = ledger.find("tenantId = ?1 and rmaId = ?2", tenantId, id).list();
            default -> rows = List.of();
        }
        return rows.stream().sorted(Comparator.comparing((CrmReceivableLedger e) -> e.entryDate,
                Comparator.nullsLast(Comparator.naturalOrder())))
            .map(CrmAuditQueryService::toLedgerDto).toList();
    }

    private static ReceivableLedgerEntryDto toLedgerDto(CrmReceivableLedger e) {
        return new ReceivableLedgerEntryDto(e.id, e.accountId, e.orderId, e.rmaId, e.receiptId,
            e.entryType == null ? null : e.entryType.name(), e.entryDate, e.dueDate, e.debitAmount,
            e.creditAmount, e.currencyCode, e.sourceType, e.sourceId, e.description, e.createdAt);
    }

    private static ApprovalHistoryDto toApprovalDto(CrmApprovalHistory a) {
        return new ApprovalHistoryDto(a.id, a.entityType, a.entityId, a.workflowInstanceId,
            a.stepNo, a.decision == null ? null : a.decision.name(), a.actorId, a.actorRole,
            a.comment, a.decidedAt, a.sourceEventId);
    }

    private static FieldDiffDto toDiffDto(CrmFieldDiff d) {
        return new FieldDiffDto(d.id, d.entityType, d.entityId, d.fieldName, d.oldValue,
            d.newValue, d.reason, d.changedBy, d.changedAt, d.workflowInstanceId, d.sourceEventId);
    }

    private static boolean inDateRange(Instant value, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (value == null) {
            return false;
        }
        LocalDate date = value.atZone(ZoneOffset.UTC).toLocalDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static String csvRow(String layer, String entityType, UUID entityId,
                                 String fieldOrStep, String oldValue, String newValue,
                                 String decisionOrReason, String actor, Instant timestamp) {
        return String.join(",",
            csv(layer), csv(entityType), csv(entityId == null ? "" : entityId.toString()),
            csv(fieldOrStep), csv(oldValue), csv(newValue), csv(decisionOrReason), csv(actor),
            csv(timestamp == null ? "" : timestamp.toString()));
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")
            || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    /** Renders a JSON audit value for CSV: textual scalars unquoted, structures as JSON. */
    private static String jsonValue(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return "";
        }
        return node.isTextual() ? node.asText() : node.toString();
    }
}
