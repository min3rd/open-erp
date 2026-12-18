package com.vn9melody.openerp.plugins.attendance.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.logging.Logger;

/**
 * Directory lookups for attendance. Department/branch names live in the
 * org-structure module and employee assignments live in the employee module;
 * both are read in-process through {@link OrganizationDirectoryPort} and
 * {@link EmployeeDirectoryPort} (Sprint 22 / ADR-S22-002 §2.5.2 X1, X2) instead
 * of the removed cross-plugin contract views.
 *
 * <p><strong>Scale-out (ADR-S21-004 §8.2.1 / V-S21-89 / TASK-642):</strong> the
 * cache is keyed by {@code (tenant, org_key)}, TTL bounded and invalidated per
 * tenant so updating org scope of tenant A cannot make tenant B stale. When a
 * {@link RedisDataSource} is available (normal CDI deployment) the resolved map
 * is also stored in Redis under {@code plugin:attendance:orgdir:<tenant>:<orgKey>}
 * with the same TTL, so two replicas share the cache and an X9 scope-projection
 * invalidation on one replica removes the entries on all of them. The local L1
 * mirror is a bounded read-through optimisation, never authoritative for a
 * second tenant. Outside CDI (plain unit tests) the class degrades to L1 only.</p>
 */
@ApplicationScoped
public class OrgDirectoryService {

    private static final Logger LOG = Logger.getLogger(OrgDirectoryService.class.getName());

    private static final long CACHE_TTL_SECONDS = 60;
    private static final int MAX_CACHE_ENTRIES = 512;
    private static final int PORT_PAGE_SIZE = 200;
    private static final int MAX_PORT_PAGES = 1000;
    public static final String REDIS_PREFIX = "plugin:attendance:orgdir:";

    public record DepartmentRef(UUID id, String name) {}

    public record EmployeeOrg(UUID departmentId, String departmentName,
                              UUID branchId, String branchName) {}

    @Inject
    Instance<OrganizationDirectoryPort> organizationDirectory;

    @Inject
    Instance<EmployeeDirectoryPort> employeeDirectory;

    @Inject
    TenantContext tenantContext;

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    /** Bounded L1 keyed by (tenant, org_key); guarded by {@code this}. */
    private final LinkedHashMap<OrgCacheKey, CacheEntry> cache =
            new LinkedHashMap<>(32, 0.75f, true);

    private record CacheEntry(Map<UUID, EmployeeOrg> employees, Instant expiresAt) {}

    private record OrgCacheKey(UUID tenantId, String orgKey) {
    }

    /** employee_id → department of the primary (or first) assignment. */
    public Map<UUID, DepartmentRef> departmentByEmployee() {
        Map<UUID, DepartmentRef> result = new LinkedHashMap<>();
        employeeOrg().forEach((employeeId, org) -> {
            if (org.departmentId() != null) {
                result.put(employeeId, new DepartmentRef(org.departmentId(), org.departmentName()));
            }
        });
        return result;
    }

