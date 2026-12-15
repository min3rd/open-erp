# REV-S21-002 — PM DoD Gate Sprint 21

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S21-002 / PM DoD gate / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **CLOSED — PM DoD PASS + Customer acceptance ghi nhận; Sprint 21 scope mở lại CLOSED 2026-12-15** / **5.0** / 2026-12-15 (QA `TR-S21-001` 3.0 PASS sign-off: 19 AC Pass / 0 Fail / 0 Blocked / 1 N-A; 0 Critical/High bug; 68 item file đối soát Done/Resolved/Deferred, 0 High mở; guides/check-docs 0 error). Verdict 2.0/3.0/4.0 giữ lịch sử; chi tiết đóng tại §8. |
| Owner / người quyết định | `sdlc-pm` / PM (không thay QA sign-off; ghi nhận nghiệm thu khách hàng từ chỉ thị người dùng, không tự ký thay) |
| Baseline | `feat/sprint-21-plugin-direct-db` HEAD `20dbe9d6` (working tree sạch; QA 3.0 chạy trên baseline `931df4fd` + working tree reopen, phần reopen đã được commit trong `20dbe9d6`; closure chỉ sửa docs, PM không commit) |
| Input | [READ-S21-001](../00_READING_GUIDE.md) 1.28; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.6; [REV-S21-003](05_REV-S21-003_independent_design_recheck.md) **1.5 PASS**; [TP-S21-001](../08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md) 1.1; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **3.0 PASS sign-off**; [HANDOFF-S21-080](../08_testing/00_HANDOFF-S21-080_qa_signoff.md); [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md)…[BUG-329](../07_items/BUG-329_document_template_v101_checksum_upgrade_block.md) **Resolved**; handoffs dev `044…082`; evidence `S21-080_*` |
| Phạm vi | Đối soát DoD bước 09: CONF/DES, truy vết AC, item/severity, QA/TR canonical, evidence, tài liệu, rule amendment, residual, closure |
| Ngoài phạm vi | Sửa code/design/TR; QA sign-off (do QA thực hiện); release/tag/commit/push |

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

> **Cập nhật mở lại 2026-12-14 (bản 3.0):** các mục 1–4 dưới đây là **verdict của scope cũ 1.3** (`TR 1.6 PASS`, `DONE/CLOSED technical`), giữ làm lịch sử theo chỉ thị người dùng 2026-12-14 đảo Q6/Q7. **Verdict hiện hành nằm ở mục 6.** Không dùng mục 1–4 để tuyên bố scope mới đạt.

## 4. Quyết định PM (scope cũ 1.3 — lịch sử)

- **Sprint 21: DONE/CLOSED (technical) 2026-12-14.** QA sign-off TR 1.6; 0 High/Critical; AC đạt; residual OBS-01…09/D-16 chuyển backlog có owner.
- Chấp thuận các quyết định trong sprint: **D-19** TOC filter, **D-20** legacy endpoint plugin-scoped, **D-21** inbox system columns + Core legacy dispatch, **D-22** (W9) migration immutability + quyền `SELECT (id)` tối thiểu.
- Cho phép commit/push nhánh `feat/sprint-21-plugin-direct-db` và tạo PR `develop` theo chỉ thị người dùng; không tạo release/tag/merge tự động.
- Chuyển `TASK-611/609/612/621/622/623/625/626/627/629/613/614/615` sang **Done**; `BUG-326/327/328/329` **Resolved**; `TASK-624` giữ backlog Low.

## 6. DoD Gate — scope mở lại 2026-12-14 (bản 3.0)

**Verdict: NOT PASS. Sprint 21 KHÔNG đủ điều kiện đóng cho scope mới.** Không tuyên bố DONE/CLOSED, không commit/push/PR/tag/release. Không thay QA sign-off (QA TR 2.1 = FAIL/Blocked) và không thay nghiệm thu khách hàng (Pending).

