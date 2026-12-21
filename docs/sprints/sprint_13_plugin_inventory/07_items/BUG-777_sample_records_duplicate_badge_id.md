# [BUG-777] Core sample-records trùng ID badge `settings-sample-records-sample-record-list-badge-1` trên nhiều dòng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-777 / Bug Core web — duplicate stable ID (pre-existing, phát hiện trong phạm vi AC-12/AC-06) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F06`) / đề xuất `sdlc-developer` (`src/frontend/web/src/app/features/settings/sample-records/sample-record-list.component.html` dòng 90 — hardcode `[badgeId]="'settings-sample-records-sample-record-list-badge-1'"`) |
| AC / flow / mức | AC-S13-005-12(b) stable ID duy nhất, AC-S13-005-06(d) · flow `R5-F06` (s7) · **Medium** (pre-existing) |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080; tenant `qa-s22-demo`; seed sample-records 128 dòng (QA5); admin desktop 1440×1000. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-12(b), AC-S13-005-06(d) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Trang `/settings/sample-records` (128 dòng seed, 100 dòng/trang) render `<app-badge [badgeId]="'settings-sample-records-sample-record-list-badge-1'">` cho cột trạng thái mỗi dòng, nhưng `badgeId` là hằng số `...-1` thay vì gắn theo `r.id`/chỉ số dòng → 100 phần tử DOM dùng cùng một `id`, vi phạm Stable Element ID Invariant ("ID ổn định, duy nhất") và AC-12(b).

## 2. Kỳ vọng (Expected)

- Mỗi badge trạng thái dòng có `id` duy nhất ổn định theo dòng, ví dụ `settings-sample-records-sample-record-list-badge-<rowIdHoặcIndex>`; 0 `id` trùng trong DOM; không đổi ID tương tác khác.

## 3. Thực tế (Actual)

`R5-F06` s7 probe `/settings/sample-records` (desktop): `invariantIssues=dupIds=settings-sample-records-sample-record-list-badge-1` — tất cả dòng (100 dòng trang 1) dùng chung `id` này. Hằng số nằm trong template (đọc mã): `[badgeId]="'settings-sample-records-sample-record-list-badge-1'"`. Đây là lỗi có sẵn (dòng không đổi trong diff Rework 5), nhưng Rework 5 tăng mặc định lên 100 dòng/trang làm số bản ghi trùng tăng từ ~20 lên 100 và probe AC-06/12 phát hiện.

## 4. Bước tái hiện

1. Đăng nhập admin desktop 1440×1000, mở `/settings/sample-records` (có >1 bản ghi).
2. Chạy `[...document.querySelectorAll('[id]')]` đếm trùng → `settings-sample-records-sample-record-list-badge-1` xuất hiện nhiều lần (bằng số dòng hiển thị).
3. Kiểm `document.getElementById('...badge-1')` chỉ trả phần tử đầu tiên; script không chọn được badge dòng khác.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F06` s7 (`invariantIssues=dupIds=settings-sample-records-sample-record-list-badge-1`), probe `desktop:sample-records`.
- [`09-core-sample-records-before-scroll.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png) — R5-F06/desktop/1440×1000 — danh sách sample-records 100 dòng/trang có badge trạng thái trùng ID.

![BUG-777 — R5-F06/desktop/1440×1000 — badge trạng thái các dòng sample-records dùng chung một ID](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png)

Hình — BUG-777 — R5-F06/desktop/1440×1000 — cột trạng thái sample-records dùng `badge-1` cho mọi dòng.

## 6. Đề xuất xử lý & tiêu chí retest

- Tạo `badgeId` động theo dòng (`r.id` hoặc index ổn định) trong `sample-record-list.component.html`; giữ nguyên các ID bảng/pagination đã chuẩn.
- Retest desktop + mobile `/settings/sample-records`: 0 `id` trùng (probe `dupIds=[]`); 100 dòng trang 1 mỗi dòng badge id duy nhất; R5-F06/F07 các bước liên quan sample-records vẫn Pass (sau khi BUG-771 được sửa).

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `sample-record-list.component.html` hardcode `[badgeId]="'settings-sample-records-sample-record-list-badge-1'"` cho mọi dòng → 100 ID trùng.
- **Sửa:** template lấy `let-i="index"` và dùng `[badgeId]="'settings-sample-records-sample-record-list-badge-' + (r.id || i)"` (duy nhất theo bản ghi, fallback index dòng); giữ nguyên ID bảng/pagination và các ID tương tác khác; bổ sung ID ổn định cho nút toolbar/retry/confirm/row edit-delete trong cùng màn.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** desktop + mobile `/settings/sample-records` (100 dòng trang 1): `rows=100`, `badgeCount=100`, `badgeUnique=100`, `dup=[]` (0 ID trùng trong DOM).
- **Chưa chạy trong smoke:** trang 2 (bản ghi còn lại 28 dòng) sinh ID theo `r.id` nên hiển nhiên duy nhất; QA retest desktop + mobile (AC-12(b), AC-06(d)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-777); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 badge ID động theo `r.id || index` — 0 ID trùng trên 100 dòng; `R5-F06` s7 (desktop + mobile probe), `R5-F12` s3 (tổng hợp probe) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F06` s7 (desktop + mobile probe), `R5-F12` s3 (tổng hợp probe).
- **Kết quả đo (actual):** F06 s7 `/settings/sample-records` 100 dòng/trang: probe `dupIds=[]`, `invariantIssues=none`; probe `desktop:sample-records` `dupIds=[]`; F12 s3 `dupProbeFlows=[]`; source `sample-record-list.component.html` dùng `[badgeId]="'settings-sample-records-sample-record-list-badge-' + (r.id || i)"`.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-777 — R5-F06/desktop/1440×1000 — sample-records 100 dòng, badge ID duy nhất](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png)

Hình 777.1 — BUG-777 — R5-F06/desktop/1440×1000 — sample-records 100 dòng, badge ID duy nhất.

![BUG-777 — R5-F06/mobile/390×844 — sample-records mobile 0 ID trùng](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình 777.2 — BUG-777 — R5-F06/mobile/390×844 — sample-records mobile 0 ID trùng.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
