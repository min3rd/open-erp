package com.vn9melody.openerp.plugins.doctpl.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.enums.PaperSizePreset;
import com.vn9melody.openerp.plugins.doctpl.service.DocumentTemplateTypedQueries;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.Rows;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateRegistryService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent CDI seeder ensuring all 10 standard Accounting templates
 * ({@code ACC_TPL_*}) exist and have a {@code PUBLISHED} active version for the
 * authenticated tenant. Uses {@code document-template}'s own typed queries so
 * no module-boundary or RLS rule is bypassed.
 */
@ApplicationScoped
public class AccountingTemplateBootstrapApiImpl implements AccountingTemplateBootstrapApi {

    private static final String MODULE_KEY = "document-template";

    private record TemplateSpec(String code, String entityType, String name, String heading,
                                String sigLeft, String sigRight) {}

    private static final List<TemplateSpec> SPECS = List.of(
            new TemplateSpec("ACC_TPL_VOUCHER", "ACC_VOUCHER",
                    "Phiếu Thu / Phiếu Chi / Ủy Nhiệm Chi",
                    "CHỨNG TỪ THU CHI QUỸ (01-TT / 02-TT / UNC)",
                    "NGƯỜI LẬP PHIẾU", "KẾ TOÁN TRƯỞNG / THỦ QUỸ"),
            new TemplateSpec("ACC_TPL_PAYMENT_REQUEST", "ACC_PAYMENT_REQUEST",
                    "Đề nghị thanh toán / Tạm ứng",
                    "GIẤY ĐỀ NGHỊ THANH TOÁN / TẠM ỨNG",
                    "NGƯỜI ĐỀ NGHỊ", "TRƯỞNG BỘ PHẬN / DUYỆT CHI"),
            new TemplateSpec("ACC_TPL_ADVANCE", "ACC_ADVANCE",
                    "Giấy đề nghị tạm ứng (03-TT)",
                    "GIẤY ĐỀ NGHỊ TẠM ỨNG (MẪU 03-TT)",
                    "NGƯỜI TẠM ỨNG", "KẾ TOÁN TRƯỞNG"),
            new TemplateSpec("ACC_TPL_CLAIM", "ACC_CLAIM",
                    "Giấy thanh toán tạm ứng (04-TT)",
                    "GIẤY THANH TOÁN TIỀN TẠM ỨNG (MẪU 04-TT)",
                    "NGƯỜI THANH TOÁN", "KẾ TOÁN TRƯỞNG"),
            new TemplateSpec("ACC_TPL_JOURNAL", "ACC_JOURNAL",
                    "Phiếu kế toán / Chứng từ ghi sổ",
                    "CHỨNG TỪ GHI SỔ / BÚT TOÁN KẾ TOÁN",
                    "NGƯỜI LẬP BÚT TOÁN", "KẾ TOÁN TRƯỞNG"),
            new TemplateSpec("ACC_TPL_DEBT_CONFIRM", "ACC_DEBT_CONFIRM",
                    "Biên bản đối chiếu công nợ",
                    "BIÊN BẢN XÁC NHẬN & ĐỐI CHIẾU CÔNG NỢ",
                    "ĐẠI DIỆN ĐƠN VỊ", "ĐẠI DIỆN ĐỐI TÁC"),
            new TemplateSpec("ACC_TPL_FS_DOSSIER", "ACC_FS_DOSSIER",
                    "Hồ sơ Báo cáo tài chính (B01/B02/B03/B09)",
                    "BÁO CÁO TÀI CHÍNH TỔNG HỢP (VAS)",
                    "KẾ TOÁN TRƯỞNG", "TỔNG GIÁM ĐỐC / CFO"),
            new TemplateSpec("ACC_TPL_TT96_EXPLAIN", "ACC_TT96_EXPLAIN",
                    "Công văn giải trình chênh lệch TT96",
                    "CÔNG VĂN GIẢI TRÌNH CHÊNH LỆCH LỢI NHUẬN (TT96)",
                    "NGƯỜI LẬP CÔNG VĂN", "NGƯỜI ĐẠI DIỆN PHÁP LUẬT"),
            new TemplateSpec("ACC_TPL_IPO_PROCEEDS", "ACC_IPO_PROCEEDS",
                    "Báo cáo tiến độ giải ngân vốn IPO",
                    "BÁO CÁO TÌNH HÌNH SỬ DỤNG VỐN THU ĐƯỢC TỪ IPO",
                    "KẾ TOÁN TRƯỞNG", "HỘI ĐỒNG QUẢN TRỊ"),
            new TemplateSpec("ACC_TPL_CASHBOOK", "ACC_CASHBOOK",
                    "Sổ quỹ tiền mặt / tiền gửi",
                    "SỔ QUỸ TIỀN MẶT / TIỀN GỬI NGÂN HÀNG",
                    "THỦ QUỸ", "KẾ TOÁN TRƯỞNG")
    );

