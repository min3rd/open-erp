# [TASK-771] PM — User Guide 2.0, TEMPLATE (nếu cần) & gate DoD `REV-S13-005`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-771 / Task / Sprint 13 — Rework 4 (2026-12-18) — kế hoạch |
| Severity / trạng thái | **Medium** / **Done — Verified (Self-reviewed; Owner-directed; khách hàng/reviewer Pending)** — sau QA `TR-S13-001` 7.0 Pass: cập nhật `UG-S13-INV-001` lên **2.0** (10 luồng 4 vai V1–V4 + NEG, 81 ảnh chú thích đỏ tại `assets/sprint_13_inventory/r4/`, 11 ảnh mobile, §5 giới hạn), `TEMPLATE.md` **1.3** (checklist 23 mục), developer guide **0.3**, deployment guide **0.4**, lập `REV-S13-005` 1.0 **PASS phạm vi P0 Rework 4 (Owner-directed)**, cập nhật reading guide **2.4** + project management docs, đóng `FEAT-85`/`TASK-761..771`; khách hàng/reviewer độc lập **Pending** (PM không tự ký); không commit/push |
| Owner/agent / reviewer | `sdlc-pm` / Chủ dự án nghiệm thu (Pending — PM không tự ký) |
| Cập nhật / input version | 2026-12-18 / [READ-S13-001](../00_READING_GUIDE.md) **1.9** §10.9 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [00_HANDOFF-S13-REWORK4-DEV.md](./00_HANDOFF-S13-REWORK4-DEV.md) 0.1 · [00_HANDOFF-S13-REWORK4-QA.md](./00_HANDOFF-S13-REWORK4-QA.md) 0.1 · chờ TR canonical bản mới |
| depends_on / blocks / parent | **TASK-770** / — (closure gate) / [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Mục tiêu và scope

Cập nhật `docs/06_user_guides/sprint_13_inventory_user_guide.md` (`UG-S13-INV-001`) lên version mới (dự kiến 2.0) theo 4 vai/UI Rework 4 với ảnh thật từ TR canonical bản mới (giữ lịch sử 1.0–1.2); cập nhật `docs/06_user_guides/TEMPLATE.md` nếu cần rule mới (version mới); đối soát đồng bộ deployment/developer guide liên quan; lập `09_review/05_REV-S13-005_inventory_rework4_gate.md` kiểm DoD (0 Critical/High mở; một TR canonical; AC Pass có bằng chứng; Medium/Low còn lại có owner/đích; guide có ảnh; link/check-docs sạch; ghi rõ phần Pending của khách hàng/reviewer độc lập).

## 2. Các thao tác

- [ ] Cập nhật guide/TEMPLATE/deployment/developer docs liên quan; ghi rõ nguồn ảnh/version; không dùng ảnh cũ thay ảnh mới.
- [ ] Đối soát item/TR; lập `REV-S13-005` với quyết định thật (PASS/ NOT PASS) — không `Closed` khi còn Critical/High hoặc thiếu nghiệm thu.
- [ ] Cập nhật reading guide/task board/work log/changelog; chạy `check-docs.mjs`.
- [ ] Không tự ký khách hàng/reviewer độc lập; không commit/push nếu chưa có chỉ thị.

## 3. Tiêu chí và kiểm chứng

- [ ] Guide 2.0 có ảnh thật cho hành trình 4 vai + Desktop/Mobile theo TR mới; TEMPLATE đồng bộ.
- [ ] `REV-S13-005` ghi nguồn QA/TR/baseline, số item/AC thật, phần Pending rõ ràng.
- [ ] `check-docs.mjs` sạch; không còn link/ảnh gãy.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Guide 2.0 + `REV-S13-005` + `check-docs.mjs` | Not Run | Chưa có |

## 4. Bàn giao và lịch sử

Bàn giao PM → Chủ dự án xem xét/nghiệm thu (Pending). Ghi rõ giới hạn, phần chưa kiểm chứng, việc tiếp theo.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | PM lập kế hoạch item (To Do) | Yêu cầu Chủ dự án 2026-12-18 |
| 0.2 | 2026-12-18 | Sau gate DES `TASK-767` Accepted (Owner-directed): cập nhật input version/dependency (chờ `TASK-770`); vẫn `To Do`, chưa có TR canonical bản mới | `TASK-767` 0.4; `READ-S13-001` 1.8 §10.8 |
| 0.3 | 2026-12-18 | Sau PM gate Dev (Dev Deliverables Accepted — Ready for QA) và work order QA 0.1 Issued: giữ **To Do — chờ QA `TASK-770`**; chưa có TR canonical bản mới; không tự ký nghiệm thu khách hàng/reviewer | [00_HANDOFF-S13-REWORK4-QA.md](./00_HANDOFF-S13-REWORK4-QA.md) 0.1; `READ-S13-001` 1.9 §10.9 |
| 0.4 | 2026-12-18 | `sdlc-pm`: QA Lượt 4 `TR-S13-001` **5.0 Fail** (P0 10 Pass/10 Fail; P1 4 Not Run khung; 13 defect `BUG-731..743` Open) → PM gate QA **Not Accepted — Fail**, mở fix round 1 `FIX1` 0.1 (Dev BE→Web → QA retest 6.0); giữ **To Do — chờ QA retest đạt** (chưa có TR canonical bản mới); khách hàng/reviewer độc lập Pending | `TR-S13-001` 5.0; `00_HANDOFF-S13-REWORK4-FIX1.md` 0.1; `READ-S13-001` 2.0 §10.10 |
| 0.5 | 2026-12-19 | `sdlc-pm`: QA `TR-S13-001` 7.0 Pass → thực thi `TASK-771`: rà soát BA 4 vai + benchmark đầy đủ (không cần sửa); `UG-S13-INV-001` **2.0** (81 ảnh `r4/` từ `retest2/`, 10 luồng theo V1–V4 + NEG, mobile 11 ảnh, before/after, checklist 20/20); `TEMPLATE.md` **1.3**; developer guide 0.3; deployment guide 0.4; `REV-S13-005` 1.0 **PASS phạm vi P0 Rework 4 (Owner-directed; khách hàng/reviewer Pending)**; đóng `FEAT-85`, `TASK-761..771` đúng trạng thái thật; `check-docs` 0 lỗi; không commit/push | [REV-S13-005](../09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0; [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 2.0; [READ-S13-001](../00_READING_GUIDE.md) 2.4 §10.14 |
