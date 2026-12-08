package com.vn9melody.openerp.modules.deployment.service;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.audit.AuditRecorder;
import com.vn9melody.openerp.core.enums.AuditResult;
import com.vn9melody.openerp.core.enums.PlatformAction;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.enums.SupportSessionState;
import com.vn9melody.openerp.modules.deployment.dto.SupportSessionData;
import com.vn9melody.openerp.modules.deployment.model.SupportSession;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / TASK-589 / DES-API-S20-001 §3.6: one time-boxed support session.
 * Only active sessions allow a platform admin to log in or use /platform in
 * SINGLE_COMPANY mode. Every change is audited.
 */
@ApplicationScoped
public class SupportSessionService {

    private static final Logger LOG = Logger.getLogger(SupportSessionService.class);
    private static final int MIN_TTL = 300;
    private static final int MAX_TTL = 86_400;
    private static final int DEFAULT_TTL = 86_400;

    @Inject
    EntityManager entityManager;

    @Inject
    AuditRecorder auditRecorder;

    @Transactional
    public SupportSessionData enable(Integer ttlSeconds, String reason, String operator) {
        int ttl = ttlSeconds == null ? DEFAULT_TTL : Math.max(MIN_TTL, Math.min(MAX_TTL, ttlSeconds));
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.length() < 3 || cleanReason.length() > 500) {
            throw new ApiException(400, ErrorCode.VALIDATION_FAILED,
                "Reason must contain 3-500 characters");
        }
        String enabledBy = operator == null || operator.isBlank() ? "cli" : operator.trim();
        if (enabledBy.length() > 320) {
            enabledBy = enabledBy.substring(0, 320);
        }
        // Serialize session creation across CLI/API calls.
        entityManager.createNativeQuery(
                "select pg_advisory_xact_lock(hashtext('openerp.support.session'))")
            .getSingleResult();
        SupportSession active = SupportSession.findActive();
        if (active != null) {
            throw new ApiException(409, ErrorCode.SUPPORT_SESSION_ALREADY_ACTIVE,
                "A support session is already active",
                Map.of(ResponseKey.EXPIRES_AT.getKey(), active.expiresAt.toString()));
        }
        SupportSession session = new SupportSession();
        session.enabledBy = enabledBy;
        session.reason = cleanReason;
        session.createdAt = Instant.now();
        session.expiresAt = session.createdAt.plusSeconds(ttl);
        session.persist();
        audit(session, PlatformAction.PLATFORM_SUPPORT_SESSION_ENABLED, AuditResult.SUCCESS);
        return toData(session);
    }

    @Transactional
    public void disable() {
        SupportSession active = SupportSession.findActive();
        if (active == null) {
            return;
        }
        active.revokedAt = Instant.now();
        audit(active, PlatformAction.PLATFORM_SUPPORT_SESSION_DISABLED, AuditResult.SUCCESS);
    }

    @Transactional
    public SupportSessionData current() {
        SupportSession active = SupportSession.findActive();
        if (active == null) {
            SupportSession latest = SupportSession.find("order by createdAt desc").firstResult();
            if (latest == null) {
                return null;
            }
            SupportSessionData data = toData(latest);
            return new SupportSessionData(data.sessionId(), data.enabledBy(), data.reason(),
                data.expiresAt(), latest.state().name());
        }
        return toData(active);
    }

    @Transactional
    public boolean isActive() {
        return SupportSession.findActive() != null;
    }

    private UUID firstTenantAdmin() {
        try {
            java.util.List<?> rows = entityManager.createNativeQuery("""
                    select user_id from user_tenants
                    order by case when role in ('TENANT_ADMIN','ADMIN','OWNER') then 0 else 1 end,
                             joined_at asc
                    limit 1
                    """).getResultList();
            return rows.isEmpty() || rows.get(0) == null ? null : UUID.fromString(rows.get(0).toString());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private SupportSessionData toData(SupportSession session) {
        SupportSessionState state = session.state();
        return new SupportSessionData(session.id.toString(), session.enabledBy, session.reason,
            session.expiresAt, state.name());
    }

    private void audit(SupportSession session, PlatformAction action, AuditResult result) {
        try {
            UUID actor = firstTenantAdmin();
            if (actor == null) {
                LOG.warnf("SUPPORT_SESSION_AUDIT_SKIPPED %s: no actor", action.name());
                return;
            }
            auditRecorder.record(new AuditRecorder.AuditEvent(
                null, actor, action.name(), "SUPPORT_SESSION", session.id, result,
                Map.of("expires_at", session.expiresAt.toString(),
                    "reason", session.reason, "enabled_by", session.enabledBy), null));
        } catch (RuntimeException e) {
            LOG.warnf("SUPPORT_SESSION_AUDIT_FAILED %s", e.getMessage());
        }
    }
}
