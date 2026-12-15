# [ADR-S13-002] Sổ Cái Bất Biến, Tính Đồng Thời & Đảo Chứng Từ (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-002 / Architecture Decision Record (Bước 05) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](./01_SOL-S13-001_inventory_solution.md) 0.1 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-04`..`AC-14`) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 (`BR-W02`,`W04`..`W11`,`W13`,`EC-01`,`EC-08`) · `BENCH-S13-001` `L01`,`L08`,`L09` |
| Đọc trước / đọc tiếp | ADR-S13-001 / [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md), [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) |

---

## 1. Bối cảnh

Cần đồng thời thỏa: (a) truy vấn tồn O(1), (b) audit tuyệt đối (append-only), (c) không oversell khi tranh chấp (`Available=1`, 10 request), (d) ngày ghi sổ có thể lùi (`backdate`) nhưng không gây âm tồn lịch sử, (e) giá vốn AVCO đúng sau mỗi nhập/xuất, (f) kỳ đóng chặn mọi ghi sổ/đảo. Một bảng tồn duy nhất đụng nhiều luồng sẽ race và mất lịch sử.

## 2. Quyết Định

### D2.1 — Hai tầng dữ liệu, một transaction

- `stock_ledger_entries` **append-only**: mỗi dòng `qty_delta` (base UoM), `qty_after`, `unit_cost`, `value_delta`, `movement_type`, `voucher_id`, `voucher_line_id`, `posting_at`, `reference_type/code/id`, `reversal_of_id`, `lineage_hash`, `idempotency_key`. Cấm `UPDATE/DELETE` bằng DB trigger + revoke grant. Sai sót → voucher đảo, không sửa dòng cũ.
- `stock_balances`: khóa `(tenant_id, warehouse_id, bin_id, sku_id, lot_id)` (NULLS NOT DISTINCT), lưu 5 chỉ số + `avco_cost`, `stock_value`. Ràng buộc `CHECK (available_qty = on_hand_qty - reserved_qty)`, `CHECK (on_hand_qty >= 0 OR allow_negative flag)`.
- **Mọi** ghi sổ đi qua `InventoryPostingService.post(...)` duy nhất: trong 1 transaction PostgreSQL: lock balance → validate (available/negative/period/lot/serial) → INSERT ledger → UPDATE balance → cập nhật `avco_cost_history` → INSERT `inventory_lineage` → INSERT `inventory_outbox` event. Không resource/service nào tự UPDATE balance.

### D2.2 — Concurrency: khóa bi quan có thứ tự + Redis lock + idempotency

1. Thứ tự khóa cố định `(tenant_id, warehouse_id, sku_id, lot_id)` dùng `SELECT ... FOR UPDATE` trên `stock_balances` — mọi luồng cùng thứ tự → không deadlock.
2. Redis lock theo `inv:{tenant}:{warehouse}:{sku}` (Redisson/Redis SET NX PX) với TTL, chỉ dùng làm lớp chặn nhanh; **PostgreSQL vẫn là nguồn quyết định**. Redis timeout → fail-closed (`503 INV_LOCK_UNAVAILABLE`), không bỏ qua lock.
3. `idempotency_key` unique `(tenant_id, idempotency_key)` trên bảng `inventory_inbox` / `stock_ledger_entries` cho retry/mobile batch; duplicate trả kết quả cũ thay vì cộng đúp (EC-10).
4. AC-06: `Available = 1`, 10 request đồng thời → luồng 1 giữ thành công (`Reserved=1`, `Available=0`); 9 luồng còn lại sau khi nhả khóa đọc `Available=0` → `422 ERR_INSUFFICIENT_AVAILABLE_STOCK`. Không request nào làm `on_hand`/`available` âm.
5. Stateless theo request; connection pool theo `(tenant, plugin)`; partition Kafka >= consumer mục tiêu; đọc critical qua primary, replica read-after-write + fail-closed khi lag/không đo được.

### D2.3 — Giữ hàng & giải phóng

