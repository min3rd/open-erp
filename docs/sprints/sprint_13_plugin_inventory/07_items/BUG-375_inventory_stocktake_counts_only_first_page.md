# [BUG-375] Kiểm kê mù: UI chỉ tải 20/36 dòng, lưu đếm ghi 0 cho các dòng còn lại

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-375 / Sprint 13 — rework 2 QA (2026-12-16) |
| Severity / trạng thái | **High** / **Verified/Done** (QA retest TR-S13-001 **4.3**: FL-06 desktop+mobile 03–10 Pass, 37/37 dòng, blind giữ nguyên; PM đối soát đóng item. Lịch sử: 4.1 desktop Verify/mobile Fail, 4.2 mobile Verify/desktop stale fixture) |
| Reporter / owner-agent | `sdlc-qa` / `sdlc-developer` |
| AC / dependency | AC-11 (blind count → gain/loss đúng), AC-18 (bảng phân trang/đủ dữ liệu), AC-20 / `DES-API-S13-001` 0.4 (`GET /stocktakes/{id}/lines` phân trang), `DES-UI-S13-001` 0.5 |
| Input / baseline | HEAD `f5bbe582` + working tree rework 2; seed rework 2 bổ sung 32 receipt → 38 dòng tồn → phiên kiểm kê có **36 dòng**; `.tmp/s13-rework2-browser-results.json`, `.tmp/s13-rework2-qa-fullrun.log` |

## 1. Bước tái hiện

1. Seed đủ ≥30 dòng tồn (để FL-13 có dữ liệu cuộn) rồi tạo phiên kiểm kê mù `FULL` tại KHO-HCM.
2. Vào `/stocktakes`, start phiên, mở drawer, nhập số đếm cho **mọi dòng đang hiển thị**, bấm Lưu số đếm.
3. Gọi `GET /stocktakes/{id}/lines?size=50` đối chiếu `counted_qty`.

**Kỳ vọng:** mọi dòng kiểm kê đều có thể nhập/lưu (có phân trang hoặc `pageThrough`), `counted_qty` khớp những gì người dùng đã nhập; chứng từ `STOCKTAKE_GAIN/LOSS` sinh đúng.

**Thực tế:**
- Desktop FL-06 bước 06: `saved counted=0,0,...,500×20` — **16 dòng đầu = 0**, 20 dòng sau = 500.
- Mobile FL-06 bước 06: `501×14, 0×20, 501×...` — một nhóm dòng vẫn = 0.
- API trả 36 dòng, UI chỉ render 20 ô `#inventory-stocktake-count-input-<id>`.

## 2. Nguyên nhân (đối chiếu code)

- `inventory-list-screen.component.ts:555` gọi `this.api.stocktakeLines(id)` **không truyền `size`** → API trả trang mặc định 20; `@for (line of detailLines(); ...)` ở `inventory-list-screen.component.html:238` chỉ render 20 dòng, drawer không có phân trang.
- `submitCount()` (`:871-877`) map **chỉ `detailLines()`** → 16 dòng còn lại gửi/ghi mặc định 0 (hoặc bị bỏ sót), làm lệch gain/loss.

## 3. Bằng chứng

- Ảnh `evidence/rework2-2026-12-16/FL-06-step-05-nhap-so-dem-{desktop,mobile}.png`, `FL-06-step-06-luu-so-dem-{desktop,mobile}.png` (nhúng TR 4.0).
- `.tmp/s13-rework2-browser-results.json`: FL-06/desktop/06 và FL-06/mobile/06 = `Fail`.
- Truy vấn đọc `GET /stocktakes/{id}/lines?size=50` trong script FL-06 (`apiLines`) trả 36 dòng.

## 4. Điều kiện Done

- Drawer kiểm kê hiển thị/cho phép nhập **toàn bộ** dòng (dùng `pageThrough` hoặc `size` đủ lớn có phân trang, đồng bộ URL theo AC-18).
- Lưu đếm ghi đúng `counted_qty` của mọi dòng; QA retest FL-06 desktop+mobile Pass với 36 dòng trong TR canonical; không tạo item trùng với BUG-358/364.

