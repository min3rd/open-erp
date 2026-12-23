package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountAddressDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountMergeResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AgingBucketAmountDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ContactDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateAddressRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateContactRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditLimitChangeRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditLimitChangeResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditSnapshotDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.Customer360OverviewDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.MergeAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.OrdersSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReassignAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.TicketListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.TicketsSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateAddressRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateContactRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateMatchDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityListItemDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccountAddress;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmCreditSnapshot;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.AccountStatus;
import com.vn9melody.openerp.plugins.crm.enums.AddressType;
import com.vn9melody.openerp.plugins.crm.enums.AgingBucket;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.ContactRole;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.CustomerType;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateScope;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.ReceivableEntryType;
import com.vn9melody.openerp.plugins.crm.enums.ReferrerType;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
import com.vn9melody.openerp.plugins.crm.enums.TicketStatus;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountAddressRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmCreditSnapshotRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmWorkflowLinkRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Group C — Accounts, Contacts, Addresses and Customer 360 (DES-API §5.3).
 * Sensitive fields are audited; credit limit changes go through the workflow
 * contract; merge respects open receivables; all reads are data-scope aware.
 */
@ApplicationScoped
public class CrmAccountService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "account_code", "name",
        "status", "tier");
    private static final List<String> MERGE_FIELDS = List.of("phone", "email", "tax_code", "tier",
        "payment_term_code", "price_list_id", "currency_code", "owner_employee_id", "branch_id",
        "team_id");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmReferrerService referrers;
    @Inject CrmDuplicateService duplicates;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmActivityService activityService;
    @Inject CrmWorkflowSupport workflows;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountAddressRepository addresses;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmCreditSnapshotRepository creditSnapshots;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository stages;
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
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmWorkflowLinkRepository workflowLinks;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;

    public record AccountFilter(String customerType, String status, UUID ownerEmployeeId,
                                UUID branchId, String tier, String referrerType,
                                UUID referrerEmployeeId, UUID referrerAccountId,
                                LocalDate createdFrom, LocalDate createdTo, String q, int page,
                                Integer size, String sort, String direction) {}

    // ------------------------------------------------------------------
    // Accounts CRUD
    // ------------------------------------------------------------------

    public PageResult<AccountListItemDto> list(UUID tenantId, AccountFilter filter) {
        AccountFilter f = filter == null ? new AccountFilter(null, null, null, null, null, null,
            null, null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        CustomerType customerType = CrmSupport.parseEnum(CustomerType.class, f.customerType(),
            "customer_type", null);
        AccountStatus status = CrmSupport.parseEnum(AccountStatus.class, f.status(), "status", null);
        ReferrerType referrerType = CrmSupport.parseEnum(ReferrerType.class, f.referrerType(),
            "referrer_type", null);
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            String q = f.q() == null ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmAccount> rows = new ArrayList<>();
            for (CrmAccount account : accounts.find("tenantId = ?1 and archivedAt is null",
                    tenantId).list()) {
                if (!dataScope.inScope(account.ownerEmployeeId, account.branchId, account.teamId,
                    account.createdBy)) continue;
                if (customerType != null && account.customerType != customerType) continue;
                if (status != null && account.status != status) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(account.ownerEmployeeId)) continue;
                if (f.branchId() != null && !f.branchId().equals(account.branchId)) continue;
                if (f.tier() != null && !f.tier().isBlank()
                    && (account.tier == null || !account.tier.equalsIgnoreCase(f.tier().trim())))
                    continue;
                if (referrerType != null && account.referrerType != referrerType) continue;
                if (f.referrerEmployeeId() != null
                    && !f.referrerEmployeeId().equals(account.referrerEmployeeId)) continue;
                if (f.referrerAccountId() != null
                    && !f.referrerAccountId().equals(account.referrerAccountId)) continue;
                if (!inRange(account.createdAt, f.createdFrom(), f.createdTo())) continue;
                if (q != null && !q.isEmpty() && !matchesQuery(account, q)) continue;
                rows.add(account);
            }
            Comparator<CrmAccount> cmp = switch (sort) {
                case "account_code" -> Comparator.comparing(a -> a.accountCode,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "name" -> Comparator.comparing(a -> a.name,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "status" -> Comparator.comparing(a -> a.status == null ? "" : a.status.name());
                case "tier" -> Comparator.comparing(a -> a.tier,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(a -> a.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<AccountListItemDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream()
                .map(a -> toListItem(tenantId, a)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public AccountDetailDto create(UUID tenantId, UUID actorId, CreateAccountRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
                CrmAccount replay = findIdempotentAccount(tenantId, "crm-account-create",
                    req.idempotencyKey());
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
            }
            CrmAccount account = createInternal(tenantId, actorId, req);
            if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-account-create", req.idempotencyKey()), "crm.account.created", "crm",
                    account.id.toString(), "CREATED");
            }
            return toDetail(tenantId, account);
        });
    }

    private CrmAccount createInternal(UUID tenantId, UUID actorId, CreateAccountRequest req) {
        String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
            "name");
        String accountCode = CrmSupport.trimToNull(req.accountCode());
        if (accountCode != null) {
            CrmSupport.maxLength(accountCode, 32, "account_code");
            if (accounts.count("tenantId = ?1 and accountCode = ?2", tenantId, accountCode) > 0) {
                throw CrmSupport.validation("account_code", "CRM_DUPLICATE_VALUE", Map.of());
            }
        }
        CustomerType customerType = CrmSupport.parseEnum(CustomerType.class, req.customerType(),
            "customer_type", CustomerType.B2B);
        AccountStatus status = CrmSupport.parseEnum(AccountStatus.class, req.status(), "status",
            AccountStatus.ACTIVE);
        String taxCode = CrmSupport.maxLength(CrmSupport.trimToNull(req.taxCode()), 32, "tax_code");
        String phone = CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
        String email = CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
        String tier = CrmSupport.maxLength(CrmSupport.trimToNull(req.tier()), 32, "tier");
        String paymentTerm = CrmSupport.maxLength(CrmSupport.trimToNull(req.paymentTermCode()), 32,
            "payment_term_code");
        boolean unlimited = Boolean.TRUE.equals(req.creditLimitUnlimited());
        BigDecimal creditLimit = req.creditLimit() == null ? BigDecimal.ZERO
            : CrmSupport.money(req.creditLimit());
        if (creditLimit.signum() < 0) {
            throw CrmSupport.validation("credit_limit", "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        if ((unlimited || creditLimit.signum() > 0)
            && !ctx.hasPermission("crm:credit-limit:manage")) {
            ctx.requirePermission("crm:credit-limit:manage");
        }
        if (req.customFieldsData() != null && !req.customFieldsData().isNull()
            && !req.customFieldsData().isObject()) {
            throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
        }
        CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
            settingsService.findOrNull(tenantId));
        String currency = req.currencyCode() == null || req.currencyCode().isBlank()
            ? (settings.currencyCode == null ? "VND" : settings.currencyCode)
            : req.currencyCode().trim().toUpperCase(Locale.ROOT);
        Instant now = Instant.now();
        UUID newId = UUID.randomUUID();

        // Duplicate check first (no partial writes on BLOCK)
        duplicates.enforce(tenantId, phone, email, taxCode, DuplicateScope.ACCOUNT, null, null);
        // Referral validation first (400/403/422 before any write)
        CrmReferrerService.ReferrerData referrer = referrers.validate(tenantId, newId,
            req.referrerType(), req.referrerEmployeeId(), req.referrerAccountId(),
            req.referrerName(), req.referrerPhone(), req.referrerNote());

        UUID parentId = req.parentAccountId();
        if (parentId != null) {
            if (parentId.equals(newId)) {
                throw CrmSupport.validation("parent_account_id", "VALIDATION_INVALID", Map.of());
            }
            CrmAccount parent = requireAccountInScope(tenantId, parentId,
                CrmErrorCode.CRM_ACCOUNT_NOT_FOUND, CrmResponseKey.Json.PARENT_ACCOUNT_ID);
            if (parent.archivedAt != null) {
                throw CrmSupport.validation("parent_account_id", "VALIDATION_INVALID", Map.of());
            }
        }
        UUID owner = req.ownerEmployeeId() != null ? req.ownerEmployeeId()
            : dataScope.callerEmployeeId();
        if (req.ownerEmployeeId() != null) {
            requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
            dataScope.requireEmployeeInScope(req.ownerEmployeeId());
        }
        UUID branchId = req.branchId();
        if (branchId != null) {
            validateBranch(branchId);
        } else if (owner != null) {
            var assignment = ctx.primaryAssignment(owner);
            branchId = assignment == null ? null : assignment.branchId();
        }
        if (req.priceListId() != null && !priceListExists(tenantId, req.priceListId())) {
            throw CrmSupport.validation("price_list_id", "VALIDATION_NOT_FOUND", Map.of());
        }

        CrmAccount account = new CrmAccount();
        account.id = newId;
        account.tenantId = tenantId;
        account.accountCode = accountCode == null ? nextAccountCode(tenantId) : accountCode;
        account.name = name;
        account.customerType = customerType;
        account.parentAccountId = parentId;
        account.taxCode = taxCode;
        account.phone = phone;
        account.email = email;
        account.tier = tier;
        account.paymentTermCode = paymentTerm;
        account.creditLimit = creditLimit;
        account.creditLimitUnlimited = unlimited;
        account.creditLimitPending = null;
        CrmLeadService.applyReferrer(account, referrer);
        account.ownerEmployeeId = owner;
        account.branchId = branchId;
        account.teamId = req.teamId();
        account.priceListId = req.priceListId();
        account.currencyCode = currency;
        account.status = status;
        account.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
            ? null : req.customFieldsData();
        account.formVersion = CrmSupport.trimToNull(req.formVersion());
        account.createdBy = actorId;
        account.createdAt = now;
        account.updatedBy = actorId;
        account.updatedAt = now;
        accounts.persist(account);

        CrmCreditSnapshot snapshot = new CrmCreditSnapshot();
        snapshot.id = UUID.randomUUID();
        snapshot.tenantId = tenantId;
        snapshot.accountId = account.id;
        snapshot.creditLimit = creditLimit;
        snapshot.creditLimitUnlimited = unlimited;
        snapshot.openReceivable = CrmSupport.money(BigDecimal.ZERO);
        snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
        snapshot.remainingCredit = unlimited ? null : CrmSupport.money(creditLimit);
        snapshot.currencyCode = currency;
        snapshot.asOf = now;
        snapshot.createdBy = actorId;
        snapshot.createdAt = now;
        snapshot.updatedBy = actorId;
        snapshot.updatedAt = now;
        creditSnapshots.persist(snapshot);

        if (referrer.type() != ReferrerType.NONE) {
            recordReferrerDiffs(tenantId, actorId, account.id, null, referrer,
                "REFERRAL_CREATE");
        }
        audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "account", null,
            accountSummary(account), "CREATE");
        forms.captureSnapshot(tenantId, actorId, "CRM_ACCOUNT", account.id, account.branchId,
            account.customFieldsData, account.formVersion);
        return account;
    }

    public AccountDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireAccount(tenantId, id)));
    }

    public AccountDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                   UpdateAccountRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_UPDATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = requireAccount(tenantId, id);
            String newName = req.name() == null ? account.name
                : CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255, "name");
            CustomerType newType = req.customerType() == null ? account.customerType
                : CrmSupport.parseEnum(CustomerType.class, req.customerType(), "customer_type",
                    account.customerType);
            UUID newParent = req.parentAccountId() == null ? account.parentAccountId
                : req.parentAccountId();
            if (newParent != null && !newParent.equals(account.parentAccountId)) {
                if (newParent.equals(account.id)) {
                    throw CrmSupport.validation("parent_account_id", "VALIDATION_INVALID", Map.of());
                }
                requireAccountInScope(tenantId, newParent, CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    CrmResponseKey.Json.PARENT_ACCOUNT_ID);
            }
            String newTax = req.taxCode() == null ? account.taxCode
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.taxCode()), 32, "tax_code");
            String newPhone = req.phone() == null ? account.phone
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
            String newEmail = req.email() == null ? account.email
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
            String newTier = req.tier() == null ? account.tier
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.tier()), 32, "tier");
            String newPaymentTerm = req.paymentTermCode() == null ? account.paymentTermCode
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.paymentTermCode()), 32,
                    "payment_term_code");
            BigDecimal newLimit = req.creditLimit() == null ? account.creditLimit
                : CrmSupport.money(req.creditLimit());
            if (newLimit != null && newLimit.signum() < 0) {
                throw CrmSupport.validation("credit_limit", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            Boolean newUnlimited = req.creditLimitUnlimited() == null ? account.creditLimitUnlimited
                : req.creditLimitUnlimited();
            boolean limitChanged = !sameAmount(newLimit, account.creditLimit)
                || !Objects.equals(newUnlimited, account.creditLimitUnlimited);
            if (limitChanged) {
                // Maker-checker: direct credit limit changes require the dedicated permission
                ctx.requirePermission("crm:credit-limit:manage");
            }
            UUID newOwner = req.ownerEmployeeId() == null ? account.ownerEmployeeId
                : req.ownerEmployeeId();
            if (!Objects.equals(newOwner, account.ownerEmployeeId)) {
                requireActiveEmployee(newOwner, "owner_employee_id");
                dataScope.requireEmployeeInScope(newOwner);
            }
            UUID newBranch = req.branchId() == null ? account.branchId : req.branchId();
            if (!Objects.equals(newBranch, account.branchId) && newBranch != null) {
                validateBranch(newBranch);
            }
            UUID newTeam = req.teamId() == null ? account.teamId : req.teamId();
            UUID newPriceList = req.priceListId() == null ? account.priceListId : req.priceListId();
            if (req.priceListId() != null && !priceListExists(tenantId, req.priceListId())) {
                throw CrmSupport.validation("price_list_id", "VALIDATION_NOT_FOUND", Map.of());
            }
            String newCurrency = req.currencyCode() == null ? account.currencyCode
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            AccountStatus newStatus = req.status() == null ? account.status
                : CrmSupport.parseEnum(AccountStatus.class, req.status(), "status", account.status);
            String newBlacklist = req.blacklistReason() == null ? account.blacklistReason
                : CrmSupport.trimToNull(req.blacklistReason());
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }

            boolean duplicateRelevant = !Objects.equals(CrmSupport.normalizePhone(newPhone),
                    CrmSupport.normalizePhone(account.phone))
                || !Objects.equals(CrmSupport.normalizeEmail(newEmail),
                    CrmSupport.normalizeEmail(account.email))
                || !Objects.equals(CrmSupport.normalizeTaxCode(newTax),
                    CrmSupport.normalizeTaxCode(account.taxCode));
            if (duplicateRelevant) {
                duplicates.enforce(tenantId, newPhone, newEmail, newTax, DuplicateScope.ACCOUNT,
                    "ACCOUNT", account.id);
            }
            CrmReferrerService.ReferrerData newReferrer = null;
            if (req.referrerType() != null) {
                // self-reference: the account cannot refer to itself (422)
                newReferrer = referrers.validate(tenantId, account.id, req.referrerType(),
                    req.referrerEmployeeId(), req.referrerAccountId(), req.referrerName(),
                    req.referrerPhone(), req.referrerNote());
            }
            CrmReferrerService.ReferrerData oldReferrer = CrmLeadService.currentReferrer(account);

            List<CrmAuditService.Change> changes = new ArrayList<>();
            changes.add(new CrmAuditService.Change("name", account.name, newName));
            changes.add(new CrmAuditService.Change("customer_type",
                account.customerType == null ? null : account.customerType.name(), newType.name()));
            changes.add(new CrmAuditService.Change("parent_account_id", account.parentAccountId,
                newParent));
            changes.add(new CrmAuditService.Change("tax_code", account.taxCode, newTax));
            changes.add(new CrmAuditService.Change("phone", account.phone, newPhone));
            changes.add(new CrmAuditService.Change("email", account.email, newEmail));
            changes.add(new CrmAuditService.Change("tier", account.tier, newTier));
            changes.add(new CrmAuditService.Change("payment_term_code", account.paymentTermCode,
                newPaymentTerm));
            changes.add(new CrmAuditService.Change("credit_limit", account.creditLimit, newLimit));
            changes.add(new CrmAuditService.Change("credit_limit_unlimited",
                account.creditLimitUnlimited, newUnlimited));
            changes.add(new CrmAuditService.Change("owner_employee_id", account.ownerEmployeeId,
                newOwner));
            changes.add(new CrmAuditService.Change("branch_id", account.branchId, newBranch));
            changes.add(new CrmAuditService.Change("team_id", account.teamId, newTeam));
            changes.add(new CrmAuditService.Change("price_list_id", account.priceListId,
                newPriceList));
            changes.add(new CrmAuditService.Change("currency_code", account.currencyCode,
                newCurrency));
            changes.add(new CrmAuditService.Change("status",
                account.status == null ? null : account.status.name(), newStatus.name()));
            changes.add(new CrmAuditService.Change("blacklist_reason", account.blacklistReason,
                newBlacklist));

            account.name = newName;
            account.customerType = newType;
            account.parentAccountId = newParent;
            account.taxCode = newTax;
            account.phone = newPhone;
            account.email = newEmail;
            account.tier = newTier;
            account.paymentTermCode = newPaymentTerm;
            account.creditLimit = newLimit;
            account.creditLimitUnlimited = newUnlimited;
            account.ownerEmployeeId = newOwner;
            account.branchId = newBranch;
            account.teamId = newTeam;
            account.priceListId = newPriceList;
            account.currencyCode = newCurrency;
            account.status = newStatus;
            account.blacklistReason = newBlacklist;
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                account.customFieldsData = req.customFieldsData();
                changes.add(new CrmAuditService.Change("custom_fields_data",
                    account.customFieldsData, req.customFieldsData()));
            }
            if (req.formVersion() != null) {
                account.formVersion = CrmSupport.trimToNull(req.formVersion());
                changes.add(new CrmAuditService.Change("form_version", account.formVersion,
                    account.formVersion));
            }
            if (newReferrer != null) {
                CrmLeadService.applyReferrer(account, newReferrer);
                recordReferrerDiffs(tenantId, actorId, account.id, oldReferrer, newReferrer,
                    "REFERRAL_UPDATE");
            }
            account.updatedBy = actorId;
            account.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "ACCOUNT", account.id, "UPDATE", changes);
            if (limitChanged) {
                CrmCreditSnapshot snapshot = latestSnapshot(tenantId, account.id);
                if (snapshot == null) {
                    snapshot = new CrmCreditSnapshot();
                    snapshot.id = UUID.randomUUID();
                    snapshot.tenantId = tenantId;
                    snapshot.accountId = account.id;
                    snapshot.openReceivable = CrmSupport.money(BigDecimal.ZERO);
                    snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
                    snapshot.currencyCode = account.currencyCode;
                    snapshot.asOf = Instant.now();
                    snapshot.createdBy = actorId;
                    snapshot.createdAt = Instant.now();
                    snapshot.updatedBy = actorId;
                    snapshot.updatedAt = Instant.now();
                    creditSnapshots.persist(snapshot);
                }
                snapshot.creditLimit = account.creditLimit;
                snapshot.creditLimitUnlimited = account.creditLimitUnlimited;
                snapshot.remainingCredit = Boolean.TRUE.equals(account.creditLimitUnlimited) ? null
                    : CrmSupport.money(CrmSupport.nz(account.creditLimit)
                        .subtract(CrmSupport.nz(snapshot.openReceivable))
                        .subtract(CrmSupport.nz(snapshot.pendingExposure)));
                snapshot.asOf = Instant.now();
                snapshot.updatedBy = actorId;
                snapshot.updatedAt = Instant.now();
            }
            forms.captureSnapshot(tenantId, actorId, "CRM_ACCOUNT", account.id, account.branchId,
                account.customFieldsData, account.formVersion);
            return toDetail(tenantId, account);
        });
    }

    public DeletedDto archive(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_ARCHIVE");
            CrmAccount account = requireAccount(tenantId, id);
            if (account.archivedAt == null) {
                Instant now = Instant.now();
                account.archivedAt = now;
                account.updatedBy = actorId;
                account.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "archived_at", null, now,
                    "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Customer 360 overview
    // ------------------------------------------------------------------

    public Customer360OverviewDto overview(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmAccount account = requireAccount(tenantId, id);
            List<ContactDto> contactDtos = contacts.find(
                    "tenantId = ?1 and accountId = ?2 order by isPrimary desc, createdAt asc",
                    tenantId, account.id).list().stream()
                .map(c -> toContactDto(c, List.of())).toList();
            List<OpportunityListItemDto> openOpps = new ArrayList<>();
            for (CrmOpportunity opp : opportunities.find(
                    "tenantId = ?1 and accountId = ?2 and archivedAt is null and status = ?3",
                    tenantId, account.id, OpportunityStatus.OPEN).list()) {
                if (dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                    opp.createdBy)) {
                    openOpps.add(toOpportunityItem(tenantId, opp));
                }
            }
            long totalOrders = 0;
            BigDecimal totalAmount = BigDecimal.ZERO;
            long pendingCount = 0;
            for (CrmSalesOrder order : salesOrders.find(
                    "tenantId = ?1 and accountId = ?2 and archivedAt is null", tenantId,
                    account.id).list()) {
                totalOrders++;
                totalAmount = totalAmount.add(CrmSupport.nz(order.grandTotal));
                if (order.status == SalesOrderStatus.DRAFT
                    || order.status == SalesOrderStatus.PENDING_APPROVAL
                    || order.status == SalesOrderStatus.APPROVED) {
                    pendingCount++;
                }
            }
            ReceivableSummaryDto ar = computeReceivableSummary(tenantId, account);
            long totalTickets = 0;
            long openTickets = 0;
            for (CrmSupportTicket ticket : tickets.find(
                    "tenantId = ?1 and accountId = ?2 and archivedAt is null", tenantId,
                    account.id).list()) {
                totalTickets++;
                if (ticket.status != TicketStatus.CLOSED && ticket.status != TicketStatus.CANCELLED) {
                    openTickets++;
                }
            }
            List<ActivityDto> recent = activityService.recentForAccount(tenantId, account.id, 10);
            return new Customer360OverviewDto(toDetail(tenantId, account), contactDtos, openOpps,
                new OrdersSummaryDto(totalOrders, CrmSupport.money(totalAmount), pendingCount),
                ar, new TicketsSummaryDto(totalTickets, openTickets), recent);
        });
    }

    // ------------------------------------------------------------------
    // Merge / reassign / credit
    // ------------------------------------------------------------------

    public AccountMergeResultDto merge(UUID tenantId, UUID actorId, UUID targetId,
                                       MergeAccountRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_MERGE");
            if (req == null || req.sourceAccountId() == null) {
                throw CrmSupport.validation("source_account_id", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.sourceAccountId().equals(targetId)) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_ACCOUNT_MERGE_INVALID,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, targetId.toString()));
            }
            CrmAccount target = requireAccount(tenantId, targetId);
            CrmAccount source = requireAccountInScope(tenantId, req.sourceAccountId(),
                CrmErrorCode.CRM_ACCOUNT_NOT_FOUND, CrmResponseKey.Json.SOURCE_ACCOUNT_ID);
            if (target.archivedAt != null || target.mergedIntoAccountId != null
                || source.archivedAt != null) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_ACCOUNT_MERGE_INVALID,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, targetId.toString()));
            }
            if (targetId.equals(source.mergedIntoAccountId)) {
                return new AccountMergeResultDto(target.id, source.id, "MERGED", null);
            }
            if (source.mergedIntoAccountId != null) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_ACCOUNT_MERGE_INVALID,
                    Map.of(CrmResponseKey.Json.SOURCE_ACCOUNT_ID, source.id.toString()));
            }
            if (req.fields() != null) {
                for (String field : req.fields()) {
                    if (field == null || !MERGE_FIELDS.contains(field)) {
                        throw CrmSupport.validation("fields", "VALIDATION_INVALID",
                            Map.of(CrmResponseKey.Json.FIELD, String.valueOf(field)));
                    }
                }
            }
            BigDecimal sourceOpen = openReceivableOf(tenantId, source.id);
            CrmWorkflowLink approvedLink = findApprovedMergeLink(tenantId, source.id);
            if (sourceOpen.signum() > 0 && approvedLink == null) {
                CrmWorkflowLink open = workflows.findOpenLink(tenantId, "ACCOUNT", source.id);
                if (open != null && "ACCOUNT_MERGE".equals(open.triggerCode)) {
                    return new AccountMergeResultDto(target.id, source.id, "PENDING_APPROVAL",
                        open.workflowInstanceId);
                }
                sod.requireActorNotOwner(actorId, source.ownerEmployeeId, source.createdBy,
                    "ACCOUNT_MERGE");
                sod.requireActorNotOwner(actorId, target.ownerEmployeeId, target.createdBy,
                    "ACCOUNT_MERGE");
                String businessKey = target.accountCode + ":" + source.accountCode;
                CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId,
                    CrmWorkflowSupport.CUSTOMER_MERGE, "ACCOUNT_MERGE", "ACCOUNT", source.id,
                    businessKey, "crm-wf:account-merge:" + target.id + ":" + source.id,
                    source.ownerEmployeeId);
                audit.recordApproval(tenantId, "ACCOUNT", source.id, opened.instanceId(), 1,
                    ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(),
                    "MERGE:" + target.id, Instant.now());
                audit.recordDiff(tenantId, actorId, "ACCOUNT", source.id, "merge_requested", null,
                    Map.of("target_account_id", target.id.toString()), "MERGE_REQUEST");
                return new AccountMergeResultDto(target.id, source.id, "PENDING_APPROVAL",
                    opened.instanceId());
            }
            Instant now = Instant.now();
            performMerge(tenantId, actorId, target, source, req.fields(), now);
            if (approvedLink != null) {
                workflows.completeLink(approvedLink, WorkflowLinkStatus.APPROVED);
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, target.id.toString());
            payload.put(CrmResponseKey.Json.SOURCE_ACCOUNT_ID, source.id.toString());
            events.publish(tenantId, "crm.account.merged", "account", source.id.toString(),
                payload, "crm-account-merged:" + source.id);
            return new AccountMergeResultDto(target.id, source.id, "MERGED", null);
        });
    }

    private void performMerge(UUID tenantId, UUID actorId, CrmAccount target, CrmAccount source,
                              List<String> fields, Instant now) {
        List<CrmAuditService.Change> targetChanges = new ArrayList<>();
        List<String> selected = fields == null || fields.isEmpty() ? List.of() : fields;
        boolean fillBlank = fields == null || fields.isEmpty();
        for (String field : MERGE_FIELDS) {
            if (!fillBlank && !selected.contains(field)) {
                continue;
            }
            switch (field) {
                case "phone" -> {
                    if (target.phone == null && source.phone != null) {
                        targetChanges.add(new CrmAuditService.Change("phone", null, source.phone));
                        target.phone = source.phone;
                    }
                }
                case "email" -> {
                    if (target.email == null && source.email != null) {
                        targetChanges.add(new CrmAuditService.Change("email", null, source.email));
                        target.email = source.email;
                    }
                }
                case "tax_code" -> {
                    if (target.taxCode == null && source.taxCode != null) {
                        targetChanges.add(new CrmAuditService.Change("tax_code", null,
                            source.taxCode));
                        target.taxCode = source.taxCode;
                    }
                }
                case "tier" -> {
                    if (target.tier == null && source.tier != null) {
                        targetChanges.add(new CrmAuditService.Change("tier", null, source.tier));
                        target.tier = source.tier;
                    }
                }
                case "payment_term_code" -> {
                    if (target.paymentTermCode == null && source.paymentTermCode != null) {
                        targetChanges.add(new CrmAuditService.Change("payment_term_code", null,
                            source.paymentTermCode));
                        target.paymentTermCode = source.paymentTermCode;
                    }
                }
                case "price_list_id" -> {
                    if (target.priceListId == null && source.priceListId != null) {
                        targetChanges.add(new CrmAuditService.Change("price_list_id", null,
                            source.priceListId));
                        target.priceListId = source.priceListId;
                    }
                }
                case "currency_code" -> {
                    if (target.currencyCode == null && source.currencyCode != null) {
                        targetChanges.add(new CrmAuditService.Change("currency_code", null,
                            source.currencyCode));
                        target.currencyCode = source.currencyCode;
                    }
                }
                case "owner_employee_id" -> {
                    if (target.ownerEmployeeId == null && source.ownerEmployeeId != null) {
                        targetChanges.add(new CrmAuditService.Change("owner_employee_id", null,
                            source.ownerEmployeeId));
                        target.ownerEmployeeId = source.ownerEmployeeId;
                    }
                }
                case "branch_id" -> {
                    if (target.branchId == null && source.branchId != null) {
                        targetChanges.add(new CrmAuditService.Change("branch_id", null,
                            source.branchId));
                        target.branchId = source.branchId;
                    }
                }
                case "team_id" -> {
                    if (target.teamId == null && source.teamId != null) {
                        targetChanges.add(new CrmAuditService.Change("team_id", null,
                            source.teamId));
                        target.teamId = source.teamId;
                    }
                }
                default -> { }
            }
        }
        target.updatedBy = actorId;
        target.updatedAt = now;
        audit.recordChanges(tenantId, actorId, "ACCOUNT", target.id, "MERGE", targetChanges);

        for (CrmContact contact : contacts.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            contact.accountId = target.id;
            contact.updatedBy = actorId;
            contact.updatedAt = now;
        }
        for (CrmAccountAddress address : addresses.find("tenantId = ?1 and accountId = ?2",
                tenantId, source.id).list()) {
            address.accountId = target.id;
            address.updatedBy = actorId;
            address.updatedAt = now;
        }
        for (CrmOpportunity opp : opportunities.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            opp.accountId = target.id;
            opp.updatedBy = actorId;
            opp.updatedAt = now;
            audit.recordLineage(tenantId, actorId, "ACCOUNT", target.id, "OPPORTUNITY", opp.id,
                LineageRelation.QUOTED_TO);
        }
        for (CrmQuotation quote : quotations.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            quote.accountId = target.id;
            quote.updatedBy = actorId;
            quote.updatedAt = now;
        }
        for (CrmSalesOrder order : salesOrders.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            order.accountId = target.id;
            order.updatedBy = actorId;
            order.updatedAt = now;
        }
        for (CrmContract contract : contracts.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            contract.accountId = target.id;
            contract.updatedBy = actorId;
            contract.updatedAt = now;
        }
        for (CrmSupportTicket ticket : tickets.find("tenantId = ?1 and accountId = ?2", tenantId,
                source.id).list()) {
            ticket.accountId = target.id;
            ticket.updatedBy = actorId;
            ticket.updatedAt = now;
        }
        for (CrmActivity activity : activities.find(
                "tenantId = ?1 and entityType = ?2 and entityId = ?3", tenantId,
                CrmEntityType.ACCOUNT, source.id).list()) {
            activity.entityId = target.id;
        }
        AccountStatus oldStatus = source.status;
        source.mergedIntoAccountId = target.id;
        source.status = AccountStatus.INACTIVE;
        source.archivedAt = now;
        source.updatedBy = actorId;
        source.updatedAt = now;
        audit.recordDiff(tenantId, actorId, "ACCOUNT", source.id, "merged_into_account_id", null,
            target.id, "MERGE");
        audit.recordDiff(tenantId, actorId, "ACCOUNT", source.id, "status",
            oldStatus == null ? null : oldStatus.name(), AccountStatus.INACTIVE.name(), "MERGE");
        audit.recordDiff(tenantId, actorId, "ACCOUNT", source.id, "archived_at", null, now,
            "MERGE");
        audit.recordLineage(tenantId, actorId, "ACCOUNT", source.id, "ACCOUNT", target.id,
            LineageRelation.CONVERTED_TO);
    }

    /**
     * Workflow callback ({@code workflow.instance.completed}) for an approved
     * customer merge: performs the merge into the target recorded on the
     * {@code merge_requested} diff. Runs in the event handler transaction.
     */
    public void applyMergeApproved(UUID tenantId, UUID actorId, UUID sourceId, UUID targetId) {
        tx.run(tenantId, () -> {
            if (sourceId == null || targetId == null || sourceId.equals(targetId)) {
                return null;
            }
            CrmAccount source = accounts.find("tenantId = ?1 and id = ?2", tenantId, sourceId)
                .firstResult();
            CrmAccount target = accounts.find("tenantId = ?1 and id = ?2", tenantId, targetId)
                .firstResult();
            if (source == null || target == null) {
                return null;
            }
            if (targetId.equals(source.mergedIntoAccountId)) {
                return null;
            }
            if (source.archivedAt != null || target.archivedAt != null
                || target.mergedIntoAccountId != null || source.mergedIntoAccountId != null) {
                return null;
            }
            Instant now = Instant.now();
            performMerge(tenantId, actorId, target, source, null, now);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, target.id.toString());
            payload.put(CrmResponseKey.Json.SOURCE_ACCOUNT_ID, source.id.toString());
            events.publish(tenantId, "crm.account.merged", "account", source.id.toString(),
                payload, "crm-account-merged:" + source.id);
            return null;
        });
    }

    /**
     * Workflow callback for an approved credit-limit change: applies the pending
     * {@code credit_limit_request} diff to the account and refreshes the credit
     * snapshot.
     */
    public void applyCreditLimitApproved(UUID tenantId, UUID actorId, UUID accountId) {
        tx.run(tenantId, () -> {
            CrmAccount account = accountId == null ? null
                : accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId).firstResult();
            if (account == null) {
                return null;
            }
            CrmFieldDiff diff = fieldDiffs.find(
                "tenantId = ?1 and entityType = 'ACCOUNT' and entityId = ?2 "
                    + "and fieldName = 'credit_limit_request' order by changedAt desc, id desc",
                tenantId, account.id).firstResult();
            if (diff == null || diff.newValue == null || !diff.newValue.isObject()) {
                return null;
            }
            JsonNode node = diff.newValue;
            boolean unlimited = node.path("unlimited").asBoolean(false);
            BigDecimal newLimit = parseDecimal(node.path("new_limit").asText(null));
            String paymentTerm = CrmSupport.trimToNull(node.path("payment_term_code").asText(null));
            Instant now = Instant.now();
            List<CrmAuditService.Change> changes = new ArrayList<>();
            BigDecimal oldLimit = account.creditLimit;
            Boolean oldUnlimited = account.creditLimitUnlimited;
            String oldTerm = account.paymentTermCode;
            BigDecimal oldPending = account.creditLimitPending;
            if (unlimited) {
                account.creditLimitUnlimited = true;
                if (newLimit != null) {
                    account.creditLimit = newLimit;
                }
            } else if (newLimit != null) {
                account.creditLimit = newLimit;
                account.creditLimitUnlimited = false;
            }
            if (paymentTerm != null) {
                account.paymentTermCode = paymentTerm;
            }
            account.creditLimitPending = null;
            account.updatedBy = actorId;
            account.updatedAt = now;
            changes.add(new CrmAuditService.Change("credit_limit", oldLimit, account.creditLimit));
            changes.add(new CrmAuditService.Change("credit_limit_unlimited", oldUnlimited,
                account.creditLimitUnlimited));
            if (paymentTerm != null) {
                changes.add(new CrmAuditService.Change("payment_term_code", oldTerm,
                    account.paymentTermCode));
            }
            changes.add(new CrmAuditService.Change("credit_limit_pending", oldPending, null));
            audit.recordChanges(tenantId, actorId, "ACCOUNT", account.id,
                "CREDIT_LIMIT_APPROVED", changes);
            CrmCreditSnapshot snapshot = latestSnapshot(tenantId, account.id);
            if (snapshot == null) {
                snapshot = new CrmCreditSnapshot();
                snapshot.id = UUID.randomUUID();
                snapshot.tenantId = tenantId;
                snapshot.accountId = account.id;
                snapshot.openReceivable = CrmSupport.money(BigDecimal.ZERO);
                snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
                snapshot.currencyCode = account.currencyCode;
                snapshot.asOf = now;
                snapshot.createdBy = actorId;
                snapshot.createdAt = now;
                snapshot.updatedBy = actorId;
                snapshot.updatedAt = now;
                creditSnapshots.persist(snapshot);
            }
            snapshot.creditLimit = account.creditLimit;
            snapshot.creditLimitUnlimited = account.creditLimitUnlimited;
            snapshot.remainingCredit = Boolean.TRUE.equals(account.creditLimitUnlimited) ? null
                : CrmSupport.money(CrmSupport.nz(account.creditLimit)
                    .subtract(CrmSupport.nz(snapshot.openReceivable))
                    .subtract(CrmSupport.nz(snapshot.pendingExposure)));
            snapshot.asOf = now;
            snapshot.updatedBy = actorId;
            snapshot.updatedAt = now;
            return null;
        });
    }

    /** Workflow callback for a rejected credit-limit change: clears the pending limit. */
    public void applyCreditLimitRejected(UUID tenantId, UUID actorId, UUID accountId) {
        tx.run(tenantId, () -> {
            CrmAccount account = accountId == null ? null
                : accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId).firstResult();
            if (account == null) {
                return null;
            }
            if (account.creditLimitPending != null) {
                BigDecimal oldPending = account.creditLimitPending;
                account.creditLimitPending = null;
                account.updatedBy = actorId;
                account.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "credit_limit_pending",
                    oldPending, null, "CREDIT_LIMIT_REJECTED");
            }
            return null;
        });
    }

    private static BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return CrmSupport.money(new BigDecimal(raw.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private CrmWorkflowLink findApprovedMergeLink(UUID tenantId, UUID sourceId) {
        return workflowLinks.find(
                "tenantId = ?1 and entityType = ?2 and entityId = ?3 and triggerCode = ?4 "
                    + "and status = ?5 order by requestedAt desc, id desc",
                tenantId, "ACCOUNT", sourceId, "ACCOUNT_MERGE", WorkflowLinkStatus.APPROVED)
            .firstResult();
    }

    public AccountDetailDto reassign(UUID tenantId, UUID actorId, UUID id,
                                     ReassignAccountRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_REASSIGN");
            if (req == null || req.ownerEmployeeId() == null) {
                throw CrmSupport.validation("owner_employee_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = requireAccount(tenantId, id);
            requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
            dataScope.requireEmployeeInScope(req.ownerEmployeeId());
            sod.requireActorDifferent(actorId, req.ownerEmployeeId(), "ACCOUNT_REASSIGN");
            UUID oldOwner = account.ownerEmployeeId;
            account.ownerEmployeeId = req.ownerEmployeeId();
            account.updatedBy = actorId;
            account.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", account.id,
                "owner_employee_id", oldOwner, account.ownerEmployeeId, "REASSIGN");
            if (req.reason() != null && !req.reason().isBlank()) {
                audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "reassign_reason", null,
                    req.reason().trim(), "REASSIGN");
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
            payload.put(CrmResponseKey.Json.OWNER_EMPLOYEE_ID,
                account.ownerEmployeeId.toString());
            events.publish(tenantId, "crm.account.reassigned", "account", account.id.toString(),
                payload, "crm-account-reassigned:" + account.id + ":" + account.updatedAt);
            return toDetail(tenantId, account);
        });
    }

    public CreditLimitChangeResultDto requestCreditLimitChange(UUID tenantId, UUID actorId,
                                                               UUID id,
                                                               CreditLimitChangeRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CREDIT_LIMIT_CHANGE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = requireAccount(tenantId, id);
            boolean unlimited = Boolean.TRUE.equals(req.unlimited());
            BigDecimal newLimit = req.newLimit() == null ? null : CrmSupport.money(req.newLimit());
            if (!unlimited) {
                if (newLimit == null) {
                    throw CrmSupport.validation("new_limit", "VALIDATION_REQUIRED", Map.of());
                }
                if (newLimit.signum() < 0) {
                    throw CrmSupport.validation("new_limit", "VALIDATION_MIN_VALUE",
                        Map.of("min", 0));
                }
            }
            String paymentTerm = CrmSupport.trimToNull(req.paymentTermCode());
            String reason = CrmSupport.requireText(req.reason(), "reason");
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String definitionKey = workflows.resolveDefinitionKey(settings.workflowDefinitionMap,
                "CREDIT_LIMIT_CHANGE", CrmWorkflowSupport.CREDIT_LIMIT_CHANGE);
            CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId, definitionKey,
                "CREDIT_LIMIT_CHANGE", "ACCOUNT", account.id, account.accountCode,
                "crm-wf:credit-limit:" + account.id + ":" + account.updatedAt,
                account.ownerEmployeeId);
            BigDecimal oldPending = account.creditLimitPending;
            account.creditLimitPending = unlimited ? null : newLimit;
            account.updatedBy = actorId;
            account.updatedAt = Instant.now();
            audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", account.id,
                "credit_limit_pending", oldPending, account.creditLimitPending,
                "CREDIT_LIMIT_REQUEST");
            audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "credit_limit_request", null,
                Map.of("new_limit", newLimit == null ? "" : newLimit.toPlainString(),
                    "unlimited", unlimited,
                    "payment_term_code", paymentTerm == null ? "" : paymentTerm),
                "CREDIT_LIMIT_REQUEST");
            audit.recordApproval(tenantId, "ACCOUNT", account.id, opened.instanceId(), 1,
                ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(), reason, Instant.now());
            return new CreditLimitChangeResultDto(account.id, opened.link().id, "PENDING_APPROVAL",
                opened.instanceId(), newLimit, unlimited, paymentTerm);
        });
    }

    public CreditSnapshotDto creditSnapshot(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmAccount account = requireAccount(tenantId, id);
            CrmCreditSnapshot snapshot = latestSnapshot(tenantId, account.id);
            if (snapshot == null) {
                BigDecimal open = openReceivableOf(tenantId, account.id);
                BigDecimal limit = account.creditLimit == null ? CrmSupport.money(BigDecimal.ZERO)
                    : account.creditLimit;
                BigDecimal remaining = Boolean.TRUE.equals(account.creditLimitUnlimited) ? null
                    : CrmSupport.money(limit.subtract(open));
                return new CreditSnapshotDto(account.id, limit, account.creditLimitUnlimited,
                    CrmSupport.money(open), CrmSupport.money(BigDecimal.ZERO), remaining,
                    account.currencyCode, Instant.now());
            }
            return new CreditSnapshotDto(account.id, snapshot.creditLimit,
                snapshot.creditLimitUnlimited, snapshot.openReceivable, snapshot.pendingExposure,
                snapshot.remainingCredit, snapshot.currencyCode, snapshot.asOf);
        });
    }

    // ------------------------------------------------------------------
    // Addresses
    // ------------------------------------------------------------------

    public List<AccountAddressDto> listAddresses(UUID tenantId, UUID actorId, UUID accountId) {
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            return addresses.find(
                    "tenantId = ?1 and accountId = ?2 order by isDefault desc, createdAt asc",
                    tenantId, accountId).list().stream().map(CrmAccountService::toAddressDto)
                .toList();
        });
    }

    public AccountAddressDto createAddress(UUID tenantId, UUID actorId, UUID accountId,
                                           CreateAddressRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ADDRESS_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = requireAccount(tenantId, accountId);
            AddressType type = CrmSupport.parseEnum(AddressType.class, req.addressType(),
                "address_type", AddressType.BILLING);
            String line1 = CrmSupport.maxLength(CrmSupport.requireText(req.addressLine1(),
                "address_line1"), 255, "address_line1");
            Instant now = Instant.now();
            boolean isDefault = Boolean.TRUE.equals(req.isDefault());
            long existingOfType = addresses.count("tenantId = ?1 and accountId = ?2 and addressType = ?3",
                tenantId, accountId, type);
            if (req.isDefault() == null && existingOfType == 0) {
                isDefault = true;
            }
            if (isDefault) {
                for (CrmAccountAddress other : addresses.find(
                        "tenantId = ?1 and accountId = ?2 and addressType = ?3 and isDefault = true",
                        tenantId, accountId, type).list()) {
                    other.isDefault = false;
                    other.updatedBy = actorId;
                    other.updatedAt = now;
                }
                // Flush the unset before inserting the new default so the partial
                // unique index uq_crm_account_addresses_default is satisfied.
                addresses.flush();
            }
            CrmAccountAddress address = new CrmAccountAddress();
            address.id = UUID.randomUUID();
            address.tenantId = tenantId;
            address.accountId = accountId;
            address.addressType = type;
            address.label = CrmSupport.maxLength(CrmSupport.trimToNull(req.label()), 64, "label");
            address.recipientName = CrmSupport.maxLength(CrmSupport.trimToNull(req.recipientName()),
                255, "recipient_name");
            address.phone = CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
            address.addressLine1 = line1;
            address.addressLine2 = CrmSupport.maxLength(CrmSupport.trimToNull(req.addressLine2()),
                255, "address_line2");
            address.ward = CrmSupport.maxLength(CrmSupport.trimToNull(req.ward()), 128, "ward");
            address.district = CrmSupport.maxLength(CrmSupport.trimToNull(req.district()), 128,
                "district");
            address.province = CrmSupport.maxLength(CrmSupport.trimToNull(req.province()), 128,
                "province");
            address.country = req.country() == null ? "VN"
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.country()), 64, "country");
            address.isDefault = isDefault;
            address.createdBy = actorId;
            address.createdAt = now;
            address.updatedBy = actorId;
            address.updatedAt = now;
            addresses.persist(address);
            audit.recordDiff(tenantId, actorId, "ADDRESS", address.id, "address", null,
                addressSummary(address), "CREATE");
            account.updatedBy = actorId;
            account.updatedAt = now;
            return toAddressDto(address);
        });
    }

    public AccountAddressDto updateAddress(UUID tenantId, UUID actorId, UUID accountId,
                                           UUID addressId, UpdateAddressRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ADDRESS_UPDATE");
            requireAccount(tenantId, accountId);
            CrmAccountAddress address = addresses.find(
                "tenantId = ?1 and accountId = ?2 and id = ?3", tenantId, accountId, addressId)
                .firstResult();
            if (address == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ADDRESS_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ADDRESS_ID, addressId.toString()));
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            Instant now = Instant.now();
            if (req.addressType() != null) {
                AddressType type = CrmSupport.requireEnum(AddressType.class,
                    CrmSupport.parseEnum(AddressType.class, req.addressType(), "address_type", null),
                    "address_type");
                changes.add(new CrmAuditService.Change("address_type",
                    address.addressType == null ? null : address.addressType.name(), type.name()));
                address.addressType = type;
            }
            if (req.label() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.label()), 64, "label");
                changes.add(new CrmAuditService.Change("label", address.label, value));
                address.label = value;
            }
            if (req.recipientName() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.recipientName()), 255,
                    "recipient_name");
                changes.add(new CrmAuditService.Change("recipient_name", address.recipientName,
                    value));
                address.recipientName = value;
            }
            if (req.phone() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
                changes.add(new CrmAuditService.Change("phone", address.phone, value));
                address.phone = value;
            }
            if (req.addressLine1() != null) {
                String value = CrmSupport.maxLength(CrmSupport.requireText(req.addressLine1(),
                    "address_line1"), 255, "address_line1");
                changes.add(new CrmAuditService.Change("address_line1", address.addressLine1, value));
                address.addressLine1 = value;
            }
            if (req.addressLine2() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.addressLine2()), 255,
                    "address_line2");
                changes.add(new CrmAuditService.Change("address_line2", address.addressLine2, value));
                address.addressLine2 = value;
            }
            if (req.ward() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.ward()), 128, "ward");
                changes.add(new CrmAuditService.Change("ward", address.ward, value));
                address.ward = value;
            }
            if (req.district() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.district()), 128,
                    "district");
                changes.add(new CrmAuditService.Change("district", address.district, value));
                address.district = value;
            }
            if (req.province() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.province()), 128,
                    "province");
                changes.add(new CrmAuditService.Change("province", address.province, value));
                address.province = value;
            }
            if (req.country() != null) {
                String value = CrmSupport.maxLength(CrmSupport.trimToNull(req.country()), 64,
                    "country");
                changes.add(new CrmAuditService.Change("country", address.country, value));
                address.country = value;
            }
            if (req.isDefault() != null) {
                boolean isDefault = req.isDefault();
                changes.add(new CrmAuditService.Change("is_default", address.isDefault, isDefault));
                if (isDefault) {
                    for (CrmAccountAddress other : addresses.find(
                            "tenantId = ?1 and accountId = ?2 and addressType = ?3 and isDefault = true and id <> ?4",
                            tenantId, accountId, address.addressType, address.id).list()) {
                        other.isDefault = false;
                        other.updatedBy = actorId;
                        other.updatedAt = now;
                    }
                    // Flush the previous default unset before this row becomes default.
                    addresses.flush();
                }
                address.isDefault = isDefault;
            }
            address.updatedBy = actorId;
            address.updatedAt = now;
            audit.recordChanges(tenantId, actorId, "ADDRESS", address.id, "UPDATE", changes);
            return toAddressDto(address);
        });
    }

    public DeletedDto deleteAddress(UUID tenantId, UUID actorId, UUID accountId, UUID addressId) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ADDRESS_DELETE");
            requireAccount(tenantId, accountId);
            CrmAccountAddress address = addresses.find(
                "tenantId = ?1 and accountId = ?2 and id = ?3", tenantId, accountId, addressId)
                .firstResult();
            if (address != null) {
                audit.recordDiff(tenantId, actorId, "ADDRESS", address.id, "deleted",
                    addressSummary(address), null, "DELETE");
                addresses.delete(address);
            }
            return new DeletedDto(addressId, true);
        });
    }

    // ------------------------------------------------------------------
    // Contacts
    // ------------------------------------------------------------------

    public PageResult<ContactDto> listContactsByAccount(UUID tenantId, UUID accountId, int page,
                                                        Integer size, String sort,
                                                        String direction, String q, String roleRaw,
                                                        Boolean isActive) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "created_at",
            List.of("created_at", "full_name", "email"));
        String safeDirection = CrmSupport.direction(direction, "asc");
        ContactRole role = CrmSupport.parseEnum(ContactRole.class, roleRaw, "role", null);
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            List<CrmContact> rows = new ArrayList<>();
            for (CrmContact contact : contacts.find(
                    "tenantId = ?1 and accountId = ?2", tenantId, accountId).list()) {
                if (role != null && contact.role != role) continue;
                if (isActive != null && !isActive.equals(contact.isActive)) continue;
                if (!matchesContactQuery(contact, q)) continue;
                rows.add(contact);
            }
            return pageContacts(rows, safeSort, safeDirection, safePage, safeSize);
        });
    }

    public PageResult<ContactDto> listContacts(UUID tenantId, UUID accountId, String roleRaw,
                                               Boolean isActive, String q, int page, Integer size,
                                               String sort, String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "created_at",
            List.of("created_at", "full_name", "email"));
        String safeDirection = CrmSupport.direction(direction, "asc");
        ContactRole role = CrmSupport.parseEnum(ContactRole.class, roleRaw, "role", null);
        return tx.run(tenantId, () -> {
            Map<UUID, CrmAccount> accountCache = new HashMap<>();
            List<CrmContact> rows = new ArrayList<>();
            for (CrmContact contact : contacts.find("tenantId = ?1", tenantId).list()) {
                CrmAccount account = accountCache.computeIfAbsent(contact.accountId, aid -> aid == null
                    ? null : accounts.find("tenantId = ?1 and id = ?2", tenantId, aid).firstResult());
                if (account == null || !dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy)) continue;
                if (accountId != null && !accountId.equals(contact.accountId)) continue;
                if (role != null && contact.role != role) continue;
                if (isActive != null && !isActive.equals(contact.isActive)) continue;
                if (!matchesContactQuery(contact, q)) continue;
                rows.add(contact);
            }
            return pageContacts(rows, safeSort, safeDirection, safePage, safeSize);
        });
    }

    public ContactDto getContact(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toContactDto(requireContact(tenantId, id), List.of()));
    }

    public ContactDto createContact(UUID tenantId, UUID actorId, UUID accountId,
                                    CreateContactRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTACT_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = requireAccount(tenantId, accountId);
            String fullName = CrmSupport.maxLength(CrmSupport.requireText(req.fullName(),
                "full_name"), 255, "full_name");
            String title = CrmSupport.maxLength(CrmSupport.trimToNull(req.title()), 128, "title");
            String email = CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
            String phone = CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
            ContactRole role = CrmSupport.parseEnum(ContactRole.class, req.role(), "role",
                ContactRole.OTHER);
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            List<DuplicateMatchDto> warnings = duplicates.enforce(tenantId, phone, email, null,
                DuplicateScope.ACCOUNT, null, null);
            Instant now = Instant.now();
            boolean primary = Boolean.TRUE.equals(req.isPrimary());
            if (primary) {
                clearPrimaryContacts(tenantId, accountId, null, actorId, now);
            }
            CrmContact contact = new CrmContact();
            contact.id = UUID.randomUUID();
            contact.tenantId = tenantId;
            contact.accountId = accountId;
            contact.fullName = fullName;
            contact.title = title;
            contact.email = email;
            contact.phone = phone;
            contact.role = role;
            contact.isPrimary = primary;
            contact.isActive = Boolean.TRUE;
            contact.customFieldsData = req.customFieldsData() == null
                || req.customFieldsData().isNull() ? null : req.customFieldsData();
            contact.formVersion = CrmSupport.trimToNull(req.formVersion());
            contact.createdBy = actorId;
            contact.createdAt = now;
            contact.updatedBy = actorId;
            contact.updatedAt = now;
            contacts.persist(contact);
            audit.recordDiff(tenantId, actorId, "CONTACT", contact.id, "contact", null,
                contactSummary(contact), "CREATE");
            forms.captureSnapshot(tenantId, actorId, "CRM_CONTACT", contact.id, account.branchId,
                contact.customFieldsData, contact.formVersion);
            return toContactDto(contact, warnings);
        });
    }

    public ContactDto updateContact(UUID tenantId, UUID actorId, UUID id,
                                    UpdateContactRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTACT_UPDATE");
            CrmContact contact = requireContact(tenantId, id);
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                contact.accountId).firstResult();
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String newName = req.fullName() == null ? contact.fullName
                : CrmSupport.maxLength(CrmSupport.requireText(req.fullName(), "full_name"), 255,
                    "full_name");
            String newTitle = req.title() == null ? contact.title
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.title()), 128, "title");
            String newEmail = req.email() == null ? contact.email
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.email()), 255, "email");
            String newPhone = req.phone() == null ? contact.phone
                : CrmSupport.maxLength(CrmSupport.trimToNull(req.phone()), 32, "phone");
            ContactRole newRole = req.role() == null ? contact.role
                : CrmSupport.parseEnum(ContactRole.class, req.role(), "role", contact.role);
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            boolean duplicateRelevant = !Objects.equals(CrmSupport.normalizeEmail(newEmail),
                    CrmSupport.normalizeEmail(contact.email))
                || !Objects.equals(CrmSupport.normalizePhone(newPhone),
                    CrmSupport.normalizePhone(contact.phone));
            List<DuplicateMatchDto> warnings = duplicateRelevant
                ? duplicates.enforce(tenantId, newPhone, newEmail, null, DuplicateScope.ACCOUNT,
                    "CONTACT", contact.id)
                : List.of();
            Instant now = Instant.now();
            boolean newPrimary = req.isPrimary() == null ? Boolean.TRUE.equals(contact.isPrimary)
                : req.isPrimary();
            if (newPrimary && !Boolean.TRUE.equals(contact.isPrimary)) {
                clearPrimaryContacts(tenantId, contact.accountId, contact.id, actorId, now);
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            changes.add(new CrmAuditService.Change("full_name", contact.fullName, newName));
            changes.add(new CrmAuditService.Change("title", contact.title, newTitle));
            changes.add(new CrmAuditService.Change("email", contact.email, newEmail));
            changes.add(new CrmAuditService.Change("phone", contact.phone, newPhone));
            changes.add(new CrmAuditService.Change("role",
                contact.role == null ? null : contact.role.name(), newRole.name()));
            changes.add(new CrmAuditService.Change("is_primary", contact.isPrimary, newPrimary));
            if (req.isActive() != null) {
                changes.add(new CrmAuditService.Change("is_active", contact.isActive,
                    req.isActive()));
                contact.isActive = req.isActive();
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                changes.add(new CrmAuditService.Change("custom_fields_data",
                    contact.customFieldsData, req.customFieldsData()));
                contact.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                changes.add(new CrmAuditService.Change("form_version", contact.formVersion,
                    CrmSupport.trimToNull(req.formVersion())));
                contact.formVersion = CrmSupport.trimToNull(req.formVersion());
            }
            contact.fullName = newName;
            contact.title = newTitle;
            contact.email = newEmail;
            contact.phone = newPhone;
            contact.role = newRole;
            contact.isPrimary = newPrimary;
            contact.updatedBy = actorId;
            contact.updatedAt = now;
            audit.recordChanges(tenantId, actorId, "CONTACT", contact.id, "UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_CONTACT", contact.id,
                account == null ? null : account.branchId, contact.customFieldsData,
                contact.formVersion);
            return toContactDto(contact, warnings);
        });
    }

    public DeletedDto archiveContact(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("CONTACT_ARCHIVE");
            CrmContact contact = requireContact(tenantId, id);
            if (!Boolean.FALSE.equals(contact.isActive)) {
                contact.isActive = false;
                contact.updatedBy = actorId;
                contact.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "CONTACT", contact.id, "is_active", true, false,
                    "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Customer 360 subresources
    // ------------------------------------------------------------------

    public PageResult<AccountOrderListItemDto> orders(UUID tenantId, UUID accountId,
                                                      String statusRaw, LocalDate from,
                                                      LocalDate to, int page, Integer size,
                                                      String sort, String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "created_at",
            List.of("created_at", "order_no", "grand_total", "expected_delivery_date"));
        String safeDirection = CrmSupport.direction(direction, "desc");
        SalesOrderStatus status = CrmSupport.parseEnum(SalesOrderStatus.class, statusRaw,
            "status", null);
        CrmSupport.validateDateRange(from, to, "created_at");
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            List<CrmSalesOrder> rows = new ArrayList<>();
            for (CrmSalesOrder order : salesOrders.find(
                    "tenantId = ?1 and accountId = ?2 and archivedAt is null", tenantId,
                    accountId).list()) {
                if (status != null && order.status != status) continue;
                if (!inRange(order.createdAt, from, to)) continue;
                if (!dataScope.inScope(order.ownerEmployeeId, order.branchId, order.teamId,
                    order.createdBy)) continue;
                rows.add(order);
            }
            Comparator<CrmSalesOrder> cmp = switch (safeSort) {
                case "order_no" -> Comparator.comparing(o -> o.orderNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "grand_total" -> Comparator.comparing(o -> o.grandTotal,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "expected_delivery_date" -> Comparator.comparing(o -> o.expectedDeliveryDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(o -> o.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(safeDirection)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int fromIndex = Math.min(safePage * safeSize, rows.size());
            List<AccountOrderListItemDto> items = rows.subList(fromIndex,
                Math.min(fromIndex + safeSize, rows.size())).stream()
                .map(o -> new AccountOrderListItemDto(o.id, o.orderNo,
                    o.status == null ? null : o.status.name(), o.currencyCode, o.grandTotal,
                    o.expectedDeliveryDate, o.createdAt))
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public ReceivableSummaryDto receivableSummary(UUID tenantId, UUID actorId, UUID accountId) {
        return tx.run(tenantId, () -> {
            CrmAccount account = requireAccount(tenantId, accountId);
            return computeReceivableSummary(tenantId, account);
        });
    }

    public PageResult<ReceivableLedgerEntryDto> receivableLedger(UUID tenantId, UUID accountId,
                                                                 String entryTypeRaw,
                                                                 LocalDate from, LocalDate to,
                                                                 int page, Integer size,
                                                                 String sort, String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "entry_date",
            List.of("entry_date", "created_at"));
        String safeDirection = CrmSupport.direction(direction, "desc");
        ReceivableEntryType entryType = CrmSupport.parseEnum(ReceivableEntryType.class,
            entryTypeRaw, "entry_type", null);
        CrmSupport.validateDateRange(from, to, "entry_date");
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            List<CrmReceivableLedger> rows = new ArrayList<>();
            for (CrmReceivableLedger entry : ledger.find(
                    "tenantId = ?1 and accountId = ?2", tenantId, accountId).list()) {
                if (entryType != null && entry.entryType != entryType) continue;
                if (from != null && (entry.entryDate == null || entry.entryDate.isBefore(from)))
                    continue;
                if (to != null && (entry.entryDate == null || entry.entryDate.isAfter(to))) continue;
                rows.add(entry);
            }
            Comparator<CrmReceivableLedger> cmp = "created_at".equals(safeSort)
                ? Comparator.comparing((CrmReceivableLedger e) -> e.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing((CrmReceivableLedger e) -> e.entryDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if ("desc".equals(safeDirection)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int fromIndex = Math.min(safePage * safeSize, rows.size());
            List<ReceivableLedgerEntryDto> items = rows.subList(fromIndex,
                Math.min(fromIndex + safeSize, rows.size())).stream()
                .map(CrmAccountService::toLedgerDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public PageResult<TicketListItemDto> tickets(UUID tenantId, UUID accountId, String statusRaw,
                                                 String priorityRaw, int page, Integer size,
                                                 String sort, String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "created_at",
            List.of("created_at", "ticket_code", "priority", "resolution_due_at"));
        String safeDirection = CrmSupport.direction(direction, "desc");
        TicketStatus status = CrmSupport.parseEnum(TicketStatus.class, statusRaw, "status", null);
        TicketPriority priority = CrmSupport.parseEnum(TicketPriority.class, priorityRaw,
            "priority", null);
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            List<CrmSupportTicket> rows = new ArrayList<>();
            for (CrmSupportTicket ticket : tickets.find(
                    "tenantId = ?1 and accountId = ?2 and archivedAt is null", tenantId,
                    accountId).list()) {
                if (status != null && ticket.status != status) continue;
                if (priority != null && ticket.priority != priority) continue;
                if (!dataScope.inScope(ticket.assigneeEmployeeId, ticket.branchId, ticket.teamId,
                    ticket.createdBy)) continue;
                rows.add(ticket);
            }
            Comparator<CrmSupportTicket> cmp = switch (safeSort) {
                case "ticket_code" -> Comparator.comparing(t -> t.ticketCode,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "priority" -> Comparator.comparing(t -> t.priority == null ? "" : t.priority.name());
                case "resolution_due_at" -> Comparator.comparing(t -> t.resolutionDueAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(t -> t.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(safeDirection)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int fromIndex = Math.min(safePage * safeSize, rows.size());
            List<TicketListItemDto> items = rows.subList(fromIndex,
                Math.min(fromIndex + safeSize, rows.size())).stream()
                .map(t -> new TicketListItemDto(t.id, t.ticketCode, t.subject,
                    t.priority == null ? null : t.priority.name(),
                    t.status == null ? null : t.status.name(),
                    t.slaState == null ? null : t.slaState.name(), t.assigneeEmployeeId,
                    t.createdAt))
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public PageResult<ActivityDto> activities(UUID tenantId, UUID accountId, int page,
                                              Integer size, String sort, String direction,
                                              String activityType, LocalDate from, LocalDate to,
                                              String q) {
        return tx.run(tenantId, () -> {
            requireAccount(tenantId, accountId);
            return activityService.listForAccount(tenantId, accountId, page, size, sort,
                direction, activityType, from, to, q);
        });
    }

    public ActivityDto createActivity(UUID tenantId, UUID actorId, UUID accountId,
                                      CreateActivityRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("ACCOUNT_ACTIVITY_CREATE");
            CrmAccount account = requireAccount(tenantId, accountId);
            if (req != null && req.entityType() != null && !req.entityType().isBlank()
                && !"ACCOUNT".equalsIgnoreCase(req.entityType().trim())) {
                throw CrmSupport.validation("entity_type", "VALIDATION_INVALID", Map.of());
            }
            return activityService.createForEntity(tenantId, actorId, CrmEntityType.ACCOUNT,
                account.id, req);
        });
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmAccount requireAccount(UUID tenantId, UUID id) {
        return requireAccountInScope(tenantId, id, CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
            CrmResponseKey.Json.ACCOUNT_ID);
    }

    private CrmAccount requireAccountInScope(UUID tenantId, UUID id, String notFoundCode,
                                             String idKey) {
        if (id == null) {
            throw CrmSupport.notFound(notFoundCode, Map.of());
        }
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (account == null) {
            throw CrmSupport.notFound(notFoundCode, Map.of(idKey, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(account.ownerEmployeeId, account.branchId,
                account.teamId, account.createdBy), notFoundCode, idKey, id);
        return account;
    }

    private CrmContact requireContact(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_CONTACT_NOT_FOUND, Map.of());
        }
        CrmContact contact = contacts.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (contact == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_CONTACT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.CONTACT_ID, id.toString()));
        }
        CrmAccount account = contact.accountId == null ? null
            : accounts.find("tenantId = ?1 and id = ?2", tenantId, contact.accountId).firstResult();
        if (account == null || !dataScope.inScope(account.ownerEmployeeId, account.branchId,
            account.teamId, account.createdBy)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_CONTACT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.CONTACT_ID, id.toString()));
        }
        return contact;
    }

    private AccountListItemDto toListItem(UUID tenantId, CrmAccount a) {
        CrmReferrerService.ReferrerDisplay display = referrers.display(tenantId, a.referrerType,
            a.referrerEmployeeId, a.referrerAccountId, a.referrerName);
        return new AccountListItemDto(a.id, a.accountCode, a.name,
            a.customerType == null ? null : a.customerType.name(), a.parentAccountId,
            parentDisplay(tenantId, a.parentAccountId), a.taxCode, a.phone, a.email, a.tier,
            a.paymentTermCode, a.creditLimit, a.creditLimitUnlimited, a.currencyCode,
            a.ownerEmployeeId, ctx.employeeDisplay(a.ownerEmployeeId), a.branchId,
            ctx.branchDisplay(a.branchId), a.teamId,
            a.status == null ? null : a.status.name(),
            a.referrerType == null ? null : a.referrerType.name(), a.referrerEmployeeId,
            a.referrerAccountId, a.referrerName, a.referrerPhone, a.referrerNote, display.display(),
            display.active(), a.createdAt, a.updatedAt);
    }

    private AccountDetailDto toDetail(UUID tenantId, CrmAccount a) {
        CrmReferrerService.ReferrerDisplay display = referrers.display(tenantId, a.referrerType,
            a.referrerEmployeeId, a.referrerAccountId, a.referrerName);
        List<DuplicateMatchDto> warnings = List.of();
        try {
            warnings = duplicates.check(tenantId, a.phone, a.email, a.taxCode,
                    DuplicateScope.ACCOUNT.name()).matches().stream()
                .filter(m -> !("ACCOUNT".equals(m.entityType()) && a.id.equals(m.entityId())))
                .toList();
        } catch (ApiException ignored) {
            // detail stays readable even when rules change
        }
        return new AccountDetailDto(a.id, a.accountCode, a.name,
            a.customerType == null ? null : a.customerType.name(), a.parentAccountId,
            parentDisplay(tenantId, a.parentAccountId), a.taxCode, a.phone, a.email, a.tier,
            a.paymentTermCode, a.creditLimit, a.creditLimitUnlimited, a.creditLimitPending,
            a.currencyCode, a.ownerEmployeeId, ctx.employeeDisplay(a.ownerEmployeeId), a.branchId,
            ctx.branchDisplay(a.branchId), a.teamId, a.priceListId,
            a.status == null ? null : a.status.name(), a.blacklistReason, a.mergedIntoAccountId,
            accountDisplay(tenantId, a.mergedIntoAccountId),
            a.referrerType == null ? null : a.referrerType.name(), a.referrerEmployeeId,
            a.referrerAccountId, a.referrerName, a.referrerPhone, a.referrerNote, display.display(),
            display.active(), a.customFieldsData, a.formVersion, a.archivedAt, warnings, a.createdAt,
            a.updatedAt);
    }

    private String parentDisplay(UUID tenantId, UUID parentId) {
        if (parentId == null) {
            return null;
        }
        return accountDisplay(tenantId, parentId);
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
        return account.accountCode == null ? account.name : account.name + " (" + account.accountCode + ")";
    }

    private ContactDto toContactDto(CrmContact c, List<DuplicateMatchDto> warnings) {
        return new ContactDto(c.id, c.accountId, null, c.fullName, c.title, c.email, c.phone,
            c.role == null ? null : c.role.name(), c.isPrimary, c.isActive, c.customFieldsData,
            c.formVersion, warnings == null ? List.of() : warnings, c.createdAt, c.updatedAt);
    }

    private OpportunityListItemDto toOpportunityItem(UUID tenantId, CrmOpportunity opp) {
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

    private ReceivableSummaryDto computeReceivableSummary(UUID tenantId, CrmAccount account) {
        List<CrmReceivableLedger> entries = ledger.find(
            "tenantId = ?1 and accountId = ?2", tenantId, account.id).list();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        String currency = account.currencyCode;
        List<CrmReceivableLedger> debits = new ArrayList<>();
        for (CrmReceivableLedger entry : entries) {
            totalDebit = totalDebit.add(CrmSupport.nz(entry.debitAmount));
            totalCredit = totalCredit.add(CrmSupport.nz(entry.creditAmount));
            if (CrmSupport.nz(entry.debitAmount).signum() > 0) {
                debits.add(entry);
            }
            if (currency == null && entry.currencyCode != null) {
                currency = entry.currencyCode;
            }
        }
        debits.sort(Comparator.comparing((CrmReceivableLedger e) -> e.dueDate,
            Comparator.nullsLast(Comparator.naturalOrder())));
        LocalDate today = LocalDate.now();
        BigDecimal remainingCredit = totalCredit;
        Map<AgingBucket, BigDecimal> bucketAmounts = new LinkedHashMap<>();
        Map<AgingBucket, Long> bucketCounts = new LinkedHashMap<>();
        for (AgingBucket bucket : AgingBucket.values()) {
            bucketAmounts.put(bucket, BigDecimal.ZERO);
            bucketCounts.put(bucket, 0L);
        }
        BigDecimal openAmount = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;
        long overdueCount = 0;
        for (CrmReceivableLedger debit : debits) {
            BigDecimal amount = CrmSupport.nz(debit.debitAmount);
            BigDecimal applied = remainingCredit.min(amount);
            remainingCredit = remainingCredit.subtract(applied);
            BigDecimal outstanding = amount.subtract(applied);
            if (outstanding.signum() <= 0) {
                continue;
            }
            openAmount = openAmount.add(outstanding);
            AgingBucket bucket = agingBucket(debit.dueDate, today);
            bucketAmounts.merge(bucket, outstanding, BigDecimal::add);
            bucketCounts.merge(bucket, 1L, Long::sum);
            if (bucket != AgingBucket.CURRENT) {
                overdueAmount = overdueAmount.add(outstanding);
                overdueCount++;
            }
        }
        List<AgingBucketAmountDto> buckets = new ArrayList<>();
        for (AgingBucket bucket : AgingBucket.values()) {
            buckets.add(new AgingBucketAmountDto(bucket.name(),
                CrmSupport.money(bucketAmounts.get(bucket)), bucketCounts.get(bucket)));
        }
        return new ReceivableSummaryDto(account.id, currency, CrmSupport.money(openAmount),
            CrmSupport.money(overdueAmount), overdueCount, CrmSupport.money(totalDebit),
            CrmSupport.money(totalCredit), CrmSupport.money(totalDebit.subtract(totalCredit)),
            buckets);
    }

    private static AgingBucket agingBucket(LocalDate dueDate, LocalDate today) {
        if (dueDate == null || !dueDate.isBefore(today)) {
            return AgingBucket.CURRENT;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(dueDate, today);
        if (days <= 30) return AgingBucket.DAYS_1_30;
        if (days <= 60) return AgingBucket.DAYS_31_60;
        if (days <= 90) return AgingBucket.DAYS_61_90;
        return AgingBucket.OVER_90;
    }

    private static ReceivableLedgerEntryDto toLedgerDto(CrmReceivableLedger e) {
        return new ReceivableLedgerEntryDto(e.id, e.accountId, e.orderId, e.rmaId, e.receiptId,
            e.entryType == null ? null : e.entryType.name(), e.entryDate, e.dueDate, e.debitAmount,
            e.creditAmount, e.currencyCode, e.sourceType, e.sourceId, e.description, e.createdAt);
    }

    private BigDecimal openReceivableOf(UUID tenantId, UUID accountId) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmReceivableLedger entry : ledger.find("tenantId = ?1 and accountId = ?2", tenantId,
                accountId).list()) {
            total = total.add(CrmSupport.nz(entry.debitAmount))
                .subtract(CrmSupport.nz(entry.creditAmount));
        }
        return total;
    }

    private CrmCreditSnapshot latestSnapshot(UUID tenantId, UUID accountId) {
        return creditSnapshots.find(
                "tenantId = ?1 and accountId = ?2 order by asOf desc, createdAt desc", tenantId,
                accountId).firstResult();
    }

    private void clearPrimaryContacts(UUID tenantId, UUID accountId, UUID exceptId, UUID actorId,
                                      Instant now) {
        boolean changed = false;
        for (CrmContact other : contacts.find(
                "tenantId = ?1 and accountId = ?2 and isPrimary = true", tenantId, accountId)
                .list()) {
            if (exceptId != null && exceptId.equals(other.id)) {
                continue;
            }
            other.isPrimary = false;
            other.updatedBy = actorId;
            other.updatedAt = now;
            changed = true;
        }
        if (changed) {
            // Flush before the new primary contact is inserted (uq_crm_contacts_primary).
            contacts.flush();
        }
    }

    private PageResult<ContactDto> pageContacts(List<CrmContact> rows, String sort,
                                                String direction, int page, int size) {
        Comparator<CrmContact> cmp = switch (sort) {
            case "full_name" -> Comparator.comparing(c -> c.fullName,
                Comparator.nullsLast(Comparator.naturalOrder()));
            case "email" -> Comparator.comparing(c -> c.email,
                Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(c -> c.createdAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if ("desc".equals(direction)) cmp = cmp.reversed();
        rows.sort(cmp);
        long total = rows.size();
        int from = Math.min(page * size, rows.size());
        List<ContactDto> items = rows.subList(from, Math.min(from + size, rows.size())).stream()
            .map(c -> toContactDto(c, List.of())).toList();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new PageResult<>(items, page, size, total, totalPages);
    }

    private static boolean matchesQuery(CrmAccount account, String q) {
        return contains(account.name, q) || contains(account.accountCode, q)
            || contains(account.phone, q) || contains(account.email, q)
            || contains(account.taxCode, q);
    }

    private static boolean matchesContactQuery(CrmContact contact, String q) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return contains(contact.fullName, needle) || contains(contact.email, needle)
            || contains(contact.phone, needle);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private static boolean inRange(Instant value, LocalDate from, LocalDate to) {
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

    private static boolean sameAmount(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return left.compareTo(right) == 0;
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

    private boolean priceListExists(UUID tenantId, UUID priceListId) {
        return priceListId != null && priceLists.count("tenantId = ?1 and id = ?2", tenantId,
            priceListId) > 0;
    }

    @Inject
    @PersistenceUnit("pu-crm")
    com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository priceLists;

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

    private void recordReferrerDiffs(UUID tenantId, UUID actorId, UUID accountId,
                                     CrmReferrerService.ReferrerData before,
                                     CrmReferrerService.ReferrerData after, String reason) {
        CrmReferrerService.ReferrerData old = before == null
            ? new CrmReferrerService.ReferrerData(ReferrerType.NONE, null, null, null, null, null)
            : before;
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_type",
            old.type() == null ? null : old.type().name(),
            after.type() == null ? null : after.type().name(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_employee_id",
            old.employeeId(), after.employeeId(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_account_id",
            old.accountId(), after.accountId(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_name",
            old.name(), after.name(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_phone",
            old.phone(), after.phone(), reason);
        audit.recordDiffIfChanged(tenantId, actorId, "ACCOUNT", accountId, "referrer_note",
            old.note(), after.note(), reason);
    }

    private static Map<String, Object> accountSummary(CrmAccount a) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.ACCOUNT_CODE, a.accountCode);
        map.put(CrmResponseKey.Json.NAME, a.name);
        map.put(CrmResponseKey.Json.STATUS, a.status == null ? null : a.status.name());
        return map;
    }

    private static Map<String, Object> addressSummary(CrmAccountAddress a) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.ADDRESS_TYPE,
            a.addressType == null ? null : a.addressType.name());
        map.put(CrmResponseKey.Json.ADDRESS_LINE1, a.addressLine1);
        map.put(CrmResponseKey.Json.IS_DEFAULT, a.isDefault);
        return map;
    }

    private static Map<String, Object> contactSummary(CrmContact c) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.FULL_NAME, c.fullName);
        map.put(CrmResponseKey.Json.ROLE, c.role == null ? null : c.role.name());
        map.put(CrmResponseKey.Json.IS_PRIMARY, c.isPrimary);
        return map;
    }

    private static AccountAddressDto toAddressDto(CrmAccountAddress a) {
        return new AccountAddressDto(a.id, a.accountId,
            a.addressType == null ? null : a.addressType.name(), a.label, a.recipientName, a.phone,
            a.addressLine1, a.addressLine2, a.ward, a.district, a.province, a.country, a.isDefault,
            a.createdAt, a.updatedAt);
    }

    private CrmAccount findIdempotentAccount(UUID tenantId, String prefix, String key) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            eventId).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return accounts.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
