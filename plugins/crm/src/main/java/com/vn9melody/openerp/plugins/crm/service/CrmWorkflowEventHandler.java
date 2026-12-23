package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * CRM outbox consumer for {@code workflow.instance.completed} (DES-ARCH-S14-001
 * §2; ADR-S14-002 §4). Maps a completed CRM workflow link back to its entity
 * callback: quotation discount approval, sales order credit override, RMA
 * approval, contract approval, payment receipt reversal, customer merge and
 * credit limit change. Idempotent per outbox {@code eventId} and per link
 * status (links already closed by the synchronous approval endpoint are
 * skipped).
 */
@ApplicationScoped
public class CrmWorkflowEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(CrmWorkflowEventHandler.class);
    public static final String COMPLETED = "workflow.instance.completed";
    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmAuditService audit;
    @Inject CrmWorkflowSupport workflows;
    @Inject CrmQuotationService quotationService;
    @Inject CrmSalesOrderService salesOrderService;
    @Inject CrmRmaService rmaService;
    @Inject CrmContractService contractService;
    @Inject CrmReceivableService receivableService;
    @Inject CrmAccountService accountService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        if (event == null || event.eventType() == null) {
            return false;
        }
        if (!COMPLETED.equals(event.eventType())) {
            return false;
        }
        return event.sourceModule() == null || event.sourceModule().isBlank()
            || "workflow".equals(event.sourceModule());
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        if (event == null || event.tenantId() == null || event.eventId() == null) {
            return;
        }
        tx.run(event.tenantId(), () -> {
            CrmProcessedEvent existing = processedEvents.find(
                "tenantId = ?1 and eventId = ?2", event.tenantId(), event.eventId()).firstResult();
            if (existing != null) {
                return null;
            }
            UUID instanceId = CrmEventPayloads.uuid(event.payload(), "instance_id");
            if (instanceId == null) {
                record(event, "INVALID");
                return null;
            }
            CrmWorkflowLink link = workflows.findByInstance(event.tenantId(), instanceId);
            if (link == null) {
                record(event, "NO_LINK");
                return null;
            }
            if (link.status != WorkflowLinkStatus.OPEN) {
                record(event, "SKIPPED_LINK_" + link.status.name());
                return null;
            }
            String rawOutcome = CrmEventPayloads.str(event.payload(), "outcome");
            String outcome = rawOutcome == null ? "" : rawOutcome.trim().toUpperCase(Locale.ROOT);
            boolean approved = outcome.startsWith("APPROVE");
            boolean rejected = outcome.startsWith("REJECT");
            if (!approved && !rejected) {
                record(event, "UNSUPPORTED_OUTCOME_" + outcome);
                return null;
            }
            String comment = CrmEventPayloads.str(event.payload(), "comment");
            String result = dispatch(event.tenantId(), link, approved, comment);
            workflows.completeLink(link, approved ? WorkflowLinkStatus.APPROVED
                : WorkflowLinkStatus.REJECTED);
            audit.recordApproval(event.tenantId(), link.entityType, link.entityId,
                link.workflowInstanceId, 1,
                approved ? ApprovalDecision.APPROVE : ApprovalDecision.REJECT, SYSTEM,
                "WORKFLOW", comment, Instant.now());
            record(event, result);
            LOG.debugf("CRM workflow event processed definition=%s event_id=%s result=%s",
                link.definitionKey, event.eventId(), result);
            return null;
        });
    }

    private String dispatch(UUID tenantId, CrmWorkflowLink link, boolean approved, String comment) {
        String entityType = link.entityType == null ? "" : link.entityType;
        String trigger = link.triggerCode == null ? "" : link.triggerCode;
        return switch (entityType) {
            case "QUOTATION" -> {
                quotationService.applyDiscountApproval(tenantId, SYSTEM, link.entityId, approved,
                    comment);
                yield approved ? "QUOTATION_APPROVED" : "QUOTATION_REJECTED";
            }
            case "SALES_ORDER" -> {
                if (approved) {
                    salesOrderService.applyCreditOverrideApproved(tenantId, SYSTEM, link.entityId);
                    yield "SALES_ORDER_CREDIT_OVERRIDE_APPROVED";
                }
                salesOrderService.applyCreditOverrideRejected(tenantId, SYSTEM, link.entityId);
                yield "SALES_ORDER_CREDIT_OVERRIDE_REJECTED";
            }
            case "RMA" -> {
                if (approved) {
                    rmaService.applyApprovalApproved(tenantId, SYSTEM, link.entityId);
                    yield "RMA_APPROVED";
                }
                rmaService.applyApprovalRejected(tenantId, SYSTEM, link.entityId);
                yield "RMA_REJECTED";
            }
            case "CONTRACT" -> {
                if (approved) {
                    contractService.applyApprovalApproved(tenantId, SYSTEM, link.entityId);
                    yield "CONTRACT_APPROVED";
                }
                contractService.applyApprovalRejected(tenantId, SYSTEM, link.entityId);
                yield "CONTRACT_REJECTED";
            }
            case "PAYMENT_RECEIPT" -> {
                if (approved) {
                    receivableService.applyReversalApproved(tenantId, SYSTEM, link.entityId);
                    yield "PAYMENT_RECEIPT_REVERSAL_APPROVED";
                }
                receivableService.applyReversalRejected(tenantId, SYSTEM, link.entityId);
                yield "PAYMENT_RECEIPT_REVERSAL_REJECTED";
            }
            case "ACCOUNT" -> {
                if ("ACCOUNT_MERGE".equals(trigger)) {
                    if (!approved) {
                        yield "ACCOUNT_MERGE_REJECTED";
                    }
                    UUID targetId = mergeTargetId(tenantId, link.entityId);
                    if (targetId == null) {
                        yield "NO_MERGE_TARGET";
                    }
                    accountService.applyMergeApproved(tenantId, SYSTEM, link.entityId, targetId);
                    yield "ACCOUNT_MERGED";
                }
                if ("CREDIT_LIMIT_CHANGE".equals(trigger)) {
                    if (approved) {
                        accountService.applyCreditLimitApproved(tenantId, SYSTEM, link.entityId);
                        yield "CREDIT_LIMIT_APPROVED";
                    }
                    accountService.applyCreditLimitRejected(tenantId, SYSTEM, link.entityId);
                    yield "CREDIT_LIMIT_REJECTED";
                }
                yield "UNSUPPORTED_TRIGGER_" + trigger;
            }
            default -> "UNSUPPORTED_ENTITY_" + entityType;
        };
    }

    private UUID mergeTargetId(UUID tenantId, UUID sourceAccountId) {
        CrmFieldDiff diff = fieldDiffs.find(
            "tenantId = ?1 and entityType = 'ACCOUNT' and entityId = ?2 "
                + "and fieldName = 'merge_requested' order by changedAt desc, id desc",
            tenantId, sourceAccountId).firstResult();
        if (diff == null || diff.newValue == null || !diff.newValue.isObject()) {
            return null;
        }
        JsonNode target = diff.newValue.get("target_account_id");
        if (target == null || target.isNull()) {
            return null;
        }
        try {
            return UUID.fromString(target.asText());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void record(ModuleDomainEvent event, String result) {
        audit.recordProcessedEvent(event.tenantId(), event.eventId(), event.eventType(),
            "workflow", event.aggregateId(), result);
    }
}
