# [TASK-803] PM — Cập nhật `.claude/agents/sdlc-architect.md` & `sdlc-developer.md` sang Modular Monolith (F-19, docs/rules-only)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | `TASK-803` / Task quy trình toàn cục (F-19 follow-up `TASK-801`) / `.claude/agents/**` + item này |
| Severity / trạng thái | **Medium** / **In Review** — PR docs-only base `develop` chờ review/merge (PM Self-reviewed; không thay QA/khách hàng) |
| Owner/agent / reviewer | `sdlc-pm` / Owner/reviewer PR |
| Ngày / input version | 2026-12-22 / `TASK-801` (PR #177 merged `2df114d8`); review Sprint 14 `REV-S14-001` 1.0 finding F-19 |
| depends_on / blocks | depends: `AGENTS.md` #24 + ADR-S22-001 + Sprint 14 review / không blocks Sprint 14 — tách riêng khỏi PR #178 |

## 1. Mục tiêu & phạm vi

Khắc phục finding **F-19** của review Sprint 14: `.claude/agents/sdlc-architect.md:30` và `.claude/agents/sdlc-developer.md:19` còn hướng dẫn giao tiếp liên module theo mô hình cũ (giao thức/hàng đợi ngoài), trái Modular Monolith SME (`AGENTS.md` điều cấm #24, ADR-S22-001). Cập nhật định nghĩa agent sang in-process CDI `api/` + `ModuleEventPublisher`/`module_outbox_events`, cấm REST/giao thức/hàng đợi nội bộ và import internal module khác; đồng thời bỏ từ ngữ "plugin" trong các dòng liên quan.

- **Không sửa:** `AGENTS.md`, `.agents/rules/**` (đã cập nhật ở PR #177/`2df114d8`), code, tests, docs Sprint 14.
- **Tách riêng:** không trộn vào PR #178 (Sprint 14 rework); PR #177 đã merge/closed nên không thể commit bổ sung trực tiếp, dùng nhánh/PR mới.

## 2. Thay đổi

- `.claude/agents/sdlc-architect.md`: đổi "Core/Plugin" → "Core/module in-process"; yêu cầu module đăng ký `ModuleRegistry` + `@RegisterEntity`; thay quy tắc giao tiếp cũ bằng CDI `api/`/outbox in-process (idempotent `event_id`), cấm REST/giao thức/hàng đợi nội bộ và import internal module khác (AGENTS #24).
- `.claude/agents/sdlc-developer.md`: thay hướng dẫn cũ trong quy tắc Backend Quarkus bằng CDI `api/` + `ModuleEventPublisher`/`module_outbox_events`, `pageThrough` liên module, cấm REST/giao thức/hàng đợi nội bộ/import internal.

## 3. Kiểm chứng & bàn giao

- Docs-only: không sửa code/DB/TR/evidence/rules/AGENTS.
- `git diff --check` sạch; secret scan 0; `check-docs.mjs docs/project_management/07_items/TASK-803_agent_defs_modular_monolith.md` EXIT 0.
- Nhánh mới từ `origin/develop` `2df114d8`; commit docs-only; push không force; PR mới base `develop`. PM Self-reviewed; chờ Owner/reviewer review PR.

## 4. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Cập nhật 2 file `.claude/agents` theo F-19/AGENTS #24; PR riêng base `develop` | **In Review** (PR chờ review/merge) |
