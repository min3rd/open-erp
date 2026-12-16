# [BUG-354] DTO API inventory thiếu field UI đang hiển thị (cột trắng, audit rỗng, transfer/period không rõ nghĩa)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-354 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** (dữ liệu 10 màn hình + audit drawer không hiển thị/không kiểm chứng được trên UI thật; phá vỡ AC-18/AC-19) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (rà soát `InventoryResponseDtos.java`, services/resources, `inventory-api.service.ts`, `inventory-screen-configs.ts`) / `sdlc-architect` + `sdlc-developer` |
| AC / dependency | AC-03, AC-04, AC-05, AC-08, AC-09, AC-10, AC-11, AC-14, AC-15, AC-18, AC-19, AC-21 / DES-API-S13-001 0.3, BUG-353, TASK-664 |

## 1. Hiện tượng và bằng chứng

UI `inventory-screen-configs.ts` và `inventory-api.service.ts` yêu cầu các field mà backend DTO không trả (đã đối chiếu code ngày 2026-12-15):

| Màn hình / DTO | UI cần | Backend hiện có | Hệ quả |
| :--- | :--- | :--- | :--- |
| Warehouses (`WarehouseDto`) | `branch_name`, `status` | `branch_id`, `is_active`; không `branch_name`/`status` | Cột Chi nhánh/Trạng thái badge trắng |
| SKUs (`SkuDto`) | `base_uom`, `category_name`, `status` | `base_uom_id`, `is_active`; không tên UoM/nhóm/status | Cột ĐVT/Nhóm/Trạng thái trắng |
| Stock (`StockBalanceDto`) | `sku_code`, `sku_name`, `warehouse_code` (và `lot_no`) | Chỉ UUID `sku_id`/`warehouse_id`/`lot_id` | Bảng tồn kho không có mã/tên hàng, kho |
| Vouchers (`VoucherDto` receipts/issues/transfers) | `warehouse_code`, `reference_code`, transfer `from/to_warehouse_*`, `in_transit_qty`, `direction` | Chỉ `voucher_no/type/status/posting_at/form...`; không warehouse/reference/transfer fields | Cột Kho/Mã tham chiếu/Chuyển kho trắng |
| Stocktake (`StocktakeSessionDto`) | `warehouse_name`, `snapshot_at` | `warehouse_id`, `snapshot_at` (JSON name cần đối chiếu) | Cột Kho trắng |
| Stock card (`StockCardEntryDto`) | `balance_before`, `balance_after` | `qty_delta`, `on_hand_qty` (sau) | Cột trước/sau trắng |
| XNT (`XntRowDto`) | `sku_code` | `sku_id` | Cột mã SKU trắng |
| Period lock (`PeriodLockDto`) | `status` | `id, period_month, closed_until, closed_by` | Badge trạng thái trắng |
| Audit drawer (`AuditLogDto` vs `AuditEventDto`) | `event_id, action, actor, created_at, field, before_value, after_value, lineage` | `id, entity_type, entity_id, action, before_data, after_data, actor_id`; thiếu `created_at`/diff/lineage; UI lọc `entity_type` theo `idPrefix` (`stock`, `warehouse`...) trong khi backend entityType khác | Drawer audit có thể rỗng/sai field, tab approval/diff/lineage không có dữ liệu phân biệt |
| Bins (`BinDto`) | `name`, `zone_id`, `rack_id`, `frozen` | `id, warehouse_id, code, is_frozen, is_default` | Nếu dùng bins ở drawer sẽ trắng field |

Ngoài ra cột `status` của Warehouses/SKUs/Period-locks trong `inventory-screen-configs.ts` là `cellType: 'badge'` nhưng **không có `enumPrefix`**, nên nếu backend trả `ACTIVE`/`INACTIVE`/`UNLOCKED` thì UI sẽ hiển thị chuỗi enum tiếng Anh thô (vi phạm 100% i18n). Cần bổ sung `enumPrefix` + key `enum.inventory.*` trong i18n web/backend dictionary (vi/en) đồng bộ.

## 2. Expected / Actual

- **Expected:** Contract backend–frontend thống nhất (DES-API 0.3): bổ sung/ánh xạ field **additive** (không phá vỡ client/test hiện có) để mọi cột UI có dữ liệu thật từ DB; audit trả đủ field hiển thị (event_id, action, actor, created_at, diff field/before/after, lineage/reason) và lọc entityType đúng; UI dùng đúng tên field/mã stable ID; không có cột trắng ở 10 màn hình; không đổi schema vật lý nếu chỉ enrichment đọc.
- **Actual:** Nhiều cột trắng/sai mapping; audit drawer không hiển thị được sự kiện thật theo 3 tab.

## 3. Phạm vi sửa (write scope)

- `sdlc-architect`: cập nhật DES-API 0.3 + note ở DES-UI 0.2 nếu cần đổi key hiển thị/stable ID (giữ ID ổn định; ví dụ transfer column đổi sang `from_warehouse_code`/`to_warehouse_code`).
- `sdlc-developer`: backend enrichment DTO/mapper + repository đọc trong cùng tenant (không N+1 quá mức; có thể batch map theo page), audit mapper + filter; frontend `inventory-api.service.ts`, `inventory-screen-configs.ts`, `inventory-audit-drawer.component.*`, i18n enum keys (bao gồm `period_status`, `active/inactive`), test backend PG/Redis thật, rebuild bundle; cập nhật test cũ nếu cần nhưng không giảm độ phủ.
- Không đổi migration/DDL nếu không bắt buộc; nếu cần migration phải có DES-DB cập nhật + migration mới, không sửa migration cũ. Không đổi scope/AC.

## 4. Điều kiện Done

- Mỗi màn hình/flow QA có dữ liệu thật hiển thị đủ cột/nhãn tiếng Việt, không có cột trắng ngoài field optional hợp lý; audit drawer hiển thị event thật theo từng tab với `created_at`/actor/diff/lineage đúng.
- Test backend thật Pass; UI build Pass; QA xác nhận bằng ảnh từng bước trong TR mới.
