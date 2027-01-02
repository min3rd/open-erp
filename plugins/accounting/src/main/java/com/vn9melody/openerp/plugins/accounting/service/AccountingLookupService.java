package com.vn9melody.openerp.plugins.accounting.service;

import com.vn9melody.openerp.plugin.sdk.port.CatalogQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.entity.AccOpenItems;
import com.vn9melody.openerp.plugins.accounting.repository.AccOpenItemsRepository;
import com.vn9melody.openerp.plugins.crm.api.CrmAccountingLookupApi;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingAccountingLookupApi;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Cross-module lookup facade reading live data from {@code crm}, {@code purchasing},
 * {@code employee}, {@code org-structure}, {@code catalog}, and {@code ModuleStatusPort}.
 * Never touches another module's JPA entities or tables directly.
 */
@ApplicationScoped
public class AccountingLookupService {

    private static final List<String[]> LINKED_MODULES = List.of(
            new String[]{"office-webapp", "/settings/apps/office-webapp"},
            new String[]{"document-template", "/settings/apps/document-template"},
            new String[]{"workflow", "/settings/apps/workflow"},
            new String[]{"form", "/settings/apps/form"},
            new String[]{"crm", "/settings/apps/crm"},
            new String[]{"purchasing", "/settings/apps/purchasing"},
            new String[]{"inventory", "/settings/apps/inventory"},
            new String[]{"employee", "/settings/apps/employee"},
            new String[]{"org-structure", "/settings/apps/org-structure"},
            new String[]{"catalog", "/settings/apps/catalog"},
            new String[]{"in-app-notification", "/settings/apps/in-app-notification"}
    );

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccountingAuditService audit;

    @Inject Instance<CrmAccountingLookupApi> crmLookup;
    @Inject Instance<PurchasingAccountingLookupApi> purchasingLookup;
    @Inject Instance<EmployeeDirectoryPort> employees;
    @Inject Instance<OrganizationDirectoryPort> orgDir;
    @Inject Instance<CatalogQueryPort> catalog;

    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;

    public List<ModuleLinkDto> listModuleLinks() {
        List<ModuleLinkDto> out = new ArrayList<>();
        for (String[] m : LINKED_MODULES) {
            out.add(new ModuleLinkDto(m[0], ctx.isModuleActive(m[0]), m[1]));
        }
        return out;
    }

    public List<PartnerLookupDto> listPartners(String type, String q) {
        String mode = type == null ? "ALL" : type.trim().toUpperCase(Locale.ROOT);
        List<PartnerLookupDto> out = new ArrayList<>();
        if (("ALL".equals(mode) || "CUSTOMER".equals(mode))
                && crmLookup != null && !crmLookup.isUnsatisfied() && ctx.isModuleActive("crm")) {
            var res = crmLookup.get().listCustomers(q, 0, 50);
            for (var c : res.items()) {
                out.add(new PartnerLookupDto(c.id(), c.code(), c.name(), "CUSTOMER", "crm", c.taxCode(), c.currencyCode()));
            }
        }
        if (("ALL".equals(mode) || "SUPPLIER".equals(mode))
                && purchasingLookup != null && !purchasingLookup.isUnsatisfied() && ctx.isModuleActive("purchasing")) {
            var res = purchasingLookup.get().listSuppliers(q, 0, 50);
            for (var s : res.items()) {
                out.add(new PartnerLookupDto(s.id(), s.code(), s.name(), "SUPPLIER", "purchasing", s.taxCode(), s.currencyCode()));
            }
        }
        return out;
    }

    public List<EmployeeLookupDto> listEmployees(String q) {
        if (employees == null || employees.isUnsatisfied() || !ctx.isModuleActive("employee")) {
            return List.of();
        }
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        var page = employees.get().listIdentities("ACTIVE", 0, 100);
        List<EmployeeLookupDto> out = new ArrayList<>();
        for (var e : page.items()) {
            if (!needle.isEmpty()) {
                boolean matchCode = e.employeeCode() != null && e.employeeCode().toLowerCase(Locale.ROOT).contains(needle);
                boolean matchName = e.fullName() != null && e.fullName().toLowerCase(Locale.ROOT).contains(needle);
                if (!matchCode && !matchName) continue;
            }
            out.add(new EmployeeLookupDto(e.employeeId(), e.employeeCode(), e.fullName(), e.employeeType(), e.status()));
        }
        return out;
    }

    public List<OrgOptionDto> listBranches() {
        if (orgDir == null || orgDir.isUnsatisfied() || !ctx.isModuleActive("org-structure")) {
            return List.of();
        }
        return orgDir.get().listBranches("ACTIVE", 0, 100).items().stream()
                .map(b -> new OrgOptionDto(b.id(), b.code(), b.name(), null)).toList();
    }

    public List<OrgOptionDto> listDepartments() {
        if (orgDir == null || orgDir.isUnsatisfied() || !ctx.isModuleActive("org-structure")) {
            return List.of();
        }
        return orgDir.get().listDepartments("ACTIVE", 0, 100).items().stream()
                .map(d -> new OrgOptionDto(d.id(), d.code(), d.name(), d.branchId())).toList();
    }

    public List<CatalogOptionDto> listCatalogOptions(String typeCode, String q) {
        if (catalog == null || catalog.isUnsatisfied() || !ctx.isModuleActive("catalog")
                || typeCode == null || typeCode.isBlank()) {
            return List.of();
        }
        return catalog.get().findVisibleTypeByCode(typeCode.trim().toUpperCase(Locale.ROOT))
                .map(t -> catalog.get().listItemsByType(t.id(), "ACTIVE", Instant.now(), q, 0, 100).items().stream()
                        .map(i -> new CatalogOptionDto(i.id(), i.code(), i.name(), i.nameEn())).toList())
                .orElse(List.of());
    }

