# HANDOFF-S21-019 — Thiết kế form outbox producer + target consumer (TASK-621)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-019 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — Core command plane DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9; residual atomicity cần người dùng quyết định** / 1.1 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; ADR-S21-003 1.1; DES-API-S21-001 1.1; TASK-621 Blocked; BUG-326 đã fix, QA retest đang chạy |
| Write scope | `05_solutions/04_ADR-S21-003_*.md` (chỉ nếu cần làm rõ, giữ Accepted/Approved), `06_designs/architecture/01_DES-ARCH-S21-001_*.md`, `06_designs/db/01_DES-DB-S21-001_*.md`, `06_designs/api/01_DES-API-S21-001_*.md`; không sửa code/test/TR/CONF/item/rules |
| Không thuộc scope | Implement form/target consumer; sửa BUG-326/TR/TASK item; đổi quyết định auth ADR 1.1; commit/push |

## 1. Mục tiêu

TASK-621 cần thiết kế đủ để Developer code mà không tự chọn kiến trúc. Chốt một trong hai hướng, có lý do và trace AC-S21-13:

1. **Form-owned outbox:** bảng outbox trong schema plugin form (migration do plugin sở hữu), ghi cùng transaction với `form.response.insert`; relay (plugin hoặc Core) publish `form.entity.write.requested`; target plugin consumer ghi schema của mình và phát `applied`/`failed`; form cập nhật `entity_write_status`.
2. **Core command plane:** form gọi `POST /api/v1/internal/cross-plugin-writes` bằng `PLUGIN_SERVICE` JWT (BUG-326) trong cùng request; Core outbox + consumer như TASK-610; target handler/consumer theo target plugin. Ghi rõ đánh đổi transaction (không atomic với form response) và cách bù trừ/idempotency.

Thiết kế phải trả lời tối thiểu:

- Vị trí bảng outbox (schema nào, DDL/migration, quyền role), hoặc endpoint enqueue và transaction boundary.
- Event envelope `form.entity.write.requested` + `applied`/`failed`: field bắt buộc, version, `tenant_id`, `event_id`, `idempotency_key`, `trace_id`, không chứa secret/PII quá mức.
- Target consumer: chạy trong Core in-process hay plugin target; đăng ký `CrossPluginWriteHandlerRegistry` hay Kafka consumer riêng; hành vi khi target không có handler.
- Idempotency/retry/DLQ/timeout job cập nhật `entity_write_status`; at-least-once; duplicate suppression.
- Feature flag rollback (`entity-write-proxy-retired` vẫn false cho đến khi evidence).
- Test matrix trên PostgreSQL/Redis/Kafka thật: happy path, tenant A/B, duplicate, target lỗi/không handler, proxy fallback.
- Điều kiện môi trường và phần **Blocked** nếu không thể đạt trong Sprint; không hạ AC.

## 2. Gate và kiểm chứng

- Cập nhật DESIGN với version/status rõ; Design ready chỉ khi đủ DB/API/runtime cho Developer.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` 0 lỗi.
- Không sửa `TR-S21-001`/`BUG-326`/`TASK-621`; PM cập nhật item sau.
- Nếu phát hiện AC-S21-13 không thể đạt trong Sprint, ghi rõ residual/blocker và đề xuất PM xin người dùng quyết định; không tự chấp nhận residual.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở thiết kế TASK-621 sau khi auth BUG-326 chốt; yêu cầu chọn form-owned outbox hoặc Core command plane, đủ DB/API/consumer/test, không hạ AC | ADR-S21-003 1.1 §2.2.3–2.2.4; DES-API 1.1; TASK-621; HANDOFF-S21-015; quyết định điều phối viên 2026-12-09 |
| 1.1 | 2026-12-09 | Architect bàn giao: chọn **Core command plane** (DES-ARCH 0.9 §16, DES-API 1.2 §3.2–3.4, DES-DB 0.9); target applier/status/idempotency-retry-DLQ-timeout/rollback; §16.10 ghi residual strict atomicity + Blocked, đề xuất PM xin quyết định người dùng; không tự hạ AC | DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9; TASK-621 0.2; HANDOFF-S21-019 1.0 |
