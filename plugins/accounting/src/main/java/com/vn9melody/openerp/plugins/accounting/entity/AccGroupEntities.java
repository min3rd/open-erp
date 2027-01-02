package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccGroupEntities -> acc_group_entities. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_group_entities")
@RegisterEntity(
    entityName = "AccGroupEntities",
    moduleKey = "accounting",
    table = "acc_group_entities",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccGroupEntitiesRepository",
    fields = {"id", "tenantId", "entityCode", "name", "entityRole", "ownershipPct", "votingPct", "nciPct", "partnerIcId", "isActive", "isDemoData"}
)
public class AccGroupEntities {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "entity_code")
    public String entityCode;
    @Column(name = "name")
    public String name;
    @Column(name = "entity_role")
    public String entityRole;
    @Column(name = "ownership_pct")
    public BigDecimal ownershipPct;
    @Column(name = "voting_pct")
    public BigDecimal votingPct;
    @Column(name = "nci_pct")
    public BigDecimal nciPct;
    @Column(name = "partner_ic_id")
    public UUID partnerIcId;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccGroupEntities() {
    }
}
