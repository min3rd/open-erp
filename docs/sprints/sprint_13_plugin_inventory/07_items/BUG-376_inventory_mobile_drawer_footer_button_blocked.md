# [BUG-376] Mobile 390×844: nút Ghi nhận / Tạo nhập bù trong drawer bị lớp overlay chặn click

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-376 / Sprint 13 — rework 2 QA (2026-12-16) |
| Severity / trạng thái | **High** / **Verified/Done** (QA retest TR-S13-001 **4.3**: FL-03/04/06 mobile + desktop Pass, nút drawer bấm được; PM đối soát đóng item. Lịch sử: 4.1 Fail 14 bước, 4.2 mobile Pass nhưng FL-03 bước 08 Fail do harness) |
| Reporter / owner-agent | `sdlc-qa` / `sdlc-developer` |
| AC / dependency | AC-05 (nhập một phần + backorder), AC-18 (Drawer thao tác đầy đủ), AC-19 / `DES-UI-S13-001` 0.5 §11.5 (drawer padding/section, zIndex), §12.2 #6 |
| Input / baseline | HEAD `f5bbe582` + working tree rework 2; `.tmp/s13-rework2-browser-results.json`, `.tmp/s13-rework2-qa-fullrun.log`; ảnh `evidence/rework2-2026-12-16/FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png` |

## 1. Bước tái hiện

1. Mobile emulation `390×844`, mở `/receipts?size=100`, mở drawer phiếu `READY_TO_RECEIVE`, nhập `actual_qty`.
2. Bấm `#inventory-receipt-btn-receive` (Ghi nhận thực nhận).
3. Tương tự với phiếu backorder: `#inventory-receipt-row-view-detail-<id>` rồi `#inventory-receipt-btn-backorder`.

**Kỳ vọng:** click chạm vào nút → toast "Lưu thành công", drawer đóng, phiếu POSTED / phiếu `-BO` được tạo.

**Thực tế (Mobile):** Playwright chờ 30 s rồi Fail:
- `#inventory-receipt-btn-receive`: `<div class="fixed inset-y-0 w-full sm:w-auto max-w-full flex end-0 justify-end"> intercepts pointer events`.
- `#inventory-receipt-row-view-detail-<id>` và `#inventory-receipt-btn-backorder`: cùng dạng chặn; dẫn đến FL-03 mobile bước 05/06/07/08 Fail (4/8), trong khi desktop 8/8 Pass.

## 2. Phân tích

Lớp wrapper fixed full-width của drawer (`w-full sm:w-auto max-w-full`) nằm **trên** nội dung/footer của chính drawer trên mobile, hoặc có drawer/overlay thứ hai chưa đóng. Desktop (`sm:` trở lên) dùng `w-auto` nên không bị. Đây là lỗi tương tác thực trên mobile, không phải timeout do dữ liệu (cùng fixture desktop Pass ngay trước đó).

## 3. Bằng chứng

- Ảnh FL-03 mobile bước 03/04/05/06/08 trong `evidence/rework2-2026-12-16/` (nhúng TR 4.0): drawer mở, ô nhập có giá trị nhưng nút Ghi nhận không nhấn được.
- `.tmp/s13-rework2-browser-results.json`: FL-03/mobile/05,06,07,08 = `Fail`; `.tmp/s13-rework2-qa-fullrun.log` có call log đầy đủ dòng `intercepts pointer events`.
- Lần chạy lại FL-03 (`one fl03`) bị vô hiệu do fixture nằm ngoài trang đầu (`receipts total_items=136 > size=100`) — **không dùng làm bằng chứng**; số liệu trong TR lấy từ lần chạy toàn luồng đầu tiên.

## 4. Điều kiện Done

- Trên mobile, mọi nút trong drawer (Ghi nhận, Tạo nhập bù, Đóng) nhận click; không có overlay/fixed wrapper nào chặn pointer events; FL-03 desktop + mobile 8/8 Pass với ảnh/số đo mới trong TR canonical.

## 5. Triển khai Developer (2026-12-16, DES-UI 0.5 §11.10.4)

