# [SOL-S13-001] Phương Án Tổng Thể — Plugin Quản Lý Kho, Xuất/Nhập & Tồn Kho (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S13-001 / Solution (Bước 05) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Draft — In Review (`Self-reviewed`; chờ PM review độc lập & Chủ dự án) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (không có reviewer độc lập; gate PM + khách hàng còn `Pending`) |
| Đầu vào | [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) **v1.0 APPROVED** (13/13 `Q1`–`Q13`, 23 `AC-01`..`AC-23`) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) v0.6 · [RAW-S13-001](../01_raw_notes/01_RAW-S13-001_inventory_requirements.md) v0.6 · [BENCH-S13-001](../03_benchmarks/01_BENCH-S13-001_inventory_warehouse_benchmarks.md) v0.3 · [00_READING_GUIDE](../00_READING_GUIDE.md) v1.0 |
| Đọc trước / đọc tiếp | CONF-S13-001 (nguồn scope, không xin lại) / [ADR-S13-001](./02_ADR-S13-001_tenant_and_plugin_boundary.md), [ADR-S13-002](./03_ADR-S13-002_ledger_and_concurrency.md), [ADR-S13-003](./04_ADR-S13-003_cross_plugin_and_printing.md), [DES-ARCH-S13-001](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md), [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) |

> [!NOTE]
> Tài liệu này là **đề xuất thiết kế**, không phải xác nhận sản phẩm. Mọi AC trong CONF-S13-001 đã được Chủ dự án duyệt; nghiên cứu này **không** đổi scope/AC, **không** tự đánh `Approved`, **không** tuyên bố đã code/đã test. Phần triển khai được phân `P0/P1/P2` ở mục 6 là kế hoạch sequencing nội bộ, không làm thay đổi cam kết `AC`.

---

## 1. Vấn đề & Mục tiêu Giải Pháp

`plugins/inventory` phải là một plugin nghiệp vụ **độc lập**, sở hữu toàn bộ Master Kho/SKU/Lot/Serial, Chứng từ Nhập/Xuất/Chuyển/Kiểm kê, Giữ hàng, Sổ cái và Báo cáo, đồng thời **không** đưa nghiệp vụ kho vào Core và **không** gọi REST chéo mang dữ liệu. Độ khó nằm ở bốn điểm:

1. **Đúng số tồn dưới tranh chấp**: `Available = On-Hand − Reserved` phải đúng 100% khi có nhiều request giữ/xuất cùng lúc (`AC-06`, `EC-01`).
2. **Bất biến & truy vết**: Sổ cái chỉ INSERT, chứng từ `POSTED` không sửa, sai chỉ đảo trái dấu; lưu vết 4 tầng phục vụ kiểm toán (`AC-12`, `AC-21`).
3. **Đa plugin nhưng không phụ thuộc ngược**: `organization`, `catalog`, `employee`, `form`, `workflow`, `in-app-notification`, `document-template` (S16) phải tích hợp qua `PluginDataServiceGrpc`/Kafka/read-contract view, ZERO REST dữ liệu (`AC-02`, `AC-17`, `AC-22`, `AC-23`).
4. **Giao diện ERP mật độ cao, route-driven, dual-mode**: bảng Sticky + Context Menu + Drawer xếp chồng + ID ổn định + 100% i18n + Mobile `>= 40px` (`AC-18`, `AC-19`).

Phạm vi thiết kế: **toàn bộ 23 AC** đều có contract trong Bước 06; mức triển khai trong Sprint 13 được phân rõ tại mục 6 và [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md).

---

## 2. Kiến Trúc Giải Pháp Tổng Thể

### 2.1. Nguyên tắc nền (bám pattern repo hiện có)

Tham chiếu trực tiếp các plugin đã chạy thật trong repo, không thiết kế lý thuyết:

