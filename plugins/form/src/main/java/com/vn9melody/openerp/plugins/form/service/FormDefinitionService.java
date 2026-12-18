package com.vn9melody.openerp.plugins.form.service;

import com.vn9melody.openerp.plugins.form.repository.FormOperation;
import com.vn9melody.openerp.plugins.form.repository.FormRepository;
import com.vn9melody.openerp.plugins.form.repository.TypedPage;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.api.FormErrorCode;
import com.vn9melody.openerp.plugins.form.dto.FormDefinitionDto;
import com.vn9melody.openerp.plugins.form.dto.SaveFormRequest;
import com.vn9melody.openerp.plugins.form.engine.FormDocumentValidator;
import com.vn9melody.openerp.plugins.form.model.FormDefinition;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@ApplicationScoped
public class FormDefinitionService {

    private final FormDocumentValidator validator = new FormDocumentValidator();

    @Inject
    FormRepository repository;

    @Inject
    TenantContext context;

    public List<FormDefinitionDto> list() {
        return query(FormOperation.FORM_LIST, Map.of()).rows().stream()
                .map(FormDefinition::from)
                .map(FormDefinitionDto::from)
                .toList();
    }

    public FormDefinitionDto get(UUID id) {
        return FormDefinitionDto.from(load(id));
    }

    public FormDefinitionDto create(SaveFormRequest request) {
        requireTitle(request);
        String slug = requireSlug(request);
        requireDocumentValid(request.document());
        Map<String, Object> params = new java.util.HashMap<>();
        params.put("slug", slug);
        params.put("title_text", request.title());
        params.put("description", request.description());
        params.put("document", writeJson(request.document()));
        params.put("entity_mapping", writeJson(request.entityMapping()));
        params.put("publish_status", "DRAFT");
        params.put("latest_version", 1);
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        var result = write(FormOperation.FORM_INSERT, params);
        return FormDefinitionDto.from(FormDefinition.from(result.first()));
    }

    public FormDefinitionDto update(UUID id, SaveFormRequest request) {
        requireTitle(request);
        FormDefinition existing = load(id);
        requireDocumentValid(request.document());
        requireRefStability(existing, request.document());

        int nextVersion = existing.latestVersion();
        boolean versioned = existing.publishStatus() != null
                && !"DRAFT".equals(existing.publishStatus());
        if (versioned) {
            nextVersion = existing.latestVersion() + 1;
            Map<String, Object> versionParams = new java.util.HashMap<>();
            versionParams.put("definition_id", existing.id());
            versionParams.put("version", nextVersion);
            versionParams.put("document", writeJson(request.document()));
            versionParams.put("entity_mapping", writeJson(request.entityMapping()));
            write(FormOperation.FORM_VERSION_INSERT, versionParams);
        }
        Map<String, Object> updateParams = new java.util.HashMap<>();
        updateParams.put("id", existing.id());
        updateParams.put("title_text", request.title());
        updateParams.put("description", request.description());
        updateParams.put("document", writeJson(request.document()));
        updateParams.put("entity_mapping", writeJson(request.entityMapping()));
        updateParams.put("latest_version", nextVersion);
        updateParams.put("updated_at", OffsetDateTime.now());
        requirePersisted(write(FormOperation.FORM_UPDATE, updateParams), id);
        return get(id);
    }

    public void delete(UUID id) {
        FormDefinition existing = load(id);
        if (!"DRAFT".equals(existing.publishStatus())) {
            throw new ApiException(409, FormErrorCode.FORM_DELETE_BLOCKED,
                    "Only DRAFT forms can be deleted; close the form instead");
        }
        // Descriptor-level delete is added with response service (FEAT-39 task list).
    }

    public FormDefinitionDto publish(UUID id, String captcha, OffsetDateTime closeAt,
            Integer responseLimit) {
        FormDefinition existing = load(id);
        if ("CLOSED".equals(existing.publishStatus())) {
            throw new ApiException(409, FormErrorCode.FORM_DOCUMENT_INVALID,
                    "CLOSED forms cannot be republished; edit and publish a new version");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("id", existing.id());
        params.put("publish_status", "PUBLISHED");
        params.put("captcha", captcha == null ? existing.captcha() : captcha);
        params.put("close_at", closeAt);
        params.put("response_limit", responseLimit);
        params.put("accept_responses", true);
        params.put("updated_at", OffsetDateTime.now());
        requirePersisted(write(FormOperation.FORM_PUBLISH, params), id);
        return get(id);
    }

    public FormDefinitionDto close(UUID id) {
        FormDefinition existing = load(id);
        requirePersisted(write(FormOperation.FORM_PUBLISH, Map.of(
                "id", existing.id(),
                "publish_status", "CLOSED",
                "accept_responses", false,
                "updated_at", OffsetDateTime.now())), id);
        return get(id);
    }

    /** A write that matched no row must fail instead of returning stale data. */
    private void requirePersisted(TypedPage<Map<String, Object>> result, UUID id) {
        if (result.rows().isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND, "Form was not found");
        }
    }

    private FormDefinition load(UUID id) {
        var rows = query(FormOperation.FORM_GET, Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND, "Form was not found");
        }
        return FormDefinition.from(rows.get(0));
    }

    private TypedPage<Map<String, Object>> query(FormOperation operation, Map<String, ?> params) {
        return repository.query(operation, params, context.tenantId());
    }

    private TypedPage<Map<String, Object>> write(FormOperation operation, Map<String, ?> params) {
        return new TypedPage<>(repository.write(operation, params, context.tenantId()), 0, 0);
    }

    /** jsonb descriptor params expect a pre-serialized JSON string. */
    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(value);
        } catch (Exception e) {
            throw new ApiException(400, FormErrorCode.FORM_DOCUMENT_INVALID,
                    "Cannot serialize JSON value");
        }
    }

    private void requireTitle(SaveFormRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new ApiException(400, FormErrorCode.FORM_TITLE_REQUIRED, "title is required");
        }
    }

    private String requireSlug(SaveFormRequest request) {
        if (request.slug() == null || request.slug().isBlank()) {
            throw new ApiException(400, FormErrorCode.FORM_SLUG_REQUIRED, "slug is required");
        }
        return request.slug().trim().toLowerCase();
    }

    private void requireDocumentValid(Map<String, Object> document) {
        List<FormDocumentValidator.Violation> violations = validator.validate(document);
        if (!violations.isEmpty()) {
            FormDocumentValidator.Violation first = violations.get(0);
            throw new ApiException(400, first.code(), first.detail());
        }
    }

    private void requireRefStability(FormDefinition existing, Map<String, Object> nextDocument) {
        List<FormDocumentValidator.Violation> violations =
                validator.validateRefStability(existing.document(), nextDocument);
        if (!violations.isEmpty()) {
            FormDocumentValidator.Violation first = violations.get(0);
            throw new ApiException(409, first.code(), first.detail());
        }
    }
}
