# [HANDOFF-S13-REWORK4-QA] Work order PM → `sdlc-qa`: Kiểm thử Rework 4 Sprint 13 (4 vai, end-to-end, cập nhật một `TR-S13-001` canonical)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK4-QA / Sprint 13 — Rework 4 (2026-12-18) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-qa`**; người nhận Accepted/Returned: Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-qa` (bàn giao kết quả cho PM: `sdlc-pm`, sau đó `TASK-771` / `REV-S13-005`) |
| Item liên quan | [TASK-768](./TASK-768_dev_backend_rework4.md) (backend — In Review, PM review OK) · [TASK-769](./TASK-769_dev_web_ui_rework4.md) (web/UI — In Review, PM review OK) · [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (QA — **To Do — Ready for QA**) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (PM — chờ QA) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 ([READ-S13-001](../00_READING_GUIDE.md) §10.1); gate DES `TASK-767` **Design Accepted (Owner-directed) — Ready for Dev**; PM gate Dev **Dev Deliverables Accepted (Owner-directed) — Ready for QA**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM/QA không tự ký thay) |
| Input bắt buộc (đọc trước khi test) | [READ-S13-001](../00_READING_GUIDE.md) **1.9 §10.9** · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 · [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (§8 stable ID, §9 QA hooks/seed) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 · [00_HANDOFF-S13-REWORK4-BE.md](./00_HANDOFF-S13-REWORK4-BE.md) 0.1 · [00_HANDOFF-S13-REWORK4-WEB.md](./00_HANDOFF-S13-REWORK4-WEB.md) 0.1 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **4.7** (chỉ đọc phần cần, giữ lịch sử; không chép Pass cũ) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 3.1 |
| Quy tắc bắt buộc | [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · [AGENTS.md](../../../../AGENTS.md) |
| Baseline kỹ thuật | `develop` HEAD `4b4bdda6` + working tree Rework 4 chưa commit (backend + web/UI + docs); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088 healthy, `openerp-web` :8080 healthy); tenant QA `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) 10/10 `tenant_modules` ACTIVE gồm `inventory`; DB `openerp` không reset/xoá; backend image build lúc gói 1, web image build lúc gói 2; i18n 4 file plugin 996 key/file parity (nguồn); web serve `/i18n-inventory/{vi,en}.json` 996 key; Flyway giữ `V12.12.0` (không migration mới) |
| Dependency / thứ tự | PM gate Dev **đạt** (`TASK-768/769` In Review, PM review OK) → **QA `TASK-770` (work order này)** → PM `TASK-771` (`UG-S13-INV-001` 2.0, `TEMPLATE.md` nếu cần, `REV-S13-005`) |

> **Tính chất:** work order này dùng **một `TR-S13-001` canonical** cập nhật bản mới (dự kiến **5.0**, giữ lịch sử 1.0–4.7), ảnh luồng end-to-end nhúng trong TR, bug tạo file riêng `BUG-731..750` (PM reserve). QA không tự ký `PASS` nếu còn `Critical`/`High` hoặc thiếu bằng chứng; không tự đánh `Done`/`Closed`/`Approved`; không sửa code/design/BA/CONF/guide/reading guide; không commit/push.

---

## 1. Mục tiêu và phạm vi

1. Kiểm chứng Rework 4 theo **20 AC P0** `AC-S13-004-01..14, 16..20, 24` của [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1, theo luồng end-to-end 4 vai thật trên dữ liệu/API/UI thật (PostgreSQL + Redis thật; Desktop `1440×1000` + Mobile `390×844`; 0 `console.error`; overflow=0; selector `#id`).
2. Ghi nhận **4 AC P1** `AC-S13-004-15, 21, 22, 23` đúng thực tế (khung/dependency/fallback): `Not Run`/`Blocked`/ghi rõ phần chưa có; **không Pass P0, không hứa P1**.
3. Xác nhận UI/UX 4 vai thực tế + nghiệp vụ end-to-end, không test rời rạc từng chức năng.
4. Cập nhật **một** `TR-S13-001` canonical tại chỗ lên bản mới (dự kiến **5.0**, hoặc version >4.7 do QA quyết định theo lần chạy thật; **giữ toàn bộ lịch sử 1.0–4.7**), với toàn bộ ảnh luồng end-to-end nhúng trong TR; cập nhật `TP-S13-001` lên bản mới (thêm test plan Rework 4, giữ lịch sử) nếu cần.
5. Mỗi defect tạo **file riêng** `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-731_<slug>.md` … `BUG-750` (dải PM reserve `BUG-731..750`; lấy số kế tiếp chưa dùng; không tái dùng số cũ; nếu vượt dải dừng tạo thêm và báo PM cấp tiếp).
6. **Tuyệt đối không:** tạo TR thứ hai; tự ký `PASS` khi còn Critical/High hoặc thiếu evidence/ảnh/actual-expected; sửa code/tests/design/BA/CONF/guide/reading guide/`docs/project_management`/`.agents/**`/TASK khác; commit/push; reset/xoá DB `openerp`/volume/container `postgres`/`redis`.

---

## 2. Môi trường & truy cập

| Thành phần | Giá trị |
| :--- | :--- |
| Web | `http://localhost:8080` — login `/login`; mở `/apps/inventory` (Core redirect về `/settings/apps/inventory/home`); URL route canonical nằm dưới `/settings/apps/inventory/<route>` |
| Backend | `http://localhost:8088` — `/q/health/ready` 200; API `/api/v1/inventory/**` |
| Stack / dữ liệu | 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend`, `openerp-web`). **Không restart/xoá postgres/redis/volume; không reset DB `openerp`.** Nếu cần rebuild/restart thì **chỉ** app container (`openerp-web`/`openerp-backend`) khi thật cần, ghi rõ baseline/thời điểm/lý do vào TR; tránh mất dữ liệu |
| Tenant QA | `qa-s22-demo` — `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78` (10/10 module ACTIVE, gồm `inventory`) |
| Admin fixture | `qa-admin@example.com` (`TENANT_ADMIN`) theo **`.tmp/qa-s22-r3-creds.json`** (fixture web/smoke dùng); **`.tmp/qa-s22-creds.json` trả 401 — không dùng**. **KHÔNG in/copy mật khẩu/token/hash/secret vào docs/evidence/script deliverable/log**; chỉ đọc trong shell |
| Script QA | Script mới đặt tại **`.tmp/s13-qa-rework4-*.mjs`**, log `.tmp/s13-qa-rework4-*.log`, JSON metrics `.tmp/s13-qa-rework4-*.json` — **không commit**, không tạo file rủi ro trong repo; nếu muốn lưu script trong repo thì chỉ ghi chú đường dẫn `.tmp/...` trong TR, **không** thêm file ngoài write scope QA |
| Seed dữ liệu | Tạo fixture/seed qua IAM/inventory REST API thật; ghi rõ dữ liệu đã tạo + cleanup/giữ lại cho evidence; dùng dữ liệu test riêng, không xoá dữ liệu nghiệp vụ cần cho evidence; **không** sửa Core/seed production |

---

## 3. Seed 4 vai + vai phủ định (cho AC-01/02/03/04)

Tạo role/user riêng cho 4 vai qua IAM REST API hoặc fixture pattern đã tài liệu hoá (xem ghi chú bên dưới); mật khẩu local đặt riêng, **không ghi vào docs/log/evidence**; ghi rõ mã permission thực tế đã cấp và cơ chế tạo user trong TR. Nếu `qa-s22-demo` đã có fixture/user phù hợp thì có thể dùng lại và ghi rõ; nếu chưa có thì tạo mới. **Cleanup user/role test-only sau khi xong nếu an toàn** (không xoá dữ liệu nghiệp vụ cần cho evidence).

### 3.1. Ma trận permission hiệu lực (15 mã, `ADR-S13-005` 0.2 D3; không dùng `inventory:stock:write`)

| Vai | Permission inventory cần cấp | Permission Core thực tế cần cho admin/module block (ghi rõ mã đã cấp) | Không cấp/không cần |
| :--- | :--- | :--- | :--- |
| **V1 — Quản trị hệ thống** | `inventory:warehouse:read`, `inventory:sku:read`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:audit:read`, `inventory:config:manage`, `inventory:period:manage` | Core perms cho admin block nếu kịch bản AC-03 cần: ví dụ `core:module:read`, `core:module:manage`, `core:role:read`, `core:role:manage`, `core:user:read`, `core:permission:read` (chỉ cấp mã thực tế Core hỗ trợ; **ghi rõ mã đã cấp**) | `warehouse:manage`, `sku:manage`, `voucher:manage/post/approve`, `stocktake:manage`, `cost:view`, `reservation:manage` |
| **V2 — Quản trị kho** | `inventory:warehouse:read`, `inventory:warehouse:manage`, `inventory:sku:read`, `inventory:sku:manage`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:period:manage`, `inventory:audit:read`, `inventory:config:manage`, `inventory:stocktake:manage` | Theo scope chi nhánh/kho của user; ghi rõ nếu cần Core org/branch | `voucher:manage/post/approve` (trừ khi kịch bản cần), `reservation:manage`, `cost:view` |
| **V3 — Quản lý vận hành kho** | `inventory:warehouse:read`, `inventory:sku:read`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:voucher:post`, `inventory:voucher:approve`, `inventory:stocktake:manage`, `inventory:period:manage`, `inventory:audit:read`, `inventory:reservation:manage`, `inventory:cost:view` | Theo scope chi nhánh/kho | `warehouse:manage`, `sku:manage`, `config:manage`, `voucher:manage` (trừ khi kịch bản cần) |
| **V4 — Nhân sự vận hành kho** | `inventory:warehouse:read`, `inventory:sku:read`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:voucher:post`, `inventory:stocktake:manage`, `inventory:voucher:manage` (được giao lập phiếu — ghi rõ để luồng tạo/submit thực hiện được), `inventory:reservation:manage` nếu cần | Theo scope chi nhánh/kho | `voucher:approve`, `period:manage`, `config:manage`, `cost:view`, `warehouse:manage`, `sku:manage` |
| **Vai phủ định F-01** | **Chỉ** `inventory:stock:write` (không quyền khác) | Chỉ quyền tối thiểu để login/nav (nếu cần; ghi rõ) | Tất cả 15 permission hiệu lực |

### 3.2. Cách seed & lưu ý IAM

- Endpoint IAM REST tham khảo từ [scripts/qa/inventory-iam-roles-seed.mjs](../../../../scripts/qa/inventory-iam-roles-seed.mjs) và [scripts/qa/s22-retest3-f13-permission.mjs](../../../../scripts/qa/s22-retest3-f13-permission.mjs): `POST /api/v1/iam/roles` (`{code,name,description}`), `PUT /api/v1/iam/roles/{id}/permissions` (`permission_ids:[...]`), `POST /api/v1/iam/roles/{id}/users` (`user_ids:[...]`) hoặc `POST /api/v1/iam/users/{userId}/roles` (`role_ids:[...]`), `GET /api/v1/iam/roles/{id}/permissions`, `GET /api/v1/iam/roles/{id}/users`, `GET /api/v1/iam/permissions`.
- Không SQL trực tiếp vào `iam` roles/permissions/role_permissions/user_roles. Nếu IAM không có API tạo user mới, dùng **fixture-user pattern đã tài liệu hoá** (`TR-S13-001` §3 / `inventory-iam-roles-seed.mjs`): clone password hash vào `users`/`user_credentials`/`user_tenants` **chỉ cho tenant QA**, rồi gán role qua IAM API; ghi rõ cơ chế trong TR.
- Ma trận trên là **tập permission theo vai** (không hardcode tên role trong UI/API; UI gating dựa permission từ `GET /api/v1/inventory/workspace/overview` / JWT); `inventory:stock:write` (F-01) là legacy/unenforced, **không** cấp cho 4 vai, **không** kỳ vọng nó mở quyền.
- Nếu IAM/Core API không hỗ trợ tạo role/user hoặc thiếu contract → ghi `Blocked` kèm evidence và báo PM, **không bịa**.

---

## 4. Phạm vi kiểm thử tối thiểu (bám AC, luồng end-to-end liên vai)

> Mỗi luồng phải đi xuyên UI → API → PostgreSQL/Redis → UI; ghi actual/expected, bước, kết quả, ảnh full-viewport và số đo thị giác (overflow, touch, console). Không thay bằng review code/build.

| AC/nhóm | Nội dung kiểm chứng tối thiểu |
| :--- | :--- |
| **AC-01/02/03** | Landing/task inbox 4 vai theo permission (số đếm khớp API, thẻ click đúng filter/URL, F5/Back/Forward khôi phục); RBAC UI + gọi API trực tiếp 403/403 SoD (gồm vai chỉ có `inventory:stock:write`); V1 module tắt/bật (API trả `403 MODULE_DISABLED_FOR_TENANT`, manifest ẩn module, dữ liệu còn nguyên — kiểm bằng API/Core UI/đếm an toàn); role/permission/user gán/gỡ nếu chạy được, ghi rõ phần Core UI; các thao tác nhạy cảm có xác nhận drawer/route (không Modal) |
| **AC-04** | SoD cho approve stocktake, reverse voucher, resolve discrepancy, dispose, open/unlock period, config `costing_method`: maker≠checker bị chặn 403 `SOD_VIOLATION`/400 field, không đổi dữ liệu; người khác đủ quyền thành công; lý do/checker bắt buộc |
| **AC-05/06** | Master kho (branch/type/bin_mode/policy, Zone→Rack→Bin, bin default, freeze lý do+audit+enforce); SKU/UoM/barcode/category fallback/min-max-safety/tracking/status/audit; lô & serial/QC hold; lỗi field + giữ dữ liệu; không sinh UUID client |
| **AC-07–AC-14** | Tạo/submit phiếu nhập (4 loại); receive partial/backorder; QC Pass/Fail; xuất FEFO/FIFO/SERIAL pick/post + lỗi khả dụng; chuyển kho dispatch/receive discrepancy/resolve; kiểm kê blind nhiều dòng/nhiều trang/count/review/approve threshold; đảo chứng từ (`POSTED`); kỳ lock/unlock checker — **mỗi luồng end-to-end liên vai thật** (V4 tạo/nhập/đếm → V3 duyệt/giải quyết bằng API/UI thật), đối chiếu tồn 5 chỉ số/ledger/audit liên quan qua API/màn hình |
| **AC-16/17/18/19/20/24** | Policy config GET/PUT + SoD costing + audit before/after; data-view/route/drawer/filter/sort/columns/page/pickers/scan/context menu/Back-Forward/F5 trong phạm vi plugin (kiểm `BUG-688`); form lỗi field/giữ dữ liệu/toast/confirm/double-submit/empty/loading/error; báo cáo XNT/Aging + export CSV thật (nội dung file/BOM/header/413 nếu test được — ghi rõ cách test); Dual-Mode Desktop `1440×1000` + Mobile `390×844` (overflow=0, touch plugin-owned `≥40px`, safe-area, 0 `console.error`, 0 raw key/emoji, 0 UUID/ISO thô); static/invariants (0 `.spec.ts`, 0 migration mới, 0 sửa shared/Core, 4 file i18n parity, một TR canonical, không commit) |
| **P1 `AC-15/21/22/23`** | Ghi rõ ngoài P0 / khung / `Not Run` / `Blocked` tương ứng dependency (`in-app-notification`, `workflow`, `document-template`/form động, reservation nâng cao, XLSX…); **không Pass P0**; không tạo bug cho P1/Blocked/ngoài scope trừ khi ảnh hưởng P0 thực sự |

---

## 5. Bằng chứng, TR canonical & bug

1. **Evidence:** lưu ảnh/script/log vào `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (hoặc tên tương tự rõ ngày; ảnh đặt tên theo luồng/bước/mode, PNG thật; không ảnh rời rạc ngoài TR).
2. **TR canonical:** cập nhật tại chỗ `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md` lên **bản mới dự kiến 5.0** (hoặc version >4.7 nếu QA chọn, ghi rõ lý do), giữ toàn bộ lịch sử 1.0–4.7; **TOÀN BỘ ảnh nghiệm thu nhúng trong TR** (relative markdown images) theo đúng mục flow; ghi baseline commit/HEAD `4b4bdda6` + working tree, thời điểm, lệnh thật, kết quả thật (Pass/Fail/Blocked/Not Run), actual/expected, số đo thị giác (overflow/touch/console), giới hạn chưa kiểm. Không tạo TR thứ hai; không ảnh chức năng rời rạc.
3. **Test plan:** cập nhật `01_TP-S13-001_inventory_test_plan.md` lên bản mới (thêm kế hoạch Rework 4, giữ lịch sử) nếu cần; ghi rõ phần `Not Run`/`Blocked`.
4. **Bug:** mỗi defect tạo file riêng `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-731_<slug>.md` … `BUG-750` (dải PM reserve, lấy số kế tiếp chưa dùng, không tái dùng số cũ; nếu vượt dải dừng và báo PM). Mỗi bug ghi: mức độ `Critical/High/Medium/Low`, AC/flow, baseline, bước tái hiện, expected/actual, evidence ảnh/log, owner đề xuất (`sdlc-developer` / `sdlc-architect` / Core-shared owner nếu ngoài scope). Không tạo bug cho P1/Blocked/ngoài scope trừ khi ảnh hưởng P0 thực sự.
5. **Kết luận QA:** QA tự đánh giá verdict theo evidence (`Pass`/`Fail`/`Partial` + danh sách AC Pass/Fail/Blocked/Not Run); không tuyên bố `Done`/`Closed`/`Approved`. Nếu có defect → bàn giao PM danh sách bug + evidence để PM giao Dev fix; nếu toàn bộ P0 Pass → ghi rõ điều kiện còn lại (bug mở/Pending/P1). Không sửa code/test/design.
6. Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` và ghi kết quả thật vào TR/handoff.

---

## 6. Write scope QA & ràng buộc

- **Được ghi:** `docs/sprints/sprint_13_plugin_inventory/08_testing/**` (`01_TP-S13-001_inventory_test_plan.md`, `01_TR-S13-001_inventory_acceptance.md`, evidence mới), `07_items/TASK-770_qa_tr_canonical_rework4_fullflow.md` (cập nhật), `07_items/BUG-731..750` (tạo mới khi có defect). Script/log mới đặt tại `.tmp/s13-qa-rework4-*` (không commit); nếu muốn lưu script trong repo chỉ ghi chú đường dẫn `.tmp/...` trong TR.
- **Không sửa:** code/tests/design/BA/CONF/guide/reading guide/`docs/project_management/**`/`.agents/**`/TASK khác; không đổi trạng thái item khác; không commit/push; không reset/xoá DB/Redis/volume; không restart `openerp-postgres-primary`/`openerp-redis`.
- **Được phép:** chạy lại backend test plugin (`mvn -f plugins/pom.xml -pl inventory test`) — dùng DB test riêng (không chạm `openerp`), ghi kết quả thật; chạy API checks bằng Node/Playwright trong `.tmp`; nếu cần rebuild/restart thì chỉ app container và ghi rõ.

---

## 7. Lưu ý kỹ thuật / quyết định local đã được PM chấp nhận (từ handoff Dev)

1. **Route thực tế:** web route `/settings/apps/inventory/<route>` (mount `/apps/inventory` → Core redirect); alias/query theo `DES-UI-S13-002` 0.2 và `00_HANDOFF-S13-REWORK4-WEB.md` §5 (ví dụ `/home?warehouse=CODE`, `/warehouses?drawer=warehouse&id=<uuid>&tab=locations|info`, `/stock?sku=CODE&warehouse=CODE`, `/receipts|/issues|/transfers|/stocktakes?...&drawer=create|...&step=1..3`, `/reports?report=xnt|aging&from=&to=&branch_id=&sku=&warehouse=`, `/audit?...&drawer=audit-detail&detailId=<event_id>`).
2. **Permission thực tế:** chỉ **15 mã** hiệu lực; **không** trông chờ `inventory:stock:write` (F-01 legacy/unenforced; F-02 `config:manage`/`period:manage`/`reservation:manage` vẫn dùng cho đọc); role/user seed cần đủ Core perms để login/nav; ghi rõ mã đã cấp.
3. **Export CSV:** `GET /api/v1/inventory/reports/xnt/export` trả `text/csv` (không envelope JSON; **không gửi `Accept: application/json`**; dùng `responseType: text`/blob), UTF-8 BOM, header `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty`; `format` khác → 400; vượt `max_rows` → 413 `INV_EXPORT_TOO_LARGE` params `max_rows`; nhận `branch_id`.
4. **DTO/stocktake:** `VoucherDto` **không có** `posted_by`/`posted_at` (dùng audit/`posted_by_name` nếu UI cần); blind chỉ ẩn `system_qty`/`variance_qty` khi `COUNTING` (khi `REVIEWING` lộ); `review` dùng `stocktake:manage`, `approve` dùng `voucher:approve` + SoD ≠ creator + `threshold_check` (`|variance|>1` → 422 `INV_VARIANCE_THRESHOLD`).
5. **Quyết định local BE §5 (đã chấp nhận):** (a) `receipts.draft` lọc `parentVoucherId IS NULL`, `backorder_draft` đếm `PURCHASE_IN DRAFT parentVoucherId IS NOT NULL` — QA không double-count; (b) cân đối `incoming_qty`, xoá balance chỉ-còn-incoming-toàn-0; (c) thiếu rack khi tạo bin → **404 `INV_BIN_NOT_FOUND`** params `rack_id`, thiếu zone → `404 INV_ZONE_NOT_FOUND`; (d) branch directory fallback (`available=false, items=[]` khi port thiếu; chỉ branch ACTIVE hợp lệ khi port có), `EmployeeDirectoryPort` thiếu → actor/display name null/không UUID thô; (e) F-01 `stock:write` khai báo legacy, không hiệu lực; (f) giới hạn test: Redis 503 `PUT /config` chưa test an toàn, 413 test bằng test-profile `inventory.export.max-rows=5` (production mặc định `20000`), stocktake approve period-lock chưa test riêng, full backend suite không chạy (chỉ 4 test class Core liên quan 22/0; S2 profile có cảnh báo `WRONGPASS` Redis), harness `X-Test-*` chỉ trong `src/test` — QA ghi `Not Run`/`Blocked` hoặc kiểm bổ sung nếu an toàn, không Pass khống.
6. **Artifact web/backend & i18n:** backend image build lúc gói 1 (trước khi web cập nhật i18n resource gói 2); nguồn 4 file i18n parity **996 key/file**; web bundle + `/i18n-inventory/{vi,en}.json` serve 996 key; backend không có endpoint `/i18n` đã dò. Nếu QA thấy raw key runtime qua backend → ghi rõ, có thể chỉ rebuild/restart app container `openerp-backend` kèm ghi baseline (không đụng postgres/redis) hoặc báo PM. `npm run i18n:check` vi 100%; `i18n:check:strict` FAIL baseline ngoài scope (69 key thiếu ở 6 locale web/mobile khác plugin) — ghi nhận, không sửa ngoài scope.
7. **Fixture/credential:** `.tmp/qa-s22-r3-creds.json` dùng được (admin `qa-admin@example.com`); `.tmp/qa-s22-creds.json` 401 — không dùng; không ghi credential/secret vào docs/log/evidence/script deliverable.
8. **Policy Redis:** `inventory:config:<tenantId>` giữ Redis; rủi ro backup Redis không nằm trong `pg_dump` đã ghi nhận, không chuyển DB trong Rework 4.
9. **Phụ thuộc Core/shared/P1:** fallback theo `DES-UI-S13-002` 0.2 §10.6; `BUG-377` (C1 Core/shared), `TASK-671/672/673/674/675/683/684/685/686/687`, `BUG-384/385/688`, `REFACTOR-13`, `FEAT-76`/`TASK-676..678` Blocked giữ nguyên trạng thái/ngoài scope; không mở/không đóng khống; QA ghi rõ phần plugin-owned đạt và phần dependency ngoài scope.
10. **Dữ liệu test:** không reset/xoá DB `openerp`/tenant `qa-s22-demo`; dùng fixture riêng/seed qua API; cleanup test-only sau khi xong nếu an toàn; giữ dữ liệu cần cho evidence.

---

## 8. Điều kiện hoàn thành & phản hồi người nhận

- QA bàn giao: `TR-S13-001` bản mới (đúng một canonical, đủ mục, ảnh nhúng đủ luồng end-to-end, kết quả thật từng AC/flow, giới hạn rõ), `TP-S13-001` cập nhật nếu cần, bug files `BUG-731+` nếu có defect, `TASK-770` cập nhật trạng thái/kết quả, evidence trong `08_testing/evidence/rework4-2026-12-18/`; `check-docs.mjs` chạy thật và ghi kết quả.
- QA không tự ký `PASS`/`Done`/`Closed`/`Approved`; PM gate `TASK-771`/`REV-S13-005` sau khi có kết quả QA. Nghiệm thu khách hàng/reviewer độc lập **Pending**.

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-qa` | — | Pending | Nhận work order, đọc input bắt buộc, seed 4 vai + vai phủ định, chạy kiểm thử end-to-end Dual-Mode, cập nhật `TR-S13-001` canonical + bug files |

---

## 9. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-pm` | Lập work order PM → `sdlc-qa` sau PM gate Dev **Dev Deliverables Accepted (Owner-directed) — Ready for QA**: mục tiêu 20 AC P0 + 4 P1 khung/Not Run, 4 vai + vai phủ định F-01, ma trận 15 permission, phạm vi test end-to-end, evidence + một `TR-S13-001` canonical bản mới (dự kiến 5.0) + bug `BUG-731..750`, write scope QA, lưu ý local decisions/giới hạn test/artifact i18n/fixture, điều kiện hoàn thành & phản hồi | Issued — Ready for `sdlc-qa` |
