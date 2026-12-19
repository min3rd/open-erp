# [TASK-766] Architect — Thiết kế lại UI/UX + API/DB/kiến trúc cho Rework 4

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-766 / Task / Sprint 13 — Rework 4 (2026-12-18) — thực thi Architect (Done — Verified, PM gate DES) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate DES, 2026-12-18)** — Architect bàn giao 0.3 `In Review`; PM kiểm gate DES tại [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) và xác nhận **Design Accepted (Owner-directed) — Ready for Dev**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký) |
| Owner/agent / reviewer | `sdlc-architect` / `sdlc-pm` (gate DES, TASK-767 — đã đạt) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.8** §10.8 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (**Accepted — Owner-directed**) · [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 (**Issued — Ready for `sdlc-architect`**) · đầu ra lượt 3 (đã kiểm): `SOL-S13-002` 0.2 · `ADR-S13-005..007` 0.2 · `DES-ARCH-S13-002` 0.2 · `DES-API-S13-003` 0.3 · `DES-DB-S13-003` 0.2 · `DES-UI-S13-002` 0.2 · `TRACE-S13-001` 0.2 · handoff Dev [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 |
| depends_on / blocks / parent | TASK-765 / TASK-767 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Mục tiêu và scope

Thiết kế giải pháp chi tiết cho Rework 4 **trên kiến trúc Modular Monolith SME** (ADR-S22-001 1.0; không đưa lại plugin runtime/gRPC/Kafka; giữ tenant `tenant_id` + RLS fail-closed, RBAC, Entity Registry, 4 khuôn mẫu API, `ResponseKey`, DTO định kiểu, shared UI `@shared/*`, 100% i18n, stable ID, table standards). Output dự kiến (file mới, không ghi đè bản cũ):

- `05_solutions/` — `SOL-S13-002` + `ADR-S13-005+` (nếu có quyết định mới, kể cả nếu cần bổ sung shared/Core contract).
- `06_designs/ui/` — `DES-UI-S13-002`: điều hướng theo vai/landing task-first, 4 vai, luồng Desktop/Mobile, drawer/route-driven state, form/feedback, bảng dữ liệu, i18n, stable ID, design token/shared component.
- `06_designs/api/` — `DES-API-S13-003` (delta endpoint/DTO/error/code nếu cần).
- `06_designs/db/` — `DES-DB-S13-003` (delta schema/migration/backup/rollback nếu cần; Flyway một nguồn).
- `06_designs/architecture/` — `DES-ARCH-S13-002` (nếu cần boundary/module contract).
- `06_designs/01_TRACE-S13-001_ac_traceability.md` — cập nhật additive truy vết AC mới ↔ design/item/test.

Mọi thiết kế phải bám `ANL-S13-002..006` và `CONF-S13-004`, ưu tiên P0/P1/P2, chỉ rõ phần nào cần shared/Core và tách item riêng (không gộp vào write scope inventory nếu chạm Core).

## 2. Các thao tác

- [x] Đọc đủ input (rules, monolith ADR/blueprint, BA Rework 4, code hiện tại), ghi rõ quyết định/trade-off/xung đột nguồn.
- [x] Tạo các tài liệu mới theo ID/version/metadata chuẩn; giữ lịch sử bản cũ; trace AC rõ.
- [x] Xác định migration/backup/rollback, permission mới, shared/Core dependency; nêu phần `Pending` cần người dùng xác nhận.
- [x] Không sửa code/TR/guide; không tự ký approval; không đóng/đổi trạng thái item khác ngoài phạm vi gate.

## 3. Tiêu chí và kiểm chứng

- [x] Mỗi AC trong `CONF-S13-004` có thiết kế/route/contract/stable ID/test approach hoặc lý do rõ.
- [x] Đủ DB/API/UI để Developer code; không mở lại dịch vụ nặng/microservice; không vi phạm điều cấm AGENTS.md.
- [x] `check-docs.mjs` sạch; metadata/version/link đúng; tiếng Việt có dấu, không emoji.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Thiết kế Rework 4 (SOL/ADR/ARCH/API/DB/UI/TRACE) | **PASS thiết kế (Self-reviewed)** — 24/24 AC có truy vết (20 P0 đủ DB/API/UI; 4 P1 khung/dependency/fallback, không Pass P0); không đổi kiến trúc, không migration, không dịch vụ nặng, không sửa shared/Core/code | [SOL-S13-002](../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2; [ADR-S13-005..007](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2; [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2; [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3; [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2; [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2; [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 §7 |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **PASS — 0 lỗi** — `{"markdownFiles":142,"checkedLinks":1372,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` | Chạy thật 2026-12-18 sau khi hoàn tất chỉnh sửa; xem `TRACE-S13-001` 0.2 §10.1 và `TASK-766` §5.4 |
| PM gate DES (`TASK-767`) | **PASS — Design Accepted (Owner-directed) — Ready for Dev**; PM đối soát trực tiếp 7 tài liệu thiết kế + 24/24 AC `TRACE-S13-001` 0.2 §7; phê chuẩn 12 quyết định tại handoff Dev §2; khách hàng/reviewer độc lập **Pending** | [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) 0.4; [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1; [READ-S13-001](../00_READING_GUIDE.md) 1.8 §10.8 |
| `check-docs.mjs` lại sau gate (PM) | **PASS — 0 lỗi** — `{"markdownFiles":143,"checkedLinks":1455,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` | Chạy thật 2026-12-18 sau cập nhật index 1.8/handoff Dev; kết quả ghi `TASK-767` §4 và `READ-S13-001` 1.8 §10.8 |
| Rà bảng markdown 9 file thiết kế Rework 4 + TRACE | 0 bảng lệch cột | Kiểm tra cục bộ 2026-12-18 (không commit); đã escape pipe trong ô bảng `SOL`/`DB` |
| Phạm vi file thay đổi (`git status --short`) | Không có file `src/**`/config/migration/DB bị sửa; 11 file Architect cập nhật lượt 3 đều trong write scope; cây làm việc còn tài liệu Rework 4 tạo từ lượt BA/PM (RAW/ANL/BENCH/CONF/handoff/`TASK-761..765`/`TASK-768..771`) và thay đổi có sẵn `docs/project_management/**` + `00_READING_GUIDE.md` (không do Architect lượt 3 sửa); không commit/push | Chạy `git status --short` 2026-12-18 (chỉ báo cáo) |

## 4. Bàn giao và lịch sử

Bàn giao `sdlc-architect` → PM gate DES (TASK-767). Ghi rõ tài liệu nào mới, version, quyết định/câu hỏi mở; không tự đánh Design Ready thay PM.

**Handoff hiện hành (2026-12-18, sau gate `CONF-S13-004`):** [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 — **Issued — Ready for `sdlc-architect`**; người nhận ghi `Accepted/Returned` vào handoff §7. Write scope chỉ các file `05_solutions/02_SOL-S13-002_*.md` (+ `ADR-S13-005..007` nếu cần), `06_designs/{ui/02_DES-UI-S13-002,api/03_DES-API-S13-003,db/03_DES-DB-S13-003,architecture/02_DES-ARCH-S13-002}_*.md`, cập nhật additive `06_designs/01_TRACE-S13-001_ac_traceability.md`, và 2 item `TASK-766`/`TASK-767` (không Done).

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM lập kế hoạch item (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | Gate `CONF-S13-004` Accepted (Owner-directed); PM cấp handoff `00_HANDOFF-S13-REWORK4-ARCH.md` 0.1 (Issued); item chuyển `To Do — Ready`, giữ chưa bắt đầu | `TASK-765`; `CONF-S13-004` 0.1; `READ-S13-001` 1.7 §10.7 |
| 0.3 | 2026-12-18 | `sdlc-architect` lượt 3: hoàn tất thiết kế Rework 4 (SOL/ADR/ARCH/API/DB/UI) + đối soát 24 AC, cập nhật additive `TRACE-S13-001` 0.2; `check-docs.mjs` PASS thật; chuyển item **In Review** chờ PM gate DES `TASK-767` (**không Done**, không tự ký approval) | `HANDOFF-S13-REWORK4-ARCH` 0.1; `CONF-S13-004` 0.1; kết quả lượt 3 §5 |
| 0.4 | 2026-12-18 | `sdlc-pm` gate DES `TASK-767`: đạt **Design Accepted (Owner-directed) — Ready for Dev**; item chuyển **Done — Verified (PM gate DES)**; tạo handoff Dev 0.1 (`TASK-768` backend trước, `TASK-769` web sau); giữ lịch sử 0.1–0.3; nghiệm thu khách hàng/reviewer độc lập Pending | `TASK-767` 0.4; `READ-S13-001` 1.8 §10.8; `00_HANDOFF-S13-REWORK4-DEV.md` 0.1 |

## 5. Kết quả thực thi lượt 3 — bàn giao PM gate DES (TASK-767)

### 5.1. File đã tạo/cập nhật (chỉ trong write scope; ngày 2026-12-18)

| File (đường dẫn trong sprint) | Loại | Phiên bản | Kích thước | Thay đổi chính |
| :--- | :--- | :--- | :--- | :--- |
| `05_solutions/06_SOL-S13-002_inventory_rework4_solution.md` | Cập nhật | 0.2 | 59.992 B / 254 dòng | Đồng bộ phiên bản DES/ADR/TRACE, bổ sung dependency `BUG-377` + fallback, rà pipe bảng |
| `05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md` | Cập nhật | 0.2 | 17.027 B / 137 dòng | Làm rõ AC-03: Core role hiển thị 16 mã khai báo, plugin/seed/UI dùng 15 mã hiệu lực; đồng bộ input version |
| `05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md` | Cập nhật | 0.2 | 26.780 B / 151 dòng | Audit `STOCKTAKE_SESSION/UPDATE` tại start; D8 ghi chú picking suggestion (`suggested_qty` = available + lý do strategy); đồng bộ input version |
| `05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md` | Cập nhật | 0.2 | 20.373 B / 128 dòng | D3 bổ sung bin frozen bị chặn ở tạo/start kiểm kê; đồng bộ input version |
| `06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md` | Cập nhật | 0.2 | 39.120 B / 240 dòng | Dependency `BUG-377` + fallback; test frozen-bin kiểm kê; đồng bộ phiên bản/metadata |
| `06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md` | Cập nhật | 0.3 | 83.756 B / 491 dòng | AC-05 bin frozen kiểm kê (`POST /stocktakes` + `start()` + `INV_BIN_FROZEN`); AC-10 picking suggestion; audit start; ResponseKey A1/A5 existing/new; đồng bộ test class; lịch sử 0.3 |
| `06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md` | Cập nhật | 0.2 | 21.726 B / 134 dòng | Chỉ đồng bộ metadata input version + ghi chú vẫn **không migration**; escape pipe bảng |
| `06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md` | Cập nhật | 0.2 | 344.988 B / 1.476 dòng | Sửa ID drift (QC, period, transfer, partial, home audit, reverse, resolve, open-reversal); AC-03/05/10/20; dependency §10.6; bỏ ký tự `✓` dùng text done/todo; đồng bộ version/trạng thái |
| `06_designs/01_TRACE-S13-001_ac_traceability.md` | Cập nhật additive | 0.2 | 79.627 B / 228 dòng | Giữ nguyên §1–§5 lịch sử; bổ sung §6–§10: 24/24 AC Rework 4, P1 framework, đối soát sửa lệch, kết quả `check-docs` thật, giới hạn, lịch sử |
| `07_items/TASK-766_architect_rework4_ui_ux_and_api_db_design.md` | Cập nhật (file này) | 0.3 | 15.700 B / 101 dòng | Trạng thái `In Review` (**không Done**); kết quả bàn giao/kiểm chứng |
| `07_items/TASK-767_pm_des_gate_and_dev_handoff.md` | Cập nhật | 0.3 | 4.232 B / 41 dòng | Giữ `To Do`; ghi nhận `TASK-766` đã bàn giao `In Review`, chờ PM gate |

### 5.2. Quyết định chính (không đổi kiến trúc) & điểm PM cần quyết

- **Kiến trúc:** giữ Modular Monolith SME (ADR-S22-001 1.0): 1 backend Quarkus in-process (Core + 10 module; `inventory` trong `plugins/inventory` legacy), 1 web dist `/modules/inventory/main.js`, 1 schema `public` + `tenant_id` + RLS fail-closed, 1 Redis, 4 container mặc định; không dịch vụ nặng, không REST/gRPC/Kafka nội bộ; giao tiếp chỉ `api/` CDI/outbox in-process.
- **Permission/landing:** ma trận **15 quyền hiệu lực**; `inventory:stock:write` (F-01) giữ khai báo legacy nhưng **không enforce**; F-02 giữ quyền `manage` cho `GET /config`, `/period-locks`, `/reservations`; landing/overview dựng theo permission (không hardcode tên role); Core role hiển thị 16 mã khai báo, plugin/seed/UI chỉ 15 mã hiệu lực.
- **API delta additive:** N1–N8 (overview/branches/scan, transfer read contract N4–N6, racks N7, default bin N8) + §14 A1–A8; error/success code `UPPER_SNAKE_CASE` + `ResponseKey` 1-1; `suggested_qty` = available gợi ý + lý do strategy; bin frozen bị chặn cả khi tạo kiểm kê CYCLE (`POST /stocktakes` `bin_ids` → 409 `INV_BIN_FROZEN`) và `start()` bỏ balance bin frozen; audit start `STOCKTAKE_SESSION/UPDATE`; ResponseKey mới `PARENT_VOUCHER_ID`, `REVERSAL_VOUCHER_ID`, `BACKORDER_VOUCHER_ID`, `CURRENT_WAREHOUSE_CODE` (các key cũ đã có: `REVERSAL_OF_ID`, `TRACKING_MODE`, `SKU_CODE`, `SKU_NAME`, `UOM_CODE`).
- **DB:** **không migration mới** (Flyway hiện `V12.12.0`; không sửa V1–V12, không DDL runtime); dùng bảng/cột hiện có tại `DES-DB-S13-003` 0.2 §3.1; policy Redis giữ nguyên + rủi ro backup `pg_dump` ghi rõ (DB §5).
- **UI:** `/apps/inventory/home` mặc định; route/query/drawer-driven state; ID canonical giữ + ID mới đúng khuôn; `@shared/*`, i18n 4 file, Zero-Emoji, Dual-Mode Desktop/Mobile; dependency Core/shared (`BUG-377`, `TASK-671`, `BUG-384/385`, `TASK-684/683/685`, `BUG-688`, `REFACTOR-13`) kèm fallback ở UI §10.6/ARCH §7.
- **P1:** AC-15/21/22/23 chỉ khung + dependency + fallback, **không Pass P0**; không mở `FEAT-76`/item Blocked.
- **PM cần quyết tại `TASK-767`:** (1) chấp nhận additive `DES-API-S13-003` 0.2/0.3 trong gate hay tách review; (2) các `Q-R4-01/25/26/28/29/32/33` (seed 4 vai, quyền tạo phiếu V4, scope/threshold kiểm kê, audit/config, fallback shared/tenant QA `qa-s22-demo`); (3) xác nhận dependency/fallback ngoài scope; (4) điều kiện giao Dev `TASK-768/769` và QA `TASK-770`; (5) xác nhận bàn giao handoff (file `00_HANDOFF-S13-REWORK4-ARCH.md` §7 ngoài write scope lượt 3 nên Architect không ghi `Accepted`, PM/Architect xử lý khi gate).

### 5.3. Phủ sóng AC

- **24/24 AC** `AC-S13-004-01..24` có dòng truy vết: **20 P0** (`01–14, 16–20, 24`) đủ DB/API/UI/ARCH + stable ID + kịch bản QA Dual-Mode; **4 P1** (`15, 21, 22, 23`) khung/dependency/fallback, không Pass P0; **0 AC mồ côi**.
- Ma trận chi tiết: [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 §7 (24 dòng, nguồn BA `CJ/FL/GAP/UXP/BL`) + §8 (P1) + §9 (sửa lệch); giữ nguyên lịch sử 23 AC cũ §1–§5.
- `CONF-S13-004` 0.1 là **Owner-directed**; khách hàng/reviewer độc lập **Pending**; mọi dòng QA vẫn `Not Run — thiết kế 0.2`, Evidence `Chưa có` (QA cập nhật một `TR-S13-001` canonical bản mới sau Dev).

### 5.4. Kiểm chứng thật & giới hạn (`Chưa kiểm chứng`)

- `check-docs.mjs` chạy thật 2026-12-18: **PASS** — `{"markdownFiles":142,"checkedLinks":1372,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` (0 lỗi).
- Rà bảng markdown 9 file thiết kế + TRACE: 0 bảng lệch cột (kiểm tra cục bộ, không commit); đã escape pipe trong ô bảng `SOL`/`DB`.
- `git status --short` (báo cáo, không commit): cây làm việc gồm tài liệu Rework 4 tạo từ lượt BA/PM (RAW/ANL/BENCH/CONF, 7 file `SOL/ADR/ARCH/API/DB/UI`, handoff, `TASK-761..765`, `TASK-768..771`) + sửa `06_designs/01_TRACE-S13-001_ac_traceability.md` + thay đổi có sẵn của BA/PM ở `docs/project_management/**` và `00_READING_GUIDE.md` (không do Architect lượt 3 sửa); **0 file `src/**`, config, migration, DB**; không commit/push; không restart/reset DB/container.
- **Chưa kiểm chứng runtime/test:** mọi endpoint/DTO/field additive A1–A8, ResponseKey mới, N1–N8, audit start, export CSV/413 chỉ là thiết kế tới khi Dev `TASK-768` làm; QA chưa chạy; `BUG-377`/C1 touch Core, `BUG-688` router host, `TASK-684` shared a11y, `TASK-671`/`BUG-384/385` pagination, `TASK-685` user-directory, `TASK-683` catalog là dependency ngoài scope kèm fallback; policy Redis chưa kiểm chứng backup/restore; P1/P2 chưa triển khai.
- **Không tự ký:** không tuyên bố `DES Approved`/QA Pass/Done; gate `TASK-767` và xác nhận khách hàng/reviewer Pending.

### 5.5. Bàn giao & bước tiếp

- `TASK-766` chuyển **In Review** (không Done) → PM kiểm gate DES tại [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) (giữ `To Do`).
- Sau khi gate đạt, PM tạo/giao Dev `TASK-768` (backend) / `TASK-769` (web/UI) → QA `TASK-770` (một `TR-S13-001` canonical bản mới) → PM `TASK-771` (`UG-S13-INV-001` 2.0, `REV-S13-005`). Architect không gọi trực tiếp Developer/QA, không sửa code/item khác.

### 5.6. Kết quả PM gate DES (`TASK-767`) — 2026-12-18

- **Kết luận gate:** **Design Accepted (Owner-directed) — Ready for Dev**; nguồn Chủ dự án trực tiếp 2026-12-18; nghiệm thu khách hàng/reviewer độc lập **Pending**; PM không tự ký thay. `TASK-766` → **Done — Verified (PM gate DES)**.
- **Đối soát đã thực hiện (PM đọc thật):** 7 tài liệu thiết kế 0.2/0.3 khớp đầu ra yêu cầu; `TRACE-S13-001` 0.2 §7 có đúng 24 dòng = 24 AC `AC-S13-004-01..24` (20 P0 đủ DB/API/UI/ARCH/stable ID/QA; 4 P1 chỉ khung/dependency/fallback, không Pass P0; 0 AC mồ côi); `CONF-S13-004` 0.1 Owner-directed; không đổi kiến trúc Modular Monolith SME, không dịch vụ nặng, không sửa Core/shared, không migration (`V12.12.0` giữ nguyên), `DES-DB-S13-003` 0.2 chỉ dùng 25 bảng/cột hiện có.
- **Điều kiện/quyết định phê chuẩn:** 12 mục tại [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) §2 (15 permission hiệu lực + F-01 `stock:write` legacy không enforce + F-02 giữ manage cho đọc; additive API N1–N8/§2.2/A1–A8; `near_expiry_days` Integer + export CSV/413; audit `inventory_audit_logs`; không migration; policy Redis kèm rủi ro backup; idempotency server-side bỏ UUID client; code/ResponseKey; transfer read/validate/resolve; bin frozen/bám kiểm kê; stocktake permission/threshold; fallback dependency shared/Core/catalog/IAM ngoài write scope; test harness bổ sung trong `src/test/**`; web scope chấp nhận bám `DES-UI` §10, phần chưa làm ghi rõ không Pass khống).
- **Lưu ý PM kiểm code kèm gate:** test module hiện chỉ có `InventoryContractTest.java` (3 test) + `application.properties`; `sync-inventory-i18n.mjs` chỉ copy web→public asset (không ghi backend resource); enum Java thực tế là nguồn chuẩn (một số nhãn enum mẫu ở `DES-UI` §7 lệch tên giá trị — Dev map theo enum thật, ghi rõ nếu sửa nhãn); DB `openerp` có sẵn `openerp_test`/`openerp_read`/`openerp_tenant_dedicated`, tenant `qa-s22-demo` 10/10 ACTIVE; 4 container healthy.
- **Kiểm chứng:** xem [TASK-767](./TASK-767_pm_des_gate_and_dev_handoff.md) §4 và [READ-S13-001](../00_READING_GUIDE.md) 1.8 §10.8 (kết quả `check-docs.mjs` chạy thật sau cập nhật).
- **Bàn giao:** [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 — **Issued — Ready for `sdlc-developer`**; `TASK-768` (backend) To Do — Ready, `TASK-769` (web/UI) To Do — Ready (blocked_by `TASK-768`), `TASK-770`/`TASK-771` To Do; `FEAT-85` còn Open.
