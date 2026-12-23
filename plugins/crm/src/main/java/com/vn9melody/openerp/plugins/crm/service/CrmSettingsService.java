package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateAssignmentRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateDuplicateRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateSlaPolicyRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CrmTenantSettingsDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.DuplicateRuleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.LeadAssignmentRuleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.SlaPolicyDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateAssignmentRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateDuplicateRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateSettingsRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateSlaPolicyRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmDuplicateRule;
import com.vn9melody.openerp.plugins.crm.entity.CrmLeadAssignmentRule;
import com.vn9melody.openerp.plugins.crm.entity.CrmSlaPolicy;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.enums.AssignmentStrategy;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateField;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateMode;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateScope;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
import com.vn9melody.openerp.plugins.crm.repository.CrmDuplicateRuleRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadAssignmentRuleRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSlaPolicyRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmTenantSettingsRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Tenant configuration US-24 (AC-28; DES-API §5.14): tenant settings,
 * lead assignment rules, duplicate rules and SLA policies with validation,
 * audit before/after diffs and immediate effect for new operations.
 */
@ApplicationScoped
public class CrmSettingsService {

    private static final Pattern CURRENCY = Pattern.compile("^[A-Z]{3}$");
    private static final Pattern TIMEZONE = Pattern.compile("^[A-Za-z0-9_+\\-/]{1,64}$");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTenantSettingsRepository settingsRepo;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadAssignmentRuleRepository assignmentRules;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmDuplicateRuleRepository duplicateRules;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSlaPolicyRepository slaPolicies;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;

    // ------------------------------------------------------------------
    // Tenant settings
    // ------------------------------------------------------------------

    public CrmTenantSettings findOrNull(UUID tenantId) {
        return settingsRepo.find("tenantId = ?1", tenantId).firstResult();
    }

    public static CrmTenantSettings defaults() {
        CrmTenantSettings settings = new CrmTenantSettings();
        settings.leadLayerEnabled = true;
        settings.preorderBackorderEnabled = false;
        settings.csatEnabled = true;
        settings.creditOverrideEnabled = true;
        settings.currencyCode = "VND";
        settings.settingsVersion = 0;
        return settings;
    }

    public static CrmTenantSettings effective(UUID tenantId, CrmTenantSettings settings) {
        if (settings != null) {
            return settings;
        }
        CrmTenantSettings defaults = defaults();
        defaults.tenantId = tenantId;
        return defaults;
    }

    public CrmTenantSettingsDto getSettings(UUID tenantId) {
        return tx.run(tenantId, () -> toSettingsDto(effective(tenantId, findOrNull(tenantId))));
    }

