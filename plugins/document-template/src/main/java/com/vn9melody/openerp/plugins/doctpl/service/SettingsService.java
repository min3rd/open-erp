package com.vn9melody.openerp.plugins.doctpl.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.MailProviderType;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateScopeLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.TenantSodMode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/** Mail channel/provider webhooks, tenant SoD policy, brand assets and runtime params. */
@ApplicationScoped
public class SettingsService {

    private static final Logger LOG = Logger.getLogger(SettingsService.class);

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    SecretCipher cipher;

    @Inject
    BlobStore blobStore;

    @ConfigProperty(name = "doctpl.frontend.url", defaultValue = "https://openerp.9ms.io.vn")
    String frontendUrl;

    @ConfigProperty(name = "doctpl.sod.active-approver-count", defaultValue = "1")
    int activeApproverCount;

    // ---------------------------------------------------------- mail channels

    public List<DocumentTemplateDtos.MailChannelDto> mailChannels() {
        return query("doctpl.channel.list", Map.of("size", 200)).rows().stream()
                .map(this::channelDto).toList();
    }

    public DocumentTemplateDtos.MailChannelDto saveMailChannel(UUID id,
            DocumentTemplateDtos.MailChannelRequest request) {
        if (request == null || request.providerType() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST, "provider_type is required");
        }
        if (request.senderName() == null || request.senderName().isBlank()
                || request.senderEmail() == null || request.senderEmail().isBlank()) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "sender_name and sender_email are required");
        }
        MailProviderType provider = request.providerType();
        if (provider == MailProviderType.SMTP
                && (request.host() == null || request.host().isBlank()
                || request.username() == null || request.username().isBlank())) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "SMTP channels require host and username");
        }
        boolean webhookProvider = switch (provider) {
            case SENDGRID, AWS_SES, MAILGUN, POSTMARK -> true;
            default -> false;
        };
        String webhookToken = webhookProvider
                ? "wh_" + UUID.randomUUID().toString().replace("-", "") : null;
        String webhookSecret = webhookProvider
                ? (request.webhookSecret() == null || request.webhookSecret().isBlank()
                ? UUID.randomUUID().toString() : request.webhookSecret()) : null;
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("scope_level", (request.scopeLevel() == null
                ? TemplateScopeLevel.TENANT : request.scopeLevel()).name());
        params.put("branch_id", request.scopeLevel() == TemplateScopeLevel.BRANCH ? request.branchId() : null);
        params.put("provider_type", provider.name());
        params.put("host", request.host());
        params.put("port", request.port());
        params.put("use_tls", request.useTls() == null ? true : request.useTls());
        params.put("username", request.username());
        params.put("password_enc", cipher.encrypt(request.password()));
        params.put("api_key_enc", cipher.encrypt(request.apiKey()));
        params.put("webhook_channel_token", webhookToken);
        params.put("webhook_secret_enc", cipher.encrypt(webhookSecret));
        params.put("webhook_tolerance_seconds", 300);
        params.put("provider_config", "{}");
        params.put("supports_bounce_webhook", webhookProvider);
        params.put("sender_name", request.senderName());
        params.put("sender_email", request.senderEmail());
        params.put("status", "ACTIVE");
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        UUID channelId = id;
        if (channelId == null) {
            var row = write("doctpl.channel.insert", params).first();
            channelId = Rows.uuid(row, "id");
        } else {
            params.put("id", channelId);
            write("doctpl.channel.update", params);
        }
        return channelDto(loadChannel(channelId));
    }

    private Map<String, Object> loadChannel(UUID id) {
        var rows = query("doctpl.channel.get", Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.CHANNEL_NOT_FOUND, "Mail channel was not found");
        }
        return rows.get(0);
    }

    private DocumentTemplateDtos.MailChannelDto channelDto(Map<String, Object> row) {
        String token = Rows.str(row, "webhook_channel_token");
        String webhookUrl = token == null ? null
                : frontendUrl.replaceAll("/$", "") + "/api/v1/public/document-mail-webhooks/" + token;
        return new DocumentTemplateDtos.MailChannelDto(Rows.uuid(row, "id"),
                TemplateScopeLevel.valueOf(Rows.str(row, "scope_level")),
                Rows.uuid(row, "branch_id"),
                MailProviderType.valueOf(Rows.str(row, "provider_type")), webhookUrl,
                Rows.bool(row, "supports_bounce_webhook", false),
                Rows.str(row, "webhook_secret_enc") != null,
                Rows.str(row, "sender_name"), Rows.str(row, "sender_email"), Rows.str(row, "status"),
                Rows.time(row, "updated_at"));
    }

    // ------------------------------------------------------------- SoD policy

    public DocumentTemplateDtos.TenantPolicyDto policy() {
        var rows = query("doctpl.policy.list", Map.of("size", 1)).rows();
        if (rows.isEmpty()) {
            return new DocumentTemplateDtos.TenantPolicyDto(TenantSodMode.ENFORCED,
                    activeApproverCount, activeApproverCount < 2, null, false, null);
        }
        Map<String, Object> row = rows.get(0);
        return new DocumentTemplateDtos.TenantPolicyDto(
                TenantSodMode.valueOf(Rows.str(row, "sod_mode")), activeApproverCount,
                activeApproverCount < 2, Rows.str(row, "sod_relaxed_reason"),
                Rows.bool(row, "mask_public_verify", false), Rows.time(row, "updated_at"));
    }

    public DocumentTemplateDtos.TenantPolicyDto updatePolicy(DocumentTemplateDtos.UpdateTenantPolicyRequest request) {
        if (request == null || request.sodMode() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST, "sod_mode is required");
        }
        if (request.sodMode() == TenantSodMode.RELAXED_SINGLE_APPROVER) {
            if (activeApproverCount >= 2) {
                throw new ApiException(403, DocumentTemplateErrorCode.SOD_RELAX_DENIED_MULTI_APPROVER,
                        "Cannot relax SoD while the tenant has two or more active approvers");
            }
            if (request.reason() == null || request.reason().trim().length() < 10) {
                throw new ApiException(422, DocumentTemplateErrorCode.REASON_TOO_SHORT,
                        "A reason of at least 10 characters is required");
            }
        }
        var rows = query("doctpl.policy.list", Map.of("size", 1)).rows();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sod_mode", request.sodMode().name());
        params.put("sod_relaxed_reason", request.reason());
        params.put("mask_public_verify", request.maskPublicVerify() == null ? false : request.maskPublicVerify());
        params.put("default_watermark_policy", "{}");
        params.put("updated_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        if (rows.isEmpty()) {
            write("doctpl.policy.insert", params);
        } else {
            params.put("id", Rows.uuid(rows.get(0), "id"));
            write("doctpl.policy.update", params);
        }
        try {
            Map<String, Object> log = new LinkedHashMap<>();
            log.put("target_type", "TENANT_POLICY");
            log.put("target_id", Rows.uuid(rows.isEmpty() ? Map.of() : rows.get(0), "id") == null
                    ? UUID.fromString("00000000-0000-0000-0000-000000000000")
                    : Rows.uuid(rows.get(0), "id"));
            log.put("action", request.sodMode() == TenantSodMode.RELAXED_SINGLE_APPROVER ? "SOD_RELAXED" : "SOD_ENFORCED");
            log.put("maker_user_id", context.userId());
            log.put("comment", request.reason());
            write("doctpl.approval.insert", log);
        } catch (Exception ignored) {
            // policy update is authoritative
        }
        return policy();
    }

    // ------------------------------------------------------------ brand assets

    public List<DocumentTemplateDtos.BrandAssetDto> brandAssets() {
        return query("doctpl.brand.list", Map.of("size", 200)).rows().stream()
                .map(this::assetDto).toList();
    }

    public DocumentTemplateDtos.BrandAssetDto uploadBrandAsset(String assetType, String scopeLevel,
            UUID branchId, String name, String contentType, byte[] bytes) {
        String type = assetType == null ? "" : assetType.toUpperCase(Locale.ROOT);
        if (!List.of("LOGO", "STAMP", "SIGNATURE").contains(type)) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_ASSET_TYPE,
                    "asset_type must be LOGO, STAMP or SIGNATURE");
        }
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_ASSET_TYPE, "Asset file is empty");
        }
        String extension = contentType != null && contentType.contains("svg") ? "svg" : "png";
        BlobStore.StoredBlob blob = blobStore.store(bytes, extension);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("scope_level", scopeLevel == null ? "TENANT" : scopeLevel);
        params.put("branch_id", branchId);
        params.put("asset_type", type);
        params.put("name", name == null || name.isBlank() ? type : name);
        params.put("storage_key", blob.storageKey());
        params.put("sha256_hash", blob.sha256());
        params.put("mime_type", contentType == null ? "image/png" : contentType);
        params.put("status", "ACTIVE");
        params.put("created_by", context.userId());
        var row = write("doctpl.brand.insert", params).first();
        UUID assetId = Rows.uuid(row, "id");
        return brandAssets().stream().filter(asset -> asset.id().equals(assetId))
                .findFirst().orElse(new DocumentTemplateDtos.BrandAssetDto(assetId,
                        TemplateScopeLevel.valueOf(String.valueOf(params.get("scope_level"))), branchId,
                        type, String.valueOf(params.get("name")), blob.sha256(),
                        String.valueOf(params.get("mime_type")), "ACTIVE", null, OffsetDateTime.now()));
    }

    private DocumentTemplateDtos.BrandAssetDto assetDto(Map<String, Object> row) {
        UUID id = Rows.uuid(row, "id");
        String signed = null;
        try {
            signed = blobStore.signedUrl(id, Rows.str(row, "storage_key"), false).url();
        } catch (Exception ignored) {
            // asset URL is optional in the list
        }
        return new DocumentTemplateDtos.BrandAssetDto(id,
                TemplateScopeLevel.valueOf(Rows.str(row, "scope_level")), Rows.uuid(row, "branch_id"),
                Rows.str(row, "asset_type"), Rows.str(row, "name"), Rows.str(row, "sha256_hash"),
                Rows.str(row, "mime_type"), Rows.str(row, "status"), signed, Rows.time(row, "created_at"));
    }

    // --------------------------------------------------------- runtime params

    public List<DocumentTemplateDtos.RuntimeParamBindingDto> paramBindings() {
        return query("doctpl.param.list", Map.of("size", 200)).rows().stream()
                .map(this::paramDto).toList();
    }

    public DocumentTemplateDtos.RuntimeParamBindingDto saveParamBinding(
            DocumentTemplateDtos.RuntimeParamBindingRequest request) {
        if (request == null || request.templateCode() == null || request.formId() == null
                || request.entityType() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "template_code, entity_type and form_id are required");
        }
        TemplateScopeLevel scope = request.scopeLevel() == null
                ? TemplateScopeLevel.TENANT : request.scopeLevel();
        if (scope == TemplateScopeLevel.BRANCH && request.branchId() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.BRANCH_REQUIRED,
                    "branch_id is required for BRANCH bindings");
        }
        var existing = paramBindings().stream()
                .filter(item -> item.templateCode().equals(request.templateCode())
                        && item.entityType().equals(request.entityType())
                        && item.scopeLevel() == scope
                        && java.util.Objects.equals(item.branchId(), request.branchId()))
                .findFirst();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_code", request.templateCode());
        params.put("entity_type", request.entityType());
        params.put("scope_level", scope.name());
        params.put("branch_id", request.branchId());
        params.put("form_id", request.formId());
        params.put("pinned_form_version", request.pinnedFormVersion());
        params.put("system_locked_fields", request.systemLockedFields() == null
                ? "[]" : request.systemLockedFields().toString());
        params.put("is_active", request.active() == null ? true : request.active());
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        UUID id;
        if (existing.isPresent()) {
            id = existing.get().id();
            params.put("id", id);
            write("doctpl.param.update", params);
        } else {
            var row = write("doctpl.param.insert", params).first();
            id = Rows.uuid(row, "id");
        }
        UUID finalId = id;
        return paramBindings().stream().filter(item -> item.id().equals(finalId)).findFirst()
                .orElse(new DocumentTemplateDtos.RuntimeParamBindingDto(id, request.templateCode(),
                        request.entityType(), scope, request.branchId(), request.formId(),
                        request.pinnedFormVersion(), request.systemLockedFields(), true, OffsetDateTime.now()));
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateSqlBuilder.buildOrNull(queryId, params, context), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateSqlBuilder.buildOrNull(queryId, params, context), params);
    }

    private DocumentTemplateDtos.RuntimeParamBindingDto paramDto(Map<String, Object> row) {
        return new DocumentTemplateDtos.RuntimeParamBindingDto(Rows.uuid(row, "id"),
                Rows.str(row, "template_code"), Rows.str(row, "entity_type"),
                TemplateScopeLevel.valueOf(Rows.str(row, "scope_level")), Rows.uuid(row, "branch_id"),
                Rows.uuid(row, "form_id"),
                Rows.integer(row, "pinned_form_version", 0) == 0 ? null
                        : Rows.integer(row, "pinned_form_version", 0),
                Rows.json(row, "system_locked_fields"), Rows.bool(row, "is_active", true),
                Rows.time(row, "updated_at"));
    }
}