| Thành phần | Pattern kế thừa | Nguồn tham chiếu |
| :--- | :--- | :--- |
| Manifest plugin | `plugin.json` `schema_version 2.2`, `database.access=DIRECT`, `schema=TENANT_PLUGIN`, `runtime_role=TENANT_PLUGIN`, `read_replica=CONTROLLED`, `platforms.desktop/mobile`, `permissions[]`, `entities[]`, `ui_manifest`, `migrations[]` | `plugins/catalog/plugin.json`, `plugins/document-template/plugin.json` |
| Persistence unit | `@PersistenceUnit("pu-inventory")` + `PanacheRepositoryBase<Entity, UUID>` | `plugins/catalog/.../repository/CatalogItemRepository.java` (`pu-catalog`) |
| Entity & Registry | `@Entity @Table @RegisterEntity(entityName, pluginId="inventory", table, schemaPattern="^tenant_[0-9a-f]{8}_inventory$", repositorySignature, fields)` | `plugins/catalog/.../entity/CatalogItem.java` |
| Tenant context | `TenantContext` request-scoped; Resource `guard.context().tenantId()`; `@RequirePermission("inventory:...")` | `plugins/catalog/.../resource/CatalogItemResource.java`, `plugins/sdk/.../runtime/TenantContext.java` |
| API envelope | `ApiResponse.success/successPaged/successList`; `PagedData{items,page,size,total_items,total_pages}`; `ListData{items}`; `ApiErrorResponse` 4 khuôn mẫu | `plugins/sdk/.../api/ApiResponse.java`, `PagedData.java`, `ApiErrorResponse.java` |
| Key & Error | `InventoryResponseKey` enum + `InventoryResponseKey.Json` constants cho `@JsonProperty`; `InventoryErrorCode` constant class | `plugins/sdk/.../api/ResponseKey.java`, `plugins/catalog/.../api/CatalogErrorCode.java` |
| Liên plugin | `cross_plugin_v1.proto`: `CrossPluginCommandService.Dispatch`, `WorkflowCommandService`, `DocumentVerifyService`, `PluginCrossPluginDataService`; Kafka `EventDeliveryEnvelope`; read-view `api_*_v` do Core sở hữu | `plugins/sdk/src/main/proto/cross_plugin_v1.proto`, `plugins/document-template/.../grpc/DocumentVerifyGrpcService.java` |
| Schema & RLS | `tenant_<8hex>_inventory`, role không DDL/BYPASSRLS, RLS theo `app.tenant_id`, `.down.sql` + checksum | `plugins/catalog/migrations/V1.0.0__initial_schema.sql`, `V1.1.1__...down.sql` |
| UI Web/Mobile | Web component mount qua Core shell (`op-inventory-app`), i18n `vi.json/en.json`, `@shared/*` Table/Drawer | `plugins/catalog/web`, `plugins/document-template/web` |

### 2.2. Hướng thiết kế đã chọn

- **Hai tầng tồn kho trong cùng 1 transaction PostgreSQL**: `stock_ledger_entries` (append-only, nguồn chân lý) + `stock_balances` (5 chỉ số, đọc O(1)). Avco được cập nhật trong cùng transaction với ledger. Mọi ghi sổ đi qua một `InventoryPostingService` duy nhất — không resource nào tự UPDATE balance.
- **Giữ hàng là luồng duy nhất cấp phát**: mọi xuất kho thông thường trước hết reserve; concurrency bằng `SELECT ... FOR UPDATE` theo thứ tự cố định `(tenant_id, warehouse_id, sku_id, lot_id)` + Redis lock theo `(tenant, warehouse, sku)` + `idempotency_key`. Fail-closed.
- **Chứng từ là aggregate**: `inventory_vouchers` + `inventory_voucher_lines`; state machine rõ ràng; `POSTED` → bất biến; đảo = voucher mới `REVERSAL` có `qty_delta` ngược dấu; `period_locks` chặn ở Backend.
- **Tích hợp hướng ngoài, không gọi ngược REST**: inventory **đọc** `organization/catalog/employee/form/workflow` qua `api_*_v` do Core sở hữu (security_barrier, lọc `session_user`) hoặc gRPC typed; inventory **phát** sự kiện ra outbox → Kafka (`in-app-notification`, `document-template`); inventory **nhận** lệnh giữ hàng/tạo phiếu từ plugin ngoài qua `CrossPluginCommandService.Dispatch` gRPC có mTLS. Không có `/api/v1/internal/entity-write` hay REST client plugin→plugin.
- **UI route-driven, anti-modal**: mọi filter/sort/page/tab/drawer/stepper trên URL; bảng `@shared/*` cố định header/footer; Context Menu đầy đủ; Drawer `Audit & Lineage` xếp chồng; Drawer `doc-output` **tái dùng component của `document-template` (S16)** qua slot `core.document.print-actions` (`op-doctpl-output-drawer`), không tự dựng engine in.

