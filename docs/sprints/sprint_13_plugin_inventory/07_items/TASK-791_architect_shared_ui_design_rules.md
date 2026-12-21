# [TASK-791] Architect — Thiết kế dùng chung Screen Header / Information Copy / Filter Toolbar / Form Layout + rules (`BUG-790..793`, DES-UI-S13-004)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-791 / Task Architect (Bước 06, follow-up 4) / Sprint 13 — 2026-12-21 |
| Severity / trạng thái | **High** (theo `BUG-790..793`) / **Done — Verified (Self-reviewed)** — DES-UI-S13-004 0.1 + rules §9–§12; PM gate/QA Pending |
| Owner/agent / reviewer | `sdlc-architect` / PM gate follow-up 4 Pending; QA chưa kiểm chứng |
| Cập nhật / input version | 2026-12-21 / [HANDOFF-S13-FOLLOWUP4-ARCH](./00_HANDOFF-S13-FOLLOWUP4-ARCH.md) 0.1 · BUG-790..793 0.1 |
| depends_on / blocks | blocks: Dev follow-up 4 (`TASK-792`) + QA (`TASK-793`) |

## 1. Phạm vi

Lập thiết kế dùng chung [DES-UI-S13-004](../06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) 0.1 (component contract, migration matrix, ID mapping, QA criteria) + cập nhật `.agents/rules/ui_ux_standards.md` §9 Screen Header, §10 Information Copy, §11 Filter & Toolbar, §12 Form Layout + `agent_ba.md`/`documentation_standards.md` copy rule. Chỉ docs/rules/design; không sửa code/TR/rule QA.

## 2. Kết quả

- Đã tạo DES-UI-S13-004 0.1 (728 dòng; Draft — Proposed; chưa Approved) và bổ sung rule §9–§12 + Information Copy Rule vào BA/docs standards.
- Ghi chú kiểm chứng: `check-docs` PM/QA chạy lại sau toàn bộ docs; việc QA kiểm chứng component thuộc `TASK-793`; không claim QA/khách hàng phê duyệt.
