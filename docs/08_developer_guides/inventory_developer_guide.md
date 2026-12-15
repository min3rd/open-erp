# Hướng Dẫn Phát Triển: Plugin Inventory (Sprint 13)

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEV-GUIDE-INV-001 / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — 0.1 — 2026-12-15 |
| Owner / reviewer | `sdlc-pm` / Self-reviewed, reviewer độc lập `Pending` |
| Đầu vào | `SOL-S13-001` 0.1 · `ADR-S13-001..003` 0.1 · `DES-ARCH/DB/API/UI-S13-001` 0.1 · `FEAT-75`, `TASK-652..661` |

---

## 1. Cấu trúc module

| Đường dẫn | Vai trò |
| :--- | :--- |
| `plugins/inventory/pom.xml`, `plugin.json` | Module Quarkus, manifest schema 2.2, 25 entity, 7 migration, 2 màn hình |
| `plugins/inventory/migrations/V1.0.0..V1.0.6*.sql` | DDL tenant schema, RLS, trigger bất biến/âm kho, seed, read-view |
| `plugins/inventory/src/main/java/.../entity` | 25 `@Entity` + `@RegisterEntity` |
| `plugins/inventory/src/main/java/.../repository` | 25 `PanacheRepositoryBase` gắn `@PersistenceUnit("pu-inventory")` |
| `plugins/inventory/src/main/java/.../service/InventoryPostingService` | Đường ghi duy nhất vào sổ cái; `FOR UPDATE`, 5 chỉ số, AVCO, lineage/outbox |
| `plugins/inventory/src/main/java/.../resource` | JAX-RS resource, `@RequirePermission`, tenant từ `guard.context().tenantId()` |
| `plugins/inventory/src/main/java/.../api` | 13 enum domain, `InventoryErrorCode`, `InventoryResponseKey` (kèm `Json`) |
| `plugins/inventory/web/src/app` | Plugin Angular Web: shell, data-view sticky, screens, drawer, state service |
| `plugins/inventory/src/main/resources/META-INF/resources` | Bundle UI + i18n do `npm run inventory:ui:build` tạo ra |

Đăng ký module trong `plugins/pom.xml`, project Angular trong `src/frontend/web/angular.json`, symlink `node_modules` trong `scripts/link-plugin-node-modules.mjs`, script build trong `package.json`.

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

1. `PluginRuntimeGatewayResource` chuyển tiếp `/api/v1/plugins/runtime/inventory/api/v1/inventory/...` vào plugin.
2. Resource kiểm tra `@RequirePermission`, lấy `tenantId` từ `TenantContext`; không đọc tenant từ tham số client.
3. `InventoryPermissionGuard` áp scope kho/chi nhánh; thiếu quyền trả `403 INV_WAREHOUSE_FORBIDDEN` hoặc `SOD_VIOLATION`.
4. Service biên dịch request DTO `record`, gọi `InventoryPostingService` nếu có biến động tồn.
5. `InventoryPostingService` khóa `FOR UPDATE` theo thứ tự cố định `(tenant, warehouse, sku, lot)`, cộng Redis lock/idempotency, ghi một dòng ledger append-only, cập nhật `stock_balances` trong cùng transaction, phát outbox và audit.
6. Resource bọc kết quả bằng `ApiResponse.success/successPaged/successList`; mọi key lấy từ `InventoryResponseKey`, mã lỗi từ `InventoryErrorCode`.

---

## 4. Quy ước bắt buộc

- Enum Java và TypeScript khớp 1-1 (13 enum, xem `DES-API-S13-001` §5). Enum domain hiện đặt tại `plugins/inventory/web/src/app/core/inventory.enum.ts`; nếu dùng lại trên Mobile phải chuyển lên `@shared/enums` (xem rủi ro §6).
- DTO là `record`, `@JsonProperty` dùng constant, cấm `Map<String,Object>` cho payload nghiệp vụ.
- Mọi response trả `code` `UPPER_SNAKE_CASE` theo 4 khuôn mẫu; message tiếng Anh kỹ thuật, tiếng Việt nằm ở i18n Frontend.
- Không gọi REST mang dữ liệu giữa plugin/core; dùng gRPC (`.proto` đã thiết kế), read-view do Core sở hữu hoặc Kafka/outbox; phải `pageThrough`, cấm cố định `size=100`.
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
