# [TASK-S16-002] Template Registry, 3-tier Resolver & Data Source CRUD

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-002 / Task / Sprint 16 |
| Trạng thái | **Done** — compile/package PASS |
| Thuộc | FEAT-S16-002 |
| Output | `TemplateRegistryService`, `DataSourceService`, `DocumentTemplateResource`, DTO/enums |

## Kiểm chứng
- CRUD mẫu/phiên bản, clone override, archive, submit/decide theo SoD.
- Resolve `BRANCH → TENANT → SYSTEM`; mẫu SYSTEM immutable.
- Data source catalog/validate/preview với alias conflict, join path, sort/limit, row budget, plan hash.
