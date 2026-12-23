package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CloseOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreateOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.MoveStageRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityBoardColumnDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityBoardDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdateOpportunityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationListItemDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipeline;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.PipelineStageType;
import com.vn9melody.openerp.plugins.crm.enums.QuotationStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Group D — Opportunities, Kanban board, stage guardrails and weighted forecast
 * (DES-API §5.4). Direct path Q1 records a {@code DIRECT_SALES} activity and
 * audit on the account when no source lead exists.
 */
@ApplicationScoped
public class CrmOpportunityService {

    private static final List<String> SORT_FIELDS = List.of("expected_close_date",
        "expected_amount", "weighted_amount", "created_at");
    private static final List<String> QUOTATION_SORT_FIELDS = List.of("created_at",
        "quotation_no", "grand_total", "valid_until");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmActivityService activityService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineRepository pipelines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository stages;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationRepository quotations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record OpportunityFilter(UUID pipelineId, UUID stageId, String status,
                                    UUID ownerEmployeeId, UUID branchId, LocalDate closeFrom,
                                    LocalDate closeTo, UUID accountId, String q, int page,
                                    Integer size, String sort, String direction) {}

    // ------------------------------------------------------------------
    // List / board / get
    // ------------------------------------------------------------------

    public PageResult<OpportunityListItemDto> list(UUID tenantId, OpportunityFilter filter) {
        OpportunityFilter f = filter == null ? new OpportunityFilter(null, null, null, null, null,
            null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        OpportunityStatus status = CrmSupport.parseEnum(OpportunityStatus.class, f.status(),
            "status", null);
        CrmSupport.validateDateRange(f.closeFrom(), f.closeTo(), "expected_close_date");
        return tx.run(tenantId, () -> {
            List<CrmOpportunity> rows = filterRows(tenantId, f, status);
            sortRows(rows, sort, direction);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<OpportunityListItemDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream()
                .map(o -> toListItem(tenantId, o)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public OpportunityBoardDto board(UUID tenantId, UUID pipelineId, UUID ownerEmployeeId,
                                     UUID branchId, String q, int page, Integer size) {
        if (pipelineId == null) {
            throw CrmSupport.validation("pipeline_id", "VALIDATION_REQUIRED", Map.of());
        }
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            CrmPipeline pipeline = pipelines.find("tenantId = ?1 and id = ?2", tenantId, pipelineId)
                .firstResult();
            if (pipeline == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_PIPELINE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.PIPELINE_ID, pipelineId.toString()));
            }
            OpportunityFilter f = new OpportunityFilter(pipelineId, null, "OPEN", ownerEmployeeId,
                branchId, null, null, null, q, safePage, safeSize, null, null);
            List<CrmOpportunity> all = filterRows(tenantId, f, OpportunityStatus.OPEN);
            List<CrmPipelineStage> pipelineStages = stages.find(
                "tenantId = ?1 and pipelineId = ?2 and isActive = true order by sortOrder asc, code asc",
                tenantId, pipelineId).list();
            List<OpportunityBoardColumnDto> columns = new ArrayList<>();
            for (CrmPipelineStage stage : pipelineStages) {
                List<CrmOpportunity> stageRows = all.stream()
                    .filter(o -> stage.id.equals(o.stageId)).toList();
                long totalItems = stageRows.size();
                BigDecimal totalExpected = BigDecimal.ZERO;
                BigDecimal totalWeighted = BigDecimal.ZERO;
                for (CrmOpportunity o : stageRows) {
                    totalExpected = totalExpected.add(CrmSupport.nz(o.expectedAmount));
                    totalWeighted = totalWeighted.add(CrmSupport.nz(o.weightedAmount));
                }
                int from = Math.min(safePage * safeSize, stageRows.size());
                List<OpportunityListItemDto> items = stageRows.subList(from,
                    Math.min(from + safeSize, stageRows.size())).stream()
                    .map(o -> toListItem(tenantId, o)).toList();
                boolean hasMore = from + items.size() < stageRows.size();
                columns.add(new OpportunityBoardColumnDto(stage.id, stage.code, stage.name,
                    stage.stageType == null ? null : stage.stageType.name(), stage.sortOrder,
                    stage.winProbability, items, totalItems, hasMore,
                    CrmSupport.money(totalExpected), CrmSupport.money(totalWeighted)));
            }
            return new OpportunityBoardDto(pipeline.id, pipeline.code, pipeline.name, columns);
        });
    }

    public OpportunityDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireOpportunity(tenantId, id)));
    }

    // ------------------------------------------------------------------
    // Create / update / archive
    // ------------------------------------------------------------------

    public OpportunityDetailDto create(UUID tenantId, UUID actorId,
                                       CreateOpportunityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("OPPORTUNITY_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.accountId() == null) {
                throw CrmSupport.validation("account_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                req.accountId()).firstResult();
            if (account == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, req.accountId().toString()));
            }
            dataScope.requireInScope(dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy), CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                CrmResponseKey.Json.ACCOUNT_ID, account.id);
            if (account.archivedAt != null || account.mergedIntoAccountId != null) {
                throw CrmSupport.validation("account_id", "VALIDATION_INVALID", Map.of());
            }
            CrmContact contact = null;
            if (req.contactId() != null) {
                contact = contacts.find("tenantId = ?1 and id = ?2 and accountId = ?3", tenantId,
                    req.contactId(), account.id).firstResult();
                if (contact == null) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_INVALID", Map.of());
                }
            }
            String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                "name");
            CrmPipeline pipeline = resolvePipeline(tenantId, req.pipelineId());
            if (pipeline == null) {
                throw CrmSupport.validation("pipeline_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmPipelineStage stage = resolveStage(tenantId, pipeline.id, req.stageId(), null);
            if (stage == null) {
                throw CrmSupport.validation("stage_id", "VALIDATION_REQUIRED", Map.of());
            }
            BigDecimal expected = req.expectedAmount() == null ? BigDecimal.ZERO
                : CrmSupport.money(req.expectedAmount());
            if (expected.signum() < 0) {
                throw CrmSupport.validation("expected_amount", "VALIDATION_MIN_VALUE",
                    Map.of("min", 0));
            }
            BigDecimal probability = req.probability() != null ? CrmSupport.rate(req.probability())
                : CrmSupport.rate(CrmSupport.nz(stage.winProbability));
            validateProbability(probability, "probability");
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            UUID owner = req.ownerEmployeeId() != null ? req.ownerEmployeeId()
                : (account.ownerEmployeeId != null ? account.ownerEmployeeId
                    : dataScope.callerEmployeeId());
            if (req.ownerEmployeeId() != null) {
                requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
                dataScope.requireEmployeeInScope(req.ownerEmployeeId());
            }
            UUID branchId = req.branchId() != null ? req.branchId() : account.branchId;
            if (req.branchId() != null) {
                validateBranch(req.branchId());
            }
            UUID teamId = req.teamId() != null ? req.teamId() : account.teamId;
            String currency = req.currencyCode() == null || req.currencyCode().isBlank()
                ? (account.currencyCode != null ? account.currencyCode
                    : (settings.currencyCode == null ? "VND" : settings.currencyCode))
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            CrmLead sourceLead = null;
            if (req.sourceLeadId() != null) {
                sourceLead = leads.find("tenantId = ?1 and id = ?2", tenantId, req.sourceLeadId())
                    .firstResult();
                if (sourceLead == null) {
                    throw CrmSupport.validation("source_lead_id", "VALIDATION_INVALID", Map.of());
                }
            }
            Instant now = Instant.now();
            CrmOpportunity opp = new CrmOpportunity();
            opp.id = UUID.randomUUID();
            opp.tenantId = tenantId;
            opp.opportunityCode = nextOpportunityCode(tenantId);
            opp.accountId = account.id;
            opp.contactId = contact == null ? null : contact.id;
            opp.pipelineId = pipeline.id;
            opp.stageId = stage.id;
            opp.name = name;
            opp.expectedAmount = expected;
            opp.currencyCode = currency;
            opp.probability = probability;
            opp.weightedAmount = CrmLeadService.weighted(expected, probability);
            opp.expectedCloseDate = req.expectedCloseDate();
            opp.status = OpportunityStatus.OPEN;
            opp.ownerEmployeeId = owner;
            opp.branchId = branchId;
            opp.teamId = teamId;
            opp.sourceLeadId = sourceLead == null ? null : sourceLead.id;
            opp.stageEnteredAt = now;
            opp.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
                ? null : req.customFieldsData();
            opp.formVersion = CrmSupport.trimToNull(req.formVersion());
            opp.createdBy = actorId;
            opp.createdAt = now;
            opp.updatedBy = actorId;
            opp.updatedAt = now;
            checkGuardrails(stage, opp, false);
            opportunities.persist(opp);
            audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "stage_id", null, stage.id,
                "CREATE");
            audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "opportunity", null,
                opportunitySummary(opp), "CREATE");
            if (sourceLead != null) {
                audit.recordLineage(tenantId, actorId, "LEAD", sourceLead.id, "OPPORTUNITY", opp.id,
                    LineageRelation.CONVERTED_TO);
            } else {
                // Direct path Q1: existing account, no source lead -> DIRECT_SALES activity + audit
                Map<String, Object> metadata = new LinkedHashMap<>();
                metadata.put(CrmResponseKey.Json.OPPORTUNITY_ID, opp.id.toString());
                metadata.put(CrmResponseKey.Json.OPPORTUNITY_CODE, opp.opportunityCode);
                CrmActivity activity = new CrmActivity();
                activity.id = UUID.randomUUID();
                activity.tenantId = tenantId;
                activity.entityType = CrmEntityType.ACCOUNT;
                activity.entityId = account.id;
                activity.activityType = ActivityType.DIRECT_SALES;
                activity.subject = "DIRECT_SALES";
                activity.happenedAt = now;
                activity.ownerEmployeeId = owner;
                activity.branchId = branchId;
                activity.metadata = audit.toNode(metadata);
                activity.createdBy = actorId;
                activity.createdAt = now;
                activities.persist(activity);
                Map<String, Object> direct = new LinkedHashMap<>();
                direct.put(CrmResponseKey.Json.OPPORTUNITY_ID, opp.id.toString());
                direct.put(CrmResponseKey.Json.OPPORTUNITY_CODE, opp.opportunityCode);
                direct.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
                audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "direct_sales", null,
                    direct, "DIRECT_SALES_Q1");
            }
            forms.captureSnapshot(tenantId, actorId, "CRM_OPPORTUNITY", opp.id, opp.branchId,
                opp.customFieldsData, opp.formVersion);
            return toDetail(tenantId, opp);
        });
    }

    public OpportunityDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                       UpdateOpportunityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("OPPORTUNITY_UPDATE");
            CrmOpportunity opp = requireOpportunity(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.stageId() != null && !Objects.equals(req.stageId(), opp.stageId)) {
                throw CrmSupport.validation("stage_id", "VALIDATION_INVALID",
                    Map.of("reason", "USE_STAGE_ENDPOINT"));
            }
            if (opp.archivedAt != null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_OPPORTUNITY_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.ID, id.toString()));
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            UUID newContact = opp.contactId;
            if (req.contactId() != null) {
                CrmContact contact = contacts.find("tenantId = ?1 and id = ?2 and accountId = ?3",
                    tenantId, req.contactId(), opp.accountId).firstResult();
                if (contact == null) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_INVALID", Map.of());
                }
                newContact = contact.id;
            }
            changes.add(new CrmAuditService.Change("contact_id", opp.contactId, newContact));
            opp.contactId = newContact;
            if (req.name() != null) {
                String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                    "name");
                changes.add(new CrmAuditService.Change("name", opp.name, name));
                opp.name = name;
            }
            if (req.expectedAmount() != null) {
                BigDecimal expected = CrmSupport.money(req.expectedAmount());
                if (expected.signum() < 0) {
                    throw CrmSupport.validation("expected_amount", "VALIDATION_MIN_VALUE",
                        Map.of("min", 0));
                }
                changes.add(new CrmAuditService.Change("expected_amount", opp.expectedAmount,
                    expected));
                opp.expectedAmount = expected;
            }
            if (req.currencyCode() != null && !req.currencyCode().isBlank()) {
                String currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
                changes.add(new CrmAuditService.Change("currency_code", opp.currencyCode, currency));
                opp.currencyCode = currency;
            }
            if (req.probability() != null) {
                BigDecimal probability = CrmSupport.rate(req.probability());
                validateProbability(probability, "probability");
                changes.add(new CrmAuditService.Change("probability", opp.probability, probability));
                opp.probability = probability;
            }
            if (req.expectedCloseDate() != null) {
                changes.add(new CrmAuditService.Change("expected_close_date", opp.expectedCloseDate,
                    req.expectedCloseDate()));
                opp.expectedCloseDate = req.expectedCloseDate();
            }
            if (req.ownerEmployeeId() != null) {
                requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
                dataScope.requireEmployeeInScope(req.ownerEmployeeId());
                changes.add(new CrmAuditService.Change("owner_employee_id", opp.ownerEmployeeId,
                    req.ownerEmployeeId()));
                opp.ownerEmployeeId = req.ownerEmployeeId();
            }
            if (req.branchId() != null) {
                validateBranch(req.branchId());
                changes.add(new CrmAuditService.Change("branch_id", opp.branchId, req.branchId()));
                opp.branchId = req.branchId();
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                if (!req.customFieldsData().isObject()) {
                    throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("custom_fields_data", opp.customFieldsData,
                    req.customFieldsData()));
                opp.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                String version = CrmSupport.trimToNull(req.formVersion());
                changes.add(new CrmAuditService.Change("form_version", opp.formVersion, version));
                opp.formVersion = version;
            }
            BigDecimal newWeighted = CrmLeadService.weighted(opp.expectedAmount, opp.probability);
            changes.add(new CrmAuditService.Change("weighted_amount", opp.weightedAmount,
                newWeighted));
            opp.weightedAmount = newWeighted;
            opp.updatedBy = actorId;
            opp.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "OPPORTUNITY", opp.id, "UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_OPPORTUNITY", opp.id, opp.branchId,
                opp.customFieldsData, opp.formVersion);
            return toDetail(tenantId, opp);
        });
    }

    public DeletedDto archive(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("OPPORTUNITY_ARCHIVE");
            CrmOpportunity opp = requireOpportunity(tenantId, id);
            if (opp.archivedAt == null) {
                Instant now = Instant.now();
                opp.archivedAt = now;
                opp.updatedBy = actorId;
                opp.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "archived_at", null, now,
                    "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Stage move / close
    // ------------------------------------------------------------------

    public OpportunityDetailDto moveStage(UUID tenantId, UUID actorId, UUID id,
                                          MoveStageRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("OPPORTUNITY_STAGE_MOVE");
            if (req == null || req.stageId() == null) {
                throw CrmSupport.validation("stage_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmOpportunity opp = requireOpportunity(tenantId, id);
            if (opp.archivedAt != null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_OPPORTUNITY_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, "ARCHIVED"));
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-opportunity-stage", idem)) {
                return toDetail(tenantId, opp);
            }
            CrmPipelineStage target = stages.find(
                "tenantId = ?1 and pipelineId = ?2 and id = ?3 and isActive = true", tenantId,
                opp.pipelineId, req.stageId()).firstResult();
            if (target == null) {
                throw CrmSupport.validation("stage_id", "VALIDATION_INVALID", Map.of());
            }
            if (target.id.equals(opp.stageId)) {
                return toDetail(tenantId, opp);
            }
            String lostReason = CrmSupport.trimToNull(req.lostReasonCode());
            applyStage(tenantId, actorId, opp, target, lostReason, "STAGE_MOVE");
            if (idem != null) {
                recordProcessedEvent(tenantId, "crm-opportunity-stage", idem, opp.id);
            }
            return toDetail(tenantId, opp);
        });
    }

    public OpportunityDetailDto close(UUID tenantId, UUID actorId, UUID id,
                                      CloseOpportunityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("OPPORTUNITY_CLOSE");
            if (req == null || req.outcome() == null || req.outcome().isBlank()) {
                throw CrmSupport.validation("outcome", "VALIDATION_REQUIRED", Map.of());
            }
            String outcome = req.outcome().trim().toUpperCase(Locale.ROOT);
            if (!"WON".equals(outcome) && !"LOST".equals(outcome)) {
                throw CrmSupport.invalidEnum("outcome", List.of("WON", "LOST"));
            }
            CrmOpportunity opp = requireOpportunity(tenantId, id);
            if (opp.archivedAt != null || opp.status != OpportunityStatus.OPEN) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_OPPORTUNITY_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS,
                        opp.archivedAt != null ? "ARCHIVED"
                            : (opp.status == null ? "" : opp.status.name())));
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-opportunity-close", idem)) {
                return toDetail(tenantId, opp);
            }
            PipelineStageType type = PipelineStageType.valueOf(outcome);
            CrmPipelineStage target = stages.find(
                "tenantId = ?1 and pipelineId = ?2 and stageType = ?3 and isActive = true "
                    + "order by sortOrder asc, code asc", tenantId, opp.pipelineId, type)
                .list().stream().findFirst().orElse(null);
            if (target == null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_OPPORTUNITY_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.OUTCOME, outcome));
            }
            String lostReason = CrmSupport.trimToNull(req.lostReasonCode());
            if (type == PipelineStageType.LOST && lostReason == null) {
                throw lostReasonRequired();
            }
            applyStage(tenantId, actorId, opp, target, lostReason, "CLOSE");
            if (req.note() != null && !req.note().isBlank()) {
                audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "close_note", null,
                    req.note().trim(), "CLOSE");
            }
            if (idem != null) {
                recordProcessedEvent(tenantId, "crm-opportunity-close", idem, opp.id);
            }
            return toDetail(tenantId, opp);
        });
    }

    private void applyStage(UUID tenantId, UUID actorId, CrmOpportunity opp,
                            CrmPipelineStage target, String lostReason, String reason) {
        UUID oldStage = opp.stageId;
        OpportunityStatus oldStatus = opp.status;
        BigDecimal oldProbability = opp.probability;
        BigDecimal oldWeighted = opp.weightedAmount;
        String oldLostReason = opp.lostReasonCode;
        OpportunityStatus newStatus;
        if (target.stageType == PipelineStageType.WON) {
            newStatus = OpportunityStatus.WON;
        } else if (target.stageType == PipelineStageType.LOST) {
            newStatus = OpportunityStatus.LOST;
        } else {
            newStatus = OpportunityStatus.OPEN;
        }
        if (target.stageType == PipelineStageType.LOST && lostReason == null) {
            throw lostReasonRequired();
        }
        opp.stageId = target.id;
        opp.status = newStatus;
        if (target.stageType == PipelineStageType.WON) {
            opp.probability = CrmSupport.rate(new BigDecimal("100"));
        } else if (target.stageType == PipelineStageType.LOST) {
            opp.probability = CrmSupport.rate(BigDecimal.ZERO);
        } else if (target.winProbability != null) {
            opp.probability = target.winProbability;
        }
        opp.weightedAmount = CrmLeadService.weighted(opp.expectedAmount, opp.probability);
        if (target.stageType == PipelineStageType.LOST) {
            opp.lostReasonCode = lostReason;
        } else if (target.stageType == PipelineStageType.OPEN) {
            opp.lostReasonCode = null;
        }
        Instant now = Instant.now();
        opp.stageEnteredAt = now;
        opp.updatedBy = actorId;
        opp.updatedAt = now;
        // Guardrails are evaluated against the target stage before commit
        try {
            checkGuardrails(target, opp, true);
        } catch (ApiException e) {
            throw e;
        }
        audit.recordDiffIfChanged(tenantId, actorId, "OPPORTUNITY", opp.id, "stage_id", oldStage,
            opp.stageId, reason);
        audit.recordDiffIfChanged(tenantId, actorId, "OPPORTUNITY", opp.id, "status",
            oldStatus == null ? null : oldStatus.name(),
            opp.status == null ? null : opp.status.name(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "OPPORTUNITY", opp.id, "probability",
            oldProbability, opp.probability, reason);
        audit.recordDiffIfChanged(tenantId, actorId, "OPPORTUNITY", opp.id, "weighted_amount",
            oldWeighted, opp.weightedAmount, reason);
        audit.recordDiffIfChanged(tenantId, actorId, "OPPORTUNITY", opp.id, "lost_reason_code",
            oldLostReason, opp.lostReasonCode, reason);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.OPPORTUNITY_ID, opp.id.toString());
        payload.put(CrmResponseKey.Json.OPPORTUNITY_CODE, opp.opportunityCode);
        payload.put(CrmResponseKey.Json.FROM_STAGE_ID,
            oldStage == null ? null : oldStage.toString());
        payload.put(CrmResponseKey.Json.TO_STAGE_ID, target.id.toString());
        payload.put(CrmResponseKey.Json.STATUS,
            opp.status == null ? null : opp.status.name());
        payload.put(CrmResponseKey.Json.WEIGHTED_AMOUNT, opp.weightedAmount);
        payload.put(CrmResponseKey.Json.EXPECTED_CLOSE_DATE,
            opp.expectedCloseDate == null ? null : opp.expectedCloseDate.toString());
        if (opp.lostReasonCode != null) {
            payload.put(CrmResponseKey.Json.LOST_REASON_CODE, opp.lostReasonCode);
        }
        events.publish(tenantId, "crm.opportunity.stage_changed", "opportunity",
            opp.id.toString(), payload, "crm-opportunity-stage:" + opp.id + ":" + now.toEpochMilli());
    }

    // ------------------------------------------------------------------
    // Subresources
    // ------------------------------------------------------------------

    public PageResult<QuotationListItemDto> quotations(UUID tenantId, UUID opportunityId,
                                                       String statusRaw, String q, int page,
                                                       Integer size, String sort,
                                                       String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "created_at", QUOTATION_SORT_FIELDS);
        String safeDirection = CrmSupport.direction(direction, "desc");
        QuotationStatus status = CrmSupport.parseEnum(QuotationStatus.class, statusRaw, "status",
            null);
        return tx.run(tenantId, () -> {
            requireOpportunity(tenantId, opportunityId);
            String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
            List<CrmQuotation> rows = new ArrayList<>();
            for (CrmQuotation quote : quotations.find(
                    "tenantId = ?1 and opportunityId = ?2 and archivedAt is null", tenantId,
                    opportunityId).list()) {
                if (status != null && quote.status != status) continue;
                if (!dataScope.inScope(quote.ownerEmployeeId, quote.branchId, quote.teamId,
                    quote.createdBy)) continue;
                if (needle != null && (quote.quotationNo == null
                    || !quote.quotationNo.toLowerCase(Locale.ROOT).contains(needle))) continue;
                rows.add(quote);
            }
            Comparator<CrmQuotation> cmp = switch (safeSort) {
                case "quotation_no" -> Comparator.comparing(x -> x.quotationNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "grand_total" -> Comparator.comparing(x -> x.grandTotal,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "valid_until" -> Comparator.comparing(x -> x.validUntil,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(x -> x.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(safeDirection)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<QuotationListItemDto> items = rows.subList(from,
                Math.min(from + safeSize, rows.size())).stream()
                .map(x -> new QuotationListItemDto(x.id, x.quotationNo, x.accountId,
                    accountDisplay(tenantId, x.accountId), x.opportunityId,
                    x.status == null ? null : x.status.name(), x.currencyCode, x.grandTotal,
                    x.validUntil, x.ownerEmployeeId, ctx.employeeDisplay(x.ownerEmployeeId),
                    x.branchId, x.sourceType == null ? null : x.sourceType.name(), x.createdAt,
                    x.updatedAt))
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public PageResult<ActivityDto> activities(UUID tenantId, UUID opportunityId, int page,
                                              Integer size, String sort, String direction,
                                              String activityType, LocalDate from, LocalDate to,
                                              String q) {
        return tx.run(tenantId, () -> {
            requireOpportunity(tenantId, opportunityId);
            return activityService.listForEntity(tenantId, CrmEntityType.OPPORTUNITY,
                opportunityId, page, size, sort, direction, activityType, from, to, q);
        });
    }

    // ------------------------------------------------------------------
    // Scope / helpers
    // ------------------------------------------------------------------

    public CrmOpportunity requireOpportunity(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_OPPORTUNITY_NOT_FOUND, Map.of());
        }
        CrmOpportunity opp = opportunities.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (opp == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_OPPORTUNITY_NOT_FOUND,
                Map.of(CrmResponseKey.Json.OPPORTUNITY_ID, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                opp.createdBy), CrmErrorCode.CRM_OPPORTUNITY_NOT_FOUND,
            CrmResponseKey.Json.OPPORTUNITY_ID, id);
        return opp;
    }

    private List<CrmOpportunity> filterRows(UUID tenantId, OpportunityFilter f,
                                            OpportunityStatus status) {
        String needle = f.q() == null || f.q().isBlank() ? null
            : f.q().trim().toLowerCase(Locale.ROOT);
        List<CrmOpportunity> rows = new ArrayList<>();
        for (CrmOpportunity opp : opportunities.find(
                "tenantId = ?1 and archivedAt is null", tenantId).list()) {
            if (!dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId, opp.createdBy))
                continue;
            if (f.pipelineId() != null && !f.pipelineId().equals(opp.pipelineId)) continue;
            if (f.stageId() != null && !f.stageId().equals(opp.stageId)) continue;
            if (status != null && opp.status != status) continue;
            if (f.ownerEmployeeId() != null
                && !f.ownerEmployeeId().equals(opp.ownerEmployeeId)) continue;
            if (f.branchId() != null && !f.branchId().equals(opp.branchId)) continue;
            if (f.accountId() != null && !f.accountId().equals(opp.accountId)) continue;
            if (f.closeFrom() != null && (opp.expectedCloseDate == null
                || opp.expectedCloseDate.isBefore(f.closeFrom()))) continue;
            if (f.closeTo() != null && (opp.expectedCloseDate == null
                || opp.expectedCloseDate.isAfter(f.closeTo()))) continue;
            if (needle != null && (opp.name == null
                || !opp.name.toLowerCase(Locale.ROOT).contains(needle))
                && (opp.opportunityCode == null
                    || !opp.opportunityCode.toLowerCase(Locale.ROOT).contains(needle))) continue;
            rows.add(opp);
        }
        return rows;
    }

    private static void sortRows(List<CrmOpportunity> rows, String sort, String direction) {
        Comparator<CrmOpportunity> cmp = switch (sort) {
            case "expected_close_date" -> Comparator.comparing(o -> o.expectedCloseDate,
                Comparator.nullsLast(Comparator.naturalOrder()));
            case "expected_amount" -> Comparator.comparing(o -> o.expectedAmount,
                Comparator.nullsLast(Comparator.naturalOrder()));
            case "weighted_amount" -> Comparator.comparing(o -> o.weightedAmount,
                Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(o -> o.createdAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if ("desc".equals(direction)) cmp = cmp.reversed();
        rows.sort(cmp);
    }

    private void checkGuardrails(CrmPipelineStage stage, CrmOpportunity opp, boolean moving) {
        if (stage.guardrails == null || !stage.guardrails.isObject()) {
            if (stage.stageType == PipelineStageType.LOST && opp.lostReasonCode == null) {
                throw lostReasonRequired();
            }
            return;
        }
        JsonNode required = stage.guardrails.get(CrmResponseKey.Json.REQUIRED_FIELDS);
        List<ApiFieldError> errors = new ArrayList<>();
        if (required != null && required.isArray()) {
            for (JsonNode field : required) {
                String name = field.asText(null);
                if (name == null || name.isBlank()) continue;
                boolean present = switch (name) {
                    case "expected_amount" -> opp.expectedAmount != null
                        && opp.expectedAmount.signum() > 0;
                    case "expected_close_date" -> opp.expectedCloseDate != null;
                    case "account_id" -> opp.accountId != null;
                    case "contact_id" -> opp.contactId != null;
                    case "owner_employee_id" -> opp.ownerEmployeeId != null;
                    case "probability" -> opp.probability != null;
                    case "lost_reason_code" -> opp.lostReasonCode != null
                        && !opp.lostReasonCode.isBlank();
                    default -> true;
                };
                if (!present) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(CrmResponseKey.Json.FIELD, name);
                    params.put(CrmResponseKey.Json.STAGE_ID, stage.id.toString());
                    errors.add(new ApiFieldError(name, CrmErrorCode.CRM_GUARDRAIL_REQUIRED, params));
                }
            }
        }
        if (!errors.isEmpty()) {
            throw CrmSupport.unprocessableErrors(CrmErrorCode.CRM_STAGE_GUARDRAIL_VIOLATION,
                "Stage guardrails are not satisfied",
                Map.of(CrmResponseKey.Json.STAGE_ID, stage.id.toString()), errors);
        }
        if (stage.stageType == PipelineStageType.LOST && opp.lostReasonCode == null) {
            throw lostReasonRequired();
        }
    }

    private static ApiException lostReasonRequired() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.FIELD, "lost_reason_code");
        return CrmSupport.unprocessableErrors(CrmErrorCode.CRM_LOST_REASON_REQUIRED,
            "A lost reason is required for a LOST stage",
            Map.of(CrmResponseKey.Json.FIELD, "lost_reason_code"),
            List.of(new ApiFieldError("lost_reason_code", CrmErrorCode.CRM_LOST_REASON_REQUIRED,
                Map.of())));
    }

    private CrmPipeline resolvePipeline(UUID tenantId, UUID pipelineId) {
        if (pipelineId != null) {
            return pipelines.find("tenantId = ?1 and id = ?2 and isActive = true", tenantId,
                pipelineId).firstResult();
        }
        List<CrmPipeline> active = pipelines.find(
            "tenantId = ?1 and isActive = true order by sortOrder asc, code asc", tenantId).list();
        return active.stream().filter(p -> Boolean.TRUE.equals(p.isDefault)).findFirst()
            .orElse(active.isEmpty() ? null : active.get(0));
    }

    private CrmPipelineStage resolveStage(UUID tenantId, UUID pipelineId, UUID stageId,
                                          PipelineStageType type) {
        if (stageId != null) {
            return stages.find("tenantId = ?1 and pipelineId = ?2 and id = ?3 and isActive = true",
                tenantId, pipelineId, stageId).firstResult();
        }
        List<CrmPipelineStage> open = stages.find(
            "tenantId = ?1 and pipelineId = ?2 and isActive = true and stageType = ?3 "
                + "order by sortOrder asc, code asc", tenantId, pipelineId,
            type == null ? PipelineStageType.OPEN : type).list();
        if (!open.isEmpty()) {
            return open.get(0);
        }
        List<CrmPipelineStage> all = stages.find(
            "tenantId = ?1 and pipelineId = ?2 and isActive = true order by sortOrder asc, code asc",
            tenantId, pipelineId).list();
        return all.isEmpty() ? null : all.get(0);
    }

    private static void validateProbability(BigDecimal probability, String field) {
        if (probability == null) {
            return;
        }
        if (probability.signum() < 0) {
            throw CrmSupport.validation(field, "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        if (probability.compareTo(new BigDecimal("100")) > 0) {
            throw CrmSupport.validation(field, "VALIDATION_MAX_VALUE", Map.of("max", 100));
        }
    }

    private void validateBranch(UUID branchId) {
        if (ctx.findBranch(branchId).isEmpty()) {
            throw CrmSupport.validation("branch_id", "CRM_BRANCH_NOT_FOUND",
                Map.of("branch_id", branchId.toString()));
        }
    }

    private void requireActiveEmployee(UUID employeeId, String field) {
        var employee = ctx.findEmployee(employeeId);
        if (employee.isEmpty() || !"ACTIVE".equalsIgnoreCase(employee.get().status())
            || employee.get().exitDate() != null) {
            throw CrmSupport.validation(field, "CRM_EMPLOYEE_NOT_FOUND",
                Map.of("employee_id", employeeId.toString()));
        }
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            eventId).firstResult();
        return event != null;
    }

    private void recordProcessedEvent(UUID tenantId, String prefix, String key, UUID aggregateId) {
        audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(prefix, key),
            prefix, "crm", aggregateId == null ? null : aggregateId.toString(), "OK");
    }

    private String nextOpportunityCode(UUID tenantId) {
        long n = opportunities.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String code = String.format("OPP-%05d", n);
            if (opportunities.count("tenantId = ?1 and opportunityCode = ?2", tenantId, code) == 0) {
                return code;
            }
        }
    }

    private String accountDisplay(UUID tenantId, UUID accountId) {
        if (accountId == null) return null;
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (account == null) return null;
        return account.accountCode == null ? account.name
            : account.name + " (" + account.accountCode + ")";
    }

    private OpportunityListItemDto toListItem(UUID tenantId, CrmOpportunity opp) {
        CrmPipelineStage stage = opp.stageId == null ? null
            : stages.find("tenantId = ?1 and id = ?2", tenantId, opp.stageId).firstResult();
        return new OpportunityListItemDto(opp.id, opp.opportunityCode, opp.name, opp.accountId,
            accountDisplay(tenantId, opp.accountId), opp.pipelineId, opp.stageId,
            stage == null ? null : stage.name, opp.expectedAmount, opp.currencyCode,
            opp.probability, opp.weightedAmount, opp.expectedCloseDate,
            opp.status == null ? null : opp.status.name(), opp.lostReasonCode,
            opp.ownerEmployeeId, ctx.employeeDisplay(opp.ownerEmployeeId), opp.branchId,
            opp.createdAt, opp.updatedAt);
    }

    private OpportunityDetailDto toDetail(UUID tenantId, CrmOpportunity opp) {
        CrmPipelineStage stage = opp.stageId == null ? null
            : stages.find("tenantId = ?1 and id = ?2", tenantId, opp.stageId).firstResult();
        return new OpportunityDetailDto(opp.id, opp.opportunityCode, opp.name, opp.accountId,
            accountDisplay(tenantId, opp.accountId), opp.contactId, opp.pipelineId, opp.stageId,
            stage == null ? null : stage.name, opp.expectedAmount, opp.currencyCode,
            opp.probability, opp.weightedAmount, opp.expectedCloseDate,
            opp.status == null ? null : opp.status.name(), opp.lostReasonCode,
            opp.ownerEmployeeId, ctx.employeeDisplay(opp.ownerEmployeeId), opp.branchId, opp.teamId,
            opp.sourceLeadId, opp.stageEnteredAt, opp.customFieldsData, opp.formVersion,
            opp.archivedAt, opp.createdAt, opp.updatedAt);
    }

    private static Map<String, Object> opportunitySummary(CrmOpportunity o) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.OPPORTUNITY_CODE, o.opportunityCode);
        map.put(CrmResponseKey.Json.NAME, o.name);
        map.put(CrmResponseKey.Json.EXPECTED_AMOUNT, o.expectedAmount);
        map.put(CrmResponseKey.Json.PROBABILITY, o.probability);
        map.put(CrmResponseKey.Json.WEIGHTED_AMOUNT, o.weightedAmount);
        return map;
    }
}
