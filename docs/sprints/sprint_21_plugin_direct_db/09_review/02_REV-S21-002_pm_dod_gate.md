# REV-S21-002 — PM DoD Gate Sprint 21

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S21-002 / PM DoD gate / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **PASS — Sprint 21 DONE/CLOSED (technical)** / **2.0** / 2026-12-14 (QA `TR-S21-001` 1.6 **PASS sign-off**: 16 AC Pass/0 Fail/0 Blocked/1 N/A; BUG-326/327/328/329 Resolved; 0 Critical/High mở) |
| Owner / người quyết định | `sdlc-pm` / PM (không thay QA sign-off, không thay khách hàng) |
| Baseline | `feat/sprint-21-plugin-direct-db` `bd8b9f4b6989b26ebf32659e6e67138d3133d8bd` + working tree Sprint 21 (sẽ commit theo chỉ thị người dùng) |
| Input | [READ-S21-001](../00_READING_GUIDE.md) 1.24; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [REV-S21-001](01_REV-S21-001_independent_design_review.md) **1.6 PASS**; [TP-S21-001](../08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md) 1.0; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **1.6 PASS sign-off**; [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) 0.4 Resolved; [BUG-327](../07_items/BUG-327_platform_catalog_route_shadow.md) 0.3 Resolved; [BUG-328](../07_items/BUG-328_document_template_direct_rls_parity.md) **Resolved**; [BUG-329](../07_items/BUG-329_document_template_v101_checksum_upgrade_block.md) **Resolved**; [HANDOFF-S21-030…040](../07_items/); `S21-033_*`, `S21-034_*`, `S21-036_*`, `S21-037_*`, `S21-038_*`, `S21-039_*`, `S21-040_*` |
| Phạm vi | Đối soát DoD bước 09: CONF/DES, truy vết AC, item/severity, QA/TR canonical, evidence, tài liệu, rule amendment, residual |
| Ngoài phạm vi | Sửa code/design/TR; QA sign-off (do QA thực hiện); nghiệm thu khách hàng; release/tag |

## 1. Kết luận

**PM DoD: PASS.** Sprint 21 đủ điều kiện **DONE/CLOSED (technical)** tại baseline 2026-12-14; không tuyên bố thay chữ ký nghiệm thu khách hàng.

- QA `TR-S21-001` **1.6 PASS — sign-off**: **16 AC Pass / 0 Fail / 0 Blocked / 1 N/A** (`AC-S21-16` N/A theo DES-UI 0.8), **0 Critical/High bug mở** (BUG-326/327/328/329 Resolved), 7/7 flow Pass, T21-01…15 Pass.
- **Test:** 1.6 chạy lại **57 test PASS** (document-template 16 + Core targeted 41) + T21 3-container `T21_3CONTAINER_E2E_RESULT=PASS`; giữ bằng chứng 1.5 **427 test PASS** (SDK 58, 9 plugin 282, Core targeted 84, observability 3), Q13 `Q13_E2E_RESULT=PASS`; browser 11 ảnh desktop/mobile, 0 console.error, overflow 0; secret/PII scan mới 0.
- **BUG-329 (High):** W9 revert `V1.0.1` đúng checksum `28ef…`, thêm Core `V11.0.5` grant **column-level `SELECT (id)`** trên `public.tenants`, `TenantDatasourceService.grantTenantLookup`; QA tái lập đúng kịch bản fail 1.5 → upgrade áp `V1.0.2`, **16/16 policy `op_plugin_tenant()`**, history `1.0.0/1.0.1=28ef/1.0.2=34ea`, DIRECT bound 6 row/3 ACTIVE, unbound/spoof 0 → **Resolved**.
- **BUG-328 (High):** migration `V1.0.2` + fresh install 16/16 + upgrade parity → **Resolved**.
- **DIRECT 9/9:** mode API 9/9 (36/36 HTTP 200), ledger 9/9 GATEWAY sau rollback, runtime 9/9 pool thật `generation=1`, 0 fallback/retired; employee/catalog/org/form/workflow/attendance/document-template/in-app-notification/office-webapp đọc DIRECT 200.
- **Dual-mode/contract:** 10 `api_*_v`, PII allowlist A2, 9 manifest schema 2.1 `DIRECT`, `LEGACY_NAMED_QUERY_CALL_SITES=0`; T21-11 OUTBOX→Kafka→dispatch→target settlement OK + idempotent; T21-08(a/b/c) PROXY rollback + 410 retirement.
- **Design:** `REV-S21-001` 1.6 PASS (0 Critical/High/Medium; 4 Low `S-36`..`S-39` đã đóng vào TASK-627/628).
- **Residual:** OBS-01…OBS-09 và D-16 (plugin.key static — 9/9 DIRECT chứng minh bằng 9 runtime container, in-process bundle không fanout mode per-plugin) ở backlog Sprint 22; không có Critical/High.

## 2. Gate checklist

