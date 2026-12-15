# TASK-615 — Áp dụng AGENTS #24/agent_architect §2.7 sau duyệt

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-615 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — rule amendment #24/§2.7 có nguồn duyệt; ADR-S21-004 §9 supersede theo chỉ thị 2026-12-14; AC-S21-15 Pass |
| Owner/agent / reviewer | `sdlc-pm` (sau duyệt) / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | Người dùng duyệt ADR-S21-003; TASK-609/611 / Sprint DoD / FEAT-74 |
| Write scope / baseline | `AGENTS.md` (#24), `.agents/rules/agent_architect.md` §2.7, docs liên quan / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Chỉ sửa rule đúng phạm vi ADR-S21-003 được người dùng duyệt; giữ lịch sử/nguồn; không mở quyền tenant trái CONF.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-15 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Bằng chứng thực hiện (2026-12-08)

- **Nguồn duyệt:** người dùng dự án duyệt nguyên văn mục 2.4.2/2.4.3 ADR-S21-003 trong phiên làm việc chính, ngày 2026-12-08; PM ghi nhận.
- **Đã sửa:** `AGENTS.md` điều cấm #24; `.agents/rules/agent_architect.md` §2.7 — đúng text, không thêm/bớt nghĩa.
- **ADR:** `ADR-S21-003` 0.9 `Accepted/Approved`, §2.4.4 nguồn duyệt/hiệu lực.
- **Kiểm tra:** `check-docs` exit 0 sau cập nhật.

## 4. Các thao tác

- [ ] Đối chiếu ADR-003 với rule hiện hành; xác nhận nguồn duyệt/ngày.
- [ ] Sửa tối thiểu #24 + §2.7; không đổi cô lập tenant.
- [ ] check-docs; nếu chưa duyệt giữ Blocked.

## 5. Tiêu chí và kiểm chứng

- [ ] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [ ] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI.
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build/test/script theo mục 3 | Not Run | Chưa có |

## 6. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | **Done:** người dùng duyệt rule #24/§2.7; PM cập nhật `AGENTS.md`/`agent_architect.md` đúng text; ADR-S21-003 0.9 Accepted; `check-docs` | Người dùng duyệt qua PM 2026-12-08; ADR 0.9; TASK-615 |
