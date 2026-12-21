# [HANDOFF-S13-FOLLOWUP2C-DEV] Work order PM → `sdlc-developer`: sửa `BUG-786` (context menu nút `...` đóng ngay khi focus gây scroll), rebuild/redeploy web

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-FOLLOWUP2C-DEV / Sprint 13 — follow-up 2 (2026-12-21) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`** |
| Ngày giao / người giao / người nhận | 2026-12-21 / `sdlc-pm` / `sdlc-developer`; kết quả báo PM (`TASK-788`, `REV-S13-008`) |
| Nguồn quyết định | QA retest follow-up 2 `TR-S13-001` 8.3 §22.7 OBS-1 (nút `...` mở context menu rồi đóng ngay khi bảng cuộn ngang/focus); PM xác nhận root cause `focus()` không `preventScroll` + scroll capture listener; yêu cầu trực tiếp Chủ dự án 2026-12-21 "sửa tất cả các chỗ khác nữa", "fix rồi commit và push đi" |
| Input bắt buộc đọc | [BUG-786](./BUG-786_row_menu_button_context_menu_closes_on_scroll.md) 0.1 · [TR-S13-001 8.3](../08_testing/01_TR-S13-001_inventory_acceptance.md) §22.7 OBS-1 · `src/frontend/shared/components/context-menu/context-menu.component.ts` + `.service.ts` |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 (chưa commit; gồm `BUG-782/783/784/785` + docs PM/Architect/QA). Docker Desktop chạy, 4 container healthy; app `http://localhost:8080`; bundle served `modules/inventory/main.js` md5 `0cea61c562eddf13f273eb983ee01fad` (1,168,238 B) == local. **Không reset/xóa DB/Redis/volume/container**; không in password/JWT/token. |

## 1. Mục tiêu / AC

- Sửa `BUG-786` (Medium) tối thiểu trong shared context menu:
  1. `focusActive()` trong `context-menu.component.ts` dùng `element.focus({ preventScroll: true })` để focus menu item không gây cuộn `APP-MODULE-SCREEN-HOST` → không kích hoạt scroll-close listener.
  2. Listener `document.addEventListener('scroll', ..., true)` bỏ qua sự kiện scroll có `event.target` nằm trong chính panel menu (không tự đóng khi cuộn nội dung menu), vẫn đóng khi cuộn nền như thiết kế.
  3. `ContextMenuService.close()` trả focus về trigger bằng `focus({ preventScroll: true })` (nếu trigger còn trong DOM) để không gây cuộn ngược.
- Giữ nguyên ID/markup contract (`role=menu/menuitem`, item id), hành vi chuột phải, phím Arrow/Escape/Enter/Tab, click ngoài đóng, mobile bottom-sheet.
- Không sửa gì ngoài shared context-menu (và file bug/handoff). Không `.spec.ts`, không thêm thư viện, không đổi backend/API/DB/style khác.
- Rebuild web (shared thay đổi → `npm run web:build`) và redeploy **chỉ** `docker compose build web && docker compose up -d --no-deps web` (không reset volume/DB/Redis). Kiểm 4 container healthy, `/healthz` 200, `/q/health/ready` 200, served bundle md5 == local.
- Self-check Playwright trên bundle served (`http://localhost:8080`, Desktop `1440×1000`, V2): mở danh sách kho, bấm `#inventory-warehouse-row-menu-<id>` → context menu giữ mở (>500 ms), có đủ mục, chọn mục mở đúng drawer/hành động; chuột phải trên dòng vẫn mở menu; Escape/click ngoài đóng; không cuộn bảng khi mở/đóng; 0 `console.error`. Không ghi dữ liệu QA (không lưu/xóa gì).
- Ghi kết quả thật (file đã sửa, lệnh + log trong `.tmp/`, md5 served/local, kết quả self-check) vào `BUG-786` §5 + handoff §5; trạng thái **Fixed — chờ QA retest** (không tự Verified/Done).

