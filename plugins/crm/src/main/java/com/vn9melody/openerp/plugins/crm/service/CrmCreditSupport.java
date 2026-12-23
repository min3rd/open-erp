package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmCreditSnapshot;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmCreditSnapshotRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Credit snapshot concurrency guard (AC-10; DES-DB §5.4; ADR-S14-002 §2.2):
 * serialises confirm/cancel/payment/RMA settlement per customer by locking the
 * account row and the {@code crm_credit_snapshots} row ({@code SELECT FOR
 * UPDATE}) before any remaining-credit decision, then recomputes the derived
 * amounts inside the same JTA transaction. No credit cache outside the DB.
 */
@ApplicationScoped
public class CrmCreditSupport {

    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmCreditSnapshotRepository snapshots;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    EntityManager em;

    /** Locks the account row then the credit snapshot row (created when missing). */
    public CrmCreditSnapshot lockForAccount(UUID tenantId, UUID actorId, UUID accountId) {
        CrmAccount account = em.find(CrmAccount.class, accountId, LockModeType.PESSIMISTIC_WRITE);
        if (account == null || !tenantId.equals(account.tenantId)) {
            return null;
        }
        CrmCreditSnapshot snapshot = em.createQuery(
                "select s from CrmCreditSnapshot s where s.tenantId = :t and s.accountId = :a",
                CrmCreditSnapshot.class)
            .setParameter("t", tenantId)
            .setParameter("a", accountId)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultStream()
            .findFirst()
            .orElse(null);
        if (snapshot == null) {
            Instant now = Instant.now();
            snapshot = new CrmCreditSnapshot();
            snapshot.id = UUID.randomUUID();
            snapshot.tenantId = tenantId;
            snapshot.accountId = accountId;
            snapshot.creditLimit = account.creditLimit == null ? CrmSupport.money(BigDecimal.ZERO)
                : account.creditLimit;
            snapshot.creditLimitUnlimited = account.creditLimitUnlimited;
            snapshot.openReceivable = CrmSupport.money(BigDecimal.ZERO);
            snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
            snapshot.remainingCredit = Boolean.TRUE.equals(account.creditLimitUnlimited) ? null
                : CrmSupport.money(snapshot.creditLimit);
            snapshot.currencyCode = account.currencyCode;
            snapshot.asOf = now;
            snapshot.createdBy = actorId;
            snapshot.createdAt = now;
            snapshot.updatedBy = actorId;
            snapshot.updatedAt = now;
            snapshots.persist(snapshot);
            em.flush();
            snapshot = em.createQuery(
                    "select s from CrmCreditSnapshot s where s.tenantId = :t and s.accountId = :a",
                    CrmCreditSnapshot.class)
                .setParameter("t", tenantId)
                .setParameter("a", accountId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResult();
        }
        return snapshot;
    }

    public CrmCreditSnapshot findOrNull(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return null;
        }
        return snapshots.find("tenantId = ?1 and accountId = ?2", tenantId, accountId)
            .firstResult();
    }

    public BigDecimal openReceivable(UUID tenantId, UUID accountId) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmReceivableLedger entry : ledger.find(
                "tenantId = ?1 and accountId = ?2", tenantId, accountId).list()) {
            total = total.add(CrmSupport.nz(entry.debitAmount))
                .subtract(CrmSupport.nz(entry.creditAmount));
        }
        return CrmSupport.money(total);
    }

    /** Recomputes derived fields from the ledger + pending exposure and persists. */
    public void recompute(CrmCreditSnapshot snapshot, UUID actorId) {
        if (snapshot == null) {
            return;
        }
        BigDecimal open = openReceivable(snapshot.tenantId, snapshot.accountId);
        snapshot.openReceivable = CrmSupport.money(open.signum() < 0 ? BigDecimal.ZERO : open);
        snapshot.pendingExposure = CrmSupport.money(CrmSupport.nz(snapshot.pendingExposure));
        BigDecimal limit = CrmSupport.nz(snapshot.creditLimit);
        snapshot.remainingCredit = Boolean.TRUE.equals(snapshot.creditLimitUnlimited) ? null
            : CrmSupport.money(limit.subtract(snapshot.openReceivable)
                .subtract(snapshot.pendingExposure));
        snapshot.asOf = Instant.now();
        snapshot.updatedBy = actorId;
        snapshot.updatedAt = Instant.now();
    }

    public BigDecimal remainingCredit(CrmCreditSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        if (Boolean.TRUE.equals(snapshot.creditLimitUnlimited)) {
            return null;
        }
        BigDecimal limit = CrmSupport.nz(snapshot.creditLimit);
        return CrmSupport.money(limit.subtract(CrmSupport.nz(snapshot.openReceivable))
            .subtract(CrmSupport.nz(snapshot.pendingExposure)));
    }

    public void addPendingExposure(UUID tenantId, UUID actorId, UUID accountId,
                                   BigDecimal delta) {
        CrmCreditSnapshot snapshot = lockForAccount(tenantId, actorId, accountId);
        if (snapshot == null) {
            return;
        }
        snapshot.pendingExposure = CrmSupport.money(
            CrmSupport.nz(snapshot.pendingExposure).add(CrmSupport.nz(delta)));
        if (snapshot.pendingExposure.signum() < 0) {
            snapshot.pendingExposure = CrmSupport.money(BigDecimal.ZERO);
        }
        recompute(snapshot, actorId);
    }

    public void refreshAfterLedgerWrite(UUID tenantId, UUID actorId, UUID accountId) {
        CrmCreditSnapshot snapshot = lockForAccount(tenantId, actorId, accountId);
        recompute(snapshot, actorId);
    }

    public CrmAccount accountOrNull(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return null;
        }
        return accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId).firstResult();
    }
}
