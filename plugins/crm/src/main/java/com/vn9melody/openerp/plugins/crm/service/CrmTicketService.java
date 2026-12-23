package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.AssignTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.ChangeTicketStatusRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CloseTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CreateTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CsatResponseDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.SendCsatRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.SubmitCsatRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketSlaEventDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.UpdateTicketRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmCsatResponse;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSlaPolicy;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmTicketSlaEvent;
import com.vn9melody.openerp.plugins.crm.enums.CsatChannel;
import com.vn9melody.openerp.plugins.crm.enums.CsatStatus;
import com.vn9melody.openerp.plugins.crm.enums.SlaEventType;
import com.vn9melody.openerp.plugins.crm.enums.SlaState;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
import com.vn9melody.openerp.plugins.crm.enums.TicketStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmCsatResponseRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSlaPolicyRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmTicketSlaEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Group K — Support tickets, SLA (pause/resume, warning/breach via events) and
 * CSAT (DES-API §5.11; AC-18, AC-20, AC-21; ADR-S14-002 §2.4). SLA warning and
 * breach notifications are emitted through outbox events consumed by the
 * notification renderer (TASK-807); CSAT can be disabled per tenant without
 * blocking ticket closure.
 */
@ApplicationScoped
public class CrmTicketService {

    private static final List<String> TICKET_SORT = List.of("created_at", "ticket_code", "priority",
        "resolution_due_at");
    private static final List<String> CSAT_SORT = List.of("created_at", "responded_at", "score");
    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmSlaService sla;
    @Inject ObjectMapper objectMapper;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTicketSlaEventRepository slaEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmCsatResponseRepository csatResponses;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSlaPolicyRepository slaPolicies;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record TicketFilter(String status, String priority, String slaState,
                               UUID assigneeEmployeeId, UUID accountId, UUID branchId,
                               LocalDate createdFrom, LocalDate createdTo, String q, int page,
                               Integer size, String sort, String direction) {}

    public record CsatFilter(String status, UUID accountId, UUID ticketId, LocalDate dateFrom,
                             LocalDate dateTo, int page, Integer size, String sort,
                             String direction) {}

    // ------------------------------------------------------------------
    // Tickets — list / get / create / update / assign / status / close
    // ------------------------------------------------------------------

