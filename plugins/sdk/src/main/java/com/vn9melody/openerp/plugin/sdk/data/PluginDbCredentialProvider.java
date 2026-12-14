package com.vn9melody.openerp.plugin.sdk.data;

import java.util.UUID;

/**
 * Control-plane port used by {@link PluginDbConnectionManager} to obtain and
 * revoke a direct credential (DES-ARCH-S21-001 sections 5 and 13.1). The
 * production adapter is {@link HttpPluginDbCredentialProvider}; tests can
 * provide a deterministic implementation.
 */
public interface PluginDbCredentialProvider {

    PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey, PluginDbCredentialPurpose purpose);

    void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason);
}
