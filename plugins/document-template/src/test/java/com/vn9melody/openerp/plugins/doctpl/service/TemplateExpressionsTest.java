package com.vn9melody.openerp.plugins.doctpl.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TemplateExpressionsTest {

    private final FormatterService formatter = new FormatterService();

    private ObjectNode context() {
        ObjectNode context = Json.MAPPER.createObjectNode();
        ObjectNode employee = context.putObject("employee");
        employee.put("full_name", "Nguyễn Văn An");
        employee.put("salary", 25_000_000);
        ArrayNode lines = context.putArray("lines");
        lines.addObject().put("item", "Màn hình").put("amount", 1_500_000);
        lines.addObject().put("item", "Bàn phím").put("amount", 500_000);
        context.putObject("doc").put("code", "HD-001");
        return context;
    }

    @Test
    void rendersPathsFormattersAndLoops() {
        String template = "Xin chào {{employee.full_name}} — {{doc.code}}\n"
                + "{{#each lines}}- {{this.item}}: {{this.amount | formatCurrency}}\n{{/each}}"
                + "Tổng: {{sum lines.amount | formatCurrency}}";
        String rendered = TemplateExpressions.render(template, context(), 1, 1, formatter);
        assertTrue(rendered.contains("Nguyễn Văn An"), rendered);
        assertTrue(rendered.contains("Màn hình: 1.500.000"), rendered);
        assertTrue(rendered.contains("Tổng: 2.000.000"), rendered);
    }

    @Test
    void readsNumberToWordsThroughPipe() {
        String rendered = TemplateExpressions.render("{{employee.salary | num2words_vi}}", context(), 1, 1, formatter);
        assertTrue(rendered.startsWith("Hai mươi lăm triệu"));
    }

    @Test
    void collectsUniqueTags() {
        Set<String> tags = TemplateExpressions.usedTags(
                "{{employee.full_name}} {{doc.code}} {{employee.full_name}} {{page}} {{#each lines}}{{this.item}}{{/each}}");
        assertEquals(Set.of("employee.full_name", "doc.code", "this.item"), tags);
    }

    @Test
    void missingPathRendersEmptyInsteadOfRawTag() {
        assertEquals("", TemplateExpressions.render("{{employee.missing}}", context(), 1, 1, formatter));
    }
}
