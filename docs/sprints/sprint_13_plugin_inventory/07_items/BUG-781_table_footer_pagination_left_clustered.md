# [BUG-781] Footer bảng inventory dồn hết sang trái — `app-pagination` co theo nội dung trong wrapper flex

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-781 / Bug UI layout (inventory + shared pagination) / Sprint 13 — follow-up 2026-12-21 |
| Severity / trạng thái | **Medium** / **Verified — Done** (QA retest browser thật Pass 2026-12-21 — TR 8.3 §22.4.1) |
| Reporter / owner-agent | Chủ dự án (phản hồi trực tiếp 2026-12-21; ảnh QA 8.1 xác nhận) / `sdlc-developer` sửa; `sdlc-qa` retest khi môi trường cho phép |
| AC / flow / mức | Liên quan `AC-S13-005-05` (footer bảng dính/không bị che) + bất biến Data View/Footer trong [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2 · **Medium** (chức năng phân trang vẫn dùng được; lỗi bố cục thấy rõ) |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.3 · [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-REWORK5-FOLLOWUP-DEV](./00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV.md) 0.1 · [TR-S13-001 **8.3 §22.4.1**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (QA retest Pass 2026-12-21) · [HANDOFF-S13-FOLLOWUP2-QA](./00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 |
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
| 1.0 | 2026-12-21 | `sdlc-qa` | **Verified — Done** | Retest follow-up 2 theo [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§22.4.1, ảnh §22.9.2): QA browser thật Dual-Mode trên bundle served md5 `0cea61c5…` == local — Pass; evidence mới 100% `08_testing/evidence/followup2-2026-12-21/`; không sửa code; xem §9. |

## 9. Kết quả QA retest (2026-12-21 — follow-up 2) — **Pass → Verified — Done**

- **Thời điểm/baseline:** 2026-12-21, branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree fix gói 1+2 chưa commit; 4 container healthy; tenant `qa-s22-demo`; md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad`; không reset DB/Redis/volume; QA không sửa code.
- **Nguồn:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — §22.4.1 (kết quả retest từng bug) và §22.9.2 (ảnh nhúng đầy đủ); evidence `08_testing/evidence/followup2-2026-12-21/` (149 ảnh mới 100%).
- **Expected:** giữ nguyên kỳ vọng §2 của bug này.
- **Actual:** Desktop 1440×1000: cụm trái `Tổng: …` x=278..491, cụm phải phân trang x=1263..1418, cùng hàng (gap 772); 840×700/911×433/900×450/860×440/800×420: `leftAtLeft=true`, `rightAtRight=true`, `sameRow=true` (gap 126–243); host `app-pagination` full-width (`block w-full min-w-0`). Mobile 390×844/390×420: footer wrap 2 dòng (trái trên, phải dưới) giống consumer chuẩn shared `app-pagination` (F07: core module-admin/sample-records trái x=22 dòng 1, phải x=22 dòng 2; catalog x=29; doctpl x=34) — không còn dồn 1 hàng bên trái; ghi nhận OBS-3 (không phải defect mới). 0 overflow, 0 console.error; consumer khác không hồi quy (F07 12 Pass / 3 Not Run).
- **Kết luận:** **Pass → Verified — Done** (Medium); QA không sửa code; không tự ký thay PM/khách hàng.

![BUG-781 — 1440×1000 — Danh mục kho: footer dàn trái–phải cùng hàng — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/1440x1000/01-warehouses-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/1440x1000/01-warehouses-footer.png)

*Hình 781.1 — 1440×1000 — Danh mục kho: footer dàn trái–phải cùng hàng.*

![BUG-781 — 840×700 — Hàng hóa lưu kho: footer trái–phải, trọn main — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/840x700/01-skus-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/840x700/01-skus-footer.png)

*Hình 781.2 — 840×700 — Hàng hóa lưu kho: footer trái–phải, trọn main.*

![BUG-781 — 390×844 — Tồn kho: footer 2 dòng (wrap shared app-pagination), trọn main — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x844/01-stock-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x844/01-stock-footer.png)

*Hình 781.3 — 390×844 — Tồn kho: footer 2 dòng (wrap shared app-pagination), trọn main.*

![BUG-781 — 390×844 — consumer chuẩn core module-admin: wrap 2 dòng giống inventory — ../08_testing/evidence/followup2-2026-12-21/f07-pagination-consumers/390x844/01-core-module-admin-footer.png](../08_testing/evidence/followup2-2026-12-21/f07-pagination-consumers/390x844/01-core-module-admin-footer.png)

*Hình 781.4 — 390×844 — consumer chuẩn core module-admin: wrap 2 dòng giống inventory.*

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (toàn bộ viewport, số đếm request, ảnh 149 mới); bug không còn mở.
- **Bổ sung 8.4 (2026-12-21, QA — chạy lại + chụp lại ảnh trên bundle cuối):** baseline bundle cuối `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7` (served == local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Ghi chú ảnh 8.4: các ảnh 390×844 `f02-table-footer/390x844/01-stock-footer.png`, `01-skus-footer.png` và `f07-pagination-consumers/390x844/01-core-module-admin-footer.png`, `01-doctpl-templates-footer.png` mà file này nhúng (cùng đường dẫn) đã được chụp lại trên bundle cuối ở trạng thái hợp lệ khác biệt (bảng cuộn 120px/70px, header sticky; doctpl lọc `scope=SYSTEM`) — footer vẫn trọn main/viewport, trái–phải/wrap đúng. Toàn bộ 157 ảnh evidence follow-up 2 ngày 2026-12-21 được chụp lại mới 100% trên bundle cuối (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt; **cross-dir md5 overlap = 0**; 157 PNG / 142 md5 duy nhất); xem [TR-S13-001 **8.4 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đã cập nhật/chụp lại) + §23 (addendum retest `BUG-786` + chụp lại ảnh).

- **Bổ sung 8.5 (2026-12-21, QA — regression trên bundle cuối):** baseline bundle cuối `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (served==local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Trên bundle cuối: footer Tồn kho 1440×1000 y 929..987 (h58), trái–phải `gap=772`, `footerInMain/Viewport=true`; 911×433 y 374..420 (h46), `gap=243`; 840×700 và các viewport khác trong matrix 28 màn × 5 viewport 0 clip/clipped/beyond; ảnh f08 17/18; xem [TR-S13-001 **8.5 §24**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§24.6 regression, §22.9.8 22 ảnh f08) + [TR-S13-001 **8.5 §22.9**](../08_testing/01_TR-S13-001_inventory_acceptance.md).