- `plugins/inventory/web/src/styles.css` (scope `.inventory-embed`, **không sửa `@shared`**): overlay root `app-drawer > div.fixed` và slide-over wrapper `.fixed.inset-y-0` → `pointer-events:none`; chỉ backdrop `.absolute.inset-0` và panel `[role='dialog']` → `pointer-events:auto`. Backdrop/đóng vẫn nhận click; zIndex 50 (detail/form) / 60 (audit) giữ nguyên; xếp chồng không Modal.
- `<div drawer-footer>` vẫn layout-only `flex items-center gap-2` — **KHÔNG** `bg-*`/`border-t`/`p-*` lồng (NGHIÊM CẤM #26).
- Kiểm chứng Dev: build EXIT 0; static check `drawer-footer-with-bg-or-border-or-p=0`, `drawer-pointer-events-none=1`; **QA FL-03 mobile 8/8 + `elementFromPoint`: Not Run** (retest `one fl03` cũ vô hiệu do fixture trang 2 — dùng số liệu lần chạy toàn luồng đầu theo BUG-376 §3).

## 6. QA retest TR-S13-001 4.1 (2026-12-16) — FAIL

- Chạy `flows` trên bundle mới: `:8088` `main.js` md5 `511eafbc01de971dc982fe2141950b77` = source; `styles.css` md5 `868bf206415dd1015371c09e7e3da8ba` = source; rule `.inventory-embed app-drawer>div.fixed,…{pointer-events:none}` và `.absolute.inset-0,…[role=dialog]{pointer-events:auto}` **hiện diện trong bundle served**.
- **Vẫn chặn 14 bước mobile** (`.tmp/s13-rework2-browser-results.json`, đọc full `actual`):
  - FL-03 mobile 05 (`#inventory-receipt-btn-receive`), 06 (`…-row-view-detail-…`), 08 (`#inventory-receipt-btn-backorder`): Playwright `locator.click: Timeout 30000ms exceeded` — `<div class="absolute inset-0 bg-neutral-950/40 backdrop-blur-[1px] transition-opacity"></div> … intercepts pointer events`; bước 06 còn báo `from <app-drawer width="w-screen max-w-xl"> subtree intercepts`.
  - FL-04 mobile 06/07/08 (`#inventory-issue-btn-pick`, `#inventory-issue-row-view-detail-…`), FL-06 mobile 03/04/06/07/08/09/10 (`#inventory-stocktake-btn-start/save-count/approve`, `…-row-view-detail-…`, `#inventory-stocktake-drawer-close`) — cùng dạng backdrop chặn.
  - `.tmp/s13-rework2-mobile-click.log` ghi `ok=false topId=DIV topCls=absolute inset-0 bg-neutral-950/40… timedOut=true` cho các tap bị chặn.
- Ảnh full-viewport nhúng TR 4.1: `FL-03-step-05/06/08-ghi-nhan|mo-drawer|tao-backorder-mobile.png`, `FL-04-step-06/07/08-…-mobile.png`, `FL-06-step-03/04/06/07/08/09/10-…-mobile.png`.
- Phân tích bổ sung (đã bị thay thế bởi §8): trước đây cho rằng backdrop `absolute inset-0` chặn pointer events. PM probe DOM đã bác bỏ giả thuyết này.
- Kết luận §7: **Fail**, giữ **In Review**; chặn DoD (High mở). QA retest lại trong cùng TR canonical sau khi sửa.

## 8. Rework 4 — nguyên nhân gốc thật và kiểm chứng Dev (2026-12-16, KHÔNG đổi status)

- PM probe `.tmp/s13-probe-drawer.mjs` (mobile `390×844`) chứng minh KHÔNG phải backdrop: `window.innerWidth=1047`, `document.documentElement.scrollWidth=1047`; drawer wrapper `x=0,w=1047`, panel `[role=dialog]` `x=657,w=390`, nút `#inventory-receipt-btn-receive` `rect=[682,241,125,40]` → `x+width=807>390` nằm ngoài màn hình thật. `scrollIntoViewIfNeeded` không đưa vào được nên click timeout; hit-test thấy backdrop chỉ là hệ quả. Cùng cơ chế cho FL-04/06 (drawer/row-action) và FL-02 mobile.
- Nguyên nhân: `.inventory-table-scroll table { width:max-content; min-width:100% }` (~1062px/9 cột) đẩy layout viewport mobile giãn ra vì chuỗi flex thiếu `min-width:0`. Sửa trong `plugins/inventory/web/src/styles.css`: `min-width:0; max-width:100%; width:100%` cho `.inventory-embed`, host `app-inventory-data-view`, `.inventory-table-scroll` + `contain:paint` trên vùng cuộn; giữ sticky thead/footer, `scroll-padding-top`, `min-height:30vh`, hitbox ≥40px, font 12px. Không sửa `@shared`/Core/script QA.
- Số đo trước → sau (`.tmp/s13-rework4-mobile-width-probe.log`): `innerWidth 1047→390`, `scrollWidth 1047→390`, nút `rect [682,241,125,40]→[25,241,125,40]`, `x+width 807→150`, `elementFromPoint` tại tâm nút = chính nút `BUTTON`; panel `x=657→0`.
- Kiểm chứng Dev khác: `.tmp/s13-rework4-regression-check.log` — sticky thead `Δ=1px`, bảng vẫn cuộn ngang bên trong (`clientWidth=374/scrollWidth=1063`), context menu mở được, `trial click` nút Ghi nhận = PASS. Build EXIT 0, i18n 338 key parity, artifact đóng gói và `:8088` serve bundle mới (chi tiết `.tmp/s13-rework4-deploy.log`).
- Giữ **In Review**; **QA retest FL-03/04/06 mobile trong TR canonical** (tăng version), Dev không tự PASS/Done.

## 9. QA retest TR-S13-001 4.2 (2026-12-16) — mobile buttons Pass; giữ In Review

- Chạy `fl01`+`flows` trên bundle CSS mới (`styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825` = source, chứa rule `contain:paint`/`min-width:0` sửa viewport mobile). **Các bước từng bị chặn giờ Pass trên mobile**: FL-03 05 (`Ghi nhận` → `voucher=PN-15B344A9 status=POSTED actual_qty=3`), 06 (mở drawer BO), 07 (nhập `actual_qty=2`); FL-04 06 (Pick → `READY_TO_DISPATCH actual_qty=2`), 07 (prefill), 08 (Ghi sổ → `POSTED`); FL-06 03–10 (Start/Đếm/Lưu/Review/Duyệt/SoD) — **10/10 Pass**.
- **DOM probe QA** `.tmp/s13-rework2-probe-376-42.log` (390×844): `innerWidth=390`, `documentElement.scrollWidth=390`, `overflow=0`; `#inventory-receipt-btn-receive` rect `[25,241,125,40]` (`x+w=150<390`), `document.elementFromPoint(tâm)` = chính nút (`topTag=BUTTON isSelf=true`), panel `[role=dialog]` `x=0`. PM probe 12:19 cùng kết quả. Nguyên nhân gốc 1047px đã hết; không còn overlay/fixed wrapper chặn click.
- FL-03 **mobile bước 08** vẫn Fail (`backorder voucher not created`) nhưng do script tìm `-BO` trong `/receipts?size=100` (tổng >100) — **không phải** nút bị chặn (click/toast/đóng drawer/đổi status gốc đều thành công). FL-03/04/05/06 **desktop** Fail do fixture pending bị consume ở 4.1 (không re-seed theo giao việc). Đây là test-data/harness, không regression CSS.
- Ảnh nhúng TR 4.2: `FL-03-step-05/06/07-*-mobile.png`, `FL-04-step-06/07/08-*-mobile.png`, `FL-06-step-03..10-*-mobile.png`; call log `.tmp/s13-rework2-mobile-click.log`.
- **Kết luận:** tiêu chí "nút mobile bấm được" (x<390, `elementFromPoint` là nút) có bằng chứng Pass thật → nhưng overall 4.2 vẫn Fail và FL-03 mobile 08 chưa Pass → QA **giữ In Review**, không tự Done; PM đối soát và quyết định đóng item. Severity **High** vẫn mở → chặn DoD. Chờ bản 4.3 (re-seed + `size` ổn định).

## 10. QA retest TR-S13-001 4.3 (2026-12-16) — Verified/Done

- Bundle/viewport fix không đổi (`styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825`); re-seed pending receipts mới (`PN-QA-DESK-CS-R084421`, `PN-QA-DESK-BO-R084421`, `PN-QA-MOB-CS-R084421`, `PN-QA-MOB-BO-R084421`). Harness: receipts list dùng slice `?size=200&status=READY_TO_RECEIVE` (tổng >260 dòng, default oldest-first), API tìm backorder trong DRAFT slice `?size=200`.
- **FL-03 desktop 8/8 + mobile 8/8 Pass**: Ghi nhận `status=POSTED actual_qty=7/3`; mở drawer BO, nhập `actual_qty=5/2`; Tạo nhập bù desktop `PN-84EC8717-BO:DRAFT:expected=3`, mobile `PN-B3D1A6CC-BO:DRAFT:expected=2`. **FL-04** desktop+mobile 8/8 Pass (Pick `READY_TO_DISPATCH`, Ghi sổ `POSTED`); **FL-06** desktop+mobile 20/20 Pass (Start/Đếm/Lưu/Review/Duyệt/SoD).
- `.tmp/s13-rework2-mobile-click.log`: mọi tap mobile `ok=true`, `timedOut=0`; DOM probe 4.2 (`innerWidth=scrollWidth=390`, nút `[25,241,125,40]`) vẫn đúng. Ảnh full-viewport nhúng TR 4.3 §4: `FL-03-step-05..08-*-mobile.png`, `FL-04-step-06/07/08-*-mobile.png`, `FL-06-step-03..10-*-mobile.png`.
- **Kết luận:** không còn overlay/viewport chặn click, mọi nút drawer chạm được → **Verified/Done**. QA ghi kết quả kiểm chứng, PM tự đóng item/gate; QA không ký thay PM.
