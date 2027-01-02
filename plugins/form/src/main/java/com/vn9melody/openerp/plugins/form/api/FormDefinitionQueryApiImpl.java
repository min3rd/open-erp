package com.vn9melody.openerp.plugins.form.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.model.FormDefinition;
import com.vn9melody.openerp.plugins.form.repository.FormOperation;
import com.vn9melody.openerp.plugins.form.repository.FormRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * In-process implementation of {@link FormDefinitionQueryApi}
 * (Sprint 14 / ADR-S14-002 1.1 §5). Read-only; every row is loaded through
 * the typed {@link FormRepository} on {@code pu-form} under the authenticated
 * tenant context.
 *
 * <p><b>Scope metadata convention (existing schema, no migration):</b> the
 * form definition's {@code entity_mapping} JSONB carries the scope metadata
 * keys {@code entity_type}, {@code scope_level} ({@code SYSTEM}/{@code TENANT}/
 * {@code BRANCH}), optional {@code branch_id} and {@code system_locked_fields}
 * (or the same keys nested under {@code meta}/{@code _meta}/{@code form_meta}).
 * Existing answer-to-entity mapping entries remain untouched because
 * non-object entries are ignored by the response mapping code.</p>
 */
@ApplicationScoped
public class FormDefinitionQueryApiImpl implements FormDefinitionQueryApi {

    private static final String MODULE_KEY = "form";
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 1000;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Core system-locked fields per CRM entity type (ADR-S14-002 §5). */
    private static final Map<String, List<String>> DEFAULT_LOCKED_FIELDS = Map.ofEntries(
            Map.entry("CRM_LEAD", List.of("tax_code", "phone", "email", "owner_id", "branch_id",
                    "pipeline_id", "stage_id", "expected_amount", "probability", "lost_reason")),
            Map.entry("CRM_ACCOUNT", List.of("tax_code", "credit_limit", "phone", "email",
                    "owner_id", "branch_id")),
            Map.entry("CRM_CONTACT", List.of("phone", "email", "owner_id", "branch_id")),
            Map.entry("CRM_OPPORTUNITY", List.of("owner_id", "branch_id", "pipeline_id", "stage_id",
                    "expected_amount", "probability", "lost_reason")),
            Map.entry("CRM_QUOTATION", List.of("sku_id", "qty", "unit_price", "discount",
                    "grand_total", "owner_id", "branch_id")),
            Map.entry("CRM_SALES_ORDER", List.of("sku_id", "qty", "unit_price", "discount",
                    "grand_total", "order_id", "owner_id", "branch_id")),
            Map.entry("CRM_CONTRACT", List.of("owner_id", "branch_id")),
            Map.entry("CRM_RMA", List.of("order_id", "serial_no", "rma_reason", "qty")),
            Map.entry("CRM_TICKET", List.of("priority", "sla_policy_id", "owner_id", "branch_id")),
            Map.entry("CRM_CSAT", List.of("ticket_id", "order_id")),
            Map.entry("PUR_SUPPLIER", List.of("supplier_code", "name", "tax_code", "group_code", "payment_term_code")),
            Map.entry("PUR_PR", List.of("department_id", "required_date", "sku_id", "qty", "estimated_unit_price")),
            Map.entry("PUR_RFQ", List.of("title", "quote_deadline", "sku_id", "qty")),
            Map.entry("PUR_PO", List.of("supplier_id", "branch_id", "sku_id", "qty", "unit_price", "grand_total")),
            Map.entry("PUR_SES", List.of("po_id", "acceptance_date", "accepted_qty")),
            Map.entry("PUR_BILL", List.of("supplier_id", "invoice_series", "invoice_number", "invoice_date", "grand_total")),
            Map.entry("PUR_RETURN", List.of("po_id", "supplier_id", "return_reason", "return_qty")),
            Map.entry("ACC_PAYMENT_REQUEST", List.of("direction", "partner_id", "currency_code", "total_amount", "cashflow_category_code")),
            Map.entry("ACC_CASH_RECEIPT", List.of("cash_account_id", "partner_id", "currency_code", "amount", "voucher_date")),
            Map.entry("ACC_CASH_PAYMENT", List.of("cash_account_id", "partner_id", "currency_code", "amount", "voucher_date")),
            Map.entry("ACC_BANK_ORDER", List.of("cash_account_id", "partner_id", "currency_code", "amount", "voucher_date")),
            Map.entry("ACC_EMPLOYEE_ADVANCE", List.of("employee_id", "requested_amount", "due_date", "reason")),
            Map.entry("ACC_EXPENSE_CLAIM", List.of("employee_id", "advance_id", "total_claimed", "settlement_mode")),
            Map.entry("ACC_MANUAL_JOURNAL", List.of("posting_date", "currency_code", "total_debit_base", "total_credit_base")),
            Map.entry("ACC_FIXED_ASSET", List.of("asset_code", "asset_type", "original_cost", "useful_life_months", "start_date")));

    public static final Set<String> SUPPORTED_ENTITY_TYPES = Set.copyOf(DEFAULT_LOCKED_FIELDS.keySet());

    @Inject
    FormRepository repository;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public Optional<FormDefinitionSnapshot> resolveDefinition(String entityType, UUID branchId) {
        requireActive();
        UUID tenantId = requireTenant();
        if (entityType == null || entityType.isBlank()) {
            return Optional.empty();
        }
        String normalizedType = entityType.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_ENTITY_TYPES.contains(normalizedType)) {
            return Optional.empty();
        }

