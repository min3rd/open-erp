# [TASK-764] BA — Hành trình liên vai/UX gap (`ANL-S13-006`) & đề xuất scope/AC (`CONF-S13-004`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-764 / Task / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate `TASK-765`, 2026-12-18)** — BA hoàn tất `ANL-S13-006` + `CONF-S13-004` 0.1; gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Owner/agent / reviewer | `sdlc-ba` / `sdlc-pm` (gate `CONF-S13-004`, TASK-765) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10.7 (bàn giao trên 1.6) · [HANDOFF-S13-REWORK4](./00_HANDOFF-S13-REWORK4.md) 0.1 · [HANDOFF-S13-REWORK4-ARCH](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 · gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) |
| depends_on / blocks / parent | TASK-761, TASK-762, TASK-763 / TASK-765 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Write scope / baseline | `docs/sprints/sprint_13_plugin_inventory/02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md`, `04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md` (chỉ 2 file này + mục bàn giao của item này) / `develop` HEAD `4b4bdda6` clean |

## 1. Mục tiêu và scope

Tổng hợp 4 vai thành một bức tranh liên vai và chuyển thành đề xuất scope/AC có nguồn:

- `ANL-S13-006`: bản đồ hành trình end-to-end liên vai (quy trình hiện tại vs mục tiêu); state machine chính (chứng từ, kiểm kê, chuyển kho, giữ hàng, kỳ); RACI 4 vai; **ma trận khoảng trống hiện tại ↔ yêu cầu** (tính năng, quyền, màn hình, API); **nguyên tắc UX/UI toàn diện** (điều hướng theo vai, landing/task inbox, màn hình task-first thay vì chỉ data-view chung, form/validation, feedback loading/empty/error/success, tìm kiếm/lọc/sắp xếp, bảng dữ liệu, mobile ergonomics/touch ≥40px, i18n tiếng Việt có dấu, Zero-Emoji, stable ID, drawer/route-driven state, accessibility); ưu tiên P0/P1/P2 khả thi trong một đợt rework; danh sách AC đề xuất chuyển `CONF`.
- `CONF-S13-004`: chốt **scope/AC delta** vòng Rework 4 (giữ lịch sử CONF cũ): AC mới/sửa đổi có ID `AC-S13-004-xx` (hoặc scheme nêu rõ), truy vết AC ↔ luồng/vai ↔ nguồn (RAW/BENCH/ANL); tiêu chí nghiệm thu Desktop+Mobile/tenant isolation/RBAC/i18n/UX đo được; ngoài phạm vi; giả định/câu hỏi mở cần Chủ dự án xác nhận; nguồn quyết định (Chủ dự án trực tiếp 2026-12-18, **Owner-directed**; khách hàng/independent review **Pending** — BA/PM không tự ký). Không tự mở `FEAT-76`/kho lạnh.

## 2. Các thao tác

- [x] Tạo `ANL-S13-006` (metadata/version 0.1 Draft) với hành trình, state machine, RACI, gap matrix, nguyên tắc UX/UI, ưu tiên P0/P1/P2, AC đề xuất.
- [x] Tạo `CONF-S13-004` (metadata/version 0.1 Draft) với scope/AC delta (`AC-S13-004-01..24`: 20 P0, 4 P1), truy vết, tiêu chí đo được, ngoài phạm vi, câu hỏi mở, trạng thái Owner-directed/Pending.
- [x] Đối soát lại các item đang mở (`TASK-679`, `BUG-384/385`, `TASK-671..675`, `TASK-684/686/687`, `BUG-688`, `TASK-666`, `TASK-683/685`, `FEAT-76`...) thành đầu vào gap; **không đổi trạng thái** các item này.
- [x] Không sửa file ngoài 2 file trên; không sửa thiết kế/TR/guide/code.

## 3. Tiêu chí và kiểm chứng theo loại thay đổi

- [x] 2 file tồn tại đúng ID/tên; metadata + lịch sử version; link tương đối; tiếng Việt có dấu; không emoji.
- [x] Mỗi AC có nguồn, kịch bản kiểm chứng đo được (Desktop + Mobile), tiêu chí rõ; có ma trận truy vết.
- [x] Không tuyên bố APPROVED khách hàng; không mở khóa Blocked/FEAT-76; không tự ký thay ai.
- [ ] `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` không lỗi mới — **Not Run trong phiên BA (bộ công cụ không có shell/Bash)**; rà soát thủ công; đề nghị PM chạy lại.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Tạo `ANL-S13-006` 0.1 + `CONF-S13-004` 0.1 (Draft) | **Pass** | `docs/sprints/sprint_13_plugin_inventory/02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md` (12 `CJ-R4`, state machine, RACI, 24 `GAP-R4`, 20 `UXP-R4`, P0/P1/P2, 24 `AX-R4`) và `docs/sprints/sprint_13_plugin_inventory/04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md` (đúng tên/ID `CONF-S13-004`, 0.1 Draft; đối soát AC-01..23/AC-24..33; 24 AC mới `AC-S13-004-01..24` = 20 P0 + 4 P1; ngoài phạm vi; A-R4-11..16; Q-R4 phân nhóm; truy vết; Owner-directed 2026-12-18, khách hàng/reviewer Pending) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **Not Run** — phiên BA không có shell/Bash; rà soát thủ công metadata/ID/link 8 file BA OK, không trùng ID, không anchor | Đề nghị PM/QA chạy lệnh thật tại gate `TASK-765` và ghi vào biên bản gate |

## 4. Bàn giao và lịch sử

