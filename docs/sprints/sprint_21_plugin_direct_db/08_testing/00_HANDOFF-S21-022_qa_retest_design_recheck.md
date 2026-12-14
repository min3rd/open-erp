# HANDOFF-S21-022 — QA retest TASK-621/622/623 + design re-check

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-022 / QA work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — QA TR 1.4 FAIL/Blocked, không sign-off** / 1.3 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree; CONF 1.2 residual approved; DES-ARCH 0.9/DES-DB 0.9/DES-API 1.2; TASK-621/622/623 In Review; `TR-S21-001` 1.3 |
| Write scope | `08_testing/02_TR-S21-001_*.md` (cùng một TR, tăng version), `08_testing/evidence/**`, `07_items/TASK-621/622/623` (QA verdict/evidence), `09_review/01_REV-S21-001_*.md` nếu reviewer re-check design |
| Không thuộc scope | Sửa code/design/CONF/ADR/rules; tuyên bố DoD/closure; commit/push |

## 1. Phạm vi

1. **QA retest độc lập** TASK-622/621/623 + BUG-327 sau HANDOFF-S21-026:
   - T21-01…15 trên PostgreSQL/Redis/Kafka thật: form OUTBOX→Core status/dispatch→target employee/catalog; tenant A/B; duplicate 200/409; target 4xx/5xx/timeout/không handler; status/read-repair; SaaS/in-process; DLQ; PII/log.
   - **M-10/M-11 negative:** gọi thẳng `internal-entity-write` qua gateway/in-process gate phải 403 trước auth; token sai audience/scope/path/tenant/target phải 403; producer/field ngoài manifest `cross_plugin_writes` phải 403 + audit DENY, target không silent-skip.
   - **BUG-327:** catalog mode API 200 + rollback GATEWAY, endpoint fanout/sync cũ giữ URL; employee mode 200.
   - Local V11 8/9 evidence chỉ tham chiếu; QA phải chạy lại catalog nếu môi trường cho phép.
2. **M-12:** không đánh giá Pass atomic/late-success; nếu gặp late-success, ghi **Blocked — chờ người dùng**; AC-S21-13 chỉ Pass nếu đủ 9/9 runtime và M-12 có quyết định.
3. Cập nhật **cùng một** `TR-S21-001` lên **1.4** (hoặc cao hơn), giữ lịch sử/ảnh cũ, thêm evidence mới; không tạo TR thứ hai.
4. Nếu fail: giữ item/bug Open tương ứng, không sign-off. Nếu pass phần nào: ghi rõ residual đã duyệt/Blocked, vẫn không tuyên bố DoD/closure.
5. Design re-check 1.5 đã FAIL; QA không phê duyệt design thay reviewer/PM.

## 2. Điều kiện

- Chỉ chạy Maven/test khi không có process khác dùng chung DB/Kafka; dùng DB/tenant disposable.
- Không H2/mock DB; không `.spec.ts`; ảnh nghiệm thu nhúng trong TR nếu có UI.
- Log thật trong `08_testing/evidence/logs/`; không ghi secret/PII.
- Không commit/push.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở QA retest/design re-check sau quyết định residual; cập nhật TR canonical, không tạo report thứ hai | Quyết định điều phối viên chuyển tiếp 2026-12-09; CONF 1.2; DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9 |
| 1.1 | 2026-12-09 | Design re-check trả **REV-S21-001 1.4 FAIL** (M-10/M-11/M-12 High; M-13/M-14 Medium; S-27…S-32); QA retest giữ chờ Developer và Architect remediation HANDOFF-S21-023; **M-12 cần người dùng quyết định residual mới** | REV-S21-001 1.4; HANDOFF-S21-023; PM |
| 1.2 | 2026-12-09 | QA retest sau HANDOFF-S21-026: TR 1.4 **161 lượt PASS**, BUG-327 Resolved, M-10/M-11 Pass, 9 AC Pass/7 Blocked/1 N/A; T21-08/11/15 + TASK-625/626/627 Blocked; QA không sign-off | TR 1.4; HANDOFF-S21-026; QA logs 31–39 |
| 1.3 | 2026-12-09 | PM chốt bàn giao QA; TR canonical 1.4 giữ lịch sử/13 ảnh, không tạo report thứ hai; DoD 1.6 NOT PASS | TR 1.4; REV-S21-002 1.6 |
