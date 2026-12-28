package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmWorkflowLinkRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Adapter over the SDK {@link WorkflowCommandPort} (TASK-807 contract) for CRM
 * approval flows: discount approval, credit override/limit change, customer
 * merge, RMA/contract/reversal (TASK-809). Missing definitions map to 409
 * {@code CRM_WORKFLOW_DEFINITION_MISSING}; no CRM-owned approval tree.
 */
@ApplicationScoped
public class CrmWorkflowSupport {

    private static final Logger LOG = Logger.getLogger(CrmWorkflowSupport.class);

    public static final String DISCOUNT_APPROVAL = "crm.discount_approval";
    public static final String CREDIT_OVERRIDE = "crm.credit_override";
    public static final String RMA_APPROVAL = "crm.rma_approval";
    public static final String CONTRACT_APPROVAL = "crm.contract_approval";
    public static final String PAYMENT_REVERSAL = "crm.payment_reversal";
    public static final String CUSTOMER_MERGE = "crm.customer_merge";
    public static final String CREDIT_LIMIT_CHANGE = "crm.credit_limit_change";
    public static final String OWNER_REASSIGN = "crm.owner_reassign";

    private static final Map<String, String> APPROVER_ROLES = Map.of(
        DISCOUNT_APPROVAL, "SALES_MANAGER",
        CREDIT_OVERRIDE, "CFO",
        RMA_APPROVAL, "BRANCH_MANAGER",
        CONTRACT_APPROVAL, "CFO",
        PAYMENT_REVERSAL, "CFO",
        CUSTOMER_MERGE, "CRM_ADMIN",
        CREDIT_LIMIT_CHANGE, "CFO",
        OWNER_REASSIGN, "SALES_MANAGER");

    private static final String ROLE_USERS_PREFIX = "role_users_";

    @Inject Instance<WorkflowCommandPort> workflow;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmWorkflowLinkRepository links;
    @Inject CrmContextSupport ctx;

    public record OpenResult(UUID instanceId, CrmWorkflowLink link) {}

    public String resolveDefinitionKey(JsonNode workflowDefinitionMap, String triggerCode,
                                       String defaultKey) {
        if (workflowDefinitionMap != null && workflowDefinitionMap.isObject()) {
            JsonNode value = workflowDefinitionMap.get(triggerCode);
            if (value != null && value.isTextual() && !value.asText().isBlank()) {
                return value.asText().trim();
            }
            JsonNode fallback = workflowDefinitionMap.get(defaultKey);
            if (fallback != null && fallback.isTextual() && !fallback.asText().isBlank()) {
                return fallback.asText().trim();
            }
        }
        return defaultKey;
    }

    public OpenResult open(UUID tenantId, UUID actorId, String definitionKey, String triggerCode,
                           String entityType, UUID entityId, String businessKey,
                           String idempotencyKey, UUID ownerEmployeeId) {
        if (workflow == null || workflow.isUnsatisfied()) {
            throw definitionMissing(definitionKey, triggerCode);
        }
        String role = APPROVER_ROLES.get(definitionKey);
        Map<String, Object> context = new LinkedHashMap<>();
        context.put(CrmResponseKey.Json.BUSINESS_KEY, businessKey);
        context.put(CrmResponseKey.Json.ENTITY_TYPE, entityType);
        context.put(CrmResponseKey.Json.ENTITY_ID, entityId.toString());
        Map<String, Object> sourceRef = new LinkedHashMap<>();
        sourceRef.put(CrmResponseKey.Json.BUSINESS_KEY, businessKey);
        sourceRef.put(CrmResponseKey.Json.ENTITY_TYPE, entityType);
        sourceRef.put(CrmResponseKey.Json.ENTITY_ID, entityId.toString());
        context.put(CrmResponseKey.Json.SOURCE_REF, sourceRef);
        if (role != null) {
            List<String> users = ctx.roleUsers(role, ownerEmployeeId);
            context.put(ROLE_USERS_PREFIX + role, users);
        }
        UUID instanceId;
        try {
            instanceId = workflow.get().openInstance(definitionKey, context, idempotencyKey,
                actorId);
        } catch (ApiException e) {
            if ("WORKFLOW_DEFINITION_NOT_FOUND".equals(e.getCode())
                || "WORKFLOW_NOT_PUBLISHED".equals(e.getCode())) {
                throw definitionMissing(definitionKey, triggerCode);
            }
            throw e;
        } catch (RuntimeException e) {
            LOG.warnf("CRM workflow open failed: %s (%s)", definitionKey,
                e.getClass().getSimpleName());
            throw definitionMissing(definitionKey, triggerCode);
        }
        CrmWorkflowLink link = new CrmWorkflowLink();
        link.id = UUID.randomUUID();
        link.tenantId = tenantId;
        link.entityType = entityType;
        link.entityId = entityId;
        link.triggerCode = triggerCode;
        link.definitionKey = definitionKey;
        link.workflowInstanceId = instanceId;
        link.status = WorkflowLinkStatus.OPEN;
        link.requestedBy = actorId;
        link.requestedAt = Instant.now();
        link.updatedAt = Instant.now();
        links.persist(link);
        return new OpenResult(instanceId, link);
    }

