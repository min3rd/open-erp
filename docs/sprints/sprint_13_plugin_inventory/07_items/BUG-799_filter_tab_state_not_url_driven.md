# [BUG-799] Filter/tab state không đồng bộ URL: Employee/Workflow/Form search và Organization/Workflow/Form tabs mất trạng thái khi F5/Back/Forward

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-799 / Bug UI/UX route-driven state (module screens) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Open — backlog Medium** (owner `sdlc-developer`, đích **follow-up 6/backlog**; pre-existing baseline; không thuộc scope follow-up 4/5 — xem §4; rollover tại `09_review/sprint_review.md`) |
| Reporter / owner-agent | `sdlc-qa` (đo C "URL-driven F5/Back/Forward", HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` đồng bộ query param |
| AC / flow / mức | AGENTS.md điều 31 + DES-UI-S13-004 §5.3 (C): filter/search/tab phải đồng bộ 2 chiều lên URL, F5/Back/Forward khôi phục trạng thái · **Medium** (mất bộ lọc/tab khi F5 hoặc Back/Forward; baseline pre-existing, không chặn luồng chính) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · baseline `bbd53771` + working tree follow-up 4 |
| depends_on / blocks / parent | quan sát thấy khi QA C; Dev xác nhận baseline; parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (đo thực tế 1440×1000, admin)

- **Search không lên URL, F5 xoá giá trị:**
  - `/settings/apps/employee` nhập `QA4` vào `#employee-list-search` → URL vẫn `/settings/apps/employee`; F5 → value `""`.
  - `/settings/apps/workflow` nhập `QA` vào `#workflow-screen-inp-1` → URL không đổi; F5 → `""`.
  - `/settings/apps/form` nhập `QA` vào `#form-screen-inp-1` → URL không đổi; F5 → `""`.
- **Tab không lên URL, F5 reset tab:**
  - Organization: bấm `#organization-org-screen-tab-members` (tab active đổi) → URL vẫn `/settings/apps/org-structure`; F5 → quay lại tab Cơ cấu (members không active).
  - Workflow: bấm `#workflow-screen-tab-flows` (toolbar `#workflow-screen-flows-filters` hiện) → URL vẫn `/settings/apps/workflow`; F5 → quay lại Inbox (`flowsTb=0`, `inboxTb=1`).
  - Form: tab `#form-screen-tab-builder` bị disable khi chưa chọn biểu mẫu; sau khi mở biểu mẫu (`#form-screen-btn-open-…`), chuyển sang builder nhưng URL vẫn `/settings/apps/form`; F5 mất tab builder.
- **Đối chứng đạt (không thuộc bug):** inventory filters (`q`,`status`), inventory drawer deep link, core roles (`q`), core modules (`q`), attendance tabs (`/requests?tab=requests`), document-template tabs (`/outputs`) đều URL-driven, F5/Back/Forward khôi phục đúng.

## 2. Kết quả mong đợi

- Search/tab trên các màn trên ghi nhận vào query param (ví dụ `?q=`, `?tab=`) như inventory/core/attendance/document-template; F5/Back/Forward khôi phục filter/tab và kết quả; giữ stable ID hiện có.

## 3. Bước tái hiện & evidence

1. Lần lượt mở 3 màn → nhập search → quan sát URL; F5 → giá trị bị xoá.
2. Organization/Workflow/Form → bấm tab → quan sát URL không đổi; F5 → tab reset.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/route-state.json` (cases `employee_search`, `workflow_search`, `form_search`, `org_tabs`, `workflow_tabs`, `form_tabs`), `data/route-state-verify.json` (re-verify bằng Playwright locator xuyên shadow DOM); ảnh `f02-filters-c/state/01-inventory-filters-active.png` (đối chứng URL-driven đạt của inventory).

## 4. Trạng thái 4C (2026-12-21) — giữ Open — backlog Medium

- **Quyết định theo handoff 4C §2.12:** giữ **backlog Medium**, owner `sdlc-developer`, đích **follow-up 5 / xử lý sau** (liên quan DES context continuity P2); không mở scope lớn trong đợt 4C.
- **Lý do:** lỗi pre-existing baseline (search Employee/Workflow/Form + tab Organization/Workflow/Form chưa đồng bộ URL); cần bổ sung route state riêng cho từng module, không nằm trong phạm vi 4C (BUG-790/792/793/794/795/796/797/798/800/801/802).
- **Code:** không thay đổi cho BUG-799 đợt này; giữ nguyên evidence QA 8.7 (`data/route-state.json`, `data/route-state-verify.json`).

## 5. QA retest 8.8 (2026-12-21) — **giữ Open — backlog Medium**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Regression route-state (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/route-state.json`, `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/route-state-verify.json`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f02-filters-c/state/01-inventory-filters-active.png`):** các control đã URL-driven vẫn Pass — inventory filters `?q=QA4&status=ACTIVE` F5 giữ + Back/Forward, inventory drawer F5 `?drawer=warehouse&id=...`, core roles `?q=QA4` F5/Back, core modules `?q=inventory`, attendance tabs `?tab=requests&page=0&size=100`, doctpl tabs, catalog search `?q=QA`.
- **Còn lại (pre-existing, ngoài scope 4C — giữ backlog Medium):** Employee/Workflow/Form search và Organization/Workflow/Form tab vẫn **không** URL-driven (fill search không lên URL, F5 mất giá trị/tab về mặc định) — ảnh hưởng như 8.7, chưa có thay đổi trong follow-up 4C.
- **Kết luận:** `BUG-799` **giữ Open — backlog Medium** (owner `sdlc-developer`, đích follow-up sau); không chặn gate 8.8.
