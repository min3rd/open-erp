package com.vn9melody.openerp.plugins.inappnotification.service;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders Accounting outbox event notifications from business parameters
 * (Sprint 17 deep integration). Zero UUIDs or internal keys appear in copy.
 */
public final class AccountingNotificationRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z0-9_]+)}");

    private AccountingNotificationRenderer() {}

    public static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "accounting.payment_request.submitted",
            "accounting.payment_request.approved",
            "accounting.voucher.executed",
            "accounting.advance.overdue",
            "accounting.tt96.triggered",
            "accounting.fs.published"
    );

    public record Rendered(String title, String body, String level) {}

    public static Rendered render(String eventType, Map<String, Object> payload) {
        Map<String, Object> safe = payload == null ? Map.of() : payload;
        boolean english = "en".equalsIgnoreCase(String.valueOf(safe.getOrDefault("lang", "vi")));
        String code = String.valueOf(safe.getOrDefault("doc_code", "-"));
        String amount = String.valueOf(safe.getOrDefault("amount", "-"));
        String currency = String.valueOf(safe.getOrDefault("currency_code", "VND"));
        String period = String.valueOf(safe.getOrDefault("period_key", "-"));
        String partner = String.valueOf(safe.getOrDefault("partner_name", "-"));

        Map<String, String> params = new LinkedHashMap<>();
        params.put("doc_code", code);
        params.put("amount", amount);
        params.put("currency", currency);
        params.put("period", period);
        params.put("partner", partner);

        String title;
        String body;
        String level = "INFO";
        switch (eventType) {
            case "accounting.payment_request.submitted" -> {
                title = english ? "Payment request pending approval" : "Đề nghị thanh toán chờ duyệt";
                body = english
                        ? "Request {doc_code} for {partner} ({amount} {currency}) was submitted for approval."
                        : "Đề nghị {doc_code} cho {partner} ({amount} {currency}) đã được gửi duyệt.";
            }
            case "accounting.payment_request.approved" -> {
                title = english ? "Payment request approved" : "Đề nghị thanh toán đã duyệt";
                body = english
                        ? "Request {doc_code} ({amount} {currency}) is approved and ready for voucher creation."
                        : "Đề nghị {doc_code} ({amount} {currency}) đã được duyệt, sẵn sàng lập phiếu thu/chi.";
            }
            case "accounting.voucher.executed" -> {
                title = english ? "Cash/bank voucher executed" : "Chứng từ thu/chi đã thực hiện";
                body = english
                        ? "Voucher {doc_code} ({amount} {currency}) with {partner} has been posted."
                        : "Chứng từ {doc_code} ({amount} {currency}) của {partner} đã thực thu/chi và ghi sổ.";
            }
            case "accounting.advance.overdue" -> {
                level = "WARN";
                title = english ? "Overdue employee advance" : "Tạm ứng nhân viên quá hạn";
                body = english
                        ? "Advance {doc_code} ({amount} {currency}) is overdue for settlement."
                        : "Khoản tạm ứng {doc_code} ({amount} {currency}) đã quá hạn hoàn ứng.";
            }
            case "accounting.tt96.triggered" -> {
                level = "WARN";
                title = english ? "TT96 disclosure triggered" : "Cảnh báo giải trình TT96";
                body = english
                        ? "Period {period} triggered TT96 variance explanation filing {doc_code}."
                        : "Kỳ {period} phát sinh điều kiện giải trình chênh lệch TT96 ({doc_code}).";
            }
            case "accounting.fs.published" -> {
                title = english ? "Financial statement dossier published" : "Hồ sơ BCTC đã phát hành";
                body = english
                        ? "Financial statement dossier {doc_code} for period {period} has been published."
                        : "Hồ sơ BCTC {doc_code} kỳ {period} đã được phát hành chính thức.";
            }
            default -> {
                title = english ? "Accounting update" : "Cập nhật kế toán";
                body = english ? "Document {doc_code} updated." : "Chứng từ {doc_code} đã được cập nhật.";
            }
        }
        String severity = String.valueOf(safe.getOrDefault("severity", "")).toUpperCase(Locale.ROOT);
        if ("WARNING".equals(severity) || "WARN".equals(severity)) level = "WARN";
        else if ("CRITICAL".equals(severity) || "ERROR".equals(severity)) level = "ERROR";
        return new Rendered(fill(title, params), fill(body, params), level);
    }

    private static String fill(String template, Map<String, String> params) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(params.getOrDefault(m.group(1), "-")));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
