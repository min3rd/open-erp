# [BUG-377] Mobile: nhãn filter/plugin-owned 15px không có `#id`, nút 16px thay vì 12px

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-377 / Sprint 13 — rework 2 QA (2026-12-16) |
| Severity / trạng thái | **Medium** / **Deferred (Medium) — rollover backlog** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-qa` / `sdlc-developer` |
| AC / dependency | AC-18, AC-19 (Stable Element ID Invariant, i18n); `DES-UI-S13-001` 0.5 §11.4, §12.2 #4/#7 · liên quan BUG-371 (chưa đóng hết) |
| Input / baseline | HEAD `f5bbe582` + working tree rework 2; `.tmp/s13-rework2-visual-metrics.json` (FL-13), `.tmp/s13-rework2-browser-results.json` FL-13/mobile/04 |

## 1. Số đo

| Chỉ số | Desktop | Mobile 390×844 | Kỳ vọng |
| :--- | :--- | :--- | :--- |
| `touchTargets.under40Count` (plugin-owned, `#inventory-root`) | 51/141 (bỏ qua: high-density desktop, hitbox 36px là có chủ đích) | **2** (`LABEL` 46×15 "Tìm kiếm", `LABEL` 20/50×15 "Kho"/"Trạng thái") | 0 phần tử plugin-owned dưới 40px |
| `untaggedCount` | — | **3** (nhãn "Tìm kiếm", "Trạng thái", "Số dòng/trang 20/50/100/200") | Mọi phần tử tương tác/label có `#id` ổn định `<plugin>-<screen>-<element>` |
| `fonts.button.fontSize` | 12px / line-height 16px | **16px / line-height 24px** | 12px cả 2 mode; chỉ phình hitbox trên mobile |

## 2. Bước tái hiện / thực tế

1. Chạy FL-13 (`inventory-rework2-browser.mjs flows` hoặc `one fl13`) ở Mobile 390×844, mở `/warehouses?size=100`.
2. Bước `visual-tabstrip-safearea` **Fail**: `touchUnder40=2`.
3. Đọc `screens["mobile-warehouses"].touchTargets` và `.fonts.button` trong `visual-metrics.json`.