- `stock_reservations`: `reference_type/reference_code/reference_id` đa hình; `hold_expires_at` nullable; trạng thái `ACTIVE|PARTIAL|RELEASED|EXPIRED|CONSUMED`.
- Mặc định giữ ở `(warehouse, sku)` (`Q3`), `lot_id` nullable; tùy chọn chỉ định Lô đích. Lot khi có `LOT_EXPIRY` tự gợi ý FEFO lúc xuất.
- Tự giải phóng (AC-07): (a) hủy/giảm voucher nguồn, (b) quá `hold_expires_at` qua scheduled job quét `status='ACTIVE' AND hold_expires_at < now()`, (c) voucher xuất chuyển `POSTED` → `Reserved` giảm cùng `On-Hand` giảm (Available không đổi). Mỗi lần nhả ghi ledger type `RESERVATION_RELEASE` (không đổi on-hand).

### D2.4 — Tính giá vốn AVCO & bảo mật chi phí

- Công thức: `avco_after = (qty_before × cost_before + qty_in × cost_in) / (qty_before + qty_in)`, làm tròn `BigDecimal` 6 chữ số (half-up) ở phép chia, lưu `avco_cost_history` (`voucher_id`, `ledger_id`).
- `unit_cost`/`stock_value` **không** nằm trong DTO nếu caller thiếu `INVENTORY_VIEW_COST` (`inventory:cost:view`) — lọc ở tầng DTO mapper (không trả field rồi ẩn bằng CSS). `SERIAL` luôn chặn âm dù tenant bật `allow_negative_stock`.

### D2.5 — Bất biến, đảo & khóa kỳ

- `POSTED` không `UPDATE/DELETE` (service + trigger). `REVERSE`: tạo voucher mới type `REVERSAL`, dòng ledger dấu ngược, `reversal_of_id`, `reversed_voucher_id`; voucher gốc → `REVERSED`.
- Chặn đảo nếu: (a) `posting_at <= period_locks.closed_until` → `ERR_PERIOD_CLOSED`, (b) running balance từ `posting_at` tới `now()` có đoạn âm → `ERR_REVERSAL_WOULD_NEGATIVE`, (c) `maker == reversal_approver` → `SOD_VIOLATION`.
- Backdate (EC-08): kiểm tra kỳ mở + kiểm tra running balance; nếu gây âm lịch sử → từ chối. Adjust kỳ đã đóng phải ghi ngày kỳ mở hiện tại.
- `period_locks` unique `(tenant_id, period_month)`, `closed_until`, `unlock_reason`, `unlock_approver_id` (Maker-Checker 2 mắt khi unlock).

## 3. Lý Do (nguồn)

- `BENCH-S13-001` `L01` (ERPNext SLE + Bin), `L08` (SAP/MISA reversal + period close), `L09` (Base UoM).
- `ANL-S13-001` `BR-W02/04/05/06/08/10/11/13`, `EC-01/02/03/08/09`.
- `AGENTS.md` #13 (cấm H2), #25 (pageThrough), `api_standards.md` (mã lỗi).

## 4. Hệ Quả & Kiểm Chứng

- Cần trigger + resolver + scheduled job (quarkus scheduler) + Redis; test phải chạy trên **PostgreSQL & Redis thật** có seed (cấm H2/mock).
- Kiểm chứng: `AC-04` (5 chỉ số khớp tổng ledger, EC-03), `AC-06` (concurrency), `AC-07` (auto-release), `AC-09` (`ERR_NEGATIVE_STOCK_BLOCKED`), `AC-12` (`ERR_VOUCHER_IMMUTABLE`, `ERR_REVERSAL_WOULD_NEGATIVE`), `AC-13` (`ERR_PERIOD_CLOSED`), `AC-14` (AVCO + ẩn chi phí). Chi tiết tại TRACE.

## 5. Điều Kiện Lỗi / Rỗng / Quyền

- Lock không acquire/Redis lỗi → `503 INV_LOCK_UNAVAILABLE`, fail-closed; không retry âm thầm.
- Balance chưa tồn tại khi reservation → tạo row `on_hand=0, reserved=0, available=0` trong cùng transaction; nếu thiếu tồn → `ERR_INSUFFICIENT_AVAILABLE_STOCK`.
- Không có quyền ghi sổ → `403 INV_FORBIDDEN`; không có `INVENTORY_VIEW_COST` → DTO bỏ field cost (200, không lỗi).
- Ledger rỗng khi xem Thẻ kho → trả `items: []` (Paginated/List đúng template), không trả `null`.

## 6. Trạng Thái Review

`Self-reviewed` bởi Solution Architect. Reviewer độc lập/khách hàng chưa có — gate `Pending`. Không tự đánh `Approved`.