### 2.3. Method & nguyên tắc tính đúng (không dùng "..." thay contract)

| Quy tắc | Cách thiết kế cụ thể | AC |
| :--- | :--- | :--- |
| Base UoM | `sku_uoms.conversion_factor NUMERIC(18,6)`; mọi `qty_delta`/`on_hand` lưu base; request gửi `uom_id + qty` → service nhân hệ số, `BigDecimal` không `double` | AC-03, AC-04 |
| 5 chỉ số | `available_qty` được lưu vật lý kèm `CHECK (available_qty = on_hand_qty - reserved_qty)` và được cập nhật cùng transaction; `in_transit_qty` gắn kho đích; `incoming_qty` tăng khi lập phiếu nhập chưa ghi sổ | AC-04 |
| FEFO | `ORDER BY expiry_date ASC NULLS LAST, received_at ASC` lọc `expiry_date >= CURRENT_DATE`, `qc_status='PASS'`, `bin.is_frozen=false`, trừ `DISPOSAL_OUT` | AC-08 |
| Serial | `serials.status` phải `IN_STOCK` **tại đúng kho xuất**; unique `(tenant_id, sku_id, serial_no)`; `RETURN_IN` kiểm tra từng `ISSUED/OUT` và không đang `IN_STOCK` (EC-05) | AC-08 |
| Âm kho | `STRICT_BLOCK` mặc định; nếu tenant bật `allow_negative_stock`, chỉ áp dụng `NONE/LOT_EXPIRY`, `SERIAL` luôn chặn; `Maker-Checker` 2 mắt khi bật (`AC-21`) | AC-09 |
| Chuyển kho | Bước 1: `on_hand warehouse_from -= q`, `in_transit warehouse_to += q`, conservation `Δon_hand_from + Δin_transit_to = 0`; Bước 2: `in_transit -= received`, `on_hand_to += received`, phần lệch → `transfer_discrepancies` + `DISPOSAL_OUT/ADJUST` để `in_transit = 0` | AC-10 |
| Kiểm kê mù | API trả DTO không có field `system_qty`/`variance` khi `blind_count=true` và session còn `COUNTING` (no field at all, không phải null) | AC-11 |
| AVCO | `avco_after = (qty_before*cost_before + qty_in*cost_in) / (qty_before + qty_in)`; lịch sử trong `avco_cost_history`; tùy chọn `INVENTORY_VIEW_COST` lọc field ở DTO | AC-14 |
| Khóa kỳ | Mọi mutation có `posting_at <= period_locks.closed_until` → `ERR_PERIOD_CLOSED` 422 ở Backend, kể cả `REVERSE` | AC-13 |
| SoD | `maker == checker` → `403 SOD_VIOLATION`; dùng actor từ `TenantContext.userId()` (JWT), không tin body | AC-21 |

---

## 3. Trade-off & Quyết Định Chính