## 2. Write scope

- `src/frontend/shared/components/context-menu/context-menu.component.ts`
- `src/frontend/shared/components/context-menu/context-menu.service.ts`
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-786_row_menu_button_context_menu_closes_on_scroll.md`
- `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-FOLLOWUP2C-DEV.md` (§5)
- Script/log tạm `.tmp/s13-followup2c-dev-*` (không commit)

Không sửa các file Dev gói 1/2 đã hoàn tất, docs PM/Architect/QA/TR/evidence, không commit/push.

## 3. Kiểm chứng & bàn giao

- `npm run web:build` **EXIT 0**; `npm run i18n:check` **EXIT 0** (không đổi i18n nhưng xác nhận); static 0 `.spec.ts`/inline template/emoji/selector `#id` CSS mới.
- `docker compose build web` + `docker compose up -d --no-deps web` EXIT 0; 4 container healthy; `/healthz` 200; `/q/health/ready` 200; served `/modules/inventory/main.js` md5 == local dist (dự kiến đổi md5 do shared chunk/entry đổi; ghi rõ giá trị mới + local).
- Playwright self-check thật như §1; không thay đổi dữ liệu DB.
- Báo PM: kết quả test, md5 mới, thời điểm, file đã sửa, log `.tmp`.

## 4. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | 2026-12-21 | **Accepted — đã bàn giao** | Đã sửa `BUG-786` đúng write scope (2 file shared context-menu + docs `BUG-786`/handoff), giữ nguyên toàn bộ thay đổi working tree hiện có; không commit/push, không reset DB/Redis/volume/container. Kết quả kiểm chứng chi tiết tại §5 (bên dưới) và `BUG-786` §5; trạng thái **Fixed — chờ QA retest** (`TASK-787`/`TR-S13-001`). |

## 5. Kết quả triển khai & kiểm chứng (Developer)

**Ngày / baseline:** 2026-12-21 13:05 SEAST; nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 (chưa commit; giữ nguyên toàn bộ thay đổi gói 1/2 + docs PM/Architect/QA + evidence).

**File code đã sửa (đúng write scope):**

- `D:/Projects/open-erp/src/frontend/shared/components/context-menu/context-menu.component.ts`:
  - `focusActive()` dùng `focus({ preventScroll: true })`.
  - Listener scroll capture: bỏ qua sự kiện scroll có `event.target` nằm trong chính panel menu (`panel.contains(target)`), vẫn đóng khi cuộn nền; giữ nguyên `resize`/`blur`/Arrow/Home/End/Tab/Escape/click ngoài.
  - **Bổ sung cần thiết phát hiện khi self-check:** `fixedContainingBlockOrigin(el)` quy đổi `left/top` viewport sang hệ tọa độ containing block gần nhất có transform/perspective/filter/backdrop-filter/contain/will-change. Lý do: `APP-MODULE-SCREEN-HOST`/`APP-SETTINGS-LAYOUT` nhận `transform: matrix(1,0,0,1,0,0)` tồn dư từ `router-outlet + * { animation: op-route-in … both; }` nên panel `position: fixed` bị render lệch `+268px/+60px`, ra ngoài viewport `1440×1000` (`x=1506`), không bấm được mục nào từ nút `...` ở cột hành động. Không đổi ID/markup/DOM contract/i18n/CSS.
- `D:/Projects/open-erp/src/frontend/shared/components/context-menu/context-menu.service.ts`: `close()` trả focus về trigger bằng `focus({ preventScroll: true })` nếu trigger còn trong DOM.

**Lệnh & kết quả thật:**

