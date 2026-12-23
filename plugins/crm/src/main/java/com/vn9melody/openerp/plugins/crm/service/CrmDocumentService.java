package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.DocumentLinkDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.DocumentRenderResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.EmailLogDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.EmailSendResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.RenderCrmDocumentRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.ResendEmailRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.SendCrmEmailRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.SignedUrlDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmDocumentLink;
import com.vn9melody.openerp.plugins.crm.entity.CrmEmailLog;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentMilestone;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationVersion;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrderLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturn;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturnLine;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.ContractStatus;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.DocumentFormat;
import com.vn9melody.openerp.plugins.crm.enums.DocumentType;
import com.vn9melody.openerp.plugins.crm.enums.EmailLogStatus;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.QuotationStatus;
import com.vn9melody.openerp.plugins.crm.enums.RmaStatus;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.WatermarkMode;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmDocumentLinkRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmEmailLogRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentMilestoneRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationVersionRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnRepository;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi.EmailResult;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi.SendEmailCommand;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.RenderRequest;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.RenderResult;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.SignedUrl;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Group P — Document output and email (DES-API §5.16; AC-25, AC-26). Delegates
 * rendering and delivery to the {@code document-template} in-process contracts
 * (TASK-807): CRM prepares merge data from its own tables, decides the draft
 * watermark server-side, records {@code crm_document_links}/{@code crm_email_logs}
 * and never builds its own PDF or mail engine. Module disabled fails closed
 * with 403 {@code MODULE_DISABLED_FOR_TENANT}.
 */
@ApplicationScoped
public class CrmDocumentService {

    private static final List<String> DOCUMENT_SORT = List.of("created_at", "issued_at",
        "document_code");
    private static final List<String> EMAIL_SORT = List.of("created_at", "sent_at", "status");
    private static final List<String> SUPPORTED_ENTITY_TYPES = List.of("QUOTATION", "SALES_ORDER",
        "CONTRACT", "RMA", "ACCOUNT");
    private static final List<String> FORMATS = List.of("PDF", "DOCX", "XLSX", "HTML");
    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject ObjectMapper objectMapper;
    @Inject Instance<DocumentOutputApi> outputApi;
    @Inject Instance<DocumentEmailApi> emailApi;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmDocumentLinkRepository links;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmEmailLogRepository emailLogs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationRepository quotations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationVersionRepository quotationVersions;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationLineRepository quotationLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderLineRepository salesOrderLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentMilestoneRepository milestones;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesReturnRepository returns;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesReturnLineRepository returnLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record DocumentFilter(String entityType, UUID entityId, String documentType,
                                 LocalDate dateFrom, LocalDate dateTo, String q, int page,
                                 Integer size, String sort, String direction) {}

    public record EmailFilter(String entityType, UUID entityId, String status, LocalDate dateFrom,
                              LocalDate dateTo, int page, Integer size, String sort,
                              String direction) {}

    private record LoadedEntity(String entityType, String doctplEntityType, DocumentType documentType,
                                UUID entityId, UUID accountId, boolean inScope,
                                WatermarkMode watermarkMode, Map<String, Object> mergeData) {}

    // ------------------------------------------------------------------
    // Render
    // ------------------------------------------------------------------

