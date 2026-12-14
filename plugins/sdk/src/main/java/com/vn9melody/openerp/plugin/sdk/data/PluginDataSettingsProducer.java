package com.vn9melody.openerp.plugin.sdk.data;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Produces the immutable data-plane settings from MicroProfile Config.
 *
 * <p>SDK keys use the {@code plugin.data.*} prefix (DES-API-S21-001 section
 * 15); the Core control plane uses {@code openerp.plugin.db.*} and is never
 * read by the plugin runtime. No credential is configured statically.
 */
@ApplicationScoped
public class PluginDataSettingsProducer {

    @ConfigProperty(name = "plugin.data.mode", defaultValue = "GATEWAY")
    String mode;

    @ConfigProperty(name = "plugin.data.direct-enabled", defaultValue = "false")
    boolean directEnabled;

    @ConfigProperty(name = "plugin.key", defaultValue = "catalog")
    String pluginKey;

    @ConfigProperty(name = "plugin.data.control-url")
    Optional<String> controlUrl;

    /** DES-API-S21-001 section 15 names; used when present, otherwise plugin.data.* is kept. */
    @ConfigProperty(name = "plugin.db.control-url")
    Optional<String> dbControlUrl;

    @ConfigProperty(name = "plugin.core.internal-url")
    Optional<String> coreInternalUrl;

    @ConfigProperty(name = "plugin.data.contract-version", defaultValue = "1.0")
    String contractVersion;

    @ConfigProperty(name = "plugin.db.contract-version")
    Optional<String> dbContractVersion;

    @ConfigProperty(name = "plugin.data.service-token")
    Optional<String> serviceToken;

    @ConfigProperty(name = "plugin.data.request-timeout-ms", defaultValue = "2000")
    int requestTimeoutMs;

    @ConfigProperty(name = "plugin.db.request-timeout-ms")
    Optional<Integer> dbRequestTimeoutMs;

    @ConfigProperty(name = "plugin.data.pool.max-size", defaultValue = "5")
    int poolMaxSize;

    @ConfigProperty(name = "plugin.db.pool.max-size")
    Optional<Integer> dbPoolMaxSize;

    @ConfigProperty(name = "plugin.data.statement-timeout-ms", defaultValue = "3000")
    int statementTimeoutMs;

    @ConfigProperty(name = "plugin.db.statement-timeout-ms")
    Optional<Integer> dbStatementTimeoutMs;

    @ConfigProperty(name = "plugin.data.read-after-write-window-ms", defaultValue = "2000")
    int readAfterWriteWindowMs;

    @ConfigProperty(name = "plugin.db.read-after-write-window-ms")
    Optional<Integer> dbReadAfterWriteWindowMs;

    @ConfigProperty(name = "plugin.data.strict-replica", defaultValue = "false")
    boolean strictReplica;

    /**
     * Core global kill switch for in-process runtime. When set to false it
     * forces GATEWAY even if the plugin enables direct mode; absent keeps the
     * plugin-local {@code plugin.data.direct-enabled} value.
     */
    @ConfigProperty(name = "openerp.plugin.db.direct-enabled")
    Optional<Boolean> coreDirectEnabled;

    @ConfigProperty(name = "plugin.data.pool.idle-timeout-ms", defaultValue = "60000")
    long poolIdleTimeoutMs;

    @ConfigProperty(name = "plugin.data.pool.max-lifetime-ms", defaultValue = "600000")
    long poolMaxLifetimeMs;

    @ConfigProperty(name = "plugin.data.credential-expiry-skew-ms", defaultValue = "30000")
    long credentialExpirySkewMs;

    @ConfigProperty(name = "plugin.data.connection-timeout-ms", defaultValue = "5000")
    long connectionTimeoutMs;

    @ConfigProperty(name = "plugin.data.health.stale-after-seconds", defaultValue = "180")
    int staleAfterSeconds;

    @ConfigProperty(name = "plugin.data.health.report-enabled", defaultValue = "false")
    boolean healthReportEnabled;

    @ConfigProperty(name = "openerp.plugin.db.health.report-interval-seconds")
    Optional<Integer> openerpHealthReportIntervalSeconds;

    @ConfigProperty(name = "plugin.data.health.report-interval-seconds", defaultValue = "60")
    int healthReportIntervalSeconds;

    @ConfigProperty(name = "plugin.data.health.report-timeout-ms", defaultValue = "2000")
    int healthReportTimeoutMs;

    @ConfigProperty(name = "plugin.data.backup.pg-tool-mode", defaultValue = "LOCAL")
    String backupPgToolMode;

