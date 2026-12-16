# [BUG-357] Pick phiếu xuất chưa ghi sổ/trừ tồn trên UI

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-357 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** / **Resolved / Done — QA retest Pass tại TR-S13-001 3.1 (2026-12-16)** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR-S13-001 3.0, DEF tương ứng) / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-08, AC-18, AC-19 / DES-UI-S13-001 0.4 · DES-API-S13-001 0.4 · TASK-664 |

## 1. Bằng chứng phát hiện

- FL-04 bước 06 (desktop+mobile), TR 3.0 DEF-RW-02.
- Hiện tượng: Sau Pick, status `READY_TO_DISPATCH`, `actual_qty`/`lot_id` đúng nhưng `on_hand` không giảm; UI thiếu nút gọi `POST /issues/{id}/post`.

## 2. Cách sửa đã triển khai

- `inventory-api.service.ts` thêm `postIssue`; `inventory-list-screen.component.{ts,html}` thêm `postIssue()` + nút `inventory-issue-btn-post` hiển thị khi status `READY_TO_DISPATCH`; QA FL-04 tách bước Pick và Ghi sổ, kiểm tồn giảm.

## 3. Điều kiện Done

- Pick → READY_TO_DISPATCH; Ghi sổ → POSTED và tồn `on_hand` giảm đúng số đã nhặt; ảnh từng bước trong TR.
- QA chạy lại trong **một TR canonical duy nhất**, tăng version, giữ lịch sử; ảnh từng bước được nhúng trong TR.
