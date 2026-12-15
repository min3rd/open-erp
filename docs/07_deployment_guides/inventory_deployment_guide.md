# Hướng Dẫn Triển Khai: Plugin Quản Lý Kho (`plugins/inventory`) — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / phạm vi | DEPLOY-INV-001 / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — chờ nghiệm thu môi trường / 0.1 / 2026-12-15 |
| Owner / reviewer | `sdlc-pm` / Reviewer độc lập `Pending` |
| Đầu vào | `DES-DB-S13-001` 0.1 (7 migration) · `DES-ARCH-S13-001` 0.1 · `TR-S13-001` 1.1 (browser Blocked) |

---

## 1. Yêu cầu trước khi triển khai

- PostgreSQL 16 với vai trò `TENANT_PLUGIN`; mỗi tenant có schema riêng `tenant_<8 hex>_inventory`.
- Redis làm cache/khóa phân tán: `redis://:openerp_redis_password@localhost:6379` (dev), không lưu credential trong source/plugin JAR.
- Core IAM/RBAC/Entity Registry sẵn sàng; plugin `inventory` được đăng ký trong Runtime Gateway để mount `/apps/inventory`.
- Dự phòng: `pg_dump` đầy đủ tenant trước khi chạy migration; chiến lược rollback `SNAPSHOT_RESTORE`.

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

## 4a. Môi trường QA riêng & runtime in-process (Sprint 13)

Để chạy QA Dual-Mode mà không đụng CSDL dùng chung `openerp_dev`:

```bash
# Tạo CSDL QA riêng và nạp role runtime (xem docker/postgres/init/)
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "CREATE DATABASE openerp_qa_s13;"
# docker-compose.s13-qa.override.yml chỉ đổi QUARKUS_DATASOURCE_JDBC_URL và mount migration inventory
node scripts/qa/inventory-register-qa.mjs            # đăng ký plugin thật qua API + verify
node plugins/inventory/deploy/build-inprocess-backend.mjs --run   # backend compose có inventory lib JAR
npm --prefix src/frontend/web run start             # web :4200
```

Script `build-inprocess-backend.mjs` chỉ làm việc trong `.tmp/`, **không** sửa source/pom/migration của repo. Mọi credential mặc định đều là credential dev đã có trong `docker-compose.yml`; khi deploy thật phải inject qua biến môi trường/secret manager.

## 4. Kiểm tra sau triển khai

```bash
# Test tích hợp trên PostgreSQL + Redis thật (không H2, không mock repo)
mvn -f plugins/pom.xml -pl inventory test
```

Kết quả đã kiểm chứng: 11 tests, 0 failures/errors, dùng DB `openerp_test_s13` và Redis thật. Tránh chạy `-am test` khi MinIO chưa bật: SDK có test `PluginDbBackupRestoreMinioIntegrationTest` sẽ fail do `Backup storage provider is unavailable` (lỗi ngoài phạm vi plugin inventory).

Kiểm tra runtime: `/q/health` của plugin, route `/apps/inventory` sau khi đăng nhập có `#inventory-root`, và API qua gateway `/api/v1/plugins/runtime/inventory/api/v1/inventory/stock-balances` trả đúng khuôn mẫu `{success, code, message, params, data}`.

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
