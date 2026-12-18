# [DES-DB-S13-002] Thiết Kế CSDL Bổ Sung — Kho Lạnh / Shelf-Life / Cảnh Báo Hết Hạn (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S13-002 / Thiết kế CSDL bổ sung (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | **Draft / Proposed — Self-reviewed; CHƯA Approved; CODE BLOCKED** / **0.1** / 2026-12-16 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; reviewer độc lập & khách hàng **Pending** |
| Nguồn yêu cầu / gate | `FEAT-76` (Blocked) · `CONF-S13-003` **1.0** (BA viết song song, AC-003-01..03, **approval khách hàng Pending**) · [`00_READING_GUIDE.md` §9.2](../../00_READING_GUIDE.md) · `TASK-676` (DB/API additive) · `TASK-678` (quét định kỳ/outbox) |
| Đầu vào | [DES-DB-S13-001](./01_DES-DB-S13-001_inventory_schema.md) 0.1 (baseline — giữ nguyên) · [DES-API-S13-002](../api/02_DES-API-S13-002_inventory_cold_chain_shelf_life.md) 0.1 (Draft, DTO/key tương ứng) · [ANL-S13-001](../../02_analysis/01_ANL-S13-001_inventory_workflows.md) (cận hạn FEFO, form kho) · `TR-S13-001` 4.7 (`AC-16` Not Run) · source thật: `plugins/inventory/plugin.json:100-161` (entity/migration), `InventoryPostingService.java:360-367`, `ReportService.java:141-147,556-557` |
| Đọc trước / đọc tiếp | DES-DB-S13-001 0.1 / DES-API-S13-002 0.1 → (sau khi duyệt) TASK-676 → Developer → QA trong TR canonical |

> **CẤM CODE:** Đây là thiết kế **Draft/Proposed** cho yêu cầu nghiệp vụ mới. **CODE BLOCKED cho đến khi khách hàng phê duyệt `CONF-S13-003` 1.0** (người/time/nội dung/phiên bản cụ thể). Không DDL runtime, không apply migration, không viết entity/service/item code trước gate. `AC-16` giữ `Not Run` cho tới khi có bằng chứng quét định kỳ + notification thật trong TR canonical bản mới. Không tự ký approval/thay khách hàng.

---

## 1. Mục tiêu, phạm vi & nguyên tắc additive

Ba nhóm bổ sung, **đều additive** (không xóa/không đổi tên/không đổi kiểu cột cũ; `DES-DB-S13-001` 0.1 vẫn đúng):

| Nhóm | AC | Nội dung | Kiểu thay đổi |
| :--- | :--- | :--- | :--- |
| (a) Lớp lưu trữ kho | AC-003-01 | `warehouses.storage_class` + khoảng nhiệt `temp_min_c`/`temp_max_c`, cảnh báo khi nhận/nhập vượt ngưỡng | **Thêm cột** có default, không backfill dữ liệu tenant |
| (b) Shelf-life SKU/lô | AC-003-02 | `skus.shelf_life_days`, `skus.best_before_only`, `skus.near_expiry_days` (override); `lots.expiry_source`, `lots.best_before_date` | **Thêm cột**; `lots.mfg_date` **đã có** → derive HSD không cần cột mới cho mfg_date |
| (c) Quét định kỳ + outbox | AC-003-03 | Bảng `inventory_shelf_policy`, `inventory_expiry_scan_run`, `inventory_expiry_alert`; tái dùng `inventory_outbox` (đã có) phát event cận hạn | **Thêm bảng** + thêm event type, không đụng bảng ledger/balance |

Nguyên tắc: schema vật lý `tenant_<id8>_inventory` như §0 của DES-DB-S13-001; mọi bảng/cột tenant có `tenant_id`, RLS `tenant_isolation` theo `current_setting('app.tenant_id', true)`, fail-closed; role runtime không DDL/BYPASSRLS; mọi entity mới đăng ký **Entity Registry**; không FK sang Core; không SQL string trong data access; ghi qua primary, đọc qua replica có read-after-write/fail-closed khi lag.

---

## 2. Migration (thứ tự, checksum, backup, rollback)

| Thứ tự | File | Nội dung | Down file | Destructive | Backup yêu cầu |
| :--- | :--- | :--- | :--- | :---: | :---: |
| 8 | `V1.0.7__inventory_cold_chain_shelf_life.sql` | 5 cột mới trên `warehouses`/`skus`/`lots` + 3 bảng mới + policy/index/trigger | `V1.0.7__inventory_cold_chain_shelf_life.down.sql` | **no** | **yes** |

