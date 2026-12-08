package com.vn9melody.openerp.plugins.office.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.office.api.OfficeErrorCode;
import com.vn9melody.openerp.plugins.office.api.OfficeResponseKey;
import com.vn9melody.openerp.plugins.office.service.OfficePdfDecryptService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.multipart.FormValue;
import org.jboss.resteasy.reactive.server.multipart.MultipartFormDataInput;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Sprint 19 / BUG-307: server-side fallback that decrypts password-protected
 * PDFs with PDFBox. The endpoint returns the PDF bytes directly (never a JSON
 * envelope) and forbids caching. Passwords travel only in the multipart body
 * and are never logged.
 */
@Blocking
@Path("/api/v1/office/pdf")
public class OfficePdfResource {

    /** JAX-RS has no constant for PDF; keep the media type in one place. */
    private static final String APPLICATION_PDF = "application/pdf";

    @Inject
    OfficePdfDecryptService service;

    @POST
    @Path("/decrypt")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(APPLICATION_PDF)
    @RequirePermission("office:document:read")
    public Response decrypt(MultipartFormDataInput input) {
        FormValue file = firstFile(input);
        byte[] bytes;
        try (InputStream content = file.getFileItem().getInputStream()) {
            bytes = service.readBounded(content);
        } catch (IOException failure) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED,
                    "Cannot read the uploaded file", Map.of(OfficeResponseKey.FIELD.key(), "file"));
        }
        byte[] decrypted = service.decrypt(bytes, passwordValue(input));
        return Response.ok(decrypted)
                .type(APPLICATION_PDF)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .build();
    }

    private static FormValue firstFile(MultipartFormDataInput input) {
        if (input == null) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED,
                    "A multipart file part is required", Map.of(OfficeResponseKey.FIELD.key(), "file"));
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

    /** Passwords are returned verbatim; only a missing part means "no password". */
    private static String passwordValue(MultipartFormDataInput input) {
        if (input == null) {
            return null;
        }
        return input.getValues().getOrDefault("password", List.of()).stream()
                .filter(part -> !part.isFileItem())
                .map(FormValue::getValue)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
}
