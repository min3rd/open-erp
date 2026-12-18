package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.audit.AuditRecorder;
import com.vn9melody.openerp.core.enums.AuditResult;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.dto.ModuleSummaryDto;
import com.vn9melody.openerp.core.module.dto.TenantModuleAdminDto;
import com.vn9melody.openerp.core.module.dto.TenantModuleStatusDto;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Module enablement per tenant backed by {@code tenant_modules}
 * (ADR-S22-005 D-041/D-042/D-047, DES-API-S22-001 §5).
 *
 * <p>All public operations run inside a tenant-bound transaction:
 * {@link TenantJpaContext#withTenant(UUID, java.util.function.Supplier)} binds
 * the tenant for the default PU resolver and
 * {@link TenantGucTransaction#execute(UUID, TenantGucTransaction.TenantAction)}
 * applies the transaction-local GUC + {@code SET LOCAL ROLE openerp_app}
 * (joining an existing request transaction when present, or opening a new
 * transaction for platform/background paths).</p>
 */
@ApplicationScoped
public class TenantModuleService {

    private static final Logger LOG = Logger.getLogger(TenantModuleService.class);

    public static final String AUDIT_RESOURCE_TYPE = "TENANT_MODULE";
    public static final String AUDIT_ACTION_ENABLE = "MODULE_ENABLE";
    public static final String AUDIT_ACTION_DISABLE = "MODULE_DISABLE";
    public static final String AUDIT_ACTION_PLATFORM_ENABLE = "PLATFORM_MODULE_ENABLE";
    public static final String AUDIT_ACTION_PLATFORM_DISABLE = "PLATFORM_MODULE_DISABLE";

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    TenantModuleRepository repository;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    AuditRecorder auditRecorder;

    @Inject
    EntityManager entityManager;

    /** Provisioning counts used by setup status (expected/provisioned/active). */
    public record ModuleCounts(int expected, long provisioned, long active) {
        public long pending() {
            return Math.max(0, expected - provisioned);
        }
    }

    /** Module summaries for {@code GET /api/v1/modules} (all 10 registry modules). */
    public List<ModuleSummaryDto> listModules(UUID tenantId) {
        return inTenantScope(tenantId, () -> buildSummaries(tenantId));
    }

    /** Full admin rows for {@code GET /api/v1/tenant/modules} and the platform variant. */
    public List<TenantModuleAdminDto> listForTenant(UUID tenantId) {
        return inTenantScope(tenantId, () -> buildAdminRows(tenantId));
    }

    /** Current status of one module; missing row is treated as {@code INACTIVE}. */
    public TenantModuleStatus statusOf(UUID tenantId, ModuleKey key) {
        return inTenantScope(tenantId, () -> statusMap(tenantId)
                .getOrDefault(key.value(), TenantModuleStatus.INACTIVE));
    }

    /**
     * Read path used by {@code ModuleAccessFilter} and in-process module ports
     * that already run inside a tenant GUC transaction. Missing row is
     * fail-closed ({@code false}).
     */
    public boolean isEnabledInCurrentTransaction(UUID tenantId, ModuleKey key) {
        if (tenantId == null || key == null) {
            return false;
        }
        return repository.isActive(tenantId, key.value());
    }

    /** All rows in the caller's tenant transaction keyed by module key. */
    public Map<String, TenantModule> rowsInCurrentTransaction(UUID tenantId) {
        Map<String, TenantModule> rows = new LinkedHashMap<>();
        for (TenantModule row : repository.listByTenant(tenantId)) {
            rows.put(row.moduleKey, row);
        }
        return rows;
    }

    /**
     * Creates any missing rows for default-enabled modules
     * ({@code defaultEnabled = true} → ACTIVE, source DEFAULT). Existing rows
     * are preserved (legacy INACTIVE stays INACTIVE; re-running is idempotent).
     *
     * <p>Always runs in its own new transaction so it is safe from JTA
     * {@code afterCompletion} callbacks (onboarding) and from allowlisted setup
     * requests that carry no tenant transaction.</p>
     */
    public int enableDefaults(UUID tenantId) {
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation");
        }
        return TenantJpaContext.withTenant(tenantId, () -> QuarkusTransaction.requiringNew().call(() -> {
            applyTenantGuc(tenantId);
            applyRuntimeRole();
            return enableDefaultsInTransaction(tenantId);
        }));
    }

    /** Counts of provisioned/active module rows for setup status (tenant-scoped). */
    public ModuleCounts countsForTenant(UUID tenantId) {
        return inTenantScope(tenantId, () -> {
            List<TenantModule> rows = repository.listByTenant(tenantId);
            long active = rows.stream()
                    .filter(row -> row.status == TenantModuleStatus.ACTIVE)
                    .count();
            return new ModuleCounts(moduleRegistry.defaults().size(), rows.size(), active);
        });
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('app.current_tenant_id', ?1, true), "
                    + "set_config('app.tenant_id', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }

    private void applyRuntimeRole() {
        try {
            Boolean canSetRole = (Boolean) entityManager.createNativeQuery(
                    "SELECT (r.rolsuper OR pg_has_role(current_user, 'openerp_app', 'MEMBER')) "
                        + "AND EXISTS (SELECT 1 FROM pg_roles app WHERE app.rolname = 'openerp_app') "
                        + "FROM pg_roles r WHERE r.rolname = current_user")
                .getSingleResult();
            if (Boolean.TRUE.equals(canSetRole)) {
                entityManager.createNativeQuery("SET LOCAL ROLE openerp_app").executeUpdate();
            }
        } catch (RuntimeException e) {
            LOG.debugf("Tenant runtime role was not applied: %s", e.getMessage());
        }
    }

    /**
     * Toggles a module status with dependency validation, optimistic version
     * check, idempotent no-op handling and audit.
     */
    public TenantModuleStatusDto setStatus(UUID tenantId, ModuleKey key, TenantModuleStatus target,
                                           Integer expectedVersion, UUID actorUserId, ModuleSource source) {
        if (key == null) {
            throw new ApiException(404, ErrorCode.MODULE_NOT_FOUND, "Module not found",
                    Map.of(ResponseKey.MODULE.getKey(), ""));
        }
        if (target == null) {
            throw new ApiException(400, ErrorCode.MODULE_STATUS_INVALID, "Invalid module status",
                    Map.of(ResponseKey.STATUS.getKey(), ""));
        }
        ModuleDescriptor descriptor = moduleRegistry.find(key)
                .orElseThrow(() -> new ApiException(404, ErrorCode.MODULE_NOT_FOUND, "Module not found",
                        Map.of(ResponseKey.MODULE.getKey(), key.value())));
        ModuleSource effectiveSource = source != null ? source : ModuleSource.TENANT_ADMIN;
        return inTenantScope(tenantId, () -> setStatusInTransaction(
                tenantId, descriptor, target, expectedVersion, actorUserId, effectiveSource));
    }

    private List<ModuleSummaryDto> buildSummaries(UUID tenantId) {
        Map<String, TenantModuleStatus> statuses = statusMap(tenantId);
        List<ModuleSummaryDto> items = new ArrayList<>();
        for (ModuleDescriptor descriptor : moduleRegistry.ordered()) {
            TenantModuleStatus status = statuses.getOrDefault(
                    descriptor.key().value(), TenantModuleStatus.INACTIVE);
            items.add(new ModuleSummaryDto(
                    descriptor.key().value(),
                    descriptor.nameKey(),
                    descriptor.descriptionKey(),
                    descriptor.version(),
                    status,
                    status == TenantModuleStatus.ACTIVE,
                    descriptor.defaultEnabled(),
                    dependencyValues(descriptor),
                    platformValues(descriptor),
                    descriptor.order()));
        }
        return items;
    }

    private List<TenantModuleAdminDto> buildAdminRows(UUID tenantId) {
        Map<String, TenantModule> rows = rowsInCurrentTransaction(tenantId);
        List<TenantModuleAdminDto> items = new ArrayList<>();
        for (ModuleDescriptor descriptor : moduleRegistry.ordered()) {
            TenantModule row = rows.get(descriptor.key().value());
            TenantModuleStatus status = row != null ? row.status : TenantModuleStatus.INACTIVE;
            boolean active = status == TenantModuleStatus.ACTIVE;
            List<String> dependencies = dependencyValues(descriptor);
            boolean dependenciesActive = descriptor.dependencies().stream()
                    .allMatch(dep -> statusOfRow(rows, dep) == TenantModuleStatus.ACTIVE);
            List<String> dependents = moduleRegistry.dependentsOf(descriptor.key()).stream()
                    .filter(dep -> statusOfRow(rows, dep.key()) == TenantModuleStatus.ACTIVE)
                    .map(dep -> dep.key().value())
                    .toList();
            items.add(new TenantModuleAdminDto(
                    descriptor.key().value(),
                    descriptor.nameKey(),
                    descriptor.descriptionKey(),
                    descriptor.version(),
                    status,
                    active,
                    descriptor.defaultEnabled(),
                    dependencies,
                    dependents,
                    platformValues(descriptor),
                    !active && dependenciesActive,
                    active && dependents.isEmpty(),
                    row != null ? row.updatedAt : null,
                    row != null ? row.rowVersion : 0));
        }
        return items;
    }

    private TenantModuleStatusDto setStatusInTransaction(UUID tenantId, ModuleDescriptor descriptor,
                                                         TenantModuleStatus target, Integer expectedVersion,
                                                         UUID actorUserId, ModuleSource source) {
        ModuleKey key = descriptor.key();
        Map<String, TenantModule> rows = rowsInCurrentTransaction(tenantId);
        TenantModule row = rows.get(key.value());
        TenantModuleStatus current = row != null ? row.status : TenantModuleStatus.INACTIVE;
        int currentVersion = row != null ? row.rowVersion : 0;

        if (expectedVersion != null && expectedVersion != currentVersion) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(ResponseKey.MODULE.getKey(), key.value());
            params.put(ResponseKey.EXPECTED_VERSION.getKey(), expectedVersion);
            params.put(ResponseKey.CURRENT_VERSION.getKey(), currentVersion);
            throw new ApiException(409, ErrorCode.MODULE_STATUS_CONFLICT,
                    "Module status version conflict", params);
        }

        if (target == current) {
            return new TenantModuleStatusDto(key.value(), target, current, currentVersion,
                    row != null ? row.updatedAt : null);
        }

        if (target == TenantModuleStatus.ACTIVE) {
            List<String> missing = new ArrayList<>();
            for (ModuleKey dependency : descriptor.dependencies().stream()
                    .sorted((left, right) -> Integer.compare(orderOf(left), orderOf(right)))
                    .toList()) {
                if (statusOfRow(rows, dependency) != TenantModuleStatus.ACTIVE) {
                    missing.add(dependency.value());
                }
            }
            if (!missing.isEmpty()) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(ResponseKey.MODULE.getKey(), key.value());
                params.put(ResponseKey.MISSING.getKey(), List.copyOf(missing));
                Map<String, Object> errorParams = new LinkedHashMap<>();
                errorParams.put(ResponseKey.MODULE.getKey(), key.value());
                errorParams.put(ResponseKey.MISSING.getKey(), List.copyOf(missing));
                List<ApiFieldError> errors = List.of(
                        new ApiFieldError(
                                "dependencies", ErrorCode.MODULE_DEPENDENCY_NOT_ENABLED, errorParams));
                throw new ApiException(409, ErrorCode.MODULE_DEPENDENCY_NOT_ENABLED,
                        "Required module dependencies are not enabled for this tenant.", params, errors);
            }
        } else {
            List<String> dependents = moduleRegistry.dependentsOf(key).stream()
                    .filter(dep -> statusOfRow(rows, dep.key()) == TenantModuleStatus.ACTIVE)
                    .map(dep -> dep.key().value())
                    .toList();
            if (!dependents.isEmpty()) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(ResponseKey.MODULE.getKey(), key.value());
                params.put(ResponseKey.DEPENDENTS.getKey(), dependents);
                Map<String, Object> errorParams = new LinkedHashMap<>();
                errorParams.put(ResponseKey.MODULE.getKey(), key.value());
                errorParams.put(ResponseKey.DEPENDENTS.getKey(), dependents);
                List<ApiFieldError> errors = List.of(
                        new ApiFieldError(
                                "dependencies", ErrorCode.MODULE_DEPENDENCY_CONFLICT, errorParams));
                throw new ApiException(409, ErrorCode.MODULE_DEPENDENCY_CONFLICT,
                        "Dependent modules are still enabled for this tenant.", params, errors);
            }
        }

        Instant now = Instant.now();
        if (row == null) {
            row = new TenantModule();
            row.tenantId = tenantId;
            row.moduleKey = key.value();
            row.status = target;
            row.source = source;
            row.createdAt = now;
            row.updatedAt = now;
            applyTransition(row, target, actorUserId, now);
            repository.persist(row);
        } else {
            row.status = target;
            row.source = source;
            row.updatedAt = now;
            applyTransition(row, target, actorUserId, now);
        }
        repository.flush();

        recordAudit(tenantId, actorUserId, source, key, current, target);

        return new TenantModuleStatusDto(key.value(), target, current, row.rowVersion, row.updatedAt);
    }

    private void applyTransition(TenantModule row, TenantModuleStatus target, UUID actorUserId, Instant now) {
        if (target == TenantModuleStatus.ACTIVE) {
            row.enabledAt = now;
            row.enabledBy = actorUserId;
            row.disabledAt = null;
            row.disabledBy = null;
        } else {
            row.disabledAt = now;
            row.disabledBy = actorUserId;
            row.enabledAt = null;
            row.enabledBy = null;
        }
    }

    private void recordAudit(UUID tenantId, UUID actorUserId, ModuleSource source, ModuleKey key,
                             TenantModuleStatus previous, TenantModuleStatus target) {
        boolean platform = source == ModuleSource.PLATFORM;
        String action;
        if (target == TenantModuleStatus.ACTIVE) {
            action = platform ? AUDIT_ACTION_PLATFORM_ENABLE : AUDIT_ACTION_ENABLE;
        } else {
            action = platform ? AUDIT_ACTION_PLATFORM_DISABLE : AUDIT_ACTION_DISABLE;
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(ResponseKey.MODULE_KEY.getKey(), key.value());
        details.put(ResponseKey.PREVIOUS_STATUS.getKey(), previous.name());
        details.put(ResponseKey.NEW_STATUS.getKey(), target.name());
        auditRecorder.record(new AuditRecorder.AuditEvent(
                tenantId, actorUserId, action, AUDIT_RESOURCE_TYPE, null,
                AuditResult.SUCCESS, details, null));
    }

    private int enableDefaultsInTransaction(UUID tenantId) {
        Map<String, TenantModule> rows = rowsInCurrentTransaction(tenantId);
        Instant now = Instant.now();
        int created = 0;
        for (ModuleDescriptor descriptor : moduleRegistry.defaults()) {
            if (rows.containsKey(descriptor.key().value())) {
                continue;
            }
            TenantModule row = new TenantModule();
            row.tenantId = tenantId;
            row.moduleKey = descriptor.key().value();
            row.status = TenantModuleStatus.ACTIVE;
            row.source = ModuleSource.DEFAULT;
            row.enabledAt = now;
            row.disabledAt = null;
            row.createdAt = now;
            row.updatedAt = now;
            repository.persist(row);
            created++;
        }
        if (created > 0) {
            repository.flush();
            LOG.infof("Enabled %d default module(s) for tenant %s", created, tenantId);
        }
        return created;
    }

    /** Statuses keyed by module key in the current transaction (missing rows absent). */
    public Map<String, TenantModuleStatus> statusMapInCurrentTransaction(UUID tenantId) {
        return statusMap(tenantId);
    }

    private Map<String, TenantModuleStatus> statusMap(UUID tenantId) {
        Map<String, TenantModuleStatus> statuses = new HashMap<>();
        for (TenantModule row : repository.listByTenant(tenantId)) {
            if (row.moduleKey != null && row.status != null) {
                statuses.put(row.moduleKey, row.status);
            }
        }
        return statuses;
    }

    private TenantModuleStatus statusOfRow(Map<String, TenantModule> rows, ModuleKey key) {
        TenantModule row = rows.get(key.value());
        return row != null && row.status != null ? row.status : TenantModuleStatus.INACTIVE;
    }

    private int orderOf(ModuleKey key) {
        return moduleRegistry.find(key).map(ModuleDescriptor::order).orElse(Integer.MAX_VALUE);
    }

    private List<String> dependencyValues(ModuleDescriptor descriptor) {
        return descriptor.dependencies().stream().map(ModuleKey::value).toList();
    }

    private List<String> platformValues(ModuleDescriptor descriptor) {
        return descriptor.platforms().stream().map(ModulePlatform::value).toList();
    }

    private <T> T inTenantScope(UUID tenantId, TenantGucTransaction.TenantAction<T> action) {
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation");
        }
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Tenant module operation failed", e);
            }
        });
    }
}
