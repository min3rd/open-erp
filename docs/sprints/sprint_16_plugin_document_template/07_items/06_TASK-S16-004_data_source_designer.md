# [TASK-S16-004] Data Source Designer 5 bước & Merge Field Picker

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-004 / Task / Sprint 16 |
| Trạng thái | **Done — PASS LIVE (2026-12-06)** — catalog/preview/validate chạy qua gRPC/plugin thật; 5 bước và URL state kiểm chứng CDP |
| Thuộc | FEAT-S16-001 / FEAT-S16-002 |
| Output | `studio/source-editor.component.*`, `MergeContextService`, `DataSourceService`, endpoint catalog/preview/validate |

## Kiểm chứng
- 5 bước: chọn nguồn → định danh → alias/formatter → join/limit → validate + 20 dòng preview.
- URL state `?drawer=source-editor&step=1..5&sourceKey=...`; đóng/mở giữ F5/Back.
- Copy tag `{{source.field}}` / block `{{#each source}}`; badge ONE/MANY/PII/VALIDATED/STALE.
- Live: catalog `employee.get`, `employee.assignment.list`, `org-structure.branch.list`, `form.response.get`, `form.file.get`, `instance.list`; validate `valid=true`, preview 1 dòng employee thật; ảnh tại [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md).
