# [TASK-761] BA — Ghi nhận yêu cầu Rework 4 (`RAW-S13-002`): nguyên văn, hiện trạng & khoảng trống

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-761 / Task / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate `TASK-765`, 2026-12-18)** — BA hoàn tất `RAW-S13-002` 0.1; gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Owner/agent / reviewer | `sdlc-ba` / `sdlc-pm` (gate `CONF-S13-004`) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.7** §10.7 (bàn giao trên 1.6) · [HANDOFF-S13-REWORK4](./00_HANDOFF-S13-REWORK4.md) 0.1 · [HANDOFF-S13-REWORK4-ARCH](./00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 · gate [TASK-765](./TASK-765_pm_conf_s13_004_gate_and_handoff.md) |
| depends_on / blocks / parent | HANDOFF-S13-REWORK4 / TASK-762..764, TASK-765 / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Write scope / baseline | `docs/sprints/sprint_13_plugin_inventory/01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md` (chỉ file này + mục bàn giao của item này) / `develop` HEAD `4b4bdda6` clean |

## 1. Mục tiêu và scope

Ghi nhận yêu cầu trực tiếp của Chủ dự án ngày 2026-12-18 (nguyên văn, không diễn giải thay) và phân tích hiện trạng Sprint 13 trên nền **Modular Monolith SME** (ADR-S22-001 1.0): những gì đã có, tài liệu cũ còn mô tả plugin/gRPC/Kafka, khoảng trống so với nghiệp vụ thực tế 4 vai nhân sự và trải nghiệm UI/UX hiện tại (10 màn data-view dùng chung, thiếu luồng theo vai...). Tách rõ **lời người dùng** và **diễn giải của BA**; nêu câu hỏi/giả định. Không viết đặc tả chi tiết/AC tại bước này.

## 2. Các thao tác

- [x] Tạo `01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md` đúng metadata/version 0.1 (Draft) và cấu trúc chuẩn.
- [x] Ghi nguyên văn yêu cầu + nguồn/ngày; tách diễn giải BA (D-R4-01…), giả định (A-R4-01…), câu hỏi mở (Q-R4-01…).
- [x] Khảo sát nhanh hiện trạng: reading guide 1.6, `RAW/ANL/BENCH-S13-001`, `CONF-S13-001/002/003`, `DES-UI 0.7`, `TR 4.7`, user guide 1.2, code `plugins/inventory` (backend + web) và nêu khoảng trống mức RAW.
- [x] Không sửa file ngoài write scope; không đổi trạng thái item khác; không mở khóa `FEAT-76`/Blocked.

## 3. Tiêu chí và kiểm chứng theo loại thay đổi

- [x] File tồn tại, đúng ID `RAW-S13-002`, metadata bảng đầu trang, link tương đối hợp lệ, tiếng Việt có dấu, không emoji.
- [x] Có nguồn nguyên văn, hiện trạng đã kiểm tra, khoảng trống và câu hỏi mở; không giả lập phê duyệt.
- [ ] `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` không lỗi mới — **Not Run trong phiên BA (bộ công cụ không có shell/Bash)**; đã rà soát thủ công metadata/ID/link; đề nghị PM chạy lại và ghi kết quả thật.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Tạo `RAW-S13-002` 0.1 (Draft) | **Pass** | `docs/sprints/sprint_13_plugin_inventory/01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md` (đúng tên/ID `RAW-S13-002`, version 0.1, Draft — chờ PM gate; gồm nguyên văn, D-R4-01..08, A-R4-01..10, Q-R4-01..16, 26 `GAP-R4-xx`, ma trận item mở, giới hạn) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | **Not Run** — phiên BA không có công cụ shell/Bash; rà soát thủ công: metadata/ID/tên file khớp, link tương đối trỏ file/thư mục hiện có, không anchor `#`, không sửa file ngoài write scope | Đề nghị PM/QA chạy lệnh thật khi gate `TASK-765` |

## 4. Bàn giao và lịch sử

Bàn giao cho `sdlc-pm` (gate `TASK-765`): đã hoàn tất `RAW-S13-002` 0.1 trong write scope, chuyển trạng thái item `In Review`; **không chuyển `Done`** (chờ PM gate). Đã ghi rõ nguồn Owner-directed 2026-12-18, khách hàng/reviewer độc lập **Pending**, giới hạn (chưa chạy runtime/DB/browser; `check-docs` Not Run do thiếu shell; các điểm `Chưa kiểm chứng` cần Architect/QA xác nhận), câu hỏi mở chuyển PM/Chủ dự án. Không tự ký customer/independent review; không đổi trạng thái item khác; không mở `FEAT-76`/Blocked.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM tạo item + phân công trong HANDOFF-S13-REWORK4 0.1 (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | `sdlc-ba` hoàn tất `RAW-S13-002` 0.1; cập nhật trạng thái `In Review` (chờ PM gate `TASK-765`), kiểm chứng (check-docs Not Run + rà soát thủ công), bàn giao/giới hạn; giữ nguyên lịch sử 0.1, không Done | HANDOFF-S13-REWORK4 0.1; yêu cầu Chủ dự án 2026-12-18 |
| 0.3 | 2026-12-18 | PM gate `TASK-765`: **Accepted (Owner-directed)**; chuyển `Done — Verified`; PM chạy lại `check-docs` thật 0 lỗi; giữ lịch sử | `CONF-S13-004` 0.1; `READ-S13-001` 1.7 §10.7 |

## 5. PM gate `TASK-765` — Kết quả & kiểm chứng (2026-12-18)

- **Quyết định:** **Accepted (Owner-directed)** cho `RAW-S13-002` 0.1; nguồn quyết định: Chủ dự án trực tiếp 2026-12-18 (phiên chính, nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md)); nghiệm thu khách hàng/reviewer độc lập **Pending** — PM không tự ký thay.
- **Kiểm chứng (PM):** đúng tên/ID `RAW-S13-002`/version 0.1/Draft/metadata; có nguyên văn yêu cầu 2026-12-18, tách diễn giải `D-R4-01..08`/giả định `A-R4-01..10`/câu hỏi `Q-R4-01..16`; hiện trạng code đã đọc (16 permission, 25 entity, 10 màn, API/service, 358 key i18n) và 26 khoảng trống RAW mức sơ bộ; không mở `FEAT-76`/Blocked; không đổi trạng thái item khác; phần `Chưa kiểm chứng` ghi trung thực.
- **Evidence:** `docs/sprints/sprint_13_plugin_inventory/01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → **134 markdownFiles / 1189 links / 829 items / 116 document IDs / errors: [] (sau cập nhật index 1.7 + handoff ARCH; trước cập nhật ở gate BA 133/1068)** (2026-12-18); kết quả gate đầy đủ tại [READ-S13-001 §10.7](../00_READING_GUIDE.md) và [00_HANDOFF-S13-REWORK4-ARCH.md](./00_HANDOFF-S13-REWORK4-ARCH.md) §5.