### 6.1. Nguồn quyết định
Chỉ thị trực tiếp người dùng 2026-12-14 (`RAW-S21-002` mục 1) đảo Q6 (Entity/Repository, bỏ string table/column) & Q7 (cross-plugin data gRPC/Kafka, xóa REST) + câu hỏi "auto scale nổi không?". Scope `CONF-S21-001` 1.4; design `ADR-S21-004` 1.4 + `REV-S21-003` 1.4 PASS (0 Critical/High/Medium design finding); rule #24/§2.7/§35 áp verbatim có nguồn/ngày/baseline.

### 6.2. Gate checklist (scope mới)

| Gate | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| 00–04 CONF scope/AC có nguồn | **PASS (nguồn = chỉ thị người dùng)** | `CONF-S21-001` 1.4; AC-S21-08/10/13 viết lại, AC-S21-18/19/20 mới; không AC nào bị hạ |
| 05–06 DES đủ code + review độc lập | **PASS** | `REV-S21-003` 1.4 PASS; ADR 1.4; SOL 1.3; DES 0.15/0.16/1.7/0.9.1 |
| Truy vết AC → design → item → test/TR | **PARTIAL** | 20 AC có ô kết quả trong TR 2.1; nhưng AC-S21-19 Blocked, AC-S21-20 KHÔNG |
| Item file riêng / severity / dependency | **PASS** | `07_items/` 24 item mới (`REFACTOR-10`, `TASK-631…646`) + reservation; 682 items checked, 0 duplicate |
| Đúng một TR canonical, version/lịch sử | **PASS** | `TR-S21-001` **2.1**, 1 file duy nhất; lịch sử 1.0–2.0 giữ; ảnh/evidence nhúng (backend-only, không ảnh UI giả) |
| REST cross-plugin = 0 (AC-S21-18) | **PASS (số đếm)** | PM + QA re-run `s21_grep_evidence.sh`: `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0` |
| Entity/Repository type-safe (AC-S21-19) | **BLOCKED** | 82 `@Entity`/59 `PanacheRepositoryBase`/82 `@RegisterEntity`/0 `@PluginEntity` (9 plugin); nhưng **live PU PoC V-S21-98/99 chưa chạy** — executor là fixed bound-statement (ADR 1.4 (a)), không tuyên bố "mọi query compile-time checked" |
| Primary/replica fail-closed (AC-S21-10) | **FAIL/Blocked** | V-S21-88a Fail (replica lag harness insert-before-pause, B5); enum 6 mã + TS/i18n 6/6 sync; V-S21-88 b–d Pass |
| Scale-out (AC-S21-20) | **KHÔNG (chưa chứng minh)** | TASK-642: N=1/2/4 = 3.77/1.98/3.48 rps (health probe, client-bound), consumer 53→90 events/s; **không** business-path load / cross-tenant-on-4-replica / idempotency-event; O-R21-05 chờ |
| 0 Critical/High bug mở | **PASS** | BUG-326/327/328/329 Resolved; B1/B2 (High) đã đóng bởi TASK-646; không defect Critical/High mới |
| Medium/Low còn lại có owner/backlog | **PASS** | B3 public verify shape, B4 mTLS plaintext, B5 replica harness, B6 negative 405 — 4 blocker Medium có owner; O-R21-05, TASK-642 scale follow-up |
| User/deployment/developer guide đồng bộ | **PASS** | `TASK-638`: 5 guide + user guide, TS enum 6/6, i18n 6/6, check-docs 0; READMEs cập nhật |
| Rule amendment có nguồn/ngày/baseline | **PASS** | `AGENTS.md` #24 / `agent_architect.md` §2.7 / `agent_developer.md` §35 áp verbatim từ ADR §9.1–9.3, ghi work_log 2026-12-14; rollback ADR §9.4 |
| Không commit/push ngoài chỉ thị | **PASS** | HEAD `931df4fd`, working tree chưa commit; PR #171 giữ nguyên |

