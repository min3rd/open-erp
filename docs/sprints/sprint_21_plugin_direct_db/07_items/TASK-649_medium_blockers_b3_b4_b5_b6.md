# TASK-649 — Đóng 4 blocker Medium B3/B4/B5/B6 (public verify, mTLS/token, replica harness, retired path)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-649 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done (QA `TR-S21-001` 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED) / 1.0 / Medium** — B3/B5/B6 Closed; B4 Accepted token-only (KHÔNG mTLS) với owner backlog PM/SRE; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-architect` + `sdlc-pm` |
| Đầu vào | `TR-S21-001` 2.1 §6.0/§6.0a B3–B6; `HANDOFF-S21-074_dev_medium_blockers.md`; `ADR-S21-004` 1.6 §14.1.9 |
| depends_on / blocks | `TASK-631`, `TASK-636`, `TASK-644` / blocks QA sign-off 3.0 |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-074_dev_medium_blockers.md`, `00_HANDOFF-S21-075_dev_b5_b6.md`, `00_HANDOFF-S21-076_dev_b3_b4.md`; evidence `S21-075_*`, `S21-076_*`; `TR-S21-001` 3.0 §5 F-13 / §6.0b |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
- **B3:** khôi phục 4 field public verify (`source_status`, `issued_at`, `masked_fields`, `warnings`) từ proto canonical, map từ entity thật.
- **B4:** gRPC credential — service-token `x-service-token` constant-time fail-closed 2 chiều; **KHÔNG mTLS** (accept token-only scope, mTLS backlog PM/SRE).
- **B5:** replica lag harness đúng chiều pause→insert→observe→fail-closed→resume.
- **B6:** retired REST data path trả 410/404 (không còn 405), allowlist A1–A9 regression.

## Kết quả / kiểm chứng
- B3: doctpl 22/22 + backend 13/13 PASS; B4: secret scan 0, notif 9/9 + backend 13/13; B5: `ReplicaLagProbeIntegrationTest` 4/4 PASS; B6: `RemovedRestDataEndpointsTest` 30/30 PASS + allowlist 16/16.
- QA chốt B1–B6 trong `TR-S21-001` 3.0 §6.0b; B4 giữ residual có owner/backlog.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; đối chiếu handoff/evidence → Done (B4 Accepted có owner) | `HANDOFF-S21-074/075/076`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
