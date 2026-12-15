package com.vn9melody.openerp.plugins.organization.repository;

import com.vn9melody.openerp.plugins.organization.entity.OrgBranchAccess;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Framework Panache repository for branch access, bound to {@code pu-org-structure}. */
@ApplicationScoped
@PersistenceUnit("pu-org-structure")
public class OrgBranchAccessRepository implements PanacheRepositoryBase<OrgBranchAccess, UUID> {

    static final int PAGE_SIZE = 20;

    public List<OrgBranchAccess> listAll(UUID tenantId, UUID userId) {
        String query = userId == null ? "tenantId = ?1 order by id" : "tenantId = ?1 and userId = ?2 order by id";
        Object[] args = userId == null ? new Object[] {tenantId} : new Object[] {tenantId, userId};
        List<OrgBranchAccess> all = new ArrayList<>();
        int page = 0;
        while (true) {
            List<OrgBranchAccess> rows = find(query, args).page(page, PAGE_SIZE).list();
            all.addAll(rows);
            if (rows.size() < PAGE_SIZE) {
                return all;
            }
            page++;
        }
    }

    public OrgBranchAccess findByIdForTenant(UUID tenantId, UUID id) {
        return find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
    }
}