    @ConfigProperty(name = "plugin.data.backup.docker-container", defaultValue = "openerp-postgres-primary")
    String backupDockerContainer;

    @ConfigProperty(name = "plugin.data.backup.pg-dump-binary", defaultValue = "pg_dump")
    String backupPgDumpBinary;

    @ConfigProperty(name = "plugin.data.backup.pg-restore-binary", defaultValue = "pg_restore")
    String backupPgRestoreBinary;

    @ConfigProperty(name = "plugin.data.backup.tool-timeout-seconds", defaultValue = "300")
    int backupToolTimeoutSeconds;

    @ConfigProperty(name = "plugin.data.backup.s3.endpoint")
    Optional<String> backupS3Endpoint;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.endpoint")
    Optional<String> openerpBackupS3Endpoint;

    @ConfigProperty(name = "plugin.data.backup.s3.region", defaultValue = "us-east-1")
    String backupS3Region;

    @ConfigProperty(name = "plugin.data.backup.s3.bucket", defaultValue = "openerp-plugin-backups")
    String backupS3Bucket;

    @ConfigProperty(name = "plugin.data.backup.s3.access-key")
    Optional<String> backupS3AccessKey;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.access-key")
    Optional<String> openerpBackupS3AccessKey;

    @ConfigProperty(name = "plugin.data.backup.s3.secret-key")
    Optional<String> backupS3SecretKey;

    @ConfigProperty(name = "openerp.plugin.db.backup.s3.secret-key")
    Optional<String> openerpBackupS3SecretKey;

    @ConfigProperty(name = "plugin.data.backup.s3.path-style", defaultValue = "true")
    boolean backupS3PathStyle;

    @ConfigProperty(name = "plugin.data.backup.s3.timeout-ms", defaultValue = "10000")
    long backupS3TimeoutMs;

    @ConfigProperty(name = "plugin.tenant-id")
    Optional<String> tenantId;

    @Produces
    @Singleton
    public PluginDataSettings settings() {
        PluginDataSettings settings = PluginDataSettings.defaults()
                .mode(mode)
                .directEnabled(coreDirectEnabled.orElse(directEnabled))
                .pluginKey(pluginKey)
                .controlUrl(dbControlUrl.or(() -> controlUrl).or(() -> coreInternalUrl).orElse(null))
                .serviceToken(serviceToken.orElse(null))
                .contractVersion(dbContractVersion.orElse(contractVersion))
                .requestTimeoutMs(dbRequestTimeoutMs.orElse(requestTimeoutMs))
                .poolMaxSize(dbPoolMaxSize.orElse(poolMaxSize))
                .statementTimeoutMs(dbStatementTimeoutMs.orElse(statementTimeoutMs))
                .readAfterWriteWindowMs(dbReadAfterWriteWindowMs.orElse(readAfterWriteWindowMs))
                .strictReplica(strictReplica)
                .poolIdleTimeoutMs(poolIdleTimeoutMs)
                .poolMaxLifetimeMs(poolMaxLifetimeMs)
                .credentialExpirySkewMs(credentialExpirySkewMs)
                .connectionTimeoutMs(connectionTimeoutMs)
                .staleAfterSeconds(staleAfterSeconds)
                .healthReportEnabled(healthReportEnabled)
                .healthReportIntervalSeconds(openerpHealthReportIntervalSeconds.orElse(healthReportIntervalSeconds))
                .healthReportTimeoutMs(healthReportTimeoutMs)
                .backupPgToolMode(backupPgToolMode)
                .backupDockerContainer(backupDockerContainer)
                .backupPgDumpBinary(backupPgDumpBinary)
                .backupPgRestoreBinary(backupPgRestoreBinary)
                .backupToolTimeoutSeconds(backupToolTimeoutSeconds)
                .backupS3Endpoint(backupS3Endpoint.or(() -> openerpBackupS3Endpoint).orElse(null))
                .backupS3Region(backupS3Region)
                .backupS3Bucket(backupS3Bucket)
                .backupS3AccessKey(backupS3AccessKey.or(() -> openerpBackupS3AccessKey).orElse(null))
                .backupS3SecretKey(backupS3SecretKey.or(() -> openerpBackupS3SecretKey).orElse(null))
                .backupS3PathStyle(backupS3PathStyle)
                .backupS3TimeoutMs(backupS3TimeoutMs);
        tenantId.filter(value -> !value.isBlank()).ifPresent(value -> {
            try {
                settings.tenantId(UUID.fromString(value.trim()));
            } catch (IllegalArgumentException ignored) {
                // A malformed startup override must not crash the plugin; the
                // request-scoped TenantContext remains the primary source.
            }
        });
        return settings;
    }
}
