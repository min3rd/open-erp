package com.vn9melody.openerp.plugins.attendance.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.attendance.api.AttendanceErrorCode;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import io.quarkus.redis.runtime.datasource.BlockingRedisDataSourceImpl;
import io.vertx.mutiny.core.Vertx;
import io.vertx.mutiny.redis.client.Redis;
import io.vertx.mutiny.redis.client.RedisAPI;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TASK-642 / ADR-S21-004 §8.2.1 (V-S21-89): prove that kiosk lockout/session
 * state and the org directory cache are SHARED between two service instances
 * (the simulation of two replicas) through a real Redis, are TTL bounded and
 * remain tenant qualified. This is a plain JUnit test on the real Redis
 * container (no Quarkus boot, no mocks, no H2), matching the existing attendance
 * test style. Redis DB 9 is used to avoid colliding with the scale harness (DB 2).
 */
class ScaleRedisSharedStateTest {

    private static Vertx vertx;
    private static Redis redisClient;
    private static RedisDataSource redis;
    private static ObjectMapper mapper;

    @BeforeAll
    static void startRedis() {
        vertx = Vertx.vertx();
        // Local dev container default is already in docker-compose.yml; override
        // through the environment in any non-local run. Never logged.
        String password = System.getenv().getOrDefault(
                "OPENERP_REDIS_PASSWORD", "openerp_redis_password");
        redisClient = Redis.createClient(vertx,
                "redis://:" + password + "@localhost:6379/9");
        RedisAPI api = RedisAPI.api(redisClient);
        redis = new BlockingRedisDataSourceImpl(vertx, redisClient, api, Duration.ofSeconds(10));
        mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @AfterAll
    static void stopRedis() {
        if (redisClient != null) {
            redisClient.close();
        }
        if (vertx != null) {
            vertx.close().await().atMost(Duration.ofSeconds(10));
        }
    }

    @BeforeEach
    void cleanKeys() {
        for (String prefix : new String[]{
                KioskSecurityService.REDIS_PREFIX, OrgDirectoryService.REDIS_PREFIX}) {
            KeyScanCursor<String> cursor = redis.key().scan(new KeyScanArgs().match(prefix + "*").count(500));
            while (cursor.hasNext()) {
                Set<String> batch = cursor.next();
                if (!batch.isEmpty()) {
                    redis.key().del(batch.toArray(String[]::new));
                }
            }
        }
    }

    @Test
    @DisplayName("Two replicas share the kiosk lockout state via Redis")
    void kioskLockoutSharedAcrossInstances() throws Exception {
        KioskSecurityService replicaA = kiosk();
        KioskSecurityService replicaB = kiosk();
        UUID tenant = UUID.randomUUID();
        UUID device = UUID.randomUUID();
        String hash = replicaA.hashPin("123456");

        for (int i = 0; i < 4; i++) {
            assertThrows(ApiException.class, () -> replicaA.authenticate(
                    device, tenant, "EMP", "wrong", hash, null, UUID.randomUUID(), "emp"));
        }
        // 5th failed attempt on A raises the lockout inside Redis.
        ApiException locked = assertThrows(ApiException.class, () -> replicaA.authenticate(
                device, tenant, "EMP", "wrong", hash, null, UUID.randomUUID(), "emp"));
        assertEquals(AttendanceErrorCode.KIOSK_DEVICE_LOCKED, locked.getErrorCode());

        // B has never seen this device but must observe the SAME lockout.
        ApiException seenOnB = assertThrows(ApiException.class, () -> replicaB.authenticate(
                device, tenant, "EMP", "123456", hash, null, UUID.randomUUID(), "emp"));
        assertEquals(AttendanceErrorCode.KIOSK_DEVICE_LOCKED, seenOnB.getErrorCode());
        assertNotNull(redis.value(String.class).get(
                "kiosk:auth:" + tenant + ":lock:" + device));
    }

    @Test
    @DisplayName("Two replicas share a kiosk session; invalidate on B is visible on A")
    void kioskSessionSharedAcrossInstances() throws Exception {
        KioskSecurityService replicaA = kiosk();
        KioskSecurityService replicaB = kiosk();
        UUID tenant = UUID.randomUUID();
        UUID device = UUID.randomUUID();
        String hash = replicaA.hashPin("123456");

        KioskSecurityService.KioskSession session = replicaA.authenticate(
                device, tenant, "EMP", "123456", hash, null, UUID.randomUUID(), "emp");
        assertEquals(session.sessionToken(),
                replicaB.validateSession(session.sessionToken()).sessionToken());

        replicaB.invalidateSession(session.sessionToken());
        ApiException expired = assertThrows(ApiException.class,
                () -> replicaA.validateSession(session.sessionToken()));
        assertEquals(AttendanceErrorCode.KIOSK_SESSION_EXPIRED, expired.getErrorCode());
    }

    @Test
    @DisplayName("Same device in two tenants has independent failure counters")
    void failedAttemptsAreTenantQualified() throws Exception {
        KioskSecurityService replicaA = kiosk();
        KioskSecurityService replicaB = kiosk();
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID device = UUID.randomUUID();
        String hash = replicaA.hashPin("123456");

        // Tenant A reaches lockout on replica A (5 failures, same device id).
        for (int i = 0; i < 5; i++) {
            assertThrows(ApiException.class, () -> replicaA.authenticate(
                    device, tenantA, "EMP", "wrong", hash, null, UUID.randomUUID(), "emp"));
        }
        // Tenant B with the SAME device starts fresh on the other replica: only
        // one failure, so a correct PIN must still succeed there.
        assertThrows(ApiException.class, () -> replicaB.authenticate(
                device, tenantB, "EMP", "wrong", hash, null, UUID.randomUUID(), "emp"));
        KioskSecurityService.KioskSession bSession = replicaB.authenticate(
                device, tenantB, "EMP", "123456", hash, null, UUID.randomUUID(), "emp");
        assertNotNull(bSession.sessionToken());
        // A's lockout is visible from B, and B's success did not clear A's counter.
        ApiException aLockedOnB = assertThrows(ApiException.class, () -> replicaB.authenticate(
                device, tenantA, "EMP", "123456", hash, null, UUID.randomUUID(), "emp"));
        assertEquals(AttendanceErrorCode.KIOSK_DEVICE_LOCKED, aLockedOnB.getErrorCode());
        assertNotEquals(
                redis.value(String.class).get("kiosk:auth:" + tenantA + ":fails:" + device),
                redis.value(String.class).get("kiosk:auth:" + tenantB + ":fails:" + device));
    }

    @Test
    @DisplayName("Org directory cache is shared across instances and invalidated per tenant")
    void orgCacheSharedAndInvalidatedAcrossInstances() throws Exception {
        OrgDirectoryService replicaA = orgDirectory();
        OrgDirectoryService replicaB = orgDirectory();
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID employee = UUID.randomUUID();
        UUID deptA = UUID.randomUUID();
        UUID deptB = UUID.randomUUID();

        Map<UUID, OrgDirectoryService.EmployeeOrg> valueA = Map.of(employee,
                new OrgDirectoryService.EmployeeOrg(deptA, "A-dept", null, null));
        Map<UUID, OrgDirectoryService.EmployeeOrg> valueB = Map.of(employee,
                new OrgDirectoryService.EmployeeOrg(deptB, "B-dept", null, null));
        writeOrgCache(replicaA, tenantA, "employeeOrg", valueA);
        writeOrgCache(replicaA, tenantB, "employeeOrg", valueB);

        assertEquals(deptA, readOrgCache(replicaB, tenantA, "employeeOrg").get(employee).departmentId());
        assertEquals(deptB, readOrgCache(replicaB, tenantB, "employeeOrg").get(employee).departmentId());

        // Invalidate tenant A from replica B; tenant B must stay intact.
        replicaB.invalidate(tenantA, "employeeOrg");
        assertNull(readOrgCache(replicaA, tenantA, "employeeOrg"));
        assertEquals(deptB, readOrgCache(replicaA, tenantB, "employeeOrg").get(employee).departmentId());

        long ttl = redis.key().ttl("plugin:attendance:orgdir:" + tenantB + ":employeeOrg");
        assertTrue(ttl > 0 && ttl <= 60, "org cache must be TTL bounded, ttl=" + ttl);
    }

    private static KioskSecurityService kiosk() throws Exception {
        KioskSecurityService service = new KioskSecurityService();
        set(service, "redis", redis);
        set(service, "objectMapper", mapper);
        return service;
    }

    private static OrgDirectoryService orgDirectory() throws Exception {
        OrgDirectoryService service = new OrgDirectoryService();
        set(service, "redis", redis);
        set(service, "objectMapper", mapper);
        return service;
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, OrgDirectoryService.EmployeeOrg> readOrgCache(
            OrgDirectoryService service, UUID tenant, String key) throws Exception {
        Method read = OrgDirectoryService.class.getDeclaredMethod("readRedis", UUID.class, String.class);
        read.setAccessible(true);
        return (Map<UUID, OrgDirectoryService.EmployeeOrg>) read.invoke(service, tenant, key);
    }

    private static void writeOrgCache(OrgDirectoryService service, UUID tenant, String key,
                                      Map<UUID, OrgDirectoryService.EmployeeOrg> value) throws Exception {
        Method write = OrgDirectoryService.class.getDeclaredMethod(
                "writeRedis", UUID.class, String.class, Map.class);
        write.setAccessible(true);
        write.invoke(service, tenant, key, value);
    }

    private static void set(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
