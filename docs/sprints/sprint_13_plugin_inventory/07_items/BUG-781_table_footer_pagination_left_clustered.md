# [BUG-781] Footer bảng inventory dồn hết sang trái — `app-pagination` co theo nội dung trong wrapper flex

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-781 / Bug UI layout (inventory + shared pagination) / Sprint 13 — follow-up 2026-12-21 |
| Severity / trạng thái | **Medium** / **To Do** → Developer cập nhật sau khi sửa (không tự Done/Verified; browser retest QA cần môi trường Docker) |
| Reporter / owner-agent | Chủ dự án (phản hồi trực tiếp 2026-12-21; ảnh QA 8.1 xác nhận) / `sdlc-developer` sửa; `sdlc-qa` retest khi môi trường cho phép |
| AC / flow / mức | Liên quan `AC-S13-005-05` (footer bảng dính/không bị che) + bất biến Data View/Footer trong [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2 · **Medium** (chức năng phân trang vẫn dùng được; lỗi bố cục thấy rõ) |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.3 · [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-REWORK5-FOLLOWUP-DEV](./00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV.md) 0.1 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree Rework 5 + FIX1 + follow-up chưa commit; Docker Desktop đang STOPPED (không browser retest được trong phiên này) |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); blocks: không chặn tài liệu; QA browser retest **Blocked — môi trường** cho tới khi dậy Docker |

## 1. Vấn đề

Người dùng phản ánh phần footer trong bảng bố cục chưa đúng, đang bị đẩy hết sang trái. Trên màn Tồn kho inventory, footer hiển thị `Tổng: 51 bản ghi — Số dòng/trang [100] — Trước — Trang 1/1 — Sau` dồn hết về mép trái, không dàn trái–phải như các bảng Core settings/module-admin.

## 2. Kỳ vọng (Expected)

- Footer bảng dàn đúng 2 phía: cụm `Tổng bản ghi + Số dòng/trang` sát trái, cụm `Trước / Trang x/y / Sau` sát phải; giữ nguyên `id` ổn định, i18n, Zero-Emoji, mật độ high-density, safe-area mobile.
- Áp dụng nhất quán cho mọi bảng inventory dùng `app-inventory-data-view` và không hồi quy các consumer khác của `app-pagination` (catalog, document-template, attendance, settings/module-admin, platform, sample-records, mobile roles).

## 3. Thực tế (Actual)

- Ảnh QA 8.1 `R5-F06/desktop/02-stock-after-scroll-footer-visible.png`: footer inventory dồn trái.
- Ảnh đối chứng `R5-F06/desktop/08-core-module-admin-footer.png`: footer Core module-admin dàn trái–phải đúng.

![BUG-781 — R5-F06/desktop/1440×1000 — footer inventory dồn trái](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/02-stock-after-scroll-footer-visible.png)

Hình 781.1 — BUG-781 — R5-F06/desktop/1440×1000 — footer inventory dồn hết sang trái.

![BUG-781 — R5-F06/desktop/1440×1000 — footer Core module-admin dàn đúng đối chứng](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/08-core-module-admin-footer.png)

Hình 781.2 — BUG-781 — R5-F06/desktop/1440×1000 — footer Core module-admin dàn đúng (đối chứng).

## 4. Nguyên nhân gốc (chẩn đoán CSS)

- `plugins/inventory/web/src/app/components/inventory-data-view.component.html` bọc `<app-pagination>` trong `<div table-footer class="inventory-data-view-footer flex flex-wrap items-center">`.
- `src/frontend/shared/components/pagination/pagination.component.ts` chưa khai báo host display/width, nên `<app-pagination>` là flex item co theo max-content; root `div.flex.justify-between` bên trong chỉ rộng bằng nội dung → hai cụm dồn về mép trái của host.
- Các consumer khác bọc trong `<div table-footer class="p-1">` dạng block nên pagination trải đủ chiều rộng.

## 5. Bước tái hiện

1. Mở màn Tồn kho inventory (`/apps/inventory/stock` hoặc route tương ứng) viewport Desktop `1440×1000` với dữ liệu QA (51 bản ghi/trang).
2. Cuộn bảng để footer hiện; quan sát cụm phân trang: toàn bộ dồn về mép trái, không có khoảng dàn phải.
3. So sánh Core module-admin (`/settings/modules`): footer dàn trái–phải đúng.

## 6. Đề xuất xử lý & tiêu chí retest

- Thêm host class cho `PaginationComponent` (`block w-full min-w-0`) để `app-pagination` luôn full-width như block; bỏ `flex flex-wrap items-center` thừa ở wrapper footer inventory và bảo đảm `w-full min-w-0`.
- Không thêm thư viện, không `.spec.ts`, không sửa selector `#id` trong CSS, giữ i18n/Zero-Emoji/stable ID.
- Kiểm chứng tĩnh/build: `npm run inventory:ui:build`, `npm run web:build` (ghi EXIT code thật).
- Retest QA (khi dậy được Docker/browser): footer inventory desktop + mobile dàn trái–phải, không hồi quy consumer khác, `overflow=0`, 0 `console.error`, footer visible trước/sau cuộn.

## 7. Triển khai Developer

**Người thực hiện / ngày:** `sdlc-developer` / 2026-12-21. **Baseline:** nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree chưa commit (không commit/push).

### 7.1 Nguyên nhân

- `PaginationComponent` (`src/frontend/shared/components/pagination/pagination.component.ts`) chưa khai báo host display/width. Custom element `<app-pagination>` mặc định `display:inline` và co theo max-content; khi là flex item trong `<div table-footer class="inventory-data-view-footer flex flex-wrap items-center">`, host chỉ rộng bằng nội dung nên root `div.flex.justify-between` bên trong cũng chỉ rộng bằng nội dung → hai cụm dồn về mép trái.
- Các consumer khác (Core settings/module-admin, platform, sample-records, catalog/document-template, attendance) nằm trong block wrapper `div table-footer class="p-1"` hoặc flex-column `.op-table-frame` (đã có `display:block`) nên pagination trải đủ chiều rộng.

