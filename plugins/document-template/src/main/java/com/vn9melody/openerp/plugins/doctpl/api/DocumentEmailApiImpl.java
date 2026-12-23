package com.vn9melody.openerp.plugins.doctpl.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.service.EmailService;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import com.vn9melody.openerp.plugins.doctpl.service.Rows;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateRegistryService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * CDI implementation of {@link DocumentEmailApi} (Sprint 14 / ADR-S14-002 §3).
 * Resolves the template email draft through the existing {@code EmailService}
 * preview/send pipeline and relies on {@code EmailService} for the idempotent
 * email log and the {@code doctpl.email.sent} outbox event.
 */
@ApplicationScoped
public class DocumentEmailApiImpl implements DocumentEmailApi {

    private static final String MODULE_KEY = "document-template";

    @Inject
    EmailService emails;

    @Inject
    OutputService outputs;

    @Inject
    TemplateRegistryService registry;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    @Transactional
    public EmailResult send(SendEmailCommand command) {
        requireActive();
        requireTenant();
        if (command == null || command.entityType() == null || command.entityType().isBlank()) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "entity_type is required");
        }
        if (command.recordId() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "record_id is required");
        }
        if (command.to() == null || command.to().isEmpty()) {
            throw new ApiException(400, DocumentTemplateErrorCode.EMAIL_RECIPIENT_INVALID,
                    "At least one recipient is required");
        }

        UUID templateId = command.templateId();
        if (command.snapshotId() != null) {
            Map<String, Object> snapshot = outputs.findSnapshotRow(command.snapshotId());
            if (snapshot == null) {
                throw new ApiException(404, DocumentTemplateErrorCode.SNAPSHOT_NOT_FOUND,
                        "Output snapshot was not found");
            }
            if (templateId == null) {
                templateId = Rows.uuid(snapshot, "template_id");
            }
        }
        if (templateId == null) {
            String templateCode = command.templateCode() == null || command.templateCode().isBlank()
                    ? null : command.templateCode().trim();
            templateId = registry.resolve(command.entityType(), templateCode, null,
                    command.language()).templateId();
        }

        JsonNode runtimeParams = runtimeParamsNode(command.runtimeParams());
        DocumentTemplateDtos.EmailDraftPreviewDto preview = emails.preview(
                new DocumentTemplateDtos.EmailPreviewRequest(command.entityType(), command.recordId(),
                        templateId, command.language(), runtimeParams));
        DocumentTemplateDtos.EmailLogDto log = emails.send(
                new DocumentTemplateDtos.SendEmailRequest(command.entityType(), command.recordId(),
                        templateId, command.snapshotId(), command.to(), command.cc(), command.bcc(),
                        preview.subject(), preview.bodyHtml(), List.of(), command.idempotencyKey(),
                        runtimeParams));
        return new EmailResult(log.emailLogId(),
                log.status() == null ? null : log.status().name(), log.subject(),
                log.createdAt() == null ? null : log.createdAt().toInstant());
    }

    private JsonNode runtimeParamsNode(Map<String, Object> runtimeParams) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        if (runtimeParams != null) {
            runtimeParams.forEach((key, value) -> {
                if (key == null || key.isBlank() || value == null) {
                    return;
                }
                node.set(key, Json.MAPPER.valueToTree(value));
            });
        }
        return node;
    }

    private void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(ResponseKey.MODULE.getKey(), MODULE_KEY));
        }
    }

    private void requireTenant() {
        if (context == null || context.tenantId() == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
    }
}
