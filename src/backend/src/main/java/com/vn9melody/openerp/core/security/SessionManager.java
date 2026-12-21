package com.vn9melody.openerp.core.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.set.SetCommands;
import io.quarkus.redis.datasource.transactions.OptimisticLockingTransactionResult;
import io.quarkus.redis.datasource.transactions.TransactionalRedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.BiFunction;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Redis-backed session store. Rework 5 / ADR-S13-009 adds:
 * absolute session deadline (7d default), sliding idle TTL (8h default),
 * refresh-token rotation with a previous-jti grace window (15s default)
 * and reuse detection (revokes the session).
 */
@ApplicationScoped
public class SessionManager {
    private static final Logger LOG = Logger.getLogger(SessionManager.class);
    private static final int MAX_ROTATE_ATTEMPTS = 5;

    public static class SessionInfo {
        private String sessionId;
        private UUID userId;
        private String device;
        private String ipAddress;
        private Instant lastActiveAt;
        private Instant createdAt;
        // ADR-S13-009 D3 — additive rotation/absolute state (legacy JSON falls back).
        private Instant absoluteExpiresAt;
        private String currentRefreshJti;
        private String currentRefreshToken;
        private String previousRefreshJti;
        private Instant rotatedAt;
        private int generation;

        public SessionInfo() {}

        public SessionInfo(String sessionId, UUID userId, String device, String ipAddress) {
            Instant now = Instant.now();
            this.sessionId = sessionId;
            this.userId = userId;
            this.device = device;
            this.ipAddress = ipAddress;
            this.lastActiveAt = now;
            this.createdAt = now;
            this.generation = 1;
        }

        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public UUID getUserId() { return userId; }
        public void setUserId(UUID userId) { this.userId = userId; }
        public String getDevice() { return device; }
        public void setDevice(String device) { this.device = device; }
        public String getIpAddress() { return ipAddress; }
        public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
        public Instant getLastActiveAt() { return lastActiveAt; }
        public void setLastActiveAt(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getAbsoluteExpiresAt() { return absoluteExpiresAt; }
        public void setAbsoluteExpiresAt(Instant absoluteExpiresAt) { this.absoluteExpiresAt = absoluteExpiresAt; }
        public String getCurrentRefreshJti() { return currentRefreshJti; }
        public void setCurrentRefreshJti(String currentRefreshJti) { this.currentRefreshJti = currentRefreshJti; }
        public String getCurrentRefreshToken() { return currentRefreshToken; }
        public void setCurrentRefreshToken(String currentRefreshToken) { this.currentRefreshToken = currentRefreshToken; }
        public String getPreviousRefreshJti() { return previousRefreshJti; }
        public void setPreviousRefreshJti(String previousRefreshJti) { this.previousRefreshJti = previousRefreshJti; }
        public Instant getRotatedAt() { return rotatedAt; }
        public void setRotatedAt(Instant rotatedAt) { this.rotatedAt = rotatedAt; }
        public int getGeneration() { return generation; }
        public void setGeneration(int generation) { this.generation = generation; }
    }

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.auth.refresh-idle-ttl-seconds", defaultValue = "28800")
    long idleTtlSeconds;

    @ConfigProperty(name = "openerp.auth.refresh-absolute-ttl-seconds", defaultValue = "604800")
    long absoluteTtlSeconds;

    @ConfigProperty(name = "openerp.auth.refresh-rotation-grace-seconds", defaultValue = "15")
    long rotationGraceSeconds;

    // ---------------------------------------------------------------------
    // Create / read / revoke
    // ---------------------------------------------------------------------

    public String createSession(UUID userId, String device, String ipAddress) {
        String sessionId = UUID.randomUUID().toString();
        SessionInfo session = new SessionInfo(sessionId, userId, device, ipAddress);
        Instant now = Instant.now();
        session.setCreatedAt(now);
        session.setLastActiveAt(now);
        session.setAbsoluteExpiresAt(now.plusSeconds(Math.max(1L, absoluteTtlSeconds)));
        session.setGeneration(0);
        persistSession(session, now);
        return sessionId;
    }