## 6. Triển khai Developer (2026-12-16, DES-UI 0.5 §11.10.3)

- `inventory-list-screen.component.ts`: thay `stocktakeLines(id)` (mặc định 20 dòng) bằng `loadAllStocktakeLines()` — gọi `stocktakeLines(id, { page, size })` tuần tự từ `page=0`, lặp đến hết `total_pages` (và đối chiếu `total_items`), gom **mọi** dòng vào `detailLines()`. Không fix cứng `size=100` rồi chỉ đọc trang 1 (NGHIÊM CẤM #25); `detailLineSize` = `computed` đọc `?lineSize=` (mặc định 20, clamp 1..100), `ensureStocktakeLineParams()` ghi `lineSize`/`linePage=0` lên URL (`replaceUrl`) để F5/Back/Forward khôi phục cùng hợp đồng nạp; `detailKey` effect nhạy với `lineSize`.
- `submitCount()` giữ nguyên map `detailLines()` → giờ gửi đúng 36 `counted_qty` (mọi dòng đã nạp); `reviewStocktake()` cũng dùng pageThrough để hiển thị lại toàn bộ dòng sau review. Blind invariant giữ nguyên (`system_qty`/`variance` bị ẩn trước review, notice IDs giữ).
- Stable ID `inventory-stocktake-line-row-<lineId>` / `inventory-stocktake-count-input-<lineId>` / `inventory-stocktake-btn-save-count` và DES-API 0.4 **không đổi**.
- **Dependency:** C1/Core — URL sync dùng `InventoryListStateService.patch()` hiện hữu, không cần shared đổi. Không có blocker thiết kế.
- Kiểm chứng Dev: build EXIT 0; **QA FL-06 desktop+mobile (36 input, 36 counted_qty đúng, STOCKTAKE_GAIN/LOSS): Not Run** — QA retest trong TR canonical (xem §7).

## 7. QA retest TR-S13-001 4.1 (2026-12-16) — Desktop Pass / Mobile Fail

- Dataset nghiệp vụ KHO-HCM **37 dòng** (guard nới chủ đích ở 4.1), **không** trộn dòng sticky KHO-VIS. Chứng minh pageThrough: FL-06 desktop `apiPages=1` với `size=200` nhưng render/lưu **37/37** dòng (≥36); **không fix cứng `size=100` rồi đọc trang 1**.
- **Desktop FL-06 10/10 Pass** (`.tmp/s13-rework2-browser-results.json`): bước 05 `counted=500 x **37/37** apiPages=1`; bước 06 `status=COUNTING counted=**37/37** all=500 apiPages=1 blindSystemQtyLeaked=false`; bước 08 review `lines=**37/37**`; bước 09 approve `status=POSTED` sinh chứng từ `STOCKTAKE_GAIN/LOSS`; bước 10 SoD tự duyệt 403. Blind invariant giữ (`system_qty` ẩn trước review).
- **Mobile FL-06 3/10 Pass, 7 Fail**: bước 03/04/06/07/08/09/10 bị backdrop `absolute inset-0` chặn pointer events (BUG-376); bước 05 ghi `counted=501 x 0/0 apiPages=0` (không phải lưu đếm thật do drawer chưa mở). Không tính Pass, không ép.
- Ảnh nhúng TR 4.1: `FL-06-step-05/06/07/08/09-nhap-so-dem|luu-so-dem|review|…-{desktop,mobile}.png`.
- Kết luận §7: pageThrough đã đúng trên desktop; **chưa đạt Done** vì mobile Fail. Giữ **In Review**, chờ BUG-376 sửa → QA retest FL-06 mobile trong cùng TR (tăng version). Không tạo item trùng BUG-358/364.

## 8. Rework 4 — mobile Fail là hệ quả của viewport, không phải pageThrough (2026-12-16)

- PM probe DOM xác nhận các bước FL-06 mobile Fail ở §7 không phải lỗi pageThrough hay backdrop riêng của drawer: layout viewport bị đẩy `1047px` trên emulation `390×844` do bảng `max-content` trong `.inventory-table-scroll`, làm nút drawer/row-action nằm ngoài màn hình thật (chi tiết `BUG-376` §8).
- Đã sửa chung trong `plugins/inventory/web/src/styles.css` (`min-width:0/max-width:100%/width:100%` trên chuỗi flex + `contain:paint` trên vùng cuộn). `pageThrough` và stable ID của item này **không đổi**.
- Số đo probe/bundle/kiểm chứng: `.tmp/s13-rework4-mobile-width-probe.log`, `.tmp/s13-rework4-regression-check.log`, `.tmp/s13-rework4-deploy.log`. Giữ **In Review**; QA retest FL-06 mobile 37/37 dòng trong TR canonical, Dev không tự PASS/Done.

## 9. QA retest TR-S13-001 4.2 (2026-12-16) — Mobile Pass 37/37; giữ In Review

- Chạy lại `flows` trên bundle CSS mới (không re-seed, giữ dataset KHO-HCM 37 dòng). **Mobile FL-06 bước 03–10 đều Pass** (10/10): bước 04 `apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false`; bước 05 `counted=501 x **37/37** apiPages=1`; bước 06 `status=COUNTING counted=**37/37** all=501 blindSystemQtyLeaked=false`; bước 08 review `lines=37/37`; bước 09 approve `status=POSTED` sinh `STOCKTAKE_GAIN`; bước 10 tự duyệt 403. **Tiêu chí pageThrough/toàn bộ dòng đã Verify trên mobile** — lỗi backdrop/viewport cũ (BUG-376) đã hết.
- **Desktop FL-06 vẫn Fail 9 bước**, nhưng nguyên nhân là **fixture DRAFT đã bị consume ở lần chạy 4.1** (`KK-2101C8AE … ĐÃ GHI SỔ`, bước 02 `waitUntil timeout (valid row)`), **không phải lỗi pageThrough của item này** (theo giao việc 4.2 **không re-seed**). Không ép Pass cho desktop.
- Ảnh nhúng TR 4.2: `FL-06-step-04/05/06/08/09-{desktop,mobile}.png`; truy vết §5.2, metrics `.tmp/s13-rework2-visual-metrics.json` và `.tmp/s13-rework2-browser-results.json`.
- **Kết luận:** tiêu chí cốt lõi (37/37, blind giữ) có bằng chứng Pass trên mobile; overall TR 4.2 Fail (34/198) do stale fixture + `size` — không phải item này. Giữ **In Review** cho đến khi PM cho re-seed và QA retest desktop trong bản 4.3 cùng TR; QA không ký thay PM. Severity **High** vẫn mở → chặn DoD.

## 10. QA retest TR-S13-001 4.3 (2026-12-16) — Verified/Done (desktop + mobile)

- Sau khi re-seed pending fixtures: chạy `inventory-rework2-seed.mjs phase1` + `phase2`, fixture DRAFT/READY mới (`PN-QA-DESK-CS-R084421` …, phiên blind `cf9ee68c…` desktop / `5f15a92f…` mobile do checker B tạo). Log `.tmp/s13-rework2-reseed-43.log`; KHO-HCM vẫn **37 dòng tồn**, KHO-VIS **33 dòng**, guard không abort, không trộn dataset.
- **FL-06 desktop 10/10 Pass + mobile 10/10 Pass** (`.tmp/s13-rework2-browser-results.json`): bước 04 mobile `apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false`; bước 05 `counted=501 x 37/37`; bước 06 `status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false`; bước 08 review `lines=37/37`; bước 09 approve `status=POSTED` sinh `STOCKTAKE_GAIN`; bước 10 tự duyệt 403 `SOD_VIOLATION`. Blind invariant giữ ở mọi dòng.
- Ảnh full-viewport nhúng TR 4.3 §4: `FL-06-step-03..10-*-{desktop,mobile}.png`. Truy vết §5.2 + §2.1 AC-18/AC-20.
- **Kết luận:** tiêu chí Done đạt trên **cả 2 mode** → **Verified/Done**. QA ghi kết quả kiểm chứng, PM tự đóng item/gate; QA không ký thay PM.
