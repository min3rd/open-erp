package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSchemaDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSnapshotDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmFormSnapshot;
import com.vn9melody.openerp.plugins.crm.repository.CrmFormSnapshotRepository;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi.FormDefinitionSnapshot;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * CRM adapter over the published in-process form contract
 * ({@code FormDefinitionQueryApi}, TASK-807) and append-only form snapshot
 * capture (AC-22). No CRM-owned form engine.
 */
@ApplicationScoped
public class CrmFormSupport {

    public static final List<String> ENTITY_TYPES = List.of(
        "CRM_LEAD", "CRM_ACCOUNT", "CRM_CONTACT", "CRM_OPPORTUNITY", "CRM_QUOTATION",
        "CRM_SALES_ORDER", "CRM_CONTRACT", "CRM_RMA", "CRM_TICKET", "CRM_CSAT");

    @Inject FormDefinitionQueryApi formDefinitionQueryApi;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFormSnapshotRepository snapshots;
    @Inject ObjectMapper objectMapper;
    @Inject CrmContextSupport ctx;

    public String normalizeEntityType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw CrmSupport.invalidEnum("entity_type", ENTITY_TYPES);
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!ENTITY_TYPES.contains(normalized)) {
            throw CrmSupport.invalidEnum("entity_type", ENTITY_TYPES);
        }
        return normalized;
    }

    public Optional<FormDefinitionSnapshot> resolve(String entityType, UUID branchId) {
        if (entityType == null || entityType.isBlank()) {
            return Optional.empty();
        }
        return formDefinitionQueryApi.resolveDefinition(entityType, branchId);
    }

    public FormSchemaDto schema(String entityTypeRaw, UUID branchId) {
        String entityType = normalizeEntityType(entityTypeRaw);
        FormDefinitionSnapshot snapshot = resolve(entityType, branchId)
            .orElseThrow(() -> CrmSupport.notFound(CrmErrorCode.CRM_FORM_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ENTITY_TYPE, entityType)));
        return new FormSchemaDto(entityType, snapshot.formId(), snapshot.formVersion(),
            parseSchema(snapshot.schemaJson()), snapshot.systemLockedFields(), snapshot.scopeLevel());
    }

    public JsonNode parseSchema(String schemaJson) {
        if (schemaJson == null || schemaJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(schemaJson);
        } catch (Exception e) {
            return objectMapper.getNodeFactory().textNode(schemaJson);
        }
    }

    /**
     * Captures an immutable form snapshot when dynamic fields or a form
     * version are supplied. Tolerant when no published form exists (legacy
     * data still stores custom_fields_data/form_version from JSONB).
     */
    public void captureSnapshot(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                                UUID branchId, JsonNode customFieldsData, String formVersion) {
        if (entityId == null) {
            return;
        }
        boolean hasFields = customFieldsData != null && !customFieldsData.isNull();
        boolean hasVersion = formVersion != null && !formVersion.isBlank();
        if (!hasFields && !hasVersion) {
            return;
        }
        Optional<FormDefinitionSnapshot> resolved = resolve(entityType, branchId);
        if (resolved.isEmpty()) {
            return;
        }
        FormDefinitionSnapshot snapshot = resolved.get();
        String versionKey = String.valueOf(snapshot.formVersion());
        long existing = snapshots.count(
            "tenantId = ?1 and entityType = ?2 and entityId = ?3 and formId = ?4 and formVersion = ?5",
            tenantId, entityType, entityId, snapshot.formId(), versionKey);
        if (existing > 0) {
            return;
        }
        CrmFormSnapshot row = new CrmFormSnapshot();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.formId = snapshot.formId();
        row.formVersion = versionKey;
        row.schemaJson = parseSchema(snapshot.schemaJson());
        row.customFieldsData = customFieldsData;
        row.systemLockedHash = lockedFieldsHash(snapshot.systemLockedFields());
        row.capturedAt = Instant.now();
        row.createdBy = actorId;
        snapshots.persist(row);
    }

    public static String lockedFieldsHash(List<String> lockedFields) {
        if (lockedFields == null || lockedFields.isEmpty()) {
            return CrmSupport.hash("");
        }
        List<String> sorted = new ArrayList<>(lockedFields);
        sorted.sort(String::compareTo);
        return CrmSupport.hash(String.join(",", sorted));
    }

    public FormSnapshotDto toSnapshotDto(CrmFormSnapshot row) {
        return new FormSnapshotDto(row.id, row.entityType, row.entityId, row.formId,
            row.formVersion, row.schemaJson, row.customFieldsData, row.systemLockedHash,
            row.capturedAt, row.createdBy);
    }

    public Map<String, Object> entityTypeParams(String entityType) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.ENTITY_TYPE, entityType);
        return params;
    }
}
