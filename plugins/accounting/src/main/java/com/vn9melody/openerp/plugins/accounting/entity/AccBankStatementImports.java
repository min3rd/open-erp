package com.vn9melody.openerp.plugins.accounting.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Accounting entity AccBankStatementImports -> acc_bank_statement_imports. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_bank_statement_imports")
@RegisterEntity(
    entityName = "AccBankStatementImports",
    moduleKey = "accounting",
    table = "acc_bank_statement_imports",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccBankStatementImportsRepository",
    fields = {"id", "tenantId", "bankAccountId", "bankTemplateCode", "fileName", "totalRows", "insertedRows", "duplicateRows", "importedBy", "isDemoData", "importedAt"}
)
public class AccBankStatementImports {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "bank_account_id")
    public UUID bankAccountId;
    @Column(name = "bank_template_code")
    public String bankTemplateCode;
    @Column(name = "file_name")
    public String fileName;
    @Column(name = "total_rows")
    public Integer totalRows;
    @Column(name = "inserted_rows")
    public Integer insertedRows;
    @Column(name = "duplicate_rows")
    public Integer duplicateRows;
    @Column(name = "imported_by")
    public UUID importedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "imported_at")
    public Instant importedAt;

    public AccBankStatementImports() {
    }
}
