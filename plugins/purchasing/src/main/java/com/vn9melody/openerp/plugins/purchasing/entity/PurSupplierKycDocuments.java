package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Purchasing entity PurSupplierKycDocuments -> pur_supplier_kyc_documents. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_kyc_documents")
@RegisterEntity(
    entityName = "PurSupplierKycDocuments",
    moduleKey = "purchasing",
    table = "pur_supplier_kyc_documents",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierKycDocumentsRepository",
    fields = {"id", "tenantId", "supplierId", "docTypeCode", "docNumber", "issuedDate", "expiryDate", "attachmentFileId", "alertStatus", "expiryNotifiedAt", "isDemoData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurSupplierKycDocuments {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "doc_type_code")
    public String docTypeCode;
    @Column(name = "doc_number")
    public String docNumber;
    @Column(name = "issued_date")
    public LocalDate issuedDate;
    @Column(name = "expiry_date")
    public LocalDate expiryDate;
    @Column(name = "attachment_file_id")
    public UUID attachmentFileId;
    @Column(name = "alert_status")
    public String alertStatus;
    @Column(name = "expiry_notified_at")
    public Instant expiryNotifiedAt;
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

    public PurSupplierKycDocuments() {
    }
}
