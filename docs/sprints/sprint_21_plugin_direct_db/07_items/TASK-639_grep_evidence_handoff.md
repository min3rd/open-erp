# TASK-639 — Grep/scan evidence zero-REST + zero string-based + handoff QA

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-639 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — grep/scan evidence zero-REST + zero string-based; HANDOFF-S21-063b/077; QA re-run S21-080_* 0/0/0/0/0, entity 85/59/83/0; AC-S21-18/19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-18/19); `ADR-S21-004` 1.2 V-S21-81/83 + §4.2.2/§4.3/§5.2/§5.3; `TP-S21-001` 1.1 mục 11; `EVID-REOPEN-001` 0.1 |
| depends_on / blocks | Tất cả code waves (`REFACTOR-10`, `TASK-631…636`) / blocks QA retest, PM DoD |

## Mục tiêu / AC
Tạo script/evidence tái hiện được cho QA: (1) grep REST data call-site = 0 — quét **cả** `@Path` resource declarations **lẫn** path-string call sites (`HttpClient`/gateway `baseUrl + path`) trên `src/backend`, `plugins`, `src/plugin-gateway`, `src/frontend`, đối chiếu deletion list §4.3 + allowlist A1–A9 + exemption §5.3; (2) grep string-based data access = 0 (`PluginSqlQuery`, SQL builder, `queryPage` string, `plugin.json` `"table"|"columns"|"operation"`, `ResponseKey` map cho data) theo miễn trừ DES-DB; (3) danh mục entity/repository đã convert theo 9 plugin + build PASS. Ghi baseline/working tree/lệnh/thời điểm/kết quả vào log dưới `08_testing/evidence/logs/` (Developer chỉ tạo log, KHÔNG sửa TR — QA làm).

## Write scope (chỉ)
`scripts/**` (grep/scan), `08_testing/evidence/logs/**` (log mới tên `S21-043_*`), `07_items/00_HANDOFF-S21-04x_dev_*.md` (handoff). KHÔNG sửa `08_testing/02_TR-S21-001*` (QA owner), design docs, rules.

## Output
Script + log grep evidence, danh mục entity/repository, dev handoff cho QA với baseline/file/lệnh/đã-chưa chạy/rủi ro.

## Kiểm chứng
Script chạy lại được, output có số đếm = 0 cho 2 grep; build PASS; log không chứa secret; QA đối soát trong TR.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
