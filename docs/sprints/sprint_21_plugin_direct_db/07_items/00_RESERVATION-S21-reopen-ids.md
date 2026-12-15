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
| `REFACTOR-10` | SDK data facade: bỏ `PluginSqlQuery`/string descriptor → typed Entity/Repository | Developer | **Created 2026-12-14** — **Done** (TR-S21-001 3.0 / REV-S21-002 5.0) |
| `TASK-631` | Core: xóa REST data endpoint + thay bằng gRPC/Kafka | Developer | **Created 2026-12-14** — **Done** |
| `TASK-632` | Core: Hibernate tenant resolver + typed repository mapping cho schema `tenant_<id8>_<plugin>` | Developer | **Created 2026-12-14** — **Done** |
| `TASK-633` | Primary/replica routing: ghi primary, đọc replica, read-after-write, fail-closed lag/error | Developer | **Created 2026-12-14** — **Done** |
| `TASK-634` | Plugin tranche A (catalog/organization/in-app-notification) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-635` | Plugin tranche B (employee/workflow/form) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-636` | Plugin tranche C (attendance/document-template/office-webapp) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-637` | Scale-out: stateless/request-scoped, pool per `(tenant,plugin)`, Kafka consumer-group, load test 1→N | Developer | **Created 2026-12-14** — **Done** (AC-S21-20 answer-requirement KHÔNG) |
| `TASK-638` | Cập nhật developer/deployment guide; `AGENTS.md`/rules do PM áp sau ADR duyệt | Developer | **Created 2026-12-14** — **Done** |
| `TASK-639` | Grep/scan evidence zero-REST + zero string-based (AC-S21-18/19) + handoff QA | Developer | **Created 2026-12-14** — **Done** |
| `TASK-640` | Xóa 2 proto trùng còn lại + cập nhật consumer backend/gateway sang `cross_plugin_v1.proto` + wiring pom `plugin-sdk` (gap #1 TASK-631) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-641` | Xóa legacy dispatch `forwardInternalCommand`/`CrossPluginWriteTargetDispatcher` + chuyển `PluginEventPublisher` sang Kafka (gap #3/#4 TASK-631) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-642` | Scale-out: Redis client trong POM 2 plugin-local cache (`KioskSecurityService`/`OrgDirectoryService`) + build image chạy harness load N=1→2→4 + Kafka consumer scale — blocker TASK-637 | Developer/SRE | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (evidence HANDOFF-S21-067) |
| `TASK-643` | Foundation `plugin-persistence-spi` artifact + 9 POM Panache/PU config + PoC compile — bắt buộc trước re-issue tranche (ADR 1.3 Option A) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-644` | Wire bean `DispatchTransport` → gRPC Dispatch (gap tích hợp TASK-641 blocker #2) | Developer | **Created 2026-12-14** — **Done** |
| `TASK-645` | Đóng 3 REST data path sót (D1/D2/D3) + sửa proto contract test (RPC Dispatch) — AC-S21-18 về 0 | Developer | **Created 2026-12-14** — **Done** |
| `TASK-646` | Production gRPC receivers doc-template verify + in-app-notification onboarding (QA TR 2.0 B1/B2, High) | Developer | **Created 2026-12-14** — **Done** (B1/B2 Closed) |
| `TASK-647` | Runtime path thật: EntityManager/Panache JPQL/Criteria trên @Entity (đảo ADR 1.4 option a→b) + live PU PoC V-S21-98/99 cho 9 plugin | Developer | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (evidence HANDOFF-S21-081/071/072) |
| `TASK-648` | Scale proof round 2: business-path load N=1/2/4 + cross-tenant assert + idempotency event thật + fix bottleneck (AC-S21-20) | Developer/SRE | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (HANDOFF-S21-073; AC-20 answer-requirement KHÔNG) |
| `TASK-649` | Đóng 4 blocker Medium B3/B4/B5/B6 (public verify shape, mTLS, replica harness, retired path 404/410) | Developer | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (B3/B5/B6 Closed; B4 Accepted token-only có owner) |
| `TASK-650` | Fix bottleneck scale round 3: `MAX_POLL_RECORDS` config, read→replica routing, pgbouncer, client separation; re-measure business path N=1/2/4 (AC-S21-20) | Developer/SRE | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (HANDOFF-S21-082; AC-20 answer-requirement KHÔNG) |
| `TASK-651` | Wire read-routing call-site: `SampleRecordService.list()` dùng `ReadQueryExecutor`/read DS; re-measure N=1/2/4 (AC-S21-20 = KHÔNG, có evidence) | Developer | **Created 2026-12-15 (file bổ sung khi PM đối soát đóng Sprint)** — **Done** (HANDOFF-S21-078; AC-20 answer-requirement KHÔNG) |
| `HANDOFF-S21-081` | Dev tranche A typed handoff (đổi từ trùng ID 070 để tránh duplicate với PM work order) | Developer | Created 2026-12-15 |
| `HANDOFF-S21-082` | Dev scale round 3 handoff (đổi từ trùng ID 074 để tránh duplicate với PM work order) | Developer/SRE | Created 2026-12-15 |
| `BUG-330`… | Bug phát sinh khi rework (cấp tăng dần, không tái dùng 326–329) | QA | Reserved — **không phát sinh bug mới** (TR 3.0: 0 Critical/High; BUG-326…329 Resolved) |

## 2. Nguyên tắc cấp
- PM cấp ID cụ thể trong work order; Developer không tự đặt số ngoài dải đã reserve.
- Không gộp nhiều việc cùng mức thành một item để đóng High (xem core_sdlc §3).
- Severity hiện hành ghi trong từng file item; dependency `depends_on`/`blocks` ghi rõ.
- Khi một ID được tạo file, cập nhật dòng tương ứng từ "Reserved — chưa tạo file" → "Created ⟨ngày⟩".

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM reserve dải ID mới cho scope mở lại, không tái dùng ID scope 1.3 | Chỉ thị người dùng 2026-12-14; `READ-S21-001` 1.25 §9.3 |
| 0.2 | 2026-12-15 | PM đối soát đóng Sprint 21: cập nhật trạng thái thực tế Done; tạo bổ sung file item cho `TASK-642/647/648/649/650/651` (ID đã reserve từ 2026-12-14, work/evidence đã có trong handoff/TR trước đó); xác nhận không phát sinh BUG-330+; giữ nguyên ID | `TR-S21-001` 3.0; `REV-S21-002` 5.0; handoffs `HANDOFF-S21-067/071/072/073/074/075/076/078/081/082` |
