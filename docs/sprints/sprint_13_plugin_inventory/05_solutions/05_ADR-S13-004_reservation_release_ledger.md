# [ADR-S13-004] Dòng Ledger cho Giải phóng / Hủy / Giảm Reservation (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-004 / Architecture Decision Record (Bước 05) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | In Review — **PM đã chốt phương án triển khai 2026-12-15** (`Self-reviewed`; gate reviewer độc lập/khách hàng vẫn `Pending`) / 0.2 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM (`sdlc-pm`) chốt D4.1/D4.2 để triển khai BUG-342 (nguồn: gói `D-13-ARCH-FIX`, log fix `D-13-DEV-FIX`) |
| Đầu vào | work order `D-13-ARCH-FIX` (PM) · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-04`, `AC-07`, `AC-12`, `AC-15`, `AC-16`, `AC-21`) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 (`BR-W13`, luồng 3 "Giải phóng Giữ hàng") · [ADR-S13-002](./03_ADR-S13-002_ledger_and_concurrency.md) 0.1 (`D2.1`, `D2.3`) · [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md) 0.1 (§3 `chk_ledger_qty_nonzero`, §5, §9) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.1 (§8 Side Effect Matrix) |
| Đọc trước / đọc tiếp | ADR-S13-002 / [DES-API-S13-001 0.2 §8](../06_designs/api/01_DES-API-S13-001_inventory_api.md) (đã đồng bộ theo ADR này) |

---

## 1. Bối cảnh

Ba tài liệu thiết kế mâu thuẫn nhau về một điểm, dẫn đến lỗi chạy thật khi bổ sung test G5 (`AC-07`):

| Nguồn | Nội dung hiện tại | Mâu thuẫn |
| :--- | :--- | :--- |
| `DES-DB-S13-001` §3 | `stock_ledger_entries` có `CONSTRAINT chk_ledger_qty_nonzero CHECK (qty_delta <> 0)`; bảng append-only (trigger chặn `UPDATE/DELETE`) | Mọi dòng ledger phải là biến động số lượng thực |
| `DES-API-S13-001` §8 | Dòng `POST /reservations/{id}/release`: Ledger = `RESERVATION_RELEASE (0 qty)`, Balance = `reserved-`, `available+` | Ghi dòng ledger `qty_delta = 0` → vi phạm CHECK ở trên |
| `ADR-S13-002` `D2.3` | "Mỗi lần nhả ghi ledger type `RESERVATION_RELEASE` (không đổi on-hand)" | Lặp lại giả định ghi ledger 0-qty |

Thực tế: `InventoryPostingService.adjustReserved()` persist một `StockLedgerEntry` với `qtyDelta = BigDecimal.ZERO` → `ConstraintViolationException` → HTTP 500; test G5 đỏ. Cùng lúc, đường tạo reservation dùng `adjustReservedOnly()` (không ghi ledger), nên chính implementation cũng đang nhất quán với "reservation là nghiệp vụ reserved-only" ở chiều tăng, nhưng không nhất quán ở chiều giảm.

**Đây là mâu thuẫn nội bộ giữa DB invariant và API side-effect matrix, KHÔNG phải thay đổi cam kết `AC-07`**: "Hủy hoặc giảm số lượng lệnh giữ hàng tự động trả lại `Available` tương ứng; lệnh giữ tạm quá hạn tự động giải phóng". `BR-W13` cũng chỉ yêu cầu "tự động nhả `Reserved Qty`" khi chưa xuất. `CONF-S13-001` 1.0 không cam kết dòng ledger cho thao tác này. ADR này chỉ chọn cách biểu diễn sự kiện trong thiết kế; không đổi scope/AC, không sửa schema tenant đã migration.

## 2. Quyết Định

### D4.1 — KHÔNG ghi dòng ledger cho release / cancel / adjust

`POST /reservations/{id}/release`, `POST /reservations/{id}/cancel`, và mọi giảm số lượng giữ hàng (kể cả job nền quét `hold_expires_at`) **không INSERT vào `stock_ledger_entries`**. `stock_ledger_entries` chỉ ghi nhận biến động tồn vật lý thực (`qty_delta <> 0`): nhập, xuất, chuyển, kiểm kê, đảo. Giữ hàng và nhả giữ hàng là thay đổi trạng thái **phân bổ** của hàng đã có trong `on_hand`, không phải nhập/xuất.

`chk_ledger_qty_nonzero` và các trigger bất biến của `stock_ledger_entries` **giữ nguyên, không ALTER, không DROP** (xem §7).

### D4.2 — Side effect thay thế (một transaction, cùng khóa, cùng idempotency)

Mỗi lần nhả/giảm trong cùng transaction PostgreSQL của `InventoryPostingService`:

| Thành phần | Hành vi |
| :--- | :--- |
| `stock_reservations` | `qty_released += released_qty` (hoặc `qty_consumed` khi xuất), `status` → `PARTIAL`/`RELEASED` theo số dư; giữ `reference_type/code/id` 2 chiều theo `BR-W13` |
| `stock_balances` | `reserved_qty -= released_qty`; `available_qty = on_hand_qty - reserved_qty`; `on_hand_qty` **không đổi**. Lock `SELECT ... FOR UPDATE` theo thứ tự `(tenant_id, warehouse_id, sku_id, lot_id)` như `D2.2` |
| `inventory_audit_logs` | 1 dòng `entity_type = RESERVATION`, `action = RELEASE`, `before_data`/`after_data` chứa `reserved_qty`, `available_qty`, `qty_released`, `status`; `actor_id` từ JWT |
| `inventory_outbox` | 1 event `inventory.reservation.released` (payload code/UUID/số lượng, không text địa phương), `idempotency_key` unique `(tenant_id, idempotency_key)` |
| `inventory_lineage` | **Không tạo** cho release/cancel/expiry thuần túy (không có voucher/ledger đích). Khi hàng đã xuất thì dòng ledger `ISSUE` của phiếu xuất đã mang lineage `reservation→voucher→ledger` (DES-API §8) — không cần dòng `RESERVATION_RELEASE` |
| `avco_cost_history` | **Không tạo**; `avco_cost`, `stock_value`, `unit_cost`, `value_delta` không đổi vì số lượng và giá trị tồn không đổi |

Path tương đương với `adjustReservedOnly()` đã có trong code (chiều tăng), cộng thêm audit log + outbox. Endpoint release **không phải "ghi sổ"** theo nghĩa DES-API §1, nên không đi qua nhánh `post(...)` tạo ledger; nó vẫn đi qua `InventoryPostingService` để dùng chung lock/transaction/idempotency/tenant guard.

### D4.3 — Tiêu thụ tại phiếu xuất là trường hợp khác, không gộp vào D4.1

Khi reservation được tiêu thụ bởi phiếu xuất chuyển `POSTED` (`ADR-S13-002` `D2.3(c)`), ghi **1 dòng ledger `ISSUE` duy nhất** với `qty_delta = -base_qty`, AVCO cập nhật, `on_hand-` và `reserved-` cùng lúc, `available` giữ nguyên. Đây là biến động tồn thực nên hợp lệ với `chk_ledger_qty_nonzero`. Không ghi thêm dòng `RESERVATION_RELEASE` 0-qty ở đây.

### D4.4 — Giữ ổn định contract enum

`InventoryMovementType.RESERVATION_RELEASE` (DES-API §5, Java ↔ TypeScript 1-1) **được giữ lại nhưng không được persist** vào `stock_ledger_entries.movement_type`, vì không có dòng ledger nào được tạo. Không xóa/rename enum value trong ADR này: việc gỡ bỏ phải phối hợp consumer/PM và đổi contract §5 riêng. Audit dùng `InventoryAuditEvent.RELEASE` (§5); outbox dùng `inventory.reservation.released` (DES-DB §5).

## 3. Lý Do (nguồn)

- **Tính đúng ngữ nghĩa sổ cái**: `qty_delta`/`qty_after` của `stock_ledger_entries` (DES-DB §3) là biến động tồn theo base UoM; `AC-04` yêu cầu 5 chỉ số khớp 100% với tổng biến động trên ledger. Dòng `qty_delta = 0` không biểu diễn được thay đổi `reserved`/`available`, làm `SUM(qty_delta)` không còn phản ánh đúng `on_hand` và làm nhiễu `qty_after` running balance.
- **Bất biến ledger & đảo chứng từ**: `ADR-S13-002` `D2.1`, `DES-DB` §5/§9, `AC-12`. Dòng 0-qty không thể đảo có ý nghĩa (đảo của 0 vẫn là 0 → lại bị CHECK chặn) và làm nhiễu chuỗi `lineage_hash`; chấp nhận nó sẽ nới lỏng bất biến mà `AC-12`/`AC-15` đang dùng.
- **Cam kết nghiệp vụ**: `AC-07`, `BR-W13`, `ANL` luồng 3 chỉ yêu cầu trả `Available`/nhả `Reserved`; DES-DB §3 đã dựng `stock_balances` với `chk_balance_available = on_hand_qty - reserved_qty` và `qty_released/qty_consumed` trên `stock_reservations` để lưu vết trạng thái — đủ để thỏa mãn mà không cần ledger.
- **Tiền lệ trong chính DES-API §8**: `POST /reservations` (tăng giữ hàng) đã có Ledger = `—`; dòng release cũng đã có Lineage = `—`. Đưa Ledger về `—` là nhất quán với hai chiều, không tạo cơ chế mới.
- **Không đụng schema đã migration**: `AGENTS.md` #4/#24, `DES-DB` §9 (rollback `SNAPSHOT_RESTORE`, không DDL runtime, không xóa dữ liệu ledger). Xem §7.

## 4. Hệ Quả Theo Từng Tầng

| Tầng | Hệ quả của quyết định | Contract/kiểm chứng liên quan |
| :--- | :--- | :--- |
| Immutable Stock Ledger (tầng 4) | Không có dòng `RESERVATION_RELEASE`; `chk_ledger_qty_nonzero` giữ nguyên; `SUM(qty_delta)` vẫn bằng biến động `on_hand` | `AC-04`, `AC-12`, `AC-15`; DES-DB §3/§5 |
| Balance 5 chỉ số | `reserved-`, `available+`, `on_hand` giữ nguyên; `available = on_hand - reserved` luôn đúng sau commit | `AC-04`, `AC-07`; `chk_balance_available` |
| Audit 4 tầng | Tầng 1 (Approval History): chỉ khi luồng approval yêu cầu; tầng 2 (Before/After Diff): `inventory_audit_logs` RELEASE có before/after; tầng 3 (Lineage): `—` với release thuần, có sẵn `reservation→voucher→ledger` khi xuất; tầng 4: cố tình không có dòng. Audit vẫn đủ 4 tầng trên toàn lifecycle, không mất tầng nào | `AC-21`, `Q11`; DES-DB §5 |
| Outbox / cross-plugin | `inventory.reservation.released` vẫn phát 1 lần/release (dedup bằng idempotency); consumer (`in-app-notification`, voucher nguồn qua Kafka) nhận sự kiện từ event, không phải từ ledger | `AC-16`, `BR-W13`, `BR-W14`; DES-DB §5 event_type list |
| AVCO / bảo mật chi phí | Không ghi `avco_cost_history`, không đổi `avco_cost`/`stock_value`; DTO vẫn bỏ field cost nếu thiếu `inventory:cost:view` | `AC-14`, `ADR-S13-002` `D2.4` |
| Thẻ kho / XNT | Không xuất hiện dòng "biến động 0"; đối chiếu trước → biến động → sau không bị nhiễu | `AC-15` |
| Concurrency / idempotency | Cùng lock và idempotency key như trước; retry duplicate trả kết quả cũ, không nhả `reserved` hai lần | `AC-06`, `EC-10`, `ADR-S13-002` `D2.2` |

## 5. Truy Vết AC → Thiết Kế → Item → Cách QA Kiểm

| AC | Thiết kế sau quyết định | Item dự kiến | Cách QA kiểm chứng (PostgreSQL & Redis thật, TR-S13-001) |
| :--- | :--- | :--- | :--- |
| `AC-07` | D4.1, D4.2: release/cancel/expiry trả `Available`, không INSERT ledger | TASK-655 (PM rà soát acceptance dòng 17) | G5: seed `on_hand=10, reserved=4, available=6`; release `qty=2` → 200 `INV_RESERVATION_RELEASED`, `reserved=2, available=8`, `qty_released=2`; cancel phần dư → `reserved=0, available=10`; set `hold_expires_at` quá hạn rồi chạy job → cùng assertion; số dòng ledger không đổi |
| `AC-04` | D4.2: `available = on_hand - reserved`, `on_hand` giữ nguyên | TASK-654 | Sau mỗi bước trên: `available = on_hand - reserved`; `SUM(qty_delta)` trên ledger không đổi sau release/cancel |
| `AC-12` | D4.1: `chk_ledger_qty_nonzero` + trigger bất biến giữ nguyên | TASK-654 | `SELECT count(*) FROM stock_ledger_entries WHERE tenant_id=:t AND qty_delta=0` = 0 trước và sau; `pg_constraint` còn `chk_ledger_qty_nonzero`; thử UPDATE/DELETE ledger vẫn bị chặn |
| `AC-15` | D4.4: thẻ kho không có dòng 0-qty | TASK-656/658 | G8: stock-card/XNT sau release chỉ có dòng nhập/xuất thực; không có `RESERVATION_RELEASE` |
| `AC-21` | D4.2: `inventory_audit_logs` RELEASE before/after; lineage đúng ngữ cảnh | TASK-658 | Có đúng 1 audit log `entity_type=RESERVATION, action=RELEASE` kèm diff; release thuần không tạo `inventory_lineage`; khi xuất POSTED có lineage `reservation→voucher→ledger` |
| `AC-16` | D4.2: outbox event vẫn phát | TASK-658 | Có 1 dòng `inventory_outbox` `event_type=inventory.reservation.released`, `idempotency_key` đúng; chạy retry duplicate → không cộng đúp event |
| `AC-14` | D4.2: AVCO không đổi | TASK-654 | `avco_cost_history` count không đổi sau release/cancel; response bỏ `unit_cost`/`stock_value` khi thiếu `inventory:cost:view` |

## 6. Điều Kiện Lỗi / Rỗng / Quyền

- Release vượt phần đang giữ → `422 ERR_INSUFFICIENT_AVAILABLE_STOCK`; reservation `CONSUMED` → `409 INV_RESERVATION_ALREADY_CONSUMED`; không tìm thấy → `404 INV_RESERVATION_NOT_FOUND`; thiếu quyền → `403 INV_FORBIDDEN`. Không phát sinh ledger dù ở nhánh lỗi.
- Balance chưa tồn tại → tạo row `on_hand=0, reserved=0, available=0` trong cùng transaction; `reserved` không bao giờ âm (`chk_balance_nonneg`).
- Retry/idempotency duplicate → trả kết quả cũ (`inventory_inbox`), không cộng đúp `qty_released` hoặc outbox event.
- Outbox publish lỗi → row `FAILED/DEAD` retry theo thiết kế cũ, **không** rollback ghi `reserved` và **không** được thay bằng ghi ledger (event là nguồn tin cross-plugin).
- Đọc qua replica phải read-after-write/fail-closed khi lag; không âm thầm trả `available` cũ.
- Ledger xem Thẻ kho rỗng → `items: []` đúng template Paginated, không `null`.
- Dữ liệu từ lần G5 đỏ: `ConstraintViolationException` làm transaction rollback nên không có dòng 0-qty tồn tại; QA vẫn assert `count(qty_delta = 0) = 0` để chắc chắn không có partial write sót lại.

## 7. Phương Án Bị Loại — Giữ Dòng Ledger 0-qty (đổi DB constraint)

**Phương án**: bỏ/ nới `chk_ledger_qty_nonzero` (`ALTER TABLE ... DROP CONSTRAINT`) để `adjustReserved()` được persist dòng `RESERVATION_RELEASE` với `qty_delta = 0`, giữ nguyên Side Effect Matrix cũ.

**Rủi ro migration & thiết kế**:

1. Đụng schema tenant đã migration: cần migration mới (`V1.0.7__relax_ledger_qty_nonzero.sql`) cho **mọi** tenant, kèm `pg_dump --schema=tenant_<id8>_inventory` + `backup_manifest`, cập nhật checksum `plugin.json.migrations[]`, chạy transaction và đối soát `lineage_hash`/`stock_balances` sau restore theo DES-DB §9. Vi phạm `AGENTS.md` #4 ("Cài/nâng cấp/gỡ Plugin phá vỡ CSDL hoặc mất dữ liệu Tenant không qua Migration/Backup") và nguyên tắc không DDL runtime (#24).
2. Phá bất biến `AC-04`/`AC-12`/`AC-15`: `SUM(qty_delta)` không còn tương ứng duy nhất với biến động `on_hand`; dòng 0-qty không đảo được (đảo vẫn là 0 → CHECK mới cho phép nhưng vô nghĩa), làm nhiễu `qty_after` và `lineage_hash`, thẻ kho hiện dòng "biến động 0".
3. Rủi ro rollout không đồng bộ: tenant đã relax vs chưa relax → cùng payload có nơi 200, nơi 500; read contract view `api_inventory_stock_v` phải đối soát lại;
4. Không mang lại giá trị nghiệp vụ: `AC-07`/`BR-W13` chỉ cần trả `Available`; thông tin release đã có ở `stock_reservations`, `inventory_audit_logs` và outbox event.

**Kết luận**: loại. Không ALTER/drop constraint, không backup/restore, không backfill dữ liệu; chi phí migration bằng 0 và rủi ro thấp nhất.

## 8. Trạng Thái Review & Bàn Giao PM

- `Self-reviewed` bởi Solution Architect. Reviewer độc lập/khách hàng chưa có — gate `Pending`. **Không tự ghi `Approved`.** `CONF-S13-001` 1.0 giữ nguyên; AC-07 không đổi.
- Phạm vi file đã đổi: ADR này (mới) + [DES-API-S13-001 0.2](../06_designs/api/01_DES-API-S13-001_inventory_api.md) (đúng 1 dòng ở §8 + metadata version + lịch sử). `DES-DB-S13-001` giữ nguyên 0.1 — không đổi DDL/migration/seed.
- Cần PM đối chiếu (ngoài write scope của ADR này, không tự sửa): dòng acceptance của [TASK-655](../07_items/TASK-655_reservation_concurrency_10_request_auto_release_hook.md) vẫn ghi "ghi ledger `RESERVATION_RELEASE` 0-qty"; reading guide/Danh mục ID cần thêm `ADR-S13-004`. QA cập nhật [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) theo version mới (không tạo TR thứ hai).
- Hệ quả triển khai cho Developer: bỏ nhánh persist 0-qty trong `adjustReserved()`, dùng path reserved-only (lock + balance + audit + outbox), giữ enum `RESERVATION_RELEASE` nhưng không ghi ledger; test G5 đổi assert theo D4.1 (không kỳ vọng dòng ledger). Việc này chỉ được giao qua PM.
- **PM chốt 2026-12-15 (v0.2)**: đã đối chiếu D4.1/D4.2, cập nhật dòng acceptance `TASK-655` và reading guide (thêm ADR-S13-004, mở rộng dải BUG-341..347). Implementation theo `D-13-DEV-FIX` (BUG-342) xanh lại với 21 test; QA retest ghi trong `TR-S13-001` 2.0. Reviewer độc lập/khách hàng vẫn `Pending` — không suy `Approved` từ chốt triển khai của PM.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Architect tạo ADR, sửa DES-API §8 | `D-13-ARCH-FIX` |
| 0.2 | 2026-12-15 | PM chốt phương án triển khai, đối chiếu item/reading guide | `D-13-DEV-FIX`, `TR-S13-001` 2.0 |