| # | Quyết định | Phương án thay bị loại | Lý do / nguồn | Hệ quả |
| :--- | :--- | :--- | :--- | :--- |
| D1 | Schema-per-tenant `tenant_<8hex>_inventory` + RLS, role `TENANT_PLUGIN` không DDL | Shared DB chỉ dùng RLS không schema | Khớp repo (`catalog`, `attendance`, `document-template`); cô lập vật lý + defense-in-depth | Migration chạy cho từng tenant; cần resolver `pu-inventory` (xem ADR-S13-001) |
| D2 | Ledger append-only + Balance snapshot, cập nhật cùng transaction | Chỉ lưu 1 số tồn có thể ghi đè | `L01`, `ERPNext SLE/Bin`, `AC-04`, `AC-12` | Cần trigger chặn UPDATE/DELETE và `PostingService` tập trung |
| D3 | PostgreSQL `FOR UPDATE` + Redis lock + idempotency, không optimistic-version | Chỉ `@Version` optimistic | `EC-01` yêu cầu cha đúng dữ liệu, optimistic retry dễ oversell khi hot row | Deadlock tránh bằng thứ tự khóa cố định; Redis fail-closed |
| D4 | Giữ hàng ở mức `(Warehouse, SKU)` mặc định, chỉ định Lô khi cần (`Q3`) | Khóa cứng Lô ngay | `Q3` đã chốt theo đề xuất BA | FEFO quyết định Lô lúc xuất; reservation_line có `lot_id` nullable |
| D5 | AVCO tức thời, giữ `lots.unit_cost` mở rộng FIFO sau (`Q5`) | AVCO + FIFO + đích danh cùng sprint | `Q5` chốt Method A | Không cam kết FIFO ở Sprint 13 (đưa P2) |
| D6 | `STRICT_BLOCK` mặc định, bật âm có cấu hình theo Kho, `SERIAL` luôn chặn (`Q4`) | Chặn cứng tuyệt đối | `Q4` chốt Method B | Cần cờ `warehouses.allow_negative_stock` + audit SoD |
| D7 | Chuyển khác kho 2 bước, cùng kho 1 bước (`Q7`) | 1 bước mọi nơi | `Q7` chốt | Cần `VIRTUAL_TRANSIT`, `in_transit_qty`, `transfer_discrepancies` |
| D8 | Ủy quyền in/email cho `document-template` (S16), KHÔNG tự viết PDF (`Q13`, `BR-W19`) | Tự build engine PDF/mail nội bộ | `Q13`, `AGENTS.md #24` | Phụ thuộc slot `core.document.print-actions` + contract `?drawer=doc-output` |
| D9 | Form động qua `plugins/form`, lõi `system_locked`, lưu `custom_fields_data`+`form_version` (`Q12`) | Form cứng trong code | `Q12`, `BR-W17/18` | Cần resolve 3 tầng và snapshot form cũ |
| D10 | `pageThrough` cho mọi nạp dữ liệu liên plugin, không fix `size=100` | `size=100` tĩnh | `AGENTS.md #25`, `BR-W14` | Helper `GrpcPageThroughHelper` dùng chung |
| D11 | P0 tách khỏi P1/P2 theo mức độ phụ thuộc plugin ngoài (mục 6) | Làm/Cam kết hết 23 AC trong 1 lượt | Trung thực năng lực; `core_sdlc` §4 DoD | Một số AC chỉ có thiết kế + backlog; cần PM quyết đích |
| D12 | Dùng `ApiResponse`/`PagedData`/`ListData`/`ApiErrorResponse` của SDK | Tự tạo envelope riêng | `api_standards.md` 4 khuôn mẫu; repo consistency | Không sáng tạo format phản hồi |

Các quyết định chi tiết được tách thành 3 ADR: tenant/boundary (ADR-S13-001), ledger/concurrency (ADR-S13-002), cross-plugin/printing (ADR-S13-003).

---

## 4. Dependency & Hợp Đồng Phụ Thuộc