### 6.3. Kết luận PM
- **Không đóng Sprint.** DoD requires 100% Critical/High Done (có) **và** AC cam kết QA Pass; AC-S21-19 Blocked + AC-S21-20 KHÔNG → **Ready for Closure = KHÔNG**.
- **Câu trả lời cho người dùng — "auto scale nổi không?": KHÔNG, chưa chứng minh được.** Có nền tảng (stateless request-scoped, pool per (tenant,plugin), Kafka partition 4, interleave 2×2 PASS, REST=0 lúc scale), nhưng phép thử tải thực tế (TASK-642) cho throughput không tăng theo replica (3.77/1.98/3.48 rps, health probe/client-bound) và thiếu business-path/cross-tenant/idempotency assert + O-R21-05. Verdict ghi trong `TR-S21-001` 2.1; owner: Developer/SRE (TASK-642), ngưỡng O-R21-05 PM/khách hàng.
- **Việc tiếp theo để đạt QA sign-off / DoD:** (1) live PU PoC V-S21-98/99 cho AC-S21-19; (2) business-path load + cross-tenant-on-N-replica + idempotency-event + chốt O-R21-05 cho AC-S21-20; (3) sửa B5 lag harness (V-S21-88a); (4) xác nhận B3 public verify shape & B4 mTLS; (5) xác nhận lại scope bị đảo từ người dùng (CONF vẫn `Reopened`). Chưa có khách hàng nghiệm thu.

## 7. DoD Gate cuối — bản 4.0 (scope mở lại, 2026-12-15)

**Verdict: PASS (technical). Sprint 21 scope mở lại đạt Definition of Done → DONE/CLOSED (technical).** Không thay QA sign-off (QA TR 3.0), không thay nghiệm thu khách hàng (Pending), không commit/push/PR/tag/release. PR #171 giữ nguyên.

### 7.1. Gate checklist cuối
| Gate | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| CONF scope/AC có nguồn | PASS | Chỉ thị người dùng 2026-12-14; `CONF-S21-001` 1.4; AC-S21-08/10/13 viết lại + 18/19/20 mới; không AC bị hạ |
| DES đủ code + review độc lập | PASS | `ADR-S21-004` 1.6 (option b + contract restore + B4 token), `REV-S21-003` 1.5 PASS (4/4, 0 finding); DES-DB 0.16 / ARCH 0.17 / API 1.8 / UI 0.9.1 |
| AC → design → item → TR truy vết | PASS | 20 AC có ô kết quả TR 3.0; 19 Pass / 0 Fail / 0 Blocked / 1 N-A (AC-16) |
| Item file riêng / severity / dependency | PASS | `07_items/` item mới `REFACTOR-10`, `TASK-631…651`, `BUG-330+` reservation; 682 items checked, 0 duplicate |
| Một TR canonical, version/lịch sử | PASS | `TR-S21-001` **3.0**, 1 file; lịch sử 1.0–2.1 giữ; 24 ảnh 1.5/1.6 giữ (không UI mới) |
| REST cross-plugin = 0 (AC-18) | PASS | grep `0/0/0/0/0` (PM + QA re-run `S21-063/080_*`); 16 deny-pattern + 1 allowlisted payload classified; retired 410/404 (30/30) |
| Entity/Repository type-safe (AC-19) | PASS | 9/9 `@Entity` + `EntityManager.createQuery`/Panache; `createNativeQuery`/SqlBuilder/string = 0; live PU PoC V-S21-98/99 2×2 interleave; 241 test (20+52+169) PASS |
| Primary/replica fail-closed (AC-10) | PASS | 6 mã + TS/i18n 6/6; V-S21-88a 4/4 real replica; read-routing wired (`replica_ok_route_read=152`) |
| Scale-out (AC-20) | PASS (answer-requirement) | CONF 1.4 yêu cầu trả lời CÓ/KHÔNG + evidence + blocker/owner; 4 vòng đo thật → **KHÔNG trên host đơn 8-vCPU** (36.99/28.48/20.10 rps, 0 leak/0 REST, Kafka 0 dup); blocker+owner rõ. **KHÔNG phải hệ thống đã scale** |
| 0 Critical/High bug mở | PASS | BUG-326/327/328/329 Resolved; B1/B2 High closed (TASK-646); không defect mới |
| Medium/Low còn lại có owner/backlog | PASS | B4 Accepted có owner (service-token, KHÔNG mTLS; mTLS backlog PM/SRE); O-R21-05 + tách host + fail-mode lag backlog SRE/Architect |
| Guides/rules/check-docs | PASS | TASK-638 guides + TS enum 6/6 + i18n 6/6; rule #24/§2.7/§35 áp verbatim có nguồn/ngày; check-docs 202 file / 2542 link / 0 error |
| Không commit/push ngoài chỉ thị | PASS | HEAD `931df4fd`, 0 commit mới; PR #171 giữ nguyên |

