# [REV-S13-001] Review & DoD Gate — Sprint 13 (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-001 / Sprint 13 — `sprint_13_plugin_inventory` / **Draft — Not Ready for Closure** / 0.1 |
| Cập nhật / owner / reviewer | 2026-12-15 / `sdlc-pm` / Reviewer độc lập `Pending` |
| Input / đọc trước / đọc tiếp | `CONF-S13-001` 1.0 APPROVED · `TR-S13-001` 1.1 Partial · `06_designs/01_TRACE-S13-001` 0.1 / reading guide §5–§6 / backlog tại §3 |

> Tài liệu này là quyết định **PM**, không phải nghiệm thu khách hàng. Không tự ghi `Closed`, không suy chữ ký từ checkbox hay số test.

---

## 1. Mục tiêu và kết quả đối chiếu

Sprint 13 cam kết 23 AC (`CONF-S13-001` 1.0). Kiến trúc phân rã P0/P1/P2 (TRACE §2, đã ghi nhận tại reading guide §6) là sequencing nội bộ, **không đổi scope**. Đối chiếu thực tế:

- P0 backend: đã code tại `plugins/inventory`, 25 entity đăng ký, 7 migration, 11 test tự động chạy trên PostgreSQL/Redis thật đều PASS (PM tự chạy lại lúc 17:23 ngày 2026-12-15).
- P0 UI Web: shell + 10 route + data-view sticky và drawer build PASS; một số thao tác của AC-10/14/15 và toàn bộ Mobile Ionic còn `To Do` (xem `TASK-660`, `TASK-661`).
- P1/P2: đúng phân rã, không code, **không** tính `Done`/`Pass`.
- QA: `TR-S13-001` 1.1, verdict `Partial / Not Ready for Closure`; Dual-Mode browser **Blocked**.

---

## 2. DoD có bằng chứng

| Điều kiện | Số/kết quả thực tế | Bằng chứng/baseline | Đánh giá |
| :--- | :--- | :--- | :--- |
| Critical chưa Done | 0 | `TR-S13-001` 1.1 §1 | Đạt |
| High chưa Done (kể cả task con) | 0 — BUG-341 High đã `Resolved` + QA retest Pass, giữ lần Fail v1.0 | `07_items/BUG-341_*.md`, `evidence/backend-test-run*.log` | Đạt |
| Backend tests PostgreSQL/Redis thật | PASS 11 tests, 0 failures/errors; PM chạy lại `mvn -f plugins/pom.xml -pl inventory test` lúc 17:23 | `TR-S13-001` §5; `evidence/backend-test-run-2.log` | Đạt |
| Browser Web Desktop / Mobile Ionic | **Blocked**: backend exit 1 do `FlywayValidateException` trên `openerp_dev`; API 502, `#inventory-root` không render | `TR-S13-001` §8 B1; `evidence/env-blocker-*.png`, `env-probe.log` | **Chưa đạt** |
| Một TR canonical, version hiện hành, ảnh luồng nhúng đủ | Một file `01_TR-S13-001_inventory_acceptance.md` v1.1, lịch sử giữ Fail/Blocked; **mới có ảnh blocker**, chưa có ảnh nghiệm thu luồng | `08_testing/` (1 TR), `evidence/` (7 file) | **Chưa đạt** |
| AC coverage | 30 dòng AC(con): Pass 13 / Not Run 14 / Blocked 3; 15 flow: Pass 7 / Blocked 1 / Not Run 7 | `TR-S13-001` §2, §4 | **Chưa đạt** |
| User guide có ảnh, deployment/developer guide đồng bộ | Đã tạo 3 guide; user guide chỉ có ảnh blocker, chưa có ảnh nghiệm thu | `docs/06_user_guides/sprint_13_inventory_user_guide.md`, `docs/07_deployment_guides/inventory_deployment_guide.md`, `docs/08_developer_guides/inventory_developer_guide.md` | **Chưa đạt** |
| Docs link/ID/item trùng | 25 file Markdown, 95 link, 698 item, 14 document ID, 0 lỗi | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | Đạt |
| Medium/Low chuyển tiếp có owner/đích | Không có bug Medium/Low xác nhận; P1/P2 có owner/đích tại §3 | `TR-S13-001` §7 | Đạt |

