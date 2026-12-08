# BUG-319 — `max(version)` trên `flyway_schema_history` so sánh chuỗi: doctor báo 9.1.0 thay vì 10.2.1; migration guard có thể bỏ sót DB-ahead

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-319 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — migration guard của upgrade dùng cùng truy vấn nên có thể không phát hiện DB mới hơn app; doctor AC-S20-12 xuất sai phiên bản migration / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / PostgreSQL 16.16; DB `openerp_qa_s20c` (Flyway 55 migration → `10.2.1`) |
| Input / dependency / write scope | `AC-S20-10`, `AC-S20-12`; `ADR-S20-003`; `DES-DB-S20-001` §5 / `TASK-594` / `scripts/onprem/doctor.mjs`, `scripts/onprem/upgrade.mjs` |

## 1. Hiện tượng và hệ quả

`doctor.mjs` và `upgrade.mjs` lấy phiên bản Flyway bằng:

```sql
select max(version) from flyway_schema_history;
```

Cột `flyway_schema_history.version` là `character varying(50)`, nên `max()` là **so sánh chuỗi**. Với DB đã migrate tới `10.2.1` nhưng có migration `9.1.0`, kết quả trả **`9.1.0`** (vì `'9' > '1'` theo lexicographic). Doctor xuất `flyway=9.1.0`; migration guard so `9.1.0` với target `10.2.0` nên không phát hiện DB đang ở `10.2.1` (DB-ahead). Trong tình huống app cũ hơn DB, guard có thể cho qua thay vì từ chối `MIGRATION_GUARD_DB_AHEAD_OF_APP`.

## 2. Tái hiện

1. DB `openerp_qa_s20c` đã migrate 55 file, `flyway_schema_history` phiên bản mới nhất theo `installed_rank` là `10.2.1`.
2. Chạy `node scripts/onprem/doctor.mjs --bundle=logs/sprint20-qa/bundle --out=logs/sprint20-qa/doctor-qa-db.json` với `OPENERP_DB_NAME=openerp_qa_s20c`.
3. Quan sát `flyway=9.1.0` trong report.
4. So sánh SQL:
   - `select max(version) from flyway_schema_history;` → `9.1.0`
   - `select version from flyway_schema_history order by installed_rank desc limit 1;` → `10.2.1`

## 3. Actual và expected

- **Actual:** doctor/guard lấy `9.1.0`; migration guard so sánh sai; có thể bỏ qua DB-ahead.
- **Expected:** lấy phiên bản cao nhất theo thứ tự ngữ nghĩa (ví dụ `order by installed_rank desc limit 1`, hoặc parse semver rồi max); doctor xuất `10.2.1`; guard từ chối khi DB version > app version.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / PostgreSQL 16.16 / `openerp_qa_s20c` | `max(version)` = `9.1.0`; latest `installed_rank` = `10.2.1`; doctor = `9.1.0` | **Fail — Open** | `logs/sprint20-qa/migration-version-evidence.log`, `doctor-qa-db.json`; QA 2026-12-08 |
| Lần 2 / QA `TR-S20-001` **1.1** / D2 rebuild / `qa2-postgres` DB `10.3.3` | `doctor.mjs` → `flyway=10.3.3` (1.139 byte, bundle 1.0.0/5 image, che secret); `upgrade.mjs` với bundle giả `flyway_max_version=10.2.0` trên DB `10.3.3` → exit **60** `MIGRATION_GUARD_DB_AHEAD_OF_APP`; `backup verify` báo `flyway=10.3.3` | **Pass — Done (QA)** | `logs/s20qa2/doctor.json`, `logs/s20qa2/upgrade-dbahead.log`, `logs/s20qa2/verify.log`; QA 2026-12-08 |

Yêu cầu sửa:
- Thay truy vấn ở `doctor.mjs`/`upgrade.mjs` bằng `order by installed_rank desc limit 1` hoặc max semver đã parse; dùng cùng hàm so sánh cho guard.
- Thêm test negative: DB `10.2.1`, app target `10.2.0` → guard phải exit 60 `MIGRATION_GUARD_DB_AHEAD_OF_APP`; doctor báo đúng `10.2.1`.
- QA retest doctor/upgrade trên DB sạch và DB-ahead.

## 5. Bàn giao

Files: `scripts/onprem/doctor.mjs`, `scripts/onprem/upgrade.mjs`, test liên quan. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Query | `doctor.mjs` và `upgrade.mjs` dùng `select version ... where success order by installed_rank desc limit 1` |
| Doctor | DB D2 (Flyway 59 migration → `10.3.3`) → `doctor.json flyway=10.3.3` |
| Negative guard | bundle giả `flyway_max_version=10.2.0` trên DB `10.3.3` → exit **60** `MIGRATION_GUARD_DB_AHEAD_OF_APP` |
| Semver compare | `upgrade.mjs` so tuple số, không so chuỗi |

Evidence: `logs/sprint20-d2/doctor.json`, `logs/sprint20-d2/` upgrade guard output.
