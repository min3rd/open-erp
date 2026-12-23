package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSchemaDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSnapshotDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmFormSnapshot;
import com.vn9melody.openerp.plugins.crm.repository.CrmFormSnapshotRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Group N — Form schema resolution and append-only snapshots (DES-API §5.14;
 * AC-22). The three-tier resolution is delegated to the published
 * {@code FormDefinitionQueryApi} (TASK-807); CRM never owns a form engine.
 */
@ApplicationScoped
public class CrmFormService {

    @Inject CrmTx tx;
    @Inject CrmFormSupport forms;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFormSnapshotRepository snapshots;

    public FormSchemaDto schema(UUID tenantId, UUID actorId, String entityType, UUID branchId) {
        return tx.run(tenantId, () -> forms.schema(entityType, branchId));
    }

    public PageResult<FormSnapshotDto> snapshots(UUID tenantId, UUID actorId, String entityTypeRaw,
                                                 UUID entityId, int page, Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String entityType = entityTypeRaw == null || entityTypeRaw.isBlank() ? null
            : forms.normalizeEntityType(entityTypeRaw);
        return tx.run(tenantId, () -> {
            List<CrmFormSnapshot> rows = new ArrayList<>();
            for (CrmFormSnapshot snapshot : snapshots.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equals(snapshot.entityType)) continue;
                if (entityId != null && !entityId.equals(snapshot.entityId)) continue;
                rows.add(snapshot);
            }
            rows.sort(Comparator.comparing((CrmFormSnapshot s) -> s.capturedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<FormSnapshotDto> items = rows.subList(from, Math.min(from + safeSize, rows.size()))
                .stream().map(row -> forms.toSnapshotDto(row)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }
}
