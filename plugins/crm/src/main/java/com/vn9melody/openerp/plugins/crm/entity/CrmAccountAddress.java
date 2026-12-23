package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.AddressType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmAccountAddress -> crm_account_addresses. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_account_addresses")
@RegisterEntity(
    entityName = "CrmAccountAddress",
    moduleKey = "crm",
    table = "crm_account_addresses",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmAccountAddressRepository",
    fields = {"id", "tenantId", "accountId", "addressType", "label", "recipientName", "phone", "addressLine1", "addressLine2", "ward", "district", "province", "country", "isDefault", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmAccountAddress {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "account_id")
    public UUID accountId;
    @Enumerated(EnumType.STRING)
    @Column(name = "address_type")
    public AddressType addressType;
    @Column(name = "label")
    public String label;
    @Column(name = "recipient_name")
    public String recipientName;
    @Column(name = "phone")
    public String phone;
    @Column(name = "address_line1")
    public String addressLine1;
    @Column(name = "address_line2")
    public String addressLine2;
    @Column(name = "ward")
    public String ward;
    @Column(name = "district")
    public String district;
    @Column(name = "province")
    public String province;
    @Column(name = "country")
    public String country;
    @Column(name = "is_default")
    public Boolean isDefault;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmAccountAddress() {
    }
}
