# [DES-API-S13-002] API Contract Bổ Sung — Kho Lạnh / Shelf-Life / Cảnh Báo Hết Hạn (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S13-002 / Thiết kế API bổ sung (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | **Draft / Proposed — Self-reviewed; CHƯA Approved; CODE BLOCKED** / **0.1** / 2026-12-16 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; reviewer độc lập & khách hàng **Pending** |
| Nguồn yêu cầu / gate | `FEAT-76` (Blocked) · `CONF-S13-003` 1.0 (BA viết song song, AC-003-01..03, **approval khách hàng Pending**) · `TASK-676` (DB/API additive) · `TASK-678` (scan/outbox/notification) |
| Đầu vào | [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) **0.4** (baseline — giữ nguyên contract) · [DES-DB-S13-002](../db/02_DES-DB-S13-002_inventory_cold_chain_shelf_life.md) 0.1 (Draft, bảng/cột tương ứng) · [api_standards.md](../../../../../.agents/rules/api_standards.md) · source thật `InventoryResponseDtos.java`, `InventoryResponseKey.java`, `InventoryErrorCode`, `ReportService.java:141-147,556-557` (hard-code 7 ngày) |
| Đọc trước / đọc tiếp | DES-API-S13-001 0.4 / DES-DB-S13-002 0.1 → (sau approval) TASK-676 → Developer → QA TR canonical bản mới |

> **CẤM CODE:** Thiết kế **Draft/Proposed**; **CODE BLOCKED tới khi khách hàng phê duyệt `CONF-S13-003` 1.0**. Không implement endpoint/DTO/event trước gate, không tự ký approval. `AC-16` giữ `Not Run` tới khi có bằng chứng quét + notification thật.

> **Ràng buộc ADDITIVE:** `DES-API-S13-001` **0.4 vẫn đúng hoàn toàn** — không đổi method/path/permission/field/key/status code đã có; mọi field/key/code mới là **bổ sung** (optional, `@JsonInclude(NON_NULL)`); endpoint mới là bổ sung, không sửa endpoint cũ. Mặc định `showTotal`/`totalId` của pagination (DES-UI 0.7 §15.1) là UI/shared, **không** thuộc hợp đồng API này và không làm thay đổi response.

---

## 1. Quy ước bất biến (kế thừa DES-API-S13-001 §1 — không tự sáng tạo)

- **Runtime base path** `/api/v1/plugins/runtime/inventory/api/v1/inventory/...` qua Core `PluginRuntimeGatewayResource`; path nội bộ `/api/v1/inventory/...`.
- **Auth/tenant:** JWT Bearer; `@RequirePermission` trên Resource; tenant lấy từ `guard.context().tenantId()` — **không có tham số `tenantId`/`warehouse` client gửi cho mutation**. Job quét chạy per-tenant transaction set context từ policy (DES-DB-S13-002 §4), không tin input client.
- **4 khuôn mẫu, UPPER_SNAKE_CASE, `params`, i18n:** Single `{success:true,code,message,params,data}`; Paginated `data:{items,page,size,total_items,total_pages}` (page 0-indexed, **không** `content`/`total_elements`); List `data:{items}`; Error `{success:false,code,message,params,errors:[{field,code,params}],timestamp}`. `message` tiếng Anh kỹ thuật/log; **cấm** nhét tiếng Việt vào `errors`/envelope.
- **DTO record định kiểu, `ResponseKey`:** mọi field/key qua `InventoryResponseKey`/`InventoryResponseKey.Json` (`@JsonProperty`), **cấm** `Map<String,Object>` và string literal. Enum Java↔TS 1-1.
- **Pagination invariant (DES-API §1.1):** `total_items` = tổng sau tenant + toàn bộ filter, độc lập `page`/`size`; count cùng điều kiện list; `pageThrough` khi nạp tập lớn — **cấm fix cứng `size=100` hoặc chỉ đọc trang 1**.
- **Giới hạn liên plugin:** mọi dữ liệu sang plugin khác (`in-app-notification`) đi **Kafka/outbox** (`event_id`, `idempotency_key`, inbox) — **ZERO REST**; HTTP control-plane thuần túy chỉ allowlist đã duyệt, không mang payload nghiệp vụ. Không SQL string/data access bằng chuỗi.

