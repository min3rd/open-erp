package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.office.api.OfficeErrorCode;
import com.vn9melody.openerp.plugins.office.api.OfficeResponseKey;
import jakarta.enterprise.context.ApplicationScoped;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/**
 * Server-side PDF password decryptor for the office viewer (Sprint 19 /
 * BUG-307). PDFBox opens the uploaded document in memory, removes the security
 * handler and serializes a decrypted copy. The password is used only for that
 * single open call; it is never logged, persisted or echoed back.
 */
@ApplicationScoped
public class OfficePdfDecryptService {

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F', '-'};
    private static final long DEFAULT_MAX_BYTES = 100L * 1024 * 1024;

    @ConfigProperty(name = "office.pdf.decrypt.max-bytes", defaultValue = "104857600")
    long maxBytes;

    /** Reads the multipart file part while enforcing the configured limit. */
    public byte[] readBounded(InputStream input) throws IOException {
        long limit = maxBytes > 0 ? maxBytes : DEFAULT_MAX_BYTES;
        ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.min(64 * 1024, limit));
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) >= 0) {
            total += read;
            if (total > limit) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_TOO_LARGE,
                        "PDF is too large to decrypt",
                        Map.of(OfficeResponseKey.MAX_MB.key(),
                                Math.max(1, (int) Math.ceil(limit / (1024.0 * 1024.0)))));
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    /**
     * Returns the original bytes when the PDF is not encrypted, otherwise a
     * decrypted copy. A locked PDF without a password is distinguished from a
     * locked PDF with a wrong password.
     */
    public byte[] decrypt(byte[] bytes, String password) {
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_FILE_REQUIRED,
                    "A PDF file is required", Map.of(OfficeResponseKey.FIELD.key(), "file"));
        }
        if (!hasPdfMagic(bytes)) {
            throw new ApiException(400, OfficeErrorCode.OFFICE_INVALID_MAGIC_BYTES,
                    "The uploaded file is not a PDF", Map.of(OfficeResponseKey.EXTENSION.key(), "pdf"));
        }
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (!document.isEncrypted()) {
                return bytes;
            }
            return stripped(document);
        } catch (InvalidPasswordException locked) {
            if (password == null || password.isEmpty()) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_PDF_PASSWORD_REQUIRED,
                        "A password is required to decrypt this PDF", Map.of());
            }
            try (PDDocument document = Loader.loadPDF(bytes, password)) {
                return stripped(document);
            } catch (InvalidPasswordException wrongPassword) {
                throw new ApiException(400, OfficeErrorCode.OFFICE_PDF_INVALID_PASSWORD,
                        "The PDF password is incorrect", Map.of());
            } catch (IOException failure) {
                throw decryptFailed();
            }
        } catch (IOException failure) {
            throw decryptFailed();
        }
    }

    private static byte[] stripped(PDDocument document) throws IOException {
        document.setAllSecurityToBeRemoved(true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.save(out);
        return out.toByteArray();
    }

    private static boolean hasPdfMagic(byte[] bytes) {
        if (bytes.length < PDF_MAGIC.length) {
            return false;
        }
        for (int index = 0; index < PDF_MAGIC.length; index++) {
            if (bytes[index] != PDF_MAGIC[index]) {
                return false;
            }
        }
        return true;
    }

    private static ApiException decryptFailed() {
        return new ApiException(400, OfficeErrorCode.OFFICE_PDF_DECRYPT_FAILED,
                "The PDF could not be decrypted", Map.of());
    }
}