- Nối tiếp `V1.0.0..V1.0.6` (DES-DB-S13-001 §1). `plugin.json.migrations[]` bổ sung entry `version:"1.0.7"`, checksum `sha256:` do Core tính lúc registration, `destructive:false`, `requires_backup:true`, `description:"cold chain / shelf life / expiry scan"`. **Không** sửa checksum của 7 migration cũ.
- Chạy **bên trong schema tenant** do resolver `pu-inventory` chọn; dùng `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`, `CREATE TABLE IF NOT EXISTS` — idempotent theo tenant. **Không DDL runtime** (migration là file tĩnh, apply có tài liệu).
- **Backup trước upgrade:** `pg_dump --schema=tenant_<id8>_inventory` + `backup_manifest` (tenant, version trước `1.0.6`, checksum, thời điểm, checksum file dump) lưu control-plane. Migration chạy **một transaction**; lỗi → rollback transaction, giữ backup, không đưa plugin lên active.
- **Rollback:** chạy `.down.sql` (drop index/policy/trigger → drop 3 bảng → drop 5 cột theo thứ tự ngược). Down là destructive cho **dữ liệu cột/bảng mới** (vốn chưa có giá trị production trước approval) — phải khôi phục từ backup nếu đã có dữ liệu thật. **Không** đụng `stock_ledger_entries`/`inventory_audit_logs`/`inventory_outbox` cũ; nếu đã phát event cận hạn thì không xóa outbox — đánh dấu replay/inbox idempotent.
- Feature flag rollback do code (không schema): tắt job quét + ẩn field/UI bằng flag, giữ schema; không dựng REST proxy.

---

## 3. DDL bổ sung cụ thể

### 3.1. `warehouses` — lớp lưu trữ & khoảng nhiệt

```sql
-- V1.0.7 (ALTER TABLE warehouses — giữ nguyên mọi cột V1.0.0)
ALTER TABLE warehouses
  ADD COLUMN IF NOT EXISTS storage_class VARCHAR(16) NOT NULL DEFAULT 'AMBIENT',
  ADD COLUMN IF NOT EXISTS temp_min_c NUMERIC(5,2),
  ADD COLUMN IF NOT EXISTS temp_max_c NUMERIC(5,2),
  ADD CONSTRAINT IF NOT EXISTS chk_wh_storage_class
    CHECK (storage_class IN ('AMBIENT','CHILLED','FROZEN')),
  ADD CONSTRAINT IF NOT EXISTS chk_wh_temp_range
    CHECK ((temp_min_c IS NULL AND temp_max_c IS NULL)
           OR (temp_min_c IS NOT NULL AND temp_max_c IS NOT NULL AND temp_min_c <= temp_max_c));
CREATE INDEX IF NOT EXISTS idx_wh_storage ON warehouses (tenant_id, storage_class) WHERE is_active;
```

- `AMBIENT`/`CHILLED`/`FROZEN` = `InventoryStorageClass` (Java↔TS 1-1, i18n `enum.inventory.storage_class.*` — DES-API-S13-002 §5). Nhiệt độ **Celsius**, `NUMERIC(5,2)` (cấm float/double), null = không quản lý nhiệt. Ràng buộc `temp_min <= temp_max`; class `AMBIENT` có thể có range null.
- Cảnh báo khi nhận/nhập vượt ngưỡng: **không lưu cột cảnh báo trên warehouses** — tính tại service lúc receive/posting đối chiếu `measured_temp_c` (trường tùy chọn trên phiếu, DES-API-S13-002 §3) với range; vi phạm → lỗi `INV_TEMP_OUT_OF_RANGE` + ghi audit/outbox. Không DDL runtime.

### 3.2. `skus` — shelf-life, best-before, ngưỡng cận hạn

```sql
-- V1.0.7 (ALTER TABLE skus — giữ nguyên min_qty/max_qty/safety_stock/tracking_mode)
ALTER TABLE skus
  ADD COLUMN IF NOT EXISTS shelf_life_days INT,
  ADD COLUMN IF NOT EXISTS best_before_only BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS near_expiry_days INT,
  ADD CONSTRAINT IF NOT EXISTS chk_sku_shelf_life CHECK (shelf_life_days IS NULL OR shelf_life_days > 0),
  ADD CONSTRAINT IF NOT EXISTS chk_sku_near_expiry CHECK (near_expiry_days IS NULL OR near_expiry_days >= 0);
CREATE INDEX IF NOT EXISTS idx_sku_shelf ON skus (tenant_id) WHERE shelf_life_days IS NOT NULL OR near_expiry_days IS NOT NULL;
```

