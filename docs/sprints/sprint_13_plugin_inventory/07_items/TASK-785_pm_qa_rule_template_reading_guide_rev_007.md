# [TASK-785] PM — Rule QA bắt buộc tài khoản/dữ liệu test đầu TR, cập nhật template, reading guide, REV-S13-007

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-785 / Task PM (docs/rules/gate) / Sprint 13 — follow-up 2026-12-21 |
| Severity / trạng thái | **High** (quy trình QA cho mọi TR canonical) / **Done — Verified (Self-reviewed)** — rule/template/reading guide/REV-S13-007/work log/task board/changelog cập nhật; `check-docs` 0 lỗi; khách hàng/reviewer Pending |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.2 |
| depends_on / blocks / parent | depends: `TASK-784` (TR 8.2), `BUG-781` (Dev/QA status) · parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Phạm vi

- `.agents/rules/agent_qa.md`: bổ sung bắt buộc mục **Tài khoản test và dữ liệu test** ở đầu mọi TR canonical (ngay sau metadata, trước tóm tắt/verdict) trong §2.3 + checklist §2.6; quy tắc an toàn không ghi JWT/refresh token/hash/mật khẩu DB (ngoại lệ Owner-directed QA local phải cảnh báo repo public/chỉ local).
- `docs/system/templates/TEST_REPORT_TEMPLATE.md`: thêm `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` sau metadata/trước `## 1` với bảng mẫu hợp lệ.
- `00_READING_GUIDE.md`: cập nhật trạng thái/phiên bản, danh mục ID reservation (`BUG-781`, `TASK-784..786`, `REV-S13-007`, handoff follow-up), bổ sung mục follow-up 2026-12-21.
- `09_review/07_REV-S13-007_inventory_followup_gate.md` 1.0: gate follow-up (docs/rule Done; `BUG-781` Fixed — browser retest Blocked/Pending môi trường; khách hàng/reviewer Pending).
- `docs/project_management/{task_board,work_log,changelog}.md`: ghi nhận đợt follow-up; chạy `check-docs.mjs`.

## 2. Acceptance Criteria

- Rule + template nêu rõ vị trí mục đầu TR, trường tối thiểu, định dạng bảng, quy tắc an toàn; checklist §2.6 có ô kiểm bắt buộc.
- Reading guide + REV-S13-007 phản ánh đúng trạng thái thật, không đóng khống `BUG-781`/không ký thay khách hàng.
- `check-docs` 0 lỗi; kết quả ghi trong REV/work log.

## 3. Kết quả thực hiện (2026-12-21)

- **Rule `.agents/rules/agent_qa.md`:** §2.3 bổ sung mục 2 bắt buộc **Tài khoản test và dữ liệu test** ở đầu TR (`## 0` ngay sau metadata/trước §1 tóm tắt/verdict) với môi trường/URL/tenant, bảng tài khoản (email/username, mật khẩu hoặc nguồn cấp credential, role, permission chính, xác nhận đăng nhập), fixture/dữ liệu test + cách seed lại, quy tắc an toàn không JWT/refresh token/hash/mật khẩu DB (ngoại lệ Owner-directed QA local phải cảnh báo repo public/chỉ local), yêu cầu bảng markdown hợp lệ; §2.6 bổ sung ô checklist kiểm trước khi bàn giao TR.
- **Template `docs/system/templates/TEST_REPORT_TEMPLATE.md`:** thêm `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` (0.1 môi trường, 0.2 bảng tài khoản, 0.3 fixture/dữ liệu + cách seed lại) trước `## 1`, giữ nguyên số mục §1–§10 và liên kết cũ.
- **Reading guide `00_READING_GUIDE.md` 3.3 + §12:** trạng thái/phiên bản, document map `TR 8.2`/`REV-S13-006/007`, reservation follow-up (`BUG-781`, `TASK-784..786`, `REV-S13-007`, handoff follow-up), nguyên văn yêu cầu 2026-12-21, phân loại/ID, kết quả, gate, delivery, giới hạn.
- **`09_review/07_REV-S13-007_inventory_followup_gate.md` 1.0:** rà rule/template/TR 8.2/BUG-781 build-static; quyết định follow-up PASS phạm vi tài liệu/rule (Owner-directed); `BUG-781` Fixed — QA browser retest Blocked môi trường (không Verified/Done); khách hàng/reviewer Pending.
- **Project management:** cập nhật `task_board.md`, `work_log.md`, `changelog.md`; `TASK-784` Done — Verified (PM gate); `BUG-780`/`TASK-787..790`/`REFACTOR-32..35` giữ Reserved.
- **Kiểm chứng:** `check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` — số liệu thật ghi tại `REV-S13-007` §6; secret scan 0 secret mới (ngoại lệ Owner-directed §0/§17); không đổi code ngoài `BUG-781`; không tạo approval sản phẩm.
