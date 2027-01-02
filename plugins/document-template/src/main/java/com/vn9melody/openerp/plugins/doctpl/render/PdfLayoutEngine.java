package com.vn9melody.openerp.plugins.doctpl.render;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.doctpl.service.FormatterService;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateExpressions;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * In-house visual layout renderer: JSON design -> paginated PDF with a Unicode
 * TTF (Vietnamese), repeated table headers, keep-together signature blocks,
 * page numbers, barcode/QR images and a status watermark.
 */
@ApplicationScoped
public class PdfLayoutEngine {

    private static final Logger LOG = Logger.getLogger(PdfLayoutEngine.class);
    private static final double MM = 72.0 / 25.4;
    private static final double GAP_MM = 2.5;

    @Inject
    FormatterService formatters;

    @ConfigProperty(name = "doctpl.pdf.font-path", defaultValue = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
    String fontPath;

    @ConfigProperty(name = "doctpl.pdf.fallback-font-path", defaultValue = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
    String fallbackFontPath;

    public record RenderResult(byte[] bytes, int pageCount) {}

    private record PageState(PDPage page, float width, float height) {}

    private static final class RenderState {
        final PDDocument document;
        final List<PageState> pages = new ArrayList<>();
        final PDFont font;
        final PDFont boldFont;
        final JsonNode pageConfig;
        final JsonNode context;
        final JsonNode layout;
        final String watermark;
        float marginTop;
        float marginRight;
        float marginBottom;
        float marginLeft;
        float headerHeight;
        float footerHeight;
        float bodyTop;
        float contentBottom;
        PDPageContentStream stream;
        PageState current;
        float flowTop;

        RenderState(PDDocument document, PDFont font, PDFont boldFont, JsonNode pageConfig,
                    JsonNode context, JsonNode layout, String watermark) {
            this.document = document;
            this.font = font;
            this.boldFont = boldFont;
            this.pageConfig = pageConfig;
            this.context = context;
            this.layout = layout;
            this.watermark = watermark;
        }
    }

    public RenderResult render(JsonNode layout, JsonNode context, String watermark) {
        if (layout == null || !layout.isObject()) {
            layout = Json.MAPPER.createObjectNode();
        }
        JsonNode pageConfig = layout.path("page");
        try (PDDocument document = new PDDocument()) {
            PDFont font = loadFont(document, false);
            PDFont bold = loadFont(document, true);
            RenderState state = new RenderState(document, font, bold, pageConfig, context, layout, watermark);
            configurePage(state);
            newPage(state, true);
            JsonNode header = band(layout, "HEADER");
            JsonNode body = band(layout, "BODY");
            JsonNode footer = band(layout, "FOOTER");
            drawBand(state, header, true, false);
            drawBody(state, body);
            closeStream(state);
            drawFooterOnAllPages(state, footer);
            drawWatermark(state, watermark);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return new RenderResult(out.toByteArray(), state.pages.size());
        } catch (Exception e) {
            LOG.error("PDF layout render failed", e);
            throw new IllegalStateException("PDF render failed", e);
        }
    }

    private void configurePage(RenderState state) {
        JsonNode page = state.pageConfig;
        float widthMm = (float) page.path("widthMm").asDouble(
                page.path("preset").asText("A4").startsWith("K") ? 80 : 210);
        float heightMm = (float) page.path("heightMm").asDouble(
                page.path("preset").asText("A4").startsWith("K") ? 200 : 297);
        JsonNode margin = page.path("marginMm");
        state.marginTop = (float) (margin.path("top").asDouble(14) * MM);
        state.marginRight = (float) (margin.path("right").asDouble(14) * MM);
        state.marginBottom = (float) (margin.path("bottom").asDouble(14) * MM);
        state.marginLeft = (float) (margin.path("left").asDouble(14) * MM);
        state.headerHeight = (float) (band(state.layout, "HEADER").path("heightMm").asDouble(0) * MM);
        state.footerHeight = (float) (band(state.layout, "FOOTER").path("heightMm").asDouble(0) * MM);
        state.bodyTop = heightMm * (float) MM - state.marginTop - state.headerHeight;
        state.contentBottom = state.marginBottom + state.footerHeight;
        state.current = new PageState(new PDPage(new PDRectangle(widthMm * (float) MM, heightMm * (float) MM)),
                widthMm * (float) MM, heightMm * (float) MM);
    }

    private JsonNode band(JsonNode layout, String type) {
        JsonNode bands = layout.path("bands");
        if (bands.isArray()) {
            for (JsonNode band : bands) {
                if (type.equalsIgnoreCase(band.path("type").asText(""))) {
                    return band;
                }
            }
        }
        return Json.MAPPER.createObjectNode();
    }

    private void newPage(RenderState state, boolean first) throws IOException {
        if (state.stream != null) {
            state.stream.close();
        }
        if (!first) {
            state.current = new PageState(new PDPage(state.current.page().getMediaBox()),
                    state.current.width(), state.current.height());
        }
        state.document.addPage(state.current.page());
        state.pages.add(state.current);
        state.stream = new PDPageContentStream(state.document, state.current.page(),
                PDPageContentStream.AppendMode.APPEND, true, true);
        state.flowTop = state.bodyTop;
        state.stream.saveGraphicsState();
        state.stream.beginText();
        state.stream.endText();
        state.stream.restoreGraphicsState();
    }

    private void closeStream(RenderState state) throws IOException {
        if (state.stream != null) {
            state.stream.close();
            state.stream = null;
        }
    }

    private void drawBand(RenderState state, JsonNode band, boolean header, boolean footer) throws IOException {
        if (band == null || !band.isObject()) {
            return;
        }
        double bandHeightMm = band.path("heightMm").asDouble(0);
        float offsetY = header ? state.current.height() - state.marginTop
                : state.marginBottom + (float) (bandHeightMm * MM);
        JsonNode elements = band.path("elements");
        if (!elements.isArray()) {
            return;
        }
        for (JsonNode element : elements) {
            float x = state.marginLeft + (float) (element.path("xMm").asDouble(0) * MM);
            float width = (float) (element.path("widthMm").asDouble(0) * MM);
            float top = offsetY - (float) (element.path("yMm").asDouble(0) * MM);
            float height = (float) (element.path("heightMm").asDouble(6) * MM);
            drawElement(state, element, x, top, width, height, false);
        }
    }

    private void drawBody(RenderState state, JsonNode body) throws IOException {
        JsonNode elements = body.path("elements");
        if (!elements.isArray()) {
            return;
        }
        List<JsonNode> ordered = new ArrayList<>();
        elements.forEach(ordered::add);
        ordered.sort(Comparator.comparingDouble(item -> item.path("yMm").asDouble(0)));
        for (JsonNode element : ordered) {
            String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
            if ("PAGE_BREAK".equals(type)) {
                newPage(state, false);
                drawBand(state, band(state.layout, "HEADER"), true, false);
                continue;
            }
            float x = state.marginLeft + (float) (element.path("xMm").asDouble(0) * MM);
            float width = (float) (element.path("widthMm").asDouble(0) * MM);
            float desiredTop = state.bodyTop - (float) (element.path("yMm").asDouble(0) * MM);
            float top = Math.min(desiredTop, state.flowTop);
            float height = elementHeight(state, element, width);
            boolean keepTogether = element.path("keepTogether").asBoolean(false);
            boolean needsPage = top - height < state.contentBottom;
            if (needsPage && (top < state.bodyTop || keepTogether)) {
                newPage(state, false);
                drawBand(state, band(state.layout, "HEADER"), true, false);
                top = state.bodyTop - (float) (element.path("yMm").asDouble(0) * MM);
                if (top - height < state.contentBottom) {
                    top = state.bodyTop;
                }
            }
            if ("TABLE".equals(type)) {
                float lastY = drawTable(state, element, x, top, width);
                state.flowTop = lastY - (float) (GAP_MM * MM);
            } else {
                drawElement(state, element, x, top, width, height, true);
                state.flowTop = top - height - (float) (GAP_MM * MM);
            }
        }
    }

    private float elementHeight(RenderState state, JsonNode element, float width) {
        String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
        if ("TABLE".equals(type)) {
            JsonNode rows = tableRows(element, state.context);
            double rowHeight = element.path("rowHeightMm").asDouble(7) * MM;
            return (float) ((element.path("showHeader").asBoolean(true) ? rowHeight : 0)
                    + rows.size() * rowHeight + 2);
        }
        return (float) (element.path("heightMm").asDouble(8) * MM);
    }

    private void drawElement(RenderState state, JsonNode element, float x, float top,
                             float width, float height, boolean body) throws IOException {
        String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
        switch (type) {
            case "TEXT", "PAGE_NUMBER" -> drawText(state, element, x, top, width, height);
            case "FIELD" -> drawField(state, element, x, top, width, height);
            case "LINE" -> drawLine(state, x, top, width);
            case "IMAGE" -> drawImage(state, element, x, top, width, height);
            case "BARCODE" -> drawBarcode(state, element, x, top, width, height);
            case "SIGNATURE" -> drawSignature(state, element, x, top, width, height);
            case "BOX" -> drawBox(state, x, top, width, height);
            default -> drawText(state, element, x, top, width, height);
        }
    }

    private void drawText(RenderState state, JsonNode element, float x, float top,
                          float width, float height) throws IOException {
        String text = TemplateExpressions.render(element.path("text").asText(""), state.context, 0, 0, formatters);
        if (text.isBlank()) {
            return;
        }
        float size = (float) element.path("fontSizePt").asDouble(10);
        boolean bold = element.path("bold").asBoolean(false);
        String align = element.path("align").asText("left");
        Color color = parseColor(element.path("color").asText("#111827"));
        PDFont font = bold ? state.boldFont : state.font;
        drawParagraph(state, text, x, top, width, size, font, align, color, 0);
    }

    private void drawField(RenderState state, JsonNode element, float x, float top,
                           float width, float height) throws IOException {
        String label = element.path("label").asText("");
        String binding = element.path("binding").asText("");
        String value = TemplateExpressions.render(binding, state.context, 0, 0, formatters);
        if (value.isBlank()) {
            value = "—";
        }
        float size = (float) element.path("fontSizePt").asDouble(10);
        if (!label.isBlank()) {
            drawParagraph(state, TemplateExpressions.render(label, state.context, 0, 0, formatters),
                    x, top, width, size - 1, state.font, "left", parseColor("#64748b"), 0);
        }
        drawParagraph(state, value, x, top - size * 1.45f, width, size, state.boldFont, "left",
                parseColor("#111827"), 0);
    }

    private void drawParagraph(RenderState state, String text, float x, float top, float width,
                               float size, PDFont font, String align, Color color, float extra)
            throws IOException {
        String[] lines = wrap(text, font, size, width);
        float lineHeight = size * 1.32f;
        float y = top - size;
        state.stream.setNonStrokingColor(color);
        for (String line : lines) {
            if (y < state.contentBottom) {
                break;
            }
            float lineWidth = textWidth(line, font, size);
            float drawX = "center".equalsIgnoreCase(align) ? x + (width - lineWidth) / 2
                    : "right".equalsIgnoreCase(align) ? x + width - lineWidth : x;
            state.stream.beginText();
            state.stream.setFont(font, size);
            state.stream.newLineAtOffset(drawX, y);
            state.stream.showText(line);
            state.stream.endText();
            y -= lineHeight;
        }
    }

    private void drawLine(RenderState state, float x, float top, float width) throws IOException {
        state.stream.setStrokingColor(parseColor("#94a3b8"));
        state.stream.setLineWidth(0.6f);
        state.stream.moveTo(x, top);
        state.stream.lineTo(x + width, top);
        state.stream.stroke();
    }

    private void drawBox(RenderState state, float x, float top, float width, float height) throws IOException {
        state.stream.setStrokingColor(parseColor("#cbd5e1"));
        state.stream.setLineWidth(0.6f);
        state.stream.addRect(x, top - height, width, height);
        state.stream.stroke();
    }

    private void drawImage(RenderState state, JsonNode element, float x, float top,
                           float width, float height) throws IOException {
        String binding = element.path("binding").asText("");
        String value = TemplateExpressions.render(binding, state.context, 0, 0, formatters).trim();
        byte[] imageBytes = null;
        if (value.startsWith("data:image/") && value.contains(";base64,")) {
            try {
                imageBytes = java.util.Base64.getDecoder().decode(value.substring(value.indexOf(',') + 1));
            } catch (IllegalArgumentException ignored) {
                imageBytes = null;
            }
        }
        if (imageBytes == null || imageBytes.length == 0) {
            drawBox(state, x, top, width, height);
            return;
        }
        try {
            PDImageXObject image = PDImageXObject.createFromByteArray(state.document, imageBytes, "image");
            state.stream.drawImage(image, x, top - height, width, height);
        } catch (Exception e) {
            drawBox(state, x, top, width, height);
        }
    }

    private void drawBarcode(RenderState state, JsonNode element, float x, float top,
                             float width, float height) throws IOException {
        String value = TemplateExpressions.render(element.path("binding").asText(""), state.context, 0, 0, formatters);
        if (value.isBlank()) {
            drawBox(state, x, top, width, height);
            return;
        }
        byte[] png = formatters.barcodePng(value, element.path("symbology").asText("QR"),
                Math.max((int) width, 80), Math.max((int) height, 80));
        if (png.length == 0) {
            drawBox(state, x, top, width, height);
            return;
        }
        PDImageXObject image = PDImageXObject.createFromByteArray(state.document, png, "barcode");
        state.stream.drawImage(image, x, top - height, width, height);
    }

    private void drawSignature(RenderState state, JsonNode element, float x, float top,
                               float width, float height) throws IOException {
        JsonNode columns = element.path("columns");
        int count = columns.isArray() && !columns.isEmpty() ? columns.size() : 2;
        float columnWidth = width / count;
        for (int i = 0; i < count; i++) {
            JsonNode column = columns.isArray() && i < columns.size() ? columns.get(i) : Json.MAPPER.createObjectNode();
            String title = TemplateExpressions.render(column.path("title").asText(""), state.context, 0, 0, formatters);
            String subtitle = TemplateExpressions.render(column.path("subtitle").asText(""), state.context, 0, 0, formatters);
            float cx = x + i * columnWidth;
            drawParagraph(state, title, cx, top, columnWidth, 9, state.boldFont, "center",
                    parseColor("#111827"), 0);
            drawParagraph(state, subtitle, cx, top - 10, columnWidth, 8, state.font, "center",
                    parseColor("#64748b"), 0);
        }
    }

    private float drawTable(RenderState state, JsonNode element, float x, float top, float width)
            throws IOException {
        JsonNode rows = tableRows(element, state.context);
        JsonNode columns = element.path("columns");
        double rowHeightMm = element.path("rowHeightMm").asDouble(7);
        float rowHeight = (float) (rowHeightMm * MM);
        boolean showHeader = element.path("showHeader").asBoolean(true);
        float y = top;
        if (showHeader) {
            y = drawTableRow(state, element, columns, null, x, y, width, rowHeight, true);
        }
        for (JsonNode row : rows) {
            if (y - rowHeight < state.contentBottom) {
                newPage(state, false);
                drawBand(state, band(state.layout, "HEADER"), true, false);
                y = state.bodyTop;
                if (showHeader) {
                    y = drawTableRow(state, element, columns, null, x, y, width, rowHeight, true);
                }
            }
            y = drawTableRow(state, element, columns, row, x, y, width, rowHeight, false);
        }
        if (rows.isEmpty()) {
            drawParagraph(state, "—", x, y, width, 9, state.font, "center", parseColor("#94a3b8"), 0);
            y -= rowHeight;
        }
        return y;
    }

    private float drawTableRow(RenderState state, JsonNode element, JsonNode columns, JsonNode row,
                               float x, float y, float width, float rowHeight, boolean header)
            throws IOException {
        float totalWidth = 0;
        if (columns.isArray()) {
            for (JsonNode column : columns) {
                totalWidth += (float) column.path("widthMm").asDouble(0);
            }
        }
        float cursor = x;
        if (columns.isArray()) {
            for (JsonNode column : columns) {
                float colWidth = (float) column.path("widthMm").asDouble(0);
                if (totalWidth <= 0) {
                    colWidth = width / Math.max(columns.size(), 1);
                } else if (Math.abs(totalWidth - width / MM) > 1) {
                    colWidth = colWidth / totalWidth * width;
                }
                String value = header ? column.path("label").asText("")
                        : cellValue(row, column);
                drawParagraph(state, value, cursor + 2, y - 2, colWidth - 4, 8.5f,
                        header ? state.boldFont : state.font,
                        column.path("align").asText("left"),
                        parseColor(header ? "#334155" : "#111827"), 0);
                cursor += colWidth;
            }
        }
        state.stream.setStrokingColor(parseColor("#e2e8f0"));
        state.stream.setLineWidth(0.4f);
        state.stream.moveTo(x, y - rowHeight);
        state.stream.lineTo(x + width, y - rowHeight);
        state.stream.stroke();
        if (header) {
            state.stream.setStrokingColor(parseColor("#94a3b8"));
            state.stream.moveTo(x, y);
            state.stream.lineTo(x + width, y);
            state.stream.stroke();
        }
        return y - rowHeight;
    }

    private String cellValue(JsonNode row, JsonNode column) {
        if (row == null) {
            return "";
        }
        String field = column.path("field").asText("");
        String formatName = column.path("format").asText("");
        String tag = "{{" + field + (formatName.isBlank() ? "" : " | " + formatName) + "}}";
        return TemplateExpressions.render(tag, row, 0, 0, formatters);
    }

    private JsonNode tableRows(JsonNode element, JsonNode context) {
        String binding = element.path("binding").asText("");
        JsonNode value = context.path(binding);
        if (value.isArray()) {
            return value;
        }
        // For office/HTML fallback the binding may be a tag.
        return Json.MAPPER.createArrayNode();
    }

    private void drawFooterOnAllPages(RenderState state, JsonNode footer) throws IOException {
        if (footer == null || !footer.isObject() || state.pages.isEmpty()) {
            return;
        }
        int total = state.pages.size();
        for (int index = 0; index < state.pages.size(); index++) {
            PageState page = state.pages.get(index);
            try (PDPageContentStream stream = new PDPageContentStream(state.document, page.page(),
                    PDPageContentStream.AppendMode.APPEND, true, true)) {
                RenderState footerState = state;
                PDPageContentStream previous = footerState.stream;
                footerState.stream = stream;
                footerState.current = page;
                JsonNode elements = footer.path("elements");
                float offsetY = footerState.marginBottom + footerState.footerHeight;
                if (elements.isArray()) {
                    for (JsonNode element : elements) {
                        String text = element.path("text").asText("");
                        com.fasterxml.jackson.databind.node.ObjectNode swapped = element.deepCopy();
                        if (!text.isBlank()) {
                            swapped.put("text", text.replace("{{page}}", String.valueOf(index + 1))
                                    .replace("{{pages}}", String.valueOf(total)));
                        }
                        float x = footerState.marginLeft + (float) (element.path("xMm").asDouble(0) * MM);
                        float width = (float) (element.path("widthMm").asDouble(0) * MM);
                        float top = offsetY - (float) (element.path("yMm").asDouble(0) * MM);
                        float height = (float) (element.path("heightMm").asDouble(6) * MM);
                        drawElement(footerState, swapped, x, top, width, height, false);
                    }
                }
                footerState.stream = previous;
            }
        }
        state.current = state.pages.get(state.pages.size() - 1);
    }

    private void drawWatermark(RenderState state, String watermark) throws IOException {
        if (watermark == null || watermark.isBlank() || "NONE".equalsIgnoreCase(watermark.trim()) || state.pages.isEmpty()) {
            return;
        }
        int total = state.pages.size();
        for (int index = 0; index < total; index++) {
            PageState page = state.pages.get(index);
            try (PDPageContentStream stream = new PDPageContentStream(state.document, page.page(),
                    PDPageContentStream.AppendMode.APPEND, true, true)) {
                PDExtendedGraphicsState graphics = new PDExtendedGraphicsState();
                graphics.setNonStrokingAlphaConstant(0.11f);
                graphics.setStrokingAlphaConstant(0.11f);
                stream.setGraphicsStateParameters(graphics);
                stream.setNonStrokingColor(new Color(0.55f, 0.15f, 0.15f));
                float size = Math.min(page.width(), page.height()) / 9f;
                stream.beginText();
                stream.setFont(state.boldFont, size);
                float textWidth = textWidth(watermark, state.boldFont, size);
                stream.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(32),
                        page.width() / 2 - textWidth / 2, page.height() / 2));
                stream.showText(watermark);
                stream.endText();
                if ("BẢN SAO".equalsIgnoreCase(watermark) || "COPY".equalsIgnoreCase(watermark)) {
                    stream.setNonStrokingColor(new Color(0.2f, 0.3f, 0.55f));
                    stream.beginText();
                    stream.setFont(state.boldFont, 10);
                    stream.newLineAtOffset(page.width() - 160, 24);
                    stream.showText("BẢN SAO LẦN " + (index + 1));
                    stream.endText();
                }
            }
        }
    }

