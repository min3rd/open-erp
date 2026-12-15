package com.vn9melody.openerp.plugins.form.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

/** Read-only framework entity for the approved A2 contract view {@code catalog.item@1.0}. */
@Entity
@Immutable
@Table(name = "api_catalog_item_v")
public class CatalogItemViewEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "type_id")
    public UUID typeId;

    @Column(name = "version_group_id")
    public UUID versionGroupId;

    @Column(name = "version")
    public Long version;

    @Column(name = "code")
    public String code;

    @Column(name = "name")
    public String name;

    @Column(name = "name_en")
    public String nameEn;

    @Column(name = "description")
    public String description;

    @Column(name = "attributes")
    public String attributes;

    @Column(name = "sort_order")
    public Integer sortOrder;

    @Column(name = "status")
    public String status;

    @Column(name = "valid_from")
    public LocalDate validFrom;

    @Column(name = "valid_to")
    public LocalDate validTo;

    @Column(name = "supersedes_item_id")
    public UUID supersedesItemId;

    @Column(name = "system_item_id")
    public UUID systemItemId;

    @Column(name = "created_at")
    public Instant createdAt;

    @Column(name = "updated_at")
    public Instant updatedAt;

    public CatalogItemViewEntity() {
    }
}
