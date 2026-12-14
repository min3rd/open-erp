# HANDOFF-S21-038 — Fix BUG-328 document-template DIRECT RLS parity (W8)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-038 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` |
| Ngày / phiên bản | 2026-12-14 / 1.0 |
| Baseline | Branch `feat/sprint-21-plugin-direct-db`, working tree 2026-12-14 (chưa commit); đầu vào W5-A 2026-12-14 `S21-034_*`; `plugins/document-template` migration dừng ở `V1.0.1` |
| Item / AC liên quan | BUG-328 (High), TASK-611, AC-S21-13, AC-S21-04 |
| depends_on / blocks | W5-A DIRECT runtime evidence / QA retest `TR-S21-001` (HANDOFF-S21-035) |

## 1. Mục tiêu

Khắc phục BUG-328: dưới `PLUGIN_DATA_MODE=DIRECT`, `document-template` đọc 0 row dù schema có 6 row (3 ACTIVE). Nguyên nhân: 16 policy RLS của migration `V1.0.0` lọc bằng GUC `app.tenant_id`, trong khi direct session không set GUC (DES-ARCH-S21-001 §17.6). Kết quả mong đợi: DIRECT read trả đúng row tenant, parity với GATEWAY; không mở rộng quyền đọc chéo tenant.

## 2. Phạm vi / write scope

- `plugins/document-template/migrations/V1.0.2__tenant_rls_role_binding.sql` (mới)
- `plugins/document-template/migrations/V1.0.2__tenant_rls_role_binding.down.sql` (mới)
- `plugins/document-template/plugin.json` (chỉ thêm migration entry + checksum)
- `plugins/document-template/src/test/java/**` (test mới; PostgreSQL thật, không H2/mock)
- `docs/sprints/sprint_21_plugin_direct_db/07_items/BUG-328_document_template_direct_rls_parity.md` (cập nhật §5/§7)
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-038_00_w8_document_template_rls.log` (mới, `git add -f` do `.gitignore` bỏ `logs/`)
- Không sửa: Core backend, plugin khác, `V1.0.0`/`V1.0.1`, CONF/AC, TR canonical, `00_READING_GUIDE.md`.

## 3. Yêu cầu kỹ thuật

1. Migration additive, idempotent (`DROP POLICY IF EXISTS` + `CREATE POLICY`): với 16 bảng trong `V1.0.0` §5, thay
   `tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid` bằng
   `tenant_id = public.op_plugin_tenant()`; giữ nguyên điều kiện `WITH CHECK` phụ:
   `scope_level <> 'SYSTEM'` (`plg_doctpl_templates`), `NOT is_system_readonly` (`plg_doctpl_template_versions`, `plg_doctpl_data_sources`).
2. `V1.0.2...down.sql` khôi phục đúng policy GUC cũ (rollback an toàn, không destructive, không mất dữ liệu).
3. `plugin.json`: thêm entry `file`, `checksum`, `rollback_file`, `rollback_checksum` (sha256 chuẩn repo), `destructive=false`, `requires_backup=false`, `description` tham chiếu BUG-328; không đổi version plugin.
4. Test thật trên PostgreSQL (Flyway migrate schema tạm + role binding `op_plugin_tenant()` thật):
   - tenant A role (ACTIVE binding) đọc đúng row tenant A (fixture >= 2 row, gồm 1 `SYSTEM` phải bị ẩn/không ghi được);
   - tenant B role đọc 0 row tenant A;
   - binding `PENDING`/không tồn tại ⇒ `op_plugin_tenant()` NULL ⇒ 0 row (fail-closed);
   - `WITH CHECK` vẫn chặn ghi `scope_level='SYSTEM'`/`is_system_readonly=true` qua app role.
5. Chạy `mvn -f plugins/pom.xml -B -ntp -pl document-template test` (PostgreSQL/Redis thật, không H2) và ghi log; nếu build phải cài SDK trước thì ghi rõ lệnh.

## 4. Bàn giao

- File code/migration/test/manifest như §2; log `S21-038_00_w8_document_template_rls.log` có `BUILD SUCCESS`, số test PASS, và bằng chứng DB (row count theo role).
- Cập nhật BUG-328: trạng thái `Fixed — In Review`, §5 kết quả thật, §7 history 0.2; không tự `Resolved`/QA Pass.
- Ghi residual nếu có (ví dụ policy SYSTEM row semantics) — không hạ AC.

## 5. Kiểm chứng

- `sha256sum` khớp checksum trong `plugin.json`.
- Test PASS trên PostgreSQL thật; `grep -c "app.tenant_id"` trong migration mới = 0 (chỉ còn trong down).
- Không chạy `git commit`/`push`; không sửa ngoài write scope.
- Trả kết quả ngắn: lệnh đã chạy, exit code, số test, log path, file thay đổi, residual.
