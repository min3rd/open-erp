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
    void manifest22CarriesNoStringQueryOrTableDescriptors() throws Exception {
        Path manifestPath = (Files.exists(Path.of("plugin.json"))
                ? Path.of("plugin.json")
                : Path.of("plugins/office-webapp/plugin.json")).toAbsolutePath().normalize();
        JsonNode root = MAPPER.readTree(manifestPath.toFile());
        assertEquals("2.2", root.path("schema_version").asText());
        assertTrue(root.path("queries").isMissingNode(), "manifest 2.2 must not declare string query descriptors");

        for (JsonNode entity : root.path("entities")) {
            assertTrue(entity.path("table").isMissingNode(),
                    "entity " + entity.path("name").asText() + " must not declare a physical table string");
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
