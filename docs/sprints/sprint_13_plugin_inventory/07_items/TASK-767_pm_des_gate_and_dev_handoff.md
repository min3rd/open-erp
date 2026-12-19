# [TASK-767] PM — Gate thiết kế DES Rework 4 & bàn giao Developer

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-767 / Task / Sprint 13 — Rework 4 (2026-12-18) — PM gate DES & bàn giao Developer |
| Severity / trạng thái | **Medium** / **Done — Verified (PM gate DES, 2026-12-18)** — PM đã đối soát thiết kế `TASK-766` 0.3 và chấp nhận **Design Accepted (Owner-directed) — Ready for Dev**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay) |
| Owner/agent / reviewer | `sdlc-pm` / Chủ dự án xác nhận câu hỏi mở (Pending, không chặn fallback); reviewer độc lập/khách hàng **Pending** |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.8** §10.8 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (**Accepted — Owner-directed**) · [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 (Issued) · [TASK-766](./TASK-766_architect_rework4_ui_ux_and_api_db_design.md) 0.4 (**Done — Verified**) · đầu ra đã kiểm: `SOL-S13-002` 0.2 · `ADR-S13-005..007` 0.2 · `DES-ARCH-S13-002` 0.2 · `DES-API-S13-003` 0.3 · `DES-DB-S13-003` 0.2 · `DES-UI-S13-002` 0.2 · `TRACE-S13-001` 0.2 · handoff [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 |
| depends_on / blocks / parent | TASK-766 / TASK-768, TASK-769 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Mục tiêu và scope

PM kiểm gate bước 06: `DES-UI-S13-002`, `DES-API/DB/ARCH-S13-002/003` (nếu cần), `SOL-S13-002`/ADR có đủ contract DB/API/UI, truy vết AC, tenant/security, lỗi/i18n/stable ID, migration/backup/rollback; xác nhận không đổi kiến trúc; bảo đảm item/code chưa bắt đầu khi thiếu design. Tạo item triển khai cụ thể (nếu cần tách `TASK-768/769` theo phần) và handoff dev với write scope, dependency, kiểm chứng; ghi chú phần shared/Core cần owner riêng.

## 2. Các thao tác

- [x] Đối soát AC ↔ design; kiểm rủi ro/xung đột contract; chốt baseline hash/file cho dev.
- [x] Cập nhật item/handoff dev; nếu cần chia gói song song không xung đột file/contract.
- [x] Ghi rõ gate đạt/chưa đạt, nguồn, phần Pending; không tự ký thay người dùng.

## 3. Tiêu chí và kiểm chứng

- [x] 100% AC cam kết có thiết kế tương ứng; đủ DB/API/UI trước khi giao code.
- [x] Handoff dev có đủ 5 nhóm thông tin theo `agent_collaboration.md`.
- [x] `check-docs.mjs` sạch.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Gate DES + handoff dev | **PASS — Design Accepted (Owner-directed) — Ready for Dev** | Đối soát 7 tài liệu 0.2/0.3 + `TRACE-S13-001` 0.2 (24/24 AC: 20 P0 đủ DB/API/UI/ARCH/ID/QA; 4 P1 khung/fallback, không Pass P0; 0 AC mồ côi); 12 quyết định phê chuẩn ghi [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) §2 |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **PASS — 0 lỗi** (trước cập nhật: `142 markdownFiles / 1372 links / 829 items / 124 document IDs / errors: []`; sau cập nhật ghi ở §4/handoff) | Chạy thật 2026-12-18; `READ-S13-001` 1.8 §10.8; `TASK-766` §5.4 |
| Code/migration/DB bị sửa bởi thiết kế | **Không** — 0 file `src/**`/migration/`plugin.json` đổi; Flyway giữ `V12.12.0`; 4 container healthy; DB `openerp` có `openerp_test`/`openerp_read`/`openerp_tenant_dedicated`; tenant `qa-s22-demo` 10/10 ACTIVE; i18n 4 file 358 key khớp; test module hiện 1 class/3 test | `git status --short`, `docker ps`, đọc enum/test/script thật 2026-12-18 |
| Khách hàng/reviewer độc lập | **Pending** | PM không tự ký; nguồn gate Owner-directed Chủ dự án 2026-12-18 |

## 4. Bàn giao và lịch sử

Kết quả gate → `sdlc-developer` (TASK-768, TASK-769). Không giao code nếu thiếu thiết kế.

**Kết quả gate DES (2026-12-18, PM):** **Design Accepted (Owner-directed) — Ready for Dev** — `TASK-766` chuyển **Done — Verified (PM gate DES)**; handoff [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 **Issued — Ready for `sdlc-developer`**; `TASK-768` (backend) **To Do — Ready** (thực thi trước), `TASK-769` (web/UI) **To Do — Ready** (`blocked_by TASK-768`), `TASK-770`/`TASK-771` **To Do**; `FEAT-85` Open; nghiệm thu khách hàng/reviewer độc lập **Pending**. Điều kiện/quyết định 12 mục tại handoff DEV §2 (15 permission/F-01/F-02; additive API N1–N8/§2.2/A1–A8; near-expiry/export CSV/audit; **không migration**; policy Redis + rủi ro backup; idempotency server-side; code/ResponseKey; transfer/bin frozen; stocktake; fallback shared/Core/catalog/IAM ngoài scope; test harness bổ sung; web scope chấp nhận bám `DES-UI` §10). Không tuyên bố đóng Sprint/Đóng gate khách hàng; QA/khách hàng vẫn Pending.

**Kiểm chứng thật sau cập nhật (2026-12-18):** chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":143,"checkedLinks":1455,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` (EXIT 0, 0 lỗi); trước cập nhật 142/1372/829/124/0 lỗi. `git status --short`: chỉ tài liệu trong sprint pack + `docs/project_management/**`; 0 file code/config/migration; không commit/push; không reset DB/container.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM lập kế hoạch gate (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | Sau gate `CONF-S13-004` Accepted: cập nhật input version (CONF 0.1, handoff ARCH 0.1 Issued); vẫn `To Do`, chờ Architect bàn giao `TASK-766` | `TASK-765`; `READ-S13-001` 1.7 §10.7 |
| 0.3 | 2026-12-18 | Ghi nhận Architect bàn giao `TASK-766` `0.3` `In Review` + đầu ra thiết kế (SOL/ADR/ARCH/API/DB/UI/TRACE 0.2, `check-docs` PASS); item **giữ `To Do`**, chờ PM tự kiểm gate DES (chưa tạo handoff Dev, chưa Done) | `TASK-766` 0.3; `TRACE-S13-001` 0.2; `HANDOFF-S13-REWORK4-ARCH` 0.1 |
| 0.4 | 2026-12-18 | PM tự kiểm gate DES: **PASS — Design Accepted (Owner-directed) — Ready for Dev**; chuyển `TASK-766` Done — Verified; tạo handoff Dev 0.1 Issued (2 gói tuần tự `TASK-768` backend trước → `TASK-769` web sau); cập nhật `TASK-768..771`, `READ-S13-001` 1.8, `task_board`/`work_log`/`changelog`; `check-docs` chạy lại ghi thật; khách hàng/reviewer Pending; không commit/push | `TASK-766` 0.4; `READ-S13-001` 1.8 §10.8; `00_HANDOFF-S13-REWORK4-DEV.md` 0.1 |
