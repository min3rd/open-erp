# [BUG-769] Inventory nav 2 tầng thiếu `aria-current`/`aria-expanded`/`aria-controls` (binding vào input không tồn tại của `app-sharp-button`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-769 / Bug accessibility/UI (plugin inventory nav + shared `app-sharp-button`) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F01`) / đề xuất `sdlc-developer` (`plugins/inventory/web/src/app/components/inventory-nav.component.html`, `src/frontend/shared/components/sharp-button/sharp-button.component.ts`) |
| AC / flow / mức | AC-S13-005-01(a) · flow `R5-F01` (s1, s2) · **Medium** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080 (inventory md5 `a12284b5039699c5fe4dea0bd17ecb3f`); tenant `qa-s22-demo`; user V2 desktop 1440×1000. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-01(a) (mục active có `aria-current`/highlight không chỉ dựa vào màu; trạng thái mở nhóm) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [TASK-775](./TASK-775_inventory_tabs_navigation_grouping.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

AC-S13-005-01(a) yêu cầu điều hướng 2 tầng: mục active có `aria-current`/highlight không chỉ dựa vào màu; nhóm cấp 1 thể hiện trạng thái mở/đóng bằng `aria-expanded`/`aria-controls`. Trên DOM thực tế các thuộc tính ARIA này đều `null`.

## 2. Kỳ vọng (Expected)

- Nút nhóm 5 nhóm `#inventory-nav-group-btn-*`: có `aria-expanded="true|false"` phản ánh đúng nhóm đang mở và `aria-controls` trỏ tới vùng tab con.
- Tab active `#inventory-navbar-tab-*`: có `aria-current="page"` (hoặc `aria-selected` theo vai trò) để nhận biết cả bằng trợ năng, không chỉ class highlight.
- Nhóm không có mục trong quyền bị ẩn (đã Pass), desktop không vỡ dòng.

## 3. Thực tế (Actual)

- `R5-F01` s1 desktop `/settings/apps/inventory/home`: 5 nhóm cấp 1 hiển thị đúng (`groups=5 [Tổng quan | Danh mục | Chứng từ | Tồn & Báo cáo | Kiểm soát]`), nhưng `overviewExpanded=null; overviewControls=null`; tab active `inventory-navbar-tab-home` có `current=null`.
- `R5-F01` s2 bấm nhóm Danh mục: `catExpanded=null; catControls=null`; các tab con `inventory-navbar-tab-warehouses`, `-skus`… đều `current=null`.
- Nguyên nhân mã nguồn (đọc file): template `inventory-nav.component.html` bind `[ariaExpanded]`, `[ariaControls]`, `[ariaCurrent]` vào `<app-sharp-button>`, nhưng `app-sharp-button` chỉ khai báo các input `buttonId/ariaLabel/title/type/variant/size/shape/disabled/loading/fullWidth` — không có các input ARIA này và không forward nguyên văn xuống `<button>`; template cũng không set native attribute.

## 4. Bước tái hiện

1. Đăng nhập V2 desktop `1440×1000`, mở `/settings/apps/inventory/home`.
2. Kiểm attribute của `#inventory-nav-group-btn-*` (các nhóm) → `aria-expanded`, `aria-controls` đều không có.
3. Kiểm attribute của `#inventory-navbar-tab-home` → `aria-current` không có.
4. Bấm một nhóm (ví dụ `#inventory-nav-group-btn-catalog`), kiểm lại `aria-expanded`/`aria-controls` và `aria-current` của tab active → vẫn không có.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F01` s1/s2 (`overviewExpanded=null`, `overviewControls=null`, `current=null`).
- [`01-nav-5-groups-home.png`](../08_testing/evidence/rework5-2026-12-19/R5-F01/desktop/01-nav-5-groups-home.png) — R5-F01/desktop/1440×1000 — nav 5 nhóm, tab active chỉ phân biệt bằng highlight màu.
- [`02-nav-group-catalog-active.png`](../08_testing/evidence/rework5-2026-12-19/R5-F01/desktop/02-nav-group-catalog-active.png) — R5-F01/desktop/1440×1000 — nhóm Danh mục active, thiếu `aria-expanded`/`aria-controls`/`aria-current`.

![BUG-769 — R5-F01/desktop/1440×1000 — nav 5 nhóm, thiếu ARIA trạng thái](../08_testing/evidence/rework5-2026-12-19/R5-F01/desktop/01-nav-5-groups-home.png)

Hình — BUG-769 — R5-F01/desktop/1440×1000 — nav 2 tầng hiển thị đúng nhưng thiếu `aria-expanded`/`aria-controls`/`aria-current` trên DOM.

## 6. Đề xuất xử lý & tiêu chí retest

- Bổ sung native ARIA attributes (qua input chuyên biệt của `app-sharp-button` như `ariaExpanded`/`ariaControls`/`ariaCurrent` hoặc forward attr xuống đúng `<button>`, hoặc đặt trực tiếp trên phần tử native) cho nhóm và tab.
- Retest desktop + mobile: `#inventory-nav-group-btn-*` có `aria-expanded` đổi đúng khi mở/đóng nhóm, `aria-controls` trỏ vùng con; tab active có `aria-current="page"`; 0 `console.error`, không đổi route/ID.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `inventory-nav.component.html` bind `[ariaExpanded]`, `[ariaControls]`, `[ariaCurrent]` vào `app-sharp-button` nhưng component không khai báo input và không forward xuống native `<button>`.
- **Sửa:** `sharp-button.component.{ts,html}` thêm input `ariaExpanded` (`boolean|null`), `ariaControls`, `ariaCurrent` và bind `aria-expanded`/`aria-controls`/`aria-current` xuống đúng `<button>` native (không bind host); `inventory-nav.component.html` dùng bracket binding `[ariaControls]` cho group/tab/mobile menu. Desktop 5 nhóm, mobile accordion/ID/route giữ nguyên.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** V2 desktop `/settings/apps/inventory/home`: `#inventory-nav-group-btn-overview` có `aria-expanded="true"`, `aria-controls="inventory-navbar-items"`, `#inventory-navbar-tab-home` có `aria-current="page"`; bấm `#inventory-nav-group-btn-catalog` → catalog `aria-expanded="true"`/`aria-controls="inventory-navbar-items"`, overview `aria-expanded="false"`, `#inventory-navbar-tab-warehouses` `aria-current="page"`.
- **Chưa chạy trong smoke:** mobile accordion aria (đã có sẵn từ Rework 5, giữ nguyên) + bàn phím; QA retest desktop + mobile (AC-01(a)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-769); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 `app-sharp-button` forward `aria-expanded`/`aria-controls`/`aria-current` xuống native `<button>`; `R5-F01` s1–s2 (desktop V2 1440×1000), `R5-F01` s16 (mobile accordion) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F01` s1–s2 (desktop V2 1440×1000), `R5-F01` s16 (mobile accordion).
- **Kết quả đo (actual):** F01 s1: `groups=5`; `#inventory-nav-group-btn-overview` có `aria-expanded="true"` + `aria-controls="inventory-navbar-items"`; `#inventory-navbar-tab-home` có `aria-current="page"`; F01 s2: bấm nhóm Danh mục → catalog `aria-expanded="true"`/`aria-controls="inventory-navbar-items"`, `#inventory-navbar-tab-warehouses` `aria-current="page"`; F01 s16 mobile: `#inventory-navbar-mobile-group-toggle-catalog` `aria-expanded` đổi `true→false` cùng `aria-controls="inventory-navbar-mobile-group-body-catalog"` và body ẩn/hiện đúng; 0 lỗi bất biến.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-769 — R5-F01/desktop/1440×1000 — nav 5 nhóm, tab home aria-current=page](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F01/desktop/01-nav-5-groups-home.png)

Hình 769.1 — BUG-769 — R5-F01/desktop/1440×1000 — nav 5 nhóm, tab home aria-current=page.

![BUG-769 — R5-F01/desktop/1440×1000 — nhóm Danh mục aria-expanded=true, tab warehouses aria-current=page](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F01/desktop/02-nav-group-catalog-active.png)

Hình 769.2 — BUG-769 — R5-F01/desktop/1440×1000 — nhóm Danh mục aria-expanded=true, tab warehouses aria-current=page.

![BUG-769 — R5-F01/mobile/390×844 — accordion mobile aria-expanded/aria-controls](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F01/mobile/13-nav-mobile-accordion-aria.png)

Hình 769.3 — BUG-769 — R5-F01/mobile/390×844 — accordion mobile aria-expanded/aria-controls.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
