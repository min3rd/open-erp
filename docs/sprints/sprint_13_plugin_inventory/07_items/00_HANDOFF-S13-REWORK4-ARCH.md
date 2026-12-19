# [HANDOFF-S13-REWORK4-ARCH] Work order PM → `sdlc-architect`: Thiết kế Rework 4 Sprint 13 — nghiệp vụ 4 vai & UI/UX hoàn thiện, thân thiện

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK4-ARCH / Sprint 13 — Rework 4 (2026-12-18) / 0.1 |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-architect`**; người nhận Accepted/Returned: Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-architect` (gate DES: `sdlc-pm`, [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) 0.1) |
| Item liên quan | [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) 0.1 (gói thực thi) · [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) 0.1 (gate) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) 0.1 · [TASK-768](./TASK-768_dev_backend_rework4.md) / [TASK-769](./TASK-769_dev_web_ui_rework4.md) / [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) / [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (các bước sau) |
| Input / đọc trước (bắt buộc) | [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10 (đặc biệt §10.1, §10.3, §10.7) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (**Accepted — Owner-directed**, gate `TASK-765`) · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [ANL-S13-002](../02_analysis/02_ANL-S13-002_system_admin_workflows.md) 0.1 (V1) · [ANL-S13-003](../02_analysis/03_ANL-S13-003_warehouse_admin_workflows.md) 0.1 (V2) · [ANL-S13-004](../02_analysis/04_ANL-S13-004_warehouse_operations_manager_workflows.md) 0.1 (V3) · [ANL-S13-005](../02_analysis/05_ANL-S13-005_warehouse_operations_staff_workflows.md) 0.1 (V4) · [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 (hành trình liên vai/UX/gap) |
| Baseline kỹ thuật | `develop` HEAD `4b4bdda6` + working tree tài liệu BA/handoff/PM hiện hành (chưa commit; **không commit/push**); kiến trúc **Modular Monolith SME** theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0; 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant QA `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) 10/10 `tenant_modules` ACTIVE gồm `inventory` (PM kiểm trực tiếp 2026-12-18) |
| Dependency / bước kế tiếp | BA `TASK-761..764` **Done — Verified** → PM gate CONF `TASK-765` **Done — Verified (Accepted, Owner-directed)** → **Architect [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md)** → PM gate DES [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) → Dev [TASK-768](./TASK-768_dev_backend_rework4.md) / [TASK-769](./TASK-769_dev_web_ui_rework4.md) → QA [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) → PM [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (`UG-S13-INV-001` 2.0, `REV-S13-005`) |

> **Tính chất quyết định:** `CONF-S13-004` 0.1 và handoff này là **Owner-directed** (yêu cầu trực tiếp Chủ dự án 2026-12-18, nguyên văn tại [READ-S13-001](../00_READING_GUIDE.md) §10.1). **Không phải** nghiệm thu khách hàng/reviewer độc lập (hai bên **Pending**); PM/Architect không tự ký thay. Mọi mục ghi `Đề xuất`/`Chưa kiểm chứng` phải được Architect xác nhận trong `SOL/DES` trước khi Dev nhận code.

---

## 1. Mục tiêu và phạm vi

### 1.1. Mục tiêu

Thiết kế lại Sprint 13 (module `inventory`) cho **Rework 4**: nghiệp vụ kho thực tế SME theo **4 nhóm vai nhân sự** (V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành kho, V4 Nhân sự vận hành kho) và **giao diện hoàn thiện, thân thiện, dùng được end-to-end** trên nền **Modular Monolith SME**.

**Yêu cầu chất lượng thiết kế (PM nhấn mạnh):**
- Bám sát [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §4 (**24 AC**: 20 P0 `AC-S13-004-01..14, 16..20, 24` + 4 P1 `AC-S13-004-15, 21, 22, 23`) và [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) (`CJ-R4-01..12`, `GAP-R4-01..24` canonical, `UXP-R4-01..20`, bản đồ màn hình §7, P0/P1/P2 §8).
- **Tối giản-khả thi nhưng đầy đủ contract**: tận dụng API/service/component/entity hiện có; delta backend **additive nhỏ** (migration Flyway nếu thật cần); **không viết lại toàn bộ module**; đủ chi tiết (endpoint, DTO/field, validation, error code, permission, route/query, stable ID, i18n key nhóm, file map) để Developer code ngay không phải đoán.
- **Ưu tiên UX/UI hoàn thiện, thân thiện thực chất cho 4 vai**: landing/task inbox theo quyền; menu nhóm tác vụ; task-first drawers/wizard cho nhập/xuất/chuyển/kiểm kê; master data/policy/kỳ; bảng dữ liệu chuẩn; form/validation/feedback; mobile `390×844`.
- **Giữ nguyên kiến trúc & bất biến**: một backend Quarkus in-process (Core + 10 module), một web dist same-origin `/modules/inventory/main.js`, một schema `public` + `tenant_id` + RLS fail-closed, một Redis, 4 container mặc định; 4 khuôn mẫu API, `ResponseKey`, DTO record/class định kiểu (cấm `Map<String,Object>`), Entity Registry `module_key`, Flyway một nguồn, không DDL runtime; `@shared/*`, 100% i18n `vi`/`en` parity 4 file, Zero-Emoji, stable ID, route/drawer-driven state, không `.spec.ts`, không H2/mock DB, test PostgreSQL/Redis thật, một `TR-S13-001` canonical.

### 1.2. Trong phạm vi

- Thiết kế **toàn bộ 20 AC P0** (đầy đủ DB/API/UI/ARCH) + **khung kiến trúc cho 4 AC P1** nếu không cản trở P0 (P1 không bắt buộc để đạt gate DES; ghi rõ phần nào chỉ là khung/để sau).
- Trọng tâm chức năng P0 (theo CONF §2.1/§4/§8.1 và ANL-006 §7/§8.1):
  1. Landing/task inbox theo quyền cho V1–V4; quick actions; nhóm menu; giữ deep-link canonical; route/drawer state sống sau F5/Back/Forward.
  2. Ma trận 4 vai ↔ permission; UI gating đúng permission API; SoD/Maker-Checker hiện có; xử lý/ghi rõ F-01 (`inventory:stock:write` khai báo chưa enforce) và F-02 (`GET /config|/reservations|/period-locks` đòi `manage`).
  3. V1: landing quản trị (sức khỏe module, checklist, tổng quan role–user–permission, thay đổi gần đây nếu có nguồn); module toggle/role/user (Core/IAM API hiện có hoặc ghi dependency/fallback); audit/giám sát tối thiểu.
  4. Master data V2: kho đủ trường (`branch_id`, `warehouse_type`, `bin_mode`, `allow_negative_stock`, `require_qc`, policy); Zone/Rack/Bin, bin mặc định, freeze có lý do + audit + enforce; SKU/UoM quy đổi/barcode/category (nếu có)/min-max-safety/tracking; sửa/status/không UUID client; màn Lô & Serial/QC hold.
  5. Chứng từ: tạo/submit phiếu nhập (4 loại in)/xuất (các loại out)/chuyển/kiểm kê từ UI; form nhiều dòng, SKU/warehouse/lot/serial/bin picker, validation, lưu nháp/submit; nhập kho (actual_qty, lot/expiry/serial/bin, partial/backorder, QC Pass/Fail/cách ly, post); xuất (gợi ý FEFO/FIFO/serial, chọn lô/serial/bin, picked_qty, pick/post, lỗi khả dụng); chuyển kho (dispatch, receive thiếu/hỏng/lý do, discrepancy, V3 resolve SoD); kiểm kê (tạo/start/đếm mù nhiều trang/lưu đúng dòng/review/duyệt SoD/threshold, phiếu gain/loss); đảo chứng từ; điều chỉnh/trả NCC/đầu kỳ qua form tạo phiếu.
  6. Chính sách kho (`/config`) đọc/ghi 5 trường tenant + hiển thị policy theo kho; `costing_method` read-only/SoD; audit before/after nếu delta P0 được duyệt.
  7. Khóa/mở kỳ: tạo kỳ (`period_month`/`closed_until`, date picker), mở khóa lý do + checker ≠ maker/actor (picker khi có hợp đồng; fallback validate, không UUID thô), hiển thị maker/người mở/lý do, nút disable.
  8. Trải nghiệm & bảng dữ liệu: form/validation theo trường (`errors[].field/code`), giữ dữ liệu, xác nhận thao tác nguy hiểm (drawer/route, không Modal), loading/empty/error/success, toast đúng vị trí; sticky header/footer, lọc/sort/ẩn-hiện/đổi thứ tự cột/số dòng/trang, context menu chuột phải + 3 chấm mobile, click dòng mở chi tiết, bỏ nút trùng; picker kho/SKU/lô/serial/bin thay text; date picker; `q` thống nhất; ô quét keyboard-wedge; giữ ID canonical cũ + định nghĩa ID mới.
  9. Báo cáo/export: thẻ kho, XNT, Aging dùng filter picker/date; export CSV thật từ `/reports/xnt/export`; lỗi 413 rõ; tab grouping có tác dụng hoặc ẩn/ghi rõ; ngưỡng cận hạn trung thực.
  10. Mobile & a11y: web responsive trong shell module `390×844`, `overflow=0`, touch plugin-owned `≥40px`, safe-area, drawer toàn màn, thanh hành động cố định, bàn phím/focus/aria/contrast, 0 `console.error` do app.
  11. Audit/truy vết tối thiểu: audit writer cho config/period/freeze/voucher/stocktake (tối thiểu P0 nếu delta được duyệt) + lối vào/lọc audit; empty trung thực nếu nguồn thiếu.
  12. P1 (khung/không bắt buộc P0): giữ hàng (reservation) UI, cảnh báo/KPI/notification, workflow duyệt/ủy quyền, báo cáo chất lượng dữ liệu/putaway/XLSX/camera/Ionic/offline.

### 1.3. Ngoài phạm vi & ràng buộc cứng

- **Không mở** `FEAT-76` + `TASK-676..678` + `CONF-S13-003` (kho lạnh/shelf-life/cận hạn); không đổi trạng thái item `Blocked`/`Deferred`/`Open` khác (`TASK-666`, `TASK-683`, `TASK-685`, `TASK-673`, `BUG-377`, `TASK-679`, `BUG-384/385`, `TASK-671/672/674/675`, `TASK-684/686/687`, `BUG-688`, `REFACTOR-13`, `TASK-680..682`...) — chỉ dùng làm đầu vào gap/fallback.
- **Không đổi kiến trúc** Modular Monolith SME; **không thêm dịch vụ nặng** (Kafka, MongoDB, MinIO, read-replica, PgBouncer, ClamAV, Vault, registry); **không** REST/gRPC/Kafka liên module hoặc module→Core; **không** plugin runtime/plugin container; **không** DDL runtime; **không** `size = 100` cứng / cắt im lặng (dùng phân trang chuẩn hoặc `pageThrough`).
- **Không sửa** `src/frontend/shared/**`, Core (`src/backend/src/main/java/com/vn9melody/openerp/core/**`), migration cũ V1–V12, `AGENTS.md`, `.agents/**`, `docs/project_management/**`, tài liệu BA/CONF/handoff/guide/TR/REV khác, `00_READING_GUIDE.md`; **không commit/push**; **không reset/xóa DB/container**; **không tự ký approval/QA**.
- Nếu phát hiện cần thay đổi shared/Core hoặc hợp đồng liên module (ví dụ `TASK-671/672/673/684/686/687`, `BUG-384/385/688`, `BUG-377`, `TASK-666`, `TASK-683`, `TASK-685`, `warehouse_ids` projection): ghi rõ **`[Đề xuất tách item]`** kèm owner/fallback trong `SOL/DES`; **không** đưa vào write scope Dev đợt này và **không** nhận vào `plugins/inventory`.
- **Không thiết kế P1/P2 thành cam kết P0**; mọi phần phụ thuộc `in-app-notification`, `workflow`, `catalog`, IAM user-directory, `document-template`, scheduler phải ghi dependency + fallback, không Pass khống.

---

## 2. Input bắt buộc đọc (theo thứ tự)

1. **Quy tắc & kiến trúc nền**:
   - [AGENTS.md](../../../../AGENTS.md); [sdlc_process.md](../../../../.agents/rules/sdlc_process.md); [core_sdlc.md](../../../../.agents/rules/core_sdlc.md); [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md); [documentation_standards.md](../../../../.agents/rules/documentation_standards.md); [agent_architect.md](../../../../.agents/rules/agent_architect.md); [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) Mục 1–8; [api_standards.md](../../../../.agents/rules/api_standards.md) Mục 1–5; skill [sdlc-workflow](../../../../.agents/skills/sdlc-workflow/SKILL.md).
   - [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md); [ADR-S22-003](../../sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md); [ADR-S22-004](../../sprint_22_modular_monolith/05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md); [ADR-S22-005](../../sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md); [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0.
2. **Rework 4 — quyết định đã chốt**: [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10 (đặc biệt §10.7 — quyết định PM gate CONF), §5.1 reservation, §6/§9 (lịch sử); [00_HANDOFF-S13-REWORK4.md](./00_HANDOFF-S13-REWORK4.md) 0.1; [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) 0.1.
3. **BA 00–04 (Accepted — Owner-directed)**:
   - [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 — **nguồn scope/AC hiện hành**: §1.4 ma trận 4 vai/permission; §2 trong/ngoài/dependency fallback; §3 đối soát AC cũ; §4 24 AC; §5-§6 deliverables/P0-P1-P2; §6.2 mặc định an toàn; §6.3 delta backend dự kiến + rủi ro; §7 ngoài phạm vi/giả định/câu hỏi; §8 truy vết/giới hạn.
   - [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 — nguyên văn, diễn giải, hiện trạng code đã đọc, gap RAW.
   - [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 — 12 sản phẩm/33 URL, `BL-R4-01..20`.
   - [ANL-S13-002](../02_analysis/02_ANL-S13-002_system_admin_workflows.md) (V1), [ANL-S13-003](../02_analysis/03_ANL-S13-003_warehouse_admin_workflows.md) (V2), [ANL-S13-004](../02_analysis/04_ANL-S13-004_warehouse_operations_manager_workflows.md) (V3), [ANL-S13-005](../02_analysis/05_ANL-S13-005_warehouse_operations_staff_workflows.md) (V4) 0.1.
   - [ANL-S13-006](../02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 — 12 `CJ-R4`, state machine, RACI, `GAP-R4-01..24` canonical, `UXP-R4-01..20`, bản đồ màn hình §7, P0/P1/P2 §8, `AX-R4-01..24` §9, mâu thuẫn `M-R4`, rủi ro `RR-R4`, câu hỏi `Q-R4-23..34`.
   - **Lưu ý canonical (PM chốt):** dùng `GAP-R4-01..24` và `UXP-R4-01..20` của `ANL-S13-006` §5.1/§6.4 cho mọi truy vết DES/TRACE; dải số cũ của RAW/BENCH/ANL-S13-003/004/005 chỉ là lịch sử/alias (`M-R4-01/02`). `ANL-S13-003` có tham chiếu `BR-R4-21..34` chưa có bảng định nghĩa (`M-R4-03`, `Q-R4-24`): **không bịa định nghĩa**; bám mô tả `FL-R4-*` + quy tắc backend đã kiểm chứng trong code và ghi rõ quy tắc chốt tại DES.
4. **Thiết kế & kiểm thử lịch sử (tham chiếu, không kế thừa Pass)**: [SOL-S13-001](../05_solutions/01_SOL-S13-001_inventory_solution.md) + [ADR-S13-001..004](../05_solutions/) (lưu ý kiến trúc plugin/gRPC/Kafka trong tài liệu cũ là **lịch sử**, không dùng làm ràng buộc); [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 (ID canonical, §14.7, responsive/sticky/mobile); [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4; [DES-ARCH-S13-001](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md) 0.1; [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md) 0.1; [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.1; [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 3.1; [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 (lịch sử); [REV-S13-004](../09_review/04_REV-S13-004_inventory_rework4_gate.md) 1.0; [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2; [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2.
5. **Code hiện tại (chỉ đọc, tự đọc/kiểm chứng lại trước khi thiết kế)**:
   - Backend: `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/**` (resource/service/dto/entity/repository/api) — đặc biệt `resource/Inventory*Resource.java`, `service/{ReceiptService,IssueService,TransferService,StocktakeService,ReservationService,ReversalService,MasterDataService,ReportService,InventoryPostingService,SodGuard}.java`, `api/InventoryErrorCode.java`, `api/*.java`, `dto/InventoryRequestDtos.java`, `dto/InventoryResponseDtos.java`, `tenancy/*`, `InventoryPermissionGuard.java`, `InventoryOutboxPublisher.java`, `plugin.json`, `ModuleRegistry.java`.
   - Dữ liệu/i18n: `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`; `plugins/inventory/migrations/*.sql` (legacy source từ Sprint 22 — **không phải runtime**); `src/backend/src/main/resources/db/migration` (Flyway một nguồn, hiện tới `V12.12.0__tenant_modules_backfill.sql`; inventory schema tại `V12.10.0__inventory_module_schema.sql`, RLS/grants/view tại `V12.11.0__module_rls_and_grants.sql`).
   - Web: `plugins/inventory/web/src/app/**` — `inventory-plugin-shell.component.{ts,html}`, `core/{inventory-screen-configs.ts,inventory-api.service.ts,inventory-list-state.service.ts,inventory-i18n.service.ts,plugin-permission-checker.ts,inventory.enum.ts,inventory-display.util.ts}`, `screens/inventory-list-screen.component.{ts,html}`, `components/{inventory-data-view,inventory-sku-picker,inventory-stepper,inventory-audit-drawer}.component.{ts,html}`, `i18n/{vi,en}.json`, `styles.css`, `plugin-main.ts`; build qua `scripts/build-web-sme.mjs` → `/modules/inventory/main.js`; script đồng bộ i18n `scripts/sync-inventory-i18n.mjs`; shared `src/frontend/shared/**` (chỉ đọc).
   - Test backend: `plugins/inventory/src/test/java/**` (JUnit 5 + RestAssured trên PostgreSQL/Redis thật; không H2/mock).

---

## 3. Write scope & sản phẩm bàn giao

**Chỉ được tạo/cập nhật các file sau (đường dẫn trong `docs/sprints/sprint_13_plugin_inventory/`):**

| File / ID / phiên bản | Loại | Nội dung bắt buộc |
| :--- | :--- | :--- |
| `05_solutions/02_SOL-S13-002_inventory_rework4_solution.md` — **`SOL-S13-002`** 0.1 | Mới | Phương án tổng thể Rework 4: scope/P0-P1, lựa chọn & trade-off, quyết định kiến trúc/contract (permission/landing, F-01/F-02, idempotency, read contract chuyển kho/lệch, audit tối thiểu, policy Redis, migration), dependency/fallback Core/shared, rủi ro, rollout/rollback (không dịch vụ nặng, giữ monolith) |
| `05_solutions/06_ADR-S13-005_<slug>.md` … `08_ADR-S13-007_<slug>.md` — **`ADR-S13-005`..`ADR-S13-007`** 0.1 | Mới (chỉ tạo nếu cần) | Chỉ tạo cho quyết định kiến trúc/contract thật sự (ví dụ: permission/landing & F-01/F-02; API delta/idempotency; audit/policy/migration). **Không** tạo ADR hình thức; nếu không cần ghi rõ lý do trong `SOL-S13-002` |
| `06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md` — **`DES-UI-S13-002`** 0.1 | Mới (bắt buộc) | Thiết kế UI/UX chi tiết toàn bộ P0 (và khung P1 nếu cần): route/nav/landing, screen-by-screen, drawer/wizard/stepper, state URL, stable ID, i18n key, component/file map, Desktop + Mobile, a11y, trạng thái/lỗi, dependency fallback |
| `06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md` — **`DES-API-S13-003`** 0.1 | Mới (bắt buộc; ghi N/A có lý do cho phần không đổi) | Delta API/contract: endpoint dùng lại/ thêm/sửa, method/path/query/body/response DTO record, error code `UPPER_SNAKE_CASE` + `ResponseKey` + params, permission, tenant/scope, validation, audit writer, idempotency, phân trang/`pageThrough`, test approach PG/Redis thật |
| `06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md` — **`DES-DB-S13-003`** 0.1 | Mới (bắt buộc; nếu không cần migration ghi rõ lý do) | Delta schema/migration additive (nếu cần): file Flyway chính xác, bảng/cột/index/constraint/trigger, RLS/grants `openerp_app`, backfill/validate mềm dữ liệu hiện có, rollback/backup; nếu không cần: liệt kê bảng/cột hiện có dùng + lý do |
| `06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md` — **`DES-ARCH-S13-002`** 0.1 | Mới (bắt buộc) | Kiến trúc module boundary; in-process API/outbox; permission/scope/tenant isolation; landing/permission-driven; dependency/fallback Core/shared; file map backend/web; build/delivery; không dịch vụ nặng; test strategy |
| `06_designs/01_TRACE-S13-001_ac_traceability.md` — **`TRACE-S13-001`** cập nhật additive (tăng version, giữ lịch sử) | Cập nhật | Thêm ma trận `AC-S13-004-01..24` ↔ thiết kế (mục/version) ↔ route/screen/ID ↔ API/DB/permission ↔ kiểm chứng QA ↔ nguồn `CJ/FL/GAP/UXP`; giữ toàn bộ nội dung cũ (AC-01..33 lịch sử); không AC mồ côi; P1 ghi rõ |
| `07_items/TASK-766_architect_rework4_ui_ux_and_api_db_design.md`, `07_items/TASK-767_pm_des_gate_and_dev_handoff.md` | Cập nhật | Chỉ mục bàn giao/trạng thái/tóm tắt/kiểm chứng của chính 2 item này; **không** chuyển `Done`; không sửa item khác |

**Không được sửa:** code (`plugins/**`, `src/**`), `01_raw_notes/`, `02_analysis/`, `03_benchmarks/`, `04_confirmation/`, tài liệu `05_solutions/`/`06_designs/` cũ (chỉ thêm file mới/`TRACE`), `00_READING_GUIDE.md`, `07_items/` khác `TASK-766`/`TASK-767`, `08_testing/`, `09_review/`, `docs/06_user_guides/**`, `docs/07_deployment_guides/**`, `docs/08_developer_guides/**`, `docs/project_management/**`, `.agents/**`, `src/frontend/shared/**`. Thấy cần đổi ngoài write scope → ghi `[Đề xuất tách item]`/ghi chú trong `SOL/DES` gửi PM, không tự sửa.

---

## 4. Yêu cầu đầu ra thiết kế (để Dev code ngay)

### 4.1. Route, điều hướng & landing (DES-UI + DES-ARCH)

- **Landing mặc định mới**: đề xuất route `/apps/inventory/home` (hoặc tương đương; ghi rõ path canonical) làm điểm vào mặc định thay `/stock` (`inventory-plugin-shell.component.ts:14` hiện `DEFAULT_ROUTE = '/stock'`); giữ 10 route canonical (`/apps/inventory/{warehouses,skus,stock,receipts,issues,transfers,stocktakes,stock-card,reports,period-locks}`) và alias số ít → số nhiều.
- **Nội dung landing theo quyền** (không hardcode tên role): 4 nhóm vai V1–V4 = tập permission theo `CONF-S13-004` §1.4. Dữ liệu dựng từ API thật; thẻ số đếm click mở danh sách đã lọc đúng kho/trạng thái; giữ filter/kho trên URL; F5/Back/Forward khôi phục.
  - V4 "Việc của tôi": chờ nhận (`READY_TO_RECEIVE`), chờ QC (`IN_QC`), chờ soạn/xuất (`DRAFT`/`READY_TO_DISPATCH`), chờ nhận chuyển (`IN_TRANSIT` kho đích), đang kiểm kê (`COUNTING`); quick actions Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu; ô quét.
  - V3: việc chờ duyệt/lệch/treo/kiểm kê; KPI thật (chỉ số có nguồn); phạm vi kho picker.
  - V2: checklist cấu trúc kho/master data/policy/bin khóa/kỳ; cảnh báo dữ liệu thiếu nếu có nguồn.
  - V1: sức khỏe module (`tenant_modules`/ModuleRegistry), checklist thiết lập, tổng quan role–user–permission (Core/IAM API hiện có hoặc ghi fallback), thay đổi gần đây (chỉ khi có nguồn).
- **Menu nhóm theo tác vụ**: Tổng quan · Danh mục (Kho & vị trí, SKU/UoM, Lô & Serial/QC) · Chứng từ (Nhập, Xuất, Chuyển, Kiểm kê) · Tồn & Báo cáo · Kiểm soát (Chính sách kho, Khóa kỳ, Lịch sử & truy vết). Ẩn/disable mục thiếu quyền kèm tooltip i18n. Không phụ thuộc submenu Core (`TASK-672/673/686/687`) để làm landing/nhóm menu plugin.
- **Deep-link & drawer**: giữ quy ước hiện có (`?drawer=...`, `?id=...`, `?step=...`, `?strategy=...`, `?warehouse=...`, `?auditTab=...`, `?page=`, `?size=`, filter/sort/cột); mọi tab/step/strategy/warehouse/filter/page/drawer phải 2 chiều URL; Back/Forward/F5 khôi phục; xử lý `BUG-688` trong phạm vi plugin (nếu nguyên nhân router/Core → ghi rõ `[Đề xuất tách item]` + fallback).
- **Design tokens/shared**: chỉ dùng `@shared/*` (data-view/table, `app-pagination`, `app-tab-strip`, `app-sharp-*`, drawer...); không thư viện UI thứ 3; không sửa `src/frontend/shared/**`; `[drawer-footer]` không `bg-surface`/`border-t`; không Modal; high-density `text-xs/text-sm`, `p-1/p-2`, `gap-1`, `rounded-none/sm`.

### 4.2. Luồng P0 chi tiết (DES-UI + DES-API + DES-ARCH)

Với **mỗi luồng** dưới đây, thiết kế phải có: điểm vào (landing/quick action/menu/danh sách), quyền cần (permission API + UI gating), drawer/route/step, trường nhập + validation client/server, API call (method/path/body/response), trạng thái/loading/empty/error/success, error code/field mapping, stable ID, kết quả/hậu điều kiện, fallback dependency.

1. **Tạo/submit phiếu** (nhập 4 loại in, xuất các loại out, chuyển kho, kiểm kê): chọn kho (picker, giữ `?warehouse=`), loại phiếu, dòng SKU bằng picker (mã/tên/ĐVT/tracking), số lượng/UoM, tham chiếu; lưu nháp/submit; không submit phiếu rỗng; lỗi theo trường/dòng + giữ dữ liệu; liên kết mở đúng phiếu vừa tạo; permission `voucher:manage`/`stocktake:manage` (nếu thiếu: ẩn/disable + tooltip); idempotency do server/DES quyết, **không sinh UUID client làm identity** (`inventory-list-screen.component.ts:1219-1228` hiện `newUuid()` cho `idempotency_key`/`skuBaseUomId`).
2. **Nhập kho & QC** (`AC-S13-004-08/09`): phiếu `READY_TO_RECEIVE`; nhập `actual_qty`, `lot_no`/`expiry_date` theo lô, `serial_ids`, `bin_id` (khi bật bin hoặc bin mặc định); thiếu chọn `COMPLETE_SHORT`/`BACKORDER`; `require_qc` + lô → `IN_QC`; khối QC Pass/Fail (`pass_qty+fail_qty=actual_qty`, lỗi `INV_QC_SUM_MISMATCH`), phần Fail vào lô `FAIL` không khả dụng; phiếu bù `-BO DRAFT` liên kết; `POSTED`; 5 chỉ số/ledger cập nhật; xác nhận trước; permission `voucher:post`.
3. **Xuất kho** (`AC-S13-004-10`): chiến lược FEFO/FIFO/SERIAL (URL `?strategy=`), gợi ý picking (lô/HSD/bin/available/lý do), chọn/quét lô/serial/bin, `picked_qty`; `pick` gửi `line_id/picked_qty/lot_id/serial_ids/bin_id`; vượt `available` → 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` theo dòng kèm `available`/`requested` + gợi ý; chặn serial sai/không `IN_STOCK`/sai kho, lô hết hạn/khóa (`ERR_SERIAL_*`/`INV_LOT_*`); Pick → `READY_TO_DISPATCH`; Post → `POSTED`; xác nhận trước; permission `voucher:post`.
4. **Chuyển kho** (`AC-S13-004-11`): tạo phiếu (nếu được quyền), dispatch chọn lô/serial; kho đích receive buộc nhập `received_qty`, `damaged_qty`, `reason_code` từng dòng (không mặc định nhận đủ); dispatch → `IN_TRANSIT` (`on_hand` kho đi giảm, `in_transit` kho đích tăng); đủ → `POSTED`; thiếu/hỏng → `RECEIVED_WITH_DISCREPANCY` + `TransferDiscrepancy OPEN`; V3 (≠ creator, `voucher:approve`) resolve với `lineId`/resolution/lý do → `POSTED`, `in_transit=0`; V4 không nút resolve; SoD `SOD_VIOLATION`. **Cần `DES-API-S13-003` bổ sung read contract dòng/lệch** (hiện `GET /transfers` không có endpoint lines/discrepancy; UI gửi `lines: []`). Ghi rõ `mode=ONE_STEP`/cùng kho sau khi xác nhận code.
5. **Kiểm kê** (`AC-S13-004-12`): tạo phiên (kho, phạm vi, `blind_count`), start; tải đủ dòng (`pageThrough`, >1 trang), lưu **chỉ dòng đã nhập** (không ghi 0 cho dòng chưa đếm), ID dòng duy nhất; khi `COUNTING` + blind không trả/hiển thị `system_qty`/`variance`; `review` dùng `stocktake:manage` (sửa gating UI hiện gate bằng `voucher:approve`); `REVIEWING` mới lộ chênh lệch; V3 duyệt `voucher:approve`, actor ≠ creator, `threshold_check`/`INV_VARIANCE_THRESHOLD`, kỳ khóa `ERR_PERIOD_CLOSED`; `POSTED` + phiếu `STOCKTAKE_GAIN/LOSS`; V4 không nút duyệt; xác nhận trước.
6. **Đảo chứng từ & điều chỉnh/trả NCC/đầu kỳ** (`AC-S13-004-13`): chỉ phiếu `POSTED` mới có action đảo; quyền `voucher:approve`, actor ≠ creator; lý do bắt buộc, ngày ghi sổ, tóm tắt tác động, xác nhận; tạo phiếu `REVERSAL POSTED`, gốc `REVERSED`; lỗi `SOD_VIOLATION`/`ERR_PERIOD_CLOSED`/`ERR_REVERSAL_WOULD_NEGATIVE`/`ERR_VOUCHER_IMMUTABLE`; liên kết gốc/đảo + audit 3 tab; form điều chỉnh/trả NCC/đầu kỳ dùng form tạo phiếu loại in/out.
7. **Master data** (`AC-S13-004-05/06`): kho đủ trường (`branch_id`, `warehouse_type`, `bin_mode`, `allow_negative_stock`, `require_qc`); Zone → Rack → Bin; bin mặc định; freeze/mở khóa có lý do + audit + enforce (bin khóa không dùng được khi nhập/xuất/kiểm kê); validate chuỗi thuộc kho/trùng mã (`INV_ZONE_CODE_EXISTS`/`INV_RACK_CODE_EXISTS`/`INV_BIN_CODE_EXISTS`, `INV_WAREHOUSE_HAS_STOCK`); SKU (`sku_code`, `name`, `barcode`, `category` nếu có, `tracking_mode`, Base UoM + UoM quy đổi `>0` đúng một base, `min_qty`/`max_qty`/`safety_stock`) — lỗi `INV_UOM_*`/`INV_SKU_CODE_EXISTS`/`INV_SKU_HAS_STOCK`; không UUID client; sửa SKU audit before/after; màn Lô & Serial/QC hold (`GET /lots`, `POST /lots/{id}/qc-hold`, `GET /serials`).
8. **Chính sách kho** (`AC-S13-004-16`): màn đọc/ghi `GET/PUT /config` 5 trường (`allow_negative_default`, `require_qc_default`, `near_expiry_days`, `stale_transit_days`, `costing_method` read-only/SoD); validate; hiển thị policy theo kho (`allow_negative_stock`, `require_qc`, `bin_mode`); audit before/after nếu delta được duyệt; ghi rõ rủi ro policy đang ở Redis (`ReportService.java:533/549`) không nằm trong `pg_dump` (`scripts/sme/backup.mjs`).
9. **Khóa/mở kỳ** (`AC-S13-004-14`): tạo kỳ date picker (`period_month`/`closed_until`), trùng tháng `INV_PERIOD_OVERLAP`; mở khóa lý do bắt buộc + checker ≠ maker/actor (picker khi có hợp đồng `TASK-685`, fallback ô nhập validate, không hiển thị UUID thô), hiển thị maker/người mở/lý do; `UNLOCKED` disable nút; `SOD_VIOLATION`; audit close/unlock (delta P0).
10. **Báo cáo/export** (`AC-S13-004-19`): XNT/Aging, filter kho/SKU picker + date picker; nút "Xuất file" tải file thật từ `GET /reports/xnt/export` (tối thiểu CSV; XLSX P1, không hứa); lỗi `INV_DATE_RANGE_INVALID`/413 `INV_EXPORT_TOO_LARGE` i18n, không cắt im lặng; tab `by-lot`/`by-serial` hoạt động thật hoặc ẩn/ghi rõ; ngưỡng `near_expiry` trung thực (7 ngày cứng hiện hành hoặc theo cấu hình nếu nối).
11. **Audit & landing V1/V3** (`AC-S13-004-01/22`): màn/lối vào audit, lọc actor/thời gian/entity/3 tab; rõ writer nào có/không có, empty trung thực.
12. **P1 (khung)**: reservation UI (`AC-15`), cảnh báo/KPI (`AC-21`), workflow/ủy quyền/audit đầy đủ (`AC-22`), báo cáo chất lượng dữ liệu/putaway/XLSX/camera/Ionic/offline (`AC-23`) — thiết kế khung + dependency + fallback, không cam kết P0.

### 4.3. API delta (DES-API-S13-003)

- **Dùng lại tối đa** endpoint hiện có dưới `/api/v1/inventory/**` (receipts, issues, transfers, stocktakes, warehouses, skus, lots, serials, reservations, stock-balances, stock-card, reports, period-locks, audit, config, plugin-manifest; xem RAW §2.3c/ANL-006 §5.2). Nêu rõ endpoint nào dùng nguyên, endpoint nào cần thêm/sửa.
- **Delta dự kiến cần quyết định cụ thể** (từ CONF §6.3, ANL-006 §5.2/§10):
  - Read contract **dòng/lệch chuyển kho** (ví dụ `GET /transfers/{id}/lines`, dòng/discrepancy) — hiện chưa có; cần cho UI nhận/resolve; additive.
  - **Audit writer tối thiểu** cho config/period/freeze (và voucher/stocktake nếu thiếu) + before/after; audit đọc/lọc; xác nhận `audit/entity` hiện có.
  - **Validate chuỗi Zone/Rack/Bin** thuộc kho/chi nhánh; **enforce bin khóa** ở nhập/xuất/kiểm kê; `branch_id` hợp lệ (hoặc fallback nếu Core chưa có).
  - **F-01/F-02**: quyết định cụ thể — `inventory:stock:write` (hiện khai báo `plugin.json:85` + `ModuleRegistry.java:319`, chưa có `@RequirePermission`/enforce) có được enforce hay bỏ khỏi ma trận hiệu lực; quyền đọc `GET /config`, `GET /reservations`, `GET /period-locks` hiện đòi `manage` — thêm quyền đọc hẹp/additive hoặc nới endpoint (ghi rõ ma trận/seed/AC). Không dùng `stock:write` làm căn cứ phân quyền hiệu lực khi chưa xử lý.
  - **Idempotency/identity**: thay `newUuid()` client (`inventory-list-screen.component.ts:1219-1228`) cho `idempotency_key`/`base_uom_id`; cơ chế server/DES; không nhận UUID client làm identity.
  - Xác nhận `PARTIAL_POSTED`, `mode=ONE_STEP`, `scope_type`/`binIds`, `TRANSIT_STALE`, nguồn `barcode` (`sku_code`/`barcode`/`lot_no`/`serial_no`/bin code), `threshold_check` (`abs(variance)>1`?), audit writers — **`Chưa kiểm chứng`** trong BA (`M-R4-06`); tự kiểm code và ghi rõ hành vi thật/đề xuất; phần chưa duyệt chuyển P1/ghi rõ.
  - Fallback cho `TASK-683` (catalog/UoM/category/partner: fallback plugin-owned/`inventory.catalog.unavailable`, không bịa danh mục), `TASK-685` (IAM user-directory picker: fallback validate, không UUID thô), `warehouse_ids` projection (dùng `branchIds` + ẩn/403 kho ngoài phạm vi; ghi rõ fail-open hiện tại; đầy đủ P1/DEP).
- **Chuẩn bắt buộc:** 4 khuôn mẫu `api_standards.md` (single/paginated `{items,page,size,total_items,total_pages}`/list `{items}`/error `{success:false,code,message,params,errors:[{field,code,params}],timestamp}`); `code` `UPPER_SNAKE_CASE`; `ResponseKey` (cấm string literal key); DTO `record`/class định kiểu (cấm `Map<String,Object>`); `@RequirePermission` backend là lớp chặn cuối; tenant từ JWT/context, RLS fail-closed; validate server-side; phân trang chuẩn/`pageThrough` (cấm `size=100` cứng); không hardcode URL frontend; test JUnit 5 + RestAssured trên **PostgreSQL + Redis thật** (không H2/mock), gồm test quyền âm 403/SoD/tenant/kỳ khóa/validation; nêu file test/evidence cần cho Dev.

### 4.4. DB delta (DES-DB-S13-003)

- **Chỉ thêm nếu thật cần**. Trước khi thiết kế migration, kiểm tra Flyway tại `src/backend/src/main/resources/db/migration` (hiện hành tới **`V12.12.0__tenant_modules_backfill.sql`**; inventory schema `V12.10.0__inventory_module_schema.sql`, RLS/grants/view `V12.11.0__module_rls_and_grants.sql`). Nếu cần migration mới: dùng version kế tiếp **`V12.13.0__<slug>.sql`** (không sửa V1–V12); `plugins/inventory/migrations/` là nguồn legacy từ Sprint 22, **không phải runtime**.
- Yêu cầu: additive; an toàn với dữ liệu QA hiện có (không reset DB); RLS ENABLE/FORCE + policy fail-closed + grant `openerp_app` đúng chuẩn V12.11; entity `@RegisterEntity(moduleKey="inventory")` nếu thêm entity; backfill/validate mềm có kế hoạch; rollback/backup trước migration (ghi rõ); cấm DDL runtime. Nếu không cần schema mới: liệt kê bảng/cột/index hiện có dùng (`inventory_vouchers`, `inventory_voucher_lines`, `stock_ledger_entries`, `stock_balances`, `stock_reservations`, `transfer_discrepancies`, `stocktake_sessions`/`lines`, `period_locks`, `lots`, `serials`, `inventory_audit_logs`, `inventory_lineage`, `module_outbox_events`...) và lý do không cần migration.

### 4.5. Kiến trúc & file map (DES-ARCH-S13-002)

- Module boundary: `inventory` trong `plugins/inventory` (tên thư mục legacy, package `com.vn9melody.openerp.plugins.inventory`), in-process; giao tiếp liên module chỉ qua interface CDI trong `api/` hoặc outbox `module_outbox_events`; không import entity/repository/service module khác; không REST/gRPC/Kafka nội bộ.
- Permission/scope: ma trận 4 vai ↔ permission `CONF-S13-004` §1.4; gating UI + backend; tenant/RLS; `branchIds`/kho; ghi rõ fallback `warehouse_ids`/`TASK-685`/`TASK-683`.
- File map backend/web cụ thể (file tạo/sửa/lý do), điểm chèn landing/drawer/component mới, component dùng lại (`inventory-data-view`, `inventory-sku-picker`, `inventory-stepper`, `inventory-audit-drawer`, `app-tab-strip`, `app-pagination`, context menu...), không tạo component ad-hoc trùng shared.
- Build/delivery: `scripts/build-web-sme.mjs` (dist `/modules/inventory/main.js`), không đổi kiến trúc 4 container, không thêm dịch vụ; test strategy (backend PG/Redis thật, QA Dual-Mode `1440×1000`/`390×844`, một `TR-S13-001` canonical).

### 4.6. i18n (DES-UI)

- Key mới phải có đủ **4 file** `vi`/`en` parity: `plugins/inventory/web/src/i18n/{vi,en}.json` + `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`; đồng bộ qua `scripts/sync-inventory-i18n.mjs`; giữ key cũ (kể cả legacy `PLUGIN_*`/`inventory.section.title` trừ khi PM duyệt đổi tên — mặc định giữ); 0 raw key, 0 emoji; ngày `dd/MM/yyyy HH:mm`; enum qua `inventory.enum.*`; chuỗi nội suy có `{params}`.
- Liệt kê **nhóm key** (không cần toàn bộ text nhưng đủ để Dev không bịa): landing/task inbox từng vai, nhóm menu, nút/quick action, cột/badge/trạng thái mới (gồm QC/backorder/discrepancy/reverse/threshold), label field + placeholder + tooltip + `aria-label`, thông báo lỗi theo `code` (`INV_*`/`ERR_*`/`SOD_VIOLATION`/`MODULE_DISABLED_FOR_TENANT`), xác nhận thao tác nguy hiểm, empty/loading/error/success, toast, phân trang/cột, Mobile.

### 4.7. Stable ID & QA hooks

- Giữ nguyên ID canonical QA hiện có (đối chiếu `DES-UI-S13-001` 0.7 §14.7 và code); ID mới đúng khuôn `inventory-<screen>-<element>[-<key>]` ASCII kebab-case, ổn định, duy nhất, không index/random/text hiển thị; component shared có `inputId`/`buttonId`/`panelId`/`ariaLabel` nếu cần; màn quản trị module dùng prefix `module-admin-*`/`platform-modules-*`/`platform-tenant-modules-*` (không tạo ID Core mới).
- Với **từng AC P0**, nêu tiêu chí đo được (Given/When/Then rút gọn), ID selector chính, kịch bản QA Dual-Mode Desktop `1440×1000` + Mobile `390×844`, dữ liệu/tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE), seed role/user theo ma trận (ghi rõ seed kiểm thử, không sửa production seed; không reset DB), ảnh luồng end-to-end nhúng **một** `TR-S13-001` canonical bản mới (dự kiến 5.0).

---

## 5. Quyết định & mặc định PM đã chốt (từ gate `TASK-765`)

1. **Phạm vi chốt**: chấp nhận **20 AC P0** (`AC-S13-004-01..14, 16..20, 24`) và **4 AC P1** (`AC-S13-004-15, 21, 22, 23`) theo `CONF-S13-004` §4/§6.1; P1/P2/Blocked ngoài phạm vi trừ khi Chủ dự án yêu cầu riêng. Thứ tự ưu tiên: P0 đủ contract trước; P1 chỉ khung nếu không cản trở.
2. **Landing/task inbox theo permission** (không hardcode tên role): 4 vai = tập permission theo `CONF-S13-004` §1.4; QA sẽ tạo/quản lý role/user theo ma trận (seed kiểm thử, không sửa Core/seed production); `Q-R4-01`, `Q-R4-25` vẫn **Pending** cho Chủ dự án nhưng **không chặn** thiết kế/code.
3. **Câu hỏi không chặn P0** dùng mặc định an toàn/fallback theo `CONF-S13-004` §6.2; Architect ghi rõ từng mặc định trong `SOL/DES`; không tự ký xác nhận khách hàng. Các mặc định chính: `STRICT_BLOCK` mặc định; `AVCO` (costing read-only/SoD); `bin_mode` mặc định `NONE` có bin `DEFAULT` nếu chưa chốt; mobile P0 = web responsive `390×844` + ô quét keyboard-wedge (Ionic `inventory-m-*`/camera/offline P2); export CSV tối thiểu (XLSX P1); policy lưu Redis trong đợt này + ghi rủi ro backup + audit tối thiểu nếu duyệt; `threshold_check` theo quy tắc backend hiện hành; user picker fallback validate, không UUID thô; UoM/catalog fallback; `warehouse_ids` dùng `branchIds` + ẩn/403 kho ngoài phạm vi (đầy đủ P1/DEP).
4. **Ưu tiên UX/UI hoàn thiện, thân thiện thực chất cho 4 vai**; không thêm dịch vụ nặng; không đổi kiến trúc; không sửa `src/frontend/shared/**`; phụ thuộc Core/shared giữ nguyên trạng thái item, ghi dependency/fallback trong design, không nhận vào write scope `plugins/inventory`.
5. **Thiết kế tối giản-khả thi nhưng đủ contract** cho 20 AC P0 rộng: tận dụng API/service/component hiện có; delta backend additive nhỏ; không viết lại toàn bộ module; đủ chi tiết để Dev code ngay; PM không tự hạ AC P0 thành Done; QA đánh giá trung thực phần đạt/chưa.
6. **Điểm nhạy cảm phải xử lý/ghi rõ trong DES trước khi giao Dev**:
   - F-01 `inventory:stock:write` khai báo nhưng chưa enforce (`plugin.json:85`; `ModuleRegistry.java:319`; không có `@RequirePermission`).
   - F-02 `GET /config` → `inventory:config:manage` (`InventoryGovernanceResource.java:110`), `GET /period-locks` → `inventory:period:manage` (`:52`), `GET /reservations` → `inventory:reservation:manage` (`InventoryReservationResource.java:37`): quyết định nới/đọc hẹp hoặc fallback; cập nhật ma trận/seed/UI gating.
   - Policy Redis không backup (`ReportService.java:533/549`; `scripts/sme/backup.mjs` chỉ `pg_dump`): audit tối thiểu/ghi rủi ro vận hành; chuyển DB/backup là P1.
   - UI hiện thiếu: `inventory-screen-configs.ts:232,260,287,310` `actions: []` (receipts/issues/transfers/stocktakes); `SCREEN_KEYS` 10 màn (không policy/reservation/reverse/QC); `DEFAULT_ROUTE = '/stock'` (`inventory-plugin-shell.component.ts:14`); `newUuid()` client (`inventory-list-screen.component.ts:1219-1228`); transfer read contract dòng/lệch thiếu.
   - Các item `Chưa kiểm chứng` trong BA (`M-R4-06`): `PARTIAL_POSTED`, `ONE_STEP`, `scope_type`, `TRANSIT_STALE`, audit writers, nguồn `barcode`, `threshold_check` — tự kiểm code, ghi rõ hành vi thật/đề xuất.
   - `ANL-S13-003` thiếu bảng `BR-R4-21..34` (`M-R4-03`, `Q-R4-24`): không bịa; bám `FL-R4-*` + code; ghi rõ quy tắc chốt trong DES.
7. **Không nhảy cóc**: PM sẽ chạy gate DES `TASK-767` sau khi Architect bàn giao; chỉ khi đạt mới giao Dev `TASK-768` (backend) / `TASK-769` (web/UI) → QA `TASK-770`. **Không commit/push; không reset DB; không tự ký approval/QA.**

---

## 6. Acceptance / kiểm chứng của gói Architect

- 8+ tài liệu thiết kế đúng tên/ID/version 0.1 (Draft, chờ gate `TASK-767`), metadata chuẩn, link tương đối hợp lệ, tiếng Việt có dấu, không emoji; `SOL`/`ADR`/`DES` ghi rõ `Đã kiểm chứng`/`Chưa kiểm chứng`/`Đề xuất`.
- **100% 24 AC** (`AC-S13-004-01..24`) được truy vết tới thiết kế (mục/version), route/screen/ID, API/DB/permission, kịch bản kiểm chứng; không AC mồ côi; P0 đủ DB/API/UI để code; P1 ghi rõ khung/dependency/fallback.
- Không đổi kiến trúc; không thêm dịch vụ nặng; không sửa shared/Core/code/BA/CONF/guide/TR/REV/item khác; không tạo TR thứ hai; không tự ký approval/QA.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` chạy thật, sạch lỗi mới; ghi kết quả vào `TASK-766` (và handoff §7).
- Bàn giao lại: cập nhật `TASK-766`, `TASK-767` (trạng thái `In Review` chờ PM gate DES; **không Done**), ghi rõ file đổi/lệnh/kết quả/giới hạn/câu hỏi mở; PM gate `TASK-767` kiểm tra trước khi giao Dev.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Thiết kế Rework 4 (`SOL/ADR/DES/TRACE`) + cập nhật `TASK-766/767` | Not Run — chờ `sdlc-architect` | Chưa có |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | Not Run — chờ Architect | Chưa có |

---

## 7. Trạng thái người nhận & bước tiếp

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-architect` | — | Pending | Chưa nhận/phản hồi |

- **Bước tiếp**: `sdlc-architect` nhận việc `TASK-766`, đọc input §2, thiết kế theo §4, cập nhật `TASK-766`/`TASK-767` và bàn giao lại PM gate DES `TASK-767`. Nếu thiếu dữ liệu/quyết định nghiêm trọng → ghi rõ câu hỏi/đề xuất trong `SOL/DES` + báo PM, không bịa.
- **Không** coi Issued là Approved/QA Pass; không commit/push; không restart/xoá DB/container; không tự ký khách hàng.

---

## 8. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-pm` | Lập work order PM → `sdlc-architect` sau gate `CONF-S13-004` Accepted (Owner-directed) (`TASK-765`): input/version, write scope `SOL/ADR/DES/TRACE` mới + `TASK-766/767`, yêu cầu đầu ra UX/UI 4 vai, API/DB/ARCH delta, quyết định/mặc định PM (a–e), điểm nhạy cảm F-01/F-02/policy/UI gaps, kiểm chứng & bước tiếp | Issued — Ready for `sdlc-architect` |