### 7.2 Thay đổi

| File | Thay đổi |
| :--- | :--- |
| `src/frontend/shared/components/pagination/pagination.component.ts` | Thêm `host: { class: 'block w-full min-w-0' }` vào `@Component` để host `<app-pagination>` luôn là block full-width và co được trong flex/grid (`min-w-0`). Không đổi input/output/logic phân trang, id hay template. |
| `plugins/inventory/web/src/app/components/inventory-data-view.component.html` | Wrapper footer `div[table-footer]`: đổi `class="inventory-data-view-footer flex flex-wrap items-center"` → `class="inventory-data-view-footer w-full min-w-0"` (giữ class `inventory-data-view-footer` cho safe-area mobile trong `plugins/inventory/web/src/styles.css`). Root `flex justify-between` của `<app-pagination>` trải đủ chiều rộng wrapper → cụm tổng/số dòng sát trái, cụm Trước/Trang/Sau sát phải. |

Không thêm thư viện, không tạo/sửa `.spec.ts`, không sửa selector `#id` trong CSS, giữ nguyên i18n/Zero-Emoji/stable ID (`hostId()+'-pagination'`, `-total`, `-footer`), không đổi backend/API/DB/migration.

### 7.3 Rà consumer `app-pagination` khác

- Core `settings/modules`, `platform/{modules,tenants,users,audit-logs}`, `settings/sample-records`: bọc trong `<div table-footer class="p-1">` (block) → `block w-full min-w-0` giữ nguyên bố cục trái–phải.
- `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html`: cùng wrapper `p-1`, có thêm `class="shrink-0"` trên `<app-pagination>` — Angular merge static class host + consumer không xung đột.
- `plugins/catalog/web/src/app/features/catalog/catalog-item-detail-drawer.component.html`: con trực tiếp của `<section>` trong drawer (block) → full-width hợp lệ.
- `plugins/document-template/web/src/app/pages/*.html`: bọc trong `<div table-footer class="p-1">` → hợp lệ.
- `plugins/attendance/web/src/app/attendance-screen.component.html`: con trực tiếp `.op-table-frame` (flex-column; CSS có `.op-table-frame > app-pagination { display:block; flex-shrink:0 }`) → `w-full min-w-0` đồng nhất với CSS hiện có, không hồi quy.
- `src/frontend/mobile/src/app/pages/settings/roles/roles.page.html`: con của `div#settings-roles-screen` (block, `overflow-x-hidden`) → hợp lệ.
- Không phát hiện xung đột cần sửa ngoài write scope; QA xác nhận trực quan khi dậy Docker (đặc biệt attendance và mobile roles).

### 7.4 Kiểm chứng thật

| Lệnh / kiểm tra | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `npm run inventory:ui:build` | **EXIT 0** (130s); Angular production bundle `inventory-plugin` thành công, không warning/error. Output `src/frontend/web/dist/modules/inventory` | `.tmp/s13-followup-dev-inventory-ui-build.log` |
| `npm run web:build` | **EXIT 0** (215s; log `done in 214.0s`, 10 module bundles merged). Cảnh báo: 9 dòng bundle initial budget vượt ngưỡng sẵn có + Node `DEP0190` từ `scripts/build-web-sme.mjs`; không lỗi compile | `.tmp/s13-followup-dev-web-build.log`, `.tmp/s13-followup-dev-web-build.exit` |
| Bundle artifact | `src/frontend/web/dist/web/browser/modules/inventory/main.js` 1,166,760 bytes (1.11 MB), md5 `dae0ab1081c9ed0f18ca31590a01799f`; bundle web app `chunk-CRfsA0eO.js` chứa `hostAttrs:[1,\`block\`,\`w-full\`,\`min-w-0\`]`; bundle inventory chứa footer class `inventory-data-view-footer` + `w-full` + `min-w-0` | log/kiểm tra Node trong phiên |
| Static diff | 0 `.spec.ts` mới; 0 inline template; 0 emoji mới; 0 selector `#id` CSS mới (không có file CSS nào đổi) | `git status`/diff kiểm bằng Node |

### 7.5 Giới hạn / rủi ro

- **Browser smoke/retest: Blocked/Not Run do môi trường** — Docker Desktop STOPPED, không khởi động/dựng lại backend/web/DB trong phiên này; không tuyên bố Verified/Done.
- Rủi ro thấp: thay đổi chỉ là host layout class và class wrapper footer, không đổi logic phân trang/id/i18n; chờ QA retest footer inventory desktop/mobile và xác nhận consumer khác khi môi trường sẵn sàng.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do** | Cấp ID theo phản hồi trực tiếp Chủ dự án 2026-12-21; chẩn đoán CSS host `app-pagination` trong wrapper flex; giao `sdlc-developer` qua `HANDOFF-S13-REWORK5-FOLLOWUP-DEV` 0.1 |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest (browser retest Blocked do môi trường Docker STOPPED)** | Thêm host class `block w-full min-w-0` cho `app-pagination`; bỏ `flex flex-wrap items-center` thừa ở wrapper footer inventory, thêm `w-full min-w-0`; rà consumer không xung đột; `inventory:ui:build` EXIT 0, `web:build` EXIT 0, bundle inventory md5 `dae0ab1081c9ed0f18ca31590a01799f`; 0 `.spec.ts`/emoji/inline template/`#id` CSS mới; browser retest chờ QA khi dậy Docker |
