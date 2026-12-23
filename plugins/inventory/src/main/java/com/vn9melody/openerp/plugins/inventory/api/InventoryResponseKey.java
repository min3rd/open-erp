package com.vn9melody.openerp.plugins.inventory.api;

import com.fasterxml.jackson.annotation.JsonValue;

/** DES-API-S13-001 §7 — every payload key is an enum constant (no string literal). */
public enum InventoryResponseKey {
    ID("id"),
    TENANT_ID("tenant_id"),
    WAREHOUSE_ID("warehouse_id"),
    BIN_ID("bin_id"),
    SKU_ID("sku_id"),
    LOT_ID("lot_id"),
    SERIAL_NO("serial_no"),
    STATUS("status"),
    VOUCHER_NO("voucher_no"),
    VOUCHER_TYPE("voucher_type"),
    POSTING_AT("posting_at"),
    ON_HAND_QTY("on_hand_qty"),
    RESERVED_QTY("reserved_qty"),
    AVAILABLE_QTY("available_qty"),
    IN_TRANSIT_QTY("in_transit_qty"),
    INCOMING_QTY("incoming_qty"),
    UNIT_COST("unit_cost"),
    STOCK_VALUE("stock_value"),
    QTY_REQUESTED("qty_requested"),
    QTY_RELEASED("qty_released"),
    QTY_CONSUMED("qty_consumed"),
    HOLD_EXPIRES_AT("hold_expires_at"),
    REFERENCE_TYPE("reference_type"),
    REFERENCE_CODE("reference_code"),
    REFERENCE_ID("reference_id"),
    FORM_VERSION("form_version"),
    CUSTOM_FIELDS_DATA("custom_fields_data"),
    EVENT_ID("event_id"),
    IDEMPOTENCY_KEY("idempotency_key"),
    CODE("code"),
    NAME("name"),
    QTY("qty"),
    SKU_CODE("sku_code"),
    TRACKING_MODE("tracking_mode"),
    BASE_UOM_ID("base_uom_id"),
    CONVERSION_FACTOR("conversion_factor"),
    UOM_ID("uom_id"),
    UOM_CODE("uom_code"),
    IS_BASE("is_base"),
    EXPIRY_DATE("expiry_date"),
    LOT_NO("lot_no"),
    QC_STATUS("qc_status"),
    SERIAL_IDS("serial_ids"),
    VARIANCE_QTY("variance_qty"),
    SYSTEM_QTY("system_qty"),
    COUNTED_QTY("counted_qty"),
    SUGGESTED_QTY("suggested_qty"),
    RESERVATION_NO("reservation_no"),
    RESERVATION_ID("reservation_id"),
    VOUCHER_ID("voucher_id"),
    LINE_ID("line_id"),
    ACTUAL_QTY("actual_qty"),
    EXPECTED_QTY("expected_qty"),
    RECEIVED_QTY("received_qty"),
    DAMAGED_QTY("damaged_qty"),
    DISCREPANCY_QTY("discrepancy_qty"),
    SESSION_ID("session_id"),
    SESSION_NO("session_no"),
    BLIND_COUNT("blind_count"),
    PERIOD_MONTH("period_month"),
    CLOSED_UNTIL("closed_until"),
    CLOSED_BY("closed_by"),
    REASON("reason"),
    CHECKER_USER_ID("checker_user_id"),
    ACTOR_ID("actor_id"),
    MAKER_ID("maker_id"),
    ACTION("action"),
    AVAILABLE("available"),
    REQUESTED("requested"),
    LAG_MS("lag_ms"),
    THRESHOLD_MS("threshold_ms"),
    RETRY_AFTER("retry_after"),
    PERMISSION("permission"),
    PLUGIN("plugin"),
    ENTITY_TYPE("entity_type"),
    ENTITY_ID("entity_id"),
    BEFORE_DATA("before_data"),
    AFTER_DATA("after_data"),
    FROM_TYPE("from_type"),
    TO_TYPE("to_type"),
    FROM_ID("from_id"),
    TO_ID("to_id"),
    LEDGER_ID("ledger_id"),
    ITEMS("items"),
    PAGE("page"),
    SIZE("size"),
    TOTAL_ITEMS("total_items"),
    TOTAL_PAGES("total_pages"),
    LINEAGE_HASH("lineage_hash"),
    REVERSAL_OF_ID("reversal_of_id"),
    BARCODE("barcode"),
    MIN_QTY("min_qty"),
    MAX_QTY("max_qty"),
    SAFETY_STOCK("safety_stock"),
    BRANCH_ID("branch_id"),
    WAREHOUSE_TYPE("warehouse_type"),
    BIN_MODE("bin_mode"),
    IS_FROZEN("is_frozen"),
    IS_DEFAULT("is_default"),
    IS_ACTIVE("is_active"),
    COST_STATUS("cost_status"),
    MOVEMENT_TYPE("movement_type"),
    QTY_BEFORE("qty_before"),
    COST_BEFORE("cost_before"),
    QTY_DELTA("qty_delta"),
    COST_IN("cost_in"),
    AVCO_AFTER("avco_after"),
    VALUE_AFTER("value_after"),
    THRESHOLD("threshold"),
    FIELD("field"),
    OPERATION("operation"),
    RESULT("result"),
    INSPECTOR_ID("inspector_id"),
    PASS_QTY("pass_qty"),
    FAIL_QTY("fail_qty"),
    DETECTED_AT("detected_at"),
    EMPLOYEE_ID("employee_id"),
    DEPARTMENT_ID("department_id"),
    MODE("mode"),
    DIRECTION("direction"),
    STRATEGY("strategy"),
    DOCUMENT_TYPE("document_type"),
    FORMAT("format"),
    ALLOW_NEGATIVE_STOCK_NAME("allow_negative_stock"),
    REQUIRE_QC_NAME("require_qc"),
    SORT_ORDER_NAME("sort_order"),
    ZONE_ID_NAME("zone_id"),
    OPENING_QTY_NAME("opening_qty"),
    RECEIVED_QTY_NAME("received_qty"),
    ISSUED_QTY_NAME("issued_qty"),
    CLOSING_QTY_NAME("closing_qty"),
    BUCKET_NAME("bucket"),
    BASE_QTY_NAME("base_qty"),
    SNAPSHOT_AT_NAME("snapshot_at"),
    COSTING_METHOD_NAME("costing_method"),
    ALLOW_NEGATIVE_DEFAULT_NAME("allow_negative_default"),
    REQUIRE_QC_DEFAULT_NAME("require_qc_default"),
    NEAR_EXPIRY_DAYS_NAME("near_expiry_days"),
    STALE_TRANSIT_DAYS_NAME("stale_transit_days"),
    SCOPE_NAME("scope"),
    FROM_NAME("from"),
    MAX_ROWS_NAME("max_rows"),
    // DES-API 0.3 additive keys
    RACK_ID("rack_id"),
    BRANCH_NAME("branch_name"),
    BASE_UOM("base_uom"),
    CATEGORY_NAME("category_name"),
    WAREHOUSE_CODE("warehouse_code"),
    WAREHOUSE_NAME("warehouse_name"),
    SKU_NAME("sku_name"),
    LINE_NO("line_no"),
    FROM_WAREHOUSE_ID("from_warehouse_id"),
    TO_WAREHOUSE_ID("to_warehouse_id"),
    FROM_WAREHOUSE_CODE("from_warehouse_code"),
    TO_WAREHOUSE_CODE("to_warehouse_code"),
    BALANCE_BEFORE("balance_before"),
    BALANCE_AFTER("balance_after"),
    UNLOCKED_AT("unlocked_at"),
    UNLOCK_APPROVER_ID("unlock_approver_id"),
    CREATED_AT("created_at"),
    ACTOR("actor"),
    BEFORE_VALUE("before_value"),
    AFTER_VALUE("after_value"),
    LINEAGE("lineage"),
    // DES-UI 0.6 §14 additive enrichment keys (no DDL, no contract break)
    TO_WAREHOUSE_NAME("to_warehouse_name"),
    FROM_WAREHOUSE_NAME("from_warehouse_name"),
    BIN_CODE("bin_code"),
    UNLOCK_APPROVER_NAME("unlock_approver_name"),
    // DES-API-S13-003 0.3 §7 + §14 A1–A8 additive keys (no duplicates)
    PERMISSIONS("permissions"),
    GENERATED_AT("generated_at"),
    WAREHOUSE("warehouse"),
    RECEIPTS("receipts"),
    ISSUES("issues"),
    TRANSFERS("transfers"),
    STOCKTAKES("stocktakes"),
    MASTER_DATA("master_data"),
    POLICY("policy"),
    CONTROLS("controls"),
    RECENT_AUDIT("recent_audit"),
    READY_TO_RECEIVE("ready_to_receive"),
    IN_QC("in_qc"),
    DRAFT("draft"),
    BACKORDER_DRAFT("backorder_draft"),
    READY_TO_DISPATCH("ready_to_dispatch"),
    IN_TRANSIT_INCOMING("in_transit_incoming"),
    OPEN_DISCREPANCIES("open_discrepancies"),
    COUNTING("counting"),
    REVIEWING("reviewing"),
    WAREHOUSES("warehouses"),
    WAREHOUSES_WITHOUT_BINS("warehouses_without_bins"),
    BINS("bins"),
    FROZEN_BINS("frozen_bins"),
    SKUS("skus"),
    INACTIVE_SKUS("inactive_skus"),
    LOTS("lots"),
    BLOCKED_LOTS("blocked_lots"),
    ACTIVE_PERIODS("active_periods"),
    NEAREST_CLOSED_UNTIL("nearest_closed_until"),
    CONFIGURED("configured"),
    BRANCH_CODE("branch_code"),
    QUERY("query"),
    MATCH_TYPE("match_type"),
    SERIAL_ID("serial_id"),
    FREEZE_REASON("freeze_reason"),
    FROZEN_AT("frozen_at"),
    ZONE_CODE("zone_code"),
    RACK_CODE("rack_code"),
    NAME_EN("name_en"),
    REASON_CODE("reason_code"),
    DISPATCHED_QTY("dispatched_qty"),
    RESOLUTION_STATUS("resolution_status"),
    RESOLVED_AT("resolved_at"),
    RESOLVED_BY_NAME("resolved_by_name"),
    CLOSED_AT("closed_at"),
    UNLOCK_REASON("unlock_reason"),
    CLOSED_BY_NAME("closed_by_name"),
    SCOPE_TYPE("scope_type"),
    PARENT_VOUCHER_ID("parent_voucher_id"),
    REVERSAL_VOUCHER_ID("reversal_voucher_id"),
    BACKORDER_VOUCHER_ID("backorder_voucher_id"),
    CURRENT_WAREHOUSE_CODE("current_warehouse_code"),
    CATEGORY_ID("category_id"),
    POSTED_BY("posted_by"),
    RESOLVED_BY("resolved_by"),
    REVERSAL_ID("reversal_id"),
    LINES("lines"),
    // Request validation / params keys (snake_case)
    CURRENT_STATUS("current_status"),
    EXPECTED_STATUS("expected_status"),
    EXPECTED_WAREHOUSE_ID("expected_warehouse_id"),
    ACTUAL_WAREHOUSE_ID("actual_warehouse_id"),
    INSPECTED_QTY("inspected_qty"),
    MIN("min"),
    MAX("max"),
    MISSING("missing"),
    UNEXPECTED("unexpected"),
    DUPLICATE("duplicate"),
    FIRST_NEGATIVE_AT("first_negative_at"),
    RESOLUTION("resolution"),
    // Rework 5 (DES-API-S13-004 §5/§7) additive keys
    LATITUDE("latitude"),
    LONGITUDE("longitude"),
    ADDRESS("address"),
    CLEAR_LOCATION("clear_location"),
    GRID_ROW("grid_row"),
    GRID_COL("grid_col"),
    GRID_LEVEL("grid_level"),
    ZONE_NAME("zone_name"),
    RACK_NAME("rack_name"),
    BIN_NAME("bin_name"),
    CURRENT_WAREHOUSE_NAME("current_warehouse_name"),
    ZONE("zone"),
    RACKS("racks"),
    RACKS_CREATED("racks_created"),
    BINS_CREATED("bins_created"),
    TILE_URL_TEMPLATE("tile_url_template"),
    TILE_ATTRIBUTION("tile_attribution"),
    TILE_ATTRIBUTION_URL("tile_attribution_url"),
    MAX_ZOOM("max_zoom"),
    GEOCODER_URL("geocoder_url"),
    GEOCODER_ENABLED("geocoder_enabled"),
    MAX_RACKS("max_racks"),
    MAX_BINS("max_bins"),
    TOTAL_ERRORS("total_errors"),
    EXPECTED_RACK_ROW("expected_rack_row"),
    CONFLICT("conflict"),
    VALUE("value"),
    // Sprint 14 / ADR-S14-002 additive keys (TASK-806 in-process contracts + event payload)
    VOUCHER_STATUS("voucher_status"),
    POSTED_AT("posted_at"),
    REVERSED_AT("reversed_at"),
    SOURCE_LINE_NO("source_line_no"),
    ALTERNATIVES("alternatives");

