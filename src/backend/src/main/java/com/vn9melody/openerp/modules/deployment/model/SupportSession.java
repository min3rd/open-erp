package com.vn9melody.openerp.modules.deployment.model;

import com.vn9melody.openerp.core.enums.SupportSessionState;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Time-boxed platform support session (DES-DB-S20-001 §3.2). Global. */
@Entity
@Table(name = "support_sessions")
public class SupportSession extends PanacheEntityBase {

    @Id
    @GeneratedValue
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "enabled_by", nullable = false, length = 320)
    public String enabledBy;

    @Column(name = "reason", nullable = false, length = 500)
    public String reason;

    @Column(name = "expires_at", nullable = false)
    public Instant expiresAt;

    @Column(name = "revoked_at")
    public Instant revokedAt;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "last_seen_at")
    public Instant lastSeenAt;

    @Column(name = "audit_ref")
    public UUID auditRef;

    public static SupportSession findActive() {
        return find("revokedAt is null and expiresAt > ?1", Instant.now())
                .firstResult();
    }

    public SupportSessionState state() {
        if (revokedAt != null) {
            return SupportSessionState.REVOKED;
        }
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            return SupportSessionState.EXPIRED;
        }
        return SupportSessionState.ACTIVE;
    }
}
