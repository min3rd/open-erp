package com.vn9melody.openerp.plugins.workflow.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default Purchasing (SME) approval workflow definition keys and documents
 * (Sprint 15 / TASK-831; ANL-S15-001 v1.1 Phụ lục C).
 */
public final class WorkflowPurchasingDefinitions {

    private WorkflowPurchasingDefinitions() {
    }

    public static final String PR_APPROVAL = "purchasing.pr_approval";
    public static final String BUDGET_OVERRIDE = "purchasing.budget_override";
    public static final String RFQ_AWARD_APPROVAL = "purchasing.rfq_award_approval";
    public static final String PO_APPROVAL = "purchasing.po_approval";
    public static final String PO_CHANGE_ORDER = "purchasing.po_change_order";
    public static final String SES_ACCEPTANCE = "purchasing.ses_acceptance";
    public static final String VENDOR_BANK_CHANGE = "purchasing.vendor_bank_change";
    public static final String VARIANCE_OVERRIDE = "purchasing.variance_override";
    public static final String PURCHASE_RETURN = "purchasing.purchase_return";

    public static final List<String> ALL_KEYS = List.of(
            PR_APPROVAL, BUDGET_OVERRIDE, RFQ_AWARD_APPROVAL, PO_APPROVAL,
            PO_CHANGE_ORDER, SES_ACCEPTANCE, VENDOR_BANK_CHANGE,
            VARIANCE_OVERRIDE, PURCHASE_RETURN);

    public static final Map<String, String> APPROVER_ROLES = Map.of(
            PR_APPROVAL, "DEPT_MANAGER",
            BUDGET_OVERRIDE, "CFO",
            RFQ_AWARD_APPROVAL, "PUR_MANAGER",
            PO_APPROVAL, "PUR_MANAGER",
            PO_CHANGE_ORDER, "PUR_MANAGER",
            SES_ACCEPTANCE, "DEPT_MANAGER",
            VENDOR_BANK_CHANGE, "CFO",
            VARIANCE_OVERRIDE, "CFO",
            PURCHASE_RETURN, "PUR_MANAGER");

    public static Map<String, Object> documentFor(String definitionKey) {
        String role = APPROVER_ROLES.get(definitionKey);
        if (role == null) {
            throw new IllegalArgumentException("Unknown Purchasing workflow definition key: " + definitionKey);
        }
        String label = definitionKey.substring("purchasing.".length());
        Map<String, Object> start = Map.of("id", "start", "type", "START", "next", "approve");
        Map<String, Object> approve = Map.of(
                "id", "approve",
                "type", "APPROVAL",
                "name", label,
                "approval_mode", "ANY_ONE",
                "assignment", Map.of("kind", "ROLE", "role", role),
                "sla", Map.of("due_hours", 48, "remind_before_hours", 12),
                "next", "end");
        Map<String, Object> end = Map.of("id", "end", "type", "END", "outcome", "APPROVED");
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("nodes", List.of(start, approve, end));
        return document;
    }
}
