package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessMode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessRouter;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.office.api.OfficeErrorCode;
import com.vn9melody.openerp.plugins.office.api.OfficeResponseKey;
import com.vn9melody.openerp.plugins.office.dto.CreateOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentPermissionDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentVersionDto;
import com.vn9melody.openerp.plugins.office.dto.ShareOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.UpdateOfficeDocumentRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@ApplicationScoped
public class OfficeDocumentService {

    private static final Set<String> MACRO_EXTENSIONS = Set.of("docm", "dotm", "xlsm", "xltm", "pptm", "potm");
    private static final Set<String> EXTENSIONS = Set.of(
            "docx", "doc", "dotx", "rtf", "odt", "xml", "xlsx", "pptx", "csv", "pdf");
    private static final Set<String> DOC_TYPES = Set.of("WORD", "EXCEL", "POWERPOINT", "CSV", "PDF");
    private static final Set<String> UPDATE_STATUSES = Set.of("ACTIVE", "ARCHIVED");
    private static final int MAX_TITLE_LEN = 255;
    private static final int MAX_FILENAME_LEN = 255;
    private static final int MAX_CHANGE_NOTE_LEN = 255;
    private static final long MAX_CONTENT_BYTES = 25L * 1024 * 1024;
    private static final int MAX_ZIP_ENTRIES = 5000;
    private static final long MAX_ZIP_UNCOMPRESSED_BYTES = 200L * 1024 * 1024;
    private static final int MAX_ZIP_RATIO = 120;
    private static final int PAGE_FETCH_SIZE = 100;
    private static final int MAX_FETCH_PAGES = 50;

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    OfficeBlobStore blobStore;

    @Inject
    Instance<PluginDataAccessRouter> router;

    @Inject
    Instance<PluginDbClient> dbClient;

    PluginDataAccessRouter directRouterOverride;
    PluginDbClient directDbClientOverride;

    public record StoredContent(byte[] bytes, String fileName, String mimeType, int version, String checksumSha256) {}

    public List<OfficeDocumentDto> list() {
        return listPaged(0, PAGE_FETCH_SIZE, null, null).getItems();
    }