**Kỳ vọng:** nhãn filter là control plugin-owned phải có `id` dạng `inventory-<screen>-filter-<key>-label` và hitbox ≥40px; font chữ nút 12px theo token high-density (DES-UI §11.4 / §12.2 #4).

**Thực tế:** 2 nhãn 15px không có id; 3 phần tử không id; nút mobile 16px (desktop 12px). Safe-area CSS rule hiện diện 4 lần — phần này đạt, không khiếu nại.

## 3. Bằng chứng

- `.tmp/s13-rework2-visual-metrics.json` → `screens["mobile-warehouses"].touchTargets`, `.fonts`, `screens["mobile-stock"].touchTargets`.
- Ảnh `evidence/rework2-2026-12-16/FL-13-step-04-visual-tabstrip-safearea-mobile.png` (nhúng TR 4.0).

## 4. Ghi chú về FL-13 desktop

FL-13 **desktop** bước 04 cũng Fail với `touchUnder40=51`. Đây là **lỗi assertion của script QA**: tiêu chí ≥40px chỉ áp dụng mobile (TP-S13-001 3.0 §3 dòng 7; DES-UI §12.2 #3), desktop high-density 36px là thiết kế có chủ đích. Không tạo defect sản phẩm cho trường hợp desktop; QA ghi rõ trong TR và không tự sửa `scripts/qa/**` (ngoài write scope).

## 5. Điều kiện Done

- Mobile: `under40Count=0`, `untaggedCount=0` cho phần plugin-owned, `fonts.button.fontSize=12px`; QA retest FL-13 mobile bước 04 Pass với số đo/ảnh mới trong TR canonical.

## 6. Triển khai Developer (2026-12-16, DES-UI 0.5 §11.10.5)

- `inventory-data-view.component.html`: mọi filter (select/toggle/input) có `<label>` plugin-owned với ID ổn định `inventory-<prefix>-filter-<key>-label` + `for` trỏ tới control (`inputId`/`buttonId`); wrapper đổi từ `-label` sang `-field` để tránh trùng ID; bỏ `[label]` của shared control (shared vẫn giữ inputId, không truyền input tên `id`). Nhãn qua `filter.labelKey | translate`, Zero-Emoji.
- `inventory-data-view.component.ts`: `afterRenderEffect` gắn ID `inventory-<prefix>-pagination-size-label` + class hitbox cho `<label>` duy nhất do shared `app-pagination` render (không sửa `@shared`).
- `styles.css`: mobile `.inventory-filter-label` `min-height:2.5rem` (hitbox ≥40px); font nút/input giữ `0.75rem` = 12px ở **cả 2 chế độ**, chỉ phình hitbox. **Desktop `under40Count=51` KHÔNG sửa** — high-density 36px có chủ đích; QA sửa assertion riêng (PM giao), Architect/Dev không đụng `scripts/qa/**`.
- Kiểm chứng Dev: build EXIT 0; static check `filter-label-id-in-template=3`, `drawer-footer-with-bg-or-border-or-p=0`; **QA FL-13 mobile step 04 số đo thực: Not Run**. Nếu `fonts.button` vẫn đo 16px, kiểm tra đó có phải nút Core ("Thu gọn menu") — C1, ngoài scope plugin (ghi dependency).

## 7. QA retest TR-S13-001 4.1 (2026-12-16) — Partial

- FL-13 mobile step 04 (`visual-tabstrip-safearea`) **Pass** (trước Fail `touchUnder40=2`). Số đo `.tmp/s13-rework2-visual-metrics.json`: `screens["mobile-warehouses"].touchTargets.under40Count=**0**`, `untaggedCount=**0**`; `screens["mobile-stock"]` cùng `0/0`. 3 nhãn filter có `#id` dạng `inventory-<screen>-filter-<key>-label`; desktop `under40Count=66/128` ghi `N/A — high-density 36px có chủ đích` (không tính defect, assertion script đã đúng).
- `fonts.button`: desktop **12px/16px**, mobile **vẫn 16px/24px** (cả `mobile-stock` và `mobile-warehouses`). Script metric lấy `firstVisible('button')` trên **toàn document**, không phải plugin-owned; theo HANDOFF-S13-REWORK3 §3 khả năng cao là nút Core "Thu gọn menu" (C1, 16px), plugin-owned button đã 12px ở cả 2 mode theo static check Dev.
- **Không định danh được nút 16px trong gói này**: 2 lần DOM probe qua Playwright đều treo ở `chromium.launch`/load (đã terminate process, exitCode 1/kill), không có bằng chứng DOM để khẳng định. Ghi **Partial**, không tự Pass cho tiêu chí font.
- Ảnh nhúng TR 4.1: `FL-13-step-04-visual-tabstrip-safearea-{desktop,mobile}.png`.
- Kết luận: phần `#id`/hitbox đạt; phần font chưa Verify → giữ **In Review**. Đề xuất PM/Core owner định danh nút first-visible hoặc giao script owner đo riêng plugin-owned button (`#inventory-root button`) rồi retest FL-13 trong cùng TR.

## 8. QA retest TR-S13-001 4.2 (2026-12-16) — ID/hitbox Pass, font vẫn Partial

- FL-13 **mobile** bước 04 lại **Pass**: `.tmp/s13-rework2-visual-metrics.json` `screens["mobile-warehouses"].touchTargets.under40Count=0`, `untaggedCount=0`; `screens["mobile-stock"]` cùng `0/0`; 3 nhãn filter có `#id` dạng `inventory-<screen>-filter-<key>-label`. Desktop `touchCriterion.result="N/A — high-density 36px có chủ đích"` (assertion đúng, không tính defect).
- `fonts.button.fontSize` mobile **vẫn 16px/24px** tại `firstVisible('button')` toàn document — đây là nút Core "Thu gọn menu" (C1, ngoài write scope plugin, theo HANDOFF-S13-REWORK3 §3). Plugin-owned button 12px ở cả 2 mode theo static check Dev; QA **không định danh được bằng DOM probe riêng** trong gói này (script metric lấy first-visible toàn document, không đổi theo write scope).
- FL-13 mobile 01/02/03/05 đều Pass (scroll/sticky/resize/strategy); `consoleErrors.mobile=[]`. Ảnh nhúng TR 4.2: `FL-13-step-04-visual-tabstrip-safearea-{desktop,mobile}.png`.
- **Kết luận:** giữ **In Review / Partial** — ID + hitbox có bằng chứng Pass, phần font 12px chưa Verify do nút Core C1. Severity **Medium**; không chặn DoD một mình nhưng không tự Done. Đề xuất PM giao Core/shared owner hoặc script owner đo `#inventory-root button` trong bản 4.3.

## 9. QA retest TR-S13-001 4.3 (2026-12-16) — vẫn Partial/C1

- FL-13 **mobile** bước 04 (`visual-tabstrip-safearea`) **Pass**; `.tmp/s13-rework2-visual-metrics.json`: `screens['mobile-stock'].touchTargets.under40Count=0 untaggedCount=0` (128 phần tử plugin-owned), `mobile-warehouses` `0/0` (82 phần tử); 3 nhãn filter `#id` dạng `inventory-<screen>-filter-<key>-label`; desktop `touchCriterion.result='N/A — high-density 36px có chủ đích'`.
- `fonts.button.fontSize` vẫn **16px/24px** trên mobile và **12px/16px** trên desktop tại `firstVisible('button')` toàn document — nút Core "Thu gọn menu" (C1, ngoài write scope plugin). Plugin-owned button 12px ở cả 2 mode theo static check Dev; metric script lấy first-visible toàn document, QA **không đổi script metric** ngoài write scope này.
- Ảnh nhúng TR 4.3: `FL-13-step-04-visual-tabstrip-safearea-{desktop,mobile}.png`; truy vết §2.1 AC-19 (Partial) và §5.2.
- **Kết luận:** giữ **In Review / Partial** đúng yêu cầu — ID/hitbox Pass, phần font chỉ còn nút Core C1. Severity **Medium**; không tự Done, không ký thay PM. Đề xuất PM giao Core/shared owner định danh/đo riêng `#inventory-root button` nếu muốn đóng hoàn toàn.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Deferred (Medium) — rollover backlog. Rollover Sprint 13 review: phần plugin-owned đạt (`under40Count=0`, `untaggedCount=0`, label có `#id`); còn font nút Core "Thu gọn menu" 16px (C1) — owner Core/shared UI; đích backlog follow-up 6/backlog; không chặn DoD.
