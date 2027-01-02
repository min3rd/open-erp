package com.vn9melody.openerp.plugins.workflow.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default Accounting (SME) approval workflow definition keys and documents
 * (Sprint 17 / TASK-838; ANL-S17-001 v1.0 Phụ lục C).
 */
public final class WorkflowAccountingDefinitions {

    private WorkflowAccountingDefinitions() {
    }

    public static final String PAYMENT_REQUEST = "accounting.payment_request";
    public static final String CASH_VOUCHER = "accounting.cash_voucher";
    public static final String FUND_TRANSFER = "accounting.fund_transfer";
    public static final String EMPLOYEE_ADVANCE = "accounting.employee_advance";
    public static final String EXPENSE_CLAIM = "accounting.expense_claim";
    public static final String AR_AP_OFFSET = "accounting.ar_ap_offset";
    public static final String PAYMENT_RUN = "accounting.payment_run";
    public static final String MANUAL_JOURNAL = "accounting.manual_journal";
    public static final String PERIOD_UNLOCK = "accounting.period_unlock";
    public static final String FS_DOSSIER = "accounting.fs_dossier";

    public static final List<String> ALL_KEYS = List.of(
            PAYMENT_REQUEST, CASH_VOUCHER, FUND_TRANSFER, EMPLOYEE_ADVANCE,
            EXPENSE_CLAIM, AR_AP_OFFSET, PAYMENT_RUN, MANUAL_JOURNAL,
            PERIOD_UNLOCK, FS_DOSSIER);

    public static final Map<String, String> APPROVER_ROLES = Map.of(
            PAYMENT_REQUEST, "DEPT_MANAGER",
            CASH_VOUCHER, "CHIEF_ACCOUNTANT",
            FUND_TRANSFER, "CHIEF_ACCOUNTANT",
            EMPLOYEE_ADVANCE, "DEPT_MANAGER",
            EXPENSE_CLAIM, "CHIEF_ACCOUNTANT",
            AR_AP_OFFSET, "CHIEF_ACCOUNTANT",
            PAYMENT_RUN, "CFO",
            MANUAL_JOURNAL, "CHIEF_ACCOUNTANT",
            PERIOD_UNLOCK, "CFO",
            FS_DOSSIER, "CFO");

    public static Map<String, Object> documentFor(String definitionKey) {
        String role = APPROVER_ROLES.get(definitionKey);
        if (role == null) {
            throw new IllegalArgumentException("Unknown Accounting workflow definition key: " + definitionKey);
        }
        String label = definitionKey.substring("accounting.".length());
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