    public DocumentRenderResultDto render(UUID tenantId, UUID actorId,
                                          RenderCrmDocumentRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("DOCUMENT_RENDER");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String entityType = normalizeEntityType(req.entityType());
            if (req.entityId() == null) {
                throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
            }
            LoadedEntity loaded = loadEntity(tenantId, entityType, req.entityId());
            String format = normalizeFormat(req.format());
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            String doctplKey = idem == null ? null : "crm-render:" + idem;
            if (outputApi == null || outputApi.isUnsatisfied()) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document template API is unavailable",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            RenderResult result;
            try {
                result = outputApi.get().render(new RenderRequest(loaded.doctplEntityType(),
                    loaded.entityId(), req.templateId(), req.templateVersionId(), format, "EXPORT",
                    loaded.mergeData(), req.runtimeParams(),
                    DocumentOutputApi.WatermarkMode.valueOf(loaded.watermarkMode().name()),
                    doctplKey, CrmSupport.trimToNull(req.templateCode())));
            } catch (ApiException e) {
                throw mapDoctplError(e, CrmErrorCode.CRM_DOCUMENT_RENDER_FAILED,
                    loaded.documentType().name());
            }
            if (result == null || result.snapshotId() == null) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document template API returned no snapshot",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            Instant now = Instant.now();
            CrmDocumentLink link = links.find("tenantId = ?1 and doctplSnapshotId = ?2", tenantId,
                result.snapshotId()).firstResult();
            if (link == null) {
                link = new CrmDocumentLink();
                link.id = UUID.randomUUID();
                link.tenantId = tenantId;
                link.entityType = loaded.entityType();
                link.entityId = loaded.entityId();
                link.documentType = loaded.documentType();
                link.templateCode = CrmSupport.trimToNull(req.templateCode());
                link.doctplSnapshotId = result.snapshotId();
                link.documentCode = result.documentCode();
                link.format = parseFormat(result.format(), format);
                link.watermarkMode = loaded.watermarkMode();
                link.status = result.status() == null ? "ISSUED" : result.status();
                link.issuedAt = result.issuedAt() == null ? now : result.issuedAt();
                link.createdBy = actorId;
                link.createdAt = now;
                links.persist(link);
                audit.recordDiff(tenantId, actorId, "DOCUMENT", link.id, "document",
                    null, documentSummary(link), "RENDER");
                audit.recordLineage(tenantId, actorId, loaded.entityType(), loaded.entityId(),
                    "DOCUMENT", result.snapshotId(), LineageRelation.DOCUMENTED_BY);
            }
            return new DocumentRenderResultDto(result.snapshotId(), result.documentCode(),
                result.format() == null ? format : result.format(),
                link.documentType == null ? loaded.documentType().name() : link.documentType.name(),
                loaded.watermarkMode().name(), result.watermarked(), result.verifyToken(),
                result.issuedAt() == null ? now : result.issuedAt());
        });
    }

    // ------------------------------------------------------------------
    // Email
    // ------------------------------------------------------------------

    public EmailSendResultDto sendEmail(UUID tenantId, UUID actorId, SendCrmEmailRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("DOCUMENT_EMAIL");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String entityType = normalizeEntityType(req.entityType());
            if (req.entityId() == null) {
                throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.requireText(req.idempotencyKey(), "idempotency_key");
            idem = CrmSupport.maxLength(idem, 128, "idempotency_key");
            LoadedEntity loaded = loadEntity(tenantId, entityType, req.entityId());
            List<String> to = validateRecipients(req.to(), "to", true);
            List<String> cc = validateRecipients(req.cc(), "cc", false);
            List<String> bcc = validateRecipients(req.bcc(), "bcc", false);
            String language = req.language() == null || req.language().isBlank() ? "vi"
                : req.language().trim().toLowerCase(Locale.ROOT);
            if (emailApi == null || emailApi.isUnsatisfied()) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document email API is unavailable",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            EmailResult result;
            try {
                result = emailApi.get().send(new SendEmailCommand(loaded.doctplEntityType(),
                    loaded.entityId(), req.snapshotId(), req.templateId(), language, to, cc, bcc,
                    req.runtimeParams(), "crm-email:" + idem,
                    CrmSupport.trimToNull(req.templateCode())));
            } catch (ApiException e) {
                throw mapDoctplError(e, CrmErrorCode.CRM_DOCUMENT_EMAIL_FAILED,
                    loaded.documentType().name());
            }
            if (result == null || result.emailLogId() == null) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document email API returned no log",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            CrmEmailLog existing = emailLogs.find("tenantId = ?1 and doctplEmailLogId = ?2",
                tenantId, result.emailLogId()).firstResult();
            if (existing != null) {
                return toEmailResult(existing);
            }
            Instant now = Instant.now();
            CrmEmailLog log = new CrmEmailLog();
            log.id = UUID.randomUUID();
            log.tenantId = tenantId;
            log.entityType = loaded.entityType();
            log.entityId = loaded.entityId();
            log.doctplEmailLogId = result.emailLogId();
            log.doctplSnapshotId = req.snapshotId();
            log.subject = result.subject();
            log.status = parseEmailStatus(result.status(), EmailLogStatus.QUEUED);
            log.recipientCount = to.size() + cc.size() + bcc.size();
            log.sentAt = log.status == EmailLogStatus.SENT
                ? (result.queuedAt() == null ? now : result.queuedAt()) : null;
            log.createdAt = result.queuedAt() == null ? now : result.queuedAt();
            emailLogs.persist(log);
            recordRecipients(tenantId, actorId, log, loaded, req, to, cc, bcc, language, now);
            audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "email", null,
                emailSummary(log), "SEND");
            return new EmailSendResultDto(log.id, log.status == null ? null : log.status.name(),
                log.subject, log.createdAt);
        });
    }

    public EmailSendResultDto resendEmail(UUID tenantId, UUID actorId, UUID emailLogId,
                                          ResendEmailRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("DOCUMENT_EMAIL");
            String idem = CrmSupport.maxLength(
                CrmSupport.requireText(req == null ? null : req.idempotencyKey(),
                    "idempotency_key"), 128, "idempotency_key");
            CrmProcessedEvent processed = processedEvents.find("tenantId = ?1 and eventId = ?2",
                tenantId, CrmLeadService.idempotencyEventId("crm-email-resend", idem))
                .firstResult();
            if (processed != null && processed.aggregateId != null) {
                try {
                    CrmEmailLog replay = emailLogs.find("tenantId = ?1 and id = ?2", tenantId,
                        UUID.fromString(processed.aggregateId)).firstResult();
                    if (replay != null) {
                        return toEmailResult(replay);
                    }
                } catch (IllegalArgumentException ignored) {
                    // fall through to 404
                }
            }
            CrmEmailLog old = emailLogId == null ? null
                : emailLogs.find("tenantId = ?1 and id = ?2", tenantId, emailLogId).firstResult();
            if (old == null || !inScope(old.entityType, old.entityId)) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_EMAIL_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.EMAIL_LOG_ID,
                        emailLogId == null ? "" : emailLogId.toString()));
            }
            JsonNode stored = latestRecipients(tenantId, old.id);
            if (stored == null) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_DOCUMENT_EMAIL_FAILED,
                    Map.of("reason", "RECIPIENTS_NOT_RECORDED"));
            }
            List<String> to = storedList(stored, "to");
            List<String> cc = storedList(stored, "cc");
            List<String> bcc = storedList(stored, "bcc");
            String language = stored.path("language").asText("vi");
            if (to.isEmpty()) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_DOCUMENT_EMAIL_FAILED,
                    Map.of("reason", "RECIPIENTS_NOT_RECORDED"));
            }
            UUID templateId = uuidOrNull(stored.path("template_id").asText(null));
            UUID snapshotId = uuidOrNull(stored.path("snapshot_id").asText(null));
            String templateCode = stored.path("template_code").asText(null);
            String doctplEntityType = doctplEntityType(old.entityType);
            if (emailApi == null || emailApi.isUnsatisfied()) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document email API is unavailable",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            EmailResult result;
            try {
                result = emailApi.get().send(new SendEmailCommand(doctplEntityType, old.entityId,
                    snapshotId, templateId, language, to, cc, bcc, Map.of(),
                    "crm-email-resend:" + old.id + ":" + idem, templateCode));
            } catch (ApiException e) {
                throw mapDoctplError(e, CrmErrorCode.CRM_DOCUMENT_EMAIL_FAILED, old.entityType);
            }
            if (result == null || result.emailLogId() == null) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document email API returned no log",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            CrmEmailLog existing = emailLogs.find("tenantId = ?1 and doctplEmailLogId = ?2",
                tenantId, result.emailLogId()).firstResult();
            if (existing != null) {
                return toEmailResult(existing);
            }
            Instant now = Instant.now();
            CrmEmailLog log = new CrmEmailLog();
            log.id = UUID.randomUUID();
            log.tenantId = tenantId;
            log.entityType = old.entityType;
            log.entityId = old.entityId;
            log.doctplEmailLogId = result.emailLogId();
            log.doctplSnapshotId = snapshotId;
            log.subject = result.subject();
            log.status = parseEmailStatus(result.status(), EmailLogStatus.QUEUED);
            log.recipientCount = to.size() + cc.size() + bcc.size();
            log.sentAt = log.status == EmailLogStatus.SENT
                ? (result.queuedAt() == null ? now : result.queuedAt()) : null;
            log.createdAt = result.queuedAt() == null ? now : result.queuedAt();
            emailLogs.persist(log);
            ObjectNode storedNode = objectMapper.createObjectNode();
            storedNode.put("language", language);
            storedNode.put("template_id", templateId == null ? null : templateId.toString());
            storedNode.put("template_code", templateCode);
            storedNode.put("snapshot_id", snapshotId == null ? null : snapshotId.toString());
            ArrayNode toNode = storedNode.putArray("to");
            to.forEach(toNode::add);
            ArrayNode ccNode = storedNode.putArray("cc");
            cc.forEach(ccNode::add);
            ArrayNode bccNode = storedNode.putArray("bcc");
            bcc.forEach(bccNode::add);
            audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "recipients", null,
                storedNode, "EMAIL_SEND");
            audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "email", null,
                emailSummary(log), "RESEND");
            audit.recordDiff(tenantId, actorId, "EMAIL_LOG", old.id, "resend_log_id", null,
                log.id.toString(), "RESEND");
            audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                "crm-email-resend", idem), "crm.email.resent", "crm", log.id.toString(),
                "QUEUED");
            return new EmailSendResultDto(log.id, log.status == null ? null : log.status.name(),
                log.subject, log.createdAt);
        });
    }

    // ------------------------------------------------------------------
    // Read endpoints
    // ------------------------------------------------------------------

    public PageResult<DocumentLinkDto> listDocuments(UUID tenantId, DocumentFilter filter) {
        DocumentFilter f = filter == null
            ? new DocumentFilter(null, null, null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", DOCUMENT_SORT);
        String direction = CrmSupport.direction(f.direction(), "desc");
        String entityType = f.entityType() == null || f.entityType().isBlank() ? null
            : normalizeEntityType(f.entityType());
        DocumentType documentType = CrmSupport.parseEnum(DocumentType.class, f.documentType(),
            "document_type", null);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmDocumentLink> rows = new ArrayList<>();
            for (CrmDocumentLink link : links.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equals(link.entityType)) continue;
                if (f.entityId() != null && !f.entityId().equals(link.entityId)) continue;
                if (documentType != null && link.documentType != documentType) continue;
                if (!inDateRange(link.createdAt, f.dateFrom(), f.dateTo())) continue;
                if (q != null && (link.documentCode == null
                    || !link.documentCode.toLowerCase(Locale.ROOT).contains(q))) continue;
                if (!inScope(link.entityType, link.entityId)) continue;
                rows.add(link);
            }
            Comparator<CrmDocumentLink> cmp = switch (sort) {
                case "issued_at" -> Comparator.comparing(l -> l.issuedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "document_code" -> Comparator.comparing(l -> l.documentCode,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(l -> l.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<DocumentLinkDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmDocumentService::toDocumentDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public DocumentLinkDto getDocument(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmDocumentLink link = requireDocument(tenantId, id);
            return toDocumentDto(link);
        });
    }

    public SignedUrlDto downloadUrl(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmDocumentLink link = requireDocument(tenantId, id);
            if (link.doctplSnapshotId == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_DOCUMENT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.DOCUMENT_ID, link.id.toString()));
            }
            if (outputApi == null || outputApi.isUnsatisfied()) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document template API is unavailable",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            SignedUrl signed;
            try {
                signed = outputApi.get().downloadUrl(link.doctplSnapshotId,
                    "CRM_DOCUMENT_DOWNLOAD");
            } catch (ApiException e) {
                if ("MODULE_DISABLED_FOR_TENANT".equals(e.getCode())) {
                    throw e;
                }
                if (e.getStatusCode() == 404) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_DOCUMENT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.DOCUMENT_ID, link.id.toString()));
                }
                throw mapDoctplError(e, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    link.documentType == null ? "OTHER" : link.documentType.name());
            }
            if (signed == null || signed.url() == null || signed.url().isBlank()) {
                throw new ApiException(503, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                    "Document template API returned no signed URL",
                    Map.of(CrmResponseKey.Json.MODULE, "document-template"));
            }
            return new SignedUrlDto(signed.url(), signed.expiresAt());
        });
    }

    public PageResult<EmailLogDto> listEmails(UUID tenantId, EmailFilter filter) {
        EmailFilter f = filter == null
            ? new EmailFilter(null, null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", EMAIL_SORT);
        String direction = CrmSupport.direction(f.direction(), "desc");
        String entityType = f.entityType() == null || f.entityType().isBlank() ? null
            : normalizeEntityType(f.entityType());
        EmailLogStatus status = CrmSupport.parseEnum(EmailLogStatus.class, f.status(), "status",
            null);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            List<CrmEmailLog> rows = new ArrayList<>();
            for (CrmEmailLog log : emailLogs.find("tenantId = ?1", tenantId).list()) {
                if (entityType != null && !entityType.equals(log.entityType)) continue;
                if (f.entityId() != null && !f.entityId().equals(log.entityId)) continue;
                if (status != null && log.status != status) continue;
                if (!inDateRange(log.createdAt, f.dateFrom(), f.dateTo())) continue;
                if (!inScope(log.entityType, log.entityId)) continue;
                rows.add(log);
            }
            Comparator<CrmEmailLog> cmp = switch (sort) {
                case "sent_at" -> Comparator.comparing(l -> l.sentAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "status" -> Comparator.comparing(l -> l.status == null ? "" : l.status.name());
                default -> Comparator.comparing(l -> l.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<EmailLogDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmDocumentService::toEmailDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public EmailLogDto getEmail(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmEmailLog log = requireEmail(tenantId, id);
            return toEmailDto(log);
        });
    }

    // ------------------------------------------------------------------
    // Outbox callbacks (doctpl.email.sent / doctpl.output.issued)
    // ------------------------------------------------------------------

    public String applyOutputIssued(UUID tenantId, UUID actorId, UUID snapshotId,
                                    String documentCode, String sourceEntityType,
                                    UUID sourceRecordId, String format, Instant issuedAt) {
        return tx.run(tenantId, () -> {
            if (snapshotId == null) {
                return "INVALID";
            }
            String entityType = stripCrmPrefix(sourceEntityType);
            if (entityType == null) {
                return "IGNORED";
            }
            CrmDocumentLink existing = links.find("tenantId = ?1 and doctplSnapshotId = ?2",
                tenantId, snapshotId).firstResult();
            if (existing != null) {
                return "ALREADY";
            }
            Instant now = Instant.now();
            CrmDocumentLink link = new CrmDocumentLink();
            link.id = UUID.randomUUID();
            link.tenantId = tenantId;
            link.entityType = entityType;
            link.entityId = sourceRecordId;
            link.documentType = documentTypeFor(entityType);
            link.doctplSnapshotId = snapshotId;
            link.documentCode = documentCode;
            link.format = parseFormat(format, "PDF");
            link.watermarkMode = WatermarkMode.NONE;
            link.status = "ISSUED";
            link.issuedAt = issuedAt == null ? now : issuedAt;
            link.createdBy = actorId;
            link.createdAt = now;
            links.persist(link);
            audit.recordDiff(tenantId, actorId, "DOCUMENT", link.id, "document", null,
                documentSummary(link), "OUTPUT_ISSUED");
            if (sourceRecordId != null) {
                audit.recordLineage(tenantId, actorId, entityType, sourceRecordId, "DOCUMENT",
                    snapshotId, LineageRelation.DOCUMENTED_BY);
            }
            return "CREATED";
        });
    }

    public String applyEmailSent(UUID tenantId, UUID actorId, UUID eventId, UUID emailLogId,
                                 UUID snapshotId, String sourceEntityType, UUID sourceRecordId,
                                 String status, Instant sentAt) {
        return tx.run(tenantId, () -> {
            if (emailLogId == null) {
                return "INVALID";
            }
            String entityType = stripCrmPrefix(sourceEntityType);
            if (entityType == null) {
                return "IGNORED";
            }
            Instant now = Instant.now();
            EmailLogStatus parsed = parseEmailStatus(status, EmailLogStatus.SENT);
            Instant effectiveSentAt = sentAt == null ? now : sentAt;
            CrmEmailLog log = emailLogs.find("tenantId = ?1 and doctplEmailLogId = ?2", tenantId,
                emailLogId).firstResult();
            if (log == null) {
                log = new CrmEmailLog();
                log.id = UUID.randomUUID();
                log.tenantId = tenantId;
                log.entityType = entityType;
                log.entityId = sourceRecordId;
                log.doctplEmailLogId = emailLogId;
                log.doctplSnapshotId = snapshotId;
                log.status = parsed;
                log.sentAt = parsed == EmailLogStatus.SENT ? effectiveSentAt : null;
                log.sourceEventId = eventId;
                log.createdAt = now;
                emailLogs.persist(log);
                audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "email", null,
                    emailSummary(log), "EMAIL_SENT");
            } else {
                if (eventId != null && eventId.equals(log.sourceEventId)) {
                    return "ALREADY";
                }
                EmailLogStatus oldStatus = log.status;
                log.status = parsed;
                if (parsed == EmailLogStatus.SENT) {
                    log.sentAt = effectiveSentAt;
                }
                if (log.doctplSnapshotId == null) {
                    log.doctplSnapshotId = snapshotId;
                }
                log.sourceEventId = eventId;
                audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "status",
                    oldStatus == null ? null : oldStatus.name(), parsed.name(), "EMAIL_SENT");
            }
            if (eventId != null && activities.find("tenantId = ?1 and sourceEventId = ?2",
                    tenantId, eventId).firstResult() == null) {
                CrmActivity activity = new CrmActivity();
                activity.id = UUID.randomUUID();
                activity.tenantId = tenantId;
                activity.entityType = parseEntityType(entityType);
                activity.entityId = sourceRecordId;
                activity.activityType = ActivityType.EMAIL;
                activity.subject = "EMAIL_SENT";
                activity.content = log.subject;
                activity.happenedAt = effectiveSentAt;
                activity.sourceEventId = eventId;
                ObjectNode metadata = objectMapper.createObjectNode();
                metadata.put("email_log_id", log.id.toString());
                metadata.put("doctpl_email_log_id", emailLogId.toString());
                metadata.put("snapshot_id", snapshotId == null ? null : snapshotId.toString());
                metadata.put("status", parsed.name());
                activity.metadata = metadata;
                activity.createdBy = actorId;
                activity.createdAt = now;
                activities.persist(activity);
            }
            return "APPLIED";
        });
    }

    // ------------------------------------------------------------------
    // Entity loading / merge data
    // ------------------------------------------------------------------

    private LoadedEntity loadEntity(UUID tenantId, String entityType, UUID entityId) {
        Map<String, Object> mergeData = new LinkedHashMap<>();
        UUID accountId = null;
        WatermarkMode watermark = WatermarkMode.NONE;
        boolean inScope;
        DocumentType documentType = documentTypeFor(entityType);
        switch (entityType) {
            case "QUOTATION" -> {
                CrmQuotation q = quotations.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (q == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.QUOTATION_ID, entityId.toString()));
                }
                inScope = dataScope.inScope(q.ownerEmployeeId, q.branchId, q.teamId, q.createdBy);
                if (!inScope) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.QUOTATION_ID, entityId.toString()));
                }
                accountId = q.accountId;
                watermark = q.status == QuotationStatus.DRAFT
                    || q.status == QuotationStatus.PENDING_APPROVAL
                    ? WatermarkMode.DRAFT_PENDING_APPROVAL : WatermarkMode.NONE;
                Map<String, Object> quotation = new LinkedHashMap<>();
                quotation.put(CrmResponseKey.Json.QUOTATION_NO, q.quotationNo);
                quotation.put(CrmResponseKey.Json.STATUS, q.status == null ? null : q.status.name());
                quotation.put(CrmResponseKey.Json.CURRENCY_CODE, q.currencyCode);
                quotation.put(CrmResponseKey.Json.SUBTOTAL, q.subtotal);
                quotation.put(CrmResponseKey.Json.DISCOUNT_TOTAL, q.discountTotal);
                quotation.put(CrmResponseKey.Json.TAX_TOTAL, q.taxTotal);
                quotation.put(CrmResponseKey.Json.GRAND_TOTAL, q.grandTotal);
                quotation.put(CrmResponseKey.Json.VALID_UNTIL, q.validUntil);
                mergeData.put("quotation", quotation);
                List<CrmQuotationLine> lines = q.currentVersionId == null ? List.of()
                    : quotationLines.find("tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc",
                        tenantId, q.currentVersionId).list();
                mergeData.put("lines", lineMaps(lines));
                mergeData.put("account", accountMap(tenantId, q.accountId));
            }
            case "SALES_ORDER" -> {
                CrmSalesOrder o = salesOrders.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (o == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.SALES_ORDER_ID, entityId.toString()));
                }
                inScope = dataScope.inScope(o.ownerEmployeeId, o.branchId, o.teamId, o.createdBy);
                if (!inScope) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.SALES_ORDER_ID, entityId.toString()));
                }
                accountId = o.accountId;
                watermark = o.status == SalesOrderStatus.DRAFT
                    || o.status == SalesOrderStatus.PENDING_APPROVAL
                    ? WatermarkMode.DRAFT_PENDING_APPROVAL : WatermarkMode.NONE;
                Map<String, Object> order = new LinkedHashMap<>();
                order.put(CrmResponseKey.Json.ORDER_NO, o.orderNo);
                order.put(CrmResponseKey.Json.STATUS, o.status == null ? null : o.status.name());
                order.put(CrmResponseKey.Json.CURRENCY_CODE, o.currencyCode);
                order.put(CrmResponseKey.Json.SUBTOTAL, o.subtotal);
                order.put(CrmResponseKey.Json.DISCOUNT_TOTAL, o.discountTotal);
                order.put(CrmResponseKey.Json.TAX_TOTAL, o.taxTotal);
                order.put(CrmResponseKey.Json.GRAND_TOTAL, o.grandTotal);
                order.put(CrmResponseKey.Json.DELIVERED_AMOUNT, o.deliveredAmount);
                order.put(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE, o.expectedDeliveryDate);
                mergeData.put("sales_order", order);
                List<CrmSalesOrderLine> lines = salesOrderLines.find(
                    "tenantId = ?1 and orderId = ?2 order by lineNo asc", tenantId, o.id).list();
                mergeData.put("lines", orderLineMaps(lines));
                mergeData.put("account", accountMap(tenantId, o.accountId));
            }
            case "CONTRACT" -> {
                CrmContract c = contracts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (c == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_CONTRACT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.CONTRACT_ID, entityId.toString()));
                }
                inScope = dataScope.inScope(c.ownerEmployeeId, c.branchId, c.teamId, c.createdBy);
                if (!inScope) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_CONTRACT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.CONTRACT_ID, entityId.toString()));
                }
                accountId = c.accountId;
                watermark = c.status == ContractStatus.DRAFT
                    || c.status == ContractStatus.PENDING_APPROVAL
                    ? WatermarkMode.DRAFT_PENDING_APPROVAL : WatermarkMode.NONE;
                Map<String, Object> contract = new LinkedHashMap<>();
                contract.put(CrmResponseKey.Json.CONTRACT_NO, c.contractNo);
                contract.put(CrmResponseKey.Json.TITLE, c.title);
                contract.put(CrmResponseKey.Json.STATUS, c.status == null ? null : c.status.name());
                contract.put(CrmResponseKey.Json.CONTRACT_VALUE, c.contractValue);
                contract.put(CrmResponseKey.Json.CURRENCY_CODE, c.currencyCode);
                contract.put(CrmResponseKey.Json.START_DATE, c.startDate);
                contract.put(CrmResponseKey.Json.END_DATE, c.endDate);
                contract.put(CrmResponseKey.Json.SIGNED_DATE, c.signedDate);
                mergeData.put("contract", contract);
                List<Map<String, Object>> milestoneRows = new ArrayList<>();
                for (CrmPaymentMilestone m : milestones.find(
                        "tenantId = ?1 and contractId = ?2 order by milestoneNo asc", tenantId,
                        c.id).list()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put(CrmResponseKey.Json.MILESTONE_NO, m.milestoneNo);
                    row.put(CrmResponseKey.Json.NAME, m.name);
                    row.put(CrmResponseKey.Json.DUE_DATE, m.dueDate);
                    row.put(CrmResponseKey.Json.AMOUNT, m.amount);
                    row.put(CrmResponseKey.Json.PAID_AMOUNT, m.paidAmount);
                    milestoneRows.add(row);
                }
                mergeData.put("milestones", milestoneRows);
                mergeData.put("account", accountMap(tenantId, c.accountId));
            }
            case "RMA" -> {
                CrmSalesReturn r = returns.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (r == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_RMA_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.RMA_ID, entityId.toString()));
                }
                CrmAccount account = r.accountId == null ? null
                    : accounts.find("tenantId = ?1 and id = ?2", tenantId, r.accountId)
                        .firstResult();
                inScope = account != null && dataScope.inScope(account.ownerEmployeeId,
                    account.branchId, account.teamId, account.createdBy);
                if (!inScope) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_RMA_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.RMA_ID, entityId.toString()));
                }
                accountId = r.accountId;
                watermark = r.status == RmaStatus.DRAFT || r.status == RmaStatus.PENDING_APPROVAL
                    ? WatermarkMode.DRAFT_PENDING_APPROVAL : WatermarkMode.NONE;
                Map<String, Object> rma = new LinkedHashMap<>();
                rma.put(CrmResponseKey.Json.RMA_NO, r.rmaNo);
                rma.put(CrmResponseKey.Json.STATUS, r.status == null ? null : r.status.name());
                rma.put(CrmResponseKey.Json.METHOD, r.method == null ? null : r.method.name());
                rma.put(CrmResponseKey.Json.REASON_CODE, r.reasonCode);
                rma.put(CrmResponseKey.Json.REASON_NOTE, r.reasonNote);
                rma.put(CrmResponseKey.Json.RESTOCKING_FEE, r.restockingFee);
                rma.put(CrmResponseKey.Json.ACCEPTED_RETURN_AMOUNT, r.acceptedReturnAmount);
                rma.put(CrmResponseKey.Json.CURRENCY_CODE, r.currencyCode);
                mergeData.put("rma", rma);
                List<Map<String, Object>> lineRows = new ArrayList<>();
                for (CrmSalesReturnLine line : returnLines.find(
                        "tenantId = ?1 and rmaId = ?2 order by lineNo asc", tenantId, r.id).list()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put(CrmResponseKey.Json.LINE_NO, line.lineNo);
                    row.put(CrmResponseKey.Json.QTY, line.qty);
                    row.put(CrmResponseKey.Json.UNIT_PRICE, line.unitPrice);
                    row.put(CrmResponseKey.Json.ACCEPTED_AMOUNT, line.acceptedAmount);
                    row.put(CrmResponseKey.Json.RESTOCKING_FEE, line.restockingFee);
                    lineRows.add(row);
                }
                mergeData.put("lines", lineRows);
                mergeData.put("account", accountMap(tenantId, r.accountId));
            }
            case "ACCOUNT" -> {
                CrmAccount a = accounts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (a == null) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.ACCOUNT_ID, entityId.toString()));
                }
                inScope = dataScope.inScope(a.ownerEmployeeId, a.branchId, a.teamId, a.createdBy);
                if (!inScope) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.ACCOUNT_ID, entityId.toString()));
                }
                accountId = a.id;
                mergeData.put("account", accountMap(tenantId, a.id));
            }
            default -> throw CrmSupport.unprocessable(CrmErrorCode.CRM_DOCUMENT_ENTITY_UNSUPPORTED,
                Map.of(CrmResponseKey.Json.ENTITY_TYPE, entityType));
        }
        return new LoadedEntity(entityType, doctplEntityType(entityType), documentType, entityId,
            accountId, inScope, watermark, mergeData);
    }

    private Map<String, Object> accountMap(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return Map.of();
        }
        CrmAccount a = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (a == null) {
            return Map.of();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.ACCOUNT_CODE, a.accountCode);
        map.put(CrmResponseKey.Json.ACCOUNT_NAME, a.name);
        map.put(CrmResponseKey.Json.NAME, a.name);
        map.put(CrmResponseKey.Json.TAX_CODE, a.taxCode);
        map.put(CrmResponseKey.Json.PHONE, a.phone);
        map.put(CrmResponseKey.Json.EMAIL, a.email);
        map.put(CrmResponseKey.Json.CURRENCY_CODE, a.currencyCode);
        return map;
    }

    private static List<Map<String, Object>> lineMaps(List<CrmQuotationLine> lines) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (CrmQuotationLine l : lines) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(CrmResponseKey.Json.LINE_NO, l.lineNo);
            row.put(CrmResponseKey.Json.SKU_CODE, l.skuCode);
            row.put(CrmResponseKey.Json.DESCRIPTION, l.description);
            row.put(CrmResponseKey.Json.UOM_CODE, l.uomCode);
            row.put(CrmResponseKey.Json.QTY, l.qty);
            row.put(CrmResponseKey.Json.UNIT_PRICE, l.unitPrice);
            row.put(CrmResponseKey.Json.DISCOUNT_PCT, l.discountPct);
            row.put(CrmResponseKey.Json.TAX_RATE, l.taxRate);
            row.put(CrmResponseKey.Json.LINE_TOTAL, l.lineTotal);
            out.add(row);
        }
        return out;
    }

    private static List<Map<String, Object>> orderLineMaps(List<CrmSalesOrderLine> lines) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (CrmSalesOrderLine l : lines) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(CrmResponseKey.Json.LINE_NO, l.lineNo);
            row.put(CrmResponseKey.Json.SKU_CODE, l.skuCode);
            row.put(CrmResponseKey.Json.DESCRIPTION, l.description);
            row.put(CrmResponseKey.Json.UOM_CODE, l.uomCode);
            row.put(CrmResponseKey.Json.QTY, l.qty);
            row.put(CrmResponseKey.Json.DELIVERED_QTY, l.deliveredQty);
            row.put(CrmResponseKey.Json.UNIT_PRICE, l.unitPrice);
            row.put(CrmResponseKey.Json.DISCOUNT_PCT, l.discountPct);
            row.put(CrmResponseKey.Json.TAX_RATE, l.taxRate);
            row.put(CrmResponseKey.Json.LINE_TOTAL, l.lineTotal);
            out.add(row);
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Scope / lookup helpers
    // ------------------------------------------------------------------

    private boolean inScope(String entityType, UUID entityId) {
        if (entityId == null || entityType == null) {
            return false;
        }
        UUID tenantId = ctx.tenantId();
        return switch (entityType) {
            case "QUOTATION" -> {
                CrmQuotation q = quotations.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                yield q != null && dataScope.inScope(q.ownerEmployeeId, q.branchId, q.teamId,
                    q.createdBy);
            }
            case "SALES_ORDER" -> {
                CrmSalesOrder o = salesOrders.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                yield o != null && dataScope.inScope(o.ownerEmployeeId, o.branchId, o.teamId,
                    o.createdBy);
            }
            case "CONTRACT" -> {
                CrmContract c = contracts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                yield c != null && dataScope.inScope(c.ownerEmployeeId, c.branchId, c.teamId,
                    c.createdBy);
            }
            case "RMA" -> {
                CrmSalesReturn r = returns.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                if (r == null || r.accountId == null) {
                    yield false;
                }
                CrmAccount a = accounts.find("tenantId = ?1 and id = ?2", tenantId, r.accountId)
                    .firstResult();
                yield a != null && dataScope.inScope(a.ownerEmployeeId, a.branchId, a.teamId,
                    a.createdBy);
            }
            case "ACCOUNT" -> {
                CrmAccount a = accounts.find("tenantId = ?1 and id = ?2", tenantId, entityId)
                    .firstResult();
                yield a != null && dataScope.inScope(a.ownerEmployeeId, a.branchId, a.teamId,
                    a.createdBy);
            }
            default -> false;
        };
    }

    private CrmDocumentLink requireDocument(UUID tenantId, UUID id) {
        CrmDocumentLink link = id == null ? null
            : links.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
        if (link == null || !inScope(link.entityType, link.entityId)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_DOCUMENT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.DOCUMENT_ID, id == null ? "" : id.toString()));
        }
        return link;
    }

    private CrmEmailLog requireEmail(UUID tenantId, UUID id) {
        CrmEmailLog log = id == null ? null
            : emailLogs.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
        if (log == null || !inScope(log.entityType, log.entityId)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_EMAIL_NOT_FOUND,
                Map.of(CrmResponseKey.Json.EMAIL_LOG_ID, id == null ? "" : id.toString()));
        }
        return log;
    }

    private void recordRecipients(UUID tenantId, UUID actorId, CrmEmailLog log,
                                  LoadedEntity loaded, SendCrmEmailRequest req, List<String> to,
                                  List<String> cc, List<String> bcc, String language,
                                  Instant now) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("language", language);
        node.put("template_id", req.templateId() == null ? null : req.templateId().toString());
        node.put("template_code", CrmSupport.trimToNull(req.templateCode()));
        node.put("snapshot_id", req.snapshotId() == null ? null : req.snapshotId().toString());
        ArrayNode toNode = node.putArray("to");
        to.forEach(toNode::add);
        ArrayNode ccNode = node.putArray("cc");
        cc.forEach(ccNode::add);
        ArrayNode bccNode = node.putArray("bcc");
        bcc.forEach(bccNode::add);
        audit.recordDiff(tenantId, actorId, "EMAIL_LOG", log.id, "recipients", null, node,
            "EMAIL_SEND");
    }

    private JsonNode latestRecipients(UUID tenantId, UUID emailLogId) {
        CrmFieldDiff diff = fieldDiffs.find(
            "tenantId = ?1 and entityType = 'EMAIL_LOG' and entityId = ?2 and fieldName = 'recipients' "
                + "order by changedAt desc, id desc", tenantId, emailLogId).firstResult();
        return diff == null ? null : diff.newValue;
    }

    private static List<String> storedList(JsonNode node, String field) {
        List<String> out = new ArrayList<>();
        JsonNode array = node.path(field);
        if (array.isArray()) {
            for (JsonNode item : array) {
                if (item != null && !item.isNull() && !item.asText().isBlank()) {
                    out.add(item.asText());
                }
            }
        }
        return out;
    }

    private static UUID uuidOrNull(String raw) {
        if (raw == null || raw.isBlank() || "null".equals(raw)) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<String> validateRecipients(List<String> values, String field,
                                                   boolean required) {
        List<String> out = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                String trimmed = value == null ? null : value.trim();
                if (trimmed == null || trimmed.isEmpty()) {
                    continue;
                }
                if (trimmed.length() > 254 || !trimmed.contains("@") || trimmed.startsWith("@")
                    || trimmed.endsWith("@")) {
                    throw CrmSupport.validation(field, "VALIDATION_INVALID_EMAIL",
                        Map.of("value", trimmed));
                }
                out.add(trimmed);
            }
        }
        if (required && out.isEmpty()) {
            throw CrmSupport.validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return out;
    }

    private static ApiException mapDoctplError(ApiException e, String fallbackCode,
                                               String documentType) {
        if ("MODULE_DISABLED_FOR_TENANT".equals(e.getCode())) {
            return e;
        }
        int status = e.getStatusCode();
        if (status == 404) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.MODULE, "document-template");
            params.put(CrmResponseKey.Json.DOCUMENT_TYPE, documentType);
            return new ApiException(422, CrmErrorCode.CRM_DOCUMENT_TEMPLATE_UNAVAILABLE,
                "No active document template is available", params);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.DOCUMENT_TYPE, documentType);
        params.put("reason", e.getCode());
        int mapped = status == 400 || status == 409 || status == 422 ? status : 422;
        return new ApiException(mapped, fallbackCode, "Document template rejected the request",
            params);
    }

    // ------------------------------------------------------------------
    // Mapping / enum helpers
    // ------------------------------------------------------------------

    private static DocumentLinkDto toDocumentDto(CrmDocumentLink l) {
        return new DocumentLinkDto(l.id, l.entityType, l.entityId,
            l.documentType == null ? null : l.documentType.name(), l.templateCode,
            l.doctplSnapshotId, l.documentCode, l.format == null ? null : l.format.name(),
            l.watermarkMode == null ? null : l.watermarkMode.name(), l.status, l.issuedAt,
            l.createdAt);
    }

    private static EmailLogDto toEmailDto(CrmEmailLog l) {
        return new EmailLogDto(l.id, l.entityType, l.entityId, l.doctplEmailLogId,
            l.doctplSnapshotId, l.subject, l.status == null ? null : l.status.name(),
            l.recipientCount, l.sentAt, l.createdAt);
    }

    private static EmailSendResultDto toEmailResult(CrmEmailLog l) {
        return new EmailSendResultDto(l.id, l.status == null ? null : l.status.name(), l.subject,
            l.createdAt);
    }

    private static String normalizeEntityType(String raw) {
        String value = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (value.startsWith("CRM_")) {
            value = value.substring(4);
        }
        if (!SUPPORTED_ENTITY_TYPES.contains(value)) {
            throw CrmSupport.unprocessable(CrmErrorCode.CRM_DOCUMENT_ENTITY_UNSUPPORTED,
                Map.of(CrmResponseKey.Json.ENTITY_TYPE, raw == null ? "" : raw));
        }
        return value;
    }

    private static String stripCrmPrefix(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (!value.startsWith("CRM_")) {
            return null;
        }
        String stripped = value.substring(4);
        return stripped.isEmpty() ? null : stripped;
    }

    private static String doctplEntityType(String crmEntityType) {
        return "CRM_" + crmEntityType;
    }

    private static DocumentType documentTypeFor(String crmEntityType) {
        if (crmEntityType == null) {
            return DocumentType.OTHER;
        }
        return switch (crmEntityType) {
            case "QUOTATION" -> DocumentType.QUOTATION;
            case "SALES_ORDER" -> DocumentType.SALES_ORDER;
            case "CONTRACT" -> DocumentType.CONTRACT;
            case "RMA" -> DocumentType.RMA;
            case "ACCOUNT" -> DocumentType.AR_STATEMENT;
            default -> DocumentType.OTHER;
        };
    }

    private static CrmEntityType parseEntityType(String value) {
        try {
            return CrmEntityType.valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String normalizeFormat(String raw) {
        if (raw == null || raw.isBlank()) {
            return "PDF";
        }
        String format = raw.trim().toUpperCase(Locale.ROOT);
        if (!FORMATS.contains(format)) {
            throw CrmSupport.invalidEnum("format", FORMATS);
        }
        return format;
    }

    private static DocumentFormat parseFormat(String raw, String fallback) {
        String value = raw == null || raw.isBlank() ? fallback : raw.trim().toUpperCase(Locale.ROOT);
        try {
            return DocumentFormat.valueOf(value);
        } catch (IllegalArgumentException e) {
            return DocumentFormat.PDF;
        }
    }

    private static EmailLogStatus parseEmailStatus(String raw, EmailLogStatus fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return EmailLogStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static boolean inDateRange(Instant value, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (value == null) {
            return false;
        }
        LocalDate date = value.atZone(ZoneOffset.UTC).toLocalDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static Map<String, Object> documentSummary(CrmDocumentLink l) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.DOCUMENT_CODE, l.documentCode);
        map.put(CrmResponseKey.Json.DOCUMENT_TYPE, l.documentType == null ? null : l.documentType.name());
        map.put(CrmResponseKey.Json.FORMAT, l.format == null ? null : l.format.name());
        map.put(CrmResponseKey.Json.WATERMARK_MODE,
            l.watermarkMode == null ? null : l.watermarkMode.name());
        return map;
    }

    private static Map<String, Object> emailSummary(CrmEmailLog l) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.SUBJECT, l.subject);
        map.put(CrmResponseKey.Json.STATUS, l.status == null ? null : l.status.name());
        map.put(CrmResponseKey.Json.RECIPIENT_COUNT, l.recipientCount);
        return map;
    }
}
