# HANDOFF-S21-077 — Developer: reconcile nhãn grep-evidence sau option (b) + B5/B6

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | `00_HANDOFF-S21-077` / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản | **In Review / Testing 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`; không đánh Pass thay QA |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` |
| Baseline | git HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, branch `feat/sprint-21-plugin-direct-db`; **working tree hiện hành** (read-only với source; không sửa code nghiệp vụ) |
| Run ID / thời điểm | `S21-063_20261214T173116Z` (UTC, do script tự phát) — lưu dưới tên evidence `S21-077_20261214T173116Z_*` |
| Đầu vào | Work order PM (S21-077, narrow scope); `ADR-S21-004` 1.5 §14.1.8.1/.3 (option b, zero data-access EXEMPT, dòng 11 saved-view = allowlist payload), B6 `retiredDataDisposition()`; `TP-S21-001` 1.1 §11 / V-S21-98 |
| Write scope đã dùng | `scripts/qa/s21/s21_grep_evidence.sh`; `08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md` (**chỉ mô tả lệnh §11**); `08_testing/evidence/logs/S21-077_20261214T173116Z_*`; file handoff này. KHÔNG sửa TR, design/ADR/rules, code nghiệp vụ, item khác, không commit/push |

## 1. Tóm tắt

Chỉnh classification/log/counter của script để phản ánh đúng end-state option (b) + B5/B6. **Không suppress hit thật**: chỉ đưa 2 nhóm known-benign vào bucket có tên (A5/B6 control-plane deny; allowlist payload field). Fresh run cho đúng 4 count mục tiêu = 0.

| Bucket / count | Trước | Sau | Ý nghĩa |
| :--- | ---: | ---: | :--- |
| `DATA_CALLSITE_COUNT` | 0 | **0** | REST data call-site chưa đối chiếu |
| `STRING_BASED_HIT_COUNT` | 0 | **0** | Data access dạng chuỗi |
| `REVIEW_UNCLASSIFIED_COUNT` | 14 | **0** | 14 dòng trước đó bị bỏ ngỏ → đã gán nhãn |
| `EXEMPT_HIT_COUNT` | 1 | **0** | Không còn exemption cho data access (§14.1.8) |
| `DENY_PATTERN_CONTROL(A5/B6)` | (không có) | **16** | Control-plane deny — **KHÔNG phải call-site** |
| `ALLOWLIST_PAYLOAD_FIELD` | (không có) | **1** | `plugin.json` `"name":"columns"` = payload field |
| `LOGICAL_DATA_GROUP_COUNT` | 0 (giả do lỗi shell) | **0** (thật) | Xem mục 4 |

`INFRA_EXEMPT_5_3` giữ nguyên: 10 outbound HTTP call-site (MinIO/OCI/Vault/Captcha/Blob/S3/PluginCredential/PluginDbBackupArtifact), không đổi.

## 2. File đã sửa

- `scripts/qa/s21/s21_grep_evidence.sh` — (a) comment reconciliation bổ sung §14.1.8/B5/B6; (b) rule `DENY_PATTERN_CONTROL(A5/B6)` trong `classify_rest`, **scope theo 2 file + shape deny cụ thể** (Regex `Pattern.compile(...)`, `DISPATCH_SEGMENT`/`LEGACY_ENTITY_WRITE` trong `PluginInternalCommandPaths.java`; message 410/404 trong `PluginInProcessGateFilter.java`) nên call-site mới thêm vào 2 file này vẫn bị `DATA_CALLSITE`/`REVIEW_UNCLASSIFIED` bắt; (c) bucket/count mới `DENY_PATTERN_CONTROL_COUNT` + block liệt kê; (d) saved-view `EXEMPT_NON_DATA_JSON_FIELD` → `ALLOWLIST_PAYLOAD_FIELD(saved-view columns)`, `EXEMPT_API_PAYLOAD_KEY` → `ALLOWLIST_PAYLOAD_FIELD(api response key)`, thêm `ALLOWLIST_PAYLOAD_FIELD_COUNT`; (e) NOTE §14.1.7 (a) `createNativeQuery` thay bằng NOTE option (b); (f) summary log thêm các count mới; (g) sửa lỗi shell `GROUPS` (xem mục 4).
- `docs/sprints/sprint_21_plugin_direct_db/08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md` — **chỉ** thêm 1 dòng mô tả lệnh canonical trong §11 (script + kỳ vọng 6 count). Không đổi test case, không đổi status, không đụng TR.
- Evidence (5 file, đã `git add -f` vì root `.gitignore:33 logs/`, **chưa commit**): `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-077_20261214T173116Z_{00_baseline,00_summary,01_rest_data_callsites,02_string_based_data_access,03_entity_repository_inventory}.log`.