    /** Compile-time constants for @JsonProperty (annotation requires constants). */
    public interface Json {
        String ID = "id";
        String TENANT_ID = "tenant_id";
        String WAREHOUSE_ID = "warehouse_id";
        String BIN_ID = "bin_id";
        String SKU_ID = "sku_id";
        String LOT_ID = "lot_id";
        String SERIAL_NO = "serial_no";
        String STATUS = "status";
        String VOUCHER_NO = "voucher_no";
        String VOUCHER_TYPE = "voucher_type";
        String POSTING_AT = "posting_at";
        String ON_HAND_QTY = "on_hand_qty";
        String RESERVED_QTY = "reserved_qty";
        String AVAILABLE_QTY = "available_qty";
        String IN_TRANSIT_QTY = "in_transit_qty";
        String INCOMING_QTY = "incoming_qty";
        String UNIT_COST = "unit_cost";
        String STOCK_VALUE = "stock_value";
        String QTY_REQUESTED = "qty_requested";
        String QTY_RELEASED = "qty_released";
        String QTY_CONSUMED = "qty_consumed";
        String HOLD_EXPIRES_AT = "hold_expires_at";
        String REFERENCE_TYPE = "reference_type";
        String REFERENCE_CODE = "reference_code";
        String REFERENCE_ID = "reference_id";
        String FORM_VERSION = "form_version";
        String CUSTOM_FIELDS_DATA = "custom_fields_data";
        String EVENT_ID = "event_id";
        String IDEMPOTENCY_KEY = "idempotency_key";
        String CODE = "code";
        String NAME = "name";
        String QTY = "qty";
        String SKU_CODE = "sku_code";
        String TRACKING_MODE = "tracking_mode";
        String BASE_UOM_ID = "base_uom_id";
        String CONVERSION_FACTOR = "conversion_factor";
        String UOM_ID = "uom_id";
        String UOM_CODE = "uom_code";
        String IS_BASE = "is_base";
        String EXPIRY_DATE = "expiry_date";
        String LOT_NO = "lot_no";
        String QC_STATUS = "qc_status";
        String SERIAL_IDS = "serial_ids";
        String VARIANCE_QTY = "variance_qty";
        String SYSTEM_QTY = "system_qty";
        String COUNTED_QTY = "counted_qty";
        String SUGGESTED_QTY = "suggested_qty";
        String RESERVATION_NO = "reservation_no";
        String RESERVATION_ID = "reservation_id";
        String VOUCHER_ID = "voucher_id";
        String LINE_ID = "line_id";
        String ACTUAL_QTY = "actual_qty";
        String EXPECTED_QTY = "expected_qty";
        String RECEIVED_QTY = "received_qty";
        String DAMAGED_QTY = "damaged_qty";
        String DISCREPANCY_QTY = "discrepancy_qty";
        String SESSION_ID = "session_id";
        String SESSION_NO = "session_no";
        String BLIND_COUNT = "blind_count";
        String PERIOD_MONTH = "period_month";
        String CLOSED_UNTIL = "closed_until";
        String CLOSED_BY = "closed_by";
        String REASON = "reason";
        String CHECKER_USER_ID = "checker_user_id";
        String ACTOR_ID = "actor_id";
        String MAKER_ID = "maker_id";
        String ACTION = "action";
        String AVAILABLE = "available";
        String REQUESTED = "requested";
        String LAG_MS = "lag_ms";
        String THRESHOLD_MS = "threshold_ms";
        String RETRY_AFTER = "retry_after";
        String PERMISSION = "permission";
        String PLUGIN = "plugin";
        String ENTITY_TYPE = "entity_type";
        String ENTITY_ID = "entity_id";
        String BEFORE_DATA = "before_data";
        String AFTER_DATA = "after_data";
        String FROM_TYPE = "from_type";
        String TO_TYPE = "to_type";
        String FROM_ID = "from_id";
        String TO_ID = "to_id";
        String LEDGER_ID = "ledger_id";
        String ITEMS = "items";
        String PAGE = "page";
        String SIZE = "size";
        String TOTAL_ITEMS = "total_items";
        String TOTAL_PAGES = "total_pages";
        String LINEAGE_HASH = "lineage_hash";
        String REVERSAL_OF_ID = "reversal_of_id";
        String BARCODE = "barcode";
        String MIN_QTY = "min_qty";
        String MAX_QTY = "max_qty";
        String SAFETY_STOCK = "safety_stock";
        String BRANCH_ID = "branch_id";
        String WAREHOUSE_TYPE = "warehouse_type";
        String BIN_MODE = "bin_mode";
        String IS_FROZEN = "is_frozen";
        String IS_DEFAULT = "is_default";
        String IS_ACTIVE = "is_active";
        String COST_STATUS = "cost_status";
        String MOVEMENT_TYPE = "movement_type";
        String QTY_BEFORE = "qty_before";
        String COST_BEFORE = "cost_before";
        String QTY_DELTA = "qty_delta";
        String COST_IN = "cost_in";
        String AVCO_AFTER = "avco_after";
        String VALUE_AFTER = "value_after";
        String THRESHOLD = "threshold";
        String FIELD = "field";
        String OPERATION = "operation";
        String RESULT = "result";
        String INSPECTOR_ID = "inspector_id";
        String PASS_QTY = "pass_qty";
        String FAIL_QTY = "fail_qty";
        String DETECTED_AT = "detected_at";
        String EMPLOYEE_ID = "employee_id";
        String DEPARTMENT_ID = "department_id";
        String MODE = "mode";
        String DIRECTION = "direction";
        String STRATEGY = "strategy";
        String DOCUMENT_TYPE = "document_type";
        String FORMAT = "format";
        String ALLOW_NEGATIVE_STOCK_NAME = "allow_negative_stock";
        String REQUIRE_QC_NAME = "require_qc";
        String SORT_ORDER_NAME = "sort_order";
        String ZONE_ID_NAME = "zone_id";
        String OPENING_QTY_NAME = "opening_qty";
        String RECEIVED_QTY_NAME = "received_qty";
        String ISSUED_QTY_NAME = "issued_qty";
        String CLOSING_QTY_NAME = "closing_qty";
        String BUCKET_NAME = "bucket";
        String BASE_QTY_NAME = "base_qty";
        String SNAPSHOT_AT_NAME = "snapshot_at";
        String COSTING_METHOD_NAME = "costing_method";
        String ALLOW_NEGATIVE_DEFAULT_NAME = "allow_negative_default";
        String REQUIRE_QC_DEFAULT_NAME = "require_qc_default";
        String NEAR_EXPIRY_DAYS_NAME = "near_expiry_days";
        String STALE_TRANSIT_DAYS_NAME = "stale_transit_days";
        String SCOPE_NAME = "scope";
        String FROM_NAME = "from";
        String MAX_ROWS_NAME = "max_rows";
        // DES-API 0.3 additive keys
        String RACK_ID = "rack_id";
        String BRANCH_NAME = "branch_name";
        String BASE_UOM = "base_uom";
        String CATEGORY_NAME = "category_name";
        String WAREHOUSE_CODE = "warehouse_code";
        String WAREHOUSE_NAME = "warehouse_name";
        String SKU_NAME = "sku_name";
        String LINE_NO = "line_no";
        String FROM_WAREHOUSE_ID = "from_warehouse_id";
        String TO_WAREHOUSE_ID = "to_warehouse_id";
        String FROM_WAREHOUSE_CODE = "from_warehouse_code";
        String TO_WAREHOUSE_CODE = "to_warehouse_code";
        String BALANCE_BEFORE = "balance_before";
        String BALANCE_AFTER = "balance_after";
        String UNLOCKED_AT = "unlocked_at";
        String UNLOCK_APPROVER_ID = "unlock_approver_id";
        String CREATED_AT = "created_at";
        String ACTOR = "actor";
        String BEFORE_VALUE = "before_value";
        String AFTER_VALUE = "after_value";
        String LINEAGE = "lineage";
        // DES-UI 0.6 §14 additive enrichment keys
        String TO_WAREHOUSE_NAME = "to_warehouse_name";
        String FROM_WAREHOUSE_NAME = "from_warehouse_name";
        String BIN_CODE = "bin_code";
        String UNLOCK_APPROVER_NAME = "unlock_approver_name";
        // DES-API-S13-003 0.3 §7 + §14 A1–A8 additive keys
        String PERMISSIONS = "permissions";
        String GENERATED_AT = "generated_at";
        String WAREHOUSE = "warehouse";
        String RECEIPTS = "receipts";
        String ISSUES = "issues";
        String TRANSFERS = "transfers";
        String STOCKTAKES = "stocktakes";
        String MASTER_DATA = "master_data";
        String POLICY = "policy";
        String CONTROLS = "controls";
        String RECENT_AUDIT = "recent_audit";
        String READY_TO_RECEIVE = "ready_to_receive";
        String IN_QC = "in_qc";
        String DRAFT = "draft";
        String BACKORDER_DRAFT = "backorder_draft";
        String READY_TO_DISPATCH = "ready_to_dispatch";
        String IN_TRANSIT_INCOMING = "in_transit_incoming";
        String OPEN_DISCREPANCIES = "open_discrepancies";
        String COUNTING = "counting";
        String REVIEWING = "reviewing";
        String WAREHOUSES = "warehouses";
        String WAREHOUSES_WITHOUT_BINS = "warehouses_without_bins";
        String BINS = "bins";
        String FROZEN_BINS = "frozen_bins";
        String SKUS = "skus";
        String INACTIVE_SKUS = "inactive_skus";
        String LOTS = "lots";
        String BLOCKED_LOTS = "blocked_lots";
        String ACTIVE_PERIODS = "active_periods";
        String NEAREST_CLOSED_UNTIL = "nearest_closed_until";
        String CONFIGURED = "configured";
        String BRANCH_CODE = "branch_code";
        String QUERY = "query";
        String MATCH_TYPE = "match_type";
        String SERIAL_ID = "serial_id";
        String FREEZE_REASON = "freeze_reason";
        String FROZEN_AT = "frozen_at";
        String ZONE_CODE = "zone_code";
        String RACK_CODE = "rack_code";
        String NAME_EN = "name_en";
        String REASON_CODE = "reason_code";
        String DISPATCHED_QTY = "dispatched_qty";
        String RESOLUTION_STATUS = "resolution_status";
        String RESOLVED_AT = "resolved_at";
        String RESOLVED_BY_NAME = "resolved_by_name";
        String CLOSED_AT = "closed_at";
        String UNLOCK_REASON = "unlock_reason";
        String CLOSED_BY_NAME = "closed_by_name";
        String SCOPE_TYPE = "scope_type";
        String PARENT_VOUCHER_ID = "parent_voucher_id";
        String REVERSAL_VOUCHER_ID = "reversal_voucher_id";
        String BACKORDER_VOUCHER_ID = "backorder_voucher_id";
        String CURRENT_WAREHOUSE_CODE = "current_warehouse_code";
        String CATEGORY_ID = "category_id";
        String POSTED_BY = "posted_by";
        String RESOLVED_BY = "resolved_by";
        String REVERSAL_ID = "reversal_id";
        String LINES = "lines";
        // Request validation / params keys (snake_case)
        String CURRENT_STATUS = "current_status";
        String EXPECTED_STATUS = "expected_status";
        String EXPECTED_WAREHOUSE_ID = "expected_warehouse_id";
        String ACTUAL_WAREHOUSE_ID = "actual_warehouse_id";
        String INSPECTED_QTY = "inspected_qty";
        String MIN = "min";
        String MAX = "max";
        String MISSING = "missing";
        String UNEXPECTED = "unexpected";
        String DUPLICATE = "duplicate";
        String FIRST_NEGATIVE_AT = "first_negative_at";
        String RESOLUTION = "resolution";
        // Rework 5 (DES-API-S13-004 §5/§7) additive keys
        String LATITUDE = "latitude";
        String LONGITUDE = "longitude";
        String ADDRESS = "address";
        String CLEAR_LOCATION = "clear_location";
        String GRID_ROW = "grid_row";
        String GRID_COL = "grid_col";
        String GRID_LEVEL = "grid_level";
        String ZONE_NAME = "zone_name";
        String RACK_NAME = "rack_name";
        String BIN_NAME = "bin_name";
        String CURRENT_WAREHOUSE_NAME = "current_warehouse_name";
        String ZONE = "zone";
        String RACKS = "racks";
        String RACKS_CREATED = "racks_created";
        String BINS_CREATED = "bins_created";
        String TILE_URL_TEMPLATE = "tile_url_template";
        String TILE_ATTRIBUTION = "tile_attribution";
        String TILE_ATTRIBUTION_URL = "tile_attribution_url";
        String MAX_ZOOM = "max_zoom";
        String GEOCODER_URL = "geocoder_url";
        String GEOCODER_ENABLED = "geocoder_enabled";
        String MAX_RACKS = "max_racks";
        String MAX_BINS = "max_bins";
        String TOTAL_ERRORS = "total_errors";
        String EXPECTED_RACK_ROW = "expected_rack_row";
        String CONFLICT = "conflict";
        String VALUE = "value";
        // Sprint 14 / ADR-S14-002 additive keys
        String VOUCHER_STATUS = "voucher_status";
        String POSTED_AT = "posted_at";
        String REVERSED_AT = "reversed_at";
        String SOURCE_LINE_NO = "source_line_no";
        String ALTERNATIVES = "alternatives";
    }

    private final String key;

    InventoryResponseKey(String key) {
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