    public CrmTenantSettingsDto updateSettings(UUID tenantId, UUID actorId, UpdateSettingsRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SETTINGS_UPDATE");
            if (req == null) {
                throw settingsInvalid(List.of(new ApiFieldError(null, "VALIDATION_REQUIRED", Map.of())));
            }
            List<ApiFieldError> errors = new ArrayList<>();
            if (req.leadSlaHours() != null && req.leadSlaHours() <= 0) {
                errors.add(new ApiFieldError("lead_sla_hours", "VALIDATION_MIN_VALUE", Map.of("min", 1)));
            }
            if (req.discountApprovalThresholdPct() != null) {
                BigDecimal pct = req.discountApprovalThresholdPct();
                if (pct.signum() < 0) {
                    errors.add(new ApiFieldError("discount_approval_threshold_pct",
                        "VALIDATION_MIN_VALUE", Map.of("min", 0)));
                } else if (pct.compareTo(new BigDecimal("100")) > 0) {
                    errors.add(new ApiFieldError("discount_approval_threshold_pct",
                        "VALIDATION_MAX_VALUE", Map.of("max", 100)));
                }
            }
            if (req.discountApprovalThresholdAmount() != null
                && req.discountApprovalThresholdAmount().signum() < 0) {
                errors.add(new ApiFieldError("discount_approval_threshold_amount",
                    "VALIDATION_MIN_VALUE", Map.of("min", 0)));
            }
            String currency = null;
            if (req.currencyCode() != null) {
                currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
                if (!CURRENCY.matcher(currency).matches()) {
                    errors.add(new ApiFieldError("currency_code", "VALIDATION_PATTERN", Map.of()));
                }
            }
            String timezone = null;
            if (req.timezone() != null) {
                timezone = req.timezone().trim();
                if (!TIMEZONE.matcher(timezone).matches()) {
                    errors.add(new ApiFieldError("timezone", "VALIDATION_PATTERN", Map.of()));
                }
            }
            if (req.slaWorkHours() != null && !req.slaWorkHours().isNull()
                && !req.slaWorkHours().isObject()) {
                errors.add(new ApiFieldError("sla_work_hours", "VALIDATION_INVALID", Map.of()));
            }
            if (req.workflowDefinitionMap() != null && !req.workflowDefinitionMap().isNull()) {
                if (!req.workflowDefinitionMap().isObject()) {
                    errors.add(new ApiFieldError("workflow_definition_map", "VALIDATION_INVALID", Map.of()));
                } else {
                    var fields = req.workflowDefinitionMap().fields();
                    while (fields.hasNext()) {
                        var entry = fields.next();
                        if (entry.getValue() == null || !entry.getValue().isTextual()
                            || entry.getValue().asText().isBlank()) {
                            errors.add(new ApiFieldError("workflow_definition_map",
                                "VALIDATION_INVALID", Map.of("key", entry.getKey())));
                        }
                    }
                }
            }
            if (!errors.isEmpty()) {
                throw settingsInvalid(errors);
            }

            CrmTenantSettings row = findOrNull(tenantId);
            boolean created = false;
            if (row == null) {
                row = defaults();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.settingsVersion = 0;
                row.createdBy = actorId;
                row.createdAt = Instant.now();
                created = true;
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.leadLayerEnabled() != null) {
                changes.add(new CrmAuditService.Change("lead_layer_enabled", row.leadLayerEnabled,
                    req.leadLayerEnabled()));
                row.leadLayerEnabled = req.leadLayerEnabled();
            }
            if (req.discountApprovalThresholdPct() != null) {
                changes.add(new CrmAuditService.Change("discount_approval_threshold_pct",
                    row.discountApprovalThresholdPct, req.discountApprovalThresholdPct()));
                row.discountApprovalThresholdPct = CrmSupport.rate(req.discountApprovalThresholdPct());
            }
            if (req.discountApprovalThresholdAmount() != null) {
                changes.add(new CrmAuditService.Change("discount_approval_threshold_amount",
                    row.discountApprovalThresholdAmount, req.discountApprovalThresholdAmount()));
                row.discountApprovalThresholdAmount = CrmSupport.money(
                    req.discountApprovalThresholdAmount());
            }
            if (req.preorderBackorderEnabled() != null) {
                changes.add(new CrmAuditService.Change("preorder_backorder_enabled",
                    row.preorderBackorderEnabled, req.preorderBackorderEnabled()));
                row.preorderBackorderEnabled = req.preorderBackorderEnabled();
            }
            if (req.csatEnabled() != null) {
                changes.add(new CrmAuditService.Change("csat_enabled", row.csatEnabled,
                    req.csatEnabled()));
                row.csatEnabled = req.csatEnabled();
            }
            if (req.creditOverrideEnabled() != null) {
                changes.add(new CrmAuditService.Change("credit_override_enabled",
                    row.creditOverrideEnabled, req.creditOverrideEnabled()));
                row.creditOverrideEnabled = req.creditOverrideEnabled();
            }
            if (req.leadSlaHours() != null) {
                changes.add(new CrmAuditService.Change("lead_sla_hours", row.leadSlaHours,
                    req.leadSlaHours()));
                row.leadSlaHours = req.leadSlaHours();
            }
            if (req.slaWorkHours() != null) {
                changes.add(new CrmAuditService.Change("sla_work_hours", row.slaWorkHours,
                    req.slaWorkHours()));
                row.slaWorkHours = req.slaWorkHours();
            }
            if (req.workflowDefinitionMap() != null) {
                changes.add(new CrmAuditService.Change("workflow_definition_map",
                    row.workflowDefinitionMap, req.workflowDefinitionMap()));
                row.workflowDefinitionMap = req.workflowDefinitionMap();
            }
            if (currency != null) {
                changes.add(new CrmAuditService.Change("currency_code", row.currencyCode, currency));
                row.currencyCode = currency;
            }
            if (timezone != null) {
                changes.add(new CrmAuditService.Change("timezone", row.timezone, timezone));
                row.timezone = timezone;
            }
            int previousVersion = row.settingsVersion == null ? 0 : row.settingsVersion;
            row.settingsVersion = previousVersion + 1;
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            if (created) {
                settingsRepo.persist(row);
            }
            audit.recordChanges(tenantId, actorId, "SETTINGS", row.id, "TENANT_SETTINGS_UPDATE",
                changes);
            audit.recordDiff(tenantId, actorId, "SETTINGS", row.id, "settings_version",
                previousVersion, row.settingsVersion, "TENANT_SETTINGS_UPDATE");
            return toSettingsDto(row);
        });
    }

    public CrmTenantSettingsDto toSettingsDto(CrmTenantSettings s) {
        return new CrmTenantSettingsDto(s.id, s.leadLayerEnabled,
            s.discountApprovalThresholdPct, s.discountApprovalThresholdAmount,
            s.preorderBackorderEnabled, s.csatEnabled, s.creditOverrideEnabled, s.leadSlaHours,
            s.slaWorkHours, s.workflowDefinitionMap, s.currencyCode, s.timezone,
            s.settingsVersion, s.createdAt, s.updatedAt);
    }

    private static ApiException settingsInvalid(List<ApiFieldError> errors) {
        return CrmSupport.errors(422, CrmErrorCode.CRM_SETTINGS_INVALID,
            "Tenant settings are invalid", Map.of(), errors);
    }

    // ------------------------------------------------------------------
    // Lead assignment rules
    // ------------------------------------------------------------------

    public List<LeadAssignmentRuleDto> listAssignmentRules(UUID tenantId) {
        return tx.run(tenantId, () -> assignmentRules.find(
                "tenantId = ?1 order by priority asc, createdAt asc", tenantId).list().stream()
            .map(CrmSettingsService::toAssignmentRuleDto).toList());
    }

    public LeadAssignmentRuleDto createAssignmentRule(UUID tenantId, UUID actorId,
                                                      CreateAssignmentRuleRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ASSIGNMENT_RULE_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            AssignmentStrategy strategy = CrmSupport.parseEnum(AssignmentStrategy.class,
                req.strategy(), "strategy", AssignmentStrategy.ROUND_ROBIN);
            UUID[] targets = validateTargets(req.targetEmployeeIds());
            if (req.slaFirstContactHours() != null && req.slaFirstContactHours() <= 0) {
                throw CrmSupport.validation("sla_first_contact_hours", "VALIDATION_MIN_VALUE",
                    Map.of("min", 1));
            }
            CrmLeadAssignmentRule row = new CrmLeadAssignmentRule();
            row.id = UUID.randomUUID();
            row.tenantId = tenantId;
            row.branchId = req.branchId();
            row.teamId = req.teamId();
            row.sourceCode = CrmSupport.trimToNull(req.sourceCode());
            row.strategy = strategy;
            row.targetEmployeeIds = targets;
            row.nextPointer = 0;
            row.priority = req.priority() == null ? 100 : req.priority();
            row.slaFirstContactHours = req.slaFirstContactHours();
            row.autoReclaim = Boolean.TRUE.equals(req.autoReclaim());
            row.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            row.createdBy = actorId;
            row.createdAt = Instant.now();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            assignmentRules.persist(row);
            audit.recordDiff(tenantId, actorId, "LEAD_ASSIGNMENT_RULE", row.id, "rule",
                null, toAssignmentRuleDto(row), "CREATE");
            return toAssignmentRuleDto(row);
        });
    }

    public LeadAssignmentRuleDto updateAssignmentRule(UUID tenantId, UUID actorId, UUID id,
                                                      UpdateAssignmentRuleRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ASSIGNMENT_RULE_UPDATE");
            CrmLeadAssignmentRule row = assignmentRules.find(
                "tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (row == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ASSIGNMENT_RULE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ID, id.toString()));
            }
            LeadAssignmentRuleDto before = toAssignmentRuleDto(row);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.strategy() != null) {
                row.strategy = CrmSupport.parseEnum(AssignmentStrategy.class, req.strategy(),
                    "strategy", row.strategy);
            }
            if (req.targetEmployeeIds() != null) {
                row.targetEmployeeIds = validateTargets(req.targetEmployeeIds());
            }
            if (req.branchId() != null) row.branchId = req.branchId();
            if (req.teamId() != null) row.teamId = req.teamId();
            if (req.sourceCode() != null) row.sourceCode = CrmSupport.trimToNull(req.sourceCode());
            if (req.priority() != null) row.priority = req.priority();
            if (req.slaFirstContactHours() != null) {
                if (req.slaFirstContactHours() <= 0) {
                    throw CrmSupport.validation("sla_first_contact_hours", "VALIDATION_MIN_VALUE",
                        Map.of("min", 1));
                }
                row.slaFirstContactHours = req.slaFirstContactHours();
            }
            if (req.autoReclaim() != null) row.autoReclaim = req.autoReclaim();
            if (req.isActive() != null) row.isActive = req.isActive();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "LEAD_ASSIGNMENT_RULE", row.id, "rule",
                before, toAssignmentRuleDto(row), "UPDATE");
            return toAssignmentRuleDto(row);
        });
    }

    public DeletedDto deleteAssignmentRule(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ASSIGNMENT_RULE_DELETE");
            CrmLeadAssignmentRule row = assignmentRules.find(
                "tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (row != null && Boolean.TRUE.equals(row.isActive)) {
                row.isActive = false;
                row.updatedBy = actorId;
                row.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "LEAD_ASSIGNMENT_RULE", row.id, "is_active",
                    true, false, "DELETE");
            }
            return new DeletedDto(id, true);
        });
    }

    private UUID[] validateTargets(List<UUID> targetEmployeeIds) {
        if (targetEmployeeIds == null || targetEmployeeIds.isEmpty()) {
            throw CrmSupport.validation("target_employee_ids", "VALIDATION_REQUIRED", Map.of());
        }
        List<UUID> out = new ArrayList<>();
        for (UUID employeeId : targetEmployeeIds) {
            if (employeeId == null) {
                throw CrmSupport.validation("target_employee_ids", "VALIDATION_REQUIRED", Map.of());
            }
            var employee = ctx.findEmployee(employeeId);
            if (employee.isEmpty() || !"ACTIVE".equalsIgnoreCase(employee.get().status())) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("employee_id", employeeId.toString());
                throw CrmSupport.validation("target_employee_ids", "CRM_EMPLOYEE_NOT_FOUND",
                    params);
            }
            out.add(employeeId);
        }
        return out.toArray(UUID[]::new);
    }

    private static LeadAssignmentRuleDto toAssignmentRuleDto(CrmLeadAssignmentRule r) {
        List<UUID> targets = r.targetEmployeeIds == null ? List.of()
            : List.of(r.targetEmployeeIds);
        return new LeadAssignmentRuleDto(r.id, r.branchId, r.teamId, r.sourceCode,
            r.strategy == null ? null : r.strategy.name(), targets, r.nextPointer, r.priority,
            r.slaFirstContactHours, r.autoReclaim, r.isActive, r.createdAt, r.updatedAt);
    }

    // ------------------------------------------------------------------
    // Duplicate rules
    // ------------------------------------------------------------------

    public List<DuplicateRuleDto> listDuplicateRules(UUID tenantId) {
        return tx.run(tenantId, () -> duplicateRules.find(
                "tenantId = ?1 order by fieldCode asc, appliesTo asc", tenantId).list().stream()
            .map(CrmSettingsService::toDuplicateRuleDto).toList());
    }

    public DuplicateRuleDto createDuplicateRule(UUID tenantId, UUID actorId,
                                                CreateDuplicateRuleRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("DUPLICATE_RULE_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            DuplicateField field = CrmSupport.requireEnum(DuplicateField.class,
                CrmSupport.parseEnum(DuplicateField.class, req.fieldCode(), "field_code", null),
                "field_code");
            DuplicateMode mode = CrmSupport.requireEnum(DuplicateMode.class,
                CrmSupport.parseEnum(DuplicateMode.class, req.mode(), "mode", null), "mode");
            DuplicateScope appliesTo = CrmSupport.requireEnum(DuplicateScope.class,
                CrmSupport.parseEnum(DuplicateScope.class, req.appliesTo(), "applies_to", null),
                "applies_to");
            long existing = duplicateRules.count(
                "tenantId = ?1 and fieldCode = ?2 and appliesTo = ?3", tenantId, field, appliesTo);
            if (existing > 0) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_DUPLICATE_RULE_EXISTS, Map.of());
            }
            CrmDuplicateRule row = new CrmDuplicateRule();
            row.id = UUID.randomUUID();
            row.tenantId = tenantId;
            row.fieldCode = field;
            row.mode = mode;
            row.appliesTo = appliesTo;
            row.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            row.createdBy = actorId;
            row.createdAt = Instant.now();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            duplicateRules.persist(row);
            audit.recordDiff(tenantId, actorId, "DUPLICATE_RULE", row.id, "rule", null,
                toDuplicateRuleDto(row), "CREATE");
            return toDuplicateRuleDto(row);
        });
    }

    public DuplicateRuleDto updateDuplicateRule(UUID tenantId, UUID actorId, UUID id,
                                                UpdateDuplicateRuleRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("DUPLICATE_RULE_UPDATE");
            CrmDuplicateRule row = duplicateRules.find("tenantId = ?1 and id = ?2", tenantId, id)
                .firstResult();
            if (row == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_DUPLICATE_RULE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ID, id.toString()));
            }
            DuplicateRuleDto before = toDuplicateRuleDto(row);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            DuplicateScope appliesTo = row.appliesTo;
            if (req.appliesTo() != null) {
                appliesTo = CrmSupport.requireEnum(DuplicateScope.class,
                    CrmSupport.parseEnum(DuplicateScope.class, req.appliesTo(), "applies_to", null),
                    "applies_to");
            }
            if (appliesTo != row.appliesTo) {
                long existing = duplicateRules.count(
                    "tenantId = ?1 and fieldCode = ?2 and appliesTo = ?3 and id <> ?4",
                    tenantId, row.fieldCode, appliesTo, id);
                if (existing > 0) {
                    throw CrmSupport.conflict(CrmErrorCode.CRM_DUPLICATE_RULE_EXISTS, Map.of());
                }
            }
            if (req.mode() != null) {
                row.mode = CrmSupport.requireEnum(DuplicateMode.class,
                    CrmSupport.parseEnum(DuplicateMode.class, req.mode(), "mode", null), "mode");
            }
            row.appliesTo = appliesTo;
            if (req.isActive() != null) row.isActive = req.isActive();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "DUPLICATE_RULE", row.id, "rule", before,
                toDuplicateRuleDto(row), "UPDATE");
            return toDuplicateRuleDto(row);
        });
    }

    private static DuplicateRuleDto toDuplicateRuleDto(CrmDuplicateRule r) {
        return new DuplicateRuleDto(r.id, r.fieldCode == null ? null : r.fieldCode.name(),
            r.mode == null ? null : r.mode.name(),
            r.appliesTo == null ? null : r.appliesTo.name(), r.isActive, r.createdAt, r.updatedAt);
    }

    // ------------------------------------------------------------------
    // SLA policies
    // ------------------------------------------------------------------

    public List<SlaPolicyDto> listSlaPolicies(UUID tenantId) {
        return tx.run(tenantId, () -> slaPolicies.find(
                "tenantId = ?1 order by priority asc, code asc", tenantId).list().stream()
            .map(CrmSettingsService::toSlaPolicyDto).toList());
    }

    public SlaPolicyDto createSlaPolicy(UUID tenantId, UUID actorId, CreateSlaPolicyRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SLA_POLICY_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String code = CrmSupport.requireText(req.code(), "code");
            String name = CrmSupport.requireText(req.name(), "name");
            TicketPriority priority = CrmSupport.requireEnum(TicketPriority.class,
                CrmSupport.parseEnum(TicketPriority.class, req.priority(), "priority", null),
                "priority");
            validateSlaNumbers(req.firstResponseHours(), req.resolutionHours(), req.warningPct());
            long duplicateCode = slaPolicies.count("tenantId = ?1 and code = ?2", tenantId, code);
            if (duplicateCode > 0) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_SETTINGS_CONFLICT,
                    Map.of(CrmResponseKey.Json.CODE, code));
            }
            CrmSlaPolicy row = new CrmSlaPolicy();
            row.id = UUID.randomUUID();
            row.tenantId = tenantId;
            row.code = code;
            row.name = name;
            row.priority = priority;
            row.firstResponseHours = req.firstResponseHours();
            row.resolutionHours = req.resolutionHours();
            row.workHours = req.workHours();
            row.pauseOnWaitingCustomer = req.pauseOnWaitingCustomer() == null
                ? Boolean.TRUE : req.pauseOnWaitingCustomer();
            row.warningPct = req.warningPct() == null ? 75 : req.warningPct();
            row.escalationUserIds = req.escalationUserIds() == null ? new UUID[0]
                : req.escalationUserIds().toArray(UUID[]::new);
            row.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            row.createdBy = actorId;
            row.createdAt = Instant.now();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            slaPolicies.persist(row);
            audit.recordDiff(tenantId, actorId, "SLA_POLICY", row.id, "policy", null,
                toSlaPolicyDto(row), "CREATE");
            return toSlaPolicyDto(row);
        });
    }

    public SlaPolicyDto updateSlaPolicy(UUID tenantId, UUID actorId, UUID id,
                                        UpdateSlaPolicyRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SLA_POLICY_UPDATE");
            CrmSlaPolicy row = slaPolicies.find("tenantId = ?1 and id = ?2", tenantId, id)
                .firstResult();
            if (row == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_SLA_POLICY_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ID, id.toString()));
            }
            SlaPolicyDto before = toSlaPolicyDto(row);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.name() != null) row.name = CrmSupport.requireText(req.name(), "name");
            if (req.priority() != null) {
                row.priority = CrmSupport.requireEnum(TicketPriority.class,
                    CrmSupport.parseEnum(TicketPriority.class, req.priority(), "priority", null),
                    "priority");
            }
            validateSlaNumbers(req.firstResponseHours() != null ? req.firstResponseHours()
                    : row.firstResponseHours,
                req.resolutionHours() != null ? req.resolutionHours() : row.resolutionHours,
                req.warningPct() != null ? req.warningPct() : row.warningPct);
            if (req.firstResponseHours() != null) row.firstResponseHours = req.firstResponseHours();
            if (req.resolutionHours() != null) row.resolutionHours = req.resolutionHours();
            if (req.workHours() != null) row.workHours = req.workHours();
            if (req.pauseOnWaitingCustomer() != null) {
                row.pauseOnWaitingCustomer = req.pauseOnWaitingCustomer();
            }
            if (req.warningPct() != null) row.warningPct = req.warningPct();
            if (req.escalationUserIds() != null) {
                row.escalationUserIds = req.escalationUserIds().toArray(UUID[]::new);
            }
            if (req.isActive() != null) row.isActive = req.isActive();
            row.updatedBy = actorId;
            row.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "SLA_POLICY", row.id, "policy", before,
                toSlaPolicyDto(row), "UPDATE");
            return toSlaPolicyDto(row);
        });
    }

    public DeletedDto deleteSlaPolicy(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SLA_POLICY_DELETE");
            CrmSlaPolicy row = slaPolicies.find("tenantId = ?1 and id = ?2", tenantId, id)
                .firstResult();
            if (row == null) {
                return new DeletedDto(id, true);
            }
            long openTickets = tickets.count(
                "tenantId = ?1 and slaPolicyId = ?2 and status not in (?3, ?4)",
                tenantId, id, com.vn9melody.openerp.plugins.crm.enums.TicketStatus.CLOSED,
                com.vn9melody.openerp.plugins.crm.enums.TicketStatus.CANCELLED);
            if (openTickets > 0) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_SLA_POLICY_IN_USE,
                    Map.of(CrmResponseKey.Json.POLICY_ID, id.toString(),
                        CrmResponseKey.Json.COUNT, openTickets));
            }
            if (Boolean.TRUE.equals(row.isActive)) {
                row.isActive = false;
                row.updatedBy = actorId;
                row.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "SLA_POLICY", row.id, "is_active", true,
                    false, "DELETE");
            }
            return new DeletedDto(id, true);
        });
    }

    private static void validateSlaNumbers(BigDecimal firstResponseHours,
                                           BigDecimal resolutionHours, Integer warningPct) {
        if (firstResponseHours == null || firstResponseHours.signum() <= 0) {
            throw CrmSupport.validation("first_response_hours", "VALIDATION_MIN_VALUE",
                Map.of("min", 1));
        }
        if (resolutionHours == null || resolutionHours.signum() <= 0) {
            throw CrmSupport.validation("resolution_hours", "VALIDATION_MIN_VALUE",
                Map.of("min", 1));
        }
        int warning = warningPct == null ? 75 : warningPct;
        if (warning < 1 || warning > 99) {
            throw CrmSupport.validation("warning_pct", "VALIDATION_MAX_VALUE",
                Map.of("min", 1, "max", 99));
        }
    }

    private static SlaPolicyDto toSlaPolicyDto(CrmSlaPolicy p) {
        List<UUID> escalation = p.escalationUserIds == null ? List.of()
            : List.of(p.escalationUserIds);
        return new SlaPolicyDto(p.id, p.code, p.name, p.priority == null ? null : p.priority.name(),
            p.firstResponseHours, p.resolutionHours, p.workHours, p.pauseOnWaitingCustomer,
            p.warningPct, escalation, p.isActive, p.createdAt, p.updatedAt);
    }
}
