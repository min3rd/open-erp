package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Sprint 13 entity: PeriodLock -> period_locks. Registered in Entity Registry. */
@Entity
@Table(name = "period_locks")
@RegisterEntity(
    entityName = "PeriodLock",
    pluginId = "inventory",
    table = "period_locks",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.PeriodLockRepository",
    fields = {"tenantId", "periodMonth", "closedUntil", "closedBy", "closedAt", "unlockedAt", "unlockReason", "unlockApproverId"}
)
public class PeriodLock {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "period_month")
    public LocalDate periodMonth;

    @Column(name = "closed_until")
    public Instant closedUntil;

    @Column(name = "closed_by")
    public UUID closedBy;

    @Column(name = "closed_at")
    public Instant closedAt;

    @Column(name = "unlocked_at")
    public Instant unlockedAt;

    @Column(name = "unlock_reason")
    public String unlockReason;

    @Column(name = "unlock_approver_id")
    public UUID unlockApproverId;

    public PeriodLock() {
    }
}
