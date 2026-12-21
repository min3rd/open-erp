# [BUG-796] Inventory warehouse/SKU create drawer: footer đặt nút primary "Lưu" trước "Đóng (Esc)" (sai thứ tự phụ → chính)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-796 / Bug UI/UX drawer footer order (inventory) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (đo D, HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` đổi thứ tự nút |
| AC / flow / mức | DES-UI-S13-004 §6.1 D/§6.4: footer thứ tự phụ/Hủy/Đóng trước, primary cuối (`[drawer-footer]` + `app-form-actions`) · **Medium** (sai convention hành động chính, dễ bấm nhầm; không chặn luồng) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-004 0.1 |
| depends_on / blocks / parent | cùng đợt `BUG-793`; parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng

- Drawer **Tạo kho** (`/settings/apps/inventory/warehouses?drawer=warehouse`, hoặc nút Tạo mới): footer hiển thị `inventory-warehouse-drawer-save` ("Lưu", primary) **trước** `inventory-warehouse-drawer-close` ("Đóng (Esc)", outline) ở cả 1440×1000, 840×700, 390×844.
- Drawer **Tạo SKU** (`/settings/apps/inventory/skus?drawer=sku`, hoặc nút Tạo mới): footer `inventory-sku-drawer-save` ("Lưu", primary) trước `inventory-sku-drawer-close` ("Đóng (Esc)") ở 1440×1000 và 390×844.
- Các drawer khác đã đo đúng thứ tự phụ→chính (ví dụ `inventory-location-cancel` → `inventory-location-save`; `inventory-reverse-btn-cancel` → `inventory-reverse-btn-confirm`; `attendance-screen-footer-btn-1` → `btn-2`; `doctpl-batch-create-cancel` → `run`; `catalog-edge-drawer-btn-1` → `btn-2`).

## 2. Kết quả mong đợi

- Footer 2 nút: nút phụ/Đóng trước, nút primary "Lưu" cuối (bên phải cùng); sửa `inventory-warehouse-drawer.component.html` và `inventory-sku-drawer.component.html` (hoặc `app-form-actions` không đảo thứ tự).

## 3. Bước tái hiện & evidence

1. Admin → `/settings/apps/inventory/warehouses?drawer=warehouse` → đo thứ tự `button` trong footer panel `inventory-warehouse-drawer-panel`: `[inventory-warehouse-drawer-save(primary), inventory-warehouse-drawer-close]`.
2. Admin → `/settings/apps/inventory/skus?drawer=sku` → `[inventory-sku-drawer-save(primary), inventory-sku-drawer-close]`.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/forms-d.json` (5 row `footer primary not last`: `inv-warehouse-create` 1440/840/390, `inv-sku-create` 1440/390); ảnh `f03-forms-d/1440x1000/001-inv-warehouse-create.png`, `004-inv-sku-create.png`, `f03-forms-d/390x844/079-inv-warehouse-create.png`, `082-inv-sku-create.png`.

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Sửa:** đổi thứ tự nút trong `plugins/inventory/web/src/app/components/inventory-warehouse-drawer.component.html` và `inventory-sku-drawer.component.html`: nút phụ `Đóng/Hủy` trước, nút primary `Lưu` cuối; giữ nguyên ID/aria/hành vi.
- **Đo thực tế bundle served:** `?drawer=warehouse` DOM order `inventory-warehouse-drawer-close` → `inventory-warehouse-drawer-save` (both h32 desktop); `?drawer=sku` (create) DOM order `inventory-sku-drawer-close` → `inventory-sku-drawer-save` (`compareDocumentPosition` following=true, both h32); không còn primary trước close.

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `bug796`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/{1440x1000,390x844}/796-warehouse-create-footer.png`, `796-sku-create-footer.png`):** DOM order/thứ tự hiển thị `inventory-warehouse-drawer-close` ("Đóng (Esc)") → `inventory-warehouse-drawer-save` ("Lưu", primary) và `inventory-sku-drawer-close` → `inventory-sku-drawer-save` tại 1440×1000 (h=32) và 390×844 (h=40); primary "Lưu" ở cuối; giữ nguyên ID; không trùng.
- **Kết luận:** `BUG-796` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
