# HANDOFF-S21-013 — QA bước 08: TP/TR canonical Sprint 21

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-013 / QA work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao QA sau dev handoff 609–612** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; PostgreSQL 16.16 thật, Redis 7.2; Web/Mobile dev |
| Input | [READ-S21-001](../00_READING_GUIDE.md) 1.9; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; DES-DB/ARCH/API 0.8; ADR-002/003 0.8; [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md); 32 item `07_items/`; dev logs `logs/sprint21-dev/` |
| Output bắt buộc | `08_testing/01_TP-S21-001_*.md`; **đúng một** `08_testing/02_TR-S21-001_*.md` canonical; evidence `08_testing/evidence/**`; bug riêng `07_items/BUG-326…` nếu có |
| Write scope | `08_testing/**`; file `BUG-*.md` mới trong `07_items/`; cập nhật `TASK-618`/QA item. Không sửa code/design/confirmation/rules; không commit. |

## 1. Phạm vi kiểm

1. **Backend E2E trên PostgreSQL/Redis thật:** credential issue → DIRECT query/write trong schema → revoke → kết nối mới fail; cross-tenant/plugin; GUC spoof; DDL denial; injection parameterized; quota/timeout; rotation.
2. **Backup/restore/proof/health:** drill `--role=<schema>_owner` không `--clean`; production drop/reprovision `api_*_v` + re-grant ACL; `DROP ROLE prs_*`; proof token/checksum/key/retention; TOC filter không còn `api_*_v`; health stale/spoof.
3. **Dual-mode/rollout:** GATEWAY/DIRECT/SHADOW_READ, kill switch; 9 plugin compile/package; ít nhất representative plugin direct/shadow; regression SaaS multi-tenant/in-process.
4. **Browser regression (bắt buộc theo yêu cầu):** Web desktop `>=1280px` và Mobile Ionic emulation `390x844`; 0 `console.error`; touch target/safe-area nếu có màn hình; ảnh nghiệm thu nhúng TR. **Sprint 21 không có UI plugin DB** (DES-UI N/A) — ghi rõ phần UI Sprint 21 N/A; browser test là regression Web/Mobile hiện hữu, không tạo ảnh giả cho chức năng không có.
5. **Security/leak:** secret không log/response/DB plaintext; platform không đọc secret/key/attestation; audit append-only; i18n/Zero-Emoji/stable ID nếu có UI.
6. **Trace AC-S21-01…17**, map tới test/evidence; ghi Pass/Fail/Blocked/Not Run.

## 2. Quy tắc TR

- Chỉ **một** `TR-S21-001` canonical; mọi lần chạy lại cập nhật cùng file, tăng version, giữ lịch sử Fail/Blocked.
- Ảnh nghiệm thu nhúng trong TR (markdown image trong `08_testing/evidence/`), không tách rời; backend evidence bằng log/bảng/ảnh chụp API.
- Test theo luồng nghiệp vụ end-to-end, không chụp từng chức năng rời rạc.
- Bug tách file `BUG-326…` trong `07_items/`, severity, owner, trạng thái; không sửa code.
- Không sign-off/QA Pass nếu còn Critical/High; ghi rõ residual Medium/Low + owner/backlog.

## 3. Môi trường

- PostgreSQL 16.16 + Redis 7.2 thật; không H2/mock DB.
- Web/Mobile: dùng dev server/container hiện có hoặc dựng mới; Chrome/Edge headless nếu cần; lưu ảnh PNG.
- Nếu thiếu runtime (Kafka/PgBouncer/S3/KMS/9 plugin đầy đủ), ghi **Blocked/Not Run** kèm lý do, không suy diễn Pass.

## 4. Bàn giao

- `TP-S21-001`, `TR-S21-001` canonical, evidence, bug files, cập nhật TASK-618.
- Trả PM: verdict QA (Pass/Fail/Blocked), bảng AC, số bug Critical/High, phần Not Run, việc PM/Dev cần làm. Không tuyên bố DoD/Closure.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order QA bước 08 sau dev rollout; một TR canonical, ảnh nhúng, dual-mode browser regression | READ 1.9; REV 1.3; CONF 1.1 |
