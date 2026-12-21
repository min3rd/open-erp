# [BUG-783] Footer bảng inventory bị cắt/che khi viewport thấp (911×433, 900×450, 390×420…)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-783 / Bug UI layout — footer bảng bị cắt khi chiều cao thấp / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §11; đã QA Verified) |
| Reporter / owner-agent | Chủ dự án phản hồi trực tiếp 2026-12-21 ("table thì bị che luôn footer"); PM tái hiện Playwright 2026-12-21 / `sdlc-developer` sửa; `sdlc-qa` retest |
| AC / flow / mức | Bất biến `ui_ux_standards.md` §7.2 (footer phân trang/tổng hợp luôn hiển thị đủ, không bị che), `AC-S13-005-05`; hồi quy `BUG-771`/`BUG-781` · **High** (footer/pagination bị cắt hoàn toàn ở viewport thấp, vùng cuộn bảng `clientHeight=0`) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) §21 · [HANDOFF-S13-FOLLOWUP2-DEV](./00_HANDOFF-S13-FOLLOWUP2-DEV.md) 0.1 · [TR-S13-001 **8.3 §22.4.3**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (QA retest Pass 2026-12-21) · [HANDOFF-S13-FOLLOWUP2-QA](./00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree sạch; 4 container healthy (web mới md5 `dae0ab10…`) |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); liên quan [BUG-781](./BUG-781_table_footer_pagination_left_clustered.md), [BUG-771](./BUG-771_table_footer_clipped_layout_height_chain.md); blocks: QA retest `TASK-787` |

## 1. Vấn đề

Ở viewport chiều cao thấp (`911×433`, `900×450`, `860×440`, `800×420`, `390×420`…), footer bảng inventory (`inventory-*-footer`) nằm ngoài `main` (footer bottom > main bottom, `clipped=true`), vùng scroll bảng `clientHeight=0`, bị `overflow-hidden` cắt mất. Vi phạm bất biến "footer luôn hiển thị đầy đủ, không bị che" (`ui_ux_standards.md` §7.2).

## 2. Kỳ vọng (Expected)

- Footer bảng `inventory-*-footer` luôn nằm trọn trong `main`/viewport, không bị cắt/che, ở mọi viewport thấp; dàn trái–phải (`BUG-781` giữ đúng).
- Khi đủ chiều cao: chỉ vùng dữ liệu cuộn; header sticky, footer cố định. Khi viewport cực thấp: cho phép thu gọn/ẩn khối trang trí hoặc cuộn dọc vùng chứa thay vì cắt mất footer; bảng vẫn có vùng cuộn dữ liệu tối thiểu khi có thể.
- Giữ `1440×1000`, `390×844` (`overflow=0`, touch `>=40px`), 0 `console.error`; giữ 100% i18n, Zero-Emoji, stable ID; consumer `app-pagination` khác không hồi quy.

## 3. Thực tế (Actual) & nguyên nhân

- Các khối đầu trang `shrink-0`: toolbar (~66px) + section-bar (~24px) + filters (~164px ở 640–1023px do `sm:grid-cols-2` thành 2 hàng) + `inventory-navbar` (~63px) ≈ 317px; cộng footer (58px desktop / 106px mobile) vượt chiều cao `main` ở viewport thấp.
- `main` có `overflow-hidden` (layout Core) nên phần footer tràn bị cắt; `.inventory-table-scroll` co về `clientHeight=0`.
- `plugins/inventory/web/src/styles.css` hiện chỉ xử lý mobile `@media (max-width: 639px)` (ẩn `.inventory-stats`/`.inventory-section-bar`, filters 1 hàng cuộn ngang) — chưa xử lý viewport thấp ở desktop/tablet.

## 4. Bước tái hiện

1. Đăng nhập V1/V4 trên Web local; mở `/settings/apps/inventory/stock` (hoặc `/warehouses`, `/skus`).
2. Đặt viewport CSS `911×433` (hoặc `900×450`, `860×440`, `800×420`, `390×420`).
3. Quan sát: `inventory-*-footer` bottom > `main` bottom (`clipped=true`), footer không hiển thị; vùng scroll bảng `clientHeight=0`.

## 5. Đề xuất xử lý & tiêu chí retest

- Thêm media rule chiều cao thấp trong `plugins/inventory/web/src/styles.css` (vd `@media (max-height: 640px)` cùng pattern mobile: ẩn `.inventory-section-bar`/`.inventory-stats` hoặc thu gọn filters thành 1 hàng cuộn ngang `flex-nowrap overflow-x-auto`, giảm chiều cao navbar) + rào chắn `min-height`/cơ chế để bảng luôn có tối thiểu scroll area và footer không bao giờ vượt khỏi `main`/bị cắt (nếu viewport cực thấp cho phép cuộn dọc vùng chứa thay vì cắt); có thể chỉnh template/class inventory-data-view nếu cần. Không dùng selector `#id` trong CSS (class-based), không emoji, không `.spec.ts`, không sửa backend/API/DB.
- Retest: `911×433`, `900×450`, `860×440`, `800×420`, `390×420`: footer hiển thị trọn, không cắt, dàn trái–phải; header sticky; bảng cuộn được khi đủ chỗ; `overflow=0`; 0 `console.error`; `1440×1000`/`390×844` không hồi quy; consumer `app-pagination` khác không hồi quy.

## 6. Triển khai Developer

**Người thực hiện / ngày:** `sdlc-developer` / 2026-12-21. **Baseline:** nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 chưa commit (không commit/push).

### 6.1 Nguyên nhân (số đo baseline trước sửa)

- Ở `911×433` (`/settings/apps/inventory/stock`): `main` cao 340px (`y=93..433`), nhưng các khối `shrink-0` gồm toolbar 66 + stats 112 + filters 126 (grid `sm:grid-cols-2` 2 hàng) + `inventory-navbar` 63 + warehouse context 41 vượt chiều cao khả dụng → `app-table` co về 0 (`tableScroll.clientHeight=0`), footer 58px nằm ở `y=515..573` bị `main`/wrapper `overflow-hidden` cắt.
- Ở `390×420`: warehouse-context 84 (label xuống dòng) + toolbar 66 + filters 119 (mobile, label 40px + control 40px + error slot 18px) + footer 106 (2 hàng) vượt `main` 327px → footer `y=421..527`, `clientHeight=0`.
- `plugins/inventory/web/src/styles.css` chỉ có media mobile `@media (max-width: 639px)`; chưa có compaction theo chiều cao, chưa có sàn `min-height` cho `app-table` và chưa có vùng cuộn dọc dự phòng cho data view.

### 6.2 Thay đổi

| File | Thay đổi |
| :--- | :--- |
| `plugins/inventory/web/src/styles.css` | (1) `app-inventory-data-view` thêm `overflow-x: hidden; overflow-y: auto;` làm vùng cuộn dọc dự phòng khi viewport cực thấp (không cắt footer). (2) `.inventory-embed app-table { min-height: 7.5rem; }` toàn cục + override `6rem` trong media chiều cao thấp để `app-table` không bao giờ co về 0 (footer `shrink-0` luôn nằm trọn trong wrapper). (3) Thêm `@media (max-height: 640px)` (đặt sau block mobile để thắng cascade): ẩn `.inventory-stats`/`.inventory-section-bar` (trang trí), thu gọn padding 2 hàng nav, `inventory-warehouse-context` thành 1 hàng (label truncate + select), toolbar bỏ breadcrumb/subtitle trùng lặp + padding dọc 0, filters thành 1 hàng cuộn ngang `flex-nowrap overflow-x-auto`, label filter cao 1rem (control vẫn giữ >=40px trên mobile), footer giảm padding dọc/row-gap; mọi selector đều theo class (0 `#id`). |
| `plugins/inventory/web/src/app/components/inventory-data-view.component.html` | Thêm class `inventory-dv-toolbar`, `inventory-dv-breadcrumb`, `inventory-dv-subtitle` để CSS thu gọn an toàn (giữ nguyên toàn bộ `id`, i18n, cấu trúc). |
| `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html` | Thêm class `inventory-warehouse-context` cho khối chọn kho ngữ cảnh (giữ nguyên `id`, i18n, logic). |

Giữ bất biến: chỉ vùng dữ liệu `.inventory-table-scroll` cuộn khi đủ chiều cao; `thead` sticky (còn nguyên rule cũ); footer cố định ngoài vùng cuộn; footer dàn trái–phải (`app-pagination` host `block w-full min-w-0` không đổi); 100% i18n/Zero-Emoji/stable ID; không thêm thư viện, không `.spec.ts`, không đổi backend/API/DB/migration.

### 6.3 Kiểm chứng thật

| Lệnh / kiểm tra | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `npm run web:build` | **EXIT 0** (280s, `done in 278.4s`, 10 module bundles merged). Cảnh báo sẵn có: budget vượt ngưỡng + Node `DEP0190`; 0 lỗi compile. | `.tmp/s13-followup2-dev-web-build.log`, `.tmp/s13-followup2-dev-web-build.exit` |
| Compiled plugin CSS | `modules/inventory/styles.css` chứa `@media(max-height:640px)`, `.inventory-dv-toolbar`, `.inventory-dv-breadcrumb`, `.inventory-dv-subtitle`, `.inventory-warehouse-context`, `.inventory-embed app-table{min-height:7.5rem}` / `6rem`; 0 selector `#id`. | `src/frontend/web/dist/web/browser/modules/inventory/styles.css` |
| Static diff / i18n | 0 `.spec.ts` mới; 0 inline template; 0 emoji; 0 selector `#id` CSS mới; `npm run i18n:check` **EXIT 0** (`vi` 100%). | `git diff`, `.tmp/s13-followup2-dev-i18n-check.log` |
| Playwright self-check (local dist, static proxy :8090, tài khoản V1) | `stock` `911×433`: footer 46px (`y=374..420`) nằm trọn trong `main` (bottom 433), `cover=true`, `tableScroll clientHeight=127`; `900×450`: footer bottom 437 ≤ main 450, scroll 144; `860×440`: bottom 427 ≤ 440, scroll 134; `800×420`: bottom 407 ≤ 420, scroll 114; `390×420`: footer 88px (`y=323..411`) trọn trong `main` (bottom 420), scroll 9, 0 touch <40px. `warehouses`/`skus` `911×433`: scroll 160; `390×420`: scroll 50, footer trọn. Tất cả: `overflowX=0`, 0 ID trùng, 0 `console.error`, 0 raw i18n key. | `.tmp/s13-followup2-dev-verify-localcheck.json`, ảnh `.tmp/s13-followup2-dev-verify-shots/` |
| Không hồi quy | `1440×1000`: footer 58px bottom 987 ≤ 1000, scroll 548, hai cụm footer trái/phải (`x=278` / `x=1263..1418`); `390×844`: footer 106px bottom 835 ≤ 844, scroll 308, `overflowX=0`, 0 touch <40px, mở settings off-canvas `?settingsNav=1` bình thường. | `.tmp/s13-followup2-dev-verify-localcheck.json` |
| Rebuild/redeploy chỉ `web` | `docker compose build web` **EXIT 0** (319s); `docker compose up -d --no-deps web` **EXIT 0** (6s, chỉ recreate `openerp-web`; không đụng postgres/redis/backend). Sau redeploy: đủ 4 container healthy, `GET /healthz` = 200. | `.tmp/s13-followup2-dev-docker-build-web.log`/`.result`/`.exit`, `.tmp/s13-followup2-dev-docker-up-web.log`/`.exit` |
| Đối chiếu bundle served vs local | `modules/inventory/main.js` md5 served `50c430849673d6f8ccb5cc9fa7444a83` = local, chứa class `inventory-dv-toolbar`/`-breadcrumb`/`-subtitle`/`inventory-warehouse-context`. `modules/inventory/styles.css` served `ec27c5c042ba65bc85953ce486526dea` (136,119 bytes) **khác** md5 local `7af1080c97ea47b99eaf567b1875efff` (141,922 bytes) do phạm vi quét Tailwind khác giữa host/Docker (local thừa utility ngoài plugin); nội dung served đã kiểm chứa `@media(max-height:640px)`, `.inventory-dv-toolbar`, `.inventory-dv-breadcrumb`, `.inventory-dv-subtitle`, `.inventory-warehouse-context`, `min-height:6rem`/`7.5rem`, `overflow-y:auto` và **0 selector `#id`**. Core `chunk-BkaVDcRF.js` `9a2a464021524c8a29ca159e2f661521` = local, giữ `app-pagination` host `block w-full min-w-0`. | `.tmp/s13-followup2-dev-served-compare.json` |
| Playwright self-check trên bundle served (`localhost:8080`) | Số đo trùng khớp local: `stock` `911×433` footer y=374..420 (main bottom 433), scroll 127; `900×450` bottom 437/450, scroll 144; `860×440` bottom 427/440, scroll 134; `800×420` bottom 407/420, scroll 114; `390×420` footer 88px y=323..411 (main bottom 420), scroll 9, 0 touch <40px; `warehouses`/`skus` `911×433` scroll 160, `390×420` scroll 50; `1440×1000` scroll 548; `390×844` scroll 308, off-canvas `?settingsNav=1` OK. 0 case lỗi, 0 `console.error`, `overflowX=0`, 0 ID trùng. | `.tmp/s13-followup2-dev-verify-served.json`, ảnh `.tmp/s13-followup2-dev-verify-shots/served-*` |

### 6.4 Giới hạn / rủi ro

- Chưa chạy bộ browser retest chính thức của QA; số đo trên là self-check Developer trên bundle local/container mới, chờ `sdlc-qa` retest (`TASK-787`).
- Tại `390×420` (chiều cao cực thấp, mobile) vùng cuộn bảng còn 9px do các khối chức năng cố định (topbar/settings bar/inventory nav/warehouse context/toolbar/filters/footer) chiếm gần hết 420px; ưu tiên giữ footer trọn vẹn trong `main` + không cắt theo yêu cầu. Vùng cuộn tăng lên 50px ở `/warehouses`/`/skus` `390×420` và 114–160px ở 800–911×420–450; nếu viewport thấp hơn nữa, `app-inventory-data-view` cuộn dọc (sàn `app-table` 6rem) thay vì cắt footer.
- `hidden` breadcrumb/subtitle và stats/section-bar chỉ áp dụng ở `max-height: 640px`; chiều cao lớn hơn giữ nguyên giao diện cũ.

## 7. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do** | Cấp ID theo phản hồi trực tiếp Chủ dự án 2026-12-21; chẩn đoán tổng chiều cao khối đầu trang + footer vượt `main` ở viewport thấp; giao `sdlc-developer` (`HANDOFF-S13-FOLLOWUP2-DEV` 0.1) |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Thêm media `max-height: 640px` (ẩn stats/section-bar, filters 1 hàng cuộn ngang, thu gọn nav/warehouse context/toolbar/footer), sàn `min-height` cho `app-table`, vùng cuộn dọc dự phòng trên `app-inventory-data-view`; class mới cho toolbar/breadcrumb/subtitle/warehouse-context; `web:build` EXIT 0 (280s); `docker compose build web` EXIT 0 (319s) + `up -d --no-deps web` EXIT 0, 4 container healthy, `/healthz` 200; served `modules/inventory/main.js` md5 `50c430849673d6f8ccb5cc9fa7444a83` = local, `styles.css` served md5 `ec27c5c042ba65bc85953ce486526dea` khác local do quét Tailwind nhưng chứa đủ rule mới, core `chunk-BkaVDcRF.js` md5 `9a2a464021524c8a29ca159e2f661521` = local giữ `app-pagination` `block w-full min-w-0`; Playwright self-check served xác nhận footer trọn trong `main` tại 911×433/900×450/860×440/800×420/390×420 (+warehouses/skus), `1440×1000`/`390×844` không hồi quy, 0 lỗi console/tràn ngang/ID trùng; chờ QA retest `TASK-787` |
| 1.0 | 2026-12-21 | `sdlc-qa` | **Verified — Done** | Retest follow-up 2 theo [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§22.4.3, ảnh §22.9.2): QA browser thật Dual-Mode trên bundle served md5 `0cea61c5…` == local — Pass; evidence mới 100% `08_testing/evidence/followup2-2026-12-21/`; không sửa code; xem §9. |
| 1.1 | 2026-12-21 | `sdlc-qa` | **Reopened — QA retest 8.7 Fail** | Hồi quy trên bundle follow-up 4 (HEAD `bbd53771` + working tree): tại `911×433`/`900×450` stock, `911×433` warehouses/skus footer nằm ngoài viewport (`footerInMain=false`, `footerInViewport=false`, y 388..525), data-view tự cuộn dọc (ch `48` scroll / `sh` 1890, cuộn thêm 14..105px mới thấy footer), vùng bảng chỉ `48px`; nguyên nhân `@media (max-height:640px)` chỉ nhắm `.inventory-dv-toolbar`/`.inventory-filters` — hai class đã bị bỏ sau follow-up 4 (thay bằng `app-page-header`/`app-filter-toolbar`) nên filter grid cao 175–259px; `1440×1000`/`840×700` vẫn đạt; xem [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) |

## 8. Kết quả QA retest (2026-12-21 — follow-up 2) — **Pass → Verified — Done**

- **Thời điểm/baseline:** 2026-12-21, branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree fix gói 1+2 chưa commit; 4 container healthy; tenant `qa-s22-demo`; md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad`; không reset DB/Redis/volume; QA không sửa code.
- **Nguồn:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — §22.4.3 (kết quả retest từng bug) và §22.9.2 (ảnh nhúng đầy đủ); evidence `08_testing/evidence/followup2-2026-12-21/` (149 ảnh mới 100%).
- **Expected:** giữ nguyên kỳ vọng §2 của bug này.
- **Actual:** Footer bảng trọn trong `main` + viewport tại mọi viewport thấp (3/3 màn Tồn kho/Danh mục kho/SKU, `footerInMain=true`, `footerInViewport=true`, overflow 0, console 0): 911×433 y=374..420 h46 (main h389; vùng cuộn 127/160/160), 900×450 y=391..437 h46 (scroll 144/177/177), 860×440 y=381..427 h46 (scroll 134/167/167), 800×420 y=361..407 h46 (scroll 114/147/147), 390×420 y=323..411 h88 (scroll 9/50/22; 63 touch, 0 dưới 40px). 1440×1000/390×844 không hồi quy (footer 58/106px, scroll 548/308); sticky header đo thật `scrollTop=240` → `thead` sticky còn hiển thị; phân trang thật: Tồn kho 20 dòng/trang → `?size=20&page=1` Trang 2/3, SKU → `?page=1` Trang 2/2. Ghi chú: 390×420 vùng cuộn Tồn kho 9px (50px Danh mục kho, 22px SKU) — đúng như Dev ghi §6.4, ưu tiên footer trọn vẹn.
- **Kết luận:** **Pass → Verified — Done** (High); QA không sửa code; không tự ký thay PM/khách hàng.

![BUG-783 — 911×433 — Tồn kho: footer y=374..420 trọn trong main, bảng cuộn 127px — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/911x433/01-stock-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/911x433/01-stock-footer.png)

*Hình 783.1 — 911×433 — Tồn kho: footer y=374..420 trọn trong main, bảng cuộn 127px.*

![BUG-783 — 900×450 — Tồn kho: footer y=391..437 trọn trong main — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/900x450/01-stock-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/900x450/01-stock-footer.png)

*Hình 783.2 — 900×450 — Tồn kho: footer y=391..437 trọn trong main.*

![BUG-783 — 390×420 — Tồn kho: footer y=323..411 trọn trong main — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x420/01-stock-footer.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x420/01-stock-footer.png)

*Hình 783.3 — 390×420 — Tồn kho: footer y=323..411 trọn trong main.*

![BUG-783 — 1440×1000 — cuộn 240px: header sticky còn hiển thị, footer đứng yên — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/1440x1000/02-stock-scrolled-sticky-header.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/1440x1000/02-stock-scrolled-sticky-header.png)

*Hình 783.4 — 1440×1000 — cuộn 240px: header sticky còn hiển thị, footer đứng yên.*

![BUG-783 — 390×844 — phân trang 20 dòng/trang, trang 2/3, footer trọn — ../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x844/03-stock-pagination-size20-page2.png](../08_testing/evidence/followup2-2026-12-21/f02-table-footer/390x844/03-stock-pagination-size20-page2.png)

*Hình 783.5 — 390×844 — phân trang 20 dòng/trang, trang 2/3, footer trọn.*

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (toàn bộ viewport, số đếm request, ảnh 149 mới); bug không còn mở.
- **Bổ sung 8.4 (2026-12-21, QA — chạy lại + chụp lại ảnh trên bundle cuối):** baseline bundle cuối `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7` (served == local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). F02 chạy lại trên bundle cuối: 29 Pass / 0 Fail; footer trọn main/viewport tại 911×433, 900×450, 860×440, 800×420, 390×420; sticky header + phân trang 20 dòng/trang Pass (0 hồi quy). Toàn bộ 157 ảnh evidence follow-up 2 ngày 2026-12-21 được chụp lại mới 100% trên bundle cuối (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt; **cross-dir md5 overlap = 0**; 157 PNG / 142 md5 duy nhất); xem [TR-S13-001 **8.4 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đã cập nhật/chụp lại) + §23 (addendum retest `BUG-786` + chụp lại ảnh).

- **Bổ sung 8.5 (2026-12-21, QA — regression trên bundle cuối):** baseline bundle cuối `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (served==local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Trên bundle cuối: footer Tồn kho 911×433 y 374..420 (h46) trọn main (h389)/viewport, trái–phải `gap=243`, vùng bảng 127/1890 cuộn 80px header sticky (ảnh f08 17); matrix 140 dòng 0 tiny/clipped/beyond; xem [TR-S13-001 **8.5 §24**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§24.6 regression, §22.9.8 22 ảnh f08) + [TR-S13-001 **8.5 §22.9**](../08_testing/01_TR-S13-001_inventory_acceptance.md).

## 9. QA retest 8.7 (2026-12-21, follow-up 4) — **Fail (Reopened)**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 4 chưa commit; served build token `6382464525190145`; 4 container healthy; tenant `qa-s22-demo`; 0 write.
- **Kết quả (V2, bundle served thật, `getBoundingClientRect()` + `matchMedia('(max-height: 640px)')`):**
  - `stock 911×433`: footer `y=479..525` (h46), `main` bottom 433, `footerInMain=false`, `footerInViewport=false`; toolbar 53 + filters **175** + `app-inventory-data-view` tự cuộn dọc (ch 219 / sh 324, `overflow-y:auto`); sau khi cuộn data-view 105px footer mới vào viewport (`y=374..420`), vùng bảng `.inventory-table-scroll` chỉ còn **48px** (48/1890) và có 2 thanh cuộn dọc lồng nhau.
  - `stock 900×450`: footer `y=479..525`, `footerInViewport=false`; filters 175; cuộn data-view 88px mới thấy footer, vùng bảng 48px.
  - `warehouses 911×433`: footer `y=468..514`, filters **259px**; cuộn data-view 94px mới thấy footer, vùng bảng 48px. `skus 911×433`: footer `y=388..434`, `footerInViewport=false`; vùng bảng 48px.
  - `stock 840×700`: Pass (footer `y=629..687`, in viewport/main, vùng bảng 73/1890). `stock 1440×1000`: Pass (footer `y=929..987`, vùng bảng 500/1890).
  - Xác nhận nguyên nhân: `max-height:640px` khớp (`true`) nhưng `document.querySelector('.inventory-dv-toolbar')` và `.inventory-filters` đều **null** (`legacyClasses [false,false]`) — follow-up 4 đã thay toolbar bằng `<app-page-header>` (class `block shrink-0`) và filter bằng `<app-filter-toolbar>`/`<app-filter-field>`; toàn bộ rule thu gọn chiều thấp (`filters flex-nowrap overflow-x-auto`, ẩn breadcrumb/subtitle, compact toolbar) không còn tác dụng → filter grid 2 cột (175–259px) đẩy footer ra ngoài.
- **Đề nghị Dev:** cập nhật block `@media (max-height: 640px)` trong `plugins/inventory/web/src/styles.css` theo class mới của shared components (`app-filter-toolbar`/`app-filter-field`, wrapper header mới — thêm class ổn định vào `inventory-data-view.component.html` như trước) để thu gọn filter/header ở viewport thấp, hoặc xử lý trong shared; giữ `1440×1000`/`840×700`/`390×844` không hồi quy và không dùng selector `#id`; QA retest lại 911×433/900×450/860×440/800×420 + lists.
- **Evidence:** `08_testing/evidence/followup4-2026-12-21/data/footer-lowviewport-probe.json`; ảnh `f05-regression/911x433/03-inventory-stock-footer-911x433.png` (footer ngoài viewport, trạng thái trước cuộn); log `regression.log`; xem thêm [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Trạng thái:** **Reopened — QA retest 8.7 Fail** (High); đã thông báo PM, không tự sửa code.

## 10. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Root cause:** block `@media (max-height: 640px)` còn selector cũ `.inventory-dv-toolbar`/`.inventory-filters` sau khi follow-up 4 thay bằng `app-page-header`/`app-filter-toolbar`; filter 175–259px đẩy footer ngoài main/viewport tại 911×433/900×450 và tạo 2 scroll dọc.
- **Sửa:** thêm wrapper class ổn định trong `plugins/inventory/web/src/app/components/inventory-data-view.component.html` (`inventory-dv-toolbar`, `inventory-dv-filters`, `inventory-dv-filter-bar`) và cập nhật `plugins/inventory/web/src/styles.css` block `@media (max-height: 640px)`: ẩn stats/section-bar, compact header padding, `app-filter-toolbar > section` row, ẩn dòng message trống bằng selector đúng `app-filter-toolbar app-filter-field > div > p`, filter 1 hàng cuộn ngang, warehouse-context compact, footer padding; giữ `app-table` min-height 6rem; chỉ selector class (không `#id`).
- **Đo thực tế bundle served (V2, Playwright):**
  - `stock 911×433`: filters h=61; footer `y=374..420` (h46) trong main (bottom 433) và viewport, `footerInMain=true`, `footerInViewport=true`; `.inventory-table-scroll` clientHeight **111** (sh 1890); dataView `ch=sh=253`, `scrollTop=0` (không phát sinh scroll dọc thứ hai); overflow 0; 0 console.error.
  - `stock 900×450`: footer `y=391..437` trong main/viewport 450; scroll clientHeight **128**; dataView `ch=sh=270`; overflow 0.
  - `warehouses`/`skus` 911×433: footer `y=374..420`; scroll clientHeight 172; overflow 0.
  - Không hồi quy: 1440×1000 footer `y=929..987` (scroll ch 508); 840×700 footer `y=629..687` (scroll ch 81); 390×844 footer `y=729..835` (scroll ch 399, filter collapsed mặc định BUG-802).
- **Trạng thái:** `Fixed — chờ QA retest`; QA retest lại 911×433/900×450/860×440/800×420 + lists.

## 11. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-b.json` `bug783`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/911x433/783-stock-911x433.png`, `783-warehouses-911x433.png`, `783-skus-911x433.png`, `900x450/783-stock-900x450.png`, `860x440/783-stock-860x440.png`, `800x420/783-stock-800x420.png`):**
  - V2 `stock 911×433`: main y=44..433, footer `y=374..420` (h=46) **trong main và viewport**; vùng bảng `ch=111px`; `dataView` `ch=sh=253`, `top=0`, `canScroll=false` (không tự cuộn nội bộ); toolbar 61px; overflow 0; 0 console/page/bad.
  - V2 `stock 900×450`: footer y=391..437, vùng bảng **128px**; `860×440`: footer y=381..427, bảng **118px**; `800×420`: footer y=361..407, bảng **98px**; `dataView` ch=sh=270/260/240, top=0.
  - V2 `warehouses 911×433` / `skus 911×433`: footer y=374..420, vùng bảng **172px**, `dataView` ch=sh=314 top=0.
- **Regression `stock-regression`:** 1440×1000 footer y=929..987 bảng 508px; 840×700 footer y=629..687 bảng 81px; 390×844 footer y=729..835 bảng 399px (filter collapsed) — Pass; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f05-regression/911x433/03-inventory-stock-footer-911x433.png`.
- **Kết luận:** `BUG-783` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
