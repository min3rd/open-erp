package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Purchasing entity PurSupplierContacts -> pur_supplier_contacts. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_contacts")
@RegisterEntity(
    entityName = "PurSupplierContacts",
    moduleKey = "purchasing",
    table = "pur_supplier_contacts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierContactsRepository",
    fields = {"id", "tenantId", "supplierId", "fullName", "jobTitle", "email", "phone", "isPrimary", "isActive", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurSupplierContacts {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "full_name")
    public String fullName;
    @Column(name = "job_title")
    public String jobTitle;
    @Column(name = "email")
    public String email;
    @Column(name = "phone")
    public String phone;
    @Column(name = "is_primary")
    public Boolean isPrimary;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurSupplierContacts() {
    }
}