    /** Rework 5 login/select-tenant path: pre-generated sessionId + current refresh token. */
    public String createSession(String sessionId, UUID userId, String device, String ipAddress,
                                String refreshJti, String refreshToken) {
        SessionInfo session = new SessionInfo(sessionId, userId, device, ipAddress);
        Instant now = Instant.now();
        session.setCreatedAt(now);
        session.setLastActiveAt(now);
        session.setAbsoluteExpiresAt(now.plusSeconds(Math.max(1L, absoluteTtlSeconds)));
        session.setCurrentRefreshJti(refreshJti);
        session.setCurrentRefreshToken(refreshToken);
        session.setGeneration(refreshJti != null ? 1 : 0);
        persistSession(session, now);
        return sessionId;
    }

    public List<SessionInfo> getUserSessions(UUID userId) {
        Set<String> sessionIds = setCommands().smembers(userSessionsKey(userId));
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Collections.emptyList();
        }
        Instant now = Instant.now();
        List<SessionInfo> sessions = new ArrayList<>(sessionIds.size());
        for (String sessionId : sessionIds) {
            String json = valueCommands().get(sessionKey(sessionId));
            if (json == null) {
                setCommands().srem(userSessionsKey(userId), sessionId);
                continue;
            }
            SessionInfo session = deserialize(json);
            if (session == null) {
                continue;
            }
            if (!now.isBefore(absoluteExpiresAt(session))) {
                keyCommands().del(sessionKey(sessionId));
                setCommands().srem(userSessionsKey(userId), sessionId);
                continue;
            }
            sessions.add(session);
        }
        return sessions;
    }

