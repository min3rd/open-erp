# [BUG-800] Employee drawer: 4 tab section (Hồ sơ/Phân công/Hợp đồng/Tài liệu) không có `id` ổn định

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-800 / Bug UI stable ID (employee drawer tabs) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (mở employee drawer/tabs theo D, HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` gắn `id` |
| AC / flow / mức | Stable Element ID Invariant (`<module>-<screen>-<element>` — ui_ux_standards §8, AGENTS.md điều 35; phần tử phụ → Medium/Low) · **Medium** (script QA không chọn được tab bằng `#id`, phải dùng text/nth; không chặn luồng chính) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · baseline `bbd53771` + working tree follow-up 4 |
| depends_on / blocks / parent | liên quan `BUG-797` (cùng drawer employee); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng

- Mở drawer "SỬA NHÂN VIÊN" (`#employee-list-row-edit-526cec43-72a4-44f7-82bc-c5615080af19`): 4 nút tab trong `<nav>` (`Hồ sơ`, `Phân công`, `Hợp đồng`, `Tài liệu`) đều **không có `id`** (`document.getElementById` = null; DOM attrs không có `id`).
- Nguồn: `plugins/employee/web/src/app/employee-screen.component.html` dòng 884-895 — nút tab `@for (section of drawerSections)` chỉ có class + `(click)="selectDrawerSection(section.key)"`, không bind `[attr.id]`.
- QA phải dùng Playwright `#employee-drawer nav button` + `nth(i)` thay vì `#id`; script automation theo chuẩn `#id` không chọn được tab.

## 2. Kết quả mong đợi

- Mỗi nút tab có `id` ổn định duy nhất theo khuôn mẫu `#employee-drawer-tab-<key>` (ví dụ `employee-drawer-tab-profile`, `employee-drawer-tab-assignments`, `employee-drawer-tab-contracts`, `employee-drawer-tab-documents`), giữ nguyên hành vi/aria hiện có.

## 3. Bước tái hiện & evidence

1. Admin → `/settings/apps/employee` → mở drawer sửa nhân viên `526cec43-72a4-44f7-82bc-c5615080af19`.
2. Kiểm DOM `<nav>` trong `#employee-drawer`: 4 `button` không có `id`.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/d-extra.json` (`employee-tabs-*`: `navButtons` 4 phần tử `id: null`), ảnh `f03-forms-d/extra/1440x1000/employee-drawer-documents.png` (4 tab hiển thị, không có ID ổn định để trỏ).

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Sửa:** thêm `[attr.id]="'employee-drawer-tab-' + section.key"` cho 4 nút tab trong `plugins/employee/web/src/app/employee-screen.component.html`; giữ nguyên aria/hành vi click và nhãn i18n.
- **Kiểm chứng thực tế (shadow-aware Playwright):** tồn tại `employee-drawer-tab-profile`, `employee-drawer-tab-assignments`, `employee-drawer-tab-contracts`, `employee-drawer-tab-documents`; `duplicateIds=[]`; click tab Tài liệu hoạt động, 0 lỗi mới (chỉ còn 404 `/api/v1/employee/me` baseline).

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `employee`; `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/d-extra.json` `employee-tabs-*`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/1440x1000/797-800-employee-drawer-{profile,assignments,contracts,documents}.png`, `390x844/797-employee-drawer-documents.png`):** drawer `#employee-drawer` có đủ 4 tab với stable ID `employee-drawer-tab-profile`, `employee-drawer-tab-assignments`, `employee-drawer-tab-contracts`, `employee-drawer-tab-documents`; mỗi tab `present=true`, click được bằng `#id` tại 1440×1000 và 390×844; `duplicateIds=[]`; tab Tài liệu có ID ổn định, empty state, GET documents 200.
- **Kết luận:** `BUG-800` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
