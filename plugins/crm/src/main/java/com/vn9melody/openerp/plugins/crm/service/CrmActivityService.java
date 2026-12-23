package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.UpdateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturn;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Group L — Activities timeline (DES-API §5.12). Entity-scoped, data-scope
 * aware; SYSTEM/EMAIL timeline rows are protected from edit/delete.
 */
@ApplicationScoped
public class CrmActivityService {

    private static final List<String> SORT_FIELDS = List.of("happened_at", "created_at");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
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

    public record ActivityFilter(String entityType, UUID entityId, String activityType,
                                 UUID ownerEmployeeId, LocalDate happenedFrom,
                                 LocalDate happenedTo, String q, int page, Integer size,
                                 String sort, String direction) {}

    public record EntityRef(UUID branchId, UUID ownerEmployeeId) {}

    public PageResult<ActivityDto> list(UUID tenantId, ActivityFilter filter) {
        ActivityFilter f = filter == null ? new ActivityFilter(null, null, null, null, null, null,
            null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "happened_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        CrmEntityType entityType = CrmSupport.parseEnum(CrmEntityType.class, f.entityType(),
            "entity_type", null);
        ActivityType activityType = CrmSupport.parseEnum(ActivityType.class, f.activityType(),
            "activity_type", null);
        CrmSupport.validateDateRange(f.happenedFrom(), f.happenedTo(), "happened_at");
        return tx.run(tenantId, () -> {
            List<CrmActivity> rows = new ArrayList<>();
            for (CrmActivity activity : activities.find("tenantId = ?1", tenantId).list()) {
                if (!inScope(activity)) continue;
                if (entityType != null && activity.entityType != entityType) continue;
                if (f.entityId() != null && !f.entityId().equals(activity.entityId)) continue;
                if (activityType != null && activity.activityType != activityType) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(activity.ownerEmployeeId)) continue;
                if (!inDateRange(activity.happenedAt, f.happenedFrom(), f.happenedTo())) continue;
                if (!matchesQuery(activity, f.q())) continue;
                rows.add(activity);
            }
            return page(rows, sort, direction, page, size);
        });
    }

    public PageResult<ActivityDto> listForEntity(UUID tenantId, CrmEntityType entityType,
                                                 UUID entityId, int page, Integer size,
                                                 String sort, String direction,
                                                 String activityTypeRaw, LocalDate from,
                                                 LocalDate to, String q) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "happened_at", SORT_FIELDS);
        String safeDirection = CrmSupport.direction(direction, "desc");
        ActivityType activityType = CrmSupport.parseEnum(ActivityType.class, activityTypeRaw,
            "activity_type", null);
        CrmSupport.validateDateRange(from, to, "happened_at");
        return tx.run(tenantId, () -> {
            List<CrmActivity> rows = new ArrayList<>();
            for (CrmActivity activity : activities.find(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3", tenantId, entityType,
                    entityId).list()) {
                if (activityType != null && activity.activityType != activityType) continue;
                if (!inDateRange(activity.happenedAt, from, to)) continue;
                if (!matchesQuery(activity, q)) continue;
                rows.add(activity);
            }
            return page(rows, safeSort, safeDirection, safePage, safeSize);
        });
    }

    public PageResult<ActivityDto> listForAccount(UUID tenantId, UUID accountId, int page,
                                                  Integer size, String sort, String direction,
                                                  String activityTypeRaw, LocalDate from,
                                                  LocalDate to, String q) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "happened_at", SORT_FIELDS);
        String safeDirection = CrmSupport.direction(direction, "desc");
        ActivityType activityType = CrmSupport.parseEnum(ActivityType.class, activityTypeRaw,
            "activity_type", null);
        CrmSupport.validateDateRange(from, to, "happened_at");
        return tx.run(tenantId, () -> {
            Set<UUID> contactIds = new LinkedHashSet<>();
            for (CrmContact contact : contacts.find("tenantId = ?1 and accountId = ?2", tenantId,
                    accountId).list()) {
                contactIds.add(contact.id);
            }
            Set<UUID> opportunityIds = new LinkedHashSet<>();
            for (CrmOpportunity opp : opportunities.find("tenantId = ?1 and accountId = ?2",
                    tenantId, accountId).list()) {
                opportunityIds.add(opp.id);
            }
            Set<UUID> quotationIds = new LinkedHashSet<>();
            for (CrmQuotation quote : quotations.find("tenantId = ?1 and accountId = ?2", tenantId,
                    accountId).list()) {
                quotationIds.add(quote.id);
            }
            List<CrmActivity> rows = new ArrayList<>();
            for (CrmActivity activity : activities.find("tenantId = ?1", tenantId).list()) {
                if (!inScope(activity)) continue;
                boolean related = (activity.entityType == CrmEntityType.ACCOUNT
                    && accountId.equals(activity.entityId))
                    || (activity.entityType == CrmEntityType.CONTACT
                        && contactIds.contains(activity.entityId))
                    || (activity.entityType == CrmEntityType.OPPORTUNITY
                        && opportunityIds.contains(activity.entityId))
                    || (activity.entityType == CrmEntityType.QUOTATION
                        && quotationIds.contains(activity.entityId));
                if (!related) continue;
                if (activityType != null && activity.activityType != activityType) continue;
                if (!inDateRange(activity.happenedAt, from, to)) continue;
                if (!matchesQuery(activity, q)) continue;
                rows.add(activity);
            }
            return page(rows, safeSort, safeDirection, safePage, safeSize);
        });
    }

    public List<ActivityDto> recentForAccount(UUID tenantId, UUID accountId, int limit) {
        return tx.run(tenantId, () -> {
            Set<UUID> contactIds = new LinkedHashSet<>();
            for (CrmContact contact : contacts.find("tenantId = ?1 and accountId = ?2", tenantId,
                    accountId).list()) {
                contactIds.add(contact.id);
            }
            Set<UUID> opportunityIds = new LinkedHashSet<>();
            for (CrmOpportunity opp : opportunities.find("tenantId = ?1 and accountId = ?2",
                    tenantId, accountId).list()) {
                opportunityIds.add(opp.id);
            }
            List<CrmActivity> rows = new ArrayList<>();
            for (CrmActivity activity : activities.find("tenantId = ?1", tenantId).list()) {
                if (!inScope(activity)) continue;
                boolean related = (activity.entityType == CrmEntityType.ACCOUNT
                    && accountId.equals(activity.entityId))
                    || (activity.entityType == CrmEntityType.CONTACT
                        && contactIds.contains(activity.entityId))
                    || (activity.entityType == CrmEntityType.OPPORTUNITY
                        && opportunityIds.contains(activity.entityId));
                if (related) {
                    rows.add(activity);
                }
            }
            rows.sort(Comparator.comparing((CrmActivity a) -> a.happenedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
            return rows.stream().limit(Math.max(0, limit)).map(this::toDto).toList();
        });
    }

    public List<ActivityDto> listAllForEntity(UUID tenantId, CrmEntityType entityType,
                                              UUID entityId) {
        return tx.run(tenantId, () -> activities.find(
                "tenantId = ?1 and entityType = ?2 and entityId = ?3 order by happenedAt desc",
                tenantId, entityType, entityId).list().stream().map(this::toDto).toList());
    }

    public ActivityDto create(UUID tenantId, UUID actorId, CreateActivityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACTIVITY_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmEntityType entityType = CrmSupport.requireEnum(CrmEntityType.class,
                CrmSupport.parseEnum(CrmEntityType.class, req.entityType(), "entity_type", null),
                "entity_type");
            if (req.entityId() == null) {
                throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
            }
            return createInternal(tenantId, actorId, entityType, req.entityId(), req);
        });
    }

    public ActivityDto createForEntity(UUID tenantId, UUID actorId, CrmEntityType entityType,
                                       UUID entityId, CreateActivityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACTIVITY_CREATE");
            CreateActivityRequest r = req == null
                ? new CreateActivityRequest(null, null, null, null, null, null, null, null, null)
                : req;
            return createInternal(tenantId, actorId, entityType, entityId, r);
        });
    }

    private ActivityDto createInternal(UUID tenantId, UUID actorId, CrmEntityType entityType,
                                       UUID entityId, CreateActivityRequest req) {
        EntityRef ref = requireEntityInScope(tenantId, entityType, entityId);
        ActivityType activityType = CrmSupport.requireEnum(ActivityType.class,
            CrmSupport.parseEnum(ActivityType.class, req.activityType(), "activity_type", null),
            "activity_type");
        String subject = CrmSupport.maxLength(CrmSupport.requireText(req.subject(), "subject"),
            255, "subject");
        String content = CrmSupport.trimToNull(req.content());
        if (req.location() != null && !req.location().isNull() && !req.location().isObject()) {
            throw CrmSupport.validation("location", "VALIDATION_INVALID", Map.of());
        }
        if (req.metadata() != null && !req.metadata().isNull() && !req.metadata().isObject()) {
            throw CrmSupport.validation("metadata", "VALIDATION_INVALID", Map.of());
        }
        UUID owner = req.ownerEmployeeId() != null ? req.ownerEmployeeId()
            : dataScope.callerEmployeeId();
        if (req.ownerEmployeeId() != null) {
            requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
        }
        Instant now = Instant.now();
        Instant happenedAt = req.happenedAt() == null ? now : req.happenedAt();
        CrmActivity activity = new CrmActivity();
        activity.id = UUID.randomUUID();
        activity.tenantId = tenantId;
        activity.entityType = entityType;
        activity.entityId = entityId;
        activity.activityType = activityType;
        activity.subject = subject;
        activity.content = content;
        activity.happenedAt = happenedAt;
        activity.ownerEmployeeId = owner;
        activity.branchId = ref.branchId() != null ? ref.branchId()
            : branchOf(owner);
        activity.location = req.location() == null || req.location().isNull() ? null : req.location();
        activity.metadata = req.metadata() == null || req.metadata().isNull() ? null
            : req.metadata();
        activity.createdBy = actorId;
        activity.createdAt = now;
        activities.persist(activity);
        audit.recordDiff(tenantId, actorId, "ACTIVITY", activity.id, "activity", null,
            summary(activity), "CREATE");
        return toDto(activity);
    }

    public ActivityDto update(UUID tenantId, UUID actorId, UUID id, UpdateActivityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACTIVITY_UPDATE");
            CrmActivity activity = requireActivity(tenantId, id);
            if (activity.activityType == ActivityType.SYSTEM
                || activity.activityType == ActivityType.EMAIL) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_ACTIVITY_SYSTEM_PROTECTED,
                    Map.of(CrmResponseKey.Json.ACTIVITY_ID, id.toString()));
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.subject() != null) {
                String subject = CrmSupport.maxLength(CrmSupport.requireText(req.subject(), "subject"),
                    255, "subject");
                changes.add(new CrmAuditService.Change("subject", activity.subject, subject));
                activity.subject = subject;
            }
            if (req.content() != null) {
                String content = CrmSupport.trimToNull(req.content());
                changes.add(new CrmAuditService.Change("content", activity.content, content));
                activity.content = content;
            }
            if (req.happenedAt() != null) {
                changes.add(new CrmAuditService.Change("happened_at", activity.happenedAt,
                    req.happenedAt()));
                activity.happenedAt = req.happenedAt();
            }
            if (req.location() != null) {
                if (!req.location().isNull() && !req.location().isObject()) {
                    throw CrmSupport.validation("location", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("location", activity.location,
                    req.location().isNull() ? null : req.location()));
                activity.location = req.location().isNull() ? null : req.location();
            }
            if (req.metadata() != null) {
                if (!req.metadata().isNull() && !req.metadata().isObject()) {
                    throw CrmSupport.validation("metadata", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("metadata", activity.metadata,
                    req.metadata().isNull() ? null : req.metadata()));
                activity.metadata = req.metadata().isNull() ? null : req.metadata();
            }
            audit.recordChanges(tenantId, actorId, "ACTIVITY", activity.id, "UPDATE", changes);
            return toDto(activity);
        });
    }

    public DeletedDto delete(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACTIVITY_DELETE");
            CrmActivity activity = requireActivity(tenantId, id);
            if (activity.activityType == ActivityType.SYSTEM
                || activity.activityType == ActivityType.EMAIL) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_ACTIVITY_SYSTEM_PROTECTED,
                    Map.of(CrmResponseKey.Json.ACTIVITY_ID, id.toString()));
            }
            audit.recordDiff(tenantId, actorId, "ACTIVITY", activity.id, "deleted", summary(activity),
                null, "DELETE");
            activities.delete(activity);
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Scope / entity helpers
    // ------------------------------------------------------------------

    public EntityRef requireEntityInScope(UUID tenantId, CrmEntityType type, UUID entityId) {
        if (entityId == null || type == null) {
            throw notFoundEntity(type, entityId);
        }
        switch (type) {
            case LEAD -> {
                CrmLead lead = leads.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (lead != null && dataScope.inScope(lead.ownerEmployeeId, lead.branchId,
                    lead.teamId, lead.createdBy)) {
                    return new EntityRef(lead.branchId, lead.ownerEmployeeId);
                }
            }
            case ACCOUNT -> {
                CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (account != null && dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy)) {
                    return new EntityRef(account.branchId, account.ownerEmployeeId);
                }
            }
            case CONTACT -> {
                CrmContact contact = contacts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (contact != null) {
                    CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                        contact.accountId).firstResult();
                    if (account != null && dataScope.inScope(account.ownerEmployeeId,
                        account.branchId, account.teamId, account.createdBy)) {
                        return new EntityRef(account.branchId, account.ownerEmployeeId);
                    }
                }
            }
            case OPPORTUNITY -> {
                CrmOpportunity opp = opportunities.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (opp != null && dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                    opp.createdBy)) {
                    return new EntityRef(opp.branchId, opp.ownerEmployeeId);
                }
            }
            case QUOTATION -> {
                CrmQuotation quote = quotations.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (quote != null && dataScope.inScope(quote.ownerEmployeeId, quote.branchId,
                    quote.teamId, quote.createdBy)) {
                    return new EntityRef(quote.branchId, quote.ownerEmployeeId);
                }
            }
            case SALES_ORDER -> {
                CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (order != null && dataScope.inScope(order.ownerEmployeeId, order.branchId,
                    order.teamId, order.createdBy)) {
                    return new EntityRef(order.branchId, order.ownerEmployeeId);
                }
            }
            case CONTRACT -> {
                CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (contract != null && dataScope.inScope(contract.ownerEmployeeId,
                    contract.branchId, contract.teamId, contract.createdBy)) {
                    return new EntityRef(contract.branchId, contract.ownerEmployeeId);
                }
            }
            case RMA -> {
                CrmSalesReturn rma = salesReturns.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (rma != null) {
                    CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                        rma.accountId).firstResult();
                    if (account != null && dataScope.inScope(account.ownerEmployeeId,
                        account.branchId, account.teamId, account.createdBy)) {
                        return new EntityRef(account.branchId, account.ownerEmployeeId);
                    }
                }
            }
            case TICKET -> {
                CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (ticket != null && dataScope.inScope(ticket.assigneeEmployeeId, ticket.branchId,
                    ticket.teamId, ticket.createdBy)) {
                    return new EntityRef(ticket.branchId, ticket.assigneeEmployeeId);
                }
            }
            default -> { }
        }
        throw notFoundEntity(type, entityId);
    }

    private static ApiException notFoundEntity(CrmEntityType type, UUID entityId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.ENTITY_TYPE, type == null ? null : type.name());
        params.put(CrmResponseKey.Json.ENTITY_ID,
            entityId == null ? null : entityId.toString());
        return CrmSupport.notFound(CrmErrorCode.CRM_ACTIVITY_ENTITY_NOT_FOUND, params);
    }

    public CrmActivity requireActivity(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_ACTIVITY_NOT_FOUND, Map.of());
        }
        CrmActivity activity = activities.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (activity == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_ACTIVITY_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ACTIVITY_ID, id.toString()));
        }
        if (!inScope(activity)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_ACTIVITY_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ACTIVITY_ID, id.toString()));
        }
        return activity;
    }

    private boolean inScope(CrmActivity activity) {
        return dataScope.inScope(activity.ownerEmployeeId, activity.branchId, null,
            activity.createdBy);
    }

    private void requireActiveEmployee(UUID employeeId, String field) {
        var employee = ctx.findEmployee(employeeId);
        if (employee.isEmpty() || !"ACTIVE".equalsIgnoreCase(employee.get().status())
            || employee.get().exitDate() != null) {
            throw CrmSupport.validation(field, "CRM_EMPLOYEE_NOT_FOUND",
                Map.of("employee_id", employeeId.toString()));
        }
    }

    private UUID branchOf(UUID employeeId) {
        if (employeeId == null) {
            return null;
        }
        var assignment = ctx.primaryAssignment(employeeId);
        return assignment == null ? null : assignment.branchId();
    }

    private static Map<String, Object> summary(CrmActivity activity) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.ENTITY_TYPE,
            activity.entityType == null ? null : activity.entityType.name());
        map.put(CrmResponseKey.Json.ENTITY_ID,
            activity.entityId == null ? null : activity.entityId.toString());
        map.put(CrmResponseKey.Json.ACTIVITY_TYPE,
            activity.activityType == null ? null : activity.activityType.name());
        map.put(CrmResponseKey.Json.SUBJECT, activity.subject);
        map.put(CrmResponseKey.Json.HAPPENED_AT,
            activity.happenedAt == null ? null : activity.happenedAt.toString());
        return map;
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

    private static boolean matchesQuery(CrmActivity activity, String q) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return (activity.subject != null && activity.subject.toLowerCase(Locale.ROOT).contains(needle))
            || (activity.content != null
                && activity.content.toLowerCase(Locale.ROOT).contains(needle));
    }

    private PageResult<ActivityDto> page(List<CrmActivity> rows, String sort, String direction,
                                         int page, int size) {
        Comparator<CrmActivity> cmp = "created_at".equals(sort)
            ? Comparator.comparing((CrmActivity a) -> a.createdAt,
                Comparator.nullsLast(Comparator.naturalOrder()))
            : Comparator.comparing((CrmActivity a) -> a.happenedAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
        if ("desc".equals(direction)) {
            cmp = cmp.reversed();
        }
        rows.sort(cmp);
        long total = rows.size();
        int from = Math.min(page * size, rows.size());
        List<ActivityDto> items = rows.subList(from, Math.min(from + size, rows.size())).stream()
            .map(this::toDto).toList();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new PageResult<>(items, page, size, total, totalPages);
    }

    public ActivityDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDto(requireActivity(tenantId, id)));
    }

    public ActivityDto toDto(CrmActivity activity) {
        return new ActivityDto(activity.id,
            activity.entityType == null ? null : activity.entityType.name(), activity.entityId,
            activity.activityType == null ? null : activity.activityType.name(), activity.subject,
            activity.content, activity.happenedAt, activity.ownerEmployeeId,
            ctx.employeeDisplay(activity.ownerEmployeeId), activity.branchId, activity.location,
            activity.metadata, activity.createdBy, activity.createdAt, entityDisplay(activity));
    }

    /**
     * Name/code of the related record when it exists and is inside the caller's
     * data scope; null otherwise (never exposes UUIDs in copy).
     */
    private String entityDisplay(CrmActivity activity) {
        if (activity.entityType == null || activity.entityId == null) {
            return null;
        }
        UUID tenantId = activity.tenantId;
        UUID entityId = activity.entityId;
        switch (activity.entityType) {
            case LEAD -> {
                CrmLead lead = leads.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (lead != null && dataScope.inScope(lead.ownerEmployeeId, lead.branchId,
                    lead.teamId, lead.createdBy)) {
                    return display(lead.name, lead.leadCode);
                }
            }
            case ACCOUNT -> {
                CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (account != null && dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy)) {
                    return display(account.name, account.accountCode);
                }
            }
            case CONTACT -> {
                CrmContact contact = contacts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (contact != null) {
                    CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                        contact.accountId).firstResult();
                    if (account != null && dataScope.inScope(account.ownerEmployeeId,
                        account.branchId, account.teamId, account.createdBy)) {
                        return display(contact.fullName, null);
                    }
                }
            }
            case OPPORTUNITY -> {
                CrmOpportunity opp = opportunities.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (opp != null && dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                    opp.createdBy)) {
                    return display(opp.name, opp.opportunityCode);
                }
            }
            case QUOTATION -> {
                CrmQuotation quote = quotations.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (quote != null && dataScope.inScope(quote.ownerEmployeeId, quote.branchId,
                    quote.teamId, quote.createdBy)) {
                    return display(null, quote.quotationNo);
                }
            }
            case SALES_ORDER -> {
                CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (order != null && dataScope.inScope(order.ownerEmployeeId, order.branchId,
                    order.teamId, order.createdBy)) {
                    return display(null, order.orderNo);
                }
            }
            case CONTRACT -> {
                CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (contract != null && dataScope.inScope(contract.ownerEmployeeId,
                    contract.branchId, contract.teamId, contract.createdBy)) {
                    return display(contract.title, contract.contractNo);
                }
            }
            case RMA -> {
                CrmSalesReturn rma = salesReturns.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (rma != null) {
                    CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                        rma.accountId).firstResult();
                    if (account != null && dataScope.inScope(account.ownerEmployeeId,
                        account.branchId, account.teamId, account.createdBy)) {
                        return display(null, rma.rmaNo);
                    }
                }
            }
            case TICKET -> {
                CrmSupportTicket ticket = tickets.find("tenantId = ?1 and id = ?2", tenantId,
                    entityId).firstResult();
                if (ticket != null && dataScope.inScope(ticket.assigneeEmployeeId, ticket.branchId,
                    ticket.teamId, ticket.createdBy)) {
                    return display(ticket.subject, ticket.ticketCode);
                }
            }
            default -> {
                return null;
            }
        }
        return null;
    }

    private static String display(String name, String code) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasCode = code != null && !code.isBlank();
        if (hasName && hasCode) {
            return name + " (" + code + ")";
        }
        if (hasName) {
            return name;
        }
        return hasCode ? code : null;
    }
}
