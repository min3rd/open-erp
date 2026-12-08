package com.vn9melody.openerp.modules.plugin.runtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / FEAT-68 D-05: reads the on-premise bundle manifest and verifies
 * every pinned SHA-256 before the catalog seeder writes anything. The installer
 * never writes DB rows; the bundle manifest is the only source.
 */
@ApplicationScoped
@Startup
public class OnpremBundleRegistry {

    private static final Logger LOG = Logger.getLogger(OnpremBundleRegistry.class);

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.plugin.bundle-manifest",
            defaultValue = "/opt/openerp/onprem-bundle.json")
    String bundleManifestPath;

    @ConfigProperty(name = "openerp.plugin.manifests.dir",
            defaultValue = "/opt/openerp/plugin-manifests")
    String manifestsDir;

    public record BundlePlugin(String key, String version, JsonNode manifest, JsonNode bundleEntry) {}

    public record Bundle(String bundleVersion, String appVersion, List<BundlePlugin> plugins) {
        public static Bundle empty() {
            return new Bundle(null, null, List.of());
        }
    }

    public Optional<Bundle> load() {
        Path path = Path.of(bundleManifestPath);
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            JsonNode root = objectMapper.readTree(Files.readString(path, StandardCharsets.UTF_8));
            List<BundlePlugin> plugins = new ArrayList<>();
            for (JsonNode entry : root.path("plugins")) {
                String key = entry.path("key").asText("");
                if (key.isBlank()) {
                    continue;
                }
                plugins.add(new BundlePlugin(key, entry.path("version").asText(""),
                        readManifest(key, entry), entry));
            }
            return Optional.of(new Bundle(root.path("bundle_version").asText(null),
                    root.path("app_version").asText(null), List.copyOf(plugins)));
        } catch (IOException e) {
            throw new IllegalStateException("PLUGIN_CATALOG_SEED_FAILED: cannot read bundle manifest "
                    + bundleManifestPath + ": " + e.getMessage(), e);
        }
    }

    private JsonNode readManifest(String key, JsonNode entry) throws IOException {
        byte[] bytes = readManifestBytes(key, entry);
        String expected = entry.path("manifest_sha256").asText("");
        if (!expected.isBlank() && !expected.equalsIgnoreCase(sha256(bytes))) {
            throw new IllegalStateException("PLUGIN_MANIFEST_CHECKSUM_MISMATCH: " + key
                    + " expected " + expected + " actual " + sha256(bytes));
        }
        JsonNode manifest = objectMapper.readTree(new String(bytes, StandardCharsets.UTF_8));
        verifyMigrations(key, manifest, entry.path("migrations_sha256").asText(""));
        return manifest;
    }

    private byte[] readManifestBytes(String key, JsonNode entry) throws IOException {
        String declared = entry.path("manifest_path").asText("");
        if (!declared.isBlank()) {
            Path path = Path.of(declared);
            if (!Files.isRegularFile(path)) {
                throw new IOException("manifest_path does not exist: " + declared);
            }
            return Files.readAllBytes(path);
        }
        Path candidates = Path.of(manifestsDir, key + ".json");
        if (Files.isRegularFile(candidates)) {
            return Files.readAllBytes(candidates);
        }
        String classpath = "META-INF/openerp/plugin-manifests/" + key + ".json";
        try (InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(classpath)) {
            if (stream == null) {
                throw new IOException("plugin manifest not found for " + key
                        + " (looked at " + candidates + " and classpath:" + classpath + ")");
            }
            return stream.readAllBytes();
        }
    }

    private void verifyMigrations(String key, JsonNode manifest, String expected) {
        if (expected == null || expected.isBlank()) {
            return;
        }
        String actual = migrationsHash(manifest);
        if (!expected.equalsIgnoreCase(actual)) {
            throw new IllegalStateException("PLUGIN_MANIFEST_CHECKSUM_MISMATCH: " + key
                    + " migrations expected " + expected + " actual " + actual);
        }
    }

    /** Deterministic hash over sorted {@code file:checksum} migration pairs. */
    public static String migrationsHash(JsonNode manifest) {
        List<String> pairs = new ArrayList<>();
        for (JsonNode migration : manifest.path("migrations")) {
            String file = migration.path("file").asText("");
            String checksum = migration.path("checksum").asText("");
            if (!file.isBlank() && !checksum.isBlank()) {
                pairs.add(file + ":" + checksum);
            }
        }
        pairs.sort(String::compareTo);
        return sha256(String.join("\n", pairs).getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
