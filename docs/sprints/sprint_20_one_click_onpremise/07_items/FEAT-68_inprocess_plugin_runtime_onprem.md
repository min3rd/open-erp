# FEAT-68 — Plugin runtime on-premise: một backend runner in-process, SaaS giữ plugin-container

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / severity / trạng thái | FEAT-68 / Sprint 20 / Critical / **Done (QA — local acceptance 1.2)** |
| Owner / reviewer / cập nhật | `sdlc-developer` / `sdlc-architect` + QA / 2026-12-07 |
| Input / dependency | `CONF-S20-001` 1.1 (Q3, B-03, B-04); `ADR-S20-002` 1.0/1.1 §2.12; `DES-ARCH-S20-002` 1.0/1.1; `TASK-576` In Review; `TASK-577…583` In Review / Design ready |

## 1. Nhu cầu và phạm vi

Là công ty nhỏ on-premise, tôi muốn **toàn bộ plugin cần dùng nằm trong một artifact backend duy nhất** (Core + plugin in-process, build-time composition) và một web artifact, không container/plugin, không image builder/registry, trong khi bản `SAAS` vẫn chạy plugin-container nguyên trạng. Trong phạm vi: production distribution 9 plugin, Core library JAR, plugin lib JAR, web bundle on-prem, lifecycle/runtime strategy in-process, gate/transport/tenant role, catalog seeder + version pin, build guard chống rò `application.properties`/bootstrap trùng, Entity Registry/RLS. Ngoài phạm vi: dynamic classloader, copy nghiệp vụ vào Core, upload UI động.

## 2. AC và truy vết

| AC đầy đủ | Given/When/Then | Design/version | Test case/evidence |
| :--- | :--- | :--- | :--- |
| `CONF-S20-001/AC-S20-06` | `SINGLE_COMPANY`: plugin in-process có version pin; không container/plugin/builder/registry; Entity Registry/permission/UI manifest/schema đầy đủ; catalog CRUD, org, employee, form submit, workflow approve chạy E2E; `SAAS` container không hồi quy; thêm plugin qua bundle mới | `DES-ARCH-S20-002` 1.1; `ADR-S20-002` D-01…D-05, D-07 | Partial: 9 plugin build/index/seed/inventory + catalog list + bootstrap + asset + gate PASS trên PostgreSQL/Redis thật; full CRUD/form/workflow E2E và SaaS regression: **Not Run** |
| `CONF-S20-001/AC-S20-12` | SaaS regression đủ 9 plugin container; in-process RLS cross-tenant Pass; PostgreSQL/Redis thật, không H2 | `DES-ARCH-S20-002` §9; `TASK-577…583` | In-process cross-tenant probe PASS (`A=2`, `B=0`); SaaS 9-container regression + full RLS suite: **Not Run** |

## 3. Task con có file riêng

| ID/link file | Owner | depends_on | Write scope | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| [TASK-590](./TASK-590_onprem_backend_bundle_nine_plugins_web_bundle.md) | `sdlc-developer` | `ADR-S20-002` 1.1, `DES-ARCH-S20-002` 1.1 | `deployments/onprem/**`, `plugins/*/pom.xml`, `src/backend/pom.xml`, `src/frontend/web/**` (build) | **Done (QA — 1.2)** |
| [TASK-591](./TASK-591_inprocess_runtime_lifecycle_transport_gate_roles.md) | `sdlc-developer` | `TASK-590`; D-01, D-03, D-04, D-05, D-07 | `src/backend/**` (Core runtime), `plugins/*/src/main/java/**` (bootstrap path), `deployments/onprem/**` | **Done (QA — 1.2)** |
| [TASK-592](./TASK-592_plugin_bundle_build_guards_version_pin.md) | `sdlc-developer` | `TASK-590`; D-02, D-05 | `scripts/onprem/**`, `plugins/*/pom.xml`, `plugins/*/src/main/resources/**`, `deployments/onprem/**` | **Done (QA — 1.2)** |

## 4. Bàn giao

Production `pom.xml`/Dockerfile cho backend bundle (9 plugin), web bundle, `onprem-bundle.json` checksum, build guard `scripts/onprem/check-plugin-jar.mjs`; test backend trên PostgreSQL/Redis thật; QA chạy E2E in-process + SaaS regression. Spike không thay code production; `runtime=noop`, cắt config tay, grant tạm không được dùng lại.

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-321. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.

## PM Gate — 2026-12-08 (D3)

- QA canonical `TR-S20-001` 1.2 **PASS — local acceptance scope** theo `CONF-S20-001` 1.2 §4.3; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**.
- Task con đã chuyển `Done (QA — 1.2)`; phần VM Linux/HTTPS thật/air-gap/upgrade/rollback/browser/SaaS ghi `Not Run` và chuyển backlog production hardening tại `REV-S20-001` 1.2 §3.
- Sprint **Ready for Owner Acceptance**, **chưa đóng**; customer acceptance Pending.
