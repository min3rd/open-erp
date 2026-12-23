package com.vn9melody.openerp.plugins.inappnotification.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders CRM event notifications from i18n keys + business parameters
 * (Sprint 14 / ADR-S14-002 1.1 §6). The event payload never carries localized
 * copy, UUIDs or technical labels; the handler passes only the notification
 * type code and an allowlist of business parameters to this renderer.
 */
public final class CrmNotificationRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z_]+)}");
    private static final Pattern UUID_LIKE = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Set<String> BUSINESS_PARAMS = Set.of(
            "hours_left", "remaining_hours", "days_left", "remaining_days", "aging_bucket",
            "sla_type", "count");

    private CrmNotificationRenderer() {
    }

    public static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "crm.lead.sla_warning",
            "crm.lead.sla_breached",
            "crm.contract.renewal_due",
            "crm.receivable.overdue",
            "crm.ticket.sla_warning",
            "crm.ticket.sla_breached",
            "crm.csat.requested");

    public record Rendered(String title, String body, String level) {
    }

    public enum NotificationType {
        CRM_LEAD_SLA_WARNING("CRM_LEAD_SLA_WARNING", "notification.crm.lead_sla_warning",
                "Cảnh báo SLA tiềm năng", "Tiềm năng {entity_code} sắp đến hạn xử lý ({hours_left} giờ còn lại).",
                "Lead SLA warning", "Lead {entity_code} is approaching its response deadline ({hours_left} hours left)."),
        CRM_LEAD_SLA_BREACHED("CRM_LEAD_SLA_BREACHED", "notification.crm.lead_sla_breached",
                "Vi phạm SLA tiềm năng", "Tiềm năng {entity_code} đã quá hạn xử lý.",
                "Lead SLA breached", "Lead {entity_code} has passed its response deadline."),
        CRM_CONTRACT_RENEWAL_DUE("CRM_CONTRACT_RENEWAL_DUE", "notification.crm.contract_renewal_due",
                "Hợp đồng sắp hết hạn", "Hợp đồng {entity_code} sẽ hết hạn trong {days_left} ngày.",
                "Contract renewal due", "Contract {entity_code} expires in {days_left} days."),
        CRM_RECEIVABLE_OVERDUE("CRM_RECEIVABLE_OVERDUE", "notification.crm.receivable_overdue",
                "Công nợ quá hạn", "Khoản công nợ {entity_code} đã quá hạn (nhóm tuổi nợ {aging_bucket}).",
                "Receivable overdue", "Receivable {entity_code} is overdue (aging bucket {aging_bucket})."),
        CRM_TICKET_SLA_WARNING("CRM_TICKET_SLA_WARNING", "notification.crm.ticket_sla_warning",
                "Cảnh báo SLA ticket", "Ticket {entity_code} sắp đến hạn xử lý ({hours_left} giờ còn lại).",
                "Ticket SLA warning", "Ticket {entity_code} is approaching its SLA deadline ({hours_left} hours left)."),
        CRM_TICKET_SLA_BREACHED("CRM_TICKET_SLA_BREACHED", "notification.crm.ticket_sla_breached",
                "Vi phạm SLA ticket", "Ticket {entity_code} đã quá hạn SLA.",
                "Ticket SLA breached", "Ticket {entity_code} has breached its SLA."),
        CRM_CSAT_REQUESTED("CRM_CSAT_REQUESTED", "notification.crm.csat_requested",
                "Yêu cầu khảo sát hài lòng", "Ticket {entity_code} đã đóng; vui lòng gửi khảo sát mức độ hài lòng.",
                "CSAT survey requested", "Ticket {entity_code} is closed; please send the satisfaction survey.");

        private final String code;
        private final String keyPrefix;
        private final String viTitle;
        private final String viBody;
        private final String enTitle;
        private final String enBody;

        NotificationType(String code, String keyPrefix, String viTitle, String viBody,
                         String enTitle, String enBody) {
            this.code = code;
            this.keyPrefix = keyPrefix;
            this.viTitle = viTitle;
            this.viBody = viBody;
            this.enTitle = enTitle;
            this.enBody = enBody;
        }

        public String code() {
            return code;
        }

        public String titleKey() {
            return keyPrefix + ".title";
        }

        public String bodyKey() {
            return keyPrefix + ".body";
        }

        public static NotificationType fromEventType(String eventType) {
            if (eventType == null) {
                return null;
            }
            return switch (eventType) {
                case "crm.lead.sla_warning" -> CRM_LEAD_SLA_WARNING;
                case "crm.lead.sla_breached" -> CRM_LEAD_SLA_BREACHED;
                case "crm.contract.renewal_due" -> CRM_CONTRACT_RENEWAL_DUE;
                case "crm.receivable.overdue" -> CRM_RECEIVABLE_OVERDUE;
                case "crm.ticket.sla_warning" -> CRM_TICKET_SLA_WARNING;
                case "crm.ticket.sla_breached" -> CRM_TICKET_SLA_BREACHED;
                case "crm.csat.requested" -> CRM_CSAT_REQUESTED;
                default -> null;
            };
        }

        public static NotificationType fromCode(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String normalized = raw.trim().toUpperCase(Locale.ROOT)
                    .replaceAll("[^A-Z0-9]+", "_");
            if (normalized.startsWith("CRM_")) {
                normalized = normalized.substring(4);
            }
            for (NotificationType type : values()) {
                String name = type.code.startsWith("CRM_")
                        ? type.code.substring(4) : type.code;
                if (name.equals(normalized)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * Renders the notification title/body for one type from the payload's
     * business parameters. Missing business parameters render as "-"; values
     * that look like UUIDs are never placed in the copy.
     */
    public static Rendered render(NotificationType type, Map<String, Object> payload) {
        if (type == null) {
            throw new IllegalArgumentException("notification type is required");
        }
        Map<String, Object> safe = payload == null ? Map.of() : payload;
        Map<String, Object> params = businessParams(safe);
        boolean english = isEnglish(safe);
        String titleTemplate = english ? type.enTitle : type.viTitle;
        String bodyTemplate = english ? type.enBody : type.viBody;
        return new Rendered(fill(titleTemplate, params), fill(bodyTemplate, params),
                level(safe.get("severity")));
    }

    /** Maps payload severity to the notification level enum (INFO/WARN/ERROR). */
    public static String level(Object severity) {
        if (severity == null) {
            return "INFO";
        }
        String value = String.valueOf(severity).trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "WARNING", "WARN" -> "WARN";
            case "CRITICAL", "ERROR" -> "ERROR";
            default -> "INFO";
        };
    }

    private static boolean isEnglish(Map<String, Object> payload) {
        Object raw = payload.get("language");
        if (raw == null) {
            raw = payload.get("locale");
        }
        return raw != null && String.valueOf(raw).trim().toLowerCase(Locale.ROOT).startsWith("en");
    }

    private static Map<String, Object> businessParams(Map<String, Object> payload) {
        Map<String, Object> values = new LinkedHashMap<>();
        Object nested = payload.get("params");
        if (nested instanceof Map<?, ?> map) {
            for (String key : BUSINESS_PARAMS) {
                Object value = map.get(key);
                if (value != null) {
                    values.put(key, safeParam(value));
                }
            }
        }
        for (String key : BUSINESS_PARAMS) {
            if (!values.containsKey(key) && payload.get(key) != null) {
                values.put(key, safeParam(payload.get(key)));
            }
        }
        values.put("entity_code", safeEntityCode(payload.get("entity_code")));
        return values;
    }

    private static Object safeParam(Object value) {
        if (value instanceof Number) {
            return value;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || UUID_LIKE.matcher(text).matches()) {
            return "-";
        }
        return text.length() > 80 ? text.substring(0, 80) : text;
    }

    private static String safeEntityCode(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || UUID_LIKE.matcher(text).matches()) {
            return "-";
        }
        return text.length() > 60 ? text.substring(0, 60) : text;
    }

    private static String fill(String template, Map<String, Object> values) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = values.get(key);
            String replacement = value == null ? "-" : String.valueOf(value);
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /** Ordered list of the i18n keys rendered for a type (diagnostics/tests). */
    public static List<String> i18nKeys(NotificationType type) {
        return List.of(type.titleKey(), type.bodyKey());
    }
}
