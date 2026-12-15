# TASK-650 — Scale round 3: sửa bottleneck (max-poll, pgbouncer, read DS, heap) và đo lại

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-650 / Task / Sprint 21 (mở lại 2026-12-15) |
| Trạng thái / phiên bản / severity | **Done (QA `TR-S21-001` 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED) / 1.0 / High** — AC-S21-20 đạt answer-requirement: trả lời **KHÔNG** kèm evidence + blocker/owner; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` kiêm SRE / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-20); `ADR-S21-004` 1.5 §8/§8.3; `HANDOFF-S21-073` blocker |
| depends_on / blocks | `TASK-648` / blocks bằng chứng AC-S21-20 (tiếp nối `TASK-651`) |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-082_dev_scale_round3.md` 0.1; evidence `S21-074_*`; `TR-S21-001` 3.0 §5 F-14 / AC-S21-20 |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
Sửa các bottleneck trong write scope (`MAX_POLL_RECORDS=10→500`, pgbouncer 64-server pool, cấu hình read DS/replica, heap), đo lại business path N=1/2/4 bằng cùng harness, bracket N=1 và đảo chiều; kết luận trung thực.

## Kết quả / kiểm chứng
- Handoff `HANDOFF-S21-082`: warm N=1/2/4 = 43.02/29.70/41.28 rps (không đơn điệu), 0 error/0 leak/0 REST; Kafka 120/120 idempotent 0 duplicate; verdict **KHÔNG**.
- Blocker xác định: `ReadQueryExecutor` chưa có caller production → `TASK-651` wire read-routing; 1 host 8-vCPU/SRE; Architect fail-mode lag; O-R21-05 PM/khách hàng.
- QA chốt answer-requirement trong `TR-S21-001` 3.0.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; đối chiếu handoff/evidence → Done | `HANDOFF-S21-082`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
