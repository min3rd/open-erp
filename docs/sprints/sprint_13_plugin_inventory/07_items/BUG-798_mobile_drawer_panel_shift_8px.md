# [BUG-798] Mobile 390×844: drawer Kiểm kê và drawer API Catalog lệch trái 8px (panel x=-8, viền trái bị cắt)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-798 / Bug UI/UX mobile drawer (inventory stocktake, catalog API) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **Low** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (đo D tại 390×844, HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` chỉnh class panel drawer |
| AC / flow / mức | DES-UI-S13-004 §6.4/mobile: panel drawer nằm trong viewport, `scrollWidth <= innerWidth`, không cắt nội dung · **Low** (lệch 8px, viền trái bị cắt; nội dung có padding 16-24px nên không mất chữ) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · baseline `bbd53771` + working tree follow-up 4 |
| depends_on / blocks / parent | cùng đợt `BUG-793` (mobile checks); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (390×844)

- Drawer **Kiểm kê** (`/settings/apps/inventory/stocktakes?drawer=stocktake&id=29228a70-35fd-499b-b133-08ae5ccee6fb`): panel `inventory-stocktake-drawer-panel` rect `x=-8, w=390, right=382` (container `x=8, w=374, right=382`) → lệch trái 8px, viền trái ngoài viewport.
- Drawer **API Catalog** (`/settings/apps/catalog` → nút `#catalog-admin-api`): panel `catalog-admin-drawer-api` rect `x=-8, w=390, right=382` → cùng hiện tượng.
- Các drawer khác đo đúng trong container: `inventory-warehouse-drawer-panel`, `inventory-create-drawer-panel`, `inventory-location-drawer-panel`, `employee-drawer`, `organization-branch-form-drawer-drw-1` đều `x=8, w=374, right=382`.
- Nguyên nhân khả năng: panel dùng `w-screen` (`100vw=390`) là flex item trong khung chứa rộng 374px (inset 8px); các drawer còn lại co theo container, còn 2 drawer này có nội dung `min-content` rộng (bảng/grid/pre) nên flex item không co xuống dưới 390 → tràn trái 8px (`min-width:auto`).

## 2. Kết quả mong đợi

- Mọi drawer tại `390×844` nằm trọn trong viewport (`x >= 0`, `right <= 390`), `w = 374` như các drawer khác hoặc `max-w-full`/`min-w-0` để không tràn trái; không cắt viền/nội dung.

## 3. Bước tái hiện & evidence

1. Viewport `390×844`, admin → mở drawer Kiểm kê (deep link trên) và drawer API Catalog; đo `getBoundingClientRect()` panel + container, `document.documentElement.scrollWidth` (vẫn 390, overflow tài liệu = 0).
2. Evidence: `08_testing/evidence/followup4-2026-12-21/data/d-rerun.json` (`390x844|inv-stocktake-drawer-geom`, `390x844|catalog-api-drawer-geom`: `panelRect`, `wrapperRect`), `data/forms-d.json`; ảnh `f03-forms-d/390x844/087-inv-stocktake-drawer.png`, `121-catalog-api-drawer.png`.

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Sửa:** thêm `min-w-0` vào base panel `panelClasses()` trong `src/frontend/shared/components/drawer/drawer.component.ts`; đặt width `w-screen max-w-2xl min-w-0` trong `plugins/inventory/web/src/app/components/inventory-stocktake-drawer.component.html` và `w-screen max-w-xl min-w-0` trong `plugins/catalog/web/src/app/features/catalog/catalog-api-drawer.component.html`; panel flex item co theo container 374px thay vì tràn left 8px.
- **Đo thực tế 390×844:** `inventory-stocktake-drawer-panel` rect `x=8, w=374, right=382`; `catalog-admin-drawer-api` rect `x=8, w=374, right=382`; `outside=false`, overflow 0, 0 console.error; các drawer khác (warehouse/SKU) không hồi quy.

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `bug798`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/390x844/798-{stocktake,catalog-api,warehouse-create,sku-create,catalog-item}-drawer.png`):** mobile 390×844: `inventory-stocktake-drawer-panel` rect `x=8, w=374, right=382`; `catalog-admin-drawer-api` `x=8, w=374, right=382`; `inventory-warehouse-drawer-panel`, `inventory-sku-drawer-panel`, `catalog-admin-drawer-item` cùng `x=8, w=374, right=382`; `insideContainer=true`, `overflowPx=0`, `panelScrollOverflow=0`; 0 console/page/bad.
- **Kết luận:** `BUG-798` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