Bàn giao cho `sdlc-pm` gate `TASK-765` (`CONF-S13-004`): đã hoàn tất 2 tài liệu 0.1, chuyển trạng thái item `In Review`; **không chuyển `Done`**. PM kiểm nguồn/AC/truy vết rồi mới giao Architect (`TASK-766`). Ghi rõ: nguồn Owner-directed 2026-12-18, khách hàng/reviewer độc lập **Pending**; `check-docs` Not Run (thiếu shell) + rà soát thủ công; giới hạn chưa chạy runtime/UI/DB/benchmark/test; câu hỏi mở nhóm ảnh hưởng scope và nhóm không chặn P0 tại `CONF-S13-004` §7.3; không tự ký.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM tạo item + phân công trong HANDOFF-S13-REWORK4 0.1 (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | `sdlc-ba` hoàn tất `ANL-S13-006` 0.1 + `CONF-S13-004` 0.1; cập nhật `In Review` (chờ `TASK-765`), kiểm chứng/giới hạn; giữ lịch sử, không Done | HANDOFF-S13-REWORK4 0.1; yêu cầu Chủ dự án 2026-12-18 |
| 0.3 | 2026-12-18 | PM gate `TASK-765`: `CONF-S13-004` **Accepted (Owner-directed)**; chuyển `Done — Verified`; chốt 20 P0 + 4 P1, permission-driven landing, mặc định/fallback; PM chạy lại `check-docs` thật 0 lỗi; giữ lịch sử | `CONF-S13-004` 0.1; `READ-S13-001` 1.7 §10.7 |

## 5. PM gate `TASK-765` — Kết quả & kiểm chứng (2026-12-18)

- **Quyết định:** **Accepted (Owner-directed)** cho `ANL-S13-006` 0.1 và `CONF-S13-004` 0.1 làm baseline scope/AC Rework 4; nguồn: Chủ dự án trực tiếp 2026-12-18 (phiên chính, nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md)); nghiệm thu khách hàng/reviewer độc lập **Pending** — PM không tự ký thay.
- **Kiểm chứng (PM):** `ANL-S13-006` có 12 `CJ-R4`, state machine chứng từ/kiểm kê/giữ hàng/kỳ khóa, RACI 4 vai, ma trận canonical `GAP-R4-01..24` (kèm ánh xạ RAW/BENCH cũ), 20 nguyên tắc `UXP-R4-01..20` + tiêu chí đo, bản đồ 10 màn hiện có + 6 màn/khối mới, phân loại P0/P1/P2 + `DEP` Core/shared, 24 `AX-R4`, `M-R4`/`RR-R4`/`Q-R4`. `CONF-S13-004` có **24 AC** (`AC-S13-004-01..24`: **20 P0** `01..14,16..20,24` + **4 P1** `15,21,22,23`), tiêu chí Given/When/Then đo được, Desktop/Mobile, RBAC/tenant/RLS/i18n/Zero-Emoji/stable ID/lỗi-rỗng/truy vết; đối soát đủ `AC-01..23` + `AC-24..33` (0 AC xoá); ngoài phạm vi; giả định `A-R4-11..16`; câu hỏi mở phân nhóm; truy vết 24/24 AC không mồ côi; ghi rõ **Owner-directed (2026-12-18), khách hàng/reviewer Pending**; không mở `FEAT-76`/Blocked, không đổi trạng thái item.
- **Đối soát điểm nhạy cảm (PM kiểm code trực tiếp):** F-01 `inventory:stock:write` khai báo (`plugin.json:85`, `ModuleRegistry.java:319`) nhưng không có `@RequirePermission`/enforce — BA ghi đúng, AC-02/AC-24/A-R4-13 loại khỏi căn cứ hiệu lực đến khi Architect/Dev xử lý; F-02 `GET /period-locks` (`InventoryGovernanceResource.java:52`), `GET /config` (`:110`), `GET /reservations` (`InventoryReservationResource.java:37`) đòi `manage` — BA ghi đúng, có AC/fallback; policy Redis (`ReportService.java:533/549`, `backup.mjs` chỉ `pg_dump`) và UI thiếu tạo phiếu/config/reservation/reverse/QC (`inventory-screen-configs.ts` `actions: []` tại dòng 232/260/287/310; `SCREEN_KEYS` 10 màn; `DEFAULT_ROUTE='/stock'`; `newUuid()` client) — BA ghi đúng, gắn `GAP-R4-*`/AC/điều kiện cho Architect.
- **Quyết định PM kèm theo (chi tiết tại [READ-S13-001 §10.7](../00_READING_GUIDE.md) và [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) §5):** (a) 20 P0 + 4 P1 là phạm vi thiết kế/triển khai đợt này, P1/P2/Blocked ngoài phạm vi trừ khi Chủ dự án yêu cầu; (b) landing/task inbox theo permission, không hardcode tên role; seed QA theo ma trận §1.4; `Q-R4-01/25` Pending không chặn; (c) câu hỏi không chặn dùng mặc định/fallback §6.2; (d) ưu tiên UX/UI 4 vai, không dịch vụ nặng/đổi kiến trúc/sửa shared; (e) thiết kế tối giản-khả thi đủ contract, PM không hạ AC P0 thành Done, QA đánh giá trung thực.
- **Evidence:** `docs/sprints/sprint_13_plugin_inventory/02_analysis/06_ANL-S13-006_cross_role_journeys_ux_and_gap.md`, `04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → **134 markdownFiles / 1189 links / 829 items / 116 document IDs / errors: [] (sau cập nhật index 1.7 + handoff ARCH; trước cập nhật ở gate BA 133/1068)** (2026-12-18); 0 emoji ở 8 tài liệu BA; gate tại [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md).
