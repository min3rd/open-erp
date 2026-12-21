# [TASK-788] PM — Gate follow-up 2, cập nhật reading guide/guides/REV-S13-008, check-docs, commit/push/PR #176

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-788 / Task PM (gate/docs/delivery) / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **High** (chỉ thị trực tiếp Chủ dự án "fix rồi commit và push đi") / **Done — Verified (Self-reviewed)** — gate `REV-S13-008` 1.1 PASS phạm vi follow-up 2 (Owner-directed; khách hàng/reviewer độc lập Pending); delivery ghi §4 |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.5 · [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) |
| depends_on / blocks / parent | depends: `BUG-782..787` + `TASK-787` (QA retest TR 8.5) + `BUG-786/787` · parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Phạm vi

- Lập `09_review/08_REV-S13-008_inventory_layout_footer_gate.md` 1.0 sau QA retest (cập nhật 1.1 sau delivery): đối soát `BUG-781/782/783/784/785`, TR 8.3→8.5, evidence, build/redeploy backend+web, map-config mới, secret/scope; quyết định gate đúng thực tế; không ký thay khách hàng.
- Cập nhật tài liệu theo đợt: `ADR-S13-008` addendum provider map mới (ArcGIS/Carto + Photon, bỏ mở OSM; giữ Leaflet same-origin/config env) — giao `sdlc-architect` cập nhật addendum hoặc PM ghi addendum nếu spec cho phép; `CONF-S13-005` addendum nguồn Owner-directed 2026-12-21 giữ nguyên AC (map Leaflet pick vị trí); deployment guide §8 (host/URL/CSP mới thay OSM), developer guide (breakpoint `md`, map provider, list query keys), user guide §3B mục 3 + §3B.11/§4.1 (viewport 768–1023px rail, viewport thấp, map chọn trực tiếp, read-only hint).
- Cập nhật `00_READING_GUIDE.md` (trạng thái, version 3.4, reservation `BUG-782/783/784/785`, `TASK-787/788`, `REV-S13-008`, handoff follow-up 2/2B, §13 follow-up 2), `docs/project_management/{changelog,work_log,task_board}.md`.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md`; secret/scope check; commit + push `feat/sprint-13-rework4-inventory` + cập nhật PR #176 (title/body qua GitHub REST API, token từ `git credential fill`, không in log) + commit docs ghi SHA nếu theo tiền lệ.
- Không đổi code/backend/DB/API; không force-push/rewrite lịch sử; không in token/JWT/password.

## 2. Acceptance Criteria

- REV-S13-008 ghi đúng trạng thái từng item (`BUG-781/782/783/784/785` Verified — Done nếu QA Pass thật; nếu còn lỗi không claim xong); guides/ADR/CONF addendum/reading guide/logs đồng bộ; check-docs 0 lỗi; secret scan 0 secret mới (ngoại lệ Owner-directed §0/§17).
- Commit message rõ nguyên nhân/sửa/QA/TR 8.5, trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`; push EXIT 0; PR #176 head sha khớp HEAD local, title/body mới; working tree sạch.

## 3. Kết quả thực hiện (2026-12-21)

- **Gate:** lập [REV-S13-008](../09_review/08_REV-S13-008_inventory_layout_footer_gate.md) 1.0 (cập nhật 1.1 sau delivery) **PASS phạm vi follow-up 2 (Owner-directed)** — `BUG-781..787` 7/7 Verified — Done, `BUG-788` Medium To Do backlog (OBS-8, có workaround/owner/đích), 0 Critical/High mở; khách hàng/reviewer độc lập Pending.
- **Tài liệu:** `ADR-S13-008` 0.2 (architect addendum A1), `CONF-S13-005` 0.2 (PM addendum giữ AC), deployment guide 0.6, developer guide 0.6, user guide 3.2 (18 ảnh `assets/sprint_13_inventory/f2/` copy từ `followup2-2026-12-21/`), reading guide 3.4→3.5 + §13, rules `ui_ux_standards.md` §7.3 + `agent_qa.md` §2.6 Scroll Reachability, `docs/project_management/{work_log,changelog,task_board}.md`, `TASK-788`, `BUG-788`.
- **QA/TR:** QA cập nhật `TR-S13-001` 8.3 → 8.4 → 8.5 (một TR canonical), `TP-S13-001` 5.4; 179 PNG mới (`followup2-2026-12-21/`: 157 ảnh 8.4 + 22 ảnh f08 bundle cuối; cross-dir md5 0); 7/7 bug Verified — Done; QA 8.5 §24/§22.9.
- **Check-docs/secret scan/commit/push/PR #176:** ghi tại `REV-S13-008` §6 + bản 1.1; commit `8e23f4185b345c1ed960521b77e00ae8ffaefaf2`, push `feat/sprint-13-rework4-inventory` `a68f7244..8e23f418` EXIT 0, PR #176 PATCH HTTP 200 (title/body mới, state open, base develop, head sha `8e23f418…`); `check-docs` 0 lỗi; secret scan 0 secret mới; không force-push/rewrite lịch sử; không in token/secret.

## 4. Delivery record (2026-12-21)

- **Commit:** `8e23f4185b345c1ed960521b77e00ae8ffaefaf2` — `fix(sprint-13)!: restore layout menu and footer visibility, in-app map picker, zero list reload on details, full-screen scroll (BUG-781..787)`, 250 files changed (+3501/-204), trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`; working tree sạch trước commit docs delivery.
- **Push:** `git push origin feat/sprint-13-rework4-inventory` → `a68f7244..8e23f418`, EXIT 0; không force-push/rewrite lịch sử.
- **PR #176:** `PATCH /repos/min3rd/open-erp/pulls/176` qua GitHub REST API (token lấy từ `git credential fill`, không in log/command line) → HTTP 200; title `feat(sprint-13): Rework 5 + follow-up 2 (7 bug Verified) — layout/footer, map Esri+Photon, zero reload, full scroll; TR 8.5`; body mới 6731 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`; state `open`, base `develop`, head ref `feat/sprint-13-rework4-inventory`, head sha `8e23f4185b345c1ed960521b77e00ae8ffaefaf2`; URL https://github.com/min3rd/open-erp/pull/176.
- **Đối chiếu:** `git ls-remote origin refs/heads/feat/sprint-13-rework4-inventory` = `8e23f418…` khớp commit delivery; commit docs delivery này ghi nhận SHA/push/PR theo tiền lệ dự án; sau push cuối, PM đối chiếu `git ls-remote` + API PR head sha khớp HEAD local (báo cáo phiên PM).
