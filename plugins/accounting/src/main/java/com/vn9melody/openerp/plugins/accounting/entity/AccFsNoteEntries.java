package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccFsNoteEntries -> acc_fs_note_entries. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fs_note_entries")
@RegisterEntity(
    entityName = "AccFsNoteEntries",
    moduleKey = "accounting",
    table = "acc_fs_note_entries",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFsNoteEntriesRepository",
    fields = {"id", "tenantId", "dossierId", "noteCode", "title", "autoTableJson", "narrativeText", "updatedBy", "isDemoData", "updatedAt"}
)
public class AccFsNoteEntries {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "dossier_id")
    public UUID dossierId;
    @Column(name = "note_code")
    public String noteCode;
    @Column(name = "title")
    public String title;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "auto_table_json")
    public JsonNode autoTableJson;
    @Column(name = "narrative_text")
    public String narrativeText;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccFsNoteEntries() {
    }
}