    private String[] wrap(String text, PDFont font, float size, float maxWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\R", -1)) {
            if (paragraph.isBlank()) {
                lines.add("");
                continue;
            }
            String[] words = paragraph.split("\\s+");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (textWidth(candidate, font, size) > maxWidth && !current.isEmpty()) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(candidate);
                }
            }
            lines.add(current.toString());
        }
        return lines.toArray(new String[0]);
    }

    private float textWidth(String text, PDFont font, float size) {
        try {
            return font.getStringWidth(text) / 1000f * size;
        } catch (Exception e) {
            return text.length() * size * 0.52f;
        }
    }

    private static Color parseColor(String value) {
        try {
            if (value == null || value.isBlank()) {
                return new Color(0.07f, 0.09f, 0.15f);
            }
            return Color.decode(value);
        } catch (NumberFormatException e) {
            return new Color(0.07f, 0.09f, 0.15f);
        }
    }

    private PDFont loadFont(PDDocument document, boolean bold) {
        for (String path : new String[]{fontPath, fallbackFontPath}) {
            if (path != null && !path.isBlank()) {
                File file = new File(path);
                if (file.isFile()) {
                    try (InputStream stream = new FileInputStream(file)) {
                        return PDType0Font.load(document, stream, true);
                    } catch (Exception e) {
                        LOG.debugf("Cannot load PDF font %s: %s", path, e.getMessage());
                    }
                }
            }
        }
        // Bundle a Unicode TTF at /fonts/NotoSans-Regular.ttf for production.
        try (InputStream stream = getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf")) {
            if (stream != null) {
                return PDType0Font.load(document, stream, true);
            }
        } catch (Exception ignored) {
            // fall through to Helvetica
        }
        return bold
                ? new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
                : new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    // Static helper used by the office renderer.
    public static byte[] qrPng(FormatterService formatters, String value, int size) {
        return formatters.qrPng(value, size);
    }

    public static JsonNode parse(String json) {
        return Json.parse(json);
    }
}
