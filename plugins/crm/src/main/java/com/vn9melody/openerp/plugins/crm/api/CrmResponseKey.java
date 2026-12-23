package com.vn9melody.openerp.plugins.crm.api;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * CRM payload key catalog (DES-API-S14-001 1.1 §2). Every DTO field uses
 * {@code @JsonProperty(CrmResponseKey.Json.X)} so no payload key is a raw
 * string literal. Shared keys from the SDK {@code ResponseKey} remain valid.
 */
public enum CrmResponseKey {
    ID("id"),
    CODE("code"),
    NAME("name"),
    DESCRIPTION("description"),
    STATUS("status"),
    REASON("reason"),
    NOTE("note"),
    TYPE("type"),
    ACTION("action"),
    VALUE("value"),
    LABEL("label"),
    DISPLAY("display"),
    CREATED_AT("created_at"),
    UPDATED_AT("updated_at"),
    CREATED_BY("created_by"),
    UPDATED_BY("updated_by"),
    DELETED("deleted"),
    ITEMS("items"),
    PAGE("page"),
    SIZE("size"),
    TOTAL_ITEMS("total_items"),
    TOTAL_PAGES("total_pages"),
    TOTAL("total"),
    COUNT("count"),
    FIELD("field"),
    PARAMS("params"),
    ALLOWED("allowed"),
    SCOPE("scope"),
    MODULE("module"),
    PERMISSION("permission"),
    ACTOR_ID("actor_id"),
    ACTOR_ROLE("actor_role"),
    COMMENT("comment"),
    ENTITY_TYPE("entity_type"),
    ENTITY_ID("entity_id"),
    ENTITY_CODE("entity_code"),
    MESSAGE("message"),
    MAX_ROWS("max_rows"),
    REQUESTED_ROWS("requested_rows"),
    DEFINITION_KEY("definition_key"),
    TRIGGER_CODE("trigger_code"),
    FROM("from"),
    TO("to"),
    CURRENT_STATUS("current_status"),
    MATCHED_TYPE("matched_type"),
    ROW("row"),
    ROWS("rows"),
    ERRORS("errors"),
    MODE("mode"),
    MATCHES("matches"),
    MATCHES_COUNT("matches_count"),
    LEAD_COUNTS("lead_counts"),
    TOTAL_LEADS("total_leads"),
    OPEN_OPPORTUNITIES("open_opportunities"),
    OPEN_OPPORTUNITY_COUNT("open_opportunity_count"),
    WEIGHTED_PIPELINE_AMOUNT("weighted_pipeline_amount"),
    PENDING_ORDERS("pending_orders"),
    AR_DUE_AMOUNT("ar_due_amount"),
    TICKETS_SLA("tickets_sla"),
    MY_TASKS("my_tasks"),
    USER_ID("user_id"),
    TENANT_ID("tenant_id"),
    BRANCH_ID("branch_id"),
    PIPELINE_ID("pipeline_id"),
    PRICE_LIST_ID("price_list_id"),
    DATA_SCOPE("data_scope"),
    BRANCHES("branches"),
    PIPELINES("pipelines"),
    PRICE_LISTS("price_lists"),
    DEFAULT_BRANCH_ID("default_branch_id"),
    DEFAULT_PIPELINE_ID("default_pipeline_id"),
    DEFAULT_PRICE_LIST_ID("default_price_list_id"),
    PERMISSIONS("permissions"),
    ROLES("roles"),
    BRANCH_CODE("branch_code"),
    BRANCH_NAME("branch_name"),
    PIPELINE_CODE("pipeline_code"),
    PIPELINE_NAME("pipeline_name"),
    LEAD_ID("lead_id"),
    LEAD_CODE("lead_code"),
    COMPANY_NAME("company_name"),
    TAX_CODE("tax_code"),
    PHONE("phone"),
    PHONE_NORMALIZED("phone_normalized"),
    EMAIL("email"),
    EMAIL_NORMALIZED("email_normalized"),
    SOURCE_CODE("source_code"),
    INDUSTRY_CODE("industry_code"),
    REFERRER_TYPE("referrer_type"),
    REFERRER_EMPLOYEE_ID("referrer_employee_id"),
    REFERRER_ACCOUNT_ID("referrer_account_id"),
    REFERRER_NAME("referrer_name"),
    REFERRER_PHONE("referrer_phone"),
    REFERRER_NOTE("referrer_note"),
    REFERRER_DISPLAY("referrer_display"),
    REFERRER_ACTIVE("referrer_active"),
    OWNER_EMPLOYEE_ID("owner_employee_id"),
    OWNER_DISPLAY("owner_display"),
    TEAM_ID("team_id"),
    SLA_DEADLINE_AT("sla_deadline_at"),
    SLA_STATE("sla_state"),
    FIRST_CONTACT_AT("first_contact_at"),
    RECLAIM_AT("reclaim_at"),
    LOST_REASON_CODE("lost_reason_code"),
    CONVERTED_ACCOUNT_ID("converted_account_id"),
    CONVERTED_CONTACT_ID("converted_contact_id"),
    CONVERTED_OPPORTUNITY_ID("converted_opportunity_id"),
    CONVERTED_AT("converted_at"),
    CUSTOM_FIELDS_DATA("custom_fields_data"),
    FORM_VERSION("form_version"),
    ARCHIVED_AT("archived_at"),
    DUPLICATE_WARNINGS("duplicate_warnings"),
    CREATED("created"),
    SKIPPED("skipped"),
    ACCOUNT_ID("account_id"),
    CONTACT_ID("contact_id"),
    OPPORTUNITY_ID("opportunity_id"),
    CREATE_OPPORTUNITY("create_opportunity"),
    CONTACT("contact"),
    OPPORTUNITY("opportunity"),
    SOURCE_LEAD_ID("source_lead_id"),
    NEW_OWNER_EMPLOYEE_ID("new_owner_employee_id"),
    OWNER_ID("owner_id"),
    ACCOUNT_CODE("account_code"),
    CUSTOMER_TYPE("customer_type"),
    PARENT_ACCOUNT_ID("parent_account_id"),
    PARENT_DISPLAY("parent_display"),
    TIER("tier"),
    PAYMENT_TERM_CODE("payment_term_code"),
    CREDIT_LIMIT("credit_limit"),
    CREDIT_LIMIT_UNLIMITED("credit_limit_unlimited"),
    CREDIT_LIMIT_PENDING("credit_limit_pending"),
    REMAINING_CREDIT("remaining_credit"),
    OPEN_RECEIVABLE("open_receivable"),
    PENDING_EXPOSURE("pending_exposure"),
    CURRENCY_CODE("currency_code"),
    BLACKLIST_REASON("blacklist_reason"),
    MERGED_INTO_ACCOUNT_ID("merged_into_account_id"),
    MERGED_INTO_DISPLAY("merged_into_display"),
    PROFILE("profile"),
    CONTACTS("contacts"),
    ORDERS_SUMMARY("orders_summary"),
    AR_SUMMARY("ar_summary"),
    TICKETS_SUMMARY("tickets_summary"),
    RECENT_ACTIVITIES("recent_activities"),
    TOTAL_ORDERS("total_orders"),
    TOTAL_AR("total_ar"),
    OVERDUE_COUNT("overdue_count"),
    AGING_BUCKETS("aging_buckets"),
    BUCKETS("buckets"),
    CURRENT("current"),
    DAYS_1_30("days_1_30"),
    DAYS_31_60("days_31_60"),
    DAYS_61_90("days_61_90"),
    OVER_90("over_90"),
    AMOUNT("amount"),
    FULL_NAME("full_name"),
    TITLE("title"),
    ROLE("role"),
    IS_PRIMARY("is_primary"),
    IS_ACTIVE("is_active"),
    ADDRESS_ID("address_id"),
    ADDRESS_TYPE("address_type"),
    RECIPIENT_NAME("recipient_name"),
    ADDRESS_LINE1("address_line1"),
    ADDRESS_LINE2("address_line2"),
    WARD("ward"),
    DISTRICT("district"),
    PROVINCE("province"),
    COUNTRY("country"),
    IS_DEFAULT("is_default"),
    AS_OF("as_of"),
    NEW_LIMIT("new_limit"),
    UNLIMITED("unlimited"),
    REQUEST_ID("request_id"),
    RESULT_STATUS("result_status"),
    SOURCE_ACCOUNT_ID("source_account_id"),
    FIELDS("fields"),
    ENTRY_ID("entry_id"),
    ENTRY_TYPE("entry_type"),
    ENTRY_DATE("entry_date"),
    DUE_DATE("due_date"),
    DEBIT_AMOUNT("debit_amount"),
    CREDIT_AMOUNT("credit_amount"),
    ORDER_ID("order_id"),
    RMA_ID("rma_id"),
    RECEIPT_ID("receipt_id"),
    SOURCE_TYPE("source_type"),
    SOURCE_ID("source_id"),
    TOTAL_DEBIT("total_debit"),
    TOTAL_CREDIT("total_credit"),
    BALANCE("balance"),
    SORT_ORDER("sort_order"),
    STAGES("stages"),
    STAGE_ID("stage_id"),
    STAGE_NAME("stage_name"),
    STAGE_CODE("stage_code"),
    STAGE_TYPE("stage_type"),
    WIN_PROBABILITY("win_probability"),
    GUARDRAILS("guardrails"),
    EXPECTED_AMOUNT("expected_amount"),
    PROBABILITY("probability"),
    WEIGHTED_AMOUNT("weighted_amount"),
    EXPECTED_CLOSE_DATE("expected_close_date"),
    OPPORTUNITY_CODE("opportunity_code"),
    ACCOUNT_DISPLAY("account_display"),
    STAGE_ENTERED_AT("stage_entered_at"),
    BOARD("board"),
    HAS_MORE("has_more"),
    TOTAL_EXPECTED_AMOUNT("total_expected_amount"),
    TOTAL_WEIGHTED_AMOUNT("total_weighted_amount"),
    STAGE_COUNT("stage_count"),
    REQUIRED_FIELDS("required_fields"),
    OUTCOME("outcome"),
    FROM_STAGE_ID("from_stage_id"),
    TO_STAGE_ID("to_stage_id"),
    PIPELINE("pipeline"),
    STAGE("stage"),
    APPLIES_TO("applies_to"),
    CUSTOMER_ID("customer_id"),
    VALID_FROM("valid_from"),
    VALID_TO("valid_to"),
    PRIORITY("priority"),
    SKU_ID("sku_id"),
    SKU_CODE("sku_code"),
    UOM_CODE("uom_code"),
    UNIT_PRICE("unit_price"),
    MIN_QTY("min_qty"),
    DISCOUNT_PCT("discount_pct"),
    ITEM_ID("item_id"),
    VALID_ON("valid_on"),
    QUOTATION_ID("quotation_id"),
    QUOTATION_NO("quotation_no"),
    CURRENT_VERSION_ID("current_version_id"),
    VALID_UNTIL("valid_until"),
    SUBTOTAL("subtotal"),
    DISCOUNT_TOTAL("discount_total"),
    TAX_TOTAL("tax_total"),
    GRAND_TOTAL("grand_total"),
    SOURCE_REF_ID("source_ref_id"),
    VERSIONS("versions"),
    LINES("lines"),
    VERSION_ID("version_id"),
    VERSION_NO("version_no"),
    REVISION_REASON("revision_reason"),
    IS_CURRENT("is_current"),
    APPROVED_AT("approved_at"),
    APPROVED_BY("approved_by"),
    LINE_NO("line_no"),
    SKU_DESCRIPTION("sku_description"),
    DISCOUNT_AMOUNT("discount_amount"),
    TAX_RATE("tax_rate"),
    LINE_SUBTOTAL("line_subtotal"),
    LINE_TOTAL("line_total"),
    AVAILABLE_QTY("available_qty"),
    TASK_ID("task_id"),
    QUOTE_ID("quote_id"),
    ACTIVITY_ID("activity_id"),
    ACTIVITY_TYPE("activity_type"),
    SUBJECT("subject"),
    CONTENT("content"),
    HAPPENED_AT("happened_at"),
    LOCATION("location"),
    METADATA("metadata"),
    DUE_AT("due_at"),
    ASSIGNEE_EMPLOYEE_ID("assignee_employee_id"),
    ASSIGNEE_DISPLAY("assignee_display"),
    COMPLETED_AT("completed_at"),
    APPROVAL_HISTORY("approval_history"),
    FIELD_DIFFS("field_diffs"),
    LINEAGE("lineage"),
    LEDGER_REFS("ledger_refs"),
    FIELD_NAME("field_name"),
    OLD_VALUE("old_value"),
    NEW_VALUE("new_value"),
    CHANGED_BY("changed_by"),
    CHANGED_AT("changed_at"),
    DECIDED_AT("decided_at"),
    DECISION("decision"),
    WORKFLOW_INSTANCE_ID("workflow_instance_id"),
    STEP_NO("step_no"),
    SOURCE_EVENT_ID("source_event_id"),
    RELATION("relation"),
    FROM_TYPE("from_type"),
    FROM_ID("from_id"),
    TO_TYPE("to_type"),
    TO_ID("to_id"),
    NODES("nodes"),
    EDGES("edges"),
    FROM_DISPLAY("from_display"),
    TO_DISPLAY("to_display"),
    GENERATED_AT("generated_at"),
    FORMAT("format"),
    ROW_COUNT("row_count"),
    DOWNLOAD_URL("download_url"),
    FORM_ID("form_id"),
    SCHEMA_JSON("schema_json"),
    SYSTEM_LOCKED_FIELDS("system_locked_fields"),
    SCOPE_LEVEL("scope_level"),
    FORM_SNAPSHOT_ID("form_snapshot_id"),
    SYSTEM_LOCKED_HASH("system_locked_hash"),
    CAPTURED_AT("captured_at"),
    APPROVAL_ID("approval_id"),
    LINEAGE_EDGES("lineage_edges"),
    SETTINGS_ID("settings_id"),
    LEAD_LAYER_ENABLED("lead_layer_enabled"),
    DISCOUNT_APPROVAL_THRESHOLD_PCT("discount_approval_threshold_pct"),
    DISCOUNT_APPROVAL_THRESHOLD_AMOUNT("discount_approval_threshold_amount"),
    PREORDER_BACKORDER_ENABLED("preorder_backorder_enabled"),
    CSAT_ENABLED("csat_enabled"),
    CREDIT_OVERRIDE_ENABLED("credit_override_enabled"),
    LEAD_SLA_HOURS("lead_sla_hours"),
    SLA_WORK_HOURS("sla_work_hours"),
    WORKFLOW_DEFINITION_MAP("workflow_definition_map"),
    TIMEZONE("timezone"),
    SETTINGS_VERSION("settings_version"),
    RULE_ID("rule_id"),
    STRATEGY("strategy"),
    TARGET_EMPLOYEE_IDS("target_employee_ids"),
    NEXT_POINTER("next_pointer"),
    SLA_FIRST_CONTACT_HOURS("sla_first_contact_hours"),
    AUTO_RECLAIM("auto_reclaim"),
    FIELD_CODE("field_code"),
    POLICY_ID("policy_id"),
    FIRST_RESPONSE_HOURS("first_response_hours"),
    RESOLUTION_HOURS("resolution_hours"),
    WORK_HOURS("work_hours"),
    PAUSE_ON_WAITING_CUSTOMER("pause_on_waiting_customer"),
    WARNING_PCT("warning_pct"),
    ESCALATION_USER_IDS("escalation_user_ids"),
    EXPIRES_AT("expires_at"),
    TOKEN("token"),
    BUSINESS_KEY("business_key"),
    SOURCE_REF("source_ref"),
    INSTANCE_ID("instance_id"),
    ORDER_NO("order_no"),
    EXPECTED_DELIVERY_DATE("expected_delivery_date"),
    TICKET_ID("ticket_id"),
    TICKET_CODE("ticket_code"),
    TOTAL_AMOUNT("total_amount"),
    PENDING_COUNT("pending_count"),
    OPEN_TICKETS("open_tickets"),
    TOTAL_TICKETS("total_tickets"),
    OPEN_AMOUNT("open_amount"),
    OVERDUE_AMOUNT("overdue_amount"),
    SLA_BREACHED("sla_breached"),
    OWNER_NAME("owner_name"),
    VERSION_COUNT("version_count"),
    LINE_COUNT("line_count"),
    ITEMS_COUNT("items_count"),
    OPEN_OPPORTUNITY_AMOUNT("open_opportunity_amount"),
    ORDER_COUNT("order_count"),
    TOTAL_VALUE("total_value"),
    CONTACT_COUNT("contact_count"),
    ADDRESS_COUNT("address_count"),
    CLOSED_AT("closed_at"),
    CLOSED_BY("closed_by"),
    REASON_CODE("reason_code"),
    LOST_REASON("lost_reason"),
    AMOUNT_DUE("amount_due"),
    PAID_AMOUNT("paid_amount"),
    OUTSTANDING_AMOUNT("outstanding_amount"),
    ENTRY_COUNT("entry_count"),
    EXPORT_TOKEN("export_token"),
    QUOTATION_VERSION_ID("quotation_version_id"),
    PREVIOUS_VERSION_ID("previous_version_id"),
    LINK_ID("link_id"),
    REQUESTED_BY("requested_by"),
    ACTOR_NAME("actor_name"),
    ENTITY_LABEL("entity_label"),
    SNAPSHOT_ID("snapshot_id"),
    SCHEMA("schema"),
    LOCKED_FIELDS("locked_fields"),
    LEDGER_ENTRY_ID("ledger_entry_id"),
    REFUND_RECEIPT_ID("refund_receipt_id"),
    EXCHANGE_ORDER_ID("exchange_order_id"),
    SETTLEMENT_ID("settlement_id"),
    TOTAL_WEIGHT("total_weight"),
    WEIGHTED_TOTAL("weighted_total"),
    STAGE_TOTAL("stage_total"),
    OPEN_COUNT("open_count"),
    WON_COUNT("won_count"),
    LOST_COUNT("lost_count"),
    WIN_RATE("win_rate"),
    TOTAL_DEAL_VALUE("total_deal_value"),
    NEW("new"),
    CONTACTED("contacted"),
    QUALIFIED("qualified"),
    UNQUALIFIED("unqualified"),
    CONVERTED("converted"),
    RECLAIMED("reclaimed"),
    MINE("mine"),
    ALL("all"),
    IDEMPOTENCY_KEY("idempotency_key"),
    QTY("qty"),
    AVAILABLE("available"),
    REVERSAL_OF_ID("reversal_of_id"),
    REMAINING("remaining"),
    APPROVAL_TASK_ID("approval_task_id"),
    EMPLOYEES("employees"),
    SKU_NAME("sku_name"),
    ENTITY_DISPLAY("entity_display"),
    CONFIRMATION_MODE("confirmation_mode"),
    DELIVERED_AMOUNT("delivered_amount"),
    DELIVERED_QTY("delivered_qty"),
    CLOSED_REMAINING_QTY("closed_remaining_qty"),
    RESERVED_QTY("reserved_qty"),
    REQUIRED_AMOUNT("required_amount"),
    OVERRIDE_NEEDED("override_needed"),
    RESERVATION_LINES("reservation_lines"),
    RESERVATIONS("reservations"),
    RESERVATION_ID("reservation_id"),
    WAREHOUSE_ID("warehouse_id"),
    WAREHOUSE_CODE("warehouse_code"),
    WAREHOUSE_NAME("warehouse_name"),
    VOUCHER_ID("voucher_id"),
    VOUCHER_NO("voucher_no"),
    VOUCHER_TYPE("voucher_type"),
    POSTED_AT("posted_at"),
    DELIVERED_AT("delivered_at"),
    DELIVERIES("deliveries"),
    QUANTITY("quantity"),
    CONFIRMED_AT("confirmed_at"),
    CANCELLED_AT("cancelled_at"),
    CANCELLED_BY("cancelled_by"),
    CONTRACT_ID("contract_id"),
    CONTRACT_NO("contract_no"),
    SIGNED_DATE("signed_date"),
    START_DATE("start_date"),
    END_DATE("end_date"),
    CONTRACT_VALUE("contract_value"),
    RENEWAL_NOTICE_DAYS("renewal_notice_days"),
    MILESTONES("milestones"),
    MILESTONE_ID("milestone_id"),
    MILESTONE_NO("milestone_no"),
    ORDERS("orders"),
    SALES_ORDER_IDS("sales_order_ids"),
    RECEIPT_NO("receipt_no"),
    RECEIPT_DATE("receipt_date"),
    PAYMENT_METHOD("payment_method"),
    BANK_REFERENCE("bank_reference"),
    ALLOCATIONS("allocations"),
    ALLOCATION_TYPE("allocation_type"),
    ALLOCATION_ID("allocation_id"),
    REVERSED_AT("reversed_at"),
    REVERSED_BY("reversed_by"),
    POSTED_BY("posted_by"),
    TOTAL_OUTSTANDING("total_outstanding"),
    TOTAL_OVERDUE("total_overdue"),
    TOTAL_CUSTOMERS("total_customers"),
    AGING_BUCKET("aging_bucket"),
    BUCKET("bucket"),
    ACCOUNT_NAME("account_name"),
    RMA_NO("rma_no"),
    METHOD("method"),
    REASON_NOTE("reason_note"),
    RESTOCKING_FEE("restocking_fee"),
    ACCEPTED_RETURN_AMOUNT("accepted_return_amount"),
    INVENTORY_VOUCHER_ID("inventory_voucher_id"),
    INVENTORY_VOUCHER_NO("inventory_voucher_no"),
    STOCK_RECEIVED_AT("stock_received_at"),
    SETTLEMENTS("settlements"),
    ORDER_LINE_ID("order_line_id"),
    ACCEPTED_AMOUNT("accepted_amount"),
    CONDITION("condition"),
    LOT_ID("lot_id"),
    SERIAL_NOS("serial_nos"),
    SERIAL_NO("serial_no"),
    CATEGORY_CODE("category_code"),
    SLA_POLICY_ID("sla_policy_id"),
    FIRST_RESPONSE_DUE_AT("first_response_due_at"),
    RESOLUTION_DUE_AT("resolution_due_at"),
    FIRST_RESPONDED_AT("first_responded_at"),
    PAUSED_AT("paused_at"),
    PAUSED_TOTAL_SECONDS("paused_total_seconds"),
    RESOLUTION_NOTE("resolution_note"),
    SLA_EVENTS("sla_events"),
    EVENT_TYPE("event_type"),
    OCCURRED_AT("occurred_at"),
    DETAIL("detail"),
    SCORE("score"),
    CSAT("csat"),
    CSAT_RESPONSE_ID("csat_response_id"),
    SENT_AT("sent_at"),
    RESPONDED_AT("responded_at"),
    CHANNEL("channel"),
    CONVERSION_RATE("conversion_rate"),
    BY_STATUS("by_status"),
    BY_STAGE("by_stage"),
    BY_OWNER("by_owner"),
    BY_BRANCH("by_branch"),
    BY_REASON("by_reason"),
    BY_PRIORITY("by_priority"),
    BY_EMPLOYEE("by_employee"),
    BY_BUCKET("by_bucket"),
    BY_TEAM("by_team"),
    PERIOD_START("period_start"),
    PERIOD_END("period_end"),
    DATE_FROM("date_from"),
    DATE_TO("date_to"),
    TOTAL_DELIVERED_AMOUNT("total_delivered_amount"),
    AVERAGE_SCORE("average_score"),
    RESPONSE_RATE("response_rate"),
    RESPONSES_COUNT("responses_count"),
    DISTRIBUTION("distribution"),
    FIRST_RESPONSE_BREACHED("first_response_breached"),
    RESOLUTION_BREACHED("resolution_breached"),
    AVG_FIRST_RESPONSE_SECONDS("avg_first_response_seconds"),
    AVG_RESOLUTION_SECONDS("avg_resolution_seconds"),
    TOTAL_PAUSED_SECONDS("total_paused_seconds"),
    REPORT_CODE("report_code"),
    DOCUMENT_TYPE("document_type"),
    TEMPLATE_CODE("template_code"),
    TEMPLATE_ID("template_id"),
    TEMPLATE_VERSION_ID("template_version_id"),
    DOCTPL_SNAPSHOT_ID("doctpl_snapshot_id"),
    DOCUMENT_CODE("document_code"),
    DOCUMENT_ID("document_id"),
    REQUESTED("requested"),
    WATERMARK_MODE("watermark_mode"),
    WATERMARKED("watermarked"),
    VERIFY_TOKEN("verify_token"),
    ISSUED_AT("issued_at"),
    DOCUMENTS("documents"),
    EMAILS("emails"),
    EMAIL_LOG_ID("email_log_id"),
    DOCTPL_EMAIL_LOG_ID("doctpl_email_log_id"),
    RECIPIENT_COUNT("recipient_count"),
    CC("cc"),
    BCC("bcc"),
    LANGUAGE("language"),
    RUNTIME_PARAMS("runtime_params"),
    URL("url"),
    FORM_SUBMITTED_AT("submitted_at"),
    TOTAL_WEIGHTED("total_weighted"),
    TOTAL_EXPECTED("total_expected"),
    BY_CATEGORY("by_category"),
    RECEIPT_COUNT("receipt_count"),
    TOTAL_REFUNDED("total_refunded"),
    EXCHANGE_COUNT("exchange_count"),
    SALES_ORDER_ID("sales_order_id"),
    CONFIRMED_BY("confirmed_by"),
    REVERSAL_RECEIPT_ID("reversal_receipt_id"),
    TOTAL_REVENUE("total_revenue"),
    RESPONDED_COUNT("responded_count"),
    QUEUED_AT("queued_at");