    public PagedData<OfficeDocumentDto> listPaged(int page, int size, String docType, String search) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, PAGE_FETCH_SIZE));
        UUID userId = context.userId();
        Set<UUID> roleIds = context.roleIds();
        boolean platform = context.platform();

        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("exclude_status", "DELETED");
        String normalizedType = trim(docType);
        if (normalizedType != null && !normalizedType.isBlank()) {
            queryParams.put("doc_type", normalizedType.toUpperCase(Locale.ROOT));
        }
        String normalizedSearch = trim(search);
        if (normalizedSearch != null && !normalizedSearch.isBlank()) {
            queryParams.put("search", normalizedSearch);
        }

        List<OfficeDocumentDto> readable = new ArrayList<>();
        for (Map<String, Object> row : listAllPages("office.document.list", queryParams)) {
            OfficeDocumentDto doc = OfficeDocumentDto.from(row);
            if ("DELETED".equalsIgnoreCase(doc.status())) {
                continue;
            }
            List<OfficeDocumentPermissionDto> perms = (platform || OfficeAccessPolicy.isOwner(doc, userId))
                    ? List.of()
                    : permissionsOf(doc.id());
            if (OfficeAccessPolicy.canRead(doc, userId, roleIds, platform, perms)) {
                readable.add(doc);
            }
        }
        int total = readable.size();
        int from = Math.min(safePage * safeSize, total);
        int to = Math.min(from + safeSize, total);
        return PagedData.of(readable.subList(from, to), safePage, safeSize, total);
    }

    public OfficeDocumentDto get(UUID id) {
        return requireRead(id);
    }

    public OfficeDocumentDto create(CreateOfficeDocumentRequest request) {
        String title = trim(request == null ? null : request.title());
        if (title == null || title.isBlank()) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_TITLE_REQUIRED, "title is required");
        }
        if (title.length() > MAX_TITLE_LEN) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FIELD_TOO_LONG, "title exceeds maximum length",
                    Map.of(OfficeResponseKey.FIELD.key(), "title", OfficeResponseKey.MAX_LENGTH.key(), MAX_TITLE_LEN));
        }
        String filename = trim(request.originalFilename());
        if (filename == null || filename.isBlank()) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILENAME_REQUIRED, "original_filename is required",
                    Map.of(OfficeResponseKey.FIELD.key(), "original_filename"));
        }
        if (filename.length() > MAX_FILENAME_LEN) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FIELD_TOO_LONG,
                    "original_filename exceeds maximum length",
                    Map.of(OfficeResponseKey.FIELD.key(), "original_filename",
                            OfficeResponseKey.MAX_LENGTH.key(), MAX_FILENAME_LEN));
        }

        String extension = validateExtension(request.fileExtension(), filename);
        String filenameExt = extensionOf(filename);
        if (filenameExt != null && !filenameExt.equalsIgnoreCase(extension)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_DOC_EXTENSION_MISMATCH,
                    "file_extension does not match original_filename");
        }

        String expectedDocType = docTypeOf(extension);
        String docType = trim(request.docType());
        if (docType == null || docType.isBlank()) {
            docType = expectedDocType;
        } else {
            docType = docType.toUpperCase(Locale.ROOT);
            if (!DOC_TYPES.contains(docType) || !docType.equals(expectedDocType)) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_DOC_TYPE_INVALID, "Invalid doc_type");
            }
        }
        if (docType == null || !DOC_TYPES.contains(docType)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_DOC_TYPE_INVALID, "Invalid doc_type");
        }

        UUID userId = context.userId();
        Instant now = Instant.now();
        Map<String, Object> params = new HashMap<>();
        params.put("title", title);
        params.put("original_filename", filename);
        params.put("file_extension", extension);
        params.put("doc_type", docType);
        params.put("mime_type", defaultMime(null, extension));
        params.put("size_bytes", 0L);
        params.put("storage_key", "");
        params.put("checksum_sha256", "");
        params.put("current_version", 1);
        params.put("status", "ACTIVE");
        params.put("created_by", userId);
        params.put("updated_by", userId);
        params.put("created_at", now);
        params.put("updated_at", now);
        return OfficeDocumentDto.from(write("office.document.insert", params).first());
    }

    public OfficeDocumentDto update(UUID id, UpdateOfficeDocumentRequest request) {
        requireWrite(id);
        String title = trim(request == null ? null : request.title());
        String status = trim(request == null ? null : request.status());
        if ((title == null || title.isBlank()) && (status == null || status.isBlank())) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_TITLE_REQUIRED, "title or status is required");
        }
        if (title != null && title.length() > MAX_TITLE_LEN) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FIELD_TOO_LONG, "title exceeds maximum length",
                    Map.of(OfficeResponseKey.FIELD.key(), "title", OfficeResponseKey.MAX_LENGTH.key(), MAX_TITLE_LEN));
        }
        String normalizedStatus = null;
        if (status != null) {
            normalizedStatus = status.toUpperCase(Locale.ROOT);
            if (!UPDATE_STATUSES.contains(normalizedStatus)) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_STATUS_INVALID, "Invalid status");
            }
        }
        Map<String, Object> params = new HashMap<>();
        if (title != null && !title.isBlank()) params.put("title", title);
        if (normalizedStatus != null) params.put("status", normalizedStatus);
        params.put("updated_by", context.userId());
        params.put("updated_at", Instant.now());
        params.put("id", id);
        var result = write("office.document.update", params);
        if (result.isEmpty()) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Document not found");
        }
        return OfficeDocumentDto.from(result.first());
    }

    public OfficeDocumentDto delete(UUID id) {
        requireOwner(id);
        Instant now = Instant.now();
        Map<String, Object> params = new HashMap<>();
        params.put("status", "DELETED");
        params.put("deleted_at", now);
        params.put("updated_by", context.userId());
        params.put("updated_at", now);
        params.put("id", id);
        var result = write("office.document.delete", params);
        if (result.isEmpty()) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Document not found");
        }
        return OfficeDocumentDto.from(result.first());
    }

    public List<OfficeDocumentVersionDto> versions(UUID id) {
        requireRead(id);
        return listAllPages("office.version.list", Map.of("document_id", id)).stream()
                .map(OfficeDocumentVersionDto::from)
                .toList();
    }

    public OfficeDocumentDto uploadContent(UUID id, byte[] bytes, String fileName,
                                           String changeNote, Integer expectedVersion) {
        OfficeDocumentDto document = requireWrite(id);
        if (expectedVersion != null && expectedVersion != document.currentVersion()) {
            throw versionConflict(expectedVersion, document.currentVersion());
        }
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED, "A file part is required");
        }
        if (bytes.length > MAX_CONTENT_BYTES) {
            int actualMb = (int) Math.ceil(bytes.length / (1024.0 * 1024.0));
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_TOO_LARGE,
                    "Office file is too large",
                    Map.of(OfficeResponseKey.MAX_MB.key(), 25, OfficeResponseKey.ACTUAL_MB.key(), actualMb));
        }
        String trimmedNote = trim(changeNote);
        if (trimmedNote != null && trimmedNote.length() > MAX_CHANGE_NOTE_LEN) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FIELD_TOO_LONG,
                    "change_note exceeds maximum length",
                    Map.of(OfficeResponseKey.FIELD.key(), "change_note",
                            OfficeResponseKey.MAX_LENGTH.key(), MAX_CHANGE_NOTE_LEN));
        }
        validateMagic(document.fileExtension(), bytes);

        int currentVersion = document.currentVersion();
        int nextVersion = currentVersion + 1;
        UUID userId = context.userId();
        Instant now = Instant.now();
        OfficeBlobStore.StoredBinary stored = blobStore.put(
                context.tenantId(), id, nextVersion,
                fileName == null || fileName.isBlank() ? document.originalFilename() : fileName, bytes);

        Map<String, Object> versionParams = new HashMap<>();
        versionParams.put("document_id", id);
        versionParams.put("version_number", nextVersion);
        versionParams.put("size_bytes", stored.sizeBytes());
        versionParams.put("storage_key", stored.storageKey());
        versionParams.put("checksum_sha256", stored.checksumSha256());
        versionParams.put("change_note", trimmedNote);
        versionParams.put("created_by", userId);
        versionParams.put("created_at", now);

        Map<String, Object> documentParams = new HashMap<>();
        documentParams.put("size_bytes", stored.sizeBytes());
        documentParams.put("storage_key", stored.storageKey());
        documentParams.put("checksum_sha256", stored.checksumSha256());
        documentParams.put("current_version", nextVersion);
        documentParams.put("updated_by", userId);
        documentParams.put("updated_at", now);
        documentParams.put("id", id);
        documentParams.put("expected_version", currentVersion);

        try {
            List<PluginQueryResult> results = executeAtomicUploadBatch(documentParams, versionParams);
            PluginQueryResult updateResult = results.isEmpty() ? null : results.get(0);
            if (updateResult == null || updateResult.isEmpty()) {
                blobStore.delete(stored.storageKey());
                throw versionConflict(expectedVersion != null ? expectedVersion : currentVersion,
                        loadCurrentVersionOr(id, currentVersion));
            }
            return OfficeDocumentDto.from(updateResult.first());
        } catch (ApiException e) {
            blobStore.delete(stored.storageKey());
            throw e;
        } catch (RuntimeException e) {
            blobStore.delete(stored.storageKey());
            throw e;
        }
    }

    public StoredContent downloadContent(UUID id, Integer requestedVersion) {
        OfficeDocumentDto document = requireRead(id);
        int versionNumber = requestedVersion == null ? document.currentVersion() : requestedVersion;
        var result = query("office.version.get", Map.of(
                "document_id", id,
                "version_number", versionNumber));
        if (result.isEmpty()) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND,
                    "Document version not found", Map.of(OfficeResponseKey.VERSION.key(), versionNumber));
        }
        OfficeDocumentVersionDto version = OfficeDocumentVersionDto.from(result.first());
        byte[] bytes = blobStore.get(version.storageKey(), context.tenantId());
        String safeMime = defaultMime(null, document.fileExtension());
        return new StoredContent(bytes, document.originalFilename(), safeMime,
                version.versionNumber(), version.checksumSha256());
    }

    public List<OfficeDocumentPermissionDto> permissions(UUID id) {
        requireOwner(id);
        return permissionsOf(id);
    }

    public OfficeDocumentPermissionDto share(UUID id, ShareOfficeDocumentRequest request) {
        OfficeDocumentDto document = requireOwner(id);
        String subjectType = trim(request == null ? null : request.subjectType());
        String permission = trim(request == null ? null : request.permission());
        subjectType = subjectType == null ? null : subjectType.toUpperCase(Locale.ROOT);
        permission = permission == null ? null : permission.toUpperCase(Locale.ROOT);
        if (!"USER".equals(subjectType) && !"ROLE".equals(subjectType)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_SUBJECT_TYPE_INVALID, "subject_type must be USER or ROLE",
                    Map.of(OfficeResponseKey.FIELD.key(), "subject_type"));
        }
        if (!"READ".equals(permission) && !"WRITE".equals(permission)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_PERMISSION_INVALID, "permission must be READ or WRITE",
                    Map.of(OfficeResponseKey.FIELD.key(), "permission"));
        }
        if (request.subjectId() == null) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_SUBJECT_ID_REQUIRED, "subject_id is required",
                    Map.of(OfficeResponseKey.FIELD.key(), "subject_id"));
        }
        if ("USER".equals(subjectType) && request.subjectId().equals(document.createdBy())) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_OWNER_SHARE_REDUNDANT, "owner already has full access");
        }
        String finalSubjectType = subjectType;
        boolean exists = permissionsOf(id).stream().anyMatch(existing ->
                finalSubjectType.equalsIgnoreCase(existing.subjectType())
                        && request.subjectId().equals(existing.subjectId()));
        if (exists) {
            throw new ApiException(409, OfficeErrorCode.OFFICE_PERMISSION_DUPLICATE,
                    "Permission already exists for this subject");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("document_id", id);
        params.put("subject_type", subjectType);
        params.put("subject_id", request.subjectId());
        params.put("permission", permission);
        params.put("created_by", context.userId());
        params.put("created_at", Instant.now());
        return OfficeDocumentPermissionDto.from(write("office.permission.insert", params).first());
    }

    public PermissionRevocation revoke(UUID id, UUID permissionId) {
        requireOwner(id);
        if (permissionId == null) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Permission not found");
        }
        var result = write("office.permission.delete", Map.of("id", permissionId, "document_id", id));
        if (result.affectedRows() == 0) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Permission not found");
        }
        return new PermissionRevocation(permissionId, true);
    }

    public record PermissionRevocation(UUID id, boolean revoked) {}

    private List<OfficeDocumentPermissionDto> permissionsOf(UUID id) {
        return listAllPages("office.permission.list", Map.of("document_id", id)).stream()
                .map(OfficeDocumentPermissionDto::from)
                .toList();
    }

    private List<Map<String, Object>> listAllPages(String queryId, Map<String, Object> baseParams) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 0; page < MAX_FETCH_PAGES; page++) {
            Map<String, Object> params = new HashMap<>(baseParams);
            params.put("page", page);
            params.put("size", PAGE_FETCH_SIZE);
            List<Map<String, Object>> rows = query(queryId, params).rows();
            all.addAll(rows);
            if (rows.size() < PAGE_FETCH_SIZE) {
                break;
            }
        }
        return all;
    }

    private OfficeDocumentDto requireRead(UUID id) {
        OfficeDocumentDto document = loadDocument(id);
        List<OfficeDocumentPermissionDto> perms = (context.platform() || OfficeAccessPolicy.isOwner(document, context.userId()))
                ? List.of()
                : permissionsOf(id);
        if (!OfficeAccessPolicy.canRead(document, context.userId(), context.roleIds(), context.platform(), perms)) {
            throw new ApiException(403, OfficeErrorCode.OFFICE_FORBIDDEN, "Office document access denied");
        }
        return document;
    }

    private OfficeDocumentDto requireWrite(UUID id) {
        OfficeDocumentDto document = loadDocument(id);
        List<OfficeDocumentPermissionDto> perms = (context.platform() || OfficeAccessPolicy.isOwner(document, context.userId()))
                ? List.of()
                : permissionsOf(id);
        if (!OfficeAccessPolicy.canWrite(document, context.userId(), context.roleIds(), context.platform(), perms)) {
            throw new ApiException(403, OfficeErrorCode.OFFICE_FORBIDDEN, "Office document write denied");
        }
        return document;
    }

    private OfficeDocumentDto requireOwner(UUID id) {
        OfficeDocumentDto document = loadDocument(id);
        if (!OfficeAccessPolicy.canManage(document, context.userId(), context.platform())) {
            throw new ApiException(403, OfficeErrorCode.OFFICE_FORBIDDEN, "Only the owner can manage sharing");
        }
        return document;
    }

    private OfficeDocumentDto loadDocument(UUID id) {
        if (id == null) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Document not found");
        }
        var result = query("office.document.get", Map.of("id", id));
        if (result.isEmpty()) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Document not found");
        }
        OfficeDocumentDto document = OfficeDocumentDto.from(result.first());
        if ("DELETED".equalsIgnoreCase(document.status())) {
            throw new ApiException(404, OfficeErrorCode.OFFICE_DOCUMENT_NOT_FOUND, "Document not found");
        }
        return document;
    }

    private int loadCurrentVersionOr(UUID id, int fallback) {
        try {
            var result = query("office.document.get", Map.of("id", id));
            return result.isEmpty() ? fallback : OfficeDocumentDto.from(result.first()).currentVersion();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, OfficeSqlBuilder.build(queryId, params, context.tenantId()), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, OfficeSqlBuilder.build(queryId, params, context.tenantId()), params);
    }

    private List<PluginQueryResult> executeAtomicUploadBatch(Map<String, Object> documentParams,
                                                             Map<String, Object> versionParams) {
        if (isDirectMode()) {
            PluginDbClient directDb = resolveDbClient();
            UUID tenantId = context.tenantId();
            PluginSqlQuery updateSql = OfficeSqlBuilder.build("office.document.update", documentParams, tenantId);
            PluginSqlQuery versionSql = OfficeSqlBuilder.build("office.version.insert", versionParams, tenantId);
            return directDb.transaction(session -> {
                List<Map<String, Object>> updatedRows = session.writeReturningMaps(
                        updateSql.sql(), updateSql.args().toArray());
                if (updatedRows.isEmpty()) {
                    return List.of(new PluginQueryResult(List.of(), 0, 0));
                }
                List<Map<String, Object>> versionRows = session.writeReturningMaps(
                        versionSql.sql(), versionSql.args().toArray());
                return List.of(
                        new PluginQueryResult(updatedRows, 0, updatedRows.size()),
                        new PluginQueryResult(versionRows, 0, versionRows.size()));
            });
        }
        return client.executeBatch(List.of(
                new PluginDataClient.BatchStatement("office.document.update", documentParams),
                new PluginDataClient.BatchStatement("office.version.insert", versionParams)), null);
    }

    private boolean isDirectMode() {
        PluginDataAccessRouter active = directRouterOverride;
        if (active == null && router != null && !router.isUnsatisfied()) {
            active = router.get();
        }
        return active != null && active.mode() == PluginDataAccessMode.DIRECT;
    }

    private PluginDbClient resolveDbClient() {
        if (directDbClientOverride != null) {
            return directDbClientOverride;
        }
        if (dbClient != null && !dbClient.isUnsatisfied()) {
            return dbClient.get();
        }
        throw new IllegalStateException("PluginDbClient is required in DIRECT mode");
    }

    private static ApiException versionConflict(int expectedVersion, int currentVersion) {
        Map<String, Object> params = new HashMap<>();
        params.put(OfficeResponseKey.EXPECTED_VERSION.key(), expectedVersion);
        params.put(OfficeResponseKey.CURRENT_VERSION.key(), currentVersion);
        return new ApiException(409, OfficeErrorCode.OFFICE_VERSION_CONFLICT, "Document version conflict", params);
    }

    static String validateExtension(String rawExtension, String filename) {
        String extension = trim(rawExtension);
        if (extension == null) {
            extension = extensionOf(filename);
        }
        extension = extension == null ? null : extension.toLowerCase(Locale.ROOT);
        if (extension != null && MACRO_EXTENSIONS.contains(extension)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_MACRO_FILE_UNSUPPORTED,
                    "Macro-enabled office documents are not supported",
                    Map.of(OfficeResponseKey.EXTENSION.key(), extension));
        }
        if (extension == null || !EXTENSIONS.contains(extension)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_UNSUPPORTED_EXTENSION,
                    "Unsupported office extension");
        }
        return extension;
    }

    static void validateMagic(String extension, byte[] bytes) {
        boolean zip = bytes.length >= 4 && bytes[0] == 0x50 && bytes[1] == 0x4b
                && ((bytes[2] == 0x03 && bytes[3] == 0x04) || (bytes[2] == 0x05 && bytes[3] == 0x06));
        boolean ole2 = bytes.length >= 8
                && (bytes[0] & 0xff) == 0xd0 && (bytes[1] & 0xff) == 0xcf
                && (bytes[2] & 0xff) == 0x11 && (bytes[3] & 0xff) == 0xe0
                && (bytes[4] & 0xff) == 0xa1 && (bytes[5] & 0xff) == 0xb1
                && (bytes[6] & 0xff) == 0x1a && (bytes[7] & 0xff) == 0xe1;
        boolean pdf = bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
        String head = textHead(bytes);
        boolean rtf = head.startsWith("{\\rtf");
        boolean xml = head.startsWith("<?xml") || head.startsWith("<pkg:") || head.startsWith("<w:worddocument") || head.startsWith("<worddocument");
        boolean html = head.startsWith("<!doctype") || head.startsWith("<html") || head.startsWith("<meta")
                || head.startsWith("mime-version:") || head.startsWith("from:");
        String ext = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        boolean valid = switch (ext) {
            case "docx", "dotx", "odt", "xlsx", "pptx" -> zip;
            case "rtf" -> rtf;
            case "xml" -> xml;
            case "doc" -> ole2 || rtf || zip || xml || html;
            case "pdf" -> pdf;
            case "csv" -> !containsNul(bytes);
            default -> zip || ole2 || pdf || !containsNul(bytes);
        };
        if (!valid) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_INVALID_MAGIC_BYTES,
                    "File signature does not match its extension",
                    Map.of(OfficeResponseKey.EXTENSION.key(), ext));
        }
        if (zip && (ext.equals("docx") || ext.equals("dotx") || ext.equals("odt")
                || ext.equals("xlsx") || ext.equals("pptx") || ext.equals("doc"))) {
            inspectZipArchive(ext, bytes);
        }
    }

    private static void inspectZipArchive(String ext, byte[] bytes) {
        long totalUncompressed = 0L;
        int entryCount = 0;
        byte[] buffer = new byte[8192];
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_TOO_LARGE,
                            "Zip archive exceeds maximum entry count");
                }
                String name = entry.getName() == null ? "" : entry.getName().toLowerCase(Locale.ROOT);
                if (name.endsWith("vbaproject.bin")) {
                    throw new ApiException(400, OfficeErrorCode.OFFICE_MACRO_FILE_UNSUPPORTED,
                            "Macro-enabled office documents are not supported",
                            Map.of(OfficeResponseKey.EXTENSION.key(), ext));
                }
                int read;
                while ((read = zis.read(buffer)) > 0) {
                    totalUncompressed += read;
                    if (totalUncompressed > MAX_ZIP_UNCOMPRESSED_BYTES
                            || (bytes.length > 0 && totalUncompressed / bytes.length > MAX_ZIP_RATIO
                            && totalUncompressed > 1024 * 1024)) {
                        throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_TOO_LARGE,
                                "Archive uncompressed size exceeds limit");
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_INVALID_MAGIC_BYTES,
                    "Malformed zip container", Map.of(OfficeResponseKey.EXTENSION.key(), ext));
        }
        if (entryCount == 0 && !(bytes.length == 22 && bytes[2] == 0x05 && bytes[3] == 0x06)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_INVALID_MAGIC_BYTES,
                    "Archive contains no readable entries", Map.of(OfficeResponseKey.EXTENSION.key(), ext));
        }
    }

    private static String textHead(byte[] bytes) {
        if (bytes.length == 0 || containsNul(sliceHead(bytes, 64))) return "";
        String sample = new String(bytes, 0, Math.min(bytes.length, 512), StandardCharsets.UTF_8);
        if (!sample.isEmpty() && sample.charAt(0) == '\uFEFF') sample = sample.substring(1);
        return sample.trim().toLowerCase(Locale.ROOT);
    }

    private static byte[] sliceHead(byte[] bytes, int max) {
        int len = Math.min(bytes.length, max);
        byte[] out = new byte[len];
        System.arraycopy(bytes, 0, out, 0, len);
        return out;
    }

    private static boolean containsNul(byte[] bytes) {
        for (byte value : bytes) if (value == 0) return true;
        return false;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 || dot == filename.length() - 1 ? null : filename.substring(dot + 1);
    }

    static String docTypeOf(String extension) {
        return switch (extension) {
            case "docx", "doc", "dotx", "rtf", "odt", "xml" -> "WORD";
            case "xlsx" -> "EXCEL";
            case "pptx" -> "POWERPOINT";
            case "csv" -> "CSV";
            case "pdf" -> "PDF";
            default -> null;
        };
    }

    static String defaultMime(String ignoredClientMime, String extension) {
        return switch (extension == null ? "" : extension.toLowerCase(Locale.ROOT)) {
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "dotx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.template";
            case "doc" -> "application/msword";
            case "rtf" -> "application/rtf";
            case "odt" -> "application/vnd.oasis.opendocument.text";
            case "xml" -> "application/xml";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "csv" -> "text/csv; charset=utf-8";
            case "pdf" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }
}
