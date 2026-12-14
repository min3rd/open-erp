package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.data.PluginDescriptorRegistry;
import com.vn9melody.openerp.modules.plugin.data.PluginManifest;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Producer/field authorization for cross-plugin writes (HANDOFF-S21-026 M-11,
 * DES-ARCH 0.10 §16.4.2).
 *
 * <p>A plugin being ACTIVE never implies a cross-plugin write grant. Core loads
 * the target plugin's published manifest for the tenant's
 * {@code installed_version} and requires an explicit
 * {@code cross_plugin_writes} entry for {@code (producer, entity)}. Every key in
 * the record must be in that entry's field list. Failure is a 403 with a
 * durable DENY audit row and no outbox event/settlement.</p>
 */
@ApplicationScoped
public class CrossPluginWriteAuthorizationService {

    public static final String DENY_REASON_PRODUCER_NOT_ALLOWED = "PRODUCER_NOT_ALLOWED";
    public static final String DENY_REASON_FIELD_NOT_ALLOWED = "FIELD_NOT_ALLOWED";

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteAuthorizationService.class);

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    PluginDescriptorRegistry descriptorRegistry;

    @Inject
    CrossPluginWriteDenyAudit denyAudit;

    /**
     * Validates the write against the target manifest. Throws a 403 and writes
     * the DENY audit row when the producer/field is not explicitly allowed.
     */
    public void authorize(UUID tenantId, String producer, String targetPlugin,
            String targetEntity, JsonNode record) {
        PluginManifest manifest = loadManifest(tenantId, targetPlugin);
        if (manifest == null) {
            deny(tenantId, producer, targetPlugin, targetEntity,
                    DENY_REASON_PRODUCER_NOT_ALLOWED,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN,
                    List.of(), null);
            return;
        }
        PluginManifest.CrossPluginWrite grant;
        try {
            grant = manifest.requireCrossPluginWrite(producer, targetEntity);
        } catch (RuntimeException e) {
            deny(tenantId, producer, targetPlugin, targetEntity,
                    DENY_REASON_PRODUCER_NOT_ALLOWED,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN,
                    List.of(), null);
            return;
        }
        Set<String> allowed = Set.copyOf(grant.fields());
        List<String> offending = new ArrayList<>();
        if (record != null && record.isObject()) {
            Iterator<String> names = record.fieldNames();
            while (names.hasNext()) {
                String field = names.next();
                if ("tenant_id".equals(field) || !allowed.contains(field)) {
                    offending.add(field);
                }
            }
        }
        if (!offending.isEmpty()) {
            // Preserve request order but report each offending name once.
            List<String> unique = List.copyOf(new LinkedHashSet<>(offending));
            deny(tenantId, producer, targetPlugin, targetEntity,
                    DENY_REASON_FIELD_NOT_ALLOWED,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN,
                    unique, unique.get(0));
        }
    }

    /**
     * Loads the published manifest pinned by the tenant ledger. Any missing
     * ledger/version/manifest/parse failure denies by default; it never falls
     * back to "no allowlist means allow".
     */
    private PluginManifest loadManifest(UUID tenantId, String targetPlugin) {
        TenantPlugin ledger = tenantPluginRepository.findByTenantAndKey(tenantId, targetPlugin)
                .orElse(null);
        if (ledger == null || ledger.status != TenantPluginStatus.ACTIVE
                || ledger.installedVersion == null || ledger.installedVersion.isBlank()) {
            return null;
        }
        try {
            return descriptorRegistry.manifest(targetPlugin, ledger.installedVersion);
        } catch (RuntimeException e) {
            LOG.warnf("Cross-plugin write authorization fail-closed plugin=%s version=%s: %s",
                    targetPlugin, ledger.installedVersion, e.getMessage());
            return null;
        }
    }

    private void deny(UUID tenantId, String producer, String targetPlugin, String targetEntity,
            String reason, String code, List<String> fields, String fieldParam) {
        denyAudit.record(tenantId, producer, targetPlugin, targetEntity, reason, code, fields);
        Map<String, Object> params = fieldParam == null
                ? Map.of() : Map.of("field", fieldParam);
        throw new ApiException(403, code,
                fieldParam == null
                        ? "The producer is not allowed to write this target entity"
                        : "The record contains a field outside the cross-plugin write allowlist",
                params);
    }
}
