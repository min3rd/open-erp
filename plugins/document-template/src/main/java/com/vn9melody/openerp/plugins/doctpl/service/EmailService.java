package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import com.vn9melody.openerp.plugins.doctpl.enums.EmailDeliveryStatus;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/** Companion email templates, outbox log and SMTP delivery. */
@ApplicationScoped
public class EmailService {

    private static final Logger LOG = Logger.getLogger(EmailService.class);
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    TemplateRegistryService registry;

    @Inject
    MergeContextService mergeContext;

    @Inject
    OutputService outputService;

    @Inject
    Mailer mailer;

    @Inject
    FormatterService formatters;

    @Inject
    ModuleEventPublisher eventPublisher;

    @ConfigProperty(name = "quarkus.mailer.from", defaultValue = "no-reply@openerp.9ms.io.vn")
    String defaultFrom;

    public DocumentTemplateDtos.EmailDraftPreviewDto preview(DocumentTemplateDtos.EmailPreviewRequest request) {
        Map<String, Object> template = request.templateId() != null
                ? registry.loadTemplate(request.templateId())
                : registry.loadTemplate(registry.resolve(request.entityType(), null, null, request.lang()).templateId());
        Map<String, Object> version = registry.activeVersion(template, false);
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(Rows.uuid(version, "id"));
        MergeContextService.MergeContext merge = mergeContext.buildContext(template, version, sources,
                request.recordId(), null, request.runtimeParams(), true);
        JsonNode config = Rows.json(version, "email_template_config");
        String subject = config.path("subject").asText(
                "{{org.name}} — {{doc.template_name}} {{doc.code}}");
        String body = config.path("bodyHtml").asText(
                "<p>Kính gửi Quý khách,</p><p>Vui lòng xem tệp đính kèm cho {{doc.template_name}}.</p>");
        subject = TemplateExpressions.render(subject, merge.context(), 1, 1, formatters);
        body = TemplateExpressions.render(body, merge.context(), 1, 1, formatters);
        return new DocumentTemplateDtos.EmailDraftPreviewDto(subject, body,
                List.of(DocumentOutputFormat.PDF.name()), List.of());
    }

