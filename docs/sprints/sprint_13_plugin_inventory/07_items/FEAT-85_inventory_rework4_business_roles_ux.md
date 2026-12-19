# [FEAT-85] Sprint 13 Rework 4 — Làm lại toàn bộ nghiệp vụ kho theo 4 vai nhân sự thực tế & giao diện hoàn thiện, thân thiện

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-85 / Sprint 13 — Rework 4 (2026-12-18) / **High** / **Done — Verified — phạm vi P0 Rework 4 (Owner-directed; khách hàng/reviewer độc lập Pending)** — QA `TR-S13-001` **7.0 Pass**: 20/20 AC P0 Pass, 15/15 bug (`BUG-731..745`) Verified — Done, 0 Critical/High mở, backend 39/0/0/0 PG/Redis thật; P1 4 AC (`15,21,22,23`) Not Run khung theo `CONF-S13-004` §4.3; `TASK-761..771` Done — Verified; gate `REV-S13-005` 1.0 **PASS phạm vi P0 Rework 4 (Owner-directed)**; không tự thay nghiệm thu khách hàng; lịch sử vòng 5.0/6.0 Fail giữ tại TR/bug; không commit/push |
| Owner / reviewer / cập nhật | `sdlc-pm` (điều phối tổng) / Chủ dự án + QA + PM gate / 2026-12-18 |
| Input / dependency | Yêu cầu trực tiếp Chủ dự án trong phiên chính 2026-12-18 (nguyên văn tại [READ-S13-001](../00_READING_GUIDE.md) §10.1); BA đã bàn giao `RAW-S13-002`, `BENCH-S13-002`, `ANL-S13-002..006`, `CONF-S13-004` 0.1 (gate Accepted Owner-directed); Architect đã bàn giao `SOL-S13-002` 0.2, `ADR-S13-005..007` 0.2, `DES-ARCH-S13-002` 0.2, `DES-API-S13-003` 0.3, `DES-DB-S13-003` 0.2, `DES-UI-S13-002` 0.2, `TRACE-S13-001` 0.2 (gate DES Accepted); Dev đã bàn giao `TASK-768/769` + `00_HANDOFF-S13-REWORK4-BE.md`/`-WEB.md` 0.1; QA đã chạy Lượt 4 `TR-S13-001` 5.0 Fail; fix round 1 theo [00_HANDOFF-S13-REWORK4-FIX1.md](./00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 |
| Baseline | `develop` HEAD `4b4bdda6` (clean); kiến trúc **Modular Monolith SME** theo ADR-S22-001 1.0 (áp dụng 2026-12-17); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` có 10/10 `tenant_modules` ACTIVE gồm `inventory` |

## 1. Nhu cầu và phạm vi

Chủ dự án yêu cầu: **“sửa lại toàn bộ sprint 13 theo nghiệp vụ thực tế và giao diện phải hoàn thiện và thân thiện với người dùng hơn”**, đồng thời `sdlc-ba` phải **tham khảo các phần mềm khác** và đưa ra **các luồng làm việc của từng nhân sự**: Quản trị hệ thống, Quản trị kho, Quản lý vận hành kho, Nhân sự vận hành kho.

- **Trong phạm vi**: đặc tả lại toàn bộ nghiệp vụ kho theo 4 nhóm vai nhân sự và hành trình liên vai end-to-end; đối chuẩn sản phẩm WMS/ERP/quản lý kho khác; yêu cầu UX/UI hoàn thiện, thân thiện, khả thi trên nền Modular Monolith SME; làm lại thiết kế, code, dữ liệu bổ sung (nếu có) và QA/TR canonical trong một đợt Rework 4.
- **Ngoài phạm vi**: không mở khóa `FEAT-76` (kho lạnh/shelf-life) và các item `Blocked` khác khi chưa có yêu cầu/xác nhận riêng; không đổi kiến trúc Modular Monolith; không tái sử dụng/tự đặt lại ID; không tự ký nghiệm thu khách hàng.
- **Desktop/Mobile**: Desktop là luồng chính (high-density, `>=1280px`); Mobile Ionic `390×844` tối giản nhưng đủ luồng vận hành kho tại hiện trường. Mọi yêu cầu phải tuân thủ [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [api_standards.md](../../../../.agents/rules/api_standards.md), 100% i18n, Zero-Emoji, stable ID, 4 khuôn mẫu API, tenant isolation/RLS, không `.spec.ts`, không H2.
- **Gate**: `CONF-S13-004` (Owner-directed, khách hàng/reviewer độc lập **Pending**) → `SOL/ADR` → `DES` mới → item/code → `TR-S13-001` canonical bản mới (dự kiến 5.0) → `REV-S13-005`.

## 2. AC và truy vết

`CONF-S13-004` 0.1 (Accepted Owner-directed `TASK-765`) chốt **24 AC**: 20 P0 (`AC-S13-004-01..14, 16..20, 24`) + 4 P1 (`15, 21, 22, 23`); truy vết 24/24 tại `TRACE-S13-001` 0.2 §7. QA Lượt 4 `TR-S13-001` **5.0 Fail**: P0 **10 Pass / 10 Fail**, P1 **4 Not Run** (khung); 13 defect `BUG-731..743` (7 High / 5 Medium / 1 Low — Open). Không AC nào được QA Pass khống; trạng thái thực tế tại `TR-S13-001` 5.0 §12.3.

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| 24 AC Rework 4: 20 P0 + 4 P1 (`CONF-S13-004` 0.1 §4/§6.1) | Theo `CONF-S13-004` 0.1 (giữ nguyên scope/AC; không đổi) | [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **5.0 §12** (P0 10 Pass/10 Fail; P1 4 Not Run; chờ retest 6.0 sau FIX1) |
| Kế thừa lịch sử: `CONF-S13-001` 1.0 (`AC-01..AC-23`), `CONF-S13-002` 2.0 (`AC-24..AC-33`) | Giữ nguyên lịch sử; phần nào bị thay thế phải được BA nêu rõ trong `CONF-S13-004` | [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 (lịch sử) |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-761](./TASK-761_ba_raw_s13_002_requirements_gap.md) | `sdlc-ba` | HANDOFF-S13-REWORK4 | `01_raw_notes/02_RAW-S13-002_*.md` | Done — Verified (PM gate) |
| [TASK-762](./TASK-762_ba_bench_s13_002_software_benchmark.md) | `sdlc-ba` | TASK-761 | `03_benchmarks/02_BENCH-S13-002_*.md` | Done — Verified (PM gate) |
| [TASK-763](./TASK-763_ba_anl_s13_002_005_four_persona_workflows.md) | `sdlc-ba` | TASK-761, TASK-762 | `02_analysis/02..05_ANL-S13-002..005_*.md` | Done — Verified (PM gate) |
| [TASK-764](./TASK-764_ba_anl_s13_006_conf_s13_004_ux_gap_and_scope.md) | `sdlc-ba` | TASK-761, TASK-762, TASK-763 | `02_analysis/06_ANL-S13-006_*.md`, `04_confirmation/04_CONF-S13-004_*.md` | Done — Verified (PM gate) |
| [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) | `sdlc-pm` | TASK-764 | `00_READING_GUIDE.md`, item/handoff PM | Done — Verified (PM gate CONF, Owner-directed) |
| [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) | `sdlc-architect` | TASK-765 | `05_solutions/`, `06_designs/` mới + `01_TRACE-S13-001` | Done — Verified (PM gate DES) |
| [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) | `sdlc-pm` | TASK-766 | index/item/handoff PM | Done — Verified (PM gate DES) |
| [TASK-768](./TASK-768_dev_backend_rework4.md) | `sdlc-developer` | TASK-767 | backend `plugins/inventory` (Java/resources/tests) | **Done — Verified** (QA TR 7.0 + PM gate `REV-S13-005`; FIX1 BE: `BUG-733`, `734` BE, `736`; 39/0/0/0 PG/Redis thật) |
| [TASK-769](./TASK-769_dev_web_ui_rework4.md) | `sdlc-developer` | TASK-767, TASK-768 | `plugins/inventory/web/**` | **Done — Verified** (QA TR 7.0 + PM gate `REV-S13-005`; FIX1 11 bug web + FIX2 `BUG-744`/`BUG-745`; browser Dev 132/132) |
| [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) | `sdlc-qa` | TASK-768, TASK-769 | `08_testing/**` + bug files `BUG-731..760` | **Done — Verified** (TR-S13-001 7.0 Pass; 20/20 AC P0; 15/15 bug Verified — Done; QA không tự ký thay PM/khách hàng) |
| [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) | `sdlc-pm` | TASK-770 | guide `UG-S13-INV-001` 2.0, `TEMPLATE.md` 1.3, `09_review/05_REV-S13-005_*.md` 1.0 | **Done — Verified (Self-reviewed)** (Owner-directed; khách hàng/reviewer Pending) |

Không khai báo TASK quản lý độc lập chỉ trong checklist. FEAT-85 chỉ Done khi toàn bộ task con cam kết hoàn tất, AC đã QA Pass trên bằng chứng thật và PM DoD `REV-S13-005` đạt; FEAT không tự Done.

## 4. Bàn giao

- **Bàn giao hiện tại**: fix round 1 [00_HANDOFF-S13-REWORK4-FIX1.md](./00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 (PM → `sdlc-developer` BE `TASK-768` → Web `TASK-769`; QA retest `TASK-770` sau hai handoff).
- **Baseline**: `develop` HEAD `4b4bdda6` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (đã `docker start` lại sau khi Exited, không reset volume/DB); tenant `qa-s22-demo` 10/10 module ACTIVE gồm `inventory`; Flyway `V12.12.0`; đọc trước [READ-S13-001](../00_READING_GUIDE.md) §10 (nhất là §10.7–§10.10).
- **Kiểm chứng đã/chưa chạy**: QA Lượt 4 đã chạy thật: backend 35/0/0/0 (PG/Redis thật), setup 77/77 + matrix 265/265, static 13/13, 24 flow/177 bước (165 Pass/11 Fail/1 Not Run), 220 ảnh, `TR-S13-001` 5.0 Fail; chưa có fix/retest nào sau 5.0.
- **Rủi ro/blocker**: 13 defect `BUG-731..743` mở (7 High); P1 4 AC Not Run khung; dependency Core/shared ngoài scope giữ nguyên (`TASK-671/672/674/675/684/686/687`, `BUG-384/385/688`, `BUG-377`, `TASK-666`, `TASK-683/685`, `REFACTOR-13`, `FEAT-76`…); policy Redis chưa nằm backup DB (P1); container từng Exited trước khi PM `docker start` — không reset dữ liệu.
- **Bước tiếp**: `sdlc-developer` thi hành FIX1 `TASK-768` (BE) → `TASK-769` (Web); PM tự kiểm chứng rồi giao `sdlc-qa` retest `TASK-770` → `TR-S13-001` 6.0; còn Critical/High → lặp fix → retest; QA Pass thật → PM `TASK-771` (guide 2.0, `REV-S13-005`, đóng `FEAT-85`/task đúng thật). Reviewer/khách hàng độc lập **Pending**.

## 11. Đóng FEAT-85 (2026-12-19 — Owner-directed; khách hàng/reviewer Pending)

- **Kết quả:** QA `TR-S13-001` 7.0 Pass; 20/20 AC P0 Pass; 15/15 bug `BUG-731..745` Verified — Done; 0 Critical/High mở trong phạm vi Rework 4; backend 39/0/0/0 trên PostgreSQL/Redis thật; static 18/18; ảnh mới `retest2/` 243 PNG nhúng đủ TR 7.0; `check-docs` 0 lỗi.
- **Tài liệu bàn giao:** `UG-S13-INV-001` **2.0**, `TEMPLATE.md` **1.3**, developer guide **0.3**, deployment guide **0.4**, [REV-S13-005](../09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0, [READ-S13-001](../00_READING_GUIDE.md) 2.4.
- **Task con:** `TASK-761..771` **Done — Verified** (761–767 BA/PM gates; 768 backend; 769 web; 770 QA; 771 PM guide/review) — xem bảng task trong file này và từng file riêng.
- **P1/backlog:** `AC-S13-004-15,21,22,23` Not Run khung; các ghi chú UX/API vòng sau (Aging thêm trường kho, period_month date-only, unlock_approver_name P1, nút Xuất CSV) ghi tại `REV-S13-005` §5.
- **Nguồn quyết định:** yêu cầu trực tiếp Chủ dự án 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** — PM không tự ký; không commit/push.
