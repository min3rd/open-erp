# [HANDOFF-S13-REWORK2] Bàn giao rework 2 giao diện Inventory Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK2 / Sprint 13 — rework 2 (2026-12-16) / 0.1 |
| Trạng thái tài liệu | Draft (do Developer lập, chuyển PM) |
| Trạng thái handoff | **Ready for QA** — người nhận Accepted/Returned; KHÔNG phải QA Pass |
| Cập nhật / người giao / người nhận | 2026-12-16 / `sdlc-developer` / `sdlc-qa` (thực thi) + `sdlc-pm` (gate `REV-S13-003`) |
| Item / input / đọc tiếp | [BUG-365](BUG-365_inventory_data_view_not_filling_viewport.md) … [BUG-372](BUG-372_inventory_visual_density_vs_accepted_sprints.md), [REFACTOR-13](REFACTOR-13_inventory_data_view_height_and_layout_alignment.md) / [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5** (§11.1–§11.9, §12), `CONF-S13-001` 1.0 (không đổi), `DES-API-S13-001` 0.4 (không đổi), `.tmp/s13-ui-diagnosis-metrics.json` / [TASK-665](TASK-665_inventory_rework2_full_flow_qa_comparison.md), [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) |
| Baseline | HEAD `f5bbe582` + working tree rework 2 (chưa commit/push). Source trước sửa: sạch (chỉ docs/items thay đổi). Input version: DES-UI 0.5 — §11.9 do Architect bổ sung **trong phiên code**, đã đọc lại trước khi sửa BUG-372. |

## 1. Mục tiêu và phạm vi

Đưa giao diện `plugins/inventory/web` từ trạng thái "assert máy Pass nhưng bố cục nhìn thấy sai" sang đúng contract thiết kế 0.5: chuỗi chiều cao lan xuống data view, vùng cuộn duy nhất + sticky đo được, mobile 390×844 không cắt/gập, i18n FEFO/FIFO + strategy lưu URL, route số nhiều, stable ID không fallback index, và ngôn ngữ thị giác đối chứng §11.9.

Giữ nguyên scope/AC `CONF-S13-001` 1.0, không đổi endpoint/DTO/field/mã lỗi (DES-API 0.4), không đổi route config, không đụng `src/frontend/shared/**`, Core chrome, backend code/DDL/`plugin.json`, không cài lib, không viết `.spec.ts`, không commit/push.

Đường dẫn được phép sửa: `plugins/inventory/web/src/**`, `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` (**xem rủi ro R1**), `src/frontend/web/public/i18n-inventory/**` (do sync script tạo), `.tmp/s13-rework2-*.log`, item `BUG-365..372`/`REFACTOR-13`, và file handoff này. Không đụng `scripts/qa/**`, `08_testing/**`, reading guide/index/task board/changelog.

## 2. Đầu ra

| Artifact/file | ID/phiên bản | Thay đổi | Consumer |
| :--- | :--- | :--- | :--- |
| `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html` | DES-UI 0.5 §11.1/§11.9 | `<app-inventory-data-view class="flex min-h-0 flex-1 flex-col">`; drawer content `p-2 space-y-1.5` + section band `inventory-<prefix>-drawer-band`; footer layout-only | QA script/DOM |
| `plugins/inventory/web/src/app/components/inventory-data-view.component.{ts,html}` | §11.1/§11.3/§11.4/§11.8/§11.9 | host metadata flex; inner root `min-h-0 flex-1`; `<td>` nowrap/truncate/ellipsis + `[attr.title]`; badge 1 dòng; rowKey bỏ fallback index (row không khóa → không render); breadcrumb/title/subtitle; 5 stat cards hoặc section bar; nhãn action chính; ID filter `*-label` | QA script/DOM |
| `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` | §11.6 | `ROUTE_ALIASES`/`canonicalSegment` redirect segment số ít → số nhiều; `SCREEN_KEYS` giữ nguyên | QA deep-link |
| `plugins/inventory/web/src/app/components/inventory-audit-drawer.component.html` | §11.5/§11.9(g) | wrapper `p-2 space-y-1.5` + band `inventory-audit-drawer-band`; `zIndex=60` giữ nguyên | QA drawer xếp chồng |
| `plugins/inventory/web/src/app/core/inventory.enum.ts` | §11.7 | Thêm `PickingStrategy` (FEFO/FIFO/SERIAL) | TS consumer |
| `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` | §11.7 | `pickingStrategyOptions` dùng `labelKey`; `pickingStrategy` = `computed` đọc/ghi `?strategy=`; invalid → FEFO + `console.warn` dev | QA F5/Back/Forward |
| `plugins/inventory/web/src/styles.css` | §11.1–§11.4/§11.9 | `.inventory-embed` flex column; `.inventory-table-scroll` vùng cuộn duy nhất, `thead th` sticky 12px; bỏ rule `tfoot`; nav edge mask + nowrap; safe-area `env(safe-area-inset-bottom, 0px)`; touch floor mobile + font 12px | Browser |
| `plugins/inventory/web/src/plugin-index.html` | §11.3 | `viewport-fit=cover` (standalone dev host) | Browser mobile |
| `plugins/inventory/web/src/i18n/{vi,en}.json`, backend resource i18n, `src/frontend/web/public/i18n-inventory/{vi,en}.json` | §8/§11.7/§11.9 | Thêm 4 key: `inventory.enum.strategy.FEFO/FIFO`, `inventory.common.list_subtitle`, `inventory.common.detail_section`; parity 1-1, vi có dấu | I18nService/plugin bundle |
| Item `BUG-365..372`, `REFACTOR-13` | In Review | Chỉ đổi trạng thái + mục "Triển khai Developer"; không đổi mô tả/AC | PM/QA |
| `plugins/inventory/src/main/resources/META-INF/resources/{index.html,main.js,styles.css}` | Build output | **Do lệnh build tạo lại**, không sửa tay; QA dùng bundle này | QA browser |
| `.tmp/s13-rework2-build.log`, `-i18n.log`, `-static-check.log` | Dev evidence | Lệnh/kết quả thật | QA/PM |

Key count: **338** = 334 baseline + 4 key mới (2 strategy + 2 visual-language). Work order ghi "334 key" là baseline trước khi thêm key theo §11.7/§11.9 — đã đối chiếu và ghi rõ ở đây.

## 3. Kiểm tra và vấn đề còn lại

| Lệnh/bước/môi trường | Kết quả thực tế | Evidence |
| :--- | :--- | :--- |
| `npm run inventory:ui:build` (Windows/git-bash, 2026-12-16T03:25Z) | **EXIT 0**, `Application bundle generation complete [15.391s]`; output `plugins/inventory/src/main/resources/META-INF/resources` | `.tmp/s13-rework2-build.log` |
| Kiểm tra file i18n + bundle | 6 file tồn tại, **338 key** mỗi file; web vi/en parity = true; web === backend resource = true; web === synced public = true; 1061 ký tự có dấu trong vi; 0 emoji; bundle `META-INF/resources/i18n/vi.json` 338 key | `.tmp/s13-rework2-i18n.log` |
| Static self-check (tự chạy, KHÔNG dùng `scripts/qa/inventory-rework-static-check.mjs` vì script ghi vào `08_testing/evidence/**` ngoài scope) | 0 native `<input>/<select>/<button>/<textarea>`, 0 `template:`, 0 `fetch(`, 0 emoji, 0 `unknown-`, 0 `label: 'FEFO'/'FIFO'`, 0 `console.error`, 0 rule `tfoot`, `viewport-fit=cover`=1, safe-area=1, drawer-footer không `bg-*`/`border-t`/`p-*`, ID ổn định còn nguyên | `.tmp/s13-rework2-static-check.log` |
| QA Dual-Mode Desktop 1440×1000 / Mobile 390×844, sticky đo thật, resize, ảnh nghiệm thu, `check-docs.mjs` | **Not Run** — thuộc `sdlc-qa`/`TASK-665` | Chưa có |
| Backend JUnit 5 + RestAssured PG/Redis thật | **Not Run** trong gói này — rework 2 không đổi contract, QA chạy lại suite hiện hữu theo TASK-665 | Chưa có |

Rủi ro / blocker / bước tiếp:

- **R1 (scope note, cần PM xác nhận):** item bắt buộc #4 và DES-UI §11.7 yêu cầu thêm key vào "4 file dictionary web/backend vi/en"; tôi đã sửa cả backend resource i18n dù write scope liệt kê rõ `plugins/inventory/web/src/**` + `public/i18n-inventory/**`. Lý do: bỏ backend resource sẽ phá parity và gây raw key ở bundle do backend serve. Build ghi đè resource này bằng bản sync nên nội dung đồng nhất. Nếu PM muốn tách riêng, thông báo để tôi revert phần backend resource trong gói tiếp.
- **R2 (C1/Core, ngoài scope):** sidebar Core full-width 390×218, nút "Thu gọn menu" 28×28, 2 label nội bộ của shared control, `viewport-fit=cover` lúc **nhúng Core**, `app-tab-strip` icon/count (underline + nowrap đã đạt trong scope plugin), hook padding/section của `app-drawer` (shared vẫn `p-4` nội bộ). Đều ghi Pending/Blocker cho PM; **không tính Done cho inventory**.
- **R3 (hành vi còn lại):** segment hoàn toàn lạ (không phải alias số ít) vẫn rơi về `DEFAULT_ROUTE='/stock'` theo route config `**` hiện hữu; redesign not-found i18n cần đổi route config nên không làm trong gói này.
- **R4 (QA script):** `scripts/qa/inventory-ui-diagnosis.mjs` giữ cố tình 2 target `/warehouse` số ít làm baseline sai route (§12.3); QA script mới của TASK-665 phải dùng `/warehouses` và so sánh **đúng segment** (`=== 'warehouses'`), không `includes()`.
- **R5:** stat cards được dựng bằng `div` plugin-owned (không có component `stat-card` shared, không cài lib); nếu muốn đóng gói shared thì cần PM mở scope/C1.
- **R6 (đối soát working tree):** trong phiên này xuất hiện thêm file QA ngoài scope tôi giao (`scripts/qa/inventory-rework2-*.mjs`, `08_testing/evidence/rework2-2026-12-16/`) — **không phải do tôi tạo/chạy**; tôi không đụng `scripts/qa/**` hay `08_testing/**`. PM đối chiếu nguồn các file này với QA. `scripts/qa/inventory-rework-static-check.mjs` ghi evidence nên tôi **không chạy**, thay bằng self-check ghi `.tmp`.
- **Bước tiếp cho QA:** chạy 12 luồng FL-01..12, đo chiều cao vùng bảng/resize, cuộn thật `scrollTop≥60` + `headDeltaTop≈0`, tab vuốt tới `inventory-navbar-tab-period-locks`, `wrappedCellCount=0`, safe-area padding, touch plugin-owned `>=40px`, strategy F5/Back/Forward, 0 raw key/emoji/`console.error`; cập nhật **một TR canonical** `TR-S13-001` bản mới kèm ảnh đối chứng, rồi `check-docs.mjs`.

## 4. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-qa` | — | Pending | Chạy TASK-665; trả kết quả vào TR-S13-001 bản mới |
| `sdlc-pm` | — | Pending | Gate `REV-S13-003`; xử lý R1/R2 (C1) trước khi đóng |
