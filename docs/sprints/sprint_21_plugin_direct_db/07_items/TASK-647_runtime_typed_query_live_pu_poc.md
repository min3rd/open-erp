# TASK-647 — Runtime path typed query (EntityManager/Panache) + live PU PoC

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-647 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done (QA `TR-S21-001` 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED) / 1.0 / High** — option (b) full typed query được kiểm chứng trên 9/9 plugin; live PU PoC V-S21-98/99/100 PASS; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` + `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-08/19); `ADR-S21-004` 1.5 §14.1.8 (option b) / 1.6; `REV-S21-003` 1.5 PASS |
| depends_on / blocks | `TASK-632`, `TASK-643` / blocks xác nhận AC-S21-19 cho tranche A/B/C (`TASK-634/635/636`) |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-081_dev_tranche_a_typed.md`, `00_HANDOFF-S21-071_dev_tranche_b_typed.md`, `00_HANDOFF-S21-072_dev_tranche_c_typed.md`; evidence `S21-070_*`, `S21-071_*`, `S21-072_*`; `TR-S21-001` 3.0 §5 F-12 / AC-S21-19; `REV-S21-003` 1.5 PASS |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
Thực thi runtime path thật bằng `EntityManager.createQuery(JPQL)`/Panache trên `@Entity` cho 9 plugin (đảo ADR 1.4 option (a) → (b)), bỏ hoàn toàn `createNativeQuery`/SQL-builder/string identifier cho data access; chạy live PU PoC 2×2 interleave (`TenantContextBridge.withTenant` + `SET LOCAL search_path` JTA, cross-tenant/DDL denial, restore `finally`).

## Kết quả / kiểm chứng
- 9/9 plugin typed `@Entity` + `EntityManager`/Panache; grep data-access string = 0; `createNativeQuery` = 0.
- 241 typed tests PASS (tranche A 20 + tranche B 52 + tranche C 169) trên PostgreSQL thật; live PU PoC V-S21-98/99 PASS; V-S21-100 contract restoration 22/22 PASS.
- QA chốt AC-S21-19 **Pass** trong `TR-S21-001` 3.0; REV-S21-003 1.5 PASS.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; đối chiếu handoff/evidence → Done | `HANDOFF-S21-081/071/072`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
