package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Accounting entity AccIpoProceedItems -> acc_ipo_proceed_items. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_ipo_proceed_items")
@RegisterEntity(
    entityName = "AccIpoProceedItems",
    moduleKey = "accounting",
    table = "acc_ipo_proceed_items",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccIpoProceedItemsRepository",
    fields = {"id", "tenantId", "itemCode", "name", "prospectusLimit", "disbursedAmount", "amendmentResolutionNo", "status", "isDemoData"}
)
public class AccIpoProceedItems {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "item_code")
    public String itemCode;
    @Column(name = "name")
    public String name;
    @Column(name = "prospectus_limit")
    public BigDecimal prospectusLimit;
    @Column(name = "disbursed_amount")
    public BigDecimal disbursedAmount;
    @Column(name = "amendment_resolution_no")
    public String amendmentResolutionNo;
    @Column(name = "status")
    public String status;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccIpoProceedItems() {
    }
}
