package com.vn9melody.openerp.plugins.office.manifest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginManifestContractTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void everyQueryIncludesIdAndEveryListQueryDeclaresPage() throws Exception {
        Path manifestPath = (Files.exists(Path.of("plugin.json"))
                ? Path.of("plugin.json")
                : Path.of("plugins/office-webapp/plugin.json")).toAbsolutePath().normalize();
        JsonNode root = MAPPER.readTree(manifestPath.toFile());
        JsonNode queries = root.path("queries");
        assertTrue(queries.isArray() && queries.size() == 11, "Expected 11 office queries");

        for (JsonNode query : queries) {
            String id = query.path("id").asText();
            String op = query.path("operation").asText();
            if ("LIST".equals(op) || "GET".equals(op)) {
                Set<String> cols = stringSet(query.path("select"));
                assertTrue(cols.isEmpty() || cols.contains("id"), "Query " + id + " select must include id");
            } else {
                Set<String> cols = stringSet(query.path("returning"));
                assertTrue(cols.isEmpty() || cols.contains("id"), "Query " + id + " returning must include id");
            }
            if ("LIST".equals(op)) {
                assertTrue(query.path("page").isObject(), "List query " + id + " must declare page block");
            }
        }

        Path migBase = manifestPath.getParent().resolve("migrations");
        for (JsonNode mig : root.path("migrations")) {
            assertTrue(Files.exists(migBase.resolve(mig.path("file").asText())),
                    "Missing migration " + mig.path("file").asText());
        }
        assertEquals(4, root.path("migrations").size());
    }

    private static Set<String> stringSet(JsonNode array) {
        Set<String> values = new HashSet<>();
        if (array.isArray()) {
            array.forEach(item -> values.add(item.asText()));
        }
        return values;
    }
}
