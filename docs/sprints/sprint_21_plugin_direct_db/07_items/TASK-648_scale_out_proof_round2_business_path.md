# TASK-648 — Scale proof round 2: business-path load N=1/2/4

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-648 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done (QA `TR-S21-001` 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED) / 1.0 / High** — AC-S21-20 đạt answer-requirement: trả lời **KHÔNG** kèm evidence + blocker/owner; không phải đã chứng minh scale; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` kiêm SRE / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-20); `ADR-S21-004` 1.5 §8/§8.3; `TASK-642` handoff |
| depends_on / blocks | `TASK-642` / blocks bằng chứng AC-S21-20 (tiếp nối `TASK-650/651`) |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-073_dev_scale_round2.md` 1.0; evidence `08_testing/evidence/logs/S21-073_*`; `TR-S21-001` 3.0 §5 F-14 / AC-S21-20 |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
Thay health-probe bằng business path thật (`GET/POST /api/v1/core/sample-records`, client đồng thời keep-alive), kiểm cross-tenant leak, REST data = 0, Kafka event thật/idempotency; đo N=1/2/4 và fix bottleneck trong write scope.

## Kết quả / kiểm chứng
- Handoff `HANDOFF-S21-073`: 3 vòng đo (initial/control/fair), 0 leak, 0 REST, Kafka idempotency PASS; throughput tăng 1→2 nhưng giảm ở N=4 → verdict **KHÔNG**.
- Blocker/owner ghi rõ (PG primary dùng chung, 4 JVM cùng host, `MAX_POLL_RECORDS`), chuyển tiếp sang `TASK-650`/`TASK-651`; QA chốt answer-requirement trong `TR-S21-001` 3.0.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; đối chiếu handoff/evidence → Done | `HANDOFF-S21-073`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
