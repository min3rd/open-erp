# [BUG-768] V4 mobile: nút hành động nhanh chỉ cao 40px, không đạt 48px / không cao hơn nút `sm`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-768 / Bug UI mobile (plugin inventory — home V4 `action-first`) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F02`) / đề xuất `sdlc-developer` (`inventory-home-screen.component.*`, CSS `.inventory-embed app-sharp-button button` vs `.inventory-home-action-btn button`) |
| AC / flow / mức | AC-S13-005-02(b) · flow `R5-F02` (s10) · **Medium** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080 (inventory md5 `a12284b5039699c5fe4dea0bd17ecb3f`); tenant `qa-s22-demo`; user V4; mobile emulation `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-02(b) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [TASK-776](./TASK-776_inventory_role_based_home_layout.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Theo AC-S13-005-02(b) và DES-UI-S13-003, nhóm nút V4 (Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét) phải to và highlight (DES 48px), vùng chạm `>=40px` mobile và cao hơn nút `sm` hiện tại. Trên mobile thực tế các nút chỉ cao 40px — không phân biệt với nút `sm` và không đạt 48px.

## 2. Kỳ vọng (Expected)

- Mobile 390×844, V4 home variant `action-first`: các nút `#inventory-home-quick-receipt/-issue/-transfer/-stocktake/-search/-scan` có chiều cao `>= 48px` (theo DES) và cao hơn nút `sm`; giữ màu primary/accent, icon + nhãn, thứ tự khối quick > task > setup.
- Desktop 1440×1000: nút V4 giữ chiều cao lớn hiện tại (đã đo 56px), không hồi quy.

## 3. Thực tế (Actual)

`R5-F02` s10 (mobile 390×844): `variant=action-first; order=quick>task>setup; btnHeights={"inventory-home-quick-receipt":40,"inventory-home-quick-issue":40,"inventory-home-quick-transfer":40,"inventory-home-quick-stocktake":40,"inventory-home-quick-search":40,"inventory-home-quick-scan":40}` — tất cả 40px (DES 48px).

Nguyên nhân mã nguồn (đọc file, không sửa): CSS `.inventory-embed app-sharp-button button { min-height: 2.5rem; }` có specificity cao hơn `.inventory-home-action-btn button { min-height: 3rem; }`, nên override chiều cao nút V4 trên mobile; desktop đạt 56px (min-height 3.5rem) do breakpoint/utility khác.

## 4. Bước tái hiện

1. Đăng nhập user V4 trên mobile emulation `390×844` (isMobile+hasTouch).
2. Mở `/settings/apps/inventory/home`, đợi `[data-home-variant="action-first"]`.
3. Đo `getBoundingClientRect().height` của 6 nút `#inventory-home-quick-*` → tất cả 40px.
4. So sánh với tiêu chí AC-02(b)/DES 48px → Fail.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F02` s10 (`btnHeights`).
- [`05-home-v4-mobile.png`](../08_testing/evidence/rework5-2026-12-19/R5-F02/mobile/05-home-v4-mobile.png) — R5-F02/mobile/390×844 — V4 action-first, 6 nút nhanh đo 40px.

![BUG-768 — R5-F02/mobile/390×844 — nút V4 action-first đo 40px thay vì 48px](../08_testing/evidence/rework5-2026-12-19/R5-F02/mobile/05-home-v4-mobile.png)

Hình — BUG-768 — R5-F02/mobile/390×844 — home V4 `action-first`; các nút hành động nhanh đều 40px.

## 6. Đề xuất xử lý & tiêu chí retest

- Tăng specificity/điều chỉnh `.inventory-home-action-btn` (hoặc dùng class `min-h-12` với entity class không bị override) để nút V4 mobile đạt 48px; kiểm nút `sm` vẫn giữ chiều cao chuẩn.
- Retest mobile: 6 nút `#inventory-home-quick-*` `>=48px`, vẫn hiển thị đầy đủ icon/nhãn, không tràn `overflow=0`; desktop V4 giữ 56px và R5-F02 các bước V1–V3/fallback vẫn Pass.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** rule mobile `.inventory-embed app-sharp-button button { min-height: 2.5rem }` (specificity 0,1,2) thắng `.inventory-home-action-btn button { min-height: 3rem }` (0,1,1) nên 6 nút V4 bị ép 40px trên mobile.
- **Sửa:** `plugins/inventory/web/src/styles.css` thêm rule specificity cao hơn `.inventory-embed .inventory-home-action-btn button { min-height: 3rem }` (48px mobile) và `@media (min-width:1024px)` `3.5rem` (56px desktop); không đổi kích thước nút `sm` khác; `inventory-home-screen.component.html` giữ nguyên ID/thứ tự/highlight.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** V4 mobile `390×844` `/settings/apps/inventory/home` `data-home-variant="action-first"`: 6 nút `#inventory-home-quick-{receipt,issue,transfer,stocktake,search,scan}` đều **48px** (trước 40px); `overflowPx=0`; `pluginTouchUnder40=[]`.
- **Chưa đo lại desktop 56px trong smoke** (rule media `>=1024px` `3.5rem`, không đổi ngoài specificity; QA retest desktop V4 + nút `sm` để xác nhận).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-768); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 CSS specificity nút V4 action-first đạt 48px mobile / 56px desktop; `R5-F02` s10 (mobile V4 390×844), `R5-F02` s1 (desktop V4 1440×1000) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F02` s10 (mobile V4 390×844), `R5-F02` s1 (desktop V4 1440×1000).
- **Kết quả đo (actual):** Mobile 390×844: `data-home-variant="action-first"`, `order=quick>task>setup`; `btnHeights={receipt:48, issue:48, transfer:48, stocktake:48, search:48, scan:48}`, `smBtnH=40` (nút sm vẫn 40px), `overflowPx=0`, `touchUnder40=0`, `invariantIssues=none`. Desktop 1440×1000 (F02 s1): 6 nút `inventory-home-quick-*` đều 56px, `orderIds=[quick, scan, task, setup]`.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-768 — R5-F02/mobile/390×844 — V4 action-first, 6 nút nhanh 48px](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F02/mobile/05-home-v4-mobile.png)

Hình 768.1 — BUG-768 — R5-F02/mobile/390×844 — V4 action-first, 6 nút nhanh 48px.

![BUG-768 — R5-F02/desktop/1440×1000 — V4 desktop giữ 56px](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F02/desktop/01-home-v4-action-first.png)

Hình 768.2 — BUG-768 — R5-F02/desktop/1440×1000 — V4 desktop giữ 56px.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
