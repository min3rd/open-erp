# BUG-286: Excel thiếu kéo-thả di chuyển vùng ô (drag-move) như Office Web

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-286` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Excel selection |
| **Mức độ** | `Medium` — thiếu thao tác Office quen dùng |
| **Trạng thái** | ✅ `Resolved` — triển khai & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `qa-excel-authoring-e2e.mjs` **PASS** (`DRAG_MOVE`), log E2E |

---

## 1. Hiện tượng

Office Web cho phép kéo viền vùng chọn để **di chuyển khối ô**. App chỉ hỗ trợ chọn vùng, fill handle và copy/paste; kéo viền không có tác dụng.

## 2. Bản sửa

- `excel-grid.component.ts`: nhận pointerdown trên viền vùng chọn (cách mép ≤ 4 px, không phải fill handle), theo dõi pointermove và phát `moveRange { source, target }` khi thả ở vị trí khác; giữ nguyên hành vi click thường/double-click/shift-click.
- `office-webapp.component.ts`: `onGridMoveRange()` snapshot các ô nguồn, xoá vùng nguồn, ghi lại vào đích theo offset (giữ value/formula/type/style), cập nhật công thức bên ngoài đang tham chiếu vùng bị di chuyển (`C1 =B1+1 → =D1+1` như Excel), push history, recalc và chọn vùng đích.
- `qa-excel-authoring-e2e.mjs`: thêm bước chuột thật chọn `A1:B2`, kéo viền 3×3 ô, assert `D4=11, E4=22, D5=33, E5=44`, `A1` rỗng; thêm case `B1 =A1*2`, `C1 =B1+1` kéo B1 → D1, assert `D1 =A1*2` và `C1 =D1+1`.

## 3. Kiểm chứng

- `node plugins/office-webapp/web/scripts/qa-excel-authoring-e2e.mjs` → exit `0`; `DRAG_MOVE` + `DRAG_MOVE_FORMULA: { movedFormula:"=A1*2", followedFormula:"=D1+1" }`.
- `npm run office:test` **679/679** PASS.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Thêm drag-move vùng ô + gate chuột thật | Developer + QA/QC |
