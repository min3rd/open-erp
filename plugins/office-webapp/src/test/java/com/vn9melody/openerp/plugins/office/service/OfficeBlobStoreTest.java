package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfficeBlobStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void storesReadsAndDeletesBinaryUnderTenantPrefix() {
        OfficeBlobStore store = new OfficeBlobStore();
        store.storageDir = java.util.Optional.of(tempDir.toString());
        UUID tenantId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        byte[] content = "PK\u0003\u0004office-binary".getBytes();

        OfficeBlobStore.StoredBinary stored = store.put(tenantId, documentId, 2, "Báo cáo Q4.docx", content);

        assertTrue(stored.storageKey().startsWith(tenantId + "/office/" + documentId + "/v2_"));
        assertTrue(stored.storageKey().endsWith(".docx"));
        assertEquals(content.length, stored.sizeBytes());
        assertEquals(64, stored.checksumSha256().length());
        assertArrayEquals(content, store.get(stored.storageKey(), tenantId));

        store.delete(stored.storageKey());
        assertThrows(ApiException.class, () -> store.get(stored.storageKey(), tenantId));
    }

    @Test
    void rejectsUnsafeStorageKeyAndCrossTenantAccess() {
        OfficeBlobStore store = new OfficeBlobStore();
        store.storageDir = java.util.Optional.of(tempDir.toString());
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        assertThrows(ApiException.class, () -> store.get("../../secret.txt"));

        OfficeBlobStore.StoredBinary stored = store.put(tenantA, documentId, 1, "a.docx", new byte[] { 1, 2, 3 });
        assertThrows(ApiException.class, () -> store.get(stored.storageKey(), tenantB));
    }

    @Test
    void tenantPrefixSeparatesBlobsAndGeneratesUniqueKeysPerWrite() {
        OfficeBlobStore store = new OfficeBlobStore();
        UUID documentId = UUID.randomUUID();
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        String keyA = store.keyFor(tenantA, documentId, 1, "a.docx");
        String keyB = store.keyFor(tenantB, documentId, 1, "a.docx");
        assertTrue(keyA.startsWith(tenantA + "/office/"));
        assertTrue(keyB.startsWith(tenantB + "/office/"));
        assertNotEquals(keyA, keyB);
        assertNotEquals(
                store.uniqueKeyFor(tenantA, documentId, 1, "a.docx"),
                store.uniqueKeyFor(tenantA, documentId, 1, "a.docx"));
    }

    @Test
    void sanitizesUnicodeAndDotSequencesWithinLengthLimit() {
        OfficeBlobStore store = new OfficeBlobStore();
        String key = store.keyFor(UUID.randomUUID(), UUID.randomUUID(), 1, "Báo cáo Q4.docx");
        assertTrue(key.endsWith("_B_o_c_o_Q4.docx"));

        String dotKey = store.keyFor(UUID.randomUUID(), UUID.randomUUID(), 1, "draft..v2.docx");
        assertTrue(dotKey.endsWith("_draft_v2.docx"));

        String longName = "a".repeat(300) + ".docx";
        String capped = store.uniqueKeyFor(UUID.randomUUID(), UUID.randomUUID(), 1, longName);
        assertTrue(capped.length() < 300);
        assertTrue(capped.endsWith(".docx"));
    }
}
