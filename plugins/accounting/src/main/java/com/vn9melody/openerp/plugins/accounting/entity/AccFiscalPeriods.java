package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccFiscalPeriods -> acc_fiscal_periods. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fiscal_periods")
@RegisterEntity(
    entityName = "AccFiscalPeriods",
    moduleKey = "accounting",
    table = "acc_fiscal_periods",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFiscalPeriodsRepository",
    fields = {"id", "tenantId", "fiscalYear", "periodNo", "periodKey", "startDate", "endDate", "status", "tempUnlockUntil", "unlockReason", "unlockMakerUserId", "unlockCheckerUserId", "lockedBy", "lockedAt", "isDemoData", "createdAt"}
)
public class AccFiscalPeriods {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "fiscal_year")
    public Integer fiscalYear;
    @Column(name = "period_no")
    public Integer periodNo;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "start_date")
    public LocalDate startDate;
    @Column(name = "end_date")
    public LocalDate endDate;
    @Column(name = "status")
    public String status;
    @Column(name = "temp_unlock_until")
    public Instant tempUnlockUntil;
    @Column(name = "unlock_reason")
    public String unlockReason;
    @Column(name = "unlock_maker_user_id")
    public UUID unlockMakerUserId;
    @Column(name = "unlock_checker_user_id")
    public UUID unlockCheckerUserId;
    @Column(name = "locked_by")
    public UUID lockedBy;
    @Column(name = "locked_at")
    public Instant lockedAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccFiscalPeriods() {
    }
}
