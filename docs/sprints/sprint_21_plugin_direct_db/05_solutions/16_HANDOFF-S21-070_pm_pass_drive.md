# HANDOFF-S21-070 — PM work order: drive Sprint 21 to genuine PASS (coordinator 2026-12-14)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-070 / Work order (PM → agents) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Nguồn | Coordinator course-correction 2026-12-14 (ý người dùng "sửa lại hoàn toàn sprint 21" phải thực sự PASS/đóng) + chỉ thị gốc 2026-12-14 |

## 1. Mục tiêu
Đưa Sprint 21 từ NOT PASS (TR 2.1) → QA sign-off PASS + PM DoD PASS, **có bằng chứng thật, không bịa số, không tự ký khách hàng**.

## 2. Các gói (write scope riêng, DB riêng)

| Gói | Agent | Item | Write scope | DB test | Output |
| :--- | :--- | :--- | :--- | :--- | :--- |
| W1 | sdlc-architect | ADR 1.5 | `05_solutions/10_ADR-S21-004*`, `06_designs/db|architecture*`, `11_DELIVERY*` | — | Đảo option (a)→(b): runtime qua `EntityManager`/Panache query trên `@Entity` thật, rà 11 miễn trừ catalog, V-S21-98/99 live PoC;审阅 |
| W2A | sdlc-developer | TASK-634 re-issue 2 | `plugins/{catalog,organization,in-app-notification}/src/**` | `openerp_test_s21pa` | Chuyển runtime sang Panache/JPQL/Criteria, xóa CatalogSqlBuilder string, per-plugin live PU PoC |
| W2B | sdlc-developer | TASK-635 re-issue 2 | `plugins/{employee,workflow,form}/src/**` | `openerp_test_s21pb` | Đổi BoundStatement/EmployeeStatements → Panache query, live PU PoC |
| W2C | sdlc-developer | TASK-636 re-issue 2 | `plugins/{attendance,document-template,office-webapp}/src/**` | `openerp_test_s21pc` | Đổi CatalogSqlBuilder/string → Panache query, live PU PoC |
| W3 | sdlc-developer/SRE | TASK-642 round 2 | `scripts/scale/**`, `docker-compose.yml`, `deployments/k8s/overlays/scale21r/**`, `src/backend/.../core/datasource/**` (pool/lock) | `openerp_test_s21s2` | Business-path load N=1/2/4, cross-tenant assert, idempotency event thật, 0 REST lúc scale; số liệu thật |
| W4 | sdlc-developer | TASK-647 (mới) | `src/backend/src/test/**` (B5/B6); `plugins/document-template/src/main/**` + `plugins/in-app-notification/src/main/**` + backend grpc config (B3/B4) — **chỉ sau W2A/W2C** | `openerp_test_s21med` | Đóng B3/B4/B5/B6 |

## 3. Gate sequence
1. W1 + W2A/B/C + W3 song song (không đụng file chéo). W4 chỉ B5/B6 trước, B3/B4 sau W2 (tránh đụng document-template/in-app-notification).
2. Reviewer re-check ADR 1.5 → PASS.
3. QA cập nhật **một** TR canonical lên PASS (mọi AC Pass/N-A, 0 blocker, 0 Critical/High), PM chốt O-R21-05 từ số liệu W3.
4. PM DoD `REV-S21-002` → PASS; reading guide/task board/changelog/work_log/guides; check-docs 0 error.
5. Không commit/push/PR/merge; PR #171 giữ nguyên.

## 4. Nguyên tắc
- Không bịa số liệu/thuật toán scale; nếu không đạt ngưỡng thì tiếp tục sửa bottleneck, báo blocker thật.
- Không tự ký QA/khách hàng; chỉ tuyên bố DONE/CLOSED khi thực sự đạt.
- Mỗi agent đọc `git status` trước sửa; dùng `-Dquarkus.*.test-port=0` để tránh port contention; KHÔNG dùng `-am` khi chạy plugin test (dùng artifact đã install).

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM lập kế hoạch drive-to-PASS theo course-correction | Coordinator 2026-12-14; TR 2.1; REV 3.0 |