| Plugin / Hệ thống | Chiều | Hợp đồng cụ thể | Trạng thái nguồn | Rủi ro nếu chưa sẵn |
| :--- | :--- | :--- | :--- | :--- |
| Core IAM / Platform | inventory ← | JWT `tenant_id`, `user_id`, `permissions`, `branch_ids`; `@RequirePermission`; Entity Registry `sys_entity_registry` | Có sẵn (nền tảng) | — |
| `organization` | inventory ← | Read-view `api_org_branch_v`, `api_org_department_v` (Core-owned, `security_barrier=true`); fields `id, tenant_id, code, name, parent_id` | Plugin có sẵn | Kho gắn `branch_id`; fail-closed khi view lag |
| `catalog` | inventory ← | Read-view `api_catalog_item_v`, `api_catalog_type_v` (UoM, nhóm hàng, lý do xuất/nhập); `pageThrough` | Plugin có sẵn | Không resolve được UoM/lý do → chặn lập chứng từ, không tự tạo bản sao |
| `employee` | inventory ← | gRPC `PluginCrossPluginDataService.GetEmployeeAssignment` / read-view `api_employee_profile_v` | Plugin có sẵn | `INTERNAL_ISSUE` thiếu `employee_id` hợp lệ → từ chối |
| `workflow` | inventory → | gRPC `WorkflowCommandService.CreateInstance/Act`, `WorkflowQueryService.GetInstance`; callback Kafka `WorkflowInstanceCompleted`; read-view `api_workflow_instance_v` | Sprint 08 | P1: phê duyệt DOA/SoD; P0 phát voucher tới `PENDING_APPROVAL` và chặn `maker==checker` tại inventory |
| `in-app-notification` | inventory → | Kafka/outbox event `inventory.low_stock`, `inventory.lot_near_expiry`, `inventory.transit_stale` qua `EventDeliveryEnvelope`, `idempotency_key` | Plugin có sẵn | P0 chỉ phát event; P1 kiểm chứng hiển thị thông báo đầu cuối |
| `form` | inventory ← | gRPC `PluginCrossPluginDataService.GetFormResponse` / read-view `api_form_response_v`; resolve `Branch/Warehouse → Tenant → System`; `form_version`, `custom_fields_data` | Sprint 08 | P1: form động; P0 lưu cột `custom_fields_data`/`form_version` và khóa core fields |
| `document-template` (S16) | inventory → | Slot `core.document.print-actions` / component `op-doctpl-output-drawer`; `?drawer=doc-output`; gRPC/kafka render; KHÔNG REST dữ liệu | Sprint 16 (ưu tiên trước) | P1: in/email; P0 chỉ dựng điểm nối UI (slot) + phát event `inventory.voucher.posted` |

> Tất cả luồng on failure: **fail-closed**, có error code `UPPER_SNAKE_CASE`, ghi `inventory_outbox`/audit; không âm thầm trả dữ liệu cũ từ replica (`ADR-S21-001/002` làm基线).

---

## 5. Rủi Ro & Giảm Thiểu

| ID | Rủi ro | Mức | Giảm thiểu | Cách kiểm chứng |
| :--- | :--- | :---: | :--- | :--- |
| R1 | Oversell khi `Available=1`, 10 request đồng thời | Critical | D3 + unique reservation + test concurrency thật | `AC-06` / `BE-IT-CONC-01`: đúng 1 success, 9 × `ERR_INSUFFICIENT_AVAILABLE_STOCK` |
| R2 | Sổ cái bị UPDATE/DELETE trái phép | Critical | DB trigger + revoke grant; mọi sửa = reversal | `AC-12`: thử UPDATE/DELETE bị từ chối; so sánh lineage |
| R3 | Rò rỉ chéo tenant/kho | Critical | RLS + `guard.context().tenantId()` + scope `warehouse_ids`; không tin client | `AC-01`: 2 tenantdataset chồng nhau, 0 cross-read |
| R4 | REVERSAL gây âm tồn lịch sử | High | Kiểm tra running balance từ `posting_at` tới hiện tại trước khi đảo | `AC-12`: đảo phiếu nhập đã xuất dùng → chặn |
| R5 | Backdate qua kỳ đã khóa | High | `period_locks` chặn Backend; adjustment ghi kỳ mở | `AC-13`: `ERR_PERIOD_CLOSED` |
| R6 | Doc-template/form/workflow chưa sẵn slot | High | P1 tách backlog; P0 vẫn chạy độc lập | TRACE P1 rows; PM quyết đích |
| R7 | Hardcode `size=100` làm sót danh mục | Medium | `GrpcPageThroughHelper`, test `>250` bản ghi | `AC-02` code review + IT |
| R8 | ID UI trùng/không ổn định chặn QA | High | Bảng stable IDs trong DES-UI; component shared nhận `inputId/buttonId/panelId` | `AC-18/19`: script选 `#id`, 0 random ID |
| R9 | Sai lệch làm tròn UoM | Medium | `BigDecimal`, base UoM, `conversion_factor` 6 chữ số | `AC-04`: EC-03 `1 Thùng=24 Lon`, xuất 1 Lon còn 23 |
| R10 | Replica lag trả tồn cũ | Medium | Đọc balance critical qua primary; replica read-after-write + fail-closed | `AC-06`, test lag injection |