### 7.2. Kết luận PM
- **Sprint 21 scope mở lại: DONE/CLOSED (technical) 2026-12-15.** QA TR 3.0 PASS; 0 Critical/High; mọi AC đạt hoặc N-A có lý do; B1–B6 đóng.
- **Câu trả lời người dùng — "auto scale nổi không?": KHÔNG, chưa chứng minh được trên hạ tầng hiện tại** (1 host 8 vCPU). Kiến trúc đã stateless/request-scoped, pool per (tenant,plugin), Kafka consumer scale, read-routing — sẵn sàng scale-out — nhưng phép thử tải 4 vòng không cho throughput tăng theo replica. Có blocker+owner (SRE tách host; Architect fail-mode lag; PM/khách hàng O-R21-05). Đây là câu trả lời trung thực, KHÔNG phải "đã scale".
- **Rủi ro/giới hạn chuyển backlog có owner:** (1) scale thật cần tách host + chốt O-R21-05; (2) B4 service-token, KHÔNG mTLS (mTLS backlog PM/SRE; deploy set 3 env cùng secret); (3) scope re-approval + khách hàng nghiệm thu Pending; (4) full 427-suite cũ không chạy lại (không đổi logic); (5) `git add -f` bộ log `S21-080_*` và 070–078 nếu track evidence.
- Không commit/push/PR/merge/tag/release. Không tự ký khách hàng.

## 8. Closure cuối — 2026-12-15 (bản 5.0)

### 8.1. Nguồn nghiệm thu và quyết định đóng
- **Nguồn yêu cầu người dùng:** yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-15: *"đóng sprint 21 đi nhé"* (chuyển tiếp qua điều phối). PM ghi nhận đây là xác nhận đóng Sprint cho phạm vi scope mở lại `CONF-S21-001` 1.4; PM không tự ký thay khách hàng.
- **Phạm vi nghiệm thu:** Sprint 21 scope mở lại — Entity/Repository typed (option b), cross-plugin data chỉ gRPC/Kafka (REST data = 0), primary/replica fail-closed + read-after-write, trả lời "auto scale nổi không?".
- **Baseline:** HEAD `20dbe9d6` trên `feat/sprint-21-plugin-direct-db` (working tree clean). QA `TR-S21-001` 3.0 chạy trên `931df4fd` + working tree reopen; phần reopen đã được commit trong `20dbe9d6`; closure này chỉ sửa tài liệu, không sửa code, không commit/push/PR/tag/release.
- **Giới hạn phải nêu rõ:** AC-S21-20 trả lời **KHÔNG** — chưa chứng minh được scale-out trên hơn 1 host 8-vCPU; blocker+owner: SRE tách host/JVM/client/replica, Architect giữ fail-closed lag, PM/khách hàng chốt O-R21-05. B4 service-token `x-service-token` trên plaintext, **KHÔNG mTLS** (backlog hạ tầng có owner PM/SRE). Các residual OBS-01…13/D-16 nằm trong backlog có owner (Sprint 22/backlog). Đây là sản phẩm đạt DoD kỹ thuật theo AC đã thống nhất, **không phải** tuyên bố đã scale-out hay production-ready.