    /** employee_id → primary department and branch, resolved in-process. */
    public Map<UUID, EmployeeOrg> employeeOrg() {
        UUID tenantId = tenantContext == null ? null : tenantContext.tenantId();
        if (tenantId == null) {
            return Map.of();
        }
        OrgCacheKey key = new OrgCacheKey(tenantId, "employeeOrg");
        CacheEntry cached;
        synchronized (cache) {
            cached = cache.get(key);
        }
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return cached.employees();
        }
        Map<UUID, EmployeeOrg> resolved = readRedis(tenantId, key.orgKey());
        if (resolved == null) {
            resolved = load();
            writeRedis(tenantId, key.orgKey(), resolved);
        }
        synchronized (cache) {
            cache.put(key, new CacheEntry(resolved,
                    Instant.now().plus(CACHE_TTL_SECONDS, ChronoUnit.SECONDS)));
            while (cache.size() > MAX_CACHE_ENTRIES) {
                Iterator<OrgCacheKey> iterator = cache.keySet().iterator();
                if (!iterator.hasNext()) {
                    break;
                }
                iterator.next();
                iterator.remove();
            }
        }
        return resolved;
    }

    /** Invalidation hook for scope-projection updates (X9): tenant/org scoped only. */
    public int invalidate(UUID tenantId, String orgKey) {
        if (tenantId == null) {
            return 0;
        }
        int removed;
        synchronized (cache) {
            int before = cache.size();
            if (orgKey == null || orgKey.isBlank()) {
                cache.keySet().removeIf(key -> tenantId.equals(key.tenantId()));
            } else {
                cache.remove(new OrgCacheKey(tenantId, orgKey));
            }
            removed = before - cache.size();
        }
        if (redis != null) {
            String pattern = orgKey == null || orgKey.isBlank()
                    ? REDIS_PREFIX + tenantId + ":*"
                    : REDIS_PREFIX + tenantId + ":" + orgKey;
            try {
                KeyScanCursor<String> cursor = redis.key().scan(new KeyScanArgs().match(pattern).count(200));
                while (cursor.hasNext()) {
                    Set<String> batch = cursor.next();
                    if (!batch.isEmpty()) {
                        redis.key().del(batch.toArray(String[]::new));
                        removed += batch.size();
                    }
                }
            } catch (RuntimeException e) {
                LOG.fine("Redis org-cache invalidation skipped tenant=" + tenantId + ": " + e.getMessage());
            }
        }
        return removed;
    }

    // ---- Redis-backed cache (tenant-qualified keys + TTL) ----------------------------

    private Map<UUID, EmployeeOrg> readRedis(UUID tenantId, String orgKey) {
        if (redis == null) {
            return null;
        }
        try {
            String value = redis.value(String.class).get(redisKey(tenantId, orgKey));
            if (value == null) {
                return null;
            }
            return objectMapper.readValue(value, new TypeReference<Map<UUID, EmployeeOrg>>() {});
        } catch (Exception e) {
            LOG.fine("Redis org-cache read skipped tenant=" + tenantId + ": " + e.getMessage());
            return null;
        }
    }

    private void writeRedis(UUID tenantId, String orgKey, Map<UUID, EmployeeOrg> value) {
        if (redis == null) {
            return;
        }
        try {
            redis.value(String.class).setex(redisKey(tenantId, orgKey), CACHE_TTL_SECONDS,
                    objectMapper.writeValueAsString(value));
        } catch (Exception e) {
            LOG.fine("Redis org-cache write skipped tenant=" + tenantId + ": " + e.getMessage());
        }
    }

    private static String redisKey(UUID tenantId, String orgKey) {
        return REDIS_PREFIX + tenantId + ":" + orgKey;
    }

    // ---- in-process directory load (module ports) -------------------------------

    private Map<UUID, EmployeeOrg> load() {
        if (organizationDirectory == null || organizationDirectory.isUnsatisfied()
                || employeeDirectory == null || employeeDirectory.isUnsatisfied()) {
            return Map.of();
        }
        Map<UUID, String> departmentNames = new LinkedHashMap<>();
        Map<UUID, String> branchNames = new LinkedHashMap<>();
        try {
            for (OrganizationDirectoryPort.DepartmentView d : pageThroughAll(
                    (page, size) -> organizationDirectory.get().listDepartments(null, page, size))) {
                if (d.id() != null) {
                    departmentNames.put(d.id(), d.name() == null ? d.id().toString() : d.name());
                }
            }
            for (OrganizationDirectoryPort.BranchView b : pageThroughAll(
                    (page, size) -> organizationDirectory.get().listBranches(null, page, size))) {
                if (b.id() != null) {
                    branchNames.put(b.id(), b.name() == null ? b.id().toString() : b.name());
                }
            }
        } catch (RuntimeException e) {
            return Map.of();
        }
        if (departmentNames.isEmpty() && branchNames.isEmpty()) {
            return Map.of();
        }

        Map<UUID, UUID[]> assignmentByEmployee = new LinkedHashMap<>();
        Map<UUID, Boolean> primarySeen = new LinkedHashMap<>();
        try {
            for (EmployeeDirectoryPort.EmployeeAssignmentView row : pageThroughAll(
                    (page, size) -> employeeDirectory.get().listAssignments(null, page, size))) {
                UUID employeeId = row.employeeId();
                if (employeeId == null) {
                    continue;
                }
                UUID departmentId = row.departmentId();
                UUID branchId = row.branchId();
                boolean primary = Boolean.TRUE.equals(row.isPrimary());
                boolean alreadyPrimary = Boolean.TRUE.equals(primarySeen.get(employeeId));
                if (!assignmentByEmployee.containsKey(employeeId) || (primary && !alreadyPrimary)) {
                    assignmentByEmployee.put(employeeId, new UUID[]{departmentId, branchId});
                    primarySeen.put(employeeId, primary);
                }
            }
        } catch (RuntimeException e) {
            return Map.of();
        }

        Map<UUID, EmployeeOrg> result = new LinkedHashMap<>();
        assignmentByEmployee.forEach((employeeId, ids) ->
                result.put(employeeId, new EmployeeOrg(
                        ids[0], ids[0] != null ? departmentNames.get(ids[0]) : null,
                        ids[1], ids[1] != null ? branchNames.get(ids[1]) : null)));
        return result;
    }

    private static <T> List<T> pageThroughAll(BiFunction<Integer, Integer, PageResult<T>> fetch) {
        List<T> all = new ArrayList<>();
        for (int page = 0; page < MAX_PORT_PAGES; page++) {
            PageResult<T> result = fetch.apply(page, PORT_PAGE_SIZE);
            List<T> items = result.items();
            all.addAll(items);
            if (items.size() < PORT_PAGE_SIZE || !result.hasNext()) {
                break;
            }
        }
        return all;
    }
}
