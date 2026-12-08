package com.vn9melody.openerp.plugins.office.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.office.api.OfficeErrorCode;
import com.vn9melody.openerp.plugins.office.api.OfficeResponseKey;
import com.vn9melody.openerp.plugins.office.dto.CreateOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentPermissionDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentVersionDto;
import com.vn9melody.openerp.plugins.office.dto.ShareOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.dto.UpdateOfficeDocumentRequest;
import com.vn9melody.openerp.plugins.office.service.OfficeDocumentService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.server.multipart.FormValue;
import org.jboss.resteasy.reactive.server.multipart.MultipartFormDataInput;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Blocking
@Path("/api/v1/office/documents")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OfficeDocumentResource {

    /**
     * Sprint 19 G7: the old hardcoded 25 MB limit is now deployment config.
     * Keep `quarkus.http.limits.max-body-size` at or above this value
     * (application.properties links both to environment variables).
     */
    @ConfigProperty(name = "office.upload.max-bytes", defaultValue = "104857600")
    int maxUploadBytes;

    @Inject
    OfficeDocumentService service;

    @GET
    @RequirePermission("office:document:read")
    public ApiResponse<PagedData<OfficeDocumentDto>> list(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size,
            @QueryParam("doc_type") String docType,
            @QueryParam("search") String search) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENTS_FETCH_SUCCESS,
                "Office documents retrieved.",
                service.listPaged(page, size, docType, search));
    }

    @POST
    @RequirePermission("office:document:write")
    public ApiResponse<OfficeDocumentDto> create(CreateOfficeDocumentRequest request) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_CREATED,
                "Office document created.",
                service.create(request));
    }

    @GET
    @Path("/{id}")
    @RequirePermission("office:document:read")
    public ApiResponse<OfficeDocumentDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_FETCH_SUCCESS,
                "Office document retrieved.",
                service.get(id));
    }

    @GET
    @Path("/{id}/versions")
    @RequirePermission("office:document:read")
    public ApiResponse<ListData<OfficeDocumentVersionDto>> versions(@PathParam("id") UUID id) {
        return ApiResponse.successList(
                OfficeErrorCode.OFFICE_DOCUMENT_VERSIONS_FETCH_SUCCESS,
                "Office document versions retrieved.",
                service.versions(id));
    }

    @GET
    @Path("/{id}/permissions")
    @RequirePermission("office:document:write")
    public ApiResponse<ListData<OfficeDocumentPermissionDto>> permissions(@PathParam("id") UUID id) {
        return ApiResponse.successList(
                OfficeErrorCode.OFFICE_DOCUMENT_PERMISSIONS_FETCH_SUCCESS,
                "Office document permissions retrieved.",
                service.permissions(id));
    }

    @POST
    @Path("/{id}/permissions")
    @RequirePermission("office:document:write")
    public ApiResponse<OfficeDocumentPermissionDto> share(@PathParam("id") UUID id,
                                                          ShareOfficeDocumentRequest request) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_SHARED,
                "Office document shared.",
                service.share(id, request));
    }

    @DELETE
    @Path("/{id}/permissions/{permissionId}")
    @RequirePermission("office:document:write")
    public ApiResponse<OfficeDocumentService.PermissionRevocation> revoke(@PathParam("id") UUID id,
                                                                           @PathParam("permissionId") UUID permissionId) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_PERMISSION_REVOKED,
                "Office document permission revoked.",
                service.revoke(id, permissionId));
    }

    @PUT
    @Path("/{id}/content")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @RequirePermission("office:document:write")
    public ApiResponse<OfficeDocumentDto> uploadContent(@PathParam("id") UUID id, MultipartFormDataInput input) {
        FormValue file = firstFile(input);
        byte[] bytes;
        try (InputStream content = file.getFileItem().getInputStream()) {
            bytes = readBounded(content);
        } catch (IOException e) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED, "Cannot read the uploaded file",
                    Map.of(OfficeResponseKey.FIELD.key(), "file"));
        }
        Integer expectedVersion = strictIntValue(formValue(input, "expected_version"));
        String changeNote = formValue(input, "change_note");
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_SAVED,
                "Office document content saved.",
                service.uploadContent(id, bytes, file.getFileName(), changeNote, expectedVersion));
    }

    @GET
    @Path("/{id}/content")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @RequirePermission("office:document:read")
    public Response downloadContent(@PathParam("id") UUID id, @QueryParam("version") Integer version) {
        OfficeDocumentService.StoredContent content = service.downloadContent(id, version);
        String encodedName = URLEncoder.encode(content.fileName() == null ? "document.bin" : content.fileName(),
                StandardCharsets.UTF_8).replace("+", "%20");
        return Response.ok(content.bytes())
                .type(content.mimeType() == null ? MediaType.APPLICATION_OCTET_STREAM : content.mimeType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                .header("X-Content-Type-Options", "nosniff")
                .header("ETag", "\"" + content.checksumSha256() + "\"")
                .header("X-Document-Version", content.version())
                .build();
    }

    @PATCH
    @Path("/{id}")
    @RequirePermission("office:document:write")
    public ApiResponse<OfficeDocumentDto> update(@PathParam("id") UUID id, UpdateOfficeDocumentRequest request) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_SAVED,
                "Office document updated.",
                service.update(id, request));
    }

    @DELETE
    @Path("/{id}")
    @RequirePermission("office:document:delete")
    public ApiResponse<OfficeDocumentDto> delete(@PathParam("id") UUID id) {
        return ApiResponse.success(
                OfficeErrorCode.OFFICE_DOCUMENT_DELETED,
                "Office document deleted.",
                service.delete(id));
    }

    private byte[] readBounded(InputStream input) throws IOException {
        int maxBytes = maxUploadBytes > 0 ? maxUploadBytes : 104857600;
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(64 * 1024, maxBytes));
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = input.read(buf)) >= 0) {
            total += n;
            if (total > maxBytes) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_TOO_LARGE,
                        "Office file is too large",
                        Map.of(OfficeResponseKey.MAX_MB.key(), Math.max(1, (int) Math.ceil(maxBytes / (1024.0 * 1024.0)))));
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static FormValue firstFile(MultipartFormDataInput input) {
        if (input == null) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED, "A multipart file part is required",
                    Map.of(OfficeResponseKey.FIELD.key(), "file"));
        }
        Collection<FormValue> preferred = input.getValues().get("file");
        if (preferred != null) {
            for (FormValue part : preferred) {
                if (part.isFileItem() && part.getFileName() != null && !part.getFileName().isBlank()) {
                    return part;
                }
            }
        }
        return input.getValues().values().stream()
                .flatMap(Collection::stream)
                .filter(part -> part.isFileItem() && part.getFileName() != null && !part.getFileName().isBlank())
                .findFirst()
                .orElseThrow(() -> new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED,
                        "A multipart file part is required", Map.of(OfficeResponseKey.FIELD.key(), "file")));
    }

    private static String formValue(MultipartFormDataInput input, String name) {
        if (input == null) return null;
        return input.getValues().getOrDefault(name, List.of()).stream()
                .filter(part -> !part.isFileItem())
                .map(FormValue::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElse(null);
    }

    private static Integer strictIntValue(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_VERSION_INVALID,
                    "expected_version must be an integer",
                    Map.of(OfficeResponseKey.FIELD.key(), "expected_version"));
        }
    }
}