---

## 2. Endpoint bổ sung & mở rộng additive

Ký hiệu **S**=Single, **P**=Paginated, **L**=List. Mọi endpoint tiền tố `/api/v1/plugins/runtime/inventory`. Quyền dùng lại permission **có thật** trong `plugin.json` (`inventory:warehouse:read|manage`, `inventory:sku:read|manage`, `inventory:stock:read`, `inventory:config:manage`) — **không bịa permission mới**.

### 2.1. Mở rộng endpoint cũ (additive field trong request/response — không đổi path/contract cũ)

| Endpoint cũ | Bổ sung request / response field | Permission | Ghi chú tương thích |
| :--- | :--- | :--- | :--- |
| `POST /warehouses`, `PUT /warehouses/{id}` | request += `storage_class`, `temp_min_c`, `temp_max_c`; response `WarehouseDto` += 3 field (§3) | `inventory:warehouse:manage` | Field cũ giữ nguyên; `storage_class` default `AMBIENT` khi omitted; range null được phép |
| `GET /warehouses`, `GET /warehouses/{id}` | `WarehouseDto` += 3 field | `inventory:warehouse:read` | `total_items`/`total_pages` giữ nguyên (DES-API §1.1) |
| `POST /skus`, `PUT /skus/{id}` | request += `shelf_life_days?`, `best_before_only?`, `near_expiry_days?`; `SkuDto` += 3 field | `inventory:sku:manage` | `chk_sku_minmax` cũ vẫn áp; không đổi `tracking_mode` (BR-W03) |
| `GET /skus`, `GET /skus/{id}` | `SkuDto` += 3 field | `inventory:sku:read` | optional → có thể bị lược bỏ khi null |
| `GET /lots`, `GET /stock-balances` | `LotDto` += `expiry_source`, `best_before_date`, `days_to_expiry` (§3) | `inventory:sku:read` / `inventory:stock:read` | Không đổi `qc_status`/`INV_LOT_EXPIRED`; best-before chỉ gắn cờ |
| `POST /receipts/{id}/receive` (và mọi nơi nhận hàng) | request += `measured_temp_c?` (nhiệt độ đo thực tế) | `inventory:voucher:manage` | Nếu vượt `warehouse.temp_min/max` → `INV_TEMP_OUT_OF_RANGE` (§6) + audit/outbox; field omitted = không kiểm nhiệt |

