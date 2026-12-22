# [TASK-802] PM/BA/Architect — Sprint 14 CRM rework phân tích 00–04 + tạo thiết kế 05–06 (Owner decision A, docs-only)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | `TASK-802` / Task quy trình Sprint 14 (rework phân tích + design draft) / `docs/sprints/sprint_14_plugin_crm/**`, `docs/project_management/**` |
| Severity / trạng thái | **High** (blocker Design Ready của Sprint 14) / **In Review** — PR #178 docs-only chờ review/merge; PM/Architect Self-reviewed; Owner confirmation delta AC/NFR **Pending**; Gate DES **Pending** |
| Owner/agent / reviewer | `sdlc-pm` điều phối; `sdlc-ba` viết lại 00–04; `sdlc-architect` tạo 05–06 / Owner xác nhận delta AC/NFR + reviewer độc lập Pending |
| Ngày / input version | 2026-12-22 / Owner decision A 2026-12-22; `READ-S14-001` 2.0; `CONF-S14-001` 2.0; baseline cũ `1.0`/2026-11-15 (lịch sử) |
| depends_on / blocks | depends: Owner decision A 2026-12-22 + review `REV-S14-001` 1.0 / blocks: Gate DES, `07_items` triển khai, `08_testing` thực thi của Sprint 14 |
| Write scope | Chỉ `docs/sprints/sprint_14_plugin_crm/**` + `docs/project_management/**`; không sửa code/ModuleKey/ModuleRegistry/tests/AGENTS/rules/plugins/DB |

## 1. Mục tiêu & nguồn

- **Nguồn Owner:** ngày 2026-12-22, sau báo cáo review Sprint 14 (5 file 00–04 lỗi thời, chưa có 05–06, CRM chưa phải module), Chủ dự án chọn **"A" — CRM trở thành module thứ 11 in-process trong Modular Monolith**, tiếp tục Sprint 14.
- **Mục tiêu đợt:** (1) viết lại 00–04 theo kiến trúc Modular Monolith SME + rule hiện hành (bao gồm follow-up 4/5 và các điều cấm 36–44 đã merge trên `origin/develop` `2df114d8`); (2) tạo 05_solutions & 06_designs (SOL/ADR/DES-ARCH/DB/API/UI/TRACE) ở trạng thái Design Draft; (3) ghi rõ delta AC/NFR cần Chủ dự án xác nhận; (4) tạo biên bản review `REV-S14-001` và cập nhật reading guide/logs.
- **Không làm đợt này:** không viết code `plugins/crm`, không sửa `ModuleKey`/`ModuleRegistry`/`tests`/`AGENTS`/rules/code; không tạo item `07_items/` Sprint 14 hay `08_testing/`; không chạy rebuild/QA browser.

## 2. Đầu ra & phạm vi tài liệu

- **Reading guide:** [00_READING_GUIDE.md](../../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) `2.0` — thứ tự 00→01→02→03→04→05→06, quyết định Owner A, gate checklist trung thực, ID reservation/backlog, lịch sử 1.0.
- **BA (00–04):**
  - [RAW-S14-001](../../sprints/sprint_14_plugin_crm/01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) `1.0` — 8 trụ cột + 2 nhóm nền tảng, vai trò đủ, module #11 in-process, lịch sử 0.4.
  - [ANL-S14-001](../../sprints/sprint_14_plugin_crm/02_analysis/01_ANL-S14-001_crm_customer_workflows.md) `1.0` — 10 luồng, BR-C01..C23, EC-01..12, US-S14-01..31, UI/UX theo rule §7.2–§13, contract in-process, RMA state thống nhất, lịch sử 0.4.
  - [BENCH-S14-001](../../sprints/sprint_14_plugin_crm/03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) `1.0` — nguồn/ngày truy cập, L07/L10 in-process, lịch sử 0.1.
  - [CONF-S14-001](../../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) `2.0` — Q1–Q13 chốt cụ thể, 33 AC (`AC-01..AC-33`), scope in/out, phụ lục trace sơ bộ, **Delta AC/NFR Pending Owner confirmation**; lịch sử 1.0 APPROVED 2026-11-15 giữ nguyên.
