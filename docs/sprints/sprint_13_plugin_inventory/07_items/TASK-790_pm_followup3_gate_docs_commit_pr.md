# [TASK-790] PM — Gate follow-up 3 (static cache `BUG-789`), cập nhật guides/rules/logs/REV-S13-009, check-docs, commit/push/PR #176

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-790 / Task PM gate/docs/delivery follow-up 3 / Sprint 13 — follow-up 3 (2026-12-21) |
| Severity / trạng thái | **High** (theo chỉ thị Chủ dự án 2026-12-21 — static cache) / **In Progress** |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-21 / [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) · [TR-S13-001 8.6](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [READ-S13-001](../00_READING_GUIDE.md) 3.6 |
| depends_on / blocks / parent | depends: `BUG-789` + `TASK-789` (QA retest TR 8.6) · parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Phạm vi

- Lập `09_review/09_REV-S13-009_static_cache_gate.md` sau QA retest: đối soát `BUG-789`, nginx/build/loader, header thật, warm-cache, TR 8.6/evidence, rules/docs, secret/scope; gate trung thực; không ký thay khách hàng.
- Cập nhật deployment guide (mục static cache/nginx/cache-bust/hard refresh), developer guide (mục follow-up 3), user guide (ghi chú hard refresh 1 lần + trạng thái follow-up 3), rules `agent_qa.md`/`agent_developer.md` (QA/PM phối hợp), reading guide 3.6 + §14, work log/task board/changelog.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md`; secret/scope check; commit + push `feat/sprint-13-rework4-inventory` + cập nhật PR #176 (title/body) qua GitHub REST API (token `git credential fill`, không in log); commit docs delivery ghi SHA/push/PR.
- Không đổi code/backend/DB/API ngoài phần Dev đã sửa; không force-push/rewrite lịch sử; không in token/secret; giữ nguyên 8.5/7 bug Verified — Done (chỉ thêm 8.6 + `BUG-789`).

## 2. Acceptance Criteria

- REV-S13-009 PASS phạm vi follow-up 3 (Owner-directed; nếu QA còn Fail/Blocked không claim Done); `BUG-789` Verified — Done thật; header/warm-cache/evidence khớp; check-docs 0 lỗi; secret scan 0 secret mới.
- Guides/rules/logs/reading guide đồng bộ; commit message rõ nguyên nhân/sửa/QA/TR 8.6 + trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`; push EXIT 0; PR #176 head/title/body mới; working tree sạch; remote head == local HEAD; PR API head khớp.

## 3. Kết quả thực hiện

- (cập nhật sau Dev/QA)
