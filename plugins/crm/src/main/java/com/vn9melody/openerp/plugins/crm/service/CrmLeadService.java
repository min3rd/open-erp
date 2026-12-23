package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateCheckResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateMatchDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.AssignLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ContactInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ConvertLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.CreateLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.DisqualifyLeadRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.DuplicateCheckRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ImportLeadsRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.ImportRowErrorDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadConversionResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadImportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.LeadListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.OpportunityInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmLeadDtos.UpdateLeadRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmCreditSnapshot;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipeline;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.enums.AccountStatus;
import com.vn9melody.openerp.plugins.crm.enums.ContactRole;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.CustomerType;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateScope;
import com.vn9melody.openerp.plugins.crm.enums.LeadSlaState;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.PipelineStageType;
import com.vn9melody.openerp.plugins.crm.enums.ReferrerType;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmCreditSnapshotRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Group B — Leads (DES-API §5.2): CRUD, duplicate WARN/BLOCK, routing/SLA,
 * referral validation + audit, import (all-or-nothing), assignment,
 * disqualification and 3-in-1 conversion (Account + Contact + Opportunity) in
 * one JTA transaction with lineage and events (no PII in payloads).
 */
@ApplicationScoped
public class CrmLeadService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "updated_at",
        "lead_code", "status", "sla_deadline_at");
    private static final List<String> SLA_STATES = List.of("ON_TRACK", "WARNING", "BREACHED",
        "RECLAIMED");
    private static final int MAX_IMPORT_ROWS = 500;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmReferrerService referrers;
    @Inject CrmDuplicateService duplicates;
    @Inject CrmFormSupport forms;
    @Inject CrmRoutingService routing;
    @Inject CrmSettingsService settingsService;
    @Inject CrmSlaService sla;
    @Inject CrmActivityService activityService;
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
    CrmCreditSnapshotRepository creditSnapshots;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineRepository pipelines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository stages;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record LeadFilter(String status, UUID ownerEmployeeId, UUID branchId, String sourceCode,
                             String slaState, String referrerType, UUID referrerEmployeeId,
                             UUID referrerAccountId, LocalDate createdFrom, LocalDate createdTo,
                             String q, int page, Integer size, String sort, String direction) {}

    // ------------------------------------------------------------------
    // List / get
    // ------------------------------------------------------------------

    public PageResult<LeadListItemDto> list(UUID tenantId, LeadFilter filter) {
        LeadFilter f = filter == null ? new LeadFilter(null, null, null, null, null, null, null,
            null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        LeadStatus status = CrmSupport.parseEnum(LeadStatus.class, f.status(), "status", null);
        ReferrerType referrerType = CrmSupport.parseEnum(ReferrerType.class, f.referrerType(),
            "referrer_type", null);
        final LeadSlaState slaFilter = resolveSlaFilter(f.slaState());
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            sla.evaluateLeads(tenantId, ctx.actorId());
            Instant now = Instant.now();
            String q = f.q() == null ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmLead> rows = new ArrayList<>();
            for (CrmLead lead : leads.find("tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (!dataScope.inScope(lead.ownerEmployeeId, lead.branchId, lead.teamId,
                    lead.createdBy)) {
                    continue;
                }
                if (status != null && lead.status != status) continue;
                if (f.ownerEmployeeId() != null && !f.ownerEmployeeId().equals(lead.ownerEmployeeId)) {
                    continue;
                }
                if (f.branchId() != null && !f.branchId().equals(lead.branchId)) continue;
                if (f.sourceCode() != null && !f.sourceCode().isBlank()
                    && (lead.sourceCode == null
                        || !lead.sourceCode.equalsIgnoreCase(f.sourceCode().trim()))) continue;
                if (referrerType != null && lead.referrerType != referrerType) continue;
                if (f.referrerEmployeeId() != null
                    && !f.referrerEmployeeId().equals(lead.referrerEmployeeId)) continue;
                if (f.referrerAccountId() != null
                    && !f.referrerAccountId().equals(lead.referrerAccountId)) continue;
                if (f.createdFrom() != null && (lead.createdAt == null
                    || lead.createdAt.atZone(java.time.ZoneOffset.UTC).toLocalDate()
                        .isBefore(f.createdFrom()))) continue;
                if (f.createdTo() != null && (lead.createdAt == null
                    || lead.createdAt.atZone(java.time.ZoneOffset.UTC).toLocalDate()
                        .isAfter(f.createdTo()))) continue;
                if (slaFilter != null && routing.slaState(lead, now) != slaFilter) continue;
                if (q != null && !q.isEmpty() && !matchesQuery(lead, q)) continue;
                rows.add(lead);
            }
            rows.sort(comparator(sort, direction));
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<LeadListItemDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(l -> toListItem(tenantId, l, now)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public LeadDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmLead lead = requireLead(tenantId, id);
            return toDetail(tenantId, lead);
        });
    }

    // ------------------------------------------------------------------
    // Create
    // ------------------------------------------------------------------

    public LeadDetailDto create(UUID tenantId, UUID actorId, CreateLeadRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
                CrmLead replay = findIdempotentLead(tenantId, "crm-lead-create",
                    req.idempotencyKey());
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
            }
            CrmLead lead = createInternal(tenantId, actorId, req, "CREATE");
            if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
                audit.recordProcessedEvent(tenantId, idempotencyEventId("crm-lead-create",
                    req.idempotencyKey()), "crm.lead.created", "crm", lead.id.toString(),
                    "CREATED");
            }
            return toDetail(tenantId, lead);
        });
    }

    private CrmLead createInternal(UUID tenantId, UUID actorId, CreateLeadRequest req,
                                   String reason) {
        String name = CrmSupport.requireText(req.name(), "name");
        CrmSupport.maxLength(name, 255, "name");
        String companyName = CrmSupport.maxLength(CrmSupport.trimToNull(req.companyName()), 255,
            "company_name");
        String phone = CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
        String email = CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
        String taxCode = CrmSupport.maxLength(CrmSupport.trimToNull(req.taxCode()), 32, "tax_code");
        String sourceCode = CrmSupport.maxLength(CrmSupport.trimToNull(req.sourceCode()), 64,
            "source_code");
        String industryCode = CrmSupport.maxLength(CrmSupport.trimToNull(req.industryCode()), 64,
            "industry_code");
        String phoneNormalized = CrmSupport.normalizePhone(phone);
        String emailNormalized = CrmSupport.normalizeEmail(email);
        String taxNormalized = CrmSupport.normalizeTaxCode(taxCode);
        LeadStatus status = CrmSupport.parseEnum(LeadStatus.class, req.status(), "status",
            LeadStatus.NEW);
        if (status == LeadStatus.CONVERTED) {
            throw CrmSupport.validation("status", "VALIDATION_INVALID", Map.of());
        }
        if (req.customFieldsData() != null && !req.customFieldsData().isNull()
            && !req.customFieldsData().isObject()) {
            throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
        }
        CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
            settingsService.findOrNull(tenantId));
        Instant now = Instant.now();

        // Duplicate check (WARN returns warnings, BLOCK throws 409 before any write)
        List<DuplicateMatchDto> warnings = duplicates.enforce(tenantId, phone, email, taxCode,
            DuplicateScope.LEAD, null, null);
        // Referral validation (400/403/422 before any write)
        CrmReferrerService.ReferrerData referrer = referrers.validate(tenantId, null,
            req.referrerType(), req.referrerEmployeeId(), req.referrerAccountId(),
            req.referrerName(), req.referrerPhone(), req.referrerNote());

        UUID ownerEmployeeId = req.ownerEmployeeId();
        UUID branchId = req.branchId();
        UUID teamId = req.teamId();
        Integer slaHours = settings.leadSlaHours;
        UUID routedRuleId = null;
        if (ownerEmployeeId != null) {
            validateAssignableEmployee(ownerEmployeeId);
            dataScope.requireEmployeeInScope(ownerEmployeeId);
        } else {
            CrmRoutingService.RouteResult route = routing.route(tenantId, branchId, teamId,
                sourceCode, settings.leadSlaHours);
            if (route.ownerEmployeeId() != null) {
                ownerEmployeeId = route.ownerEmployeeId();
                branchId = branchId != null ? branchId : route.branchId();
                teamId = teamId != null ? teamId : route.teamId();
                slaHours = route.slaHours();
                routedRuleId = route.ruleId();
            }
        }
        // No assignment rule matched: keep the lead owned by the active caller
        // employee so team/branch scopes and follow-up remain consistent.
        if (ownerEmployeeId == null) {
            UUID caller = dataScope.callerEmployeeId();
            if (caller != null) {
                var callerIdentity = ctx.findEmployee(caller);
                if (callerIdentity.isPresent()
                    && "ACTIVE".equalsIgnoreCase(callerIdentity.get().status())
                    && callerIdentity.get().exitDate() == null) {
                    ownerEmployeeId = caller;
                }
            }
        }
        if (branchId != null) {
            validateBranch(branchId);
        } else if (ownerEmployeeId != null) {
            var assignment = ctx.primaryAssignment(ownerEmployeeId);
            if (assignment != null && assignment.branchId() != null) {
                branchId = assignment.branchId();
            }
        }

        CrmLead lead = new CrmLead();
        lead.id = UUID.randomUUID();
        lead.tenantId = tenantId;
        lead.leadCode = nextLeadCode(tenantId);
        lead.name = name;
        lead.companyName = companyName;
        lead.taxCode = taxCode;
        lead.phone = phone;
        lead.phoneNormalized = phoneNormalized;
        lead.email = email;
        lead.emailNormalized = emailNormalized;
        lead.sourceCode = sourceCode;
        lead.industryCode = industryCode;
        applyReferrer(lead, referrer);
        lead.ownerEmployeeId = ownerEmployeeId;
        lead.branchId = branchId;
        lead.teamId = teamId;
        lead.status = status;
        lead.slaDeadlineAt = CrmRoutingService.slaDeadline(now, slaHours);
        lead.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
            ? null : req.customFieldsData();
        lead.formVersion = CrmSupport.trimToNull(req.formVersion());
        lead.createdBy = actorId;
        lead.createdAt = now;
        lead.updatedBy = actorId;
        lead.updatedAt = now;
        leads.persist(lead);

        if (referrer.type() != ReferrerType.NONE) {
            recordReferrerDiffs(tenantId, actorId, "LEAD", lead.id, null, referrer,
                "REFERRAL_" + reason);
        }
        if (routedRuleId != null) {
            audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "owner_employee_id", null,
                ownerEmployeeId, "ROUTING");
        }
        forms.captureSnapshot(tenantId, actorId, "CRM_LEAD", lead.id, lead.branchId,
            lead.customFieldsData, lead.formVersion);

        Map<String, Object> createdPayload = new LinkedHashMap<>();
        createdPayload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
        createdPayload.put(CrmResponseKey.Json.LEAD_CODE, lead.leadCode);
        createdPayload.put(CrmResponseKey.Json.STATUS, lead.status.name());
        createdPayload.put(CrmResponseKey.Json.SOURCE_CODE, lead.sourceCode);
        createdPayload.put(CrmResponseKey.Json.REFERRER_TYPE,
            lead.referrerType == null ? ReferrerType.NONE.name() : lead.referrerType.name());
        if (lead.ownerEmployeeId != null) {
            createdPayload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                lead.ownerEmployeeId.toString());
        }
        if (lead.branchId != null) {
            createdPayload.put(CrmResponseKey.Json.BRANCH_ID, lead.branchId.toString());
        }
        events.publish(tenantId, "crm.lead.created", "lead", lead.id.toString(), createdPayload,
            "crm-lead-created:" + lead.id);
        if (ownerEmployeeId != null) {
            Map<String, Object> assignedPayload = new LinkedHashMap<>();
            assignedPayload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
            assignedPayload.put(CrmResponseKey.Json.LEAD_CODE, lead.leadCode);
            assignedPayload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                ownerEmployeeId.toString());
            assignedPayload.put(CrmResponseKey.Json.BRANCH_ID,
                branchId == null ? null : branchId.toString());
            if (routedRuleId != null) {
                assignedPayload.put(CrmResponseKey.Json.RULE_ID, routedRuleId.toString());
            }
            events.publish(tenantId, "crm.lead.assigned", "lead", lead.id.toString(),
                assignedPayload, "crm-lead-assigned:" + lead.id);
        }
        return lead;
    }

    // ------------------------------------------------------------------
    // Update / archive
    // ------------------------------------------------------------------

    public LeadDetailDto update(UUID tenantId, UUID actorId, UUID id, UpdateLeadRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_UPDATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmLead lead = requireLead(tenantId, id);
            if (lead.status == LeadStatus.CONVERTED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_LEAD_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.LEAD_ID, id.toString()));
            }
            String newName = req.name() == null ? lead.name
                : CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255, "name");
            String newCompany = req.companyName() == null ? lead.companyName
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.companyName()), 255,
                    "company_name");
            String newTax = req.taxCode() == null ? lead.taxCode
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.taxCode()), 32, "tax_code");
            String newPhone = req.phone() == null ? lead.phone
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
            String newEmail = req.email() == null ? lead.email
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
            String newSource = req.sourceCode() == null ? lead.sourceCode
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.sourceCode()), 64,
                    "source_code");
            String newIndustry = req.industryCode() == null ? lead.industryCode
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.industryCode()), 64,
                    "industry_code");
            String newPhoneNorm = CrmSupport.normalizePhone(newPhone);
            String newEmailNorm = CrmSupport.normalizeEmail(newEmail);
            String newTaxNorm = CrmSupport.normalizeTaxCode(newTax);
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            UUID newOwner = req.ownerEmployeeId() == null ? lead.ownerEmployeeId
                : req.ownerEmployeeId();
            if (!Objects.equals(newOwner, lead.ownerEmployeeId)) {
                validateAssignableEmployee(newOwner);
                dataScope.requireEmployeeInScope(newOwner);
            }
            UUID newBranch = req.branchId() == null ? lead.branchId : req.branchId();
            if (!Objects.equals(newBranch, lead.branchId) && newBranch != null) {
                validateBranch(newBranch);
            }
            UUID newTeam = req.teamId() == null ? lead.teamId : req.teamId();

            boolean duplicateRelevant = (req.phone() != null
                && !Objects.equals(newPhoneNorm, lead.phoneNormalized))
                || (req.email() != null && !Objects.equals(newEmailNorm, lead.emailNormalized))
                || (req.taxCode() != null
                    && !Objects.equals(newTaxNorm, CrmSupport.normalizeTaxCode(lead.taxCode)));
            if (duplicateRelevant) {
                duplicates.enforce(tenantId, newPhone, newEmail, newTax, DuplicateScope.LEAD,
                    "LEAD", lead.id);
            }
            CrmReferrerService.ReferrerData newReferrer = null;
            if (req.referrerType() != null) {
                newReferrer = referrers.validate(tenantId, null, req.referrerType(),
                    req.referrerEmployeeId(), req.referrerAccountId(), req.referrerName(),
                    req.referrerPhone(), req.referrerNote());
            }
            CrmReferrerService.ReferrerData oldReferrer = currentReferrer(lead);
            List<CrmAuditService.Change> changes = new ArrayList<>();
            changes.add(new CrmAuditService.Change("name", lead.name, newName));
            changes.add(new CrmAuditService.Change("company_name", lead.companyName, newCompany));
            changes.add(new CrmAuditService.Change("tax_code", lead.taxCode, newTax));
            changes.add(new CrmAuditService.Change("phone", lead.phone, newPhone));
            changes.add(new CrmAuditService.Change("email", lead.email, newEmail));
            changes.add(new CrmAuditService.Change("source_code", lead.sourceCode, newSource));
            changes.add(new CrmAuditService.Change("industry_code", lead.industryCode, newIndustry));
            changes.add(new CrmAuditService.Change("owner_employee_id", lead.ownerEmployeeId,
                newOwner));
            changes.add(new CrmAuditService.Change("branch_id", lead.branchId, newBranch));
            changes.add(new CrmAuditService.Change("team_id", lead.teamId, newTeam));
            changes.add(new CrmAuditService.Change("custom_fields_data", lead.customFieldsData,
                req.customFieldsData() == null ? lead.customFieldsData : req.customFieldsData()));
            changes.add(new CrmAuditService.Change("form_version", lead.formVersion,
                req.formVersion() == null ? lead.formVersion
                    : CrmSupport.trimToNull(req.formVersion())));

            lead.name = newName;
            lead.companyName = newCompany;
            lead.taxCode = newTax;
            lead.phone = newPhone;
            lead.phoneNormalized = newPhoneNorm;
            lead.email = newEmail;
            lead.emailNormalized = newEmailNorm;
            lead.sourceCode = newSource;
            lead.industryCode = newIndustry;
            lead.ownerEmployeeId = newOwner;
            lead.branchId = newBranch;
            lead.teamId = newTeam;
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                lead.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                lead.formVersion = CrmSupport.trimToNull(req.formVersion());
            }
            if (newReferrer != null) {
                applyReferrer(lead, newReferrer);
                recordReferrerDiffs(tenantId, actorId, "LEAD", lead.id, oldReferrer, newReferrer,
                    "REFERRAL_UPDATE");
            }
            lead.updatedBy = actorId;
            lead.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "LEAD", lead.id, "LEAD_UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_LEAD", lead.id, lead.branchId,
                lead.customFieldsData, lead.formVersion);
            return toDetail(tenantId, lead);
        });
    }

    public DeletedDto archive(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_ARCHIVE");
            CrmLead lead = requireLead(tenantId, id);
            if (lead.archivedAt == null) {
                Instant now = Instant.now();
                lead.archivedAt = now;
                lead.updatedBy = actorId;
                lead.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "archived_at", null, now,
                    "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Duplicate check / import
    // ------------------------------------------------------------------

    public DuplicateCheckResultDto duplicateCheck(UUID tenantId, DuplicateCheckRequest req) {
        DuplicateCheckRequest r = req == null ? new DuplicateCheckRequest(null, null, null, null)
            : req;
        return tx.run(tenantId, () -> duplicates.check(tenantId, r.phone(), r.email(), r.taxCode(),
            r.scope()));
    }

    public LeadImportResultDto importLeads(UUID tenantId, UUID actorId, ImportLeadsRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_IMPORT");
            if (req == null || req.rows() == null || req.rows().isEmpty()) {
                throw CrmSupport.validation("rows", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.rows().size() > MAX_IMPORT_ROWS) {
                throw CrmSupport.validation("rows", "VALIDATION_MAX_LENGTH",
                    Map.of("max", MAX_IMPORT_ROWS));
            }
            String idem = CrmSupport.requireText(req.idempotencyKey(), "idempotency_key");
            UUID eventId = idempotencyEventId("crm-lead-import", idem);
            if (processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId, eventId)
                .firstResult() != null) {
                return new LeadImportResultDto(0, req.rows().size(), List.of());
            }
            List<ImportRowErrorDto> rowErrors = new ArrayList<>();
            List<ApiFieldError> fieldErrors = new ArrayList<>();
            int rowNo = 0;
            for (CreateLeadRequest row : req.rows()) {
                rowNo++;
                if (row == null) {
                    rowErrors.add(new ImportRowErrorDto(rowNo, "row", "VALIDATION_REQUIRED",
                        Map.of("row", rowNo)));
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(CrmResponseKey.Json.ROW, rowNo);
                    params.put(CrmResponseKey.Json.FIELD, "row");
                    fieldErrors.add(new ApiFieldError("row", "VALIDATION_REQUIRED", params));
                    continue;
                }
                try {
                    createInternal(tenantId, actorId, row, "IMPORT");
                } catch (ApiException e) {
                    ApiFieldError first = e.getErrors().isEmpty() ? null : e.getErrors().get(0);
                    String field = first != null ? first.getField()
                        : String.valueOf(e.getParams().getOrDefault(
                            CrmResponseKey.Json.FIELD, "row"));
                    String code = first != null ? first.getCode() : e.getCode();
                    Map<String, Object> detail = new LinkedHashMap<>();
                    detail.put("row", rowNo);
                    if (first != null && first.getParams() != null) {
                        detail.putAll(first.getParams());
                    }
                    rowErrors.add(new ImportRowErrorDto(rowNo, field, code, detail));
                    Map<String, Object> params = new LinkedHashMap<>(detail);
                    params.put("error_code", e.getCode());
                    fieldErrors.add(new ApiFieldError(field, code, params));
                }
            }
            if (!rowErrors.isEmpty()) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.ROW, rowErrors.get(0).row());
                params.put(CrmResponseKey.Json.COUNT, rowErrors.size());
                throw CrmSupport.errors(422, CrmErrorCode.CRM_IMPORT_ROW_INVALID,
                    "One or more import rows are invalid", params, fieldErrors);
            }
            audit.recordProcessedEvent(tenantId, eventId, "crm.lead.imported", "crm", null,
                "CREATED");
            return new LeadImportResultDto(req.rows().size(), 0, List.of());
        });
    }

    // ------------------------------------------------------------------
    // Assign / disqualify / convert
    // ------------------------------------------------------------------

    public LeadDetailDto assign(UUID tenantId, UUID actorId, UUID id, AssignLeadRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_ASSIGN");
            if (req == null || req.ownerEmployeeId() == null) {
                throw CrmSupport.validation("owner_employee_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmLead lead = requireLead(tenantId, id);
            if (lead.status == LeadStatus.CONVERTED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_LEAD_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.LEAD_ID, id.toString()));
            }
            validateAssignableEmployee(req.ownerEmployeeId());
            dataScope.requireEmployeeInScope(req.ownerEmployeeId());
            UUID newBranch = req.branchId() != null ? req.branchId() : lead.branchId;
            if (req.branchId() != null) {
                validateBranch(req.branchId());
            }
            UUID oldOwner = lead.ownerEmployeeId;
            UUID oldBranch = lead.branchId;
            lead.ownerEmployeeId = req.ownerEmployeeId();
            lead.branchId = newBranch;
            lead.updatedBy = actorId;
            lead.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "LEAD", lead.id, "owner_employee_id",
                oldOwner, lead.ownerEmployeeId, "ASSIGN");
            audit.recordDiffIfChanged(tenantId, actorId, "LEAD", lead.id, "branch_id", oldBranch,
                lead.branchId, "ASSIGN");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
            payload.put(CrmResponseKey.Json.LEAD_CODE, lead.leadCode);
            payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                lead.ownerEmployeeId.toString());
            payload.put(CrmResponseKey.Json.BRANCH_ID,
                lead.branchId == null ? null : lead.branchId.toString());
            events.publish(tenantId, "crm.lead.assigned", "lead", lead.id.toString(), payload,
                "crm-lead-assigned:" + lead.id + ":" + lead.updatedAt);
            return toDetail(tenantId, lead);
        });
    }

    public LeadDetailDto disqualify(UUID tenantId, UUID actorId, UUID id,
                                    DisqualifyLeadRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_DISQUALIFY");
            CrmLead lead = requireLead(tenantId, id);
            if (lead.status == LeadStatus.CONVERTED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_LEAD_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.LEAD_ID, id.toString()));
            }
            String reasonCode = req == null ? null
                : CrmSupport.requireText(req.lostReasonCode(), "lost_reason_code");
            String note = req == null ? null : CrmSupport.trimToNull(req.note());
            LeadStatus oldStatus = lead.status;
            String oldReason = lead.lostReasonCode;
            lead.status = LeadStatus.UNQUALIFIED;
            lead.lostReasonCode = reasonCode;
            lead.updatedBy = actorId;
            lead.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "LEAD", lead.id, "status", oldStatus,
                lead.status, "DISQUALIFY");
            audit.recordDiffIfChanged(tenantId, actorId, "LEAD", lead.id, "lost_reason_code",
                oldReason, reasonCode, "DISQUALIFY");
            if (note != null) {
                audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "disqualify_note", null, note,
                    "DISQUALIFY");
            }
            return toDetail(tenantId, lead);
        });
    }

    public LeadConversionResultDto convert(UUID tenantId, UUID actorId, UUID id,
                                           ConvertLeadRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_CONVERT");
            ConvertLeadRequest r = req == null
                ? new ConvertLeadRequest(null, null, null, null, null, null) : req;
            CrmLead lead = requireLead(tenantId, id);
            String mode = r.mode() == null || r.mode().isBlank() ? "CREATE_ACCOUNT"
                : r.mode().trim().toUpperCase(Locale.ROOT);
            if (!"CREATE_ACCOUNT".equals(mode) && !"MERGE_ACCOUNT".equals(mode)) {
                throw CrmSupport.invalidEnum("mode", List.of("CREATE_ACCOUNT", "MERGE_ACCOUNT"));
            }
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null) {
                UUID eventId = idempotencyEventId("crm-lead-convert", idem);
                CrmProcessedEvent existing = processedEvents.find(
                    "tenantId = ?1 and eventId = ?2", tenantId, eventId).firstResult();
                if (existing != null && lead.status == LeadStatus.CONVERTED) {
                    return new LeadConversionResultDto(lead.id, lead.convertedAccountId,
                        lead.convertedContactId, lead.convertedOpportunityId, mode,
                        lead.convertedAt);
                }
            }
            if (lead.status == LeadStatus.CONVERTED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_LEAD_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.LEAD_ID, id.toString()));
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            Instant now = Instant.now();
            CrmAccount account;
            boolean accountCreated = false;
            if ("MERGE_ACCOUNT".equals(mode)) {
                if (r.accountId() == null) {
                    throw CrmSupport.validation("account_id", "VALIDATION_REQUIRED", Map.of());
                }
                account = accounts.find("tenantId = ?1 and id = ?2", tenantId, r.accountId())
                    .firstResult();
                if (account == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.ACCOUNT_ID, r.accountId().toString()));
                }
                dataScope.requireInScope(dataScope.inScope(account.ownerEmployeeId,
                        account.branchId, account.teamId, account.createdBy),
                    CrmErrorCode.CRM_ACCOUNT_NOT_FOUND, CrmResponseKey.Json.ACCOUNT_ID,
                    account.id);
                if (account.archivedAt != null || account.mergedIntoAccountId != null) {
                    throw CrmSupport.conflict(CrmErrorCode.CRM_ACCOUNT_MERGE_INVALID,
                        Map.of(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString()));
                }
            } else {
                duplicates.enforce(tenantId, lead.phone, lead.email, lead.taxCode,
                    DuplicateScope.ACCOUNT, null, null);
                account = new CrmAccount();
                account.id = UUID.randomUUID();
                account.tenantId = tenantId;
                account.accountCode = nextAccountCode(tenantId);
                account.name = lead.companyName != null && !lead.companyName.isBlank()
                    ? lead.companyName : lead.name;
                account.customerType = CustomerType.B2B;
                account.taxCode = lead.taxCode;
                account.phone = lead.phone;
                account.email = lead.email;
                account.creditLimit = CrmSupport.money(BigDecimal.ZERO);
                account.creditLimitUnlimited = false;
                account.creditLimitPending = null;
                applyReferrer(account, currentReferrer(lead));
                account.ownerEmployeeId = lead.ownerEmployeeId;
                account.branchId = lead.branchId;
                account.teamId = lead.teamId;
                account.currencyCode = settings.currencyCode == null ? "VND"
                    : settings.currencyCode;
                account.status = AccountStatus.ACTIVE;
                account.createdBy = actorId;
                account.createdAt = now;
                account.updatedBy = actorId;
                account.updatedAt = now;
                accounts.persist(account);
                accountCreated = true;
                CrmCreditSnapshot snapshot = defaultCreditSnapshot(tenantId, account, actorId, now);
                creditSnapshots.persist(snapshot);
                if (account.referrerType != null && account.referrerType != ReferrerType.NONE) {
                    recordReferrerDiffs(tenantId, actorId, "ACCOUNT", account.id, null,
                        currentReferrer(account), "REFERRAL_CONVERT_COPY");
                }
                audit.recordLineage(tenantId, actorId, "LEAD", lead.id, "ACCOUNT", account.id,
                    LineageRelation.CONVERTED_TO);
            }
            if (!accountCreated) {
                // MERGE_ACCOUNT: keep existing referrer; only fill when missing
                CrmReferrerService.ReferrerData leadRef = currentReferrer(lead);
                if ((account.referrerType == null || account.referrerType == ReferrerType.NONE)
                    && leadRef.type() != ReferrerType.NONE) {
                    CrmReferrerService.ReferrerData before = currentReferrer(account);
                    applyReferrer(account, leadRef);
                    account.updatedBy = actorId;
                    account.updatedAt = now;
                    recordReferrerDiffs(tenantId, actorId, "ACCOUNT", account.id, before, leadRef,
                        "REFERRAL_CONVERT_FILL");
                }
                audit.recordLineage(tenantId, actorId, "LEAD", lead.id, "ACCOUNT", account.id,
                    LineageRelation.CONVERTED_TO);
            }

            // Contact
            ContactInput contactInput = r.contact();
            CrmContact contact = new CrmContact();
            contact.id = UUID.randomUUID();
            contact.tenantId = tenantId;
            contact.accountId = account.id;
            contact.fullName = CrmSupport.requireText(contactInput != null
                ? contactInput.fullName() : lead.name, "contact.full_name");
            CrmSupport.maxLength(contact.fullName, 255, "contact.full_name");
            contact.title = contactInput == null ? null
                : CrmSupport.maxLength(CrmSupport.trimToNull(contactInput.title()), 128,
                    "contact.title");
            contact.email = contactInput != null && CrmSupport.trimToNull(contactInput.email()) != null
                ? CrmSupport.trimToNull(contactInput.email()) : lead.email;
            contact.phone = contactInput != null && CrmSupport.trimToNull(contactInput.phone()) != null
                ? CrmSupport.trimToNull(contactInput.phone()) : lead.phone;
            contact.role = CrmSupport.parseEnum(ContactRole.class,
                contactInput == null ? null : contactInput.role(), "contact.role", ContactRole.OTHER);
            contact.isPrimary = contactInput == null || contactInput.isPrimary() == null
                ? Boolean.TRUE : contactInput.isPrimary();
            contact.isActive = Boolean.TRUE;
            contact.createdBy = actorId;
            contact.createdAt = now;
            contact.updatedBy = actorId;
            contact.updatedAt = now;
            contacts.persist(contact);
            audit.recordLineage(tenantId, actorId, "LEAD", lead.id, "CONTACT", contact.id,
                LineageRelation.CONVERTED_TO);

            // Opportunity
            CrmOpportunity opportunity = null;
            boolean createOpportunity = r.createOpportunity() == null || r.createOpportunity();
            if (createOpportunity) {
                OpportunityInput input = r.opportunity() == null
                    ? new OpportunityInput(null, null, null, null, null, null, null, null)
                    : r.opportunity();
                CrmPipeline pipeline = resolvePipeline(tenantId, input.pipelineId());
                if (pipeline == null) {
                    throw CrmSupport.validation("opportunity.pipeline_id", "VALIDATION_REQUIRED",
                        Map.of());
                }
                CrmPipelineStage stage = resolveStage(tenantId, pipeline.id, input.stageId());
                if (stage == null) {
                    throw CrmSupport.validation("opportunity.stage_id", "VALIDATION_REQUIRED",
                        Map.of());
                }
                String oppName = CrmSupport.trimToNull(input.name()) != null ? input.name().trim()
                    : (lead.companyName != null ? lead.companyName : lead.name) + " - "
                        + pipeline.name;
                CrmSupport.maxLength(oppName, 255, "opportunity.name");
                BigDecimal expected = input.expectedAmount() == null ? BigDecimal.ZERO
                    : CrmSupport.money(input.expectedAmount());
                if (expected.signum() < 0) {
                    throw CrmSupport.validation("opportunity.expected_amount", "VALIDATION_MIN_VALUE",
                        Map.of("min", 0));
                }
                BigDecimal probability = input.probability() != null ? CrmSupport.rate(input.probability())
                    : CrmSupport.rate(stage.winProbability == null ? BigDecimal.ZERO
                        : stage.winProbability);
                validateProbability(probability, "opportunity.probability");
                UUID oppOwner = input.ownerEmployeeId() != null ? input.ownerEmployeeId()
                    : lead.ownerEmployeeId;
                if (oppOwner != null) {
                    validateAssignableEmployee(oppOwner);
                }
                opportunity = new CrmOpportunity();
                opportunity.id = UUID.randomUUID();
                opportunity.tenantId = tenantId;
                opportunity.opportunityCode = nextOpportunityCode(tenantId);
                opportunity.accountId = account.id;
                opportunity.contactId = contact.id;
                opportunity.pipelineId = pipeline.id;
                opportunity.stageId = stage.id;
                opportunity.name = oppName;
                opportunity.expectedAmount = expected;
                opportunity.currencyCode = input.currencyCode() != null
                    && !input.currencyCode().isBlank()
                    ? input.currencyCode().trim().toUpperCase(Locale.ROOT)
                    : account.currencyCode;
                opportunity.probability = probability;
                opportunity.weightedAmount = weighted(expected, probability);
                opportunity.expectedCloseDate = input.expectedCloseDate();
                opportunity.status = OpportunityStatus.OPEN;
                opportunity.ownerEmployeeId = oppOwner;
                opportunity.branchId = lead.branchId;
                opportunity.teamId = lead.teamId;
                opportunity.sourceLeadId = lead.id;
                opportunity.stageEnteredAt = now;
                opportunity.createdBy = actorId;
                opportunity.createdAt = now;
                opportunity.updatedBy = actorId;
                opportunity.updatedAt = now;
                checkGuardrails(stage, opportunity);
                opportunities.persist(opportunity);
                audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opportunity.id, "stage_id",
                    null, stage.id, "CREATE");
                audit.recordLineage(tenantId, actorId, "LEAD", lead.id, "OPPORTUNITY",
                    opportunity.id, LineageRelation.CONVERTED_TO);
                audit.recordLineage(tenantId, actorId, "ACCOUNT", account.id, "OPPORTUNITY",
                    opportunity.id, LineageRelation.QUOTED_TO);
            }

            // Move lead activities to the account timeline
            for (CrmActivity activity : activities.find(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3", tenantId,
                    CrmEntityType.LEAD, lead.id).list()) {
                activity.entityType = CrmEntityType.ACCOUNT;
                activity.entityId = account.id;
            }

            LeadStatus oldStatus = lead.status;
            lead.status = LeadStatus.CONVERTED;
            lead.convertedAccountId = account.id;
            lead.convertedContactId = contact.id;
            lead.convertedOpportunityId = opportunity == null ? null : opportunity.id;
            lead.convertedAt = now;
            lead.updatedBy = actorId;
            lead.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "status", oldStatus,
                LeadStatus.CONVERTED, "CONVERT");
            audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "converted_account_id", null,
                account.id, "CONVERT");
            audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "converted_contact_id", null,
                contact.id, "CONVERT");
            if (opportunity != null) {
                audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "converted_opportunity_id",
                    null, opportunity.id, "CONVERT");
            }
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, idempotencyEventId("crm-lead-convert", idem),
                    "crm.lead.converted", "crm", lead.id.toString(), "CONVERTED");
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
            payload.put(CrmResponseKey.Json.LEAD_CODE, lead.leadCode);
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
            payload.put(CrmResponseKey.Json.CONTACT_ID, contact.id.toString());
            payload.put(CrmResponseKey.Json.OPPORTUNITY_ID,
                opportunity == null ? null : opportunity.id.toString());
            payload.put(CrmResponseKey.Json.MODE, mode);
            events.publish(tenantId, "crm.lead.converted", "lead", lead.id.toString(), payload,
                "crm-lead-converted:" + lead.id);
            return new LeadConversionResultDto(lead.id, account.id, contact.id,
                opportunity == null ? null : opportunity.id, mode, now);
        });
    }

    // ------------------------------------------------------------------
    // Lead activities
    // ------------------------------------------------------------------

    public PageResult<ActivityDto> activities(UUID tenantId, UUID actorId, UUID leadId,
                                              int page, Integer size, String sort,
                                              String direction, String activityType,
                                              LocalDate from, LocalDate to, String q) {
        return tx.run(tenantId, () -> {
            requireLead(tenantId, leadId);
            return activityService.listForEntity(tenantId, CrmEntityType.LEAD, leadId, page, size,
                sort, direction, activityType, from, to, q);
        });
    }

    public ActivityDto createActivity(UUID tenantId, UUID actorId, UUID leadId,
                                      CreateActivityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("LEAD_ACTIVITY_CREATE");
            CrmLead lead = requireLead(tenantId, leadId);
            if (req != null && req.entityType() != null && !req.entityType().isBlank()
                && !"LEAD".equalsIgnoreCase(req.entityType().trim())) {
                throw CrmSupport.validation("entity_type", "VALIDATION_INVALID", Map.of());
            }
            ActivityDto dto = activityService.createForEntity(tenantId, actorId,
                CrmEntityType.LEAD, lead.id, req);
            boolean contactActivity = dto.activityType() != null
                && !"NOTE".equals(dto.activityType()) && !"SYSTEM".equals(dto.activityType())
                && !"STATUS_CHANGE".equals(dto.activityType());
            if (contactActivity && lead.firstContactAt == null) {
                Instant now = Instant.now();
                lead.firstContactAt = now;
                lead.updatedBy = actorId;
                lead.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "LEAD", lead.id, "first_contact_at", null, now,
                    "FIRST_CONTACT");
            }
            return dto;
        });
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    private CrmLead requireLead(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_LEAD_NOT_FOUND, Map.of());
        }
        CrmLead lead = leads.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
        if (lead == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_LEAD_NOT_FOUND,
                Map.of(CrmResponseKey.Json.LEAD_ID, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(lead.ownerEmployeeId, lead.branchId,
                lead.teamId, lead.createdBy), CrmErrorCode.CRM_LEAD_NOT_FOUND,
            CrmResponseKey.Json.LEAD_ID, id);
        return lead;
    }

    private LeadListItemDto toListItem(UUID tenantId, CrmLead lead, Instant now) {
        CrmReferrerService.ReferrerDisplay display = referrers.display(tenantId, lead.referrerType,
            lead.referrerEmployeeId, lead.referrerAccountId, lead.referrerName);
        return new LeadListItemDto(lead.id, lead.leadCode, lead.name, lead.companyName, lead.phone,
            lead.email, lead.taxCode, lead.sourceCode, lead.ownerEmployeeId,
            ctx.employeeDisplay(lead.ownerEmployeeId), lead.branchId,
            ctx.branchDisplay(lead.branchId), lead.status == null ? null : lead.status.name(),
            lead.slaDeadlineAt, routing.slaState(lead, now).name(),
            lead.referrerType == null ? null : lead.referrerType.name(),
            lead.referrerEmployeeId, lead.referrerAccountId, lead.referrerName,
            lead.referrerPhone, lead.referrerNote, display.display(), display.active(),
            lead.createdAt, lead.updatedAt);
    }

    private LeadDetailDto toDetail(UUID tenantId, CrmLead lead) {
        CrmReferrerService.ReferrerDisplay display = referrers.display(tenantId, lead.referrerType,
            lead.referrerEmployeeId, lead.referrerAccountId, lead.referrerName);
        List<DuplicateMatchDto> warnings = List.of();
        try {
            warnings = duplicates.check(tenantId, lead.phone, lead.email, lead.taxCode,
                    DuplicateScope.LEAD.name()).matches().stream()
                .filter(m -> !("LEAD".equals(m.entityType()) && lead.id.equals(m.entityId())))
                .toList();
        } catch (ApiException ignored) {
            // detail must remain readable even if duplicate rules changed
        }
        return new LeadDetailDto(lead.id, lead.leadCode, lead.name, lead.companyName, lead.taxCode,
            lead.phone, lead.phoneNormalized, lead.email, lead.emailNormalized, lead.sourceCode,
            lead.industryCode, lead.referrerType == null ? null : lead.referrerType.name(),
            lead.referrerEmployeeId, lead.referrerAccountId, lead.referrerName,
            lead.referrerPhone, lead.referrerNote, display.display(), display.active(),
            lead.ownerEmployeeId, ctx.employeeDisplay(lead.ownerEmployeeId), lead.branchId,
            ctx.branchDisplay(lead.branchId), lead.teamId,
            lead.status == null ? null : lead.status.name(), lead.firstContactAt,
            lead.slaDeadlineAt, routing.slaState(lead, Instant.now()).name(), lead.reclaimAt,
            lead.lostReasonCode, lead.convertedAccountId, lead.convertedContactId,
            lead.convertedOpportunityId, lead.convertedAt, lead.customFieldsData,
            lead.formVersion, lead.archivedAt, warnings, lead.createdAt, lead.updatedAt);
    }

    private static LeadSlaState resolveSlaFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!SLA_STATES.contains(normalized)) {
            throw CrmSupport.invalidEnum("sla_state", SLA_STATES);
        }
        return LeadSlaState.valueOf(normalized);
    }

    private static boolean matchesQuery(CrmLead lead, String q) {
        return contains(lead.name, q) || contains(lead.companyName, q)
            || contains(lead.leadCode, q) || contains(lead.phone, q)
            || contains(lead.phoneNormalized, q) || contains(lead.email, q)
            || contains(lead.emailNormalized, q);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private static Comparator<CrmLead> comparator(String sort, String direction) {
        Comparator<CrmLead> cmp = switch (sort) {
            case "updated_at" -> Comparator.comparing(l -> l.updatedAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
            case "lead_code" -> Comparator.comparing(l -> l.leadCode,
                Comparator.nullsLast(Comparator.naturalOrder()));
            case "status" -> Comparator.comparing(l -> l.status == null ? "" : l.status.name());
            case "sla_deadline_at" -> Comparator.comparing(l -> l.slaDeadlineAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(l -> l.createdAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
        };
        return "asc".equals(direction) ? cmp : cmp.reversed();
    }

    private void validateAssignableEmployee(UUID employeeId) {
        EmployeeIdentityView employee = ctx.findEmployee(employeeId).orElse(null);
        if (employee == null || !"ACTIVE".equalsIgnoreCase(employee.status())
            || employee.exitDate() != null) {
            throw CrmSupport.validation("owner_employee_id", "CRM_EMPLOYEE_NOT_FOUND",
                Map.of("employee_id", employeeId.toString()));
        }
    }

    private void validateBranch(UUID branchId) {
        if (ctx.findBranch(branchId).isEmpty()) {
            throw CrmSupport.validation("branch_id", "CRM_BRANCH_NOT_FOUND",
                Map.of("branch_id", branchId.toString()));
        }
    }

    private String nextLeadCode(UUID tenantId) {
        long n = leads.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String code = String.format("LEAD-%05d", n);
            if (leads.count("tenantId = ?1 and leadCode = ?2", tenantId, code) == 0) {
                return code;
            }
        }
    }

    private String nextAccountCode(UUID tenantId) {
        long n = accounts.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String code = String.format("ACC-%05d", n);
            if (accounts.count("tenantId = ?1 and accountCode = ?2", tenantId, code) == 0) {
                return code;
            }
        }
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

    private CrmPipelineStage resolveStage(UUID tenantId, UUID pipelineId, UUID stageId) {
        if (stageId != null) {
            return stages.find("tenantId = ?1 and pipelineId = ?2 and id = ?3 and isActive = true",
                tenantId, pipelineId, stageId).firstResult();
        }
        List<CrmPipelineStage> openStages = stages.find(
            "tenantId = ?1 and pipelineId = ?2 and isActive = true and stageType = ?3 "
                + "order by sortOrder asc, code asc", tenantId, pipelineId,
            PipelineStageType.OPEN).list();
        if (!openStages.isEmpty()) {
            return openStages.get(0);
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

    public static BigDecimal weighted(BigDecimal expectedAmount, BigDecimal probability) {
        BigDecimal expected = CrmSupport.nz(expectedAmount);
        BigDecimal prob = CrmSupport.nz(probability);
        return expected.multiply(prob).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private static void checkGuardrails(CrmPipelineStage stage, CrmOpportunity opportunity) {
        if (stage.guardrails == null || !stage.guardrails.isObject()) {
            return;
        }
        JsonNode required = stage.guardrails.get(CrmResponseKey.Json.REQUIRED_FIELDS);
        if (required == null || !required.isArray()) {
            return;
        }
        List<ApiFieldError> errors = new ArrayList<>();
        for (JsonNode field : required) {
            String name = field.asText(null);
            if (name == null || name.isBlank()) {
                continue;
            }
            boolean present = switch (name) {
                case "expected_amount" -> opportunity.expectedAmount != null
                    && opportunity.expectedAmount.signum() > 0;
                case "expected_close_date" -> opportunity.expectedCloseDate != null;
                case "account_id" -> opportunity.accountId != null;
                case "contact_id" -> opportunity.contactId != null;
                case "owner_employee_id" -> opportunity.ownerEmployeeId != null;
                case "probability" -> opportunity.probability != null;
                default -> true;
            };
            if (!present) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.FIELD, name);
                params.put(CrmResponseKey.Json.STAGE_ID, stage.id.toString());
                errors.add(new ApiFieldError(name, CrmErrorCode.CRM_GUARDRAIL_REQUIRED, params));
            }
        }
        if (!errors.isEmpty()) {
            throw CrmSupport.unprocessableErrors(CrmErrorCode.CRM_STAGE_GUARDRAIL_VIOLATION,
                "Stage guardrails are not satisfied", Map.of(
                    CrmResponseKey.Json.STAGE_ID, stage.id.toString()), errors);
        }
    }

    private static CrmCreditSnapshot defaultCreditSnapshot(UUID tenantId, CrmAccount account,
                                                           UUID actorId, Instant now) {
        CrmCreditSnapshot snapshot = new CrmCreditSnapshot();
        snapshot.id = UUID.randomUUID();
        snapshot.tenantId = tenantId;
        snapshot.accountId = account.id;
        snapshot.creditLimit = account.creditLimit == null ? CrmSupport.money(BigDecimal.ZERO)
            : account.creditLimit;
        snapshot.creditLimitUnlimited = account.creditLimitUnlimited == null
            ? Boolean.FALSE : account.creditLimitUnlimited;
        snapshot.openReceivable = CrmSupport.money(BigDecimal.ZERO);
        snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
        snapshot.remainingCredit = Boolean.TRUE.equals(snapshot.creditLimitUnlimited) ? null
            : CrmSupport.money(snapshot.creditLimit);
        snapshot.currencyCode = account.currencyCode;
        snapshot.asOf = now;
        snapshot.createdBy = actorId;
        snapshot.createdAt = now;
        snapshot.updatedBy = actorId;
        snapshot.updatedAt = now;
        return snapshot;
    }

    // ------------------------------------------------------------------
    // Referral helpers
    // ------------------------------------------------------------------

    public static CrmReferrerService.ReferrerData currentReferrer(CrmLead lead) {
        return new CrmReferrerService.ReferrerData(
            lead.referrerType == null ? ReferrerType.NONE : lead.referrerType,
            lead.referrerEmployeeId, lead.referrerAccountId, lead.referrerName,
            lead.referrerPhone, lead.referrerNote);
    }

    public static CrmReferrerService.ReferrerData currentReferrer(CrmAccount account) {
        return new CrmReferrerService.ReferrerData(
            account.referrerType == null ? ReferrerType.NONE : account.referrerType,
            account.referrerEmployeeId, account.referrerAccountId, account.referrerName,
            account.referrerPhone, account.referrerNote);
    }

    public static void applyReferrer(CrmLead lead, CrmReferrerService.ReferrerData ref) {
        lead.referrerType = ref.type();
        lead.referrerEmployeeId = ref.employeeId();
        lead.referrerAccountId = ref.accountId();
        lead.referrerName = ref.name();
        lead.referrerPhone = ref.phone();
        lead.referrerNote = ref.note();
    }

    public static void applyReferrer(CrmAccount account, CrmReferrerService.ReferrerData ref) {
        account.referrerType = ref.type();
        account.referrerEmployeeId = ref.employeeId();
        account.referrerAccountId = ref.accountId();
        account.referrerName = ref.name();
        account.referrerPhone = ref.phone();
        account.referrerNote = ref.note();
    }

    private void recordReferrerDiffs(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                                     CrmReferrerService.ReferrerData before,
                                     CrmReferrerService.ReferrerData after, String reason) {
        CrmReferrerService.ReferrerData old = before == null
            ? new CrmReferrerService.ReferrerData(ReferrerType.NONE, null, null, null, null, null)
            : before;
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_type",
            old.type() == null ? null : old.type().name(),
            after.type() == null ? null : after.type().name(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_employee_id",
            old.employeeId(), after.employeeId(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_account_id",
            old.accountId(), after.accountId(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_name",
            old.name(), after.name(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_phone",
            old.phone(), after.phone(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, entityType, entityId, "referrer_note",
            old.note(), after.note(), reason);
    }

    private CrmLead findIdempotentLead(UUID tenantId, String prefix, String key) {
        UUID eventId = idempotencyEventId(prefix, key);
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            eventId).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            UUID leadId = UUID.fromString(event.aggregateId);
            return leads.find("tenantId = ?1 and id = ?2", tenantId, leadId).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static UUID idempotencyEventId(String prefix, String key) {
        return UUID.nameUUIDFromBytes((prefix + ":" + key).getBytes(StandardCharsets.UTF_8));
    }
}
