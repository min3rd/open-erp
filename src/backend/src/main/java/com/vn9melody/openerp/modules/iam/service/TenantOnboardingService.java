package com.vn9melody.openerp.modules.iam.service;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.AccountStatus;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.enums.TenantType;
import com.vn9melody.openerp.core.enums.UserRole;
import com.vn9melody.openerp.core.security.PasswordHashService;
import com.vn9melody.openerp.core.security.TenantGucSupport;
import com.vn9melody.openerp.modules.iam.dto.BusinessRegisterRequest;
import com.vn9melody.openerp.modules.iam.dto.response.BusinessRegisterResponse;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.modules.iam.model.User;
import com.vn9melody.openerp.modules.iam.model.UserCredential;
import com.vn9melody.openerp.modules.iam.model.UserProfile;
import com.vn9melody.openerp.modules.iam.model.UserTenant;
import com.vn9melody.openerp.modules.iam.model.UserTenantId;
import com.vn9melody.openerp.modules.plugin.service.PluginProvisioningService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Business tenant onboarding shared by public registration and first-run
 * (DES-DB-S20-001 §4.1). Same tenant/user/credential/profile/role writes, so
 * SINGLE_COMPANY and SAAS cannot diverge. The caller owns the transaction and
 * any deployment-mode guard.
 */
@ApplicationScoped
public class TenantOnboardingService {

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    EntityManager entityManager;

    @Inject
    TransactionSynchronizationRegistry transactionSynchronizationRegistry;

    @Inject
    AccountService accountService;

    @Inject
    SystemRoleAssigner systemRoleAssigner;

    @Inject
    RoleDataPolicyProvisioningService roleDataPolicyProvisioningService;

    @Inject
    PluginProvisioningService pluginProvisioningService;

    @Transactional
    public BusinessRegisterResponse createBusinessTenant(BusinessRegisterRequest req) {
        String slug = req.tenant.slug.toLowerCase().trim();
        if (Tenant.findBySlug(slug) != null) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.SLUG.getKey(), slug);
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("slug", ErrorCode.VALIDATION_SLUG_DUPLICATE, new HashMap<>())
            );
            throw new ApiException(409, ErrorCode.AUTH_TENANT_SLUG_DUPLICATE,
                    "Tenant slug is already taken", params, errors);
        }

        String adminEmail = req.admin.email.toLowerCase().trim();
        if (User.findByEmail(adminEmail) != null) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.FIELD.getKey(), "email");
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("email", ErrorCode.VALIDATION_EMAIL_DUPLICATE, new HashMap<>())
            );
            throw new ApiException(409, ErrorCode.AUTH_EMAIL_ALREADY_EXISTS,
                    "Email is already taken", params, errors);
        }

        Tenant tenant = new Tenant();
        tenant.slug = slug;
        tenant.name = req.tenant.name.trim();
        tenant.type = TenantType.BUSINESS;
        tenant.taxCode = req.tenant.taxCode;
        tenant.companySize = req.tenant.companySize;
        tenant.currency = req.tenant.currency != null ? req.tenant.currency : "VND";
        tenant.persist();
        bindTenantForProvisioning(tenant.id);

        accountService.enforceUserQuota(tenant.id);

        User user = new User();
        user.email = adminEmail;
        user.status = AccountStatus.ACTIVE;
        user.emailVerifiedAt = Instant.now();
        user.persist();

        UserCredential cred = new UserCredential();
        cred.user = user;
        cred.userId = user.id;
        cred.passwordHash = passwordHashService.hashPassword(req.admin.password);
        cred.persist();

        UserProfile profile = new UserProfile();
        profile.user = user;
        profile.userId = user.id;
        profile.fullName = req.admin.fullName.trim();
        profile.persist();

        UserTenant ut = new UserTenant();
        ut.id = new UserTenantId(user.id, tenant.id);
        ut.user = user;
        ut.tenant = tenant;
        ut.role = UserRole.TENANT_ADMIN;
        ut.isDefault = true;
        ut.persist();

        systemRoleAssigner.assignSystemRole(tenant.id, user.id, SystemRoleAssigner.TENANT_ADMIN);
        roleDataPolicyProvisioningService.provisionAdminDefaults(tenant.id);

        // Provision default plugins after commit (own transaction).
        transactionSynchronizationRegistry.registerInterposedSynchronization(new Synchronization() {
            @Override
            public void beforeCompletion() {
                // no-op
            }

            @Override
            public void afterCompletion(int status) {
                if (status == Status.STATUS_COMMITTED) {
                    pluginProvisioningService.provisionDefaults(tenant.id);
                }
            }
        });

        return new BusinessRegisterResponse(tenant.id.toString(), tenant.slug,
                user.id.toString(), UserRole.TENANT_ADMIN);
    }

    private void bindTenantForProvisioning(java.util.UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('" + TenantGucSupport.CURRENT_TENANT_GUC + "', ?1, true), "
                    + "set_config('" + TenantGucSupport.LEGACY_TENANT_GUC + "', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }
}
