package com.vn9melody.openerp.modules.plugin.db.credential;

import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Creates and removes disposable (tenant, plugin) fixtures on the real
 * PostgreSQL 16.16 test database for Sprint 21 credential/settings tests.
 * Never touches seeded tenants or the openerp_dev database.
 */
@ApplicationScoped
public class PluginDbTestFixture {

    private static final Logger LOG = Logger.getLogger(PluginDbTestFixture.class);

    @Inject
    EntityManager em;

    @Inject
    TenantDatasourceService datasourceService;

    public record Fixture(UUID tenantId, UUID catalogId, String pluginKey, String schema,
                          String readerRole) {}

    @Transactional
    public Fixture create() {
        UUID tenantId = UUID.randomUUID();
        UUID catalogId = UUID.randomUUID();
        String suffix = Long.toHexString(System.nanoTime());
        String pluginKey = "cred-" + suffix;
        String schema = datasourceService.ensureDatasource(tenantId, pluginKey).schema();
        em.createNativeQuery("""
                        INSERT INTO public.tenants (id, slug, name, status)
                        VALUES (?1, ?2, ?3, 'ACTIVE')
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, "s21-" + suffix)
                .setParameter(3, "Sprint 21 " + suffix)
                .executeUpdate();
        em.createNativeQuery("""
                        INSERT INTO public.plugin_catalog
                            (id, plugin_key, name_key, description_key, visibility,
                             catalog_status)
                        VALUES (?1, ?2, ?3, ?4, 'PLATFORM', 'ACTIVE')
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, pluginKey)
                .setParameter(3, "PLUGIN_" + suffix.toUpperCase(Locale.ROOT) + "_NAME")
                .setParameter(4, "PLUGIN_" + suffix.toUpperCase(Locale.ROOT) + "_DESCRIPTION")
                .executeUpdate();
        em.createNativeQuery("""
                        INSERT INTO public.tenant_plugins
                            (id, tenant_id, catalog_id, plugin_key, status, storage_schema,
                             installed_version)
                        VALUES (gen_random_uuid(), ?1, ?2, ?3, 'ACTIVE', ?4, ?5)
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, catalogId)
                .setParameter(3, pluginKey)
                .setParameter(4, schema)
                .setParameter(5, "1.0.0")
                .executeUpdate();
        em.createNativeQuery("""
                        INSERT INTO public.plugin_versions
                            (id, catalog_id, version, release_status, core_compatibility, manifest)
                        VALUES (gen_random_uuid(), ?1, ?2, 'PUBLISHED', '>=1.0.0 <2.0.0',
                                CAST(?3 AS jsonb))
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, "1.0.0")
                .setParameter(3, "{\"id\":\"" + pluginKey + "\",\"version\":\"1.0.0\","
                        + "\"schema_version\":\"2.1\",\"database\":{\"access\":\"DIRECT\"},"
                        + "\"cross_plugin_reads\":[]}")
                .executeUpdate();
        String reader = readerRole(tenantId);
        grantControlAdmin(schema + "_app");
        grantControlAdmin(reader);
        return new Fixture(tenantId, catalogId, pluginKey, schema, reader);
    }

    @Transactional
    public void grantConnect(Fixture fixture, String role) {
        String database = (String) em.createNativeQuery("SELECT current_database()")
                .getSingleResult();
        em.createNativeQuery("GRANT CONNECT ON DATABASE " + quote(database) + " TO " + quote(role))
                .executeUpdate();
    }

    @Transactional
    public void revokeControlAdmin(String role) {
        em.createNativeQuery("REVOKE " + quote(role) + " FROM openerp_control").executeUpdate();
    }

