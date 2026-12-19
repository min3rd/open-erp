# [HANDOFF-S13-REWORK4-FIX2] Work order PM → `sdlc-developer` (Web `TASK-769`) & `sdlc-qa` retest (`TASK-770`): Fix round 2 Rework 4 Sprint 13 (`BUG-744` High + `BUG-745` Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK4-FIX2` / Sprint 13 — Rework 4 fix round 2 (2026-12-19) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer` (`TASK-769` web)** → `sdlc-qa` retest (`TASK-770`) sau khi có handoff Dev `-FIX2-WEB`; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-19 / `sdlc-pm` / `sdlc-developer` (`TASK-769`) → `sdlc-qa` (`TASK-770`); kết quả QA báo PM (`TASK-771` / `REV-S13-005`) |
| Item liên quan | [TASK-769](./TASK-769_dev_web_ui_rework4.md) (web) · [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (QA retest) · [TASK-768](./TASK-768_dev_backend_rework4.md) (BE — không đổi ở vòng này) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) · [BUG-744](./BUG-744_aging_duplicate_row_id.md) (High) · [BUG-745](./BUG-745_warehouse_error_focus_not_moved.md) (Medium) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 ([READ-S13-001](../00_READING_GUIDE.md) §10.1, §10.11–§10.12) — **Owner-directed**; PM gate QA retest FIX1 `TR-S13-001` **6.0 Not Accepted — Fail** (13/13 bug FIX1 Verified — Done; P0 16 Pass / 4 Fail; 2 defect mới `BUG-744` High + `BUG-745` Medium Open → còn High mở mới); nghiệm thu khách hàng/reviewer độc lập **Pending** (PM/Dev/QA không tự ký thay) |
| Input bắt buộc (đọc trước khi sửa/test) | [READ-S13-001](../00_READING_GUIDE.md) **2.2 §10.10–§10.12** · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **6.0 §13** (nhất là §13.3–§13.5, §13.7 flow `AC-18`/`AC-19`/`AC-20`) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **4.1** · [BUG-744](./BUG-744_aging_duplicate_row_id.md) · [BUG-745](./BUG-745_warehouse_error_focus_not_moved.md) · [00_HANDOFF-S13-REWORK4-FIX1-WEB.md](./00_HANDOFF-S13-REWORK4-FIX1-WEB.md) 0.1 · [00_HANDOFF-S13-REWORK4-FIX1-QA.md](./00_HANDOFF-S13-REWORK4-FIX1-QA.md) 0.1 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 §8 stable ID, §9 QA hooks · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 |
| Quy tắc bắt buộc | [AGENTS.md](../../../../AGENTS.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [agent_developer.md](../../../../.agents/rules/agent_developer.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) |

> **Tính chất:** work order **fix round 2** sau khi QA retest FIX1 cập nhật `TR-S13-001` **6.0 — Fail** (13/13 bug `BUG-731..743` Verified — Done; 20 AC P0 16 Pass / 4 Fail; 2 defect mới `BUG-744` High + `BUG-745` Medium Open; không có Critical). Vòng này chỉ sửa **2 bug web** (`BUG-744`, `BUG-745`) trên `TASK-769`, rebuild chỉ `openerp-web`, rồi QA retest `TASK-770` cập nhật **cùng một `TR-S13-001` canonical lên 7.0** (giữ lịch sử 1.0–6.0), evidence mới **chỉ** `08_testing/evidence/rework4-2026-12-18/retest2/`. Không đóng bug/Done khống; không hạ mức; khách hàng/reviewer độc lập **Pending**; PM `TASK-771`/`REV-S13-005` chỉ mở sau khi QA retest đạt thật.

---

## 1. Mục tiêu, baseline và phạm vi

1. Sửa **tận gốc** 2 defect QA retest FIX1 (vòng này web-only, không đổi backend/DB):
   - **`BUG-744` (High, AC-S13-004-19 + AC-S13-004-20 + AC-S13-004-24)** — báo cáo Aging trùng `#id` dòng khi nhiều kho có cùng SKU/lô/bucket **và** cùng số lượng; `compositeRowKeys`/`rowFingerprint` trong `inventory-data-view.component.ts` không phân biệt dòng chỉ khác kho khi nội dung băm trùng. Phải đảm bảo **mọi row/cell/row-menu `#id` duy nhất tuyệt đối** (`rowCount == uniqueRowIds`, `dupIds=[]`), giữ ổn định/đúng chuẩn `kebab-case`, không phá canonical ID của XNT (`<sku_id>`), warehouses/stock/receipts hoặc hành vi lọc/sort/F5/Back/Forward/context menu.
   - **`BUG-745` (Medium, AC-S13-004-18 + AC-S13-004-05)** — drawer tạo kho (`inventory-warehouse-drawer.component.ts`) khi Save rỗng/thiếu trường bắt buộc hiển thị lỗi inline + giữ dữ liệu nhưng không chuyển focus về trường lỗi đầu (`document.activeElement` vẫn là `inventory-warehouse-drawer-save` thay vì `inventory-warehouse-drawer-input-code`). Sửa focus-first-error giống các form khác (`focusInventoryElement` có sẵn trong `inventory-confirm-escape.ts` hoặc helper tương đương), không gửi request; kiểm Desktop + Mobile; rà nhanh các drawer tạo/sửa khác nếu có cùng lỗi (ghi rõ nếu phát hiện, không mở rộng phạm vi lớn).
2. **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 BE/WEB **chưa commit** (không commit/push); 4 container healthy: `openerp-postgres-primary` `32cec72a…`, `openerp-redis` `16dfcf31…`, `openerp-backend` `3a6a2a92…` (image `sha256:d62020a7…`), `openerp-web` `60b3059a…` (image `sha256:5641030f…`; served `/modules/inventory/main.js` md5 `c266459465d168dc5945c5eef139d0f1`, `/i18n-inventory/{vi,en}.json` 200); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (79 migration, **không tạo/sửa migration**); **tuyệt đối không reset/xóa/restart** DB `openerp`, Redis, volume hay `openerp-postgres-primary`/`openerp-redis`/`openerp-backend`; chỉ rebuild/restart app container **`openerp-web`** sau khi build xong.
3. **Dữ liệu QA hiện có (không reset):** tenant `qa-s22-demo` đã có nhiều kho cùng giữ `QA4-SKU-NONE` (lô trống, bucket `NO_EXPIRY`, cùng số lượng 3 — QA xác nhận 3 dòng trùng `#id` tại `retest1/desktop/ac-19-04-aging-desktop-table.png`), nên có thể tái hiện BUG-744 ngay không cần seed thêm; nếu cần thêm dữ liệu, tạo qua API/UI thật, không xóa/reset dữ liệu. Fixtures 5 vai V1–V4 + NEG và credential fixture `.tmp/qa-s22-r3-creds.json` (chỉ đọc trong shell, **không in/copy password/token/JWT/hash/secret vào docs/log/evidence/script deliverable**); Playwright `e2e/node_modules`; script/log Dev đặt tại `.tmp/s13-rework4-fix2-*` (không commit); ảnh Dev tại `.tmp/s13-rework4-fix2-shots/` (không phải evidence QA).
4. **Ngoài phạm vi:** không đổi scope/AC (`CONF-S13-004` 0.1 giữ nguyên); không chạm backend Java/tests/`pom.xml`/migration/`src/backend/**`/`src/frontend/shared/**`/module khác/`plugin.json`/`.agents/**`; không sửa BA/CONF/design/guide/reading guide/`TR-S13-001`/`TP-S13-001`/`docs/project_management/**`; không sửa `TASK-768/770/771`/`FEAT-85`/`BUG-731..743`; không mở `FEAT-76`/Blocked; không tạo TR thứ hai.

---

## 2. Yêu cầu sửa cụ thể & kiểm chứng bắt buộc (Dev `TASK-769`)

### 2.1. `BUG-744` — Aging duplicate row `#id` (High)

- **Nguyên nhân gốc (QA chỉ ra):** `plugins/inventory/web/src/app/components/inventory-data-view.component.ts` (`compositeRowKeys`/`rowFingerprint`, khoảng dòng 340–368): base key `rowKeyFields = ['sku_id','lot_id','bucket']`; `rowFingerprint` chỉ băm các field nội dung row (`sku_id, lot_id, sku_code, lot_no, on_hand_qty, bucket`). Hai dòng khác kho nhưng cùng SKU/lô/bucket/số lượng → fingerprint giống nhau → cùng `#id` dòng/cell/row-menu (`inventory-report-list-table-row-<sku>-NO_EXPIRY-1hwss5g`…).
- **Yêu cầu sửa tận gốc (web-only):**
  1. Kiểm tra row API Aging có trường định danh kho (`warehouse_id`/`warehouse_code`/`warehouse_name`) không (đọc DTO/response thật). Nếu có: đưa vào `rowKeyFields`/`rowFingerprint` để rowKey phân biệt kho (ưu tiên khóa ổn định theo dữ liệu).
  2. Nếu API không trả trường kho/không đủ phân biệt: bảo đảm **tính duy nhất tuyệt đối** bằng hậu tố phân biệt xác định (ví dụ counter/index trong nhóm trùng sau khi sort ổn định, hoặc hash toàn bộ row cộng index) — **không được để hai row/cell/action trùng `#id`** trong mọi trường hợp dữ liệu trùng hoàn toàn.
  3. Giữ canonical ID hiện có cho XNT (`<sku_id>`/field canonical), warehouses/stock/receipts/reports khác; không đổi schema ID chung theo cách phá vỡ selector QA/guide hiện hành. ID ASCII `kebab-case`, không ngẫu nhiên theo thời gian; cùng dữ liệu/URL phải cho cùng ID (F5/Back/Forward/sort/filter ổn định).
  4. Bảo đảm row selection/context menu/row drawer mở đúng dòng (không bị trùng selector), cell và row-menu IDs cũng duy nhất.
  5. **Không** sửa backend trong vòng này; nếu thực sự cần backend mới xử lý được, báo PM thay vì tự sửa ngoài scope.
- **Kiểm chứng bắt buộc (browser thật Desktop `1440×1000` + Mobile `390×844`, selector `#id`):**
  - Mở `/settings/apps/inventory/reports?report=aging` trên dữ liệu hiện có (≥2 kho cùng SKU/lô/bucket/số lượng): `rowCount == uniqueRowIds`, `dupIds=[]`, 0 phần tử trùng `id` trong DOM bảng (kể cả cell/row-menu/action); lọc bucket `NO_EXPIRY` vẫn 0 trùng; sort/filter/F5/Back/Forward giữ đúng; mở dòng/context menu/chọn dòng không nhầm.
  - Regression: XNT/warehouse/stock/receipts/report rows IDs canonical không đổi; 0 `console.error`, 0 pageerror, overflow=0; số dòng/ảnh evidence mới ghi vào handoff.
  - Kỳ vọng retest QA: `AC-19` + tiêu chí stable ID của `AC-20` Pass trở lại; `AC-24` không còn High mở sau khi BUG-744 Verified.

### 2.2. `BUG-745` — Warehouse drawer focus trường lỗi đầu (Medium)

- **Nguyên nhân gốc (QA chỉ ra):** `inventory-warehouse-drawer.component.ts` sau validate lỗi không gọi focus phần tử lỗi đầu; `document.activeElement` còn ở nút Save `inventory-warehouse-drawer-save`. Các form khác đã có focus management (SKU/transfer/scan/home).
- **Yêu cầu sửa tận gốc:**
  1. Sau khi validate thất bại (Save rỗng hoặc thiếu trường bắt buộc), sau khi lỗi inline render xong, focus trường lỗi đầu tiên theo thứ tự form: `inventory-warehouse-drawer-input-code` (nếu lỗi code) → `inventory-warehouse-drawer-input-name` …; dùng helper `focusInventoryElement` sẵn có (`inventory-confirm-escape.ts`) hoặc tương đương (retry nếu cần sau render).
  2. Giữ nguyên dữ liệu đã nhập, lỗi inline hiển thị cạnh trường, **không gửi request** khi validation fail; không vỡ Esc/confirm/drawer.
  3. Rà nhanh các drawer tạo/sửa khác (issue/receipt/policy/period/sku/transfer) xem có cùng lỗi focus-first-error không; nếu có lỗi nhỏ trong scope web, sửa luôn và ghi rõ trong handoff (không mở rộng thành refactor lớn).
- **Kiểm chứng bắt buộc (Desktop `1440×1000` + Mobile `390×844`, selector `#id`):**
  - V2 mở `/settings/apps/inventory/warehouses?drawer=create` → Save rỗng: `document.activeElement.id === 'inventory-warehouse-drawer-input-code'`; lỗi inline `code`/`name` hiển thị, dữ liệu giữ, không POST; nhập `code` rồi Save thiếu `name`: focus trường lỗi đầu còn lại; nhập hợp lệ → tạo thành công; Mobile tương tự + overflow=0, touch plugin-owned ≥40px.
  - 0 `console.error`/pageerror; không phát sinh request khi Save lỗi validation.

### 2.3. Build / i18n / container / static (bắt buộc)
- `npm run inventory:ui:build` **EXIT 0**; `npm run web:build` **EXIT 0**; ghi log `.tmp/s13-rework4-fix2-inventory-build.log`, `-web-build.log`; ghi `modules/inventory/main.js` size/md5.
- i18n giữ 996 key/file parity 4 file plugin + mirror public (nếu không đổi key, md5 giữ; nếu đổi phải chạy `node scripts/sync-inventory-i18n.mjs` + kiểm parity 6 file, không emoji).
- `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryContractTest` → ghi kết quả thật (kỳ vọng 4/0/0/0).
- Chỉ rebuild/restart **`openerp-web`** (`docker compose build web`; `docker compose up -d web`; không chạm container khác); xác nhận healthy, `/` 200, `/modules/inventory/main.js` + `/i18n-inventory/{vi,en}.json` 200, **md5 served == local dist**; lưu log `.tmp/s13-rework4-fix2-docker-*.log`, container/md5 vào handoff.
- Static self-check: 0 `.spec.ts`, 0 inline template, 0 `newUuid()`/`crypto.randomUUID`/`idempotency_key`/`fetch()`/`console.error`/`size=100` mới, 0 emoji, 0 selector `#id` trong CSS, 0 migration mới/đổi (79 file `V12.12.0`), 0 sửa ngoài write scope (`src/backend`, shared/Core, module khác, `plugin.json`, `.agents`, design/BA/CONF/guide/reading guide/TR/TP/docs PM); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 0 lỗi (sau cập nhật docs trong scope).
- **Không `git commit`/`git push`**; không secret trong docs/log/script/evidence; không reset/xóa DB/Redis/volume; không restart postgres/redis/backend.

---

## 3. Write scope Dev (`TASK-769` vòng 2)

- `plugins/inventory/web/src/**` (chỉ file cần cho BUG-744/745 + regression liên quan).
- `docs/sprints/sprint_13_plugin_inventory/07_items/TASK-769_dev_web_ui_rework4.md` (append version **0.8**, giữ 0.1–0.7; trạng thái `In Review — fix round 2 (Owner-directed)`, không Done/QA Pass).
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-744_aging_duplicate_row_id.md`, `BUG-745_warehouse_error_focus_not_moved.md` (thêm mục Triển khai Developer + lịch sử 0.2; header **`Fixed — chờ QA retest`**, không Done/Verified).
- Tạo `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-FIX2-WEB.md` 0.1 (file đổi, nguyên nhân gốc + bản sửa, kiểm chứng browser Desktop+Mobile, log/md5/container, giới hạn).
- **Không sửa:** `TR-S13-001`, `TP-S13-001`, reading guide, `TASK-768/770/771`, `FEAT-85`, `BUG-731..743`, BA/CONF/design/guide/docs PM/.agents, backend Java/test/pom, migration, `src/backend/**`, shared/Core, module khác, `plugin.json`.

---

## 4. Bàn giao & QA retest (sau handoff Dev)

1. Dev bàn giao `00_HANDOFF-S13-REWORK4-FIX2-WEB.md` 0.1 + `TASK-769` 0.8 + 2 bug `Fixed — chờ QA retest`; PM đối soát độc lập (log/build/static/browser verify/container/md5) rồi giao QA.
2. QA `TASK-770` retest:
   - Retest **BUG-744** (`AC-19` + stable-ID `AC-20`) và **BUG-745** (`AC-18`) Desktop `1440×1000` + Mobile `390×844` có ảnh/JSON mới.
   - Retest lại **các AC P0 liên quan/từng Fail**: `AC-S13-004-18`, `19`, `20`, `24`; regression toàn bộ **20 AC P0** (không kế thừa Pass 6.0) + trạng thái 4 AC P1 `Not Run` khung; kiểm nhanh regression 13 bug FIX1 (`BUG-731..743`) vẫn Verified (hoặc ghi rõ phần retest lại).
   - Chạy lại backend test kỳ vọng 39/0/0/0 (PG `openerp_test_s13_r4` + Redis thật), static, check-docs.
   - Cập nhật **cùng một `TR-S13-001` canonical từ 6.0 → 7.0** (giữ lịch sử 1.0–6.0 + §1–§14; thêm mục nội dung `## 15. Retest FIX2 ... (bản 7.0)` — hoặc cấu trúc tương đương rõ ràng, đổi mục lịch sử hiện tại thành `## 16. Lịch sử phiên bản` + dòng 7.0; `check-docs` 0 lỗi); evidence mới **chỉ** `08_testing/evidence/rework4-2026-12-18/retest2/` (không sửa/xóa 228 file cũ + 221 file `retest1/`); `TP-S13-001` lên **4.2** nếu cần; cập nhật `BUG-744/745` (Pass thật → `Verified — Done` có evidence; Fail → giữ Open + bug mới trong dải còn trống `BUG-746..760` — 15 số); cập nhật `TASK-770` version 0.8 `In Review — QA retest FIX2 đã thực thi, chờ PM gate`.
   - **QA chỉ Pass** khi: 2/2 bug mới Verified; 20/20 AC P0 Pass; 4 AC P1 Not Run khung; **0 Critical/High mở** trong phạm vi Rework 4; backend 39/0/0/0; static/i18n/check-docs sạch; 0 app `console.error`; Dual-Mode overflow 0; touch mobile plugin-owned ≥40px; ảnh mới nhúng đủ; 0 secret; một TR canonical 7.0. Còn Critical/High/Fail → verdict **Fail**, báo PM danh sách mở để lặp fix.
   - QA write scope vòng 2: `08_testing/**` (TR 7.0, TP, `evidence/rework4-2026-12-18/retest2/**`), `07_items/TASK-770`, `07_items/BUG-744/745`, bug mới `BUG-746..760`, script/log `.tmp/s13-qa-rework4-retest2*`; không sửa code/design/BA/CONF/guide/reading guide/docs PM/.agents/TASK-768/769/771/FEAT-85/TR history/evidence cũ; không commit/push; không reset DB/Redis/volume/container; 0 secret.
3. **Sau QA Pass thật:** PM rà soát yêu cầu BA 4 vai + benchmark (`BENCH-S13-002`, `ANL-S13-002..006` — chỉ cập nhật tăng version nếu thiếu/sai nghiệp vụ thực tế, không phá AC đã chốt) → PM `TASK-771` (`UG-S13-INV-001` **2.0** ảnh UI/flows mới theo 4 vai desktop/mobile, `TEMPLATE.md` nếu cần, `REV-S13-005` gate DoD, cập nhật reading guide + `docs/project_management/{changelog,task_board,work_log}.md`, đóng `FEAT-85`/`TASK-761..771` đúng trạng thái thật, `check-docs.mjs` 0 lỗi). Mọi gate ghi nguồn **Owner-directed (Chủ dự án 2026-12-18/tiếp nối 2026-12-19)**, baseline, người quyết định; nghiệm thu khách hàng/reviewer độc lập **Pending**; PM không tự ký; **không commit/push** khi chưa có chỉ thị riêng.

---

## 5. Tiêu chí chấp nhận fix round 2

1. `BUG-744` High và `BUG-745` Medium được QA retest **Pass** có evidence Desktop + Mobile trong `TR-S13-001` 7.0 (hoặc ghi trung thực Fail + bug mới; không Pass khống).
2. **0 bug `Critical`/`High` mở** trong phạm vi Rework 4 (sau khi BUG-744 Verified).
3. 20/20 AC P0 Pass có bằng chứng luồng end-to-end 4 vai + NEG (không kế thừa 6.0); 4 AC P1 `Not Run` khung rõ.
4. Backend tests 39/0/0/0 trên PG/Redis thật; static/i18n/check-docs sạch; 0 raw key/UUID/ISO; 0 app console.error; overflow=0; touch mobile plugin-owned ≥40px; 0 secret; ảnh mới nhúng đủ; một TR canonical 7.0.
5. Khách hàng/reviewer độc lập vẫn **Pending**; PM `TASK-771`/`REV-S13-005` mở sau khi QA retest đạt thật.

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-pm` | Lập work order fix round 2 sau PM gate QA retest FIX1 `TR-S13-001` 6.0 **Not Accepted — Fail**: sửa web-only `BUG-744` (High, Aging trùng `#id` dòng) + `BUG-745` (Medium, focus lỗi đầu drawer kho) trên `TASK-769`; QA retest `TASK-770` → `TR-S13-001` 7.0, evidence `retest2/`; write scope/bất biến/kiểm chứng/tiêu chí chấp nhận | **Issued — Ready for `sdlc-developer` (`TASK-769`)** |
