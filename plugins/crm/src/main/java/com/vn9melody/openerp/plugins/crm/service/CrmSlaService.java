package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSlaPolicy;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTicketSlaEvent;
import com.vn9melody.openerp.plugins.crm.enums.AgingBucket;
import com.vn9melody.openerp.plugins.crm.enums.ContractStatus;
import com.vn9melody.openerp.plugins.crm.enums.LeadSlaState;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.enums.SlaEventType;
import com.vn9melody.openerp.plugins.crm.enums.SlaState;
import com.vn9melody.openerp.plugins.crm.enums.TicketStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSlaPolicyRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmTicketSlaEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lazy SLA/renewal/overdue evaluators (DES-API §5.11; AC-18; ADR-S14-002 §6).
 * Each evaluation publishes at most one notification event per entity/state
 * through the outbox and guards it with {@code crm_processed_events} so
 * repeated reads never emit duplicates. Runs inside the caller's transaction.
 */
@ApplicationScoped
public class CrmSlaService {

    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject ObjectMapper objectMapper;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    EntityManager em;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTicketSlaEventRepository ticketSlaEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSlaPolicyRepository slaPolicies;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    // ------------------------------------------------------------------
    // Lead SLA warning / breach
    // ------------------------------------------------------------------

    public void evaluateLeads(UUID tenantId, UUID actorId) {
        tx.run(tenantId, () -> {
            Instant now = Instant.now();
            for (CrmLead lead : leads.find(
                    "tenantId = ?1 and archivedAt is null and firstContactAt is null "
                        + "and slaDeadlineAt is not null", tenantId).list()) {
                LeadStatus status = lead.status == null ? LeadStatus.NEW : lead.status;
                if (status != LeadStatus.NEW && status != LeadStatus.CONTACTED
                    && status != LeadStatus.QUALIFIED) {
                    continue;
                }
                LeadSlaState state = CrmRoutingService.slaState(lead, now);
                long hoursLeft = lead.slaDeadlineAt == null ? 0
                    : Math.max(0, (Duration.between(now, lead.slaDeadlineAt).getSeconds() + 3599)
                        / 3600);
                if (state == LeadSlaState.BREACHED) {
                    if (firstTime(tenantId, "crm-lead-sla-breached", lead.id.toString(),
                        "crm.lead.sla_breached", lead.id.toString())) {
                        Map<String, Object> payload = new LinkedHashMap<>();
                        payload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
                        payload.put(CrmResponseKey.Json.ENTITY_CODE, lead.leadCode);
                        payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                            lead.ownerEmployeeId == null ? null : lead.ownerEmployeeId.toString());
                        payload.put(CrmResponseKey.Json.BRANCH_ID,
                            lead.branchId == null ? null : lead.branchId.toString());
                        payload.put("notification_type", "CRM_LEAD_SLA_BREACHED");
                        payload.put("severity", "CRITICAL");
                        payload.put(CrmResponseKey.Json.SLA_DEADLINE_AT,
                            lead.slaDeadlineAt.toString());
                        events.publish(tenantId, "crm.lead.sla_breached", "lead",
                            lead.id.toString(), payload,
                            "crm-lead-sla-breached:" + lead.id);
                    }
                } else if (state == LeadSlaState.WARNING) {
                    if (firstTime(tenantId, "crm-lead-sla-warning", lead.id.toString(),
                        "crm.lead.sla_warning", lead.id.toString())) {
                        Map<String, Object> payload = new LinkedHashMap<>();
                        payload.put(CrmResponseKey.Json.LEAD_ID, lead.id.toString());
                        payload.put(CrmResponseKey.Json.ENTITY_CODE, lead.leadCode);
                        payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                            lead.ownerEmployeeId == null ? null : lead.ownerEmployeeId.toString());
                        payload.put(CrmResponseKey.Json.BRANCH_ID,
                            lead.branchId == null ? null : lead.branchId.toString());
                        payload.put("notification_type", "CRM_LEAD_SLA_WARNING");
                        payload.put("severity", "WARNING");
                        payload.put("hours_left", hoursLeft);
                        payload.put(CrmResponseKey.Json.SLA_DEADLINE_AT,
                            lead.slaDeadlineAt.toString());
                        events.publish(tenantId, "crm.lead.sla_warning", "lead",
                            lead.id.toString(), payload, "crm-lead-sla-warning:" + lead.id);
                    }
                }
            }
            return null;
        });
    }

    // ------------------------------------------------------------------
    // Contract renewal due / expiry
    // ------------------------------------------------------------------

    public void evaluateContracts(UUID tenantId, UUID actorId) {
        tx.run(tenantId, () -> {
            LocalDate today = LocalDate.now();
            for (CrmContract contract : contracts.find(
                    "tenantId = ?1 and archivedAt is null and status in (?2, ?3)", tenantId,
                    ContractStatus.ACTIVE, ContractStatus.EXPIRING_SOON).list()) {
                if (contract.endDate == null) {
                    continue;
                }
                if (contract.endDate.isBefore(today)) {
                    ContractStatus oldStatus = contract.status;
                    contract.status = ContractStatus.EXPIRED;
                    contract.updatedBy = SYSTEM;
                    contract.updatedAt = Instant.now();
                    audit.recordDiff(tenantId, SYSTEM, "CONTRACT", contract.id, "status",
                        oldStatus == null ? null : oldStatus.name(),
                        ContractStatus.EXPIRED.name(), "CONTRACT_EXPIRED");
                    continue;
                }
                int noticeDays = contract.renewalNoticeDays == null ? 30
                    : contract.renewalNoticeDays;
                if (contract.endDate.isAfter(today.plusDays(noticeDays))) {
                    continue;
                }
                if (contract.status == ContractStatus.ACTIVE) {
                    contract.status = ContractStatus.EXPIRING_SOON;
                    contract.updatedBy = SYSTEM;
                    contract.updatedAt = Instant.now();
                    audit.recordDiff(tenantId, SYSTEM, "CONTRACT", contract.id, "status",
                        ContractStatus.ACTIVE.name(), ContractStatus.EXPIRING_SOON.name(),
                        "RENEWAL_DUE");
                }
                long daysLeft = ChronoUnit.DAYS.between(today, contract.endDate);
                if (firstTime(tenantId, "crm-contract-renewal", contract.id.toString(),
                    "crm.contract.renewal_due", contract.id.toString())) {
                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put(CrmResponseKey.Json.CONTRACT_ID, contract.id.toString());
                    payload.put(CrmResponseKey.Json.ENTITY_CODE, contract.contractNo);
                    payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                        contract.ownerEmployeeId == null ? null
                            : contract.ownerEmployeeId.toString());
                    payload.put(CrmResponseKey.Json.BRANCH_ID,
                        contract.branchId == null ? null : contract.branchId.toString());
                    payload.put("notification_type", "CRM_CONTRACT_RENEWAL_DUE");
                    payload.put("severity", "WARNING");
                    payload.put("days_left", daysLeft);
                    payload.put(CrmResponseKey.Json.END_DATE, contract.endDate.toString());
                    events.publish(tenantId, "crm.contract.renewal_due", "contract",
                        contract.id.toString(), payload, "crm-contract-renewal:" + contract.id);
                }
            }
            return null;
        });
    }

    // ------------------------------------------------------------------
    // Receivable overdue
    // ------------------------------------------------------------------

    public void evaluateReceivables(UUID tenantId, UUID actorId) {
        tx.run(tenantId, () -> {
            LocalDate today = LocalDate.now();
            Map<UUID, List<CrmReceivableLedger>> byAccount = new LinkedHashMap<>();
            for (CrmReceivableLedger entry : ledger.find("tenantId = ?1", tenantId).list()) {
                if (entry.accountId == null) {
                    continue;
                }
                byAccount.computeIfAbsent(entry.accountId, k -> new ArrayList<>()).add(entry);
            }
            List<OverdueAccount> overdueAccounts = new ArrayList<>();
            for (Map.Entry<UUID, List<CrmReceivableLedger>> group : byAccount.entrySet()) {
                BigDecimal totalCredit = BigDecimal.ZERO;
                List<CrmReceivableLedger> debits = new ArrayList<>();
                for (CrmReceivableLedger entry : group.getValue()) {
                    totalCredit = totalCredit.add(zero(entry.creditAmount));
                    if (zero(entry.debitAmount).signum() > 0) {
                        debits.add(entry);
                    }
                }
                debits.sort(Comparator.comparing((CrmReceivableLedger e) -> e.dueDate,
                    Comparator.nullsLast(Comparator.naturalOrder())));
                BigDecimal remainingCredit = totalCredit;
                BigDecimal overdue = BigDecimal.ZERO;
                AgingBucket worst = null;
                for (CrmReceivableLedger debit : debits) {
                    BigDecimal amount = zero(debit.debitAmount);
                    BigDecimal applied = remainingCredit.min(amount);
                    remainingCredit = remainingCredit.subtract(applied);
                    BigDecimal outstanding = amount.subtract(applied);
                    if (outstanding.signum() <= 0) {
                        continue;
                    }
                    AgingBucket bucket = CrmReceivableService.agingBucket(debit.dueDate, today);
                    if (bucket != AgingBucket.CURRENT) {
                        overdue = overdue.add(outstanding);
                        if (worst == null || bucket.ordinal() > worst.ordinal()) {
                            worst = bucket;
                        }
                    }
                }
                if (overdue.signum() <= 0) {
                    continue;
                }
                overdueAccounts.add(new OverdueAccount(group.getKey(), overdue, worst));
            }
            // ADR-S14-002 1.4 §13.9 (BUG-832/TASK-825) — serialize per account in
            // UUID order: lock the crm_accounts row FOR UPDATE before checking or
            // writing crm_processed_events/outbox so concurrent aging requests
            // cannot both insert the same processed event (uq_crm_processed_events).
            overdueAccounts.sort(Comparator.comparing(a -> a.accountId().toString()));
            for (OverdueAccount item : overdueAccounts) {
                CrmAccount account = em.find(CrmAccount.class, item.accountId(),
                    LockModeType.PESSIMISTIC_WRITE);
                if (account == null || !tenantId.equals(account.tenantId)) {
                    continue;
                }
                if (!firstTime(tenantId, "crm-receivable-overdue", account.id.toString(),
                    "crm.receivable.overdue", account.id.toString())) {
                    continue;
                }
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
                payload.put(CrmResponseKey.Json.ENTITY_CODE, account.accountCode);
                payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                    account.ownerEmployeeId == null ? null : account.ownerEmployeeId.toString());
                payload.put(CrmResponseKey.Json.BRANCH_ID,
                    account.branchId == null ? null : account.branchId.toString());
                payload.put("notification_type", "CRM_RECEIVABLE_OVERDUE");
                payload.put("severity", "WARNING");
                payload.put(CrmResponseKey.Json.OVERDUE_AMOUNT, item.overdue());
                payload.put(CrmResponseKey.Json.AGING_BUCKET,
                    item.worst() == null ? null : item.worst().name());
                payload.put(CrmResponseKey.Json.CURRENCY_CODE, account.currencyCode);
                events.publish(tenantId, "crm.receivable.overdue", "account", account.id.toString(),
                    payload, "crm-receivable-overdue:" + account.id);
            }
            return null;
        });
    }

    private record OverdueAccount(UUID accountId, BigDecimal overdue, AgingBucket worst) {}

    // ------------------------------------------------------------------
    // Ticket SLA warning (75%) / breach (100%)
    // ------------------------------------------------------------------

    public void evaluateTickets(UUID tenantId, UUID actorId) {
        tx.run(tenantId, () -> {
            Instant now = Instant.now();
            for (CrmSupportTicket ticket : tickets.find(
                    "tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (ticket.status == TicketStatus.CLOSED
                    || ticket.status == TicketStatus.CANCELLED) {
                    continue;
                }
                if (ticket.slaState == SlaState.CLOSED) {
                    continue;
                }
                if (ticket.pausedAt != null) {
                    if (ticket.slaState != SlaState.PAUSED) {
                        ticket.slaState = SlaState.PAUSED;
                        ticket.updatedBy = SYSTEM;
                        ticket.updatedAt = now;
                    }
                    continue;
                }
                if (ticket.firstResponseDueAt == null && ticket.resolutionDueAt == null) {
                    continue;
                }
                int warningPct = 75;
                if (ticket.slaPolicyId != null) {
                    CrmSlaPolicy policy = slaPolicies.find("tenantId = ?1 and id = ?2", tenantId,
                        ticket.slaPolicyId).firstResult();
                    if (policy != null && policy.warningPct != null) {
                        warningPct = policy.warningPct;
                    }
                }
                Instant createdAt = ticket.createdAt == null ? now.minusSeconds(3600)
                    : ticket.createdAt;
                boolean breached = false;
                boolean warning = false;
                String slaType = null;
                Instant dueAt = null;
                if (ticket.firstRespondedAt == null && ticket.firstResponseDueAt != null) {
                    double ratio = ratio(createdAt, ticket.firstResponseDueAt, now);
                    if (!now.isBefore(ticket.firstResponseDueAt)) {
                        breached = true;
                        slaType = "FIRST_RESPONSE";
                        dueAt = ticket.firstResponseDueAt;
                    } else if (ratio * 100.0 >= warningPct) {
                        warning = true;
                        slaType = "FIRST_RESPONSE";
                        dueAt = ticket.firstResponseDueAt;
                    }
                }
                if (!breached && ticket.resolutionDueAt != null
                    && ticket.status != TicketStatus.RESOLVED) {
                    double ratio = ratio(createdAt, ticket.resolutionDueAt, now);
                    if (!now.isBefore(ticket.resolutionDueAt)) {
                        breached = true;
                        slaType = "RESOLUTION";
                        dueAt = ticket.resolutionDueAt;
                    } else if (ratio * 100.0 >= warningPct) {
                        warning = true;
                        if (dueAt == null) {
                            slaType = "RESOLUTION";
                            dueAt = ticket.resolutionDueAt;
                        }
                    }
                }
                SlaState newState = breached ? SlaState.BREACHED
                    : (warning ? SlaState.WARNING : SlaState.ON_TRACK);
                if (newState != ticket.slaState) {
                    SlaState oldState = ticket.slaState;
                    ticket.slaState = newState;
                    ticket.updatedBy = SYSTEM;
                    ticket.updatedAt = now;
                    audit.recordDiff(tenantId, SYSTEM, "TICKET", ticket.id, "sla_state",
                        oldState == null ? null : oldState.name(), newState.name(), "SLA_EVALUATION");
                }
                long hoursLeft = dueAt == null ? 0
                    : Math.max(0, (Duration.between(now, dueAt).getSeconds() + 3599) / 3600);
                if (breached) {
                    insertSlaEventOnce(tenantId, ticket.id, SlaEventType.BREACH_100, now,
                        slaType, dueAt);
                    if (firstTime(tenantId, "crm-ticket-sla-breach", ticket.id.toString(),
                        "crm.ticket.sla_breached", ticket.id.toString())) {
                        Map<String, Object> payload = new LinkedHashMap<>();
                        payload.put(CrmResponseKey.Json.TICKET_ID, ticket.id.toString());
                        payload.put(CrmResponseKey.Json.ENTITY_CODE, ticket.ticketCode);
                        payload.put(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID,
                            ticket.assigneeEmployeeId == null ? null
                                : ticket.assigneeEmployeeId.toString());
                        payload.put(CrmResponseKey.Json.BRANCH_ID,
                            ticket.branchId == null ? null : ticket.branchId.toString());
                        payload.put(CrmResponseKey.Json.ACCOUNT_ID,
                            ticket.accountId == null ? null : ticket.accountId.toString());
                        payload.put("notification_type", "CRM_TICKET_SLA_BREACHED");
                        payload.put("severity", "CRITICAL");
                        payload.put("sla_type", slaType);
                        payload.put(CrmResponseKey.Json.RESOLUTION_DUE_AT,
                            dueAt == null ? null : dueAt.toString());
                        events.publish(tenantId, "crm.ticket.sla_breached", "ticket",
                            ticket.id.toString(), payload, "crm-ticket-sla-breach:" + ticket.id);
                    }
                } else if (warning) {
                    insertSlaEventOnce(tenantId, ticket.id, SlaEventType.WARNING_75, now,
                        slaType, dueAt);
                    if (firstTime(tenantId, "crm-ticket-sla-warning", ticket.id.toString(),
                        "crm.ticket.sla_warning", ticket.id.toString())) {
                        Map<String, Object> payload = new LinkedHashMap<>();
                        payload.put(CrmResponseKey.Json.TICKET_ID, ticket.id.toString());
                        payload.put(CrmResponseKey.Json.ENTITY_CODE, ticket.ticketCode);
                        payload.put(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID,
                            ticket.assigneeEmployeeId == null ? null
                                : ticket.assigneeEmployeeId.toString());
                        payload.put(CrmResponseKey.Json.BRANCH_ID,
                            ticket.branchId == null ? null : ticket.branchId.toString());
                        payload.put(CrmResponseKey.Json.ACCOUNT_ID,
                            ticket.accountId == null ? null : ticket.accountId.toString());
                        payload.put("notification_type", "CRM_TICKET_SLA_WARNING");
                        payload.put("severity", "WARNING");
                        payload.put("sla_type", slaType);
                        payload.put("hours_left", hoursLeft);
                        payload.put(CrmResponseKey.Json.RESOLUTION_DUE_AT,
                            dueAt == null ? null : dueAt.toString());
                        events.publish(tenantId, "crm.ticket.sla_warning", "ticket",
                            ticket.id.toString(), payload, "crm-ticket-sla-warning:" + ticket.id);
                    }
                }
            }
            return null;
        });
    }

    private void insertSlaEventOnce(UUID tenantId, UUID ticketId, SlaEventType type,
                                    Instant occurredAt, String slaType, Instant dueAt) {
        long existing = ticketSlaEvents.count(
            "tenantId = ?1 and ticketId = ?2 and eventType = ?3", tenantId, ticketId, type);
        if (existing > 0) {
            return;
        }
        CrmTicketSlaEvent event = new CrmTicketSlaEvent();
        event.id = UUID.randomUUID();
        event.tenantId = tenantId;
        event.ticketId = ticketId;
        event.eventType = type;
        event.occurredAt = occurredAt;
        event.actorId = SYSTEM;
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("sla_type", slaType);
        detail.put("due_at", dueAt == null ? null : dueAt.toString());
        event.detail = objectMapper.valueToTree(detail);
        event.createdAt = occurredAt;
        ticketSlaEvents.persist(event);
    }

    private static double ratio(Instant createdAt, Instant dueAt, Instant now) {
        long total = Duration.between(createdAt, dueAt).getSeconds();
        if (total <= 0) {
            return now.isBefore(dueAt) ? 0 : 1.0;
        }
        long elapsed = Duration.between(createdAt, now).getSeconds();
        return (double) elapsed / (double) total;
    }

    private boolean firstTime(UUID tenantId, String prefix, String key, String eventType,
                              String aggregateId) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        if (processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId, eventId)
                .firstResult() != null) {
            return false;
        }
        audit.recordProcessedEvent(tenantId, eventId, eventType, "crm", aggregateId, "EMITTED");
        return true;
    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** Rounds a ratio to 2 decimals (for reports). */
    public static BigDecimal percentage(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(numerator).multiply(new BigDecimal("100"))
            .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }
}
