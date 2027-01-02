package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Accounting entity AccRelatedParties -> acc_related_parties. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_related_parties")
@RegisterEntity(
    entityName = "AccRelatedParties",
    moduleKey = "accounting",
    table = "acc_related_parties",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccRelatedPartiesRepository",
    fields = {"id", "tenantId", "partyCode", "partyName", "partnerId", "employeeId", "relationshipType", "boardApprovalThreshold", "remunerationAmount", "validFrom", "validTo", "isActive", "isDemoData"}
)
public class AccRelatedParties {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "party_code")
    public String partyCode;
    @Column(name = "party_name")
    public String partyName;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "employee_id")
    public UUID employeeId;
    @Column(name = "relationship_type")
    public String relationshipType;
    @Column(name = "board_approval_threshold")
    public BigDecimal boardApprovalThreshold;
    @Column(name = "remuneration_amount")
    public BigDecimal remunerationAmount;
    @Column(name = "valid_from")
    public LocalDate validFrom;
    @Column(name = "valid_to")
    public LocalDate validTo;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccRelatedParties() {
    }
}