## 3. Lệnh đã chạy + kết quả thật

```bash
cd D:/Projects/open-erp
bash -n scripts/qa/s21/s21_grep_evidence.sh                          # SYNTAX_OK
bash scripts/qa/s21/s21_grep_evidence.sh /tmp/pm-grep-labels          # 5 log, EXIT 0, KHÔNG stderr
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs \
  docs/sprints/sprint_21_plugin_direct_db/08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md
# => {"markdownFiles":1,"checkedLinks":10,"checkedItems":682,"checkedDocumentIds":1,"errors":[]} EXIT=0
```

Trích từ fresh log (không fabrication):

```
DATA_CALLSITE_COUNT=0
REVIEW_UNCLASSIFIED_COUNT=0
DENY_PATTERN_CONTROL_COUNT=16
STRING_BASED_HIT_COUNT=0
EXEMPT_HIT_COUNT=0
ALLOWLIST_PAYLOAD_FIELD_COUNT=1
LOGICAL_DATA_GROUP_COUNT=0
attendance ... office-webapp: createNativeQuery/select-from lines=0  (9/9 plugin)
TOTAL @Entity=85 / PanacheRepositoryBase=59 / @RegisterEntity=83 / @PluginEntity=0
```

Phân rã `DENY_PATTERN_CONTROL_COUNT=16`: **13** `Pattern.compile(...)` B6 trong `PluginInternalCommandPaths.java` dòng 54–57 (RETIRED_PROXY 410) + 62–70 (REMOVED_ENDPOINTS 404), **2** hằng A5 (`DISPATCH_SEGMENT`, `LEGACY_ENTITY_WRITE`), **1** message 410 tại `PluginInProcessGateFilter.java:96`. Lưu ý trung thực: file định nghĩa thêm 2 pattern fanout (dòng 71–72) nhưng **không nằm trong candidate set** của broad grep §11.1 nên không xuất hiện trong bản log này. `ALLOWLIST_PAYLOAD_FIELD=1` = `plugins/attendance/plugin.json:1282` `"name": "columns"` — đúng ADR §14.1.8.3 dòng 11.

## 4. Lỗi script phát hiện thêm (nằm trong write scope, đã sửa)

`GROUPS` là biến đặc biệt readonly của Bash (danh sách group-ID). Lệnh `GROUPS="$(mktemp)"` gán thất bại → `$GROUPS` expand thành `197609`, gây `sort/cut: cannot read: 197609` ở mọi lần chạy và `LOGICAL_DATA_GROUP_COUNT` luôn `0` giả. Đổi tên biến thành `DGRPS`; fresh run không còn stderr, count = 0 thật (không có `DATA_CALLSITE` nào). Đây là plumbing của script evidence, **không** phải business logic.

## 5. Chưa chạy / rủi ro / việc tiếp theo

- **Không chạy** build/verify, test PostgreSQL/Redis/Kafka thật, browser dual-mode, load test; **không** sửa TR — đúng phân quyền QA. Không H2, không `.spec.ts`.
- **QA**: chạy lại script trên baseline do PM chốt; đọc `DENY_PATTERN_CONTROL(A5/B6)` là control-plane denial, **không** tính vào AC-S21-18 call-site; đối chiếu `ALLOWLIST_PAYLOAD_FIELD` với ADR §14.1.8.3 dòng 11; cập nhật **cùng** `TR-S21-001` (tăng version), giữ một TR canonical.
- **Rủi ro giải thích**: (1) AC-S21-19 vẫn **Blocked** tới khi V-S21-98/99/100 (live PU PoC trên PG thật) PASS trong TR — script static không tự chứng minh runtime; (2) classification chỉ gán nhãn shape deny đã biết, hit mới/khác shape vẫn lộ ra `REVIEW_UNCLASSIFIED`/`DATA_CALLSITE` → không che giấu vi phạm; (3) `S21-077_*` là tên evidence của handoff này, bên trong log `run_id` vẫn là `S21-063_*` (định danh scanner TASK-639) — PM/QA đối chiếu theo timestamp `20261214T173116Z`.
- **PM**: đối chiếu reservation ID `S21-077`; giữ evidence staged (chưa commit) để review; không tự đóng gate thay QA.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | Reclassify A5/B6 deny + saved-view allowlist, cập nhật NOTE option (b), sửa lỗi biến `GROUPS`, thêm count/bucket; fresh run 4 count mục tiêu = 0 | Work order PM S21-077; `sdlc-developer`; Self-reviewed; KHÔNG commit/push |
