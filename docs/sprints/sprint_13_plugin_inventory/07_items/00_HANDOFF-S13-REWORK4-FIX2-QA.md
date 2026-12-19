# [HANDOFF-S13-REWORK4-FIX2-QA] Work order PM → `sdlc-qa` retest `TASK-770` (fix round 2): `BUG-744` High + `BUG-745` Medium, regression 20 AC P0 + 4 AC P1 khung/Not Run → `TR-S13-001` canonical **7.0**

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK4-FIX2-QA` / Sprint 13 — Rework 4 QA retest FIX2 (2026-12-19) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-qa`**; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-19 / `sdlc-pm` / `sdlc-qa` (`TASK-770`); kết quả báo PM (`TASK-771` / `REV-S13-005`) |
| Item liên quan | [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) · [TASK-769](./TASK-769_dev_web_ui_rework4.md) (FIX2 web) · [TASK-768](./TASK-768_dev_backend_rework4.md) (BE không đổi FIX2) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) · [BUG-744](./BUG-744_aging_duplicate_row_id.md) (High, Fixed — chờ QA retest) · [BUG-745](./BUG-745_warehouse_error_focus_not_moved.md) (Medium, Fixed — chờ QA retest) · [BUG-731..743](./BUG-731_audit_before_after_raw_uuid_iso.md) (Verified — Done, TR 6.0) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18, tiếp nối 2026-12-19 ([READ-S13-001](../00_READING_GUIDE.md) §10.1, §10.11–§10.13) — **Owner-directed**; PM gate QA retest FIX1 `TR-S13-001` **6.0 Not Accepted — Fail**; PM đã kiểm chứng độc lập FIX2 và **PM review OK** (chấp nhận handoff `-FIX2-WEB` 0.1) → giao QA retest; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM/Dev/QA không tự ký thay) |
| Input bắt buộc (đọc trước khi test) | [READ-S13-001](../00_READING_GUIDE.md) **2.3 §10.10–§10.13** · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **6.0 §13** (nhất là §13.3–§13.5, §13.7 flow `AC-18`, `AC-19`, `AC-20`, `AC-24`; quy ước §13.9) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **4.1** · [BUG-744](./BUG-744_aging_duplicate_row_id.md) 0.2 · [BUG-745](./BUG-745_warehouse_error_focus_not_moved.md) 0.2 · [00_HANDOFF-S13-REWORK4-FIX2.md](./00_HANDOFF-S13-REWORK4-FIX2.md) 0.1 · [00_HANDOFF-S13-REWORK4-FIX2-WEB.md](./00_HANDOFF-S13-REWORK4-FIX2-WEB.md) 0.1 · [00_HANDOFF-S13-REWORK4-FIX1-QA.md](./00_HANDOFF-S13-REWORK4-FIX1-QA.md) 0.1 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 §8/§9 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 |
| Quy tắc bắt buộc | [AGENTS.md](../../../../AGENTS.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) |

> **Tính chất:** QA retest **fix round 2 (`FIX2`)** sau PM gate QA retest FIX1 `TR-S13-001` **6.0 — Fail** (13/13 bug `BUG-731..743` Verified — Done; `BUG-744` High + `BUG-745` Medium Open; P0 16 Pass/4 Fail; 0 Critical). Vòng này retest **2 bug mới** + regression **toàn bộ 20 AC P0** + trạng thái **4 AC P1** khung/Not Run + kiểm nhanh 13 bug FIX1; cập nhật **cùng một `TR-S13-001` canonical 6.0 → 7.0** (giữ lịch sử 1.0–6.0), evidence mới **chỉ** `08_testing/evidence/rework4-2026-12-18/retest2/`. **Chỉ Pass** khi 2/2 bug mới Verified, 20/20 AC P0 Pass, 4 P1 Not Run khung, **0 Critical/High mở**; còn Fail → verdict Fail, không sign-off, báo PM danh sách mở để lặp fix. Khách hàng/reviewer độc lập **Pending**.

---

## 1. Baseline & môi trường sau FIX2 (PM đã kiểm chứng thật)

- Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 + FIX2 **chưa commit** (không commit/push).
- 4 container healthy: `openerp-postgres-primary` `32cec72a…`, `openerp-redis` `16dfcf31…`, `openerp-backend` `3a6a2a92…` (image `sha256:d62020a7…`, **không chạm FIX2**), `openerp-web` **`5db707c78602…`** (image `sha256:cef40f5d…`, chỉ web rebuild FIX2); HTTP `/` 200, `/healthz` 200, `/modules/inventory/main.js` 200 (924,650 B), `/i18n-inventory/{vi,en}.json` 200; **md5 served == local dist**: `main.js 6c3802a4c0625764a6c1e8775c699c01`, `vi fd2de32d…`, `en 1c0c43d9…`. `/q/health/ready` backend 200.
- Tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (79 migration, 0 mới/đổi); **không reset/xóa DB `openerp`, Redis, volume hay container postgres/redis/backend**; chỉ đọc credential fixture `.tmp/qa-s22-r3-creds.json` trong shell, **không ghi password/token/JWT/hash/secret vào docs/log/evidence/script**.
- Dữ liệu hiện có (giữ nguyên, không reset): fixtures QA 5.0 + FIX1 + `retest1` + FIX2; Dev FIX2 tạo thêm **6 kho nháp `QA4F2*` ACTIVE** không tồn kho (`QA4F2D-RBVH`, `QA4F2M-RBVH`, `QA4F2D/M-MCAI`, `QA4F2D/M-OY7T` — xem handoff `-FIX2-WEB` §5; warehouses tăng 12 → 18), cùng nhóm dòng Aging `QA4-SKU-NONE` lô trống `NO_EXPIRY` tồn 3 (nhiều kho) vẫn còn để tái hiện BUG-744; cần dữ liệu mới thì tạo qua API/UI thật, không xóa/reset.
- 12 file web đã sửa FIX2 (`plugins/inventory/web/src/**`): `inventory-data-view.component.ts` (BUG-744 `compositeRowKeys`), `inventory-confirm-escape.ts` (`focusFirstInventoryField`), `inventory-warehouse-drawer.component.ts` (BUG-745 `fieldFocusOrder` + focus-first-error), và rà nhanh focus-first-error 9 form: issue, receipt, policy, period, create, location, bin-freeze, lot, reverse. **Không sửa backend Java/test/pom/migration/shared/Core/module khác** (PM kiểm mtime sau cutoff FIX2 = 0 file Java/test; chỉ `target/` build artifacts).

---

## 2. Phạm vi QA retest FIX2 (`TASK-770`)

### 2.1. Retest 2 bug mới (bắt buộc, Desktop `1440×1000` + Mobile `390×844`, selector `#id`, ảnh mới)
1. **`BUG-744` (High) — Aging duplicate row `#id`**:
   - `/settings/apps/inventory/reports?report=aging` trên dữ liệu hiện có (≥3 dòng `QA4-SKU-NONE` lô trống `NO_EXPIRY` tồn 3 khác kho): `rowCount == uniqueRowIds`, `dupIds=[]`, **0 phần tử trùng `id` trong DOM bảng** (row/cell/badge/action/row-menu, kể cả toàn trang nếu hợp lý); lọc bucket `NO_EXPIRY` vẫn 0 trùng (+ vài bucket khác/không lọc); sort cột asc/desc, filter, F5, Back/Forward giữ trạng thái URL + không trùng; row selection/context menu/row drawer mở đúng dòng (kiểm 2 dòng trùng nội dung khác nhau bằng `#id`).
   - Regression canonical ID: XNT (`<sku_id>`), warehouses/stock/receipts/reports khác không đổi so với 6.0; không phá AC-19/AC-20.
   - Ghi rõ ID cụ thể các dòng `QA4-SKU-NONE` (`…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`, `…-NO_EXPIRY-1hwss5g-2`) và kết quả sort/F5/context menu.
   - Đối chiếu ghi chú của Dev (handoff §4): dữ liệu trùng nội dung hoàn toàn phân biệt bằng thứ tự xác định; nếu QA phát hiện trùng/không ổn định khi sort/F5/filter → verdict Fail + bug mới.
