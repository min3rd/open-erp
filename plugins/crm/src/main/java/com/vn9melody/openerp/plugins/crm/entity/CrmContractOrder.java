package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmContractOrder -> crm_contract_orders. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_contract_orders")
@RegisterEntity(
    entityName = "CrmContractOrder",
    moduleKey = "crm",
    table = "crm_contract_orders",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmContractOrderRepository",
    fields = {"id", "tenantId", "contractId", "salesOrderId", "createdBy", "createdAt"}
)
public class CrmContractOrder {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "contract_id")
    public UUID contractId;
    @Column(name = "sales_order_id")
    public UUID salesOrderId;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmContractOrder() {
    }
}
