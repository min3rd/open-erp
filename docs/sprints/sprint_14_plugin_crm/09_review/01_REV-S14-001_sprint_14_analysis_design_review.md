# Biên Bản Review Phân Tích & Thiết Kế Sprint 14 — `REV-S14-001`

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-001` / Review phân tích & thiết kế (không phải Gate DES/DoD closure) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **Completed — review record 1.1 (addendum Owner confirmation + Gate DES)** / `1.1` / `2026-12-22` |
| Owner / reviewer | `sdlc-pm` (thực hiện review read-only) / Owner decision A + Owner confirmation delta 2026-12-22; PM Gate DES `REV-S14-002`; reviewer độc lập **Pending** |
| Đầu vào | Bộ 00–04 baseline `2026-11-15` (5 file, 805 dòng) · `AGENTS.md` & rules hiện hành trên `origin/develop` `2df114d8` · ADR-S22-001 · `ModuleKey`/`ModuleRegistry`/tests hiện hành |
| Đầu ra / liên kết | [READ-S14-001](../00_READING_GUIDE.md) 2.1 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [SOL-S14-001](../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1 · [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1 · [REV-S14-002](./02_REV-S14-002_design_gate.md) 1.0 |

---

## 1. Mục Tiêu & Phạm Vi Review

Ngày 2026-12-22, theo yêu cầu Chủ dự án *"kiểm tra lại phân tích thiết kế của sprint 14"*, PM thực hiện review read-only đối chiếu bộ tài liệu Sprint 14 với chuẩn hiện hành (Modular Monolith SME/ADR-S22-001, Module Registry 10 module, RLS/Entity Registry, API standards, UI/UX §7.2–§13, QA §2.6, documentation standards) trước khi cho phép chuyển bước.

**Phạm vi kiểm tra:** 5 tài liệu 00–04 hiện có (`D:\Projects\open-erp\docs\sprints\sprint_14_plugin_crm\`), hiện trạng code/module, roadmap Sprint 15–22, test kiến trúc và các rule đã merge. **Không** sửa file/commit/PR trong bước review; kết quả dùng làm căn cứ cho quyết định của Chủ dự án.

---

## 2. Tóm Tắt Phát Hiện & Phân Loại

| Mã | Mức | Phát hiện chính | Bằng chứng tiêu biểu | Hướng xử lý |
| :--- | :---: | :--- | :--- | :--- |
| F-01 | Critical | Toàn bộ 00–04 viết theo kiến trúc plugin độc lập + giao tiếp nhị phân/hàng đợi ngoài, mâu thuẫn Modular Monolith | `00_READING_GUIDE.md` (bản 1.0) §1/§3; `ANL` 1.3, Luồng 3/4/6/9.3; `CONF` AC-02/07/09/11/14/20 | Rewrite theo CDI `api/` + outbox in-process; đã thực hiện ở 00–04 2.0 và `ADR-S14-002` |
| F-02 | Critical | CRM chưa đăng ký module; 10 module/96 permission là baseline hiện hành; chưa có quyết định mở rộng 10 → 11 | `ModuleKey.java:15-26`; `ModuleRegistry.java:15-17`; `plugins/pom.xml:16-28`; `ModuleBoundaryArchitectureTest`; `ModuleFoundationIntegrationTest`; `CONF-S22-001:22,74` | Owner decision A 2026-12-22; `ADR-S14-001` nêu đầy đủ thay đổi implementation; đợt này docs-only, chưa sửa code/tests |
| F-03 | Critical | Không có `05_solutions/`/`06_designs/` (SOL/ADR/DES/TRACE), không thể review thiết kế hoặc chuyển Dev | Danh sách file chỉ có 00–04; `00_READING_GUIDE.md` 1.0 §2 ghi 05 mở/06 khóa | Đã tạo SOL/ADR-S14-001/002, DES-ARCH/DB/API/UI, TRACE ở trạng thái **Design Draft — Pending Gate DES** |
| F-04 | High | Baseline `CONF 1.0 APPROVED 2026-11-15` lỗi thời; câu trả lời Q1–Q13 không ghi phương án/nguồn xác nhận cụ thể | `CONF-S14-001` bản 1.0 §1 (Q1–Q13), metadata dòng 8/13 | `CONF-S14-001` 2.0 ghi phương án chốt cụ thể, nguồn kế thừa 1.0/Owner A; **delta AC/NFR Pending Owner confirmation** |
| F-05 | High | Thiếu tiêu chí UI/UX hiện hành (header 1 `<h1>`, copy nghiệp vụ, alignment 32±1/≥40px, shared component, context continuity, URL/alias, stable ID, static cache, context menu, scroll reachability, viewport matrix) | 00–04 bản 1.0 không có các tiêu chí này | Đã bổ sung vào ANL §6, CONF AC-18..AC-20 và AC-29..AC-33, DES-UI-S14-001 |
| F-06 | High | Không có ma trận truy vết AC↔US↔BR↔flow↔EC; nhiều gap nghiệp vụ chưa có AC (Q1, Q5, CSAT, RMA refund/exchange/restocking fee, hoa hồng tham chiếu, vai trò thiếu, US-24) | 00–04 bản 1.0 §3/§5/§4 | Đã thêm BR-C20..C23, US-S14-28..31, EC-11..12, AC-24..AC-28; hoa hồng tham chiếu đề xuất Out-of-Scope chờ Owner xác nhận; `TRACE-S14-001` |
| F-07 | High | AC API/backend còn thiếu JSON naming, subresource, test PostgreSQL/Redis thật mọi endpoint, enum filter 200/400, module disabled, `@ConfigProperty` | `CONF` 1.0 AC-17/AC-20 | Đã mở rộng AC-17/AC-20/AC-24; chi tiết tại `DES-API-S14-001` §6–§7 |
| F-08 | High | Contract tích hợp không khớp code hiện hành: inventory chưa có API công bố; tên event cũ; event email lệch; thiếu transaction/idempotency/module disabled | `plugins/inventory/api` chỉ enum/support; `InventoryOutboxPublisher.java:27-35`; legacy `doctpl.email.sent`; `ANL` 1.0 Luồng 3/4/6/9.3 | `ADR-S14-002` ghi rõ contract đề xuất (`PROPOSED`) và event thật; đã cập nhật ANL/BR/AC/CONF |
| F-09 | High | Yêu cầu QA/evidence/closure chưa theo rule hiện hành (warm/persistent/old cache, served==local, evidence mới 100%/cross-dir md5 0, regression, `## 0`, không Pass Not Run/Blocked) | `CONF` 1.0 AC-19/AC-20 | Đã bổ sung vào AC-20/AC-33 và `DES-UI-S14-001` §9, `TRACE-S14-001` |
| F-10 | Medium | Trạng thái/version/ngày không đồng nhất giữa 00–04 | `RAW/ANL` 0.4 Draft, `BENCH` 0.1 Draft, `RG`/`CONF` ghi Approved 1.0; ngày thực tế 2026-11-15 | Đã chuẩn hóa version 1.0/2.0 và giữ lịch sử; ghi ngày 2026-11-15 cho baseline |
| F-11 | Medium | Heading đếm sai: RAW "8 trụ cột" nhưng 2.1–2.10; ANL "7 luồng" nhưng 1–9 + 9.3; `Luồng 9.3` orphan; RMA state machine lệch văn bản/sơ đồ | `RAW` §2; `ANL` §2, Luồng 6 | Đã chuyển RAW thành 8 trụ cột + 2 nhóm nền tảng; ANL thành 10 luồng (9.3 → Luồng 10); thống nhất 6 state RMA |
| F-12 | Medium | 7 dòng bảng lệch cột (ANL 4 dòng; CONF 3 dòng do `\|` chưa escape trong inline code) | `ANL` bảng §1.2 (bản 1.0 dòng 29–32); `CONF` bảng §4 (bản 1.0 dòng 105/106/110) | Đã sửa 0 mismatch; kiểm bằng script parse bảng |
| F-13 | Medium | Reading guide xếp `03` trước `02`; thiếu Danh mục ID/backlog; benchmark thiếu nguồn/ngày truy cập | `00_READING_GUIDE` 1.0 §2; `BENCH` 1.0 | Đã sửa thứ tự `00→01→02→03→04→05→06`; bổ sung §5 ID/backlog; BENCH 1.0 có nguồn/ngày truy cập 2026-12-22 |
| F-14 | Medium | Thuật ngữ còn dùng "plugin", `organization`, "Sprint 16 ưu tiên trước", mô tả tích hợp cũ | `00_READING_GUIDE` 1.0 §3; `ANL` 1.1/1.3; `BENCH` L07/L10 | Đã rà soát dùng "module" (legacy path `plugins/crm` có chú thích), `org-structure`, `document-template` hiện hữu; BENCH L07/L10 in-process |
| F-15 | Medium | Tài liệu agent ngoài Sprint 14 còn hướng dẫn kiến trúc cũ | `.claude/agents/sdlc-architect.md:30`, `.claude/agents/sdlc-developer.md:19` | Đề xuất xử lý riêng ở nhánh/PR độc lập (không trộn PR Sprint 14) |

