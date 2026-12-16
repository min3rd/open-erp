# [HANDOFF-S13-REWORK3] Sửa 5 defect High/Medium sau TR-S13-001 4.0

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK3 / Sprint 13 — rework 3 (2026-12-16) / 0.1 |
| Trạng thái tài liệu / handoff | Draft (Developer lập, chuyển PM) / **Ready for QA retest** — KHÔNG phải QA Pass/Done |
| Người giao / nhận | `sdlc-developer` / `sdlc-qa` (retest) + `sdlc-pm` (gate) |
| Input / design | [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5 §11.10.1–§11.10.5** (Architect bổ sung trong phiên, đã đọc ngay trước khi sửa); `CONF-S13-001` 1.0 + `DES-API-S13-001` 0.4 **giữ nguyên**; 5 item `07_items/BUG-373..377` |
| Baseline | HEAD `f5bbe582` + working tree rework 2 (chưa commit/push); bundle QA `:8088` md5 `29c23234b36b1f671a839db1405057dc`; web `:4200`; PG `openerp_qa_s13`, Redis thật |

## 1. Phạm vi đã làm

Chỉ `plugins/inventory/web/src/**`, 5 item (status → `In Review` + mục triển khai), `.tmp/s13-rework3-*.log`, file handoff này. **Không** đụng `src/frontend/shared/**`, Core chrome, scripts/qa, TR/TP/reading guide/REV/project_management, backend code/DDL/route config/`plugin.json`. Không đổi i18n key (338 key giữ nguyên, parity đạt) — build sync lại 6 file dictionary như cũ. Không commit/push.

| Bug | Mức | Thay đổi chính | File |
| :--- | :--- | :--- | :--- |
| BUG-373 | High | `scroll-padding-top:2rem` trên vùng cuộn + `scroll-margin-top:2rem` cho `tr`/`button` (class-based); defer `contextMenu.open()` 1 macrotask để sự kiện `scroll` đang chờ không đóng menu lúc mở; giữ mọi stable ID | `styles.css`, `inventory-data-view.component.ts` |
| BUG-374 | High | Ẩn stat cards + section bar trên mobile, filter wrap thành dải cuộn ngang, `.inventory-table-scroll { min-height:30vh }` (≥120px nhưng vẫn co khi resize 844→720), footer dính ngoài vùng cuộn | `styles.css`, `inventory-data-view.component.html` |
| BUG-375 | High | `loadAllStocktakeLines()` pageThrough `/stocktakes/{id}/lines?size&page` đến hết `total_pages`; `detailLineSize` từ `?lineSize=` + ghi `lineSize`/`linePage` lên URL; `submitCount`/`reviewStocktake` dùng tập đã nạp đủ; blind invariant giữ | `inventory-list-screen.component.ts` |
| BUG-376 | High | Overlay `pointer-events:none`, chỉ backdrop + `[role=dialog]` `auto`, scope `.inventory-embed`; footer drawer layout-only, zIndex 50/60 giữ | `styles.css` |
| BUG-377 | Medium | `<label>` plugin-owned có `#id` `inventory-<prefix>-filter-<key>-label` + `for`; gắn id cho label `app-pagination`; hitbox ≥40px mobile, font 12px cả 2 mode; desktop 51 phần tử <40px **không sửa** | `inventory-data-view.component.{ts,html}`, `styles.css` |

## 2. Kiểm chứng Dev (kết quả thật)

| Lệnh / bước | Kết quả | Evidence |
| :--- | :--- | :--- |
| `npm run inventory:ui:build` (git-bash, 2026-12-16T04:25Z; Angular 22.1.7) | **EXIT 0**, `Application bundle generation complete [13.536s]`; `main.js` 756.70 kB, `styles.css` 121.27 kB, output `plugins/inventory/src/main/resources/META-INF/resources` | `.tmp/s13-rework3-build.log` |
| i18n 6 file (web/backend/public × vi/en) | 338 key mỗi file; web vi/en parity `true`; web === backend === public `true`; 1061 ký tự có dấu; 0 emoji; bundle `i18n/vi.json` có dấu `true` | `.tmp/s13-rework3-i18n.log` |
| Static self-check (không chạy script QA ghi vào `08_testing/evidence/**`) | `native-controls=0`, `inline-template=0`, `fetch=0`, `emoji=0`, `unknown-=0`, `console.error=0`, `tfoot-rule=0`, `drawer-footer-with-bg/border-t/p=0`; `scroll-padding-top=1`, `scroll-margin-top=1`, `pointer-events:none=1`, `filter-label-id`=3; stable IDs còn nguyên | `.tmp/s13-rework3-static-check.log` |
| Deploy bundle vào artifact | `mvn -f .tmp/s13-onprem-minimal/pom.xml -DskipTests package` **EXIT 0**; `target/classes/META-INF/plugin-ui/inventory/main.js` md5 khớp source | `.tmp/s13-rework3-backend-package.log` |
| Restart backend `:8088` (env y hệt lần 10:44: DB/Redis read+write `openerp_qa_s13`, master/AES, JWT key path tuyệt đối, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, bundle manifest) | `/q/health` = 200; chạy 19.898s, plugin `inventory@1.0.0` seed/registry OK. Instance đầu bị kill ngoài lúc ~12:07; đã relaunch 12:08:55 (PID 20643), health=200, md5 served không đổi | `.tmp/s13-rework3-backend-restart.log`, `.tmp/s13-rework3-deploy.log` |
| `curl http://localhost:8088/plugins-runtime/inventory/main.js \| md5sum` | **khớp** source bundle | `.tmp/s13-rework3-deploy.log` |

**md5 bundle trước → sau:** `29c23234b36b1f671a839db1405057dc` → `511eafbc01de971dc982fe2141950b77` (served `:8088` = source). Web `:4200` = 200.

Không tự chạy QA full-flow, không chụp ảnh nghiệm thu (việc của QA). Không đánh PASS/Done/Fixed/Resolved.

## 3. Dependency C1 / rủi ro / chưa làm được

- **C1 (BUG-373):** listener `document.addEventListener('scroll', close, true)` nằm ở `@shared/app-context-menu` — chuyển sang `pointerdown` ngoài/Esc là việc Core/shared owner, ngoài write scope. Đã mitigate tại call-site nhưng QA phải retest xác nhận FL-01 mobile 06; nếu vẫn fail → PM giao C1.
- **C1 carry-over (không đổi ở gói này):** sidebar Core 390×218 / nút thu gọn 28×28; `viewport-fit=cover` lúc nhúng Core; `app-pagination`/`app-tab-strip` hook icon/count. Ảnh hưởng BUG-374/377 nhưng ngoài scope plugin.
- **BUG-377 — font 16px:** `fonts.button` của QA lấy `firstVisible('button')` trên toàn document; trên mobile phần tử đầu tiên có thể là nút "Thu gọn menu" của Core (16px) → nếu retest vẫn 16px, xác định danh tính nút trước khi kết luận; plugin-owned button đã 12px ở cả 2 mode.
- **BUG-375:** pageThrough dùng `lineSize` mặc định 20 (URL override), không fix cứng `size=100`. Cần QA đối chiếu 36 input / 36 `counted_qty` qua `GET /stocktakes/{id}/lines?size=50`.
- **BUG-376:** lần retest `one fl03` cũ vô hiệu (fixture trang 2, `total_items=136>size=100`) — QA dùng số liệu lần chạy toàn luồng đầu.
- **Chưa làm:** QA full-flow FL-01/02/03/06/08/13 dual-mode, số đo clientHeight/resize/elementFromPoint/under40/untagged, ảnh nghiệm thu, update TR canonical, `check-docs.mjs`, backend JUnit/RestAssured — **Not Run**, thuộc QA/TASK-665. Không có blocker deploy; backend đã serve bundle mới.

## 4. Việc tiếp theo

1. QA retest 5 luồng FL-01/02/03/06/08 + FL-13 mobile, ghi số đo/ảnh vào **một TR-S13-001 canonical** bản mới (không tạo TR thứ hai).
2. PM xử lý C1 (shared context-menu scroll listener; Core sidebar/viewport) trước khi gate `REV-S13-003`.
3. PM giữ working tree để review diff; **không commit/push** cho đến khi có chỉ thị rõ ràng.
