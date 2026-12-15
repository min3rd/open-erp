# Reservation ID — mở lại Sprint 21 (2026-12-14)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RESERVATION-S21-REOPEN / ID ledger / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | Active 0.1 / 2026-12-14 |
| Owner | `sdlc-pm` (quyền cấp ID duy nhất) |

> Mức cao nhất thực tế đã kiểm chứng trong repo trước khi mở lại: `TASK-630`, `REFACTOR-9`, `BUG-329`. Không tái dùng ID của scope 1.3 đã supersede. Mỗi item một file riêng trong `07_items/`; FEAT chỉ link task con.

## 1. Dải đã reserve

| ID | Dự kiến dùng cho | Giao cho | Trạng thái |
| :--- | :--- | :--- | :--- |
| `REFACTOR-10` | SDK data facade: bỏ `PluginSqlQuery`/string descriptor → typed Entity/Repository | Developer | **Created 2026-12-14** — To Do |
| `TASK-631` | Core: xóa REST data endpoint + thay bằng gRPC/Kafka | Developer | **Created 2026-12-14** — To Do |
| `TASK-632` | Core: Hibernate tenant resolver + typed repository mapping cho schema `tenant_<id8>_<plugin>` | Developer | **Created 2026-12-14** — To Do |
| `TASK-633` | Primary/replica routing: ghi primary, đọc replica, read-after-write, fail-closed lag/error | Developer | **Created 2026-12-14** — To Do |
| `TASK-634` | Plugin tranche A (catalog/organization/in-app-notification) | Developer | **Created 2026-12-14** — To Do |
| `TASK-635` | Plugin tranche B (employee/workflow/form) | Developer | **Created 2026-12-14** — To Do |
| `TASK-636` | Plugin tranche C (attendance/document-template/office-webapp) | Developer | **Created 2026-12-14** — To Do |
| `TASK-637` | Scale-out: stateless/request-scoped, pool per `(tenant,plugin)`, Kafka consumer-group, load test 1→N | Developer | **Created 2026-12-14** — To Do |
| `TASK-638` | Cập nhật developer/deployment guide; `AGENTS.md`/rules do PM áp sau ADR duyệt | Developer | **Created 2026-12-14** — To Do |
| `TASK-639` | Grep/scan evidence zero-REST + zero string-based (AC-S21-18/19) + handoff QA | Developer | **Created 2026-12-14** — To Do |
| `TASK-640` | Xóa 2 proto trùng còn lại + cập nhật consumer backend/gateway sang `cross_plugin_v1.proto` + wiring pom `plugin-sdk` (gap #1 TASK-631) | Developer | **Created 2026-12-14** — To Do |
| `TASK-641` | Xóa legacy dispatch `forwardInternalCommand`/`CrossPluginWriteTargetDispatcher` + chuyển `PluginEventPublisher` sang Kafka (gap #3/#4 TASK-631) | Developer | **Created 2026-12-14** — To Do |
| `TASK-642` | Scale-out: Redis client trong POM 2 plugin-local cache (`KioskSecurityService`/`OrgDirectoryService`) + build image chạy harness load N=1→2→4 + Kafka consumer scale — blocker TASK-637 | Developer/SRE | Reserved 2026-12-14 — chưa tạo file |
| `TASK-643` | Foundation `plugin-persistence-spi` artifact + 9 POM Panache/PU config + PoC compile — bắt buộc trước re-issue tranche (ADR 1.3 Option A) | Developer | **Created 2026-12-14** — To Do → In Review |
| `TASK-644` | Wire bean `DispatchTransport` → gRPC Dispatch (gap tích hợp TASK-641 blocker #2) | Developer | **Created 2026-12-14** — To Do → In Review |
| `TASK-645` | Đóng 3 REST data path sót (D1/D2/D3) + sửa proto contract test (RPC Dispatch) — AC-S21-18 về 0 | Developer | **Created 2026-12-14** — To Do → In Review (REST=0 verify) |
| `TASK-646` | Production gRPC receivers doc-template verify + in-app-notification onboarding (QA TR 2.0 B1/B2, High) | Developer | **Created 2026-12-14** — To Do → In Review (B1/B2 closed) |
| `TASK-647` | Runtime path thật: EntityManager/Panache JPQL/Criteria trên @Entity (đảo ADR 1.4 option a→b) + live PU PoC V-S21-98/99 cho 9 plugin | Developer | **Created 2026-12-14** — To Do |
| `TASK-648` | Scale proof round 2: business-path load N=1/2/4 + cross-tenant assert + idempotency event thật + fix bottleneck (AC-S21-20) | Developer/SRE | **Created 2026-12-14** — To Do |
| `TASK-649` | Đóng 4 blocker Medium B3/B4/B5/B6 (public verify shape, mTLS, replica harness, retired path 404/410) | Developer | **Created 2026-12-14** — To Do |
| `TASK-650` | Fix bottleneck scale round 3: `MAX_POLL_RECORDS` config, read→replica routing, pgbouncer, client separation; re-measure business path N=1/2/4 (AC-S21-20) | Developer/SRE | **Created 2026-12-14** — To Do → In Review (KHÔNG, read-routing gap) |
| `TASK-651` | Wire read-routing call-site: `SampleRecordService.list()` dùng `ReadQueryExecutor`/read DS; re-measure N=1/2/4 (AC-S21-20 = KHÔNG, có evidence) | Developer | **Created 2026-12-15** — To Do → In Review |
| `HANDOFF-S21-081` | Dev tranche A typed handoff (đổi từ trùng ID 070 để tránh duplicate với PM work order) | Developer | Created 2026-12-15 |
| `HANDOFF-S21-082` | Dev scale round 3 handoff (đổi từ trùng ID 074 để tránh duplicate với PM work order) | Developer/SRE | Created 2026-12-15 |
| `BUG-330`… | Bug phát sinh khi rework (cấp tăng dần, không tái dùng 326–329) | QA | Reserved — chưa tạo file |

## 2. Nguyên tắc cấp
- PM cấp ID cụ thể trong work order; Developer không tự đặt số ngoài dải đã reserve.
- Không gộp nhiều việc cùng mức thành một item để đóng High (xem core_sdlc §3).
- Severity hiện hành ghi trong từng file item; dependency `depends_on`/`blocks` ghi rõ.
- Khi một ID được tạo file, cập nhật dòng tương ứng từ "Reserved — chưa tạo file" → "Created ⟨ngày⟩".

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM reserve dải ID mới cho scope mở lại, không tái dùng ID scope 1.3 | Chỉ thị người dùng 2026-12-14; `READ-S21-001` 1.25 §9.3 |
