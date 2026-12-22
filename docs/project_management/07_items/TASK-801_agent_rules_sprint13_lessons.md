# [TASK-801] PM — Cập nhật rule agents phòng ngừa lỗi Sprint 13 (docs/rules-only, sau đóng Sprint)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | TASK-801 / Task quy trình toàn cục sau đóng Sprint (không mở lại Sprint 13) / Owner-directed 2026-12-22 |
| Severity / trạng thái | **Medium** / **Done** — PR #177 đã merge vào `develop` (`2df114d8`, 2026-12-22); docs/rules-only, PM Self-reviewed; không thay QA/khách hàng |
| Owner/agent / reviewer | `sdlc-pm` / Owner/reviewer PR |
| Cập nhật / input version | 2026-12-22 / [sprint_review.md](../../sprints/sprint_13_plugin_inventory/09_review/sprint_review.md) 0.3 · `TR-S13-001` 8.11 §30 · `REV-S13-009/010/011` 1.1 |
| depends_on / blocks | depends: chỉ thị Chủ dự án 2026-12-22 *"để tránh các lỗi đã gặp ở sprint 13 thì thêm vào rule cho các agent tránh và tạo PR đi nhé"* · không blocks Sprint 13 đã Closed |

## 1. Mục tiêu & phạm vi

Hệ thống hóa bài học Sprint 13 (BUG-781..809, follow-up 1–5B) thành quy tắc phòng ngừa ngắn gọn, đo được, đặt đúng file agent; tránh lặp lại nội dung đã có bằng tham chiếu chéo. Thực hiện trên nhánh mới từ `origin/develop`; **chỉ sửa docs/rules** — không sửa code, DB, TR, evidence, không mở lại Sprint 13/PR #176 đã merge.

## 2. Kết quả cập nhật rule

- [AGENTS.md](../../../AGENTS.md): thêm mục bài học Sprint 13 + điều cấm 36–44 (static cache/deploy; header/copy; shared UI/alignment/scroll; context continuity/route alias; URL state/stable ID; API↔UI contract/test thật; QA evidence/warm-cache/regression; closure/PR; bàn giao khi bị ngắt).
- [core_sdlc.md](../../../.agents/rules/core_sdlc.md): bổ sung NFR vào Definition of Ready, đối soát item/severity trước closure, evidence/QA, Ready for Closure ≠ Closed, và §5 **Sprint 13 Lessons Learned — Recurring Defect Prevention (2026-12-22)**.
- [agent_developer.md](../../../.agents/rules/agent_developer.md): route entry alias/history; shared UI & layout invariant; context continuity store; rebuild/redeploy + verify served==local; DTO JSON naming; đủ integration test PostgreSQL/Redis thật cho mọi endpoint list/detail; enum/filter 200/400; deploy handoff & trạng thái khi bị ngắt.
- [agent_qa.md](../../../.agents/rules/agent_qa.md): kiểm chứng API contract thực; evidence mới 100%/cross-dir md5 0; test fresh + warm/persistent + old-cache; checklist pre-flight served==local; checklist API contract; checklist route/alias; regression vùng bị chạm; không Pass Not Run/Blocked; đo DOM/bounding box/network/header thật.
- [agent_pm.md](../../../.agents/rules/agent_pm.md): đối soát item/severity/stale status; rollover Medium/Low có owner/đích; Ready for Closure ≠ Closed + Owner acceptance + PR merge/trạng thái; delivery/PR verify remote==local/working tree sạch; bàn giao khi phiên bị ngắt; rule update sau đóng Sprint không mở lại Sprint.
- [agent_ba.md](../../../.agents/rules/agent_ba.md): §5 non-functional AC upfront (static/cache, header/copy, alignment/mobile, context/route alias, URL state/stable ID, API contract, viewport matrix).
- [agent_architect.md](../../../.agents/rules/agent_architect.md): §2.9 non-functional design checkpoints (cache/static, UI/shared/ID, context/route, API contract, viewport matrix).
- [api_standards.md](../../../.agents/rules/api_standards.md): §6 API↔UI Contract & Backend Robustness (JSON naming, endpoint list/detail test thật, enum filter 200/400, UI contract dữ liệu thật).
- [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md): phạm vi URL-driven toàn hệ thống + route alias; footer trọn trái–phải; ID refactor/drawer nhiều ngữ cảnh; bảo toàn header actions; mobile filter gọn; drawer mobile; key format `openerp.ctx.v1.<module>.<tenantId>.<userId>` ≤2048 byte; entry alias replace/1 request/Back.
- [documentation_standards.md](../../../.agents/rules/documentation_standards.md): TASK quy trình sau đóng Sprint (ID kế tiếp, ngoài pack đã đóng); §8 đối soát item/severity/trạng thái khi review/closure.
- [agent_collaboration.md](../../../.agents/rules/agent_collaboration.md): bàn giao khi bị ngắt (branch/HEAD/PR, file, lệnh, việc tiếp); cập nhật quy trình sau đóng Sprint dùng nhánh mới + PR mới, không force-push/tự merge.
- [sdlc_process.md](../../../.agents/rules/sdlc_process.md): dẫn chiếu điều cấm 36–44 AGENTS.md và checklist core_sdlc §5.
- `docs/project_management/{work_log,changelog,task_board}.md`: ghi nhận cập nhật rule (Owner-directed 2026-12-22) và TASK-801.

## 3. Kiểm chứng & bàn giao

- Docs/rules-only: không sửa code/DB/TR/evidence Sprint 13; không chạy lại QA/rebuild.
- Kiểm chứng: `check-docs.mjs` cho Sprint 13 + guide + rules/project_management EXIT 0; `git diff --check` sạch; secret scan 0.
- Nhánh mới từ `origin/develop`; commit docs-only; push không force; tạo PR mới base `develop` (không sửa PR #176 đã merge). PM Self-reviewed; chờ Owner/reviewer review PR.

## 4. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo task quy trình toàn cục sau đóng Sprint 13; cập nhật 11 file rule/AGENTS + logs; docs/rules-only; commit + PR mới base `develop` | **In Review** (PR chờ review/merge) |
| 1.1 | 2026-12-22 | `sdlc-pm` | Đối soát trạng thái sau khi PR #177 được merge vào `origin/develop` tại `2df114d8`; xác nhận 16 file docs/rules đã nằm trên develop; giữ lịch sử 1.0 | **Done** — PR #177 merged (docs/rules-only; PM Self-reviewed) |