    /** Idempotently imports confirmed CRM sales orders (AR) & posted Purchasing vendor bills (AP) as open items. */
    public ArApSyncResultDto syncOpenItemsFromSources() {
        UUID tenantId = ctx.tenantId();
        List<CrmAccountingLookupApi.SalesOrderReceivableRef> salesOrders = new ArrayList<>();
        if (crmLookup != null && !crmLookup.isUnsatisfied() && ctx.isModuleActive("crm")) {
            int p = 0;
            while (true) {
                var page = crmLookup.get().listConfirmedSalesOrders(p, 200);
                salesOrders.addAll(page.items());
                if (page.items().isEmpty() || (long) (p + 1) * 200 >= page.totalItems()) break;
                p++;
            }
        }
        List<PurchasingAccountingLookupApi.VendorBillPayableRef> vendorBills = new ArrayList<>();
        if (purchasingLookup != null && !purchasingLookup.isUnsatisfied() && ctx.isModuleActive("purchasing")) {
            int p = 0;
            while (true) {
                var page = purchasingLookup.get().listPostedVendorBills(p, 200);
                vendorBills.addAll(page.items());
                if (page.items().isEmpty() || (long) (p + 1) * 200 >= page.totalItems()) break;
                p++;
            }
        }
        final var sos = salesOrders;
        final var bills = vendorBills;
        return tx.run(tenantId, () -> {
            int arSynced = 0;
            for (var so : sos) {
                if (so.orderNo() == null || so.grandTotal() == null || so.grandTotal().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                if (openItems.count("tenantId = ?1 and sourceModule = 'crm' and sourceDocCode = ?2",
                        tenantId, so.orderNo()) > 0) {
                    continue;
                }
                AccOpenItems o = new AccOpenItems();
                o.id = UUID.randomUUID();
                o.tenantId = tenantId;
                o.itemType = "AR";
                o.sourceModule = "crm";
                o.sourceDocId = so.id();
                o.sourceDocCode = so.orderNo();
                o.partnerId = so.customerId();
                o.partnerName = (so.customerName() == null || so.customerName().isBlank()) ? so.orderNo() : so.customerName();
                o.partnerTaxCode = so.customerTaxCode();
                o.isRelatedParty = false;
                o.isIntercompany = false;
                o.currencyCode = so.currencyCode() == null ? "VND" : so.currencyCode();
                o.fxRate = BigDecimal.ONE;
                o.originalAmount = AccountingSupport.money(so.grandTotal());
                o.openAmount = AccountingSupport.money(so.grandTotal());
                o.issueDate = so.orderDate() == null ? LocalDate.now() : so.orderDate();
                o.dueDate = so.dueDate() == null ? o.issueDate.plusDays(30) : so.dueDate();
                o.status = "OPEN";
                o.isDemoData = false;
                o.createdAt = Instant.now();
                openItems.persist(o);
                audit.linkDocs(tenantId, "crm", "SALES_ORDER", so.id(), so.orderNo(),
                        "OPEN_ITEM", o.id, o.sourceDocCode, "SYNCED_TO_AR", false);
                arSynced++;
            }

            int apSynced = 0;
            for (var b : bills) {
                if (b.billCode() == null || b.grandTotal() == null || b.grandTotal().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                if (openItems.count("tenantId = ?1 and sourceModule = 'purchasing' and sourceDocCode = ?2",
                        tenantId, b.billCode()) > 0) {
                    continue;
                }
                BigDecimal openAmt = b.grandTotal().subtract(b.paidAmount() == null ? BigDecimal.ZERO : b.paidAmount()).max(BigDecimal.ZERO);
                AccOpenItems o = new AccOpenItems();
                o.id = UUID.randomUUID();
                o.tenantId = tenantId;
                o.itemType = "AP";
                o.sourceModule = "purchasing";
                o.sourceDocId = b.id();
                o.sourceDocCode = b.billCode();
                o.partnerId = b.supplierId();
                o.partnerName = (b.supplierName() == null || b.supplierName().isBlank()) ? b.billCode() : b.supplierName();
                o.partnerTaxCode = b.supplierTaxCode();
                o.isRelatedParty = false;
                o.isIntercompany = false;
                o.currencyCode = b.currencyCode() == null ? "VND" : b.currencyCode();
                o.fxRate = BigDecimal.ONE;
                o.originalAmount = AccountingSupport.money(b.grandTotal());
                o.openAmount = AccountingSupport.money(openAmt);
                o.issueDate = b.invoiceDate() == null ? LocalDate.now() : b.invoiceDate();
                o.dueDate = b.dueDate() == null ? o.issueDate.plusDays(30) : b.dueDate();
                o.status = openAmt.compareTo(BigDecimal.ZERO) == 0 ? "SETTLED" : "OPEN";
                o.isDemoData = false;
                o.createdAt = Instant.now();
                openItems.persist(o);
                audit.linkDocs(tenantId, "purchasing", "VENDOR_BILL", b.id(), b.billCode(),
                        "OPEN_ITEM", o.id, o.sourceDocCode, "SYNCED_TO_AP", false);
                apSynced++;
            }
            return new ArApSyncResultDto(arSynced, apSynced, arSynced + apSynced);
        });
    }
}
