# [TASK-S16-001] Manifest 16 entity, migration 16 bảng & seeded templates

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-001 / Task / Sprint 16 |
| Trạng thái | **Done** — `open-erp validate` PASS, checksum migration khớp |
| Thuộc | FEAT-S16-002 |
| Output | `plugins/document-template/plugin.json`, `migrations/V1.0.0__document_template_schema.sql`, `migrations/V1.0.1__system_seeded_templates.sql`, Core `V9.1.0__document_template_slot.sql` |

## Kiểm chứng
- 16 bảng khớp danh mục `DES-DB-S16-001` §5.3; RLS + append-only trigger + SYSTEM guard.
- 51 query descriptor READ/WRITE; 2 seed template; checksum `sha256:` khớp file.
- Core slot `core.document.print-actions` + plugin catalog/version + 13 permission; permission `doctpl:reprint:override` (đổi từ `doctpl:output:reprint_override` do validator manifest yêu cầu 3 segment).
