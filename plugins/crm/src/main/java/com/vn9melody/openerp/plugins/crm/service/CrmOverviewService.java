package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeAssignmentView;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeProfileView;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.TaskDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.BranchOptionDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.CrmContextDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.EmployeeOptionDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.LeadCountsDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.OverviewDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.PipelineOptionDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.PipelineStageOptionDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipeline;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.entity.CrmPriceList;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTask;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.PriceListAppliesTo;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.SlaState;
import com.vn9melody.openerp.plugins.crm.enums.TaskStatus;
import com.vn9melody.openerp.plugins.crm.enums.TicketStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmTaskRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Group A — Workspace overview and context (DES-API §5.1): read-only,
 * data-scope aware, single-request home/alias payload.
 */
@ApplicationScoped
public class CrmOverviewService {

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository orders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTaskRepository tasks;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineRepository pipelines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository pipelineStages;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListRepository priceLists;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;

    public OverviewDto overview(UUID tenantId, UUID actorId) {
        return tx.run(tenantId, () -> {
            Instant now = Instant.now();
            long newCount = 0;
            long contacted = 0;
            long qualified = 0;
            long unqualified = 0;
            long converted = 0;
            long reclaimed = 0;
            long totalLeads = 0;
            for (CrmLead lead : leads.find("tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (!dataScope.inScope(lead.ownerEmployeeId, lead.branchId, lead.teamId,
                    lead.createdBy)) {
                    continue;
                }
                totalLeads++;
                LeadStatus status = lead.status == null ? LeadStatus.NEW : lead.status;
                switch (status) {
                    case NEW -> newCount++;
                    case CONTACTED -> contacted++;
                    case QUALIFIED -> qualified++;
                    case UNQUALIFIED -> unqualified++;
                    case CONVERTED -> converted++;
                    case RECLAIMED -> reclaimed++;
                }
            }
            long openOpportunityCount = 0;
            BigDecimal weightedPipeline = BigDecimal.ZERO;
            for (CrmOpportunity opportunity : opportunities.find(
                    "tenantId = ?1 and archivedAt is null and status = ?2", tenantId,
                    OpportunityStatus.OPEN).list()) {
                if (!dataScope.inScope(opportunity.ownerEmployeeId, opportunity.branchId,
                    opportunity.teamId, opportunity.createdBy)) {
                    continue;
                }
                openOpportunityCount++;
                weightedPipeline = weightedPipeline.add(CrmSupport.nz(opportunity.weightedAmount));
            }
            long pendingOrders = 0;
            for (CrmSalesOrder order : orders.find(
                    "tenantId = ?1 and archivedAt is null and status in (?2, ?3, ?4)", tenantId,
                    SalesOrderStatus.DRAFT, SalesOrderStatus.PENDING_APPROVAL,
                    SalesOrderStatus.APPROVED).list()) {
                if (dataScope.inScope(order.ownerEmployeeId, order.branchId, order.teamId,
                    order.createdBy)) {
                    pendingOrders++;
                }
            }
            Map<UUID, CrmAccount> accountCache = new HashMap<>();
            BigDecimal arDue = BigDecimal.ZERO;
            for (CrmReceivableLedger entry : ledger.find("tenantId = ?1", tenantId).list()) {
                CrmAccount account = accountCache.computeIfAbsent(entry.accountId,
                    id -> id == null ? null
                        : accounts.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult());
                if (account != null && !dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy)) {
                    continue;
                }
                arDue = arDue.add(CrmSupport.nz(entry.debitAmount))
                    .subtract(CrmSupport.nz(entry.creditAmount));
            }
            long ticketsSla = 0;
            for (CrmSupportTicket ticket : tickets.find(
                    "tenantId = ?1 and archivedAt is null and slaState = ?2", tenantId,
                    SlaState.BREACHED).list()) {
                if (ticket.status == TicketStatus.CLOSED || ticket.status == TicketStatus.CANCELLED) {
                    continue;
                }
                if (dataScope.inScope(ticket.assigneeEmployeeId, ticket.branchId, ticket.teamId,
                    ticket.createdBy)) {
                    ticketsSla++;
                }
            }
            UUID callerEmployeeId = dataScope.callerEmployeeId();
            List<CrmTask> myTaskRows = new ArrayList<>();
            for (CrmTask task : tasks.find(
                    "tenantId = ?1 and status in (?2, ?3) order by dueAt asc, createdAt desc",
                    tenantId, TaskStatus.OPEN, TaskStatus.IN_PROGRESS).list()) {
                boolean mine = callerEmployeeId != null
                    && callerEmployeeId.equals(task.assigneeEmployeeId);
                if (!mine && !(task.assigneeEmployeeId == null && actorId.equals(task.createdBy))) {
                    continue;
                }
                myTaskRows.add(task);
            }
            long myTaskCount = myTaskRows.size();
            List<TaskDto> myTasks = myTaskRows.stream().limit(10)
                .map(this::toTaskDto).toList();
            LeadCountsDto counts = new LeadCountsDto(totalLeads, newCount, contacted, qualified,
                unqualified, converted, reclaimed);
            return new OverviewDto(now, counts, openOpportunityCount,
                CrmSupport.money(weightedPipeline), pendingOrders, CrmSupport.money(arDue),
                ticketsSla, myTasks, myTaskCount);
        });
    }

    public CrmContextDto context(UUID tenantId, UUID actorId) {
        return tx.run(tenantId, () -> {
            List<BranchOptionDto> branches = ctx.listBranches().stream()
                .map(b -> new BranchOptionDto(b.id(), b.code(), b.name(), b.isDefault()))
                .toList();
            UUID defaultBranchId = ctx.listBranches().stream().filter(b -> b.isDefault())
                .map(b -> b.id()).findFirst()
                .orElse(branches.isEmpty() ? null : branches.get(0).id());
            List<CrmPipeline> pipelineRows = pipelines.find(
                "tenantId = ?1 and isActive = true order by sortOrder asc, code asc", tenantId).list();
            List<PipelineOptionDto> pipelineOptions = pipelineRows.stream()
                .map(p -> new PipelineOptionDto(p.id, p.code, p.name,
                    Boolean.TRUE.equals(p.isDefault), stagesOf(tenantId, p.id)))
                .toList();
            UUID defaultPipelineId = pipelineRows.stream()
                .filter(p -> Boolean.TRUE.equals(p.isDefault)).map(p -> p.id).findFirst()
                .orElse(pipelineOptions.isEmpty() ? null : pipelineOptions.get(0).id());
            List<CrmPriceList> lists = priceLists.find(
                "tenantId = ?1 and isActive = true and appliesTo = ?2 order by priority asc, code asc",
                tenantId, PriceListAppliesTo.STANDARD).list();
            UUID defaultPriceListId = lists.isEmpty() ? null : lists.get(0).id;
            LinkedHashSet<UUID> effectiveBranches = new LinkedHashSet<>(
                dataScope.effectiveBranchIds());
            UUID branchId = effectiveBranches.isEmpty() ? defaultBranchId
                : effectiveBranches.iterator().next();
            List<String> permissions = ctx.permissions().stream().sorted().toList();
            List<String> roles = ctx.roles().stream().sorted().toList();
            List<EmployeeOptionDto> employees = new ArrayList<>();
            for (EmployeeProfileView profile : ctx.listEmployeeProfiles()) {
                if (profile.id() == null) {
                    continue;
                }
                if (!"ACTIVE".equalsIgnoreCase(profile.status()) || profile.exitDate() != null) {
                    continue;
                }
                if (!dataScope.isEmployeeInScope(profile.id())) {
                    continue;
                }
                EmployeeAssignmentView assignment = ctx.primaryAssignment(profile.id());
                employees.add(new EmployeeOptionDto(profile.id(), profile.employeeCode(),
                    profile.fullName(), assignment == null ? null : assignment.branchId(),
                    assignment == null ? null : assignment.departmentId()));
            }
            return new CrmContextDto(actorId, branchId, defaultBranchId, defaultPipelineId,
                defaultPriceListId, dataScope.scopeName(), branches, pipelineOptions, permissions,
                roles, employees);
        });
    }

    private List<PipelineStageOptionDto> stagesOf(UUID tenantId, UUID pipelineId) {
        List<CrmPipelineStage> rows = pipelineStages.find(
            "tenantId = ?1 and pipelineId = ?2 and isActive = true order by sortOrder asc, code asc",
            tenantId, pipelineId).list();
        List<PipelineStageOptionDto> out = new ArrayList<>();
        for (CrmPipelineStage s : rows) {
            out.add(new PipelineStageOptionDto(s.id, s.code, s.name,
                s.stageType == null ? null : s.stageType.name(), s.winProbability, s.sortOrder,
                s.guardrails == null ? null : s.guardrails.get("required_fields")));
        }
        return out;
    }

    private TaskDto toTaskDto(CrmTask task) {
        return new TaskDto(task.id, task.entityType == null ? null : task.entityType.name(),
            task.entityId, task.title, task.description, task.dueAt, task.assigneeEmployeeId,
            ctx.employeeDisplay(task.assigneeEmployeeId),
            task.status == null ? null : task.status.name(),
            task.priority == null ? null : task.priority.name(), task.completedAt,
            task.createdAt, task.updatedAt);
    }
}
