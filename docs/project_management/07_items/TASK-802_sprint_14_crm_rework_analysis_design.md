# [TASK-802] PM/BA/Architect — Sprint 14 CRM rework 00–04, thiết kế 05–06, Owner confirmation delta, PM Gate DES & mở 07_items/TP (docs-only)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | `TASK-802` / Task quy trình Sprint 14 (rework phân tích + design + Owner confirmation + Gate DES + items/TP) / `docs/sprints/sprint_14_plugin_crm/**`, `docs/project_management/**` |
| Severity / trạng thái | **High** (blocker Design Ready/Dev dispatch của Sprint 14) / **Done — hoàn tất docs-only; PR #178 merged `2c987253` (2026-12-22); PM reconciled 2026-12-28** — PM/BA/Architect Self-reviewed; **Owner confirmation delta 2026-12-22 APPROVED**; **PM Gate DES PASS có điều kiện (`REV-S14-002`)**; downstream `FEAT-88`/`TASK-804..819`/`TR-S14-001`/closure theo dõi tại Sprint 14; independent reviewer **Pending**; không ghi Done cho Sprint 14/`FEAT-88` |
| Owner/agent / reviewer | `sdlc-pm` điều phối; `sdlc-ba` viết lại 00–04 + Owner confirmation; `sdlc-architect` tạo/cập nhật 05–06 1.1; Owner xác nhận delta interactive 2026-12-22; PM Gate DES `REV-S14-002`; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / Owner decision A 2026-12-22; Owner interactive answers 2026-12-22; `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `ANL/RAW/BENCH` 1.1; `SOL/ADR/DES/TRACE` 1.1; baseline code `origin/develop` `2df114d8` |
| depends_on / blocks | depends: Owner decision A + Owner confirmation delta 2026-12-22 + review `REV-S14-001` / blocks: Dev dispatch `TASK-804..813` (chờ chỉ thị), QA `TR-S14-001` canonical, Gate DoD/closure Sprint 14 |
| Write scope | Chỉ `docs/sprints/sprint_14_plugin_crm/**` + `docs/project_management/**`; không sửa code/ModuleKey/ModuleRegistry/tests/AGENTS/rules/plugins/DB/UI; không đụng PR #179 |

## 1. Mục tiêu & nguồn

- **Nguồn Owner decision A:** ngày 2026-12-22, sau báo cáo review Sprint 14, Chủ dự án chọn **"A" — CRM trở thành module thứ 11 in-process trong Modular Monolith**, tiếp tục Sprint 14.
- **Nguồn Owner confirmation delta:** cùng ngày 2026-12-22, Chủ dự án trả lời interactive (AskUserQuestion phiên chính) xác nhận toàn bộ delta `CONF-S14-001`:
  1. Gap nghiệp vụ: chọn **TẤT CẢ** — Q1 direct sales path, Q5 Pre-order/Backorder (A mặc định + B tùy chọn tenant), RMA 3 hình thức (`CREDIT_NOTE`/`REFUND`/`EXCHANGE` + `restocking_fee`), CSAT sau Ticket.
  2. Referral Commission: **"Chỉ lưu người giới thiệu"** — chỉ lưu trường người giới thiệu trên Lead/Customer kèm validate/data scope/audit; **không** công thức/phiếu/ledger hoa hồng (tính hoa hồng vẫn out-of-scope phase sau).
  3. Vai trò & tenant config: chọn **cả hai** — thêm 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` vào ma trận vai trò/quyền/data scope + Tenant config US-24.
  4. Delta AC/NFR: **"Xác nhận toàn bộ delta"** — chốt `AC-24..AC-33` + AC sửa (`AC-01/02/07/09/11/14/17/18/19/20/21/22/23`) + `AC-34` Referral.
- **Mục tiêu đợt:** (1) cập nhật 00–04/05–06 theo Owner confirmation delta; (2) PM Gate DES (`REV-S14-002`) đối chiếu thiết kế với CONF 3.0 + rule hiện hành, sửa gap trước PASS; (3) mở `07_items/` (`FEAT-88`, `TASK-804..813`) + `TP-S14-001`; (4) cập nhật reading guide/review/logs/checks và PR #178.
- **Không làm đợt này:** không viết code `plugins/crm`, không sửa `ModuleKey`/`ModuleRegistry`/`tests`/`AGENTS`/rules/DB/UI; không dispatch Dev/QA; không chạy rebuild/QA browser; không tạo TR/evidence; không đụng PR #179.

## 2. Đầu ra & phạm vi tài liệu

- **Reading guide:** [00_READING_GUIDE.md](../../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) `2.1` — trạng thái CONF delta APPROVED / Gate DES PASS có điều kiện / 07_items mở / TP tạo / code chưa triển khai; bản đồ tài liệu, checklist, ID reservation, task table `TASK-804..813`, backlog.
- **BA (00–04):**
  - [RAW-S14-001](../../sprints/sprint_14_plugin_crm/01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) `1.1` — Owner-confirmed 2026-12-22, Referral chỉ lưu người giới thiệu, 9 vai trò, gap table chốt; giữ lịch sử 0.4/1.0.
  - [ANL-S14-001](../../sprints/sprint_14_plugin_crm/02_analysis/01_ANL-S14-001_crm_customer_workflows.md) `1.1` — 10 luồng, `BR-C01..C24`, `EC-01..EC-13`, `US-S14-01..32`, Referral/UI §6.4, SoD làm rõ; giữ lịch sử 0.4/1.0.
  - [BENCH-S14-001](../../sprints/sprint_14_plugin_crm/03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) `1.1` — Owner-confirmed, bổ sung `L13` Referral; giữ lịch sử 0.1/1.0.
  - [CONF-S14-001](../../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) `3.0` — **APPROVED delta — Owner confirmation 2026-12-22**; Q1–Q14, 34 AC (`AC-01..AC-34`), scope in/out (Referral partial in-scope; payout formula/phiếu/ledger out-of-scope), trace phụ lục 34/32/24/13; giữ lịch sử 1.0/2.0.
- **Architect (05–06) — Design Ready / PM Gate DES PASS có điều kiện:**
  - [SOL-S14-001](../../sprints/sprint_14_plugin_crm/05_solutions/01_SOL-S14-001_crm_module_solution.md) `1.1` — §5.6 Referral, rủi ro `R-11`, giai đoạn G0.
  - [ADR-S14-001](../../sprints/sprint_14_plugin_crm/05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) `1.1` — 10 → 11 module; `D-140-15` role seed 3 vai trò mới + mapping 9 vai trò; tests/migration counts.
  - [ADR-S14-002](../../sprints/sprint_14_plugin_crm/05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) `1.1` — contract in-process, Referral validate qua `EmployeeDirectoryPort`, cấm PII outbox, không công thức/ledger hoa hồng.
  - [DES-ARCH-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) `1.1` — `CrmReferrerService`, data scope 9 vai trò, AC-34 mapping.
  - [DES-DB-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) `1.1` — 41 bảng (không bảng hoa hồng), Referral 6 cột/constraint/FK/index, role seed, PII, test Referral.
  - [DES-API-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) `1.1` — `ReferrerType`/DTO/mã lỗi/filter/validate/convert, §1.5 ma trận 9 vai trò × permission × data scope, test matrix roles/referral.
  - [DES-UI-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) `1.1` — Referral form/display/IDs/i18n/fallback, table/filter, mobile, QA check.
  - [TRACE-S14-001](../../sprints/sprint_14_plugin_crm/06_designs/01_TRACE-S14-001_crm_traceability.md) `1.1` — 34 AC/32 US/24 BR/13 EC/10 luồng, 0 mồ côi; test plan.
- **Gate & review:** [REV-S14-001](../../sprints/sprint_14_plugin_crm/09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) `1.1` (review record + Phụ lục 1.1); [REV-S14-002](../../sprints/sprint_14_plugin_crm/09_review/02_REV-S14-002_design_gate.md) `1.0` **PASS có điều kiện — PM Gate DES** (independent reviewer Pending; phát hiện G-01..G-09, sửa G-01..G-08).
- **Item & QA plan:** [FEAT-88](../../sprints/sprint_14_plugin_crm/07_items/FEAT-88_crm_module_11_inprocess.md) Open; `TASK-804..813` 10 task file riêng (To Do/Blocked); [TP-S14-001](../../sprints/sprint_14_plugin_crm/08_testing/01_TP-S14-001_crm_module_test_plan.md) `1.0`; `TR-S14-001` reserved, **chưa tạo**; `BUG-810..820` reserved.
- **Logs:** `docs/project_management/{work_log,changelog,task_board}.md` cập nhật Owner confirmation/Gate DES/items/TP/giới hạn.

## 3. Quyết định thiết kế chính (sau Gate DES)

- **Module #11 in-process:** `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")`, `plugin-crm`, `@RegisterEntity(moduleKey="crm")`, `pu-crm`, 41 bảng `crm_*` (149 entity/151 RLS), 63 permission → 157 module/159 tổng, Flyway `V12.14.0`/`V12.15.0`, bundle `/modules/crm/main.js`, route `/apps/crm`; cập nhật code/tests thực hiện qua `TASK-804..812` (chưa làm đợt này).
- **Tích hợp in-process:** CDI `api/` + outbox `module_outbox_events`; `inventory` 3 API + payload event additive (`TASK-806`); `document-template` CDI/event, notification consumer, workflow 8 definition key, form definition API (`TASK-807`); không REST/gRPC/Kafka nội bộ, không import internal module khác.
- **Referral partial scope:** 6 cột trên `crm_leads`/`crm_accounts` (`referrer_type`, `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`), enum `NONE/EMPLOYEE/CUSTOMER/OTHER`, validate 400/403/422, audit Before/After, fallback snapshot, convert copy/keep, UI hiển thị tên+mã; **không** bảng/endpoint/công thức/phiếu/ledger hoa hồng.
- **Vai trò & Tenant config:** seed 3 vai trò mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + mapping 9 vai trò theo `DES-API` §1.5; Tenant config US-24 đủ tham số (`credit_override_enabled` bổ sung); SoD actor≠maker/owner; Kiểm toán chỉ đọc.
- **UI/UX:** rule §7.2–§13; Referral fields/IDs; table mặc định 100/context menu/scroll; Context Continuity; route alias; stable ID; static cache/served==local; viewport matrix; 0 `.spec.ts`.

## 4. Kiểm chứng & trạng thái

- Kiểm tra bảng markdown toàn Sprint 14: 0 dòng lệch cột (escaping-aware, không đếm `\|`).
- ID liên tục/không trùng: `AC-01..34` (34), `US-S14-01..32` (32), `BR-C01..C24` (24), `EC-01..13` (13), `Q1..14` (14); `FEAT-88` + `TASK-804..813` mỗi ID 1 file; `TP-S14-001` 1 file; chưa có `TR-S14-001`.
- Không còn từ khóa kiến trúc cũ (`PluginDataServiceGrpc`, gRPC/Kafka data plane, plugin container/runtime, `/api/v1/plugins`, `plugin_token`, event cũ) trong tài liệu Sprint 14 (trừ lịch sử có chú thích rõ nếu có).
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management` → EXIT 0; `git diff --check` sạch; secret scan 0; docs-only.
- **Chưa làm:** không code/migration/ModuleKey/Registry/UI/tests; không rebuild/QA browser; chưa có `TR-S14-001`/evidence; independent reviewer **Pending**; chưa merge PR #178.
- **Việc còn lại:** người dùng/PM quyết merge PR #178 (và PR #179) + dispatch Dev theo `TASK-804..813`; sau Dev handoff QA chạy `TP-S14-001` tạo `TR-S14-001` canonical; Gate DoD/closure riêng.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` / `sdlc-ba` / `sdlc-architect` | Rework 00–04 + tạo 05–06 + `REV-S14-001`; Owner decision A 2026-12-22; docs-only trên nhánh `docs/sprint-14-crm-monolith-rework`, PR #178 | In Review — PR #178 chờ review/merge; delta AC/NFR Pending; Gate DES Pending |
| 1.1 | 2026-12-22 | `sdlc-pm` / `sdlc-ba` / `sdlc-architect` | Owner confirmation delta 2026-12-22 (`CONF` 3.0, Referral partial `AC-34`, 3 vai trò + US-24); cập nhật 00–06 + TRACE 1.1; PM Gate DES `REV-S14-002` PASS có điều kiện (sửa G-01..G-08); mở `FEAT-88` + `TASK-804..813` + `TP-S14-001`; cập nhật logs/PR #178 | **In Review** — PR #178 docs-only; Gate DES PASS có điều kiện; 07_items mở; code/QA chưa triển khai; independent reviewer Pending |
| 1.2 | 2026-12-28 | `sdlc-pm` | Reconciliation theo nguồn git: **PR #178 docs-only đã merge `2c987253` (2026-12-22)**; các deliverable docs-only (rework 00–04, 05–06, Owner confirmation, Gate DES, 07_items/TP) đã hoàn tất và được kế thừa bởi các phase triển khai/QA sau (`TASK-804..819`, `TR-S14-001` 1.5/1.6); không đóng Sprint 14/`FEAT-88` (Owner acceptance/independent reviewer/PR chưa hoàn tất) | **Done — docs-only task; PR #178 merged `2c987253`; Sprint 14 closure Pending** |
