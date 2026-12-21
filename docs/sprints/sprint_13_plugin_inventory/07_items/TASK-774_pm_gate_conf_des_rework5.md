# [TASK-774] PM — Gate CONF-S13-005 & DES-S13-003, bàn giao Dev/QA (Rework 5)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-774 / Task PM / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified (Self-reviewed)** — CONF/DES/QA(gate Fail 8.0 → retest 8.1 Pass)/DoD gates hoàn tất; `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending) |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 |
| depends_on / blocks / parent | `TASK-772`, `TASK-773` / `TASK-779`, `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mục tiêu

Đối soát BA (`CONF-S13-005`) và Architect (`DES-S13-003`), kiểm gate theo checklist PM (scope/AC có nguồn, truy vết AC→DES→item→test, migration/tenant/RLS, shared UI/i18n/stable ID, phiên đăng nhập, bản đồ offline/CSP, rule page-size 100), cập nhật reading guide/ID, tạo handoff Dev (`00_HANDOFF-S13-REWORK5-DEV.md`) và QA (`00_HANDOFF-S13-REWORK5-QA.md`). Không tự code/sửa test report; ghi rõ gate đạt/chưa đạt và blocker.

## 2. Kết quả gate phần 1 — CONF-S13-005 (2026-12-19)

- Kiểm BA `TASK-772`: `RAW-S13-003`, `BENCH-S13-003`, `ANL-S13-007..009`, `CONF-S13-005` tồn tại, đủ metadata, `check-docs` 0 lỗi (195 files); 10 mục có nguồn nguyên văn + phân loại + AC + item.
- **Accepted — Owner-directed**; quyết định PM cho `Q-R5-01..16` tại [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §8; work order [HANDOFF-S13-REWORK5-ARCH](./00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 Issued → giao `sdlc-architect` `TASK-773`.
- Khách hàng/reviewer độc lập **Pending**; code chưa bắt đầu (chờ DES gate).

## 3. Kết quả gate phần 2 — DES-S13-003 (2026-12-19)

- Kiểm `TASK-773`: đủ `SOL-S13-003`, `ADR-S13-008..010`, `DES-ARCH/DB/API/UI-S13-003/004`, `TRACE-S13-001` 0.3; `check-docs` 0 lỗi (204 files); 12/12 AC truy vết; migration duy nhất `V12.13.0` nullable additive; session gốc shared interceptor được xử lý; rule đã cập nhật.
- **Accepted — Owner-directed — Design Ready for Dev**; quyết định PM tại `CONF-S13-005` §9; work order [HANDOFF-S13-REWORK5-DEV](./00_HANDOFF-S13-REWORK5-DEV.md) 0.1 Issued → giao `sdlc-developer` `TASK-779` (backend) trước, `TASK-780` (web/shared/core/mobile) sau.
- Khách hàng/reviewer độc lập Pending; không tuyên bố QA Pass/Done.


## 4. PM review Dev handoffs & giao QA — 2026-12-19

- Đã đối soát `TASK-779` (BE handoff 0.1), `TASK-780` (WEB handoff 0.1), `TASK-783` (WEB2 handoff 0.1): migration `V12.13.0` additive đã áp dụng; backend healthy; inventory 49 test + auth 27+9 test pass trên PG/Redis thật; web/mobile build EXIT 0; container `openerp-web` rebuild bản cuối `TASK-783` healthy; md5 served==local cho 7 module kiểm.
- Chấp nhận handoff Dev `In Review` (PM review OK; **không** phải QA Pass/Done); giao QA [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 → `sdlc-qa` `TASK-781` cập nhật **một** `TR-S13-001` canonical (dự kiến 8.0) + `TP-S13-001`.
- Lưu ý QA: tile/geocoder OSM không resolve từ shell (kiểm offline fallback); seed >100 cần thiết cho default 100; `TASK-783` đã đồng bộ 6 module UI khác.


## 5. PM gate QA Rework 5 (TR-S13-001 8.0) — Not Accepted — Fail

- QA `TASK-781` bàn giao: `TP-S13-001` **5.0**, `TR-S13-001` **8.0** §18 (canonical duy nhất, giữ lịch sử 1.0–7.1), evidence mới `08_testing/evidence/rework5-2026-12-19/` (**140 PNG** + 8 JSON/log, nhúng đủ trong TR 8.0), `check-docs` 0 lỗi (223 files).
- Kết quả thật: 12 flow/177 bước = 144 Pass / 28 Fail / 3 Blocked / 2 Not Run; **AC-S13-005: 5 Pass (03, 05, 07, 08, 09) / 7 Fail (01, 02, 04, 06, 10, 11, 12)**; backend inventory 49 + auth 36 = **85 test / 0 fail / 0 error / 0 skip** trên PostgreSQL/Redis thật; API cross-check 47/47 Pass; static/i18n sạch (console app còn 3×404 org + 1×500 doctpl pre-existing).
- **13 bug mới `BUG-767..779` tất cả Open: 0 Critical, 5 High (`BUG-767`, `771`, `772`, `773`, `774`), 8 Medium (`BUG-768`, `769`, `770`, `775`, `776`, `777`, `778`, `779`)**.
- Giới hạn QA: tile/geocoder OSM online Not Run/Blocked do DNS môi trường (offline fallback + nhập tay Pass); platform mobile Blocked (không credential platform admin); mobile Ionic Not Run (không có server trong cụm 4 container); hồi quy chứng từ P0 UI đầy đủ Not Run (backend test + API + UI đọc/ghi Rework 5 đã chạy); user guide Rework 5 chưa cập nhật (AC-12(e), thuộc `TASK-782`).
- **PM quyết: QA gate Not Accepted — Fail** (còn 5 High mở, AC 7/12 Fail; không đóng Sprint/FEAT; qa verdict Fail được chấp nhận). Mở FIX1 [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1 → 2 gói `sdlc-developer` song song: Gói A frontend (`BUG-767..770, 771..775, 776, 777, 779`), Gói B backend document-template (`BUG-778`). SAU FIX1: QA retest cập nhật **cùng** `TR-S13-001` lên bản kế tiếp (8.1), evidence mới `rework5-fix1-2026-12-19/`, không tạo TR thứ hai. Khách hàng/reviewer độc lập Pending.


## 6. PM review FIX1 & giao QA retest 8.1 — 2026-12-19

- PM gate handoff FIX1: [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1 (Gói A, 12 bug `BUG-767..777, 779`, 24 file frontend) + [00_HANDOFF-S13-REWORK5-FIX1-BE.md](./00_HANDOFF-S13-REWORK5-FIX1-BE.md) 0.1 (Gói B, `BUG-778`, xóa mapping cột `and` không tồn tại; `GET /api/v1/doctpl/mail-channels` 200 `DOCTPL_MAIL_CHANNEL_LIST_SUCCESS`). Cả 2 gói **Accepted — In Review — Fixed — chờ QA retest** (không phải QA Pass/Done).
- PM kiểm chứng độc lập: 4 container healthy (`openerp-web` bản FIX1 md5 inventory `95abe96f2afa64f2764146e454d55c7a`, served==local 7 module; `openerp-backend` bản FIX1 healthy `/q/health/ready` 200, Flyway `V12.13.0`; postgres/redis giữ nguyên id); `check-docs` 0 lỗi (229 files); dev smoke frontend **19/19 PASS** (refresh 200/retry 200/sai token 401; org 200; footer/100/scrollable; V4 48px; aria; mobile panel 0 trùng ID/`>=40px`; wizard zone mới; consumer smoke footer); backend 8 test module + API thật 200, 0 SQLGrammarException.
- PM song song hoàn tất `TASK-782` phần docs: user guide `UG-S13-INV-001` **3.0** (§3B 10 mục Rework 5, §4.1, §5, §6, §7, 26 ảnh `assets/sprint_13_inventory/r5/`), deployment guide **0.5** (§8 migration `V12.13.0`, env map/session, CSP, Redis), developer guide **0.4** (§8 shared/UI/backend FIX1); rule đã cập nhật từ trước.
- Giao QA [HANDOFF-S13-REWORK5-FIX1-QA](./00_HANDOFF-S13-REWORK5-FIX1-QA.md) 0.1 → `sdlc-qa`: retest 13 bug + AC-S13-005 còn Fail + hồi quy, cập nhật **cùng** `TR-S13-001` lên **8.1** (giữ 8.0 Fail), `TP-S13-001` **5.1**, evidence mới `rework5-fix1-2026-12-19/`; không tạo TR thứ hai. Khách hàng/reviewer độc lập Pending.