    @Transactional
    public DocumentTemplateDtos.EmailLogDto send(DocumentTemplateDtos.SendEmailRequest request) {
        if (request == null || request.to() == null || request.to().isEmpty()) {
            throw new ApiException(400, DocumentTemplateErrorCode.EMAIL_RECIPIENT_INVALID,
                    "At least one recipient is required");
        }
        List<String> to = normalize(request.to());
        List<String> cc = normalize(request.cc());
        List<String> bcc = normalize(request.bcc());
        String idempotency = request.idempotencyKey() == null || request.idempotencyKey().isBlank()
                ? UUID.randomUUID().toString() : request.idempotencyKey();
        var existing = findByIdempotencyKey(idempotency);
        if (existing != null) {
            return dto(existing);
        }
        UUID snapshotId = request.snapshotId();
        if (snapshotId == null) {
            DocumentTemplateDtos.RenderDocumentRequest render = new DocumentTemplateDtos.RenderDocumentRequest(
                    request.entityType(), request.recordId(), null, request.templateId(), null, null,
                    DocumentOutputFormat.PDF, "EMAIL_ATTACHMENT", request.runtimeParams(), idempotency + ":render");
            snapshotId = outputService.render(render, false).snapshot().snapshotId();
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("branch_id", null);
        params.put("mail_channel_id", null);
        params.put("snapshot_id", snapshotId);
        params.put("parent_email_log_id", null);
        params.put("trigger_mode", "MANUAL");
        params.put("source_entity_type", request.entityType());
        params.put("source_record_id", request.recordId());
        params.put("to_addresses", Json.write(to));
        params.put("cc_addresses", Json.write(cc));
        params.put("bcc_addresses", Json.write(bcc));
        params.put("subject", request.subject());
        params.put("body_html", request.bodyHtml());
        params.put("extra_attachments", "[]");
        params.put("status", EmailDeliveryStatus.QUEUED.name());
        params.put("retry_count", 0);
        params.put("provider_event_count", 0);
        params.put("idempotency_key", idempotency);
        params.put("sent_by", context.userId());
        var created = write("doctpl.email.insert", params).first();
        UUID emailLogId = Rows.uuid(created, "id");
        deliver(emailLogId, to, cc, bcc, request.subject(), request.bodyHtml());
        return get(emailLogId);
    }

    @Transactional
    public DocumentTemplateDtos.EmailLogDto resend(UUID emailLogId, DocumentTemplateDtos.SendEmailRequest request) {
        Map<String, Object> original = load(emailLogId);
        String status = Rows.str(original, "status");
        if (!List.of("FAILED", "BOUNCED", "COMPLAINT", "SENT", "DELIVERED").contains(status)) {
            throw new ApiException(422, DocumentTemplateErrorCode.EMAIL_NOT_RETRYABLE,
                    "Email status is not retryable");
        }
        List<String> to = request != null && request.to() != null && !request.to().isEmpty()
                ? normalize(request.to()) : jsonList(Rows.json(original, "to_addresses"));
        List<String> cc = request != null && request.cc() != null ? normalize(request.cc())
                : jsonList(Rows.json(original, "cc_addresses"));
        String subject = request != null && request.subject() != null ? request.subject() : Rows.str(original, "subject");
        String body = request != null && request.bodyHtml() != null ? request.bodyHtml() : Rows.str(original, "body_html");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("branch_id", null);
        params.put("mail_channel_id", null);
        params.put("snapshot_id", Rows.uuid(original, "snapshot_id"));
        params.put("parent_email_log_id", emailLogId);
        params.put("trigger_mode", "RESEND");
        params.put("source_entity_type", Rows.str(original, "source_entity_type"));
        params.put("source_record_id", Rows.uuid(original, "source_record_id"));
        params.put("to_addresses", Json.write(to));
        params.put("cc_addresses", Json.write(cc));
        params.put("bcc_addresses", "[]");
        params.put("subject", subject);
        params.put("body_html", body);
        params.put("extra_attachments", "[]");
        params.put("status", EmailDeliveryStatus.QUEUED.name());
        params.put("retry_count", Rows.integer(original, "retry_count", 0) + 1);
        params.put("provider_event_count", 0);
        params.put("idempotency_key", "resend:" + emailLogId + ":" + UUID.randomUUID());
        params.put("sent_by", context.userId());
        var created = write("doctpl.email.insert", params).first();
        UUID newId = Rows.uuid(created, "id");
        deliver(newId, to, cc, List.of(), subject, body);
        return get(newId);
    }

    public PagedData<DocumentTemplateDtos.EmailLogDto> list(String status, String triggerMode,
            int page, int size) {
        List<Map<String, Object>> rows = query("doctpl.email.list", Map.of("size", 500)).rows();
        List<Map<String, Object>> filtered = rows.stream()
                .filter(row -> status == null || status.isBlank() || status.equalsIgnoreCase(Rows.str(row, "status")))
                .filter(row -> triggerMode == null || triggerMode.isBlank()
                        || triggerMode.equalsIgnoreCase(Rows.str(row, "trigger_mode")))
                .toList();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(filtered.size(), safePage * safeSize);
        int to = Math.min(filtered.size(), from + safeSize);
        return PagedData.of(filtered.subList(from, to).stream().map(this::dto).toList(),
                safePage, safeSize, filtered.size());
    }

    public DocumentTemplateDtos.EmailLogDto get(UUID emailLogId) {
        return dto(load(emailLogId));
    }

    private Map<String, Object> load(UUID emailLogId) {
        var rows = query("doctpl.email.get", Map.of("id", emailLogId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.NOT_FOUND, "Email log was not found");
        }
        return rows.get(0);
    }

    private void deliver(UUID emailLogId, List<String> to, List<String> cc, List<String> bcc,
                         String subject, String bodyHtml) {
        try {
            Mail mail = Mail.withHtml(to.get(0), subject, bodyHtml)
                    .setTo(to)
                    .setCc(cc)
                    .setBcc(bcc)
                    .setFrom(defaultFrom);
            mailer.send(mail);
            updateStatus(emailLogId, EmailDeliveryStatus.SENT, null, null);
            insertLedger(emailLogId, "EMAIL_SENT");
            publishDeliveryEvent(emailLogId, "doctpl.email.sent", "doctpl-email-sent:");
        } catch (Exception e) {
            LOG.warnf("Email delivery failed for %s: %s", emailLogId, e.getMessage());
            updateStatus(emailLogId, EmailDeliveryStatus.FAILED,
                    DocumentTemplateErrorCode.MAIL_SEND_FAILED, e.getMessage());
            insertLedger(emailLogId, "EMAIL_FAILED");
            publishDeliveryEvent(emailLogId, "doctpl.email.failed", "doctpl-email-failed:");
        }
    }

    /**
     * Publishes the email delivery outcome in the same transaction as the
     * email log update (ADR-S14-002 §3.3). Payload keys are stable and never
     * logged; a rolled-back transaction leaves no outbox row.
     */
    private void publishDeliveryEvent(UUID emailLogId, String eventType, String idempotencyPrefix) {
        if (eventPublisher == null || emailLogId == null) {
            return;
        }
        try {
            Map<String, Object> row = load(emailLogId);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("email_log_id", emailLogId.toString());
            payload.put("snapshot_id", Rows.str(row, "snapshot_id"));
            payload.put("source_entity_type", Rows.str(row, "source_entity_type"));
            payload.put("source_record_id", Rows.str(row, "source_record_id"));
            payload.put("status", Rows.str(row, "status"));
            OffsetDateTime sentAt = Rows.time(row, "sent_at");
            payload.put("sent_at", sentAt == null ? OffsetDateTime.now().toString() : sentAt.toString());
            eventPublisher.publish(eventType, "EmailLog", emailLogId.toString(), payload,
                    idempotencyPrefix + emailLogId);
        } catch (RuntimeException e) {
            LOG.warnf("Email delivery event publish skipped email_log_id=%s type=%s reason=%s",
                    emailLogId, eventType, e.getClass().getSimpleName());
        }
    }

    private Map<String, Object> findByIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        var rows = query("doctpl.email.by_idem",
                Map.of("idempotency_key", idempotencyKey)).rows();
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void updateStatus(UUID emailLogId, EmailDeliveryStatus status, String errorCode, String errorDetail) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", emailLogId);
        params.put("status", status.name());
        params.put("sent_at", OffsetDateTime.now());
        params.put("error_code", errorCode);
        params.put("error_detail", errorDetail);
        write("doctpl.email.update", params);
    }