    @Inject PluginDataClient client;
    @Inject TenantContext context;
    @Inject Instance<ModuleStatusPort> moduleStatus;

    @Override
    @Transactional
    public int ensureAccountingTemplatesForCurrentTenant() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(ResponseKey.MODULE.getKey(), MODULE_KEY));
        }
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        List<Map<String, Object>> existing = client.query(
                "doctpl.template.list",
                DocumentTemplateTypedQueries.build("doctpl.template.list", Map.of("size", 500), context),
                Map.of("size", 500)).rows();

        int count = 0;
        UUID actorId = context.userId();
        for (TemplateSpec spec : SPECS) {
            Map<String, Object> match = existing.stream()
                    .filter(r -> spec.code.equals(Rows.str(r, "template_code"))
                            && "TENANT".equalsIgnoreCase(Rows.str(r, "scope_level"))
                            && "ACTIVE".equalsIgnoreCase(Rows.str(r, "status")))
                    .findFirst().orElse(null);

            if (match != null) {
                UUID activeVerId = Rows.uuid(match, "active_version_id");
                if (activeVerId != null) {
                    var verRows = client.query(
                            "doctpl.version.get",
                            DocumentTemplateTypedQueries.build("doctpl.version.get", Map.of("id", activeVerId), context),
                            Map.of("id", activeVerId)).rows();
                    if (!verRows.isEmpty() && "PUBLISHED".equalsIgnoreCase(Rows.str(verRows.get(0), "version_status"))) {
                        continue;
                    }
                    if (!verRows.isEmpty()) {
                        publishVersion(activeVerId, actorId);
                        count++;
                        continue;
                    }
                }
                UUID verId = insertPublishedVersion(Rows.uuid(match, "id"), spec, actorId);
                updateActiveVersion(match, verId);
                count++;
                continue;
            }

            Map<String, Object> params = new LinkedHashMap<>();
            params.put("template_code", spec.code);
            params.put("name", spec.name);
            params.put("module_code", "accounting");
            params.put("entity_type", spec.entityType);
            params.put("form_id", null);
            params.put("scope_level", "TENANT");
            params.put("branch_id", null);
            params.put("lang", "vi");
            params.put("designer_mode", "VISUAL_PRINT");
            params.put("paper_preset", PaperSizePreset.A4.name());
            params.put("is_system_readonly", false);
            params.put("parent_template_id", null);
            params.put("active_version_id", null);
            params.put("status", "ACTIVE");
            params.put("created_by", actorId);
            params.put("updated_at", OffsetDateTime.now());
            var inserted = client.write(
                    "doctpl.template.insert",
                    DocumentTemplateTypedQueries.build("doctpl.template.insert", params, context),
                    params).first();
            UUID templateId = UUID.fromString(String.valueOf(inserted.get("id")));
            UUID verId = insertPublishedVersion(templateId, spec, actorId);
            Map<String, Object> tplUpdate = new LinkedHashMap<>();
            tplUpdate.put("id", templateId);
            tplUpdate.put("name", spec.name);
            tplUpdate.put("scope_level", "TENANT");
            tplUpdate.put("branch_id", null);
            tplUpdate.put("lang", "vi");
            tplUpdate.put("designer_mode", "VISUAL_PRINT");
            tplUpdate.put("paper_preset", PaperSizePreset.A4.name());
            tplUpdate.put("active_version_id", verId);
            tplUpdate.put("updated_at", OffsetDateTime.now());
            client.write(
                    "doctpl.template.update",
                    DocumentTemplateTypedQueries.build("doctpl.template.update", tplUpdate, context),
                    tplUpdate);
            count++;
        }
        return count;
    }

    private UUID insertPublishedVersion(UUID templateId, TemplateSpec spec, UUID actorId) {
        JsonNode layout = accountingLayout(spec);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_id", templateId);
        params.put("version_number", 1);
        params.put("version_status", "PUBLISHED");
        params.put("source_format", null);
        params.put("source_storage_key", null);
        params.put("source_sha256", null);
        params.put("linked_office_doc_id", null);
        params.put("linked_office_doc_version", null);
        params.put("visual_layout", layout.toString());
        params.put("paper_config", TemplateRegistryService.defaultPaperConfig(PaperSizePreset.A4).toString());
        params.put("signature_config", null);
        params.put("watermark_policy", TemplateRegistryService.defaultWatermarkPolicy().toString());
        params.put("email_template_config", null);
        params.put("merge_fields_used", "[]");
        params.put("validation_errors", "[]");
        params.put("block_editable_export_on_draft", false);
        params.put("track_reprint_copy", true);
        params.put("enable_qr_verification", true);
        params.put("change_note", "Auto-seeded standard Accounting SME template");
        params.put("is_locked_immutable", true);
        params.put("is_system_readonly", false);
        params.put("created_by", actorId);
        params.put("approved_by", actorId);
        params.put("published_at", OffsetDateTime.now());
        params.put("updated_at", OffsetDateTime.now());
        var row = client.write(
                "doctpl.version.insert",
                DocumentTemplateTypedQueries.build("doctpl.version.insert", params, context),
                params).first();
        return UUID.fromString(String.valueOf(row.get("id")));
    }

    private void publishVersion(UUID versionId, UUID actorId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("version_status", "PUBLISHED");
        params.put("approved_by", actorId);
        params.put("published_at", OffsetDateTime.now());
        params.put("is_locked_immutable", true);
        params.put("updated_at", OffsetDateTime.now());
        client.write(
                "doctpl.version.update",
                DocumentTemplateTypedQueries.build("doctpl.version.update", params, context),
                params);
    }

    private void updateActiveVersion(Map<String, Object> template, UUID versionId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", Rows.uuid(template, "id"));
        params.put("name", Rows.str(template, "name"));
        params.put("scope_level", Rows.str(template, "scope_level"));
        params.put("branch_id", Rows.uuid(template, "branch_id"));
        params.put("lang", Rows.str(template, "lang"));
        params.put("designer_mode", Rows.str(template, "designer_mode"));
        params.put("paper_preset", Rows.str(template, "paper_preset"));
        params.put("active_version_id", versionId);
        params.put("updated_at", OffsetDateTime.now());
        client.write(
                "doctpl.template.update",
                DocumentTemplateTypedQueries.build("doctpl.template.update", params, context),
                params);
    }

    private static JsonNode accountingLayout(TemplateSpec spec) {
        JsonNode paper = TemplateRegistryService.defaultPaperConfig(PaperSizePreset.A4);
        ObjectNode layout = Json.MAPPER.createObjectNode();
        layout.put("version", 1);
        layout.set("page", paper);
        ArrayNode bands = Json.MAPPER.createArrayNode();

        // HEADER
        ObjectNode header = Json.MAPPER.createObjectNode();
        header.put("id", "header");
        header.put("type", "HEADER");
        header.put("heightMm", 24);
        header.put("repeatOnEveryPage", true);
        ArrayNode hEls = Json.MAPPER.createArrayNode();
        hEls.add(textEl("h-org", 0, 0, 120, 7, "{{org.name}}", 12, true, "left"));
        hEls.add(textEl("h-code", 120, 0, 62, 7, "Số CT: {{document_code}}", 9, true, "right"));
        hEls.add(textEl("h-addr", 0, 7, 120, 6, "{{org.address}} | ĐT: {{org.phone}}", 8, false, "left"));
        hEls.add(textEl("h-date", 120, 7, 62, 6, "Ngày: {{doc_date}}", 8, false, "right"));
        hEls.add(lineEl("h-line", 0, 17, 182));
        header.set("elements", hEls);
        bands.add(header);

        // BODY
        ObjectNode body = Json.MAPPER.createObjectNode();
        body.put("id", "body");
        body.put("type", "BODY");
        body.put("heightMm", 0);
        body.put("repeatOnEveryPage", false);
        ArrayNode bEls = Json.MAPPER.createArrayNode();
        bEls.add(textEl("b-title", 0, 4, 182, 10, spec.heading, 14, true, "center"));
        bEls.add(textEl("b-sub", 0, 15, 182, 6, "Trạng thái: {{status}} | Kỳ hạch toán: {{period_key}}", 9, false, "center"));
        bEls.add(fieldEl("b-partner", 0, 26, 90, 12, "Đối tác / Nhân viên", "{{partner_name}}"));
        bEls.add(fieldEl("b-amount", 92, 26, 90, 12, "Số tiền ({{currency_code}})", "{{amount_formatted}}"));
        bEls.add(fieldEl("b-desc", 0, 42, 182, 14, "Diễn giải / Nội dung", "{{description}}"));

        // Detail table bound to `lines`
        ObjectNode tbl = Json.MAPPER.createObjectNode();
        tbl.put("id", "b-lines");
        tbl.put("type", "TABLE");
        tbl.put("xMm", 0);
        tbl.put("yMm", 62);
        tbl.put("widthMm", 182);
        tbl.put("heightMm", 45);
        tbl.put("binding", "lines");
        ArrayNode cols = Json.MAPPER.createArrayNode();
        cols.add(col("label", "Khoản mục / Diễn giải"));
        cols.add(col("code", "Mã / TK"));
        cols.add(col("value", "Giá trị"));
        tbl.set("columns", cols);
        bEls.add(tbl);

        // Signature block
        ObjectNode sig = Json.MAPPER.createObjectNode();
        sig.put("id", "b-sign");
        sig.put("type", "SIGNATURE");
        sig.put("xMm", 0);
        sig.put("yMm", 118);
        sig.put("widthMm", 182);
        sig.put("heightMm", 32);
        sig.put("keepTogether", true);
        ArrayNode sigCols = Json.MAPPER.createArrayNode();
        sigCols.add(sigCol(spec.sigLeft, "Ký, ghi rõ họ tên"));
        sigCols.add(sigCol(spec.sigRight, "Ký, đóng dấu, ghi rõ họ tên"));
        sig.set("columns", sigCols);
        bEls.add(sig);

        body.set("elements", bEls);
        bands.add(body);

        // FOOTER
        ObjectNode footer = Json.MAPPER.createObjectNode();
        footer.put("id", "footer");
        footer.put("type", "FOOTER");
        footer.put("heightMm", 10);
        footer.put("repeatOnEveryPage", true);
        ArrayNode fEls = Json.MAPPER.createArrayNode();
        fEls.add(textEl("f-page", 0, 0, 182, 6, "Chứng từ kết xuất từ Open-ERP Accounting | Trang {{page}} / {{pages}}", 8, false, "center"));
        footer.set("elements", fEls);
        bands.add(footer);

        layout.set("bands", bands);
        return layout;
    }

    private static ObjectNode textEl(String id, double x, double y, double w, double h,
                                     String text, double pt, boolean bold, String align) {
        ObjectNode n = Json.MAPPER.createObjectNode();
        n.put("id", id); n.put("type", "TEXT");
        n.put("xMm", x); n.put("yMm", y); n.put("widthMm", w); n.put("heightMm", h);
        n.put("text", text); n.put("fontSizePt", pt); n.put("bold", bold); n.put("align", align);
        return n;
    }

    private static ObjectNode fieldEl(String id, double x, double y, double w, double h,
                                      String label, String binding) {
        ObjectNode n = Json.MAPPER.createObjectNode();
        n.put("id", id); n.put("type", "FIELD");
        n.put("xMm", x); n.put("yMm", y); n.put("widthMm", w); n.put("heightMm", h);
        n.put("label", label); n.put("binding", binding);
        n.put("fontSizePt", 9.5); n.put("bold", false); n.put("align", "left");
        return n;
    }

    private static ObjectNode lineEl(String id, double x, double y, double w) {
        ObjectNode n = Json.MAPPER.createObjectNode();
        n.put("id", id); n.put("type", "LINE");
        n.put("xMm", x); n.put("yMm", y); n.put("widthMm", w); n.put("heightMm", 0.4);
        return n;
    }

    private static ObjectNode col(String field, String label) {
        ObjectNode n = Json.MAPPER.createObjectNode();
        n.put("field", field); n.put("label", label);
        return n;
    }

    private static ObjectNode sigCol(String title, String subtitle) {
        ObjectNode n = Json.MAPPER.createObjectNode();
        n.put("title", title); n.put("subtitle", subtitle);
        return n;
    }
}
