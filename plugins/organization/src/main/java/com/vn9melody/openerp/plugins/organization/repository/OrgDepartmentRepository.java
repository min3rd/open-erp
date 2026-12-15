package com.vn9melody.openerp.plugins.organization.repository;

import com.vn9melody.openerp.plugins.organization.entity.OrgDepartment;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Framework Panache repository for departments, bound to {@code pu-org-structure}. */
@ApplicationScoped
@PersistenceUnit("pu-org-structure")
public class OrgDepartmentRepository implements PanacheRepositoryBase<OrgDepartment, UUID> {

    static final int PAGE_SIZE = 20;

    public List<OrgDepartment> listAll(UUID tenantId) {
        List<OrgDepartment> all = new ArrayList<>();
        int page = 0;
        while (true) {
            List<OrgDepartment> rows = find("tenantId = ?1 order by code", tenantId).page(page, PAGE_SIZE).list();
            all.addAll(rows);
            if (rows.size() < PAGE_SIZE) {
                return all;
            }
            page++;
        }
    }

    public OrgDepartment findByIdForTenant(UUID tenantId, UUID id) {
        return find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
    }
}