    private void insertLedger(UUID emailLogId, String eventType) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("email_log_id", emailLogId);
            params.put("event_type", eventType);
            params.put("metadata", "{}");
            write("doctpl.ledger.insert", params);
        } catch (Exception ignored) {
            // The email log remains the source of truth.
        }
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private List<String> normalize(List<String> addresses) {
        List<String> result = new ArrayList<>();
        if (addresses == null) return result;
        for (String address : addresses) {
            if (address == null) continue;
            String value = address.trim();
            if (!EMAIL.matcher(value).matches()) {
                throw new ApiException(400, DocumentTemplateErrorCode.EMAIL_RECIPIENT_INVALID,
                        "Invalid email address: " + value);
            }
            result.add(value);
        }
        if (result.size() > 50) {
            throw new ApiException(400, DocumentTemplateErrorCode.EMAIL_RECIPIENT_INVALID,
                    "A maximum of 50 recipients is allowed");
        }
        return result;
    }

    private List<String> jsonList(JsonNode array) {
        return Json.stringList(array);
    }

    private DocumentTemplateDtos.EmailLogDto dto(Map<String, Object> row) {
        return new DocumentTemplateDtos.EmailLogDto(
                Rows.uuid(row, "id"), Rows.uuid(row, "snapshot_id"), Rows.str(row, "trigger_mode"),
                Rows.str(row, "source_entity_type"), Rows.uuid(row, "source_record_id"),
                Json.stringList(Rows.json(row, "to_addresses")),
                Json.stringList(Rows.json(row, "cc_addresses")), Rows.str(row, "subject"),
                Rows.str(row, "body_html"),
                EmailDeliveryStatus.valueOf(Rows.str(row, "status")),
                Rows.integer(row, "retry_count", 0), Rows.str(row, "provider_message_id"),
                Rows.str(row, "error_code"), Rows.str(row, "error_detail"), Rows.str(row, "bounce_type"),
                Rows.str(row, "bounce_reason"), Rows.time(row, "sent_at"),
                Rows.time(row, "delivered_at"), Rows.time(row, "created_at"));
    }
}