### 2.2. Endpoint mới (bổ sung)

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/shelf-policy` | `inventory:stock:read` | — | S `INV_SHELF_POLICY_GET_SUCCESS` (`data=null` nếu tenant chưa có policy) | — |
| `PUT /api/v1/inventory/shelf-policy` | `inventory:config:manage` | `{ default_near_expiry_days, scan_enabled }` | S `INV_SHELF_POLICY_UPDATED` | `INV_SHELF_POLICY_DAYS_INVALID` |
| `GET /api/v1/inventory/expiry-alerts` | `inventory:stock:read` | `sku_id?, warehouse_id?, flag?, from?, to?, page, size, sort` | P `INV_EXPIRY_ALERT_LIST_SUCCESS` | `INV_DATE_RANGE_INVALID` |
| `GET /api/v1/inventory/expiry-alerts/{id}` | `inventory:stock:read` | — | S `INV_EXPIRY_ALERT_GET_SUCCESS` | `INV_EXPIRY_ALERT_NOT_FOUND` |
| `GET /api/v1/inventory/expiry-scans` | `inventory:stock:read` | `status?, from?, to?, page, size` | P `INV_EXPIRY_SCAN_LIST_SUCCESS` | `INV_DATE_RANGE_INVALID` |
| `GET /api/v1/inventory/expiry-scans/{id}` | `inventory:stock:read` | — | S `INV_EXPIRY_SCAN_GET_SUCCESS` | `INV_EXPIRY_SCAN_NOT_FOUND` |
| `POST /api/v1/inventory/expiry-scans` | `inventory:config:manage` | `{ scheduled_at?, idempotency_key }` (kích hoạt quét tay; job định kỳ không cần endpoint này) | S `INV_EXPIRY_SCAN_TRIGGERED` | `INV_EXPIRY_SCAN_CONFLICT`, `INV_SCAN_DISABLED` |

- Mọi endpoint P tuân §1.1: `total_items` sau tenant + filter (`flag`, `sku_id`, `warehouse_id`, khoảng ngày), **không** phụ thuộc `page`/`size`; QA seed >1 trang để đo `total_pages` và `pageThrough`. Không có endpoint nào nhận `tenant_id` từ client.
- `GET /expiry-alerts` là nguồn để UI (TASK-677 sau approval) hiển thị số ngày còn lại; frontend plugin **chỉ gọi backend plugin chính mình**, không REST sang notification/catalog/Core.

---

## 3. DTO record bổ sung (`InventoryResponseKey.Json`, không `Map`)

```java
// Mở rộng DTO cũ — record component mới đặt CUỐI, JsonInclude(NON_NULL)
public record WarehouseDtoV2(
    @JsonProperty(Json.ID) UUID id,
    @JsonProperty(Json.TENANT_ID) UUID tenantId,
    @JsonProperty(Json.CODE) String code,
    @JsonProperty(Json.NAME) String name,
    /* ...các component cũ giữ nguyên, không đổi tên/kiểu... */
    @JsonProperty(Json.STORAGE_CLASS) InventoryStorageClass storageClass,
    @JsonProperty(Json.TEMP_MIN_C) BigDecimal tempMinC,
    @JsonProperty(Json.TEMP_MAX_C) BigDecimal tempMaxC
) {}

public record SkuDtoV2(/* ...component cũ... */,
    @JsonProperty(Json.SHELF_LIFE_DAYS) Integer shelfLifeDays,
    @JsonProperty(Json.BEST_BEFORE_ONLY) Boolean bestBeforeOnly,
    @JsonProperty(Json.NEAR_EXPIRY_DAYS) Integer nearExpiryDays
) {}

public record LotDtoV2(/* id, tenant_id, sku_id, lot_no, mfg_date, expiry_date, qc_status... */,
    @JsonProperty(Json.EXPIRY_SOURCE) InventoryExpirySource expirySource,
    @JsonProperty(Json.BEST_BEFORE_DATE) LocalDate bestBeforeDate,
    @JsonProperty(Json.DAYS_TO_EXPIRY) Integer daysToExpiry
) {}

public record ShelfPolicyDto(
    @JsonProperty(Json.TENANT_ID) UUID tenantId,
    @JsonProperty(Json.DEFAULT_NEAR_EXPIRY_DAYS) Integer defaultNearExpiryDays,
    @JsonProperty(Json.SCAN_ENABLED) Boolean scanEnabled
) {}

public record ExpiryAlertDto(
    @JsonProperty(Json.ID) UUID id,
    @JsonProperty(Json.TENANT_ID) UUID tenantId,
    @JsonProperty(Json.SCAN_RUN_ID) UUID scanRunId,
    @JsonProperty(Json.LOT_ID) UUID lotId,
    @JsonProperty(Json.SKU_ID) UUID skuId,
    @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
    @JsonProperty(Json.EXPIRY_DATE) LocalDate expiryDate,
    @JsonProperty(Json.BEST_BEFORE_DATE) LocalDate bestBeforeDate,
    @JsonProperty(Json.DAYS_TO_EXPIRY) Integer daysToExpiry,
    @JsonProperty(Json.FLAG) InventoryExpiryAlertFlag flag,
    @JsonProperty(Json.EVENT_ID) UUID eventId,
    @JsonProperty(Json.NOTIFIED_AT) Instant notifiedAt
) {}