| Gate | Kết quả | Bằng chứng / ghi chú |
| :--- | :--- | :--- |
| 00–04 CONF: scope/AC có nguồn duyệt, phiên bản | **PASS** | CONF-S21-001 1.3 Approved Q1–Q14 + A1 (M-12 B)/A2 (PII views)/A3 (100% S-30 & infra); nguồn người dùng 2026-12-08/12 qua phiên chính |
| 05–06 DES: đủ DB/API/UI để code; review độc lập | **PASS** | `REV-S21-001` 1.6 PASS (0 Critical/High/Medium); SOL 1.0, ADR-001 0.9, ADR-003 1.2, DES-ARCH 0.12, DES-DB 0.12, DES-API 1.4; DES-UI 0.8 N/A |
| Truy vết AC → design → item → test/TR | **PASS** | 17 AC: 16 Pass/1 N/A; TR 1.6 §2 ma trận AC↔TC↔evidence; 7 flow Pass |
| Mỗi item có file riêng, trạng thái/severity/dependency | **PASS** | 45 item `07_items/` (`FEAT-71…74`, `TASK-596…630`, `REFACTOR-7…9`, `BUG-326…329`); High-scope Done/Resolved; backlog Low/Medium ghi owner |
| Đúng một TR canonical, version/lịch sử, ảnh nhúng | **PASS** | `TR-S21-001` **1.6** duy nhất; lịch sử 1.0–1.6 giữ nguyên; 11 ảnh desktop/mobile nhúng §5 F-07b |
| Không còn Critical/High bug mở | **PASS** | BUG-326/327/328/329 đều **Resolved**; 0 High/Critical |
| Không còn item High-scope mở/Blocked | **PASS** | TASK-609/611/612/621/622/623/625/626/627/629 Done/Resolved theo QA 1.6; AC-S21-13 Pass |
| Medium/Low còn lại có lý do/owner/backlog | **PASS** | OBS-01…OBS-09 + D-16: owner Developer/Frontend/Architect/QA; backlog Sprint 22 |
| User guide / deployment guide / developer guide đồng bộ | **PASS** | User guide N/A (không UI); deployment guide + developer guide đã sync (TASK-613/614); `check-docs` 51 file/1885 link/0 error |
| Rule amendment TASK-615 có nguồn duyệt/ngày/hiệu lực | **PASS** | Người dùng duyệt 2026-12-08; AGENTS #24 + `agent_architect.md` §2.7; ADR-S21-003 1.2 |
| Không commit/push ngoài chỉ thị | **PASS** | Chỉ commit/push sau khi người dùng yêu cầu (phiên chính 2026-12-14) |

## 3. Điều kiện đóng và residual

- **Đóng kỹ thuật:** QA sign-off TR 1.6; 0 Critical/High; 0 AC Blocked/Fail; T21-01…15 Pass; ảnh/secret scan đạt; docs đồng bộ; `check-docs` 0 error.
- **Residual theo dõi (không chặn đóng):**
  - `OBS-08` T21 cold-start `form.insert` 503 ở 2 lần chạy đầu (warm 200 trong 4.6s; clean rerun PASS) — owner Developer/QA, backlog warm-up/cold-start.
  - `OBS-04` UI hiện hữu còn key i18n thô/thiếu Stable ID search/theme/language/touch 26–28px — owner Frontend, backlog Sprint 22 (không thuộc UI Sprint 21).
  - `D-16` `plugin.key` static: 9/9 DIRECT chứng minh bằng 9 runtime container; in-process bundle không thể fanout mode per-plugin — owner Architect, backlog.
  - `OBS-05/06` contract alignment 401/fanout key — owner Architect/Developer, backlog.
  - `OBS-09` container-mode boot với manifest cũ cần seeder refresh `plugin_versions.manifest` trước bootstrap (nếu không fail-closed) — owner Developer/Architect, backlog.
  - PgBouncer transaction pooling không hỗ trợ (dùng session); plugin migration SQL cần `.gitattributes -text` (đã bổ sung `plugins/*/migrations/*.sql -text`).
- **Không tuyên bố:** release production, chữ ký khách hàng, hoặc QA cho Sprint 22.

## 4. Quyết định PM

- **Sprint 21: DONE/CLOSED (technical) 2026-12-14.** QA sign-off TR 1.6; 0 High/Critical; AC đạt; residual OBS-01…09/D-16 chuyển backlog có owner.
- Chấp thuận các quyết định trong sprint: **D-19** TOC filter, **D-20** legacy endpoint plugin-scoped, **D-21** inbox system columns + Core legacy dispatch, **D-22** (W9) migration immutability + quyền `SELECT (id)` tối thiểu.
- Cho phép commit/push nhánh `feat/sprint-21-plugin-direct-db` và tạo PR `develop` theo chỉ thị người dùng; không tạo release/tag/merge tự động.
- Chuyển `TASK-611/609/612/621/622/623/625/626/627/629/613/614/615` sang **Done**; `BUG-326/327/328/329` **Resolved**; `TASK-624` giữ backlog Low.

## 5. Nguồn và lịch sử

