# [REV-S13-008] Review & Follow-up Gate 2 — Sprint 13 `inventory` (phản hồi Chủ dự án 2026-12-21: layout menu 768–1023px, footer viewport thấp, map Leaflet trực tiếp/bỏ OSM, reload list, ảnh TR mới, scroll toàn màn module)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-008 / Sprint 13 — follow-up 2 ngày 2026-12-21 / **PASS phạm vi follow-up 2 (Owner-directed; khách hàng/reviewer độc lập Pending; `BUG-788` Medium backlog)** / **1.0** |
| Ngày / owner / người quyết định | 2026-12-21 / `sdlc-pm` / **Owner-directed** theo các phản hồi trực tiếp Chủ dự án ngày 2026-12-21; PM không ký thay khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.5** (§22.9 179 ảnh, §24 addendum 8.5) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.4** · [BUG-781](../07_items/BUG-781_table_footer_pagination_left_clustered.md)…[BUG-787](../07_items/BUG-787_module_screens_content_clipped_without_scroll.md) · [BUG-788](../07_items/BUG-788_inventory_policy_wheel_scroll_chaining.md) · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [TASK-788](../07_items/TASK-788_pm_followup2_gate_docs_commit_pr.md) · [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.2 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.2 · [READ-S13-001](../00_READING_GUIDE.md) 3.4 + §13 |
| Lịch sử trước đó | `REV-S13-001`…`REV-S13-007` giữ nguyên, không ghi đè (`REV-S13-007` 1.1 follow-up 1); `TR-S13-001` giữ lịch sử 1.0–8.4 (8.3/8.4 chi tiết tại §22/§23) |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244a3922bd5b2e317740e3a6d588665dcc2` + working tree follow-up 2 (chưa commit khi lập review); 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); bundle cuối served==local: `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `modules/inventory/main.js` `e402d8f6950677a31ccc25fa029ea2f7` (1,168,964 B), `modules/workflow/main.js` `05a8d322d27d7fc2c78e2a3d57a2cc66`, `modules/form/main.js` `f6166014f5c91f2300b7975714fd4bf6`, core `main-RMW7C3Q5.js` `b6deed455cbc76696164fc9225e330f7`; backend không đổi; không reset/xóa DB/Redis/volume/container |

## 1. Nguồn yêu cầu & phân loại PM

- **Nguồn:** các phản hồi trực tiếp Chủ dự án ngày 2026-12-21 (phiên chính, **Owner-directed**; nguyên văn tại [READ-S13-001 §13.1](../00_READING_GUIDE.md)):
  1. *"lỗi vào plugin quản lý kho phát mất menu layout tổng luôn???? table thì bị che luôn footer. sao càng làm càng lỗi vậy, fix rồi commit và push đi"*.
  2. *"thêm lỗi chọn vị trí trên bản đồ thì dùng leaflet để chọn thẳng trên ứng dụng, lại còn phải mở openstreetmap làm gì? thêm cả lỗi nhấn thông tin trong tab chi tiết thì đang load lại cả danh sách????. sửa tất cả các chỗ khác nữa"*.
  3. *"TR thì toàn là ảnh cũ, chưa thấy update mới nhất"*.
  4. *"rất nhiều màn nội dung bị che khuất nhưng không cho scroll thì dùng kiểu gì, sao có QA rồi mà kết quả đầu ra toàn lỗi vậy?"*.
- **Phân loại:** toàn bộ là bug trong scope đã duyệt (không đổi scope/AC/kiến trúc/API/DB; `AC-S13-005` giữ nguyên) + yêu cầu chất lượng tài liệu/QA (ảnh mới, TR canonical) + delivery commit/push/PR theo chỉ thị.
- **ID đã cấp (không tái sử dụng):** `BUG-782` (High — settings-layout ẩn rail/menu 768–1023px), `BUG-783` (High — footer bảng bị cắt viewport thấp), `BUG-784` (High — map OSM/Nominatim không truy cập được + link OSM ngoài), `BUG-785` (Medium — tab/drawer chi tiết reload list), `BUG-786` (Medium — context menu nút `...` đóng ngay), `BUG-787` (High — nhiều màn module bị cắt nội dung không scroll), `BUG-788` (Medium — backlog OBS-8 `inventory-policy` wheel scroll chaining); `TASK-787` (QA retest), `TASK-788` (PM gate/docs/commit/PR), `REV-S13-008`, handoff `FOLLOWUP2-DEV/2B-DEV/2C-DEV/2D-DEV/QA`; `BUG-780`, `TASK-789..790`, `REFACTOR-32..35` giữ Reserved.

## 2. Rà soát tài liệu, thiết kế, rules & trạng thái item

| Hạng mục | File / nguồn | Kết quả đối soát PM |
| :--- | :--- | :--- |
| ADR provider bản đồ | [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) **0.2** | `sdlc-architect` thêm Addendum A1 2026-12-21 (Esri ArcGIS World Street Map + Photon, bỏ link OSM, giữ Leaflet same-origin/config env/quyền V1–V2/API contract, ghi giới hạn không SLA + CSP); giữ nguyên D1–D7/0.1; trạng thái Draft–Proposed, không claim Approved |
| CONF | [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) **0.2** | PM thêm §10 Addendum 0.2 nguồn Owner-directed 2026-12-21; **không đổi `AC-S13-005-01..12`**; khách hàng/reviewer Pending |
| Deployment guide | [inventory_deployment_guide.md](../../../07_deployment_guides/inventory_deployment_guide.md) **0.6** | §8.2 cập nhật default Esri ArcGIS (`{z}/{y}/{x}`) + Photon, attribution text, env `INVENTORY_MAP_*`, host mạng ra ngoài, CSP `img-src https://server.arcgisonline.com` / `connect-src https://photon.komoot.io`, bỏ link OSM |
| Developer guide | [inventory_developer_guide.md](../../../08_developer_guides/inventory_developer_guide.md) **0.6** | §8.1/§8.2/§8.6: `settings-layout` `md` 768–1023px (platform giữ `lg`), CSS low-height, map Esri/Photon + `HttpEventType.Response`, `SCREEN_LIST_QUERY_KEYS`, context menu `preventScroll`/offset, module host `overflow-auto` + office/workflow/form scroll `BUG-787` |
| User guide | [sprint_13_inventory_user_guide.md](../../../06_user_guides/sprint_13_inventory_user_guide.md) **3.2** | §3B.3 map Leaflet chọn trực tiếp Esri/Photon (bỏ OSM, read-only hint), §3B.6 footer trái–phải + viewport thấp, §3B.11 rail 768–1023px, §3B.12 scroll toàn màn module, §4.1 mobile mới, §5 limitations/`BUG-788`, §6 IDs, §7 checklist; **18 ảnh mới** copy `assets/sprint_13_inventory/f2/` (nguồn `followup2-2026-12-21/`), ảnh cũ giữ lịch sử |
| QA rules/checklist | [ui_ux_standards.md §7.3](../../../../.agents/rules/ui_ux_standards.md) + [agent_qa.md §2.6](../../../../.agents/rules/agent_qa.md) | Bổ sung bất biến **Scroll Reachability**: không cắt nội dung bằng `overflow-hidden` không có vùng cuộn; kiểm 10 module + core settings ở Desktop/768–1023px/Mobile/viewport thấp; checklist QA bắt buộc quét toàn module khi đổi shared layout/module host/CSS global |
| TR / TP canonical | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.5** · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.4** | Một TR duy nhất; 8.5 hiện hành; giữ lịch sử 1.0–8.4/§1–§23; §22.9 nhúng đủ **179 ảnh** (157 ảnh 8.4 + 22 ảnh f08 8.5); §24 addendum 8.5; đầu TR ghi rõ "Ảnh nghiệm thu mới nhất đợt follow-up 2 ngày 2026-12-21: §22 — `evidence/followup2-2026-12-21/` (179 ảnh mới)" |
| Reading guide / logs | [READ-S13-001](../00_READING_GUIDE.md) **3.4** + §13 · `docs/project_management/{work_log,changelog,task_board}.md` | Cập nhật trạng thái, document map, reservation `BUG-782..788`/`TASK-787/788`/`REV-S13-008`/handoff follow-up 2, §13 nguyên văn + phân loại + kết quả + gate; log dự án đồng bộ |
| Trạng thái item | `07_items/BUG-781..788`, `TASK-787/788` | `BUG-781..787` **Verified — Done**; `TASK-787` **Done — Verified**; `BUG-788` **To Do — backlog** (Medium, owner `sdlc-developer`, đích follow-up kế tiếp); `TASK-788` **Done — Verified (Self-reviewed)** (delivery ghi §6) |

## 3. Kết quả kiểm chứng thực tế

### 3.1. Code đã sửa (không đổi backend/API/DB/migration/Flyway)

- **`BUG-782`:** `settings-layout.component.{html,ts}` chuyển đồng bộ `lg:` → `md:` (rail hiện 768–1023px; <768px off-canvas `?settingsNav=1`; giữ ID/role matrix).
- **`BUG-783` + `BUG-781`:** inventory `styles.css` thêm `overflow-y:auto`/`min-height` + `@media (max-height:640px)` compact; `app-pagination` host `block w-full min-w-0` + footer wrapper `w-full min-w-0`; footer trái–phải, không cắt ở 911×433/900×450/860×440/800×420/390×420/840×700.
- **`BUG-784`:** backend default `InventoryWorkspaceService.java` + 2 `application.properties` + `InventoryWarehouseLocationTest` → Esri ArcGIS World Street Map + Photon; frontend `runSearch()` parse Photon GeoJSON/mảng cũ, bỏ `format=jsonv2` với Photon, sửa `HttpBackend` lấy `SentEvent` (lọc `HttpEventType.Response`), cache 50, bỏ `<a target="_blank">` OSM, thêm hint chọn vị trí + hint read-only V1 i18n.
- **`BUG-785`:** `inventory-list-screen.component.ts` `LIST_PAGING_QUERY_KEYS` + `SCREEN_LIST_QUERY_KEYS` theo màn (`tab` chỉ list-affecting ở `lots`, `report` ở `reports`; loại `view/zone/gridBin/gridWizard`); bỏ 4 `(close)="refreshList()"` trên drawer kho/SKU; audit 15 nhóm drawer/màn list khác (BUG-785 §5.3).
- **`BUG-786`:** shared context menu `focus({ preventScroll: true })`, bỏ qua scroll nội bộ panel, trả focus trigger không scroll, bù offset containing block do transform route animation (`context-menu.component.ts` + `.service.ts`).
- **`BUG-787`:** `module-web-component-loader.component.html` `#module-screen-host-mount` `overflow-auto` (Shadow/Light DOM); `office-webapp` root `height:100%`/mobile `min-height:0`, titlebar `min-width:0` co giãn; `workflow`/`form` `@media (max-height:640px)` main cuộn + bảng `min-height:16rem`, builder tabs cuộn được ở `840×700`; audit 28 màn × 5 viewport.
- **Bundle cuối:** inventory `e402d8f6…` (nguồn inventory không đổi giữa 8.4→8.5), index `ba0f7cc0…`, workflow `05a8d322…`, form `f6166014…`, core `b6deed45…`; 10/10 module main.js + index refs served == local; module `styles.css` served khác md5 local do Tailwind quét docs/scripts trên máy dev, served là tập con đầy đủ selector app và đủ marker `BUG-787` (QA xác nhận, không lỗi).
- **Build/test:** `npm run web:build` EXIT 0; `docker compose build web` + `up -d --no-deps web` EXIT 0 (không reset/volume); `npm run i18n:check` EXIT 0 (`vi` 100%); static 0 `.spec.ts`/inline template/emoji/selector `#id` CSS mới; backend test inventory **49/49 PASS** PostgreSQL/Redis thật (8.3, backend không sửa sau đó); 0 write request QA.

### 3.2. QA retest & TR canonical 8.2 → 8.3 → 8.4 → 8.5

- **8.3 (`TASK-787`):** QA retest thật Dual-Mode `BUG-781..785` trên bundle `0cea61c5…`; 7 flow/121 bước: 117 Pass/0 Fail/1 Observed/3 Not Run; 149 ảnh mới; 5/5 bug Verified — tạm thời.
- **8.4:** QA phát hiện 12 ảnh trùng md5 với evidence cũ (dù chụp mới) + OBS-1 context menu `...` → PM giao Dev `BUG-786`, QA chụp lại **toàn bộ 157 ảnh** trên bundle `e402d8f6…` (cross-dir md5 overlap **0**, 12 ảnh thay bằng trạng thái UI khác biệt, thêm 8 ảnh BUG-786), retest `BUG-786` Pass 6/6 tổ hợp.
- **8.5:** sau phản hồi "nhiều màn bị cắt không scroll", PM mở `BUG-787` High, Dev sửa module host + office/workflow/form, QA retest độc lập trên bundle cuối `ba0f7cc0…`:
  - Matrix **28 màn × 5 viewport = 140 dòng: 139 Pass / 0 Fail / 1 Not Applicable** (`form@390×844` desktop-only theo manifest); 0 tiny scroll/0 clippedY/0 clippedX/0 beyondY/0 beyondX/0 doc overflow; 0 app `console.error`/`pageerror`; 0 write request.
  - Ca trọng tâm: `employee` wheel 0→74/74 (840×700), 0→214/214 (840×560), touch 0→92/92 (390×844); `office-webapp` 840×700 root 560×632, "Thông tin"/"Sẵn sàng" hiển thị đủ, không tràn ngang, 840×560 workspace cuộn 52/52; `workflow` 840×560 main 226/463 wheel 0→237/237, builder 840×700 cuộn 741/741; `form` 840×560 main 226/435 wheel 0→209/209, builder cuộn 2002/2002; attendance/catalog/document-template/notification/org 25/25 Pass; inventory 14 route giữ inner scroll/footer; core 5 màn Pass.
  - Tab/subpage **145 bước: 128 Pass / 0 Fail / 17 Not Run** (tab responsive không render ở viewport); regression `BUG-781..786` Pass (footer 911×433/1440×1000, map Esri tiles 6/6 không link OSM, context menu `...` giữ mở, drawer tab 0 request list, mobile overflow 0/touch ≥40px).
  - Evidence: **179 PNG** trong `evidence/followup2-2026-12-21/` = 157 ảnh 8.4 (bundle `e402d8f6…`) + **22 ảnh f08 mới** (bundle cuối `ba0f7cc0…`); 164 md5 duy nhất; 14 nhóm trùng nội bộ thuộc 157 ảnh cũ (cùng trạng thái UI), 0 nhóm liên quan ảnh mới; **cross-dir md5 overlap = 0** với toàn bộ evidence ngoài thư mục; 179/179 ảnh nhúng trong TR §22.9; 157 ảnh cũ không sửa.
  - **7/7 bug `BUG-781..787` Verified — Done**; 0 Critical/High mở; verdict 8.5 **Pass phạm vi follow-up 2** (QA không ký thay PM/khách hàng).
- **Quan sát OBS-8 (không chặn gate):** `inventory-policy` — `.inventory-table-scroll` có `overscroll-behavior: contain` từ HEAD (không thuộc 6 file sửa `BUG-787`) khiến wheel/touch trên bảng kho không chuyền cuộn ra ngoài; nội dung vẫn tới cuối bằng scrollbar/gutter 8px/keyboard `End`; 0 cắt nội dung → PM cấp **`BUG-788` Medium — To Do backlog** (owner `sdlc-developer`, đích follow-up kế tiếp; có workaround, ghi rõ lý do không chặn gate).
- **Quan sát khác:** 404 `GET /api/v1/employee/me` (admin, pre-existing, backend ngoài phạm vi) ghi observed; Platform screens **Not Run** (không có credential platform-admin local); `form@390×844` Not Applicable (desktop-only); mobile Ionic ngoài phạm vi 4-container.

## 4. Đối soát gate follow-up 2 & trạng thái item

| Yêu cầu / điều kiện | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| `BUG-782` menu layout 768–1023px | QA 8.5 §24: rail 256px + menu đủ tại 768×700/840×700/900×800/1440×1000; menu→kho→drawer; Role Matrix/settings 840 không vỡ; mobile off-canvas giữ nguyên | **Verified — Done** |
| `BUG-783` + `BUG-781` footer viewport thấp/trái–phải | QA 8.5: footer trọn main tại 911×433/900×450/860×440/800×420/390×420/840×700/1440×1000/390×844; trái–phải desktop; mobile wrap 2 dòng chuẩn; consumer `app-pagination` không hồi quy (12 Pass/3 Not Run) | **Verified — Done** |
| `BUG-784` map Leaflet chọn trực tiếp/bỏ OSM | QA 8.5 regression: tile Esri 6/6 desktop/3/3 mobile; 0 anchor/0 `target="_blank"`/0 link OSM; click map + kéo ghim + Photon 5 kết quả + lưu/F5 + V1 read-only + offline fallback; `map-config` Esri/Photon; backend 49 tests Pass | **Verified — Done** |
| `BUG-785` zero-reload drawer/tab | QA 8.5 regression: delta `GET /api/v1/inventory/warehouses*` = 0 cho mở/tab/view/zone/ô/wizard/đóng không lưu + audit `auditTab` + SKU/receipts/issues/transfers/stocktakes/period-locks/policy/audit-screen; lưu sửa +1; lots/serials +1; deep link/F5/Back/Forward giữ | **Verified — Done** |
| `BUG-786` context menu nút `...` | QA 8.4/8.5: 6/6 tổ hợp desktop 1440/840 + mobile 390 kho/SKU; menu giữ mở >1,3s, đủ 6/7 mục, đúng vị trí, chọn mở drawer, Escape/click ngoài/cuộn nền/chuột phải đúng, 0 cuộn bảng, 0 lỗi | **Verified — Done** |
| `BUG-787` scroll toàn màn module/core | QA 8.5: matrix 28 màn × 5 viewport 139 Pass/0 Fail/1 N/A; tab/subpage 128 Pass/0 Fail/17 Not Run; 22 ảnh f08 bundle cuối; rule scroll reachability bổ sung | **Verified — Done** |
| Ảnh mới 100%, TR đầu tài liệu chỉ rõ ảnh mới nhất | TR 8.5: 179 PNG cùng thư mục `followup2-2026-12-21/`; cross-dir md5 overlap = 0; 157 ảnh 8.4 + 22 ảnh f08 (bundle cuối) đều nhúng §22.9; đầu TR/title/blockquote/§7.4/§16 ghi "Ảnh nghiệm thu mới nhất … (179 ảnh mới)"; §18/§19/§21/§23 lịch sử | **Đạt** (minh bạch nguồn bundle từng nhóm; không tái sử dụng ảnh cũ) |
| Một TR canonical, giữ lịch sử | Chỉ `08_testing/01_TR-S13-001_inventory_acceptance.md` 8.5; lịch sử 1.0–8.4 + §1–§23 còn đủ; không tạo TR thứ hai | **Đạt** |
| 0 Critical/High mở | 7/7 bug High/Medium `BUG-781..787` Verified — Done; 0 Critical/High mở; `BUG-788` Medium backlog có lý do/owner/đích | **Đạt** |
| Guides/ADR/CONF/rules/logs đồng bộ | ADR 0.2, CONF 0.2, deployment 0.6, developer 0.6, user guide 3.2 (18 ảnh f2), reading guide 3.4 + §13, rules ui_ux §7.3 + agent_qa §2.6, work log/changelog/task_board | **Đạt** |
| Không đổi kiến trúc/API/DB; không H2/mock; không `.spec.ts`; không emoji/raw key | Chỉ sửa frontend modules/shared + backend map config/test (additive config, không migration/API schema); backend test PG/Redis thật; static 0 vi phạm | **Đạt** |
| Ký nghiệm thu khách hàng/reviewer độc lập | **Pending** — PM không tự ký thay | **Pending** |

**Trạng thái item sau follow-up 2:** `BUG-781..787` **Verified — Done**; `BUG-788` **To Do — backlog Medium**; `TASK-787` **Done — Verified**; `TASK-788` **Done — Verified (Self-reviewed)**; `REV-S13-008` 1.0; `BUG-780`, `TASK-789..790`, `REFACTOR-32..35` giữ Reserved.

## 5. Quyết định gate & Pending

- **Quyết định:** **PASS phạm vi follow-up 2 (Owner-directed)** — tất cả 7 bug `BUG-781..787` Verified — Done từ QA thật trên bundle cuối; 0 Critical/High mở; fixes/guides/rules/evidence/TR đồng bộ; **không đổi verdict Rework 5 (TR 8.1 Pass)**; không đóng/mở lại Sprint; không thay thế nghiệm thu khách hàng/reviewer độc lập (**Pending**).
- **Không thay đổi:** scope/AC `CONF-S13-005`, kiến trúc Modular Monolith, DB/Flyway `V12.13.0`, API contract, ma trận quyền V1–V4.
- **Pending/việc tiếp:**
  - `BUG-788` (Medium, OBS-8) — `inventory-policy` wheel scroll chaining; owner `sdlc-developer`; đích backlog follow-up kế tiếp (workaround scrollbar/gutter/keyboard; không cắt nội dung).
  - Platform screens/BUG-787 verification (không có credential platform-admin local); mobile Ionic ngoài phạm vi 4-container; `form@390×844` N/A (desktop-only); 404 `GET /api/v1/employee/me` observed pre-existing.
  - Nghiệm thu khách hàng/reviewer độc lập **Pending**.
  - Commit/push/PR #176 theo chỉ thị Chủ dự án (kết quả ghi §6).

## 6. Kiểm chứng cuối & delivery record

- **Check-docs (PM chạy sau toàn bộ cập nhật PM — 2026-12-21):** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=251`, `checkedLinks=4987`, `checkedItems=890`, `checkedDocumentIds=204`, `errors=[]` (**0 lỗi**). QA 8.5 ghi nhận 249 file/4926 link/889 item/202 ID trước khi PM tạo `BUG-788`/`REV-S13-008` và cập nhật reading guide/logs; PM chạy lại sau toàn bộ thay đổi đạt 0 lỗi như trên.
- **Secret scan:** quét diff code/docs + file docs mới bằng pattern JWT (`eyJ…`), private key, AWS key, `refresh_token` dài: **0 secret mới**; không in token/password/hash vào log/docs/ảnh mới; ngoại lệ duy nhất là bảng tài khoản QA local Owner-directed trong `TR-S13-001` §0/§17 (repo public — chỉ local QA; đã có cảnh báo); ảnh mới QA xác nhận không chứa token/password. `.tmp` không commit.
- **Commit/push/PR #176:** thực hiện theo chỉ thị trực tiếp Chủ dự án 2026-12-21 sau khi hoàn tất kiểm gate — kết quả cập nhật ở đây và bản 1.1 (SHA, push EXIT 0, PR head/title/body, `git ls-remote`/API đối chiếu).
- **Ghi chú làm sạch/giới hạn:** không reset/xóa DB/Redis/volume/container; không force-push/rewrite lịch sử; không in token/secret; `.tmp` không commit; evidence cũ không sửa; additive QA data QA6-MAP-* giữ nguyên trong DB QA local (kho 46, audit 690; không reset).

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-21 | `sdlc-pm` | Lập gate follow-up 2 (Owner-directed) theo 4 phản hồi trực tiếp Chủ dự án: `BUG-782` (layout `md`), `BUG-783`+`BUG-781` (footer low-height/trái–phải), `BUG-784` (Esri/Photon, bỏ link OSM), `BUG-785` (zero-reload), `BUG-786` (context menu `preventScroll`+offset), `BUG-787` (module host `overflow-auto` + office/workflow/form scroll); QA TR 8.3→8.4→8.5 (7/7 bug Verified — Done, 179 ảnh mới cross-dir md5 0, matrix 28 màn × 5 viewport 139 Pass/0 Fail/1 N/A); `BUG-788` Medium backlog OBS-8; docs ADR 0.2/CONF 0.2/guides 3.2/0.6/0.6/reading guide 3.4/rules scroll reachability; 0 Critical/High mở; khách hàng/reviewer Pending | **PASS phạm vi follow-up 2 (Owner-directed; `BUG-788` Medium backlog; khách hàng/reviewer Pending)** |
| 1.1 | 2026-12-21 | `sdlc-pm` | (cập nhật sau commit/push/PR #176: SHA, push, PR head/title/body, check-docs/secret scan cuối) | **PASS phạm vi follow-up 2** |