public record ExpiryScanRunDto(
    @JsonProperty(Json.ID) UUID id,
    @JsonProperty(Json.TENANT_ID) UUID tenantId,
    @JsonProperty(Json.SCHEDULED_AT) Instant scheduledAt,
    @JsonProperty(Json.STARTED_AT) Instant startedAt,
    @JsonProperty(Json.FINISHED_AT) Instant finishedAt,
    @JsonProperty(Json.STATUS) InventoryScanStatus status,
    @JsonProperty(Json.LOTS_SCANNED) Integer lotsScanned,
    @JsonProperty(Json.ALERTS_CREATED) Integer alertsCreated,
    @JsonProperty(Json.IDEMPOTENCY_KEY) String idempotencyKey
) {}
```

- **Không đổi DTO cũ:** nếu implementation chọn giữ tên record cũ thì thêm component ở cuối (backward-compatible), mapper điền field mới theo tenant; `@JsonInclude(NON_NULL)` → field null bị lược bỏ, UI coi thiếu = rỗng (không hiển thị raw key/UUID). Tên `WarehouseDtoV2` ở trên là minh họa — **ưu tiên thêm component vào record hiện có** để không phá consumer.
- `days_to_expiry = expiry_date - current_date` (âm = quá hạn), tính ở service theo tenant; best-before (`best_before_only=true`) → flag `BEST_BEFORE`, **không** chặn xuất; expiry cứng quá hạn → vẫn `INV_LOT_EXPIRED` như DES-API §6.
- Enrichment batch theo page (`IN :ids`), cấm N+1; không gọi REST Core/catalog — nguồn category/UoM đã blocked (DES-UI §15.5f).

---

## 4. Bốn khuôn mẫu (ví dụ cụ thể, code UPPER_SNAKE_CASE)

**4.1. Single** — `GET /api/v1/inventory/expiry-alerts/{id}`

```json
{
  "success": true,
  "code": "INV_EXPIRY_ALERT_GET_SUCCESS",
  "message": "Expiry alert retrieved successfully.",
  "params": {},
  "data": {
    "id": "9c1e...", "tenant_id": "42b5...", "lot_id": "7a20...", "sku_id": "5f31...",
    "expiry_date": "2026-12-20", "days_to_expiry": 4, "flag": "NEAR_EXPIRY",
    "event_id": "aa11...", "notified_at": null
  }
}
```

**4.2. Paginated** — `GET /api/v1/inventory/expiry-alerts?flag=NEAR_EXPIRY&page=0&size=20`

```json
{
  "success": true,
  "code": "INV_EXPIRY_ALERT_LIST_SUCCESS",
  "message": "Expiry alerts retrieved successfully.",
  "params": {},
  "data": {
    "items": [ { "id": "9c1e...", "flag": "NEAR_EXPIRY", "days_to_expiry": 4 } ],
    "page": 0, "size": 20, "total_items": 37, "total_pages": 2
  }
}
```

**4.3. List** — (không có endpoint List mới; kế thừa `GET /warehouses/{id}/zones`...) Ví dụ single-policy `$data=null` khi tenant chưa có policy:

```json
{
  "success": true,
  "code": "INV_SHELF_POLICY_GET_SUCCESS",
  "message": "Shelf policy not configured for this tenant.",
  "params": {},
  "data": null
}
```

**4.4. Error** — `POST /receipts/{id}/receive` khi nhiệt độ vượt ngưỡng kho lạnh

```json
{
  "success": false,
  "code": "INV_TEMP_OUT_OF_RANGE",
  "message": "Measured temperature is outside the warehouse storage range.",
  "params": { "warehouse_id": "8d21...", "storage_class": "FROZEN" },
  "errors": [ { "field": "measured_temp_c", "code": "VALIDATION_OUT_OF_RANGE", "params": { "min": -25, "max": -18, "actual": -12.5 } } ],
  "timestamp": "2026-12-16T10:30:00Z"
}
```

> Mọi ví dụ dùng `...` chỉ để rút gọn UUID trong tài liệu; khi code là UUID thật, không phải ký tự `...`. Không hardcode tiếng Việt vào `errors`/`message`.

---

## 5. Enum Java ↔ TypeScript 1-1 (bổ sung)

| Java enum (`...plugins.inventory.api`) | Giá trị | TypeScript enum (`@shared/enums/inventory.enum.ts`) | i18n key |
| :--- | :--- | :--- | :--- |
| `InventoryStorageClass` | AMBIENT, CHILLED, FROZEN | `InventoryStorageClass` | `enum.inventory.storage_class.FROZEN` |
| `InventoryExpirySource` | MANUAL, DERIVED_SHELF_LIFE | `InventoryExpirySource` | `enum.inventory.expiry_source.DERIVED_SHELF_LIFE` |
| `InventoryExpiryAlertFlag` | NEAR_EXPIRY, EXPIRED, BEST_BEFORE | `InventoryExpiryAlertFlag` | `enum.inventory.expiry_alert.NEAR_EXPIRY` |
| `InventoryScanStatus` | PENDING, RUNNING, COMPLETED, FAILED | `InventoryScanStatus` | `enum.inventory.scan_status.COMPLETED` |

Enum cũ (`InventoryLotQcStatus`, `InventoryVoucherStatus`, `InventoryTrackingMode`...) giữ nguyên; style token dùng `ColorVariant/SizeVariant/ShapeVariant`, không tạo variant riêng.

---

## 6. Bảng mã lỗi `UPPER_SNAKE_CASE` bổ sung

| `code` | HTTP | `params` / `errors[].field` | AC |
| :--- | :---: | :--- | :--- |
| `INV_TEMP_OUT_OF_RANGE` | 422 | `params:{warehouse_id,storage_class}`; field `measured_temp_c`, params `{min,max,actual}` | AC-003-01 |
| `INV_STORAGE_CLASS_INVALID` | 400 | field `storage_class` | AC-003-01 |
| `INV_TEMP_RANGE_INVALID` | 400 | field `temp_min_c`/`temp_max_c` | AC-003-01 |
| `INV_SHELF_POLICY_DAYS_INVALID` | 400 | field `default_near_expiry_days` | AC-003-03 |
| `INV_SHELF_LIFE_INVALID` | 400 | field `shelf_life_days`/`near_expiry_days` | AC-003-02 |
| `INV_SCAN_DISABLED` | 409 | `params:{tenant_id}` | AC-003-03 |
| `INV_EXPIRY_SCAN_CONFLICT` | 409 | `params:{scan_run_id,idempotency_key}` (retry chạy trùng) | AC-003-03 |
| `INV_EXPIRY_SCAN_NOT_FOUND` | 404 | `params:{scan_run_id}` | AC-003-03 |
| `INV_EXPIRY_ALERT_NOT_FOUND` | 404 | `params:{alert_id}` | AC-003-03 |
| `INV_NOTIFICATION_UNAVAILABLE` | 503 | `params:{plugin:"in-app-notification",retry_after}` | AC-003-03 |

Mã là constant Java `InventoryErrorCode.XXX` + key i18n Frontend `inventory.error.<CODE>` 1-1; **không** hardcode tiếng Việt. Lỗi cũ (`INV_LOT_EXPIRED`, `INV_DATE_RANGE_INVALID`, `SOD_VIOLATION`...) giữ nguyên.

---

## 7. ResponseKey bổ sung

Thêm hằng enum + `Json` constant (dùng `@JsonProperty(Json.X)`, **không** literal): `STORAGE_CLASS`, `TEMP_MIN_C`, `TEMP_MAX_C`, `MEASURED_TEMP_C`, `SHELF_LIFE_DAYS`, `BEST_BEFORE_ONLY`, `NEAR_EXPIRY_DAYS`, `DEFAULT_NEAR_EXPIRY_DAYS`, `SCAN_ENABLED`, `EXPIRY_SOURCE`, `BEST_BEFORE_DATE`, `DAYS_TO_EXPIRY`, `EXPIRY_ALERT_FLAG_NAME("flag")`, `SCAN_RUN_ID`, `ALERT_ID`, `SCANNED_AT`, `SCHEDULED_AT`, `STARTED_AT`, `FINISHED_AT`, `LOTS_SCANNED`, `ALERTS_CREATED`, `NOTIFIED_AT`, `EVENT_ID` (đã có), `IDEMPOTENCY_KEY` (đã có). Dùng lại key cũ: `ID`, `TENANT_ID`, `WAREHOUSE_ID`, `SKU_ID`, `LOT_ID`, `EXPIRY_DATE`, `STATUS`, `PAGE`, `SIZE`, `TOTAL_ITEMS`, `TOTAL_PAGES`, `ITEMS`. Unit test guard 1-1 enum↔Json (pattern SDK).

---

## 8. Side effect & inter-plugin (outbox → notification)

| Hành động | Ledger/Balance | Outbox event | Audit | Ghi chú |
| :--- | :---: | :--- | :--- | :--- |
| `PUT /shelf-policy` | — | — | UPDATE (policy) | Chỉ config tenant, không đụng tồn |
| `POST /expiry-scans` (job/quét tay) | — (không ghi ledger) | `inventory.lot.near_expiry` / `inventory.lot.expired` / `inventory.lot.best_before` | SYSTEM_SCHEDULER có tenant | Mỗi alert 1 `event_id` + `idempotency_key`; ghi `inventory_expiry_alert` + outbox trong **cùng transaction** |
| Nhận hàng vượt ngưỡng | — (không đổi chốt kho) | `inventory.temp.out_of_range` | UPDATE voucher + outbox | Trả 422 `INV_TEMP_OUT_OF_RANGE`, không post phiếu |

- Payload outbox typed: `{ event_id, idempotency_key, tenant_id, lot_id, sku_id, warehouse_id, flag, days_to_expiry, threshold_days, occurred_at }`. `in-app-notification` tiêu thụ qua **Kafka/outbox** (inbox `event_id`+`idempotency_key` chặn trùng); **ZERO REST** plugin→plugin/plugin→Core. Partition Kafka >= consumer mục tiêu. Retry duplicate → trả kết quả cũ, không phátNotification trùng.
- Không tự bật dịch vụ nặng khi không cần; read replica fail-closed khi lag/lỗi; ghi primary.

---

## 9. Truy vết, kiểm chứng & trạng thái

| AC | Thiết kế API | Item | Kiểm chứng (sau approval) |
| :--- | :--- | :--- | :--- |
| AC-003-01 | §2.1 warehouse storage/temp, `INV_TEMP_OUT_OF_RANGE`, enum `InventoryStorageClass` | `TASK-676` | PUT warehouse có range → GET trả field; nhận hàng `measured_temp_c` vượt → 422 + audit/outbox; tenant khác 404/403 |
| AC-003-02 | §2.1 SKU shelf-life/best-before, `LotDtoV2`, enum `InventoryExpirySource` | `TASK-676` | SKU có `shelf_life_days` → derive HSD đúng; `MANUAL` không bị ghi đè; best-before không chặn xuất, expiry cứng vẫn `INV_LOT_EXPIRED` |
| AC-003-03 | §2.2 alerts/scans, §4 templates, §6 lỗi, §8 outbox | `TASK-678` | Seed >1 trang → `total_items`/`total_pages` thật + `pageThrough`; retry scan idempotent; 2 tenant tách RLS; notification thật tiêu thụ event; `AC-16` Not Run → verdict thật |

- **Kiểm chứng chung:** schema 4 template, `code` UPPER_SNAKE_CASE, DTO `record`, `ResponseKey`, 0 `Map<String,Object>`, `message` không tiếng Việt, tenant từ JWT (không param client), pagination §1.1, 0 REST cross-plugin/SQL string — JUnit5+RestAssured trên **PostgreSQL/Redis thật** (không H2/mock).
- **Trạng thái:** **Draft / Proposed — Self-reviewed**. Reviewer độc lập & khách hàng **Pending**; **không** `DES Approved`. **CODE BLOCKED tới khi `CONF-S13-003` 1.0 được khách hàng duyệt**. `DES-API-S13-001` **0.4 giữ nguyên** (mọi bổ sung ở trên additive); không đổi scope/AC `CONF-S13-001` 1.0; không DDL runtime.