- `shelf_life_days` null = SKU không áp dụng shelf-life; khi có và `lots.mfg_date` có giá trị → hệ thống derive `expiry_date = mfg_date + shelf_life_days` (ghi `lots.expiry_source='DERIVED_SHELF_LIFE'`), **không ghi đè expiry do người dùng nhập** (`MANUAL` giữ nguyên).
- `best_before_only=true` → HSD là **best-before** (chất lượng, không chặn xuất); `false` → **expiry cứng** (chặn xuất khi quá hạn — giữ nguyên `INV_LOT_EXPIRED` DES-API §6). Không đổi `qc_status`.
- `near_expiry_days` = override của SKU. Độ ưu tiên: **SKU override → policy tenant (`inventory_shelf_policy.default_near_expiry_days`) → mặc định hợp đồng đã duyệt trong `CONF-S13-003`** (không tự hard-code 7 ngày như `ReportService` hiện nay — `ReportService.java:141-147,556-557` là việc của TASK-676/678).

### 3.3. `lots` — nguồn HSD & best-before

```sql
-- V1.0.7 (ALTER TABLE lots — mfg_date/expiry_date/qc_status đã có ở V1.0.0)
ALTER TABLE lots
  ADD COLUMN IF NOT EXISTS expiry_source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
  ADD COLUMN IF NOT EXISTS best_before_date DATE,
  ADD CONSTRAINT IF NOT EXISTS chk_lot_expiry_source CHECK (expiry_source IN ('MANUAL','DERIVED_SHELF_LIFE'));
CREATE INDEX IF NOT EXISTS idx_lot_expiry_scan
  ON lots (tenant_id, expiry_date) WHERE expiry_date IS NOT NULL AND is_active;
```

- `best_before_date` = ngàybest-before derive (`mfg_date + shelf_life_days`) khi `best_before_only=true`; `expiry_date` vẫn là expiry cứng dùng FEFO/chặn xuất. Với SKU best-before, xuất sau best-before vẫn cho phép nhưng gắn cờ `BEST_BEFORE` trong cảnh báo.

### 3.4. `inventory_shelf_policy` — cấu hình ngưỡng mặc định theo tenant

```sql
CREATE TABLE IF NOT EXISTS inventory_shelf_policy (
  id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  tenant_id                UUID NOT NULL,
  default_near_expiry_days INT  NOT NULL DEFAULT 30,
  scan_enabled             BOOLEAN NOT NULL DEFAULT TRUE,
  created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_policy_days CHECK (default_near_expiry_days >= 0),
  CONSTRAINT uq_policy_tenant UNIQUE (tenant_id)
);
ALTER TABLE inventory_shelf_policy ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON inventory_shelf_policy
  USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
```

- Mỗi tenant **tối đa 1** row policy (`uq_policy_tenant`); seed tenant do service tạo khi bật tính năng (không seed tĩnh). `scan_enabled=false` → job không quét tenant đó (feature flag cấp tenant). Platform/other-tenant **không** đọc được (RLS + credential plugin).

### 3.5. `inventory_expiry_scan_run` & `inventory_expiry_alert` — quét định kỳ & cảnh báo

```sql
CREATE TABLE IF NOT EXISTS inventory_expiry_scan_run (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  tenant_id       UUID NOT NULL,
  scheduled_at    TIMESTAMPTZ NOT NULL,
  started_at      TIMESTAMPTZ,
  finished_at     TIMESTAMPTZ,
  status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',   -- PENDING|RUNNING|COMPLETED|FAILED
  lots_scanned    INT NOT NULL DEFAULT 0,
  alerts_created  INT NOT NULL DEFAULT 0,
  idempotency_key VARCHAR(128) NOT NULL,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_scan_status CHECK (status IN ('PENDING','RUNNING','COMPLETED','FAILED')),
  CONSTRAINT uq_scan_run_key UNIQUE (tenant_id, idempotency_key)
);

CREATE TABLE IF NOT EXISTS inventory_expiry_alert (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  tenant_id         UUID NOT NULL,
  scan_run_id       UUID NOT NULL REFERENCES inventory_expiry_scan_run(id) ON DELETE RESTRICT,
  lot_id            UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  sku_id            UUID NOT NULL REFERENCES skus(id) ON DELETE RESTRICT,
  warehouse_id      UUID,
  expiry_date       DATE,
  best_before_date  DATE,
  days_to_expiry    INT,
  flag              VARCHAR(16) NOT NULL,   -- NEAR_EXPIRY|EXPIRED|BEST_BEFORE
  event_id          UUID NOT NULL,
  idempotency_key   VARCHAR(128) NOT NULL,
  notified_at       TIMESTAMPTZ,
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_alert_flag CHECK (flag IN ('NEAR_EXPIRY','EXPIRED','BEST_BEFORE')),
  CONSTRAINT uq_alert_run_lot UNIQUE (tenant_id, scan_run_id, lot_id),
  CONSTRAINT uq_alert_event UNIQUE (tenant_id, event_id)
);

ALTER TABLE inventory_expiry_scan_run ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON inventory_expiry_scan_run
  USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
ALTER TABLE inventory_expiry_alert ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON inventory_expiry_alert
  USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);

CREATE INDEX IF NOT EXISTS idx_scan_due
  ON inventory_expiry_scan_run (tenant_id, status, scheduled_at) WHERE status IN ('PENDING','RUNNING');
CREATE INDEX IF NOT EXISTS idx_alert_lookup
  ON inventory_expiry_alert (tenant_id, flag, expiry_date);
CREATE INDEX IF NOT EXISTS idx_alert_lot ON inventory_expiry_alert (tenant_id, lot_id);
```

