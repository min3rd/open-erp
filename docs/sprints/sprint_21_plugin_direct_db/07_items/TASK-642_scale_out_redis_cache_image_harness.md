# TASK-642 — Scale-out: Redis cache, image scale và harness load N=1→N

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-642 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done (PM đối soát đóng Sprint 21, REV-S21-002 5.0 CLOSED 2026-12-15) / 1.0 / High** — bằng chứng developer `HANDOFF-S21-067`; kết luận đo tải **KHÔNG** (chưa chứng minh scale-out) và được kế thừa bởi `TASK-648`/`TASK-650`/`TASK-651`; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` kiêm SRE / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-20); `ADR-S21-004` 1.2 §8/§8.2.1; `DES-ARCH-S21-001` 0.15 §19.2; `TASK-637` 0.2 |
| depends_on / blocks | `TASK-637` / blocks kết luận AC-S21-20 (sau đó tiếp tục ở `TASK-648/650/651`) |
| Bàn giao / bằng chứng | `00_HANDOFF-S21-067_dev_task642_scale.md` 1.0; evidence `08_testing/evidence/logs/S21-067_*`; `TR-S21-001` 3.0 §5 F-14 / AC-S21-20 |
| Lưu ý reconciliation | File item được PM tạo bổ sung ngày 2026-12-15 khi đối soát đóng Sprint theo reservation 2026-12-14 (ID đã reserve, work đã thực hiện và có handoff/evidence trước đó); không tạo ID mới, không đổi ID lịch sử. |

## Mục tiêu / AC
Chuyển 2 cache plugin-local (`KioskSecurityService`, `OrgDirectoryService`) sang Redis, build image `backend:scale`, dựng harness đo tải N=1→2→4 và thử consumer scale; trả lời AC-S21-20 CÓ/KHÔNG kèm evidence, blocker và owner.

## Output / kiểm chứng
- Handoff `HANDOFF-S21-067` ghi baseline, lệnh đã chạy, kết quả đo thật và blocker.
- Verdict ghi nhận: **KHÔNG — chưa chứng minh được scale-out** (health-probe/client-bound); tiếp tục 3 vòng đo ở `TASK-648`, `TASK-650`, `TASK-651`; kết quả cuối được QA chốt trong `TR-S21-001` 3.0 AC-S21-20 theo answer-requirement.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM tạo bổ sung file item khi đối soát đóng Sprint; ghi nhận In Review → Done theo handoff/TR; giữ verdict KHÔNG trung thực | `HANDOFF-S21-067`; `TR-S21-001` 3.0; `REV-S21-002` 5.0 |