    /**
     * Compile-time JSON names for Jackson annotations: {@code @JsonProperty}
     * requires constant expressions, which enum constants are not. Values
     * mirror the enum constants 1:1.
     */
    public interface Json {
        String ID = "id";
        String CODE = "code";
        String NAME = "name";
        String DESCRIPTION = "description";
        String STATUS = "status";
        String REASON = "reason";
        String NOTE = "note";
        String TYPE = "type";
        String ACTION = "action";
        String VALUE = "value";
        String LABEL = "label";
        String DISPLAY = "display";
        String CREATED_AT = "created_at";
        String UPDATED_AT = "updated_at";
        String CREATED_BY = "created_by";
        String UPDATED_BY = "updated_by";
        String DELETED = "deleted";
        String ITEMS = "items";
        String PAGE = "page";
        String SIZE = "size";
        String TOTAL_ITEMS = "total_items";
        String TOTAL_PAGES = "total_pages";
        String TOTAL = "total";
        String COUNT = "count";
        String FIELD = "field";
        String PARAMS = "params";
        String ALLOWED = "allowed";
        String SCOPE = "scope";
        String MODULE = "module";
        String PERMISSION = "permission";
        String ACTOR_ID = "actor_id";
        String ACTOR_ROLE = "actor_role";
        String COMMENT = "comment";
        String ENTITY_TYPE = "entity_type";
        String ENTITY_ID = "entity_id";
        String ENTITY_CODE = "entity_code";
        String MESSAGE = "message";
        String MAX_ROWS = "max_rows";
        String REQUESTED_ROWS = "requested_rows";
        String DEFINITION_KEY = "definition_key";
        String TRIGGER_CODE = "trigger_code";
        String FROM = "from";
        String TO = "to";
        String CURRENT_STATUS = "current_status";
        String MATCHED_TYPE = "matched_type";
        String ROW = "row";
        String ROWS = "rows";
        String ERRORS = "errors";
        String MODE = "mode";
        String MATCHES = "matches";
        String MATCHES_COUNT = "matches_count";
        String LEAD_COUNTS = "lead_counts";
        String TOTAL_LEADS = "total_leads";
        String OPEN_OPPORTUNITIES = "open_opportunities";
        String OPEN_OPPORTUNITY_COUNT = "open_opportunity_count";
        String WEIGHTED_PIPELINE_AMOUNT = "weighted_pipeline_amount";
        String PENDING_ORDERS = "pending_orders";
        String AR_DUE_AMOUNT = "ar_due_amount";
        String TICKETS_SLA = "tickets_sla";
        String MY_TASKS = "my_tasks";
        String USER_ID = "user_id";
        String TENANT_ID = "tenant_id";
        String BRANCH_ID = "branch_id";
        String PIPELINE_ID = "pipeline_id";
        String PRICE_LIST_ID = "price_list_id";
        String DATA_SCOPE = "data_scope";
        String BRANCHES = "branches";
        String PIPELINES = "pipelines";
        String PRICE_LISTS = "price_lists";
        String DEFAULT_BRANCH_ID = "default_branch_id";
        String DEFAULT_PIPELINE_ID = "default_pipeline_id";
        String DEFAULT_PRICE_LIST_ID = "default_price_list_id";
        String PERMISSIONS = "permissions";
        String ROLES = "roles";
        String BRANCH_CODE = "branch_code";
        String BRANCH_NAME = "branch_name";
        String PIPELINE_CODE = "pipeline_code";
        String PIPELINE_NAME = "pipeline_name";
        String LEAD_ID = "lead_id";
        String LEAD_CODE = "lead_code";
        String COMPANY_NAME = "company_name";
        String TAX_CODE = "tax_code";
        String PHONE = "phone";
        String PHONE_NORMALIZED = "phone_normalized";
        String EMAIL = "email";
        String EMAIL_NORMALIZED = "email_normalized";
        String SOURCE_CODE = "source_code";
        String INDUSTRY_CODE = "industry_code";
        String REFERRER_TYPE = "referrer_type";
        String REFERRER_EMPLOYEE_ID = "referrer_employee_id";
        String REFERRER_ACCOUNT_ID = "referrer_account_id";
        String REFERRER_NAME = "referrer_name";
        String REFERRER_PHONE = "referrer_phone";
        String REFERRER_NOTE = "referrer_note";
        String REFERRER_DISPLAY = "referrer_display";
        String REFERRER_ACTIVE = "referrer_active";
        String OWNER_EMPLOYEE_ID = "owner_employee_id";
        String OWNER_DISPLAY = "owner_display";
        String TEAM_ID = "team_id";
        String SLA_DEADLINE_AT = "sla_deadline_at";
        String SLA_STATE = "sla_state";
        String FIRST_CONTACT_AT = "first_contact_at";
        String RECLAIM_AT = "reclaim_at";
        String LOST_REASON_CODE = "lost_reason_code";
        String CONVERTED_ACCOUNT_ID = "converted_account_id";
        String CONVERTED_CONTACT_ID = "converted_contact_id";
        String CONVERTED_OPPORTUNITY_ID = "converted_opportunity_id";
        String CONVERTED_AT = "converted_at";
        String CUSTOM_FIELDS_DATA = "custom_fields_data";
        String FORM_VERSION = "form_version";
        String ARCHIVED_AT = "archived_at";
        String DUPLICATE_WARNINGS = "duplicate_warnings";
        String CREATED = "created";
        String SKIPPED = "skipped";
        String ACCOUNT_ID = "account_id";
        String CONTACT_ID = "contact_id";
        String OPPORTUNITY_ID = "opportunity_id";
        String CREATE_OPPORTUNITY = "create_opportunity";
        String CONTACT = "contact";
        String OPPORTUNITY = "opportunity";
        String SOURCE_LEAD_ID = "source_lead_id";
        String NEW_OWNER_EMPLOYEE_ID = "new_owner_employee_id";
        String OWNER_ID = "owner_id";
        String ACCOUNT_CODE = "account_code";
        String CUSTOMER_TYPE = "customer_type";
        String PARENT_ACCOUNT_ID = "parent_account_id";
        String PARENT_DISPLAY = "parent_display";
        String TIER = "tier";
        String PAYMENT_TERM_CODE = "payment_term_code";
        String CREDIT_LIMIT = "credit_limit";
        String CREDIT_LIMIT_UNLIMITED = "credit_limit_unlimited";
        String CREDIT_LIMIT_PENDING = "credit_limit_pending";
        String REMAINING_CREDIT = "remaining_credit";
        String OPEN_RECEIVABLE = "open_receivable";
        String PENDING_EXPOSURE = "pending_exposure";
        String CURRENCY_CODE = "currency_code";
        String BLACKLIST_REASON = "blacklist_reason";
        String MERGED_INTO_ACCOUNT_ID = "merged_into_account_id";
        String MERGED_INTO_DISPLAY = "merged_into_display";
        String PROFILE = "profile";
        String CONTACTS = "contacts";
        String ORDERS_SUMMARY = "orders_summary";
        String AR_SUMMARY = "ar_summary";
        String TICKETS_SUMMARY = "tickets_summary";
        String RECENT_ACTIVITIES = "recent_activities";
        String TOTAL_ORDERS = "total_orders";
        String TOTAL_AR = "total_ar";
        String OVERDUE_COUNT = "overdue_count";
        String AGING_BUCKETS = "aging_buckets";
        String BUCKETS = "buckets";
        String CURRENT = "current";
        String DAYS_1_30 = "days_1_30";
        String DAYS_31_60 = "days_31_60";
        String DAYS_61_90 = "days_61_90";
        String OVER_90 = "over_90";
        String AMOUNT = "amount";
        String FULL_NAME = "full_name";
        String TITLE = "title";
        String ROLE = "role";
        String IS_PRIMARY = "is_primary";
        String IS_ACTIVE = "is_active";
        String ADDRESS_ID = "address_id";
        String ADDRESS_TYPE = "address_type";
        String RECIPIENT_NAME = "recipient_name";
        String ADDRESS_LINE1 = "address_line1";
        String ADDRESS_LINE2 = "address_line2";
        String WARD = "ward";
        String DISTRICT = "district";
        String PROVINCE = "province";
        String COUNTRY = "country";
        String IS_DEFAULT = "is_default";
        String AS_OF = "as_of";
        String NEW_LIMIT = "new_limit";
        String UNLIMITED = "unlimited";
        String REQUEST_ID = "request_id";
        String RESULT_STATUS = "result_status";
        String SOURCE_ACCOUNT_ID = "source_account_id";
        String FIELDS = "fields";
        String ENTRY_ID = "entry_id";
        String ENTRY_TYPE = "entry_type";
        String ENTRY_DATE = "entry_date";
        String DUE_DATE = "due_date";
        String DEBIT_AMOUNT = "debit_amount";
        String CREDIT_AMOUNT = "credit_amount";
        String ORDER_ID = "order_id";
        String RMA_ID = "rma_id";
        String RECEIPT_ID = "receipt_id";
        String SOURCE_TYPE = "source_type";
        String SOURCE_ID = "source_id";
        String TOTAL_DEBIT = "total_debit";
        String TOTAL_CREDIT = "total_credit";
        String BALANCE = "balance";
        String SORT_ORDER = "sort_order";
        String STAGES = "stages";
        String STAGE_ID = "stage_id";
        String STAGE_NAME = "stage_name";
        String STAGE_CODE = "stage_code";
        String STAGE_TYPE = "stage_type";
        String WIN_PROBABILITY = "win_probability";
        String GUARDRAILS = "guardrails";
        String EXPECTED_AMOUNT = "expected_amount";
        String PROBABILITY = "probability";
        String WEIGHTED_AMOUNT = "weighted_amount";
        String EXPECTED_CLOSE_DATE = "expected_close_date";
        String OPPORTUNITY_CODE = "opportunity_code";
        String ACCOUNT_DISPLAY = "account_display";
        String STAGE_ENTERED_AT = "stage_entered_at";
        String BOARD = "board";
        String HAS_MORE = "has_more";
        String TOTAL_EXPECTED_AMOUNT = "total_expected_amount";
        String TOTAL_WEIGHTED_AMOUNT = "total_weighted_amount";
        String STAGE_COUNT = "stage_count";
        String REQUIRED_FIELDS = "required_fields";
        String OUTCOME = "outcome";
        String FROM_STAGE_ID = "from_stage_id";
        String TO_STAGE_ID = "to_stage_id";
        String PIPELINE = "pipeline";
        String STAGE = "stage";
        String APPLIES_TO = "applies_to";
        String CUSTOMER_ID = "customer_id";
        String VALID_FROM = "valid_from";
        String VALID_TO = "valid_to";
        String PRIORITY = "priority";
        String SKU_ID = "sku_id";
        String SKU_CODE = "sku_code";
        String UOM_CODE = "uom_code";
        String UNIT_PRICE = "unit_price";
        String MIN_QTY = "min_qty";
        String DISCOUNT_PCT = "discount_pct";
        String ITEM_ID = "item_id";
        String VALID_ON = "valid_on";
        String QUOTATION_ID = "quotation_id";
        String QUOTATION_NO = "quotation_no";
        String CURRENT_VERSION_ID = "current_version_id";
        String VALID_UNTIL = "valid_until";
        String SUBTOTAL = "subtotal";
        String DISCOUNT_TOTAL = "discount_total";
        String TAX_TOTAL = "tax_total";
        String GRAND_TOTAL = "grand_total";
        String SOURCE_REF_ID = "source_ref_id";
        String VERSIONS = "versions";
        String LINES = "lines";
        String VERSION_ID = "version_id";
        String VERSION_NO = "version_no";
        String REVISION_REASON = "revision_reason";
        String IS_CURRENT = "is_current";
        String APPROVED_AT = "approved_at";
        String APPROVED_BY = "approved_by";
        String LINE_NO = "line_no";
        String SKU_DESCRIPTION = "sku_description";
        String DISCOUNT_AMOUNT = "discount_amount";
        String TAX_RATE = "tax_rate";
        String LINE_SUBTOTAL = "line_subtotal";
        String LINE_TOTAL = "line_total";
        String AVAILABLE_QTY = "available_qty";
        String TASK_ID = "task_id";
        String QUOTE_ID = "quote_id";
        String ACTIVITY_ID = "activity_id";
        String ACTIVITY_TYPE = "activity_type";
        String SUBJECT = "subject";
        String CONTENT = "content";
        String HAPPENED_AT = "happened_at";
        String LOCATION = "location";
        String METADATA = "metadata";
        String DUE_AT = "due_at";
        String ASSIGNEE_EMPLOYEE_ID = "assignee_employee_id";
        String ASSIGNEE_DISPLAY = "assignee_display";
        String COMPLETED_AT = "completed_at";
        String APPROVAL_HISTORY = "approval_history";
        String FIELD_DIFFS = "field_diffs";
        String LINEAGE = "lineage";
        String LEDGER_REFS = "ledger_refs";
        String FIELD_NAME = "field_name";
        String OLD_VALUE = "old_value";
        String NEW_VALUE = "new_value";
        String CHANGED_BY = "changed_by";
        String CHANGED_AT = "changed_at";
        String DECIDED_AT = "decided_at";
        String DECISION = "decision";
        String WORKFLOW_INSTANCE_ID = "workflow_instance_id";
        String STEP_NO = "step_no";
        String SOURCE_EVENT_ID = "source_event_id";
        String RELATION = "relation";
        String FROM_TYPE = "from_type";
        String FROM_ID = "from_id";
        String TO_TYPE = "to_type";
        String TO_ID = "to_id";
        String NODES = "nodes";
        String EDGES = "edges";
        String FROM_DISPLAY = "from_display";
        String TO_DISPLAY = "to_display";
        String GENERATED_AT = "generated_at";
        String FORMAT = "format";
        String ROW_COUNT = "row_count";
        String DOWNLOAD_URL = "download_url";
        String FORM_ID = "form_id";
        String SCHEMA_JSON = "schema_json";
        String SYSTEM_LOCKED_FIELDS = "system_locked_fields";
        String SCOPE_LEVEL = "scope_level";
        String FORM_SNAPSHOT_ID = "form_snapshot_id";
        String SYSTEM_LOCKED_HASH = "system_locked_hash";
        String CAPTURED_AT = "captured_at";
        String APPROVAL_ID = "approval_id";
        String LINEAGE_EDGES = "lineage_edges";
        String SETTINGS_ID = "settings_id";
        String LEAD_LAYER_ENABLED = "lead_layer_enabled";
        String DISCOUNT_APPROVAL_THRESHOLD_PCT = "discount_approval_threshold_pct";
        String DISCOUNT_APPROVAL_THRESHOLD_AMOUNT = "discount_approval_threshold_amount";
        String PREORDER_BACKORDER_ENABLED = "preorder_backorder_enabled";
        String CSAT_ENABLED = "csat_enabled";
        String CREDIT_OVERRIDE_ENABLED = "credit_override_enabled";
        String LEAD_SLA_HOURS = "lead_sla_hours";
        String SLA_WORK_HOURS = "sla_work_hours";
        String WORKFLOW_DEFINITION_MAP = "workflow_definition_map";
        String TIMEZONE = "timezone";
        String SETTINGS_VERSION = "settings_version";
        String RULE_ID = "rule_id";
        String STRATEGY = "strategy";
        String TARGET_EMPLOYEE_IDS = "target_employee_ids";
        String NEXT_POINTER = "next_pointer";
        String SLA_FIRST_CONTACT_HOURS = "sla_first_contact_hours";
        String AUTO_RECLAIM = "auto_reclaim";
        String FIELD_CODE = "field_code";
        String POLICY_ID = "policy_id";
        String FIRST_RESPONSE_HOURS = "first_response_hours";
        String RESOLUTION_HOURS = "resolution_hours";
        String WORK_HOURS = "work_hours";
        String PAUSE_ON_WAITING_CUSTOMER = "pause_on_waiting_customer";
        String WARNING_PCT = "warning_pct";
        String ESCALATION_USER_IDS = "escalation_user_ids";
        String EXPIRES_AT = "expires_at";
        String TOKEN = "token";
        String BUSINESS_KEY = "business_key";
        String SOURCE_REF = "source_ref";
        String INSTANCE_ID = "instance_id";
        String ORDER_NO = "order_no";
        String EXPECTED_DELIVERY_DATE = "expected_delivery_date";
        String TICKET_ID = "ticket_id";
        String TICKET_CODE = "ticket_code";
        String TOTAL_AMOUNT = "total_amount";
        String PENDING_COUNT = "pending_count";
        String OPEN_TICKETS = "open_tickets";
        String TOTAL_TICKETS = "total_tickets";
        String OPEN_AMOUNT = "open_amount";
        String OVERDUE_AMOUNT = "overdue_amount";
        String SLA_BREACHED = "sla_breached";
        String OWNER_NAME = "owner_name";
        String VERSION_COUNT = "version_count";
        String LINE_COUNT = "line_count";
        String ITEMS_COUNT = "items_count";
        String OPEN_OPPORTUNITY_AMOUNT = "open_opportunity_amount";
        String ORDER_COUNT = "order_count";
        String TOTAL_VALUE = "total_value";
        String CONTACT_COUNT = "contact_count";
        String ADDRESS_COUNT = "address_count";
        String CLOSED_AT = "closed_at";
        String CLOSED_BY = "closed_by";
        String REASON_CODE = "reason_code";
        String LOST_REASON = "lost_reason";
        String AMOUNT_DUE = "amount_due";
        String PAID_AMOUNT = "paid_amount";
        String OUTSTANDING_AMOUNT = "outstanding_amount";
        String ENTRY_COUNT = "entry_count";
        String EXPORT_TOKEN = "export_token";
        String QUOTATION_VERSION_ID = "quotation_version_id";
        String PREVIOUS_VERSION_ID = "previous_version_id";
        String LINK_ID = "link_id";
        String REQUESTED_BY = "requested_by";
        String ACTOR_NAME = "actor_name";
        String ENTITY_LABEL = "entity_label";
        String SNAPSHOT_ID = "snapshot_id";
        String SCHEMA = "schema";
        String LOCKED_FIELDS = "locked_fields";
        String LEDGER_ENTRY_ID = "ledger_entry_id";
        String REFUND_RECEIPT_ID = "refund_receipt_id";
        String EXCHANGE_ORDER_ID = "exchange_order_id";
        String SETTLEMENT_ID = "settlement_id";
        String TOTAL_WEIGHT = "total_weight";
        String WEIGHTED_TOTAL = "weighted_total";
        String STAGE_TOTAL = "stage_total";
        String OPEN_COUNT = "open_count";
        String WON_COUNT = "won_count";
        String LOST_COUNT = "lost_count";
        String WIN_RATE = "win_rate";
        String TOTAL_DEAL_VALUE = "total_deal_value";
        String NEW = "new";
        String CONTACTED = "contacted";
        String QUALIFIED = "qualified";
        String UNQUALIFIED = "unqualified";
        String CONVERTED = "converted";
        String RECLAIMED = "reclaimed";
        String MINE = "mine";
        String ALL = "all";
        String IDEMPOTENCY_KEY = "idempotency_key";
        String QTY = "qty";
        String AVAILABLE = "available";
        String REVERSAL_OF_ID = "reversal_of_id";
        String REMAINING = "remaining";
        String APPROVAL_TASK_ID = "approval_task_id";
        String EMPLOYEES = "employees";
        String SKU_NAME = "sku_name";
        String ENTITY_DISPLAY = "entity_display";
        String CONFIRMATION_MODE = "confirmation_mode";
        String DELIVERED_AMOUNT = "delivered_amount";
        String DELIVERED_QTY = "delivered_qty";
        String CLOSED_REMAINING_QTY = "closed_remaining_qty";
        String RESERVED_QTY = "reserved_qty";
        String REQUIRED_AMOUNT = "required_amount";
        String OVERRIDE_NEEDED = "override_needed";
        String RESERVATION_LINES = "reservation_lines";
        String RESERVATIONS = "reservations";
        String RESERVATION_ID = "reservation_id";
        String WAREHOUSE_ID = "warehouse_id";
        String WAREHOUSE_CODE = "warehouse_code";
        String WAREHOUSE_NAME = "warehouse_name";
        String VOUCHER_ID = "voucher_id";
        String VOUCHER_NO = "voucher_no";
        String VOUCHER_TYPE = "voucher_type";
        String POSTED_AT = "posted_at";
        String DELIVERED_AT = "delivered_at";
        String DELIVERIES = "deliveries";
        String QUANTITY = "quantity";
        String CONFIRMED_AT = "confirmed_at";
        String CANCELLED_AT = "cancelled_at";
        String CANCELLED_BY = "cancelled_by";
        String CONTRACT_ID = "contract_id";
        String CONTRACT_NO = "contract_no";
        String SIGNED_DATE = "signed_date";
        String START_DATE = "start_date";
        String END_DATE = "end_date";
        String CONTRACT_VALUE = "contract_value";
        String RENEWAL_NOTICE_DAYS = "renewal_notice_days";
        String MILESTONES = "milestones";
        String MILESTONE_ID = "milestone_id";
        String MILESTONE_NO = "milestone_no";
        String ORDERS = "orders";
        String SALES_ORDER_IDS = "sales_order_ids";
        String RECEIPT_NO = "receipt_no";
        String RECEIPT_DATE = "receipt_date";
        String PAYMENT_METHOD = "payment_method";
        String BANK_REFERENCE = "bank_reference";
        String ALLOCATIONS = "allocations";
        String ALLOCATION_TYPE = "allocation_type";
        String ALLOCATION_ID = "allocation_id";
        String REVERSED_AT = "reversed_at";
        String REVERSED_BY = "reversed_by";
        String POSTED_BY = "posted_by";
        String TOTAL_OUTSTANDING = "total_outstanding";
        String TOTAL_OVERDUE = "total_overdue";
        String TOTAL_CUSTOMERS = "total_customers";
        String AGING_BUCKET = "aging_bucket";
        String BUCKET = "bucket";
        String ACCOUNT_NAME = "account_name";
        String RMA_NO = "rma_no";
        String METHOD = "method";
        String REASON_NOTE = "reason_note";
        String RESTOCKING_FEE = "restocking_fee";
        String ACCEPTED_RETURN_AMOUNT = "accepted_return_amount";
        String INVENTORY_VOUCHER_ID = "inventory_voucher_id";
        String INVENTORY_VOUCHER_NO = "inventory_voucher_no";
        String STOCK_RECEIVED_AT = "stock_received_at";
        String SETTLEMENTS = "settlements";
        String ORDER_LINE_ID = "order_line_id";
        String ACCEPTED_AMOUNT = "accepted_amount";
        String CONDITION = "condition";
        String LOT_ID = "lot_id";
        String SERIAL_NOS = "serial_nos";
        String SERIAL_NO = "serial_no";
        String CATEGORY_CODE = "category_code";
        String SLA_POLICY_ID = "sla_policy_id";
        String FIRST_RESPONSE_DUE_AT = "first_response_due_at";
        String RESOLUTION_DUE_AT = "resolution_due_at";
        String FIRST_RESPONDED_AT = "first_responded_at";
        String PAUSED_AT = "paused_at";
        String PAUSED_TOTAL_SECONDS = "paused_total_seconds";
        String RESOLUTION_NOTE = "resolution_note";
        String SLA_EVENTS = "sla_events";
        String EVENT_TYPE = "event_type";
        String OCCURRED_AT = "occurred_at";
        String DETAIL = "detail";
        String SCORE = "score";
        String CSAT = "csat";
        String CSAT_RESPONSE_ID = "csat_response_id";
        String SENT_AT = "sent_at";
        String RESPONDED_AT = "responded_at";
        String CHANNEL = "channel";
        String CONVERSION_RATE = "conversion_rate";
        String BY_STATUS = "by_status";
        String BY_STAGE = "by_stage";
        String BY_OWNER = "by_owner";
        String BY_BRANCH = "by_branch";
        String BY_REASON = "by_reason";
        String BY_PRIORITY = "by_priority";
        String BY_EMPLOYEE = "by_employee";
        String BY_BUCKET = "by_bucket";
        String BY_TEAM = "by_team";
        String PERIOD_START = "period_start";
        String PERIOD_END = "period_end";
        String DATE_FROM = "date_from";
        String DATE_TO = "date_to";
        String TOTAL_DELIVERED_AMOUNT = "total_delivered_amount";
        String AVERAGE_SCORE = "average_score";
        String RESPONSE_RATE = "response_rate";
        String RESPONSES_COUNT = "responses_count";
        String DISTRIBUTION = "distribution";
        String FIRST_RESPONSE_BREACHED = "first_response_breached";
        String RESOLUTION_BREACHED = "resolution_breached";
        String AVG_FIRST_RESPONSE_SECONDS = "avg_first_response_seconds";
        String AVG_RESOLUTION_SECONDS = "avg_resolution_seconds";
        String TOTAL_PAUSED_SECONDS = "total_paused_seconds";
        String REPORT_CODE = "report_code";
        String DOCUMENT_TYPE = "document_type";
        String TEMPLATE_CODE = "template_code";
        String TEMPLATE_ID = "template_id";
        String TEMPLATE_VERSION_ID = "template_version_id";
        String DOCTPL_SNAPSHOT_ID = "doctpl_snapshot_id";
        String DOCUMENT_CODE = "document_code";
        String WATERMARK_MODE = "watermark_mode";
        String WATERMARKED = "watermarked";
        String VERIFY_TOKEN = "verify_token";
        String ISSUED_AT = "issued_at";
        String DOCUMENTS = "documents";
        String EMAILS = "emails";
        String EMAIL_LOG_ID = "email_log_id";
        String DOCTPL_EMAIL_LOG_ID = "doctpl_email_log_id";
        String RECIPIENT_COUNT = "recipient_count";
        String CC = "cc";
        String BCC = "bcc";
        String LANGUAGE = "language";
        String RUNTIME_PARAMS = "runtime_params";
        String URL = "url";
        String FORM_SUBMITTED_AT = "submitted_at";
        String TOTAL_WEIGHTED = "total_weighted";
        String TOTAL_EXPECTED = "total_expected";
        String BY_CATEGORY = "by_category";
        String RECEIPT_COUNT = "receipt_count";
        String TOTAL_REFUNDED = "total_refunded";
        String EXCHANGE_COUNT = "exchange_count";
        String SALES_ORDER_ID = "sales_order_id";
        String CONFIRMED_BY = "confirmed_by";
        String REVERSAL_RECEIPT_ID = "reversal_receipt_id";
        String TOTAL_REVENUE = "total_revenue";
        String RESPONDED_COUNT = "responded_count";
        String QUEUED_AT = "queued_at";
        String DOCUMENT_ID = "document_id";
        String REQUESTED = "requested";
    }

    private final String key;

    CrmResponseKey(String key) {
        this.key = key;
    }

    @JsonValue
    public String getKey() {
        return key;
    }

    @Override
    public String toString() {
        return key;
    }
}
