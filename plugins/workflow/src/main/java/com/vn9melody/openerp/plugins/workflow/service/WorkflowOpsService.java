package com.vn9melody.openerp.plugins.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Control-plane operations for workflow (ADR-S21-004 1.2 §4.2.2 A7): SLA scan
 * and tenant bootstrap with fixed default seed. No tenant business payload is
 * accepted or returned, so this stays outside the zero-REST data plane.
 */
@ApplicationScoped
public class WorkflowOpsService {

    public static final String EMPLOYEE_PROFILE_CHANGE_KEY = "employee-profile-change";

    @Inject
    WorkflowRepository repository;

    @Inject
    TenantContext context;

    @Inject
    WorkflowEngineService engineService;

    @Inject
    WorkflowCrmDefinitionSeeder crmDefinitionSeeder;

    public int scanSla() {
        return engineService.scanSla();
    }

    public Map<String, Object> bootstrapTenant() {
        ensureEmployeeProfileChangeDefinition();
        crmDefinitionSeeder.ensureForCurrentTenant();
        return Map.of("definition_key", EMPLOYEE_PROFILE_CHANGE_KEY,
                "crm_definition_keys", com.vn9melody.openerp.plugins.workflow.api.WorkflowCrmDefinitions.ALL_KEYS);
    }

    @SuppressWarnings("unchecked")
    private void ensureEmployeeProfileChangeDefinition() {
        var existing = repository.query(WorkflowOperation.DEFINITION_LATEST,
                Map.of("key", EMPLOYEE_PROFILE_CHANGE_KEY, "status", "PUBLISHED"),
                context.tenantId()).rows();
        if (!existing.isEmpty()) {
            return;
        }
        Map<String, Object> document = Map.of("nodes", List.of(
                Map.of("id", "start", "type", "START", "next", "step_manager"),
                Map.of("id", "step_manager", "type", "APPROVAL",
                        "name", "Quản lý trực tiếp",
                        "approval_mode", "ANY_ONE",
                        "assignment", Map.of("kind", "MANAGER_OF",
                                "field_ref", "initiator.manager_user_id"),
                        "sla", Map.of("due_hours", 48, "remind_before_hours", 12),
                        "next", "step_role"),
                Map.of("id", "step_role", "type", "APPROVAL",
                        "name", "Theo vai trò",
                        "approval_mode", "ANY_ONE",
                        "assignment", Map.of("kind", "ROLE", "role", "TENANT_ADMIN"),
                        "sla", Map.of("due_hours", 72, "remind_before_hours", 24),
                        "next", "end"),
                Map.of("id", "end", "type", "END", "outcome", "APPROVED")));
        String documentJson;
        try {
            documentJson = new ObjectMapper().writeValueAsString(document);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize seed document", e);
        }
        var result = repository.write(WorkflowOperation.DEFINITION_INSERT, Map.of(
                "key", EMPLOYEE_PROFILE_CHANGE_KEY,
                "version", 1,
                "status", "PUBLISHED",
                "document", documentJson), context.tenantId());
        repository.write(WorkflowOperation.DEFINITION_PUBLISH, Map.of(
                "id", result.get(0).get("id"),
                "status", "PUBLISHED",
                "published_at", OffsetDateTime.now()), context.tenantId());
    }
}