---

## 6. Kế Hoạch Triển Khai & Phân Rõ P0/P1/P2

> **Quy ước quan trọng**: `P0/P1/P2` là **mức độ triển khai dự kiến trong Sprint 13**, không phải thay đổi `AC`/scope. Mọi AC vẫn nằm trong CONF-S13-001 v1.0. AC ở `P1/P2` **không được đánh Done/QA Pass** cho tới khi code thật và QA chạy; PM quyết đích backlog. Việc dời mức hoặc bỏ AC phải đi qua PM + xác nhận phần thay đổi (không tự duyệt).

### 6.1. P0 — Core inventory engine, code thật trong Sprint 13

Nhóm tự contained trong `plugins/inventory` (chỉ cần Core + read-view `catalog`/`organization` để chạy):

| AC | Nội dung P0 | Task dự kiến |
| :--- | :--- | :--- |
| AC-01 | Tenant/warehouse scope, RLS, guard | TASK-652, TASK-653 |
| AC-02 | manifest + Entity Registry + pageThrough | TASK-652, TASK-659 |
| AC-03 | Warehouse/Zone/Rack/Bin, SKU/Multi-UoM, 3 tracking modes | TASK-653 |
| AC-04 | Ledger + 5 indicators + Base UoM | TASK-654 |
| AC-05 | Nhập + QC + Backorder | TASK-656 |
| AC-06 | Giữ hàng + concurrency 10 request | TASK-655 |
| AC-07 | Auto release reservation | TASK-655 |
| AC-08 | FEFO/FIFO/Serial outbound | TASK-656 |
| AC-09 | STRICT_BLOCK / cấu hình âm | TASK-656 |
| AC-10 | Chuyển 1 bước & 2 bước In-Transit | TASK-657 |
| AC-11 | Kiểm kê + Blind Count + chênh lệch | TASK-657 |
| AC-12 | Bất biến + Reversal | TASK-654 |
| AC-13 | Period Lock | TASK-654 |
| AC-14 | AVCO + ẩn chi phí | TASK-654, TASK-658 |
| AC-15 | Thẻ kho + XNT + export | TASK-658 |
| AC-17 | API contract 4 templates + enum/ResponseKey (phần workflow callback → P1) | TASK-652 |
| AC-18 | Sticky Table + filter/sort/column + Context Menu | TASK-660 |
| AC-19 | Anti-modal + route-state + i18n + Zero-Emoji, 0 `.spec.ts` | TASK-660, TASK-661 |
| AC-20 | JUnit5/RestAssured trên PG+Redis thật; Dual-Mode QA | TASK-662, TASK-663 |

### 6.2. P1 — Đã thiết kế đầy đủ contract, tách backlog (có lý do/owner/đích)