    @Transactional
    public void cleanup(Fixture fixture) {
        if (fixture == null) {
            return;
        }
        try {
            List<String> roles = em.createNativeQuery("""
                            SELECT role_name FROM core_meta.plugin_db_role_binding
                             WHERE tenant_id = ?1 AND plugin_key = ?2
                            """)
                    .setParameter(1, fixture.tenantId())
                    .setParameter(2, fixture.pluginKey())
                    .getResultList();
            em.createNativeQuery("DELETE FROM core_meta.plugin_db_secret WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            em.createNativeQuery("DELETE FROM core_meta.plugin_db_audit WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            em.createNativeQuery(
                            "DELETE FROM core_meta.plugin_cross_plugin_grant WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            em.createNativeQuery("DELETE FROM core_meta.plugin_db_role_binding WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            em.createNativeQuery("DELETE FROM core_meta.plugin_db_credential WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            for (String role : roles) {
                dropRole(role);
            }
            em.createNativeQuery("DROP SCHEMA IF EXISTS " + quote(fixture.schema()) + " CASCADE")
                    .executeUpdate();
            dropRole(fixture.schema() + "_app");
            dropRole(fixture.schema() + "_owner");
            dropRole(fixture.schema() + "_backup");
            dropRole(fixture.readerRole());
            em.createNativeQuery("DELETE FROM public.tenant_plugins WHERE tenant_id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
            em.createNativeQuery("DELETE FROM public.plugin_versions WHERE catalog_id = ?1")
                    .setParameter(1, fixture.catalogId()).executeUpdate();
            em.createNativeQuery("DELETE FROM public.plugin_catalog WHERE id = ?1")
                    .setParameter(1, fixture.catalogId()).executeUpdate();
            em.createNativeQuery("DELETE FROM public.tenants WHERE id = ?1")
                    .setParameter(1, fixture.tenantId()).executeUpdate();
        } catch (RuntimeException e) {
            LOG.warnf("Sprint 21 fixture cleanup failed for tenant %s: %s",
                    fixture.tenantId(), e.getMessage());
        }
    }

    @Transactional
    public void dropBindingRoleAndDelete(String role) {
        dropRole(role);
    }

    @Transactional
    public BindingInfo binding(UUID tenantId, String pluginKey) {
        List<?> rows = em.createNativeQuery("""
                        SELECT role_name, status, settings_status, credential_id, created_at
                          FROM core_meta.plugin_db_role_binding
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                         ORDER BY created_at DESC
                         LIMIT 1
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object[] row = (Object[]) rows.get(0);
        return new BindingInfo((String) row[0], (String) row[1], (String) row[2],
                (UUID) row[3], toInstant(row[4]));
    }

    @Transactional
    public CredentialInfo credential(UUID credentialId) {
        List<?> rows = em.createNativeQuery("""
                        SELECT id, status, role_name, generation, secret_ref, expires_at,
                               revoked_at, revoke_reason
                          FROM core_meta.plugin_db_credential
                         WHERE id = ?1
                        """)
                .setParameter(1, credentialId)
                .getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object[] row = (Object[]) rows.get(0);
        return new CredentialInfo((UUID) row[0], (String) row[1], (String) row[2],
                ((Number) row[3]).intValue(), (String) row[4],
                toInstant(row[5]), toInstant(row[6]), (String) row[7]);
    }

    @Transactional
    public int credentialCount(UUID tenantId, String pluginKey, String status) {
        Number count = (Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_db_credential
                         WHERE tenant_id = ?1 AND plugin_key = ?2 AND status = ?3
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, status)
                .getSingleResult();
        return count.intValue();
    }

    @Transactional
    public long auditCount(UUID tenantId, String pluginKey, String action) {
        Number count = (Number) em.createNativeQuery("""
                        SELECT count(*) FROM core_meta.plugin_db_audit
                         WHERE tenant_id = ?1 AND plugin_key = ?2 AND action = ?3
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, action)
                .getSingleResult();
        return count.longValue();
    }

    @Transactional
    public List<AuditRow> auditRows(UUID tenantId, String pluginKey, String action) {
        List<?> rows = em.createNativeQuery("""
                        SELECT actor, trace_id, detail::text
                          FROM core_meta.plugin_db_audit
                         WHERE tenant_id = ?1 AND plugin_key = ?2 AND action = ?3
                         ORDER BY id
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .setParameter(3, action)
                .getResultList();
        List<AuditRow> result = new java.util.ArrayList<>();
        for (Object value : rows) {
            Object[] row = (Object[]) value;
            result.add(new AuditRow((String) row[0], (String) row[1], (String) row[2]));
        }
        return result;
    }

    @Transactional
    public String dataAccessMode(UUID tenantId, String pluginKey) {
        List<?> rows = em.createNativeQuery("""
                        SELECT data_access_mode FROM public.tenant_plugins
                         WHERE tenant_id = ?1 AND plugin_key = ?2
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .getResultList();
        return rows.isEmpty() ? null : (String) rows.get(0);
    }

    @Transactional
    public void setManifest(Fixture fixture, String manifestJson) {
        em.createNativeQuery("""
                        UPDATE public.plugin_versions SET manifest = CAST(?1 AS jsonb)
                         WHERE catalog_id = ?2 AND version = '1.0.0'
                        """)
                .setParameter(1, manifestJson)
                .setParameter(2, fixture.catalogId())
                .executeUpdate();
    }

    @Transactional
    public void grantContract(Fixture fixture, String producerPlugin, String contractName,
                              String viewName) {
        em.createNativeQuery("""
                        INSERT INTO core_meta.plugin_cross_plugin_grant
                            (id, tenant_id, consumer_plugin, producer_plugin, contract_name,
                             contract_version, view_name, columns, status, granted_by)
                        VALUES (gen_random_uuid(), ?1, ?2, ?3, ?4, '1.0', ?5,
                                '[]'::jsonb, 'ACTIVE', 'test')
                        """)
                .setParameter(1, fixture.tenantId())
                .setParameter(2, fixture.pluginKey())
                .setParameter(3, producerPlugin)
                .setParameter(4, contractName)
                .setParameter(5, viewName)
                .executeUpdate();
    }

    @Transactional
    public void setStatus(Fixture fixture, String status) {
        em.createNativeQuery("""
                        UPDATE public.tenant_plugins SET status = ?1
                         WHERE tenant_id = ?2 AND plugin_key = ?3
                        """)
                .setParameter(1, status)
                .setParameter(2, fixture.tenantId())
                .setParameter(3, fixture.pluginKey())
                .executeUpdate();
    }

    @Transactional
    public boolean roleExists(String role) {
        Number count = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getSingleResult();
        return count.intValue() > 0;
    }

    @Transactional
    public Boolean roleCanLogin(String role) {
        List<?> rows = em.createNativeQuery(
                        "SELECT rolcanlogin FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getResultList();
        return rows.isEmpty() ? null : (Boolean) rows.get(0);
    }

    @Transactional
    public void setCredentialExpired(UUID credentialId) {
        em.createNativeQuery("""
                        UPDATE core_meta.plugin_db_credential
                           SET expires_at = now() - interval '1 minute'
                         WHERE id = ?1
                        """)
                .setParameter(1, credentialId).executeUpdate();
    }

    @Transactional
    public void expirePendingBinding(UUID tenantId, String pluginKey) {
        em.createNativeQuery("""
                        UPDATE core_meta.plugin_db_role_binding
                           SET created_at = now() - interval '2 hours'
                         WHERE tenant_id = ?1 AND plugin_key = ?2 AND status = 'PENDING'
                        """)
                .setParameter(1, tenantId)
                .setParameter(2, pluginKey)
                .executeUpdate();
    }

    @Transactional
    public boolean secretExists(UUID credentialId) {
        Number count = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM core_meta.plugin_db_secret WHERE credential_id = ?1")
                .setParameter(1, credentialId).getSingleResult();
        return count.intValue() > 0;
    }

    @Transactional
    public String secretCiphertext(UUID tenantId) {
        List<?> rows = em.createNativeQuery("""
                        SELECT encode(ciphertext, 'escape')
                          FROM core_meta.plugin_db_secret WHERE tenant_id = ?1
                        """)
                .setParameter(1, tenantId).getResultList();
        return rows.isEmpty() ? "" : (String) rows.get(0);
    }

    @Transactional
    public UUID createStandaloneCredential(UUID tenantId, String pluginKey, String schema) {
        UUID credentialId = UUID.randomUUID();
        em.createNativeQuery("""
                        INSERT INTO core_meta.plugin_db_credential
                            (id, tenant_id, plugin_key, role_name, schema_name, generation,
                             status, secret_ref, secret_fingerprint, expires_at, created_by)
                        VALUES (?1, ?2, ?3, ?4, ?5, 99, 'ACTIVE', ?6, ?7,
                                now() + interval '1 hour', 'test')
                        """)
                .setParameter(1, credentialId)
                .setParameter(2, tenantId)
                .setParameter(3, pluginKey)
                .setParameter(4, "pdb_" + tenantId.toString().replace("-", "").substring(0, 8)
                        + "_00000000_g00000099")
                .setParameter(5, schema)
                .setParameter(6, "plugin-db:" + credentialId)
                .setParameter(7, "0".repeat(64))
                .executeUpdate();
        return credentialId;
    }

    @Transactional
    public String roleSetting(String role, String key) {
        List<?> rows = em.createNativeQuery("""
                        SELECT coalesce(array_to_string(s.setconfig, E'\\n'), '')
                          FROM pg_db_role_setting s
                          JOIN pg_roles r ON r.oid = s.setrole
                         WHERE r.rolname = ?1
                        """)
                .setParameter(1, role).getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        for (String entry : ((String) rows.get(0)).split("\\n")) {
            int separator = entry.indexOf('=');
            if (separator > 0 && entry.substring(0, separator).equalsIgnoreCase(key)) {
                return entry.substring(separator + 1);
            }
        }
        return null;
    }

    public record BindingInfo(String roleName, String status, String settingsStatus,
                              UUID credentialId, java.time.Instant createdAt) {}

    public record AuditRow(String actor, String traceId, String detail) {}

    public record CredentialInfo(UUID id, String status, String roleName, int generation,
                                 String secretRef, java.time.Instant expiresAt,
                                 java.time.Instant revokedAt, String revokeReason) {}

    private void grantControlAdmin(String role) {
        em.createNativeQuery("GRANT " + quote(role)
                        + " TO openerp_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE")
                .executeUpdate();
    }

    private void dropRole(String role) {
        Number exists = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getSingleResult();
        if (exists.intValue() == 0) {
            return;
        }
        em.createNativeQuery("DROP OWNED BY " + quote(role) + " CASCADE").executeUpdate();
        em.createNativeQuery("DROP ROLE IF EXISTS " + quote(role)).executeUpdate();
    }

    private String readerRole(UUID tenantId) {
        return "tenant_" + tenantId.toString().replace("-", "").substring(0, 8) + "_reader";
    }

    private java.time.Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.Instant instant) {
            return instant;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof java.time.OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        throw new IllegalArgumentException("Unsupported timestamp value: " + value.getClass());
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
