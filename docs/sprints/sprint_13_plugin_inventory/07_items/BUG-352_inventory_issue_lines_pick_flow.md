# [BUG-352] Luồng xuất kho từ UI không lấy được `line_id` để picking (thiếu API lines của issue)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-352 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** (phá vỡ luồng nghiệp vụ xuất kho trên UI; QA không thể chạy end-to-end) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (rà soát handoff developer + code backend) / `sdlc-developer` sau khi `sdlc-architect` cập nhật DES-API |
| AC / dependency | AC-06, AC-09, AC-18, AC-19 / DES-API-S13-001 0.3, TASK-664 |
| Môi trường | Working tree rework 2026-12-15; backend `plugins/inventory/src/main/java/.../resource/InventoryIssueResource.java`, `web/.../inventory-list-screen.component.ts`, `inventory-api.service.ts` |

## 1. Hiện tượng và bằng chứng

- `GET /api/v1/inventory/issues/{id}` trả `VoucherDto` **không có `lines`**; `InventoryIssueResource` chỉ có `/issues/{id}/picking-suggestions` và `/issues/{id}/pick`, **không có** `GET /issues/{id}/lines` (khác với receipt có `GET /receipts/{id}/lines`).
- UI `loadDetail('issue')` lấy `res.data?.lines` từ `getIssue(id)` và map `line.id` làm `line_id` gửi `POST /issues/{id}/pick`. Vì backend không trả lines, drawer xuất kho rỗng, `submitPick()` gửi `lines: []` (hoặc không có line_id) và picking thất bại/không thể thao tác từ UI.
- Reviewer PM xác nhận trong rà soát code ngày 2026-12-15; developer report cũng đã nêu blocker này.

## 2. Expected / Actual

- **Expected:** Có contract đọc danh sách dòng phiếu xuất (`GET /issues/{id}/lines`, List archetype `{ items }`, `code` chuẩn, lọc tenant qua JWT), UI tải đúng dòng (gồm `id`, `sku_id`, `qty`, `base_qty`, `expected_qty`, `actual_qty`/`picked_qty`, `lot_id`, `bin_id`) để gửi `line_id` chính xác vào `/pick`; luồng tạo phiếu xuất → suggestion → pick → trạng thái cập nhật chạy được từ UI/API và có test PostgreSQL thật.
- **Actual:** Thiếu endpoint lines; UI không có `line_id`; luồng xuất kho P0 không hoàn tất được từ giao diện.

## 3. Phạm vi sửa (write scope)

- `sdlc-architect`: cập nhật `06_designs/api/01_DES-API-S13-001_inventory_api.md` (0.3) bổ sung endpoint `GET /issues/{id}/lines` và shape dòng.
- `sdlc-developer`: backend `InventoryIssueResource`, `IssueService` (nếu cần dùng chung mapper line), test JUnit/RestAssured trên PostgreSQL/Redis thật; frontend `inventory-api.service.ts` + `inventory-list-screen.component.ts` gọi endpoint lines (giữ stable ID/drawer hiện có); rebuild bundle + `main.js` nếu đổi web.
- Không đổi DB schema/migration, không đổi scope/AC `CONF-S13-001` 1.0.

## 4. Điều kiện Done

- `GET /issues/{id}/lines` trả đúng lines của voucher, cô lập tenant, có test thật Pass.
- UI drawer xuất hiện dòng, gửi `line_id` hợp lệ và pick thành công trên QA DB; QA xác nhận trong `TR-S13-001` bản mới kèm ảnh từng bước.
- Không còn raw key/console.error; build backend + web Pass trên PostgreSQL/Redis thật.
