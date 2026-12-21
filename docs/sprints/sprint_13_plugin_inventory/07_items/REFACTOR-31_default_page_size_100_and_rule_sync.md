# [REFACTOR-31] (Mục 6b) Mặc định 100 bản ghi/trang cho mọi bảng + đồng bộ rule

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REFACTOR-31 / Refactor + rule/docs / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA `TR-S13-001` 8.0/8.1 `R5-F07` 11/11 Pass (UI default 100, options 20/50/100/200, backend giữ 20/MAX 200); rule `ui_ux_standards.md` §7.1 + `AGENTS.md` đã đồng bộ (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` (shared/inventory/màn bảng) + `sdlc-pm` (rule/docs) / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` / `TASK-780` (shared/inventory), `TASK-782` (rule/docs), `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “và mặc định hiển thị phải là 100 record sửa rule đi, hay rule viết rồi mà không thèm làm theo”

Hiện trạng đã đọc sơ bộ:
- `.agents/rules/ui_ux_standards.md` §7.1 chỉ ghi ví dụ `20 / 50 / 100` dòng/trang, chưa quy định mặc định 100; AGENTS.md nhắc “số lượng hàng/trang” nhưng không nêu mặc định 100.
- `src/frontend/shared/components/pagination/pagination.component.ts` mặc định `size = 20`, `pageSizeOptions = [10,20,50,100]`.
- Inventory list state/data-view mặc định `size` 20 (cần rà `inventory-screen-configs.ts`/screens); Core routes/list-state khác dùng 20.
- Lưu ý phân biệt: AGENTS.md điều 25 cấm **fix cứng `size = 100` khi nạp dữ liệu liên module/cho danh sách** (phải `pageThrough`/phân trang chuẩn) — không mâu thuẫn với mặc định UI 100 dòng/trang; Architect/BA phải ghi rõ hai khái niệm trong rule và DES.

## 2. Phạm vi

- Chốt quy ước mặc định UI `size = 100` cho mọi màn danh sách/bảng dữ liệu (shared default + mọi consumer, giữ tùy chọn chọn `20/50/100`...), đồng bộ URL state và backend `size` hợp lệ; API vẫn phân trang chuẩn, không cắt im lặng.
- Cập nhật `.agents/rules/ui_ux_standards.md` (và AGENTS.md nếu cần) nêu rõ: mặc định 100 bản ghi/trang; footer/Header cố định; không dùng mặc định 100 để thay `pageThrough` nội bộ.
- QA kiểm mặc định 100 khi mở màn không có query `size`, đổi size và F5, các màn bảng shared; xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA `TR-S13-001` 8.0/8.1 `R5-F07` 11/11 Pass (UI default 100, options 20/50/100/200, backend giữ 20/MAX 200); rule `ui_ux_standards.md` §7.1 + `AGENTS.md` đã đồng bộ. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
