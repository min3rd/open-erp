# FEAT-59: Shared micro-frontend runtime có kiểm soát phiên bản và Open Shadow DOM

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-59` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Micro-frontend architecture |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; runtime 12/12, Light DOM rollback giữ route/data, 0 reload/console (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (frontend/shared) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G5; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-17`, `AC-S19-18`, `AC-S19-19` |
| **Depends on** | Tranche 2 QA Pass; quyết định breaking change runtime tại `CONF-S19-001` |
| **Blocks** | `TASK-566`, `TASK-567`; giảm bundle và rò rỉ CSS |

## 1. Mục tiêu

Cho các plugin cùng major dùng chung một Angular runtime singleton có kiểm soát phiên bản, đồng thời chuyển host sang Open Shadow DOM và theme bằng CSS Variables để cô lập style.

## 2. Phạm vi

- Shared scope Module Federation: singleton cho `@angular/*`, RxJS, shared UI; `requiredVersion`/`strictVersion` theo major.
- Version negotiation, fallback và cảnh báo khi plugin lệch major.
- Open Shadow DOM cho host, bridge theme token/CSS variables, slot/event/route.
- Tương thích plugin hiện hữu; lộ trình migrate theo major.

## 3. Không thuộc phạm vi

- Viết lại toàn bộ plugin UI.
- Thay đổi design token/theme hiện hữu ngoài cơ chế phân phối.
- Playwright E2E (thuộc `FEAT-64`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-566](./TASK-566_versioned_shared_singleton_runtime.md) | Shared singleton runtime + version negotiation | To Do |
| [TASK-567](./TASK-567_open_shadow_dom_css_variables.md) | Open Shadow DOM host + CSS variables theme bridge | To Do |

## 5. Tiêu chí hoàn thành

- [ ] Plugin cùng major không tải lặp Angular runtime; bundle giảm có số đo.
- [ ] Lệch major bị phát hiện và có thông báo/fallback, không crash im lặng.
- [ ] Style plugin không rò rỉ ra host và ngược lại; theme đổi qua CSS variables.
- [ ] Route/event/i18n/tenant context vẫn hoạt động trong Shadow DOM.
- [ ] QA dual-mode Web/Mobile không hồi quy; 0 `console.error`.

## 6. Rủi ro

- Shadow DOM có thể phá selector/portal/overlay hiện hữu.
- Shared singleton sai version gây lỗi khó chẩn đoán.
- Đây là thay đổi breaking với plugin runtime; cần Chủ dự án duyệt lộ trình.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
