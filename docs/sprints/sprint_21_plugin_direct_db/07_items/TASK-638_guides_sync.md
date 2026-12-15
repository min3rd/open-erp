# TASK-638 — Cập nhật developer/deployment/user guide theo scope mở lại

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-638 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / Medium (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — guides (user N/A có lý do, deployment, developer, create_new_plugin) đồng bộ scope mở lại; HANDOFF-S21-063; check-docs 0; AC-S21-15 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-15); `ADR-S21-004` 1.2 §9.1–9.3; `DES-API` 1.7; guides hiện hành `plugin_db_direct_access_guide.md`, `plugin_db_direct_access_deployment_guide.md`, `plugin_manager_infrastructure_guide.md`, `create_new_plugin_guide.md` |
| depends_on / blocks | Code xong (`REFACTOR-10`, `TASK-631…637`) / blocks QA AC-S21-15, PM DoD |
| Lưu ý | `AGENTS.md` #24 + `agent_architect.md` §2.7 + `agent_developer.md` §35 do **PM** áp từ ADR §9.1–9.3 (có nguồn/ngày/baseline), KHÔNG phải Developer — item này chỉ sửa guides dưới `docs/06_user_guides/`, `docs/07_deployment_guides/`, `docs/08_developer_guides/` |

## Mục tiêu / AC
Sửa guide để phản ánh: cross-plugin data gRPC/Kafka (không còn REST proxy), Entity/Repository typed thay SQL/string descriptor, primary/replica fail-closed, schema resolver `(tenant,plugin)`, proto canonical, allowlist control-plane, scale-out. Thêm ví dụ lệnh thật, dẫn code/config, ghi residual/rủi ro. Không hardcode secret/URL; i18n/Stable ID/Zero-Emoji nếu có UI. User guide: ghi N/A nếu không phát sinh UI (theo DES-UI 0.9.1) nhưng phải có lý do.

## Write scope (chỉ)
`docs/06_user_guides/**`, `docs/07_deployment_guides/**`, `docs/08_developer_guides/**` (file liên quan plugin DB access). KHÔNG sửa rules/AGENTS.md/Sprint-Pack/07_items/08_testing.

## Output
Guides đồng bộ, `check-docs` 0 error, danh mục file đã sửa.

## Kiểm chứng
`node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <guides>` = 0 error; link/anchor resolve; ví dụ lệnh khớp code thật.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