| Hạng mục | Kết quả | Log / bằng chứng |
| :--- | :--- | :--- |
| Web build | `npm run web:build` **EXIT 0** (2 lần; lần cuối sau bù offset: 11 lần bundle generation = web + 10 module) | `.tmp/s13-followup2c-dev-web-build.log`, `.tmp/s13-followup2c-dev-web-build2.log`, `.tmp/s13-followup2c-dev-web-build2.exit` |
| i18n | `npm run i18n:check` **EXIT 0** (`vi` 100%, missing 0/extra 0; không đổi i18n) | `.tmp/s13-followup2c-dev-i18n-check.log` |
| Docker rebuild/redeploy web | `docker compose build web` **EXIT 0**; `docker compose up -d --no-deps web` **EXIT 0**; 4 container healthy; `/healthz` **200**; `/q/health/ready` **200** (không `down -v`, không reset volume/DB/Redis, không đụng backend) | `.tmp/s13-followup2c-dev-docker-build-web2.log`, `.tmp/s13-followup2c-dev-docker-up-web2.log`, `.tmp/s13-followup2c-dev-docker-ps2.txt`, `.tmp/s13-followup2c-dev-healthz2.out`, `.tmp/s13-followup2c-dev-ready2.out` |
| md5 served == local | `/modules/inventory/main.js` md5 **`e402d8f6950677a31ccc25fa029ea2f7`** (1,168,964 B) == local (trước sửa `0cea61c562eddf13f273eb983ee01fad`); 10/10 module bundles served == local; `index.html` md5 `4f02624c3626e292a6feb3c1df0751ac` == local | `.tmp/s13-followup2c-dev-served-compare2.log`, `.tmp/s13-followup2c-dev-served/` |
| Playwright self-check served (`localhost:8080`, Desktop `1440×1000`, V2, dòng kho `4ef33425-d3ef-4675-866b-338f96690f24` mã `QA5-GRID-780132`) | Bấm `#inventory-warehouse-row-menu-4ef33425-…`: menu `#inventory-context-menu` mở và giữ mở >1,3s (120/720/1320ms visible), đủ **6 mục** (`view-detail`, `edit`, `toggle-status`, `filter-value`, `audit`, `columns`), focus mục đầu; không phát scroll khi mở; `APP-MODULE-SCREEN-HOST`/`#inventory-warehouse-scroll` không đổi khi mở/đóng; scroll nội bộ panel không đóng; ArrowDown đổi focus, Escape đóng + trả focus trigger; chọn "Xem chi tiết" mở đúng drawer `?drawer=warehouse&id=…&tab=info` rồi đóng không lưu; click ngoài đóng; cuộn nền `#inventory-warehouse-scroll` (`531→555`) đóng; chuột phải trên dòng mở đủ 6 mục giữ mở >650ms; kiểm nhanh SKU row menu giữ mở >750ms 7 mục; **0** `console.error`/`pageerror`/`failedRequests`/`badResponses`; **0** request POST/PUT/PATCH/DELETE. 19/19 checks `true`. | `.tmp/s13-followup2c-dev-selfcheck.log`, `.tmp/s13-followup2c-dev-selfcheck.json`, `.tmp/s13-followup2c-dev-selfcheck.mjs`, `.tmp/s13-followup2c-dev-shots/01-row-button-menu-open.png`, `02-detail-drawer-from-menu.png`, `03-right-click-menu.png`, probe trước sửa `.tmp/s13-followup2c-dev-debug.json` |

**Giới hạn / chưa kiểm:** chỉ Desktop `1440×1000` trên bundle served; chưa Mobile `390×844` (bottom-sheet), F5/Back/Forward; không chạy lại backend tests (không sửa backend); không ghi dữ liệu QA. Root cause gốc của offset vị trí là transform tồn dư từ animation `op-route-in` ở Core CSS — đã bù trong shared context-menu (trong scope), đề xuất PM/Architect cân nhắc xử lý gốc ngoài write scope. Chờ QA retest `TASK-787` cập nhật `TR-S13-001` + ảnh/md5 mới; **không tự Verified/Done**. Docs đã cập nhật: `BUG-786` (header + §5 kết quả + §6 lịch sử 0.2), handoff này (§4 + §5).
