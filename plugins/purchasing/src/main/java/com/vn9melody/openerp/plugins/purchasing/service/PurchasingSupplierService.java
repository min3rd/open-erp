package com.vn9melody.openerp.plugins.purchasing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingResponseKey;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.entity.*;
import com.vn9melody.openerp.plugins.purchasing.enums.PurchasingEnums.*;
import com.vn9melody.openerp.plugins.purchasing.repository.*;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Supplier 360, Maker-Checker, Contacts, KYC, AVL, Pricelists & Scorecard service (FL01–FL02). */
@ApplicationScoped
public class PurchasingSupplierService {

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject PurSodGuard sod;
    @Inject PurchasingAuditService audit;
    @Inject ObjectMapper mapper;

    @Inject @PersistenceUnit("pu-purchasing") PurSuppliersRepository suppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierBankAccountsRepository bankAccounts;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierChangeRequestsRepository changeRequests;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierContactsRepository contacts;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierKycDocumentsRepository kycDocs;
    @Inject @PersistenceUnit("pu-purchasing") PurAvlItemsRepository avlItems;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorPricelistsRepository pricelists;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorPricelistTiersRepository pricelistTiers;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierScorecardsRepository scorecards;

    public PageResult<SupplierSummaryDto> listSuppliers(String q, String statusRaw, String groupCode,
                                                        int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        SupplierLifecycleStatus status = PurchasingSupport.parseEnum(
                SupplierLifecycleStatus.class, statusRaw, "status");
        return tx.run(tenantId, () -> {
            List<PurSuppliers> all = suppliers.list("tenantId", tenantId);
            String query = PurchasingSupport.trimToNull(q);
            String ql = query == null ? null : query.toLowerCase(Locale.ROOT);
            String grp = PurchasingSupport.trimToNull(groupCode);
            List<SupplierSummaryDto> filtered = all.stream()
                    .filter(x -> status == null || status.name().equals(x.lifecycleStatus))
                    .filter(x -> grp == null || grp.equalsIgnoreCase(x.groupCode))
                    .filter(x -> ql == null
                            || (x.name != null && x.name.toLowerCase(Locale.ROOT).contains(ql))
                            || (x.supplierCode != null && x.supplierCode.toLowerCase(Locale.ROOT).contains(ql))
                            || (x.taxCode != null && x.taxCode.toLowerCase(Locale.ROOT).contains(ql)))
                    .sorted(Comparator.comparing((PurSuppliers x) -> x.createdAt == null ? Instant.EPOCH : x.createdAt).reversed())
                    .map(this::toSummary)
                    .toList();
            return slice(filtered, p, s);
        });
    }

