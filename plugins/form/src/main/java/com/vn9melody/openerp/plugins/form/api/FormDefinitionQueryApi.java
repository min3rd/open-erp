package com.vn9melody.openerp.plugins.form.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process form definition resolution contract published by {@code form} for
 * other modules (Sprint 14 / ADR-S14-002 1.1 §5).
 *
 * <p>Resolves the form definition for one entity type using the three-tier
 * precedence <b>Branch Override → Tenant Override → System Default</b> and
 * returns the form version, schema JSON and system-locked core fields. The
 * implementation fails closed with {@code 403 MODULE_DISABLED_FOR_TENANT}
 * ({@code module="form"}) when the module is disabled for the tenant.</p>
 */
public interface FormDefinitionQueryApi {

    /**
     * @param entityType one of {@code CRM_LEAD}, {@code CRM_ACCOUNT},
     *                   {@code CRM_CONTACT}, {@code CRM_OPPORTUNITY},
     *                   {@code CRM_QUOTATION}, {@code CRM_SALES_ORDER},
     *                   {@code CRM_CONTRACT}, {@code CRM_RMA}, {@code CRM_TICKET},
     *                   {@code CRM_CSAT} (case-insensitive)
     * @param branchId   record/branch context; null skips the branch tier
     * @return the resolved snapshot or empty when no published definition exists
     */
    Optional<FormDefinitionSnapshot> resolveDefinition(String entityType, UUID branchId);

    /**
     * @param formId              resolved form definition id
     * @param formVersion         latest form version number
     * @param schemaJson          serialized form document schema
     * @param systemLockedFields  core fields locked by the system (cannot be
     *                            deleted or type-changed by Form Studio)
     * @param scopeLevel          resolved tier: {@code BRANCH}, {@code TENANT} or {@code SYSTEM}
     */
    record FormDefinitionSnapshot(UUID formId, int formVersion, String schemaJson,
                                  List<String> systemLockedFields, String scopeLevel) {
    }
}
