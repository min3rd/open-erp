# [TASK-S16-006] Sticky Tables, Context Menu, Settings & Mobile shell

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-006 / Task / Sprint 16 |
| Trạng thái | **Done** — CDP desktop/mobile PASS |
| Thuộc | FEAT-S16-001 |
| Output | `template-registry`, `output-history`, `mail-log`, `batch-jobs`, `settings`, `verify`, `output-drawer`, styles |

## Kiểm chứng
- 4 bảng dữ liệu có lọc/sắp xếp/ẩn-hiện/đổi thứ tự cột, page size, preference localStorage, Context Menu/right-click; Mobile action sheet `>=40px`.
- Studio Mobile read-only: ẩn canvas, hiển thị source/field + preview; `scrollWidth == innerWidth` (390).
- `i18n:check:strict` PASS 13 locale; Zero-Emoji; không `.spec.ts`.
