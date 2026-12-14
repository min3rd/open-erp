package com.vn9melody.openerp.plugin.sdk.data;

import java.util.Locale;
import java.util.UUID;

/**
 * Resolved SDK data-plane configuration. Values come from
 * {@code plugin.data.*} / {@code plugin.key} (DES-API-S21-001 section 15) and
 * are produced once by {@link PluginDataSettingsProducer}. The class is
 * mutable only through fluent setters so tests can build a deterministic
 * configuration without a Quarkus runtime.
 */
public final class PluginDataSettings {

    private PluginDataAccessMode mode = PluginDataAccessMode.GATEWAY;
    private boolean directEnabled;
    private String pluginKey = "catalog";
    private String controlUrl;
    private String serviceToken;
    private String contractVersion = "1.0";
    private int requestTimeoutMs = 2000;
    private int poolMaxSize = 5;
    private int statementTimeoutMs = 3000;
    private int readAfterWriteWindowMs = 2000;
    private boolean strictReplica;
    private long poolIdleTimeoutMs = 60_000L;
    private long poolMaxLifetimeMs = 600_000L;
    private long credentialExpirySkewMs = 30_000L;
    private long connectionTimeoutMs = 5_000L;
    private int staleAfterSeconds = 180;
    private UUID tenantId;
    private boolean healthReportEnabled;
    private int healthReportIntervalSeconds = 60;
    private int healthReportTimeoutMs = 2000;
    private String backupPgToolMode = "LOCAL";
    private String backupDockerContainer = "openerp-postgres-primary";
    private String backupPgDumpBinary = "pg_dump";
    private String backupPgRestoreBinary = "pg_restore";
    private int backupToolTimeoutSeconds = 300;
    private int backupExpectedPgMajorVersion = 16;
    private String backupS3Endpoint;
    private String backupS3Region = "us-east-1";
    private String backupS3Bucket = "openerp-plugin-backups";
    private String backupS3AccessKey;
    private String backupS3SecretKey;
    private boolean backupS3PathStyle = true;
    private long backupS3TimeoutMs = 10_000L;
    private int roleReadyMaxAttempts = 1;
    private long roleReadyBackoffMs = 250L;

    public static PluginDataSettings defaults() {
        return new PluginDataSettings();
    }

    public PluginDataAccessMode mode() {
        return mode;
    }

    public boolean directEnabled() {
        return directEnabled;
    }

    public String pluginKey() {
        return pluginKey;
    }

    public String controlUrl() {
        return controlUrl;
    }

    public String serviceToken() {
        return serviceToken;
    }

    public String contractVersion() {
        return contractVersion;
    }

    public int requestTimeoutMs() {
        return requestTimeoutMs;
    }

    public int poolMaxSize() {
        return poolMaxSize;
    }

    public int statementTimeoutMs() {
        return statementTimeoutMs;
    }

    public int readAfterWriteWindowMs() {
        return readAfterWriteWindowMs;
    }

    public boolean strictReplica() {
        return strictReplica;
    }

    public long poolIdleTimeoutMs() {
        return poolIdleTimeoutMs;
    }

    public long poolMaxLifetimeMs() {
        return poolMaxLifetimeMs;
    }

    public long credentialExpirySkewMs() {
        return credentialExpirySkewMs;
    }

    public long connectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public int staleAfterSeconds() {
        return staleAfterSeconds;
    }

    public UUID tenantId() {
        return tenantId;
    }

    public PluginDataSettings mode(PluginDataAccessMode value) {
        this.mode = value == null ? PluginDataAccessMode.GATEWAY : value;
        return this;
    }

    /** Parses the raw {@code plugin.data.mode} value; invalid input fails safe to GATEWAY. */
    public PluginDataSettings mode(String value) {
        if (value == null || value.isBlank()) {
            this.mode = PluginDataAccessMode.GATEWAY;
            return this;
        }
        try {
            this.mode = PluginDataAccessMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            this.mode = PluginDataAccessMode.GATEWAY;
        }
        return this;
    }

    public PluginDataSettings directEnabled(boolean value) {
        this.directEnabled = value;
        return this;
    }

    public PluginDataSettings pluginKey(String value) {
        this.pluginKey = value;
        return this;
    }

    public PluginDataSettings controlUrl(String value) {
        this.controlUrl = value;
        return this;
    }

    public PluginDataSettings serviceToken(String value) {
        this.serviceToken = value;
        return this;
    }

    public PluginDataSettings contractVersion(String value) {
        this.contractVersion = value;
        return this;
    }

    public PluginDataSettings requestTimeoutMs(int value) {
        this.requestTimeoutMs = value;
        return this;
    }

    public PluginDataSettings poolMaxSize(int value) {
        this.poolMaxSize = value;
        return this;
    }

    public PluginDataSettings statementTimeoutMs(int value) {
        this.statementTimeoutMs = value;
        return this;
    }

    public PluginDataSettings readAfterWriteWindowMs(int value) {
        this.readAfterWriteWindowMs = value;
        return this;
    }

    public PluginDataSettings strictReplica(boolean value) {
        this.strictReplica = value;
        return this;
    }

