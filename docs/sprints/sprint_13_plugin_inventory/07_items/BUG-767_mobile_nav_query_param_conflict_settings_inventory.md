# [BUG-767] Mobile `?nav=1` xung đột giữa settings off-canvas và inventory mobile nav (mở đồng thời 2 panel, đóng settings còn kẹt panel inventory)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-767 / Bug UI/mobile navigation (Core settings layout + plugin inventory nav) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **High** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F01`/`R5-F11`) / đề xuất `sdlc-developer` (`settings-layout.component.ts` `mobileNavOpen` + `plugins/inventory/web/src/app/components/inventory-nav.component.ts` `syncNavFromUrl`) |
| AC / flow / mức | AC-S13-005-01(c), AC-S13-005-11(d) · flow `R5-F01` (s12/s13/s14), `R5-F11` (s11) · **High** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; 4 container healthy (`openerp-web` :8080 md5 inventory `a12284b5039699c5fe4dea0bd17ecb3f`, `openerp-backend` :8088 Flyway V12.13.0, `openerp-postgres-primary` :5432, `openerp-redis` :6379); tenant QA `qa-s22-demo`; mobile emulation `390×844` (isMobile+hasTouch). · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-01(c) + AC-S13-005-11(d) (điều kiện 0 High mở) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Settings layout mới đọc `?nav=1` để mở off-canvas `#settings-mobile-nav-panel` (`settings-layout.component.ts` — `mobileNavOpen = queryParams.get('nav') === '1'`). Plugin inventory mobile nav cũng đọc cùng query param `?nav=1` (`inventory-nav.component.ts` — `syncNavFromUrl()` trên `NavigationEnd`, mở `#inventory-navbar-mobile-panel`). Trên route plugin `/settings/apps/inventory/*`, cả hai panel cùng phản ứng với một query param duy nhất nên mở chồng lên nhau; đóng một panel không đóng panel kia.

## 2. Kỳ vọng (Expected)

- Trên `/settings/apps/inventory/home` (mobile 390×844): bấm `#inventory-navbar-btn-mobile-menu` chỉ mở panel inventory (`#inventory-navbar-mobile-panel`), không mở `#settings-mobile-nav-panel`; panel inventory thao tác được (không bị overlay che), đóng bằng Esc/backdrop/chọn mục/F5 đúng.
- Bấm `#settings-mobile-nav-btn` chỉ mở `#settings-mobile-nav-panel`; đóng panel settings xóa `?nav=1` và không để panel inventory kẹt mở (AC-S13-005-11(d): không xung đột `inventory nav`; AC-S13-005-01(c): chọn mục/backdrop/Esc đóng panel và điều hướng đúng).
- Một chủ sở hữu query param hoặc hai tham số tách biệt; trạng thái URL F5/Back/Forward nhất quán.

## 3. Thực tế (Actual)

- `R5-F01` s12 (mobile): bấm `#inventory-navbar-btn-mobile-menu` trên `/settings/apps/inventory/home` → URL `?nav=1`; `#inventory-navbar-mobile-panel` visible (`rect x=8 y=101 w=320 h=844`, z=50) **và** `#settings-mobile-nav-panel` visible (`rect x=0 y=0 w=390 h=844`), phần tử tại `(150,300)` thuộc settings drawer (overlay che panel inventory, nút đóng plugin không bấm được).
- `R5-F01` s13: đóng settings panel bằng `#settings-mobile-nav-panel-close` → URL mất `?nav=1` nhưng `closedClean=false` (panel inventory vẫn mở/kẹt đến khi đóng thủ công/F5).
- `R5-F01` s14 và `R5-F11` s11: mở `/settings/apps/inventory/home` (inventory panel đang đóng), bấm `#settings-mobile-nav-btn` → cả `inventoryPanel=true` và `settingsPanel=true`, URL `?nav=1`.

## 4. Bước tái hiện

