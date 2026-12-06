package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Minimal, dependency-free merge expression engine used by HTML/PDF/DOCX
 * renderers. Supports paths, formatters, loops, conditionals and aggregates:
 * {{source.field}}, {{source.field | formatCurrency}}, {{#each lines}}...{{/each}},
 * {{#if condition}}...{{/if}}, {{sum lines.amount}}.
 */
public final class TemplateExpressions {

    private TemplateExpressions() {}

    public static String render(String template, JsonNode context, int page, int pages,
                                FormatterService formatters) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        return renderSection(template, context, null, 0, page, pages, formatters);
    }

    private static String renderSection(String template, JsonNode root, JsonNode item, int index,
                                        int page, int pages, FormatterService formatters) {
        StringBuilder output = new StringBuilder();
        int cursor = 0;
        while (cursor < template.length()) {
            int each = template.indexOf("{{#each ", cursor);
            int ifStart = template.indexOf("{{#if ", cursor);
            int start;
            boolean eachBlock;
            if (each < 0 && ifStart < 0) {
                start = -1;
                eachBlock = false;
            } else if (each < 0) {
                start = ifStart;
                eachBlock = false;
            } else if (ifStart < 0) {
                start = each;
                eachBlock = true;
            } else {
                eachBlock = each < ifStart;
                start = Math.min(each, ifStart);
            }
            if (start < 0) {
                output.append(renderPlain(template.substring(cursor), root, item, index, page, pages, formatters));
                break;
            }
            output.append(renderPlain(template.substring(cursor, start), root, item, index, page, pages, formatters));
            int openEnd = template.indexOf("}}", start);
            if (openEnd < 0) {
                output.append(template.substring(start));
                break;
            }
            String blockTag = template.substring(start + 2, openEnd).trim();
            String endTag = eachBlock ? "{{/each}}" : "{{/if}}";
            int close = findMatching(template, openEnd + 2, eachBlock ? "{{#each " : "{{#if ", endTag);
            if (close < 0) {
                output.append(template.substring(start));
                break;
            }
            String body = template.substring(openEnd + 2, close);
            String expression = blockTag.substring(blockTag.indexOf(' ') + 1).trim();
            if (eachBlock) {
                JsonNode collection = resolveExpressionValue(expression, root, item, index, formatters, true);
                if (collection != null && collection.isArray()) {
                    int row = 0;
                    for (JsonNode entry : collection) {
                        output.append(renderSection(body, root, entry, row++, page, pages, formatters));
                    }
                }
            } else {
                JsonNode condition = resolveExpressionValue(expression, root, item, index, formatters, true);
                if (truthy(condition)) {
                    output.append(renderSection(body, root, item, index, page, pages, formatters));
                }
            }
            cursor = close + endTag.length();
        }
        return output.toString();
    }

    private static int findMatching(String template, int from, String openTag, String closeTag) {
        int depth = 1;
        int cursor = from;
        while (cursor < template.length()) {
            int open = template.indexOf(openTag, cursor);
            int close = template.indexOf(closeTag, cursor);
            if (close < 0) {
                return -1;
            }
            if (open >= 0 && open < close) {
                depth++;
                cursor = open + openTag.length();
            } else {
                depth--;
                if (depth == 0) {
                    return close;
                }
                cursor = close + closeTag.length();
            }
        }
        return -1;
    }

    private static String renderPlain(String text, JsonNode root, JsonNode item, int index,
                                      int page, int pages, FormatterService formatters) {
        StringBuilder output = new StringBuilder();
        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf("{{", cursor);
            if (start < 0) {
                output.append(text.substring(cursor));
                break;
            }
            int end = text.indexOf("}}", start);
            if (end < 0) {
                output.append(text.substring(cursor));
                break;
            }
            output.append(text, cursor, start);
            String tag = text.substring(start + 2, end).trim();
            if (tag.startsWith("#") || tag.startsWith("/")) {
                cursor = end + 2;
                continue;
            }
            if ("page".equals(tag)) {
                output.append(page);
            } else if ("pages".equals(tag)) {
                output.append(pages);
            } else if ("@index".equals(tag)) {
                output.append(index + 1);
            } else {
                String[] parts = tag.split("\\|", 2);
                String expression = parts[0].trim();
                String formatter = parts.length > 1 ? parts[1].trim() : null;
                JsonNode value = resolveExpressionValue(expression, root, item, index, formatters, true);
                if (formatter != null && !formatter.isBlank()) {
                    output.append(applyFormatter(formatter, value, root, formatters));
                } else {
                    output.append(scalar(value));
                }
            }
            cursor = end + 2;
        }
        return output.toString();
    }

    private static JsonNode resolveExpressionValue(String expression, JsonNode root, JsonNode item,
                                                   int index, FormatterService formatters,
                                                   boolean allowAggregate) {
        String expressionTrimmed = expression.trim();
        if ("this".equals(expressionTrimmed)) {
            return item;
        }
        if (expressionTrimmed.startsWith("@")) {
            ObjectNode node = Json.MAPPER.createObjectNode();
            node.put("index", index);
            return node;
        }
        if (allowAggregate) {
            String lower = expressionTrimmed.toLowerCase(Locale.ROOT);
            if (lower.startsWith("sum ") || lower.startsWith("count ") || lower.startsWith("first ")) {
                return aggregate(expressionTrimmed, root, item);
            }
        }
        return resolvePath(expressionTrimmed, root, item);
    }

    private static JsonNode resolvePath(String path, JsonNode root, JsonNode item) {
        String cleaned = path.trim();
        if (cleaned.startsWith("this.")) {
            return item == null ? null : resolveFrom(item, cleaned.substring(5));
        }
        JsonNode fromRoot = resolveFrom(root, cleaned);
        if (fromRoot != null && !fromRoot.isMissingNode() && !fromRoot.isNull()) {
            return fromRoot;
        }
        if (item != null) {
            JsonNode fromItem = resolveFrom(item, cleaned);
            if (fromItem != null && !fromItem.isMissingNode() && !fromItem.isNull()) {
                return fromItem;
            }
        }
        return fromRoot;
    }

    private static JsonNode resolveFrom(JsonNode node, String path) {
        if (node == null || path == null || path.isBlank()) {
            return node;
        }
        JsonNode current = node;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isNull()) {
                return null;
            }
            if (current.isArray()) {
                try {
                    current = current.get(Integer.parseInt(segment));
                    continue;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            current = current.get(segment);
        }
        return current;
    }

    private static JsonNode aggregate(String expression, JsonNode root, JsonNode item) {
        String[] parts = expression.split("\s+", 2);
        String function = parts[0].toLowerCase(Locale.ROOT);
        String target = parts.length > 1 ? parts[1].trim() : "";
        String collectionPath = target;
        String field = null;
        int dot = target.lastIndexOf('.');
        if (dot > 0) {
            collectionPath = target.substring(0, dot);
            field = target.substring(dot + 1);
        }
        JsonNode collection = resolvePath(collectionPath, root, item);
        if (collection == null || collection.isNull()) {
            return Json.MAPPER.nullNode();
        }
        if (collection.isArray()) {
            if ("count".equals(function)) {
                return Json.MAPPER.getNodeFactory().numberNode(collection.size());
            }
            if ("first".equals(function)) {
                return collection.isEmpty() ? Json.MAPPER.nullNode() : collection.get(0);
            }
            double sum = 0;
            for (JsonNode entry : collection) {
                JsonNode value = entry;
                if (field != null) {
                    value = entry.has("id") || entry.isObject() ? entry.get(field) : entry;
                }
                if (value != null && value.isNumber()) {
                    sum += value.asDouble();
                }
            }
            return Json.MAPPER.getNodeFactory().numberNode(sum);
        }
        return collection;
    }

    private static String applyFormatter(String formatter, JsonNode value, JsonNode root,
                                         FormatterService formatters) {
        if (value == null || value.isNull()) {
            return "";
        }
        Object primitive = value.isNumber() ? value.numberValue()
                : value.isBoolean() ? value.asBoolean() : value.asText();
        return formatters.apply(formatter, primitive);
    }

    private static String scalar(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return "";
        }
        if (value.isTextual()) {
            return value.asText();
        }
        if (value.isNumber()) {
            return value.numberValue().toString();
        }
        if (value.isBoolean()) {
            return value.asBoolean() ? "true" : "false";
        }
        if (value.isArray()) {
            List<String> values = new ArrayList<>();
            value.forEach(entry -> values.add(scalar(entry)));
            return String.join(", ", values);
        }
        return value.toString();
    }

    private static boolean truthy(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return false;
        }
        if (value.isBoolean()) {
            return value.asBoolean();
        }
        if (value.isNumber()) {
            return value.asDouble() != 0;
        }
        if (value.isTextual()) {
            return !value.asText().isBlank();
        }
        if (value.isArray()) {
            return !value.isEmpty();
        }
        return true;
    }

    /** Unique merge tags used by a template string (for validation/diagnostics). */
    public static Set<String> usedTags(String template) {
        Set<String> tags = new LinkedHashSet<>();
        if (template == null) {
            return tags;
        }
        int cursor = 0;
        while (cursor < template.length()) {
            int start = template.indexOf("{{", cursor);
            if (start < 0) break;
            int end = template.indexOf("}}", start);
            if (end < 0) break;
            String tag = template.substring(start + 2, end).trim();
            cursor = end + 2;
            if (tag.isEmpty() || tag.startsWith("#") || tag.startsWith("/") || tag.startsWith("!")) {
                continue;
            }
            if ("page".equals(tag) || "pages".equals(tag) || "@index".equals(tag)) {
                continue;
            }
            String expression = tag.split("\\|", 2)[0].trim();
            if (expression.startsWith("sum ") || expression.startsWith("count ") || expression.startsWith("first ")) {
                tags.add(expression.split("\\s+", 2)[1].trim());
            } else {
                tags.add(expression);
            }
        }
        return tags;
    }

    /** Collect all template strings (text/binding) from a visual layout. */
    public static List<String> collectLayoutStrings(JsonNode layout) {
        List<String> values = new ArrayList<>();
        if (layout == null || !layout.isObject()) {
            return values;
        }
        JsonNode bands = layout.path("bands");
        if (bands.isArray()) {
            for (JsonNode band : bands) {
                JsonNode elements = band.path("elements");
                if (!elements.isArray()) continue;
                for (JsonNode element : elements) {
                    for (String field : List.of("text", "binding", "label")) {
                        String value = element.path(field).asText("");
                        if (!value.isBlank()) {
                            values.add(value);
                        }
                    }
                }
            }
        }
        return values;
    }

    public static ArrayNode emptyArray() {
        return Json.MAPPER.createArrayNode();
    }
}