Kết luận DoD: **không đủ điều kiện đóng Sprint**. Có 0 Critical/High mở, nhưng thiếu browser evidence và phần lớn AC con chưa có assert thực thi hoặc thuộc P1/To Do.

---

## 3. Backlog chuyển tiếp

| ID/link nguồn | Mức | Lý do | Owner nhận | Đích cụ thể | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `AC-16` notification end-to-end | P1 | Inventory mới phát outbox; cần fixture notification + kịch bản QA | PM + QA | Sprint kế / backlog tại mục 6 reading guide | Backlog |
| `AC-17` workflow callback, `AC-21` workflow DOA + Drawer 3 tab | P1 | Chờ callback `plugins/workflow` + slot drawer | PM | Sprint kế | Backlog |
| `AC-22` form resolve 3 tầng | P1 | Chờ `api_form_response_v` ổn định | PM | Sprint kế | Backlog |
| `AC-23` in/tem/email qua `document-template` | P1 | Chờ slot `op-doctpl-output-drawer` của S16 GA | PM | Sau S16 GA | Backlog |
| P2 FIFO theo lô, mobile offline hardening, aging nâng cao | P2 | Q5 chốt AVCO trước; EC-10 hardening; không có AC đo riêng | PM | Backlog | Backlog |
| G2–G8: assert thực thi cho AC-03/04/05/07/08/09/12/14/15 | P0 chưa đủ evidence | Code có sẵn nhưng suite 11 test chưa assert các tiêu chí con này | `sdlc-developer` → `sdlc-qa` | Sprint kế hoặc đợt retest ngay trong Sprint 13 nếu blocker môi trường được sửa | Not Run |
| UI To Do: Mobile Ionic, export nhị phân, cột Giá vốn, bảng reservation riêng, Dispatch/Receive | P0/Todo | `TASK-660`, `TASK-661` ghi rõ chưa làm | `sdlc-developer` | Sprint kế | To Do |
| R2: `TenantContext` thiếu `warehouse_ids` | High-risk gap | Scope kho hiện dùng `branchIds()`; AC-01 chưa phủ toàn phần | Core owner | Sprint kế (yêu cầu Core projection) | Backlog |

Giữ ID khi rollover; không tạo item trùng.

---

## 4. Quyết định và xác nhận

| Quyết định | Trạng thái | Người/ngày/nguồn |
| :--- | :--- | :--- |
| QA sign-off | Pending — QA trả verdict `Partial / Not Ready for Closure` | `sdlc-qa`, 2026-12-15, `TR-S13-001` 1.1 |
| PM DoD | **Not Ready for Closure** | `sdlc-pm`, 2026-12-15, bảng §2 |
| Customer acceptance | Pending — không có xác nhận người dùng cho phần P1/To Do hay thay đổi cam kết | Chưa có |
| Sprint closure | **Pending — KHÔNG Closed** | Không tự ký thay khách hàng |

Điều kiện để mở lại gate: (1) sửa CSDL QA riêng/deploy plugin để browser chạy thật; (2) QA cập nhật cùng `TR-S13-001` tăng version, nhúng ảnh luồng end-to-end; (3) bổ sung assert G2–G8; (4) PM đối soát lại DoD rồi mới trình khách hàng nghiệm thu.

---

## 5. Retrospective

- Điểm tốt: gate `CONF` APPROVED được tận dụng đúng; thiết kế 05–06 truy vết đủ 23 AC; tách P0/P1/P2 sớm giúp code thật thay vì giả lập; test backend chạy trên hạ tầng thật; QA ghi Fail/Blocked trung thực và từ chối ảnh giả.
- Vấn đề: baseline working tree thay đổi trong lúc QA (BUG-341 sửa ngoài handoff); CSDL dùng chung `openerp_dev` có lịch sử Flyway lệch làm chặn browser; build UI/backend cùng ghi `META-INF/resources/i18n` gây mất 144 khóa (PM đã hợp nhất 318/318); UI đặt enum domain trong plugin thay vì `@shared/enums`.
- Hành động: PM freeze baseline trước mỗi lần QA; dùng CSDL QA riêng; tách output build UI khỏi i18n backend hoặc hợp nhất có kiểm tra parity trong script build; chuyển enum lên `@shared` khi làm Mobile; đều có owner PM/Developer trong backlog §3.