    public PluginDataSettings poolIdleTimeoutMs(long value) {
        this.poolIdleTimeoutMs = value;
        return this;
    }

    public PluginDataSettings poolMaxLifetimeMs(long value) {
        this.poolMaxLifetimeMs = value;
        return this;
    }

    public PluginDataSettings credentialExpirySkewMs(long value) {
        this.credentialExpirySkewMs = value;
        return this;
    }

    public PluginDataSettings connectionTimeoutMs(long value) {
        this.connectionTimeoutMs = value;
        return this;
    }

    public PluginDataSettings staleAfterSeconds(int value) {
        this.staleAfterSeconds = value;
        return this;
    }

    public PluginDataSettings tenantId(UUID value) {
        this.tenantId = value;
        return this;
    }

    public boolean healthReportEnabled() {
        return healthReportEnabled;
    }

    public int healthReportIntervalSeconds() {
        return healthReportIntervalSeconds;
    }

    public int healthReportTimeoutMs() {
        return healthReportTimeoutMs;
    }

    public String backupPgToolMode() {
        return backupPgToolMode;
    }

    public String backupDockerContainer() {
        return backupDockerContainer;
    }

    public String backupPgDumpBinary() {
        return backupPgDumpBinary;
    }

    public String backupPgRestoreBinary() {
        return backupPgRestoreBinary;
    }

    public int backupToolTimeoutSeconds() {
        return backupToolTimeoutSeconds;
    }

    public int backupExpectedPgMajorVersion() {
        return backupExpectedPgMajorVersion;
    }

    public String backupS3Endpoint() {
        return backupS3Endpoint;
    }

    public String backupS3Region() {
        return backupS3Region;
    }

    public String backupS3Bucket() {
        return backupS3Bucket;
    }

    public String backupS3AccessKey() {
        return backupS3AccessKey;
    }

    public String backupS3SecretKey() {
        return backupS3SecretKey;
    }

    public boolean backupS3PathStyle() {
        return backupS3PathStyle;
    }

    public long backupS3TimeoutMs() {
        return backupS3TimeoutMs;
    }

    public int roleReadyMaxAttempts() {
        return roleReadyMaxAttempts;
    }

    public long roleReadyBackoffMs() {
        return roleReadyBackoffMs;
    }

    public PluginDataSettings healthReportEnabled(boolean value) {
        this.healthReportEnabled = value;
        return this;
    }

    public PluginDataSettings healthReportIntervalSeconds(int value) {
        this.healthReportIntervalSeconds = Math.max(1, value);
        return this;
    }

    public PluginDataSettings healthReportTimeoutMs(int value) {
        this.healthReportTimeoutMs = Math.max(250, value);
        return this;
    }

    public PluginDataSettings backupPgToolMode(String value) {
        this.backupPgToolMode = (value == null || value.isBlank()) ? "LOCAL" : value.trim().toUpperCase(Locale.ROOT);
        return this;
    }

    public PluginDataSettings backupDockerContainer(String value) {
        this.backupDockerContainer = (value == null || value.isBlank()) ? "openerp-postgres-primary" : value.trim();
        return this;
    }

    public PluginDataSettings backupPgDumpBinary(String value) {
        this.backupPgDumpBinary = (value == null || value.isBlank()) ? "pg_dump" : value.trim();
        return this;
    }

    public PluginDataSettings backupPgRestoreBinary(String value) {
        this.backupPgRestoreBinary = (value == null || value.isBlank()) ? "pg_restore" : value.trim();
        return this;
    }

    public PluginDataSettings backupToolTimeoutSeconds(int value) {
        this.backupToolTimeoutSeconds = Math.max(5, value);
        return this;
    }

    public PluginDataSettings backupExpectedPgMajorVersion(int value) {
        this.backupExpectedPgMajorVersion = Math.max(1, value);
        return this;
    }

    public PluginDataSettings backupS3Endpoint(String value) {
        this.backupS3Endpoint = value;
        return this;
    }

    public PluginDataSettings backupS3Region(String value) {
        this.backupS3Region = (value == null || value.isBlank()) ? "us-east-1" : value.trim();
        return this;
    }

    public PluginDataSettings backupS3Bucket(String value) {
        this.backupS3Bucket = (value == null || value.isBlank()) ? "openerp-plugin-backups" : value.trim();
        return this;
    }

    public PluginDataSettings backupS3AccessKey(String value) {
        this.backupS3AccessKey = value;
        return this;
    }

    public PluginDataSettings backupS3SecretKey(String value) {
        this.backupS3SecretKey = value;
        return this;
    }

    public PluginDataSettings backupS3PathStyle(boolean value) {
        this.backupS3PathStyle = value;
        return this;
    }

    public PluginDataSettings backupS3TimeoutMs(long value) {
        this.backupS3TimeoutMs = Math.max(500L, value);
        return this;
    }

    public PluginDataSettings roleReadyMaxAttempts(int value) {
        this.roleReadyMaxAttempts = Math.max(1, value);
        return this;
    }

    public PluginDataSettings roleReadyBackoffMs(long value) {
        this.roleReadyBackoffMs = Math.max(10L, value);
        return this;
    }
}
