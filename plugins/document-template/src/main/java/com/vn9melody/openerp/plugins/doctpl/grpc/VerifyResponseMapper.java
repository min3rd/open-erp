package com.vn9melody.openerp.plugins.doctpl.grpc;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

/**
 * B3 / HANDOFF-S21-076: maps the typed {@code QrVerifyResultDto} fields that the
 * pre-gRPC public JSON response exposed onto the canonical proto message.
 *
 * <p>The proto carries a {@code repeated string masked_fields} instead of a free
 * form map; each entry is {@code <field>=<value>} so the Core public edge can
 * rebuild the original JSON object with string values only. Warning codes are
 * forwarded verbatim — no localized text or Vietnamese literal is ever put on
 * the wire.</p>
 */
public final class VerifyResponseMapper {

    private VerifyResponseMapper() {}

    public static List<String> maskedFields(JsonNode masked) {
        List<String> fields = new ArrayList<>();
        if (masked == null || !masked.isObject()) {
            return fields;
        }
        masked.fields().forEachRemaining(entry ->
                fields.add(entry.getKey() + "=" + (entry.getValue() == null
                        ? "" : entry.getValue().asText())));
        return fields;
    }

    public static List<String> warnings(List<String> warnings) {
        return warnings == null ? List.of() : List.copyOf(warnings);
    }
}
