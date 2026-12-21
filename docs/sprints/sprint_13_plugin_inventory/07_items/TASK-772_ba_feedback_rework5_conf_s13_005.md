# [TASK-772] BA — Phân tích 10 yêu cầu người dùng 2026-12-19 (RAW-S13-003, ANL-S13-007..009, BENCH-S13-003, CONF-S13-005)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-772 / Task BA / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified (PM gate CONF `TASK-774` phần 1, Accepted — Owner-directed 2026-12-19; khách hàng/reviewer độc lập Pending)** |
| Owner/agent / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`) |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §5.2, §11 · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · baseline `feat/sprint-13-rework4-inventory` HEAD `486e18f5` (working tree sạch) |
| depends_on / blocks / parent | none / `TASK-773` / `FEAT-86` |

## 1. Mục tiêu, AC, phạm vi

Phân tích và xác nhận scope/AC cho 10 yêu cầu người dùng 2026-12-19 (nguyên văn tại [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1 và [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) §1):
- Mục 1–4: đổi scope/AC mới (`CONF-S13-005`) — phân nhóm tab/điều hướng; màn tổng quan theo vai; bản đồ vị trí kho Leaflet/OSM (pick + tìm kiếm, lưu tọa độ nullable, fallback offline/CSP); lưới cấu hình khu/ô/kệ.
- Mục 5–10: xác nhận bug/refactor trong scope đã duyệt + ghi nhận hiện trạng code thực tế, mức độ và AC regression; mục 6 gồm cả sửa rule `ui_ux_standards.md`/AGENTS về mặc định 100 bản ghi/trang (phân biệt với cấm cứng `size=100` khi nạp nội bộ); mục 9 xác nhận policy phiên/refresh token; mục 10 xác nhận nguyên nhân menu mobile luôn mở.

## 2. Write scope & đầu ra

Chỉ ghi trong Sprint-Pack `docs/sprints/sprint_13_plugin_inventory/`:
- `01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md`
- `02_analysis/07_ANL-S13-007_navigation_and_role_home.md` (mục 1–2)
- `02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md` (mục 3–4)
- `02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md` (mục 5–10)
- `03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md`
- `04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md` (AC-S13-005-xx, phân loại bug vs feature, câu hỏi mở, nguồn Owner-directed 2026-12-19)
- Cập nhật trạng thái/handoff trong chính file này (`TASK-772`)
- Không sửa `00_READING_GUIDE.md`, item khác, code, rule, hay tài liệu ngoài write scope.

## 3. Cách kiểm chứng / điều kiện hoàn thành

Đọc code thực tế (không chỉ tin mô tả) để xác nhận từng mục; nêu file/dòng cụ thể; ghi rõ giả định/câu hỏi mở; đầu ra `CONF-S13-005` sẵn sàng để PM gate `TASK-774` và Architect nhận ở `TASK-773`. Ghi baseline `486e18f5`, không commit/push.

## 4. Bàn giao BA (2026-12-19)

**File đã tạo (Draft 0.1, trong write scope):**
- [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 — nguyên văn 10 yêu cầu, diễn giải `D-R5-01..12`, giả định `A-R5-01..12`, câu hỏi `Q-R5-01..16`, bằng chứng `file:line` + khoảng trống `GAP-R5-01..12`.
- [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 — mục 1–2 (`AC-S13-005-01/02`).
- [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 — mục 3–4 (`AC-S13-005-03/04`).
- [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 — mục 5–10 (`AC-S13-005-05..11`).
- [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 — 16 nguồn đã kiểm chứng 2026-12-19, `BL-R5-01..12`, ghi rõ nguồn không mở được.
- [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 — **Draft, chưa tự ký phê duyệt**; scope delta, `AC-S13-005-01..12`, điều kiện nền, phần cần khách hàng/Architect xác nhận, `Q-R5-01..16`, Confirmation Checklist.

**Kiểm chứng:** Đã đọc code baseline `486e18f5` cho cả 10 mục (dẫn chứng tại RAW §2 và ANL); đã đọc nguồn WebFetch ngày 2026-12-19; đã tự rà ID/file/links của 6 tài liệu mới theo logic `check-docs.mjs` (không trùng ID, tên file khớp metadata, link tương đối tới file tồn tại). **Chưa chạy được lệnh `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory`** do phiên subagent không có công cụ shell — đề nghị PM chạy xác nhận khi gate `TASK-774`. Chưa chạy runtime/browser/DB/container.

**Câu hỏi mở chính:** mục 1–2 `Q-R5-01..04`; mục 3 `Q-R5-05..07` (duyệt Leaflet/OSM, geocoder/address, offline, CSP); mục 4 `Q-R5-08..10` (mô hình lưới/mẫu mã, cột lưới nullable, bulk API/giới hạn); mục 5–10 `Q-R5-11..16` (spacing detail, backend default 100, phạm vi “tất cả bảng”, field hiển thị tên, chính sách phiên/sliding/rotation, menu mobile route-driven). Các phần cần khách hàng/Architect xác nhận: chính sách phiên §4.1, bản đồ/CSP §4.2, lưới/lưu trữ §4.3, mặc định 100 §4.4.

**Trạng thái:** Chỉ ở mức `In Review`, **không** phải phê duyệt của khách hàng/reviewer độc lập (Pending). Chờ PM gate `TASK-774` trước khi giao Architect `TASK-773`.

## 5. PM gate `TASK-774` (phần CONF) — 2026-12-19

- **Accepted — Owner-directed**: `RAW-S13-003`, `BENCH-S13-003`, `ANL-S13-007..009`, `CONF-S13-005` đủ điều kiện chuyển Architect `TASK-773`; `check-docs` 0 lỗi (PM tự chạy).
- Quyết định PM cho `Q-R5-01..16` ghi tại [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §8 và [HANDOFF-S13-REWORK5-ARCH](./00_HANDOFF-S13-REWORK5-ARCH.md) §2.
- Không phải QA Pass/Approved của khách hàng; khách hàng/reviewer độc lập **Pending**.
