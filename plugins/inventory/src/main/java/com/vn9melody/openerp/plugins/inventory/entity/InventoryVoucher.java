package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: InventoryVoucher -> inventory_vouchers. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_vouchers")
@RegisterEntity(
    entityName = "InventoryVoucher",
    pluginId = "inventory",
    table = "inventory_vouchers",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository",
    fields = {"tenantId", "voucherNo", "voucherType", "status", "fromWarehouseId", "toWarehouseId", "referenceType", "referenceCode", "referenceId", "employeeId", "departmentId", "parentVoucherId", "reversalOfId", "workflowInstanceId", "postingAt", "customFieldsData", "formVersion", "createdBy", "createdAt", "postedBy", "postedAt", "approvedBy", "approvedAt"}
)
public class InventoryVoucher {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "voucher_no")
    public String voucherNo;

    @Enumerated(EnumType.STRING)
        @Column(name = "voucher_type")
    public InventoryVoucherType voucherType;

    @Enumerated(EnumType.STRING)
        @Column(name = "status")
    public InventoryVoucherStatus status;

    @Column(name = "from_warehouse_id")
    public UUID fromWarehouseId;

    @Column(name = "to_warehouse_id")
    public UUID toWarehouseId;

    @Column(name = "reference_type")
    public String referenceType;

    @Column(name = "reference_code")
    public String referenceCode;

    @Column(name = "reference_id")
    public UUID referenceId;

    @Column(name = "employee_id")
    public UUID employeeId;

    @Column(name = "department_id")
    public UUID departmentId;

    @Column(name = "parent_voucher_id")
    public UUID parentVoucherId;

    @Column(name = "reversal_of_id")
    public UUID reversalOfId;

    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;

    @Column(name = "posting_at")
    public Instant postingAt;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;

    @Column(name = "form_version")
    public String formVersion;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at")
    public Instant createdAt;

    @Column(name = "posted_by")
    public UUID postedBy;

    @Column(name = "posted_at")
    public Instant postedAt;

    @Column(name = "approved_by")
    public UUID approvedBy;

    @Column(name = "approved_at")
    public Instant approvedAt;

    public InventoryVoucher() {
    }
}
