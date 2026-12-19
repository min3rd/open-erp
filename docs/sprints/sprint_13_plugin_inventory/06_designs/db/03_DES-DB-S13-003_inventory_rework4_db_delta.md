# [DES-DB-S13-003] Delta CSDL Rework 4 — Xác Nhận Không Migration & Bảng/Cột/RLS Hiện Dùng (`inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S13-003 / Thiết kế CSDL delta (Bước 06) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-18 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-767](../../07_items/TASK-767_pm_des_gate_and_dev_handoff.md) 0.1 Pending |
| Quyết định liên quan | [SOL-S13-002](../../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-006](../../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 |
| Đầu vào | [CONF-S13-004](../../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [HANDOFF-S13-REWORK4-ARCH](../../07_items/00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 §4.4 · [DES-DB-S13-001](./01_DES-DB-S13-001_inventory_schema.md) 0.1 · [ADR-S22-003](../../../sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · migration hiện hành `src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql`, `V12.11.0__module_rls_and_grants.sql`, `V12.12.0__tenant_modules_backfill.sql` · [DES-API-S13-003](../api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, ADR-S13-007 0.2, DES-API-S13-003 0.3, DES-ARCH-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Kết luận

**Không tạo migration mới (`V12.13.0` không tồn tại).** Rework 4 không cần thay đổi schema, không thêm bảng/cột/index/constraint/trigger/view/grant, không thêm entity (Entity Registry giữ **25** entity của `inventory`, `@RegisterEntity(moduleKey="inventory")`, schema `public`). Flyway một nguồn giữ nguyên tới `V12.12.0__tenant_modules_backfill.sql`.

Lý do (đã kiểm chứng trên `V12.10.0` và code `entity/*.java`):
1. Mọi field/validate/audit/read-contract của Rework 4 nằm trong cột sẵn có (bảng §3).
2. `inventory_audit_logs` đã đủ cột cho audit tối thiểu (before/after/reason/actor/action/entity) + trigger bất biến, nên không cần cột `freeze_reason`/`frozen_at` trên `warehouse_bins`.
3. Policy kho vẫn ở Redis (ADR-S13-007 D1), không cần bảng config.
4. Tránh rủi ro migrate/backfill trên dữ liệu QA hiện có (không reset DB); rollback chỉ là revert artifact code.
5. `V12.11.0` đã ENABLE+FORCE RLS và grant `openerp_app` cho toàn bộ 25 bảng inventory; không có bảng mới nào cần policy/grant.

> Ghi chú đánh số: handoff §3 ghi `06_designs/db/03_DES-DB-S13-003_...` (thư mục `db/` đã có `01`, `02`); file này là `03_DES-DB-S13-003_inventory_rework4_db_delta.md`. `plugins/inventory/migrations/*.sql` là nguồn legacy Sprint 22, **không** phải runtime, không sửa.

---

## 2. Trạng thái schema & bảo vệ hiện hành (đã kiểm chứng)

| Hạng mục | Hiện trạng | Nguồn |
| :--- | :--- | :--- |
| Nguồn migration | `src/backend/src/main/resources/db/migration/` — mới nhất `V12.12.0__tenant_modules_backfill.sql`; không có DDL runtime trong module | danh sách file; `inventory` không gọi `executeUpdate` DDL |
| Schema inventory | `public`, 25 bảng gộp từ legacy `tenant_<id8>_inventory` trong `V12.10.0` | `V12.10.0` dòng 12–522 |
| RLS | `ALTER TABLE ... ENABLE/FORCE ROW LEVEL SECURITY` cho 25 bảng; policy tenant fail-closed theo `op_current_tenant()`; test `UnifiedSchemaRlsTest` | `V12.11.0` khối `module_tables` (dòng ~70-77) + policy; `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java` |
| Grant runtime | `GRANT SELECT, INSERT, UPDATE, DELETE` cho `openerp_app` trên 25 bảng inventory + `USAGE, SELECT` sequences | `V12.11.0` khối 3 (dòng ~300-315) |
| Bất biến audit | Trigger `trg_audit_no_update`/`trg_audit_no_delete` trên `inventory_audit_logs`; trigger tương tự `inventory_lineage` | `V12.10.0` dòng 517–529 |
| Entity Registry | 25 entity `@RegisterEntity(moduleKey="inventory", schema="public")`; `plugin.json` 25 entity + 2 screen là manifest lịch sử | `entity/*.java`; `InventoryContractTest.manifestDeclaresAll25EntitiesAndTwoScreens` |
| View `api_*_v` | `api_inventory_balance_v`, `api_inventory_stock_v` chỉ là tiện ích báo cáo; Rework 4 không dùng thêm, không sửa | `V12.11.0` dòng 407–436 |

**Không có DDL trong kế hoạch Dev backend (`TASK-768`).** Nếu Dev thấy cần DDL → dừng, báo PM/Architect, không tự thêm; xem §7.

---

## 3. Bảng/cột/index hiện có được Rework 4 sử dụng (không sửa cấu trúc)

### 3.1. Bảng & cột dùng cho tính năng mới

| Tính năng (AC) | Bảng | Cột dùng (đã tồn tại) | Ràng buộc/index hiện có | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| Audit tối thiểu (AC-05/13/14/16, ADR-006 D4) | `inventory_audit_logs` | `id`, `tenant_id`, `entity_type` VARCHAR(40), `entity_id` UUID NOT NULL, `action` VARCHAR(40), `before_data` JSONB, `after_data` JSONB, `reason` TEXT, `actor_id` UUID NOT NULL, `created_at` TIMESTAMPTZ | PK identity; `idx_audit_entity (tenant_id, entity_type, entity_id, created_at DESC)` (dòng 497); trigger no-update/no-delete (517–522) | `entity_type` mới dùng: `WAREHOUSE_ZONE` (14), `WAREHOUSE_RACK` (13), `WAREHOUSE_BIN` (12), `CONFIG` (6), `PERIOD_LOCK` (11), `VOUCHER` (7), `STOCKTAKE_SESSION` (17), `TRANSFER_DISCREPANCY` (19) — đều ≤ 40 ký tự. `entity_id` cho CONFIG = `tenantId`. `action` chỉ dùng giá trị `InventoryAuditEvent` sẵn có. |
| Freeze/default bin (AC-05) | `warehouse_bins`, `inventory_audit_logs` | bins: `id, tenant_id, warehouse_id, zone_id, rack_id, code, name, is_default, is_frozen, is_active, created_at`; audit: `reason`, `created_at` | PK; `idx_bin_wh (tenant_id, warehouse_id)`; chưa có unique code DB (kiểm bằng query) | Không thêm cột `freeze_reason`/`frozen_at`: enrich từ dòng audit mới nhất `entity_type='WAREHOUSE_BIN' AND entity_id=bin.id AND action='STATUS_CHANGE' AND reason IS NOT NULL` (order `created_at DESC, id DESC`). `is_default` chỉ 1 bin/kho do service bảo đảm (không có unique index — chấp nhận P0). |
| Chuỗi Zone/Rack/Bin (AC-05) | `warehouse_zones`, `warehouse_racks`, `warehouse_bins` | zones: `id, tenant_id, warehouse_id, code, name, sort_order, created_at`; racks: `id, tenant_id, warehouse_id, zone_id, code, name, sort_order, created_at`; bins: như trên | không unique DB cho code (kiểm bằng HQL count như hiện tại) | Validate `zone.warehouse_id`, `rack.warehouse_id`, `rack.zone_id` bằng repository; không đổi ràng buộc DB. |
| `branch_id` kho (AC-05) | `warehouses` | `id, tenant_id, branch_id, code, name, name_en, warehouse_type, bin_mode, is_active, allow_negative_stock, require_qc, form_version, custom_fields_data` | `chk_warehouse_type/bin_mode`; `uq_warehouse_code` | Không FK sang bảng organization (khác module); kiểm qua `OrganizationDirectoryPort` optional; enrich `branch_code/branch_name` in-process. |
| SKU barcode/định mức (AC-06) | `skus`, `sku_uoms` | skus: `sku_code, barcode, name, name_en, category_id, tracking_mode, base_uom_id, min_qty, max_qty, safety_stock, is_active`; sku_uoms: `uom_id, uom_code, conversion_factor, barcode, is_base` | `uq_sku_code (tenant_id, sku_code)`; `chk_sku_tracking`; `chk_sku_minmax (max_qty IS NULL OR max_qty >= min_qty)`; `uq_sku_uom`; `uq_sku_one_base` (partial unique `WHERE is_base`) | Không đổi cột. `uom_id` server sinh UUID; `sku_uoms.uom_id NOT NULL` đã đáp ứng. Validate min/max/safety trước khi persist để trả 400 thay vì lỗi DB constraint. |
| Lô/Serial (AC-06/08/09/10/11) | `lots`, `serials`, `inventory_voucher_lines` | lots: `lot_no, expiry_date, qc_status, unit_cost, cost_status, is_active`; serials: `sku_id, serial_no, lot_id, status, current_warehouse_id, current_bin_id, voucher_id`; lines: `lot_id, lot_no, expiry_date, serial_ids, bin_id, actual_qty, received_qty, qc_status, backorder_voucher_id` | `chk_lot_qc_status`, `chk_serial_status` (theo enum), FK `voucher_id` | Cập nhật serial trong `receive`/`qc`/`dispatch`/`receive transfer` bằng entity Hibernate trong cùng transaction; không đổi schema. |
| Nhập/QC/Backorder (AC-08/09) | `inventory_vouchers`, `inventory_voucher_lines`, `qc_inspections`, `lots` | vouchers: `status, posting_at, posted_by, posted_at, parent_voucher_id, reference_type/code/id`; lines: `expected_qty, actual_qty, qc_status, bin_id, lot_id`; qc: `pass_qty, fail_qty, inspected_qty, result, inspector_id, attachments` | `chk_voucher_type/status`; `chk_qc_sum (pass_qty+fail_qty=inspected_qty)`; `chk_qc_result`; `uq_voucher_no`; `uq_voucher_line`; `idx_voucher_tenant_status`, `idx_voucher_ref`, `idx_voucher_parent` | `PARTIAL_POSTED` có trong CHECK constraint nhưng không dùng (không cần sửa constraint). Backorder `-BO` dùng `parent_voucher_id` + `backorder_voucher_id` sẵn có. |
| Xuất/pick/post (AC-10) | `inventory_vouchers`, `inventory_voucher_lines`, `stock_balances`, `stock_ledger_entries`, `serials` | như cột hiện có | `chk_ledger_qty_nonzero (qty_delta <> 0)`; `uq_ledger_idem UNIQUE NULLS NOT DISTINCT (tenant_id, idempotency_key)`; `uq_balance UNIQUE NULLS NOT DISTINCT (tenant_id, warehouse_id, bin_id, sku_id, lot_id)`; `chk_balance_available`; `chk_balance_nonneg` | `idempotency_key` ledger vẫn server sinh theo line; không đổi. |
| Chuyển kho & lệch (AC-11) | `inventory_vouchers`, `inventory_voucher_lines`, `transfer_discrepancies`, `stock_balances`, `serials` | vouchers: `from_warehouse_id, to_warehouse_id, status, mode không có cột`; lines: `bin_id, received_qty, base_qty, lot_id, serial_ids`; discrepancies: `voucher_id, line_id, dispatched_qty, received_qty, damaged_qty, discrepancy_qty, reason_code, resolution_status, resolved_by, resolved_at`; balances: `in_transit_qty` | `chk_disc (discrepancy_qty = dispatched_qty - received_qty)`; `chk_disc_status IN ('OPEN','DISPOSED','COMPENSATED','CLEARED')`; FK `voucher_id`/`line_id` | `bin_id` trên lines đã có; `ReceiveTransferLine.bin_id` chỉ là request → lưu `line.bin_id` khi dispatch/receive. Không có cột `mode` (mode không lưu — chỉ validate `TWO_STEP`). `damaged_qty` không tham gia công thức check (chỉ lưu + hiển thị; validate `received+damaged <= dispatched` ở service). |
| Kiểm kê (AC-12) | `stocktake_sessions`, `stocktake_lines`, `stock_balances`, `inventory_vouchers` | sessions: `session_no, warehouse_id, scope_type, bin_ids, category_ids, status, blind_count, snapshot_at, freeze_bins, created_by`; lines: `session_id, sku_id, lot_id, bin_id, system_qty, counted_qty, variance_qty (generated), recount_count, status, counted_at` | `chk_st_scope IN ('FULL','CYCLE')`; `chk_st_status`; `chk_st_line_status`; `uq_st_no`; `uq_st_line_nn (tenant_id, session_id, COALESCE(sku_id,...), COALESCE(lot_id,...), COALESCE(bin_id,...))`; `idx_st_lines` | `bin_ids`/`category_ids` JSONB đã có → `start()` đọc filter; `variance_qty` generated chỉ đọc. `scope_type` phải validate `FULL\|CYCLE` trước persist để tránh lỗi CHECK. |
| Khóa/mở kỳ (AC-14) | `period_locks` | `id, tenant_id, period_month, closed_until, closed_by, closed_at, unlocked_at, unlock_reason, unlock_approver_id` | `uq_period UNIQUE (tenant_id, period_month)`; trùng tháng → 409 `INV_PERIOD_OVERLAP` (service kiểm trước, DB chặn cuối); không cột status (suy từ `unlocked_at`) | `unlock_reason`/`closed_at` đã có cột dù DTO chưa trả → chỉ sửa DTO/enricher. Không đổi schema. |
| Policy (AC-16) | Không bảng | Redis key `inventory:config:<tenantId>` + audit `inventory_audit_logs` | Không | Xem ADR-S13-007 D1; không tạo bảng config. |
| Export/báo cáo (AC-19) | `stock_ledger_entries`, `skus`, `stock_balances`, `lots` | `posting_at, qty_delta, warehouse_id, sku_id, lot_id, sku_code, name` | `idx_ledger_tenant_posting (tenant_id, posting_at DESC)`, `idx_ledger_card (tenant_id, sku_id, warehouse_id, lot_id, posting_at)`, `idx_ledger_voucher`; `uq_balance` | Không đổi schema; sửa query/pageThrough ở service. |
| Overview/landing (AC-01) | `inventory_vouchers`, `transfer_discrepancies`, `stocktake_sessions`, `warehouses`, `warehouse_bins`, `skus`, `lots`, `period_locks` | cột đếm/status/warehouse_id/updated | index hiện có: `idx_voucher_tenant_status`, `idx_voucher_ref`, `idx_bin_wh`, `idx_st_lines`; `warehouses`/`skus`/`lots` tenant | Count bằng HQL trên repository typed; không thêm index P0. |
| Audit đọc/lọc (AC-17/22) | `inventory_audit_logs` | `tenant_id, entity_type, entity_id, actor_id, created_at, action, reason` | `idx_audit_entity` | Lọc `actor_id`/`from`/`to` không có index chuyên dụng — chấp nhận SME; đề xuất P1 `(tenant_id, created_at DESC)`. |

### 3.2. Kiểm tra chi tiết ràng buộc/index sẵn có liên quan

- `stock_balances`: PK `id`; **đã có** `uq_balance UNIQUE NULLS NOT DISTINCT (tenant_id, warehouse_id, bin_id, sku_id, lot_id)`, `chk_balance_available CHECK (available_qty = on_hand_qty - reserved_qty)`, `chk_balance_nonneg (reserved_qty >= 0 AND in_transit_qty >= 0 AND incoming_qty >= 0)`. `InventoryPostingService.lockBalance` tìm theo tenant/warehouse/bin/sku/lot rồi `PESSIMISTIC_WRITE`.
- `stock_ledger_entries`: PK `id` (identity BIGINT); `chk_ledger_qty_nonzero CHECK (qty_delta <> 0)`; `uq_ledger_idem UNIQUE NULLS NOT DISTINCT (tenant_id, idempotency_key)`; index `idx_ledger_tenant_posting (tenant_id, posting_at DESC)`, `idx_ledger_card (tenant_id, sku_id, warehouse_id, lot_id, posting_at)`, `idx_ledger_voucher (tenant_id, voucher_id)` — đủ cho stock-card/XNT/export, không cần index mới.
- `stock_reservations`: `uq_res_idem UNIQUE NULLS NOT DISTINCT (tenant_id, idempotency_key)` (P1 reservation; không đổi trong Rework 4).
- `transfer_discrepancies`: `chk_disc` đúng công thức `dispatched_qty - received_qty`; `damaged_qty` không bị ràng buộc bởi CHECK → validate `received_qty + damaged_qty <= dispatched_qty` ở service.
- `stocktake_sessions.bin_ids`/`category_ids` kiểu JSONB (không phải mảng UUID chuẩn) → service serialize/parse bằng `ObjectMapper`, giữ như code hiện tại.
- `inventory_audit_logs.entity_id NOT NULL` → CONFIG dùng `tenantId`; các entity khác dùng id bản ghi.
- `period_locks`: `uq_period UNIQUE (tenant_id, period_month)`; không có cột `status` DB (suy từ `unlocked_at IS NULL`) — không đổi.

---

## 4. Tác động dữ liệu hiện có & tương thích ngược

- **Không backfill/không sửa dữ liệu:** mọi bản ghi QA hiện có giữ nguyên; không chạy `UPDATE`/`DELETE` hàng loạt.
- **Validation mới chỉ áp cho request mới:**
  - `bin_id` bắt buộc chỉ khi `warehouses.bin_mode != 'NONE'` và kho không có bin default; kho của dữ liệu cũ `NONE` vẫn chấp nhận `bin_id NULL` (balance cũ `bin_id NULL` khớp).
  - Area `bin_mode` hiện có nhiều kho tạo trước đây không có bin default (vì code cũ không tạo bin cho `SIMPLE/FULL_TREE`) → QA/Dev cần tạo bin + đặt default trước khi test nhập/xuất kho đó; ghi rõ trong seed/kịch bản test, không tự sửa DB production.
  - Kho có `zone_id/rack_id` lịch sử có thể trống/lạc — validation chỉ kiểm khi client gửi mới; đọc/khóa/tắt kho không hồi tố.
  - `categories` trên SKU cũ có thể null — không bắt buộc.
- **Dữ liệu mới ghi thêm:** audit rows (append-only), serial cập nhật trạng thái, voucher/line/balance/ledger theo luồng hiện có, `transfer_discrepancies` khi lệch, `period_locks` khi tạo kỳ — đều dùng cột sẵn có.
- **Kích thước/khóa:** `entity_type` ≤ 40 ký tự, `action` ≤ 40, `reason` TEXT không giới hạn ngắn; `payload` outbox không đổi.
- **Tenant/RLS:** mọi bảng đã có policy theo `op_current_tenant()`; không có bảng nào ngoài tenant; test RLS hiện có `UnifiedSchemaRlsTest` phải tiếp tục Pass; không đọc bảng module khác (branch/employee chỉ qua port in-process, không join SQL).

---

## 5. Backup, rollback & vận hành

| Giai đoạn | Hành động bắt buộc | Kết quả mong đợi |
| :--- | :--- | :--- |
| Trước khi deploy code Dev | `npm run sme:backup` (PostgreSQL `pg_dump -Fc` + sha256 + `pg_restore --list`) | File `backups/openerp-<ts>.dump` + sha256 kiểm tra được; ghi nhận ai chạy/kết quả |
| Trước khi deploy | Ghi nhận **không** chạy migration (Flyway hiện tới `V12.12.0`); không restart/xóa container trong QA; `npm run sme:doctor` nếu PM/QA cho phép | Schema checksum không đổi |
| Deploy | Chỉ thay artifact backend (`plugin-inventory`/backend fast-jar) + web dist `/modules/inventory/main.js`; không đổi `docker-compose`, không thêm service | 4 container hiện có chạy lại với code mới |
| Rollback code | Deploy lại artifact trước đó (revert commit Dev khi PM cho phép); không cần đổi DB | Dữ liệu audit/serial/voucher mới vẫn tương thích schema cũ vì không DDL |
| Rollback dữ liệu (chỉ khi hỏng nặng) | `npm run sme:restore` từ dump đã kiểm tra; lưu ý **Redis không có trong dump**: policy `inventory:config:<tenant>` có thể giữ giá trị mới hoặc về mặc định; lock Redis tự hết hạn TTL | Khôi phục DB; xử lý policy theo runbook |
| Sau deploy | Kiểm `/q/health/ready`, `GET /api/v1/inventory/workspace/overview` 200, `GET /audit` 200; smoke nhập-xuất 1 phiếu; kiểm `inventory_audit_logs` có dòng mới | Xác nhận không hồi quy; 0 lỗi 5xx |

- **Rủi ro backup đã biết:** policy nằm ở Redis ngoài `pg_dump` (ghi trong SOL/ADR-S13-007, guide vận hành). Không tự backup Redis trong Rework 4; P1.
- **Không chạy:** `DROP`/`TRUNCATE`/`ALTER`/`UPDATE` hàng loạt trên `openerp_qa_s13` hay `qa-s22-demo`; không tạo migration mới.

---

## 6. Đề xuất P1 (không làm trong Rework 4; `[Đề xuất tách item]`)

| Đề xuất | Mục đích | Ghi chú |
| :--- | :--- | :--- |
| `V12.13.0` (hoặc version kế tiếp) — bảng `inventory_configs` + RLS/grant + entity `@RegisterEntity` + backfill từ Redis | Chuyển policy kho vào PostgreSQL có backup | Cần PM/Architect duyệt P1; thêm entity → cập nhật `EXPECTED_ENTITY_COUNT`/`plugin.json` test |
| Migration riêng thêm index `inventory_audit_logs (tenant_id, created_at DESC, id DESC)` và `(tenant_id, actor_id, created_at DESC)` | Tăng tốc `GET /audit` khi dữ liệu lớn (hiện chỉ có `idx_audit_entity`) | `CREATE INDEX CONCURRENTLY`; đo trước khi làm |
| Bảng idempotency/dedupe client (nếu Chủ dự án yêu cầu retry mạng ngoài UI) | Đảm bảo idempotent theo request key | Cần TTL/dọn dữ liệu; hiện state machine + UI disable đủ P0 |
| Cột `warehouse_bins.freeze_reason/frozen_at/frozen_by` | Truy vấn lý do khóa trực tiếp không qua audit | Không cần P0 vì enrich từ audit đủ cho ≤ vài chục bin/trang |

## 7. Kiểm chứng thiết kế DB

| Kiểm tra | Cách thực hiện | Kỳ vọng |
| :--- | :--- | :--- |
| Không DDL | `git status`/`ls src/backend/src/main/resources/db/migration` sau Dev | Không có file migration mới; `git diff` không chạm migration cũ |
| RLS/grant giữ nguyên | Chạy `UnifiedSchemaRlsTest` + test mới tenant A/B truy cập audit/config/warehouse | Pass; tenant A không đọc/ghi được dữ liệu tenant B (0 dòng/403) |
| Audit append-only | Test SQL update/delete `inventory_audit_logs` bằng role app | Bị trigger chặn |
| Dữ liệu QA không reset | Snapshot count các bảng chính trước/sau deploy; kiểm `qa-s22-demo` vẫn 10 module ACTIVE, dữ liệu cũ đọc được | Số dòng tăng đúng theo thao tác test, không mất bản ghi |
| Enrich không cần cột mới | Tạo bin → freeze có reason → `GET /warehouses/{id}/bins` | `freeze_reason` = reason, `frozen_at` = thời điểm audit; `zone_code/rack_code` đúng |
| Backup/restore | Chạy `npm run sme:backup` trước deploy; kiểm file + sha256; không restore thử trên DB QA | Backup thành công; ghi nhận rủi ro Redis config trong runbook |

## 8. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập DES-DB delta Rework 4: xác nhận **không migration**; liệt kê bảng/cột/index/RLS/grants hiện dùng cho từng AC; tương thích dữ liệu QA; backup/rollback; đề xuất P1 | Draft — In Review (chờ `TASK-767`) |
| 0.2 | 2026-12-18 | `sdlc-architect` | Lượt 3 — đối soát AC: chỉ đồng bộ tham chiếu phiên bản input/metadata (`SOL-S13-002` 0.2, `ADR-S13-006/007` 0.2, `DES-API-S13-003` 0.3, `DES-ARCH-S13-002` 0.2); **không đổi** nội dung thiết kế DB, vẫn **không có migration mới** (bin khóa kiểm kê, gợi ý picking, audit start đều dùng bảng/cột hiện có tại §3.1) | Draft — In Review (chờ `TASK-767`) |
