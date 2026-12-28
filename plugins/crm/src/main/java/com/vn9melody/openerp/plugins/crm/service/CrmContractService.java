package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.ContractDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.ContractListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.CreateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.CreateMilestoneRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.LinkContractOrdersRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.PaymentMilestoneDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.SubmitContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.TerminateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.UpdateContractRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmContractDtos.UpdateMilestoneRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmContractOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentAllocation;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentMilestone;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.ContractStatus;
import com.vn9melody.openerp.plugins.crm.enums.MilestoneStatus;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentAllocationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentMilestoneRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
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
 * Group H — Contracts and payment milestones (DES-API §5.8; AC-14, AC-15).
 * Contract approval runs through {@code crm.contract_approval} with SoD; linked
 * orders are unique; milestones track paid amounts and effective status.
 */
@ApplicationScoped
public class CrmContractService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "contract_no", "end_date",
        "contract_value");
    private static final List<String> MILESTONE_SORT_FIELDS = List.of("due_date", "amount",
        "milestone_no", "created_at");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmWorkflowSupport workflows;
    @Inject CrmSalesOrderService salesOrderService;
    @Inject CrmSlaService sla;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractOrderRepository contractOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentMilestoneRepository milestones;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentAllocationRepository allocations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record ContractFilter(String status, UUID accountId, UUID ownerEmployeeId,
                                 UUID branchId, LocalDate endDateFrom, LocalDate endDateTo,
                                 String q, int page, Integer size, String sort, String direction) {}

    public record MilestoneFilter(String status, LocalDate dueFrom, LocalDate dueTo,
                                  UUID accountId, String q, int page, Integer size, String sort,
                                  String direction) {}

    // ------------------------------------------------------------------
    // Contracts
    // ------------------------------------------------------------------

    public PageResult<ContractListItemDto> list(UUID tenantId, ContractFilter filter) {
        ContractFilter f = filter == null ? new ContractFilter(null, null, null, null, null, null,
            null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        ContractStatus status = CrmSupport.parseEnum(ContractStatus.class, f.status(), "status",
            null);
        CrmSupport.validateDateRange(f.endDateFrom(), f.endDateTo(), "end_date");
        return tx.run(tenantId, () -> {
            sla.evaluateContracts(tenantId, ctx.actorId());
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmContract> rows = new ArrayList<>();
            for (CrmContract contract : contracts.find(
                    "tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (!dataScope.inScope(contract.ownerEmployeeId, contract.branchId,
                    contract.teamId, contract.createdBy)) continue;
                if (status != null && contract.status != status) continue;
                if (f.accountId() != null && !f.accountId().equals(contract.accountId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(contract.ownerEmployeeId)) continue;
                if (f.branchId() != null && !f.branchId().equals(contract.branchId)) continue;
                if (f.endDateFrom() != null && (contract.endDate == null
                    || contract.endDate.isBefore(f.endDateFrom()))) continue;
                if (f.endDateTo() != null && (contract.endDate == null
                    || contract.endDate.isAfter(f.endDateTo()))) continue;
                if (q != null && !matchesQuery(tenantId, contract, q)) continue;
                rows.add(contract);
            }
            Comparator<CrmContract> cmp = switch (sort) {
                case "contract_no" -> Comparator.comparing(c -> c.contractNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "end_date" -> Comparator.comparing(c -> c.endDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "contract_value" -> Comparator.comparing(c -> c.contractValue,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(c -> c.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<ContractListItemDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream()
                .map(c -> toListItem(tenantId, c)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public ContractDetailDto create(UUID tenantId, UUID actorId, CreateContractRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmContract replay = findIdempotentContract(tenantId, "crm-contract-create", idem);
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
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
            String title = CrmSupport.maxLength(CrmSupport.requireText(req.title(), "title"), 255,
                "title");
            validateDates(req.startDate(), req.endDate());
            BigDecimal value = req.contractValue() == null ? CrmSupport.money(BigDecimal.ZERO)
                : CrmSupport.money(req.contractValue());
            if (value.signum() < 0) {
                throw CrmSupport.validation("contract_value", "VALIDATION_MIN_VALUE",
                    Map.of("min", 0));
            }
            int renewalDays = req.renewalNoticeDays() == null ? 30 : req.renewalNoticeDays();
            if (renewalDays < 0) {
                throw CrmSupport.validation("renewal_notice_days", "VALIDATION_MIN_VALUE",
                    Map.of("min", 0));
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String currency = req.currencyCode() == null || req.currencyCode().isBlank()
                ? (account.currencyCode != null ? account.currencyCode
                    : (settings.currencyCode == null ? "VND" : settings.currencyCode))
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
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
            Instant now = Instant.now();
            CrmContract contract = new CrmContract();
            contract.id = UUID.randomUUID();
            contract.tenantId = tenantId;
            contract.contractNo = nextContractNo(tenantId);
            contract.accountId = account.id;
            contract.title = title;
            contract.status = ContractStatus.DRAFT;
            contract.signedDate = req.signedDate();
            contract.startDate = req.startDate();
            contract.endDate = req.endDate();
            contract.contractValue = value;
            contract.currencyCode = currency;
            contract.ownerEmployeeId = owner;
            contract.branchId = branchId;
            contract.teamId = teamId;
            contract.renewalNoticeDays = renewalDays;
            contract.customFieldsData = req.customFieldsData() == null
                || req.customFieldsData().isNull() ? null : req.customFieldsData();
            contract.formVersion = CrmSupport.trimToNull(req.formVersion());
            contract.createdBy = actorId;
            contract.createdAt = now;
            contract.updatedBy = actorId;
            contract.updatedAt = now;
            contracts.persist(contract);
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "contract", null,
                contractSummary(contract), "CREATE");
            forms.captureSnapshot(tenantId, actorId, "CRM_CONTRACT", contract.id,
                contract.branchId, contract.customFieldsData, contract.formVersion);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-contract-create", idem), "crm.contract.created", "crm",
                    contract.id.toString(), "CREATED");
            }
            return toDetail(tenantId, contract);
        });
    }

    public ContractDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireContract(tenantId, id)));
    }

    public ContractDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                    UpdateContractRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_UPDATE");
            CrmContract contract = requireContract(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (contract.status == ContractStatus.TERMINATED
                || contract.status == ContractStatus.REJECTED) {
                throw contractStateInvalid(contract.status);
            }
            boolean draftLike = contract.status == ContractStatus.DRAFT
                || contract.status == ContractStatus.PENDING_APPROVAL;
            if (!draftLike && (req.contractValue() != null || req.signedDate() != null
                || req.startDate() != null || req.endDate() != null
                || req.currencyCode() != null)) {
                throw contractStateInvalid(contract.status);
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.title() != null) {
                String title = CrmSupport.maxLength(CrmSupport.requireText(req.title(), "title"),
                    255, "title");
                changes.add(new CrmAuditService.Change("title", contract.title, title));
                contract.title = title;
            }
            if (req.signedDate() != null) {
                changes.add(new CrmAuditService.Change("signed_date", contract.signedDate,
                    req.signedDate()));
                contract.signedDate = req.signedDate();
            }
            LocalDate startDate = req.startDate() == null ? contract.startDate : req.startDate();
            LocalDate endDate = req.endDate() == null ? contract.endDate : req.endDate();
            validateDates(startDate, endDate);
            if (req.startDate() != null) {
                changes.add(new CrmAuditService.Change("start_date", contract.startDate,
                    startDate));
                contract.startDate = startDate;
            }
            if (req.endDate() != null) {
                changes.add(new CrmAuditService.Change("end_date", contract.endDate, endDate));
                contract.endDate = endDate;
            }
            if (req.contractValue() != null) {
                BigDecimal value = CrmSupport.money(req.contractValue());
                if (value.signum() < 0) {
                    throw CrmSupport.validation("contract_value", "VALIDATION_MIN_VALUE",
                        Map.of("min", 0));
                }
                changes.add(new CrmAuditService.Change("contract_value", contract.contractValue,
                    value));
                contract.contractValue = value;
            }
            if (req.currencyCode() != null && !req.currencyCode().isBlank()) {
                String currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
                changes.add(new CrmAuditService.Change("currency_code", contract.currencyCode,
                    currency));
                contract.currencyCode = currency;
            }
            if (req.renewalNoticeDays() != null) {
                if (req.renewalNoticeDays() < 0) {
                    throw CrmSupport.validation("renewal_notice_days", "VALIDATION_MIN_VALUE",
                        Map.of("min", 0));
                }
                changes.add(new CrmAuditService.Change("renewal_notice_days",
                    contract.renewalNoticeDays, req.renewalNoticeDays()));
                contract.renewalNoticeDays = req.renewalNoticeDays();
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                if (!req.customFieldsData().isObject()) {
                    throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("custom_fields_data",
                    contract.customFieldsData, req.customFieldsData()));
                contract.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                String version = CrmSupport.trimToNull(req.formVersion());
                changes.add(new CrmAuditService.Change("form_version", contract.formVersion,
                    version));
                contract.formVersion = version;
            }
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "CONTRACT", contract.id, "UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_CONTRACT", contract.id,
                contract.branchId, contract.customFieldsData, contract.formVersion);
            return toDetail(tenantId, contract);
        });
    }

    public ContractDetailDto submit(UUID tenantId, UUID actorId, UUID id,
                                    SubmitContractRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_SUBMIT");
            CrmContract contract = requireContract(tenantId, id);
            SubmitContractRequest r = req == null ? new SubmitContractRequest(null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-contract-submit", idem)) {
                return toDetail(tenantId, contract);
            }
            if (contract.status == ContractStatus.PENDING_APPROVAL) {
                return toDetail(tenantId, contract);
            }
            if (contract.status != ContractStatus.DRAFT
                && contract.status != ContractStatus.REJECTED) {
                throw contractStateInvalid(contract.status);
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String definitionKey = workflows.resolveDefinitionKey(settings.workflowDefinitionMap,
                "CONTRACT_APPROVAL", CrmWorkflowSupport.CONTRACT_APPROVAL);
            CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId,
                definitionKey, "CONTRACT_APPROVAL", "CONTRACT", contract.id, contract.contractNo,
                "crm-wf:contract-approval:" + contract.id + ":" + contract.updatedAt,
                contract.ownerEmployeeId);
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.PENDING_APPROVAL;
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordApproval(tenantId, "CONTRACT", contract.id, opened.instanceId(), 1,
                ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(),
                CrmSupport.trimToNull(r.note()), Instant.now());
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus == null ? null : oldStatus.name(),
                ContractStatus.PENDING_APPROVAL.name(), "SUBMIT");
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-contract-submit", idem), "crm.contract.submitted", "crm",
                    contract.id.toString(), "PENDING_APPROVAL");
            }
            return toDetail(tenantId, contract);
        });
    }

    public ContractDetailDto approvalAction(UUID tenantId, UUID actorId, UUID id,
                                            ApprovalActionRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_APPROVE");
            if (req == null || req.taskId() == null) {
                throw CrmSupport.validation("task_id", "VALIDATION_REQUIRED", Map.of());
            }
            String action = CrmSupport.requireText(req.action(), "action").toUpperCase(Locale.ROOT);
            if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
                throw CrmSupport.invalidEnum("action", List.of("APPROVE", "REJECT"));
            }
            CrmContract contract = requireContract(tenantId, id);
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-contract-approval", idem)) {
                return toDetail(tenantId, contract);
            }
            if (contract.status != ContractStatus.PENDING_APPROVAL) {
                throw contractStateInvalid(contract.status);
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "CONTRACT", contract.id);
            if (link == null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.CONTRACT_ID, contract.id.toString()));
            }
            workflows.requireOpenLinkTask(link, req.taskId());
            sod.requireActorNotOwner(actorId, contract.ownerEmployeeId, contract.createdBy,
                "CONTRACT_APPROVE");
            sod.requireActorNotMaker(actorId, link.requestedBy, "CONTRACT_APPROVE");
            String comment = CrmSupport.trimToNull(req.comment());
            if ("REJECT".equals(action) && comment == null) {
                throw CrmSupport.validation("comment", "VALIDATION_REQUIRED", Map.of());
            }
            workflows.act(req.taskId(), actorId, action, comment);
            Instant now = Instant.now();
            ContractStatus oldStatus = contract.status;
            if ("APPROVE".equals(action)) {
                workflows.completeLink(link, WorkflowLinkStatus.APPROVED);
                contract.status = ContractStatus.ACTIVE;
                if (contract.signedDate == null) {
                    contract.signedDate = LocalDate.now();
                }
                audit.recordApproval(tenantId, "CONTRACT", contract.id, link.workflowInstanceId,
                    1, ApprovalDecision.APPROVE, actorId, ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                    oldStatus.name(), ContractStatus.ACTIVE.name(), "APPROVAL");
                publishStatus(tenantId, contract, "crm.contract.activated");
            } else {
                workflows.completeLink(link, WorkflowLinkStatus.REJECTED);
                contract.status = ContractStatus.REJECTED;
                audit.recordApproval(tenantId, "CONTRACT", contract.id, link.workflowInstanceId,
                    1, ApprovalDecision.REJECT, actorId, ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                    oldStatus.name(), ContractStatus.REJECTED.name(), "APPROVAL");
            }
            contract.updatedBy = actorId;
            contract.updatedAt = now;
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-contract-approval", idem), "crm.contract.approval_action", "crm",
                    contract.id.toString(), contract.status.name());
            }
            return toDetail(tenantId, contract);
        });
    }

    public ContractDetailDto terminate(UUID tenantId, UUID actorId, UUID id,
                                       TerminateContractRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_TERMINATE");
            CrmContract contract = requireContract(tenantId, id);
            if (contract.status == ContractStatus.TERMINATED) {
                return toDetail(tenantId, contract);
            }
            if (contract.status != ContractStatus.ACTIVE
                && contract.status != ContractStatus.EXPIRING_SOON
                && contract.status != ContractStatus.EXPIRED) {
                throw contractStateInvalid(contract.status);
            }
            String reason = CrmSupport.requireText(req == null ? null : req.reason(), "reason");
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.TERMINATED;
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus == null ? null : oldStatus.name(), ContractStatus.TERMINATED.name(),
                "TERMINATE");
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "termination_reason",
                null, reason, "TERMINATE");
            publishStatus(tenantId, contract, "crm.contract.terminated");
            return toDetail(tenantId, contract);
        });
    }

    // ------------------------------------------------------------------
    // Contract orders
    // ------------------------------------------------------------------

    public PageResult<SalesOrderListItemDto> orders(UUID tenantId, UUID id, int page,
                                                    Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireContract(tenantId, id);
            List<CrmSalesOrder> linked = linkedOrders(tenantId, id);
            linked.removeIf(o -> !dataScope.inScope(o.ownerEmployeeId, o.branchId, o.teamId,
                o.createdBy));
            linked.sort(Comparator.comparing(o -> o.createdAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
            long total = linked.size();
            int from = Math.min(safePage * safeSize, linked.size());
            List<SalesOrderListItemDto> items = linked.subList(from,
                Math.min(from + safeSize, linked.size())).stream()
                .map(o -> salesOrderService.toListItem(tenantId, o)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public ContractDetailDto linkOrders(UUID tenantId, UUID actorId, UUID id,
                                        LinkContractOrdersRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTRACT_LINK_ORDERS");
            CrmContract contract = requireContract(tenantId, id);
            if (contract.status == ContractStatus.TERMINATED
                || contract.status == ContractStatus.REJECTED) {
                throw contractStateInvalid(contract.status);
            }
            if (req == null || req.salesOrderIds() == null || req.salesOrderIds().isEmpty()) {
                throw CrmSupport.validation("sales_order_ids", "VALIDATION_REQUIRED", Map.of());
            }
            Instant now = Instant.now();
            List<String> linkedIds = new ArrayList<>();
            for (UUID orderId : req.salesOrderIds()) {
                CrmSalesOrder order = orderId == null ? null
                    : salesOrders.find("tenantId = ?1 and id = ?2", tenantId, orderId)
                        .firstResult();
                boolean inScope = order != null && dataScope.inScope(order.ownerEmployeeId,
                    order.branchId, order.teamId, order.createdBy);
                if (order == null || !inScope || !Objects.equals(order.accountId,
                    contract.accountId)) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(CrmResponseKey.Json.SALES_ORDER_ID,
                        orderId == null ? "" : orderId.toString());
                    throw CrmSupport.unprocessable(CrmErrorCode.CRM_CONTRACT_ORDER_INVALID,
                        params);
                }
                long existing = contractOrders.count(
                    "tenantId = ?1 and contractId = ?2 and salesOrderId = ?3", tenantId,
                    contract.id, order.id);
                if (existing == 0) {
                    CrmContractOrder link = new CrmContractOrder();
                    link.id = UUID.randomUUID();
                    link.tenantId = tenantId;
                    link.contractId = contract.id;
                    link.salesOrderId = order.id;
                    link.createdBy = actorId;
                    link.createdAt = now;
                    contractOrders.persist(link);
                }
                if (order.contractId == null) {
                    order.contractId = contract.id;
                    order.updatedBy = actorId;
                    order.updatedAt = now;
                }
                linkedIds.add(order.id.toString());
            }
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "orders_linked", null,
                linkedIds, "LINK_ORDERS");
            contract.updatedBy = actorId;
            contract.updatedAt = now;
            return toDetail(tenantId, contract);
        });
    }

    // ------------------------------------------------------------------
    // Milestones
    // ------------------------------------------------------------------

    public List<PaymentMilestoneDto> milestonesOfContract(UUID tenantId, UUID contractId) {
        return tx.run(tenantId, () -> {
            requireContract(tenantId, contractId);
            return milestones.find(
                    "tenantId = ?1 and contractId = ?2 order by milestoneNo asc", tenantId,
                    contractId).list().stream().map(CrmContractService::toMilestoneDto).toList();
        });
    }

    public PaymentMilestoneDto createMilestone(UUID tenantId, UUID actorId, UUID contractId,
                                               CreateMilestoneRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("MILESTONE_CREATE");
            CrmContract contract = requireContract(tenantId, contractId);
            if (contract.status == ContractStatus.TERMINATED) {
                throw contractStateInvalid(contract.status);
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                "name");
            if (req.amount() == null || req.amount().signum() <= 0) {
                throw CrmSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal amount = CrmSupport.money(req.amount());
            int milestoneNo = req.milestoneNo() == null ? nextMilestoneNo(tenantId, contract.id)
                : req.milestoneNo();
            if (milestoneNo <= 0) {
                throw CrmSupport.validation("milestone_no", "VALIDATION_MIN_VALUE",
                    Map.of("min", 1));
            }
            if (milestones.count("tenantId = ?1 and contractId = ?2 and milestoneNo = ?3", tenantId,
                contract.id, milestoneNo) > 0) {
                throw CrmSupport.validation("milestone_no", "CRM_DUPLICATE_VALUE", Map.of());
            }
            Instant now = Instant.now();
            CrmPaymentMilestone milestone = new CrmPaymentMilestone();
            milestone.id = UUID.randomUUID();
            milestone.tenantId = tenantId;
            milestone.contractId = contract.id;
            milestone.milestoneNo = milestoneNo;
            milestone.name = name;
            milestone.dueDate = req.dueDate();
            milestone.amount = amount;
            milestone.paidAmount = CrmSupport.money(BigDecimal.ZERO);
            milestone.status = MilestoneStatus.PLANNED;
            milestone.createdBy = actorId;
            milestone.createdAt = now;
            milestone.updatedBy = actorId;
            milestone.updatedAt = now;
            milestones.persist(milestone);
            audit.recordDiff(tenantId, actorId, "PAYMENT_MILESTONE", milestone.id, "milestone",
                null, milestoneSummary(milestone), "CREATE");
            return toMilestoneDto(milestone);
        });
    }

    public PaymentMilestoneDto updateMilestone(UUID tenantId, UUID actorId, UUID contractId,
                                               UUID milestoneId, UpdateMilestoneRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("MILESTONE_UPDATE");
            requireContract(tenantId, contractId);
            CrmPaymentMilestone milestone = milestones.find(
                "tenantId = ?1 and contractId = ?2 and id = ?3", tenantId, contractId,
                milestoneId).firstResult();
            if (milestone == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_MILESTONE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.MILESTONE_ID, String.valueOf(milestoneId)));
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.name() != null) {
                String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                    "name");
                changes.add(new CrmAuditService.Change("name", milestone.name, name));
                milestone.name = name;
            }
            if (req.dueDate() != null) {
                changes.add(new CrmAuditService.Change("due_date", milestone.dueDate,
                    req.dueDate()));
                milestone.dueDate = req.dueDate();
            }
            if (req.amount() != null) {
                if (req.amount().signum() <= 0) {
                    throw CrmSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 0));
                }
                BigDecimal amount = CrmSupport.money(req.amount());
                if (amount.compareTo(CrmSupport.nz(milestone.paidAmount)) < 0) {
                    throw CrmSupport.validation("amount", "VALIDATION_MIN_VALUE",
                        Map.of("min", CrmSupport.nz(milestone.paidAmount)));
                }
                changes.add(new CrmAuditService.Change("amount", milestone.amount, amount));
                milestone.amount = amount;
            }
            milestone.status = effectiveStatus(milestone);
            milestone.updatedBy = actorId;
            milestone.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "PAYMENT_MILESTONE", milestone.id, "UPDATE",
                changes);
            return toMilestoneDto(milestone);
        });
    }

    public DeletedDto deleteMilestone(UUID tenantId, UUID actorId, UUID contractId,
                                      UUID milestoneId) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("MILESTONE_DELETE");
            requireContract(tenantId, contractId);
            CrmPaymentMilestone milestone = milestones.find(
                "tenantId = ?1 and contractId = ?2 and id = ?3", tenantId, contractId,
                milestoneId).firstResult();
            if (milestone == null) {
                return new DeletedDto(milestoneId, true);
            }
            long allocated = allocations.count("tenantId = ?1 and milestoneId = ?2", tenantId,
                milestone.id);
            if (CrmSupport.nz(milestone.paidAmount).signum() > 0 || allocated > 0) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_MILESTONE_IN_USE,
                    Map.of(CrmResponseKey.Json.MILESTONE_ID, milestone.id.toString()));
            }
            audit.recordDiff(tenantId, actorId, "PAYMENT_MILESTONE", milestone.id, "deleted",
                milestoneSummary(milestone), null, "DELETE");
            milestones.delete(milestone);
            return new DeletedDto(milestoneId, true);
        });
    }

    public PageResult<PaymentMilestoneDto> listPaymentMilestones(UUID tenantId,
                                                                 MilestoneFilter filter) {
        MilestoneFilter f = filter == null ? new MilestoneFilter(null, null, null, null, null, 0,
            null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "due_date", MILESTONE_SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "asc");
        MilestoneStatus status = CrmSupport.parseEnum(MilestoneStatus.class, f.status(), "status",
            null);
        CrmSupport.validateDateRange(f.dueFrom(), f.dueTo(), "due_date");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmPaymentMilestone> rows = new ArrayList<>();
            for (CrmPaymentMilestone milestone : milestones.find("tenantId = ?1", tenantId)
                    .list()) {
                CrmContract contract = milestone.contractId == null ? null
                    : contracts.find("tenantId = ?1 and id = ?2", tenantId, milestone.contractId)
                        .firstResult();
                if (contract == null) continue;
                if (!dataScope.inScope(contract.ownerEmployeeId, contract.branchId,
                    contract.teamId, contract.createdBy)) continue;
                if (f.accountId() != null && !f.accountId().equals(contract.accountId)) continue;
                if (status != null && effectiveStatus(milestone) != status) continue;
                if (f.dueFrom() != null && (milestone.dueDate == null
                    || milestone.dueDate.isBefore(f.dueFrom()))) continue;
                if (f.dueTo() != null && (milestone.dueDate == null
                    || milestone.dueDate.isAfter(f.dueTo()))) continue;
                if (q != null && (milestone.name == null
                    || !milestone.name.toLowerCase(Locale.ROOT).contains(q))) continue;
                rows.add(milestone);
            }
            Comparator<CrmPaymentMilestone> cmp = switch (sort) {
                case "amount" -> Comparator.comparing(m -> CrmSupport.nz(m.amount));
                case "milestone_no" -> Comparator.comparing(m -> m.milestoneNo == null ? 0
                    : m.milestoneNo);
                case "created_at" -> Comparator.comparing(m -> m.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(m -> m.dueDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<PaymentMilestoneDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmContractService::toMilestoneDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    /**
     * Applies a payment allocation amount to a milestone (positive on payment,
     * negative on reversal) and recomputes its status.
     */
    public void applyMilestonePayment(UUID tenantId, UUID actorId, UUID milestoneId,
                                      BigDecimal delta) {
        if (milestoneId == null || delta == null || delta.signum() == 0) {
            return;
        }
        tx.run(tenantId, () -> {
            CrmPaymentMilestone milestone = milestones.find("tenantId = ?1 and id = ?2", tenantId,
                milestoneId).firstResult();
            if (milestone == null) {
                return null;
            }
            BigDecimal before = CrmSupport.nz(milestone.paidAmount);
            BigDecimal after = before.add(delta).max(BigDecimal.ZERO);
            if (milestone.amount != null && after.compareTo(milestone.amount) > 0) {
                after = milestone.amount;
            }
            milestone.paidAmount = CrmSupport.money(after);
            milestone.status = effectiveStatus(milestone);
            milestone.updatedBy = actorId;
            milestone.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "PAYMENT_MILESTONE", milestone.id,
                "paid_amount", before, milestone.paidAmount, "ALLOCATION");
            return null;
        });
    }

    public static MilestoneStatus effectiveStatus(CrmPaymentMilestone m) {
        if (m.status == MilestoneStatus.CANCELLED) {
            return MilestoneStatus.CANCELLED;
        }
        BigDecimal amount = CrmSupport.nz(m.amount);
        BigDecimal paid = CrmSupport.nz(m.paidAmount);
        if (amount.signum() > 0 && paid.compareTo(amount) >= 0) {
            return MilestoneStatus.PAID;
        }
        if (paid.signum() > 0) {
            return MilestoneStatus.PARTIALLY_PAID;
        }
        LocalDate due = m.dueDate;
        LocalDate today = LocalDate.now();
        if (due != null && due.isBefore(today)) {
            return MilestoneStatus.OVERDUE;
        }
        if (due != null && due.isEqual(today)) {
            return MilestoneStatus.DUE;
        }
        return MilestoneStatus.PLANNED;
    }

    // ------------------------------------------------------------------
    // Workflow callbacks
    // ------------------------------------------------------------------

    public void applyApprovalApproved(UUID tenantId, UUID actorId, UUID contractId) {
        tx.run(tenantId, () -> {
            CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId, contractId)
                .firstResult();
            if (contract == null || contract.status != ContractStatus.PENDING_APPROVAL) {
                return null;
            }
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.ACTIVE;
            if (contract.signedDate == null) {
                contract.signedDate = LocalDate.now();
            }
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus.name(), ContractStatus.ACTIVE.name(), "WORKFLOW_APPROVED");
            publishStatus(tenantId, contract, "crm.contract.activated");
            return null;
        });
    }

    public void applyApprovalRejected(UUID tenantId, UUID actorId, UUID contractId) {
        tx.run(tenantId, () -> {
            CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId, contractId)
                .firstResult();
            if (contract == null || contract.status != ContractStatus.PENDING_APPROVAL) {
                return null;
            }
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.REJECTED;
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus.name(), ContractStatus.REJECTED.name(), "WORKFLOW_REJECTED");
            return null;
        });
    }

    /** Applies a {@code crm.contract.renewal_due} evaluation (called by the SLA service). */
    public void markExpiringSoon(UUID tenantId, UUID actorId, CrmContract contract) {
        if (contract.status == ContractStatus.ACTIVE) {
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.EXPIRING_SOON;
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus.name(), ContractStatus.EXPIRING_SOON.name(), "RENEWAL_DUE");
        }
    }

    public void markExpired(UUID tenantId, UUID actorId, CrmContract contract) {
        if (contract.status == ContractStatus.ACTIVE
            || contract.status == ContractStatus.EXPIRING_SOON) {
            ContractStatus oldStatus = contract.status;
            contract.status = ContractStatus.EXPIRED;
            contract.updatedBy = actorId;
            contract.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "CONTRACT", contract.id, "status",
                oldStatus.name(), ContractStatus.EXPIRED.name(), "CONTRACT_EXPIRED");
        }
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmContract requireContract(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_CONTRACT_NOT_FOUND, Map.of());
        }
        CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (contract == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_CONTRACT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.CONTRACT_ID, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(contract.ownerEmployeeId, contract.branchId,
                contract.teamId, contract.createdBy), CrmErrorCode.CRM_CONTRACT_NOT_FOUND,
            CrmResponseKey.Json.CONTRACT_ID, id);
        return contract;
    }

    public ContractDetailDto toDetail(UUID tenantId, CrmContract contract) {
        List<SalesOrderListItemDto> orderDtos = linkedOrders(tenantId, contract.id).stream()
            .filter(o -> dataScope.inScope(o.ownerEmployeeId, o.branchId, o.teamId, o.createdBy))
            .map(o -> salesOrderService.toListItem(tenantId, o)).toList();
        List<PaymentMilestoneDto> milestoneDtos = milestones.find(
                "tenantId = ?1 and contractId = ?2 order by milestoneNo asc", tenantId,
                contract.id).list().stream().map(CrmContractService::toMilestoneDto).toList();
        UUID approvalTaskId = contract.status == ContractStatus.PENDING_APPROVAL
            ? workflows.pendingTaskId(tenantId, "CONTRACT", contract.id) : null;
        return new ContractDetailDto(contract.id, contract.contractNo, contract.accountId,
            accountDisplay(tenantId, contract.accountId), contract.title,
            contract.status == null ? null : contract.status.name(), contract.signedDate,
            contract.startDate, contract.endDate, contract.contractValue, contract.currencyCode,
            contract.ownerEmployeeId, ctx.employeeDisplay(contract.ownerEmployeeId),
            contract.branchId, contract.teamId, contract.renewalNoticeDays,
            contract.customFieldsData, contract.formVersion, contract.archivedAt,
            contract.createdAt, contract.updatedAt, orderDtos, milestoneDtos, approvalTaskId);
    }

    private ContractListItemDto toListItem(UUID tenantId, CrmContract contract) {
        return new ContractListItemDto(contract.id, contract.contractNo, contract.accountId,
            accountDisplay(tenantId, contract.accountId), contract.title,
            contract.status == null ? null : contract.status.name(), contract.startDate,
            contract.endDate, contract.contractValue, contract.currencyCode,
            contract.ownerEmployeeId, ctx.employeeDisplay(contract.ownerEmployeeId),
            contract.branchId, contract.createdAt, contract.updatedAt);
    }

    private List<CrmSalesOrder> linkedOrders(UUID tenantId, UUID contractId) {
        Map<UUID, CrmSalesOrder> byId = new LinkedHashMap<>();
        for (CrmContractOrder link : contractOrders.find(
                "tenantId = ?1 and contractId = ?2", tenantId, contractId).list()) {
            CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                link.salesOrderId).firstResult();
            if (order != null) {
                byId.put(order.id, order);
            }
        }
        for (CrmSalesOrder order : salesOrders.find(
                "tenantId = ?1 and contractId = ?2 and archivedAt is null", tenantId, contractId)
                .list()) {
            byId.putIfAbsent(order.id, order);
        }
        return new ArrayList<>(byId.values());
    }

    private static PaymentMilestoneDto toMilestoneDto(CrmPaymentMilestone m) {
        return new PaymentMilestoneDto(m.id, m.contractId, m.salesOrderId, m.milestoneNo, m.name,
            m.dueDate, m.amount, m.paidAmount,
            effectiveStatus(m).name(), m.createdAt, m.updatedAt);
    }

    private void publishStatus(UUID tenantId, CrmContract contract, String eventType) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.CONTRACT_ID, contract.id.toString());
        payload.put(CrmResponseKey.Json.CONTRACT_NO, contract.contractNo);
        payload.put(CrmResponseKey.Json.STATUS, contract.status.name());
        events.publish(tenantId, eventType, "contract", contract.id.toString(), payload,
            eventType + ":" + contract.id + ":" + contract.status.name());
    }

    private static void validateDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw CrmSupport.validation("end_date", "VALIDATION_INVALID", Map.of());
        }
    }

    private static ApiException contractStateInvalid(ContractStatus status) {
        return CrmSupport.conflict(CrmErrorCode.CRM_CONTRACT_INVALID_STATE,
            Map.of(CrmResponseKey.Json.CURRENT_STATUS, status == null ? "" : status.name()));
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult() != null;
    }

    private CrmContract findIdempotentContract(UUID tenantId, String prefix, String key) {
        var event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return contracts.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String nextContractNo(UUID tenantId) {
        long n = contracts.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("CTR-%05d", n);
            if (contracts.count("tenantId = ?1 and contractNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
    }

    private int nextMilestoneNo(UUID tenantId, UUID contractId) {
        int max = 0;
        for (CrmPaymentMilestone m : milestones.find(
                "tenantId = ?1 and contractId = ?2", tenantId, contractId).list()) {
            if (m.milestoneNo != null && m.milestoneNo > max) {
                max = m.milestoneNo;
            }
        }
        return max + 1;
    }

    private String accountDisplay(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return null;
        }
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (account == null) {
            return null;
        }
        return account.accountCode == null ? account.name
            : account.name + " (" + account.accountCode + ")";
    }

    private boolean matchesQuery(UUID tenantId, CrmContract contract, String q) {
        if (contract.contractNo != null && contract.contractNo.toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        if (contract.title != null && contract.title.toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        CrmAccount account = contract.accountId == null ? null
            : accounts.find("tenantId = ?1 and id = ?2", tenantId, contract.accountId)
                .firstResult();
        return account != null && account.name != null
            && account.name.toLowerCase(Locale.ROOT).contains(q);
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

    private static Map<String, Object> contractSummary(CrmContract c) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.CONTRACT_NO, c.contractNo);
        map.put(CrmResponseKey.Json.TITLE, c.title);
        map.put(CrmResponseKey.Json.STATUS, c.status == null ? null : c.status.name());
        map.put(CrmResponseKey.Json.CONTRACT_VALUE, c.contractValue);
        return map;
    }

    private static Map<String, Object> milestoneSummary(CrmPaymentMilestone m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.MILESTONE_NO, m.milestoneNo);
        map.put(CrmResponseKey.Json.NAME, m.name);
        map.put(CrmResponseKey.Json.AMOUNT, m.amount);
        map.put(CrmResponseKey.Json.DUE_DATE, m.dueDate == null ? null : m.dueDate.toString());
        return map;
    }
}