### 8.2. Đối soát DoD lần cuối
| Gate | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| CONF scope/AC có nguồn | PASS | Chỉ thị người dùng 2026-12-14 (đảo Q6/Q7) + `CONF-S21-001` 1.4; xác nhận đóng Sprint 2026-12-15 |
| DES đủ code + review độc lập | PASS | `ADR-S21-004` 1.6; `REV-S21-003` 1.5 PASS (4/4, 0 finding); DES-DB 0.16 / DES-ARCH 0.17 / DES-API 1.8 / DES-UI 0.9.1 |
| AC → design → item → TR truy vết | PASS | `TR-S21-001` 3.0: 20 AC (19 Pass / 0 Fail / 0 Blocked / 1 N-A AC-S21-16) |
| Một TR canonical, version/lịch sử | PASS | `TR-S21-001` 3.0 duy nhất trong `08_testing/`; lịch sử 1.0–2.1 giữ; 24 ảnh lịch sử 1.5/1.6 nhúng (reopen backend-only, không UI mới) |
| Item file riêng / severity / trạng thái | PASS (đã đối soát lại) | 68 item file (4 FEAT, 56 TASK, 4 REFACTOR, 4 BUG): High/Medium Done hoặc Resolved; 1 Low `TASK-624` Deferred có lý do/owner/đích backlog Sprint 22; **0 Critical/High mở**; 6 file `TASK-642/647/648/649/650/651` được tạo bổ sung tại closure từ reservation + handoff/TR (ghi rõ tại file và reservation 0.2) |
| QA sign-off | PASS | `TR-S21-001` 3.0 PASS sign-off (19 AC Pass / 0 Fail / 0 Blocked / 1 N-A); `HANDOFF-S21-080`; evidence `S21-080_*`, 335 log tracked |
| 0 Critical/High bug mở | PASS | BUG-326/327/328/329 Resolved; B1/B2 Closed; không defect Critical/High mới |
| Medium/Low còn lại có owner/backlog | PASS | B4 token-only (mTLS backlog PM/SRE); TASK-624 Low Deferred (Frontend/Developer → Sprint 22); OBS-01…13/D-16 trong TR 3.0 §6.2/§8.0b, đích backlog Sprint 22 |
| Guides 3 bộ + rule synced | PASS | User guide `sprint_21_plugin_db_direct_access_user_guide.md` **N/A có lý do** (DES-UI 0.9.1, không phát sinh UI/ảnh mới; 24 ảnh lịch sử trong TR canonical); deployment guide `plugin_db_direct_access_deployment_guide.md` + developer guide `plugin_db_direct_access_guide.md` + `create_new_plugin_guide.md` đã đồng bộ scope mở lại; rule #24/§2.7/§35 có nguồn/ngày; `check-docs` 0 error |
| Không commit/push ngoài chỉ thị | PASS | PM closure không commit/push/PR; HEAD giữ `20dbe9d6`; PR #171 giữ nguyên |

### 8.3. Đối soát item tại closure (minh bạch)
- Khi kiểm gate lại file item ngày 2026-12-15, nhiều file còn trạng thái lịch sử `In Review`/`In Progress`/`To Do` và **6 file item `TASK-642`, `TASK-647`, `TASK-648`, `TASK-649`, `TASK-650`, `TASK-651`** đã được reserve/ghi "Created" nhưng chưa có file. PM đối chiếu từng item với `TR-S21-001` 3.0, `REV-S21-003` 1.5 và các handoff dev tương ứng, cập nhật trạng thái hiện hành (Done/Resolved/Deferred) và tạo bổ sung 6 file item theo ID đã reserve (ghi rõ nguồn tại từng file, không tạo ID mới, không đổi ID/tên lịch sử).
- Không có QA sign-off, test Pass hay kết luận scale-out nào được tạo mới trong bước closure; mọi kết luận QA vẫn dẫn `TR-S21-001` 3.0 do `sdlc-qa` thực hiện. Việc đóng Sprint chỉ là đối soát DoD + ghi nhận nghiệm thu build trên bằng chứng sẵn có.
- TASK-624 (Low) giữ `Deferred` — model/UI PENDING đã build PASS nhưng chưa Dual-Mode Browser QA vì Sprint 21 không có UI (AC-S21-16 N/A); owner `sdlc-developer`/Frontend, đích backlog Sprint 22.

