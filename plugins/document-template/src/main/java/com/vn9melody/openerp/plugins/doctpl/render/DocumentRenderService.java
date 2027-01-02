package com.vn9melody.openerp.plugins.doctpl.render;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugins.doctpl.service.FormatterService;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateExpressions;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.jboss.logging.Logger;

/** Renders the visual layout to PDF/HTML/DOCX/XLSX and office text to a fallback. */
@ApplicationScoped
public class DocumentRenderService {

    private static final Logger LOG = Logger.getLogger(DocumentRenderService.class);
    private static final double MM = 72.0 / 25.4;

    @Inject
    PdfLayoutEngine pdfLayoutEngine;

    @Inject
    FormatterService formatters;

    public PdfLayoutEngine.RenderResult pdf(JsonNode layout, JsonNode context, String watermark) {
        return pdfLayoutEngine.render(layout, context, watermark);
    }

    public String html(JsonNode layout, JsonNode context, String watermark) {
        JsonNode page = layout.path("page");
        double width = page.path("widthMm").asDouble(210);
        double height = page.path("heightMm").asDouble(297);
        JsonNode margin = page.path("marginMm");
        double top = margin.path("top").asDouble(14);
        double right = margin.path("right").asDouble(14);
        double bottom = margin.path("bottom").asDouble(14);
        double left = margin.path("left").asDouble(14);
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html><head><meta charset=\"utf-8\"><style>")
                .append("*{box-sizing:border-box}body{margin:0;background:#e2e8f0;font-family:'Segoe UI',Arial,sans-serif;color:#111827}")
                .append(".page{position:relative;width:").append(width).append("mm;min-height:").append(height)
                .append("mm;background:#fff;margin:12px auto;box-shadow:0 2px 12px rgba(15,23,42,.18);overflow:hidden}")
                .append(".el{position:absolute;font-size:10pt;line-height:1.35;white-space:pre-wrap;overflow:hidden}")
                .append(".band-header{position:absolute;left:0;right:0;top:0}.band-footer{position:absolute;left:0;right:0;bottom:0}")
                .append("table{border-collapse:collapse;width:100%;font-size:8.5pt}th,td{border-bottom:1px solid #cbd5e1;padding:2px 4px;text-align:left}th{font-weight:600;color:#334155}")
                .append(".watermark{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:52pt;font-weight:700;color:rgba(180,30,30,.12);transform:rotate(-32deg);pointer-events:none;letter-spacing:4px}")
                .append(".sig{display:flex;justify-content:space-between;text-align:center;font-size:9pt}")
                .append(".sig div{flex:1}.sig .sub{color:#64748b;font-size:8pt;margin-top:2px}")
                .append(".muted{color:#64748b}</style></head><body><div class=\"page\">");
        html.append("<div class=\"band-header\" style=\"height:").append(headerHeight(layout)).append("mm;top:")
                .append(top).append("mm;left:").append(left).append("mm;right:").append(right).append("mm\">");
        html.append(renderBandHtml(layout, context, "HEADER"));
        html.append("</div>");
        html.append("<div class=\"band-body\" style=\"position:absolute;top:").append(top + headerHeight(layout))
                .append("mm;left:").append(left).append("mm;right:").append(right)
                .append("mm;bottom:").append(bottom + footerHeight(layout)).append("mm\">");
        html.append(renderBandHtml(layout, context, "BODY"));
        html.append("</div>");
        html.append("<div class=\"band-footer\" style=\"height:").append(footerHeight(layout)).append("mm;bottom:")
                .append(bottom).append("mm;left:").append(left).append("mm;right:").append(right).append("mm\">");
        html.append(renderBandHtml(layout, context, "FOOTER"));
        html.append("</div>");
        if (watermark != null && !watermark.isBlank() && !"NONE".equalsIgnoreCase(watermark.trim())) {
            html.append("<div class=\"watermark\">").append(escape(watermark)).append("</div>");
        }
        html.append("</div></body></html>");
        return html.toString();
    }

    private String renderBandHtml(JsonNode layout, JsonNode context, String bandType) {
        JsonNode bands = layout.path("bands");
        StringBuilder html = new StringBuilder();
        if (!bands.isArray()) {
            return "";
        }
        for (JsonNode band : bands) {
            if (!bandType.equalsIgnoreCase(band.path("type").asText(""))) {
                continue;
            }
            JsonNode elements = band.path("elements");
            if (!elements.isArray()) {
                continue;
            }
            List<JsonNode> ordered = new ArrayList<>();
            elements.forEach(ordered::add);
            ordered.sort(Comparator.comparingDouble(item -> item.path("yMm").asDouble(0)));
            for (JsonNode element : ordered) {
                html.append(renderElementHtml(element, context));
            }
        }
        return html.toString();
    }

    private String renderElementHtml(JsonNode element, JsonNode context) {
        String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
        String style = "left:" + element.path("xMm").asDouble(0) + "mm;top:"
                + element.path("yMm").asDouble(0) + "mm;width:" + element.path("widthMm").asDouble(40)
                + "mm;height:" + element.path("heightMm").asDouble(8) + "mm;font-size:"
                + element.path("fontSizePt").asDouble(10) + "pt;"
                + ("center".equalsIgnoreCase(element.path("align").asText()) ? "text-align:center;"
                : "right".equalsIgnoreCase(element.path("align").asText()) ? "text-align:right;" : "")
                + (element.path("bold").asBoolean(false) ? "font-weight:700;" : "")
                + (element.path("color").asText("").isBlank() ? "" : "color:" + element.path("color").asText() + ";");
        switch (type) {
            case "TEXT", "PAGE_NUMBER" -> {
                String text = TemplateExpressions.render(element.path("text").asText(""), context,
                        1, 1, formatters);
                return "<div class=\"el\" style=\"" + style + "\">" + escape(text).replace("\n", "<br>") + "</div>";
            }
            case "FIELD" -> {
                String label = TemplateExpressions.render(element.path("label").asText(""), context, 1, 1, formatters);
                String value = TemplateExpressions.render(element.path("binding").asText(""), context, 1, 1, formatters);
                return "<div class=\"el\" style=\"" + style + "\"><span class=\"muted\">" + escape(label)
                        + "</span><br><strong>" + escape(value.isBlank() ? "—" : value) + "</strong></div>";
            }
            case "LINE" -> {
                return "<div style=\"position:absolute;left:" + element.path("xMm").asDouble(0)
                        + "mm;top:" + element.path("yMm").asDouble(0) + "mm;width:"
                        + element.path("widthMm").asDouble(180) + "mm;border-top:1px solid #94a3b8\"></div>";
            }
            case "IMAGE" -> {
                String value = TemplateExpressions.render(element.path("binding").asText(""), context, 1, 1, formatters);
                if (value.startsWith("data:image/")) {
                    return "<img class=\"el\" style=\"" + style + "object-fit:contain\" src=\"" + escape(value) + "\">";
                }
                return "<div class=\"el\" style=\"" + style
                        + "border:1px dashed #94a3b8;color:#94a3b8;display:flex;align-items:center;justify-content:center\">LOGO</div>";
            }
            case "TABLE" -> {
                String binding = element.path("binding").asText("");
                JsonNode rows = context.path(binding);
                StringBuilder table = new StringBuilder("<div style=\"position:absolute;left:"
                        + element.path("xMm").asDouble(0) + "mm;top:" + element.path("yMm").asDouble(0)
                        + "mm;width:" + element.path("widthMm").asDouble(180) + "mm\"><table><thead><tr>");
                JsonNode columns = element.path("columns");
                if (columns.isArray()) {
                    for (JsonNode column : columns) {
                        table.append("<th>").append(escape(column.path("label").asText(""))).append("</th>");
                    }
                }
                table.append("</tr></thead><tbody>");
                if (rows.isArray()) {
                    for (JsonNode row : rows) {
                        table.append("<tr>");
                        if (columns.isArray()) {
                            for (JsonNode column : columns) {
                                String value = TemplateExpressions.render(
                                        "{{" + column.path("field").asText("")
                                                + (column.path("format").asText("").isBlank() ? "" : " | "
                                                + column.path("format").asText()) + "}}",
                                        row, 1, 1, formatters);
                                String align = column.path("align").asText("left");
                                table.append("<td style=\"text-align:").append(align).append("\">")
                                        .append(escape(value)).append("</td>");
                            }
                        }
                        table.append("</tr>");
                    }
                }
                table.append("</tbody></table></div>");
                return table.toString();
            }
            case "SIGNATURE" -> {
                StringBuilder sign = new StringBuilder("<div class=\"sig\" style=\"position:absolute;left:"
                        + element.path("xMm").asDouble(0) + "mm;top:" + element.path("yMm").asDouble(0)
                        + "mm;width:" + element.path("widthMm").asDouble(180) + "mm\">");
                JsonNode columns = element.path("columns");
                if (columns.isArray()) {
                    for (JsonNode column : columns) {
                        sign.append("<div><strong>")
                                .append(escape(TemplateExpressions.render(column.path("title").asText(""), context, 1, 1, formatters)))
                                .append("</strong><div class=\"sub\">")
                                .append(escape(TemplateExpressions.render(column.path("subtitle").asText(""), context, 1, 1, formatters)))
                                .append("</div></div>");
                    }
                }
                sign.append("</div>");
                return sign.toString();
            }
            case "BARCODE" -> {
                String value = TemplateExpressions.render(element.path("binding").asText(""), context, 1, 1, formatters);
                if (value.isBlank()) {
                    return "";
                }
                byte[] png = formatters.barcodePng(value, element.path("symbology").asText("QR"), 220, 220);
                String src = "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
                return "<img style=\"position:absolute;left:" + element.path("xMm").asDouble(0)
                        + "mm;top:" + element.path("yMm").asDouble(0) + "mm;width:"
                        + element.path("widthMm").asDouble(20) + "mm;height:"
                        + element.path("heightMm").asDouble(20) + "mm\" src=\"" + src + "\">";
            }
            default -> {
                return "";
            }
        }
    }

    public byte[] docx(JsonNode layout, JsonNode context, String title) {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            configureDocxPage(document, layout.path("page"));
            JsonNode bands = layout.path("bands");
            if (bands.isArray()) {
                for (JsonNode band : bands) {
                    JsonNode elements = band.path("elements");
                    if (!elements.isArray()) continue;
                    for (JsonNode element : elements) {
                        String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
                        if ("TABLE".equals(type)) {
                            appendDocxTable(document, element, context);
                        } else if ("SIGNATURE".equals(type)) {
                            appendDocxSignature(document, element, context);
                        } else if (List.of("TEXT", "FIELD", "PAGE_NUMBER").contains(type)) {
                            String text = TemplateExpressions.render(
                                    "FIELD".equals(type) ? element.path("binding").asText("")
                                            : element.path("text").asText(""), context, 1, 1, formatters);
                            appendDocxParagraph(document, text, element);
                        }
                    }
                }
            }
            document.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            LOG.error("DOCX render failed", e);
            throw new IllegalStateException("DOCX render failed", e);
        }
    }

    private void configureDocxPage(XWPFDocument document, JsonNode page) {
        try {
            var sectPr = document.getDocument().getBody().isSetSectPr()
                    ? document.getDocument().getBody().getSectPr()
                    : document.getDocument().getBody().addNewSectPr();
            var size = sectPr.isSetPgSz() ? sectPr.getPgSz() : sectPr.addNewPgSz();
            double widthMm = page.path("widthMm").asDouble(210);
            double heightMm = page.path("heightMm").asDouble(297);
            size.setW(BigInteger.valueOf((long) (widthMm / 25.4 * 1440)));
            size.setH(BigInteger.valueOf((long) (heightMm / 25.4 * 1440)));
            var margin = sectPr.isSetPgMar() ? sectPr.getPgMar() : sectPr.addNewPgMar();
            JsonNode marginMm = page.path("marginMm");
            margin.setTop(BigInteger.valueOf((long) (marginMm.path("top").asDouble(14) / 25.4 * 1440)));
            margin.setBottom(BigInteger.valueOf((long) (marginMm.path("bottom").asDouble(14) / 25.4 * 1440)));
            margin.setLeft(BigInteger.valueOf((long) (marginMm.path("left").asDouble(14) / 25.4 * 1440)));
            margin.setRight(BigInteger.valueOf((long) (marginMm.path("right").asDouble(14) / 25.4 * 1440)));
        } catch (Exception ignored) {
            // Default page size is acceptable when section XML is unavailable.
        }
    }

    private void appendDocxParagraph(XWPFDocument document, String text, JsonNode element) {
        if (text == null || text.isBlank()) {
            return;
        }
        for (String line : text.split("\\R", -1)) {
            XWPFParagraph paragraph = document.createParagraph();
            String align = element.path("align").asText("left");
            paragraph.setAlignment("center".equalsIgnoreCase(align) ? ParagraphAlignment.CENTER
                    : "right".equalsIgnoreCase(align) ? ParagraphAlignment.RIGHT : ParagraphAlignment.LEFT);
            XWPFRun run = paragraph.createRun();
            run.setText(line);
            run.setBold(element.path("bold").asBoolean(false));
            run.setFontSize((int) Math.max(8, element.path("fontSizePt").asDouble(10)));
        }
    }

    private void appendDocxTable(XWPFDocument document, JsonNode element, JsonNode context) {
        JsonNode rows = context.path(element.path("binding").asText(""));
        JsonNode columns = element.path("columns");
        int colCount = columns.isArray() ? columns.size() : 1;
        XWPFTable table = document.createTable(Math.max(1, rows.size() + 1), colCount);
        table.setWidth("100%");
        if (columns.isArray()) {
            XWPFTableRow header = table.getRow(0);
            for (int c = 0; c < colCount; c++) {
                header.getCell(c).setText(columns.get(c).path("label").asText(""));
            }
        }
        int r = 1;
        for (JsonNode row : rows) {
            if (r >= table.getNumberOfRows()) {
                break;
            }
            XWPFTableRow tableRow = table.getRow(r++);
            for (int c = 0; c < colCount; c++) {
                JsonNode column = columns.get(c);
                String value = TemplateExpressions.render(
                        "{{" + column.path("field").asText("")
                                + (column.path("format").asText("").isBlank() ? "" : " | " + column.path("format").asText()) + "}}",
                        row, 1, 1, formatters);
                XWPFTableCell cell = tableRow.getCell(c);
                cell.setText(value);
            }
        }
    }

    private void appendDocxSignature(XWPFDocument document, JsonNode element, JsonNode context) {
        JsonNode columns = element.path("columns");
        int count = columns.isArray() ? columns.size() : 2;
        XWPFTable table = document.createTable(2, Math.max(2, count));
        for (int c = 0; c < count; c++) {
            JsonNode column = columns.get(c);
            table.getRow(0).getCell(c).setText(
                    TemplateExpressions.render(column.path("title").asText(""), context, 1, 1, formatters));
            table.getRow(1).getCell(c).setText(
                    TemplateExpressions.render(column.path("subtitle").asText(""), context, 1, 1, formatters));
        }
    }

    public byte[] xlsx(JsonNode layout, JsonNode context, String title) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName(title));
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            int rowIndex = 0;
            JsonNode bands = layout.path("bands");
            if (bands.isArray()) {
                for (JsonNode band : bands) {
                    JsonNode elements = band.path("elements");
                    if (!elements.isArray()) continue;
                    for (JsonNode element : elements) {
                        String type = element.path("type").asText("TEXT").toUpperCase(Locale.ROOT);
                        if ("TABLE".equals(type)) {
                            JsonNode columns = element.path("columns");
                            Row header = sheet.createRow(rowIndex++);
                            if (columns.isArray()) {
                                for (int c = 0; c < columns.size(); c++) {
                                    var cell = header.createCell(c);
                                    cell.setCellValue(columns.get(c).path("label").asText(""));
                                    cell.setCellStyle(headerStyle);
                                }
                            }
                            JsonNode rows = context.path(element.path("binding").asText(""));
                            for (JsonNode row : rows) {
                                Row excelRow = sheet.createRow(rowIndex++);
                                if (columns.isArray()) {
                                    for (int c = 0; c < columns.size(); c++) {
                                        JsonNode column = columns.get(c);
                                        String value = TemplateExpressions.render(
                                                "{{" + column.path("field").asText("")
                                                        + (column.path("format").asText("").isBlank() ? "" : " | " + column.path("format").asText()) + "}}",
                                                row, 1, 1, formatters);
                                        excelRow.createCell(c).setCellValue(value);
                                    }
                                }
                            }
                        } else if (List.of("TEXT", "FIELD", "PAGE_NUMBER").contains(type)) {
                            String text = TemplateExpressions.render(
                                    "FIELD".equals(type) ? element.path("binding").asText("")
                                            : element.path("text").asText(""), context, 1, 1, formatters);
                            if (!text.isBlank()) {
                                for (String line : text.split("\\R", -1)) {
                                    sheet.createRow(rowIndex++).createCell(0).setCellValue(line);
                                }
                            }
                        }
                    }
                }
            }
            if (rowIndex == 0) {
                sheet.createRow(0).createCell(0).setCellValue(title == null ? "" : title);
            }
            sheet.setColumnWidth(0, 9000);
            if (sheet.getRow(0) != null && sheet.getRow(0).getLastCellNum() > 1) {
                for (int c = 1; c < sheet.getRow(0).getLastCellNum(); c++) {
                    sheet.setColumnWidth(c, 5000);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            LOG.error("XLSX render failed", e);
            throw new IllegalStateException("XLSX render failed", e);
        }
    }

    public String officeHtml(byte[] bytes, String format, JsonNode context) {
        String text = "";
        try {
            if ("DOCX".equalsIgnoreCase(format)) {
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
                    StringBuilder builder = new StringBuilder();
                    document.getParagraphs().forEach(paragraph -> builder.append(escape(paragraph.getText())).append("<br>"));
                    text = builder.toString();
                }
            }
        } catch (Exception ignored) {
            text = "";
        }
        if (text.isBlank()) {
            text = "&lt;office template&gt;";
        }
        return "<!doctype html><html><head><meta charset=\"utf-8\"><style>body{font-family:'Segoe UI',Arial,sans-serif;padding:24px;font-size:12pt;line-height:1.5}</style></head><body>"
                + text + "</body></html>";
    }

    private static double headerHeight(JsonNode layout) {
        return bandHeight(layout, "HEADER");
    }

    private static double footerHeight(JsonNode layout) {
        return bandHeight(layout, "FOOTER");
    }

    private static double bandHeight(JsonNode layout, String type) {
        JsonNode bands = layout.path("bands");
        if (bands.isArray()) {
            for (JsonNode band : bands) {
                if (type.equalsIgnoreCase(band.path("type").asText(""))) {
                    return band.path("heightMm").asDouble(0);
                }
            }
        }
        return 0;
    }

    private static String sheetName(String title) {
        String name = title == null || title.isBlank() ? "Document" : title;
        name = name.replaceAll("[\\\\/*?\\[\\]:]", " ");
        return name.substring(0, Math.min(31, name.length()));
    }

    private static String escape(String value) {
        return value == null ? "" : value
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
