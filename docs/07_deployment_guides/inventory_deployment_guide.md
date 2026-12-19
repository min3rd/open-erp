# Hướng Dẫn Triển Khai: Plugin Quản Lý Kho (`plugins/inventory`) — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEPLOY-INV-001 / Sprint 13 (cập nhật monolith Sprint 22 — 2026-12-17) |
| Trạng thái / phiên bản / cập nhật | Final (monolith) — QA TR-S22-001 1.3 PASS; PM REV-S22-001 1.1 PASS / **0.4** / 2026-12-19 (bổ sung mục 7 Rework 4 — QA `TR-S13-001` 7.0 Pass; giữ lịch sử 0.3) |
| Owner / reviewer | `sdlc-pm` / Reviewer độc lập `Pending` |
| Đầu vào | `DES-DB-S13-001` 0.1 (7 migration) · `DES-ARCH-S13-001` 0.1 · `TR-S13-001` 1.1 (browser Blocked) · [ADR-S22-001…005](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) 1.0 |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `inventory` là module in-process `ModuleKey=inventory`, dữ liệu 25 bảng trong schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.10.0 + V12.11.0; giữ trigger bất biến/guard negative stock), PU `pu-inventory` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/inventory/**`, UI thuộc một web dist tại `/modules/inventory/main.js`, bật/tắt theo tenant qua `tenant_modules`. Không còn schema `tenant_<8hex>_inventory`, Plugin Manager/Runtime Gateway, `plugin.json` runtime, `META-INF/resources` được serve hay `POST /api/v1/setup/plugins/retry`; dữ liệu legacy chuyển bằng `npm run sme:migrate-legacy` (dry-run/apply/verify/rollback; backup bắt buộc; không drop schema cũ trong Sprint 22). Triển khai nền: [local_setup_guide.md](local_setup_guide.md) (`npm run sme:up`/`make up`, `sme:backup`/`sme:restore`/`sme:doctor`) + [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0. Code chuyển đổi Sprint 22 đã QA Pass/kiểm chứng thật tại `TR-S22-001` 1.3 (PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; nghiệm thu người dùng Pending).

---

## 1. Yêu cầu trước khi triển khai (cập nhật monolith)

- PostgreSQL 16 — một schema `public` + `tenant_id` + RLS fail-closed (role runtime `openerp_app` không owner/superuser/BYPASSRLS); không còn schema `tenant_<8 hex>_inventory` runtime. Dữ liệu legacy (nếu có) migrate bằng `npm run sme:migrate-legacy` (dry-run → apply/verify; backup bắt buộc; không drop schema cũ trong Sprint 22).
- Redis làm cache/khóa phân tán: `redis://:openerp_redis_password@localhost:6379` (dev), không lưu credential trong source; dùng session/cache/lock/pub-sub, không cần Kafka.
- Core IAM/RBAC/Entity Registry/ModuleRegistry sẵn sàng; module `inventory` in-process (`@RegisterEntity(moduleKey="inventory", schema="public")`), `tenant_modules` có row `inventory` cho tenant, route UI `/apps/inventory` (+ `/apps/inventory/m` mobile) do `ModuleRegistry` + manifest `/api/v1/modules/ui-manifest` cung cấp.
- Dự phòng: `npm run sme:backup` trước migration/nâng cấp; rollback ưu tiên restore backup + deploy artifact trước; chiến lược `SNAPSHOT_RESTORE`/`LegacySchemaMigrator --mode rollback`.**Không** bật plugin/container riêng hay `/api/v1/plugins/runtime/inventory`.

---

## 2. Build

```bash
# Từ thư mục gốc repo
mvn -f plugins/pom.xml -pl inventory -am -DskipTests package
node scripts/link-plugin-node-modules.mjs
npm run inventory:ui:build
```

Kết quả PM kiểm chứng ngày 2026-12-15: `BUILD SUCCESS` (pom SDK + persistence-spi + inventory). Bundle Angular ghi vào `plugins/inventory/src/main/resources/META-INF/resources`.

> Lưu ý đóng gói: bản Angular và backend cùng ghi `META-INF/resources/i18n/`. Sau khi build UI, phải đảm bảo dictionary có cả khóa UI lẫn khóa backend. Baseline hiện hành đã được PM hợp nhất thành `318/318` khóa cho cả `vi.json` và `en.json`; nếu build lại UI, phải kiểm tra lại parity trước khi đóng gói.

---

## 3. Migration

Thứ tự trong `plugins/inventory/migrations/`: `V1.0.0` … `V1.0.6`, mỗi file có bản `.down.sql` tương ứng, checksum khai báo trong `plugins/inventory/plugin.json`.

1. Dừng ghi mới vào kho của tenant cần nâng cấp.
2. `pg_dump` schema tenant đó.
3. Chạy migration theo thứ tự bằng cơ chế Flyway của nền tảng, dưới vai trò có quyền tạo schema/RLS.
4. Kiểm tra sau migration:
   - Mọi bảng có cột `tenant_id` và policy RLS bật, `FORCE ROW LEVEL SECURITY` theo thiết kế.
   - 25 entity có bản ghi trong `sys_entity_registry` với `plugin_id = 'inventory'`.
   - Trigger chặn `UPDATE/DELETE` trên `stock_ledger_entries` đã tồn tại.
   - Đối chiếu `SUM(qty_delta)` sổ cái với 5 chỉ số trong `stock_balances`.
5. Đăng ký/kích hoạt plugin qua Plugin Manager; mount route `/apps/inventory` (desktop) và các route `/m/*` (mobile khi sẵn sàng).

Migration không được xóa dữ liệu tenant; mọi thay đổi cấu trúc phải có bản `down` và đã sao lưu.

---

## 4a. Môi trường QA riêng & runtime monolith (Sprint 22)

> **Superseded theo ADR-S22-001/ADR-S22-002 (2026-12-17):** inventory là module in-process trong backend monolith duy nhất; không còn `build-inprocess-backend.mjs`/plugin registration. Chạy như sau:

```bash
# 1. Hạ tầng tối giản (PostgreSQL + Redis) — hoặc dùng 4 container đầy đủ: npm run sme:up
npm run infra
# 2. Build module lib + backend một artifact + web dist (hoặc dùng Dockerfile/root: docker compose build backend web)
mvn -o -f plugins/pom.xml install -DskipTests
mvn -o -f src/backend/pom.xml -DskipTests package
npm run web:build
# 3. Backend từ artifact (DB sạch; cấu hình env theo docs/07_deployment_guides/local_setup_guide.md)
java -jar src/backend/target/quarkus-app/quarkus-run.jar
# 4. Web dist serve cùng origin, proxy /api -> backend (xem deployments/docker/web/nginx.conf)
```

CSDL/local QA dùng DB riêng (`openerp_qa_*`) khi cần, không ghi đè `openerp_dev`. Mọi credential phải inject qua biến môi trường/secret manager khi deploy thật.

## 4. Kiểm tra sau triển khai

```bash
# Test tích hợp trên PostgreSQL + Redis thật (không H2, không mock repo)
mvn -f plugins/pom.xml -pl inventory test
```

Kết quả đã kiểm chứng: 11 tests, 0 failures/errors, dùng DB `openerp_test_s13` và Redis thật. Tránh chạy `-am test` khi MinIO chưa bật: SDK có test `PluginDbBackupRestoreMinioIntegrationTest` sẽ fail do `Backup storage provider is unavailable` (lỗi ngoài phạm vi plugin inventory).

Kiểm tra runtime (monolith): backend `/q/health/ready`, route `/apps/inventory` sau khi đăng nhập có `#inventory-root`, và API trực tiếp `/api/v1/inventory/stock-balances` trả đúng khuôn mẫu `{success, code, message, params, data}` (không còn `/api/v1/plugins/runtime/inventory/...`). Tắt module `inventory` qua `/settings/modules`/API `/api/v1/tenant/modules/inventory` → API inventory trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module=inventory`), dữ liệu giữ nguyên khi bật lại.

---

## 5. Sự cố đã biết và xử lý

| Sự cố | Nguyên nhân | Xử lý |
| :--- | :--- | :--- |
| `openerp-backend-dev` exit 1, `FlywayValidateException` | CSDL dùng chung `openerp_dev` có checksum migration 9.1.0 lệch và 10.x/11.x "applied but not resolved locally" | Dùng CSDL QA riêng hoặc sửa lịch sử Flyway theo runbook của nền tảng; **không** xóa bảng migration để ép chạy |
| Web lên `:4200` nhưng `/apps/inventory` redirect `/login`, API 502 | Backend không chạy nên plugin runtime không phục vụ bundle và API | Khắc phục lỗi backend trước, sau đó kiểm tra lại mount plugin |
| i18n rơi về raw key | File `META-INF/resources/i18n/*.json` bị build ghi đè mất khóa | Khôi phục dictionary hợp nhất (UI + backend), kiểm tra parity |
| Reservation quá hạn chưa tự nhả | Scheduler single-leader chưa wired (hook `releaseExpired` có sẵn) | Chạy tác vụ nền theo thiết kế sprint kế hoặc gọi hook theo lịch trình đã duyệt |

---

## 6. Rollback

- Dừng plugin tại Plugin Manager, giữ nguyên dữ liệu.
- Khôi phục snapshotPG của từng schema tenant từ bản `pg_dump` trước migration.
- Chạy các file `.down.sql` theo thứ tự ngược nếu phải tháo migration mà không dùng snapshot.
- Sau rollback, đối chiếu lại sổ cái và tồn kho; không bỏ qua bước này.

---

## 7. Cập nhật Rework 4 (2026-12-19 — QA `TR-S13-001` 7.0 Pass)

- **Hạ tầng không đổi:** vẫn 4 container mặc định SME (`postgres-primary`, `redis`, `backend`, `web`); **không migration mới** — Flyway giữ `V12.12.0` (79 migration); `inventory` là module in-process `ModuleKey=inventory`, schema `public` + `tenant_id` + RLS fail-closed, role runtime `openerp_app`; không cần Kafka/MongoDB/MinIO/Vault/registry/ClamAV.
- **UI Rework 4:** build lại web bằng `npm run inventory:ui:build` + `npm run web:build` (hoặc pipeline `scripts/build-web-sme.mjs`) để cập nhật `/modules/inventory/main.js`; kiểm tra md5 serve == dist; i18n 6 file parity 996 key (chạy `node scripts/sync-inventory-i18n.mjs` nếu sửa bản gốc web); route `/apps/inventory` / `/settings/apps/inventory/{home,warehouses,skus,stock,receipts,issues,transfers,stocktakes,stock-card,reports,period-locks,policy,audit,lots}`; module phải ACTIVE cho tenant (`tenant_modules`), khi tắt module web ẩn và API trả `403 MODULE_DISABLED_FOR_TENANT` (dữ liệu giữ nguyên khi bật lại).
- **Cấu hình chính sách kho Rework 4:** lưu trên Redis (không nằm trong `pg_dump`); `npm run sme:backup` chỉ backup DB — cần lưu/khôi phục Redis hoặc ghi lại chính sách mặc định khi khôi phục sang môi trường khác (rủi ro đã ghi nhận, không chặn triển khai SME).
- **Quyền & seed:** 15 permission hiệu lực (`inventory:warehouse:manage`, `sku:manage`, `stock:read`, `stocktake:manage`, `voucher:read`, `voucher:manage`, `voucher:post`, `voucher:approve`, `period:manage`, `reservation:manage`, `config:manage`, `audit:read`, `cost:view`, `export:run`, …); `inventory:stock:write` là legacy không hiệu lực; vai V1–V4 + NEG được QA tạo qua IAM REST (không SQL nghiêng quyền); production cấp quyền theo ma trận `CONF-S13-004` §1.4.
- **Kiểm chứng triển khai:** backend build/package và web build lại; container healthy; `/q/health/ready` 200; `/` 200; `/modules/inventory/main.js` + `/i18n-inventory/{vi,en}.json` 200; backend test 39/0/0/0 trên PostgreSQL/Redis thật; QA full-flow Dual-Mode `TR-S13-001` 7.0 (20/20 AC P0 Pass, 0 Critical/High mở); chi tiết [TR-S13-001](../sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md) §15, [user guide 2.0](../06_user_guides/sprint_13_inventory_user_guide.md), [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 (Owner-directed; khách hàng/reviewer độc lập Pending).
- **Ghi chú vận hành:** các mục 1–6 phía trên giữ lịch sử Sprint 22/monolith; thay thế thuật ngữ plugin/container riêng bằng module in-process; không dùng migration `.down.sql` của plugin cũ — rollback theo backup + Flyway chuẩn; P1 Rework 4 (reservation UI, notification, workflow mở rộng, XLSX/camera/Ionic/offline) `Not Run` khung theo `CONF-S13-004` §4.3.
