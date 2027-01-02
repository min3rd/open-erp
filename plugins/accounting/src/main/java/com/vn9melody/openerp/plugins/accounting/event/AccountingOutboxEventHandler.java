package com.vn9melody.openerp.plugins.accounting.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.entity.*;
import com.vn9melody.openerp.plugins.accounting.repository.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingAuditService;
import com.vn9melody.openerp.plugins.accounting.service.AccountingTx;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Real in-process outbox event consumer for Accounting (Sprint 17 deep integration).
 * Consumes posted events from {@code inventory}, {@code crm}, and {@code purchasing},
 * records them idempotently in {@code acc_inbox_events}, creates balanced GL journals
 * using {@code acc_posting_rules}, and creates AR/AP open items + lineage links.
 */
@ApplicationScoped
public class AccountingOutboxEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(AccountingOutboxEventHandler.class);
    private static final String MODULE_KEY = "accounting";

    public static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "inventory.voucher.posted",
            "inventory.voucher.reversed",
            "crm.sales_order.confirmed",
            "crm.payment.recorded",
            "crm.payment.reversed",
            "crm.rma.settled",
            "purchasing.vendor_bill.posted",
            "purchasing.vendor_payment.recorded"
    );

    @Inject AccountingTx tx;
    @Inject AccountingAuditService audit;
    @Inject ObjectMapper mapper;
    @Inject TenantContext context;
    @Inject Instance<ModuleStatusPort> moduleStatus;

    @Inject @PersistenceUnit("pu-accounting") AccInboxEventsRepository inbox;
    @Inject @PersistenceUnit("pu-accounting") AccPostingRulesRepository postingRules;
    @Inject @PersistenceUnit("pu-accounting") AccJournalEntriesRepository journals;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;
    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && event.eventType() != null
                && SUPPORTED_EVENT_TYPES.contains(event.eventType());
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        if (event == null || !supports(event)) {
            return;
        }
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            return;
        }
        UUID tenantId = event.tenantId() != null ? event.tenantId()
                : (context == null ? null : context.tenantId());
        if (tenantId == null) {
            return;
        }
        String eventId = event.eventId() == null
                ? UUID.randomUUID().toString() : event.eventId().toString();
        Map<String, Object> payload = event.payload() == null ? Map.of() : event.payload();
        String sourceModule = resolveSourceModule(event.eventType());

        // Check idempotency first in its own transaction
        boolean alreadyProcessed = TenantContextBridge.withTenant(tenantId, () ->
                QuarkusTransaction.requiringNew().call(() ->
                        TenantContextBridge.withTenant(tenantId, () ->
                                inbox.count("tenantId = ?1 and eventId = ?2", tenantId, eventId) > 0)));
        if (alreadyProcessed) {
            return;
        }

        String status = "PROCESSED";
        String errorCode = null;
        try {
            TenantContextBridge.withTenant(tenantId, () ->
                    QuarkusTransaction.requiringNew().call(() ->
                            TenantContextBridge.withTenant(tenantId, () -> {
                                processDomainEvent(tenantId, sourceModule, event.eventType(), event.aggregateId(), payload);
                                return null;
                            })));
        } catch (Exception ex) {
            LOG.warnf("Accounting inbox failed event_id=%s type=%s err=%s",
                    eventId, event.eventType(), ex.getMessage());
            status = "FAILED";
            errorCode = ex.getClass().getSimpleName();
        }

        final String finalStatus = status;
        final String finalError = errorCode;
        TenantContextBridge.withTenant(tenantId, () ->
                QuarkusTransaction.requiringNew().call(() ->
                        TenantContextBridge.withTenant(tenantId, () -> {
                            if (inbox.count("tenantId = ?1 and eventId = ?2", tenantId, eventId) == 0) {
                                AccInboxEvents rec = new AccInboxEvents();
                                rec.eventId = eventId;
                                rec.tenantId = tenantId;
                                rec.eventType = event.eventType();
                                rec.sourceModule = sourceModule;
                                rec.payloadJson = mapper.valueToTree(payload);
                                rec.status = finalStatus;
                                rec.errorCode = finalError;
                                rec.isDemoData = false;
                                rec.processedAt = Instant.now();
                                inbox.persist(rec);
                            }
                            return null;
                        })));
    }

    private void processDomainEvent(UUID tenantId, String sourceModule, String eventType,
                                    String aggregateId, Map<String, Object> payload) {
        BigDecimal amount = decimalOf(payload, "amount", "grand_total", "total_amount", "value");
        String docCode = strOf(payload, "order_no", "bill_code", "voucher_no", "voucher_code", "receipt_no", "code");
        if (docCode == null || docCode.isBlank()) {
            docCode = aggregateId == null ? eventType : aggregateId;
        }
        UUID sourceId = parseUuid(aggregateId);
        if (sourceId == null) {
            sourceId = parseUuid(strOf(payload, "bill_id", "sales_order_id", "voucher_id", "id"));
        }
        String partnerName = strOf(payload, "supplier_name", "customer_name", "partner_name", "account_name");
        String currency = strOf(payload, "currency_code");
        if (currency == null || currency.isBlank()) currency = "VND";
        LocalDate dueDate = dateOf(strOf(payload, "due_date", "expected_delivery_date"));
        if (dueDate == null) dueDate = LocalDate.now().plusDays(30);

        // Create AR / AP open items for confirmed sales orders / posted vendor bills
        if ("crm.sales_order.confirmed".equals(eventType) && amount.compareTo(BigDecimal.ZERO) > 0) {
            createOpenItemIfAbsent(tenantId, "AR", sourceModule, sourceId, docCode, partnerName, currency, amount, dueDate);
        } else if ("purchasing.vendor_bill.posted".equals(eventType) && amount.compareTo(BigDecimal.ZERO) > 0) {
            createOpenItemIfAbsent(tenantId, "AP", sourceModule, sourceId, docCode, partnerName, currency, amount, dueDate);
        }

        // Auto-post balanced GL journal when amount > 0 and an active posting rule matches
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            String ruleEventKey = mapPostingRuleEvent(eventType);
            AccPostingRules rule = postingRules.find(
                    "tenantId = ?1 and eventType = ?2 and isActive = true", tenantId, ruleEventKey).firstResult();
            if (rule != null && rule.debitAccount != null && rule.creditAccount != null) {
                BigDecimal abs = AccountingSupport.money(amount.abs());
                boolean reverse = eventType.endsWith(".reversed") || eventType.endsWith(".settled");
                String drAcct = reverse ? rule.creditAccount : rule.debitAccount;
                String crAcct = reverse ? rule.debitAccount : rule.creditAccount;
                BigDecimal tax = AccountingSupport.money(decimalOf(payload, "tax_amount", "tax_total"));
                boolean splitTax = !reverse && rule.taxAccount != null && !rule.taxAccount.isBlank()
                        && tax.compareTo(BigDecimal.ZERO) > 0 && tax.compareTo(abs) < 0;

                AccJournalEntries je = new AccJournalEntries();
                je.id = UUID.randomUUID();
                je.tenantId = tenantId;
                je.entryCode = AccountingSupport.genCode("AUT");
                je.entryType = "AUTO";
                je.periodKey = AccountingSupport.periodKeyOf(LocalDate.now());
                je.postingDate = LocalDate.now();
                je.currencyCode = currency;
                je.totalDebitBase = abs;
                je.totalCreditBase = abs;
                je.description = "Auto-post " + eventType + " (" + docCode + ")";
                je.sourceModule = sourceModule;
                je.sourceDocId = sourceId;
                je.sourceDocCode = docCode;
                je.status = "POSTED";
                je.makerUserId = new UUID(0L, 0L);
                je.postedAt = Instant.now();
                je.isDemoData = false;
                je.createdAt = Instant.now();
                journals.persist(je);

                if (splitTax && "131".equals(drAcct)) {
                    BigDecimal net = abs.subtract(tax);
                    persistJl(tenantId, je.id, 1, drAcct, abs, BigDecimal.ZERO, je.description);
                    persistJl(tenantId, je.id, 2, crAcct, BigDecimal.ZERO, net, je.description);
                    persistJl(tenantId, je.id, 3, rule.taxAccount, BigDecimal.ZERO, tax, "VAT " + docCode);
                } else if (splitTax && "331".equals(crAcct)) {
                    BigDecimal net = abs.subtract(tax);
                    persistJl(tenantId, je.id, 1, drAcct, net, BigDecimal.ZERO, je.description);
                    persistJl(tenantId, je.id, 2, rule.taxAccount, tax, BigDecimal.ZERO, "VAT " + docCode);
                    persistJl(tenantId, je.id, 3, crAcct, BigDecimal.ZERO, abs, je.description);
                } else {
                    persistJl(tenantId, je.id, 1, drAcct, abs, BigDecimal.ZERO, je.description);
                    persistJl(tenantId, je.id, 2, crAcct, BigDecimal.ZERO, abs, je.description);
                }
                if (sourceId != null) {
                    audit.linkDocs(tenantId, sourceModule, eventType, sourceId, docCode,
                            "JOURNAL", je.id, je.entryCode, "AUTO_POSTED_TO", false);
                }
            }
        }
    }

    private void createOpenItemIfAbsent(UUID tenantId, String itemType, String sourceModule,
                                        UUID sourceId, String docCode, String partnerName,
                                        String currency, BigDecimal amount, LocalDate dueDate) {
        if (openItems.count("tenantId = ?1 and sourceModule = ?2 and sourceDocCode = ?3",
                tenantId, sourceModule, docCode) > 0) {
            return;
        }
        AccOpenItems o = new AccOpenItems();
        o.id = UUID.randomUUID();
        o.tenantId = tenantId;
        o.itemType = itemType;
        o.sourceModule = sourceModule;
        o.sourceDocId = sourceId;
        o.sourceDocCode = docCode;
        o.partnerName = partnerName == null || partnerName.isBlank() ? docCode : partnerName;
        o.isRelatedParty = false;
        o.isIntercompany = false;
        o.currencyCode = currency;
        o.fxRate = BigDecimal.ONE;
        o.originalAmount = AccountingSupport.money(amount);
        o.openAmount = AccountingSupport.money(amount);
        o.issueDate = LocalDate.now();
        o.dueDate = dueDate;
        o.status = "OPEN";
        o.isDemoData = false;
        o.createdAt = Instant.now();
        openItems.persist(o);
    }

    private void persistJl(UUID t, UUID entryId, int no, String acct, BigDecimal dr, BigDecimal cr, String memo) {
        AccJournalLines l = new AccJournalLines();
        l.id = UUID.randomUUID();
        l.tenantId = t;
        l.entryId = entryId;
        l.lineNo = no;
        l.accountCode = acct;
        l.debitForeign = dr;
        l.creditForeign = cr;
        l.fxRate = BigDecimal.ONE;
        l.debitBase = dr;
        l.creditBase = cr;
        l.isRelatedParty = false;
        l.isIntercompany = false;
        l.memo = memo;
        l.isDemoData = false;
        journalLines.persist(l);
    }

    private static String resolveSourceModule(String eventType) {
        int dot = eventType.indexOf('.');
        return dot > 0 ? eventType.substring(0, dot) : "unknown";
    }

    private static String mapPostingRuleEvent(String eventType) {
        return switch (eventType) {
            case "crm.sales_order.confirmed", "crm.rma.settled" -> "CRM_INVOICE_POSTED";
            case "crm.payment.recorded", "crm.payment.reversed" -> "BANK_RECEIPT";
            case "inventory.voucher.posted", "inventory.voucher.reversed" -> "INV_VOUCHER_POSTED";
            case "purchasing.vendor_bill.posted" -> "PUR_BILL_POSTED";
            case "purchasing.vendor_payment.recorded" -> "BANK_PAYMENT";
            default -> eventType.toUpperCase().replace('.', '_');
        };
    }

    private static String strOf(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null) {
                String s = String.valueOf(v).trim();
                if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) return s;
            }
        }
        return null;
    }

    private static BigDecimal decimalOf(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v == null) continue;
            if (v instanceof BigDecimal bd) return bd;
            if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
            try {
                return new BigDecimal(String.valueOf(v).trim());
            } catch (NumberFormatException ignored) {}
        }
        return BigDecimal.ZERO;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try { return UUID.fromString(raw.trim()); } catch (IllegalArgumentException e) { return null; }
    }

    private static LocalDate dateOf(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try { return LocalDate.parse(raw.trim().substring(0, Math.min(10, raw.trim().length()))); }
        catch (Exception e) { return null; }
    }
}