        List<Candidate> branches = new ArrayList<>();
        List<Candidate> tenants = new ArrayList<>();
        List<Candidate> systems = new ArrayList<>();
        LinkedHashSet<String> systemLocked = new LinkedHashSet<>(DEFAULT_LOCKED_FIELDS.get(normalizedType));

        for (FormDefinition definition : loadPublishedDefinitions(tenantId)) {
            Map<String, Object> meta = metadata(definition.entityMapping());
            String declaredType = firstString(meta, "entity_type", "entityType");
            if (declaredType == null || !normalizedType.equalsIgnoreCase(declaredType.trim())) {
                continue;
            }
            String scope = resolveScope(meta);
            if (scope == null) {
                continue;
            }
            Candidate candidate = new Candidate(definition, scope, lockedFields(meta));
            switch (scope) {
                case "BRANCH" -> {
                    if (branchId != null && branchId.equals(branchId(meta))) {
                        branches.add(candidate);
                    }
                }
                case "TENANT" -> tenants.add(candidate);
                case "SYSTEM" -> {
                    systems.add(candidate);
                    systemLocked.addAll(candidate.lockedFields());
                    systemLocked.addAll(documentLockedFields(candidate.definition().document()));
                }
                default -> { }
            }
        }

        Candidate resolved = pickLatest(branches);
        if (resolved == null) {
            resolved = pickLatest(tenants);
        }
        if (resolved == null) {
            resolved = pickLatest(systems);
        }
        if (resolved == null) {
            return Optional.empty();
        }
        systemLocked.addAll(resolved.lockedFields());
        systemLocked.addAll(documentLockedFields(resolved.definition().document()));
        int formVersion = resolved.definition().latestVersion() == null
                ? 1 : resolved.definition().latestVersion();
        return Optional.of(new FormDefinitionSnapshot(
                resolved.definition().id(), formVersion,
                schemaJson(resolved.definition().document()),
                List.copyOf(systemLocked), resolved.scope()));
    }

    private List<FormDefinition> loadPublishedDefinitions(UUID tenantId) {
        List<FormDefinition> result = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            var rows = repository.query(FormOperation.FORM_LIST,
                    Map.of("page", page, "size", PAGE_SIZE), tenantId).rows();
            for (Map<String, Object> row : rows) {
                FormDefinition definition = FormDefinition.from(row);
                if ("PUBLISHED".equalsIgnoreCase(definition.publishStatus())) {
                    result.add(definition);
                }
            }
            if (rows.size() < PAGE_SIZE) {
                break;
            }
        }
        return result;
    }

    private Candidate pickLatest(List<Candidate> candidates) {
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.stream()
                .max(Comparator
                        .comparing((Candidate c) -> c.definition().updatedAt() == null
                                ? OffsetDateTime.MIN : c.definition().updatedAt())
                        .thenComparing(c -> String.valueOf(c.definition().id())))
                .orElse(null);
    }

    private Map<String, Object> metadata(Map<String, Object> entityMapping) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (entityMapping == null) {
            return merged;
        }
        for (String nestedKey : List.of("meta", "_meta", "form_meta")) {
            Object nested = entityMapping.get(nestedKey);
            if (nested instanceof Map<?, ?> map) {
                map.forEach((key, value) -> {
                    if (key != null && value != null) {
                        merged.put(String.valueOf(key), value);
                    }
                });
            }
        }
        entityMapping.forEach((key, value) -> {
            if (key != null && value != null) {
                merged.put(key, value);
            }
        });
        return merged;
    }

    private String resolveScope(Map<String, Object> meta) {
        String raw = firstString(meta, "scope_level", "scopeLevel");
        if (raw != null && !raw.isBlank()) {
            String normalized = raw.trim().toUpperCase(Locale.ROOT);
            if (Set.of("SYSTEM", "TENANT", "BRANCH").contains(normalized)) {
                return normalized;
            }
            return null;
        }
        return branchId(meta) != null ? "BRANCH" : "TENANT";
    }

    private UUID branchId(Map<String, Object> meta) {
        String raw = firstString(meta, "branch_id", "branchId");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private List<String> lockedFields(Map<String, Object> meta) {
        Object raw = meta.containsKey("system_locked_fields")
                ? meta.get("system_locked_fields") : meta.get("systemLockedFields");
        if (raw == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        if (raw instanceof Collection<?> items) {
            for (Object item : items) {
                addField(result, item);
            }
        } else if (raw instanceof String text) {
            for (String part : text.split(",")) {
                addField(result, part);
            }
        }
        return result;
    }

    private void addField(List<String> result, Object raw) {
        if (raw == null) {
            return;
        }
        String value = String.valueOf(raw).trim();
        if (!value.isEmpty() && !result.contains(value)) {
            result.add(value);
        }
    }

    private List<String> documentLockedFields(Map<String, Object> document) {
        if (document == null || !(document.get("items") instanceof List<?> items)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (Object itemObj : items) {
            if (itemObj instanceof Map<?, ?> item
                    && Boolean.TRUE.equals(item.get("system_locked"))
                    && item.get("ref") != null) {
                addField(result, item.get("ref"));
            }
        }
        return result;
    }

    private String firstString(Map<String, Object> meta, String... keys) {
        for (String key : keys) {
            Object value = meta.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private String schemaJson(Map<String, Object> document) {
        try {
            return MAPPER.writeValueAsString(document == null ? Map.of() : document);
        } catch (Exception e) {
            return "{}";
        }
    }

    private void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(ResponseKey.MODULE.getKey(), MODULE_KEY));
        }
    }

    private UUID requireTenant() {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        return tenantId;
    }

    private record Candidate(FormDefinition definition, String scope, List<String> lockedFields) {
    }
}
