package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccPaymentRunLines -> acc_payment_run_lines. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_payment_run_lines")
@RegisterEntity(
    entityName = "AccPaymentRunLines",
    moduleKey = "accounting",
    table = "acc_payment_run_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccPaymentRunLinesRepository",
    fields = {"id", "tenantId", "runId", "openItemId", "supplierId", "supplierName", "payAmount", "bankAccountSnapshot", "voucherId", "isDemoData"}
)
public class AccPaymentRunLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "run_id")
    public UUID runId;
    @Column(name = "open_item_id")
    public UUID openItemId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "supplier_name")
    public String supplierName;
    @Column(name = "pay_amount")
    public BigDecimal payAmount;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "bank_account_snapshot")
    public JsonNode bankAccountSnapshot;
    @Column(name = "voucher_id")
    public UUID voucherId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public AccPaymentRunLines() {
    }
}
