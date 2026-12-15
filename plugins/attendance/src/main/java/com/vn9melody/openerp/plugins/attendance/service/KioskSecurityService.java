package com.vn9melody.openerp.plugins.attendance.service;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.attendance.api.AttendanceErrorCode;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Security service for Attendance Kiosk authentication, PIN hashing, brute force lockout,
 * and 5-minute session tokens (ADR-S09-005 §2.1).
 *
 * <p><strong>Scale-out (ADR-S21-004 §8.2.1 / V-S21-89 / TASK-642):</strong> every piece of
 * mutable state is keyed by {@code (tenant, device|user)} or {@code (tenant,
 * token)}, is TTL-bounded and evicted when full. When a {@link RedisDataSource}
 * is available (normal CDI deployment) failed attempts, lockouts and sessions are
 * stored in Redis under {@code kiosk:auth:<tenant>:<kind>:<device|token>} with a
 * TTL, so two replicas share the same security state and a lockout raised on one
 * replica is visible to the other. Outside CDI (plain unit tests) the class
 * degrades to the bounded process-local maps, which remain strictly tenant
 * qualified; these are NOT shared across replicas and are only a test fallback.</p>
 */
@ApplicationScoped
public class KioskSecurityService {

    private static final Logger LOG = Logger.getLogger(KioskSecurityService.class.getName());

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);
    public static final Duration SESSION_TTL = Duration.ofMinutes(5);
    public static final String REDIS_PREFIX = "kiosk:auth:";

    /** Non-null placeholder keeps tenant-scoped kiosk sessions addressable when a
     * request has no tenant (device-only bootstrap); never used as a data tenant. */
    private static final UUID NULL_TENANT_PLACEHOLDER = new UUID(0L, 0L);

    private static final int MAX_TRACKED_ENTRIES = 4096;

    private final SecureRandom secureRandom = new SecureRandom();

    /** Injected by Quarkus when quarkus-redis-client is configured; null under plain unit tests. */
    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    /** (tenant, device) -> failed attempts, TTL bounded — local fallback only. */
    private final LinkedHashMap<ScopedKey, TimedValue> failedAttempts =
            new LinkedHashMap<>(64, 0.75f, true);
    /** (tenant, device) -> lockout expiry — local fallback only. */
    private final LinkedHashMap<ScopedKey, Instant> lockouts =
            new LinkedHashMap<>(64, 0.75f, true);
    /** (tenant, token) -> session — local fallback only. */
    private final LinkedHashMap<ScopedKey, KioskSession> activeSessions =
            new LinkedHashMap<>(64, 0.75f, true);

    public record KioskSession(
            String sessionToken,
            UUID deviceId,
            UUID tenantId,
            String employeeCode,
            UUID employeeId,
            String employeeName,
            Instant expiresAt
    ) {
        @JsonIgnore  // derived flag must not be serialized into the Redis JSON document
        public boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    /** Checks if the device is currently locked due to too many failed PIN attempts. */
    public boolean isDeviceLocked(UUID deviceId, Instant persistentLockedUntil) {
        return isDeviceLocked(null, deviceId, persistentLockedUntil);
    }

    private boolean isDeviceLocked(UUID tenantId, UUID deviceId, Instant persistentLockedUntil) {
        Instant now = Instant.now();
        Instant inMemLock;
        if (redis == null) {
            synchronized (lockouts) {
                expireLockouts(now);
                inMemLock = lockouts.get(new ScopedKey(tenantId, deviceId));
            }
        } else {
            inMemLock = readLockoutRedis(tenantId, deviceId);
        }
        if (inMemLock != null && inMemLock.isAfter(now)) {
            return true;
        }
        return persistentLockedUntil != null && persistentLockedUntil.isAfter(now);
    }

    /** Authenticates an employee PIN on a kiosk device. */
    public KioskSession authenticate(UUID deviceId, UUID tenantId, String employeeCode,
                                     String pin, String expectedPinHash, Instant persistentLockedUntil,
                                     UUID employeeId, String employeeName) {
        if (isDeviceLocked(tenantId, deviceId, persistentLockedUntil)) {
            throw new ApiException(423, AttendanceErrorCode.KIOSK_DEVICE_LOCKED,
                    "Kiosk device is temporarily locked due to too many failed attempts",
                    Map.of("device_id", deviceId.toString()));
        }

        if (pin == null || expectedPinHash == null || !verifyPin(pin, expectedPinHash)) {
            ScopedKey key = new ScopedKey(tenantId, deviceId);
            int currentFails;
            if (redis == null) {
                synchronized (failedAttempts) {
                    expireFailedAttempts();
                    TimedValue tracked = failedAttempts.get(key);
                    currentFails = tracked == null ? 1 : tracked.value() + 1;
                    putBounded(failedAttempts, key,
                            new TimedValue(currentFails, Instant.now().plus(LOCKOUT_DURATION)));
                }
            } else {
                currentFails = incrementFailedRedis(tenantId, deviceId);
            }
            if (currentFails >= MAX_FAILED_ATTEMPTS) {
                Instant lockUntil = Instant.now().plus(LOCKOUT_DURATION);
                writeLockout(tenantId, deviceId, lockUntil);
                throw new ApiException(423, AttendanceErrorCode.KIOSK_DEVICE_LOCKED,
                        "Too many failed PIN attempts. Kiosk device locked for 15 minutes",
                        Map.of("device_id", deviceId.toString(), "locked_until", lockUntil.toString()));
            }
            throw new ApiException(401, AttendanceErrorCode.KIOSK_AUTH_FAILED,
                    "Invalid employee code or PIN",
                    Map.of("employee_code", employeeCode, "remaining_attempts", MAX_FAILED_ATTEMPTS - currentFails));
        }

        // Authentication succeeded: reset failure counter and lockout for this tenant only.
        resetFailures(tenantId, deviceId);

        UUID sessionTenant = tenantId == null ? NULL_TENANT_PLACEHOLDER : tenantId;
        String sessionToken = generateSecureToken(sessionTenant);
        Instant expiresAt = Instant.now().plus(SESSION_TTL);
        KioskSession session = new KioskSession(
                sessionToken, deviceId, tenantId, employeeCode, employeeId, employeeName, expiresAt);
        writeSession(sessionTenant, sessionToken, session);
        return session;
    }

    /** Validates a kiosk session token; the tenant is carried inside the token. */
    public KioskSession validateSession(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            throw new ApiException(401, AttendanceErrorCode.KIOSK_SESSION_EXPIRED,
                    "Kiosk session token is missing or expired", Map.of());
        }
        UUID tenantId = tenantFromToken(sessionToken);
        if (tenantId == null) {
            throw new ApiException(401, AttendanceErrorCode.KIOSK_SESSION_EXPIRED,
                    "Kiosk session has expired. Please authenticate again", Map.of());
        }
        KioskSession session;
        if (redis == null) {
            ScopedKey key = new ScopedKey(tenantId, sessionToken);
            synchronized (activeSessions) {
                session = activeSessions.get(key);
                if (session != null && session.isExpired()) {
                    activeSessions.remove(key);
                    session = null;
                }
            }
        } else {
            session = readSessionRedis(tenantId, sessionToken);
        }
        if (session == null) {
            throw new ApiException(401, AttendanceErrorCode.KIOSK_SESSION_EXPIRED,
                    "Kiosk session has expired. Please authenticate again", Map.of());
        }
        return session;
    }

    /** Consumes or invalidates the kiosk session after punch. */
    public void invalidateSession(String sessionToken) {
        UUID tenantId = tenantFromToken(sessionToken);
        if (tenantId == null) {
            return;
        }
        if (redis == null) {
            synchronized (activeSessions) {
                activeSessions.remove(new ScopedKey(tenantId, sessionToken));
            }
        } else {
            try {
                redis.key().del(sessionKey(tenantId, sessionToken));
            } catch (RuntimeException e) {
                LOG.fine("Redis session delete skipped: " + e.getMessage());
            }
        }
    }

    /** Tenant lifecycle hook: drops every mutable entry owned by one tenant. */
    public int invalidateTenant(UUID tenantId) {
        if (tenantId == null) {
            return 0;
        }
        int removed = 0;
        synchronized (failedAttempts) {
            removed += removeTenant(failedAttempts.keySet().iterator(), tenantId);
        }
        synchronized (lockouts) {
            removed += removeTenant(lockouts.keySet().iterator(), tenantId);
        }
        synchronized (activeSessions) {
            removed += removeTenant(activeSessions.keySet().iterator(), tenantId);
        }
        if (redis != null) {
            String pattern = REDIS_PREFIX + tenantSegment(tenantId) + ":*";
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
                LOG.fine("Redis tenant invalidation skipped tenant=" + tenantId + ": " + e.getMessage());
            }
        }
        return removed;
    }

    // ---- Redis-backed state helpers (tenant-qualified keys + TTL) --------------------

    private void resetFailures(UUID tenantId, UUID deviceId) {
        ScopedKey key = new ScopedKey(tenantId, deviceId);
        synchronized (failedAttempts) {
            failedAttempts.remove(key);
        }
        synchronized (lockouts) {
            lockouts.remove(key);
        }
        if (redis != null) {
            try {
                redis.key().del(failsKey(tenantId, deviceId), lockKey(tenantId, deviceId));
            } catch (RuntimeException e) {
                LOG.fine("Redis failure-counter reset skipped: " + e.getMessage());
            }
        }
    }

    private void writeLockout(UUID tenantId, UUID deviceId, Instant lockUntil) {
        ScopedKey key = new ScopedKey(tenantId, deviceId);
        synchronized (lockouts) {
            putBounded(lockouts, key, lockUntil);
        }
        if (redis != null) {
            try {
                long ttl = Math.max(1, Duration.between(Instant.now(), lockUntil).getSeconds());
                redis.value(String.class).setex(lockKey(tenantId, deviceId), ttl, lockUntil.toString());
            } catch (RuntimeException e) {
                LOG.fine("Redis lockout write skipped: " + e.getMessage());
            }
        }
    }

    private Instant readLockoutRedis(UUID tenantId, UUID deviceId) {
        try {
            String value = redis.value(String.class).get(lockKey(tenantId, deviceId));
            return value == null ? null : Instant.parse(value);
        } catch (RuntimeException e) {
            LOG.fine("Redis lockout read skipped: " + e.getMessage());
            return null;
        }
    }

    private int incrementFailedRedis(UUID tenantId, UUID deviceId) {
        String key = failsKey(tenantId, deviceId);
        try {
            Long attempts = redis.value(String.class).incr(key);
            int value = attempts == null ? 1 : attempts.intValue();
            if (value == 1) {
                redis.key().expire(key, LOCKOUT_DURATION.getSeconds());
            }
            return value;
        } catch (RuntimeException e) {
            LOG.fine("Redis failure-counter increment skipped: " + e.getMessage());
            return 1;
        }
    }

    private void writeSession(UUID tenant, String sessionToken, KioskSession session) {
        synchronized (activeSessions) {
            putBounded(activeSessions, new ScopedKey(tenant, sessionToken), session);
        }
        if (redis != null) {
            try {
                long ttl = Math.max(1, Duration.between(Instant.now(), session.expiresAt()).getSeconds());
                redis.value(String.class).setex(sessionKey(tenant, sessionToken), ttl,
                        objectMapper.writeValueAsString(session));
            } catch (Exception e) {
                LOG.fine("Redis session write skipped: " + e.getMessage());
            }
        }
    }

    private KioskSession readSessionRedis(UUID tenant, String sessionToken) {
        try {
            String value = redis.value(String.class).get(sessionKey(tenant, sessionToken));
            if (value == null) {
                return null;
            }
            KioskSession session = objectMapper.readValue(value, KioskSession.class);
            if (session != null && session.isExpired()) {
                redis.key().del(sessionKey(tenant, sessionToken));
                return null;
            }
            return session;
        } catch (RuntimeException | java.io.IOException e) {
            LOG.fine("Redis session read skipped: " + e.getMessage());
            return null;
        }
    }

    private static String tenantSegment(UUID tenantId) {
        return tenantId == null ? "__null__" : tenantId.toString();
    }

    private static String failsKey(UUID tenantId, UUID deviceId) {
        return REDIS_PREFIX + tenantSegment(tenantId) + ":fails:"
                + (deviceId == null ? "__null__" : deviceId.toString());
    }

    private static String lockKey(UUID tenantId, UUID deviceId) {
        return REDIS_PREFIX + tenantSegment(tenantId) + ":lock:"
                + (deviceId == null ? "__null__" : deviceId.toString());
    }

    private static String sessionKey(UUID tenantId, String sessionToken) {
        return REDIS_PREFIX + tenantSegment(tenantId) + ":session:" + sessionToken;
    }

    // ---- PIN hashing (unchanged) -----------------------------------------------------

    /** Hashes a 4-8 digit numeric or alphanumeric PIN using SHA-256 with salt. */
    public String hashPin(String pin) {
        if (pin == null || pin.isBlank()) {
            throw new IllegalArgumentException("PIN cannot be empty");
        }
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String hashHex = sha256(saltHex + ":" + pin.trim());
        return saltHex + "$" + hashHex;
    }

    /** Verifies a plain PIN against a stored salted hash. */
    public boolean verifyPin(String pin, String storedHash) {
        if (pin == null || storedHash == null || !storedHash.contains("$")) {
            return false;
        }
        String[] parts = storedHash.split("\\$");
        if (parts.length != 2) {
            return false;
        }
        String saltHex = parts[0];
        String expectedHash = parts[1];
        String actualHash = sha256(saltHex + ":" + pin.trim());
        return MessageDigest.isEqual(
                actualHash.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    /** Cryptographically strong session token carrying its tenant prefix. */
    private String generateSecureToken(UUID tenantId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return tenantId.toString() + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static UUID tenantFromToken(String token) {
        if (token == null) {
            return null;
        }
        int dot = token.indexOf('.');
        if (dot <= 0) {
            return null;
        }
        try {
            return UUID.fromString(token.substring(0, dot));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int removeTenant(Iterator<ScopedKey> keys, UUID tenantId) {
        int removed = 0;
        while (keys.hasNext()) {
            if (tenantId.equals(keys.next().tenantId())) {
                keys.remove();
                removed++;
            }
        }
        return removed;
    }

    private void expireLockouts(Instant now) {
        lockouts.values().removeIf(expiry -> !expiry.isAfter(now));
    }

    private void expireFailedAttempts() {
        Instant now = Instant.now();
        failedAttempts.values().removeIf(entry -> !entry.expiresAt().isAfter(now));
    }

    private static <V> void putBounded(LinkedHashMap<ScopedKey, V> map, ScopedKey key, V value) {
        map.put(key, value);
        while (map.size() > MAX_TRACKED_ENTRIES) {
            Iterator<ScopedKey> iterator = map.keySet().iterator();
            if (!iterator.hasNext()) {
                break;
            }
            iterator.next();
            iterator.remove();
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm missing", e);
        }
    }

    private record ScopedKey(UUID tenantId, String key) {
        ScopedKey(UUID tenantId, UUID deviceId) {
            this(tenantId, deviceId == null ? "__null__" : deviceId.toString());
        }
    }

    private record TimedValue(int value, Instant expiresAt) {
    }
}