- Một lần quét = 1 `scan_run` có `idempotency_key` duy nhất trong tenant → retry không tạo run trùng (`uq_scan_run_key`). Mỗi `(scan_run, lot)` tối đa 1 alert (`uq_alert_run_lot`); mỗi alert gắn 1 `event_id` duy nhất (`uq_alert_event`) → outbox/idempotency inbox chặn phátnotification trùng. `days_to_expiry = expiry_date - current_date` (âm = đã hết hạn). Quét **không** ghi ledger/không đổi `stock_balances`; chỉ đọc `lots` PASS/active theo tenant + ghi alert/outbox.
- Job quét: lấy `scan_enabled=true`, `status=PENDING`, `scheduled_at <= now()` theo tenant, `SKIP LOCKED` (tránh 2 worker cùng quét), đánh dấu `RUNNING`, xử lý **pageThrough** mọi lô (không fix cứng `size=100`), cập nhật `COMPLETED/FAILED` + số đếm. Lịch/độ trễ là cấu hình platform (`@ConfigProperty`), **không** tự bật dịch vụ nặng; outbox drain có partition Kafka >= consumer mục tiêu.
- Outbox: tái dùng `inventory_outbox` (DES-DB-S13-001 §5) — event type mới `inventory.lot.near_expiry`, `inventory.lot.expired`, `inventory.lot.best_before` (DES-API-S13-002 §8), payload typed gồm `event_id`, `idempotency_key`, `tenant_id`, `lot_id`, `sku_id`, `flag`, `days_to_expiry`. Plugin `in-app-notification` tiêu thụ qua **Kafka/outbox** — **ZERO REST** plugin→plugin.

---

## 4. RLS, tenant & bảo mật (đối soát AC-01)

| Hạng mục | Thiết kế |
| :--- | :--- |
| Phân loại entity | 5 cột mới thuộc bảng tenant có sẵn → tenant. 3 bảng mới (`inventory_shelf_policy`, `inventory_expiry_scan_run`, `inventory_expiry_alert`) → **tenant**, có `tenant_id` + RLS (§3.4/3.5). Không có entity toàn cục mới. |
| Tenant context | `app.tenant_id` set từ JWT đã xác thực (`TenantContext` SDK); thiếu → `NULL` → **0 dòng** (fail-closed). Repository Panache truyền thêm filter `tenant_id` tường minh (defense in depth, ngay cả khi RLS lọc). Job quét chạy **per-tenant transaction** set context từ tenant của policy — không quét cross-tenant, không dùng `SETOID`/BYPASSRLS. |
| Credential/audit | Plugin chỉ dùng credential ngắn hạn do Core cấp, role `TENANT_PLUGIN` không DDL/owner/SUPERUSER. Mọi ghi policy/scan/alert ghi `inventory_audit_logs` (tầng 2) với actor/tenant; quét định kỳ ghi actor=`SYSTEM_SCHEDULER` có `tenant_id` rõ ràng. Platform đọc tenant phải có scope riêng + audit (không dùng scope global để bỏ lọc tenant). |
| Cross-plugin | Không grant bảng gốc cho plugin khác. Nếu plugin khác cần đọc alert → Core tạo read contract view `api_inventory_expiry_alert_v` (`security_barrier=true`, lọc `session_user`, grant có audit) — **không REST**, không gRPC cho contract view này. |

---

## 5. Entity Registry — đăng ký bổ sung (AC-02)