    public PageResult<TicketListItemDto> list(UUID tenantId, UUID actorId, TicketFilter filter) {
        TicketFilter f = filter == null
            ? new TicketFilter(null, null, null, null, null, null, null, null, null, 0, null,
                null, null)
            : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", TICKET_SORT);
        String direction = CrmSupport.direction(f.direction(), "desc");
        TicketStatus status = CrmSupport.parseEnum(TicketStatus.class, f.status(), "status", null);
        TicketPriority priority = CrmSupport.parseEnum(TicketPriority.class, f.priority(),
            "priority", null);
        SlaState slaState = CrmSupport.parseEnum(SlaState.class, f.slaState(), "sla_state", null);
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            sla.evaluateTickets(tenantId, actorId);
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmSupportTicket> rows = new ArrayList<>();
            for (CrmSupportTicket t : tickets.find("tenantId = ?1 and archivedAt is null", tenantId)
                    .list()) {
                if (!inScope(t)) continue;
                if (status != null && t.status != status) continue;
                if (priority != null && t.priority != priority) continue;
                if (slaState != null && t.slaState != slaState) continue;
                if (f.assigneeEmployeeId() != null
                    && !f.assigneeEmployeeId().equals(t.assigneeEmployeeId)) continue;
                if (f.accountId() != null && !f.accountId().equals(t.accountId)) continue;
                if (f.branchId() != null && !f.branchId().equals(t.branchId)) continue;
                if (!inDateRange(t.createdAt, f.createdFrom(), f.createdTo())) continue;
                if (q != null) {
                    boolean match = (t.ticketCode != null
                        && t.ticketCode.toLowerCase(Locale.ROOT).contains(q))
                        || (t.subject != null
                        && t.subject.toLowerCase(Locale.ROOT).contains(q));
                    if (!match) continue;
                }
                rows.add(t);
            }
            Comparator<CrmSupportTicket> cmp = switch (sort) {
                case "ticket_code" -> Comparator.comparing(t -> t.ticketCode,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "priority" -> Comparator.comparingInt(
                    t -> t.priority == null ? 0 : t.priority.ordinal());
                case "resolution_due_at" -> Comparator.comparing(t -> t.resolutionDueAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(t -> t.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<TicketListItemDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(t -> toListItem(tenantId, t)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public TicketDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sla.evaluateTickets(tenantId, actorId);
            return toDetail(tenantId, requireTicket(tenantId, id));
        });
    }

    public TicketDetailDto create(UUID tenantId, UUID actorId, CreateTicketRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TICKET_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmSupportTicket replay = findIdempotentTicket(tenantId, "crm-ticket-create", idem);
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
            }
            if (req.accountId() == null) {
                throw CrmSupport.validation("account_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                req.accountId()).firstResult();
            if (account == null || !accountInScope(account)) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, req.accountId().toString()));
            }
            if (req.orderId() != null) {
                CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                    req.orderId()).firstResult();
                if (order == null || !req.accountId().equals(order.accountId)
                    || !dataScope.inScope(order.ownerEmployeeId, order.branchId, order.teamId,
                        order.createdBy)) {
                    throw CrmSupport.validation("order_id", "VALIDATION_NOT_FOUND",
                        Map.of(CrmResponseKey.Json.ORDER_ID, req.orderId().toString()));
                }
            }
            if (req.contactId() != null) {
                CrmContact contact = contacts.find("tenantId = ?1 and id = ?2", tenantId,
                    req.contactId()).firstResult();
                if (contact == null || !req.accountId().equals(contact.accountId)) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_NOT_FOUND",
                        Map.of(CrmResponseKey.Json.CONTACT_ID, req.contactId().toString()));
                }
            }
            String subject = CrmSupport.maxLength(CrmSupport.requireText(req.subject(), "subject"),
                255, "subject");
            String description = CrmSupport.maxLength(CrmSupport.trimToNull(req.description()),
                8000, "description");
            TicketPriority priority = CrmSupport.requireEnum(TicketPriority.class,
                CrmSupport.parseEnum(TicketPriority.class, req.priority(), "priority", null),
                "priority");
            String categoryCode = CrmSupport.maxLength(CrmSupport.trimToNull(req.categoryCode()),
                64, "category_code");
            String serialNo = CrmSupport.maxLength(CrmSupport.trimToNull(req.serialNo()), 128,
                "serial_no");
            if (req.assigneeEmployeeId() != null) {
                requireActiveEmployee(tenantId, req.assigneeEmployeeId(), "assignee_employee_id");
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            Instant now = Instant.now();
            CrmSupportTicket ticket = new CrmSupportTicket();
            ticket.id = UUID.randomUUID();
            ticket.tenantId = tenantId;
            ticket.ticketCode = nextTicketCode(tenantId);
            ticket.accountId = account.id;
            ticket.orderId = req.orderId();
            ticket.contactId = req.contactId();
            ticket.serialNo = serialNo;
            ticket.subject = subject;
            ticket.description = description;
            ticket.priority = priority;
            ticket.categoryCode = categoryCode;
            ticket.status = TicketStatus.NEW;
            ticket.assigneeEmployeeId = req.assigneeEmployeeId();
            ticket.branchId = account.branchId;
            ticket.teamId = account.teamId;
            ticket.slaState = SlaState.ON_TRACK;
            ticket.pausedTotalSeconds = 0L;
            ticket.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
                ? null : req.customFieldsData();
            ticket.formVersion = CrmSupport.trimToNull(req.formVersion());
            ticket.createdBy = actorId;
            ticket.createdAt = now;
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
            applySlaPolicy(tenantId, ticket, priority, now);
            tickets.persist(ticket);
            Map<String, Object> dueDetail = new LinkedHashMap<>();
            dueDetail.put(CrmResponseKey.Json.POLICY_ID,
                ticket.slaPolicyId == null ? null : ticket.slaPolicyId.toString());
            dueDetail.put(CrmResponseKey.Json.PRIORITY, priority.name());
            dueDetail.put(CrmResponseKey.Json.FIRST_RESPONSE_DUE_AT,
                ticket.firstResponseDueAt == null ? null : ticket.firstResponseDueAt.toString());
            dueDetail.put(CrmResponseKey.Json.RESOLUTION_DUE_AT,
                ticket.resolutionDueAt == null ? null : ticket.resolutionDueAt.toString());
            recordSlaEvent(tenantId, ticket.id, SlaEventType.FIRST_RESPONSE_DUE_SET, actorId, now,
                dueDetail);
            audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "ticket", null,
                ticketSummary(ticket), "CREATE");
            forms.captureSnapshot(tenantId, actorId, "CRM_TICKET", ticket.id, ticket.branchId,
                ticket.customFieldsData, ticket.formVersion);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.TICKET_ID, ticket.id.toString());
            payload.put(CrmResponseKey.Json.TICKET_CODE, ticket.ticketCode);
            payload.put(CrmResponseKey.Json.ENTITY_CODE, ticket.ticketCode);
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
            payload.put(CrmResponseKey.Json.PRIORITY, priority.name());
            payload.put(CrmResponseKey.Json.STATUS, ticket.status.name());
            payload.put(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID,
                ticket.assigneeEmployeeId == null ? null : ticket.assigneeEmployeeId.toString());
            payload.put("notification_type", "CRM_TICKET_CREATED");
            payload.put("severity", "INFO");
            events.publish(tenantId, "crm.ticket.created", "ticket", ticket.id.toString(), payload,
                "crm-ticket-created:" + ticket.id);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-ticket-create", idem), "crm.ticket.created", "crm",
                    ticket.id.toString(), "CREATED");
            }
            return toDetail(tenantId, ticket);
        });
    }

    public TicketDetailDto update(UUID tenantId, UUID actorId, UUID id, UpdateTicketRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TICKET_UPDATE");
            CrmSupportTicket ticket = requireTicket(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (ticket.status == TicketStatus.CLOSED || ticket.status == TicketStatus.CANCELLED) {
                throw invalidTransition(ticket.status, ticket.status);
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.subject() != null) {
                String subject = CrmSupport.maxLength(CrmSupport.requireText(req.subject(), "subject"),
                    255, "subject");
                changes.add(new CrmAuditService.Change("subject", ticket.subject, subject));
                ticket.subject = subject;
            }
            if (req.description() != null) {
                String description = CrmSupport.maxLength(
                    CrmSupport.trimToNull(req.description()), 8000, "description");
                changes.add(new CrmAuditService.Change("description", ticket.description,
                    description));
                ticket.description = description;
            }
            if (req.categoryCode() != null) {
                String categoryCode = CrmSupport.maxLength(
                    CrmSupport.trimToNull(req.categoryCode()), 64, "category_code");
                changes.add(new CrmAuditService.Change("category_code", ticket.categoryCode,
                    categoryCode));
                ticket.categoryCode = categoryCode;
            }
            if (req.serialNo() != null) {
                String serialNo = CrmSupport.maxLength(CrmSupport.trimToNull(req.serialNo()), 128,
                    "serial_no");
                changes.add(new CrmAuditService.Change("serial_no", ticket.serialNo, serialNo));
                ticket.serialNo = serialNo;
            }
            if (req.customFieldsData() != null) {
                if (!req.customFieldsData().isNull() && !req.customFieldsData().isObject()) {
                    throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID",
                        Map.of());
                }
                ticket.customFieldsData = req.customFieldsData().isNull() ? null
                    : req.customFieldsData();
                changes.add(new CrmAuditService.Change("custom_fields_data", "previous", "updated"));
            }
            if (req.formVersion() != null) {
                ticket.formVersion = CrmSupport.trimToNull(req.formVersion());
            }
            Instant now = Instant.now();
            if (req.priority() != null) {
                TicketPriority priority = CrmSupport.requireEnum(TicketPriority.class,
                    CrmSupport.parseEnum(TicketPriority.class, req.priority(), "priority", null),
                    "priority");
                if (priority != ticket.priority) {
                    changes.add(new CrmAuditService.Change("priority",
                        ticket.priority == null ? null : ticket.priority.name(), priority.name()));
                    ticket.priority = priority;
                    applySlaPolicy(tenantId, ticket, priority, now);
                    Map<String, Object> detail = new LinkedHashMap<>();
                    detail.put(CrmResponseKey.Json.POLICY_ID,
                        ticket.slaPolicyId == null ? null : ticket.slaPolicyId.toString());
                    detail.put(CrmResponseKey.Json.PRIORITY, priority.name());
                    detail.put(CrmResponseKey.Json.FIRST_RESPONSE_DUE_AT,
                        ticket.firstResponseDueAt == null ? null
                            : ticket.firstResponseDueAt.toString());
                    detail.put(CrmResponseKey.Json.RESOLUTION_DUE_AT,
                        ticket.resolutionDueAt == null ? null
                            : ticket.resolutionDueAt.toString());
                    recordSlaEvent(tenantId, ticket.id, SlaEventType.FIRST_RESPONSE_DUE_SET,
                        actorId, now, detail);
                }
            }
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
            audit.recordChanges(tenantId, actorId, "TICKET", ticket.id, "UPDATE", changes);
            return toDetail(tenantId, ticket);
        });
    }

    public TicketDetailDto assign(UUID tenantId, UUID actorId, UUID id, AssignTicketRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TICKET_ASSIGN");
            if (req == null || req.assigneeEmployeeId() == null) {
                throw CrmSupport.validation("assignee_employee_id", "VALIDATION_REQUIRED",
                    Map.of());
            }
            CrmSupportTicket ticket = requireTicket(tenantId, id);
            if (ticket.status == TicketStatus.CLOSED || ticket.status == TicketStatus.CANCELLED) {
                throw invalidTransition(ticket.status, ticket.status);
            }
            requireActiveEmployee(tenantId, req.assigneeEmployeeId(), "assignee_employee_id");
            if (!dataScope.isEmployeeInScope(req.assigneeEmployeeId())) {
                throw CrmSupport.dataScopeDenied(dataScope.scopeName());
            }
            UUID previous = ticket.assigneeEmployeeId;
            ticket.assigneeEmployeeId = req.assigneeEmployeeId();
            if (ticket.status == TicketStatus.NEW) {
                ticket.status = TicketStatus.OPEN;
            }
            Instant now = Instant.now();
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
            List<CrmAuditService.Change> changes = new ArrayList<>();
            changes.add(new CrmAuditService.Change("assignee_employee_id",
                previous == null ? null : previous.toString(),
                req.assigneeEmployeeId().toString()));
            changes.add(new CrmAuditService.Change("status",
                ticket.status == TicketStatus.OPEN ? TicketStatus.NEW.name()
                    : ticket.status.name(),
                ticket.status.name()));
            audit.recordChanges(tenantId, actorId, "TICKET", ticket.id, "ASSIGN", changes);
            String note = CrmSupport.maxLength(CrmSupport.trimToNull(req.note()), 500, "note");
            if (note != null) {
                audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "assign_note", null, note,
                    "ASSIGN");
            }
            return toDetail(tenantId, ticket);
        });
    }

    public TicketDetailDto changeStatus(UUID tenantId, UUID actorId, UUID id,
                                        ChangeTicketStatusRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TICKET_STATUS");
            if (req == null || req.status() == null) {
                throw CrmSupport.validation("status", "VALIDATION_REQUIRED", Map.of());
            }
            TicketStatus target = CrmSupport.requireEnum(TicketStatus.class,
                CrmSupport.parseEnum(TicketStatus.class, req.status(), "status", null), "status");
            if (target == TicketStatus.CLOSED) {
                throw invalidTransition(null, target);
            }
            CrmSupportTicket ticket = requireTicket(tenantId, id);
            if (ticket.status == target) {
                return toDetail(tenantId, ticket);
            }
            if (!allowedTransitions(ticket.status).contains(target)) {
                throw invalidTransition(ticket.status, target);
            }
            Instant now = Instant.now();
            TicketStatus oldStatus = ticket.status;
            if (oldStatus == TicketStatus.WAITING_CUSTOMER && ticket.pausedAt != null) {
                resumeSla(tenantId, actorId, ticket, now);
            }
            if (target == TicketStatus.WAITING_CUSTOMER) {
                ticket.pausedAt = now;
                ticket.slaState = SlaState.PAUSED;
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put(CrmResponseKey.Json.STATUS, target.name());
                recordSlaEvent(tenantId, ticket.id, SlaEventType.PAUSE, actorId, now, detail);
            }
            if (ticket.firstRespondedAt == null
                && (target == TicketStatus.IN_PROGRESS || target == TicketStatus.RESOLVED
                    || target == TicketStatus.WAITING_CUSTOMER)) {
                ticket.firstRespondedAt = now;
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put(CrmResponseKey.Json.STATUS, target.name());
                detail.put(CrmResponseKey.Json.FIRST_RESPONDED_AT, now.toString());
                recordSlaEvent(tenantId, ticket.id, SlaEventType.RESPONSE_LOG, actorId, now,
                    detail);
            }
            if (oldStatus == TicketStatus.CLOSED && target == TicketStatus.IN_PROGRESS) {
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put(CrmResponseKey.Json.STATUS, target.name());
                recordSlaEvent(tenantId, ticket.id, SlaEventType.REOPEN, actorId, now, detail);
                ticket.closedAt = null;
                ticket.closedBy = null;
                ticket.slaState = SlaState.ON_TRACK;
            }
            ticket.status = target;
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "status", oldStatus.name(),
                target.name(), "STATUS_CHANGE");
            String note = CrmSupport.maxLength(CrmSupport.trimToNull(req.note()), 500, "note");
            if (note != null) {
                audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "status_note", null, note,
                    "STATUS_CHANGE");
            }
            return toDetail(tenantId, ticket);
        });
    }

    public TicketDetailDto close(UUID tenantId, UUID actorId, UUID id, CloseTicketRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TICKET_CLOSE");
            CrmSupportTicket ticket = requireTicket(tenantId, id);
            if (ticket.status == TicketStatus.CLOSED) {
                return toDetail(tenantId, ticket);
            }
            if (ticket.status == TicketStatus.CANCELLED) {
                throw invalidTransition(ticket.status, TicketStatus.CLOSED);
            }
            String resolutionNote = CrmSupport.maxLength(
                CrmSupport.requireText(req == null ? null : req.resolutionNote(),
                    "resolution_note"), 2000, "resolution_note");
            Instant now = Instant.now();
            TicketStatus oldStatus = ticket.status;
            if (ticket.pausedAt != null) {
                long paused = Math.max(0, Duration.between(ticket.pausedAt, now).getSeconds());
                ticket.pausedTotalSeconds = (ticket.pausedTotalSeconds == null ? 0L
                    : ticket.pausedTotalSeconds) + paused;
                ticket.pausedAt = null;
            }
            ticket.status = TicketStatus.CLOSED;
            ticket.closedAt = now;
            ticket.closedBy = actorId;
            ticket.slaState = SlaState.CLOSED;
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "status", oldStatus.name(),
                TicketStatus.CLOSED.name(), "CLOSE");
            audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "sla_state", null,
                SlaState.CLOSED.name(), "CLOSE");
            audit.recordDiff(tenantId, actorId, "TICKET", ticket.id, "resolution_note", null,
                resolutionNote, "CLOSE");
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put(CrmResponseKey.Json.STATUS, TicketStatus.CLOSED.name());
            recordSlaEvent(tenantId, ticket.id, SlaEventType.CLOSE, actorId, now, detail);
            Map<String, Object> closedPayload = new LinkedHashMap<>();
            closedPayload.put(CrmResponseKey.Json.TICKET_ID, ticket.id.toString());
            closedPayload.put(CrmResponseKey.Json.TICKET_CODE, ticket.ticketCode);
            closedPayload.put(CrmResponseKey.Json.ENTITY_CODE, ticket.ticketCode);
            closedPayload.put(CrmResponseKey.Json.ACCOUNT_ID,
                ticket.accountId == null ? null : ticket.accountId.toString());
            closedPayload.put(CrmResponseKey.Json.STATUS, TicketStatus.CLOSED.name());
            closedPayload.put("notification_type", "CRM_TICKET_CLOSED");
            closedPayload.put("severity", "INFO");
            events.publish(tenantId, "crm.ticket.closed", "ticket", ticket.id.toString(),
                closedPayload, "crm-ticket-closed:" + ticket.id);
            if (csatEnabled(tenantId)) {
                CrmCsatResponse csat = new CrmCsatResponse();
                csat.id = UUID.randomUUID();
                csat.tenantId = tenantId;
                csat.ticketId = ticket.id;
                csat.accountId = ticket.accountId;
                csat.contactId = ticket.contactId;
                csat.status = CsatStatus.PENDING;
                csat.channel = CsatChannel.IN_APP;
                csat.createdBy = actorId;
                csat.createdAt = now;
                csat.updatedBy = actorId;
                csat.updatedAt = now;
                csatResponses.persist(csat);
                audit.recordDiff(tenantId, actorId, "CSAT_RESPONSE", csat.id, "status", null,
                    CsatStatus.PENDING.name(), "TICKET_CLOSED");
                publishCsatRequested(tenantId, ticket, csat, "crm-csat-requested:" + csat.id);
            }
            return toDetail(tenantId, ticket);
        });
    }

    // ------------------------------------------------------------------
    // Subresources
    // ------------------------------------------------------------------

    public PageResult<TicketSlaEventDto> slaEventPage(UUID tenantId, UUID id, int page,
                                                      Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireTicket(tenantId, id);
            List<CrmTicketSlaEvent> rows = new ArrayList<>(slaEvents.find(
                "tenantId = ?1 and ticketId = ?2 order by occurredAt asc, id asc", tenantId, id)
                .list());
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<TicketSlaEventDto> items = rows.subList(from, Math.min(from + safeSize, rows.size()))
                .stream().map(CrmTicketService::toSlaEventDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public List<CsatResponseDto> csatOfTicket(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            requireTicket(tenantId, id);
            return csatResponses.find("tenantId = ?1 and ticketId = ?2 order by createdAt asc",
                tenantId, id).list().stream().map(CrmTicketService::toCsatDto).toList();
        });
    }

    // ------------------------------------------------------------------
    // CSAT
    // ------------------------------------------------------------------

    public CsatResponseDto sendCsat(UUID tenantId, UUID actorId, UUID ticketId,
                                    SendCsatRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CSAT_SEND");
            if (!csatEnabled(tenantId)) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_CSAT_DISABLED, Map.of());
            }
            CrmSupportTicket ticket = requireTicket(tenantId, ticketId);
            CrmCsatResponse csat = csatResponses.find(
                "tenantId = ?1 and ticketId = ?2 order by createdAt desc", tenantId, ticket.id)
                .firstResult();
            if (csat == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_CSAT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.TICKET_ID, ticket.id.toString()));
            }
            if (csat.status == CsatStatus.RESPONDED) {
                return toCsatDto(csat);
            }
            CsatChannel channel = CrmSupport.parseEnum(CsatChannel.class,
                req == null ? null : req.channel(), "channel", CsatChannel.IN_APP);
            if (req != null && req.contactId() != null) {
                CrmContact contact = contacts.find("tenantId = ?1 and id = ?2", tenantId,
                    req.contactId()).firstResult();
                if (contact == null || !contact.accountId.equals(ticket.accountId)) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_NOT_FOUND",
                        Map.of(CrmResponseKey.Json.CONTACT_ID, req.contactId().toString()));
                }
                csat.contactId = req.contactId();
            }
            Instant now = Instant.now();
            CsatStatus oldStatus = csat.status;
            csat.status = CsatStatus.SENT;
            csat.sentAt = now;
            csat.channel = channel;
            csat.updatedBy = actorId;
            csat.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "CSAT_RESPONSE", csat.id, "status",
                oldStatus == null ? null : oldStatus.name(), CsatStatus.SENT.name(), "SEND");
            audit.recordDiff(tenantId, actorId, "CSAT_RESPONSE", csat.id, "channel", null,
                channel.name(), "SEND");
            publishCsatRequested(tenantId, ticket, csat, "crm-csat-sent:" + csat.id);
            return toCsatDto(csat);
        });
    }

    public CsatResponseDto submitCsat(UUID tenantId, UUID actorId, UUID csatId,
                                      SubmitCsatRequest req) {
        return tx.run(tenantId, () -> {
            if (!csatEnabled(tenantId)) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_CSAT_DISABLED, Map.of());
            }
            if (req == null || req.score() == null) {
                throw CrmSupport.validation("score", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.score() < 1 || req.score() > 5) {
                throw CrmSupport.validation("score", "VALIDATION_RANGE",
                    Map.of("min", 1, "max", 5));
            }
            CrmCsatResponse csat = csatId == null ? null
                : csatResponses.find("tenantId = ?1 and id = ?2", tenantId, csatId).firstResult();
            if (csat == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_CSAT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.CSAT_RESPONSE_ID,
                        csatId == null ? "" : csatId.toString()));
            }
            CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2", tenantId,
                csat.ticketId).firstResult();
            if (ticket == null || !inScope(ticket)) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_CSAT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.CSAT_RESPONSE_ID, csat.id.toString()));
            }
            if (csat.status == CsatStatus.RESPONDED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_CSAT_ALREADY_RESPONDED,
                    Map.of(CrmResponseKey.Json.CSAT_RESPONSE_ID, csat.id.toString()));
            }
            if (csat.status == CsatStatus.CANCELLED || csat.status == CsatStatus.EXPIRED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_CSAT_ALREADY_RESPONDED,
                    Map.of(CrmResponseKey.Json.STATUS, csat.status.name()));
            }
            String comment = CrmSupport.maxLength(CrmSupport.trimToNull(req.comment()), 1000,
                "comment");
            CsatChannel channel = CrmSupport.parseEnum(CsatChannel.class, req.channel(), "channel",
                csat.channel == null ? CsatChannel.IN_APP : csat.channel);
            Instant now = Instant.now();
            CsatStatus oldStatus = csat.status;
            Integer oldScore = csat.score;
            csat.score = req.score();
            csat.comment = comment;
            csat.channel = channel;
            csat.status = CsatStatus.RESPONDED;
            csat.respondedAt = now;
            csat.updatedBy = actorId;
            csat.updatedAt = now;
            audit.recordChanges(tenantId, actorId, "CSAT_RESPONSE", csat.id, "RESPOND",
                List.of(new CrmAuditService.Change("status",
                        oldStatus == null ? null : oldStatus.name(), CsatStatus.RESPONDED.name()),
                    new CrmAuditService.Change("score", oldScore, req.score()),
                    new CrmAuditService.Change("channel", null, channel.name())));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.CSAT_RESPONSE_ID, csat.id.toString());
            payload.put(CrmResponseKey.Json.TICKET_ID, csat.ticketId.toString());
            payload.put(CrmResponseKey.Json.ACCOUNT_ID,
                csat.accountId == null ? null : csat.accountId.toString());
            payload.put(CrmResponseKey.Json.SCORE, csat.score);
            payload.put(CrmResponseKey.Json.CHANNEL, channel.name());
            payload.put("notification_type", "CRM_CSAT_RESPONDED");
            payload.put("severity", "INFO");
            events.publish(tenantId, "crm.csat.responded", "csat", csat.id.toString(), payload,
                "crm-csat-responded:" + csat.id);
            return toCsatDto(csat);
        });
    }

    public PageResult<CsatResponseDto> listCsat(UUID tenantId, CsatFilter filter) {
        CsatFilter f = filter == null
            ? new CsatFilter(null, null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", CSAT_SORT);
        String direction = CrmSupport.direction(f.direction(), "desc");
        CsatStatus status = CrmSupport.parseEnum(CsatStatus.class, f.status(), "status", null);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            List<CrmCsatResponse> rows = new ArrayList<>();
            for (CrmCsatResponse c : csatResponses.find("tenantId = ?1", tenantId).list()) {
                if (status != null && c.status != status) continue;
                if (f.accountId() != null && !f.accountId().equals(c.accountId)) continue;
                if (f.ticketId() != null && !f.ticketId().equals(c.ticketId)) continue;
                if (!inDateRange(c.createdAt, f.dateFrom(), f.dateTo())) continue;
                CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2", tenantId,
                    c.ticketId).firstResult();
                if (ticket == null || !inScope(ticket)) continue;
                rows.add(c);
            }
            Comparator<CrmCsatResponse> cmp = switch (sort) {
                case "responded_at" -> Comparator.comparing(c -> c.respondedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "score" -> Comparator.comparing(c -> c.score,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(c -> c.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<CsatResponseDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmTicketService::toCsatDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    // ------------------------------------------------------------------
    // SLA computation helpers
    // ------------------------------------------------------------------

    private void applySlaPolicy(UUID tenantId, CrmSupportTicket ticket, TicketPriority priority,
                                Instant now) {
        CrmSlaPolicy policy = slaPolicies.find(
            "tenantId = ?1 and priority = ?2 and isActive = true order by createdAt asc",
            tenantId, priority).firstResult();
        BigDecimal firstHours;
        BigDecimal resolutionHours;
        if (policy != null) {
            ticket.slaPolicyId = policy.id;
            firstHours = policy.firstResponseHours;
            resolutionHours = policy.resolutionHours;
        } else {
            ticket.slaPolicyId = null;
            BigDecimal[] defaults = defaultSlaHours(priority);
            firstHours = defaults[0];
            resolutionHours = defaults[1];
        }
        Instant base = ticket.createdAt == null ? now : ticket.createdAt;
        ticket.firstResponseDueAt = ticket.firstRespondedAt == null && firstHours != null
            ? plusHours(base, firstHours) : ticket.firstResponseDueAt;
        ticket.resolutionDueAt = resolutionHours == null ? ticket.resolutionDueAt
            : plusHours(base, resolutionHours);
    }

    private static BigDecimal[] defaultSlaHours(TicketPriority priority) {
        if (priority == null) {
            return new BigDecimal[] {new BigDecimal("8"), new BigDecimal("48")};
        }
        return switch (priority) {
            case URGENT -> new BigDecimal[] {new BigDecimal("2"), new BigDecimal("8")};
            case HIGH -> new BigDecimal[] {new BigDecimal("4"), new BigDecimal("24")};
            case MEDIUM -> new BigDecimal[] {new BigDecimal("8"), new BigDecimal("48")};
            case LOW -> new BigDecimal[] {new BigDecimal("24"), new BigDecimal("72")};
        };
    }

    private static Instant plusHours(Instant base, BigDecimal hours) {
        long seconds = hours.multiply(new BigDecimal("3600"))
            .setScale(0, RoundingMode.HALF_UP).longValue();
        return base.plusSeconds(Math.max(1, seconds));
    }

    private void resumeSla(UUID tenantId, UUID actorId, CrmSupportTicket ticket, Instant now) {
        long paused = Math.max(0, Duration.between(ticket.pausedAt, now).getSeconds());
        ticket.pausedTotalSeconds = (ticket.pausedTotalSeconds == null ? 0L
            : ticket.pausedTotalSeconds) + paused;
        if (ticket.firstResponseDueAt != null) {
            ticket.firstResponseDueAt = ticket.firstResponseDueAt.plusSeconds(paused);
        }
        if (ticket.resolutionDueAt != null) {
            ticket.resolutionDueAt = ticket.resolutionDueAt.plusSeconds(paused);
        }
        ticket.pausedAt = null;
        ticket.slaState = SlaState.ON_TRACK;
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("paused_seconds", paused);
        detail.put(CrmResponseKey.Json.FIRST_RESPONSE_DUE_AT,
            ticket.firstResponseDueAt == null ? null : ticket.firstResponseDueAt.toString());
        detail.put(CrmResponseKey.Json.RESOLUTION_DUE_AT,
            ticket.resolutionDueAt == null ? null : ticket.resolutionDueAt.toString());
        recordSlaEvent(tenantId, ticket.id, SlaEventType.RESUME, actorId, now, detail);
    }

    private void recordSlaEvent(UUID tenantId, UUID ticketId, SlaEventType type, UUID actorId,
                                Instant occurredAt, Map<String, Object> detail) {
        CrmTicketSlaEvent event = new CrmTicketSlaEvent();
        event.id = UUID.randomUUID();
        event.tenantId = tenantId;
        event.ticketId = ticketId;
        event.eventType = type;
        event.occurredAt = occurredAt;
        event.actorId = actorId;
        event.detail = detail == null ? null : objectMapper.valueToTree(detail);
        event.createdAt = occurredAt;
        slaEvents.persist(event);
    }

    private void publishCsatRequested(UUID tenantId, CrmSupportTicket ticket, CrmCsatResponse csat,
                                      String idemKey) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.CSAT_RESPONSE_ID, csat.id.toString());
        payload.put(CrmResponseKey.Json.TICKET_ID, ticket.id.toString());
        payload.put(CrmResponseKey.Json.TICKET_CODE, ticket.ticketCode);
        payload.put(CrmResponseKey.Json.ENTITY_CODE, ticket.ticketCode);
        payload.put(CrmResponseKey.Json.ACCOUNT_ID,
            ticket.accountId == null ? null : ticket.accountId.toString());
        payload.put(CrmResponseKey.Json.CONTACT_ID,
            csat.contactId == null ? null : csat.contactId.toString());
        payload.put(CrmResponseKey.Json.CHANNEL,
            csat.channel == null ? null : csat.channel.name());
        payload.put("notification_type", "CRM_CSAT_REQUESTED");
        payload.put("severity", "INFO");
        events.publish(tenantId, "crm.csat.requested", "csat", csat.id.toString(), payload,
            idemKey);
    }

    private boolean csatEnabled(UUID tenantId) {
        CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
            settingsService.findOrNull(tenantId));
        return !Boolean.FALSE.equals(settings.csatEnabled);
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmSupportTicket requireTicket(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_TICKET_NOT_FOUND, Map.of());
        }
        CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (ticket == null || !inScope(ticket)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_TICKET_NOT_FOUND,
                Map.of(CrmResponseKey.Json.TICKET_ID, id.toString()));
        }
        return ticket;
    }

    private TicketDetailDto toDetail(UUID tenantId, CrmSupportTicket t) {
        return new TicketDetailDto(t.id, t.ticketCode, t.accountId, accountDisplay(tenantId, t.accountId),
            t.orderId, t.contactId, t.serialNo, t.subject, t.description,
            t.priority == null ? null : t.priority.name(), t.categoryCode,
            t.status == null ? null : t.status.name(), t.assigneeEmployeeId,
            assigneeDisplay(t.assigneeEmployeeId), t.branchId, t.teamId, t.slaPolicyId,
            t.slaState == null ? null : t.slaState.name(), t.firstResponseDueAt,
            t.resolutionDueAt, t.firstRespondedAt, t.pausedAt, t.pausedTotalSeconds, t.closedAt,
            t.closedBy, resolutionNote(tenantId, t.id), t.customFieldsData, t.formVersion,
            t.archivedAt, t.createdAt, t.updatedAt);
    }

    private TicketListItemDto toListItem(UUID tenantId, CrmSupportTicket t) {
        return new TicketListItemDto(t.id, t.ticketCode, t.accountId,
            accountDisplay(tenantId, t.accountId), t.orderId, t.serialNo, t.subject,
            t.priority == null ? null : t.priority.name(), t.status == null ? null : t.status.name(),
            t.assigneeEmployeeId, assigneeDisplay(t.assigneeEmployeeId),
            t.slaState == null ? null : t.slaState.name(), t.firstResponseDueAt,
            t.resolutionDueAt, t.pausedTotalSeconds, t.closedAt, t.branchId, t.createdAt,
            t.updatedAt);
    }

    private static TicketSlaEventDto toSlaEventDto(CrmTicketSlaEvent e) {
        return new TicketSlaEventDto(e.id, e.ticketId,
            e.eventType == null ? null : e.eventType.name(), e.occurredAt, e.actorId, e.detail,
            e.createdAt);
    }

    private static CsatResponseDto toCsatDto(CrmCsatResponse c) {
        return new CsatResponseDto(c.id, c.ticketId, c.accountId, c.contactId, c.score,
            c.status == null ? null : c.status.name(), c.comment,
            c.channel == null ? null : c.channel.name(), c.sentAt, c.respondedAt, c.formId,
            c.formVersion, c.createdAt, c.updatedAt);
    }

    private String resolutionNote(UUID tenantId, UUID ticketId) {
        CrmFieldDiff diff = fieldDiffs.find(
            "tenantId = ?1 and entityType = 'TICKET' and entityId = ?2 and fieldName = 'resolution_note' "
                + "order by changedAt desc, id desc", tenantId, ticketId).firstResult();
        if (diff == null || diff.newValue == null || diff.newValue.isNull()) {
            return null;
        }
        return diff.newValue.isTextual() ? diff.newValue.asText() : diff.newValue.toString();
    }

    private boolean inScope(CrmSupportTicket t) {
        return dataScope.inScope(t.assigneeEmployeeId, t.branchId, t.teamId, t.createdBy);
    }

    private boolean accountInScope(CrmAccount account) {
        return dataScope.inScope(account.ownerEmployeeId, account.branchId, account.teamId,
            account.createdBy);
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

    private String assigneeDisplay(UUID employeeId) {
        if (employeeId == null) {
            return null;
        }
        return ctx.employeeDisplay(employeeId);
    }

    private void requireActiveEmployee(UUID tenantId, UUID employeeId, String field) {
        EmployeeIdentityView employee = ctx.findEmployee(employeeId).orElse(null);
        if (employee == null || !"ACTIVE".equalsIgnoreCase(employee.status())) {
            throw CrmSupport.validation(field, "VALIDATION_NOT_FOUND",
                Map.of(field, employeeId.toString()));
        }
    }

    private static Set<TicketStatus> allowedTransitions(TicketStatus from) {
        if (from == null) {
            return EnumSet.noneOf(TicketStatus.class);
        }
        return switch (from) {
            case NEW -> EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS,
                TicketStatus.WAITING_CUSTOMER, TicketStatus.RESOLVED, TicketStatus.CANCELLED);
            case OPEN -> EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.WAITING_CUSTOMER,
                TicketStatus.RESOLVED, TicketStatus.CANCELLED);
            case IN_PROGRESS -> EnumSet.of(TicketStatus.WAITING_CUSTOMER, TicketStatus.RESOLVED,
                TicketStatus.CANCELLED);
            case WAITING_CUSTOMER -> EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS,
                TicketStatus.RESOLVED, TicketStatus.CANCELLED);
            case RESOLVED -> EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED);
            case CLOSED -> EnumSet.of(TicketStatus.IN_PROGRESS);
            case CANCELLED -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    private static com.vn9melody.openerp.plugin.sdk.api.ApiException invalidTransition(
            TicketStatus from, TicketStatus to) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.FROM, from == null ? "" : from.name());
        params.put(CrmResponseKey.Json.TO, to == null ? "" : to.name());
        return CrmSupport.conflict(CrmErrorCode.CRM_TICKET_INVALID_TRANSITION, params);
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult() != null;
    }

    private CrmSupportTicket findIdempotentTicket(UUID tenantId, String prefix, String key) {
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return tickets.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String nextTicketCode(UUID tenantId) {
        long n = tickets.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String code = String.format("TKT-%05d", n);
            if (tickets.count("tenantId = ?1 and ticketCode = ?2", tenantId, code) == 0) {
                return code;
            }
        }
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

    private static Map<String, Object> ticketSummary(CrmSupportTicket t) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.TICKET_CODE, t.ticketCode);
        map.put(CrmResponseKey.Json.STATUS, t.status == null ? null : t.status.name());
        map.put(CrmResponseKey.Json.PRIORITY, t.priority == null ? null : t.priority.name());
        map.put(CrmResponseKey.Json.SUBJECT, t.subject);
        return map;
    }
}
