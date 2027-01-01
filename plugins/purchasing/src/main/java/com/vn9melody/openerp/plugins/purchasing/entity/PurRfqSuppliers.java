package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurRfqSuppliers -> pur_rfq_suppliers. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_rfq_suppliers")
@RegisterEntity(
    entityName = "PurRfqSuppliers",
    moduleKey = "purchasing",
    table = "pur_rfq_suppliers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurRfqSuppliersRepository",
    fields = {"id", "tenantId", "rfqId", "supplierId", "inviteEmail", "inviteStatus", "emailLogId", "sentAt", "isDemoData"}
)
public class PurRfqSuppliers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "rfq_id")
    public UUID rfqId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "invite_email")
    public String inviteEmail;
    @Column(name = "invite_status")
    public String inviteStatus;
    @Column(name = "email_log_id")
    public UUID emailLogId;
    @Column(name = "sent_at")
    public Instant sentAt;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurRfqSuppliers() {
    }
}