**Ghi chú phạm vi:** F-01..F-03 là blocker; F-04..F-09 là High cần xử lý trước khi Gate DES/Dev; F-10..F-15 là Medium (F-15 ngoài 5 file). Các finding đã được xử lý bằng tài liệu ở đợt rework 2026-12-22 vẫn cần Owner xác nhận phần delta AC/NFR và reviewer kiểm gate DES; **không** tự động trở thành Approved.

---

## 3. Quyết Định Của Chủ Dự Án & Hướng Xử Lý

Ngày **2026-12-22**, sau báo cáo review, Chủ dự án chọn **phương án A — CRM trở thành module thứ 11 in-process trong Modular Monolith**, tiếp tục Sprint 14 (nguyên văn ngữ cảnh: trả lời câu hỏi A/B trong báo cáo review Sprint 14: **"A"**).

Hướng thực hiện đã ghi nhận trong đợt docs-only:

- Không viết code `plugins/crm`, không sửa `ModuleKey`/`ModuleRegistry`/tests/AGENTS/rules/code hiện hành trong đợt này; các thay đổi implementation được đặc tả tại `ADR-S14-001`.
- Rewrite 00–04 theo Modular Monolith (CDI `api/` + outbox `module_outbox_events`, schema `public` + RLS, Entity Registry, module #11), giữ lịch sử version cũ.
- Tạo 05–06 (SOL/ADR/DES/TRACE) ở trạng thái **Design Draft — Pending Gate DES**.
- Ghi rõ **Delta AC/NFR Pending Owner confirmation** trong `CONF-S14-001` 2.0 §5; PM không tự ký thay Owner/khách hàng.
- `07_items`/`08_testing` thực thi vẫn khóa cho đến khi Owner xác nhận delta + Gate DES đạt.

---

## 4. Kiểm Chứng & Kết Luận

**Kiểm chứng đã thực hiện (read-only, trước/sau rework):**

- `git status --short` sạch trước khi tạo nhánh `docs/sprint-14-crm-monolith-rework`; nhánh tách từ `origin/develop` `2df114d8`.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm` EXIT 0 ở baseline (5 file/24 link/5 document ID/0 lỗi); chạy lại sau rework ghi tại `TASK-802`.
- Script parse bảng phát hiện đúng 7 dòng lệch cột baseline; sau rework 0 mismatch.
- `ModuleKey`/`ModuleRegistry`/`plugins/pom.xml`/test kiến trúc/`CONF-S22-001`/`SOL-S22-001` xác nhận 10 module, không có CRM; `plugins/inventory/api` không có interface công bố cho reserve/release; event thật lấy từ `InventoryOutboxPublisher.java:27-35`.
- Không chạy build/QA sản phẩm vì đợt này docs-only; chưa có code/design được duyệt để QA.

**Kết luận review tại thời điểm 2026-12-22:** Bộ 00–04 baseline 2026-11-15 **không đủ điều kiện** để coi là baseline kiến trúc/AC hiện hành hoặc chuyển sang thiết kế/Dev. Sau Owner decision A và đợt rework 2026-12-22, Sprint 14 đã có phân tích viết lại + thiết kế draft để review; **trạng thái hiện hành vẫn là Design Draft — Pending Gate DES, delta AC/NFR Pending Owner confirmation**, chưa phải `DES Approved` hay `Closed`.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| `1.0` | `2026-12-22` | `sdlc-pm` (read-only review; Self-reviewed) | Review 5 file 00–04 baseline 2026-11-15, phát hiện F-01..F-15; ghi nhận Owner decision A 2026-12-22; liên kết remediation 00–06 | Completed — review record (Gate DES/DoD vẫn Pending) |
| `1.1` | `2026-12-22` | `sdlc-pm` | Phụ lục 1.1: ghi nhận Owner confirmation delta 2026-12-22 (`CONF` 3.0: Referral chỉ lưu người giới thiệu, 3 vai trò + US-24), PM Gate DES `REV-S14-002` PASS có điều kiện, mở `FEAT-88`/`TASK-804..813` + `TP-S14-001`; giữ nguyên nội dung review 1.0 làm lịch sử; independent reviewer Pending | Completed — review record 1.1 (addendum; không phải Gate DoD/closure) |

---

## 6. Phụ Lục 1.1 — Cập Nhật Sau Owner Confirmation & PM Gate DES (2026-12-22)

> Phụ lục này bổ sung cho biên bản review 1.0 ở trên; **không** viết lại lịch sử 1.0. Trạng thái/ngày trong các mục 1–5 phản ánh thời điểm review ban đầu; trạng thái hiện hành theo phụ lục này.

- **Owner confirmation 2026-12-22:** Chủ dự án trả lời interactive (AskUserQuestion phiên chính) xác nhận toàn bộ delta `CONF-S14-001` 3.0: (1) chọn TẤT CẢ gap Q1/Q5 (A+B)/RMA/CSAT; (2) Referral **"Chỉ lưu người giới thiệu"** (không công thức/phiếu/ledger hoa hồng — tính hoa hồng vẫn Out-of-Scope); (3) chọn CẢ HAI 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` + Tenant config US-24; (4) xác nhận toàn bộ delta AC/NFR (`AC-24..AC-33`, AC sửa, bổ sung `AC-34`). Nguồn ghi tại `CONF-S14-001` 3.0 §6; **không** phải chữ ký reviewer độc lập/khách hàng.
- **Trạng thái finding F-01..F-15:** các remediation tài liệu đã hoàn tất cho F-01..F-14 (F-15 `.claude/agents` xử lý riêng ở nhánh/PR #179, không trộn nhánh này). Recheck thiết kế bổ sung các gap G-01..G-09 và sửa G-01..G-08 tại [REV-S14-002](./02_REV-S14-002_design_gate.md) §3.
- **PM Gate DES `REV-S14-002` 1.0:** **PASS CÓ ĐIỀU KIỆN (2026-12-22)**; đủ điều kiện mở `07_items/` (`FEAT-88`, `TASK-804..813`) và `08_testing/01_TP-S14-001_crm_module_test_plan.md`; **independent design reviewer và QA vẫn Pending**; code/DB/UI chưa triển khai; test/QA Not Run.
- **Kết luận hiện hành:** Sprint 14 đã có phân tích + thiết kế 1.1 được Owner xác nhận delta và PM Gate DES PASS có điều kiện; **chưa** phải sản phẩm Done/QA Pass/Closed; không dispatch Dev/QA trong đợt docs-only này.