    public void act(UUID taskId, UUID actorId, String action, String comment) {
        if (workflow == null || workflow.isUnsatisfied()) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND, Map.of());
        }
        workflow.get().act(taskId, actorId, action, comment, null, null);
    }

    /**
     * Binds the client-supplied {@code task_id} to the open workflow link of the
     * entity being approved (BUG-841 / IR-09). The workflow engine only validates
     * tenant task status and actor assignment, not which CRM entity/link the task
     * belongs to, so every CRM approval-action endpoint must call this after
     * resolving the entity's OPEN link and before {@link #act}. Fail-closed:
     * missing workflow module, link or progress → 409
     * {@code CRM_WORKFLOW_LINK_NOT_FOUND} (same as {@link #act} when the
     * workflow module is unavailable); a task id that is not an open
     * ({@code PENDING}/{@code IN_PROGRESS}) task of that link → 400
     * {@code CRM_VALIDATION_FAILED} with {@code errors[0].field=task_id} and
     * {@code errors[0].code=VALIDATION_INVALID}. Never mutates any state.
     */
    public void requireOpenLinkTask(CrmWorkflowLink link, UUID taskId) {
        if (taskId == null) {
            throw CrmSupport.validation("task_id", "VALIDATION_REQUIRED", Map.of());
        }
        if (link == null || link.workflowInstanceId == null) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND, Map.of());
        }
        WorkflowCommandPort.WorkflowProgressView view = progress(link.workflowInstanceId);
        if (view == null || view.tasks() == null) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND, Map.of());
        }
        for (WorkflowCommandPort.WorkflowTaskView task : view.tasks()) {
            if (task == null || task.taskId() == null) {
                continue;
            }
            UUID candidate;
            try {
                candidate = UUID.fromString(task.taskId().trim());
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            if (taskId.equals(candidate)
                    && ("PENDING".equalsIgnoreCase(task.status())
                        || "IN_PROGRESS".equalsIgnoreCase(task.status()))) {
                return;
            }
        }
        throw CrmSupport.validation("task_id", "VALIDATION_INVALID", Map.of());
    }

    public CrmWorkflowLink findOpenLink(UUID tenantId, String entityType, UUID entityId) {
        return links.find(
                "tenantId = ?1 and entityType = ?2 and entityId = ?3 and status = ?4 "
                    + "order by requestedAt desc, id desc",
                tenantId, entityType, entityId, WorkflowLinkStatus.OPEN)
            .firstResult();
    }

    public CrmWorkflowLink latestLink(UUID tenantId, String entityType, UUID entityId) {
        return links.find(
                "tenantId = ?1 and entityType = ?2 and entityId = ?3 "
                    + "order by requestedAt desc, id desc",
                tenantId, entityType, entityId)
            .firstResult();
    }

    public CrmWorkflowLink findByInstance(UUID tenantId, UUID instanceId) {
        if (instanceId == null) {
            return null;
        }
        return links.find("tenantId = ?1 and workflowInstanceId = ?2", tenantId, instanceId)
            .firstResult();
    }

    public void completeLink(CrmWorkflowLink link, WorkflowLinkStatus status) {
        if (link == null) {
            return;
        }
        link.status = status;
        link.completedAt = Instant.now();
        link.updatedAt = Instant.now();
    }

    public WorkflowCommandPort.WorkflowProgressView progress(UUID instanceId) {
        if (workflow == null || workflow.isUnsatisfied()) {
            return null;
        }
        try {
            return workflow.get().progress(instanceId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Resolves the id of the open (PENDING/IN_PROGRESS) workflow task for the
     * entity's open workflow link, or {@code null} when no link/task exists
     * (BUG-829 / Finding B). Safe against missing workflow module, missing
     * link, malformed task ids and progress failures; never throws.
     */
    public UUID pendingTaskId(UUID tenantId, String entityType, UUID entityId) {
        if (tenantId == null || entityType == null || entityId == null) {
            return null;
        }
        CrmWorkflowLink link = findOpenLink(tenantId, entityType, entityId);
        if (link == null || link.workflowInstanceId == null) {
            return null;
        }
        WorkflowCommandPort.WorkflowProgressView progress = progress(link.workflowInstanceId);
        if (progress == null || progress.tasks() == null) {
            return null;
        }
        for (WorkflowCommandPort.WorkflowTaskView task : progress.tasks()) {
            if (task == null || task.taskId() == null) {
                continue;
            }
            if ("PENDING".equalsIgnoreCase(task.status())
                    || "IN_PROGRESS".equalsIgnoreCase(task.status())) {
                try {
                    return UUID.fromString(task.taskId());
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static ApiException definitionMissing(String definitionKey, String triggerCode) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.DEFINITION_KEY, definitionKey);
        params.put(CrmResponseKey.Json.TRIGGER_CODE, triggerCode);
        return CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_DEFINITION_MISSING, params);
    }
}