    public SupplierDetailDto createSupplier(CreateSupplierReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String name = PurchasingSupport.requireText(req == null ? null : req.name(), "name");
        String normTax = PurchasingSupport.normalizeTaxCode(req.taxCode());
        return tx.run(tenantId, () -> {
            if (normTax != null && suppliers.count("tenantId = ?1 and taxCodeNormalized = ?2", tenantId, normTax) > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_SUPPLIER_TAX_CODE_DUPLICATE,
                        Map.of(PurchasingResponseKey.FIELD, "tax_code"));
            }
            PurSuppliers s = new PurSuppliers();
            s.id = UUID.randomUUID();
            s.tenantId = tenantId;
            s.supplierCode = req.supplierCode() == null || req.supplierCode().isBlank()
                    ? PurchasingSupport.genCode("SUP") : req.supplierCode().trim().toUpperCase(Locale.ROOT);
            s.name = name;
            s.taxCode = PurchasingSupport.trimToNull(req.taxCode());
            s.taxCodeNormalized = normTax;
            s.groupCode = PurchasingSupport.trimToNull(req.groupCode());
            s.currencyCode = req.currencyCode() == null || req.currencyCode().isBlank() ? "VND" : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            s.paymentTermCode = PurchasingSupport.trimToNull(req.paymentTermCode());
            s.address = PurchasingSupport.trimToNull(req.address());
            s.lifecycleStatus = SupplierLifecycleStatus.PROBATION.name();
            s.paymentHoldPendingBank = false;
            s.isDemoData = false;
            s.createdBy = actorId;
            s.updatedBy = actorId;
            s.createdAt = Instant.now();
            s.updatedAt = Instant.now();
            suppliers.persist(s);

            if (req.accountNumber() != null && !req.accountNumber().isBlank()) {
                PurSupplierBankAccounts b = new PurSupplierBankAccounts();
                b.id = UUID.randomUUID();
                b.tenantId = tenantId;
                b.supplierId = s.id;
                b.bankName = PurchasingSupport.requireText(req.bankName(), "bank_name");
                b.accountNumber = req.accountNumber().trim();
                b.accountHolder = req.accountHolder() == null || req.accountHolder().isBlank() ? name : req.accountHolder().trim();
                b.isDefault = true;
                b.status = "ACTIVE";
                b.approvedBy = actorId;
                b.approvedAt = Instant.now();
                b.isDemoData = false;
                b.createdBy = actorId;
                b.createdAt = Instant.now();
                b.updatedAt = Instant.now();
                bankAccounts.persist(b);
            }
            if (req.contactName() != null && !req.contactName().isBlank()) {
                PurSupplierContacts c = new PurSupplierContacts();
                c.id = UUID.randomUUID();
                c.tenantId = tenantId;
                c.supplierId = s.id;
                c.fullName = req.contactName().trim();
                c.email = PurchasingSupport.trimToNull(req.contactEmail());
                c.phone = PurchasingSupport.trimToNull(req.contactPhone());
                c.isPrimary = true;
                c.isActive = true;
                c.isDemoData = false;
                c.createdBy = actorId;
                c.createdAt = Instant.now();
                c.updatedAt = Instant.now();
                contacts.persist(c);
            }
            audit.logDiff(tenantId, "SUPPLIER", s.id, "created", null, s.supplierCode, "Create supplier", actorId, false);
            return buildDetail(tenantId, s);
        });
    }

    public SupplierDetailDto getSupplier(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> buildDetail(tenantId, requireSupplier(tenantId, id)));
    }

    public ChangeRequestDto createChangeRequest(UUID supplierId, CreateChangeReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        SupplierChangeType type = PurchasingSupport.parseEnum(
                SupplierChangeType.class, req == null ? null : req.changeType(), "change_type");
        if (type == null) throw PurchasingSupport.validation("change_type", "VALIDATION_REQUIRED", Map.of());
        String reason = PurchasingSupport.requireText(req.reason(), "reason");
        return tx.run(tenantId, () -> {
            PurSuppliers s = requireSupplier(tenantId, supplierId);
            if (changeRequests.count("tenantId = ?1 and supplierId = ?2 and changeType = ?3 and status = 'PENDING_APPROVAL'",
                    tenantId, supplierId, type.name()) > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_CHANGE_REQUEST_PENDING, Map.of());
            }
            ObjectNode proposed = mapper.createObjectNode();
            if (type == SupplierChangeType.BANK_ACCOUNT) {
                proposed.put("bank_name", PurchasingSupport.requireText(req.bankName(), "bank_name"));
                if (req.branchName() != null) proposed.put("branch_name", req.branchName().trim());
                proposed.put("account_number", PurchasingSupport.requireText(req.accountNumber(), "account_number"));
                proposed.put("account_holder", req.accountHolder() == null || req.accountHolder().isBlank() ? s.name : req.accountHolder().trim());
                s.paymentHoldPendingBank = true;
                s.updatedAt = Instant.now();
            } else if (type == SupplierChangeType.TAX_CODE) {
                proposed.put("tax_code", PurchasingSupport.requireText(req.taxCode(), "tax_code"));
            } else {
                proposed.put("lifecycle_status", SupplierLifecycleStatus.WATCH.name());
            }
            PurSupplierChangeRequests cr = new PurSupplierChangeRequests();
            cr.id = UUID.randomUUID();
            cr.tenantId = tenantId;
            cr.supplierId = supplierId;
            cr.changeType = type.name();
            cr.proposedSnapshot = proposed;
            cr.reason = reason;
            cr.status = ChangeRequestStatus.PENDING_APPROVAL.name();
            cr.makerUserId = actorId;
            cr.isDemoData = Boolean.TRUE.equals(s.isDemoData);
            cr.createdAt = Instant.now();
            cr.updatedAt = Instant.now();
            changeRequests.persist(cr);
            audit.logApproval(tenantId, "SUPPLIER", supplierId, 1, actorId, ctx.primaryRole(),
                    "SUBMIT", type.name() + ": " + reason, "WEB", Boolean.TRUE.equals(s.isDemoData));
            return toChangeDto(cr);
        });
    }

    public ChangeRequestDto decideChangeRequest(UUID supplierId, UUID reqId, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        DecisionAction action = PurchasingSupport.parseEnum(
                DecisionAction.class, req == null ? null : req.decision(), "decision");
        if (action == null) throw PurchasingSupport.validation("decision", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            PurSuppliers s = requireSupplier(tenantId, supplierId);
            PurSupplierChangeRequests cr = changeRequests.find("id = ?1 and tenantId = ?2 and supplierId = ?3",
                    reqId, tenantId, supplierId).firstResult();
            if (cr == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            if (!ChangeRequestStatus.PENDING_APPROVAL.name().equals(cr.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            // Strict Maker != Checker SoD (cannot be bypassed by small-team toggle)
            sod.requireDifferentUserStrict(actorId, cr.makerUserId, "SUPPLIER_" + cr.changeType);

            cr.checkerUserId = actorId;
            cr.decisionComment = PurchasingSupport.trimToNull(req.comment());
            cr.decidedAt = Instant.now();
            cr.updatedAt = Instant.now();

            if (action == DecisionAction.APPROVE) {
                cr.status = ChangeRequestStatus.APPROVED.name();
                if (SupplierChangeType.BANK_ACCOUNT.name().equals(cr.changeType)) {
                    for (PurSupplierBankAccounts old : bankAccounts.list("tenantId = ?1 and supplierId = ?2 and isDefault = true", tenantId, supplierId)) {
                        old.isDefault = false;
                        old.updatedAt = Instant.now();
                    }
                    PurSupplierBankAccounts nb = new PurSupplierBankAccounts();
                    nb.id = UUID.randomUUID();
                    nb.tenantId = tenantId;
                    nb.supplierId = supplierId;
                    nb.bankName = cr.proposedSnapshot.path("bank_name").asText();
                    nb.branchName = cr.proposedSnapshot.path("branch_name").asText(null);
                    nb.accountNumber = cr.proposedSnapshot.path("account_number").asText();
                    nb.accountHolder = cr.proposedSnapshot.path("account_holder").asText(s.name);
                    nb.isDefault = true;
                    nb.status = "ACTIVE";
                    nb.approvedBy = actorId;
                    nb.approvedAt = Instant.now();
                    nb.isDemoData = Boolean.TRUE.equals(s.isDemoData);
                    nb.createdBy = cr.makerUserId;
                    nb.createdAt = Instant.now();
                    nb.updatedAt = Instant.now();
                    bankAccounts.persist(nb);
                    s.paymentHoldPendingBank = false;
                    audit.logDiff(tenantId, "SUPPLIER", supplierId, "bank_account", null, nb.accountNumber, cr.reason, actorId, Boolean.TRUE.equals(s.isDemoData));
                } else if (SupplierChangeType.TAX_CODE.name().equals(cr.changeType)) {
                    String oldTax = s.taxCode;
                    String newTax = cr.proposedSnapshot.path("tax_code").asText();
                    s.taxCode = newTax;
                    s.taxCodeNormalized = PurchasingSupport.normalizeTaxCode(newTax);
                    audit.logDiff(tenantId, "SUPPLIER", supplierId, "tax_code", oldTax, newTax, cr.reason, actorId, Boolean.TRUE.equals(s.isDemoData));
                } else if (SupplierChangeType.UNBLACKLIST.name().equals(cr.changeType)) {
                    audit.logDiff(tenantId, "SUPPLIER", supplierId, "lifecycle_status", s.lifecycleStatus, "WATCH", cr.reason, actorId, Boolean.TRUE.equals(s.isDemoData));
                    s.lifecycleStatus = SupplierLifecycleStatus.WATCH.name();
                    s.blacklistReason = null;
                }
            } else {
                cr.status = ChangeRequestStatus.REJECTED.name();
                if (SupplierChangeType.BANK_ACCOUNT.name().equals(cr.changeType)) {
                    s.paymentHoldPendingBank = false;
                }
            }
            s.updatedBy = actorId;
            s.updatedAt = Instant.now();
            audit.logApproval(tenantId, "SUPPLIER", supplierId, 2, actorId, ctx.primaryRole(),
                    action.name(), cr.decisionComment, "WEB", Boolean.TRUE.equals(s.isDemoData));
            return toChangeDto(cr);
        });
    }

    public SupplierDetailDto blacklist(UUID supplierId, BlacklistReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = PurchasingSupport.requireText(req == null ? null : req.reason(), "reason");
        return tx.run(tenantId, () -> {
            PurSuppliers s = requireSupplier(tenantId, supplierId);
            String oldStatus = s.lifecycleStatus;
            s.lifecycleStatus = SupplierLifecycleStatus.BLACKLISTED.name();
            s.blacklistReason = reason;
            s.updatedBy = actorId;
            s.updatedAt = Instant.now();
            audit.logDiff(tenantId, "SUPPLIER", supplierId, "lifecycle_status", oldStatus, "BLACKLISTED", reason, actorId, Boolean.TRUE.equals(s.isDemoData));
            return buildDetail(tenantId, s);
        });
    }

    public ContactDto addContact(UUID supplierId, ContactReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String fullName = PurchasingSupport.requireText(req == null ? null : req.fullName(), "full_name");
        return tx.run(tenantId, () -> {
            PurSuppliers s = requireSupplier(tenantId, supplierId);
            boolean primary = Boolean.TRUE.equals(req.isPrimary());
            if (primary) {
                for (PurSupplierContacts existing : contacts.list("tenantId = ?1 and supplierId = ?2 and isPrimary = true", tenantId, supplierId)) {
                    existing.isPrimary = false;
                }
            }
            PurSupplierContacts c = new PurSupplierContacts();
            c.id = UUID.randomUUID();
            c.tenantId = tenantId;
            c.supplierId = supplierId;
            c.fullName = fullName;
            c.jobTitle = PurchasingSupport.trimToNull(req.jobTitle());
            c.email = PurchasingSupport.trimToNull(req.email());
            c.phone = PurchasingSupport.trimToNull(req.phone());
            c.isPrimary = primary;
            c.isActive = true;
            c.isDemoData = Boolean.TRUE.equals(s.isDemoData);
            c.createdBy = actorId;
            c.createdAt = Instant.now();
            c.updatedAt = Instant.now();
            contacts.persist(c);
            return new ContactDto(c.id, c.fullName, c.jobTitle, c.email, c.phone, Boolean.TRUE.equals(c.isPrimary), Boolean.TRUE.equals(c.isActive));
        });
    }

    public KycDocumentDto addKycDoc(UUID supplierId, KycDocReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String docType = PurchasingSupport.requireText(req == null ? null : req.docTypeCode(), "doc_type_code");
        String docNo = PurchasingSupport.requireText(req.docNumber(), "doc_number");
        if (req.issuedDate() != null && req.expiryDate() != null && req.expiryDate().isBefore(req.issuedDate())) {
            throw PurchasingSupport.validation("expiry_date", "VALIDATION_DATE_RANGE", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurSuppliers s = requireSupplier(tenantId, supplierId);
            PurSupplierKycDocuments d = new PurSupplierKycDocuments();
            d.id = UUID.randomUUID();
            d.tenantId = tenantId;
            d.supplierId = supplierId;
            d.docTypeCode = docType;
            d.docNumber = docNo;
            d.issuedDate = req.issuedDate();
            d.expiryDate = req.expiryDate();
            d.alertStatus = computeKycAlert(req.expiryDate());
            d.isDemoData = Boolean.TRUE.equals(s.isDemoData);
            d.createdBy = actorId;
            d.createdAt = Instant.now();
            d.updatedAt = Instant.now();
            kycDocs.persist(d);
            return new KycDocumentDto(d.id, d.docTypeCode, d.docNumber, d.issuedDate, d.expiryDate, d.alertStatus);
        });
    }

    public List<KycDocumentDto> listKycDocs(UUID supplierId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            requireSupplier(tenantId, supplierId);
            return kycDocs.list("tenantId = ?1 and supplierId = ?2", tenantId, supplierId).stream()
                    .map(d -> new KycDocumentDto(d.id, d.docTypeCode, d.docNumber, d.issuedDate, d.expiryDate, computeKycAlert(d.expiryDate)))
                    .toList();
        });
    }

    public PageResult<AvlItemDto> listAvl(UUID supplierId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        return tx.run(tenantId, () -> {
            List<PurAvlItems> rows = supplierId == null
                    ? avlItems.list("tenantId", tenantId)
                    : avlItems.list("tenantId = ?1 and supplierId = ?2", tenantId, supplierId);
            List<AvlItemDto> dtos = rows.stream().map(a -> {
                PurSuppliers sup = suppliers.findById(a.supplierId);
                return new AvlItemDto(a.id, a.supplierId,
                        sup == null ? null : sup.supplierCode, sup == null ? null : sup.name,
                        a.skuId, a.skuCode, a.skuNameSnapshot, a.vendorSkuCode,
                        a.purchaseUomCode, a.uomFactor, a.moq, a.leadTimeDays,
                        Boolean.TRUE.equals(a.isPreferred), a.approvalStatus);
            }).toList();
            return slice(dtos, p, s);
        });
    }

    public AvlItemDto createAvl(AvlReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.supplierId() == null || req.skuId() == null) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurSuppliers sup = requireSupplier(tenantId, req.supplierId());
            if (SupplierLifecycleStatus.BLACKLISTED.name().equals(sup.lifecycleStatus)) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SUPPLIER_BLACKLISTED, "Supplier is blacklisted", Map.of());
            }
            if (avlItems.count("tenantId = ?1 and supplierId = ?2 and skuId = ?3", tenantId, req.supplierId(), req.skuId()) > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_AVL_DUPLICATE, Map.of());
            }
            PurAvlItems a = new PurAvlItems();
            a.id = UUID.randomUUID();
            a.tenantId = tenantId;
            a.supplierId = req.supplierId();
            a.skuId = req.skuId();
            a.skuCode = req.skuCode() == null ? "SKU" : req.skuCode().trim();
            a.skuNameSnapshot = PurchasingSupport.trimToNull(req.skuNameSnapshot());
            a.vendorSkuCode = PurchasingSupport.trimToNull(req.vendorSkuCode());
            a.purchaseUomCode = req.purchaseUomCode() == null || req.purchaseUomCode().isBlank() ? "UNIT" : req.purchaseUomCode().trim();
            a.uomFactor = PurchasingSupport.nz(req.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? req.uomFactor() : BigDecimal.ONE;
            a.moq = PurchasingSupport.nz(req.moq()).compareTo(BigDecimal.ZERO) > 0 ? req.moq() : BigDecimal.ONE;
            a.leadTimeDays = req.leadTimeDays() == null ? 0 : Math.max(0, req.leadTimeDays());
            a.isPreferred = Boolean.TRUE.equals(req.isPreferred());
            a.approvalStatus = req.approvalStatus() == null ? AvlApprovalStatus.APPROVED.name() : req.approvalStatus();
            a.approvedBy = actorId;
            a.isDemoData = false;
            a.createdBy = actorId;
            a.createdAt = Instant.now();
            a.updatedAt = Instant.now();
            avlItems.persist(a);
            return new AvlItemDto(a.id, a.supplierId, sup.supplierCode, sup.name,
                    a.skuId, a.skuCode, a.skuNameSnapshot, a.vendorSkuCode,
                    a.purchaseUomCode, a.uomFactor, a.moq, a.leadTimeDays,
                    Boolean.TRUE.equals(a.isPreferred), a.approvalStatus);
        });
    }

    public PageResult<PricelistDto> listPricelists(UUID avlItemId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        return tx.run(tenantId, () -> {
            List<PurVendorPricelists> rows = avlItemId == null
                    ? pricelists.list("tenantId", tenantId)
                    : pricelists.list("tenantId = ?1 and avlItemId = ?2", tenantId, avlItemId);
            List<PricelistDto> dtos = rows.stream().map(pl -> new PricelistDto(
                    pl.id, pl.avlItemId, pl.currencyCode, pl.taxRate, pl.validFrom, pl.validTo,
                    pl.versionNo, pl.status,
                    pricelistTiers.list("tenantId = ?1 and pricelistId = ?2", tenantId, pl.id).stream()
                            .sorted(Comparator.comparing(t -> t.minQty))
                            .map(t -> new PriceTierDto(t.id, t.minQty, t.maxQty, t.unitPrice, t.discountPct))
                            .toList()
            )).toList();
            return slice(dtos, p, s);
        });
    }

    public PricelistDto createPricelist(PricelistReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.avlItemId() == null || req.validFrom() == null) {
            throw PurchasingSupport.validation("avl_item_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            List<PriceTierDto> tiers = req.tiers() == null ? List.of() : req.tiers();
            List<PriceTierDto> sorted = new ArrayList<>(tiers);
            sorted.sort(Comparator.comparing(PriceTierDto::minQty));
            for (int i = 1; i < sorted.size(); i++) {
                PriceTierDto prev = sorted.get(i - 1);
                PriceTierDto curr = sorted.get(i);
                if (prev.maxQty() == null || curr.minQty().compareTo(prev.maxQty()) <= 0) {
                    throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_PRICE_TIER_OVERLAP,
                            "Pricelist tiers overlap", Map.of());
                }
            }
            PurVendorPricelists pl = new PurVendorPricelists();
            pl.id = UUID.randomUUID();
            pl.tenantId = tenantId;
            pl.avlItemId = req.avlItemId();
            pl.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
            pl.taxRate = PurchasingSupport.nz(req.taxRate());
            pl.validFrom = req.validFrom();
            pl.validTo = req.validTo();
            pl.versionNo = 1;
            pl.status = "ACTIVE";
            pl.isDemoData = false;
            pl.createdBy = actorId;
            pl.createdAt = Instant.now();
            pl.updatedAt = Instant.now();
            pricelists.persist(pl);
            List<PriceTierDto> saved = new ArrayList<>();
            for (PriceTierDto t : sorted) {
                PurVendorPricelistTiers row = new PurVendorPricelistTiers();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.pricelistId = pl.id;
                row.minQty = t.minQty();
                row.maxQty = t.maxQty();
                row.unitPrice = t.unitPrice();
                row.discountPct = PurchasingSupport.nz(t.discountPct());
                row.isDemoData = false;
                pricelistTiers.persist(row);
                saved.add(new PriceTierDto(row.id, row.minQty, row.maxQty, row.unitPrice, row.discountPct));
            }
            return new PricelistDto(pl.id, pl.avlItemId, pl.currencyCode, pl.taxRate, pl.validFrom, pl.validTo, pl.versionNo, pl.status, saved);
        });
    }

    public List<ScorecardDto> listScorecards(UUID supplierId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> scorecards.list("tenantId = ?1 and supplierId = ?2", tenantId, supplierId).stream()
                .sorted(Comparator.comparing((PurSupplierScorecards sc) -> sc.periodKey).reversed())
                .map(sc -> new ScorecardDto(sc.id, sc.supplierId, sc.periodKey, sc.otdPct,
                        sc.qualityPct, sc.matchCompliancePct, sc.overallScore, sc.scoreGrade,
                        sc.sampleCount, sc.calculatedAt))
                .toList());
    }

    public static String gradeFor(BigDecimal score) {
        if (score == null) return null;
        if (score.compareTo(new BigDecimal("85")) >= 0) return "A";
        if (score.compareTo(new BigDecimal("70")) >= 0) return "B";
        if (score.compareTo(new BigDecimal("50")) >= 0) return "C";
        return "D";
    }

    public PurSuppliers requireSupplier(UUID tenantId, UUID id) {
        PurSuppliers s = suppliers.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (s == null) {
            throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_SUPPLIER_NOT_FOUND,
                    Map.of(PurchasingResponseKey.ID, String.valueOf(id)));
        }
        return s;
    }

    private SupplierSummaryDto toSummary(PurSuppliers s) {
        return new SupplierSummaryDto(s.id, s.supplierCode, s.name, s.taxCode, s.groupCode,
                s.currencyCode, s.paymentTermCode, s.lifecycleStatus,
                Boolean.TRUE.equals(s.paymentHoldPendingBank), s.latestScore, s.scoreGrade,
                Boolean.TRUE.equals(s.isDemoData), s.createdAt);
    }

    private SupplierDetailDto buildDetail(UUID tenantId, PurSuppliers s) {
        List<BankAccountDto> banks = bankAccounts.list("tenantId = ?1 and supplierId = ?2", tenantId, s.id).stream()
                .map(b -> new BankAccountDto(b.id, b.bankName, b.branchName, b.accountNumber,
                        b.accountHolder, Boolean.TRUE.equals(b.isDefault), b.status, b.approvedAt)).toList();
        List<ContactDto> cts = contacts.list("tenantId = ?1 and supplierId = ?2", tenantId, s.id).stream()
                .map(c -> new ContactDto(c.id, c.fullName, c.jobTitle, c.email, c.phone,
                        Boolean.TRUE.equals(c.isPrimary), Boolean.TRUE.equals(c.isActive))).toList();
        List<KycDocumentDto> kycs = kycDocs.list("tenantId = ?1 and supplierId = ?2", tenantId, s.id).stream()
                .map(d -> new KycDocumentDto(d.id, d.docTypeCode, d.docNumber, d.issuedDate,
                        d.expiryDate, computeKycAlert(d.expiryDate))).toList();
        List<ChangeRequestDto> crs = changeRequests.list("tenantId = ?1 and supplierId = ?2", tenantId, s.id).stream()
                .map(this::toChangeDto).toList();
        return new SupplierDetailDto(toSummary(s), s.address, s.blacklistReason, banks, cts, kycs, crs);
    }

    private ChangeRequestDto toChangeDto(PurSupplierChangeRequests cr) {
        var p = cr.proposedSnapshot;
        return new ChangeRequestDto(cr.id, cr.supplierId, cr.changeType, cr.reason, cr.status,
                cr.makerUserId, cr.checkerUserId,
                p == null ? null : p.path("bank_name").asText(null),
                p == null ? null : p.path("account_number").asText(null),
                p == null ? null : p.path("account_holder").asText(null),
                p == null ? null : p.path("tax_code").asText(null),
                cr.decisionComment, cr.decidedAt, cr.createdAt);
    }

    private static String computeKycAlert(LocalDate expiry) {
        if (expiry == null) return KycAlertStatus.VALID.name();
        LocalDate today = LocalDate.now();
        if (expiry.isBefore(today)) return KycAlertStatus.EXPIRED.name();
        if (!expiry.isAfter(today.plusDays(30))) return KycAlertStatus.EXPIRING_SOON.name();
        return KycAlertStatus.VALID.name();
    }

    public static <T> PageResult<T> slice(List<T> items, int page, int size) {
        int total = items.size();
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        return PageResult.of(items.subList(from, to), page, size, total);
    }
}
