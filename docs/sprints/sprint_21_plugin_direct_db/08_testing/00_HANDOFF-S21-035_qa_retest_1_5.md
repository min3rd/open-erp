# Work Order Chặng 08 — QA Retest 1.5 (Sprint 21 Plugin Direct DB, 9/9 DIRECT)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-035 / Handoff (Work Order QA) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — giao `sdlc-qa`** / 1.1 / 2026-12-14 (bổ sung D-20/D-21, T21 PASS, BUG-328) |
| Người giao / người nhận | `sdlc-pm` / `sdlc-qa` |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + working tree sau Wave 1–5 (`HANDOFF-S21-030/031/032/033/034`) và hotfix W6/W7 (`S21-036`, `S21-037`) + W8 BUG-328 (`S21-038`); Design ready `REV-S21-001` 1.6 PASS; `CONF-S21-001` 1.3; `TR-S21-001` 1.4 là bản canonical trước đó |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [TP-S21-001](./01_TP-S21-001_plugin_direct_db_qa_plan.md) 1.0; [TR-S21-001](./02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §15–§17; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.6 |

## 1. Mục tiêu
Retest độc lập toàn bộ Sprint 21 trên code hiện hành sau khi 9/9 plugin đã migrate sang dual-mode DIRECT/SQL facade, plugin-side backup/restore/health client và E2E 3-container đã bàn giao. Cập nhật **đúng một** `TR-S21-001` canonical lên version mới (1.5), giữ nguyên toàn bộ lịch sử 1.0–1.4 và ảnh cũ; chỉ sign-off khi **0 Critical/High bug** và **0 AC Blocked**.

## 2. Phạm vi kiểm thử bắt buộc
1. **17 AC** (`AC-S21-01…17`) và **T21-01…T21-15** theo `TP-S21-001`; đặc biệt các mục từng Blocked: T21-08, T21-11, T21-15, AC-S21-04/06/09/11/12/13/14.
2. **9/9 plugin DIRECT** — chứng minh read + write + cross-plugin contract view trên PostgreSQL 16 thật:
   - Chạy lại (không tin log cũ): `mvn -f plugins/sdk/pom.xml test`; `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp test`.
   - Kiểm `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9/9 plugin.
   - Kiểm `plugin.json` schema 2.1 `database.access=DIRECT`, `cross_plugin_reads` dùng contract name gạch dưới; 10 contract view `api_*_v` + PII allowlist A2.
3. **E2E luồng nghiệp vụ end-to-end** (Q14), không kiểm chức năng rời rạc:
   - F-01 credential/secret/mode rollout; F-02 cross-tenant/security/contract view; F-03 migration/rollback/backup proof; F-04 health/backup/restore; F-05 form outbox → Core → Kafka → target applier → settlement; F-06 protocol retirement/rollback; F-07 UI hiện hữu.
   - Chạy lại 2 harness `scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1` và `run_t21_3container_e2e.ps1` (Core + form + employee container thật) hoặc kiểm chứng độc lập bằng log + đọc code/DB nếu không chạy lại được; ghi rõ đã chạy hay chỉ đối soát.
4. **Browser Dual-Mode** (bắt buộc): Web Desktop `>=1280px` (dùng 1440×900) và Mobile Ionic emulation `390×844`; kiểm `overflow = 0`, touch target `>=40px`, safe-area padding; **0 `console.error`**; chụp ảnh nghiệm thu desktop + mobile cho các luồng chính và nhúng đầy đủ vào TR (không tách ảnh ra ngoài).
5. **Bảo mật & log**: quét log/evidence không lộ secret/PII; xác nhận cross-tenant/cross-plugin denial, DDL denial, `PLUGIN_RUNTIME_PATH_FORBIDDEN`, `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, tenant context chỉ từ token đã xác thực.
6. **Retirement switch**: `entity-write-proxy-retired=true` → 410 `ENTITY_WRITE_PROXY_RETIRED`; `protocol-retired=true` → `PLUGIN_DATA_PROTOCOL_RETIRED`; rollback `false` hoạt động; mặc định `false`.
7. **TASK-624 Form UI `PENDING`**: kiểm 13 locale, Zero-Emoji, Stable ID, không modal thay drawer; nếu không có UI runtime thì ghi rõ N/A có lý do.

## 3. Write scope
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md` (duy nhất, tăng version, giữ lịch sử)
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md` (chỉ cập nhật nếu cần bổ sung TC cho 9/9 DIRECT)
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/**`, `.../evidence/screens/**` (log/ảnh mới, tên `S21-035_*` hoặc theo quy ước TR)
- Bug file mới trong `07_items/` **chỉ khi** phát hiện lỗi thực sự (cấp ID tiếp theo sau BUG-327, tham chiếu PM)
- CẤM: sửa code sản phẩm, CONF/DES/READ/REV/HANDOFF, `git commit`/`git push`, tạo TR thứ hai, H2/mock.

## 4. Điều kiện sign-off
- `TR-S21-001` version mới ghi rõ: baseline commit/working tree, môi trường, lệnh đã chạy + kết quả, số test PASS/Fail/Error/Skip, ảnh nhúng, log paths, residual risk.
- QA **chỉ sign-off PASS** khi: 0 Critical/High bug mở; 0 AC Blocked/Fail; T21-01…15 Pass (hoặc N/A có lý do được PM/khách hàng chấp nhận); browser 0 console.error + ảnh đủ.
- Nếu còn Blocked/Fail: verdict **FAIL/Blocked**, không sign-off, ghi chính xác lỗi/tái hiện/owner.

## 5. Báo cáo
Trả về: verdict, AC Pass/Blocked/Fail/N/A, tổng lượt test PASS, danh sách bug mới (nếu có), version TR mới, ảnh đã nhúng, lệnh chưa chạy được + lý do, và khuyến nghị PM.

## 6. Môi trường và bằng chứng sẵn có (2026-12-14)
- Infra thật đang chạy: `openerp-postgres-primary` 5432 (`openerp`/`openerp_dev_password`), `openerp-redis` 6379 (`openerp_redis_password`), `openerp-kafka` 9092, `openerp-minio` 9000 (admin `openerp_minio_admin`), `openerp-vault` 8200; `openerp-postgres-replica` 5433 và `openerp-pgbouncer` 6432 bật bằng profile `replica`/`pgbouncer` nếu cần.
- Image web/backend on-prem có sẵn: `openerp-web-onprem:1.0.0`, `openerp-backend-onprem:1.0.0`; `agent-browser` có sẵn cho Desktop/Mobile. Nếu không chạy được web on-prem, ghi rõ và dùng dev web (`npm --prefix src/frontend/web start`) nhưng vẫn phải đủ ảnh Desktop/Mobile.
- Bằng chứng Wave 4/5 để đối soát (không thay thế retest độc lập): `S21-033_00/01/02` (W4-A 159/159), `S21-033_10..13` (W4-B SDK/Q13/T21 lần đầu), `S21-033_20` (docs), `S21-034_*` (W5-A rollout 9/9, DIRECT runtime, regression 65/65, retirement switch, summary), `S21-036_00` (D-20 legacy path fix), `S21-037_01` (D-21 test 3/3 + targeted core 20/20), `S21-037_00` (T21 3-container **PASS** toàn bộ M-10/M-11/T21-11/T21-08(a/b/c)), `S21-038_00` (BUG-328 RLS parity).
- **Hotfix đã vào cây:** D-20 tách legacy endpoint thành `POST /api/v1/{pluginId}/internal/entity-write` (employee/catalog) + Core proxy gọi `forwardLegacyEntityWrite`; D-21 thêm cột `id`/`created_at` + unique index cho inbox employee/catalog (V1.2.2/V1.1.2); BUG-328 migration RLS `V1.0.2` document-template. QA phải test trên code hiện hành, không dùng log PASS cũ thay retest.
- **T21-15/M-12:** Phương án B đã được người dùng duyệt tại CONF 1.3 (A1, 2026-12-12): `ack-timeout=1800s` > ngân sách retry/DLQ ~1055s + ops replay; residual hẹp target có data trong khi form `FAILED` được chấp nhận, không mở `LATE_APPLIED`. QA kiểm config/startup fail-closed/job + tests, không cần chờ 30 phút thật nếu có bằng chứng cấu hình và unit/integration test.
- Lưu ý `.gitignore` dòng 33 (`logs/`) làm log evidence không hiện trong `git status`; PM sẽ `git add -f` khi commit. QA cứ ghi log/ảnh bình thường.
