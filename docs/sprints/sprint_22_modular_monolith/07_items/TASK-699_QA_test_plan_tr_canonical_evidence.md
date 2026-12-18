# TASK-699 — QA bước 08 — Test plan TP-S22-001, một TR-S22-001 canonical, evidence ảnh luồng end-to-end Desktop/Mobile, bug file riêng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-699 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-qa` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-01…10 (theo phạm vi QA) |
| depends_on / blocks | TASK-697 / REV-S22-001 |
| Write scope | `docs/sprints/sprint_22_modular_monolith/08_testing/**` (một TR canonical duy nhất), `scripts/qa/**` (script mới cho S22), bug files trong `07_items/` |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

QA bước 08 — Test plan TP-S22-001, một TR-S22-001 canonical, evidence ảnh luồng end-to-end Desktop/Mobile, bug file riêng

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-18 | QA bàn giao: TP-S22-001 1.1 + TR-S22-001 1.0 FAIL → retest 1.1 **PASS** (0 Critical/High; 15 bug Verified/Done; 2 Medium + 1 Low mở; AC-07 Blocked; 4 TC Blocked); 93 ảnh trong TR canonical; bug files `BUG-689…706`; script `scripts/qa/s22-*.mjs` | QA TR-S22-001 1.1; QA retest report |

## 4. Bàn giao QA (2026-12-18)

- **TR canonical duy nhất**: [TR-S22-001 1.1](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) (giữ lịch sử 1.0 FAIL); **TP**: [TP-S22-001 1.1](../08_testing/01_TP-S22-001_modular_monolith_test_plan.md).
- **Verdict QA 1.1**: PASS (12 flow Pass/0 Fail/4 Blocked; 17 TC Pass/0 Fail/4 Blocked; AC-S22-01…06,08,09,10 Pass; AC-S22-07 Blocked).
- **Bug**: 15 Verified/Done (`BUG-689…703`); 3 Open (`BUG-704` Medium, `BUG-705` Medium, `BUG-706` Low).
- **Evidence**: `08_testing/evidence/s22-qa-2026-12-17/` (54 ảnh 1.0) + `retest/` (39 ảnh + log) — toàn bộ nhúng inline trong TR; không secret.
- **Blocked/Not Run**: `sme:up`/4-container/`sme:doctor`/backup-restore/RAM; UI platform admin (`platform_super_admins=0`); user thiếu `core:module:manage`; attendance punch (baseline BUG-186); valid QR `dtv1` browser.
- **PM DoD**: xem [REV-S22-001 1.0](../09_review/01_REV-S22-001_modular_monolith_dod_review.md) — **NOT PASS chưa đủ điều kiện đóng Sprint** (AC-07 Blocked + 2 Medium/1 Low mở + assumptions/customer pending).

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
