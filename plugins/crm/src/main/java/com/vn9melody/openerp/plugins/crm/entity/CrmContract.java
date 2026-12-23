package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ContractStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmContract -> crm_contracts. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_contracts")
@RegisterEntity(
    entityName = "CrmContract",
    moduleKey = "crm",
    table = "crm_contracts",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository",
    fields = {"id", "tenantId", "contractNo", "accountId", "title", "status", "signedDate", "startDate", "endDate", "contractValue", "currencyCode", "ownerEmployeeId", "branchId", "teamId", "renewalNoticeDays", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmContract {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "contract_no")
    public String contractNo;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "title")
    public String title;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public ContractStatus status;
    @Column(name = "signed_date")
    public LocalDate signedDate;
    @Column(name = "start_date")
    public LocalDate startDate;
    @Column(name = "end_date")
    public LocalDate endDate;
    @Column(name = "contract_value")
    public BigDecimal contractValue;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Column(name = "renewal_notice_days")
    public Integer renewalNoticeDays;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmContract() {
    }
}
