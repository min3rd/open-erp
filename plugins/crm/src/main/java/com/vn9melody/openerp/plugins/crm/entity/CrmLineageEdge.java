package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmLineageEdge -> crm_lineage_edges. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_lineage_edges")
@RegisterEntity(
    entityName = "CrmLineageEdge",
    moduleKey = "crm",
    table = "crm_lineage_edges",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmLineageEdgeRepository",
    fields = {"id", "tenantId", "fromType", "fromId", "toType", "toId", "relation", "createdAt", "createdBy"}
)
public class CrmLineageEdge {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "from_type")
    public String fromType;
    @Column(name = "from_id")
    public UUID fromId;
    @Column(name = "to_type")
    public String toType;
    @Column(name = "to_id")
    public UUID toId;
    @Enumerated(EnumType.STRING)
    @Column(name = "relation")
    public LineageRelation relation;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "created_by")
    public UUID createdBy;

    public CrmLineageEdge() {
    }
}
