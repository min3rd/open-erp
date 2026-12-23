package com.vn9melody.openerp.plugins.workflow.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default CRM approval workflow definition keys and documents
 * (Sprint 14 / ADR-S14-002 1.1 §4). Definitions are seeded per tenant as
 * PUBLISHED version 1 when absent; tenants can edit/replace them through the
 * existing workflow definition API.
 *
 * <p>Assignment contract for CRM callers: each approval step uses
 * {@code assignment.kind = ROLE}; pass {@code role_users_<ROLE>} (a list of
 * user ids) in the {@code WorkflowCommandPort.openInstance} context so the
 * engine can resolve assignees (existing v1 assignment semantics).</p>
 */
public final class WorkflowCrmDefinitions {

    private WorkflowCrmDefinitions() {
    }

    public static final String DISCOUNT_APPROVAL = "crm.discount_approval";
    public static final String CREDIT_OVERRIDE = "crm.credit_override";
    public static final String RMA_APPROVAL = "crm.rma_approval";
    public static final String CONTRACT_APPROVAL = "crm.contract_approval";
    public static final String PAYMENT_REVERSAL = "crm.payment_reversal";
    public static final String CUSTOMER_MERGE = "crm.customer_merge";
    public static final String CREDIT_LIMIT_CHANGE = "crm.credit_limit_change";
    public static final String OWNER_REASSIGN = "crm.owner_reassign";

    public static final List<String> ALL_KEYS = List.of(
            DISCOUNT_APPROVAL, CREDIT_OVERRIDE, RMA_APPROVAL, CONTRACT_APPROVAL,
            PAYMENT_REVERSAL, CUSTOMER_MERGE, CREDIT_LIMIT_CHANGE, OWNER_REASSIGN);

    /** Approver role per definition (matches the CRM role matrix). */
    public static final Map<String, String> APPROVER_ROLES = Map.of(
            DISCOUNT_APPROVAL, "SALES_MANAGER",
            CREDIT_OVERRIDE, "CFO",
            RMA_APPROVAL, "BRANCH_MANAGER",
            CONTRACT_APPROVAL, "CFO",
            PAYMENT_REVERSAL, "CFO",
            CUSTOMER_MERGE, "CRM_ADMIN",
            CREDIT_LIMIT_CHANGE, "CFO",
            OWNER_REASSIGN, "SALES_MANAGER");

    public static Map<String, Object> documentFor(String definitionKey) {
        String role = APPROVER_ROLES.get(definitionKey);
        if (role == null) {
            throw new IllegalArgumentException("Unknown CRM workflow definition key: " + definitionKey);
        }
        String label = definitionKey.substring("crm.".length());
        Map<String, Object> start = Map.of(
                "id", "start",
                "type", "START",
                "next", "approve");
        Map<String, Object> approve = Map.of(
                "id", "approve",
                "type", "APPROVAL",
                "name", label,
                "approval_mode", "ANY_ONE",
                "assignment", Map.of("kind", "ROLE", "role", role),
                "sla", Map.of("due_hours", 48, "remind_before_hours", 12),
                "next", "end");
        Map<String, Object> end = Map.of(
                "id", "end",
                "type", "END",
                "outcome", "APPROVED");
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("nodes", List.of(start, approve, end));
        return document;
    }
}
