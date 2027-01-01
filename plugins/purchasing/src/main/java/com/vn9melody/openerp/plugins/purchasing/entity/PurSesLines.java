package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Purchasing entity PurSesLines -> pur_ses_lines. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_ses_lines")
@RegisterEntity(
    entityName = "PurSesLines",
    moduleKey = "purchasing",
    table = "pur_ses_lines",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSesLinesRepository",
    fields = {"id", "tenantId", "sesId", "poLineId", "acceptedQty", "completionPct", "unitPrice", "lineAmount", "isDemoData"}
)
public class PurSesLines {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "ses_id")
    public UUID sesId;
    @Column(name = "po_line_id")
    public UUID poLineId;
    @Column(name = "accepted_qty")
    public BigDecimal acceptedQty;
    @Column(name = "completion_pct")
    public BigDecimal completionPct;
    @Column(name = "unit_price")
    public BigDecimal unitPrice;
    @Column(name = "line_amount")
    public BigDecimal lineAmount;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurSesLines() {
    }
}