    public boolean revokeSession(UUID userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return false;
        }
        String json = valueCommands().get(sessionKey(sessionId));
        if (json == null) {
            setCommands().srem(userSessionsKey(userId), sessionId);
            return false;
        }
        SessionInfo session = deserialize(json);
        if (session == null || !userId.equals(session.getUserId())) {
            return false;
        }
        keyCommands().del(sessionKey(sessionId));
        setCommands().srem(userSessionsKey(userId), sessionId);
        return true;
    }

    /**
     * Transitional cleanup for expired refresh JWTs: only removes a session when
     * the server-side absolute deadline has already passed; never trusts the
     * unverified token for anything else.
     */
    public void revokeIfAbsoluteExpired(UUID userId, String sessionId, Instant now) {
        if (userId == null || sessionId == null) {
            return;
        }
        String json = valueCommands().get(sessionKey(sessionId));
        if (json == null) {
            return;
        }
        SessionInfo session = deserialize(json);
        if (session == null || !userId.equals(session.getUserId())) {
            return;
        }
        if (!now.isBefore(absoluteExpiresAt(session))) {
            keyCommands().del(sessionKey(sessionId));
            setCommands().srem(userSessionsKey(userId), sessionId);
        }
    }

    public void revokeOtherSessions(UUID userId, String currentSessionId) {
        Set<String> sessionIds = setCommands().smembers(userSessionsKey(userId));
        if (sessionIds == null) {
            return;
        }
        for (String sessionId : new HashSet<>(sessionIds)) {
            if (!sessionId.equals(currentSessionId)) {
                revokeSession(userId, sessionId);
            }
        }
    }

    public void revokeAllSessions(UUID userId) {
        if (userId == null) {
            return;
        }
        Set<String> sessionIds = setCommands().smembers(userSessionsKey(userId));
        if (sessionIds != null) {
            for (String sessionId : sessionIds) {
                keyCommands().del(sessionKey(sessionId));
            }
        }
        keyCommands().del(userSessionsKey(userId));
    }

    public boolean isSessionActive(UUID userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return false;
        }
        String json = valueCommands().get(sessionKey(sessionId));
        if (json == null) {
            return false;
        }
        SessionInfo session = deserialize(json);
        if (session == null || !userId.equals(session.getUserId())) {
            return false;
        }
        return Instant.now().isBefore(absoluteExpiresAt(session));
    }

    // ---------------------------------------------------------------------
    // ADR-S13-009 D4 — atomic refresh rotation / grace replay / reuse detection
    // ---------------------------------------------------------------------

    public record IssuedRefresh(String jti, String token) {}

    public enum RotationOutcome {
        ROTATED, REPLAY_CURRENT, LEGACY_INITIALIZED, REUSE_REVOKED, EXPIRED, NOT_FOUND
    }

    public record RotateResult(RotationOutcome outcome, SessionInfo session, String refreshToken) {}

    private record RotationPlan(RotationOutcome outcome, String sessionJson, long sessionTtlSeconds,
                                long userSetTtlSeconds, boolean deleteSession, String refreshToken,
                                SessionInfo session) {
        RotateResult result() {
            return new RotateResult(outcome, session, refreshToken);
        }
    }

    /**
     * Compare-and-rotate the current refresh jti using a Redis optimistic-locking
     * transaction (WATCH session key + MULTI/EXEC) with bounded retries.
     */
    public RotateResult rotateRefreshToken(UUID userId, String sessionId, String presentedJti,
                                           String presentedToken,
                                           BiFunction<Instant, Integer, IssuedRefresh> tokenFactory) {
        if (userId == null || sessionId == null || presentedJti == null || presentedJti.isBlank()) {
            return new RotateResult(RotationOutcome.NOT_FOUND, null, null);
        }
        String sessionKey = sessionKey(sessionId);
        for (int attempt = 0; attempt < MAX_ROTATE_ATTEMPTS; attempt++) {
            OptimisticLockingTransactionResult<RotationPlan> txResult = redis.withTransaction(
                ds -> buildRotationPlan(ds, userId, sessionId, presentedJti, presentedToken,
                    tokenFactory),
                (plan, tx) -> applyRotationPlan(tx, userId, sessionId, plan),
                sessionKey);
            if (!txResult.discarded()) {
                RotationPlan plan = txResult.getPreTransactionResult();
                if (plan.result().outcome() == RotationOutcome.REUSE_REVOKED) {
                    LOG.warn("Refresh token reuse detected; session revoked");
                }
                return plan.result();
            }
        }
        throw new IllegalStateException("Concurrent session update prevented refresh rotation");
    }

    private RotationPlan buildRotationPlan(RedisDataSource ds, UUID userId, String sessionId,
                                           String presentedJti, String presentedToken,
                                           BiFunction<Instant, Integer, IssuedRefresh> tokenFactory) {
        String json = ds.value(String.class).get(sessionKey(sessionId));
        if (json == null) {
            return new RotationPlan(RotationOutcome.NOT_FOUND, null, 0, 0, false, null, null);
        }
        SessionInfo session = deserialize(json);
        if (session == null || !userId.equals(session.getUserId())) {
            return new RotationPlan(RotationOutcome.NOT_FOUND, null, 0, 0, false, null, null);
        }
        Instant now = Instant.now();
        Instant absolute = absoluteExpiresAt(session);
        if (session.getAbsoluteExpiresAt() == null) {
            session.setAbsoluteExpiresAt(absolute);
        }
        if (!now.isBefore(absolute)) {
            return new RotationPlan(RotationOutcome.EXPIRED, null, 0, 0, true, null, null);
        }
        String currentJti = session.getCurrentRefreshJti();
        if (currentJti == null || currentJti.isBlank()) {
            // ADR §6 — legacy session without rotation state: adopt the presented
            // refresh token as current and rotate on the next refresh.
            session.setCurrentRefreshJti(presentedJti);
            session.setCurrentRefreshToken(presentedToken != null ? presentedToken : null);
            session.setPreviousRefreshJti(null);
            session.setRotatedAt(null);
            if (session.getGeneration() <= 0) {
                session.setGeneration(1);
            }
            session.setLastActiveAt(now);
            return mutatedPlan(RotationOutcome.LEGACY_INITIALIZED, session,
                session.getCurrentRefreshToken(), now);
        }
        if (presentedJti.equals(currentJti)) {
            int nextGeneration = Math.max(1, session.getGeneration()) + 1;
            IssuedRefresh issued = tokenFactory.apply(absolute, nextGeneration);
            if (issued == null || issued.jti() == null || issued.token() == null) {
                throw new IllegalStateException("Refresh token factory returned no token");
            }
            session.setPreviousRefreshJti(currentJti);
            session.setCurrentRefreshJti(issued.jti());
            session.setCurrentRefreshToken(issued.token());
            session.setRotatedAt(now);
            session.setLastActiveAt(now);
            session.setGeneration(nextGeneration);
            return mutatedPlan(RotationOutcome.ROTATED, session, issued.token(), now);
        }
        String previousJti = session.getPreviousRefreshJti();
        Instant rotatedAt = session.getRotatedAt();
        if (previousJti != null && presentedJti.equals(previousJti) && rotatedAt != null
            && rotationGraceSeconds > 0) {
            Duration sinceRotation = Duration.between(rotatedAt, now);
            if (!sinceRotation.isNegative()
                && sinceRotation.compareTo(Duration.ofSeconds(rotationGraceSeconds)) <= 0
                && session.getCurrentRefreshToken() != null) {
                session.setLastActiveAt(now);
                return mutatedPlan(RotationOutcome.REPLAY_CURRENT, session,
                    session.getCurrentRefreshToken(), now);
            }
        }
        return new RotationPlan(RotationOutcome.REUSE_REVOKED, null, 0, 0, true, null, null);
    }

    private RotationPlan mutatedPlan(RotationOutcome outcome, SessionInfo session, String token,
                                     Instant now) {
        long sessionTtl = sessionTtlSeconds(session, now);
        long userTtl = userSetTtlSeconds(session, now);
        return new RotationPlan(outcome, serialize(session), sessionTtl, userTtl, false, token,
            session);
    }

    private void persistSession(SessionInfo session, Instant now) {
        long sessionTtl = sessionTtlSeconds(session, now);
        long userTtl = userSetTtlSeconds(session, now);
        valueCommands().setex(sessionKey(session.getSessionId()), sessionTtl, serialize(session));
        setCommands().sadd(userSessionsKey(session.getUserId()), session.getSessionId());
        keyCommands().expire(userSessionsKey(session.getUserId()), userTtl);
    }

    private void applyRotationPlan(TransactionalRedisDataSource tx, UUID userId, String sessionId,
                                   RotationPlan plan) {
        if (plan == null) {
            return;
        }
        String sessionKey = sessionKey(sessionId);
        String userKey = userSessionsKey(userId);
        if (plan.deleteSession()) {
            tx.key(String.class).del(sessionKey);
            tx.set(String.class).srem(userKey, sessionId);
            return;
        }
        if (plan.sessionJson() != null) {
            tx.value(String.class).setex(sessionKey, plan.sessionTtlSeconds(), plan.sessionJson());
            tx.set(String.class).sadd(userKey, sessionId);
            tx.key(String.class).expire(userKey, plan.userSetTtlSeconds());
        }
    }

    private long sessionTtlSeconds(SessionInfo session, Instant now) {
        Instant absolute = absoluteExpiresAt(session);
        long remaining = Duration.between(now, absolute).getSeconds();
        long idle = idleTtlSeconds > 0 ? idleTtlSeconds : 28800L;
        return Math.max(1L, Math.min(idle, remaining));
    }

    private long userSetTtlSeconds(SessionInfo session, Instant now) {
        Instant absolute = absoluteExpiresAt(session);
        long remaining = Duration.between(now, absolute).getSeconds();
        return Math.max(1L, remaining);
    }

    private Instant absoluteExpiresAt(SessionInfo session) {
        if (session.getAbsoluteExpiresAt() != null) {
            return session.getAbsoluteExpiresAt();
        }
        Instant createdAt = session.getCreatedAt() != null ? session.getCreatedAt() : Instant.now();
        long absolute = absoluteTtlSeconds > 0 ? absoluteTtlSeconds : 604800L;
        return createdAt.plusSeconds(absolute);
    }

    private String serialize(SessionInfo session) {
        try {
            return objectMapper.writeValueAsString(session);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to serialize session", e);
        }
    }

    private SessionInfo deserialize(String json) {
        try {
            return objectMapper.readValue(json, SessionInfo.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String sessionKey(String sessionId) {
        return "session:" + sessionId;
    }

    private String userSessionsKey(UUID userId) {
        return "user:" + userId + ":sessions";
    }

    private ValueCommands<String, String> valueCommands() {
        return redis.value(String.class);
    }

    private SetCommands<String, String> setCommands() {
        return redis.set(String.class);
    }

    private KeyCommands<String> keyCommands() {
        return redis.key(String.class);
    }
}
