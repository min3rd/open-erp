package com.vn9melody.openerp.plugins.organization.repository;

import com.vn9melody.openerp.plugins.organization.entity.OrgMembership;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Framework Panache repository for memberships, bound to {@code pu-org-structure}. */
@ApplicationScoped
@PersistenceUnit("pu-org-structure")
public class OrgMembershipRepository implements PanacheRepositoryBase<OrgMembership, UUID> {

    static final int PAGE_SIZE = 20;

    public List<OrgMembership> listAll(UUID tenantId, UUID userId) {
        String query = userId == null ? "tenantId = ?1 order by id" : "tenantId = ?1 and userId = ?2 order by id";
        Object[] args = userId == null ? new Object[] {tenantId} : new Object[] {tenantId, userId};
        List<OrgMembership> all = new ArrayList<>();
        int page = 0;
        while (true) {
            List<OrgMembership> rows = find(query, args).page(page, PAGE_SIZE).list();
            all.addAll(rows);
            if (rows.size() < PAGE_SIZE) {
                return all;
            }
            page++;
        }
    }

    public List<OrgMembership> listByDepartment(UUID tenantId, UUID departmentId) {
        return find("tenantId = ?1 and departmentId = ?2", tenantId, departmentId).list();
    }

    public OrgMembership findByIdForTenant(UUID tenantId, UUID id) {
        return find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
    }
}
