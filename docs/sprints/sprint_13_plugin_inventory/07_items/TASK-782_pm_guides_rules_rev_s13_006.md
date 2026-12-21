# [TASK-782] PM — Đồng bộ reading guide, rules, user/deployment/developer guides, REV-S13-006

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-782 / Task PM / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) |
| Severity / trạng thái | **High** / **Done — Verified (Self-reviewed)** — rule `ui_ux_standards.md`+`AGENTS.md`, user guide 3.1, deployment guide 0.5 §8, developer guide 0.4 §8, reading guide 3.2, `REV-S13-006` 1.0, `check-docs` 0 lỗi; khách hàng/reviewer Pending |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 3.0 |
| depends_on / blocks / parent | `TASK-781` / — / `FEAT-86` |

## 1. Phạm vi

- Cập nhật `00_READING_GUIDE.md` (trạng thái, danh mục ID, gate), `.agents/rules/ui_ux_standards.md` + AGENTS.md nếu cần (mặc định 100 bản ghi, footer/header cố định, lỗi form 1 nơi, spacing detail, hiển thị mã+tên).
- Cập nhật `docs/06_user_guides/sprint_13_inventory_user_guide.md`, `docs/07_deployment_guides/`, `docs/08_developer_guides/inventory_developer_guide.md` cho UI/tính năng mới (bản đồ + CSP/fallback offline, lưới vị trí, layout theo vai, phiên).
- Lập `09_review/06_REV-S13-006_*.md` sau QA; chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs`; ghi rõ gate đạt/chưa đạt, không ký thay khách hàng.