- **Architect (05–06) — Design Draft / Pending Gate DES:**
  - [SOL-S14-001](../../sprints/sprint_14_plugin_crm/05_solutions/01_SOL-S14-001_crm_module_solution.md) `1.0`
  - [ADR-S14-001](../../sprints/sprint_14_plugin_crm/05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) `1.0` — mở rộng 10 → 11 module in-process
  - [ADR-S14-002](../../sprints/sprint_14_plugin_crm/05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) `1.0` — hợp đồng tích hợp in-process
  - [DES-ARCH-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) `1.0`
  - [DES-DB-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) `1.0`
  - [DES-API-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) `1.0`
  - [DES-UI-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) `1.0`
  - [TRACE-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/01_TRACE-S14-001_crm_traceability.md) `1.0`
- **Review record:** [REV-S14-001](../../sprints/sprint_14_plugin_crm/09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) `1.0` — biên bản review phân tích/thiết kế, ghi nhận Owner decision A; không phải Gate DES/DoD closure.
- **Logs:** `docs/project_management/{work_log,changelog,task_board}.md` cập nhật trạng thái, quyết định, giới hạn (delta AC/NFR Pending; Gate DES Pending).

## 3. Quyết định thiết kế chính (tóm tắt)

- **Module #11 in-process:** `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")`, `plugins/crm` Maven lib `plugin-crm`, `@RegisterEntity(moduleKey="crm")`, `pu-crm`, schema `public` + `tenant_id` + RLS fail-closed, Flyway additive sau `V12.13.0`, bundle `/modules/crm/main.js`, route `/apps/crm`; cập nhật `ModuleRegistry`/permission seed/tests 10→11 ở bước implementation (không sửa đợt này).
- **Tích hợp:** CDI interface trong `api/` của module sản xuất + outbox `module_outbox_events` (idempotent `event_id`); không REST/hàng đợi/giao thức nhị phân nội bộ, không import internal module khác. Inventory hiện chưa có interface công bố cho available/reserve/release — `ADR-S14-002` đề xuất contract mới (`PROPOSED`) và dùng event thật `inventory.reservation.created/released`, `inventory.voucher.posted/reversed`; document-template dùng event `doctpl.email.sent`.
- **UI/UX:** rule §7.2–§13; 1 `<h1>`/màn, copy nghiệp vụ, alignment 32±1/≥40px, shared component, table mặc định 100/size explicit/context menu/scroll reachability, context store `openerp.ctx.v1.crm.<tenantId>.<userId>` ≤2048 byte URL-first, route alias, stable ID `<crm>-<screen>-<element>[-<key>]`, static cache/served==local, viewport matrix 1440×1000/1366×768/840×700/911×433/390×844.

## 4. Kiểm chứng & trạng thái

- Kiểm tra bảng markdown toàn Sprint 14: 0 dòng lệch cột.
- ID liên tục/không trùng: `AC-01..33`, `US-S14-01..31`, `BR-C01..C23`, `EC-01..12`, `Q1..Q13`.
- Không còn từ khóa kiến trúc cũ (`PluginDataServiceGrpc`, giao thức nhị phân/hàng đợi ngoài, runtime plugin, `/api/v1/plugins`) trong tài liệu Sprint 14, trừ ghi chú lịch sử có chú thích rõ nếu có.
- `check-docs.mjs` cho `docs/sprints/sprint_14_plugin_crm` + `docs/project_management`: EXIT 0; `git diff --check` sạch; secret scan 0.
- **Chưa kiểm/chưa làm:** không build/QA sản phẩm (docs-only); chưa có Owner confirmation delta AC/NFR; chưa Gate DES; chưa tạo item/PR triển khai.
- **Việc còn lại:** Owner xác nhận delta AC/NFR → PM/reviewer Gate DES → mở `07_items` (`FEAT-88`, `TASK-804..813`) → triển khai module #11 + cập nhật code/tests/migration/build → QA `TR-S14-001` canonical.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` / `sdlc-ba` / `sdlc-architect` | Rework 00–04 + tạo 05–06 + `REV-S14-001`; Owner decision A 2026-12-22; docs-only trên nhánh `docs/sprint-14-crm-monolith-rework`, PR #178 | **In Review** — PR #178 chờ review/merge; delta AC/NFR Pending; Gate DES Pending |