| Entity (`entityName`) | Bảng | Repository (`@PersistenceUnit("pu-inventory")`) | publicFields |
| :--- | :--- | :--- | :--- |
| `InventoryShelfPolicy` | `inventory_shelf_policy` | `InventoryShelfPolicyRepository` | id, tenant_id, default_near_expiry_days, scan_enabled |
| `InventoryExpiryScanRun` | `inventory_expiry_scan_run` | `InventoryExpiryScanRunRepository` | id, tenant_id, status, scheduled_at, started_at, finished_at, idempotency_key |
| `InventoryExpiryAlert` | `inventory_expiry_alert` | `InventoryExpiryAlertRepository` | id, tenant_id, scan_run_id, lot_id, sku_id, flag, days_to_expiry, event_id |

- Cập nhật `publicFields` của entity có sẵn trong `plugin.json:100-122`: `Warehouse` += `storage_class,temp_min_c,temp_max_c`; `Sku` += `shelf_life_days,best_before_only,near_expiry_days`; `Lot` += `expiry_source,best_before_date`. `@RegisterEntity(pluginId="inventory", schemaPattern="^tenant_[0-9a-f]{8}_inventory$", repositorySignature=...)`; Core `EntityRegistryService` UPSERT theo `(plugin_id, entity_name)`. **Không** khai báo bảng/cột bằng chuỗi cho data access; entity là record/class định kiểu với `@Entity`/Panache.

---

## 6. Seed data & vận hành

| Seed | Giá trị | Mục đích |
| :--- | :--- | :--- |
| `inventory_shelf_policy` per tenant | 1 row `default_near_expiry_days=30`, `scan_enabled=TRUE` do service tạo khi bật tính năng — **không seed tĩnh tenant**, không secret/PII | ngưỡng mặc định thay hard-code 7 ngày |
| `storage_class` mặc định | `AMBIENT` cho warehouse cũ (ALTER default) — KHÔNG tự đoán CHILLED/FROZEN cho dữ liệu có sẵn | backward-compatible |
| `expiry_source` mặc định | `MANUAL` cho lot cũ | không gán lại HSD history |
| Event type | 3 type mới (§3.5) đăng ký trong outbox registry + i18n `enum.inventory.expiry_alert.*` | notification/outbox |

QA seed trong migration test riêng (có checksum trong TR): SKU có `shelf_life_days`, lô có `mfg_date` để đo derive, lô cận hạn/đã hết hạn/best-before để đo 3 flag, tenant khác để đo RLS/0 rò rỉ.

---

## 7. Migration widely documented — kiểm chứng & trạng thái

- **Truy vết:** AC-003-01 → §3.1 (warehouse storage/temp) + §6 (cảnh báo nhận/nhập vượt ngưỡng tính ở service); AC-003-02 → §3.2/§3.3 (shelf-life, best-before, override); AC-003-03 → §3.4/§3.5 + outbox (quét, cảnh báo) + `AC-16` (hiện Not Run) retest trong TR canonical bản mới.
- **Kiểm chứng bắt buộc (sau khi approval):** JUnit5+RestAssured trên **PostgreSQL/Redis thật** — (1) ALTER/CREATE chạy xong, `information_schema` thấy cột/bảng/constraint/index; (2) insert vi phạm `chk_wh_temp_range`/`chk_sku_shelf_life`/duplicate key bị từ chối; (3) derive HSD đúng `mfg_date + shelf_life_days`, `MANUAL` không bị ghi đè; (4) quét 2 tenant → mỗi tenant chỉ thấy alert của mình (RLS), 0 rò rỉ; (5) retry scan với cùng `idempotency_key` → không run/alert trùng; (6) `.down.sql` rollback sạch trên backup, không đụng ledger/outbox cũ; (7) outbox phát event typed, notification tiêu thụ idempotent. Không H2/mock DB.
- **Rủi ro/mở:** (a) `AC-16` chưa có fixture notification thật → QA phải seed có nguồn, không Pass khống; (b) lịch job/partition Kafka phải phép thử tải có evidence; (c) đọc alert từ plugin khác cần read contract view do Core tạo (không tự grant); (d) mọi giá trị ngưỡng/best-before phải theo `CONF-S13-003` đã duyệt — thay đổi AC phải BA/consumer phối hợp, Architect cập nhật design trước code.
- **Trạng thái:** **Draft / Proposed — Self-reviewed**. Reviewer độc lập & khách hàng **Pending**; **không** `DES Approved`. **CODE BLOCKED tới khi `CONF-S13-003` 1.0 được khách hàng duyệt**. `DES-DB-S13-001` 0.1 giữ nguyên (additive); không đổi scope/AC `CONF-S13-001` 1.0; không DDL runtime.