2. **`BUG-745` (Medium) — Warehouse drawer focus lỗi đầu**:
   - V2 `/settings/apps/inventory/warehouses?drawer=create` → Save rỗng: `document.activeElement.id === 'inventory-warehouse-drawer-input-code'`, lỗi inline `code`/`name` hiển thị, giữ dữ liệu, **0 request**; nhập `code` rồi Save thiếu `name`: `activeElement === 'inventory-warehouse-drawer-input-name'`, giữ `code`, 0 request; nhập hợp lệ → tạo thành công (dùng dữ liệu nháp hợp lệ, không reset DB); Desktop + Mobile, overflow=0, touch plugin-owned ≥40px, 0 app `console.error`/pageerror.
   - Rà nhanh (khuyến nghị, không bắt buộc thay regression): vài form đã sửa focus-first-error (policy/period/location/create hoặc issue/receipt), ghi rõ nếu phát hiện lỗi; nếu lỗi trong scope AC P0 → bug mới.

### 2.2. Regression & trạng thái AC
- **Regression toàn bộ 20 AC P0** (`AC-S13-004-01..14`, `16..20`, `24`) theo luồng end-to-end 4 vai V1–V4 + vai phủ định NEG, Dual-Mode Desktop `1440×1000` + Mobile `390×844` — **không kế thừa Pass 6.0**; đặc biệt các AC từng Fail: `AC-18` (BUG-745), `AC-19` (BUG-744), `AC-20` (BUG-744 stable ID), `AC-24` (0 High mở); kiểm trực quan tiêu chí "giao diện hoàn thiện, thân thiện".
- **4 AC P1** (`15,21,22,23`): giữ trạng thái `Not Run` khung rõ ràng, không Pass P0.
- **Kiểm nhanh 13 bug FIX1 (`BUG-731..743`)**: xác nhận vẫn `Verified — Done` (retest lại phần nhạy cảm: BUG-734/736 QC, BUG-737 cột, BUG-741/743 nếu thấy cần; không cần lặp toàn bộ 52 bước nếu không có thay đổi liên quan, nhưng ghi rõ phần nào retest lại và kết quả).
- Lưu ý Dev FIX2 có sửa focus-first-error ở issue/receipt/policy/period/create/location/bin-freeze/lot/reverse → các luồng AC-08..AC-17 liên quan cần được chạy regression thật.

### 2.3. Backend / static / docs / evidence
- `mvn -f plugins/pom.xml -pl inventory test` trên PostgreSQL thật `openerp_test_s13_r4` + Redis thật index 1 → kỳ vọng **39/0/0/0** (ghi kết quả thật).
- Static: 0 `.spec.ts`, 0 inline template, 0 forbidden mới, i18n 6 file 996 parity, 0 emoji, 0 guard `inventory:stock:write`, 79 migration `V12.12.0` không đổi, 1 TR canonical, evidence cũ intact, allowed scope.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 0 lỗi; scope check `git status --short -uall` delta QA chỉ trong write scope; secret scan 0 finding.

