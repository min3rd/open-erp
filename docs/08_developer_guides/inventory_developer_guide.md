# Hướng Dẫn Phát Triển: Plugin Inventory (Sprint 13)

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEV-GUIDE-INV-001 / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — **0.3** — 2026-12-19 (bổ sung mục 7 Rework 4 — QA `TR-S13-001` 7.0 Pass, guide 2.0; giữ lịch sử 0.2 Modular Monolith SME theo ADR-S22-001 1.0) |
| Owner / reviewer | `sdlc-pm` / Self-reviewed, reviewer độc lập `Pending` |
| Đầu vào | `SOL-S13-001` 0.1 · `ADR-S13-001..003` 0.1 · `DES-ARCH/DB/API/UI-S13-001` 0.1 · `FEAT-75`, `TASK-652..661` · [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0 · [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) 1.0 |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `inventory` là module in-process trong backend duy nhất (`ModuleKey` = `inventory`), dùng schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.10.0 gộp 25 bảng inventory + trigger; V12.11.0 RLS/grant/view), PU `pu-inventory` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/inventory/**` (bỏ `/api/v1/plugins/runtime/inventory/...`), giao tiếp liên module in-process qua package `api/`/outbox (`module_outbox_events`). `plugin.json`, `migrations/`, `deploy/Dockerfile`, `META-INF/resources` trong `plugins/inventory` là lịch sử Sprint 13 — không dùng runtime và không ghi đè (111 file working tree Sprint 13 giữ nguyên). Chi tiết kiến trúc đích: [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [create_new_module_guide.md](create_new_module_guide.md). Code chuyển đổi Sprint 22 đang triển khai — chưa QA Pass.

---

## 1. Cấu trúc module

| Đường dẫn | Vai trò |
| :--- | :--- |
| `plugins/inventory/pom.xml`, `plugin.json` | Module Maven lib in-process; `plugin.json` schema 2.2 là manifest **lịch sử** (không đọc runtime trong monolith) |
| `plugins/inventory/migrations/V1.0.0..V1.0.6*.sql` | Lịch sử DDL tenant schema; nguồn gộp sang `src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql` + RLS/trigger ở V12.11.0 |
| `plugins/inventory/src/main/java/.../entity` | 25 `@Entity` + `@RegisterEntity(moduleKey="inventory", schema="public")` |
| `plugins/inventory/src/main/java/.../repository` | 25 `PanacheRepositoryBase` gắn `@PersistenceUnit("pu-inventory")` |
| `plugins/inventory/src/main/java/.../service/InventoryPostingService` | Đường ghi duy nhất vào sổ cái; `FOR UPDATE`, 5 chỉ số, AVCO, lineage/outbox (`ModuleEventPublisher`/`module_outbox_events`) |
| `plugins/inventory/src/main/java/.../resource` | JAX-RS resource `/api/v1/inventory/**`, `@RequirePermission`, tenant từ `TenantContext` (đã xác thực; RLS fail-closed) |
| `plugins/inventory/src/main/java/.../api` | 13 enum domain, `InventoryErrorCode`, `InventoryResponseKey` (kèm `Json`) + interface/port công bố cho module khác nếu cần |
| `plugins/inventory/web/src/app` | Module Angular Web: shell, data-view sticky, screens, drawer, state service; build ra `dist/modules/inventory` (`scripts/build-web-sme.mjs`) |
| `plugins/inventory/src/main/resources/META-INF/resources` | Bundle UI + i18n lịch sử Sprint 13 — **không bị xóa/ghi đè**, backend không serve trong monolith |

Đăng ký module trong `plugins/pom.xml` + phụ thuộc `classifier=lib` ở `src/backend/pom.xml` + `ModuleRegistry` (Core), project Angular trong `src/frontend/web/angular.json` (output `dist/modules/inventory`), mapping build trong `scripts/build-web-sme.mjs`.

---

## 2. Chạy build và test

```bash
mvn -f plugins/pom.xml -pl inventory -am -DskipTests package
mvn -f plugins/pom.xml -pl inventory test
node scripts/link-plugin-node-modules.mjs
npm run inventory:ui:build
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory
```

Môi trường test thật: PostgreSQL `localhost:5432/openerp_test_s13` (`openerp`/`openerp_dev_password`), Redis `localhost:6379` (`openerp_redis_password`). Tuyệt đối không dùng H2 hay repository giả cho luồng chính. Không viết `.spec.ts`.

---

## 3. Một request đi qua code thế nào

1. Request đi trực tiếp tới resource `/api/v1/inventory/...` (không qua PluginRuntimeGatewayResource — đã bỏ theo ADR-S22-001): `TenantGucFilter` mở JTA transaction + GUC/role, `ModuleAccessFilter` kiểm `tenant_modules.module_key='inventory'` ACTIVE (nếu tắt → `403 MODULE_DISABLED_FOR_TENANT`, params `module=inventory`) và nạp `TenantContext`, SDK `PermissionEnforcementFilter` kiểm `@RequirePermission`.
2. Resource kiểm tra `@RequirePermission`, lấy `tenantId` từ `TenantContext`; không đọc tenant từ tham số client.
3. `InventoryPermissionGuard` áp scope kho/chi nhánh; thiếu quyền trả `403 INV_WAREHOUSE_FORBIDDEN` hoặc `SOD_VIOLATION`.
4. Service biên dịch request DTO `record`, gọi `InventoryPostingService` nếu có biến động tồn.
5. `InventoryPostingService` khóa `FOR UPDATE` theo thứ tự cố định `(tenant, warehouse, sku, lot)`, cộng Redis lock/idempotency, ghi một dòng ledger append-only, cập nhật `stock_balances` trong cùng transaction (schema `public`, RLS fail-closed), phát outbox in-process (`ModuleEventPublisher`) và audit.
6. Resource bọc kết quả bằng `ApiResponse.success/successPaged/successList`; mọi key lấy từ `InventoryResponseKey`, mã lỗi từ `InventoryErrorCode`. Dữ liệu enrich từ org/catalog/employee/workflow/form lấy qua interface `api` in-process của module sản xuất (không REST/gRPC/Kafka nội bộ; module nguồn tắt → xử lý theo DES-API).

---

## 4. Quy ước bắt buộc

- Enum Java và TypeScript khớp 1-1 (13 enum, xem `DES-API-S13-001` §5). Enum domain hiện đặt tại `plugins/inventory/web/src/app/core/inventory.enum.ts`; nếu dùng lại trên Mobile phải chuyển lên `@shared/enums` (xem rủi ro §6).
- DTO là `record`, `@JsonProperty` dùng constant, cấm `Map<String,Object>` cho payload nghiệp vụ.
- Mọi response trả `code` `UPPER_SNAKE_CASE` theo 4 khuôn mẫu; message tiếng Anh kỹ thuật, tiếng Việt nằm ở i18n Frontend.
- Không gọi REST/gRPC/Kafka nội bộ giữa module/Core (đã bỏ theo ADR-S22-002); giao tiếp in-process qua interface `api/` của module sản xuất hoặc outbox `module_outbox_events`; đọc module khác qua API công bố (không import entity/repository/service nội bộ); phải `pageThrough`/phân trang chuẩn, cấm cố định `size=100`.
- Dữ liệu trong schema `public` + `tenant_id` + RLS fail-closed; PU `pu-inventory` chỉ chạy trong JTA transaction có GUC/role `openerp_app`; entity đăng ký `@RegisterEntity(moduleKey="inventory")`.
- UI: template `.html` riêng, `@shared/*`, stable ID `inventory-<screen>-<element>[-<key>]`, filter/sort/column/page đồng bộ URL, drawer thay Modal, touch `>= 40px`, Zero-Emoji, i18n `vi/en` đầy đủ.
- Không hardcode URL frontend trong backend; dùng `@ConfigProperty`.

---

## 5. Trạng thái triển khai và việc tiếp theo

| Phần | Trạng thái |
| :--- | :--- |
| Backend P0 (AC-01..15, AC-17 API, AC-20 backend, AC-21 SoD/audit) | Code xong; 11 test PASS trên PG/Redis thật |
| UI Web (10 route, data-view sticky, 7 màn hình, audit drawer) | Build PASS; một số thao tác vẫn To Do |
| Mobile Ionic `inventory-m-*` | To Do |
| AC-16, AC-17 workflow, AC-21 workflow/drawer, AC-22, AC-23 | P1 — chừa contract/hook, không code, không tính Done |
| Scheduler giải phóng giữ hàng quá hạn, Kafka drain outbox | Hook có sẵn, chưa wired |
| Scope `warehouse_ids` đầy đủ | `TenantContext` SDK mới có `branchIds()`; cần Core bổ sung projection |
| Dual-Mode browser | Blocked do Flyway checksum trên `openerp_dev`; xem `TR-S13-001` 1.1 §8 |

---

## 6. Rủi ro khi tiếp tục

1. UI build ghi đè `META-INF/resources/i18n`: kiểm tra parity 318/318 sau mỗi lần build.
2. `InventoryAuditTrail` từng thiếu import gây build fail (BUG-341 High, đã Resolved + retest Pass); giữ log trong TR.
3. Đồng bộ baseline: một edit sửa BUG-341 đi vào working tree ngoài handoff dev chính thức; PM đã đối chiếu và freeze tại ngưỡng cuối ngày 2026-12-15.
4. Contract path/field giữa UI và backend chưa được kiểm chứng trong host thật do browser Blocked; cần chạy Dual-Mode ngay sau khi sửa môi trường.

---

## 7. Cập nhật Rework 4 (2026-12-19 — QA `TR-S13-001` 7.0 Pass)

- **Phạm vi UI/UX Rework 4:** 4 vai nhân sự (V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành kho, V4 Nhân sự vận hành kho) + vai phủ định NEG; landing/task inbox theo permission (`InventoryPermissionService`, không hardcode role); màn mới `home`, `policy`, `audit`; 14 route canonical + alias; component mới trong `plugins/inventory/web/src/app/**`; i18n 6 file parity 996 key (`plugins/inventory/web/src/i18n/{vi,en}.json`, `src/main/resources/META-INF/resources/i18n/{vi,en}.json`, mirror `src/frontend/web/public/i18n-inventory/{vi,en}.json`; sync bằng `node scripts/sync-inventory-i18n.mjs`).
- **Quy ước code UI Rework 4:** component luôn tách `.html`; 0 inline template, 0 `.spec.ts`, 0 emoji, 0 raw key/UUID/ISO; stable ID theo `DES-UI-S13-002` §8 (`inventory-navbar-tab-<screenKey>`, `inventory-<idPrefix>-list-table`, `inventory-<domain>-drawer-panel`, `inventory-toast-*`); form dùng helper `focusFirstInventoryField`/`focusInventoryElement` (`app/core/inventory-confirm-escape.ts`) để focus trường lỗi đầu sau validate/API lỗi; `compositeRowKeys` (`inventory-data-view.component.ts`) bảo đảm row/cell/action `#id` duy nhất tuyệt đối kể cả khi nhiều dòng trùng nội dung (Aging nhiều kho cùng SKU/lô/bucket/số lượng), giữ canonical ID cho XNT/warehouse/stock/receipt; shell nghe `popstate` đồng bộ router trong scope plugin (không sửa Core/shared).
- **Backend Rework 4 (additive, không migration):** giữ `V12.12.0` (79 migration); bổ sung logic QC receipt chỉ `POSTED` khi hết dòng `PENDING` (dòng non-PENDING → `409 ERR_VOUCHER_INVALID_STATE` params `line_id`/`qc_status`), backorder cho cả nhánh QC, reversal theo ledger entry gốc cho phiếu xuất/nhập, chặn đảo âm `422 ERR_REVERSAL_WOULD_NEGATIVE`; 15 permission hiệu lực, `inventory:stock:write` legacy không enforce; không thêm REST/gRPC/Kafka nội bộ, không thêm bảng/cột.
- **Kiểm thử & bằng chứng:** `mvn -f plugins/pom.xml -pl inventory test` chạy trên PostgreSQL thật `openerp_test_s13_r4` + Redis thật index 1 (cấm H2/mock) → **39 tests / 0 fail / 0 error / 0 skip** (12 test class); `InventoryContractTest` 4/0; QA browser Dual-Mode Desktop `1440×1000` + Mobile `390×844` kiểm 29 flow/171 bước (170 Pass/1 Not Run), 20/20 AC P0 Pass, 0 Critical/High mở; ảnh/evidence `08_testing/evidence/rework4-2026-12-18/retest2/`; chi tiết `TR-S13-001` 7.0 §15 + [user guide 2.0](../06_user_guides/sprint_13_inventory_user_guide.md).
- **Tài liệu liên quan:** [DES-UI-S13-002](../sprints/sprint_13_plugin_inventory/06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [TRACE-S13-001](../sprints/sprint_13_plugin_inventory/06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 · [README Sprint 13](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10.14. Ghi chú Plugins 0.3: phần giới hạn Sprint 13 ở các mục trên chỉ là lịch sử; trạng thái hiện hành theo TR 7.0. Reviewer độc lập/khách hàng **Pending**.