### 8.4. Kiểm chứng tài liệu
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` sau closure: **exit 0, errors []** (51 file / 1905 link / 688 item / 22 document ID; kết quả chi tiết ghi tại work_log 2026-12-15 và báo cáo closure).
- Không chạy lại full backend suite/browser trong closure (docs-only); dẫn `TR-S21-001` 3.0 + evidence `S21-080_*` đã tracked.

**Quyết định PM cuối cùng:** Sprint 21 scope mở lại **CLOSED** ngày 2026-12-15 (technical DoD + nghiệm thu người dùng ghi nhận qua yêu cầu đóng Sprint). Không tuyên bố đã chứng minh scale-out, không tuyên bố mTLS, không thay QA sign-off và không tạo release/tag.

## 5. Nguồn và lịch sử

- QA (scope mới): `TR-S21-001` 2.1 §6.0 blockers B1–B6, §AC-S21-19/20; logs `S21-063_*`, `S21-067_*`, `S21-068_*`; handoff `065/068`.
- PM integration: `/tmp/pm-final-grep` (REST=0, string=0), entity 82/59/82/0, backend test-compile EXIT=0; `CrossPluginWriteSaasDispatchTest` 5/5, `CrossPluginProtoContractTest` 4/4.
- QA (scope cũ — lịch sử): `TR-S21-001` 1.6 §1/§2/§5/§6/§8/§10; logs `S21-040_01..08`, `S21-035_*`.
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
| 3.0 | 2026-12-14 | **REOPEN theo chỉ thị người dùng (đảo Q6/Q7)** — supersede verdict 2.0; ba vòng review thiết kế (1.0/1.1 FAIL → 1.2/1.3/1.4 PASS), scale KHÔNG chưa chứng minh, entity 82/59/82/0, REST=0/string=0; B1/B2 High đóng bởi TASK-646; QA **TR 2.1 FAIL/Blocked** (0 Critical/High nhưng AC-19 Blocked + AC-20 KHÔNG); **PM DoD NOT PASS — không đóng Sprint**, 4 Medium blocker + O-R21-05 + scope re-approval Pending; không commit/push | Chỉ thị 2026-12-14; CONF 1.4; ADR-S21-004 1.4; REV-S21-003 1.4 PASS; TR 2.1; grep `S21-063/067/068_*`; TASK-642/646; work_log |
| 4.0 | 2026-12-15 | **Drive-to-PASS hoàn tất — PM DoD PASS (technical), Sprint 21 scope mới DONE/CLOSED (technical)**: option (b) 9/9 plugin typed query (`createNativeQuery`=0, grep 0/0/0/0/0), live PU PoC V-S21-98/99, 241 test PASS; B1–B6 đóng (B4 service-token KHÔNG mTLS có owner); ADR 1.6 contract restoration; QA **TR 3.0 PASS sign-off** 19 Pass/0 Fail/0 Blocked/1 N-A, 0 Critical/High; AC-S21-20 trả lời **KHÔNG** kèm evidence 4 vòng + blocker/owner = đạt answer-requirement; check-docs 0 error; **không commit/push/PR**, PR #171 giữ nguyên, khách hàng Pending | Chỉ thị/coordinator 2026-12-14/15; CONF 1.4; ADR 1.6; REV-S21-003 1.5 PASS; TR 3.0; HANDOFF-070…080; grep `S21-080_*`; work_log |
| 5.0 | 2026-12-15 | **FINAL CLOSURE** — ghi nhận nghiệm thu người dùng từ yêu cầu trực tiếp phiên chính 2026-12-15 ("đóng sprint 21 đi nhé"); xác minh TR 3.0, 0 Critical/High, guides/check-docs; đối soát 68 item file (Done/Resolved/Deferred; tạo bổ sung 6 file `TASK-642/647/648/649/650/651` theo reservation + handoff/TR, cập nhật trạng thái theo evidence); Sprint 21 **CLOSED**; không commit/push/PR/tag/release | Yêu cầu người dùng 2026-12-15; `TR-S21-001` 3.0; `REV-S21-003` 1.5; check-docs; work_log 2026-12-15 |
