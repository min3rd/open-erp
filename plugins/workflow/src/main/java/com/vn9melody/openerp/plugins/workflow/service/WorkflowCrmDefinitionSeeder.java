package com.vn9melody.openerp.plugins.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowCrmDefinitions;
import com.vn9melody.openerp.plugins.workflow.model.WorkflowDefinition;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowOperation;
import com.vn9melody.openerp.plugins.workflow.repository.WorkflowRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent per-tenant seeder for the 8 CRM approval definitions
 * (Sprint 14 / ADR-S14-002 1.1 §4). Uses the existing workflow definition
 * service/repository; no Flyway migration is required because definitions are
 * tenant-scoped rows in {@code plg_workflow_definitions}.
 */
@ApplicationScoped
public class WorkflowCrmDefinitionSeeder {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Inject
    WorkflowRepository repository;

    @Inject
    WorkflowDefinitionService definitionService;

    @Inject
    TenantContext context;

    /**
     * Ensures every CRM definition key has a PUBLISHED definition for the
     * current tenant. Returns the keys newly created/published in this call.
     */
    @Transactional
    public List<String> ensureForCurrentTenant() {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context is required to seed CRM workflow definitions");
        }
        List<String> created = new ArrayList<>();
        for (String key : WorkflowCrmDefinitions.ALL_KEYS) {
            var latest = repository.query(WorkflowOperation.DEFINITION_LATEST,
                    Map.of("key", key), tenantId).rows();
            if (!latest.isEmpty()) {
                WorkflowDefinition current = WorkflowDefinition.from(latest.get(0));
                if ("PUBLISHED".equalsIgnoreCase(current.status())) {
                    continue;
                }
                if ("DRAFT".equalsIgnoreCase(current.status())) {
                    definitionService.publish(current.id());
                    created.add(key);
                    continue;
                }
                // ARCHIVED/replaced: add a new version rather than reusing a
                // version number that already exists for the tenant/key.
                int nextVersion = (current.version() == null ? 0 : current.version()) + 1;
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("key", key);
                params.put("version", nextVersion);
                params.put("status", "DRAFT");
                params.put("document", writeJson(WorkflowCrmDefinitions.documentFor(key)));
                if (context.userId() != null) {
                    params.put("created_by", context.userId());
                }
                var inserted = repository.write(WorkflowOperation.DEFINITION_INSERT,
                        params, tenantId);
                if (inserted.isEmpty()) {
                    continue;
                }
                UUID newId = UUID.fromString(String.valueOf(inserted.get(0).get("id")));
                definitionService.publish(newId);
                created.add(key);
                continue;
            }
            var dto = definitionService.create(key, WorkflowCrmDefinitions.documentFor(key));
            definitionService.publish(dto.id());
            created.add(key);
        }
        return created;
    }

    private static String writeJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize CRM workflow definition document", e);
        }
    }
}
