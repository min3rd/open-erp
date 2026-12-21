# [BUG-779] Core sample-records mobile có nhiều touch target <40px (nút Xuất dữ liệu 27px…) — vi phạm AC-06(c)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-779 / Bug Core web mobile — touch target (pre-existing, phát hiện trong phạm vi AC-06) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F06`) / đề xuất `sdlc-developer` (`sample-record-list.component.html` — nút/controls toolbar dùng `px-2 py-1 text-[11px]` không min-h-10) |
| AC / flow / mức | AC-S13-005-06(c), AC-S13-005-12(b) · flow `R5-F06` (s22) · **Medium** (pre-existing) |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080; tenant `qa-s22-demo`; seed sample-records 128 dòng; admin mobile emulation `390×844`. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-06(c) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

AC-S13-005-06(c) yêu cầu trên mobile `390×844` các màn nhóm bảng (gồm core `sample-record-list`) có touch target `>=40px`. Trên `/settings/sample-records` mobile, nhiều nút/control có chiều cao 27–28px (<40px), chủ yếu là nút toolbar (`Xuất dữ liệu`…) và các nút hàng/thao tác nhỏ dùng class `px-2 py-1 text-[11px]` không có `min-h-10`. Đây là lỗi có sẵn ở core (không thuộc diff Rework 5) nhưng nằm trong phạm vi kiểm AC-06 mobile.

## 2. Kỳ vọng (Expected)

- Mobile 390×844, `/settings/sample-records`: mọi touch target hiển thị (nút toolbar Xuất dữ liệu, nút thao tác dòng, phân trang, input/select lọc) có kích thước `>=40×40px`; `overflow=0`; không mất chức năng context menu/fallback mobile.
- Các màn core khác dùng chung pattern cũng đạt nếu trong phạm vi AC-06.

## 3. Thực tế (Actual)

`R5-F06` s22 (mobile `/settings/sample-records`, admin): probe ghi nhận `pageTouchUnder40` gồm nhiều phần tử, ví dụ:
- `{"id":"(no-id)","tag":"button","type":"button","cls":"px-2 py-1 text-[11px] rounded-control border border-default hover:bg-surface-mut","w":76,"h":27,"text":"Xuất dữ liệu"}`
- `{"id":"(no-id)","tag":"button","type":"button","cls":"px-2 py-1 text-[11px] bg-accent text-accent-contrast ...","w":?, "h":27, "text":"..."}`
- cùng các nút/control khác trong bảng (danh sách cắt trong `data`; `pageTouchUnder40` > 0).

## 4. Bước tái hiện

1. Đăng nhập admin mobile emulation `390×844` (isMobile+hasTouch).
2. Mở `/settings/sample-records`.
3. Đo `getBoundingClientRect()` các phần tử `button, a[href], [role=button], [role=tab], select, input...` hiển thị → nút "Xuất dữ liệu" và nhiều control khác cao 27–28px (<40px).
4. Đối chiếu AC-S13-005-06(c) → Fail.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F06` s22 (`pageTouchUnder40`).
- [`18-mobile-sample-records-footer.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png) — R5-F06/mobile/390×844 — màn sample-records mobile với toolbar/nút nhỏ.

![BUG-779 — R5-F06/mobile/390×844 — nút Xuất dữ liệu 27px trên sample-records mobile](../08_testing/evidence/rework5-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình — BUG-779 — R5-F06/mobile/390×844 — các nút toolbar sample-records mobile cao 27–28px (<40px).

## 6. Đề xuất xử lý & tiêu chí retest

- Bổ sung `min-h-10 min-w-10` (hoặc class shared) cho các nút/control sample-records mobile; giữ layout high-density nhưng vùng chạm đạt 40px; kiểm các nút có id ổn định khi sửa.
- Retest mobile 390×844 `/settings/sample-records` (sau khi BUG-771 sửa footer): `pageTouchUnder40=[]`, `overflow=0`, footer phân trang thấy và cuộn được, chức năng xuất dữ liệu/context menu vẫn hoạt động.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `sample-record-list.component.html` dùng nút/control `px-2 py-1 text-[11px]` / `px-1.5 py-0.5 text-[10px]` không có min-height nên trên mobile chỉ 27–28px.
- **Sửa:** thêm `max-sm:min-h-10 max-sm:min-w-10 max-sm:inline-flex max-sm:items-center max-sm:justify-center` cho toàn bộ nút/link trong `sample-record-list.component.html` (Xuất dữ liệu, Thêm, đóng lỗi/thành công, link tải export, xác nhận/hủy xóa, retry lookups/list, nút sửa/xóa từng dòng) + bổ sung ID ổn định (`settings-sample-records-sample-record-list-btn-*`/`link-export-download-*`); giữ layout high-density desktop (chỉ áp `max-sm`); context menu/row actions/export giữ nguyên handler.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** admin mobile `390×844` `/settings/sample-records`: `pageTouch.touchUnder40=[]`, `overflowPx=0`, `consoleErrors=[]`, bảng scroll được + footer visible trước/sau cuộn; các nút có `id` ổn định.
- **Chưa chạy trong smoke:** bấm thực tế Xuất dữ liệu (không tạo thêm export), mở context menu mobile (nút `⋮`/long-press), mở form drawer — handler không đổi; QA retest F06 s22 + chức năng export/context menu (AC-06(c), AC-12(b)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-779); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 thêm `max-sm:min-h-10 max-sm:min-w-10` — mobile sample-records 0 touch target <40px; `R5-F06` s22 (mobile 390×844), `R5-F06` s20–s21 (mobile inventory) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F06` s22 (mobile 390×844), `R5-F06` s20–s21 (mobile inventory).
- **Kết quả đo (actual):** F06 s22 `/settings/sample-records` mobile 390×844: `pageTouchUnder40=[]`, `overflowPx=0`, `scrollable=true`, footer 717–827 (vh 844), `consoleErrors=[]`; các nút/control toolbar/hàng/xác nhận/link export có ID ổn định; F06 s20 stock mobile `touchUnder40=[]`.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-779 — R5-F06/mobile/390×844 — sample-records mobile 0 touch <40px](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình 779.1 — BUG-779 — R5-F06/mobile/390×844 — sample-records mobile 0 touch <40px.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