1. Đăng nhập V2 mobile emulation `390×844`, mở `/settings/apps/inventory/home`.
2. Bấm `#inventory-navbar-btn-mobile-menu` → quan sát URL `?nav=1` và cả hai panel `#inventory-navbar-mobile-panel` + `#settings-mobile-nav-panel` cùng hiển thị; kiểm `elementFromPoint(150,300)`.
3. Đóng settings panel bằng `#settings-mobile-nav-panel-close` → panel inventory vẫn mở dù URL đã hết `?nav=1`.
4. Mở lại trang (panel inventory đóng), bấm `#settings-mobile-nav-btn` → cả hai panel cùng mở.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F01` s12/s13/s14, `R5-F11` s11 (`settingsPanel=true`, `inventoryPanel=true`).
- Ảnh (Desktop/Mobile full viewport):
  - [`11-nav-mobile-conflict-settings-drawer-overlay.png`](../08_testing/evidence/rework5-2026-12-19/R5-F01/mobile/11-nav-mobile-conflict-settings-drawer-overlay.png) — R5-F01/mobile/390×844 — settings drawer phủ lên inventory panel khi cùng `?nav=1`.
  - [`12-nav-mobile-settings-btn-opens-both-panels.png`](../08_testing/evidence/rework5-2026-12-19/R5-F01/mobile/12-nav-mobile-settings-btn-opens-both-panels.png) — R5-F01/mobile/390×844 — bấm nút settings mở cả hai panel.
  - [`06-inventory-route-settings-btn-opens-both-panels.png`](../08_testing/evidence/rework5-2026-12-19/R5-F11/mobile/06-inventory-route-settings-btn-opens-both-panels.png) — R5-F11/mobile/390×844 — tái hiện độc lập trên route inventory.

![BUG-767 — R5-F01/mobile/390×844 — hai panel cùng mở do dùng chung ?nav=1](../08_testing/evidence/rework5-2026-12-19/R5-F01/mobile/11-nav-mobile-conflict-settings-drawer-overlay.png)

Hình — BUG-767 — R5-F01/mobile/390×844 — settings off-canvas phủ lên inventory mobile panel khi cả hai cùng đọc `?nav=1`.

## 6. Đề xuất xử lý & tiêu chí retest

- Tách tham số/ownership: settings dùng `?nav=1` (hoặc `?settingsNav=1`) và plugin chỉ phản ứng khi route plugin active với param riêng, hoặc settings layout bỏ qua/không mở khi plugin tự xử lý; đồng bộ đóng/mở theo query và `NavigationEnd`; thêm test URL F5/Back/Forward.
- Retest: mobile 390×844 trên `/settings/apps/inventory/home` — nút inventory chỉ mở panel inventory, nút settings chỉ mở panel settings, đóng panel này không để panel kia kẹt; các bước F01 s12–s14, F11 s11 Pass; desktop 1440×1000 không hồi quy.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `settings-layout.component.ts` (`mobileNavOpen = queryParams.get('nav') === '1'`) và `inventory-nav.component.ts` (`syncNavFromUrl` đọc `?nav=1`) cùng phản ứng trên route plugin `/settings/apps/inventory/*` → mở chồng 2 panel; đóng settings xóa `?nav=1` không đóng được state panel inventory.
- **Sửa:** `settings-layout.component.{ts,html}` thêm `currentPath` + ownership query param: route thường giữ `?nav=1` (F11 s2), route `/settings/apps/:moduleKey/**` dùng `?settingsNav=1`; `openMobileNav()` trên route plugin set `{settingsNav:'1', nav:null}`; `closeMobileNav()` xóa cả `nav` và `settingsNav`; `platform-layout.component.{ts,html}` áp cùng quy tắc cho `/platform/apps/:moduleKey/**` (`?platformNav=1`, route thường giữ `?nav=1`). `inventory-nav.component.ts` giữ `?nav=1` khi mở và thêm `settingsNav:null` để đóng/rời settings nav; `syncNavFromUrl` vẫn chỉ đọc `nav=1`. F5/Back/Forward suy từ query params.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`, 19/19 PASS — không ghi vào evidence QA):** mobile V2 `/settings/apps/inventory/home`: bấm `#inventory-navbar-btn-mobile-menu` → URL `?nav=1`, chỉ `#inventory-navbar-mobile-panel` mở (`settingsPanel=false`), đóng X → cả hai đóng + URL sạch; bấm `#settings-mobile-nav-btn` → URL `?settingsNav=1`, chỉ `#settings-mobile-nav-panel` mở (`inventoryPanel=false`), đóng X → sạch (`settingsNav` bị xóa); mobile admin `/settings/roles?nav=1` F5 vẫn mở panel settings.
- **Chưa chạy trong smoke:** Back/Forward trình duyệt nhiều bước và desktop regression (giữ nguyên hành vi cũ; F11 desktop Pass trước đây); chờ QA retest Dual-Mode (F01 s12–s14, F11 s11, AC-01(c)/AC-11(d)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-767); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 ownership `?nav=1`/`?settingsNav=1` — mobile inventory panel và settings off-canvas tách quyền trên route plugin; `R5-F01` s12–s15 (mobile 390×844 V4 trên `/settings/apps/inventory/home`), `R5-F11` s11–s13 (mobile V2 cùng route), `R5-F11` s6–s8 (route thường `/settings/roles`) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F01` s12–s15 (mobile 390×844 V4 trên `/settings/apps/inventory/home`), `R5-F11` s11–s13 (mobile V2 cùng route), `R5-F11` s6–s8 (route thường `/settings/roles`).
- **Kết quả đo (actual):** F01 s12: URL `?nav=1`, chỉ `#inventory-navbar-mobile-panel` mở (`settingsPanel=false`), nút menu `aria-expanded="true"`/`aria-controls="inventory-navbar-mobile-panel"`, click X plugin được; F01 s13: đóng X → `closedClean=true`, URL sạch; F01 s14: bấm `#settings-mobile-nav-btn` → chỉ `#settings-mobile-nav-panel` mở (`inventoryPanel=false`), URL `?settingsNav=1` không có `nav=1`; F01 s15: đóng settings → cả hai panel đóng, URL sạch; F11 s11: `{url:"/settings/apps/inventory/home?settingsNav=1", settingsPanel:true, inventoryPanel:false, setNavId:"settings-layout-nav-mobile"}`; F11 s13: inventory `{url:"...?nav=1", settingsPanel:false, inventoryPanel:true}`, F5 giữ panel, Escape xóa `nav`; F11 s6–s8: route thường `/settings/roles` vẫn `?nav=1`, F5/Back/Forward Pass.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-767 — R5-F01/mobile/390×844 — chỉ panel inventory mở với ?nav=1](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F01/mobile/11-nav-mobile-inventory-panel-only.png)

Hình 767.1 — BUG-767 — R5-F01/mobile/390×844 — chỉ panel inventory mở với ?nav=1.

![BUG-767 — R5-F01/mobile/390×844 — nút settings chỉ mở settings off-canvas với ?settingsNav=1](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F01/mobile/12-nav-mobile-settings-btn-settings-only.png)

Hình 767.2 — BUG-767 — R5-F01/mobile/390×844 — nút settings chỉ mở settings off-canvas với ?settingsNav=1.

![BUG-767 — R5-F11/mobile/390×844 — route plugin inventory: settings chỉ ?settingsNav=1](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/06-inventory-route-settings-btn-settings-only.png)

Hình 767.3 — BUG-767 — R5-F11/mobile/390×844 — route plugin inventory: settings chỉ ?settingsNav=1.

![BUG-767 — R5-F11/mobile/390×844 — route plugin inventory: inventory chỉ ?nav=1](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F11/mobile/07-inventory-route-inventory-btn-inventory-only.png)

Hình 767.4 — BUG-767 — R5-F11/mobile/390×844 — route plugin inventory: inventory chỉ ?nav=1.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