| AC | Lý do tách | Owner | Đích | Điều kiện nối lại |
| :--- | :--- | :--- | :--- | :--- |
| AC-16 | Inventory chỉ phát event là xong nghĩa vụ; kiểm chứng hiển thị cần kịch bản đầu cuối `in-app-notification` | PM + QA | Sprint kế tiếp / backlog | Có fixture notification + kịch bản QA |
| AC-21 (phần Workflow DOA & Drawer Audit UI) | Cần callback `workflow` + slot drawer trên shell; chặn SoD cơ bản làm ở P0 | PM | Sprint kế tiếp | Workflow instance callback sẵn + PM confirm |
| AC-22 | Resolve form 3 tầng + `GRID/SIGNATURE` qua `plugins/form` là cross-cutting | PM | Sprint kế tiếp | `api_form_response_v` ổn định + form published |
| AC-23 | Toàn bộ in/email ủy thác S16; cần slot `op-doctpl-output-drawer` và contract render S16 | PM | Sprint kế tiếp (sau S16 GA) | Slot + checklist hợp đồng S16 sẵn |
| AC-17 (phần duyệt qua workflow) | Callback bất đồng bộ | PM | Sprint kế tiếp | Giống AC-21 |

### 6.3. P2 — Đây là điểm mở rộng đã thiết kế sẵn schema, không cam kết Sprint 13

| Hạng mục (ngoài 23 AC, là extension path của CONF) | Lý do | Owner | Đích |
| :--- | :--- | :--- | :--- |
| FIFO theo Lô (`Q5` giữ cột `lots.unit_cost` để mở rộng) | `Q5` chốt AVCO trước | PM | Backlog sau Sprint 13 |
| Mobile offline `Draft Local Session` + `Batch Submit` idempotent đầy đủ (EC-10) | P0 làm dạng gửi lô cơ bản; hardening sóng yếu tách riêng | PM | Backlog |
| Phân tích Tuổi tồn kho nâng cao (dashboard xu hướng) | CONF liệt kê `Aging` nhưng không có AC riêng đo lường； P0 xuất dữ liệu thô | PM | Backlog |

### 6.4. Trình tự triển khai đề xuất (milestone nội bộ, không đổi AC)

- `M0` (TASK-652): skeleton plugin, `pu-inventory`, `plugin.json`, RLS/registry, permissions, error/response key, 4 envelope.
- `M1` (TASK-653): master data Warehouse/Bin/SKU/UoM/Lot/Serial + API + UI bảng.
- `M2` (TASK-654): ledger + balance + AVCO + reversal + period lock + trigger bất biến.
- `M3` (TASK-655/656): reservation/concurrency + inbound/QC/backorder + outbound FEFO/FIFO/Serial + âm kho.
- `M4` (TASK-657/658): transfer 2 bước + stocktake + stock card/XNT/export + outbox events.
- `M5` (TASK-659/660/661): cross-plugin gRPC/pageThrough + Web UI chuẩn + Mobile tối giản.
- `M6` (TASK-662/663): integration test thật + Dual-Mode QA + handoff, cập nhật TR-S13-001 (version tăng, một file).

---

## 7. Tiêu Chí Hoàn Thành & Kiểm Chứng

- Mỗi AC có dòng truy vết tại [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md): thiết kế → task → kịch bản QA.
- Contract đủ code: DDL cụ thể, endpoint cụ thể, enum Java↔TS, bảng error code, bảng stable ID, i18n key — xem Bước 06.
- `Self-reviewed` ghi rõ; phần `Pending reviewer/khách hàng` không tự ghi `Approved`.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` phạm vi `05_solutions` + `06_designs`; lỗi ngoài write scope báo PM, không sửa.
- Không đụng `src/`, `plugins/`, `07_items/`, `08_testing/`, `09_review/`, `00_READING_GUIDE.md`, `docs/system/entity_registry/`.

## 8. Vấn Đề Mở / Bước Tiếp

1. PM cần xác nhận đích backlog cho AC-16, AC-21(phần workflow/drawer), AC-22, AC-23, AC-17(phần workflow) — đây là quyết định sequencing, **không** phải xin lại scope.
2. Cần xác nhận slot `core.document.print-actions` và manifest S16 đã GA trước khi nối AC-23 (hiện thiết kế theo contract đã đọc được trong repo).
3. Reviewer độc lập/khách hàng chưa có; tài liệu giữ `In Review / Self-reviewed`, gate `Pending`.