- QA: `TR-S21-001` 1.6 §1/§2/§5/§6/§8/§10; logs `S21-040_01..08`, `S21-035_*`; screens `S21-035_06..10`.
- Dev: `HANDOFF-S21-033/034/035/038/039/040`; logs `S21-033_*`, `S21-034_*`, `S21-036_00`, `S21-037_00..02`, `S21-038_00`, `S21-039_00`.
- Docs: `check-docs.mjs` 51 file/1885 link/666 item/0 error.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM DoD gate lần 1: **NOT PASS** — BUG-326 High mở, 7 AC Blocked, TASK-611/609/612 runtime Blocked, QA FAIL/Blocked không sign-off; giữ sprint mở; tạo TASK-621; nêu thứ tự xử lý | TR-S21-001 1.0; BUG-326 0.1; TASK-609/610/611/612/618; REV-S21-001 1.3; CONF 1.1 |
| 1.1 | 2026-12-08 | Re-check sau QA TR 1.2: 227 lượt test PASS (202 unique); vẫn **NOT PASS** — BUG-326 High, 7 AC Blocked, TASK-611/621 + runtime TASK-609/612 Blocked; QA không sign-off | TR-S21-001 1.2; BUG-326 0.1; TASK-609/610/611/612/618/621; CONF 1.1 |
| 1.2 | 2026-12-09 | Re-check sau QA TR 1.3: BUG-326 **Resolved** (32/32 retest PASS, 0 High bug), 259 lượt test PASS; vẫn **NOT PASS** — 7 AC Blocked, TASK-611/621 + runtime TASK-609/612 High-scope chưa Done, DES-API 1.1 addendum chưa Design ready; QA không sign-off | TR-S21-001 1.3; BUG-326 0.4; ADR-S21-003 1.1; DES-API 1.1; TASK-611/612/618/621/609; HANDOFF-S21-019 |
| 1.3 | 2026-12-09 | Bổ sung sau HANDOFF-S21-019: TASK-611 final mode API 5/5 + regression 29/29, TASK-609/612 cập nhật 0.3; tách TASK-622 (Core companion)/TASK-623 (target applier)/TASK-624 (UI backlog); 37 item; DES-ARCH 0.9/DES-DB 0.9/DES-API 1.2 vẫn Draft/Design ready NOT READY; **NOT PASS** do 7 AC Blocked + High-scope/runtime | DES-ARCH 0.9; DES-DB 0.9; DES-API 1.2; TASK-611 0.4; TASK-609/612 0.3; TASK-622/623/624 0.1; HANDOFF-S21-016/019; TR-S21-001 1.3 |
| 1.4 | 2026-12-09 | Reviewer **REV-S21-001 1.4 FAIL** (M-10/M-11/M-12 High; M-13/M-14 Medium; S-27…S-32); PM mở **HANDOFF-S21-023** cho Architect; **M-12 late-success là residual mới, chưa được duyệt, cần người dùng quyết định**; Design ready NOT READY; DoD tiếp tục **NOT PASS** | REV-S21-001 1.4; HANDOFF-S21-023; CONF 1.2; TASK-621/622/623; TR-S21-001 1.3 |
| 1.5 | 2026-12-09 | Local V11 drill: DB 11.0.4, 9/9 credential/binding APPLIED, **8/9 mode API + rollback**, catalog 404 **BUG-327 High**, DIRECT read 0/9 **TASK-625 High**; Architect DES 0.10/0.10/1.3; reviewer **REV 1.5 FAIL** (M-12 pending user, M-14 TASK refs, S-33…S-35); 39 item; **NOT PASS** | HANDOFF-S21-021/023/025; `S21-021_05/06/07/09`; REV 1.5; BUG-327; TASK-625; DES 0.10/0.10/1.3 |
| 1.6 | 2026-12-09 | QA `TR-S21-001` 1.4: **161 lượt retest PASS**, BUG-327 **Resolved**, M-10/M-11 Pass, 9 AC Pass/7 Blocked/1 N/A; còn T21-08/T21-11/T21-15 + TASK-625/626/627 Blocked; DES-ARCH 0.11/DES-DB 0.11/SOL 0.9; 41 item; DoD **NOT PASS** | TR 1.4; BUG-327; TASK-625/626/627; REV 1.5; DES 0.11/0.11/1.3; SOL 0.9 |
| 1.7 | 2026-12-14 | Wave 4–5 + D-20/D-21 + BUG-328: 9/9 DIRECT runtime, T21 PASS, Q13 PASS; QA **TR 1.5 FAIL/Blocked** do BUG-329 (checksum drift); DoD **NOT PASS**; PM mở W9 HANDOFF-S21-039 | TR 1.5; `S21-034/036/037/038`; BUG-329; HANDOFF-S21-034/038/039 |
| 2.0 | 2026-12-14 | QA **TR 1.6 PASS sign-off**: 16 AC Pass/0 Fail/0 Blocked/1 N/A; BUG-328/329 **Resolved**; 57 test retest PASS + 427 test 1.5 + Q13/T21 PASS; browser 11 ảnh 0 console.error; check-docs 0 error; **PM DoD PASS — Sprint 21 DONE/CLOSED (technical)**; residual OBS-01…09/D-16 backlog | TR 1.6; `S21-039_00`, `S21-040_01..08`; HANDOFF-S21-039/040; `check-docs` |
