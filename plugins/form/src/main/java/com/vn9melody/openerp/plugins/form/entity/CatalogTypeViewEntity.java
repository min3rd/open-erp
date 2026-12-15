package com.vn9melody.openerp.plugins.form.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * Read-only framework entity for the approved A2 contract view
 * {@code catalog.type@1.0}. The physical view is provisioned by Core in the
 * producer schema; only allowlisted fields are mapped here. No base table is
 * reachable from this plugin's credential.
 */
@Entity
@Immutable
@Table(name = "api_catalog_type_v")
public class CatalogTypeViewEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "code")
    public String code;

    @Column(name = "name_key")
    public String nameKey;

    @Column(name = "description_key")
    public String descriptionKey;

    @Column(name = "hierarchy_mode")
    public String hierarchyMode;

    @Column(name = "allowed_relations")
    public String allowedRelations;

    @Column(name = "allowed_parent_types")
    public String allowedParentTypes;

    @Column(name = "max_depth")
    public Integer maxDepth;

    @Column(name = "min_parents")
    public Integer minParents;

    @Column(name = "allow_free_text")
    public Boolean allowFreeText;

    @Column(name = "versioned")
    public Boolean versioned;

    @Column(name = "effective_dated")
    public Boolean effectiveDated;

    @Column(name = "attributes_schema")
    public String attributesSchema;

    @Column(name = "status")
    public String status;

    @Column(name = "created_at")
    public Instant createdAt;

    @Column(name = "updated_at")
    public Instant updatedAt;

    @Column(name = "system_type_id")
    public UUID systemTypeId;

    public CatalogTypeViewEntity() {
    }
}
