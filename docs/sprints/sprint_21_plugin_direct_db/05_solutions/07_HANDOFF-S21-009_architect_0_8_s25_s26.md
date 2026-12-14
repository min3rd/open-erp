# HANDOFF-S21-009 — Architect 0.8 đóng S-25/S-26 sau REV 1.3

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-009 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect 0.8 sửa S-26 Medium (audit action M-08) + S-25 Low (header refs)** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.7 + 32 item + Wave 1 code đang chạy; PostgreSQL 16.16 thật |
| Input | [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) §0.9.8 (S-25/S-26); [DES-DB 0.7](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [ADR-002 0.7](./03_ADR-S21-002_credential_migration_ownership.md); [DES-API 0.6](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [DES-ARCH 0.6](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md); evidence `09_review/evidence_rev_1_3/05_audit_action_gap_output.log` |

## 1. Bối cảnh

`REV-S21-001` 1.3 **PASS** (0 Critical/High) nhưng mở **S-26 Medium**: DES-DB 0.7 §5.6/§11.3 + ADR-002 0.7 §2.11.2 yêu cầu audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`, nhưng CHECK list `core_meta.plugin_db_audit.action` không có 3 giá trị; cột `action varchar(40)` không chứa `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` (41 ký tự); enum `PluginDbCredentialAction` tại DES-API 0.6 không có 3 giá trị. Runtime insert rc=3. Đây là lỗi consistency audit sub-path M-08, không mở lại M-08/M-09 data path. **S-25 Low**: header/input refs còn version cũ.

## 2. Phạm vi sửa (chỉ docs 05/06)

1. **S-26 — chọn hướng và ghi rõ:**
   - (a) Thêm 3 action vào CHECK list/Java enum `PluginDbCredentialAction` (hoặc enum audit chung), nới `action` lên `varchar(64)`/`text` + migration idempotent; hoặc
   - (b) Map 3 action sang action hiện có và ghi 3 mã vào `detail.error_code` với quy ước rõ ràng; cập nhật DES-API/DES-DB/ADR-002.
2. Cập nhật nhất quán: DES-DB §3.5/§5.6/§11.3/§14 (bảng audit/CHECK/độ dài), ADR-002 §2.10/§2.11.2, DES-API enum/action list, DES-ARCH nếu audit flow đổi; thêm V-S21/S-26 test.
3. **S-25:** sửa các header/input ref còn 0.5/0.6/1.1/1.0 sai — ADR-001 trong DES-ARCH/ADR-003, DES-DB trong DES-ARCH/DES-API, REV trong DES-ARCH/DES-API/SOL/ADR-003/UI, HANDOFF-004 trong tài liệu liên quan; `HANDOFF-S21-002` 1.9 chỉ giữ lịch sử, không dùng làm lệnh hiện hành (PM đã thêm `--role`).
4. Tăng version file đã sửa lên **0.8** (hoặc 0.7 nếu chỉ sửa S-25 minor? phải bump 0.8 cho DES-DB/ADR-002/DES-API/DES-ARCH nếu sửa nội dung), ghi history 0.8 nguồn HANDOFF-S21-009 + REV 1.3.
5. Không đổi mô hình Q1–Q14, M-08/M-09/S-23/S-24 đã đóng; không code/item/rule.

## 3. Output và kiểm chứng

- DES-DB/ADR-002/DES-API (và DES-ARCH/SOL nếu ref) **0.8**, S-26 closure + S-25 refs.
- Test PostgreSQL 16.16 thật (`s21_arch08_*`): insert audit 3 action (hoặc detail mapping) rc=0, append-only giữ; nếu nới cột, `INSERT` action 41 ký tự thành công; app/migrator/verifier không bị ảnh hưởng; lưu log `06_designs/db/evidence_0_8/`.
- `check-docs` exit 0.
- Trả PM: file/version, lựa chọn S-26, actual, Not Run. Không tuyên bố Design ready/Approved/Closed.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order 0.8 đóng S-26 Medium (audit action CHECK/enum/varchar) + S-25 Low (header refs) sau REV 1.3 PASS | PM; REV 1.3 §0.9.8; evidence `05_audit_action_gap_output.log` |
