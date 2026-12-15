package com.vn9melody.openerp.plugins.doctpl.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** Real framework entity for plugin-owned table {@code plg_doctpl_mail_channels}. Table/column names are
 * fixed compile-time mappings (ADR-S21-004 1.3 section 14.1.4 step 3); no manifest
 * string descriptor and no caller-supplied identifier. Schema is resolved by the
 * SPI persistence unit from the authenticated (tenant, plugin) pair. */
@Entity
@Table(name = "plg_doctpl_mail_channels")
@RegisterEntity(
    entityName = "DoctplMailChannels",
    pluginId = "document-template",
    table = "plg_doctpl_mail_channels",
    schemaPattern = "^tenant_[0-9a-f]{8}_document-template$",
    repositorySignature = "com.vn9melody.openerp.plugins.doctpl.repository.DoctplMailChannelsRepository",
    fields = {"id", "tenantId", "scopeLevel", "branchId", "createdAt", "providerType", "host", "port", "useTls", "username", "passwordEnc", "apiKeyEnc", "webhookChannelToken", "webhookSecretEnc", "webhookSecretPrevEnc", "webhookSecretRotatedAt", "webhookToleranceSeconds", "providerConfig", "supportsBounceWebhook", "senderName", "senderEmail", "status", "createdBy", "approvedBy", "updatedAt", "and"},
    publicFields = {"id", "tenantId", "scopeLevel", "branchId", "createdAt", "providerType"}
)
public class DoctplMailChannelsEntity {

    @Id
    @Column(name = "id")
    private UUID id;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "scope_level")
    private String scopeLevel;
    @Column(name = "branch_id")
    private UUID branchId;
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    @Column(name = "provider_type")
    private String providerType;
    @Column(name = "host")
    private String host;
    @Column(name = "port")
    private Integer port;
    @Column(name = "use_tls")
    private Boolean useTls;
    @Column(name = "username")
    private String username;
    @Column(name = "password_enc")
    private String passwordEnc;
    @Column(name = "api_key_enc")
    private String apiKeyEnc;
    @Column(name = "webhook_channel_token")
    private String webhookChannelToken;
    @Column(name = "webhook_secret_enc")
    private String webhookSecretEnc;
    @Column(name = "webhook_secret_prev_enc")
    private String webhookSecretPrevEnc;
    @Column(name = "webhook_secret_rotated_at")
    private java.time.Instant webhookSecretRotatedAt;
    @Column(name = "webhook_tolerance_seconds")
    private Integer webhookToleranceSeconds;
    @Column(name = "provider_config")
    @JdbcTypeCode(SqlTypes.JSON)
    private String providerConfig;
    @Column(name = "supports_bounce_webhook")
    private Boolean supportsBounceWebhook;
    @Column(name = "sender_name")
    private String senderName;
    @Column(name = "sender_email")
    private String senderEmail;
    @Column(name = "status")
    private String status;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "approved_by")
    private UUID approvedBy;
    @Column(name = "updated_at")
    private java.time.Instant updatedAt;
    @Column(name = "and")
    private String and;

    public DoctplMailChannelsEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getScopeLevel() { return scopeLevel; }
    public void setScopeLevel(String scopeLevel) { this.scopeLevel = scopeLevel; }

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public String getProviderType() { return providerType; }
    public void setProviderType(String providerType) { this.providerType = providerType; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }

    public Boolean getUseTls() { return useTls; }
    public void setUseTls(Boolean useTls) { this.useTls = useTls; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordEnc() { return passwordEnc; }
    public void setPasswordEnc(String passwordEnc) { this.passwordEnc = passwordEnc; }

    public String getApiKeyEnc() { return apiKeyEnc; }
    public void setApiKeyEnc(String apiKeyEnc) { this.apiKeyEnc = apiKeyEnc; }

    public String getWebhookChannelToken() { return webhookChannelToken; }
    public void setWebhookChannelToken(String webhookChannelToken) { this.webhookChannelToken = webhookChannelToken; }

    public String getWebhookSecretEnc() { return webhookSecretEnc; }
    public void setWebhookSecretEnc(String webhookSecretEnc) { this.webhookSecretEnc = webhookSecretEnc; }

    public String getWebhookSecretPrevEnc() { return webhookSecretPrevEnc; }
    public void setWebhookSecretPrevEnc(String webhookSecretPrevEnc) { this.webhookSecretPrevEnc = webhookSecretPrevEnc; }

    public java.time.Instant getWebhookSecretRotatedAt() { return webhookSecretRotatedAt; }
    public void setWebhookSecretRotatedAt(java.time.Instant webhookSecretRotatedAt) { this.webhookSecretRotatedAt = webhookSecretRotatedAt; }

    public Integer getWebhookToleranceSeconds() { return webhookToleranceSeconds; }
    public void setWebhookToleranceSeconds(Integer webhookToleranceSeconds) { this.webhookToleranceSeconds = webhookToleranceSeconds; }

    public String getProviderConfig() { return providerConfig; }
    public void setProviderConfig(String providerConfig) { this.providerConfig = providerConfig; }

    public Boolean getSupportsBounceWebhook() { return supportsBounceWebhook; }
    public void setSupportsBounceWebhook(Boolean supportsBounceWebhook) { this.supportsBounceWebhook = supportsBounceWebhook; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID approvedBy) { this.approvedBy = approvedBy; }

    public java.time.Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.time.Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getAnd() { return and; }
    public void setAnd(String and) { this.and = and; }
}