### 2.4. Quy ước cập nhật `TR-S13-001` canonical 6.0 → **7.0** (giữ lịch sử)
- Cập nhật **tại chỗ** `08_testing/01_TR-S13-001_inventory_acceptance.md`: header/metadata bản **7.0** (giữ note 6.0/5.0 làm lịch sử, không sửa nội dung lịch sử 1.0–6.0); **giữ toàn bộ §1–§14** (bản 6.0 kết thúc bằng `## 14. Lịch sử phiên bản` — giữ nguyên nội dung lịch sử, đổi tiêu đề mục lịch sử hiện tại thành `## 16. Lịch sử phiên bản` và thêm dòng 7.0, hoặc cấu trúc tương đương rõ ràng); thêm mục nội dung mới **`## 15. Retest FIX2 ... (bản 7.0)`** gồm: baseline/lệnh/fixtures, backend, static, scope/secret, retest `BUG-744`/`BUG-745` (bảng bước Pass/Fail + evidence), defect mới (nếu có), verdict 24 AC, flow bug/flow AC, giới hạn/Not Run, check-docs/scope, kết luận verdict; **ảnh mới nhúng đầy đủ trong TR theo luồng**.
- `TP-S13-001`: tăng lên **4.2** nếu thêm kế hoạch retest FIX2 (giữ §11/§12).
- Evidence mới **chỉ** tại `08_testing/evidence/rework4-2026-12-18/retest2/` — **không sửa/xóa** 228 file cũ `{setup,ops,admin}` và 221 file `retest1/`; ảnh chụp theo luồng (không chụp chức năng rời rạc), đặt tên rõ ràng; đếm và ghi rõ tổng PNG/dữ liệu, đối soát không thiếu/orphan, tất cả được tham chiếu trong TR 7.0 theo quy ước đã thống nhất ở 6.0 §13.2b.
- Bug: `BUG-744`/`BUG-745` cập nhật `Verified — Done` **chỉ khi** retest Pass thật có evidence (kèm lịch sử 0.3); nếu Fail → giữ `Open` + cập nhật lịch sử + tạo bug mới trong dải còn trống **`BUG-746..760`** (15 số; hết thì PM reserve thêm dải mới).
- `TASK-770`: append version **0.9** (giữ 0.1–0.8), trạng thái `In Review — QA retest FIX2 đã thực thi, chờ PM gate (TASK-771/REV-S13-005)` — **không Done/Closed/Approved**.
- **QA chỉ kết luận Pass** khi: 2/2 bug mới Verified; **20/20 AC P0 Pass**; 4 AC P1 Not Run khung; **0 Critical/High mở** trong phạm vi Rework 4; backend 39/0/0/0; static/i18n/check-docs sạch; 0 app `console.error`; Dual-Mode overflow 0; touch mobile plugin-owned ≥40px; 0 raw key/UUID/ISO; ảnh nhúng đủ; 0 secret; một TR canonical 7.0. Còn Critical/High/Fail → verdict **Fail**, không sign-off, báo PM danh sách mở để lặp fix → retest.

---

## 3. Write scope QA (`TASK-770` vòng 2) & bất biến

- `docs/sprints/sprint_13_plugin_inventory/08_testing/**` (TR 7.0 tại chỗ, TP 4.2 nếu cần, `evidence/rework4-2026-12-18/retest2/**`), `07_items/TASK-770_qa_tr_canonical_rework4_fullflow.md`, `07_items/BUG-744_aging_duplicate_row_id.md`, `07_items/BUG-745_warehouse_error_focus_not_moved.md`, bug mới `07_items/BUG-746..760_*.md` (nếu có); script/log/state `.tmp/s13-qa-rework4-retest2*` (không commit).
- **Không sửa:** code `plugins/**`, `src/**`, `scripts/**`; design/BA/CONF/guide/reading guide/docs PM/`.agents/**`; `TASK-768/769/771`; `FEAT-85`; `BUG-731..743` (giữ Verified — Done; có thể ghi note kiểm nhanh vào TASK-770/TR, không cần sửa bug file); TR/evidence lịch sử 1.0–6.0, 228 file cũ, 221 file `retest1/`; handoff files.
- **Không `git commit`/`git push`**; không reset/xóa/restart DB `openerp`, Redis, volume hay 4 container; không in/copy secret vào docs/evidence/log; chỉ đọc credential fixture trong shell.

---

## 4. Báo cáo lại PM

Trả lời bằng tiếng Việt, ngắn gọn, có thể kiểm chứng: verdict thật; kết quả retest 2 bug mới + regression 20 AC P0 (+ 4 P1 Not Run khung) + kiểm nhanh 13 bug FIX1; số flow/bước Pass/Fail/Not Run; số PNG/evidence mới (và 228 + 221 file cũ intact); backend/static/check-docs/scope/secret; bug mới (nếu có); file đã cập nhật/tạo (đường dẫn tuyệt đối); giới hạn/Not Run; xác nhận không commit/push, không chạm DB/Redis/volume/container; việc tiếp theo cho PM (`TASK-771`/`REV-S13-005`).

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-pm` | Lập work order QA retest FIX2 sau PM kiểm chứng độc lập FIX2 web (`-FIX2-WEB` 0.1; build/contract/i18n/docker-web/static/browser Dev 132/132 đạt) → **PM review OK**; phạm vi: `BUG-744` High + `BUG-745` Medium, regression toàn bộ 20 AC P0 + 4 AC P1 khung/Not Run, kiểm nhanh 13 bug FIX1; `TR-S13-001` canonical 6.0 → 7.0, evidence `retest2/`, bug mới `BUG-746..760`, write scope/bất biến/tiêu chí Pass | **Issued — Ready for `sdlc-qa`** |
