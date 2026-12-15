# TASK-651 — Scale round 4: wire read-routing call-site và đo lại N=1/2/4

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-651 / Task / Sprint 21 (mở lại 2026-12-15) |
| Trạng thái / phiên bản / severity | **Done (QA `TR-S21-001` 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED) / 1.0 / High** — AC-S21-20 đạt answer-requirement: trả lời **KHÔNG** kèm evidence + blocker/owner; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-architect` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-20); `ADR-S21-004` 1.5 §7.1.1/§8.3; `HANDOFF-S21-082` blocker |
| depends_on / blocks | `TASK-650` / blocks kết luận cuối AC-S21-20 trong `TR-S21-001` 3.0 |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-078_dev_scale_round4.md`; evidence `S21-078_final3_*`, `S21-078_kafka_*`; `TR-S21-001` 3.0 §5 F-13/F-14 / AC-S21-10/20 |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
Wire `SampleRecordService.list()` qua `ReadQueryExecutor` (read DS) với tenant predicate từ context, giữ `@Transactional(NOT_SUPPORTED)`; đo lại business path N=1/2/4 và chứng minh read-routing thật (auditor `DB_READ_ROUTE_DECISION`, replica `xact_commit`).

## Kết quả / kiểm chứng
- Handoff `HANDOFF-S21-078`: routing thật (`replica_ok_route_read=152`, write primary); N=1/2/4 = 36.99/28.48/20.10 rps (error 14–21% do `lag_sample_missing` fail-closed), 0 leak/0 REST; Kafka 120/120 0 duplicate; verdict **KHÔNG**.
- Blocker+owner: SRE tách host; Architect giữ fail-closed ADR §7.1.1; PM/khách hàng chốt O-R21-05.
- QA chốt AC-S21-20 answer-requirement + AC-S21-10 Pass trong `TR-S21-001` 3.0.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; đối chiếu handoff/evidence → Done | `HANDOFF-S21-078`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
